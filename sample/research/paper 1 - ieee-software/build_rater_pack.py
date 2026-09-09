#!/usr/bin/env python3
"""Generate the independent-rater pack from the frozen evaluation cases.

Stimuli are derived from evaluation/C{2,3,4}-*.md rather than copied, so they
cannot drift from the frozen cases. Three things are stripped, each for a
reason recorded in the protocol:

  * the file preamble, which names the study and the viewpoint;
  * construction notes, which say which route produced Representation A and in
    what order the artifacts were built;
  * the section 3.8 conformance statement, which states outright how the
    reasoning view satisfies R1-R5 and would hand raters the answer.

Presentation order is randomised per rater from a fixed seed so the pack is
reproducible.

Usage:  python3 build_rater_pack.py
"""
import random
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent
CASES = ROOT / "evaluation"
OUT = CASES / "rater-pack"
SEED = 20260812

SOURCES = [
    ("C2", "C2-insurance-claims.md"),
    ("C3", "C3-clinical-decision-support.md"),
    ("C4", "C4-network-incident-remediation.md"),
]

CASE_TITLE = {"C2": "Case A", "C3": "Case B", "C4": "Case C"}


def split_case(text):
    """Return (spec, representation_A, representation_B) as markdown bodies."""
    def section(n, title_re):
        m = re.search(r"^## %d\. %s\s*$" % (n, title_re), text, re.M)
        if not m:
            raise SystemExit("section %d not found" % n)
        start = m.end()
        nxt = re.search(r"^## \d+\.", text[start:], re.M)
        return text[start:start + nxt.start()] if nxt else text[start:]

    spec = section(1, r"Neutral case specification")
    rep_a = section(2, r"Representation A .*")
    rep_b = section(3, r"Representation B .*")
    return spec, rep_a, rep_b


def scrub(body, drop_conformance=False):
    # construction notes are single italic paragraphs at the top of a section
    body = re.sub(r"^\*(Constructed|Written under)[^\n]*(\n[^\n*][^\n]*)*\*\s*$",
                  "", body, flags=re.M)
    # pointers into the findings files
    body = re.sub(r"^†[^\n]*$", "", body, flags=re.M)
    body = re.sub(r"\s*†", "", body)
    body = re.sub(r"^[^\n]*`C\d-findings\.md`[^\n]*$", "", body, flags=re.M)
    if drop_conformance:
        body = re.sub(r"^### 3\.8 Conformance statement\s*$.*", "", body,
                      flags=re.M | re.S)
    # renumber subsections so nothing leaks the original section index
    body = re.sub(r"^### \d+\.(\d+) ", lambda m: "### %s. " % m.group(1), body,
                  flags=re.M)
    return re.sub(r"\n{3,}", "\n\n", body).strip()


def main():
    OUT.mkdir(exist_ok=True)
    (OUT / "stimuli").mkdir(exist_ok=True)

    items = []  # (label, case, kind, markdown)
    for case, fname in SOURCES:
        text = (CASES / fname).read_text(encoding="utf-8")
        spec, rep_a, rep_b = split_case(text)
        spec = scrub(spec)
        for kind, body in (("A", rep_a), ("B", rep_b)):
            items.append((case, kind, spec, scrub(body, drop_conformance=True)))

    rng = random.Random(SEED)
    order = list(range(len(items)))
    rng.shuffle(order)
    labels = {idx: "S-%02d" % (pos + 1) for pos, idx in enumerate(order)}

    for idx, (case, kind, spec, body) in enumerate(items):
        label = labels[idx]
        (OUT / "stimuli" / ("%s.md" % label)).write_text(
            "# %s\n\n"
            "You are scoring **this architecture description** against the five "
            "criteria in the rubric.\n\n"
            "Section 1 describes what the system does. It is background so that "
            "you know what the architecture is meant to cover. **Do not award "
            "credit for anything that appears only in section 1** — score only "
            "what section 2 represents.\n\n"
            "---\n\n## 1. What the system does — %s\n\n%s\n\n---\n\n"
            "## 2. The architecture description to be scored\n\n%s\n"
            % (label, CASE_TITLE[case], spec, body),
            encoding="utf-8")

    rng_a = random.Random(SEED + 1)
    rng_b = random.Random(SEED + 2)
    seq = sorted(labels.values())
    o1, o2 = list(seq), list(seq)
    rng_a.shuffle(o1)
    rng_b.shuffle(o2)

    (OUT / "03-presentation-order.md").write_text(
        "# Presentation order\n\n"
        "Score the items in the order given for your rater number. The orders "
        "differ between raters by design; do not compare.\n\n"
        "**Rater 1:** " + " -> ".join(o1) + "\n\n"
        "**Rater 2:** " + " -> ".join(o2) + "\n",
        encoding="utf-8")

    key = ["# COORDINATOR ONLY — stimulus key",
           "",
           "**Not for raters.** Reveals which representation each label is.",
           "",
           "Generated from seed %d; rerunning `build_rater_pack.py` reproduces "
           "it exactly." % SEED,
           "",
           "| Label | Case | Representation |",
           "|---|---|---|"]
    kind_name = {"A": "Conventional architecture", "B": "Reasoning view"}
    for idx, (case, kind, _, _) in enumerate(items):
        key.append("| %s | %s (%s) | %s |"
                   % (labels[idx], CASE_TITLE[case], case, kind_name[kind]))
    key += ["",
            "## What to send each rater",
            "",
            "- `00-instructions.md`",
            "- `01-rubric.md`",
            "- `02-score-sheet.md`",
            "- `03-presentation-order.md`",
            "- the six files in `stimuli/`",
            "",
            "## What must never be sent",
            "",
            "- this key",
            "- the manuscript, or any description of the Reasoning Viewpoint",
            "- `evaluation-protocol-v1.md`, which states the expected direction",
            "- any `C*-findings.md`, which contain provisional author scores",
            "- the other rater's scores, until both are returned",
            ""]
    (OUT / "COORDINATOR-ONLY-key.md").write_text("\n".join(key), encoding="utf-8")

    print("wrote %d stimuli to %s" % (len(items), OUT / "stimuli"))
    print("rater 1:", " ".join(o1))
    print("rater 2:", " ".join(o2))


if __name__ == "__main__":
    main()
