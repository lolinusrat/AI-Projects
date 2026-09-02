<!--
Manuscript draft — §9 Discussion.  Budget 500 words.
Job: extract architectural implications. Do NOT restate §8. The reserved principle is spent here.
-->

## 9 Discussion

Three implications follow from the method and the evidence for it, and none of them is a restatement of
the results.

**Preserve, do not reconstruct.** The recurring error in the naïve placements of §8.4, and the gap
confirmed at Google Model Armor in §8.5, have the same shape: a control positioned where it must infer a
fact the architecture previously held but did not preserve across the interface. A prompt-injection
classifier at a gateway is attempting to recover, statistically and from a flattened string, a trust
structure available before prompt assembly. The remedy is not a better classifier. It is an interface that
carries the fact. This generalises to a principle we suggest is worth stating plainly to architects:

> **Do not reconstruct by inference what the architecture could have preserved by representation.**

Reconstruction is not merely less accurate: it converts a decidable predicate into a probabilistic one,
silently, at a boundary the architecture chose. Where the fact cannot be preserved, the answer is still
not a better inference — it is transport, approximation with a named residual, or an explicit statement
that the obligation is not architecturally enforceable.

**Residuals should be explicit, not implicit.** The documented systems we examined generally contain
controls; the more revealing question is what those controls cannot decide or enforce. Microsoft
Foundry deletes fine-tuned models and training data and says nothing about influence remaining in
weights; Model Armor screens prompts and says nothing about provenance. In both cases a control exists
and does useful work, and in both cases a reader cannot tell from the documentation where its competence
ends. Making the residual an output rather than an omission is the difference between an architecture
that has accepted a risk and one that has not noticed it. For placement-obstructed obligations we
therefore argue that a placement decision recorded without its residual is incomplete: the residual
belongs in the architectural decision record alongside the chosen control and its rationale.

**Interfaces, not components, are where governance is won or lost.** The method's most frequent output is
not "put the control at X" but "carry this fact, or this verdict, from X to Y, and protect it in
transit". That relocates the design work. It makes the contract between an application and a gateway, or
between a data layer and a retrieval path, the governing artifact — and it makes the derived integrity
obligation of §7.5 a first-class part of the design rather than an afterthought. Microsoft Purview's
binding of a sensitivity label to content through Rights Management encryption is what this looks like
when it is done well: the label is not an assertion the enforcement point must trust, but a capability it
can verify.

<!--
WORD COUNTS: see counter. TODO: check the aphorism appears exactly once in the whole manuscript.
-->
