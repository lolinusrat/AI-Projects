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
| Comments | 13 pages, 5 figures, 5 tables |

`cs.SE` is primary because the contribution is a reference architecture and an
evaluation method, not a model or algorithm.

## Abstract (plain text for the form)

arXiv's abstract field allows at most 1,920 characters; the PDF abstract is
2,499. Paste this condensed version (1745 characters) into the form. The PDF keeps
the full abstract; every claim here is also in it.

Enterprise organizations are moving from isolated AI experiments to shared platforms that support many AI-enabled applications. Architectures guiding that move are often expressed in terms of specific providers, frameworks and vendor services that change faster than the systems depending on them, producing architectural churn, duplicated effort and retrofitted governance. This paper proposes a technology-neutral reference architecture for enterprise AI platforms organized around reusable capabilities rather than implementation technologies. Following design science research, twelve requirements are derived from practice and the literature, and a capability model of ten domains, grouped into consumption, execution, assurance and sustainment concerns, is specified by purpose, responsibilities and dependencies. A layered reference architecture, a capability interaction model making the request path and its feedback loops explicit, and a federated operating model follow from it. The architecture is demonstrated through three enterprise scenarios and evaluated against eight criteria, combining a comparison with four commercial AI platforms, documentary triangulation against six external sources, and a technology-substitution experiment on a reference instantiation, in which replacing the model-serving realization changed no interface outside its own capability domain. The contribution is not capability-based organization itself but the derivation and evaluation of the decomposition: boundaries drawn by explicit criteria, traceability from requirements to domains, explicit placement of assurance controls along the execution path, a reproducible platform comparison, and the operationalization of boundary containment as a falsifiable architectural property.

## Index terms

Enterprise AI platform, Reference architecture, Capability model, Software architecture, Platform engineering, AI governance, Design science.


## Title arrangement with CAIN 2027

CAIN allows arXiv preprints but asks that the submission title not be used
publicly during review. The two titles therefore differ deliberately:

- **arXiv (public, this preprint):** A Capability-Based Reference Architecture for Enterprise AI Platforms
- **CAIN 2027 (anonymous submission):** Deriving and Testing Capability Boundaries for Enterprise AI Platforms

Do not use or promote the CAIN title publicly until notification (11 Jan 2027).

## Two things the submission must not do

1. **No "Submitted to CAIN 2027" note**, in the PDF or the Comments field, while
   that review is pending. The preprint stands on its own.
2. **Do not retitle this preprint** to match any later anonymous CAIN title. The
   public record keeps this title.

## Known open point

The paper refers to "an accompanying replication package" without a URL, because
the artifact is not yet public. If the artifact is later published (Zenodo, for a
DOI), the sentence in Section III should gain the URL. The three builds now share
one bibliography (all 55 references, identical numbering), so the artifact's
reference numbers apply to this preprint unchanged. *(Updated 25 September 2026:
an earlier note said the arXiv build carried one extra reference; Liu et al. has
since been added to the CAIN builds too.)*

## Provenance

Built from `../Reference_Architecture.arXiv.src.md` with:

    python3 ../build_reference_architecture.py arxiv

That source shares every correction with the CAIN sources, and differs from the
named CAIN manuscript only where the 10-page limit forced CAIN to cut:
per-domain paragraphs in Section V, longer Sections I–III wording, fuller
E5–E8, an extra sentence in Section XI-C, replication-package wording in place of
"submitted with the paper", and Table 3 placed after Scenario 1's opening
paragraph. It also binds table captions to their tables, which CAIN does not.
