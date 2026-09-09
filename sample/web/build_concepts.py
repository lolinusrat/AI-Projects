#!/usr/bin/env python3
"""Intellivetrix symbol concepts: abstract AI/network marks + wordmark lockups.

Five directions, all geometric and non-literal (no letterforms as the mark):
  matrix-vector  a vector cutting through a 3x3 node matrix
  hex-lattice    hexagonal lattice cell with an active traversal path
  infinity       continuous-learning loop drawn as one vector stroke
  i-graph        vertical spine ("I") with a graph branching off it
  brackets       matrix brackets enclosing an ascending vector

Run:  /usr/bin/python3 build_concepts.py

macOS note: SIP strips DYLD_* from the system Python, so cairocffi cannot find
libcairo by name. find_library is patched before cairosvg is imported.
"""

import ctypes.util
import io
import math
import os

_orig_find_library = ctypes.util.find_library


def _find_library(name):
    if name in ("cairo", "libcairo-2"):
        return "/opt/homebrew/lib/libcairo.2.dylib"
    return _orig_find_library(name)


ctypes.util.find_library = _find_library

import cairosvg  # noqa: E402
from PIL import Image, ImageChops  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))

# ---------------------------------------------------------------- palette ----
INK = "#101114"  # near-black background (matches the neon mockup on dark)
DEEP_NAVY = "#0B1736"  # wordmark on light backgrounds
CHARCOAL = "#060910"
STRUCTURE = "#2C5486"  # lattice / graph structure on ink
ROYAL = "#2563EB"
CYAN = "#38BDF8"
LIGHT_GRAY = "#E5E7EB"
WORD_A, WORD_B = "#C8D4DE", "#35A5EE"  # pale steel -> blue, left to right
FLOW_END = "#6FD2FA"

FONT = "Inter,Segoe UI,Helvetica Neue,Helvetica,Arial,sans-serif"

DEFS = f"""  <defs>
    <linearGradient id="vec" x1="0" y1="1" x2="1" y2="0">
      <stop offset="0" stop-color="#1D4ED8"/>
      <stop offset="0.5" stop-color="{ROYAL}"/>
      <stop offset="1" stop-color="{CYAN}"/>
    </linearGradient>
    <linearGradient id="flow" x1="0" y1="1" x2="1" y2="0">
      <stop offset="0" stop-color="#1D6FE0"/>
      <stop offset="0.55" stop-color="#3FA7F0"/>
      <stop offset="1" stop-color="{FLOW_END}"/>
    </linearGradient>
    <linearGradient id="node" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="{CYAN}"/>
      <stop offset="1" stop-color="{ROYAL}"/>
    </linearGradient>
    <linearGradient id="word" x1="0" y1="0" x2="1" y2="0">
      <stop offset="0" stop-color="{WORD_A}"/>
      <stop offset="1" stop-color="{WORD_B}"/>
    </linearGradient>
  </defs>"""

S = 512  # symbol design box


def svg(view_w, view_h, body, title, desc, bg=INK):
    bg_rect = f'  <rect width="100%" height="100%" fill="{bg}"/>\n' if bg else ""
    return (
        '<?xml version="1.0" encoding="UTF-8"?>\n'
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {view_w} {view_h}"\n'
        '     role="img" aria-labelledby="t d">\n'
        f'  <title id="t">{title}</title>\n  <desc id="d">{desc}</desc>\n'
        f"{DEFS}\n\n{bg_rect}{body}\n</svg>\n"
    )


# --------------------------------------------------------------- concept A ----
def sym_matrix_vector(scale=1.0, small=False):
    """3x3 node matrix with one vector traversing it corner to corner.

    The three nodes on the diagonal are lit and linked. An oversized node at one
    end only (an earlier cut) reads as a microphone: ball on a stick. Keeping both
    ends in the same node family removes the handle reading and states the idea
    better -- a path through the matrix rather than an object with a grip.
    """
    grid = (126, 256, 386)
    diagonal = {(126, 386), (256, 256), (386, 126)}
    nodes = ""
    for y in grid:
        for x in grid:
            if (x, y) in diagonal:
                nodes += (
                    f'    <circle cx="{x}" cy="{y}" r="{32 * scale:.0f}"'
                    f' fill="url(#node)"/>\n'
                )
            else:
                nodes += (
                    f'    <circle cx="{x}" cy="{y}" r="{22 * scale:.0f}"'
                    f' fill="{STRUCTURE}"/>\n'
                )
    return (
        f'    <line x1="126" y1="386" x2="386" y2="126" stroke="url(#vec)"\n'
        f'          stroke-width="{24 * scale:.0f}" stroke-linecap="round"/>\n'
        f"{nodes.rstrip()}"
    )


