#!/usr/bin/env python3
"""Draws the look of the inner screens: out/skin/<number>.png and two fonts.

  tools/skin.py [folder [frame with the car] [fonts folder]]      (needs numpy, Pillow, fontTools)

Every picture is our own drawing. Number and size are the stock ones, as the
interface puts them together by size (docs/Design.md, "The inner screens").
Kinds, by what the interface makes of a number: A = only how much of the
screen's colour, GA = grey and how solid, RGBA = as drawn.

The selected row needs LINE = 9 rows less around it than stock (Skin.java,
number 88), so that the round corners fit in its top and bottom pictures.
"""
import pathlib, sys
import numpy as np
from PIL import Image
R = pathlib.Path(__file__).resolve().parent.parent
OUT = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else R / "out/skin"
OUT.mkdir(parents=True, exist_ok=True)
for old in OUT.glob("*.*"):
    if old.suffix != ".bin": old.unlink()
CAR = (255, 74, 66)

def save(n, a, rgb=None):
    """a: 0..1; one layer = A, (grey, solid) = GA, with rgb = RGBA."""
    b = lambda v: np.uint8(np.clip(np.round(np.asarray(v) * 255), 0, 255))
    if rgb is not None:
        v = b(a); m = np.dstack([np.full_like(v, c) for c in rgb] + [v]); Image.fromarray(m, "RGBA").save(OUT / f"{n}.png")
    elif isinstance(a, tuple): Image.fromarray(np.dstack([b(a[0]), b(a[1])]), "LA").save(OUT / f"{n}.png")
    else: Image.fromarray(b(a), "L").save(OUT / f"{n}.png")

def grid(w, h, k=6):
    o = (np.arange(k) + .5) / k
    return (np.arange(w)[:, None] + o).ravel()[None, :], (np.arange(h)[:, None] + o).ravel()[:, None], k
