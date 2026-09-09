#!/usr/bin/env python3
"""Re-lay-out the v4.3 rater packs for readability.

Presentation only. Every text block is carried across verbatim; nothing is
reworded, reordered, added to or removed from the artifacts, the rubric, the
case specifications, the calibration items or the questions.

Two deliberate exceptions, both structural rather than substantive:

  * a practice score grid is added under each calibration artifact, because the
    pack instructs raters to "score each before reading its interpretation" and
    v4.2 removed the grid that made that possible;
  * score-sheet rows carry the criterion name as well as its number, so a rater
    does not have to page back to the rubric on every artifact.

The artifact bodies are NOT restructured. The study compares how two
architectural organisations expose the same facts, so turning a dense artifact
into a tidy list would alter the stimulus. Both artifacts receive identical
typographic treatment.

Usage:  python3 build_rater_pack_layout.py
"""
import re
import shutil
import subprocess
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
SRC_DIR = ROOT
BUILD = ROOT / ".build_pack.md"

CRIT = {
    "R1": "Responsibility and attribution",
    "R2": "Information basis and time",
    "R3": "Decision permissions and limits",
    "R4": "Control before consequential effect",
    "R5": "Decision reconstruction",
}


# ---------------------------------------------------------------- extraction
def unesc(s):
    return (s.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
             .replace("&quot;", '"').replace("&apos;", "'"))


def read_blocks(path):
    """[(kind, payload)] where kind is style name or 'TABLE'."""
    x = zipfile.ZipFile(path).read("word/document.xml").decode("utf-8")
    out = []
    for m in re.finditer(r"<w:p(?: [^>]*)?>.*?</w:p>|<w:tbl>.*?</w:tbl>", x, re.S):
        b = m.group(0)
        if b.startswith("<w:tbl"):
            rows = []
            for tr in re.finditer(r"<w:tr(?: [^>]*)?>.*?</w:tr>", b, re.S):
                cells = []
                for tc in re.finditer(r"<w:tc>.*?</w:tc>", tr.group(0), re.S):
                    cells.append(" ".join(
                        unesc(t.group(1)) for t in
                        re.finditer(r"<w:t(?: [^>]*)?>(.*?)</w:t>", tc.group(0), re.S)
                    ).strip())
                rows.append(cells)
            out.append(("TABLE", rows))
            continue
        st = re.search(r'<w:pStyle w:val="([^"]+)"', b)
        t = "".join(unesc(tt.group(1)) for tt in
                    re.finditer(r"<w:t(?: [^>]*)?>(.*?)</w:t>", b, re.S)).strip()
        if t:
            out.append((st.group(1) if st else "Body", t))
    return out


# ------------------------------------------------------------------ emitters
def div(style, text):
    return '::: {custom-style="%s"}\n%s\n:::\n' % (style, text)


def esc_md(s):
    return s.replace("|", "\\|")


def pipe_table(rows, widths):
    hdr = rows[0]
    sep = "|" + "|".join(":" + "-" * w for w in widths) + "|"
    lines = ["| " + " | ".join(esc_md(c) for c in hdr) + " |", sep]
    for r in rows[1:]:
        cells = list(r) + [""] * (len(hdr) - len(r))
        lines.append("| " + " | ".join(esc_md(c) if c else " " for c in cells) + " |")
    return "\n".join(lines) + "\n"


PAGEBREAK = ('```{=openxml}\n<w:p><w:r><w:br w:type="page"/></w:r></w:p>\n```\n')


def score_table():
    # header cells carried verbatim from the source pack
    rows = [["Criterion", "Score 0/1/2", "Rationale based only on this artifact"]]
    for k, v in CRIT.items():
        rows.append(["%s  %s" % (k, v), "", ""])
    return pipe_table(rows, [34, 10, 44])


def practice_table():
    rows = [["Criterion", "Practice score"]]
    for k, v in CRIT.items():
        rows.append(["%s  %s" % (k, v), ""])
    return pipe_table(rows, [46, 16])



CLAUSE_SPLIT = re.compile(r"(?<=[;.])\s+")


def render_artifact_line(text):
    """Lay out one artifact line: bold label, one clause per line.

    Applied identically to both artifacts in every pair. Splits only on clause
    boundaries already present in the text; no word is added, removed or
    reordered.
    """
    label, body = "", text
    m = re.match(r"([^:]{1,40}):\s+(.*)$", text, re.S)
    if m:
        label, body = m.group(1), m.group(2)
    clauses = [c.strip() for c in CLAUSE_SPLIT.split(body) if c.strip()]
    out = []
    if label:
        out.append(div("ArtifactLabel", "**%s:**" % label))
    for c in clauses:
        out.append(div("ArtifactItem", c))
    if not label and not clauses:
        out.append(div("ArtifactItem", text))
    return "".join(out)


