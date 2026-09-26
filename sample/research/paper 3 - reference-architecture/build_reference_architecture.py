#!/usr/bin/env python3
"""Build the position paper docx in Springer LNCS format.

  1. resolve [@key] citations against an alphabetically ordered LNCS bibliography
  2. render markdown -> docx with pandoc (dockerised)
  3. patch the docx: LNCS page geometry, Times New Roman styles, booktabs tables

Two variants share this pipeline:
  master — the full 21-page research version, Springer LNCS single column (default)
  cain   — the CAIN 2027 submission working copy, IEEE two column

Usage:  python3 build_reference_architecture.py [master|icsa]
"""
import re
import shutil
import subprocess
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
BUILD = ROOT / ".build_refarch.md"
STEM = "A-Capability-Based-Reference-Architecture-for-Enterprise-AI-Platforms"

VARIANTS = {
    # Retired 11 Sep 2026. The LNCS master is superseded by the IEEE pair below and
    # is NOT a submission target: its Section 10.1 predates the current vendor
    # ratings and three of its references are uncited. It still builds so the
    # archive can be regenerated, but nothing should be authored in it.
    "archived-master": (ROOT / "ARCHIVED-master-lncs-do-not-submit.src.md",
                        ROOT / "ARCHIVED-master-lncs-do-not-submit.docx", "lncs"),
    # CAIN 2027 Research Track: IEEE conference proceedings template, 10pt body,
    # 24pt title, 10 pages plus at most 2 pages of references, double-anonymous.
    "cain": (ROOT / "Reference_Architecture.CAIN.src.md",
             ROOT / f"{STEM}-CAIN2027.docx", "ieee"),
    "cain-anon": (ROOT / "Reference_Architecture.CAIN-anon.src.md",
                  ROOT / "CAIN2027-Anonymous" / "manuscript"
                       / "CAIN2027-Anonymous-Manuscript.docx", "ieee"),
    # Public preprint. Named, and describes the artifact as a replication
    # package rather than a submitted supplement. The Liu et al. comparison is
    # now shared with the CAIN builds, so the bibliographies match.
    "arxiv": (ROOT / "Reference_Architecture.arXiv.src.md",
              ROOT / "arXiv" / f"{STEM}-arXiv.docx", "ieee"),
}

VARIANT = sys.argv[1] if len(sys.argv) > 1 else "cain"
if VARIANT not in VARIANTS:
    sys.exit(f"unknown variant {VARIANT!r}; expected one of {', '.join(VARIANTS)}")
SRC, OUT, LAYOUT = VARIANTS[VARIANT]
IEEE = LAYOUT == "ieee"

