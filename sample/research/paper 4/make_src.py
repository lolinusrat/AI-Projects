#!/usr/bin/env python3
"""Assemble Paper_4.src.md from the locked section drafts.

Deterministic and re-runnable: edit a draft, re-run this, rebuild the docx.
Replaces the earlier ad-hoc merge, which demoted headings in two passes and
collapsed every subsection into a top-level section.
"""
import re, pathlib

ORDER = ["draft-abstract.md", "draft-section-1.md", "draft-section-2.md",
         "draft-section-3.md", "draft-section-4.md", "draft-sections-5-7.md",
         "draft-section-8.md", "draft-section-9.md", "draft-section-10.md",
         "draft-section-11.md"]

ROMAN = "I II III IV V VI VII VIII IX X XI XII".split()

# --- Unicode notation -> LaTeX, so pandoc emits native Word (OMML) equations --
SPECIAL = {
    "F(o) = { l ∈ L : I(o) ⊆ A(l) ∧ cut(l | S, X) ∧ α(l) ⊇ responses required by o }":
        r"$F(o)=\{\,l \in L : I(o) \subseteq A(l) \wedge \mathit{cut}(l \mid S,X) \wedge \alpha(l) \supseteq R(o)\,\}$",
}

MATH = {"∈": r"\in ", "⊆": r"\subseteq ", "⊇": r"\supseteq ", "∧": r"\wedge ",
        "⪰": r"\succeq ", "≠": r"\neq ", "Δ": r"\Delta ", "α": r"\alpha ",
        "⟨": r"\langle ", "⟩": r"\rangle ", "…": r"\dots ", "₁": "_1", "ₙ": "_n",
        "ₐ": "_a", "\\": r"\setminus ", "|": r"\mid ", "{": r"\{", "}": r"\}"}
MATHY = re.compile(r"[∈⊆⊇∧⪰≠Δα⟨⟩…₁ₙₐ]|\bI\(o\)|\bA\(l\)|\bF\(o\)|cut-scope|\bl_b\b")

def to_math(inner: str) -> str:
    """Single pass, so a replacement's own backslash is never re-substituted.

    (An earlier two-pass version rewrote the backslash of \\in into \\setminus in.)
    """
    pat = re.compile("|".join(re.escape(k) for k in sorted(MATH, key=len, reverse=True)))
    out = pat.sub(lambda m: MATH[m.group(0)], inner)
    out = out.replace("cut-scope", r"\mathit{cut}").replace("cut(", r"\mathit{cut}(")
    # bare English inside an equation must be typeset as text, not variables
    out = re.sub(r"(?<![\\])\b(responses required by|responses|required|by)\b",
                 "", out)
    out = re.sub(r"\s+", " ", out).strip()
    return f"${out}$"


PROSE_SET = re.compile(r"\{[^}]*\b(?:[a-z]+\s+){3,}")


def convert_backticks(text: str) -> str:
    def repl(m):
        inner = m.group(1)
        if inner in SPECIAL:
            return SPECIAL[inner]
        if PROSE_SET.search(inner):
            # keep the symbol in math, the members as ordinary text
            head, _, tail = inner.partition("=")
            return f"${head.strip()}$ = {tail.strip()}"
        return to_math(inner) if MATHY.search(inner) else f"*{inner}*"
    return re.sub(r"`([^`]+)`", repl, text)


