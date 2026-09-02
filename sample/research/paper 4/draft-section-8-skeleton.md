<!--
Manuscript SKELETON — §8 Evaluation.  Budget: 1,600 words.
Not prose. Structure, data sources, claim mapping, reporting rules, and the decision rule that
determines whether C3 survives as stated. Prose is written once retrodiction coding is far enough along.
Sources: classification-corpus.md · heldout-test.md · retrodiction-protocol.md
-->

## 8 Evaluation — skeleton

### Design in one paragraph (≈150 w)

Three studies of increasing independence. Each is named for what it can support, and the section says so
before reporting anything: a **corpus classification** establishing that the difficult class is not an
edge case; a **held-out applicability test** on obligations from disjoint sources, establishing that the
frozen rules extend beyond the corpus that produced them; and a **documented-architecture retrodiction**
in which the oracle is where enforcement is documented to occur in real systems rather than the authors'
judgement. Only the third introduces an **external oracle** — documented enforcement placement rather
than the researcher's architectural judgement — and even it is not fully independent, since one
researcher selects the pairs, derives the predictions, reads the documentation and assigns the codes.
The section must not blur the three.

**Standing reporting rules** — apply throughout, no exceptions:
- Never report a single accuracy percentage for retrodiction. D0/D1, D2, D3 and D4 are reported separately.
- Never state the 40% Class O figure without "in the development corpus"; give the per-source rates.
- Never describe the held-out result as accuracy. Agreed wording is fixed in `paper-spec.md` §9.
- Never describe a bypass as "compromise" — it silently widens X. (Automated check; see §2 note.)

### 8.1 Corpus construction (≈250 w)

Sampling frame of 268 items fixed before classification: EU AI Act Ch. III §2 + Art 50 (9); ISO/IEC 42001
Annex A (38); NIST AI 600-1 §3 suggested actions (211, counted mechanically); OWASP Top 10 for Agentic
Applications (10). Two filters, both fixed in advance: architectural enforceability (Class N), and a
keyword filter applied to the NIST actions before reading. Location model (Table 1) and adversary model
fixed before any obligation was coded.

**Must state plainly:** 24 of 38 ISO/IEC 42001 Annex A controls are Class N, as are several AI Act
articles and the majority of the NIST actions. This is the scope boundary, not a limitation to be
apologised for.

### 8.2 Classification results (≈250 w) → supports **C2**

n = 25 architecturally enforceable obligations. 15 Class T / 10 Class O.

Report the per-source table, and lead with it rather than the aggregate: OWASP agentic 71% Class O, EU AI
Act 50%, ISO/IEC 42001 and NIST 25% each. The explanation is the §6 criterion — agentic obligations turn
on intent, objective, scope and trust, which abstraction destroys, whereas the standards' operational
controls are predominantly predicates over content properties, which survive to a gateway intact.

**Boundary disclosure:** the N/T coding of AI Act Art 9 and ISO A.6.2.6 is a judgement; a different coder
could move two or three items. Cross-reference §10.

### 8.3 Held-out applicability test (≈300 w) → supports **C3**

Method frozen first: class definitions, deficit causes, T1/T2(fact|verdict)/T3/Terminal, location model,
adversary model. Sources deliberately disjoint from method development: GDPR, CSA AI Controls Matrix,
NIST SP 800-218A, EU AI Act Ch. V. Prediction recorded before the independent architecture answer in
every row.

Result: the frozen rules remained applicable to 13 of 15 previously unseen obligations. **Both exceptions
are reported as findings, not noise**, and both are load-bearing for the theory:
- **GDPR Art 17 on model weights** — no information deficit at all; the obstacle is `α`. Produced the
  actuation branch.
- **GDPR Art 15/22 explanation** — neither renderable nor unrenderable but *approximable*. Produced the
  three-way epistemic split.
- A third refinement came from two rows that were technically hits (Arts 5(1)(b), 55): obligations carry
  several deficits, so the function applies per fact and the architecture composes. → **C4**.

**Honesty requirement:** state that the same researcher produced both the prediction and the independent
answer, so this establishes internal consistency and stability rather than external validity. Do not let
this paragraph be softened at editing.

### 8.4 Discrimination against naïve placements (≈250 w) → supports **C3**, **C5**

