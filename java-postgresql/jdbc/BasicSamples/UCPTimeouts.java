/*
 * PostgreSQL port of the original Oracle UCPTimeouts.
 *
 * UCP exposes four timeout properties; HikariCP exposes three roughly
 * comparable knobs:
 *
 *   UCP ConnectionWaitTimeout       -> HikariCP connectionTimeout (millis)
 *   UCP InactiveConnectionTimeout   -> HikariCP idleTimeout       (millis)
 *   UCP TimeToLiveConnectionTimeout -> HikariCP maxLifetime       (millis)
 *   UCP AbandonedConnectionTimeout  -> HikariCP leakDetectionThreshold
 *                                       (warns only, does NOT reclaim)
 *
 * HikariCP enforces minimums on most timeouts (e.g. 30s for maxLifetime
 * and idleTimeout, 250ms for connectionTimeout, 2s for
 * leakDetectionThreshold), so the demo values below differ from the
 * original sample.
 */

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Timer;
import java.util.TimerTask;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;

public class UCPTimeouts {
  final static String DEFAULT_URL =
      "jdbc:postgresql://myhost:5432/mydb?sslmode=require";
  final static String DEFAULT_USER = "myuser";
  final static String DEFAULT_PASSWORD = "mypassword";

  static String url = DEFAULT_URL;
  static String user = DEFAULT_USER;
  static String password = DEFAULT_PASSWORD;

  public static void main(String args[]) throws Exception {
    UCPTimeouts sample = new UCPTimeouts();

    getRealUserPasswordUrl(args);
    sample.run();
  }

  void run() throws Exception {
    demoConnectionWaitTimeout();
    demoInactiveConnectionTimeout();
    demoTimeToLiveConnectionTimeout();
    demoAbandonedConnectionTimeout();
  }

  /**
   * HikariCP equivalent of UCP ConnectionWaitTimeout is connectionTimeout.
   * If a connection cannot be acquired within this many milliseconds,
   * getConnection() throws SQLException.
   */
  private void demoConnectionWaitTimeout() {
    show("\n*** Demo ConnectionWaitTimeout (HikariCP connectionTimeout) ***");

    final int MAX_POOL_SIZE = 5;
    final String POOL_NAME = "UCPTimeouts_pool1";
    Connection conns[] = new Connection[MAX_POOL_SIZE];

    HikariConfig config = baseConfig(POOL_NAME);
    config.setMaximumPoolSize(MAX_POOL_SIZE);
    config.setConnectionTimeout(8_000);

    try (HikariDataSource pds = new HikariDataSource(config)) {
      show("Connection pool " + POOL_NAME + " configured");
      show("Max pool size: " + pds.getMaximumPoolSize());

      show("\nBorrow connections to reach max pool size.");
      for (int i = 0; i < MAX_POOL_SIZE; i++) {
        conns[i] = pds.getConnection();
      }

      showPoolStatistics("After all connections are borrowed", pds);

      try {
        show("\nNow trying to borrow another connection from pool ...");
        // Expected to fail after connectionTimeout elapses.
        Connection conn = pds.getConnection();
        conn.close();
      } catch (Exception e) {
        show("\nGetting expected error after connectionTimeout");
      }

      show("\nReturn all borrowed connections to pool");
      for (int i = 0; i < MAX_POOL_SIZE; i++) {
        conns[i].close();
        conns[i] = null;
      }
    } catch (Throwable e) {
      showError("demoConnectionWaitTimeout", e);
    }

    show("\n*** Demo ConnectionWaitTimeout completes ***");
  }

  /**
   * HikariCP equivalent of UCP InactiveConnectionTimeout is idleTimeout.
   * Idle connections beyond minimumIdle are closed after this many
   * milliseconds. HikariCP enforces a 30 second minimum for idleTimeout
   * (and rounds shorter values up), so demo durations are larger here.
   */
  private void demoInactiveConnectionTimeout() {
    show("\n*** Demo InactiveConnectionTimeout (HikariCP idleTimeout) ***");

    final int MIN_POOL_SIZE = 5;
    final int MAX_POOL_SIZE = 10;
    final String POOL_NAME = "UCPTimeouts_pool2";
    Connection conns[] = new Connection[MAX_POOL_SIZE];

    HikariConfig config = baseConfig(POOL_NAME);
    config.setMinimumIdle(MIN_POOL_SIZE);
    config.setMaximumPoolSize(MAX_POOL_SIZE);
    config.setIdleTimeout(30_000);
    config.setMaxLifetime(60_000);

    try (HikariDataSource pds = new HikariDataSource(config)) {
      show("Connection pool " + POOL_NAME + " configured");
      show("Min pool size: " + pds.getMinimumIdle());
      show("Max pool size: " + pds.getMaximumPoolSize());

      show("\nBorrow connections to reach max pool size.");
      for (int i = 0; i < MAX_POOL_SIZE; i++) {
        conns[i] = pds.getConnection();
      }
      // Return everything beyond the min idle target.
      for (int i = MIN_POOL_SIZE; i < MAX_POOL_SIZE; i++) {
        conns[i].close();
      }

      showPoolStatistics("After borrowing connections", pds);

      show("\nSleep for 35 seconds to trigger idleTimeout.");
      show("Idle connections beyond MinPoolSize are expected to close.");
      Thread.sleep(35_000);

      showPoolStatistics("\nAfter idleTimeout", pds);

      show("\nReturn all borrowed connections to pool");
      for (int i = 0; i < MIN_POOL_SIZE; i++) {
        conns[i].close();
        conns[i] = null;
      }
    } catch (Throwable e) {
      showError("demoInactiveConnectionTimeout", e);
    }

    show("\n*** Demo InactiveConnectionTimeout completes ***");
  }