def small(v, k): h, w = v.shape; return v.reshape(h // k, k, w // k, k).mean((1, 3))
def box(x, y, x0, y0, x1, y1, r):
    """How far outside a rectangle with round corners (inside: below 0)."""
    qx = np.abs(x - (x0 + x1) / 2) - (x1 - x0) / 2 + r; qy = np.abs(y - (y0 + y1) / 2) - (y1 - y0) / 2 + r
    return np.hypot(np.maximum(qx, 0), np.maximum(qy, 0)) + np.minimum(np.maximum(qx, qy), 0) - r

# ---- the selected row: a filled bar with round corners, a fine line and a glow ----
FILL_L, FILL_R, EDGE, GLOW, ROUND = .36, .13, .95, .34, 9.
def row(w, h, x0, x1, y0, y1, fade=0.):
    """One picture of it. x0/x1, y0/y1: where the bar's edge is in this picture; None: far outside it."""
    x, y, k = grid(w, h)
    d = box(x, y, -4000 if x0 is None else x0, -4000 if y0 is None else y0, 5000 if x1 is None else x1, 5000 if y1 is None else y1, ROUND)
    line = np.clip(1.5 - np.abs(d + .75) * 1.5, 0, 1).clip(0, 1) * EDGE
    if x1 is None: fill = np.full_like(d, FILL_L)
    else: t = np.clip((x - (x1 - 520)) / 520, 0, 1) + 0 * y; fill = FILL_L + (FILL_R - FILL_L) * t * t * (3 - 2 * t)
    v = np.where(d < 0, np.maximum(fill, line), GLOW * np.clip(1 - d / 10, 0, 1) ** 2)
    if fade: v = v * np.clip((x - 6) / fade, 0, 1)
    return small(v + 0 * x, k)
none = lambda w, h: (np.ones((h, w)), np.zeros((h, w)))
TOP, L0, R1 = 10, 5, 740                               # the row of the upper edge, the bar's left and right end
for n, s in ((8081, (60, 20)), (8082, (60, 20)), (8094, (13, 185)), (8095, (20, 235)), (8096, (29, 285)), (8097, (40, 335))): save(n, np.zeros((s[1], s[0])))
for n, s in ((8083, (60, 1)), (8086, (755, 22)), (8087, (755, 22)), (8088, (736, 1))): save(n, none(*s))
save(8083, (np.ones((1, 60)), row(60, 1, L0, None, None, None)))      # the only one in the middle on the left
save(8084, row(60, 20, L0, None, TOP, None)); save(8085, row(60, 20, L0, None, None, 10))
save(8089, row(755, 22, None, R1, TOP, None)); save(8090, row(755, 22, None, R1, None, 12)); save(8091, row(755, 1, None, R1, None, None))
for n, h in ((8098, 185), (8099, 235), (8100, 285), (8101, 335)): save(n, np.ones((h, 60)))     # nothing cut off along the old arc
def solid(h, y0, y1): v = np.zeros((h, 19)); v[max(y0, 0):y1] = .9; return v
save(8102, solid(22, TOP + 1, 22)); save(8103, solid(22, 0, 11)); save(8104, solid(1, 0, 1))      # its right end while an entry is moved
# In the car's screens: other sizes, and coloured already.
for n, s in ((68371, (60, 42)), (68372, (60, 24)), (68373, (60, 1)), (68376, (755, 42)), (68377, (755, 24)), (68378, (736, 1))): save(n, np.zeros((s[1], s[0])), CAR)
save(68373, row(60, 1, None, None, None, None, 24.), CAR)
save(68374, row(60, 42, None, None, TOP, None, 24.), CAR); save(68375, row(60, 24, None, None, None, 14, 24.), CAR)
save(68379, row(755, 42, None, 736, TOP, None), CAR); save(68380, row(755, 24, None, 736, None, 14), CAR); save(68381, row(755, 1, None, 736, None, None), CAR)

# ---- arrows: "more above", "more below", "opens another list" ----
def chevron(w, h, pts, t=1.15):
    x, y, k = grid(w, h, 8); d = 99 + 0 * x * y
    for (ax, ay), (bx, by) in zip(pts, pts[1:]):
        u = np.clip(((x - ax) * (bx - ax) + (y - ay) * (by - ay)) / ((bx - ax) ** 2 + (by - ay) ** 2), 0, 1)
        d = np.minimum(d, np.hypot(x - ax - u * (bx - ax), y - ay - u * (by - ay)))
    return small(np.clip((t - d) * 3 + .5, 0, 1), k)
save(8092, chevron(21, 9, [(4.5, 7), (10.5, 2), (16.5, 7)])); save(8093, chevron(21, 9, [(4.5, 2), (10.5, 7), (16.5, 2)]))
save(8105, chevron(11, 9, [(1.8, 6.4), (5.5, 2.6), (9.2, 6.4)])); save(8106, chevron(11, 9, [(1.8, 2.6), (5.5, 6.4), (9.2, 2.6)]))
RIGHT = [(6, 3.2), (11.2, 8.5), (6, 13.8)]
save(8108, chevron(17, 17, RIGHT)); save(8109, chevron(17, 17, RIGHT) * .35); save(8110, chevron(17, 17, RIGHT))

# ---- the corner buttons: a short line under or over each name ----
def mark(left, top):
    x, y, k = grid(196, 15); a, b = (6, 48) if left else (148, 190); yy = 4.5 if top else 10.5
    d = box(x, y, a, yy - 1.5, b, yy + 1.5, 1.5)
    return small(np.where(d < 0, 1., .4 * np.clip(1 - d / 6, 0, 1) ** 2), k)
save(8000, mark(True, True)); save(8005, mark(False, True)); save(8119, mark(True, False)); save(8124, mark(False, False))

# ---- windows over a screen: a quiet frame, and the open corner button as a tab ----
LINE_G, SIDE_G, TAB_G = .42, .30, .17
def mix(layers):
    """[(grey, solid), ...] from below to the top, as one."""
    g = 0.; a = 0.
    for gg, aa in layers: o = aa + a * (1 - aa); g = np.where(o > 0, (gg * aa + g * a * (1 - aa)) / np.maximum(o, 1e-6), 0); a = o
    return g, a
def down(g, k): return small(g[1] + 0 * g[0], k)
def frame(n, w, h, d, inside=None, grey=LINE_G, dark=.47, reach=17.):
    """d: distance to the window's edge, below 0 inside the window."""
    x, y, k = grid(w, h); d = d(x, y); shade = dark * np.clip(1 - np.abs(d) / reach, 0, 1) ** 2
    L = [(0 * d, np.where(d < 0, shade, 0 if inside is None else 0 * d))]
    if inside is not None: L.append((inside(x, y) + 0 * d, (d >= 0) * 1.))
    L.append((grey + 0 * d, np.clip(1 - np.abs(d) * 1.0, 0, 1)))
    g, a = mix(L); aa = small(a, k); gg = small(g * a, k); save(n, (np.where(aa > 0, gg / np.maximum(aa, 1e-6), 0), aa))
def curve(x, x0, x1, y0, y1):
    t = np.clip((x - x0) / (x1 - x0), 0, 1); return y0 + (y1 - y0) * t * t * t * (t * (6 * t - 15) + 10)
def slope(f, x): return np.sqrt(1 + ((f(x + .05) - f(x - .05)) / .1) ** 2)
tab = lambda y, a, b: TAB_G * (.55 + .45 * np.clip((y - a) / (b - a), 0, 1))
def steep(n, w, left, top):
    """The tab's slanted side: from the tab's outer edge to the window's edge."""
    a, b = (1., 45.) if top else (61.5, 17.)
    mid = (6., 29.) if w == 35 else (4., 36.)
    f = (lambda x: curve(x, mid[0], mid[1], a, b)) if left else (lambda x: curve(w - x, mid[0], mid[1], a, b))
    s = 1 if top else -1
    d = lambda x, y: -s * (y - f(x)) / slope(f, x) if False else s * (f(x) - y) / slope(f, x)
    # Below 0 is outside the tab here, on the far side of the line from it.
    x, y, k = grid(w, 63); v = d(x, y) + 0 * x * y                         # > 0: beyond the line, away from the window
    limit = (y < 45.) if top else (y >= 17.)
    inwin = (v < 0)
    solid_ = inwin & limit
    L = [(tab(y, 0, 45) + 0 * v if top else tab(62 - y, 0, 45) + 0 * v, solid_ * 1.),
         (0 * v, np.where(~limit, .47 * np.clip(1 - np.abs(y - (45. if top else 17.)) / 17, 0, 1) ** 2, 0) + 0 * v),
         (LINE_G + 0 * v, np.clip(1.15 - np.abs(v), 0, 1))]
    g, a_ = mix(L); aa = small(a_ + 0 * x, k); gg = small(g * a_ + 0 * x, k); save(n, (np.where(aa > 0, gg / np.maximum(aa, 1e-6), 0), aa))
for n in (8010, 8040): steep(n, 35, True, True)
for n in (8011, 8041): steep(n, 35, False, True)
for n in (8012, 8042): steep(n, 57, True, False)
for n in (8013, 8043): steep(n, 57, False, False)
y = np.arange(63) + .5
for n in (8014, 8044): save(n, (np.where((y > 1) & (y < 3), LINE_G, tab(y, 0, 45))[:, None], ((y > 1) & (y < 46))[:, None] * 1.))
for n in (8015, 8045): save(n, (np.where(y > 61, LINE_G, tab(62 - y, 0, 45))[:, None], (y > 17)[:, None] * 1.))
s16 = lambda q: .43 * np.clip(1 - q / 17, 0, 1) ** 2
def strip(n, m, first, along, grey):
    """A straight edge: the line, then its shadow."""
    q = np.arange(m) + .5; g = np.where(q < 1, grey, 0.); a = np.where(q < 1, 1., s16(q - 1))
    if not first: g, a = g[::-1], a[::-1]
    save(n, (np.repeat(g[None, :], along, 0), np.repeat(a[None, :], along, 0)) if along > 1 or n in (8038, 8039) else (g[:, None], a[:, None]))
strip(8016, 18, False, 1, SIDE_G); strip(8017, 18, True, 1, SIDE_G); strip(8018, 18, False, 1, LINE_G); strip(8019, 18, True, 1, LINE_G)
strip(8020, 17, False, 299, SIDE_G); strip(8021, 17, True, 299, SIDE_G); strip(8022, 17, False, 299, SIDE_G); strip(8023, 17, True, 299, SIDE_G)
def corner(n, right, bottom, grey):
    d = lambda x, y: box(x, y, -500 if right else .5, -500 if bottom else .5, 16.5 if right else 517, 16.5 if bottom else 517, 9.)
    frame(n, 17, 17, d, None, grey, .43)
for n, r, b, g in ((8024, 1, 1, SIDE_G), (8025, 1, 0, LINE_G), (8026, 0, 1, SIDE_G), (8027, 0, 0, LINE_G), (8028, 1, 1, LINE_G), (8029, 1, 0, SIDE_G), (8030, 0, 1, LINE_G), (8031, 0, 0, SIDE_G)): corner(n, r, b, g)
# A small window in the middle: here the shadow lies outside it.
def around(n, right, bottom):
    x, y, k = grid(28, 28); d = box(x, y, -500 if right else 18.5, -500 if bottom else 18.5, 9.5 if right else 528, 9.5 if bottom else 528, 9.)
    g, a = mix([(0 * d, np.where(d > 0, .95 * np.clip(1 - d / 19, 0, 1) ** 2, 0)), (LINE_G + 0 * d, np.clip(1 - np.abs(d), 0, 1))])
    aa = small(a, k); gg = small(g * a, k); save(n, (np.where(aa > 0, gg / np.maximum(aa, 1e-6), 0), aa))
around(8032, 1, 0); around(8033, 0, 0); around(8034, 1, 1); around(8035, 0, 1)
def edge(n, first, flat):
    q = np.arange(19) + .5; g = np.where(q < 1, LINE_G, 0.); a = np.where(q < 1, 1., .95 * np.clip(1 - (q - 1) / 18, 0, 1) ** 2)
    if not first: g, a = g[::-1], a[::-1]
    save(n, (g[None, :], a[None, :]) if flat else (g[:, None], a[:, None]))
edge(8036, False, False); edge(8037, True, False); edge(8038, False, True); edge(8039, True, True)
# ---- the bar at the bottom ----
bar = np.linspace(.055, .085, 47)[:, None]
save(8848, (bar, np.ones((47, 1)))); save(8849, (np.array([[.16], [.10], [.055], [.055]]), np.ones((4, 1))))
# ---- our own numbers, put on the screens by Screens.java ----
# 9990, 9991: the glowing bar beside a corner button's text, in the screen's colour.
for n, at in ((9990, 10.), (9991, 26.)):
    x, y, k = grid(40, 60); d = box(x, y, at, 18, at + 4, 42, 2.)
    save(n, small(np.maximum(np.clip(.5 - d, 0, 1), .62 * np.exp(-(np.clip(d, 0, None) / 5.2) ** 1.35)) * np.clip((13 - d) / 4, 0, 1), k), (255, 255, 255))
# 9993: there is more text from the station.
x, y, k = grid(34, 34); d = np.hypot(x - 17, y - 17) - 13
i = np.maximum(np.clip(.5 - box(x, y, 15.6, 15, 18.4, 23.6, .8), 0, 1), np.clip(.5 - (np.hypot(x - 17, y - 11.4) - 1.8), 0, 1))
a = small(np.clip(.5 - d, 0, 1), k); t = small(i, k)
Image.fromarray(np.uint8(np.dstack([c * (1 - t) + o * t for c, o in zip((255, 150, 50), (16, 18, 22))] + [a * 255])), "RGBA").save(OUT / "9993.png")
# 9992: the playing station: the car and its waves, a frame of our own 3D menu (Audi's car: the frame is never in the repo).
if len(sys.argv) > 2:
    W, H = 800, 431; BG = np.array([5, 6, 9.])
    f = np.full((H, 1100, 3), BG); im = np.asarray(Image.open(sys.argv[2]).convert("RGB").resize((800, 480), Image.LANCZOS)).astype(float); f[:, 215:1015] = im[36:36 + H]; f = f[:, :W]
    y = np.arange(H)[:, None] + .5; x = np.arange(W)[None, :] + .5
    down = np.interp(y, [0, 90, 300, 435], [.85, 0, 0, 1]); side = np.interp(x, [215, 330, 560], [1, .86, 0])
    cover = 1 - (1 - (down + 0 * x)) * (1 - (side + 0 * y))         # 10017: the same with the live car behind it: only the shade
    for v in (down + 0 * x, side + 0 * y): f = f * (1 - v[..., None]) + BG * v[..., None]
    from PIL import ImageDraw, ImageFont
    m = Image.fromarray(np.uint8(np.clip(f + np.random.default_rng(1).random(f.shape) - .5, 0, 255) + .5))
    shade = Image.fromarray(np.uint8(np.dstack([np.full((H, W, 3), BG), np.clip(cover * 255 + np.random.default_rng(1).random(cover.shape) - .5, 0, 255) + .5])), "RGBA")
    fonts = pathlib.Path(sys.argv[3]); s = ImageFont.truetype(str(fonts / "symbols/MaterialSymbolsRounded.ttf"), 23); s.set_variation_by_axes([1, 0, 24, 500])
    code = dict(l.split() for l in (fonts / "symbols/names.codepoints").read_text().splitlines())["radio"]
    bold = ImageFont.truetype(str(fonts / "roboto/Roboto-Bold.ttf"), 19)
    for i in (m, shade): g = ImageDraw.Draw(i); g.text((176, 103), chr(int(code, 16)), font=s, fill=(255, 150, 50), anchor="lm"); g.text((207, 103), "FM", font=bold, fill=(255, 150, 50), anchor="lm")
    shade.crop((4, 0, W, H)).save(OUT / "10017.png")
    # 9994, 9996: a station whose logo we do not know, in the list and on its own screen.
    for n, size, r, glyph in ((9994, 42, 21, 22), (9996, 112, 20, 58)):
        k = 4; t = Image.new("RGBA", (size * k, size * k)); q = 4 if n == 9994 else 0
        ImageDraw.Draw(t).rounded_rectangle((q * k, q * k, (size - q) * k - 1, (size - q) * k - 1), (r - q) * k, fill=(29, 32, 39, 255), outline=(62, 67, 78, 255), width=k)
        v = ImageFont.truetype(str(fonts / "symbols/MaterialSymbolsRounded.ttf"), glyph * k); v.set_variation_by_axes([1, 0, 24, 400])
        ImageDraw.Draw(t).text((size * k / 2, size * k / 2), chr(int(code, 16)), font=v, fill=(186, 193, 205) if n == 9994 else (255, 150, 50), anchor="mm")
        t.resize((size, size), Image.LANCZOS).save(OUT / f"{n}.png")
    m.crop((4, 0, W, H)).convert("RGBA").save(OUT / "9992.png")
print(len(list(OUT.glob("*.png"))), "pictures")
