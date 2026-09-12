#!/usr/bin/env python3
"""Build the IEEE Software edition (two-column magazine layout).

Derived from ../master/build_position_paper.py. Differences: IEEE two-column
geometry instead of single-column LNCS, references numbered by order of first
citation and capped at 15 per magazine guidelines, and `<!--SECT-nCOL-->`
markers that let the figure and the two tables span the full page width.

Usage:  python3 build_ieee_software.py
"""
import re
import shutil
import sys
import subprocess
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
# Optional CLI override:  python3 build_ieee_software.py <src.md> [out.docx]
# Defaults keep the original IEEE Software edition building unchanged.
SRC = ROOT / (sys.argv[1] if len(sys.argv) > 1
              else "Software-Architecture-for-AI-Native-Enterprise-Systems-IEEE-Software.src.md")
BUILD = ROOT / ".build_ieee.md"
OUT = ROOT / (sys.argv[2] if len(sys.argv) > 2 else SRC.name.replace(".src.md", ".docx"))

# IEEE magazine style, numbered by order of first citation.
# IEEE Software allows a maximum of 15 references; references and the author
# biography are excluded from the 4,200-word limit.
REFS = [
    "Regulation (EU) 2024/1689 of the European Parliament and of the Council of "
    "13 June 2024 laying down harmonised rules on artificial intelligence "
    "(Artificial Intelligence Act), *Official Journal of the European Union*, "
    "L 2024/1689, 2024.",
    "T. Erl, Service-Oriented Architecture: Concepts, Technology, and Design, "
    "Prentice Hall, 2005.",
    "G. Hohpe and B. Woolf, Enterprise Integration Patterns: Designing, Building, "
    "and Deploying Messaging Solutions, Addison-Wesley, 2003.",
    "S. Newman, Building Microservices: Designing Fine-Grained Systems, 2nd ed., "
    "O'Reilly, 2021.",
    "M. Wooldridge, An Introduction to MultiAgent Systems, 2nd ed., Wiley, 2009.",
    'D. Kreuzberger, N. Kühl, and S. Hirschl, "Machine Learning Operations (MLOps): '
    'Overview, Definition, and Architecture," IEEE Access, vol. 11, 2023, '
    "pp. 31866-31879, doi: 10.1109/ACCESS.2023.3262138.",
    'M. Mitchell et al., "Model Cards for Model Reporting," Proc. Conf. Fairness, '
    "Accountability, and Transparency (FAT*), 2019, pp. 220-229, "
    "doi: 10.1145/3287560.3287596.",
    'J. Singh, J. Cobbe, and C. Norval, "Decision Provenance: Harnessing Data Flow '
    'for Accountable Systems," IEEE Access, vol. 7, 2019, pp. 6562-6574, '
    "doi: 10.1109/ACCESS.2018.2887201.",
    'J. Cobbe, M. S. A. Lee, and J. Singh, "Reviewable Automated Decision-Making: '
    'A Framework for Accountable Algorithmic Systems," Proc. 2021 ACM Conf. Fairness, '
    "Accountability, and Transparency (FAccT), 2021, pp. 598-609, "
    "doi: 10.1145/3442188.3445921.",
    'I. Hupont, D. Fernández-Llorca, S. Baldassarri, and E. Gómez, "Use Case Cards: '
    'A Use Case Reporting Framework Inspired by the European AI Act," Ethics and '
    "Information Technology, vol. 26, no. 2, 2024, art. 19, "
    "doi: 10.1007/s10676-024-09757-7.",
    'S. Sterz et al., "On the Quest for Effectiveness in Human Oversight: '
    'Interdisciplinary Perspectives," Proc. 2024 ACM Conf. Fairness, Accountability, '
    "and Transparency (FAccT), 2024, pp. 2495-2507, doi: 10.1145/3630106.3659051.",
    'Y. Liu et al., "Agent Design Pattern Catalogue: A Collection of Architectural '
    'Patterns for Foundation Model Based Agents," J. Systems and Software, vol. 220, '
    "2025, art. 112278, doi: 10.1016/j.jss.2024.112278.",
    'Q. Lu et al., "Responsible AI Pattern Catalogue: A Collection of Best Practices '
    'for AI Governance and Engineering," ACM Computing Surveys, vol. 56, no. 7, 2024, '
    "art. 173, doi: 10.1145/3626234.",
    'Q. Lu et al., "Toward Responsible AI in the Era of Generative AI: A Reference '
    'Architecture for Designing Foundation Model-Based Systems," IEEE Software, '
    "vol. 41, no. 6, 2024, pp. 91-100, doi: 10.1109/MS.2024.3406333.",
    'T. South, S. Marro, T. Hardjono, R. Mahari, C. D. Whitney, D. Greenwood, '
    'A. Chan, and A. Pentland, "Authenticated Delegation and Authorized AI Agents," '
    "arXiv:2501.09674, 2025.",
    'Z. Engin, "Human-AI Governance (HAIG): A Trust-Utility Approach," '
    "J. Responsible Technology, vol. 26, 2026, art. 100167, "
    "doi: 10.1016/j.jrt.2026.100167.",
    'C. L. Wang, T. Singhal, A. Kelkar, and J. Tuo, "MI9: An Integrated Runtime '
    'Governance Framework for Agentic AI," arXiv:2508.03858, 2025 (rev. 2025).',
    'T. Pitkäranta and L. Pitkäranta, "HADA: Human-AI Agent Decision Alignment '
    'Architecture," Communications in Computer and Information Science, Springer, '
    "2026, pp. 78-102, doi: 10.1007/978-3-032-15632-7_5.",
    'O. Romanchuk and R. Bondar, "Semantic Laundering in AI Agent Architectures: '
    'Why Tool Boundaries Do Not Confer Epistemic Warrant," arXiv:2601.08333, 2026.',
    'S. Gilda and S. Gilda, "AI-Assisted Engineering Should Track the Epistemic '
    'Status and Temporal Validity of Architectural Decisions," arXiv:2601.21116, '
    "2026.",
    "Software, Systems and Enterprise—Architecture Description, "
    "ISO/IEC/IEEE 42010:2022, 2022.",
    'K. Tallam, "A Five-Plane Reference Architecture for Runtime Governance of '
    'Production AI Agents," arXiv:2606.12320, 2026.',
    'P. P. Surve, A. Shabtai, and Y. Elovici, "CEDAR-42001: From ISO/IEC 42001 '
    'Conformity to Architecture-Aware, Audit-Visible Assurance Posture for AI '
    'Cyber-Physical Systems," arXiv:2606.21276, 2026.',
    'H. Wei, "Architectural Design Decisions in AI Agent Harnesses," '
    "arXiv:2604.18071, 2026.",
]


