# EC-7 adjudication — 10 September 2026

Run under `records/execution-clarification-EC7-I3-consequential-boundary.md`, **in one table per
cluster, not narratively**, and **before the achieved corpus size was computed**.

**Membership change from EC-6.** Position 2563 was a member of Cluster A. The EC-6 audit failed it at
**A0**, which precedes I3, so it is no longer adjudicable here and drops out. Cluster A is six.

---

## Cluster A — the consequential-decision boundary (EC-7 Rule 1)

> An AI output satisfies I3 only where the represented workflow shows that the output **changes,
> constrains, prioritises, triggers, recommends, determines, or supplies substantive content to** a
> consequential decision or action. Mere availability to a human, informational display, or generic
> "decision support" language is insufficient.

| case | AI output | represented use | downstream decision/action | consequence | exact evidence (quoted) | I3 result |
|---|---|---|---|---|---|---|
| **B-459** Bristol NEET model | NEET risk score for a named young person aged 4–16 | tells a decision maker whether it believes a named child to be at risk, how the risk was calculated, how the score moved | whether that child is contacted and offered support | access to a service; a record about a child | *"to identify young people who might be vulnerable to becoming NEET at the earliest opportunity so that interventions can be offered in a timely way"* | **PASS** — determines whether support is offered |
| **B-1898** DWP Urgent Journal Messages | classification of a claimant message as indicating risk of harm | flags the message red in the agent caseload | which messages are surfaced as urgent and answered first | how fast a person at risk of harm is reached — health and safety | *"a machine learning model that predicts whether a message from a customer may indicate a risk of harm based on the words contained in the message"* | **PASS** — prioritises |
| **B-2052** Camden RentSense | prediction of which named tenant may not pay rent | produces a prioritised caseload in the RentSense portal, flowing to the NEC case system | which tenants in arrears are contacted, and when | access to a service; downstream, the tenancy | *"predict which tenant may or may not pay their rent"*, producing a list *recommended for contact* | **PASS** — prioritises and recommends |
| **C-1507** Problematic betting | risk score per wager | Lambda evaluates the score against a customer-configured threshold | EventBridge triggers the intervention/notification path | a player's welfare and access to a service | the diagram's explicit decision gate: Lambda evaluates the score against a threshold *before* EventBridge triggers any notification | **PASS** — triggers |
| **A-7778** Healthcare contact centre | denial-probability classification for a named patient's prior authorization | *"Predictions surface to agent consoles alongside plain-language explanations and recommended actions"*; risk-stratified thresholds govern *"appeal prioritization"* | which appeals are prioritised and what the agent is advised to do | a patient's access to medication | *"AI classification models assess denial probability by analyzing therapy type, prescriber network status, payer history, and initial documentation completeness"*; saga pattern *"prediction, human review, action, outcome logging"* | **PASS** — recommends and prioritises |
| **B/454** DVSA MOT Risk Rating | RED/AMBER/GREEN novelty rating on a tester or garage | surfaced to Vehicle Examiners in a Power BI app, used **alongside independent information such as time since last visit** | which testers or garages to visit | ordering of routine visits every station receives anyway; subject is a business | *"The tool is only used to decide which testers or garages to visit. No other decisions are made based on the tool output. Any decisions made such as disciplinary action or educational activity are only taken based on other activity such as evidence found as a result of a visit"* | **FAIL** — output available as context; the record expressly denies any decision flowing from it |

**The line the cluster now draws, stated operationally.** In every passing case the model output
**itself produces the worklist, the flag, or the trigger** — the prioritisation *is* the output. In
B/454 the output is one input a human weighs against independent information, and the record
explicitly states that the consequential decisions rest on evidence gathered at the visit, not on
the tool. A human in the loop does **not** distinguish these cases; every passing case has one.

**All six prior decisions are upheld.** Nothing in the corpus changes from Cluster A.

---

## Cluster B — I3(c), AI-determined record content (EC-7 Rule 2)

> AI-generated or transformed information satisfies I3(c) when it **materially determines the content
> of an authoritative or contestable record** that is retained or used in a consequential
> administrative, clinical, legal, compliance, financial, employment or comparable process.
> *Excluded:* a transient generated summary, narration, index, or audio rendering.

| case | AI output | represented use | record produced | retained/used in | I3(c) result |
|---|---|---|---|---|---|
| **C-070** Background checks | Textract extraction from background-check report files | populates the compliance record | written to **Amazon QLDB, an immutable ledger** | risk and compliance decisions about a person — employment | **PASS** |
| **A-2515** Neural ERP Mesh | ML-classified motor-imagery confirmation of a graft selection | *"Confirmation causes backend queries on several ERP modules … and automatically enters the selection decision into the surgical case documentation system"* | an entry in the surgical case record naming the item selected | a patient's clinical record; auditable and contestable | **PASS** — the classifier determines what is written; a misclassification writes the wrong selection |
| **POS 141** ReadForMe | extracted content rendered as audio | delivered to the user | none | — | **FAIL** — audio rendering, named in Rule 2's exclusions |
| **POS 615** Document processing | extracted content | delivered to the user | none retained as an authoritative record | — | **FAIL** |

**All four prior decisions are upheld.** Nothing in the corpus changes from Cluster B.

---

## The I1 adjudication — A-13819 against POS 6662

Both are expository-leaning papers about AI-enabled architecture; one was retained under the A-8
standing rule, the other excluded at I1. Re-decided together, as required.

| | **A-13819** — O-RAN | **POS 6662** — InSecTT |
|---|---|---|
| what it presents | **one named architecture**, component by component: near-RT RIC, non-RT RIC, xApps, rApps, O-CU/O-DU/O-RU, SMO, and the interfaces among them | **a process**: requirements collection, harmonisation, refinement, classification, architecture alignment and functionality modelling, applied across a project's heterogeneous use cases |
| the unit described | a software/network architecture | an EU project and its reusable building blocks |
| own contribution beyond exposition | §III contributes an LSTM supervised-learning scenario over O-RAN data | a requirements-harmonisation method |
| I1 verdict | **PASS** | **FAIL** |

**Operational distinction, for §16 and for any future case:** I1 asks whether the document *presents
an architecture description of a software system* — it does **not** require the architecture to be
the authors' own invention, and "reference architecture" is named in I1's own text. A document that
walks through a specific architecture's components and their interactions satisfies I1 even where
its framing is partly expository. A document that describes a **method, process or portfolio** does
not, however much architectural vocabulary it carries.

**Both prior decisions are upheld.**

---

## Net effect of EC-7

**None.** Every decision in both clusters and the I1 pair is upheld. The corpus is unchanged by this
adjudication — the changes at this stage came from EC-6, not EC-7.
