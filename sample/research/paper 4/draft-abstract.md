<!--
Manuscript draft — Abstract.  Budget 180–220 words.
Must not: give an accuracy figure, say "validated", or state the corpus rate as prevalence.
Must: name the mechanism, the method's output shape, and the honest evaluation framing.
-->

## Abstract

Enterprises deploying AI systems have no shortage of governance obligations, but regulation and standards stop short of the step an architect must take: deriving an obligation's enforcement architecture — where enforcement should occur, what information must cross architectural boundaries, and what remains unenforceable. We identify a recurring tension behind this decision: locations with broad enforcement coverage typically operate through general interfaces that abstract away the application-specific context — such as purpose, entitlement, objective, and contextual sensitivity — needed to evaluate the hardest obligations. Mediation is bought with abstraction, and abstraction is paid for in semantics. From this observation, we develop a deficit-driven placement method. After establishing what candidate locations actually know, mediate, and can do, the method identifies why an obligation cannot be enforced at an adequate enforcement point and derives the corresponding architectural transformation: enforce locally, transport a fact, transport a verdict, approximate and detect, or declare a residual. The resulting architecture is the composition of these transformations. We evaluate the method on a corpus drawn from regulation and standards, a held-out set from disjoint sources, and fourteen documented enterprise AI platforms. Across the latter, eight architectures agreed with or went beyond the method's prediction, three exhibited pre-specified gaps, two contradicted it, and one was undetermined — external corroboration rather than independent validation.

<!--
WORD COUNT: see counter.
-->
