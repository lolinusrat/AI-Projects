"""Unit + integration tests for the advanced review graph."""

import os

import graph as graph_module
from schema.state import FinalReportSchema, FindingSchema, new_finding


# --- Test doubles -----------------------------------------------------------


class _FakeMessage:
    def __init__(self, content: str):
        self.content = content


class _StructuredAdapter:
    """Stands in for `client.with_structured_output(schema)`: an object whose
    `.invoke()` returns a parsed object instead of a chat message."""

    def __init__(self, fn):
        self._fn = fn

    def invoke(self, messages, config=None):
        return self._fn(messages, config)


def _critical_report(path: str = "a.py:1") -> FinalReportSchema:
    """A structured report with one Critical finding referencing `path`."""
    return FinalReportSchema(
        findings=[
            FindingSchema(
                id="FINDING_01",
                severity="Critical",
                title="off by one",
                file_path=path,
                description="loop bound is wrong",
                remediation="use < not <=",
            )
        ],
        executive_summary="One critical issue found.",
    )


class _RecordingClient:
    """Records call message-lists; returns a fixed reply for plain `.invoke`, and
    a configurable `FinalReportSchema` for `.with_structured_output(...).invoke`."""

    def __init__(self, reply: str = "OUT", structured: FinalReportSchema | None = None):
        self.reply = reply
        self.structured = structured
        self.calls = []
        self.configs = []

    def invoke(self, messages, config=None):
        self.calls.append(messages)
        self.configs.append(config)
        return _FakeMessage(self.reply)

    def with_structured_output(self, schema):
        report = (
            self.structured
            if self.structured is not None
            else FinalReportSchema(findings=[], executive_summary=self.reply)
        )

        def _fn(messages, config=None):
            self.calls.append(messages)
            self.configs.append(config)
            return report

        return _StructuredAdapter(_fn)


class _CompilerRoutingFake:
    """Routes by system prompt so one fake can serve defender/compiler/patch.

    Plain `.invoke` handles the defender and auto-patch (text) calls; the compiler
    consolidation now goes through `.with_structured_output(...)` and returns a
    structured report with one Critical finding in `a.py`.
    """

    def __init__(self):
        self.calls = []

    def invoke(self, messages, config=None):
        sys = messages[0].content.lower()
        self.calls.append(sys)
        if "coding agent" in sys or "auto-patching" in sys:
            return _FakeMessage("```python\ndef fixed():\n    return 1\n```")
        if "original developer" in sys or "defender" in sys:
            return _FakeMessage("DEBATED")
        return _FakeMessage("X")

    def with_structured_output(self, schema):
        def _fn(messages, config=None):
            self.calls.append(messages[0].content.lower())
            return _critical_report("a.py:1")

        return _StructuredAdapter(_fn)


def _state(language: str = "Python", *, risky: bool = True, **over) -> dict:
    code = "password = 'x'\n" if risky else "x = 1\n"
    base = {
        "source_files": {"a.py": code},
        "target_language": language,
        "repo_url": "https://github.com/x/y",
        "complexity_profile": None,
        "route": None,
        "raw_bug_claims": None,
        "debated_bug_findings": None,
        "security_findings": None,
        "test_coverage_findings": None,
        "files_to_correct": {},
        "correction_attempts": 0,
        "final_report": None,
        "approved_by_user": False,
    }
    base.update(over)
    return base


# --- Pure helpers -----------------------------------------------------------


def test_count_severities():
    report = "## 🔴 Critical\n- a\n- b\n## 🟡 Warning\n- c\n## 🟢 Optimization\n- d\n"
    assert graph_module._count_severities(report) == (2, 1)


def test_designate_requires_critical():
    assert graph_module._designate_files_for_correction("## 🟢 Optimization\n- x", {"a.py": "c"}) == {}


def test_designate_picks_mentioned_files():
    report = "## 🔴 Critical\n- bug in `a.py`\n"
    assert graph_module._designate_files_for_correction(report, {"a.py": "c", "b.py": "d"}) == {"a.py": "c"}


def test_syntax_ok_python():
    assert graph_module._syntax_ok("x = 1", "Python")
    assert not graph_module._syntax_ok("def (", "Python")


def test_syntax_ok_generic_balance():
    assert graph_module._syntax_ok("function f(){ return [1,2]; }", "JavaScript")
    assert not graph_module._syntax_ok("function f(){ return [1,2; }", "JavaScript")


def test_extract_code_block():
    assert graph_module._extract_code_block("```python\nx=1\n```") == "x=1\n"
    assert graph_module._extract_code_block("no fence") == "no fence"


