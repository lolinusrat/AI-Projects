#!/usr/bin/env python3
"""Targeted compression pass. Whitespace-tolerant so it survives re-wrapping."""
import pathlib, re, sys

def edit(f, pairs):
    p = pathlib.Path(f); t = p.read_text(encoding="utf-8"); before = len(t.split())
    for old, new in pairs:
        pat = re.compile(r"\s+".join(map(re.escape, old.split())))
        t, n = pat.subn(lambda m: new, t, count=1)
        if not n:
            sys.exit(f"{f}: NOT FOUND -> {old[:60]}")
    p.write_text(t, encoding="utf-8")
    print(f"  {f:26s} {before:5d} -> {len(t.split()):5d}")

edit("draft-section-2.md", [(
"""**The network boundary** has exceptionally broad mediation: every external network path crosses it, and it can block traffic before it leaves the enterprise. But the traffic is encrypted, and even decrypted it is a model API call: the boundary can tell that a request is going somewhere external, and nothing else. It knows the destination and not the disclosure. **The model provider** sees the prompt in the clear and offers content filters. But it has no view of which enterprise data is sensitive, no notion of the requester's role, and no access to the entitlements that would make a disclosure legitimate. It can recognise categories of content; it cannot recognise *this* customer's unreleased pricing. **The application** holds most of the business context the obligation requires. It knows who the user is, what they are doing, which record they opened, and why. It is the only place where "legitimate business purpose" means anything at all. It is also the weakest place to enforce: there are forty applications, each implements the check differently or not at all, and an agent acting on instructions hidden in retrieved content can reach the model without passing back through the application's checks. **The AI gateway** is where most organisations put the control, and it is the most defensible single choice. Every model call goes through it, so nothing is missed, and it sees the prompt text. What it does not see is whether the text is sensitive *in this context*, who is really asking, or why. A classifier there is inferring facts the architecture already had and did not carry forward.""",
"""Two locations have broad mediation and little to decide with. **The network boundary** sees every
external path and can block traffic before it leaves, but the payload is encrypted and, decrypted, is a
model API call: it knows the destination, not the disclosure. **The model provider** sees the prompt in
the clear and offers content filters, but has no view of which enterprise data is sensitive, no notion
of the requester's role, and no access to the entitlements that would make a disclosure legitimate. It
recognises categories of content; it cannot recognise *this* customer's unreleased pricing.

Two have the context and cannot reliably act on it. **The application** holds most of the business
context — who the user is, what they are doing, which record they opened, and why — and is the only
place where "legitimate business purpose" means anything. It is also the weakest place to enforce: there
are forty applications, each implementing the check differently or not at all, and an agent acting on
instructions hidden in retrieved content reaches the model without passing back through them. **The AI
gateway**, where most organisations put the control, is the most defensible single choice: every model
call traverses it and it sees the prompt text. What it does not see is whether that text is sensitive
*in this context*, who is really asking, or why. A classifier there is inferring facts the architecture
already had and did not carry forward.""")])

edit("draft-section-3.md", [
("""AgentSpec (Wang, Poskitt and Sun, ICSE 2026) provides a domain-specific language of triggers, predicates and enforcement actions evaluated before an agent's proposed action executes. Progent (Shi et al.) represents privilege as symbolic rules over tool names and arguments, with an SMT-based check ensuring an agent's effective action space can only narrow without approval. MI9, the Organizational Control Layer and five-plane runtime architectures each propose enforcement machinery for production agents.""",
"""AgentSpec (Wang, Poskitt and Sun, ICSE 2026) provides a domain-specific language of triggers, predicates
and enforcement actions evaluated before an agent acts; Progent (Shi et al.) represents privilege as
symbolic rules over tool names and arguments, with an SMT-based check ensuring an agent's action space
can only narrow without approval; and MI9, the Organizational Control Layer and five-plane runtime
architectures each propose enforcement machinery for production agents."""),
("""The separation of decision from enforcement, with attribute retrieval as a distinct concern, is standardised in XACML and central to NIST's zero trust architecture, which also addresses where enforcement points should sit relative to resources. §4.3 sets out why that inheritance does not settle the present question: those architectures are designed so the policy-relevant attributes reach the decision function, whereas the facts a semantic AI obligation needs may have been destroyed, may require a judgement, may not yet exist, or may not be permitted to cross.""",
"""The separation of decision from enforcement, with attribute retrieval as a distinct concern, is
standardised in XACML and central to NIST's zero trust architecture. §4.3 sets out why that inheritance
does not settle the present question."""),
])

edit("draft-section-4.md", [
("""Separating decision from enforcement, and placing enforcement where it cannot be bypassed, are long settled. Saltzer and Schroeder's complete mediation, the reference monitor, XACML's PDP/PEP split and NIST's zero trust architecture all predate the problem addressed here, and §3 treats them as antecedents rather than related work. The difference is in what the policy ranges over, and in why a required fact is missing when it is.""",
"""The antecedents of §3 predate the problem addressed here. The difference is in what the policy ranges
over, and in why a required fact is missing when it is."""),
])
