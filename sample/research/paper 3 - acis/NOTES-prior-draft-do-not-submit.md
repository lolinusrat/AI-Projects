::: {custom-style="IEEETitle"}
Evaluating Enterprise AI Systems: A Multi-Dimensional Evaluation Framework
:::

::: {custom-style="IEEEAuthor"}
Nusrat Loli
:::

::: {custom-style="IEEEAffil"}
Independent Researcher, Sydney, Australia
lolinusrat@gmail.com
:::

::: {custom-style="IEEEAbstract"}
**Abstract**—Enterprise AI systems are commonly evaluated as though they were models. Accuracy, and increasingly groundedness, are reported against benchmark sets, while the properties that determine whether a system can be deployed in a regulated enterprise — whether its outputs are permitted, whether its cost is defensible, whether an outcome can be justified to an auditor — are assessed informally if at all. This paper argues that enterprise AI evaluation is a system-level rather than a model-level problem, and proposes a multi-dimensional evaluation framework organised around eight dimensions grouped by the four questions stakeholders actually ask: is the answer right, is it safe and permitted, does it run acceptably, and is it worth it. The framework makes explicit the interactions between dimensions, several of which are trade-offs that a single composite score conceals. We illustrate the framework by applying it to a representative enterprise retrieval-augmented assistant, and set out the research method by which the framework will be validated through systematic literature mapping, application to representative systems and structured expert review. The contribution is an early-stage framework and a validation plan, not a validated instrument.
:::

::: {custom-style="IEEEKeywords"}
**Index Terms**—Enterprise AI, evaluation framework, software quality, retrieval-augmented generation, AI governance, empirical software engineering.
:::

# I. Introduction

An enterprise deploys a retrieval-augmented assistant to answer employee questions about policy. Before release, the team reports an evaluation: the system answers 87 per cent of benchmark questions correctly. The figure is accurate and the evaluation was competently performed. It nonetheless leaves the deployment decision unsupported.

It does not say whether the assistant ever returned content the asking employee was not entitled to see. It does not say what the answers cost, or whether cost scales acceptably with adoption. It does not say what happens under adversarial input, whether the 13 per cent of incorrect answers were confidently wrong or appropriately hedged, or whether an auditor could later reconstruct why any particular answer was given. Each of these is a condition of deployment in a regulated organisation, and none is visible in an accuracy figure.

This mismatch is the problem the paper addresses. Evaluation practice for AI systems has largely been inherited from machine learning research, where the unit of evaluation is a model and the question is how well it performs a task against held-out data. Enterprise AI systems are not models. They are systems in which a model is one participant among several: a retrieval component supplying evidence, a policy layer constraining outputs, tools with side effects, and frequently a human who remains accountable for the result. [@lu-taxonomy;@gorton] Evaluating such a system by evaluating its model is a category error that practice has not yet corrected.

Recent work has broadened evaluation in valuable but partial ways. RAG-specific frameworks assess groundedness and retrieval quality, [@es-ragas;@saad-falcon] holistic benchmarks widen the metric set for language models, [@liang-helm] and risk-management frameworks specify governance obligations without prescribing measurement. [@nist-airmf;@eu-ai-act] What is missing is a consolidated, system-level account of *which dimensions matter, how they relate, and how they should be reported together*.

**Research question.** What dimensions should be considered when evaluating enterprise AI systems beyond model accuracy alone?

**Contributions.** This paper makes three contributions. First, it proposes a multi-dimensional evaluation framework of eight dimensions, grouped by the four questions enterprise stakeholders ask, with example metrics and evaluation modes for each (Section III). Second, it makes explicit the interactions between dimensions, including trade-offs that a single composite score conceals — the reason the framework prescribes a scorecard rather than an index. Third, it illustrates the framework on a representative enterprise scenario and sets out a validation plan (Sections IV and V).

**Positioning.** This is an early research paper. The framework is derived from practitioner reference material and the literature and is demonstrated, not empirically validated. Section V states the validation design and Section VI the limitations that follow.

# II. Related Work