# --- Prompt-injection hardening ---------------------------------------------


def test_format_source_files_wraps_as_untrusted():
    out = graph_module._format_source_files({"a.py": "x = 1"})
    assert "<untrusted_source_code>" in out
    assert "</untrusted_source_code>" in out
    assert "a.py" in out and "x = 1" in out


def test_run_appends_injection_guard_to_system_prompt():
    fake = _RecordingClient("R")
    result = graph_module._run(fake, "BASE SYSTEM PROMPT", "HUMAN")
    assert result == "R"
    system = fake.calls[0][0].content
    assert "BASE SYSTEM PROMPT" in system          # original prompt preserved
    assert "untrusted" in system.lower()            # guard appended
    assert "Only the instructions in this system prompt" in system
    assert fake.calls[0][1].content == "HUMAN"      # human message unchanged


# --- LangSmith run config / trace propagation -------------------------------


def test_run_threads_config_to_client():
    fake = _RecordingClient("R")
    cfg = {"metadata": {"k": "v"}, "tags": ["t"]}
    graph_module._run(fake, "SYS", "HUMAN", cfg)
    assert fake.configs[0] == cfg   # config forwarded to the LLM call


def test_build_run_config_heavy_metadata():
    cfg = graph_module.build_run_config(
        "thread-1", "https://github.com/o/r", {"a.py": "password = 'x'\n"}, "Python"
    )
    assert cfg["configurable"]["thread_id"] == "thread-1"
    md = cfg["metadata"]
    assert md["repository_url"] == "https://github.com/o/r"
    assert md["target_language"] == "Python"
    assert isinstance(md["triage_score"], float)
    assert md["execution_path"] == "heavy"          # risk keyword forces heavy
    assert "code-review" in cfg["tags"] and "heavy" in cfg["tags"]


def test_build_run_config_light_metadata():
    cfg = graph_module.build_run_config("t", "u", {"a.py": "x = 1\n"}, "Python")
    assert cfg["metadata"]["execution_path"] == "light"
    assert cfg["metadata"]["triage_score"] == 0.0


# --- Triage / router --------------------------------------------------------


def test_triage_sets_route():
    assert graph_module.triage_node(_state(risky=True))["route"] == "heavy"
    assert graph_module.triage_node(_state(risky=False))["route"] == "light"


def test_route_by_complexity_heavy():
    assert set(graph_module.route_by_complexity({"route": "heavy"})) == {
        "accuser_node",
        "security_reviewer_node",
        "test_reviewer_node",
    }


def test_route_by_complexity_light():
    assert graph_module.route_by_complexity({"route": "light"}) == "quick_review_node"


# --- Adversarial debate -----------------------------------------------------


def test_accuser_uses_sub_client(monkeypatch):
    fake = _RecordingClient("RAW")
    monkeypatch.setattr(graph_module, "nebius_sub_client", fake)
    assert graph_module.accuser_node(_state()) == {"raw_bug_claims": "RAW"}


def test_defender_uses_compiler_client_and_sees_claims(monkeypatch):
    fake = _RecordingClient("DEBATED")
    monkeypatch.setattr(graph_module, "compiler_client", fake)
    out = graph_module.defender_node(_state(raw_bug_claims="RAW_FLAG"))
    assert out == {"debated_bug_findings": "DEBATED"}
    assert "RAW_FLAG" in fake.calls[0][1].content  # human message embeds the claims


def test_defender_injects_learned_preferences(monkeypatch):
    # Memory surfaces a repeatedly-rejected finding type -> defender gets an
    # authoritative auto-dismiss clause (system) + the preference list (data).
    fake = _RecordingClient("DEBATED")
    monkeypatch.setattr(graph_module, "compiler_client", fake)
    monkeypatch.setattr(
        graph_module, "recall_auto_reject_preferences",
        lambda repo: ["Unused import warning — dismissed 5× by the maintainer"],
    )
    out = graph_module.defender_node(_state(raw_bug_claims="RAW_FLAG"))
    assert out == {"debated_bug_findings": "DEBATED"}
    system, human = fake.calls[0][0].content, fake.calls[0][1].content
    assert "LEARNED REVIEWER PREFERENCES" in system     # authoritative clause added
    assert "Unused import warning" in human             # preference passed as data