def render_references():
    lines = ['::: {custom-style="Bibliography"}', ""]
    for i, entry in enumerate(REFS, start=1):
        lines += [f"{i}\\. {entry}", ""]
    lines.append(":::")
    return "\n".join(lines)


# ---------------------------------------------------------------------------
# page geometry: US Letter, 7.25in text block, two 3.5in columns
# ---------------------------------------------------------------------------
PG = ('<w:pgSz w:w="12240" w:h="15840"/>'
      '<w:pgMar w:top="1080" w:right="900" w:bottom="1440" w:left="900" '
      'w:header="720" w:footer="720" w:gutter="0"/>')


def sect_break(cols):
    """Paragraph whose sectPr closes the preceding section with `cols` columns."""
    return (
        '<w:p><w:pPr>'
        '<w:spacing w:before="0" w:after="0" w:line="20" w:lineRule="exact"/>'
        '<w:rPr><w:sz w:val="2"/></w:rPr>'
        '<w:sectPr><w:type w:val="continuous"/>' + PG +
        f'<w:cols w:num="{cols}" w:space="360" w:equalWidth="1"/>'
        '</w:sectPr></w:pPr></w:p>'
    )


FINAL_SECTPR = (
    '<w:sectPr><w:type w:val="continuous"/>' + PG +
    '<w:cols w:num="2" w:space="360" w:equalWidth="1"/>'
    '<w:docGrid w:linePitch="360"/></w:sectPr>'
)


