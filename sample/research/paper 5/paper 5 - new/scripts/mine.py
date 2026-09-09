import json,subprocess,sys,re,os,time,base64
W0,W1="2025-08-01","2026-07-31"
STOP_CREATED="2024-08-01"
OUT=sys.argv[1]

def gh(*a):
    """a is the argument list AFTER 'gh'. Exponential backoff."""
    delay=5
    for attempt in range(3):
        try:
            r=subprocess.run(["gh",*a],capture_output=True,text=True,timeout=120)
        except subprocess.TimeoutExpired:
            sys.stderr.write(f"gh TIMEOUT (attempt {attempt+1})\n")
            time.sleep(delay); delay=min(delay*2,120); continue
        if r.returncode==0:
            try: d=json.loads(r.stdout)
            except Exception: return None
            if isinstance(d,dict) and d.get("errors"):
                sys.stderr.write(f"GQL_ERR {json.dumps(d['errors'])[:200]}\n"); time.sleep(delay); delay=min(delay*2,300); continue
            return d
        sys.stderr.write(f"gh fail {attempt+1} sleep {delay}s: {r.stderr[:160]}\n")
        time.sleep(delay); delay=min(delay*2,300)
    return None

# ---------------- Rule K ----------------
SRC_ROOTS=["src","lib","pkg"]
TESTWORDS=["test","tests","e2e","testing"]          # SWE-bench's own substring rule
DOC=(".md",".rst",".txt",".adoc"); DOCDIR=("docs/","doc/","website/")
GEN=("vendor/","node_modules/","dist/","build/","target/","generated/")
GENSUF=(".pb.go","_pb2.py",".min.js",".lock")
DEP={"package.json","package-lock.json","yarn.lock","pnpm-lock.yaml","requirements.txt","pyproject.toml",
     "poetry.lock","uv.lock","go.mod","go.sum","pom.xml","build.gradle","Cargo.toml","Cargo.lock"}

def is_test(p): return any(w in p for w in TESTWORDS)
def is_doc(p):
    l=p.lower(); return l.endswith(DOC) or l.startswith(DOCDIR)
def is_ci(p):
    l=p.lower(); return l.startswith((".github/workflows",".circleci",".gitlab-ci")) or "azure-pipelines" in l
def is_gen(p):
    l=p.lower(); return l.startswith(GEN) or l.endswith(GENSUF) or "/vendor/" in l or "/node_modules/" in l

def blob(full, sha, path):
    d=gh("api",f"repos/{full}/contents/{path}?ref={sha}")
    if not d or "content" not in d: return None
    try: return base64.b64decode(d["content"]).decode("utf-8","replace")
    except Exception: return None

def declared_name(full, sha, topfiles):
    """K1 step 4: distribution/module name declared in a manifest."""
    if "pyproject.toml" in topfiles:
        t=blob(full,sha,"pyproject.toml") or ""
        m=re.search(r'(?m)^\s*name\s*=\s*["\']([^"\']+)["\']',t)
        if m: return m.group(1).replace("-","_")
    if "package.json" in topfiles:
        t=blob(full,sha,"package.json") or "{}"
        try: n=json.loads(t).get("name") or ""
        except Exception: n=""
        if n: return n.split("/")[-1]
    if "go.mod" in topfiles:
        t=blob(full,sha,"go.mod") or ""
        m=re.search(r'(?m)^module\s+(\S+)',t)
        if m: return m.group(1).rstrip("/").split("/")[-1]
    if "pom.xml" in topfiles:
        t=blob(full,sha,"pom.xml") or ""
        m=re.search(r'<artifactId>([^<]+)</artifactId>',t)
        if m: return m.group(1)
    return None

