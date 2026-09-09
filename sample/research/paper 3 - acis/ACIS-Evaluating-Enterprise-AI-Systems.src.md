::: {custom-style="AcisTitle"}
Evaluating Enterprise AI Systems: A Multi-Dimensional Evaluation Framework
:::

::: {custom-style="SubType"}
Research-in-Progress
:::

::: {custom-style="AbsHeading"}
Abstract
:::

::: {custom-style="JnlBody"}
Enterprise artificial intelligence (AI) systems integrate foundation models, retrieval components, autonomous agents, external tools, enterprise data repositories, and regulatory governance controls. Consequently, evaluating model or output accuracy alone is insufficient to establish enterprise readiness. This work proposes a multi-dimensional evaluation framework designed to assess enterprise AI systems across six candidate dimensions: Quality, Knowledge and Evidence, Trust and Control, Performance, Reliability, and Economic and Business Value. The dimensions are derived by grouping measures drawn from four evaluation literatures and enterprise engineering practice according to the deployment decision each informs, and the framework is intended to support continuous assessment across all lifecycle phases, from development to production monitoring. The framework is illustrated through application to a representative enterprise Retrieval-Augmented Generation (RAG) scenario, highlighting how trade-offs across dimensions affect enterprise readiness. This paper represents early research; systematic empirical validation and domain-specific metric weighting remain future work.
:::

::: {custom-style="JnlBody"}
**Keywords** Enterprise AI, evaluation framework, retrieval-augmented generation, software quality, AI governance.
:::

<!--PAGEBREAK-->

# 1 Introduction

The deployment of generative artificial intelligence (AI) and large language models (LLMs) in enterprises shifts the object of evaluation from the isolated model to the system as a whole. An operational enterprise AI application is rarely a standalone model; rather, it functions as a compound system integrating foundation models, retrieval-augmented knowledge bases, agentic orchestrators, external tools, security boundaries, and underlying infrastructure. Consequently, a model may excel on standardized benchmarks while the compound system fails in production due to pipeline latency, security vulnerabilities, or stale context retrieval.

For instance, in an enterprise Retrieval-Augmented Generation (RAG) deployment, an LLM may return a fluent and apparently accurate answer while the surrounding system retrieves outdated documents, asserts unsupported claims, exceeds latency thresholds, incurs prohibitive token costs, or bypasses access controls. Output quality alone is therefore insufficient to establish enterprise readiness.

Measures exist for model capability, retrieval accuracy, safety guardrails, and operational performance, but are frequently assessed separately. This work investigates how they can be integrated into a unified, system-level framework suitable for enterprise governance and software engineering lifecycles, addressing the research question (**RQ**): *What dimensions should a system-level evaluation framework consider when assessing enterprise AI systems beyond model and output quality?*

The paper offers three contributions: **C1**, a multi-dimensional system-level evaluation framework across six candidate dimensions, with the derivation procedure and grouping criteria that produced them; **C2**, a structural mapping from each dimension to representative metrics, operational concerns, and continuous lifecycle stages; and **C3**, an illustration of the framework using an enterprise RAG scenario, accompanied by a three-stage research plan that states what each stage validates.

# 2 Background and Research Gap

## 2.1 Model Evaluation

Model evaluation focuses on task accuracy, fluency, and robustness under adversarial perturbation, relying on benchmark suites and standardized datasets to measure capability prior to integration, with structured reporting of assessment conditions (Hendrycks et al. 2021; Mitchell et al. 2019); surveys catalogue the proliferation of such measures for LLMs (Chang et al. 2024).

## 2.2 RAG Evaluation

With Retrieval-Augmented Generation (Lewis et al. 2020), RAG evaluation extends model-level evaluation to retrieval and generation alignment, emphasizing retrieval precision and recall, context relevance, groundedness, and faithfulness (Es et al. 2024; Saad-Falcon et al. 2024).

## 2.3 Responsible and Trustworthy AI

Governance-oriented literature addresses safety, security, privacy, and responsible AI concerns, including prompt injection resistance (Greshake et al. 2023), toxicity mitigation, data leakage prevention, role-based access enforcement, and governance under frameworks such as the EU AI Act (European Parliament and Council 2024) and the NIST AI Risk Management Framework (NIST 2023).

## 2.4 Operational Evaluation

