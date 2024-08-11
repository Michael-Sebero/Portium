package com.michaelsebero.portium.diagnostics;

import com.michaelsebero.portium.block.caves.BlockBigDripleaf;
import com.michaelsebero.portium.block.caves.BlockCaveVines;
import com.michaelsebero.portium.block.caves.BlockGlowLichen;
import com.michaelsebero.portium.block.caves.BlockLightningRod;
import com.michaelsebero.portium.block.caves.BlockPointedDripstone;
import com.michaelsebero.portium.block.caves.BlockSmallDripleaf;
import com.michaelsebero.portium.block.caves.Freezing;
import com.michaelsebero.portium.block.candle.BlockCandle;
import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.world.v118.feature.AzaleaTree;
import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.living.LivingEvent;

import java.util.Random;
import java.util.function.BiConsumer;

/**
 * The dedicated-server test's checks of 1.17's cave plants and blocks: moss spreading, azalea trees, cave vine
 * berries, glow lichen faces, dripleaf growth and tilt, dripstone thickness and falling stalactites, freezing in powder
 * snow, candles and candle cakes, and the lightning rod (drawing lightning, power, cleaning copper).
 */
final class Caves117PlantsTest {

    private static final String WHAT = "1.17 cave plants";

    private final WorldServer world;
    private final BiConsumer<String, String> fail;
    private final Random random = new Random(1171L);
    private final FakePlayer player;

    private Caves117PlantsTest(WorldServer world, BiConsumer<String, String> fail) {
        this.world = world;
        this.fail = fail;
        this.player = FakePlayerFactory.getMinecraft(world);
    }

    static void run(WorldServer world, BlockPos origin, BiConsumer<String, String> fail, BiConsumer<String, Integer> count) {
        Caves117PlantsTest test = new Caves117PlantsTest(world, fail);
        for (BlockPos pos : BlockPos.getAllInBox(origin.add(-4, -2, -4), origin.add(64, 14, 8))) world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
        int checks = 0;
        try {
            if (PortiumBlocks.MOSS_BLOCK != null) {
                checks += test.moss(origin);
                checks += test.azalea(origin.add(8, 0, 0));
                checks += test.caveVines(origin.add(16, 0, 0));
                checks += test.lichen(origin.add(20, 0, 0));
                checks += test.dripleaf(origin.add(24, 0, 0));
            }
            if (PortiumBlocks.POINTED_DRIPSTONE != null) checks += test.dripstone(origin.add(28, 0, 0));
            if (PortiumBlocks.POWDER_SNOW != null) checks += test.powderSnow(origin.add(32, 0, 0));
            if (!PortiumBlocks.CANDLES.isEmpty()) checks += test.candles(origin.add(36, 0, 0));
            if (PortiumBlocks.LIGHTNING_ROD != null) checks += test.lightningRod(origin.add(44, 0, 0));
            if (PortiumBlocks.SCULK_SENSOR != null) checks += test.sculkSensor(origin.add(50, 0, 0));
            if (com.michaelsebero.portium.init.PortiumItems.GLOW_ITEM_FRAME != null) checks += test.glowItemFrame(origin.add(60, 0, 0));
            if (com.michaelsebero.portium.init.PortiumItems.MUSIC_DISC_OTHERSIDE != null) checks += test.otherside();
        } catch (Throwable e) {
            fail.accept(WHAT, "threw " + e);
            e.printStackTrace();
        }
        count.accept(WHAT, checks);
    }

    private void fail(String line) {
        this.fail.accept(WHAT, line);
    }

    private void floor(BlockPos center, int radius, IBlockState state) {
        for (BlockPos pos : BlockPos.getAllInBox(center.add(-radius, 0, -radius), center.add(radius, 0, radius))) this.world.setBlockState(pos, state, 2);
    }

