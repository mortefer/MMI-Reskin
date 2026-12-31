import de.audi.atip.hmi.model.*;
import de.audi.atip.hmi.modelaccess.*;
import de.audi.tghu.hmi.view.*;
import de.audi.tghu.hmi.view.d4.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.*;
import java.util.*;

/**
 * Sound, phone and media: whole screens, put together by Audi's own code, with Audi's look and then with ours.
 *   InnerCheck <the unit's images folder> <Audi's fonts> <our skin folder> <out> [folder with pictures of the real screens]
 * Names and numbers in here are made up.
 */
public final class InnerCheck {
    static String out, real; static final Map<String, Object> made = new HashMap<>();
    static Field f(Class<?> c, String n) throws Exception { return SkinCheck.f(c, n); }

    static ScreenWidget make(String area, String screen) throws Exception {
        String at = "de.audi.tghu." + area.toLowerCase() + ".hmi.mibhigh3d." + area + "Screen"; Class<?> k = Class.forName(at + "Factory"); Object o = SkinCheck.made(k); f(k, "hmiService").set(null, AbstractWidget.hmiService);
        for (int i = 1; i < 40; i++) { Method m; try { m = Class.forName(at + "Bag" + i).getDeclaredMethod(screen, k, int.class); } catch (NoSuchMethodException e) { continue; } m.setAccessible(true); ScreenWidget s = (ScreenWidget) m.invoke(null, o, 0); lift(s); s.setScreenFactory(SkinCheck.blank(SkinCheck.Texts.class)); if (screen.equals(System.getProperty("tree"))) tree(s, ""); prune(s); return s; }
        throw new IllegalStateException("no screen " + screen); }
    /** The disc player keeps its cover in a small window of its own, at the same place on the screen: here it is on the screen itself. */
    @SuppressWarnings("unchecked") static void lift(ScreenWidget s) throws Exception { AbstractWidget w = find(s, "playingIconPPContainer"); if (w != null) { List<Object> c = new ArrayList<>(w.getChildren()); w.getChildren().clear(); for (Object x : c) { ((List<Object>) s.getChildren()).add(x); f(AbstractWidget.class, "parent").set(x, s); } } }
    /** Pop-ups and turning wheels need the unit's clock, and are not on these screens anyway. */
    static void prune(AbstractWidget w) { if (w.getChildren() == null) return; w.getChildren().removeIf(x -> x.getClass().getSimpleName().startsWith("PartialPopup") || x.getClass().getSimpleName().equals("DecoratorWidgetAnimated") || x.getClass().getSimpleName().startsWith("FastScroll") || x.getClass().getSimpleName().startsWith("TouchPad")); for (Object x : w.getChildren()) prune((AbstractWidget) x); }
    static void says(String... t) { SkinCheck.SAYS.clear(); for (int i = 0; i < t.length; i += 2) SkinCheck.SAYS.put(t[i], t[i + 1]); }
    static AbstractWidget find(AbstractWidget w, String n) { return SkinCheck.find(w, n); }
    static void hide(ScreenWidget s, String... n) { for (String x : n) { AbstractWidget w = find(s, x); if (w != null) w.setVisible(false); } }
    static void seen(ScreenWidget s, String... n) { for (String x : n) { AbstractWidget w = find(s, x); if (w != null) w.setVisible(true); } }
    static Object range(int min, int max, int mid, int[] now) { return SkinCheck.stand(RangeModelGUI.class, (p, m, v) -> { switch (m.getName()) { case "getValue": return now[0]; case "getMinimum": return min; case "getMaximum": return max; case "getMedialPosition": return mid; case "getStep": return 1; case "increment": more++; return null; case "decrement": more--; return null; case "getModelType": return 5; default: return SkinCheck.nothing(m); } }); }
    static int more;
    interface Cells { Object at(int row, int column); }
    static Object list(int rows, int columns, int marked, Cells c) { return list(12, rows, columns, marked, c); }
    static Object list(int type, int rows, int columns, int marked, Cells c) { return Proxy.newProxyInstance(InnerCheck.class.getClassLoader(), new Class<?>[] { FolderListModelGUI.class, SlidingListModelGUI.class, HMIModel.class, ChoiceModelApp.class }, (p, m, v) -> { switch (m.getName()) { case "getLength": case "getMaxRows": return rows; case "getMaxColumns": return columns; case "getSelected": if (v != null) { ((int[]) v[0])[0] = marked; return null; } return marked; case "getModelType": return type; case "getRowsAvailable": return (Integer) v[0] == 0 ? rows : 0; case "isEndOfList": return true; case "getListLength": return rows; case "getFocusedCursorPosition": return marked; case "getRowID": case "getRowForID": return v[0]; case "getCell": return cell(c.at((Integer) v[0], (Integer) v[1])); case "getColumnType": return cell(c.at(0, (Integer) v[0])).getClass(); case "getRow": for (int i = 0; i < columns; i++) ((Object[]) v[1])[i] = cell(c.at((Integer) v[0], i)); return true; default: return SkinCheck.nothing(m); } }); }
    static ListCell cell(Object o) { return o instanceof String ? new TextListCell((String) o) : new IntegerListCell(o == null ? 0 : (Integer) o); }

