#!/usr/bin/env python3
"""Build the position paper docx in Springer LNCS format.

  1. resolve [@key] citations against an alphabetically ordered LNCS bibliography
  2. render markdown -> docx with pandoc (dockerised)
  3. patch the docx: LNCS page geometry, Times New Roman styles, booktabs tables

Usage:  python3 build_position_paper.py
"""
import re
import shutil
import subprocess
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
SRC = ROOT / "Position_Paper_v1.0.src.md"
BUILD = ROOT / ".build_position_paper.md"
OUT = ROOT / "Distributed-Reasoning-AI-Native-Hybrid-Enterprise-Systems-Master-v1.0.docx"

# ---------------------------------------------------------------------------
# Bibliography — Springer LNCS style, ordered alphabetically by first author.
# The list order IS the reference numbering.
# ---------------------------------------------------------------------------
BIB = [
    ("amershi-se4ml",
     "Amershi, S., Begel, A., Bird, C., DeLine, R., Gall, H., Kamar, E., Nagappan, N., "
     "Nushi, B., Zimmermann, T.: Software engineering for machine learning: a case study. "
     "In: Proceedings of the 41st International Conference on Software Engineering: Software "
     "Engineering in Practice (ICSE-SEIP), pp. 291–300. IEEE, Montreal (2019)"),
    ("amershi-guidelines",
     "Amershi, S., Weld, D., Vorvoreanu, M., Fourney, A., Nushi, B., Collisson, P., Suh, J., "
     "Iqbal, S., Bennett, P.N., Inkpen, K., Teevan, J., Kikin-Gil, R., Horvitz, E.: Guidelines "
     "for human-AI interaction. In: Proceedings of the 2019 CHI Conference on Human Factors in "
     "Computing Systems, pp. 1–13. ACM, Glasgow (2019)"),
    ("amodei",
     "Amodei, D., Olah, C., Steinhardt, J., Christiano, P., Schulman, J., Mané, D.: Concrete "
     "problems in AI safety. arXiv:1606.06565 (2016)"),
    ("bass",
     "Bass, L., Clements, P., Kazman, R.: Software Architecture in Practice, 4th edn. "
     "Addison-Wesley, Boston (2021)"),
    ("baxter",
     "Baxter, G., Sommerville, I.: Socio-technical systems: from design methods to systems "
     "engineering. Interact. Comput. 23(1), 4–17 (2011)"),
    ("bratman",
     "Bratman, M.E.: Intention, Plans, and Practical Reason. Harvard University Press, "
     "Cambridge (1987)"),
    ("brown",
     "Brown, T., et al.: Language models are few-shot learners. In: Advances in Neural "
     "Information Processing Systems, vol. 33, pp. 1877–1901 (2020)"),
    ("cheng",
     "Cheng, B.H.C., de Lemos, R., Giese, H., Inverardi, P., Magee, J. (eds.): Software "
     "Engineering for Self-Adaptive Systems: A Research Roadmap. LNCS, vol. 5525. Springer, "
     "Heidelberg (2009)"),
    ("clements-views",
     "Clements, P., Bachmann, F., Bass, L., Garlan, D., Ivers, J., Little, R., Merson, P., "
     "Nord, R., Stafford, J.: Documenting Software Architectures: Views and Beyond, 2nd edn. "
     "Addison-Wesley, Boston (2010)"),
    ("doshi-velez",
     "Doshi-Velez, F., Kim, B.: Towards a rigorous science of interpretable machine learning. "
     "arXiv:1702.08608 (2017)"),
    ("dung",
     "Dung, P.M.: On the acceptability of arguments and its fundamental role in nonmonotonic "
     "reasoning, logic programming and n-person games. Artif. Intell. 77(2), 321–357 (1995)"),
    ("erl",
     "Erl, T.: Service-Oriented Architecture: Concepts, Technology, and Design. Prentice Hall "
     "PTR, Upper Saddle River (2005)"),
    ("eu-ai-act",
     "European Parliament and Council: Regulation (EU) 2024/1689 laying down harmonised rules "
     "on artificial intelligence (Artificial Intelligence Act). Official Journal of the European "
     "Union, L 2024/1689 (2024)"),
    ("fielding",
     "Fielding, R.T.: Architectural styles and the design of network-based software "
     "architectures. Ph.D. dissertation, University of California, Irvine (2000)"),
    ("garlan-shaw-intro",
     "Garlan, D., Shaw, M.: An introduction to software architecture. Technical Report "
     "CMU-CS-94-166, Carnegie Mellon University, Pittsburgh (1993)"),
    ("gorton",
     "Gorton, I., Khomh, F., Lenarduzzi, V., Menghi, C., Roman, D.: Software architectures for "
     "AI systems: state of practice and challenges. In: Pelliccione, P., Kazman, R., Weber, I., "
     "Liu, A. (eds.) Software Architecture: Research Roadmaps from the Community, pp. 25–39. "
     "Springer, Cham (2023)"),
    ("gruber",
     "Gruber, T.R.: A translation approach to portable ontology specifications. Knowl. Acquis. "
     "5(2), 199–220 (1993)"),
    ("hevner",
     "Hevner, A.R., March, S.T., Park, J., Ram, S.: Design science in information systems "
     "research. MIS Q. 28(1), 75–105 (2004)"),
    ("hogan",
     "Hogan, A., et al.: Knowledge graphs. ACM Comput. Surv. 54(4), Article 71 (2021)"),
    ("hohpe",
     "Hohpe, G., Woolf, B.: Enterprise Integration Patterns: Designing, Building, and Deploying "
     "Messaging Solutions. Addison-Wesley, Boston (2003)"),
    ("hollan",
     "Hollan, J., Hutchins, E., Kirsh, D.: Distributed cognition: toward a new foundation for "
     "human-computer interaction research. ACM Trans. Comput.-Hum. Interact. 7(2), 174–196 (2000)"),
    ("horvitz",
     "Horvitz, E.: Principles of mixed-initiative user interfaces. In: Proceedings of the SIGCHI "
     "Conference on Human Factors in Computing Systems, pp. 159–166. ACM, Pittsburgh (1999)"),
    ("hutchins",
     "Hutchins, E.: Cognition in the Wild. MIT Press, Cambridge (1995)"),
    ("iso42010",
     "ISO/IEC/IEEE 42010:2022: Software, Systems and Enterprise — Architecture Description, "
     "2nd edn. International Organization for Standardization, Geneva (2022)"),
    ("jennings",
     "Jennings, N.R.: An agent-based approach for building complex software systems. Commun. "
     "ACM 44(4), 35–41 (2001)"),
    ("kazman-atam",
     "Kazman, R., Klein, M., Clements, P.: ATAM: method for architecture evaluation. Technical "
     "Report CMU/SEI-2000-TR-004, Software Engineering Institute, Carnegie Mellon University, "
     "Pittsburgh (2000)"),
    ("kephart",
     "Kephart, J.O., Chess, D.M.: The vision of autonomic computing. Computer 36(1), 41–50 (2003)"),
    ("kreuzberger",
     "Kreuzberger, D., Kühl, N., Hirschl, S.: Machine learning operations (MLOps): overview, "
     "definition, and architecture. IEEE Access 11, 31866–31879 (2023)"),
    ("kruchten",
     "Kruchten, P.: The 4+1 view model of architecture. IEEE Softw. 12(6), 42–50 (1995)"),
    ("lai",
     "Lai, V., Chen, C., Smith-Renner, A., Liao, Q.V., Tan, C.: Towards a science of human-AI "
     "decision making: an overview of design space in empirical human-subject studies. In: "
     "Proceedings of the ACM Conference on Fairness, Accountability, and Transparency (FAccT), "
     "pp. 1369–1385. ACM, Chicago (2023)"),
    ("lankhorst",
     "Lankhorst, M.: Enterprise Architecture at Work: Modelling, Communication and Analysis, "
     "4th edn. Springer, Berlin (2017)"),
    ("lewis-rag",
     "Lewis, P., et al.: Retrieval-augmented generation for knowledge-intensive NLP tasks. In: "
     "Advances in Neural Information Processing Systems, vol. 33, pp. 9459–9474 (2020)"),
    ("liu-agent-patterns",
     "Liu, Y., et al.: Agent design pattern catalogue: a collection of architectural patterns "
     "for foundation model based agents. J. Syst. Softw. 220, 112278 (2025)"),
    ("lu-taxonomy",
     "Lu, Q., Zhu, L., Xu, X., Liu, Y., Xing, Z., Whittle, J.: A taxonomy of foundation model "
     "based systems through the lens of software architecture. In: Proceedings of the IEEE/ACM "
     "3rd International Conference on AI Engineering — Software Engineering for AI (CAIN). "
     "ACM, Lisbon (2024)"),
    ("miller",
     "Miller, T.: Explanation in artificial intelligence: insights from the social sciences. "
     "Artif. Intell. 267, 1–38 (2019)"),
    ("mitchell-cards",
     "Mitchell, M., Wu, S., Zaldivar, A., Barnes, P., Vasserman, L., Hutchinson, B., Spitzer, "
     "E., Raji, I.D., Gebru, T.: Model cards for model reporting. In: Proceedings of the "
     "Conference on Fairness, Accountability, and Transparency (FAT*), pp. 220–229. ACM, "
     "Atlanta (2019)"),
    ("nahar",
     "Nahar, N., Zhou, S., Lewis, G., Kästner, C.: Collaboration challenges in building "
     "ML-enabled systems: communication, documentation, engineering, and process. In: "
     "Proceedings of the 44th International Conference on Software Engineering (ICSE), "
     "pp. 413–425. ACM, Pittsburgh (2022)"),
    ("nist-airmf",
     "National Institute of Standards and Technology: Artificial Intelligence Risk Management "
     "Framework (AI RMF 1.0). NIST AI 100-1, Gaithersburg (2023)"),
    ("newman",
     "Newman, S.: Building Microservices: Designing Fine-Grained Systems, 2nd edn. O'Reilly "
     "Media, Sebastopol (2021)"),
    ("parnas",
     "Parnas, D.L.: On the criteria to be used in decomposing systems into modules. Commun. ACM "
     "15(12), 1053–1058 (1972)"),
    ("peffers",
     "Peffers, K., Tuunanen, T., Rothenberger, M., Chatterjee, S.: A design science research "
     "methodology for information systems research. J. Manag. Inf. Syst. 24(3), 45–77 (2007)"),
    ("perry-wolf",
     "Perry, D.E., Wolf, A.L.: Foundations for the study of software architecture. ACM SIGSOFT "
     "Softw. Eng. Notes 17(4), 40–52 (1992)"),
    ("rao-georgeff",
     "Rao, A.S., Georgeff, M.P.: BDI agents: from theory to practice. In: Proceedings of the "
     "First International Conference on Multi-Agent Systems (ICMAS), pp. 312–319. AAAI Press, "
     "San Francisco (1995)"),
    ("runeson",
     "Runeson, P., Höst, M.: Guidelines for conducting and reporting case study research in "
     "software engineering. Empir. Softw. Eng. 14(2), 131–164 (2009)"),
    ("sculley",
     "Sculley, D., et al.: Hidden technical debt in machine learning systems. In: Advances in "
     "Neural Information Processing Systems, vol. 28 (2015)"),
    ("serban",
     "Serban, A., Visser, J.: An empirical study of software architecture for machine learning. "
     "arXiv:2105.12422 (2021)"),
    ("shaw-garlan",
     "Shaw, M., Garlan, D.: Software Architecture: Perspectives on an Emerging Discipline. "
     "Prentice Hall, Upper Saddle River (1996)"),
    ("shneiderman",
     "Shneiderman, B.: Human-centered artificial intelligence: reliable, safe and trustworthy. "
     "Int. J. Hum.-Comput. Interact. 36(6), 495–504 (2020)"),
    ("vaswani",
     "Vaswani, A., et al.: Attention is all you need. In: Advances in Neural Information "
     "Processing Systems, vol. 30, pp. 5998–6008 (2017)"),
    ("wang-llm-agents",
     "Wang, L., et al.: A survey on large language model based autonomous agents. Front. Comput. "
     "Sci. 18(6), 186345 (2024)"),
    ("wei-cot",
     "Wei, J., et al.: Chain-of-thought prompting elicits reasoning in large language models. "
     "In: Advances in Neural Information Processing Systems, vol. 35 (2022)"),
    ("weyns",
     "Weyns, D.: An Introduction to Self-Adaptive Systems: A Contemporary Software Engineering "
     "Perspective. Wiley-IEEE Press, Hoboken (2020)"),
    ("wooldridge",
     "Wooldridge, M.: An Introduction to MultiAgent Systems, 2nd edn. Wiley, Chichester (2009)"),
    ("yao-react",
     "Yao, S., Zhao, J., Yu, D., Du, N., Shafran, I., Narasimhan, K., Cao, Y.: ReAct: "
     "synergizing reasoning and acting in language models. In: Proceedings of the International "
     "Conference on Learning Representations (ICLR) (2023)"),
    ("yin",
     "Yin, R.K.: Case Study Research and Applications: Design and Methods, 6th edn. SAGE, "
     "Thousand Oaks (2018)"),
    ("zachman",
     "Zachman, J.A.: A framework for information systems architecture. IBM Syst. J. 26(3), "
     "276–292 (1987)"),
]
NUM = {key: i + 1 for i, (key, _) in enumerate(BIB)}