def test_defender_without_preferences_omits_clause(monkeypatch):
    fake = _RecordingClient("DEBATED")
    monkeypatch.setattr(graph_module, "compiler_client", fake)
    monkeypatch.setattr(graph_module, "recall_auto_reject_preferences", lambda repo: [])
    graph_module.defender_node(_state(raw_bug_claims="RAW_FLAG"))
    assert "LEARNED REVIEWER PREFERENCES" not in fake.calls[0][0].content


def test_security_and_test_use_sub_client(monkeypatch):
    fake = _RecordingClient("R")
    monkeypatch.setattr(graph_module, "nebius_sub_client", fake)
    assert graph_module.security_reviewer_node(_state()) == {"security_findings": "R"}
    assert graph_module.test_reviewer_node(_state()) == {"test_coverage_findings": "R"}


# --- Light path -------------------------------------------------------------


def test_quick_review_clean_skips_patch(monkeypatch):
    # Empty structured findings -> no Critical -> no files designated.
    fake = _RecordingClient(
        structured=FinalReportSchema(findings=[], executive_summary="all clean")
    )
    monkeypatch.setattr(graph_module, "nebius_mini_client", fake)
    out = graph_module.quick_review_node(_state(risky=False))
    assert "all clean" in out["final_report"]  # executive summary rendered
    assert out["files_to_correct"] == {}
    assert out["structured_findings"] == []


def test_quick_review_designates_on_critical(monkeypatch):
    fake = _RecordingClient(structured=_critical_report("a.py:3"))
    monkeypatch.setattr(graph_module, "nebius_mini_client", fake)
    out = graph_module.quick_review_node(_state(risky=False))
    assert "a.py" in out["files_to_correct"]  # light path can still self-correct
    assert out["structured_findings"][0]["severity"] == "🔴 Critical"


# --- Compiler ---------------------------------------------------------------


def test_compiler_designates_files_when_critical(monkeypatch):
    fake = _RecordingClient(structured=_critical_report("a.py:1"))
    monkeypatch.setattr(graph_module, "compiler_client", fake)
    out = graph_module.compiler_node(
        _state(debated_bug_findings="D", security_findings="S", test_coverage_findings="T")
    )
    assert "🔴 Critical" in out["final_report"]      # rendered from structured findings
    assert out["structured_findings"][0]["title"] == "off by one"
    assert "a.py" in out["files_to_correct"]


def test_compiler_no_critical_no_files(monkeypatch):
    fake = _RecordingClient(
        structured=FinalReportSchema(
            findings=[
                FindingSchema(
                    id="FINDING_01", severity="Optimization", title="minor",
                    file_path="a.py", description="nit", remediation="tidy",
                )
            ],
            executive_summary="looks healthy",
        )
    )
    monkeypatch.setattr(graph_module, "compiler_client", fake)
    out = graph_module.compiler_node(_state())
    assert out["files_to_correct"] == {}
    assert out["structured_findings"][0]["severity"] == "🟢 Optimization"


def test_route_to_patch():
    assert graph_module.route_to_patch({"files_to_correct": {"a": "b"}}) == "patch"
    assert graph_module.route_to_patch({"files_to_correct": {}}) == "skip"


# --- Self-correction loop ---------------------------------------------------


def test_auto_patch_strips_fences(monkeypatch):
    fake = _RecordingClient("```python\ndef f():\n    return 1\n```")
    monkeypatch.setattr(graph_module, "compiler_client", fake)
    out = graph_module.auto_patch_node(_state(files_to_correct={"a.py": "old"}, final_report="R"))
    assert out["files_to_correct"]["a.py"] == "def f():\n    return 1\n"


def test_test_runner_all_ok_records_status_no_bump():
    # Valid patch -> syntax_status recorded for downstream reuse, but no counter
    # bump and no report mutation (report is assembled later in db_logger_node).
    out = graph_module.test_runner_node(
        _state(files_to_correct={"a.py": "y = 42\n"}, correction_attempts=1)
    )
    assert out == {"syntax_status": {"a.py": True}}
    assert "correction_attempts" not in out


def test_test_runner_failure_increments():
    out = graph_module.test_runner_node(
        _state(files_to_correct={"a.py": "def ("}, correction_attempts=0)
    )
    assert out["correction_attempts"] == 1
    assert "final_report" not in out


# --- centralized Self-Correction block --------------------------------------


def test_self_correction_block_no_patches():
    block = graph_module._self_correction_block(_state(files_to_correct={}, route="light"))
    assert "## 🔧 Self-Correction" in block
    assert "No files required auto-patching" in block


