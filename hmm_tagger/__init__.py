"""Train, tag and evaluate offline using Penn part-of-speech tags."""

from .evaluation import Evaluation, evaluate
from .model import TAGS, Model, NoPathError, train
from .text import parse_tagged, tokenize

__all__ = ["TAGS", "Evaluation", "Model", "NoPathError", "evaluate", "parse_tagged", "tokenize", "train"]
