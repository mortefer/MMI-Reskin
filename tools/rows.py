#!/usr/bin/env python3
"""Icons for the rows of Audi's menus, and the card for its messages.

  tools/rows.py <folder of skin.py> <fonts folder> <the unit's lang_data.zip>

A row knows its text by a number that is the same in every language: ten thousand times its area, then the place in the
area's text file. The English words behind the number choose the icon, by the rules below; rows.bin holds number and
icon only, never a word of Audi's. Rows.java reads it, Marks.java draws the icons, Note.java the card.

rows.bin: how many, then as many 4-byte numbers, the lowest first: text number * 256 + icon; the
same for messages: text number * 256 + place in KINDS; then the icons' names.
"""
import pathlib, re, struct, sys, zipfile
import numpy as np
from PIL import Image, ImageDraw, ImageFont
BG = np.array([5, 6, 9.]); COLOURS = [(255, 150, 50), (255, 74, 66), (80, 160, 255), (90, 220, 170), (150, 188, 255)]      # Marks.java: 1 to 5
AREAS = {"System": 0, "Tuner": 1, "Media": 2, "Phone": 3, "Navi": 4, "Info": 5, "Car": 6, "AddressBook": 7, "Tone": 10, "Settings": 11, "PictureNav": 12, "Bluetooth": 18, "Messaging": 22, "Online": 23, "TerminalMode": 24}
RULES = [(re.compile(a), b) for a, b in (       # the first that fits; words of the English text
    (r"^(ok|yes|accept|confirm|continue|agree|i agree|ja)\b(?!.*(download|copying))", "check"), (r"^(back|go back|return)\b", "arrow_back"), (r"^(no|cancel|decline|end|abort|exit|ignore|don.?t|do not|nein|abbrechen|beenden)\b|^stop$", "close"),
    (r"carplay|android auto|smartphone", "smartphone"), (r"language", "language"), (r"measurement units", "straighten"), (r"brightness", "brightness_6"), (r"contrast", "contrast"), (r"colou?r|tint", "palette"),
    (r"^(delete|clear|remove|discard)\b", "delete"), (r"factory settings|\b(reset|restore)\b", "restart_alt"), (r"speech|voice (guidance|control)|dictat", "record_voice_over"),
    (r"^(call|incoming|forward).*(busy|answer|unavailable|forward)|^if (busy|no answer|unavailable)|forward all|\w+ calls? forward|forward \w+ calls", "phone_forwarded"),
    (r"petrol|fuel|filling station|refuel|tankstelle", "local_gas_station"), (r"charging station|electric", "ev_station"), (r"wireless charging", "battery_charging_full"), (r"parking", "local_parking"), (r"restaurant|coffee", "restaurant"), (r"hotel", "hotel"), (r"hospital", "local_hospital"), (r"railway|airport", "train"),
    (r"\bupdate", "system_update_alt"), (r"\b(download|import|copy|load|fill)\b", "download"), (r"\b(retry|again|refresh)\b", "refresh"), (r"later|remind|wait(?!ing)\b|timer", "schedule"),
    (r"password|encrypt|\bpin\b|\bpuk\b|\block\b|safety level", "lock"), (r"licen[cs]e|version|software info|\binformation\b|\binfo\b|\babout\b|additional info", "info"), (r"switch off display", "bedtime"), (r"tablet", "tablet_android"), (r"headphone", "headphones"), (r"\brear seat", "airline_seat_recline_extra"),
    (r"time zone|\btime\b|clock|call waiting|\bdate\b", "schedule"), (r"ring ?tone|ringing", "notifications_active"), (r"volume|input level|announcement|microphone", "volume_up"), (r"sound settings|treble|bass|subwoofer|surround|\bbalance|\bfader|audiopilot", "equalizer"),
    (r"home address|^home$|\bhome\b(?!.*(country|screen))", "home"), (r"\bbusiness\b|\bwork\b|\boffice\b", "work"), (r"mailbox", "voicemail"), (r"text messages?|\bsms\b|\bmessages?\b", "sms"), (r"e-?mails?\b", "mail"), (r"attachment", "attach_file"), (r"\breply", "reply"), (r"^forward", "forward"), (r"template", "description"), (r"inbox", "inbox"), (r"outbox", "outbox"),
    (r"last (dest|number)|call list|\bcalls\b|redial|recent|dialled", "history"), (r"favou?rite|\balerts?\b", "star"), (r"contact|directory|phone book|visiting card|recipient", "contacts"),
    (r"hotspot|wi-?fi|wlan|wireless lan", "wifi"), (r"sim\b|\bsim card", "sim_card"), (r"usb", "usb"), (r"bluetooth|\bdevices?\b", "bluetooth"), (r"data usage|data counter|capacity", "data_usage"), (r"roaming|network|\bapn\b|provider|data (connection|module)|connection|online|audi connect", "cell_tower"), (r"\busers?\b|log ?in|profile|account|participants|composers", "account_circle"),
    (r"conference", "group_add"), (r"\bhold\b|swap", "pause"), (r"\bdial\b|numbers?\b|digits", "dialpad"), (r"\bcall\b|telephone|\bphone|caller id|hotline", "call"),
    (r"channel list|station list|station|frequency|\bfm\b|\bam\b|\bdab\b|radio|siriusxm|ensemble|scanning|\bband\b|regional|channel", "radio"),
    (r"stop route|cancel route", "cancel"), (r"(start|resume) route guidance|navigat", "navigation"), (r"traffic|congestion|hazard", "traffic"), (r"tour\b|detour", "tour"), (r"motorway|toll|vignette", "toll"), (r"ferr(y|ies)", "directions_boat"), (r"trailer|caravan", "rv_hookup"), (r"\bavoid|\bexclude|\bblock", "block"),
    (r"stopover", "add_location_alt"), (r"\b3d\b|preview", "view_in_ar"), (r"google earth|satellite|street view", "satellite_alt"), (r"intersection|junction|crossing", "alt_route"), (r"\broutes?\b", "route"), (r"\bmaps?\b|zoom", "map"), (r"compass|north", "explore"),
    (r"pictures?\b|photo|image|slide ?show", "image"), (r"address|\btowns?\b|\bcity|street|post ?code|country|centre$|destination|vicinity|coordinates|location|prefecture", "location_on"),
    (r"weather", "partly_cloudy_day"), (r"\bnews", "newspaper"), (r"\b(search|find)\b", "search"), (r"\bsort", "sort"), (r"filter|genre|category", "filter_list"), (r"shuffle|random", "shuffle"), (r"\brepeat", "repeat"), (r"podcast", "podcasts"), (r"sd card", "sd_card"), (r"\bcd\b|\bdiscs?\b", "album"),
    (r"\bdvd|video|movie|film|subtitle|\btv\b|\bav\b", "movie"), (r"jukebox|album|artist|\btracks?\b|\bsongs?\b|playlist|music|media|audio|ipod|melody", "music_note"),
    (r"\b(edit|change|rename|write|correct|move)\b", "edit"), (r"\b(send|transfer|transmit)\b", "send"), (r"synchroni[sz]e|\bsync\b", "sync"), (r"^(store|save|memory|stored)\b", "bookmark"), (r"^(add|new|create|insert)\b", "add"),
    (r"^(all|select|resume)\b", "checklist"), (r"\b(options?|list|more|programme)\b", "list"), (r"setting|configur|setup|mode\b|criteria", "settings"), (r"\b(show|hide|display|read)\b", "visibility"), (r"\bhelp\b|commands", "help"), (r"^(deactivate|switch off)\b", "stop"), (r"^(activate|switch on|start)\b", "play_arrow"), (r".", "label"))]