    /* where the unit's own file puts the buttons: measured on pictures of the real screens */
    static WizardLayoutConfiguration ring(int[] at, float[] turn, int[] wide) throws Exception { WizardLayoutConfiguration c = new WizardLayoutConfiguration(); c.setButtonPositions(at); c.setHighlightPositions(turn); c.setHighlightFigureBaseWidths(wide); return c; }
    @SuppressWarnings("unchecked") static void rings() throws Exception {
        Map<Object, Object> m = (Map<Object, Object>) f(WizardLayoutConfigurationHandler.class, "loadedLayouts").get(null); m.clear(); int no = 900;
        m.put("tone", ring(new int[] { 198, 137, 80, 195, 199, 234, 350, 250, 521, 244, 521, 244, no, no, no, no, 634, 191, 544, 131 }, new float[] { 220, 175, 130, 90, 45, 45, 0, 0, 12, 320 }, new int[] { 100, 100, 180, 330, 200, 200, 90, 90, 110, 110 }));
        m.put("phone", ring(new int[] { no, no, no, no, 175, 144, 113, 216, 274, 251, 448, 280, 631, 218, no, no, 562, 117, no, no }, new float[] { 0, 0, 215, 160, 118, 65, 25, 0, 315, 0 }, new int[] { 90, 90, 100, 100, 250, 280, 130, 90, 110, 90 }));
        m.put("library", ring(new int[] { no, no, 200, 140, 95, 185, 200, 240, 335, 262, 480, 250, 610, 200, no, no, 550, 138, no, no }, new float[] { 0, 215, 175, 130, 100, 65, 35, 0, 330, 0 }, new int[] { 90, 100, 100, 200, 280, 250, 130, 90, 110, 90 })); SkinCheck.TEXTS.put(21006, "library"); SkinCheck.TEXTS.put(21005, "library");
        for (int i : new int[] { 100306, 100305, 100328, 100363 }) SkinCheck.TEXTS.put(i, "tone"); for (int i : new int[] { 30050, 30872, 30885, 30945, 31164, 31165, 31166, 31160, 31177, 31190 }) SkinCheck.TEXTS.put(i, "phone"); }
    /** Every part that shows a value gets it, as the interface does for a screen it opens. */
    static ScreenWidget fed(ScreenWidget s) throws Exception { feed(s); return s; }
    static void feed(AbstractWidget w) throws Exception { Object m = SkinCheck.MODELS.get(w.getModelID()); if (m != null) w.setModel((HMIModelGUI) m); if (w.getChildren() != null) for (Object x : w.getChildren()) feed((AbstractWidget) x); }
    static void choose(ScreenWidget s, int n) throws Exception { AbstractWidget w = find(s, "wizard"); f(w.getClass(), "initPos").setInt(w, n); f(w.getClass(), "focusedPosition").setInt(w, n); }