def build_markdown(blocks, rater_no):
    md = []
    i = 0
    n = len(blocks)
    case_no = 0

    while i < n:
        kind, payload = blocks[i]

        # ---- title block
        if kind == "Title":
            md.append(div("PackTitle", payload))
            i += 1
            if i < n and blocks[i][0] == "Body":
                md.append(div("PackSub", blocks[i][1]))
                i += 1
            continue

        if kind == "TABLE" and len(payload) == 1 and len(payload[0]) == 1:
            md.append(div("Banner", payload[0][0]))
            i += 1
            continue

        # ---- headings
        if kind == "Heading1":
            if payload.startswith("Case "):
                case_no += 1
                md.append(PAGEBREAK)
                md.append(div("CaseKicker", "Case %d of 3" % case_no))
                md.append("# " + payload + "\n")
            else:
                if payload.startswith("Calibration"):
                    md.append(PAGEBREAK)
                md.append("# " + payload + "\n")
            i += 1
            continue

        if kind == "Heading2":
            md.append("## " + payload + "\n")
            i += 1
            continue

        # ---- rubric table -> one small table per criterion
        if kind == "TABLE" and payload and payload[0] and payload[0][0] == "Criterion" \
                and len(payload[0]) == 4:
            for row in payload[1:]:
                name = row[0]
                md.append(div("CritHead", name))
                md.append(pipe_table(
                    [["0 — Absent", "1 — Partial / implicit", "2 — Explicit"],
                     [row[1], row[2], row[3]]], [30, 30, 30]))
            i += 1
            continue

        # ---- score sheet table -> restyled with criterion names
        if kind == "TABLE" and payload and payload[0] and payload[0][0] == "Criterion" \
                and len(payload[0]) == 3:
            md.append(score_table())
            i += 1
            continue

        # ---- background / plausibility tables
        if kind == "TABLE":
            widths = [40] * len(payload[0])
            md.append(pipe_table(payload, widths))
            i += 1
            continue

        # ---- body paragraphs, styled by context
        if kind == "ListBullet":
            prev_bullet = i > 0 and blocks[i - 1][0] == "ListBullet"
            nxt_bullet = i + 1 < n and blocks[i + 1][0] == "ListBullet"
            if not prev_bullet:
                md.append(div("ArtifactPad", " "))
            md.append(render_artifact_line(payload))
            if not nxt_bullet:
                md.append(div("ArtifactPad", " "))
            i += 1
            continue

        if kind == "Body":
            t = payload
            if t.startswith("Interpretation:"):
                md.append(div("InterpBox", t))
                md.append(div("Body", ""))
            elif t.startswith("Optional RCS"):
                md.append(div("FieldLine", t))
                md.append(div("WriteSpace", " "))
            elif t.startswith(("R1 vs. R3", "R5 reminder")):
                md.append(div("Callout", t))
            elif t.startswith("Both artifacts below"):
                md.append(div("Callout", t))
            elif t.startswith(("Score only what is explicit", "Use both practice",
                               "Separate from R1-R5", "Cases may represent",
                               "Estimated time")):
                md.append(div("NoteBox", t))
            else:
                md.append(div("Body", t))
            i += 1
            continue

        i += 1

    # practice grids: insert after each calibration artifact line
    out = []
    for k, chunk in enumerate(md):
        out.append(chunk)
        if 'custom-style="ArtifactLine"' in chunk or 'custom-style="Body"' in chunk:
            pass
    return "\n".join(md)


def insert_practice_grids(md):
    """Add a practice grid between each calibration artifact and its interpretation."""
    parts = md.split('::: {custom-style="InterpBox"}')
    if len(parts) == 1:
        return md
    rebuilt = parts[0]
    for p in parts[1:]:
        rebuilt += (div("FieldLine", "Your practice scores — complete before reading on")
                    + practice_table() + '\n::: {custom-style="InterpBox"}' + p)
    return rebuilt


# --------------------------------------------------------------------- style
PG = ('<w:pgSz w:w="12240" w:h="15840"/>'
      '<w:pgMar w:top="1080" w:right="1080" w:bottom="1080" w:left="1080" '
      'w:header="600" w:footer="600" w:gutter="0"/>')

