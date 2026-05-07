/*
 * PostgreSQL port of the original Oracle UCPManager.
 *
 * UCP exposes a UniversalConnectionPoolManager with administrative
 * actions like start/stop/refresh/recycle/purge/destroy on named
 * pools. HikariCP does not provide such an admin manager. The
 * closest analogues are:
 *
 *   - "create"  -> new HikariDataSource(config)
 *   - "start"   -> implicit on construction or first getConnection()
 *   - "stop"    -> HikariDataSource.suspendPool() + resumePool()
 *                  (only available when allowPoolSuspension=true)
 *   - "refresh" -> HikariPoolMXBean.softEvictConnections()
 *   - "recycle" -> idleTimeout / aliveBypass; no manual API
 *   - "purge"   -> close + recreate
 *   - "destroy" -> HikariDataSource.close()
 *
 * This port keeps the same demoXxx methods so the structure of the
 * sample is preserved, while explaining each gap.
 */

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.sql.Connection;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;

public class UCPManager {
  final static String DEFAULT_URL =
      "jdbc:postgresql://myhost:5432/mydb?sslmode=require";
  final static String DEFAULT_USER = "myuser";
  final static String DEFAULT_PASSWORD = "mypassword";

  static String url = DEFAULT_URL;
  static String user = DEFAULT_USER;
  static String password = DEFAULT_PASSWORD;

  // Shared by all methods
  private HikariDataSource pds = null;

  final static String POOL_NAME = "UCPManager_pool";

  public static void main(String args[]) throws Exception {
    UCPManager sample = new UCPManager();

    getRealUserPasswordUrl(args);
    sample.run();
  }

  void run() throws Exception {
    demoCreateConnectionPool();
    demoStartConnectionPool();
    demoStopConnectionPool();
    demoRefreshConnectionPool();
    demoRecycleConnectionPool();
    demoPurgeConnectionPool();
    demoGetConnectionPool();
    demoGetConnectionPoolNames();
    demoDestroyConnectionPool();
  }

  /** HikariCP equivalent of UCP createConnectionPool. */
  private void demoCreateConnectionPool() {
    try {
      show("\n-- demoCreateConnectionPool -- ");

      HikariConfig config = new HikariConfig();
      config.setJdbcUrl(url);
      config.setUsername(user);
      config.setPassword(password);
      config.setPoolName(POOL_NAME);
      // Required to allow suspend/resume (UCP stop/start analogue).
      config.setAllowPoolSuspension(true);

      pds = new HikariDataSource(config);

      show("\nConnection pool " + POOL_NAME + " is created");
    } catch (Exception e) {
      showError("demoCreateConnectionPool", e);
    }
  }

  /**
   * HikariCP starts the pool implicitly. Calling getConnection() here
   * forces the pool to initialize.
   */
  private void demoStartConnectionPool() {
    try {
      show("\n-- demoStartConnectionPool -- ");
      try (Connection c = pds.getConnection()) {
        // Force pool startup.
      }
      show("\nConnection pool " + POOL_NAME + " is started (implicit)");
      showPoolStatistics("After pool start", pds);
    } catch (Exception e) {
      showError("demoStartConnectionPool", e);
    }
  }

  /**
   * HikariCP analogue of UCP stopConnectionPool: suspendPool blocks
   * future getConnection calls until resumePool is invoked.
   */
  private void demoStopConnectionPool() {
    try {
      show("\n-- demoStopConnectionPool -- ");

      HikariPoolMXBean mx = pds.getHikariPoolMXBean();
      if (mx != null) {
        mx.suspendPool();
        show("\nConnection pool " + POOL_NAME + " is suspended");
        // Resume so the rest of the demo can run.
        mx.resumePool();
      }
      showPoolStatistics("After pool stop", pds);
    } catch (Exception e) {
      showError("demoStopConnectionPool", e);
    }
  }

