#!/usr/bin/env python3
"""Build the paper 1 ethics-enquiry information sheet as a PDF.

Same shape as the paper 2 sheet: it describes the *study* (participants,
activity, data collected, consent, handling) without disclosing the constructed
scenarios, the two architectural representations, or the formal R1-R5
definitions. The distributed rater packs
(`Architecture_Evaluation_Rater*_v4_34_FINAL.docx`) are untouched and remain
what participants — or an HREC that asks for the actual participant materials —
would receive.

Unlike paper 2, this sheet must disclose that distribution has already
commenced; see the "Status" section of the source markdown.

Usage:  python3 build_ethics_sheet.py
"""
import re
import shutil
import subprocess
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
SRC = ROOT / "expert-evaluation-ethics-review.md"
DOCX = ROOT / ".ethics_build.docx"
PACK = ROOT / "Ethics_Evaluation pack"   # the four PDFs that get sent
PDF = PACK / "expert_evaluation_ethics_review_study1.pdf"

# The sheet is a compact information sheet, not a report: tighter than pandoc's
# defaults so the study description stays short enough to read in one sitting.
TIGHTEN = [
    (r'<w:sz w:val="24" />', '<w:sz w:val="20" />'),
    (r'<w:szCs w:val="24" />', '<w:szCs w:val="20" />'),
    (r'<w:spacing w:after="200" />', '<w:spacing w:after="80" />'),
    (r'<w:spacing w:after="180" w:before="180" />',
     '<w:spacing w:after="80" w:before="0" />'),
    # heading 1 / heading 2 / heading 3 sizes
    (r'<w:sz w:val="40" />', '<w:sz w:val="30" />'),
    (r'<w:szCs w:val="40" />', '<w:szCs w:val="30" />'),
    (r'<w:sz w:val="32" />', '<w:sz w:val="24" />'),
    (r'<w:szCs w:val="32" />', '<w:szCs w:val="24" />'),
    (r'<w:sz w:val="28" />', '<w:sz w:val="21" />'),
    (r'<w:szCs w:val="28" />', '<w:szCs w:val="21" />'),
    (r'<w:spacing w:after="80" w:before="360" />',
     '<w:spacing w:after="60" w:before="0" />'),
    (r'<w:spacing w:after="80" w:before="160" />',
     '<w:spacing w:after="60" w:before="180" />'),
]

PGMAR = ('<w:pgMar w:top="850" w:right="850" w:bottom="850" w:left="850" '
         'w:header="360" w:footer="360" w:gutter="0"/>')

USABLE = 10480                       # 7.28in text width at 0.59in margins, twips
BACKGROUND_W = [620, 6460, 3400]     # # | item | response format
ITEM_W = [620, 9860]                 # # | what the participant is asked
MARGINS = ('<w:tcMar><w:top w:w="50" w:type="dxa"/><w:bottom w:w="50" w:type="dxa"/>'
           '<w:left w:w="80" w:type="dxa"/><w:right w:w="80" w:type="dxa"/></w:tcMar>')
SHADE = '<w:shd w:val="clear" w:color="auto" w:fill="EFEFEF"/>'


def main():
    pandoc()
    patch(DOCX)
    to_pdf()
    DOCX.unlink()
    print(f"wrote {PDF.name}")


def pandoc():
    subprocess.run([
        "docker", "run", "--rm", "-v", f"{ROOT}:/data", "pandoc/core",
        f"/data/{SRC.name}", "-f", "markdown+pipe_tables", "-t", "docx",
        "--resource-path=/data", "-o", f"/data/{DOCX.name}",
    ], check=True)


def _expand(tbl):
    tbl = re.sub(r"<w:tcPr\s*/>", "<w:tcPr></w:tcPr>", tbl)
    return re.sub(r"<w:trPr\s*/>", "<w:trPr></w:trPr>", tbl)