def format_citation(keys):
    nums = sorted(NUM[k] for k in keys)
    parts, i = [], 0
    while i < len(nums):
        j = i
        while j + 1 < len(nums) and nums[j + 1] == nums[j] + 1:
            j += 1
        if j - i >= 2:
            parts.append(f"{nums[i]}–{nums[j]}")
        else:
            parts.extend(str(n) for n in nums[i:j + 1])
        i = j + 1
    return "[" + ", ".join(parts) + "]"


def resolve_citations(text):
    unknown = set()

    def repl(m):
        keys = [k.strip().lstrip("@") for k in m.group(1).split(";")]
        for k in keys:
            if k not in NUM:
                unknown.add(k)
        return format_citation([k for k in keys if k in NUM])

    text = re.sub(r"\[((?:@[A-Za-z0-9\-]+;?\s*)+)\]", repl, text)
    if unknown:
        raise SystemExit(f"unknown citation keys: {sorted(unknown)}")
    # LNCS convention: the citation sits inside the sentence, before the full stop.
    text = re.sub(r"\.\s+(\[[0-9,–\s]+\])(?=\s*$)", r" \1.", text, flags=re.M)
    return text


def render_references():
    lines = ["::: {custom-style=\"Bibliography\"}", ""]
    for i, (_, entry) in enumerate(BIB, start=1):
        lines.append(f"{i}\\. {entry}")
        lines.append("")
    lines.append(":::")
    return "\n".join(lines)


