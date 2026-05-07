/*
 * PostgreSQL port of the original Oracle QuickStart sample.
 *
 * The code sample demonstrates establishing a connection to a PostgreSQL
 * database using HikariCP (a popular client-side connection pool) and the
 * official PostgreSQL JDBC driver.
 *
 *  Step 1: Update DB_URL, DB_USER and DB_PASSWORD to point at your
 *          PostgreSQL instance (cloud, container, on-prem, etc.).
 *  Step 2: Compile and run.
 */

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public class QuickStart {

  // Update the URL to point at your PostgreSQL database.
  // Examples:
  //   jdbc:postgresql://localhost:5432/postgres
  //   jdbc:postgresql://<host>:5432/<db>?sslmode=require
  final static String DB_URL = "jdbc:postgresql://myhost:5432/mydb?sslmode=require";
  final static String DB_USER = "hr";
  final static String DB_PASSWORD = "hr";

  /*
   * The sample demonstrates using HikariCP as a client-side connection pool
   * to connect to a PostgreSQL database.
   */
  public static void main(String args[]) throws Exception {
    HikariConfig config = new HikariConfig();
    config.setJdbcUrl(DB_URL);
    config.setUsername(DB_USER);
    config.setPassword(DB_PASSWORD);
    config.setPoolName("JDBC_HIKARI_POOL");

    // Equivalent to UCP's setInitialPoolSize/setMinPoolSize.
    config.setMinimumIdle(5);
    // Equivalent to UCP's setMaxPoolSize.
    config.setMaximumPoolSize(20);

    try (HikariDataSource ds = new HikariDataSource(config);
        Connection conn = ds.getConnection()) {
      System.out.println("Active connections after checkout: "
          + ds.getHikariPoolMXBean().getActiveConnections());
      System.out.println("Idle connections after checkout: "
          + ds.getHikariPoolMXBean().getIdleConnections());

      createTables(conn);
      System.out.println("\nCongratulations! You have successfully connected"
          + " to your PostgreSQL database using HikariCP.\n");
    } catch (SQLException e) {
      System.out.println("QuickStart - SQLException occurred : " + e.getMessage());
    }
  }

  /*
   * Creates a sample CUSTOMERS table, populates it with a couple rows
   * and selects them back.
   */
  private static void createTables(Connection conn) throws SQLException {
    try (Statement stmt = conn.createStatement()) {
      stmt.executeUpdate("DROP TABLE IF EXISTS CUSTOMERS");
      stmt.executeUpdate(
          "CREATE TABLE CUSTOMERS ("
              + " CUSTID INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,"
              + " NAME VARCHAR(50) NOT NULL,"
              + " REGION VARCHAR(50) NOT NULL,"
              + " CLASS VARCHAR(20) NOT NULL,"
              + " SIGNUP TIMESTAMP WITH TIME ZONE)");
      System.out.println("Created CUSTOMERS table");

      stmt.executeUpdate(
          "INSERT INTO CUSTOMERS (NAME, REGION, CLASS, SIGNUP)"
              + " VALUES ('Alice', 'us-east-1', 'GOLD', CURRENT_TIMESTAMP)");
      stmt.executeUpdate(
          "INSERT INTO CUSTOMERS (NAME, REGION, CLASS, SIGNUP)"
              + " VALUES ('Bob', 'eu-west-1', 'SILVER', CURRENT_TIMESTAMP)");
      System.out.println("Inserted two CUSTOMERS rows");

      try (ResultSet rs = stmt.executeQuery(
          "SELECT CUSTID, NAME, REGION, CLASS FROM CUSTOMERS"
              + " ORDER BY CUSTID")) {
        while (rs.next()) {
          System.out.println(rs.getInt(1) + " | " + rs.getString(2) + " | "
              + rs.getString(3) + " | " + rs.getString(4));
        }
      }
    }
  }
}
