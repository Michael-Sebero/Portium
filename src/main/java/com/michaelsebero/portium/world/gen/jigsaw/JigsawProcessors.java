package com.michaelsebero.portium.world.gen.jigsaw;

import com.michaelsebero.portium.compat.LegacyBlockStates;
import com.michaelsebero.portium.world.gen.jigsaw.JigsawPools.Named;
import com.michaelsebero.portium.world.gen.jigsaw.JigsawPools.Processor;
import com.michaelsebero.portium.world.gen.jigsaw.JigsawPools.StateValue;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 1.16's structure processors as read from its processor lists ({@link JigsawPools}), run on template blocks by
 * their 1.16 names: rule processors (random block swaps, by block, state, tag or what's already in the world),
 * block rot (integrity), and the position test the bastion's high ramparts use.
 */
public final class JigsawProcessors {

    /** A block as processors see it: its 1.16 name and properties. */
    public static final class Candidate {
        public String name;
        public Map<String, String> properties;
        public boolean changed;
        /** The loot table a rule's append_loot gave the block (1.20's suspicious blocks), or null. */
        @Nullable
        public String lootTable;
        /** The capped processors (1.20) that picked this block in their piece-wide pass. */
        public java.util.Set<Processor> cappedHere = java.util.Collections.emptySet();

        Candidate(String name, Map<String, String> properties) {
            this.name = name;
            this.properties = properties;
        }
    }

    /**
     * Runs a processor list on a block placed at {@code pos} (local position {@code local} in a piece at {@code origin});
     * false if a processor removed it.
     */
    public static boolean process(List<Processor> processors, Candidate block, World world, BlockPos pos, BlockPos origin, Random pieceRandom) {
        for (Processor processor : processors) {
            switch (processor.kind) {
                case "cst": // RuleProcessor: the first rule that matches replaces the block.
                    if (!processor.args.isEmpty() && processor.args.get(0) instanceof List) applyRules((List<?>) processor.args.get(0), block, world, pos, origin);
                    break;
                case "csg": // BlockRotProcessor: keeps a block by its integrity (1.18+: only blocks of its rottable tag, if it names one).
                    if (processor.args.size() > 1 && processor.args.get(1) instanceof Named && !inTag(((Named) processor.args.get(1)).name, block.name)) break;
                    if (!processor.args.isEmpty() && processor.args.get(0) instanceof Float && pieceRandom.nextFloat() > (Float) processor.args.get(0)) return false;
                    break;
                case "protected": // 1.18's ProtectedBlockProcessor: never over a block of the tag already in the world.
                    if (inWorldTag(((Named) processor.args.get(0)).name, world.getBlockState(pos))) return false;
                    break;
                case "capped": // 1.20's CappedProcessor: its delegate on the blocks its piece-wide pass picked (JigsawPlacer).
                    if (block.cappedHere.contains(processor) && !process(java.util.Collections.singletonList((Processor) processor.args.get(1)), block, world, pos,
                            origin, pieceRandom)) return false;
                    break;
                default:
                    break;
            }
        }
        return true;
    }

    private static void applyRules(List<?> rules, Candidate block, World world, BlockPos pos, BlockPos origin) {
        Random random = new Random(com.michaelsebero.portium.util.SideSafe.positionRandom(pos));
        IBlockState existing = world.getBlockState(pos);
        for (Object item : rules) {
            if (!(item instanceof Processor) || !((Processor) item).kind.equals("csq")) continue;
            List<Object> args = ((Processor) item).args;
            if (args.size() < 3) continue;
            Object output = args.get(args.size() - 1);
            Object posTest = args.size() >= 4 ? args.get(2) : null;
            if (test(args.get(0), block.name, block.properties, random) && locationTest(args.get(1), existing, random)
                    && (posTest == null || posTest(posTest, pos, origin, random))) {
                if (output instanceof StateValue) {
                    block.name = full(((StateValue) output).block);
                    block.properties = new HashMap<>(((StateValue) output).properties);
                    block.changed = true;
                    if (((StateValue) output).lootTable != null) block.lootTable = ((StateValue) output).lootTable;
                }
                return;
            }
        }
    }

    /** A rule's input test, on the template block's 1.16 name and properties. */
    private static boolean test(Object test, String name, Map<String, String> properties, Random random) {
        if (!(test instanceof Processor)) return false;
        Processor rule = (Processor) test;
        List<Object> args = rule.args;
        switch (rule.kind) {
            case "csa": // AlwaysTrueTest
                return true;
            case "csf": // BlockMatchTest
                return matchesBlock(args.get(0), name);
            case "csr": // RandomBlockMatchTest
                return matchesBlock(args.get(0), name) && random.nextFloat() < floatOf(args.get(1));
            case "csh": // BlockStateMatchTest
                return matchesState(args.get(0), name, properties);
            case "css": // RandomBlockStateMatchTest
                return matchesState(args.get(0), name, properties) && random.nextFloat() < floatOf(args.get(1));
            case "ctc": // TagMatchTest
                return args.get(0) instanceof Named && inTag(((Named) args.get(0)).name, name);
            default:
                return false;
        }
    }

    /** A rule's location test, on the block already in the world there (water, mostly). */
    private static boolean locationTest(Object test, IBlockState existing, Random random) {
        if (!(test instanceof Processor)) return false;
        Processor rule = (Processor) test;
        switch (rule.kind) {
            case "csa":
                return true;
            case "csf":
            case "csr": {
                if (!(rule.args.get(0) instanceof Named)) return false;
                String wanted = ((Named) rule.args.get(0)).name;
                boolean matches = wanted.equals("water") ? existing.getMaterial() == Material.WATER
                        : wanted.equals("lava") ? existing.getMaterial() == Material.LAVA : existing.getBlock() == block(wanted);
                return matches && (rule.kind.equals("csf") || random.nextFloat() < floatOf(rule.args.get(1)));
            }
            default:
                return false;
        }
    }

    /** 1.16's AxisAlignedLinearPosTest: a chance growing from one to the other with distance from the piece along an axis. */
    private static boolean posTest(Object test, BlockPos pos, BlockPos origin, Random random) {
        if (!(test instanceof Processor) || !((Processor) test).kind.equals("csb")) return true;
        List<Object> args = ((Processor) test).args;
        float minChance = floatOf(args.get(0));
        float maxChance = floatOf(args.get(1));
        int minDist = args.get(2) instanceof Integer ? (Integer) args.get(2) : 0;
        int maxDist = args.get(3) instanceof Integer ? (Integer) args.get(3) : 1;
        int distance = Math.abs(pos.getY() - origin.getY());
        float t = MathHelper.clamp((float) (distance - minDist) / (float) Math.max(1, maxDist - minDist), 0.0F, 1.0F);
        return random.nextFloat() <= minChance + (maxChance - minChance) * t;
    }

    private static boolean matchesBlock(Object block, String name) {
        return block instanceof Named && full(((Named) block).name).equals(name);
    }

    private static boolean matchesState(Object state, String name, Map<String, String> properties) {
        if (!(state instanceof StateValue) || !full(((StateValue) state).block).equals(name)) return false;
        for (Map.Entry<String, String> entry : ((StateValue) state).properties.entrySet()) {
            if (!entry.getValue().equalsIgnoreCase(properties.getOrDefault(entry.getKey(), ""))) return false;
        }
        return true;
    }

    /** The block tags 1.16's village and bastion processors test. */
    private static boolean inTag(String tag, String name) {
        switch (tag) {
            case "doors":
            case "wooden_doors":
                return name.endsWith("_door");
            case "planks":
                return name.endsWith("_planks");
            case "logs":
                return name.endsWith("_log") || name.endsWith("_wood");
            case "trail_ruins_replaceable":
                return name.equals("minecraft:gravel");
            case "ancient_city_replaceable":
                return ANCIENT_CITY_REPLACEABLE.contains(name);
            default:
                return false;
        }
    }

    private static final java.util.Set<String> ANCIENT_CITY_REPLACEABLE = new java.util.HashSet<>(java.util.Arrays.asList("minecraft:deepslate",
            "minecraft:deepslate_bricks", "minecraft:deepslate_tiles", "minecraft:deepslate_brick_slab", "minecraft:deepslate_tile_slab",
            "minecraft:deepslate_brick_stairs", "minecraft:deepslate_tile_wall", "minecraft:deepslate_brick_wall", "minecraft:cobbled_deepslate",
            "minecraft:cracked_deepslate_bricks", "minecraft:cracked_deepslate_tiles", "minecraft:gray_wool"));

    /** Whether the rule input tests of a capped processor's delegate could match a template block (its piece-wide pass). */
    static boolean cappedCandidate(Processor capped, String name, Map<String, String> properties) {
        Processor delegate = (Processor) capped.args.get(1);
        if (!delegate.kind.equals("cst") || delegate.args.isEmpty() || !(delegate.args.get(0) instanceof List)) return false;
        for (Object item : (List<?>) delegate.args.get(0)) {
            if (!(item instanceof Processor) || ((Processor) item).args.isEmpty()) continue;
            Object test = ((Processor) item).args.get(0);
            // The random tests' chance is left to the delegate itself.
            if (test instanceof Processor && test(test, name, properties, new Random(0L) {
                @Override
                public float nextFloat() {
                    return 0.0F;
                }
            })) return true;
        }
        return false;
    }

    /** features_cannot_replace (1.18), on the block already in the world. */
    private static boolean inWorldTag(String tag, IBlockState existing) {
        if (!tag.equals("features_cannot_replace")) return false;
        Block block = existing.getBlock();
        if (block == Blocks.BEDROCK || block == Blocks.MOB_SPAWNER || block == Blocks.CHEST || block == Blocks.END_PORTAL_FRAME) return true;
        return block.getRegistryName() != null && block.getRegistryName().getPath().equals("reinforced_deepslate");
    }

    private static float floatOf(Object value) {
        return value instanceof Number ? ((Number) value).floatValue() : 0.0F;
    }

    static String full(String name) {
        return name.indexOf(':') >= 0 ? name : "minecraft:" + name;
    }

    private static final Map<String, Block> BLOCKS = new HashMap<>();

    @Nullable
    private static Block block(String name) {
        return BLOCKS.computeIfAbsent(name, key -> LegacyBlockStates.convert(full(key), new HashMap<>()).getBlock());
    }

    private JigsawProcessors() {}
}
