#!/usr/bin/env python3
"""Consistency audit: manuscript vs research artifact.

Checks that every count and symbol the manuscript promises is actually present
in the artifact, and that the artifact carries no stale numbering, filenames or
withdrawn-evaluation language.

Usage:  python3 verify_artifact_consistency.py [--variant icsa|icsa-anon]
Exit status is non-zero if any check fails.
"""
import re
import sys
import zipfile
import shutil
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parent
ART = ROOT / "CAIN2027-Anonymous" / "artifact"
VARIANT = "cain-anon"
if "--variant" in sys.argv:
    VARIANT = sys.argv[sys.argv.index("--variant") + 1]
SRC = {
    "cain": ROOT / "Reference_Architecture.CAIN.src.md",
    "cain-anon": ROOT / "Reference_Architecture.CAIN-anon.src.md",
}[VARIANT]

SYM = "●◐○"
failures, notes = [], []


def check(ok, label, detail=""):
    (notes if ok else failures).append((label, detail))


def table_after(text, caption):
    """The pipe table that follows a caption, as a list of cell-lists."""
    i = text.index(caption)
    rows = []
    for line in text[i:].split("\n"):
        if line.startswith("|"):
            cells = [c.strip() for c in line.strip("|").split("|")]
            if not set("".join(cells)) <= set(":- "):
                rows.append(cells)
        elif rows:
            break
    return rows


paper = SRC.read_text(encoding="utf-8")

# ---------------------------------------------------------------- requirements
reqs = sorted({int(m) for m in re.findall(r"\*\*R(\d{1,2}) —", paper)})
check(reqs == list(range(1, 13)), "12 requirements defined in manuscript", f"found {reqs}")

trace = (ART / "requirements-traceability.md").read_text(encoding="utf-8")
traced = sorted({int(m) for m in re.findall(r"\*\*R(\d{1,2})\*\*", trace)})
check(set(range(1, 13)) <= set(traced), "all 12 requirements traced in artifact",
      f"missing {sorted(set(range(1,13)) - set(traced))}")

# -------------------------------------------------------------------- domains
DOMAINS = ["Developer Experience", "AI Runtime", "Model Services", "Knowledge Services",
           "Agent Services", "Governance", "Security", "Evaluation", "Operations",
           "Platform Management"]
t1 = table_after(paper, "**Table 1.**")
t1_domains = [r[0].strip("* ") for r in t1[1:]]
check(t1_domains == DOMAINS, "10 domains in manuscript Table 1", f"found {t1_domains}")

# ------------------------------------------------- Table 4: 40 vendor ratings
t3 = table_after(paper, "**Table 4.**")
t3_body = t3[1:]
t3_cells = {(r[0], i): c for r in t3_body for i, c in enumerate(r[1:])}
check(len(t3_body) == 10, "Table 4 has 10 domain rows", f"{len(t3_body)}")
check(len(t3_cells) == 40, "Table 4 carries 40 ratings", f"{len(t3_cells)}")
check(all(v in SYM for v in t3_cells.values()), "Table 4 ratings are valid symbols")

matrix = (ART / "commercial-platform-evidence-matrix.md").read_text(encoding="utf-8")
reg = re.findall(r"^\| (Amazon Bedrock|Microsoft Foundry|Google Vertex AI|IBM watsonx) \| "
                 r"([^|]+?) \| ([" + SYM + r"]) \|", matrix, re.M)
check(len(reg) == 40, "artifact register has 40 rows", f"{len(reg)}")
# each vendor section restates its Table 4 column; the Vertex AI one once lagged
# a re-rating, so every restated row is checked against the manuscript column
_col = {"A — Amazon": 0, "B — Microsoft": 1, "C — Google": 2, "D — IBM": 3}
_stale = []
for _sec, _i in _col.items():
    _m = re.search(r"^## " + _sec + r".*?^Final Table 4 row: \*\*([" + SYM + r" ]+)\*\*",
                   matrix, re.M | re.S)
    _want = " ".join(t3_cells[(r[0], _i)] for r in t3_body)
    if not _m or _m.group(1).strip() != _want:
        _stale.append(f"{_sec}: {(_m.group(1).strip() if _m else 'missing')} vs {_want}")
check(not _stale, "each vendor section's restated row equals its Table 4 column", f"{_stale}")
plat_order = ["Amazon Bedrock", "Microsoft Foundry", "Google Vertex AI", "IBM watsonx"]
reg_map = {(d.strip(), plat_order.index(p)): s for p, d, s in reg}
check(set(reg_map) == set(t3_cells), "register cells match Table 4 cells",
      f"symmetric difference {sorted(set(reg_map) ^ set(t3_cells))[:6]}")
mismatch = [k for k in set(reg_map) & set(t3_cells) if reg_map[k] != t3_cells[k]]
check(not mismatch, "every register rating equals its Table 4 rating", f"{mismatch}")

# every register row must carry a source, an access date and a provenance value
rows_full = re.findall(r"^\| (?:Amazon Bedrock|Microsoft Foundry|Google Vertex AI|IBM watsonx) \|"
                       r"[^|]+\|[^|]+\|([^|]+)\|([^|]+)\|([^|]+)\|([^|]+)\|", matrix, re.M)
rows_full = [(s, d, pr) for _, s, d, pr in rows_full]
check(len(rows_full) == 40 and all("http" in s for s, _, _ in rows_full),
      "all 40 register rows cite a source URL")
rationales = re.findall(r"^\| (?:Amazon Bedrock|Microsoft Foundry|Google Vertex AI|IBM watsonx) \|"
                        r"[^|]+\|[^|]+\|([^|]+)\|", matrix, re.M)
check(len(rationales) == 40 and all(len(r.strip()) > 20 for r in rationales),
      "all 40 register rows carry an evidence rationale")
check(all(re.match(r"\s*\d{4}-\d{2}-\d{2}(; re-rated \d{4}-\d{2}-\d{2})?\s*$", d) for _, d, _ in rows_full),
      "all 40 register rows carry an access date")
check(all(p.strip() in {"verified", "researcher-read", "author-read", "title-level"}
          for _, _, p in rows_full), "all 40 register rows carry a known provenance value")

# --------------------------------------------- Table 5: 36 documentary ratings
t4 = table_after(paper, "**Table 5.**")
t4_body = t4[1:]
t4_cells = {(r[0], i): c for r in t4_body for i, c in enumerate(r[1:])}
check(len(t4_body) == 6, "Table 5 has 6 source rows", f"{len(t4_body)}")
check(len(t4_cells) == 36, "Table 5 carries 36 ratings", f"{len(t4_cells)}")
check(all(v in SYM for v in t4_cells.values()), "Table 5 ratings are valid symbols")

