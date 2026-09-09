#!/usr/bin/env python3
"""Stratum B — HTML category enumeration (Protocol v3.3 §6.2).

For registry sources exposing no API, the enumeration is: every item linked from a
DECLARED category page. The category URLs are fixed here BEFORE fetching, and every
page's raw HTML is saved with SHA-256. Link extraction is mechanical; nothing is
selected by judgment.

This is enumeration, not screening. Irrelevant items are retained and removed later
by I1-I7 with a recorded first-failing criterion.
"""
import json, re, time, hashlib, html, urllib.request
from pathlib import Path

HERE = Path(__file__).resolve().parent
RAW = HERE / "raw"; RAW.mkdir(exist_ok=True)
UA = {"User-Agent": "Mozilla/5.0 (research; paper1-protocol-v3.3)"}

# Declared before fetching. (source, category URL, link-path regex)
PAGES = [
    ("NIST CSRC", "https://csrc.nist.gov/publications/search?keywords-lg=artificial+intelligence&ipp=100", r"/pubs/[^\"'#?]+"),
    ("NIST CSRC", "https://csrc.nist.gov/publications/search?keywords-lg=machine+learning&ipp=100", r"/pubs/[^\"'#?]+"),
    ("NIST CSRC", "https://csrc.nist.gov/publications/search?keywords-lg=architecture&ipp=100", r"/pubs/[^\"'#?]+"),
    ("NIST", "https://www.nist.gov/artificial-intelligence", r"/(publications|system|itl)/[^\"'#?]+"),
    ("European Commission", "https://digital-strategy.ec.europa.eu/en/policies/regulatory-framework-ai", r"/en/(library|policies|news)/[^\"'#?]+"),
    ("European Commission", "https://digital-strategy.ec.europa.eu/en/library", r"/en/library/[^\"'#?]+"),
    ("Australia DTA", "https://www.dta.gov.au/help-and-advice/artificial-intelligence", r"/help-and-advice/[^\"'#?]+"),
    ("WHO", "https://www.who.int/publications/i", r"/publications/i/item/[^\"'#?]+"),
    ("Singapore AI Verify", "https://aiverifyfoundation.sg/resources/", r"/(resources|downloads)/[^\"'#?]+"),
]

def fetch(url):
    req = urllib.request.Request(url, headers=UA)
    for a in range(4):
        try:
            with urllib.request.urlopen(req, timeout=60) as r:
                return r.read()
        except Exception as e:
            if a == 3:
                return None
            time.sleep(6 * (a + 1))

manifest, rows, failed = [], [], []
for source, url, pat in PAGES:
    raw = fetch(url)
    if raw is None:
        failed.append({"source": source, "url": url, "reason": "fetch failed after retries"})
        print(f"  FAILED  {source}: {url}", flush=True)
        continue
    key = re.sub(r"[^A-Za-z0-9]+", "_", url)[:90]
    fn = RAW / f"{key}.html"
    fn.write_bytes(raw)
    text = raw.decode("utf-8", "replace")
    base = "/".join(url.split("/")[:3])
    found = set()
    for m in re.finditer(r'href="([^"]+)"[^>]*>(.*?)</a>', text, re.S | re.I):
        href, label = m.group(1), re.sub(r"<[^>]+>", " ", m.group(2))
        if not re.search(pat, href):
            continue
        full = href if href.startswith("http") else base + href
        title = html.unescape(" ".join(label.split()))[:220]
        if title:
            found.add((full, title))
    manifest.append({"source": source, "category_url": url, "pattern": pat,
                     "items_found": len(found), "file": fn.name, "bytes": len(raw),
                     "sha256": hashlib.sha256(raw).hexdigest()})
    for u, t in sorted(found):
        rows.append({"source": source, "category_url": url, "url": u, "title": t})
    print(f"  {source:22s} {len(found):4d} items  <- {url[:62]}", flush=True)
    time.sleep(2.0)

(HERE / "html_manifest.json").write_text(json.dumps(
    {"pages": manifest, "failed": failed}, indent=2))
seen, uniq = set(), []
for r in rows:
    if r["url"] not in seen:
        seen.add(r["url"]); uniq.append(r)
(HERE / "stratum-B-html-enumeration.json").write_text(json.dumps(uniq, indent=2))
print(f"\nunique items: {len(uniq)} across {len(manifest)} category pages; failed pages: {len(failed)}")
