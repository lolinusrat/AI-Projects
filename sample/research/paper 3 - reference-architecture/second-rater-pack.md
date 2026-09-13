# Independent Re-coding Pack — 16 cells

You are asked to act as an **independent second rater** for a documentary coding
exercise. You are not being asked your opinion of the architecture, and no
judgement of yours about the architecture will be reported. You are applying two
predefined rubrics to public documents.

**What this involves.** Sixteen cells: eight ratings of vendor documentation
against capability-domain definitions, and eight ratings of published frameworks
against six architectural propositions. Expect two to three hours.

**What you are not given.** The existing ratings, the rationales behind them, the
manuscript, and the summary tables. This is deliberate: if you see the original
codes first, agreement measures nothing.

**How your work will be described.** Your role and its scope will be stated in
the paper and in the research artifact — an independent rater who re-coded a
stratified sample without access to the original ratings. Acknowledgment or
co-authorship will be settled with you before submission, under the venue's
norms. If your institution or ours takes the view that this warrants a review or
determination, that is obtained before you start rather than afterwards.

Record your answers in the tables at the end. Where you are unsure, mark the cell
and say why — an "unsure" is more useful than a guess.

---

## Part A — Vendor capability coverage (8 cells)

### A.1 Rubric

For a given platform and capability domain, rate the platform's **documented
first-party** coverage of that domain's responsibilities:

- **● substantial** — documented first-party capabilities address *most* of the
  domain's responsibilities.
- **◐ partial** — coverage exists but is narrower, fragmented, or omits major
  responsibilities.
- **○ limited** — little first-party coverage of the domain is documented.

Rules:

1. **Only official vendor documentation counts.** Not blog posts, not analyst
   reports, not third-party summaries, not marketing pages.
2. **Rate documented capability, not product quality**, and not what you know
   the product can do from experience.
3. **First-party means the vendor supplies it.** A documented integration point
   for someone else's product is not first-party coverage of the responsibility.
4. Rate each cell on its own before comparing platforms.
5. If a page will not load or its content cannot be confirmed, say so and rate on
   what you could confirm. Do not infer from the URL or page title.

### A.2 Domain responsibilities

Rate against exactly these. Do not add responsibilities you think the domain
should have.

| Domain | Responsibilities |
|:---|:---|
| **Model Services** | Governed model access: registry, provider abstraction, routing, fallback, usage and cost accounting |
| **Knowledge Services** | Governed enterprise retrieval: ingestion, indexing, vector and graph retrieval, citation of sources |
| **Agent Services** | Agent reasoning and autonomy bounded by declared tool permissions and execution limits |
| **Governance** | Policy definition, model/prompt/agent approval, risk classification, audit, compliance reporting |
| **Operations** | Observable and operable platform: tracing, logging, metrics, alerting, cost and capacity |
| **Platform Management** | Platform as a managed product: tenancy, environments, configuration, versioning and release, catalog |

### A.3 The eight cells

Documentation snapshot date is **15 August 2026**. These products change; rate
what the pages say now and note any page that has clearly been reorganised.

| # | Platform | Domain | Documentation to read |
|:--|:---|:---|:---|
| A1 | Amazon Bedrock | Governance | https://docs.aws.amazon.com/bedrock/latest/userguide/guardrails.html · https://docs.aws.amazon.com/bedrock/latest/userguide/guardrails-enforcements.html |
| A2 | Microsoft Foundry | Governance | https://learn.microsoft.com/en-us/azure/foundry/control-plane/overview · https://learn.microsoft.com/en-us/azure/ai-services/content-safety/overview |
| A3 | Amazon Bedrock | Agent Services | https://docs.aws.amazon.com/bedrock-agentcore/latest/devguide/what-is-bedrock-agentcore.html |
| A4 | Amazon Bedrock | Model Services | https://docs.aws.amazon.com/bedrock/latest/userguide/model-lifecycle.html · https://docs.aws.amazon.com/bedrock/latest/userguide/quotas.html |
| A5 | Google Vertex AI | Operations | https://docs.cloud.google.com/gemini-enterprise-agent-platform/optimize/observability/overview · https://docs.cloud.google.com/gemini-enterprise-agent-platform/optimize/observability/traces |
| A6 | Microsoft Foundry | Platform Management | https://learn.microsoft.com/en-us/azure/foundry/control-plane/overview |
| A7 | IBM watsonx | Model Services | https://dataplatform.cloud.ibm.com/docs/content/wsj/analyze-data/fm-models.html?context=wx |
| A8 | IBM watsonx | Knowledge Services | https://dataplatform.cloud.ibm.com/docs/content/wsj/analyze-data/fm-rag.html?context=wx |

