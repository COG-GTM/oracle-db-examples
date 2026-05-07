/*
 * PostgreSQL port of the original Oracle DateTimeStampSample.
 *
 * Demonstrates working with PostgreSQL's date/time column types:
 *   - DATE                  (date only, no time component)
 *   - TIMESTAMP              (timestamp without time zone)
 *   - TIMESTAMP WITH TIME ZONE (also known as TIMESTAMPTZ)
 *
 * Note: PostgreSQL does NOT have an exact equivalent of Oracle's
 * "TIMESTAMP WITH LOCAL TIME ZONE" type. The closest equivalent is
 * TIMESTAMPTZ (TIMESTAMP WITH TIME ZONE). PostgreSQL stores
 * TIMESTAMPTZ values internally as UTC and converts them to the
 * client's session timezone on output.
 */

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;

import org.postgresql.ds.PGSimpleDataSource;

public class DateTimeStampSample {

  // Either modify user and url values to point your DB or
  // provide these values using command line arguments.
  private static String user = "myuser";
  private static String password = "mypassword";
  private static String url = "jdbc:postgresql://myhost:5432/mydb?sslmode=require";

  public static void main(String[] args) throws Exception {
    url = getOptionValue(args, "-l", url);
    user = getOptionValue(args, "-u", user);
    readPassword(" Enter Password for " + user + ": ");

    DateTimeStampSample demo = new DateTimeStampSample();
    demo.run();
  }

  void run() throws SQLException {
    try (Connection conn = getConnection()) {
      truncateTable(conn);

      int empId = 1001;
      Date dateOfBirth = Date.valueOf("1988-09-04");
      LocalDateTime joiningDate = LocalDateTime.now();
      ZonedDateTime dateOfResignation = ZonedDateTime
          .parse("2018-05-09T22:22:22-08:00[America/Los_Angeles]");
      Timestamp dateOfLeaving = Timestamp.valueOf(LocalDateTime.now());
      Employee e = new Employee(empId, dateOfBirth, joiningDate,
          dateOfResignation, dateOfLeaving);
      show("\nInsert employee record into table with id = " + empId);
      insertEmployee(e, conn);

      show("\nEmployee details of employee = " + empId);
      Employee emp = getEmployeeDetails(1001, conn);
      if (emp != null)
        emp.print();

      show("Update the employee details of employee = " + empId);
      updateEmployee(empId, conn);

      show("\nUpdated details of employee = " + empId);
      Employee emp1 = getEmployeeDetails(1001, conn);
      if (emp1 != null)
        emp1.print();

      show("JDBCDateTimeSample demo completes.");
    }
  }

  private void insertEmployee(Employee emp, Connection conn) throws SQLException {
    final String insertQuery = "INSERT INTO EMP_DATE_JDBC_SAMPLE VALUES(?,?,?,?,?)";
    try (PreparedStatement pstmt = conn.prepareStatement(insertQuery)) {
      pstmt.setInt(1, emp.getId());
      pstmt.setDate(2, emp.getDateOfBirth());
      // PostgreSQL maps java.time.LocalDateTime to TIMESTAMP (without TZ)
      // and OffsetDateTime/ZonedDateTime to TIMESTAMPTZ.
      pstmt.setObject(3, emp.getJoiningDate(), Types.TIMESTAMP);
      pstmt.setObject(4, emp.getResignationDate().toOffsetDateTime(),
          Types.TIMESTAMP_WITH_TIMEZONE);
      pstmt.setTimestamp(5, emp.getDateOfLeaving());
      pstmt.executeUpdate();
      show("Employee record inserted successfully.");
    }
  }