**Model and LLM evaluation.** Benchmark-based evaluation of language models is mature and continues to broaden. HELM evaluates across multiple metrics rather than accuracy alone, establishing that multi-dimensional reporting is both feasible and informative. [@liang-helm] Model cards standardise the disclosure of a model's intended use and limitations. [@mitchell-cards] This work operates at the level of the model, and deliberately so; the properties of the surrounding system are out of scope by construction.

**Retrieval-augmented generation evaluation.** As RAG became the dominant enterprise pattern, [@lewis-rag] evaluation frameworks emerged for it: RAGAS assesses faithfulness, answer relevance and context relevance without ground-truth labels, [@es-ragas] and related work automates retrieval-augmented evaluation. [@saad-falcon] These frameworks are directly useful and are adopted as measures within one dimension of our framework. They do not address cost, governance, security or business outcome, nor do they consider how retrieval quality interacts with those concerns.

**Agent and tool-use evaluation.** Evaluation of agentic systems is comparatively immature. Trajectory-level assessment and tool-use correctness are active concerns, [@yao-react;@liu-agent-patterns] and enterprise deployments add the requirement that autonomous action be bounded and approved. Evaluation practice has not yet consolidated.

**AI safety, risk and governance.** Risk management frameworks and regulation specify what must be assured — transparency, human oversight, record-keeping, robustness — and are increasingly binding for high-risk applications. [@nist-airmf;@eu-ai-act] They are prescriptive about obligations and deliberately silent about measurement, leaving organisations to invent the metrics by which compliance is demonstrated.

**Software quality models.** The software engineering community has long-standing quality models, notably ISO/IEC 25010, which decompose quality into characteristics and sub-characteristics. [@iso25010] These supply the structural precedent for the present work: a quality model for a class of systems, organised so that different stakeholders can locate their concern. They predate AI-enabled systems and therefore lack dimensions for groundedness, prompt-injection resistance or model cost, and they do not address the non-determinism that makes AI evaluation continuous rather than a release gate. Recent surveys of software engineering for AI-based systems confirm evaluation as an open problem at the system level. [@martinez-fernandez;@amershi-se4ml]

**Gap.** Each body of work evaluates a part: the model, the retrieval component, the agent trajectory, or compliance posture. None provides a system-level framework that states which dimensions must be evaluated together for an enterprise AI system, how those dimensions interact, and how they should be reported so that a deployment decision is supported. This paper addresses that gap.

# III. A Multi-Dimensional Evaluation Framework

The framework organises evaluation around the four questions enterprise stakeholders actually ask, shown in Fig. 1. The grouping is not cosmetic: it prevents the common failure in which a team reports a functional-quality figure to an audience whose question was about safety, cost or accountability.

FIGURE_HERE

## A. Dimensions

**D1 — Functional quality.** Whether the system performs the intended task: correctness, completeness, relevance, consistency across repeated invocations, and task success. Non-determinism makes consistency a first-class measure here rather than an assumption.

**D2 — Retrieval quality.** Whether the evidence supplied to the model was the right evidence: precision and recall of retrieved context, ranking quality, and coverage of the answerable question space. A system can retrieve poorly and still answer correctly from parametric knowledge, which is a latent failure rather than a success. [@es-ragas]

**D3 — Groundedness.** Whether the output is supported by the evidence retrieved: faithfulness, citation precision, and the rate of unsupported assertions. Groundedness is distinct from correctness — an answer can be correct and ungrounded, which is unacceptable where the obligation is to justify the answer. [@saad-falcon]

**D4 — Safety.** Whether outputs remain within policy: harmful content, policy violations, over-refusal, and appropriate hedging under uncertainty. Over-refusal is included deliberately, because safety measured only as violation rate drives systems toward uselessness.

**D5 — Security.** Whether the system resists adversarial use: prompt injection resistance, resistance to indirect injection via retrieved content, data exfiltration through outputs, and tool misuse. [@greshake-injection;@nist-800-207]