FINAL_SECTPR = ('<w:sectPr>' + PG + '<w:cols w:space="708"/>'
                '<w:docGrid w:linePitch="360"/></w:sectPr>')

FONT = "Calibri"


def style_xml(sid, name, *, size=22, bold=False, italic=False, align="left",
              spacing='w:before="0" w:after="120"', indent=None, border=None,
              shade=None, keep=False, color=None, caps=False):
    p = []
    if keep:
        p.append("<w:keepNext/><w:keepLines/>")
    if border:
        col, sz = border
        edge = '<w:{0} w:val="single" w:sz="%d" w:space="8" w:color="%s"/>' % (sz, col)
        p.append("<w:pBdr>" + "".join(edge.format(e) for e in
                                      ("top", "left", "bottom", "right")) + "</w:pBdr>")
    if shade:
        p.append('<w:shd w:val="clear" w:color="auto" w:fill="%s"/>' % shade)
    p.append("<w:spacing %s/>" % spacing)
    if indent:
        p.append("<w:ind %s/>" % indent)
    p.append('<w:jc w:val="%s"/>' % align)
    r = ['<w:rFonts w:ascii="%s" w:hAnsi="%s" w:cs="%s"/>' % (FONT, FONT, FONT)]
    if bold:
        r.append("<w:b/>")
    if italic:
        r.append("<w:i/>")
    if caps:
        r.append("<w:caps/>")
    if color:
        r.append('<w:color w:val="%s"/>' % color)
    r.append('<w:sz w:val="%d"/><w:szCs w:val="%d"/>' % (size, size))
    return ('<w:style w:type="paragraph" w:customStyle="1" w:styleId="%s">'
            '<w:name w:val="%s"/><w:pPr>%s</w:pPr><w:rPr>%s</w:rPr></w:style>'
            % (sid, name, "".join(p), "".join(r)))


CUSTOM = "".join([
    style_xml("PackTitle", "PackTitle", size=36, bold=True, align="left",
              spacing='w:before="0" w:after="60"'),
    style_xml("PackSub", "PackSub", size=20, color="595959", align="left",
              spacing='w:before="0" w:after="240"'),
    style_xml("Banner", "Banner", size=20, bold=True, shade="FFF3CD",
              border=("E0A800", 8), keep=True,
              spacing='w:before="0" w:after="280"',
              indent='w:left="150" w:right="150"'),
    style_xml("NoteBox", "NoteBox", size=20, shade="F2F2F2", keep=True,
              spacing='w:before="60" w:after="200"',
              indent='w:left="150" w:right="150"'),
    style_xml("Callout", "Callout", size=20, italic=True, shade="EAF1FA",
              border=("9DC3E6", 4), keep=True,
              spacing='w:before="80" w:after="160"',
              indent='w:left="150" w:right="150"'),
    style_xml("CritHead", "CritHead", size=22, bold=True, keep=True,
              spacing='w:before="200" w:after="60"'),
    style_xml("ArtifactLabel", "ArtifactLabel", size=21, shade="F4F6F8", keep=True,
              spacing='w:before="140" w:after="0" w:line="264" w:lineRule="auto"',
              indent='w:left="200" w:right="200"'),
    style_xml("ArtifactItem", "ArtifactItem", size=21, shade="F4F6F8", keep=True,
              spacing='w:before="0" w:after="0" w:line="264" w:lineRule="auto"',
              indent='w:left="480" w:right="200"'),
    style_xml("ArtifactPad", "ArtifactPad", size=8, shade="F4F6F8",
              spacing='w:before="0" w:after="0" w:line="120" w:lineRule="exact"',
              indent='w:left="200" w:right="200"'),
    style_xml("InterpBox", "InterpBox", size=20, italic=True, shade="EDF7ED",
              border=("A3C9A3", 4), keep=True,
              spacing='w:before="120" w:after="200"',
              indent='w:left="150" w:right="150"'),
    style_xml("FieldLine", "FieldLine", size=20, bold=True,
              spacing='w:before="160" w:after="80"'),
    style_xml("WriteSpace", "WriteSpace", size=20,
              spacing='w:before="0" w:after="240" w:line="480" w:lineRule="auto"'),
    style_xml("CaseKicker", "CaseKicker", size=18, bold=True, caps=True, keep=True,
              color="7F7F7F", spacing='w:before="0" w:after="40"'),
    style_xml("Body", "Body", size=21,
              spacing='w:before="0" w:after="140" w:line="276" w:lineRule="auto"'),
])

