package com.michaelsebero.portium.mods107;

import org.apache.logging.log4j.LogManager;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Map;
import java.util.TreeMap;

/** What 1.7.10 mods use that 1.12 (with Portium's redirects) doesn't have, listed once each with how many uses: the layer's worklist. */
final class Report107 {

    private static final Map<String, Integer> MISSING_CLASSES = new TreeMap<>();
    private static final Map<String, Integer> MISSING_MEMBERS = new TreeMap<>();

    static synchronized void missingClass(String name) {
        MISSING_CLASSES.merge(name, 1, Integer::sum);
    }

    static synchronized void missingMember(String owner, String name, String desc) {
        MISSING_MEMBERS.merge(owner + "." + name + desc, 1, Integer::sum);
    }

    static synchronized void write(File dir) {
        if (!dir.isDirectory() && !dir.mkdirs()) return;
        File file = new File(dir, "mods107-unresolved.txt");
        try (PrintWriter out = new PrintWriter(file, "UTF-8")) {
            out.println("# 1.7.10 mods' references that 1.12 lacks. Classes: " + MISSING_CLASSES.size() + ", members: " + MISSING_MEMBERS.size());
            for (Map.Entry<String, Integer> e : MISSING_CLASSES.entrySet()) out.println("class " + e.getKey() + " x" + e.getValue());
            for (Map.Entry<String, Integer> e : MISSING_MEMBERS.entrySet()) out.println("member " + e.getKey() + " x" + e.getValue());
        } catch (IOException e) {
            LogManager.getLogger("Portium/1.7.10").warn("Couldn't write {}", file, e);
        }
        LogManager.getLogger("Portium/1.7.10").info("1.7.10 references 1.12 lacks: {} classes, {} members (see {})", MISSING_CLASSES.size(), MISSING_MEMBERS.size(), file);
    }

    private Report107() {}
}