doc = (ART / "documentary-triangulation.md").read_text(encoding="utf-8")
rowspec = re.findall(r"^\| (P[1-6]) \| ([" + SYM + r"]) \|", doc, re.M)
check(len(rowspec) == 36, "artifact documentary register has 36 rows", f"{len(rowspec)}")
summary = table_after(doc, "| Source | P1 capability")
sum_cells = {(r[0], i): c for r in summary[1:-1] for i, c in enumerate(r[1:])}
check(len(sum_cells) == 36, "artifact summary matrix carries 36 ratings", f"{len(sum_cells)}")
# the 36 register rows, read in order, must equal the summary matrix read in order
flat_summary = [c for r in summary[1:-1] for c in r[1:]]
check([s for _, s in rowspec] == flat_summary,
      "documentary register rows match the summary matrix")
check([s for _, s in rowspec] == [c for r in t4_body for c in r[1:]],
      "documentary register rows match manuscript Table 5")

# ------------------------------------------------------ falsification register
fals = (ART / "falsification-assessment.md").read_text(encoding="utf-8")
for cond in ("F1", "F2", "F3"):
    check(f"**{cond} —" in fals or f"**{cond}**" in fals,
          f"falsification condition {cond} recorded in artifact")
check("Falsification conditions." in paper, "manuscript states the falsification conditions")
for phrase in ("completeness failure", "boundary failure", "technology-independence failure"):
    check(phrase.lower() in paper.lower(), f"manuscript names '{phrase}'")
check("not pre-registered" in fals or "pre-registered" in fals,
      "artifact discloses the conditions were post hoc")
check("were formulated after the evaluation rather than in advance" in paper,
      "manuscript discloses the conditions were post hoc")
# The paper says "fixed in advance", never "pre-registered": the criterion was
# frozen in the artifact before execution, not registered with an external party.
check("pre-registered" not in paper,
      "manuscript avoids the word pre-registered entirely")

# ------------------------------------------------------------------ F3 semantics
# F3 was executed on 2026-09-05. These checks pin the facts the manuscript and the
# artifact must agree on, so that neither can drift back to the pre-experiment
# framing without failing here.
res = (ART / "technology-substitution-results.md").read_text(encoding="utf-8")
proto = (ART / "technology-substitution-protocol.md").read_text(encoding="utf-8")
frozen = (ART / "technology-substitution-frozen.sha256.md").read_text(encoding="utf-8")

check("Not tested" not in fals and "not tested" not in fals,
      "artifact no longer describes F3 as untested")
f3row = [r for r in fals.split("\n") if r.startswith("| **F3**")]
check(len(f3row) == 1 and "Not met" in f3row[0],
      "F3 summary row records the condition as tested and not met", f"{f3row}")

# status: executed, with the result reported as observed
check("NOT\nMET" in res.replace("  ", " ") or "was NOT" in res or "not\n> MET" in res.lower()
      or "failure condition was NOT" in res.replace("\n", " "),
      "results record the pre-registered failure condition as not met")

# the substitution is the one the manuscript names: OpenAI -> Ollama
check("provider-openai" in res and "provider-ollama" in res,
      "results name the OpenAI -> Ollama substitution")
check("ollama" in paper.lower() or "self-hosted realization" in paper,
      "manuscript describes the substituted realization")

# cross-boundary change footprint = 0, within-domain footprint = 1 file
check("**Cross-boundary change footprint** | **0 files**" in res.replace("| |", "| |"),
      "results record 0 files of cross-boundary change")
check("**Within-domain change footprint** | **1 file**" in res,
      "results record a 1-file within-domain change footprint")
check("byte-identical" in res and "111" in res,
      "results record the 111-file interface inventory as byte-identical")
check("0 cross-boundary interface changes" in fals or
      "Zero interface changes outside Model Services" in fals,
      "falsification assessment carries the 0-cross-boundary result")

# the criterion preceded the result
for stem in ("technology-substitution-protocol.md", "freeze_interface_inventory.py"):
    check(stem in frozen, f"frozen digest list covers {stem}")
import hashlib
# The protocol was amended after freezing, in its closing paragraph only. The frozen
# record documents that, carries all three digests, and publishes a methodology-only
# digest over lines 1-233 which the amendment leaves unchanged.
d = hashlib.sha256((ROOT / "technology-substitution-protocol.md").read_bytes()).hexdigest()
check(d in frozen, "the amended protocol's digest is recorded in the frozen file", d)
check("as frozen 2026-09-05" in frozen and "Amendment after freezing" in frozen,
      "the post-freeze amendment to the protocol is disclosed, not silent")
_meth = hashlib.sha256(b"".join((ART / "technology-substitution-protocol.md")
                                .read_bytes().splitlines(keepends=True)[:233])).hexdigest()
check(_meth in frozen,
      "the methodology-only digest published for the shipped protocol is correct", _meth)
check("Anonymous-review note" in frozen,
      "artifact discloses the anonymization redactions that break those digests")

# The redacted copies cannot reproduce the frozen whole-file digests, so the note
# publishes a records-only digest the reviewer CAN verify. It must be correct, and
# both inventories must still agree — that equality is the F3 result.
import hashlib as _h
_recs = {}
for _which in ("before", "after"):
    _p = ART / f"technology-substitution.{_which}.sha256"
    _body = b"".join(_p.read_bytes().splitlines(keepends=True)[2:])
    _recs[_which] = _h.sha256(_body).hexdigest()
check(_recs["before"] == _recs["after"],
      "both interface inventories carry identical records (the F3 result)",
      f"{_recs}")
check(_recs["before"] in frozen,
      "the reviewer-verifiable records digest published in the note is correct",
      f"computed {_recs['before']}")
check("tail -n +3" in frozen,
      "the note gives a command a reviewer can actually run")

# the five interface surfaces agree before and after
before = (ART / "technology-substitution.before.sha256").read_text(encoding="utf-8")
after = (ART / "technology-substitution.after.sha256").read_text(encoding="utf-8")
def surfaces(text):
    return {l.split("  ", 1)[1]: l.split("  ", 1)[0]
            for l in text.splitlines() if l.startswith("#=")} or \
           {l: l for l in text.splitlines() if l.startswith("#")}
check(before.splitlines()[1:] == after.splitlines()[1:],
      "before and after interface inventories are identical below the header")