def _set_widths(tbl, widths):
    grid = "<w:tblGrid>" + "".join(
        f'<w:gridCol w:w="{w}"/>' for w in widths) + "</w:tblGrid>"
    tbl = re.sub(r"<w:tblGrid>.*?</w:tblGrid>", grid, tbl, flags=re.S)
    tbl = re.sub(r"<w:tblW[^/]*/>", f'<w:tblW w:w="{sum(widths)}" w:type="dxa"/>', tbl)

    def row(m):
        i = [0]

        def cell(cm):
            w = widths[i[0]] if i[0] < len(widths) else widths[-1]
            i[0] += 1
            pr = re.sub(r"<w:tcW[^/]*/>", "", cm.group(1))
            return ("<w:tcPr>" + f'<w:tcW w:w="{w}" w:type="dxa"/>' + MARGINS + pr +
                    "</w:tcPr>")

        return re.sub(r"<w:tcPr>(.*?)</w:tcPr>", cell, m.group(0), flags=re.S)

    return re.sub(r"<w:tr[ >].*?</w:tr>", row, tbl, flags=re.S)


def _row_rules(tbl):
    """Repeat the header row across pages; never split a row across pages."""
    rows = list(re.finditer(r"<w:tr[ >].*?</w:tr>", tbl, re.S))
    for n, m in enumerate(reversed(rows)):
        first = (len(rows) - 1 - n) == 0
        r = m.group(0)
        props = "<w:cantSplit/>" + ("<w:tblHeader/>" if first else "")
        if "<w:trPr>" in r:
            r2 = r.replace("<w:trPr>", "<w:trPr>" + props, 1)
        else:
            r2 = re.sub(r"(<w:tr[^>]*>)", r"\1<w:trPr>" + props + "</w:trPr>",
                        r, count=1)
        if first:
            r2 = r2.replace("<w:tcPr>", "<w:tcPr>" + SHADE)
        tbl = tbl[:m.start()] + r2 + tbl[m.end():]
    return tbl


def _break_before(xml, heading):
    """Start `heading` on a fresh page.

    pageBreakBefore rather than an empty break paragraph: when the preceding
    page happens to fill exactly, a break paragraph leaves a blank page behind.
    """
    def para(m):
        if re.sub(r"<[^>]+>", "", m.group(0)).strip() != heading:
            return m.group(0)
        p = m.group(0)
        if "<w:pPr>" in p:
            return p.replace("<w:pPr>", "<w:pPr><w:pageBreakBefore/>", 1)
        return re.sub(r"(<w:p\b[^>]*>)", r"\1<w:pPr><w:pageBreakBefore/></w:pPr>",
                      p, count=1)

    xml, n = re.subn(r"<w:p\b(?:(?!</w:p>).)*?</w:p>", para, xml, flags=re.S)
    if heading not in re.sub(r"<[^>]+>", " ", xml):
        raise SystemExit(f"heading not found for page break: {heading}")
    return xml


def patch(path):
    tmp = path.with_suffix(".patched.docx")
    with zipfile.ZipFile(path) as zin, zipfile.ZipFile(
            tmp, "w", zipfile.ZIP_DEFLATED) as zout:
        for item in zin.infolist():
            data = zin.read(item.filename)
            if item.filename == "word/document.xml":
                xml = data.decode("utf-8")
                xml = re.sub(r"<w:pgMar[^/]*/>", PGMAR, xml)
                xml = _break_before(xml, "Instrument outline")
                out, pos = [], 0
                for m in re.finditer(r"<w:tbl>.*?</w:tbl>", xml, re.S):
                    tbl = _expand(m.group(0))
                    cols = len(re.findall(r"<w:gridCol", tbl))
                    tbl = _set_widths(tbl, BACKGROUND_W if cols == 3 else ITEM_W)
                    tbl = _row_rules(tbl)
                    out.append(xml[pos:m.start()])
                    out.append(tbl)
                    pos = m.end()
                out.append(xml[pos:])
                data = "".join(out).encode("utf-8")
            elif item.filename == "word/styles.xml":
                xml = data.decode("utf-8")
                for old, new in TIGHTEN:
                    xml = xml.replace(old, new)
                data = xml.encode("utf-8")
            zout.writestr(item, data)
    shutil.move(tmp, path)


def to_pdf():
    """No LibreOffice or pandoc PDF writer here; drive Word instead."""
    if PDF.exists():
        PDF.unlink()
    script = f'''
    tell application "Microsoft Word"
        set d to open file name (POSIX file "{DOCX}" as string)
        save as d file name "{PDF}" file format format PDF
        close d saving no
    end tell
    '''
    subprocess.run(["osascript", "-e", script], check=True)


if __name__ == "__main__":
    main()
