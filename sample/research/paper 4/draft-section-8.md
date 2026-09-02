<!--
Manuscript draft — §8 Evaluation.  Budget 1,600 words.  Written from the frozen dataset.
Standing rules observed: no single accuracy percentage; 40% always "development corpus"; held-out
result never called accuracy; no "compromise" for a bypass; result described as at the boundary of the
decision band, never rounded upward.
-->

## 8 Evaluation

We report three studies of increasing independence. The first two use corpora we constructed and
classified, and establish that the problem is not an edge case and that the method extends beyond the
obligations that produced it. Only the third introduces an **external oracle** — where enforcement is
documented to occur in real systems, rather than our own architectural judgement — and even it is not
fully independent, since one researcher selected the cases, made the predictions, read the documentation
and assigned the codes. We distinguish the three throughout and do not aggregate them.

**Table 5.** Evaluation design. The three studies differ in independence, not
only in size, and are reported separately throughout.

| Study | n | Purpose | Result |
|---|---:|---|---|
| Development corpus | 25 | derive and classify | 15 transparent / 10 placement-obstructed |
| Held-out set | 15 | applicability of the frozen rules | applicable to 13; 2 exceptions produced the actuation and approximable branches |
| Documented-architecture retrodiction | 14 | external corroboration | 8 agreement or extension; 3 argued gaps; 2 prediction errors; 1 undetermined |

### 8.1 Corpus construction

A sampling frame of 268 items was fixed before any classification: the EU AI Act Chapter III Section 2
together with Article 50 (9 items), the 38 controls of ISO/IEC 42001 Annex A, the 211 suggested actions
of the NIST Generative AI Profile, counted mechanically, and the ten risks of the OWASP Top 10 for
Agentic Applications. Two filters were fixed in advance. The first was architectural
enforceability. The second was a keyword filter applied to the NIST actions before they were read,
admitting any action whose text contained, case-insensitively, one of: *filter, provenance, log, access
control, human review, override, disclose, monitor, leak, watermark, label, real-time, runtime,
intervene, retention, verify*. It admitted roughly forty of the 211, of which eight were taken. We report the terms because they
determine which actions entered consideration and are therefore part of the selection procedure. The location model of Table 1 and the
adversary model of §5.1 were both fixed before the first obligation was coded.

The first result concerns scope rather than method. At least 24 of the 38 ISO/IEC 42001 Annex A controls
are Class N — the policy, roles, impact-assessment, external-reporting and supplier families entirely so, as are several AI Act articles and the majority of the NIST actions: they constrain no
mediated action and are discharged by producing a document, holding a review, or assigning a role. Most
of what a governance standard asks for cannot be placed architecturally at all. We state this as a
boundary on the method's applicability rather than as a deficiency in the standards.

### 8.2 Obligation classification

Twenty-five architecturally enforceable obligations remained. Fifteen classified as Class T and ten as
Class O.

The aggregate is less informative than its distribution across sources. In the development corpus, 71%
of the agentic obligations classified Class O, against 50% of the rights-based legal obligations and 17%
of the operational controls drawn from the management and security standards. The criterion of §6
explains the pattern: agentic obligations turn on intent, objective, scope and trust, which are
application-specific state and do not survive abstraction, whereas the standards' operational controls
are predominantly predicates over content properties, destinations and rates, which reach a gateway
intact. The 40% figure characterises this purposively constructed corpus and should not be read as a
prevalence claim about AI governance obligations generally; the per-source rates are the finding.

The Class N boundary involves judgement. AI Act Article 9 and ISO/IEC 42001 A.6.2.6 both straddle it
and were coded in opposite directions — Article 9 as Class N, A.6.2.6 as architecturally enforceable; a
different coder could reasonably move some borderline items.

### 8.3 Held-out applicability

To test whether the transformation rules extend beyond the corpus that produced them, we froze the
method — class definitions, deficit causes, the four transformations, the location model and the
adversary model — and applied it to 15 obligations drawn from sources deliberately disjoint from method
development: the GDPR, the CSA AI Controls Matrix, NIST SP 800-218A, and Chapter V of the EU AI Act. For
each, the predicted transformation was recorded before the architecture was independently reasoned
about.

The frozen rules remained applicable to 13 of the 15 previously unseen obligations. We report this as
applicability rather than accuracy, and the two exceptions are findings rather than noise. The right to erasure applied to data memorised in model weights has no information deficit at all — the
training registry knows precisely which data entered the model — and exposed the independent role of
actuation. Explanation under GDPR Articles 15 and 22 proved neither renderable nor unrenderable but
*approximable*, producing the three-way epistemic split. A third refinement came from two obligations
that were technically successes: purpose limitation and serious-incident reporting each carry two
deficits of different causes, which is why the method applies per fact and composes.

This study establishes internal consistency and stability. It does not establish external validity: the
same researcher produced both the prediction and the independently reasoned answer.

### 8.4 Discrimination