# manuscript reports F3 as an experiment, in its own section, prediction first
check("## 10.3" in paper, "manuscript has a Section 10.3 reporting the substitution")
s103 = paper[paper.index("## 10.3"):paper.index("# 11 Discussion")]
_pred = "should require no interface change outside that domain"
check(_pred in s103 and "**Result" in s103 and s103.index(_pred) < s103.index("**Result"),
      "Section 10.3 states the prediction before the result")
check("failure condition was not met" in s103.lower(),
      "Section 10.3 reports the outcome against the criterion fixed in advance")
check("supports, but does not establish generally" in s103,
      "Section 10.3 bounds the claim to support rather than proof")
check("self-instantiation" in s103 and "not independent validation" in s103.lower()
      or "rather than independent validation" in s103,
      "Section 10.3 states that F3 is not independent validation")

# no residue of the pre-experiment framing, anywhere
STALE = ("has not been instantiated", "assessed only analytically",
         "F3 not tested", "no substitution was performed")
for phrase in STALE:
    check(phrase not in paper, f"manuscript free of stale framing: '{phrase}'")
    for f in sorted(ART.glob("*.md")):
        check(phrase not in f.read_text(encoding="utf-8"),
              f"{f.name} free of stale framing: '{phrase}'")

# ------------------------------------------------------ terminology consistency
# The abstract drifted once: it still said "documentary corroboration" after the
# method was renamed to triangulation. Every surface must agree.
for stale in ("documentary corroboration", "Documentary corroboration",
              "documentary check of six", "Independent Documentary"):
    check(stale not in paper, f"no stale documentary terminology: '{stale}'")
check(paper.count("documentary triangulation") + paper.count("Documentary Triangulation")
      + paper.count("Documentary triangulation") >= 3,
      "the triangulation naming is used consistently across abstract, method and Section 10.2")
abstract = paper[paper.index("Abstract"):paper.index("Index Terms")]
for term in ("triangulation",):
    check(term in abstract, f"abstract uses the current method name '{term}'")

# ------------------------------------- the closest comparator is treated fairly
# EAIOF is the nearest related work. The distinction the paper needs is the absence
# of a derivation and evaluation trail, not a claim that the comparator is
# unevidenced or must be taken on faith.
for unfair in ("must therefore be adopted on trust", "adopted on trust",
               "must be adopted on trust"):
    check(unfair not in paper, f"closest comparator not disparaged: '{unfair}'")
check("in the derivation, specification and evaluation surrounding the decomposition" in paper
      and "none provides the same derivation from requirements to capability boundaries" in paper,
      "the comparator distinction rests on the derivation trail, not on trust")

# ------------------------- Section 3 must name every evaluation strand Section 10 runs
# The method section once listed three strands and omitted the substitution
# experiment, so a reader met the paper's load-bearing evidence first in 10.3.
s3 = paper[paper.index("# 3 Research Method"):paper.index("# 4 Enterprise")]
for strand, label in (("capability-coverage comparison", "commercial comparison"),
                      ("documentary triangulation", "documentary triangulation"),
                      ("technology-substitution experiment", "substitution experiment"),
                      ("scenario-based analysis", "scenario-based analysis")):
    check(strand in s3, f"Section 3 names the {label}")
check("Section 10.3" in s3, "Section 3 points forward to the experiment")

# ------------------------------------ E1 must match Table 3's principal/supporting
# Platform Management is exercised only as "supporting" (in S3 alone), so E1 cannot
# claim the scenarios exercise all ten domains as principal capabilities.
check("represented as principal or supporting capabilities" in paper,
      "E1 states domain coverage in Table 3's own terms")
# and the falsification framing must surface the overlap where it is first claimed
check("with evidence overlap disclosed in Section 10.2" in paper,
      "falsification paragraph discloses the documentary overlap up front")

# --------------------------------- Table 3: a mark must be earned by the scenario
# S3 once carried Knowledge Services as principal and Agent Services as supporting
# while Section 9.3 exercised neither. A mark has to be traceable to the prose.
t2 = [l for l in paper.splitlines()
      if l.startswith("| ") and l.count("|") == 5 and any(c in l for c in "\u25cf\u25d0\u2013")]
check(len(t2) == 10, "Table 3 rates all ten capability domains", f"{len(t2)} rows")
cells = {r.split("|")[1].strip(): [c.strip() for c in r.split("|")[2:5]] for r in t2}
check(all(set(v) <= {"\u25cf", "\u25d0", "\u2013"} for v in cells.values()),
      "Table 3 uses only the three legend symbols")
check(not [d for d, v in cells.items() if all(c == "\u2013" for c in v)],
      "every domain is exercised by at least one scenario, as E1 states",
      f"unexercised: {[d for d, v in cells.items() if all(c == '\u2013' for c in v)]}")
s3 = {d: v[2] for d, v in cells.items()}
# Section 9.3 describes Model Services, Security and Evaluation; no retrieval, no agent
sec93 = paper[paper.index("## 9.3"):paper.index("**Table 3.**")]
for dom, word in (("Knowledge Services", "retrieval"), ("Agent Services", "agent")):
    if s3.get(dom) != "\u2013":
        check(word in sec93.lower(),
              f"Table 3 marks {dom} in S3, so Section 9.3 must exercise it")

# Every principal mark must be named in its own scenario's narrative. Security was
# once principal in S1 and S2 while neither section mentioned it.
ALIAS = {"AI Runtime": ("ai runtime", "the runtime")}
def _scenario(n):
    seg = paper[paper.index(f"## 9.{n}"):]
    ends = [seg.find(m, 5) for m in ("\n## ", "\n# ", "**Table 3.**")]
    seg = seg[:min(e for e in ends if e > 0)]
    return "\n".join(l for l in seg.splitlines() if not l.startswith("|")).lower()
unnamed = []
for n in (1, 2, 3):
    text = _scenario(n)
    for dom, v in cells.items():
        if v[n - 1] == "\u25cf" and not any(a in text for a in ALIAS.get(dom, (dom.lower(),))):
            unnamed.append(f"S{n}/{dom}")
check(not unnamed, "every principal mark in Table 3 is named in its scenario", f"{unnamed}")
# Platform Management was once marked supporting in every scenario while no scenario
# exercised a Platform Management responsibility; a mark now requires narration.
pm_unnamed = [f"S{n}" for n in (1, 2, 3)
              if cells.get("Platform Management", ["\u2013"] * 3)[n - 1] != "\u2013"
              and "platform management" not in _scenario(n)]
check(not pm_unnamed, "every Platform Management mark in Table 3 is narrated", f"{pm_unnamed}")

