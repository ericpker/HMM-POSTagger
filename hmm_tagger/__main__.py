"""Run the offline tagger from a checkout with python -m hmm_tagger."""
import argparse
import os
from pathlib import Path
import sys
from tempfile import TemporaryDirectory

from . import evaluate, parse_tagged, tokenize, train


def _read(path: Path, purpose: str) -> str:
    try:
        return path.read_text(encoding="utf-8")
    except (OSError, UnicodeError) as error:
        raise ValueError(f"Cannot read the {purpose} file as UTF-8.") from error


def _tag(corpus, text: str) -> str:
    if not corpus:
        raise ValueError("Empty training corpus.")
    model = train(corpus)
    lines = []
    for words in tokenize(text):
        tags = model.predict(words)
        lines.append(" ".join(f"{word}_{tag}" for word, tag in zip(words, tags, strict=True)) + "\n")
    return "".join(lines)


def _save(path: Path, result: bytes) -> None:
    """Create a fresh file only after every sentence decoded successfully."""
    def private_file(name, flags):
        return os.open(name, flags, 0o600)

    with TemporaryDirectory(prefix=".hmm-", dir=path.parent) as folder:
        staged = Path(folder) / "tagged"
        with open(staged, "xb", opener=private_file) as handle:
            handle.write(result)
            handle.flush()
            os.fsync(handle.fileno())
        # Publish only a complete file. Both operations refuse a racing writer.
        try:
            if os.name == "nt":
                os.rename(staged, path)
            else:
                os.link(staged, path)
        except FileExistsError as error:
            raise ValueError("Output already exists. Choose a new file.") from error


def main() -> int:
    parser = argparse.ArgumentParser(prog="python -m hmm_tagger", description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    tag = commands.add_parser("tag", allow_abbrev=False, help="Train and tag plain English text.")
    tag.add_argument("corpus", type=Path, help="UTF-8 word_TAG training file")
    tag.add_argument("text", type=Path, help="UTF-8 input file")
    tag.add_argument("--output", type=Path, help="Create a new file instead of writing to standard output.")
    score = commands.add_parser("evaluate", allow_abbrev=False, help="Score the last fifth of a tagged corpus.")
    score.add_argument("corpus", type=Path, help="UTF-8 word_TAG file with at least two sentences")
    args = parser.parse_args()
    try:
        corpus = parse_tagged(_read(args.corpus, "tagged corpus"))
        if args.command == "evaluate":
            print(evaluate(corpus))
        else:
            result = _tag(corpus, _read(args.text, "plain text")).encode("utf-8")
            if args.output is None:
                sys.stdout.buffer.write(result)
            else:
                _save(args.output, result)
    except ValueError as error:
        print(error, file=sys.stderr)
        return 1
    except OSError:
        print("Could not write the result. Check the destination and available space.", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
