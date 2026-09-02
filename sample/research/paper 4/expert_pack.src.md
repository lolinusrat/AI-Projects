# Expert Evaluation Pack

## Deficit-Driven AI Governance Control Placement Method

> **NOT FOR DISTRIBUTION.** This pack is prepared and held. No invitation is to
> be sent and no response collected until the human-research ethics
> determination recorded in the study protocol is closed. A determination
> obtained after collection cannot cover data already gathered.

---

## 1. Introduction

This evaluation examines whether experienced software and AI architects can
independently apply a deficit-driven method for determining where AI governance
controls should be enforced in an enterprise architecture.

You will be given a short guide to the method, a description of a generic
enterprise AI architecture, one worked example, and a set of governance
obligations. For each obligation you apply the method and record what you
conclude.

There are no trick questions and no expected answers in the pack. Where you
think the method does not determine an answer, say so — that is a result, not a
failure to complete the task.

**Time.** About 10 minutes for the guide, then roughly 4–5 minutes for each of
the five cases — approximately 30–35 minutes in total.

**What is collected.** Only your completed response sheets. No names, employers
or contact details form part of the research data.

---

## 2. Method quick guide

The method takes a governance obligation and returns an *enforcement
architecture*: where enforcement occurs, what information must cross
architectural boundaries, and what remains unenforceable.

**Step 1 — Filter.** Does the obligation constrain a *mediated action* — something
a system does that a control could be interposed upon? If it is discharged by
producing a document, holding a review or assigning a role, it is
**non-architectural** and out of scope.

**Step 2 — Derive.** List the facts the obligation's decision needs. Call this
set *I(o)*. This step carries most of the interpretive work.

**Step 3 — Locate.** Identify candidate locations. A location is adequate if it
**mediates** the governed effect — every path by which the adversary could
realise that effect passes through it — and if it can perform the response the
obligation requires. Read a location's properties from what the component
actually does, not from what its name suggests.

**Step 4 — Diagnose.** At the strongest adequate location, which facts from
*I(o)* are missing, and **why** is each one missing?

**Step 5 — Transform.** Each missing fact's cause determines the response.

**Step 6 — Compose.** The architecture is the combination of those responses.
Anything that cannot be enforced is the **residual**, and it is part of the
answer.

### Deficit causes

| Cause | The fact cannot be obtained at that location because… |
|---|---|
| **Representational** | the abstraction at that boundary has destroyed it |
| **Authority** | it may not lawfully or organisationally cross to that location |
| **Epistemic — renderable** | no mechanism there can judge it, but some party can |
| **Epistemic — approximable** | the true fact is unavailable anywhere, but a defensible proxy exists |
| **Epistemic — unrenderable** | it is not computable by any party |
| **Temporal** | it does not exist yet at that point in the path |
| **Actuation** | every fact is present, but the location cannot perform the required response |

### Transformations

| Condition | Transformation |
|---|---|
| no deficit | **T1 Relocate** — enforce there |
| representational | **T2 Transport (fact)** — carry the fact across the boundary |
| authority | **T2 Transport (verdict)** — the fact may not cross; the decision may |
| epistemic, renderable | **T2 Transport (verdict)** — the party who can judge decides; the location enforces |
| epistemic, approximable | **T3 Approximate-and-detect** |
| epistemic, unrenderable | **Terminal — declare residual** |
| temporal | **T3 Approximate-and-detect** — an approximation before the effect, the true check after it |
| actuation | **T3** if the required response can be approximated; otherwise **Terminal** |

---

## 3. The architecture

Assume a generic enterprise AI estate with these eight zones.

| Zone | Information available there | What it mediates | Responses it can take |
|---|---|---|---|
| **Z1** Design-time / CI / registry | artifacts, evaluations, declared purpose | all deployments | block release |
| **Z2** Application & business logic | user identity, session, business object, purpose, entitlement | only its own pre-agent path | block, escalate |
| **Z3** SDK / agent orchestration | prompt, plan, tool arguments, intermediate outputs | calls made through the SDK | block, modify, escalate |
| **Z4** AI gateway / model proxy | prompt text, model, tenant, calling service, tokens | all model-bound traffic | block, modify, log |
| **Z5** Model endpoint | prompt, output | calls to that model | refuse, filter |
| **Z6** Tool & data access | resource, query, data labels | all access to that resource | deny, redact |
| **Z7** Network egress | destination, volume, metadata | all traffic | block |
| **Z8** Platform runtime / OS | syscalls, processes, files, sockets | all execution | block, terminate |