# ---------------------------------------------------------------------------
# docx patching
# ---------------------------------------------------------------------------
W = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"


def style_xml(sid, name, based, *, size=None, bold=False, italic=False, align=None,
              indent=None, spacing=None, keep_next=False, border=False,
              font="Times New Roman"):
    ppr = []
    if based:
        ppr.append(f'<w:basedOn w:val="{based}"/>')
    p = []
    if keep_next:
        p.append('<w:keepNext/>')
    if border:
        # pBdr must precede spacing/ind/jc in the pPr element order
        edge = '<w:{0} w:val="single" w:sz="4" w:space="6" w:color="A6A6A6"/>'
        p.append("<w:pBdr>" + "".join(
            edge.format(e) for e in ("top", "bottom")) + "</w:pBdr>")
    if spacing:
        p.append(f'<w:spacing {spacing}/>')
    if indent:
        p.append(f'<w:ind {indent}/>')
    if align:
        p.append(f'<w:jc w:val="{align}"/>')
    rpr = [f'<w:rFonts w:ascii="{font}" w:hAnsi="{font}" w:cs="{font}"/>']
    if bold:
        rpr.append('<w:b/>')
    if italic:
        rpr.append('<w:i/>')
    if size:
        rpr.append(f'<w:sz w:val="{size}"/><w:szCs w:val="{size}"/>')
    return (
        f'<w:style w:type="paragraph" w:customStyle="1" w:styleId="{sid}">'
        f'<w:name w:val="{name}"/>' + "".join(ppr) +
        (f'<w:pPr>{"".join(p)}</w:pPr>' if p else "") +
        f'<w:rPr>{"".join(rpr)}</w:rPr></w:style>'
    )


