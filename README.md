# HMM part-of-speech tagger

This Java project uses Eclipse, a MySQL JDBC driver and the Penn tag set. Rebuild from `src/` after checkout. The main class is `data.DataManager`. Use a disposable working directory containing copies of the sample text and training inputs. Running the program writes tagged output and performs SQL inserts.

## Build and test

Use JDK 17 and Gradle 8.14.3. Run `gradle test` from the repository root.
This compiles the existing Eclipse sources in `src/` and runs JUnit 5 tests
in `test/` without connecting to MySQL or using a training corpus.

## Local database configuration

Set these environment variables in the local launch environment. Keep the password separate from the JDBC URL and out of tracked configuration and command history.

| Variable | Value |
| --- | --- |
| `HMM_DB_URL` | JDBC connection URL for a disposable MySQL database |
| `HMM_DB_USER` | Database user for this test |
| `HMM_DB_PASSWORD` | Password supplied privately at runtime |

Missing settings stop startup. The SQL expects an existing `penntag` schema, including `partofspeech` and `word`. Inspect the queries and driver compatibility before running. No schema provisioning or live database test is included.
