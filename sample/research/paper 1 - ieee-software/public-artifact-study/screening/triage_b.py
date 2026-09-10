#!/usr/bin/env python3
"""Stratum B batch triage — Protocol v3.7 §7 under EC-1.

Same philosophy as triage_c.py: auto-exclude ONLY unambiguous cases; everything
else is surfaced for retrieval and human judgment. Never auto-includes.

Unambiguous I1 here means a GOV.UK content type that cannot be an architecture
description of a software system: a statistical release, a news story, a speech,
a consultation or call for evidence, an organisation page, or site furniture.
Publications, collections, guidance, service manual and standard reports,
algorithmic transparency records, assurance techniques, case studies and all
non-GOV.UK sources are ALWAYS retrieved.
"""
import json, re, sys
from pathlib import Path
H = Path(__file__).resolve().parent

STATS = re.compile(r'gov\.uk/government/(statistics|statistical-data-sets)/', re.I)
NEWS  = re.compile(r'gov\.uk/government/(news|speeches)/', re.I)
CONSULT = re.compile(r'gov\.uk/government/(consultations|calls-for-evidence)/', re.I)
FURNITURE = re.compile(r'gov\.uk/(government/(organisations|people|topical-events|ministers)|help)(/|$)', re.I)
EUWA = re.compile(r'gov\.uk/eu-withdrawal-act-', re.I)

def main():
    start, n = int(sys.argv[1]), int(sys.argv[2])
    order = json.loads((H.parent / "searches/stratum-B-randomised-order.json").read_text())
    logf = H / "screening-log-stratum-B.json"
    log = json.loads(logf.read_text()) if logf.exists() else []
    have = {r["pos"] for r in log}
    auto, retrieve = [], []
    for r in order[start-1:start-1+n]:
        pos = r["screening_position"]
        if pos in have: continue
        u, t = r["url"], str(r.get("title") or "")
        if STATS.search(u):
            auto.append((pos,u,t,"I1","URL content type","GOV.UK statistical release or statistical data set. A publication of statistics, not an architecture description of a software system.")); continue
        if NEWS.search(u):
            auto.append((pos,u,t,"I1","URL content type","GOV.UK news story or speech. Not an architecture description of a software system.")); continue
        if CONSULT.search(u):
            auto.append((pos,u,t,"I1","URL content type","GOV.UK consultation or call for evidence. A process for gathering views, not an architecture description of a software system.")); continue
        if FURNITURE.search(u) or EUWA.search(u):
            auto.append((pos,u,t,"I1","URL content type","GOV.UK organisation, people, topical-event, help or EU-withdrawal-act page. Site furniture or legislative record, not an architecture description.")); continue
        retrieve.append((pos,u,t))
    out = H / f"triage_B_{start}_{start+n-1}.json"
    out.write_text(json.dumps(
        {"auto_exclude":[{"pos":p,"url":u,"title":t,"first_failing":f,"basis":b,"reason":why} for p,u,t,f,b,why in auto],
         "retrieve":[{"pos":p,"url":u,"title":t} for p,u,t in retrieve]}, indent=1))
    print(f"positions {start}-{start+n-1}: auto-exclude {len(auto)} | RETRIEVE {len(retrieve)}")
main()
