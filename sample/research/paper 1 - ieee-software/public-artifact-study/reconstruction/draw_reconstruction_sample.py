#!/usr/bin/env python3
"""A-13 / §11a.1 reconstruction draw — eight artifacts, seeded, drawn BEFORE any coding.

Refuses to run unless the corpus is frozen. Allocation is DERIVED from the frozen corpus by
A-13's reallocation rule, never hard-coded: up to two per stratum subject to availability; freed
slots offered in descending eligible stratum size; ties broken by fixed stratum order A,B,C,D;
a stratum may receive at most one freed slot before every other stratum has been offered one.
Within a stratum every artifact is selected by the same seeded procedure under seed 20260906.
"""
import json, os, random, sys, datetime

ROOT   = os.path.dirname(os.path.abspath(__file__))
STUDY  = os.path.dirname(ROOT)
FREEZE = os.path.join(STUDY, "records", "CORPUS_FROZEN.json")
SEED   = 20260906
PER_STRATUM = 2
ORDER  = ["A", "B", "C", "D"]

def main():
    if not os.path.exists(FREEZE):
        sys.exit("REFUSING TO DRAW: corpus is not frozen.\n"
                 "§11a.1 requires the draw immediately after corpus freeze (§18 step 6).")
    fz = json.load(open(FREEZE))
    members = fz["members"]
    by = {s: sorted([m for m in members if m["stratum"] == s],
                    key=lambda m: m["screening_position"]) for s in ORDER}
    size = {s: len(by[s]) for s in ORDER}

    # --- derive the allocation (A-13) ---
    alloc = {s: min(PER_STRATUM, size[s]) for s in ORDER}
    freed = sum(PER_STRATUM - alloc[s] for s in ORDER)
    trace = [f"initial: up to {PER_STRATUM} per stratum subject to availability -> "
             + ", ".join(f"{s}={alloc[s]}" for s in ORDER) + f"; freed slots = {freed}"]
    # offer freed slots in descending eligible stratum size, ties by fixed order,
    # at most one extra per stratum until all have been offered one
    rounds = 0
    while freed > 0:
        rounds += 1
        cand = sorted([s for s in ORDER if alloc[s] < size[s] and alloc[s] < PER_STRATUM + rounds],
                      key=lambda s: (-size[s], ORDER.index(s)))
        if not cand:
            trace.append(f"round {rounds}: no stratum can absorb a further slot; {freed} unallocated")
            break
        for s in cand:
            if freed == 0: break
            alloc[s] += 1; freed -= 1
            trace.append(f"round {rounds}: freed slot -> {s} (eligible size {size[s]}); "
                         + ", ".join(f"{t}={alloc[t]}" for t in ORDER))
    total = sum(alloc.values())

    # --- seeded selection within each stratum ---
    rng = random.Random(SEED)
    drawn = {}
    for s in ORDER:
        pool = by[s]
        k = alloc[s]
        drawn[s] = sorted(rng.sample(pool, k), key=lambda m: m["screening_position"]) if k < len(pool) else list(pool)

    rec = {"drawn_at": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
           "seed": SEED, "rule": "A-13 replacing §11a.1 '2 per stratum'",
           "freeze": {"version": fz.get("freeze_version"), "N": fz.get("achieved_corpus_size")},
           "eligible_stratum_sizes": size, "allocation": alloc, "total_drawn": total,
           "allocation_derivation": trace,
           "drawn": {s: [{"artifact_id": m["artifact_id"], "screening_position": m["screening_position"],
                          "title": m.get("title")} for m in drawn[s]] for s in ORDER}}
    out = os.path.join(ROOT, "RECONSTRUCTION_SAMPLE.json")
    json.dump(rec, open(out, "w"), indent=2)
    print(f"corpus: {fz.get('freeze_version')}  N={fz.get('achieved_corpus_size')}")
    print("eligible stratum sizes:", size)
    for t in trace: print("   ", t)
    print(f"\nALLOCATION: " + " / ".join(f"{s} {alloc[s]}" for s in ORDER) + f"  (total {total})")
    print()
    for s in ORDER:
        for m in drawn[s]:
            print(f"   {s}  {m['artifact_id']:<10} pos {m['screening_position']:>6}  {(m.get('title') or '')[:66]}")
    print(f"\nwrote {out}")

main()
