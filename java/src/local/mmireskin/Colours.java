package local.mmireskin;

import de.audi.tghu.hmi.view.RedrawContext;

/** Hands out our colours in place of Audi's; any other colour stays as it is. */
public final class Colours extends RedrawContext {
    public int getColor(int n) {
        int c = super.getColor(n);
        for (int i = 0; i < Skin.COLOURS.length; i++) {
            if (Skin.COLOURS[i][0] == c) {
                return Skin.COLOURS[i][1];
            }
        }
        return c;
    }
}
