"""Deterministic golden dataset for the zero-LLM triage router.

A seeded generator emits 50 labeled cases across the three target slices, with a
ground-truth `route` derived from each slice's *semantics* (not from the engine
under test, so the accuracy number is meaningful rather than tautological):

  * ``low_loc_multilang_boilerplate`` -> ``light``
        Small, multi-language, keyword-free, no integration surface. A correct
        router leaves these on the fast path.
  * ``extreme_loc_monolith`` -> ``heavy``
        Huge single/few-file codebases. Size alone warrants the full matrix —
        this is exactly what a substring-only baseline misses.
  * ``micro_repo_risk_keyword`` -> ``heavy``
        Tiny repos that nonetheless contain a high-risk security construct.
  * ``incidental_substring`` -> ``light``
        Benign boilerplate whose *text* embeds a risk-keyword substring inside a
        larger word (``mysql``, ``Tokenizer``, ``secretary``). A naive substring
        scanner false-positives these; a word-boundary-aware router does not.

Construction invariants are asserted at build time (see ``_validate``) so the
dataset provably matches its labels and stays balanced and reproducible.
"""

from __future__ import annotations

import random
from dataclasses import dataclass, field
from typing import Dict, List

from utils.complexity import (
    HEAVY_API_IMPORTS,
    HEAVY_FILE_COUNT,
    HEAVY_LOC,
    HEAVY_SCORE,
    compute_complexity_profile,
)

# Slice name -> ground-truth route (the policy a correct router must implement).
CATEGORIES: Dict[str, str] = {
    "low_loc_multilang_boilerplate": "light",
    "extreme_loc_monolith": "heavy",
    "micro_repo_risk_keyword": "heavy",
    "incidental_substring": "light",
}

# 50 cases, balanced across the four slices.
N_BOILERPLATE = 14
N_MONOLITH = 14
N_MICRO = 12
N_INCIDENTAL = 10
DATASET_SIZE = N_BOILERPLATE + N_MONOLITH + N_MICRO + N_INCIDENTAL  # 50

DEFAULT_SEED = 20260621


@dataclass(frozen=True)
class TriageCase:
    case_id: str
    category: str
    expected_route: str
    source_files: Dict[str, str] = field(default_factory=dict)


# ---------------------------------------------------------------------------
# Slice 1 — low-LOC multi-language boilerplate (-> light)
# ---------------------------------------------------------------------------

# Keyword-free, integration-free snippets per language. Deliberately avoid every
# substring in RISK_KEYWORDS and every API-import pattern so a correct router
# keeps them light. Each takes an integer to vary names deterministically.
_BOILERPLATE_TEMPLATES = {
    "py": lambda i: (
        f"def add_{i}(a, b):\n    return a + b\n\n\n"
        f"def scale_{i}(values, factor):\n"
        f"    return [v * factor for v in values]\n"
    ),
    "js": lambda i: (
        f"export const PI_{i} = 3.14159;\n\n"
        f"export function area{i}(r) {{\n  return PI_{i} * r * r;\n}}\n"
    ),
    "ts": lambda i: (
        f"export interface Point{i} {{ x: number; y: number; }}\n\n"
        f"export const origin{i}: Point{i} = {{ x: 0, y: 0 }};\n"
    ),
    "go": lambda i: (
        f"package geo\n\n"
        f"func Double{i}(n int) int {{\n\treturn n * 2\n}}\n"
    ),
    "rb": lambda i: (
        f"def greet_{i}(name)\n  \"hi #{{name}}\"\nend\n"
    ),
}
_BOILERPLATE_LANGS = list(_BOILERPLATE_TEMPLATES)


def _make_boilerplate(idx: int, rng: random.Random) -> TriageCase:
    # 1-3 files, each a different language, so the slice is genuinely multilang.
    n_files = rng.randint(1, 3)
    langs = rng.sample(_BOILERPLATE_LANGS, n_files)
    files: Dict[str, str] = {}
    for j, lang in enumerate(langs):
        files[f"mod_{idx}_{j}.{lang}"] = _BOILERPLATE_TEMPLATES[lang](idx * 10 + j)
    return TriageCase(
        case_id=f"boilerplate_{idx:02d}",
        category="low_loc_multilang_boilerplate",
        expected_route="light",
        source_files=files,
    )


# ---------------------------------------------------------------------------
# Slice 2 — extreme-LOC monoliths (-> heavy)
# ---------------------------------------------------------------------------


def _make_monolith(idx: int, rng: random.Random) -> TriageCase:
    # Far past HEAVY_LOC. Most are keyword-free (the baseline's blind spot); a
    # minority embed a risk keyword so the baseline gets *some* monoliths right
    # and its accuracy isn't a trivial constant.
    n_lines = rng.randint(HEAVY_LOC + 400, HEAVY_LOC + 2200)
    body = "\n".join(f"var_{idx}_{n} = {n} * 2 + {idx}" for n in range(n_lines))
    has_keyword = idx % 4 == 0  # ~1 in 4 monoliths is keyword-bearing
    if has_keyword:
        body = "password = compute_default()\n" + body
    files = {f"monolith_{idx:02d}.py": body + "\n"}
    return TriageCase(
        case_id=f"monolith_{idx:02d}",
        category="extreme_loc_monolith",
        expected_route="heavy",
        source_files=files,
    )


# ---------------------------------------------------------------------------
# Slice 3 — micro-repos with a high-risk security keyword (-> heavy)
# ---------------------------------------------------------------------------

