#!/usr/bin/env python3
"""Stratum A randomisation — Protocol v3.1 §6.

Seed 20260906, fixed in the protocol before any search was executed.
The frame is placed in a STABLE TOTAL ORDER before shuffling, so the shuffle is
reproducible. Sort key, recorded here before the shuffle is run:

    normalised DOI when present;
    otherwise canonical normalised title + earliest year + canonical record id.

Implemented as a uniformly-typed 5-tuple so the ordering is total and no
comparison ever mixes types:

    has_no_doi  doi          title_norm   earliest_year  canonical_id
    0           <doi>        ""           0              ""
    1           ""           <title_norm> <year>         <canonical_id>
"""
import json, hashlib, random
from pathlib import Path

HERE = Path(__file__).resolve().parent
SEED = 20260906

def sort_key(w):
    if w.get("doi"):
        return (0, w["doi"], "", 0, "")
    return (1, "", w.get("title_norm", ""), w.get("earliest_year") or 0,
            w.get("canonical_id", ""))

# Canonical frame is the Reading B assembly (Amendment A-8, 7 Sep 2026): records
# matching on normalised title + year but carrying different DOIs are retained and
# flagged DOI_CONFLICT rather than merged. The Reading A assembly is retained at
# stratum-A-frame.json and reported as a sensitivity figure.
FRAME = HERE / "stratum-A-frame-doi-governs.json"
frame = json.loads(FRAME.read_text())
ordered = sorted(frame, key=sort_key)
assert len({sort_key(w) for w in ordered}) == len(ordered), \
    "sort key is not a total order — duplicate keys present"

rng = random.Random(SEED)
shuffled = list(ordered)
rng.shuffle(shuffled)

out = [{"screening_position": i + 1,
        "canonical_id": w["canonical_id"], "doi": w["doi"],
        "title": w["title"], "earliest_year": w["earliest_year"],
        "venue": w["venue"], "type": w["type"], "flags": w["flags"],
        "found_arxiv": w["found_arxiv"], "found_openalex": w["found_openalex"],
        "found_dblp": w["found_dblp"]}
       for i, w in enumerate(shuffled)]
p = HERE / "stratum-A-randomised-order.json"
p.write_text(json.dumps(out, indent=2))
import hashlib as _h
print(f"canonical frame: {FRAME.name} (Reading B, A-8)")
print("frozen frame sha256:", _h.sha256(FRAME.read_bytes()).hexdigest())
print(f"seed={SEED}  frame={len(frame)}  ordered+shuffled={len(out)}")
print("randomised order sha256:", hashlib.sha256(p.read_bytes()).hexdigest())
print("\nfirst 5 screening positions:")
for r in out[:5]:
    print(f"  {r['screening_position']:5d}  {r['canonical_id'][:40]:42s} {r['title'][:52]}")