Software engineering and Site Reliability Engineering emphasize operational characteristics such as end-to-end latency, throughput, resource consumption, availability, and error recovery (Bass et al. 2021; Forsgren et al. 2018). For enterprise AI systems, operational evaluation must also consider inference economics, including token consumption, model-serving and infrastructure costs (Chen et al. 2024; Kwon et al. 2023).

## 2.5 The Integration Gap

Specialized metrics are often evaluated separately, while engineering studies of compound AI systems report coupling between model behavior, data pipelines, architecture, and operations (Amershi et al. 2019; Gorton et al. 2023; Lu et al. 2024; Martínez-Fernández et al. 2022). This leaves an integration gap in the approaches reviewed here: they provide specialized measures but do not bring these concerns together within a unified system-level framework for evaluating enterprise AI readiness.

# 3 Proposed Multi-Dimensional Evaluation Framework

Component-level metrics remain necessary, but no individual metric is sufficient to establish enterprise readiness; the framework therefore groups them into six system-level dimensions.

The dimensions were derived analytically in three steps. **First**, evaluation concerns were extracted from each stream reviewed in Section 2, yielding a pool of candidate measures from task accuracy and retrieval precision through to latency, error rate, and cost per request. Additional concerns recurring in enterprise engineering practice—including source freshness, audit trail coverage, and realized business outcomes—were incorporated as a fifth input. **Second**, measures were grouped by the deployment decision each informs rather than by the component that produces it, subject to two criteria: a group must correspond to a distinct question an enterprise asks before or during operation, and must be independently instrumentable. **Third**, groups sharing a single question were merged—which is why cost and realized value form one dimension (Section 3.6), while latency and error behavior remain separate. Applying these criteria yielded six candidate dimensions.

The outcome is a many-to-many mapping rather than a relabeling: one stream informs several dimensions and most dimensions draw on more than one stream (Figure 1, Table 1). Every dimension traces to at least one stream and every stream to at least one dimension. Because the derivation is analytic rather than empirical, the dimensions are presented as candidates, and Step 1 of the research plan re-tests the grouping against external metric suites.

::: {custom-style="Figure"}
![](media/figure1_framework.png){width=6.3in height=3.2in}
:::

::: {custom-style="Caption"}
**Figure 1:** Integration of five evaluation inputs into six system-level dimensions across the enterprise AI lifecycle.
:::

## 3.1 Quality

The Quality dimension evaluates the properties of the delivered output relative to the user's task—whether it is correct, complete, relevant, usable, and stylistically consistent—independently of the quality of its supporting evidence. Quality alone is insufficient for enterprise readiness: an otherwise high-quality output may be unsupported, violate data controls, or arrive too late to be useful.

## 3.2 Knowledge and Evidence

The Knowledge and Evidence dimension evaluates the evidentiary basis of the output—whether the system retrieved appropriate and current sources, and whether generated claims are grounded in and traceable to them. It incorporates retrieval precision, retrieval recall, context relevance, source freshness, groundedness, and citation fidelity. The distinction from Quality is diagnostic: an answer may be correct despite unsupported evidence, or well grounded in retrieved evidence yet incomplete for the user's task.

## 3.3 Trust and Control

The Trust and Control dimension evaluates safety, security, data privacy, and adherence to organizational and regulatory requirements. Measures include resistance to direct and indirect prompt injection (Greshake et al. 2023), data loss prevention, role-based access enforcement, policy adherence, and audit trail generation.

## 3.4 Performance

The Performance dimension measures operational efficiency under varying workloads: time-to-first-token (TTFT), end-to-end latency, throughput, concurrency limits, and scalability. It concerns speed and capacity, whereas Reliability concerns continuity and recovery under failure.

## 3.5 Reliability

The Reliability dimension evaluates system resilience, fault tolerance, recoverability, and continuity of operation over time, including error rates, retry mechanisms, graceful degradation, fallback model execution, and availability.

## 3.6 Economic and Business Value

The Economic and Business Value dimension assesses financial sustainability and organizational impact through measures such as cost per task, token efficiency, infrastructure utilization, adoption, cycle-time reduction, and productivity. Cost and value form one dimension because together they address whether the system is worth running. They share a decision context but not necessarily a measurement cadence: operating cost can be monitored continuously, while realized value may require periodic or longitudinal measurement.

