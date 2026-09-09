#!/usr/bin/env python3
"""Move the neon logo mockup off its gray wall and onto a near-black background.

The wall is neutral gray (blueness ~0-4) while the mark, its halo and the
wordmark are all strongly blue (47-125), so blue-excess separates subject from
background far more cleanly than luminance does. The subject is then composited
additively over ink so the neon keeps reading as emissive rather than as a
cut-out pasted on black.

Run:  /usr/bin/python3 recolor_dark.py
"""

import os

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))

SRC = "original.png"
DST = "original-dark.png"

INK = (16, 17, 20)  # near-black background

# Two subject terms, combined by max():
#   saturation - catches the saturated blue mark, nodes and near halo
#   brightness - catches the near-white wordmark, whose blue-excess is LOW
#               (184,232,255) precisely because it is so light
BLUE_T0, BLUE_SPAN = 30.0, 45.0
BRIGHT_T0, BRIGHT_SPAN = 140.0, 70.0
BLUE_FLAG = 6  # b must exceed r by this much to count as subject at all

# Per-channel falloff: red decays fastest, so partial-mask halo pixels shift
# blue instead of washing out to white/gray fog.
POW_R, POW_G, POW_B = 1.9, 1.4, 1.0
GAIN = 0.98


def main():
    src = Image.open(os.path.join(HERE, SRC)).convert("RGB")
    px = src.load()
    w, h = src.size

    out = Image.new("RGB", (w, h))
    opx = out.load()

    for y in range(h):
        for x in range(w):
            r, g, b = px[x, y]

            if b <= r + BLUE_FLAG:  # neutral wall
                opx[x, y] = INK
                continue

            blue = (b - (r + g) / 2.0 - BLUE_T0) / BLUE_SPAN
            bright = (max(g, b) - BRIGHT_T0) / BRIGHT_SPAN
            m = max(0.0, min(1.0, max(blue, bright)))
            if m <= 0.0:
                opx[x, y] = INK
                continue

            opx[x, y] = (
                min(255, int(INK[0] + r * m**POW_R * GAIN)),
                min(255, int(INK[1] + g * m**POW_G * GAIN)),
                min(255, int(INK[2] + b * m**POW_B * GAIN)),
            )

    out.save(os.path.join(HERE, DST), "PNG", optimize=True)
    print(f"wrote {DST}  {w}x{h}")


if __name__ == "__main__":
    main()
