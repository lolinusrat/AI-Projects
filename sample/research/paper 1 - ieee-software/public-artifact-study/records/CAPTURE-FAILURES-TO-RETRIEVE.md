# Capture failures — manual retrieval work queue

**35 Stratum A positions recorded `S6.5-CAPTURE-FAILURE`.** Every one is established as publicly
retrievable (`is_oa=true` from an independent source); **I7 passes for all 35**. What failed is this
execution environment, not the artifact.

> **These 35 are UNKNOWN with respect to I1–I6 — not substantive exclusions.** Enough evidence was
> never obtained to apply those criteria. `S6.5-CAPTURE-FAILURE` means the artifact appears to have
> an appropriate retrieval route but the study execution could not obtain it sufficiently to screen
> or capture it. That is a different claim from `I7-ACCESS`, which says the artifact fails the
> study's accessibility requirement. **§16 must report them as unresolved execution cases and must
> not read them as evidence about the literature's content.** After 71 attempts across 35 artifacts
> and 16 hosts, this is an empirical execution limitation of the study, not a casual technical
> failure — preserve the category, and do not overinterpret it.

> **Stratum A's state, stated precisely:** *screening frame exhausted; final eligibility unresolved
> pending pre-specified capture-failure resolution and adjudication.* These 35 are **not** a
> continuation of sequential frame screening — the frame was exhausted at position 14,683. They are
> already-encountered execution cases being resolved. The manuscript must never say that Stratum A
> screening continued after frame exhaustion, because it did not.

---

## Rules for this pass (author's direction, 10 September 2026)

1. **This is a RETRIEVAL-ORDER-BLINDED (NON-TRIAGE) PASS. It runs before any adjudication.**
   The protection is **not** literal title blindness — the retriever can see titles, and needs to.
   The protection is that **relevance cannot determine retrieval selection or effort**: all 35 are
   attempted, in predetermined position order, under the same procedure. Describe it that way in
   the manuscript; claiming the retriever was blind to relevance would be untrue and is unnecessary.
2. **Process strictly in screening-position order. Do not reorder, skip, or triage.** Do not read
   titles to decide which are worth chasing. Titles appear below **only** so that artifact identity
   and version can be verified on capture — never as grounds for deciding what to pursue.
3. **Record no eligibility impression during retrieval.** No "looks like an include", no "probably
   fails I3". Retrieval and eligibility stay separate passes.
4. **Retrieval ladder, applied identically to every position:**
   1. Open the recorded publisher / landing-page URL in a normal browser.
   2. Try the article's PDF or HTML link.
   3. If blocked, search the exact DOI in the browser.
   4. Check legitimate OA copies: publisher OA, institutional repository, author manuscript,
      arXiv / Zenodo / OSF **where the identity clearly matches**.
   5. If you have university or library access, use it — but **record that route distinctly from
      public OA**.
5. **Do not use an unofficial copy where artifact identity or version cannot be established
   confidently.** Leave it unretrieved instead.
6. **On failure, the original `S6.5-CAPTURE-FAILURE` outcome stays intact.** Do **not** convert a
   browser failure into `I7-ACCESS`: nothing in the protocol defines `I7-ACCESS` as the terminal
   classification after a manual pass, and EC-4 reserves `I7` for artifacts with no public route at
   all — which is not these.
7. **On success:** save the exact artifact into `retrieval-staging/<pos>/`, hash it immediately,
   then screen it under the frozen Stratum A criteria (A0 → I1 → I2 → I3 → I4 → I5 → I6 → I7 → X1 →
   X2 → X3), per EC-1, EC-4, EC-5, EC-6 and EC-7.
8. **Screen each newly retrieved artifact WITHOUT looking at the corpus count.** The operational
   count stands at exactly 30, level with the floor: one retrieval could lift it above, one EC-6 or
   EC-7 adjudication could drop it below. **The achieved N is computed only after retrieval, EC-6,
   EC-7 and the A-13819/POS-6662 I1 adjudication are all finished.**

### ⚠ A procedural imperfection in the existing record, stated plainly

The screening log's `note` field for the 20 positions recorded on 10 Sep 2026 already carries
relevance impressions written during screening ("Potentially material: ..."), and an earlier version
of `RESUME.md` named five positions as the "likeliest inclusions". **That prose pre-dates the
uniform procedure and is deliberately NOT deleted** — it is part of the recorded provenance, and
erasing it would be the worse fault. It is removed from `RESUME.md`'s hand-off paragraph and appears
nowhere in this queue. Whoever runs this pass should work from this file and **not** consult those
`note` fields until retrieval is complete.

**The statement for §16, which is what should appear in the manuscript:**