  /**
   * HikariCP analogue of UCP refreshConnectionPool.
   * softEvictConnections marks every connection in the pool to be
   * recycled when next returned, replacing it with a new physical
   * connection. Borrowed connections are recycled on close.
   */
  private void demoRefreshConnectionPool() {
    try {
      show("\n-- demoRefreshConnectionPool -- ");

      pds.setMinimumIdle(10);
      pds.setMaximumPoolSize(10);

      show("\nBorrow a connection from the pool");
      Connection con = pds.getConnection();
      showPoolStatistics("After borrow and before pool refresh", pds);

      HikariPoolMXBean mx = pds.getHikariPoolMXBean();
      if (mx != null) {
        mx.softEvictConnections();
      }
      show("\nConnection pool " + POOL_NAME + " is refreshed (softEvictConnections)");
      showPoolStatistics("After pool refresh", pds);

      con.close();
      Thread.sleep(2000);
      showPoolStatistics("After last return", pds);
    } catch (Exception e) {
      showError("demoRefreshConnectionPool", e);
    }
  }

  /**
   * HikariCP has no direct "recycle" API; invalid connections are
   * detected and replaced lazily via the connectionTestQuery
   * configuration. softEvictConnections is the closest manual call.
   */
  private void demoRecycleConnectionPool() {
    try {
      show("\n-- demoRecycleConnectionPool -- ");

      showPoolStatistics("Before any action", pds);

      show("\nBorrow a connection from the pool");
      Connection con = pds.getConnection();
      showPoolStatistics("After borrow and before pool recycle", pds);

      HikariPoolMXBean mx = pds.getHikariPoolMXBean();
      if (mx != null) {
        mx.softEvictConnections();
      }
      show("\nConnection pool " + POOL_NAME + " is recycled");

      showPoolStatistics("After pool recycle", pds);
      con.close();
    } catch (Exception e) {
      showError("demoRecycleConnectionPool", e);
    }
  }

  /**
   * HikariCP analogue of UCP purgeConnectionPool: close + recreate.
   * For brevity this just calls softEvictConnections to recycle every
   * idle connection.
   */
  private void demoPurgeConnectionPool() {
    try {
      show("\n-- demoPurgeConnectionPool -- ");

      showPoolStatistics("Before any action", pds);

      HikariPoolMXBean mx = pds.getHikariPoolMXBean();
      if (mx != null) {
        mx.softEvictConnections();
      }
      show("\nConnection pool " + POOL_NAME + " is purged");

      showPoolStatistics("After pool purge", pds);
    } catch (Exception e) {
      showError("demoPurgeConnectionPool", e);
    }
  }

  private void demoGetConnectionPool() {
    try {
      show("\n-- demoGetConnectionPool -- ");
      HikariPoolMXBean mx = pds.getHikariPoolMXBean();
      show("\nObtained pool MXBean for " + POOL_NAME + ": " + mx);
    } catch (Exception e) {
      showError("demoGetConnectionPool", e);
    }
  }

  /**
   * HikariCP does not maintain a registry of pools by name; this
   * just prints the current pool name.
   */
  private void demoGetConnectionPoolNames() {
    try {
      show("\n-- demoGetConnectionPoolNames -- ");
      show("\nCurrent pool name: " + pds.getPoolName());
    } catch (Exception e) {
      showError("demoGetConnectionPoolNames", e);
    }
  }

  private void demoDestroyConnectionPool() {
    try {
      show("\n-- demoDestroyConnectionPool -- ");

      showPoolStatistics("Before any action", pds);

      show("\nBorrow a connection from the pool");
      Connection con = pds.getConnection();
      showPoolStatistics("After borrow", pds);

      con.close();
      showPoolStatistics("After return and before pool destroy", pds);

      pds.close();
      show("\nConnection pool " + POOL_NAME + " is destroyed");

      try {
        show("\nTry to borrow another connection from the pool ");
        pds.getConnection();
      } catch (Exception e) {
        show("\nGot expected error, cannot borrow since pool is destroyed");
      }
    } catch (Exception e) {
      showError("demoDestroyConnectionPool", e);
    }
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
