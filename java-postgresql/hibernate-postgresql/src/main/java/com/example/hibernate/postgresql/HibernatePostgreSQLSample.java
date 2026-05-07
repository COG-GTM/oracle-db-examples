package com.example.hibernate.postgresql;

import java.sql.Connection;
import java.sql.SQLException;

import org.hibernate.HibernateException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.jdbc.Work;

/**
 * Hibernate ORM sample wired to PostgreSQL through HikariCP.
 * Connection settings are read from src/main/resources/hibernate.properties.
 */
public class HibernatePostgreSQLSample {

  public static void main(String[] args) throws HibernateException {
    StandardServiceRegistry ssr = new StandardServiceRegistryBuilder().build();
    Metadata meta = new MetadataSources(ssr).getMetadataBuilder().build();

    try (SessionFactory factory = meta.getSessionFactoryBuilder().build();
         Session session = factory.openSession()) {

      session.doWork(new Work() {
        @Override
        public void execute(Connection con) throws SQLException {
          // Prints the HikariCP proxy class, indicating the pool is wired.
          System.out.println("Connection class: " + con.getClass());
        }
      });
    }
  }
}
