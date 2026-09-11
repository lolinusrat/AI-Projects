#!/usr/bin/env python3
"""Append a coding entry to coding/CODING_SHEET.json. Enforces the §10 evidence standard:
a 2 must carry evidence for every listed condition; a 0 must carry the negative search."""
import json,os,sys
ROOT=os.path.dirname(os.path.abspath(__file__))
SHEET=os.path.join(ROOT,"CODING_SHEET.json")
NEG=json.load(open(os.path.join(ROOT,"negative-search.json")))
def add(entry):
    sheet=json.load(open(SHEET)) if os.path.exists(SHEET) else {}
    aid=entry["artifact_id"]
    for c in ("R1","R2","R3","R4","R5"):
        s=entry["scores"][c]["score"]; ev=entry["scores"][c].get("evidence")
        if s==2 and not ev: sys.exit(f"{aid} {c}: score 2 requires evidence per condition")
        if s==0:
            entry["scores"][c]["negative_search"]=NEG[aid]["negative_search"][c]
    entry["RCS"]=sum(entry["scores"][c]["score"] for c in ("R1","R2","R3","R4","R5"))
    sheet[aid]=entry
    json.dump(sheet,open(SHEET,"w"),indent=1)
    return entry["RCS"]
