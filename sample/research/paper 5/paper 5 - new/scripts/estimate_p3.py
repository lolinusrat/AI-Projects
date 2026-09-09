"""Rule R'5 estimator: stratum-weighted bugfix risk ratio, repo-clustered CI.
Inputs: rprime_key.json (item -> repo/pr/selected, held separately from raters)
        rprime_worksheet_completed.csv (rater_1, rater_2, adjudicated)
Design-based: every stratum is sampled, so coverage does not depend on
project labelling practice and the A2 confound is removed."""
import json,csv,random,sys,collections,math
KEY,DONE,SESOI_RR=sys.argv[1],sys.argv[2],1.25
key={k["item_id"]:k for k in json.load(open(KEY))["key"]}
cell_sizes=json.load(open(KEY))["cell_sizes"]

lab={}; k1={}; k2={}
for row in csv.DictReader(open(DONE)):
    i=row["item_id"]; a=(row["rater_1_change_type"] or "").strip().lower()
    b=(row["rater_2_change_type"] or "").strip().lower()
    adj=(row["adjudicated"] or "").strip().lower()
    if a: k1[i]=a
    if b: k2[i]=b
    final=adj or (a if a==b else "")
    if final: lab[i]=final

# Cohen's kappa on the two raters
both=[i for i in k1 if i in k2]
if both:
    cats=sorted(set(k1[i] for i in both)|set(k2[i] for i in both))
    po=sum(k1[i]==k2[i] for i in both)/len(both)
    pe=sum((sum(k1[i]==c for i in both)/len(both))*(sum(k2[i]==c for i in both)/len(both)) for c in cats)
    kappa=(po-pe)/(1-pe) if pe<1 else float("nan")
    print(f"rater agreement: n={len(both)}  raw={po:.3f}  Cohen's kappa={kappa:.3f}")
    print(f"unresolved after adjudication: {sum(1 for i in both if i not in lab)}")

def rate(items):
    """Stratum-weighted bugfix rate over (repo,selected) cells."""
    num=den=0.0
    bycell=collections.defaultdict(list)
    for i in items:
        k=key[i]; bycell[(k['repo'],k['selected'])].append(lab[i]=="bugfix")
    for (rp,s),vals in bycell.items():
        N=cell_sizes.get(f"{rp}|{'selected' if s else 'not_selected'}",0)
        if not vals or not N: continue
        num += N*(sum(vals)/len(vals)); den += N
    return num/den if den else float("nan")

labelled=[i for i in lab if i in key]
sel=[i for i in labelled if key[i]["selected"]]
pop=labelled                                   # population = all cells, weighted
def rr(items):
    s=[i for i in items if key[i]["selected"]]
    return rate(s)/rate(items) if rate(items) else float("nan")

repos=sorted({key[i]["repo"] for i in labelled})
by=collections.defaultdict(list)
for i in labelled: by[key[i]["repo"]].append(i)
rng=random.Random(20260909); boot=[]
for _ in range(4000):
    draw=[i for rp in (rng.choice(repos) for _ in repos) for i in by[rp]]
    try:
        v=rr(draw)
        if v==v: boot.append(v)
    except Exception: pass
boot.sort()
lo,hi=boot[int(.05*len(boot))],boot[int(.95*len(boot))]
point=rr(labelled); hw=abs(hi-lo)/2
print(f"\nP3 bugfix risk ratio (selected vs population, stratum-weighted)")
print(f"  point {point:.3f}   90% CI [{lo:.3f}, {hi:.3f}]   half-width {hw:.3f}")
print(f"  gate: half-width <= {SESOI_RR-1:.2f} in RR units -> {'PASS' if hw<=(SESOI_RR-1) else 'FAIL'}")