def resolve_source_root(full, default_branch):
    """Rule K1, from the DEFAULT-BRANCH TREE AT WINDOW END. Once per repository."""
    c=gh("api",f"repos/{full}/commits?sha={default_branch}&until={W1}T23:59:59Z&per_page=1")
    if not c: return "__UNRESOLVED__","MEASUREMENT_FAILURE_ROOT: commit lookup failed",None
    sha=c[0]["sha"]
    t=gh("api",f"repos/{full}/git/trees/{sha}?recursive=1")
    if not t: return "__UNRESOLVED__","MEASUREMENT_FAILURE_ROOT: tree fetch failed",sha
    paths=[e["path"] for e in t.get("tree",[]) if e["type"]=="blob"]
    topdirs={p.split("/")[0] for p in paths if "/" in p}
    topfiles={p for p in paths if "/" not in p}
    for r in SRC_ROOTS:
        if r in topdirs: return r,f"K1 step {SRC_ROOTS.index(r)+1}: '{r}/' present in tree@{sha[:7]}",sha
    nm=declared_name(full,sha,topfiles)
    if nm and nm in topdirs: return nm,f"K1 step 4: declared name '{nm}' matches top-level dir",sha
    return None,f"K1 step 5: repository root (declared name={nm!r}, topdirs={len(topdirs)})",sha

def rule_k(files, root):
    comps=set()
    for p in files:
        if is_test(p) or is_doc(p) or is_ci(p) or is_gen(p): continue
        if p.split("/")[-1] in DEP: continue
        q=p[len(root)+1:] if (root and p.startswith(root+"/")) else p
        comps.add(q.split("/")[0] if "/" in q else "__root__")
    return comps

def a_attr(pr, files):
    src=[p for p in files if not is_test(p)]; tst=[p for p in files if is_test(p)]
    iss=pr["closingIssuesReferences"]["nodes"]
    prob=" ".join((i.get("title") or "")+" "+(i.get("bodyText") or "") for i in iss).strip()
    return {"A1_merged":pr["mergedAt"] is not None,"A2_resolved_issue":len(iss)>=1,
            "A3_source_patch_nonempty":len(src)>0,"A4_problem_statement_nonempty":len(prob)>0,
            "A5_test_patch_nonempty":len(tst)>0}

Q="""query($owner:String!,$name:String!,$n:Int!,$cursor:String){
 repository(owner:$owner,name:$name){pullRequests(states:MERGED,first:$n,
  orderBy:{field:CREATED_AT,direction:DESC},after:$cursor){
  nodes{ number createdAt mergedAt additions deletions changedFiles title body authorAssociation
   author{__typename} commits(first:1){totalCount} reviews{totalCount} comments{totalCount}
   labels(first:30){nodes{name}}
   closingIssuesReferences(first:5){nodes{number title bodyText labels(first:30){nodes{name}}}}
   mergeCommit{oid} files(first:100){nodes{path} pageInfo{hasNextPage}} }
  pageInfo{hasNextPage endCursor}}}}"""

