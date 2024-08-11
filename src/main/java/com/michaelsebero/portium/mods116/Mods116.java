package com.michaelsebero.portium.mods116;

import com.michaelsebero.portium.Portium;
import com.michaelsebero.portium.PortiumConfig;
import com.michaelsebero.portium.modern.flat.Flattening;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.LoaderException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nullable;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Runs mods made for Minecraft Forge 1.13.2, installed in {@code mods/1.13.2}, on 1.12.2. They run on Forge 1.13.2's
 * own mod loader, event bus and APIs, loaded beside Forge 1.12.2 by {@link ModernClassLoader}, with Minecraft 1.13.2's
 * own classes for those 1.12 lacks; Portium's glue ({@code modern.host}) drives Forge 1.13's loading stages from
 * 1.12's and passes 1.12's events on.
 */
public final class Mods116 {

    public static final String FOLDER = "1.16.5";
    private static final Logger LOGGER = LogManager.getLogger("Portium/1.16.5");
    private static final String GLUE = "META-INF/portium/portium-forge116.jar";

    @Nullable
    private static IModernHost host;
    private static final Map<String, File> dataPacks = new LinkedHashMap<>();
    private static final List<Map<String, String>> descriptions = new ArrayList<>();
    private static boolean registriesCreated;

    /** Whether any 1.16.5 mod is loaded (a host is up). */
    public static boolean active() {
        return host != null;
    }

    /** Finds and constructs the 1.13 mods; Portium's construction stage. */
    public static void construct() {
        if (!PortiumConfig.compatibility.mods116) {
            LOGGER.info("Loading 1.16.5 mods is switched off in Portium's config; ignoring mods/{}", FOLDER);
            return;
        }
        File gameDir = gameDir();
        // A development aid: another folder of 1.16.5 mods (a test corpus), instead of mods/1.16.5.
        String devMods = System.getProperty("portium.forge116.mods");
        File dir = devMods != null ? new File(devMods) : new File(new File(gameDir, "mods"), FOLDER);
        if (!dir.isDirectory() && !dir.mkdirs()) return;
        File[] found = dir.listFiles((parent, name) -> name.endsWith(".jar"));
        if (found == null || found.length == 0) return;
        List<File> jars = new ArrayList<>(Arrays.asList(found));
        Collections.sort(jars);
        List<File> runtime = new ArrayList<>();
        File minecraftJar;
        int missing = ModernRuntime.missing(gameDir);
        if (missing > 0) {
            LOGGER.info("First launch with 1.16.5 mods: downloading {} file(s) of Forge {} and Minecraft 1.16.5 into portium/forge-1.16.5. "
                    + "This can take a few minutes; later launches skip it.", missing, ModernRuntime.FORGE);
        }
        String title = "Portium: setting up Minecraft 1.16.5 for " + jars.size() + " mod(s)" + (missing > 0 ? " (first launch, this may take a while)" : "");
        try (com.michaelsebero.portium.util.Progress progress = com.michaelsebero.portium.util.Progress.start(title, 4)) {
            progress.step("Preparing Portium's 1.16.5 glue");
            runtime.addAll(glue(gameDir));
            progress.step(missing > 0 ? "Downloading Forge " + ModernRuntime.FORGE + "'s libraries" : "Checking Forge " + ModernRuntime.FORGE + "'s libraries");
            runtime.addAll(ModernRuntime.resolve(gameDir));
            progress.step(missing > 0 ? "Downloading Minecraft 1.16.5" : "Checking Minecraft 1.16.5");
            File[] minecraft = ModernRuntime.resolveMinecraft(gameDir);
            minecraftJar = minecraft[0];
            progress.step("Reading Minecraft 1.16.5");
            ModernNatives natives = new ModernNatives(minecraft[0], minecraft[1]);
            ModernClassLoader loader = new ModernClassLoader(Mods116.class.getClassLoader(), runtime, jars, natives, new ModernMappings(srgMcp()));
            ModernHooks.loader = loader;
            ModernHooks.translator = loader.translator();
            Flattening.setNames(loader.translator().registeredNames("net/minecraft/init/Blocks"), loader.translator().registeredNames("net/minecraft/init/Items"));
            if (Boolean.getBoolean("portium.forge116.audit")) ModernAudit.run(loader, jars);
            ModernRegistries.createMissing(loader);
            // A development aid: scan the mods (audit, verify) without constructing them, and stop.
            if (Boolean.getBoolean("portium.forge116.scanOnly")) {
                if (Boolean.getBoolean("portium.forge116.verify")) ModernVerify.run(loader, jars);
                LOGGER.info("Scan finished; stopping");
                net.minecraftforge.fml.common.FMLCommonHandler.instance().exitJava(0, true);
            }
            host = (IModernHost) loader.loadClass("com.michaelsebero.portium.mods116.host.ModernHost").newInstance();
        } catch (IOException | ReflectiveOperationException e) {
            throw new LoaderException("Couldn't set up Forge " + ModernRuntime.FORGE + " and Minecraft 1.16.5 for the mods in mods/" + FOLDER
                    + ". Their files are downloaded the first time; check the connection, or remove those mods.", e);
        }
        for (File file : runtime) {
            if (file.getName().startsWith("forge-") && file.getName().endsWith("-universal.jar")) dataPacks.put("mod/forge", file);
        }
        for (File jar : jars) dataPacks.put("mod/" + jar.getName().replaceFirst("\\.jar$", ""), jar);
        ModernDimensions116.read(jars);
        Portium.proxy.addModernResources(jars, minecraftJar);
        ((ModernClassLoader) ModernHooks.loader).mixins().runPlugins(ModernHooks.loader);
        List<String> mods = run(() -> host.construct(jars));
        LOGGER.info("Loaded {} Forge {} mod(s): {}", mods.size(), ModernRuntime.FORGE, String.join(", ", mods));
        if (Boolean.getBoolean("portium.forge116.verify")) ModernVerify.run((ModernClassLoader) ModernHooks.loader, jars);
        descriptions.addAll(host.describeMods());
        MinecraftForge.EVENT_BUS.register(new ModernEvents(host));
        if (net.minecraftforge.fml.common.FMLCommonHandler.instance().getSide().isClient()) MinecraftForge.EVENT_BUS.register(new ModernClientEvents(host));
        net.minecraftforge.fml.common.registry.GameRegistry.registerWorldGenerator(new ModernWorldGen116(), 100);
    }

