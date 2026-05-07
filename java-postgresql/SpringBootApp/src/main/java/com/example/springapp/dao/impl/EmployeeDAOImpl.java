package com.example.springapp.dao.impl;

import java.util.List;

import jakarta.annotation.PostConstruct;
import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.support.JdbcDaoSupport;
import org.springframework.stereotype.Repository;

import com.example.springapp.dao.EmployeeDAO;
import com.example.springapp.model.Employee;

/**
 * Spring JdbcDaoSupport-based implementation that talks to PostgreSQL.
 */
@Repository
public class EmployeeDAOImpl extends JdbcDaoSupport implements EmployeeDAO {

  @Autowired
  private DataSource dataSource;

  @PostConstruct
  public void initialize() {
    setDataSource(dataSource);
    System.out.println("Datasource used: " + dataSource);
  }

  @Override
  public List<Employee> getAllEmployees() {
    final String sql =
        "SELECT empno, ename, job, mgr, hiredate, sal, comm, deptno FROM emp";
    return getJdbcTemplate().query(sql,
        (rs, rowNum) -> new Employee(rs.getInt("empno"),
            rs.getString("ename"),
            rs.getString("job"),
            rs.getInt("mgr"),
            rs.getDate("hiredate"),
            rs.getInt("sal"),
            rs.getInt("comm"),
            rs.getInt("deptno")));
  }

  @Override
  public void insertEmployee(Employee employee) {
    Integer maxEmpNo = getJdbcTemplate().queryForObject(
        "SELECT MAX(empno) FROM emp", Integer.class);
    int currentMax = (maxEmpNo == null) ? 0 : maxEmpNo;
    System.out.println("Max employee number is: " + currentMax);

    int newEmpNo = currentMax + 1;
    String sql = "INSERT INTO emp VALUES (?,?,?,?,?,?,?,?)";
    getJdbcTemplate().update(sql,
        newEmpNo,
        employee.getName() + newEmpNo,
        employee.getJob(),
        employee.getManager(),
        employee.getHiredate(),
        employee.getSalary(),
        employee.getCommission(),
        employee.getDeptno());
  }
}
