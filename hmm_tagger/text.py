"""Penn-tagged training sentences and the original English token boundaries."""
import re

from .model import TAGS

_BOUNDARY = re.compile(r"[.\r\n]+")
_PUNCTUATION = str.maketrans({c: f" {c} " for c in '`!@#$%^&*()+={}[]|:;"<,>?/'})
_CONTRACTION = re.compile(r"'m|'s|n't|(?<=\b(?:[Gg]on|[Ww]an))na\b", re.ASCII)


def parse_tagged(text: str) -> list[list[tuple[str, str]]]:
    """Split at the final underscore so spellings can contain underscores."""
    sentences = []
    for line in _BOUNDARY.split(text):
        sentence = []
        for token in line.split():
            word, _, tag = token.rpartition("_")
            tag = tag.upper()
            if not word or tag not in TAGS:
                raise ValueError("Expected word_TAG pairs with a supported Penn tag.")
            sentence.append((word, tag))
        if sentence:
            sentences.append(sentence)
    return sentences


def tokenize(text: str) -> list[list[str]]:
    """Split plain text for tagging only. Held-out sentences are already tokenized."""
    separated = _CONTRACTION.sub(r" \g<0>", text.translate(_PUNCTUATION))
    return [line.split() for line in _BOUNDARY.split(separated) if line.strip()]
