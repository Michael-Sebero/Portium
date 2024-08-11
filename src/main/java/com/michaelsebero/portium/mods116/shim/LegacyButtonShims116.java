package com.michaelsebero.portium.mods116.shim;

import com.michaelsebero.portium.mods116.adapter.Widget116;
import net.minecraft.client.gui.GuiButton;

/**
 * 1.16's widget members on the 1.16 widgets that are 1.12 buttons here (toggle and image buttons, recipe book tabs):
 * 1.16 code reads them through {@code Widget} (Curios places its recipe book tab by one's position), and 1.12's
 * buttons aren't Portium's 1.16 widgets. A mod's own subclass of one is a 1.16 widget, so either is taken.
 */
public final class LegacyButtonShims116 {

    private LegacyButtonShims116() {}

    public static int x(Object button) {
        return button instanceof GuiButton ? ((GuiButton) button).x : ((Widget116) button).x;
    }

    public static void setX(Object button, int x) {
        if (button instanceof GuiButton) ((GuiButton) button).x = x;
        else ((Widget116) button).x = x;
    }

    public static int y(Object button) {
        return button instanceof GuiButton ? ((GuiButton) button).y : ((Widget116) button).y;
    }

    public static void setY(Object button, int y) {
        if (button instanceof GuiButton) ((GuiButton) button).y = y;
        else ((Widget116) button).y = y;
    }

    public static int width(Object button) {
        return button instanceof GuiButton ? ((GuiButton) button).width : ((Widget116) button).getWidth();
    }

    public static void setWidth(Object button, int width) {
        if (button instanceof GuiButton) ((GuiButton) button).width = width;
        else ((Widget116) button).setWidth(width);
    }

    public static int height(Object button) {
        return button instanceof GuiButton ? ((GuiButton) button).height : ((Widget116) button).getHeightRealms();
    }

    public static void setHeight(Object button, int height) {
        if (button instanceof GuiButton) ((GuiButton) button).height = height;
        else ((Widget116) button).setHeight(height);
    }

    public static boolean visible(Object button) {
        return button instanceof GuiButton ? ((GuiButton) button).visible : ((Widget116) button).visible;
    }

    public static void setVisible(Object button, boolean visible) {
        if (button instanceof GuiButton) ((GuiButton) button).visible = visible;
        else ((Widget116) button).visible = visible;
    }

    public static boolean active(Object button) {
        return button instanceof GuiButton ? ((GuiButton) button).enabled : ((Widget116) button).active;
    }

    public static void setActive(Object button, boolean active) {
        if (button instanceof GuiButton) ((GuiButton) button).enabled = active;
        else ((Widget116) button).active = active;
    }
}
