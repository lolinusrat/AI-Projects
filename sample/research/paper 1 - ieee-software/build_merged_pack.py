#!/usr/bin/env python3
"""Merge v4.10's presentation with v4.3's instrument.

Layout, wording and artifacts come from v4.10. Reinstated from v4.3, verbatim:

  * the anchored 0/1/2 rubric definitions for each criterion;
  * the R1-vs-R3 and R5 reminders;
  * calibration artifacts A and B with their interpretations and practice grids;
  * a rationale field for every criterion, not one optional note per artifact;
  * the do-not-discuss banner and the participation/consent paragraph.

No text from either source is reworded. The artifacts, the common situations,
the X/Y mapping and the questions are exactly as v4.10 shipped them.

Run make_checkboxes_clickable.py afterwards to convert the printed boxes.

Usage:  python3 build_merged_pack.py
"""
import re
import shutil
import subprocess
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
BUILD = ROOT / ".build_merged.md"
V43 = "Architecture_Representation_Evaluation_Rater%d_v4_3_FINAL.docx"
V410 = "Architecture_Evaluation_Rater%d_v4_10_FINAL.docx"
OUT = "Architecture_Evaluation_Rater%d_v5_MERGED.docx"
BOX = "☐"


def unesc(s):
    return (s.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
             .replace("&quot;", '"').replace("&apos;", "'"))


def read_blocks(path):
    x = zipfile.ZipFile(path).read("word/document.xml").decode("utf-8")
    out = []
    for m in re.finditer(r"<w:p(?: [^>]*)?>.*?</w:p>|<w:tbl>.*?</w:tbl>", x, re.S):
        b = m.group(0)
        if b.startswith("<w:tbl"):
            rows = []
            for tr in re.finditer(r"<w:tr(?: [^>]*)?>.*?</w:tr>", b, re.S):
                rows.append([" ".join(unesc(t.group(1)) for t in re.finditer(
                    r"<w:t(?: [^>]*)?>(.*?)</w:t>", tc.group(0), re.S)).strip()
                    for tc in re.finditer(r"<w:tc>.*?</w:tc>", tr.group(0), re.S)])
            out.append(("TABLE", rows))
            continue
        st = re.search(r'<w:pStyle w:val="([^"]+)"', b)
        t = "".join(unesc(tt.group(1)) for tt in
                    re.finditer(r"<w:t(?: [^>]*)?>(.*?)</w:t>", b, re.S)).strip()
        if t:
            out.append((st.group(1) if st else "Body", t))
    return out



SCRATCH = Path("/private/tmp/claude-501/-Users-nusrat-Desktop-AI-Projects-sample-"
               "research-paper-1---ieee-software/ea8c6da1-38e6-4db6-9065-ae6106933a82/"
               "scratchpad")


def read_v43(rater):
    """v4.3 packs were overwritten on disk; load them from the saved extracts."""
    path = ROOT / (V43 % rater)
    if path.exists():
        return read_blocks(path)
    txt = (SCRATCH / ("v43_R%d.txt" % rater)).read_text(encoding="utf-8")
    out = []
    for block in txt.split("\n\n"):
        block = block.strip()
        if not block:
            continue
        if block.startswith("[TABLE] "):
            rows = [[c.strip() for c in row.split(" | ")]
                    for row in block[len("[TABLE] "):].split(" ;; ")]
            out.append(("TABLE", rows))
        elif block.startswith("["):
            k, _, rest = block[1:].partition("] ")
            out.append((k, rest.strip()))
        else:
            out.append(("Body", block))
    return out


def div(style, text):
    return '::: {custom-style="%s"}\n%s\n:::\n\n' % (style, text)


def table(rows, widths):
    esc = lambda c: (c or " ").replace("|", "\\|")
    lines = ["| " + " | ".join(esc(c) for c in rows[0]) + " |",
             "|" + "|".join(":" + "-" * w for w in widths) + "|"]
    for r in rows[1:]:
        cells = list(r) + [""] * (len(rows[0]) - len(r))
        lines.append("| " + " | ".join(esc(c) for c in cells) + " |")
    return "\n".join(lines) + "\n\n"


PAGEBREAK = '```{=openxml}\n<w:p><w:r><w:br w:type="page"/></w:r></w:p>\n```\n\n'
CRITS = ["R1 Responsibility", "R2 Information & time", "R3 Permissions & limits",
         "R4 Control", "R5 Reconstruction"]


def score_grid():
    rows = [["Question", "0 No", "1 Partly", "2 Explicit",
             "Rationale — what you relied on, or what was missing"]]
    for c in CRITS:
        rows.append([c, BOX, BOX, BOX, ""])
    return table(rows, [22, 6, 8, 9, 40])


