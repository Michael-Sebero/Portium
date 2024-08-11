package com.michaelsebero.portium.diagnostics;

import com.michaelsebero.portium.block.wild.BlockFrogspawn;
import com.michaelsebero.portium.entity.passive.EntityFrog;
import com.michaelsebero.portium.entity.passive.EntityTadpole;
import com.michaelsebero.portium.init.PortiumBiomes;
import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.init.PortiumEntities;
import com.michaelsebero.portium.init.PortiumItems;
import com.michaelsebero.portium.world.biome.Biome118;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

/**
 * The dedicated-server test's checks of 1.19's frogs: variants by biome, saving, eating a magma cube (a froglight) and a
 * slime (a slime ball) with the tongue, a long jump out of a pit, breeding and laying frogspawn on water by the shore,
 * frogspawn hatching and breaking, and tadpoles (feeding, the bucket, growing into frogs). Mobs are ticked by hand.
 */
final class Frogs119Test {

    private static final String WHAT = "1.19 frogs";

    private final WorldServer world;
    private final BiConsumer<String, String> fail;
    private final BiConsumer<String, Integer> count;
    private final FakePlayer player;

    private Frogs119Test(WorldServer world, BiConsumer<String, String> fail, BiConsumer<String, Integer> count) {
        this.world = world;
        this.fail = fail;
        this.count = count;
        this.player = FakePlayerFactory.getMinecraft(world);
    }

