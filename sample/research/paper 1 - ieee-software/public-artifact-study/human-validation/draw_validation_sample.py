#!/usr/bin/env python3
"""Draw the A-15 human screening-validation sample.

REFUSES TO RUN until the corpus is frozen. A-15 §Sequencing forbids drawing
before Stratum A closes, because decisions made after the draw would otherwise
have zero probability of selection.

Outputs, into human-validation/:
  HUMAN_SCREENING_CHECK.xlsx   blinded instrument — give this to the human
  validation_key.json          original decisions — DO NOT OPEN before judging
  validation_draw_record.json  the draw itself: seed, cell sizes, allocation

Usage:  python3 human-validation/draw_validation_sample.py
"""
import json, os, random, sys, collections, datetime

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
SEED = 20260906
N_TARGET = 80
FREEZE_MARKER = os.path.join(ROOT, "records", "CORPUS_FROZEN.json")
STOP = {"A": None, "B": 2052, "C": 766, "D": 361}

CRITERIA = {
 "A0": "A0 (Stratum A only) — Was this published through a peer-reviewed journal, conference or workshop route? Evidence: DBLP-indexed venue, DOAJ-listed venue, or ISSN/venue DOI plus editorial-process markers (Received/Accepted/Published dates, article-type designation). An ISSN or DOI alone is NOT sufficient. Venue prestige is NOT the test.",
 "I1": "I1 Type — Does the document present an architecture description, reference architecture, or architectural design of a software system? Excluded: surveys, taxonomies, position papers, model cards, policy frameworks with no system architecture, tutorials, marketing pages.",
 "I2": "I2 AI component — Does the described system include at least one AI/ML/LLM/agentic component whose output informs the described decision or action?",
 "I3": "I3 Consequential path — Does the system contain a decision or action path where the AI component's output contributes to an outcome that either (a) affects a person's rights, money, health, safety or access to a service; or (b) changes production system or infrastructure state; or (c) is externally reportable, auditable or contestable? Excluded: chat, search, summarisation, code-assist and content-generation with no represented downstream effect; pure training/serving infrastructure with no decision path.",
 "I4": "I4 Detail gate — Does the bounded artifact contain at least one architecture diagram, OR a structured component/flow description naming >= 4 distinct components or participants AND the interactions among them? Excluded: single-box diagrams, capability maps, slideware.",
 "I5": "I5 Window — Published, or last substantively revised, between 1 January 2022 and 31 August 2026 inclusive?",
 "I6": "I6 Language — English?",
 "I7": "I7 Retrievable — Publicly retrievable without payment beyond standard institutional access, and capturable per section 6.5?",
}

def load_logs():
    L = {}
    for s in "ABCD":
        p = os.path.join(ROOT, "screening", f"screening-log-stratum-{s}.json")
        for r in json.load(open(p)):
            r["_stratum"] = s
        L[s] = json.load(open(p))
        for r in L[s]:
            r["_stratum"] = s
    return L

def cell_of(r):
    """A-15 frozen allocation cells, evaluated in order."""
    s, ff = r["_stratum"], r.get("first_failing")
    st = STOP[s]
    if r["decision"] == "INCLUDE":
        return "inclusion_corpus" if (st is None or r["pos"] <= st) else "inclusion_beyond_stop"
    if str(ff).startswith("A0"): return "A0"
    if ff in ("I7-ACCESS", "S6.5-CAPTURE-FAILURE"): return "access"
    if ff == "D-FRAME": return "D-FRAME"
    if ff in ("I1", "I2", "I3"): return ff
    return "other"

QUOTA = {"inclusion_corpus": None, "inclusion_beyond_stop": None, "marginal": None,
         "A0": 10, "I1": 12, "I2": 8, "I3": 8, "D-FRAME": 5, "access": 5}
MARGINAL = {("B", 459), ("B", 1898), ("B", 2052), ("C", 1507), ("B", 454)}