# Tiny snippets, each carrying exactly one high-risk construct.
_RISK_SNIPPETS = (
    lambda i: f"API_KEY = 'sk-{i}deadbeef'\n",
    lambda i: f"user_in = get_input_{i}()\neval(user_in)\n",
    lambda i: f"import subprocess\nsubprocess.run(cmd_{i}, shell=True)\n",
    lambda i: f"import hashlib\nh = hashlib.md5(data_{i}).hexdigest()\n",
    lambda i: f'q = "SELECT * FROM users WHERE id = " + uid_{i}\n',
    lambda i: f"import pickle\nobj = pickle.loads(blob_{i})\n",
    lambda i: f"el.innerHTML = userInput_{i};\n",
    lambda i: f"os.system('rm -rf ' + path_{i})\n",
)


def _make_micro(idx: int, rng: random.Random) -> TriageCase:
    snippet = _RISK_SNIPPETS[idx % len(_RISK_SNIPPETS)]
    files = {f"micro_{idx:02d}.py": snippet(idx)}
    return TriageCase(
        case_id=f"micro_{idx:02d}",
        category="micro_repo_risk_keyword",
        expected_route="heavy",
        source_files=files,
    )


# ---------------------------------------------------------------------------
# Slice 4 — incidental substrings (-> light)
# ---------------------------------------------------------------------------

# Benign boilerplate that *contains* a risk-keyword substring inside a longer
# word: "sql" in mysql/nosql/postgresql, "token" in tokenizer, "secret" in
# secretary, "md5" in md5sum. A word-boundary-aware router keeps these light; the
# naive substring baseline (and the pre-fix engine) flag them heavy by mistake.
_INCIDENTAL_TEMPLATES = (
    lambda i: ("cfg.py", f"mysql_settings_{i} = {{'host': 'localhost', 'pool': {i}}}\n"),
    lambda i: ("store.py", f"nosql_mode_{i} = False\npostgresql_dsn_{i} = 'local'\n"),
    lambda i: ("lex.py", f"class JsonTokenizer{i}:\n    def reset(self):\n        return {i}\n"),
    lambda i: ("staff.js", f"export const secretary{i} = 'Pat Lee';\n"),
    lambda i: ("hash.py", f"md5sum_label_{i} = 'checksum-{i}'\n"),
)


def _make_incidental(idx: int, rng: random.Random) -> TriageCase:
    name, body = _INCIDENTAL_TEMPLATES[idx % len(_INCIDENTAL_TEMPLATES)](idx)
    files = {f"inc_{idx:02d}_{name}": body}
    return TriageCase(
        case_id=f"incidental_{idx:02d}",
        category="incidental_substring",
        expected_route="light",
        source_files=files,
    )


# ---------------------------------------------------------------------------
# Assembly + invariants
# ---------------------------------------------------------------------------


def _validate(case: TriageCase) -> None:
    """Assert each case actually belongs to its slice, so the labels are honest
    and the engine's accuracy ceiling is genuinely 100% (not engineered)."""
    profile = compute_complexity_profile(case.source_files)
    cat = case.category
    if cat == "low_loc_multilang_boilerplate":
        assert profile["risk_hits"] == 0, f"{case.case_id}: stray risk keyword"
        assert profile["api_imports"] < HEAVY_API_IMPORTS, case.case_id
        assert profile["total_loc"] <= HEAVY_LOC, case.case_id
        assert profile["file_count"] <= HEAVY_FILE_COUNT, case.case_id
        assert profile["score"] < HEAVY_SCORE, case.case_id
    elif cat == "extreme_loc_monolith":
        assert profile["total_loc"] > HEAVY_LOC, case.case_id
    elif cat == "micro_repo_risk_keyword":
        assert profile["risk_hits"] >= 1, f"{case.case_id}: missing risk keyword"
        assert profile["total_loc"] <= 10, f"{case.case_id}: not micro"
    elif cat == "incidental_substring":
        # Engine-agnostic invariants only: this slice is *defined* by the engine
        # (mis)reading a benign substring as risk, so we don't assert risk_hits
        # here — that's exactly what the eval measures. The case is benign by
        # construction: small, no real integration surface.
        assert profile["total_loc"] <= HEAVY_LOC, case.case_id
        assert profile["file_count"] <= HEAVY_FILE_COUNT, case.case_id
        assert profile["api_imports"] < HEAVY_API_IMPORTS, case.case_id
    else:  # pragma: no cover - guards future slices
        raise AssertionError(f"unknown category {cat}")


def build_dataset(seed: int = DEFAULT_SEED) -> List[TriageCase]:
    """Build the full, reproducible golden dataset (50 labeled cases)."""
    rng = random.Random(seed)
    cases: List[TriageCase] = []
    for i in range(N_BOILERPLATE):
        cases.append(_make_boilerplate(i, rng))
    for i in range(N_MONOLITH):
        cases.append(_make_monolith(i, rng))
    for i in range(N_MICRO):
        cases.append(_make_micro(i, rng))
    for i in range(N_INCIDENTAL):
        cases.append(_make_incidental(i, rng))
    for case in cases:
        _validate(case)
    return cases


if __name__ == "__main__":  # quick sanity dump
    ds = build_dataset()
    from collections import Counter

    counts = Counter(c.category for c in ds)
    print(f"{len(ds)} cases:")
    for cat, n in counts.items():
        print(f"  {cat}: {n} (-> {CATEGORIES[cat]})")