    private int countIn(BlockPos center, int radius, int height, Block block) {
        int n = 0;
        for (BlockPos pos : BlockPos.getAllInBox(center.add(-radius, -1, -radius), center.add(radius, height, radius))) {
            if (this.world.getBlockState(pos).getBlock() == block) n++;
        }
        return n;
    }

    private void use(ItemStack stack, BlockPos pos, EnumFacing face) {
        this.player.setHeldItem(EnumHand.MAIN_HAND, stack);
        ForgeHooks.onRightClickBlock(this.player, EnumHand.MAIN_HAND, pos, face, new Vec3d(pos.getX() + 0.5, pos.getY() + 0.75, pos.getZ() + 0.5));
    }

    private int moss(BlockPos at) {
        floor(at, 3, Blocks.STONE.getDefaultState());
        this.world.setBlockState(at, PortiumBlocks.MOSS_BLOCK.getDefaultState(), 2);
        ((IGrowable) PortiumBlocks.MOSS_BLOCK).grow(this.world, this.random, at, PortiumBlocks.MOSS_BLOCK.getDefaultState());
        if (countIn(at, 3, 0, PortiumBlocks.MOSS_BLOCK) < 2) fail("bone meal on moss didn't spread moss over stone");
        return 1;
    }

    private int azalea(BlockPos at) {
        floor(at, 3, Blocks.DIRT.getDefaultState());
        BlockPos sapling = at.up();
        boolean grown = false;
        for (int i = 0; i < 20 && !grown; i++) grown = AzaleaTree.grow(this.world, this.random, sapling);
        if (!grown) {
            fail("an azalea didn't grow into a tree in 20 tries");
            return 1;
        }
        if (this.world.getBlockState(sapling).getBlock() != Blocks.LOG) fail("the azalea tree has no oak log trunk: " + this.world.getBlockState(sapling));
        if (this.world.getBlockState(at).getBlock() != PortiumBlocks.ROOTED_DIRT) fail("no rooted dirt under the azalea tree");
        if (countIn(sapling, 4, 8, PortiumBlocks.AZALEA_LEAVES) + countIn(sapling, 4, 8, PortiumBlocks.FLOWERING_AZALEA_LEAVES) < 10) fail("the azalea tree has few leaves");
        return 3;
    }

    private int caveVines(BlockPos at) {
        BlockPos ceiling = at.up(6);
        this.world.setBlockState(ceiling, Blocks.STONE.getDefaultState(), 2);
        BlockPos vine = ceiling.down();
        this.world.setBlockState(vine, PortiumBlocks.CAVE_VINES.getDefaultState(), 3);
        IBlockState state = this.world.getBlockState(vine);
        ((IGrowable) state.getBlock()).grow(this.world, this.random, vine, state);
        if (!this.world.getBlockState(vine).getValue(BlockCaveVines.BERRIES)) fail("bone meal didn't give cave vines berries");
        BlockCaveVines.pick(this.world, vine, this.world.getBlockState(vine));
        IBlockState picked = this.world.getBlockState(vine);
        if (picked.getBlock() != PortiumBlocks.CAVE_VINES || picked.getValue(BlockCaveVines.BERRIES)) fail("picking glow berries left " + picked);
        if (PortiumBlocks.CAVE_VINES.getLightValue(picked, this.world, vine) != 0) fail("cave vines without berries give light");
        this.world.setBlockToAir(ceiling);
        if (this.world.getBlockState(vine).getBlock() == PortiumBlocks.CAVE_VINES) fail("cave vines stayed without a ceiling");
        return 4;
    }

