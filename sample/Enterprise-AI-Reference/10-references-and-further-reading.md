---
title: References
nav_order: 10
---

# References & Further Reading

> Standards, foundational literature and influential work underpinning the
> Enterprise AI Reference documents.

---

# Executive Summary

The guidance in this repository is not novel in every part. Much of it restates, adapts or combines established work in software architecture, platform engineering, information security and machine learning research, applied to the specific problem of enterprise AI platforms.

This document records that lineage. It serves three purposes: it lets readers verify claims against primary sources, it distinguishes the parts of this repository that are synthesis from the parts that are original architectural argument, and it gives practitioners a route into the underlying literature.

References are grouped by concern. Where a document in this repository draws directly on a source, the relationship is noted.

> **A note on currency.** Standards and regulatory instruments are revised. Verify the current edition of any standard before relying on it for compliance purposes. Research in this field moves quickly; the works listed below are included because they established a concept that remains architecturally relevant, not because they represent current state of the art.

---

# 1. Governance, Risk and Regulation

Primary sources for documents **06 – Governance & Security** and the governance dimensions in **05 – Evaluation Framework**.

## Standards and frameworks

- **NIST AI Risk Management Framework (AI RMF 1.0)**, NIST AI 100-1, National Institute of Standards and Technology, January 2023. The Govern / Map / Measure / Manage structure underpins the governance domains in document 06.
- **NIST AI RMF Generative AI Profile**, NIST AI 600-1, July 2024. Applies the AI RMF specifically to generative systems.
- **ISO/IEC 42001:2023** — *Information technology — Artificial intelligence — Management system*. The certifiable AI management-system standard; the closest analogue to ISO/IEC 27001 for AI.
- **ISO/IEC 23894:2023** — *Artificial intelligence — Guidance on risk management*.
- **ISO/IEC 22989:2022** — *Artificial intelligence — Concepts and terminology*. A useful cross-check for the vocabulary in document 09.
- **ISO/IEC 27001** — *Information security management systems*. AI governance does not replace information-security governance; it extends it.
- **Regulation (EU) 2024/1689** — the EU Artificial Intelligence Act. Its risk-tiering approach informs the risk-tier concept used in document 06.
- **OECD AI Principles**, OECD, 2019 (updated 2024).

## Security

- **OWASP Top 10 for Large Language Model Applications**, OWASP Foundation. The reference taxonomy for LLM application security risks, including prompt injection, insecure output handling and excessive agency. Directly relevant to document 06, section 17.
- **MITRE ATLAS** — *Adversarial Threat Landscape for Artificial-Intelligence Systems*. A structured knowledge base of adversarial techniques against AI systems.
- **NIST SP 800-207**, *Zero Trust Architecture*, 2020. The PDP/PEP separation used in document 06 is drawn from this lineage, which in turn derives from earlier policy-based access-control work.
- Greshake, K. et al., *Not What You've Signed Up For: Compromising Real-World LLM-Integrated Applications with Indirect Prompt Injection*, 2023. arXiv:2302.12173. The paper that established indirect prompt injection as a distinct architectural threat.

## Transparency and accountability

- Mitchell, M. et al., *Model Cards for Model Reporting*, FAT\* 2019. arXiv:1810.03993.
- Gebru, T. et al., *Datasheets for Datasets*, 2018. arXiv:1803.09010.

---

# 2. Retrieval and Knowledge

Primary sources for document **03 – Enterprise RAG & GraphRAG Patterns**.

- Lewis, P. et al., *Retrieval-Augmented Generation for Knowledge-Intensive NLP Tasks*, NeurIPS 2020. arXiv:2005.11401. The paper that named RAG.
- Karpukhin, V. et al., *Dense Passage Retrieval for Open-Domain Question Answering*, EMNLP 2020. arXiv:2004.04906.
- Robertson, S. and Zaragoza, H., *The Probabilistic Relevance Framework: BM25 and Beyond*, Foundations and Trends in Information Retrieval, 2009. Keyword retrieval remains a component of hybrid retrieval, not a legacy technique.
- Edge, D. et al., *From Local to Global: A Graph RAG Approach to Query-Focused Summarization*, 2024. arXiv:2404.16130. The reference point for the GraphRAG patterns in document 03.
- Gao, Y. et al., *Retrieval-Augmented Generation for Large Language Models: A Survey*, 2023. arXiv:2312.10997. A broad survey useful for locating specific techniques.
- Manning, C., Raghavan, P. and Schütze, H., *Introduction to Information Retrieval*, Cambridge University Press, 2008. The evaluation vocabulary used in document 03 — precision, recall, ranking cut-offs — predates the current generation of systems by decades.

---

# 3. Agents and Reasoning

Primary sources for document **04 – Enterprise Agentic AI Design Patterns**.

- Yao, S. et al., *ReAct: Synergizing Reasoning and Acting in Language Models*, ICLR 2023. arXiv:2210.03629. The reason–act–observe loop underlying the agent architecture in document 04.
- Wei, J. et al., *Chain-of-Thought Prompting Elicits Reasoning in Large Language Models*, NeurIPS 2022. arXiv:2201.11903.
- Shinn, N. et al., *Reflexion: Language Agents with Verbal Reinforcement Learning*, NeurIPS 2023. arXiv:2303.11366. The basis of the reflection pattern.
- Schick, T. et al., *Toolformer: Language Models Can Teach Themselves to Use Tools*, 2023. arXiv:2302.04761.
- Wang, L. et al., *A Survey on Large Language Model based Autonomous Agents*, 2023. arXiv:2308.11432.
- Zaharia, M. et al., *The Shift from Models to Compound AI Systems*, BAIR Blog, 2024. The argument that system design, rather than model choice, increasingly determines outcomes — a position this repository shares.