# --- citations: phrase -> phrase with [@key] inserted, whitespace-tolerant ----
CITES = [
 ("The EU AI Act states obligations for logging",
  "The EU AI Act [@aiact] states obligations for logging"),
 ("the NIST AI Risk Management Framework and its Generative AI Profile supply outcomes",
  "the NIST AI Risk Management Framework [@airmf] and its Generative AI Profile [@nist6001] supply outcomes"),
 ("ISO/IEC 42001 defines an AI management system with a control annex",
  "ISO/IEC 42001 [@iso42001] defines an AI management system with a control annex"),
 ("states that it does not inspect payload content:",
  "states that it does not inspect payload content [@vpcsc]:"),
 ("Multi-layered guardrail architectures establish defence in depth as an architectural strategy;",
  "Multi-layered guardrail architectures [@swisscheese] establish defence in depth as an architectural strategy;"),
 ("Complete mediation and reference-monitor principles establish the importance of unbypassable mediation, and XACML and zero trust architecture the separation of decision from enforcement;",
  "Complete mediation [@saltzer] and reference-monitor principles [@anderson] establish the importance of unbypassable mediation, and XACML [@xacml] and zero trust architecture [@zta] the separation of decision from enforcement;"),
 ("Closest is SARC, which compiles constraints to four enforcement sites",
  "Closest is SARC [@sarc], which compiles constraints to four enforcement sites"),
 ("The EU AI Act states requirements for risk management",
  "The EU AI Act [@aiact] states requirements for risk management"),
 ("the NIST AI Risk Management Framework and its Generative AI Profile express outcomes and suggested actions; ISO/IEC 42001 defines an",
  "the NIST AI Risk Management Framework [@airmf] and its Generative AI Profile [@nist6001] express outcomes and suggested actions; ISO/IEC 42001 [@iso42001] defines an"),
 ("mappings from AI Act requirements to verification activities, and audit-evidence attribution schemes such as CEDAR-42001",
  "mappings from AI Act requirements to verification activities [@buscemi], and audit-evidence attribution schemes such as CEDAR-42001 [@cedar]"),
 ("The Responsible AI Pattern Catalogue (Lu et al., *ACM CSUR* 2024) is the most systematic attempt to",
  "The Responsible AI Pattern Catalogue [@raipatterns] is the most systematic attempt to"),
 ("Koch's layered translation method goes furthest in that direction.",
  "Koch's layered translation method [@koch] goes furthest in that direction."),
 ("Complete mediation (Saltzer and Schroeder) and the reference monitor (Anderson) establish",
  "Complete mediation [@saltzer] and the reference monitor [@anderson] establish"),
 ("is standardised in XACML and central to NIST's zero trust architecture,",
  "is standardised in XACML [@xacml] and central to NIST's zero trust architecture [@zta],"),
 ("architectural tactics (Bass, Clements and Kazman) established the pattern",
  "architectural tactics [@bass] established the pattern"),
 ("AgentSpec (Wang, Poskitt and Sun, ICSE 2026) provides a domain-specific language",
  "AgentSpec [@agentspec] provides a domain-specific language"),
 ("Progent (Shi et al.) represents privilege",
  "Progent [@progent] represents privilege"),
 ("MI9, the Organizational Control Layer and five-plane runtime architectures each propose enforcement machinery",
  "MI9 [@mi9], the Organizational Control Layer [@ocl] and five-plane runtime architectures [@fiveplane] each propose enforcement machinery"),
 ("Bensalem et al. argue that", "Bensalem et al. [@bensalem] argue that"),
 ("ActPlane (Zheng et al.) demonstrates the same tension",
  "ActPlane [@actplane] demonstrates the same tension"),
 ("The Swiss Cheese model (Shamsujjoha et al., ICSA 2025) contributes",
  "The Swiss Cheese model [@swisscheese] contributes"),
 ("SARC (Besanson) is the closest methodological antecedent",
  "SARC [@sarc] is the closest methodological antecedent"),
 ("Hoepman's privacy design strategies derive eight",
  "Hoepman's privacy design strategies [@hoepman] derive eight"),
 ("the ten risks of the OWASP Top 10 for Agentic Applications",
  "the ten risks of the OWASP Top 10 for Agentic Applications [@owasp]"),
 ("the GDPR, the CSA AI Controls Matrix, NIST SP 800-218A, and Chapter V of the EU AI Act",
  "the GDPR [@gdpr], the CSA AI Controls Matrix [@csaaicm], NIST SP 800-218A [@ssdf218a], and Chapter V of the EU AI Act [@aiact]"),
 ("**Google VPC Service Controls** was predicted", "**Google VPC Service Controls** [@vpcsc] was predicted"),
 ("**Microsoft Purview** was predicted", "**Microsoft Purview** [@purview] was predicted"),
 ("**Google Model Armor** was flagged", "**Google Model Armor** [@modelarmor] was flagged"),
 ("Microsoft Foundry permits deletion", "Microsoft Foundry [@foundry] permits deletion"),
 ("Azure Container Apps dynamic sessions enforce exactly there",
  "Azure Container Apps dynamic sessions [@aca] enforce exactly there"),
 ("One predicted enforcement at the Vertex AI Model Registry,",
  "One predicted enforcement at the Vertex AI Model Registry [@vertexreg],"),
 ("detective evaluation for Amazon SageMaker Model Monitor;",
  "detective evaluation for Amazon SageMaker Model Monitor [@sagemaker];"),
]