# ------------------------------- Fig. 4 arrow semantics vs the request-path prose
# Fig. 4's dashed edges are control decisions and feedback: Security and Governance
# return decisions TO the runtime. Prose describing the runtime as invoking them,
# or Governance as filtering the payload itself, contradicts both the figure and D2
# (the runtime coordinates; controls may be enforced elsewhere with the context and
# authority to do so).
check("receives identity and authorization decisions from Security" in paper,
      "request path describes assurance as returning decisions to the runtime")
for wrong in ("invokes Security", "passes through governance filtering",
              "Governance to evaluate applicable policy"):
    check(wrong not in paper,
          f"prose does not contradict Fig. 4's control-decision direction: '{wrong}'")

# ------------------------------- the commercial comparison is descriptive, not proof
# Boundary construction was partly informed by the vendor evidence (the Platform
# Management / Operations alternative), so that evidence must never be presented
# as independent validation of the boundaries it helped shape.
check("descriptive applicability rather than optimality" in paper,
      "Section 10.1 characterizes the comparison as descriptive, not optimal")
for claim in ("independently validates", "independent validation of the boundaries",
              "validates the proposed boundaries", "confirms the proposed boundaries"):
    check(claim not in paper, f"commercial evidence not overclaimed: '{claim}'")

# ------------------------------------------------- the frozen contribution claim
# Frozen 11 Sep 2026 in novelty-check-2026-09.md. The manuscript must state it, in
# the narrow form, and must not drift back to a broader one.
check("operationalizing boundary containment as a falsifiable architectural property" in paper,
      "C3 names the tested property as boundary containment, not the boundary itself")
check("operationalization of boundary containment as a falsifiable architectural property" in paper,
      "manuscript states the frozen contribution claim")
check("operationalization of a capability boundary" not in paper,
      "no section still names the boundary itself as the falsified property")
check("cross-boundary interface change is measured as the outcome" in paper,
      "the claim names the measured construct, not the act of instantiating")

# ------------------------------- artifact reference numbers track the bibliography
# The artifact writes citations as "[29] Lu et al.". Bibliography numbering is
# positional, so adding a reference silently invalidates every later number. This
# once left 19 of 20 artifact citations pointing at the wrong work.
_disp = {"EU AI Act": "eu-ai-act", "CNCF": "cncf-platforms", "NIST AI RMF": "nist-airmf", "Amershi et al.": "amershi-se4ml", "Dekoninck et al.": "dekoninck-routing",
         "Edge et al.": "edge-graphrag", "Evans": "evans-ddd", "Forsgren et al.": "forsgren",
         "Hogan et al.": "hogan", "Lewis et al.": "lewis-rag", "Liu et al.": "liu-agent-patterns",
         "Lu et al.": "lu-taxonomy", "NIST AI RMF": "nist-airmf",
         "NIST GenAI Profile": "nist-genai-profile", "NIST SP": "nist-800-207",
         "OpenTelemetry GenAI": "otel-genai", "Sculley et al.": "sculley",
         "Skelton & Pais": "skelton-pais", "Vassilev et al.": "nist-adversarial-ml",
         "Wooldridge": "wooldridge", "Yao et al.": "yao-react"}
_bsrc = (ROOT / "build_reference_architecture.py").read_text(encoding="utf-8")
_bibnum = {k: i for i, k in enumerate(re.findall(r'^    \("([a-z0-9\-.]+)",', _bsrc, re.M), 1)}
_trace = (ART / "requirements-traceability.md").read_text(encoding="utf-8")
_wrong = []
for _name, _key in _disp.items():
    for _m in re.finditer(r"\[(\d{1,2})\]\s+" + re.escape(_name), _trace):
        if int(_m.group(1)) != _bibnum.get(_key):
            _wrong.append(f"[{_m.group(1)}] {_name} should be [{_bibnum.get(_key)}]")
check(not _wrong, "artifact reference numbers match the current bibliography", f"{_wrong[:4]}")

# ------------------------------------------------------- bibliography hygiene
build_src = (ROOT / "build_reference_architecture.py").read_text(encoding="utf-8")
bib_keys = set(re.findall(r'^    \("([a-z0-9\-.]+)",', build_src, re.M))
cited_keys = set()
for grp in re.findall(r"\[@([^\]]+)\]", paper):
    cited_keys.update(k.strip().lstrip("@") for k in grp.split(";"))
check(not (bib_keys - cited_keys), "every reference is cited in the text",
      f"uncited {sorted(bib_keys - cited_keys)}")
check(not (cited_keys - bib_keys), "every citation resolves to a reference",
      f"unknown {sorted(cited_keys - bib_keys)}")
# the concession the 2026 mapping study forces, and the two distinctions it makes necessary
check("moreira-ra-eval" in cited_keys,
      "manuscript cites the 2026 mapping study on reference-architecture evaluation")
check("experimental methods the most common evaluation approach" in paper,
      "manuscript concedes that experimental RA evaluation is established practice")
check("maccormack" in cited_keys and ("propagation-cost metrics" in paper or "propagation-cost and decoupling-level metrics" in paper),
      "manuscript distinguishes the substitution test from propagation-cost metrics")
check("gopinath-substrate" in cited_keys,
      "manuscript cites the nearest contemporary substrate-portability work")
for phrase in ("first experimental", "first implementation-based",
               "evaluation practice is otherwise analytical", "otherwise analytical"):
    check(phrase not in paper, f"manuscript claims no primacy: '{phrase}'")

# ------------------------------------------- documentary evidence: not independent
# Three of the six documentary sources (NIST AI RMF, its GenAI Profile, the EU AI
# Act) are cited by R4-R8 and R12, so the check is triangulation, not independent
# corroboration. These guard the claim from drifting back.
doc_art = (ART / "documentary-triangulation.md").read_text(encoding="utf-8")
for phrase in ("sources independent of the requirement derivation",
               "Independent Documentary Corroboration",
               "six independent governance frameworks",
               "six independent sources",
               "independent sources corroborate"):
    check(phrase not in paper, f"manuscript makes no independence claim: '{phrase}'")
check("## 10.2 Documentary Triangulation" in paper,
      "Section 10.2 is named as triangulation, not independent corroboration")
check("triangulation rather than independent validation" in paper,
      "manuscript discloses that the governance sources also informed the requirements")
check("not equally external to the derivation" in doc_art,
      "artifact register discloses the same overlap")
gov_cited = [r for r in ("R4", "R5", "R6", "R7", "R8", "R12")
             if f"**{r} —" in paper]
check(len(gov_cited) == 6, "the six requirements named in the disclosure exist", f"{gov_cited}")

