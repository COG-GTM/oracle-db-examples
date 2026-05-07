/*
 * PostgreSQL port of the original Oracle DataSourceSample.
 *
 * The code sample shows how to use the DataSource API to establish a
 * connection to a PostgreSQL database. This is the recommended way to
 * create connections.
 *
 * Note that an instance of org.postgresql.ds.PGSimpleDataSource doesn't
 * provide any connection pooling. It's just a connection factory. A
 * connection pool, such as HikariCP, can be configured to use an
 * instance of PGSimpleDataSource (or just a JDBC URL) to create
 * connections and then cache them.
 *
 *  Step 1: Update the Database details in this file.
 *          DB_USER, DB_PASSWORD and DB_URL are required.
 *  Step 2: Compile and run.
 */

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

import org.postgresql.ds.PGSimpleDataSource;

public class DataSourceSample {
  // The recommended format of a PostgreSQL JDBC URL.
  // Cloud examples:
  //   AWS RDS:        jdbc:postgresql://<endpoint>:5432/<db>?sslmode=require
  //   GCP Cloud SQL:  jdbc:postgresql://<host>:5432/<db>?sslmode=require
  //   Azure:          jdbc:postgresql://<server>.postgres.database.azure.com:5432/<db>?sslmode=require
  //   Neon/Supabase:  jdbc:postgresql://<host>/<db>?sslmode=require
  final static String DB_URL = "jdbc:postgresql://myhost:5432/mydb?sslmode=require";
  final static String DB_USER = "hr";
  final static String DB_PASSWORD = "hr";

  /*
   * The method gets a database connection using
   * org.postgresql.ds.PGSimpleDataSource. It also sets some standard JDBC
   * connection properties via setConnectionProperties.
   */
  public static void main(String args[]) throws SQLException {
    Properties info = new Properties();
    info.put("user", DB_USER);
    info.put("password", DB_PASSWORD);
    // PostgreSQL prefetch hint: rows fetched at a time when autoCommit is off.
    info.put("defaultRowFetchSize", "20");

    PGSimpleDataSource ds = new PGSimpleDataSource();
    ds.setUrl(DB_URL);
    // PGSimpleDataSource exposes typed setters; the Properties form below is
    // also accepted by the driver when a Connection is requested.
    ds.setProperty("user", DB_USER);
    ds.setProperty("password", DB_PASSWORD);
    ds.setProperty("defaultRowFetchSize", "20");

    // With AutoCloseable, the connection is closed automatically.
    try (Connection connection = ds.getConnection()) {
      // Get the JDBC driver name and version
      DatabaseMetaData dbmd = connection.getMetaData();
      System.out.println("Driver Name: " + dbmd.getDriverName());
      System.out.println("Driver Version: " + dbmd.getDriverVersion());
      System.out.println("Database Username is: " + dbmd.getUserName());
      System.out.println();
      // Perform a database operation
      printEmployees(connection);
    }
  }

  /*
   * Displays first_name and last_name from the employees table.
   */
  public static void printEmployees(Connection connection) throws SQLException {
    // Statement and ResultSet are AutoCloseable and closed automatically.
    try (Statement statement = connection.createStatement();
        ResultSet resultSet = statement
            .executeQuery("select first_name, last_name from employees")) {
      System.out.println("FIRST_NAME" + "  " + "LAST_NAME");
      System.out.println("---------------------");
      while (resultSet.next()) {
        System.out.println(resultSet.getString(1) + " "
            + resultSet.getString(2) + " ");
      }
    }
  }
}
