-- JDBCSampleData.sql
--
-- PostgreSQL port of the Oracle JDBCSampleData.sql script.
--
-- Creates a sample schema used by the JDBC code samples in this directory.
-- Run this script as a PostgreSQL superuser (or from psql -U postgres).

-- Create a new role "testuser" used by all JDBC samples.
CREATE USER testuser WITH PASSWORD 'testuser123';

-- Grant database-level privileges. Adjust the database name to match your
-- environment.
-- GRANT CONNECT ON DATABASE mydb TO testuser;
GRANT ALL PRIVILEGES ON SCHEMA public TO testuser;

-- Switch the current session to operate as testuser.
SET ROLE testuser;

-- General DEPT table for other code samples.
CREATE TABLE DEPT
   (DEPTNO SMALLINT CONSTRAINT PK_DEPT PRIMARY KEY,
    DNAME  VARCHAR(14),
    LOC    VARCHAR(13));

-- Populate the table DEPT with a few records.
INSERT INTO DEPT VALUES (10, 'ACCOUNTING', 'NEW YORK');
INSERT INTO DEPT VALUES (20, 'RESEARCH',   'DALLAS');
INSERT INTO DEPT VALUES (30, 'SALES',      'CHICAGO');
INSERT INTO DEPT VALUES (40, 'OPERATIONS', 'BOSTON');

-- General EMP table for other code samples.
CREATE TABLE EMP
   (EMPNO    INTEGER       CONSTRAINT PK_EMP PRIMARY KEY,
    ENAME    VARCHAR(10),
    JOB      VARCHAR(9),
    MGR      INTEGER,
    HIREDATE DATE,
    SAL      NUMERIC(7, 2),
    COMM     NUMERIC(7, 2),
    DEPTNO   SMALLINT      CONSTRAINT FK_DEPTNO REFERENCES DEPT);

INSERT INTO EMP VALUES (7369, 'SMITH',  'CLERK',     7902, DATE '1980-12-17',  800,  NULL, 20);
INSERT INTO EMP VALUES (7499, 'ALLEN',  'SALESMAN',  7698, DATE '1981-02-20', 1600,   300, 30);
INSERT INTO EMP VALUES (7521, 'WARD',   'SALESMAN',  7698, DATE '1981-02-22', 1250,   500, 30);
INSERT INTO EMP VALUES (7566, 'JONES',  'MANAGER',   7839, DATE '1981-04-02', 2975,  NULL, 20);
INSERT INTO EMP VALUES (7654, 'MARTIN', 'SALESMAN',  7698, DATE '1981-09-28', 1250,  1400, 30);
INSERT INTO EMP VALUES (7698, 'BLAKE',  'MANAGER',   7839, DATE '1981-05-01', 2850,  NULL, 30);
INSERT INTO EMP VALUES (7782, 'CLARK',  'MANAGER',   7839, DATE '1981-06-09', 2450,  NULL, 10);
INSERT INTO EMP VALUES (7788, 'SCOTT',  'ANALYST',   7566, DATE '1987-04-19', 3000,  NULL, 20);
INSERT INTO EMP VALUES (7839, 'KING',   'PRESIDENT', NULL, DATE '1981-11-17', 5000,  NULL, 10);
INSERT INTO EMP VALUES (7844, 'TURNER', 'SALESMAN',  7698, DATE '1981-09-08', 1500,     0, 30);
INSERT INTO EMP VALUES (7876, 'ADAMS',  'CLERK',     7788, DATE '1987-05-23', 1100,  NULL, 20);
INSERT INTO EMP VALUES (7900, 'JAMES',  'CLERK',     7698, DATE '1981-12-03',  950,  NULL, 30);
INSERT INTO EMP VALUES (7902, 'FORD',   'ANALYST',   7566, DATE '1981-12-03', 3000,  NULL, 20);
INSERT INTO EMP VALUES (7934, 'MILLER', 'CLERK',     7782, DATE '1982-01-23', 1300,  NULL, 10);

-- Used in the PLSQLSample.java code sample.
CREATE TABLE PLSQL_JDBC_SAMPLE
    (NUM        INTEGER     NOT NULL,
     NAME       VARCHAR(20) NOT NULL,
     INSERTEDBY VARCHAR(20));

-- Used in DateTimeStampSample.java code sample.
-- Oracle's DATE includes time; PostgreSQL DATE does not. We use TIMESTAMP
-- for the date-of-birth and date-of-leaving columns instead.
CREATE TABLE EMP_DATE_JDBC_SAMPLE
   (EMP_ID              INTEGER PRIMARY KEY,
    DATE_OF_BIRTH       DATE,
    DATE_OF_JOINING     TIMESTAMPTZ,
    DATE_OF_RESIGNATION TIMESTAMPTZ,
    DATE_OF_LEAVING     TIMESTAMP);

-- Used in JSONBasicSample.java code sample. PostgreSQL has a native JSON
-- type (jsonb is generally preferred over json).
CREATE TABLE JSON_EMP_JDBC_SAMPLE
   (EMP_ID            UUID NOT NULL PRIMARY KEY DEFAULT gen_random_uuid(),
    DATE_LOADED       TIMESTAMPTZ,
    EMPLOYEE_DOCUMENT JSONB);

INSERT INTO JSON_EMP_JDBC_SAMPLE (DATE_LOADED, EMPLOYEE_DOCUMENT) VALUES
  (CURRENT_TIMESTAMP, '{"employee_number": 1, "employee_name": "John Doe",      "salary": 2000}'),
  (CURRENT_TIMESTAMP, '{"employee_number": 2, "employee_name": "Jane Doe",      "salary": 2010}'),
  (CURRENT_TIMESTAMP, '{"employee_number": 3, "employee_name": "John Smith",    "salary": 3000, "sons":[{"name":"Angie"},{"name":"Linda"}]}'),
  (CURRENT_TIMESTAMP, '{"employee_number": 3, "employee_name": "Jane Williams", "salary": 1000, "sons":[{"name":"Rosie"}]}');

-- Commit the changes.
COMMIT;

-- For cleanup:
-- DROP TABLE PLSQL_JDBC_SAMPLE;
-- DROP TABLE JSON_EMP_JDBC_SAMPLE;
-- DROP TABLE EMP_DATE_JDBC_SAMPLE;
-- DROP TABLE EMP;
-- DROP TABLE DEPT;
