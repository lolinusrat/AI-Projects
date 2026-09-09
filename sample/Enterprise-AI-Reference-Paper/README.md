# Paper — A Capability-Based Reference Architecture for Governed Enterprise AI Platforms

Working draft. Source of truth: [`paper.md`](paper.md).

---

## Status

| Section | State |
|---------|-------|
| 1. Introduction | Drafted — research question and contributions stated |
| 2. Background and Related Work | **Drafted from known literature; systematic search outstanding** |
| 3. Research Method | Drafted — design science, Peffers process, four evaluation methods |
| 4. Requirements | Drafted — 17 requirements, each tagged with provenance |
| 5. Capability Model | Drafted — from document 02 |
| 6. Reference Architecture | Drafted — Figure 1 layers, Figure 2 request-path controls |
| 7. Operating and Governance Model | Drafted |
| 8. Demonstration | Drafted — mapped to nine real implementations |
| 9. Evaluation | Coverage analysis and 5 scenarios executed; **expert review protocol written but not run** |
| 10–12. Discussion, Limitations, Threats | Drafted |
| 13. Conclusion | Drafted |
| Appendices A, B | Drafted |
| References | 40 entries — **each needs verification against primary source** |

---

## What is yours to do

Four items are marked inline in `paper.md` as `[AUTHOR]`:

1. **§2 — run the literature search.** Terms are pre-written in Appendix B. The gap statement in §2.8 is the claim a reviewer will attack hardest, and it currently rests on an unsearched premise. This is the largest remaining piece of work.
2. **§8.2 — verify two implementation statuses.** The Prompt Management Service directory is empty and Tethera Eval has no README, so both are stated conservatively. Promote them with evidence or keep the exclusion.
3. **§9.4 — execute the expert review.** The protocol is pre-registered, including the success criterion, so it cannot be retrofitted to a favourable result. This is the strongest independent evidence available to you.
4. **References — verify all 40.** Drafted from established literature, not fetched. Volume, page and identifier details in particular need checking.

---

## Decisions taken in the draft you should know about

**The claim is deliberately narrowed.** The contribution is stated as *integration and evaluation*, not novelty of the parts. Nearly every individual element has a precedent, and a reviewer will find them. Claiming integration is both more defensible and more accurate.

**Negative results are kept in.** §8.3 reports that prompt management did not stay where the model puts it, that guardrails decomposed further than anticipated, and that Evaluation holds unrelated mechanisms. §9.2 reports three of five scenarios as underspecified and one genuine gap (retained conversation memory holding previously permitted content). §10.3 names the three places the architecture is most likely wrong, including that the ten-domain count is descriptive rather than principled.

This costs some rhetorical strength and buys a great deal of credibility. Reviewers of design science papers are specifically alert to artefacts that evaluate perfectly against their designer's own criteria.

**The self-validation threat is stated prominently, not buried.** §8.1 and §12.3 both say plainly that designer and implementer are the same person, which makes the demonstration evidence of feasibility rather than an independent test. Third-party instantiation is named in the conclusion as the single item that would most strengthen the work.

**No outcome claims.** §9.5 has an explicit row stating that improvement in cost, speed or quality is *not claimed and not tested*. Your source material contains no data supporting such claims, and they are the first thing a reviewer would ask you to substantiate.

---

## Suggested venues

The paper is shaped for a software architecture venue rather than an ML one — the contribution is architectural, and an ML venue would ask for empirical results the work does not have.

- **ECSA** or **ICSA** — reference architecture and design science work is in scope, and both have industry tracks that fit practitioner-derived artefacts.
- **IEEE Software** — appropriate if you would rather write for practitioners than for the architecture research community; expect to cut §3 and §12 substantially.
- **CAIN** (Conference on AI Engineering) — closest topical fit for AI platform engineering specifically.

ECSA/ICSA will press hardest on §2 and §12.3. Do the literature search before submitting there.

---

## Relationship to the public repository

The paper draws on [`../Enterprise-AI-Reference/`](../Enterprise-AI-Reference/), which is the practitioner-facing form of the same material. Appendix A maps paper sections to public documents.

Keeping them separate is deliberate: the repository is guidance and can assert, while the paper must argue and must expose its own weaknesses. Text should not be copied between them without adjusting register.
