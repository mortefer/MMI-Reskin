#!/usr/bin/env python3
"""Does the program find every library in the unit? No unit needed, only its files:
     tests/libs.py <folder with the unit's files> [run.sh] [mmi3d]
Follows what the program and the unit's libraries load at the start (NEEDED), looks up every
function they use, and every library they name inside, for those loaded later by name. One that the
unit has but run.sh's LD_LIBRARY_PATH does not lead to is an error (libcgdrv.so in 0.3)."""
import os, re, struct, sys
root = sys.argv[1]; here = os.path.dirname(os.path.abspath(__file__)) + '/../'
run = sys.argv[2] if len(sys.argv) > 2 else here + 'card/MmiReskin/unit/run.sh'
prog = sys.argv[3] if len(sys.argv) > 3 else here + 'out/unit/mmi3d'
path = re.search(r'^\s*LD_LIBRARY_PATH=([^;\s]+)', open(run).read(), re.M)[1].split(':')
MOUNTS = ['', '/mnt/app']                       # /eso, /root, /armle: from the start image or from the app partition

def real(p, depth=0):
    for m in MOUNTS:
        f = root + m + p
        if not os.path.isfile(f): continue
        d = open(f, 'rb').read()
        if d[:4] == b'\x7fELF': return f, d
        if len(d) < 200 and depth < 5:          # a link, kept as a file with the target in it
            r = real(os.path.normpath(os.path.join(os.path.dirname(p), d.decode('latin1').strip('\0\n'))), depth + 1)
            if r: return r
def find(name):
    for d in path + ['/proc/boot']:
        r = real(d + '/' + name)
        if r: return d + '/' + name, r[1]
class Elf:
    def __init__(s, d):
        ph, = struct.unpack_from('<I', d, 28); n, = struct.unpack_from('<H', d, 44); seg = [struct.unpack_from('<8I', d, ph + i * 32) for i in range(n)]
        def off(v):
            for t, o, va, _, fs, *_r in seg:
                if t == 1 and va <= v < va + fs: return o + v - va
        dyn = next(x for x in seg if x[0] == 2); tag = {}; need = []; o = dyn[1]
        while True:
            t, v = struct.unpack_from('<iI', d, o); o += 8
            if not t: break
            if t == 1: need.append(v)
            tag[t] = v
        st = off(tag[5]); name = lambda i: d[st + i:d.index(b'\0', st + i)].decode('latin1')
        s.need = [name(v) for v in need]; s.defs = set(); s.uses = set()
        for i in range(struct.unpack_from('<I', d, off(tag[4]) + 4)[0]):
            a, v, z, info, other, sh = struct.unpack_from('<IIIBBH', d, off(tag[6]) + i * 16)
            if a and sh: s.defs.add(name(a))
            elif a and info >> 4 == 1: s.uses.add(name(a))
        s.names = set(x.decode() for x in re.findall(rb'(?<![\w/.])(?:%s)?(lib[A-Za-z0-9_+-]+\.so(?:\.\d+)*)(?=[\0"\' ])', d))

have = {}
for dp, _, fs in os.walk(root):
    for f in fs:
        if '.so' in f: have.setdefault(f, dp[len(root):] + '/' + f)
bad = 0; seen = {}; todo = [('mmi3d', Elf(open(prog, 'rb').read()), 'the program')]
def load(name, by, late):
    global bad
    if name in seen: return
    r = find(name)
    if r: seen[name] = Elf(r[1]); todo.append((name, seen[name], by)); print('ok    %-24s %-34s %s %s' % (name, r[0], 'loaded later by' if late else 'needed by', by)); return
    if late and name not in have: return            # named, but the unit does not have it at all
    seen[name] = None; bad += 1; print('FAIL  %-24s not found, needed by %s%s' % (name, by, '; the unit has it as ' + have[name] if name in have else ''))
elfs = []
while todo:
    n, e, by = todo.pop(0); elfs.append((n, e))
    for x in e.need: load(x, n, 0)
    for x in sorted(e.names - set(e.need) - {n}): load(x, n, 1)
defs = set().union(*[e.defs for _, e in elfs])
for n, e in elfs:
    miss = sorted(e.uses - defs)
    if miss: bad += 1; print('FAIL  %s uses what nobody has: %s' % (n, ' '.join(miss[:12])))
print('%d libraries, failures %d' % (len(elfs) - 1, bad)); sys.exit(bad != 0)
