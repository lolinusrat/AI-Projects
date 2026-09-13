# Technology-substitution materials — frozen before the substitution

Recorded 2026-09-05 09:41 UTC. The protocol, the interface inventory it measures
against, and the script that produced that inventory were fixed before realization
B was stood up and before any file was substituted.

**What these digests establish, and what they do not.** A SHA-256 digest
establishes *integrity*: it identifies exactly which bytes were used, and lets you
confirm that the materials shipped here are those bytes. It does **not** establish
*chronology* — no digest can prove when it was computed. The ordering claim rests
on the recorded timestamp above and on the statement below that
`technology-substitution-results.md` did not yet exist at that point. A reviewer
who declines to take that timestamp on trust should read F3 as a result reported
against a criterion fixed in advance by the author, not as externally
pre-registered work; Section X-C of the paper states this limitation directly.

**What you can verify in this copy.** The inventory script is shipped unmodified,
so it reproduces its recorded digest exactly:

```
shasum -a 256 freeze_interface_inventory.py
```

The protocol and the before-inventory are redacted for anonymous review and will
**not** reproduce theirs. The note at the end of this file states exactly what was
removed from each and gives a records-only digest for the inventories that you can
verify instead.

```
eaf260db41121e9666ca6d749d43002b888d1a4ec32c2f2a309b4bc55a372c11  technology-substitution-protocol.md
3d13c250421186f297abe882fb1694f7ac5e83616b3b2c529b4cbf463207b11d  technology-substitution.before.sha256
5755805c40d126fbc756aeff78e99eac6759a2134e7c485d7ec6c04665e07e4b  freeze_interface_inventory.py
```

`technology-substitution-results.md` does not exist yet. Its absence at this
timestamp is the evidence that the protocol preceded the result; it is written
only after step 6 of the protocol's procedure.

## Amendment after freezing — one paragraph, no methodological content

On 2026-09-12, after the substitution, the protocol's closing paragraph under §10
was amended to remove a forward-looking sentence that had become false: it said
that whether the prototype repositories would be published "is an open decision
for the submission". They are not included, and the paragraph now says so
plainly. This is recorded rather than done quietly, because amending a frozen
document is exactly the kind of change a digest exists to expose.

The amendment breaks the whole-file digest listed above, which refers to the
protocol **as frozen on 2026-09-05**. The three states are:

```
eaf260db41121e9666ca6d749d43002b888d1a4ec32c2f2a309b4bc55a372c11  as frozen 2026-09-05
5f25c908087cd8492fcd9fbd9a1373a2219f48e9a615a727ceb6f3cdd591326a  as amended, unredacted
16a7869cb5b0a4c281bd4ec222d7a92eccc5f4093e4525c69677fe112f18ffd9  as shipped here (amended + anonymized)
```

**The methodological content is provably untouched.** The amended paragraph is the
last in the file, so everything that defines the experiment — the realizations,
the interface surfaces held fixed, the failure criterion, the permitted
within-domain change, the discrimination case, the reporting rules and the
threats stated in advance — is lines 1-233. In the copy shipped here those lines
digest to

```
9206b6f52ae1f518c4eedaf18581441523d48c9c5edff356ca7acf6ba70af8fe
```

which you can check with

```
head -233 technology-substitution-protocol.md | shasum -a 256
```

That value is unchanged by the amendment. Nothing that bears on what F3 tested,
or on what would have counted as a failure, was altered after the result was
known.

**Anonymous-review note — what was redacted, and what you can still verify.**

Two redactions were applied to this copy of the artifact for double-anonymous
review:

1. `technology-substitution.before.sha256` and `technology-substitution.after.sha256`
   — **line 2 only**, which recorded a local filesystem path, replaced by a
   placeholder. Every one of the per-file hash records is untouched.
2. `technology-substitution-protocol.md` §3 — one project name replaced by
   "a separate research application". One line, no other change.

The digests listed above are over the **unredacted** originals, so they will not
reproduce from this copy. That is expected, and it is why the following
reviewer-verifiable digests are given instead.

**The inventory records — the actual evidence — are verifiable here.** Excluding
the two header lines, both inventories digest to:

```
8d6915e8f18a95c38f397ba796312b6dace5df292c1c947b3cee5d8225435e7e
```

Check either file with:

```
tail -n +3 technology-substitution.before.sha256 | shasum -a 256
tail -n +3 technology-substitution.after.sha256  | shasum -a 256
```

**Both commands return the same digest, and that equality is the F3 result**: not
one of the 111 inventoried interface files changed across the substitution. A
reviewer can confirm the central claim of Section X-C from this artifact alone,
without the prototype repositories.

The protocol as shipped digests to
`16a7869cb5b0a4c281bd4ec222d7a92eccc5f4093e4525c69677fe112f18ffd9`; it differs
from the frozen original in the single line described above and in the closing
paragraph recorded under Amendment.
