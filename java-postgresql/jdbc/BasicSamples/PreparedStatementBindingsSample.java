/*
 * PostgreSQL port of the original Oracle PreparedStatementBindingsSample.
 *
 * Oracle JDBC supports "named bindings" via OraclePreparedStatement
 * methods like setIntAtName(...). PostgreSQL's standard JDBC driver
 * does not provide an equivalent API, so this port uses the standard
 * positional placeholder ('?') style supported by all JDBC drivers.
 */

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

import org.postgresql.ds.PGSimpleDataSource;


public class PreparedStatementBindingsSample {
  private static final int USER_OPTION_SELECTALL = 1;
  private static final int USER_OPTION_SELECTONE = 2;
  private static final int USER_OPTION_INSERT = 3;
  private static final int USER_OPTION_UPDATE = 4;
  private static final int USER_OPTION_DELETE = 5;
  private static final int USER_OPTION_EXIT = 0;

  private static final String DEFAULT_USER = "myuser";
  private static final String DEFAULT_URL =
      "jdbc:postgresql://myhost:5432/mydb?sslmode=require";

  private final String user;
  private final String password;
  private final String url;

  private static final String SQL_INSERT =
      "INSERT INTO EMP (EMPNO, ENAME, JOB, HIREDATE, SAL) VALUES(?, ?, ?, ?, ?)";
  private static final String SQL_UPDATE =
      "UPDATE EMP SET ENAME = ?, JOB = ?, HIREDATE = ?, SAL = ? WHERE EMPNO = ?";
  private static final String SQL_DELETE = "DELETE FROM EMP WHERE EMPNO = ?";
  private static final String SQL_SELECT_ALL = "SELECT * FROM EMP";
  private static final String SQL_SELECT_ONE = "SELECT * FROM EMP WHERE EMPNO = ?";


  private PreparedStatementBindingsSample(String user, String pwd, String url) {
    this.user = user;
    this.password = pwd;
    this.url = url;
  }

  private void startDemo() throws SQLException {
    Connection connection = getConnection();
    try {
      while (true) {
        int userOption = getOption();
        switch (userOption) {
          case USER_OPTION_SELECTONE:
            selectOne(connection);
            break;
          case USER_OPTION_SELECTALL:
            selectAll(connection);
            break;
          case USER_OPTION_INSERT:
            insert(connection);
            break;
          case USER_OPTION_UPDATE:
            update(connection);
            break;
          case USER_OPTION_DELETE:
            delete(connection);
            break;
          case USER_OPTION_EXIT:
            show("Bye !!");
            return;
          default:
            show("Invalid option : " + userOption);
        }
      }
    } finally {
      connection.close();
    }
  }

  private Connection getConnection() throws SQLException {
    PGSimpleDataSource ds = new PGSimpleDataSource();
    ds.setUser(user);
    ds.setPassword(password);
    ds.setUrl(url);
    return ds.getConnection();
  }

  private void insert(Connection connection) {
    try (PreparedStatement pstmt = connection.prepareStatement(SQL_INSERT)) {
      Employee employee = getEmployeeFromConsole();
      if (employee == null) {
        showError("Unable to get employee details.");
        return;
      }
      pstmt.setInt(1, employee.getId());
      pstmt.setString(2, employee.getName());
      pstmt.setString(3, employee.getDesignation());
      pstmt.setObject(4, employee.getJoiningDate());
      pstmt.setDouble(5, employee.getSalary());
      pstmt.execute();
      show("Insert successfull !!");
    } catch (SQLException sqle) {
      sqle.printStackTrace();
    }
  }

  private void update(Connection connection) {
    try (PreparedStatement pstmt = connection.prepareStatement(SQL_UPDATE)) {
      Employee employee = getEmployeeFromConsole();
      if (employee == null) {
        showError("Unable to get employee details.");
        return;
      }
      pstmt.setString(1, employee.getName());
      pstmt.setString(2, employee.getDesignation());
      pstmt.setObject(3, employee.getJoiningDate());
      pstmt.setDouble(4, employee.getSalary());
      pstmt.setInt(5, employee.getId());
      final int numberOfRecordUpdated = pstmt.executeUpdate();
      show("Number of records updated : " + numberOfRecordUpdated);
    } catch (SQLException sqle) {
      sqle.printStackTrace();
    }
  }

  private void delete(Connection connection) {
    try (PreparedStatement pstmt = connection.prepareStatement(SQL_DELETE)) {
      int employeeId = getEmployeeIDFromConsole();
      pstmt.setInt(1, employeeId);
      final int numberOfRecordDeleted = pstmt.executeUpdate();
      show("Number of records deleted : " + numberOfRecordDeleted);
    } catch (SQLException sqle) {
      sqle.printStackTrace();
    }
  }

