#!/usr/bin/env python3
"""Build the paper 4 ethics-enquiry information sheet as a PDF.

Same shape and typography as the paper 1 and paper 2 sheets, so the three can be
read side by side: it describes the *study* (participants, activity, data
collected, consent, handling) without disclosing the method definitions, the
zone model or the cases participants see. The participant pack
(`Paper4_Expert_Evaluation_Pack.docx`) remains what a participant — or an HREC
that asks for the actual participant materials — would receive.

This sheet has no tables and no page break: it is prose only.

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
PDF = ROOT / "expert_evaluation_ethics_review.pdf"

TIGHTEN = [
    (r'<w:sz w:val="24" />', '<w:sz w:val="20" />'),
    (r'<w:szCs w:val="24" />', '<w:szCs w:val="20" />'),
    (r'<w:spacing w:after="200" />', '<w:spacing w:after="80" />'),
    (r'<w:spacing w:after="180" w:before="180" />',
     '<w:spacing w:after="80" w:before="0" />'),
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


def patch(path):
    tmp = path.with_suffix(".patched.docx")
    with zipfile.ZipFile(path) as zin, zipfile.ZipFile(
            tmp, "w", zipfile.ZIP_DEFLATED) as zout:
        for item in zin.infolist():
            data = zin.read(item.filename)
            if item.filename == "word/document.xml":
                xml = re.sub(r"<w:pgMar[^/]*/>", PGMAR,
                             data.decode("utf-8"))
                data = xml.encode("utf-8")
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
