#!/usr/bin/env python3
"""Build a clean, fully-readable Project_Synapse_Design.docx from DESIGN.md.

DESIGN.md is the source of truth (mermaid renders on GitHub). This script only
touches a temporary copy, and fixes three Word-readability problems the default
`pandoc DESIGN.md -o x.docx` has:

  1. ```mermaid blocks show as raw `flowchart LR` code  -> converted to ASCII.
  2. Wide ASCII diagrams overflow the page               -> 8pt code font +
     0.75in margins via a tuned reference template.
  3. Sections run together                               -> page break per H2.

The manual Table of Contents' GitHub-style anchors only resolve when read with
the `gfm` reader (the default markdown reader hashes them and every TOC link
breaks in Word). `raw_attribute` is what lets the page-break blocks through.

Usage:  python build_design_docx.py       (needs pandoc on PATH, or pypandoc)
"""
import re, os, zipfile, tempfile, shutil, textwrap

ROOT = os.path.dirname(os.path.abspath(__file__))
SRC  = os.path.join(ROOT, "DESIGN.md")
OUT  = os.path.join(ROOT, "Project_Synapse_Design.docx")

try:
    import pypandoc
except ImportError:
    raise SystemExit("pip install pypandoc-binary  (bundles pandoc)")

PAGE_BREAK = ('\n\n```{=openxml}\n'
              '<w:p><w:r><w:br w:type="page"/></w:r></w:p>\n```\n\n')


def mermaid_to_ascii(body: str) -> str:
    """Render a linear mermaid flowchart as a vertical ASCII box chain."""
    labels = {m.group(1): m.group(2).replace('<br/>', ' ').replace('<br>', ' ').strip()
              for m in re.finditer(r'(\w+)\[([^\]]+)\]', body)}
    order, seen = [], set()
    for a, b in re.findall(r'(\w+)\s*-->\s*(\w+)', body):
        for n in (a, b):
            if n not in seen:
                seen.add(n); order.append(n)
    steps = [labels.get(n, n) for n in order]
    width = max((len(s) for s in steps), default=0) + 4
    out = []
    for i, s in enumerate(steps):
        pad = (width - len(s)) // 2
        out += ['┌' + '─' * width + '┐',
                '│' + ' ' * pad + s + ' ' * (width - pad - len(s)) + '│',
                '└' + '─' * width + '┘']
        if i < len(steps) - 1:
            out += [' ' * (width // 2) + '│', ' ' * (width // 2) + '▼']
    return '\n'.join(out)


def build_cover(md: str) -> str:
    """Replace DESIGN.md's GitHub top matter with a clean Word cover page.

    Drops the redundant H1 (the title block replaces it) and the maintainer-only
    'Distributable version' build note, and promotes the value proposition to a
    YAML title block (title / subtitle / author / date / abstract) that pandoc
    renders as a centered cover.
    """
    vp = re.search(r'> \*\*Value proposition\.\*\*(.*?)\n\n', md, re.S)
    tagline = ''
    if vp:
        tagline = ' '.join(re.sub(r'^\s*>\s?', '', vp.group(1), flags=re.M).split())
    # strip the H1 and the two leading blockquotes from the body
    md = re.sub(r'^# Project Synapse.*\n', '', md, count=1, flags=re.M)
    md = re.sub(r'> \*\*Value proposition\.\*\*.*?\n\n', '', md, count=1, flags=re.S)
    md = re.sub(r'> \*\*Distributable version:\*\*.*?\n\n', '', md, count=1, flags=re.S)
    md = re.sub(r'^\s*(?:-{3,}\s*\n)+', '', md.lstrip('\n'))  # drop leading rules
    abstract = ''.join('  ' + ln + '\n' for ln in textwrap.wrap(tagline, 88))
    yaml = ("---\n"
            "title: Project Synapse\n"
            "subtitle: A Production GraphRAG Platform — Design & Architecture\n"
            "author: Nusrat\n"
            "abstract: >\n" + abstract +
            "---\n\n")
    return yaml + md


def preprocess(md: str) -> str:
    md = re.sub(r'```mermaid\n(.*?)```',
                lambda m: "```\n" + mermaid_to_ascii(m.group(1)) + "\n```",
                md, flags=re.S)
    md = build_cover(md)
    lines, out, in_code = md.split('\n'), [], False
    for ln in lines:
        if ln.startswith('```'):
            in_code = not in_code
        if not in_code and re.match(r'^## ', ln):
            out.append(PAGE_BREAK)
        out.append(ln)
    return '\n'.join(out)


def tuned_reference(work: str) -> str:
    """Generate pandoc's reference skeleton, then shrink code font + widen margins."""
    ref = os.path.join(work, "reference.docx")
    pypandoc.convert_text('# x', 'docx', format='md', outputfile=ref)
    skel = os.path.join(work, "skel")
    with zipfile.ZipFile(ref) as z:
        z.extractall(skel)

    styles_p = os.path.join(skel, 'word', 'styles.xml')
    s = open(styles_p).read().replace(
        '<w:rFonts w:ascii="Consolas" w:hAnsi="Consolas" />\n      <w:sz w:val="22" />',
        '<w:rFonts w:ascii="Consolas" w:hAnsi="Consolas" />\n'
        '      <w:sz w:val="16" />\n      <w:szCs w:val="16" />')
    open(styles_p, 'w').write(s)

    doc_p = os.path.join(skel, 'word', 'document.xml')
    d = open(doc_p).read().replace(
        '<w:sectPr>\n      <w:footnotePr>',
        '<w:sectPr>\n'
        '      <w:pgSz w:w="12240" w:h="15840" />\n'
        '      <w:pgMar w:top="1440" w:right="1080" w:bottom="1440" w:left="1080" '
        'w:header="720" w:footer="720" w:gutter="0" />\n'
        '      <w:footnotePr>')
    open(doc_p, 'w').write(d)

    tuned = os.path.join(work, "reference_tuned.docx")
    with zipfile.ZipFile(tuned, 'w', zipfile.ZIP_DEFLATED) as z:
        for base, _, files in os.walk(skel):
            for f in files:
                full = os.path.join(base, f)
                z.write(full, os.path.relpath(full, skel))
    return tuned


def main():
    work = tempfile.mkdtemp(prefix="synapse_docx_")
    try:
        md_out = os.path.join(work, "design_docx.md")
        open(md_out, 'w').write(preprocess(open(SRC).read()))
        ref = tuned_reference(work)
        pypandoc.convert_file(
            md_out, 'docx', format='gfm+raw_attribute+yaml_metadata_block',
            outputfile=OUT,
            extra_args=[f'--resource-path={ROOT}', f'--reference-doc={ref}',
                        '--syntax-highlighting=tango'])
        print(f"built {OUT} ({os.path.getsize(OUT):,} bytes)")
    finally:
        shutil.rmtree(work, ignore_errors=True)


if __name__ == "__main__":
    main()
