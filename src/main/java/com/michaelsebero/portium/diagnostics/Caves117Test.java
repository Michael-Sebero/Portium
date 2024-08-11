package com.michaelsebero.portium.diagnostics;

import com.michaelsebero.portium.block.caves.BlockAmethystCluster;
import com.michaelsebero.portium.block.caves.Copper;
import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.init.PortiumItems;
import com.michaelsebero.portium.recipe.StonecuttingRecipes;
import net.minecraft.block.Block;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import java.util.Random;
import java.util.function.BiConsumer;

/**
 * The dedicated-server test's checks of 1.17's blocks: copper weathering (and waxed copper not), waxing and scraping
 * by hand, budding amethyst growing a cluster, ore and deepslate drops, smelting and stonecutting.
 */
final class Caves117Test {

    private static final String WHAT = "1.17 blocks";

    private final WorldServer world;
    private final BiConsumer<String, String> fail;
    private final Random random = new Random(117L);

    private Caves117Test(WorldServer world, BiConsumer<String, String> fail) {
        this.world = world;
        this.fail = fail;
    }

    static void run(WorldServer world, BlockPos origin, BiConsumer<String, String> fail, BiConsumer<String, Integer> count) {
        if (PortiumBlocks.DEEPSLATE == null && PortiumBlocks.COPPER.isEmpty() && PortiumBlocks.AMETHYST_BLOCK == null) return;
        Caves117Test test = new Caves117Test(world, fail);
        for (BlockPos pos : BlockPos.getAllInBox(origin.add(-2, -2, -2), origin.add(24, 6, 6))) world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
        int checks = 0;
        try {
            if (!PortiumBlocks.COPPER.isEmpty()) checks += test.copper(origin);
            if (PortiumBlocks.BUDDING_AMETHYST != null) checks += test.amethyst(origin.add(12, 0, 0));
            if (PortiumBlocks.DEEPSLATE != null) checks += test.deepslate();
        } catch (Throwable e) {
            fail.accept(WHAT, "threw " + e);
        }
        count.accept(WHAT, checks);
    }

    private void fail(String line) {
        this.fail.accept(WHAT, line);
    }

    private IBlockState tickUntilChanged(BlockPos pos, int ticks) {
        IBlockState start = this.world.getBlockState(pos);
        for (int i = 0; i < ticks; i++) {
            IBlockState state = this.world.getBlockState(pos);
            if (state != start) return state;
            state.getBlock().randomTick(this.world, pos, state, this.random);
        }
        return this.world.getBlockState(pos);
    }

    private int copper(BlockPos at) {
        Block block = PortiumBlocks.COPPER.get("copper_block");
        Block exposed = PortiumBlocks.COPPER.get("exposed_copper");
        this.world.setBlockState(at, block.getDefaultState(), 2);
        if (tickUntilChanged(at, 4000).getBlock() != exposed) fail("copper block didn't weather to exposed copper in 4000 random ticks");

        BlockPos waxedAt = at.add(4, 0, 0);
        this.world.setBlockState(waxedAt, PortiumBlocks.COPPER.get("waxed_copper_block").getDefaultState(), 2);
        if (tickUntilChanged(waxedAt, 4000).getBlock() != PortiumBlocks.COPPER.get("waxed_copper_block")) fail("waxed copper weathered");

        BlockPos stairsAt = at.add(8, 0, 0);
        IBlockState stairs = PortiumBlocks.COPPER.get("cut_copper_stairs").getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.EAST)
                .withProperty(BlockStairs.HALF, BlockStairs.EnumHalf.TOP);
        this.world.setBlockState(stairsAt, stairs, 2);
        IBlockState aged = tickUntilChanged(stairsAt, 4000);
        if (aged.getBlock() != PortiumBlocks.COPPER.get("exposed_cut_copper_stairs")) {
            fail("cut copper stairs didn't weather: " + aged);
        } else if (aged.getValue(BlockStairs.FACING) != EnumFacing.EAST || aged.getValue(BlockStairs.HALF) != BlockStairs.EnumHalf.TOP) {
            fail("weathered stairs lost their facing or half: " + aged);
        }

