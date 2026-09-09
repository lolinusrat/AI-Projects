#!/usr/bin/env python3
"""Build the reviewer-facing expert review pack as a docx.

Strips the internal-only sections from expert-review-pack.md, substitutes the
real figures for the placeholders, and sets table column proportions (pandoc
derives these from the separator dash counts, and its defaults wrap badly).

Usage:  python3 build_expert_pack.py
"""
import re
import shutil
import subprocess
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
SRC = ROOT / "expert-review-pack.md"
BUILD = ROOT / ".expert_pack_build.md"
OUT = ROOT / "Expert-Review-Pack.docx"
FORM_SRC = ROOT / ".expert_form_build.md"
FORM = ROOT / "Expert-Review-Response-Form.docx"

FIGURES = {
    "*[Figure 2 — Enterprise AI Platform Capability Model]*": (
        "![](media/figure1_capability_model.png){width=5.4in height=3.1in}\n\n"
        "**Figure 2.** Enterprise AI platform capability model."),
    "*[Figure 3 — Capability-Based Reference Architecture]*": (
        "![](media/figure2_reference_architecture.png){width=4.6in height=3.22in}\n\n"
        "**Figure 3.** Capability-based reference architecture."),
    "*[Figure 4 — Capability Interaction Model]*": (
        "![](media/figure3_interactions.png){width=4.6in height=2.61in}\n\n"
        "**Figure 4.** Capability interaction model. Solid edges show the request "
        "path; dashed edges show feedback."),
}

# separator row -> weighted separator row, for tables whose widths are not set
# explicitly by patch_docx below
WIDTHS = [
    ("| Concern | Capability domains |\n|:---|:---|",
     "| Concern | Capability domains |\n"
     "|:-------------|:----------------------------------------------------|"),
]


def main():
    src = SRC.read_text(encoding="utf-8")

    # reviewer-facing content only: drop the internal banner and withheld list
    body = "## Page 1" + src.split("---\n\n## Page 1", 1)[1]
    body = body.split("## Withheld from reviewers", 1)[0].rstrip().rstrip("-").rstrip()

    for placeholder, figure in FIGURES.items():
        if placeholder not in body:
            raise SystemExit(f"figure placeholder missing: {placeholder}")
        body = body.replace(placeholder, figure)

    for old, new in WIDTHS:
        if old not in body:
            raise SystemExit(f"table separator not matched:\n{old}")
        body = body.replace(old, new)

    # page breaks, and drop the internal "Page n" scaffolding from the headings
    body = body.replace("## Page 2 —", "\\newpage\n\n## Page 2 —")
    body = body.replace("## Page 3 —", "\\newpage\n\n## Page 3 —")
    body = body.replace("## Page 1 — Purpose and architecture context\n\n", "")
    body = body.replace("## Page 2 — Architecture being evaluated",
                        "## Architecture being evaluated")
    body = body.replace("## Page 3 — Independent review questions",
                        "## Independent review questions")

    BUILD.write_text(body, encoding="utf-8")
    pandoc(BUILD.name, OUT.name)
    BUILD.unlink()
    print(f"wrote {OUT.name}")

    # Reviewers receive the pack as a PDF so layout is stable across devices,
    # so the answerable part is emitted separately as an editable form.
    questions = "### Background" + body.split("### Background", 1)[1]
    form = (
        "# Expert Review — Response Form\n\n"
        "Please complete and return this form. The architecture under review is "
        "in the accompanying review pack. Complete it independently, without "
        "discussing it with other reviewers. There are no expected or preferred "
        "answers.\n\n" + questions
    )
    FORM_SRC.write_text(form, encoding="utf-8")
    pandoc(FORM_SRC.name, FORM.name)
    FORM_SRC.unlink()
    print(f"wrote {FORM.name}")


def pandoc(src_name, out_name):
    subprocess.run([
        "docker", "run", "--rm", "-v", f"{ROOT}:/data", "pandoc/core",
        f"/data/{src_name}", "-f", "markdown+pipe_tables", "-t", "docx",
        "--resource-path=/data", "-o", f"/data/{out_name}",
    ], check=True)
    patch_docx(ROOT / out_name)


# --- docx patching -----------------------------------------------------------
# pandoc cannot set column widths, repeat header rows, keep rows off page breaks
# or shade headers, all of which a review instrument needs.

