#!/usr/bin/env python3
import pathlib, re, sys
def edit(f, pairs):
    p=pathlib.Path(f); t=p.read_text(encoding="utf-8"); b=len(t.split())
    for old,new in pairs:
        pat=re.compile(r"\s+".join(map(re.escape, old.split())))
        t,n = pat.subn(lambda m: new, t, count=1)
        if not n: sys.exit(f"{f}: NOT FOUND -> {old[:60]}")
    p.write_text(t,encoding="utf-8"); print(f"  {f:26s} {b:5d} -> {len(t.split()):5d}")

# §VI — the per-source rates belong in Evaluation, not here
edit("draft-sections-5-7.md", [(
"""In the development corpus described in §8, 40% of the architecturally enforceable obligations were Class O. The figure characterises that corpus, not AI governance at large: it was purposively constructed, and the source mix moves it. The per-source pattern is the more informative result. They were concentrated: 71% of the agentic obligations sampled and 50% of the rights-based legal obligations, against 25% of the operational controls drawn from security and management standards. The reason is visible in the criterion. Agentic risks are about intent, objective, scope and trust — precisely the facts abstraction destroys — whereas operational controls are predominantly predicates over content properties, which reach a gateway intact.""",
"""Class O obligations concentrate where predicates range over intent, objective, scope and trust —
precisely the facts abstraction destroys — rather than over content properties, which reach a gateway
intact. §8.2 reports the rates by source.""")])

# §VIII — tighten the filter rationale (keep the terms), the refinements, the cases
edit("draft-section-8.md", [
("""The filter was written to select actions describing system or runtime controls rather than process obligations; it admitted roughly forty of the 211, of which eight were taken. We report the term list because it determines which actions entered consideration and is therefore part of the study's selection procedure rather than an implementation detail.""",
"""It admitted roughly forty of the 211, of which eight were taken. We report the terms because they
determine which actions entered consideration and are therefore part of the selection procedure."""),
("""The right to erasure applied to data memorised in model weights has no information deficit at all — the training registry knows precisely which data entered the model — and exposed the independent role of actuation. Explanation under GDPR Articles 15 and 22 proved neither renderable nor unrenderable but *approximable*, and produced the three-way epistemic split. A third refinement came from two obligations that were technically successes: purpose limitation and serious-incident reporting each carry two deficits of different causes, which is why the method applies per fact and the architecture composes.""",
"""The right to erasure applied to data memorised in model weights has no information deficit at all — the
training registry knows precisely which data entered the model — and exposed the independent role of
actuation. Explanation under GDPR Articles 15 and 22 proved neither renderable nor unrenderable but
*approximable*, producing the three-way epistemic split. A third refinement came from two obligations
that were technically successes: purpose limitation and serious-incident reporting each carry two
deficits of different causes, which is why the method applies per fact and composes."""),
("""**Google VPC Service Controls** was predicted to enforce at the network boundary on a destination predicate. The documentation confirms this and states that the perimeter does not inspect payload content: broad mediation with deliberately limited semantics, described by the vendor that built it, and unsolicited corroboration of the coupling argued in §4. **Microsoft Purview** was predicted to transport classification labels from the data layer into the AI interaction; the documentation confirms it, and the derived integrity obligation is discharged by binding the label to the content through Rights Management encryption — the transport recursion of §7.5 appearing in a shipped product. **Google Model Armor** was flagged as a probable gap *before* its documentation was read; the documentation confirms both the predicted placement and that it inspects the assembled prompt without distinguishing segments by provenance.""",
"""**Google VPC Service Controls** was predicted to enforce at the network boundary on a destination
predicate; the documentation confirms this and states that the perimeter does not inspect payload
content — broad mediation with deliberately limited semantics, described by the vendor that built it.
**Microsoft Purview** was predicted to transport classification labels from the data layer into the AI
interaction; the documentation confirms it, and the derived integrity obligation is discharged by
binding the label to the content through Rights Management encryption, the transport recursion of §7.5
in a shipped product. **Google Model Armor** was flagged as a probable gap *before* its documentation
was read; the documentation confirms the predicted placement and that it inspects the assembled prompt
without distinguishing segments by provenance."""),
])

# §IX — tighten without losing any of the three principles
edit("draft-section-9.md", [(
"""Reconstruction is not merely less accurate. It converts a decidable predicate into a probabilistic one, and it does so silently, at a boundary the architecture chose. Where the fact cannot be preserved, the method's answer is not a better inference either — it is transport, approximation with a named residual, or an explicit statement that the obligation is not architecturally enforceable.""",
"""Reconstruction is not merely less accurate: it converts a decidable predicate into a probabilistic one,
silently, at a boundary the architecture chose. Where the fact cannot be preserved, the answer is still
not a better inference — it is transport, approximation with a named residual, or an explicit statement
that the obligation is not architecturally enforceable.""")])

# §X — the contamination incident in one sentence
edit("draft-section-10.md", [(
"""One contamination incident is worth recording: verifying the bibliography for §3 required reading implementation details of research systems that were also retrodiction candidates, which retrospectively reclassified several potential cases from clean to prior. Citation verification and prediction blinding compete, and the ordering between them must be planned rather than discovered.""",
"""One incident is worth recording: verifying the bibliography required reading implementation details of
research systems that were also retrodiction candidates, reclassifying several from clean to prior.
Citation verification and prediction blinding compete, and their ordering must be planned.""")])
