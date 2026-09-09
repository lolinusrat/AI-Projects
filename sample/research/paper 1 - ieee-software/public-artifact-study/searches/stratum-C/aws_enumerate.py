#!/usr/bin/env python3
"""Stratum C — AWS Architecture Center enumeration (Protocol v3.2 §6.3).

Uses the directory the aws.amazon.com/architecture/ page itself drives
(alias#architecture-center-interactive-cards), restricted to en_US per §7 I6.
Complete category enumeration, not a relevance search.
Enumeration only; no eligibility screening here.
"""
import json, time, hashlib, urllib.parse, urllib.request
from pathlib import Path

HERE = Path(__file__).resolve().parent
RAW = HERE / "raw"; RAW.mkdir(exist_ok=True)
BASE = "https://aws.amazon.com/api/dirs/items/search"
ALIAS = "alias#architecture-center-interactive-cards"

def get(page, size=200):
    url = BASE + "?" + urllib.parse.urlencode(
        {"item.directoryId": ALIAS, "item.locale": "en_US", "size": size, "page": page})
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0 (research; paper1)"})
    for a in range(5):
        try:
            with urllib.request.urlopen(req, timeout=60) as r:
                return r.read()
        except Exception:
            if a == 4:
                raise
            time.sleep(8 * (a + 1))

manifest, rows, page, total = [], [], 0, None
while True:
    raw = get(page)
    d = json.loads(raw)
    if total is None:
        total = d["metadata"]["totalHits"]
        print(f"AWS Architecture Center (en_US): {total} entries")
    items = d.get("items", [])
    fn = RAW / f"aws_arch_p{page:03d}.json"
    fn.write_bytes(raw)
    manifest.append({"source": "AWS Architecture Center", "directory": ALIAS, "page": page,
                     "returned": len(items), "totalHits": total, "file": fn.name,
                     "sha256": hashlib.sha256(raw).hexdigest()})
    for it in items:
        i = it.get("item", {}); af = i.get("additionalFields", {})
        rows.append({
            "source": "AWS Architecture Center",
            "title": af.get("title") or af.get("heading") or "",
            "url": af.get("primaryCTALink") or af.get("ctaLink") or "",
            "summary": (af.get("body") or "")[:600],
            "date": af.get("date") or "",
            "published": af.get("publishedDate") or "",
            "created": i.get("dateCreated") or "",
            "tags": [t.get("name") for t in (it.get("tags") or [])],
        })
    page += 1
    print(f"  {len(rows)}/{total}", flush=True)
    if not items or len(rows) >= total:
        break
    time.sleep(1.5)

(HERE / "aws_manifest.json").write_text(json.dumps(manifest, indent=2))
(HERE / "stratum-C-aws-enumeration.json").write_text(json.dumps(rows, indent=2))

# Recorded VIEW over the saved enumeration, not a filter applied before saving.
KEY = ("ai", "ml", "machine-learning", "generative", "genai", "bedrock", "sagemaker",
       "agent", "llm", "foundation-model")
def is_ai(r):
    blob = " ".join(r["tags"]).lower() + " " + r["title"].lower() + " " + r["summary"].lower()
    return any(k in blob for k in KEY)
ai_rows = [r for r in rows if is_ai(r)]
(HERE / "stratum-C-aws-ai-view.json").write_text(json.dumps(ai_rows, indent=2))
print(f"\nsaved {len(rows)} entries; AI view: {len(ai_rows)} (view only, full set preserved)")
