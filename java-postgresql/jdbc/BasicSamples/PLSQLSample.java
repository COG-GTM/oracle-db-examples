/*
 * PostgreSQL port of the original Oracle PLSQLSample.
 *
 * Demonstrates the use of PL/pgSQL stored procedures and functions
 * in JDBC against a PostgreSQL database.
 *
 * Key differences from Oracle PL/SQL:
 *   - PostgreSQL uses dollar-quoted strings ($$ ... $$) for procedure
 *     and function bodies instead of nested IS/BEGIN/END blocks.
 *   - PostgreSQL stored PROCEDUREs (PG 11+) are invoked with CALL.
 *     FUNCTIONs are invoked with SELECT or {? = call ...}.
 *   - PostgreSQL FUNCTION OUT/INOUT parameters are returned as a
 *     row of the result set rather than via JDBC OUT parameters.
 *   - VARCHAR2 -> VARCHAR, NUMBER -> NUMERIC/INTEGER.
 */

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;

import org.postgresql.ds.PGSimpleDataSource;

public class PLSQLSample {

  private final static String DEFAULT_URL =
      "jdbc:postgresql://myhost:5432/mydb?sslmode=require";
  private final static String DEFAULT_USER = "myuser";
  private final static String DEFAULT_PASSWORD = "mypassword";
  // You must provide non-default values for ALL 3 to execute the program
  private static String url = DEFAULT_URL;
  private static String user = DEFAULT_USER;
  private static String password = DEFAULT_PASSWORD;
  private static final String TABLE_NAME = "PLSQL_JDBC_SAMPLE";

  public static void main(String args[]) throws Exception {
    Util.getRealUserPasswordUrl(args);

    PLSQLSample sample = new PLSQLSample();
    sample.run();
  }

  private void run() {
    try (Connection conn = getConnection()) {

      // Initialize the table
      init(conn);

      // Demonstrate how a no-arg PL/pgSQL procedure can be invoked.
      demoPlsqlProcedureNoParams(conn);

      // Demonstrate how a PL/pgSQL procedure with IN parameters can be invoked.
      demoPlsqlProcedureINParams(conn);

      // Demonstrate how a PL/pgSQL procedure with OUT parameters can be invoked.
      demoPlsqlProcedureOUTParams(conn);

      // Demonstrate how a PL/pgSQL procedure with IN OUT parameters can be invoked.
      demoPlsqlProcedureINOUTParams(conn);

      // Demonstrate how a no-arg PL/pgSQL function can be invoked.
      demoPlsqlFunctionNoParams(conn);

      // Demonstrate how a PL/pgSQL function with IN parameters can be invoked.
      demoPlsqlFunctionINParams(conn);

      // Demonstrate how a PL/pgSQL function with OUT parameters can be invoked.
      demoPlsqlFunctionOUTParams(conn);

      // Demonstrate how a PL/pgSQL function with IN OUT parameters can be invoked.
      demoPlsqlFunctionINOUTParams(conn);

      // Cleanup the database after the demo.
      truncateTable(conn);
    } catch (SQLException sqlEx) {
      Util.showError("run", sqlEx);
    }
  }

  private void init(Connection conn) throws SQLException {
    truncateTable(conn);
    loadTable(conn);
  }

  private void loadTable(Connection conn) throws SQLException {
    String insertDml = "INSERT INTO " + TABLE_NAME
        + " (NUM, NAME, INSERTEDBY) VALUES (?,?,?)";
    try (PreparedStatement prepStmt = conn.prepareStatement(insertDml)) {
      prepStmt.setInt(1, 1);
      prepStmt.setString(2, "ONE");
      prepStmt.setString(3, "default");
      prepStmt.addBatch();

      prepStmt.setInt(1, 2);
      prepStmt.setString(2, "TWO");
      prepStmt.setString(3, "default");
      prepStmt.addBatch();

      prepStmt.setInt(1, 3);
      prepStmt.setString(2, "THREE");
      prepStmt.setString(3, "default");
      prepStmt.addBatch();

      prepStmt.setInt(1, 4);
      prepStmt.setString(2, "FOUR");
      prepStmt.setString(3, "default");
      prepStmt.addBatch();

      prepStmt.executeBatch();
    }

    Util.show("Table '" + TABLE_NAME + "' is loaded with: ");
    displayRows(conn, "default");
  }