# ------------------------------------------------ F3 domain and surface arithmetic
# Governance and Security are separate capability domains realized by one guardrail
# component, so six instantiated domains present five interface surfaces.
DOMAINS_10_3 = ("Developer Experience", "AI Runtime", "Model Services",
                "Governance", "Security", "Evaluation")
check("six of the ten capability domains" in s103,
      "Section 10.3 counts six instantiated capability domains")
listed = [d for d in DOMAINS_10_3 if d in s103]
check(len(listed) == 6, "Section 10.3 names all six", f"named {listed}")
check("five distinct interface surfaces" in s103,
      "Section 10.3 reconciles six domains to five interface surfaces")
check("All five interface surfaces" in s103 and "four neighboring surfaces" in s103,
      "Section 10.3 counts surfaces consistently in the result")
# Section V states the domains either as bolded per-domain paragraphs (arXiv) or as
# one distinctions paragraph (CAIN, under the page limit). Test the invariant where
# it actually lives — Table 1 — rather than the bold marker of one of the two forms.
_t1_domains = {r[0] for r in table_after(paper, "**Table 1.**")[1:]}
check({"Governance", "Security"} <= _t1_domains,
      "Governance and Security are distinct domains in the capability model",
      f"{sorted(_t1_domains)}")

# ------------------------------------------------------- claims kept within evidence
for phrase in ("with any orchestration framework",
               "change in consuming applications",
               "no duplication of capability implementation",
               "path of least resistance",
               "pre-registered failure criterion",
               "allows technologies to be substituted without redrawing",
               "any enterprise platform is likely to be built",
               "policy enforcement on every inference request",
               "permit substitution without changes to consuming applications",
               "cannot require coordinated change",
               "architecturally enforced by D1",
               "The three scenarios exercise all ten domains",
               "ownership are durable commitments"):
    check(phrase not in paper, f"manuscript avoids the overclaim '{phrase}'")
check("digests establish that the criterion preceded" not in paper,
      "manuscript does not claim SHA-256 digests establish chronology")
check("fixed before the substitution was executed" in paper,
      "manuscript states the criterion was fixed before execution")

# ---------------------------------------------------- tables and figures cited
for n in (1, 2, 3, 4):
    check(f"**Table {n}.**" in paper, f"Table {n} defined")
    check(re.search(rf"Table {n}\b(?!\.\*\*)", paper) is not None, f"Table {n} cited in text")
check("**Table 6.**" not in paper, "no Table 6 in the two-column variant")
figs = sorted({int(m) for m in re.findall(r"\*\*Fig\. (\d)\.\*\*", paper)})
check(figs == [1, 2, 3, 4, 5], "five figures captioned", f"{figs}")
for n in figs:
    check(re.search(rf"Fig\. {n}\b(?!\.\*\*)", paper) is not None, f"Fig. {n} cited in text")

# ------------------------------------- the arXiv form abstract fits and agrees
# SUBMISSION-NOTES carries a condensed plain-text abstract for the arXiv form,
# whose field is capped at 1,920 characters (the PDF abstract is longer). It must
# fit the cap and keep the paper's headline facts, so it cannot drift silently.
_notes_p = ROOT / "arXiv" / "SUBMISSION-NOTES.md"
if _notes_p.exists():
    _notes = _notes_p.read_text(encoding="utf-8")
    _sec = _notes.split("## Abstract (plain text for the form)", 1)[1].split("\n## ", 1)[0]
    _na = [b.strip() for b in _sec.split("\n\n") if b.strip()][-1]
    check(len(_na) <= 1920, "arXiv form abstract fits the 1,920-character field",
          f"{len(_na)} characters")
    for _fact in ("twelve requirements", "ten domains", "four commercial",
                  "six external sources", "three enterprise scenarios", "eight criteria",
                  "changed no interface outside its own capability domain",
                  "not capability-based organization itself"):
        check(_fact in _na, f"arXiv form abstract states '{_fact}'")

# ------------------------------------------------------------- artifact hygiene
readme = (ART / "README.md").read_text(encoding="utf-8")
named = set(re.findall(r"`([a-z0-9.\-]+\.md)`", readme))
present = {p.name for p in ART.glob("*.md")}
check(named <= present, "every file named in the README exists",
      f"missing {sorted(named - present)}")
check(present - {"README.md"} <= named | {"README.md"},
      "every artifact file is named in the README",
      f"unlisted {sorted(present - named - {'README.md'})}")

EXPECTED = {"README.md", "requirements-traceability.md",
            "commercial-platform-evidence-matrix.md",
            "documentary-triangulation.md", "falsification-assessment.md",
            "alternative-decompositions.md",
            "technology-substitution-protocol.md",
            "technology-substitution-results.md",
            "technology-substitution-frozen.sha256.md",
            "boundary-containment-negative-control-protocol.md",
            "boundary-containment-negative-control-results.md"}
check(present == EXPECTED, "artifact is exactly the eleven expected markdown files",
      f"unexpected {sorted(present - EXPECTED)}; missing {sorted(EXPECTED - present)}")
INVENTORIES = {"technology-substitution.before.sha256",
               "technology-substitution.after.sha256",
               "negative-control.before.sha256",
               "negative-control.after.sha256",
               "boundary-containment-negative-control.frozen.sha256",
               "freeze_interface_inventory.py"}
check(INVENTORIES <= {p.name for p in ART.iterdir()},
      "both inventories and the script that produced them ship with the artifact")
# the script is shipped unmodified, so its frozen digest must still verify — it is
# the one digest in the frozen record a reviewer can check from this copy
import hashlib as _hh
_sd = _hh.sha256((ART / "freeze_interface_inventory.py").read_bytes()).hexdigest()
check(f"{_sd}  freeze_interface_inventory.py" in frozen,
      "the shipped inventory script reproduces its frozen digest", _sd)
check("integrity" in frozen and "chronology" in frozen,
      "the frozen record distinguishes integrity from chronology")

PKG = ART.parent
stray = [f.relative_to(PKG).as_posix() for f in PKG.rglob("*")
         if f.is_file() and (f.name.startswith(".") or "__pycache__" in f.parts)]
check(not stray, "no hidden or stray files in the submission package", f"{stray}")

withdrawn = [f.relative_to(PKG).as_posix() for f in PKG.rglob("*")
             if f.is_file() and re.search(r"expert|second-rater|ethics", f.name, re.I)]
check(not withdrawn, "no expert-evaluation or second-rater material in the package",
      f"{withdrawn}")

for f in sorted(PKG.rglob("*.md")):
    body = f.read_text(encoding="utf-8")
    check("second-rater" not in body.lower() and "second rater" not in body.lower(),
          f"{f.name}: no reference to the unconducted second-rater exercise")