# --------------------------------------------------------------- concept B ----
def sym_hex_lattice(scale=1.0, small=False):
    """Hexagonal lattice cell; two edges lit as the active path.

    `small` drops the interior spokes, which merge into a blob below ~48px.
    """
    r = 172
    pts = [
        (256 + r * math.cos(math.radians(a)), 256 + r * math.sin(math.radians(a)))
        for a in range(-90, 270, 60)
    ]
    poly = " ".join(f"{x:.1f},{y:.1f}" for x, y in pts)
    # all six spokes: three alone read as an isometric cube, not a network
    spokes = (
        ""
        if small
        else "".join(
            f'    <line x1="256" y1="256" x2="{x:.1f}" y2="{y:.1f}"\n'
            f'          stroke="{STRUCTURE}" stroke-width="{13 * scale:.0f}"/>\n'
            for x, y in pts
        )
    )
    verts = "".join(
        f'    <circle cx="{x:.1f}" cy="{y:.1f}" r="{20 * scale:.0f}" fill="{STRUCTURE}"/>\n'
        for x, y in pts
    )
    # active traversal: vertex 5 -> 0 (top) -> 1
    path = (
        f"M{pts[5][0]:.1f} {pts[5][1]:.1f} L{pts[0][0]:.1f} {pts[0][1]:.1f} "
        f"L{pts[1][0]:.1f} {pts[1][1]:.1f}"
    )
    return (
        f'    <polygon points="{poly}" fill="none" stroke="{STRUCTURE}"\n'
        f'             stroke-width="{16 * scale:.0f}" stroke-linejoin="round"/>\n'
        f"{spokes}{verts}"
        f'    <path d="{path}" fill="none" stroke="url(#vec)" stroke-width="{26 * scale:.0f}"\n'
        f'          stroke-linecap="round" stroke-linejoin="round"/>\n'
        f'    <circle cx="256" cy="256" r="{26 * scale:.0f}" fill="url(#node)"/>\n'
        f'    <circle cx="{pts[0][0]:.1f}" cy="{pts[0][1]:.1f}" r="{30 * scale:.0f}"'
        f' fill="url(#node)"/>'
    )


# --------------------------------------------------------------- concept C ----
def sym_infinity(scale=1.0):
    """Continuous-learning loop: one lemniscate stroke, node at the crossing."""
    path = (
        "M100 256 C100 178 194 178 256 256 C318 334 412 334 412 256 "
        "C412 178 318 178 256 256 C194 334 100 334 100 256 Z"
    )
    # one continuous gradient stroke: a half-navy loop reads muddy at small sizes
    return (
        f'    <path d="{path}" fill="none" stroke="url(#vec)"\n'
        f'          stroke-width="{46 * scale:.0f}" stroke-linecap="round"/>\n'
        f'    <circle cx="256" cy="256" r="{34 * scale:.0f}" fill="url(#node)"/>'
    )


# --------------------------------------------------------------- concept D ----
def sym_i_graph(scale=1.0, small=False):
    """Vertical spine with a knowledge graph branching off it.

    `small` keeps only the spokes; the node-to-node links close up below ~48px.
    """
    # centred on 256: spine 124..180, graph out to 388
    spine_x, hub_x = 124, 180
    nodes = [(296, 148), (360, 256), (296, 364)]
    edges = "".join(
        f'    <line x1="{hub_x}" y1="256" x2="{x}" y2="{y}" stroke="{STRUCTURE}"\n'
        f'          stroke-width="{15 * scale:.0f}" stroke-linecap="round"/>\n'
        for x, y in nodes
    )
    links = (
        ""
        if small
        else "".join(
            f'    <line x1="{a[0]}" y1="{a[1]}" x2="{b[0]}" y2="{b[1]}" stroke="{STRUCTURE}"\n'
            f'          stroke-width="{15 * scale:.0f}" stroke-linecap="round"/>\n'
            for a, b in ((nodes[0], nodes[1]), (nodes[1], nodes[2]))
        )
    )
    dots = "".join(
        f'    <circle cx="{x}" cy="{y}" r="{28 * scale:.0f}" fill="url(#node)"/>\n'
        for x, y in nodes
    )
    return (
        f"{edges}{links}"
        f'    <rect x="{spine_x}" y="104" width="{56 * scale:.0f}"'
        f' height="304" rx="{28 * scale:.0f}" fill="url(#vec)"/>\n'
        f"{dots}"
        f'    <circle cx="{hub_x}" cy="256" r="{18 * scale:.0f}" fill="url(#node)"/>'
    )


