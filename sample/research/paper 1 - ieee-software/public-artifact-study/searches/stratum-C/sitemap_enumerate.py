#!/usr/bin/env python3
"""Stratum C — sitemap-based enumeration for SAP, Databricks, Snowflake (v3.3 §6.3).

Sitemaps give a COMPLETE enumeration of a site's published pages, which is what §6.3
requires. Path filters below are declared BEFORE fetching and are recorded; the full
sitemap URL set is saved regardless, so the filter is a recorded view, not a
pre-save selection.
"""
import gzip, json, re, time, hashlib, urllib.request
from pathlib import Path

HERE = Path(__file__).resolve().parent
RAW = HERE / "raw"; RAW.mkdir(exist_ok=True)
UA = {"User-Agent": "Mozilla/5.0 (research; paper1-protocol-v3.3)"}

# Declared before fetching: (source, sitemap URL, path filter for the recorded view)
SOURCES = [
    ("SAP Architecture Center", "https://architecture.learning.sap.com/sitemap.xml", r"/docs/"),
    ("Databricks", "https://www.databricks.com/sitemap.xml", r"/(solutions|glossary|product)/"),
    ("Snowflake", "https://docs.snowflake.com/sitemap.xml", r"/(guides|user-guide)/"),
]

def fetch(url):
    req = urllib.request.Request(url, headers=UA)
    for a in range(4):
        try:
            with urllib.request.urlopen(req, timeout=90) as r:
                b = r.read()
            return gzip.decompress(b) if b[:2] == b"\x1f\x8b" else b
        except Exception:
            if a == 3:
                return None
            time.sleep(6 * (a + 1))

manifest, allrows, failed = [], [], []
for source, sm, filt in SOURCES:
    raw = fetch(sm)
    if raw is None:
        failed.append({"source": source, "url": sm}); print(f"  FAILED {source}"); continue
    key = re.sub(r"[^A-Za-z0-9]+", "_", sm)[:80]
    (RAW / f"{key}.xml.gz").write_bytes(gzip.compress(raw, 9))
    manifest.append({"source": source, "sitemap": sm, "bytes": len(raw),
                     "sha256": hashlib.sha256(raw).hexdigest()})
    # sitemap index -> children
    children = re.findall(rb"<sitemap>.*?<loc>([^<]+)</loc>", raw, re.S)
    docs = [raw] if not children else []
    for c in children:
        cu = c.decode()
        cr = fetch(cu)
        if cr is None:
            failed.append({"source": source, "url": cu}); continue
        ck = re.sub(r"[^A-Za-z0-9]+", "_", cu)[:80]
        (RAW / f"{ck}.xml.gz").write_bytes(gzip.compress(cr, 9))
        manifest.append({"source": source, "sitemap": cu, "bytes": len(cr),
                         "sha256": hashlib.sha256(cr).hexdigest()})
        docs.append(cr)
        time.sleep(0.8)
    urls = []
    for doc in docs:
        for m in re.finditer(rb"<url>\s*<loc>([^<]+)</loc>(?:\s*<lastmod>([^<]*)</lastmod>)?", doc, re.S):
            urls.append({"source": source, "url": m.group(1).decode(),
                         "lastmod": (m.group(2) or b"").decode()})
    seen, uniq = set(), []
    for u in urls:
        if u["url"] not in seen:
            seen.add(u["url"]); uniq.append(u)
    view = [u for u in uniq if re.search(filt, u["url"])]
    print(f"  {source:26s} sitemap URLs={len(uniq):6d}  filtered view={len(view):5d}  ({filt})", flush=True)
    allrows.extend(uniq)
    (HERE / f"stratum-C-{source.split()[0].lower()}-enumeration.json").write_text(json.dumps(uniq, indent=2))
    (HERE / f"stratum-C-{source.split()[0].lower()}-view.json").write_text(json.dumps(view, indent=2))
    time.sleep(1.0)

(HERE / "sitemap_manifest.json").write_text(json.dumps({"sitemaps": manifest, "failed": failed}, indent=2))
print(f"\ntotal sitemap URLs enumerated: {len(allrows)}; failed fetches: {len(failed)}")
