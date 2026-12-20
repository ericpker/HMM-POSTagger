<img src="art/icon.svg" alt="" width="48" height="48" align="right">

# HMM part-of-speech tagger

This Java project trains a hidden Markov model on Penn-tagged sentences and decodes with log-space Viterbi. Tests and held-out evaluation work offline without MySQL. The legacy `data.DataManager` application writes tagged output and performs SQL inserts.

## Build and test

[GitHub Actions](.github/workflows/test.yml) runs on pushes to `main`, pull requests and manual requests. Automatic runs skip changes limited to Markdown files (`*.md`).

The Eclipse project files retain legacy Java settings. Use the Gradle build as the source of truth. Run these commands with JDK 25 LTS and Gradle 9.9.4 from the repository root.

```bash
gradle test --tests data.LearnerTest
gradle test
```

The first command checks training, isolation and unknown words. The full JUnit 6 suite includes the decoder's exhaustive two-tag checks and the synthetic evaluation example. It needs no external corpus or database.

## Training and decoding

Use UTF-8 text with one sentence per line and whitespace-separated `word_TAG` pairs, as in [the synthetic example](test/fixtures/evaluation.txt). Periods also end sentences, so avoid them inside spellings. The last underscore separates spelling and tag. Spellings are case-sensitive. Tags accept either case and must be one of the [36 Penn tags](src/pennTagSet/PartOfSpeech.java). `START`, `END` and `UNK` are reserved.

Each learner has its own transition table. For a previous tag, divide the count of each successor by the total outgoing count. Include the start and end transitions once per sentence. An unseen transition has probability zero, so some input lengths have no complete path.

For each ordinary tag, the emission probability is

```text
P(word | tag) = (count(word, tag) + 1) / (count(tag) + vocabulary size + 1)
```

Add one count per distinct spelling and one for a shared unknown bucket. For example, with three spellings and three nouns, a word seen twice as a noun has probability `3/7` under `NN`. An unseen word gets `1/7` under that tag. Unknown tokens keep their original spelling and use the same transitions as known tokens. Viterbi can assign different tags to separate occurrences of the same spelling.

## Local evaluation

Run this smoke check after `gradle test`.

```bash
java -cp build/classes/java/main hmmTagger.Evaluate test/fixtures/evaluation.txt
```

With only a JDK available, the same smoke check can run from a temporary build directory in Bash.

```bash
(
  set -e
  classes=$(mktemp -d)
  trap 'rm -rf -- "$classes"' EXIT
  javac -d "$classes" src/*/*.java
  java -cp "$classes" hmmTagger.Evaluate test/fixtures/evaluation.txt
)
```

The hand-calculated result for the five invented sentences is

```text
train=4 test=1 correct=2/2 accuracy=100.00% unseen=1 unreachable=0
```

Only `NN VBZ` reaches the end of these two-word sentences. The held-out word `wolf` is unseen. This example checks the evaluation path and gives no estimate of real-world accuracy.

For an appropriately licensed local corpus, replace the input path and keep the file outside Git. Supply at least two sentences. The evaluator takes the first `floor(4 × sentence count / 5)` complete sentences in file order for training and holds out the rest. Keep the input version and order identical across comparisons. Prefer a deduplicated corpus so repeated sentences do not leak across the split.

The evaluator reads the held-out spellings as already tokenized. It compares predicted tags with reference tags and reports correct tokens over all held-out tokens, excluding boundary markers. `unseen` counts token occurrences absent from the training vocabulary. `unreachable` counts sentences with no complete tag path. Every token in such a sentence counts as a miss. The evaluator prints only aggregate results and writes no tagged output.

## Local database configuration

For the legacy `data.DataManager` application, use a disposable working directory containing copies of the sample text and training inputs. Set these environment variables in the local launch environment. Keep the password separate from the JDBC URL and out of tracked configuration and command history.

| Variable | Value |
| --- | --- |
| `HMM_DB_URL` | JDBC connection URL for a disposable MySQL database |
| `HMM_DB_USER` | Database user for this test |
| `HMM_DB_PASSWORD` | Password supplied privately at runtime |

Missing settings stop startup. The SQL expects an existing `penntag` schema, including `partofspeech` and `word`. Inspect the queries and driver compatibility before running. No schema provisioning or live database test is included.