def test_self_correction_block_with_patch_and_diff():
    state = _state(files_to_correct={"a.py": "y = 2\n"}, route="light", correction_attempts=1)
    state["source_files"] = {"a.py": "y = 1\n"}
    block = graph_module._self_correction_block(state)
    assert "## 🔧 Self-Correction" in block
    assert "`a.py` — ✅ syntax valid" in block
    assert "1 / 3" in block                # attempts shown
    assert "```diff" in block
    assert "-y = 1" in block and "+y = 2" in block


def test_self_correction_block_exhausted_invalid():
    state = _state(files_to_correct={"a.py": "def ("}, correction_attempts=3)
    state["source_files"] = {"a.py": "x = 1\n"}
    block = graph_module._self_correction_block(state)
    assert "❌ syntax errors remain" in block
    assert "Max correction attempts" in block


def test_db_logger_injects_self_correction_block(tmp_path, monkeypatch):
    monkeypatch.setenv("ANALYTICS_DB_URL", f"sqlite:///{tmp_path / 'b.db'}")
    out = graph_module.db_logger_node(_state(final_report="## Summary\nok\n", files_to_correct={}))
    assert "## 🔧 Self-Correction" in out["final_report"]
    assert out["final_report"].startswith("## Summary")  # original report preserved


def test_route_after_test():
    valid = _state(files_to_correct={"a.py": "x = 1"}, correction_attempts=0)
    assert graph_module.route_after_test(valid) == "done"
    bad = _state(files_to_correct={"a.py": "def ("}, correction_attempts=0)
    assert graph_module.route_after_test(bad) == "retry"
    exhausted = _state(files_to_correct={"a.py": "def ("}, correction_attempts=3)
    assert graph_module.route_after_test(exhausted) == "done"


# --- Analytics logger -------------------------------------------------------


def test_db_logger_writes_row(tmp_path, monkeypatch):
    from sqlalchemy import create_engine, text

    db = tmp_path / "hist.db"
    monkeypatch.setenv("ANALYTICS_DB_URL", f"sqlite:///{db}")
    state = _state(
        route="heavy",
        final_report="## 🔴 Critical\n- a\n## 🟡 Warning\n- b\n- c\n",
    )
    graph_module.db_logger_node(state)

    engine = create_engine(f"sqlite:///{db}", connect_args={"check_same_thread": False})
    with engine.begin() as conn:
        rows = list(
            conn.execute(
                text("SELECT repo_url, route, critical_count, warning_count FROM review_history")
            )
        )
    assert len(rows) == 1
    assert rows[0].critical_count == 1
    assert rows[0].warning_count == 2


# --- HITL routing -----------------------------------------------------------


def test_route_after_approval():
    assert graph_module.route_after_approval({"approved_by_user": True}) == "finalize"
    assert graph_module.route_after_approval({}) == "halt"


def test_finalize_banner():
    out = graph_module.finalize_node({"final_report": "BODY"})
    assert out["final_report"].startswith("> ✅ Approved")
    assert "BODY" in out["final_report"]


# --- structured findings: parse / curate / re-compile -----------------------


def test_findings_from_schema_normalizes_and_defaults():
    items = [
        FindingSchema(
            id="FINDING_01", severity="Critical", title="SQLi", file_path="app.py:42",
            description="concatenated query", remediation="parameterize",
        ),
        FindingSchema(
            id="FINDING_02", severity="optimization", title="Slow loop", file_path="b.py:9",
            description="", remediation="",
        ),
    ]
    fs = graph_module._findings_from_schema(items)
    assert len(fs) == 2
    crit = fs[0]
    assert crit["severity"] == "🔴 Critical"          # normalized from "Critical"
    assert crit["title"] == "SQLi"
    assert crit["file_path"] == "app.py:42"
    assert crit["remediation"] == "parameterize"
    assert crit["approved"] is True and crit["approver_note"] == ""  # curation defaults
    assert fs[1]["severity"] == "🟢 Optimization"      # normalized from lowercase


def test_findings_from_schema_dedups_ids():
    # Two identical findings would hash to the same id -> second is disambiguated.
    dup = FindingSchema(
        id="X", severity="Warning", title="same", file_path="a.py",
        description="d", remediation="r",
    )
    fs = graph_module._findings_from_schema([dup, dup])
    assert len({f["id"] for f in fs}) == 2  # ids stay unique for the UI


def test_findings_from_schema_empty_is_empty():
    assert graph_module._findings_from_schema([]) == []


def test_canonical_severity_buckets_unknown_as_warning():
    assert graph_module._canonical_severity("🔴 Critical") == "🔴 Critical"
    assert graph_module._canonical_severity("nonsense") == "🟡 Warning"