CUSTOM_STYLES = "".join([
    style_xml("PaperTitle", "PaperTitle", None, size="28", bold=True, align="center",
              spacing='w:before="0" w:after="240" w:line="300" w:lineRule="auto"'),
    style_xml("PaperAuthor", "PaperAuthor", None, size="24", align="center",
              spacing='w:before="120" w:after="120"'),
    style_xml("PaperAffiliation", "PaperAffiliation", None, size="18", align="center",
              spacing='w:before="0" w:after="60"'),
    style_xml("PaperEmail", "PaperEmail", None, size="18", align="center",
              font="Courier New", spacing='w:before="0" w:after="240"'),
    style_xml("MasterNote", "MasterNote", None, size="16", align="both",
              indent='w:left="480" w:right="480"',
              spacing='w:before="160" w:after="200" w:line="220" w:lineRule="auto"',
              border=True),
    style_xml("Abstract", "Abstract", None, size="18", align="both",
              indent='w:left="340" w:right="340"',
              spacing='w:before="120" w:after="120" w:line="240" w:lineRule="auto"'),
    style_xml("Figure", "Figure", None, align="center",
              spacing='w:before="180" w:after="60"'),
    style_xml("Caption", "Caption", None, size="18", align="both",
              spacing='w:before="60" w:after="180"'),
    style_xml("Bibliography", "Bibliography", None, size="18", align="both",
              indent='w:left="340" w:hanging="340"',
              spacing='w:before="0" w:after="40" w:line="240" w:lineRule="auto"'),
])