    /** Posts a Forge 1.16 event by its key (see {@link IModernHost#postEvent}); null without 1.16 mods. */
    @Nullable
    public static Object postEvent(String name, Object... arguments) {
        return host == null ? null : host.postEvent(name, arguments);
    }

    /** 1.16 mods' features for a chunk 1.12 populates (see {@link ModernWorldGen116}). */
    static void generateFeatures(Object world, String biome, int chunkX, int chunkZ, long seed) {
        if (host != null) host.generateFeatures(world, biome, chunkX, chunkZ, seed);
    }

    public static void preInit() {
        createRegistries();
    }

    /** Forge 1.12 creates its registries just before pre-initialisation; 1.13 mods may add theirs then. */
    /** Before 1.12 draws the world's first block layer (the frame's start for 1.16's render libraries). */
    /** Client sections whose light changed since the last frame (1.12's notifyLightSet; see MixinWorldLight116). */
    private static final java.util.Set<Long> LIGHT_SECTIONS = new java.util.HashSet<>();

    /** A section position packed (x and z 24 bits, y 16), Portium's own: 1.12's and 1.16's BlockPos longs differ. */
    public static long section(int x, int y, int z) {
        return ((long) x & 0xFFFFFFL) << 40 | ((long) z & 0xFFFFFFL) << 16 | ((long) y & 0xFFFFL);
    }

    public static int sectionX(long packed) {
        return (int) (packed << 0 >> 40);
    }

