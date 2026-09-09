"""Immutable boundary between data construction and analysis.
Run AFTER mining completes, BEFORE any P1/P2 computation."""
import json,glob,hashlib,os,sys,datetime
MINE=sys.argv[1]; OUTDIR=sys.argv[2]
def sha256(p):
    h=hashlib.sha256()
    with open(p,'rb') as f:
        for c in iter(lambda:f.read(1<<20),b''): h.update(c)
    return h.hexdigest()
files=sorted(glob.glob(os.path.join(MINE,"*.jsonl")))
man={"locked_at":datetime.datetime.utcnow().strftime("%Y-%m-%dT%H:%M:%SZ"),"files":[],"totals":{}}
tot=trunc=bots=0
for f in files:
    rows=[json.loads(l) for l in open(f)]
    tot+=len(rows); trunc+=sum(r["MEASUREMENT_FAILURE_FILES_TRUNCATED"] for r in rows)
    bots+=sum(r["author_is_bot"] for r in rows)
    done=json.load(open(f+".done"))
    man["files"].append({"file":os.path.basename(f),"sha256":sha256(f),"rows":len(rows),
        "bytes":os.path.getsize(f),"status":done["status"],"source_root":done["source_root"],
        "root_rule":done["root_rule"],"tree_sha":done["tree_sha"],"pages":done["pages"]})
man["totals"]={"files":len(files),"rows":tot,"files_truncated":trunc,"bot_authored":bots}
cat=hashlib.sha256("".join(x["sha256"] for x in man["files"]).encode()).hexdigest()
man["dataset_sha256"]=cat
json.dump(man,open(os.path.join(OUTDIR,"DATASET_LOCK.json"),"w"),indent=1)
print(json.dumps(man["totals"],indent=1)); print("dataset_sha256",cat)
