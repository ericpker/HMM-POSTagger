<img src="art/icon.svg" alt="" width="48" height="48" align="right">

# HMM part-of-speech tagger

Train a hidden Markov model and tag English text with log-space Viterbi. Run the two commands below from the repository root with **Python 3.10 or newer**. The tagger and tests work offline using just the standard library. They require no installation, administrator access, Java or database.

```sh
python3 -m hmm_tagger tag text_1_train.txt text_1.txt
python3 -m hmm_tagger evaluate test/fixtures/evaluation.txt
```

On Windows, use `py -3` in place of `python3`. The first command trains on the supplied example and prints two sentences. Notice how the word *bank* changes from a noun to a verb.

```text
I_PRP went_VBD to_TO the_DT bank_NN
I_PRP 'm_VBP going_VBG to_TO bank_VB the_DT money_NN
```

Add `--output PATH` to the tag command to create a new UTF-8 file. Choose a destination outside the checkout for private text. The tagger stages the complete file in the destination directory and refuses to overwrite an existing file. On POSIX, use a filesystem that supports hard links. Malformed training pairs and sentences with no complete path fail before it writes any output. Each invocation trains in memory.

## Build and test

Run the suite directly, with site packages disabled.

```sh
python3 -B -S -m unittest -v
```

The suite checks probabilities, the best path against exhaustive enumeration, unseen words, the file interface and held-out evaluation. [GitHub Actions](.github/workflows/test.yml) runs on Linux and Windows for pushes to `main`, pull requests and manual requests. Automatic runs skip Markdown-only changes.

Actions also checks style with Ruff. To reproduce that optional step locally, use a Python development environment such as an activated virtual environment.

```sh
python -m pip install --only-binary=:all: ruff==0.15.0
python -m ruff check .
```

## Training and decoding

Use UTF-8 text with one sentence per line and whitespace-separated `word_TAG` pairs, as in [the synthetic example](test/fixtures/evaluation.txt). Periods also end sentences, so avoid them inside spellings. The last underscore separates spelling and tag. Spellings are case-sensitive. Tags accept either case and must be one of the [36 Penn tags](hmm_tagger/model.py). `START`, `END` and `UNK` are reserved.

For plain text, [the tokenizer](hmm_tagger/text.py) separates punctuation and selected English contractions. Periods and line breaks finish a sentence. For pretokenized text, pass the words directly to the model.

```python
from hmm_tagger import parse_tagged, train

model = train(parse_tagged("cat_NN runs_VBZ. dog_NN sleeps_VBZ"))
assert model.predict(["wolf", "runs"]) == ["NN", "VBZ"]
```

Each learner has its own transition table. For a previous tag, divide the count of each successor by the total outgoing count. Include the start and end transitions once per sentence. An unseen transition has probability zero, so some input lengths have no complete path.

For each ordinary tag, the emission probability is

```text
P(word | tag) = (count(word, tag) + 1) / (count(tag) + vocabulary size + 1)
```

Add one count per distinct spelling and one for a shared unknown bucket. For example, with three spellings and three nouns, a word seen twice as a noun has probability `3/7` under `NN`. An unseen word gets `1/7` under that tag. Unknown tokens keep their original spelling and use the same transitions as known tokens. Viterbi can assign different tags to separate occurrences of the same spelling.

## Local evaluation

Run `python3 -m hmm_tagger evaluate test/fixtures/evaluation.txt` to check the complete evaluation path.

The hand-calculated result for the five invented sentences is

```text
train=4 test=1 correct=2/2 accuracy=100.00% unseen=1 unreachable=0
```

Only `NN VBZ` reaches the end of these two-word sentences. The held-out word `wolf` is unseen. This example checks the evaluation path and gives no estimate of real-world accuracy.