for f in sorted(ART.glob("*.md")):
    body = f.read_text(encoding="utf-8")
    check(not re.search(r"\bis planned\b|DO NOT SEND|ethics pathway is resolved|"
                        r"must be resolved in the cross-check", body),
          f"{f.name}: no pending-evaluation or open-TODO language")
    check(not re.search(r"Stock_Market|Cohort Brain|/Users/|github\.com|"
                        r"sample/|image/", body),
          f"{f.name}: no repository paths or private project names")
    check("Table 4" not in body or "40" in body or f.name == "README.md",
          f"{f.name}: table references look current")

# ------------------------------------------------------- submission deliverables
PDF_NAME = "CAIN2027-Anonymous-Manuscript.pdf"
ZIP_NAME = "CAIN2027-Artifact.zip"
pdf = PKG / "manuscript" / PDF_NAME
zp = PKG / ZIP_NAME
check(pdf.exists(), "anonymous manuscript PDF present under its submission name",
      f"expected {pdf.name}")
check(zp.exists(), "artifact zip present under its submission name", f"expected {zp.name}")

# ----------------------------------------------- docx style table has no duplicates
import zipfile as _zf
_docx = PKG / "manuscript" / PDF_NAME.replace(".pdf", ".docx")
if _docx.exists():
    with _zf.ZipFile(_docx) as z:
        _st = z.read("word/styles.xml").decode("utf-8", "replace")
    _ids = re.findall(r'w:styleId="([^"]+)"', _st)
    _dupes = sorted({i for i in _ids if _ids.count(i) > 1})
    check(not _dupes, "no duplicate style definitions in the docx", f"{_dupes}")


if zp.exists():
    with zipfile.ZipFile(zp) as z:
        names = [n for n in z.namelist() if not n.endswith("/")]
    inzip = {n.split("/")[-1] for n in names}
    SHIPPED = EXPECTED | INVENTORIES
    check(inzip == SHIPPED, "zip contains exactly the expected artifact files",
          f"unexpected {sorted(inzip - SHIPPED)}; missing {sorted(SHIPPED - inzip)}")
    check(all(n.startswith(ZIP_NAME[:-4] + "/") for n in names),
          "zip entries sit under one named top-level folder")
    check(not any(re.search(r"__MACOSX|\.DS_Store|/\.", n) for n in names),
          "zip carries no macOS metadata", f"{[n for n in names if '.' == n.split('/')[-1][:1]]}")
    # a directory entry without an execute bit unzips to a folder nobody can open
    with zipfile.ZipFile(zp) as z:
        bad_perm = [i.filename for i in z.infolist()
                    if (i.external_attr >> 16) and (
                        (i.filename.endswith("/") and (i.external_attr >> 16) & 0o555 != 0o555)
                        or (not i.filename.endswith("/") and (i.external_attr >> 16) & 0o444 != 0o444))]
    check(not bad_perm, "zip entries unpack readable (dirs 755-style, files 644-style)",
          f"{bad_perm}")
    newest = max(f.stat().st_mtime for f in ART.glob("*.md"))
    check(zp.stat().st_mtime >= newest,
          "zip is not stale relative to the artifact files",
          "rebuild the zip: an artifact file is newer than it")

if pdf.exists():
    docx = PKG / "manuscript" / PDF_NAME.replace(".pdf", ".docx")
    check(not docx.exists() or pdf.stat().st_mtime >= docx.stat().st_mtime,
          "submission PDF is not stale relative to its docx",
          "re-export the PDF: the docx is newer")

# ------------------------------------------- alternative-decomposition analysis
alt = (ART / "alternative-decompositions.md").read_text(encoding="utf-8")
for label in ("Alternative A", "Alternative B", "Alternative C", "Alternative D"):
    check(label in alt, f"{label} constructed in the artifact")
check(all(alt.count(f"| **{k}**") == 1 for k in "ABCD"),
      "result table records all four alternatives")
check("| **Proposed model**" in alt, "result table includes the adopted model as a baseline row")
check("Four alternatives were constructed" in paper,
      "manuscript reports four alternatives")
check("preferred on the criteria" in alt and "not adopted" in alt,
      "artifact records the alternative the criteria prefer over the adopted model")
check("Does not discriminate" in alt,
      "artifact records where a criterion fails to discriminate")
check("tested against the criteria" in paper,
      "manuscript reports the alternative-decomposition analysis")
check("product-management domain would not be a technical capability" in paper,
      "manuscript states why the preferred alternative was not adopted")

# --------------------- Table 2 must restate the artifact's per-criterion verdicts
t2alt = table_after(paper, "**Table 2.**")
ALT_ROWS = {"Merge Governance, Security and Evaluation": "A",
            "Merge AI Runtime with Agent Services": "B",
            "Split Platform Management": "C",
            "Absorb Platform Management into Operations": "D"}
check(len(t2alt) == 5, "Table 2 lists the four alternatives", f"{len(t2alt)} rows")
check({r[0] for r in t2alt[1:]} == set(ALT_ROWS),
      "Table 2 names the same four alternatives as the artifact",
      f"{sorted(r[0] for r in t2alt[1:])}")
check({r[4] for r in t2alt[1:]} == {"Rejected", "Not adopted"},
      "Table 2 outcomes use both recorded dispositions",
      f"{sorted({r[4] for r in t2alt[1:]})}")
alt_mismatch = []
for row in t2alt[1:]:
    head = re.search(r"^## \d+ Alternative %s\b" % ALT_ROWS[row[0]], alt, re.M)
    seg = alt[head.end():] if head else ""
    nxt = re.search(r"^## ", seg, re.M)
    seg = seg[:nxt.start()] if nxt else seg
    for crit, cell in zip(("Substitutability", "Ownership", "Assessment"), row[1:4]):
        m = re.search(r"\| %s \| \*\*([^*]+)\*\*" % crit, seg)
        if not m or not m.group(1).startswith(cell):
            found = repr(m.group(1)) if m else "absent"
            alt_mismatch.append(f"{row[0]}/{crit}: table {cell!r} vs artifact {found}")
check(not alt_mismatch, "every Table 2 verdict restates the artifact's verdict",
      f"{alt_mismatch}")

# ------------------------------------ requirement derivation decisions (C1 depth)
for heading in ("### 1 Normalization", "### 2 Consolidation", "### 3 Separation", "### 4 Why twelve"):
    check(heading in trace, f"artifact records derivation step: {heading[6:]}")
