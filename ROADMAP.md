# HMM part-of-speech tagger roadmap

Keep each model change small enough to review against hand-calculated examples. Use synthetic tagged sentences and the [JDK 25 test setup](README.md#build-and-test).

## Now

- [x] Decode in log space and normalize transitions by the previous tag. Keep the existing sentence, decoder and transition tests green.
- [ ] Verify model isolation in one JVM. Train one learner on `cat_NN` and another on `run_VB`. Each model should assign probability 1 to its own starting tag, even after training the other. Repeat in reverse order. Check a copy made before the second training too.
- [ ] If reproduced, give each trained model its own transition state. Verify both learners still decode independently. A reset of shared counts could invalidate the first model.

## Next

- [ ] Train on repeated words and count each observation once. Apply smoothing once per distinct entry and check that training order does not change results.
- [ ] Specify emission probabilities with a tiny corpus and compare against manually computed word frequencies per tag. Keep this separate from transition changes.
- [ ] Define how unseen words reach the decoder. Cover unknown initial, middle and final tokens without a null lookup or database dependency.

## Later

Compare tag accuracy against a documented evaluation split when a corpus with appropriate redistribution rights is available. Keep private training files and database settings outside Git.

## Validation and decisions

The earlier hosted suite passed on JDK 25. The isolation case still needs execution. Run the smallest failing test first, then the complete Gradle suite. No live database or historical corpus is required for model tests.
