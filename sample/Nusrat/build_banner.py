# Rebuilds the content layer of linkedin-banner.svg (headline, subline, columns).
# Background art (gradients, wave, particle field) is preserved verbatim.
import re

SRC = "/Users/nusrat/Desktop/AI Projects/sample/Nusrat/linkedin-banner.svg"
lines = open(SRC).read().split("\n")
# everything up to the first <text> is background art; the rest is regenerated,
# so the script is idempotent and can be re-run over its own output
head_idx = next(i for i, l in enumerate(lines) if l.startswith('<text'))
background = "\n".join(lines[:head_idx])

FONT = "'Helvetica Neue','Helvetica','Arial',sans-serif"
X0, X1 = 412.0, 1450.0
DY = 20            # nudge the column block down: 3 rows leave more air than the old 4-5          # content band, matches the rule above it
NCOL = 4
PITCH = (X1 - X0) / NCOL

ICONS = {
 "chip": '<rect x="5" y="5" width="14" height="14" rx="3"/><circle cx="12" cy="12" r="3.2"/>'
         '<path d="M9 5V2M15 5V2M9 19v3M15 19v3M5 9H2M5 15H2M19 9h3M19 15h3"/>',
 "cube": '<path d="M3 7.5 12 2.5 21 7.5 21 16.5 12 21.5 3 16.5Z"/><path d="M3 7.5 12 12.5 21 7.5"/>'
         '<path d="M12 12.5 12 21.5"/>',
 "hex":  '<path d="M12 2.2 20 6.9 20 16.3 12 21 4 16.3 4 6.9Z"/><circle cx="12" cy="12" r="2.3"/>'
         '<path d="M12 9.7 12 5.2M13.9 13.2 17.6 15.4M10.1 13.2 6.4 15.4"/>'
         '<circle cx="12" cy="5.2" r="1"/><circle cx="17.6" cy="15.4" r="1"/><circle cx="6.4" cy="15.4" r="1"/>',
 "flask":'<path d="M9.2 2.6h5.6"/><path d="M10.6 2.6v6.6L5.9 18.1a1.9 1.9 0 0 0 1.7 2.9h8.8a1.9 1.9 0 0 0 1.7-2.9l-4.7-8.9V2.6"/>'
         '<path d="M8.1 14.6h7.8"/><circle cx="10.6" cy="17.3" r="0.9"/><circle cx="13.7" cy="18.2" r="0.7"/>',
}

# Four equal dimensions, distinguished only by accent colour. The accents follow the
# wave gradient's own progression: cyan -> blue -> violet -> pink.
COLS = [
 dict(icon="chip",  accent="#3fe0f5", title="Enterprise AI",                  tsize=16,
      items=["AI Platforms", "Agentic Systems", "Enterprise Knowledge", "Intelligent Automation"]),
 dict(icon="cube",  accent="#5f9bff", title="Product & Platform Engineering", tsize=13.5,
      items=["Enterprise Software", "Developer Platforms", "Cloud & Distributed Systems"]),
 dict(icon="hex",   accent="#a78bfa", title="Architecture & Governance",      tsize=14,
      items=["Software Architecture", "AI Governance & Guardrails", "Evaluation & Observability"]),
 dict(icon="flask", accent="#e879b9", title="Research",                       tsize=16,
      items=["AI-Native Systems", "Distributed Reasoning", "AI Systems Evaluation"]),
]

esc = lambda s: s.replace("&", "&amp;")

o = []
# ---- headline -------------------------------------------------------------
o.append(f'<text x="412" y="63" font-family="{FONT}" font-size="32" font-weight="800" letter-spacing="0.2">'
         f'<tspan fill="#eef4ff">Building </tspan>'
         f'<tspan fill="url(#txt)">Enterprise AI Platforms, Products &amp; AI-Native Systems</tspan></text>')
# ---- subline --------------------------------------------------------------
sub = ["Technology Strategy", "Engineering Leadership", "Product & Platform Engineering",
       "Software Architecture"]
sep = '<tspan fill="#a855f7">&#160;&#160;&#8226;&#160;&#160;</tspan>'
spans = sep.join(f'<tspan fill="#9fb0da">{esc(s)}</tspan>' for s in sub)
o.append(f'<text x="413" y="97" font-family="{FONT}" font-size="15" font-weight="600" '
         f'letter-spacing="0.8">{spans}</text>')
o.append('<rect x="412" y="114" width="1038" height="1.4" fill="url(#rule)" opacity="0.6"/>')

# ---- connector rails between the icon tiles -------------------------------
for i in range(NCOL - 1):
    a, b = X0 + i * PITCH + 40, X0 + (i + 1) * PITCH
    mid = (a + b) / 2
    o.append(f'<path d="M {a:.1f} {152.0+DY} L {b:.1f} {152.0+DY}" stroke="#3fe0f5" stroke-width="5" '
             f'opacity="0.055" stroke-linecap="round"/>')
    o.append(f'<path d="M {a:.1f} {152.0+DY} L {b:.1f} {152.0+DY}" stroke="url(#txt)" stroke-width="1.4" '
             f'opacity="0.40" stroke-linecap="round"/>')
    o.append(f'<circle cx="{mid:.1f}" cy="{152.0+DY}" r="5" fill="url(#gNode)" opacity="0.55"/>')
    o.append(f'<circle cx="{mid:.1f}" cy="{152.0+DY}" r="1.9" fill="#eef4ff" opacity="0.85"/>')

# ---- columns --------------------------------------------------------------
for i, c in enumerate(COLS):
    x = X0 + i * PITCH
    t_fill, i_fill = "#eef4ff", "#e3ebff"
    o.append(f'<rect x="{x:.1f}" y="{132+DY}" width="40" height="40" rx="11" fill="#0a1330" '
             f'fill-opacity="0.9" stroke="{c["accent"]}" stroke-opacity="0.6" stroke-width="1.2"/>')
    o.append(f'<rect x="{x:.1f}" y="{132+DY}" width="40" height="40" rx="11" fill="{c["accent"]}" '
             f'fill-opacity="0.10"/>')
    o.append(f'<g transform="translate({x+8:.1f},{140+DY})" fill="none" stroke="{c["accent"]}" '
             f'stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">{ICONS[c["icon"]]}</g>')
    o.append(f'<text x="{x:.1f}" y="{194+DY}" font-family="{FONT}" font-size="{c["tsize"]}" '
             f'font-weight="800" letter-spacing="0.2" fill="{t_fill}">{esc(c["title"])}</text>')
    for k, item in enumerate(c["items"]):
        y = 221 + DY + 23 * k
        o.append(f'<circle cx="{x+3:.1f}" cy="{y-4}" r="1.8" fill="{c["accent"]}"/>')
        o.append(f'<text x="{x+13:.1f}" y="{y}" font-family="{FONT}" font-size="11.5" '
                 f'font-weight="500" letter-spacing="0" fill="{i_fill}">{esc(item)}</text>')

open("linkedin-banner.svg", "w").write(background + "\n" + "\n".join(o) + "\n</svg>")
print("wrote svg,", len(o), "content elements")
