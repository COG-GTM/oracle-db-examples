/*
 * PostgreSQL port of the original Oracle JSONBasicSample.
 *
 * Demonstrates working with JSON documents stored in a PostgreSQL
 * jsonb column. Compared to the Oracle original this sample uses:
 *   - The native PostgreSQL jsonb type instead of Oracle's "IS JSON"
 *     CLOB/BLOB constraint.
 *   - The PGobject helper for binding jsonb values from JDBC.
 *   - PostgreSQL JSON operators (->, ->>, @>) instead of Oracle's
 *     dot-notation, JSON_VALUE, and JSON_EXISTS.
 */

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.postgresql.ds.PGSimpleDataSource;
import org.postgresql.util.PGobject;

public class JSONBasicSample {

  final static String DEFAULT_URL =
      "jdbc:postgresql://myhost:5432/mydb?sslmode=require";
  final static String DEFAULT_USER = "myuser";
  final static String DEFAULT_PASSWORD = "mypassword";

  // You must provide non-default values for ALL 3 to execute the program
  static String url = DEFAULT_URL;
  static String user = DEFAULT_USER;
  static String password = DEFAULT_PASSWORD;

  public static void main(String args[]) throws Exception {
    getRealUserPasswordUrl(args);

    JSONBasicSample sample = new JSONBasicSample();
    sample.run();
  }

  private PGSimpleDataSource dataSource = null;
  private Connection connection = null;
  private Statement statement = null;
  private PreparedStatement getSalaryStatement = null;

  private void run() throws Exception {

    demoSetUp();

    // Test the constraint with an invalid JSON document.
    // PostgreSQL's jsonb column will reject malformed JSON automatically.
    try {
      insertEmployee("{\"emp\"loyee_number\": 5, \"employee_name\": \"Jack Johnson\"}");
      showError("Error!. SQLException was expected to be thrown because of bad formatted JSON.",
          new SQLException());
    } catch (SQLException sqlException) {
      show("Good catch! SQLException was expected to be thrown because of bad formatted JSON.");
    }

    // PostgreSQL JSON access uses the -> and ->> operators.
    // ->>  returns text, ->  returns jsonb. Use ::numeric to cast for math.
    demoExecuteAndShow(
        "SELECT employee_document->>'employee_number' AS employee_number, "
        + "employee_document->>'salary' AS salary "
        + "FROM JSON_EMP_JDBC_SAMPLE");

    // Filter using a JSON path with cast to numeric.
    demoExecuteAndShow(
        "SELECT employee_document->>'employee_number' AS employee_number "
        + "FROM JSON_EMP_JDBC_SAMPLE "
        + "WHERE (employee_document->>'salary')::numeric > 2000");

    // Use the @? jsonpath operator (PG 12+) to find employees with at
    // least one son named 'Angie'.
    demoExecuteAndShow(
        "SELECT employee_document->>'employee_name' AS employee_name "
        + "FROM JSON_EMP_JDBC_SAMPLE "
        + "WHERE employee_document @? '$.sons[*] ? (@.name == \"Angie\")'");

    show("Get salary for Jane Doe (employee number:2), "
        + "2010 expected: " + getSalary(2));

    show("Get salary for non existing (employee number:5), "
        + "negative value expected: " + getSalary(5));

    demoTearDown();
  }

  private void insertEmployee(String json) throws SQLException {
    String sql = "INSERT INTO JSON_EMP_JDBC_SAMPLE "
        + "VALUES (gen_random_uuid(), CURRENT_TIMESTAMP, ?)";
    try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
      PGobject jsonObj = new PGobject();
      jsonObj.setType("jsonb");
      jsonObj.setValue(json);
      pstmt.setObject(1, jsonObj);
      pstmt.execute();
    }
  }

  private double getSalary(long employeeNumber) throws SQLException {
    getSalaryStatement.setString(1, String.valueOf(employeeNumber));
    try (ResultSet employees = getSalaryStatement.executeQuery()) {
      if (employees.next()) {
        return employees.getDouble(1);
      } else {
        return -1d;
      }
    }
  }

  private void demoSetUp() throws SQLException {
    dataSource = new PGSimpleDataSource();
    dataSource.setUrl(url);
    dataSource.setUser(user);
    dataSource.setPassword(password);
    connection = dataSource.getConnection();
    statement = connection.createStatement();

    getSalaryStatement = connection.prepareStatement(
        "SELECT (employee_document->>'salary')::numeric "
        + "FROM JSON_EMP_JDBC_SAMPLE "
        + "WHERE employee_document->>'employee_number' = ?");
  }

  private ResultSet demoExecute(String sql) throws SQLException {
    return statement.executeQuery(sql);
  }

  private void demoExecuteAndShow(String sql) throws SQLException {
    try (ResultSet resultSet = demoExecute(sql)) {
      final int columnCount = resultSet.getMetaData().getColumnCount();
      while (resultSet.next()) {
        StringBuffer output = new StringBuffer();
        for (int columnIndex = 1; columnIndex <= columnCount; columnIndex++)
          output.append(resultSet.getString(columnIndex)).append("|");
        show(output.toString());
      }
    }
  }

  private void demoTearDown() throws SQLException {
    statement.close();
    getSalaryStatement.close();
    connection.close();
  }

  private static void show(String msg) {
    System.out.println(msg);
  }

  static void showError(String msg, Throwable exc) {
    System.out.println(msg + " hit error: " + exc.getMessage());
  }

  static void getRealUserPasswordUrl(String args[]) throws Exception {
    url = getOptionValue(args, "-l", DEFAULT_URL);
    if (DEFAULT_URL.equals(url)) {
      show("\nYou must provide a non-default, working connect URL. Exit.");
      System.exit(1);
    }

    user = getOptionValue(args, "-u", DEFAULT_USER);
    if (DEFAULT_USER.equals(user)) {
      show("\nYou must provide a non-default, working DB user. Exit.");
      System.exit(1);
    }

    readPassword(" Password for " + user + ": ");
    if (DEFAULT_PASSWORD.equals(password)) {
      show("\nYou must provide a non-default, working DB password. Exit.");
      System.exit(1);
    }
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
            show("No value specified for Option " + optionName);
            argValue = defaultVal;
          }
          found = true;
        }
      }

      if (!found) {
        show("No Option " + optionName + " specified");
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
}
