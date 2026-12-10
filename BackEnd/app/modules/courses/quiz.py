"""Lesson quizzes generated from the video question pools (`video_questions.py`).

Each attempt draws a random seed; the questions are a pure function of (pool, lesson, seed, avoided items), so the
server can grade an attempt by regenerating it from what its signed token carries instead of storing the attempt. Each
pool item has several phrasings of its question and correct answer and more wrong options than are shown, so a seed
picks the items, the phrasings, the wrong options and their order. Items asked in the previous attempt are avoided
while the pool has enough others, so a retry is a different set rather than the same questions reshuffled.
"""

import hashlib
import random
from dataclasses import dataclass
from functools import cache

from app.modules.courses.video_questions import LESSON_QUESTIONS, QuizItem

QUIZ_SIZE = 5
PASS_SCORE = 3  # correct answers needed to pass a lesson
OPTIONS = 4


@dataclass(frozen=True)
class GeneratedQuestion:
    id: str
    key: str  # the pool item it was generated from
    question: str
    options: tuple[str, ...]
    answer: int
    explanation: str


@cache
def pool_version() -> str:
    """Changes whenever a question, answer or option changes: tokens of an older pool are refused."""
    return hashlib.sha256(repr(sorted(LESSON_QUESTIONS.items())).encode()).hexdigest()[:12]


def _question(rng: random.Random, lesson_id: str, item: QuizItem) -> GeneratedQuestion:
    correct = rng.choice(item.answers)
    options = [correct, *rng.sample(item.wrong, min(OPTIONS - 1, len(item.wrong)))]
    rng.shuffle(options)
    return GeneratedQuestion(
        id=f"{lesson_id}-{item.key}",
        key=item.key,
        question=rng.choice(item.prompts),
        options=tuple(options),
        answer=options.index(correct),
        explanation=item.explanation,
    )


def generate_quiz(lesson_id: str, seed: int, avoid: frozenset[str] = frozenset()) -> list[GeneratedQuestion]:
    """A deterministic quiz for this seed: QUIZ_SIZE questions from the lesson's pool, items in `avoid` last."""
    rng = random.Random(seed)
    items = list(LESSON_QUESTIONS.get(lesson_id, ()))
    rng.shuffle(items)
    fresh = [item for item in items if item.key not in avoid]
    # Not enough fresh items (a small pool): top up with the avoided ones, still in a random order.
    picked = (fresh + [item for item in items if item.key in avoid])[:QUIZ_SIZE]
    return [_question(rng, lesson_id, item) for item in picked]
