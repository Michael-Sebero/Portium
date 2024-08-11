package com.michaelsebero.portium.diagnostics;

import java.util.List;
import java.util.function.BiConsumer;

import com.michaelsebero.portium.block.sculk.BlockSculkCatalyst;
import com.michaelsebero.portium.block.sculk.BlockSculkShrieker;
import com.michaelsebero.portium.block.sculk.BlockSculkVein;
import com.michaelsebero.portium.block.sculk.TileEntitySculkCatalyst;
import com.michaelsebero.portium.block.sculk.TileEntitySculkSensor;
import com.michaelsebero.portium.block.sculk.TileEntitySculkShrieker;
import com.michaelsebero.portium.block.sculk.Vibration;
import com.michaelsebero.portium.block.sculk.Vibrations;
import com.michaelsebero.portium.block.sculk.WardenSpawnTracker;
import com.michaelsebero.portium.entity.monster.EntityWarden;
import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.init.PortiumEntities;
import com.michaelsebero.portium.init.PortiumPotions;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

/**
 * The dedicated-server test's checks of 1.19's deep dark: the catalyst taking a dying mob's experience and spreading
 * sculk, the shrieker's warnings up to a summoned warden (by footstep and through a sculk sensor), and the warden:
 * emerging, hearing a vibration, roaring at and killing what it is angry at, the sonic boom, digging away, saving.
 * Mobs and tile entities are ticked by hand. Darkness is only checked as registered (fake players have no connection).
 */
final class Deep119Test {

    private static final String WHAT = "1.19 deep dark";

    private final WorldServer world;
    private final BiConsumer<String, String> fail;
    private final BiConsumer<String, Integer> count;
    private final FakePlayer player;

    private Deep119Test(WorldServer world, BiConsumer<String, String> fail, BiConsumer<String, Integer> count) {
        this.world = world;
        this.fail = fail;
        this.count = count;
        this.player = FakePlayerFactory.getMinecraft(world);
    }

    static void run(WorldServer world, BlockPos origin, BiConsumer<String, String> fail, BiConsumer<String, Integer> count) {
        if (PortiumBlocks.SCULK == null || PortiumBlocks.SCULK_SHRIEKER == null || !PortiumEntities.isRegistered(EntityWarden.class)) return;
        Deep119Test test = new Deep119Test(world, fail, count);
        for (BlockPos pos : BlockPos.getAllInBox(origin.add(-8, -4, -8), origin.add(110, 14, 14))) world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
        int checks = 0;
        try {
            if (!PortiumPotions.isRegistered(PortiumPotions.DARKNESS)) test.fail("darkness is not registered");
            checks++;
            checks += test.catalyst(origin);
            checks += test.shrieker(origin.add(20, 0, 0));
            checks += test.sensorToShrieker(origin.add(40, 0, 0));
            checks += test.fight(origin.add(56, 0, 0));
            checks += test.sonicBoom(origin.add(74, 0, 0));
            checks += test.hearAndDig(origin.add(94, 0, 0));
        } catch (Throwable e) {
            fail.accept(WHAT, "threw " + e);
            e.printStackTrace();
        }
        count.accept(WHAT, checks);
    }

    private void fail(String line) {
        this.fail.accept(WHAT, line);
    }

    private void floor(BlockPos center, int radius, Block block) {
        for (BlockPos pos : BlockPos.getAllInBox(center.add(-radius, -1, -radius), center.add(radius, -1, radius))) {
            this.world.setBlockState(pos, block.getDefaultState(), 2);
        }
    }

    private <T extends EntityLiving> T spawn(T mob, BlockPos at) {
        mob.setLocationAndAngles(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, 0.0F, 0.0F);
        mob.onInitialSpawn(this.world.getDifficultyForLocation(at), null);
        this.world.spawnEntity(mob);
        return mob;
    }

    /** As World.updateEntityWithOptionalForce: ticksExisted is the world's to count, and the warden's 20-tick work reads it. */
    private static void tick(EntityLiving... mobs) {
        for (EntityLiving mob : mobs) {
            if (mob.isDead) continue;
            mob.ticksExisted++;
            mob.onUpdate();
        }
    }

    private void tickTile(BlockPos pos) {
        TileEntity tile = this.world.getTileEntity(pos);
        if (tile instanceof ITickable) ((ITickable) tile).update();
    }

    private int countBlocks(BlockPos center, int radius, Block... blocks) {
        int n = 0;
        List<Block> wanted = java.util.Arrays.asList(blocks);
        for (BlockPos pos : BlockPos.getAllInBox(center.add(-radius, -3, -radius), center.add(radius, 4, radius))) {
            if (wanted.contains(this.world.getBlockState(pos).getBlock())) n++;
        }
        return n;
    }