A method that generates a plausible architecture is less useful than one that can also reject a
plausible wrong one. For each Class O obligation we recorded the placement a competent architect might
propose, and what the method says about it. Prompt-injection filtering at the gateway operates on a
flattened prompt from which segment provenance has been removed. An approval workflow in the application
sits at a location that is not a cut under our adversary model. Tool allow-listing inside the agent
framework fails for the same reason. Content classification stands in for malicious intent, which is a
predicate over intent rather than content. Read-time memory sanitisation infers a trust level assigned
at write time.

These share a shape worth naming: the naïve placement reconstructs by inference a fact the architecture
held upstream but did not preserve across the interface. That is a failure of the interface between
locations, not of the control.

The method also endorses the obvious answer where the obvious answer is right. For unsanctioned code
execution it returns the platform boundary, because the predicate ranges over process and host behaviour
and that is what the layer holds; Azure Container Apps dynamic sessions enforce exactly there, through
Hyper-V isolation applied irrespective of the code an agent generates. Reporting this case matters: without it the method could be read as
biased toward elaborate distributed controls.

### 8.5 Documented-architecture retrodiction

The third study uses documented enforcement placement as its oracle. Predictions were committed to file
before the corresponding documentation was opened; pairs were marked `[clean]` where the prediction had
been committed before substantive exposure to the relevant implementation evidence, and `[prior]`
otherwise; only clean pairs are analysed here. Cases were selected to fill
cells in a stratification over deficit type, enforcement zone and system type, with the stratum recorded
before the prediction, so that selection could not follow expected outcomes. Evidence was restricted to
official first-party documentation. Outcomes were coded on a fixed five-point scheme separating
agreement, agreement with additional controls, an argued gap in the documented architecture, a
prediction error, and insufficient evidence. A gap was admissible only if we could name either the
missing fact together with where it existed, where it was lost, and the path defeating the documented
placement; or an execution path reaching the governed effect without traversing the documented location.

Across 14 clean cases, eight documented architectures agreed with or extended the method's prediction,
three exhibited pre-specified information or mediation gaps, two contradicted the predicted architecture,
and one could not be determined from the available documentation. Under the interpretation rule fixed
before these results, this places the study in its agreement-dominant band — but at the boundary of that
band rather than comfortably inside it, since the rule permits at most two prediction errors and there
are two.

Three cases are worth reporting individually; all documentation was read on **19 August 2026**, and
vendor architectures change. **Google VPC Service Controls** was predicted to enforce at the network boundary on a destination
predicate; the documentation confirms this and states that the perimeter does not inspect payload
content — broad mediation with deliberately limited semantics, described by the vendor that built it.
**Microsoft Purview** was predicted to transport classification labels from the data layer into the AI
interaction; the documentation confirms it, and the derived integrity obligation is discharged by
binding the label to the content through Rights Management encryption, the transport recursion of §7.5
in a shipped product. **Google Model Armor** was flagged as a probable gap *before* its documentation
was read; the documentation confirms the predicted placement and that it inspects the assembled prompt
without distinguishing segments by provenance.

Although the two prediction errors fall in different deficit causes, they share a methodological root
cause. One predicted enforcement at the Vertex AI Model
Registry, assuming it holds deployment-approval state and mediates deployment; the documentation
describes a catalogue, with deployment as a separate process. The other predicted a preventive
serving-time proxy alongside detective evaluation for Amazon SageMaker Model Monitor; monitoring there
is scheduled and asynchronous, off the serving path, with no blocking actuation, so both halves are
detective.

Post-hoc diagnosis found that both errors originated in the structural properties assigned to the
candidate component rather than in an unrepresented deficit category. This does not rescue either
prediction; both remain errors and the count is unchanged. Reapplying the method with the documented
component properties produces a different and defensible architecture in each case, which motivates an
explicit instantiate-before-predict step: establish a candidate location's information, mediation and
actuation properties from its documentation before predicting from a generic zone model. The method does
not eliminate architectural modelling error, and its output is only as sound as the triple assigned to
each candidate location. All predictions reported here were made without that step.

We also declined an available gap finding. Microsoft Foundry permits deletion of fine-tuned models and
uploaded training data at any time, but offers no selective removal of an individual's influence from
trained weights, and does not state the resulting residual. The documented design is nonetheless what the method prescribes —
delete what can be deleted, and accept the remainder — so the shortfall is one of disclosure rather than
placement, and coding it as a gap would have inflated that category with a case the method does not
dispute.

### 8.6 What these studies establish

None of the three constitutes validation in the strong sense. Retrodiction provides external
corroboration against documented practice — by a single coder, without full blinding, with the
interpretation rule fixed in advance, and with the result landing at the boundary of its band rather
than beyond it.

<!--
WORD COUNTS: see counter.
TODO before merge:
  - products are now named with a 19 Aug 2026 snapshot date; first-party documentation must appear in
    the bibliography with access dates
  - insert the pair identifiers (P4/P5/P13/P15/P17/P19/P20) once the dataset appears as a table or
    online supplement; the prose still describes cases a reader cannot cross-reference
  - the citation-verification contamination incident belongs in §10, not here
  - §8.5 paragraph 2 is the one to protect in editing: it carries the boundary caveat
-->
