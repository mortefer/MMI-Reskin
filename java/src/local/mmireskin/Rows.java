package local.mmireskin;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;

/** Which icon a row of a menu gets: by the number of its text, which is the same in every language (tools/rows.py). */
final class Rows {
    private static int[] table = new int[0], says = new int[0];
    private static String[] names = new String[0];

    private Rows() {
    }

    static void load() throws Exception {
        File f = new File(Menu.DIR.concat("/rows.bin"));
        DataInputStream in = new DataInputStream(new FileInputStream(f));
        try {
            byte[] b = new byte[(int) f.length()];
            in.readFully(b);
            int[] t = list(b, 0), m = list(b, t.length + 1);
            int end = 4 * (t.length + m.length + 2);
            java.util.StringTokenizer all = new java.util.StringTokenizer(new String(b, end, b.length - end, "ISO-8859-1"));
            String[] a = new String[all.countTokens()];
            for (int i = 0; i < a.length; i++) {
                a[i] = all.nextToken();
            }
            names = a;
            says = m;
            table = t;
            Menu.log("inner screens: icons for rows, ".concat(String.valueOf(t.length)));
        } finally {
            in.close();
        }
    }

    private static int at(byte[] b, int i) {
        return (b[4 * i] & 255) << 24 | (b[4 * i + 1] & 255) << 16 | (b[4 * i + 2] & 255) << 8 | b[4 * i + 3] & 255;
    }

    private static int[] list(byte[] b, int from) {
        int n = from < b.length / 4 ? at(b, from) : 0;
        if (n < 1 || n > b.length / 4 - from - 1) {
            throw new IllegalStateException("not a list of rows");
        }
        int[] t = new int[n];
        for (int i = 0; i < n; i++) {
            t[i] = at(b, from + i + 1);
        }
        return t;
    }

    static String name(int icon) {
        return icon < names.length ? names[icon] : "";
    }

    /** The icon's place in the alphabet of icons; -1: none. */
    static int icon(int text) {
        return find(table, text);
    }

    /** What a message is about, one of Note's kinds; -1: its words do not say. */
    static int says(int text) {
        return find(says, text);
    }

    private static int find(int[] table, int text) {
        int a = 0, b = table.length - 1;
        while (a <= b) {
            int m = (a + b) / 2, t = table[m] >> 8;
            if (t == text) {
                return table[m] & 255;
            }
            if (t < text) {
                a = m + 1;
            } else {
                b = m - 1;
            }
        }
        return -1;
    }
}