  private void truncateTable(Connection conn) {
    String sql = "TRUNCATE TABLE " + TABLE_NAME;
    Util.show(sql);
    Util.trySql(conn, sql);
  }

  private void demoPlsqlProcedureNoParams(Connection conn) throws SQLException {
    final String PROC_NAME = "ProcNoParams";
    String sql = "CREATE OR REPLACE PROCEDURE " + PROC_NAME + "() "
        + "LANGUAGE plpgsql AS $$ "
        + "BEGIN "
        + "INSERT INTO " + TABLE_NAME + " VALUES (5, 'FIVE', '" + PROC_NAME + "'); "
        + "INSERT INTO " + TABLE_NAME + " VALUES (6, 'SIX', '" + PROC_NAME + "'); "
        + "INSERT INTO " + TABLE_NAME + " VALUES (7, 'SEVEN', '" + PROC_NAME + "'); "
        + "INSERT INTO " + TABLE_NAME + " VALUES (8, 'EIGHT', '" + PROC_NAME + "'); "
        + "END; $$;";
    Util.show(sql);
    Util.doSql(conn, sql);

    sql = "CALL " + PROC_NAME + "()";
    try (CallableStatement callStmt = conn.prepareCall(sql)) {
      callStmt.execute();

      Util.show("Rows inserted by the stored procedure '" + PROC_NAME + "' are: ");
      displayRows(conn, PROC_NAME);
    } catch (SQLException sqlEx) {
      Util.showError("demoPlsqlProcedureNoArgs", sqlEx);
    } finally {
      Util.doSql(conn, "DROP PROCEDURE " + PROC_NAME);
    }
  }

  private void demoPlsqlProcedureINParams(Connection conn) throws SQLException {
    final String PROC_NAME = "ProcINParams";
    String sql = "CREATE OR REPLACE PROCEDURE " + PROC_NAME
        + "(num IN INTEGER, name IN VARCHAR, insertedBy IN VARCHAR) "
        + "LANGUAGE plpgsql AS $$ "
        + "BEGIN "
        + "INSERT INTO " + TABLE_NAME + " VALUES (num, name, insertedBy); "
        + "END; $$;";
    Util.show(sql);
    Util.doSql(conn, sql);

    sql = "CALL " + PROC_NAME + "(?,?,?)";
    try (CallableStatement callStmt = conn.prepareCall(sql)) {
      callStmt.setInt(1, 9);
      callStmt.setString(2, "NINE");
      callStmt.setString(3, PROC_NAME);
      callStmt.addBatch();

      callStmt.setInt(1, 10);
      callStmt.setString(2, "TEN");
      callStmt.setString(3, PROC_NAME);
      callStmt.addBatch();

      callStmt.setInt(1, 11);
      callStmt.setString(2, "ELEVEN");
      callStmt.setString(3, PROC_NAME);
      callStmt.addBatch();

      callStmt.setInt(1, 12);
      callStmt.setString(2, "TWELVE");
      callStmt.setString(3, PROC_NAME);
      callStmt.addBatch();

      callStmt.executeBatch();

      Util.show("Rows inserted by the stored procedure '" + PROC_NAME + "' are: ");
      displayRows(conn, PROC_NAME);
    } catch (SQLException sqlEx) {
      Util.showError("demoPlsqlProcedureINParams", sqlEx);
    } finally {
      Util.doSql(conn, "DROP PROCEDURE " + PROC_NAME);
    }
  }