def practice_grid():
    rows = [["Question", "0 No", "1 Partly", "2 Explicit"]]
    for c in CRITS:
        rows.append([c, BOX, BOX, BOX])
    return table(rows, [30, 8, 10, 11])


def find(blocks, pred, start=0):
    for i in range(start, len(blocks)):
        if pred(blocks[i]):
            return i
    return -1



def ts(prefix):
    """Predicate: paragraph block whose text starts with prefix (skips tables)."""
    return lambda x: isinstance(x[1], str) and x[1].startswith(prefix)


def build(rater):
    b43 = read_v43(rater)
    b410 = read_blocks(ROOT / (V410 % rater))
    md = []

    # ---------- front matter: v4.10 title, v4.3 banner + consent
    md.append(div("PackTitle", b410[0][1]))
    md.append(div("PackSub", b410[1][1]))
    banner = next(p[0][0] for k, p in b43 if k == "TABLE" and len(p) == 1 and len(p[0]) == 1)
    md.append(div("Banner", banner))

    consent = b43[find(b43, ts("Estimated time"))][1]
    md.append("# Participation and data handling\n\n")
    md.append(div("NoteBox", consent))

    # ---------- About you (v4.10)
    i = find(b410, lambda x: x[0] == "Heading2" and isinstance(x[1], str) and x[1] == "About you")
    md.append("# About you\n\n")
    md.append(table([["", ""]] + b410[i + 1][1], [30, 55])
              .replace("|  |  |\n", "", 1).replace("|:" + "-" * 30 + "|:" + "-" * 55 + "|\n",
                                                   "|:" + "-" * 30 + "|:" + "-" * 55 + "|\n", 1))

    # ---------- Five questions (v4.10)
    i = find(b410, lambda x: x[0] == "Heading1" and isinstance(x[1], str) and x[1].startswith("Five questions"))
    md.append("# " + b410[i][1] + "\n\n")
    md.append(table(b410[i + 1][1], [26, 60]))

    # ---------- anchored rubric (v4.3) + reminders
    md.append(PAGEBREAK)
    md.append("# Scoring rubric\n\n")
    md.append(div("NoteBox", b43[find(b43, ts("Score only what is explicit"))][1]))
    rub = next(p for k, p in b43 if k == "TABLE" and p and p[0] and p[0][0] == "Criterion"
               and len(p[0]) == 4)
    for row in rub[1:]:
        md.append(div("CritHead", row[0]))
        md.append(table([["0 — Absent", "1 — Partial / implicit", "2 — Explicit"],
                         [row[1], row[2], row[3]]], [30, 30, 30]))
    for pref in ("R1 vs. R3", "R5 reminder"):
        md.append(div("Callout", b43[find(b43, ts(pref))][1]))

    # ---------- before you start (v4.10)
    bys = next(p for k, p in b410 if k == "TABLE" and len(p) == 1 and len(p[0]) == 1
               and "BEFORE YOU START" in p[0][0])
    md.append(div("Banner", bys[0][0]))

    # ---------- calibration (v4.3) with practice grids
    md.append(PAGEBREAK)
    ci = find(b43, lambda x: x[0] == "Heading1" and isinstance(x[1], str) and x[1].startswith("Calibration"))
    md.append("# " + b43[ci][1] + "\n\n")
    md.append(div("NoteBox", b43[ci + 1][1]))
    j = ci + 2
    while j < len(b43) and b43[j][0] != "Heading1":
        kind, payload = b43[j]
        if kind == "Heading2":
            md.append("## " + payload + "\n\n")
        elif payload.startswith("Interpretation:"):
            md.append(div("FieldLine", "Your practice scores — complete before reading on"))
            md.append(practice_grid())
            md.append(div("InterpBox", payload))
        else:
            md.append(div("ArtifactBody", payload))
        j += 1

    # ---------- cases (v4.10)
    n = 0
    k = find(b410, lambda x: x[0] == "Heading1" and isinstance(x[1], str) and x[1].startswith("Case "))
    while k != -1 and k < len(b410):
        kind, payload = b410[k]
        if kind == "Heading1" and payload.startswith("Case "):
            n += 1
            md.append(PAGEBREAK)
            md.append(div("CaseKicker", "Case %d of 3" % n))
            md.append("# " + payload + "\n\n")
        elif kind == "Heading1":
            md.append("# " + payload + "\n\n")
        elif kind == "Heading2":
            md.append("## " + payload + "\n\n")
        elif kind == "TABLE":
            rows = payload
            qi = find_row(rows, "Question")
            if qi == -1:
                md.append(table(rows, [26, 60]))
            else:
                md.append(table(rows[:qi], [26, 60]))
                md.append(div("FieldLine", "Score this artifact"))
                md.append(score_grid())
        elif payload.startswith("Optional note"):
            pass  # replaced by the per-criterion rationale column
        elif payload.startswith("If this is your domain"):
            md.append(div("Callout", payload))
        elif payload.startswith("Optional domain comment"):
            md.append(div("FieldLine", payload))
            md.append(div("WriteSpace", " "))
        else:
            md.append(div("Body", payload))
        k += 1
    return "".join(md)