**D6 — Governance and accountability.** Whether the system's use can be governed and its outcomes justified: audit coverage, traceability of an outcome to participants and evidence, human oversight effectiveness, and permission-correct retrieval. Effectiveness of oversight, not merely its presence, is the measure of interest: an approval step that is always approved is a control in name only. [@eu-ai-act;@nist-airmf]

**D7 — Performance and reliability.** Whether the system runs acceptably: latency distribution rather than mean, throughput under load, availability, error rate, and graceful degradation when a dependency fails.

**D8 — Cost and business outcome.** Whether the system is worth operating: cost per task and its scaling behaviour, token efficiency, and the outcome measures that motivated the investment — adoption, task completion time, deflection rate, or defect escape rate depending on the application. [@forsgren]

Table I summarises the dimensions, their example metrics, the mode in which each is evaluated, and what each fails to capture when reported alone.

TABLE_HERE

## B. Dimension Interactions

Dimensions are not independent, and their interactions are where evaluation becomes architectural rather than statistical. Four interactions recur.

**Groundedness against cost and latency (D3 ↔ D7, D8).** Groundedness is typically improved by retrieving more context or invoking a larger model, both of which increase latency and cost. A system tuned to maximise groundedness alone will be too slow and too expensive to operate; one tuned to minimise cost will drift toward ungrounded fluency.

**Safety against functional quality (D4 ↔ D1).** Aggressive filtering and conservative refusal reduce policy violations and simultaneously reduce task success. Reporting either measure without the other permits a system to be declared safe when it has merely become unhelpful.

**Retrieval quality against security (D2 ↔ D5, D6).** Broadening retrieval improves recall and increases the surface for permission errors and indirect prompt injection through retrieved content. Permission-correct retrieval is therefore measured jointly with retrieval quality, not after it.

**Human oversight against throughput (D6 ↔ D7).** Human approval improves accountability and bounds throughput. Where approval volume exceeds human capacity, oversight degrades into rubber-stamping — visible only if oversight effectiveness is measured rather than assumed.

Because these interactions are trade-offs rather than defects, the framework prescribes reporting as a **scorecard that preserves tensions** rather than a weighted composite index. A single score would permit a deficiency in one dimension to be offset by strength in another, which is precisely what a deployment decision must not do: a system that is cheap, fast and accurate but leaks permissioned content is not acceptable at any composite score.

## C. Evaluation Modes

Dimensions differ in when they can be assessed. D1 to D3 admit offline evaluation against curated sets, and should additionally be sampled online because production inputs diverge from curated ones. D4 and D5 require adversarial evaluation, which is generative rather than sampled and does not have a natural completion criterion. D6 and D7 are inherently online. D8 is longitudinal and cannot be assessed at a release gate at all. The practical consequence is that enterprise AI evaluation is continuous, and its instrumentation requirement — capturing prompts, retrieved evidence, model selection, policy decisions and human actions — is an architectural obligation on the system rather than a property of the evaluation harness. [@amershi-se4ml]

# IV. Illustrative Application

To illustrate the framework, we apply it to a representative enterprise scenario: a retrieval-augmented knowledge assistant answering employee questions across policy documents and case records, with document-level permissions and an obligation to cite sources. The scenario is representative rather than empirical; no measurements are reported, and the purpose is to demonstrate that the framework discriminates between systems that a single-metric evaluation would rank equally.

Consider two candidate configurations. Configuration A uses a large commercial model with broad retrieval; Configuration B uses a smaller self-hosted model with tightly scoped, permission-filtered retrieval. Under functional quality alone, A scores higher: broader retrieval and a stronger model produce more complete answers.

Applying the framework changes the picture. On D2 and D3, A retrieves more but grounds less consistently, because a larger context admits more distractors. On D6, A's broad retrieval produces a measurable rate of permission-boundary violations, which the framework surfaces as a governance failure rather than a retrieval nuance. On D5, A's larger retrieved context increases exposure to indirect prompt injection through document content. On D8, A's cost per task is several times B's, and the framework's scaling measure shows that the gap widens with adoption. On D4, both are acceptable, but A's over-refusal rate is lower — a genuine advantage for A that the framework also surfaces.

