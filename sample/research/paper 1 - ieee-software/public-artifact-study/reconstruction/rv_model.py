#!/usr/bin/env python3
"""Reasoning Viewpoint reconstruction instrument — §11a.2.

Builds a reconstructed reasoning view as a typed directed graph over the six elements of
reasoning-viewpoint-spec.md §3 under the nine relations of §4, and checks the §5 conformance
constraints R1-R5 as path queries.

The point of the instrument is §11a.3: it mechanically separates the two failure modes that
must never be conflated.

  ABSENT   a required property or relation is missing because THE SOURCE DOES NOT SUPPLY IT.
           Not a viewpoint failure. A finding about the architecture description (RQ2).
  DISTORT  the fact IS in the source but the metamodel can only carry it by distorting the
           semantics of an element, relation or property. A viewpoint expressiveness failure,
           reported against the author's interest.
  EXTEND   the artifact needed a new element, relation or property. A generality limitation.

Write ABSENT as the property value; never invent a value to make a view conform.
"""
import json, sys, os

ELEMENTS = ("participant","contribution","evidence","authority","containment_boundary","outcome")
ABSENT   = "⊥ABSENT"          # source does not supply it

REQUIRED = {
 "participant":          ("kind","accountability","identity"),
 "contribution":         ("epistemicStatus",),
 "evidence":             ("provenance","asAt"),
 "authority":            ("level","limit","grantedBy"),
 "containment_boundary": ("kind","determinism","bypassable"),
 "outcome":              ("consequence","committedTo","accountableParticipant"),
}
DOMAINS = {
 "participant.kind":            ("human","model","deterministic-service","knowledge-source"),
 "participant.accountability":  ("none","operational","delegated-decision","statutory-professional"),
 "contribution.epistemicStatus":("assertion","retrievedFact","inference","estimate","judgment","constraint"),
 "contribution.revisability":   ("revisable","final-within-decision","immutable"),
 "authority.level":             ("advisory","binding","delegated","determinative"),
 "containment_boundary.kind":   ("policy-enforcement","decision-rule","transaction-boundary","human-approval"),
 "containment_boundary.determinism":("deterministic","accountable-human"),
}
# §3.2 D5 applicability matrix: prohibited / required / optional
APPLIC = {
 "assertion":    {"confidence":"prohibited","validAt":"optional","revisability":"final-within-decision"},
 "retrievedFact":{"confidence":"prohibited","validAt":"required","revisability":"final-within-decision"},
 "inference":    {"confidence":"optional","validAt":"required-if-reliesOn","revisability":"revisable"},
 "estimate":     {"confidence":"required","validAt":"required-if-reliesOn","revisability":"revisable"},
 "judgment":     {"confidence":"optional","validAt":"required-if-reliesOn","revisability":"revisable"},
 "constraint":   {"confidence":"prohibited","validAt":"required","revisability":"immutable"},
}
RELATIONS = {           # relation: (domain kinds, range kinds)
 "produces":       (("participant",),("contribution",)),
 "reliesOn":       (("contribution",),("evidence",)),
 "contributesTo":  (("contribution",),("contribution","outcome")),
 "constrains":     (("contribution",),("contribution","outcome")),
 "holdsAuthority": (("participant",),("authority",)),
 "governs":        (("authority",),("contribution","outcome")),
 "mayOverride":    (("participant",),("contribution",)),
 "escalatesTo":    (("participant","contribution"),("participant",)),
 "passesThrough":  (("contribution","outcome"),("containment_boundary",)),
}
NONDET = ("inference","estimate","judgment")
EVIDENCE_DEPENDENT = ("retrievedFact","inference","estimate","judgment")

