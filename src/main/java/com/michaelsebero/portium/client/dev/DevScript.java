package com.michaelsebero.portium.client.dev;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.GuiModList;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Locale;

/**
 * A development aid for testing in the client without touching the desktop's mouse or keyboard. With
 * {@code -Dportium.dev.script=<file>} (and {@code -Dportium.dev.world=<save folder>}, and {@code -Dportium.dev.fresh=true}
 * to start it over as a new flat world, or a default one with {@code -Dportium.dev.seed=<seed>}), the client opens the world and
 * runs the file's lines once the player is in it, one per tick unless told to wait:
 * <pre>
 * cmd /time set day           a chat command, as the player
 * look 0 45                   face yaw and pitch
 * slot 2                      select a hotbar slot (0-8)
 * use 10 64 10 up             right-click a block's face, as the mouse would
 * wait 40                     wait some ticks
 * shot name                   save screenshots/name.png
 * gui mods / gui close         open Forge's mod list, or close the open screen
 * gui video                   open the video settings
 * gui title                   open the title screen
 * gui create                  open the Create World screen
 * scroll 100                  scroll the open screen's list
 * blend 2                     set the Biome Blend radius (0-7), as its slider does, and save the options
 * state                       log whether the player sleeps, and where
 * fluids [radius]             log the fluid blocks around the player (client and server)
 * eyes                        log the player's eye height, pose, rotation and crosshair target (client and server)
 * biome                       log the biome at the player, the block under them and the fog colour
 * translate key               log a translation key's text, as the client and the server have it
 * log text                    write to the log
 * quit                        close the game
 * </pre>
 */
public final class DevScript {

    private static final Logger LOGGER = LogManager.getLogger("Portium/DevScript");

    private final Deque<String> lines;
    private final String world;
    private boolean loading;
    private int waiting;

    private DevScript(List<String> lines, String world) {
        this.lines = new ArrayDeque<>(lines);
        this.world = world;
    }

    /** Starts the script named by the system property, if any. */
    public static void install() {
        String script = System.getProperty("portium.dev.script");
        String world = System.getProperty("portium.dev.world");
        if (script == null || world == null) return;
        try {
            MinecraftForge.EVENT_BUS.register(new DevScript(Files.readAllLines(new File(script).toPath(), StandardCharsets.UTF_8), world));
            LOGGER.info("Running {} in world {}", script, world);
        } catch (IOException e) {
            LOGGER.error("Couldn't read {}", script, e);
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) {
            String screen = mc.currentScreen == null ? "none" : mc.currentScreen.getClass().getName();
            if (!screen.equals(this.lastScreen)) {
                LOGGER.info("  waiting on screen {}", screen);
                this.lastScreen = screen;
            }
            // Portium's notice of 1.13 mod problems: they're in the log already.
            if (mc.currentScreen instanceof com.michaelsebero.portium.modern.client.ModernFailureScreen) {
                ((com.michaelsebero.portium.modern.client.ModernFailureScreen) mc.currentScreen).proceed();
                return;
            }
            if (!this.loading && mc.currentScreen instanceof GuiMainMenu) {
                this.loading = true;
                // A fresh world: deleted, then made again flat, in creative, with cheats.
                WorldSettings settings = null;
                if (Boolean.getBoolean("portium.dev.fresh")) {
                    mc.getSaveLoader().deleteWorldDirectory(this.world);
                    String seed = System.getProperty("portium.dev.seed");
                    settings = seed == null ? new WorldSettings(0L, GameType.CREATIVE, false, false, WorldType.FLAT).enableCommands()
                            : new WorldSettings(Long.parseLong(seed), GameType.CREATIVE, true, false, WorldType.DEFAULT).enableCommands();
                }
                mc.launchIntegratedServer(this.world, this.world, settings);
            }
            return;
        }
        if (this.pondering > 0) {
            // A hovered item's tooltip, built each tick as a screen builds it while the mouse is over the item.
            net.minecraft.client.gui.GuiScreen screen = mc.currentScreen != null ? mc.currentScreen : new net.minecraft.client.gui.GuiScreen() {};
            if (mc.currentScreen == null) screen.setWorldAndResolution(mc, 400, 300);
            try {
                if (this.pondering % 10 == 1) run(mc, "static com.simibubi.create.foundation.ponder.PonderTooltipHandler deferTick holdWProgress");
                if (this.pondering % 10 == 1) run(mc, "static com.simibubi.create.foundation.utility.AnimationTickHolder ticks paused_ticks");
                List<String> lines = screen.getItemToolTip(this.ponderStack);
                if (--this.pondering == 0 || this.pondering % 10 == 0) {
                    LOGGER.info("  hovering {}: {} (W down for newer mods: {})", this.ponderStack, lines.subList(Math.max(0, lines.size() - 2), lines.size()),
                            com.michaelsebero.portium.modern.client.ModernKeys.isKeyDown(87));
                    run(mc, "static com.simibubi.create.foundation.ponder.PonderTooltipHandler deferTick subject holdWProgress hoveredStack trackingStack");
                }
            } catch (RuntimeException | LinkageError e) {
                LOGGER.error("  hovering {} failed", this.ponderStack, e);
                this.pondering = 0;
            }
            if (this.pondering == 0) com.michaelsebero.portium.modern.client.ModernKeys.hold(org.lwjgl.input.Keyboard.KEY_W, false);
        }
        if (this.held != null) {
            if (this.heldTicks-- > 0) {
                net.minecraft.client.settings.KeyBinding.setKeyBindState(this.held.getKeyCode(), true);
            } else {
                net.minecraft.client.settings.KeyBinding.setKeyBindState(this.held.getKeyCode(), false);
                this.held = null;
            }
        }
        if (this.waiting > 0) {
            this.waiting--;
            return;
        }
        String line = this.lines.poll();
        if (line == null) return;
        line = line.trim();
        if (this.release != null) {
            net.minecraft.client.settings.KeyBinding.setKeyBindState(this.release.getKeyCode(), false);
            this.release = null;
        }
        if (line.isEmpty() || line.startsWith("#")) return;
        try {
            run(mc, line);
        } catch (RuntimeException e) {
            LOGGER.error("Script line failed: {}", line, e);
        }
    }

