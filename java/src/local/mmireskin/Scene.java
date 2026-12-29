package local.mmireskin;

import de.audi.tghu.hmi.view.DecoratorWidget;

/** A picture behind everything else on a screen. */
public final class Scene extends DecoratorWidget {
    Scene(int picture) {
        super(0, 0, 796, 431);
        setBitmaps(new int[] {picture, picture, picture, picture});
        setDepth(500);
    }
}
