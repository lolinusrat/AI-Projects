::: {custom-style="IEEETitle"}
Evaluating Enterprise AI Systems: A Multi-Dimensional Evaluation Framework
:::

::: {custom-style="IEEEAuthor"}
Nusrat Loli
:::

::: {custom-style="IEEEAffil"}
Independent Researcher, Sydney, Australia — lolinusrat@gmail.com
:::

::: {custom-style="IEEEAbstract"}
**Abstract**—Enterprise artificial intelligence (AI) systems integrate foundation models, retrieval components, autonomous agents, external tools, enterprise data repositories, and regulatory governance controls. Consequently, evaluating model or output accuracy alone does not establish enterprise suitability. This work proposes a multi-dimensional evaluation framework designed to assess enterprise AI systems across six candidate dimensions: Quality, Knowledge and Evidence, Trust and Control, Performance, Reliability, and Economic and Business Value. The framework is intended to support continuous assessment across all lifecycle phases, from development to production monitoring. The framework is demonstrated through application to a representative enterprise Retrieval-Augmented Generation (RAG) scenario, highlighting how trade-offs across dimensions affect enterprise readiness. This paper represents early research; systematic empirical validation and domain-specific metric weighting remain future work.
:::

::: {custom-style="IEEEKeywords"}
**Index Terms**—Enterprise AI, evaluation framework, retrieval-augmented generation, software quality, AI governance, empirical software engineering.
:::

<!--SECT-1COL-->

# I. Introduction

The rapid deployment of generative artificial intelligence (AI) and large language models (LLMs) in enterprise environments marks a fundamental shift from individual model evaluation to complex system-level evaluation. An operational enterprise AI application rarely exists as a standalone model; rather, it operates as a compound system comprising foundational models, retrieval-augmented knowledge bases, agentic workflow orchestrators, external software tools, security boundaries, and infrastructure components. As a result, a foundational model may perform exceptionally well on isolated benchmarks while the overall composite system fails in operational scenarios due to pipeline latency, security breaches, or stale context retrieval.

Consider a concrete enterprise Retrieval-Augmented Generation (RAG) implementation where an employee queries an internal knowledge assistant regarding corporate policies. The underlying model can generate a fluent, syntactically coherent, and apparently accurate answer. However, the overall system may simultaneously retrieve irrelevant or outdated source documents, assert unsupported claims, exceed enterprise latency thresholds, incur prohibitive token costs, or bypass access control lists (ACLs). This disparity demonstrates that output or answer quality evaluated in isolation is insufficient on its own for determining enterprise readiness.

Existing approaches provide important measures for model capabilities, retrieval accuracy, safety guardrails, and operational performance. However, these facets are frequently assessed separately in isolated testing regimes. This work investigates how these disparate metrics can be integrated into a unified, system-level framework suitable for enterprise governance and software engineering lifecycles.

This paper addresses the primary research question (**RQ**): *What dimensions should a system-level evaluation framework consider when assessing enterprise AI systems beyond model and output quality?*

To address this question, this paper offers three primary contributions:

**C1.** A multi-dimensional system-level evaluation framework categorizing enterprise AI suitability across six candidate dimensions.

**C2.** A structural mapping from each evaluation dimension to representative metrics, operational concerns, and continuous software lifecycle stages.

**C3.** An initial illustrative demonstration using an enterprise RAG scenario, accompanied by a structured research plan for future empirical validation.

# II. Background and Research Gap

## A. Model Evaluation

Traditional NLP and model evaluation paradigms focus on static task performance, task-specific accuracy, linguistic fluency, and robustness under adversarial input perturbation. Established methodologies rely on benchmark suites and standardized task datasets to measure model capabilities prior to system integration [4], [10].

## B. RAG Evaluation

With the emergence of Retrieval-Augmented Generation architectures [6], evaluation methodologies expanded to address context retrieval and generation alignment. Key evaluation frameworks emphasize metrics such as retrieval precision, retrieval recall, context relevance, groundedness (factual alignment with retrieved context), and generation faithfulness [3], [12].

## C. Responsible and Trustworthy AI

Governance-oriented literature addresses safety, security, and ethical alignment. This domain evaluates prompt injection resistance [11], toxicity mitigation, data leakage prevention, role-based access enforcement, and compliance with emerging regulatory frameworks such as the EU AI Act [2] and the NIST AI Risk Management Framework [5].

## D. Operational Evaluation

Software engineering and Site Reliability Engineering (SRE) paradigms emphasize operational characteristics. Key measures include end-to-end request latency, throughput, resource consumption (GPU/CPU/memory), platform availability, error recovery, and direct financial costs associated with API token usage and infrastructure provisioning [1], [8].