    private int lichen(BlockPos at) {
        this.world.setBlockState(at, Blocks.STONE.getDefaultState(), 2);
        this.world.setBlockState(at.east(), Blocks.STONE.getDefaultState(), 2);
        this.world.setBlockState(at.down(), Blocks.STONE.getDefaultState(), 2);
        this.world.setBlockState(at.east().down(), Blocks.STONE.getDefaultState(), 2);
        BlockPos above = at.up();
        if (!BlockGlowLichen.addFace(this.world, above, EnumFacing.DOWN, 2)) fail("glow lichen didn't go on stone");
        if (BlockGlowLichen.addFace(this.world, above, EnumFacing.DOWN, 2)) fail("glow lichen took the same face twice");
        IBlockState state = this.world.getBlockState(above);
        if (!BlockGlowLichen.hasFace(state, EnumFacing.DOWN) || state.getBlock() != BlockGlowLichen.VARIANTS[2]) fail("glow lichen on the floor is " + state);
        int faces = 0;
        for (int i = 0; i < 8; i++) {
            IBlockState here = this.world.getBlockState(above);
            BlockGlowLichen.spreadFromRandomFace(this.world, above, here, this.random);
        }
        for (BlockPos pos : BlockPos.getAllInBox(at.add(-2, -2, -2), at.add(3, 3, 2))) faces += BlockGlowLichen.faces(this.world.getBlockState(pos)).size();
        if (faces < 2) fail("bone meal didn't spread glow lichen");
        int dropped = ((BlockGlowLichen) BlockGlowLichen.VARIANTS[0]).onSheared(new ItemStack(Items.SHEARS), this.world, above, 0).get(0).getCount();
        if (dropped != BlockGlowLichen.faces(this.world.getBlockState(above)).size()) fail("sheared glow lichen dropped " + dropped + " for its faces");
        if (PortiumBlocks.GLOW_LICHEN.getLightValue(this.world.getBlockState(above), this.world, above) != 7) fail("glow lichen's light isn't 7");
        return 5;
    }

    private int dripleaf(BlockPos at) {
        this.world.setBlockState(at, Blocks.CLAY.getDefaultState(), 2);
        BlockSmallDripleaf.place(this.world, at.up(), EnumFacing.NORTH, 2);
        IBlockState small = this.world.getBlockState(at.up());
        if (small.getBlock() != PortiumBlocks.SMALL_DRIPLEAF) {
            fail("small dripleaf didn't place on clay");
            return 1;
        }
        ((IGrowable) small.getBlock()).grow(this.world, this.random, at.up(), small);
        if (this.world.getBlockState(at.up()).getBlock() != PortiumBlocks.BIG_DRIPLEAF_STEM) fail("bone-mealed small dripleaf has no big dripleaf stem");
        BlockPos leaf = at.up();
        while (this.world.getBlockState(leaf).getBlock() == PortiumBlocks.BIG_DRIPLEAF_STEM) leaf = leaf.up();
        IBlockState top = this.world.getBlockState(leaf);
        if (top.getBlock() != PortiumBlocks.BIG_DRIPLEAF) {
            fail("bone-mealed small dripleaf has no big dripleaf on top: " + top);
            return 2;
        }
        int height = leaf.getY() - at.getY();
        if (height < 2 || height > 5) fail("big dripleaf column " + height + " high, not 2-5");
        // An unstable leaf tilts partly, then fully, then springs back.
        this.world.setBlockState(leaf, top.withProperty(BlockBigDripleaf.TILT, BlockBigDripleaf.Tilt.UNSTABLE), 2);
        BlockBigDripleaf.Tilt[] expected = {BlockBigDripleaf.Tilt.PARTIAL, BlockBigDripleaf.Tilt.FULL, BlockBigDripleaf.Tilt.NONE};
        for (BlockBigDripleaf.Tilt tilt : expected) {
            IBlockState now = this.world.getBlockState(leaf);
            now.getBlock().updateTick(this.world, leaf, now, this.random);
            if (this.world.getBlockState(leaf).getValue(BlockBigDripleaf.TILT) != tilt) fail("big dripleaf tilt went to " + this.world.getBlockState(leaf) + ", not " + tilt);
        }
        if (this.world.getBlockState(leaf).getCollisionBoundingBox(this.world, leaf) == null) fail("a level big dripleaf has no collision box");
        return 5;
    }

