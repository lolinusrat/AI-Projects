"""Deterministic code assertions for the zero-LLM triage router eval.

Three pass bars on the 50-case golden dataset:
  * Triage Routing Precision  -- accuracy >= 98%
  * System Efficiency         -- p95 latency < 50ms
  * Token / infra cost        -- $0.00 (the router invokes no LLM client)

Plus dataset-integrity and baseline-delta checks so the comparison stays honest.
"""

import config.settings as cfg
from evals.baseline import baseline_route
from evals.golden_dataset import (
    CATEGORIES,
    DATASET_SIZE,
    build_dataset,
)
from evals.report import (
    ACCURACY_BAR,
    LATENCY_P95_BAR_MS,
    TOKEN_COST_USD,
    build_report,
    measure_latency,
    score_accuracy,
    weighted_route,
)


# --- dataset integrity ------------------------------------------------------


def test_dataset_size_and_balance():
    cases = build_dataset()
    assert len(cases) == DATASET_SIZE == 50
    cats = {c for c in CATEGORIES}
    assert {c.category for c in cases} == cats
    # Labels match the slice policy and case ids are unique.
    assert all(c.expected_route == CATEGORIES[c.category] for c in cases)
    assert len({c.case_id for c in cases}) == len(cases)


def test_dataset_is_deterministic():
    a = build_dataset(seed=123)
    b = build_dataset(seed=123)
    assert [c.source_files for c in a] == [c.source_files for c in b]


# --- pass bar 1: Triage Routing Precision -----------------------------------


def test_weighted_engine_accuracy_meets_bar():
    cases = build_dataset()
    result = score_accuracy(weighted_route, cases)
    assert result.accuracy >= ACCURACY_BAR, (
        f"accuracy {result.accuracy:.2%} < bar {ACCURACY_BAR:.0%}; "
        f"per-category {result.per_category}"
    )


def test_every_category_routed_correctly():
    cases = build_dataset()
    result = score_accuracy(weighted_route, cases)
    for cat, (correct, total) in result.per_category.items():
        assert correct == total, f"{cat}: {correct}/{total} routed correctly"


# --- pass bar 2: System Efficiency (latency) --------------------------------


def test_latency_p95_sub_50ms():
    cases = build_dataset()
    latency = measure_latency(cases)
    assert latency.p95_ms < LATENCY_P95_BAR_MS, (
        f"p95 {latency.p95_ms:.3f}ms exceeds {LATENCY_P95_BAR_MS}ms"
    )
    # Even the worst single case must clear the bar — no tail surprises.
    assert latency.max_ms < LATENCY_P95_BAR_MS


# --- pass bar 3: $0.00 token / infra cost -----------------------------------


def test_zero_token_cost_no_llm_call(monkeypatch):
    """The router must reach a decision without touching any LLM client."""
    calls = {"n": 0}

    def _spy(*_a, **_k):  # pragma: no cover - must never run
        calls["n"] += 1
        raise AssertionError("triage router made an LLM call — cost is not $0.00")

    # The clients are pydantic models (instance-attr assignment is blocked), so
    # spy on the class's `invoke` — patched once per distinct client type.
    patched: set = set()
    for name in ("nebius_mini_client", "nebius_sub_client", "compiler_client"):
        client = getattr(cfg, name, None)
        if client is not None and type(client) not in patched:
            monkeypatch.setattr(type(client), "invoke", _spy, raising=False)
            patched.add(type(client))

    cases = build_dataset()
    for case in cases:
        weighted_route(case.source_files)
    assert calls["n"] == 0
    assert TOKEN_COST_USD == 0.0


# --- baseline delta (the improvement story) ---------------------------------


def test_weighted_engine_beats_string_matching_baseline():
    cases = build_dataset()
    base = score_accuracy(baseline_route, cases)
    wt = score_accuracy(weighted_route, cases)
    # The baseline must genuinely fail the bar (otherwise there's nothing to show)
    # and the weighted engine must strictly improve on it.
    assert base.accuracy < ACCURACY_BAR
    assert wt.accuracy > base.accuracy
    # The miss is concentrated in the extreme-LOC monoliths, as designed.
    mono_correct, mono_total = base.per_category["extreme_loc_monolith"]
    assert mono_correct < mono_total


def test_build_report_shape():
    r = build_report()
    assert r["n_cases"] == 50
    assert r["delta"] == r["weighted"].accuracy - r["baseline"].accuracy
    assert r["token_cost_usd"] == 0.0
