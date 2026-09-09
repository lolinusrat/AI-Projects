#!/usr/bin/env python3
"""Build the ACIS 2026 Research-in-Progress (short paper) blind submission.

Formats to the ACIS 2026 template: A4, 25 mm margins, single column, Georgia 10pt
justified body, Arial Rounded MT Bold headings, separate title page, MIS Quarterly
author-year references with a 1 cm hanging indent, running header, and no author
information anywhere including document properties.

Usage:  python3 build_acis_paper.py
"""
import hashlib
import re
import time
from datetime import datetime
import shutil
import sys
import subprocess
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
SRC = ROOT / "ACIS-Evaluating-Enterprise-AI-Systems.src.md"
BUILD = ROOT / ".build_acis.md"
OUT = ROOT / "Evaluating-Enterprise-AI-Systems-ACIS2026-ShortPaper-BLIND.docx"

SHORT_TITLE = "Evaluating Enterprise AI Systems"   # <= 50 chars for the header

# ---------------------------------------------------------------------------
# References — MIS Quarterly style, alphabetical by first author surname.
# Every author is named in the reference list; "et al." is used in-text only.
#
# Each entry below was checked against an authoritative record (Crossref, the
# ACL Anthology, the NeurIPS proceedings, EUR-Lex, the ISO catalogue, or the
# NIST publication record), and every DOI below was resolved through doi.org.
# ACIS asks for a DOI where one exists and an authoritative URL where none does;
# books carry neither.  Never both for the same work.  The <...> autolink form is
# what makes each locator a real, clickable hyperlink in the .docx and the PDF.
# ---------------------------------------------------------------------------
REFS = [
 # 10.1109/ICSE-SEIP.2019.00042 — 9 authors, pp. 291-300, Montreal, QC
 'Amershi, S., Begel, A., Bird, C., DeLine, R., Gall, H., Kamar, E., Nagappan, N., '
 'Nushi, B., and Zimmermann, T. 2019. "Software Engineering for Machine Learning: A '
 'Case Study," in Proceedings of the 41st International Conference on Software '
 'Engineering: Software Engineering in Practice (ICSE-SEIP), Montreal, Canada, pp. 291-300. <https://doi.org/10.1109/ICSE-SEIP.2019.00042>',

 # ISBN 978-0-136-88609-9, Addison-Wesley Professional, 4th ed., 2021
 'Bass, L., Clements, P., and Kazman, R. 2021. Software Architecture in Practice, 4th ed. '
 'Boston, MA: Addison-Wesley.',

 # 10.1145/3641289 — 16 authors, TIST 15(3), Article 39
 'Chang, Y., Wang, X., Wang, J., Wu, Y., Yang, L., Zhu, K., Chen, H., Yi, X., Wang, C., '
 'Wang, Y., Ye, W., Zhang, Y., Chang, Y., Yu, P. S., Yang, Q., and Xie, X. 2024. "A Survey '
 'on Evaluation of Large Language Models," ACM Transactions on Intelligent Systems and '
 'Technology (15:3), Article 39. <https://doi.org/10.1145/3641289>',

 # TMLR 2024, no DOI assigned (dblp journals/tmlr/ChenZ024); OpenReview is the
 # authoritative locator.  Cited in 2.4 for token/API-level inference economics.
 'Chen, L., Zaharia, M., and Zou, J. 2024. "FrugalGPT: How to Use Large Language Models '
 'While Reducing Cost and Improving Performance," Transactions on Machine Learning '
 'Research. <https://openreview.net/forum?id=cSimKw5p6R>',

 # 10.1080/07421222.2003.11045748 — JMIS 19(4), pp. 9-30.  The IS-success anchor:
 # cited for theoretical positioning at the end of Section 3, NOT as a derivation
 # source.  Crossref carries no author array for this DOI (a publisher metadata
 # gap); title, volume, issue and pages were confirmed against the JMIS record,
 # and the 1992 ISR paper (10.1287/isre.3.1.60) names both authors in full.
 'DeLone, W. H., and McLean, E. R. 2003. "The DeLone and McLean Model of Information '
 'Systems Success: A Ten-Year Update," Journal of Management Information Systems '
 '(19:4), pp. 9-30. <https://doi.org/10.1080/07421222.2003.11045748>',

 # 10.18653/v1/2024.eacl-demo.16 — title is "RAGAs"; St. Julian's, Malta; pp. 150-158
 'Es, S., James, J., Espinosa-Anke, L., and Schockaert, S. 2024. "RAGAs: Automated '
 'Evaluation of Retrieval Augmented Generation," in Proceedings of the 18th Conference of '
 'the European Chapter of the Association for Computational Linguistics: System '
 'Demonstrations, St. Julian\'s, Malta, pp. 150-158. <https://doi.org/10.18653/v1/2024.eacl-demo.16>',

 # EUR-Lex ELI reg/2024/1689 — adopted 13 June 2024; OJ L, 2024/1689, 12.7.2024
 'European Parliament and Council. 2024. "Regulation (EU) 2024/1689 of the European '
 'Parliament and of the Council of 13 June 2024 Laying Down Harmonised Rules on Artificial '
 'Intelligence (Artificial Intelligence Act)," Official Journal of the European Union, '
 'OJ L, 2024/1689, 12 July. <https://eur-lex.europa.eu/eli/reg/2024/1689/oj>',

 # ISBN 978-1-942788-33-1, IT Revolution Press, 2018
 'Forsgren, N., Humble, J., and Kim, G. 2018. Accelerate: The Science of Lean Software and '
 'DevOps — Building and Scaling High Performing Technology Organizations. Portland, OR: '
 'IT Revolution Press.',

 # 10.1007/978-3-031-36847-9_2 — chapter pp. 25-39; book eds. Pelliccione/Kazman/Weber/Liu
 'Gorton, I., Khomh, F., Lenarduzzi, V., Menghi, C., and Roman, D. 2023. "Software '
 'Architectures for AI Systems: State of Practice and Challenges," in Software Architecture: '
 'Research Roadmaps from the Community, P. Pelliccione, R. Kazman, I. Weber and A. Liu '
 '(eds.), Cham: Springer, pp. 25-39. <https://doi.org/10.1007/978-3-031-36847-9_2>',

 # 10.1145/3605764.3623985 — AISec '23 (with CCS '23, Copenhagen), pp. 79-90
 'Greshake, K., Abdelnabi, S., Mishra, S., Endres, C., Holz, T., and Fritz, M. 2023. "Not '
 'What You\'ve Signed Up For: Compromising Real-World LLM-Integrated Applications with '
 'Indirect Prompt Injection," in Proceedings of the 16th ACM Workshop on Artificial '
 'Intelligence and Security (AISec), Copenhagen, Denmark, pp. 79-90. <https://doi.org/10.1145/3605764.3623985>',

 # arXiv:2009.03300 — ICLR 2021; 7 authors
 'Hendrycks, D., Burns, C., Basart, S., Zou, A., Mazeika, M., Song, D., and Steinhardt, J. '
 '2021. "Measuring Massive Multitask Language Understanding," in Proceedings of the 9th '
 'International Conference on Learning Representations (ICLR), Virtual Event. <https://openreview.net/forum?id=d7KBjmI3GmQ>',

 # ISO catalogue std 78176 — 2nd ed., replaces ISO/IEC 25010:2011
 'ISO/IEC. 2023. ISO/IEC 25010:2023 Systems and Software Engineering — Systems and Software '
 'Quality Requirements and Evaluation (SQuaRE) — Product Quality Model, 2nd ed. Geneva: '
 'International Organization for Standardization. <https://www.iso.org/standard/78176.html>',

 # 10.1145/3600006.3613165 — SOSP '23, Koblenz, pp. 611-626, 9 authors.  Cited in
 # 2.4 for model-serving throughput and the GPU infrastructure cost of inference.
 'Kwon, W., Li, Z., Zhuang, S., Sheng, Y., Zheng, L., Yu, C. H., Gonzalez, J., Zhang, H., '
 'and Stoica, I. 2023. "Efficient Memory Management for Large Language Model Serving with '
 'PagedAttention," in Proceedings of the 29th ACM Symposium on Operating Systems Principles '
 '(SOSP), Koblenz, Germany, pp. 611-626. <https://doi.org/10.1145/3600006.3613165>',

 # papers.nips.cc 2020 hash 6b493230205f780e1bc26945df7481e5 — 12 authors, NeurIPS 33
 'Lewis, P., Perez, E., Piktus, A., Petroni, F., Karpukhin, V., Goyal, N., Küttler, H., '
 'Lewis, M., Yih, W.-T., Rocktäschel, T., Riedel, S., and Kiela, D. 2020. '
 '"Retrieval-Augmented Generation for Knowledge-Intensive NLP Tasks," in Advances in Neural '
 'Information Processing Systems (33), pp. 9459-9474. <https://proceedings.neurips.cc/paper/2020/hash/6b493230205f780e1bc26945df7481e5-Abstract.html>',

 # 10.1145/3644815.3644956 — CAIN 2024, Lisbon, pp. 1-6
 'Lu, Q., Zhu, L., Xu, X., Liu, Y., Xing, Z., and Whittle, J. 2024. "A Taxonomy of Foundation '
 'Model Based Systems through the Lens of Software Architecture," in Proceedings of the '
 'IEEE/ACM 3rd International Conference on AI Engineering (CAIN), Lisbon, Portugal, pp. 1-6. <https://doi.org/10.1145/3644815.3644956>',

 # 10.1145/3487043 — TOSEM 31(2), Article 37e, 59 pp.
 'Martínez-Fernández, S., Bogner, J., Franch, X., Oriol, M., Siebert, J., Trendowicz, A., '
 'Vollmer, A. M., and Wagner, S. 2022. "Software Engineering for AI-Based Systems: A Survey," '
 'ACM Transactions on Software Engineering and Methodology (31:2), Article 37e. <https://doi.org/10.1145/3487043>',

 # 10.1145/3287560.3287596 — FAT* '19, Atlanta, GA, pp. 220-229
 'Mitchell, M., Wu, S., Zaldivar, A., Barnes, P., Vasserman, L., Hutchinson, B., Spitzer, E., '
 'Raji, I. D., and Gebru, T. 2019. "Model Cards for Model Reporting," in Proceedings of the '
 'Conference on Fairness, Accountability, and Transparency (FAT*), Atlanta, GA, pp. 220-229. <https://doi.org/10.1145/3287560.3287596>',

 # 10.6028/NIST.AI.100-1 — released 26 January 2023
 'NIST (National Institute of Standards and Technology). 2023. Artificial Intelligence Risk '
 'Management Framework (AI RMF 1.0), NIST AI 100-1. Gaithersburg, MD: National Institute of '
 'Standards and Technology. <https://doi.org/10.6028/NIST.AI.100-1>',

 # 10.18653/v1/2024.naacl-long.20 — Mexico City, pp. 338-354
 'Saad-Falcon, J., Khattab, O., Potts, C., and Zaharia, M. 2024. "ARES: An Automated '
 'Evaluation Framework for Retrieval-Augmented Generation Systems," in Proceedings of the '
 '2024 Conference of the North American Chapter of the Association for Computational '
 'Linguistics: Human Language Technologies (Volume 1: Long Papers), Mexico City, Mexico, '
 'pp. 338-354. <https://doi.org/10.18653/v1/2024.naacl-long.20>',
]