def mine(full, root, root_note):
    o,n=full.split("/"); cur=None; rows=[]; pages=0
    sizes=[25,10,5,3]; si=0; ok_streak=0
    while True:
        a=["api","graphql","-f",f"query={Q}","-F",f"owner={o}","-F",f"name={n}","-F",f"n={sizes[si]}"]
        if cur: a+=["-F",f"cursor={cur}"]
        d=gh(*a)
        if d is None:
            if si < len(sizes)-1:
                si+=1; ok_streak=0
                sys.stderr.write(f"{full}: page size -> {sizes[si]}\n"); continue
            return rows,"API_FAILURE",pages
        ok_streak+=1
        if ok_streak>=10 and si>0:
            si-=1; ok_streak=0
        pg=d["data"]["repository"]["pullRequests"]; pages+=1; oldest=None
        for pr in pg["nodes"]:
            oldest=pr["createdAt"][:10]; m=(pr["mergedAt"] or "")[:10]
            if not (W0<=m<=W1): continue
            files=[f["path"] for f in pr["files"]["nodes"]]
            labels=[l["name"] for l in pr["labels"]["nodes"]]
            for i in pr["closingIssuesReferences"]["nodes"]:
                labels+=[l["name"] for l in i["labels"]["nodes"]]
            rows.append({"repo":full,"pr_number":pr["number"],"merge_sha":(pr.get("mergeCommit") or {}).get("oid"),
              "created_at":pr["createdAt"][:10],"merged_at":m,
              "source_root":root,"source_root_rule":root_note,
              "file_paths":files,                       # RAW paths retained: Rule K recomputable
              "files_changed":pr["changedFiles"],"files_listed":len(files),
              "MEASUREMENT_FAILURE_FILES_TRUNCATED":pr["files"]["pageInfo"]["hasNextPage"],
              "insertions":pr["additions"],"deletions":pr["deletions"],"net_loc":pr["additions"]-pr["deletions"],
              "test_files_changed":sum(1 for p in files if is_test(p)),
              "top_level_components_spanned":len(rule_k(files,root)),
              "components":sorted(rule_k(files,root)),
              "touches_dependency_manifest":any(p.split("/")[-1] in DEP for p in files),
              "touches_ci_config":any(is_ci(p) for p in files),
              "has_linked_issue":len(pr["closingIssuesReferences"]["nodes"])>0,
              "pr_body_len":len(pr.get("body") or ""),"n_commits":pr["commits"]["totalCount"],
              "n_reviews":pr["reviews"]["totalCount"],"n_comments":pr["comments"]["totalCount"],
              "author_is_bot":(pr.get("author") or {}).get("__typename")=="Bot",
              "author_association":pr["authorAssociation"],"labels":sorted(set(labels)),
              "title_conventional":bool(re.match(r'^(feat|fix|chore|docs|refactor|perf|test|build|ci)(\(|!|:)',(pr["title"] or "").lower())),
              "criterion_vector_A":a_attr(pr,files)})
        if not pg["pageInfo"]["hasNextPage"]: return rows,"COMPLETE",pages
        if oldest and oldest<STOP_CREATED: return rows,"STOP_BOUNDARY",pages
        cur=pg["pageInfo"]["endCursor"]

man=json.load(open(sys.argv[2])); roots={}
for p in man["sample"]:
    full=p["repo"]; f=os.path.join(OUT,full.replace("/","__")+".jsonl")
    if os.path.exists(f+".done"): print(f"skip {full}",flush=True); continue
    root,note,sha=resolve_source_root(full,p["default_branch"])
    roots[full]={"source_root":root,"rule":note,"tree_sha":sha}
    print(f"ROOT {full:<28} {str(root):<12} {note}",flush=True)
    if root=="__UNRESOLVED__":
        # Rule K is undefined without a resolved root. Do NOT mine with root=None:
        # that would silently coerce a measurement failure into K1 step 5.
        open(f+".done","w").write(json.dumps({"status":"MEASUREMENT_FAILURE_ROOT_UNRESOLVED",
            "pages":0,"rows":0,"source_root":None,"root_rule":note,"tree_sha":sha,"secs":0}))
        print(f"SKIP  {full:<28} root unresolved -- not mined (measurement failure)",flush=True)
        continue
    t0=time.time(); rows,status,pages=mine(full,root,note)
    with open(f,"w") as fh:
        for r in rows: fh.write(json.dumps(r)+"\n")
    open(f+".done","w").write(json.dumps({"status":status,"pages":pages,"rows":len(rows),
        "source_root":root,"root_rule":note,"tree_sha":sha,"secs":round(time.time()-t0)}))
    print(f"MINED {full:<28} {status:<14} pages={pages:<4} rows={len(rows):<6} {round(time.time()-t0)}s",flush=True)
json.dump(roots,open(os.path.join(OUT,"source_roots.json"),"w"),indent=1)
print("MINING COMPLETE",flush=True)
