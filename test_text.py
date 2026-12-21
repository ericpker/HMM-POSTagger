"""Training and plain text should follow the existing Penn-tagged file convention."""
import unittest

from hmm_tagger.text import parse_tagged, tokenize


class TrainingText(unittest.TestCase):
    def test_nonbreaking_spaces_survive_the_legacy_reader(self):
        for space in ("\u00a0", "\u2007", "\u202f"):
            spelling = "blue" + space + "sky"
            self.assertEqual(parse_tagged("\u2003" + spelling + "_NN\t"), [[(spelling, "NN")]])
            self.assertEqual(tokenize(spelling + ". " + space + " "), [[spelling], [space]])
        self.assertEqual(tokenize("\u2003\t.\n"), [])

    def test_periods_newlines_blanks_and_underscores(self):
        self.assertEqual(
            parse_tagged("   \n sea_lion_nn\tSea_lion_VB..\r\nI_prp  left_VBD. it_prp$ \n"),
            [[("sea_lion", "NN"), ("Sea_lion", "VB")],
             [("I", "PRP"), ("left", "VBD")], [("it", "PRP$")]],
        )
        self.assertEqual(parse_tagged(" \t.\r\n "), [])

    def test_bad_or_reserved_tags_reject_the_whole_corpus(self):
        for token in ("word", "_NN", "word_", "word_XX", "x_START", "x_end", "x_UnK"):
            with self.subTest(token=token), self.assertRaises(ValueError):
                parse_tagged(f"valid_JJ\n{token}\nother_JJ")


class PlainText(unittest.TestCase):
    def test_tokenize_preserves_spelling_and_sentence_boundaries(self):
        self.assertEqual(
            tokenize("  I'm here.  \n\nThey don't know.\r\nCat's toy?!  Café-au-lait_2.."),
            [["I", "'m", "here"], ["They", "do", "n't", "know"],
             ["Cat", "'s", "toy", "?", "!", "Café-au-lait_2"]],
        )
        self.assertEqual(tokenize(".\n  \r\n"), [])

    def test_only_whole_gonna_and_wanna_split(self):
        self.assertEqual(
            tokenize("banana. arena. China. pigonna. wanna-be. gonna. Wanna!"),
            [["banana"], ["arena"], ["China"], ["pigonna"], ["wan", "na-be"],
             ["gon", "na"], ["Wan", "na", "!"]],
        )

    def test_punctuation_does_not_eat_neighbors(self):
        self.assertEqual(
            tokenize('A"b"[x+y]{a,b}:$70%. next/one.'),
            [["A", '"', "b", '"', "[", "x", "+", "y", "]", "{", "a", ",", "b", "}",
              ":", "$", "70", "%"], ["next", "/", "one"]],
        )
