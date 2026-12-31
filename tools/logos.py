#!/usr/bin/env python3
"""Station logos in one file for the car, from the station database in a unit's update.

  tools/logos.py <stl.1vw> <out/skin/logos.bin> [sheet.png]      (needs numpy, Pillow)

The database and the logos belong to others: never in this repo. From 0.41 on the file is in both packages, with NOTICE
(the owner, 2026-12-31). Who wants a logo out: tools/logos_out.txt.

All numbers big-endian. "MRL1", stations, logos; per station 16 bytes: code (0 = not known), frequency
in 100 kHz, the first digit of its country's codes, an empty byte, the name (8 letters and digits), the logo's number. Then per logo where its small and its large picture begin, and one end. A picture: its size,
how many colours, the colours (RGBA), and one byte per dot, packed (zlib).
"""
import collections, io, multiprocessing, pathlib, sqlite3, struct, sys, zlib
import numpy as np
from PIL import Image, ImageDraw
SMALL, LARGE = 42, 112

def plain(name):        # as Logos.plain
    return "".join(c for c in name.upper() if c.isalnum())[:8]

def mask(n, r):
    k = 4; m = Image.new("L", (n * k, n * k)); ImageDraw.Draw(m).rounded_rectangle((0, 0, n * k - 1, n * k - 1), r * k, fill=255); return m.resize((n, n), Image.LANCZOS)

def tile(blob):
    im = Image.open(io.BytesIO(blob)).convert("RGBA"); a = np.asarray(im).astype(float)
    if a[..., 3].max() < 40: return None
    ys, xs = np.where(a[..., 3] > 24); box = xs.min(), ys.min(), xs.max() + 1, ys.max() + 1; im = im.crop(box); a = a[box[1]:box[3], box[0]:box[2]]
    edge = np.concatenate([a[1], a[-2], a[:, 1], a[:, -2]]) if min(a.shape[:2]) > 4 else a.reshape(-1, 4)
    fill = .94                                      # its own plain ground goes on to the tile's edge
    if (edge[:, 3] > 235).mean() > .8:
        back = np.median(edge[:, :3], 0); same = (np.abs(edge[:, :3] - back).max(1) < 28).mean()
        if min(im.size) / max(im.size) > .9: fill = 1.
        elif same < .6: back = np.array([255, 255, 255.])
    else:
        fill = .82; k = a[..., 3] > 128; k = k if k.any() else a[..., 3] > 0; v = a[k]; light = .299 * v[:, 0] + .587 * v[:, 1] + .114 * v[:, 2]
        back = np.array([12, 13, 16.]) if (light > 215).mean() > .35 else np.array([255, 255, 255.])
    back = tuple(int(v) for v in back)
    out = []
    for n, r in ((SMALL, 9), (LARGE, 20)):
        f = n * fill / max(im.size)
        p = im.resize((max(1, round(im.size[0] * f)), max(1, round(im.size[1] * f))), Image.LANCZOS)
        t = Image.new("RGBA", (n, n), back + (255,)); t.alpha_composite(p, ((n - p.size[0]) // 2, (n - p.size[1]) // 2))
        q = t.convert("RGB"); ImageDraw.Draw(q).rounded_rectangle((0, 0, n - 1, n - 1), r, outline=tuple(int(v + (255 - v) * .18) if sum(back) < 380 else int(v * .9) for v in back))
        t = q.convert("RGBA"); t.putalpha(mask(n, r)); p = t.quantize(64 if n == SMALL else 128, Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE)
        c = p.getcolors(); used = sorted(i for _, i in c); place = np.zeros(256, np.uint8); place[used] = np.arange(len(used)); pal = np.frombuffer(p.palette.tobytes(), np.uint8).reshape(-1, 4)[used]
        out.append(bytes([n, len(used)]) + pal.tobytes() + zlib.compress(place[np.asarray(p)].tobytes(), 9))
    return out

def view(b):
    n, c = b[0], b[1]; pal = np.frombuffer(b[2:2 + 4 * c], np.uint8).reshape(-1, 4); return Image.fromarray(pal[np.frombuffer(zlib.decompress(b[2 + 4 * c:]), np.uint8)].reshape(n, n, 4), "RGBA")

if __name__ == "__main__":
    db = sqlite3.connect(f"file:{sys.argv[1]}?mode=ro", uri=True)
    st = db.execute("select country, piSid, frequency, shortName, logoId from Stations where type = 'FM'").fetchall()
    home = collections.defaultdict(collections.Counter)
    for c, pi, *_ in st:
        if pi > 0xfff and pi != 0xffff: home[c][pi >> 12] += 1
    pics = dict(db.execute("select logoId, stationLogo from StationLogos"))
    out = {plain(l) for l in (pathlib.Path(__file__).parent / "logos_out.txt").read_text().splitlines() if not l.startswith("#")} - {""}
    gone = {pics.get(r[4]) for r in st if plain(r[3]) in out}      # the picture, so under every number it has
    need = [n for n in sorted({r[4] for r in st}) if pics.get(n) and pics[n] not in gone]
    with multiprocessing.Pool() as pool: made = dict((n, t) for n, t in zip(need, pool.map(tile, [pics[n] for n in need], 32)) if t)
    # The same picture under two numbers is one.
    first, number, blobs = {}, {}, []
    for n, t in made.items():
        k = tuple(t)
        if k not in first: first[k] = len(blobs); blobs.append(t)
        number[n] = first[k]
    recs = set()
    for c, pi, f, name, logo in st:
        if logo not in number: continue
        pi = pi if 0 < pi < 0xffff else 0; f = f // 100 if f > 0 else 0; h = home[c].most_common(1)[0][0] if home[c] else 0
        recs.add(struct.pack(">HHBx8sH", pi, f, h, plain(name).encode("ascii", "replace"), number[logo]))
    recs = sorted(recs); head = 12 + 16 * len(recs) + 4 * (2 * len(blobs) + 1); at, table = head, []
    for t in blobs:
        for p in t: table.append(at); at += len(p)
    table.append(at)
    with open(sys.argv[2], "wb") as o:
        o.write(b"MRL1" + struct.pack(">II", len(recs), len(blobs)) + b"".join(recs) + struct.pack(f">{len(table)}I", *table))
        for t in blobs:
            for p in t: o.write(p)
    print(len(recs), "stations,", len(blobs), "logos,", at, "bytes")
    if len(sys.argv) > 3:
        lt = [number[r[4]] for r in st if r[0] in (17, 44) and r[4] in number][:60]; sh = Image.new("RGB", (12 * 122, (len(lt) + 11) // 12 * 122), (14, 15, 19))
        for i, n in enumerate(lt): p = view(blobs[n][1]); sh.paste(p, (i % 12 * 122 + 5, i // 12 * 122 + 5), p)
        sh.save(sys.argv[3])
