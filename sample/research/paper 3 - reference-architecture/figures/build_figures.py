"""Figures for 'A Capability-Based Reference Architecture for Enterprise AI Platforms'.

Drawn at close to final size so labels keep their true point size at the 4.8in
LNCS text width. House style shared with the other papers: rounded rectangles,
slate strokes, blue accent for the platform, amber for assurance, green for
sustainment.

Run with the interpreter that has matplotlib:
  "…/Adaptive_Multi-Agent_Code_Review_System/.venv/bin/python3" build_figures.py
"""
import pathlib
import textwrap

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import FancyBboxPatch, FancyArrowPatch

SLATE = "#3f4b5b"
SLATE_LIGHT = "#6b7686"
INK = "#1c232d"
BLUE, BLUE_FILL = "#1f5faa", "#e8f0fe"
AMBER, AMBER_FILL = "#b45309", "#fef3c7"
GREEN, GREEN_FILL = "#15803d", "#dcfce7"
GREY, GREY_FILL = "#475569", "#f1f5f9"

for fam in ("Arial", "DejaVu Sans"):  # Helvetica.ttc carries no separate bold face
    try:
        matplotlib.font_manager.findfont(fam, fallback_to_default=False)
        plt.rcParams["font.family"] = fam
        break
    except Exception:
        continue

OUT = pathlib.Path(__file__).resolve().parent
DOC = OUT.parent / "media"


def canvas(w, h):
    fig, ax = plt.subplots(figsize=(w, h))
    ax.set_xlim(0, 100)
    ax.set_ylim(0, 100)
    ax.axis("off")
    return fig, ax


def box(ax, x, y, w, h, text, *, fill="white", edge=SLATE, fs=7.0, bold=False,
        sub=None, sub_fs=5.8, wrap=None, dashed=False, lw=0.9, color=INK):
    ax.add_patch(FancyBboxPatch(
        (x, y), w, h, boxstyle="round,pad=0,rounding_size=1.6",
        linewidth=lw, edgecolor=edge, facecolor=fill,
        linestyle=(0, (3.5, 2.2)) if dashed else "solid"))
    label = textwrap.fill(text, wrap) if wrap else text
    if sub:
        ax.text(x + w / 2, y + h * 0.62, label, ha="center", va="center",
                fontsize=fs, color=color, fontweight="bold" if bold else "normal",
                linespacing=1.2)
        ax.text(x + w / 2, y + h * 0.28, textwrap.fill(sub, 40), ha="center",
                va="center", fontsize=sub_fs, color=SLATE_LIGHT, linespacing=1.2)
    else:
        ax.text(x + w / 2, y + h / 2, label, ha="center", va="center",
                fontsize=fs, color=color, fontweight="bold" if bold else "normal",
                linespacing=1.2)


def arrow(ax, p0, p1, *, dashed=False, color=SLATE_LIGHT, lw=0.9, scale=6):
    ax.add_patch(FancyArrowPatch(
        p0, p1, arrowstyle="-|>", mutation_scale=scale, linewidth=lw, color=color,
        shrinkA=0, shrinkB=0, linestyle=(0, (3.2, 2.2)) if dashed else "solid"))


def save(fig, name):
    fig.tight_layout(pad=0.15)
    fig.savefig(DOC / f"{name}.png", dpi=400, facecolor="white")
    fig.savefig(OUT / f"{name}.pdf", facecolor="white")
    fig.savefig(OUT / f"{name}.svg", facecolor="white")
    plt.close(fig)
    print("wrote", name)


# ---------------------------------------------------------------------------
# Fig. 1 — design science research process
# ---------------------------------------------------------------------------
def fig_method():
    fig, ax = canvas(6.0, 1.95)
    steps = ["Problem\nidentification", "Requirements", "Capability\nmodel",
             "Reference\narchitecture", "Demonstration", "Evaluation"]
    n = len(steps)
    gap, w = 1.6, (100 - 1.6 * (n - 1)) / n
    for i, s in enumerate(steps):
        x = i * (w + gap)
        accent = i in (2, 3)
        box(ax, x, 40, w, 34, s,
            fill=BLUE_FILL if accent else GREY_FILL,
            edge=BLUE if accent else GREY, fs=6.4, bold=accent)
        if i < n - 1:
            arrow(ax, (x + w, 57), (x + w + gap - 0.2, 57))
    # feedback
    ax.plot([100 - w / 2, 100 - w / 2], [40, 26], color=SLATE_LIGHT, lw=0.9,
            linestyle=(0, (3.2, 2.2)))
    ax.plot([100 - w / 2, 2 * (w + gap) + w / 2], [26, 26], color=SLATE_LIGHT,
            lw=0.9, linestyle=(0, (3.2, 2.2)))
    arrow(ax, (2 * (w + gap) + w / 2, 26), (2 * (w + gap) + w / 2, 39.5), dashed=True)
    ax.text(50, 21, "refinement", ha="center", va="center", fontsize=5.6,
            color=SLATE_LIGHT, style="italic")
    save(fig, "figure0_method")