# ---------------------------------------------------------------------------
# Bibliography — Springer LNCS style, ordered alphabetically by first author.
# The list order IS the reference numbering.
# ---------------------------------------------------------------------------
BIB = [
    ("bedrock",
     'Amazon Web Services: Amazon Bedrock documentation. https://docs.aws.amazon.com/bedrock/, last accessed 2026/08/15'),
    ("amershi-se4ml",
     'Amershi, S., Begel, A., Bird, C., DeLine, R., Gall, H., Kamar, E., Nagappan, N., Nushi, B., Zimmermann, T.: Software engineering for machine learning: a case study. In: Proceedings of the 41st International Conference on Software Engineering: Software Engineering in Practice (ICSE-SEIP), pp. 291–300. IEEE, Montreal (2019)'),
    ("angelov",
     'Angelov, S., Grefen, P., Greefhorst, D.: A framework for analysis and design of software reference architectures. Inf. Softw. Technol. 54(4), 417–431 (2012)'),
    ("bass",
     'Bass, L., Clements, P., Kazman, R.: Software Architecture in Practice, 4th edn. Addison-Wesley, Boston (2021)'),
    ("alma",
     'Bengtsson, P., Lassing, N., Bosch, J., van Vliet, H.: Architecture-level modifiability analysis (ALMA). J. Syst. Softw. 69(1–2), 129–147 (2004)'),
    ("bosch",
     'Bosch, J., Olsson, H.H., Crnkovic, I.: Engineering AI systems: a research agenda. In: Artificial Intelligence Paradigms for Smart Cyber-Physical Systems, pp. 1–19. IGI Global, Hershey (2021)'),
    ("bucaioni",
     'Bucaioni, A., Di Salle, A., Iovino, L., Malavolta, I., Pelliccione, P.: Reference architectures modelling and compliance checking. Softw. Syst. Model. 22(3), 891–917 (2023)'),
    ("bucaioni-llm",
     'Bucaioni, A., Weyssow, M., He, J., Lyu, Y., Lo, D.: A functional software reference architecture for LLM-integrated systems. In: Proceedings of the 22nd IEEE International Conference on Software Architecture Companion (ICSA-C), pp. 1–5. IEEE (2025)'),
    ("clements-views",
     'Clements, P., Bachmann, F., Bass, L., Garlan, D., Ivers, J., Little, R., Merson, P., Nord, R., Stafford, J.: Documenting Software Architectures: Views and Beyond, 2nd edn. Addison-Wesley, Boston (2010)'),
    ("cncf-platforms",
     'Cloud Native Computing Foundation: Platforms White Paper. CNCF App Delivery TAG (2023). https://tag-app-delivery.cncf.io/whitepapers/platforms/, last accessed 2026/08/06'),
    ("cloutier",
     'Cloutier, R., Muller, G., Verma, D., Nilchiani, R., Hole, E., Bone, M.: The concept of reference architectures. Syst. Eng. 13(1), 14–27 (2010)'),
    ("cobaleda",
     'Cobaleda, L.V., Mazo, R., Risco Becerra, J.L., Duitama, J.F.: Reference software architecture for improving modifiability of personalised web applications — a controlled experiment. Int. J. Web Eng. Technol. 11(4), 351–370 (2016)'),
    ("dekoninck-routing",
     'Dekoninck, J., Baader, M., Vechev, M.: A unified approach to routing and cascading for LLMs. In: Proceedings of the 42nd International Conference on Machine Learning (ICML), PMLR, vol. 267, pp. 12987–13010 (2025)'),
    ("edge-graphrag",
     'Edge, D., et al.: From local to global: a graph RAG approach to query-focused summarization. arXiv:2404.16130 (2024)'),
    ("eaiof",
     'Enterprise AI Operating Framework: Enterprise AI Reference Architecture and Enterprise AI Platform Capabilities. https://eaiof.org/, last accessed 2026/08/31'),
    ("eu-ai-act",
     'European Parliament and Council: Regulation (EU) 2024/1689 laying down harmonised rules on artificial intelligence (Artificial Intelligence Act). Official Journal of the European Union, L 2024/1689 (2024)'),
    ("evans-ddd",
     'Evans, E.: Domain-Driven Design: Tackling Complexity in the Heart of Software. Addison-Wesley, Boston (2003)'),
    ("forsgren",
     'Forsgren, N., Humble, J., Kim, G.: Accelerate: The Science of Lean Software and DevOps. IT Revolution Press, Portland (2018)'),
    ("galster",
     'Galster, M., Avgeriou, P.: Empirically-grounded reference architectures: a proposal. In: Proceedings of the Joint ACM SIGSOFT Conference on Quality of Software Architectures (QoSA/ISARCS), pp. 153–158. ACM, Boulder (2011)'),
    ("vertex-ai",
     'Google Cloud: Vertex AI documentation. https://cloud.google.com/vertex-ai/docs, last accessed 2026/08/15'),
    ("gopinath-substrate",
     'Gopinath, T., Kulkarni, A., Rajakumar, V., Katti, S., Govindarajen, P.: Substrate-portable execution for production LLM workflows. arXiv:2609.06128 (2026)'),
    ("gorton",
     'Gorton, I., Khomh, F., Lenarduzzi, V., Menghi, C., Roman, D.: Software architectures for AI systems: state of practice and challenges. In: Pelliccione, P., Kazman, R., Weber, I., Liu, A. (eds.) Software Architecture: Research Roadmaps from the Community, pp. 25–39. Springer, Cham (2023)'),
    ("hevner",
     'Hevner, A.R., March, S.T., Park, J., Ram, S.: Design science in information systems research. MIS Q. 28(1), 75–105 (2004)'),
    ("hogan",
     'Hogan, A., et al.: Knowledge graphs. ACM Comput. Surv. 54(4), Article 71 (2021)'),
    ("ibm-genai-capability",
     'IBM: Generative AI Capability Model. https://www.ibm.com/think/architectures/patterns/genai-capability-model, last accessed 2026/08/31'),
    ("watsonx",
     'IBM: IBM watsonx documentation. https://www.ibm.com/docs/en/watsonx, last accessed 2026/08/15'),
    ("iso42001",
     'ISO/IEC 42001:2023: Information Technology — Artificial Intelligence — Management System. International Organization for Standardization, Geneva (2023)'),
    ("iso42010",
     'ISO/IEC/IEEE 42010:2022: Software, Systems and Enterprise — Architecture Description, 2nd edn. International Organization for Standardization, Geneva (2022)'),
    ("kazman-atam",
     'Kazman, R., Klein, M., Clements, P.: ATAM: method for architecture evaluation. Technical Report CMU/SEI-2000-TR-004, Software Engineering Institute, Carnegie Mellon University, Pittsburgh (2000)'),
    ("kreuzberger",
     'Kreuzberger, D., Kühl, N., Hirschl, S.: Machine learning operations (MLOps): overview, definition, and architecture. IEEE Access 11, 31866–31879 (2023)'),
    ("kruchten",
     'Kruchten, P.: The 4+1 view model of architecture. IEEE Softw. 12(6), 42–50 (1995)'),
    ("kubeflow",
     'Kubeflow: Kubeflow documentation. https://www.kubeflow.org/docs/, last accessed 2026/08/06'),
    ("lewis-rag",
     'Lewis, P., et al.: Retrieval-augmented generation for knowledge-intensive NLP tasks. In: Advances in Neural Information Processing Systems, vol. 33, pp. 9459–9474 (2020)'),
    ("liu-agent-patterns",
     'Liu, Y., Lo, S.K., Lu, Q., Zhu, L., Zhao, D., Xu, X., Harrer, S., Whittle, J.: Agent design pattern catalogue: a collection of architectural patterns for foundation model based agents. J. Syst. Softw. 220, 112278 (2025)'),
    ("liu-contract",
     'Liu, Y., Liu, P., Liu, Y., Guan, Y., Hou, Z., Song, J.: A contract-centered architecture for scalable and manageable agentic runtimes. arXiv:2608.27086 (2026)'),
    ("lu-taxonomy",
     'Lu, Q., Zhu, L., Xu, X., Liu, Y., Xing, Z., Whittle, J.: A taxonomy of foundation model based systems through the lens of software architecture. In: Proceedings of the IEEE/ACM 3rd International Conference on AI Engineering — Software Engineering for AI (CAIN), pp. 1–6. ACM, Lisbon (2024)'),
    ("lu-fm-systems-ra",
     'Lu, Q., Zhu, L., Xu, X., Xing, Z., Whittle, J.: Toward responsible AI in the era of generative AI: a reference architecture for designing foundation model-based systems. IEEE Softw. 41(6), 91–100 (2024)'),
    ("lu-agent-ra",
     'Lu, Q., Zhu, L., Xu, X., Xing, Z., Harrer, S., Whittle, J.: Towards responsible generative AI: a reference architecture for designing foundation model based agents. In: Proceedings of the IEEE 21st International Conference on Software Architecture Companion (ICSA-C), pp. 119–126. IEEE (2024)'),
    ("maccormack",
     'MacCormack, A., Rusnak, J., Baldwin, C.Y.: Exploring the structure of complex software designs: an empirical study of open source and proprietary code. Manage. Sci. 52(7), 1015–1030 (2006)'),
    ("martinez-fernandez",
     'Martínez-Fernández, S., Bogner, J., Franch, X., Oriol, M., Siebert, J., Trendowicz, A., Vollmer, A.M., Wagner, S.: Software engineering for AI-based systems: a survey. ACM Trans. Softw. Eng. Methodol. 31(2), Article 37e (2022)'),
    ("azure-ai",
     'Microsoft: Microsoft Foundry documentation. https://learn.microsoft.com/azure/ai-foundry/, last accessed 2026/08/15'),
    ("mitchell-cards",
     'Mitchell, M., Wu, S., Zaldivar, A., Barnes, P., Vasserman, L., Hutchinson, B., Spitzer, E., Raji, I.D., Gebru, T.: Model cards for model reporting. In: Proceedings of the Conference on Fairness, Accountability, and Transparency (FAT*), pp. 220–229. ACM, Atlanta (2019)'),
    ("mo-decoupling",
     'Mo, R., Cai, Y., Kazman, R., Xiao, L., Feng, Q.: Decoupling level: a new metric for architectural maintenance complexity. In: Proceedings of the 38th International Conference on Software Engineering (ICSE), pp. 499–510. ACM, Austin (2016)'),
    ("moreira-ra-eval",
     'Moreira, E.I., Silva, L.F., OliveiraJr, E., Tenório, N., Graciano Neto, V.V.: How are software reference architectures being evaluated? A systematic mapping study. Inf. Softw. Technol. 195, 108116 (2026)'),
    ("nahar",
     'Nahar, N., Zhou, S., Lewis, G., Kästner, C.: Collaboration challenges in building ML-enabled systems: communication, documentation, engineering, and process. In: Proceedings of the 44th International Conference on Software Engineering (ICSE), pp. 413–425. ACM, Pittsburgh (2022)'),
    ("nist-airmf",
     'National Institute of Standards and Technology: Artificial Intelligence Risk Management Framework (AI RMF 1.0). NIST AI 100-1, Gaithersburg (2023)'),
    ("nist-genai-profile",
     'National Institute of Standards and Technology: Artificial Intelligence Risk Management Framework: Generative Artificial Intelligence Profile. NIST AI 600-1, Gaithersburg (2024)'),
    ("otel-genai",
     'OpenTelemetry: OpenTelemetry GenAI Semantic Conventions. OpenTelemetry Project (2026). https://github.com/open-telemetry/semantic-conventions-genai, last accessed 2026/08/11'),
    ("ozkaya",
     'Ozkaya, I.: What is really different in engineering AI-enabled systems? IEEE Softw. 37(4), 3–6 (2020)'),
    ("parnas",
     'Parnas, D.L.: On the criteria to be used in decomposing systems into modules. Commun. ACM 15(12), 1053–1058 (1972)'),
    ("peffers",
     'Peffers, K., Tuunanen, T., Rothenberger, M., Chatterjee, S.: A design science research methodology for information systems research. J. Manag. Inf. Syst. 24(3), 45–77 (2007)'),
    ("nist-800-207",
     'Rose, S., Borchert, O., Mitchell, S., Connelly, S.: Zero Trust Architecture. NIST Special Publication 800-207, Gaithersburg (2020)'),
    ("sculley",
     'Sculley, D., et al.: Hidden technical debt in machine learning systems. In: Advances in Neural Information Processing Systems, vol. 28, pp. 2503–2511 (2015)'),
    ("serban",
     'Serban, A., Visser, J.: Adapting software architectures to machine learning challenges. In: Proceedings of the 2022 IEEE International Conference on Software Analysis, Evolution and Reengineering (SANER), pp. 152–163. IEEE (2022)'),
    ("skelton-pais",
     'Skelton, M., Pais, M.: Team Topologies: Organizing Business and Technology Teams for Fast Flow. IT Revolution Press, Portland (2019)'),
    ("nist-adversarial-ml",
     'Vassilev, A., Oprea, A., Fordyce, A., Anderson, H., Davies, X., Hamin, M.: Adversarial Machine Learning: A Taxonomy and Terminology of Attacks and Mitigations. NIST AI 100-2e2025, Gaithersburg (2025)'),
    ("wooldridge",
     'Wooldridge, M.: An Introduction to MultiAgent Systems, 2nd edn. Wiley, Chichester (2009)'),
    ("yao-react",
     'Yao, S., Zhao, J., Yu, D., Du, N., Shafran, I., Narasimhan, K., Cao, Y.: ReAct: synergizing reasoning and acting in language models. In: Proceedings of the International Conference on Learning Representations (ICLR) (2023)'),
    ("mlflow",
     'Zaharia, M., et al.: Accelerating the machine learning lifecycle with MLflow. IEEE Data Eng. Bull. 41(4), 39–45 (2018)'),
]
NUM = {key: i + 1 for i, (key, _) in enumerate(BIB)}

