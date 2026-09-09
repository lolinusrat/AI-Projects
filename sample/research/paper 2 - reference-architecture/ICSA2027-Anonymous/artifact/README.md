# Artifact for: A Capability-Based Reference Architecture for Enterprise AI Platforms

This artifact supports the derivation, evaluation and reproducibility claims made
in the accompanying paper. It is intended to be read on its own: no knowledge of
how the work developed is required.

## Contents

| File | Supports | Contents |
|:---|:---|:---|
| `requirements-traceability.md` | C1 | Traces the twelve platform requirements to literature concerns and capability domains, distinguishing principal from contributing domain mappings. |
| `commercial-platform-evidence-matrix.md` | C3 | The 40-cell commercial-platform comparison behind Table 3, with rating, evidence source, access date, rationale and provenance for every platform–domain cell. |
| `expert-evaluation-protocol.md` | — | Protocol for a planned independent practitioner evaluation of the capability boundaries and architectural relationships. **This evaluation has not been conducted, and none of it is used as evidence in the current manuscript.** |
| `expert-review-pack.md` | — | Source for the reviewer-facing instrument: architecture, capability definitions and the Q1–Q15 review questions. Also contains internal notes marking material deliberately withheld from expert reviewers, and a draft consent statement not yet in use. |

Commercial-platform ratings are deliberately withheld from the expert instrument
so that the vendor mapping cannot anchor a reviewer's judgment about whether the
ten capability domains are complete.

## Reproducing the requirements traceability

1. Start with requirements R1–R12 in Section 4 of the paper.
2. Compare each requirement with the literature sources recorded in
   `requirements-traceability.md`. Where a requirement extends beyond what its
   sources establish, the matrix says so explicitly rather than implying the
   source carries the whole obligation.
3. Verify the principal capability-domain mapping against **Table 1** of the paper.
4. Contributing domains are listed separately where the architecture assigns
   secondary responsibility; Table 1 records only the domain that *principally*
   discharges each requirement.

## Reproducing the commercial-platform comparison

1. Use the ten capability-domain responsibilities in **Table 1** as the
   assessment criteria.
2. For each of the four platforms, inspect the official vendor documentation
   recorded in the 40-cell evidence register in
   `commercial-platform-evidence-matrix.md`.
3. Apply the predefined rubric:
   - **● substantial** — documented first-party capabilities address most
     responsibilities of the domain.
   - **◐ partial** — coverage exists but is narrower, fragmented, or omits major
     responsibilities.
   - **○ limited** — little first-party coverage is documented.
4. Compare the resulting 40 ratings with **Table 3** of the paper.

Only official vendor documentation is admissible. Blog posts, analyst reports
and third-party summaries were not used.

## Evidence provenance

Provenance is recorded per cell and is **not uniform**:

- **verified** — the source body was retrieved and the supporting text inspected.
- **researcher-read** — the source was read manually where automated retrieval was
  unreliable.
- **title-level** — the source endpoint and title were confirmed, but page
  content could not be reliably retrieved. These cells carry lower evidential
  confidence, and the matrix names the two substantial ratings that rest on
  title-level evidence alone.

All 40 ratings were assigned by a single rater. The paper discloses this in
§10.1 and treats it as a threat to validity in §11.2.

## Snapshot

Commercial-platform evidence reflects documentation available on
**15 August 2026**. These products change frequently; the comparison is a
snapshot of documented architectural coverage, not an evaluation of product
quality.

## Evaluation status

The manuscript's evaluation comprises requirements traceability, three reference
scenarios, eight evaluation criteria and the commercial-platform comparison. It
is analytical and scenario-based.

**Independent practitioner evaluation of the capability boundaries is planned
but has not been conducted, and contributes no evidence to the current
manuscript.** The paper states this limitation directly: the evaluation
establishes internal consistency and coverage, not effectiveness in practice.