def find_row(rows, first):
    for i, r in enumerate(rows):
        if r and r[0].strip() == first:
            return i
    return -1


# ------------------------------------------------------------------- styling
FONT = "Calibri"
PG = ('<w:pgSz w:w="12240" w:h="15840"/>'
      '<w:pgMar w:top="1000" w:right="1000" w:bottom="1000" w:left="1000" '
      'w:header="600" w:footer="600" w:gutter="0"/>')
FINAL_SECTPR = '<w:sectPr>' + PG + '<w:cols w:space="708"/></w:sectPr>'


def style(sid, size=21, bold=False, italic=False, shade=None, border=None,
          spacing='w:before="0" w:after="140"', indent=None, color=None,
          keep=False, caps=False, align="left"):
    p = []
    if keep:
        p.append("<w:keepNext/><w:keepLines/>")
    if border:
        p.append("<w:pBdr>" + "".join(
            '<w:%s w:val="single" w:sz="6" w:space="8" w:color="%s"/>' % (e, border)
            for e in ("top", "left", "bottom", "right")) + "</w:pBdr>")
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
            % (sid, sid, "".join(p), "".join(r)))


CUSTOM = "".join([
    style("PackTitle", size=36, bold=True, spacing='w:before="0" w:after="60"'),
    style("PackSub", size=20, color="595959", spacing='w:before="0" w:after="240"'),
    style("Banner", size=20, bold=True, shade="FFF3CD", border="E0A800", keep=True,
          spacing='w:before="80" w:after="260"', indent='w:left="150" w:right="150"'),
    style("NoteBox", size=20, shade="F2F2F2", keep=True,
          spacing='w:before="60" w:after="200"', indent='w:left="150" w:right="150"'),
    style("Callout", size=20, italic=True, shade="EAF1FA", border="9DC3E6", keep=True,
          spacing='w:before="100" w:after="180"', indent='w:left="150" w:right="150"'),
    style("CritHead", size=22, bold=True, keep=True,
          spacing='w:before="220" w:after="60"'),
    style("ArtifactBody", size=21, shade="F4F6F8", keep=True,
          spacing='w:before="60" w:after="60" w:line="264" w:lineRule="auto"',
          indent='w:left="200" w:right="200"'),
    style("InterpBox", size=20, italic=True, shade="EDF7ED", border="A3C9A3", keep=True,
          spacing='w:before="120" w:after="220"', indent='w:left="150" w:right="150"'),
    style("FieldLine", size=20, bold=True, spacing='w:before="180" w:after="80"'),
    style("WriteSpace", size=20, spacing='w:before="0" w:after="260" w:line="440" w:lineRule="auto"'),
    style("CaseKicker", size=18, bold=True, caps=True, color="7F7F7F", keep=True,
          spacing='w:before="0" w:after="40"'),
    style("Body", size=21, spacing='w:before="0" w:after="140" w:line="276" w:lineRule="auto"'),
])

BUILTIN = {"Heading1": (28, "1F3864", 'w:before="300" w:after="150"'),
           "Heading2": (23, "2E5496", 'w:before="240" w:after="90"'),
           "BodyText": (21, None, 'w:before="0" w:after="140"'),
           "FirstParagraph": (21, None, 'w:before="0" w:after="140"'),
           "Compact": (21, None, 'w:before="0" w:after="60"')}


def patch_styles(xml):
    xml = re.sub(r"(<w:docDefaults>.*?<w:rPrDefault>\s*<w:rPr>)(.*?)(</w:rPr>)",
                 lambda m: m.group(1) +
                 '<w:rFonts w:ascii="%s" w:hAnsi="%s" w:eastAsia="%s" w:cs="%s"/>'
                 % (FONT, FONT, FONT, FONT) + '<w:sz w:val="21"/>' + m.group(3),
                 xml, count=1, flags=re.S)
    for sid, (size, color, spacing) in BUILTIN.items():
        m = re.search(r'(<w:style [^>]*w:styleId="%s"[^>]*>)(.*?)(</w:style>)' % sid, xml, re.S)
        if not m:
            continue
        keep = "<w:keepNext/><w:keepLines/>" if sid.startswith("Heading") else ""
        ppr = '<w:pPr>%s<w:spacing %s/><w:jc w:val="left"/></w:pPr>' % (keep, spacing)
        rpr = ('<w:rPr><w:rFonts w:ascii="%s" w:hAnsi="%s" w:cs="%s"/>' % (FONT, FONT, FONT)
               + ("<w:b/>" if sid.startswith("Heading") else '<w:b w:val="0"/>')
               + ('<w:color w:val="%s"/>' % color if color else "")
               + '<w:sz w:val="%d"/><w:szCs w:val="%d"/></w:rPr>' % (size, size))
        parts = "".join(x.group(0) for x in
                        (re.search(r"<w:name [^/]*/>", m.group(2)),
                         re.search(r"<w:basedOn [^/]*/>", m.group(2))) if x)
        xml = xml[:m.start()] + m.group(1) + parts + ppr + rpr + m.group(3) + xml[m.end():]
    return xml.replace("</w:styles>", CUSTOM + "</w:styles>")


