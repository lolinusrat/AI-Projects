"""Metrics + delta report for the zero-LLM triage router.

Computes the three pass-bar metrics on the golden dataset and the delta from the
string-matching baseline to the current weighted-metric engine:

  * Triage Routing Precision (accuracy)  -- pass bar >= 0.98
  * System Efficiency (latency, ms)       -- pass bar p95 < 50ms
  * Token / infra cost                    -- $0.00 (no model call)

Run ``python -m evals.report`` for a human-readable summary; the same functions
back the pytest gate in ``tests/test_triage_eval.py``.
"""

from __future__ import annotations

import time
from collections import defaultdict
from dataclasses import dataclass
from typing import Callable, Dict, List

from utils.complexity import compute_complexity_profile

from evals.baseline import baseline_route
from evals.golden_dataset import TriageCase, build_dataset

# Pass bars.
ACCURACY_BAR = 0.98
LATENCY_P95_BAR_MS = 50.0
TOKEN_COST_USD = 0.0  # zero-LLM router: no tokens, ever

# Router under test: profile -> route.
def weighted_route(source_files: Dict[str, str]) -> str:
    return compute_complexity_profile(source_files)["route"]


@dataclass
class AccuracyResult:
    total: int
    correct: int
    per_category: Dict[str, tuple]  # category -> (correct, total)

    @property
    def accuracy(self) -> float:
        return self.correct / self.total if self.total else 0.0


@dataclass
class LatencyResult:
    samples_ms: List[float]

    def _pct(self, p: float) -> float:
        if not self.samples_ms:
            return 0.0
        ordered = sorted(self.samples_ms)
        k = max(0, min(len(ordered) - 1, int(round(p * (len(ordered) - 1)))))
        return ordered[k]

    @property
    def median_ms(self) -> float:
        return self._pct(0.50)

    @property
    def p95_ms(self) -> float:
        return self._pct(0.95)

    @property
    def max_ms(self) -> float:
        return max(self.samples_ms) if self.samples_ms else 0.0


def score_accuracy(
    router: Callable[[Dict[str, str]], str], cases: List[TriageCase]
) -> AccuracyResult:
    correct = 0
    per_cat: Dict[str, List[int]] = defaultdict(lambda: [0, 0])
    for case in cases:
        ok = router(case.source_files) == case.expected_route
        per_cat[case.category][1] += 1
        if ok:
            correct += 1
            per_cat[case.category][0] += 1
    return AccuracyResult(
        total=len(cases),
        correct=correct,
        per_category={c: tuple(v) for c, v in per_cat.items()},
    )


def measure_latency(cases: List[TriageCase], repeats: int = 5) -> LatencyResult:
    """Per-case wall-time of the zero-LLM profile call (best of `repeats`)."""
    samples: List[float] = []
    for case in cases:
        best = float("inf")
        for _ in range(repeats):
            start = time.perf_counter()
            compute_complexity_profile(case.source_files)
            best = min(best, (time.perf_counter() - start) * 1000.0)
        samples.append(best)
    return LatencyResult(samples_ms=samples)


def build_report(seed_cases: List[TriageCase] | None = None) -> dict:
    cases = seed_cases if seed_cases is not None else build_dataset()
    baseline = score_accuracy(baseline_route, cases)
    weighted = score_accuracy(weighted_route, cases)
    latency = measure_latency(cases)
    return {
        "n_cases": len(cases),
        "baseline": baseline,
        "weighted": weighted,
        "delta": weighted.accuracy - baseline.accuracy,
        "latency": latency,
        "token_cost_usd": TOKEN_COST_USD,
    }


def main() -> None:
    r = build_report()
    base: AccuracyResult = r["baseline"]
    wt: AccuracyResult = r["weighted"]
    lat: LatencyResult = r["latency"]

    print(f"Zero-LLM Triage Routing — golden dataset ({r['n_cases']} cases)\n")
    print("Triage Routing Precision (accuracy)")
    print(f"  baseline (string-matching) : {base.accuracy:6.2%}  ({base.correct}/{base.total})")
    print(f"  weighted-metric engine     : {wt.accuracy:6.2%}  ({wt.correct}/{wt.total})")
    print(f"  delta                      : {r['delta']:+.2%}\n")

    print("  per-category (weighted engine):")
    for cat, (c, t) in sorted(wt.per_category.items()):
        bc, _ = base.per_category[cat]
        print(f"    {cat:34s} weighted {c}/{t}   baseline {bc}/{t}")

    print("\nSystem Efficiency (latency per case, zero-LLM)")
    print(f"  median {lat.median_ms:.3f} ms · p95 {lat.p95_ms:.3f} ms · max {lat.max_ms:.3f} ms"
          f"  (bar: p95 < {LATENCY_P95_BAR_MS:.0f} ms)")

    print(f"\nToken / infra cost: ${r['token_cost_usd']:.2f}  (no model call)")

    passed = (
        wt.accuracy >= ACCURACY_BAR
        and lat.p95_ms < LATENCY_P95_BAR_MS
        and r["token_cost_usd"] == TOKEN_COST_USD
    )
    print(f"\nPASS BAR: {'✅ PASS' if passed else '❌ FAIL'}"
          f"  (accuracy>={ACCURACY_BAR:.0%}, p95<{LATENCY_P95_BAR_MS:.0f}ms, $0.00)")


if __name__ == "__main__":
    main()