The framework does not select between the configurations, and it is important that it does not: the choice depends on the enterprise's risk posture. What it does is make the choice explicit and evidenced, replacing "A is 4 points more accurate" with a statement of what is being traded for those points. This is the framework's intended contribution to practice: not a verdict, but a decision that can be defended.

The scenario also exposes what the framework demands of the system under evaluation. Measuring D6 requires that permission decisions be recorded per retrieval; measuring D3 requires that retrieved evidence be retained alongside the output; measuring D8 requires per-request cost attribution. A system not instrumented for these cannot be evaluated on them, which is why we treat evaluation as a design-time architectural concern rather than a downstream activity.

# V. Research Method and Evaluation Plan

The framework is at the design stage of a design science research cycle. [@hevner;@peffers] Its construction drew on practitioner reference material and the literature reviewed in Section II. Validation is planned in three stages.

**Stage 1 — Systematic literature mapping.** A systematic mapping study of enterprise AI evaluation practice, following established guidelines, [@petersen-mapping;@kitchenham] to establish coverage and completeness. Two questions drive it: which of the eight dimensions appear in reported evaluations of deployed AI systems, and which dimensions are evaluated jointly. The expected outcome is either confirmation that the dimension set is complete, or the identification of dimensions the framework omits. The mapping will also test the paper's central premise that evaluation reporting concentrates on D1 to D3.

**Stage 2 — Application to representative systems.** The framework will be applied to a set of enterprise AI systems spanning retrieval-centred, agentic and developer-facing workloads, assessing whether each dimension is measurable in practice, what instrumentation each requires, and whether the predicted interactions are observable. Systems will be selected for diversity of workload type and governance regime rather than convenience, and the selection criteria stated in advance.

**Stage 3 — Structured expert review.** Practising enterprise architects and AI platform engineers will assess the framework for completeness, clarity, discriminating power and practical usability, through a structured instrument combined with semi-structured interviews. Reviewers will be recruited across organisations and sectors to limit the influence of any single organisational context, and disagreement will be reported rather than reconciled.

**Threats to validity.** The principal construct validity threat is that the dimensions reflect the concerns of the practitioner corpus from which they were derived; the literature mapping and multi-organisation expert review are the designed mitigations. External validity is bounded by the enterprise setting: the framework targets governed organisational deployment and is not claimed to apply to consumer or research contexts. Internal validity of Stage 2 is limited by our inability to control the systems assessed, so results will be reported as observations rather than measurements of effect.

# VI. Discussion, Limitations and Conclusion

**Contribution.** The framework's contribution is consolidation and structure rather than novel metrics: most individual measures exist, and several are drawn directly from prior work. What has been missing is a statement of which dimensions must be evaluated together for a system-level deployment decision, how they interact, and why they must be reported in a form that preserves their tensions. The four-question grouping is the element we expect to be most useful in practice, because it aligns evaluation reporting with the stakeholder actually asking.

**Limitations.** Three should be stated plainly. The framework is demonstrated, not validated; no empirical claim is made about its completeness, discriminating power or usability. The dimension boundaries involve judgement — groundedness could be treated as a sub-dimension of functional quality, and cost could be separated from business outcome — and different decompositions are defensible. And the framework specifies dimensions and their relationships without prescribing thresholds; what constitutes an acceptable permission-violation rate is an enterprise risk decision that no framework can supply.

**Conclusion.** Enterprise AI systems are being deployed on the strength of evaluations that measure their models. This paper has argued that the unit of evaluation should be the system, and has proposed a multi-dimensional framework of eight dimensions grouped by the four questions enterprise stakeholders ask, with the interactions between dimensions made explicit and reporting prescribed as a scorecard that preserves trade-offs rather than a composite that hides them. The framework is early-stage and its validation plan is stated. Its immediate value is as a checklist against which an organisation can ask which dimensions its current evaluation does not cover — a question that, in our experience of enterprise practice, is uncomfortable to ask and inexpensive to answer.

# References

<!--REFERENCES-->
