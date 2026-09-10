# Cover letter — EMSE Special Issue, "Agentic Software Engineering: The Rise of AI Teammates"

Dear Guest Editors (Prof. Ahmed E. Hassan, Dr Hao Li, Dr Haoxiang Zhang),

We submit *"What Benchmark Construction Leaves Out: Measuring Selection-Induced
Distribution Shift in the Attribute Stage of Coding-Agent Benchmark
Construction"* for consideration in the special issue on Agentic Software
Engineering.

**Why this manuscript fits the special issue.** The call concerns AI agents as
teammates in real software projects, and much of the work it invites — agent
code quality, review dynamics, failure taxonomies, testing contribution —
depends on being able to say how well agents perform on software-engineering
work. That claim is almost always established on benchmarks built by filtering
real pull requests. Our paper measures what that filtering does to the work
being represented.

We reconstruct a defined population of 15,561 merged, source-changing pull
requests across 18 repositories, four languages and three project kinds, and
apply the attribute stage of SWE-bench's published criteria, executed from the
project's own collection code. Admitted tasks are substantially larger in net
change size (SMD 0.54, 90% CI [0.405, 0.655]) and materially more likely to be
bug fixes (RR 1.41–1.52, bounded CI [1.307, 1.776]), with admission rates from
0.0% to 34.4% across repositories. A single criterion — the requirement that a
pull request close a GitHub issue — excludes 85.2% of the population, including
two repositories entirely.

We are candid that the manuscript studies human-authored pull requests and runs
no agent. We believe it belongs in this special issue nonetheless, because the
readiness question the issue addresses — *can agents be given this work?* — is
answered today using benchmarks whose relationship to real work has not been
measured. Our final section shows how the method transfers directly to an
organisation's own repositories, which is the setting in which delegation
decisions are actually made. If the editors judge the fit too indirect, we would
be glad to have the manuscript considered for the journal's regular track.

**Rigour and reproducibility.** The protocol was frozen and hashed before any
repository was drawn; fifteen amendments are logged with dates and rationale,
each made before the corresponding outcome was inspected. Effect thresholds and
a precision-based proceed/stop rule were fixed in advance, so a tightly
estimated null would have been reportable. Inference is repository-clustered,
and headline results are stable under leave-one-repository-out resampling. We
release the protocol, amendment log, manifests, raw data with a recorded
SHA-256, the classifier prompt and outputs, and all analysis code.

We also report five defects in our own instrumentation that conformance
auditing caught before the corresponding outcomes were inspected. Three would
each have produced a plausible but wrong result. We include them because a study
of selection bias should be explicit about how its own instrument could
manufacture one.

**Scope and limitations, stated plainly.** We measure only the attribute stage
of benchmark construction, not the subsequent execution-based filtering, which
could attenuate or reverse the effects we report; this is stated in the title,
abstract and research question. One primary outcome (change type) is classified by two frozen local models
rather than human raters, with de-identified input and inter-model agreement of
κ = 0.721. An independent human validation anchor on a disjoint 25-item pilot
gives human–model agreement of κ = 0.787 and 0.725 across eight categories, and
κ = 0.918 and 0.920 on the binary outcome the estimate uses — at least as high as
model–model agreement. The manuscript reports this as an evidence-bounded
automated classification and retains the one-rater limitation explicitly.

The manuscript is original, is not under consideration elsewhere, and all
authors have approved the submission. We have no competing interests to declare.

Yours sincerely,

[Author]
