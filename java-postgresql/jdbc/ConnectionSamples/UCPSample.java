/*
 * PostgreSQL port of the original Oracle UCPSample.
 *
 * The original demonstrates Oracle's Universal Connection Pool (UCP) as a
 * client-side connection pool. The PostgreSQL/Java ecosystem standard
 * client-side pool is HikariCP, which we use here.
 *
 * UCP                                  -> HikariCP
 * setURL                               -> setJdbcUrl
 * setUser/setPassword                  -> setUsername/setPassword
 * setConnectionPoolName                -> setPoolName
 * setInitialPoolSize / setMinPoolSize  -> setMinimumIdle
 * setMaxPoolSize                       -> setMaximumPoolSize
 * setInactiveConnectionTimeout (sec)   -> setIdleTimeout (ms)
 * setTimeoutCheckInterval              -> not directly exposed; HikariCP runs
 *                                         its own housekeeping thread.
 */

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public class UCPSample {
  final static String DB_URL = "jdbc:postgresql://myhost:5432/mydb?sslmode=require";
  final static String DB_USER = "hr";
  final static String DB_PASSWORD = "hr";

  /*
   * The sample demonstrates HikariCP as a client-side connection pool.
   */
  public static void main(String args[]) throws Exception {
    HikariConfig config = new HikariConfig();
    config.setJdbcUrl(DB_URL);
    config.setUsername(DB_USER);
    config.setPassword(DB_PASSWORD);
    config.setPoolName("JDBC_HIKARI_POOL");

    // UCP setInitialPoolSize / setMinPoolSize.
    config.setMinimumIdle(5);
    // UCP setMaxPoolSize.
    config.setMaximumPoolSize(20);

    // UCP setInactiveConnectionTimeout was 10 seconds. HikariCP idleTimeout
    // takes milliseconds.
    config.setIdleTimeout(10_000L);

    try (HikariDataSource ds = new HikariDataSource(config);
        Connection conn = ds.getConnection()) {
      System.out.println("Active connections after checkout: "
          + ds.getHikariPoolMXBean().getActiveConnections());
      System.out.println("Idle connections after checkout: "
          + ds.getHikariPoolMXBean().getIdleConnections());
      doSQLWork(conn);
      System.out.println("Active connections after checkin: "
          + ds.getHikariPoolMXBean().getActiveConnections());
      System.out.println("Idle connections after checkin: "
          + ds.getHikariPoolMXBean().getIdleConnections());
    } catch (SQLException e) {
      System.out.println("UCPSample - SQLException occurred : " + e.getMessage());
    }
  }

  /*
   * Creates an EMP table and does insert, update and select operations on
   * the new table.
   */
  public static void doSQLWork(Connection conn) {
    try {
      conn.setAutoCommit(false);
      try (Statement statement = conn.createStatement()) {
        statement.executeUpdate("DROP TABLE IF EXISTS EMP");
        statement.executeUpdate("CREATE TABLE EMP (EMPLOYEEID INTEGER,"
            + " EMPLOYEENAME VARCHAR(20))");
        System.out.println("New table EMP is created");
        statement.executeUpdate("INSERT INTO EMP VALUES(1, 'Jennifer Jones')");
        statement.executeUpdate("INSERT INTO EMP VALUES(2, 'Alex Debouir')");
        System.out.println("Two records are inserted.");

        statement.executeUpdate("UPDATE EMP SET EMPLOYEENAME='Alex Deborie'"
            + " WHERE EMPLOYEEID=2");
        System.out.println("One record is updated.");

        try (ResultSet resultSet = statement.executeQuery("SELECT * FROM EMP")) {
          System.out.println("\nNew table EMP contains:");
          System.out.println("EMPLOYEEID" + " " + "EMPLOYEENAME");
          System.out.println("--------------------------");
          while (resultSet.next()) {
            System.out.println(resultSet.getInt(1) + " " + resultSet.getString(2));
          }
        }
        System.out.println("\nSuccessfully tested a connection from HikariCP");
      }
    } catch (SQLException e) {
      System.out.println("UCPSample - "
          + "doSQLWork()- SQLException occurred : " + e.getMessage());
    } finally {
      try (Statement statement = conn.createStatement()) {
        statement.execute("DROP TABLE IF EXISTS EMP");
      } catch (SQLException e) {
        System.out.println("UCPSample - "
            + "doSQLWork()- SQLException occurred : " + e.getMessage());
      }
    }
  }
}
