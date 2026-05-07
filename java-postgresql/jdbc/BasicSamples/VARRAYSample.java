/*
 * PostgreSQL port of the original Oracle VARRAYSample.
 *
 * PostgreSQL does not have a separate VARRAY type; arrays are
 * declared inline as TYPE[] (e.g. NUMERIC(12,2)[]). Standard JDBC
 * java.sql.Array works directly with PostgreSQL arrays via
 * Connection#createArrayOf("numeric", values).
 */

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.postgresql.ds.PGSimpleDataSource;

public class VARRAYSample {

  final static String DEFAULT_URL =
      "jdbc:postgresql://myhost:5432/mydb?sslmode=require";
  final static String DEFAULT_USER = "myuser";
  final static String DEFAULT_PASSWORD = "mypassword";

  // You must provide non-default values for all 3 parameters to execute the program
  static String url = DEFAULT_URL;
  static String user = DEFAULT_USER;
  static String password = DEFAULT_PASSWORD;

  // Connection object for the array sample. The sample uses a single
  // connection for all array operations in this demo program.
  private Connection conn;

  public static void main(String args[]) throws Exception {
    VARRAYSample sample = new VARRAYSample();

    getRealUserPasswordUrl(args);

    sample.setup();
    sample.demoArray();
    sample.cleanup();
  }

  void setup() throws SQLException {
    conn = getConnection();
    dropTable();
  }

  void cleanup() throws SQLException {
    if (conn != null) {
      dropTable();
      conn.close();
      conn = null;
    }
  }

  void demoArray() throws SQLException {
    createTable();
    demoArrayWithoutBind();
    demoArrayWithBind();
  }

  /**
   * Insert an array literal directly using PostgreSQL ARRAY syntax.
   */
  private void demoArrayWithoutBind() throws SQLException {
    showln("======== demoArrayWithoutBind ========");
    try (Statement stmt = conn.createStatement()) {
      // PostgreSQL ARRAY constructor literal.
      stmt.execute("INSERT INTO varray_table VALUES (ARRAY[100, 200]::numeric(12,2)[])");

      try (ResultSet rs = stmt.executeQuery("SELECT col1 FROM varray_table")) {
        showArrayResultSet(rs);
      }
    }
  }

  /**
   * Bind a Java array to a PostgreSQL array parameter using
   * Connection.createArrayOf(...).
   */
  private void demoArrayWithBind() throws SQLException {
    showln("======== demoArrayWithBind =======");
    try (Statement stmt = conn.createStatement()) {
      Integer[] elements = { 300, 400, 500, 600 };
      // PostgreSQL JDBC supports any element type name recognised by the
      // server. "numeric" produces a NUMERIC[] (NUMBER[] in Oracle terms).
      Array newArray = conn.createArrayOf("numeric", elements);

      try (PreparedStatement ps =
          conn.prepareStatement("INSERT INTO varray_table VALUES (?)")) {
        ps.setArray(1, newArray);
        ps.execute();
      }
      try (ResultSet rs = stmt.executeQuery("SELECT col1 FROM varray_table")) {
        showArrayResultSet(rs);
      }
    }
  }

  // ============================== Utility Methods ==============================

  private void createTable() throws SQLException {
    try (Statement stmt = conn.createStatement()) {
      // PostgreSQL declares array columns inline; no separate TYPE needed.
      stmt.execute("CREATE TABLE varray_table (col1 numeric(12, 2)[])");
    }
  }

  private void dropTable() throws SQLException {
    try (Statement stmt = conn.createStatement()) {
      stmt.execute("DROP TABLE IF EXISTS varray_table");
    } catch (SQLException e) {
      showln("INFO: " + e.getMessage());
    }
  }

  private Connection getConnection() throws SQLException {
    PGSimpleDataSource ds = new PGSimpleDataSource();
    ds.setUser(user);
    ds.setPassword(password);
    ds.setUrl(url);
    return ds.getConnection();
  }

  static void getRealUserPasswordUrl(String args[]) throws Exception {
    url = getOptionValue(args, "-l", DEFAULT_URL);
    user = getOptionValue(args, "-u", DEFAULT_USER);
    readPassword(" Password for " + user + ": ");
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
    if (System.console() == null) {
      BufferedReader r = new BufferedReader(new InputStreamReader(System.in));
      showln(prompt);
      password = r.readLine();
    } else {
      char[] pchars = System.console().readPassword("\n[%s]", prompt);
      if (pchars != null) {
        password = new String(pchars);
        java.util.Arrays.fill(pchars, ' ');
      }
    }
  }

  private static void showln(String msg) {
    System.out.println(msg);
  }

  static void showError(String msg, Throwable exc) {
    System.out.println(msg + " hit error: " + exc.getMessage());
  }

  public static void showArrayResultSet(ResultSet rs) throws SQLException {
    int line = 0;

    while (rs.next()) {
      line++;

      showln("Row " + line + " : ");
      Array array = rs.getArray(1);
      showln("Array element base type code: " + array.getBaseType());

      Object[] values = (Object[]) array.getArray();
      showln("Array is of length " + values.length);

      for (int i = 0; i < values.length; i++) {
        Object value = values[i];
        if (value instanceof BigDecimal) {
          showln(">>Array index " + i + " = " + ((BigDecimal) value).intValue());
        } else {
          showln(">>Array index " + i + " = " + value);
        }
      }
    }
  }
}
