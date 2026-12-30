package local.mmireskin;

import de.audi.atip.hmi.model.ObjectListCell;
import de.audi.atip.hmi.modelaccess.ListModelGUI;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.util.Hashtable;
import java.util.zip.Inflater;
import org.dsi.ifc.radio.Station;

/** The stations' logos: one file made by tools/logos.py (its layout is described there). */
final class Logos {
    private static final String FILE = "/logos.bin";
    private static final int RECORD = 16, STATIONS = 10054, OBJECT = 12;       /* the radio's FM list, and its column with the station */
    private static byte[] head;
    private static int stations, logos, turn;
    private static final Hashtable known = new Hashtable();
    private static boolean said;

    private Logos() {
    }

    static void load() throws Exception {
        RandomAccessFile f = new RandomAccessFile(Menu.DIR.concat(FILE), "r");
        try {
            byte[] b = new byte[12];
            f.readFully(b);
            stations = number(b, 4);
            logos = number(b, 8);
            if (number(b, 0) != 0x4d524c31 || stations < 1 || stations > 20000 || logos < 1 || logos > 20000) {
                throw new IllegalStateException("not our file");
            }
            byte[] all = new byte[stations * RECORD + (2 * logos + 1) * 4];
            f.readFully(all);
            if (number(all, all.length - 4) != f.length()) {
                throw new IllegalStateException("the file is not whole");
            }
            head = all;
        } finally {
            f.close();
        }
        Menu.log("inner screens: station logos, ".concat(String.valueOf(logos)));
    }

    /** The logo's number, or -1. Never a guess: two that fit equally well are none. */
    static int find(int pi, long khz, String name) {
        if (head == null) {
            return -1;
        }
        String n = plain(name), key = n.concat("/").concat(String.valueOf(pi)).concat("/").concat(String.valueOf(khz));
        Integer was = (Integer) known.get(key);
        if (was == null) {
            if (known.size() > 500) {
                known.clear();          /* names that change with every song */
            }
            was = new Integer(search(pi > 0 && pi < 0xffff ? pi : 0, (int) (khz / 100), n));
            known.put(key, was);
        }
        return was.intValue();
    }

    private static int search(int pi, int f, String n) {
        byte[] want = new byte[8];
        for (int i = 0; i < n.length(); i++) {
            want[i] = (byte) n.charAt(i);
        }
        /* code, name and frequency; code and name; code and frequency; frequency and name where one of the codes is not known;
           the name within the same country's codes: another transmitter of the same station */
        int[] hit = {-1, -1, -1, -1, -1};
        for (int i = 0, p = 0; i < stations; i++, p += RECORD) {
            int code = two(p);
            boolean same = pi != 0 && code == pi, there = two(p + 2) == f && f != 0, named = false;
            if (same || there || pi != 0 && head[p + 4] == pi >> 12) {
                named = n.length() > 1;
                for (int k = 0; named && k < 8; k++) {
                    named = head[p + 6 + k] == want[k];
                }
            }
            int rule = same && named ? there ? 0 : 1 : same && there ? 2 : !named ? -1 : (code == 0 || pi == 0) && there ? 3 : pi != 0 && n.length() > 2 && head[p + 4] == pi >> 12 ? 4 : -1;
            if (rule >= 0) {
                int logo = two(p + 14);
                hit[rule] = hit[rule] == -1 || hit[rule] == logo ? logo : -2;
            }
        }
        for (int i = 0; i < hit.length; i++) {
            if (hit[i] != -1) {
                return hit[i] < logos ? Math.max(hit[i], -1) : -1;
            }
        }
        return -1;
    }

    /** Letters and digits, 8 at most, as in the file. */
    private static String plain(String s) {
        StringBuffer b = new StringBuffer(8);
        s = s == null ? "" : s.toUpperCase();
        for (int i = 0; i < s.length() && b.length() < 8; i++) {
            char c = s.charAt(i);
            if (Character.isLetterOrDigit(c)) {
                b.append(c < 128 ? c : '?');
            }
        }
        return b.toString();
    }

    /**
     * The logo as a picture file the unit can read. Its library takes a file only (the way from memory loses the
     * picture on the way), and none of Audi's own pictures has a table of colours: so a plain one, in the memory folder.
     */
    static String picture(int logo, boolean large) throws Exception {
        int p = stations * RECORD + (2 * logo + (large ? 1 : 0)) * 4, from = number(head, p), size = number(head, p + 4) - from;
        if (from < 0 || size < 10 || size > 200000) {
            throw new IllegalStateException("logo ".concat(String.valueOf(logo)));
        }
        byte[] b = new byte[size];
        RandomAccessFile f = new RandomAccessFile(Menu.DIR.concat(FILE), "r");
        try {
            f.seek(from);
            f.readFully(b);
        } finally {
            f.close();
        }
        int n = b[0] & 255, colours = b[1] & 255;
        byte[] dots = new byte[n * n];
        Inflater z = new Inflater();
        z.setInput(b, 2 + 4 * colours, size - 2 - 4 * colours);
        int got = z.inflate(dots);
        z.end();
        if (got != dots.length) {
            throw new IllegalStateException("a damaged logo");
        }
        /* one of a few names in turn: the one before may still be in use */
        turn = (turn + 1) % 12;
        String name = Menu.TMP.concat(".logo").concat(String.valueOf(turn)).concat(".png");
        FileOutputStream o = new FileOutputStream(name);
        try {
            o.write(plainPicture(n, b, dots));
        } finally {
            o.close();
        }
        return name;
    }