    private int dripstone(BlockPos at) {
        BlockPos ceiling = at.up(8);
        this.world.setBlockState(ceiling, Blocks.STONE.getDefaultState(), 2);
        for (int i = 1; i <= 3; i++) {
            BlockPos pos = ceiling.down(i);
            this.world.setBlockState(pos, BlockPointedDripstone.state(EnumFacing.DOWN, BlockPointedDripstone.thickness(this.world, pos, EnumFacing.DOWN, false)), 3);
        }
        BlockPointedDripstone.Thickness[] expected = {BlockPointedDripstone.Thickness.BASE, BlockPointedDripstone.Thickness.FRUSTUM, BlockPointedDripstone.Thickness.TIP};
        for (int i = 1; i <= 3; i++) {
            BlockPointedDripstone.Thickness found = this.world.getBlockState(ceiling.down(i)).getValue(BlockPointedDripstone.THICKNESS);
            if (found != expected[i - 1]) fail("stalactite block " + i + " is " + found + ", not " + expected[i - 1]);
        }
        // A stalagmite under it, growing up to meet it, merges the tips.
        this.world.setBlockState(at, Blocks.STONE.getDefaultState(), 2);
        // Take the ceiling away: the stalactite falls (its scheduled tick, run here).
        this.world.setBlockToAir(ceiling);
        IBlockState top = this.world.getBlockState(ceiling.down());
        top.getBlock().updateTick(this.world, ceiling.down(), top, this.random);
        for (int i = 1; i <= 3; i++) {
            if (this.world.getBlockState(ceiling.down(i)).getBlock() == PortiumBlocks.POINTED_DRIPSTONE) fail("an unsupported stalactite didn't fall");
        }
        return 4;
    }

