import unittest
from itertools import pairwise, product

from hmm_tagger.model import TAGS, NoPathError, train


CORPUS = [
    [("a", "NN"), ("a", "NN"), ("b", "VB")],
    [("a", "NN"), ("b", "VB"), ("a", "VB")],
    [("b", "VB"), ("b", "NN"), ("b", "VB")],
    [("a", "NN")],
]


class TrainingTests(unittest.TestCase):
    def test_transitions_include_one_start_and_end_per_sentence(self):
        model = train(iter(CORPUS))
        self.assertEqual(model.transition("START", "NN"), 3 / 4)
        self.assertEqual(model.transition("NN", "NN"), 1 / 5)
        self.assertEqual(model.transition("NN", "VB"), 3 / 5)
        self.assertEqual(model.transition("VB", "END"), 3 / 5)
        for tag in ("START", *TAGS, "END"):
            total = sum(model.transition(tag, to) for to in (*TAGS, "END"))
            self.assertAlmostEqual(total, 1 if tag in ("START", "NN", "VB") else 0)

    def test_smoothing_reserves_one_shared_unknown_bucket(self):
        model = train([
            [("bank", "NN"), ("bank", "NN"), ("river", "NN")],
            [("bank", "VB"), ("run", "VB")],
        ])
        self.assertEqual(model.emission("bank", "NN"), 3 / 7)
        self.assertEqual(model.emission("river", "NN"), 2 / 7)
        self.assertEqual(model.emission("run", "NN"), 1 / 7)
        self.assertEqual(model.emission("bank", "VB"), 2 / 6)
        self.assertEqual(model.emission("Bank", "VB"), 1 / 6)
        for tag in TAGS:
            total = sum(model.emission(w, tag) for w in ("bank", "river", "run", "Bank"))
            self.assertAlmostEqual(total, 1)
            self.assertEqual(model.emission("Bank", tag), model.emission("other", tag))
        self.assertEqual(model.emission("bank", "START"), 0)
        self.assertEqual(model.emission("Bank", "END"), 0)
        self.assertTrue(model.knows("bank"))
        self.assertFalse(model.knows("Bank"))

    def test_sentence_order_does_not_change_counts(self):
        forward = train(CORPUS)
        reverse = train(reversed(CORPUS))
        for a, b in product(("START", *TAGS, "END"), repeat=2):
            self.assertEqual(forward.transition(a, b), reverse.transition(a, b))
        for word, tag in product(("a", "b", "c"), TAGS):
            self.assertEqual(forward.emission(word, tag), reverse.emission(word, tag))

    def test_invalid_training_data_does_not_leak_into_errors(self):
        bad = [
            [], ["private"], [None], [("private",)], [("private", "NN", 0)],
            [("", "NN")], [(1, "NN")], [("private", None)],
        ]
        for tag in ("nn", "START", "END", "UNK", "XX"):
            bad.append([("private", tag)])
        for sentence in bad:
            with self.subTest(sentence=sentence):
                with self.assertRaises(ValueError) as error:
                    train([sentence])
                self.assertNotIn("private", str(error.exception))


def path_weight(words, path):
    # In CORPUS each tag occurs five times. All paths of length n have
    # denominator 4 * (8 * 5)**n, so integer numerators compare exactly.
    weight = {"NN": 3, "VB": 1}[path[0]]
    for word, tag in zip(words, path, strict=True):
        weight *= 5 if (word, tag) in (("a", "NN"), ("b", "VB")) else 2
    for edge in pairwise((*path, "END")):
        weight *= 3 if edge in (("NN", "VB"), ("VB", "END")) else 1
    return weight


class DecoderTests(unittest.TestCase):
    def test_all_126_short_inputs_against_exhaustive_search(self):
        model = train(CORPUS)
        for length in range(1, 7):
            for words in product("ab", repeat=length):
                with self.subTest(words=words):
                    paths = product(("NN", "VB"), repeat=length)
                    best = max(path_weight(words, path) for path in paths)
                    self.assertEqual(path_weight(words, model.predict(words)), best)

    def test_end_transition_decides_a_single_word(self):
        # Before END the weights for b are 6 (NN) and 5 (VB).
        # The final transition gives 6 (NN) and 15 (VB).
        self.assertEqual(train(CORPUS).predict(["b"]), ["VB"])

    def test_later_evidence_changes_the_first_tag(self):
        model = train([[("cat", "NN")] * 2] * 2 + [[("run", "VB")] * 2])
        self.assertEqual(model.predict(["unknown", "cat"]), ["NN", "NN"])
        self.assertEqual(model.predict(["unknown", "run"]), ["VB", "VB"])

    def test_ties_follow_penn_order_including_backpointers(self):
        # NNS precedes NNP in the Penn table, even in reverse training order.
        pairs = product(("NNP", "NNS"), repeat=2)
        model = train([[("x", first), ("x", second)] for first, second in pairs])
        self.assertEqual(model.predict(["x", "x"]), ["NNS", "NNS"])

    def test_repeated_spellings_are_independent(self):
        model = train([[("same", "DT"), ("same", "NN"), ("same", "VBZ")]])
        for word in ("same", "unseen"):
            self.assertEqual(model.predict([word] * 3), ["DT", "NN", "VBZ"])
        self.assertFalse(model.knows("unseen"))

    def test_models_are_independent_in_both_training_orders(self):
        noun, verb = ("cat", "NN"), ("run", "VB")
        for first, second in ((noun, verb), (verb, noun)):
            a = train([[first]])
            b = train([[second]])
            self.assertEqual(a.predict([first[0]]), [first[1]])
            self.assertEqual(b.predict([second[0]]), [second[1]])
            self.assertFalse(a.knows(second[0]))

    def test_long_sentence_does_not_underflow(self):
        model = train([[("cat", "NN"), ("cat", "NN")]])
        self.assertEqual(model.predict(["unknown"] * 2000), ["NN"] * 2000)

    def test_empty_input_and_unreachable_sentences(self):
        model = train([[("cat", "NN"), ("runs", "VBZ")]])
        self.assertEqual(model.predict([]), [])
        for length in (1, 3):
            with self.assertRaises(NoPathError):
                model.predict(["unknown"] * length)
        self.assertEqual(model.predict(["cat", "runs"]), ["NN", "VBZ"])
        with self.assertRaises(NoPathError):
            train([]).predict(["cat"])