def render_references():
    lines = ['::: {custom-style="RefEntry"}', ""]
    for r in REFS:
        lines += [r, ""]
    lines.append(":::")
    return "\n".join(lines)


# ---------------------------------------------------------------------------
# ACIS requires that every in-text citation appear in the reference list and
# vice versa.  Checked on every build so the two cannot drift apart.
# ---------------------------------------------------------------------------
CITE = re.compile(r"^(?P<name>[A-ZÀ-Þ][^()]*?)(?P<etal> et al\.)? (?P<year>\d{4})[a-z]?$")

# the template allows both "(Ajzen 1991)" and the narrative "Ajzen (1991)", so the
# checker has to see both or it will report a real citation as missing
NARRATIVE = re.compile(
    r"([A-ZÀ-Þ][\w’'À-ÿ\-]+(?:\s+et al\.|\s+and\s+[A-ZÀ-Þ][\w’'À-ÿ\-]+)?)"
    r"\s*\((\d{4})[a-z]?\)")


def ref_keys():
    """(first-author surname, year, author-count) for each reference-list entry.

    The count drives the ACIS in-text form: one author is cited bare, two are
    cited as "A and B", three or more as "A et al.", and an organisation is
    cited by its own name.  Zero means an organisational author.
    """
    keys = []
    for r in REFS:
        m = re.match(r"(?P<name>.+?)[.,]\s*(?:\([^)]*\)\.\s*)?(?P<year>\d{4})\.", r)
        if not m:
            raise SystemExit(f"cannot parse reference: {r[:60]!r}")
        name = m.group("name")
        # personal names are "Surname, X." — organisations are used whole
        surname = name.split(",")[0] if "," in name else name
        # organisations may gloss their acronym, e.g. "NIST (National Institute…)"
        surname = re.sub(r"\s*\([^)]*\)", "", surname).strip()
        head = r[:r.index(m.group("year"))]
        n = len(re.findall(r"[A-ZÀ-Þ][\w’'À-ÿ\-]+,\s(?:[A-Z]\.\s?)+", head))
        keys.append((surname, m.group("year"), n))
    return keys


