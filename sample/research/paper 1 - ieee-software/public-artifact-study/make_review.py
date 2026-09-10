#!/usr/bin/env python3
"""Generate REVIEW.md — the human checking sheet.

Derived entirely from the screening logs and freeze records, which remain
authoritative. In-corpus inclusions are those at or below each stratum's
stopping position; inclusions found beyond it are listed separately and are
NOT part of the corpus (see A-12 and the C-778 precedent).
"""
import json, os, collections, textwrap

L = {s: json.load(open(f'screening/screening-log-stratum-{s}.json')) for s in "ABCD"}
STOP = {"A": None, "B": 2052, "C": 766, "D": 361}
FRAME = {"A": 14683, "B": 8025, "C": 4996, "D": 361}
TARGET = {"A": 12, "B": 8, "C": 12, "D": 8}
OUTCOME = {"A": "IN PROGRESS — resume at 451", "B": "target met",
           "C": "target met", "D": "SHORTFALL, frame exhausted"}

def incs(s, in_corpus=True):
    r = sorted([x for x in L[s] if x['decision'] == 'INCLUDE'], key=lambda x: x['pos'])
    st = STOP[s]
    if st is None:
        # no stopping position yet: every inclusion is in-corpus, none is beyond
        return r if in_corpus else []
    return [x for x in r if x['pos'] <= st] if in_corpus else [x for x in r if x['pos'] > st]

o = []; w = o.append
w("# REVIEW — human checking sheet\n\n")
w("**Generated 9 September 2026.** One file to check the screening decisions without reading 2 MB of JSON.\n")
w("Derived from the screening logs and freeze records, which remain authoritative.\n")
w("Regenerate with `python3 make_review.py`.\n\n---\n\n")
w("## 0. How to use this\n\nThree things need a human, in this order:\n\n")
w("1. **§2 — the corpus.** Check each inclusion. These carry into R1–R5 coding, so an error here propagates.\n")
w("2. **§3 — the unresolved marginal cluster.** Five cases that must be decided *together*. Not yet decided.\n")
w("3. **§4 — the judgment calls.** Clarifications and amendments that set thresholds. Reject one and everything downstream needs revisiting.\n\n")
w("§5 is what is deliberately not done yet. §6 is the exclusion arithmetic.\n\n---\n\n## 1. State\n\n")
w("| stratum | frame | screened | stop | in corpus | target | outcome |\n|---|--:|--:|--:|--:|--:|---|\n")
for s in "ABCD":
    w(f"| {s} | {FRAME[s]:,} | {len(L[s]):,} | {STOP[s] or '—'} | **{len(incs(s))}** | {TARGET[s]} | {OUTCOME[s]} |\n")
tot = sum(len(incs(s)) for s in "ABCD")
w(f"\n**Corpus: {tot} of a target 40, floor 30.** A must contribute at least {max(0,30-tot)} more to clear the floor.\n\n")
beyond = [(s, x) for s in "ABCD" for x in incs(s, in_corpus=False)]
if beyond:
    w(f"**{len(beyond)} further inclusions were found beyond a stopping position and are NOT in the corpus** ")
    w("(A-12: the repaired randomisation governs; C-778 precedent):\n\n")
    for s, x in beyond:
        w(f"- {x.get('artifact_id') or '?'} · {s}/{x['pos']} · {(x.get('title') or x.get('repo') or x.get('url') or '')[:80]}\n")
    w("\n")
w("---\n\n## 2. The corpus — check each of these\n")
for s in "ABCD":
    ii = incs(s)
    w(f"\n### Stratum {s} — {len(ii)} artifact{'s' if len(ii) != 1 else ''}\n\n")
    for r in ii:
        aid = r.get('artifact_id') or f"{s}/{r['pos']}"
        cap = "captured" if os.path.isdir(f"corpus/{aid}") else "**NOT CAPTURED**"
        title = (r.get('title') or r.get('repo') or '')[:110]
        url = r.get('url') or (f"https://doi.org/{r['doi']}" if r.get('doi') else '')
        w(f"**{aid}** · pos {r['pos']} · {cap}\n\n- {title}\n")
        if url: w(f"- `{url}`\n")
        w(f"- {textwrap.shorten((r.get('reason') or '').replace(chr(10),' '), width=1600, placeholder=' …')}\n\n")