    /** In sound's screens the corners and the title belong to where one came from: here straight from its own menu. */
    static void plain(ScreenWidget s) { hide(s, "skNWphoneHangupButton", "skNEphoneDialButton", "mediaTitleContainer", "tunerTitle", "carTitleContainer"); for (String k : new String[] { "skNW", "skNE", "skSW", "skSE" }) { AbstractWidget c = find(s, k); if (c != null && c.getChildren() != null) for (Object x : c.getChildren()) ((AbstractWidget) x).setVisible((k + "Tone").equals(((AbstractWidget) x).getWidgetName())); }
        AbstractWidget t = find(s, "title"); if (t != null && t.getChildren() != null) { for (Object x : t.getChildren()) ((AbstractWidget) x).setVisible(false); ((AbstractWidget) t.getChildren().get(0)).setVisible(true); SkinCheck.SAYS.put(((AbstractWidget) t.getChildren().get(0)).getWidgetName(), "Tone"); } }
    static final String[] PHONE = { "labelCell", "End call", "choiceLabelCell", "Dial", "skSWLabel", "Mailbox", "skSELabel", "Settings", "labelTelephone", "My phone", "providerLineProvider", "MOBILE", "breadcrumbText", "Telephone", "breadcrumbTelefon", "Telephone", "subtitleTextSMS", "Text messages", "subtitleText", "Call list", "skNWLabel", "", "skSWLabel2", "" };
    static int[] level = { 14 };
    static ScreenWidget sound(int at) throws Exception { says("variantsBose", "AudioPilot", "boseAudiopilot", "AudioPilot"); ScreenWidget s = make("Tone", "toneMainWizardC7PA"); hide(s, "gala", "galaPremium", "balanceBasic"); seen(s, "subwoofer", "surround", "boseAudiopilot");
        SkinCheck.MODELS.clear(); for (int i : new int[] { 100004, 100013, 100014, 100005 }) SkinCheck.MODELS.put(i, range(0, 20, 10, level));
        String[] n = { "systems", "Systems", "subwoofer", "Subwoofer", "bass", "Bass", "treble", "Treble", "balanceFade", "Balance/\nFader", "surround", "Surround" }; for (int i = 0; i < n.length; i += 2) label(s, n[i], n[i + 1]); choose(s, at); plain(s); return s; }
    static void label(ScreenWidget s, String n, String t) throws Exception { AbstractWidget w = find(s, n); if (w == null) throw new IllegalStateException(n); SkinCheck.TEXTS.put(++own, t); f(w.getClass(), "textId").setInt(w, own); }
    static int own = 900000;
    static ScreenWidget phone(int at) throws Exception { says(PHONE); ScreenWidget s = make("Phone", "telMenuMain"); seen(s, "labelTelephone"); hide(s, "concierge", "audiService", "breakDownCall", "phone2ndSwitch", "callstackCount"); seen(s, "messaging");
        SkinCheck.MODELS.clear(); String[] n = { "messaging", "Messages", "combinedCallstack", "Call list", "addressbook", "Directory", "favorites", "Favourites", "dialNumber", "Enter number", "phone2ndConnect", "Connect additional phone" }; for (int i = 0; i < n.length; i += 2) label(s, n[i], n[i + 1]); choose(s, at); return s; }
    static void row(ScreenWidget s, String n, String t) throws Exception { SkinCheck.TEXTS.put(++own, t); AbstractWidget w = find(s, n); for (String i : new String[] { "textId", "labelId", "textID", "labelID" }) try { f(w.getClass(), i).setInt(w, own); } catch (NoSuchFieldException e) { } }
    /** No phone yet: three texts and one answer. */
    static ScreenWidget alone() throws Exception { says(PHONE); SkinCheck.SAYS.put("subtitleText", "Note"); ScreenWidget s = make("Phone", "telNotConnected"); seen(s, "labelTelephone"); hide(s, "skNESOSCN", "messageBtAudioActive"); SkinCheck.MODELS.clear(); row(s, "message", "Please connect a mobile phone."); row(s, "btNameVisibility", "MMI name: Example\nStatus: visible"); row(s, "searchMobile", "Connect mobile phone"); return s; }
    static ScreenWidget knob() throws Exception { says("title", "Tone", "breadcrumbText", "Sound settings", "subtitleText", "Treble", "min", "min", "max", "max"); SkinCheck.MODELS.clear(); SkinCheck.MODELS.put(100014, range(0, 20, 10, level)); ScreenWidget s = make("Tone", "toneMainTreble"); plain(s); return s; }