# name -> (size half-points, bold, italic, align, spacing, indent)
BUILTIN = {
    "Heading1": ("24", True, False, "left", 'w:before="360" w:after="180"', None),
    "Heading2": ("20", True, False, "left", 'w:before="280" w:after="140"', None),
    "Heading3": ("20", False, True, "left", 'w:before="240" w:after="120"', None),
    "FirstParagraph": ("20", False, False, "both", 'w:before="0" w:after="0"',
                       'w:firstLine="0"'),
    "BodyText": ("20", False, False, "both", 'w:before="0" w:after="0"',
                 'w:firstLine="240"'),
    "Compact": ("20", False, False, "both", 'w:before="0" w:after="0"', None),
    "ListParagraph": ("20", False, False, "both", 'w:before="0" w:after="0"', None),
    "TableCaption": ("18", False, False, "center", 'w:before="120" w:after="60"', None),
    "ImageCaption": ("18", False, False, "center", 'w:before="60" w:after="180"', None),
}


def patch_styles(xml):
    # global defaults: Times New Roman 10pt, single spacing
    xml = re.sub(
        r'(<w:docDefaults>.*?<w:rPrDefault>\s*<w:rPr>)(.*?)(</w:rPr>)',
        lambda m: m.group(1) +
        '<w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" '
        'w:eastAsia="Times New Roman" w:cs="Times New Roman"/>'
        '<w:sz w:val="20"/><w:szCs w:val="20"/>' + m.group(3),
        xml, count=1, flags=re.S)

    for sid, (size, bold, italic, align, spacing, indent) in BUILTIN.items():
        pat = re.compile(
            r'(<w:style [^>]*w:styleId="%s"[^>]*>)(.*?)(</w:style>)' % sid, re.S)
        m = pat.search(xml)
        if not m:
            continue
        body = m.group(2)
        name = re.search(r'<w:name [^/]*/>', body)
        based = re.search(r'<w:basedOn [^/]*/>', body)
        nxt = re.search(r'<w:next [^/]*/>', body)
        keep = "<w:keepNext/>" if sid.startswith("Heading") else ""
        ppr = f'<w:pPr>{keep}<w:spacing {spacing}/>' + \
              (f'<w:ind {indent}/>' if indent else "") + \
              f'<w:jc w:val="{align}"/></w:pPr>'
        rpr = ('<w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" '
               'w:cs="Times New Roman"/>' +
               ("<w:b/>" if bold else "<w:b w:val=\"0\"/>") +
               ("<w:i/>" if italic else "") +
               f'<w:sz w:val="{size}"/><w:szCs w:val="{size}"/></w:rPr>')
        new = (m.group(1) + (name.group(0) if name else "") +
               (based.group(0) if based else "") + (nxt.group(0) if nxt else "") +
               ppr + rpr + m.group(3))
        xml = xml[:m.start()] + new + xml[m.end():]

    xml = xml.replace("</w:styles>", CUSTOM_STYLES + "</w:styles>")
    return xml


