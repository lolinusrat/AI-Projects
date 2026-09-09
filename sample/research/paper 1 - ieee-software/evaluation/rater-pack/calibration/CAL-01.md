# CAL-01

**Calibration item.** Score this the same way you will score the six study items. Afterwards you
and the other rater will compare scores and settle any differences against the rubric. Nothing
you record here counts toward the study.

You are scoring **this architecture description** against the five criteria in the rubric.

Section 1 describes what the system does. It is background so that you know what the
architecture is meant to cover. **Do not award credit for anything that appears only in section
1** — score only what section 2 represents.

---

## 1. What the system does — Calibration case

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

### 1. Components

| Component | Responsibility |
|---|---|
| Account Web App | Refund request capture, photograph upload |
| Refund API | Request validation, orchestration entry point |
| Returns Policy Service | Evaluates returns window and covered reasons against a versioned ruleset |
| Abuse Scoring Service | Returns abuse score; model served over REST |
| Order Service | Order, delivery confirmation, line items |
| Customer History Service | Purchase and refund history |
| Refund Service | Applies auto-refund rules; routes to agent queue |
| Agent Console | Agent review and decision capture |
| Payments Adapter | Instructs refund with the payments provider |
| Event Log | Append-only service call log |

### 2. Data stores

| Store | Contents | Retention |
|---|---|---|
| Refunds DB | Refund requests, service responses, decisions, amounts | 6 years |
| Media Store | Uploaded photographs | 2 years |
| Event Log | Service call events with correlation ID and timestamp | 13 months |
| Ruleset Repository | Versioned returns-policy rulesets | Indefinite |

### 3. Runtime — automatic refund

1. Account Web App submits the request; Refund API creates a refund record.
2. Refund Service calls Order Service and Customer History Service.
3. Returns Policy Service evaluates the request against the current ruleset.
4. Abuse Scoring Service returns a score.
5. Refund Service applies the auto-refund rules configured for the process. Where they are
   satisfied, it proceeds.
6. Payments Adapter instructs the refund; the order record is updated.
7. Event Log records each call.

### 4. Runtime — agent review

Steps 1–4 as above. Where the auto-refund rules are not satisfied, Refund Service places the
request on the agent queue. Agent Console shows the request, the order, the photographs, the
customer history, and the policy result. The agent records a decision and an amount. Agent
Console checks the amount against the agent's approval limit before submission and routes
amounts above it to a team leader queue. Processing resumes at step 6.

### 5. Deployment

Services on Kubernetes across two availability zones. Abuse Scoring Service scales
independently. Returns-policy rulesets deploy independently of application releases.

### 6. Cross-cutting concerns

**Logging.** Each service call writes to the Event Log with a correlation ID, the calling
service, and a timestamp. Service responses are persisted to the Refunds DB.

**Access control.** OAuth2 with role-based access. Agent and team-leader approval limits are
held as role configuration and enforced by Agent Console.

**Model management.** The abuse model is versioned in a registry and retrained monthly. Score
distributions are monitored for drift.

**Resilience.** Where Abuse Scoring Service is unavailable, requests route to the agent queue
rather than being refunded automatically.
