#!/usr/bin/env python3
"""Stratum A / OpenAlex search — Protocol v3 §6.1 as amended by A-5.

Faithful translation of the §6.1 Scopus query into OpenAlex syntax.
TITLE-ABS-KEY -> title_and_abstract.search (OpenAlex exposes no keyword field).
DOCTYPE cp OR ar -> type:article (OpenAlex classes conference papers as `article`;
mapping decision recorded in the manifest).
Runs once. Saves every raw API response before any screening.
"""
import json, time, hashlib, urllib.parse, urllib.request, sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
RAW = HERE / "raw"; RAW.mkdir(exist_ok=True)
API = "https://api.openalex.org/works"
MAILTO = "lolinusrat@gmail.com"

ARCH = ["software architecture", "reference architecture", "architecture description",
        "architectural view", "architecture framework", "architectural design"]
AI = ["artificial intelligence", "machine learning", "deep learning",
      "large language model", "LLM", "foundation model", "agentic", "AI agent",
      "multi-agent", "decision support", "ML-enabled", "AI-enabled"]

SEARCH = ("(" + " OR ".join(f'"{t}"' for t in ARCH) + ")"
          " AND "
          "(" + " OR ".join(f'"{t}"' for t in AI) + ")")
FILTER = (f"title_and_abstract.search:{SEARCH},type:article,"
          "from_publication_date:2022-01-01,to_publication_date:2026-08-31")

def get(cursor="*", per_page=200):
    url = API + "?" + urllib.parse.urlencode(
        {"filter": FILTER, "per_page": per_page, "cursor": cursor, "mailto": MAILTO})
    req = urllib.request.Request(url, headers={"User-Agent": f"paper1-protocol-v3 ({MAILTO})"})
    for attempt in range(5):
        try:
            with urllib.request.urlopen(req, timeout=90) as r:
                return r.read()
        except Exception as e:
            if attempt == 4:
                raise
            time.sleep(6 * (attempt + 1))

def inv_to_abstract(inv):
    if not inv:
        return ""
    pos = {}
    for w, idxs in inv.items():
        for i in idxs:
            pos[i] = w
    return " ".join(pos[i] for i in sorted(pos))

def main():
    probe = "--probe" in sys.argv
    raw = get("*", 1 if probe else 200)
    d = json.loads(raw)
    total = d["meta"]["count"]
    print(f"totalResults = {total}", flush=True)
    if probe:
        print("search string:\n  " + SEARCH[:300])
        return
    manifest, rows, cursor, page = [], [], "*", 0
    while True:
        if page:
            raw = get(cursor, 200)
            d = json.loads(raw)
        f = RAW / f"openalex_page{page:03d}.json"
        f.write_bytes(raw)
        manifest.append({"page": page, "cursor": cursor, "returned": len(d["results"]),
                         "total": total, "file": f.name,
                         "sha256": hashlib.sha256(raw).hexdigest()})
        for w in d["results"]:
            pl = (w.get("primary_location") or {})
            src = (pl.get("source") or {})
            rows.append({
                "openalex_id": w["id"].rsplit("/", 1)[-1],
                "doi": (w.get("doi") or "").replace("https://doi.org/", ""),
                "title": w.get("title") or "",
                "year": w.get("publication_year"),
                "date": w.get("publication_date"),
                "type": w.get("type"),
                "venue": src.get("display_name") or "",
                "venue_type": src.get("type") or "",
                "is_oa": w.get("open_access", {}).get("is_oa"),
                "abstract": inv_to_abstract(w.get("abstract_inverted_index")),
            })
        cursor = d["meta"].get("next_cursor")
        page += 1
        print(f"  page {page}: {len(rows)}/{total}", flush=True)
        if not cursor or not d["results"]:
            break
        time.sleep(1.2)
    (HERE / "openalex_manifest.json").write_text(json.dumps(
        {"filter": FILTER, "search": SEARCH, "total": total,
         "doctype_mapping": "Scopus DOCTYPE cp|ar -> OpenAlex type:article "
                            "(OpenAlex classes conference papers as 'article'); "
                            "type:preprint excluded, arXiv covered by its own §6.1 search",
         "pages": manifest}, indent=2))
    (HERE / "openalex_candidates.json").write_text(json.dumps(rows, indent=2))
    print(f"\nsaved {len(rows)} records")

main()
