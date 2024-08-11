package com.michaelsebero.portium.mods107;

import com.michaelsebero.portium.PortiumConfig;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Opcodes;

import javax.annotation.Nullable;
import java.io.File;
import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Runs mods made for Minecraft Forge 1.7.10, installed in {@code mods/1.7.10}, on 1.12.2: each class of theirs is translated as it
 * loads ({@link Translator107}), their {@code @Mod} object is made and driven through 1.12's loading stages. Early work, made to run
 * Thaumcraft 4: see {@code mods107-unresolved.txt} in the reports folder for what is still missing.
 */
public final class Mods107 {

    public static final String FOLDER = "1.7.10";
    private static final Logger LOGGER = LogManager.getLogger("Portium/1.7.10");

    /** A mod found by its {@code @Mod} annotation. */
    private static final class LegacyMod {

        final String className;
        String modid = "?";
        String version = "?";
        final List<String[]> sidedProxies = new ArrayList<>();
        Object instance;

        LegacyMod(String className) {
            this.className = className;
        }
    }

    @Nullable
    private static LegacyLoader loader;
    private static final List<LegacyMod> mods = new ArrayList<>();

    /** The jar a 1.7.10 mod came in (by its id as it gave it), or null. */
    @Nullable
    public static File sourceOf(String modid) {
        if (loader == null) return null;
        for (LegacyMod mod : mods) {
            if (!mod.modid.equals(modid)) continue;
            for (File jar : JARS) {
                try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(jar)) {
                    if (zip.getEntry(mod.className + ".class") != null) return jar;
                } catch (java.io.IOException ignored) {
                }
            }
        }
        return null;
    }

    private static final List<File> JARS = new ArrayList<>();

    public static boolean active() {
        return loader != null;
    }

    /** Finds the mods and makes them; Portium's construction stage. */
    /** Whether the mods' own drawing code runs (PortiumConfig mods107Rendering, or -Dportium.mods107.render=true). */
    public static boolean rendering() {
        return PortiumConfig.compatibility.mods107Drawing || Boolean.getBoolean("portium.mods107.render");
    }

    public static void construct() {
        if (!PortiumConfig.compatibility.mods107) return;
        String devMods = System.getProperty("portium.mods107.mods");
        File dir = devMods != null ? new File(devMods) : new File(new File(gameDir(), "mods"), FOLDER);
        if (!dir.isDirectory() && !dir.mkdirs()) return;
        File[] found = dir.listFiles((parent, name) -> name.endsWith(".jar"));
        if (found == null || found.length == 0) return;
        List<File> jars = new ArrayList<>(Arrays.asList(found));
        Collections.sort(jars);
        try {
            loader = new LegacyLoader(Mods107.class.getClassLoader(), jars);
            JARS.addAll(jars);
        } catch (java.io.IOException e) {
            LOGGER.error("Couldn't read the mods in mods/{}", FOLDER, e);
            return;
        }
        for (String name : new ArrayList<>(loader.classNames())) {
            try {
                LegacyMod mod = scan(name);
                if (mod != null) mods.add(mod);
            } catch (java.io.IOException e) {
                LOGGER.warn("Couldn't read {}", name, e);
            }
        }
        installPack();
        if (Boolean.getBoolean("portium.mods107.audit")) loader.auditAll();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new com.michaelsebero.portium.mods107.shim.GameShims107.Events());
        if (FMLCommonHandler.instance().getSide().isClient()) {
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new com.michaelsebero.portium.mods107.client.ClientAssets107(
                    com.michaelsebero.portium.mods107.shim.GameShims107::registeredBlocks, com.michaelsebero.portium.mods107.shim.GameShims107::registeredItems));
        }
        // Baubles first: Thaumcraft depends on it.
        mods.sort((a, b) -> a.modid.equals("Baubles") ? -1 : b.modid.equals("Baubles") ? 1 : a.modid.compareTo(b.modid));
        for (LegacyMod mod : mods) {
            try {
                mod.instance = loader.loadClass(mod.className.replace('/', '.')).newInstance();
                injectInstance(mod);
                LOGGER.info("Constructed 1.7.10 mod {} {}", mod.modid, mod.version);
            } catch (ReflectiveOperationException | LinkageError e) {
                LOGGER.error("1.7.10 mod {} failed to construct", mod.modid, e);
            }
        }
    }

    /** Fills the mod's {@code @Mod.Instance} fields. */
    private static void injectInstance(LegacyMod mod) {
        for (Field field : mod.instance.getClass().getDeclaredFields()) {
            if (!field.isAnnotationPresent(net.minecraftforge.fml.common.Mod.Instance.class) || !field.getType().isInstance(mod.instance)) continue;
            try {
                field.setAccessible(true);
                field.set(java.lang.reflect.Modifier.isStatic(field.getModifiers()) ? null : mod.instance, mod.instance);
            } catch (ReflectiveOperationException e) {
                LOGGER.error("1.7.10 mod {}: couldn't set its instance", mod.modid, e);
            }
        }
    }

    /** Puts the mods' assets in the game's resource packs (the client only). */
    private static void installPack() {
        if (loader == null || !FMLCommonHandler.instance().getSide().isClient()) return;
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getMinecraft();
        ((com.michaelsebero.portium.mixin.client.MinecraftAccessor) minecraft).portium$getDefaultResourcePacks().add(
                new com.michaelsebero.portium.mods107.client.LegacyPack107(loader.assetDomains(), loader::assetPath, loader::assetStream));
    }

    public static void preInit(FMLPreInitializationEvent event) {
        if (Boolean.getBoolean("portium.mods107.diag")) {
            for (String c : new String[]{"Render107", "RenderLiving107", "RenderBiped107", "RenderItem107"}) {
                try {
                    Class.forName("com.michaelsebero.portium.mods107.adapter." + c);
                    LOGGER.info("diag {} loads", c);
                } catch (Throwable t) {
                    LOGGER.error("diag {} fails", c, t);
                }
            }
        }
        for (LegacyMod mod : mods) {
            com.michaelsebero.portium.mods107.shim.GameShims107.setCurrent(mod.modid);
            injectProxies(mod);
            dispatch(mod, net.minecraftforge.fml.common.Mod.EventHandler.class, event);
        }
        com.michaelsebero.portium.mods107.shim.ApiShims107.flushEggs();
    }

    public static void init(FMLInitializationEvent event) {
        if (FMLCommonHandler.instance().getSide().isClient()) com.michaelsebero.portium.mods107.adapter.Render107.fillPending();
        for (LegacyMod mod : mods) dispatch(mod, net.minecraftforge.fml.common.Mod.EventHandler.class, event);
        com.michaelsebero.portium.mods107.shim.ApiShims107.flushEggs();
    }

    public static void postInit(FMLPostInitializationEvent event) {
        for (LegacyMod mod : mods) dispatch(mod, net.minecraftforge.fml.common.Mod.EventHandler.class, event);
        com.michaelsebero.portium.mods107.shim.ApiShims107.flushSpawns();
        com.michaelsebero.portium.mods107.shim.ApiShims107.flushEggs();
    }

    /** A server lifecycle event (about to start, starting: the mods' commands, started, stopping, stopped). */
    public static void serverEvent(Object event) {
        for (LegacyMod mod : mods) dispatch(mod, net.minecraftforge.fml.common.Mod.EventHandler.class, event);
    }

    public static void loadComplete() {
        if (loader != null) Report107.write(new File(gameDir(), "portium-reports"));
    }

    /** Fills the mod's {@code @SidedProxy} fields with the proxy class for this side. */
    private static void injectProxies(LegacyMod mod) {
        if (mod.instance == null) return;
        boolean client = FMLCommonHandler.instance().getSide().isClient();
        for (String[] proxy : mod.sidedProxies) {
            String type = client ? proxy[1] : proxy[2];
            try {
                Class<?> owner = loader.loadClass(mod.className.replace('/', '.'));
                Field field = owner.getDeclaredField(proxy[0]);
                field.setAccessible(true);
                field.set(null, loader.loadClass(type).newInstance());
            } catch (ReflectiveOperationException | LinkageError e) {
                LOGGER.error("1.7.10 mod {}: couldn't make its proxy {}", mod.modid, type, e);
            }
        }
    }

    /** Calls the mod's {@code @Mod.EventHandler} methods that take this event. */
    private static void dispatch(LegacyMod mod, Class<? extends Annotation> annotation, Object event) {
        if (mod.instance == null) return;
        com.michaelsebero.portium.mods107.shim.GameShims107.setCurrent(mod.modid);
        for (Method method : mod.instance.getClass().getDeclaredMethods()) {
            if (!method.isAnnotationPresent(annotation) || method.getParameterTypes().length != 1 || !method.getParameterTypes()[0].isInstance(event)) continue;
            try {
                method.setAccessible(true);
                method.invoke(mod.instance, event);
            } catch (java.lang.reflect.InvocationTargetException e) {
                LOGGER.error("1.7.10 mod {}: {} failed on {}", mod.modid, method.getName(), event.getClass().getSimpleName(), e.getCause());
            } catch (ReflectiveOperationException | LinkageError e) {
                LOGGER.error("1.7.10 mod {}: {} failed on {}", mod.modid, method.getName(), event.getClass().getSimpleName(), e);
            }
        }
    }

    /** The mod a class is, if its raw bytes carry {@code cpw.mods.fml.common.Mod}. */
    @Nullable
    private static LegacyMod scan(String internal) throws java.io.IOException {
        LegacyMod[] result = new LegacyMod[1];
        new ClassReader(loader.raw(internal)).accept(new ClassVisitor(Opcodes.ASM5) {
            @Override
            public AnnotationVisitor visitAnnotation(String desc, boolean visible) {
                if (!desc.equals("Lcpw/mods/fml/common/Mod;")) return null;
                LegacyMod mod = new LegacyMod(internal);
                result[0] = mod;
                return new AnnotationVisitor(Opcodes.ASM5) {
                    @Override
                    public void visit(String name, Object value) {
                        if (name.equals("modid")) mod.modid = String.valueOf(value);
                        else if (name.equals("version")) mod.version = String.valueOf(value);
                    }
                };
            }

            @Override
            public FieldVisitor visitField(int access, String name, String desc, String signature, Object value) {
                return new FieldVisitor(Opcodes.ASM5) {
                    @Override
                    public AnnotationVisitor visitAnnotation(String annotation, boolean visible) {
                        if (!annotation.equals("Lcpw/mods/fml/common/SidedProxy;")) return null;
                        String[] proxy = {name, "", ""};
                        if (result[0] != null) result[0].sidedProxies.add(proxy);
                        else pending.put(internal + "." + name, proxy);
                        return new AnnotationVisitor(Opcodes.ASM5) {
                            @Override
                            public void visit(String key, Object val) {
                                if (key.equals("clientSide")) proxy[1] = String.valueOf(val);
                                else if (key.equals("serverSide")) proxy[2] = String.valueOf(val);
                            }
                        };
                    }
                };
            }

            private final Map<String, String[]> pending = new HashMap<>();

            @Override
            public void visitEnd() {
                if (result[0] != null) result[0].sidedProxies.addAll(pending.values());
            }
        }, ClassReader.SKIP_CODE);
        return result[0];
    }

    private static File gameDir() {
        return Loader.instance().getConfigDir().getParentFile();
    }

    private Mods107() {}
}