def expand_section_markers(md):
    for cols in (1, 2):
        md = md.replace(
            f"<!--SECT-{cols}COL-->",
            "```{=openxml}\n" + sect_break(cols) + "\n```")
    return md


# ---------------------------------------------------------------------------
# styles
# ---------------------------------------------------------------------------
def style_xml(sid, name, *, size=None, bold=False, italic=False, align=None,
              indent=None, spacing=None, border=False, shade=None,
              keep=False, font="Times New Roman"):
    p = []
    if keep:  # hold sidebar blocks together rather than splitting mid-box
        p.append('<w:keepNext/><w:keepLines/>')
    if border:
        edge = '<w:{0} w:val="single" w:sz="6" w:space="6" w:color="808080"/>'
        p.append("<w:pBdr>" + "".join(
            edge.format(e) for e in ("top", "left", "bottom", "right")) + "</w:pBdr>")
    if shade:
        p.append(f'<w:shd w:val="clear" w:color="auto" w:fill="{shade}"/>')
    if spacing:
        p.append(f"<w:spacing {spacing}/>")
    if indent:
        p.append(f"<w:ind {indent}/>")
    if align:
        p.append(f'<w:jc w:val="{align}"/>')
    r = [f'<w:rFonts w:ascii="{font}" w:hAnsi="{font}" w:cs="{font}"/>']
    if bold:
        r.append("<w:b/>")
    if italic:
        r.append("<w:i/>")
    if size:
        r.append(f'<w:sz w:val="{size}"/><w:szCs w:val="{size}"/>')
    return (f'<w:style w:type="paragraph" w:customStyle="1" w:styleId="{sid}">'
            f'<w:name w:val="{name}"/>'
            + (f'<w:pPr>{"".join(p)}</w:pPr>' if p else "")
            + f'<w:rPr>{"".join(r)}</w:rPr></w:style>')


CUSTOM_STYLES = "".join([
    style_xml("IEEETitle", "IEEETitle", size="48", align="center",
              spacing='w:before="0" w:after="200" w:line="280" w:lineRule="auto"'),
    style_xml("IEEEAuthor", "IEEEAuthor", size="22", align="center",
              spacing='w:before="0" w:after="320"'),
    style_xml("IEEEAbstract", "IEEEAbstract", size="18", bold=True, align="both",
              spacing='w:before="0" w:after="120"'),
    style_xml("IEEEKeywords", "IEEEKeywords", size="18", bold=True, align="both",
              spacing='w:before="0" w:after="240"'),
    style_xml("ArticleLabel", "ArticleLabel", size="16", bold=True, align="center",
              spacing='w:before="0" w:after="260"'),
    style_xml("CalloutHead", "CalloutHead", size="18", bold=True, align="left",
              keep=True, border=True, shade="EAF1FA",
              spacing='w:before="240" w:after="0"',
              indent='w:left="120" w:right="120"'),
    style_xml("Callout", "Callout", size="18", align="left", shade="EAF1FA",
              keep=True, indent='w:left="220" w:right="120"',
              spacing='w:before="30" w:after="30" w:line="240" w:lineRule="auto"'),
    style_xml("Figure", "Figure", align="center",
              spacing='w:before="120" w:after="60"'),
    style_xml("Caption", "Caption", size="16", align="both",
              spacing='w:before="80" w:after="120"'),
    style_xml("SidebarHead", "SidebarHead", size="18", bold=True, align="left",
              shade="F2F2F2", keep=True, spacing='w:before="240" w:after="0"',
              indent='w:left="120" w:right="120"'),
    style_xml("Sidebar", "Sidebar", size="17", align="both", shade="F2F2F2",
              keep=True,
              indent='w:left="120" w:right="120"',
              spacing='w:before="60" w:after="60" w:line="220" w:lineRule="auto"'),
    style_xml("Bio", "Bio", size="17", align="both",
              spacing='w:before="60" w:after="120" w:line="220" w:lineRule="auto"'),
    style_xml("Bibliography", "Bibliography", size="16", align="both",
              indent='w:left="260" w:hanging="260"',
              spacing='w:before="0" w:after="40" w:line="220" w:lineRule="auto"'),
])

