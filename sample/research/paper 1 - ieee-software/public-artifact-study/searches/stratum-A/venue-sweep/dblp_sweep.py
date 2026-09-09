#!/usr/bin/env python3
"""Stratum A venue sweep via DBLP — Protocol v3 §6.1 as amended by A-5.

Full table-of-contents enumeration, 2022-2026, for the nine venues §6.1 names.
DBLP carries titles without abstracts; abstract retrieval for titles that cannot
be excluded on their face happens at screening, per A-5, not here.
Saves every raw API response before any screening.
"""
import json, time, hashlib, sys, urllib.parse, urllib.request
from pathlib import Path

# Wall-clock budget so the sweep can run in safe foreground chunks and resume.
# Run 1 (6 Sep 2026) was launched detached and could not be supervised; a
# liveness check misreported it as dead, a second concurrent process was
# started, and both were killed. Page contiguity was verified intact before
# resuming. Recorded in the execution record.
BUDGET = float(sys.argv[sys.argv.index("--budget") + 1]) if "--budget" in sys.argv else 1e9
START = time.time()

HERE = Path(__file__).resolve().parent
RAW = HERE / "raw"; RAW.mkdir(exist_ok=True)
API = "https://dblp.org/search/publ/api"

VENUES = [
    ("ICSA",     "conf/icsa"),
    ("ECSA",     "conf/ecsa"),
    ("CAIN",     "conf/cain"),
    ("ICSE",     "conf/icse"),
    ("FSE",      "conf/sigsoft"),
    ("JSS",      "journals/jss"),
    ("IST",      "journals/infsof"),
    ("IEEE Sw",  "journals/software"),
    ("TSE",      "journals/tse"),
    # Added 7 Sep 2026: §6.1 commits to "ICSE (main + SEIP)". The conf/icse stream
    # was verified NOT to contain SEIP (zero 10.1109/ICSE-SEIP DOIs across the
    # complete 7,894-record enumeration), and DBLP exposes SEIP as a separate
    # stream. Completing an already-frozen source specification, not broadening it.
    ("ICSE-SEIP", "conf/icse-seip"),
]
YEARS = range(2022, 2027)

def get(stream, f, h=1000):
    url = API + "?" + urllib.parse.urlencode(
        {"q": f"stream:streams/{stream}:", "h": h, "f": f, "format": "json"})
    req = urllib.request.Request(url, headers={"User-Agent": "paper1-protocol-v3 venue sweep"})
    for attempt in range(10):
        try:
            with urllib.request.urlopen(req, timeout=90) as r:
                return r.read()
        except Exception:
            if attempt == 5:
                raise
            time.sleep(20 * (attempt + 1))

def resume_offset(label):
    """Pages already saved by an earlier run are kept; enumeration resumes after them.
    Run 1 (6 Sep 2026) was killed mid-ICSE at offset 4800 having completed ICSA,
    ECSA and CAIN. Contiguity of every saved page was verified before resuming."""
    import re
    pages = []
    for fn in RAW.glob(f"dblp_{label.replace(' ', '')}_*.json"):
        m = re.match(r".*_(\d+)\.json$", fn.name)
        if m:
            pages.append((int(m.group(1)), fn))
    consumed = 0
    for off, fn in sorted(pages):
        if off != consumed:
            raise SystemExit(f"non-contiguous saved pages for {label} at offset {off}")
        d = json.loads(fn.read_bytes())
        consumed += len(d.get("result", {}).get("hits", {}).get("hit", []) or [])
    return consumed

manifest, rows = [], []
for label, stream in VENUES:
    f, total = resume_offset(label), None
    if f:
        probe = json.loads(get(stream, 0, 1))
        known = int(probe["result"]["hits"].get("@total", 0))
        if f >= known:
            print(f"{label:8s} already complete at {f}/{known} — skipped", flush=True)
            time.sleep(4.5)
            continue
        print(f"{label:8s} resuming at offset {f}/{known}", flush=True)
        time.sleep(4.5)
    while True:
        raw = get(stream, f)
        d = json.loads(raw)
        hits = d["result"]["hits"]
        if total is None:
            total = int(hits.get("@total", 0))
            print(f"{label:8s} {stream:20s} total={total}", flush=True)
        fn = RAW / f"dblp_{label.replace(' ', '')}_{f:05d}.json"
        fn.write_bytes(raw)
        got = hits.get("hit", []) or []
        manifest.append({"venue": label, "stream": stream, "offset": f, "total": total,
                         "returned": len(got), "file": fn.name,
                         "sha256": hashlib.sha256(raw).hexdigest()})
        for h in got:
            i = h.get("info", {})
            try:
                yr = int(i.get("year", 0))
            except ValueError:
                yr = 0
            if yr in YEARS:
                rows.append({
                    "venue_label": label, "dblp_key": i.get("key", ""),
                    "title": " ".join((i.get("title") or "").split()),
                    "year": yr, "venue": i.get("venue", ""),
                    "type": i.get("type", ""), "doi": (i.get("doi") or "").lower(),
                    "ee": i.get("ee", ""), "url": i.get("url", ""),
                })
        f += len(got)
        if not got or f >= total or f >= 10000:
            break
        if time.time() - START > BUDGET:
            print(f"  [budget reached; {label} at offset {f}/{total} — resume to continue]",
                  flush=True)
            raise SystemExit(3)
        time.sleep(8.0)
    time.sleep(8.0)

(HERE / "dblp_manifest_run2.json").write_text(json.dumps(manifest, indent=2))

# Rebuild candidates from EVERY saved raw page (run 1 + run 2), so an interrupted
# and resumed enumeration yields the same candidate list as an uninterrupted one.
rows = []
for fn in sorted(RAW.glob("dblp_*.json")):
    d = json.loads(fn.read_bytes())
    for h in d.get("result", {}).get("hits", {}).get("hit", []) or []:
        i = h.get("info", {})
        try:
            yr = int(i.get("year", 0))
        except (TypeError, ValueError):
            yr = 0
        if yr not in YEARS:
            continue
        au = (i.get("authors") or {}).get("author") or []
        if isinstance(au, dict):
            au = [au]
        rows.append({
            "venue_label": fn.name.split("_")[1],
            "dblp_key": i.get("key", ""),
            "title": " ".join((i.get("title") or "").split()),
            "year": yr, "venue": i.get("venue", ""),
            "type": i.get("type", ""), "doi": (i.get("doi") or "").lower(),
            "ee": i.get("ee", ""), "url": i.get("url", ""),
        })

(HERE / "dblp_candidates.json").write_text(json.dumps(rows, indent=2))
import collections
c = collections.Counter(r["venue_label"] for r in rows)
print("\n2022-2026 records by venue:", dict(c))
print("total in window:", len(rows))
print("raw pages on disk:", len(list(RAW.glob("dblp_*.json"))))
