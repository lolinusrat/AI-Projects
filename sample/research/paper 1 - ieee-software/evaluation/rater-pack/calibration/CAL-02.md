# CAL-02

**Calibration item.** Score this the same way you will score the six study items. Afterwards you
and the other rater will compare scores and settle any differences against the rubric. Nothing
you record here counts toward the study.

You are scoring **this architecture description** against the five criteria in the rubric.

Section 1 describes what the system does. It is background so that you know what the
architecture is meant to cover. **Do not award credit for anything that appears only in section
1** — score only what section 2 represents.

---

## 1. What the system does — Calibration case

*(Identical to CAL-01. The same system, described differently.)*

An online retailer handles refund requests for delivered orders.

A customer opens a refund request in the account area, chooses a reason from a list, adds a
free-text description, and may attach photographs. The order, its delivery confirmation, and the
customer's purchase and refund history are already held by the retailer.

A returns-policy service determines whether the request falls inside the published returns
window for the product category and whether the stated reason is one the policy covers. Some
categories, such as perishables and personal items, are excluded regardless of anything else.

An abuse-scoring service produces a score between 0 and 1 estimating how likely the request is
to be an abuse of the refund process, based on the customer's refund history relative to their
purchase history and on patterns across accounts sharing a delivery address or payment method.
The service is retrained monthly.

A refund service brings these together. A refund is issued immediately, without anyone looking
at it, when the returns-policy service says the request is inside policy, the refund value is
£75 or less, and the abuse score is below 0.3. Everything else goes to a customer service agent.

The agent reviews the request, the order, the photographs, and the customer's history, and may
issue the refund, decline it, offer a partial refund, or ask for more information. Agents may
issue refunds up to £500. Above that a team leader must approve.

Issued refunds go to the payments provider and the order record is updated.

Customers who are declined may escalate, and the retailer's customer relations team then has to
explain how the request was assessed. A small number of these become chargeback disputes, where
the payments provider asks the retailer to evidence its decision months after the event.

---

## 2. The architecture description to be scored

### 1. Who takes part, and what each produces

| Who or what | What it produces | What kind of thing that is |
|---|---|---|
| Returns policy service | Policy determination | A rule result that binds |
| Abuse scoring service | Abuse score | An estimate, with a confidence |
| Order service | Order and delivery details | Retrieved record |
| Customer history service | Purchase and refund history | Retrieved record |
| Refund service | Automatic refund decision or routing to an agent | A determination |
| Customer service agent | Refund decision on reviewed requests | A person's judgement |
| Team leader | Refund decision above the agent limit | A person's judgement |

### 2. What conclusions rest on

The abuse score rests on the customer's purchase and refund history and on shared-address and
shared-payment linkage.

The policy determination rests on the order details and the product category.

The agent's decision rests on the request, the order, the photographs, and the customer history.

### 3. Who may influence what

The returns policy determination binds the outcome; a request outside policy cannot be refunded
automatically.

The refund service may issue a refund without review.

The agent may issue refunds; above their limit a team leader decides instead.

The abuse score does not by itself decide anything.

### 4. What stands between a conclusion and money leaving

Requests are checked against policy before an automatic refund is issued.

The automatic-refund conditions are applied by the refund service.

Requests that fail those conditions are seen by an agent before any refund is issued.

### 5. The result

A refund is issued, declined, partially issued, or more information is requested. The result is
recorded against the order and, where money moves, sent to the payments provider.
