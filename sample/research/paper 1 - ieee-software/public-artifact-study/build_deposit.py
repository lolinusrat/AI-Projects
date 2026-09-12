#!/usr/bin/env python3
"""Build the §13.7 deposit tree — minimum sufficient reproducibility package.

SCOPE, frozen by the author 11 September 2026:

    Deposit the reproducibility evidence and derived research records; exclude
    third-party source-artifact binaries and redundant raw retrieval payloads.

Two exclusion principles, applied mechanically so the deposit is reproducible and the
decision is auditable rather than remembered:

  E1 NO REDISTRIBUTION of third-party source artifacts, in ANY form. That covers the
     captured PDFs and pages (corpus/, corpus-removed/, retrieval-staging/) and ALSO the
     extracted full text in coding/text/, which is the same content in another format.
     What is deposited instead: each corpus manifest, carrying the retrieval URL, access
     date, byte count and SHA-256 of every captured file.
     Verbatim EVIDENCE QUOTATIONS in the coding sheet and reconstruction views are
     scholarly quotation, are required by §13.1, and stay.

  E2 NO REDUNDANT RAW PAYLOADS where the assembled frozen frames plus the executable
     scripts reproduce corpus construction. Raw API/sitemap responses stay in the working
     tree as provenance and are deposited only if a selection decision cannot be
     reconstructed without them. None currently is.

Everything else ships: protocols (all versions), frozen records, amendments and execution
clarifications, both execution-defect records, the screening record (§9), the full coding
sheet in both forms, the locus matrix and coherence classification, the reconstruction
draw/views/records, the analysis, and every script.
"""
import hashlib, json, os, shutil, sys

SRC = os.path.dirname(os.path.abspath(__file__))
RAW_PAYLOAD_DIRS = {                      # E2
    "searches/stratum-A/audit-raw", "searches/stratum-A/openalex",
    "searches/stratum-A/arxiv", "searches/stratum-A/venue-sweep",
    "searches/stratum-B/raw", "searches/stratum-C/raw", "searches/stratum-D/raw",
}
CAPTURE_DIRS = {"retrieval-staging", "coding/text"}   # E1
SKIP_DIRS = {".git", "__pycache__", ".DS_Store", "deposit"}
MANIFEST_ONLY_ROOTS = {"corpus", "corpus-removed"}    # E1 — manifests and READMEs only
KEEP_ANYWHERE = {".md", ".py", ".json", ".csv", ".tsv", ".log", ".xlsx"}

def classify(rel):
    parts = rel.split(os.sep)
    if any(p in SKIP_DIRS for p in parts): return None, "skip"
    for d in CAPTURE_DIRS:
        if rel == d or rel.startswith(d + os.sep): return None, "E1 third-party content"
    for d in RAW_PAYLOAD_DIRS:
        if rel.startswith(d + os.sep): return None, "E2 raw retrieval payload"
    if parts[0] in MANIFEST_ONLY_ROOTS:
        if os.path.basename(rel) in ("manifest.json", "README.md"): return rel, "manifest"
        return None, "E1 captured artifact"
    if os.path.splitext(rel)[1].lower() in KEEP_ANYWHERE: return rel, "include"
    return None, "E1 binary/other"

def main():
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(SRC, "deposit")
    if os.path.exists(out): shutil.rmtree(out)
    kept, dropped, bytes_k, bytes_d = [], {}, 0, 0
    for root, dirs, files in os.walk(SRC):
        dirs[:] = [d for d in dirs if d not in SKIP_DIRS]
        for fn in files:
            p = os.path.join(root, fn); rel = os.path.relpath(p, SRC)
            if rel.startswith("deposit" + os.sep) or fn == ".DS_Store": continue
            dest, why = classify(rel)
            sz = os.path.getsize(p)
            if dest is None:
                dropped[why] = dropped.get(why, 0) + 1; bytes_d += sz; continue
            d = os.path.join(out, rel); os.makedirs(os.path.dirname(d), exist_ok=True)
            shutil.copy2(p, d)
            kept.append((rel, sz, hashlib.sha256(open(p, "rb").read()).hexdigest()))
            bytes_k += sz
    kept.sort()
    man = {
        "package": "Software Architecture for AI-Native Enterprise Systems — public-artifact study",
        "built": "2026-09-11",
        "scope_decision": "Deposit the reproducibility evidence and derived research records; "
                          "exclude third-party source-artifact binaries and redundant raw retrieval payloads.",
        "exclusion_principles": {
            "E1": "No redistribution of third-party source artifacts in any form, including extracted full text. "
                  "Corpus manifests record retrieval URL, access date, byte count and SHA-256 for every captured file.",
            "E2": "No redundant raw retrieval payloads where the assembled frozen frames plus the executable "
                  "scripts reproduce corpus construction.",
        },
        "what_the_hashes_support": "Provenance, re-retrieval, and byte-level identity checking WHERE THE SOURCE "
                                   "REMAINS OBTAINABLE. A hash does not guarantee that a future reader can reproduce "
                                   "the corpus: URLs disappear and publishers revise documents. It establishes that "
                                   "an artifact obtained from its legitimate source is, or is not, byte-identical to "
                                   "the one analysed here.",
        "file_count": len(kept), "total_bytes": bytes_k,
        "excluded_file_count": sum(dropped.values()), "excluded_bytes": bytes_d,
        "excluded_by_reason": dropped,
        "files": [{"path": r, "bytes": s, "sha256": h} for r, s, h in kept],
    }
    json.dump(man, open(os.path.join(out, "DEPOSIT_MANIFEST.json"), "w"), indent=1)
    print(f"deposit -> {out}")
    print(f"  included {len(kept):,} files, {bytes_k/1e6:.1f} MB")
    print(f"  excluded {sum(dropped.values()):,} files, {bytes_d/1e6:.1f} MB")
    for k, v in sorted(dropped.items(), key=lambda x: -x[1]): print(f"    {v:>5,}  {k}")

if __name__ == "__main__":
    main()
