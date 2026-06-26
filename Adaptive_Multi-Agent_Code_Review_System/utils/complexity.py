"""Intelligence layer — zero-LLM deterministic complexity scoring.

`compute_complexity_profile` turns the parsed source files into a small set of
explainable metrics and a routing decision — with **no model call**:

  * **heavy** — high-risk or non-trivial code -> full adversarial reviewer matrix.
  * **light** — simple, low-risk code -> a single fast "mini" model call.

Four metric categories drive the score (all language-agnostic):
  1. total lines of code   (size)
  2. file count            (breadth)
  3. external API imports   (network/DB/surface area)
  4. safety risk keywords   (security-sensitive constructs)

The composite score is a weighted sum of these; any single strong signal (a risk
keyword, a large/broad/integration-heavy codebase) also trips "heavy" directly,
so the route is never a pure function of the threshold alone.
"""

from __future__ import annotations

import re
from typing import Any, Dict, List, Tuple

# ---------------------------------------------------------------------------
# Signal definitions (language-agnostic)
# ---------------------------------------------------------------------------

# (4) Safety risk keywords — case-insensitive. Spans Python, JS/TS, shell, Java,
# etc. A single hit is enough to force "heavy". Word-like keywords (only
# [a-z0-9_]) are matched on WORD BOUNDARIES so an incidental substring inside a
# larger identifier doesn't false-positive — e.g. "sql" must not fire inside
# "mysql"/"postgresql", nor "token" inside "tokenizer". Keywords that already
# carry punctuation ("eval(", "os.system", "select ") stay specific as-is and are
# matched literally. See `_compile_risk_matcher`.
RISK_KEYWORDS: Tuple[str, ...] = (
    # secrets / credentials
    "password", "passwd", "secret", "api_key", "apikey", "token",
    "private_key", "aws_secret", "begin rsa",
    # dynamic code / command execution
    "eval(", "exec(", "os.system", "subprocess", "popen(", "system(",
    "child_process", "runtime.exec", "shell=true", "__import__",
    # unsafe (de)serialization
    "pickle", "yaml.load", "marshal.loads",
    # weak crypto
    "md5", "sha1(",
    # injection-prone web sinks
    "innerhtml", "document.write", "dangerouslysetinnerhtml",
    # inline SQL (injection risk)
    "sql", "query(", "select ", "insert into", "delete from",
    "drop table", "update set",
)

# (3) External API imports — network / DB / integration surface area, across
# Python, JS/TS, Go, Java. Each pattern match counts once.
API_IMPORT_PATTERNS: Tuple[re.Pattern, ...] = (
    # Python: import/from <lib>
    re.compile(
        r"\b(?:import|from)\s+(?:requests|httpx|urllib|aiohttp|boto3|psycopg2?|"
        r"sqlalchemy|pymysql|sqlite3|socket|openai|anthropic|flask|django|fastapi)\b",
        re.IGNORECASE,
    ),
    # JS/TS: require('lib') / import ... from 'lib'
    re.compile(
        r"(?:require\(|from\s+)['\"](?:axios|node-fetch|got|http|https|express|"
        r"mongoose|sequelize|knex|pg|mysql2?|redis)['\"]",
        re.IGNORECASE,
    ),
    # Language-agnostic network/DB call primitives
    re.compile(
        r"\b(?:fetch\(|XMLHttpRequest|urlopen|http\.(?:get|post)|https\.request|"
        r"net/http|database/sql|java\.sql|javax\.sql|jdbc:)\b",
        re.IGNORECASE,
    ),
)

# ---------------------------------------------------------------------------
# Scoring weights + thresholds (explicit + tunable)
# ---------------------------------------------------------------------------

WEIGHT_RISK = 3            # points per safety-risk keyword hit
WEIGHT_API = 2            # points per external API import
LOC_PER_POINT = 200       # 1 point per this many lines of code
FILES_PER_POINT = 5       # 1 point per this many files

# Direct "heavy" triggers (any one trips heavy, independent of the score).
HEAVY_LOC = 800           # total non-blank lines of code
HEAVY_FILE_COUNT = 15     # number of files
HEAVY_API_IMPORTS = 3     # external/network/DB imports
# Composite-score cutoff — kept deliberately eager. The threshold's job is *recall*
# (surface anything that might warrant the Heavy matrix); the human **attestation
# interrupt** (graph.py `HEAVY_PATH_GATE`) is the cost control, vetting each
# escalation against these metrics before any spend. Day-4: we trialled raising this
# 8 -> 10 to suppress score-only over-routing, then reverted to 8 once the
# attestation gate made an over-escalation cheap to decline.
HEAVY_SCORE = 8           # composite score cutoff


# ---------------------------------------------------------------------------
# Per-metric computations
# ---------------------------------------------------------------------------


def _count_loc(content: str) -> int:
    """(1) Non-blank lines of code."""
    return sum(1 for line in content.splitlines() if line.strip())