    /** Every message the player gets, action bar included, so a script's outcome shows in the log. */
    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent event) {
        LOGGER.info("  [{}] {}", event.getType(), event.getMessage().getUnformattedText());
    }

    private String lastScreen = "";

    /** A position from three coordinates, each absolute or relative to the player's block ({@code ~}, {@code ~2}). */
    /** Runs on the integrated server's thread and waits for it. */
    private static void onServer(Minecraft mc, Runnable task) {
        net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
        if (server == null) return;
        try {
            server.callFromMainThread(java.util.concurrent.Executors.callable(task)).get();
        } catch (InterruptedException | java.util.concurrent.ExecutionException e) {
            LOGGER.warn("  on the server: {}", e.toString(), e);
        }
    }

    /** The fluid blocks around a position: offset from it, block and level. */
    private static String fluidsAround(net.minecraft.world.World world, BlockPos center, int r) {
        StringBuilder out = new StringBuilder();
        for (BlockPos pos : BlockPos.getAllInBox(center.add(-r, -r, -r), center.add(r, r, r))) {
            net.minecraft.block.state.IBlockState state = world.getBlockState(pos);
            if (!state.getMaterial().isLiquid()) continue;
            BlockPos rel = pos.subtract(center);
            out.append(String.format("(%d,%d,%d) %s ", rel.getX(), rel.getY(), rel.getZ(), state));
        }
        return out.length() == 0 ? "none" : out.toString().trim();
    }

    private static BlockPos at(Minecraft mc, String x, String y, String z) {
        BlockPos player = new BlockPos(mc.player);
        return new BlockPos(coordinate(x, player.getX()), coordinate(y, player.getY()), coordinate(z, player.getZ()));
    }

    private static int coordinate(String word, int base) {
        if (!word.startsWith("~")) return Integer.parseInt(word);
        return word.length() == 1 ? base : base + Integer.parseInt(word.substring(1));
    }

    /** Ticks left of hovering an item with W held ({@code ponderhold}), and the item. */
    private int pondering;
    /** A Create icon (AllIcons field) drawn over every screen, and how often to log GL state while doing so. */
    private String iconProbe;
    private int iconProbeLogs;

    @SubscribeEvent
    public void onDrawScreen(net.minecraftforge.client.event.GuiScreenEvent.DrawScreenEvent.Post event) {
        if (this.iconProbe == null) return;
        try {
            ClassLoader loader = com.michaelsebero.portium.mods116.ModernHooks.loader();
            Class<?> icons = Class.forName("com.simibubi.create.foundation.gui.AllIcons", true, loader);
            Object icon = icons.getField(this.iconProbe).get(null);
            Class<?> stackType = Class.forName("com.mojang.blaze3d.matrix.MatrixStack", true, loader);
            Object stack = stackType.getConstructor().newInstance();
            if (this.iconProbeLogs-- > 0) {
                LOGGER.info("  iconprobe GL before: tex2d {}, depth {}, alpha {}, blend {}, active unit {}, bound {}, stencil {}",
                        org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_TEXTURE_2D), org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_DEPTH_TEST),
                        org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_ALPHA_TEST), org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_BLEND),
                        org.lwjgl.opengl.GL11.glGetInteger(org.lwjgl.opengl.GL13.GL_ACTIVE_TEXTURE) - org.lwjgl.opengl.GL13.GL_TEXTURE0,
                        org.lwjgl.opengl.GL11.glGetInteger(org.lwjgl.opengl.GL11.GL_TEXTURE_BINDING_2D), org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_STENCIL_TEST));
            }
            icons.getMethod("draw", stackType, int.class, int.class).invoke(icon, stack, 4, 4);
        } catch (ReflectiveOperationException | LinkageError e) {
            LOGGER.warn("  iconprobe {} failed", this.iconProbe, e);
            this.iconProbe = null;
        }
    }
    private net.minecraft.item.ItemStack ponderStack = net.minecraft.item.ItemStack.EMPTY;

    /** A key binding pressed by the last line, let go of before the next. */
    private net.minecraft.client.settings.KeyBinding release;
    /** A key binding held down for some ticks ({@code holdkey}), whatever the script does meanwhile. */
    private net.minecraft.client.settings.KeyBinding held;
    private int heldTicks;

    private void run(Minecraft mc, String line) {
        String[] words = line.split("\\s+");
        LOGGER.info("> {}", line);
        switch (words[0]) {
            case "cmd":
                mc.player.sendChatMessage(line.substring(4).trim());
                break;
            case "scmd": {
                // A command run on the integrated server as the player, past chat's 256-character limit.
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                if (server == null) break;
                String command = line.substring(5).trim();
                java.util.UUID player = mc.player.getUniqueID();
                server.addScheduledTask(() -> {
                    net.minecraft.entity.player.EntityPlayerMP sender = server.getPlayerList().getPlayerByUUID(player);
                    int result = server.getCommandManager().executeCommand(sender != null ? sender : server, command);
                    LOGGER.info("  scmd -> {}", result);
                });
                break;
            }
            case "look":
                mc.player.rotationYaw = Float.parseFloat(words[1]);
                mc.player.rotationPitch = Float.parseFloat(words[2]);
                break;
            case "craft": {
                // What a crafting grid makes: craft <width> <height> <item[:meta]|-> ... (row by row), as the server matches it.
                int width = Integer.parseInt(words[1]);
                int height = Integer.parseInt(words[2]);
                net.minecraft.inventory.InventoryCrafting grid = new net.minecraft.inventory.InventoryCrafting(new net.minecraft.inventory.Container() {
                    @Override
                    public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer player) {
                        return true;
                    }
                }, width, height);
                for (int i = 0; i < width * height && 3 + i < words.length; i++) {
                    String name = words[3 + i];
                    if (name.equals("-")) continue;
                    String[] parts = name.split("@");
                    net.minecraft.item.Item item = net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS.getValue(new net.minecraft.util.ResourceLocation(parts[0]));
                    grid.setInventorySlotContents(i, new net.minecraft.item.ItemStack(item, 1, parts.length > 1 ? Integer.parseInt(parts[1]) : 0));
                }
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                net.minecraft.world.World world = server == null ? mc.world : server.getWorld(mc.player.dimension);
                net.minecraft.item.crafting.IRecipe recipe = com.michaelsebero.portium.datapack.DataPackRecipes.findMatching(grid, world);
                if (recipe == null) recipe = net.minecraft.item.crafting.CraftingManager.findMatchingRecipe(grid, world);
                LOGGER.info("  craft {} -> {} ({})", line.substring(6), recipe == null ? "nothing" : recipe.getCraftingResult(grid),
                        recipe == null ? "-" : recipe.getRegistryName());
                break;
            }
            case "findbiome": {
                // On the server's thread: generating chunks or reading the world from the client's corrupts the server's ticking.
                onServer(mc, () -> {
                    // Moves the player to the nearest spot of a biome (findbiome <id> <radius>), on the server's surface there.
                    net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                    if (server == null) return;
                    net.minecraft.entity.player.EntityPlayerMP player = server.getPlayerList().getPlayerByUUID(mc.player.getUniqueID());
                    net.minecraft.world.WorldServer world = server.getWorld(mc.player.dimension);
                    net.minecraft.world.biome.Biome biome = net.minecraftforge.fml.common.registry.ForgeRegistries.BIOMES.getValue(new net.minecraft.util.ResourceLocation(words[1]));
                    BlockPos found = biome == null ? null : world.getBiomeProvider().findBiomePosition((int) player.posX, (int) player.posZ,
                            Integer.parseInt(words[2]), java.util.Collections.singletonList(biome), new java.util.Random(world.getSeed()));
                    if (found == null) {
                        LOGGER.info("  findbiome {}: none", words[1]);
                        return;
                    }
                    // The chunks there generated (and populated) first, or the surface isn't there yet.
                    for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) world.getChunkProvider().provideChunk((found.getX() >> 4) + dx, (found.getZ() >> 4) + dz);
                    BlockPos top = world.getTopSolidOrLiquidBlock(found);
                    player.setPositionAndUpdate(top.getX() + 0.5D, top.getY() + 2.0D, top.getZ() + 0.5D);
                    LOGGER.info("  findbiome {}: {}", words[1], top);
                });
                break;
            }
            case "findblock": {
                // On the server's thread: generating chunks or reading the world from the client's corrupts the server's ticking.
                onServer(mc, () -> {
                    // Moves the player to look at the nearest block of an id in loaded chunks (findblock <id> <radius> [meta]), from 3 blocks south and 1 up.
                    net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                    if (server == null) return;
                    net.minecraft.entity.player.EntityPlayerMP player = server.getPlayerList().getPlayerByUUID(mc.player.getUniqueID());
                    net.minecraft.world.WorldServer world = server.getWorld(mc.player.dimension);
                    net.minecraft.block.Block wanted = net.minecraftforge.fml.common.registry.ForgeRegistries.BLOCKS.getValue(new net.minecraft.util.ResourceLocation(words[1]));
                    int radius = Integer.parseInt(words[2]);
                    int meta = words.length > 3 ? Integer.parseInt(words[3]) : -1;
                    BlockPos centre = new BlockPos(player);
                    BlockPos best = null;
                    double bestDistance = Double.MAX_VALUE;
                    BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
                    for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
                        if (!world.isBlockLoaded(at.setPos(centre.getX() + x, 64, centre.getZ() + z))) continue;
                        for (int y = 1; y < 255; y++) {
                            net.minecraft.block.state.IBlockState state = world.getBlockState(at.setPos(centre.getX() + x, y, centre.getZ() + z));
                            if (state.getBlock() != wanted || (meta >= 0 && state.getBlock().getMetaFromState(state) != meta)) continue;
                            double distance = at.distanceSq(centre);
                            if (distance < bestDistance) {
                                bestDistance = distance;
                                best = at.toImmutable();
                            }
                        }
                    }
                    if (best == null) {
                        LOGGER.info("  findblock {}: none", words[1]);
                        return;
                    }
                    // Eyes 1.62 over the feet, at the block's height; looking straight at its middle.
                    double eyeOver = 1.62D - 0.5D;
                    float pitch = (float) Math.toDegrees(Math.atan2(eyeOver, 3.0D));
                    player.connection.setPlayerLocation(best.getX() + 0.5D, best.getY(), best.getZ() + 3.5D, 180.0F, pitch);
                    LOGGER.info("  findblock {}: {} {}", words[1], best, world.getBlockState(best));
                });
                break;
            }
            case "genfeature": {
                // Runs one of Portium's world-gen features at a spot: genfeature berries|bamboo x y z.
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                if (server == null) break;
                net.minecraft.world.WorldServer world = server.getWorld(mc.player.dimension);
                BlockPos pos = at(mc, words[2], words[3], words[4]);
                java.util.Random random = new java.util.Random(pos.toLong());
                if (words[1].equals("berries")) com.michaelsebero.portium.world.gen.plant.Plants114.berryPatch(world, random, pos);
                else if (words[1].equals("bamboo")) com.michaelsebero.portium.world.gen.plant.Plants114.bamboo(world, random, pos);
                boolean grew = true;
                if (words[1].equals("megapine")) grew = new net.minecraft.world.gen.feature.WorldGenMegaPineTree(false, false).generate(world, random, pos);
                else if (words[1].equals("megaspruce")) grew = new net.minecraft.world.gen.feature.WorldGenMegaPineTree(false, true).generate(world, random, pos);
                LOGGER.info("  genfeature {} at {}: {} (on {})", words[1], pos, grew, world.getBlockState(pos.down()));
                if (words[1].startsWith("mega")) {
                    // The trunk's four columns: how high each reaches, and what tops the tallest.
                    StringBuilder tops = new StringBuilder();
                    for (BlockPos column : new BlockPos[] {pos, pos.east(), pos.south(), pos.south().east()}) {
                        BlockPos at = column;
                        while (world.getBlockState(at.up()).getBlock() instanceof net.minecraft.block.BlockLog) at = at.up();
                        tops.append(at.getY() - pos.getY()).append(' ').append(world.getBlockState(at.up()).getBlock().getRegistryName()).append("; ");
                    }
                    LOGGER.info("  trunk tops (height, above): {}", tops);
                }
                break;
            }
            case "plantscan": {
                // How many of Portium's new plants grow around the player, per biome (plantscan <radius>), in loaded chunks.
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                if (server == null) break;
                net.minecraft.world.WorldServer world = server.getWorld(mc.player.dimension);
                int radius = Integer.parseInt(words[1]);
                BlockPos center = new BlockPos(mc.player);
                Map<String, Integer> counts = new java.util.TreeMap<>();
                BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
                for (int x = center.getX() - radius; x <= center.getX() + radius; x++) {
                    for (int z = center.getZ() - radius; z <= center.getZ() + radius; z++) {
                        if (!world.isBlockLoaded(at.setPos(x, 0, z))) continue;
                        String biomeName = String.valueOf(world.getBiome(at).getRegistryName());
                        counts.merge("columns " + biomeName, 1, Integer::sum);
                        for (int y = 1; y < 128; y++) {
                            net.minecraft.block.Block block = world.getBlockState(at.setPos(x, y, z)).getBlock();
                            String name = String.valueOf(block.getRegistryName());
                            if (name.equals("portium:cornflower") || name.equals("portium:lily_of_the_valley") || name.equals("portium:sweet_berry_bush")
                                    || name.equals("portium:bamboo") || name.equals("minecraft:red_flower") || name.equals("minecraft:yellow_flower")) {
                                counts.merge(name + " in " + biomeName, 1, Integer::sum);
                            }
                        }
                    }
                }
                LOGGER.info("  plantscan {}: {}", radius, counts);
                break;
            }
            case "blockscan": {
                // Counts the blocks of one mod's namespace around the player in loaded chunks (blockscan <radius> <namespace>), and the biomes seen.
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                if (server == null) break;
                net.minecraft.world.WorldServer world = server.getWorld(mc.player.dimension);
                int radius = Integer.parseInt(words[1]);
                BlockPos center = new BlockPos(mc.player);
                Map<String, Integer> counts = new java.util.TreeMap<>();
                Map<String, Integer> biomes = new java.util.TreeMap<>();
                BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
                for (int x = center.getX() - radius; x <= center.getX() + radius; x += 1) {
                    for (int z = center.getZ() - radius; z <= center.getZ() + radius; z += 1) {
                        if (!world.isBlockLoaded(at.setPos(x, 0, z))) continue;
                        if (x % 4 == 0 && z % 4 == 0) biomes.merge(String.valueOf(world.getBiome(at).getRegistryName()), 1, Integer::sum);
                        for (int y = 1; y < 200; y++) {
                            net.minecraft.block.Block block = world.getBlockState(at.setPos(x, y, z)).getBlock();
                            if (block.getRegistryName() != null && block.getRegistryName().getNamespace().equals(words[2])) counts.merge(block.getRegistryName().getPath(), 1, Integer::sum);
                        }
                    }
                }
                LOGGER.info("  blockscan {} {}: {} ; biomes {}", words[1], words[2], counts, biomes);
                break;
            }
            case "aim": {
                // Turns the player to look at a block's centre (or a face of it), for items used at what's looked at.
                BlockPos pos = at(mc, words[1], words[2], words[3]);
                // The middle of the block's outline (a campfire is under half a block tall), or of one of its faces.
                net.minecraft.util.math.AxisAlignedBB box = mc.world.getBlockState(pos).getBoundingBox(mc.world, pos).offset(pos);
                Vec3d target = box.getCenter();
                if (words.length > 4) {
                    EnumFacing side = EnumFacing.byName(words[4].toLowerCase(Locale.ROOT));
                    double half = side.getAxis() == EnumFacing.Axis.X ? (box.maxX - box.minX) / 2 : side.getAxis() == EnumFacing.Axis.Y
                            ? (box.maxY - box.minY) / 2 : (box.maxZ - box.minZ) / 2;
                    double reach = Math.max(0.0D, half - 0.01D);
                    target = target.add(side.getXOffset() * reach, side.getYOffset() * reach, side.getZOffset() * reach);
                }
                Vec3d eyes = mc.player.getPositionEyes(1.0F);
                double dx = target.x - eyes.x, dy = target.y - eyes.y, dz = target.z - eyes.z;
                mc.player.rotationYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0D);
                mc.player.rotationPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
                mc.player.prevRotationYaw = mc.player.rotationYaw;
                mc.player.prevRotationPitch = mc.player.rotationPitch;
                break;
            }
            case "slot":
                mc.player.inventory.currentItem = Integer.parseInt(words[1]);
                break;
            case "hold": {
                // An item in the selected hotbar slot, as the creative inventory puts it there.
                net.minecraft.item.Item item = net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS.getValue(new net.minecraft.util.ResourceLocation(words[1]));
                if (item == null || item == net.minecraft.init.Items.AIR) {
                    LOGGER.info("  hold: no item {}", words[1]);
                    break;
                }
                // hold <item> [meta] [nbt]: a stack with its damage and tag.
                net.minecraft.item.ItemStack stack = new net.minecraft.item.ItemStack(item, 1, words.length > 2 ? Integer.parseInt(words[2]) : 0);
                if (words.length > 3) {
                    String tag = String.join(" ", java.util.Arrays.copyOfRange(words, 3, words.length));
                    try {
                        stack.setTagCompound(net.minecraft.nbt.JsonToNBT.getTagFromJson(tag));
                    } catch (net.minecraft.nbt.NBTException e) {
                        LOGGER.warn("  hold: bad tag {}: {}", tag, e.getMessage());
                    }
                }
                mc.player.inventory.setInventorySlotContents(mc.player.inventory.currentItem, stack);
                mc.playerController.sendSlotPacket(stack, 36 + mc.player.inventory.currentItem);
                LOGGER.info("  holding {}", words[1]);
                break;
            }
            case "use": {
                BlockPos pos = at(mc, words[1], words[2], words[3]);
                EnumFacing side = EnumFacing.byName(words[4].toLowerCase(Locale.ROOT));
                Vec3d hit = new Vec3d(pos).add(0.5D + side.getXOffset() * 0.5D, 0.5D + side.getYOffset() * 0.5D, 0.5D + side.getZOffset() * 0.5D);
                try {
                    LOGGER.info("  use -> {}", mc.playerController.processRightClickBlock(mc.player, mc.world, pos, side, hit, EnumHand.MAIN_HAND));
                } catch (Throwable e) {
                    // Logged and carried on from, so one script finds every failing item.
                    LOGGER.error("  use failed", e);
                }
                break;
            }
            case "block": {
                // The state at a position on both sides, as the client and the integrated server see it.
                BlockPos pos = at(mc, words[1], words[2], words[3]);
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                Object serverState = server == null ? "?" : server.getWorld(mc.player.dimension).getBlockState(pos);
                Object serverWet = server == null ? "?" : com.michaelsebero.portium.world.waterlog.Waterlogging.isWaterlogged(server.getWorld(mc.player.dimension), pos);
                LOGGER.info("  block {}: client {}{}, server {}{}", pos, mc.world.getBlockState(pos),
                        com.michaelsebero.portium.world.waterlog.Waterlogging.isWaterlogged(mc.world, pos) ? " (waterlogged)" : "", serverState,
                        Boolean.TRUE.equals(serverWet) ? " (waterlogged)" : "");
                break;
            }
            case "fluid": {
                // The fluid state at a position on the server, as newer code sees it, and the way it flows.
                BlockPos pos = at(mc, words[1], words[2], words[3]);
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                net.minecraft.world.World world = server == null ? mc.world : server.getWorld(mc.player.dimension);
                try {
                    com.michaelsebero.portium.modern.mc.fluid.IFluidState fluid = com.michaelsebero.portium.modern.shim.FluidShims.getFluidState(world, pos);
                    LOGGER.info("  fluid {}: {} ({}), flow {}", pos, fluid, fluid.getFluid(), fluid.getFlow(world, pos));
                } catch (RuntimeException | LinkageError e) {
                    LOGGER.warn("  fluid {} failed", pos, e);
                }
                break;
            }
            case "guikey": {
                // A key typed into the open screen, as 1.12 hands it on (by LWJGL 2's key name: E, ESCAPE, W).
                if (mc.currentScreen == null) {
                    LOGGER.info("  guikey {}: no screen", words[1]);
                    break;
                }
                int code = org.lwjgl.input.Keyboard.getKeyIndex(words[1].toUpperCase(Locale.ROOT));
                try {
                    java.lang.reflect.Method typed = net.minecraft.client.gui.GuiScreen.class.getDeclaredMethod(
                            Boolean.TRUE.equals(net.minecraft.launchwrapper.Launch.blackboard.get("fml.deobfuscatedEnvironment")) ? "keyTyped" : "func_73869_a",
                            char.class, int.class);
                    typed.setAccessible(true);
                    typed.invoke(mc.currentScreen, (char) 0, code);
                    LOGGER.info("  guikey {} ({}): screen now {}", words[1], code, mc.currentScreen == null ? "none" : mc.currentScreen.getClass().getName());
                } catch (ReflectiveOperationException e) {
                    LOGGER.warn("  guikey {} failed", words[1], e);
                }
                break;
            }
            case "static": {
                // Static fields of a newer mod's class (loaded by Portium's 1.16.5 loader), for a mod's own state.
                try {
                    Class<?> type = Class.forName(words[1], false, com.michaelsebero.portium.mods116.ModernHooks.loader());
                    StringBuilder values = new StringBuilder();
                    for (int i = 2; i < words.length; i++) {
                        java.lang.reflect.Field field = type.getDeclaredField(words[i]);
                        field.setAccessible(true);
                        Object value = field.get(null);
                        // A LerpedFloat or the like: its value, by its own getValue().
                        if (value != null && !(value instanceof Number || value instanceof Boolean || value instanceof CharSequence)) {
                            try {
                                java.lang.reflect.Method getter = value.getClass().getMethod("getValue");
                                value = value + " = " + getter.invoke(value);
                            } catch (NoSuchMethodException e) {
                                // As it is.
                            }
                        }
                        values.append(words[i]).append('=').append(value).append(' ');
                    }
                    LOGGER.info("  static {}: {}", words[1], values.toString().trim());
                } catch (ReflectiveOperationException | LinkageError e) {
                    LOGGER.warn("  static {}: {}", words[1], e.toString());
                }
                break;
            }
            case "glowcheck": {
                // Glowstone near the player with air below it, and how many of those air blocks aren't lit by it.
                int radius = Integer.parseInt(words[1]);
                BlockPos center = new BlockPos(mc.player);
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                net.minecraft.world.World serverWorld = server == null ? null : server.getWorld(mc.player.dimension);
                int found = 0, serverDark = 0, clientDark = 0;
                BlockPos firstDark = null;
                for (BlockPos pos : BlockPos.getAllInBoxMutable(center.add(-radius, -radius, -radius), center.add(radius, radius, radius))) {
                    if (mc.world.getBlockState(pos).getBlock() != net.minecraft.init.Blocks.GLOWSTONE) continue;
                    BlockPos below = pos.down();
                    if (!mc.world.isAirBlock(below)) continue;
                    found++;
                    if (serverWorld != null && serverWorld.getLightFor(net.minecraft.world.EnumSkyBlock.BLOCK, below) < 13) {
                        serverDark++;
                        if (firstDark == null) firstDark = below.toImmutable();
                    }
                    if (mc.world.getLightFor(net.minecraft.world.EnumSkyBlock.BLOCK, below) < 13) clientDark++;
                }
                LOGGER.info("  glowcheck {}: {} glowstone over air, unlit below on the server {}, on the client {}, first {}", radius, found, serverDark,
                        clientDark, firstDark);
                break;
            }
            case "chunkconvert": {
                // A made-up 1.16 chunk (stone to y 59, water to y 63, air above) through Portium's conversion: the sky light down a column.
                net.minecraft.nbt.NBTTagCompound root = new net.minecraft.nbt.NBTTagCompound();
                root.setInteger("DataVersion", 2586);
                net.minecraft.nbt.NBTTagCompound level = new net.minecraft.nbt.NBTTagCompound();
                level.setString("Status", "full");
                net.minecraft.nbt.NBTTagList sections = new net.minecraft.nbt.NBTTagList();
                for (int sy = 0; sy < 4; sy++) {
                    net.minecraft.nbt.NBTTagCompound section = new net.minecraft.nbt.NBTTagCompound();
                    section.setByte("Y", (byte) sy);
                    net.minecraft.nbt.NBTTagList palette = new net.minecraft.nbt.NBTTagList();
                    for (String name : new String[] {"minecraft:air", "minecraft:stone", "minecraft:water"}) {
                        net.minecraft.nbt.NBTTagCompound entry = new net.minecraft.nbt.NBTTagCompound();
                        entry.setString("Name", name);
                        if (name.endsWith("water")) {
                            net.minecraft.nbt.NBTTagCompound properties = new net.minecraft.nbt.NBTTagCompound();
                            properties.setString("level", "0");
                            entry.setTag("Properties", properties);
                        }
                        palette.appendTag(entry);
                    }
                    section.setTag("Palette", palette);
                    long[] packed = new long[256];
                    for (int index = 0; index < 4096; index++) {
                        int y = (sy << 4) + (index >> 8);
                        long value = y < 58 ? 1 : 2;
                        packed[index / 16] |= value << (index % 16 * 4);
                    }
                    section.setTag("BlockStates", new net.minecraft.nbt.NBTTagLongArray(packed));
                    sections.appendTag(section);
                }
                level.setTag("Sections", sections);
                root.setTag("Level", level);
                net.minecraft.nbt.NBTTagCompound converted = com.michaelsebero.portium.compat.LegacyChunkNbt.convert(root).getCompoundTag("Level");
                StringBuilder column = new StringBuilder();
                net.minecraft.nbt.NBTTagList legacy = converted.getTagList("Sections", 10);
                for (int i = 0; i < legacy.tagCount(); i++) {
                    net.minecraft.nbt.NBTTagCompound section = legacy.getCompoundTagAt(i);
                    net.minecraft.world.chunk.NibbleArray sky = new net.minecraft.world.chunk.NibbleArray(section.getByteArray("SkyLight"));
                    for (int y = 15; y >= 0; y--) column.append((section.getByte("Y") << 4) + y).append('=').append(sky.get(3, y, 3)).append(' ');
                }
                LOGGER.info("  chunkconvert: LightPopulated {}, sky light at x3 z3 from the top: {}", converted.getBoolean("LightPopulated"), column);
                break;
            }
            case "iconprobe":
                this.iconProbe = words[1];
                this.iconProbeLogs = 3;
                break;
            case "ponderhold": {
                // Hovers an item (its tooltip each tick) with W held for newer mods, as a player asks Create to ponder.
                net.minecraft.item.Item item = net.minecraft.item.Item.getByNameOrId(words[1]);
                if (item == null) {
                    LOGGER.warn("  no item {}", words[1]);
                    break;
                }
                this.ponderStack = new net.minecraft.item.ItemStack(item);
                this.pondering = Integer.parseInt(words[2]);
                com.michaelsebero.portium.modern.client.ModernKeys.hold(org.lwjgl.input.Keyboard.KEY_W, true);
                break;
            }
            case "model": {
                // The model the chunk renderer draws for the client's block at a position, and its quads per side,
                // asked as chunk rendering asks (with the block's world and position) and without.
                BlockPos pos = at(mc, words[1], words[2], words[3]);
                IBlockState state = mc.world.getBlockState(pos);
                IBlockState drawn = state.getActualState(mc.world, pos);
                drawn = state.getBlock().getExtendedState(drawn, mc.world, pos);
                net.minecraft.client.renderer.block.model.IBakedModel model = mc.getBlockRendererDispatcher().getModelForState(drawn);
                StringBuilder sides = new StringBuilder();
                StringBuilder bare = new StringBuilder();
                com.michaelsebero.portium.modern.client.ModernRenderContext.begin(mc.world, pos);
                try {
                    for (net.minecraft.util.EnumFacing side : new net.minecraft.util.EnumFacing[] {null, net.minecraft.util.EnumFacing.UP,
                            net.minecraft.util.EnumFacing.NORTH}) {
                        sides.append(side).append('=').append(model.getQuads(drawn, side, 0L).size()).append(' ');
                    }
                } catch (RuntimeException | LinkageError e) {
                    sides.append("failed: ").append(e);
                } finally {
                    com.michaelsebero.portium.modern.client.ModernRenderContext.end();
                }
                try {
                    bare.append(model.getQuads(drawn, null, 0L).size());
                } catch (RuntimeException | LinkageError e) {
                    bare.append("failed: ").append(e);
                }
                LOGGER.info("  model {}: {} drawn as {} render {} model {} quads in world [{}] without context [{}]", pos, state, drawn, state.getRenderType(),
                        model.getClass().getName(), sides.toString().trim(), bare);
                LOGGER.info("    light: block {} sky {} combined {}, opacity {}, opaque cube {}, full cube {}, neighbour brightness {}",
                        mc.world.getLightFor(net.minecraft.world.EnumSkyBlock.BLOCK, pos), mc.world.getLightFor(net.minecraft.world.EnumSkyBlock.SKY, pos),
                        Integer.toHexString(mc.world.getCombinedLight(pos, 0)), state.getLightOpacity(mc.world, pos), state.isOpaqueCube(), state.isFullCube(),
                        state.useNeighborBrightness());
                // How a Forge 1.16 model's model data methods look here, for ModelGlue's reflection.
                for (Class<?> c = model.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                    for (java.lang.reflect.Method method : c.getDeclaredMethods()) {
                        if (method.getName().equals("getModelData") || method.getName().equals("getQuads")) LOGGER.info("    {}", method);
                    }
                }
                break;
            }
            case "light": {
                // Block and sky light at a position, on the client and the integrated server.
                BlockPos pos = at(mc, words[1], words[2], words[3]);
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                net.minecraft.world.World serverWorld = server == null ? null : server.getWorld(mc.player.dimension);
                LOGGER.info("  light {}: client block {} sky {}, server block {} sky {}", pos,
                        mc.world.getLightFor(net.minecraft.world.EnumSkyBlock.BLOCK, pos), mc.world.getLightFor(net.minecraft.world.EnumSkyBlock.SKY, pos),
                        serverWorld == null ? "?" : serverWorld.getLightFor(net.minecraft.world.EnumSkyBlock.BLOCK, pos),
                        serverWorld == null ? "?" : serverWorld.getLightFor(net.minecraft.world.EnumSkyBlock.SKY, pos));
                break;
            }
            case "bell": {
                // A bell's swing as the client and the integrated server see it.
                BlockPos pos = at(mc, words[1], words[2], words[3]);
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                Object[] sides = {mc.world.getTileEntity(pos), server == null ? null : server.getWorld(mc.player.dimension).getTileEntity(pos)};
                StringBuilder out = new StringBuilder();
                for (int i = 0; i < 2; i++) {
                    out.append(i == 0 ? "client " : ", server ");
                    if (sides[i] instanceof com.michaelsebero.portium.tile.TileEntityBell) {
                        com.michaelsebero.portium.tile.TileEntityBell bell = (com.michaelsebero.portium.tile.TileEntityBell) sides[i];
                        out.append(bell.describe());
                    } else {
                        out.append("no bell");
                    }
                }
                LOGGER.info("  bell {}: {}", pos, out);
                break;
            }
            case "te": {
                // The server's tile entity at a position, and what it saves.
                BlockPos pos = at(mc, words[1], words[2], words[3]);
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                net.minecraft.tileentity.TileEntity tile = server == null ? null : server.getWorld(mc.player.dimension).getTileEntity(pos);
                if (tile == null) {
                    LOGGER.info("  te {}: none", pos);
                    break;
                }
                String saved;
                try {
                    saved = tile.writeToNBT(new net.minecraft.nbt.NBTTagCompound()).toString();
                } catch (RuntimeException | LinkageError e) {
                    saved = "(couldn't save: " + e + ")";
                }
                LOGGER.info("  te {}: {} {}", pos, tile.getClass().getName(), saved.length() > 600 ? saved.substring(0, 600) + "..." : saved);
                break;
            }
            case "hit": {
                net.minecraft.util.math.RayTraceResult over = mc.objectMouseOver;
                if (over == null || over.typeOfHit != net.minecraft.util.math.RayTraceResult.Type.BLOCK) {
                    LOGGER.info("  hit: {}", over == null ? "nothing" : over.typeOfHit);
                    break;
                }
                net.minecraft.block.state.IBlockState state = mc.world.getBlockState(over.getBlockPos());
                LOGGER.info("  hit {} {} side {} at {}, box {}", state, over.getBlockPos(), over.sideHit, over.hitVec,
                        state.getSelectedBoundingBox(mc.world, over.getBlockPos()));
                break;
            }
            case "tasks": {
                // The running AI tasks of the nearest server-side entity of a type: tasks <entity id>.
                net.minecraft.util.ResourceLocation type = new net.minecraft.util.ResourceLocation(words[1]);
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                if (server == null) break;
                net.minecraft.entity.EntityLiving nearest = null;
                for (net.minecraft.entity.Entity entity : server.getWorld(mc.player.dimension).loadedEntityList) {
                    if (!(entity instanceof net.minecraft.entity.EntityLiving) || !type.equals(net.minecraft.entity.EntityList.getKey(entity))) continue;
                    if (nearest == null || mc.player.getDistanceSq(entity) < mc.player.getDistanceSq(nearest)) nearest = (net.minecraft.entity.EntityLiving) entity;
                }
                if (nearest == null) {
                    LOGGER.info("  tasks {}: none", type);
                    break;
                }
                StringBuilder running = new StringBuilder();
                for (net.minecraft.entity.ai.EntityAITasks.EntityAITaskEntry entry : nearest.tasks.taskEntries) {
                    if (entry.using) running.append(entry.priority).append(':').append(entry.action.getClass().getSimpleName()).append(' ');
                }
                StringBuilder targets = new StringBuilder();
                for (net.minecraft.entity.ai.EntityAITasks.EntityAITaskEntry entry : nearest.targetTasks.taskEntries) {
                    if (entry.using) targets.append(entry.priority).append(':').append(entry.action.getClass().getSimpleName()).append(' ');
                }
                StringBuilder all = new StringBuilder();
                for (net.minecraft.entity.ai.EntityAITasks.EntityAITaskEntry entry : nearest.tasks.taskEntries) {
                    all.append(entry.priority).append(':').append(entry.action.getClass().getName().replaceAll(".*[.$]", "")).append(' ');
                }
                StringBuilder path = new StringBuilder();
                net.minecraft.pathfinding.Path current = nearest.getNavigator().getPath();
                if (current != null) {
                    for (int i = 0; i < current.getCurrentPathLength(); ++i) {
                        net.minecraft.pathfinding.PathPoint point = current.getPathPointFromIndex(i);
                        path.append(i == current.getCurrentPathIndex() ? "*" : "").append(point.x).append(',').append(point.y).append(',').append(point.z)
                                .append(':').append(point.nodeType).append(' ');
                    }
                }
                LOGGER.info("  tasks of {} at {}: [{}] targets [{}], path {} [{}], ai {}, all [{}]", type, nearest.getPositionVector(), running, targets,
                        nearest.getNavigator().noPath() ? "none" : "yes", path, !nearest.isAIDisabled(), all);
                break;
            }
            case "summondebug": {
                // Each step /summon takes for an entity id: the converted NBT and what 1.12 makes of it.
                net.minecraft.nbt.NBTTagCompound modern = new net.minecraft.nbt.NBTTagCompound();
                modern.setString("id", words[1]);
                net.minecraft.nbt.NBTTagCompound data = com.michaelsebero.portium.compat.LegacyEntityNbt.convert(modern);
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                net.minecraft.world.World world = server.getWorld(mc.player.dimension);
                Object made;
                try {
                    made = net.minecraft.entity.EntityList.createEntityFromNBT(data, world);
                } catch (Throwable e) {
                    made = e;
                    LOGGER.error("  summondebug failed", e);
                }
                net.minecraftforge.fml.common.registry.EntityEntry entry = net.minecraftforge.fml.common.registry.ForgeRegistries.ENTITIES
                        .getValue(new net.minecraft.util.ResourceLocation(data.getString("id")));
                LOGGER.info("  summondebug {} -> {} -> entry {} class {} -> {}", words[1], data, entry, entry == null ? null : entry.getEntityClass(), made);
                if (made instanceof net.minecraft.entity.Entity) {
                    net.minecraft.entity.Entity e = (net.minecraft.entity.Entity) made;
                    e.setLocationAndAngles(mc.player.posX, mc.player.posY, mc.player.posZ + 3, 0, 0);
                    net.minecraftforge.event.entity.EntityJoinWorldEvent join = new net.minecraftforge.event.entity.EntityJoinWorldEvent(e, world);
                    boolean canceled = net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(join);
                    LOGGER.info("  summondebug join event canceled {}, chunk loaded {}, spawnEntity {}", canceled,
                            world.isBlockLoaded(new BlockPos(e)), world.spawnEntity(e));
                }
                break;
            }
            case "raids": {
                // The raids of the player's world (server thread): raids.
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                if (server == null) break;
                int dimension = mc.player.dimension;
                server.addScheduledTask(() -> {
                    net.minecraft.world.WorldServer world = server.getWorld(dimension);
                    com.michaelsebero.portium.entity.raid.RaidManager116 manager = com.michaelsebero.portium.entity.raid.RaidManager116.get(world);
                    if (manager == null) {
                        LOGGER.info("  raids: none in this world");
                        return;
                    }
                    com.michaelsebero.portium.entity.raid.Raid116 raid = manager.findRaid(mc.player.getPosition(), 200.0D);
                    LOGGER.info("  raids: {}", raid == null ? "none near" : raid.describe().getText());
                    LOGGER.info("  raids: village here {}", com.michaelsebero.portium.world.Villages116.isVillage(world, new net.minecraft.util.math.BlockPos(mc.player)));
                });
                break;
            }
            case "villagers": {
                // 1.14 villagers within a radius: villagers <radius>. Data, activity, job site, home, sleep, offers. Read on the server thread.
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                if (server == null) break;
                double radius = Double.parseDouble(words[1]);
                net.minecraft.util.math.Vec3d at = mc.player.getPositionVector();
                int dimension = mc.player.dimension;
                server.addScheduledTask(() -> {
                    int found = 0;
                    for (net.minecraft.entity.Entity entity : server.getWorld(dimension).loadedEntityList) {
                        if (!(entity instanceof com.michaelsebero.portium.entity.villager.EntityVillager116) || entity.getPositionVector().distanceTo(at) > radius) continue;
                        com.michaelsebero.portium.entity.villager.EntityVillager116 villager = (com.michaelsebero.portium.entity.villager.EntityVillager116) entity;
                        com.michaelsebero.portium.entity.villager.VillagerData116 data = villager.getVillagerData();
                        com.michaelsebero.portium.entity.ai.brain.Brain<?> brain = villager.getBrain();
                        found++;
                        LOGGER.info("  villager {} at ({}, {}, {}): {} {} L{} xp {} child {} sleeping {} activities {} job {} potential {} home {} meet {} offers {} food {}",
                                villager.getEntityId(), String.format("%.1f", villager.posX), String.format("%.1f", villager.posY), String.format("%.1f", villager.posZ),
                                data.getType().getName(), data.getProfession().getName(), data.getLevel(), villager.getXp(), villager.isChild(), villager.isSleeping(),
                                brain.getActivities(), brain.getMemory(com.michaelsebero.portium.entity.ai.brain.memory.MemoryModuleType.JOB_SITE).orElse(null),
                                brain.getMemory(com.michaelsebero.portium.entity.ai.brain.memory.MemoryModuleType.POTENTIAL_JOB_SITE).orElse(null),
                                brain.getMemory(com.michaelsebero.portium.entity.ai.brain.memory.MemoryModuleType.HOME).orElse(null),
                                brain.getMemory(com.michaelsebero.portium.entity.ai.brain.memory.MemoryModuleType.MEETING_POINT).orElse(null),
                                villager.getOffers().size(), villager.getFoodLevel());
                    }
                    LOGGER.info("  villagers within {}: {} (of {} loaded entities)", radius, found, server.getWorld(dimension).loadedEntityList.size());
                });
                break;
            }
            case "brain": {
                // The activities and memories of the nearest server-side brain mob of a type: brain <entity id>.
                net.minecraft.util.ResourceLocation type = new net.minecraft.util.ResourceLocation(words[1]);
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                if (server == null) break;
                net.minecraft.entity.EntityLivingBase nearest = null;
                for (net.minecraft.entity.Entity entity : server.getWorld(mc.player.dimension).loadedEntityList) {
                    if (!(entity instanceof com.michaelsebero.portium.entity.ai.brain.IBrainHolder) || !type.equals(net.minecraft.entity.EntityList.getKey(entity))) continue;
                    if (nearest == null || mc.player.getDistanceSq(entity) < mc.player.getDistanceSq(nearest)) nearest = (net.minecraft.entity.EntityLivingBase) entity;
                }
                if (nearest == null) {
                    LOGGER.info("  brain {}: none", type);
                    break;
                }
                com.michaelsebero.portium.entity.ai.brain.Brain<?> brain = ((com.michaelsebero.portium.entity.ai.brain.IBrainHolder) nearest).getBrain();
                StringBuilder memories = new StringBuilder();
                brain.presentMemories().forEach((memory, value) -> {
                    String text = String.valueOf(value);
                    memories.append(memory.getName().replace("minecraft:", "")).append('=').append(text.length() > 60 ? text.substring(0, 60) : text).append("; ");
                });
                LOGGER.info("  brain of {} at {} hp {}: activities {} running {} memories [{}] main {} off {}", type, nearest.getPositionVector(), nearest.getHealth(),
                        brain.getActivities(), brain.getRunningTasks(), memories, nearest.getHeldItemMainhand(), nearest.getHeldItemOffhand());
                break;
            }
            case "interact": {
                // Right-click (main hand) the nearest entity of a type within 6 blocks: interact <entity id>.
                net.minecraft.util.ResourceLocation type = new net.minecraft.util.ResourceLocation(words[1]);
                net.minecraft.entity.Entity nearest = null;
                for (net.minecraft.entity.Entity entity : mc.world.loadedEntityList) {
                    if (!type.equals(net.minecraft.entity.EntityList.getKey(entity)) || mc.player.getDistance(entity) > 6.0F) continue;
                    if (nearest == null || mc.player.getDistance(entity) < mc.player.getDistance(nearest)) nearest = entity;
                }
                if (nearest == null) {
                    LOGGER.info("  interact {}: none within 6 blocks", type);
                    break;
                }
                LOGGER.info("  interact {} -> {}", nearest, mc.playerController.interactWithEntity(mc.player, nearest, net.minecraft.util.EnumHand.MAIN_HAND));
                break;
            }
            case "wait":
                this.waiting = Integer.parseInt(words[1]);
                break;
            case "shot": {
                ITextComponent result = ScreenShotHelper.saveScreenshot(mc.gameDir, words[1] + ".png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
                LOGGER.info("  {}", result.getUnformattedText());
                break;
            }
            case "fluids": {
                // Every fluid block within a radius (fluids [radius], default 6) on the client and the server, relative to the feet.
                int r = words.length > 1 ? Integer.parseInt(words[1]) : 6;
                BlockPos feet = new BlockPos(mc.player);
                LOGGER.info("  fluids client: {}", fluidsAround(mc.world, feet, r));
                onServer(mc, () -> LOGGER.info("  fluids server: {}", fluidsAround(mc.getIntegratedServer().getWorld(mc.player.dimension), feet, r)));
                break;
            }
            case "eyes": {
                // Where the player looks from and at, as the client and the integrated server have it: position, eye
                // height, pose, rotation, and the client's crosshair target.
                net.minecraft.util.math.RayTraceResult over = mc.objectMouseOver;
                LOGGER.info("  eyes client: at ({}, {}, {}) eyeHeight {} pose {} size {}x{} yaw {} pitch {} looking at {} {} {}",
                        String.format("%.3f", mc.player.posX), String.format("%.3f", mc.player.posY), String.format("%.3f", mc.player.posZ),
                        mc.player.getEyeHeight(), com.michaelsebero.portium.api.IPosedPlayer.of(mc.player).portium$getPose(), mc.player.width,
                        mc.player.height, mc.player.rotationYaw, mc.player.rotationPitch, over == null ? null : over.typeOfHit,
                        over == null ? null : over.getBlockPos(), over == null ? null : over.sideHit);
                onServer(mc, () -> {
                    net.minecraft.entity.player.EntityPlayerMP p = mc.getIntegratedServer().getPlayerList().getPlayerByUUID(mc.player.getUniqueID());
                    LOGGER.info("  eyes server: at ({}, {}, {}) eyeHeight {} pose {} size {}x{} yaw {} pitch {}",
                            String.format("%.3f", p.posX), String.format("%.3f", p.posY), String.format("%.3f", p.posZ), p.getEyeHeight(),
                            com.michaelsebero.portium.api.IPosedPlayer.of(p).portium$getPose(), p.width, p.height, p.rotationYaw, p.rotationPitch);
                });
                break;
            }
            case "state": {
                net.minecraft.entity.player.EntityPlayer serverPlayer = mc.getIntegratedServer() == null ? null
                        : mc.getIntegratedServer().getPlayerList().getPlayerByUUID(mc.player.getUniqueID());
                double speed = serverPlayer == null ? -1.0D
                        : serverPlayer.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue();
                LOGGER.info("  sleeping {}, bed {}, at {} (y {}) in dimension {}, health {}, on ground {}, sneaking {}, speed {}, riding {} (server {})", mc.player.isPlayerSleeping(),
                        mc.player.bedLocation, mc.player.getPosition(), String.format("%.3f", mc.player.posY), mc.player.dimension, mc.player.getHealth(),
                        mc.player.onGround, mc.player.isSneaking(), String.format("%.4f", speed), mc.player.getRidingEntity(),
                        serverPlayer == null ? null : serverPlayer.getRidingEntity());
                break;
            }
            case "biome": {
                BlockPos at = mc.player.getPosition();
                net.minecraft.util.math.Vec3d fog = mc.world.provider.getFogColor(mc.world.getCelestialAngle(1.0F), 1.0F);
                LOGGER.info("  biome {} at {}, standing on {}, fog {} {} {}", mc.world.getBiome(at).getRegistryName(), at,
                        mc.world.getBlockState(at.down()).getBlock().getRegistryName(), String.format("%.3f", fog.x), String.format("%.3f", fog.y),
                        String.format("%.3f", fog.z));
                break;
            }
            case "translate":
                LOGGER.info("  {} -> client \"{}\", server \"{}\"", words[1], I18n.format(words[1]),
                        net.minecraft.util.text.translation.I18n.translateToLocal(words[1]));
                break;
            case "gui":
                if ("mods".equals(words[1])) {
                    GuiModList list = new GuiModList(mc.currentScreen);
                    mc.displayGuiScreen(list);
                    try {
                        java.lang.reflect.Field field = GuiModList.class.getDeclaredField("mods");
                        field.setAccessible(true);
                        StringBuilder names = new StringBuilder();
                        for (Object mod : (List<?>) field.get(list)) names.append(((net.minecraftforge.fml.common.ModContainer) mod).getName()).append("; ");
                        LOGGER.info("  mod list: {}", names);
                    } catch (ReflectiveOperationException e) {
                        LOGGER.warn("Couldn't read the mod list", e);
                    }
                }
                else if ("video".equals(words[1])) mc.displayGuiScreen(new net.minecraft.client.gui.GuiVideoSettings(mc.currentScreen, mc.gameSettings));
                else if ("title".equals(words[1])) mc.displayGuiScreen(new GuiMainMenu());
                else if ("create".equals(words[1])) mc.displayGuiScreen(new net.minecraft.client.gui.GuiCreateWorld(mc.currentScreen));
                else if ("close".equals(words[1])) mc.displayGuiScreen(null);
                else if ("creative".equals(words[1])) {
                    // The creative inventory, on a tab by its label (gui creative <label>), as a click on that tab picks it.
                    for (net.minecraft.creativetab.CreativeTabs tab : net.minecraft.creativetab.CreativeTabs.CREATIVE_TAB_ARRAY) {
                        if (tab != null && words.length > 2 && tab.getTabLabel().equalsIgnoreCase(words[2])) {
                            net.minecraftforge.fml.common.ObfuscationReflectionHelper.setPrivateValue(net.minecraft.client.gui.inventory.GuiContainerCreative.class, null,
                                    tab.getIndex(), "field_147058_w");
                            try {
                                java.lang.reflect.Field page = net.minecraft.client.gui.inventory.GuiContainerCreative.class.getDeclaredField("tabPage");
                                page.setAccessible(true);
                                page.setInt(null, tab.getTabPage());
                            } catch (ReflectiveOperationException e) {
                                LOGGER.warn("  creative tab page not set", e);
                            }
                        }
                    }
                    mc.displayGuiScreen(new net.minecraft.client.gui.inventory.GuiContainerCreative(mc.player));
                }
                break;
            case "holdkey": {
                // A key binding held down for some ticks (holdkey <description> <ticks>), released on its own.
                for (net.minecraft.client.settings.KeyBinding binding : mc.gameSettings.keyBindings) {
                    if (binding.getKeyDescription().equals(words[1])) this.held = binding;
                }
                if (this.held == null) {
                    LOGGER.warn("  no key binding {}", words[1]);
                    break;
                }
                this.heldTicks = Integer.parseInt(words[2]);
                net.minecraft.client.settings.KeyBinding.setKeyBindState(this.held.getKeyCode(), true);
                LOGGER.info("  holding {} for {} ticks", words[1], this.heldTicks);
                break;
            }
            case "key": {
                // A key binding pressed inside the game, by its description (e.g. key.inventory; spaces allowed, as
                // 1.7.10 mods named theirs: "Activate Hover Harness"): no desktop input.
                net.minecraft.client.settings.KeyBinding found = null;
                String description = String.join(" ", java.util.Arrays.copyOfRange(words, 1, words.length));
                for (net.minecraft.client.settings.KeyBinding binding : mc.gameSettings.keyBindings) {
                    if (binding.getKeyDescription().equals(description)) found = binding;
                }
                if (found == null) {
                    LOGGER.warn("  no key binding {}", words[1]);
                    break;
                }
                net.minecraft.client.settings.KeyBinding.setKeyBindState(found.getKeyCode(), true);
                net.minecraft.client.settings.KeyBinding.onTick(found.getKeyCode());
                this.release = found;
                LOGGER.info("  pressed {} ({})", words[1], found.getKeyCode());
                break;
            }
            case "scroll":
                if (mc.currentScreen != null) {
                    for (java.lang.reflect.Field field : mc.currentScreen.getClass().getDeclaredFields()) {
                        if (!net.minecraft.client.gui.GuiSlot.class.isAssignableFrom(field.getType())) continue;
                        try {
                            field.setAccessible(true);
                            ((net.minecraft.client.gui.GuiSlot) field.get(mc.currentScreen)).scrollBy(Integer.parseInt(words[1]));
                        } catch (ReflectiveOperationException e) {
                            LOGGER.warn("Couldn't scroll", e);
                        }
                    }
                }
                break;
            case "blend":
                mc.gameSettings.setOptionFloatValue(com.michaelsebero.portium.client.BiomeBlend.option(), Integer.parseInt(words[1]));
                LOGGER.info("  {}", mc.gameSettings.getKeyBinding(com.michaelsebero.portium.client.BiomeBlend.option()));
                mc.gameSettings.saveOptions();
                break;
            case "keycheck": {
                // What a key binding reports after being pressed in the game: keycode, down, pressed (which consumes the press).
                for (net.minecraft.client.settings.KeyBinding binding : mc.gameSettings.keyBindings) {
                    if (!binding.getKeyDescription().equals(words[1])) continue;
                    net.minecraft.client.settings.KeyBinding.setKeyBindState(binding.getKeyCode(), true);
                    net.minecraft.client.settings.KeyBinding.onTick(binding.getKeyCode());
                    LOGGER.info("  keycheck {}: code {} down {} class {}", words[1], binding.getKeyCode(), binding.isKeyDown(), binding.getClass().getName());
                    LOGGER.info("  keycheck pressed -> {}", binding.isPressed());
                    net.minecraft.client.settings.KeyBinding.setKeyBindState(binding.getKeyCode(), false);
                }
                break;
            }
            case "keys":
                for (net.minecraft.client.settings.KeyBinding binding : mc.gameSettings.keyBindings) LOGGER.info("  key {} = {}", binding.getKeyDescription(), binding.getKeyCode());
                break;
            case "respawn":
                mc.player.respawnPlayer();
                mc.displayGuiScreen(null);
                break;
            case "useitem": {
                // Right-click with the held item at nothing (an item that opens a screen, a bow).
                net.minecraft.util.EnumActionResult result = mc.playerController.processRightClick(mc.player, mc.world, net.minecraft.util.EnumHand.MAIN_HAND);
                LOGGER.info("  useitem -> {}", result);
                break;
            }
            case "close":
                // Closes the open screen, as Escape does.
                if (mc.currentScreen != null) mc.player.closeScreen();
                break;
            case "click":
                // A click on the open screen at scaled screen coordinates, through its own input calls.
                click(Integer.parseInt(words[1]), Integer.parseInt(words[2]), words.length > 3 ? Integer.parseInt(words[3]) : 0);
                break;
            case "guiclick": {
                // A click at a spot of the open container screen, relative to its corner (guiclick <x> <y> [button]).
                if (!(mc.currentScreen instanceof net.minecraft.client.gui.inventory.GuiContainer)) {
                    LOGGER.warn("  no container screen");
                    break;
                }
                net.minecraft.client.gui.inventory.GuiContainer screen = (net.minecraft.client.gui.inventory.GuiContainer) mc.currentScreen;
                click(screen.getGuiLeft() + Integer.parseInt(words[1]), screen.getGuiTop() + Integer.parseInt(words[2]), words.length > 3 ? Integer.parseInt(words[3]) : 0);
                break;
            }
            case "clickslot": {
                // A click on a slot of the open container screen, at the slot's middle.
                if (!(mc.currentScreen instanceof net.minecraft.client.gui.inventory.GuiContainer)) {
                    LOGGER.warn("  no container screen");
                    break;
                }
                net.minecraft.client.gui.inventory.GuiContainer screen = (net.minecraft.client.gui.inventory.GuiContainer) mc.currentScreen;
                net.minecraft.inventory.Slot slot = screen.inventorySlots.getSlot(Integer.parseInt(words[1]));
                click(screen.getGuiLeft() + slot.xPos + 8, screen.getGuiTop() + slot.yPos + 8, words.length > 2 ? Integer.parseInt(words[2]) : 0);
                break;
            }
            case "slots": {
                // The open container's stacks (and the one held by the cursor).
                net.minecraft.inventory.Container container = mc.player.openContainer;
                StringBuilder stacks = new StringBuilder();
                for (int i = 0; i < container.inventorySlots.size(); i++) {
                    net.minecraft.item.ItemStack stack = container.getSlot(i).getStack();
                    if (!stack.isEmpty()) stacks.append(i).append('=').append(stack.getCount()).append(' ').append(stack.getItem().getRegistryName()).append("; ");
                }
                LOGGER.info("  {} ({} slots): {} cursor={} {}", container.getClass().getSimpleName(), container.inventorySlots.size(), stacks,
                        mc.player.inventory.getItemStack(), mc.player.inventory.getItemStack().getTagCompound());
                break;
            }
            case "count": {
                // Blocks whose name contains a text, in the server's world within a horizontal radius of the player (y 0 to 127).
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                if (server == null) break;
                net.minecraft.world.WorldServer world = server.getWorld(mc.player.dimension);
                int radius = Integer.parseInt(words[2]);
                BlockPos center = new BlockPos(mc.player);
                Map<String, Integer> counts = new java.util.TreeMap<>();
                BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
                for (int x = center.getX() - radius; x <= center.getX() + radius; x++) {
                    for (int z = center.getZ() - radius; z <= center.getZ() + radius; z++) {
                        if (!world.isBlockLoaded(at.setPos(x, 0, z))) continue;
                        for (int y = 0; y < 128; y++) {
                            net.minecraft.block.Block block = world.getBlockState(at.setPos(x, y, z)).getBlock();
                            String name = String.valueOf(block.getRegistryName());
                            if (name.contains(words[1])) counts.merge(name, 1, Integer::sum);
                        }
                    }
                }
                LOGGER.info("  count {} within {}: {}", words[1], radius, counts);
                break;
            }
            case "regitem": {
                // 1.13/1.16 registry lookup of an item by name (flattened names included).
                net.minecraft.util.ResourceLocation rl = new net.minecraft.util.ResourceLocation(words[1]);
                Object found = com.michaelsebero.portium.modern.mc.util.registry.IRegistry.ITEM.getNullable(rl);
                Object opt = com.michaelsebero.portium.modern.mc.util.registry.IRegistry.ITEM.getOptional(rl);
                LOGGER.info("  regitem {} -> {} / {} / flattening {}", words[1], found, opt, com.michaelsebero.portium.modern.flat.Flattening.item(words[1], net.minecraft.item.Item.class));
                break;
            }
            case "tooltip": {
                // The tooltip of the stack on the cursor (or else in hand), plain and advanced.
                net.minecraft.item.ItemStack stack = mc.player.inventory.getItemStack();
                if (stack.isEmpty()) stack = mc.player.getHeldItemMainhand();
                LOGGER.info("  tooltip: {}", stack.getTooltip(mc.player, net.minecraft.client.util.ITooltipFlag.TooltipFlags.NORMAL));
                LOGGER.info("  tooltip (advanced): {}", stack.getTooltip(mc.player, net.minecraft.client.util.ITooltipFlag.TooltipFlags.ADVANCED));
                break;
            }
            case "tooltips": {
                // Every tooltip of a mod's items, built as 1.12's screens build them (the creative inventory's hover).
                net.minecraft.client.gui.GuiScreen screen = new net.minecraft.client.gui.GuiScreen() {};
                screen.setWorldAndResolution(mc, 400, 300);
                int built = 0;
                List<String> failures = new java.util.ArrayList<>();
                for (net.minecraft.item.Item item : net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS) {
                    if (item.getRegistryName() == null || !item.getRegistryName().getNamespace().equals(words[1])) continue;
                    net.minecraft.util.NonNullList<net.minecraft.item.ItemStack> stacks = net.minecraft.util.NonNullList.create();
                    try {
                        item.getSubItems(net.minecraft.creativetab.CreativeTabs.SEARCH, stacks);
                    } catch (Throwable e) {
                        failures.add(item.getRegistryName() + " (sub-items): " + e);
                        continue;
                    }
                    for (net.minecraft.item.ItemStack stack : stacks) {
                        try {
                            for (String text : screen.getItemToolTip(stack)) text.length();
                            built++;
                        } catch (Throwable e) {
                            failures.add(item.getRegistryName() + ": " + e);
                        }
                    }
                }
                LOGGER.info("  tooltips of {}: {} built, {} failed", words[1], built, failures.size());
                for (String failure : failures.subList(0, Math.min(10, failures.size()))) LOGGER.info("    {}", failure);
                break;
            }
            case "items": {
                // Dropped items within a radius, on the server: what, where, and whether they burn.
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                if (server == null) break;
                net.minecraft.world.WorldServer world = server.getWorld(mc.player.dimension);
                double radius = Double.parseDouble(words[1]);
                StringBuilder found = new StringBuilder();
                for (net.minecraft.entity.item.EntityItem item : world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class,
                        mc.player.getEntityBoundingBox().grow(radius))) {
                    found.append(item.getItem().getItem().getRegistryName()).append(" x").append(item.getItem().getCount())
                            .append(String.format(" at %.1f %.2f %.1f", item.posX, item.posY, item.posZ)).append(item.isBurning() ? " burning" : "")
                            .append(item.isInLava() ? " in lava" : "").append(item.isImmuneToFire() ? " fireproof" : "").append(item.isDead ? " dead" : "").append("; ");
                }
                LOGGER.info("  items within {}: {}", radius, found.length() == 0 ? "none" : found);
                break;
            }
            case "fly":
                // Creative flight on, so the player stays where a script puts them.
                mc.player.capabilities.isFlying = true;
                mc.player.sendPlayerAbilities();
                break;
            case "findopen": {
                // Moves the player to the nearest open air over lava at the Nether's lava sea (lava at 31, air 32 to 45).
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                if (server == null) break;
                net.minecraft.world.WorldServer world = server.getWorld(mc.player.dimension);
                BlockPos center = new BlockPos(mc.player);
                BlockPos found = null;
                for (int r = 0; r < 96 && found == null; r += 4) {
                    for (int dx = -r; dx <= r && found == null; dx += 4) {
                        for (int dz = -r; dz <= r && found == null; dz += 4) {
                            BlockPos column = new BlockPos(center.getX() + dx, 31, center.getZ() + dz);
                            if (world.getBlockState(column).getMaterial() != net.minecraft.block.material.Material.LAVA) continue;
                            boolean open = true;
                            for (int y = 32; y <= 45 && open; y++) open = world.isAirBlock(column.up(y - 31));
                            if (open) found = column.up(14);
                        }
                    }
                }
                if (found == null) {
                    LOGGER.info("  findopen: nothing open near {}", center);
                } else {
                    mc.player.sendChatMessage("/tp @s " + found.getX() + " " + found.getY() + " " + found.getZ());
                    LOGGER.info("  findopen: {}", found);
                }
                break;
            }
            case "layers":
                // The player renderers' layers.
                for (Map.Entry<String, net.minecraft.client.renderer.entity.RenderPlayer> entry : mc.getRenderManager().getSkinMap().entrySet()) {
                    List<?> layers = net.minecraftforge.fml.common.ObfuscationReflectionHelper.getPrivateValue(
                            net.minecraft.client.renderer.entity.RenderLivingBase.class, entry.getValue(), "field_177097_h");
                    StringBuilder names = new StringBuilder();
                    for (Object layer : layers) names.append(layer.getClass().getSimpleName()).append(' ');
                    LOGGER.info("  {}: {}", entry.getKey(), names);
                }
                break;
            case "locatetp": {
                // To the nearest structure of a kind (locatetp <name> <dy> <dz> <yaw> <pitch>): offset from its start, at sea level + dy.
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                if (server == null) break;
                net.minecraft.world.WorldServer world = server.getWorld(mc.player.dimension);
                net.minecraft.entity.player.EntityPlayerMP player = server.getPlayerList().getPlayerByUUID(mc.player.getUniqueID());
                server.addScheduledTask(() -> {
                    BlockPos found = world.findNearestStructure(words[1], new BlockPos(player), false);
                    LOGGER.info("  locatetp {}: {}", words[1], found);
                    if (found == null) return;
                    player.connection.setPlayerLocation(found.getX() + 0.5D, world.getSeaLevel() + Double.parseDouble(words[2]), found.getZ() + 0.5D + Double.parseDouble(words[3]),
                            Float.parseFloat(words[4]), Float.parseFloat(words[5]));
                });
                break;
            }
            case "glinfo": {
                // The main framebuffer's stencil state (Create's ponder buttons draw their icons through the stencil).
                net.minecraft.client.shader.Framebuffer fb = mc.getFramebuffer();
                if (words.length > 2) {
                    // glinfo <class> <static field>: a mod's own framebuffer instead.
                    try {
                        java.lang.reflect.Field field = Class.forName(words[1], true, com.michaelsebero.portium.mods116.ModernHooks.loader()).getDeclaredField(words[2]);
                        field.setAccessible(true);
                        fb = (net.minecraft.client.shader.Framebuffer) field.get(null);
                    } catch (ReflectiveOperationException | RuntimeException e) {
                        LOGGER.info("  glinfo: no framebuffer {}.{}: {}", words[1], words[2], e.toString());
                        break;
                    }
                    if (fb == null) {
                        LOGGER.info("  glinfo: {}.{} is null", words[1], words[2]);
                        break;
                    }
                }
                fb.bindFramebuffer(false);
                LOGGER.info("  glinfo: stencil enabled {}, stencil bits {}, depth bits {}, fbo {}", fb.isStencilEnabled(),
                        org.lwjgl.opengl.GL11.glGetInteger(org.lwjgl.opengl.GL11.GL_STENCIL_BITS), org.lwjgl.opengl.GL11.glGetInteger(org.lwjgl.opengl.GL11.GL_DEPTH_BITS),
                        net.minecraft.client.renderer.OpenGlHelper.isFramebufferEnabled());
                mc.getFramebuffer().bindFramebuffer(true);
                break;
            }
            case "spawntrader": {
                // A wandering trader and its llamas near the player now, as the trader spawner places them (no timer or roll).
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                if (server == null) break;
                net.minecraft.world.WorldServer world = server.getWorld(mc.player.dimension);
                net.minecraft.entity.player.EntityPlayer player = world.getPlayerEntityByUUID(mc.player.getUniqueID());
                server.addScheduledTask(() -> LOGGER.info("  spawntrader: {}", com.michaelsebero.portium.world.spawn.WanderingTraderSpawner.spawnNear(world, player)));
                break;
            }
            case "offers": {
                // The open 1.14 trade screen's offers: price (after demand), second price, result, uses.
                if (!(mc.player.openContainer instanceof com.michaelsebero.portium.merchant.ContainerMerchant116)) {
                    LOGGER.info("  offers: no trade screen ({})", mc.player.openContainer.getClass().getSimpleName());
                    break;
                }
                com.michaelsebero.portium.merchant.ContainerMerchant116 container = (com.michaelsebero.portium.merchant.ContainerMerchant116) mc.player.openContainer;
                int index = 0;
                for (com.michaelsebero.portium.merchant.MerchantOffer offer : container.getOffers()) {
                    LOGGER.info("  offer {}: {} + {} -> {} ({}/{} uses, xp {})", index++, offer.getDiscountedBuyingStackFirst(), offer.getBuyingStackSecond(),
                            offer.getSellingStack(), offer.getUses(), offer.getMaxUses(), offer.getGivenExp());
                }
                LOGGER.info("  level {}, xp {}, bar {}", container.getMerchantLevel(), container.getXp(), container.showProgressBar());
                break;
            }
            case "spawnpatrol": {
                // A pillager patrol near the player now, as the patrol spawner makes one (no timer, day or roll).
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                if (server == null) break;
                net.minecraft.world.WorldServer world = server.getWorld(mc.player.dimension);
                net.minecraft.entity.player.EntityPlayer player = world.getPlayerEntityByUUID(mc.player.getUniqueID());
                server.addScheduledTask(() -> LOGGER.info("  spawnpatrol: {}", com.michaelsebero.portium.world.spawn.PatrolSpawner.spawnPatrolNear(world, player)));
                break;
            }
            case "attack": {
                // Left-click (attack) the nearest entity of a type within 6 blocks: attack <entity id>.
                net.minecraft.util.ResourceLocation type = new net.minecraft.util.ResourceLocation(words[1]);
                net.minecraft.entity.Entity nearest = null;
                for (net.minecraft.entity.Entity entity : mc.world.loadedEntityList) {
                    if (!type.equals(net.minecraft.entity.EntityList.getKey(entity)) || !entity.isEntityAlive() || mc.player.getDistance(entity) > 6.0F) continue;
                    if (entity instanceof net.minecraft.entity.EntityLivingBase && ((net.minecraft.entity.EntityLivingBase) entity).getHealth() <= 0.0F) continue;
                    if (nearest == null || mc.player.getDistance(entity) < mc.player.getDistance(nearest)) nearest = entity;
                }
                if (nearest == null) {
                    LOGGER.info("  attack {}: none within 6 blocks", type);
                    break;
                }
                mc.playerController.attackEntity(mc.player, nearest);
                LOGGER.info("  attacked {}", nearest);
                break;
            }
            case "view":
                // The camera: 0 first person, 1 behind, 2 in front.
                mc.gameSettings.thirdPersonView = Integer.parseInt(words[1]);
                break;
            case "tcnode": {
                // A Thaumcraft aura node made by its world generator at a spot (tcnode x y z), on the server's thread.
                BlockPos pos = at(mc, words[1], words[2], words[3]);
                onServer(mc, () -> {
                    try {
                        net.minecraft.world.WorldServer world = mc.getIntegratedServer().getWorld(mc.player.dimension);
                        net.minecraft.item.Item probe = net.minecraft.item.Item.getByNameOrId("thaumcraft:wandcasting");
                        Class<?> generator = Class.forName("thaumcraft.common.lib.world.ThaumcraftWorldGenerator", true, probe.getClass().getClassLoader());
                        if (words.length > 4 && words[4].equals("dark")) {
                            // A dark node (an eldritch ring's, over its altar), with some tenebrae.
                            Class<?> types = Class.forName("thaumcraft.api.nodes.NodeType", true, probe.getClass().getClassLoader());
                            Class<?> modifiers = Class.forName("thaumcraft.api.nodes.NodeModifier", true, probe.getClass().getClassLoader());
                            Class<?> lists = Class.forName("thaumcraft.api.aspects.AspectList", true, probe.getClass().getClassLoader());
                            Class<?> aspects = Class.forName("thaumcraft.api.aspects.Aspect", true, probe.getClass().getClassLoader());
                            Object list = lists.getConstructor().newInstance();
                            lists.getMethod("add", aspects, int.class).invoke(list, aspects.getField("DARKNESS").get(null), 20);
                            generator.getMethod("createNodeAt", net.minecraft.world.World.class, int.class, int.class, int.class, types, modifiers, lists)
                                    .invoke(null, world, pos.getX(), pos.getY(), pos.getZ(), types.getField("DARK").get(null), null, list);
                        } else {
                            generator.getMethod("createRandomNodeAt", net.minecraft.world.World.class, int.class, int.class, int.class, java.util.Random.class, boolean.class, boolean.class, boolean.class)
                                    .invoke(null, world, pos.getX(), pos.getY(), pos.getZ(), new java.util.Random(pos.toLong()), false, false, false);
                        }
                        net.minecraft.tileentity.TileEntity tile = world.getTileEntity(pos);
                        LOGGER.info("  tcnode {}: {} {}", pos, world.getBlockState(pos), tile == null ? "no tile" : tile.writeToNBT(new net.minecraft.nbt.NBTTagCompound()));
                    } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                        LOGGER.warn("  tcnode {}: {}", pos, e instanceof java.lang.reflect.InvocationTargetException ? ((java.lang.reflect.InvocationTargetException) e).getCause() : e, e);
                    }
                });
                break;
            }
            case "tcarcane": {
                // Fills an arcane workbench (tcarcane x y z [output contains]) with a shaped arcane recipe's ingredients and a charged wand.
                BlockPos pos = at(mc, words[1], words[2], words[3]);
                String wanted = words.length > 4 ? words[4] : "";
                onServer(mc, () -> {
                    try {
                        net.minecraft.world.WorldServer world = mc.getIntegratedServer().getWorld(mc.player.dimension);
                        net.minecraft.item.Item wand = net.minecraft.item.Item.getByNameOrId("thaumcraft:wandcasting");
                        ClassLoader loader = wand.getClass().getClassLoader();
                        Class<?> shaped = Class.forName("thaumcraft.api.crafting.ShapedArcaneRecipe", true, loader);
                        java.util.List<?> recipes = (java.util.List<?>) Class.forName("thaumcraft.api.ThaumcraftApi", true, loader).getMethod("getCraftingRecipes").invoke(null);
                        net.minecraft.inventory.IInventory table = (net.minecraft.inventory.IInventory) world.getTileEntity(pos);
                        for (Object recipe : recipes) {
                            if (!shaped.isInstance(recipe)) continue;
                            net.minecraft.item.ItemStack output = (net.minecraft.item.ItemStack) shaped.getField("output").get(recipe);
                            if (output == null || output.isEmpty() || !output.getItem().getRegistryName().toString().contains(wanted)) continue;
                            Object[] input = (Object[]) shaped.getField("input").get(recipe);
                            int width = shaped.getField("width").getInt(recipe);
                            int height = shaped.getField("height").getInt(recipe);
                            boolean plain = true;
                            net.minecraft.item.ItemStack[] grid = new net.minecraft.item.ItemStack[9];
                            for (int row = 0; row < height && plain; row++) for (int col = 0; col < width; col++) {
                                Object each = input[row * width + col];
                                if (each instanceof java.util.List) each = ((java.util.List<?>) each).isEmpty() ? null : ((java.util.List<?>) each).get(0);
                                if (each != null && !(each instanceof net.minecraft.item.ItemStack)) { plain = false; break; }
                                net.minecraft.item.ItemStack stack = each == null ? net.minecraft.item.ItemStack.EMPTY : ((net.minecraft.item.ItemStack) each).copy();
                                if (stack.getMetadata() == 32767) stack.setItemDamage(0);
                                grid[row * 3 + col] = stack;
                            }
                            if (!plain) continue;
                            for (int i = 0; i < 9; i++) table.setInventorySlotContents(i, grid[i] == null ? net.minecraft.item.ItemStack.EMPTY : grid[i]);
                            net.minecraft.item.ItemStack charged = new net.minecraft.item.ItemStack(wand);
                            charged.setTagCompound(net.minecraft.nbt.JsonToNBT.getTagFromJson("{cap:\"thaumium\",rod:\"silverwood\",aer:50000,terra:50000,ignis:50000,aqua:50000,ordo:50000,perditio:50000}"));
                            table.setInventorySlotContents(10, charged);
                            LOGGER.info("  tcarcane {}: {} ({}) from {}", pos, output, shaped.getField("research").get(recipe), java.util.Arrays.toString(grid));
                            return;
                        }
                        LOGGER.info("  tcarcane {}: no plain shaped recipe for '{}'", pos, wanted);
                    } catch (ReflectiveOperationException | RuntimeException | LinkageError | net.minecraft.nbt.NBTException e) {
                        LOGGER.warn("  tcarcane {}: {}", pos, e instanceof java.lang.reflect.InvocationTargetException ? ((java.lang.reflect.InvocationTargetException) e).getCause() : e, e);
                    }
                });
                break;
            }
            case "invset": {
                // A tile entity's inventory slot on the server: invset x y z <slot> <item> [count] [meta].
                BlockPos pos = at(mc, words[1], words[2], words[3]);
                int index = Integer.parseInt(words[4]);
                net.minecraft.item.Item item = net.minecraft.item.Item.getByNameOrId(words[5]);
                int count = words.length > 6 ? Integer.parseInt(words[6]) : 1;
                int meta = words.length > 7 ? Integer.parseInt(words[7]) : 0;
                onServer(mc, () -> {
                    net.minecraft.tileentity.TileEntity tile = mc.getIntegratedServer().getWorld(mc.player.dimension).getTileEntity(pos);
                    if (!(tile instanceof net.minecraft.inventory.IInventory) || item == null) {
                        LOGGER.warn("  invset {}: {} {}", pos, tile, words[5]);
                        return;
                    }
                    ((net.minecraft.inventory.IInventory) tile).setInventorySlotContents(index, new net.minecraft.item.ItemStack(item, count, meta));
                    tile.markDirty();
                    LOGGER.info("  invset {} slot {}: {}", pos, index, ((net.minecraft.inventory.IInventory) tile).getStackInSlot(index));
                });
                break;
            }
            case "orescan": {
                // Each data value of a block in the loaded chunks around the player (orescan <block> <chunk radius>): how many, per chunk,
                // its heights, and how many sit where no stone was (most neighbours air or liquid: placed where they shouldn't be).
                net.minecraft.block.Block wanted = net.minecraftforge.fml.common.registry.ForgeRegistries.BLOCKS.getValue(new net.minecraft.util.ResourceLocation(words[1]));
                int radius = Integer.parseInt(words[2]);
                onServer(mc, () -> {
                    net.minecraft.world.WorldServer world = mc.getIntegratedServer().getWorld(mc.player.dimension);
                    int cx = (int) Math.floor(mc.player.posX) >> 4, cz = (int) Math.floor(mc.player.posZ) >> 4;
                    int chunks = 0;
                    java.util.Map<Integer, int[]> stats = new java.util.TreeMap<>(); // count, min y, max y, floating, touching stone
                    java.util.Map<String, Integer> around = new java.util.TreeMap<>();
                    BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
                    for (int x = cx - radius; x <= cx + radius; x++) for (int z = cz - radius; z <= cz + radius; z++) {
                        if (!world.isChunkGeneratedAt(x, z)) continue;
                        net.minecraft.world.chunk.Chunk chunk = world.getChunk(x, z);
                        if (!chunk.isPopulated()) continue;
                        chunks++;
                        for (int bx = 0; bx < 16; bx++) for (int bz = 0; bz < 16; bz++) for (int y = 1; y < 255; y++) {
                            net.minecraft.block.state.IBlockState state = chunk.getBlockState(bx, y, bz);
                            if (state.getBlock() != wanted) continue;
                            int meta = wanted.getMetaFromState(state);
                            int[] each = stats.computeIfAbsent(meta, k -> new int[]{0, 999, -1, 0, 0});
                            each[0]++;
                            each[1] = Math.min(each[1], y);
                            each[2] = Math.max(each[2], y);
                            int open = 0;
                            boolean stone = false;
                            for (net.minecraft.util.EnumFacing side : net.minecraft.util.EnumFacing.values()) {
                                at.setPos((x << 4) + bx + side.getXOffset(), y + side.getYOffset(), (z << 4) + bz + side.getZOffset());
                                net.minecraft.block.state.IBlockState next = world.getBlockState(at);
                                if (next.getMaterial() == net.minecraft.block.material.Material.AIR || next.getMaterial().isLiquid()) open++;
                                if (next.getBlock() == net.minecraft.init.Blocks.STONE || next.getBlock() == wanted) stone = true;
                                around.merge(next.getBlock().getRegistryName().getPath(), 1, Integer::sum);
                            }
                            if (open >= 5) each[3]++;
                            if (stone) each[4]++;
                        }
                    }
                    LOGGER.info("  orescan {}: {} populated chunks", words[1], chunks);
                    for (java.util.Map.Entry<Integer, int[]> entry : stats.entrySet()) {
                        int[] each = entry.getValue();
                        LOGGER.info("  orescan meta {}: {} ({} per chunk), y {}..{}, floating {}, next to stone {}", entry.getKey(), each[0],
                                String.format("%.1f", chunks == 0 ? 0.0 : each[0] / (double) chunks), each[1], each[2], each[3], each[4]);
                    }
                    LOGGER.info("  orescan neighbours: {}", around);
                });
                break;
            }
            case "target": {
                // What the crosshair is on (the client's ray trace), and the block's state there.
                net.minecraft.util.math.RayTraceResult hit = mc.objectMouseOver;
                if (hit != null && hit.typeOfHit == net.minecraft.util.math.RayTraceResult.Type.BLOCK) {
                    LOGGER.info("  target {} {} {}", hit.getBlockPos(), hit.sideHit, mc.world.getBlockState(hit.getBlockPos()));
                } else {
                    LOGGER.info("  target {}", hit);
                }
                break;
            }
            case "tcinfuse": {
                // An infusion altar around x y z (the centre pedestal's spot; the matrix 2 over it), a recipe's input on it, its components on
                // pedestals around, and jars with its essentia (tcinfuse x y z [output contains]).
                BlockPos centre = at(mc, words[1], words[2], words[3]);
                String wanted = words.length > 4 ? words[4] : "";
                onServer(mc, () -> {
                    try {
                        net.minecraft.world.WorldServer world = mc.getIntegratedServer().getWorld(mc.player.dimension);
                        ClassLoader loader = net.minecraft.item.Item.getByNameOrId("thaumcraft:wandcasting").getClass().getClassLoader();
                        Class<?> infusion = Class.forName("thaumcraft.api.crafting.InfusionRecipe", true, loader);
                        java.util.List<?> recipes = (java.util.List<?>) Class.forName("thaumcraft.api.ThaumcraftApi", true, loader).getMethod("getCraftingRecipes").invoke(null);
                        Object chosen = null;
                        for (Object recipe : recipes) {
                            if (!infusion.isInstance(recipe) || infusion != recipe.getClass()) continue;
                            Object output = infusion.getMethod("getRecipeOutput").invoke(recipe);
                            net.minecraft.item.ItemStack input = (net.minecraft.item.ItemStack) infusion.getMethod("getRecipeInput").invoke(recipe);
                            net.minecraft.item.ItemStack[] parts = (net.minecraft.item.ItemStack[]) infusion.getMethod("getComponents").invoke(recipe);
                            if (!(output instanceof net.minecraft.item.ItemStack) || input == null || parts == null || parts.length > 8) continue;
                            if (!((net.minecraft.item.ItemStack) output).getItem().getRegistryName().toString().contains(wanted)) continue;
                            chosen = recipe;
                            break;
                        }
                        if (chosen == null) {
                            LOGGER.info("  tcinfuse: no recipe for '{}'", wanted);
                            return;
                        }
                        net.minecraft.block.Block cosmetic = net.minecraft.block.Block.getBlockFromName("thaumcraft:blockcosmeticsolid");
                        net.minecraft.block.Block device = net.minecraft.block.Block.getBlockFromName("thaumcraft:blockstonedevice");
                        net.minecraft.block.Block jar = net.minecraft.block.Block.getBlockFromName("thaumcraft:blockjar");
                        java.util.function.BiFunction<net.minecraft.block.Block, Integer, net.minecraft.block.state.IBlockState> state = (block, meta) -> block.getStateFromMeta(meta);
                        for (int dx = -1; dx <= 1; dx += 2) for (int dz = -1; dz <= 1; dz += 2) {
                            world.setBlockState(centre.add(dx, 0, dz), state.apply(cosmetic, 7));
                            world.setBlockState(centre.add(dx, 1, dz), state.apply(cosmetic, 6));
                        }
                        world.setBlockState(centre, state.apply(device, 1));
                        world.setBlockState(centre.up(2), state.apply(device, 2));
                        ((net.minecraft.inventory.IInventory) world.getTileEntity(centre)).setInventorySlotContents(0,
                                ((net.minecraft.item.ItemStack) infusion.getMethod("getRecipeInput").invoke(chosen)).copy());
                        net.minecraft.item.ItemStack[] parts = (net.minecraft.item.ItemStack[]) infusion.getMethod("getComponents").invoke(chosen);
                        int[][] ring = {{3, 0}, {-3, 0}, {0, 3}, {0, -3}, {2, 2}, {-2, 2}, {2, -2}, {-2, -2}};
                        for (int i = 0; i < parts.length; i++) {
                            BlockPos at = centre.add(ring[i][0], 0, ring[i][1]);
                            world.setBlockState(at, state.apply(device, 1));
                            net.minecraft.item.ItemStack part = parts[i].copy();
                            if (part.getMetadata() == 32767) part.setItemDamage(0);
                            ((net.minecraft.inventory.IInventory) world.getTileEntity(at)).setInventorySlotContents(0, part);
                        }
                        Object aspects = infusion.getMethod("getAspects").invoke(chosen);
                        Object[] kinds = (Object[]) aspects.getClass().getMethod("getAspects").invoke(aspects);
                        Class<?> jarTile = Class.forName("thaumcraft.common.tiles.TileJarFillable", true, loader);
                        StringBuilder essentia = new StringBuilder();
                        int n = 0;
                        for (Object kind : kinds) {
                            if (kind == null) continue;
                            int amount = (Integer) aspects.getClass().getMethod("getAmount", kind.getClass()).invoke(aspects, kind);
                            for (int left = amount; left > 0; left -= 64) {
                                BlockPos at = centre.add(-4 + (n % 9), 0, 5 + n / 9);
                                n++;
                                world.setBlockState(at, state.apply(jar, 0));
                                Object tile = world.getTileEntity(at);
                                jarTile.getField("aspect").set(tile, kind);
                                jarTile.getField("amount").setInt(tile, Math.min(64, left));
                                ((net.minecraft.tileentity.TileEntity) tile).markDirty();
                                world.notifyBlockUpdate(at, world.getBlockState(at), world.getBlockState(at), 3);
                            }
                            essentia.append(kind.getClass().getMethod("getTag").invoke(kind)).append('=').append(amount).append(' ');
                        }
                        LOGGER.info("  tcinfuse {}: {} ({}) from {} + {}; essentia {}", centre, infusion.getMethod("getRecipeOutput").invoke(chosen),
                                infusion.getMethod("getResearch").invoke(chosen), infusion.getMethod("getRecipeInput").invoke(chosen), java.util.Arrays.toString(parts), essentia.toString().trim());
                    } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                        LOGGER.warn("  tcinfuse {}: {}", centre, e instanceof java.lang.reflect.InvocationTargetException ? ((java.lang.reflect.InvocationTargetException) e).getCause() : e, e);
                    }
                });
                break;
            }
            case "hud": {
                // hud off|on: the chat and the overlay hidden for clean screenshots (as F1).
                mc.gameSettings.hideGUI = words[1].equals("off");
                break;
            }
            case "serveruse": {
                // The held item's right-click run on the server's player (as the use packet does), with what it returns and what it aims at.
                onServer(mc, () -> {
                    net.minecraft.entity.player.EntityPlayerMP player = mc.getIntegratedServer().getPlayerList().getPlayerByUUID(mc.player.getUniqueID());
                    net.minecraft.util.math.Vec3d eyes = player.getPositionEyes(1.0F);
                    net.minecraft.util.math.RayTraceResult hit = player.world.rayTraceBlocks(eyes, eyes.add(player.getLookVec().scale(5.0D)), false, false, true);
                    try {
                        net.minecraft.util.ActionResult<net.minecraft.item.ItemStack> result = player.getHeldItemMainhand().useItemRightClick(player.world, player, net.minecraft.util.EnumHand.MAIN_HAND);
                        LOGGER.info("  serveruse: {} {} (aiming at {})", result.getType(), result.getResult(), hit == null ? null : hit.getBlockPos());
                    } catch (RuntimeException | LinkageError e) {
                        LOGGER.warn("  serveruse: {}", e.toString(), e);
                    }
                });
                break;
            }
            case "tcpage": {
                // A Thaumonomicon entry's pages, as clicking it in the book opens them (tcpage <research key> [page]).
                try {
                    ClassLoader loader = net.minecraft.item.Item.getByNameOrId("thaumcraft:wandcasting").getClass().getClassLoader();
                    Object research = Class.forName("thaumcraft.api.research.ResearchCategories", true, loader).getMethod("getResearch", String.class).invoke(null, words[1]);
                    if (research == null) {
                        LOGGER.info("  tcpage {}: no such research", words[1]);
                        break;
                    }
                    Class<?> gui = Class.forName("thaumcraft.client.gui.GuiResearchRecipe", true, loader);
                    Object screen = gui.getConstructor(research.getClass(), int.class, double.class, double.class)
                            .newInstance(research, words.length > 2 ? Integer.parseInt(words[2]) : 0, 0.0D, 0.0D);
                    mc.displayGuiScreen((net.minecraft.client.gui.GuiScreen) screen);
                    LOGGER.info("  tcpage {}: {}", words[1], screen.getClass().getName());
                } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                    LOGGER.warn("  tcpage {}: {}", words[1], e instanceof java.lang.reflect.InvocationTargetException ? ((java.lang.reflect.InvocationTargetException) e).getCause() : e, e);
                }
                break;
            }
            case "tcnote": {
                // A research table at x y z with scribing tools and a research note for a research (tcnote x y z <research key>).
                BlockPos pos = at(mc, words[1], words[2], words[3]);
                onServer(mc, () -> {
                    try {
                        net.minecraft.world.WorldServer world = mc.getIntegratedServer().getWorld(mc.player.dimension);
                        net.minecraft.entity.player.EntityPlayerMP player = mc.getIntegratedServer().getPlayerList().getPlayerByUUID(mc.player.getUniqueID());
                        ClassLoader loader = net.minecraft.item.Item.getByNameOrId("thaumcraft:wandcasting").getClass().getClassLoader();
                        net.minecraft.item.ItemStack note = (net.minecraft.item.ItemStack) Class.forName("thaumcraft.common.lib.research.ResearchManager", true, loader)
                                .getMethod("createResearchNoteForPlayer", net.minecraft.world.World.class, net.minecraft.entity.player.EntityPlayer.class, String.class)
                                .invoke(null, world, player, words[4]);
                        if (note == null) {
                            // The player lacks what the research needs: a note made directly (Thaumcraft's own note maker).
                            note = (net.minecraft.item.ItemStack) Class.forName("thaumcraft.common.lib.research.ResearchManager", true, loader)
                                    .getMethod("createNote", net.minecraft.item.ItemStack.class, String.class, net.minecraft.world.World.class)
                                    .invoke(null, new net.minecraft.item.ItemStack(net.minecraft.item.Item.getByNameOrId("thaumcraft:itemresearchnotes")), words[4], world);
                        }
                        net.minecraft.inventory.IInventory table = (net.minecraft.inventory.IInventory) world.getTileEntity(pos);
                        table.setInventorySlotContents(0, new net.minecraft.item.ItemStack(net.minecraft.item.Item.getByNameOrId("thaumcraft:iteminkwell")));
                        table.setInventorySlotContents(1, note == null ? net.minecraft.item.ItemStack.EMPTY : note);
                        LOGGER.info("  tcnote {}: {} {}", pos, note, note == null ? null : note.getTagCompound());
                    } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                        LOGGER.warn("  tcnote {}: {}", pos, e instanceof java.lang.reflect.InvocationTargetException ? ((java.lang.reflect.InvocationTargetException) e).getCause() : e, e);
                    }
                });
                break;
            }
            case "tcfont": {
                // Strings drawn by a font renderer like the Thaumonomicon's (Thaumcraft's, in its small unicode mode), to see what each shows.
                try {
                    ClassLoader loader = net.minecraft.item.Item.getByNameOrId("thaumcraft:wandcasting").getClass().getClassLoader();
                    Class<?> type = Class.forName("thaumcraft.client.lib.TCFontRenderer", true, loader);
                    Object font = type.getConstructor(net.minecraft.client.settings.GameSettings.class, net.minecraft.util.ResourceLocation.class,
                            net.minecraft.client.renderer.texture.TextureManager.class, boolean.class)
                            .newInstance(mc.gameSettings, type.getField("FONT_NORMAL").get(null), mc.getTextureManager(), true);
                    if (font instanceof net.minecraft.client.resources.IResourceManagerReloadListener) ((net.minecraft.client.resources.IResourceManagerReloadListener) font).onResourceManagerReload(mc.getResourceManager());
                    java.lang.reflect.Method drawString = type.getMethod("drawString", String.class, int.class, int.class, int.class);
                    java.lang.reflect.Method split = type.getMethod("drawSplitString", String.class, int.class, int.class, int.class, int.class, net.minecraft.client.gui.Gui.class);
                    String[] samples = {"Plain text, nothing set", "\u00a7lBold\u00a7r then plain", "\u00a76Aer\u00a70 (air) \u00a72Terra\u00a70", "\u00a7kObfuscated\u00a7r plain", "\u00a7nUnderlined\u00a7r plain", "plain again at the end"};
                    LOGGER.info("  tcfont: {} drawing with {}", type.getName(), drawString);
                    mc.displayGuiScreen(new net.minecraft.client.gui.GuiScreen() {
                        @Override
                        public void drawScreen(int mouseX, int mouseY, float partialTicks) {
                            drawRect(20, 20, 300, 150, 0xFFF0E8D0);
                            try {
                                for (int i = 0; i < samples.length; i++) drawString.invoke(font, samples[i], 30, 30 + i * 18, 0);
                                drawRect(310, 20, 460, 230, 0xFFF0E8D0);
                                String page = net.minecraft.client.resources.I18n.format("tc.research_page.ASPECTS.2").replaceAll("<BR>", "\n\n");
                                split.invoke(font, page, 315, 25, 140, 0, this);
                            } catch (ReflectiveOperationException e) {
                                LOGGER.warn("  tcfont draw: {}", e.toString());
                            }
                        }
                    });
                } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                    LOGGER.warn("  tcfont: {}", e instanceof java.lang.reflect.InvocationTargetException ? ((java.lang.reflect.InvocationTargetException) e).getCause() : e, e);
                }
                break;
            }
            case "tccrucible": {
                // A crucible at x y z given a crucible recipe's aspects, and its catalyst dropped in (tccrucible x y z <research key>).
                BlockPos pos = at(mc, words[1], words[2], words[3]);
                onServer(mc, () -> {
                    try {
                        net.minecraft.world.WorldServer world = mc.getIntegratedServer().getWorld(mc.player.dimension);
                        ClassLoader loader = net.minecraft.item.Item.getByNameOrId("thaumcraft:wandcasting").getClass().getClassLoader();
                        Class<?> crucible = Class.forName("thaumcraft.api.crafting.CrucibleRecipe", true, loader);
                        java.util.List<?> recipes = (java.util.List<?>) Class.forName("thaumcraft.api.ThaumcraftApi", true, loader).getMethod("getCraftingRecipes").invoke(null);
                        for (Object recipe : recipes) {
                            if (!crucible.isInstance(recipe) || !words[4].equals(crucible.getField("key").get(recipe))) continue;
                            Object aspects = crucible.getField("aspects").get(recipe);
                            Object tile = world.getTileEntity(pos);
                            Object pot = tile.getClass().getField("aspects").get(tile);
                            pot.getClass().getMethod("add", aspects.getClass()).invoke(pot, aspects);
                            ((net.minecraft.tileentity.TileEntity) tile).markDirty();
                            world.notifyBlockUpdate(pos, world.getBlockState(pos), world.getBlockState(pos), 3);
                            Object catalyst = crucible.getField("catalyst").get(recipe);
                            if (catalyst instanceof java.util.List) catalyst = ((java.util.List<?>) catalyst).get(0);
                            if (words.length > 5 && words[5].equals("nocatalyst")) {
                                LOGGER.info("  tccrucible {}: aspects of {} added; catalyst {}", pos, words[4], catalyst);
                                return;
                            }
                            net.minecraft.item.ItemStack stack = ((net.minecraft.item.ItemStack) catalyst).copy();
                            if (stack.getMetadata() == 32767) stack.setItemDamage(0);
                            net.minecraft.entity.item.EntityItem item = new net.minecraft.entity.item.EntityItem(world, pos.getX() + 0.5D, pos.getY() + 1.2D, pos.getZ() + 0.5D, stack);
                            item.motionX = item.motionY = item.motionZ = 0.0D;
                            // Thrown by the player: the crucible crafts only with the thrower's research.
                            item.setThrower(mc.player.getName());
                            world.spawnEntity(item);
                            LOGGER.info("  tccrucible {}: {} -> {} with {}", pos, stack, crucible.getMethod("getRecipeOutput").invoke(recipe), pot);
                            return;
                        }
                        LOGGER.info("  tccrucible: no recipe {}", words[4]);
                    } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                        LOGGER.warn("  tccrucible {}: {}", pos, e instanceof java.lang.reflect.InvocationTargetException ? ((java.lang.reflect.InvocationTargetException) e).getCause() : e, e);
                    }
                });
                break;
            }
            case "invcount": {
                // How many of an item (and data value) the player carries, on the server: invcount <item> [meta].
                net.minecraft.item.Item item = net.minecraft.item.Item.getByNameOrId(words[1]);
                int meta = words.length > 2 ? Integer.parseInt(words[2]) : -1;
                onServer(mc, () -> {
                    net.minecraft.entity.player.EntityPlayerMP player = mc.getIntegratedServer().getPlayerList().getPlayerByUUID(mc.player.getUniqueID());
                    int count = 0;
                    for (net.minecraft.item.ItemStack stack : player.inventory.mainInventory) {
                        if (stack.getItem() == item && (meta < 0 || stack.getMetadata() == meta)) count += stack.getCount();
                    }
                    LOGGER.info("  invcount {} {}: {}", words[1], meta, count);
                });
                break;
            }
            case "serverdrop": {
                // The held stack dropped by the server's player, as the drop key's packet does (Forge's toss event included).
                onServer(mc, () -> {
                    net.minecraft.entity.player.EntityPlayerMP player = mc.getIntegratedServer().getPlayerList().getPlayerByUUID(mc.player.getUniqueID());
                    net.minecraft.entity.item.EntityItem dropped = player.dropItem(true);
                    LOGGER.info("  serverdrop: {} thrower data {}", dropped == null ? null : dropped.getItem(), dropped == null ? null : dropped.getEntityData());
                });
                break;
            }
            case "entitynbt": {
                // What the server's nearest entity of a type saves, and its AI tasks running: entitynbt <entity id> <radius>.
                net.minecraft.util.ResourceLocation type = new net.minecraft.util.ResourceLocation(words[1]);
                double radius = Double.parseDouble(words[2]);
                onServer(mc, () -> {
                    for (net.minecraft.entity.Entity entity : mc.getIntegratedServer().getWorld(mc.player.dimension).loadedEntityList) {
                        if (!type.equals(net.minecraft.entity.EntityList.getKey(entity)) || entity.getDistance(mc.player) > radius) continue;
                        StringBuilder tasks = new StringBuilder();
                        if (entity instanceof net.minecraft.entity.EntityLiving) {
                            for (net.minecraft.entity.ai.EntityAITasks.EntityAITaskEntry task : ((net.minecraft.entity.EntityLiving) entity).tasks.taskEntries) {
                                tasks.append(task.action.getClass().getSimpleName()).append(task.using ? "*" : "").append(' ');
                            }
                        }
                        LOGGER.info("  entitynbt {} at {}: tasks [{}] {}", words[1], entity.getPosition(), tasks.toString().trim(), entity.writeToNBT(new net.minecraft.nbt.NBTTagCompound()));
                        return;
                    }
                    LOGGER.info("  entitynbt {}: none", words[1]);
                });
                break;
            }
            case "bauble": {
                // A Baubles (1.7.10) slot filled through Baubles' own API, as its inventory screen does: bauble <slot> <item> [meta] [nbt];
                // "bauble list" prints the slots.
                onServer(mc, () -> {
                    try {
                        net.minecraft.entity.player.EntityPlayerMP player = mc.getIntegratedServer().getPlayerList().getPlayerByUUID(mc.player.getUniqueID());
                        ClassLoader loader = net.minecraft.item.Item.getByNameOrId("thaumcraft:wandcasting").getClass().getClassLoader();
                        net.minecraft.inventory.IInventory baubles = (net.minecraft.inventory.IInventory) Class.forName("baubles.api.BaublesApi", true, loader)
                                .getMethod("getBaubles", net.minecraft.entity.player.EntityPlayer.class).invoke(null, player);
                        if (!"list".equals(words[1])) {
                            net.minecraft.item.Item item = net.minecraft.item.Item.getByNameOrId(words[2]);
                            net.minecraft.item.ItemStack stack = new net.minecraft.item.ItemStack(item, 1, words.length > 3 ? Integer.parseInt(words[3]) : 0);
                            if (words.length > 4) stack.setTagCompound(net.minecraft.nbt.JsonToNBT.getTagFromJson(String.join(" ", java.util.Arrays.copyOfRange(words, 4, words.length))));
                            baubles.setInventorySlotContents(Integer.parseInt(words[1]), stack);
                        }
                        StringBuilder out = new StringBuilder();
                        for (int i = 0; i < baubles.getSizeInventory(); i++) {
                            net.minecraft.item.ItemStack s = baubles.getStackInSlot(i);
                            out.append(i).append('=').append(s == null || s.isEmpty() ? "-" : s.getItem().getRegistryName() + "@" + s.getMetadata() + (s.hasTagCompound() ? s.getTagCompound() : "")).append("; ");
                        }
                        LOGGER.info("  bauble: {}", out);
                    } catch (Exception | LinkageError e) {
                        LOGGER.warn("  bauble: {}", e instanceof java.lang.reflect.InvocationTargetException ? ((java.lang.reflect.InvocationTargetException) e).getCause() : e, e);
                    }
                });
                break;
            }
            case "provider": {
                // The client world's provider: its class, sky light, brightness table (what dark places draw as), fog.
                net.minecraft.world.WorldProvider provider = mc.world.provider;
                float[] table = provider.getLightBrightnessTable();
                StringBuilder levels = new StringBuilder();
                for (int i = 0; i < table.length; i += 3) levels.append(i).append('=').append(String.format("%.3f", table[i])).append(' ');
                LOGGER.info("  provider {} dim {}: hasSkyLight {} nether {} surface {} brightness [{}] sunBrightness {} gamma {} chunks rendered {}",
                        provider.getClass().getName(), provider.getDimension(), provider.hasSkyLight(), provider.isNether(), provider.isSurfaceWorld(),
                        levels.toString().trim(), String.format("%.3f", mc.world.getSunBrightness(1.0F)), mc.gameSettings.gammaSetting,
                        mc.renderGlobal.getDebugInfoRenders());
                break;
            }
            case "serverclick": {
                // The held item's right-click on a block run on the server's player, as the use packet does (serverclick x y z face):
                // Forge's onItemUseFirst, the block's activation, the item's use; with what each returns.
                BlockPos pos = at(mc, words[1], words[2], words[3]);
                net.minecraft.util.EnumFacing face = net.minecraft.util.EnumFacing.byName(words.length > 4 ? words[4] : "up");
                onServer(mc, () -> {
                    try {
                        net.minecraft.entity.player.EntityPlayerMP p = mc.getIntegratedServer().getPlayerList().getPlayerByUUID(mc.player.getUniqueID());
                        net.minecraft.util.EnumActionResult result = p.interactionManager.processRightClickBlock(p, p.world, p.getHeldItemMainhand(),
                                net.minecraft.util.EnumHand.MAIN_HAND, pos, face, 0.5F, 0.5F, 0.5F);
                        LOGGER.info("  serverclick {} {}: {} with {}", pos, face, result, p.getHeldItemMainhand().getTagCompound());
                    } catch (RuntimeException | LinkageError e) {
                        LOGGER.warn("  serverclick {}: {}", pos, e.toString(), e);
                    }
                });
                break;
            }
            case "golemliquid": {
                // A decanting golem's view, by Thaumcraft's own helpers: the liquids its tank is missing and where it would
                // fetch each (golemliquid).
                onServer(mc, () -> {
                    try {
                        net.minecraft.entity.player.EntityPlayerMP p = mc.getIntegratedServer().getPlayerList().getPlayerByUUID(mc.player.getUniqueID());
                        net.minecraft.entity.Entity golem = null;
                        for (net.minecraft.entity.Entity e : p.world.loadedEntityList) {
                            if (e.getClass().getName().endsWith("EntityGolemBase") && (golem == null || p.getDistanceSq(e) < p.getDistanceSq(golem))) golem = e;
                        }
                        if (golem == null) {
                            LOGGER.info("  golemliquid: no golem");
                            return;
                        }
                        ClassLoader loader = golem.getClass().getClassLoader();
                        Class<?> helper = Class.forName("thaumcraft.common.entities.golems.GolemHelper", true, loader);
                        java.util.List<?> missing = (java.util.List<?>) helper.getMethod("getMissingLiquids", golem.getClass()).invoke(null, golem);
                        StringBuilder out = new StringBuilder();
                        for (Object stack : missing) {
                            Object where = helper.getMethod("findPossibleLiquid", net.minecraftforge.fluids.FluidStack.class, golem.getClass()).invoke(null, stack, golem);
                            out.append(((net.minecraftforge.fluids.FluidStack) stack).getFluid().getName()).append(" -> ").append(where).append("; ");
                        }
                        StringBuilder ids = new StringBuilder();
                        for (java.util.Map.Entry<net.minecraftforge.fluids.Fluid, Integer> entry : net.minecraftforge.fluids.FluidRegistry.getRegisteredFluidIDs().entrySet()) {
                            net.minecraftforge.fluids.Fluid back = com.michaelsebero.portium.mods107.shim.WorldShims107.fluidById(entry.getValue());
                            ids.append(entry.getKey().getName()).append('=').append(entry.getValue()).append(" shimId ")
                                    .append(com.michaelsebero.portium.mods107.shim.WorldShims107.fluidId(entry.getKey())).append(" back ")
                                    .append(back == null ? null : back.getName()).append("; ");
                        }
                        LOGGER.info("  golemliquid: missing {} [{}]; ids {} water {}", missing.size(), out, ids,
                                com.michaelsebero.portium.mods107.shim.WorldShims107.fluidId(net.minecraftforge.fluids.FluidRegistry.WATER));
                    } catch (Exception | LinkageError e) {
                        LOGGER.warn("  golemliquid: {}", e instanceof java.lang.reflect.InvocationTargetException ? ((java.lang.reflect.InvocationTargetException) e).getCause() : e, e);
                    }
                });
                break;
            }
            case "captain": {
                // A pillager wearing the ominous banner, as patrols and raids make their leaders (captain x y z).
                BlockPos pos = at(mc, words[1], words[2], words[3]);
                onServer(mc, () -> {
                    net.minecraft.world.WorldServer world = mc.getIntegratedServer().getWorld(mc.player.dimension);
                    com.michaelsebero.portium.entity.monster.EntityPillager pillager = new com.michaelsebero.portium.entity.monster.EntityPillager(world);
                    pillager.setLocationAndAngles(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.0F, 0.0F);
                    pillager.setItemStackToSlot(net.minecraft.inventory.EntityEquipmentSlot.HEAD, com.michaelsebero.portium.entity.raid.OminousBanner.create());
                    pillager.setNoAI(true);
                    world.spawnEntity(pillager);
                    LOGGER.info("  captain at {}: head {}", pos, pillager.getItemStackFromSlot(net.minecraft.inventory.EntityEquipmentSlot.HEAD).getTagCompound());
                });
                break;
            }
            case "entitymerge": {
                // NBT merged into the nearest server-side entity of a type (entitymerge <id> <radius> <nbt>), as /data merge does.
                net.minecraft.util.ResourceLocation id = new net.minecraft.util.ResourceLocation(words[1]);
                double radius = Double.parseDouble(words[2]);
                String json = String.join(" ", java.util.Arrays.copyOfRange(words, 3, words.length));
                onServer(mc, () -> {
                    try {
                        net.minecraft.entity.player.EntityPlayerMP p = mc.getIntegratedServer().getPlayerList().getPlayerByUUID(mc.player.getUniqueID());
                        net.minecraft.entity.Entity best = null;
                        for (net.minecraft.entity.Entity e : p.world.getEntitiesWithinAABBExcludingEntity(p, p.getEntityBoundingBox().grow(radius))) {
                            if (!id.equals(net.minecraft.entity.EntityList.getKey(e))) continue;
                            if (best == null || p.getDistanceSq(e) < p.getDistanceSq(best)) best = e;
                        }
                        if (best == null) {
                            LOGGER.info("  entitymerge {}: none", id);
                            return;
                        }
                        net.minecraft.nbt.NBTTagCompound tag = best.writeToNBT(new net.minecraft.nbt.NBTTagCompound());
                        tag.merge(net.minecraft.nbt.JsonToNBT.getTagFromJson(json));
                        java.util.UUID uuid = best.getUniqueID();
                        best.readFromNBT(tag);
                        best.setUniqueId(uuid);
                        LOGGER.info("  entitymerge {}: {}", id, json);
                    } catch (Exception | LinkageError e) {
                        LOGGER.warn("  entitymerge {}: {}", id, e.toString(), e);
                    }
                });
                break;
            }
            case "warpevent": {
                // Thaumcraft 1.7.10's warp event roll for the player, run n times (warpevent <n>): what warp does over time.
                int times = Integer.parseInt(words[1]);
                onServer(mc, () -> {
                    try {
                        net.minecraft.entity.player.EntityPlayerMP p = mc.getIntegratedServer().getPlayerList().getPlayerByUUID(mc.player.getUniqueID());
                        ClassLoader loader = net.minecraft.item.Item.getByNameOrId("thaumcraft:wandcasting").getClass().getClassLoader();
                        java.lang.reflect.Method check = Class.forName("thaumcraft.common.lib.WarpEvents", true, loader).getMethod("checkWarpEvent", net.minecraft.entity.player.EntityPlayer.class);
                        for (int i = 0; i < times; i++) check.invoke(null, p);
                        LOGGER.info("  warpevent x{}: effects {}", times, p.getActivePotionEffects());
                    } catch (Exception | LinkageError e) {
                        LOGGER.warn("  warpevent: {}", e instanceof java.lang.reflect.InvocationTargetException ? ((java.lang.reflect.InvocationTargetException) e).getCause() : e, e);
                    }
                });
                break;
            }
            case "mine": {
                // The server's player breaks a block with the held item, as a finished dig does (mine x y z): the tool's
                // own hooks (a tree feller's) run.
                BlockPos pos = at(mc, words[1], words[2], words[3]);
                onServer(mc, () -> {
                    net.minecraft.entity.player.EntityPlayerMP p = mc.getIntegratedServer().getPlayerList().getPlayerByUUID(mc.player.getUniqueID());
                    boolean broken = p.interactionManager.tryHarvestBlock(pos);
                    LOGGER.info("  mine {}: {} with {}", pos, broken, p.getHeldItemMainhand());
                });
                break;
            }
            case "player": {
                // The server's player: position, health and absorption, step height, flying, armour.
                onServer(mc, () -> {
                    net.minecraft.entity.player.EntityPlayerMP p = mc.getIntegratedServer().getPlayerList().getPlayerByUUID(mc.player.getUniqueID());
                    StringBuilder armour = new StringBuilder();
                    for (net.minecraft.item.ItemStack s : p.inventory.armorInventory) armour.append(s.isEmpty() ? "-" : s.getItem().getRegistryName()).append(' ');
                    LOGGER.info("  player: at ({}, {}, {}) health {} absorption {} stepHeight {} flying {} onGround {} motion ({}, {}, {}) armour [{}] mode {} effects {}",
                            String.format("%.2f", p.posX), String.format("%.2f", p.posY), String.format("%.2f", p.posZ), p.getHealth(), p.getAbsorptionAmount(),
                            p.stepHeight, p.capabilities.isFlying, p.onGround, String.format("%.3f", p.motionX), String.format("%.3f", p.motionY),
                            String.format("%.3f", p.motionZ), armour.toString().trim(), p.interactionManager.getGameType(), p.getActivePotionEffects());
                });
                break;
            }
            case "perm": {
                // The server's view of the player's command permission: levels, cheats, owner.
                onServer(mc, () -> {
                    net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                    net.minecraft.entity.player.EntityPlayerMP player = server.getPlayerList().getPlayerByUUID(mc.player.getUniqueID());
                    StringBuilder levels = new StringBuilder();
                    for (int level = 0; level <= 4; level++) levels.append(level).append('=').append(player.canUseCommand(level, "")).append(' ');
                    LOGGER.info("  perm: {}; canSendCommands {}; commands allowed {}; owner {} vs {}; portium level {}", levels.toString().trim(),
                            server.getPlayerList().canSendCommands(player.getGameProfile()), server.worlds[0].getWorldInfo().areCommandsAllowed(),
                            server.getServerOwner(), player.getGameProfile().getName(), com.michaelsebero.portium.command.CommandSource.of(player).getPermissionLevel());
                });
                break;
            }
            case "collide": {
                // The collision boxes a block gives an entity filling its space (collide x y z), on the server.
                BlockPos pos = at(mc, words[1], words[2], words[3]);
                onServer(mc, () -> {
                    net.minecraft.world.WorldServer world = mc.getIntegratedServer().getWorld(mc.player.dimension);
                    net.minecraft.block.state.IBlockState state = world.getBlockState(pos);
                    java.util.List<net.minecraft.util.math.AxisAlignedBB> boxes = new java.util.ArrayList<>();
                    state.addCollisionBoxToList(world, pos, new net.minecraft.util.math.AxisAlignedBB(pos), boxes, null, false);
                    LOGGER.info("  collide {} {}: {} box(es) {}; getCollisionBoundingBox {}", pos, state, boxes.size(), boxes, state.getCollisionBoundingBox(world, pos));
                });
                break;
            }
            case "cavecheck": {
                // Air in the ground just under the village pieces around the player (cavecheck <chunk radius>): from 8 below each piece to its floor,
                // 4 blocks around it; after the terrain's fitting that's solid, so air there is a cave through the village.
                int radius = Integer.parseInt(words[1]);
                onServer(mc, () -> {
                    net.minecraft.world.WorldServer world = mc.getIntegratedServer().getWorld(mc.player.dimension);
                    int cx = (int) Math.floor(mc.player.posX) >> 4, cz = (int) Math.floor(mc.player.posZ) >> 4;
                    java.util.Set<net.minecraft.world.gen.structure.StructureBoundingBox> pieces = new java.util.LinkedHashSet<>();
                    for (int x = cx - radius; x <= cx + radius; x++) for (int z = cz - radius; z <= cz + radius; z++) {
                        pieces.addAll(com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.rigidPiecesNear(world, x, z));
                    }
                    int air = 0, checked = 0;
                    int[] byDepth = new int[9];
                    java.util.List<String> samples = new java.util.ArrayList<>();
                    BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
                    for (net.minecraft.world.gen.structure.StructureBoundingBox piece : pieces) {
                        for (int x = piece.minX - 4; x <= piece.maxX + 4; x++) for (int z = piece.minZ - 4; z <= piece.maxZ + 4; z++) {
                            if (!world.isBlockLoaded(at.setPos(x, 64, z))) continue;
                            for (int y = Math.max(1, piece.minY - 8); y < piece.minY; y++) {
                                checked++;
                                if (world.getBlockState(at.setPos(x, y, z)).getMaterial() == net.minecraft.block.material.Material.AIR) {
                                    air++;
                                    byDepth[Math.min(8, piece.minY - y)]++;
                                    boolean inside = x >= piece.minX && x <= piece.maxX && z >= piece.minZ && z <= piece.maxZ;
                                    if (samples.size() < 12 && air % 150 == 1) samples.add(at.toString() + (inside ? " under" : " beside") + " piece y" + piece.minY
                                            + " ground " + world.getHeight(x, z));
                                }
                            }
                        }
                    }
                    LOGGER.info("  cavecheck: {} pieces, {} blocks under them checked, {} air; by depth below the piece {}; e.g. {}", pieces.size(), checked, air,
                            java.util.Arrays.toString(byDepth), samples);
                });
                break;
            }
            case "instructure": {
                // The server's "inside a structure" answer at the player (instructure <name>), and the nearest start it locates.
                onServer(mc, () -> {
                    net.minecraft.world.WorldServer world = mc.getIntegratedServer().getWorld(mc.player.dimension);
                    BlockPos pos = new BlockPos(mc.player);
                    LOGGER.info("  instructure {} at {}: inside {}, nearest {}", words[1], pos, world.getChunkProvider().isInsideStructure(world, words[1], pos),
                            world.findNearestStructure(words[1], pos, false));
                });
                break;
            }
            case "golemwatch": {
                // The nearest Thaumcraft golem's height, ground contact and vertical motion now (repeat with wait 1 to follow it).
                onServer(mc, () -> {
                    for (net.minecraft.entity.Entity entity : mc.getIntegratedServer().getWorld(mc.player.dimension).loadedEntityList) {
                        if (!"thaumcraft:golem".equals(String.valueOf(net.minecraft.entity.EntityList.getKey(entity)))) continue;
                        LOGGER.info("  golemwatch y{} my{} {} collidedVertically {}", String.format("%.3f", entity.posY), String.format("%.3f", entity.motionY),
                                entity.onGround ? "ground" : "air", entity.collidedVertically);
                        return;
                    }
                });
                break;
            }
            case "aspects107": {
                // Thaumcraft's aspects of an item: aspects107 <item id> [meta] (the crucible and the thaumometer use them).
                try {
                    net.minecraft.item.Item item = net.minecraft.item.Item.getByNameOrId(words[1]);
                    net.minecraft.item.Item probe = net.minecraft.item.Item.getByNameOrId("thaumcraft:wandcasting");
                    if (item == null || probe == null) { LOGGER.warn("  aspects107: no item {}", words[1]); break; }
                    Class<?> manager = Class.forName("thaumcraft.common.lib.crafting.ThaumcraftCraftingManager", true, probe.getClass().getClassLoader());
                    Object list = manager.getMethod("getObjectTags", net.minecraft.item.ItemStack.class)
                            .invoke(null, new net.minecraft.item.ItemStack(item, 1, words.length > 2 ? Integer.parseInt(words[2]) : 0));
                    StringBuilder found = new StringBuilder();
                    if (list != null) {
                        for (Object aspect : (Object[]) list.getClass().getMethod("getAspects").invoke(list)) {
                            if (aspect == null) continue;
                            Object amount = list.getClass().getMethod("getAmount", aspect.getClass()).invoke(list, aspect);
                            found.append(aspect.getClass().getMethod("getTag").invoke(aspect)).append('=').append(amount).append(' ');
                        }
                    }
                    LOGGER.info("  aspects107 {}: {}", words[1], list == null ? "null" : found.toString().trim());
                } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                    LOGGER.warn("  aspects107 {}: {}", words[1], e instanceof java.lang.reflect.InvocationTargetException ? ((java.lang.reflect.InvocationTargetException) e).getCause() : e, e);
                }
                break;
            }
            case "entities": {
                // Server-side entities of a type within a radius of the player: entities <entity id> <radius>.
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                if (server == null) break;
                net.minecraft.util.ResourceLocation type = new net.minecraft.util.ResourceLocation(words[1]);
                double radius = Double.parseDouble(words[2]);
                int found = 0;
                for (net.minecraft.entity.Entity entity : server.getWorld(mc.player.dimension).loadedEntityList) {
                    // "*" lists every entity but players, by its id.
                    boolean any = "minecraft:*".equals(type.toString()) && !(entity instanceof net.minecraft.entity.player.EntityPlayer);
                    if (!any && !type.equals(net.minecraft.entity.EntityList.getKey(entity)) || mc.player.getDistance(entity) > radius) continue;
                    found++;
                    if (any) LOGGER.info("  entity {}", net.minecraft.entity.EntityList.getKey(entity));
                    String extra = entity instanceof net.minecraft.entity.EntityLivingBase ? "health " + ((net.minecraft.entity.EntityLivingBase) entity).getHealth() : "";
                    if (entity instanceof com.michaelsebero.portium.entity.monster.EntityRavager) {
                        com.michaelsebero.portium.entity.monster.EntityRavager ravager = (com.michaelsebero.portium.entity.monster.EntityRavager) entity;
                        extra += ", attack " + ravager.getAttackTick() + ", stun " + ravager.getStunTick() + ", roar " + ravager.getRoarTick();
                    }
                    if (entity instanceof net.minecraft.entity.item.EntityItem) {
                        net.minecraft.item.ItemStack item = ((net.minecraft.entity.item.EntityItem) entity).getItem();
                        extra = item.getCount() + "x " + item.getItem().getRegistryName() + "@" + item.getMetadata();
                    }
                    if (entity instanceof net.minecraft.entity.projectile.EntityArrow) {
                        net.minecraft.nbt.NBTTagCompound tag = entity.writeToNBT(new net.minecraft.nbt.NBTTagCompound());
                        extra = "inGround " + tag.getByte("inGround") + ", pickup " + tag.getByte("pickup") + ", pierce " + tag.getByte("PierceLevel")
                                + ", crossbow " + tag.getBoolean("ShotFromCrossbow") + ", crit " + tag.getBoolean("crit");
                    }
                    LOGGER.info("  {} at ({}, {}, {}) motion ({}, {}, {}) {}", type, String.format("%.2f", entity.posX), String.format("%.2f", entity.posY),
                            String.format("%.2f", entity.posZ), String.format("%.2f", entity.motionX), String.format("%.2f", entity.motionY),
                            String.format("%.2f", entity.motionZ), extra);
                }
                LOGGER.info("  entities {} within {}: {}", type, radius, found);
                break;
            }
            case "held": {
                net.minecraft.item.ItemStack stack = mc.player.getHeldItemMainhand();
                LOGGER.info("  held: {} {}", stack, stack.getTagCompound());
                break;
            }
            case "jigsawsurvey": {
                net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
                int radius = Integer.parseInt(words[1]);
                if (server != null) server.addScheduledTask(() -> com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.survey(
                        server.getWorld(mc.player.dimension), radius));
                break;
            }
            case "audit116": {
                // Every block and item 1.16.5's language file names, checked against what 1.13 names resolve to here.
                java.io.File lang = new java.io.File("assetmover/assets/" + com.michaelsebero.portium.Tags.MOD_ID + "/lang_1_16/en_us.json");
                com.google.gson.JsonObject keys;
                try (java.io.Reader reader = new java.io.InputStreamReader(new java.io.FileInputStream(lang), java.nio.charset.StandardCharsets.UTF_8)) {
                    keys = new com.google.gson.JsonParser().parse(reader).getAsJsonObject();
                } catch (java.io.IOException e) {
                    LOGGER.warn("  audit116: can't read {}", lang);
                    break;
                }
                java.util.List<String> missingBlocks = new java.util.ArrayList<>();
                java.util.List<String> missingItems = new java.util.ArrayList<>();
                int blocks = 0;
                int items = 0;
                for (java.util.Map.Entry<String, com.google.gson.JsonElement> entry : keys.entrySet()) {
                    String key = entry.getKey();
                    String[] parts = key.split("\\.");
                    if (parts.length != 3 || !"minecraft".equals(parts[1])) continue;
                    String name = "minecraft:" + parts[2];
                    if ("block".equals(parts[0])) {
                        blocks++;
                        if (!com.michaelsebero.portium.compat.LegacyBlockStates.exists(name)) missingBlocks.add(parts[2]);
                    } else if ("item".equals(parts[0])) {
                        items++;
                        if (com.michaelsebero.portium.compat.LegacyItems.resolve(name) == null) missingItems.add(parts[2]);
                    }
                }
                LOGGER.info("  audit116 blocks {}/{} resolve; missing: {}", blocks - missingBlocks.size(), blocks, missingBlocks);
                LOGGER.info("  audit116 items {}/{} resolve; missing: {}", items - missingItems.size(), items, missingItems);
                java.util.Map<String, java.util.List<String>> missing = new java.util.LinkedHashMap<>();
                java.util.Map<String, Integer> totals = new java.util.LinkedHashMap<>();
                for (java.util.Map.Entry<String, com.google.gson.JsonElement> entry : keys.entrySet()) {
                    String[] parts = entry.getKey().split("\\.");
                    if (parts.length != 3 || !"minecraft".equals(parts[1])) continue;
                    net.minecraft.util.ResourceLocation id = new net.minecraft.util.ResourceLocation("minecraft", parts[2]);
                    boolean found;
                    switch (parts[0]) {
                        case "entity":
                            net.minecraft.util.ResourceLocation legacy = com.michaelsebero.portium.command.arguments.selector.EntityTypes.toLegacy(id);
                            found = net.minecraft.entity.EntityList.isRegistered(legacy) || net.minecraft.entity.EntityList.isRegistered(id)
                                    || "player".equals(parts[2]) || "lightning_bolt".equals(parts[2]) || "fishing_bobber".equals(parts[2]);
                            break;
                        case "biome":
                            found = net.minecraftforge.fml.common.registry.ForgeRegistries.BIOMES.containsKey(id)
                                    || net.minecraftforge.fml.common.registry.ForgeRegistries.BIOMES
                                    .containsKey(new net.minecraft.util.ResourceLocation(com.michaelsebero.portium.compat.LegacyBiomes.toLegacy(id.toString())));
                            break;
                        case "effect":
                            found = net.minecraftforge.fml.common.registry.ForgeRegistries.POTIONS.containsKey(id);
                            break;
                        case "enchantment":
                            found = net.minecraftforge.fml.common.registry.ForgeRegistries.ENCHANTMENTS.containsKey(id);
                            break;
                        default:
                            continue;
                    }
                    totals.merge(parts[0], 1, Integer::sum);
                    if (!found) missing.computeIfAbsent(parts[0], k -> new java.util.ArrayList<>()).add(parts[2]);
                }
                for (java.util.Map.Entry<String, Integer> total : totals.entrySet()) {
                    java.util.List<String> gone = missing.getOrDefault(total.getKey(), java.util.Collections.emptyList());
                    LOGGER.info("  audit116 {} {}/{} resolve; missing: {}", total.getKey(), total.getValue() - gone.size(), total.getValue(), gone);
                }
                break;
            }
            case "music":
                // The music the game would choose now (its type's sound).
                LOGGER.info("  music: {}", mc.getAmbientMusicType().getMusicLocation().getSoundName());
                break;
            case "modbegin":
                ModTest.begin(words[1]);
                break;
            case "modend":
                ModTest.end(words[1]);
                break;
            case "moditems":
                ModTest.items(mc, words[1]);
                break;
            case "modblocks":
                ModTest.blocks(mc, words[1]);
                break;
            case "modguis": {
                // Opens every block entity screen of the blocks `modblocks` placed: expands into script lines.
                List<String> expanded = ModTest.guis(mc);
                expanded.add("modguisummary " + words[1]);
                for (int i = expanded.size() - 1; i >= 0; i--) this.lines.addFirst(expanded.get(i));
                break;
            }
            case "modgui":
                ModTest.gui(mc, at(mc, words[1], words[2], words[3]));
                break;
            case "modguicheck":
                ModTest.guiCheck(mc, at(mc, words[1], words[2], words[3]));
                break;
            case "modguisummary":
                ModTest.guiSummary(words[1]);
                break;
            case "modentities":
                ModTest.entities(mc, words[1]);
                break;
            case "modentitycheck":
                ModTest.entityCheck(mc, words[1]);
                break;
            case "modparticles":
                ModTest.particles(mc, words[1]);
                break;
            case "modparticlecheck":
                ModTest.particleCheck(words[1]);
                break;
            case "mapdecor": {
                // The held map's markers as the client has them: key, type, icon, position, rotation, name.
                net.minecraft.item.ItemStack stack = mc.player.getHeldItemMainhand();
                if (!(stack.getItem() instanceof net.minecraft.item.ItemMap)) {
                    LOGGER.info("  mapdecor: not a map");
                    break;
                }
                net.minecraft.world.storage.MapData data = ((net.minecraft.item.ItemMap) stack.getItem()).getMapData(stack, mc.world);
                if (data == null) break;
                for (java.util.Map.Entry<String, net.minecraft.world.storage.MapDecoration> entry : data.mapDecorations.entrySet()) {
                    net.minecraft.world.storage.MapDecoration d = entry.getValue();
                    LOGGER.info("  mapdecor {} {} icon={} at {},{} rot={} name={}", entry.getKey(), d.getType(), d.getImage(), d.getX(), d.getY(), d.getRotation(),
                            ((com.michaelsebero.portium.item.IMapDecorationName) d).portium$getName());
                }
                break;
            }
            case "screen":
                LOGGER.info("  screen: {}", mc.currentScreen == null ? "none" : mc.currentScreen.getClass().getName());
                break;
            case "log":
                LOGGER.info("  {}", line.substring(4));
                break;
            case "quit":
                mc.shutdown();
                break;
            default:
                LOGGER.warn("Unknown script line: {}", line);
        }
    }

    /** A press and release of a mouse button on the open screen, at scaled coordinates. */
    private static void click(int x, int y, int button) {
        net.minecraft.client.gui.GuiScreen screen = Minecraft.getMinecraft().currentScreen;
        if (screen == null) {
            LOGGER.warn("  no screen to click");
            return;
        }
        try {
            java.lang.reflect.Method pressed = net.minecraftforge.fml.common.ObfuscationReflectionHelper.findMethod(net.minecraft.client.gui.GuiScreen.class,
                    "func_73864_a", void.class, int.class, int.class, int.class);
            java.lang.reflect.Method released = net.minecraftforge.fml.common.ObfuscationReflectionHelper.findMethod(net.minecraft.client.gui.GuiScreen.class,
                    "func_146286_b", void.class, int.class, int.class, int.class);
            pressed.invoke(screen, x, y, button);
            released.invoke(screen, x, y, button);
            LOGGER.info("  clicked {} {} with {}", x, y, button);
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("  click failed", e instanceof java.lang.reflect.InvocationTargetException ? e.getCause() : e);
        }
    }
}