  private void demoPlsqlProcedureOUTParams(Connection conn) throws SQLException {
    final String PROC_NAME = "ProcOUTParams";
    String sql = "CREATE OR REPLACE PROCEDURE " + PROC_NAME
        + "(num IN INTEGER, name IN VARCHAR, insertedBy IN VARCHAR, "
        + "numInserted OUT INTEGER) "
        + "LANGUAGE plpgsql AS $$ "
        + "BEGIN "
        + "INSERT INTO " + TABLE_NAME + " VALUES (num, name, insertedBy); "
        + "numInserted := num; "
        + "END; $$;";
    Util.show(sql);
    Util.doSql(conn, sql);

    sql = "CALL " + PROC_NAME + "(?,?,?,?)";
    try (CallableStatement callStmt = conn.prepareCall(sql)) {
      callStmt.setInt(1, 13);
      callStmt.setString(2, "THIRTEEN");
      callStmt.setString(3, PROC_NAME);
      callStmt.registerOutParameter(4, Types.INTEGER);
      callStmt.execute();

      Util.show("Rows inserted by the stored procedure '" + PROC_NAME + "' are: ");
      displayRows(conn, PROC_NAME);

      Util.show("The out parameter value of stored procedure '" + PROC_NAME
          + "' returned " + callStmt.getInt(4) + ".");

    } catch (SQLException sqlEx) {
      Util.showError("demoPlsqlProcedureOUTParams", sqlEx);
    } finally {
      Util.doSql(conn, "DROP PROCEDURE " + PROC_NAME);
    }
  }

  private void demoPlsqlProcedureINOUTParams(Connection conn) throws SQLException {
    final String PROC_NAME = "ProcINOUTParams";
    String sql = "CREATE OR REPLACE PROCEDURE " + PROC_NAME
        + "(num INOUT INTEGER, name INOUT VARCHAR, insertedBy IN VARCHAR) "
        + "LANGUAGE plpgsql AS $$ "
        + "BEGIN "
        + "INSERT INTO " + TABLE_NAME + " VALUES (num, name, insertedBy); "
        + "num := 0; "
        + "name := 'ZERO'; "
        + "END; $$;";
    Util.show(sql);
    Util.doSql(conn, sql);

    sql = "CALL " + PROC_NAME + "(?,?,?)";
    try (CallableStatement callStmt = conn.prepareCall(sql)) {
      callStmt.setInt(1, 14);
      callStmt.registerOutParameter(1, Types.INTEGER);

      callStmt.setString(2, "FOURTEEN");
      callStmt.registerOutParameter(2, Types.VARCHAR);

      callStmt.setString(3, PROC_NAME);
      callStmt.execute();

      Util.show("Rows inserted by the stored procedure '" + PROC_NAME + "' are: ");
      displayRows(conn, PROC_NAME);

      Util.show("Out parameter values of stored procedure '" + PROC_NAME
          + "': num = " + callStmt.getInt(1) + ", name = "
          + callStmt.getString(2) + ".");
    } catch (SQLException sqlEx) {
      Util.showError("demoPlsqlProcedureINOUTParams", sqlEx);
    } finally {
      Util.doSql(conn, "DROP PROCEDURE " + PROC_NAME);
    }
  }