# ---------------------------------------------------------------------------
# Fig. 2 — capability model
# ---------------------------------------------------------------------------
def fig_capability_model():
    fig, ax = canvas(6.0, 3.45)
    groups = [
        ("P L A T F O R M   C O N S U M P T I O N", GREY, GREY_FILL,
         ["Developer\nExperience"]),
        ("E X E C U T I O N", BLUE, BLUE_FILL,
         ["AI Runtime", "Model\nServices", "Knowledge\nServices", "Agent\nServices"]),
        ("A S S U R A N C E", AMBER, AMBER_FILL, ["Governance", "Security", "Evaluation"]),
        ("S U S T A I N M E N T", GREEN, GREEN_FILL, ["Operations", "Platform\nManagement"]),
    ]
    rows = [(98.0, 21.0), (74.0, 21.0), (50.0, 21.0), (26.0, 21.0)]
    for (title, edge, fill, items), (top, h) in zip(groups, rows):
        ax.add_patch(FancyBboxPatch(
            (1.0, top - h), 98.0, h, boxstyle="round,pad=0,rounding_size=1.6",
            linewidth=0.9, edgecolor=edge, facecolor=fill, alpha=0.45))
        ax.text(3.5, top - 4.0, title, ha="left", va="center", fontsize=5.6,
                color=edge, fontweight="bold")
        k = len(items)
        iw = (94.0 - 2.0 * (k - 1)) / k
        for j, it in enumerate(items):
            box(ax, 3.0 + j * (iw + 2.0), top - h + 3.0, iw, h - 10.0, it,
                fill="white", edge=edge, fs=6.6, bold=True)
    save(fig, "figure1_capability_model")


# ---------------------------------------------------------------------------
# Fig. 3 — reference architecture
# ---------------------------------------------------------------------------
def fig_reference_architecture():
    """Assurance spans execution (D3) rather than sitting beneath it."""
    fig, ax = canvas(6.0, 3.6)
    ax.set_ylim(14, 101)          # assurance no longer needs its own row
    EXEC_R = 73.0                      # execution region ends here; assurance to its right
    rows = {"dx": (99, 10), "app": (86, 10), "rt": (73, 11), "svc": (59, 12),
            "sus": (42, 11), "inf": (28, 10)}

    def layer(key, title, sub, edge, fill, dashed=False, bold=True, right=99.0):
        top, h = rows[key]
        box(ax, 1.0, top - h, right - 1.0, h, title, sub=sub, fill=fill, edge=edge,
            fs=7.2, bold=bold, sub_fs=5.6, dashed=dashed)

    layer("dx", "Developer Experience",
          "SDKs, APIs, templates, local development \u2014 used to build applications",
          GREY, GREY_FILL)
    layer("app", "Enterprise AI Applications",
          "domain assistants, copilots, workflow automation", GREY, GREY_FILL)
    layer("rt", "AI Runtime",
          "prompt execution, context, orchestration, approval", BLUE, BLUE_FILL,
          right=EXEC_R)

    top, h = rows["svc"]
    names = [("Model Services", "registry, routing, fallback"),
             ("Knowledge Services", "vector and graph retrieval"),
             ("Agent Services", "planning, tools, memory")]
    w = (EXEC_R - 1.0 - 2 * 1.6) / 3
    for j, (tt, sb) in enumerate(names):
        box(ax, 1.0 + j * (w + 1.6), top - h, w, h, tt, sub=sb, fill=BLUE_FILL,
            edge=BLUE, fs=6.2, bold=True, sub_fs=4.9, wrap=18)

    # Assurance spans the whole execution region, beside it rather than beneath.
    # No arrows into individual boxes: single arrows made a cross-cutting concern
    # look as though it attached to the two capabilities it happened to touch.
    a_top, a_bot = rows["rt"][0], rows["svc"][0] - rows["svc"][1]
    box(ax, EXEC_R + 3.4, a_bot, 99.0 - EXEC_R - 3.4, a_top - a_bot,
        "Assurance\n\nGovernance\nSecurity\nEvaluation",
        fill=AMBER_FILL, edge=AMBER, fs=6.4, bold=True)
    ax.plot([EXEC_R + 1.9, EXEC_R + 1.9], [a_bot, a_top], color=AMBER, lw=1.1)
    for y in (a_bot, a_top):
        ax.plot([EXEC_R + 0.4, EXEC_R + 1.9], [y, y], color=AMBER, lw=1.1)
    ax.text((EXEC_R + 3.4 + 99.0) / 2, a_bot - 2.6,
            "spans all execution", ha="center", va="top",
            fontsize=4.9, color=SLATE_LIGHT)

    layer("sus", "Sustainment:  Operations \u00b7 Platform Management",
          "tracing, metrics, cost, tenancy, release, service catalogue",
          GREEN, GREEN_FILL)
    layer("inf", "Infrastructure",
          "compute, storage, indexes, identity providers \u2014 implementation concern",
          SLATE, "white", dashed=True, bold=False)

    # Only the two edges that are real directed relationships are drawn. The
    # runtime coordinates all three execution services, so all three get an
    # arrow; sustainment and infrastructure support the platform rather than
    # receiving requests from it, so nothing flows into them.
    for a, b in (("dx", "app"), ("app", "rt")):
        arrow(ax, (37, rows[a][0] - rows[a][1] - 0.2), (37, rows[b][0] + 0.3))
    for j in range(3):
        cx = 1.0 + j * (w + 1.6) + w / 2
        arrow(ax, (cx, rows["rt"][0] - rows["rt"][1] - 0.2), (cx, rows["svc"][0] + 0.3))
    # The first edge is build-time and the rest are runtime dependency; saying so
    # stops the column reading as a single call sequence through the SDK.
    ax.text(38.5, (rows["dx"][0] - rows["dx"][1] + rows["app"][0]) / 2,
            "build and integration", ha="left", va="center", fontsize=4.9,
            color=SLATE_LIGHT, style="italic")
    ax.text(38.5, (rows["app"][0] - rows["app"][1] + rows["rt"][0]) / 2,
            "runtime", ha="left", va="center", fontsize=4.9,
            color=SLATE_LIGHT, style="italic")

    save(fig, "figure2_reference_architecture")