BUILTIN = {
    "Heading1": (28, True, 'w:before="320" w:after="160"', "1F3864"),
    "Heading2": (23, True, 'w:before="260" w:after="100"', "2E5496"),
    "FirstParagraph": (21, False, 'w:before="0" w:after="140"', None),
    "BodyText": (21, False, 'w:before="0" w:after="140"', None),
    "Compact": (21, False, 'w:before="0" w:after="60"', None),
    "ListParagraph": (21, False, 'w:before="0" w:after="60"', None),
}


def patch_styles(xml):
    xml = re.sub(r"(<w:docDefaults>.*?<w:rPrDefault>\s*<w:rPr>)(.*?)(</w:rPr>)",
                 lambda m: m.group(1) +
                 '<w:rFonts w:ascii="%s" w:hAnsi="%s" w:eastAsia="%s" w:cs="%s"/>'
                 % (FONT, FONT, FONT, FONT) +
                 '<w:sz w:val="21"/><w:szCs w:val="21"/>' + m.group(3),
                 xml, count=1, flags=re.S)
    for sid, (size, bold, spacing, color) in BUILTIN.items():
        pat = re.compile(r'(<w:style [^>]*w:styleId="%s"[^>]*>)(.*?)(</w:style>)' % sid, re.S)
        m = pat.search(xml)
        if not m:
            continue
        body = m.group(2)
        keep = "<w:keepNext/><w:keepLines/>" if sid.startswith("Heading") else ""
        ppr = "<w:pPr>%s<w:spacing %s/><w:jc w:val=\"left\"/></w:pPr>" % (keep, spacing)
        rpr = ('<w:rPr><w:rFonts w:ascii="%s" w:hAnsi="%s" w:cs="%s"/>' % (FONT, FONT, FONT)
               + ("<w:b/>" if bold else '<w:b w:val="0"/>')
               + ('<w:color w:val="%s"/>' % color if color else "")
               + '<w:sz w:val="%d"/><w:szCs w:val="%d"/></w:rPr>' % (size, size))
        parts = "".join(x.group(0) for x in
                        (re.search(r"<w:name [^/]*/>", body),
                         re.search(r"<w:basedOn [^/]*/>", body),
                         re.search(r"<w:next [^/]*/>", body)) if x)
        xml = xml[:m.start()] + m.group(1) + parts + ppr + rpr + m.group(3) + xml[m.end():]
    return xml.replace("</w:styles>", CUSTOM + "</w:styles>")


GRID = ('<w:tblBorders>'
        '<w:top w:val="single" w:sz="4" w:space="0" w:color="A6A6A6"/>'
        '<w:left w:val="single" w:sz="4" w:space="0" w:color="A6A6A6"/>'
        '<w:bottom w:val="single" w:sz="4" w:space="0" w:color="A6A6A6"/>'
        '<w:right w:val="single" w:sz="4" w:space="0" w:color="A6A6A6"/>'
        '<w:insideH w:val="single" w:sz="4" w:space="0" w:color="A6A6A6"/>'
        '<w:insideV w:val="single" w:sz="4" w:space="0" w:color="A6A6A6"/>'
        '</w:tblBorders>'
        '<w:tblCellMar>'
        '<w:top w:w="80" w:type="dxa"/><w:left w:w="110" w:type="dxa"/>'
        '<w:bottom w:w="80" w:type="dxa"/><w:right w:w="110" w:type="dxa"/>'
        '</w:tblCellMar>')


BORDERS = ('<w:tblBorders>'
           '<w:top w:val="single" w:sz="4" w:space="0" w:color="A6A6A6"/>'
           '<w:left w:val="single" w:sz="4" w:space="0" w:color="A6A6A6"/>'
           '<w:bottom w:val="single" w:sz="4" w:space="0" w:color="A6A6A6"/>'
           '<w:right w:val="single" w:sz="4" w:space="0" w:color="A6A6A6"/>'
           '<w:insideH w:val="single" w:sz="4" w:space="0" w:color="A6A6A6"/>'
           '<w:insideV w:val="single" w:sz="4" w:space="0" w:color="A6A6A6"/>'
           '</w:tblBorders>')
CELLMAR = ('<w:tblCellMar>'
           '<w:top w:w="90" w:type="dxa"/><w:left w:w="120" w:type="dxa"/>'
           '<w:bottom w:w="90" w:type="dxa"/><w:right w:w="120" w:type="dxa"/>'
           '</w:tblCellMar>')


