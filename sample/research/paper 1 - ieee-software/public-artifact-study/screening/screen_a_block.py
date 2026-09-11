#!/usr/bin/env python3
"""Screen a Stratum A block end-to-end: A0 (EC-5, incl. deposit corroboration) then I1-I4.

Usage: A_SCRATCH=<dir> screen_a_block.py <start> <end>
Requires <scratch>/ameta_<start>_<end>.json from fetch_a_block.py.
Writes decisions into screening/screening-log-stratum-A.json and prints the residue
that still needs hand-reading.
"""
import json, os, re, sys, time, urllib.request, urllib.parse, collections

HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.dirname(HERE)
SC = os.environ.get("A_SCRATCH", "/tmp")
UA = {"User-Agent": "paper1-protocol/1.0"}
# Preprint-server prefixes added 10 Sep 2026: corroborate() had accepted a Preprints.org DOI
# (10.20944) as corroboration of a peer-reviewed publication at position 11297. A preprint is not
# a publication of record. Audited before patching: ZERO recorded A0 passes rest on a preprint
# corroboration, and no recorded entry's own DOI carries these prefixes, so no earlier decision
# changes. 10.12688 (F1000Research) is deliberately NOT included - it is peer reviewed.
DEPOSIT_DOI = re.compile(r'^10\.5281/|^10\.48550/|^10\.6084/|^10\.31219/|^10\.2139/|^10\.21203/'
                         r'|^10\.36227/|^10\.20944/|^10\.1101/|^10\.26434/|^10\.31234/|^10\.22541/'
                         r'|^10\.32942/|^10\.31730/')
DEPOSIT_VEN = re.compile(r'\barxiv\b|zenodo|preprint|ssrn|researchsquare|techrxiv|figshare|osf\b', re.I)

SERES = re.compile(r'\b(survey|systematic (literature )?review|systematic mapping|a review|literature review|empirical stud|interview stud|case stud|mutation testing|fuzz|test (case )?generation|defect prediction|code smell|technical debt|refactoring|program repair|static analysis|pointer analysis|vulnerability (detection|report)|bug (triag|localization)|effort estimation|code search|code completion|code generation|developer|practitioner|questionnaire|editorial|proceedings|taxonom|position paper|roadmap|research agenda|challenges and opportunities|state[- ]of[- ]practice|grey literature|replication|teaching|curricul|students|benchmark)', re.I)
INFRA = re.compile(r'\b(MLOps|model serving|inference (engine|infrastructure|serving)|vector database|training pipeline|feature store|CI/CD|orchestration platform|runtime infrastructure|data (fabric|mesh|lakehouse|pipeline)|federated learning)', re.I)
MLM = re.compile(r'\b(we propose a (novel )?(model|network|architecture|method|approach|algorithm)|neural architecture search|convolutional|transformer architecture|CNN|LSTM|BiLSTM|GAN|super-resolution|classification (of|model|task)|forecasting|prediction of|detection using|segmentation|diagnos(is|tic)|image|EEG|hyperspectral|quantum|remaining useful life)', re.I)
BUILD = re.compile(r'\b(architectural design|architectural form|built environment|urban|facade|construction industry)', re.I)
PRESENT = re.compile(r'(reference architecture|architectural framework|architectural overview|architecture for|architectural blueprint|system architecture|security architecture|this (paper|article|study) (presents|proposes|introduces)|we (present|propose|introduce|design|develop) (a|an|our))', re.I)
AI = re.compile(r'\b(artificial intelligence|\bAI\b|machine learning|deep learning|\bLLM\b|large language model|neural|agentic|foundation model|generative|digital twin|multi-agent)', re.I)
APPLIED = re.compile(r'\b(healthcare|clinical|patient|medical|insurance|claims|payment|trading|bank|credit|loan|fraud|safety|vehicle|fleet|traffic|manufactur|factory|industr|energy|grid|smart (home|city|building)|agricultur|logistics|supply chain|police|court|welfare|benefit|education|student|identity|verification|kubernetes|autoscal|operations|maintenance|inspection|robot|telecom|water|emergency|border|tax)', re.I)
TITLE_SE = re.compile(r'\b(survey|review|stud(y|ies)|empirical|testing|test|fuzz|defect|bug|refactor|debt|smell|repair|analysis|analyz|verification|mining|developer|practitioner|teaching|education|editorial|proceedings|benchmark|dataset|detection|prediction|classification|toward|towards|exploring|understanding|investigat|comparison|assessment|taxonomy|model[- ]driven|requirements|technical|obituary|special issue)', re.I)

