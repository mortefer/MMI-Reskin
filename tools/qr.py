#!/usr/bin/env python3
"""Makes src/qr.h, the square code on "My car" that leads to the free original:  tools/qr.py > src/qr.h      (needs segno)"""
import segno
URL = "https://github.com/mortefer/MMI-Reskin"
m = [list(r) for r in segno.make(URL, error="m", micro=False, boost_error=False).matrix]
print(f"/* {URL}, made by tools/qr.py */\n#define QR {len(m)}\nstatic const char *const QR_ROW[QR] = {{")
print(",\n".join('"' + "".join("#" if v else " " for v in r) + '"' for r in m) + "\n};")
