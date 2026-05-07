# Java + PostgreSQL examples

This directory contains PostgreSQL ports of the Oracle Java/JDBC examples
that live under [`../java`](../java). The Oracle originals are kept
untouched; everything here is a fresh tree under `java-postgresql/` so the
two can sit side by side.

The samples are written to run against any cloud PostgreSQL instance:
[AWS RDS](https://aws.amazon.com/rds/postgresql/),
[GCP Cloud SQL](https://cloud.google.com/sql/postgresql),
[Azure Database for PostgreSQL](https://azure.microsoft.com/products/postgresql),
[Neon](https://neon.tech),
[Supabase](https://supabase.com), etc. They will also run against a local
PostgreSQL.

## Prerequisites

- Java 21+ (Java 17 also works for everything except the Spring Boot module,
  which targets the latest Spring Boot 3.x line).
- Maven 3.8+.
- A reachable PostgreSQL database (cloud or local).
- Network access to your PostgreSQL host on TCP port 5432 (or whatever port
  your provider uses).

## Building

Each sub-project is an independent Maven project. From any sub-project
directory run:

```bash
mvn -q compile
```

To package an executable jar for the modules that ship a `main` class:

```bash
mvn -q package
```

## Configuring the JDBC URL

The PostgreSQL JDBC URL has the shape:

```
jdbc:postgresql://<host>:<port>/<database>?<options>
```

### Examples

| Provider                          | URL                                                                                                            |
| --------------------------------- | -------------------------------------------------------------------------------------------------------------- |
| Local Postgres                    | `jdbc:postgresql://localhost:5432/postgres?sslmode=prefer`                                                     |
| AWS RDS / Aurora PostgreSQL       | `jdbc:postgresql://mydb.abcd.us-east-1.rds.amazonaws.com:5432/mydb?sslmode=require`                            |
| GCP Cloud SQL (public IP)         | `jdbc:postgresql://<public-ip>:5432/mydb?sslmode=require`                                                      |
| Azure Database for PostgreSQL     | `jdbc:postgresql://my-server.postgres.database.azure.com:5432/mydb?sslmode=require`                            |
| Neon                              | `jdbc:postgresql://ep-xxx.us-east-2.aws.neon.tech/mydb?sslmode=require`                                        |
| Supabase                          | `jdbc:postgresql://db.<ref>.supabase.co:5432/postgres?sslmode=require`                                         |

### TLS / SSL

PostgreSQL TLS is controlled via JDBC URL parameters:

- `sslmode=disable` &mdash; no TLS (only safe for local/dev).
- `sslmode=require` &mdash; TLS required, server certificate **not**
  verified. Most cloud providers accept this with no extra setup.
- `sslmode=verify-ca` &mdash; TLS required, verify the server certificate
  against a known CA bundle.
- `sslmode=verify-full` &mdash; the recommended setting for production.
  Verify the certificate **and** check that the hostname matches the
  certificate's CN/SAN.

When using `verify-ca` or `verify-full` you must also point the driver at
the trust bundle for your provider:

```
jdbc:postgresql://host:5432/db?sslmode=verify-full&sslrootcert=/path/to/ca.pem
```

CA bundles for the major clouds:

- AWS RDS: <https://truststore.pki.rds.amazonaws.com/global/global-bundle.pem>
- GCP Cloud SQL: download the server CA from the instance "Connections"
  page.
- Azure Database for PostgreSQL: <https://learn.microsoft.com/azure/postgresql/single-server/concepts-ssl-connection-security>

### Username / password

Every sample looks for a user/password pair in either a Java constant
(stand-alone JDBC samples) or a properties file
(`application.properties`/`hibernate.properties` for the Spring Boot and
Hibernate modules). Replace the placeholders with the credentials issued by
your PostgreSQL provider before running.

## Mapping from Oracle to PostgreSQL projects

| Oracle source (`java/...`)     | PostgreSQL port (`java-postgresql/...`)   | Notes                                                                                  |
| ------------------------------ | ----------------------------------------- | -------------------------------------------------------------------------------------- |
| `java-jdbc-db23ai-free`        | `java-jdbc-postgresql-free`               | Hello-world JDBC connect.                                                              |
| `jdbc/ConnectionSamples`       | `jdbc/ConnectionSamples`                  | Standard JDBC, `PGSimpleDataSource`, HikariCP-based UCP replacements, `CREATE USER`.   |
| `jdbc/BasicSamples`            | `jdbc/BasicSamples`                       | Statements, prepared statements, PL/pgSQL stored functions, JSON (`jsonb`), arrays, dates, full UCP&rarr;HikariCP migration. |
| `SpringBootApp`                | `SpringBootApp`                           | Spring Boot 3.x using PostgreSQL + the HikariCP pool that ships with Spring Boot.       |
| `hibernate-ucp`                | `hibernate-postgresql`                    | Hibernate ORM 6.x using `org.postgresql.Driver` + `HikariCPConnectionProvider`.         |

## Connection pooling: UCP &rarr; HikariCP

The Oracle samples use Oracle Universal Connection Pool (UCP). UCP is
Oracle-specific and does not work with PostgreSQL. The PostgreSQL ports
use [HikariCP](https://github.com/brettwooldridge/HikariCP) instead.
HikariCP is the default pool used by Spring Boot and is the most widely
adopted JDBC pool for PostgreSQL.

UCP has a slightly larger feature surface than HikariCP. The mapping used
throughout the samples:

| Oracle UCP                          | HikariCP                                                                          |
| ----------------------------------- | --------------------------------------------------------------------------------- |
| `setInitialPoolSize` / `setMinPoolSize` | `setMinimumIdle`                                                                  |
| `setMaxPoolSize`                        | `setMaximumPoolSize`                                                              |
| `setConnectionWaitTimeout` (seconds)    | `setConnectionTimeout` (millis)                                                   |
| `setInactiveConnectionTimeout`          | `setIdleTimeout`                                                                  |
| `setTimeToLiveConnectionTimeout`        | `setMaxLifetime`                                                                  |
| `setAbandonedConnectionTimeout`         | `setLeakDetectionThreshold` (logs warnings only; HikariCP does **not** reclaim)   |
| `setMaxConnectionReuseTime`             | `setMaxLifetime`                                                                  |
| `setMaxConnectionReuseCount`            | _no direct equivalent_ &mdash; use `maxLifetime` to recycle by age instead.       |
| Connection harvesting / labeling        | _no direct equivalent_ &mdash; explained inline in `UCPHarvesting` / `UCPLabeling`. |
| `getConnection(user, password)`         | _no direct equivalent_ &mdash; use one `HikariDataSource` per user (see `UCPMultiUsers`). |
| Pool admin via `UniversalConnectionPoolManager` | `HikariPoolMXBean` for stats, `HikariDataSource.close()` for shutdown.            |

## Sample-specific transformations

A few SQL idioms changed from Oracle to PostgreSQL across all samples:

- `SELECT ... FROM dual` &rarr; drop the `FROM dual` clause.
- `WHERE ROWNUM < N` &rarr; `LIMIT (N - 1)` (PostgreSQL evaluates `LIMIT`
  *after* `ORDER BY`, so the order of clauses matters).
- `NVL(a, b)` &rarr; `COALESCE(a, b)`.
- `SYSDATE` &rarr; `CURRENT_DATE`; `SYSTIMESTAMP` &rarr; `CURRENT_TIMESTAMP`.
- `VARCHAR2(n)` &rarr; `VARCHAR(n)`.
- `NUMBER` &rarr; `INTEGER`, `NUMERIC`, `BIGINT`, etc., depending on the
  precision needed.
- `DECODE(...)` &rarr; `CASE WHEN ... END`.
- Oracle PL/SQL `BEGIN ... END;` blocks &rarr; PL/pgSQL `DO $$ BEGIN ... END $$;`.
- Oracle stored procedures using `OUT` parameters &rarr; PostgreSQL
  `CREATE FUNCTION ... RETURNS TABLE` invoked with `SELECT * FROM fn(...)`.
- Oracle sequences `seq.NEXTVAL` &rarr; `nextval('seq')`.
- Oracle JSON / SODA &rarr; PostgreSQL `jsonb` columns set/read via
  `org.postgresql.util.PGobject`.
- Oracle `VARRAY` &rarr; PostgreSQL native arrays via
  `Connection.createArrayOf("integer", values)` and `java.sql.Array`.
- Oracle `DATE` (which carries a time component) &rarr; PostgreSQL
  `TIMESTAMP` whenever a time component is needed; pure-date columns use
  PostgreSQL `DATE`.

## Connection multiplexing (DRCP &rarr; pgbouncer)

Oracle's Database Resident Connection Pool (DRCP) lets many clients share
a small number of server-side dedicated processes. PostgreSQL has no DRCP,
but the standard answer is [pgbouncer](https://www.pgbouncer.org/) (or
provider-managed equivalents such as RDS Proxy, Azure built-in connection
pooling, or Supabase's `pgbouncer` endpoint). The `DRCPSample` port shows a
plain HikariCP setup with comments explaining how to point the same code at
a pgbouncer endpoint.

## Oracle samples that were NOT migrated

A few examples in `java/jdbc/...` are tightly coupled to Oracle Database
features that have no PostgreSQL equivalent. These were intentionally left
out:

- **Internal driver samples** (`InternalT2Driver`, `InternalT4Driver`):
  exercise the Oracle Database server-side internal driver. PostgreSQL has
  PL/pgSQL functions, not in-process Java stored procedures.
- **Kerberos/SSPI sample** (`GSSAuthSSPIConnectSample`): uses Oracle's
  GSS/SSPI integration. PostgreSQL supports GSSAPI through the `gssapi`
  set of JDBC URL options; the wiring is too provider-specific to
  port literally.
- **Token-auth samples** (`JDBCDBTokenSample`, `UCPDBTokenSample`):
  use OCI/IAM token authentication against Oracle Database. PostgreSQL
  cloud providers expose IAM auth differently (e.g. AWS RDS IAM auth
  with `aws-rds-iam-auth-token-jdbc-helper`); see your provider docs.
- **Sharded-database samples** (Oracle Sharding directives): PostgreSQL
  has no native equivalent. Citus and similar extensions exist but are
  out of scope for these samples.
- **Reactive Streams Ingest (RSI) and Reactive Extensions samples**:
  rely on Oracle-specific reactive APIs. PostgreSQL has the
  [`r2dbc-postgresql`](https://github.com/pgjdbc/r2dbc-postgresql) driver
  for reactive access; it is a separate driver/API, not a port of these
  samples.
- **Sessionless transactions sample**: uses Oracle's sessionless
  transactions feature (XA-like but Oracle-only). No PostgreSQL
  counterpart.

If you need any of the above against PostgreSQL, the relevant ecosystems
to look at are pgbouncer (multiplexing), GSSAPI/IAM JDBC properties
(auth), Citus (sharding), and r2dbc-postgresql (reactive).
