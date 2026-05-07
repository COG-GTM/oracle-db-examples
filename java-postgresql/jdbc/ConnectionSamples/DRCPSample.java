/*
 * PostgreSQL port of the original Oracle DRCPSample.
 *
 * Oracle's Database Resident Connection Pool (DRCP) is a server-side
 * connection pool that can be shared across many middle tiers/clients.
 * PostgreSQL has no built-in equivalent, but the standard equivalent in
 * the PostgreSQL ecosystem is PgBouncer (or pgcat / Odyssey), an external
 * connection multiplexer that sits between application servers and the
 * database.
 *
 * To use a server-side connection pool with PostgreSQL:
 *   1. Run PgBouncer (or another pooler) in front of your PostgreSQL
 *      server (default port 6432).
 *   2. Point your JDBC URL at the pooler instead of the database, e.g.
 *      jdbc:postgresql://pgbouncer-host:6432/mydb
 *   3. Use a normal client-side pool (HikariCP) on the application side
 *      with autoCommit=true to play nicely with PgBouncer's transaction
 *      pooling mode.
 *
 * From the JDBC application's perspective, no special API is required --
 * connections are obtained the same way as for a normal PostgreSQL
 * connection. This sample demonstrates the recommended pattern.
 */

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public class DRCPSample {
  // Point this at PgBouncer (or another pooler) to multiplex connections
  // across many clients. The default PgBouncer port is 6432.
  final static String DRCP_URL =
      "jdbc:postgresql://pgbouncer-host:6432/mydb?sslmode=require";
  final static String DB_USER = "hr";
  final static String DB_PASSWORD = "hr";

  static public void main(String args[]) throws SQLException {
    HikariConfig config = new HikariConfig();
    config.setJdbcUrl(DRCP_URL);
    config.setUsername(DB_USER);
    config.setPassword(DB_PASSWORD);
    config.setPoolName("PG_HIKARI_POOL");
    config.setMinimumIdle(2);
    config.setMaximumPoolSize(10);
    // PgBouncer's transaction pooling mode requires autoCommit to be true
    // (the JDBC default).

    try (HikariDataSource ds = new HikariDataSource(config);
        Connection connection = ds.getConnection()) {
      doSQLWork(connection);
    }
  }

  /*
   * Displays the current timestamp. Shows a simple database operation.
   */
  public static void doSQLWork(Connection connection) throws SQLException {
    try (Statement statement = connection.createStatement();
        ResultSet resultSet = statement
            .executeQuery("SELECT CURRENT_DATE")) {
      while (resultSet.next()) {
        System.out.print("Today's date is " + resultSet.getString(1) + " ");
      }
    }
    System.out.println("\n");
  }
}