check("Status: reconstructed rationale" in trace,
      "derivation record discloses that it is a reconstruction, not a contemporaneous log")
check("contemporaneous log" in trace and "no claim is made" in trace,
      "derivation record refuses a chronology claim")

# ---------------- industrial provenance is design provenance, never validation
check("industrial setting" in paper,
      "Section III names the industrial setting of the practice grounding")
check("principal enterprise AI workload types" not in paper,
      "scenarios are named rather than claimed representative of the workload space")

# R7's measures must not claim cost: Table 1 gives cost to Model Services and
# Operations (R10) and omits it from Evaluation's responsibilities.
_r7 = paper[paper.index("**R7 —"):]
_r7 = _r7[:_r7.index("**R8 —")]
check("cost" not in _r7.lower(),
      "R7 does not list cost among evaluation measures; R10 owns cost")

# Section V must not promise more than Table 1's dependencies or R2 support
check("every other domain consumable" not in paper,
      "Developer Experience claims no reach beyond its declared dependencies")
check("Every step emits telemetry" not in paper,
      "telemetry claim matches the edges Fig. 4 actually draws")
check("platform team owns the capability domains" not in paper
      and "platform team owns capabilities" not in paper,
      "the operating model stewards domains rather than owning them organizationally")
check("Governance records the sources consulted" not in paper,
      "provenance capture is attributed to Operations, not Governance")
check("rather than as separate capability domains" in paper,
      "quality attributes are framed as realization properties, not further capabilities")
for _oc in ("architecture is scalable", "ensure scalability", "ensures scalability",
            "demonstrates scalability", "scalability is established"):
    check(_oc not in paper, f"scalability not overclaimed: '{_oc}'")
check("audit record is assembled from Operations" not in paper,
      "E5 does not make Operations the owner of the audit record")
check("assessments corroborate the capability set" not in paper,
      "Section XI-A does not claim the substitution corroborates all ten domains")
check("No boundary failure occurred" not in paper,
      "the boundary finding is bounded by what the published evidence supports")
check("by declaration rather than by omission" in paper,
      "the zero-cost entry is described as recorded absence of vendor charge")
_r2 = paper[paper.index("**R2 —"):]; _r2 = _r2[:_r2.index("**R3 —")]
# One anchor serves both Section V forms: the per-domain paragraphs (arXiv) and the
# single distinctions paragraph (CAIN) both follow this lead-in sentence.
check("where applicable" in _r2 and "where applicable" in
      paper[paper.index("The architectural distinctions that shape the decomposition"):][:1300],
      "Section V qualifies attribution the way R2 does")
check("omitted for confidentiality" in paper,
      "Section III discloses that organization-specific detail is withheld")
check("design provenance rather than independent empirical validation" in paper,
      "Section XI-B bounds the industrial work as provenance, not validation")
for overclaim in ("validated in industry", "deployed in production at",
                  "industrial validation of the architecture"):
    check(overclaim not in paper, f"industrial provenance not overclaimed: '{overclaim}'")
derived = sorted({int(m) for m in re.findall(r"R(\d{1,2})",
                 trace[trace.index("### 1 Normalization"):trace.index("## Capability-boundary")])})
check(set(range(1, 13)) <= set(derived), "all twelve requirements appear in the derivation decisions",
      f"missing {sorted(set(range(1,13)) - set(derived))}")
TEST_PHRASE = "impose the same architectural responsibility on the same boundary"
# the artifact is hard-wrapped, so compare on whitespace-normalized text
check(TEST_PHRASE in " ".join(trace.split()) and TEST_PHRASE in " ".join(paper.split()),
      "manuscript and artifact state the same consolidation test")
check("reconstruction" in paper and "rather than establishing its chronology" in paper,
      "manuscript calibrates the derivation record as a reconstruction")

# the abstract disclaims capability-based organization as the novelty, so the
# capability model must not be claimed elsewhere as the central *contribution*
check("not capability-based organization itself" in " ".join(paper.split()),
      "abstract disclaims capability-based organization as the contribution")
check("central contribution" not in paper,
      "capability model is named an architectural artifact, not the central contribution")

# ------------------------- second-substitution screening: recorded, not claimed
res = (ART / "technology-substitution-results.md").read_text(encoding="utf-8")
check("## 11 Screening for a second substitution" in res,
      "artifact records the screening for a second substitution")
check("performed after this experiment" in res and "outside the frozen protocol" in res,
      "screening discloses that it is post-experiment and outside the frozen protocol")
for cand in ("`Retriever` SPI", "`GuardrailExecutor` SPI"):
    check(cand in res, f"screening records the {cand} candidate")
check("development fixture, not a security control" in res,
      "screening records why the guardrail realization is not a comparable realization")
check("Three further candidates were screened" in " ".join(paper.split()),
      "manuscript reports the screening")
check("limit of effort" in paper,
      "manuscript attributes the single substitution to the instantiation, not to effort")

# --------------- Fig. 4: legend, caption, prose and Table 1 must tell one story
FEEDBACK = ("**Governance to runtime.**", "**Evaluation to Developer Experience.**",
            "**Operations to Model Services.**")
for h in FEEDBACK:
    check(h in paper, f"Section VII names the feedback relationship {h.strip('*.')}")
check("Three feedback paths complete the model" in paper,
      "Section VII states the number of feedback relationships")
cap4 = paper[paper.index("**Fig. 4.**"):]
cap4 = cap4[:cap4.index("\n")]
check("Three of these relationships" in cap4,
      "Fig. 4 caption separates the three feedback relationships from the other dashed edges")
check("Operations supplies telemetry to" in cap4,
      "Fig. 4 caption accounts for the Operations-to-Evaluation edge the prose does not enumerate")
check("control decisions, telemetry and feedback" in
      (ROOT / "figures" / "build_figures.py").read_text(encoding="utf-8"),
      "the in-figure legend matches the caption's three classes of dashed edge")
# Evaluation assesses Knowledge and Agent Services; it is not consumed by them
t1 = table_after(paper, "**Table 1.**")
deps = {r[0]: r[3] for r in t1[1:]}
deps_req = {r[0]: r[4] for r in t1[1:]}
for dom in ("Knowledge Services", "Agent Services"):
    check("Eval" not in deps[dom],
          f"{dom} does not declare a dependency on Evaluation", f"{deps[dom]!r}")
check("Ops" in deps["Evaluation"] and "Knowledge" in deps["Evaluation"],
      "Evaluation declares the dependencies the prose gives it", f"{deps['Evaluation']!r}")

