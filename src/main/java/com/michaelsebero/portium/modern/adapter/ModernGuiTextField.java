package com.michaelsebero.portium.modern.adapter;

import com.michaelsebero.portium.modern.Srg;
import com.michaelsebero.portium.modern.client.ModernKeys;
import com.michaelsebero.portium.modern.mc.client.gui.IGuiEventListener;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiTextField;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Predicate;

/**
 * What 1.13 code makes and extends of {@code GuiTextField}: 1.12's text field, taking 1.13's keys and typed
 * characters, telling 1.13's responder about changes.
 */
@SideOnly(Side.CLIENT)
public class ModernGuiTextField extends GuiTextField implements IGuiEventListener {

    @Nullable
    private BiConsumer<Integer, String> responder;

    public ModernGuiTextField(int id, FontRenderer font, int x, int y, int width, int height) {
        super(id, font, x, y, width, height);
    }

    public ModernGuiTextField(int id, FontRenderer font, int x, int y, int width, int height, @Nullable GuiTextField previous) {
        super(id, font, x, y, width, height);
        if (previous != null) setText(previous.getText());
    }

    /** 1.16's constructors (no id; a message in its place at the end). */
    public ModernGuiTextField(FontRenderer font, int x, int y, int width, int height, net.minecraft.util.text.ITextComponent message) {
        super(0, font, x, y, width, height);
    }

    public ModernGuiTextField(FontRenderer font, int x, int y, int width, int height, @Nullable GuiTextField previous, net.minecraft.util.text.ITextComponent message) {
        super(0, font, x, y, width, height);
        if (previous != null) setText(previous.getText());
    }

    /** 1.16's {@code setResponder(consumer)}: told the text whenever it changes. */
    @Srg("func_212954_a")
    public void setResponder(java.util.function.Consumer<String> responder) {
        this.responder116 = responder;
    }

    @Nullable
    private java.util.function.Consumer<String> responder116;

    @Srg("func_195609_a")
    public void setTextAcceptHandler(BiConsumer<Integer, String> responder) {
        this.responder = responder;
    }

    /** 1.13 can colour what's typed; 1.12's field draws it plain. */
    @Srg("func_195607_a")
    public void setTextFormatter(BiFunction<String, Integer, String> formatter) {}

    @Srg("func_200675_a")
    public void setValidator(Predicate<String> validator) {
        super.setValidator(validator::test);
    }

    /** 1.16's {@code canWrite()} ({@code func_212955_f}): whether typing goes into the field. */
    @Srg("func_212955_f")
    public boolean canWrite116() {
        return getVisible() && isFocused();
    }

    @Srg("func_195612_c")
    public void setSuggestion(@Nullable String suggestion) {}

    @Srg("func_195608_a")
    public void drawTextField(int mouseX, int mouseY, float partialTicks) {
        drawTextBox();
    }

    private void changed() {
        if (this.responder != null) this.responder.accept(getId(), getText());
        if (this.responder116 != null) this.responder116.accept(getText());
    }

    @Override
    public void setText(String text) {
        String before = getText();
        super.setText(text);
        if (!getText().equals(before)) changed();
    }

    @Override
    public void writeText(String text) {
        String before = getText();
        super.writeText(text);
        if (!getText().equals(before)) changed();
    }

    @Override
    public void deleteFromCursor(int count) {
        String before = getText();
        super.deleteFromCursor(count);
        if (!getText().equals(before)) changed();
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        return getVisible() && isFocused() && textboxKeyTyped('\0', ModernKeys.toLwjgl(key));
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        return getVisible() && isFocused() && textboxKeyTyped(character, 0);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return mouseClicked((int) mouseX, (int) mouseY, button);
    }

    @Override
    public void focusChanged(boolean focused) {
        setFocused(focused);
    }

    @Override
    public boolean canFocus() {
        return getVisible() && getEnableBackgroundDrawing();
    }

    /** 1.16's {@code isMouseOver(x, y)}: within the box. */
    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return getVisible() && mouseX >= this.x && mouseX < this.x + this.width && mouseY >= this.y && mouseY < this.y + this.height;
    }

    private static final java.util.Map<Class<?>, Boolean> OWN_RENDER = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private boolean drawing116;

    /** 1.16's {@code renderButton(matrices, mouseX, mouseY, partialTicks)}: 1.12's text box (a 1.16 field's override draws more on it). */
    @Srg("func_230431_b_")
    public void renderButton(Object matrixStack, int mouseX, int mouseY, float partialTicks) {
        this.drawing116 = true;
        try {
            super.drawTextBox();
        } finally {
            this.drawing116 = false;
        }
    }

    /** 1.12's drawing: through a 1.16 field's own {@code renderButton} if it has one (Create's hint text). */
    @Override
    public void drawTextBox() {
        if (!this.drawing116 && OWN_RENDER.computeIfAbsent(getClass(), type -> {
            try {
                return type.getMethod("renderButton", Object.class, int.class, int.class, float.class).getDeclaringClass() != ModernGuiTextField.class;
            } catch (NoSuchMethodException e) {
                return false;
            }
        })) {
            renderButton(com.michaelsebero.portium.mods116.adapter.ScreenRendering116.matrixStack(), 0, 0, 0.0F);
            return;
        }
        super.drawTextBox();
    }
}
