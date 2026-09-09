"""Generates the banner's background layer.

Aesthetic: abstract computational geometry — a sheared compute lattice on the left,
a layered agent/graph topology on the right, faint data trajectories flowing between
them. Deliberately NOT space/astronomy: no scattered star field, no constellation
clusters, no orbital rings. Every dot in this artwork is a graph vertex sitting on a
structure. Also no clouds, fiber trails, brains, circuits or binary.

The centre stays dark and open so the headline and four columns have room.

Writes background + the existing content layer, so build_banner.py can still
regenerate the content on top. Both generators preserve each other's layer.
"""
import math, sys

W, H = 1584, 396
PROJ = "/Users/nusrat/Desktop/AI Projects/sample/Nusrat/linkedin-banner.svg"
# keep-out box for the content layer (headline, rule, four columns)
BAND = (330, 8, 1362, 344)

def in_band(x, y):
    return BAND[0] < x < BAND[2] and BAND[1] < y < BAND[3]

def wob(seed, t, octaves=3):
    """Deterministic smooth wobble in roughly [-1, 1] — no RNG, so output is stable."""
    v = 0.0
    for k in range(1, octaves + 1):
        v += math.sin(t * k * 1.31 + seed * (k + 2.3)) / k
    return v / sum(1 / k for k in range(1, octaves + 1))

def bez(p0, p1, p2, p3, t):
    u = 1 - t
    return (u**3*p0[0] + 3*u*u*t*p1[0] + 3*u*t*t*p2[0] + t**3*p3[0],
            u**3*p0[1] + 3*u*u*t*p1[1] + 3*u*t*t*p2[1] + t**3*p3[1])

o = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">']
o.append('''<defs>
<linearGradient id="bg" x1="0" y1="0" x2="0.4" y2="1">
  <stop offset="0" stop-color="#05070f"/>
  <stop offset="0.5" stop-color="#080d20"/>
  <stop offset="1" stop-color="#0b1130"/>
</linearGradient>
<radialGradient id="wViolet" cx="0.5" cy="0.5" r="0.5">
  <stop offset="0" stop-color="#7c4dff" stop-opacity="0.26"/>
  <stop offset="0.55" stop-color="#7c4dff" stop-opacity="0.085"/>
  <stop offset="1" stop-color="#7c4dff" stop-opacity="0"/>
</radialGradient>
<radialGradient id="wBlue" cx="0.5" cy="0.5" r="0.5">
  <stop offset="0" stop-color="#2f6bff" stop-opacity="0.22"/>
  <stop offset="0.55" stop-color="#2f6bff" stop-opacity="0.072"/>
  <stop offset="1" stop-color="#2f6bff" stop-opacity="0"/>
</radialGradient>
<radialGradient id="wCyan" cx="0.5" cy="0.5" r="0.5">
  <stop offset="0" stop-color="#22c8e8" stop-opacity="0.16"/>
  <stop offset="0.55" stop-color="#22c8e8" stop-opacity="0.052"/>
  <stop offset="1" stop-color="#22c8e8" stop-opacity="0"/>
</radialGradient>
<linearGradient id="stream" x1="0" y1="0" x2="1" y2="0">
  <stop offset="0" stop-color="#3fe0f5" stop-opacity="0"/>
  <stop offset="0.35" stop-color="#4b8dff" stop-opacity="1"/>
  <stop offset="0.7" stop-color="#a855f7" stop-opacity="1"/>
  <stop offset="1" stop-color="#ec4899" stop-opacity="0"/>
</linearGradient>
<radialGradient id="gVertex" cx="0.5" cy="0.5" r="0.5">
  <stop offset="0" stop-color="#9fc0ff" stop-opacity="0.75"/>
  <stop offset="0.55" stop-color="#9fc0ff" stop-opacity="0.25"/>
  <stop offset="1" stop-color="#9fc0ff" stop-opacity="0"/>
</radialGradient>
<radialGradient id="gNode" cx="0.5" cy="0.5" r="0.5">
  <stop offset="0" stop-color="#3fe0f5" stop-opacity="0.9"/>
  <stop offset="0.55" stop-color="#3fe0f5" stop-opacity="0.315"/>
  <stop offset="1" stop-color="#3fe0f5" stop-opacity="0"/>
</radialGradient>
<linearGradient id="txt" x1="0" y1="0" x2="1" y2="0">
  <stop offset="0" stop-color="#3fe0f5"/>
  <stop offset="1" stop-color="#a855f7"/>
</linearGradient>
<linearGradient id="rule" x1="0" y1="0" x2="1" y2="0">
  <stop offset="0" stop-color="#3fe0f5"/>
  <stop offset="1" stop-color="#3fe0f5" stop-opacity="0"/>
</linearGradient>
</defs>''')