You may consult other pages within the same official documentation set if the
listed page points to them. Record any page you actually relied on.

> **Note on A7 and A8.** These two IBM pages are a JavaScript application and may
> not render usable content. If you cannot confirm the body text, say so — that
> is a finding, not a failure, and it is one of the reasons these two cells are
> in the sample.

---

## Part B — Documentary corroboration (8 cells)

### B.1 The propositions

| ID | Proposition |
|:---|:---|
| **P1** | An enterprise AI platform should be organised as a set of reusable **capability domains** rather than as products, components or services. |
| **P3** | Each capability should carry an **explicit responsibility boundary and a consumable interface**, so that it can be consumed without knowledge of its implementation. |
| **P4** | Assurance controls should be applied **on the execution path** — per request, as execution proceeds — rather than only through periodic assessment. |
| **P5** | **Feedback relationships** between capabilities are architecturally significant and must be represented, not only the forward request path. |

### B.2 Rubric

For a given source and proposition:

- **● corroborated** — the source states the proposition, or operationalises it
  in specific controls, clauses or named structures.
- **◐ partial** — the source supports part of it, or implies it without stating
  it, or states it for a narrower unit of analysis than a shared enterprise
  platform.
- **○ not addressed** — the source is silent, or is organised on a basis that
  does not engage the proposition.

Rules:

1. **○ is a statement about the source's scope, not a criticism of it.** A
   regulation that does not decompose platforms is not deficient; it is ○ on P1.
2. Rate what the source says, not what it implies for a well-run organisation.
3. "Narrower unit of analysis" matters: a source that states a proposition about
   a single AI system, rather than a shared platform serving many, is ◐ not ●.
4. Give a locator — clause, article, control ID, or section heading — for
   whatever you rely on.

### B.3 The eight cells

| # | Source | Prop | Where to look |
|:--|:---|:--|:---|
| B1 | NIST AI RMF 1.0 (NIST AI 100-1) | P4 | The MANAGE function, particularly MANAGE 2 and MANAGE 4. https://nvlpubs.nist.gov/nistpubs/ai/NIST.AI.100-1.pdf |
| B2 | EU AI Act, Regulation (EU) 2024/1689 | P5 | Article 9 (risk management system) and Article 72 (post-market monitoring) |
| B3 | ISO/IEC 42001:2023 | P4 | Annex A control objectives A.2–A.10, particularly A.6 (AI system life cycle) and A.9 (use of AI systems) |
| B4 | IBM Generative AI Capability Model | P1 | https://www.ibm.com/architectures/patterns/genai-capability-model — the capability categories and levels |
| B5 | IBM Generative AI Capability Model | P3 | Same page — whether interfaces, dependencies or boundary criteria between capability groups are specified |
| B6 | Enterprise AI Operating Framework | P3 | https://eaiof.org/platform-capabilities — "What Is an Enterprise AI Platform Capability?" and "Characteristics" |
| B7 | Enterprise AI Operating Framework | P5 | Same page — whether feedback between capabilities is presented as an architectural relationship |
| B8 | Lu et al., reference architectures for foundation-model-based systems and agents | P1 | https://arxiv.org/abs/2304.11090 and https://arxiv.org/abs/2311.13148 — abstracts and architecture sections |

ISO/IEC 42001 is paywalled. If you cannot obtain the standard, rate B3 from the
published clause and Annex A structure and say that is what you did.

---

## Recording sheet

### Part A

| # | Rating (●/◐/○) | Locator or page relied on | One-line reason | Unsure? |
|:--|:--|:---|:---|:--|
| A1 |  |  |  |  |
| A2 |  |  |  |  |
| A3 |  |  |  |  |
| A4 |  |  |  |  |
| A5 |  |  |  |  |
| A6 |  |  |  |  |
| A7 |  |  |  |  |
| A8 |  |  |  |  |

### Part B

| # | Rating (●/◐/○) | Locator | One-line reason | Unsure? |
|:--|:--|:---|:---|:--|
| B1 |  |  |  |  |
| B2 |  |  |  |  |
| B3 |  |  |  |  |
| B4 |  |  |  |  |
| B5 |  |  |  |  |
| B6 |  |  |  |  |
| B7 |  |  |  |  |
| B8 |  |  |  |  |

### Anything the rubrics made hard

Where a rubric forced a judgement it did not really support, say so here. This is
recorded and reported whether or not it changes a rating.
