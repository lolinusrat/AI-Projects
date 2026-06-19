"""Shared graph state for the code review system."""

from __future__ import annotations

from typing import Any, Dict, List, Optional, TypedDict

from pydantic import BaseModel, Field


class FindingSchema(BaseModel):
    """One finding the compiler model returns via native JSON structured output.

    This is the *model-facing* contract bound with `.with_structured_output()`,
    so the LLM emits findings as JSON — no markdown regex parsing. The UI-curation
    fields on `StructuredFinding` (`approved`, `approver_note`) are intentionally
    absent here: the model reports the finding; the human curates it afterwards.
    """

    id: str = Field(description="Unique incremental string ID, e.g. FINDING_01")
    severity: str = Field(description='Exactly one of "Critical", "Warning", or "Optimization"')
    title: str = Field(description="Short title of the issue")
    file_path: str = Field(description="Relative path to the file (include :line when known)")
    description: str = Field(description="Detailed explanation of the flaw")
    remediation: str = Field(description="How to patch the code")


class FinalReportSchema(BaseModel):
    """The compiler's full structured review: the findings list plus a summary."""

    findings: List[FindingSchema] = Field(
        default_factory=list, description="All findings, highest severity first"
    )
    executive_summary: str = Field(
        default="", description="Overall health summary of the repository"
    )


class StructuredFinding(TypedDict):
    """One reviewable finding the user can individually approve / annotate.

    `approved` defaults to True and `approver_note` to "" — use `new_finding()`
    to construct one with those defaults applied.
    """
    id: str                  # stable unique id (hash of severity+title+location)
    severity: str            # "🔴 Critical" | "🟡 Warning" | "🟢 Optimization"
    title: str
    file_path: str           # path, including line number when available
    description: str
    remediation: str
    approved: bool           # default True
    approver_note: str       # default ""


def new_finding(
    *,
    id: str,
    severity: str,
    title: str,
    file_path: str = "",
    description: str = "",
    remediation: str = "",
    approved: bool = True,
    approver_note: str = "",
) -> StructuredFinding:
    """Build a StructuredFinding with the documented defaults applied."""
    return {
        "id": id,
        "severity": severity,
        "title": title,
        "file_path": file_path,
        "description": description,
        "remediation": remediation,
        "approved": approved,
        "approver_note": approver_note,
    }


class CodeReviewState(TypedDict, total=False):
    # --- Inputs ---
    target_language: str              # e.g., 'Python', 'TypeScript'
    repo_url: Optional[str]           # for analytics logging

    # --- MCP lazy-ingestion footprint ------------------------------------
    # The repo is no longer eagerly stuffed into state. Instead the Git/FS MCP
    # server clones into an isolated sandbox and nodes pull file contents on
    # demand. Only SERIALIZABLE handles live here — never an MCP session/pipe,
    # which would break SqliteSaver checkpointing.
    workspace_path: str               # isolated local sandbox directory (sandbox root)
    file_manifest: List[str]          # flat list of target code file paths (post-clone discovery)
    loaded_files_cache: Dict[str, str]  # path -> content; populated lazily as nodes read files

    # --- LEGACY (transitional) -------------------------------------------
    # Eager full-corpus map kept only until every node is migrated to the
    # manifest + lazy `loaded_files_cache` above. Do NOT add new readers.
    source_files: Dict[str, str]      # filename -> text  (deprecated)

    # --- Triage / complexity routing ---
    complexity_profile: Optional[Dict[str, Any]]
    route: Optional[str]              # "heavy" | "light"

    # --- Adversarial debate (heavy path) ---
    raw_bug_claims: Optional[str]            # accuser's initial flags
    debated_bug_findings: Optional[str]      # filtered findings post cross-examination

    # --- Other specialist reviews (heavy path) ---
    security_findings: Optional[str]
    test_coverage_findings: Optional[str]

    # --- Self-correction loop ---
    files_to_correct: Dict[str, str]  # path -> code designated for auto-patching
    correction_attempts: int          # loop counter (max 3)
    syntax_status: Dict[str, bool]    # path -> syntax-valid? (set once by test_runner_node)

    # --- Structured findings (per-finding partial approval + notes) ---
    structured_findings: List[StructuredFinding]

    # --- Output + HITL ---
    final_report: Optional[str]
    approved_by_user: bool
