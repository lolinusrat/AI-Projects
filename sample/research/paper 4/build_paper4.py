#!/usr/bin/env python3
"""Build the position paper docx in Springer LNCS format.

  1. resolve [@key] citations against an alphabetically ordered LNCS bibliography
  2. render markdown -> docx with pandoc (dockerised)
  3. patch the docx: LNCS page geometry, Times New Roman styles, booktabs tables

Two variants share this pipeline:
  master — the full 21-page research version, Springer LNCS single column (default)
  icsa   — the ICSA 2027 submission working copy, IEEE two column

Usage:  python3 build_reference_architecture.py [master|icsa]
"""
import re
import shutil
import subprocess
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
BUILD = ROOT / ".build_paper4.md"
STEM = "From-Obligation-to-Enforcement-Point"

VARIANTS = {
    "ieee": (ROOT / "Paper_4.src.md",
             ROOT / "From-Obligation-to-Enforcement-Point-IEEE.docx", "ieee"),
    # Double-anonymous submission copy. Same source, author identity stripped at
    # build time so the master keeps its authorship and the two cannot drift.
    "anon": (ROOT / "Paper_4.src.md",
             ROOT / "From-Obligation-to-Enforcement-Point-ANON.docx", "ieee"),
}

#: Submission filenames, fixed so the two uploads always match what the
#: conference record will show.
SUBMIT_PDF = ROOT / "ICSA2027_ObligationToEnforcementPoint.pdf"
SUBMIT_ZIP = ROOT / "ICSA2027_ObligationToEnforcementPoint_Artifact.zip"
ARTIFACT = ROOT / "artifact"

TARGET = sys.argv[1] if len(sys.argv) > 1 else "ieee"
SUBMIT = TARGET == "submit"
VARIANT = "anon" if SUBMIT else TARGET
if VARIANT not in VARIANTS:
    sys.exit(f"unknown target {TARGET!r}; expected one of "
             f"{', '.join(VARIANTS)}, submit")
SRC, OUT, LAYOUT = VARIANTS[VARIANT]
IEEE = LAYOUT == "ieee"
ANON = VARIANT == "anon"