BOOKTABS = (
    '<w:tblBorders>'
    '<w:top w:val="single" w:sz="8" w:space="0" w:color="000000"/>'
    '<w:left w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
    '<w:bottom w:val="single" w:sz="8" w:space="0" w:color="000000"/>'
    '<w:right w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
    '<w:insideH w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
    '<w:insideV w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
    '</w:tblBorders>'
)
HEADER_RULE = (
    '<w:tcBorders><w:bottom w:val="single" w:sz="6" w:space="0" w:color="000000"/>'
    '</w:tcBorders>'
)


CELL_PPR = '<w:ind w:left="0" w:right="0" w:firstLine="0"/><w:jc w:val="left"/>'


def fix_cell_paragraphs(tbl):
    """Table cells: no first-line indent, left aligned rather than justified."""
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
    """Booktabs rules, 9pt cell text, header row repeat."""
    out, pos = [], 0
    for m in re.finditer(r"<w:tbl>.*?</w:tbl>", xml, re.S):
        tbl = m.group(0)
        # replace any existing borders in tblPr
        tbl = re.sub(r"<w:tblBorders>.*?</w:tblBorders>", "", tbl, flags=re.S)
        tbl = re.sub(r"(<w:tblPr>)", r"\1" + BOOKTABS, tbl, count=1)
        # first row: header rule + repeat across pages + bold
        rows = list(re.finditer(r"<w:tr[ >].*?</w:tr>", tbl, re.S))
        if rows:
            first = rows[0].group(0)
            new_first = first
            if "<w:trPr>" in new_first:
                new_first = new_first.replace("<w:trPr>", "<w:trPr><w:tblHeader/>", 1)
            else:
                new_first = re.sub(r"(<w:tr[^>]*>)", r"\1<w:trPr><w:tblHeader/></w:trPr>",
                                   new_first, count=1)
            new_first = re.sub(r"<w:tcBorders>.*?</w:tcBorders>", "", new_first, flags=re.S)
            new_first = new_first.replace("<w:tcPr>", "<w:tcPr>" + HEADER_RULE)
            new_first = new_first.replace(
                "<w:rPr>", "<w:rPr><w:b/>").replace(
                "<w:r><w:t", "<w:r><w:rPr><w:b/></w:rPr><w:t")
            tbl = tbl.replace(first, new_first, 1)
        # 9pt inside tables
        tbl = tbl.replace("<w:rPr>", '<w:rPr><w:sz w:val="18"/><w:szCs w:val="18"/>')
        tbl = re.sub(r"(<w:r>)(?!<w:rPr>)",
                     r'\1<w:rPr><w:sz w:val="18"/><w:szCs w:val="18"/></w:rPr>', tbl)
        tbl = fix_cell_paragraphs(tbl)
        out.append(xml[pos:m.start()])
        out.append(tbl)
        pos = m.end()
    out.append(xml[pos:])
    return "".join(out)


