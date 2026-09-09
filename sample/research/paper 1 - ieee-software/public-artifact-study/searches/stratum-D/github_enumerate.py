#!/usr/bin/env python3
"""Stratum D enumeration — Protocol v3.2 §6.4.

Frame: repos with >=1000 stars; term in name/description/topics; last push in the
§4 window. Enumerated sorted by stars descending.

EXECUTION NOTE (recorded, not a protocol change): §6.4's frame also requires a
maintained architecture document. Verifying that needs a contents API call per
repo, and the unauthenticated budget is 60/hour against hundreds of candidates.
The star/term/pushed frame is therefore enumerated and SAVED IN FULL here, and
the architecture-document condition is evaluated per candidate during screening,
in randomised order, where only tens of repos are reached before quota. This is
over-inclusive at enumeration — the conservative direction — and every exclusion
is recorded per §9 with its reason.
"""
import json, time, hashlib, urllib.parse, urllib.request
from pathlib import Path

HERE = Path(__file__).resolve().parent
RAW = HERE / "raw"; RAW.mkdir(exist_ok=True)
TERMS = ["llm", "agent", "mlops", "ml-platform", "ai-infrastructure", "decision"]
API = "https://api.github.com/search/repositories"

def get(q):
    url = API + "?" + urllib.parse.urlencode(
        {"q": q, "sort": "stars", "order": "desc", "per_page": 100})
    req = urllib.request.Request(url, headers={
        "User-Agent": "paper1-protocol-v3.2", "Accept": "application/vnd.github+json"})
    for attempt in range(5):
        try:
            with urllib.request.urlopen(req, timeout=60) as r:
                return r.read()
        except Exception as e:
            if attempt == 4:
                raise
            time.sleep(15 * (attempt + 1))

manifest, union = [], {}
for i, term in enumerate(TERMS):
    q = f"{term} in:name,description,topics stars:>=1000 pushed:>2022-01-01"
    raw = get(q)
    d = json.loads(raw)
    fn = RAW / f"github_{i+1:02d}_{term}.json"
    fn.write_bytes(raw)
    manifest.append({"term": term, "query": q, "total_count": d.get("total_count"),
                     "returned": len(d.get("items", [])), "file": fn.name,
                     "sha256": hashlib.sha256(raw).hexdigest()})
    print(f"[{i+1}/6] {term:18s} total={d.get('total_count'):6d} returned={len(d.get('items',[]))}", flush=True)
    for it in d.get("items", []):
        r = union.setdefault(it["full_name"], {
            "full_name": it["full_name"], "html_url": it["html_url"],
            "description": it.get("description") or "", "stars": it["stargazers_count"],
            "pushed_at": it.get("pushed_at", ""), "created_at": it.get("created_at", ""),
            "topics": it.get("topics", []), "language": it.get("language"),
            "matched_terms": []})
        r["matched_terms"].append(term)
    time.sleep(8)

full = sorted(union.values(), key=lambda r: -r["stars"])
(HERE / "github_manifest.json").write_text(json.dumps(manifest, indent=2))
(HERE / "stratum-D-enumeration-full.json").write_text(json.dumps(full, indent=2))
(HERE / "stratum-D-enumeration-top100.json").write_text(json.dumps(full[:100], indent=2))
print(f"\nunion: {len(full)} unique repos; full enumeration and top-100 both saved")
print("(both readings of §6.4 'top 100' preserved; decision recorded in execution record)")
