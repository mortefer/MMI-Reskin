package local.mmireskin;

import de.audi.tghu.hmi.view.DecoratorWidget;

/** The shade behind everything else on a screen: over one of the menu's scenes, or over nothing. */
public final class Scene extends DecoratorWidget {
    Scene(int picture) {
        super(0, 0, 796, 431);
        setBitmaps(new int[] {picture, picture, picture, picture});
        setDepth(500);
    }
}