# ---------------------------------------------------------------- ground + washes
o.append(f'<rect width="{W}" height="{H}" fill="url(#bg)"/>')
for cx, cy, r, g in [(60, 340, 430, "wViolet"), (1530, 110, 470, "wBlue"),
                     (20, 70, 300, "wCyan"), (1440, 400, 380, "wViolet")]:
    o.append(f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="url(#{g})"/>')

# ---------------------------------------------------------------- left: sheared compute lattice
# A regular mesh, sheared and softly warped, thinning out toward the centre.
COLS_, ROWS = 9, 12
grid = {}
for r in range(ROWS):
    for c in range(COLS_):
        x = -70 + c * 52
        y = -24 + r * 40
        x += (y / H) * 46 + 7 * wob(c * 0.7, y * 0.02)      # shear + warp
        y += 6 * wob(r * 1.3 + 5, x * 0.013)
        grid[(r, c)] = (x, y)

def fade(x):
    return max(0.0, math.exp(-(x + 70) / 210))

for (r, c), (x, y) in grid.items():
    for dr, dc in ((0, 1), (1, 0), (1, 1)):
        q = grid.get((r + dr, c + dc))
        if not q:
            continue
        mx = (x + q[0]) / 2
        if in_band(mx, (y + q[1]) / 2) or mx > BAND[0]:
            continue
        op = 0.26 * fade(mx) * (0.55 if (dr, dc) == (1, 1) else 1.0)
        if op < 0.012:
            continue
        col = "#6f8dff" if (r + c) % 3 else "#3fe0f5"
        o.append(f'<line x1="{x:.1f}" y1="{y:.1f}" x2="{q[0]:.1f}" y2="{q[1]:.1f}" '
                 f'stroke="{col}" stroke-width="{0.55 + 0.35 * fade(mx):.2f}" opacity="{op:.3f}"/>')
for (r, c), (x, y) in grid.items():
    if x > BAND[0] or in_band(x, y):
        continue
    op = 0.54 * fade(x)
    if op < 0.02:
        continue
    if (r * 3 + c) % 5 == 0:                                 # a few emphasised vertices
        o.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="{5.5:.1f}" fill="url(#gVertex)" opacity="{op*0.5:.3f}"/>')
        o.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="1.9" fill="#cfe0ff" opacity="{min(op*1.1,0.8):.3f}"/>')
    else:
        o.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="1.2" fill="#9fc0ff" opacity="{op:.3f}"/>')

# ---------------------------------------------------------------- right: layered agent topology
# Four ranks of nodes wired rank-to-rank — a distributed-agent / compute-graph read.
LAYERS = [(1392, 5), (1462, 4), (1532, 5), (1600, 3)]
layers = []
for li, (lx, n) in enumerate(LAYERS):
    pts = []
    for k in range(n):
        y = 44 + (H - 88) * (k + 0.5) / n + 20 * wob(li * 2.1 + k, li + k * 1.7)
        pts.append((lx + 9 * wob(k + li * 3.3, y * 0.02), y))
    layers.append(pts)
for li in range(len(layers) - 1):
    for i, p in enumerate(layers[li]):
        for j, q in enumerate(layers[li + 1]):
            if (i + j + li) % 2:                             # wire a subset, not a full mesh
                continue
            op = 0.26 - 0.055 * abs(i - j)
            if op < 0.03:
                continue
            o.append(f'<line x1="{p[0]:.1f}" y1="{p[1]:.1f}" x2="{q[0]:.1f}" y2="{q[1]:.1f}" '
                     f'stroke="#7fa6ff" stroke-width="0.7" opacity="{op:.3f}"/>')
for li, pts in enumerate(layers):
    for k, (x, y) in enumerate(pts):
        big = (k + li) % 3 == 0
        o.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="{7 if big else 5:.1f}" fill="url(#gVertex)" opacity="0.34"/>')
        o.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="{2.2 if big else 1.5:.1f}" fill="#cfe0ff" opacity="0.62"/>')

# ---------------------------------------------------------------- data trajectories
# Long vector paths through the top and bottom margins, with a few packets riding them.
TRAJ = [(-60, 26, 180, -18, 360, 70, 560, 22),
        (-60, 96, 150, 40, 330, 128, 520, 74),
        (-60, 300, 170, 356, 380, 286, 585, 330),
        (-60, 372, 210, 330, 430, 392, 640, 352),
        (1020, 24, 1220, -20, 1400, 56, 1640, 8),
        (1060, 348, 1260, 392, 1440, 320, 1640, 366),
        (1100, 200, 1300, 150, 1460, 250, 1640, 196)]
for i, (x0, y0, x1, y1, x2, y2, x3, y3) in enumerate(TRAJ):
    p0, p1, p2, p3 = (x0, y0), (x1, y1), (x2, y2), (x3, y3)
    o.append(f'<path d="M {x0} {y0} C {x1} {y1} {x2} {y2} {x3} {y3}" fill="none" '
             f'stroke="url(#stream)" stroke-width="{0.8 + 0.45 * (i % 3):.2f}" opacity="{0.13 + 0.04 * (i % 3):.3f}"/>')
    # one packet per path, and only where it is clear of the content band
    px, py = bez(p0, p1, p2, p3, 0.5 + 0.12 * wob(i, 3.1))
    if not in_band(px, py):
        o.append(f'<circle cx="{px:.1f}" cy="{py:.1f}" r="3.2" fill="url(#gVertex)" opacity="0.18"/>')
        o.append(f'<circle cx="{px:.1f}" cy="{py:.1f}" r="1.2" fill="#cfe0ff" opacity="0.38"/>')

# ---------------------------------------------------------------- routed path through the lattice
# One brighter chain of edges: a reasoning/routing trace across the compute mesh.
route = [(9, 0), (8, 1), (7, 1), (6, 2), (5, 2), (4, 3), (3, 3), (2, 4)]
for a, b in zip(route, route[1:]):
    if a in grid and b in grid:
        (ax, ay), (bx, by) = grid[a], grid[b]
        if max(ax, bx) > BAND[0]:
            continue
        o.append(f'<line x1="{ax:.1f}" y1="{ay:.1f}" x2="{bx:.1f}" y2="{by:.1f}" '
                 f'stroke="#3fe0f5" stroke-width="1.2" opacity="0.26"/>')
for n in route:
    if n in grid and grid[n][0] < BAND[0]:
        x, y = grid[n]
        o.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="4.4" fill="url(#gNode)" opacity="0.26"/>')
        o.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="1.7" fill="#dff6ff" opacity="0.60"/>')

background = "\n".join(o)
src = sys.argv[1] if len(sys.argv) > 1 else PROJ
old = open(src).read()
open(sys.argv[2] if len(sys.argv) > 2 else PROJ, "w").write(background + "\n" + old[old.index("<text"):])
print("background rebuilt:", len(o), "elements")
