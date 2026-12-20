# HMM part-of-speech tagger

This Java project uses a MySQL JDBC driver and the Penn tag set. Rebuild from `src/` after checkout. The main class is `data.DataManager`. Use a disposable working directory containing copies of the sample text and training inputs. Running the program writes tagged output and performs SQL inserts.

## Build and test

[GitHub Actions](.github/workflows/test.yml) runs on pushes to `main`, pull requests and manual requests. Automatic runs skip changes limited to Markdown files (`*.md`).

The Eclipse project files retain legacy Java settings. Use the Gradle build as the source of truth.

Use JDK 25 LTS and Gradle 9.9.4. Run `gradle test` from the repository root.
This compiles the existing Eclipse sources in `src/` and runs JUnit 6 tests
in `test/` without connecting to MySQL or using a training corpus.

## Local database configuration

Set these environment variables in the local launch environment. Keep the password separate from the JDBC URL and out of tracked configuration and command history.

| Variable | Value |
| --- | --- |
| `HMM_DB_URL` | JDBC connection URL for a disposable MySQL database |
| `HMM_DB_USER` | Database user for this test |
| `HMM_DB_PASSWORD` | Password supplied privately at runtime |

Missing settings stop startup. The SQL expects an existing `penntag` schema, including `partofspeech` and `word`. Inspect the queries and driver compatibility before running. No schema provisioning or live database test is included.
