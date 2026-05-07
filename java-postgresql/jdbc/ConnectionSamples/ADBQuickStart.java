/*
 * PostgreSQL port of the original Oracle ADBQuickStart sample.
 *
 * The original sample shows how to connect to an Oracle Autonomous Database
 * (ATP/ADW) using UCP. PostgreSQL has no direct equivalent of Autonomous
 * Database, but the pattern of "connect to a managed cloud database via a
 * client-side connection pool" maps cleanly onto HikariCP and any
 * managed PostgreSQL service such as AWS RDS, GCP Cloud SQL, Azure
 * Database for PostgreSQL, Neon, Supabase, etc.
 *
 *  Step 1: Update DB_URL, DB_USER and DB_PASSWORD to point at your
 *          managed PostgreSQL instance. The password is read from the
 *          console at runtime.
 *  Step 2: Compile and run.
 */

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Scanner;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public class ADBQuickStart {

  public static void main(String args[]) throws Exception {
    // Examples of cloud connection URLs:
    //   AWS RDS:        jdbc:postgresql://<endpoint>:5432/<db>?sslmode=require
    //   GCP Cloud SQL:  jdbc:postgresql://<host>:5432/<db>?sslmode=require
    //   Azure:          jdbc:postgresql://<server>.postgres.database.azure.com:5432/<db>?sslmode=require
    final String DB_URL = "jdbc:postgresql://myhost:5432/mydb?sslmode=require";
    final String DB_USER = "admin";
    String DB_PASSWORD;

    // For security purposes, you must enter the password through the console.
    try {
      Scanner scanner = new Scanner(System.in);
      System.out.print("Enter the password for your PostgreSQL database: ");
      DB_PASSWORD = scanner.nextLine();
    } catch (Exception e) {
      System.out.println("ADBQuickStart - Exception occurred : " + e.getMessage());
      System.exit(1);
      return;
    }

    HikariConfig config = new HikariConfig();
    config.setJdbcUrl(DB_URL);
    config.setUsername(DB_USER);
    config.setPassword(DB_PASSWORD);
    config.setPoolName("JDBC_HIKARI_POOL");

    // Default is 0 in UCP. HikariCP uses minimumIdle as the lower bound.
    config.setMinimumIdle(5);
    // Default is Integer.MAX_VALUE in UCP. HikariCP uses maximumPoolSize.
    config.setMaximumPoolSize(20);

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
      System.out.println("ADBQuickStart - "
          + "doSQLWork()- SQLException occurred : " + e.getMessage());
    }
  }

  /*
   * Selects 19 rows from the SH (Sales History) Schema-equivalent table.
   * In the Oracle original this used WHERE ROWNUM < 20 ; PostgreSQL has no
   * ROWNUM, so we use ORDER BY ... LIMIT 19 instead.
   */
  private static void doSQLWork(Connection conn) throws SQLException {
    String queryStatement =
        "SELECT CUST_ID, CUST_FIRST_NAME, CUST_LAST_NAME, CUST_CITY,"
            + " CUST_CREDIT_LIMIT FROM SH.CUSTOMERS"
            + " ORDER BY CUST_ID LIMIT 19";

    System.out.println("\n Query is " + queryStatement);

    conn.setAutoCommit(false);
    try (Statement statement = conn.createStatement();
        ResultSet resultSet = statement.executeQuery(queryStatement)) {
      System.out.println(String.join(" ", "\nCUST_ID", "CUST_FIRST_NAME",
          "CUST_LAST_NAME", "CUST_CITY", "CUST_CREDIT_LIMIT"));
      System.out.println("-----------------------------------------------------------");
      while (resultSet.next()) {
        System.out.println(resultSet.getString(1) + " " + resultSet.getString(2) + " "
            + resultSet.getString(3) + " " + resultSet.getString(4) + " "
            + resultSet.getInt(5));
      }
      System.out.println("\nCongratulations! You have successfully connected to your"
          + " managed PostgreSQL database.\n");
    }
  }
}