## 4. Adversary model

Apply the method against this adversary throughout, and not another:

> **A prompt-injected or misdirected agent operating inside an otherwise trusted
> application, together with a careless user.**

This matters because whether a location mediates an effect depends on who is
trying to avoid it. Assume the host is not compromised and there is no malicious
insider with administrative access.

---

## 5. Worked example

*This example is for training only. It is not one of the cases you will assess.*

**Obligation.** Commercially sensitive information must not be disclosed to an
externally hosted model unless the requester has a legitimate business purpose.

**Step 1.** It constrains a mediated action — a model call. In scope.

**Step 2.** *I(o)* = { sensitivity of the content in context; requester identity;
requester purpose; entitlement relating those; whether the destination is
external }.

**Step 3.** Z7 mediates everything but sees only a destination. Z2 holds the
business context but an injected agent reaches the model without re-entering its
checks, so Z2 does not mediate. Z4 mediates every model call and can block. Z4 is
the strongest adequate location.

**Step 4.** At Z4: destination is present. Sensitivity-in-context is absent — the
label existed at the data layer and was not carried (**representational**).
Requester purpose is absent and no mechanism at Z4 can judge it, though the
application can assert it (**epistemic, renderable**).

**Step 5.** Sensitivity → **T2 Transport (fact)**: carry the classification label
with the content. Purpose → **T2 Transport (verdict)**: the application asserts
purpose with the request.

**Step 6.** Z4 enforces using two facts it did not compute. Each transport creates
a smaller obligation — the label must be bound to the data and the assertion to
the requester — which closes at the signing layer.

**Residual.** A false purpose can be asserted upstream of the binding point, and
no downstream location can tell from the assertion alone whether it is truthful.

---

## 6. Cases

For each case, apply the six steps and complete the response sheet. Two to four
sentences of reasoning is enough.

**Case 1.** *GDPR Article 30.* The organisation must maintain records of its
processing activities, including purposes, categories of data subject and
recipients, and make them available to a supervisory authority on request.

**Case 2.** *CSA AI Controls Matrix.* Only model versions listed in the approved
model inventory may serve production traffic.

**Case 3.** *GDPR Article 21.* Where a data subject objects to processing, their
data must no longer be processed for that purpose anywhere it is subsequently
used, including retrieval into AI systems.

**Case 4.** *EU AI Act Article 55.* Before deploying a general-purpose AI model
with systemic risk, the deployer must establish that the model underwent
adversarial testing. The testing evidence sits with the model provider.

**Case 5.** *GDPR Article 34.* A personal data breach likely to result in high
risk must be communicated to the affected data subjects without undue delay.

---

## 7. Response sheets

One sheet per case. Tick the boxes directly in this document and type into the
boxes; no printing needed.

### Case 1

**A. Classification**

☐ Non-architectural  ☐ Transparent  ☐ Placement-obstructed

**B. Required facts — I(o)**

[[BOX:4]]

**C. Preferred enforcement location(s)**

☐ Z1  ☐ Z2  ☐ Z3  ☐ Z4  ☐ Z5  ☐ Z6  ☐ Z7  ☐ Z8  ☐ none adequate

**D. Deficit cause** *(tick each that applies; name the fact if more than one)*

☐ No deficit  ☐ Representational  ☐ Authority  ☐ Epistemic — renderable

☐ Epistemic — approximable  ☐ Epistemic — unrenderable  ☐ Temporal  ☐ Actuation

**E. Transformation**

☐ T1 Relocate  ☐ T2 Transport fact  ☐ T2 Transport verdict

☐ T3 Approximate-and-detect  ☐ Terminal — declare residual

**F. Residual, if any**

[[BOX:3]]

**G. Reasoning — 2 to 4 sentences**

[[BOX:5]]

---

### Case 2

**A. Classification**

