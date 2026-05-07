package com.example.springapp.dao.impl;

import java.util.List;

import jakarta.annotation.PostConstruct;
import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.support.JdbcDaoSupport;
import org.springframework.stereotype.Repository;

import com.example.springapp.dao.AllTablesDAO;
import com.example.springapp.model.AllTables;

/**
 * Lists user-defined tables from PostgreSQL via information_schema.tables.
 * The original Oracle sample queried ALL_TABLES; PostgreSQL's closest
 * equivalent is information_schema.tables filtered by table_type. The
 * Oracle NUM_ROWS column has no direct counterpart, so it is reported as
 * the number of live tuples from pg_stat_user_tables (best-effort).
 */
@Repository
public class AllTablesDAOImpl extends JdbcDaoSupport implements AllTablesDAO {

  @Autowired
  private DataSource dataSource;

  @PostConstruct
  public void initialize() {
    setDataSource(dataSource);
    System.out.println("Datasource used: " + dataSource);
  }

  @Override
  public List<AllTables> getTableNames() {
    final String sql =
        "SELECT t.table_schema  AS owner, "
        + "       t.table_name  AS table_name, "
        + "       'VALID'       AS status, "
        + "       COALESCE(s.n_live_tup, 0) AS num_rows "
        + "FROM information_schema.tables t "
        + "LEFT JOIN pg_stat_user_tables s "
        + "       ON s.schemaname = t.table_schema "
        + "      AND s.relname    = t.table_name "
        + "WHERE t.table_type = 'BASE TABLE' "
        + "  AND t.table_schema NOT IN ('pg_catalog', 'information_schema') "
        + "ORDER BY t.table_schema, t.table_name "
        + "LIMIT 19";
    return getJdbcTemplate().query(sql,
        (rs, rowNum) -> new AllTables(rs.getString("owner"),
            rs.getString("table_name"),
            rs.getString("status"),
            rs.getLong("num_rows")));
  }
}