# Standing footer, so the master is never mistaken for a submission copy
FOOTER_LINES = [
    "Master Research Version v1.0",
    "Not for submission",
    "Derived publication versions only",
]
FOOTER_RID = "rIdMasterFooter"
FOOTER_PART = "word/footer1.xml"


def footer_xml():
    para = (
        '<w:p><w:pPr><w:jc w:val="center"/>'
        '<w:spacing w:before="0" w:after="0" w:line="200" w:lineRule="auto"/>'
        '</w:pPr><w:r><w:rPr>'
        '<w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman"/>'
        '<w:sz w:val="14"/><w:szCs w:val="14"/><w:color w:val="808080"/>'
        '</w:rPr><w:t xml:space="preserve">{}</w:t></w:r></w:p>'
    )
    return (
        '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>\n'
        '<w:ftr xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">'
        + "".join(para.format(line) for line in FOOTER_LINES) +
        '</w:ftr>'
    )


# A4 with LNCS text block (12.2 cm wide). Reference elements come first in sectPr.
SECTPR = (
    '<w:sectPr>'
    f'<w:footerReference w:type="default" r:id="{FOOTER_RID}"/>'
    '<w:pgSz w:w="11906" w:h="16838"/>'
    '<w:pgMar w:top="2722" w:right="2495" w:bottom="2722" w:left="2495" '
    'w:header="708" w:footer="708" w:gutter="0"/>'
    '<w:cols w:space="708"/><w:docGrid w:linePitch="360"/>'
    '</w:sectPr>'
)


def patch_document(xml):
    xml = patch_tables(xml)
    xml = re.sub(r"<w:sectPr[ >].*?</w:sectPr>", SECTPR, xml, flags=re.S)
    return xml


def patch_rels(xml):
    rel = (f'<Relationship Id="{FOOTER_RID}" Type="http://schemas.openxmlformats.org/'
           f'officeDocument/2006/relationships/footer" Target="footer1.xml"/>')
    return xml.replace("</Relationships>", rel + "</Relationships>")


def patch_content_types(xml):
    override = ('<Override PartName="/word/footer1.xml" ContentType="application/'
                'vnd.openxmlformats-officedocument.wordprocessingml.footer+xml"/>')
    return xml.replace("</Types>", override + "</Types>")


def patch_docx(path):
    tmp = path.with_suffix(".patched.docx")
    with zipfile.ZipFile(path) as zin, zipfile.ZipFile(
            tmp, "w", zipfile.ZIP_DEFLATED) as zout:
        names = set(zin.namelist())
        if FOOTER_PART in names:
            raise SystemExit(f"{FOOTER_PART} already exists; pick another part name")
        for item in zin.infolist():
            data = zin.read(item.filename)
            if item.filename == "word/styles.xml":
                data = patch_styles(data.decode("utf-8")).encode("utf-8")
            elif item.filename == "word/document.xml":
                data = patch_document(data.decode("utf-8")).encode("utf-8")
            elif item.filename == "word/_rels/document.xml.rels":
                data = patch_rels(data.decode("utf-8")).encode("utf-8")
            elif item.filename == "[Content_Types].xml":
                data = patch_content_types(data.decode("utf-8")).encode("utf-8")
            zout.writestr(item, data)
        zout.writestr(FOOTER_PART, footer_xml())
    shutil.move(tmp, path)


def main():
    text = SRC.read_text(encoding="utf-8")
    text = resolve_citations(text)
    text = text.replace("<!--REFERENCES-->", render_references())
    BUILD.write_text(text, encoding="utf-8")

    subprocess.run([
        "docker", "run", "--rm", "-v", f"{ROOT}:/data", "pandoc/core",
        f"/data/{BUILD.name}",
        "-f", "markdown+pipe_tables-auto_identifiers",
        "-t", "docx", "--resource-path=/data",
        "-o", f"/data/{OUT.name}",
    ], check=True)

    patch_docx(OUT)
    BUILD.unlink()
    print(f"wrote {OUT.name}  ({len(BIB)} references)")


if __name__ == "__main__":
    main()
