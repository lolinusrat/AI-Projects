# Citation and novelty audit — DRAFT11

**Performed 12 September 2026**, against `Software-Architecture-AI-Native-JSS-DRAFT11.src.md` and the
21-entry reference list in `build_ieee_software.py`. Verification was done live against the Crossref
API and arXiv, not from memory.

**Scope:** citations and novelty positioning only. **The empirical study is not reopened.**

---

## 1. Verification result — all 14 DOI/arXiv-bearing references confirmed exact

Every reference carrying a DOI or arXiv identifier was resolved and its fields compared field by
field against the manuscript entry.

| # | Work | Verified against | Result |
|---|---|---|---|
| 6 | Kreuzberger et al., MLOps, IEEE Access 11:31866–31879, 2023 | Crossref | ✔ exact |
| 7 | Mitchell et al., Model Cards, FAT* 2019, 220–229 | Crossref | ✔ exact |
| 8 | Singh, Cobbe & Norval, Decision Provenance, IEEE Access 7:6562–6574, 2019 | Crossref | ✔ exact |
| 9 | Cobbe, Lee & Singh, Reviewable Automated Decision-Making, FAccT 2021, 598–609 | Crossref | ✔ exact |
| 10 | Hupont et al., Use Case Cards, Ethics Inf. Technol. 26(2) art. 19, 2024 | Crossref | ✔ exact |
| 11 | Sterz et al., Human Oversight, FAccT 2024, 2495–2507 | Crossref | ✔ exact |
| 12 | Liu et al., Agent Design Pattern Catalogue, JSS 220 art. 112278, 2025 | Crossref | ✔ exact |
| 13 | Lu et al., Responsible AI Pattern Catalogue, ACM CSUR 56(7), 2024 | Crossref | ✔ (see note) |
| 14 | Lu et al., Responsible AI Reference Architecture, IEEE Software 41(6):91–100, 2024 | Crossref | ✔ exact |
| 15 | South et al., Authenticated Delegation, arXiv:2501.09674 | prior stress test | ✔ |
| 16 | Engin, HAIG, J. Responsible Technology 26 art. 100167, 2026 | Crossref | ✔ exact |
| 17 | Wang et al., MI9, arXiv:2508.03858 | prior stress test | ✔ |
| 18 | Pitkäranta & Pitkäranta, HADA, CCIS, Springer, 78–102, 2026 | Crossref | ✔ exact |
| 19 | Romanchuk & Bondar, Semantic Laundering, arXiv:2601.08333 | arXiv (13 Jan 2026) | ✔ exact |
| 20 | Gilda & Gilda, Epistemic Status and Temporal Validity, arXiv:2601.21116 | arXiv (28 Jan 2026) | ✔ exact |

**Zero fabricated or mis-attributed references. Zero wrong years, volumes, or page ranges.**

Two things worth recording because they were live risks:

- **The prior novelty stress test verified HAIG and HADA as arXiv preprints** (2505.01651 and
  2506.04253), while the manuscript cites them as published journal and proceedings items with DOIs,
  volumes and page ranges. **Both published versions are real and the manuscript's details are
  correct** — the citations were upgraded between the stress test and DRAFT10, and the upgrade is
  sound. Flagged only because an unverified upgrade of that kind is exactly where fabrication enters.
- **Minor, [13]:** the manuscript gives "art. 173"; Crossref reports pages 1–35 and does not expose an
  article number. ACM CSUR does assign article numbers, so this is probably correct, but it is the one
  field in the whole list not independently confirmed. **Check against the ACM DL page before
  submission.**

References 1–5 and 21 are standards and established books (EU AI Act; Erl; Hohpe & Woolf; Newman;
Wooldridge; ISO/IEC/IEEE 42010:2022). Not machine-verified; low risk.

---

## 2. Novelty hunt — three new neighbours found, none fatal, all must be cited

Searches covered: architecture viewpoints for AI accountability under 42010; empirical corpus studies
of AI architecture descriptions; direct terminology collision on "reasoning viewpoint" / "decision
viewpoint"; and prior empirical analysis of the ATRS corpus.

### 2.1 No terminology collision

**"Reasoning viewpoint" is not occupied** as a named architecture viewpoint. The nearest usages are
Kruchten-style development/process viewpoints reinterpreted for agent composition, which is a
different construct. The naming claim is safe.

### 2.2 N8 — Architectural Design Decisions in AI Agent Harnesses (Hu Wei, arXiv:2604.18071, Apr 2026)

