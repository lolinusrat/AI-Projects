import re,html,sys
def fields(aid):
    t=open(f"coding/text/{aid}.txt",encoding="utf-8",errors="replace").read()
    L=[x.strip() for x in t.split('\n') if x.strip()]
    out={}
    for j,l in enumerate(L):
        m=re.match(r'^(\d+(?:\.\d+)*)\s*[-–]\s*(.+)$',l) or re.match(r'^(\d+\.\d+)\s+([A-Z].+)$',l)
        if not m: continue
        body=[]
        for k in range(j+1,min(j+9,len(L))):
            if re.match(r'^\d+(?:\.\d+)*\s*[-–]\s',L[k]) or L[k].startswith("Tier"): break
            body.append(L[k])
        if body: out[m.group(1)+" "+m.group(2)[:46]]=" | ".join(body)
    return out
if __name__=="__main__":
    KEY=re.compile(r'(system architecture|model architecture|process integration|integration into|provided information|human (review|decisions)|system-level|scope|type of model|detailed description|maintenance|impact assessment|risk|data)',re.I)
    for aid in sys.argv[1:]:
        print("="*96); print(aid)
        for k,v in fields(aid).items():
            if KEY.search(k): print(f"  [{k}] {v[:330]}")
