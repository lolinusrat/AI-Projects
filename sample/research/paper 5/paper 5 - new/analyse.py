"""P1/P2 only. P3 requires blinded Rule R annotation and is NOT computed here."""
import json,glob,math,random,statistics as st,sys
MINE=sys.argv[1]; SESOI=0.20
rows=[json.loads(l) for f in sorted(glob.glob(MINE+"/*.jsonl")) for l in open(f)]
# §2 population: non-bot, source-changing (>=1 component after Rule K)
pop=[r for r in rows if not r["author_is_bot"] and r["top_level_components_spanned"]>0]
def selected(r):
    v=r["criterion_vector_A"]; return all(v[k] for k in ["A1_merged","A2_resolved_issue",
        "A3_source_patch_nonempty","A4_problem_statement_nonempty","A5_test_patch_nonempty"])
sel=[r for r in pop if selected(r)]
def smd(a,b):
    va=st.variance(a) if len(a)>1 else 0; vb=st.variance(b) if len(b)>1 else 0
    s=math.sqrt(((len(a)-1)*va+(len(b)-1)*vb)/max(len(a)+len(b)-2,1)) or 1e-9
    return (st.mean(b)-st.mean(a))/s
def boot(pop,fn,reps=4000,seed=20260908):
    rng=random.Random(seed); repos=sorted({r["repo"] for r in pop})
    by={rp:[r for r in pop if r["repo"]==rp] for rp in repos}; out=[]
    for _ in range(reps):
        P=[r for rp in (rng.choice(repos) for _ in repos) for r in by[rp]]
        Se=[r for r in P if selected(r)]
        if len(Se)<10: continue
        try: out.append(fn(P,Se))
        except Exception: pass
    out.sort(); return out[int(.05*len(out))],out[int(.95*len(out))]
print(f"population {len(pop)}  selected {len(sel)} ({len(sel)/len(pop):.1%})  repos {len({r['repo'] for r in pop})}\n")
print(f"{'':<26}{'pop':>8}{'sel':>8}{'SMD':>8}   90% CI (repo-cluster)      half-width  vs SESOI {SESOI}")
for nm,key,tf in [("P1 components","top_level_components_spanned",lambda v:v),
                  ("P2 net_loc log1p|.|","net_loc",lambda v:math.log1p(abs(v)))]:
    a=[tf(r[key]) for r in pop]; b=[tf(r[key]) for r in sel]; e=smd(a,b)
    lo,hi=boot(pop,lambda P,Se: smd([tf(r[key]) for r in P],[tf(r[key]) for r in Se]))
    hw=abs(hi-lo)/2
    print(f"{nm:<26}{st.mean(a):>8.2f}{st.mean(b):>8.2f}{e:>8.2f}   [{lo:+.3f}, {hi:+.3f}]      {hw:.3f}      {'PASS' if hw<=SESOI else 'FAIL'}")
print("\nP3: NOT COMPUTED — requires blinded two-rater Rule R label mapping.")
