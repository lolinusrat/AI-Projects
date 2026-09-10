# Paper 5 — reference list with verification status

Every entry was checked against the primary source. **VERIFIED** = figures read
from the paper's own text. **UNVERIFIED** = could not confirm; must not be cited
with specific figures until checked by hand.

| # | source | status | what it supports |
|---|---|---|---|
| R1 | Jimenez et al., *SWE-bench: Can Language Models Resolve Real-World GitHub Issues?*, arXiv:2310.06770 | **VERIFIED** | Three-stage construction; attribute criteria (merged, linked issue, modifies tests); execution stage (fail-to-pass); 2,294 instances, 12 Python repositories |
| R2 | SWE-bench collection code, `SWE-bench/SWE-bench`, `swebench/collect/`, MIT | **VERIFIED** (read from source) | A1–A5 as implemented; the `test`/`tests`/`e2e`/`testing` substring split rule; repository-specific parsing branches |
| R3 | Wang, Ramalho, Celestino, Pham, Liu, Sinha, Portillo, Osunwa, Maduekwe, *SWE-Bench++*, arXiv:2512.17419 | **VERIFIED** | 137,048 candidates → 28,513 (20.8%) after stages 2–3 → **11,133 (8.1%)** after QA; Python 41.0%, C++ 11.0%; 3,971 repositories, 11 languages |
| R4 | Yu, Zhu, He, Kang, *UTBoost: Rigorous Evaluation of Coding Agents on SWE-Bench*, arXiv:2506.09289 | **VERIFIED** | Ranking changes for **40.9%** of SWE-bench Lite and **24.4%** of Verified leaderboard entries (18 and 11 ranking changes) |
| R5 | Liang, Garg, Zilouchian Moghaddam, *The SWE-Bench Illusion: When State-of-the-Art LLMs Remember Instead of Reason*, arXiv:2506.12286; ICSE 2026 SEIP, doi 10.1145/3786583.3786882 | **VERIFIED** | Up to **76%** buggy-file-path accuracy from issue text alone on SWE-bench Verified vs **53%** outside; **35%** vs **18%** consecutive 5-gram overlap. Justifies R″1 de-identification |
| R6 | OpenAI, *Introducing SWE-bench Verified* (2024) | **PARTIAL** | 500 instances confirmed independently (via R4's "26/500"). The "93 developers annotated 1,699 samples" figures could **not** be fetched (HTTP 403) — **confirm by hand before citing** |
| R7 | Baltes & Ralph, *Sampling in Software Engineering Research: A Critical Review and Guidelines*, arXiv:2002.07764 | **VERIFIED** (exists; standard reference) | Sampling frames, selection bias, reporting every draw |

## Removed from the manuscript

**RealClawBench (arXiv:2606.03889).** An earlier draft cited it as closest prior
work for the claims that applying SWE-bench methodology to 7,305 pull requests
left 42 viable instances, and for a principle about anchoring sampling before
quality filtering. **Neither claim could be located in the paper.** Both
originated in a search-engine summary rather than the source. Text extraction of
the PDF was degraded (font mismatch), so we cannot assert the claims are absent —
only that they are **unverified**, which is sufficient reason not to cite them.

§2.3 was rewritten so that the novelty argument no longer depends on any single
predecessor: it now rests on the distinction between a published attrition figure
and a population-anchored distribution comparison, which is verifiable from R1
and R3 alone.

## Still to do by hand

1. **R6** — open the OpenAI page in a browser and confirm "93 developers" and
   "1,699 samples", or remove those figures.
2. Convert this list to the journal's citation style.
3. Confirm current arXiv version numbers and any published venue for R3.