# DOIs, each resolved against Crossref/DataCite and checked to match the title,
# venue and year of the entry it is attached to. Entries with no DOI for the
# version cited — books, standards bodies' web documentation, the EU regulation,
# and proceedings that mint none (NeurIPS, ICLR, IEEE Data Eng. Bull.) — are
# deliberately absent rather than pointed at a different version of the work.
DOI = {
    "alma": "10.1016/S0164-1212(03)00080-3",
    "bucaioni-llm": "10.1109/ICSA-C65153.2025.00006",
    "mo-decoupling": "10.1145/2884781.2884825",
    "parnas": "10.1145/361598.361623",
    "amershi-se4ml": "10.1109/ICSE-SEIP.2019.00042",
    "angelov": "10.1016/j.infsof.2011.11.009",
    "bosch": "10.4018/978-1-7998-5101-1.ch001",
    "cloutier": "10.1002/sys.20129",
    "bucaioni": "10.1007/s10270-022-01022-z",
    "cobaleda": "10.1504/IJWET.2016.081768",
    "edge-graphrag": "10.48550/arXiv.2404.16130",
    "galster": "10.1145/2000259.2000285",
    "gopinath-substrate": "10.48550/arXiv.2609.06128",
    "liu-contract": "10.48550/arXiv.2608.27086",
    "gorton": "10.1007/978-3-031-36847-9_2",
    "hevner": "10.2307/25148625",
    "hogan": "10.1145/3447772",
    "iso42010": "10.1109/IEEESTD.2022.9938446",
    "kazman-atam": "10.21236/ADA382629",
    "kreuzberger": "10.1109/ACCESS.2023.3262138",
    "kruchten": "10.1109/52.469759",
    "liu-agent-patterns": "10.1016/j.jss.2024.112278",
    "lu-taxonomy": "10.1145/3644815.3644956",
    "lu-fm-systems-ra": "10.1109/MS.2024.3406333",
    "lu-agent-ra": "10.1109/ICSA-C63560.2024.00028",
    "maccormack": "10.1287/mnsc.1060.0552",
    "martinez-fernandez": "10.1145/3487043",
    "mitchell-cards": "10.1145/3287560.3287596",
    "moreira-ra-eval": "10.1016/j.infsof.2026.108116",
    "nahar": "10.1145/3510003.3510209",
    "nist-airmf": "10.6028/NIST.AI.100-1",
    "nist-genai-profile": "10.6028/NIST.AI.600-1",
    "nist-adversarial-ml": "10.6028/NIST.AI.100-2e2025",
    "nist-800-207": "10.6028/NIST.SP.800-207",
    "ozkaya": "10.1109/MS.2020.2993662",
    "peffers": "10.2753/MIS0742-1222240302",
    "serban": "10.1109/SANER53432.2022.00029",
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
    # The citation sits inside the sentence, before its punctuation: "text [7]."
    # "text [31]," and "text [11, 30];". The source is written ". [@key]" throughout;
    # this moves the
    # bracket ahead of the stop or comma. It previously carried a (?=\s*$) lookahead
    # with re.M, so it fired only on paragraph-final citations and left the rest in
    # the other style — two conventions inside one paragraph.
    text = re.sub(r"([.,;])\s+(\[[0-9,–\s]+\])", r" \2\1", text)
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


ROMAN = ["", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI",
         "XII", "XIII", "XIV", "XV"]


def _secref(tok):
    """'10.2' -> 'X-B'; '4' -> 'IV'. IEEE cross-reference form."""
    if "." in tok:
        n, m = tok.split(".")
        return f"{ROMAN[int(n)]}-{chr(64 + int(m))}"
    return ROMAN[int(tok)]


def ieee_numbering(text):
    """Arabic section numbering -> IEEE Roman primary / lettered secondary.

    The markdown source keeps "# 10 Evaluation" and "Section 10.3" because that is
    what the consistency checks read. The conversion happens here, at render time,
    so the source and the rendered paper cannot drift apart.
    """
    def refs(m):
        return re.sub(r"\d+(?:\.\d+)?", lambda t: _secref(t.group(0)), m.group(0))

    text = re.sub(r"Sections? \d+(?:\.\d+)?(?:\s*(?:to|and|,)\s*\d+(?:\.\d+)?)*",
                  refs, text)
    text = re.sub(r"^# (\d+) (.+)$",
                  lambda m: f"# {ROMAN[int(m.group(1))]}. {m.group(2)}", text, flags=re.M)
    text = re.sub(r"^## (\d+)\.(\d+) (.+)$",
                  lambda m: f"## {chr(64 + int(m.group(2)))}. {m.group(3)}", text, flags=re.M)
    return text


def render_references():
    lines = ["::: {custom-style=\"Bibliography\"}", ""]
    for i, (key, entry) in enumerate(BIB, start=1):
        # empty span -> a Word bookmark the in-text citations can jump to
        anchor = f"[]{{#ref{i}}}" if IEEE else ""
        # IEEE numbers the list in brackets, matching the in-text form "[7, 49]".
        # LNCS uses "N." — the escape keeps pandoc from making it an ordered list.
        label = f"\\[{i}\\]" if IEEE else f"{i}\\."
        lines.append(f"{anchor}{label} {entry_markup(key, entry)}")
        lines.append("")
    lines.append(":::")
    return "\n".join(lines)


# ---------------------------------------------------------------------------
# docx patching
# ---------------------------------------------------------------------------
W = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"


def style_xml(sid, name, based, *, size=None, bold=False, italic=False, align=None,
              indent=None, spacing=None, keep_next=False, keep_lines=False, border=False,
              nohyphen=False, nonumber=False, font="Times New Roman"):
    ppr = []
    if based:
        ppr.append(f'<w:basedOn w:val="{based}"/>')
    p = []
    if keep_next:
        p.append('<w:keepNext/>')
    if keep_lines:
        # keepLines must follow keepNext in the pPr element order.
        p.append('<w:keepLines/>')
    if nonumber:
        # numId 0 detaches the paragraph from any inherited list numbering.
        p.append('<w:numPr><w:ilvl w:val="0"/><w:numId w:val="0"/></w:numPr>')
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
              nohyphen=True, nonumber=True,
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
    # A figure is glued to its caption, and a caption never splits: without
    # both, a caption breaks across the column boundary and strands a word
    # fragment at the top of the next column.
    style_xml("Figure", "Figure", None, align="center", keep_next=True,
              spacing='w:before="120" w:after="60"'),
    style_xml("Caption", "Caption", None, size="16", align="both", keep_lines=True,
              spacing='w:before="60" w:after="120"'),
    # arXiv has no page limit: left-align so long URLs do not open wide gaps.
    style_xml("Bibliography", "Bibliography", None, size="16",
              align="left" if VARIANT == "arxiv" else "both",
              indent='w:left="280" w:hanging="280"',
              spacing='w:before="0" w:after="20" w:line="200" w:lineRule="auto"'),
])

