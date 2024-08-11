package com.michaelsebero.portium.mods107.shim;

import net.minecraft.entity.Entity;

/** 1.7.10's entity fields and calls, on 1.12's. */
public final class EntityShims107 {

    // ---- Forge 1.7.10's extended entity properties ----

    private static final java.util.Map<net.minecraft.entity.Entity, java.util.LinkedHashMap<String, com.michaelsebero.portium.mods107.api.IExtendedEntityProperties>> EXTENDED =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /**
     * {@code entity.registerExtendedProperties(name, properties)}: kept on the entity under the name (or the name with
     * a number added if it's taken, as Forge did), told its entity, and saved and loaded with it from then on.
     */
    public static String registerExtendedProperties(net.minecraft.entity.Entity entity, String name,
                                                    com.michaelsebero.portium.mods107.api.IExtendedEntityProperties properties) {
        if (name == null) name = "";
        java.util.LinkedHashMap<String, com.michaelsebero.portium.mods107.api.IExtendedEntityProperties> own;
        synchronized (EXTENDED) {
            own = EXTENDED.computeIfAbsent(entity, key -> new java.util.LinkedHashMap<>());
        }
        String key = name;
        for (int i = 1; own.containsKey(key); i++) key = name + i;
        own.put(key, properties);
        properties.init(entity, entity.world);
        return key;
    }

    /** {@code entity.getExtendedProperties(name)}. */
    public static com.michaelsebero.portium.mods107.api.IExtendedEntityProperties getExtendedProperties(net.minecraft.entity.Entity entity, String name) {
        java.util.LinkedHashMap<String, com.michaelsebero.portium.mods107.api.IExtendedEntityProperties> own = EXTENDED.get(entity);
        return own == null ? null : own.get(name);
    }

    /** Forge 1.7.10 saved each into the entity's own data as the entity saved (MixinEntityExtended107). */
    public static void saveExtended(net.minecraft.entity.Entity entity, net.minecraft.nbt.NBTTagCompound compound) {
        java.util.LinkedHashMap<String, com.michaelsebero.portium.mods107.api.IExtendedEntityProperties> own = EXTENDED.get(entity);
        if (own == null) return;
        for (java.util.Map.Entry<String, com.michaelsebero.portium.mods107.api.IExtendedEntityProperties> each : own.entrySet()) {
            try {
                each.getValue().saveNBTData(compound);
            } catch (RuntimeException | LinkageError e) {
                com.michaelsebero.portium.Portium.LOGGER.error("Couldn't save the 1.7.10 entity data {} of {}", each.getKey(), entity, e);
            }
        }
    }

    /** And loaded each from it as the entity loaded. */
    public static void loadExtended(net.minecraft.entity.Entity entity, net.minecraft.nbt.NBTTagCompound compound) {
        java.util.LinkedHashMap<String, com.michaelsebero.portium.mods107.api.IExtendedEntityProperties> own = EXTENDED.get(entity);
        if (own == null) return;
        for (java.util.Map.Entry<String, com.michaelsebero.portium.mods107.api.IExtendedEntityProperties> each : own.entrySet()) {
            try {
                each.getValue().loadNBTData(compound);
            } catch (RuntimeException | LinkageError e) {
                com.michaelsebero.portium.Portium.LOGGER.error("Couldn't load the 1.7.10 entity data {} of {}", each.getKey(), entity, e);
            }
        }
    }

    // ---- Packets 1.12 makes differently ----

    /** 1.7.10's effect-removal packet named the effect instance; 1.12's names its potion. */
    public static net.minecraft.network.play.server.SPacketRemoveEntityEffect removeEffect(int id, net.minecraft.potion.PotionEffect effect) {
        return new net.minecraft.network.play.server.SPacketRemoveEntityEffect(id, effect.getPotion());
    }

    /** 1.7.10's {@code new S08PacketPlayerPosLook(x, y, z, yaw, pitch, onGround)}: an absolute move, teleport id 0. */
    public static net.minecraft.network.play.server.SPacketPlayerPosLook posLook(double x, double y, double z, float yaw, float pitch, boolean onGround) {
        return new net.minecraft.network.play.server.SPacketPlayerPosLook(x, y, z, yaw, pitch, java.util.Collections.emptySet(), 0);
    }