    private int powderSnow(BlockPos at) {
        this.world.setBlockState(at, Blocks.STONE.getDefaultState(), 2);
        this.world.setBlockState(at.up(), PortiumBlocks.POWDER_SNOW.getDefaultState(), 2);
        this.world.setBlockState(at.up(2), PortiumBlocks.POWDER_SNOW.getDefaultState(), 2);
        EntityZombie zombie = new EntityZombie(this.world);
        zombie.setPosition(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5);
        zombie.ticksExisted = 1;
        if (!Freezing.isInPowderSnow(zombie)) fail("a zombie in powder snow isn't in powder snow");
        for (int i = 0; i < Freezing.TICKS_TO_FREEZE + 5; i++) Freezing.onLivingUpdate(new LivingEvent.LivingUpdateEvent(zombie));
        if (!Freezing.isFullyFrozen(zombie)) fail("a zombie " + (Freezing.TICKS_TO_FREEZE + 5) + " ticks in powder snow isn't frozen: " + Freezing.ticksFrozen(zombie));
        zombie.setItemStackToSlot(EntityEquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        for (int i = 0; i < 10; i++) Freezing.onLivingUpdate(new LivingEvent.LivingUpdateEvent(zombie));
        if (Freezing.ticksFrozen(zombie) != Freezing.TICKS_TO_FREEZE - 20) fail("leather boots didn't thaw a zombie: " + Freezing.ticksFrozen(zombie));
        if (PortiumBlocks.POWDER_SNOW.getCollisionBoundingBox(PortiumBlocks.POWDER_SNOW.getDefaultState(), this.world, at.up()) != null) fail("powder snow has a collision box");
        return 4;
    }

    private int candles(BlockPos at) {
        Block candle = PortiumBlocks.CANDLES.get(3);
        this.world.setBlockState(at, Blocks.STONE.getDefaultState(), 2);
        this.world.setBlockState(at.up(), candle.getDefaultState().withProperty(BlockCandle.CANDLES, 3), 2);
        use(new ItemStack(Items.FLINT_AND_STEEL), at.up(), EnumFacing.UP);
        IBlockState lit = this.world.getBlockState(at.up());
        if (lit.getBlock() != candle || !lit.getValue(BlockCandle.LIT)) fail("flint and steel didn't light candles: " + lit);
        else if (candle.getLightValue(lit, this.world, at.up()) != 9) fail("three lit candles give light " + candle.getLightValue(lit, this.world, at.up()));
        if (this.world.getBlockState(at.up(2)).getBlock() == Blocks.FIRE) fail("flint and steel set fire on candles");
        // A candle on a whole cake.
        BlockPos cake = at.add(2, 1, 0);
        this.world.setBlockState(cake.down(), Blocks.STONE.getDefaultState(), 2);
        this.world.setBlockState(cake, Blocks.CAKE.getDefaultState(), 2);
        use(new ItemStack(candle), cake, EnumFacing.UP);
        if (this.world.getBlockState(cake).getBlock() != PortiumBlocks.CANDLE_CAKES.get(3)) fail("a candle on a cake made " + this.world.getBlockState(cake));
        return 3;
    }

    private int sculkSensor(BlockPos at) {
        BlockPos sensor = at.up();
        this.world.setBlockState(at, Blocks.STONE.getDefaultState(), 2);
        this.world.setBlockState(sensor, PortiumBlocks.SCULK_SENSOR.getDefaultState(), 3);
        net.minecraft.tileentity.TileEntity tile = this.world.getTileEntity(sensor);
        if (!(tile instanceof com.michaelsebero.portium.block.sculk.TileEntitySculkSensor)) {
            fail("the sculk sensor has no block entity: " + tile);
            return 1;
        }
        com.michaelsebero.portium.block.sculk.TileEntitySculkSensor listener = (com.michaelsebero.portium.block.sculk.TileEntitySculkSensor) tile;
        tile.onLoad();
        com.michaelsebero.portium.block.sculk.Vibrations.emit(this.world, sensor.add(3, 0, 0), com.michaelsebero.portium.block.sculk.Vibration.BLOCK_PLACE, null);
        for (int i = 0; i < 3; i++) listener.update();
        IBlockState state = this.world.getBlockState(sensor);
        if (state.getValue(com.michaelsebero.portium.block.sculk.BlockSculkSensor.PHASE) != com.michaelsebero.portium.block.sculk.BlockSculkSensor.Phase.ACTIVE) {
            fail("a block placed 3 blocks from a sculk sensor didn't set it off: " + state);
            return 1;
        }
        if (this.world.getStrongPower(sensor.down(), EnumFacing.DOWN) != 10 && this.world.getRedstonePower(sensor.down(), EnumFacing.UP) != 10) {
            fail("a sculk sensor 3 blocks from a vibration gives power " + this.world.getRedstonePower(sensor.down(), EnumFacing.UP) + ", not 10");
        }
        if (state.getComparatorInputOverride(this.world, sensor) != 12) fail("a block placed reads " + state.getComparatorInputOverride(this.world, sensor) + " on a comparator, not 12");
        // 40 ticks on, one tick resting, then it listens again, and wool between shuts it off.
        state.getBlock().updateTick(this.world, sensor, state, this.random);
        IBlockState cooldown = this.world.getBlockState(sensor);
        cooldown.getBlock().updateTick(this.world, sensor, cooldown, this.random);
        if (!com.michaelsebero.portium.block.sculk.BlockSculkSensor.canActivate(this.world.getBlockState(sensor))) fail("a sculk sensor didn't go back to listening");
        this.world.setBlockState(sensor.add(2, 0, 0), Blocks.WOOL.getDefaultState(), 2);
        com.michaelsebero.portium.block.sculk.Vibrations.emit(this.world, sensor.add(4, 0, 0), com.michaelsebero.portium.block.sculk.Vibration.BLOCK_DESTROY, null);
        for (int i = 0; i < 5; i++) listener.update();
        if (!com.michaelsebero.portium.block.sculk.BlockSculkSensor.canActivate(this.world.getBlockState(sensor))) fail("a sculk sensor heard through wool");
        this.world.setBlockToAir(sensor);
        return 5;
    }

    private int glowItemFrame(BlockPos at) {
        this.world.setBlockState(at, Blocks.STONE.getDefaultState(), 2);
        com.michaelsebero.portium.entity.EntityGlowItemFrame frame = new com.michaelsebero.portium.entity.EntityGlowItemFrame(this.world, at.south(), EnumFacing.SOUTH);
        if (!frame.onValidSurface()) {
            fail("a glow item frame won't hang on stone");
            return 1;
        }
        this.world.spawnEntity(frame);
        frame.setDisplayedItem(new ItemStack(Items.DIAMOND));
        frame.dropItemOrSelf(null, true);
        frame.setDead();
        boolean frameDropped = false, diamond = false;
        for (net.minecraft.entity.item.EntityItem item : this.world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class,
                new net.minecraft.util.math.AxisAlignedBB(at).grow(2))) {
            if (item.getItem().getItem() == com.michaelsebero.portium.init.PortiumItems.GLOW_ITEM_FRAME) frameDropped = true;
            if (item.getItem().getItem() == Items.DIAMOND) diamond = true;
            if (item.getItem().getItem() == Items.ITEM_FRAME) fail("a broken glow item frame dropped an item frame");
            item.setDead();
        }
        if (!frameDropped) fail("a broken glow item frame didn't drop itself");
        if (!diamond) fail("a broken glow item frame didn't drop its item");
        return 2;
    }

