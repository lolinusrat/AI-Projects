"""Assemble the public replication package that accompanies the arXiv preprint.

The package is built from the *named* artifact files at the paper folder root
(not the anonymised CAIN copies) and is laid out so the output folder can be
pushed as its own public GitHub repository and archived on Zenodo.

Only three public-facing edits are applied, to copies; the root files are
never modified:
  * README.md                  -- drops wording about the anonymous review copy
  * requirements-traceability  -- drops the CAIN build name and the
                                  double-anonymous-review planning section
  * technology-substitution-frozen.sha256.md -- replaced by an accurate
                                  named account of the 2026-09-12 protocol
                                  amendment and of what a reader can verify

Frozen evidence files (the inventories, the inventory script, both protocols)
are copied byte-for-byte so their digests still verify.

Usage:  python3 arXiv/build_replication_package.py
"""
import hashlib
import pathlib
import re
import shutil
import zipfile

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = ROOT / "arXiv" / "replication-package"
ZIP = ROOT / "arXiv" / "replication-package.zip"
TITLE = "A Capability-Based Reference Architecture for Enterprise AI Platforms"

FILES = [
    "README.md", "requirements-traceability.md", "alternative-decompositions.md",
    "commercial-platform-evidence-matrix.md", "documentary-triangulation.md",
    "falsification-assessment.md", "technology-substitution-protocol.md",
    "technology-substitution-frozen.sha256.md", "technology-substitution-results.md",
    "technology-substitution.before.sha256", "technology-substitution.after.sha256",
    "freeze_interface_inventory.py", "boundary-containment-negative-control-protocol.md",
    "boundary-containment-negative-control-results.md",
    "boundary-containment-negative-control.frozen.sha256",
    "negative-control.before.sha256", "negative-control.after.sha256",
]
BYTE_EXACT = {  # frozen evidence: must not change by a single byte
    "technology-substitution-protocol.md", "technology-substitution.before.sha256",
    "technology-substitution.after.sha256", "freeze_interface_inventory.py",
    "boundary-containment-negative-control-protocol.md",
    "boundary-containment-negative-control.frozen.sha256",
    "negative-control.before.sha256", "negative-control.after.sha256",
}