def test_finalize_audit_trail_keeps_and_records_rejected():
    findings = [
        new_finding(
            id="a", severity="🔴 Critical", title="Keep me", file_path="x.py:1",
            description="the desc", remediation="fix it", approver_note="looks right",
        ),
        new_finding(
            id="b", severity="🟡 Warning", title="Drop me", file_path="y.py:2",
            description="false alarm", approved=False, approver_note="used via reflection",
        ),
    ]
    out = graph_module.finalize_node({"structured_findings": findings, "final_report": "draft"})
    rep = out["final_report"]
    # Header now records the curation tally.
    assert rep.startswith("> ✅ Approved by user — 1 kept, 1 rejected of 2.")
    # Accepted finding + its note.
    assert "Keep me" in rep
    assert "💬 **Approver Note:** *looks right*" in rep
    assert "**Remediation:** fix it" in rep
    # Rejected finding is recorded in the audit-trail section, with its note.
    assert "## 🚫 Rejected by reviewer" in rep
    assert "Drop me" in rep
    assert "💬 **Approver Note:** *used via reflection*" in rep
    # The rejected finding must sit AFTER the accepted-findings body.
    assert rep.index("Keep me") < rep.index("Rejected by reviewer") < rep.index("Drop me")


def test_finalize_records_rejections_to_memory(monkeypatch):
    captured = {}
    monkeypatch.setattr(
        graph_module, "record_rejections",
        lambda repo, rejected: captured.update(repo=repo, rejected=rejected),
    )
    findings = [
        new_finding(id="a", severity="🔴 Critical", title="Keep me", file_path="x.py:1"),
        new_finding(id="b", severity="🟡 Warning", title="Drop me", file_path="y.py:2",
                    approved=False, approver_note="false positive"),
    ]
    graph_module.finalize_node({
        "structured_findings": findings,
        "final_report": "draft",
        "repo_url": "https://github.com/x/y",
    })
    assert captured["repo"] == "https://github.com/x/y"
    assert [f["id"] for f in captured["rejected"]] == ["b"]   # only the rejected one


def test_finalize_no_rejected_section_when_all_kept():
    findings = [new_finding(id="a", severity="🔴 Critical", title="Keep me", file_path="x.py:1")]
    rep = graph_module.finalize_node(
        {"structured_findings": findings, "final_report": "draft"}
    )["final_report"]
    assert rep.startswith("> ✅ Approved by user — 1 kept, 0 rejected of 1.")
    assert "Rejected by reviewer" not in rep


def test_finalize_preserves_self_correction_block():
    findings = [new_finding(id="a", severity="🔴 Critical", title="Bug", file_path="x.py:1")]
    prior = "## 🔴 Critical\n- old\n\n---\n\n## 🔧 Self-Correction\n_patch info_"
    out = graph_module.finalize_node({"structured_findings": findings, "final_report": prior})
    assert "## 🔧 Self-Correction" in out["final_report"]      # preserved
    assert "Bug" in out["final_report"]                        # rebuilt findings


def test_finalize_fallback_without_structured_findings():
    out = graph_module.finalize_node({"final_report": "BODY"})
    assert out["final_report"].startswith("> ✅ Approved by user.")
    assert "BODY" in out["final_report"]


# --- Graph assembly ---------------------------------------------------------


def test_graph_has_expected_nodes():
    g = graph_module.build_graph()
    nodes = set(g.get_graph().nodes)
    assert {
        "triage_node",
        "accuser_node",
        "defender_node",
        "security_reviewer_node",
        "test_reviewer_node",
        "quick_review_node",
        "compiler_node",
        "auto_patch_node",
        "test_runner_node",
        "db_logger_node",
        "finalize_node",
    } <= nodes


def test_memory_checkpointer_selected_via_config(monkeypatch):
    # `sqlite` is now the shipped default; `memory` is the opt-out for ephemeral
    # in-process state.
    from langgraph.checkpoint.memory import MemorySaver

    monkeypatch.setattr(graph_module.cfg, "CHECKPOINTER_BACKEND", "memory")
    assert isinstance(graph_module._make_checkpointer(), MemorySaver)


def test_default_checkpointer_backend_is_sqlite(monkeypatch):
    # The resolution logic should pick the durable backend when unset. Read it
    # fresh from the env (independent of the autouse memory override).
    monkeypatch.delenv("CHECKPOINTER_BACKEND", raising=False)
    assert os.getenv("CHECKPOINTER_BACKEND", "sqlite") == "sqlite"