    public static int sectionZ(long packed) {
        return (int) (packed << 24 >> 40);
    }

    public static int sectionY(long packed) {
        return (int) (packed << 48 >> 48);
    }

    public static void lightChanged(net.minecraft.util.math.BlockPos pos) {
        if (host != null) LIGHT_SECTIONS.add(section(pos.getX() >> 4, pos.getY() >> 4, pos.getZ() >> 4));
    }

    public static void beginFrame() {
        if (host != null && !LIGHT_SECTIONS.isEmpty()) {
            java.util.List<Long> sections = new java.util.ArrayList<>(LIGHT_SECTIONS);
            LIGHT_SECTIONS.clear();
            host.lightChanged(sections);
        }
        if (host != null) host.beginFrame();
    }

    /** After 1.12 draws one block layer of the world: 1.16's render libraries draw theirs (contraptions). */
    public static void renderLayer(int layer, double cameraX, double cameraY, double cameraZ) {
        if (host != null) host.renderLayer(layer, cameraX, cameraY, cameraZ);
    }

    /** After 1.12 reloads its chunk renderers. */
    public static void reloadRenderers() {
        if (host != null) host.reloadRenderers();
    }

    /** After a data pack (re)load: the 1.16 mods' recipe manager reads the packs again. */
    public static void dataReloaded() {
        if (host == null) return;
        run(host::dataReloaded);
        com.michaelsebero.portium.datapack.DataPackManager packs = com.michaelsebero.portium.datapack.DataPackManager.get();
        if (packs != null) postEvent("data_reload", new DataResources116(packs), new net.minecraft.profiler.Profiler());
        postEvent("tags_updated");
    }

    public static void createRegistries() {
        if (host == null || registriesCreated) return;
        registriesCreated = true;
        run(host::createRegistries);
    }

    public static void init() {
        if (host != null) run(host::setup);
        if (host != null) com.michaelsebero.portium.mods116.shim.PotionMixes116.convert();
    }

    public static void postInit() {
        if (host != null) run(host::interModComms);
        if (host != null) ModernDimensions116.register();
    }

    public static void loadComplete() {
        if (host != null) run(host::complete);
    }

    /** A 1.12 server is about to start: 1.13 mods' server configs load from its world. */
    public static void serverAboutToStart(MinecraftServer server) {
        if (host != null) run(() -> host.serverAboutToStart(server));
    }

    /**
     * Whether a data pack recipe's Forge 1.13 {@code conditions} hold (as Forge 1.13 checks before loading a recipe);
     * true without 1.13 mods, whose Forge evaluates them.
     */
    public static boolean conditionsMet(com.google.gson.JsonObject recipe) {
        if (host == null || !recipe.has("conditions")) return true;
        try {
            return host.conditionsMet(recipe);
        } catch (RuntimeException | LinkageError e) {
            LOGGER.warn("Couldn't check a recipe's conditions", e);
            return true;
        }
    }

    public static void serverStarting(MinecraftServer server) {
        if (host != null) com.michaelsebero.portium.mods116.shim.PotionMixes116.convert();
        if (host != null) run(() -> host.serverStarting(server));
    }

    public static void serverStarted(MinecraftServer server) {
        if (host != null) run(() -> host.serverStarted(server));
    }

    public static void serverStopping(MinecraftServer server) {
        if (host != null) run(() -> host.serverStopping(server));
        if (host != null) host.resetFeatures();
    }

    public static void serverStopped(MinecraftServer server) {
        if (host != null) run(() -> host.serverStopped(server));
    }

    /** For the glue: whether Forge 1.12 has loaded a mod. */
    public static boolean isLegacyModLoaded(String modId) {
        return Loader.isModLoaded(modId);
    }

    /** For the glue: the running server, if any. */
    @Nullable
    public static MinecraftServer currentServer() {
        return FMLCommonHandler.instance().getMinecraftServerInstance();
    }

