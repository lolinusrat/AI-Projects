"""Rule R' sample: stratified by repo x selection status, blind worksheet.
Run AFTER the 18-repo dataset is locked."""
import json,glob,random,csv,sys,collections,subprocess,re

def fetch_text(items):
    """Fetch title+body for sampled PRs, batched by repo via GraphQL aliases."""
    out={}
    byrepo=collections.defaultdict(list)
    for rp,s_,r in items: byrepo[rp].append(r["pr_number"])
    for rp,nums in byrepo.items():
        o,n=rp.split("/")
        for i in range(0,len(nums),40):
            chunk=nums[i:i+40]
            sel="\n".join(f'p{k}: pullRequest(number:{num}){{number title body}}' for k,num in enumerate(chunk))
            q=f'query{{repository(owner:"{o}",name:"{n}"){{{sel}}}}}'
            try:
                r_=subprocess.run(["gh","api","graphql","-f",f"query={q}"],
                                  capture_output=True,text=True,timeout=120)
                d=json.loads(r_.stdout)["data"]["repository"]
            except Exception as e:
                sys.stderr.write(f"text fetch failed {rp} chunk {i}: {e}\n"); continue
            for v in d.values():
                if v: out[(rp,v["number"])]=((v.get("title") or "")+"\n\n"+(v.get("body") or ""))
    return out
MINE=sys.argv[1]; OUT=sys.argv[2]; SEED=20260909; PER_CELL=25
rows=[json.loads(l) for f in sorted(glob.glob(MINE+"/*.jsonl")) for l in open(f)]
pop=[r for r in rows if not r["author_is_bot"] and r["top_level_components_spanned"]>0]
def sel(r): return all(r["criterion_vector_A"].values())
rng=random.Random(SEED)
cells=collections.defaultdict(list)
for r in pop: cells[(r["repo"], sel(r))].append(r)
draw=[]; cellsizes={}
for (repo,s),items in sorted(cells.items(), key=lambda kv:(kv[0][0],kv[0][1])):
    cellsizes[f"{repo}|{'selected' if s else 'not_selected'}"]=len(items)
    items=sorted(items,key=lambda r:r["pr_number"]); rng.shuffle(items)
    draw += [(repo,s,r) for r in items[:PER_CELL]]
rng.shuffle(draw)                      # blind: shuffled across repos and strata
text=fetch_text(draw)
print(f"fetched text for {len(text)}/{len(draw)} sampled PRs")
with open(f"{OUT}/rprime_worksheet.csv","w",newline="") as f:
    w=csv.writer(f)
    w.writerow(["item_id","repo","pr_number","title_and_body_first_400","changed_file_sample",
                "rater_1_change_type","rater_2_change_type","adjudicated"])
    for i,(repo,s,r) in enumerate(draw,1):
        files=r["file_paths"][:8]
        t=text.get((repo,r["pr_number"]),"")
        t=re.sub(r"\s+"," ",t).strip()[:400]
        w.writerow([f"I{i:04d}",repo,r["pr_number"],t," | ".join(files),"","",""])
json.dump({"seed":SEED,"per_cell":PER_CELL,"n_items":len(draw),"cell_sizes":cellsizes,
           "key":[{"item_id":f"I{i:04d}","repo":rp,"pr_number":r["pr_number"],
                   "selected":s} for i,(rp,s,r) in enumerate(draw,1)]},
          open(f"{OUT}/rprime_key.json","w"),indent=1)
print(f"items {len(draw)}  cells {len(cellsizes)}  repos {len({k.split('|')[0] for k in cellsizes})}")
print("worksheet carries NO selection/stratum column; key held separately")