GLYPHS = sorted({b for _, b in RULES})
KINDS = ["info", "help", "delete", "warning", "hourglass_top", "smartphone", "mobile_off", "download"]         # Note.java: the same order
SAYS = [(re.compile(a, re.S), KINDS.index(b)) for a, b in (       # what a message is about, by its own words
    (r"smartphone interface.*not|not.*smartphone interface|no (mobile )?(phone|device).*connected", "mobile_off"), (r"carplay|android auto|smartphone|iphone", "smartphone"), (r"\?\W*$", "help"),
    (r"please wait|\.\.\.\W*$|in progress|is being|are being|initiali[sz]", "hourglass_top"), (r"error|fail|not possible|not available|unavailable|unable|cannot|can.t|could not|not been|not (yet )?(compatible|supported|valid|enough|recogni)|invalid|incorrect|faulty|malfunction|warning|caution|aborted|interrupted|defective|too (high|low)", "warning"))]
DISC, GLYPH, NOTE, SMALL, CARD = 10030, 10100, 10400, 10450, 10020
CARDS = [98 + 50 * i for i in range(5)] + [107 + 50 * i for i in range(4)]            # one to five lines and a title; two to five

def words(z, area):
    b = z.read(f"resources/HMI{area}MIBHigh3D/strings_en_GB.data"); n, = struct.unpack_from(">I", b); at = struct.unpack_from(f">{n}I", b, 4); size, = struct.unpack_from(">I", b, 4 + 4 * n); d = b[8 + 4 * n:8 + 4 * n + size]
    return [d[a:e].decode("utf-8", "replace") for a, e in zip(at, at[1:] + (size,))]
