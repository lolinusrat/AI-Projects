#!/usr/bin/env python3
"""Build the final Intellivetrix logo set from the chosen symbol concept.

Change CHOSEN to any key in build_concepts.CONCEPTS to re-cut the whole set.

Run:  /usr/bin/python3 build_logo.py
"""

import build_concepts as bc

CHOSEN = "hex-flow"

TITLE = "Intellivetrix"
SYM = bc.CONCEPTS[CHOSEN][2]

# On white, the cyan end of the gradient and the mid-blue structure both go weak,
# so light variants are post-processed to a darker end of the same ramp.
LIGHT_SWAPS = {
    bc.WORD_A: bc.DEEP_NAVY,  # wordmark gradient -> flat deep navy
    bc.WORD_B: "#12224A",
    bc.STRUCTURE: "#8FA9CF",  # lattice needs to darken against white
    bc.FLOW_END: "#2563EB",  # the pale end of the flow vanishes on white
    bc.CYAN: "#1D4ED8",
}


def to_light(svg_text):
    for old, new in LIGHT_SWAPS.items():
        svg_text = svg_text.replace(old, new).replace(old.lower(), new)
    return svg_text.replace(f'fill="{bc.INK}"/>\n', 'fill="#FFFFFF"/>\n', 1)


def wordmark_width(size, bg):
    probe = bc.svg(3000, 400, bc.wordmark(100, 300, size), "p", "p", bg=bg)
    left, _, right, _ = bc.content_bbox(bc.render(probe, 3000, 400), bc.hex_rgb(bg))
    return right - left


def stacked(bg=bc.INK, raster=False):
    """1000x1000 stacked lockup — square, so social avatars never letterbox it."""
    target = 760
    size = round(108 * target / wordmark_width(108, bg), 1)
    width = wordmark_width(size, bg)

    sym, sy = 430, 186
    baseline = 800  # ~95u of air between symbol and cap height; block sits centred

    # cairosvg anchors text-anchor="middle" on the parent <text> only and flows
    # the <tspan> past it, so the raster variant centres the wordmark explicitly.
    word = (
        bc.wordmark(500 - width / 2, baseline, size)
        if raster
        else bc.wordmark(500, baseline, size, anchor="middle")
    )
    body = (
        f'  <g transform="translate({(1000 - sym) / 2} {sy}) scale({sym / bc.S:.6f})">\n'
        f"{SYM()}\n  </g>\n" + word
    )
    return bc.svg(1000, 1000, body, TITLE, f"{TITLE} stacked logo", bg=bg)


def strip_bg(svg_text):
    """Drop the background rect so the lockup can sit on any surface."""
    for bg in (bc.INK, "#FFFFFF"):
        svg_text = svg_text.replace(f'  <rect width="100%" height="100%" fill="{bg}"/>\n', "")
    return svg_text


def render_rgba(svg_text, width, height, name):
    """Alpha-preserving export (bc.render flattens to RGB)."""
    import io

    from PIL import Image

    png = bc.cairosvg.svg2png(
        bytestring=svg_text.encode(), output_width=width, output_height=height
    )
    return bc.save(Image.open(io.BytesIO(png)).convert("RGBA"), name)


def main():
    horiz, aspect = bc.lockup(SYM(), TITLE)
    horiz_light = to_light(horiz)
    stack, stack_raster = stacked(), stacked(raster=True)
    icon = bc.tile(SYM(), TITLE)
    # small=True drops the interior lattice, which fills in solid below ~48px
    icon_sm = bc.tile(SYM(scale=1.35, small=True), TITLE, pad=0.78)

    print("Primary (horizontal lockup):")
    for name, text in (("logo.svg", horiz), ("logo-light.svg", horiz_light)):
        print("  " + bc.write(name, text))
    print("  " + bc.save(bc.render(horiz, 1600, round(1600 / aspect)), "logo.png"))
    print("  " + bc.save(bc.render(horiz, 3200, round(3200 / aspect)), "logo@2x.png"))
    print(
        "  "
        + bc.save(
            bc.render(horiz_light, 1600, round(1600 / aspect)), "logo-light.png"
        )
    )

    print("Transparent (any surface):")
    trans, trans_light = strip_bg(horiz), strip_bg(horiz_light)
    print("  " + bc.write("logo-transparent.svg", trans))
    print("  " + bc.write("logo-light-transparent.svg", trans_light))
    h = round(1600 / aspect)
    print("  " + render_rgba(trans, 1600, h, "logo-transparent.png"))
    print("  " + render_rgba(trans_light, 1600, h, "logo-light-transparent.png"))

    print("Stacked / LinkedIn (square, dark to the edges):")
    print("  " + bc.write("logo-stacked.svg", stack))
    for size in (400, 800, 1200):
        img = bc.render(stack_raster, size, size)
        print("  " + bc.save(img, f"linkedin-logo-{size}.png"))

    print("Icon / favicon:")
    print("  " + bc.write("logo-icon.svg", icon))
    print("  " + bc.write("logo-icon-small.svg", icon_sm))
    print("  " + bc.save(bc.render(icon, 1024, 1024), "app-icon-1024.png"))
    print("  " + bc.save(bc.render(icon, 512, 512), "linkedin-avatar-512.png"))
    print("  " + bc.save(bc.render(icon_sm, 180, 180), "apple-touch-icon-180.png"))
    for size in (16, 32, 48, 64):
        print("  " + bc.save(bc.render(icon_sm, size, size), f"favicon-{size}.png"))


if __name__ == "__main__":
    main()
