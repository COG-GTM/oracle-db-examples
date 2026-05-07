package com.example.springapp.dao;

import java.util.List;

import com.example.springapp.model.Employee;

/**
 * Simple DAO interface for the emp table.
 */
public interface EmployeeDAO {
  List<Employee> getAllEmployees();

  void insertEmployee(Employee employee);
}
