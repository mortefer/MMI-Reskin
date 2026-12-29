package local.mmireskin;

import de.audi.tghu.hmi.view.DecoratorWidget;
import java.lang.reflect.Field;

/** The logo of the station that plays. Whenever the screen is drawn it looks whether that is another one now. */
public final class Logo extends DecoratorWidget {
    static int shown = -1;
    private final Object name;
    private final Field text;

    Logo(int x, int y, int size, Object label, Field labelText) {
        super(x, y, size, size);
        name = label;
        text = labelText;
        setBitmaps(new int[] {Screens.PLAYING, Screens.PLAYING, Screens.PLAYING, Screens.PLAYING});
        setDepth(490);
    }

    public boolean isInvalid() {
        int now = -1;
        try {
            now = Logos.playing((String) text.get(name));
        } catch (Exception e) {
            // our own picture then
        }
        if (now != shown) {
            shown = now;
            setCompositesDirty(true);
        }
        return super.isInvalid();
    }
}
