#!/usr/bin/env python3
"""Build the combined ethics-enquiry cover document as a PDF.

The cover sits in front of the three per-study information sheets. It is a
two-page summary: what the enquiry is about, one table comparing the three
studies, and the five questions put to the ethics office. It discloses no
unpublished content — no scenarios, no architecture description, no method
definitions, no cases.

Typography matches `build_ethics_sheet.py` so the four documents read as one
package. The comparison table is the only table, and is four columns wide.

Usage:  python3 build_combined_enquiry.py
"""
import re
import shutil
import subprocess
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
SRC = ROOT / "combined-ethics-enquiry.md"
DOCX = ROOT / ".enquiry_build.docx"
PACK = ROOT / "Ethics_Evaluation pack"   # the four PDFs that get sent
PDF = PACK / "combined_ethics_enquiry.pdf"

TIGHTEN = [
    (r'<w:sz w:val="24" />', '<w:sz w:val="19" />'),
    (r'<w:szCs w:val="24" />', '<w:szCs w:val="19" />'),
    (r'<w:spacing w:after="200" />', '<w:spacing w:after="48" />'),
    (r'<w:spacing w:after="180" w:before="180" />',
     '<w:spacing w:after="48" w:before="0" />'),
    (r'<w:sz w:val="40" />', '<w:sz w:val="28" />'),
    (r'<w:szCs w:val="40" />', '<w:szCs w:val="28" />'),
    (r'<w:sz w:val="32" />', '<w:sz w:val="22" />'),
    (r'<w:szCs w:val="32" />', '<w:szCs w:val="22" />'),
    (r'<w:sz w:val="28" />', '<w:sz w:val="20" />'),
    (r'<w:szCs w:val="28" />', '<w:szCs w:val="20" />'),
    (r'<w:spacing w:after="80" w:before="360" />',
     '<w:spacing w:after="50" w:before="0" />'),
    (r'<w:spacing w:after="80" w:before="160" />',
     '<w:spacing w:after="42" w:before="110" />'),
]

PGMAR = ('<w:pgMar w:top="560" w:right="740" w:bottom="560" w:left="740" '
         'w:header="360" w:footer="360" w:gutter="0"/>')

# 7.47in text width at 0.51in margins, twips. Row label narrow; the three study
# columns equal, so no study reads as the important one.
STUDY_W = [1290, 3120, 3120, 3230]
MARGINS = ('<w:tcMar><w:top w:w="40" w:type="dxa"/><w:bottom w:w="40" w:type="dxa"/>'
           '<w:left w:w="70" w:type="dxa"/><w:right w:w="70" w:type="dxa"/></w:tcMar>')
SHADE = '<w:shd w:val="clear" w:color="auto" w:fill="EFEFEF"/>'
# The table runs small: it is a summary read alongside the prose, not the prose.
TBL_SZ = 17


def main():
    subprocess.run([
        "docker", "run", "--rm", "-v", f"{ROOT}:/data", "pandoc/core",
        f"/data/{SRC.name}", "-f", "markdown+pipe_tables", "-t", "docx",
        "--resource-path=/data", "-o", f"/data/{DOCX.name}",
    ], check=True)
    patch(DOCX)
    to_pdf()
    DOCX.unlink()
    print(f"wrote {PDF.name}")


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


def _shrink(tbl):
    """Set every run in the table to TBL_SZ half-points."""
    def run(m):
        r = m.group(0)
        sz = f'<w:sz w:val="{TBL_SZ}"/><w:szCs w:val="{TBL_SZ}"/>'
        r = re.sub(r'<w:sz(?:Cs)? w:val="\d+"\s*/>', "", r)
        if "<w:rPr>" in r:
            return r.replace("<w:rPr>", "<w:rPr>" + sz, 1)
        return re.sub(r"(<w:r(?: [^>]*)?>)", r"\1<w:rPr>" + sz + "</w:rPr>",
                      r, count=1)

    return re.sub(r"<w:r(?: [^>]*)?>(?:(?!</w:r>).)*?</w:r>", run, tbl, flags=re.S)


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


def patch(path):
    tmp = path.with_suffix(".patched.docx")
    with zipfile.ZipFile(path) as zin, zipfile.ZipFile(
            tmp, "w", zipfile.ZIP_DEFLATED) as zout:
        for item in zin.infolist():
            data = zin.read(item.filename)
            if item.filename == "word/document.xml":
                xml = re.sub(r"<w:pgMar[^/]*/>", PGMAR, data.decode("utf-8"))
                out, pos, n = [], 0, 0
                for m in re.finditer(r"<w:tbl>.*?</w:tbl>", xml, re.S):
                    tbl = _row_rules(_shrink(_set_widths(_expand(m.group(0)),
                                                         STUDY_W)))
                    out.append(xml[pos:m.start()])
                    out.append(tbl)
                    pos = m.end()
                    n += 1
                out.append(xml[pos:])
                if n != 1:
                    raise SystemExit(f"expected one table, found {n}")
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
