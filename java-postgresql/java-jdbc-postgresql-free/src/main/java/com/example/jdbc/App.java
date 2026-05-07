/*
 ** PostgreSQL port of the original "java-jdbc-db23ai-free" sample.
 **
 ** This sample is a small Hello-World style application demonstrating how
 ** to connect to a PostgreSQL database (running locally, in the cloud, in
 ** a container, etc.) using the official PostgreSQL JDBC driver and a
 ** PGSimpleDataSource.
 **
 ** USAGE: pass the database username and password as command-line
 ** arguments. Set DB_URL to point at your PostgreSQL instance.
 */

package com.example.jdbc;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.postgresql.ds.PGSimpleDataSource;

public class App {

  // Update the URL to point at the PostgreSQL instance you want to use.
  // Examples:
  //   - Local: jdbc:postgresql://localhost:5432/postgres
  //   - Cloud: jdbc:postgresql://<host>:5432/<db>?sslmode=require
  final static String DB_URL = "jdbc:postgresql://localhost:5432/postgres?sslmode=prefer";

  public static void main(String args[]) throws SQLException {

    if (args.length != 2) {
      System.err.println("Usage: java App <DB_USER> <DB_PASSWORD>");
      System.exit(1);
    }

    String DB_USER = args[0];
    String DB_PASSWORD = args[1];

    PGSimpleDataSource ds = new PGSimpleDataSource();
    ds.setUrl(DB_URL);
    ds.setUser(DB_USER);
    ds.setPassword(DB_PASSWORD);

    try (Connection cnx = ds.getConnection();
        Statement stmt = cnx.createStatement();
        ResultSet rslt = stmt.executeQuery("SELECT 'Hello World!'")) {
      while (rslt.next()) {
        System.out.println(rslt.getString(1));
      }
    }

  }

}