# ---------------------------------------------------------------------------
# Fig. 4 — capability interactions
# ---------------------------------------------------------------------------
def fig_interactions():
    fig, ax = canvas(6.0, 3.4)
    # Developer Experience is consumed at build time to produce an application;
    # the application, not the SDK, is what issues runtime requests.
    box(ax, 2, 78, 18, 13, "Developer\nExperience", fill=GREY_FILL, edge=GREY, fs=6.4, bold=True)
    box(ax, 2, 55, 18, 15, "Enterprise AI\nApplication", fill=GREY_FILL, edge=GREY, fs=6.4, bold=True)
    box(ax, 26, 78, 24, 13, "Security", fill=AMBER_FILL, edge=AMBER, fs=6.4, bold=True)
    box(ax, 54, 78, 24, 13, "Governance", fill=AMBER_FILL, edge=AMBER, fs=6.4, bold=True)
    box(ax, 26, 55, 52, 15, "AI Runtime", fill=BLUE_FILL, edge=BLUE, fs=7.0, bold=True)
    # Ordered as in the capability model: Model, Knowledge, Agent.
    for x, t in ((26, "Model\nServices"), (44, "Knowledge\nServices"), (62, "Agent\nServices")):
        box(ax, x, 22, 16, 14, t, fill=BLUE_FILL, edge=BLUE, fs=6.2, bold=True)
    box(ax, 82, 55, 16, 15, "Evaluation", fill=AMBER_FILL, edge=AMBER, fs=6.4, bold=True)
    box(ax, 82, 22, 16, 14, "Operations", fill=GREEN_FILL, edge=GREEN, fs=6.4, bold=True)

    # build-time consumption: the team uses the SDK to build the application
    arrow(ax, (11, 78), (11, 70.3), dashed=False, color=SLATE_LIGHT)
    ax.plot([11, 11], [70.3, 78], color="white", lw=1.4, zorder=1)
    ax.plot([11, 11], [70.6, 77.7], color=SLATE_LIGHT, lw=0.9, ls=(0, (1.1, 1.8)))
    ax.text(12.9, 74.2, "build and\nintegration", ha="left", va="center", fontsize=5.4,
            color=SLATE_LIGHT, style="italic", linespacing=1.2)

    # runtime invocation: application into the runtime, runtime into each service
    arrow(ax, (20, 62.5), (25.7, 62.5))
    for x in (34, 52, 70):
        arrow(ax, (x, 55), (x, 36.3))

    # assurance constrains execution; these are control decisions, not requests
    arrow(ax, (38, 78), (38, 70.3), dashed=True)
    ax.text(39.5, 74, "identity and\nauthorization", ha="left", va="center", fontsize=5.4,
            color=SLATE_LIGHT, style="italic", linespacing=1.2)
    arrow(ax, (66, 78), (66, 70.3), dashed=True)
    ax.text(67.5, 74, "policy\ndecisions", ha="left", va="center", fontsize=5.4,
            color=SLATE_LIGHT, style="italic", linespacing=1.2)

    # operations captures telemetry; evaluation depends on it, not the reverse
    arrow(ax, (90, 36.3), (90, 54.7), dashed=True)
    ax.text(91.6, 45.5, "telemetry", ha="left", va="center", fontsize=5.4,
            color=SLATE_LIGHT, style="italic")

    # evaluation feeds quality signals back to developers (routed above the boxes)
    ax.plot([90, 90], [70, 96], color=SLATE_LIGHT, lw=0.9, ls=(0, (3.2, 2.2)))
    ax.plot([90, 11], [96, 96], color=SLATE_LIGHT, lw=0.9, ls=(0, (3.2, 2.2)))
    arrow(ax, (11, 96), (11, 91.3), dashed=True)
    ax.text(50, 98.2, "quality signals to developers", ha="center", va="center",
            fontsize=5.8, color=SLATE_LIGHT, style="italic")

    # operations feeds cost and capacity into routing (routed below the boxes)
    ax.plot([90, 90], [22, 14], color=SLATE_LIGHT, lw=0.9, ls=(0, (3.2, 2.2)))
    ax.plot([90, 34], [14, 14], color=SLATE_LIGHT, lw=0.9, ls=(0, (3.2, 2.2)))
    arrow(ax, (34, 14), (34, 21.7), dashed=True)
    ax.text(62, 11.2, "cost and capacity", ha="center", va="center",
            fontsize=5.8, color=SLATE_LIGHT, style="italic")

    ax.text(50, 4.0, "solid: runtime invocation     dotted: build-time integration"
            "     dashed: control decisions, telemetry and feedback",
            ha="center", fontsize=5.8, color=SLATE_LIGHT)
    save(fig, "figure3_interactions")


