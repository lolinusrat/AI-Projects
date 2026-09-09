#!/usr/bin/env python3
"""Stratum C — Google Cloud Architecture Center enumeration (Protocol v3.2 §6.3).

Google Cloud exposes no category API and no devsite TOC for /architecture/, so the
sitemap index is the complete enumeration route: all 180 child sitemaps are fetched
and every URL under /architecture/ retained with its lastmod date.
Complete enumeration, not a relevance search. No eligibility screening here.
"""
import gzip, json, re, time, hashlib, urllib.request
from pathlib import Path

HERE = Path(__file__).resolve().parent
RAW = HERE / "raw"; RAW.mkdir(exist_ok=True)
INDEX = "https://cloud.google.com/sitemap.xml"
UA = {"User-Agent": "Mozilla/5.0 (research; paper1)"}

def fetch(url):
    req = urllib.request.Request(url, headers=UA)
    for a in range(4):
        try:
            with urllib.request.urlopen(req, timeout=60) as r:
                return r.read()
        except Exception:
            if a == 3:
                return None
            time.sleep(6 * (a + 1))

idx = fetch(INDEX)
(RAW / "gcp_sitemap_index.xml").write_bytes(idx)
children = re.findall(rb"<loc>([^<]+)</loc>", idx)
print(f"child sitemaps: {len(children)}")

manifest, rows, failed = [], [], []
for n, c in enumerate(children):
    url = c.decode()
    raw = fetch(url)
    if raw is None:
        failed.append(url); print(f"  [{n+1}/{len(children)}] FAILED {url}", flush=True); continue
    name = url.rsplit("/", 1)[-1]
    (RAW / (name + ".gz")).write_bytes(gzip.compress(raw, 9))
    hits = 0
    for m in re.finditer(rb"<url>\s*<loc>([^<]+)</loc>(?:\s*<lastmod>([^<]*)</lastmod>)?", raw):
        u = m.group(1).decode()
        if "/architecture/" in u:
            rows.append({"source": "Google Cloud Architecture Center", "url": u,
                         "lastmod": (m.group(2) or b"").decode(), "sitemap": name})
            hits += 1
    manifest.append({"sitemap": name, "url": url, "bytes": len(raw),
                     "architecture_urls": hits,
                     "sha256": hashlib.sha256(raw).hexdigest()})
    if (n + 1) % 30 == 0:
        print(f"  [{n+1}/{len(children)}] architecture URLs so far: {len(rows)}", flush=True)
    time.sleep(0.8)

(HERE / "gcp_manifest.json").write_text(json.dumps(
    {"index": INDEX, "children": len(children), "failed": failed, "sitemaps": manifest}, indent=2))
seen, uniq = set(), []
for r in rows:
    if r["url"] not in seen:
        seen.add(r["url"]); uniq.append(r)
(HERE / "stratum-C-gcp-enumeration.json").write_text(json.dumps(uniq, indent=2))

KEY = ("/ai", "ai-", "-ai", "machine-learning", "ml-", "-ml", "genai", "generative",
       "llm", "agent", "vertex", "gemini")
ai = [r for r in uniq if any(k in r["url"].lower() for k in KEY)]
(HERE / "stratum-C-gcp-ai-view.json").write_text(json.dumps(ai, indent=2))
print(f"\nunique /architecture/ URLs: {len(uniq)}; AI view: {len(ai)}; failed sitemaps: {len(failed)}")