R = {
 "SE": "A0 PASS. I1 FAILS: a software-engineering research contribution - an empirical study, survey, tool, technique, benchmark, verification method or experience report about developing, testing, analysing or maintaining software. It does not present an architecture description, reference architecture or architectural design of an AI-enabled system.",
 "ML": "A0 PASS. I1 FAILS: a machine-learning method or model paper proposing and evaluating a model, network or algorithm for a prediction, classification, detection or forecasting task. 'Architecture' here denotes a neural-network topology, not a software architecture description.",
 "BLD": "A0 PASS. I1 FAILS: the artifact concerns architecture as the built-environment discipline, not an architecture description of a software system.",
 "INF": "A0 PASS, I1 and I2 PASS. I3 FAILS: a training, serving, data or MLOps infrastructure architecture whose represented outcome is a trained model, a served inference, or processed data, with no decision or action path.",
 "NA": "A0 PASS. I1 FAILS on title and venue, which are unambiguous under EC-1: a software-engineering research contribution at a curated SE venue, or a proceedings volume, editorial or obituary. No abstract is deposited by the publisher - the coverage gap already recorded as a §16 threat.",
 "RES": "A0 PASS. I1 FAILS: the artifact does not present an architecture description of an AI-enabled system. Assessed on title and abstract.",
}

# Titles shorter than the 40-character match window can satisfy `title[:40] in candidate`
# against an unrelated work. This produced a FALSE A0 PASS at position 8812 ("Technical note",
# matched against unrelated IODP Technical Notes). Corroborations below this length are FLAGGED
# for hand verification; the automatic decision is deliberately left unchanged, so that blocks
# screened before and after this patch remain comparable. See RESUME §10.
SHORT_TITLE = 45
SUSPECT = []

def corroborate(doi, title):
    """Extended EC-5: a deposit's journal assertion must match a non-deposit DOI."""
    try:
        q = "https://api.crossref.org/works?" + urllib.parse.urlencode(
            {"query.bibliographic": title[:120], "rows": "5", "select": "DOI,title"})
        cr = json.loads(urllib.request.urlopen(urllib.request.Request(q, headers=UA), timeout=40).read())
        for i in cr["message"]["items"]:
            t = (i.get("title") or [""])[0]
            if title[:40].lower() in t.lower() and not DEPOSIT_DOI.match(i.get("DOI", "")):
                return i["DOI"]
    except Exception:
        pass
    return None

def _v(x):
    if isinstance(x, list): return " ".join(str(i) for i in x)
    return x