  /**
   * HikariCP equivalent of UCP TimeToLiveConnectionTimeout is maxLifetime.
   * Connections older than this are retired the next time they return to
   * the pool. HikariCP does not forcibly reclaim borrowed connections,
   * so the demo simply borrows, sleeps, and returns.
   */
  private void demoTimeToLiveConnectionTimeout() {
    show("\n*** Demo TimeToLiveConnectionTimeout (HikariCP maxLifetime) ***");

    final int MAX_POOL_SIZE = 5;
    final String POOL_NAME = "UCPTimeouts_pool3";
    Connection conns[] = new Connection[MAX_POOL_SIZE];

    HikariConfig config = baseConfig(POOL_NAME);
    config.setMaximumPoolSize(MAX_POOL_SIZE);
    config.setMaxLifetime(30_000);

    try (HikariDataSource pds = new HikariDataSource(config)) {
      show("Connection pool " + POOL_NAME + " configured");
      show("Max pool size: " + pds.getMaximumPoolSize());

      show("\nBorrow connections to reach max pool size.");
      for (int i = 0; i < MAX_POOL_SIZE; i++) {
        conns[i] = pds.getConnection();
      }
      showPoolStatistics("After all connections are borrowed", pds);

      show("\nSleep for 35 seconds to age past maxLifetime.");
      Thread.sleep(35_000);

      show("\nReturning borrowed connections; HikariCP retires expired ones.");
      for (int i = 0; i < MAX_POOL_SIZE; i++) {
        conns[i].close();
        conns[i] = null;
      }

      showPoolStatistics("\nAfter maxLifetime", pds);
    } catch (Throwable e) {
      showError("demoTimeToLiveConnectionTimeout", e);
    }

    show("\n*** Demo TimeToLiveConnectionTimeout completes ***");
  }

  /**
   * HikariCP has no exact analogue of UCP AbandonedConnectionTimeout.
   * leakDetectionThreshold logs a warning when a connection has been
   * held longer than the threshold, but does NOT reclaim it. The demo
   * borrows several connections, exercises a few of them, and lets the
   * remaining ones trip the leak detector.
   */
  private void demoAbandonedConnectionTimeout() {
    show("\n*** Demo AbandonedConnectionTimeout "
        + "(HikariCP leakDetectionThreshold) ***");

    final int MAX_POOL_SIZE = 10;
    final String POOL_NAME = "UCPTimeouts_pool4";
    Connection conns[] = new Connection[MAX_POOL_SIZE];

    HikariConfig config = baseConfig(POOL_NAME);
    config.setMaximumPoolSize(MAX_POOL_SIZE);
    // Minimum allowed by HikariCP is 2000ms.
    config.setLeakDetectionThreshold(10_000);

    try (HikariDataSource pds = new HikariDataSource(config)) {
      show("Connection pool " + POOL_NAME + " configured");
      show("Max pool size: " + pds.getMaximumPoolSize());

      show("\nBorrow connections to reach max pool size.");
      for (int i = 0; i < MAX_POOL_SIZE; i++) {
        conns[i] = pds.getConnection();
      }
      showPoolStatistics("After all connections are borrowed", pds);

      Timer tm = new Timer(true);
      show("\nDo some work periodically only on 3 borrowed connections ...");
      for (int i = 0; i < 3; i++) {
        tm.schedule(new TestACTTimerTask(conns[i]), 1000, 1000);
      }

      show("\nSleep for 15 seconds. Idle borrowed connections should "
          + "trigger leak warnings (but will NOT be reclaimed).");
      Thread.sleep(15_000);

      showPoolStatistics("\nAfter leakDetectionThreshold elapses", pds);

      tm.cancel();

      // Return everything explicitly; HikariCP relies on the caller to
      // close abandoned connections.
      for (int i = 0; i < MAX_POOL_SIZE; i++) {
        try {
          conns[i].close();
        } catch (SQLException ignored) {}
        conns[i] = null;
      }
    } catch (Throwable e) {
      showError("demoAbandonedConnectionTimeout", e);
    }

    show("\n*** Demo AbandonedConnectionTimeout completes ***");
  }

  HikariConfig baseConfig(String poolName) {
    HikariConfig config = new HikariConfig();
    config.setJdbcUrl(url);
    config.setUsername(user);
    config.setPassword(password);
    config.setPoolName(poolName);
    return config;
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

  /** Used for the leak-detection demo. PostgreSQL has no DUAL table. */
  class TestACTTimerTask extends TimerTask {
    Connection conn = null;

    public TestACTTimerTask(Connection con) {
      conn = con;
    }

    public void run() {
      try (Statement statement = conn.createStatement()) {
        statement.execute("SELECT 1");
      } catch (Exception ignored) {}
    }
  }
}
