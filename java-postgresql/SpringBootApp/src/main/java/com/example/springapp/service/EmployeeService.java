package com.example.springapp.service;

import com.example.springapp.model.Employee;

public interface EmployeeService {
  /** Display all employees. */
  void displayEmployees();

  /** List user tables visible in the connected PostgreSQL database. */
  void displayTableNames();

  /** Insert a new employee row. */
  void insertEmployee(Employee employee);
}