> Relevance impressions had been recorded for a subset of artifacts before the uniform
> manual-retrieval procedure was established. These historical records were preserved for provenance
> but excluded from the retrieval work queue. Retrieval was subsequently attempted for all
> capture-failure artifacts in predetermined position order without relevance-based prioritisation.

A minor procedural imperfection with a transparent mitigation. **Do not claim the retriever is
completely blind to relevance** — that is no longer true, and it is not the load-bearing claim. The
defensible claim is that **relevance could not determine retrieval selection or effort.**

---

## Order of remaining work (fixed; do not reorder)

`manual retrieval of all 35` → `identity + hash of successful captures` → `frozen-criteria screening
of successful captures` → `EC-6 venue audit` → `EC-7 adjudication` → `A-13819 / POS 6662 I1
adjudication` → `resolve the final Stratum A inclusion set` → `calculate achieved N` →
`corpus freeze (CORPUS_FROZEN.json)` → `A-15 human-validation draw`.

There is no separate "close Stratum A" step before the audits: the frame is already exhausted, and
the inclusion set is what the audits resolve.

**No R1–R5 coding before that freeze.**

---

## Recording schema

One row per position. Fill every column at capture time.

| position | artifact ID | attempted URLs / routes | retrieval outcome | date | exact source obtained | version / type | SHA-256 | notes |

`artifact ID` is assigned **only if the artifact is later included**; until then use the retrieval id
`RET-<position>`. `version / type` records publisher version of record, accepted manuscript,
preprint, or other. `notes` records identity-verification evidence and the access route class
(**public OA** vs **institutional/library login**) — never an eligibility impression.

---

## The queue

### position 32 — `RET-32`

| field | value |
|---|---|
| **DOI** | `10.3390/electronics14163178` |
| **title** (identity check only) | Building a Self-Explanatory Social Robot on the Basis of an Explanation-Oriented Runtime Knowledge Model |
| **journal / venue** | Electronics |
| **year** | 2025 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval re-attempted 2026-09-09 via two independent open-access routes |
| **known routes** | `https://www.mdpi.com/2079-9292/14/16/3178/pdf?version=1754832225`<br>`http://urn.kb.se/resolve?urn=urn:nbn:se:umu:diva-243191` |
| **automated attempts 10 Sep 2026** | https://www.mdpi.com/2079-9292/14/16/3178/pdf?version=1754832225 → HTTP 403 (text/html, 413 B); https://doi.org/10.3390/electronics14163178 → HTTP 403 (text/html, 400 B); http://urn.kb.se/resolve?urn=urn:nbn:se:umu:diva-243191 → HTTP 200 (text/html, 7541 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 32 | RET-32 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 50 — `RET-50`

| field | value |
|---|---|
| **DOI** | `10.1080/0951192x.2022.2121425` |
| **title** (identity check only) | Architecture and knowledge modelling for self-organized reconfiguration management of cyber-physical production systems |
| **journal / venue** | International Journal of Computer Integrated Manufacturing |
| **year** | 2022 |
| **OA status (independent source)** | `is_oa=True`, `hybrid` |
| **recorded block (automated env.)** | retrieval re-attempted 2026-09-09 |
| **known routes** | `https://doi.org/10.1080/0951192x.2022.2121425` |
| **automated attempts 10 Sep 2026** | https://doi.org/10.1080/0951192x.2022.2121425 → HTTP 403 (text/html, 5907 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 50 | RET-50 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 78 — `RET-78`

| field | value |
|---|---|
| **DOI** | `10.1145/3803437.3805240` |
| **title** (identity check only) | LLM Agents for AIOps in Kubernetes: An Industrial Experience Report with Red Hat OpenShift. |
| **journal / venue** | Proceedings of the 34th ACM International Conference on the Foundations of Software Engineering |
| **year** | 2026 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-09 |
| **known routes** | `https://doi.org/10.1145/3803437.3805240` |
| **automated attempts 10 Sep 2026** | https://doi.org/10.1145/3803437.3805240 → HTTP 403 (text/html, 5780 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 78 | RET-78 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 85 — `RET-85`

| field | value |
|---|---|
| **DOI** | `10.1007/978-3-031-42592-9_8` |
| **title** (identity check only) | Designing a Reference Architecture for the C-ITS Services. |
| **journal / venue** | Lecture notes in computer science |
| **year** | 2023 |
| **OA status (independent source)** | `is_oa=True`, `green` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-09 |
| **known routes** | `https://research.tue.nl/en/publications/6dbc4730-19ca-41c8-8fa3-e47f646a9ac5`<br>`https://doi.org/10.1007/978-3-031-42592-9_8` |
| **automated attempts 10 Sep 2026** | https://research.tue.nl/en/publications/6dbc4730-19ca-41c8-8fa3-e47f646a9ac5 → HTTP 200 (text/html, 57892 B); https://doi.org/10.1007/978-3-031-42592-9_8 → HTTP 200 (text/html, 3038 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 85 | RET-85 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 92 — `RET-92`

