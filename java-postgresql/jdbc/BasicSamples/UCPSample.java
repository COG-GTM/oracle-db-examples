/*
 * PostgreSQL port of the original Oracle UCPSample.
 *
 * Replaces UCP (Universal Connection Pool) with HikariCP, which is the
 * de facto standard JDBC connection pool used with cloud PostgreSQL.
 *
 * Oracle-specific connection properties such as fixedString,
 * remarksReporting, includeSynonyms, defaultNChar etc. have no
 * PostgreSQL equivalent and have been dropped.
 */

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;

public class UCPSample {
  final static String DB_URL =
      "jdbc:postgresql://myhost:5432/mydb?sslmode=require";
  final static String DB_USER = "hr";
  final static String DB_PASSWORD = "hr";

  public static void main(String args[]) throws Exception {
    HikariConfig config = new HikariConfig();
    config.setJdbcUrl(DB_URL);
    config.setUsername(DB_USER);
    config.setPassword(DB_PASSWORD);
    config.setPoolName("JDBC_HIKARI_POOL");

    // HikariCP equivalents of UCP's min/max pool sizing.
    config.setMinimumIdle(5);
    config.setMaximumPoolSize(20);

    // HikariCP equivalent of UCP's inactiveConnectionTimeout
    // (in milliseconds).
    config.setIdleTimeout(10_000);

    try (HikariDataSource pds = new HikariDataSource(config)) {
      printPoolStats(pds, "before checkout");
      try (Connection conn = pds.getConnection()) {
        printPoolStats(pds, "after checkout");
        doSQLWork(conn);
      }
      printPoolStats(pds, "after checkin");
    }
  }

  private static void printPoolStats(HikariDataSource pds, String when) {
    HikariPoolMXBean mx = pds.getHikariPoolMXBean();
    if (mx == null) {
      return;
    }
    System.out.println("Available connections " + when + ": "
        + mx.getIdleConnections());
    System.out.println("Borrowed connections " + when + ": "
        + mx.getActiveConnections());
  }

  /**
   * Creates an EMP table and does insert, update, and select operations
   * on the table. PostgreSQL DDL: VARCHAR2 -> VARCHAR, NUMBER -> INTEGER.
   */
  public static void doSQLWork(Connection conn) {
    try {
      conn.setAutoCommit(false);
      Statement statement = conn.createStatement();
      statement.executeUpdate(
          "CREATE TABLE EMP (EMPLOYEEID INTEGER, EMPLOYEENAME VARCHAR(20))");
      System.out.println("New table EMP is created");

      statement.executeUpdate("INSERT INTO EMP VALUES(1, 'Jennifer Jones')");
      statement.executeUpdate("INSERT INTO EMP VALUES(2, 'Alex Debouir')");
      System.out.println("Two records are inserted.");

      statement.executeUpdate(
          "UPDATE EMP SET EMPLOYEENAME='Alex Deborie' WHERE EMPLOYEEID=2");
      System.out.println("One record is updated.");

      ResultSet resultSet = statement.executeQuery("SELECT * FROM EMP");
      System.out.println("\nNew table EMP contains:");
      System.out.println("EMPLOYEEID EMPLOYEENAME");
      System.out.println("--------------------------");
      while (resultSet.next()) {
        System.out.println(resultSet.getInt(1) + " " + resultSet.getString(2));
      }
      System.out.println("\nSuccessfully tested a connection from the pool");
    } catch (SQLException e) {
      System.out.println("UCPSample - doSQLWork() - SQLException occurred: "
          + e.getMessage());
    } finally {
      try (Statement statement = conn.createStatement()) {
        statement.execute("DROP TABLE EMP");
      } catch (SQLException e) {
        System.out.println("UCPSample - doSQLWork() - SQLException occurred: "
            + e.getMessage());
      }
    }
  }
}
