package com.michaelsebero.portium.diagnostics;

import com.michaelsebero.portium.init.PortiumBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.PotionTypes;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import java.util.Random;
import java.util.function.BiConsumer;

/**
 * The dedicated-server test's checks of 1.19 and 1.20's first blocks: the three woods (stripping by axe, burning,
 * planks and other recipes), mud from a water bottle, mud drying to clay over pointed dripstone, mud's lower
 * collision, froglight light, and reinforced deepslate's lack of drops.
 */
final class Wild119Test {

    private static final String WHAT = "1.19 blocks";

    private final WorldServer world;
    private final BiConsumer<String, String> fail;
    private final Random random = new Random(119L);
    private int checks;

    private Wild119Test(WorldServer world, BiConsumer<String, String> fail) {
        this.world = world;
        this.fail = fail;
    }

    static void run(WorldServer world, BlockPos origin, BiConsumer<String, String> fail, BiConsumer<String, Integer> count) {
        if (PortiumBlocks.WOODS_120.isEmpty() && PortiumBlocks.MUD == null) return;
        Wild119Test test = new Wild119Test(world, fail);
        for (BlockPos pos : BlockPos.getAllInBox(origin.add(-2, -2, -2), origin.add(24, 8, 6))) world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
        try {
            test.woods(origin);
            if (PortiumBlocks.MUD != null) test.mud(origin.add(10, 0, 0));
            test.misc();
            test.trees(origin.add(0, 0, 40));
        } catch (Throwable e) {
            fail.accept(WHAT, "threw " + e);
        }
        count.accept(WHAT, test.checks);
    }

    private void fail(String line) {
        this.fail.accept(WHAT, line);
    }

    private void check(boolean ok, String line) {
        this.checks++;
        if (!ok) fail(line);
    }

    private void use(FakePlayer player, ItemStack stack, BlockPos pos, EnumFacing face) {
        player.setHeldItem(EnumHand.MAIN_HAND, stack);
        ForgeHooks.onRightClickBlock(player, EnumHand.MAIN_HAND, pos, face, new Vec3d(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5));
    }