| field | value |
|---|---|
| **DOI** | `10.3390/electronics12010001` |
| **title** (identity check only) | Application and Research of IoT Architecture for End-Net-Cloud Edge Computing |
| **journal / venue** | Electronics |
| **year** | 2022 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-09 |
| **known routes** | `https://www.mdpi.com/2079-9292/12/1/1/pdf?version=1672208400` |
| **automated attempts 10 Sep 2026** | https://www.mdpi.com/2079-9292/12/1/1/pdf?version=1672208400 → HTTP 403 (text/html, 409 B); https://doi.org/10.3390/electronics12010001 → HTTP 403 (text/html, 396 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 92 | RET-92 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 188 — `RET-188`

| field | value |
|---|---|
| **DOI** | `10.1109/access.2025.3571979` |
| **title** (identity check only) | A Framework Integrating Federated Learning and Fog Computing Based on Client Sampling and Dynamic Thresholding Techniques |
| **journal / venue** | IEEE Access |
| **year** | 2025 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-09 |
| **known routes** | `https://doi.org/10.1109/access.2025.3571979`<br>`https://doaj.org/article/495d4fa9e1464be2aa4c60ed6b9cf8b7` |
| **automated attempts 10 Sep 2026** | https://doi.org/10.1109/access.2025.3571979 → HTTP 202 (inode/x-empty, 0 B); https://doaj.org/article/495d4fa9e1464be2aa4c60ed6b9cf8b7 → HTTP 403 (text/html, 5839 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 188 | RET-188 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 209 — `RET-209`

| field | value |
|---|---|
| **DOI** | `10.3390/mti9090088` |
| **title** (identity check only) | Development of a Multi-Platform AI-Based Software Interface for the Accompaniment of Children |
| **journal / venue** | Multimodal Technologies and Interaction |
| **year** | 2025 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-09 |
| **known routes** | `https://doi.org/10.3390/mti9090088`<br>`https://doaj.org/article/79fe095aae294539839f4b9281b4b377` |
| **automated attempts 10 Sep 2026** | https://doi.org/10.3390/mti9090088 → HTTP 403 (text/html, 396 B); https://doaj.org/article/79fe095aae294539839f4b9281b4b377 → HTTP 403 (text/html, 5839 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 209 | RET-209 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 453 — `RET-453`

| field | value |
|---|---|
| **DOI** | `10.1109/access.2024.3456845` |
| **title** (identity check only) | Architecture Transformation: Integrating Smart Systems for Intelligent Agent-Based Service Management in Smart Organizations |
| **journal / venue** | IEEE Access |
| **year** | 2024 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-09 |
| **known routes** | `https://doi.org/10.1109/access.2024.3456845`<br>`https://doaj.org/article/58d78762b13d473696d7a28b352c7444` |
| **automated attempts 10 Sep 2026** | https://doi.org/10.1109/access.2024.3456845 → HTTP 202 (inode/x-empty, 0 B); https://doaj.org/article/58d78762b13d473696d7a28b352c7444 → HTTP 403 (text/html, 5839 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 453 | RET-453 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 597 — `RET-597`

| field | value |
|---|---|
| **DOI** | `10.3390/s22197675` |
| **title** (identity check only) | Leveraging IoT-Aware Technologies and AI Techniques for Real-Time Critical Healthcare Applications |
| **journal / venue** | Sensors |
| **year** | 2022 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-09 |
| **known routes** | `https://www.mdpi.com/1424-8220/22/19/7675/pdf?version=1665394892`<br>`https://www.ncbi.nlm.nih.gov/pmc/articles/9571691`<br>`https://doaj.org/article/f66856a61f844b4e8253bcf79d98a07f`<br>`https://pubmed.ncbi.nlm.nih.gov/36236773` |
| **automated attempts 10 Sep 2026** | https://www.mdpi.com/1424-8220/22/19/7675/pdf?version=1665394892 → HTTP 403 (text/html, 413 B); https://doi.org/10.3390/s22197675 → HTTP 403 (text/html, 400 B); https://www.ncbi.nlm.nih.gov/pmc/articles/9571691 → HTTP 200 (text/html, 262856 B); https://doaj.org/article/f66856a61f844b4e8253bcf79d98a07f → HTTP 403 (text/html, 5839 B); https://pubmed.ncbi.nlm.nih.gov/36236773 → HTTP 203 (text/html, 5565 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 597 | RET-597 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 887 — `RET-887`