    /** A zombie killed by a player beside a catalyst: no experience orbs, a bloom, and sculk spreading over the floor. */
    private int catalyst(BlockPos o) {
        this.floor(o, 7, Blocks.STONE);
        BlockPos catalystPos = o.add(-3, 0, 0);
        this.world.setBlockState(catalystPos, PortiumBlocks.SCULK_CATALYST.getDefaultState(), 3);
        EntityZombie zombie = this.spawn(new EntityZombie(this.world), o.add(2, 0, 0));
        zombie.setItemStackToSlot(net.minecraft.inventory.EntityEquipmentSlot.MAINHAND, net.minecraft.item.ItemStack.EMPTY);
        zombie.attackEntityFrom(DamageSource.causePlayerDamage(this.player), 1000.0F);
        for (int i = 0; i < 30 && !zombie.isDead; i++) tick(zombie);
        int checks = 1;
        if (!zombie.isDead) fail("a zombie killed by a player never finished dying");
        List<EntityXPOrb> orbs = this.world.getEntitiesWithinAABB(EntityXPOrb.class, new AxisAlignedBB(o).grow(6));
        if (!orbs.isEmpty()) fail("a zombie dying by a catalyst dropped " + orbs.size() + " experience orbs");
        checks++;
        IBlockState state = this.world.getBlockState(catalystPos);
        if (!(state.getBlock() instanceof BlockSculkCatalyst) || !state.getValue(BlockSculkCatalyst.BLOOM)) fail("the catalyst did not bloom when the zombie died");
        checks++;
        TileEntity tile = this.world.getTileEntity(catalystPos);
        if (!(tile instanceof TileEntitySculkCatalyst) || ((TileEntitySculkCatalyst) tile).spreader().getCursors().isEmpty()) {
            fail("the catalyst has no charge after the zombie died");
            return checks + 1;
        }
        checks++;
        // A bigger charge too, as several deaths would give, then the spreading itself.
        ((TileEntitySculkCatalyst) tile).spreader().addCursors(o.add(2, 0, 2), 60);
        for (int i = 0; i < 600; i++) this.tickTile(catalystPos);
        int sculk = this.countBlocks(o, 7, PortiumBlocks.SCULK);
        int veins = 0;
        for (BlockPos pos : BlockPos.getAllInBox(o.add(-7, -3, -7), o.add(7, 4, 7))) if (BlockSculkVein.isVein(this.world.getBlockState(pos))) veins++;
        count("sculk spread from a catalyst", sculk);
        if (sculk < 5) fail("only " + sculk + " sculk spread from the catalyst's charges (" + veins + " veins)");
        if (veins < 1) fail("no sculk veins grew with the catalyst's sculk");
        return checks + 2;
    }

    private void count(String what, int n) {
        this.count.accept("1.19 " + what, n);
    }

    private void resetTracker() {
        WardenSpawnTracker tracker = WardenSpawnTracker.of(this.player);
        tracker.warningLevel = 0;
        tracker.cooldownTicks = 0;
        tracker.ticksSinceLastWarning = 0;
        tracker.save(this.player);
    }

    private void clearCooldown() {
        WardenSpawnTracker tracker = WardenSpawnTracker.of(this.player);
        tracker.cooldownTicks = 0;
        tracker.save(this.player);
    }

