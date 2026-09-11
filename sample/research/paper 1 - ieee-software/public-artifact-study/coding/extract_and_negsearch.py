#!/usr/bin/env python3
"""Extract the bounded document set of every corpus artifact to plain text, then run the
§13.3 negative-search vocabulary over it. Produces coding/text/<id>.txt and
coding/negative-search.json. Mechanical only — it scores nothing."""
import json,os,re,html,sys
ROOT=os.path.dirname(os.path.abspath(__file__)); STUDY=os.path.dirname(ROOT)
os.chdir(STUDY)
TERMS={
 "R1":["accountab","responsib","owner","RACI","attribut","produced by","steward"],
 "R2":["provenance","lineage","source","as-at","as of","timestamp","version","snapshot","freshness"],
 "R3":["authority","permission","authoris","authoriz","delegat","approval limit","scope","override","mandate"],
 "R4":["guardrail","containment","control","gate","threshold","human-in-the-loop","human in the loop","review","circuit breaker","fallback"],
 "R5":["audit","reconstruct","replay","retention","immutable","evidence","record","journal"],
}
def from_pdf(p):
    import pypdf
    r=pypdf.PdfReader(p); return "\n".join((pg.extract_text() or "") for pg in r.pages)
def from_html(p):
    s=open(p,encoding="utf-8",errors="replace").read()
    t=re.sub(r'<(script|style)[^>]*>.*?</\1>','',s,flags=re.S|re.I)
    return html.unescape(re.sub(r'<[^>]+>','\n',t))
def from_svg(p):
    s=open(p,encoding="utf-8",errors="replace").read()
    return "\n".join(re.findall(r'>([^<>]{2,120})<',s))
def from_text(p): return open(p,encoding="utf-8",errors="replace").read()
def extract(path):
    e=path.lower().rsplit(".",1)[-1]
    try:
        if e=="pdf": return from_pdf(path)
        if e in ("html","htm"): return from_html(path)
        if e=="svg": return from_svg(path)
        if e in ("md","json","drawio","txt"): return from_text(path)
        if e=="png": return ""
    except Exception as ex: return f"[[EXTRACTION ERROR: {ex}]]"
    return ""
fz=json.load(open("records/CORPUS_FROZEN.json"))
os.makedirs("coding/text",exist_ok=True)
out={}
for m in fz["members"]:
    aid=m["artifact_id"]; d=m["corpus_dir"]; parts=[]
    for fn in sorted(m["files"]):
        t=extract(os.path.join(d,fn))
        parts.append(f"\n===== FILE: {fn} =====\n"+t)
    full="\n".join(parts)
    open(f"coding/text/{aid}.txt","w").write(full)
    low=full.lower()
    hits={c:{t:low.count(t.lower()) for t in ts} for c,ts in TERMS.items()}
    out[aid]={"stratum":m["stratum"],"chars":len(full),
              "files":list(m["files"]),
              "negative_search":{c:{"terms_searched":list(TERMS[c]),
                                    "hits":{t:n for t,n in hits[c].items() if n},
                                    "total_hits":sum(hits[c].values())} for c in TERMS}}
    print(f"  {aid:<10} {len(full):>8} chars   " + "  ".join(f"{c}:{out[aid]['negative_search'][c]['total_hits']:>4}" for c in ("R1","R2","R3","R4","R5")))
json.dump(out,open("coding/negative-search.json","w"),indent=1)
print("\nwrote coding/negative-search.json and coding/text/*.txt")