    /* the rows of lists: names and numbers are made up */
    static final String[][] PEOPLE = { { "Anna Example", "1" }, { "Ben Sample", "3" }, { "Car service", "1" }, { "Dora Muster", "2" }, { "Emil Example", "1" }, { "Office", "1" } };
    static ScreenWidget sources() throws Exception { says("skNWLabel", "Repeat"); ScreenWidget s = make("Media", "mediaSourcesMain"); SkinCheck.MODELS.clear();
        String[][] l = { { "20208", "Jukebox" }, { "20160", "DVD: empty" }, { "20263", "SD card: empty" }, { "20394", "USB: not connected" }, { "20011", "AUX: external audio player" }, { "20022", "Bluetooth: My phone" } };
        for (int i = 0; i < l.length; i++) { int at = i; SkinCheck.MODELS.put(Integer.valueOf(l[i][0]), list(1, 9, at == 5 ? 0 : -1, (r, c) -> c == 1 ? l[at][1] : c == 4 ? 2 : c == 5 ? (at == 1 || at == 2 || at == 3 ? 0 : 1) : c == 6 ? 1 : c == 7 ? 0 : c == 8 ? (at == 5 ? 1 : 0) : 0)); } media(s); return s; }
    static ScreenWidget people() throws Exception { says(PHONE); ScreenWidget s = make("AddressBook", "adrMainScreen"); SkinCheck.MODELS.clear(); SkinCheck.MODELS.put(70154, list(6, 3, 2, (r, c) -> c == 0 ? Integer.valueOf(PEOPLE[r][1]) - 1 : PEOPLE[r][0])); return s; }
    static ScreenWidget texts() throws Exception { says(PHONE); ScreenWidget s = make("Messaging", "msgEntryListSMS"); SkinCheck.MODELS.clear(); SkinCheck.MODELS.put(220023, list(6, 12, 1, (r, c) -> c == 0 ? r % 3 : c == 1 ? PEOPLE[r][0] : c == 2 ? "2" + r + ".12.2026" : c == 3 || c == 5 ? 1 : 0)); return s; }
    static ScreenWidget calls() throws Exception { says(PHONE); ScreenWidget s = make("Phone", "telMemCallListCombined"); SkinCheck.MODELS.clear(); SkinCheck.MODELS.put(30101, list(6, 13, 1, (r, c) -> c == 0 ? r % 3 : c == 1 ? PEOPLE[r][0] : c == 2 ? "Today" : c == 3 ? "2" + r + ".12.2026" : c == 4 ? (r < 2 ? 2 : 4) : c == 12 ? 1 : 0)); return s; }
    /** The card that opens over a row after a while. */
    static ScreenWidget card(boolean text) throws Exception { ScreenWidget s = text ? texts() : calls(); int[] n = text ? new int[] { 220024 } : new int[] { 30102 };
        SkinCheck.MODELS.put(n[0], list(4, 4, 12, 0, (q, c) -> { int r = Math.max(q - 1, 0); return text ? (c == 0 ? 1 : c == 1 ? "Ben Sample" : c == 2 ? "Are you on your way already? Dinner is" : c == 3 ? "at eight, bring something sweet." : c == 4 ? r : 0) : c == 0 ? "Ben Sample" : c == 1 ? "+49 30 5550 123" : c == 2 ? "24.12.2026" : c == 3 ? "11:45" : c == 4 ? r : c == 5 ? 1 : c == 6 ? 3 : 0; }));
        AbstractWidget l = find(s, text ? "listSMS" : "list"); for (Class<?> k = l.getClass(); k != null; k = k.getSuperclass()) try { Field t = k.getDeclaredField("toolTip"); t.setAccessible(true); feed((AbstractWidget) t.get(l)); break; } catch (NoSuchFieldException e) { }
        SkinCheck.before = () -> { ((ListWidget) l).showToolTip(1, 1, true); }; return s; }
    static ScreenWidget setup() throws Exception { says("subtitleDefaultText", "Bluetooth audio player settings"); ScreenWidget s = make("Media", "mediaSetupUniversal"); SkinCheck.MODELS.clear(); SkinCheck.MODELS.put(100024, range(0, 20, 10, level));
        String[] keep = { "soundSettings", "Sound settings", "inputLevel", "Input level", "setupBluetooth", "Bluetooth settings", "randomPlay", "Random playback", "repeatTitle", "Repeat track" }; for (Object x : find(s, "menu").getChildren()) { AbstractWidget w = (AbstractWidget) x; int i = Arrays.asList(keep).indexOf(w.getWidgetName()); w.setVisible(i >= 0); if (i >= 0) { SkinCheck.TEXTS.put(++own, keep[i + 1]); for (String f : new String[] { "labelId", "labelID", "textId" }) try { f(w.getClass(), f).setInt(w, own); } catch (NoSuchFieldException e) { } } }
        for (Object x : find(s, "subTitle").getChildren()) ((AbstractWidget) x).setVisible("subtitleDefaultText".equals(((AbstractWidget) x).getWidgetName())); media(s); return s; }
    static void media(ScreenWidget s) throws Exception { hide(s, "skNWLabelTv", "skSWListenLabel", "skSWFunctionsLabel", "skSWTuningLabel", "sourceImage", "scopeImage", "softkeyRepeatFolderImage", "newMixMode"); seen(s, "skNWLabel", "skSWLabel"); for (String[] t : new String[][] { { "skNWLabel", "Repeat" }, { "skNELabel", "Source" }, { "skSWLabel", "Media centre" }, { "skSELabel", "Settings" }, { "title", "Media" } }) SkinCheck.SAYS.put(t[0], t[1]); }
    static ScreenWidget empty() throws Exception { says("title", "Media"); ScreenWidget s = make("Media", "mediaListErrorsmediaErrorNoFiles"); SkinCheck.MODELS.clear(); media(s); SkinCheck.TEXTS.put(++own, "No playable files are available.\nPlease select content\nfrom the media centre."); AbstractWidget w = find(s, "mediaErrorNoFiles"); for (String f : new String[] { "textId", "labelId", "textID" }) try { f(w.getClass(), f).setInt(w, own); } catch (NoSuchFieldException e) { } return s; }

