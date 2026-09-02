#!/usr/bin/env python3
"""Recompute every number the paper's evaluation section reports.

Each check names the claim, the file it is recomputed from, and the value the
paper states. Nothing here is copied from the paper's prose: the expected values
are the paper's claims, the actual values are computed from the data files, and
a disagreement is a defect in one or the other.

    python3 verify.py        # -> exit 0 if the paper matches the artifact

Run `python3 extract.py` first if the protocol files have changed; this script
also checks that the CSVs are what the current protocol files produce.
"""
import csv, hashlib, pathlib, re, subprocess, sys
from collections import Counter

import extract  # normalisers only; importing does not rewrite the CSVs

HERE = pathlib.Path(__file__).resolve().parent
DATA = HERE / "data"
checks = []


def load(name):
    with (DATA / name).open(encoding="utf-8") as f:
        return list(csv.DictReader(f))


def check(claim, where, expected, actual):
    checks.append((claim, where, expected, actual, expected == actual))


dev, held, retro = (load("development-corpus.csv"), load("held-out-corpus.csv"),
                    load("retrodiction-cases.csv"))
frame = load("sampling-frame.csv")
transport = load("transport-recursion.csv")
iso = load("iso42001-frame.csv")
manifest = list(csv.DictReader((HERE / "evidence" / "manifest.csv").open(encoding="utf-8")))

# -- VIII.A  corpus construction -------------------------------------------
check("sampling frame fixed before classification is 268 items",
      "sampling-frame.csv:items_in_frame", 268,
      sum(int(r["items_in_frame"]) for r in frame))
check("items admitted to the development corpus",
      "sampling-frame.csv:admitted_to_corpus", 25,
      sum(int(r["admitted_to_corpus"]) for r in frame))
check("NIST actions in the frame (mechanical count)",
      "sampling-frame.csv", 211,
      int(next(r["items_in_frame"] for r in frame if "NIST" in r["source"])))
check("NIST actions taken after the keyword filter",
      "sampling-frame.csv", 8,
      int(next(r["admitted_to_corpus"] for r in frame if "NIST" in r["source"])))
check("ISO/IEC 42001 Annex A controls in the frame",
      "sampling-frame.csv", 38,
      int(next(r["items_in_frame"] for r in frame if "ISO" in r["source"])))

# -- VIII.B  obligation classification --------------------------------------
cls = Counter(r["class_norm"] for r in dev)
check("architecturally enforceable obligations classified",
      "development-corpus.csv rows", 25, len(dev))
check("Class T (T* counted as T)", "development-corpus.csv:class_norm", 15, cls["T"])
check("Class O", "development-corpus.csv:class_norm", 10, cls["O"])
check("Class O share of the corpus (the '40% figure')",
      "development-corpus.csv:class_norm", 40, round(100 * cls["O"] / len(dev)))


def o_rate(*sources):
    rs = [r for r in dev if r["source"] in sources]
    return round(100 * sum(1 for r in rs if r["class_norm"] == "O") / len(rs))


check("agentic obligations Class O rate", "development-corpus.csv OWASP rows",
      71, o_rate("OWASP Agentic"))
check("rights-based legal obligations Class O rate",
      "development-corpus.csv EU AI Act rows", 50, o_rate("EU AI Act"))
check("operational controls (ISO + NIST) Class O rate",
      "development-corpus.csv ISO+NIST rows", 17,
      o_rate("ISO/IEC 42001", "NIST AI 600-1"))
check("AI Act Art 9 is coded Class N, so is absent from the 25",
      "development-corpus.csv:obligation_and_source", 0,
      sum(1 for r in dev if "Art 9" in r["obligation_and_source"]))
check("ISO A.6.2.6 is coded architecturally enforceable, so is present",
      "development-corpus.csv:obligation_and_source", 1,
      sum(1 for r in dev if "A.6.2.6" in r["obligation_and_source"]))

