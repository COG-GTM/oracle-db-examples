# oracle-db-examples
This repository stores a variety of examples demonstrating how to use the Oracle Database. 

| Repo/Folder name  | Description |
| ------------- | ------------- |
| [C](./C) | C examples |
| [Multicloud](./Multicloud) | Multicloud examples |
| [apex](./apex) | APEX examples |
| [db-sample-schemas](https://github.com/oracle/db-sample-schemas) | Git submodule of the Oracle Database Sample Schemas |
| [exadata](./exadata) | Exadata examples |
| [java](./java)  | Java examples |
| [javascript](./javascript) | JavaScript examples |
| [json-relational-duality](./json-relational-duality) | JSON Relational Duality examples
| [machine-learning](./machine-learning) | Oracle Machine Learning examples |
| [optimizer](./optimizer) | Oracle Optimizer and Optimizer Stats examples |
| [precompilers](./precompilers) | Oracle Pro\*C and Pro\*COBOL precompiler examples |
| [plsql](./plsql) | PL/SQL examples |
| [python](./python) | Python examples |
| [ruby](./ruby) | Ruby examples |
| [sagas](./sagas) | Sagas examples |
| [security](./security) | Security features examples |
| [spatial](./spatial) | Spatial features examples |
| [sql-firewall](./sql-firewall) | SQL Firewall examples |
| [sql](./sql) | SQL examples |
| [sqldeveloper](./sqldeveloper) | [SQL Developer](http://www.oracle.com/technetwork/developer-tools/sql-developer/) examples |
| [text](./text) | Oracle Text examples |
| [txeventq](./txeventq) | TxEventQ examples |

## Getting started

Each folder is a self-contained example, most with their own README (a few, such as `Multicloud`, only hold the source); there is no top-level build. The general pattern:

### Prerequisites
- Git
- For examples that connect to a database: an Oracle Database (for example [Oracle Database Free](https://www.oracle.com/database/free/) or an Autonomous Database) and its connection details
- The toolchain for the example you pick: JDK 17 or later, and no older than the release its `pom.xml` targets (21 for `java/jdbc-boolean`, 22 for some newer samples); samples that still target Java 7, such as `sagas/CloudBank-DEMO`, build with JDK 11, and samples that enable preview features (`java/jdbcdriver-virtual-threads`, `java/rsi-example`, `java/rsi-atp-vt`) need exactly the JDK release they target and Maven 3.9+ for Java (Gradle examples: use their `gradlew` if they ship it with `gradle/wrapper/gradle-wrapper.jar`, otherwise Gradle 8.x (8.5 or later; some samples do not build on Gradle 9), and build multi-module ones from the folder with `settings.gradle`), Node.js 20+ for most Node.js examples (the few that lock `oracledb` 3.x, such as `javascript/idcs-authentication` and `javascript/files-up-and-down`, need an older Node.js that release supports, up to 12), Python 3 for Python. The Nashorn and MLE examples under `javascript/` run inside the JVM or the database instead; see their READMEs

### Setup
Clone with the `db-sample-schemas` submodule:

```bash
git clone --recurse-submodules https://github.com/COG-GTM/oracle-db-examples.git
cd oracle-db-examples
# already cloned without it:
git submodule update --init
```

### Build and run
Run each block from the repository root.

Java (Maven) examples, for example `java/jdbc-boolean`. It needs Oracle Database 23ai (SQL `BOOLEAN`), the `HQ_EMPLOYEE` table from `java/jdbc-boolean/sql/hq_employee.sql` and the connection settings in `src/main/java/com/oracle/dev/jdbc/QueryWithBooleanDataTypeColumn.java`; set those first:

```bash
cd java/jdbc-boolean
mvn package        # builds target/jdbc-boolean-1.0-SNAPSHOT.jar
mvn exec:java -Dexec.mainClass=com.oracle.dev.jdbc.QueryWithBooleanDataTypeColumn
```

JavaScript (Node.js) examples, for example `javascript/rest-api/part-1-web-server-basics/hr_app` (no database needed for this first part):

```bash
cd javascript/rest-api/part-1-web-server-basics/hr_app
npm ci
node index.js      # serves http://localhost:3000 (set HTTP_PORT to change)
```

Examples that talk to the database read their connection settings from the config file, source constants or environment variables named in their own README or code; set those before running them.

## Documentation
You can find the online documentation of the Oracle Database under: [docs.oracle.com/en/database/](http://docs.oracle.com/en/database/)

## LiveSQL
Some of the examples that you see within this repository can be executed in the free web-based tool: [LiveSQL.oracle.com](https://livesql.oracle.com)

LiveSQL is also an excellent resource for getting started with Oracle Database.

## Dev Gym
If you would like to challenge yourself, you can take quizzes, workouts and classes at: [DevGym.oracle.com](https://devgym.oracle.com)

## Contributing

This project welcomes contributions from the community. Before submitting a pull request, please [review our contribution guide](./CONTRIBUTING.md).

## Security

Please consult the [security guide](./SECURITY.md) for our responsible security vulnerability disclosure process.

## License

You may not use the identified files except in compliance with the
Apache License, Version 2.0 (the "License.")

You may obtain a copy of the License at
http://www.apache.org/licenses/LICENSE-2.0.  A copy of the license is
also reproduced in [LICENSE.txt](./LICENSE.txt).

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or
implied.

See the License for the specific language governing permissions and
limitations under the License.
