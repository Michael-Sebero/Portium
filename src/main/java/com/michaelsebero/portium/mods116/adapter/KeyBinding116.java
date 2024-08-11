package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.mc.client.util.InputMappings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * What a 1.16 mod's own key bindings extend in place of {@code KeyBinding}: 1.12's, made with 1.16's constructors (a key given as
 * a type and a code, or as GLFW's code), which 1.12's, with an LWJGL 2 code, lack.
 */
@SideOnly(Side.CLIENT)
public class KeyBinding116 extends KeyBinding {

    public KeyBinding116(String description, int legacyCode, String category) {
        super(description, legacyCode, category);
    }

    public KeyBinding116(String description, InputMappings.Type type, int code, String category) {
        super(description, InputMappings.toLegacy(type.getOrMakeInput(code)), category);
    }

    /** Forge 1.16's constructors with a conflict context, a modifier and the key as an input or as a type and code. */
    public KeyBinding116(String description, net.minecraftforge.client.settings.IKeyConflictContext context, net.minecraftforge.client.settings.KeyModifier modifier,
                         InputMappings.Input input, String category) {
        super(description, context, modifier, InputMappings.toLegacy(input), category);
    }

    public KeyBinding116(String description, net.minecraftforge.client.settings.IKeyConflictContext context, InputMappings.Input input, String category) {
        super(description, context, net.minecraftforge.client.settings.KeyModifier.NONE, InputMappings.toLegacy(input), category);
    }

    public KeyBinding116(String description, net.minecraftforge.client.settings.IKeyConflictContext context, InputMappings.Type type, int code, String category) {
        this(description, context, net.minecraftforge.client.settings.KeyModifier.NONE, type.getOrMakeInput(code), category);
    }

    public KeyBinding116(String description, net.minecraftforge.client.settings.IKeyConflictContext context, net.minecraftforge.client.settings.KeyModifier modifier,
                         InputMappings.Type type, int code, String category) {
        this(description, context, modifier, type.getOrMakeInput(code), category);
    }
}
