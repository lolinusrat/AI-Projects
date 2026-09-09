#!/usr/bin/env python3
"""Stratum B — UK Government enumeration (Protocol v3.3 §6.2).

§6.2 registry names "UK Government (GDS/CDDO, Algorithmic Transparency Recording
Standard, NHS England)". Enumerated by ORGANISATION, which is a complete
enumeration of that body's published output. The GOV.UK `q=` parameter is
relevance-ranked and is deliberately NOT used as a frame — the same reason
Crossref was rejected in A-6 and Microsoft Learn's generic search in Stratum C.

Enumeration only; no eligibility screening here.
"""
import json, time, hashlib, urllib.parse, urllib.request
from pathlib import Path

HERE = Path(__file__).resolve().parent
RAW = HERE / "raw"; RAW.mkdir(exist_ok=True)
API = "https://www.gov.uk/api/search.json"

ORGS = [
    "central-digital-and-data-office",
    "government-digital-service",
    "department-for-science-innovation-and-technology",
    "ai-safety-institute",
    "nhs-england",
]
FIELDS = ["title", "link", "description", "public_timestamp", "format",
          "organisations", "content_store_document_type"]

def get(org, start, count=100):
    qs = [("filter_organisations", org), ("start", start), ("count", count),
          ("order", "-public_timestamp")] + [("fields", f) for f in FIELDS]
    req = urllib.request.Request(API + "?" + urllib.parse.urlencode(qs),
                                 headers={"User-Agent": "paper1-protocol-v3.3"})
    for a in range(5):
        try:
            with urllib.request.urlopen(req, timeout=60) as r:
                return r.read()
        except Exception:
            if a == 4:
                raise
            time.sleep(6 * (a + 1))

manifest, rows = [], []
for org in ORGS:
    start, total = 0, None
    while True:
        raw = get(org, start)
        d = json.loads(raw)
        if total is None:
            total = d.get("total", 0)
            print(f"{org:52s} total={total}", flush=True)
            if total == 0:
                break
        res = d.get("results", [])
        fn = RAW / f"govuk_{org}_{start:05d}.json"
        fn.write_bytes(raw)
        manifest.append({"source": "GOV.UK", "organisation": org, "start": start,
                         "returned": len(res), "total": total, "file": fn.name,
                         "sha256": hashlib.sha256(raw).hexdigest()})
        for r in res:
            rows.append({
                "source": "GOV.UK", "organisation": org,
                "title": r.get("title", ""),
                "url": "https://www.gov.uk" + (r.get("link") or ""),
                "description": r.get("description", ""),
                "published": r.get("public_timestamp", ""),
                "format": r.get("format", ""),
                "doc_type": r.get("content_store_document_type", ""),
            })
        start += len(res)
        if not res or start >= total or start >= 5000:
            break
        time.sleep(1.0)
    time.sleep(1.0)

(HERE / "govuk_manifest.json").write_text(json.dumps(manifest, indent=2))
(HERE / "stratum-B-govuk-enumeration.json").write_text(json.dumps(rows, indent=2))
inwin = [r for r in rows if r["published"][:4].isdigit() and 2022 <= int(r["published"][:4]) <= 2026]
(HERE / "stratum-B-govuk-inwindow-view.json").write_text(json.dumps(inwin, indent=2))
print(f"\nsaved {len(rows)} records; in §4 window: {len(inwin)} (view only, full set preserved)")
