package com.michaelsebero.portium.mods116.host;

import net.minecraft.client.gui.widget.button.Button;

/** What 1.16's button class has as statics that Portium's button adapter can't hold, as its own types are 1.16's. */
public final class ButtonGlue {

    private static final Button.ITooltip NO_TOOLTIP = (button, stack, x, y) -> {};

    /** {@code Button.NO_TOOLTIP} ({@code field_238486_s_}): no tooltip. */
    public static Button.ITooltip noTooltip() {
        return NO_TOOLTIP;
    }

    private ButtonGlue() {}
}
