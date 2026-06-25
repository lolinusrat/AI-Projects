"""Prototype Day-4 triage threshold changes (Levers 1 & 2) against the golden set.

Scores candidate routing-formula variants against BOTH golden sets — the
LangSmith triage dataset (evals/Golden_dataset/triage_router_dataset.csv) and the
generated security/edge set (evals.golden_dataset, what tests/test_triage_eval
gates on) — so we see accuracy gains *and* regressions before changing production.

Run: python -m evals.prototype_levers
"""

from __future__ import annotations

import json
from pathlib import Path

import pandas as pd

from utils.complexity import (
    FILES_PER_POINT,
    HEAVY_API_IMPORTS,
    HEAVY_FILE_COUNT,
    HEAVY_LOC,
    HEAVY_SCORE,
    LOC_PER_POINT,
    WEIGHT_API,
    WEIGHT_RISK,
    compute_complexity_profile,
)
from evals.golden_dataset import build_dataset

TRIAGE_CSV = Path(__file__).resolve().parent / "Golden_dataset" / "triage_router_dataset.csv"


def route_variant(loc, fc, risk, api, *, heavy_score=HEAVY_SCORE, risk_floor=1, gate_score=False):
    """Parametrized clone of the production routing formula.

    * `heavy_score`  — composite-score cutoff (Lever 1: raise it).
    * `gate_score`   — require a direct trigger for the score to escalate (Lever 1).
    * `risk_floor`   — min risk hits to force heavy (Lever 2: raise it).
    """
    score = risk * WEIGHT_RISK + api * WEIGHT_API + loc // LOC_PER_POINT + fc // FILES_PER_POINT
    direct = (
        risk >= risk_floor
        or loc > HEAVY_LOC
        or fc > HEAVY_FILE_COUNT
        or api >= HEAVY_API_IMPORTS
    )
    score_trips = score >= heavy_score and (direct or not gate_score)
    return "heavy" if (direct or score_trips) else "light"


# Candidate configurations.
VARIANTS = {
    "baseline": dict(),
    "L1_threshold(>=10)": dict(heavy_score=10),
    "L1_gate(score needs direct)": dict(gate_score=True),
    "L2_risk_floor(>=2)": dict(risk_floor=2),
    "L1_gate + L2_floor": dict(gate_score=True, risk_floor=2),
}


def _triage_cases():
    df = pd.read_csv(TRIAGE_CSV)
    for _, r in df.iterrows():
        c = json.loads(r["input_context"])
        yield (r["test_id"], (c.get("total_loc", 0), c.get("file_count", 0),
                              c.get("risk_hits", 0), c.get("api_imports", 0)),
               r["expected_route"].lower())


def _evals_cases():
    for case in build_dataset():
        p = compute_complexity_profile(case.source_files)
        yield (case.case_id, (p["total_loc"], p["file_count"], p["risk_hits"], p["api_imports"]),
               case.expected_route)


def score(cases, **kw):
    ok, regress = 0, []
    cases = list(cases)
    for cid, (loc, fc, risk, api), expected in cases:
        got = route_variant(loc, fc, risk, api, **kw)
        if got == expected:
            ok += 1
        else:
            regress.append((cid, got, expected))
    return ok, len(cases), regress


def main():
    triage = list(_triage_cases())
    sec = list(_evals_cases())
    print(f"{'variant':30s} {'triage(50)':>12s} {'security(50)':>14s}   notes")
    print("-" * 90)
    base_t = {c[0] for c in triage if route_variant(*c[1]) == c[2]}
    for name, kw in VARIANTS.items():
        ot, nt, rt = score(triage, **kw)
        os_, ns, rs = score(sec, **kw)
        # Which triage cases newly broke vs the baseline?
        now_ok = {c[0] for c in triage if route_variant(*c[1], **kw) == c[2]}
        newly_broken = base_t - now_ok
        note = ""
        if name != "baseline":
            note = f"new regressions: {sorted(newly_broken) or 'none'}; sec misses: {len(rs)}"
        print(f"{name:30s} {ot:>3d}/{nt:<8d} {os_:>3d}/{ns:<10d}   {note}")
    print("\nDetail — security-set misses under L2_risk_floor(>=2):")
    _, _, rs = score(sec, risk_floor=2)
    for cid, got, exp in rs[:8]:
        print(f"   {cid}: got {got}, expected {exp}")


if __name__ == "__main__":
    main()