  private void demoPlsqlFunctionNoParams(Connection conn) throws SQLException {
    final String FUNC_NAME = "FuncNoParams";
    String sql = "CREATE OR REPLACE FUNCTION " + FUNC_NAME
        + "() RETURNS INTEGER "
        + "LANGUAGE plpgsql AS $$ "
        + "BEGIN "
        + "INSERT INTO " + TABLE_NAME + " VALUES (15, 'FIFTEEN', '" + FUNC_NAME + "'); "
        + "INSERT INTO " + TABLE_NAME + " VALUES (16, 'SIXTEEN', '" + FUNC_NAME + "'); "
        + "INSERT INTO " + TABLE_NAME + " VALUES (17, 'SEVENTEEN', '" + FUNC_NAME + "'); "
        + "INSERT INTO " + TABLE_NAME + " VALUES (18, 'EIGHTEEN', '" + FUNC_NAME + "'); "
        + "RETURN 4; "
        + "END; $$;";
    Util.show(sql);
    Util.doSql(conn, sql);

    sql = "{ ? = call " + FUNC_NAME + "() }";
    try (CallableStatement callStmt = conn.prepareCall(sql)) {
      callStmt.registerOutParameter(1, Types.INTEGER);
      callStmt.execute();

      Util.show("Rows inserted by the PL/pgSQL function '" + FUNC_NAME + "' are: ");
      displayRows(conn, FUNC_NAME);

      Util.show("The value returned by the PL/pgSQL function '" + FUNC_NAME
          + "' is " + callStmt.getInt(1) + ".");
    } catch (SQLException sqlEx) {
      Util.showError("demoPlsqlFunctionNoParams", sqlEx);
    } finally {
      Util.doSql(conn, "DROP FUNCTION " + FUNC_NAME);
    }
  }

  private void demoPlsqlFunctionINParams(Connection conn) throws SQLException {
    final String FUNC_NAME = "FuncINParams";
    String sql = "CREATE OR REPLACE FUNCTION " + FUNC_NAME
        + "(num IN INTEGER, name IN VARCHAR, insertedBy IN VARCHAR) "
        + "RETURNS INTEGER "
        + "LANGUAGE plpgsql AS $$ "
        + "BEGIN "
        + "INSERT INTO " + TABLE_NAME + " VALUES (num, name, insertedBy); "
        + "RETURN 1; "
        + "END; $$;";
    Util.show(sql);
    Util.doSql(conn, sql);

    sql = "{ ? = call " + FUNC_NAME + "(?,?,?) }";
    try (CallableStatement callStmt = conn.prepareCall(sql)) {
      callStmt.registerOutParameter(1, Types.INTEGER);
      callStmt.setInt(2, 19);
      callStmt.setString(3, "NINETEEN");
      callStmt.setString(4, FUNC_NAME);
      callStmt.execute();

      Util.show("Rows inserted by the PL/pgSQL function '" + FUNC_NAME + "' are: ");
      displayRows(conn, FUNC_NAME);

      Util.show("The value returned by the PL/pgSQL function '" + FUNC_NAME
          + "' is " + callStmt.getInt(1) + ".");
    } catch (SQLException sqlEx) {
      Util.showError("demoPlsqlFunctionINParams", sqlEx);
    } finally {
      Util.doSql(conn, "DROP FUNCTION " + FUNC_NAME);
    }
  }