    static ScreenWidget plays(String which) throws Exception { says("titleNamei18n", "Northern Lights", "artistNamei18n", "The Examples", "albumNamei18n", "Songs for a long road", "time", "1:24", "totalTime", "3:58", "artistName", "The Examples", "albumName", "Songs for a long road"); ScreenWidget s = make("Media", which); hide(s, "seekingBar", "glow", "graceNote", "artistNameEmpty", "cddaMediaName", "mediaTypei18n"); SkinCheck.MODELS.clear(); SkinCheck.MODELS.put(20138, range(0, 238, 0, new int[] { 84 })); media(s); return s; }

    static ScreenWidget library() throws Exception { says(); ScreenWidget s = make("Media", "dataBrowserFastMain"); SkinCheck.MODELS.clear(); media(s); String[] n = { "titel", "Titles", "interpret", "Artists", "album", "Albums", "albumBrowser", "Covers", "searchMusic", "Search", "struktur", "Folders", "more", "More" }; for (int i = 0; i < n.length; i += 2) label(s, n[i], n[i + 1]); choose(s, 3); return s; }

    /** Between two entries, as while the knob is turned: Audi's own movement is under way there. */
    static void halfway(ScreenWidget s) { SkinCheck.before = () -> { try { AbstractWidget w = find(s, "wizard"); int n = f(w.getClass(), "focusedPosition").getInt(w); float[] at = (float[]) f(w.getClass(), "highlightPositions").get(w);
        Object m = f(w.getClass(), "highlightAnimation").get(w); f(m.getClass(), "isAnimating").setBoolean(m, true); f(w.getClass(), "highlightPosition").setFloat(w, at[n] + 22); } catch (Exception e) { throw new RuntimeException(e); } }; }

