#!/usr/bin/env python3
"""Bakes src/font.h: letters (Roboto) and the icons (Material Symbols), both Apache 2.0.
   python3 bake_font.py Roboto-Regular.ttf Roboto-Bold.ttf MaterialSymbols.ttf"""
import sys
from fontTools.ttLib import TTFont
from PIL import Image, ImageDraw, ImageFont
W, H = 512, 1024
im = Image.new('L', (W, H)); d = ImageDraw.Draw(im); out = []; x = y = 1; row = 0
def put(font, ch, key):
    global x, y, row
    l, t, r, b = font.getbbox(ch, anchor='ls'); w, h = r - l + 2, b - t + 2
    if x + w > W: x, y, row = 1, y + row + 1, 0
    if y + h > H: sys.exit('atlas full')
    d.text((x - l + 1, y - t + 1), ch, font=font, fill=255, anchor='ls')
    out.append((key, x, y, w, h, l - 1, t - 1, font.getlength(ch))); x += w + 1; row = max(row, h)
reg, bold = ImageFont.truetype(sys.argv[1], 19), ImageFont.truetype(sys.argv[2], 34)
for f, base in ((reg, 0), (bold, 128)):
    for c in range(32, 127): put(f, chr(c), base + c)
# The big letters outside English: the menu's names come in the car's language (Latin and Cyrillic).
have = TTFont(sys.argv[2]).getBestCmap()
for c in [*range(160, 0x180), *range(0x218, 0x21C), *range(0x400, 0x460), 0x490, 0x491]:
    if c in have: put(bold, chr(c), 1000 + c)
# The icons, by their names in the font; scene.c counts them in this order (0xe32c: smartphone).
ICONS = 'directions_car call public 0xe32c navigation music_note radio graphic_eq info turn_left turn_right home landscape road eco airline_seat_recline_extra hdr_auto speed tune check palette flare view_list layers line_curve sync'.split()
names = {}
for code, name in TTFont(sys.argv[3]).getBestCmap().items(): names.setdefault(name, code)
sym = ImageFont.truetype(sys.argv[3], 46)
for i, n in enumerate(ICONS): put(sym, chr(int(n, 16) if n[:2] == '0x' else names[n]), 256 + i)
H = next(h for h in (256, 512, 1024) if h > y + row); im = im.crop((0, 0, W, H))
data = im.tobytes()
with open('src/font.h', 'w') as f:
    f.write('/* Made by tools/bake_font.py. Roboto and Material Symbols, Apache License 2.0. */\n')
    f.write(f'#define FONT_W {W}\n#define FONT_H {H}\ntypedef struct {{ short k, x, y, w, h, l, t; float adv; }} Glyph;\n')
    f.write('static const Glyph font_glyph[] = {\n' + ''.join('{%d,%d,%d,%d,%d,%d,%d,%.2ff},\n' % o for o in out) + '};\n')
    f.write('static const unsigned char font_px[FONT_W * FONT_H] = {\n')
    for i in range(0, len(data), 64): f.write(','.join(map(str, data[i:i + 64])) + ',\n')
    f.write('};\n')