For each Class O obligation, the placement a competent architect would plausibly propose, and what the
method says about it. Carry at least: prompt-injection filtering at the gateway; approval workflow in the
application; tool allow-listing in the agent framework; content classification as a proxy for malicious
intent; read-time memory sanitisation.

**Include the negative case** — sandboxing at the OS for unsanctioned code execution, which the method
endorses. Without it the method looks biased toward complexity.

Name the recurring shape: the naïve placement reconstructs by inference a fact the architecture had
upstream and discarded. Note that this is an interface failure between locations, not a control failure.
The §9 aphorism is reserved for the Discussion and must not be spent here.

### 8.5 Documented-architecture retrodiction (≈350 w) → supports **C3**, **C4**

The only study with an external oracle. Protocol in full: three oracle classes (vendor documentation
under Paper 2's official-documentation-only rule; published systems papers that state their enforcement
points; standards for sanity). Predictions locked before documentation was opened; pairs marked `[clean]`
or `[prior]` for prior knowledge and reported separately. Snapshot date = actual completion date.

D0–D4 coding, with the **D2 admissibility rule** stated in the paper, not just the protocol: a D2 requires
either the missing fact, where it existed, where it was lost, and the defeating path under X; or a named
execution path reaching the effect without traversing the documented location. Otherwise D4.

Results as coded. Current state: 4 of 12 seeded pairs, all `[clean]` — D0 1, D1 1, D2 2, D3 0, one D4
sub-fact. Two results to feature if they hold:
- **P4 (Azure)** — authority deficit resolved by transported commitment, with the derived integrity
  obligation discharged by a machine-checkable control-plane attribute. External instance of **C4**.
- **P5 (Model Armor)** — the D2 was flagged as a candidate *before* the documentation was read, and the
  documentation confirms both the placement and the silence about provenance.

**Target n = 30–40.** Report `[clean]` and `[prior]` groups separately; if they diverge, the clean group
is the result.

### 8.6 What these studies establish (≈150 w)

Explicit, and short. The three studies are ordered by independence and none of them is a validation of
the method in the strong sense. Retrodiction is corroboration against documented practice by a single
coder without full blinding, and the paper says so here rather than leaving it to §10.

---

## Decision rule for C3 — fix now, before the results arrive

| Retrodiction outcome | Consequence for the manuscript |
|---|---|
| D0/D1 clearly dominant; D3 ≤ 2 | **C3 stands as "determines".** The external oracle corroborates the predicted architecture; §8.5 is the validation section. |
| D2 substantial but D0/D1 still dominant | C3 survives, cautiously. D2s are reported as secondary discrimination findings, not as corroboration. |
| **D2 dominant; D3 low** | **C3 is reframed, not defended.** It becomes *"deficit cause maps to a prescribed architectural transformation"* — normative rather than predictive — and the empirical claim becomes that documented architectures diverge from the prescription in identifiable ways. The paper is a normative method plus a documented-practice critique. Possibly a stronger paper; certainly a different one. |
| D3 ≥ 4, or D3 concentrated in one deficit cause | **C3 softens to "predicts in the majority of observed cases."** Method-plus-exploratory-study. `paper-spec.md` §3's central proposition is reworded; §7's Table 3 is retained but framed as a hypothesis. |
| D4 ≥ 40% of pairs | External evidence coverage is inadequate. Report as an evidence-availability finding and rest the argument on the held-out test. |

**Why the third row is not "C3 stands".** If D2 dominates, the external oracle has *not* corroborated the
predicted architecture. Continuing to claim "determines" would mean using the method itself to impeach
the oracle that was supposed to test it, which is circular. The honest move is to change what is being
claimed, not to reinterpret the evidence.

*[Research note, not manuscript prose: the point of fixing this table now is that choosing the
interpretation after seeing the numbers is how an evaluation section stops being evidence. The
manuscript should state the rule and its pre-registration, without the epigram.]*

<!--
TODO:
  - 8.5 rewrites as pairs are coded; 8 [prior] pairs still uncoded
  - if the retrodiction sample stalls below ~20 pairs, cut 8.4 to make room rather than thinning 8.5 —
    discrimination is the most compressible study, retrodiction the least replaceable
  - budget check: stubs above total ≈1,700 against 1,600; 8.1 and 8.6 are the compressible ones
-->
