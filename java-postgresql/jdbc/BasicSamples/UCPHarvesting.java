/*
 * PostgreSQL port of the original Oracle UCPHarvesting.
 *
 * Oracle UCP's "connection harvesting" feature has no direct
 * equivalent in HikariCP or any standard PostgreSQL pool. The
 * closest approximations are:
 *
 *   - leakDetectionThreshold: logs a warning (and a stack trace)
 *     when a connection has been borrowed for longer than the
 *     specified time. This helps identify connection leaks rather
 *     than reclaiming connections automatically.
 *   - idleTimeout / maxLifetime: enforce limits on how long a
 *     connection sits idle in the pool or how long a connection
 *     may exist before being recycled.
 *
 * Therefore the original "harvest" semantics are not reproduced
 * one-to-one. This port demonstrates the closest HikariCP setup
 * (leak detection plus an aggressive idleTimeout) while preserving
 * the public structure of the sample.
 */

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;

public class UCPHarvesting {
  final static String DEFAULT_URL =
      "jdbc:postgresql://myhost:5432/mydb?sslmode=require";
  final static String DEFAULT_USER = "myuser";
  final static String DEFAULT_PASSWORD = "mypassword";

  // You must provide non-default values for ALL 3 to execute the program
  static String url = DEFAULT_URL;
  static String user = DEFAULT_USER;
  static String password = DEFAULT_PASSWORD;

  public static void main(String args[]) throws Exception {
    UCPHarvesting sample = new UCPHarvesting();

    getRealUserPasswordUrl(args);
    sample.run();
  }

  void run() throws Exception {
    runWithLeakDetection();
  }

  void runWithLeakDetection() {
    show("\n*** Run with HikariCP leak detection (UCP harvesting analogue) ***");

    final String POOL_NAME = "UCPHarvesting_pool1";

    HikariConfig config = new HikariConfig();
    config.setJdbcUrl(url);
    config.setUsername(user);
    config.setPassword(password);
    config.setPoolName(POOL_NAME);
    config.setMinimumIdle(10);
    config.setMaximumPoolSize(10);

    // HikariCP analogue of UCP's harvest trigger: log a warning when
    // a connection has been held for longer than 10 seconds. The pool
    // will not reclaim the connection automatically.
    config.setLeakDetectionThreshold(10_000);
    // Aggressively recycle idle connections.
    config.setIdleTimeout(10_000);

    try (HikariDataSource pds = new HikariDataSource(config)) {
      show("Connection pool " + POOL_NAME + " configured");

      Connection[] conns = new Connection[5];
      try {
        show("\nBorrowing 4 connections, conns[0] and conns[1] are LRU");
        for (int i = 0; i < 4; i++) {
          conns[i] = pds.getConnection();
          makeJDBCCalls(conns[i]);
        }

        showPoolStatistics("\nAfter borrowing 4 connections", pds);

        show("\nBorrowing 5th connection ...");
        conns[4] = pds.getConnection();

        // Hold connections long enough to trigger leak detection.
        Thread.sleep(15000);

        showPoolStatistics("\nAfter holding connections", pds);

        show("\nChecking on the 5 borrowed connections ...");
        for (int i = 0; i < 5; i++) {
          show("  conns[" + i + "] isClosed: " + conns[i].isClosed());
        }
      } catch (Throwable e) {
        showError("runWithLeakDetection", e);
      } finally {
        for (Connection c : conns) {
          if (c != null) {
            try { c.close(); } catch (SQLException ignored) {}
          }
        }
      }
    }

    show("\n*** Run with HikariCP leak detection completes ***");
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

  /** Simple query. PostgreSQL has no DUAL table; "SELECT 1" works. */
  void makeJDBCCalls(Connection conn) {
    try (Statement statement = conn.createStatement()) {
      statement.execute("SELECT 1");
    } catch (SQLException exc) {
      showError("makeJDBCCalls", exc);
    }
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