# -- VIII.A  the ISO Annex A scope finding ----------------------------------
# The manuscript claims "at least 24 of 38", which is what both the original
# aggregate (24) and the per-control recount (29) support. The enumeration
# below is what makes either checkable at all.
check("ISO/IEC 42001 Annex A controls enumerated individually",
      "iso42001-frame.csv", 38, len(iso))
n_class_n = sum(1 for r in iso if r["class_n"] == "yes")
check("the manuscript's 'at least 24 of 38 are Class N' holds on this enumeration",
      "iso42001-frame.csv:class_n", True, n_class_n >= 24)
check("controls that entered the development corpus are coded non-N",
      "iso42001-frame.csv vs development-corpus.csv", 0,
      sum(1 for r in iso if "development corpus" in r["basis"] and r["class_n"] != "no"))
check("every ISO obligation in the corpus appears in the Annex A enumeration",
      "development-corpus.csv vs iso42001-frame.csv", True,
      all(any(c["control_id"] in r["obligation_and_source"] for c in iso)
          for r in dev if r["source"] == "ISO/IEC 42001"))
check("the families the frozen note names are Class N without exception",
      "iso42001-frame.csv", True,
      all(r["class_n"] == "yes" for r in iso
          if r["control_id"].startswith(("A.2.", "A.3.", "A.5.", "A.8.", "A.10."))))
check("the per-control recount disagrees with the 24 aggregate, as recorded",
      "iso42001-frame.csv:class_n", 29, n_class_n)

# -- VII.E  the transport recursion -----------------------------------------
counted = [r for r in transport if r["counted_in_paper_claim"] == "yes"]
check("transport cases the paper counts (development corpus)",
      "transport-recursion.csv:counted_in_paper_claim", 7, len(counted))
check("they are exactly the items the frozen note enumerates",
      "transport-recursion.csv vs classification-corpus.md §5(e)",
      ["1", "3", "4", "19", "20", "21", "23"], [r["case_id"] for r in counted])
by_id = {d["id"]: d["transformation"] for d in dev}
check("every counted case is a T2 (transport) row of the development corpus",
      "transport-recursion.csv vs development-corpus.csv", True,
      all("T2" in by_id.get(r["case_id"], "") for r in counted))
check("development T2 cases the frozen note does not count",
      "transport-recursion.csv", ["2", "10"],
      [r["case_id"] for r in transport
       if r["study"] == "development" and r["counted_in_paper_claim"] == "no"])
check("held-out transport cases, none counted (the 3/3 is not reconstructable)",
      "transport-recursion.csv", 6,
      sum(1 for r in transport if r["study"] == "held-out"))
check("documented instances where the derived obligation is discharged",
      "transport-recursion.csv", ["P4", "P12", "P13"],
      [r["case_id"] for r in transport if r["study"] == "retrodiction"])
check("Purview, the instance the manuscript names, is one of them",
      "transport-recursion.csv", True,
      any("Purview" in r["obligation_or_system"] for r in transport
          if r["study"] == "retrodiction"))

# -- VIII.C  held-out applicability -----------------------------------------
app = Counter(r["applicable"] for r in held)
check("held-out obligations from disjoint sources",
      "held-out-corpus.csv rows", 15, len(held))
check("frozen rules applicable", "held-out-corpus.csv:applicable", 13, app["yes"])
check("exceptions, which produced the actuation and approximable branches",
      "held-out-corpus.csv:applicable", 2, app["no"])

# -- VIII.E  documented-architecture retrodiction ---------------------------
code = Counter(r["code_norm"] for r in retro)
check("retrodiction cases coded", "retrodiction-cases.csv rows", 14, len(retro))
check("all analysed pairs are clean (predictions locked before documentation)",
      "retrodiction-cases.csv:blind_status", 14,
      sum(1 for r in retro if r["blind_status"] == "[clean]"))
check("agreement or extension (D0 + D1)", "retrodiction-cases.csv:code_norm",
      8, code["D0"] + code["D1"])
