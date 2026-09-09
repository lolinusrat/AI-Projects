#!/usr/bin/env python3
"""Turn the printed checkbox glyphs in the v4.10 rater packs into real,
clickable Word checkboxes.

Each U+2610 BALLOT BOX becomes a Word content-control checkbox that toggles to
U+2612 when clicked, with no form protection needed (Word 2010+, including Word
for Mac and Word on the web).

Presentation only: no option is added, removed or reworded, and every checkbox
sits exactly where a printed box already sat. The one exception is the domain
plausibility line, which listed its options separated by slashes with no boxes
at all; it gains a box per existing option so the whole pack is filled the same
way. Nothing else changes.

Usage:  python3 make_checkboxes_clickable.py
"""
import re
import shutil
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
BOX = "☐"          # ☐ printed box in the source packs
W14 = "http://schemas.microsoft.com/office/word/2010/wordml"

CHECKBOX_FONT = ('<w:rFonts w:ascii="MS Gothic" w:eastAsia="MS Gothic" '
                 'w:hAnsi="MS Gothic" w:hint="eastAsia"/>')

_next_id = [900100]


def sdt_checkbox():
    _next_id[0] += 1
    return (
        "<w:sdt><w:sdtPr>"
        "<w:rPr>%s</w:rPr>"
        '<w:id w:val="%d"/>'
        "<w14:checkbox>"
        '<w14:checked w14:val="0"/>'
        '<w14:checkedState w14:val="2612" w14:font="MS Gothic"/>'
        '<w14:uncheckedState w14:val="2610" w14:font="MS Gothic"/>'
        "</w14:checkbox>"
        "</w:sdtPr><w:sdtContent>"
        "<w:r><w:rPr>%s</w:rPr><w:t>%s</w:t></w:r>"
        "</w:sdtContent></w:sdt>" % (CHECKBOX_FONT, _next_id[0], CHECKBOX_FONT, BOX)
    )


def ensure_w14(xml):
    m = re.search(r"<w:document[^>]*>", xml)
    tag = m.group(0)
    new = tag
    if 'xmlns:w14="' not in tag:
        new = new.replace("<w:document", '<w:document xmlns:w14="%s"' % W14, 1)
    # mc:Ignorable may only be added where the markup-compatibility namespace is
    # actually declared; adding it otherwise leaves an unbound prefix and Word
    # rejects the file.
    mi = re.search(r'mc:Ignorable="([^"]*)"', new)
    if mi and "w14" not in mi.group(1).split():
        new = new.replace(mi.group(0), 'mc:Ignorable="%s w14"' % mi.group(1))
    elif not mi and 'xmlns:mc="' in new:
        new = new.replace(">", ' mc:Ignorable="w14">', 1)
    return xml.replace(tag, new, 1) if new != tag else xml


RUN_RE = re.compile(r"<w:r(?: [^>]*)?>(?:(?!</w:r>).)*?</w:r>", re.S)


def convert_runs(xml):
    """Replace every run containing a printed box with boxes + text runs."""
    out, pos, count = [], 0, 0
    for m in RUN_RE.finditer(xml):
        run = m.group(0)
        tm = re.search(r"<w:t(?: [^>]*)?>(.*?)</w:t>", run, re.S)
        if not tm or BOX not in tm.group(1):
            continue
        rpr = re.search(r"<w:rPr>.*?</w:rPr>", run, re.S)
        rpr = rpr.group(0) if rpr else ""
        pieces = []
        for seg in re.split("(%s)" % BOX, tm.group(1)):
            if seg == BOX:
                pieces.append(sdt_checkbox())
                count += 1
            elif seg:
                pieces.append('<w:r>%s<w:t xml:space="preserve">%s</w:t></w:r>'
                              % (rpr, seg))
        out.append(xml[pos:m.start()])
        out.append("".join(pieces))
        pos = m.end()
    out.append(xml[pos:])
    return "".join(out), count


PLAUS = "Plausible at this AI/automation maturity?"
OPTIONS = ["Yes", "Yes with qualifications", "No", "Not enough experience"]


def add_plausibility_boxes(xml):
    """The plausibility options were slash-separated with no boxes; give each one."""
    added = 0
    for m in list(re.finditer(r"<w:p(?: [^>]*)?>.*?</w:p>", xml, re.S)):
        para = m.group(0)
        text = "".join(t.group(1) for t in
                       re.finditer(r"<w:t(?: [^>]*)?>(.*?)</w:t>", para, re.S))
        if PLAUS not in text or BOX in text:
            continue
        tail = " / ".join(OPTIONS)
        if tail not in text:
            continue
        tm = None
        for t in re.finditer(r"<w:t(?: [^>]*)?>(.*?)</w:t>", para, re.S):
            if tail in t.group(1):
                tm = t
        if not tm:
            continue
        run_m = None
        for r in RUN_RE.finditer(para):
            if tm.group(0) in r.group(0):
                run_m = r
        if not run_m:
            continue
        run = run_m.group(0)
        rpr = re.search(r"<w:rPr>.*?</w:rPr>", run, re.S)
        rpr = rpr.group(0) if rpr else ""
        head = tm.group(1).split(tail)[0]
        pieces = ['<w:r>%s<w:t xml:space="preserve">%s</w:t></w:r>' % (rpr, head)] if head else []
        for opt in OPTIONS:
            pieces.append(sdt_checkbox())
            pieces.append('<w:r>%s<w:t xml:space="preserve"> %s   </w:t></w:r>'
                          % (rpr, opt))
            added += 1
        newpara = para.replace(run, "".join(pieces), 1)
        xml = xml.replace(para, newpara, 1)
    return xml, added


def process(src, dst):
    with zipfile.ZipFile(src) as zin, zipfile.ZipFile(dst, "w", zipfile.ZIP_DEFLATED) as zout:
        total = plaus = 0
        for item in zin.infolist():
            data = zin.read(item.filename)
            if item.filename == "word/document.xml":
                xml = data.decode("utf-8")
                xml = ensure_w14(xml)
                # convert the printed glyphs first; otherwise the boxes added
                # below are wrapped a second time and nest inside themselves
                xml, total = convert_runs(xml)
                xml, plaus = add_plausibility_boxes(xml)
                total += plaus
                data = xml.encode("utf-8")
            zout.writestr(item, data)
    return total, plaus


def main():
    for n in (1, 2, 3):
        src = ROOT / ("Architecture_Evaluation_Rater%d_v4_10_FINAL.docx" % n)
        if not src.exists():
            print("missing:", src.name)
            continue
        dst = ROOT / ("Architecture_Evaluation_Rater%d_v4_10_FILLABLE.docx" % n)
        total, plaus = process(src, dst)
        print("%s  ->  %d clickable checkboxes (%d added on plausibility lines)"
              % (dst.name, total, plaus))


if __name__ == "__main__":
    main()