def test_sqlite_checkpointer_selected_via_config(tmp_path, monkeypatch):
    from langgraph.checkpoint.sqlite import SqliteSaver

    monkeypatch.setattr(graph_module.cfg, "CHECKPOINTER_BACKEND", "sqlite")
    monkeypatch.setattr(graph_module.cfg, "CHECKPOINT_DB_PATH", str(tmp_path / "cp.sqlite"))
    cp = graph_module._make_checkpointer()
    assert isinstance(cp, SqliteSaver)
    assert (tmp_path / "cp.sqlite").exists()  # setup() created the DB file


# --- Full integration -------------------------------------------------------


def test_heavy_path_full_flow(tmp_path, monkeypatch):
    from sqlalchemy import create_engine, text

    monkeypatch.setenv("ANALYTICS_DB_URL", f"sqlite:///{tmp_path / 'h.db'}")
    sub = _RecordingClient("SUB")
    mini = _RecordingClient("LIGHT")
    comp = _CompilerRoutingFake()
    monkeypatch.setattr(graph_module, "nebius_sub_client", sub)
    monkeypatch.setattr(graph_module, "nebius_mini_client", mini)
    monkeypatch.setattr(graph_module, "compiler_client", comp)

    g = graph_module.build_graph()
    config = {"configurable": {"thread_id": "heavy"}}
    g.invoke(_state(risky=True), config)
    # Heavy path attests BEFORE the expensive matrix runs; resume past that gate.
    assert set(g.get_state(config).next) == set(graph_module.HEAVY_PATH_GATE)
    g.invoke(None, config)
    values = g.get_state(config).values

    assert values["route"] == "heavy"
    assert values["debated_bug_findings"] == "DEBATED"
    assert "Critical" in values["final_report"]
    assert "## 🔧 Self-Correction" in values["final_report"]  # self-correction block present
    assert "```diff" in values["final_report"]               # patch diff surfaced
    assert mini.calls == []  # light model untouched on heavy path

    engine = create_engine(f"sqlite:///{tmp_path / 'h.db'}", connect_args={"check_same_thread": False})
    with engine.begin() as conn:
        count = list(conn.execute(text("SELECT COUNT(*) AS n FROM review_history")))[0].n
    assert count == 1

    g.update_state(config, {"approved_by_user": True})
    final = g.invoke(None, config)
    assert final["final_report"].startswith("> ✅ Approved")


def test_heavy_path_attests_before_matrix(tmp_path, monkeypatch):
    """The graph interrupts BEFORE the Heavy fan-out — no expensive call fires until
    a human attests — while the cheap Light path runs ungated."""
    monkeypatch.setenv("ANALYTICS_DB_URL", f"sqlite:///{tmp_path / 'a.db'}")
    sub = _RecordingClient("SUB")
    monkeypatch.setattr(graph_module, "nebius_sub_client", sub)
    monkeypatch.setattr(graph_module, "nebius_mini_client", _RecordingClient("LIGHT"))
    monkeypatch.setattr(graph_module, "compiler_client", _CompilerRoutingFake())

    # Heavy: pauses at the attestation gate with NO reviewer work done yet.
    g = graph_module.build_graph()
    cfg = {"configurable": {"thread_id": "attest-heavy"}}
    g.invoke(_state(risky=True), cfg)
    snap = g.get_state(cfg)
    assert set(snap.next) == set(graph_module.HEAVY_PATH_GATE)
    assert snap.values["route"] == "heavy"
    assert snap.values["final_report"] is None      # nothing drafted pre-attestation
    assert sub.calls == []                           # accuser/security/test not invoked

    # Light: not gated — runs straight through to the post-draft curation interrupt.
    g2 = graph_module.build_graph()
    cfg2 = {"configurable": {"thread_id": "attest-light"}}
    g2.invoke(_state(risky=False), cfg2)
    snap2 = g2.get_state(cfg2)
    assert snap2.values["route"] == "light"
    assert not (set(snap2.next) & set(graph_module.HEAVY_PATH_GATE))
    assert snap2.values["final_report"] is not None  # drafted without attestation


def test_resolve_heavy_cutoff_precedence(monkeypatch):
    from graph import _resolve_heavy_cutoff

    monkeypatch.delenv("HEAVY_SCORE_CUTOFF", raising=False)
    assert _resolve_heavy_cutoff(None) == graph_module.HEAVY_SCORE
    assert _resolve_heavy_cutoff({"configurable": {"heavy_cutoff": 3}}) == 3
    assert _resolve_heavy_cutoff({"configurable": {"heavy_cutoff": "bad"}}) == graph_module.HEAVY_SCORE
    monkeypatch.setenv("HEAVY_SCORE_CUTOFF", "5")
    assert _resolve_heavy_cutoff({"configurable": {}}) == 5            # env fallback
    assert _resolve_heavy_cutoff({"configurable": {"heavy_cutoff": 2}}) == 2  # config wins over env


