# Master Research Version — LOCKED

**Status: locked, 6 August 2026.** No further edits.

**Do not edit this folder to satisfy a venue's formatting.** Every publication is a
derivative: copy the source into `../ieee-software/`, `../conference/` or
`../thesis/` and adapt it there. The master changes only when Asif requests it, a
reviewer identifies a genuine weakness, or a supervisor asks for clarification.

| File | Role |
|---|---|
| `Distributed-Reasoning-AI-Native-Hybrid-Enterprise-Systems-Master-v1.0.docx` | The frozen manuscript |
| `Position_Paper_v1.0.src.md` | Source of truth — the .docx is generated from this |
| `build_position_paper.py` | Renders the source to Springer LNCS .docx |
| `figures/` | Editable figure sources, PDF/SVG exports — see its README |
| `media/` | Figure PNGs embedded in the manuscript |

## Rebuilding

```sh
python3 build_position_paper.py
```

Requires Docker (uses the `pandoc/core` image; pandoc is not installed locally).
The script resolves `[@key]` citations against an alphabetically ordered LNCS
bibliography, renders the .docx, then patches it for LNCS page geometry, Times New
Roman styles, booktabs tables and the standing footer.

Adding or removing a reference renumbers every in-text citation automatically —
LNCS orders references by author surname, not by order of first citation.

## Deriving a publication version

1. Copy `Position_Paper_v1.0.src.md` and `build_position_paper.py` into the target
   folder, and point `SRC`/`OUT` at the copies.
2. Adapt content there — never here.
3. For an IEEE venue the reference style and page geometry change: the
   bibliography entries and the `patch_styles`/`SECTPR` functions are the only
   parts that need reworking.
4. Drop the cover note, the standing footer and the Version History section from
   any submitted version — they are master-document housekeeping.

## Prior drafts

v0.2, v0.3 and v0.4 remain in the parent folder as history. v1.0 supersedes them;
the Version History table in the manuscript records what changed at each step.
