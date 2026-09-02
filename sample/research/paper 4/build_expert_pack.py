#!/usr/bin/env python3
"""Build the expert evaluation pack: markdown -> docx, then make it fillable.

Two post-processing passes over the docx Word produced by pandoc:
  1. every printed ballot box becomes a real clickable Word checkbox
     (content control, toggles on click, no form protection needed)
  2. every [[BOX:n]] marker becomes a bordered n-line box to type into

The checkbox machinery is reused from paper 1's make_checkboxes_clickable.py.
"""
import re, subprocess, zipfile, pathlib

ROOT = pathlib.Path(__file__).resolve().parent
SRC, OUT = ROOT / "expert_pack.src.md", ROOT / "Paper4_Expert_Evaluation_Pack.docx"
BOX = "☐"
W14 = "http://schemas.microsoft.com/office/word/2010/wordml"
FONT = ('<w:rFonts w:ascii="MS Gothic" w:eastAsia="MS Gothic" '
        'w:hAnsi="MS Gothic" w:hint="eastAsia"/>')
_id = [900100]


def sdt_checkbox():
    _id[0] += 1
    return ("<w:sdt><w:sdtPr><w:rPr>%s</w:rPr><w:id w:val=\"%d\"/><w14:checkbox>"
            '<w14:checked w14:val="0"/>'
            '<w14:checkedState w14:val="2612" w14:font="MS Gothic"/>'
            '<w14:uncheckedState w14:val="2610" w14:font="MS Gothic"/>'
            "</w14:checkbox></w:sdtPr><w:sdtContent>"
            '<w:r><w:rPr>%s</w:rPr><w:t>%s</w:t></w:r>'
            "</w:sdtContent></w:sdt>" % (FONT, _id[0], FONT, BOX))


def ensure_w14(xml):
    tag = re.search(r"<w:document[^>]*>", xml).group(0)
    new = tag
    if 'xmlns:w14="' not in tag:
        new = new.replace("<w:document", '<w:document xmlns:w14="%s"' % W14, 1)
    mi = re.search(r'mc:Ignorable="([^"]*)"', new)
    if mi and "w14" not in mi.group(1).split():
        new = new.replace(mi.group(0), 'mc:Ignorable="%s w14"' % mi.group(1))
    elif not mi and 'xmlns:mc="' in new:
        new = new.replace(">", ' mc:Ignorable="w14">', 1)
    return xml.replace(tag, new, 1)


RUN = re.compile(r"<w:r(?: [^>]*)?>(?:(?!</w:r>).)*?</w:r>", re.S)


def checkboxes(xml):
    out, pos, n = [], 0, 0
    for m in RUN.finditer(xml):
        run = m.group(0)
        tm = re.search(r"<w:t(?: [^>]*)?>(.*?)</w:t>", run, re.S)
        if not tm or BOX not in tm.group(1):
            continue
        rpr = re.search(r"<w:rPr>.*?</w:rPr>", run, re.S)
        rpr = rpr.group(0) if rpr else ""
        pieces = []
        for seg in re.split("(%s)" % BOX, tm.group(1)):
            if seg == BOX:
                pieces.append(sdt_checkbox()); n += 1
            elif seg:
                pieces.append('<w:r>%s<w:t xml:space="preserve">%s</w:t></w:r>' % (rpr, seg))
        out.append(xml[pos:m.start()]); out.append("".join(pieces)); pos = m.end()
    out.append(xml[pos:])
    return "".join(out), n


def write_in_box(lines):
    """A single-cell bordered table, `lines` lines tall, to type into."""
    border = ('<w:tblBorders>' + "".join(
        '<w:%s w:val="single" w:sz="6" w:space="0" w:color="808080"/>' % s
        for s in ("top", "left", "bottom", "right")) + '</w:tblBorders>')
    empty = ('<w:p><w:pPr><w:spacing w:before="0" w:after="0" w:line="300" '
             'w:lineRule="exact"/></w:pPr></w:p>')
    return ('<w:tbl><w:tblPr><w:tblW w:w="5000" w:type="pct"/>%s'
            '<w:tblCellMar><w:top w:w="80" w:type="dxa"/>'
            '<w:bottom w:w="80" w:type="dxa"/></w:tblCellMar></w:tblPr>'
            '<w:tblGrid><w:gridCol w:w="9360"/></w:tblGrid>'
            '<w:tr><w:tc><w:tcPr><w:tcW w:w="5000" w:type="pct"/></w:tcPr>%s</w:tc></w:tr>'
            '</w:tbl><w:p/>' % (border, empty * lines))


def boxes(xml):
    n = 0
    for m in list(re.finditer(r"<w:p(?: [^>]*)?>.*?</w:p>", xml, re.S)):
        para = m.group(0)
        text = "".join(t.group(1) for t in
                       re.finditer(r"<w:t(?: [^>]*)?>(.*?)</w:t>", para, re.S))
        mk = re.fullmatch(r"\[\[BOX:(\d)\]\]", text.strip())
        if not mk:
            continue
        xml = xml.replace(para, write_in_box(int(mk.group(1))), 1); n += 1
    return xml, n


def main():
    subprocess.run(["docker", "run", "--rm", "-v", f"{ROOT}:/data", "pandoc/core",
                    f"/data/{SRC.name}", "-f", "markdown+pipe_tables", "-t", "docx",
                    "-o", f"/data/{OUT.name}"], check=True)
    tmp = OUT.with_suffix(".tmp.docx")
    with zipfile.ZipFile(OUT) as zin, zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED) as zout:
        for item in zin.infolist():
            data = zin.read(item.filename)
            if item.filename == "word/document.xml":
                xml = ensure_w14(data.decode("utf-8"))
                xml, nb = boxes(xml)
                xml, nc = checkboxes(xml)
                data = xml.encode("utf-8")
                print(f"  clickable checkboxes: {nc}\n  write-in boxes:       {nb}")
            zout.writestr(item, data)
    tmp.replace(OUT)
    print(f"wrote {OUT.name}")


if __name__ == "__main__":
    main()
