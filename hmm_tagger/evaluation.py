"""Score pretokenized sentences in file order without training on test data."""
from dataclasses import dataclass
from decimal import Decimal, ROUND_HALF_UP

from .model import NoPathError, checked_pair, train


@dataclass(frozen=True)
class Evaluation:
    training_sentences: int
    test_sentences: int
    correct: int
    total: int
    unseen: int
    unreachable: int

    def __str__(self) -> str:
        percent = (Decimal(100 * self.correct) / self.total).quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)
        return (f"train={self.training_sentences} test={self.test_sentences} "
                f"correct={self.correct}/{self.total} accuracy={percent}% "
                f"unseen={self.unseen} unreachable={self.unreachable}")


def evaluate(sentences: list[list[tuple[str, str]]]) -> Evaluation:
    """Hold out the last fifth, rounding the training set down to whole sentences."""
    if len(sentences) < 2 or not all(sentences):
        raise ValueError("Need at least two nonempty tagged sentences.")
    split = len(sentences) * 4 // 5
    model = train(sentences[:split])
    correct = total = unseen = unreachable = 0
    for sentence in sentences[split:]:
        words, gold = zip(*map(checked_pair, sentence))
        total += len(words)
        unseen += sum(not model.knows(word) for word in words)
        try:
            predicted = model.predict(words)
        except NoPathError:
            # A sentence with no complete path still contributes to the denominator.
            unreachable += 1
        else:
            correct += sum(a == b for a, b in zip(predicted, gold, strict=True))
    return Evaluation(split, len(sentences) - split, correct, total, unseen, unreachable)