  private void demoPlsqlFunctionOUTParams(Connection conn) throws SQLException {
    final String FUNC_NAME = "FuncOUTParams";
    // PostgreSQL functions with OUT parameters return them as columns
    // of a result set rather than as JDBC OUT parameters. We simply
    // SELECT from the function to retrieve the values.
    String sql = "CREATE OR REPLACE FUNCTION " + FUNC_NAME
        + "(num IN INTEGER, name IN VARCHAR, insertedBy IN VARCHAR, "
        + "OUT numInserted INTEGER, OUT retval INTEGER) "
        + "LANGUAGE plpgsql AS $$ "
        + "BEGIN "
        + "INSERT INTO " + TABLE_NAME + " VALUES (num, name, insertedBy); "
        + "numInserted := num; "
        + "retval := 1; "
        + "END; $$;";
    Util.show(sql);
    Util.doSql(conn, sql);

    sql = "SELECT * FROM " + FUNC_NAME + "(?,?,?)";
    try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
      pstmt.setInt(1, 20);
      pstmt.setString(2, "TWENTY");
      pstmt.setString(3, FUNC_NAME);
      try (ResultSet rs = pstmt.executeQuery()) {
        if (rs.next()) {
          Util.show("Rows inserted by the PL/pgSQL function '" + FUNC_NAME + "' are: ");
          displayRows(conn, FUNC_NAME);

          Util.show("The value returned by the PL/pgSQL function '" + FUNC_NAME
              + "' is " + rs.getInt("retval") + ".");
          Util.show("Out parameter value of PL/pgSQL function '" + FUNC_NAME
              + "': numInserted = " + rs.getInt("numInserted") + ".");
        }
      }
    } catch (SQLException sqlEx) {
      Util.showError("demoPlsqlFunctionOUTParams", sqlEx);
    } finally {
      Util.doSql(conn, "DROP FUNCTION " + FUNC_NAME);
    }
  }

  private void demoPlsqlFunctionINOUTParams(Connection conn) throws SQLException {
    final String FUNC_NAME = "FuncINOUTParams";
    String sql = "CREATE OR REPLACE FUNCTION " + FUNC_NAME
        + "(num INOUT INTEGER, name INOUT VARCHAR, insertedBy IN VARCHAR, "
        + "OUT retval INTEGER) "
        + "LANGUAGE plpgsql AS $$ "
        + "BEGIN "
        + "INSERT INTO " + TABLE_NAME + " VALUES (num, name, insertedBy); "
        + "num := 0; "
        + "name := 'ZERO'; "
        + "retval := 1; "
        + "END; $$;";
    Util.show(sql);
    Util.doSql(conn, sql);

    sql = "SELECT * FROM " + FUNC_NAME + "(?,?,?)";
    try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
      pstmt.setInt(1, 20);
      pstmt.setString(2, "TWENTY");
      pstmt.setString(3, FUNC_NAME);
      try (ResultSet rs = pstmt.executeQuery()) {
        if (rs.next()) {
          Util.show("Rows inserted by the PL/pgSQL function '" + FUNC_NAME + "' are: ");
          displayRows(conn, FUNC_NAME);

          Util.show("The value returned by the PL/pgSQL function '" + FUNC_NAME
              + "' is " + rs.getInt("retval") + ".");
          Util.show("Out parameter values of PL/pgSQL function '" + FUNC_NAME
              + "': num = " + rs.getInt("num") + ", name = "
              + rs.getString("name") + ".");
        }
      }
    } catch (SQLException sqlEx) {
      Util.showError("demoPlsqlFunctionINOUTParams", sqlEx);
    } finally {
      Util.doSql(conn, "DROP FUNCTION " + FUNC_NAME);
    }
  }

  private void displayRows(Connection conn, String insertedByBind) throws SQLException {
    String sql = "SELECT * FROM " + TABLE_NAME + " WHERE insertedBy = ?";
    try (PreparedStatement prepStmt = conn.prepareStatement(sql)) {
      prepStmt.setString(1, insertedByBind);

      try (ResultSet rs = prepStmt.executeQuery()) {
        while (rs.next()) {
          Util.show(rs.getInt(1) + "\t" + rs.getString(2) + "\t"
              + rs.getString(3));
        }
      }
    }
  }

  // Get a connection using the PostgreSQL data source.
  private Connection getConnection() throws SQLException {
    PGSimpleDataSource ds = new PGSimpleDataSource();
    ds.setUrl(url);
    ds.setUser(user);
    ds.setPassword(password);
    return ds.getConnection();
  }

  // Utility methods.
  private static class Util {

    static void getRealUserPasswordUrl(String args[]) throws Exception {
      url = getOptionValue(args, "-l", DEFAULT_URL);
      user = getOptionValue(args, "-u", DEFAULT_USER);
      readPassword("Password for " + user + ": ");
    }

    public static void show(String msg) {
      System.out.println(msg);
    }

    public static void showError(String msg, Throwable exc) {
      System.err.println(msg + " hit error: " + exc.getMessage());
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

    public static void trySql(Connection conn, String sql) {
      try (Statement stmt = conn.createStatement()) {
        stmt.execute(sql);
      } catch (SQLException e) {
        // Ignore the exception.
      }
    }

    public static void doSql(Connection conn, String sql) throws SQLException {
      try (Statement stmt = conn.createStatement()) {
        stmt.execute(sql);
      }
    }
  }
}