def main():
    if not os.path.exists(FREEZE_MARKER):
        sys.exit("REFUSING TO DRAW: corpus is not frozen.\n"
                 f"A-15 requires the draw to happen after Stratum A closes.\n"
                 f"Expected freeze marker at: {FREEZE_MARKER}\n"
                 "Close Stratum A, freeze the corpus, then re-run.")
    L = load_logs()
    allrows = [r for s in "ABCD" for r in L[s]]
    buckets = collections.defaultdict(list)
    for r in allrows:
        key = "marginal" if (r["_stratum"], r["pos"]) in MARGINAL else cell_of(r)
        buckets[key].append(r)
    rng = random.Random(SEED)
    chosen, record = [], {}
    for cell in ("inclusion_corpus", "inclusion_beyond_stop", "marginal",
                 "A0", "I1", "I2", "I3", "D-FRAME", "access"):
        pool = sorted(buckets.get(cell, []), key=lambda r: (r["_stratum"], r["pos"]))
        q = QUOTA[cell]
        take = pool if q is None else (pool if len(pool) <= q else rng.sample(pool, q))
        record[cell] = {"pool": len(pool), "quota": q, "taken": len(take)}
        chosen += take
    taken_ids = {(r["_stratum"], r["pos"]) for r in chosen}
    remainder = [r for r in allrows if (r["_stratum"], r["pos"]) not in taken_ids]
    need = max(0, N_TARGET - len(chosen))
    by_s = collections.Counter(r["_stratum"] for r in remainder)
    total = sum(by_s.values())
    extra = []
    for s in "ABCD":
        k = round(need * by_s[s] / total) if total else 0
        pool = sorted([r for r in remainder if r["_stratum"] == s], key=lambda r: r["pos"])
        extra += rng.sample(pool, min(k, len(pool)))
    extra = extra[:need]
    record["proportional_remainder"] = {"need": need, "taken": len(extra)}
    chosen += extra
    rng.shuffle(chosen)                      # blind: no stratum or category ordering

    from openpyxl import Workbook
    from openpyxl.styles import Font, Alignment
    wb = Workbook(); ws = wb.active; ws.title = "screening check"
    cols = ["item_id", "stratum", "title", "link", "A0_evidence",
            "A0_pass?", "I1_pass?", "I2_pass?", "I3_pass?", "I4_pass?",
            "I5_pass?", "I6_pass?", "I7_pass?",
            "HUMAN_DECISION", "HUMAN_FIRST_FAILING", "CONFIDENCE", "HUMAN_REASON"]
    ws.append(cols)
    for c in ws[1]: c.font = Font(bold=True)
    key = {}
    for i, r in enumerate(chosen, 1):
        iid = f"HV-{i:03d}"
        s = r["_stratum"]
        link = r.get("url") or (f"https://doi.org/{r['doi']}" if r.get("doi") else "")
        a0ev = r.get("A0_basis", "") if s == "A" else "n/a (Stratum A only)"
        ws.append([iid, s, (r.get("title") or r.get("repo") or "")[:250], link, a0ev,
                   "", "", "", "", "", "", "", "", "", "", "", ""])
        key[iid] = {"stratum": s, "pos": r["pos"],
                    "artifact_id": r.get("artifact_id"),
                    "original_decision": r["decision"],
                    "original_first_failing": r.get("first_failing"),
                    "original_basis": r.get("basis"),
                    "original_reason": r.get("reason"),
                    "cell": "marginal" if (s, r["pos"]) in MARGINAL else cell_of(r)}
    ws.freeze_panes = "A2"
    for col, wdt in zip("ABCDEFGHIJKLMNOPQ",
                        [9, 8, 70, 55, 45, 9, 9, 9, 9, 9, 9, 9, 9, 16, 20, 12, 60]):
        ws.column_dimensions[col].width = wdt
    ws2 = wb.create_sheet("criteria")
    ws2.append(["criterion", "question — apply in this order"])
    ws2["A1"].font = Font(bold=True); ws2["B1"].font = Font(bold=True)
    for k, v in CRITERIA.items():
        ws2.append([k, v])
    ws2.column_dimensions["A"].width = 12; ws2.column_dimensions["B"].width = 150
    for row in ws2.iter_rows(min_row=2):
        row[1].alignment = Alignment(wrap_text=True, vertical="top")
    ws3 = wb.create_sheet("instructions")
    for line in [
        "A-15 human screening validation — blinded instrument",
        "",
        "Judge each item from the artifact and the criteria ONLY.",
        "Do NOT open validation_key.json until every judgment is recorded.",
        "",
        "1. Open the link (or the captured artifact under corpus/ if the item is an inclusion).",
        "2. Apply the criteria in the 'criteria' sheet IN ORDER: A0 (Stratum A only), I1, I2, I3, I4, I5, I6, I7.",
        "3. Mark each criterion Y or N. Stop at the first N.",
        "4. HUMAN_DECISION: INCLUDE or EXCLUDE.",
        "5. HUMAN_FIRST_FAILING: the first criterion that failed, or blank if INCLUDE.",
        "6. CONFIDENCE: High / Medium / Low.",
        "7. HUMAN_REASON: one or two sentences naming the evidence you relied on.",
        "",
        "Ambiguity resolves toward retrieval, never toward exclusion (EC-1).",
        "Inclusions are never decided on title or URL alone.",
        "",
        "This check measures reproducibility. Per A-15 it does NOT retroactively change any",
        "screening decision; that would require a separate documented adjudication amendment.",
    ]:
        ws3.append([line])
    ws3.column_dimensions["A"].width = 110
    out_x = os.path.join(HERE, "HUMAN_SCREENING_CHECK.xlsx")
    wb.save(out_x)
    json.dump(key, open(os.path.join(HERE, "validation_key.json"), "w"), indent=1)
    json.dump({"drawn_at": datetime.datetime.utcnow().strftime("%Y-%m-%dT%H:%M:%SZ"),
               "seed": SEED, "n": len(chosen), "allocation": record,
               "total_decisions_in_frame": len(allrows)},
              open(os.path.join(HERE, "validation_draw_record.json"), "w"), indent=1)
    print(f"drew {len(chosen)} of {len(allrows)} decisions")
    for k, v in record.items(): print(f"  {k:<26} {v}")
    print(f"\nwrote {out_x}")
    print("wrote validation_key.json  — DO NOT OPEN BEFORE JUDGING")

main()