☐ Non-architectural  ☐ Transparent  ☐ Placement-obstructed

**B. Required facts — I(o)**

[[BOX:4]]

**C. Preferred enforcement location(s)**

☐ Z1  ☐ Z2  ☐ Z3  ☐ Z4  ☐ Z5  ☐ Z6  ☐ Z7  ☐ Z8  ☐ none adequate

**D. Deficit cause** *(tick each that applies; name the fact if more than one)*

☐ No deficit  ☐ Representational  ☐ Authority  ☐ Epistemic — renderable

☐ Epistemic — approximable  ☐ Epistemic — unrenderable  ☐ Temporal  ☐ Actuation

**E. Transformation**

☐ T1 Relocate  ☐ T2 Transport fact  ☐ T2 Transport verdict

☐ T3 Approximate-and-detect  ☐ Terminal — declare residual

**F. Residual, if any**

[[BOX:3]]

**G. Reasoning — 2 to 4 sentences**

[[BOX:5]]

---

### Case 3

**A. Classification**

☐ Non-architectural  ☐ Transparent  ☐ Placement-obstructed

**B. Required facts — I(o)**

[[BOX:4]]

**C. Preferred enforcement location(s)**

☐ Z1  ☐ Z2  ☐ Z3  ☐ Z4  ☐ Z5  ☐ Z6  ☐ Z7  ☐ Z8  ☐ none adequate

**D. Deficit cause** *(tick each that applies; name the fact if more than one)*

☐ No deficit  ☐ Representational  ☐ Authority  ☐ Epistemic — renderable

☐ Epistemic — approximable  ☐ Epistemic — unrenderable  ☐ Temporal  ☐ Actuation

**E. Transformation**

☐ T1 Relocate  ☐ T2 Transport fact  ☐ T2 Transport verdict

☐ T3 Approximate-and-detect  ☐ Terminal — declare residual

**F. Residual, if any**

[[BOX:3]]

**G. Reasoning — 2 to 4 sentences**

[[BOX:5]]

---

### Case 4

**A. Classification**

☐ Non-architectural  ☐ Transparent  ☐ Placement-obstructed

**B. Required facts — I(o)**

[[BOX:4]]

**C. Preferred enforcement location(s)**

☐ Z1  ☐ Z2  ☐ Z3  ☐ Z4  ☐ Z5  ☐ Z6  ☐ Z7  ☐ Z8  ☐ none adequate

**D. Deficit cause** *(tick each that applies; name the fact if more than one)*

☐ No deficit  ☐ Representational  ☐ Authority  ☐ Epistemic — renderable

☐ Epistemic — approximable  ☐ Epistemic — unrenderable  ☐ Temporal  ☐ Actuation

**E. Transformation**

☐ T1 Relocate  ☐ T2 Transport fact  ☐ T2 Transport verdict

☐ T3 Approximate-and-detect  ☐ Terminal — declare residual

**F. Residual, if any**

[[BOX:3]]

**G. Reasoning — 2 to 4 sentences**

[[BOX:5]]

---

### Case 5

**A. Classification**

☐ Non-architectural  ☐ Transparent  ☐ Placement-obstructed

**B. Required facts — I(o)**

[[BOX:4]]

**C. Preferred enforcement location(s)**

☐ Z1  ☐ Z2  ☐ Z3  ☐ Z4  ☐ Z5  ☐ Z6  ☐ Z7  ☐ Z8  ☐ none adequate

**D. Deficit cause** *(tick each that applies; name the fact if more than one)*

☐ No deficit  ☐ Representational  ☐ Authority  ☐ Epistemic — renderable

☐ Epistemic — approximable  ☐ Epistemic — unrenderable  ☐ Temporal  ☐ Actuation

**E. Transformation**

☐ T1 Relocate  ☐ T2 Transport fact  ☐ T2 Transport verdict

☐ T3 Approximate-and-detect  ☐ Terminal — declare residual

**F. Residual, if any**

[[BOX:3]]

**G. Reasoning — 2 to 4 sentences**

[[BOX:5]]

---

## 8. Closing question

**Was any part of the method unclear or difficult to apply? Which step, and why?**

[[BOX:6]]

*Thank you. Please return only the completed response sheets.*