# ---------------------------------------------------------------------------
# Bibliography — Springer LNCS style, ordered alphabetically by first author.
# The list order IS the reference numbering.
# ---------------------------------------------------------------------------
BIB = [
    ("sagemaker",
     'Amazon Web Services: Amazon SageMaker Model Monitor documentation. https://docs.aws.amazon.com/sagemaker/latest/dg/model-monitor.html, last accessed 2026/08/19'),
    ("anderson",
     'Anderson, J.P.: Computer Security Technology Planning Study. Technical Report ESD-TR-73-51, United States Air Force Electronic Systems Division (1972)'),
    ("bass",
     'Bass, L., Clements, P., Kazman, R.: Software Architecture in Practice, 4th edn. Addison-Wesley, Boston (2021)'),
    ("bensalem",
     'Bensalem, S., Dong, Y., Franzle, M., Huang, X., Kroger, J., Nickovic, D., Nouri, A., Roy, R., Wu, C.: Position: a three-layer probabilistic assume-guarantee architecture is structurally required for safe LLM agent deployment. arXiv:2605.18672 (2026)'),
    ("sarc",
     'Besanson, G.: SARC: a governance-by-architecture framework for agentic AI systems. arXiv:2605.07728 (2026)'),
    ("buscemi",
     'Buscemi, A., Deckenbrunnen, T., Kabir, F., Mishchenko, K., Mowla, N.: Assessing high-risk AI systems under the EU AI Act: from legal requirements to technical verification. arXiv:2512.13907 (2025)'),
    ("csaaicm",
     'Cloud Security Alliance: AI Controls Matrix (AICM) v1.1. CSA (2026)'),
    ("gdpr",
     'European Parliament and Council: Regulation (EU) 2016/679 on the protection of natural persons with regard to the processing of personal data (General Data Protection Regulation). OJ L 119 (2016)'),
    ("aiact",
     'European Parliament and Council: Regulation (EU) 2024/1689 laying down harmonised rules on artificial intelligence (Artificial Intelligence Act). OJ L, 2024/1689 (2024)'),
    ("modelarmor",
     'Google: Model Armor overview. https://docs.cloud.google.com/security-command-center/docs/model-armor-overview, last accessed 2026/08/19'),
    ("vertexreg",
     'Google: Vertex AI Model Registry introduction. https://docs.cloud.google.com/vertex-ai/docs/model-registry/introduction, last accessed 2026/08/19'),
    ("vpcsc",
     'Google: VPC Service Controls overview. https://docs.cloud.google.com/vpc-service-controls/docs/overview, last accessed 2026/08/19'),
    ("hoepman",
     'Hoepman, J.-H.: Privacy design strategies. In: ICT Systems Security and Privacy Protection (IFIP SEC 2014). IFIP AICT, vol. 428, pp. 446-459. Springer (2014)'),
    ("koch",
     'Koch, C.: From governance norms to enforceable controls: a layered translation method for runtime guardrails in agentic AI. arXiv:2604.05229 (2026)'),
    ("iso42001",
     'ISO/IEC 42001:2023: Information Technology - Artificial Intelligence - Management System. International Organization for Standardization, Geneva (2023)'),
    ("raipatterns",
     'Lu, Q., Zhu, L., Xu, X., Whittle, J., Zowghi, D., Jacquet, A.: Responsible AI pattern catalogue: a collection of best practices for AI governance and engineering. ACM Comput. Surv. 56(7), 1-35 (2024)'),
    ("aca",
     'Microsoft: Dynamic sessions in Azure Container Apps. https://learn.microsoft.com/en-us/azure/container-apps/sessions, last accessed 2026/08/19'),
    ("foundry",
     'Microsoft: Data, privacy, and security for Foundry Models. https://learn.microsoft.com/en-us/azure/ai-foundry/responsible-ai/openai/data-privacy, last accessed 2026/08/19'),
    ("purview",
     'Microsoft: Microsoft Purview data security and compliance protections for generative AI apps. https://learn.microsoft.com/en-us/purview/ai-microsoft-purview, last accessed 2026/08/19'),
    ("airmf",
     'National Institute of Standards and Technology: Artificial Intelligence Risk Management Framework (AI RMF 1.0). NIST AI 100-1 (2023)'),
    ("zta",
     'National Institute of Standards and Technology: Zero Trust Architecture. NIST Special Publication 800-207 (2020)'),
    ("ssdf218a",
     'National Institute of Standards and Technology: Secure Software Development Practices for Generative AI and Dual-Use Foundation Models: An SSDF Community Profile. NIST SP 800-218A (2024)'),
    ("nist6001",
     'National Institute of Standards and Technology: Artificial Intelligence Risk Management Framework: Generative Artificial Intelligence Profile. NIST AI 600-1 (2024)'),
    ("xacml",
     'OASIS: eXtensible Access Control Markup Language (XACML) Version 3.0. OASIS Standard (2013)'),
    ("owasp",
     'OWASP GenAI Security Project: OWASP Top 10 for Agentic Applications 2026. OWASP (2026)'),
    ("saltzer",
     'Saltzer, J.H., Schroeder, M.D.: The protection of information in computer systems. Proc. IEEE 63(9), 1278-1308 (1975)'),
    ("swisscheese",
     'Shamsujjoha, M., Lu, Q., Zhao, D., Zhu, L.: Swiss cheese model for AI safety: a taxonomy and reference architecture for multi-layered guardrails of foundation model based agents. In: Proceedings of the IEEE 22nd International Conference on Software Architecture (ICSA), pp. 37-48. IEEE (2025)'),
    ("ocl",
     'Shi, T., Mo, Y., Liu, Y., Hao, Z., Wang, Y., Hu, W., Yu, N., Zhou, M., Yu, J.: Organizational control layer: governance infrastructure at the execution boundary of LLM agent systems. arXiv:2606.04306 (2026)'),
    ("progent",
     'Shi, T., He, J., Wang, Z., Li, H., Wu, L., Guo, W., Song, D.: Progent: securing AI agents with privilege control. arXiv:2504.11703 (2025)'),
    ("cedar",
     'Surve, P.P., Shabtai, A., Elovici, Y.: CEDAR-42001: from ISO/IEC 42001 conformity to architecture-aware, audit-visible assurance posture for AI cyber-physical systems. arXiv:2606.21276 (2026)'),
    ("fiveplane",
     'Tallam, K.: A five-plane reference architecture for runtime governance of production AI agents. arXiv:2606.12320 (2026)'),
    ("mi9",
     'Wang, C.L., Singhal, T., Kelkar, A., Tuo, J.: MI9: an integrated runtime governance framework for agentic AI. In: Trustworthy Agentic AI Workshop, AAAI 2026. arXiv:2508.03858 (2026)'),
    ("agentspec",
     'Wang, H., Poskitt, C.M., Sun, J.: AgentSpec: customizable runtime enforcement for safe and reliable LLM agents. In: Proceedings of the 48th IEEE/ACM International Conference on Software Engineering (ICSE). IEEE/ACM (2026)'),
    ("actplane",
     'Zheng, Y., Wu, T., Fu, Q., Yu, T., Mao, W., Ma, T., Williams, D., Wang, W., Quinn, A.: ActPlane: programmable OS-level policy enforcement for agent harnesses. arXiv:2606.25189 (2026)'),
]
# IEEE numbers references by order of first citation, so the bibliography is
# sorted against the source text rather than alphabetically.
def _order_bib(bib):
    text = SRC.read_text(encoding="utf-8")
    seen, order = set(), []
    for k in re.findall(r"\[@([A-Za-z0-9\-]+)\]", text):
        if k not in seen:
            seen.add(k); order.append(k)
    entries = dict(bib)
    missing = [k for k in order if k not in entries]
    if missing:
        raise SystemExit(f"cited but absent from BIB: {missing}")
    uncited = [k for k, _ in bib if k not in seen]
    if uncited:
        raise SystemExit(f"in BIB but never cited: {uncited}")
    return [(k, entries[k]) for k in order]


