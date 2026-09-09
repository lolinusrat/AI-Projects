#!/usr/bin/env python3
"""Stratum A frame assembly and deduplication — Protocol v3.1 §6.6.

Reads ONLY the archived raw responses (the source of truth), never the
convenience JSONs, so authorship is recovered without re-querying any source.

Identity rules, in precedence order (§6.6, as amended by A-6):
  1. normalised DOI
  2. normalised title + year
  3. normalised title alone, where a record carries no DOI AND authorship overlaps
     (non-overlapping title matches are KEPT SEPARATE, flagged TITLE_COLLISION)
  4. arXiv ID
Metadata precedence for the canonical record: OpenAlex -> DBLP -> arXiv.
Discovery flags retained, never collapsed.
"""
import gzip, json, re, glob, sys, unicodedata, hashlib
from pathlib import Path
from xml.etree import ElementTree as ET

# Reading B when --doi-governs is passed; see rule 2 below.
DOI_GOVERNS = "--doi-governs" in sys.argv

HERE = Path(__file__).resolve().parent
NS = {"a": "http://www.w3.org/2005/Atom"}
WINDOW = (2022, 2026)

# ---------- normalisation ----------
def norm_doi(d):
    d = (d or "").strip().lower()
    d = re.sub(r"^https?://(dx\.)?doi\.org/", "", d)
    return re.sub(r"^doi:", "", d).strip()

def norm_title(t):
    t = unicodedata.normalize("NFKD", (t or "").lower())
    t = "".join(c for c in t if not unicodedata.combining(c))
    return re.sub(r"\s+", " ", re.sub(r"[^a-z0-9 ]+", " ", t)).strip()

def surnames(names):
    out = set()
    for n in names or []:
        n = unicodedata.normalize("NFKD", (n or "").strip().lower())
        n = "".join(c for c in n if not unicodedata.combining(c))
        n = re.sub(r"[^a-z ]+", " ", n).strip()
        if n:
            out.add(n.split()[-1])
    return out

# ---------- loaders (raw archives only) ----------
def load_arxiv():
    recs = []
    for f in sorted(glob.glob(str(HERE / "arxiv/raw/*.xml.gz"))):
        root = ET.fromstring(gzip.open(f).read())
        for e in root.findall("a:entry", NS):
            aid = (e.findtext("a:id", "", NS) or "").rsplit("/", 1)[-1]
            pub = e.findtext("a:published", "", NS) or ""
            recs.append({
                "src": "arxiv", "src_id": aid,
                "doi": norm_doi(e.findtext("a:doi", "", NS)),
                "title": " ".join((e.findtext("a:title", "", NS) or "").split()),
                "year": int(pub[:4]) if pub[:4].isdigit() else 0,
                "date": pub[:10],
                "authors": [a.findtext("a:name", "", NS) for a in e.findall("a:author", NS)],
                "venue": "arXiv", "type": "preprint",
                "abstract": " ".join((e.findtext("a:summary", "", NS) or "").split()),
            })
    return recs

def load_openalex():
    recs = []
    for f in sorted(glob.glob(str(HERE / "openalex/raw/*.json.gz"))):
        d = json.loads(gzip.open(f).read())
        for w in d.get("results", []):
            src = ((w.get("primary_location") or {}).get("source") or {})
            inv = w.get("abstract_inverted_index") or {}
            pos = {i: k for k, idx in inv.items() for i in idx}
            recs.append({
                "src": "openalex", "src_id": w["id"].rsplit("/", 1)[-1],
                "doi": norm_doi(w.get("doi")),
                "title": w.get("title") or "",
                "year": w.get("publication_year") or 0,
                "date": w.get("publication_date") or "",
                "authors": [a["author"]["display_name"] for a in w.get("authorships", [])],
                "venue": src.get("display_name") or "", "type": w.get("type") or "",
                "abstract": " ".join(pos[i] for i in sorted(pos)),
            })
    return recs

def load_dblp():
    recs = []
    for f in sorted(glob.glob(str(HERE / "venue-sweep/raw/*.json"))):
        d = json.loads(open(f).read())
        for h in d.get("result", {}).get("hits", {}).get("hit", []) or []:
            i = h.get("info", {})
            try:
                yr = int(i.get("year", 0))
            except (TypeError, ValueError):
                yr = 0
            au = (i.get("authors") or {}).get("author") or []
            if isinstance(au, dict):
                au = [au]
            recs.append({
                "src": "dblp", "src_id": i.get("key", ""),
                "doi": norm_doi(i.get("doi")),
                "title": " ".join((i.get("title") or "").split()),
                "year": yr, "date": f"{yr}-01-01" if yr else "",
                "authors": [a.get("text", "") for a in au if isinstance(a, dict)],
                "venue": i.get("venue", ""), "type": i.get("type", ""),
                "abstract": "",
            })
    return recs

# ---------- union-find ----------
class UF:
    def __init__(s, n): s.p = list(range(n))
    def find(s, x):
        while s.p[x] != x:
            s.p[x] = s.p[s.p[x]]; x = s.p[x]
        return x
    def union(s, a, b):
        ra, rb = s.find(a), s.find(b)
        if ra != rb: s.p[rb] = ra