check("argued gaps (D2)", "retrodiction-cases.csv:code_norm", 3, code["D2"])
check("prediction errors (D3)", "retrodiction-cases.csv:code_norm", 2, code["D3"])
check("undetermined (D4)", "retrodiction-cases.csv:code_norm", 1, code["D4"])
check("D0/D1 dominant and D3 <= 2, so the first band of the frozen rule holds",
      "retrodiction-cases.csv:code_norm", True,
      code["D0"] + code["D1"] > code["D2"] + code["D3"] + code["D4"] and code["D3"] <= 2)
check("the result sits AT the band boundary, not inside it (D3 == 2)",
      "retrodiction-cases.csv:code_norm", True, code["D3"] == 2)
check("first-party vendor sources in the evidence manifest",
      "evidence/manifest.csv", 7, len(manifest))
check("every manifest entry carries an access date",
      "evidence/manifest.csv:accessed", 7,
      sum(1 for r in manifest if r["accessed"].strip()))
for case, code_want in (("vertexreg", "D3"), ("sagemaker", "D3")):
    check(f"the {case} case is one of the two prediction errors",
          "retrodiction-cases.csv", True,
          any(code_want == r["code_norm"] and case[:6].lower()
              in (r["platform_or_system"] + r["documented_placement"]).lower().replace(" ", "")
              for r in retro))

# -- the normalised twins agree with the frozen coded columns ---------------
# The coded columns are the frozen record; the twins are conveniences. If a CSV
# is ever hand-edited, they can drift apart, and every count above reads only
# the twin. So recompute each twin from its raw column.
check("class_norm agrees with the frozen class column for all 25",
      "development-corpus.csv", 25,
      sum(1 for r in dev if r["class_norm"] == extract.class_of(r["class"])))
check("applicable agrees with the frozen match column for all 15",
      "held-out-corpus.csv", 15,
      sum(1 for r in held if r["applicable"] == extract.applicable_of(r["match"])))
check("code_norm agrees with the frozen code column for all 14",
      "retrodiction-cases.csv", 14,
      sum(1 for r in retro if r["code_norm"] == extract.code_of(r["code"])))

# -- the shipped protocol copies match the working originals -----------------
# extract.py reads protocols/ so the artifact runs standalone. When the author's
# working copies are present alongside it, they must be identical, or the
# artifact would ship a protocol that did not produce its own CSVs.
originals = HERE.parent
for name in ("classification-corpus.md", "heldout-test.md", "retrodiction-protocol.md"):
    orig = originals / name
    if orig.exists():
        check(f"shipped protocols/{name} matches the working original",
              "protocols/ vs ..", True,
              orig.read_bytes() == (HERE / "protocols" / name).read_bytes())