w("---\n\n## 3. UNRESOLVED — the marginal cluster\n\n")
w("These five are one adjudication, not five. All are caseload prioritisation: an AI output about a\n")
w("*named person* determines who a caseworker contacts and when, and each record disclaims that the\n")
w("tool 'decides'. **Decide them together.** The decision needs an operational line between *output\n")
w("available as context* and *output contributing to a represented consequential decision or action*.\n\n")
w("| case | current | what it is |\n|---|---|---|\n")
w("| B-459 | **IN** | Bristol CC NEET model — risk score about a child aged 4–16 contributing to whether support is offered |\n")
w("| B-1898 | **IN** | DWP Urgent Journal Messages — ML flags a claimant message that may indicate risk of harm, for faster response |\n")
w("| B-2052 | **IN** | Camden RentSense — predicts which tenants may not pay rent; prioritised contact list |\n")
w("| C-057 | **beyond stop** | Problematic betting and gaming — ML risk score per wager driving player-protection intervention |\n")
w("| B/454 | **OUT (I3)** | DVSA MOT Risk Rating — ML RAG rating prioritising which garages to visit |\n\n")
w("**Why 454 is out and the others in:** its subject is a *business* not a person, the outcome is the\n")
w("*ordering* of routine visits every station receives anyway, and §3.1 explicitly narrows it. That\n")
w("line is thin, and is the thing to check.\n\n---\n\n")
w("## 4. Judgment calls that set thresholds\n\n")
w("Each was recorded **before** the decisions it governs. Affected counts given.\n\n")
w("| ref | what it fixes | affects |\n|---|---|---|\n")
w("| `records/execution-clarification-EC3-ATRS-records.md` | Whether a UK Algorithmic Transparency Record is an architecture description or a model card. Records describing the tool *inside a workflow* pass I1; ones answering the fields abstractly fail. I4 does the substantive work. | all 8 Stratum B inclusions |\n")
w("| `records/execution-clarification-EC5-A0-evidence.md` | What establishes A0's peer-review route: DBLP, or DOAJ, or ISSN/DOI **plus** editorial-process markers. ISSN alone insufficient; venue prestige explicitly not the test. | removed **151 of 400** A candidates before I1 |\n")
w("| `records/execution-clarification-EC4-capture-failure-vs-I7.md` | Separates 'not publicly retrievable' (I7) from 'publicly retrievable but uncapturable here' (§6.5). | 13 I7-ACCESS + 7 capture failures in A |\n")
w("| `records/execution-clarification-EC2-stratum-D-instrument-corrections.md` | Two measurement defects in the D frame checker, corrected and re-screened under unchanged criteria. | 10 D repositories recovered from a false 'no architecture document' |\n")
w("| `records/execution-clarification-EC1-screening-evidence.md` | Title/URL-only exclusion permitted only where unambiguous; ambiguity resolves to retrieval; inclusions never decided on title. | every stratum |\n")
w("| `records/amendment-A13.md` | §11a reconstruction draw under stratum availability, with a frozen reallocation rule. | the 8-artifact draw: A=2, B=2, C=3, D=1 |\n")
w("| `records/amendment-A14.md` | 40 is the planned maximum, not a required achieved sample; floor 30 stands. | how the corpus is reported |\n\n")
w("---\n\n## 5. Deliberately not done\n\n")
missing = [f"{r.get('artifact_id')}" for s in "ABCD" for r in incs(s)
           if not os.path.isdir(f"corpus/{r.get('artifact_id')}")]
w(f"- **Uncaptured inclusions: {', '.join(missing) if missing else 'none'}.** §6.5 requires capture before corpus freeze.\n")
w("- **The 13 `I7-ACCESS` exclusions are NOT relabelled.** EC-4 gives the rule; applied to all together after A closes, never selectively while A decides whether the corpus clears its floor.\n")
w("- **The marginal cluster in §3 is NOT resolved.**\n")
w("- **Stratum A is unfinished** — 450 of 14,683, resume at 451.\n")
w("- **No R1–R5 score exists for any artifact.** Screening and coding stay separate; the corpus freezes first.\n\n")
w("---\n\n## 6. Exclusion arithmetic\n\n")
for s in "ABCD":
    c = collections.Counter(r.get('first_failing') for r in L[s] if r['decision'] == 'EXCLUDE')
    w(f"- **{s}** ({sum(c.values()):,} excluded): " + ", ".join(f"{k} {v:,}" for k, v in c.most_common()) + "\n")
w("\n**Two shapes recur across strata — the emerging observation, to hold until coding:**\n\n")
w("- The clearest *consequential automated decision logic* often contains **no AI**: Student Loans postgraduate and Advanced Learner rules engines (sole decision tools for student finance in England/Wales), the Probation Service Effective Proposal Framework (Pre-Sentence Report proposals and licence conditions, mandatory for all practitioners), DESNZ Warm Homes grant eligibility, CQC fees, the Temenos Payments Hub.\n")
w("- The *AI-bearing* artifacts overwhelmingly fail I3 because the represented outcome is a response, an index, a trained model or a generated artefact: GOV.UK Chat, Ask HMRC online, Cabinet Office Assist ('not to be used as a decision-making tool'), Microsoft Foundry chat, GraphRAG, and in Stratum D essentially the whole framework and serving-infrastructure ecosystem.\n")
open('REVIEW.md', 'w').write(''.join(o))
print("REVIEW.md:", len(''.join(o)), "bytes")
