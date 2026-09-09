"""E3: per-criterion exclusion. Which work does each A-attr criterion remove?
Staged; run only after the §9 gate is applied."""
import json,glob,sys,collections,statistics as st,math
rows=[json.loads(l) for f in sorted(glob.glob(sys.argv[1]+"/*.jsonl")) for l in open(f)]
pop=[r for r in rows if not r["author_is_bot"] and r["top_level_components_spanned"]>0]
CR=["A1_merged","A2_resolved_issue","A3_source_patch_nonempty","A4_problem_statement_nonempty","A5_test_patch_nonempty"]
print(f"population {len(pop)}\n")
print(f"{'criterion':<34}{'excludes':>10}{'share':>8}   excluded-work profile (components / log net_loc)")
for c in CR:
    ex=[r for r in pop if not r["criterion_vector_A"][c]]
    if not ex: print(f"{c:<34}{0:>10}{0:>8.1%}"); continue
    comp=st.mean(r["top_level_components_spanned"] for r in ex)
    loc=st.mean(math.log1p(abs(r["net_loc"])) for r in ex)
    print(f"{c:<34}{len(ex):>10}{len(ex)/len(pop):>8.1%}   {comp:.2f} / {loc:.2f}")
allc=st.mean(r["top_level_components_spanned"] for r in pop)
allloc=st.mean(math.log1p(abs(r["net_loc"])) for r in pop)
print(f"{'(whole population)':<34}{len(pop):>10}{1.0:>8.1%}   {allc:.2f} / {allloc:.2f}")
print("\nrepositories with zero selected PRs (structural exclusion):")
for rp in sorted({r['repo'] for r in pop}):
    P=[r for r in pop if r['repo']==rp]
    s=sum(1 for r in P if all(r["criterion_vector_A"].values()))
    if s==0: print(f"  {rp}  (n={len(P)})")
