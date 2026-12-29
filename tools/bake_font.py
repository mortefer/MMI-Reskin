#!/usr/bin/env python3
"""Bakes src/font.h: letters (Roboto) and the car icon (Material Symbols), both Apache 2.0.
   python3 bake_font.py Roboto-Regular.ttf Roboto-Bold.ttf MaterialSymbols.ttf"""
import sys
from PIL import Image, ImageDraw, ImageFont
W, H = 512, 512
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
put(ImageFont.truetype(sys.argv[3], 46), chr(0xe531), 256)  # directions_car
data = im.tobytes()
with open('src/font.h', 'w') as f:
    f.write('/* Made by tools/bake_font.py. Roboto and Material Symbols, Apache License 2.0. */\n')
    f.write(f'#define FONT_W {W}\n#define FONT_H {H}\ntypedef struct {{ short k, x, y, w, h, l, t; float adv; }} Glyph;\n')
    f.write('static const Glyph font_glyph[] = {\n' + ''.join('{%d,%d,%d,%d,%d,%d,%d,%.2ff},\n' % o for o in out) + '};\n')
    f.write('static const unsigned char font_px[FONT_W * FONT_H] = {\n')
    for i in range(0, len(data), 64): f.write(','.join(map(str, data[i:i + 64])) + ',\n')
    f.write('};\n')