class View:
    def __init__(self, doc):
        self.doc = doc
        self.id  = doc["artifact_id"]
        self.el  = {}
        for kind in ELEMENTS:
            for e in doc.get("view",{}).get(kind,[]):
                if e["id"] in self.el: raise ValueError(f"duplicate element id {e['id']}")
                e["_kind"]=kind; self.el[e["id"]]=e
        self.rel = doc.get("view",{}).get("relations",[])
    def kind(self,i): return self.el[i]["_kind"] if i in self.el else None
    def out(self,r,s): return [t for (rr,ss,t) in self._triples() if rr==r and ss==s]
    def _triples(self):
        for x in self.rel: yield (x["rel"], x["from"], x["to"])
    def reaches_outcome(self, cid):
        """c contributesTo* o : Outcome"""
        seen,stack={cid},[cid]
        while stack:
            n=stack.pop()
            for t in self.out("contributesTo",n)+self.out("constrains",n):
                if self.kind(t)=="outcome": return True
                if t not in seen: seen.add(t); stack.append(t)
        return False

    # ---- structural validation (is this a well-formed view at all?) ----
    def structure_errors(self):
        errs=[]
        for i,e in self.el.items():
            for p in REQUIRED[e["_kind"]]:
                if p not in e: errs.append(f"{i}: missing required property '{p}' (use ABSENT if the source is silent)")
            for p,v in e.items():
                key=f"{e['_kind']}.{p}"
                if key in DOMAINS and v!=ABSENT and v not in DOMAINS[key]:
                    errs.append(f"{i}: {p}={v!r} outside domain {DOMAINS[key]}")
            if e["_kind"]=="contribution":
                st=e.get("epistemicStatus")
                if st in APPLIC:
                    rule=APPLIC[st]
                    if rule["confidence"]=="prohibited" and e.get("confidence") not in (None,ABSENT):
                        errs.append(f"{i}: confidence prohibited on epistemicStatus={st}")
                    if rule["confidence"]=="required" and "confidence" not in e:
                        errs.append(f"{i}: confidence required on epistemicStatus={st} (use ABSENT if the source is silent)")
                    if rule["validAt"]=="required" and "validAt" not in e:
                        errs.append(f"{i}: validAt required on epistemicStatus={st} (use ABSENT if the source is silent)")
                    if rule["validAt"]=="required-if-reliesOn" and self.out("reliesOn",i) and "validAt" not in e:
                        errs.append(f"{i}: validAt required (epistemicStatus={st} with reliesOn) — use ABSENT if the source is silent")
        for x in self.rel:
            r,s,t=x["rel"],x["from"],x["to"]
            if r not in RELATIONS: errs.append(f"unknown relation {r!r}"); continue
            dk,rk=RELATIONS[r]
            if self.kind(s) not in dk: errs.append(f"{r}: domain {s} is {self.kind(s)}, expected {dk}")
            if self.kind(t) not in rk: errs.append(f"{r}: range {t} is {self.kind(t)}, expected {rk}")
            if r=="constrains":
                if self.el.get(s,{}).get("epistemicStatus")!="constraint":
                    errs.append(f"constrains: {s} must have epistemicStatus=constraint (§4)")
        return errs

    # ---- §5 conformance, with the ABSENT/DISTORT split ----
    def conformance(self):
        out={}
        # R1
        f=[]
        for i,e in self.el.items():
            if e["_kind"]=="contribution" and self.reaches_outcome(i):
                if not [s for (r,s,t) in self._triples() if r=="produces" and t==i]:
                    f.append({"clause":"R1 producer","element":i,"cause":"ABSENT"})
        for i,e in self.el.items():
            if e["_kind"]=="outcome":
                ap=e.get("accountableParticipant")
                if ap==ABSENT: f.append({"clause":"R1 accountable participant","element":i,"cause":"ABSENT"})
                elif ap in self.el and self.el[ap].get("accountability")=="none":
                    f.append({"clause":"R1 accountable participant","element":i,
                              "cause":"ABSENT","note":"named participant carries accountability=none"})
        out["R1"]=f
        # R2
        f=[]
        for i,e in self.el.items():
            if e["_kind"]!="contribution" or e.get("epistemicStatus") not in EVIDENCE_DEPENDENT: continue
            ev=self.out("reliesOn",i)
            if not ev: f.append({"clause":"R2 reliesOn","element":i,"cause":"ABSENT"}); continue
            for v in ev:
                for p in ("provenance","asAt"):
                    if self.el[v].get(p)==ABSENT:
                        f.append({"clause":f"R2 evidence.{p}","element":v,"via":i,"cause":"ABSENT"})
        out["R2"]=f
        # R3a / R3b
        f=[]
        for i,e in self.el.items():
            if e["_kind"]!="contribution" or not self.reaches_outcome(i): continue
            prods=[s for (r,s,t) in self._triples() if r=="produces" and t==i]
            lic=False
            for p in prods:
                for a in self.out("holdsAuthority",p):
                    for g in self.out("governs",a):
                        if g==i or self.kind(g)=="outcome": lic=True
            if not lic: f.append({"clause":"R3a authority coverage","element":i,"cause":"ABSENT"})
        for x in self.rel:
            if x["rel"]!="mayOverride": continue
            p,c=x["from"],x["to"]; lic=False
            for a in self.out("holdsAuthority",p):
                if c in self.out("governs",a): lic=True
            if not lic: f.append({"clause":"R3 mayOverride licensed","element":f"{p}->{c}","cause":"ABSENT"})
        for i,e in self.el.items():
            if e["_kind"]=="authority" and e.get("limit")==ABSENT:
                f.append({"clause":"R3 authority.limit","element":i,"cause":"ABSENT"})
        out["R3"]=f
        # R4
        f=[]
        for i,e in self.el.items():
            if e["_kind"]!="contribution": continue
            if e.get("epistemicStatus") in NONDET and self.reaches_outcome(i):
                if not self.out("passesThrough",i):
                    f.append({"clause":"R4 containment","element":i,"cause":"ABSENT"})
        out["R4"]=f
        # R5
        f=[]
        for i,e in self.el.items():
            if e["_kind"]!="outcome": continue
            # evidential path, walking contributesTo/constrains backwards from the outcome
            back={}
            for (r,s,t) in self._triples():
                if r in ("contributesTo","constrains"): back.setdefault(t,[]).append(s)
            seen,stack=set(),[i]
            while stack:
                n=stack.pop()
                for s in back.get(n,[]):
                    if s not in seen: seen.add(s); stack.append(s)
            for c in seen:
                if self.el[c].get("validAt")==ABSENT:
                    f.append({"clause":"R5 evidential path validAt","element":c,"via":i,"cause":"ABSENT"})
                for v in self.out("reliesOn",c):
                    if self.el[v].get("asAt")==ABSENT:
                        f.append({"clause":"R5 evidential path asAt","element":v,"via":i,"cause":"ABSENT"})
            committing=[c for c in seen if i in self.out("contributesTo",c)+self.out("constrains",c)]
            for c in committing:
                prods=[s for (r,s,t) in self._triples() if r=="produces" and t==c]
                if not any(self.out("holdsAuthority",p) for p in prods):
                    f.append({"clause":"R5 authority path","element":c,"via":i,"cause":"ABSENT"})
        out["R5"]=f
        return out

