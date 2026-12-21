"""Penn-tagged training sentences and the original English token boundaries."""
import re

from .model import TAGS

_BOUNDARY = re.compile(r"[.\r\n]+")
_SPACE = re.compile(r"\s+", re.ASCII)
# Java String.strip also trims Unicode spaces, except nonbreaking spaces.
_EDGES = ("\t\n\v\f\r\x1c\x1d\x1e\x1f \u1680\u2000\u2001\u2002\u2003\u2004\u2005"
          "\u2006\u2008\u2009\u200a\u2028\u2029\u205f\u3000")
_PUNCTUATION = str.maketrans({c: f" {c} " for c in '`!@#$%^&*()+={}[]|:;"<,>?/'})
_CONTRACTION = re.compile(r"'m|'s|n't|(?<=\b(?:[Gg]on|[Ww]an))na\b", re.ASCII)


def _sentences(text: str):
    for line in _BOUNDARY.split(text):
        stripped = line.strip(_EDGES)
        if stripped:
            yield _SPACE.split(stripped)


def parse_tagged(text: str) -> list[list[tuple[str, str]]]:
    """Split at the final underscore so spellings can contain underscores."""
    sentences = []
    for tokens in _sentences(text):
        sentence = []
        for token in tokens:
            word, _, tag = token.rpartition("_")
            tag = tag.upper()
            if not word or tag not in TAGS:
                raise ValueError("Expected word_TAG pairs with a supported Penn tag.")
            sentence.append((word, tag))
        sentences.append(sentence)
    return sentences


def tokenize(text: str) -> list[list[str]]:
    """Split plain text for tagging only. Held-out sentences are already tokenized."""
    separated = _CONTRACTION.sub(r" \g<0>", text.translate(_PUNCTUATION))
    return list(_sentences(separated))