BUILTIN = {
    "Heading1": ("20", True, False, "left", 'w:before="280" w:after="120"', None),
    "Heading2": ("20", False, True, "left", 'w:before="200" w:after="100"', None),
    "FirstParagraph": ("20", False, False, "both", 'w:before="0" w:after="0"',
                       'w:firstLine="0"'),
    "BodyText": ("20", False, False, "both", 'w:before="0" w:after="0"',
                 'w:firstLine="200"'),
    "Compact": ("20", False, False, "both", 'w:before="0" w:after="0"', None),
    "ListParagraph": ("20", False, False, "both", 'w:before="0" w:after="0"', None),
}


def patch_styles(xml):
    xml = re.sub(
        r"(<w:docDefaults>.*?<w:rPrDefault>\s*<w:rPr>)(.*?)(</w:rPr>)",
        lambda m: m.group(1) +
        '<w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" '
        'w:eastAsia="Times New Roman" w:cs="Times New Roman"/>'
        '<w:sz w:val="20"/><w:szCs w:val="20"/>' + m.group(3),
        xml, count=1, flags=re.S)

    for sid, (size, bold, italic, align, spacing, indent) in BUILTIN.items():
        pat = re.compile(r'(<w:style [^>]*w:styleId="%s"[^>]*>)(.*?)(</w:style>)' % sid,
                         re.S)
        m = pat.search(xml)
        if not m:
            continue
        body = m.group(2)
        keep = "<w:keepNext/>" if sid.startswith("Heading") else ""
        ppr = (f'<w:pPr>{keep}<w:spacing {spacing}/>'
               + (f"<w:ind {indent}/>" if indent else "")
               + f'<w:jc w:val="{align}"/></w:pPr>')
        rpr = ('<w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" '
               'w:cs="Times New Roman"/>'
               + ("<w:b/>" if bold else '<w:b w:val="0"/>')
               + ("<w:i/>" if italic else "")
               + f'<w:sz w:val="{size}"/><w:szCs w:val="{size}"/></w:rPr>')
        parts = "".join(x.group(0) for x in
                        (re.search(r"<w:name [^/]*/>", body),
                         re.search(r"<w:basedOn [^/]*/>", body),
                         re.search(r"<w:next [^/]*/>", body)) if x)
        xml = xml[:m.start()] + m.group(1) + parts + ppr + rpr + m.group(3) + xml[m.end():]

    return xml.replace("</w:styles>", CUSTOM_STYLES + "</w:styles>")


# ---------------------------------------------------------------------------
# tables
# ---------------------------------------------------------------------------
BOOKTABS = ('<w:tblBorders>'
            '<w:top w:val="single" w:sz="8" w:space="0" w:color="000000"/>'
            '<w:left w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
            '<w:bottom w:val="single" w:sz="8" w:space="0" w:color="000000"/>'
            '<w:right w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
            '<w:insideH w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
            '<w:insideV w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
            '</w:tblBorders>')
HEADER_RULE = ('<w:tcBorders><w:bottom w:val="single" w:sz="6" w:space="0" '
               'w:color="000000"/></w:tcBorders>')
CELL_PPR = ('<w:ind w:left="0" w:right="0" w:firstLine="0"/><w:jc w:val="left"/>')


def fix_cell_paragraphs(tbl):
    tbl = re.sub(r"<w:ind [^>]*/>", "", tbl)
    tbl = re.sub(r"<w:jc [^>]*/>", "", tbl)

    def one(m):
        body = m.group(2)
        if "<w:pPr>" in body:
            body = body.replace("</w:pPr>", CELL_PPR + "</w:pPr>", 1)
        else:
            body = "<w:pPr>" + CELL_PPR + "</w:pPr>" + body
        return m.group(1) + body + m.group(3)

    return re.sub(r"(<w:p(?: [^>]*)?>)(.*?)(</w:p>)", one, tbl, flags=re.S)