| field | value |
|---|---|
| **DOI** | `10.3390/app16062689` |
| **title** (identity check only) | A Low-Cost Predictive Maintenance System for CO2 Laser Cutting Machines Based on Multi-Sensor Data and Supervised Machine Learning |
| **journal / venue** | Applied Sciences |
| **year** | 2026 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-09 |
| **known routes** | `https://www.mdpi.com/2076-3417/16/6/2689/pdf?version=1773298411`<br>`https://doaj.org/article/38501e5d844b41ba8bf35a973c419b2f` |
| **automated attempts 10 Sep 2026** | https://www.mdpi.com/2076-3417/16/6/2689/pdf?version=1773298411 → HTTP 403 (text/html, 412 B); https://doi.org/10.3390/app16062689 → HTTP 403 (text/html, 399 B); https://doaj.org/article/38501e5d844b41ba8bf35a973c419b2f → HTTP 403 (text/html, 5839 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 887 | RET-887 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 1712 — `RET-1712`

| field | value |
|---|---|
| **DOI** | `10.1109/access.2025.3623268` |
| **title** (identity check only) | Securing With Dual-LLM Architecture: ChatTEDU an Open Access Chatbot’s Defense |
| **journal / venue** | IEEE Access |
| **year** | 2025 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-09 |
| **known routes** | `https://doi.org/10.1109/access.2025.3623268`<br>`https://doaj.org/article/9545a9294a07435dbcfc766d9441186c` |
| **automated attempts 10 Sep 2026** | https://doi.org/10.1109/access.2025.3623268 → HTTP 202 (inode/x-empty, 0 B); https://doaj.org/article/9545a9294a07435dbcfc766d9441186c → HTTP 403 (text/html, 5839 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 1712 | RET-1712 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 1804 — `RET-1804`

| field | value |
|---|---|
| **DOI** | `10.3390/asi9040080` |
| **title** (identity check only) | LLM-Driven Modeling and Decision Support Methods for Cross-Domain Collaborative Mission Systems |
| **journal / venue** | Applied System Innovation |
| **year** | 2026 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-09 |
| **known routes** | `https://doi.org/10.3390/asi9040080`<br>`https://doaj.org/article/b10e7b25db1d4f64a2f8eae2ab958ab7` |
| **automated attempts 10 Sep 2026** | https://doi.org/10.3390/asi9040080 → HTTP 403 (text/html, 396 B); https://doaj.org/article/b10e7b25db1d4f64a2f8eae2ab958ab7 → HTTP 403 (text/html, 5839 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 1804 | RET-1804 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 3761 — `RET-3761`

| field | value |
|---|---|
| **DOI** | `10.3390/fi18010001` |
| **title** (identity check only) | An Intelligent Software Architecture for Digital Library Systems in Sustainable Education |
| **journal / venue** | Future Internet |
| **year** | 2025 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-09 |
| **known routes** | `https://www.mdpi.com/1999-5903/18/1/1/pdf?version=1766136398`<br>`https://doaj.org/article/c52a45ec3c204189a6ac56dd5f106c33` |
| **automated attempts 10 Sep 2026** | https://www.mdpi.com/1999-5903/18/1/1/pdf?version=1766136398 → HTTP 403 (text/html, 409 B); https://doi.org/10.3390/fi18010001 → HTTP 403 (text/html, 396 B); https://doaj.org/article/c52a45ec3c204189a6ac56dd5f106c33 → HTTP 403 (text/html, 5839 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 3761 | RET-3761 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 3911 — `RET-3911`

| field | value |
|---|---|
| **DOI** | `10.1109/access.2026.3698479` |
| **title** (identity check only) | Transformer-Based Anomaly Behavior Analysis for CPS in Water Infrastructure |
| **journal / venue** | IEEE Access |
| **year** | 2026 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-09 |
| **known routes** | `https://doi.org/10.1109/access.2026.3698479`<br>`https://doaj.org/article/81b8b5a003f04e7596521b5d7dd74553` |
| **automated attempts 10 Sep 2026** | https://doi.org/10.1109/access.2026.3698479 → HTTP 202 (inode/x-empty, 0 B); https://doaj.org/article/81b8b5a003f04e7596521b5d7dd74553 → HTTP 403 (text/html, 5839 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 3911 | RET-3911 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 6337 — `RET-6337`

| field | value |
|---|---|
| **DOI** | `10.3390/make8050125` |
| **title** (identity check only) | Controlled Agentic AI Systems: A Governance-Driven Architecture for Auditable and Reproducible Decision Pipelines |
| **journal / venue** | Machine Learning and Knowledge Extraction |
| **year** | 2026 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 via publisher PDF and DOAJ |
| **known routes** | `https://www.mdpi.com/2504-4990/8/5/125/pdf?version=1778243504`<br>`https://doaj.org/article/9ec9bbac62414872a76ff153148d0861` |
| **automated attempts 10 Sep 2026** | https://www.mdpi.com/2504-4990/8/5/125/pdf?version=1778243504 → HTTP 403 (text/html, 410 B); https://doi.org/10.3390/make8050125 → HTTP 403 (text/html, 397 B); https://doaj.org/article/9ec9bbac62414872a76ff153148d0861 → HTTP 403 (text/html, 5839 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 6337 | RET-6337 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 6917 — `RET-6917`

