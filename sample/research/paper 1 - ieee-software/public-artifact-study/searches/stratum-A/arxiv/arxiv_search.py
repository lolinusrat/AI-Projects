#!/usr/bin/env python3
"""Stratum A / arXiv search — Protocol v2 §6.1.

Faithful translation of the §6.1 Scopus query into arXiv API syntax.
TITLE-ABS-KEY becomes (ti: OR abs:) since arXiv exposes no keyword field.
Runs once. Saves every raw API response before any screening.
"""
import time, urllib.parse, urllib.request, hashlib, json, sys
from pathlib import Path
from xml.etree import ElementTree as ET

HERE = Path(__file__).resolve().parent
RAW = HERE / "raw"; RAW.mkdir(exist_ok=True)
API = "https://export.arxiv.org/api/query"
NS = {"a": "http://www.w3.org/2005/Atom", "o": "http://a9.com/-/spec/opensearch/1.1/"}

ARCH = ["software architecture", "reference architecture", "architecture description",
        "architectural view", "architecture framework", "architectural design"]
AI = ["artificial intelligence", "machine learning", "deep learning",
      "large language model", "LLM", "foundation model", "agentic", "AI agent",
      "multi-agent", "decision support", "ML-enabled", "AI-enabled"]
DATE = "submittedDate:[202201010000 TO 202608312359]"
CATS = "(cat:cs.SE OR cat:cs.AI)"

def block(terms):
    return "(" + " OR ".join(f'ti:"{t}" OR abs:"{t}"' for t in terms) + ")"

def query_for(arch_term):
    return f'{block([arch_term])} AND {block(AI)} AND {CATS} AND {DATE}'

def fetch(q, start, n=100):
    url = API + "?" + urllib.parse.urlencode(
        {"search_query": q, "start": start, "max_results": n,
         "sortBy": "submittedDate", "sortOrder": "ascending"})
    req = urllib.request.Request(url, headers={"User-Agent": "paper1-protocol-v2-search"})
    with urllib.request.urlopen(req, timeout=90) as r:
        return r.read()

def parse(xml):
    root = ET.fromstring(xml)
    total = int(root.findtext("o:totalResults", "0", NS))
    out = []
    for e in root.findall("a:entry", NS):
        aid = e.findtext("a:id", "", NS)
        out.append({
            "arxiv_id": aid.rsplit("/", 1)[-1],
            "url": aid,
            "title": " ".join((e.findtext("a:title", "", NS) or "").split()),
            "published": e.findtext("a:published", "", NS),
            "updated": e.findtext("a:updated", "", NS),
            "categories": ";".join(c.get("term") for c in e.findall("a:category", NS)),
            "doi": e.findtext("a:doi", "", NS) or "",
            "summary": " ".join((e.findtext("a:summary", "", NS) or "").split()),
        })
    return total, out

def main():
    probe = "--probe" in sys.argv
    manifest, union = [], {}
    for i, term in enumerate(ARCH):
        q = query_for(term)
        start, total, got = 0, None, 0
        while True:
            xml = fetch(q, start, 1 if probe else 100)
            t, rows = parse(xml)
            if total is None:
                total = t
                print(f"[{i+1}/6] {term!r}: totalResults={total}", flush=True)
                if probe:
                    manifest.append({"arch_term": term, "query": q, "total": total})
                    break
            f = RAW / f"arxiv_{i+1:02d}_{term.replace(' ', '-')}_start{start:04d}.xml"
            f.write_bytes(xml)
            manifest.append({"arch_term": term, "query": q, "start": start,
                             "total": total, "returned": len(rows), "file": f.name,
                             "sha256": hashlib.sha256(xml).hexdigest()})
            for r in rows:
                union.setdefault(r["arxiv_id"], dict(r, matched_terms=[]))
                union[r["arxiv_id"]]["matched_terms"].append(term)
            got += len(rows); start += len(rows)
            if not rows or start >= total:
                break
            time.sleep(3.5)
        time.sleep(3.5)
    name = "probe" if probe else "arxiv_candidates"
    (HERE / f"{name}_manifest.json").write_text(json.dumps(manifest, indent=2))
    if not probe:
        (HERE / "arxiv_candidates.json").write_text(
            json.dumps(sorted(union.values(), key=lambda r: r["arxiv_id"]), indent=2))
        print(f"\nunion: {len(union)} unique candidates")

main()