    /** 1.7.10's relative move-and-look packet: moves in 32nds of a block, 1.12's in 4096ths. */
    public static net.minecraft.network.play.server.SPacketEntity.S17PacketEntityLookMove lookMove(int id, byte dx, byte dy, byte dz, byte yaw, byte pitch) {
        return new net.minecraft.network.play.server.SPacketEntity.S17PacketEntityLookMove(id, dx * 128L, dy * 128L, dz * 128L, yaw, pitch, false);
    }


    /**
     * {@code entity.yOffset}: how far 1.7.10's position was over the entity's feet (the client's player's: 1.62, its
     * eyes). 1.12's positions are the feet, so 1.7.10's {@code posY - yOffset} is the feet with nothing (1.12's
     * {@code getYOffset()} is a riding offset, not this).
     */
    public static float yOffset(Entity entity) {
        return 0.0F;
    }

    /**
     * Forge 1.7.10's {@code player.getDefaultEyeHeight()}. The client's player was placed at its eyes and said 0.12; mods
     * find the eyes there as {@code posY + getEyeHeight() - getDefaultEyeHeight()} (Thaumcraft's thaumometer and wand ray
     * traces), and with 1.12's positions at the feet nothing is taken off: 0. The server's player ({@code EntityPlayerMP})
     * stood at its feet and said 1.62, as 1.12 does: its own default. Mods write it back into {@code player.eyeHeight}
     * on the server (Witchery's shapeshifting, at every login), and 1.12 traces the player's look from there, so 0.12
     * put the eyes at the feet: buckets poured into the player's own block.
     */
    public static float defaultEyeHeight(net.minecraft.entity.player.EntityPlayer player) {
        return player.world != null && player.world.isRemote ? 0.0F : player.getDefaultEyeHeight();
    }

    private EntityShims107() {}

    /** {@code new RangedAttribute(name, default, min, max)}. */
    public static net.minecraft.entity.ai.attributes.RangedAttribute rangedAttribute(String name, double value, double min, double max) {
        return new net.minecraft.entity.ai.attributes.RangedAttribute(null, name, value, min, max);
    }

    /** {@code arrow.canBePickedUp}: 0 no, 1 yes, 2 in creative. */
    public static int canBePickedUp(net.minecraft.entity.projectile.EntityArrow arrow) {
        return arrow.pickupStatus.ordinal();
    }

    /** {@code EntitySheep.fleeceColorTable}. */
    public static float[][] fleeceColors() {
        float[][] table = new float[16][];
        // As EntitySheep's own table (whose getter is the client's alone): white a pale grey, the rest their dye at 3/4.
        for (net.minecraft.item.EnumDyeColor colour : net.minecraft.item.EnumDyeColor.values()) {
            float[] rgb = colour.getColorComponentValues();
            table[colour.getMetadata()] = colour == net.minecraft.item.EnumDyeColor.WHITE ? new float[] {0.9019608F, 0.9019608F, 0.9019608F}
                    : new float[] {rgb[0] * 0.75F, rgb[1] * 0.75F, rgb[2] * 0.75F};
        }
        return table;
    }

    /** {@code spiderData.potionEffectId}. */
    public static int spiderEffect(net.minecraft.entity.monster.EntitySpider.GroupData data) {
        return data.effect == null ? 0 : net.minecraft.potion.Potion.getIdFromPotion(data.effect);
    }

    /** {@code tasks.taskEntries}: a copy (1.12's is a set). */
    public static java.util.List<net.minecraft.entity.ai.EntityAITasks.EntityAITaskEntry> taskEntries(net.minecraft.entity.ai.EntityAITasks tasks) {
        return new java.util.ArrayList<>(tasks.taskEntries);
    }

    /** {@code new EntityAINearestAttackableTarget(creature, class, chance, needsSight)}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static net.minecraft.entity.ai.EntityAINearestAttackableTarget nearestTarget(net.minecraft.entity.EntityCreature creature, Class type, int chance, boolean needsSight) {
        return new net.minecraft.entity.ai.EntityAINearestAttackableTarget(creature, type, chance, needsSight, false, null);
    }

    /** {@code new EntityArrow(world, shooter, power)}. */
    public static net.minecraft.entity.projectile.EntityArrow arrow(net.minecraft.world.World world, net.minecraft.entity.EntityLivingBase shooter, float power) {
        net.minecraft.entity.projectile.EntityTippedArrow arrow = new net.minecraft.entity.projectile.EntityTippedArrow(world, shooter);
        arrow.shoot(shooter, shooter.rotationPitch, shooter.rotationYaw, 0.0F, power * 1.5F, 1.0F);
        return arrow;
    }