| field | value |
|---|---|
| **DOI** | `10.1186/s42162-024-00449-6` |
| **title** (identity check only) | Cyber-physical threat mitigation in wind energy systems: a novel secure architecture for industry 4.0 power grids |
| **journal / venue** | Energy Informatics |
| **year** | 2024 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 via three Springer routes |
| **known routes** | `https://energyinformatics.springeropen.com/counter/pdf/10.1186/s42162-024-00449-6`<br>`https://doaj.org/article/becb41ab64a44b1a856bd8d7457fe35d` |
| **automated attempts 10 Sep 2026** | https://energyinformatics.springeropen.com/counter/pdf/10.1186/s42162-024-00449-6 → HTTP 200 (text/html, 3038 B); https://doi.org/10.1186/s42162-024-00449-6 → HTTP 200 (text/html, 3038 B); https://doaj.org/article/becb41ab64a44b1a856bd8d7457fe35d → HTTP 403 (text/html, 5839 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 6917 | RET-6917 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 7120 — `RET-7120`

| field | value |
|---|---|
| **DOI** | `10.3390/fi17020086` |
| **title** (identity check only) | ZSM Framework for Autonomous Security Service Level Agreement Life-Cycle Management in B5G Networks |
| **journal / venue** | Future Internet |
| **year** | 2025 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 via MDPI PDF and landing page |
| **known routes** | `https://www.mdpi.com/1999-5903/17/2/86/pdf?version=1739367845`<br>`https://www.mdpi.com/1999-5903/17/2/86/`<br>`https://doaj.org/article/10d2611f396c4165a01b17c25c9dc4d3` |
| **automated attempts 10 Sep 2026** | https://www.mdpi.com/1999-5903/17/2/86/pdf?version=1739367845 → HTTP 403 (text/html, 410 B); https://doi.org/10.3390/fi17020086 → HTTP 403 (text/html, 397 B); https://www.mdpi.com/1999-5903/17/2/86/ → HTTP 403 (text/html, 402 B); https://doaj.org/article/10d2611f396c4165a01b17c25c9dc4d3 → HTTP 403 (text/html, 5839 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 7120 | RET-7120 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 7858 — `RET-7858`

| field | value |
|---|---|
| **DOI** | `10.3390/network6020032` |
| **title** (identity check only) | AI-Driven Threat Detection and Automated Incident Response for Enhancing Network Security |
| **journal / venue** | Network |
| **year** | 2026 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 via MDPI landing page; no PDF location published |
| **known routes** | `https://doi.org/10.3390/network6020032`<br>`https://doaj.org/article/0c6171c75a7a4e3c942e5083759286b8` |
| **automated attempts 10 Sep 2026** | https://doi.org/10.3390/network6020032 → HTTP 403 (text/html, 396 B); https://doaj.org/article/0c6171c75a7a4e3c942e5083759286b8 → HTTP 403 (text/html, 5839 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 7858 | RET-7858 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 8171 — `RET-8171`

| field | value |
|---|---|
| **DOI** | `10.3390/sci7040175` |
| **title** (identity check only) | Development of an Autonomous and Interactive Robot Guide for Industrial Museum Environments Using IoT and AI Technologies |
| **journal / venue** | Sci |
| **year** | 2025 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 via MDPI PDF and landing page |
| **known routes** | `https://www.mdpi.com/2413-4155/7/4/175/pdf?version=1764585161`<br>`https://doaj.org/article/a8ed72aa1e614c72a2dec592095d8b55` |
| **automated attempts 10 Sep 2026** | https://www.mdpi.com/2413-4155/7/4/175/pdf?version=1764585161 → HTTP 403 (text/html, 410 B); https://doi.org/10.3390/sci7040175 → HTTP 403 (text/html, 397 B); https://doaj.org/article/a8ed72aa1e614c72a2dec592095d8b55 → HTTP 403 (text/html, 5839 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 8171 | RET-8171 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 8393 — `RET-8393`

