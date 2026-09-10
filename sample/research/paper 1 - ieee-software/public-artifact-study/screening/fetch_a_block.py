#!/usr/bin/env python3
"""Fetch OpenAlex metadata + venue/A0 signals for a Stratum A block.

Usage: fetch_a_block.py <start> <end>   (inclusive screening positions)
Writes <scratch>/ameta_<start>_<end>.json

No `mailto` is sent: the author's personal email must not go to third-party APIs.
"""
import json, os, sys, time, urllib.request, urllib.parse

HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.dirname(HERE)
SCRATCH = os.environ.get("A_SCRATCH", "/tmp")
UA = {"User-Agent": "paper1-protocol/1.0"}

def deinv(inv):
    if not inv: return ""
    pos = {}
    for w, ix in inv.items():
        for i in ix: pos[i] = w
    return " ".join(pos[i] for i in sorted(pos))

def main():
    a, b = int(sys.argv[1]), int(sys.argv[2])
    order = json.load(open(os.path.join(ROOT, "searches/stratum-A/stratum-A-randomised-order.json")))
    rows = [r for r in order if a <= r["screening_position"] <= b]
    out = {}
    for i in range(0, len(rows), 50):
        chunk = [c for c in rows[i:i+50] if c.get("doi")]
        q = ("https://api.openalex.org/works?per-page=50&filter=doi:" +
             urllib.parse.quote("|".join("https://doi.org/" + c["doi"] for c in chunk), safe="|:/."))
        try:
            d = json.loads(urllib.request.urlopen(urllib.request.Request(q, headers=UA), timeout=60).read())
        except Exception as e:
            print("chunk fail", i, e, flush=True); time.sleep(3); continue
        by = {}
        for w in d.get("results", []):
            by[(w.get("doi") or "").replace("https://doi.org/", "").lower()] = w
        for c in chunk:
            w = by.get((c.get("doi") or "").lower())
            s = ((w or {}).get("primary_location") or {}).get("source") or {}
            out[c["screening_position"]] = {
                "doi": c.get("doi"), "title": c.get("title"), "venue": c.get("venue"),
                "year": c.get("earliest_year"), "found_dblp": c.get("found_dblp"),
                "type": (w or {}).get("type"), "source_type": s.get("type"),
                "source_name": s.get("display_name"), "source_issn_l": s.get("issn_l"),
                "in_doaj": s.get("is_in_doaj"),
                "is_oa": ((w or {}).get("open_access") or {}).get("is_oa"),
                "abstract": deinv((w or {}).get("abstract_inverted_index")),
                "found": w is not None}
        print(f"  {i}-{i+len(chunk)-1}: {sum(1 for c in chunk if out[c['screening_position']]['found'])}/{len(chunk)}", flush=True)
        time.sleep(1)
    p = os.path.join(SCRATCH, f"ameta_{a}_{b}.json")
    json.dump({str(k): v for k, v in out.items()}, open(p, "w"))
    print(f"wrote {p}: {len(out)} works, {sum(1 for v in out.values() if v['abstract'])} with abstract")
main()
