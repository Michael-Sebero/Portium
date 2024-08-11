package com.michaelsebero.portium.modern.mc.client.gui;

import com.michaelsebero.portium.modern.Srg;

/**
 * 1.13's {@code net.minecraft.client.gui.IGuiEventListener}: something on a screen that takes the mouse and keyboard,
 * with 1.13's input: mouse positions as doubles, GLFW key codes, typed characters apart from keys.
 */
public interface IGuiEventListener {

    @Srg("func_231044_a_")
    default boolean mouseClicked(double mouseX, double mouseY, int button) {
        return false;
    }

    @Srg("func_231048_c_")
    default boolean mouseReleased(double mouseX, double mouseY, int button) {
        return false;
    }

    @Srg("func_231045_a_")
    default boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        return false;
    }

    default boolean mouseScrolled(double delta) {
        return false;
    }

    @Srg("func_231046_a_")
    default boolean keyPressed(int key, int scanCode, int modifiers) {
        return false;
    }

    @Srg("func_223281_a_")
    default boolean keyReleased(int key, int scanCode, int modifiers) {
        return false;
    }

    @Srg("func_231042_a_")
    default boolean charTyped(char character, int modifiers) {
        return false;
    }

    /** 1.16's {@code mouseScrolled(x, y, delta)}: 1.13's, by the delta. */
    @Srg("func_231043_a_")
    default boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        return mouseScrolled(delta);
    }

    /** 1.16's {@code isMouseOver(x, y)}. */
    @Srg("func_231047_b_")
    default boolean isMouseOver(double mouseX, double mouseY) {
        return false;
    }

    /** 1.16's {@code changeFocus(forward)}: whether it took the focus. */
    @Srg("func_231049_c__")
    default boolean changeFocus(boolean forward) {
        return false;
    }

    @Srg("func_205700_b")
    default void focusChanged(boolean focused) {}

    @Srg("func_207704_ae_")
    default boolean canFocus() {
        return false;
    }
}
