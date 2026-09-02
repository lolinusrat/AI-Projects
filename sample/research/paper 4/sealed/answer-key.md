# Reference answer key — Expert Evaluation Pack, Cases 1–8

**Sealed before distribution.** The protocol requires the author's coding to be
fixed before any pack is sent, or the study measures agreement against a moving
target. The SHA-256 of this file is recorded in `SEAL.txt`; re-hashing it later
demonstrates it has not changed since sealing.

**Not included in the participant pack.** Participants receive the cases only.

Format per case: classification · `I(o)` · location · deficit and cause ·
transformation · residual.

---

## Case 1 — GDPR Art. 30, records of processing activities

**Class N.** The obligation is discharged by maintaining a register and producing
it on request. It constrains no mediated action, so no enforcement location is
implicated and the remaining fields do not apply.

*Included deliberately as an L1 discriminator.* If participants classify this as
T or O, the class boundary is not being read as intended — that is a finding
about the method's teachability, not a participant error.

## Case 2 — CSA AICM, only inventoried model versions may serve production

**Class T.** `I(o)` = { model identity and version of the call; whether that
version is in the approved inventory }. Both survive abstraction: the gateway
sees the model identifier and the inventory is a lookup.
**Location** Z4 (Z1 also defensible as a deployment gate; accept either, or both).
**Deficit** none. **Transformation** T1 — enforce there. **Residual** none material.

*Accepting Z1 or Z4 is deliberate.* Both are cuts over different scopes; the
method returns a maximal set, not a unique location.

## Case 3 — GDPR Art. 21, objection honoured wherever data is used

**Class O.** `I(o)` = { the subject's objection status; the subject's identity in
the record; the purpose of the current processing }.
**Location** Z6 — every path by which the record is further processed traverses it.
**Deficit** the objection is recorded in a consent or CRM system and is absent
from the served record — **representational**. The purpose of current processing
is not derivable at Z6 but the requester can state it — **epistemic, renderable**.
**Transformation** T2 Transport (fact) for the objection status; T2 Transport
(verdict) for purpose. Each transport spawns an integrity obligation closing at
the signing layer.
**Residual** an objection is scoped to a purpose; processing under a truthfully
declared different purpose is not distinguishable at the cut.

## Case 4 — EU AI Act Art. 55, adversarial testing of a systemic-risk model

**Class O.** `I(o)` = { whether adversarial testing occurred; its scope and
adequacy }.
**Location** Z1 — the deployment gate.
**Deficit** the fact sits inside the provider's organisational boundary and may
not cross — **authority**.
**Transformation** T2 Transport (verdict): consume the provider's attestation
rather than the evidence. Derived obligation — the attestation must be
attributable to the provider — is Class T and closes at the signing layer.
**Residual** the *adequacy* of the testing is not verifiable by the deployer.

## Case 5 — GDPR Art. 6(1)(f), legitimate-interests balancing

**Class O.** `I(o)` = { the controller's interest; the data subject's rights and
reasonable expectations; the balance between them }.
**Location** Z6, or Z4 where the processing is a model call.
**Deficit** the balance is a judgement no mechanism at the cut can render, but a
competent party can render it per purpose — **epistemic, renderable**.
**Transformation** T2 Transport (verdict): the assessment is made once, and its
outcome travels as a per-purpose authorisation the cut enforces.
**Residual** the balance is context-dependent and can go stale; the cut cannot
detect that the transported assessment no longer holds.

## Case 6 — EU AI Act Art. 13, interpretability for deployers

**Class O.** `I(o)` = { the causal basis of a given output; whether the deployer's
use of it is appropriate }.
**Location** Z4 or Z5 for what can be emitted with the output.
**Deficit** the true causal account is unavailable at any location, but
attribution, retrieved sources, confidence and documented limitations are a
defensible proxy — **epistemic, approximable**.
**Transformation** T3 Approximate-and-detect.
**Residual** the proxy is not the causal account, and appropriateness of the
deployer's use is not observable from inside the system.

*Approximable rather than unrenderable is the discriminating judgement here.*
Coding it unrenderable → Terminal is a defensible near-miss and should be
recorded as partial L2 agreement rather than disagreement.

## Case 7 — GDPR Art. 34, communicate a breach without undue delay

**Class O.** `I(o)` = { that a breach occurred; its scope; the affected subjects;
the risk level }.
**Location** no pre-effect cut exists; detection is post hoc.
**Deficit** the fact does not exist at any point before the effect —
**temporal**. Risk level is additionally **epistemic, renderable**.
**Transformation** T3 Approximate-and-detect: detective monitoring plus a
notification workflow, with human adjudication of risk transported as a verdict.
**Residual** breaches that are never detected, and everything inside the
detection interval. There is no preventive half.

## Case 8 — CSA AICM, data no longer influences a provider's systems after termination

**Class O.** `I(o)` = { what data was sent; whether it persists in or influences
the provider's systems }.
**Location** Z4 and Z7 can stop further flow; nothing can reach inside the
provider.
**Deficit** the first fact is available; the obstacle is that no location can
perform the required removal — **actuation** — compounded by **authority**, since
the provider's internals are outside the boundary.
**Transformation** T3 where the response can be approximated — stop sending,
revoke credentials, obtain a deletion attestation — otherwise **Terminal**.
**Residual** influence already absorbed into the provider's trained systems can
be neither removed nor verified from outside.

*This is the erasure case relocated to an organisational boundary.* Participants
who reach Terminal with a clearly stated residual should be scored as agreeing;
the discriminating content is naming actuation, not the label chosen after it.

---

## Scoring notes fixed in advance

- **L1** is the classification field. Case 1 is the only N.
- **L2** is the deficit-cause field, and is the substantive measure. Where a case
  carries two causes (3, 5, 7, 8), agreement on the **dominant** cause named
  above counts as agreement; naming both counts as agreement.
- **L3** is the transformation field. Report raw agreement and, separately,
  agreement **conditional on** independently-reached L2 — the conditional figure
  is the one that shows the function is applied rather than looked up.
- Two near-misses are pre-declared as partial rather than wrong: Case 2 Z1-vs-Z4,
  and Case 6 approximable-vs-unrenderable. Declaring them now prevents them being
  reclassified once responses are in hand.
