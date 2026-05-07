package com.example.springapp.service.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.springapp.dao.AllTablesDAO;
import com.example.springapp.dao.EmployeeDAO;
import com.example.springapp.model.AllTables;
import com.example.springapp.model.Employee;
import com.example.springapp.service.EmployeeService;

@Service
public class EmployeeServiceImpl implements EmployeeService {

  @Autowired
  EmployeeDAO employeeDao;

  @Autowired
  AllTablesDAO allTablesDao;

  @Override
  public void displayTableNames() {
    List<AllTables> allTablesList = allTablesDao.getTableNames();

    System.out.println(" Displaying Table Names ");
    System.out.println(String.format("%25s %25s %25s %20s%n",
        "OWNER", "TABLE_NAME", "STATUS", "NUM_ROWS"));

    for (AllTables allTables : allTablesList) {
      System.out.println(allTables);
    }
  }

  @Override
  public void displayEmployees() {
    List<Employee> employees = employeeDao.getAllEmployees();

    System.out.println(String.format(
        "%20s %20s %20s %20s %20s %20s %20s %20s%n",
        "EMPNO", "ENAME", "JOB", "MGR", "HIREDATE", "SALARY", "COMM", "DEPT"));

    for (Employee employee : employees) {
      System.out.println(employee);
    }
  }

  @Override
  public void insertEmployee(Employee employee) {
    employeeDao.insertEmployee(employee);
  }
}
