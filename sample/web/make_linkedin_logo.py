#!/usr/bin/env python3
"""Recompose the wide Intellivetrix lockup into LinkedIn's square logo slot.

LinkedIn's company logo is a square well (300x300 minimum, 400x400 recommended).
A 1020x420 horizontal lockup dropped into it gets letterboxed with pale padding
bars, which is the halo people see around the mark. So the mark and the wordmark
are separated and re-stacked to fill a square edge to edge.

The source artwork is reused pixel for pixel -- nothing is re-rendered. Pieces are
composited with a lighten blend rather than pasted: the artwork is bright ink on a
near-black field, so max(canvas, source) transfers the ink and its antialiased
edges without leaving crop seams where the source background varies.

Run:  /usr/bin/python3 make_linkedin_logo.py
"""

import os

from PIL import Image, ImageChops

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = "Intellivetrix_Logo.png"
BG = (10, 11, 14)  # flat near-black field, matched to the source
INK_THRESHOLD = 26  # luminance above the background that counts as artwork


def load():
    im = Image.open(os.path.join(HERE, SRC))
    if im.mode == "RGBA":  # flatten onto the intended field, not onto white
        flat = Image.new("RGB", im.size, BG)
        flat.paste(im, mask=im.split()[3])
        return flat
    return im.convert("RGB")


def ink_columns(img):
    """Per-column ink presence, used to find the gap between mark and wordmark."""
    gray = img.convert("L")
    w, h = gray.size
    px = gray.load()
    cols = []
    for x in range(w):
        peak = 0
        for y in range(h):
            v = px[x, y]
            if v > peak:
                peak = v
        cols.append(peak > INK_THRESHOLD)
    return cols


def bbox_of(img, box=None):
    """Tight bounding box of artwork, optionally within a column range."""
    region = img.crop(box) if box else img
    diff = ImageChops.difference(region, Image.new("RGB", region.size, BG)).convert("L")
    bb = diff.point(lambda p: 255 if p > INK_THRESHOLD else 0).getbbox()
    if bb and box:
        return (bb[0] + box[0], bb[1] + box[1], bb[2] + box[0], bb[3] + box[1])
    return bb


def split_pieces(img):
    """Separate the symbol from the wordmark on the widest interior gap."""
    cols = ink_columns(img)
    left = cols.index(True)
    right = len(cols) - 1 - cols[::-1].index(True)

    runs, start = [], None
    for x in range(left, right + 1):
        if not cols[x] and start is None:
            start = x
        elif cols[x] and start is not None:
            runs.append((start, x))
            start = None
    if not runs:
        raise SystemExit("could not find a gap between the mark and the wordmark")

    gap = max(runs, key=lambda r: r[1] - r[0])
    split = (gap[0] + gap[1]) // 2
    mark = img.crop(bbox_of(img, (left, 0, split, img.height)))
    word = img.crop(bbox_of(img, (split, 0, right + 1, img.height)))
    return mark, word


def fit(piece, width=None, height=None):
    w, h = piece.size
    scale = width / w if width else height / h
    return piece.resize((max(1, round(w * scale)), max(1, round(h * scale))), Image.LANCZOS)


def compose_stacked(mark, word, size):
    """Mark above wordmark, both centred, sized to fill the square."""
    canvas = Image.new("RGB", (size, size), BG)

    mark_h = round(size * 0.40)
    word_w = round(size * 0.80)
    gap = round(size * 0.075)

    m = fit(mark, height=mark_h)
    w = fit(word, width=word_w)

    block_h = m.height + gap + w.height
    top = (size - block_h) // 2

    for piece, y in ((m, top), (w, top + m.height + gap)):
        x = (size - piece.width) // 2
        region = canvas.crop((x, y, x + piece.width, y + piece.height))
        canvas.paste(ImageChops.lighter(region, piece), (x, y))
    return canvas


def compose_mark(mark, size, fill=0.66):
    """Symbol only -- what actually survives at feed and avatar scale."""
    canvas = Image.new("RGB", (size, size), BG)
    m = fit(mark, height=round(size * fill))
    x, y = (size - m.width) // 2, (size - m.height) // 2
    region = canvas.crop((x, y, x + m.width, y + m.height))
    canvas.paste(ImageChops.lighter(region, m), (x, y))
    return canvas


def save(img, name):
    path = os.path.join(HERE, name)
    img.save(path, "PNG", optimize=True)
    kb = os.path.getsize(path) / 1024
    print(f"  {name:44s} {img.size[0]}x{img.size[1]}  {kb:.0f} KB")


def main():
    src = load()
    mark, word = split_pieces(src)
    print(f"source {src.size[0]}x{src.size[1]} -> mark {mark.size}, wordmark {word.size}\n")

    print("Company logo (square, full lockup):")
    for size in (300, 400, 800, 1200):
        save(compose_stacked(mark, word, size), f"Intellivetrix_Logo_LinkedIn_{size}.png")

    print("Symbol only (small display / avatar):")
    for size in (400, 800):
        save(compose_mark(mark, size), f"Intellivetrix_Logo_LinkedIn_Symbol_{size}.png")


if __name__ == "__main__":
    main()