    /** What a screen is made of, for whoever adds one here. */
    static void tree(AbstractWidget w, String in) throws Exception { int[] b = (int[]) f(AbstractWidget.class, "bitmapIndices").get(w); System.out.println(in + w.getClass().getSimpleName() + " " + w.getWidgetName() + " " + w.getX() + "," + w.getY() + " " + w.getWidth() + "x" + w.getHeight() + (w.isVisible() ? "" : " hidden") + (b == null ? "" : " " + Arrays.toString(Arrays.copyOf(b, Math.min(b.length, 6))))); if (w.getChildren() != null) for (Object x : w.getChildren()) tree((AbstractWidget) x, in + "  "); }
    static void all(String look) throws Exception {
        if (System.getProperty("trees") != null) { for (String t : System.getProperty("trees").split(",")) { System.setProperty("tree", t); make("Media", t); } System.exit(0); }
        rings(); SkinCheck.screen(fed(sound(2)), "sound-menu-" + look, out); rings(); SkinCheck.screen(fed(sound(5)), "sound-two-" + look, out); rings(); if (look.equals("ours")) { ScreenWidget t = fed(sound(2)); halfway(t); SkinCheck.screen(t, "sound-turning-" + look, out); SkinCheck.before = null; rings(); } SkinCheck.screen(fed(phone(4)), "phone-menu-" + look, out); SkinCheck.screen(fed(alone()), "phone-alone-" + look, out); rings(); SkinCheck.screen(fed(library()), "media-library-" + look, out); SkinCheck.screen(fed(knob()), "sound-knob-" + look, out); SkinCheck.screen(fed(sources()), "media-sources-" + look, out); SkinCheck.screen(fed(setup()), "media-setup-" + look, out); SkinCheck.screen(fed(empty()), "media-empty-" + look, out); SkinCheck.screen(fed(people()), "people-" + look, out); SkinCheck.screen(fed(texts()), "texts-" + look, out); SkinCheck.screen(fed(calls()), "calls-" + look, out); for (int i = 0; i < 2; i++) { SkinCheck.screen(fed(card(i == 0)), (i == 0 ? "texts" : "calls") + "-card-" + look, out); SkinCheck.before = null; } for (String w : new String[] { "extPlayerA2DP13", "dataPlayerAudioNowPlaying", "cddaPlayerNowPlaying" }) SkinCheck.screen(fed(plays(w)), "plays-" + w + "-" + look, out);
    }
    /** The knob as the screen gets it, one click: 1 the entry on the right came to the front, -1 the one on the left. */
    static int turned(ScreenWidget s, int direction, int box, boolean held) throws Exception { AbstractWidget w = find(s, "wizard"); Field at = f(w.getClass(), "focusedPosition"); AbstractWidget[] b = (AbstractWidget[]) f(w.getClass(), "buttons").get(w); int was = at.getInt(w), x = b[was].getX();
        de.audi.atip.hmi.event.WheelButtonEvent e = SkinCheck.blank(de.audi.atip.hmi.event.WheelButtonEvent.class); f(e.getClass(), "direction").setInt(e, direction); f(e.getClass(), "clickCount").setInt(e, 1); f(w.getClass(), "infoboxState").setInt(w, box); f(b[was].getClass(), "pressed").setBoolean(b[was], held); f(w.getClass(), "direction").setInt(w, -1);
        f(w.getClass(), "stopoverTimer").set(w, new de.audi.atip.timer.Timer("t", 500L, true, SkinCheck.stand(de.audi.atip.timer.TimerListener.class, (p, m, v) -> SkinCheck.nothing(m)))); for (Object c : new ArrayList<Object>(s.getChildren())) if (!e.isConsumed()) ((AbstractWidget) c).keyTurned(e);
        int now = at.getInt(w); if (e.getDirection() != direction) throw new IllegalStateException("the turn itself was changed"); at.setInt(w, was); f(w.getClass(), "infoboxState").setInt(w, 0); f(b[was].getClass(), "pressed").setBoolean(b[was], false); return Integer.signum(b[now].getX() - x); }
    static void sides(String conf) throws Exception { java.nio.file.Path c = java.nio.file.Path.of(conf); java.nio.file.Files.deleteIfExists(c);
        for (int k = 0; k < 3; k++) { rings(); ScreenWidget s = fed(k == 0 ? sound(2) : k == 1 ? phone(4) : library()); SkinCheck.screen(s, "knob-ours", out); String n = new String[] { "sound", "telephone", "media" }[k];
            int r = turned(s, 0, 0, false), l = turned(s, 1, 0, false); java.nio.file.Files.writeString(c, "MMIRESKIN_TURN=1\n"); int r1 = turned(s, 0, 0, false), l1 = turned(s, 1, 0, false); more = 0; int held = turned(s, 0, 0, true), up = more, open = turned(s, 0, 1, false); java.nio.file.Files.delete(c); int back = turned(s, 0, 0, false);
            SkinCheck.check("knob, " + n + ": with the hand, right brings the left one, reversed the right one; a held button and an open box as Audi has it (" + r + " " + l + " " + r1 + " " + l1 + " " + held + "/" + up + " " + open + " " + back + ")", r == -1 && l == 1 && r1 == 1 && l1 == -1 && (k == 0 ? held == 0 && up == 1 : held == -1) && open == 0 && back == -1); } rings(); }
    /** 0.40 in the car: our places with Audi's old buttons, for the interface had asked for a picture before us (as all("stock") has here). */
    static void buttons(String folder) throws Exception {
        for (int k = 0; k < 3; k++) { rings(); HMITerminalImpl.imageLoader.clearImageCache(); fi.hybrid.hwg.Graphics.read.clear(); SkinCheck.screen(fed(k == 0 ? sound(2) : k == 1 ? phone(4) : library()), "buttons-ours", out); int ours = 0, old = 0;
            for (String p : fi.hybrid.hwg.Graphics.read) { String n = new File(p).getName(); if (p.startsWith(folder)) ours++; else if (new File(folder, n).exists()) { old++; System.out.println("      Audi's: " + p); } }
            SkinCheck.check(new String[] { "sound", "telephone", "media library" }[k] + ": every picture we have is ours, " + ours, ours > 5 && old == 0); } rings(); }
    public static void main(String[] a) throws Exception {
        SkinCheck.images = a[0]; System.setProperty("ImageRoot", a[0]); System.setProperty("mmireskin.dir", a[2]); System.setProperty("mmireskin.tmp", a[3] + "/log2"); out = a[3]; real = a.length > 4 ? a[4] : null; new File(out).mkdirs(); SkinCheck.unit(a[1]); f(de.audi.atip.hmi.event.TimerSyncer.class, "eventSink").set(null, SkinCheck.stand(de.audi.atip.hmi.event.EventDispatcher.class, (p, m, v) -> SkinCheck.nothing(m)));
        all("stock");
        fi.hybrid.hwg.Graphics.folder(a[2]); Method put = Class.forName("local.mmireskin.Skin").getDeclaredMethod("put"); put.setAccessible(true); put.invoke(null);
        for (String k : new String[] { "Tone", "Phone", "Media", "Messaging", "AddressBook" }) Arrays.fill((Object[]) f(Class.forName("de.audi.tghu." + k.toLowerCase() + ".hmi.mibhigh3d.FontFactory"), "fontArrays").get(null), null);
        if (System.getProperty("scenes") != null) SkinCheck.f(Class.forName("local.mmireskin.Menu"), "car").setBoolean(null, true);
        int stock = SkinCheck.lacks; all("ours"); buttons(a[2]); sides(a[2] + ".conf"); SkinCheck.check("no picture is thrown out while a screen shows it (" + (SkinCheck.lacks - stock) + ", with Audi's look " + stock + ")", SkinCheck.lacks == stock); String log = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(a[3] + "/log2.java.log")), "UTF-8");
        if (log.contains("as Audi has it") || log.contains("Exception") || !log.contains("our places")) { System.out.println("FAIL the log: " + log); SkinCheck.bad++; }
        System.out.println(SkinCheck.bad == 0 ? "ALL OK" : SkinCheck.bad + " FAILED"); System.exit(SkinCheck.bad == 0 ? 0 : 1); }
}