  private Employee getEmployeeDetails(int id, Connection conn) throws SQLException {
    final String selectQuery = "SELECT EMP_ID, DATE_OF_BIRTH, DATE_OF_JOINING, "
        + "DATE_OF_RESIGNATION, DATE_OF_LEAVING FROM EMP_DATE_JDBC_SAMPLE WHERE EMP_ID = ?";
    try (PreparedStatement pstmt = conn.prepareStatement(selectQuery)) {
      pstmt.setInt(1, id);
      try (ResultSet rs = pstmt.executeQuery()) {
        if (rs.next()) {
          int employeeId = rs.getInt(1);
          Date datOfBirth = rs.getDate(2);
          LocalDateTime dateOfJoining = rs.getObject(3, LocalDateTime.class);
          OffsetDateTime resignationDate = rs.getObject(4, OffsetDateTime.class);
          ZonedDateTime dateOfResignation =
              resignationDate == null ? null : resignationDate.toZonedDateTime();
          Timestamp dateOfLeaving = rs.getTimestamp(5);
          return new Employee(employeeId, datOfBirth, dateOfJoining,
              dateOfResignation, dateOfLeaving);
        } else {
          show("Employee record not found in the database.");
          return null;
        }
      }
    }
  }

  private void updateEmployee(int id, Connection conn) throws SQLException {
    final String updateQuery =
        "UPDATE EMP_DATE_JDBC_SAMPLE SET DATE_OF_JOINING=? WHERE EMP_ID =?";
    try (PreparedStatement pstmt = conn.prepareStatement(updateQuery)) {
      pstmt.setObject(1,
          ZonedDateTime.parse("2015-12-09T22:22:22-08:00[America/Los_Angeles]")
              .toLocalDateTime(),
          Types.TIMESTAMP);
      pstmt.setInt(2, id);
      pstmt.executeUpdate();
      show("Successfully updated employee details.");
    }
  }

  private void truncateTable(Connection conn) {
    final String sql = "TRUNCATE TABLE EMP_DATE_JDBC_SAMPLE";
    try (Statement st = conn.createStatement()) {
      st.execute(sql);
      show("Table truncated successfully.");
    } catch (SQLException e) {
      showError("Truncate table operation failed.", e);
    }
  }

  static Connection getConnection() throws SQLException {
    PGSimpleDataSource ds = new PGSimpleDataSource();
    ds.setUrl(url);
    ds.setUser(user);
    ds.setPassword(password);
    return ds.getConnection();
  }

  private static void show(String msg) {
    System.out.println(msg);
  }

  static void showError(String msg, Throwable exc) {
    System.out.println(msg + " hit error: " + exc.getMessage());
  }

  static String getOptionValue(String args[], String optionName, String defaultVal) {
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
            argValue = defaultVal;
          }
          found = true;
        }
      }

      if (!found) {
        argValue = defaultVal;
      }
    } catch (Exception e) {
      showError("getOptionValue", e);
    }
    return argValue;
  }

  static void readPassword(String prompt) throws Exception {
    if (System.console() != null) {
      char[] pchars = System.console().readPassword("\n[%s]", prompt);
      if (pchars != null) {
        password = new String(pchars);
        java.util.Arrays.fill(pchars, ' ');
      }
    } else {
      BufferedReader r = new BufferedReader(new InputStreamReader(System.in));
      show(prompt);
      password = r.readLine();
    }
  }

  static class Employee {
    private int id;
    private Date dateOfBirth;
    private LocalDateTime joiningDate;
    private ZonedDateTime dateOfResignation;
    private Timestamp dateOfLeaving;

    Employee(int id, Date dateOfBirth, LocalDateTime joiningDate,
        ZonedDateTime dateOfResignation, Timestamp dateOfLeaving) {
      this.id = id;
      this.dateOfBirth = dateOfBirth;
      this.joiningDate = joiningDate;
      this.dateOfResignation = dateOfResignation;
      this.dateOfLeaving = dateOfLeaving;
    }

    int getId() { return id; }
    Date getDateOfBirth() { return this.dateOfBirth; }
    LocalDateTime getJoiningDate() { return this.joiningDate; }
    ZonedDateTime getResignationDate() { return this.dateOfResignation; }
    Timestamp getDateOfLeaving() { return this.dateOfLeaving; }

    void print() {
      show("/----------------------------------------------------------------/");
      show("ID                   : " + id);
      show("Date Of Birth        : " + dateOfBirth);
      show("Joining Date         : " + joiningDate);
      show("Resignation Date     : " + dateOfResignation);
      show("Date of Leaving      : " + dateOfLeaving);
      show("/----------------------------------------------------------------/\n");
    }
  }
}
