package local.mmireskin;

import de.audi.tghu.hmi.view.DecoratorWidget;

/** Not to be seen: whenever its screen is drawn it has a look at another part of it. */
public abstract class Watch extends DecoratorWidget {
    private boolean off;

    Watch() {
        super(0, 0, 1, 1);
        setBitmaps(new int[] {8047, 8047, 8047, 8047});
    }

    abstract void look() throws Exception;

    public boolean isInvalid() {
        if (!off) {
            try {
                look();
            } catch (Throwable e) {
                off = true;
                Menu.log("inner screens: a part stays as it is", e);
            }
        }
        return super.isInvalid();
    }
}
