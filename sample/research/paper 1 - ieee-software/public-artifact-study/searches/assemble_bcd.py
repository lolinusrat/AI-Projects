#!/usr/bin/env python3
"""Frames for Strata B, C and D — Protocol v3.3 §6, §8.

Identity for these strata is the URL (they carry no DOIs). Normalisation: scheme
and host lowercased, trailing slash and fragment stripped, tracking query dropped.

DATE HANDLING, recorded: entries whose source supplies no date are RETAINED in the
frame and their §4 eligibility is decided at screening under I5. This follows the
A-8 principle that uncertainty resolves to retention rather than exclusion — the
frame must not silently drop a candidate that might be in window.

Randomisation uses the frozen seed 20260906 over a stable total order.
"""
import json, re, random, hashlib
from pathlib import Path

HERE = Path(__file__).resolve().parent
SEED = 20260906

STRATA = {
    "B": ["stratum-B/stratum-B-govuk-enumeration.json",
          "stratum-B/stratum-B-html-enumeration.json"],
    # Amendment A-10 (7 Sep 2026): Snowflake removed. It publishes no architecture
    # category; the executed enumeration had taken its entire documentation sitemap
    # (8,567 URLs, one containing "architect" - a release note). Recorded as an
    # enumeration limitation alongside IBM, Salesforce, ServiceNow, NVIDIA and
    # Databricks. Raw responses retained, only reclassified.
    "C": ["stratum-C/stratum-C-aws-enumeration.json",
          "stratum-C/stratum-C-azure-enumeration.json",
          "stratum-C/stratum-C-gcp-enumeration.json",
          "stratum-C/stratum-C-sap-enumeration.json"],
    "D": ["stratum-D/stratum-D-enumeration-full.json"],
}

def norm_url(u):
    u = (u or "").strip()
    u = re.sub(r"#.*$", "", u)
    # Amendment A-11 (7 Sep 2026): strip the locale parameter for identity. Google
    # Cloud publishes the same architecture document under ?hl=<locale>; 3,766 rows
    # were translations of documents already present, one appearing 12 times. Left
    # in place they weight the randomised draw by how widely a document is
    # translated. The English variant is preferred as canonical; I6 is unaffected.
    u = re.sub(r"[?&]hl=[A-Za-z0-9-]+", "", u)   # A-12: BCP-47 locales carry numeric
    # region subtags (es-419 = Latin American Spanish). The earlier [a-zA-Z-]+ class
    # stripped "?hl=es-" and welded "419" to the path, defeating dedup for 342 rows.
    u = re.sub(r"[?&](utm_[^=]+|trk|did)=[^&]*", "", u)
    u = re.sub(r"[?&]$", "", u)
    m = re.match(r"^(https?)://([^/]+)(.*)$", u, re.I)
    if m:
        u = m.group(1).lower() + "://" + m.group(2).lower() + m.group(3)
    return u.rstrip("/")

def date_of(r):
    for k in ("lastmod", "last_modified", "published", "public_timestamp",
              "pushed_at", "date", "created"):
        v = r.get(k)
        if v and str(v)[:4].isdigit():
            return str(v)[:10]
    return ""

summary = {}
for stratum, files in STRATA.items():
    rows, by_url = [], {}
    for f in files:
        for r in json.loads((HERE / f).read_text()):
            u = norm_url(r.get("url") or r.get("html_url") or "")
            if not u:
                continue
            is_en = ("hl=" not in (r.get("url") or "")) or ("hl=en" in (r.get("url") or ""))
            rec = by_url.setdefault(u, {
                "stratum": stratum, "url": u,
                "title": r.get("title") or r.get("full_name") or "",
                "source": r.get("source") or "GitHub",
                "date": date_of(r), "sources": [], "raw_keys": []})
            src = r.get("source") or "GitHub"
            if src not in rec["sources"]:
                rec["sources"].append(src)
            if not rec["date"]:
                rec["date"] = date_of(r)
            if not rec["title"]:
                rec["title"] = r.get("title") or r.get("full_name") or ""
    rows = sorted(by_url.values(), key=lambda r: r["url"])
    dated = sum(1 for r in rows if r["date"])
    inwin = sum(1 for r in rows if r["date"] and "2022" <= r["date"][:4] <= "2026")
    frame_p = HERE / f"stratum-{stratum}-frame.json"
    frame_p.write_text(json.dumps(rows, indent=2))

    ordered = sorted(rows, key=lambda r: (r["url"],))
    assert len({r["url"] for r in ordered}) == len(ordered), "sort key not total"
    shuffled = list(ordered)
    random.Random(SEED).shuffle(shuffled)
    out = [{"screening_position": i + 1, **{k: w[k] for k in
            ("stratum", "url", "title", "source", "date", "sources")}}
           for i, w in enumerate(shuffled)]
    order_p = HERE / f"stratum-{stratum}-randomised-order.json"
    order_p.write_text(json.dumps(out, indent=2))

    summary[stratum] = {
        "frame_size": len(rows), "with_date": dated,
        "dated_in_window": inwin, "date_unknown_retained": len(rows) - dated,
        "frame_sha256": hashlib.sha256(frame_p.read_bytes()).hexdigest(),
        "order_sha256": hashlib.sha256(order_p.read_bytes()).hexdigest(),
    }
    print(f"Stratum {stratum}: frame={len(rows)}  dated={dated}  in-window={inwin}  "
          f"date-unknown(retained)={len(rows)-dated}")
    print(f"   frame sha256 {summary[stratum]['frame_sha256']}")
    print(f"   order sha256 {summary[stratum]['order_sha256']}")

(HERE / "strata-BCD-freeze-summary.json").write_text(json.dumps(
    {"seed": SEED, "strata": summary}, indent=2))
print("\nfrozen and randomised: B, C, D")
