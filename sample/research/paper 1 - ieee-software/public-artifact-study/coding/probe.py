import re,sys
def probe(aid,pats,n=3,w=170,pre=110):
    t=re.sub(r'\s+',' ',open(f"coding/text/{aid}.txt",encoding="utf-8",errors="replace").read())
    print("="*100); print(aid, f"({len(t)} chars)")
    for p in pats:
        ms=list(re.finditer(p,t,re.I))
        print(f"--- {p}  [{len(ms)} hits]")
        for m in ms[:n]: print("   …"+t[max(0,m.start()-pre):m.end()+w]+"…")
if __name__=="__main__":
    aid=sys.argv[1]; probe(aid,sys.argv[2:])