def expected_form(surname, n, entry):
    """The only in-text name ACIS accepts for a reference with n named authors."""
    if n == 0:
        return surname                      # organisational author
    if n == 1:
        return surname
    if n == 2:
        second = re.findall(r"[A-ZÀ-Þ][\w’'À-ÿ\-]+(?=,\s(?:[A-Z]\.\s?)+)", entry)[1]
        return f"{surname} and {second}"
    return f"{surname} et al."


def in_text_citations(md):
    """(in-text form, year, parenthetical group) for each citation in the prose.

    The form is reconstructed complete with any "et al.", because that suffix is
    exactly what distinguishes a correct citation from an incorrect one.
    """
    found = []
    for group in re.findall(r"\(([^()]*)\)", md):
        for frag in group.split(";"):
            m = CITE.match(frag.strip())
            if m:
                form = m.group("name").strip() + (m.group("etal") or "")
                found.append((form, m.group("year"), group))
    for form, year in NARRATIVE.findall(md):
        found.append((form.strip(), year, None))
    return found


def check_citations(md):
    refs = ref_keys()
    dupes = [k for k in refs if refs.count(k) > 1]
    if dupes:
        raise SystemExit(f"duplicate reference keys: {sorted(set(dupes))}")
    if [k[0] for k in refs] != sorted(k[0] for k in refs):
        raise SystemExit("reference list is not alphabetical by first author")

    # the in-text form ACIS demands, per reference
    forms = {}
    for (surname, year, n), entry in zip(refs, REFS):
        forms[expected_form(surname, n, entry)] = (surname, year, n)

    cited, problems = set(), []
    for name, year, group in in_text_citations(md):
        hit = forms.get(name)
        if hit and hit[1] == year:
            cited.add((hit[0], year))
        elif any(s == name or name.startswith(s + " ") for s, y, _ in refs if y == year):
            surname = next(s for s, y, _ in refs if y == year and
                           (s == name or name.startswith(s + " ")))
            n = next(k[2] for k in refs if k[0] == surname and k[1] == year)
            entry = REFS[refs.index((surname, year, n))]
            problems.append(
                f"'{name} {year}' is the wrong in-text form for a work with "
                f"{n or 'an organisational'} author(s): ACIS wants "
                f"'{expected_form(surname, n, entry)} {year}'")
        else:
            problems.append(f"in-text citation with no reference entry: {name} {year}")
        # multiple citations in one parenthesis must be alphabetical (ACIS style)
        if group is None:          # narrative citation: nothing to order
            continue
        names = [m.group("name").strip() for m in
                 (CITE.match(f.strip()) for f in group.split(";")) if m]
        names = [n.split(" and ")[0] if n not in
                 {k[0] for k in refs} else n for n in names]
        if len(names) > 1 and names != sorted(names):
            problems.append(f"citations not in alphabetical order: ({group})")

    for surname, year, _ in refs:
        if (surname, year) not in cited:
            problems.append(f"reference entry never cited: {surname} {year}")

    if problems:
        raise SystemExit("citation check failed:\n  " + "\n  ".join(sorted(set(problems))))
    counts = {}
    for surname, year, n in refs:
        counts[{0: "organisational", 1: "single-author"}.get(
            n, "two-author" if n == 2 else "three-or-more")] = \
            counts.get({0: "organisational", 1: "single-author"}.get(
                n, "two-author" if n == 2 else "three-or-more"), 0) + 1
    print(f"citation check: {len(cited)}/{len(refs)} references cited, no orphans "
          f"either way; in-text form correct for {counts}")