def choose(text):
    t = text.strip().lower(); return next((b for r, b in RULES if r.search(t)), None) if t and len(t) < 70 else None

def main():
    out, fonts, z = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2]), zipfile.ZipFile(sys.argv[3])
    names = dict(l.split() for l in (fonts / "symbols/names.codepoints").read_text().splitlines()); K = 6
    table = sorted((n * 10000 + i) * 256 + GLYPHS.index(c) for a, n in AREAS.items() for i, t in enumerate(words(z, a)) for c in [choose(t)] if c)
    said = sorted((n * 10000 + i) * 256 + k for a, n in AREAS.items() for i, t in enumerate(words(z, a)) for k in [next((k for r, k in SAYS if r.search(t.strip().lower())), None)] if k is not None and len(t) > 12)
    (out / "rows.bin").write_bytes(struct.pack(f">{len(table) + 1}I", len(table), *table) + struct.pack(f">{len(said) + 1}I", len(said), *said) + " ".join(GLYPHS).encode())
    def symbol(i, name, size, fill, solid=0, weight=500):
        f = ImageFont.truetype(str(fonts / "symbols/MaterialSymbolsRounded.ttf"), round(size)); f.set_variation_by_axes([solid, 0, 24, weight]); ImageDraw.Draw(i).text((i.width / 2, i.height / 2), chr(int(names[name], 16)), font=f, fill=fill, anchor="mm")
    def grid(w, h): y, x = np.mgrid[0:h * K, 0:w * K] / K + .5 / K; return x, y
    def keep(n, rgb, a):
        h, w = a.shape; p = np.dstack([np.broadcast_to(rgb, (h, w, 3)) * a[..., None], a * 255]).reshape(h // K, K, w // K, K, 4).mean((1, 3)); s = p[..., 3:] / 255; p[..., :3] = np.where(s > 0, p[..., :3] / np.maximum(s, 1e-6), 0)
        Image.fromarray(np.uint8(np.clip(p, 0, 255) + .5), "RGBA").save(out / f"{n}.png")
    x, y = grid(36, 36); d = np.hypot(x - 18, y - 18)
    for n, c in enumerate([(30, 33, 40)] + COLOURS): keep(DISC + n, np.array(c, float), np.clip((17 - d) * 2 + .5, 0, 1))
    for n, g in enumerate(GLYPHS):
        for k, fill in enumerate(((190, 197, 209, 255), (12, 14, 18, 255))):
            i = Image.new("RGBA", (36 * K, 36 * K), (*fill[:3], 0)); symbol(i, g, 22 * K, fill, k); keep(GLYPH + 2 * n + k, np.array(fill[:3], float), np.asarray(i)[..., 3] / 255.)
    for k, g in enumerate(KINDS):                       # a message's icon: large, on a dim disc of the area's colour with a soft light
        for first, z in ((NOTE, 132), (SMALL, 92)):
            x, y = grid(z, z); q = z / 132; d = (np.hypot(x - z / 2, y - z / 2) - 52 * q) / q; disc = np.clip(.5 - d * 2, 0, 1); glow = .30 * np.exp(-(np.clip(d, 0, None) / 7) ** 1.2) * np.clip((13 - d) / 5, 0, 1)
            i = Image.new("L", (z * K, z * K)); symbol(i, g, 66 * q * K, 255, 1); m = np.asarray(i)[..., None] / 255.
            for n, c in enumerate(COLOURS): c = np.array(c, float); keep(first + 5 * k + n, np.where(disc[..., None] > 0, (c * .22 + BG * .78) * (1 - m) + c * m, c), np.maximum(disc, glow))
    for n, h in enumerate(CARDS):
        w = 720; x, y = grid(w, h); r = 16; d = np.hypot(np.maximum(np.abs(x - w / 2) - (w / 2 - r), 0), np.maximum(np.abs(y - h / 2) - (h / 2 - r), 0)) - r; line = np.clip(1.4 - np.abs(d + .8) * 1.4, 0, 1)
        keep(CARD + n, np.array([18, 20, 25.]) * (1 - line[..., None]) + np.array([58, 63, 74.]) * line[..., None], np.clip(.5 - d * 2, 0, 1) * (.80 + .20 * line))
    print(len(table), "rows,", len(GLYPHS), "icons")
if __name__ == "__main__": main()
