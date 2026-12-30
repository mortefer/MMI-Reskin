package local.mmireskin;

import de.audi.atip.hmi.event.WheelButtonEvent;
import de.audi.tghu.hmi.view.AbstractWidget;
import de.audi.tghu.hmi.view.RedrawContext;
import java.lang.reflect.Field;

/**
 * The knob for the rings of sound, telephone and media. By themselves they go with the hand, as Audi's flat rings count: a
 * right turn goes to the entry before (WizardWidgetD4.doProcessKeyTurned). When "Knob direction" is reversed they get the
 * turn the other way round, so that all our rings turn alike.
 *
 * Never to be seen. Stands right before the ring's part of the screen and so gets the knob before it.
 */
final class Flat extends AbstractWidget {
    private final AbstractWidget ring;
    private final Field way, box, locked, buttons, chosen;

    Flat(Object ring) throws Exception {
        this.ring = (AbstractWidget) ring;
        way = Class.forName("de.audi.atip.hmi.event.WheelButtonEvent").getDeclaredField("direction");
        way.setAccessible(true);
        box = Rings.field(ring, "infoboxState");
        locked = Rings.field(ring, "infoboxLocked");
        buttons = Rings.field(ring, "buttons");
        chosen = Rings.field(ring, "focusedPosition");
    }

    public void render(RedrawContext c) {
        // nothing to be seen
    }

    /** The button in front is pressed: turning now changes its value, not the ring. */
    private boolean held() throws Exception {
        Object[] b = (Object[]) buttons.get(ring);
        int i = chosen.getInt(ring);
        return b != null && i >= 0 && i < b.length && b[i] != null && Rings.field(b[i], "pressed").getBoolean(b[i]);
    }

    public void keyTurned(WheelButtonEvent e) {
        if (e.isConsumed() || !Knob.reversed()) {
            return;
        }
        try {
            int was = way.getInt(e);
            if (was != 0 && was != 1 || box.getInt(ring) != 0 || locked.getBoolean(ring) || held()) {
                return;                                 /* a list is open at the ring, or a value is being set: right is more */
            }
            way.setInt(e, 1 - was);
            try {
                ring.keyTurned(e);
            } finally {
                way.setInt(e, was);
            }
            if (!e.isConsumed()) {
                e.consume(false);                       /* or the ring would get it once more */
            }
        } catch (Exception x) {
            Menu.log("the knob stays as it is", x);
        }
    }
}
