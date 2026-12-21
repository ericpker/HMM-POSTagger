"""Train a first-order hidden Markov model on Penn-tagged sentences."""

from collections import Counter, defaultdict
from collections.abc import Iterable, Sequence


TAGS = tuple(
    "CC CD DT EX FW IN JJ JJR JJS LS MD NN NNS NNP NNPS PDT POS PRP PRP$ "
    "RB RBR RBS RP SYM TO UH VB VBD VBG VBN VBP VBZ WDT WP WP$ WRB".split()
)


def train(sentences: Iterable[Sequence[tuple[str, str]]]) -> "Model":
    """Count each tagged occurrence and both sentence boundaries once."""
    words = defaultdict(Counter)
    outgoing = defaultdict(Counter)
    for sentence in sentences:
        previous = "START"
        for pair in sentence:
            match pair:
                case (str(word), str(tag)) if word and tag in TAGS:
                    words[word][tag] += 1
                    outgoing[previous][tag] += 1
                    previous = tag
                case _:
                    raise ValueError("Expected a spelling and a Penn tag")
        if previous == "START":
            raise ValueError("Expected a nonempty training sentence")
        outgoing[previous]["END"] += 1
    return Model(words, outgoing)


class Model:
    def __init__(self, words, outgoing):
        self._words = words
        self._denominators = {}
        self._transitions = {}
        for previous in ("START", *TAGS):
            row = outgoing[previous]
            total = row.total()
            # Every ordinary tag emits one word and has one outgoing edge.
            if previous != "START":
                self._denominators[previous] = total + len(words) + 1
            for tag, count in row.items():
                self._transitions[previous, tag] = count / total

    def knows(self, word: str) -> bool:
        return word in self._words

    def transition(self, previous_tag: str, current_tag: str) -> float:
        return self._transitions.get((previous_tag, current_tag), 0.0)

    def emission(self, word: str, tag: str) -> float:
        """Add one count per spelling plus one for all unseen words."""
        if tag not in self._denominators:
            return 0.0
        count = self._words.get(word, {}).get(tag, 0)
        return (count + 1) / self._denominators[tag]
