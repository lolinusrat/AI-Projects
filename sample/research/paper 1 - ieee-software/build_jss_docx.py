#!/usr/bin/env python3
"""Build an editing-quality .docx from the JSS DRAFT11 source.

NOT submission formatting: JSS/Elsevier style is still outstanding (see
CITATION-AUDIT-2026-09-12.md §4). This produces a clean, readable Word file for
reviewing and hand-editing, with the verified reference list injected.

pandoc is not installed natively; this uses the pandoc/core Docker image with
--from=gfm, per the project's established build path.
"""
import importlib.util, os, re, subprocess, sys

HERE = os.path.dirname(os.path.abspath(__file__))
SRC  = os.path.join(HERE, "Software-Architecture-AI-Native-JSS-DRAFT11.src.md")
OUT  = os.path.join(HERE, "Software-Architecture-AI-Native-JSS-DRAFT11.docx")
TMP  = os.path.join(HERE, ".draft11-build.md")

# reuse the audited reference list rather than duplicating it
spec = importlib.util.spec_from_file_location("b", os.path.join(HERE, "build_ieee_software.py"))
mod  = importlib.util.module_from_spec(spec)
try:
    spec.loader.exec_module(mod)
except SystemExit:
    pass
REFS = mod.REFS

md = open(SRC, encoding="utf-8").read()

# strip the build-note HTML comments; render the reference list
md = re.sub(r"<!--.*?-->", "", md, flags=re.S)
refs = "\n".join(f"{i}. {r}" for i, r in enumerate(REFS, start=1))
md = md.rstrip() + "\n\n" + refs + "\n"

open(TMP, "w", encoding="utf-8").write(md)
cmd = ["docker", "run", "--rm", "-v", f"{HERE}:/data", "-w", "/data", "pandoc/core",
       "--from=gfm", "--to=docx", "--standalone",
       "--resource-path=/data", "-o", os.path.basename(OUT), os.path.basename(TMP)]
r = subprocess.run(cmd, capture_output=True, text=True)
os.remove(TMP)
if r.returncode:
    print(r.stderr, file=sys.stderr); sys.exit(r.returncode)
print(f"wrote {os.path.basename(OUT)}  ({len(REFS)} references, "
      f"{os.path.getsize(OUT):,} bytes)")
