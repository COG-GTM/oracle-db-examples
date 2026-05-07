/*
 * PostgreSQL port of the original Oracle UCPMaxConnReuse.
 *
 * UCP supports recycling pooled connections after a fixed elapsed
 * time (MaxConnectionReuseTime) or after a fixed number of borrows
 * (MaxConnectionReuseCount). HikariCP supports the time-based
 * variant via maxLifetime; the count-based variant has no direct
 * equivalent.
 *
 *   UCP MaxConnectionReuseTime  -> HikariCP maxLifetime (millis)
 *   UCP MaxConnectionReuseCount -> NOT SUPPORTED in HikariCP
 *
 * The count-based demo therefore documents the limitation rather
 * than reproducing the exact semantics.
 */

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.sql.Connection;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;

public class UCPMaxConnReuse {
  final static String DEFAULT_URL =
      "jdbc:postgresql://myhost:5432/mydb?sslmode=require";
  final static String DEFAULT_USER = "myuser";
  final static String DEFAULT_PASSWORD = "mypassword";

  static String url = DEFAULT_URL;
  static String user = DEFAULT_USER;
  static String password = DEFAULT_PASSWORD;

  public static void main(String args[]) throws Exception {
    UCPMaxConnReuse sample = new UCPMaxConnReuse();

    getRealUserPasswordUrl(args);
    sample.run();
  }

  void run() throws Exception {
    demoMaxConnectionReuseTime();
    demoMaxConnectionReuseCount();
  }

  /**
   * Demonstrates HikariCP's maxLifetime, the closest analogue of
   * UCP MaxConnectionReuseTime.
   */
  public void demoMaxConnectionReuseTime() {
    show("\n*** Demo MaxConnectionReuseTime (HikariCP maxLifetime) ***");

    HikariConfig config = new HikariConfig();
    config.setJdbcUrl(url);
    config.setUsername(user);
    config.setPassword(password);
    config.setPoolName("UCPMaxConnReuse_pool1");
    // HikariCP equivalent of MaxConnectionReuseTime, in milliseconds.
    // Note: HikariCP enforces a minimum of 30 seconds for maxLifetime.
    config.setMaxLifetime(30_000);

    Connection[] conns = new Connection[3];
    String[] connStrs = new String[3];

    try (HikariDataSource pds = new HikariDataSource(config)) {
      show("Connection pool configured");

      show("\nBorrow conns[0] from pool.");
      conns[0] = pds.getConnection();
      connStrs[0] = conns[0].toString();
      showPoolStatistics("After conns[0] is borrowed", pds);

      show("\nReturn conns[0] to pool.");
      conns[0].close();
      showPoolStatistics("After conns[0] is returned", pds);

      show("\nBorrow conns[1] from pool.");
      conns[1] = pds.getConnection();
      connStrs[1] = conns[1].toString();

      show("\nSleep for 35 seconds (exceeds maxLifetime).");
      Thread.sleep(35_000);

      show("\nReturn conns[1] to pool.");
      show("HikariCP will close the physical connection because "
          + "maxLifetime has elapsed.");
      conns[1].close();

      showPoolStatistics("\nAfter conns[1] is returned", pds);

      show("\nBorrow conns[2] from pool.");
      conns[2] = pds.getConnection();
      connStrs[2] = conns[2].toString();
      conns[2].close();

      show("conns[1] and conns[2] should not be equal: "
          + !connStrs[1].equals(connStrs[2]));
    } catch (Throwable e) {
      showError("demoMaxConnectionReuseTime", e);
    }

    show("\n*** Demo MaxConnectionReuseTime completes ***");
  }

  /**
   * UCP MaxConnectionReuseCount has no direct HikariCP analogue.
   * This method documents the limitation and runs a basic borrow
   * loop without count-based recycling.
   */
  public void demoMaxConnectionReuseCount() {
    show("\n*** Demo MaxConnectionReuseCount ***");
    show("HikariCP does not support count-based connection recycling.");
    show("Use maxLifetime (time-based) instead.");

    HikariConfig config = new HikariConfig();
    config.setJdbcUrl(url);
    config.setUsername(user);
    config.setPassword(password);
    config.setPoolName("UCPMaxConnReuse_pool2");

    try (HikariDataSource pds = new HikariDataSource(config);
         Connection c1 = pds.getConnection()) {
      showPoolStatistics("After first borrow", pds);
    } catch (Throwable e) {
      showError("demoMaxConnectionReuseCount", e);
    }

    show("\n*** Demo MaxConnectionReuseCount completes ***");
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