## E. The Integration Gap

While specialized metrics exist within each distinct domain—model accuracy, retrieval quality, safety guardrails, and operational performance—they are predominantly evaluated separately. An enterprise AI system operates as a unified platform where these concerns directly interact [9], [14], [15]. This suggests an integration gap in establishing a unified evaluation framework that synthesizes these independent concerns into a coherent, system-level quality model.

# III. Proposed Multi-Dimensional Evaluation Framework

Evaluating enterprise AI requires transitioning from component-level evaluation—where model accuracy, retrieval performance, safety, and infrastructure metrics are measured in isolation—to an integrated system-level evaluation framework. Individual component metrics remain necessary, but they do not individually establish whether a system is enterprise-ready. The proposed framework groups finer-grained metrics into six overarching dimensions to capture system-level behavior and trade-offs, applied continuously across the system lifecycle rather than at a single release gate. The candidate dimensions were synthesized by reconciling the specialized evaluation concerns identified across the literature categories in Section II with recurring architectural and governance challenges observed in enterprise AI engineering practice.

<!--SECT-2COL-->

::: {custom-style="Figure"}
![](media/figure1_framework.png){width=7.0in height=3.4in}
:::

::: {custom-style="Caption"}
**Fig. 1.** Architectural shift from component-level to system-level continuous evaluation across the software engineering lifecycle.
:::

<!--SECT-1COL-->

## A. Quality

The Quality dimension addresses whether the system successfully completes the user's intended task. It encompasses semantic correctness, answer completeness, output relevance, and stylistic consistency. Evaluating Quality alone is insufficient because a generated output can be syntactically correct and comprehensive while relying on fabricated facts, leaking confidential data, or taking an unacceptable duration to execute.

## B. Knowledge and Evidence

The Knowledge and Evidence dimension assesses the retrieval mechanism and context integration supporting the system's responses. It incorporates retrieval precision, retrieval recall, context relevance, source freshness, groundedness, and citation fidelity. Evaluating this dimension in isolation is insufficient because high retrieval precision and perfect context grounding do not guarantee that the generated summary is concise, readable, or cost-effective.

## C. Trust and Control

The Trust and Control dimension evaluates safety, security, data privacy, and regulatory compliance. Subsumed measures include resistance to direct and indirect prompt injection [11], adherence to organizational policy, data loss prevention (DLP), role-based data access enforcement, and audit trail generation. This dimension alone is insufficient because a completely locked-down, highly secure system may fail to deliver functional value if access policies prevent relevant data retrieval.

## D. Performance

The Performance dimension measures the operational efficiency of the enterprise AI system under varying workloads. Key metrics include time-to-first-token (TTFT), end-to-end response latency, request throughput, concurrency limits, and system scalability. High performance alone is insufficient because rapid response generation is counterproductive if the returned information is inaccurate or unverified.

## E. Reliability

The Reliability dimension evaluates system resilience, fault tolerance, recoverability, and predictable service behaviour over time. It evaluates error rates, retry mechanisms, graceful degradation strategies, fallback model execution, and system availability. Relying solely on reliability measures is insufficient because an uptime record of 99.99% does not validate whether the underlying models are generating hallucinated content.

## F. Economic and Business Value

The Economic and Business Value dimension assesses financial sustainability and organizational impact. Subsumed metrics include cost per query, token consumption efficiency, infrastructure utilization, user adoption rates, workflow cycle-time reduction, and measurable productivity gains. Evaluating economic metrics alone is insufficient because low operational costs are meaningless if the system degrades operational decision quality.

::: {custom-style="Caption"}
**TABLE I.** Evaluation dimensions and representative measures.
:::

| Dimension | Example measures |
|:------------------------|:---------------------------------------------------------|
| Quality | Task success, correctness, completeness, semantic relevance |
| Knowledge and Evidence | Precision, recall, context relevance, groundedness, freshness |
| Trust and Control | Policy violations, prompt injection resistance, audit coverage |
| Performance | Latency (TTFT / end-to-end), throughput, scalability, concurrency |
| Reliability | Error rate, retry rate, fallback execution, recovery time (MTTR) |
| Economic and Business Value | Cost per task, token consumption, productivity, user adoption |

This proposed framework is not intended to replace established software quality standards such as ISO/IEC 25010 [13]; traditional software characteristics like functional suitability, performance efficiency, and reliability remain foundational [13]. Instead, the framework complements general software quality models by organizing concerns that emerge specifically within compound enterprise AI architectures [13]. These include context grounding and evidence retrieval, AI-specific trust and policy enforcement, and operational token economics aligned with business outcomes.

