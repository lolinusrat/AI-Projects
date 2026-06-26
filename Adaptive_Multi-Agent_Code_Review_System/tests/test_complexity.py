"""Unit tests for utils.complexity (deterministic triage profiling)."""

from utils.complexity import HEAVY_SCORE, compute_complexity_profile, route_from_metrics


def test_route_from_metrics_dynamic_cutoff():
    # (400 loc, 10 files, 0 risk, 1 api) -> score 6, no direct trigger.
    base = route_from_metrics(400, 10, 0, 1)            # default cutoff (8)
    assert base["score"] == 6
    assert base["route"] == "light"
    assert base["heavy_score"] == HEAVY_SCORE
    lowered = route_from_metrics(400, 10, 0, 1, heavy_score=6)
    assert lowered["route"] == "heavy"                  # score 6 >= 6
    assert lowered["heavy_score"] == 6


def test_compute_profile_honors_heavy_score():
    files = {"a.py": "import requests\n"}               # api=1 -> score 2, no direct trigger
    assert compute_complexity_profile(files)["route"] == "light"
    p = compute_complexity_profile(files, heavy_score=1)
    assert p["route"] == "heavy" and p["heavy_score"] == 1


def test_simple_code_routes_light():
    profile = compute_complexity_profile({"a.py": "x = 1\nprint(x)\n"})
    assert profile["route"] == "light"
    assert profile["risk_hits"] == 0


def test_risk_keyword_forces_heavy():
    profile = compute_complexity_profile({"a.py": "password = 'hunter2'\n"})
    assert profile["route"] == "heavy"
    assert profile["risk_hits"] >= 1


def test_sql_keyword_forces_heavy():
    code = 'q = "SELECT * FROM users WHERE id = " + uid\n'
    profile = compute_complexity_profile({"db.py": code})
    assert profile["route"] == "heavy"


def test_large_loc_routes_heavy():
    big = "\n".join(f"v{i} = {i}" for i in range(900))  # > HEAVY_LOC
    profile = compute_complexity_profile({"big.py": big})
    assert profile["total_loc"] == 900
    assert profile["route"] == "heavy"


def test_many_api_imports_routes_heavy():
    code = "import requests\nimport boto3\nimport sqlalchemy\n"
    profile = compute_complexity_profile({"net.py": code})
    assert profile["api_imports"] >= 3
    assert profile["route"] == "heavy"


def test_blank_lines_not_counted():
    profile = compute_complexity_profile({"a.py": "x = 1\n\n\n   \ny = 2\n"})
    assert profile["total_loc"] == 2


def test_empty_input_routes_light():
    profile = compute_complexity_profile({})
    assert profile["route"] == "light"
    assert profile["total_loc"] == 0
    assert profile["file_count"] == 0
    assert profile["triggers"] == []


# --- transparency fields ----------------------------------------------------


def test_score_is_sum_of_breakdown():
    profile = compute_complexity_profile({"a.py": "import requests\n" * 4})
    assert profile["score"] == sum(profile["score_breakdown"].values())


def test_breakdown_and_matched_keywords():
    profile = compute_complexity_profile({"a.py": "password = 'x'\n"})
    assert profile["route"] == "heavy"
    assert profile["score_breakdown"]["risk"] == 3  # 1 hit * WEIGHT_RISK
    assert "password" in profile["matched_risk_keywords"]
    assert any("risk_keywords" in t for t in profile["triggers"])


def test_light_has_no_triggers():
    profile = compute_complexity_profile({"a.py": "x = 1\n"})
    assert profile["route"] == "light"
    assert profile["triggers"] == []


# --- language-agnostic API import detection ---------------------------------


def test_js_require_detected():
    profile = compute_complexity_profile({"a.js": "const axios = require('axios')\n"})
    assert profile["api_imports"] >= 1


def test_js_import_from_detected():
    profile = compute_complexity_profile({"a.ts": "import http from 'http'\n"})
    assert profile["api_imports"] >= 1


def test_go_net_http_detected():
    profile = compute_complexity_profile({"main.go": 'import "net/http"\n'})
    assert profile["api_imports"] >= 1


def test_java_sql_detected():
    profile = compute_complexity_profile({"D.java": "import java.sql.Connection;\n"})
    assert profile["api_imports"] >= 1


# --- word-boundary risk matching (no incidental-substring false positives) ---


def test_incidental_sql_substring_not_flagged():
    # "sql" inside mysql/postgresql/nosql must NOT trip the risk keyword.
    code = "mysql_settings = {}\npostgresql_dsn = 'x'\nnosql_mode = False\n"
    profile = compute_complexity_profile({"cfg.py": code})
    assert profile["risk_hits"] == 0
    assert profile["route"] == "light"


def test_incidental_token_and_secret_substrings_not_flagged():
    code = "class JsonTokenizer:\n    pass\nsecretary = 'Pat'\n"
    profile = compute_complexity_profile({"a.py": code})
    assert profile["risk_hits"] == 0
    assert profile["route"] == "light"


def test_real_sql_keyword_still_flagged():
    # A standalone `sql` identifier and inline SELECT are still risks.
    profile = compute_complexity_profile({"q.py": "sql = 'SELECT * FROM t'\n"})
    assert profile["risk_hits"] >= 1
    assert profile["route"] == "heavy"


def test_real_token_keyword_still_flagged():
    profile = compute_complexity_profile({"a.py": "token = fetch()\n"})
    assert profile["risk_hits"] >= 1
    assert profile["route"] == "heavy"