# --------------------------------------------------------------- concept E ----
def sym_brackets(scale=1.0):
    """Matrix brackets enclosing an ascending vector."""
    t = 22 * scale  # bracket thickness
    arm = 74 * scale
    left, right, top, bot = 108, 404, 108, 404
    br = (
        f'    <path d="M{left + arm} {top} H{left} V{bot} H{left + arm}" fill="none"\n'
        f'          stroke="{STRUCTURE}" stroke-width="{t:.0f}" stroke-linecap="square"/>\n'
        f'    <path d="M{right - arm} {top} H{right} V{bot} H{right - arm}" fill="none"\n'
        f'          stroke="{STRUCTURE}" stroke-width="{t:.0f}" stroke-linecap="square"/>\n'
    )
    return (
        f"{br}"
        f'    <line x1="196" y1="352" x2="316" y2="176" stroke="url(#vec)"\n'
        f'          stroke-width="{36 * scale:.0f}" stroke-linecap="round"/>\n'
        f'    <circle cx="316" cy="176" r="{34 * scale:.0f}" fill="url(#node)"/>\n'
        f'    <circle cx="196" cy="352" r="{18 * scale:.0f}" fill="{STRUCTURE}"/>'
    )


def sym_hex_flow(scale=1.0, small=False):
    """Hexagonal lattice with a vector flowing through it (the neon-sign mark).

    The lattice is the matrix/knowledge structure; the S-curve is the vector
    routed through it. `small` drops the interior chords, which fill in solid
    below ~48px.
    """
    r = 180
    c = (256.0, 256.0)
    pts = [
        (256 + r * math.cos(math.radians(a)), 256 + r * math.sin(math.radians(a)))
        for a in range(-90, 270, 60)
    ]
    poly = " ".join(f"{x:.1f},{y:.1f}" for x, y in pts)

    def mid(p, q):
        return ((p[0] + q[0]) / 2, (p[1] + q[1]) / 2)

    def line(p, q, w):
        return (
            f'    <line x1="{p[0]:.1f}" y1="{p[1]:.1f}" x2="{q[0]:.1f}" y2="{q[1]:.1f}"\n'
            f'          stroke="{STRUCTURE}" stroke-width="{w * scale:.0f}"'
            f' stroke-linecap="round"/>\n'
        )

    # Isometric cube: spokes run to the TOP, LOWER-LEFT and LOWER-RIGHT vertices,
    # so the near corner of the cube points at the viewer from the centre. Spoking
    # to the other three vertices rotates the cube 60 degrees and loses the read.
    # A cross inside each rhombic face gives the 2x2 grid cells.
    lattice = ""
    if not small:
        for i in (0, 2, 4):
            lattice += line(c, pts[i], 7)
        for a, b, d in ((0, 1, 2), (2, 3, 4), (4, 5, 0)):
            p, q, s = pts[a], pts[b], pts[d]
            lattice += line(mid(c, p), mid(s, q), 6)
            lattice += line(mid(c, s), mid(p, q), 6)

    # A second, thinner curve hooks down from the top vertex to the midpoint of
    # the left edge -- which is why the mark carries a 7th node off-lattice there.
    left_mid = mid(pts[4], pts[5])
    trace = f"M{pts[0][0]:.0f} {pts[0][1]:.0f}C256 172 190 206 {left_mid[0]:.0f} {left_mid[1]:.0f}"

    node_pts = list(pts) + ([] if small else [left_mid])
    nodes = "".join(
        f'    <circle cx="{x:.1f}" cy="{y:.1f}" r="{17 * scale:.0f}" fill="#2B7FD9"/>\n'
        for x, y in node_pts
    )
    # S-curve across the lower-left -> upper-right diagonal. Control points sit a
    # third and two thirds along it, pushed to OPPOSITE perpendicular sides, which
    # is what produces the sweep. The offset is deliberately small (~45 units): the
    # reference curve passes through the cube's centre, so a larger offset bows it
    # below centre and reads as a swoosh rather than a vector through the lattice.
    flow = "M100 346C182 247 331 265 412 166"
    return (
        # faint fill lifts the cell interiors just off the background
        f'    <polygon points="{poly}" fill="#12151F" stroke="none"/>\n'
        f"{lattice}"
        f'    <polygon points="{poly}" fill="none" stroke="{STRUCTURE}"\n'
        f'             stroke-width="{8 * scale:.0f}" stroke-linejoin="round"/>\n'
        + (
            ""
            if small
            else f'    <path d="{trace}" fill="none" stroke="{STRUCTURE}"\n'
            f'          stroke-width="{7 * scale:.0f}" stroke-linecap="round"/>\n'
        )
        + f"{nodes}"
        f'    <path d="{flow}" fill="none" stroke="url(#flow)"\n'
        f'          stroke-width="{34 * scale:.0f}" stroke-linecap="round"/>\n'
        f'    <circle cx="100" cy="346" r="{19 * scale:.0f}" fill="#1D6FE0"/>\n'
        f'    <circle cx="412" cy="166" r="{19 * scale:.0f}" fill="{FLOW_END}"/>'
    )


