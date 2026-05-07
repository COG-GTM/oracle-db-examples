/*
 * PostgreSQL port of the original Oracle CreateUser sample.
 *
 * The code sample creates a new database user and grants the required
 * privileges. Update DB_URL with the database name (NOT the user name) and
 * provide an admin user/password. Then provide the new database user name
 * and password to be created.
 *
 * NOTE: Oracle uses a single PL/SQL anonymous block with EXECUTE IMMEDIATE
 * to combine CREATE USER and GRANT in one statement. PostgreSQL doesn't
 * have an equivalent of CREATE USER ... QUOTA UNLIMITED ON USERS or
 * GRANT CREATE SESSION/VIEW/SEQUENCE/TRIGGER/TYPE/MATERIALIZED VIEW. Most
 * of these are unnecessary in PostgreSQL because role permissions are
 * controlled by GRANT ON DATABASE / SCHEMA / TABLE. We therefore split
 * the statement into separate, idempotent calls.
 */

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public class CreateUser {
  // The following connection string targets a local PostgreSQL database.
  final static String DB_URL = "jdbc:postgresql://localhost:5432/mydb?sslmode=prefer";
  // Database name as referenced in GRANT ON DATABASE.
  final static String DB_NAME = "mydb";
  // Admin (super)user.
  final static String AdminUSER = "<DBAdminUser>";
  final static String AdminPASSWORD = "<DBAdminPassword>";

  // The new database user that you want to create.
  final static String newDBUser = "<db-new-username>";
  // The password for the new database user that you want to create.
  final static String newDBPassword = "<db-new-password>";

  /*
   * Sample to create a new database user and password and grant the
   * required privileges. Requirement: database connection string, admin
   * user and admin password.
   */
  public static void main(String args[]) throws Exception {
    HikariConfig config = new HikariConfig();
    config.setJdbcUrl(DB_URL);
    config.setUsername(AdminUSER);
    config.setPassword(AdminPASSWORD);
    config.setPoolName("JDBC_HIKARI_POOL");

    config.setMinimumIdle(5);
    config.setMaximumPoolSize(20);
    config.setIdleTimeout(10_000L);

    try (HikariDataSource ds = new HikariDataSource(config);
        Connection conn = ds.getConnection()) {
      // PostgreSQL DDL needs autocommit (or its own transaction); leave the
      // default connection autocommit on for these statements.
      try (Statement statement = conn.createStatement()) {
        // 1. Create the user.
        statement.executeUpdate(
            "CREATE USER " + newDBUser
                + " WITH PASSWORD '" + newDBPassword + "'");
        // 2. Allow the user to connect to the database.
        statement.executeUpdate(
            "GRANT CONNECT ON DATABASE " + DB_NAME + " TO " + newDBUser);
        // 3. Grant access on the public schema (the default in PostgreSQL).
        statement.executeUpdate(
            "GRANT ALL PRIVILEGES ON SCHEMA public TO " + newDBUser);
      }
      System.out.println("New Database user " + newDBUser + " created");
    } catch (SQLException e) {
      System.out.println("CreateUser - SQLException occurred : " + e.getMessage());
    }
  }
}
