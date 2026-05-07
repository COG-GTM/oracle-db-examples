/*
 * PostgreSQL port of the original Oracle UCPBasic.
 *
 * UCP (Universal Connection Pool) is Oracle-specific and has no
 * direct PostgreSQL equivalent. This port replaces it with HikariCP,
 * the de facto standard JDBC connection pool used in cloud
 * PostgreSQL deployments and in Spring Boot applications.
 *
 * The general flow is preserved:
 *   1. Configure a HikariCP DataSource.
 *   2. Borrow connections from the pool.
 *   3. Return them via Connection.close().
 */

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import javax.sql.DataSource;

import org.postgresql.ds.PGSimpleDataSource;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;

public class UCPBasic {
  final static String DEFAULT_URL =
      "jdbc:postgresql://myhost:5432/mydb?sslmode=require";
  final static String DEFAULT_USER = "myuser";
  final static String DEFAULT_PASSWORD = "mypassword";

  // You must provide non-default values for ALL 3 to execute the program
  static String url = DEFAULT_URL;
  static String user = DEFAULT_USER;
  static String password = DEFAULT_PASSWORD;

  public static void main(String args[]) throws Exception {
    UCPBasic sample = new UCPBasic();

    getRealUserPasswordUrl(args);
    sample.run();
  }

  private void run() throws Exception {
    demoRegularJDBCConnect();
    demoPooledConnect();
  }

  /** Illustrates how to get a connection using a non-pooled DataSource. */
  private void demoRegularJDBCConnect() {
    show("\ndemoRegularJDBCConnect starts");

    try {
      PGSimpleDataSource ds = new PGSimpleDataSource();
      ds.setUrl(url);
      ds.setUser(user);
      ds.setPassword(password);

      Connection conn = ds.getConnection();
      show("Created a physical connection: " + conn);

      conn.close();
      show("Closed physical connection: " + conn);
    } catch (Throwable e) {
      showError("demoRegularJDBCConnect", e);
    }

    show("demoRegularJDBCConnect completes");
  }

  /** Illustrates how to use a HikariCP-backed pooled DataSource. */
  private void demoPooledConnect() {
    show("\nUCPBasic (HikariCP port) starts");

    HikariConfig config = new HikariConfig();
    config.setJdbcUrl(url);
    config.setUsername(user);
    config.setPassword(password);
    config.setPoolName("UCPBasic_pool");

    // HikariCP equivalents of UCP min/max pool sizing.
    config.setMinimumIdle(5);
    config.setMaximumPoolSize(10);

    try (HikariDataSource pds = new HikariDataSource(config)) {
      show("Connection pool configured");

      try (Connection conn1 = pds.getConnection()) {
        showPoolStatistics("After checkout", pds);
        makeJDBCCalls(conn1);
      } catch (SQLException exc) {
        showError("1st checkout", exc);
      }

      showPoolStatistics("After checkin", pds);

      try (Connection conn2 = pds.getConnection()) {
        showPoolStatistics("After 2nd checkout", pds);
        makeJDBCCalls(conn2);
      } catch (SQLException exc) {
        showError("2nd checkout", exc);
      }

      showPoolStatistics("After 2nd checkin", pds);
    } catch (Throwable e) {
      showError("demoPooledConnect", e);
    }

    show("UCPBasic completes");
  }

  /** Simple query. PostgreSQL has no DUAL table; "SELECT 1" works. */
  private void makeJDBCCalls(Connection conn) {
    try (Statement statement = conn.createStatement()) {
      statement.execute("SELECT 1");
    } catch (SQLException exc) {
      showError("JDBC operation", exc);
    }
  }

  private void showPoolStatistics(String prompt, DataSource ds) {
    show(prompt + " -");
    if (ds instanceof HikariDataSource) {
      HikariPoolMXBean mxBean = ((HikariDataSource) ds).getHikariPoolMXBean();
      if (mxBean != null) {
        show("  Available connections: " + mxBean.getIdleConnections());
        show("  Borrowed connections: " + mxBean.getActiveConnections());
      }
    }
  }

  static void show(String msg) {
    System.out.println(msg);
  }

  static void showError(String msg, Throwable exc) {
    System.err.println(msg + " hit error: " + exc.getMessage());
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