def main():
    recs = load_arxiv() + load_openalex() + load_dblp()
    for r in recs:
        r["title_norm"] = norm_title(r["title"])
        r["surnames"] = surnames(r["authors"])
    print(f"raw records: arxiv+openalex+dblp = {len(recs)}")

    uf, flags = UF(len(recs)), {}

    # rule 1 — normalised DOI
    by_doi = {}
    for i, r in enumerate(recs):
        if r["doi"]:
            by_doi.setdefault(r["doi"], []).append(i)
    for g in by_doi.values():
        for j in g[1:]:
            uf.union(g[0], j)

    # rule 2 — normalised title + year
    #
    # §6.6 rule 2 carries no DOI qualifier, while rule 3 does ("where a record
    # carries no DOI"). Under "the first rule that applies" this admits two
    # readings, and the drafting does not settle it:
    #   Reading A (literal, DEFAULT): title+year unions any pair, including two
    #       records carrying DIFFERENT DOIs. Flagged DOI_CONFLICT.
    #   Reading B (--doi-governs): where both records carry DOIs, rule 1 is the
    #       applicable identity criterion and differing DOIs mean different
    #       works; the pair is KEPT SEPARATE and flagged DOI_CONFLICT.
    # Both are computed and the difference reported, so the ambiguity is
    # quantified rather than resolved by preference. Reading B never merges
    # anything Reading A keeps separate, so it is the conservative direction.
    by_ty = {}
    for i, r in enumerate(recs):
        if r["title_norm"]:
            by_ty.setdefault((r["title_norm"], r["year"]), []).append(i)
    r2_conflict_pairs = 0
    for g in by_ty.values():
        for j in g[1:]:
            di, dj = recs[g[0]]["doi"], recs[j]["doi"]
            conflict = bool(di and dj and di != dj)
            if conflict:
                r2_conflict_pairs += 1
                flags.setdefault(g[0], set()).add("DOI_CONFLICT")
                flags.setdefault(j, set()).add("DOI_CONFLICT")
                if DOI_GOVERNS:
                    continue          # Reading B: keep separate, retain both
            uf.union(g[0], j)

    # rule 3 — title alone across years, where a record lacks a DOI AND authorship overlaps
    by_t = {}
    for i, r in enumerate(recs):
        if r["title_norm"]:
            by_t.setdefault(r["title_norm"], []).append(i)
    for g in by_t.values():
        for a in range(len(g)):
            for b in range(a + 1, len(g)):
                i, j = g[a], g[b]
                if uf.find(i) == uf.find(j):
                    continue
                if recs[i]["doi"] and recs[j]["doi"]:
                    continue                      # rule 1 governs; different DOIs = different works
                si, sj = recs[i]["surnames"], recs[j]["surnames"]
                if si and sj and (si & sj):
                    uf.union(i, j)
                else:
                    flags.setdefault(i, set()).add("TITLE_COLLISION")
                    flags.setdefault(j, set()).add("TITLE_COLLISION")

    # ---------- merge, metadata precedence OpenAlex -> DBLP -> arXiv ----------
    PREC = {"openalex": 0, "dblp": 1, "arxiv": 2}
    groups = {}
    for i, r in enumerate(recs):
        groups.setdefault(uf.find(i), []).append(i)

    works = []
    for root, idxs in groups.items():
        members = sorted(idxs, key=lambda i: PREC[recs[i]["src"]])
        w = {"members": [], "flags": sorted(set().union(*[flags.get(i, set()) for i in idxs]) or [])}
        for field in ("title", "doi", "year", "date", "venue", "type", "abstract", "authors"):
            for i in members:
                if recs[i].get(field):
                    w[field] = recs[i][field]; break
            w.setdefault(field, "" if field != "year" else 0)
        srcs = {recs[i]["src"] for i in idxs}
        w["found_arxiv"] = "arxiv" in srcs
        w["found_openalex"] = "openalex" in srcs
        w["found_dblp"] = "dblp" in srcs
        w["found_crossref_only"] = False
        years = [recs[i]["year"] for i in idxs if recs[i]["year"]]
        dates = [recs[i]["date"] for i in idxs if recs[i]["date"]]
        w["all_years"] = sorted(set(years))
        w["earliest_year"] = min(years) if years else 0
        w["earliest_date"] = min(dates) if dates else ""
        w["title_norm"] = norm_title(w["title"])
        w["canonical_id"] = (w["doi"] or
                             recs[members[0]]["src"] + ":" + recs[members[0]]["src_id"])
        w["members"] = [{"src": recs[i]["src"], "src_id": recs[i]["src_id"],
                         "year": recs[i]["year"], "doi": recs[i]["doi"]} for i in sorted(idxs)]
        works.append(w)

    # §4 window on earliest in-window date among versions
    inwin = [w for w in works if any(WINDOW[0] <= y <= WINDOW[1] for y in w["all_years"])]

    suffix = "-doi-governs" if DOI_GOVERNS else ""
    out = HERE / f"stratum-A-frame{suffix}.json"
    out.write_text(json.dumps(sorted(inwin, key=lambda w: w["canonical_id"]), indent=2))
    stats = {
        "raw_records": len(recs),
        "raw_by_source": {s: sum(1 for r in recs if r["src"] == s)
                          for s in ("arxiv", "openalex", "dblp")},
        "merged_works": len(works),
        "in_window_works": len(inwin),
        "flag_counts": {f: sum(1 for w in inwin if f in w["flags"])
                        for f in ("TITLE_COLLISION", "DOI_CONFLICT")},
        "discovery": {k: sum(1 for w in inwin if w[k])
                      for k in ("found_arxiv", "found_openalex", "found_dblp")},
        "frame_sha256": hashlib.sha256(out.read_bytes()).hexdigest(),
    }
    stats["rule2_reading"] = "B (--doi-governs): differing DOIs kept separate" if DOI_GOVERNS \
        else "A (literal, default): title+year unions regardless of DOI"
    stats["rule2_doi_conflict_pairs"] = r2_conflict_pairs
    (HERE / f"stratum-A-frame-stats{suffix}.json").write_text(json.dumps(stats, indent=2))
    print(json.dumps(stats, indent=2))

main()
