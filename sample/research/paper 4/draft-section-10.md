<!--
Manuscript draft — §10 Threats to Validity.  Budget 400 words.
Absorbs the architecture-instantiation limitation moved out of §9.
-->

## 10 Threats to validity

**The method reasons over a model of the architecture, not the architecture.** Both prediction errors in
§8.5 originated in the structural properties attributed to a candidate component rather than in the
transformation rules, and in both cases the component's category name — "registry", "monitor" — implied
properties the product does not have. An architect applying the method will obtain sound answers only if
each location's information, mediation and actuation properties are established from what the component
actually does. This is the most practically consequential limitation we identified, and it is not
removed by the instantiate-before-predict step, only mitigated.

**Every result is relative to a stated adversary.** Cut-scope, and therefore the classification of many
obligations, changes if the adversary changes. Our results assume a prompt-injected or misdirected agent
inside an otherwise trusted application; a compromised host would reclassify several cases, and a merely
careless user would reclassify others in the opposite direction. We regard requiring an explicit
adversary model as a strength of the method, but it means no classification here transfers unexamined.

**One researcher, incomplete blinding.** All predictions, documentation readings and codings were
performed by the same researcher. Predictions were committed to file before the corresponding evidence was
opened, and the interpretation rule was fixed before the final coding passes, but neither substitutes for
an independent coder. One incident is worth recording: verifying the bibliography required reading implementation details of
research systems that were also retrodiction candidates, reclassifying several from clean to prior.
Citation verification and prediction blinding compete, and their ordering must be planned.

**The corpora are purposive.** The development corpus was sampled from a fixed frame but is not
representative, and its class distribution moves with the source mix; the per-source differences in §8.2 are
the more informative observation, rather than the aggregate rate. The Class N boundary involves judgement on two or three
items.

**Documentation is a proxy for implementation.** Retrodiction tests what vendors document, not what their
systems do. Documentation may omit controls that exist, or describe controls that behave differently in
practice, and it was read on a single date against products that change. Findings based on documented presence are therefore
stronger than findings that depend on omission. The distinction matters for the three gap findings:
some rest on positively documented placement or invocation semantics — an interface documented as
application-invoked is evidence of a cut failure, not an absence of evidence — while others depend
partly on the absence of any documented provenance handling or bypass guarantee.

**Proposition 1 is a coupling, not a law**, and §4.2 gives constructions that deliberately defeat it.
