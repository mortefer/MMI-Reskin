#!/usr/bin/env python3
"""Draws what sound, phone and media have of their own: shades over the scenes behind them, round menu buttons, the knob.

The shades are for the time without our program: with it, it draws them itself (src/scene.c, dark_at: the same numbers).

  tools/skin_inner.py <folder of skin.py> <fonts folder> <the unit's lsd/images>

The scenes themselves are drawn in the unit (src/scene.c, BEHIND: the same numbers).
Numbers from 9997 on are ours (Screens.java puts them on the screens); every other one is Audi's, with Audi's size.
"""
import pathlib, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont
OUT, FONTS = (pathlib.Path(p) for p in sys.argv[1:3])
W, H, BG = 800, 431, np.array([5, 6, 9.])
ORANGE, GREEN = np.array([255, 150, 50.]), np.array([90, 220, 170.])
NAMES = dict(l.split() for l in (FONTS / "symbols/names.codepoints").read_text().splitlines())
Y, X = np.mgrid[0:H, 0:W] + .5

# A shade: how much of the scene is left, and what is added to it.
def clear(): return np.ones((H, W)), np.zeros((H, W, 3))
def toward(f, v): v = np.clip(v, 0, 1) + 0 * X; return f[0] * (1 - v), f[1] * (1 - v[..., None]) + BG * v[..., None]
def light(f, c, a): a = np.clip(a, 0, 1); return f[0] * (1 - .25 * a), f[1] * (1 - .25 * a[..., None]) + c * a[..., None]
def keep(n, f, high=H):
    r = np.random.default_rng(n).random((H, W)) - .5; a = np.clip(np.maximum(1 - f[0], f[1].max(2) / 255), 1 / 255 if high == H else 1e-9, 1); p = np.dstack([f[1] / a[..., None], a * 255 + r])
    Image.fromarray(np.uint8(np.clip(p, 0, 255) + .5), "RGBA").crop((4, 0, W, high)).save(OUT / f"{n}.png")

# ---- the round menus ----
RING = (400., 190., 350., 100.)                                    # Turning.java: the same
def orbit(s=1., x=X, y=Y):
    """How far from the ring, in dots, on a floor seen from above: thin behind, wide in front."""
    cx, cy, rx, ry = RING; u, v = (x - cx) / (rx * s), (y - cy) / (ry * s); r = np.hypot(u, v); g = np.hypot(u / (rx * s), v / (ry * s)) / np.maximum(r, 1e-6)
    return (r - 1) / np.maximum(g, 1e-9), .75 + .55 * np.clip((y - cy) / ry, -1, 1)
def ring_scene(n, c, dim):
    f = clear()
    f = toward(f, np.interp(Y, [0, 50, 100], [.80, .55, 0])); f = toward(f, np.interp(np.hypot((X - 400) / 400, (Y - 185) / 225), [.55, 1.05], [0, .75])); f = toward(f, dim + 0 * X)
    f = toward(f, np.interp(Y, [290, 350], [0, .95]))
    alone = clear()
    for s, a in ((1., .55), (.74, .13), (1.24, .10)):
        d, w = orbit(s); g = a * (.55 + .45 * w) * (np.clip(w + .5 - np.abs(d), 0, 1) + .22 * np.exp(-(np.abs(d) / 7) ** 1.2)); f = light(f, c, g); alone = light(alone, c, g)
    keep(n, f); keep(n + 43, alone, 340)                            # 10040 to 10042: the rings alone
# ---- round buttons ----
S, K, DISC = 112, 4, 40                                              # size of a picture, drawn larger, half a disc
def wave(d, cx, cy, w, h, turns, t, fill):
    x = np.linspace(-w / 2, w / 2, 160); y = -h / 2 * np.sin(x / w * 2 * np.pi * turns) * np.clip((w / 2 - np.abs(x)) / (w * .12), 0, 1) ** .5
    for a, b in zip(x, y): d.ellipse((cx + a - t / 2, cy + b - t / 2, cx + a + t / 2, cy + b + t / 2), fill=fill)
def symbol(d, name, cx, cy, size, fill, solid=0, weight=400):
    if name in ("low", "high"): return wave(d, cx, cy, size * .95, size * (.62 if name == "low" else .5), 1.5 if name == "low" else 4, size * .10, fill)
    f = ImageFont.truetype(str(FONTS / "symbols/MaterialSymbolsRounded.ttf"), round(size)); f.set_variation_by_axes([solid, 0, 24, weight]); d.text((cx, cy), chr(int(NAMES[name], 16)), font=f, fill=fill, anchor="mm")
