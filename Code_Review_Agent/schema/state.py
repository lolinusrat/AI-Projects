"""Shared graph state for the code review system."""

from __future__ import annotations

from typing import Any, Dict, List, Optional, TypedDict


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
    source_files: Dict[str, str]      # filename -> text
    target_language: str              # e.g., 'Python', 'TypeScript'
    repo_url: Optional[str]           # for analytics logging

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

    # --- Structured findings (per-finding partial approval + notes) ---
    structured_findings: List[StructuredFinding]

    # --- Output + HITL ---
    final_report: Optional[str]
    approved_by_user: bool