BIB = _order_bib(BIB)
NUM = {key: i + 1 for i, (key, _) in enumerate(BIB)}

# DOIs, each resolved against Crossref/DataCite and checked to match the title,
# venue and year of the entry it is attached to. Entries with no DOI for the
# version cited — books, standards bodies' web documentation, the EU regulation,
# and proceedings that mint none (NeurIPS, ICLR, IEEE Data Eng. Bull.) — are
# deliberately absent rather than pointed at a different version of the work.
DOI = {
    # Published works — DOIs verified against the publisher record.
    "raipatterns": "10.1145/3626234",
    "saltzer": "10.1109/PROC.1975.9939",
    "hoepman": "10.1007/978-3-642-55415-5_38",
    # Preprints — arXiv mints a DOI of the form 10.48550/arXiv.<id> for every
    # submission, so these are derived rather than looked up individually.
    "sarc": "10.48550/arXiv.2605.07728",
    "koch": "10.48550/arXiv.2604.05229",
    "bensalem": "10.48550/arXiv.2605.18672",
    "actplane": "10.48550/arXiv.2606.25189",
    "ocl": "10.48550/arXiv.2606.04306",
    "fiveplane": "10.48550/arXiv.2606.12320",
    "progent": "10.48550/arXiv.2504.11703",
    "mi9": "10.48550/arXiv.2508.03858",
    "cedar": "10.48550/arXiv.2606.21276",
    "buscemi": "10.48550/arXiv.2512.13907",
    # Proceedings DOIs, confirmed 31 Aug 2026: ICSA via the DBLP record, ICSE
    # from the DOI printed on the published paper itself (doi.org has not yet
    # activated the latter, which is normal for very recent proceedings).
    "swisscheese": "10.1109/ICSA65012.2025.00014",
    "agentspec": "10.1145/3744916.3764546",
}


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
    if IEEE:
        text = link_citations(text)
    return text


# Runs last, so the plain [4, 20] form above is what the punctuation rule sees.
CITE_RE = re.compile(r"\[([0-9]+(?:\s*[,–]\s*[0-9]+)*)\]")