# ---------------------------------------------------------------------------
# page geometry: A4, 25 mm margins (1417 twips)
# ---------------------------------------------------------------------------
PG = ('<w:pgSz w:w="11906" w:h="16838"/>'
      '<w:pgMar w:top="1417" w:right="1417" w:bottom="1417" w:left="1417" '
      'w:header="709" w:footer="709" w:gutter="0"/>')
GEORGIA = '<w:rFonts w:ascii="Georgia" w:hAnsi="Georgia" w:cs="Georgia"/>'
ARIALR = ('<w:rFonts w:ascii="Arial Rounded MT Bold" w:hAnsi="Arial Rounded MT Bold" '
          'w:cs="Arial Rounded MT Bold"/>')
ARIALN = '<w:rFonts w:ascii="Arial Narrow" w:hAnsi="Arial Narrow" w:cs="Arial Narrow"/>'

HDR_RID, FTR_RID = "rIdAcisHeader", "rIdAcisFooter"
HDR_PART, FTR_PART = "word/header9.xml", "word/footer9.xml"
NS = ('xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" '
      'xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"')
TEXT_W = 11906 - 2 * 1417   # right tab stop


def hdr_line(left, right):
    return (
        '<w:p><w:pPr>'
        f'<w:tabs><w:tab w:val="right" w:pos="{TEXT_W}"/></w:tabs>'
        '<w:spacing w:before="0" w:after="0"/>'
        f'<w:rPr>{ARIALN}<w:sz w:val="22"/></w:rPr></w:pPr>'
        f'<w:r><w:rPr>{ARIALN}<w:sz w:val="22"/></w:rPr>'
        f'<w:t xml:space="preserve">{left}</w:t></w:r>'
        f'<w:r><w:rPr>{ARIALN}<w:sz w:val="22"/></w:rPr><w:tab/>'
        f'<w:t xml:space="preserve">{right}</w:t></w:r></w:p>'
    )


def header_xml():
    return ('<?xml version="1.0" encoding="UTF-8" standalone="yes"?>\n'
            f'<w:hdr {NS}>'
            + hdr_line("Australasian Conference on Information Systems", "")
            + hdr_line("2026, ECU", SHORT_TITLE)
            + '</w:hdr>')


def footer_xml():
    return ('<?xml version="1.0" encoding="UTF-8" standalone="yes"?>\n'
            f'<w:ftr {NS}>'
            '<w:p><w:pPr>'
            f'<w:tabs><w:tab w:val="right" w:pos="{TEXT_W}"/></w:tabs>'
            '<w:spacing w:before="0" w:after="0"/><w:jc w:val="right"/>'
            f'<w:rPr>{GEORGIA}<w:sz w:val="20"/></w:rPr></w:pPr>'
            f'<w:r><w:rPr>{GEORGIA}<w:sz w:val="20"/></w:rPr>'
            '<w:fldChar w:fldCharType="begin"/></w:r>'
            f'<w:r><w:rPr>{GEORGIA}<w:sz w:val="20"/></w:rPr>'
            '<w:instrText xml:space="preserve"> PAGE </w:instrText></w:r>'
            f'<w:r><w:rPr>{GEORGIA}<w:sz w:val="20"/></w:rPr>'
            '<w:fldChar w:fldCharType="end"/></w:r>'
            '</w:p></w:ftr>')


SECTPR = ('<w:sectPr>'
          f'<w:headerReference w:type="default" r:id="{HDR_RID}"/>'
          f'<w:footerReference w:type="default" r:id="{FTR_RID}"/>'
          + PG + '<w:cols w:space="720"/></w:sectPr>')

