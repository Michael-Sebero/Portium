package com.michaelsebero.portium.diagnostics;

import com.michaelsebero.portium.entity.passive.EntityAxolotl;
import com.michaelsebero.portium.entity.passive.EntityGlowSquid;
import com.michaelsebero.portium.entity.passive.EntityGoat;
import com.michaelsebero.portium.init.PortiumEntities;
import com.michaelsebero.portium.init.PortiumItems;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import java.util.function.BiConsumer;

/**
 * The dedicated-server test's checks of 1.17's mobs: the glow squid (going dark when hurt, glow ink sac drops, where it
 * may spawn), the goat (milk, wheat, fall damage, a ram that lands, a long jump out of a pit) and the axolotl (bucket
 * round trip, breeding food, drying out, playing dead, the regeneration it gives). The mobs are ticked here by hand.
 */
final class Mobs117Test {

    private static final String WHAT = "1.17 mobs";

    private final WorldServer world;
    private final BiConsumer<String, String> fail;
    private final FakePlayer player;

    private Mobs117Test(WorldServer world, BiConsumer<String, String> fail) {
        this.world = world;
        this.fail = fail;
        this.player = FakePlayerFactory.getMinecraft(world);
    }

    static void run(WorldServer world, BlockPos origin, BiConsumer<String, String> fail, BiConsumer<String, Integer> count) {
        Mobs117Test test = new Mobs117Test(world, fail);
        for (BlockPos pos : BlockPos.getAllInBox(origin.add(-4, -4, -4), origin.add(60, 12, 12))) world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
        int checks = 0;
        try {
            if (PortiumEntities.isRegistered(EntityGlowSquid.class)) checks += test.glowSquid(origin);
            if (PortiumEntities.isRegistered(EntityGoat.class)) {
                checks += test.goat(origin.add(10, 0, 0));
                checks += test.ram(origin.add(20, 0, 0));
                checks += test.longJump(origin.add(40, 0, 0));
            }
            if (PortiumEntities.isRegistered(EntityAxolotl.class)) checks += test.axolotl(origin.add(50, 0, 0));
        } catch (Throwable e) {
            fail.accept(WHAT, "threw " + e);
            e.printStackTrace();
        }
        count.accept(WHAT, checks);
    }

    private void fail(String line) {
        this.fail.accept(WHAT, line);
    }

    private void floor(BlockPos center, int radius) {
        for (BlockPos pos : BlockPos.getAllInBox(center.add(-radius, 0, -radius), center.add(radius, 0, radius))) this.world.setBlockState(pos, Blocks.STONE.getDefaultState(), 2);
    }

    private <T extends EntityLiving> T spawn(T mob, BlockPos at) {
        mob.setLocationAndAngles(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, 0.0F, 0.0F);
        mob.onInitialSpawn(this.world.getDifficultyForLocation(at), null);
        this.world.spawnEntity(mob);
        return mob;
    }

    private void tick(EntityLiving... mobs) {
        for (EntityLiving mob : mobs) {
            if (!mob.isDead) mob.onUpdate();
        }
    }