def patch_tables(xml):
    out, pos = [], 0
    for m in re.finditer(r"<w:tbl>.*?</w:tbl>", xml, re.S):
        tbl = re.sub(r"<w:tblBorders>.*?</w:tblBorders>", "", m.group(0), flags=re.S)
        tbl = re.sub(r"(<w:tblPr>)", r"\1" + BOOKTABS, tbl, count=1)
        rows = list(re.finditer(r"<w:tr[ >].*?</w:tr>", tbl, re.S))
        if rows:
            first = rows[0].group(0)
            new = first
            if "<w:trPr>" in new:
                new = new.replace("<w:trPr>", "<w:trPr><w:tblHeader/>", 1)
            else:
                new = re.sub(r"(<w:tr[^>]*>)", r"\1<w:trPr><w:tblHeader/></w:trPr>",
                             new, count=1)
            new = re.sub(r"<w:tcBorders>.*?</w:tcBorders>", "", new, flags=re.S)
            new = new.replace("<w:tcPr>", "<w:tcPr>" + HEADER_RULE)
            new = new.replace("<w:rPr>", "<w:rPr><w:b/>").replace(
                "<w:r><w:t", "<w:r><w:rPr><w:b/></w:rPr><w:t")
            tbl = tbl.replace(first, new, 1)
        tbl = tbl.replace("<w:rPr>", '<w:rPr><w:sz w:val="16"/><w:szCs w:val="16"/>')
        tbl = re.sub(r"(<w:r>)(?!<w:rPr>)",
                     r'\1<w:rPr><w:sz w:val="16"/><w:szCs w:val="16"/></w:rPr>', tbl)
        tbl = fix_cell_paragraphs(tbl)
        out += [xml[pos:m.start()], tbl]
        pos = m.end()
    out.append(xml[pos:])
    return "".join(out)


MARKER_P = re.compile(
    r'<w:p><w:pPr><w:spacing w:before="0" w:after="0" w:line="20" w:lineRule="exact"/>'
    r'<w:rPr><w:sz w:val="2"/></w:rPr>(<w:sectPr>.*?</w:sectPr>)</w:pPr></w:p>', re.S)


def merge_section_breaks(xml):
    """Attach each sectPr to the last paragraph of its section.

    A sectPr sitting alone on an empty paragraph is valid OOXML, but it leaves a
    stray paragraph in the section and LibreOffice promotes the break to a page
    break. Moving it into the preceding paragraph avoids both.
    """
    while True:
        m = MARKER_P.search(xml)
        if not m:
            return xml
        sectpr = m.group(1)
        before = xml[:m.start()]
        k = before.rfind("<w:p>")
        k2 = before.rfind("<w:p ")
        k = max(k, k2)
        if k == -1:
            return xml[:m.start()] + xml[m.end():]
        prev = before[k:]
        if "<w:pPr>" in prev:
            prev = prev.replace("</w:pPr>", sectpr + "</w:pPr>", 1)
        else:
            prev = re.sub(r"(<w:p(?: [^>]*)?>)", r"\1<w:pPr>" + sectpr + "</w:pPr>",
                          prev, count=1)
        xml = before[:k] + prev + xml[m.end():]


def patch_document(xml):
    xml = patch_tables(xml)
    # replace ONLY the final body-level sectPr; the inline continuous ones stay
    i = xml.rfind("<w:sectPr")
    if i != -1:
        j = xml.index("</w:sectPr>", i) + len("</w:sectPr>")
        xml = xml[:i] + FINAL_SECTPR + xml[j:]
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
    md = SRC.read_text(encoding="utf-8")
    md = md.replace("<!--REFERENCES-->", render_references())
    md = expand_section_markers(md)
    BUILD.write_text(md, encoding="utf-8")

    subprocess.run([
        "docker", "run", "--rm", "-v", f"{ROOT}:/data", "pandoc/core",
        f"/data/{BUILD.name}",
        "-f", "markdown+pipe_tables+raw_attribute-auto_identifiers",
        "-t", "docx", "--resource-path=/data",
        "-o", f"/data/{OUT.name}",
    ], check=True)

    patch_docx(OUT)
    BUILD.unlink()
    print(f"wrote {OUT.name}  ({len(REFS)} references)")


if __name__ == "__main__":
    main()