CONCEPTS = {
    "hex-flow": ("Hex Flow", "A vector flowing through a hex lattice", sym_hex_flow),
    "matrix-vector": ("Matrix Vector", "A vector traversing a 3x3 node matrix", sym_matrix_vector),
    "hex-lattice": ("Hex Lattice", "Hexagonal lattice cell with an active path", sym_hex_lattice),
    "infinity": ("Infinity Vector", "Continuous learning as a single loop", sym_infinity),
    "i-graph": ("I-Graph", "The I as a spine with a graph branching off", sym_i_graph),
    "brackets": ("Matrix Brackets", "Matrix brackets around an ascending vector", sym_brackets),
}

# ------------------------------------------------------------------ raster ----
def render(svg_text, width, height):
    png = cairosvg.svg2png(bytestring=svg_text.encode(), output_width=width, output_height=height)
    return Image.open(io.BytesIO(png)).convert("RGB")


def hex_rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i : i + 2], 16) for i in (0, 2, 4))


def content_bbox(img, bg_rgb):
    diff = ImageChops.difference(img, Image.new("RGB", img.size, bg_rgb)).convert("L")
    return diff.point(lambda p: 255 if p > 3 else 0).getbbox()


def save(img, name):
    img.save(os.path.join(HERE, name), "PNG", optimize=True)
    return name


def write(name, text):
    with open(os.path.join(HERE, name), "w") as fh:
        fh.write(text)
    return name


# ------------------------------------------------------------------ layout ----
def wordmark(x, y, size, fill="url(#word)", anchor="start"):
    """Single text run in one light steel-blue gradient, matching the neon sign.

    No accent tspan: the reference wordmark is one even colour, and a single run
    also means cairosvg centres `text-anchor="middle"` correctly.
    """
    return (
        f'  <text x="{x}" y="{y}" text-anchor="{anchor}" font-family="{FONT}"\n'
        f'        font-size="{size}" font-weight="700" letter-spacing="{size * 0.055:.1f}"\n'
        f'        fill="{fill}">INTELLIVETRIX</text>'
    )


def lockup(symbol_body, title, bg=INK):
    """Symbol left, wordmark right; viewBox auto-fitted to the rendered text.

    `sym` is the placement box, not the visible mark: the artwork is inset inside
    its 512 design box, so the box has to run larger than the canvas height for
    the ink to fill ~72% of it. Hence sx being negative -- it positions the box,
    and the left margin lands where the ink actually starts.
    """
    height, sym = 400, 410
    sx, sy = -44, (height - sym) / 2
    text_x, size, baseline, margin = 358, 85, 230, 36

    def build(view_w):
        body = (
            f'  <g transform="translate({sx} {sy}) scale({sym / S:.6f})">\n'
            f"{symbol_body}\n  </g>\n" + wordmark(text_x, baseline, size)
        )
        return svg(view_w, height, body, title, f"{title} horizontal lockup", bg=bg)

    probe_view = 2600
    probe = render(build(probe_view), 3600, round(3600 * height / probe_view))
    right = content_bbox(probe, hex_rgb(bg))[2] * probe_view / 3600
    return build(round(right + margin)), (right + margin) / height