BORDERS = ('<w:tblBorders>' + "".join(
    '<w:%s w:val="single" w:sz="4" w:space="0" w:color="A6A6A6"/>' % e
    for e in ("top", "left", "bottom", "right", "insideH", "insideV")) + '</w:tblBorders>')
CELLMAR = ('<w:tblCellMar><w:top w:w="90" w:type="dxa"/><w:left w:w="120" w:type="dxa"/>'
           '<w:bottom w:w="90" w:type="dxa"/><w:right w:w="120" w:type="dxa"/></w:tblCellMar>')


def rebuild_tblpr(pr):
    g = lambda t: (re.search(r"<w:%s[^>]*/>|<w:%s[^>]*>.*?</w:%s>" % (t, t, t), pr, re.S)
                   or type("x", (), {"group": lambda s, n=0: ""})()).group(0)
    return ("<w:tblPr>" + g("tblStyle") + g("tblW") + g("jc") + BORDERS
            + g("tblLayout") + CELLMAR + g("tblLook") + "</w:tblPr>")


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
        head_txt = " ".join(t.group(1) for t in re.finditer(
            r"<w:t(?: [^>]*)?>(.*?)</w:t>", rows[0].group(0), re.S))
        has_head = head_txt.strip().startswith(("Question", "0 ", "What to understand",
                                                "Architecture view", "Criterion"))
        is_fill = "Rationale" in tbl or BOX in tbl
        for idx, r in enumerate(rows):
            src = r.group(0)
            props = ["<w:cantSplit/>"]
            if idx == 0 and has_head:
                props.append("<w:tblHeader/>")
            if is_fill and idx > 0:
                props.append('<w:trHeight w:val="460" w:hRule="atLeast"/>')
            trpr = "<w:trPr>" + "".join(props) + "</w:trPr>"
            new = (src.replace("<w:trPr>", trpr[:-9], 1) if "<w:trPr>" in src
                   else re.sub(r"(<w:tr[^>]*>)", r"\1" + trpr, src, count=1))
            if idx == 0 and has_head:
                new = new.replace("<w:tcPr>",
                                  '<w:tcPr><w:shd w:val="clear" w:color="auto" w:fill="EDEDED"/>')
                new = new.replace("<w:rPr>", "<w:rPr><w:b/>").replace(
                    "<w:r><w:t", "<w:r><w:rPr><w:b/></w:rPr><w:t")
            tbl = tbl.replace(src, new, 1)
        out += [xml[pos:m.start()], tbl]
        pos = m.end()
    out.append(xml[pos:])
    return "".join(out)


def patch_docx(path):
    tmp = path.with_suffix(".tmp.docx")
    with zipfile.ZipFile(path) as zin, zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED) as zout:
        for item in zin.infolist():
            data = zin.read(item.filename)
            if item.filename == "word/styles.xml":
                data = patch_styles(data.decode("utf-8")).encode("utf-8")
            elif item.filename == "word/document.xml":
                x = patch_tables(data.decode("utf-8"))
                i = x.rfind("<w:sectPr")
                if i != -1:
                    j = x.index("</w:sectPr>", i) + len("</w:sectPr>")
                    x = x[:i] + FINAL_SECTPR + x[j:]
                data = x.encode("utf-8")
            zout.writestr(item, data)
    shutil.move(tmp, path)


def main():
    for rater in (1, 2, 3):
        BUILD.write_text(build(rater), encoding="utf-8")
        out = ROOT / (OUT % rater)
        subprocess.run(["docker", "run", "--rm", "-v", "%s:/data" % ROOT, "pandoc/core",
                        "/data/%s" % BUILD.name,
                        "-f", "markdown+pipe_tables+raw_attribute-auto_identifiers",
                        "-t", "docx", "-o", "/data/%s" % out.name], check=True)
        patch_docx(out)
        print("wrote", out.name)
    BUILD.unlink(missing_ok=True)


if __name__ == "__main__":
    main()