PAGEBREAK = ('<w:p><w:pPr><w:spacing w:before="0" w:after="0"/></w:pPr>'
             '<w:r><w:br w:type="page"/></w:r></w:p>')


# ---------------------------------------------------------------------------
# styles
# ---------------------------------------------------------------------------
def style(sid, *, font, size, bold=False, italic=False, align="both",
          spacing='w:before="120" w:after="0"', indent=None, caps=False,
          keep=False):
    p = []
    if keep:
        p.append("<w:keepNext/>")
    p.append(f"<w:spacing {spacing}/>")
    if indent:
        p.append(f"<w:ind {indent}/>")
    p.append(f'<w:jc w:val="{align}"/>')
    r = [font]
    if bold:
        r.append("<w:b/>")
    if italic:
        r.append("<w:i/>")
    if caps:
        r.append("<w:caps/>")
    r.append(f'<w:sz w:val="{size}"/><w:szCs w:val="{size}"/>')
    return (f'<w:style w:type="paragraph" w:customStyle="1" w:styleId="{sid}">'
            f'<w:name w:val="{sid}"/><w:pPr>{"".join(p)}</w:pPr>'
            f'<w:rPr>{"".join(r)}</w:rPr></w:style>')


CUSTOM_BY_ID = {
    "AcisTitle": style("AcisTitle", font=ARIALR, size="32", bold=True, align="left",
                       spacing='w:before="240" w:after="120"'),
    "SubType": style("SubType", font=ARIALR, size="24", bold=True, align="left",
                     spacing='w:before="0" w:after="240"'),
    "AbsHeading": style("AbsHeading", font=ARIALR, size="28", bold=True, align="left",
                        spacing='w:before="240" w:after="120"'),
    "JnlBody": style("JnlBody", font=GEORGIA, size="20",
                     spacing='w:before="120" w:after="0"'),
    "Caption": style("Caption", font=GEORGIA, size="22", italic=True, align="center",
                     spacing='w:before="60" w:after="180"'),
    "Figure": style("Figure", font=GEORGIA, size="20", align="center",
                    spacing='w:before="180" w:after="60"'),
    "RefEntry": style("RefEntry", font=GEORGIA, size="20",
                      indent='w:left="567" w:hanging="567"',
                      spacing='w:before="120" w:after="0"'),
}

BUILTIN = {   # (font, size, bold, caps, spacing)
    "Heading1": (ARIALR, "28", True, True,  'w:before="240" w:after="120"'),
    "Heading2": (ARIALR, "24", True, False, 'w:before="120" w:after="120"'),
    "Heading3": (ARIALR, "22", True, False, 'w:before="120" w:after="120"'),
    "FirstParagraph": (GEORGIA, "20", False, False, 'w:before="120" w:after="0"'),
    "BodyText": (GEORGIA, "20", False, False, 'w:before="120" w:after="0"'),
    "Compact": (GEORGIA, "20", False, False, 'w:before="120" w:after="0"'),
    "ListParagraph": (GEORGIA, "20", False, False, 'w:before="60" w:after="0"'),
}


def patch_styles(xml):
    xml = re.sub(r"(<w:docDefaults>.*?<w:rPrDefault>\s*<w:rPr>)(.*?)(</w:rPr>)",
                 lambda m: m.group(1) + GEORGIA +
                 '<w:sz w:val="20"/><w:szCs w:val="20"/>' + m.group(3),
                 xml, count=1, flags=re.S)
    for sid, (font, size, bold, caps, spacing) in BUILTIN.items():
        pat = re.compile(r'(<w:style [^>]*w:styleId="%s"[^>]*>)(.*?)(</w:style>)' % sid, re.S)
        m = pat.search(xml)
        if not m:
            continue
        body = m.group(2)
        keep = "<w:keepNext/>" if sid.startswith("Heading") else ""
        align = "left" if sid.startswith("Heading") else "both"
        ppr = f'<w:pPr>{keep}<w:spacing {spacing}/><w:jc w:val="{align}"/></w:pPr>'
        rpr = ("<w:rPr>" + font + ("<w:b/>" if bold else '<w:b w:val="0"/>')
               + ("<w:caps/>" if caps else "")
               + f'<w:sz w:val="{size}"/><w:szCs w:val="{size}"/></w:rPr>')
        parts = "".join(x.group(0) for x in
                        (re.search(r"<w:name [^/]*/>", body),
                         re.search(r"<w:basedOn [^/]*/>", body),
                         re.search(r"<w:next [^/]*/>", body)) if x)
        xml = xml[:m.start()] + m.group(1) + parts + ppr + rpr + m.group(3) + xml[m.end():]
    # one definition per styleId: replace pandoc's stub, append only the rest
    appended = []
    for sid, definition in CUSTOM_BY_ID.items():
        pat = re.compile(r'<w:style [^>]*w:styleId="%s"[^>]*>.*?</w:style>' % sid, re.S)
        if pat.search(xml):
            xml = pat.sub(lambda _: definition, xml, count=1)
        else:
            appended.append(definition)
    dupes = [sid for sid in CUSTOM_BY_ID
             if xml.count(f'w:styleId="{sid}"') + \
             sum(d.count(f'w:styleId="{sid}"') for d in appended) != 1]
    if dupes:
        raise SystemExit(f"duplicate style definitions survive: {dupes}")
    return xml.replace("</w:styles>", "".join(appended) + "</w:styles>")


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


