"""Unit + integration tests for the advanced review graph."""

import graph as graph_module
from schema.state import new_finding


# --- Test doubles -----------------------------------------------------------


class _FakeMessage:
    def __init__(self, content: str):
        self.content = content


class _RecordingClient:
    """Records call message-lists, returns a fixed reply."""

    def __init__(self, reply: str = "OUT"):
        self.reply = reply
        self.calls = []
        self.configs = []

    def invoke(self, messages, config=None):
        self.calls.append(messages)
        self.configs.append(config)
        return _FakeMessage(self.reply)


class _CompilerRoutingFake:
    """Routes by system prompt so one fake can serve defender/compiler/patch."""

    def __init__(self):
        self.calls = []

    def invoke(self, messages, config=None):
        sys = messages[0].content.lower()
        self.calls.append(sys)
        if "coding agent" in sys or "auto-patching" in sys:
            return _FakeMessage("```python\ndef fixed():\n    return 1\n```")
        if "consolidat" in sys or "compiling" in sys:
            return _FakeMessage("## 🔴 Critical\n- Bug in `a.py`:1 — off by one\n")
        if "original developer" in sys or "defender" in sys:
            return _FakeMessage("DEBATED")
        return _FakeMessage("X")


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


def test_security_and_test_use_sub_client(monkeypatch):
    fake = _RecordingClient("R")
    monkeypatch.setattr(graph_module, "nebius_sub_client", fake)
    assert graph_module.security_reviewer_node(_state()) == {"security_findings": "R"}
    assert graph_module.test_reviewer_node(_state()) == {"test_coverage_findings": "R"}


# --- Light path -------------------------------------------------------------


def test_quick_review_clean_skips_patch(monkeypatch):
    fake = _RecordingClient("LIGHT")  # no Critical section -> no files designated
    monkeypatch.setattr(graph_module, "nebius_mini_client", fake)
    out = graph_module.quick_review_node(_state(risky=False))
    assert out["final_report"] == "LIGHT"
    assert out["files_to_correct"] == {}


def test_quick_review_designates_on_critical(monkeypatch):
    fake = _RecordingClient("## 🔴 Critical\n- bug in `a.py`:3\n")
    monkeypatch.setattr(graph_module, "nebius_mini_client", fake)
    out = graph_module.quick_review_node(_state(risky=False))
    assert "a.py" in out["files_to_correct"]  # light path can still self-correct


# --- Compiler ---------------------------------------------------------------


def test_compiler_designates_files_when_critical(monkeypatch):
    fake = _RecordingClient("## 🔴 Critical\n- bug in `a.py`:1\n")
    monkeypatch.setattr(graph_module, "compiler_client", fake)
    out = graph_module.compiler_node(
        _state(debated_bug_findings="D", security_findings="S", test_coverage_findings="T")
    )
    assert out["final_report"].startswith("## 🔴")
    assert "a.py" in out["files_to_correct"]


def test_compiler_no_critical_no_files(monkeypatch):
    fake = _RecordingClient("## 🟢 Optimization\n- minor\n")
    monkeypatch.setattr(graph_module, "compiler_client", fake)
    out = graph_module.compiler_node(_state())
    assert out["files_to_correct"] == {}


def test_route_to_patch():
    assert graph_module.route_to_patch({"files_to_correct": {"a": "b"}}) == "patch"
    assert graph_module.route_to_patch({"files_to_correct": {}}) == "skip"


# --- Self-correction loop ---------------------------------------------------


def test_auto_patch_strips_fences(monkeypatch):
    fake = _RecordingClient("```python\ndef f():\n    return 1\n```")
    monkeypatch.setattr(graph_module, "compiler_client", fake)
    out = graph_module.auto_patch_node(_state(files_to_correct={"a.py": "old"}, final_report="R"))
    assert out["files_to_correct"]["a.py"] == "def f():\n    return 1\n"


def test_test_runner_all_ok_is_noop():
    # Valid patch -> no counter bump, no report mutation (report is assembled
    # later in db_logger_node).
    out = graph_module.test_runner_node(
        _state(files_to_correct={"a.py": "y = 42\n"}, correction_attempts=1)
    )
    assert out == {}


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


def test_extract_findings_parses_severity_sections():
    report = (
        "## Summary\nx\n\n"
        "## 🔴 Critical\n- **SQLi** in `app.py:42` — concatenated query. Fix: parameterize.\n"
        "## 🟢 Optimization\n- **Slow loop** `b.py:9`\n"
        "## Recommended Next Steps\n1. do x\n"
    )
    fs = graph_module._extract_findings(report)
    assert len(fs) == 2
    crit = fs[0]
    assert crit["severity"] == "🔴 Critical"
    assert crit["title"] == "SQLi"
    assert crit["file_path"] == "app.py:42"
    assert crit["remediation"] == "parameterize."
    assert crit["approved"] is True and crit["approver_note"] == ""
    assert fs[1]["severity"] == "🟢 Optimization"


def test_extract_findings_ignores_non_severity_sections():
    report = "## Summary\n- not a finding\n## Recommended Next Steps\n- also not\n"
    assert graph_module._extract_findings(report) == []


def test_finalize_filters_rejected_and_appends_note():
    findings = [
        new_finding(
            id="a", severity="🔴 Critical", title="Keep me", file_path="x.py:1",
            description="the desc", remediation="fix it", approver_note="looks right",
        ),
        new_finding(id="b", severity="🟡 Warning", title="Drop me", approved=False),
    ]
    out = graph_module.finalize_node({"structured_findings": findings, "final_report": "draft"})
    rep = out["final_report"]
    assert rep.startswith("> ✅ Approved by user.")
    assert "Keep me" in rep
    assert "Drop me" not in rep                               # rejected finding removed
    assert "💬 **Approver Note:** *looks right*" in rep       # note appended
    assert "**Remediation:** fix it" in rep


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


def test_default_checkpointer_is_in_memory(monkeypatch):
    from langgraph.checkpoint.memory import MemorySaver

    monkeypatch.setattr(graph_module.cfg, "CHECKPOINTER_BACKEND", "memory")
    assert isinstance(graph_module._make_checkpointer(), MemorySaver)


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
        if "consolidat" in sys or "compiling" in sys:
            return _FakeMessage("## 🔴 Critical\n- Bug in `a.py`:1\n")
        return _FakeMessage("DEBATED")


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
    assert values["final_report"].startswith("LIGHT")             # mini report
    assert "## 🔧 Self-Correction" in values["final_report"]      # block always present
    assert "No files required auto-patching" in values["final_report"]
    assert sub.calls == []   # heavy reviewers never ran
    assert comp.calls == []  # compiler / defender / patch never ran
