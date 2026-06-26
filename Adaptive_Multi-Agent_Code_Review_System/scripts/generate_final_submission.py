"""Render FINAL_SUBMISSION.md into FINAL_SUBMISSION.docx.

A focused Markdown->docx converter for the subset used in FINAL_SUBMISSION.md
(headings, pipe tables, bullet/numbered lists, fenced code, blockquotes, inline
**bold** / `code` / [links]). Adds a title page, a pointer to the full design doc,
and a STATIC table of contents built from the headings (renders in any viewer).

Run: uv run python scripts/generate_final_submission.py
"""

from __future__ import annotations

import re
from pathlib import Path

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK
from docx.shared import Pt, RGBColor

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "FINAL_SUBMISSION.md"
OUT = ROOT / "FINAL_SUBMISSION.docx"

_LINK = re.compile(r"\[([^\]]+)\]\([^)]+\)")          # [text](url) -> text
_INLINE = re.compile(r"(\*\*.+?\*\*|`[^`]+`)")        # **bold** | `code`


def _add_runs(paragraph, text: str) -> None:
    """Add inline-formatted runs (bold / code), with links reduced to their text."""
    text = _LINK.sub(r"\1", text)
    pos = 0
    for m in _INLINE.finditer(text):
        if m.start() > pos:
            paragraph.add_run(text[pos:m.start()])
        tok = m.group(0)
        if tok.startswith("**"):
            paragraph.add_run(tok[2:-2]).bold = True
        else:
            r = paragraph.add_run(tok[1:-1])
            r.font.name = "Courier New"
        pos = m.end()
    if pos < len(text):
        paragraph.add_run(text[pos:])


def _emit_table(doc: Document, rows: list[list[str]]) -> None:
    header, body = rows[0], rows[2:]  # rows[1] is the |---| separator
    table = doc.add_table(rows=1, cols=len(header))
    table.style = "Table Grid"
    for j, cell in enumerate(header):
        p = table.rows[0].cells[j].paragraphs[0]
        _add_runs(p, cell)
        for run in p.runs:
            run.bold = True
    for row in body:
        cells = table.add_row().cells
        for j in range(len(header)):
            _add_runs(cells[j].paragraphs[0], row[j] if j < len(row) else "")
    doc.add_paragraph()


def _emit_code(doc: Document, lines: list[str]) -> None:
    p = doc.add_paragraph()
    for i, ln in enumerate(lines):
        if i:
            p.add_run().add_break()
        r = p.add_run(ln)
        r.font.name = "Courier New"
        r.font.size = Pt(9)


def _split_row(line: str) -> list[str]:
    return [c.strip() for c in line.strip().strip("|").split("|")]


def _convert(md: str, doc: Document) -> None:
    lines = md.splitlines()
    i = 0
    while i < len(lines):
        line = lines[i]
        stripped = line.strip()

        if stripped.startswith("```"):                       # fenced code
            i += 1
            buf = []
            while i < len(lines) and not lines[i].strip().startswith("```"):
                buf.append(lines[i])
                i += 1
            _emit_code(doc, buf)
            i += 1
            continue

        if stripped.startswith("|") and i + 1 < len(lines) and set(lines[i + 1].strip()) <= set("|-: "):
            buf = []                                         # pipe table
            while i < len(lines) and lines[i].strip().startswith("|"):
                buf.append(_split_row(lines[i]))
                i += 1
            _emit_table(doc, buf)
            continue

        if not stripped or stripped in ("---", "***"):       # blank / rule
            i += 1
            continue

        if stripped.startswith("#"):                         # heading
            n = len(stripped) - len(stripped.lstrip("#"))
            text = stripped[n:].strip()
            level = 2 if n >= 4 else 1                        # ### -> H1, #### -> H2
            _add_runs(doc.add_heading(level=level), text)
            i += 1
            continue

        if stripped.startswith(">"):                         # blockquote
            text = stripped.lstrip(">").strip()
            if text:
                p = doc.add_paragraph()
                p.paragraph_format.left_indent = Pt(18)
                _add_runs(p, text)
                for r in p.runs:
                    r.italic = True
            i += 1
            continue

        m = re.match(r"^(\s*)([-*])\s+(.*)", line)            # bullet
        if m:
            indent = len(m.group(1))
            style = "List Bullet 2" if indent >= 2 else "List Bullet"
            _add_runs(doc.add_paragraph(style=style), m.group(3))
            i += 1
            continue

        m = re.match(r"^(\s*)\d+\.\s+(.*)", line)             # numbered
        if m:
            _add_runs(doc.add_paragraph(style="List Number"), m.group(2))
            i += 1
            continue

        _add_runs(doc.add_paragraph(), stripped)             # normal paragraph
        i += 1


def _insert_static_toc(doc: Document) -> None:
    entries = [
        (p.style.name, p.text)
        for p in doc.paragraphs
        if p.style.name in ("Heading 1", "Heading 2")
    ]
    first_h1 = next((p for p in doc.paragraphs if p.style.name == "Heading 1"), None)
    if first_h1 is None:
        return
    title = first_h1.insert_paragraph_before("Table of Contents")
    title.runs[0].bold = True
    title.runs[0].font.size = Pt(16)
    for style, text in entries:
        is_sub = style == "Heading 2"
        line = first_h1.insert_paragraph_before(("\t" if is_sub else "") + text)
        line.runs[0].font.size = Pt(10) if is_sub else Pt(11)
        line.runs[0].bold = not is_sub
    first_h1.insert_paragraph_before().add_run().add_break(WD_BREAK.PAGE)


def build() -> None:
    doc = Document()

    title = doc.add_heading("Adaptive Multi-Agent Code Review System", level=0)
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    sub = doc.add_paragraph("Final Evaluation Report & Loom Walkthrough Script")
    sub.alignment = WD_ALIGN_PARAGRAPH.CENTER
    sub.runs[0].bold = True
    sub.runs[0].font.size = Pt(14)
    sub.runs[0].font.color.rgb = RGBColor(0x40, 0x40, 0x40)

    ref = doc.add_paragraph()
    ref.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = ref.add_run(
        "For the complete system design and architecture, see DESIGN_DOCUMENT.docx "
        "(and ARCHITECTURE.md)."
    )
    r.italic = True
    r.font.color.rgb = RGBColor(0x40, 0x40, 0x40)
    doc.add_page_break()

    _convert(SRC.read_text(encoding="utf-8"), doc)
    _insert_static_toc(doc)
    doc.save(OUT)
    print(f"Wrote {OUT}")


if __name__ == "__main__":
    build()
