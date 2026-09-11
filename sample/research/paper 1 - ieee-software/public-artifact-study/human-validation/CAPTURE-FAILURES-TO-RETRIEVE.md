> # ⚠ SUPERSEDED — 10 September 2026
>
> This file was generated **9 Sep 2026**, when 12 positions carried `S6.5-CAPTURE-FAILURE`.
> There are now **37**. The current work queue is **`../records/CAPTURE-FAILURES-TO-RETRIEVE.md`**,
> which covers all 37 in strict screening-position order with per-position route logs.
>
> Kept unmodified for provenance: it records the 9 Sep uniform retry (0 of 12) and the Europe PMC and
> Semantic Scholar routes attempted then.
>
> **One correction belongs here.** On 10 Sep the agent stated that no
> `CAPTURE-FAILURES-TO-RETRIEVE.md` existed. That was wrong — this file existed, in
> `human-validation/` rather than `records/`, and only `records/` had been searched. The new file
> does not replace this one's history; it supersedes it as the working queue.

# Capture failures — artifacts needing manual retrieval

**Generated 9 September 2026.** These 12 artifacts are recorded
`S6.5-CAPTURE-FAILURE` under EC-4: each is established as **open access**, and each failed
capture **from this execution environment only**. They are NOT eligibility failures — I7 passes
for all 12.

## What was already attempted, and why it is not enough

A uniform retry was run against **all 12**, in screening-position order, with no prioritisation by
how likely an artifact looked to qualify. The same fixed route sequence was applied to each:
publisher PDF → publisher landing page → every other open-access location OpenAlex lists →
Europe PMC → Semantic Scholar open-access PDF.

**Result: 0 of 12 captured.** Full per-attempt log: `records/EC4-capture-retry-record-2026-09-09.json`.

The blocks are consistent and are properties of this environment, not of the artifacts:

- **MDPI** (`10.3390/…`) returns HTTP 403 to the PDF and the landing page.
- **IEEE** (`10.1109/…`) returns the empty HTTP 202 bot challenge documented in RESUME §10.
- **ACM** (`10.1145/…`), **Taylor & Francis** (`10.1080/…`) return 403.
- **Springer** (`10.1007/…`) returns a landing page with no article text.
- Europe PMC returns 200 but holds no full text for these DOIs (they are not in the PMC corpus).
- Semantic Scholar's open-access PDF resolves back to the same blocked publisher endpoints.

**This agent has no institutional access and no browser.** A retry from here exercises the same
public routes that already failed, so it cannot substitute for a person fetching these normally.

## What to do

Retrieve each through a normal browser or institutional access, save the PDF, and record for each:
retrieval route, date, the exact artifact identity (DOI, title, venue, volume/issue/pages), and the
file's SHA-256. Then re-screen under the unchanged criteria — A0 is already PASS for all 12, so
assessment begins at I1.

**Attempt all 12 under the same procedure.** Do not retrieve only the promising-looking titles:
selective retrieval would bias the corpus toward artifacts that look likely to qualify, which is
exactly what the uniform procedure above exists to prevent.

## The 12

| pos | DOI | title | routes tried | outcomes |
|---|---|---|--:|---|
| A/32 | `10.3390/electronics14163178` | Building a Self-Explanatory Social Robot on the Basis of a | 4 | R1/R3:403, R2/R3:403, R2/R3:200, R4:200 |
| A/50 | `10.1080/0951192x.2022.2121425` | Architecture and knowledge modelling for self-organized re | 3 | R2/R3:403, R4:200, R6:403 |
| A/78 | `10.1145/3803437.3805240` | LLM Agents for AIOps in Kubernetes: An Industrial Experien | 3 | R2/R3:403, R4:200, R6:403 |
| A/85 | `10.1007/978-3-031-42592-9_8` | Designing a Reference Architecture for the C-ITS Services. | 4 | R2/R3:200, R2/R3:200, R4:None, R6:200 |
| A/92 | `10.3390/electronics12010001` | Application and Research of IoT Architecture for End-Net-C | 4 | R1/R3:403, R2/R3:403, R4:200, R6:403 |
| A/188 | `10.1109/access.2025.3571979` | A Framework Integrating Federated Learning and Fog Computi | 4 | R2/R3:202, R2/R3:403, R4:200, R6:202 |
| A/209 | `10.3390/mti9090088` | Development of a Multi-Platform AI-Based Software Interfac | 4 | R2/R3:403, R2/R3:403, R4:200, R6:403 |
| A/453 | `10.1109/access.2024.3456845` | Architecture Transformation: Integrating Smart Systems for | 4 | R2/R3:202, R2/R3:403, R4:200, R6:202 |
| A/597 | `10.3390/s22197675` | Leveraging IoT-Aware Technologies and AI Techniques for Re | 7 | R1/R3:403, R2/R3:403, R2/R3:203, R2/R3:200, R2/R3:403, R4:200, R6:403 |
| A/887 | `10.3390/app16062689` | A Low-Cost Predictive Maintenance System for CO2 Laser Cut | 5 | R1/R3:403, R2/R3:403, R2/R3:403, R4:200, R6:403 |
| A/1712 | `10.1109/access.2025.3623268` | Securing With Dual-LLM Architecture: ChatTEDU an Open Acce | 4 | R2/R3:202, R2/R3:403, R4:200, R6:202 |
| A/1804 | `10.3390/asi9040080` | LLM-Driven Modeling and Decision Support Methods for Cross | 4 | R2/R3:403, R2/R3:403, R4:200, R6:403 |

## Note on three of these

Three carry notes in the screening log flagging them as plausible inclusions lost to capture rather
than eligibility — A/1782 is a separate `I7-ACCESS` case and is **not** in this list. Those notes
exist so the EC-4 review can see what the environment cost the study; they are **not** a reason to
retrieve those three first.
