import unittest
from itertools import product

from hmm_tagger.model import TAGS, train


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
