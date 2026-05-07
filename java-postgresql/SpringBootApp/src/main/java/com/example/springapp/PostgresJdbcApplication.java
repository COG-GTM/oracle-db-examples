package com.example.springapp;

import java.sql.Date;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.example.springapp.model.Employee;
import com.example.springapp.service.EmployeeService;

/**
 * Spring Boot application main class. JdbcTemplate is wired against the
 * Spring-managed HikariCP DataSource configured in application.properties.
 */
@SpringBootApplication
public class PostgresJdbcApplication implements CommandLineRunner {

  @Autowired
  EmployeeService employeeService;

  public static void main(String[] args) {
    SpringApplication.run(PostgresJdbcApplication.class, args);
  }

  @Override
  public void run(String... args) throws Exception {

    // Lists user tables from information_schema.tables.
    employeeService.displayTableNames();
    System.out.println("List of employees");
    // Lists employees from the emp table.
    employeeService.displayEmployees();
    // Inserts a new employee row.
    employeeService.insertEmployee(new Employee(7954, "TAYLOR", "MANAGER",
        7839, Date.valueOf("2020-03-20"), 5300, 0, 10));
    System.out.println("List of Employees after the update");
    employeeService.displayEmployees();
  }
}