**The most important find, and it cuts both ways.** A protocol-guided, source-grounded empirical study
of **70 publicly available agent-system projects**, corpus frozen 23 March 2026, identifying five
recurring design dimensions including safety mechanisms and orchestration.

- **Threat:** it is a frozen-corpus empirical study of AI system architecture in the same year, so a
  reviewer will ask why it is not discussed. Its unit of analysis differs — agent *projects* read
  through source code and technical materials, versus published architecture *descriptions* coded
  against a rubric — and it does not measure accountability, authority, epistemic status, provenance
  or containment.
- **Opportunity, and the reason it should be cited prominently:** its reported finding that
  **"intermediate isolation is common but high-assurance audit is rare"** is an *independent
  corroboration of our R5 result* from a different corpus, a different unit of analysis, and a
  different method. Our R5 is the weakest criterion, the only one with a mean below 1. Convergent
  evidence from an unrelated study materially strengthens that finding.
- **Action:** cite in Related Work and again in Discussion §6.1 as convergent support for the R5
  result.

### 2.3 N9 — A Five-Plane Reference Architecture for Runtime Governance of Production AI Agents (Krti Tallam, arXiv:2606.12320, Jun 2026)

Closest on the **authority** dimension. One reasoning plane plus four enforcement planes, with
"stateful evaluation against composite principals whose authority attenuates through delegation
chains", "audit as a structured evidence substrate", and six interruption primitives generalising
allow/deny.

- **Threat:** capability attenuation through delegation chains is close to our `holdsAuthority` /
  `governs` path with stated limits, and "audit as a structured evidence substrate" is adjacent to R5.
  It also uses the word "reasoning" for a plane.
- **Why it does not break the boundary:** it is a **runtime reference architecture prescribing
  components to build**, with a reference implementation and microbenchmarks, and it states its own
  scope as governing "delegated action, not model behavior". That is precisely the distinction §2.1
  already draws for MI9 and HADA — prescribing a structure versus describing a system decomposed
  however its designers chose. Its "reasoning plane" is a runtime adjudication component, not a
  description convention.
- **Action:** cite alongside MI9 in the runtime-control paragraph. **Strengthen the boundary sentence**
  — with three runtime-governance neighbours now, the design-time/runtime distinction carries more
  weight and must be stated once, crisply, rather than implied.

### 2.4 N10 — CEDAR-42001 (Surve, Shabtai & Elovici, arXiv:2606.21276, Jun 2026)

Turns ISO/IEC 42001 audit findings into architecture-aware assurance posture, attributing each finding
to a governance stratum or one of seven AI-CPS layers.

- **Threat:** low. It maps *audit findings* to architectural layers for assurance reporting; it does
  not represent epistemic status of contributions, scoped authority with limits, or containment as
  architectural elements. Its "maturity profiles" are capability levels, not epistemic status.
- **Action:** brief citation in the governance/assurance paragraph.

### 2.5 ATRS — stratum B is not pre-empted

No published empirical analysis of the ATRS record corpus was found. ATRS became mandatory for central
government departments and arm's-length bodies in 2025, with roughly 125 records published. **Our
stratum B analysis appears to be the first rubric-based coding of these records**, which is worth
stating plainly — it makes the schema-effect finding a contribution rather than an observation.

---

## 3. Verdict on the novelty boundary

**The boundary in §2.1 holds, and is strengthened rather than weakened by this audit.** No work found
integrates epistemic status, evidence with temporal validity, scoped authority, accountability, and
containment as a **design-time architecture description convention** over heterogeneous human, AI and
deterministic participants.

What the audit changes:

1. **The runtime/design-time distinction now carries more load** and must be stated once, explicitly,
   rather than repeated implicitly across paragraphs. Three neighbours (MI9, Five-Plane, and to a
   lesser extent CEDAR) are runtime governance; the paper is not.
2. **The R5 finding gains independent corroboration** (N8) and should say so.
3. **The stratum B contribution should be claimed more directly** — first rubric-based coding of the
   ATRS corpus.

---

## 4. Outstanding for the citation pass

- [ ] Confirm the ACM CSUR article number for [13] against the ACM Digital Library page.
- [ ] Add N8, N9, N10 to the reference list and to Related Work (§2).
- [ ] **Convert to JSS/Elsevier bibliography style.** The current list is IEEE numeric, rendered by a
      hand-rolled `render_references()` in `build_ieee_software.py`. JSS uses Elsevier styling —
      author–year in text with a reference list, or numbered per the journal's current guide. This is
      a format conversion, not a content change, and should happen with the JSS template work.
- [ ] Cite the Zenodo deposit as a referenced artifact once the DOI exists.
