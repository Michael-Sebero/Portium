package com.michaelsebero.portium.mods107;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.security.CodeSource;
import java.security.ProtectionDomain;
import java.security.cert.Certificate;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/** Loads 1.7.10 mods' classes, each translated to 1.12 as it's defined; other classes are the game's. */
final class LegacyLoader extends ClassLoader {

    static {
        registerAsParallelCapable();
    }

    private final List<JarFile> jars = new ArrayList<>();
    private final List<ProtectionDomain> domains = new ArrayList<>();
    private final Set<String> names = new HashSet<>();
    private final Translator107 translator;
    /** The mods' assets by lower-cased path ("assets/thaumcraft/lang/en_us.lang"), for packs that match what 1.12 asks for in lower case. */
    private final java.util.Map<String, String> assets = new java.util.HashMap<>();
    private final Set<String> assetDomains = new HashSet<>();

    LegacyLoader(ClassLoader parent, List<File> files) throws IOException {
        super(parent);
        for (File file : files) {
            JarFile jar = new JarFile(file, false);
            this.jars.add(jar);
            this.domains.add(new ProtectionDomain(new CodeSource(file.toURI().toURL(), (Certificate[]) null), null));
            for (Enumeration<JarEntry> entries = jar.entries(); entries.hasMoreElements(); ) {
                String entry = entries.nextElement().getName();
                if (entry.endsWith(".class")) this.names.add(entry.substring(0, entry.length() - 6));
                else if (entry.startsWith("assets/") && !entry.endsWith("/")) {
                    this.assets.putIfAbsent(entry.toLowerCase(java.util.Locale.ROOT), entry);
                    int slash = entry.indexOf('/', 7);
                    if (slash > 0) this.assetDomains.add(entry.substring(7, slash).toLowerCase(java.util.Locale.ROOT));
                }
            }
        }
        this.translator = new Translator107(parent, this.names);
        this.translator.setRaw(name -> {
            try {
                return raw(name);
            } catch (IOException e) {
                return null;
            }
        });
    }

    Set<String> assetDomains() {
        return this.assetDomains;
    }

    /** An asset's real path in the mods, or null ({@code path} as 1.12 asks, any case). */
    String assetPath(String domain, String path) {
        return this.assets.get(("assets/" + domain + "/" + path).toLowerCase(java.util.Locale.ROOT));
    }

    InputStream assetStream(String realPath) {
        return getResourceAsStream(realPath);
    }

    /** A mod class translated, without defining it (for the headless checker), or null if it isn't one. */
    byte[] translated(String internal) throws IOException {
        for (JarFile jar : this.jars) {
            JarEntry entry = jar.getJarEntry(internal + ".class");
            if (entry != null) return this.translator.translate(read(jar.getInputStream(entry)));
        }
        return null;
    }

    Translator107 translator() {
        return this.translator;
    }

    Set<String> classNames() {
        return this.names;
    }

    /** Translates every class without defining it, to list what 1.12 lacks for all of them (a development aid). */
    void auditAll() {
        int failed = 0;
        for (String name : new java.util.TreeSet<>(this.names)) {
            if (name.startsWith("codechicken/") || name.startsWith("truetyper/")) continue;
            try {
                this.translator.translate(raw(name));
            } catch (IOException | RuntimeException e) {
                failed++;
                org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").warn("Couldn't translate {}", name, e);
            }
        }
        if (failed > 0) org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").warn("{} class(es) failed to translate", failed);
    }

    /** A class's bytes as the mod's jar has them. */
    byte[] raw(String internal) throws IOException {
        for (JarFile jar : this.jars) {
            JarEntry entry = jar.getJarEntry(internal + ".class");
            if (entry != null) return read(jar.getInputStream(entry));
        }
        throw new IOException("No class " + internal);
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        synchronized (getClassLoadingLock(name)) {
            Class<?> loaded = findLoadedClass(name);
            if (loaded == null) {
                String internal = name.replace('.', '/');
                if (this.names.contains(internal) || this.translator.hasGenerated(internal)) {
                    loaded = findClass(name);
                } else {
                    return super.loadClass(name, resolve);
                }
            }
            if (resolve) resolveClass(loaded);
            return loaded;
        }
    }

    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        String internal = name.replace('.', '/');
        if (this.translator.hasGenerated(internal)) {
            try {
                byte[] bytes = Translator107.forSide(this.translator.generate(internal));
                if (Boolean.getBoolean("portium.mods107.dump")) {
                    File out = new File(System.getProperty("portium.mods107.dump.dir", "portium-dump107"), internal + ".class");
                    out.getParentFile().mkdirs();
                    java.nio.file.Files.write(out.toPath(), bytes);
                }
                return defineClass(name, bytes, 0, bytes.length, this.domains.get(0));
            } catch (IOException e) {
                throw new ClassNotFoundException(name, e);
            }
        }
        for (int i = 0; i < this.jars.size(); i++) {
            JarEntry entry = this.jars.get(i).getJarEntry(internal + ".class");
            if (entry == null) continue;
            try {
                byte[] bytes = this.translator.translate(read(this.jars.get(i).getInputStream(entry)));
                if (Boolean.getBoolean("portium.mods107.dump")) {
                    File out = new File(System.getProperty("portium.mods107.dump.dir", "portium-dump107"), internal + ".class");
                    out.getParentFile().mkdirs();
                    java.nio.file.Files.write(out.toPath(), bytes);
                }
                return defineClass(name, bytes, 0, bytes.length, this.domains.get(i));
            } catch (IOException e) {
                throw new ClassNotFoundException(name, e);
            }
        }
        throw new ClassNotFoundException(name);
    }

    @Override
    public URL getResource(String name) {
        for (int i = 0; i < this.jars.size(); i++) {
            JarEntry entry = this.jars.get(i).getJarEntry(name);
            if (entry != null) {
                try {
                    return new URL("jar:" + new File(this.jars.get(i).getName()).toURI().toURL() + "!/" + name);
                } catch (IOException ignored) {
                }
            }
        }
        return super.getResource(name);
    }

    @Override
    public InputStream getResourceAsStream(String name) {
        for (JarFile jar : this.jars) {
            JarEntry entry = jar.getJarEntry(name);
            if (entry != null) {
                try {
                    return jar.getInputStream(entry);
                } catch (IOException ignored) {
                }
            }
        }
        return super.getResourceAsStream(name);
    }

    private static byte[] read(InputStream in) throws IOException {
        try (InputStream stream = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int n; (n = stream.read(buffer)) > 0; ) out.write(buffer, 0, n);
            return out.toByteArray();
        }
    }
}
