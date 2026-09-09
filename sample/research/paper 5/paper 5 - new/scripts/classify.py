"""Rule R'' classifier: frozen model, temperature 0, one pass, de-identified input."""
import json,subprocess,sys,time
MODEL,INP,OUT=sys.argv[1],sys.argv[2],sys.argv[3]
PROMPT=open("annotation/classifier/prompt.txt").read()
VALID={"bugfix","feature","refactor","perf","test-only","chore","mixed","unclear"}
items=[json.loads(l) for l in open(INP)]
done={}
try:
    for l in open(OUT): d=json.loads(l); done[d["item_id"]]=d
except FileNotFoundError: pass
with open(OUT,"a") as fh:
    for i,it in enumerate(items,1):
        if it["item_id"] in done: continue
        msg=f"{PROMPT}\n\nPR TEXT:\n{it['text']}\n\nCHANGED FILES:\n{it['files']}\n\nCategory:"
        try:
            r=subprocess.run(["ollama","run",MODEL],input=msg,capture_output=True,text=True,timeout=180)
            raw=(r.stdout or "").strip().lower()
        except subprocess.TimeoutExpired:
            raw="__timeout__"
        lab=next((v for v in VALID if v in raw.split()), None)
        if lab is None: lab=next((v for v in VALID if v in raw), None)
        fh.write(json.dumps({"item_id":it["item_id"],"model":MODEL,
                             "label":lab or "PARSE_FAILURE","raw":raw[:120]})+"\n"); fh.flush()
        if i%25==0: print(f"  {i}/{len(items)}",flush=True)
print(f"done {MODEL} -> {OUT}")
