"""Unit tests for schema.state structured findings."""

from schema.state import new_finding


def test_new_finding_applies_defaults():
    f = new_finding(id="x", severity="🔴 Critical", title="T")
    assert f["approved"] is True
    assert f["approver_note"] == ""
    assert f["file_path"] == ""
    assert f["description"] == ""
    assert f["remediation"] == ""


def test_new_finding_overrides():
    f = new_finding(
        id="x", severity="🟡 Warning", title="T",
        file_path="a.py:3", description="d", remediation="r",
        approved=False, approver_note="note",
    )
    assert f["approved"] is False
    assert f["approver_note"] == "note"
    assert f["file_path"] == "a.py:3"


def test_new_finding_has_all_keys():
    f = new_finding(id="x", severity="🟢 Optimization", title="T")
    assert set(f) == {
        "id", "severity", "title", "file_path",
        "description", "remediation", "approved", "approver_note",
    }