def patch_tables(xml):
    out, pos = [], 0
    for m in re.finditer(r"<w:tbl>.*?</w:tbl>", xml, re.S):
        tbl = re.sub(r"<w:tblBorders>.*?</w:tblBorders>", "", m.group(0), flags=re.S)
        tbl = re.sub(r"(<w:tblPr>)", r"\1" + BOOKTABS, tbl, count=1)
        rows = list(re.finditer(r"<w:tr[ >].*?</w:tr>", tbl, re.S))
        if rows:
            first = rows[0].group(0)
            new = re.sub(r"<w:tcBorders>.*?</w:tcBorders>", "", first, flags=re.S)
            new = new.replace("<w:tcPr>", "<w:tcPr>" + HEADER_RULE)
            new = new.replace("<w:rPr>", "<w:rPr><w:b/>").replace(
                "<w:r><w:t", "<w:r><w:rPr><w:b/></w:rPr><w:t")
            tbl = tbl.replace(first, new, 1)
        # table text is set flush left: justifying short cells stretches the
        # inter-word spacing badly at this column width
        tbl = re.sub(r"<w:jc [^>]*/>", "", tbl)
        tbl = re.sub(r"<w:p(\s[^>]*)?>(?!<w:pPr)",
                     lambda m: m.group(0) + "<w:pPr/>", tbl)
        tbl = tbl.replace("<w:pPr/>", '<w:pPr><w:jc w:val="left"/></w:pPr>')
        tbl = tbl.replace("</w:pPr>", '<w:jc w:val="left"/></w:pPr>')
        tbl = tbl.replace('<w:jc w:val="left"/><w:jc w:val="left"/>',
                          '<w:jc w:val="left"/>')
        out += [xml[pos:m.start()], tbl]
        pos = m.end()
    out.append(xml[pos:])
    return "".join(out)


# ---------------------------------------------------------------------------
# Figure 1 placement.  pandoc's docx writer ignores width=/height= attributes
# and sizes every image to its own maximum (5.83in), which silently shrank the
# figure to 92.5% and undid the point of drawing it at its final width.  The
# extent is therefore set here, and the source attribute is checked against it.
# ---------------------------------------------------------------------------
EMU = 914400
FIG_W_IN, FIG_H_IN = 6.3, 3.2


def patch_figure_size(xml):
    n = 0
    for tag in ("wp:extent", "a:ext"):
        pat = re.compile(r"<%s (cx|cy)=\"\d+\" (?:cx|cy)=\"\d+\"\s*/>" % tag)
        def fix(m, tag=tag):
            return (f'<{tag} cx="{round(FIG_W_IN * EMU)}" '
                    f'cy="{round(FIG_H_IN * EMU)}"/>')
        xml, k = pat.subn(fix, xml)
        n += k
    if n == 0:
        raise SystemExit("figure extent not found: pandoc output changed shape")
    print(f"figure placed at {FIG_W_IN} x {FIG_H_IN} in "
          f"({n} extent elements set; pandoc's own sizing discarded)")
    return xml


def patch_document(xml):
    xml = patch_tables(xml)
    xml = patch_figure_size(xml)
    xml = xml.replace("<!--PAGEBREAK-->", "")
    i = xml.rfind("<w:sectPr")
    if i != -1:
        j = xml.index("</w:sectPr>", i) + len("</w:sectPr>")
        xml = xml[:i] + SECTPR + xml[j:]
    return xml


# ---------------------------------------------------------------------------
# pandoc leaves its reference document's font table in place (Aptos, Calibri,
# Cambria), so the package never declares the fonts it actually uses.  Arial
# Rounded MT Bold in particular is not a default Windows font, so a tool that
# re-renders the .docx has no substitution guidance and repaginates.  The PDF is
# the submission artefact and embeds every face, but the .docx should still be
# self-describing for anyone who opens it.
# ---------------------------------------------------------------------------
FONT_DECLS = (
    '<w:font w:name="Georgia"><w:panose1 w:val="02040502050405020303"/>'
    '<w:charset w:val="00"/><w:family w:val="roman"/>'
    '<w:pitch w:val="variable"/></w:font>'
    '<w:font w:name="Arial Narrow"><w:panose1 w:val="020B0606020202030204"/>'
    '<w:charset w:val="00"/><w:family w:val="swiss"/>'
    '<w:pitch w:val="variable"/></w:font>'
    '<w:font w:name="Arial Rounded MT Bold">'
    '<w:panose1 w:val="020F0704030504030204"/><w:charset w:val="00"/>'
    '<w:family w:val="swiss"/><w:pitch w:val="variable"/></w:font>'
)


