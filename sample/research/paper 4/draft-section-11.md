<!--
Manuscript draft — §11 Conclusion.  Budget 200–250 words.
Answer the RQ · method in one sentence · corroboration without counts · end on the architectural
implication, not future-work boilerplate.
-->

## 11 Conclusion

Enterprise AI governance obligations and the architectural locations able to enforce them are pulled
apart by the same design pressure. A location acquires broad mediation by exposing a general interface,
generality is obtained by abstracting over application-specific state, and it is precisely that state —
purpose, entitlement, objective, contextual sensitivity — over which the hardest obligations are
written.

We have argued that this turns control placement from an ad hoc architectural judgement into a structured
decision problem. Given an obligation, an adversary model, and candidate locations whose information,
mediation and actuation properties have been established, the cause of each deficit at an adequate
enforcement cut determines the transformation the method prescribes: enforce there, transport a fact or a verdict,
approximate and detect, or declare the obligation's residual. The architecture is the composition of
those transformations, and the residual is what remains.

Applied to documented enterprise AI platforms, the method largely reproduced the placements those
systems adopted, identified specific points at which a control infers a fact the architecture had
discarded, and failed twice — in both cases because the architecture it was given did not match the
architecture that exists.

What this reframes is where the design work lies. If most obligations resolve by carrying a fact or a
verdict from where it is known to where it can be enforced, then the governing artifact is not the
gateway, the SDK or the data layer, but the contract between them — and the question an architect should
ask of any control is not only what it decides, but what it cannot.

<!--
WORD COUNT: see counter.
-->
