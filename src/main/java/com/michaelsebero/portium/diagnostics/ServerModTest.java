package com.michaelsebero.portium.diagnostics;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * A bulk test of the mods' content on a dedicated server, with no client and no drawing: started with
 * {@code -Dportium.servertest=auto} (every namespace but the game's, Forge's and Portium's) or a comma-separated list
 * of namespaces. It generates new chunks (the mods' world generation), checks every item (sub-items, name, NBT, use
 * by a fake player), places every block that has an item (block entity, state, drops), spawns every entity, lets
 * them all run for a while, then breaks and removes them, and writes {@code portium-reports/servertest.txt}. The
 * server stops when it's done. Failures are caught one by one; problems Portium switched off are listed too.
 */
public final class ServerModTest {

    private static final Logger LOGGER = LogManager.getLogger("Portium/ServerTest");
    /** Chunks generated each tick, and how far out (in chunks) from the test's corner. */
    private static final int CHUNKS_PER_TICK = 6;
    private static final int RADIUS = Integer.getInteger("portium.servertest.radius", 7);
    private static final int RUN_TICKS = Integer.getInteger("portium.servertest.ticks", 600);

    private final MinecraftServer server;
    private final WorldServer world;
    private final List<String> namespaces = new ArrayList<>();
    private final Map<String, List<String>> failures = new LinkedHashMap<>();
    private final Map<String, Integer> counts = new LinkedHashMap<>();
    private final List<BlockPos> placed = new ArrayList<>();
    private final List<Entity> spawned = new ArrayList<>();
    private final int problemsAtStart;
    private final long started = System.currentTimeMillis();
    private int tick;
    private int phase;
    private int chunk;
    private int ranFrom;
    private BlockPos origin;

    private ServerModTest(MinecraftServer server, String which) {
        this.server = server;
        this.world = server.getWorld(0);
        this.problemsAtStart = ProblemReport.count();
        TreeSet<String> found = new TreeSet<>();
        for (Item item : ForgeRegistries.ITEMS) found.add(namespace(item.getRegistryName()));
        for (Block block : ForgeRegistries.BLOCKS) found.add(namespace(block.getRegistryName()));
        for (EntityEntry entry : ForgeRegistries.ENTITIES) found.add(namespace(entry.getRegistryName()));
        found.remove("");
        if ("auto".equals(which)) {
            for (String each : found) if (!each.equals("minecraft") && !each.equals("forge") && !each.equals("portium") && !each.equals("fml")) this.namespaces.add(each);
        } else {
            for (String each : which.split(",")) if (!each.trim().isEmpty()) this.namespaces.add(each.trim());
        }
    }

    private static String namespace(ResourceLocation name) {
        return name == null ? "" : name.getNamespace();
    }

    /** Starts the test if the server was started for it. */
    public static void startIfAsked(MinecraftServer server) {
        String which = System.getProperty("portium.servertest");
        if (which == null || which.isEmpty()) return;
        ServerModTest test = new ServerModTest(server, which);
        LOGGER.info("Server test of {} (radius {} chunks, {} ticks)", test.namespaces, RADIUS, RUN_TICKS);
        MinecraftForge.EVENT_BUS.register(test);
    }

    private void fail(String what, String line) {
        this.failures.computeIfAbsent(what, key -> new ArrayList<>()).add(line.length() > 400 ? line.substring(0, 400) : line);
    }

    /**
     * What the test can't check of a thing as it makes it, listed apart from failures: an entity spawned bare (without the
     * data its mod always creates it with) whose own save code needs that data, a block whose own code makes no block
     * entity for its default state (one set by hand later: Thaumcraft's hole, Quark's magnetized block).
     */
    private final Map<String, List<String>> untestable = new LinkedHashMap<>();

    private void untestable(String what, String line) {
        this.untestable.computeIfAbsent(what, key -> new ArrayList<>()).add(line.length() > 400 ? line.substring(0, 400) : line);
    }

    /**
     * Whether a failure saving or loading a bare-spawned entity is its own code needing the data it is made with: a null
     * used first in the entity's mod's own code (not Minecraft's, Forge's, Portium's or the JDK's).
     */
    private static boolean needsSpawnData(Throwable failure, Entity entity) {
        Throwable cause = failure;
        while (cause.getCause() != null && cause.getCause() != cause) cause = cause.getCause();
        if (!(cause instanceof NullPointerException)) return false;
        String own = modRoot(entity.getClass().getName());
        for (StackTraceElement frame : cause.getStackTrace()) {
            String type = frame.getClassName();
            if (type.startsWith("java.") || type.startsWith("jdk.") || type.startsWith("sun.") || type.startsWith("net.minecraft.")
                    || type.startsWith("com.michaelsebero.") || type.startsWith("forge116.") || type.startsWith("mc116.")) continue;
            return modRoot(type).equals(own);
        }
        return false;
    }

    /** A class's mod package: its first two package names (com.simibubi.create, thaumcraft.common). */
    private static String modRoot(String type) {
        String[] parts = type.split("\\.");
        return parts.length > 2 ? parts[0] + "." + parts[1] : type;
    }

    private void count(String what, int n) {
        this.counts.merge(what, n, Integer::sum);
    }

    private static String describe(Throwable e) {
        StringBuilder text = new StringBuilder(e.toString());
        StackTraceElement[] frames = e.getStackTrace();
        for (int i = 0; i < Math.min(4, frames.length); i++) text.append(" @ ").append(frames[i].getClassName().replaceAll(".*\\.", "")).append('.').append(frames[i].getMethodName());
        return text.toString();
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        this.tick++;
        if (this.tick < 40) return;
        try {
            step();
        } catch (Throwable e) {
            fail("test itself", describe(e));
            LOGGER.error("Server test step {} failed", this.phase, e);
            this.phase = 6;
        }
    }

    private void step() {
        switch (this.phase) {
            case 0: {
                // New chunks well away from spawn, so the mods' generators run on ground nobody has generated.
                int side = RADIUS * 2 + 1;
                for (int i = 0; i < CHUNKS_PER_TICK && this.chunk < side * side; i++, this.chunk++) {
                    int cx = 300 + this.chunk % side - RADIUS;
                    int cz = 300 + this.chunk / side - RADIUS;
                    try {
                        this.world.getChunkProvider().provideChunk(cx, cz);
                        count("chunks generated", 1);
                    } catch (Throwable e) {
                        fail("world generation", "chunk " + cx + "," + cz + ": " + describe(e));
                    }
                }
                if (this.chunk >= side * side) {
                    LOGGER.info("Server test: {} chunks generated", this.chunk);
                    this.phase++;
                }
                return;
            }
            case 1:
                this.origin = new BlockPos(this.world.getSpawnPoint().getX() + 40, 120, this.world.getSpawnPoint().getZ() + 40);
                if (Boolean.getBoolean("portium.servertest.structures")) structures();
                items();
                dimensions();
                this.phase++;
                return;
            case 2:
                giantTrees();
                Terrain118Test.run(this.world, this::fail, this::count);
                Caves117Test.run(this.world, this.origin.add(0, 40, -60), this::fail, this::count);
                Caves117PlantsTest.run(this.world, this.origin.add(0, 40, -80), this::fail, this::count);
                Mobs117Test.run(this.world, this.origin.add(0, 40, -100), this::fail, this::count);
                Wild119Test.run(this.world, this.origin.add(0, 40, -120), this::fail, this::count);
                Frogs119Test.run(this.world, this.origin.add(0, 40, -140), this::fail, this::count);
                Deep119Test.run(this.world, this.origin.add(0, 40, -160), this::fail, this::count);
                Content120Test.run(this.world, this.origin.add(0, 40, -200), this::fail, this::count);
                modTrees();
                blocks();
                entities();
                this.ranFrom = this.tick;
                this.phase++;
                LOGGER.info("Server test: running {} ticks with {} blocks and {} entities", RUN_TICKS, this.placed.size(), this.spawned.size());
                return;
            case 3:
                if (this.tick - this.ranFrom >= RUN_TICKS) this.phase++;
                return;
            case 4:
                afterRunning();
                this.phase++;
                return;
            case 5:
                if (this.tick - this.ranFrom >= RUN_TICKS + 40) this.phase++;
                return;
            default:
                write();
                MinecraftForge.EVENT_BUS.unregister(this);
                this.server.initiateShutdown();
        }
    }

    private boolean ours(ResourceLocation name) {
        return name != null && this.namespaces.contains(name.getNamespace());
    }

    private void items() {
        FakePlayer player = FakePlayerFactory.getMinecraft(this.world);
        // A fake player has no connection; what a mod sends it (its screens, its sync packets) goes nowhere instead of failing.
        if (player.connection == null) new QuietConnection(this.server, player);
        BlockPos stand = this.origin.add(-20, 0, -20);
        vanillaBuckets(player, stand);
        this.world.setBlockState(stand.down(), Blocks.STONE.getDefaultState(), 2);
        for (Item item : ForgeRegistries.ITEMS) {
            ResourceLocation name = item.getRegistryName();
            if (!ours(name)) continue;
            count("items", 1);
            NonNullList<ItemStack> stacks = NonNullList.create();
            try {
                item.getSubItems(CreativeTabs.SEARCH, stacks);
            } catch (Throwable e) {
                fail("item sub-items", name + ": " + describe(e));
            }
            if (stacks.isEmpty()) stacks.add(new ItemStack(item));
            for (ItemStack stack : stacks.subList(0, Math.min(4, stacks.size()))) {
                count("item stacks", 1);
                try {
                    stack.getDisplayName();
                    stack.getMaxStackSize();
                    stack.getItemUseAction();
                    stack.getAttributeModifiers(net.minecraft.inventory.EntityEquipmentSlot.MAINHAND);
                    net.minecraftforge.event.ForgeEventFactory.getItemBurnTime(stack);
                } catch (Throwable e) {
                    fail("item properties", name + ": " + describe(e));
                }
                try {
                    ItemStack copy = new ItemStack(stack.writeToNBT(new NBTTagCompound()));
                    if (copy.getItem() != stack.getItem()) fail("item NBT", name + ": came back as " + copy.getItem().getRegistryName());
                } catch (Throwable e) {
                    fail("item NBT", name + ": " + describe(e));
                }
                // Used as a player would: in the air, then on a block, from a fake player at the test corner.
                ItemStack held = stack.copy();
                try {
                    player.setLocationAndAngles(stand.getX() + 0.5D, stand.getY(), stand.getZ() + 0.5D, 0.0F, 60.0F);
                    player.setHeldItem(EnumHand.MAIN_HAND, held);
                    held.useItemRightClick(this.world, player, EnumHand.MAIN_HAND);
                    player.setHeldItem(EnumHand.MAIN_HAND, stack.copy());
                    player.getHeldItemMainhand().onItemUse(player, this.world, stand.down(), EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 1.0F, 0.5F);
                    ItemStack ticked = player.getHeldItemMainhand();
                    ticked.getItem().onUpdate(ticked, this.world, player, 0, true);
                } catch (Throwable e) {
                    fail("item use", name + ": " + describe(e));
                } finally {
                    player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
                    player.inventory.clear();
                    player.openContainer = player.inventoryContainer;
                    for (BlockPos pos : BlockPos.getAllInBox(stand.add(-3, 0, -3), stand.add(3, 3, 3))) {
                        if (!this.world.isAirBlock(pos)) this.world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
                    }
                    this.world.setBlockState(stand.down(), Blocks.STONE.getDefaultState(), 2);
                }
            }
        }
        // Anything the uses put in the world is cleared off the corner.
        for (BlockPos pos : BlockPos.getAllInBox(stand.add(-3, 0, -3), stand.add(3, 3, 3))) this.world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
    }

    /**
     * Vanilla water and lava buckets pour where the player looks, whatever the mods add: in front of a wall at eye
     * level (looking straight ahead, south) and on the floor in front (looking 60 degrees down).
     */
    private void vanillaBuckets(FakePlayer player, BlockPos stand) {
        Item[] buckets = {net.minecraft.init.Items.WATER_BUCKET, net.minecraft.init.Items.LAVA_BUCKET};
        float[][] looks = {{0.0F, 0.0F}, {0.0F, 60.0F}, {0.0F, 80.0F}};
        BlockPos[] expected = {stand.add(0, 1, 2), stand.add(0, 0, 1), stand.add(0, 0, 0)};
        // Each use twice: the item alone (use in the air), then as a client sends it: on the block looked at first, then the item.
        for (int way = 0; way < 2; way++)
        for (Item bucket : buckets) {
            for (int i = 0; i < looks.length; i++) {
                for (BlockPos pos : BlockPos.getAllInBox(stand.add(-3, -1, -3), stand.add(3, 3, 4))) {
                    this.world.setBlockState(pos, pos.getY() < stand.getY() ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState(), 2);
                }
                this.world.setBlockState(stand.add(0, 1, 3), Blocks.STONE.getDefaultState(), 2);
                count("vanilla bucket uses", 1);
                try {
                    player.setLocationAndAngles(stand.getX() + 0.5D, stand.getY(), stand.getZ() + 0.5D, looks[i][0], looks[i][1]);
                    player.rotationYawHead = looks[i][0];
                    // The pose (and so the eye height) as a real player's tick sets it.
                    net.minecraftforge.fml.common.ObfuscationReflectionHelper.findMethod(net.minecraft.entity.player.EntityPlayer.class, "func_184808_cD", void.class).invoke(player);
                    ItemStack held = new ItemStack(bucket);
                    player.setHeldItem(EnumHand.MAIN_HAND, held);
                    Object result;
                    if (way == 0) {
                        result = held.useItemRightClick(this.world, player, EnumHand.MAIN_HAND).getType();
                    } else {
                        net.minecraft.util.math.Vec3d eyes = player.getPositionEyes(1.0F);
                        net.minecraft.util.math.RayTraceResult hit = this.world.rayTraceBlocks(eyes, eyes.add(player.getLookVec().scale(5.0D)), false, false, true);
                        EnumActionResult onBlock = EnumActionResult.PASS;
                        if (hit != null && hit.typeOfHit == net.minecraft.util.math.RayTraceResult.Type.BLOCK) {
                            BlockPos at = hit.getBlockPos();
                            onBlock = player.interactionManager.processRightClickBlock(player, this.world, held, EnumHand.MAIN_HAND, at, hit.sideHit,
                                    (float) (hit.hitVec.x - at.getX()), (float) (hit.hitVec.y - at.getY()), (float) (hit.hitVec.z - at.getZ()));
                        }
                        result = "on block " + onBlock;
                        if (onBlock != EnumActionResult.SUCCESS) {
                            result += ", item " + player.interactionManager.processRightClick(player, this.world, player.getHeldItem(EnumHand.MAIN_HAND), EnumHand.MAIN_HAND);
                        }
                    }
                    List<String> fluids = new ArrayList<>();
                    for (BlockPos pos : BlockPos.getAllInBox(stand.add(-3, -1, -3), stand.add(3, 3, 4))) {
                        IBlockState state = this.world.getBlockState(pos);
                        if (state.getMaterial().isLiquid() && state.getValue(net.minecraft.block.BlockLiquid.LEVEL) == 0) {
                            BlockPos rel = pos.subtract(stand);
                            fluids.add(rel.getX() + "," + rel.getY() + "," + rel.getZ());
                        }
                    }
                    BlockPos want = expected[i].subtract(stand);
                    String line = bucket.getRegistryName() + " pitch " + looks[i][1] + " eyes " + player.getEyeHeight()  + (way == 0 ? " (item alone)" : " (as a client)") + ": " + result + ", sources at " + fluids
                            + " (relative to the feet; expected " + want.getX() + "," + want.getY() + "," + want.getZ() + ")";
                    LOGGER.info("Bucket check: {}", line);
                    if (fluids.size() != 1 || !fluids.get(0).equals(want.getX() + "," + want.getY() + "," + want.getZ())) fail("vanilla bucket", line);
                } catch (Throwable e) {
                    fail("vanilla bucket", bucket.getRegistryName() + ": " + describe(e));
                } finally {
                    player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
                    player.inventory.clear();
                }
            }
        }
        for (BlockPos pos : BlockPos.getAllInBox(stand.add(-3, -1, -3), stand.add(3, 3, 4))) this.world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
    }

    /** A connection for the fake player that drops what's sent to it. */
    private static final class QuietConnection extends net.minecraft.network.NetHandlerPlayServer {
        QuietConnection(MinecraftServer server, net.minecraft.entity.player.EntityPlayerMP player) {
            super(server, new net.minecraft.network.NetworkManager(net.minecraft.network.EnumPacketDirection.CLIENTBOUND), player);
        }

        @Override
        public void sendPacket(net.minecraft.network.Packet<?> packet) {}

        @Override
        public void disconnect(net.minecraft.util.text.ITextComponent reason) {}

        @Override
        public void update() {}
    }

    /**
     * Giant trees (2x2 trunks) grown on a ledge where only one corner of the trunk has ground: in 1.13+ worlds no
     * corner may be left over air (1.16 puts dirt under all four).
     */
    private void giantTrees() {
        if (!com.michaelsebero.portium.world.WorldGeneration.isModern(this.world)) return;
        net.minecraft.world.gen.feature.WorldGenerator[] trees = {new net.minecraft.world.gen.feature.WorldGenMegaPineTree(false, true),
                new net.minecraft.world.gen.feature.WorldGenMegaPineTree(false, false),
                new net.minecraft.world.gen.feature.WorldGenMegaJungle(false, 10, 20, Blocks.LOG.getStateFromMeta(3), Blocks.LEAVES.getStateFromMeta(3)),
                new net.minecraft.world.gen.feature.WorldGenCanopyTree(false)};
        java.util.Random random = new java.util.Random(1L);
        for (int i = 0; i < trees.length; i++) {
            BlockPos at = this.origin.add(-80 - i * 20, 20, 0);
            for (BlockPos clear : BlockPos.getAllInBox(at.add(-8, -3, -8), at.add(9, 40, 9))) this.world.setBlockState(clear, Blocks.AIR.getDefaultState(), 2);
            this.world.setBlockState(at.down(), Blocks.GRASS.getDefaultState(), 2);
            this.world.setBlockState(at.down(2), Blocks.STONE.getDefaultState(), 2);
            count("giant trees", 1);
            String name = trees[i].getClass().getSimpleName();
            try {
                if (!trees[i].generate(this.world, random, at)) {
                    fail("giant trees", name + ": didn't grow");
                    continue;
                }
                BlockPos below = at.down();
                for (BlockPos corner : new BlockPos[] {below, below.east(), below.south(), below.south().east()}) {
                    if (this.world.isAirBlock(corner)) fail("giant trees", name + ": trunk corner over air at " + corner);
                }
            } catch (Throwable e) {
                fail("giant trees", name + ": " + describe(e));
            }
        }
    }

    /**
     * The mods' biomes' trees: each kind grown on a pad high in the air (a trunk whose top log has no leaves near it is a
     * bare pole), and a survey of real chunks of each biome for log tops with no leaves around them.
     */
    private void modTrees() {
        java.util.Random random = new java.util.Random(7L);
        int pad = 0;
        for (net.minecraft.world.biome.Biome biome : ForgeRegistries.BIOMES) {
            if (!ours(biome.getRegistryName())) continue;
            java.util.Map<Class<?>, Integer> grown = new java.util.HashMap<>();
            for (int i = 0; i < 60; i++) {
                net.minecraft.world.gen.feature.WorldGenAbstractTree tree;
                try {
                    tree = biome.getRandomTreeFeature(random);
                } catch (Throwable e) {
                    fail("mod trees", biome.getRegistryName() + ": tree feature: " + describe(e));
                    break;
                }
                if (tree == null || grown.merge(tree.getClass(), 1, Integer::sum) > 3) continue;
                BlockPos at = this.origin.add(-80 - pad % 8 * 32, 30, 60 + pad / 8 * 32);
                pad++;
                for (BlockPos clear : BlockPos.getAllInBox(at.add(-14, -2, -14), at.add(14, 45, 14))) this.world.setBlockState(clear, Blocks.AIR.getDefaultState(), 2);
                for (BlockPos ground : BlockPos.getAllInBox(at.add(-2, -1, -2), at.add(3, -1, 3))) this.world.setBlockState(ground, Blocks.GRASS.getDefaultState(), 2);
                String name = biome.getRegistryName() + " " + tree.getClass().getSimpleName();
                count("mod trees", 1);
                try {
                    tree.setDecorationDefaults();
                    if (!tree.generate(this.world, random, at)) {
                        count("mod trees that didn't grow", 1);
                        continue;
                    }
                } catch (Throwable e) {
                    fail("mod trees", name + ": " + describe(e));
                    continue;
                }
                int[] got = poles(at.add(-14, 0, -14), at.add(14, 45, 14));
                // The same kind on a pad of leaves (the top of another tree's canopy): 1.7.10's soil check refuses it.
                BlockPos onLeaves = at.add(0, 0, 16);
                for (BlockPos clear : BlockPos.getAllInBox(onLeaves.add(-14, -2, -6), onLeaves.add(14, 45, 14))) this.world.setBlockState(clear, Blocks.AIR.getDefaultState(), 2);
                for (BlockPos ground : BlockPos.getAllInBox(onLeaves.add(-2, -1, -2), onLeaves.add(3, -1, 3))) this.world.setBlockState(ground, Blocks.LEAVES.getDefaultState().withProperty(net.minecraft.block.BlockLeaves.CHECK_DECAY, false), 2);
                try {
                    boolean sapling = Blocks.LEAVES.canSustainPlant(Blocks.LEAVES.getDefaultState(), this.world, onLeaves.down(), net.minecraft.util.EnumFacing.UP, (net.minecraftforge.common.IPlantable) Blocks.SAPLING);
                    if (tree.generate(this.world, random, onLeaves)) fail("mod trees", name + ": grew on leaves at " + onLeaves + " (leaves hold a sapling: " + sapling + ")");
                } catch (Throwable e) {
                    fail("mod trees", name + " on leaves: " + describe(e));
                }
                LOGGER.info("Server test: tree {} at {}: logs {}, leaves {}, bare log tops {}", name, at, got[0], got[1], got[2]);
                if (got[0] > 0 && got[1] == 0) fail("mod trees", name + ": no leaves at all (" + got[0] + " logs) at " + at);
                else if (got[2] > 0) fail("mod trees", name + ": " + got[2] + " log tops with no leaves near at " + at);
            }
            int span = Integer.getInteger("portium.servertest.treesurvey", 64);
            for (int site = 0; site < Integer.getInteger("portium.servertest.treesites", 2); site++) {
                BlockPos found = this.world.getBiomeProvider().findBiomePosition(this.origin.getX() + 2000 + site * 1500, this.origin.getZ() - site * 900, 1500,
                        java.util.Collections.singletonList(biome), new java.util.Random(3L + site));
                if (found == null) continue;
                surveyTrees(biome, found, span);
            }
        }
    }

    private void surveyTrees(net.minecraft.world.biome.Biome biome, BlockPos found, int span) {
        load(this.world, found, span);
        BlockPos from = found.add(-span, 30, -span), to = found.add(span, 200, span);
        int[] got = poles(from, to);
        count("mod tree biome surveys", 1);
        LOGGER.info("Server test: {} survey at {}: logs {}, leaves {}, bare log tops {}", biome.getRegistryName(), found, got[0], got[1], got[2]);
        if (got[2] > 0) fail("mod trees", biome.getRegistryName() + " world: " + got[2] + " log tops with no leaves near, around " + found);
        // The leaves' decay state before ticking: per block, its 1.16 distance (7 = no log near) or 1.12 decayable/check_decay.
        java.util.Map<String, java.util.Map<String, Integer>> leafStates = new java.util.TreeMap<>();
        for (BlockPos each : BlockPos.getAllInBox(from, to)) {
            IBlockState state = this.world.getBlockState(each);
            if (state.getMaterial() != net.minecraft.block.material.Material.LEAVES) continue;
            StringBuilder key = new StringBuilder();
            for (net.minecraft.block.properties.IProperty<?> property : state.getPropertyKeys()) {
                String name = property.getName();
                if (name.equals("distance") || name.equals("persistent") || name.equals("decayable") || name.equals("check_decay")) {
                    key.append(name).append('=').append(state.getValue(property)).append(' ');
                }
            }
            leafStates.computeIfAbsent(String.valueOf(state.getBlock().getRegistryName()), k -> new java.util.TreeMap<>()).merge(key.toString().trim(), 1, Integer::sum);
        }
        LOGGER.info("Server test: {} leaves before ticks: {}", biome.getRegistryName(), leafStates);
        // 1.16 leaves whose distance disagrees with their neighbours' (1.16 keeps distance = min(neighbour) + 1, a log 0):
        // stale distances that 1.16's scheduled tick would have fixed. Stale 7s next to a log or near leaves decay wrongly.
        int stale = 0, staleSeven = 0;
        for (BlockPos each : BlockPos.getAllInBox(from, to)) {
            IBlockState state = this.world.getBlockState(each);
            if (state.getMaterial() != net.minecraft.block.material.Material.LEAVES) continue;
            net.minecraft.block.properties.IProperty<?> distance = null;
            for (net.minecraft.block.properties.IProperty<?> property : state.getPropertyKeys()) if (property.getName().equals("distance")) distance = property;
            if (distance == null) continue;
            int want = 7;
            for (net.minecraft.util.EnumFacing side : net.minecraft.util.EnumFacing.values()) {
                IBlockState next = this.world.getBlockState(each.offset(side));
                if (log(next)) want = 1;
                else for (net.minecraft.block.properties.IProperty<?> property : next.getPropertyKeys()) {
                    if (property.getName().equals("distance") && next.getMaterial() == net.minecraft.block.material.Material.LEAVES) {
                        want = Math.min(want, ((Integer) next.getValue(property)) + 1);
                    }
                }
            }
            int has = (Integer) state.getValue(distance);
            if (has != Math.min(want, 7)) {
                stale++;
                if (has == 7) staleSeven++;
            }
        }
        LOGGER.info("Server test: {} leaves with a stale distance: {} ({} of them at 7)", biome.getRegistryName(), stale, staleSeven);
        // What a player nearby would do to it: random ticks (leaf decay), many rounds.
        java.util.Random ticks = new java.util.Random(5L);
        int lost = 0;
        for (int round = 0; round < 8; round++) {
            for (BlockPos each : BlockPos.getAllInBox(from, to)) {
                IBlockState state = this.world.getBlockState(each);
                if (state.getMaterial() != net.minecraft.block.material.Material.LEAVES) continue;
                try {
                    state.getBlock().randomTick(this.world, each, state, ticks);
                } catch (Throwable e) {
                    fail("mod trees", biome.getRegistryName() + " leaves tick " + state + ": " + describe(e));
                    return;
                }
                if (this.world.getBlockState(each).getMaterial() != net.minecraft.block.material.Material.LEAVES) lost++;
            }
        }
        int[] after = poles(from, to);
        LOGGER.info("Server test: {} after random ticks: leaves lost {}, logs {}, leaves {}, bare log tops {}", biome.getRegistryName(), lost, after[0], after[1], after[2]);
        if (after[2] > got[2]) fail("mod trees", biome.getRegistryName() + " world after random ticks: " + after[2] + " log tops with no leaves near (" + lost + " leaves decayed), around " + found);
    }

    /** A log: 1.12's, or a mod's wood block named one (1.7.10 mods' logs aren't 1.12 BlockLogs). */
    private static boolean log(IBlockState state) {
        if (state.getBlock() instanceof net.minecraft.block.BlockLog) return true;
        ResourceLocation name = state.getBlock().getRegistryName();
        return state.getMaterial() == net.minecraft.block.material.Material.WOOD && name != null && name.getPath().toLowerCase(java.util.Locale.ROOT).contains("log");
    }

    /** Logs, leaves, and log columns' top logs with no leaves within two blocks (bare poles), in a box. */
    private int[] poles(BlockPos from, BlockPos to) {
        int logs = 0, leaves = 0, bare = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = from.getX(); x <= to.getX(); x++) {
            for (int z = from.getZ(); z <= to.getZ(); z++) {
                for (int y = to.getY(); y >= from.getY(); y--) {
                    pos.setPos(x, y, z);
                    IBlockState state = this.world.getBlockState(pos);
                    if (state.getMaterial() == net.minecraft.block.material.Material.LEAVES) leaves++;
                    if (!log(state)) continue;
                    logs++;
                    pos.setY(y + 1);
                    if (log(this.world.getBlockState(pos))) continue;
                    boolean near = false;
                    for (BlockPos around : BlockPos.getAllInBox(x - 2, y - 1, z - 2, x + 2, y + 2, z + 2)) {
                        if (this.world.getBlockState(around).getMaterial() == net.minecraft.block.material.Material.LEAVES) { near = true; break; }
                    }
                    // A top log with another log beside it is a branch, not the end of a trunk.
                    if (!near && y - from.getY() > 3 && log(this.world.getBlockState(new BlockPos(x, y - 3, z)))) {
                        int bottom = y;
                        while (bottom > 1 && log(this.world.getBlockState(new BlockPos(x, bottom - 1, z)))) bottom--;
                        // A log column standing on stone or planks is a building's post (a village house's corners on
                        // cobblestone), not a tree.
                        net.minecraft.block.material.Material under = this.world.getBlockState(new BlockPos(x, bottom - 1, z)).getMaterial();
                        if (under == net.minecraft.block.material.Material.ROCK || under == net.minecraft.block.material.Material.WOOD) continue;
                        bare++;
                        if (bare <= 3) {
                            int leavesBelow = 0;
                            for (BlockPos around : BlockPos.getAllInBox(x - 6, bottom, z - 6, x + 6, y, z + 6)) {
                                if (this.world.getBlockState(around).getMaterial() == net.minecraft.block.material.Material.LEAVES) leavesBelow++;
                            }
                            LOGGER.info("Server test: bare log top at {},{},{} ({}): logs down to {} on {}, leaves within 6 beside it {}, biome {}", x, y, z,
                                    state, bottom, this.world.getBlockState(new BlockPos(x, bottom - 1, z)), leavesBelow,
                                    this.world.getBiome(new BlockPos(x, y, z)).getRegistryName());
                        }
                    }
                }
            }
        }
        return new int[] {logs, leaves, bare};
    }

    // ---- Structures (-Dportium.servertest.structures=true, in a 1.16.5-generation world) ----

    private static boolean ground(IBlockState state) {
        Block block = state.getBlock();
        return block == Blocks.GRASS || block == Blocks.DIRT || block == Blocks.SAND || block == Blocks.GRAVEL || block == Blocks.STONE
                || block == Blocks.SANDSTONE || block == Blocks.GRASS_PATH || block == Blocks.CLAY || block == Blocks.SNOW;
    }

    /** The highest block that isn't air, a plant, leaves, a log or snow cover, and the state there. */
    private int top(WorldServer w, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, 255, z);
        for (int y = 255; y > 0; y--) {
            pos.setY(y);
            IBlockState state = w.getBlockState(pos);
            net.minecraft.block.material.Material m = state.getMaterial();
            if (m == net.minecraft.block.material.Material.AIR || m == net.minecraft.block.material.Material.PLANTS || m == net.minecraft.block.material.Material.VINE
                    || m == net.minecraft.block.material.Material.LEAVES || m == net.minecraft.block.material.Material.WOOD
                    || m == net.minecraft.block.material.Material.SNOW || m == net.minecraft.block.material.Material.CACTUS) continue;
            return y;
        }
        return 0;
    }

    /** Generates and populates the chunks of an area (and their neighbours, which population waits for). */
    private static void load(WorldServer w, BlockPos center, int radius) {
        for (int cx = (center.getX() - radius >> 4) - 1; cx <= (center.getX() + radius >> 4) + 1; cx++) {
            for (int cz = (center.getZ() - radius >> 4) - 1; cz <= (center.getZ() + radius >> 4) + 1; cz++) w.getChunk(cx, cz);
        }
    }

    /** Streets over air or above the ground beside them, and one-block trenches, around a position. */
    private int[] surveyGround(WorldServer w, BlockPos center, int radius) {
        int floating = 0, raised = 0, trenches = 0, paths = 0;
        for (int x = center.getX() - radius; x <= center.getX() + radius; x++) {
            for (int z = center.getZ() - radius; z <= center.getZ() + radius; z++) {
                int y = top(w, x, z);
                IBlockState state = w.getBlockState(new BlockPos(x, y, z));
                int east = top(w, x + 1, z), west = top(w, x - 1, z), south = top(w, x, z + 1), north = top(w, x, z - 1);
                if (state.getBlock() == Blocks.GRASS_PATH) {
                    paths++;
                    if (w.isAirBlock(new BlockPos(x, y - 1, z))) floating++;
                    // A ridge: ground lower on both sides across the path.
                    boolean eastLow = ground(w.getBlockState(new BlockPos(x + 1, east, z))) && east < y;
                    boolean westLow = ground(w.getBlockState(new BlockPos(x - 1, west, z))) && west < y;
                    boolean southLow = ground(w.getBlockState(new BlockPos(x, south, z + 1))) && south < y;
                    boolean northLow = ground(w.getBlockState(new BlockPos(x, north, z - 1))) && north < y;
                    if (eastLow && westLow || southLow && northLow) raised++;
                } else if (ground(state)) {
                    // A trench: ground a block or more lower than ground on both sides, across one way (not a gap
                    // between two walls or beside a floor, which are the structure's).
                    boolean acrossX = east > y && west > y && ground(w.getBlockState(new BlockPos(x + 1, east, z))) && ground(w.getBlockState(new BlockPos(x - 1, west, z)));
                    boolean acrossZ = south > y && north > y && ground(w.getBlockState(new BlockPos(x, south, z + 1))) && ground(w.getBlockState(new BlockPos(x, north, z - 1)));
                    if (acrossX || acrossZ) {
                        trenches++;
                        if (trenches <= 6) LOGGER.info("Server test: trench cell at {} {} {} ({})", x, y, z, state.getBlock().getRegistryName());
                    }
                }
            }
        }
        return new int[] {paths, floating, raised, trenches};
    }

    private final List<String> maps = new ArrayList<>();

    /**
     * A top-down map of an area: each cell the top block's kind (S smooth sandstone, # sandstone, s sand, P path,
     * g grass, d dirt, ~ water, + other), in capitals... lower case where it's a trench cell (lower than ground on both
     * sides across), and a second map of heights less the centre's (0-9, a-z above, - below by one or more).
     */
    private String map(WorldServer w, BlockPos center, int radius) {
        StringBuilder kinds = new StringBuilder("map of " + center + " (x right, z down)\n");
        StringBuilder heights = new StringBuilder("heights less " + top(w, center.getX(), center.getZ()) + "\n");
        int base = top(w, center.getX(), center.getZ());
        for (int z = center.getZ() - radius; z <= center.getZ() + radius; z++) {
            for (int x = center.getX() - radius; x <= center.getX() + radius; x++) {
                int y = top(w, x, z);
                IBlockState state = w.getBlockState(new BlockPos(x, y, z));
                String name = String.valueOf(state.getBlock().getRegistryName());
                char c = name.contains("smooth_sandstone") ? 'S' : state.getBlock() == Blocks.SANDSTONE ? '#' : state.getBlock() == Blocks.SAND ? 's'
                        : state.getBlock() == Blocks.GRASS_PATH ? 'P' : state.getBlock() == Blocks.GRASS ? 'g' : state.getBlock() == Blocks.DIRT ? 'd'
                        : state.getMaterial() == net.minecraft.block.material.Material.WATER ? '~' : '+';
                int east = top(w, x + 1, z), west = top(w, x - 1, z), south = top(w, x, z + 1), north = top(w, x, z - 1);
                if (east > y && west > y || south > y && north > y) c = 'T';
                kinds.append(c);
                int d = y - base;
                heights.append(d < 0 ? '-' : d < 10 ? (char) ('0' + d) : d < 36 ? (char) ('a' + d - 10) : '*');
            }
            kinds.append('\n');
            heights.append('\n');
        }
        return kinds + heights.toString();
    }

    private void structures() {
        if (!com.michaelsebero.portium.world.WorldGeneration.is116(this.world)) {
            fail("structures", "the world isn't 1.16.5-generation; nothing checked");
            return;
        }
        BlockPos spawn = this.world.getSpawnPoint();
        java.util.Set<BlockPos> villages = new java.util.LinkedHashSet<>();
        for (BlockPos from : new BlockPos[] {spawn, spawn.add(1500, 0, 0), spawn.add(0, 0, 1500), spawn.add(-1500, 0, -1500)}) {
            BlockPos found = com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.findNearest(this.world, "Village", from);
            if (found != null) villages.add(new BlockPos(found.getX(), 0, found.getZ()));
        }
        // A desert village too (their streets are sandstone; the trenches were reported there): the nearest to grid points.
        boolean desert = false;
        for (int gx = -4; gx <= 4 && !desert; gx++) {
            for (int gz = -4; gz <= 4 && !desert; gz++) {
                BlockPos found = com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.findNearest(this.world, "Village", spawn.add(gx * 3000, 0, gz * 3000));
                if (found == null) continue;
                net.minecraft.world.biome.Biome biome = this.world.getBiomeProvider().getBiome(found);
                if (biome.getRegistryName() != null && biome.getRegistryName().getPath().startsWith("desert")) {
                    villages.add(new BlockPos(found.getX(), 0, found.getZ()));
                    desert = true;
                }
            }
        }
        if (!desert) fail("structures", "no desert village found within 12000 blocks");
        for (BlockPos village : villages) {
            load(this.world, village, 48);
            int[] got = surveyGround(this.world, village, 40);
            count("villages surveyed", 1);
            count("village street blocks", got[0]);
            count("village street blocks over air", got[1]);
            count("village street blocks raised above the ground both sides", got[2]);
            count("village one-block trench cells", got[3]);
            if (String.valueOf(this.world.getBiome(village).getRegistryName()).contains("desert")) this.maps.add(map(this.world, village, 40));
            // The rigid pieces' boxes (houses), for tools/doorground.py's ground-beside-houses comparison with a vanilla world.
            java.util.Set<String> boxes = new java.util.LinkedHashSet<>();
            for (int cx = (village.getX() >> 4) - 3; cx <= (village.getX() >> 4) + 3; cx++) {
                for (int cz = (village.getZ() >> 4) - 3; cz <= (village.getZ() >> 4) + 3; cz++) {
                    for (net.minecraft.world.gen.structure.StructureBoundingBox box : com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.rigidPiecesNear(this.world, cx, cz)) {
                        boxes.add(box.minX + " " + box.minY + " " + box.minZ + " " + box.maxX + " " + box.maxY + " " + box.maxZ + " "
                                + (box instanceof com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.FitBox ? ((com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.FitBox) box).groundLevelDelta : 1));
                    }
                }
            }
            for (String box : boxes) LOGGER.info("Server test: rigid box {}", box);
            LOGGER.info("Server test: village at {} ({}): streets {}, over air {}, raised {}, trench cells {}", village,
                    this.world.getBiome(village).getRegistryName(), got[0], got[1], got[2], got[3]);
        }
        // Plain ground of the same size away from villages, for how many trench cells terrain has of its own.
        BlockPos control = spawn.add(700, 0, -700);
        load(this.world, control, 48);
        count("control area trench cells", surveyGround(this.world, control, 40)[3]);
        WorldServer nether = this.server.getWorld(-1);
        if (nether == null) {
            fail("structures", "no Nether");
            return;
        }
        // Bastions, one of them in the Nether wastes (1.12's Hell biome, whose filler is dirt) if there's one near.
        java.util.Set<BlockPos> bastions = new java.util.LinkedHashSet<>();
        boolean wastes = false;
        for (int gx = -3; gx <= 3 && bastions.size() < 6; gx++) {
            for (int gz = -3; gz <= 3 && bastions.size() < 6; gz++) {
                BlockPos found = com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.findNearest(nether, "Bastion_Remnant", new BlockPos(gx * 600, 64, gz * 600));
                if (found == null || !bastions.add(found)) continue;
                if (nether.getBiomeProvider().getBiome(found) == net.minecraft.init.Biomes.HELL) wastes = true;
            }
        }
        if (!wastes) fail("structures", "no bastion in the Nether wastes among " + bastions.size());
        for (BlockPos bastion : bastions) {
            load(nether, bastion, 40);
            int dirt = 0;
            for (BlockPos pos : BlockPos.getAllInBoxMutable(new BlockPos(bastion.getX() - 40, 20, bastion.getZ() - 40), new BlockPos(bastion.getX() + 40, 120, bastion.getZ() + 40))) {
                if (nether.getBlockState(pos).getBlock() == Blocks.DIRT) dirt++;
            }
            count("bastions surveyed", 1);
            count("dirt blocks around bastions", dirt);
            LOGGER.info("Server test: bastion at {} ({}): {} dirt blocks", bastion, nether.getBiomeProvider().getBiome(bastion).getRegistryName(), dirt);
        }
    }

    private void blocks() {
        int index = 0;
        for (Block block : ForgeRegistries.BLOCKS) {
            ResourceLocation name = block.getRegistryName();
            if (!ours(name)) continue;
            if (Item.getItemFromBlock(block) == net.minecraft.init.Items.AIR) {
                count("blocks without items (not placed)", 1);
                continue;
            }
            BlockPos pos = this.origin.add((index % 24) * 2, 0, (index / 24) * 2);
            index++;
            count("blocks placed", 1);
            try {
                IBlockState state = block.getDefaultState();
                this.world.setBlockState(pos.down(), Blocks.STONE.getDefaultState(), 2);
                this.world.setBlockState(pos, state, 3);
                IBlockState now = this.world.getBlockState(pos);
                if (now.getBlock() != block) {
                    count("blocks that didn't stay", 1);
                    continue;
                }
                this.placed.add(pos);
                if (block.hasTileEntity(now) && this.world.getTileEntity(pos) == null) {
                    if (block.createTileEntity(this.world, now) == null) untestable("block entities", name + ": its own code makes none for its default state");
                    else fail("block entities", name + ": no block entity");
                }
                now.getActualState(this.world, pos);
                now.getCollisionBoundingBox(this.world, pos);
                now.getBoundingBox(this.world, pos);
                block.getPickBlock(now, new net.minecraft.util.math.RayTraceResult(new net.minecraft.util.math.Vec3d(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5),
                        net.minecraft.util.EnumFacing.UP, pos), this.world, pos, null);
                NonNullList<ItemStack> drops = NonNullList.create();
                block.getDrops(drops, this.world, pos, now, 0);
                net.minecraft.tileentity.TileEntity tile = this.world.getTileEntity(pos);
                if (tile != null) {
                    NBTTagCompound tag = tile.writeToNBT(new NBTTagCompound());
                    tile.readFromNBT(tag);
                    tile.getUpdatePacket();
                    tile.getUpdateTag();
                }
            } catch (Throwable e) {
                fail("blocks", name + ": " + describe(e));
            }
        }
    }

    /** The mods' 1.16 data-pack dimensions: each found by name (loaded if it isn't), and a populated chunk there. */
    private void dimensions() {
        for (com.michaelsebero.portium.mods116.ModernDimensions116.Spec spec : com.michaelsebero.portium.mods116.ModernDimensions116.all()) {
            if (!ours(spec.name)) continue;
            count("1.16 data-pack dimensions", 1);
            try {
                Object found = com.michaelsebero.portium.mods116.shim.WorldShims116.worldNamed(this.server, spec.name.toString());
                if (!(found instanceof net.minecraft.world.WorldServer)) {
                    fail("data-pack dimensions", spec + ": no world");
                    continue;
                }
                net.minecraft.world.WorldServer world = (net.minecraft.world.WorldServer) found;
                for (int i = 0; i < 4; i++) world.getChunkProvider().provideChunk(i & 1, i >> 1);
                count("1.16 data-pack dimensions loaded", 1);
                LOGGER.info("Server test: dimension {} is world {} ({}); its block at 8,1,8: {}", spec, world.provider.getDimension(),
                        world.provider.getClass().getSimpleName(), world.getBlockState(new BlockPos(8, 1, 8)));
            } catch (Throwable e) {
                fail("data-pack dimensions", spec + ": " + describe(e));
            }
        }
    }

    private void entities() {
        BlockPos base = this.origin.add(0, 0, -40);
        int index = 0;
        for (EntityEntry entry : ForgeRegistries.ENTITIES) {
            ResourceLocation name = entry.getRegistryName();
            if (!ours(name)) continue;
            BlockPos pos = base.add((index % 16) * 4, 0, -(index / 16) * 4);
            index++;
            count("entities", 1);
            try {
                for (BlockPos floor : BlockPos.getAllInBox(pos.add(-1, -1, -1), pos.add(1, -1, 1))) this.world.setBlockState(floor, Blocks.STONE.getDefaultState(), 2);
                Entity entity = EntityList.createEntityByIDFromName(name, this.world);
                if (entity == null) {
                    fail("entities", name + ": not created");
                    continue;
                }
                entity.setLocationAndAngles(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.0F, 0.0F);
                if (entity.getDistanceSq(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D) > 4.0D) {
                    // An entity that places itself from data a bare one lacks (a hanging entity from the wall it faces, Create's
                    // blueprint from its orientation; 1.16's too) didn't move where it was put. Checked before its spawn setup,
                    // which may move it itself (Alex's Mobs' dropbear climbs to a ceiling).
                    untestable("entities", name + ": made bare, it can't be placed (it positions itself from data it lacks; stays at "
                            + (int) entity.posX + "," + (int) entity.posY + "," + (int) entity.posZ + ")");
                    continue;
                }
                if (entity instanceof EntityLiving) {
                    ((EntityLiving) entity).onInitialSpawn(this.world.getDifficultyForLocation(pos), null);
                    ((EntityLiving) entity).enablePersistence();
                }
                if (!this.world.spawnEntity(entity)) {
                    // 1.12 refuses a spawn whose chunk isn't loaded (a position the entity moved itself to) or whose join event was cancelled.
                    fail("entities", name + ": not spawned (dead " + entity.isDead + ", at " + entity.posX + "," + entity.posY + "," + entity.posZ
                            + ", chunk loaded " + this.world.isBlockLoaded(new BlockPos(entity.posX, entity.posY, entity.posZ)) + ")");
                    continue;
                }
                this.spawned.add(entity);
                try {
                    NBTTagCompound tag = entity.writeToNBT(new NBTTagCompound());
                    entity.readFromNBT(tag);
                } catch (Throwable e) {
                    if (!needsSpawnData(e, entity)) throw e;
                    LOGGER.info("Server test: entity {} can't be saved bare (its own code needs the data it is made with)", name, e);
                    untestable("entities", name + ": saved bare, its own code needs its spawn data: " + describe(e));
                }
            } catch (Throwable e) {
                LOGGER.warn("Server test: entity {} failed", name, e);
                fail("entities", name + ": " + describe(e));
            }
        }
    }

    private void afterRunning() {
        int alive = 0;
        for (Entity entity : this.spawned) {
            if (!entity.isDead) alive++;
            try {
                entity.setDead();
            } catch (Throwable e) {
                fail("entity removal", EntityList.getKey(entity) + ": " + describe(e));
            }
        }
        count("entities still alive after running", alive);
        int still = 0;
        for (BlockPos pos : this.placed) {
            IBlockState state = this.world.getBlockState(pos);
            if (ours(state.getBlock().getRegistryName())) still++;
            try {
                this.world.destroyBlock(pos, true);
            } catch (Throwable e) {
                fail("block breaking", state.getBlock().getRegistryName() + ": " + describe(e));
            }
        }
        count("blocks still there after running", still);
    }

    private void write() {
        File file = new File(this.server.getDataDirectory(), "portium-reports/servertest.txt");
        file.getParentFile().mkdirs();
        List<String> problems = ProblemReport.summaries();
        List<String> ours = problems.subList(Math.min(this.problemsAtStart, problems.size()), problems.size());
        try (PrintWriter out = new PrintWriter(file, "UTF-8")) {
            out.println("# Portium server test of " + this.namespaces + ", " + (System.currentTimeMillis() - this.started) / 1000 + "s");
            for (Map.Entry<String, Integer> entry : this.counts.entrySet()) out.println("count " + entry.getKey() + ": " + entry.getValue());
            int total = 0;
            for (List<String> list : this.failures.values()) total += list.size();
            out.println("# failures: " + total);
            for (Map.Entry<String, List<String>> entry : this.failures.entrySet()) {
                out.println("## " + entry.getKey() + ": " + entry.getValue().size());
                for (String line : entry.getValue()) out.println("fail " + entry.getKey() + " | " + line);
            }
            int skipped = 0;
            for (List<String> list : this.untestable.values()) skipped += list.size();
            out.println("# untestable (not failures; see ServerModTest.untestable): " + skipped);
            for (Map.Entry<String, List<String>> entry : this.untestable.entrySet()) {
                for (String line : entry.getValue()) out.println("untestable " + entry.getKey() + " | " + line);
            }
            out.println("# problems Portium switched off while the server ran (all of it, start-up included): " + problems.size() + ", during the test: " + ours.size());
            for (String line : problems) out.println("problem " + (line.length() > 500 ? line.substring(0, 500) : line));
            for (String map : this.maps) out.println(map);
        } catch (Exception e) {
            LOGGER.warn("Couldn't write {}", file, e);
        }
        LOGGER.info("Server test done: report {}", file);
    }
}