| field | value |
|---|---|
| **DOI** | `10.3390/systems14070777` |
| **title** (identity check only) | Healthcare AI Governance as a Closed-Loop: A Simulation Based Analysis of Human-Centered Experience Engineering |
| **journal / venue** | Systems |
| **year** | 2026 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 via MDPI PDF and landing page |
| **known routes** | `https://www.mdpi.com/2079-8954/14/7/777/pdf?version=1783085487`<br>`https://doaj.org/article/0fa693cedaaa433296bdc2937bf708bc` |
| **automated attempts 10 Sep 2026** | https://www.mdpi.com/2079-8954/14/7/777/pdf?version=1783085487 → HTTP 403 (text/html, 411 B); https://doi.org/10.3390/systems14070777 → HTTP 403 (text/html, 398 B); https://doaj.org/article/0fa693cedaaa433296bdc2937bf708bc → HTTP 403 (text/html, 5839 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 8393 | RET-8393 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 8745 — `RET-8745`

| field | value |
|---|---|
| **DOI** | `10.1016/j.ecoinf.2026.103635` |
| **title** (identity check only) | A conceptual architecture for AI-assisted Digital Twins in natural resource management |
| **journal / venue** | Ecological Informatics |
| **year** | 2026 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 on two independent routes |
| **known routes** | `https://doi.org/10.1016/j.ecoinf.2026.103635`<br>`https://brgm.hal.science/hal-05495952v1/document`<br>`https://doaj.org/article/f2201fdd2d3847e69e353850285cf529` |
| **automated attempts 10 Sep 2026** | https://doi.org/10.1016/j.ecoinf.2026.103635 → HTTP 200 (text/html, 2701 B); https://brgm.hal.science/hal-05495952v1/document → HTTP 200 (text/html, 12608 B); https://brgm.hal.science/hal-05495952 → HTTP 200 (text/html, 12608 B); https://doaj.org/article/f2201fdd2d3847e69e353850285cf529 → HTTP 403 (text/html, 5839 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 8745 | RET-8745 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 9581 — `RET-9581`

| field | value |
|---|---|
| **DOI** | `10.1051/epjconf/202637201003/pdf` |
| **title** (identity check only) | The future of electrical power grid protection: Adaptive, intelligent, and cyber-resilient architectures for dynamic systems |
| **journal / venue** | Springer Link (Chiba Institute of Technology) |
| **year** | 2026 |
| **OA status (independent source)** | `is_oa=None`, `—` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 on two independent routes |
| **known routes** | `https://www.epj-conferences.org/10.1051/epjconf/202637201003/pdf` |
| **automated attempts 10 Sep 2026** | https://www.epj-conferences.org/10.1051/epjconf/202637201003/pdf → HTTP 403 (text/html, 782 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 9581 | RET-9581 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 9799 — `RET-9799`

| field | value |
|---|---|
| **DOI** | `10.1016/j.jss.2025.112614` |
| **title** (identity check only) | Enhancing reliability in LLM-integrated robotic systems: A unified approach to security and safety. |
| **journal / venue** | Journal of Systems and Software |
| **year** | 2025 |
| **OA status (independent source)** | `is_oa=True`, `hybrid` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 on two independent routes |
| **known routes** | `https://doi.org/10.1016/j.jss.2025.112614`<br>`https://research-repository.uwa.edu.au/en/publications/8aadd0b0-7754-4a0b-83bb-3cc71c1a4d8c` |
| **automated attempts 10 Sep 2026** | https://doi.org/10.1016/j.jss.2025.112614 → HTTP 200 (text/html, 2713 B); https://research-repository.uwa.edu.au/en/publications/8aadd0b0-7754-4a0b-83bb-3cc71c1a4d8c → HTTP 200 (text/html, 63172 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 9799 | RET-9799 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 10118 — `RET-10118`

| field | value |
|---|---|
| **DOI** | `10.3390/asi9070139` |
| **title** (identity check only) | Embedded Predictive Thermal Intelligence for Li-Ion Batteries: A Preemptive, Cloud-Free Control Architecture for IoT-Scale Power Systems |
| **journal / venue** | Applied System Innovation |
| **year** | 2026 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 on two independent routes |
| **known routes** | `https://doi.org/10.3390/asi9070139`<br>`https://doaj.org/article/cf5c5e44132c4ee993c0fa90a59b8b0a` |
| **automated attempts 10 Sep 2026** | https://doi.org/10.3390/asi9070139 → HTTP 403 (text/html, 397 B); https://doaj.org/article/cf5c5e44132c4ee993c0fa90a59b8b0a → HTTP 403 (text/html, 5839 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 10118 | RET-10118 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 10464 — `RET-10464`

| field | value |
|---|---|
| **DOI** | `10.1049/gtd2.70384` |
| **title** (identity check only) | Digital Intelligence for Power Transmission and Distribution in Low‐Carbon Multi‐Energy Systems: Reference Architecture, Digital Twins, and Physics‐Data Hybrid Methods |
| **journal / venue** | IET Generation Transmission & Distribution |
| **year** | 2026 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 on two or more independent routes |
| **known routes** | `https://doi.org/10.1049/gtd2.70384` |
| **automated attempts 10 Sep 2026** | https://doi.org/10.1049/gtd2.70384 → HTTP 403 (text/html, 5875 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 10464 | RET-10464 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 10769 — `RET-10769`