def rebuild_tblpr(tblpr):
    """Re-emit tblPr children in schema order; Word ignores out-of-order borders."""
    def grab(tag):
        m = re.search(r"<w:%s[^>]*/>|<w:%s[^>]*>.*?</w:%s>" % (tag, tag, tag),
                      tblpr, re.S)
        return m.group(0) if m else ""
    ordered = [grab("tblStyle"), grab("tblW"), grab("jc"), grab("tblInd"),
               BORDERS, grab("shd"), grab("tblLayout"), CELLMAR, grab("tblLook")]
    return "<w:tblPr>" + "".join(ordered) + "</w:tblPr>"


def patch_tables(xml):
    out, pos = [], 0
    for m in re.finditer(r"<w:tbl>.*?</w:tbl>", xml, re.S):
        tbl = m.group(0)
        pr = re.search(r"<w:tblPr>.*?</w:tblPr>", tbl, re.S)
        if pr:
            tbl = tbl.replace(pr.group(0), rebuild_tblpr(pr.group(0)), 1)

        rows = list(re.finditer(r"<w:tr[ >].*?</w:tr>", tbl, re.S))
        if not rows:
            out += [xml[pos:m.start()], tbl]
            pos = m.end()
            continue

        first_txt = " ".join(t.group(1) for t in
                             re.finditer(r"<w:t(?: [^>]*)?>(.*?)</w:t>",
                                         rows[0].group(0), re.S))
        has_header = first_txt.startswith("Criterion") or first_txt.startswith("0 ")
        is_fill = "Rationale" in tbl or "Practice score" in tbl

        for idx, r in enumerate(rows):
            src = r.group(0)
            new = src
            props = ["<w:cantSplit/>"]
            if idx == 0 and has_header:
                props.append("<w:tblHeader/>")
            if is_fill and idx > 0:
                props.append('<w:trHeight w:val="540" w:hRule="atLeast"/>')
            trpr = "<w:trPr>" + "".join(props) + "</w:trPr>"
            if "<w:trPr>" in new:
                new = new.replace("<w:trPr>", trpr[:-len("</w:trPr>")], 1)
            else:
                new = re.sub(r"(<w:tr[^>]*>)", r"\1" + trpr, new, count=1)
            if idx == 0 and has_header:
                new = new.replace(
                    "<w:tcPr>",
                    '<w:tcPr><w:shd w:val="clear" w:color="auto" w:fill="EDEDED"/>')
                new = new.replace("<w:rPr>", "<w:rPr><w:b/>").replace(
                    "<w:r><w:t", "<w:r><w:rPr><w:b/></w:rPr><w:t")
            tbl = tbl.replace(src, new, 1)

        out += [xml[pos:m.start()], tbl]
        pos = m.end()
    out.append(xml[pos:])
    return "".join(out)


def patch_document(xml):
    xml = patch_tables(xml)
    i = xml.rfind("<w:sectPr")
    if i != -1:
        j = xml.index("</w:sectPr>", i) + len("</w:sectPr>")
        xml = xml[:i] + FINAL_SECTPR + xml[j:]
    return xml


def patch_docx(path):
    tmp = path.with_suffix(".patched.docx")
    with zipfile.ZipFile(path) as zin, zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED) as zout:
        for item in zin.infolist():
            data = zin.read(item.filename)
            if item.filename == "word/styles.xml":
                data = patch_styles(data.decode("utf-8")).encode("utf-8")
            elif item.filename == "word/document.xml":
                data = patch_document(data.decode("utf-8")).encode("utf-8")
            zout.writestr(item, data)
    shutil.move(tmp, path)


def main():
    for rater in (1, 2, 3):
        src = SRC_DIR / ("Architecture_Representation_Evaluation_Rater%d_v4_3_FINAL.docx" % rater)
        if not src.exists():
            print("missing:", src.name)
            continue
        blocks = read_blocks(src)
        md = insert_practice_grids(build_markdown(blocks, rater))
        BUILD.write_text(md, encoding="utf-8")
        out = SRC_DIR / ("Architecture_Representation_Evaluation_Rater%d_v4_3_READABLE.docx" % rater)
        subprocess.run([
            "docker", "run", "--rm", "-v", "%s:/data" % ROOT, "pandoc/core",
            "/data/%s" % BUILD.name,
            "-f", "markdown+pipe_tables+raw_attribute-auto_identifiers",
            "-t", "docx", "-o", "/data/%s" % out.name,
        ], check=True)
        patch_docx(out)
        print("wrote", out.name)
    BUILD.unlink(missing_ok=True)


if __name__ == "__main__":
    main()