    /** The game directory; a dedicated server may not name one, and runs in it. */
    public static File gameDir() {
        return Launch.minecraftHome != null ? Launch.minecraftHome : new File(".");
    }

    /** For the glue: where a server keeps its worlds' 1.13 server configs, {@code serverconfig} in its world folder. */
    public static Path serverConfigDir(MinecraftServer server) {
        File folder = server.getActiveAnvilConverter().getFile(server.getFolderName(), "serverconfig");
        if (!folder.isDirectory() && !folder.mkdirs()) LOGGER.warn("Couldn't make {}", folder);
        return folder.toPath();
    }

    /**
     * The jars whose {@code data} folders are built-in data packs, as Forge 1.13 makes every mod a data pack: the
     * 1.13 mods, and Forge 1.13 itself for its {@code forge} tags. Keyed by pack id.
     */
    /** Minecraft 1.16.5's client jar, downloaded the first time it's needed (Portium imports its textures). */
    public static File minecraftJar() throws IOException {
        return ModernRuntime.minecraftJar(gameDir());
    }

    public static Map<String, File> dataPackJars() {
        return Collections.unmodifiableMap(dataPacks);
    }

    /** The 1.13 mods, for 1.12's mod list (see {@link IModernHost#describeMods}). */
    public static List<Map<String, String>> descriptions() {
        return Collections.unmodifiableList(descriptions);
    }

    /** For the glue: whether this is the physical client. */
    public static boolean isClient() {
        // The headless checker (tools/verify116) runs without FML: it says which side.
        String side = System.getProperty("portium.headless.side");
        if (side != null) return side.equals("client");
        return FMLCommonHandler.instance().getSide().isClient();
    }

    /** For the glue: whether Minecraft runs with MCP names, as in a development environment. */
    public static boolean isDevelopment() {
        // The headless checker runs with MCP names, unless told to check as production runs (SRG names).
        if (System.getProperty("portium.headless.side") != null) return !Boolean.getBoolean("portium.headless.production");
        Object deobfuscated = Launch.blackboard.get("fml.deobfuscatedEnvironment");
        return deobfuscated instanceof Boolean && (Boolean) deobfuscated;
    }

    /** For the glue: the dedicated server, if this is one. */
    @Nullable
    public static DedicatedServer dedicatedServer() {
        return isClient() ? null : (DedicatedServer) FMLCommonHandler.instance().getMinecraftServerInstance();
    }

    private static void run(Runnable stage) {
        run(() -> {
            stage.run();
            return null;
        });
    }

    private static <T> T run(java.util.function.Supplier<T> stage) {
        try {
            return stage.get();
        } catch (RuntimeException | LinkageError e) {
            throw new LoaderException("A Forge " + ModernRuntime.FORGE + " mod failed to load: " + e.getMessage(), e);
        }
    }

    /** Portium's glue: classes directories in a development environment, else a jar inside Portium's. */
    private static List<File> glue(File gameDir) throws IOException {
        String classes = System.getProperty("portium.forge116.classes");
        List<File> files = new ArrayList<>();
        if (classes != null) {
            for (String path : classes.split(File.pathSeparator)) files.add(new File(path));
            return files;
        }
        File jar = new File(gameDir, "portium/forge-1.16.5/portium-forge116.jar");
        Files.createDirectories(jar.getParentFile().toPath());
        try (InputStream in = Mods116.class.getClassLoader().getResourceAsStream(GLUE)) {
            if (in == null) throw new IOException(GLUE + " is missing from Portium's jar");
            Files.copy(in, jar.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        files.add(jar);
        return files;
    }

    @Nullable
    private static File srgMcp() throws IOException {
        if (!isDevelopment()) return null;
        String path = System.getProperty("portium.modern.srgMcp");
        if (path == null || !new File(path).isFile()) throw new IOException("Set portium.modern.srgMcp to Forge's srg-mcp.srg to run 1.16.5 mods in a development environment");
        return new File(path);
    }

    private Mods116() {}
}