def sha(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def sub1(text: str, old: str, new: str, name: str) -> str:
    if text.count(old) != 1:
        raise SystemExit(f"{name}: expected exactly one occurrence of {old[:60]!r}")
    return text.replace(old, new)


def public_readme(t: str) -> str:
    t = sub1(t, "The frozen record identifies the **original, pre-anonymization** protocol; "
                "the anonymized review copy is redacted and deliberately does not reproduce "
                "that digest (see the note in that file). What verifies here: "
                "`freeze_interface_inventory.py` reproduces its digest exactly, and both "
                "interface inventories share one records-only digest.",
             "The inventory script and the before-inventory reproduce their frozen digests "
             "exactly; the protocol's methodology (lines 1-233) is unchanged since freezing, "
             "as the amendment note in that file shows; and both interface inventories share "
             "one records-only digest.", "README.md")
    t = sub1(t, "not pending work for this submission**", "not pending work**", "README.md")
    t = sub1(t, "the frozen, amended-unredacted and shipped-anonymized digests",
             "the frozen and amended digests", "README.md")
    t = sub1(t, "which of the three verify from this anonymized copy.",
             "which of the three verify from this copy.", "README.md")
    return t


def public_traceability(t: str) -> str:
    n = "requirements-traceability.md"
    t = sub1(t, "this is the full version, intended for the\nanonymized artifact archive.",
             "this is the full version.", n)
    t = sub1(t, "Reference numbers are those of the CAIN2027 build.",
             "Reference numbers are those of the paper's bibliography.", n)
    t, k = re.subn(r"\n### Anonymization\n.*?(?=\n## Open questions)", "\n", t, flags=re.S)
    if k != 1:
        raise SystemExit(f"{n}: anonymization section not found exactly once")
    return t


def public_frozen_record() -> str:
    proto = (ROOT / "technology-substitution-protocol.md").read_bytes()
    head233 = sha(b"".join(proto.splitlines(keepends=True)[:233]))
    before = (ROOT / "technology-substitution.before.sha256").read_bytes()
    after = (ROOT / "technology-substitution.after.sha256").read_bytes()
    rec = lambda b: sha(b"".join(b.splitlines(keepends=True)[2:]))
    if rec(before) != rec(after):
        raise SystemExit("inventory records differ -- the F3 result would not hold")
    return f"""# Technology substitution — frozen digests

Recorded 2026-09-05 09:41 UTC. The protocol, the interface inventory it measures
against, and the script that produced that inventory were fixed before
realization B was stood up and before any file was substituted.

```
eaf260db41121e9666ca6d749d43002b888d1a4ec32c2f2a309b4bc55a372c11  technology-substitution-protocol.md
3d13c250421186f297abe882fb1694f7ac5e83616b3b2c529b4cbf463207b11d  technology-substitution.before.sha256
5755805c40d126fbc756aeff78e99eac6759a2134e7c485d7ec6c04665e07e4b  freeze_interface_inventory.py
```

`technology-substitution-results.md` did not exist at this timestamp; it was
written only after step 6 of the protocol's procedure.

**What these digests establish, and what they do not.** A SHA-256 digest
establishes *integrity*: it identifies exactly which bytes were used and lets you
confirm the files shipped here are those bytes. It does **not** establish
*chronology* — no digest can prove when it was computed. The ordering claim rests
on the recorded timestamp above and on the absence of the results file at that
point. A reader who declines to take the timestamp on trust should read F3 as a
result reported against a criterion fixed in advance by the author, not as
externally pre-registered work; Section X-C of the paper states this limitation.

## What you can verify in this copy

The inventory script and the before-inventory are shipped unmodified and
reproduce their recorded digests exactly:

```
shasum -a 256 freeze_interface_inventory.py technology-substitution.before.sha256
```

Excluding their two header lines, the before- and after-inventories digest to
the same value, `{rec(before)}`:

```
tail -n +3 technology-substitution.before.sha256 | shasum -a 256
tail -n +3 technology-substitution.after.sha256  | shasum -a 256
```

**That equality is the F3 result**: not one of the 111 inventoried interface
files changed across the substitution. It can be confirmed from this package
alone, without the prototype repositories.

## Amendment after freezing — one paragraph, no methodological content

On 2026-09-12, after the substitution, the protocol's closing paragraph was
amended to remove a forward-looking sentence that had become false: it said that
whether the prototype repositories would be published was still open. They are
not included, and the paragraph now says so plainly. This is recorded rather
than done quietly, because amending a frozen document is exactly the kind of
change a digest exists to expose.

The amendment breaks the whole-file protocol digest above, which refers to the
protocol as frozen on 2026-09-05:

```
eaf260db41121e9666ca6d749d43002b888d1a4ec32c2f2a309b4bc55a372c11  as frozen 2026-09-05
{sha(proto)}  as amended (the copy shipped here)
```

The amended paragraph is the last in the file. Everything that defines the
experiment — the realizations, the interface surfaces held fixed, the failure
criterion, the permitted within-domain change, the discrimination case, the
reporting rules and the threats stated in advance — is lines 1-233, which the
amendment did not touch:

```
head -233 technology-substitution-protocol.md | shasum -a 256
{head233}
```
"""


def main():
    if OUT.exists():
        shutil.rmtree(OUT)
    OUT.mkdir(parents=True)
    for name in FILES:
        data = (ROOT / name).read_bytes()
        if name == "README.md":
            data = public_readme(data.decode()).encode()
        elif name == "requirements-traceability.md":
            data = public_traceability(data.decode()).encode()
        elif name == "technology-substitution-frozen.sha256.md":
            data = public_frozen_record().encode()
        (OUT / name).write_bytes(data)
        if name in BYTE_EXACT and sha(data) != sha((ROOT / name).read_bytes()):
            raise SystemExit(f"{name} changed; frozen evidence must be byte-exact")

    # frozen digests must still verify where the record says they do
    assert sha((OUT / "freeze_interface_inventory.py").read_bytes()).startswith("5755805c")
    assert sha((OUT / "technology-substitution.before.sha256").read_bytes()).startswith("3d13c250")
    assert sha((OUT / "boundary-containment-negative-control-protocol.md").read_bytes()).startswith("6c6e6483")

    # nothing that ties the public package to the anonymous review
    for p in OUT.iterdir():
        text = p.read_text(errors="ignore")
        for bad in ("CAIN", "anonymi", "double-anonymous", "Deriving and Testing", "HotCRP"):
            if bad.lower() in text.lower() and p.name not in BYTE_EXACT:
                raise SystemExit(f"{p.name} still mentions {bad!r}")

    (OUT / "CITATION.cff").write_text(f"""cff-version: 1.2.0
message: "If you use this replication package, please cite the paper and this package."
title: "Replication package for: {TITLE}"
type: dataset
authors:
  - family-names: Loli
    given-names: Nusrat
    affiliation: Independent Researcher
    orcid: "https://orcid.org/0009-0007-2942-8261"
license: CC-BY-4.0
preferred-citation:
  type: article
  title: "{TITLE}"
  authors:
    - family-names: Loli
      given-names: Nusrat
  year: 2026
  # add after arXiv assigns an identifier:
  # identifiers: [{{type: other, value: "arXiv:XXXX.XXXXX"}}]
""")
    (OUT / ".zenodo.json").write_text(f"""{{
  "title": "Replication package for: {TITLE}",
  "upload_type": "dataset",
  "creators": [{{"name": "Loli, Nusrat", "affiliation": "Independent Researcher",
                 "orcid": "0009-0007-2942-8261"}}],
  "description": "Evidence and reproduction steps for the paper's derivation and evaluation claims: requirements traceability, alternative decompositions, the 40-cell commercial-platform evidence matrix (Table 4), the 36-cell documentary triangulation (Table 5), the falsification assessment, and the frozen protocol, interface inventories, results and negative control of the technology-substitution experiment.",
  "license": "cc-by-4.0",
  "keywords": ["enterprise AI platform", "reference architecture", "capability model",
               "software architecture", "technology substitution", "replication package"]
}}
""")
    (OUT / "LICENSE").write_text(
        "Creative Commons Attribution 4.0 International (CC BY 4.0)\n"
        "https://creativecommons.org/licenses/by/4.0/legalcode\n\n"
        f"Copyright (c) 2026 Nusrat Loli\n")

    if ZIP.exists():
        ZIP.unlink()
    with zipfile.ZipFile(ZIP, "w", zipfile.ZIP_DEFLATED) as z:
        top = "replication-package/"
        d = zipfile.ZipInfo(top)
        d.external_attr, d.create_system = (0o40755 << 16) | 0x10, 3
        z.writestr(d, "")
        for p in sorted(OUT.iterdir()):
            zi = zipfile.ZipInfo.from_file(p, top + p.name)
            zi.external_attr, zi.create_system = 0o100644 << 16, 3
            zi.compress_type = zipfile.ZIP_DEFLATED
            z.writestr(zi, p.read_bytes())
    print(f"wrote {OUT.relative_to(ROOT)}/ ({len(list(OUT.iterdir()))} files) and {ZIP.name}")


if __name__ == "__main__":
    main()
