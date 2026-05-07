package com.example.springapp.model;

/**
 * Simple model for rows returned by listing user tables in PostgreSQL
 * (information_schema.tables). Approximates the Oracle ALL_TABLES shape.
 */
public class AllTables {
  private String owner;
  private String table_name;
  private String status;
  private long num_rows;

  public AllTables(String owner,
      String tableName,
      String status,
      long numRows) {
    this.owner = owner;
    this.table_name = tableName;
    this.status = status;
    this.num_rows = numRows;
  }

  public String getOwner() {
    return owner;
  }

  public String getTableName() {
    return table_name;
  }

  public String getStatus() {
    return status;
  }

  public long getNumRows() {
    return num_rows;
  }

  @Override
  public String toString() {
    return String.format("%25s %25s %25s %20d", owner, table_name,
        status, num_rows);
  }
}
