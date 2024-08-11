package com.michaelsebero.portium.mods107.api;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

/**
 * FML 1.7.10's {@code LanguageRegistry}: translations added in code (Ars Magica 2 names its enchantments and some
 * items so). English ones go into the game's translations as they're added; others are ignored (1.12 reads languages
 * from the mods' lang files).
 */
public class LanguageRegistry107 {

    private static final LanguageRegistry107 INSTANCE = new LanguageRegistry107();

    public static LanguageRegistry107 instance() {
        return INSTANCE;
    }

    public void addStringLocalization(String key, String value) {
        addStringLocalization(key, "en_US", value);
    }

    public void addStringLocalization(String key, String lang, String value) {
        if (key == null || value == null || (lang != null && !lang.equalsIgnoreCase("en_US"))) return;
        String line = key + "=" + value.replace("\n", "\\n") + "\n";
        try {
            net.minecraft.util.text.translation.LanguageMap.inject(new ByteArrayInputStream(line.getBytes(StandardCharsets.UTF_8)));
        } catch (RuntimeException ignored) {
        }
        com.michaelsebero.portium.mods107.shim.LangShims107.add(key, value);
    }

    /** {@code LanguageRegistry.addName(object, name)} (static in 1.7.10). */
    public static void addName(Object object, String name) {
        INSTANCE.addNameForObject(object, "en_US", name);
    }

    /** {@code addNameForObject(item, block or stack, lang, name)}: its translation key's ".name". */
    public void addNameForObject(Object object, String lang, String name) {
        if (lang != null && !lang.equalsIgnoreCase("en_US")) return;
        String key = null;
        if (object instanceof ItemStack) key = ((ItemStack) object).getTranslationKey();
        else if (object instanceof Item) key = ((Item) object).getTranslationKey();
        else if (object instanceof Block) key = ((Block) object).getTranslationKey();
        if (key != null) addStringLocalization(key + ".name", name);
    }


}