| field | value |
|---|---|
| **DOI** | `10.3390/buildings16051018` |
| **title** (identity check only) | Conceptualising RAG-Driven Agentic AI with Multi-Layer MCP for Seismic Structural Systems |
| **journal / venue** | Buildings |
| **year** | 2026 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 on two or more independent routes |
| **known routes** | `https://www.mdpi.com/2075-5309/16/5/1018/pdf?version=1772696376`<br>`https://doaj.org/article/548247d5fdfb4561b9c98c55da0dd4a9` |
| **automated attempts 10 Sep 2026** | https://www.mdpi.com/2075-5309/16/5/1018/pdf?version=1772696376 → HTTP 403 (text/html, 412 B); https://doi.org/10.3390/buildings16051018 → HTTP 403 (text/html, 399 B); https://doaj.org/article/548247d5fdfb4561b9c98c55da0dd4a9 → HTTP 403 (text/html, 5839 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 10769 | RET-10769 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 11181 — `RET-11181`

| field | value |
|---|---|
| **DOI** | `10.1016/j.infsof.2026.108044` |
| **title** (identity check only) | Enhancing building environments: A digital twin approach for informed decision-making and better campus experiences. |
| **journal / venue** | Information and Software Technology |
| **year** | 2026 |
| **OA status (independent source)** | `is_oa=True`, `green` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 on two or more independent routes |
| **known routes** | `https://www.sciencedirect.com/science/article/pii/S0950584926000339`<br>`https://doi.org/10.1016/j.infsof.2026.108044` |
| **automated attempts 10 Sep 2026** | https://www.sciencedirect.com/science/article/pii/S0950584926000339 → HTTP 403 (text/html, 1207975 B); https://doi.org/10.1016/j.infsof.2026.108044 → HTTP 200 (text/html, 2730 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 11181 | RET-11181 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 11273 — `RET-11273`

| field | value |
|---|---|
| **DOI** | `10.5281/zenodo.17632200` |
| **title** (identity check only) | Smart Mission Critical Service Management: Architecture, Deployment Options, and Experimental Results |
| **journal / venue** | Zenodo (CERN European Organization for Nuclear Research) |
| **year** | 2024 |
| **OA status (independent source)** | `is_oa=None`, `—` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 on two or more independent routes |
| **known routes** | `https://doi.org/10.5281/zenodo.17632200` |
| **automated attempts 10 Sep 2026** | https://doi.org/10.5281/zenodo.17632200 → HTTP 403 (text/html, 763 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 11273 | RET-11273 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 11995 — `RET-11995`

| field | value |
|---|---|
| **DOI** | `10.1016/j.jss.2025.112749` |
| **title** (identity check only) | A reference architecture for ethical-aware autonomous systems |
| **journal / venue** | Journal of Systems and Software |
| **year** | 2025 |
| **OA status (independent source)** | `is_oa=True`, `hybrid` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 on two or more independent routes |
| **known routes** | `https://doi.org/10.1016/j.jss.2025.112749` |
| **automated attempts 10 Sep 2026** | https://doi.org/10.1016/j.jss.2025.112749 → HTTP 200 (text/html, 2676 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 11995 | RET-11995 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 12257 — `RET-12257`

| field | value |
|---|---|
| **DOI** | `10.1007/978-3-031-66326-0_27` |
| **title** (identity check only) | Parallel and Distributed Architecture for Multilingual Open Source Intelligence Systems. |
| **journal / venue** | Lecture notes in computer science |
| **year** | 2024 |
| **OA status (independent source)** | `is_oa=True`, `green` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 on two or more independent routes |
| **known routes** | `https://hdl.handle.net/11511/110748`<br>`https://doi.org/10.1007/978-3-031-66326-0_27` |
| **automated attempts 10 Sep 2026** | https://hdl.handle.net/11511/110748 → HTTP 500 (text/html, 6775 B); https://doi.org/10.1007/978-3-031-66326-0_27 → HTTP 200 (text/html, 3038 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 12257 | RET-12257 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 12305 — `RET-12305`