def disc(name, state, c, size=46):
    n = S * K; m = n / 2; r = DISC * K; y, x = np.mgrid[0:n, 0:n] + .5; d = np.hypot(x - m, y - m) - r; a = np.clip(.5 - d, 0, 1); t = np.clip((y - (m - r)) / (2 * r), 0, 1)[..., None]
    if state == "on": body = c * .50 * (1 - t) + c * .26 * t + 6; line = c * .6 + 255 * .4; glow = .85 * np.exp(-(np.clip(d, 0, None) / (5.5 * K)) ** 1.15) * np.clip((12 * K - d) / (4 * K), 0, 1); ink = (255, 255, 255, 255)
    else: body = np.array([43, 48, 58.]) * (1 - t) + np.array([17, 20, 26.]) * t; line = np.array([92, 100, 114.]); glow = .5 * np.clip(1 - d / (6 * K), 0, 1) ** 2; ink = (236, 240, 246, 255)
    edge = np.clip(1.2 * K - np.abs(d + 1.2 * K / 2), 0, 1)[..., None]; rgb = body * (1 - edge) + line * edge; out = (d > 0)[..., None]; rgb = np.where(out & (glow > a)[..., None], c if state == "on" else 0, rgb)
    i = Image.fromarray(np.uint8(np.clip(np.dstack([rgb, np.maximum(a, glow)[..., None] * 255]), 0, 255)), "RGBA"); symbol(ImageDraw.Draw(i), name, m, m, size * K, ink, 1 if state == "on" else 0)
    i = i.resize((S, S), Image.BOX)
    if state == "off": i.putalpha(i.getchannel("A").point(lambda v: v * 38 // 100))
    return i
GREY = set(range(108000, 108021)) | set(range(38007, 38026)) | {38084, 38085} | set(range(28021, 28054)) | set(range(28236, 28256)) | set(range(28264, 28315)) - {28271, 28272, 28273, 28300, 28301, 28302, 28303, 28304, 28311, 28312}
def button(numbers, name, c, size=46):
    """numbers: as it is, not to be had, chosen. The first two are grey pictures at Audi's, mostly: the unit asks for the kind it knows."""
    for n, state in zip(numbers, ("as is", "off", "on")): i = disc(name, state, c, size); (i.convert("LA") if state != "on" and n in GREY else i).save(OUT / f"{n}.png")
SOUND = {(108000, 108001, 108002): "surround_sound", (108003, 108004, 108005): "speaker_group", (108006, 108007, 108008): "speaker", (108010, 108011, 108012): "low", (108013, 108014, 108015): "high",
         (108016, 108017, 108018): "open_with", (108019, 108020, 108021): "speed", (108055, 108056, 108057): "noise_aware"}
PHONE = {(38007, 38008, 38009): "mail", (38010, 38011, 38012): "car_repair", (38013, 38014, 38015): "history", (38016, 38017, 38018): "contacts", (38084, 38085, 38086): "contacts", (38019, 38020, 38021): "star",
         (38022, 38023, 38024): "dialpad", (38081, 38082, 38083): "support_agent", (38088, 38106, 38089): "phonelink_setup", (38090, 38107, 38091): "sync_alt"}
for n, s in SOUND.items(): button(n, s, ORANGE)
for n, s in PHONE.items(): button(n, s, GREEN)
def dot(n, w, h, x0, y0, r, c, reach=5.):
    y, x = np.mgrid[0:h * 6, 0:w * 6] / 6 + 1 / 12; d = np.hypot(x - x0, y - y0) - r; a = np.maximum(np.clip(.5 - d * 1.5, 0, 1), .6 * np.clip(1 - d / reach, 0, 1) ** 2); a = a.reshape(h, 6, w, 6).mean((1, 3))
    Image.fromarray(np.uint8(np.dstack([np.full((h, w, 3), c), a * 255]) + .5), "RGBA").save(OUT / f"{n}.png")
dot(9995 + 9, 14, 14, 7, 7, 2.6, (255, 176, 96))                    # 10004: a small dial's needle

ring_scene(9997, ORANGE, .34); ring_scene(9998, GREEN, .42); ring_scene(9999, ORANGE, .46)

# ---- the knob ----
def low(n, dim, left=0.):
    """Quiet, behind a knob or a text: dark in the middle, or towards the left."""
    f = toward(clear(), dim); f = toward(f, np.interp(Y, [0, 60, 110], [.9, .7, 0])); f = toward(f, np.interp(Y, [330, 425], [0, 1]))
    keep(n, toward(f, np.interp(X, [left, left + 260], [1, 0]) if left else .88 * np.exp(-((X - 401) ** 2 + (Y - 257) ** 2) / 170. ** 2)))
low(10000, .66); low(10001, .77, 350.)
def face(n, r=90, size=212):
    k = 3; y, x = np.mgrid[0:size * k, 0:size * k] / k + .5 / k; u, v = x - size / 2, y - size / 2; d = np.hypot(u, v); a = np.clip(r - d + .5, 0, 1); t = np.clip((v + r) / (2 * r), 0, 1)
    b = 58 - 38 * t + 5 * np.cos(2 * np.arctan2(v, u) - .9) * np.clip(d / r, 0, 1); inner = np.clip(r - 26 - d + .5, 0, 1); b = b * (1 - inner) + (20 + 14 * t) * inner       # a rim, and a hollow in it
    rim = np.clip(1.6 - np.abs(d - r + 1), 0, 1) * (.35 + .65 * (1 - t)); lip = np.clip(1.3 - np.abs(d - r + 26), 0, 1) * (.15 + .5 * t); b = b + 120 * rim + 70 * lip
    shade = .75 * np.exp(-(np.clip(np.hypot(u, v - 4) - r, 0, None) / 6) ** 1.3) * np.clip((size / 2 - d) / 4, 0, 1); rgb = np.stack([b * .93, b * .98, b * 1.10], 2) * a[..., None]
    p = np.dstack([rgb, np.maximum(a, shade) * 255]); p = p.reshape(size, k, size, k, 4).mean((1, 3)); Image.fromarray(np.uint8(np.clip(p, 0, 255)), "RGBA").save(OUT / f"{n}.png")
def hand(n, c):
    """Turned by the interface about the middle of the knob, which is 82 dots to the left of this picture."""
    k = 4; w, h = 40, 60; y, x = np.mgrid[0:h * k, 0:w * k] / k + .5 / k; px = np.clip(x, 15, 23); d = np.hypot(x - px, y - 30) - 2.6; a = np.clip(.5 - d * 2, 0, 1); g = .75 * np.exp(-(np.clip(d, 0, None) / 5) ** 1.1) * np.clip((16 - d) / 6, 0, 1) * np.clip(x / 3, 0, 1)
    p = np.dstack([c + (255 - c) * .55 * a[..., None], np.maximum(a, g) * 255]).reshape(h, k, w, k, 4).mean((1, 3)); Image.fromarray(np.uint8(p + .5), "RGBA").save(OUT / f"{n}.png")
face(10006); hand(10005, ORANGE)

# ---- quiet pictures behind lists ----
for n, dim, left in ((10002, .72, 320.), (10003, .60, 300.), (10007, .66, 300.), (10008, .66, 300.), (10009, .74, 260.), (10016, .66, 260.), (10010, .74, 320.)): low(n, dim, left)
for n, c in ((10011, (255, 74, 66)), (10012, (230, 235, 242)), (10013, (80, 160, 255)), (10014, (90, 220, 170)), (10015, (150, 188, 255))): hand(n, np.array(c, float))

# ---- small icons, in Audi's sizes and kinds (3rd argument: Audi's own pictures) ----
AUDI = {int(p.stem): p for p in pathlib.Path(sys.argv[3]).glob("HMI*High3D/*.png") if p.stem.isdigit()}
def put(n, i):
    """As the unit expects picture n: its size, and as many layers."""
    a = Image.open(AUDI[n]); assert i.size == a.size, (n, i.size, a.size); (i.getchannel("A") if a.mode == "L" else i.convert(a.mode)).save(OUT / f"{n}.png")
def glyph(w, h, name, fill=(255, 255, 255), small=None, solid=0, size=None, k=6):
    """A symbol, with another one or a number at its lower right corner."""
    i = Image.new("RGBA", (w * k, h * k), (*fill, 0)); d = ImageDraw.Draw(i); s = size or min(w, h) * (1.0 if min(w, h) < 40 else .86); f = lambda q: tuple((*fill, q)); cx, cy = w * k / 2, h * k / 2
    if small: cx -= .10 * s * k; cy -= .06 * s * k
    symbol(d, name, cx, cy, s * k, f(255), solid)
    if small:
        t = s * .52; x, y = min(cx / k + s * .40, w - t * .42), min(cy / k + s * .36, h - t * .42); r = t * .56; d.ellipse(((x - r) * k, (y - r) * k, (x + r) * k, (y + r) * k), fill=f(0))
        if small.isdigit(): d.text((x * k, y * k), small, font=ImageFont.truetype(str(FONTS / "roboto/Roboto-Bold.ttf"), round(t * 1.0 * k)), fill=f(255), anchor="mm")
        else: symbol(d, small, x * k, y * k, t * k, f(255), 1)
    a = np.asarray(i).reshape(h, k, w, k, 4)[..., 3].mean((1, 3)); return Image.fromarray(np.uint8(np.dstack([np.full((h, w, 3), fill), a]) + .5), "RGBA")
def faint(i, v=.34): i = i.copy(); i.putalpha(i.getchannel("A").point(lambda a: round(a * v))); return i
def icon(numbers, name, small=None, fill=(255, 255, 255), dim=(), **o):
    for n in numbers if isinstance(numbers, (tuple, list)) else (numbers,):
        if n in AUDI: put(n, glyph(*Image.open(AUDI[n]).size, name, fill, small, **o))
    for n in dim:
        if n in AUDI: put(n, faint(glyph(*Image.open(AUDI[n]).size, name, fill, small, **o)))
# where music comes from
def source(on, off, now, name, small=None): icon((on, now), name, small, dim=(off,))
source(8526, 8556, 8557, "library_music"); source(8517, 8565, 8566, "album", "movie"); source(8558, 8559, 8265, "sd_card"); source(8524, 8561, 8562, "sd_card", "1"); source(8525, 8563, 8564, "sd_card", "2"); icon(8534, "sd_card")
source(8877, 8887, 8888, "album"); icon(8533, "album"); source(8918, 8919, 8918, "usb"); source(8529, 8621, 8622, "cable"); source(8532, 8623, 8624, "smartphone"); source(8530, 8625, 8880, "settings_input_component"); source(8531, 8627, 8628, "bluetooth")
source(8881, 8898, 8899, "wifi"); source(9156, 9157, 9158, "cloud"); source(8527, 8629, 8630, "tv"); source(8528, 8631, 8528, "settings_input_component"); source(8567, 8568, 8569, "library_music")
for i in range(6): source(8518 + i, 8570 + 2 * i, 8571 + 2 * i, "album", str(i + 1)); source(8499 + i, 8609 + 2 * i, 8610 + 2 * i, "album", str(i + 1))
for i in range(4): source(8882 + i, 8889 + 2 * i, 8890 + 2 * i, "usb", str(i + 1))
icon((8553, 8555), "download_for_offline", dim=(8554,)); icon(8886, "graphic_eq", fill=(255, 150, 50))
icon(8535, "repeat_one"); icon(8536, "repeat", "folder"); icon(8538, "repeat", "description"); icon(8539, "shuffle"); icon(8952, "repeat", "1")
icon(28456, "repeat"); icon(28457, "arrow_right_alt"); icon(28458, "repeat_one"); icon(28459, "repeat", "folder"); icon(28460, "repeat", "description"); icon(28461, "repeat", "folder"); icon(28462, "repeat", "description"); icon(28463, "repeat", "1")
# what plays, and the music library's folders
icon(28050, "music_note"); icon(28051, "album"); icon(28217, "artist")
for on, off, name, small in ((28139, 28138, "folder", "queue_music"), (28141, 28140, "folder", "music_note"), (28143, 28142, "folder", None), (28145, 28144, "folder", "movie"), (28147, 28146, "folder", "image"), (28149, 28148, "folder", "chat"), (28151, 28150, "folder", "menu_book"),
                             (28153, 28152, "folder", "podcasts"), (28155, 28154, "folder", "done_all"), (28186, 28185, "folder", "album"), (28137, 28136, "drive_folder_upload", None)): icon(on, name, small, solid=1, dim=(off,))
for n, name, small in ((28098, "folder", "queue_music"), (28099, "folder", "music_note"), (28100, "folder", None), (28101, "folder", "movie"), (28102, "folder", "image"), (28103, "folder", "chat"), (28104, "folder", "menu_book"), (28105, "folder", "podcasts"), (28106, "folder", "done_all"), (28122, "folder", "album"), (28135, "drive_folder_upload", None)): icon(n, name, small, solid=1)
icon(28107, "queue_music"); icon(28108, "draft"); icon(28109, "music_note"); icon(28110, "movie"); icon(28111, "chat"); icon(28157, "queue_music", dim=(28156,)); icon(28158, "music_note"); icon(28159, "movie"); icon(28161, "chat")
for n, name in ((28123, "account_tree"), (28124, "artist"), (28125, "album"), (28126, "music_note"), (28127, "queue_music"), (28128, "movie"), (28129, "headphones"), (28130, "piano"), (28131, "podcasts"), (28133, "search"), (28134, "genres"), (28187, "lock"), (28202, "block")): icon(n, name)
# people, their numbers and calls
icon((8111, 8679), "contact_phone"); icon((8112, 8114), "directions_car", dim=(8191,)); icon((8113, 8681), "sim_card"); icon(8680, "directions_car")
CALL, HANDY, FAX = "call", "smartphone", "fax"
for n, name, small in ((8192, CALL, None), (8193, CALL, "home"), (8194, CALL, "work"), (8196, HANDY, "home"), (8197, HANDY, "work"), (8198, FAX, None), (8199, FAX, "home"), (8200, FAX, "work"), (8201, "home", None), (8202, "work", None)): icon(n, name, small, solid=1)
icon(8195, HANDY, size=24, solid=1)
BLUE, RED, LIME = (92, 170, 255), (255, 84, 84), (90, 220, 170)
icon((8215, 8932), "call_made", fill=BLUE, size=26); icon((8216, 8933), "call_missed", fill=RED, size=26); icon((8217, 8934), "call_received", fill=LIME, size=26)
icon((8261,), "call_end", solid=1, size=32); icon((8262,), "call", solid=1, size=25); icon((8264, 8266), "bluetooth")
# messages
icon(228000, "folder", solid=1); icon(228003, "mail", size=27); icon(228006, "check", size=26); icon(228009, "reply", size=27); icon(228012, "stacked_email"); icon(228015, "sms"); icon(228018, "arrow_forward", size=24); icon(228021, "cancel"); icon(228024, "mark_email_unread"); icon(228025, "attach_email"); icon(228026, "help")
icon(228027, "mark_email_read"); icon(228028, "sms"); icon(228029, "alternate_email"); icon(228034, "attach_file", size=25); icon(228058, "sms", "star"); icon(228059, "alternate_email", "star")
# menus
icon((8248, 8260, 8218), "chevron_right", size=26); icon(8206, "expand_more", size=24); icon(8117, "chevron_right", size=24); icon(8211, "check", size=24); icon(8170, "touch_app")
def tile(numbers, name):
    """The buttons of a ring Audi keeps for what plays or who calls: a pill of the size it had."""
    for n, state in zip(numbers, ("as is", "off", "on", "on", "on")):
        if n not in AUDI: continue
        w, h = Image.open(AUDI[n]).size; k = 6; r = min(h, w, 46) / 2 - 1; y, x = np.mgrid[0:h * k, 0:w * k] / k + .5 / k; d = np.hypot(np.maximum(np.abs(x - w / 2) - (w / 2 - 1 - r), 0), y - h / 2) - r; a = np.clip(.5 - d * 2, 0, 1); t = np.clip((y - h / 2 + r) / (2 * r), 0, 1)[..., None]; c = GREEN if n > 38000 or n < 9000 else ORANGE
        body = c * 1.08 * (1 - t) + c * .64 * t if state == "on" else np.array([43, 48, 58.]) * (1 - t) + np.array([17, 20, 26.]) * t; e = np.clip(1.6 - np.abs(d + .6) * 1.6, 0, 1)[..., None]; body = body * (1 - e) + (c * .3 + 178 if state == "on" else np.array([92, 100, 114.])) * e
        i = Image.fromarray(np.uint8(np.clip(np.dstack([body, a * 255]), 0, 255)), "RGBA"); symbol(ImageDraw.Draw(i), name, w * k / 2, h * k / 2, min(h, w) * .72 * k, (12, 14, 18, 255) if state == "on" else (236, 240, 246, 255), 1); i = i.resize((w, h), Image.BOX); put(n, faint(i, .4) if state == "off" else i)
for a, name in ((28021, "skip_previous"), (28026, "fast_rewind"), (28031, "pause"), (28036, "fast_forward"), (28041, "skip_next")): tile(range(a, a + 5), name)
tile((28046, 28047, 28048), "menu"); tile((28052, 28053, 28054), "info")
tile((8739, 8740, 8741), "call_end"); tile((38029, 38030, 38031), "pause"); tile((38032, 38033, 38034), "dialpad"); tile((38035, 38036, 38037), "menu"); tile((38042, 38043, 38044), "call"); tile((38052, 38053, 38054), "swap_calls"); tile((38055, 38056, 38057), "swap_calls"); tile((38058, 38059, 38060), "swap_calls"); tile((38061, 38062, 38063), "group_add")
# the music library's round menu
for a, name in ((28236, "queue_music"), (28239, "music_note"), (28244, "artist"), (28249, "album"), (28254, "art_track"), (28259, "account_tree"), (28264, "more_horiz"), (28269, "graphic_eq"), (28274, "search"), (28277, "more_horiz"), (28282, "genres"), (28287, "movie"), (28290, "podcasts"), (28295, "headphones"), (28313, "piano"), (28464, "queue_music"), (28467, "more_horiz")):
    for n, state in zip(range(a, a + 5), ("as is", "off", "on", "on", "on") if a in (28259, 28269) else ("as is", "off", "on")): i = disc(name, state, ORANGE); i.convert(Image.open(AUDI[n]).mode).save(OUT / f"{n}.png")

# ---- the card with more about a row, the play bar, a cover where there is none, the small knob ----
def card(r=13, shadow=29, size=50):
    """Audi puts it together from corners and stretched edges; its line is 29 dots inside, the rest is shadow."""
    k = 4; n = 2 * size + 60; m = (np.arange(n * k) + .5) / k; x, y = np.meshgrid(m, m); h = n / 2 - shadow
    def off(cy, more=0): return np.hypot(np.maximum(np.abs(x - n / 2) - (h - r), 0), np.maximum(np.abs(y - cy) - (h - r), 0)) - r - more
    d = off(n / 2); a = np.clip(.5 - d * 2, 0, 1); line = np.clip(1.5 - np.abs(d + .8) * 1.5, 0, 1); v = 26 * (1 - line) + 118 * line; s = .85 * np.exp(-(np.clip(d, 0, None) / 13) ** 1.4) * np.clip((shadow - 1 - d) / 8, 0, 1)
    p = np.dstack([v * a, np.maximum(a, s) * 255]).reshape(n, k, n, k, 2).mean((1, 3)); p[..., 0] = np.where(p[..., 1] > 0, p[..., 0], 0); i = Image.fromarray(np.uint8(np.clip(p, 0, 255) + .5), "LA"); e = n - size; c = n // 2
    for q, box in ((8868, (c, e, c + 1, n)), (8869, (0, e, size, n)), (8870, (e, e, n, n)), (8871, (c, c, c + 1, c + 1)), (8872, (0, c, size, c + 1)), (8873, (e, c, n, c + 1)), (8874, (c, 0, c + 1, size)), (8875, (0, 0, size, size)), (8876, (e, 0, n, size))): i.crop(box).save(OUT / f"{q}.png")
card()
def bar(left, middle, right, h, solid):
    k = 8
    for n, side in ((left, -1), (middle, 0), (right, 1)):
        w, hh = Image.open(AUDI[n]).size; y, x = np.mgrid[0:hh * k, 0:w * k] / k + .5 / k; u = (np.maximum(h / 2 - x, 0) if side < 0 else np.maximum(x - (w - h / 2), 0) if side else 0 * x); a = np.clip(.5 - (np.hypot(u, y - hh / 2) - h / 2) * 2, 0, 1) * solid
        Image.fromarray(np.uint8(a.reshape(hh, k, w, k).mean((1, 3)) * 255 + .5), "L").save(OUT / f"{n}.png")
bar(8184, 8185, 8186, 6, .26); bar(8187, 8188, 8189, 6, 1.)
def cover(n=190):
    y, x = np.mgrid[0:n, 0:n] / n; b = np.array([34, 38, 47.]) * (1 - y[..., None]) + np.array([14, 16, 21.]) * y[..., None] + ORANGE * (.16 * np.exp(-((x - .5) ** 2 + (y - .5) ** 2) / .06))[..., None]
    i = Image.fromarray(np.uint8(np.clip(b, 0, 255)), "RGB").convert("RGBA").resize((n * 4, n * 4)); symbol(ImageDraw.Draw(i), "music_note", n * 2, n * 2, 96 * 4, (255, 160, 66, 255), 1); put(28218, i.resize((n, n), Image.LANCZOS))
    f = 194; k = 4; y, x = np.mgrid[0:f * k, 0:f * k] / k + .5 / k; d = np.hypot(np.maximum(np.abs(x - f / 2) - (f / 2 - 14), 0), np.maximum(np.abs(y - f / 2) - (f / 2 - 14), 0)) - 13; line = np.clip(1.4 - np.abs(d + .8) * 1.4, 0, 1); out = np.clip(.5 + d * 2, 0, 1)
    p = np.dstack([line * 104 + (1 - line) * 6, np.maximum(line, out) * 255]).reshape(f, k, f, k, 2).mean((1, 3)); Image.fromarray(np.uint8(p + .5), "LA").save(OUT / "8988.png")     # round corners: what is outside them is as dark as the screen
cover()
def dial(n, w, h, a):
    k = 6; y, x = np.mgrid[0:h * k, 0:w * k] / k + .5 / k; d = np.hypot(x - w / 2, y - h / 2) - 11; t = np.clip((y - h / 2 + 11) / 22, 0, 1); e = np.clip(1.5 - np.abs(d + .8) * 1.5, 0, 1); v = (62 - 38 * t) * (1 - e) + 170 * e
    put(n, Image.fromarray(np.uint8(np.dstack([v, np.clip(.5 - d * 2, 0, 1) * a * 255]).reshape(h, k, w, k, 2).mean((1, 3)) + .5), "LA").convert("RGBA"))
for n, a in ((8249, 1.), (8250, .4), (8251, 1.)): dial(n, 29, 30, a)
for n, a in ((8252, 1.), (8253, .3)):
    y, x = np.mgrid[0:66, 0:54] / 6 + 1 / 12; Image.fromarray(np.uint8((np.clip(.5 - (np.hypot(x - 4.5, y - 5.5) - 2.4) * 2, 0, 1) * a).reshape(11, 6, 9, 6).mean((1, 3)) * 255 + .5), "L").save(OUT / f"{n}.png")

# ---- the bar with the clock: what stands left and right of the time ----
# Grey, without Audi's frames. Widths as Audi's on the right, where its places depend on them; the words on the left are as wide as they are.
LIT, DIM = .66, .27
def layer(w, h, k=8): i = Image.new("L", (w * k, h * k)); return i, ImageDraw.Draw(i), k
def flat(n, i, k, a=LIT): i.resize((i.width // k, i.height // k), Image.BOX).point(lambda v: round(v * a)).save(OUT / f"{n}.png")
def word(n, t, a=LIT, w=None, size=17, y=14.5, h=27, x=None, face="Bold"):
    f = ImageFont.truetype(str(FONTS / f"roboto/Roboto-{face}.ttf"), size * 8); i, d, k = layer(w or int(np.ceil(f.getlength(t) / 8)) + 2, h)
    d.text((i.width / 2 if x is None else x * k, y * k), t, font=f, fill=255, anchor="mm" if x is None else "lm"); flat(n, i, k, a)
for n, t, a in ((8803, "TMC", LIT), (8804, "TMC", DIM), (8805, "TMC PRO", LIT), (8806, "TMC PRO", DIM), (8990, "TPEG", LIT), (9115, "TPEG", DIM), (8989, "ONLINE", LIT), (8807, "TP", LIT), (8808, "TP", DIM)): word(n, t, a)
for n, t, w in ((8831, "SIM", 56), (8832, "PIN", 51), (8833, "PUK", 61)): word(n, t, w=w)
for n, t in ((9075, "2G"), (9076, "3G"), (9077, "4G"), (9152, "LTE")): word(n, t, w=16, size=11 if t != "LTE" else 9, y=19)
for n, t in ((8267, "AM"), (8268, "PM")): word(n, t, 1., w=23, size=12, y=13.5, h=19, x=4, face="Medium")      # the clock's colour comes on top
def sign(n, w, h, name, size=23, a=LIT, x=None):
    i, d, k = layer(w, h); symbol(d, name, (w / 2 if x is None else x) * k, h / 2 * k, size * k, 255, 1, 500); flat(n, i, k, a)
sign(8802, 21, 27, "volume_off", 22); sign(8839, 21, 27, "record_voice_over", 21); sign(8809, 25, 27, "lock", 19); sign(8819, 31, 27, "mail", 23); sign(8820, 36, 27, "unsubscribe", 23)
sign(8821, 17, 27, "phone_missed", 17); sign(8822, 15, 27, "bluetooth", 23); sign(8824, 21, 27, "bluetooth_connected", 23); sign(9095, 12, 27, "smartphone", 19); sign(9098, 12, 27, "smartphone", 19, DIM)
def strength(n, w, h, lit, left, off=False, kind="L"):
    """Five bars, as many of them lit as the network is strong."""
    i, d, k = layer(w, h)
    for b in range(5): x, t = left + b * 5.6, 22 - 4 - b * 3.4; d.rounded_rectangle((x * k, t * k, (x + 3.6) * k, 23 * k), 1.2 * k, fill=round(255 * (LIT if b < lit else DIM)))
    if off: d.line(((left - 2) * k, 5 * k, (left + 28) * k, 25 * k), fill=0, width=5 * k); d.line(((left - 2) * k, 5 * k, (left + 28) * k, 25 * k), fill=round(255 * LIT), width=round(1.8 * k))
    if kind == "L": return flat(n, i, k, 1.)
    d.rectangle(((left - 2) * k, 1 * k, (left + 11) * k, 13 * k), fill=0); symbol(d, "keyboard_return", (left + 4.5) * k, 7 * k, 15 * k, round(255 * LIT), 1, 600)
    a = i.resize((w, h), Image.BOX); p = Image.new("RGBA", (w, h), (255, 255, 255, 0)); p.putalpha(a); p.save(OUT / f"{n}.png")
for b in range(6): strength(9081 + b, 42, 28, b, 11); strength(8825 + b, 38, 28, b, 7); strength(9229 + b, 38, 28, b, 7, kind="RGBA")
strength(9080, 42, 28, 0, 11, True); strength(9099, 38, 28, 0, 7, True); strength(8834, 53, 27, 0, 12, True); strength(9235, 38, 28, 0, 7, True, "RGBA")
for n, w in ((9096, 56), (9097, 61)): Image.new("L", (w, 27)).save(OUT / f"{n}.png")       # the frames round telephone and data

# ---- drive select: the car's height ----
# Each as large as Audi's ground, 110 x 106 at 33, 75. 10050 the card, 10051 to 10055 how high it is, then where it goes: 10056 no arrow, 10061 up, 10066 down.
BLUE, HOLE, PAPER = (120, 170, 255, 255), (44, 49, 59, 255), (245, 247, 250, 255)
def height(n, draw):
    k = 8; i = Image.new("RGBA", (110 * k, 106 * k)); d = ImageDraw.Draw(i); draw(d, lambda *v: tuple(q * k for q in v), k)
    p = np.asarray(i, float).reshape(106, k, 110, k, 4); a = p[..., 3:] / 255; s = a.mean((1, 3)); c = (p[..., :3] * a).mean((1, 3)) / np.maximum(s, 1e-6)
    Image.fromarray(np.uint8(np.dstack([c, s * 255]) + .5), "RGBA").save(OUT / f"{n}.png")
def beam(d, at, k, n, **o): y = 75 - (n - 1) * 15; d.rounded_rectangle(at(47, y - 4, 86, y + 4), 4 * k, **o)
def tip(d, at, up, c): y, s = (9, -1) if up else (73, 1); d.polygon([at(18, y - s * 2.5), at(28, y - s * 2.5), at(23, y + s * 3)], fill=c)
def card(d, at, k):
    d.rounded_rectangle(at(.5, 1, 98.5, 89), 14 * k, fill=(16, 19, 25, 215), outline=(74, 80, 92, 255), width=round(1.25 * k)); c = (226, 230, 238, 255)
    turns = [(15 + 16 * (j % 2), 21 + j * 40 / 7) for j in range(8)]; d.line([at(*q) for q in turns], fill=c, width=round(2.2 * k), joint="curve")
    for x, y in turns: d.ellipse(at(x - 1.1, y - 1.1, x + 1.1, y + 1.1), fill=c)
    for y in (17, 65): d.rounded_rectangle(at(13, y - 1.2, 33, y + 1.2), 1.2 * k, fill=c)
    tip(d, at, True, (92, 98, 110, 255)); tip(d, at, False, (92, 98, 110, 255)); [beam(d, at, k, n, fill=HOLE) for n in range(1, 6)]
height(10050, card)
for n in range(1, 6):
    height(10050 + n, lambda d, at, k: [beam(d, at, k, m, fill=BLUE) for m in range(1, n + 1)])
    for first, up in ((10055, None), (10060, True), (10065, False)):        # on the way up the next step is not there yet, though the car tells it already
        height(first + n, lambda d, at, k: (beam(d, at, k, n, fill=HOLE if up else None, outline=PAPER, width=round(1.6 * k)), up is not None and tip(d, at, up, BLUE)))
print(len(list(OUT.glob("*.png"))), "pictures")