# ---------------------------------------------------------------------------
# The theme's major/minor fonts are pandoc's (Aptos Display / Aptos).  Word
# resolves the explicit w:rFonts in styles.xml and never consults these, but
# renderers that resolve theme fonts instead will set the whole document in
# Aptos 11pt and repaginate.  Point the theme at the fonts the paper actually
# uses so a re-render lands in the same place.
# ---------------------------------------------------------------------------
def patch_theme(xml):
    for block, face in (("majorFont", "Arial Rounded MT Bold"),
                        ("minorFont", "Georgia")):
        def fix(m, face=face):
            return re.sub(r'<a:latin[^/]*/>',
                          f'<a:latin typeface="{face}"/>', m.group(0), count=1)
        xml = re.sub(r"<a:%s>.*?</a:%s>" % (block, block), fix, xml,
                     count=1, flags=re.S)
    return xml


def patch_font_table(xml):
    for name in ("Georgia", "Arial Narrow", "Arial Rounded MT Bold"):
        if f'w:name="{name}"' in xml:
            xml = re.sub(r'<w:font w:name="%s".*?</w:font>' % re.escape(name), "",
                         xml, flags=re.S)
    return xml.replace("</w:fonts>", FONT_DECLS + "</w:fonts>")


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
            elif item.filename == "word/_rels/document.xml.rels":
                rel = (f'<Relationship Id="{HDR_RID}" Type="http://schemas.openxmlformats.org/'
                       f'officeDocument/2006/relationships/header" Target="header9.xml"/>'
                       f'<Relationship Id="{FTR_RID}" Type="http://schemas.openxmlformats.org/'
                       f'officeDocument/2006/relationships/footer" Target="footer9.xml"/>')
                data = data.decode("utf-8").replace(
                    "</Relationships>", rel + "</Relationships>").encode("utf-8")
            elif item.filename == "[Content_Types].xml":
                ov = ('<Override PartName="/word/header9.xml" ContentType="application/'
                      'vnd.openxmlformats-officedocument.wordprocessingml.header+xml"/>'
                      '<Override PartName="/word/footer9.xml" ContentType="application/'
                      'vnd.openxmlformats-officedocument.wordprocessingml.footer+xml"/>')
                data = data.decode("utf-8").replace(
                    "</Types>", ov + "</Types>").encode("utf-8")
            elif item.filename in ("docProps/core.xml", "docProps/app.xml",
                                   "docProps/custom.xml"):
                data = blank_props(item.filename, data.decode("utf-8")).encode("utf-8")
            elif item.filename == "word/theme/theme1.xml":
                data = patch_theme(data.decode("utf-8")).encode("utf-8")
            elif item.filename == "word/fontTable.xml":
                data = patch_font_table(data.decode("utf-8")).encode("utf-8")
            elif item.filename == "word/settings.xml":
                x = data.decode("utf-8")
                # proofing/revision-save state can carry identity; drop it
                x = re.sub(r"<w:proofState[^/]*/>", "", x)
                x = re.sub(r"<w:rsids>.*?</w:rsids>", "", x, flags=re.S)
                data = x.encode("utf-8")
            zout.writestr(item, data)
        zout.writestr(HDR_PART, header_xml())
        zout.writestr(FTR_PART, footer_xml())
    shutil.move(tmp, path)


# ---------------------------------------------------------------------------
# double-blind: no identifying data anywhere in the document properties
# ---------------------------------------------------------------------------
EMPTY_CORE = ('dc:creator', 'cp:lastModifiedBy', 'dc:title', 'dc:subject',
              'dc:description', 'cp:keywords', 'cp:category', 'cp:contentStatus',
              'cp:revision', 'cp:lastPrinted')
EMPTY_APP = ('Company', 'Manager', 'Template', 'HyperlinkBase', 'Application',
             'AppVersion')


def blank_props(part, xml):
    if part == "docProps/custom.xml":
        return re.sub(r"<property\b.*?</property>", "", xml, flags=re.S)
    tags = EMPTY_CORE if part == "docProps/core.xml" else EMPTY_APP
    for tag in tags:
        xml = re.sub(rf"<{tag}(\s[^>]*)?>.*?</{tag}>", "", xml, flags=re.S)
        xml = re.sub(rf"<{tag}(\s[^>]*)?/>", "", xml)
    return xml


IDENTITY_LEAKS = ("nusrat", "lolinusrat", "@gmail", "/Users/")


def assert_blind(path, extra=()):
    """Fail loudly if any identifying string survives anywhere in the file."""
    raw = path.read_bytes()
    if path.suffix == ".docx":
        raw = b"".join(zipfile.ZipFile(path).read(n)
                       for n in zipfile.ZipFile(path).namelist())
    low = raw.lower()
    hits = [s for s in IDENTITY_LEAKS + tuple(extra) if s.encode().lower() in low]
    if hits:
        raise SystemExit(f"{path.name}: identifying data present: {hits}")
    print(f"blind check: {path.name} carries no identifying strings")


PDF = OUT.with_suffix(".pdf")

# ACIS wants a PDF; Word does the pagination, so Word does the conversion.
WORD_TO_PDF = '''
on run argv
  tell application "Microsoft Word"
    set d to open file name (item 1 of argv) with read only
    save as d file name (item 2 of argv) file format format PDF
    close d saving no
  end tell
end run
'''

