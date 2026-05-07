/*
 * PostgreSQL port of the original Oracle UCPLabeling.
 *
 * Oracle UCP's "connection labeling" feature has no direct equivalent
 * in HikariCP or any standard PostgreSQL pool. The pattern of
 * pre-configuring per-connection session state and asking the pool
 * to return a connection that already has matching state is
 * Oracle-specific.
 *
 * Closest HikariCP equivalents:
 *   - connectionInitSql: a SQL fragment executed once when a new
 *     connection is created. Use this to apply session state that
 *     should be present on every connection (e.g. SET search_path).
 *   - HikariConfig.setExceptionOverrideClassName / per-connection
 *     handlers: more advanced customization.
 *
 * Because labeling does not exist 1:1 in HikariCP this port
 * demonstrates connectionInitSql instead and explains the gap.
 */

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.SQLException;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;

public class UCPLabeling {
  final static String DEFAULT_URL =
      "jdbc:postgresql://myhost:5432/mydb?sslmode=require";
  final static String DEFAULT_USER = "myuser";
  final static String DEFAULT_PASSWORD = "mypassword";

  static String url = DEFAULT_URL;
  static String user = DEFAULT_USER;
  static String password = DEFAULT_PASSWORD;

  public static void main(String args[]) throws Exception {
    UCPLabeling sample = new UCPLabeling();

    getRealUserPasswordUrl(args);
    sample.run();
  }

  void run() throws Exception {
    show("\n*** Demo HikariCP connectionInitSql (UCP labeling analogue) ***");

    HikariConfig config = new HikariConfig();
    config.setJdbcUrl(url);
    config.setUsername(user);
    config.setPassword(password);
    config.setPoolName("UCPLabeling_pool1");
    config.setMinimumIdle(2);
    config.setMaximumPoolSize(5);

    // HikariCP analogue of UCP labeling: every new physical connection
    // is initialised with the configured SQL. Applications wanting
    // per-connection state can apply it inline after borrowing.
    config.setConnectionInitSql("SET TIME ZONE 'UTC'");

    try (HikariDataSource pds = new HikariDataSource(config)) {
      show("\nConnection pool configured with init SQL");

      show("\nBorrowing connection 1 ...");
      try (Connection conn1 = pds.getConnection()) {
        showPoolStatistics("After borrowing connection 1", pds);

        // Per-borrow session customisation must be done by the
        // application code, since HikariCP does not pre-match on labels.
        conn1.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
        show("Set TRANSACTION_SERIALIZABLE on connection 1");
      }

      showPoolStatistics("After returning connection 1", pds);

      show("\nBorrowing connection 2 with a different session preference ...");
      try (Connection conn2 = pds.getConnection()) {
        conn2.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
        show("Set TRANSACTION_READ_COMMITTED on connection 2");
        showPoolStatistics("After borrowing connection 2", pds);
      }

      showPoolStatistics("After returning connection 2", pds);
    } catch (Throwable e) {
      showError("UCPLabeling", e);
    }

    show("\n*** Demo HikariCP connectionInitSql completes ***");
  }

  void showPoolStatistics(String prompt, HikariDataSource pds) {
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
    System.out.println(msg + " hit error: " + exc.getMessage());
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
