"""The initial unoptimized string-matching baseline triage router.

This is the *pre-improvement* engine the current weighted-metric router replaced:
a flat substring scan with no notion of size, breadth, or integration surface.
It routes ``heavy`` iff any risk keyword appears anywhere, else ``light``.

It reuses the production ``RISK_KEYWORDS`` so the comparison is apples-to-apples
(same vocabulary; the only difference is the missing LOC/API/score logic). The
delta from this baseline to ``compute_complexity_profile`` is reported in
``evals.report``; by design this baseline mislabels the extreme-LOC monoliths
that carry no risk keyword.
"""

from __future__ import annotations

from typing import Dict

from utils.complexity import RISK_KEYWORDS


def baseline_route(source_files: Dict[str, str]) -> str:
    """Naive substring-only route decision (heavy iff any risk keyword present)."""
    blob = "\n".join(source_files.values()).lower()
    return "heavy" if any(kw in blob for kw in RISK_KEYWORDS) else "light"