_WORD_LIKE = re.compile(r"^[a-z0-9_]+$")


def _compile_risk_matcher(keyword: str) -> re.Pattern:
    """Compile the matcher for one risk keyword.

    Word-like keywords (only `[a-z0-9_]`) get `\\b` boundaries so they match a
    whole identifier, not an incidental substring of a larger word. Keywords that
    carry punctuation/spaces are already specific and are matched literally.
    """
    if _WORD_LIKE.match(keyword):
        return re.compile(r"\b" + re.escape(keyword) + r"\b")
    return re.compile(re.escape(keyword))


# Precompiled once at import; keywords are already lowercase, matched against the
# lowercased content the caller passes in.
_RISK_MATCHERS: Tuple[Tuple[str, re.Pattern], ...] = tuple(
    (kw, _compile_risk_matcher(kw)) for kw in RISK_KEYWORDS
)


def _count_risk_keywords(lower_content: str) -> Tuple[int, List[str]]:
    """(4) Total risk-keyword hits and the distinct keywords matched."""
    hits = 0
    matched: List[str] = []
    for kw, pattern in _RISK_MATCHERS:
        n = len(pattern.findall(lower_content))
        if n:
            hits += n
            matched.append(kw)
    return hits, matched


def _count_api_imports(content: str) -> int:
    """(3) External API / network / DB imports and call primitives."""
    return sum(len(pat.findall(content)) for pat in API_IMPORT_PATTERNS)


# ---------------------------------------------------------------------------
# Public API
# ---------------------------------------------------------------------------


def route_from_metrics(
    total_loc: int,
    file_count: int,
    risk_hits: int,
    api_imports: int,
    *,
    heavy_score: int = HEAVY_SCORE,
) -> Dict[str, Any]:
    """Apply the weighted-metric routing formula to already-computed metrics.

    This is the pure decision core shared by `compute_complexity_profile` (which
    derives the metrics from source) and any caller that already has the four
    metrics in hand (e.g. an eval harness scoring precomputed cases). Returns the
    composite `score`, its `score_breakdown`, the human-readable `triggers`, the
    `heavy_score` cutoff actually applied, and the chosen `route` ("heavy" if any
    trigger fires, else "light").

    `heavy_score` is the composite-score cutoff; it defaults to the module
    `HEAVY_SCORE` (8) but can be overridden per call so a runtime/UI configuration
    can tune routing without touching the constant (see `graph.triage_node`).
    """
    # Composite score — a transparent weighted sum of the four categories.
    breakdown = {
        "risk": risk_hits * WEIGHT_RISK,
        "api": api_imports * WEIGHT_API,
        "loc": total_loc // LOC_PER_POINT,
        "files": file_count // FILES_PER_POINT,
    }
    score = sum(breakdown.values())

    # Direct heavy triggers (explainable).
    triggers: List[str] = []
    if risk_hits > 0:
        triggers.append(f"risk_keywords={risk_hits}")
    if total_loc > HEAVY_LOC:
        triggers.append(f"loc={total_loc}>{HEAVY_LOC}")
    if file_count > HEAVY_FILE_COUNT:
        triggers.append(f"files={file_count}>{HEAVY_FILE_COUNT}")
    if api_imports >= HEAVY_API_IMPORTS:
        triggers.append(f"api_imports={api_imports}>={HEAVY_API_IMPORTS}")
    if score >= heavy_score:
        triggers.append(f"score={score}>={heavy_score}")

    return {
        "score": score,
        "score_breakdown": breakdown,
        "triggers": triggers,
        "heavy_score": heavy_score,  # the cutoff actually applied (active_cutoff_used)
        "route": "heavy" if triggers else "light",
    }


def compute_complexity_profile(
    source_files: Dict[str, str], *, heavy_score: int = HEAVY_SCORE
) -> Dict[str, Any]:
    """Compute the deterministic complexity profile + routing decision.

    Returns a dict with the four metrics, a transparent score breakdown, the
    composite score, the human-readable triggers, the active `heavy_score` cutoff,
    and the chosen `route`. `heavy_score` is the composite-score cutoff and can be
    overridden per call (e.g. a runtime/UI configuration) — defaults to `HEAVY_SCORE`.
    """
    total_loc = 0
    risk_hits = 0
    api_imports = 0
    matched_keywords: set[str] = set()

    for content in source_files.values():
        total_loc += _count_loc(content)
        hits, matched = _count_risk_keywords(content.lower())
        risk_hits += hits
        matched_keywords.update(matched)
        api_imports += _count_api_imports(content)

    file_count = len(source_files)

    # (2) breadth is just the file count. Route via the shared decision core.
    decision = route_from_metrics(
        total_loc, file_count, risk_hits, api_imports, heavy_score=heavy_score
    )

    return {
        "total_loc": total_loc,
        "file_count": file_count,
        "risk_hits": risk_hits,
        "api_imports": api_imports,
        "matched_risk_keywords": sorted(matched_keywords),
        **decision,
    }
