package com.michaelsebero.portium.mods116.host;

import com.michaelsebero.portium.mods116.adapter.FontShims116;
import net.minecraft.util.ICharacterConsumer;
import net.minecraft.util.IReorderingProcessor;
import net.minecraft.util.text.Style;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * 1.16's reordered text sequences, which here are 1.12 text components: a mod that walks one character by character
 * ({@code sequence.accept(consumer)}) is given the component's plain text, in no style.
 */
public final class TextGlue {

    private static Method accept;

    /** {@code value instanceof IReorderingProcessor}-ish: whatever stands for a text sequence passes the mod's cast. */
    public static boolean isText(Object value) {
        return value != null;
    }

    /** {@code sequence.accept(consumer)}: true unless the consumer stopped early. */
    public static boolean accept(Object text, ICharacterConsumer consumer) {
        if (IReorderingProcessor.class.isInstance(text)) {
            try {
                if (accept == null) accept = IReorderingProcessor.class.getMethod("accept", ICharacterConsumer.class);
                return (Boolean) accept.invoke(text, consumer);
            } catch (InvocationTargetException e) {
                if (e.getCause() instanceof RuntimeException) throw (RuntimeException) e.getCause();
                throw new RuntimeException(e.getCause());
            } catch (ReflectiveOperationException e) {
                throw new RuntimeException(e);
            }
        }
        String plain = FontShims116.text(text);
        if (plain == null) return true;
        for (int i = 0; i < plain.length(); ) {
            int codePoint = plain.codePointAt(i);
            if (!consumer.accept(i, Style.field_240709_b_, codePoint)) return false;
            i += Character.charCount(codePoint);
        }
        return true;
    }

    private TextGlue() {}
}
