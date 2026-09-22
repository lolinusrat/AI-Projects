# arXiv submission notes

Everything the arXiv submission form asks for, so the metadata does not have to
be reconstructed from the PDF at submission time.

**Upload this file:** `A-Capability-Based-Reference-Architecture-for-Enterprise-AI-Platforms-arXiv.pdf`

Do **not** upload anything from `../CAIN2027-Anonymous/`. That manuscript is
anonymous for double-anonymous review and is frozen at the git tag
`paper3-cain2027-length-freeze`.

## Metadata

| Field | Value |
|:---|:---|
| Title | A Capability-Based Reference Architecture for Enterprise AI Platforms |
| Author | Nusrat Loli |
| Affiliation | Independent Researcher, Dallas, USA |
| ORCID | 0009-0007-2942-8261 (also printed in the PDF author block, in place of an email) |
| Primary category | `cs.SE` — Software Engineering |
| Secondary category | `cs.AI` — Artificial Intelligence |
| Comments | 12 pages, 5 figures, 5 tables |

`cs.SE` is primary because the contribution is a reference architecture and an
evaluation method, not a model or algorithm.

## Abstract (plain text for the form)

Enterprise organizations are moving from isolated artificial intelligence experiments to platforms that must support many AI-enabled applications across multiple business domains. Many architectures guiding that transition are technology-centric, expressed in terms of specific model providers, orchestration frameworks, vector stores and vendor services, all of which change far faster than the enterprise systems depending on them. The result is architectural churn, duplicated engineering effort and governance that is retrofitted rather than designed. This paper proposes an implementable, technology-neutral reference architecture for enterprise AI platforms organized around reusable architectural capabilities rather than implementation technologies. Following a design science research method, twelve platform requirements are derived from practice and the literature, and a capability model of ten domains grouped into consumption, execution, assurance and sustainment concerns is developed, with each domain specified by purpose, responsibilities and dependencies. From the capability model follow a layered reference architecture, a capability interaction model that makes the request path and its feedback loops explicit, and a federated operating model assigning ownership. The architecture is demonstrated through three representative enterprise scenarios — a knowledge assistant, an agentic workflow with human approval, and AI-assisted software engineering — and evaluated against eight criteria including requirements coverage, technology independence, extensibility and governance support. The evaluation combines a comparative assessment against four commercial enterprise AI platforms, documentary triangulation against six external governance frameworks, capability models and reference architectures, and a technology-substitution experiment against a reference instantiation. In that experiment, replacing the model-serving realization changed no interface outside its own capability domain. Capability-oriented practitioner frameworks also argue that capabilities outlast the technologies realizing them; the contribution here is not capability-based organization itself but the derivation and evaluation of the decomposition: explicit boundary criteria, traceability from requirements to domains, assurance placed on the execution path, a reproducible comparison against commercial platforms, and the operationalization of boundary containment as a falsifiable architectural property.

## Index terms

Enterprise AI platform, Reference architecture, Capability model, Software architecture, Platform engineering, AI governance, Design science.


## Two things the submission must not do

1. **No "Submitted to CAIN 2027" note**, in the PDF or the Comments field, while
   that review is pending. The preprint stands on its own.
2. **Do not retitle this preprint** to match any later anonymous CAIN title. The
   public record keeps this title.

## Known open point

The paper refers to "an accompanying replication package" without a URL, because
the artifact is not yet public. If the artifact is later published (Zenodo, for a
DOI), two things follow:

- the sentence in Section III should gain the URL;
- the artifact's own reference numbers are keyed to the **CAIN** bibliography.
  The arXiv build carries one extra reference (Liu et al., [32]), so every
  reference from [32] onward shifts by one. An arXiv-specific artifact copy would
  be needed before publishing it beside this preprint.

## Provenance

Built from `../Reference_Architecture.arXiv.src.md` with:

    python3 ../build_reference_architecture.py arxiv

That source is the named CAIN manuscript plus exactly three arXiv-specific
changes: the Liu et al. near-neighbour comparison, "among the sources examined"
in place of an absolute claim, and replication-package wording in place of
"submitted with the paper".