# Table 1's Req. column is principal-only; the prose must not blur R12 into a
# joint discharge, since the artifact marks Operations *(contributing)* on R12.
check("principally discharging R5 and R12" in paper,
      "Section V states Governance as the principal domain for R5 and R12")
check("with Operations, R12" not in paper,
      "Section V does not present R12 as jointly discharged")
check("R12" in deps_req["Governance"] and "R12" not in deps_req["Operations"],
      "Table 1 keeps R12 on Governance alone", f"{deps_req}")

# ---------------------------------------------- CAIN page limits, from the PDF
# CAIN 2027 Research Track, full paper: up to 10 pages of main text, plus at most
# 2 further pages containing only references.
if pdf.exists() and shutil.which("pdfinfo") and shutil.which("pdftotext"):
    info = subprocess.run(["pdfinfo", str(pdf)], capture_output=True, text=True).stdout
    total = int(re.search(r"Pages:\s+(\d+)", info).group(1))
    check(total <= 12, "PDF is within 12 pages", f"{total}")
    first_ref = None
    for pg in range(1, total + 1):
        page = subprocess.run(["pdftotext", "-f", str(pg), "-l", str(pg), "-layout",
                               str(pdf), "-"], capture_output=True, text=True).stdout
        if "Amazon Web Services: Amazon Bedrock documentation" in page:
            first_ref = pg
            break
    check(first_ref is not None, "reference list located in the PDF")
    # The title once rendered as "oA Capability-Based ...": pandoc's PaperTitle stub
    # (basedOn BodyText) survived alongside ours as a duplicate styleId, and Word
    # resolved the pair into a numbered paragraph whose level-2 bullet glyph is "o".
    page1 = subprocess.run(["pdftotext", "-f", "1", "-l", "1", str(pdf), "-"],
                           capture_output=True, text=True).stdout.lstrip()
    _anon_src = (ROOT / "Reference_Architecture.CAIN-anon.src.md").read_text(encoding="utf-8")
    _title = re.search(r'custom-style="PaperTitle"\}\n(.+)', _anon_src).group(1).strip()
    check(page1.startswith(_title[:40]),
          "the title renders with no stray glyph before it", repr(page1[:40]))
    whole = subprocess.run(["pdftotext", str(pdf), "-"],
                           capture_output=True, text=True).stdout
    strays = [l for l in whole.splitlines() if l[:2] and l[0] == "o" and l[1:2].isupper()]
    check(not strays, "no stray list bullets rendered in the PDF", f"{strays[:2]}")

    # IEEE numbers the reference list in brackets, matching the in-text form.
    labels = {int(n) for n in re.findall(r"\[(\d{1,2})\]\s+[A-Z]", whole)}
    n_refs = len(re.findall(r'^    \("[a-z0-9\-.]+",', build_src, re.M)) if "build_src" in dir() else 53
    check(labels >= set(range(1, 54)),
          "every reference renders with a bracketed IEEE label",
          f"missing {sorted(set(range(1,54)) - labels)}")
    check(not re.findall(r"^\s*\d{1,2}\.\s+[A-Z][a-z]+,", whole, re.M),
          "no reference renders in the old 'N.' style")


    # Citation placement: IEEE puts the bracket inside the sentence, before its
    # punctuation. The build rule once fired only on paragraph-final citations,
    # leaving two conventions in one paragraph; this pins the corrected form.
    body = subprocess.run(["pdftotext", "-f", "1", "-l", str(max(first_ref - 1, 1)),
                           str(pdf), "-"], capture_output=True, text=True).stdout
    body = " ".join(body.split())
    strays = re.findall(r"[.,;]\s+\[[0-9][0-9,\u2013\s]*\]", body)
    check(not strays, "every citation sits before its punctuation, IEEE style",
          f"{len(strays)} in the other style, e.g. {strays[:3]}")


    if first_ref:
        # References may share a page with the end of the main text, or start a
        # fresh page. Only the former puts body text on that page, so the page
        # the body actually ends on is first_ref, or first_ref - 1 when nothing
        # but the running header precedes the reference list.
        page = subprocess.run(["pdftotext", "-f", str(first_ref), "-l", str(first_ref),
                               str(pdf), "-"], capture_output=True, text=True).stdout
        # the heading renders in small caps under the IEEE styles, so match either
        _m = re.search(r"References", page, re.I)
        head = page[:_m.start()] if _m else page
        body_end = first_ref if re.sub(r"[\s\d]+", "", head) else first_ref - 1
        check(body_end <= 10, "main text ends within 10 pages",
              f"references start on page {first_ref}; the main text runs to page {body_end}")

# ------------------------------------------------------------- snapshot dates
snap_paper = set(re.findall(r"snapshot date of (\d+ \w+ \d{4})", paper))
check(snap_paper == {"15 August 2026"}, "manuscript snapshot date", f"{snap_paper}")
check("15 August 2026" in matrix or "2026-08-15" in matrix,
      "artifact commercial snapshot date agrees")
check("31 August 2026" in doc and "2026-08-31" in doc,
      "artifact documentary retrieval date present")
check(not re.search(r"2026-08-1[0-4]\b", doc), "no stale retrieval dates in documentary register")

# ------------------------------------------- README headline counts are correct
from collections import Counter
c3 = Counter(t3_cells.values())
c4 = Counter(t4_cells.values())
check(f"{c3['●']} ●, {c3['◐']} ◐, {c3['○']} ○" in readme,
      "README states the correct Table 4 totals",
      f"table has {c3['●']} / {c3['◐']} / {c3['○']}")
check(f"{c4['●']} ●, {c4['◐']} ◐, {c4['○']} ○" in readme,
      "README states the correct Table 5 totals",
      f"table has {c4['●']} / {c4['◐']} / {c4['○']}")

# ------------------------------- README's reproduced matrix matches manuscript
if "The full expected matrix" in readme:
    rm = table_after(readme, "The full expected matrix")
    rm_flat = [c for r in rm[1:] for c in r[1:]]
    check(rm_flat == [c for r in t4_body for c in r[1:]],
          "README's reproduced matrix matches manuscript Table 5")
    check(len(rm_flat) == 36, "README's reproduced matrix carries 36 ratings", f"{len(rm_flat)}")

# --------------------------------------------------- no human-participant claim
check(re.search(r"no human participants were involved", readme) is not None,
      "README states no human-participant evaluation")

# ----------------------------------------------------------------------- report
print(f"variant: {VARIANT}\n")
for label, detail in failures:
    print(f"  FAIL  {label}" + (f"  [{detail}]" if detail else ""))
print(f"\n{len(notes)} checks passed, {len(failures)} failed")
sys.exit(1 if failures else 0)