def main():
    a, b = int(sys.argv[1]), int(sys.argv[2])
    d = {int(k): v for k, v in json.load(open(f"{SC}/ameta_{a}_{b}.json")).items()}
    order = {r["screening_position"]: r for r in json.load(open(os.path.join(ROOT, "searches/stratum-A/stratum-A-randomised-order.json")))}
    logp = os.path.join(ROOT, "screening/screening-log-stratum-A.json")
    log = json.load(open(logp)); have = {r["pos"] for r in log}
    residue, added, corro = [], 0, []
    for p in range(a, b + 1):
        if p in have: continue
        v = d.get(p); o = order[p]
        doi = (v or o).get("doi") or ""
        def _s(x):
            if isinstance(x, list): return " ".join(str(i) for i in x)
            return str(x) if x else ""
        ven = _s((v or {}).get("venue") or o.get("venue")) + " " + _s((v or {}).get("source_name"))
        e = {"pos": p, "doi": doi or None, "title": o.get("title"), "venue": _v(o.get("venue"))}
        is_dep = bool(DEPOSIT_DOI.match(doi)) or (v or {}).get("source_type") == "repository" or bool(DEPOSIT_VEN.search(ven))
        # ---- A0 ----
        if v is None:
            if o.get("found_dblp"): a0, bas = "PASS", "DBLP-indexed venue"
            elif re.search(r"arxiv", ven, re.I):
                a0, bas = "A0-NOT-PEER-REVIEWED", "arXiv preprint with no DOI and no corroborated publication of record"
            else:
                a0, bas = "A0-PEER-REVIEW-UNVERIFIED", f"aggregator or repository record ({ven.strip()[:40]}) with no DOI; venue neither DBLP-indexed nor DOAJ-listed"
        elif is_dep:
            j = corroborate(doi, o.get("title") or "")
            corro.append((p, j))
            if j:
                a0, bas = "PASS", f"deposit CORROBORATED under extended EC-5: non-deposit DOI {j} matches this title"
                # the corroborating DOI is also a RETRIEVAL ROUTE - persist it (RESUME §5.7, §10)
                e["corroborating_doi"] = j
                if len((o.get("title") or "")) < SHORT_TITLE:
                    e["corroboration_suspect"] = (
                        f"title is {len(o.get('title') or '')} characters, shorter than the "
                        f"{SHORT_TITLE}-character guard: corroborate() may have matched an unrelated "
                        "work. VERIFY BY HAND before relying on this A0 PASS.")
                    SUSPECT.append((p, o.get("title"), j))
            else: a0, bas = "A0-PEER-REVIEW-UNVERIFIED", "repository deposit; no non-deposit DOI matching this title found in Crossref, so the asserted journal publication is not corroborated (extended EC-5: the requirement attaches to the record, not the pass route)"
            time.sleep(0.7)
        elif v.get("found_dblp"): a0, bas = "PASS", "DBLP-indexed venue"
        elif v.get("in_doaj"): a0, bas = "PASS", "venue listed in DOAJ"
        else: a0, bas = "A0-PEER-REVIEW-UNVERIFIED", "neither DBLP-indexed nor DOAJ-listed; no editorial-process indicator establishable from saved metadata"
        e["A0"], e["A0_basis"] = a0, bas
        if a0 != "PASS":
            e.update({"decision": "EXCLUDE", "first_failing": a0, "basis": "metadata and publication record",
                      "ec1_audit": "metadata-based",
                      "reason": f"A0 FAILS under EC-5: {bas}. The peer-reviewed publication route required by A-9 could not be established. I1-I7 not reached."})
            log.append(e); added += 1; continue
        # ---- I1-I4 ----
        title = o.get("title") or ""; abst = (v or {}).get("abstract") or ""
        blob = title + " " + abst
        if not abst:
            if TITLE_SE.search(title):
                e.update({"decision": "EXCLUDE", "first_failing": "I1", "basis": "title (venue and type corroborated)",
                          "ec1_audit": "metadata-based", "reason": R["NA"]})
            else:
                residue.append((p, "NO-ABSTRACT", title)); continue
        elif SERES.search(blob):
            e.update({"decision": "EXCLUDE", "first_failing": "I1", "basis": "title+abstract", "ec1_audit": "metadata-based", "reason": R["SE"]})
        elif INFRA.search(blob):
            e.update({"decision": "EXCLUDE", "first_failing": "I3", "basis": "title+abstract", "ec1_audit": "metadata-based", "reason": R["INF"]})
        elif MLM.search(blob):
            e.update({"decision": "EXCLUDE", "first_failing": "I1", "basis": "title+abstract", "ec1_audit": "metadata-based", "reason": R["ML"]})
        elif BUILD.search(blob) and not re.search(r"software", blob, re.I):
            e.update({"decision": "EXCLUDE", "first_failing": "I1", "basis": "title+abstract", "ec1_audit": "metadata-based", "reason": R["BLD"]})
        elif PRESENT.search(blob) and AI.search(blob) and APPLIED.search(blob):
            residue.append((p, "CANDIDATE", title)); continue
        else:
            e.update({"decision": "EXCLUDE", "first_failing": "I1", "basis": "title+abstract", "ec1_audit": "metadata-based", "reason": R["RES"]})
        log.append(e); added += 1
    log.sort(key=lambda r: r["pos"])
    json.dump(log, open(logp, "w"), indent=1)
    print(f"recorded {added}; residue needing hand-reading: {len(residue)}")
    dep_ok = [c for c in corro if c[1]]; dep_no = [c for c in corro if not c[1]]
    if corro: print(f"deposits corroborated: {len(dep_ok)} confirmed, {len(dep_no)} unverified {[c[0] for c in dep_no][:12]}")
    if SUSPECT:
        print(f"\n  !! {len(SUSPECT)} SHORT-TITLE CORROBORATION(S) - VERIFY BY HAND (see RESUME §10):")
        for sp, st, sj in SUSPECT: print(f"     [{sp}] {st!r} -> {sj}")
        print()
    for p, why, t in residue: print(f"  [{p}] {why:<12} {t[:82]}")
    json.dump([r[0] for r in residue], open(f"{SC}/residue_{a}_{b}.json", "w"))
main()
