#!/usr/bin/env python3
"""Makes the card package from card/ and out/unit/: out/sdcard/ and a zip.

metainfo2.txt: the MIB2 Toolbox's signed header (MIT, thirdparty/), then a
second [common] section that names the final script, as in the "Add SSH key"
package. No Swdlautorun.txt: the update starts from the menu only.
"""
import hashlib, pathlib, shutil, sys, zipfile
R = pathlib.Path(__file__).resolve().parent.parent
CARD = R / "out/sdcard"; PKG = CARD / "MmiReskin"
sha1 = lambda p: hashlib.sha1(p.read_bytes()).hexdigest()

shutil.rmtree(CARD, ignore_errors=True)
shutil.copytree(R / "card", CARD, ignore=shutil.ignore_patterns(".DS_Store", "._*"))
for f in ("mmi3d", "libflush.so"): shutil.copy(R / "out/unit" / f, PKG / "unit" / f)
shutil.copy(R / "out/MmiReskin.jar", PKG / "unit/MmiReskin.jar")
look = sorted((R / "out/skin").iterdir())
if len(look) != 825: sys.exit(f"out/skin: 821 pictures, 2 fonts, the logos and the rows' icons expected, {len(look)} files found")
if "all" in sys.argv[1:]:       # the backgrounds of every other car too (tools/cars.sh)
    cars = sorted((R / "out/cars").glob("*_*.png")); look += cars
    if len(cars) != 104: sys.exit(f"out/cars: 13 pictures of 8 cars expected, {len(cars)} found")
for p in look: shutil.copy(p, PKG / "unit" / p.name)
shutil.copy(R / "thirdparty/roboto/LICENSE", PKG / "font-license.txt")
for p in CARD.rglob("*"):
    if p.suffix in (".sh", ".esd", ".txt"):
        d = p.read_bytes()
        if b"\r" in d or any(c > 127 for c in d): sys.exit(f"{p}: must be LF and ASCII")
unit = sorted(p for p in (PKG / "unit").iterdir())
(PKG / "unit/files.lst").write_text("".join(f"{p.name} {p.stat().st_size}\n" for p in unit))
fin = PKG / "final"; scripts = sorted(fin.glob("*.sh")); hashes = fin / "hashes.txt"; esd = PKG / "GEM/mmi-reskin.esd"
hashes.write_text("".join(f'FileName = "{p.name}"\nFileSize = "{p.stat().st_size}"\nCheckSum = "{sha1(p)}"\n\n' for p in scripts))
body = f'''[common]
skipSaveTrainName = "true"
vendor = "MQB.Coding"
skipCheckSignatureAndVariant = "true"
region = "Europe"
region2 = "RoW"
region3 = "USA"
region4 = "Japan"
region5 = "China"
region6 = "Taiwan"
region7 = "Korea"
variant = "FM?-*-*-*-*"
release = "MMI-Reskin"
skipMetaCRC = "true"
skipFileCopyCrc = "true"
skipCheckVariant = "true"
skipCheckRegion = "true"
FinalScript = "./MmiReskin/final/finalScript.sh"
FinalScriptChecksum = "{sha1(fin / 'finalScript.sh')}"
FinalScriptMaxTime = "60"
FinalScriptName = "Final Script"

[MmiReskin\\final\\Dir]
FileSize = "{sum(p.stat().st_size for p in scripts + [hashes])}"
CheckSum = "{sha1(hashes).upper()}"

[MmiReskin]
VendorInfo = "MQB.Coding"
DeviceDescription = "MMI-Reskin"
DownloadGroup = "MmiReskin"

[MmiReskin\\GEM\\0\\default\\File]
checkUpdate = "true"
CheckSumSize = "524288"
CheckSum = "{sha1(esd)}"
FileSize = "{esd.stat().st_size}"
Version = "1"
Source = "../../mmi-reskin.esd"
Destination = "/net/mmx/mnt/app/eso/hmi/engdefs/mmi-reskin.esd"
DisplayName = "MMI-Reskin"
DeleteDestinationDirBeforeCopy = "false"
UpdateOnlyExisting = "false"
'''
(CARD / "metainfo2.txt").write_bytes((R / "thirdparty/metainfo2_signed_header.bin").read_bytes() + body.replace("\n", "\r\n").encode("ascii"))
ver = (R / "card/MmiReskin/unit/version.txt").read_text().split()[0]
out = R / f"out/MMI-Reskin-3D-test-{ver}-K3663.zip"
for o in (R / "out").glob("*.zip"): o.unlink()
with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
    for p in sorted(CARD.rglob("*")):
        if p.is_file(): z.write(p, p.relative_to(CARD))
print(out, out.stat().st_size)