    static void run(WorldServer world, BlockPos origin, BiConsumer<String, String> fail, BiConsumer<String, Integer> count) {
        if (!PortiumEntities.isRegistered(EntityFrog.class) || PortiumBlocks.FROGSPAWN == null) return;
        Frogs119Test test = new Frogs119Test(world, fail, count);
        for (BlockPos pos : BlockPos.getAllInBox(origin.add(-6, -4, -6), origin.add(70, 12, 12))) world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
        int checks = 0;
        try {
            checks += test.variants();
            checks += test.eat(origin, true);
            checks += test.eat(origin.add(12, 0, 0), false);
            checks += test.longJump(origin.add(24, 0, 0));
            checks += test.frogspawn(origin.add(36, 0, 0));
            checks += test.tadpole(origin.add(46, 0, 0));
            checks += test.breed(origin.add(58, 0, 0));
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
        for (BlockPos pos : BlockPos.getAllInBox(center.add(-radius, 0, -radius), center.add(radius, 0, radius))) {
            this.world.setBlockState(pos, Blocks.STONE.getDefaultState(), 2);
        }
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

    private static void setLongJumpCooldown(EntityFrog frog, int ticks) {
        NBTTagCompound tag = new NBTTagCompound();
        frog.writeEntityToNBT(tag);
        tag.setInteger("portium:LongJumpCooldown", ticks);
        frog.readEntityFromNBT(tag);
    }

    private int variants() {
        Object[][] cases = {{Biomes.PLAINS, EntityFrog.Variant.TEMPERATE}, {Biomes.SWAMPLAND, EntityFrog.Variant.TEMPERATE},
                {Biomes.DESERT, EntityFrog.Variant.WARM}, {Biomes.JUNGLE, EntityFrog.Variant.WARM}, {Biomes.MESA, EntityFrog.Variant.WARM},
                {Biomes.ICE_PLAINS, EntityFrog.Variant.COLD}, {Biomes.COLD_TAIGA, EntityFrog.Variant.COLD}, {Biomes.SKY, EntityFrog.Variant.COLD}};
        int checks = 0;
        for (Object[] c : cases) {
            EntityFrog.Variant got = EntityFrog.Variant.forBiome((net.minecraft.world.biome.Biome) c[0]);
            if (got != c[1]) fail("a frog from " + ((net.minecraft.world.biome.Biome) c[0]).getRegistryName() + " is " + got + ", not " + c[1]);
            checks++;
        }
        net.minecraft.world.biome.Biome mangrove = PortiumBiomes.BIOMES_118.get(Biome118.Kind.MANGROVE_SWAMP);
        if (mangrove != null) {
            if (EntityFrog.Variant.forBiome(mangrove) != EntityFrog.Variant.WARM) fail("a frog from a mangrove swamp isn't warm");
            checks++;
        }
        EntityFrog frog = new EntityFrog(this.world);
        frog.setVariant(EntityFrog.Variant.COLD);
        NBTTagCompound tag = new NBTTagCompound();
        frog.writeEntityToNBT(tag);
        EntityFrog copy = new EntityFrog(this.world);
        copy.readEntityFromNBT(tag);
        if (!"minecraft:cold".equals(tag.getString("variant")) || copy.getVariant() != EntityFrog.Variant.COLD) {
            fail("a cold frog saves as '" + tag.getString("variant") + "' and loads as " + copy.getVariant());
        }
        return checks + 1;
    }

    /**
     * A frog on open ground eats a small magma cube (a warm frog: a pearlescent froglight, no magma cream) or a small
     * slime (one slime ball) three blocks away within 400 ticks.
     */
    private int eat(BlockPos at, boolean magma) {
        floor(at, 5);
        EntityFrog frog = spawn(new EntityFrog(this.world), at.up());
        frog.setVariant(EntityFrog.Variant.WARM);
        setLongJumpCooldown(frog, 100000);
        EntitySlime prey = magma ? new EntityMagmaCube(this.world) : new EntitySlime(this.world);
        prey.setLocationAndAngles(at.getX() + 3.5D, at.getY() + 1, at.getZ() + 0.5D, 0.0F, 0.0F);
        NBTTagCompound tag = new NBTTagCompound();
        prey.writeEntityToNBT(tag);
        tag.setInteger("Size", 0);
        prey.readEntityFromNBT(tag);
        prey.setNoAI(true);
        this.world.spawnEntity(prey);
        int ticks = 0;
        while (ticks < 400 && !prey.isDead) {
            tick(frog, prey);
            ticks++;
        }
        String what = magma ? "magma cube" : "slime";
        if (!prey.isDead) {
            fail("a frog didn't eat a small " + what + " 3 blocks away in 400 ticks (" + state(frog) + ", target " + frog.getAttackTarget() + ")");
        } else {
            List<EntityItem> items = this.world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(at).grow(6.0D));
            StringBuilder found = new StringBuilder();
            boolean right = false;
            for (EntityItem item : items) {
                ItemStack stack = item.getItem();
                found.append(stack.getCount()).append(' ').append(stack.getItem().getRegistryName()).append(", ");
                right |= magma ? stack.getItem() == net.minecraft.item.Item.getItemFromBlock(PortiumBlocks.WOODS_120.get("pearlescent_froglight"))
                        : stack.getItem() == Items.SLIME_BALL && stack.getCount() == 1;
                item.setDead();
            }
            if (!right || items.size() != 1) fail("a warm frog eating a small " + what + " dropped [" + found + "]");
            this.count.accept("1.19 frog ticks to eat a " + what, ticks);
        }
        frog.setDead();
        prey.setDead();
        return 1;
    }

    /** A frog in a 3x3 pit two blocks deep leaps out within 400 ticks. */
    private int longJump(BlockPos at) {
        floor(at, 5);
        for (BlockPos pos : BlockPos.getAllInBox(at.add(-5, 1, -5), at.add(5, 2, 5))) this.world.setBlockState(pos, Blocks.STONE.getDefaultState(), 2);
        for (BlockPos pos : BlockPos.getAllInBox(at.add(-1, 1, -1), at.add(1, 2, 1))) this.world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
        EntityFrog frog = spawn(new EntityFrog(this.world), at.up());
        setLongJumpCooldown(frog, 0);
        int ticks = 0;
        while (ticks < 400 && frog.posY < at.getY() + 3) {
            tick(frog);
            ticks++;
        }
        if (frog.posY < at.getY() + 3) fail("a frog didn't leap out of a 2-deep pit in 400 ticks (" + state(frog) + ")");
        else this.count.accept("1.19 frog ticks to leap out of a pit", ticks);
        frog.setDead();
        return 1;
    }

    /** A water pool with a stone rim: frogspawn goes on still water only, hatches into 2-5 tadpoles, and breaks without water. */
    private int frogspawn(BlockPos at) {
        int checks = 0;
        floor(at.down(), 3);
        floor(at, 3);
        for (BlockPos pos : BlockPos.getAllInBox(at.add(-1, 0, -1), at.add(1, 0, 1))) this.world.setBlockState(pos, Blocks.WATER.getDefaultState(), 2);
        BlockPos above = at.up();
        if (!PortiumBlocks.FROGSPAWN.canPlaceBlockAt(this.world, above)) fail("frogspawn can't be placed on still water");
        if (PortiumBlocks.FROGSPAWN.canPlaceBlockAt(this.world, at.add(3, 1, 0))) fail("frogspawn can be placed on stone");
        checks += 2;
        // Placed as the item places it: right-clicked at the water.
        this.player.setLocationAndAngles(at.getX() + 0.5D, at.getY() + 2.6D, at.getZ() + 0.5D, 0.0F, 90.0F);
        this.player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(PortiumBlocks.FROGSPAWN));
        this.player.getHeldItem(EnumHand.MAIN_HAND).getItem().onItemRightClick(this.world, this.player, EnumHand.MAIN_HAND);
        if (this.world.getBlockState(above).getBlock() != PortiumBlocks.FROGSPAWN) {
            fail("right-clicking water with frogspawn left " + this.world.getBlockState(above) + " above it");
            this.world.setBlockState(above, PortiumBlocks.FROGSPAWN.getDefaultState(), 3);
        }
        checks++;
        PortiumBlocks.FROGSPAWN.updateTick(this.world, above, this.world.getBlockState(above), this.world.rand);
        List<EntityTadpole> tadpoles = this.world.getEntitiesWithinAABB(EntityTadpole.class, new AxisAlignedBB(above).grow(2.0D));
        if (tadpoles.size() < 2 || tadpoles.size() > 5) fail("frogspawn hatched into " + tadpoles.size() + " tadpoles, not 2-5");
        if (this.world.getBlockState(above).getBlock() == PortiumBlocks.FROGSPAWN) fail("frogspawn is still there after hatching");
        this.count.accept("1.19 tadpoles hatched", tadpoles.size());
        for (EntityTadpole tadpole : tadpoles) tadpole.setDead();
        checks += 2;
        // Draining the water breaks it, with no drop.
        this.world.setBlockState(above, PortiumBlocks.FROGSPAWN.getDefaultState(), 3);
        this.world.setBlockState(at, Blocks.STONE.getDefaultState(), 3);
        if (this.world.getBlockState(above).getBlock() == PortiumBlocks.FROGSPAWN) fail("frogspawn stays on stone once its water is gone");
        List<EntityItem> drops = this.world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(above).grow(2.0D));
        if (!drops.isEmpty()) fail("broken frogspawn dropped " + drops.get(0).getItem());
        for (EntityItem drop : drops) drop.setDead();
        return checks + 2;
    }

    /** A tadpole: slime balls bring it on, a water bucket scoops it up with its age, and at 24000 ticks it becomes a frog. */
    private int tadpole(BlockPos at) {
        int checks = 0;
        floor(at.down(), 3);
        floor(at, 3);
        for (BlockPos pos : BlockPos.getAllInBox(at.add(-2, 0, -2), at.add(2, 1, 2))) this.world.setBlockState(pos, Blocks.WATER.getDefaultState(), 2);
        EntityTadpole tadpole = spawn(new EntityTadpole(this.world), at);
        tadpole.setAge(4000);
        this.player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.SLIME_BALL, 4));
        tadpole.processInitialInteract(this.player, EnumHand.MAIN_HAND);
        // A tenth of the 1000 seconds left: 100 seconds, 2000 ticks.
        if (tadpole.getAge() != 6000) fail("a fed tadpole is " + tadpole.getAge() + " ticks old, not 6000");
        if (this.player.getHeldItem(EnumHand.MAIN_HAND).getCount() != 3) fail("feeding a tadpole didn't take a slime ball");
        checks += 2;
        if (PortiumItems.TADPOLE_BUCKET != null) {
            this.player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
            tadpole.processInitialInteract(this.player, EnumHand.MAIN_HAND);
            ItemStack bucket = this.player.getHeldItem(EnumHand.MAIN_HAND);
            if (bucket.getItem() != PortiumItems.TADPOLE_BUCKET || !tadpole.isDead) {
                fail("a water bucket on a tadpole gave " + bucket + " (tadpole gone: " + tadpole.isDead + ")");
            } else if (bucket.getTagCompound() == null || bucket.getTagCompound().getInteger("Age") != 6000) {
                fail("a tadpole bucket keeps " + bucket.getTagCompound() + ", not Age 6000");
            }
            checks += 2;
        }
        EntityTadpole old = spawn(new EntityTadpole(this.world), at);
        old.setCustomNameTag("Polly");
        old.setAge(EntityTadpole.TICKS_TO_BE_FROG - 1);
        tick(old);
        List<EntityFrog> frogs = this.world.getEntitiesWithinAABB(EntityFrog.class, new AxisAlignedBB(at).grow(3.0D));
        if (!old.isDead || frogs.size() != 1) {
            fail("a tadpole 24000 ticks old didn't become a frog (tadpole gone " + old.isDead + ", frogs " + frogs.size() + ")");
        } else if (!"Polly".equals(frogs.get(0).getCustomNameTag())) {
            fail("a named tadpole grew into a frog named '" + frogs.get(0).getCustomNameTag() + "'");
        }
        for (EntityFrog frog : frogs) frog.setDead();
        return checks + 2;
    }

    /** Two frogs in love on a shore pair up within 600 ticks, and the pregnant one lays frogspawn on the water within 1200. */
    private int breed(BlockPos at) {
        floor(at.down(), 6);
        floor(at, 6);
        for (BlockPos pos : BlockPos.getAllInBox(at.add(2, 0, -3), at.add(5, 0, 3))) this.world.setBlockState(pos, Blocks.WATER.getDefaultState(), 2);
        EntityFrog a = spawn(new EntityFrog(this.world), at.add(-1, 1, 0));
        EntityFrog b = spawn(new EntityFrog(this.world), at.add(-1, 1, 1));
        setLongJumpCooldown(a, 100000);
        setLongJumpCooldown(b, 100000);
        a.setInLove(null);
        b.setInLove(null);
        int ticks = 0;
        while (ticks < 600 && !a.isPregnant() && !b.isPregnant()) {
            tick(a, b);
            ticks++;
        }
        if (!a.isPregnant() && !b.isPregnant()) {
            fail("two frogs in love didn't breed in 600 ticks (" + state(a) + "; " + state(b) + ")");
        } else {
            this.count.accept("1.19 frog ticks to breed", ticks);
            if (a.isInLove() || b.isInLove() || a.getGrowingAge() <= 0) fail("frogs that bred are still in love, or have no breeding cooldown");
            EntityFrog mother = a.isPregnant() ? a : b;
            int laid = 0;
            while (laid < 1200 && mother.isPregnant()) {
                tick(a, b);
                laid++;
            }
            int spawn = 0;
            for (BlockPos pos : BlockPos.getAllInBox(at.add(-6, 1, -6), at.add(6, 1, 6))) {
                if (this.world.getBlockState(pos).getBlock() == PortiumBlocks.FROGSPAWN) spawn++;
            }
            if (mother.isPregnant() || spawn != 1) fail("a pregnant frog laid " + spawn + " frogspawn in 1200 ticks (" + state(mother) + ")");
            else this.count.accept("1.19 frog ticks to lay frogspawn", laid);
        }
        BlockFrogspawn.setHatchDelay(3600, 12000);
        a.setDead();
        b.setDead();
        return 2;
    }

    private static String state(EntityFrog frog) {
        StringBuilder running = new StringBuilder();
        for (net.minecraft.entity.ai.EntityAITasks.EntityAITaskEntry entry : frog.tasks.taskEntries) {
            if (entry.using) running.append(entry.action.getClass().getSimpleName()).append(' ');
        }
        return "at " + frog.getPositionVector() + ", onGround " + frog.onGround + ", pose " + frog.getPose() + ", pregnant " + frog.isPregnant()
                + ", in love " + frog.isInLove() + ", path " + !frog.getNavigator().noPath() + ", running " + running;
    }
}
