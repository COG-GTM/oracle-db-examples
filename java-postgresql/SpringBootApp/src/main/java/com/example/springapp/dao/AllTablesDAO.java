package com.example.springapp.dao;

import java.util.List;

import com.example.springapp.model.AllTables;

/**
 * Simple DAO interface that lists user-defined tables in the connected
 * PostgreSQL database via information_schema.tables.
 */
public interface AllTablesDAO {
  List<AllTables> getTableNames();
}