    /** Four warnings from a summoning shrieker, the fourth answered by a warden emerging nearby. */
    private int shrieker(BlockPos o) {
        this.floor(o, 7, Blocks.STONE);
        this.resetTracker();
        this.player.setPosition(o.getX() + 0.5, o.getY() + 0.5, o.getZ() + 0.5);
        BlockPos pos = o;
        this.world.setBlockState(pos, PortiumBlocks.SCULK_SHRIEKER.getDefaultState().withProperty(BlockSculkShrieker.CAN_SUMMON, true), 3);
        TileEntitySculkShrieker shrieker = (TileEntitySculkShrieker) this.world.getTileEntity(pos);
        int checks = 0;
        boolean peaceful = this.world.getDifficulty() == net.minecraft.world.EnumDifficulty.PEACEFUL;
        for (int level = 1; level <= 4; level++) {
            this.clearCooldown();
            PortiumBlocks.SCULK_SHRIEKER.onEntityWalk(this.world, pos, this.player);
            IBlockState state = this.world.getBlockState(pos);
            if (!state.getValue(BlockSculkShrieker.SHRIEKING)) fail("stepping on a shrieker (warning " + level + ") did not make it shriek");
            if (!peaceful && shrieker.warningLevel() != level) fail("a shriek's warning level is " + shrieker.warningLevel() + ", not " + level);
            checks += 2;
            PortiumBlocks.SCULK_SHRIEKER.updateTick(this.world, pos, state, this.world.rand);
            if (this.world.getBlockState(pos).getValue(BlockSculkShrieker.SHRIEKING)) fail("a shriek did not end at its scheduled tick");
            checks++;
        }
        List<EntityWarden> wardens = this.world.getEntitiesWithinAABB(EntityWarden.class, new AxisAlignedBB(pos).grow(8, 8, 8));
        if (peaceful) {
            if (!wardens.isEmpty()) fail("a shrieker summoned a warden on peaceful");
        } else if (wardens.isEmpty()) {
            fail("the fourth warning summoned no warden");
        } else {
            EntityWarden warden = wardens.get(0);
            if (warden.getPose() != EntityWarden.EMERGING) fail("a summoned warden is not emerging (pose " + warden.getPose() + ")");
            float health = warden.getHealth();
            warden.attackEntityFrom(DamageSource.causePlayerDamage(this.player), 20.0F);
            if (warden.getHealth() < health) fail("an emerging warden took damage");
            for (int i = 0; i < EntityWarden.EMERGE_DURATION + 2; i++) tick(warden);
            if (warden.getPose() != EntityWarden.STANDING) fail("a warden still has pose " + warden.getPose() + " after emerging");
            warden.setDead();
        }
        checks += 3;
        // A placed shrieker never summons.
        IBlockState placed = PortiumBlocks.SCULK_SHRIEKER.getStateForPlacement(this.world, pos, net.minecraft.util.EnumFacing.UP, 0, 0, 0, 0, this.player);
        if (placed.getValue(BlockSculkShrieker.CAN_SUMMON)) fail("a placed shrieker can summon");
        this.resetTracker();
        return checks + 1;
    }

    /** A block placed by a player near a sculk sensor: the sensor clicks, and a shrieker 5 blocks away hears it and shrieks. */
    private int sensorToShrieker(BlockPos o) {
        if (PortiumBlocks.SCULK_SENSOR == null) return 0;
        this.floor(o, 6, Blocks.STONE);
        this.resetTracker();
        BlockPos sensor = o;
        BlockPos shrieker = o.add(5, 0, 0);
        this.world.setBlockState(sensor, PortiumBlocks.SCULK_SENSOR.getDefaultState(), 3);
        this.world.setBlockState(shrieker, PortiumBlocks.SCULK_SHRIEKER.getDefaultState(), 3);
        this.world.getTileEntity(sensor).onLoad();
        this.world.getTileEntity(shrieker).onLoad();
        this.player.setPosition(o.getX() - 3.5, o.getY(), o.getZ() + 0.5);
        Vibrations.emit(this.world, o.add(-3, 0, 0), Vibration.BLOCK_PLACE, this.player);
        boolean shrieked = false;
        for (int i = 0; i < 20 && !shrieked; i++) {
            this.tickTile(sensor);
            this.tickTile(shrieker);
            shrieked = this.world.getBlockState(shrieker).getValue(BlockSculkShrieker.SHRIEKING);
        }
        TileEntity tile = this.world.getTileEntity(sensor);
        if (tile instanceof TileEntitySculkSensor && ((TileEntitySculkSensor) tile).lastFrequency() != Vibration.BLOCK_PLACE.frequency) {
            fail("the sensor did not hear the block placed");
        }
        if (!shrieked) fail("a shrieker did not hear the sensor clicking because of a player");
        this.world.setBlockToAir(sensor);
        this.world.setBlockToAir(shrieker);
        this.resetTracker();
        return 2;
    }

    private static String state(EntityWarden w, net.minecraft.entity.Entity e) {
        return "pose " + w.getPose() + ", dead " + w.isDead + ", target " + (w.getAttackTarget() == null ? "none" : w.getAttackTarget().getName())
                + ", anger " + w.getAngerManagement().getActiveAnger(e) + "/" + w.getAngerManagement().getActiveAnger(null)
                + ", distance " + String.format("%.1f", w.getDistance(e)) + ", it " + (e.isDead ? "dead" : "alive") + " at " + e.getPosition();
    }

    private EntityWarden warden(BlockPos at) {
        EntityWarden warden = this.spawn(new EntityWarden(this.world), at);
        return warden;
    }

