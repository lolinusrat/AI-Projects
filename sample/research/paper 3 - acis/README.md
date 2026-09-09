# Paper 3 — ACIS 2026 Research-in-Progress (short paper)

**Evaluating Enterprise AI Systems: A Multi-Dimensional Evaluation Framework**
Target: ACIS 2026 (ECU) · Research-in-Progress · double-blind

| File | Role |
|---|---|
| `ACIS-Evaluating-Enterprise-AI-Systems.src.md` | Source of record for the manuscript |
| `build_acis_paper.py` | Renders source → ACIS-styled blind `.docx`, then Word → blind `.pdf` |
| `…-ACIS2026-ShortPaper-BLIND.docx` | Built manuscript |
| `…-ACIS2026-ShortPaper-BLIND.pdf` | **Submission artefact** |
| `ACIS2026-Submission-Template-blind.docx` | The conference template the build targets |
| `figures/figure1_framework.py` | Figure 1 source, plus PNG/PDF/SVG exports |
| `Evaluating-Enterprise-AI-Systems.src.md`, `build_era_paper.py` | Earlier APSEC ERA two-column version |
| `NOTES-prior-draft-do-not-submit.md` | AI-written draft predating the GenAI policy. **Not for submission** |

## Layout rules the build enforces

From the ACIS 2026 template:

- **Body of the paper is at most 5 pages**, excluding the title page, references,
  appendices, acknowledgements and copyright statement. A4, 25 mm margins all round.
- Title page carries title, abstract (40–150 words) and up to five keywords, and
  does **not** count toward the 5 pages.
- References follow the last section on the same page — they do not start a new page.
- Georgia 10 pt justified body; Arial Rounded MT Bold headings; Arial Narrow 11 pt
  running header with a short title of ≤ 50 characters.
- MIS Quarterly reference style. Every author named in the reference list; in text,
  a bare surname for one author, "A and B" for two, "A et al." for three or more.
- A DOI where one exists, an authoritative URL where none does, neither for books,
  and never both for the same work. Locators are live hyperlinks in the PDF.
- Double-blind: no author or affiliation anywhere, including document properties.

Current state of the PDF: **7 pages total** — title page, body on pages 2–6, the
Conclusion ending 164 mm down page 6, and references from 173 mm on page 6 through
page 7. That is 5 body pages, with 108 mm (~22 lines) of headroom before the body
would spill onto page 7. Measured margins: left 25.0 mm, top ≥ 28.2 mm, bottom
≥ 26.7 mm.

**Count pages on the PDF, not on a re-render of the .docx.** ACIS requires a PDF,
and this one embeds all nine font faces, so its pagination is fixed everywhere. A
tool that re-renders the .docx can paginate differently — Arial Rounded MT Bold is
not a default Windows font. To check the shipped artefact:

```sh
mdls -name kMDItemNumberOfPages Evaluating-*-BLIND.pdf   # -> 7
```

## The .docx is a build artefact — do not edit it

`ACIS-Evaluating-Enterprise-AI-Systems.src.md` is the source of record. Every build
regenerates the `.docx` from it, so an edit made in Word lives somewhere the next
build destroys. The build now refuses to run when the `.docx` is newer than the
source, and tells you to port the edits first; `--force` overrides it when the
`.docx` really is stale.

To recover hand-edits that already exist only in the `.docx`, build a comparison
copy from source to a temporary path and diff the two paragraph-by-paragraph, then
paste the differing paragraphs back into the source.

## Rebuilding

```sh
python3 build_acis_paper.py            # .docx + blind .pdf (needs Docker and Word)
python3 build_acis_paper.py --no-pdf   # .docx only
```

The build fails rather than emits a bad artefact when:

- an in-text citation has no reference entry, or a reference is never cited
  (both parenthetical `(Ajzen 1991)` and narrative `Ajzen (1991)` forms are read);
- a citation uses the wrong form for its author count (the required form is derived
  from the reference entry, so a two-author work cited as "et al." fails);
- the reference list is not alphabetical, or a multi-citation parenthesis is not;
- a custom paragraph style ends up defined twice;
- the figure extent cannot be found, or the source attribute disagrees with it;
- any identifying string survives in the `.docx` or `.pdf`.

To regenerate Figure 1 after editing it:

```sh
V="/Users/nusrat/Desktop/AI Projects/Adaptive_Multi-Agent_Code_Review_System/.venv/bin/python3"
"$V" figures/figure1_framework.py
```

Figure 1 is drawn at 6.3 in — the width it is placed at — so no annotation is
downscaled below a legible print size. **pandoc silently ignores `width=`/`height=`
attributes** and sizes every image to its own 5.83 in maximum, so the build
overwrites `wp:extent`/`a:ext` from `FIG_W_IN`/`FIG_H_IN` and asserts the source
attribute agrees. Change all three together, or the build fails.

The figure carries its mapping in the M/R/G/O/P letters rather than in colour, so
it survives greyscale printing — the template asks for exactly that.

## Language watch-list

The framework proposes **candidate** dimensions and an integration model. It has
not been validated. Avoid, throughout:

- "the six dimensions **required** for enterprise AI evaluation"
- "the framework **comprehensively** evaluates…"
- "**complete** coverage of evaluation concerns"
- "**ensures** enterprise readiness"
- "**no existing framework** addresses…" (unless a literature search establishes it)

Prefer: *proposes*, *is intended to support*, *candidate dimensions*,
*frequently assessed separately*, *this work investigates whether*.

## Theoretical positioning

Section 3 closes with one paragraph placing the framework against DeLone and
McLean's (2003) IS success constructs — information quality, system quality, net
benefits. This is **positioning, not derivation**, and the paragraph says so
explicitly: the six dimensions come from the three-step procedure, not from the
IS success model. Do not promote this to a mapping table; a table would imply the
framework extends D&M, which is not the method described. Task-Technology Fit and
DSR/FEDS were considered and left out — three lenses in a five-page RiP paper
would muddy the contribution.

## Four seams reviewers will probe

- **How were the six derived?** Section 3 gives the three-step derivation
  (extract → group by decision → merge) and the two grouping criteria: a distinct
  enterprise question, and independent instrumentability. Table 1's third column
  traces each dimension to its evidence streams.
- **Performance vs Reliability** — Performance is the speed of a successful
  response; Reliability is whether a response is produced at all. Section 3.4
  states this explicitly.
- **Quality vs Knowledge and Evidence** — Quality judges the delivered output
  against the user's task *without regard to how the evidence was obtained*;
  Knowledge and Evidence judges the evidentiary basis of that output. Section 3.2
  states the separation is diagnostic: an answer can be correct on unsupported
  evidence, or well grounded yet incomplete for the task.
- **Cost vs value cadence** — Section 3.6 claims a shared *decision context*, not
  a shared measurement cadence. Cost is observable per task; realised value needs
  periodic or longitudinal measurement. Continuous evaluation therefore does not
  mean every metric is sampled continuously. Do not weaken this back to a claim
  that both come from "the same instrumentation" — that claim is not defensible.

Section 5 answers the reviewer's obvious question — how do you know these six are
right? The honest answer is that you do not yet, so each stage states what it
validates and what would falsify it.