def apply_cites(text):
    hits = 0
    for old, new in CITES:
        pat = re.compile(r"\s+".join(map(re.escape, old.split())))
        text, n = pat.subn(lambda m: new, text, count=1)
        hits += n
        if not n:
            print(f"  WARNING citation anchor not found: {old[:60]}")
    print(f"  citations inserted: {hits}/{len(CITES)}")
    return text


def demote(text: str) -> str:
    """Single pass, deepest first, so levels never collide."""
    return re.sub(r"^(#{2,3}) ", lambda m: "#" * (len(m.group(1)) - 1) + " ", text,
                  flags=re.M)

def number_headings(text: str) -> str:
    sec, sub = 0, 0
    out = []
    for line in text.split("\n"):
        if line.startswith("# "):
            sec += 1; sub = 0
            out.append(f"# {ROMAN[sec-1]}. {line[2:]}")
        elif line.startswith("## "):
            out.append(f"## {chr(65+sub)}. {line[3:]}"); sub += 1
        else:
            out.append(line)
    return "\n".join(out)

def main():
    parts = []
    for f in ORDER:
        t = pathlib.Path(f).read_text(encoding="utf-8")
        t = re.sub(r"<!--.*?-->", "", t, flags=re.S).strip()
        parts.append(t)
    doc = "\n\n".join(parts)
    doc = doc.replace("## Abstract\n\n", "", 1)
    doc = demote(doc)
    doc = re.sub(r"^# \d+(\.\d+)? ", "# ", doc, flags=re.M)
    doc = re.sub(r"^## \d+\.\d+ ", "## ", doc, flags=re.M)

    # residual overclaim, corrected on review
    doc = re.sub(r"\s+".join(map(re.escape,
        "The common failure the method detects in deployed architectures is not a missing control but an *unstated* residual — a control that approximates a predicate it cannot evaluate, presented as though it enforced it.".split())),
        "One failure the method exposes is an unstated residual --- a control that approximates a "
        "predicate it cannot fully evaluate, presented without stating where its competence ends.", doc)

    doc = apply_cites(doc)
    doc = convert_backticks(doc)
    doc = doc.replace('*\u03c0_o*', '$\\pi_o$')
    doc = doc.replace(
        "and the **deficit** at a location is",
        "where $R(o)$ denotes the responses the obligation requires, "
        "and the **deficit** at a location is", 1)

    i = doc.index("\n# ")
    abstract, body = doc[:i].strip(), doc[i:].lstrip("\n")
    body = number_headings(body)

    front = f'''::: {{custom-style="PaperTitle"}}
From Obligation to Enforcement Point: A Deficit-Driven Method for Placing AI Governance Controls in Enterprise Architectures
:::

::: {{custom-style="PaperAuthor"}}
Nusrat Loli
:::

::: {{custom-style="PaperAffiliation"}}
Independent Researcher, Sydney, Australia
:::

::: {{custom-style="PaperEmail"}}
lolinusrat@gmail.com
:::

::: {{custom-style="Abstract"}}
***Abstract*—** {" ".join(abstract.split())}
:::

::: {{custom-style="Abstract"}}
***Index Terms*—** AI governance, software architecture, enterprise AI, responsible AI, architectural decision-making, policy enforcement, agentic AI.
:::

'''
    out = front + body + "\n\n# References\n\n<!--REFERENCES-->\n"
    pathlib.Path("Paper_4.src.md").write_text(out, encoding="utf-8")
    secs = len(re.findall(r"^# ", out, flags=re.M))
    subs = len(re.findall(r"^## ", out, flags=re.M))
    print(f"Paper_4.src.md: {secs} sections, {subs} subsections, "
          f"{len(re.findall(r'[$]', out))//2} inline equations")

if __name__ == "__main__":
    main()
