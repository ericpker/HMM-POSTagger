"""User-facing checks with the shipped fixtures and disposable files only."""
from pathlib import Path
import os
import subprocess
import sys
import tempfile
import unittest
from unittest.mock import patch

from hmm_tagger import evaluate
from hmm_tagger.__main__ import _save

ROOT = Path(__file__).resolve().parent


class CommandTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.training = self.root / "train me.txt"
        self.source = self.root / "plain input.txt"
        self.output = self.root / "tagged output.txt"

    def cli(self, *args, ok=True):
        result = subprocess.run(
            [sys.executable, "-B", "-S", "-m", "hmm_tagger", *args],
            cwd=ROOT, capture_output=True, encoding="utf-8", timeout=15,
        )
        if ok:
            self.assertEqual(result.returncode, 0, result.stderr)
            self.assertEqual(result.stderr, "")
            return result.stdout
        self.assertNotEqual(result.returncode, 0)
        self.assertEqual(result.stdout, "")
        self.assertNotIn("Traceback", result.stderr)
        self.assertNotIn("private", result.stderr)
        return result.stderr

    def test_existing_bank_example(self):
        expected = (ROOT / "text_1_tagged.txt").read_text(encoding="utf-8")
        output = self.cli("tag", "text_1_train.txt", "text_1.txt")
        self.assertEqual(output.splitlines(), [row.rstrip() for row in expected.splitlines()])

    def test_unknowns_in_every_position_and_exclusive_output(self):
        self.training.write_text("the_DT cat_NN runs_VBZ", encoding="utf-8")
        self.source.write_text("a cat runs.\nthe otter runs. the cat walks. 同 同 同.", encoding="utf-8")
        expected = ("a_DT cat_NN runs_VBZ\nthe_DT otter_NN runs_VBZ\n"
                    "the_DT cat_NN walks_VBZ\n同_DT 同_NN 同_VBZ\n")
        args = ("tag", self.training, self.source)
        self.assertEqual(self.cli(*args), expected)
        self.assertEqual(self.cli(*args, "--output", self.output), "")
        if os.name == "posix":
            self.assertEqual(self.output.stat().st_mode & 0o077, 0)
        self.source.write_text("the second runs.", encoding="utf-8")
        self.cli(*args, "--output", self.output, ok=False)
        self.assertEqual(self.output.read_text(encoding="utf-8"), expected)
        self.cli(*args, "--output", self.training, ok=False)
        self.assertEqual(self.training.read_text(encoding="utf-8"), "the_DT cat_NN runs_VBZ")

    def test_late_unreachable_sentence_leaves_no_partial_result(self):
        self.training.write_text("cat_NN runs_VBZ", encoding="utf-8")
        self.source.write_text("private runs. alone.", encoding="utf-8")
        args = ("tag", self.training, self.source)
        self.assertIn("END", self.cli(*args, ok=False))
        self.cli(*args, "--output", self.output, ok=False)
        self.assertFalse(self.output.exists())

    def test_bad_data_and_empty_training(self):
        self.source.write_text("private", encoding="utf-8")
        args = ("tag", self.training, self.source)
        self.cli(*args, ok=False)
        for data in (b"", b"private_START", b"private_NN\nmalformed", b"private\xff_NN"):
            self.training.write_bytes(data)
            self.cli(*args, "--output", self.output, ok=False)
            self.assertFalse(self.output.exists())
        self.training.write_bytes(b"private_NN")
        self.source.write_bytes(b"private\xff")
        self.cli(*args, ok=False)

    def test_interrupted_write_allows_retry(self):
        for failure in (OSError("full"), KeyboardInterrupt()):
            with self.subTest(failure=type(failure)), patch("os.fsync", side_effect=failure):
                with self.assertRaises(type(failure)):
                    _save(self.output, b"partial")
                self.assertEqual(list(self.root.iterdir()), [])
        _save(self.output, b"complete")
        self.assertEqual(self.output.read_bytes(), b"complete")

    def test_concurrent_output_is_never_replaced(self):
        def other_writer(_):
            with self.output.open("xb") as handle:
                handle.write(b"first")

        with patch("os.fsync", side_effect=other_writer), self.assertRaises(ValueError):
            _save(self.output, b"second")
        self.assertEqual(self.output.read_bytes(), b"first")
        self.assertEqual(list(self.root.iterdir()), [self.output])

    def test_library_rejects_invalid_held_out_tokens(self):
        for pair in (("cat", "START"), ("", "NN"), ("cat", "NN", "extra"), ("cat",)):
            with self.subTest(pair=pair), self.assertRaises(ValueError):
                evaluate([[("dog", "NN")], [pair]])

    def test_existing_evaluation_and_held_out_tokenization(self):
        self.assertEqual(self.cli("evaluate", "test/fixtures/evaluation.txt"),
                         "train=4 test=1 correct=2/2 accuracy=100.00% unseen=1 unreachable=0\n")
        self.training.write_text("wanna_VB\n" * 4 + "gonna_VB", encoding="utf-8")
        self.assertEqual(self.cli("evaluate", self.training),
                         "train=4 test=1 correct=1/1 accuracy=100.00% unseen=1 unreachable=0\n")

    def test_mistagged_and_unreachable_tokens_count_as_misses(self):
        self.training.write_text("cat_NN runs_VBZ\n" * 4 + "wolf_NN runs_NN\ncat_NN", encoding="utf-8")
        self.assertEqual(self.cli("evaluate", self.training),
                         "train=4 test=2 correct=1/3 accuracy=33.33% unseen=1 unreachable=1\n")

    def test_evaluation_requires_training_and_test_data(self):
        self.cli("evaluate", ok=False)
        for text in ("", "private_NN\n  ", "private_NN\nprivate_UNKNOWN"):
            self.training.write_text(text, encoding="utf-8")
            self.cli("evaluate", self.training, ok=False)

    def test_percentages_round_half_up_like_the_reference(self):
        corpus = [[("cat", "NN")]] * 128 + [[("cat", "NN")]] + [[("cat", "VB")]] * 31
        self.assertIn("correct=1/32 accuracy=3.13%", str(evaluate(corpus)))