USABLE = 9360                      # 6.5in text width, in twips
RATING_W = [648, 6552] + [432] * 5           # # | Statement | 1..5
BACKGROUND_W = [5040, 4320]                  # label | response
DOMAIN_W = [2160, 3744, 3456]                # domain | purpose | responsibilities
SHADE = '<w:shd w:val="clear" w:color="auto" w:fill="EFEFEF"/>'
MARGINS = ('<w:tcMar><w:top w:w="60" w:type="dxa"/><w:bottom w:w="60" w:type="dxa"/>'
           '<w:left w:w="80" w:type="dxa"/><w:right w:w="80" w:type="dxa"/></w:tcMar>')


# Word checkbox content control. Needs the w14 namespace, which pandoc omits.
W14_NS = ('xmlns:mc="http://schemas.openxmlformats.org/markup-compatibility/2006" '
          'xmlns:w14="http://schemas.microsoft.com/office/word/2010/wordml" '
          'mc:Ignorable="w14" ')
BOX_RE = re.compile(r"<w:r>(<w:rPr>.*?</w:rPr>)?<w:t(?: [^>]*)?>([^<]*☐[^<]*)</w:t></w:r>", re.S)


def _checkbox(idx):
    return (
        f'<w:sdt><w:sdtPr><w:id w:val="{90000 + idx}"/><w14:checkbox>'
        '<w14:checked w14:val="0"/>'
        '<w14:checkedState w14:val="2612" w14:font="MS Gothic"/>'
        '<w14:uncheckedState w14:val="2610" w14:font="MS Gothic"/>'
        '</w14:checkbox></w:sdtPr><w:sdtContent><w:r><w:rPr>'
        '<w:rFonts w:ascii="MS Gothic" w:hAnsi="MS Gothic" w:eastAsia="MS Gothic"/>'
        '</w:rPr><w:t>☐</w:t></w:r></w:sdtContent></w:sdt>'
    )


def _selectable_boxes(xml):
    """Turn literal ☐ characters into clickable Word checkbox content controls."""
    if "xmlns:w14=" not in xml:
        xml = xml.replace("<w:document ", "<w:document " + W14_NS, 1)
    n = [0]

    def run(m):
        rpr, text = m.group(1) or "", m.group(2)
        parts, out = text.split("☐"), []
        for i, seg in enumerate(parts):
            if i:
                out.append(_checkbox(n[0])); n[0] += 1
            if seg:
                out.append(f'<w:r>{rpr}<w:t xml:space="preserve">{seg}</w:t></w:r>')
        return "".join(out)

    xml = BOX_RE.sub(run, xml)
    return xml, n[0]


ANSWER_BOX = (
    '<w:tbl><w:tblPr><w:tblW w:w="9360" w:type="dxa"/><w:tblBorders>'
    + "".join(f'<w:{e} w:val="single" w:sz="4" w:space="0" w:color="BFBFBF"/>'
              for e in ("top", "left", "bottom", "right"))
    + '<w:insideH w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
      '<w:insideV w:val="none" w:sz="0" w:space="0" w:color="auto"/></w:tblBorders>'
      '<w:tblCellMar><w:top w:w="120" w:type="dxa"/><w:left w:w="120" w:type="dxa"/>'
      '<w:bottom w:w="120" w:type="dxa"/><w:right w:w="120" w:type="dxa"/></w:tblCellMar>'
      '</w:tblPr><w:tblGrid><w:gridCol w:w="9360"/></w:tblGrid>'
      '<w:tr><w:trPr><w:trHeight w:val="1440" w:hRule="atLeast"/></w:trPr>'
      '<w:tc><w:tcPr><w:tcW w:w="9360" w:type="dxa"/></w:tcPr>'
      '<w:p><w:pPr><w:spacing w:before="0" w:after="0"/></w:pPr></w:p>'
      '</w:tc></w:tr></w:tbl><w:p><w:pPr><w:spacing w:before="0" w:after="0"/>'
      '<w:rPr><w:sz w:val="12"/></w:rPr></w:pPr></w:p>'
)


def _answer_boxes(xml):
    """Replace the marker paragraph with a bordered, typeable cell.

    Matched on tag-stripped text: pandoc may split a marker across several runs,
    so a literal search on the raw XML is not reliable.
    """
    n = [0]

    def para(m):
        if re.sub(r"<[^>]+>", "", m.group(0)).strip() == "ANSWERBOXHERE":
            n[0] += 1
            return ANSWER_BOX
        return m.group(0)

    xml = re.sub(r"<w:p\b(?:(?!</w:p>).)*?</w:p>", para, xml, flags=re.S)
    return xml, n[0]