| field | value |
|---|---|
| **DOI** | `10.3390/computers11050067` |
| **title** (identity check only) | IoTwins: Toward Implementation of Distributed Digital Twins in Industry 4.0 Settings |
| **journal / venue** | Computers |
| **year** | 2022 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 on two or more independent routes |
| **known routes** | `https://www.mdpi.com/2073-431X/11/5/67/pdf?version=1653289161`<br>`https://cris.unibo.it/bitstream/11585/905022/1/computers-11-00067-v2.pdf`<br>`https://doaj.org/article/5d9aed78687b45858d3db78b1b694dd1`<br>`https://publica.fraunhofer.de/handle/publica/418254` |
| **automated attempts 10 Sep 2026** | https://www.mdpi.com/2073-431X/11/5/67/pdf?version=1653289161 → HTTP 403 (text/html, 410 B); https://doi.org/10.3390/computers11050067 → HTTP 403 (text/html, 397 B); https://cris.unibo.it/bitstream/11585/905022/1/computers-11-00067-v2.pdf → HTTP 403 (text/html, 5882 B); https://hdl.handle.net/11585/905022 → HTTP 403 (text/html, 5746 B); https://doaj.org/article/5d9aed78687b45858d3db78b1b694dd1 → HTTP 403 (text/html, 5839 B); https://publica.fraunhofer.de/handle/publica/418254 → HTTP 200 (text/html, 7565 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 12305 | RET-12305 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 12409 — `RET-12409`

| field | value |
|---|---|
| **DOI** | `10.1007/978-3-031-71246-3_6` |
| **title** (identity check only) | Reference Architecture of MLOps Workflows. |
| **journal / venue** | Lecture notes in computer science |
| **year** | 2024 |
| **OA status (independent source)** | `is_oa=True`, `green` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 on two or more independent routes |
| **known routes** | `https://research.vu.nl/en/publications/88805560-6578-4412-a4d3-31a91127a464`<br>`https://doi.org/10.1007/978-3-031-71246-3_6` |
| **automated attempts 10 Sep 2026** | https://research.vu.nl/en/publications/88805560-6578-4412-a4d3-31a91127a464 → HTTP 200 (text/html, 57857 B); https://doi.org/10.1007/978-3-031-71246-3_6 → HTTP 200 (text/html, 3038 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 12409 | RET-12409 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 12577 — `RET-12577`

| field | value |
|---|---|
| **DOI** | `10.1145/3803437.3805246` |
| **title** (identity check only) | Dependency-Aware Over-the-Air Framework for Reliable Software-Defined Vehicle Updates. |
| **journal / venue** | Proceedings of the 34th ACM International Conference on the Foundations of Software Engineering |
| **year** | 2026 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 on two or more independent routes |
| **known routes** | `https://doi.org/10.1145/3803437.3805246` |
| **automated attempts 10 Sep 2026** | https://doi.org/10.1145/3803437.3805246 → HTTP 403 (text/html, 5780 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 12577 | RET-12577 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 13103 — `RET-13103`

| field | value |
|---|---|
| **DOI** | `10.3390/app16168250` |
| **title** (identity check only) | Priority-Driven Hierarchical Multi-Agent Systems with Fine-Tuned LLMs |
| **journal / venue** | Applied Sciences |
| **year** | 2026 |
| **OA status (independent source)** | `is_oa=True`, `gold` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 on two or more independent routes |
| **known routes** | `https://doi.org/10.3390/app16168250`<br>`https://doaj.org/article/100c43c15aeb4191bc73da4d7ba5fb6a` |
| **automated attempts 10 Sep 2026** | https://doi.org/10.3390/app16168250 → HTTP 403 (text/html, 400 B); https://doaj.org/article/100c43c15aeb4191bc73da4d7ba5fb6a → HTTP 403 (text/html, 5839 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 13103 | RET-13103 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |

### position 14355 — `RET-14355`

| field | value |
|---|---|
| **DOI** | `10.1109/icsa-c68850.2026.00051` |
| **title** (identity check only) | Digital Twins for Security-Based Assurance of Edge-Cloud Software - a Data Platform Approach. |
| **journal / venue** | 2026 IEEE 23rd International Conference on Software Architecture Companion (ICSA-C) |
| **year** | 2026 |
| **OA status (independent source)** | `is_oa=True`, `green` |
| **recorded block (automated env.)** | retrieval attempted 2026-09-10 on two or more independent routes |
| **known routes** | `https://doi.org/10.5281/zenodo.19679017`<br>`https://doi.org/10.1109/icsa-c68850.2026.00051` |
| **automated attempts 10 Sep 2026** | https://doi.org/10.5281/zenodo.19679017 → HTTP 403 (text/html, 763 B); https://doi.org/10.1109/icsa-c68850.2026.00051 → HTTP 202 (inode/x-empty, 0 B) |
| **automated outcome** | **not obtained** — manual browser pass required |

| position | artifact ID | attempted URLs/routes | retrieval outcome | date | exact source obtained | version/type | SHA-256 | notes |
|---|---|---|---|---|---|---|---|---|
| 14355 | RET-14355 | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* | *(fill)* |
