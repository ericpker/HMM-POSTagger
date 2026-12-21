"""Train a first-order hidden Markov model on Penn-tagged sentences."""

from collections import Counter, defaultdict
from collections.abc import Iterable, Sequence
from math import inf, log


TAGS = tuple(
    "CC CD DT EX FW IN JJ JJR JJS LS MD NN NNS NNP NNPS PDT POS PRP PRP$ "
    "RB RBR RBS RP SYM TO UH VB VBD VBG VBN VBP VBZ WDT WP WP$ WRB".split()
)


def checked_pair(pair) -> tuple[str, str]:
    match pair:
        case (str(word), str(tag)) if word and tag in TAGS:
            return word, tag
        case _:
            raise ValueError("Expected a spelling and a Penn tag")


def train(sentences: Iterable[Sequence[tuple[str, str]]]) -> "Model":
    """Count each tagged occurrence and both sentence boundaries once."""
    words = defaultdict(Counter)
    outgoing = defaultdict(Counter)
    for sentence in sentences:
        previous = "START"
        for pair in sentence:
            word, tag = checked_pair(pair)
            words[word][tag] += 1
            outgoing[previous][tag] += 1
            previous = tag
        if previous == "START":
            raise ValueError("Expected a nonempty training sentence")
        outgoing[previous]["END"] += 1
    return Model(words, outgoing)


class NoPathError(ValueError):
    """No complete tag sequence can emit this many words."""


def _best_predecessor(scores, incoming):
    best = -inf
    winner = None
    for previous, log_transition in incoming:
        score = scores.get(previous, -inf) + log_transition
        if score > best:
            best, winner = score, previous
    return best, winner


class Model:
    def __init__(self, words, outgoing):
        self._words = words
        self._denominators = {}
        self._transitions = {}
        # Store only observed edges, visiting predecessors in Penn order
        # so equal scores keep the first tag, independent of training order.
        self._incoming = defaultdict(list)
        for previous in ("START", *TAGS):
            row = outgoing[previous]
            total = row.total()
            # Every ordinary tag emits one word and has one outgoing edge.
            if previous != "START":
                self._denominators[previous] = total + len(words) + 1
            for tag, count in row.items():
                probability = count / total
                self._transitions[previous, tag] = probability
                self._incoming[tag].append((previous, log(probability)))
        self._end = self._incoming.pop("END", ())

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

    def predict(self, words: Iterable[str]) -> list[str]:
        """Decode the most likely complete path with log-space Viterbi."""
        scores = {"START": 0.0}
        history = []
        for word in words:
            current = {}
            back = {}
            for tag, incoming in self._incoming.items():
                score, previous = _best_predecessor(scores, incoming)
                if previous is not None:
                    current[tag] = score + log(self.emission(word, tag))
                    back[tag] = previous
            history.append(back)
            scores = current
            if not scores:
                break

        if not history:
            return []
        _, tag = _best_predecessor(scores, self._end)
        if tag is None:
            raise NoPathError("No tag sequence reaches END")

        path = []
        for back in reversed(history):
            path.append(tag)
            tag = back[tag]
        path.reverse()
        return path