LNCS_STYLES = "".join([
    style_xml("PaperTitle", "PaperTitle", None, size="28", bold=True, align="center",
              nonumber=True,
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
    # IEEE: primary headings centered in small caps, secondary italic and left.
    "Heading1": ("20", False, False, "center", 'w:before="220" w:after="100"', None),
    "Heading2": ("20", False, True, "left", 'w:before="180" w:after="80"', None),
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
               ("<w:smallCaps/>" if IEEE and sid == "Heading1" else "") +
               f'<w:sz w:val="{size}"/><w:szCs w:val="{size}"/></w:rPr>')
        new = (m.group(1) + (name.group(0) if name else "") +
               (based.group(0) if based else "") + (nxt.group(0) if nxt else "") +
               ppr + rpr + m.group(3))
        xml = xml[:m.start()] + new + xml[m.end():]

    for sid in re.findall(r'w:styleId="([^"]+)"', CUSTOM_STYLES):
        xml = re.sub(r'<w:style [^>]*w:styleId="%s"[^>]*>.*?</w:style>' % re.escape(sid),
                     "", xml, flags=re.S)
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
    def add_cant_split(r):
        if "<w:trPr>" in r:
            return r.replace("<w:trPr>", "<w:trPr><w:cantSplit/>", 1)
        return re.sub(r"(<w:tr[^>]*>)", r"\1<w:trPr><w:cantSplit/></w:trPr>", r, count=1)

    def add_keep_next(r):
        # keepNext binds a paragraph to the next one. Applied to every paragraph
        # of every row but the last, it holds the whole table on one page;
        # cantSplit alone only stops a single row straddling the break, which is
        # why Table 5 used to leave its header behind on the previous page.
        def one(m):
            p = m.group(0)
            if "<w:pPr>" in p:
                return p.replace("<w:pPr>", "<w:pPr><w:keepNext/>", 1)
            return re.sub(r"(<w:p[ >])", r"\1<w:pPr><w:keepNext/></w:pPr>", p, count=1)
        return re.sub(r"<w:p[ >].*?</w:p>", one, r, flags=re.S)

    rows = list(re.finditer(r"<w:tr[ >].*?</w:tr>", tbl, re.S))
    for i, m in enumerate(reversed(rows)):
        r = add_cant_split(m.group(0))
        if i:  # every row but the last, walking backwards
            r = add_keep_next(r)
        tbl = tbl[:m.start()] + r + tbl[m.end():]
    return tbl


def keep_caption_with_table(xml, only=None):
    """A table caption sits above its table, so it needs keepNext too.

    Figure captions sit below their figure and must not get keepNext, so this
    only touches a paragraph immediately followed by a table. Without it a
    caption can be stranded at the foot of the previous page.
    """
    def one(m):
        p = m.group(0)
        if only and not any(t in re.sub(r"<[^>]+>", "", p) for t in only):
            return p
        if "<w:keepNext/>" in p:
            return p
        if "<w:pPr>" in p:
            return p.replace("<w:pPr>", "<w:pPr><w:keepNext/>", 1)
        return re.sub(r"(<w:p[ >])", r"\1<w:pPr><w:keepNext/></w:pPr>", p, count=1)
    return re.sub(r"<w:p[ >](?:(?!</w:p>).)*?</w:p>(?=\s*<w:tbl>)", one, xml, flags=re.S)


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
    xml_out = "".join(out)
    # CAIN has a hard ten-page body limit and binding captions costs it about
    # five lines, so the variants differ here deliberately: arXiv, which has no
    # limit, gets captions bound to their tables; CAIN keeps the space.
    if not VARIANT.startswith("cain"):
        xml_out = keep_caption_with_table(xml_out)
    else:
        # Binding every caption costs CAIN about five lines; Table 4's caption
        # is the one Word strands at a column foot, so bind that one alone.
        xml_out = keep_caption_with_table(xml_out, only=("Table 4.",))
    return xml_out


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
# The final section holds everything after the last spanning element. Without an
# explicit type it defaults to nextPage, which pushes that content to a fresh
# page and strands the remainder of the page the spanning element sits on.
IEEE_SECTPR = (f'<w:sectPr><w:type w:val="continuous"/>{IEEE_PAGE}{IEEE_TWO_COL}'
               '<w:docGrid w:linePitch="360"/></w:sectPr>')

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


def main():
    text = SRC.read_text(encoding="utf-8")
    text = resolve_citations(text)
    if IEEE:
        text = ieee_numbering(text)
    text = text.replace("<!--REFERENCES-->", render_references())
    BUILD.write_text(text, encoding="utf-8")

    subprocess.run([
        "docker", "run", "--rm", "-v", f"{ROOT}:/data", "pandoc/core",
        f"/data/{BUILD.name}",
        "-f", "markdown+pipe_tables-auto_identifiers",
        "-t", "docx", "--resource-path=/data",
        "-o", f"/data/{OUT.relative_to(ROOT).as_posix()}",
    ], check=True)

    patch_docx(OUT)
    BUILD.unlink()
    print(f"wrote {OUT.name}  [{VARIANT}]  ({len(BIB)} references)")


if __name__ == "__main__":
    main()