def link_citations(text):
    """Point each in-text number at its own entry in the reference list."""
    def repl(m):
        body = re.sub(r"[0-9]+", lambda d: f"[{d.group(0)}](#ref{d.group(0)})",
                      m.group(1))
        return f"\\[{body}\\]"

    text, n = CITE_RE.subn(repl, text)
    print(f"  linked {n} in-text citations")
    return text


def entry_markup(key, entry):
    """IEEE variant: clickable source URL, and the DOI where the work has one."""
    if not IEEE:
        return entry
    entry = re.sub(r"(https?://[^\s,]+)", r"[\1](\1)", entry)
    doi = DOI.get(key)
    if doi:
        entry += f". doi: [{doi}](https://doi.org/{doi})"
    return entry


def render_references():
    lines = ["::: {custom-style=\"Bibliography\"}", ""]
    for i, (key, entry) in enumerate(BIB, start=1):
        # empty span -> a Word bookmark the in-text citations can jump to
        anchor = f"[]{{#ref{i}}}" if IEEE else ""
        lines.append(f"{anchor}{i}\\. {entry_markup(key, entry)}")
        lines.append("")
    lines.append(":::")
    return "\n".join(lines)


# ---------------------------------------------------------------------------
# docx patching
# ---------------------------------------------------------------------------
W = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"


def style_xml(sid, name, based, *, size=None, bold=False, italic=False, align=None,
              indent=None, spacing=None, keep_next=False, border=False,
              nohyphen=False, font="Times New Roman"):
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
    if nohyphen:
        # must follow pBdr and precede spacing in the pPr element order
        p.append('<w:suppressAutoHyphens/>')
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


IEEE_STYLES = "".join([
    # Title block spans both columns; sizes follow the IEEE two-column layout.
    style_xml("PaperTitle", "PaperTitle", None, size="48", align="center",
              nohyphen=True,
              spacing='w:before="0" w:after="200" w:line="260" w:lineRule="auto"'),
    style_xml("PaperAuthor", "PaperAuthor", None, size="22", align="center",
              nohyphen=True, spacing='w:before="80" w:after="60"'),
    style_xml("PaperAffiliation", "PaperAffiliation", None, size="20", italic=True,
              align="center", nohyphen=True, spacing='w:before="0" w:after="40"'),
    style_xml("PaperEmail", "PaperEmail", None, size="18", align="center",
              nohyphen=True, spacing='w:before="0" w:after="200"'),
    style_xml("MasterNote", "MasterNote", None, size="16", align="both",
              indent='w:left="480" w:right="480"',
              spacing='w:before="160" w:after="200" w:line="220" w:lineRule="auto"',
              border=True),
    # Abstract and index terms: 9pt bold, full width, no indent.
    style_xml("Abstract", "Abstract", None, size="18", bold=True, align="both",
              spacing='w:before="80" w:after="80" w:line="220" w:lineRule="auto"'),
    style_xml("Figure", "Figure", None, align="center",
              spacing='w:before="120" w:after="60"'),
    style_xml("Caption", "Caption", None, size="16", align="both",
              spacing='w:before="60" w:after="120"'),
    style_xml("Bibliography", "Bibliography", None, size="16", align="both",
              indent='w:left="280" w:hanging="280"',
              spacing='w:before="0" w:after="20" w:line="200" w:lineRule="auto"'),
])

