#!/usr/bin/env python3
"""Build the one-page submission cover letter.

Plain single-column business letter; reuses the docx patching approach from
build_ieee_software.py but with none of the two-column machinery.

Usage:  python3 build_cover_letter.py
"""
import re
import shutil
import subprocess
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
SRC = ROOT / "Cover-Letter.src.md"
BUILD = ROOT / ".build_cover.md"
OUT = ROOT / "Cover-Letter.docx"

TNR = ('<w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" '
       'w:cs="Times New Roman"/>')


def style_xml(sid, *, size="22", bold=False, italic=False, align="both",
              spacing='w:before="0" w:after="140"'):
    r = TNR + ("<w:b/>" if bold else "") + ("<w:i/>" if italic else "")
    return (f'<w:style w:type="paragraph" w:customStyle="1" w:styleId="{sid}">'
            f'<w:name w:val="{sid}"/>'
            f'<w:pPr><w:spacing {spacing}/><w:jc w:val="{align}"/></w:pPr>'
            f'<w:rPr>{r}<w:sz w:val="{size}"/><w:szCs w:val="{size}"/></w:rPr>'
            "</w:style>")


CUSTOM_STYLES = "".join([
    style_xml("LetterHead", size="28", bold=True, align="left",
              spacing='w:before="0" w:after="20"'),
    style_xml("LetterHeadSmall", size="19", align="left",
              spacing='w:before="0" w:after="240"'),
    style_xml("LetterDate", size="22", align="left",
              spacing='w:before="0" w:after="240"'),
    style_xml("LetterBody", size="22", align="both",
              spacing='w:before="0" w:after="130" w:line="240" w:lineRule="auto"'),
    style_xml("LetterSubject", size="22", bold=True, align="both",
              spacing='w:before="180" w:after="200" w:line="240" w:lineRule="auto"'),
    style_xml("LetterSig", size="22", align="left",
              spacing='w:before="200" w:after="0"'),
])

SECTPR = ('<w:sectPr><w:type w:val="continuous"/>'
          '<w:pgSz w:w="12240" w:h="15840"/>'
          '<w:pgMar w:top="1440" w:right="1440" w:bottom="1440" w:left="1440" '
          'w:header="720" w:footer="720" w:gutter="0"/>'
          '<w:cols w:space="720"/></w:sectPr>')


def patch_styles(xml):
    xml = re.sub(
        r"(<w:docDefaults>.*?<w:rPrDefault>\s*<w:rPr>)(.*?)(</w:rPr>)",
        lambda m: m.group(1) + TNR + '<w:sz w:val="22"/><w:szCs w:val="22"/>'
        + m.group(3), xml, count=1, flags=re.S)
    return xml.replace("</w:styles>", CUSTOM_STYLES + "</w:styles>")


def patch_document(xml):
    i = xml.rfind("<w:sectPr")
    if i != -1:
        j = xml.index("</w:sectPr>", i) + len("</w:sectPr>")
        xml = xml[:i] + SECTPR + xml[j:]
    return xml


def patch_docx(path):
    tmp = path.with_suffix(".patched.docx")
    with zipfile.ZipFile(path) as zin, zipfile.ZipFile(
            tmp, "w", zipfile.ZIP_DEFLATED) as zout:
        for item in zin.infolist():
            data = zin.read(item.filename)
            if item.filename == "word/styles.xml":
                data = patch_styles(data.decode("utf-8")).encode("utf-8")
            elif item.filename == "word/document.xml":
                data = patch_document(data.decode("utf-8")).encode("utf-8")
            zout.writestr(item, data)
    shutil.move(tmp, path)


def main():
    BUILD.write_text(SRC.read_text(encoding="utf-8"), encoding="utf-8")
    subprocess.run([
        "docker", "run", "--rm", "-v", f"{ROOT}:/data", "pandoc/core",
        f"/data/{BUILD.name}", "-f", "markdown-auto_identifiers",
        "-t", "docx", "-o", f"/data/{OUT.name}",
    ], check=True)
    patch_docx(OUT)
    BUILD.unlink()
    print(f"wrote {OUT.name}")


if __name__ == "__main__":
    main()
