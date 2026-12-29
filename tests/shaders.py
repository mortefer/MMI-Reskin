"""Writes every shader of src/scene.c to a file of its own: shaders.py <scene.c> <folder>"""
import re, sys
src = open(sys.argv[1]).read()
prec = ''.join(re.findall(r'"((?:[^"\\]|\\.)*)"', re.search(r'#define PREC (.*)', src)[1]))
# A shared piece, written in as the C compiler does.
light = re.search(r'#define LIGHT ((?:.*\\\n)*.*)', src)
if light: src = src.replace('" LIGHT "', '" ' + light[1].replace('\\\n', '') + ' "')
n = 0
for name, body in re.findall(r'static const char \*((?:VS|FS)_\w+) = (.*?;)\n(?=static|/\*|typedef)', src, re.S):
    text = (prec if body.lstrip().startswith('PREC') else '') + ''.join(re.findall(r'"((?:[^"\\]|\\.)*)"', body))
    open('%s/%s.%s' % (sys.argv[2], name, 'vert' if name[0] == 'V' else 'frag'), 'w').write(text.replace('\\n', '\n'))
    n += 1
want = len(re.findall(r'static const char \*(?:VS|FS)_', src))
if n != want or not n: sys.exit('found %d of %d shaders' % (n, want))