    /** A warden angry at a pig roars at it, then kills it. */
    private int fight(BlockPos o) {
        this.floor(o, 7, Blocks.STONE);
        EntityWarden warden = this.warden(o);
        EntityPig pig = this.spawn(new EntityPig(this.world), o.add(4, 0, 0));
        pig.setNoAI(true);
        warden.increaseAngerAt(pig, 90, false);
        boolean roared = false;
        int ticks = 0;
        StringBuilder trace = new StringBuilder();
        for (; ticks < 400 && !pig.isDead && pig.getHealth() > 0; ticks++) {
            tick(warden, pig);
            roared |= warden.getPose() == EntityWarden.ROARING;
            if (ticks % 40 == 0) trace.append("\n  ").append(ticks).append(": ").append(state(warden, pig));
        }
        if (pig.getHealth() > 0) com.michaelsebero.portium.Portium.LOGGER.info("Server test: warden fight trace:{}", trace);
        if (!roared) fail("a warden angry at a pig never roared");
        if (pig.getHealth() > 0) fail("a warden angry at a pig did not kill it in 400 ticks (" + state(warden, pig) + ")");
        else this.count("warden killed a pig, ticks", ticks);
        warden.setDead();
        pig.setDead();
        return 2;
    }

    /** A zombie the warden cannot reach, 9 blocks off on a pillar: a sonic boom takes 10 health through its armour. */
    private int sonicBoom(BlockPos o) {
        this.floor(o, 10, Blocks.STONE);
        BlockPos top = o.add(9, 3, 0);
        for (int y = 0; y < 3; y++) this.world.setBlockState(o.add(9, y, 0), Blocks.BEDROCK.getDefaultState(), 2);
        for (BlockPos pos : BlockPos.getAllInBox(o.add(7, 0, -2), o.add(11, 0, 2))) {
            if (pos.getX() != o.getX() + 9 || pos.getZ() != o.getZ()) this.world.setBlockState(pos, Blocks.WATER.getDefaultState(), 2);
        }
        EntityWarden warden = this.warden(o);
        EntityZombie zombie = this.spawn(new EntityZombie(this.world), top);
        zombie.setNoAI(true);
        zombie.setItemStackToSlot(net.minecraft.inventory.EntityEquipmentSlot.CHEST, new net.minecraft.item.ItemStack(net.minecraft.init.Items.DIAMOND_CHESTPLATE));
        warden.increaseAngerAt(zombie, 100, false);
        float health = zombie.getHealth();
        int ticks = 0;
        StringBuilder trace = new StringBuilder();
        for (; ticks < 500 && zombie.getHealth() >= health; ticks++) {
            tick(warden);
            zombie.hurtResistantTime = 0;
            if (ticks % 50 == 0) trace.append("\n  ").append(ticks).append(": ").append(state(warden, zombie));
        }
        if (zombie.getHealth() >= health) com.michaelsebero.portium.Portium.LOGGER.info("Server test: warden sonic boom trace:{}", trace);
        float lost = health - zombie.getHealth();
        if (lost < 9.5F) fail("a warden's sonic boom took " + lost + " health from an armoured zombie it could not reach (500 ticks; " + state(warden, zombie) + ")");
        else this.count("sonic boom, ticks", ticks);
        warden.setDead();
        zombie.setDead();
        return 1;
    }

    /** A vibration 8 blocks away: anger at its source and a place to investigate; with nothing to do, a warden digs away; saving keeps anger. */
    private int hearAndDig(BlockPos o) {
        this.floor(o, 7, Blocks.STONE);
        EntityWarden warden = this.warden(o);
        tick(warden);
        EntityPig pig = this.spawn(new EntityPig(this.world), o.add(0, 0, 8));
        pig.setNoAI(true);
        Vibrations.emit(this.world, o.add(0, 0, 8), Vibration.HIT_GROUND, pig);
        for (int i = 0; i < 12; i++) tick(warden);
        int anger = warden.getAngerManagement().getActiveAnger(pig);
        if (anger < 30) fail("a warden that heard a pig 8 blocks off has anger " + anger + " at it");
        if (warden.getDisturbanceLocation() == null) fail("a warden that heard a vibration has nowhere to investigate");
        NBTTagCompound tag = new NBTTagCompound();
        warden.writeToNBT(tag);
        if (tag.getTagList("anger", 10).tagCount() != 1) fail("a warden saved " + tag.getTagList("anger", 10).tagCount() + " suspects, not 1");
        pig.setDead();
        warden.setDead();
        // Digging: a warden whose minute is nearly up, with nothing near.
        EntityWarden digger = this.warden(o);
        NBTTagCompound dig = new NBTTagCompound();
        digger.writeEntityToNBT(dig);
        dig.setInteger("dig_cooldown", 1);
        digger.readEntityFromNBT(dig);
        boolean digging = false;
        for (int i = 0; i < 200 && !digger.isDead; i++) {
            tick(digger);
            digging |= digger.getPose() == EntityWarden.DIGGING;
        }
        if (!digging) fail("a warden with nothing to do never dug down");
        if (!digger.isDead) fail("a digging warden was still there after 200 ticks");
        return 5;
    }
}