    /** RGBA, nothing packed. */
    private static byte[] plainPicture(int n, byte[] colours, byte[] dots) {
        int row = 1 + 4 * n, raw = row * n, data = 2 + 5 + raw + 4;         /* below 65536: one block */
        byte[] b = new byte[8 + 25 + 12 + data + 12];
        int[] table = new int[256];
        for (int i = 0; i < 256; i++) {
            int c = i;
            for (int k = 0; k < 8; k++) {
                c = (c & 1) != 0 ? c >>> 1 ^ 0xedb88320 : c >>> 1;
            }
            table[i] = c;
        }
        put(b, 0, 0x89504e47);
        put(b, 4, 0x0d0a1a0a);
        put(b, 8, 13);
        put(b, 12, 0x49484452);
        put(b, 16, n);
        put(b, 20, n);
        b[24] = 8;
        b[25] = 6;
        check(b, 12, 17, table);
        put(b, 33, data);
        put(b, 37, 0x49444154);
        b[41] = 0x78;
        b[42] = 1;
        b[43] = 1;
        b[44] = (byte) raw;
        b[45] = (byte) (raw >> 8);
        b[46] = (byte) ~raw;
        b[47] = (byte) (~raw >> 8);
        int p = 48, one = 1, two = 0;
        for (int i = 0; i < dots.length; i++) {
            if (i % n == 0) {
                p++;
                two = (two + one) % 65521;
            }
            int c = 2 + 4 * (dots[i] & 255);
            for (int k = 0; k < 4; k++) {
                b[p] = colours[c + k];
                one = (one + (b[p++] & 255)) % 65521;
                two = (two + one) % 65521;
            }
        }
        put(b, p, two << 16 | one);
        check(b, 37, data + 4, table);
        put(b, p + 12, 0x49454e44);
        check(b, p + 12, 4, table);
        return b;
    }

    private static void check(byte[] b, int from, int size, int[] table) {
        int c = -1;
        for (int i = from; i < from + size; i++) {
            c = table[(c ^ b[i]) & 255] ^ c >>> 8;
        }
        put(b, from + size, ~c);
    }

    private static void put(byte[] b, int p, int v) {
        b[p] = (byte) (v >> 24);
        b[p + 1] = (byte) (v >> 16);
        b[p + 2] = (byte) (v >> 8);
        b[p + 3] = (byte) v;
    }

    /* ---------- the radio's own list, only read ---------- */

    static int at(int khz) {
        try {
            ListModelGUI m = list();
            for (int i = 0; i < m.getLength(); i++) {
                Station s = station(m, i);
                if (s != null && s.frequency == khz) {
                    return find(s.pi, s.frequency, s.name);
                }
            }
        } catch (Throwable e) {
            say(e);
        }
        return -1;
    }

    /** The station that plays: the marked one, unless the screen has another one's name already. */
    static int playing(String shown) {
        try {
            Station p = null;
            ListModelGUI l = list();
            int sel = l.getSelected();
            if (sel >= 0 && sel < l.getLength()) {
                p = station(l, sel);
            }
            /* Asked at every drawing of the screen: the search through the list only when something has changed, or now and then. */
            if (p != null && p == lastOne && p.pi == lastPi && p.frequency == lastAt && shown != null && shown.equals(lastText) && ++lastAsked < 50) {
                return lastLogo;
            }
            lastLogo = search(shown);
            lastOne = p;
            lastPi = p == null ? 0 : p.pi;
            lastAt = p == null ? 0 : p.frequency;
            lastText = shown;
            lastAsked = 0;
            return lastLogo;
        } catch (Throwable e) {
            say(e);
        }
        return -1;
    }

    private static Station lastOne;
    private static int lastPi, lastLogo, lastAsked;
    private static long lastAt;
    private static String lastText;

    private static int search(String shown) {
        try {
            ListModelGUI m = list();
            int on = m.getSelected();
            Station s = on >= 0 && on < m.getLength() ? station(m, on) : null;
            String n = plain(shown);
            if (n.length() > 0 && (s == null || !n.equals(plain(s.name)))) {
                for (int i = 0; i < m.getLength(); i++) {
                    Station x = station(m, i);
                    if (x != null && n.equals(plain(x.name))) {
                        s = x;
                        break;
                    }
                }
            }
            return s == null ? -1 : find(s.pi, s.frequency, s.name);
        } catch (Throwable e) {
            say(e);
        }
        return -1;
    }

    private static java.lang.reflect.Method model;

    private static ListModelGUI list() throws Exception {
        if (model == null) {
            model = Class.forName("de.audi.tghu.tuner.hmi.mibhigh3d.TunerScreenFactory").getMethod("getModel", new Class[] {Integer.TYPE, Integer.TYPE});
        }
        return (ListModelGUI) model.invoke(null, new Object[] {new Integer(STATIONS), new Integer(0)});
    }

    private static Station station(ListModelGUI m, int row) {
        Object c = m.getCell(row, OBJECT), s = c instanceof ObjectListCell ? ((ObjectListCell) c).value : null;
        return s instanceof Station ? (Station) s : null;
    }

    private static void say(Throwable e) {
        if (!said) {
            said = true;
            Menu.log("inner screens: which station plays", e);
        }
    }

    private static int number(byte[] b, int p) {
        return (b[p] & 255) << 24 | (b[p + 1] & 255) << 16 | (b[p + 2] & 255) << 8 | b[p + 3] & 255;
    }

    private static int two(int p) {
        return (head[p] & 255) << 8 | head[p + 1] & 255;
    }
}
