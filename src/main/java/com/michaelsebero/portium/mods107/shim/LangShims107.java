package com.michaelsebero.portium.mods107.shim;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Translations 1.7.10 mods added in code (LanguageRegistry107), kept for anything that asks after them. */
public final class LangShims107 {

    private static final Map<String, String> ADDED = new ConcurrentHashMap<>();

    public static void add(String key, String value) {
        ADDED.put(key, value);
    }

    public static Map<String, String> added() {
        return ADDED;
    }

    private LangShims107() {}
}