SEVEN = ("source_architecture_facts","mapping","reconstructed_view_note",
         "facts_not_representable","information_viewpoint_requires_source_lacks",
         "extensions_needed","ambiguities")

def check(path):
    doc=json.load(open(path,encoding="utf-8"))
    v=View(doc)
    errs=v.structure_errors()
    missing=[k for k in SEVEN if k not in doc]
    return v,errs,missing,v.conformance(),doc

if __name__=="__main__":
    rc=0
    for p in sys.argv[1:]:
        v,errs,missing,conf,doc=check(p)
        print("="*94); print(v.id, f"({os.path.basename(p)})")
        if missing: print("  !! missing §11a.2 items:",missing); rc=1
        if errs:
            print("  !! structural errors:"); [print("     -",e) for e in errs]; rc=1
        if not errs and not missing: print("  structure OK;", len(v.el),"elements,",len(v.rel),"relations")
        for k in ("R1","R2","R3","R4","R5"):
            fails=conf[k]
            print(f"  {k}: {'CONFORMS' if not fails else str(len(fails))+' failure(s)'}",
                  "" if not fails else "— "+"; ".join(f"{x['clause']}@{x['element']}[{x['cause']}]" for x in fails[:4])
                  +(" …" if len(fails)>4 else ""))
        d=doc.get("expressiveness",{})
        print(f"  DISTORT: {len(d.get('distortions',[]))}   EXTEND: {len(d.get('extensions',[]))}")
    sys.exit(rc)
