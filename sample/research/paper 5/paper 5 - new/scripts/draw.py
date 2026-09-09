import json, subprocess, random, time, sys, datetime

SEED=20260908
W0,W1="2025-08-01","2026-07-31"          # 12-month window, ends 39d before today
LANGS=["Python","Java","TypeScript","Go"]
KINDS=["library/framework","application/service","developer tooling"]
MIN_STARS=500; MIN_MERGED_PRS=200
PERMISSIVE={"mit","apache-2.0","bsd-3-clause","bsd-2-clause","isc","mpl-2.0"}

TOOLING={"cli","linter","formatter","build-tool","package-manager","testing","test-framework",
 "debugger","compiler","bundler","devtools","static-analysis","code-quality","ci","codegen","lint"}
APPSVC={"server","database","platform","application","service","dashboard","monitoring","proxy",
 "gateway","broker","orchestration","kubernetes","browser","editor","ide","cms","search-engine","queue"}

def gh(*args):
    r=subprocess.run(["gh","api",*args],capture_output=True,text=True)
    if r.returncode!=0: return None
    return json.loads(r.stdout)

def classify(repo):
    """Kind assignment rule (deterministic, precedence: tooling > app/service > library)."""
    blob=" ".join(repo.get("topics") or [])+" "+(repo.get("description") or "")
    b=blob.lower().replace("-"," ").replace("_"," ")
    toks=set(b.split()) | set((repo.get("topics") or []))
    if toks & TOOLING: return KINDS[2]
    if toks & APPSVC:  return KINDS[1]
    return KINDS[0]

def frame(lang, pages=3):
    out=[]
    for p in range(1,pages+1):
        q=f"language:{lang} stars:>={MIN_STARS} fork:false archived:false pushed:>=2026-06-01"
        d=gh("-X","GET","search/repositories","-f",f"q={q}","-f","per_page=100","-f",f"page={p}","-f","sort=stars")
        time.sleep(2.1)
        if not d or not d.get("items"): break
        out += [i["full_name"] for i in d["items"]]
    return out

def merged_prs(full):
    d=gh("-X","GET","search/issues","-f",f"q=repo:{full} is:pr is:merged merged:{W0}..{W1}","-f","per_page=1")
    time.sleep(2.1)
    return None if d is None else d.get("total_count")

rng=random.Random(SEED)
# 1. cell allocation: draw 10 of the 12 cells without replacement
cells=[(l,k) for l in LANGS for k in KINDS]
rng.shuffle(cells)
target=cells[:10]
print("TARGET CELLS (seed %d):"%SEED)
for c in target: print("   ",c)
print()

# 2. enumerate frame per language, shuffle
pool={}
for l in LANGS:
    f=frame(l); rng.shuffle(f); pool[l]=f
    print(f"frame {l:<12} {len(f)} repos")
print()

log=[]; drawn={}
for (lang,kind) in target:
    picked=None
    for full in pool[lang]:
        if full in drawn.values(): continue
        meta=gh(f"repos/{full}")
        if meta is None:
            log.append((lang,kind,full,"SKIP","metadata fetch failed")); continue
        lic=((meta.get("license") or {}).get("key") or "none").lower()
        k=classify(meta)
        if lic not in PERMISSIVE:
            log.append((lang,kind,full,"SKIP",f"licence {lic}")); continue
        if k!=kind:
            log.append((lang,kind,full,"SKIP",f"kind={k}")); continue
        n=merged_prs(full)
        if n is None:
            log.append((lang,kind,full,"SKIP","PR count failed")); continue
        if n<MIN_MERGED_PRS:
            log.append((lang,kind,full,"SKIP",f"merged PRs {n} < {MIN_MERGED_PRS}")); continue
        log.append((lang,kind,full,"DRAWN",f"licence {lic}, merged PRs {n}, stars {meta['stargazers_count']}"))
        drawn[(lang,kind)]=full
        picked={"repo":full,"language":lang,"kind":kind,"stars":meta["stargazers_count"],
                "license":lic,"merged_prs_in_window":n,"default_branch":meta["defaultBranch"] if "defaultBranch" in meta else meta["default_branch"]}
        break
    if picked: print(f"DRAWN  {lang:<11} {kind:<21} {picked['repo']:<32} PRs={picked['merged_prs_in_window']}")
    else:      print(f"EMPTY  {lang:<11} {kind:<21} (no eligible repo in frame)")
    if picked: json.dump(picked, open(f"{sys.argv[1]}/pick_{len(drawn)}.json","w"))

json.dump({"seed":SEED,"window":[W0,W1],"target_cells":target,
           "drawn":{f"{k[0]}|{k[1]}":v for k,v in drawn.items()},
           "log":[{"lang":a,"kind":b,"repo":c,"outcome":d,"reason":e} for a,b,c,d,e in log]},
          open(f"{sys.argv[1]}/draw_log.json","w"), indent=1)
print(f"\nDRAWN {len(drawn)}/10 ; {len(log)} candidates examined; log written")