    private ItemStack craft(Object... grid) {
        InventoryCrafting inventory = new InventoryCrafting(new Container() {
            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return false;
            }
        }, 3, 3);
        for (int i = 0; i < grid.length; i++) {
            Object o = grid[i];
            ItemStack stack = o == null ? ItemStack.EMPTY : o instanceof ItemStack ? (ItemStack) o : o instanceof Block ? new ItemStack((Block) o) : new ItemStack((Item) o);
            inventory.setInventorySlotContents(i, stack);
        }
        return CraftingManager.findMatchingResult(inventory, this.world);
    }

    private void woods(BlockPos at) {
        FakePlayer player = FakePlayerFactory.getMinecraft(this.world);
        int x = 0;
        for (String wood : new String[] {"mangrove", "cherry", "bamboo"}) {
            boolean trees = !"bamboo".equals(wood);
            String logName = trees ? wood + "_log" : wood + "_block";
            Block log = PortiumBlocks.WOODS_120.get(logName);
            Block planks = PortiumBlocks.WOODS_120.get(wood + "_planks");
            if (log == null || planks == null) continue;
            BlockPos pos = at.add(x, 0, 0);
            x += 3;
            this.world.setBlockState(pos, log.getDefaultState().withProperty(BlockRotatedPillar.AXIS, EnumFacing.Axis.X), 2);
            use(player, new ItemStack(Items.IRON_AXE), pos, EnumFacing.UP);
            IBlockState stripped = this.world.getBlockState(pos);
            check(stripped.getBlock() == PortiumBlocks.WOODS_120.get("stripped_" + logName) && stripped.getValue(BlockRotatedPillar.AXIS) == EnumFacing.Axis.X,
                    "an axe on " + logName + " gave " + stripped);
            check(Blocks.FIRE.getFlammability(planks) > 0 && planks.getFlammability(this.world, pos, EnumFacing.UP) > 0, wood + " planks don't burn");
            ItemStack fromLog = craft(log);
            check(fromLog.getItem() == Item.getItemFromBlock(planks) && fromLog.getCount() == (trees ? 4 : 2),
                    "a " + logName + " crafts into " + fromLog);
            ItemStack slabs = craft(planks, planks, planks);
            check(slabs.getCount() == 6 && Block.getBlockFromItem(slabs.getItem()) == PortiumBlocks.WOODS_120.get(wood + "_slab"), "3 " + wood + " planks craft into " + slabs);
            ItemStack sticks = craft(planks, null, null, planks);
            check(sticks.getItem() == Items.STICK, "2 " + wood + " planks (plankWood) craft into " + sticks + ", not sticks");
            ItemStack table = craft(planks, planks, null, planks, planks);
            check(table.getItem() == Item.getItemFromBlock(Blocks.CRAFTING_TABLE), "4 " + wood + " planks craft into " + table + ", not a crafting table");
        }
    }

    private void mud(BlockPos at) {
        FakePlayer player = FakePlayerFactory.getMinecraft(this.world);
        this.world.setBlockState(at, Blocks.DIRT.getDefaultState(), 2);
        ItemStack water = PotionUtils.addPotionToItemStack(new ItemStack(Items.POTIONITEM), PotionTypes.WATER);
        player.setHeldItem(EnumHand.MAIN_HAND, water);
        ForgeHooks.onRightClickBlock(player, EnumHand.MAIN_HAND, at, EnumFacing.UP, new Vec3d(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5));
        check(this.world.getBlockState(at).getBlock() == PortiumBlocks.MUD, "a water bottle on dirt gave " + this.world.getBlockState(at));
        check(player.getHeldItem(EnumHand.MAIN_HAND).getItem() == Items.GLASS_BOTTLE, "the water bottle left " + player.getHeldItem(EnumHand.MAIN_HAND));
        net.minecraft.util.math.AxisAlignedBB box = PortiumBlocks.MUD.getDefaultState().getCollisionBoundingBox(this.world, at);
        check(box != null && Math.abs(box.maxY - 14.0D / 16.0D) < 1.0E-6, "mud's collision box is " + box);
        // Mud dries into clay above pointed dripstone: dripstone block under the mud, a stalactite under that.
        if (PortiumBlocks.POINTED_DRIPSTONE != null && PortiumBlocks.DRIPSTONE_BLOCK != null) {
            BlockPos mud = at.add(4, 6, 0);
            this.world.setBlockState(mud, PortiumBlocks.MUD.getDefaultState(), 2);
            this.world.setBlockState(mud.down(), PortiumBlocks.DRIPSTONE_BLOCK.getDefaultState(), 2);
            BlockPos tip = mud.down(2);
            this.world.setBlockState(tip, PortiumBlocks.POINTED_DRIPSTONE.getDefaultState()
                    .withProperty(com.michaelsebero.portium.block.caves.BlockPointedDripstone.TIP_DIRECTION, EnumFacing.DOWN), 2);
            for (int i = 0; i < 400 && this.world.getBlockState(mud).getBlock() == PortiumBlocks.MUD; i++) {
                IBlockState state = this.world.getBlockState(tip);
                state.getBlock().randomTick(this.world, tip, state, this.random);
            }
            check(this.world.getBlockState(mud).getBlock() == Blocks.CLAY, "mud over pointed dripstone is still " + this.world.getBlockState(mud) + " after 400 random ticks");
        }
        if (PortiumBlocks.PACKED_MUD != null) {
            ItemStack packed = craft(PortiumBlocks.MUD, Items.WHEAT);
            check(packed.getItem() == Item.getItemFromBlock(PortiumBlocks.PACKED_MUD), "mud and wheat craft into " + packed);
            ItemStack bricks = craft(PortiumBlocks.PACKED_MUD, PortiumBlocks.PACKED_MUD, null, PortiumBlocks.PACKED_MUD, PortiumBlocks.PACKED_MUD);
            check(bricks.getCount() == 4 && bricks.getItem() == Item.getItemFromBlock(PortiumBlocks.MUD_BRICKS), "4 packed mud craft into " + bricks);
        }
    }

    private void misc() {
        Block ochre = PortiumBlocks.WOODS_120.get("ochre_froglight");
        if (ochre != null) check(ochre.getDefaultState().getLightValue() == 15, "an ochre froglight gives light " + ochre.getDefaultState().getLightValue());
        if (PortiumBlocks.REINFORCED_DEEPSLATE != null) {
            check(PortiumBlocks.REINFORCED_DEEPSLATE.getItemDropped(PortiumBlocks.REINFORCED_DEEPSLATE.getDefaultState(), this.random, 0) == Items.AIR,
                    "reinforced deepslate drops something");
        }
        // 1.20's sounds: cherry and bamboo blocks and mud have their own sound types, and cherry doors their own open sound.
        Block cherryPlanks = PortiumBlocks.WOODS_120.get("cherry_planks");
        if (cherryPlanks != null) {
            check(cherryPlanks.getSoundType().getBreakSound().getRegistryName().getPath().equals("block.cherry_wood.break"),
                    "cherry planks break with " + cherryPlanks.getSoundType().getBreakSound().getRegistryName());
            Block door = Block.getBlockFromName("minecraft:cherry_door");
            check(door != null && com.michaelsebero.portium.block.building.WoodSounds.of(door) != null, "cherry doors have no sound set");
            Block fence = Block.getBlockFromName("minecraft:cherry_fence");
            check(fence != null && fence.getSoundType() == cherryPlanks.getSoundType(), "cherry fences don't sound as cherry wood");
        }
        if (PortiumBlocks.MUD != null) {
            check(PortiumBlocks.MUD.getSoundType().getStepSound().getRegistryName().getPath().equals("block.mud.step"),
                    "mud steps with " + PortiumBlocks.MUD.getSoundType().getStepSound().getRegistryName());
        }
        if (PortiumBlocks.MANGROVE_LEAVES != null) {
            check(Blocks.FIRE.getFlammability(PortiumBlocks.MANGROVE_LEAVES) == 60, "mangrove leaves' flammability " + Blocks.FIRE.getFlammability(PortiumBlocks.MANGROVE_LEAVES));
        }
    }

    private int count(BlockPos from, BlockPos to, Block block) {
        int n = 0;
        if (block == null) return 0;
        for (BlockPos pos : BlockPos.getAllInBoxMutable(from, to)) {
            if (this.world.getBlockState(pos).getBlock() == block) n++;
        }
        return n;
    }

    /** Grows the sapling at pos by bone meal until it is gone (a tree) or 40 tries pass. */
    private boolean growUp(BlockPos pos, Block sapling) {
        for (int i = 0; i < 40 && this.world.getBlockState(pos).getBlock() == sapling; i++) {
            IBlockState state = this.world.getBlockState(pos);
            ((net.minecraft.block.IGrowable) sapling).grow(this.world, this.random, pos, state);
        }
        return this.world.getBlockState(pos).getBlock() != sapling;
    }

    private void clear(BlockPos center, int floor) {
        for (BlockPos pos : BlockPos.getAllInBoxMutable(center.add(-12, -3, -12), center.add(12, 24, 12))) {
            int y = pos.getY() - center.getY();
            IBlockState state = y < -2 ? Blocks.STONE.getDefaultState() : y < 0 ? Block.getStateById(floor) : Blocks.AIR.getDefaultState();
            this.world.setBlockState(pos, y == -3 ? Blocks.STONE.getDefaultState() : state, 2);
        }
    }

    /** 1.20's cherry and mangrove trees from their saplings, hanging propagules, pink petals and leaves. */
    private void trees(BlockPos at) {
        Block cherrySapling = PortiumBlocks.CHERRY_SAPLING;
        Block cherryLog = PortiumBlocks.WOODS_120.get("cherry_log");
        if (cherrySapling != null && cherryLog != null) {
            clear(at, Block.getStateId(Blocks.GRASS.getDefaultState()));
            this.world.setBlockState(at, cherrySapling.getDefaultState(), 2);
            check(growUp(at, cherrySapling), "a cherry sapling didn't grow in 40 bone meals");
            int logs = count(at.add(-8, 0, -8), at.add(8, 12, 8), cherryLog);
            int leaves = count(at.add(-10, 0, -10), at.add(10, 16, 10), PortiumBlocks.CHERRY_LEAVES);
            check(logs >= 7 && logs <= 30 && leaves >= 40, "a cherry tree grew " + logs + " logs and " + leaves + " leaves");
            check(this.world.getBlockState(at.down()).getBlock() == Blocks.DIRT, "the grass under a cherry tree is " + this.world.getBlockState(at.down()));
            boolean sideways = false;
            for (BlockPos pos : BlockPos.getAllInBoxMutable(at.add(-8, 0, -8), at.add(8, 12, 8))) {
                IBlockState state = this.world.getBlockState(pos);
                if (state.getBlock() == cherryLog && state.getValue(BlockRotatedPillar.AXIS) != EnumFacing.Axis.Y) sideways = true;
            }
            check(sideways, "a cherry tree has no sideways branch logs");
            check(PortiumBlocks.CHERRY_LEAVES.getItemDropped(PortiumBlocks.CHERRY_LEAVES.getDefaultState(), this.random, 0) == Item.getItemFromBlock(cherrySapling),
                    "cherry leaves don't drop cherry saplings");
            check(com.michaelsebero.portium.block.plant.FlowerPots.pottedOf(new ItemStack(cherrySapling)) != null, "cherry saplings don't go in pots");
            // 1.14's leaf distance: leaves stay with a log 6 leaves away, and go with none.
            BlockPos row = at.add(0, 20, 0);
            this.world.setBlockState(row, cherryLog.getDefaultState(), 2);
            for (int i = 1; i <= 7; i++) this.world.setBlockState(row.east(i), PortiumBlocks.CHERRY_LEAVES.getDefaultState(), 2);
            for (int i = 1; i <= 7; i++) {
                IBlockState state = this.world.getBlockState(row.east(i));
                state.getBlock().updateTick(this.world, row.east(i), state, this.random);
            }
            check(this.world.getBlockState(row.east(6)).getBlock() == PortiumBlocks.CHERRY_LEAVES && this.world.getBlockState(row.east(7)).getBlock() == Blocks.AIR,
                    "leaves 6 and 7 from a log are " + this.world.getBlockState(row.east(6)).getBlock() + " and " + this.world.getBlockState(row.east(7)).getBlock());
        }
        Block propagule = PortiumBlocks.MANGROVE_PROPAGULE;
        Block mangroveLog = PortiumBlocks.WOODS_120.get("mangrove_log");
        if (propagule != null && mangroveLog != null && PortiumBlocks.MUD != null) {
            BlockPos site = at.add(30, 0, 0);
            clear(site, Block.getStateId(PortiumBlocks.MUD.getDefaultState()));
            this.world.setBlockState(site, propagule.getDefaultState(), 2);
            boolean grown = growUp(site, propagule);
            for (int i = 0; i < 6 && !grown; i++) {
                clear(site, Block.getStateId(PortiumBlocks.MUD.getDefaultState()));
                this.world.setBlockState(site, propagule.getDefaultState(), 2);
                grown = growUp(site, propagule);
            }
            check(grown, "a mangrove propagule didn't grow");
            int logs = count(site.add(-8, 0, -8), site.add(8, 22, 8), mangroveLog);
            int roots = count(site.add(-10, -3, -10), site.add(10, 10, 10), PortiumBlocks.MANGROVE_ROOTS)
                    + count(site.add(-10, -3, -10), site.add(10, 10, 10), PortiumBlocks.MUDDY_MANGROVE_ROOTS);
            int leaves = count(site.add(-10, 0, -10), site.add(10, 24, 10), PortiumBlocks.MANGROVE_LEAVES);
            check(logs >= 2 && roots >= 5 && leaves >= 20, "a mangrove grew " + logs + " logs, " + roots + " roots and " + leaves + " leaves");
            check(count(site.add(-10, -3, -10), site.add(10, 0, 10), PortiumBlocks.MUDDY_MANGROVE_ROOTS) > 0, "no mangrove root turned mud into muddy roots");
            // Bone meal on mangrove leaves hangs a propagule; it ages to 4 and then drops itself.
            BlockPos leaf = site.add(0, 22, 0);
            this.world.setBlockState(leaf, PortiumBlocks.MANGROVE_LEAVES.getDefaultState(), 2);
            this.world.setBlockToAir(leaf.down());
            ((net.minecraft.block.IGrowable) PortiumBlocks.MANGROVE_LEAVES).grow(this.world, this.random, leaf, this.world.getBlockState(leaf));
            IBlockState hanging = this.world.getBlockState(leaf.down());
            check(hanging.getBlock() == propagule && hanging.getValue(com.michaelsebero.portium.block.wild.BlockMangrovePropagule.HANGING)
                    && hanging.getValue(com.michaelsebero.portium.block.wild.BlockMangrovePropagule.AGE) == 0, "bone meal on mangrove leaves gave " + hanging);
            check(propagule.getItemDropped(hanging, this.random, 0) == Items.AIR, "a young hanging propagule drops an item");
            for (int i = 0; i < 4; i++) ((net.minecraft.block.IGrowable) propagule).grow(this.world, this.random, leaf.down(), this.world.getBlockState(leaf.down()));
            hanging = this.world.getBlockState(leaf.down());
            check(hanging.getValue(com.michaelsebero.portium.block.wild.BlockMangrovePropagule.AGE) == 4 && propagule.getItemDropped(hanging, this.random, 0) != Items.AIR,
                    "a hanging propagule after 4 bone meals is " + hanging);
            check(propagule.getStateFromMeta(propagule.getMetaFromState(hanging)) == hanging, "a hanging propagule doesn't keep its state in metadata");
            this.world.setBlockToAir(leaf);
            this.world.neighborChanged(leaf.down(), Blocks.AIR, leaf);
            check(this.world.getBlockState(leaf.down()).getBlock() != propagule, "a hanging propagule stayed when its leaves went");
        }
        Block petals = PortiumBlocks.PINK_PETALS;
        if (petals != null) {
            BlockPos bed = at.add(0, 0, 25);
            this.world.setBlockState(bed.down(), Blocks.GRASS.getDefaultState(), 2);
            this.world.setBlockState(bed, petals.getDefaultState(), 2);
            for (int i = 0; i < 3; i++) ((net.minecraft.block.IGrowable) petals).grow(this.world, this.random, bed, this.world.getBlockState(bed));
            IBlockState state = this.world.getBlockState(bed);
            check(state.getValue(com.michaelsebero.portium.block.wild.BlockPinkPetals.AMOUNT) == 4, "pink petals after 3 bone meals are " + state);
            net.minecraft.util.NonNullList<ItemStack> drops = net.minecraft.util.NonNullList.create();
            petals.getDrops(drops, this.world, bed, state, 0);
            check(drops.size() == 1 && drops.get(0).getCount() == 4, "4 pink petals drop " + drops);
            ItemStack dye = craft(petals);
            check(dye.getItem() == Items.DYE && dye.getMetadata() == 9, "pink petals craft into " + dye);
        }
    }
}