        // By hand: wax the exposed block with a honeycomb, take the wax off with an axe, then scrape it back to copper.
        FakePlayer player = FakePlayerFactory.getMinecraft(this.world);
        if (PortiumItems.HONEYCOMB != null) {
            use(player, new ItemStack(PortiumItems.HONEYCOMB), at);
            expect(at, "waxed_exposed_copper", "honeycomb on exposed copper");
            use(player, new ItemStack(Items.IRON_AXE), at);
            expect(at, "exposed_copper", "axe on waxed exposed copper");
        }
        use(player, new ItemStack(Items.IRON_AXE), at);
        expect(at, "copper_block", "axe on exposed copper");
        return 6;
    }

    private void use(FakePlayer player, ItemStack stack, BlockPos pos) {
        player.setHeldItem(EnumHand.MAIN_HAND, stack);
        ForgeHooks.onRightClickBlock(player, EnumHand.MAIN_HAND, pos, EnumFacing.UP, new Vec3d(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5));
    }

    private void expect(BlockPos pos, String name, String action) {
        Block found = this.world.getBlockState(pos).getBlock();
        if (found != PortiumBlocks.COPPER.get(name)) fail(action + " gave " + found.getRegistryName() + ", not " + name);
    }

    private int amethyst(BlockPos at) {
        this.world.setBlockState(at, PortiumBlocks.BUDDING_AMETHYST.getDefaultState(), 2);
        Block cluster = PortiumBlocks.AMETHYST_STAGES[3];
        BlockPos found = null;
        for (int i = 0; i < 20000 && found == null; i++) {
            PortiumBlocks.BUDDING_AMETHYST.randomTick(this.world, at, PortiumBlocks.BUDDING_AMETHYST.getDefaultState(), this.random);
            for (EnumFacing side : EnumFacing.values()) {
                IBlockState state = this.world.getBlockState(at.offset(side));
                if (state.getBlock() == cluster) {
                    found = at.offset(side);
                    if (state.getValue(BlockAmethystCluster.FACING) != side) fail("amethyst cluster grew facing " + state.getValue(BlockAmethystCluster.FACING) + " on the " + side + " face");
                }
            }
        }
        if (found == null) {
            fail("budding amethyst grew no cluster in 20000 random ticks");
            return 1;
        }
        NonNullList<ItemStack> drops = NonNullList.create();
        this.world.getBlockState(found).getBlock().getDrops(drops, this.world, found, this.world.getBlockState(found), 0);
        if (drops.size() != 1 || drops.get(0).getItem() != PortiumItems.AMETHYST_SHARD || drops.get(0).getCount() != 2) {
            fail("amethyst cluster broken by hand dropped " + drops + ", not 2 shards");
        }
        // Without the budding amethyst behind them, the crystals break.
        this.world.setBlockState(at, Blocks.AIR.getDefaultState(), 3);
        if (this.world.getBlockState(found).getBlock() == cluster) fail("amethyst cluster stayed with nothing behind it");
        return 3;
    }

    private int deepslate() {
        NonNullList<ItemStack> drops = NonNullList.create();
        PortiumBlocks.DEEPSLATE.getDrops(drops, this.world, BlockPos.ORIGIN, PortiumBlocks.DEEPSLATE.getDefaultState(), 0);
        if (drops.size() != 1 || drops.get(0).getItem() != net.minecraft.item.Item.getItemFromBlock(PortiumBlocks.COBBLED_DEEPSLATE)) {
            fail("deepslate dropped " + drops + ", not cobbled deepslate");
        }
        Block iron = PortiumBlocks.ORES_117.get("deepslate_iron_ore");
        drops.clear();
        iron.getDrops(drops, this.world, BlockPos.ORIGIN, iron.getDefaultState(), 0);
        if (drops.size() != 1 || drops.get(0).getItem() != PortiumItems.RAW_IRON) fail("deepslate iron ore dropped " + drops + ", not raw iron");
        Block copperOre = PortiumBlocks.ORES_117.get("copper_ore");
        if (copperOre != null) {
            for (int i = 0; i < 50; i++) {
                drops.clear();
                copperOre.getDrops(drops, this.world, BlockPos.ORIGIN, copperOre.getDefaultState(), 0);
                int n = drops.isEmpty() ? 0 : drops.get(0).getCount();
                if (n < 2 || n > 5) {
                    fail("copper ore dropped " + drops + ", not 2-5 raw copper");
                    break;
                }
            }
        }
        ItemStack ingot = FurnaceRecipes.instance().getSmeltingResult(new ItemStack(PortiumItems.RAW_IRON));
        if (ingot.getItem() != Items.IRON_INGOT) fail("raw iron smelts into " + ingot + ", not an iron ingot");
        int cuts = StonecuttingRecipes.find(new ItemStack(PortiumBlocks.COBBLED_DEEPSLATE)).size();
        if (cuts != 16) fail("cobbled deepslate has " + cuts + " stonecutter recipes, not 16");
        return 5;
    }
}