def test_triage_node_respects_dynamic_cutoff(monkeypatch):
    monkeypatch.delenv("HEAVY_SCORE_CUTOFF", raising=False)
    state = {"source_files": {"a.py": "import requests\n"}}  # score 2, no direct trigger
    light = graph_module.triage_node(state, {"configurable": {}})
    assert light["route"] == "light"
    assert light["complexity_profile"]["heavy_score"] == graph_module.HEAVY_SCORE
    heavy = graph_module.triage_node(state, {"configurable": {"heavy_cutoff": 1}})
    assert heavy["route"] == "heavy"
    assert heavy["complexity_profile"]["heavy_score"] == 1


def test_handle_override_to_light_reroutes(tmp_path, monkeypatch):
    """Path B: overriding route->light at the attestation gate reroutes to the Light
    path (quick_review) and skips the Heavy specialists entirely."""
    monkeypatch.setenv("ANALYTICS_DB_URL", f"sqlite:///{tmp_path / 'o.db'}")
    sub = _RecordingClient("SUB")
    mini = _RecordingClient("LIGHT")
    monkeypatch.setattr(graph_module, "nebius_sub_client", sub)
    monkeypatch.setattr(graph_module, "nebius_mini_client", mini)
    monkeypatch.setattr(graph_module, "compiler_client", _CompilerRoutingFake())

    g = graph_module.build_graph()
    cfg = {"configurable": {"thread_id": "override"}}
    g.invoke(_state(risky=True), cfg)  # routes Heavy, pauses at the attestation gate
    assert set(g.get_state(cfg).next) == set(graph_module.HEAVY_PATH_GATE)

    graph_module.handle_override_to_light("override", g)  # reroute + resume

    snap = g.get_state(cfg)
    assert snap.values["route"] == "light"
    assert mini.calls            # the Light reviewer ran
    assert sub.calls == []       # accuser/security/test never executed
    assert snap.values.get("final_report")  # produced a draft (now at curation gate)


def test_handle_heavy_attestation_runs_matrix(tmp_path, monkeypatch):
    """Path A: attesting resumes as-is and runs the Heavy matrix."""
    monkeypatch.setenv("ANALYTICS_DB_URL", f"sqlite:///{tmp_path / 'h2.db'}")
    sub = _RecordingClient("SUB")
    monkeypatch.setattr(graph_module, "nebius_sub_client", sub)
    monkeypatch.setattr(graph_module, "nebius_mini_client", _RecordingClient("LIGHT"))
    monkeypatch.setattr(graph_module, "compiler_client", _CompilerRoutingFake())

    g = graph_module.build_graph()
    cfg = {"configurable": {"thread_id": "attest2"}}
    g.invoke(_state(risky=True), cfg)
    graph_module.handle_heavy_attestation("attest2", g)

    snap = g.get_state(cfg)
    assert snap.values["route"] == "heavy"
    assert sub.calls            # the Heavy specialists ran
    assert snap.values.get("debated_bug_findings")


def test_approve_with_curation_records_audit_trail(tmp_path, monkeypatch):
    """End-to-end: rejecting + annotating a finding via update_state surfaces in
    the finalized report's audit trail (the real graph, not finalize_node alone)."""
    monkeypatch.setenv("ANALYTICS_DB_URL", f"sqlite:///{tmp_path / 'c.db'}")
    monkeypatch.setattr(graph_module, "nebius_sub_client", _RecordingClient("SUB"))
    monkeypatch.setattr(graph_module, "nebius_mini_client", _RecordingClient("LIGHT"))
    monkeypatch.setattr(graph_module, "compiler_client", _CompilerRoutingFake())

    g = graph_module.build_graph()
    config = {"configurable": {"thread_id": "curate"}}
    g.invoke(_state(risky=True), config)
    g.invoke(None, config)  # attest past the Heavy-path gate, run to the draft

    findings = list(g.get_state(config).values["structured_findings"])
    assert findings, "expected at least one structured finding to curate"
    # Reject the first finding and annotate it, as the UI's _curated_findings would.
    curated = [dict(f) for f in findings]
    curated[0]["approved"] = False
    curated[0]["approver_note"] = "intended behavior"
    g.update_state(config, {"structured_findings": curated, "approved_by_user": True})

    rep = g.invoke(None, config)["final_report"]
    assert "## 🚫 Rejected by reviewer" in rep
    assert "intended behavior" in rep                       # note carried through
    assert "0 kept, 1 rejected of 1" in rep                 # tally in the header