    private int otherside() {
        int found = 0;
        for (net.minecraft.util.ResourceLocation table : new net.minecraft.util.ResourceLocation[] {net.minecraft.world.storage.loot.LootTableList.CHESTS_SIMPLE_DUNGEON,
                net.minecraft.world.storage.loot.LootTableList.CHESTS_STRONGHOLD_CORRIDOR}) {
            net.minecraft.world.storage.loot.LootPool pool = this.world.getLootTableManager().getLootTableFromLocation(table).getPool("main");
            if (pool != null && (pool.getEntry("minecraft:music_disc_otherside") != null || pool.getEntry("portium:music_disc_otherside") != null)) found++;
            else fail("no Otherside disc in " + table);
        }
        return found;
    }

    private int lightningRod(BlockPos at) {
        Block oxidized = PortiumBlocks.COPPER.get("oxidized_copper");
        this.world.setBlockState(at, oxidized.getDefaultState(), 2);
        BlockPos rod = at.up();
        this.world.setBlockState(rod, PortiumBlocks.LIGHTNING_ROD.getDefaultState(), 3);
        BlockPos target = BlockLightningRod.findRod(this.world, rod.add(60, 0, 40));
        if (!rod.up().equals(target)) fail("lightning 60 blocks off goes to " + target + ", not the rod's top " + rod.up());
        if (BlockLightningRod.findRod(this.world, rod.add(200, 0, 0)) != null) fail("a rod drew lightning 200 blocks away");
        this.world.addWeatherEffect(new EntityLightningBolt(this.world, rod.getX() + 0.5, rod.getY() + 1, rod.getZ() + 0.5, false));
        IBlockState struck = this.world.getBlockState(rod);
        if (struck.getBlock() != PortiumBlocks.LIGHTNING_ROD || !struck.getValue(BlockLightningRod.POWERED)) fail("a struck rod isn't powered: " + struck);
        if (this.world.getRedstonePower(at, EnumFacing.DOWN) != 15 && this.world.getStrongPower(at) != 15) fail("a struck rod doesn't power the block it's on");
        if (this.world.getBlockState(at).getBlock() != PortiumBlocks.COPPER.get("copper_block")) fail("lightning on a rod didn't clean the copper under it: "
                + this.world.getBlockState(at));
        struck.getBlock().updateTick(this.world, rod, this.world.getBlockState(rod), this.random);
        if (this.world.getBlockState(rod).getValue(BlockLightningRod.POWERED)) fail("a rod stayed powered after its tick");
        this.world.weatherEffects.clear();
        return 5;
    }
}