    /** {@code new EntityArrow(world, shooter, target, speed, spread)}. */
    public static net.minecraft.entity.projectile.EntityArrow arrow(net.minecraft.world.World world, net.minecraft.entity.EntityLivingBase shooter, net.minecraft.entity.EntityLivingBase target, float speed, float spread) {
        net.minecraft.entity.projectile.EntityTippedArrow arrow = new net.minecraft.entity.projectile.EntityTippedArrow(world, shooter);
        double dx = target.posX - shooter.posX, dy = target.getEntityBoundingBox().minY + target.height / 3.0F - arrow.posY, dz = target.posZ - shooter.posZ;
        arrow.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.2D, dz, speed, spread);
        return arrow;
    }

    /** {@code event.entityPlayer} of 1.7.10's item use events (a living entity's in 1.12). */
    public static net.minecraft.entity.player.EntityPlayer usePlayer(net.minecraftforge.event.entity.living.LivingEntityUseItemEvent event) {
        return event.getEntityLiving() instanceof net.minecraft.entity.player.EntityPlayer ? (net.minecraft.entity.player.EntityPlayer) event.getEntityLiving() : null;
    }

    public static net.minecraftforge.event.entity.player.ArrowLooseEvent arrowLoose(net.minecraft.entity.player.EntityPlayer player, net.minecraft.item.ItemStack bow, int charge) {
        return new net.minecraftforge.event.entity.player.ArrowLooseEvent(player, bow, player.world, charge, true);
    }

    public static net.minecraftforge.event.entity.player.ArrowNockEvent arrowNock(net.minecraft.entity.player.EntityPlayer player, net.minecraft.item.ItemStack bow) {
        return new net.minecraftforge.event.entity.player.ArrowNockEvent(player, bow, net.minecraft.util.EnumHand.MAIN_HAND, player.world, true);
    }

    public static net.minecraftforge.event.entity.player.BonemealEvent bonemeal(net.minecraft.entity.player.EntityPlayer player, net.minecraft.world.World world, net.minecraft.block.Block block, int x, int y, int z) {
        net.minecraft.util.math.BlockPos pos = new net.minecraft.util.math.BlockPos(x, y, z);
        return new net.minecraftforge.event.entity.player.BonemealEvent(player, world, pos, world.getBlockState(pos), net.minecraft.util.EnumHand.MAIN_HAND, player.getHeldItemMainhand());
    }

    public static net.minecraftforge.event.entity.player.PlayerDestroyItemEvent destroyItem(net.minecraft.entity.player.EntityPlayer player, net.minecraft.item.ItemStack stack) {
        return new net.minecraftforge.event.entity.player.PlayerDestroyItemEvent(player, stack, net.minecraft.util.EnumHand.MAIN_HAND);
    }

    /** {@code new S25PacketBlockBreakAnim(entity, x, y, z, progress)}. */
    public static net.minecraft.network.play.server.SPacketBlockBreakAnim breakAnim(int entity, int x, int y, int z, int progress) {
        return new net.minecraft.network.play.server.SPacketBlockBreakAnim(entity, new net.minecraft.util.math.BlockPos(x, y, z), progress);
    }

    /** Values 1.12's entities don't have, kept for a 1.7.10 mod's code. */
    private static final java.util.Map<Entity, Object[]> EXTRA = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    private static Object[] extra(Entity entity) {
        return EXTRA.computeIfAbsent(entity, k -> new Object[]{0, 0, null});
    }

    /** {@code attackTime}. */
    public static int extraInt(Entity entity) {
        return (Integer) extra(entity)[0];
    }

    public static void setExtraInt(Entity entity, int value) {
        extra(entity)[0] = value;
    }

    /** 1.7.10's EntityLivingBase counted {@code attackTime} down each tick (mods only set it); kept values only. */
    public static void tickAttackTime(Entity entity) {
        Object[] kept = EXTRA.get(entity);
        if (kept != null && kept[0] instanceof Integer && (Integer) kept[0] > 0) kept[0] = (Integer) kept[0] - 1;
    }

    /** {@code fireResistance}. */
    public static int extraInt2(Entity entity) {
        return (Integer) extra(entity)[1];
    }

    public static void setExtraInt2(Entity entity, int value) {
        extra(entity)[1] = value;
    }

    /** {@code entityToAttack}: a mob's target, 1.12's attack target where it's a living one. */
    public static Entity target(Entity entity) {
        Object kept = extra(entity)[2];
        if (kept instanceof Entity) return (Entity) kept;
        return entity instanceof net.minecraft.entity.EntityLiving ? ((net.minecraft.entity.EntityLiving) entity).getAttackTarget() : null;
    }

    public static void setTarget(Entity entity, Entity target) {
        extra(entity)[2] = target;
        if (entity instanceof net.minecraft.entity.EntityLiving) {
            ((net.minecraft.entity.EntityLiving) entity).setAttackTarget(target instanceof net.minecraft.entity.EntityLivingBase ? (net.minecraft.entity.EntityLivingBase) target : null);
        }
    }

    public static void setCanBePickedUp(net.minecraft.entity.projectile.EntityArrow arrow, int value) {
        net.minecraft.entity.projectile.EntityArrow.PickupStatus[] all = net.minecraft.entity.projectile.EntityArrow.PickupStatus.values();
        arrow.pickupStatus = all[Math.max(0, Math.min(value, all.length - 1))];
    }

    /** {@code event.action}. */
    public static com.michaelsebero.portium.mods107.api.PlayerInteractAction interactAction(net.minecraftforge.event.entity.player.PlayerInteractEvent event) {
        if (event instanceof net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock) return com.michaelsebero.portium.mods107.api.PlayerInteractAction.RIGHT_CLICK_BLOCK;
        if (event instanceof net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock) return com.michaelsebero.portium.mods107.api.PlayerInteractAction.LEFT_CLICK_BLOCK;
        return com.michaelsebero.portium.mods107.api.PlayerInteractAction.RIGHT_CLICK_AIR;
    }

    /** {@code ForgeEventFactory.onPlayerInteract(player, action, x, y, z, face, world)}: 1.12's event of the action, posted. */
    public static net.minecraftforge.event.entity.player.PlayerInteractEvent playerInteract(net.minecraft.entity.player.EntityPlayer player, com.michaelsebero.portium.mods107.api.PlayerInteractAction action,
                                                                                          int x, int y, int z, int face, net.minecraft.world.World world) {
        net.minecraft.util.math.BlockPos pos = new net.minecraft.util.math.BlockPos(x, y, z);
        net.minecraft.util.EnumFacing side = face < 0 || face > 5 ? null : net.minecraft.util.EnumFacing.byIndex(face);
        net.minecraftforge.event.entity.player.PlayerInteractEvent event;
        if (action == com.michaelsebero.portium.mods107.api.PlayerInteractAction.LEFT_CLICK_BLOCK) {
            event = new net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock(player, pos, side, new net.minecraft.util.math.Vec3d(pos));
        } else if (action == com.michaelsebero.portium.mods107.api.PlayerInteractAction.RIGHT_CLICK_BLOCK) {
            event = new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player, net.minecraft.util.EnumHand.MAIN_HAND, pos, side, new net.minecraft.util.math.Vec3d(pos));
        } else {
            event = new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickEmpty(player, net.minecraft.util.EnumHand.MAIN_HAND);
        }
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event);
        return event;
    }

    /** {@code ((Entity) thing).isDead} of an entity, or of a particle (1.7.10's particles were entities; 1.12's aren't). */
    public static boolean deadEntityOrParticle(Object thing) {
        if (thing instanceof net.minecraft.entity.Entity) return ((net.minecraft.entity.Entity) thing).isDead;
        return thing == null || ClientShims107.particleDead(thing);
    }

    /** {@code ((Entity) thing).setDead()} on a 1.7.10 list that held effects too (they were entities): a particle expires. */
    public static void setDeadEntityOrParticle(Object thing) {
        if (thing instanceof net.minecraft.entity.Entity) ((net.minecraft.entity.Entity) thing).setDead();
        else if (thing != null) ClientShims107.setParticleDead(thing, true);
    }

    /** {@code entity.handleLavaMovement()}: whether it is in lava. */
    public static boolean inLava(net.minecraft.entity.Entity entity) {
        return entity.isInLava();
    }
}