# metadata keys a PDF writer may fill in from the account or the document
PDF_INFO_KEYS = ("Author", "Title", "Subject", "Keywords", "Creator", "Producer",
                 "Company", "Manager", "SourceModified")


def scrub_pdf(path):
    """Empty the /Info strings without moving a single byte.

    Cross-reference offsets are absolute, so the replacement is padded back to
    the original length with whitespace, which is legal between dict entries.
    """
    raw = path.read_bytes()
    for key in PDF_INFO_KEYS:
        pat = re.compile(rb"/" + key.encode() +
                         rb"\s*(\((?:\\.|[^()\\])*\)|<[0-9A-Fa-f]*>)")
        for m in reversed(list(pat.finditer(raw))):
            keep = b"/" + key.encode() + b" ()"
            raw = raw[:m.start()] + keep.ljust(m.end() - m.start()) + raw[m.end():]
    path.write_bytes(raw)


def assert_pdf_is_fresh(started):
    """Fail if Word did not actually write a new PDF during this export.

    A silently stale PDF is worse than a failed build: the .docx looks right and the
    submission artefact does not.  Word stamps /CreationDate at export, so a date
    older than the export we just ran means we are looking at a previous file.
    """
    m = re.search(rb"/CreationDate\s*\(D:(\d{14})", PDF.read_bytes())
    if not m:
        raise SystemExit(f"{PDF.name}: no /CreationDate — cannot confirm it is fresh")
    stamped = datetime.strptime(m.group(1).decode(), "%Y%m%d%H%M%S").timestamp()
    # Word writes the date in local time; allow a generous window either side
    if stamped < started - 3600:
        raise SystemExit(
            f"{PDF.name} was not rewritten by this export (stamped "
            f"{m.group(1).decode()}).  It is stale — do not submit it.")
    print(f"pdf freshness: /CreationDate {m.group(1).decode()} matches this export")


def export_pdf():
    """Export via Word, from a uniquely named copy.

    Word's `open` binds to an already-open document of the same name rather than
    re-reading the file, so exporting OUT directly while it is open in Word silently
    converts the stale in-memory version — and `close saving no` then discards the
    window.  Exporting a copy under a name Word cannot already have open avoids both.
    """
    stem = hashlib.sha256(OUT.read_bytes()).hexdigest()[:12]
    tmp_docx = ROOT / f".export-{stem}.docx"
    shutil.copy(OUT, tmp_docx)
    script = ROOT / ".word_to_pdf.applescript"
    script.write_text(WORD_TO_PDF, encoding="utf-8")
    started = time.time()
    try:
        subprocess.run(["osascript", str(script), str(tmp_docx), str(PDF)], check=True)
    finally:
        script.unlink()
        tmp_docx.unlink(missing_ok=True)
    assert_pdf_is_fresh(started)
    scrub_pdf(PDF)
    assert_blind(PDF)
    pages = len(re.findall(rb"/Type\s*/Page(?![s])", PDF.read_bytes()))
    print(f"wrote {PDF.name}  ({pages} pages: 1 title page + "
          f"{pages - 1} of body and references)")


STAMP = ROOT / ".build_acis.stamp"


def guard_manual_edits():
    """Refuse to overwrite a .docx that has been edited since it was built.

    The .docx is a build artefact: every run regenerates it from SRC, so an edit
    made in Word lives somewhere the next build destroys.  Detection is by content
    hash against a stamp written at the end of each build — comparing modification
    times cannot work, because a build always leaves the .docx newer than SRC.
    """
    if not (OUT.exists() and STAMP.exists()):
        return
    if hashlib.sha256(OUT.read_bytes()).hexdigest() != STAMP.read_text().strip():
        raise SystemExit(
            f"{OUT.name} has changed since it was last built: it looks hand-edited.\n"
            f"  Building now would discard those edits.\n"
            f"  Either port them into {SRC.name} (the source of record) first,\n"
            f"  or re-run with --force if the .docx really is stale.")


def write_stamp():
    STAMP.write_text(hashlib.sha256(OUT.read_bytes()).hexdigest() + "\n")


def main():
    if "--force" not in sys.argv:
        guard_manual_edits()
    md = SRC.read_text(encoding="utf-8")
    check_citations(md)
    want = f"{{width={FIG_W_IN}in height={FIG_H_IN}in}}"
    if want not in md:
        raise SystemExit(f"source figure attribute disagrees with build: want {want}")
    md = md.replace("<!--REFERENCES-->", render_references())
    md = md.replace("<!--PAGEBREAK-->", "```{=openxml}\n" + PAGEBREAK + "\n```")
    BUILD.write_text(md, encoding="utf-8")
    subprocess.run([
        "docker", "run", "--rm", "-v", f"{ROOT}:/data", "pandoc/core",
        f"/data/{BUILD.name}", "-f", "markdown+pipe_tables+raw_attribute-auto_identifiers",
        "-t", "docx", "--resource-path=/data", "-o", f"/data/{OUT.name}",
    ], check=True)
    patch_docx(OUT)
    BUILD.unlink()
    assert_blind(OUT)
    write_stamp()
    print(f"wrote {OUT.name}  ({len(REFS)} references)")
    if "--no-pdf" not in sys.argv:
        export_pdf()


if __name__ == "__main__":
    main()
