/*
 * PostgreSQL port of the original Oracle UCPMultiUsers.
 *
 * UCP supports a getConnection(user, password) overload that lets a
 * single pool serve different users from independently managed
 * sub-pools. HikariCP does not support this directly: a HikariCP
 * pool is bound to a single set of credentials.
 *
 * The idiomatic PostgreSQL approach is to maintain a separate
 * HikariDataSource per user. This sample demonstrates that pattern.
 */

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;

public class UCPMultiUsers {
  final static String DEFAULT_URL =
      "jdbc:postgresql://myhost:5432/mydb?sslmode=require";
  final static String DEFAULT_USER = "myuser";
  final static String DEFAULT_PASSWORD = "mypassword";

  static String url = DEFAULT_URL;
  static String user = DEFAULT_USER;
  static String password = DEFAULT_PASSWORD;

  // Modify these if user "testuser" is locked in DB.
  final static String USER2 = "testuser";
  final static String PASSWORD2 = "<your_db_password>";

  public static void main(String args[]) throws Exception {
    getRealUserPasswordUrl(args);

    show("\nUCPMultiUsers (HikariCP port) starts");

    try (HikariDataSource pds1 = makeDataSource(user, password,
              "UCPMultiUsers_pool_" + user)) {
      try (Connection conn1 = pds1.getConnection()) {
        showPoolStatistics("\nAfter checkout for " + user, pds1);
        makeJDBCCalls(conn1);
      } catch (SQLException exc) {
        showError("Checkout with " + user, exc);
      }
      showPoolStatistics("\nAfter checkin for " + user, pds1);
    }

    try (HikariDataSource pds2 = makeDataSource(USER2, PASSWORD2,
              "UCPMultiUsers_pool_" + USER2)) {
      try (Connection conn2 = pds2.getConnection()) {
        showPoolStatistics("\nAfter checkout for " + USER2, pds2);
        makeJDBCCalls(conn2);
      } catch (SQLException exc) {
        showError("Checkout with " + USER2, exc);
      }
      showPoolStatistics("\nAfter checkin for " + USER2, pds2);
    }

    show("\nUCPMultiUsers completes");
  }

  private static HikariDataSource makeDataSource(String dbUser,
      String dbPassword, String poolName) {
    HikariConfig config = new HikariConfig();
    config.setJdbcUrl(url);
    config.setUsername(dbUser);
    config.setPassword(dbPassword);
    config.setPoolName(poolName);
    return new HikariDataSource(config);
  }

  /** Simple query. PostgreSQL has CURRENT_USER and no DUAL table. */
  static void makeJDBCCalls(Connection conn) {
    try (Statement statement = conn.createStatement();
         ResultSet rset = statement.executeQuery("SELECT CURRENT_USER")) {
      rset.next();
      show("\n  Current user: " + rset.getString(1));
    } catch (SQLException exc) {
      showError("JDBC operation", exc);
    }
  }

  static void showPoolStatistics(String prompt, HikariDataSource pds) {
    show(prompt + " -");
    HikariPoolMXBean mx = pds.getHikariPoolMXBean();
    if (mx == null) {
      return;
    }
    show("  Available connections: " + mx.getIdleConnections());
    show("  Borrowed connections: " + mx.getActiveConnections());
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