def tile(symbol_body, title, bg=INK, pad=0.86):
    """512 icon tile, artwork inset so platform rounded-corner crops stay safe."""
    body = (
        f'  <g transform="translate({S * (1 - pad) / 2:.1f} {S * (1 - pad) / 2:.1f})'
        f' scale({pad})">\n{symbol_body}\n  </g>'
    )
    return svg(S, S, body, title, f"{title} app icon", bg=bg)


PREVIEW_CSS = """
  body { margin: 0; padding: 48px 32px; background: #05070f; color: #E5E7EB;
         font: 15px/1.5 -apple-system, BlinkMacSystemFont, 'Segoe UI', Helvetica, sans-serif; }
  h1 { font-size: 26px; font-weight: 700; margin: 0 0 6px; letter-spacing: -0.01em; }
  .sub { color: #8A9BC0; margin: 0 0 40px; }
  .card { border: 1px solid #1B2947; border-radius: 14px; padding: 24px; margin-bottom: 24px;
          background: #0A0F1F; max-width: 1100px; }
  .head { display: flex; align-items: baseline; gap: 12px; margin-bottom: 20px; }
  .name { font-size: 18px; font-weight: 700; }
  .desc { color: #8A9BC0; font-size: 14px; }
  .row { display: flex; align-items: center; gap: 32px; flex-wrap: wrap; }
  .row img { display: block; border-radius: 10px; }
  .sizes { display: flex; align-items: flex-end; gap: 20px; }
  .sizes figure { margin: 0; text-align: center; }
  .sizes figcaption { color: #6C7DA3; font-size: 11px; margin-top: 8px; }
  .lock { margin-top: 22px; }
  .lock img { width: 100%; max-width: 760px; height: auto; border-radius: 10px; }
"""


def preview_html():
    cards = []
    for key, (title, desc, _) in CONCEPTS.items():
        sizes = "".join(
            f'<figure><img src="concept-{key}-icon-{s}.png" width="{s}" height="{s}">'
            f"<figcaption>{s}px</figcaption></figure>"
            for s in (64, 32)
        )
        cards.append(
            f'<div class="card">\n'
            f'  <div class="head"><span class="name">{title}</span>'
            f'<span class="desc">{desc}</span></div>\n'
            f'  <div class="row">\n'
            f'    <img src="concept-{key}-icon-512.png" width="160" height="160">\n'
            f'    <div class="sizes">{sizes}</div>\n'
            f"  </div>\n"
            f'  <div class="lock"><img src="concept-{key}-lockup-1600.png"></div>\n'
            f"</div>"
        )
    return (
        "<!doctype html>\n<html><head><meta charset='utf-8'>\n"
        "<title>Intellivetrix — symbol concepts</title>\n"
        f"<style>{PREVIEW_CSS}</style></head>\n<body>\n"
        "<h1>Intellivetrix — symbol concepts</h1>\n"
        "<p class='sub'>Abstract geometric marks from Intelligent + Matrix + Vector. "
        "Each row: 160px, then 64px and 32px actual size, then the horizontal lockup.</p>\n"
        + "\n".join(cards)
        + "\n</body></html>\n"
    )


def main():
    files = []
    for key, (title, desc, fn) in CONCEPTS.items():
        icon = tile(fn(), f"Intellivetrix — {title}")
        # heavier weights for the small sizes so the mark survives downscaling,
        # plus a simplified variant where the geometry supports one
        try:
            small_body = fn(scale=1.35, small=True)
        except TypeError:
            small_body = fn(scale=1.35)
        icon_sm = tile(small_body, f"Intellivetrix — {title}", pad=0.78)
        lock, aspect = lockup(fn(), f"Intellivetrix — {title}")

        files += [
            write(f"concept-{key}-icon.svg", icon),
            write(f"concept-{key}-lockup.svg", lock),
            save(render(icon, 512, 512), f"concept-{key}-icon-512.png"),
            save(render(icon_sm, 64, 64), f"concept-{key}-icon-64.png"),
            save(render(icon_sm, 32, 32), f"concept-{key}-icon-32.png"),
            save(render(lock, 1600, round(1600 / aspect)), f"concept-{key}-lockup-1600.png"),
        ]
        print(f"{title:18s} -> concept-{key}-*")

    files.append(write("concept-preview.html", preview_html()))
    print(f"\n{len(files)} files written; open concept-preview.html to compare")


if __name__ == "__main__":
    main()