def _expand(tbl):
    """pandoc emits self-closing <w:tcPr/>; normalize so the patches can match."""
    tbl = re.sub(r"<w:tcPr\s*/>", "<w:tcPr></w:tcPr>", tbl)
    return re.sub(r"<w:trPr\s*/>", "<w:trPr></w:trPr>", tbl)


def _set_widths(tbl, widths):
    grid = "<w:tblGrid>" + "".join(f'<w:gridCol w:w="{w}"/>' for w in widths) + "</w:tblGrid>"
    tbl = re.sub(r"<w:tblGrid>.*?</w:tblGrid>", grid, tbl, flags=re.S)
    tbl = re.sub(r'<w:tblW[^/]*/>', f'<w:tblW w:w="{sum(widths)}" w:type="dxa"/>', tbl)

    def row(m):
        body, i = m.group(0), [0]

        def cell(cm):
            w = widths[i[0]] if i[0] < len(widths) else widths[-1]
            i[0] += 1
            pr = cm.group(1)
            pr = re.sub(r'<w:tcW[^/]*/>', "", pr)
            return ("<w:tcPr>" + f'<w:tcW w:w="{w}" w:type="dxa"/>' + MARGINS +
                    '<w:vAlign w:val="center"/>' + pr + "</w:tcPr>")

        return re.sub(r"<w:tcPr>(.*?)</w:tcPr>", cell, body, flags=re.S)

    return re.sub(r"<w:tr[ >].*?</w:tr>", row, tbl, flags=re.S)


def _row_rules(tbl, shade_header=True):
    """Repeat the header row across pages; never split a row across pages."""
    rows = list(re.finditer(r"<w:tr[ >].*?</w:tr>", tbl, re.S))
    for n, m in enumerate(reversed(rows)):
        first = (len(rows) - 1 - n) == 0
        r = m.group(0)
        need_hdr = first and "tblHeader" not in r
        props = "<w:cantSplit/>" + ("<w:tblHeader/>" if need_hdr else "")
        if "<w:trPr>" in r:
            r2 = r.replace("<w:trPr>", "<w:trPr>" + props, 1)
        else:
            r2 = re.sub(r"(<w:tr[^>]*>)", r"\1<w:trPr>" + props + "</w:trPr>", r, count=1)
        if first and shade_header:
            r2 = r2.replace("<w:tcPr>", "<w:tcPr>" + SHADE)
        tbl = tbl[:m.start()] + r2 + tbl[m.end():]
    return tbl


def _no_borders(tbl):
    none = ('<w:tblBorders>' + "".join(
        f'<w:{e} w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
        for e in ("top", "left", "bottom", "right", "insideH", "insideV")) +
        '</w:tblBorders>')
    tbl = re.sub(r"<w:tblBorders>.*?</w:tblBorders>", "", tbl, flags=re.S)
    return re.sub(r"(<w:tblPr>)", r"\1" + none, tbl, count=1)


def patch_docx(path):
    tmp = path.with_suffix(".patched.docx")
    with zipfile.ZipFile(path) as zin, zipfile.ZipFile(
            tmp, "w", zipfile.ZIP_DEFLATED) as zout:
        for item in zin.infolist():
            data = zin.read(item.filename)
            if item.filename == "word/document.xml":
                xml = data.decode("utf-8")
                out, pos = [], 0
                for m in re.finditer(r"<w:tbl>.*?</w:tbl>", xml, re.S):
                    tbl = _expand(m.group(0))
                    cols = len(re.findall(r"<w:gridCol", tbl))
                    if cols == 7:                       # assessment
                        tbl = _set_widths(tbl, RATING_W)
                        tbl = _row_rules(tbl)
                    elif "Capability domain" in re.sub(r"<[^>]+>", "", tbl):
                        tbl = _set_widths(tbl, DOMAIN_W)
                        tbl = _row_rules(tbl)
                    elif "Reviewer background" in re.sub(r"<[^>]+>", "", tbl):
                        tbl = _set_widths(tbl, BACKGROUND_W)
                        tbl = _row_rules(tbl, shade_header=False)
                        tbl = _no_borders(tbl)
                    else:
                        tbl = _row_rules(tbl)
                    out.append(xml[pos:m.start()]); out.append(tbl); pos = m.end()
                out.append(xml[pos:])
                patched, boxes = _selectable_boxes("".join(out))
                patched, answers = _answer_boxes(patched)
                print(f"  {boxes} selectable checkboxes, {answers} answer boxes")
                data = patched.encode("utf-8")
            zout.writestr(item, data)
    shutil.move(tmp, path)


if __name__ == "__main__":
    main()
