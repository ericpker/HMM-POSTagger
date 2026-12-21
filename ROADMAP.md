# HMM part-of-speech tagger roadmap

Keep each model change small enough to review against hand-calculated examples. Use synthetic tagged sentences and the [JDK 25 test setup](README.md#build-and-test).

## Implemented

- [x] Decode in log space and normalize transitions by the previous tag.
- [x] Give each learner its own transition table. Add checks for training on `cat_NN` and `run_VB` in both orders, including copies taken before the second training.
- [x] Count each observation once, smooth once per spelling and cover reversed sentence order.
- [x] Normalize word emissions within each tag. Check the hand-calculated noun and verb frequencies in [LearnerTest](test/data/LearnerTest.java).
- [x] Route unseen words through the tokenizer and decoder without a database. Cover initial, middle, final and repeated unknown words.
- [x] Provide [local held-out evaluation](README.md#local-evaluation) with a fixed sentence split and a synthetic example.

## Validation

- [x] The [hosted Gradle suite at `1cfc1cc`](https://github.com/ericpker/HMM-POSTagger/actions/runs/50595466864) passed with Temurin 25.0.5 and Gradle 9.9.4. It includes [learner checks](test/data/LearnerTest.java) and [synthetic held-out evaluation](test/hmmTagger/EvaluateTest.java).
- [ ] Run the Java evaluator on the [English PUD comparison](README.md#english-pud-comparison) and record the actual JVM result alongside the independent calculation. Keep corpus files and database settings outside Git.

## Product icon

- [x] Use [the project mark](art/icon.svg) in the README. The icon shows a selected path through a lattice and has been checked at 16, 32 and 48 pixels.
- [ ] Reuse the artwork as the app icon or favicon if a graphical interface ships. The current product runs from a terminal.
