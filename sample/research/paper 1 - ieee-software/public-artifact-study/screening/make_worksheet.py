#!/usr/bin/env python3
"""Screening worksheet — Protocol v3.3 §7, §9.

Emits candidates STRICTLY in frozen randomised order with the metadata needed to
apply I1-I7 / X1-X3. No reordering, no filtering, no selection: position N is
screened before position N+1, and every position reached is recorded.
"""
import json, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
S = ROOT / "public-artifact-study" if (ROOT / "public-artifact-study").exists() else ROOT
SEARCH = S / "searches"

stratum = sys.argv[1] if len(sys.argv) > 1 else "A"
start = int(sys.argv[2]) if len(sys.argv) > 2 else 1
n = int(sys.argv[3]) if len(sys.argv) > 3 else 25

if stratum == "A":
    order = json.loads((SEARCH / "stratum-A/stratum-A-randomised-order.json").read_text())
    frame = {w["canonical_id"]: w for w in
             json.loads((SEARCH / "stratum-A/stratum-A-frame-doi-governs.json").read_text())}
else:
    order = json.loads((SEARCH / f"stratum-{stratum}-randomised-order.json").read_text())
    frame = {}

out = []
for row in order[start - 1:start - 1 + n]:
    rec = dict(row)
    if stratum == "A":
        w = frame.get(row["canonical_id"], {})
        rec["abstract"] = (w.get("abstract") or "")[:1100]
        rec["venue"] = w.get("venue", "")
        rec["type"] = w.get("type", "")
        rec["all_years"] = w.get("all_years", [])
        rec["found"] = [k.replace("found_", "") for k in
                        ("found_arxiv", "found_openalex", "found_dblp") if w.get(k)]
    out.append(rec)

for r in out:
    print("=" * 100)
    print(f"POS {r['screening_position']:>6} | {stratum} | {r.get('date') or r.get('earliest_year','')} | {r.get('venue','')[:52]}")
    print(f"  TITLE: {r.get('title','')[:150]}")
    if r.get("doi"):
        print(f"  DOI  : {r['doi']}   type={r.get('type','')}  found={r.get('found','')}")
    if r.get("url"):
        print(f"  URL  : {r['url'][:110]}")
    ab = r.get("abstract", "")
    print(f"  ABS  : {ab[:620] if ab else '(no abstract in frame)'}")