# ---------------------------------------------------------------------------
# Fig. 5 — operating model
# ---------------------------------------------------------------------------
def fig_operating_model():
    fig, ax = canvas(6.0, 2.95)
    box(ax, 20.0, 78.0, 60.0, 16.0, "Enterprise AI Platform Team",
        sub="stewards capability domains as products, with published interfaces",
        fill=BLUE_FILL, edge=BLUE, fs=7.2, bold=True, sub_fs=5.4)
    arrow(ax, (50, 78.0), (50, 68.3))
    box(ax, 8.0, 52.0, 84.0, 16.0, "Shared Platform Capabilities",
        sub="the ten capability domains of Fig. 2",
        fill=GREY_FILL, edge=GREY, fs=7.2, bold=True, sub_fs=5.2)

    for j, t in enumerate(("Product Team A", "Product Team B", "Product Team C")):
        x = 8.0 + j * 29.0
        arrow(ax, (x + 13.0, 52.0), (x + 13.0, 42.3))
        box(ax, x, 26.0, 26.0, 16.0, t, sub="owns business outcomes",
            fill="white", edge=SLATE, fs=6.4, bold=True, sub_fs=5.2)
        arrow(ax, (x + 13.0, 26.0), (x + 13.0, 18.3))
    # The ownership/consumption contrast is the point of this figure, so the
    # relationship is named rather than left to be inferred from the arrows.
    # Placed in the clear span between the first and second arrows rather than
    # centred: a centred label has to be masked onto the middle arrow, which then
    # reads as broken next to its two full-length siblings.
    ax.text(35.5, 47.2, "consume capabilities", ha="center", va="center",
            fontsize=5.6, color=SLATE, style="italic")
    box(ax, 8.0, 4.0, 84.0, 14.0, "Enterprise Applications",
        fill=GREY_FILL, edge=GREY, fs=7.0, bold=True)

    ax.add_patch(FancyBboxPatch(
        (2.0, 52.0), 4.0, 42.0, boxstyle="round,pad=0,rounding_size=1.2",
        linewidth=0.9, edgecolor=AMBER, facecolor=AMBER_FILL,
        linestyle=(0, (3.0, 2.0))))
    # Set without manual letter-spacing: the spaced form forced character-by-character
    # reading, and dropping it halves the string, leaving room for a legible size.
    ax.text(4.0, 73.0, "GOVERNANCE OWNERSHIP", ha="center",
            va="center", fontsize=6.4, color=AMBER, fontweight="bold", rotation=90)
    save(fig, "figure4_operating_model")


if __name__ == "__main__":
    DOC.mkdir(exist_ok=True)
    fig_method()
    fig_capability_model()
    fig_reference_architecture()
    fig_interactions()
    fig_operating_model()