| Dimension | Example measures | Derived from |
|:------------------|:---------------------------------------------|:-------------------|
| Quality | Task success, correctness, completeness | Model (M); RAG (R) |
| Knowledge and Evidence | Precision, recall, groundedness, freshness | RAG (R); practice (P) |
| Trust and Control | Policy violations, injection resistance, audit coverage | Governance (G); practice (P) |
| Performance | Latency (TTFT / end-to-end), throughput, scalability | Operations (O) |
| Reliability | Error rate, retry rate, fallback, MTTR | Operations (O); practice (P) |
| Economic and Business Value | Cost per task, tokens, productivity, adoption | Operations (O); practice (P) |

::: {custom-style="Caption"}
**Table 1.** Evaluation dimensions, representative measures, and the evidence streams from which each was derived (labels as in Figure 1).
:::


The framework does not replace established software quality standards such as ISO/IEC 25010 (ISO/IEC 2023), whose characteristics remain foundational. It complements them by organizing concerns specific to compound enterprise AI architectures: context grounding and evidence retrieval, AI-specific trust and policy enforcement, and token economics tied to business outcomes. Because the six dimensions interact, optimizing one may introduce trade-offs in another, so they are assessed jointly across the lifecycle rather than at a single release gate.

The framework also intersects with Information Systems success constructs. DeLone and McLean (2003) distinguish information quality, system quality, and net benefits, corresponding broadly to Knowledge and Evidence, Performance and Reliability, and Economic and Business Value. Trust and Control has no direct counterpart, highlighting AI-specific governance concerns. This correspondence positions rather than derives the framework.

# 4 Illustrative Application

Consider a representative scenario: an employee asks an internal knowledge assistant about revised parental leave policies. The assistant retrieves across policy repositories, passes context to an LLM, and formats the response. One query raises all six questions at once:

- **Quality**: is the answer correct, complete, and specific to the employee's classification?
- **Knowledge and Evidence**: was the current policy version retrieved, and is every claim cited?
- **Trust and Control**: did retrieval respect access controls, protect sensitive data, and resist prompt injection?
- **Performance**: did the response meet the required latency SLO?
- **Reliability**: did the query complete without vector database timeouts, or fall back cleanly?
- **Economic and Business Value**: was the task cost proportionate, and did the response avoid an HR ticket?

The scenario illustrates the framework's central claim: a system can pass one dimension while failing another—correct, grounded and secure, yet undeployable on latency or cost with its business outcome unmeasured. A single model-accuracy score is therefore insufficient to represent enterprise readiness. The walkthrough demonstrates structure, not validity; no measurements are reported.

# 5 Evaluation and Research Plan

Three stages are planned, each testing a distinct property of the framework and each able to falsify part of it.

**Stage 1—coverage and non-redundancy.** Map AI evaluation benchmarks, ISO/IEC 25010 (ISO/IEC 2023), the NIST AI RMF (NIST 2023), RAGAs (Es et al. 2024) and ARES (Saad-Falcon et al. 2024) onto the six dimensions. A coverage matrix will identify potential gaps (unassigned measures) and dimensions lacking distinct measures.

**Stage 2—measurability.** Instrument representative RAG and agentic systems in CI/CD to measure instrumentation effort, telemetry overhead and inter-dimension correlations. The framework is challenged if a dimension is prohibitively costly to measure, or if dimensions move together so consistently that they are not separable.

**Stage 3—decision utility and boundary agreement.** Conduct cross-sector reviews and surveys with enterprise AI architects, software engineers and governance personnel, measuring utility and inter-rater agreement. Systematic boundary disagreement, or dimensions judged irrelevant to practitioner decision-making, would challenge the framework.

## 5.1 Threats to Validity

*Construct validity*: the six dimensions may omit relevant characteristics, and Stage 1 can detect only gaps represented in existing evaluation suites. *External validity*: generalizability beyond enterprise-grade or regulated environments remains to be tested through Stage 3's cross-sector evaluation.

# 6 Discussion and Limitations

The framework has three limitations. First, dimensions may overlap despite representing distinct decisions and instrumentation. Second, metric selection and weighting depend on organizational risk, domain criticality, and regulation. Third, completeness remains unvalidated; the Section 4 scenario is illustrative rather than experimental.

# 7 Conclusion

Evaluating enterprise AI systems requires moving beyond isolated model accuracy. This work proposes assessing enterprise readiness at the system level across six candidate dimensions—Quality, Knowledge and Evidence, Trust and Control, Performance, Reliability, and Economic and Business Value—grouped by the deployment decision each informs and applied continuously across the lifecycle. The framework represents an early conceptual step; the three-stage research plan provides a path toward systematic empirical validation.

<!--PAGEBREAK-->

# References

<!--REFERENCES-->
