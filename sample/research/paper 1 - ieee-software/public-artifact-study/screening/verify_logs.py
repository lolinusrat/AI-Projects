#!/usr/bin/env python3
"""Integrity check on all four screening logs. Run before every commit."""
import json, os, sys, collections
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
STOP = {"A": 8393, "B": 2224, "C": 766, "D": 361}   # B resumed under A-18 and met its quota of 8 at 2224   # A stops at its 12th in-order inclusion
#   (pos 8393), reached once A-17 resolved the capture failures. Frame was screened to 14,683;
#   inclusions beyond 8393 are displaced per §8 and the A-12 precedent.
bad = False
for s in "ABCD":
    p = os.path.join(ROOT, "screening", f"screening-log-stratum-{s}.json")
    log = json.load(open(p))
    pos = [r["pos"] for r in log]
    dup = [k for k, v in collections.Counter(pos).items() if v > 1]
    hi = max(pos)
    st = STOP[s]
    # contiguity is required only up to the stopping position; entries beyond it
    # are legitimately sparse (inclusions/pendings found past the stop, per A-12)
    upto = hi if st is None else st
    gaps = [i for i in range(1, upto + 1) if i not in set(pos)]
    inc = [r for r in log if r["decision"] == "INCLUDE"]
    corpus = len(inc) if st is None else len([r for r in inc if r["pos"] <= st])
    flag = ""
    if dup: flag += f" DUPLICATES:{dup[:5]}"; bad = True
    if gaps: flag += f" GAPS:{len(gaps)} e.g.{gaps[:5]}"; bad = True
    beyond = "" if st is None or hi <= st else f", +{len([x for x in pos if x > st])} beyond stop {st}"
    print(f"  {s}: {len(log):>5} entries, contiguous 1..{upto}{beyond}, {len(inc)} INCLUDE ({corpus} in corpus){flag}")
# stray log files at the study root would mean a path bug
for f in os.listdir(ROOT):
    if f.startswith("screening-log-"):
        print(f"  !! STRAY LOG AT STUDY ROOT: {f} — a script wrote to the wrong path"); bad = True
sys.exit(1 if bad else 0)
