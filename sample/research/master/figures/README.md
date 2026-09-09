# Figure sources

Editable sources for the manuscript figures, so diagrams can be reused and adapted
across derived publications (IEEE Software edition, conference versions, thesis
chapters, slides) rather than being carried forward only as screenshots.

| Manuscript | Source | Renders to | Vector reuse |
|---|---|---|---|
| Fig. 1 — paradigms and abstractions | *none — PNG only* | `../media/image1.png` | — |
| Fig. 2 — execution-centred vs integrated | *none — PNG only* | `../media/image2.png` | — |
| Fig. 3 — lending reasoning chain | `figure3_lending_chain.py` | `../media/image4.png` | `figure3_lending_chain.pdf` / `.svg` |
| Fig. 4 — research progression | `figure4_research_progression.py` | `../media/image3.png` | `figure4_research_progression.pdf` / `.svg` |

Note the file names in `../media/` do not follow figure order: they were extracted
from the v0.2 `.docx` in document order and kept stable so the manuscript source
does not churn. `image3.png` is Fig. 4 and `image4.png` is Fig. 3.

**Figures 1 and 2 have no source file.** They were embedded in the v0.2 `.docx`
before this build pipeline existed and only the rasterised PNGs survive. They can
be rebuilt as scripts in the same style if they need editing.

## Rendering

`matplotlib` is not in the system Python. Use the interpreter that has it:

```sh
V="/Users/nusrat/Desktop/AI Projects/Adaptive_Multi-Agent_Code_Review_System/.venv/bin/python3"
"$V" figure3_lending_chain.py
"$V" figure4_research_progression.py
```

Each script writes the manuscript PNG into `../media/` **and** a PDF and SVG here.
Re-run `../build_position_paper.py` afterwards to pick up changed PNGs.

## Conventions

Both figures are drawn on a ~6in canvas so that at the 4.8in LNCS text width the
labels land near 7–8pt effective. Drawing on a much wider canvas and scaling down
is what made the earlier versions unreadable in print.

Font is Arial, not Helvetica: macOS ships Helvetica as a `.ttc` with no separately
addressable bold face, and matplotlib silently drops every bold weight when it
resolves to that file.

Palette: `#3f4b5b` slate strokes, `#6b7686` secondary text and arrows, `#1f5faa`
blue accent, `#eaf1fa` accent fill.