    private int glowSquid(BlockPos at) {
        int checks = 0;
        // Deep, dark water: a stone box round one water block at y 20.
        BlockPos deep = new BlockPos(at.getX(), 20, at.getZ());
        for (BlockPos pos : BlockPos.getAllInBox(deep.add(-1, -1, -1), deep.add(1, 2, 1))) this.world.setBlockState(pos, Blocks.STONE.getDefaultState(), 2);
        this.world.setBlockState(deep, Blocks.WATER.getDefaultState(), 2);
        this.world.setBlockState(deep.up(), Blocks.WATER.getDefaultState(), 2);
        EntityGlowSquid squid = new EntityGlowSquid(this.world);
        squid.setLocationAndAngles(deep.getX() + 0.5D, deep.getY(), deep.getZ() + 0.5D, 0.0F, 0.0F);
        if (!squid.getCanSpawnHere()) fail("a glow squid may not spawn in dark water at y 20 (light " + this.world.getLight(deep) + ")");
        BlockPos shallow = at.up();
        this.world.setBlockState(shallow, Blocks.WATER.getDefaultState(), 2);
        squid.setLocationAndAngles(shallow.getX() + 0.5D, shallow.getY(), shallow.getZ() + 0.5D, 0.0F, 0.0F);
        if (squid.getCanSpawnHere()) fail("a glow squid may spawn in open water at y " + shallow.getY());
        checks += 2;
        spawn(squid, shallow);
        squid.attackEntityFrom(DamageSource.causePlayerDamage(this.player), 1.0F);
        if (squid.getDarkTicksRemaining() != 100) fail("a hurt glow squid's dark ticks are " + squid.getDarkTicksRemaining() + ", not 100");
        squid.onUpdate();
        if (squid.getDarkTicksRemaining() != 99) fail("a glow squid's dark ticks don't count down");
        checks += 2;
        squid.setHealth(0.0F);
        squid.onDeath(DamageSource.causePlayerDamage(this.player));
        int sacs = 0;
        for (EntityItem item : this.world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(shallow).grow(3.0D))) {
            if (item.getItem().getItem() == PortiumItems.GLOW_INK_SAC) sacs += item.getItem().getCount();
            item.setDead();
        }
        if (sacs < 1 || sacs > 3) fail("a glow squid dropped " + sacs + " glow ink sacs, not 1-3");
        squid.setDead();
        return checks + 1;
    }

    private int goat(BlockPos at) {
        int checks = 0;
        floor(at, 2);
        EntityGoat goat = spawn(new EntityGoat(this.world), at.up());
        this.player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        goat.processInteract(this.player, EnumHand.MAIN_HAND);
        if (this.player.getHeldItemMainhand().getItem() != Items.MILK_BUCKET) fail("milking a goat gave " + this.player.getHeldItemMainhand());
        this.player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.WHEAT));
        goat.processInteract(this.player, EnumHand.MAIN_HAND);
        if (!goat.isInLove()) fail("a goat fed wheat isn't in love");
        checks += 2;
        float before = goat.getHealth();
        goat.fall(12.0F, 1.0F);
        if (goat.getHealth() != before) fail("a goat took damage falling 12 blocks (1.17 takes 10 off)");
        goat.fall(20.0F, 1.0F);
        if (Math.abs(before - goat.getHealth() - 7.0F) > 0.01F) fail("a goat falling 20 blocks lost " + (before - goat.getHealth()) + " health, not 7");
        checks += 2;
        goat.setScreamingGoat(true);
        NBTTagCompound tag = new NBTTagCompound();
        goat.writeEntityToNBT(tag);
        EntityGoat copy = new EntityGoat(this.world);
        copy.readEntityFromNBT(tag);
        if (!copy.isScreamingGoat()) fail("a screaming goat isn't screaming after saving");
        goat.setDead();
        return checks + 1;
    }

    /** A goat rams a pig standing still 6 blocks away on open ground within 400 ticks. */
    private int ram(BlockPos at) {
        floor(at.add(6, 0, 0), 9);
        EntityGoat goat = spawn(new EntityGoat(this.world), at.up());
        NBTTagCompound tag = new NBTTagCompound();
        goat.writeEntityToNBT(tag);
        tag.setInteger("portium:RamCooldown", 0);
        tag.setInteger("portium:LongJumpCooldown", 100000);
        goat.readEntityFromNBT(tag);
        EntityPig pig = spawn(new EntityPig(this.world), at.add(6, 1, 0));
        pig.setNoAI(true);
        float health = pig.getHealth();
        int ticks = 0;
        while (ticks < 400 && pig.getHealth() >= health) {
            tick(goat, pig);
            ticks++;
        }
        if (pig.getHealth() >= health) fail("a goat didn't ram a pig 6 blocks away in 400 ticks (" + state(goat) + ")");
        goat.setDead();
        pig.setDead();
        return 1;
    }

    /** A goat in a 3x3 pit two blocks deep, which it can't walk out of, leaps out within 300 ticks. */
    private int longJump(BlockPos at) {
        floor(at, 5);
        for (BlockPos pos : BlockPos.getAllInBox(at.add(-5, 1, -5), at.add(5, 2, 5))) this.world.setBlockState(pos, Blocks.STONE.getDefaultState(), 2);
        for (BlockPos pos : BlockPos.getAllInBox(at.add(-1, 1, -1), at.add(1, 2, 1))) this.world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
        EntityGoat goat = spawn(new EntityGoat(this.world), at.up());
        NBTTagCompound tag = new NBTTagCompound();
        goat.writeEntityToNBT(tag);
        tag.setInteger("portium:RamCooldown", 100000);
        tag.setInteger("portium:LongJumpCooldown", 0);
        goat.readEntityFromNBT(tag);
        int ticks = 0;
        while (ticks < 300 && goat.posY < at.getY() + 3) {
            tick(goat);
            ticks++;
        }
        if (goat.posY < at.getY() + 3) fail("a goat didn't leap out of a 2-deep pit in 300 ticks (" + state(goat) + ")");
        goat.setDead();
        return 1;
    }

    /** What a goat was doing, for a failure. */
    private static String state(EntityGoat goat) {
        NBTTagCompound tag = new NBTTagCompound();
        goat.writeEntityToNBT(tag);
        StringBuilder running = new StringBuilder();
        for (net.minecraft.entity.ai.EntityAITasks.EntityAITaskEntry entry : goat.tasks.taskEntries) {
            if (entry.using) running.append(entry.action.getClass().getSimpleName()).append(' ');
        }
        return "at " + goat.getPositionVector() + ", onGround " + goat.onGround + ", ram cooldown " + tag.getInteger("portium:RamCooldown")
                + ", jump cooldown " + tag.getInteger("portium:LongJumpCooldown") + ", ticks " + goat.ticksExisted + ", running " + running;
    }

    private int axolotl(BlockPos at) {
        int checks = 0;
        floor(at, 3);
        // A pool to play dead in.
        BlockPos pool = at.add(0, 1, 0);
        for (BlockPos pos : BlockPos.getAllInBox(pool.add(-2, 0, -2), pool.add(2, 2, 2))) this.world.setBlockState(pos, Blocks.STONE.getDefaultState(), 2);
        for (BlockPos pos : BlockPos.getAllInBox(pool.add(-1, 0, -1), pool.add(1, 1, 1))) this.world.setBlockState(pos, Blocks.WATER.getDefaultState(), 2);
        EntityAxolotl axolotl = spawn(new EntityAxolotl(this.world), pool);
        tick(axolotl);
        // Breeding food: a bucket of tropical fish, which gives back the water bucket.
        if (PortiumItems.TROPICAL_FISH_BUCKET != null) {
            this.player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(PortiumItems.TROPICAL_FISH_BUCKET));
            axolotl.processInteract(this.player, EnumHand.MAIN_HAND);
            if (!axolotl.isInLove()) fail("an axolotl fed a bucket of tropical fish isn't in love");
            if (this.player.getHeldItemMainhand().getItem() != Items.WATER_BUCKET) fail("feeding an axolotl left " + this.player.getHeldItemMainhand() + ", not a water bucket");
            checks += 2;
            axolotl.resetInLove();
        }
        // Playing dead when hurt in water (one hit in three, here up to 60 tries).
        boolean dead = false;
        for (int i = 0; i < 60 && !dead; i++) {
            axolotl.setHealth(axolotl.getMaxHealth());
            axolotl.hurtResistantTime = 0;
            axolotl.attackEntityFrom(DamageSource.causePlayerDamage(this.player), 5.0F);
            for (int t = 0; t < 4; t++) tick(axolotl);
            dead = axolotl.isPlayingDead();
        }
        if (!dead) {
            NBTTagCompound state = new NBTTagCompound();
            axolotl.writeEntityToNBT(state);
            fail("an axolotl hurt in water never played dead (at " + axolotl.getPositionVector() + ", in water " + axolotl.isInWater() + ", play dead ticks "
                    + state.getInteger("portium:PlayDeadTicks") + ", dead " + axolotl.isDead + ")");
        }
        else if (axolotl.getActivePotionEffect(MobEffects.REGENERATION) == null) fail("an axolotl playing dead has no regeneration");
        checks += 2;
        // Scooped into a bucket and back.
        axolotl.setVariant(EntityAxolotl.Variant.GOLD);
        this.player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        axolotl.processInteract(this.player, EnumHand.MAIN_HAND);
        ItemStack bucket = this.player.getHeldItemMainhand();
        if (bucket.getItem() != PortiumItems.AXOLOTL_BUCKET || !axolotl.isDead) {
            fail("scooping an axolotl gave " + bucket + (axolotl.isDead ? "" : " and left it there"));
        } else {
            EntityAxolotl back = new EntityAxolotl(this.world);
            back.loadFromBucketTag(bucket.getTagCompound() == null ? new NBTTagCompound() : bucket.getTagCompound());
            if (back.getVariant() != EntityAxolotl.Variant.GOLD) fail("an axolotl came out of its bucket " + back.getVariant() + ", not gold");
        }
        checks += 2;
        // Drying out on land: at -20 air it takes 2 damage.
        EntityAxolotl dry = spawn(new EntityAxolotl(this.world), at.add(3, 1, 3));
        dry.setAir(-19);
        float health = dry.getHealth();
        dry.onEntityUpdate();
        if (Math.abs(health - dry.getHealth() - 2.0F) > 0.01F) fail("an axolotl out of air on land lost " + (health - dry.getHealth()) + " health, not 2");
        dry.setAir(EntityAxolotl.MAX_AIR);
        dry.onEntityUpdate();
        if (dry.getAir() != EntityAxolotl.MAX_AIR - 1) fail("an axolotl on land has " + dry.getAir() + " air after a tick from 6000");
        checks += 2;
        // The regeneration it gives the player who killed its target.
        this.player.clearActivePotions();
        dry.applySupportingEffects(this.player);
        if (this.player.getActivePotionEffect(MobEffects.REGENERATION) == null || this.player.getActivePotionEffect(MobEffects.REGENERATION).getDuration() != 100) {
            fail("an axolotl's support gave " + this.player.getActivePotionEffect(MobEffects.REGENERATION) + ", not 100 ticks of regeneration");
        }
        this.player.clearActivePotions();
        dry.setDead();
        return checks + 1;
    }
}
