# Requirements Traceability

Supplementary artifact for *A Capability-Based Reference Architecture for Enterprise AI Platforms*.

This document records the derivation chain behind contribution **C1**:

> source evidence → recurring concern → requirement (R1–R12) → capability domain → evaluation criterion

The paper carries a condensed form; this is the full version, intended for the
anonymized artifact archive.

## Status of each column

Not every column is established to the same standard. This is stated explicitly
so the matrix is not read as claiming more than it supports.

| Column | Status |
|:---|:---|
| Requirement | **Established** — Section 4 of the manuscript, unchanged |
| Architectural concern | **Established** — restatement of the requirement's own wording |
| Literature evidence | **Established where cited**, and gaps are marked; see [Gap register](#gap-register) |
| Practitioner evidence | **CANDIDATE — not confirmed.** See [Provenance](#provenance-of-the-practitioner-corpus) |
| Capability domain | **Established** — Table 1 of the manuscript |
| Evaluation criterion | **Established where the manuscript states the link**, otherwise marked *(inferred)* |

The practitioner column is the open one. It lists material that exists and is
on point, located by inventorying the repository the paper sits in. It does
**not** yet assert that this material drove the requirements — that is a fact
about the researcher's process, and until it is confirmed these are candidate
pointers only. Nothing here should reach the manuscript before that
confirmation.

## Matrix

Reference numbers are those of the ICSA2027 build. Corpus documents are cited
as `Dnn §s` (see [Corpus inventory](#corpus-inventory)); implementations by
module.

| Req. | Architectural concern | Literature evidence | Practitioner evidence (candidate) | Capability domain | Criterion |
|:---|:---|:---|:---|:---|:---|
| **R1** Multi-model support | Provider coupling; substitution without change to consumers | [29] Lu et al. | D02 §5; ADR-002 *Technology-Neutral Architecture*; ADR-003 *Enterprise Model Gateway*; `a model-gateway prototype` | Model Services | E2 **stated** |
| **R2** Enterprise knowledge access | Governed retrieval over heterogeneous enterprise knowledge | [10] Edge et al.; [19] Hogan et al.; [27] Lewis et al. | D03 §3, §13, §15; ADR-004 *Retrieval as a Shared Platform Capability*; `a retrieval and quantization workspace` (vector RAG vs GraphRAG) | Knowledge Services | E1, E5 *(inferred)* |
| **R3** Agent execution | Bounded autonomous execution | [28] Liu et al.; [46] Wooldridge; [47] Yao et al. | D04 §5–14 (patterns 1–10); D02 §7; `a multi-agent code-review prototype` | AI Runtime; Agent Services | E1, E6 *(inferred)* |
| **R4** Human accountability | Human oversight and decision authority | [12] EU AI Act; [36] NIST AI RMF | D01 P8 *Human Accountability*; D04 §10 *Human-in-the-Loop*; ADR-008 *Human Approval for High-Risk Actions*; `the approval module` | AI Runtime *(principal)*; Governance *(contributing)* | E5 *(inferred)* |
| **R5** Policy enforcement on the request path | Runtime enforcement rather than periodic assessment | [36] NIST AI RMF; [37] NIST GenAI Profile — establish the governance need; **request-path enforcement is this paper's architectural response, not a NIST prescription** | D06 §10 *Policy Enforcement*; D09 *PDP*/*PEP*; D01 P2 *Governance by Design*; ADR-007; `the guardrail policy module`, `the guardrail decision aggregator` | Governance | E5 **stated** |
| **R6** Security across AI-specific attack surfaces | Prompt injection, data leakage, tool misuse | [37] NIST GenAI Profile; [45] Vassilev et al. | D06 (security domains); D01 P5 *Security by Default*; `the guardrail input module`, `the guardrail security module`, `the control-plane security module` | Security | E6 *(inferred)* |
| **R7** Continuous evaluation | AI quality as a lifecycle concern, not a release gate | [2] Amershi et al.; [37] NIST GenAI Profile | D05 (whole); D01 P7 *Evaluation as a Platform Capability*; ADR-005; `an evaluation prototype` | Evaluation | E1 **stated** |
| **R8** AI-specific observability | Telemetry that conventional infrastructure metrics cannot supply | [37] NIST GenAI Profile; [39] OpenTelemetry GenAI — five of seven listed fields map to documented attributes; *policy decisions* has no OpenTelemetry equivalent | D01 P6 *Observability by Default*; D04 §17 *Agent Observability*; ADR-006; `the control-plane observability module`, `the guardrail observability module` | Operations | E7 **stated** |
| **R9** Developer experience | Reusable self-service consumption | [14] Forsgren et al.; [44] Skelton & Pais | D02 §3; D01 P9 *Developer Experience*; `a platform SDK prototype` | Developer Experience | E8 *(inferred — name match only)* |
| **R10** Cost transparency and control | Consumption economics as an architectural input | [9] Dekoninck et al. — carries the cost–performance premise only; **request/tenant/application accounting and quotas are the paper's synthesis** | D05 §13 *Cost Evaluation*; D09 *Cost Attribution*, *Step Budget*; `the gateway rate-limit module`; `a self-hosted inference benchmark`; `a retrieval and quantization workspace` (quantization) | Model Services; Operations | E2, E7 *(inferred)* |
| **R11** Platform lifecycle | Independent evolution of platform and consumers | [7] CNCF; [42] Sculley et al. — CNCF carries the platform-lifecycle claim; Sculley supports the coupling concern | D08 (maturity model); D01 P10 *Continuous Evolution*; D02 §12 | Platform Management | E3 **stated** |
| **R12** Auditability and traceability | Reconstruction of an outcome after the fact | [12] EU AI Act; [36] NIST AI RMF; [37] NIST GenAI Profile | D06 (audit); D01 P2; `the audit module`, `the guardrail evidence module` | Governance *(principal)*; Operations *(contributing)* | E5 **stated** |

**stated** = the manuscript explicitly says the domain discharges that
requirement, or the criterion names it. *(inferred)* = consistent with the text
but not asserted in it. E1 (capability completeness) applies to every
requirement by construction, so it is listed only where it is the primary
criterion.

## Gap register

All six gaps recorded in the first version of this document are now closed, and
every requirement carries literature evidence that supports the claim attached
to it. No reference in the bibliography is uncited.

Closed by the targeted source review:

| Req. | Was | Now |
|:---|:---|:---|
| **R5** | no citation | [36], [37] establish the governance need; request-path enforcement is stated in the paper as its own architectural response, not attributed to NIST |
| **R6** | zero trust only, not AI-specific | [37], [45] cover prompt injection, data leakage and model abuse directly |
| **R7** | Amershi alone, thin | [2], [37] — the GenAI Profile calls for regular safety evaluation and post-deployment monitoring |
| **R8** | no citation | [37], [39] — five of the seven listed telemetry fields map to documented OpenTelemetry attributes; *policy decisions* has no equivalent and rests on NIST |
| **R10** | no citation | [9] carries the cost–performance premise; the enterprise accounting and quota obligations are separated out in the manuscript as the paper's synthesis |
| **R11** | Sculley alone, not about platform versioning | [7] CNCF added alongside [42]; CNCF carries the platform-lifecycle claim |

Two further defects found during the claim-to-citation audit and fixed:

- **Sculley misattributed in §2.3.** Compression had merged two citations so that
  Sculley appeared to supply MLOps practices rather than the technical-debt
  motivation. Re-separated.
- **[38] NIST SP 800-207 orphaned.** Zero Trust lost its only citation when §5
  was compressed. Restored to the Security domain paragraph, supporting
  per-request access decisions rather than perimeter inheritance — a closer fit
  than its previous placement.

Also revised: **R1** no longer calls direct provider integration "the most
consequential enterprise AI anti-pattern" — a superlative [29] does not
establish. It now claims provider coupling and reduced substitutability, which
it does.

### Sources added

All four were verified independently — DOI resolution against Crossref/DataCite,
or retrieval of the publisher's own record — rather than taken from a search
result.

| # | Source | Verified | Supports |
|:---|:---|:---|:---|
| [9] | Dekoninck, J., Baader, M., Vechev, M.: A unified approach to routing and cascading for LLMs. ICML 2025, PMLR 267:12987–13010 | PMLR record; abstract confirms cost–performance framing. No DOI — PMLR mints none | R10 |
| [37] | NIST: AI RMF: Generative Artificial Intelligence Profile. NIST AI 600-1 (2024) | doi:10.6028/NIST.AI.600-1 | R5, R6, R7, R8 |
| [39] | OpenTelemetry: GenAI semantic conventions | Canonical repository. **Note:** these conventions moved out of the main semconv docs; the older `opentelemetry.io/docs/specs/semconv/gen-ai/` URL now serves only a "Moved" notice, so the repository URL is cited instead | R8 |
| [45] | Vassilev, A., et al.: Adversarial Machine Learning: A Taxonomy and Terminology of Attacks and Mitigations. NIST AI 100-2 E2025 (2025) | doi:10.6028/NIST.AI.100-2e2025. Note this is the 2025 edition; a 2023 edition exists under a different DOI | R6 |

## Capability-boundary validation

Section 3 states the principle governing domain boundaries: a capability domain
should be **independently substitutable, independently ownable and
independently assessable**. Section 11.2 concedes that some boundaries are
judgment calls. This section applies the three tests to all ten domains, so
that the concession rests on analysis rather than assertion.

The tests are read as follows. *Substitutable*: the realizing technology can be
replaced without changing another domain's interface. *Ownable*: one team can
be held accountable for the domain as a whole. *Assessable*: the domain's
health can be judged on evidence attributable to it, whether or not it produces
that evidence itself.

| Domain | Substitutable | Ownable | Assessable |
|:---|:---:|:---:|:---:|
| Developer Experience | ✓ | ✓ | ✓ |
| AI Runtime | ~ | ✓ | ~ |
| Model Services | ✓ | ✓ | ✓ |
| Knowledge Services | ✓ | ✓ | ✓ |
| Agent Services | ✓ | ✗ | ~ |
| Governance | ✓ | ✓ | ✓ |
| Security | ~ | ✓ | ✓ |
| Evaluation | ✓ | ✓ | ✓ |
| Operations | ✓ | ✓ | ✓ |
| Platform Management | ✗ | ✓ | ~ |

Six domains pass all three tests without qualification. Four are strained, and
the strain is not evenly distributed.

### B1 — AI Runtime ⟷ Agent Services (most serious)

This single boundary carries three distinct problems:

1. **Duplicated responsibility.** Section 5.2 lists "agent execution" among the
   AI Runtime's responsibilities; Section 5.5 has Agent Services "expose agent
   execution to the runtime". Both domains claim the same responsibility.
2. **Dual requirement ownership.** Table 2 assigns **R3 to both domains**. Under
   the ownership test this is a failure rather than a judgment call: a
   requirement with two owners has none.
3. **Split memory.** "Memory management" sits in the Runtime, "agent memory" in
   Agent Services, so memory state has two homes.

The manuscript acknowledges only (3), and frames it as a matter of taste. (2)
is the more consequential defect and is currently unmentioned. Most of the
capability model's total boundary strain is concentrated here.

### B2 — Platform Management fails substitution

This is a category problem rather than a placement problem. The domain mixes
substitutable technical capabilities (tenancy, environment management,
configuration, feature flags, version and release management) with product
functions that are not substitutable technology (roadmap, platform
documentation, catalog curation). A service catalog product can be swapped; a
roadmap cannot.

Notably, the manuscript observes that this is the domain "most often omitted"
in practice. The analysis suggests a reason: it is not wholly a capability.

### B3 — Cost is dual-owned

Model Services carries "cost optimization", Operations carries "cost
monitoring", and Table 2 assigns **R10 to both**. Structurally identical to the
R3 defect in B1. The manuscript does flag this one.

### B4 — Security is a cross-cutting concern rendered as a domain

Identity federation and secret management substitute cleanly. Prompt-injection
protection does not: it is inseparable from the request path, as
permission-aware retrieval is from Knowledge Services and tool permissions are
from Agent Services. Security passes the ownership test decisively — enterprise
security functions exist and are accountable — but substitution only in part.

The Security/Governance line is defensible but thin: Security supplies
authentication and authorization primitives, Governance renders policy
decisions, yet both produce allow/deny verdicts on the request path.

### Resolution

The ten-domain decomposition was reviewed against these findings and retained
in full: no domain was added, removed or merged. The findings were resolved as
follows.

| Finding | Resolution |
|:---|:---|
| **B1** Runtime ⟷ Agent Services | **Resolved by revising the boundary rather than the model.** The AI Runtime now owns the execution lifecycle and orchestration; Agent Services owns agent-specific reasoning and autonomy. Section 5.2's responsibilities changed from "agent execution; memory management; tool invocation" to "execution state; agent and tool invocation", so the Runtime invokes agent behavior rather than implementing it, and memory belongs unambiguously to Agent Services. Table 2's summary row was updated to match. |
| **B2** Platform Management | **Assessed and kept.** The domain passes ownership and assessment, and its technical responsibilities (tenancy, configuration, feature flags, release management) are substitutable. The product-management responsibilities are accepted as part of treating the platform as a product, which is the domain's stated purpose. |
| **B3** Cost dual-owned | **Accepted with an explicit rationale.** The division is act versus observe: Model Services acts on cost (routing, token accounting, optimization); Operations observes and aggregates it (monitoring, capacity planning, usage analytics). Section 7 already expresses the direction of flow — Operations supplies observed cost and capacity, Model Services routes on it — so the dual assignment reflects a real feedback loop rather than an unowned requirement. |
| **B4** Security ⟷ Governance | **Separation preserved.** The operative distinction is that Governance decides what is permitted, while Security establishes and enforces who and what may access or execute. The interaction model already expresses this. |

Section 5 now states the boundary rationale directly, so the decomposition
reads as principled rather than selected: *"These criteria also define the
domain boundaries: responsibilities remain together where they share
substitution, ownership and assessment concerns, and separate where those
concerns diverge."*

Two items remain open after this pass:

- **R3 is still assigned to both AI Runtime and Agent Services in Table 2.** The
  B1 boundary revision makes Agent Services the natural principal owner, since
  planning, memory, reflection and collaboration now sit there and only
  invocation remains with the Runtime. Marking a principal owner would close
  the last dual assignment; retaining it is defensible but should be
  deliberate.
- **Section 11.2 is now stale on memory.** It still offers "the placement of
  memory between the runtime and agent services" as a genuine judgment call.
  That boundary has been settled, so the example no longer holds; cost remains
  a valid example.

This analysis also supplies concrete evidence for **E3 (extensibility)**, which
at present asserts that the four-concern grouping provides the criterion for
placing a new domain without demonstrating that the criterion discriminates.

## Provenance of the practitioner corpus

**This section is unresolved and blocks the practitioner column.**

The manuscript (Section 3) says requirements were derived from

> a practitioner reference corpus developed by the researcher over an extended
> period of enterprise architecture practice

and the topic list that follows it maps one-to-one, in order, onto documents
D01–D08 below. The corpus is therefore identifiable. Two things about it are
not yet settled, and both affect how C1 may be worded:

1. **Whether the material informed the requirements, or was written alongside
   them.** If the documents and implementations preceded the requirements, this
   is derivation evidence and belongs in C1. If they followed, it is
   instantiation evidence and belongs in C3 — a *stronger* claim, since a
   capability model realized in eight systems is better evidence than one
   consolidated from documents.
2. **The period.** The artifacts span roughly ten weeks, and their recorded
   order is: retrieval and quantization work first, then a multi-agent
   code-review prototype and an inference benchmark, then five platform
   services, then the reference documentation set, and finally the paper
   source.

   Each stage precedes the next, which is consistent with derivation. But the
   last three stages are separated by hours, not months, and the documentation
   set carries one identical modification time, so it was written or copied in a
   single operation. The artifacts therefore establish a **sequence**, not a
   derivation: they cannot distinguish requirements consolidated from a corpus
   from a corpus and requirements both expressing the same prior thinking. They
   also do not support a claim of development over an extended period.

   The exception is the first three systems, which show weeks of iterated
   commits ending well before the manuscript. That subset — bearing on R1, R2,
   R3 and R10 — is the practitioner evidence most likely to survive review.

Until (1) is answered the practitioner column stays marked candidate. Until (2)
is answered the phrase in Section 3 should not stand as written.

### Corpus inventory

`sample/the practitioner reference documentation set/` — 12 documents, ~20,500 words.

| ID | Document | Words |
|:---|:---|---:|
| D01 | Enterprise AI Architecture Principles (10 principles) | 2,399 |
| D02 | AI Platform Capability Model (10 domains) | 1,859 |
| D03 | Enterprise RAG & GraphRAG Patterns | 2,268 |
| D04 | Enterprise Agentic AI Design Patterns (10 patterns) | 1,990 |
| D05 | Enterprise AI Evaluation Framework | 2,065 |
| D06 | Enterprise AI Governance & Security | 2,178 |
| D07 | Architecture Decision Records (ADR-001…010) | 968 |
| D08 | Enterprise AI Platform Maturity Model | 1,084 |
| D09 | Glossary | 2,718 |
| D10 | References and Further Reading | 1,568 |

D02's sections are the paper's ten capability domains, in the paper's order.
D01's ten principles are near-verbatim antecedents of several requirements
(*Technology Neutrality*, *Governance by Design*, *Security by Default*,
*Observability by Default*, *Evaluation as a Platform Capability*, *Human
Accountability*, *Developer Experience*, *Continuous Evolution*). An earlier,
roughly 30% shorter generation of five of these documents is recoverable from
git at `image/the practitioner reference documentation set/`.

Implementations, by capability domain:

| System | Scale | Domains |
|:---|:---|:---|
| `a governance control-plane prototype` | 72 Java files | Governance (approval, audit, registry, security, observability) |
| `a guardrail/policy-enforcement prototype` | 82 | Governance, Security (policy, orchestrator, evidence, input/output) |
| `an AI runtime prototype` | 171 | AI Runtime |
| `a model-gateway prototype` | 139 | Model Services (routing, rate limiting) |
| `a platform SDK prototype` | 47 | Developer Experience |
| `a multi-agent code-review prototype` | 210 Python | Agent Services — this is Scenario 3 |
| `a retrieval and quantization workspace`, `a self-hosted inference benchmark` | 33 Python | Model Services (quantization, local inference) |
| `an evaluation prototype`, `a retrieval assistant prototype` | 37 Python | Evaluation; Knowledge Services |

### Anonymization

The corpus is describable for double-anonymous review without identifying the
author — for example: *"a publicly released enterprise AI reference
documentation set of twelve documents (~20,500 words) covering principles,
capability modeling, retrieval, agentic patterns, evaluation, governance,
decision records and maturity, together with eight prototype platform
implementations."* The risk is not the description but the artifact link: a
public repository URL defeats anonymity, so the supplementary archive must be
anonymized and the paths in this document stripped before submission.

## Open questions

1. Did the corpus documents and implementations precede the requirements, or
   were they developed alongside them? (Determines C1 vs C3 placement.)
2. Is there material outside this repository — prior professional artifacts,
   earlier drafts, notes — that informed the work? It cannot be shared, but it
   changes how Section 3 should be worded.
3. Which implementations genuinely bear on the architecture? `a retrieval assistant prototype` and
   `Stock_Market_Analysis_App` may be unrelated and should be struck if so.
4. How should the corpus be characterized: as a designed reference set with its
   development window stated plainly, or as the written expression of prior
   professional practice? The first is verifiable; the second is not.