---

# 4. Evaluation

Primary sources for document **05 – Enterprise AI Evaluation Framework**.

- Liang, P. et al., *Holistic Evaluation of Language Models (HELM)*, 2022. arXiv:2211.09110. The multi-dimensional evaluation argument — that a single score is insufficient — is the direct antecedent of the evaluation dimensions in document 05.
- Es, S. et al., *RAGAS: Automated Evaluation of Retrieval Augmented Generation*, 2023. arXiv:2309.15217. Source of the groundedness and faithfulness framing used here.
- Zheng, L. et al., *Judging LLM-as-a-Judge with MT-Bench and Chatbot Arena*, NeurIPS 2023. arXiv:2306.05685. Establishes both the viability and the limitations of model-based scoring.
- Ribeiro, M. et al., *Beyond Accuracy: Behavioral Testing of NLP Models with CheckList*, ACL 2020. Behavioural test suites as an alternative to aggregate metrics.
- Bai, Y. et al., *Constitutional AI: Harmlessness from AI Feedback*, 2022. arXiv:2212.08073.
- Sculley, D. et al., *Hidden Technical Debt in Machine Learning Systems*, NeurIPS 2015. Still the clearest statement of why ML systems accumulate operational debt faster than conventional software.

---

# 5. Software Architecture

Primary sources for documents **01 – Architecture Principles** and **07 – Architecture Decision Records**.

- Richards, M. and Ford, N., *Fundamentals of Software Architecture*, O'Reilly, 2020.
- Evans, E., *Domain-Driven Design*, Addison-Wesley, 2003. The bounded-context concept underlies the separation between platform capabilities and domain applications.
- Hohpe, G. and Woolf, B., *Enterprise Integration Patterns*, Addison-Wesley, 2003.
- Kleppmann, M., *Designing Data-Intensive Applications*, O'Reilly, 2017.
- Newman, S., *Building Microservices*, 2nd edition, O'Reilly, 2021.
- Nygard, M., *Release It!*, 2nd edition, Pragmatic Bookshelf, 2018. Bulkheads, circuit breakers and graceful degradation apply to model gateways as directly as to any other remote dependency.
- Nygard, M., *Documenting Architecture Decisions*, 2011. The origin of the ADR format used in document 07.
- Bass, L., Clements, P. and Kazman, R., *Software Architecture in Practice*, 4th edition, Addison-Wesley, 2021. Source of the quality-attribute scenario technique referenced in the evaluation approach.

---

# 6. Platform Engineering and Operating Models

Primary sources for the operating-model sections of documents **02**, **04**, **06** and **08**.

- Skelton, M. and Pais, M., *Team Topologies*, IT Revolution, 2019. Platform teams, stream-aligned teams and cognitive load — the organisational model assumed throughout this repository.
- Forsgren, N., Humble, J. and Kim, G., *Accelerate*, IT Revolution, 2018. The evidence base for treating delivery capability as a measurable organisational property.
- Humble, J. and Farley, D., *Continuous Delivery*, Addison-Wesley, 2010.
- Beyer, B. et al. (eds.), *Site Reliability Engineering*, O'Reilly, 2016. Error budgets and service-level objectives transfer directly to AI platform operations.
- Morris, K., *Infrastructure as Code*, 2nd edition, O'Reilly, 2020.
- **CNCF Platforms White Paper**, Cloud Native Computing Foundation. Platform-as-a-product framing.
- **OpenTelemetry Specification**, CNCF. The tracing model assumed in the observability guidance.

---

# 7. Reading Paths

Different readers need different subsets. Three suggested routes:

**For an architect designing a platform from scratch**
Team Topologies → Fundamentals of Software Architecture → NIST AI RMF → this repository, documents 01 and 02.

**For an engineer building governed retrieval**
Lewis et al. (RAG) → Karpukhin et al. (DPR) → Edge et al. (GraphRAG) → RAGAS → OWASP Top 10 for LLM Applications → this repository, documents 03 and 05.

**For a risk, audit or compliance function**
ISO/IEC 42001 → NIST AI RMF and the Generative AI Profile → EU AI Act risk tiering → OWASP Top 10 for LLM Applications → this repository, documents 06 and 05.

---

# 8. Citing This Repository

If you reference this work:

> Loli, N. (2026). *Enterprise AI Reference: Architecture Principles, Patterns and Governance for Production AI Systems*. GitHub repository.

Please cite the specific document and version where relevant — each document carries its own version history.

---

# Contributing References

Suggestions for additional standards or foundational work are welcome through GitHub Issues, particularly:

- national or sector-specific AI regulation outside the EU and US;
- peer-reviewed evaluation methodology for retrieval and agent systems;
- published enterprise platform case studies with measured outcomes.

Additions should be primary sources rather than vendor material, and should support a claim made somewhere in the repository.

---

# Related Documents

- **01 – Enterprise AI Architecture Principles**
- **05 – Enterprise AI Evaluation Framework**
- **06 – Enterprise AI Governance & Security**
- **09 – Enterprise AI Glossary**

---

# Version History

| Version | Date | Description |
|----------|------|-------------|
| 1.0 | August 2026 | Initial public release |