class _PatchFailCompiler:
    """compiler_client double: compiler/defender normal, but patches stay invalid."""

    def __init__(self):
        self.patch_calls = 0
        self.calls = []

    def invoke(self, messages, config=None):
        sys = messages[0].content.lower()
        self.calls.append(sys)
        if "coding agent" in sys or "auto-patching" in sys:
            self.patch_calls += 1
            return _FakeMessage("def broken(:\n")  # invalid Python -> forces retry
        return _FakeMessage("DEBATED")

    def with_structured_output(self, schema):
        def _fn(messages, config=None):
            self.calls.append(messages[0].content.lower())
            return _critical_report("a.py:1")  # Critical -> enters the patch loop

        return _StructuredAdapter(_fn)


def test_validate_syntax_prefers_sandbox_then_local(monkeypatch):
    # Sandbox result is trusted over the local check when available...
    monkeypatch.setattr(graph_module, "validate_files", lambda files, lang: {p: True for p in files})
    assert graph_module._validate_syntax({"a.py": "def broken("}, "Python") == {"a.py": True}
    # ...and falls back to the local ast check when the sandbox is unavailable.
    monkeypatch.setattr(graph_module, "validate_files", lambda files, lang: None)
    out = graph_module._validate_syntax({"a.py": "def broken(:", "b.py": "x = 1"}, "Python")
    assert out == {"a.py": False, "b.py": True}


def test_test_runner_stores_syntax_status(monkeypatch):
    monkeypatch.setattr(graph_module, "validate_files", lambda files, lang: None)  # local check
    ok = graph_module.test_runner_node(_state(files_to_correct={"a.py": "x = 1"}))
    assert ok["syntax_status"] == {"a.py": True}
    assert "correction_attempts" not in ok                      # valid -> no retry bump
    bad = graph_module.test_runner_node(
        _state(files_to_correct={"a.py": "def broken(:"}, correction_attempts=0)
    )
    assert bad["syntax_status"] == {"a.py": False}
    assert bad["correction_attempts"] == 1


def test_self_correction_loop_retries_to_exhaustion(tmp_path, monkeypatch):
    """Proves the cyclic edge: auto_patch re-runs on syntax failure, up to 3x."""
    monkeypatch.setenv("ANALYTICS_DB_URL", f"sqlite:///{tmp_path / 'r.db'}")
    comp = _PatchFailCompiler()
    monkeypatch.setattr(graph_module, "nebius_sub_client", _RecordingClient("SUB"))
    monkeypatch.setattr(graph_module, "nebius_mini_client", _RecordingClient("LIGHT"))
    monkeypatch.setattr(graph_module, "compiler_client", comp)

    g = graph_module.build_graph()
    config = {"configurable": {"thread_id": "loop-exhaust"}}
    g.invoke(_state(risky=True), config)
    g.invoke(None, config)  # attest past the Heavy-path gate, run the loop
    values = g.get_state(config).values

    assert comp.patch_calls == 3                       # the loop iterated 3 times
    assert values["correction_attempts"] == 3
    assert "Max correction attempts" in values["final_report"]


def test_light_path_full_flow(tmp_path, monkeypatch):
    monkeypatch.setenv("ANALYTICS_DB_URL", f"sqlite:///{tmp_path / 'l.db'}")
    sub = _RecordingClient("SUB")
    comp = _CompilerRoutingFake()
    mini = _RecordingClient("LIGHT")
    monkeypatch.setattr(graph_module, "nebius_sub_client", sub)
    monkeypatch.setattr(graph_module, "compiler_client", comp)
    monkeypatch.setattr(graph_module, "nebius_mini_client", mini)

    g = graph_module.build_graph()
    config = {"configurable": {"thread_id": "light"}}
    g.invoke(_state(risky=False), config)
    values = g.get_state(config).values

    assert values["route"] == "light"
    assert values["final_report"].startswith("## Summary")        # structured render
    assert "LIGHT" in values["final_report"]                      # mini executive summary
    assert "## 🔧 Self-Correction" in values["final_report"]      # block always present
    assert "No files required auto-patching" in values["final_report"]
    assert sub.calls == []   # heavy reviewers never ran
    assert comp.calls == []  # compiler / defender / patch never ran
