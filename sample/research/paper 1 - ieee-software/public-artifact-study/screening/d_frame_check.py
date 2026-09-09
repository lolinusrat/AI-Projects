#!/usr/bin/env python3
"""Stratum D frame condition — definitive repository-tree check (v3.4 §6.4).

§6.4 requires a maintained document matching **/{ARCHITECTURE,architecture,design}*.md
or a docs/ architecture section. Uses the git/trees recursive endpoint so the whole
tree is examined - an 11-path probe can produce false negatives and must not be used
to exclude.
"""
import json, re, sys, time, urllib.request
from pathlib import Path

HERE = Path(__file__).resolve().parent
UA = {"User-Agent": "paper1-protocol-v3.4", "Accept": "application/vnd.github+json"}
# Transport only: use the local gh token when present to lift the unauthenticated
# 60 req/hour ceiling to 5,000. Matching logic below is unchanged.
import subprocess
try:
    _tok = subprocess.run(["gh", "auth", "token"], capture_output=True, text=True, timeout=10).stdout.strip()
    if _tok:
        UA["Authorization"] = f"Bearer {_tok}"
except Exception:
    pass
PAT = re.compile(r"(^|/)(architecture|design)[^/]*\.(md|rst|txt|adoc)$", re.I)
DOCS = re.compile(r"^docs?/.*(architecture|design)", re.I)

def tree(full):
    u = f"https://api.github.com/repos/{full}/git/trees/HEAD?recursive=1"
    try:
        with urllib.request.urlopen(urllib.request.Request(u, headers=UA), timeout=45) as r:
            return json.loads(r.read()), r.headers.get("X-RateLimit-Remaining")
    except Exception as e:
        return None, getattr(e, "code", str(e)[:24])

order = json.loads((HERE.parent / "searches/stratum-D-randomised-order.json").read_text())
start = int(sys.argv[1]) if len(sys.argv) > 1 else 1
n = int(sys.argv[2]) if len(sys.argv) > 2 else 40
out = []
for row in order[start-1:start-1+n]:
    full = "/".join(row["url"].split("/")[-2:])
    t, rem = tree(full)
    if t is None:
        print(f"POS {row['screening_position']:>3} {full:38s} ERR={rem}", flush=True)
        out.append({"pos": row["screening_position"], "repo": full, "frame": "ERROR", "detail": str(rem)})
        if rem == 403:
            break
        continue
    paths = [x["path"] for x in t.get("tree", []) if x.get("type") == "blob"]
    hits = [p for p in paths if PAT.search(p) or DOCS.search(p)]
    print(f"POS {row['screening_position']:>3} {full:38s} files={len(paths):<6} arch_docs={len(hits)} {hits[:3]} rate={rem}", flush=True)
    out.append({"pos": row["screening_position"], "repo": full,
                "frame": "SATISFIED" if hits else "NOT-SATISFIED",
                "arch_docs": hits[:12], "n_files": len(paths), "truncated": t.get("truncated")})
    time.sleep(0.6)
(HERE / f"d_frame_check_{start}_{start+n-1}.json").write_text(json.dumps(out, indent=2))
print(f"\nwrote d_frame_check_{start}_{start+n-1}.json  ({len(out)} repos)")
