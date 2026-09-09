#!/usr/bin/env python3
"""Stratum C — Microsoft Azure Architecture Center enumeration (Protocol v3.2 §6.3).

§6.3: "Enumerate every entry in the provider's AI/ML/agentic architecture category
published or updated in the §4 window; save the enumeration; apply §7; randomise."

Uses the Architecture Center's CATEGORY BROWSE endpoint, which returns the complete
set. The generic Microsoft Learn search API is deliberately NOT used: it is
relevance-ranked (151,076 hits for "AI architecture") and would repeat the A-6
Crossref defect of presenting an ordering as a set.

Enumeration only. No eligibility screening here.
"""
import json, time, hashlib, urllib.parse, urllib.request
from pathlib import Path

HERE = Path(__file__).resolve().parent
RAW = HERE / "raw"; RAW.mkdir(exist_ok=True)
API = "https://learn.microsoft.com/api/contentbrowser/search/architectures"

def get(skip, top=30):
    url = API + "?" + urllib.parse.urlencode(
        {"locale": "en-us", "$top": top, "$skip": skip})
    req = urllib.request.Request(url, headers={"User-Agent": "paper1-protocol-v3.2"})
    for a in range(5):
        try:
            with urllib.request.urlopen(req, timeout=60) as r:
                return r.read()
        except Exception:
            if a == 4:
                raise
            time.sleep(8 * (a + 1))

manifest, rows, skip, total = [], [], 0, None
while True:
    raw = get(skip, 30)
    d = json.loads(raw)
    if total is None:
        total = d.get("count", 0)
        print(f"Azure Architecture Center: {total} entries in the architecture category")
    fn = RAW / f"azure_arch_{skip:05d}.json"
    fn.write_bytes(raw)
    got = d.get("results", [])
    manifest.append({"source": "Microsoft Azure Architecture Center", "endpoint": API,
                     "skip": skip, "returned": len(got), "count": total,
                     "file": fn.name, "sha256": hashlib.sha256(raw).hexdigest()})
    for r in got:
        rows.append({
            "source": "Microsoft Azure Architecture Center",
            "title": r.get("title", ""),
            "url": "https://learn.microsoft.com" + (r.get("url") or ""),
            "summary": r.get("summary", ""),
            "last_modified": r.get("last_modified") or "",
            "categories": r.get("azure_categories") or [],
            "products": r.get("products") or [],
            "content_type": r.get("content_type", ""),
        })
    skip += len(got)
    print(f"  {skip}/{total}", flush=True)
    if not got or skip >= total:
        break
    time.sleep(1.5)

(HERE / "azure_manifest.json").write_text(json.dumps(manifest, indent=2))
(HERE / "stratum-C-azure-enumeration.json").write_text(json.dumps(rows, indent=2))

# AI-relevant subset is a RECORDED VIEW of the saved enumeration, not a filter applied
# before saving. The full enumeration above is what §6 requires be preserved.
AI = ("ai-machine-learning", "ai", "machine-learning", "cognitive", "openai", "agent")
ai_rows = [r for r in rows
           if any(c in AI for c in r["categories"])
           or any("ai" == p or "openai" in p or "machine-learning" in p for p in r["products"])]
(HERE / "stratum-C-azure-ai-view.json").write_text(json.dumps(ai_rows, indent=2))
print(f"\nsaved {len(rows)} entries; AI-category view: {len(ai_rows)} (view only, full set preserved)")
