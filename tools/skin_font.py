#!/usr/bin/env python3
"""Makes the two fonts of the inner screens from Roboto:  tools/skin_font.py <folder with Roboto-*.ttf> <out folder>

The interface finds a font by its name, so they get names of their own. Bold
has to have the word Bold in name 2: the unit's library takes a font only when
name and kind are both the ones asked for (0.17 to 0.19 did not have it). Line
height as the stock font has it, so that no text moves up or down. Characters
the interface has and Roboto lacks (arrows, squares) are drawn here.
"""
import pathlib, sys
from fontTools import subset
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.ttLib import TTFont
SRC, OUT = map(pathlib.Path, sys.argv[1:3])
# Drawn in the font's own 2048ths, as wide as the stock ones.
def poly(*pts):
    p = TTGlyphPen(None)
    for c in pts:
        p.moveTo(c[0]); [p.lineTo(q) for q in c[1:]]; p.closePath()
    return p.glyph()
def turn(pts, a, b, c, d, cx=886, cy=728): return [(round(cx + a * (x - cx) + b * (y - cy)), round(cy + c * (x - cx) + d * (y - cy))) for x, y in pts]
RIGHT = [(150, 640), (150, 816), (1290, 816), (850, 1256), (975, 1380), (1627, 728), (975, 76), (850, 200), (1290, 640)]
K = 0.70710678
def cw(pts):                                             # filled contours run clockwise
    s = sum(x0 * y1 - x1 * y0 for (x0, y0), (x1, y1) in zip(pts, pts[1:] + pts[:1])); return pts if s < 0 else pts[::-1]
DRAWN = {0x2192: (1771, [RIGHT]), 0x2190: (1771, [turn(RIGHT, -1, 0, 0, 1)]), 0x2191: (1771, [turn(RIGHT, 0, -1, 1, 0)]), 0x2193: (1771, [turn(RIGHT, 0, 1, -1, 0)]),
         0x2197: (1771, [turn(RIGHT, K, -K, K, K)]), 0x2196: (1771, [turn(RIGHT, -K, -K, K, -K)]),
         0x2198: (1771, [turn(RIGHT, K, K, -K, K)]), 0x2199: (1771, [turn(RIGHT, -K, K, -K, -K)]),
         0x25AA: (760, [[(130, 480), (130, 980), (630, 980), (630, 480)]]),
         0x25BA: (1078, [[(150, 280), (150, 1180), (930, 730)]]), 0x25C0: (1078, [[(930, 280), (930, 1180), (150, 730)]]),
         0x25C6: (1078, [[(539, 250), (60, 730), (539, 1210), (1018, 730)]]), 0x2219: (717, [[(248, 620), (248, 840), (468, 840), (468, 620)]])}
SAME = {0x2300: 0x00D8, 0xF62F: 0x00A7, **{0xF630 + i: 0x30 + i for i in range(10)}}
KEEP = [*range(0x20, 0x250), *range(0x2B0, 0x530), *range(0x1E00, 0x2000), *range(0x2000, 0x2090), *range(0x20A0, 0x20C0), *range(0x2100, 0x2160), 0x2202, 0x2206, 0x220F, 0x2211, 0x2212, 0x221A, 0x221E, 0x222B, 0x2248, 0x2260, 0x2264, 0x2265, 0x25CA, *range(0xFB00, 0xFB05)]
for weight, name in (("Regular", "MMI Reskin"), ("Medium", "MMI Reskin Bold")):
    f = TTFont(SRC / f"Roboto-{weight}.ttf")
    o = subset.Options(); o.layout_features = ["kern", "mark", "mkmk", "ccmp", "locl"]; o.hinting = False; o.notdef_outline = True; o.name_IDs = ["*"]
    s = subset.Subsetter(o); s.populate(unicodes=KEEP); s.subset(f)
    order, new = list(f.getGlyphOrder()), {}
    for u, (w, shapes) in DRAWN.items():
        g = f"own{u:04X}"; order.append(g); f["glyf"].glyphs[g] = poly(*[cw([(round(x), round(y)) for x, y in s]) for s in shapes]); f["hmtx"].metrics[g] = (w, 0); new[u] = g
    f.setGlyphOrder(order); f["glyf"].glyphOrder = order
    for g in new.values(): q = f["glyf"][g]; q.recalcBounds(f["glyf"]); f["hmtx"].metrics[g] = (f["hmtx"].metrics[g][0], q.xMin)
    best = f.getBestCmap(); new.update({u: best[v] for u, v in SAME.items()})
    for t in f["cmap"].tables:
        if t.isUnicode(): t.cmap.update(new)
    f["maxp"].numGlyphs = len(order)
    up = f["head"].unitsPerEm; h, x = f["hhea"], f["OS/2"]            # 4014 and 983 of 4096
    h.ascent = x.usWinAscent = round(4014 * up / 4096); h.descent = -round(983 * up / 4096); x.usWinDescent = round(983 * up / 4096); h.lineGap = 0
    x.sTypoAscender, x.sTypoDescender, x.sTypoLineGap = h.ascent - round(901 * up / 4096), h.descent, round(901 * up / 4096)
    bold = name.endswith("Bold")            # marked as Audi's two are: asked for bold, the unit makes one that is not marked so bolder itself
    f["head"].macStyle, x.fsSelection, x.usWeightClass = (65, 0x20, 700) if bold else (64, 0x40, 400)
    n = f["name"]; n.names = []
    for i, t in ((0, "Based on Roboto, Copyright 2011 Google Inc., Apache License 2.0"), (1, name), (2, "Bold" if bold else "Regular"), (3, f"{name} 1"), (4, name), (5, "Version 1.0"), (6, name.replace(" ", "-")), (13, "Apache License 2.0")):
        n.setName(t, i, 3, 1, 0x409); n.setName(t, i, 1, 0, 0)
    for t in ("DSIG", "LTSH", "VDMX", "hdmx", "gasp"):
        if t in f: del f[t]
    p = OUT / (name.replace(" ", "") + ".ttf"); f.save(p); print(p.name, p.stat().st_size, "bytes,", len(order), "glyphs")
