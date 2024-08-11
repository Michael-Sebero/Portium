package com.michaelsebero.portium.mods116;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.SimpleVerifier;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * A development aid, run with {@code -Dportium.forge116.verify=true} once the mods are constructed: translates every
 * class in the 1.16 mod jars and checks each method's types as the JVM's verifier would, logging every class that
 * would fail to load (a value of one class where 1.12 wants another), instead of finding them one load at a time.
 */
final class ModernVerify {

    private static final Logger LOGGER = LogManager.getLogger("Portium/1.16.5");

    static void run(ModernClassLoader loader, Iterable<File> jars) {
        for (File jar : jars) {
            Set<String> problems = new TreeSet<>();
            Set<String> optional = new TreeSet<>();
            Set<String> mixins = new TreeSet<>();
            int classes = 0;
            try (JarFile zip = new JarFile(jar)) {
                Enumeration<JarEntry> entries = zip.entries();
                while (entries.hasMoreElements()) {
                    JarEntry entry = entries.nextElement();
                    if (!entry.getName().endsWith(".class") || entry.getName().startsWith("META-INF/")) continue;
                    byte[] bytes;
                    try (InputStream in = zip.getInputStream(entry)) {
                        bytes = readAll(in);
                    }
                    classes++;
                    try {
                        // A mixin class is never loaded as a class: its code goes into its targets (accessors are served,
                        // the rest are listed by ModernMixins as not applied), so verifying it alone says nothing.
                        if (isMixin(bytes)) {
                            mixins.add(entry.getName());
                            continue;
                        }
                        verify(loader, loader.translator().translate(bytes), problems, optional);
                    } catch (RuntimeException | LinkageError e) {
                        problems.add(entry.getName() + ": couldn't translate: " + e);
                    }
                }
            } catch (IOException e) {
                LOGGER.warn("Couldn't verify {}", jar.getName(), e);
            }
            LOGGER.info("Verified {} classes of {}: {} problems", classes - mixins.size(), jar.getName(), problems.size());
            for (String problem : problems) LOGGER.info("  verify {}", problem);
            if (!optional.isEmpty() || !mixins.isEmpty()) {
                LOGGER.info("  ({} methods are integrations with mods not installed, which load only with them; {} mixin classes not verified alone)",
                        optional.size(), mixins.size());
            }
            for (String each : optional) LOGGER.info("  optional {}", each);
        }
    }

    private static boolean isMixin(byte[] bytes) {
        boolean[] mixin = {false};
        new ClassReader(bytes).accept(new org.objectweb.asm.ClassVisitor(Opcodes.ASM5) {
            @Override
            public org.objectweb.asm.AnnotationVisitor visitAnnotation(String desc, boolean visible) {
                if ("Lorg/spongepowered/asm/mixin/Mixin;".equals(desc)) mixin[0] = true;
                return null;
            }
        }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return mixin[0];
    }

    /** A class (dotted name) of another mod that isn't installed: not the game's, Forge's, Portium's, a library's, and not found. */
    private static boolean absentMod(ModernClassLoader loader, String name) {
        for (String prefix : new String[] {"net.minecraft.", "net.minecraftforge.", "com.mojang.", "com.michaelsebero.", "forge116.", "mc116.", "java.",
                "javax.", "com.google.", "org.apache.", "org.objectweb.", "io.netty.", "it.unimi.", "org.lwjgl."}) {
            if (name.startsWith(prefix)) return false;
        }
        try {
            Class.forName(name, false, loader);
            return false;
        } catch (ClassNotFoundException e) {
            return true;
        } catch (LinkageError e) {
            return false;
        }
    }

    private static final java.util.regex.Pattern NOT_FOUND = java.util.regex.Pattern.compile("ClassNotFoundException: ([\\w.$]+)");

    /** The JVM's verifier: a value of any reference type goes where an interface is wanted (arrays of them too). */
    private static final class JvmVerifier extends SimpleVerifier {
        JvmVerifier(Type self, Type superType, List<Type> interfaces, boolean isInterface) {
            super(Opcodes.ASM5, self, superType, interfaces, isInterface);
        }

        @Override
        protected boolean isAssignableFrom(Type to, Type from) {
            if (to.equals(from)) return true;
            // Reference arrays are compared by their elements; an interface element (or target) takes any object type.
            Type target = to;
            Type value = from;
            while (target.getSort() == Type.ARRAY && value.getSort() == Type.ARRAY) {
                target = Type.getType(target.getDescriptor().substring(1));
                value = Type.getType(value.getDescriptor().substring(1));
            }
            if (target.getSort() == Type.OBJECT && value.getSort() == Type.OBJECT && isInterface(target)) return true;
            return super.isAssignableFrom(to, from);
        }
    }

    private static void verify(ModernClassLoader loader, byte[] bytes, Set<String> problems, Set<String> optional) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.SKIP_FRAMES);
        Type self = Type.getObjectType(node.name);
        Type superType = node.superName == null ? null : Type.getObjectType(node.superName);
        List<Type> interfaces = new ArrayList<>();
        for (String name : node.interfaces) interfaces.add(Type.getObjectType(name));
        boolean isInterface = (node.access & Opcodes.ACC_INTERFACE) != 0;
        for (MethodNode method : node.methods) {
            if (method.instructions.size() == 0) continue;
            SimpleVerifier verifier = new JvmVerifier(self, superType, interfaces, isInterface);
            verifier.setClassLoader(loader);
            try {
                new Analyzer<BasicValue>(verifier).analyze(node.name, method);
            } catch (Exception | LinkageError e) {
                String message = String.valueOf(e.getMessage());
                Throwable cause = e.getCause();
                if (cause != null && cause != e) message += " (" + cause + ")";
                String line = node.name + "." + method.name + method.desc + ": " + message.replace('\n', ' ');
                java.util.regex.Matcher missing = NOT_FOUND.matcher(message);
                if (missing.find() && absentMod(loader, missing.group(1))) optional.add(line);
                else problems.add(line);
            }
        }
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        for (int read; (read = in.read(buffer)) > 0; ) out.write(buffer, 0, read);
        return out.toByteArray();
    }

    private ModernVerify() {}
}