  private void selectOne(Connection connection) {
    int empId = getEmployeeIDFromConsole();
    try (PreparedStatement pstmt = connection.prepareStatement(SQL_SELECT_ONE)) {
      pstmt.setInt(1, empId);
      try (ResultSet rs = pstmt.executeQuery()) {
        if (rs.next()) {
          Employee emp = new Employee(rs.getInt("EMPNO"),
              rs.getString("ENAME"), rs.getString("JOB"),
              LocalDate.parse(rs.getString("HIREDATE").substring(0, 10)),
              rs.getDouble("SAL"));
          emp.print();
        } else {
          show("No records found for the employee id : " + empId);
        }
      }
    } catch (SQLException sqle) {
      sqle.printStackTrace();
    }
  }

  private void selectAll(Connection connection) {
    try (PreparedStatement pstmt = connection.prepareStatement(SQL_SELECT_ALL);
        ResultSet rs = pstmt.executeQuery()) {
      while (rs.next()) {
        Employee emp = new Employee(rs.getInt("EMPNO"),
            rs.getString("ENAME"), rs.getString("JOB"),
            LocalDate.parse(rs.getString("HIREDATE").substring(0, 10)),
            rs.getDouble("SAL"));
        emp.print();
      }
    } catch (SQLException sqle) {
      sqle.printStackTrace();
    }
  }

  public static void main(String args[]) throws SQLException, IOException {
    String url = getCmdOptionValue(args, "-l", DEFAULT_URL);
    String user = getCmdOptionValue(args, "-u", DEFAULT_USER);
    String pwd = readPassword(" Password for " + user + ": ");

    PreparedStatementBindingsSample demo =
        new PreparedStatementBindingsSample(user, pwd, url);
    demo.startDemo();
  }

  private static String readPassword(String prompt) throws IOException {
    if (System.console() == null) {
      BufferedReader r = new BufferedReader(new InputStreamReader(System.in));
      System.out.print(prompt);
      return r.readLine();
    } else {
      return new String(System.console().readPassword(prompt));
    }
  }

  private static String getCmdOptionValue(String args[], String optionName,
      String defaultVal) {
    String argValue = "";
    try {
      int i = 0;
      String arg = "";
      boolean found = false;
      while (i < args.length) {
        arg = args[i++];
        if (arg.equals(optionName)) {
          if (i < args.length)
            argValue = args[i++];
          if (argValue.startsWith("-") || argValue.equals("")) {
            show("No value for Option " + optionName + ", use default.");
            argValue = defaultVal;
          }
          found = true;
        }
      }

      if (!found) {
        show("No Option " + optionName + " specified, use default.");
        argValue = defaultVal;
      }
    } catch (Exception e) {
      showError("getOptionValue" + e.getMessage());
    }
    return argValue;
  }

  private static int getOption() {
    int userOption = -1;
    try {
      Scanner scanner = new Scanner(System.in);
      System.out.println("1 - Select All, 2 - Select One, 3 - Insert, 4 - Update, 5 - Delete, 0 - Exit");
      System.out.println("Enter Option :");
      userOption = Integer.parseInt(scanner.nextLine());
    } catch (Exception e) {
      /* Ignore exception */
    }
    return userOption;
  }

  private static Employee getEmployeeFromConsole() {
    Employee empObj = null;
    try {
      Scanner scanner = new Scanner(System.in);
      System.out.println("Enter Employee Details");
      System.out.println("ID : ");
      int id = Integer.parseInt(scanner.nextLine());
      System.out.println("Name : ");
      String name = scanner.nextLine();
      System.out.println("Designation : ");
      String designation = scanner.nextLine();
      System.out.println("Joining Date(yyyy-mm-dd) : ");
      LocalDate joiningDate = LocalDate.parse(scanner.nextLine());
      System.out.println("Salary : ");
      double salary = Double.parseDouble(scanner.nextLine());
      empObj = new Employee(id, name, designation, joiningDate, salary);
    } catch (DateTimeParseException dte) {
      showError("Invalid Date format !!");
    } catch (Exception e) {
      e.printStackTrace();
    }
    return empObj;
  }

  private static int getEmployeeIDFromConsole() {
    int empId = -1;
    try {
      Scanner scanner = new Scanner(System.in);
      System.out.println("Enter Employee ID :");
      empId = Integer.parseInt(scanner.nextLine());
    } catch (Exception e) {
      /* Ignore exception */
    }
    return empId;
  }

  static void show(String msg) {
    System.out.println(msg);
  }

  static void showError(String msg) {
    System.out.println("Error : " + msg);
  }

  static class Employee {
    private int id;
    private String name;
    private String designation;
    private LocalDate joiningDate;
    private double salary;

    Employee(int id, String name, String designation, LocalDate joiningDate,
        double salary) {
      super();
      this.id = id;
      this.name = name;
      this.designation = designation;
      this.joiningDate = joiningDate;
      this.salary = salary;
    }

    int getId() { return id; }
    String getName() { return name; }
    String getDesignation() { return designation; }
    LocalDate getJoiningDate() { return joiningDate; }
    double getSalary() { return salary; }

    void print() {
      show("/----------------------------------------------------------------/");
      show("ID          : " + id);
      show("NAME        : " + name);
      show("Designation : " + designation);
      show("Joining Date: " + joiningDate);
      show("Salary      : " + salary);
      show("/----------------------------------------------------------------/");
    }
  }
}