For an appropriately licensed local corpus, replace the input path and keep the file outside Git. Supply at least two sentences. The evaluator takes the first `floor(4 × sentence count / 5)` complete sentences in file order for training and holds out the rest. Keep the input version and order identical across comparisons. Prefer a deduplicated corpus so repeated sentences do not leak across the split.

The evaluator reads the held-out spellings as already tokenized. It compares predicted tags with reference tags and reports correct tokens over all held-out tokens, excluding boundary markers. `unseen` counts token occurrences absent from the training vocabulary. `unreachable` counts sentences with no complete tag path. Every token in such a sentence counts as a miss. The evaluator prints only aggregate results and writes no tagged output.

### English PUD comparison

The Python CLI and an independent calculation agreed on this check. Keep the data outside the checkout.

1. Use the [Universal Dependencies English PUD contributors' release 2.19](https://github.com/UniversalDependencies/UD_English-PUD/tree/r2.19) and its [CC BY-SA 3.0 license](https://github.com/UniversalDependencies/UD_English-PUD/blob/r2.19/LICENSE.txt). The SHA-256 of the original `en_pud-ud-test.conllu` is `befc5e901b58732f2308b1aac5cdd804d938362ab31c9fe400c61c28e8e155d8`.
2. Preserve sentence and token order. Keep rows with integer token IDs and one of the 36 supported Penn tags in column 5 (XPOS). Of 21,180 words, 2,472 have unsupported tags. Encode each case-sensitive spelling from column 2 (FORM) as lowercase hexadecimal UTF-8 bytes so embedded periods survive sentence splitting. Append an underscore and its XPOS tag. Separate tokens by a space and sentences by a newline. All 1,000 sentences remain nonempty and distinct.
3. Use the [evaluation command](#local-evaluation) with this file. The first 800 sentences have 14,855 training tokens. The last 200 have 3,853 test tokens, including 889 unseen spellings counted by occurrence.

The evaluation command reported **2,618 correct (67.95%)**, with no unreachable sentences. Floating-point rounding can break ties between equally likely paths. Here the choice can change one token’s score. A baseline choosing the most frequent training tag for each spelling scored **2,889 (74.98%)**. It uses the most frequent tag overall for unseen spellings and breaks ties by the lowest tag index.

This fixed split checks the project’s evaluator. The [upstream guidance](https://github.com/UniversalDependencies/UD_English-PUD/blob/r2.19/README.md#introduction) recommends ten folds for training experiments. Training on the other 900 sentences with `train` and calling `model.predict` on each held-out block of 100 consecutive sentences gave 12,404/18,708 correct (66.30%) for the Python model and 14,042/18,708 (75.06%) for the baseline. Scores are pooled over tokens. These figures apply only to the filtered corpus. The comparison measures the Python implementation and makes no claim about a Java run on this dataset.

## Optional Java reference

The previous implementation, Gradle build and JUnit tests remain in place for comparison. [The reference test run](https://github.com/ericpker/HMM-POSTagger/actions/runs/50595466864) used JDK 25 and Gradle 9.9.4 at `1cfc1cc`. The Eclipse files retain older settings. On an environment with those build tools, these commands use only the synthetic example and require no database.

```sh
gradle test
java -cp build/classes/java/main hmmTagger.Evaluate test/fixtures/evaluation.txt
```

### Local database configuration

Only the separate legacy Java application writes to MySQL. The Python package never connects to it.

For the legacy `data.DataManager` application, use a disposable working directory containing copies of the sample text and training inputs. Set these environment variables in the local launch environment. Keep the password separate from the JDBC URL and out of tracked configuration and command history.

| Variable | Value |
| --- | --- |
| `HMM_DB_URL` | JDBC connection URL for a disposable MySQL database |
| `HMM_DB_USER` | Database user for this test |
| `HMM_DB_PASSWORD` | Password supplied privately at runtime |

Missing settings stop startup. The SQL expects an existing `penntag` schema, including `partofspeech` and `word`. Inspect the queries and driver compatibility before running. No schema provisioning or live database test is included.
