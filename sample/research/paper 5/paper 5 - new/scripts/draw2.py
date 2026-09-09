"""Phase 2 draw: 8 additional repositories.
Cell-allocation rule (logged as amendment): the two cells unused in Phase 1,
then the first six of a fresh shuffle of all twelve cells under seed+1.
A cell may therefore hold more than one repository. Within a cell, continue
down the SAME seeded language frame from Phase 1, skipping repos already drawn."""
import json,subprocess,random,time,sys
exec(open("draw.py").read().split("rng=random.Random")[0])   # helpers, constants

MANIFEST=json.load(open("sample_manifest.json"))
ALREADY={p["repo"] for p in MANIFEST["sample"]}
rng=random.Random(SEED)
cells=[(l,k) for l in LANGS for k in KINDS]; rng.shuffle(cells)
phase1, unused = cells[:10], cells[10:]
rng2=random.Random(SEED+1); pool_cells=[(l,k) for l in LANGS for k in KINDS]; rng2.shuffle(pool_cells)
target = unused + pool_cells[:6]
print("PHASE 2 TARGET CELLS:"); [print("   ",c) for c in target]; print()

pool={}
for l in LANGS:
    f=frame(l); rng.shuffle(f); pool[l]=f      # same seed stream as Phase 1
    print(f"frame {l:<12} {len(f)}")
print()

EXT={"Python":".py","Java":".java","TypeScript":".ts","Go":".go"}
def is_source_project(full, lang):
    t=gh(f"repos/{full}/git/trees/HEAD?recursive=1")
    if t is None: return None,"tree fetch failed"
    paths=[e["path"] for e in t.get("tree",[]) if e["type"]=="blob"]
    if not paths: return None,"empty tree"
    root=next((r for r in ["src","lib","pkg"] if any(p.startswith(r+"/") for p in paths)),None)
    scope=[p for p in paths if root is None or p.startswith(root+"/")]
    n=sum(1 for p in scope if p.endswith(EXT[lang]))
    return (n>=50), f"{lang} files={n}"

log=[]; picks=[]
for (lang,kind) in target:
    got=None
    for full in pool[lang]:
        if full in ALREADY or full in {p['repo'] for p in picks}: continue
        meta=gh(f"repos/{full}")
        if meta is None: log.append((lang,kind,full,"SKIP","metadata failed")); continue
        lic=((meta.get("license") or {}).get("key") or "none").lower()
        if lic not in PERMISSIVE: log.append((lang,kind,full,"SKIP",f"licence {lic}")); continue
        if classify(meta)!=kind: log.append((lang,kind,full,"SKIP",f"kind={classify(meta)}")); continue
        if meta["created_at"][:10] > W0: log.append((lang,kind,full,"SKIP",f"A1 created {meta['created_at'][:10]}")); continue
        ok,why=is_source_project(full,lang)
        if not ok: log.append((lang,kind,full,"SKIP",f"A2 {why}")); continue
        n=merged_prs(full)
        if n is None or n<MIN_MERGED_PRS: log.append((lang,kind,full,"SKIP",f"merged PRs {n}")); continue
        got={"repo":full,"language":lang,"kind":kind,"stars":meta["stargazers_count"],"license":lic,
             "created_at":meta["created_at"][:10],"merged_prs_in_window":n,
             "default_branch":meta["default_branch"],
             "has_issues_enabled":meta.get("has_issues"),          # new covariate
             "source_root_note":why}
        log.append((lang,kind,full,"DRAWN",f"PRs {n}, issues_enabled={meta.get('has_issues')}"))
        picks.append(got); break
    print((f"DRAWN  " if got else "EMPTY  ")+f"{lang:<11}{kind:<21}"+(f"{got['repo']:<34}PRs={got['merged_prs_in_window']:<6}issues={got['has_issues_enabled']}" if got else "(none)"))

json.dump({"phase":2,"seed":SEED,"cell_seed":SEED+1,"window":[W0,W1],"target_cells":target,
  "sample":picks,"log":[{"lang":a,"kind":b,"repo":c,"outcome":d,"reason":e} for a,b,c,d,e in log]},
  open("sample_manifest_phase2.json","w"),indent=1)
print(f"\nDRAWN {len(picks)}/8 ; {len(log)} examined")