# -- manuscript <-> artifact consistency -------------------------------------
# verify.py's other checks tie the paper's numbers to the data. These tie the
# paper's *prose* to it: the case ids, system names, dates and claims that are
# written out in sentences and cannot be recomputed from a column. They run only
# when the manuscript sits alongside the artifact, so the package still verifies
# standalone.
MANUSCRIPT = HERE.parent / "Paper_4.src.md"
if MANUSCRIPT.exists():
    MAN = " ".join(MANUSCRIPT.read_text(encoding="utf-8").split())

    def states(pattern):
        """The manuscript asserts this, with newlines normalised away."""
        return re.search(pattern, MAN) is not None

    # §7.5 names the seven transport cases by item number.
    m = re.search(r"items ((?:\d+, )+\d+ and \d+)", MAN)
    prose_ids = re.findall(r"\d+", m.group(1)) if m else []
    check("§7.5's transport item numbers match transport-recursion.csv",
          "Paper_4.src.md §7.5", [r["case_id"] for r in counted], prose_ids)

    # §8.5 names six systems individually; each must be a coded case.
    haystack = " ".join(r["platform_or_system"] + " " + r["documented_placement"] +
                        " " + r["coding_rationale"] for r in retro)
    for name in ("VPC Service Controls", "Purview", "Model Armor",
                 "Model Registry", "SageMaker", "Foundry"):
        check(f"§8.5's named system '{name}' is a coded retrodiction case",
              "Paper_4.src.md §8.5 vs retrodiction-cases.csv", True, name in haystack)

    # The evidence date in the prose must be the date every source was read.
    accessed = {r["accessed"].strip() for r in manifest}
    check("§8.5's stated evidence date matches every manifest access date",
          "Paper_4.src.md §8.5 vs evidence/manifest.csv", True,
          states(r"read on \*\*19 August 2026\*\*") and accessed == {"2026/08/19"})

    # §3.4's literature freeze is the same date, so the evidence base is dated once.
    check("§3.4's literature freeze date agrees with the evidence date",
          "Paper_4.src.md §3.4", True, states(r"frozen on 19 August 2026"))

    # §8.5 claims neither pre-registered failure condition was triggered.
    d3 = [r for r in retro if r["code_norm"] == "D3"]
    causes = {re.sub(r"[*_]", "", r["predicted_deficit"]).strip().lower() for r in d3}
    check("the paper's 'four or more prediction errors' threshold is not met",
          "retrodiction-cases.csv", True, len(d3) < 4)
    check("§8.5's claim that the two errors fall in different deficit causes holds",
          "retrodiction-cases.csv:predicted_deficit", len(d3), len(causes))

    # Headline counts, read out of the prose and compared with the data.
    m = re.search(r"Across (\d+) clean cases", MAN)
    check("§8.5's 'Across N clean cases' matches the coded set",
          "Paper_4.src.md §8.5", len(retro), int(m.group(1)) if m else None)
    m = re.search(r"Thirteen of the (\d+) were handled", MAN)
    check("§8.3's held-out denominator matches the corpus",
          "Paper_4.src.md §8.3", len(held), int(m.group(1)) if m else None)
    m = re.search(r"sampling frame of (\d+) items", MAN)
    check("§8.1's sampling frame matches sampling-frame.csv",
          "Paper_4.src.md §8.1", sum(int(r["items_in_frame"]) for r in frame),
          int(m.group(1)) if m else None)
    m = re.search(r"At least (\d+) of the (\d+) ISO/IEC 42001", MAN)
    check("§8.1's ISO claim is satisfied by the per-control enumeration",
          "Paper_4.src.md §8.1 vs iso42001-frame.csv", True,
          bool(m) and n_class_n >= int(m.group(1)) and len(iso) == int(m.group(2)))
    for rate, label, sources in ((71, "agentic", ("OWASP Agentic",)),
                                 (50, "rights-based", ("EU AI Act",)),
                                 (17, "operational", ("ISO/IEC 42001", "NIST AI 600-1"))):
        check(f"§8.2's {rate}% {label} rate is what the corpus gives",
              "Paper_4.src.md §8.2", True,
              states(rf"{rate}%") and o_rate(*sources) == rate)

    # Counts the paper spells out in words rather than digits. These are the
    # ones a silent edit is most likely to leave behind, because no digit
    # changes and nothing looks wrong on the page.
    WORDS = {"one": 1, "two": 2, "three": 3, "four": 4, "five": 5, "six": 6,
             "seven": 7, "eight": 8, "nine": 9, "ten": 10, "thirteen": 13,
             "fifteen": 15, "twenty-five": 25}

    def spelled(word):
        return WORDS.get(word.strip().lower())

    m = re.search(r"(\S+) architecturally enforceable obligations remained: "
                  r"(\S+) Class T, (\S+) Class O", MAN)
    check("§8.2's spelled-out corpus counts match the classification",
          "Paper_4.src.md §8.2", [len(dev), cls["T"], cls["O"]],
          [spelled(m.group(1)), spelled(m.group(2)), spelled(m.group(3))] if m else None)

    m = re.search(r"(\S+) of the (\d+) were handled by those frozen rules", MAN)
    check("§8.3's spelled-out applicability count matches the held-out set",
          "Paper_4.src.md §8.3", [app["yes"], len(held)],
          [spelled(m.group(1)), int(m.group(2))] if m else None)

    m = re.search(r"(\S+) documented architectures agreed with or extended the "
                  r"method's prediction, (\S+) exhibited pre-specified information "
                  r"or mediation gaps, (\S+) contradicted the predicted architecture, "
                  r"and (\S+) could not be determined", MAN)
    check("§8.5's spelled-out outcome counts match the coding",
          "Paper_4.src.md §8.5", [code["D0"] + code["D1"], code["D2"],
                                  code["D3"], code["D4"]],
          [spelled(g) for g in m.groups()] if m else None)

    # The clean/prior separation, and that only clean pairs are reported.
    check("§8.5 states the clean/prior separation and every analysed pair is clean",
          "Paper_4.src.md §8.5 vs retrodiction-cases.csv", True,
          states(r"only clean pairs are analysed")
          and all(r["blind_status"] == "[clean]" for r in retro))

    # The frozen -> refined -> final chronology, which is what stops the held-out
    # result from looking like it was scored against rules it helped produce.
    check("§8.3 states the pre-test/refinement chronology",
          "Paper_4.src.md §8.3", True,
          states(r"The count of 13 is against the pre-test rules, not the refined ones")
          and states(r"fixed before the documented-architecture study began"))

    # §7.1's Instantiate step must stay marked as learned after the predictions.
    check("§7.1 and §8.5 agree that the predictions predate the Instantiate step",
          "Paper_4.src.md §7.1, §8.5", True,
          states(r"predictions reported there were made without it")
          and states(r"before that step existed, and none is revised"))

    # §7.5 cites exactly one documented instance; the CSV records more. Guard
    # against the artifact's prose implying the paper claims all of them.
    named = [r for r in transport if r["study"] == "retrodiction"
             and r["obligation_or_system"].split("/")[0].strip() in MAN]
    check("§7.5's documented corroborating instance is one of the recorded cases",
          "Paper_4.src.md §7.5 vs transport-recursion.csv", 1, len(named))
    check("that instance is Purview, as README and CLAIMS both state",
          "Paper_4.src.md §7.5", True,
          bool(named) and "Purview" in named[0]["obligation_or_system"])

    # Claims the paper makes about its own corrected figures.
    check("§8.2 no longer states the superseded 25% operational rate",
          "Paper_4.src.md §8.2", False, states(r"and 25% of the operational"))
    check("§7.5 no longer claims ten transport cases",
          "Paper_4.src.md §7.5", False, states(r"ten transport cases"))

# -- artifact integrity ------------------------------------------------------
before = {p.name: hashlib.sha256(p.read_bytes()).hexdigest()
          for p in sorted(DATA.glob("*.csv")) if p.name != "sampling-frame.csv"}
subprocess.run([sys.executable, str(HERE / "extract.py")], check=True,
               stdout=subprocess.DEVNULL)
after = {p.name: hashlib.sha256(p.read_bytes()).hexdigest()
         for p in sorted(DATA.glob("*.csv")) if p.name != "sampling-frame.csv"}
check("CSVs are exactly what the current protocol files produce (no drift)",
      "extract.py re-run", before, after)

# -- report ------------------------------------------------------------------
width = max(len(c[0]) for c in checks)
failed = 0
for claim, where, expected, actual, ok in checks:
    if isinstance(expected, dict):
        expected = actual = "regenerates identically" if ok else "DRIFTED"
    print(f"{'PASS' if ok else 'FAIL'}  {claim:<{width}}  "
          f"expected {expected!s:<6} got {actual!s:<6}  [{where}]")
    failed += not ok
print(f"\n{len(checks) - failed}/{len(checks)} checks passed")
if failed:
    print(f"{failed} FAILED — the paper and the artifact disagree.")
sys.exit(1 if failed else 0)