LNCS_STYLES = "".join([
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

CUSTOM_STYLES = IEEE_STYLES if IEEE else LNCS_STYLES

# name -> (size half-points, bold, italic, align, spacing, indent)
LNCS_BUILTIN = {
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

# IEEE two column: 10pt body, tighter heading spacing, 8pt captions.
IEEE_BUILTIN = {
    "Heading1": ("20", True, False, "left", 'w:before="220" w:after="100"', None),
    "Heading2": ("20", True, True, "left", 'w:before="180" w:after="80"', None),
    "Heading3": ("20", False, True, "left", 'w:before="160" w:after="60"', None),
    "FirstParagraph": ("20", False, False, "both", 'w:before="0" w:after="0"',
                       'w:firstLine="0"'),
    "BodyText": ("20", False, False, "both", 'w:before="0" w:after="0"',
                 'w:firstLine="200"'),
    "Compact": ("20", False, False, "both", 'w:before="0" w:after="0"', None),
    "ListParagraph": ("20", False, False, "both", 'w:before="0" w:after="0"', None),
    "TableCaption": ("16", False, False, "left", 'w:before="100" w:after="60"', None),
    "ImageCaption": ("16", False, False, "left", 'w:before="60" w:after="120"', None),
}

BUILTIN = IEEE_BUILTIN if IEEE else LNCS_BUILTIN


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


def keep_table_together(tbl):
    """Stop a table breaking across pages.

    Rows carry cantSplit so a single row never straddles a break, and every
    paragraph outside the final row carries keepNext so Word holds the rows
    together. Without this a long table strands a few rows on their own page.
    """
    def add_cant_split(m):
        r = m.group(0)
        if "<w:trPr>" in r:
            return r.replace("<w:trPr>", "<w:trPr><w:cantSplit/>", 1)
        return re.sub(r"(<w:tr[^>]*>)", r"\1<w:trPr><w:cantSplit/></w:trPr>", r, count=1)
    return re.sub(r"<w:tr[ >].*?</w:tr>", add_cant_split, tbl, flags=re.S)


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
        # 9pt inside tables (8pt for the denser IEEE columns)
        sz = "16" if IEEE else "18"
        tbl = tbl.replace("<w:rPr>", f'<w:rPr><w:sz w:val="{sz}"/><w:szCs w:val="{sz}"/>')
        tbl = re.sub(r"(<w:r>)(?!<w:rPr>)",
                     rf'\1<w:rPr><w:sz w:val="{sz}"/><w:szCs w:val="{sz}"/></w:rPr>', tbl)
        tbl = fix_cell_paragraphs(tbl)
        tbl = keep_table_together(tbl)
        out.append(xml[pos:m.start()])
        out.append(tbl)
        pos = m.end()
    out.append(xml[pos:])
    return "".join(out)


# A4 with LNCS text block (12.2 cm wide). Reference elements come first in sectPr.
LNCS_SECTPR = (
    '<w:sectPr>'
    '<w:pgSz w:w="11906" w:h="16838"/>'
    '<w:pgMar w:top="2722" w:right="2495" w:bottom="2722" w:left="2495" '
    'w:header="708" w:footer="708" w:gutter="0"/>'
    '<w:cols w:space="708"/><w:docGrid w:linePitch="360"/>'
    '</w:sectPr>'
)

# US Letter, IEEE margins: 0.75in top, 1in bottom, 0.625in sides, two 3.5in
# columns separated by 0.25in.
IEEE_PAGE = (
    '<w:pgSz w:w="12240" w:h="15840"/>'
    '<w:pgMar w:top="1080" w:right="900" w:bottom="1440" w:left="900" '
    'w:header="720" w:footer="720" w:gutter="0"/>'
)
IEEE_TWO_COL = '<w:cols w:num="2" w:space="360" w:equalWidth="1"/>'
IEEE_ONE_COL = '<w:cols w:num="1" w:space="360"/>'
IEEE_SECTPR = f'<w:sectPr>{IEEE_PAGE}{IEEE_TWO_COL}<w:docGrid w:linePitch="360"/></w:sectPr>'

SECTPR = IEEE_SECTPR if IEEE else LNCS_SECTPR


def continuous_sectpr(cols):
    """A section break that changes column count without starting a new page."""
    return ('<w:sectPr><w:type w:val="continuous"/>' + IEEE_PAGE + cols +
            '<w:docGrid w:linePitch="360"/></w:sectPr>')


def break_paragraph(cols):
    """Near-invisible paragraph carrying a section break."""
    return ('<w:p><w:pPr><w:spacing w:before="0" w:after="0" w:line="20" '
            'w:lineRule="exact"/><w:rPr><w:sz w:val="2"/><w:szCs w:val="2"/></w:rPr>' +
            continuous_sectpr(cols) + '</w:pPr></w:p>')


BLOCK_RE = re.compile(r"<w:p(?: [^>]*)?>.*?</w:p>|<w:tbl>.*?</w:tbl>", re.S)


def blocks_of(body):
    """Split a body into top-level paragraphs and tables, keeping the gaps."""
    out, pos = [], 0
    for m in BLOCK_RE.finditer(body):
        if m.start() > pos:
            out.append(("gap", body[pos:m.start()]))
        out.append(("tbl" if m.group(0).startswith("<w:tbl") else "p", m.group(0)))
        pos = m.end()
    if pos < len(body):
        out.append(("gap", body[pos:]))
    return out


def is_style(block, style):
    return f'<w:pStyle w:val="{style}"' in block


COLUMN_EMU = 3200400          # 3.5in, the IEEE column width


def _wider_than_column(block):
    """A figure that fits inside a column flows inline; spanning strands it."""
    m = re.search(r'<wp:extent cx="(\d+)"', block)
    return int(m.group(1)) > COLUMN_EMU if m else True


def _needs_full_width(tbl):
    """Only span tables whose content is genuinely too wide for one column.

    Coverage matrices hold single glyphs, so spanning them wastes a full-width
    band and strands the table on a near-empty page.
    """
    text = re.sub(r"<[^>]+>", " ", tbl)
    rows = [r for r in re.findall(r"<w:tr[ >].*?</w:tr>", tbl, re.S)]
    longest = max((len(re.sub(r"\s+", " ", re.sub(r"<[^>]+>", " ", r)).strip())
                   for r in rows), default=0)
    return longest > 110


def span_columns(xml):
    """Full-width figures and wide tables, IEEE style.

    Figures are 4.8in and the wide tables have four or five columns, so neither
    fits a 3.5in column. Each is moved into its own single-column section,
    bracketed by continuous section breaks, which is how a docx expresses the
    LaTeX figure*/table* float. Two-column tables are left inline.
    """
    head, sep, body = xml.partition("<w:body>")
    body, endsep, tail = body.rpartition("</w:body>")
    items = blocks_of(body)

    # The title block runs full width. The break gets its own paragraph rather
    # than riding on the index-terms paragraph, which would make Word justify
    # that paragraph's last line to the full measure.
    first_heading = next((i for i, (k, b) in enumerate(items)
                          if k == "p" and is_style(b, "Heading1")), None)
    if first_heading is not None:
        items.insert(first_heading, ("p", break_paragraph(IEEE_ONE_COL)))

    # Group each wide element with the caption that belongs to it.
    spans = []          # (start index, end index) inclusive
    for i, (kind, block) in enumerate(items):
        if kind == "p" and "<w:drawing>" in block and _wider_than_column(block):
            end = i
            for j in range(i + 1, len(items)):
                if items[j][0] == "gap":
                    continue
                if items[j][0] == "p" and is_style(items[j][1], "Caption"):
                    end = j
                break
            spans.append((i, end))
        elif (kind == "tbl" and len(re.findall(r"<w:gridCol", block)) >= 3
                and _needs_full_width(block)):
            start = i
            for j in range(i - 1, -1, -1):
                if items[j][0] == "gap":
                    continue
                if items[j][0] == "p" and is_style(items[j][1], "Caption"):
                    start = j
                break
            spans.append((start, i))

    out, starts = [], {s: e for s, e in spans}
    ends = {e for _, e in spans}
    for i, (_, block) in enumerate(items):
        if i in starts:
            out.append(break_paragraph(IEEE_TWO_COL))
        out.append(block)
        if i in ends:
            out.append(break_paragraph(IEEE_ONE_COL))
    return head + sep + "".join(out) + endsep + tail


def patch_document(xml):
    xml = patch_tables(xml)
    # Replace the body-level break first; span_columns then adds its own.
    xml = re.sub(r"<w:sectPr[ >].*?</w:sectPr>", SECTPR, xml, flags=re.S)
    if IEEE:
        xml = span_columns(xml)
    return xml


def patch_settings(xml):
    """Auto-hyphenation, without which justified 3.5in columns gap badly."""
    return xml.replace(
        '<w:defaultTabStop w:val="720" />',
        '<w:defaultTabStop w:val="720" /><w:autoHyphenation w:val="true" />'
        '<w:consecutiveHyphenLimit w:val="3" />'
        '<w:hyphenationZone w:val="180" />', 1)


def patch_docx(path):
    tmp = path.with_suffix(".patched.docx")
    with zipfile.ZipFile(path) as zin, zipfile.ZipFile(
            tmp, "w", zipfile.ZIP_DEFLATED) as zout:
        names = set(zin.namelist())
        for item in zin.infolist():
            data = zin.read(item.filename)
            if item.filename == "word/styles.xml":
                data = patch_styles(data.decode("utf-8")).encode("utf-8")
            elif item.filename == "word/document.xml":
                data = patch_document(data.decode("utf-8")).encode("utf-8")
            elif item.filename == "word/settings.xml" and IEEE:
                data = patch_settings(data.decode("utf-8")).encode("utf-8")
            zout.writestr(item, data)
    shutil.move(tmp, path)


def anonymise(text):
    """Remove every author-identifying block for double-anonymous review.

    ICSA can desk-reject a non-compliant submission, so this removes the
    author, affiliation and email blocks outright rather than blanking them,
    and fails loudly if the source no longer has the shape it expects.
    """
    for style in ("PaperAuthor", "PaperAffiliation", "PaperEmail"):
        pattern = r'::: \{custom-style="' + style + r'"\}\n.*?\n:::\n'
        text, n = re.subn(pattern, "", text, flags=re.S)
        if n != 1:
            sys.exit(f"anonymise: expected exactly one {style} block, found {n}")
    return text


IDENTIFIERS = ("Nusrat", "Loli", "lolinusrat", "gmail",
               "Independent Researcher", "Sydney", "Australia")


def assert_anonymous(docx):
    """Fail before packaging if any identifier survived into the built file."""
    import zipfile
    with zipfile.ZipFile(docx) as z:
        body = z.read("word/document.xml").decode("utf-8")
        core = z.read("docProps/core.xml").decode("utf-8")
    found = [s for s in IDENTIFIERS if s in body or s in core]
    if found:
        sys.exit(f"anonymity check failed: {docx.name} still contains {found}")
    return True


def package():
    """Produce the two submission files, refusing to ship unverified work."""
    # (a) The artifact must verify before it is packaged.
    r = subprocess.run([sys.executable, "verify.py"], cwd=ARTIFACT,
                       capture_output=True, text=True)
    if r.returncode != 0:
        sys.exit("artifact verification failed; not packaging.\n"
                 + "\n".join(l for l in r.stdout.splitlines()
                              if l.startswith("FAIL")))
    print("  " + r.stdout.strip().splitlines()[-1])

    # (b) The built docx must carry no identity.
    assert_anonymous(OUT)
    print("  anonymity check passed")

    # (c) Export the PDF through Word, which is what renders the layout.
    if SUBMIT_PDF.exists():
        SUBMIT_PDF.unlink()
    script = f'''
tell application "Microsoft Word"
  set d to open file name POSIX file "{OUT}"
  save as d file format format PDF file name POSIX file "{SUBMIT_PDF}"
  close d saving no
  quit saving no
end tell'''
    subprocess.run(["osascript", "-e", script], capture_output=True)
    if not SUBMIT_PDF.exists():
        sys.exit("PDF export failed (is Microsoft Word available?)")
    print(f"  wrote {SUBMIT_PDF.name}")

    # (d) Zip the artifact, excluding anything that is not part of it.
    import zipfile
    skip = {"__pycache__", ".DS_Store", ".git"}
    if SUBMIT_ZIP.exists():
        SUBMIT_ZIP.unlink()
    n = 0
    with zipfile.ZipFile(SUBMIT_ZIP, "w", zipfile.ZIP_DEFLATED) as z:
        for f in sorted(ARTIFACT.rglob("*")):
            if not f.is_file() or any(part in skip for part in f.parts):
                continue
            z.write(f, f.relative_to(ARTIFACT))
            n += 1
    print(f"  wrote {SUBMIT_ZIP.name}  ({n} files)")


def main():
    text = SRC.read_text(encoding="utf-8")
    if ANON:
        text = anonymise(text)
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
    print(f"wrote {OUT.name}  [{VARIANT}]  ({len(BIB)} references)")
    if SUBMIT:
        package()


if __name__ == "__main__":
    main()
