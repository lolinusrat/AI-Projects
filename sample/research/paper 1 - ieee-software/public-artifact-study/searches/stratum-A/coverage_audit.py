#!/usr/bin/env python3
"""Coverage audit — Protocol v3.1 §6.7 (added by Amendment A-6).

Reference set: the DBLP venue sweep, in-window, records carrying a DOI.
Two figures, reported separately:
  1. INDEXING COVERAGE   — proportion of reference DOIs OpenAlex indexes at all.
  2. QUERY RECALL        — of those, the proportion the frozen §6.1 OpenAlex query returned.

Interpretation rule (§6.7), enforced in the output wording:
  bibliographic overlap ONLY. Reference-set-only records are NOT screened for §7
  eligibility, so the difference is NEVER "eligible architectures missed".
"""
import gzip, glob, json, re, time, hashlib, urllib.parse, urllib.request
from pathlib import Path

HERE = Path(__file__).resolve().parent
RAW = HERE / "audit-raw"; RAW.mkdir(exist_ok=True)
MAILTO = "lolinusrat@gmail.com"
WINDOW = (2022, 2026)

def norm_doi(d):
    d = (d or "").strip().lower()
    d = re.sub(r"^https?://(dx\.)?doi\.org/", "", d)
    return re.sub(r"^doi:", "", d).strip()

# reference set: DBLP sweep, in-window, with DOI
ref = {}
for f in sorted(glob.glob(str(HERE / "venue-sweep/raw/*.json"))):
    for h in json.load(open(f)).get("result", {}).get("hits", {}).get("hit", []) or []:
        i = h.get("info", {})
        try:
            yr = int(i.get("year", 0))
        except (TypeError, ValueError):
            yr = 0
        d = norm_doi(i.get("doi"))
        if d and WINDOW[0] <= yr <= WINDOW[1]:
            ref[d] = {"doi": d, "year": yr, "venue": i.get("venue", ""),
                      "title": " ".join((i.get("title") or "").split())}
print(f"(a) unique in-window reference records with DOI: {len(ref)}")

# frame DOIs from the frozen OpenAlex query result
frame_dois = set()
for f in sorted(glob.glob(str(HERE / "openalex/raw/*.json.gz"))):
    for w in json.loads(gzip.open(f).read()).get("results", []):
        d = norm_doi(w.get("doi"))
        if d:
            frame_dois.add(d)
print(f"    OpenAlex frame DOIs: {len(frame_dois)}")

# figure 1 — indexing coverage, batched DOI lookups (50 per request)
dois = sorted(ref)
indexed, page = set(), 0
for k in range(0, len(dois), 50):
    batch = dois[k:k + 50]
    url = "https://api.openalex.org/works?" + urllib.parse.urlencode(
        {"filter": "doi:" + "|".join(batch), "per_page": 50, "mailto": MAILTO})
    req = urllib.request.Request(url, headers={"User-Agent": f"paper1-audit ({MAILTO})"})
    for attempt in range(5):
        try:
            with urllib.request.urlopen(req, timeout=90) as r:
                raw = r.read()
            break
        except Exception:
            if attempt == 4:
                raise
            time.sleep(6 * (attempt + 1))
    fn = RAW / f"audit_page{page:04d}.json"
    fn.write_bytes(raw)
    for w in json.loads(raw).get("results", []):
        d = norm_doi(w.get("doi"))
        if d:
            indexed.add(d)
    page += 1
    if page % 10 == 0:
        print(f"    ...{k + len(batch)}/{len(dois)} looked up", flush=True)
    time.sleep(1.0)

a = len(ref)
indexed_n = len(indexed & set(dois))
recalled_n = len(indexed & frame_dois)
b = len(set(dois) & frame_dois)
c = a - b

res = {
    "reference_set": "DBLP venue sweep, in-window, records carrying a DOI",
    "a_unique_reference_records": a,
    "b_present_in_openalex_frame": b,
    "c_reference_set_only": c,
    "figure_1_indexing_coverage": {
        "indexed_by_openalex": indexed_n, "of": a,
        "pct": round(100.0 * indexed_n / a, 2) if a else None,
        "means": "property of the OpenAlex index",
    },
    "figure_2_query_recall_within_index": {
        "returned_by_frozen_query": recalled_n, "of_indexed": indexed_n,
        "pct": round(100.0 * recalled_n / indexed_n, 2) if indexed_n else None,
        "means": "property of the frozen §6.1 query, not of OpenAlex",
    },
    "interpretation_rule": (
        "Bibliographic overlap only. Reference-set-only records were NOT screened "
        "for §7 eligibility. PERMITTED: 'N bibliographic records in the audit "
        "reference set were not represented in the OpenAlex frame.' FORBIDDEN: "
        "'OpenAlex missed N relevant architecture papers.'"),
    "does_not_answer": (
        "Coverage relative to Scopus, IEEE Xplore or the ACM Digital Library. Those "
        "were inaccessible; the difference cannot be quantified from this study."),
}
p = HERE / "coverage-audit-results.json"
p.write_text(json.dumps(res, indent=2))
print(json.dumps(res, indent=2))
print("\nresults sha256:", hashlib.sha256(p.read_bytes()).hexdigest())