Evaluation must be applied continuously across the software engineering lifecycle—spanning development, testing, pre-production, production, and active monitoring—rather than serving as a single pre-deployment release gate. Furthermore, these six dimensions interact dynamically; optimizing for one dimension frequently introduces trade-offs in another, necessitating holistic system-level analysis.

# IV. Illustrative Application

To demonstrate the application of the multi-dimensional framework, consider a representative enterprise scenario: an employee asking an internal corporate knowledge assistant a question regarding revised parental leave policies. The assistant executes a retrieval step across policy repositories, passes context to an LLM, and formats the response.

Applying the framework to this query requires assessing all six dimensions concurrently:

- **Quality**: Is the summarized policy answer factually correct, complete, and directly addressing the employee's specific employment classification?
- **Knowledge and Evidence**: Did the system retrieve the most current version of the HR policy document, was context relevance high, and is every asserted claim explicitly supported by cited source passages?
- **Trust and Control**: Did the retrieval pipeline respect document-level security access controls, scrub sensitive personal data, and reject potential prompt injection attempts embedded in the query?
- **Performance**: Was the end-to-end response returned within the internal Service Level Objective (SLO) threshold (e.g., under 2.5 seconds)?
- **Reliability**: Did the system execute successfully without hitting vector database timeout limits, or did it cleanly trigger a fallback model upon primary service throttling?
- **Economic and Business Value**: Was the token cost for this multi-stage retrieval and generation step proportionate to the task, and did the automated answer successfully eliminate a manual ticket to HR?

This scenario illustrates a critical system reality: an enterprise AI system can pass one dimension while failing another. For example, a system may be correct, grounded and secure, yet fail enterprise deployment because of unacceptable latency or cost, while its business outcome remains unmeasured. Consequently, enterprise readiness cannot be adequately represented by a single model-accuracy score.

This scenario serves as an illustrative demonstration of the framework's structure and application, not an empirical experiment; no quantitative system measurements are reported.

# V. Evaluation and Research Plan

To validate the proposed framework systematically, a three-step research plan is proposed for future validation.

**Step 1: Literature and Framework Mapping.** Perform a systematic literature mapping of existing AI evaluation benchmarks, industry standards (e.g., ISO/IEC 25010 [13], NIST AI RMF [5]), and open-source metric suites (e.g., RAGAS [3], ARES [12]) against the six proposed dimensions to evaluate dimensional coverage and identify gaps.

**Step 2: Reference-System Evaluation.** Implement and instrument the framework across representative RAG and agentic reference systems. This step will assess metric instrumentability, runtime telemetry overhead, and the practical measurability of each dimension in CI/CD pipelines.

**Step 3: Expert Review and Qualitative Survey.** Conduct structured qualitative reviews and field surveys with enterprise AI architects, software engineers, and governance personnel. Panelists will evaluate the framework for completeness, structural clarity, domain applicability, and operational utility. Recruitment will span multiple industry sectors, and instances of practitioner disagreement regarding dimension boundaries or metric prioritization will be formally analyzed and reported.

## A. Threats to Validity

Key threats to validity include *construct validity* regarding whether the six dimensions comprehensively capture all software quality characteristics of enterprise AI systems, and *external validity* regarding whether the framework generalizes beyond heavily regulated or enterprise-grade software environments.

# VI. Discussion and Limitations

The proposed framework provides a structured approach to system-level assessment, but several conceptual and operational limitations must be acknowledged. First, the six evaluation dimensions are not completely orthogonal; overlapping boundaries exist, such as the overlap between prompt injection resistance under *Trust and Control* and execution resilience under *Reliability*. Second, not every enterprise AI application requires the instrumentation of every metric within every dimension; metric selection and weighting are heavily dependent on organizational risk profiles, domain criticality, and regulatory context. Third, the framework's completeness is not yet empirically established, and the scenario provided in Section IV serves as an illustrative conceptual walkthrough rather than an experimental validation.

# VII. Conclusion

Evaluating enterprise AI systems requires moving beyond isolated model accuracy and output fluency. This work proposes evaluating enterprise readiness at the system level across six interconnected candidate dimensions: Quality, Knowledge and Evidence, Trust and Control, Performance, Reliability, and Economic and Business Value. Applied continuously across the software engineering lifecycle, this multi-dimensional approach provides a structured foundation for evaluating complex AI applications. The framework represents an early conceptual step toward systematic enterprise AI assessment, with future work focused on empirical validation and metric mapping.

# References

<!--REFERENCES-->
