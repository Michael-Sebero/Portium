package com.michaelsebero.portium.mods116.shim;

import com.michaelsebero.portium.modern.mc.entity.EntityType;

import java.util.function.BiFunction;

/**
 * 1.16's entities on 1.12's: entity type building onto Portium's entity types (typed loosely for the glue, which
 * compiles against 1.16), and the position, motion and other getters 1.16 code calls, which read fields 1.12 lacks.
 */
public final class EntityShims116 {

    /** A builder of a 1.16 factory, which takes the type and the world. */
    @SuppressWarnings("rawtypes")
    public static Object builder(BiFunction factory, Object classification) {
        return EntityType.Builder.portium$create(factory, classification);
    }

    /**
     * The name of 1.16's pose for an entity (1.16's {@code Pose} is its own class here; the glue turns the name into
     * it): a player's from Portium's poses, else from 1.12's state.
     */
    public static String poseName(Object entity) {
        net.minecraft.entity.Entity on = (net.minecraft.entity.Entity) entity;
        if (on instanceof net.minecraft.entity.EntityLivingBase) {
            net.minecraft.entity.EntityLivingBase living = (net.minecraft.entity.EntityLivingBase) on;
            if (living.getHealth() <= 0.0F) return "DYING";
            if (living.isPlayerSleeping()) return "SLEEPING";
            if (living.isElytraFlying()) return "FALL_FLYING";
        }
        if (on instanceof net.minecraft.entity.player.EntityPlayer) {
            String pose = com.michaelsebero.portium.api.IPosedPlayer.of((net.minecraft.entity.player.EntityPlayer) on).portium$getPose().name();
            if ("SWIMMING".equals(pose) || "CROUCHING".equals(pose) || "STANDING".equals(pose)) return pose;
        }
        return on.isSneaking() ? "CROUCHING" : "STANDING";
    }

    private EntityShims116() {}

    /** 1.16's {@code type.spawn(world, stack, player, pos, reason, alignToSurface, invertY)} (its reason is 1.16's own enum). */
    @javax.annotation.Nullable
    public static net.minecraft.entity.Entity spawn(com.michaelsebero.portium.modern.mc.entity.EntityType<?> type, net.minecraft.world.WorldServer world,
            @javax.annotation.Nullable net.minecraft.item.ItemStack stack, @javax.annotation.Nullable net.minecraft.entity.player.EntityPlayer player,
            net.minecraft.util.math.BlockPos pos, Object reason, boolean alignToSurface, boolean invertY) {
        return type.spawn(world, stack, player, pos, reason, alignToSurface, invertY);
    }

    /** Forge 1.16's {@code getMinecart()} (IForgeAbstractMinecart): the cart itself. */
    public static net.minecraft.entity.item.EntityMinecart minecart(net.minecraft.entity.item.EntityMinecart cart) {
        return cart;
    }

    /** Forge 1.16's {@code getMaxSpeedWithRail()}: the rail's cap under the cart, within the cart's own. */
    public static double maxSpeedWithRail(net.minecraft.entity.item.EntityMinecart cart) {
        if (!cart.canUseRail()) return cart.getMaxCartSpeedOnRail();
        net.minecraft.util.math.BlockPos pos = new net.minecraft.util.math.BlockPos(net.minecraft.util.math.MathHelper.floor(cart.posX),
                net.minecraft.util.math.MathHelper.floor(cart.posY), net.minecraft.util.math.MathHelper.floor(cart.posZ));
        if (!net.minecraft.block.BlockRailBase.isRailBlock(cart.world, pos)) pos = pos.down();
        net.minecraft.block.state.IBlockState state = cart.world.getBlockState(pos);
        if (!(state.getBlock() instanceof net.minecraft.block.BlockRailBase)) return cart.getMaxCartSpeedOnRail();
        float rail = ((net.minecraft.block.BlockRailBase) state.getBlock()).getRailMaxSpeed(cart.world, cart, pos);
        return Math.min(rail, cart.getCurrentCartSpeedCapOnRail());
    }

    /** The name of a cart's kind (1.16's minecart type enum has 1.12's names). */
    public static String minecartTypeName(Object cart) {
        return ((net.minecraft.entity.item.EntityMinecart) cart).getType().name();
    }

    /** 1.16's {@code source.getWorld()} of a dispenser: 1.12's, which is the server world. */
    public static net.minecraft.world.WorldServer sourceWorld(net.minecraft.dispenser.IBlockSource source) {
        return (net.minecraft.world.WorldServer) source.getWorld();
    }

    /** 1.16's {@code getNoiseBiomeRaw(x, y, z)} (quarter-block biome cells): 1.12's biome at that column. */
    public static net.minecraft.world.biome.Biome noiseBiome(net.minecraft.world.World world, int x, int y, int z) {
        return world.getBiome(new net.minecraft.util.math.BlockPos(x << 2, y << 2, z << 2));
    }

    // ---- 1.16 entity members 1.12 lacks (Ars Nouveau's familiars, chimera, dummy) ----

    /** 1.16's {@code entityDropItem(item)}: one of it, dropped where the entity is. */
    @javax.annotation.Nullable
    public static net.minecraft.entity.item.EntityItem dropItem(net.minecraft.entity.Entity entity, Object item) {
        net.minecraft.item.Item made = com.michaelsebero.portium.modern.shim.ItemShims.asItem((com.michaelsebero.portium.modern.mc.util.IItemProvider) item);
        return made == null ? null : entity.entityDropItem(new net.minecraft.item.ItemStack(made), 0.0F);
    }

    /** 1.16's {@code isCrouching()}: in the crouching pose. */
    public static boolean isCrouching(net.minecraft.entity.Entity entity) {
        return "CROUCHING".equals(poseName(entity));
    }

    /** 1.16's {@code isVisuallySwimming()}: in the swimming pose (1.12's players swim by Portium's poses). */
    public static boolean isVisuallySwimming(net.minecraft.entity.Entity entity) {
        return "SWIMMING".equals(poseName(entity));
    }

    /** 1.16's {@code lookAt(anchor, target)}: turns the entity's eyes (or feet) toward the point. */
    public static void lookAt(net.minecraft.entity.Entity entity, Object anchor, net.minecraft.util.math.Vec3d target) {
        boolean eyes = anchor == null || "EYES".equals(anchor.toString());
        double dx = target.x - entity.posX;
        double dy = target.y - (eyes ? entity.posY + entity.getEyeHeight() : entity.posY);
        double dz = target.z - entity.posZ;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        entity.rotationPitch = net.minecraft.util.math.MathHelper.wrapDegrees((float) -(Math.atan2(dy, horizontal) * (180.0D / Math.PI)));
        entity.rotationYaw = net.minecraft.util.math.MathHelper.wrapDegrees((float) (Math.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F);
        entity.setRotationYawHead(entity.rotationYaw);
        entity.prevRotationPitch = entity.rotationPitch;
        entity.prevRotationYaw = entity.rotationYaw;
    }

    /** 1.16's {@code getSwimAnimation(partialTicks)}: 1.12's entities don't swim lying down. */
    public static float swimAnimation(net.minecraft.entity.EntityLivingBase entity, float partialTicks) {
        return "SWIMMING".equals(poseName(entity)) ? 1.0F : 0.0F;
    }

    /** 1.16's {@code clearActivePotions()}, which tells whether there were any. */
    public static boolean clearActivePotions(net.minecraft.entity.EntityLivingBase entity) {
        boolean had = !entity.getActivePotionEffects().isEmpty();
        entity.clearActivePotions();
        return had;
    }

    /** 1.16's {@code isSpinAttacking()} (a riptide trident's spin), which 1.12 lacks. */
    public static boolean isSpinAttacking(net.minecraft.entity.EntityLivingBase entity) {
        return false;
    }

    /** 1.16's {@code isDespawnPeaceful()}: whether a mob goes on peaceful (1.12 removes monsters by their own check). */
    public static boolean isDespawnPeaceful(net.minecraft.entity.EntityLiving mob) {
        return mob instanceof net.minecraft.entity.monster.IMob;
    }

    /** 1.16's {@code setChild(child)} on an ageable entity: its growing age, as a baby or not. */
    public static void setChild(net.minecraft.entity.EntityAgeable entity, boolean child) {
        entity.setGrowingAge(child ? -24000 : 0);
    }

    /** The size 1.16's {@code getSize(pose)} gives unless overridden: its type's, halved for a baby, small asleep. */
    public static float[] baseSize(net.minecraft.entity.Entity entity, Object pose) {
        com.michaelsebero.portium.modern.mc.entity.EntityType<?> type = com.michaelsebero.portium.mods116.ModernEntityTypes.typeOf(entity);
        if (com.michaelsebero.portium.modern.ModernEntityTypes.isStandIn(type)) type = null;
        float width = type != null ? type.portium$getWidth() : entity.width;
        float height = type != null ? type.portium$getHeight() : entity.height;
        if (pose != null && "SLEEPING".equals(pose.toString()) && entity instanceof net.minecraft.entity.EntityLivingBase) return new float[] {0.2F, 0.2F};
        if (entity instanceof net.minecraft.entity.EntityLivingBase && ((net.minecraft.entity.EntityLivingBase) entity).isChild()) {
            width *= 0.5F;
            height *= 0.5F;
        }
        return new float[] {width, height};
    }

    /**
     * 1.16's fireworks made by an entity or shot at an angle (crossbows; Create's dispensers, Ars's firework spell):
     * 1.12's rocket, from the same place, which has neither (it flies as 1.12's do).
     */
    public static net.minecraft.entity.item.EntityFireworkRocket firework(net.minecraft.world.World world, net.minecraft.entity.Entity shooter,
            double x, double y, double z, net.minecraft.item.ItemStack stack) {
        return new net.minecraft.entity.item.EntityFireworkRocket(world, x, y, z, stack);
    }

    public static net.minecraft.entity.item.EntityFireworkRocket firework(net.minecraft.world.World world, net.minecraft.item.ItemStack stack,
            double x, double y, double z, boolean angled) {
        return new net.minecraft.entity.item.EntityFireworkRocket(world, x, y, z, stack);
    }

    public static net.minecraft.entity.item.EntityFireworkRocket firework(net.minecraft.world.World world, net.minecraft.item.ItemStack stack,
            net.minecraft.entity.Entity shooter, double x, double y, double z, boolean angled) {
        return new net.minecraft.entity.item.EntityFireworkRocket(world, x, y, z, stack);
    }

    /** Forge 1.16's reach distance attribute: Forge 1.12's, as the glue can't name 1.12's classes. */
    public static Object reachDistance() {
        return net.minecraft.entity.player.EntityPlayer.REACH_DISTANCE;
    }

    /** Forge 1.16's swim speed attribute: Forge 1.12's. */
    public static Object swimSpeed() {
        return net.minecraft.entity.EntityLivingBase.SWIM_SPEED;
    }

    // 1.16 keeps an entity's position and motion as vectors; 1.12 as fields. Its getters read fields 1.12 lacks.

    public static net.minecraft.util.math.Vec3d positionVec(net.minecraft.entity.Entity entity) {
        return new net.minecraft.util.math.Vec3d(entity.posX, entity.posY, entity.posZ);
    }

    /** The block the entity is in (1.12's own getPosition is half a block higher). */
    public static net.minecraft.util.math.BlockPos blockPos(net.minecraft.entity.Entity entity) {
        return new net.minecraft.util.math.BlockPos(entity.posX, entity.posY, entity.posZ);
    }

    public static double posX(net.minecraft.entity.Entity entity) {
        return entity.posX;
    }

    public static double posY(net.minecraft.entity.Entity entity) {
        return entity.posY;
    }

    public static double posZ(net.minecraft.entity.Entity entity) {
        return entity.posZ;
    }

    public static double posYEye(net.minecraft.entity.Entity entity) {
        return entity.posY + entity.getEyeHeight();
    }

    public static double posYHeight(net.minecraft.entity.Entity entity, double scale) {
        return entity.posY + entity.height * scale;
    }

    public static net.minecraft.util.math.Vec3d motion(net.minecraft.entity.Entity entity) {
        return new net.minecraft.util.math.Vec3d(entity.motionX, entity.motionY, entity.motionZ);
    }

    public static void setMotion(net.minecraft.entity.Entity entity, net.minecraft.util.math.Vec3d motion) {
        setMotion(entity, motion.x, motion.y, motion.z);
    }

    public static void setMotion(net.minecraft.entity.Entity entity, double x, double y, double z) {
        entity.motionX = x;
        entity.motionY = y;
        entity.motionZ = z;
    }

    public static void setRawPosition(net.minecraft.entity.Entity entity, double x, double y, double z) {
        entity.posX = x;
        entity.posY = y;
        entity.posZ = z;
    }

    public static void move(net.minecraft.entity.Entity entity, net.minecraft.entity.MoverType type, net.minecraft.util.math.Vec3d by) {
        entity.move(type, by.x, by.y, by.z);
    }

    public static boolean isSneaking(net.minecraft.entity.Entity entity) {
        return entity.isSneaking();
    }

    /** 1.16's isSuppressingBounce and isSteppingCarefully: sneaking, in 1.12's terms. */
    public static boolean sneakingCarefully(net.minecraft.entity.Entity entity) {
        return entity.isSneaking();
    }

    public static boolean isOnGround(net.minecraft.entity.Entity entity) {
        return entity.onGround;
    }

    public static void setOnGround(net.minecraft.entity.Entity entity, boolean onGround) {
        entity.onGround = onGround;
    }

    /** Whether the entity's eyes are in water (or lava). */
    public static boolean eyesIn(net.minecraft.entity.Entity entity, boolean lava) {
        return entity.isInsideOfMaterial(lava ? net.minecraft.block.material.Material.LAVA : net.minecraft.block.material.Material.WATER);
    }

    /** 1.16's {@code projectile.getShooter()}: a 1.16 mod's projectile's own, or 1.12's projectiles' shooters. */
    @javax.annotation.Nullable
    public static net.minecraft.entity.Entity projectileOwner(net.minecraft.entity.Entity projectile) {
        if (projectile instanceof net.minecraft.entity.projectile.EntityArrow) return ((net.minecraft.entity.projectile.EntityArrow) projectile).shootingEntity;
        if (projectile instanceof net.minecraft.entity.projectile.EntityThrowable) return ((net.minecraft.entity.projectile.EntityThrowable) projectile).getThrower();
        if (projectile instanceof net.minecraft.entity.projectile.EntityFireball) return ((net.minecraft.entity.projectile.EntityFireball) projectile).shootingEntity;
        if (projectile instanceof net.minecraft.entity.projectile.EntityLlamaSpit) return ((net.minecraft.entity.projectile.EntityLlamaSpit) projectile).owner;
        java.lang.reflect.Method own = ownMethod(projectile.getClass(), "func_234616_v_", 0);
        try {
            return own == null ? null : (net.minecraft.entity.Entity) own.invoke(projectile);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    /** 1.16's {@code projectile.setShooter(entity)}. */
    public static void setProjectileOwner(net.minecraft.entity.Entity projectile, @javax.annotation.Nullable net.minecraft.entity.Entity owner) {
        if (projectile instanceof net.minecraft.entity.projectile.EntityArrow) {
            ((net.minecraft.entity.projectile.EntityArrow) projectile).shootingEntity = owner;
            return;
        }
        if (projectile instanceof net.minecraft.entity.projectile.EntityFireball && owner instanceof net.minecraft.entity.EntityLivingBase) {
            ((net.minecraft.entity.projectile.EntityFireball) projectile).shootingEntity = (net.minecraft.entity.EntityLivingBase) owner;
            return;
        }
        java.lang.reflect.Method own = ownMethod(projectile.getClass(), "func_212361_a", 1);
        try {
            if (own != null) own.invoke(projectile, owner);
        } catch (ReflectiveOperationException e) {
            // A projectile without a shooter to set.
        }
    }

    @javax.annotation.Nullable
    private static java.lang.reflect.Method ownMethod(Class<?> type, String name, int parameters) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            for (java.lang.reflect.Method method : c.getDeclaredMethods()) {
                if (method.getName().equals(name) && method.getParameterCount() == parameters) {
                    method.setAccessible(true);
                    return method;
                }
            }
        }
        return null;
    }

    public static net.minecraft.network.datasync.DataSerializer<?> serializerOPTIONAL_UUID() {
        return com.michaelsebero.portium.network.ModernSerializers116.OPTIONAL_UUID;
    }

    public static net.minecraft.network.datasync.DataSerializer<?> serializerOPTIONAL_BLOCK_POS() {
        return com.michaelsebero.portium.network.ModernSerializers116.OPTIONAL_BLOCK_POS;
    }

    public static net.minecraft.network.datasync.DataSerializer<?> serializerOPTIONAL_BLOCK_STATE() {
        return com.michaelsebero.portium.network.ModernSerializers116.OPTIONAL_BLOCK_STATE;
    }

    public static net.minecraft.network.datasync.DataSerializer<?> serializerOPTIONAL_TEXT() {
        return com.michaelsebero.portium.network.ModernSerializers116.OPTIONAL_TEXT;
    }

    /** 1.13's {@code isInWaterOrBubbleColumn}: in water (a bubble column is water to 1.12). */
    public static boolean inWaterOrBubbleColumn(net.minecraft.entity.Entity entity) {
        return entity.isInWater();
    }

    /** 1.15's {@code getPositionUnderneath}: the block just below the entity's feet. */
    public static net.minecraft.util.math.BlockPos positionUnderneath(net.minecraft.entity.Entity entity) {
        return new net.minecraft.util.math.BlockPos(entity.posX, entity.getEntityBoundingBox().minY - 0.5000001D, entity.posZ);
    }

    private static java.lang.reflect.Method setSize;

    /** 1.12's protected {@code Entity.setSize}, by its name in dev or production. */
    private static java.lang.reflect.Method sizeSetter() {
        if (setSize == null) {
            setSize = net.minecraftforge.fml.common.ObfuscationReflectionHelper.findMethod(net.minecraft.entity.Entity.class, "func_70105_a", void.class,
                    float.class, float.class);
        }
        return setSize;
    }

    /** 1.16's {@code Entity(type, world)}: the size its type gives (1.12's constructor has no type; it's dropped). */
    public static void typeSize(net.minecraft.entity.Entity entity, Object type) {
        if (!(type instanceof com.michaelsebero.portium.modern.mc.entity.EntityType)) return;
        com.michaelsebero.portium.modern.mc.entity.EntityType<?> modern = (com.michaelsebero.portium.modern.mc.entity.EntityType<?>) type;
        float width = modern.portium$getWidth();
        float height = modern.portium$getHeight();
        if (width == entity.width && height == entity.height) return;
        try {
            sizeSetter().invoke(entity, width, height);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // Left at 1.12's default size.
        }
    }

    /** 1.14's {@code recalculateSize}: the size its 1.16 {@code getSize(pose)} gives, if it has one. */
    public static void recalculateSize(net.minecraft.entity.Entity entity) {
        try {
            java.lang.reflect.Method pose = null;
            java.lang.reflect.Method size = null;
            for (Class<?> c = entity.getClass(); c != null && (pose == null || size == null); c = c.getSuperclass()) {
                for (java.lang.reflect.Method method : c.getDeclaredMethods()) {
                    if (size == null && "func_213305_a".equals(method.getName()) && method.getParameterCount() == 1) size = method;
                }
            }
            if (size == null) return;
            size.setAccessible(true);
            Class<?> poses = size.getParameterTypes()[0];
            Object standing = poses.isEnum() ? Enum.valueOf((Class) poses, poseName(entity)) : null;
            Object made = size.invoke(entity, standing);
            if (made == null) return;
            float width = made.getClass().getField("field_220315_a").getFloat(made);
            float height = made.getClass().getField("field_220316_b").getFloat(made);
            sizeSetter().invoke(entity, width, height);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // Left at the size it has.
        }
    }

    public static boolean withinHome(net.minecraft.entity.EntityLiving mob, net.minecraft.util.math.BlockPos pos) {
        return !(mob instanceof net.minecraft.entity.EntityCreature) || ((net.minecraft.entity.EntityCreature) mob).isWithinHomeDistanceFromPosition(pos);
    }

    public static void setHome(net.minecraft.entity.EntityLiving mob, net.minecraft.util.math.BlockPos pos, int distance) {
        if (mob instanceof net.minecraft.entity.EntityCreature) ((net.minecraft.entity.EntityCreature) mob).setHomePosAndDistance(pos, distance);
    }

    public static net.minecraft.util.math.BlockPos home(net.minecraft.entity.EntityLiving mob) {
        return mob instanceof net.minecraft.entity.EntityCreature ? ((net.minecraft.entity.EntityCreature) mob).getHomePosition() : net.minecraft.util.math.BlockPos.ORIGIN;
    }

    public static float homeDistanceOf(net.minecraft.entity.EntityLiving mob) {
        return mob instanceof net.minecraft.entity.EntityCreature ? ((net.minecraft.entity.EntityCreature) mob).getMaximumHomeDistance() : -1.0F;
    }

    public static boolean hasHome(net.minecraft.entity.EntityLiving mob) {
        return mob instanceof net.minecraft.entity.EntityCreature && ((net.minecraft.entity.EntityCreature) mob).hasHome();
    }

    public static boolean wet(net.minecraft.entity.Entity entity) {
        return entity.isWet();
    }

    public static void setSitting(net.minecraft.entity.passive.EntityTameable tameable, boolean sitting) {
        tameable.setSitting(sitting);
    }

    public static boolean shouldBeDead(net.minecraft.entity.EntityLivingBase entity) {
        return entity.getHealth() <= 0.0F;
    }

    /** 1.16's limb animation from how far the entity moved (with its height change, if asked). */
    public static void updateLimbs(net.minecraft.entity.EntityLivingBase self, net.minecraft.entity.EntityLivingBase entity, boolean withY) {
        entity.prevLimbSwingAmount = entity.limbSwingAmount;
        double dx = entity.posX - entity.prevPosX;
        double dy = withY ? entity.posY - entity.prevPosY : 0.0D;
        double dz = entity.posZ - entity.prevPosZ;
        float speed = net.minecraft.util.math.MathHelper.sqrt(dx * dx + dy * dy + dz * dz) * 4.0F;
        if (speed > 1.0F) speed = 1.0F;
        entity.limbSwingAmount += (speed - entity.limbSwingAmount) * 0.4F;
        entity.limbSwing += entity.limbSwingAmount;
    }

    public static double randomX(net.minecraft.entity.Entity entity, double scale) {
        return entity.posX + entity.width * (2.0D * entity.world.rand.nextDouble() - 1.0D) * scale;
    }

    public static double randomZ(net.minecraft.entity.Entity entity, double scale) {
        return entity.posZ + entity.width * (2.0D * entity.world.rand.nextDouble() - 1.0D) * scale;
    }

    public static double randomY(net.minecraft.entity.Entity entity) {
        return entity.posY + entity.height * entity.world.rand.nextDouble();
    }

    public static net.minecraft.entity.EnumCreatureAttribute creatureAttributeUNDEFINED() {
        return net.minecraft.entity.EnumCreatureAttribute.UNDEFINED;
    }

    public static net.minecraft.entity.EnumCreatureAttribute creatureAttributeUNDEAD() {
        return net.minecraft.entity.EnumCreatureAttribute.UNDEAD;
    }

    public static net.minecraft.entity.EnumCreatureAttribute creatureAttributeARTHROPOD() {
        return net.minecraft.entity.EnumCreatureAttribute.ARTHROPOD;
    }

    public static net.minecraft.entity.EnumCreatureAttribute creatureAttributeILLAGER() {
        return net.minecraft.entity.EnumCreatureAttribute.ILLAGER;
    }

    /** 1.13's water creatures (impaling hurts them): 1.12 has no such kind; a named one if a mod added it, else none. */
    public static net.minecraft.entity.EnumCreatureAttribute creatureAttributeWATER() {
        for (net.minecraft.entity.EnumCreatureAttribute kind : net.minecraft.entity.EnumCreatureAttribute.values()) {
            if (kind.name().equals("WATER")) return kind;
        }
        return net.minecraft.entity.EnumCreatureAttribute.UNDEFINED;
    }

    /** 1.16's {@code entityType.isContained(tag)}: by the tag's name, in the data packs' entity type tags. */
    public static boolean typeInTag(com.michaelsebero.portium.modern.mc.entity.EntityType<?> type, Object tag) {
        try {
            net.minecraft.util.ResourceLocation name = (net.minecraft.util.ResourceLocation) tag.getClass().getMethod("func_230234_a_").invoke(tag);
            net.minecraft.util.ResourceLocation id = type.getRegistryName();
            return id != null && TagShims116.contains("entity_types", name, type);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    /** 1.16's {@code new Path(points, target, reached)}: 1.12's path over the points (it keeps where it ends itself). */
    public static net.minecraft.pathfinding.Path makePath(java.util.List<net.minecraft.pathfinding.PathPoint> points, net.minecraft.util.math.BlockPos target,
                                                          boolean reached) {
        return new net.minecraft.pathfinding.Path(points.toArray(new net.minecraft.pathfinding.PathPoint[0]));
    }

    /** 1.16's {@code path.getTarget()}: where the path ends. */
    public static net.minecraft.util.math.BlockPos pathTarget(net.minecraft.pathfinding.Path path) {
        net.minecraft.pathfinding.PathPoint end = path.getFinalPathPoint();
        return end == null ? net.minecraft.util.math.BlockPos.ORIGIN : new net.minecraft.util.math.BlockPos(end.x, end.y, end.z);
    }

    // 1.16's path methods onto 1.12's path.

    @javax.annotation.Nullable
    public static net.minecraft.pathfinding.PathPoint pathCurrent(net.minecraft.pathfinding.Path path) {
        int index = path.getCurrentPathIndex();
        return index >= 0 && index < path.getCurrentPathLength() ? path.getPathPointFromIndex(index) : null;
    }

    @javax.annotation.Nullable
    public static net.minecraft.pathfinding.PathPoint pathPrevious(net.minecraft.pathfinding.Path path) {
        int index = path.getCurrentPathIndex();
        return index > 0 && index <= path.getCurrentPathLength() ? path.getPathPointFromIndex(index - 1) : null;
    }

    public static boolean pathNotStarted(net.minecraft.pathfinding.Path path) {
        return path.getCurrentPathIndex() <= 0;
    }

    public static net.minecraft.util.math.BlockPos pathPos(net.minecraft.pathfinding.Path path, int index) {
        net.minecraft.pathfinding.PathPoint point = path.getPathPointFromIndex(index);
        return new net.minecraft.util.math.BlockPos(point.x, point.y, point.z);
    }

    public static void pathSetLength(net.minecraft.pathfinding.Path path, int length) {
        path.setCurrentPathLength(length);
    }

    /** 1.16's {@code reachesTarget}: 1.12's paths end where they can; taken as reaching it. */
    public static boolean pathReaches(net.minecraft.pathfinding.Path path) {
        return true;
    }

    public static float pathDistance(net.minecraft.pathfinding.Path path) {
        return 0.0F;
    }

    /** 1.16's {@code vector.isWithinDistanceOf(position, distance)}. */
    public static boolean withinDistance(net.minecraft.util.math.Vec3d vector, Object position, double distance) {
        double x;
        double y;
        double z;
        if (position instanceof net.minecraft.util.math.Vec3d) {
            net.minecraft.util.math.Vec3d other = (net.minecraft.util.math.Vec3d) position;
            x = other.x;
            y = other.y;
            z = other.z;
        } else if (position instanceof net.minecraft.dispenser.IPosition) {
            net.minecraft.dispenser.IPosition other = (net.minecraft.dispenser.IPosition) position;
            x = other.getX();
            y = other.getY();
            z = other.getZ();
        } else {
            return false;
        }
        return vector.squareDistanceTo(x, y, z) < distance * distance;
    }

    public static boolean preventDespawn(net.minecraft.entity.EntityLiving mob) {
        return false;
    }

    @javax.annotation.Nullable
    private static java.lang.reflect.Field stuckNode;

    private static java.lang.reflect.Field stuckNodeField() {
        if (stuckNode == null) stuckNode = net.minecraftforge.fml.common.ObfuscationReflectionHelper.findField(net.minecraft.pathfinding.PathNavigate.class, "field_188557_k");
        return stuckNode;
    }

    public static net.minecraft.util.math.Vec3i stuckNode(net.minecraft.pathfinding.PathNavigate navigator) {
        try {
            net.minecraft.util.math.Vec3d node = (net.minecraft.util.math.Vec3d) stuckNodeField().get(navigator);
            return new net.minecraft.util.math.Vec3i(node.x, node.y, node.z);
        } catch (IllegalAccessException | RuntimeException e) {
            return net.minecraft.util.math.Vec3i.NULL_VECTOR;
        }
    }

    public static void setStuckNode(net.minecraft.pathfinding.PathNavigate navigator, net.minecraft.util.math.Vec3i node) {
        try {
            stuckNodeField().set(navigator, new net.minecraft.util.math.Vec3d(node.getX(), node.getY(), node.getZ()));
        } catch (IllegalAccessException | RuntimeException e) {
            // Left as it was.
        }
    }

    public static int maxAir(net.minecraft.entity.Entity entity) {
        return 300;
    }

    public static float homeDistance(net.minecraft.entity.EntityCreature creature) {
        return creature.getMaximumHomeDistance();
    }

    public static void setHomeDistance(net.minecraft.entity.EntityCreature creature, float distance) {
        creature.setHomePosAndDistance(creature.getHomePosition(), (int) distance);
    }

    // 1.16's attribute access, onto 1.12's.

    public static double attributeValue(net.minecraft.entity.EntityLivingBase entity, net.minecraft.entity.ai.attributes.IAttribute attribute) {
        net.minecraft.entity.ai.attributes.IAttributeInstance instance = entity.getEntityAttribute(attribute);
        return instance != null ? instance.getAttributeValue() : attribute.getDefaultValue();
    }

    public static double attributeBase(net.minecraft.entity.EntityLivingBase entity, net.minecraft.entity.ai.attributes.IAttribute attribute) {
        net.minecraft.entity.ai.attributes.IAttributeInstance instance = entity.getEntityAttribute(attribute);
        return instance != null ? instance.getBaseValue() : attribute.getDefaultValue();
    }

    /** 1.16's {@code attributeInstance.getModifiers()}: 1.12's, as a set. */
    public static java.util.Set<net.minecraft.entity.ai.attributes.AttributeModifier> modifierSet(net.minecraft.entity.ai.attributes.IAttributeInstance instance) {
        return new java.util.LinkedHashSet<>(instance.getModifiers());
    }

    /** 1.16's {@code attributeMap.getWatchedInstances()}: the attributes synced to clients. */
    public static java.util.Collection<net.minecraft.entity.ai.attributes.IAttributeInstance> watchedInstances(
            net.minecraft.entity.ai.attributes.AbstractAttributeMap map) {
        if (map instanceof net.minecraft.entity.ai.attributes.AttributeMap) {
            return ((net.minecraft.entity.ai.attributes.AttributeMap) map).getWatchedAttributes();
        }
        return map.getAllAttributes();
    }

    public static net.minecraft.entity.ai.attributes.AbstractAttributeMap attributeMap(net.minecraft.entity.EntityLivingBase entity) {
        return entity.getAttributeMap();
    }

    /** 1.16's {@code applyNonPersistentModifier}/{@code applyPersistentModifier}: 1.12's, replacing one with the same id. */
    public static void applyModifier(net.minecraft.entity.ai.attributes.IAttributeInstance instance, net.minecraft.entity.ai.attributes.AttributeModifier modifier) {
        if (instance.getModifier(modifier.getID()) != null) instance.removeModifier(modifier.getID());
        instance.applyModifier(modifier);
    }

    public static boolean removeModifier(net.minecraft.entity.ai.attributes.IAttributeInstance instance, java.util.UUID id) {
        boolean had = instance.getModifier(id) != null;
        instance.removeModifier(id);
        return had;
    }

    /** 1.16's {@code createInstanceIfAbsent}-style lookup: 1.12's instance, registered if missing. */
    public static net.minecraft.entity.ai.attributes.IAttributeInstance attributeInstance(net.minecraft.entity.ai.attributes.AbstractAttributeMap map,
                                                                                       net.minecraft.entity.ai.attributes.IAttribute attribute) {
        net.minecraft.entity.ai.attributes.IAttributeInstance instance = map.getAttributeInstance(attribute);
        return instance != null ? instance : map.registerAttribute(attribute);
    }

    public static double mapValue(net.minecraft.entity.ai.attributes.AbstractAttributeMap map, net.minecraft.entity.ai.attributes.IAttribute attribute) {
        net.minecraft.entity.ai.attributes.IAttributeInstance instance = map.getAttributeInstance(attribute);
        return instance != null ? instance.getAttributeValue() : attribute.getDefaultValue();
    }

    public static boolean mapHas(net.minecraft.entity.ai.attributes.AbstractAttributeMap map, net.minecraft.entity.ai.attributes.IAttribute attribute) {
        return map.getAttributeInstance(attribute) != null;
    }

    private static final java.util.Map<net.minecraft.entity.ai.EntityAIBase, java.util.EnumSet<?>> GOAL_FLAGS =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /**
     * 1.14's {@code goal.setMutexFlags(flags)}: 1.12's mutex bits, MOVE 1, LOOK 2, JUMP 4 (1.12's swimming); TARGET
     * goals run in 1.12's separate target task list, where a target task holds bit 1 as 1.12's do.
     */
    public static void setGoalFlags(net.minecraft.entity.ai.EntityAIBase goal, java.util.EnumSet<?> flags) {
        GOAL_FLAGS.put(goal, flags.clone());
        int bits = 0;
        for (Object flag : flags) {
            switch (((Enum<?>) flag).name()) {
                case "MOVE":
                case "TARGET":
                    bits |= 1;
                    break;
                case "LOOK":
                    bits |= 2;
                    break;
                case "JUMP":
                    bits |= 4;
                    break;
                default:
                    break;
            }
        }
        goal.setMutexBits(bits);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static java.util.EnumSet goalFlags(net.minecraft.entity.ai.EntityAIBase goal) {
        java.util.EnumSet<?> flags = GOAL_FLAGS.get(goal);
        return flags != null ? flags.clone() : null;
    }

    /** 1.14's {@code isPreemptible}: 1.12's {@code isInterruptible}. */
    public static boolean goalPreemptible(net.minecraft.entity.ai.EntityAIBase goal) {
        return goal.isInterruptible();
    }

    public static boolean isGlowing(net.minecraft.entity.Entity entity) {
        return entity.isGlowing();
    }

    public static float width(net.minecraft.entity.Entity entity) {
        return entity.width;
    }

    public static float height(net.minecraft.entity.Entity entity) {
        return entity.height;
    }

    /** 1.16's static {@code horizontalMag}: a vector's squared length across. */
    public static double horizontalMag(net.minecraft.util.math.Vec3d vector) {
        return vector.x * vector.x + vector.z * vector.z;
    }

    public static double distanceSq(net.minecraft.entity.Entity entity, net.minecraft.util.math.Vec3d to) {
        return entity.getDistanceSq(to.x, to.y, to.z);
    }

    /** 1.16's onLivingFall: 1.12's fall; 1.16 reports whether the fall hurt, which 1.12 doesn't tell. */
    public static boolean onLivingFall(net.minecraft.entity.Entity entity, float distance, float damageMultiplier) {
        entity.fall(distance, damageMultiplier);
        return false;
    }

    public static boolean attemptTeleport(net.minecraft.entity.EntityLivingBase entity, double x, double y, double z, boolean particles) {
        return entity.attemptTeleport(x, y, z);
    }

    /** 1.16's sendBreakAnimation: the item in that hand breaking, shown. */
    public static void sendBreakAnimation(net.minecraft.entity.EntityLivingBase entity, net.minecraft.util.EnumHand hand) {
        entity.renderBrokenItemStack(entity.getHeldItem(hand));
    }

    /** 1.12's AI flags (no AI, left-handed); 1.16 adds 4, aggressive. */
    @javax.annotation.Nullable
    private static net.minecraft.network.datasync.DataParameter<Byte> aiFlags;

    @SuppressWarnings("unchecked")
    private static net.minecraft.network.datasync.DataParameter<Byte> aiFlags() {
        if (aiFlags == null) {
            aiFlags = (net.minecraft.network.datasync.DataParameter<Byte>) net.minecraftforge.fml.common.ObfuscationReflectionHelper
                    .getPrivateValue(net.minecraft.entity.EntityLiving.class, null, "field_184654_a");
        }
        return aiFlags;
    }

    /** 1.16's {@code MobEntity.setAggroed(aggressive)}. */
    public static void setAggroed(net.minecraft.entity.EntityLiving entity, boolean aggressive) {
        byte flags = entity.getDataManager().get(aiFlags());
        entity.getDataManager().set(aiFlags(), (byte) (aggressive ? flags | 4 : flags & ~4));
    }

    /** 1.16's {@code MobEntity.isAggressive()}. */
    public static boolean isAggressive(net.minecraft.entity.EntityLiving entity) {
        return (entity.getDataManager().get(aiFlags()) & 4) != 0;
    }

    /** Forge 1.16's {@code IForgeBlockState.getAiPathNodeType(world, pos)}: 1.12 Forge's, on the block. */
    @javax.annotation.Nullable
    public static net.minecraft.pathfinding.PathNodeType pathNodeType(net.minecraft.block.state.IBlockState state, net.minecraft.world.IBlockAccess world,
            net.minecraft.util.math.BlockPos pos) {
        return state.getBlock().getAiPathNodeType(state, world, pos);
    }

    @javax.annotation.Nullable
    public static net.minecraft.pathfinding.PathNodeType pathNodeType(net.minecraft.block.state.IBlockState state, net.minecraft.world.IBlockAccess world,
            net.minecraft.util.math.BlockPos pos, @javax.annotation.Nullable net.minecraft.entity.EntityLiving entity) {
        return state.getBlock().getAiPathNodeType(state, world, pos);
    }

    /** 1.16's {@code entity.setMotionMultiplier(state, multiplier)}: 1.12 slows an entity only as cobwebs do. */
    public static void setMotionMultiplier(net.minecraft.entity.Entity entity, Object state, net.minecraft.util.math.Vec3d multiplier) {
        if (multiplier.x < 1.0D || multiplier.y < 1.0D || multiplier.z < 1.0D) entity.setInWeb();
    }

    /** 1.16's {@code attributeMap.reapplyModifiers(modifiers)}: keyed by attribute; 1.12's map takes them by name. */
    public static void reapplyModifiers(net.minecraft.entity.ai.attributes.AbstractAttributeMap map,
            com.google.common.collect.Multimap<?, net.minecraft.entity.ai.attributes.AttributeModifier> modifiers) {
        map.applyAttributeModifiers(byName(modifiers));
    }

    public static void removeModifiers(net.minecraft.entity.ai.attributes.AbstractAttributeMap map,
            com.google.common.collect.Multimap<?, net.minecraft.entity.ai.attributes.AttributeModifier> modifiers) {
        map.removeAttributeModifiers(byName(modifiers));
    }

    private static com.google.common.collect.Multimap<String, net.minecraft.entity.ai.attributes.AttributeModifier> byName(
            com.google.common.collect.Multimap<?, net.minecraft.entity.ai.attributes.AttributeModifier> modifiers) {
        com.google.common.collect.Multimap<String, net.minecraft.entity.ai.attributes.AttributeModifier> named = com.google.common.collect.HashMultimap.create();
        for (java.util.Map.Entry<?, net.minecraft.entity.ai.attributes.AttributeModifier> entry : modifiers.entries()) {
            Object key = entry.getKey();
            String name = key instanceof net.minecraft.entity.ai.attributes.IAttribute ? ((net.minecraft.entity.ai.attributes.IAttribute) key).getName() : String.valueOf(key);
            named.put(name, entry.getValue());
        }
        return named;
    }

    /** An entity type's width (for 1.16's size object, built by the glue). */
    public static float typeWidth(Object type) {
        return type instanceof com.michaelsebero.portium.modern.mc.entity.EntityType ? ((com.michaelsebero.portium.modern.mc.entity.EntityType<?>) type).portium$getWidth() : 0.6F;
    }

    public static float typeHeight(Object type) {
        return type instanceof com.michaelsebero.portium.modern.mc.entity.EntityType ? ((com.michaelsebero.portium.modern.mc.entity.EntityType<?>) type).portium$getHeight() : 1.8F;
    }

    /** 1.16's {@code entity.recenterBoundingBox()} ({@code func_233575_bb_}): the position from the bounding box. */
    public static void recenter(net.minecraft.entity.Entity entity) {
        entity.resetPositionToBB();
    }

    /** 1.16's {@code UseHoeEvent.getContext()}, from 1.12's event: the hoe used on the top of the block, in the main hand. */
    public static com.michaelsebero.portium.modern.mc.item.ItemUseContext hoeContext(net.minecraftforge.event.entity.player.UseHoeEvent event) {
        net.minecraft.util.math.BlockPos pos = event.getPos();
        return new com.michaelsebero.portium.modern.mc.item.ItemUseContext(event.getWorld(), event.getEntityPlayer(), net.minecraft.util.EnumHand.MAIN_HAND,
                event.getCurrent(), new com.michaelsebero.portium.modern.mc.util.math.BlockRayTraceResult(
                        new net.minecraft.util.math.Vec3d(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D), net.minecraft.util.EnumFacing.UP, pos, false));
    }

    /** 1.16's {@code new AttributeModifierManager(template)}: 1.12's attribute map with the template's attributes and bases. */
    public static net.minecraft.entity.ai.attributes.AbstractAttributeMap attributeMap(com.michaelsebero.portium.modern.mc.entity.ai.attributes.AttributeModifierMap template) {
        net.minecraft.entity.ai.attributes.AttributeMap map = new net.minecraft.entity.ai.attributes.AttributeMap();
        for (java.util.Map.Entry<net.minecraft.entity.ai.attributes.IAttribute, Double> entry : template.portium$bases().entrySet()) {
            map.registerAttribute(entry.getKey()).setBaseValue(entry.getValue());
        }
        return map;
    }

    /**
     * 1.16's fluid height at an entity, as its updateFluidHeight measures it: over the blocks the entity's box is in,
     * each fluid block's surface (a full block with the same fluid above) less the box's bottom, the highest; 0 if none.
     */
    public static double fluidHeight(net.minecraft.entity.Entity entity, boolean lava) {
        net.minecraft.block.material.Material wanted = lava ? net.minecraft.block.material.Material.LAVA : net.minecraft.block.material.Material.WATER;
        net.minecraft.util.math.AxisAlignedBB box = entity.getEntityBoundingBox().shrink(0.001D);
        net.minecraft.world.World world = entity.world;
        double height = 0.0D;
        net.minecraft.util.math.BlockPos.PooledMutableBlockPos pos = net.minecraft.util.math.BlockPos.PooledMutableBlockPos.retain();
        try {
            for (int x = net.minecraft.util.math.MathHelper.floor(box.minX); x < net.minecraft.util.math.MathHelper.ceil(box.maxX); x++) {
                for (int y = net.minecraft.util.math.MathHelper.floor(box.minY); y < net.minecraft.util.math.MathHelper.ceil(box.maxY); y++) {
                    for (int z = net.minecraft.util.math.MathHelper.floor(box.minZ); z < net.minecraft.util.math.MathHelper.ceil(box.maxZ); z++) {
                        pos.setPos(x, y, z);
                        net.minecraft.block.state.IBlockState state = world.getBlockState(pos);
                        if (state.getMaterial() != wanted) continue;
                        double surface;
                        if (world.getBlockState(pos.up()).getMaterial() == wanted) {
                            surface = y + 1.0D;
                        } else if (state.getBlock() instanceof net.minecraft.block.BlockLiquid) {
                            surface = y + 1.0D - net.minecraft.block.BlockLiquid.getLiquidHeightPercent(state.getValue(net.minecraft.block.BlockLiquid.LEVEL));
                        } else {
                            surface = y + 1.0D;
                        }
                        if (surface >= box.minY) height = Math.max(height, surface - box.minY);
                    }
                }
            }
        } finally {
            pos.release();
        }
        return height;
    }

    /** 1.16's {@code Entity.getBlockState()}: the block at the entity's feet. */
    public static net.minecraft.block.state.IBlockState feetBlockState(net.minecraft.entity.Entity entity) {
        return entity.world.getBlockState(new net.minecraft.util.math.BlockPos(entity));
    }

    /** 1.16's {@code getViewXRot(partialTicks)}: the pitch between the last tick's and this one's. */
    public static float viewPitch(net.minecraft.entity.Entity entity, float partialTicks) {
        return partialTicks == 1.0F ? entity.rotationPitch : entity.prevRotationPitch + partialTicks * (entity.rotationPitch - entity.prevRotationPitch);
    }

    /** 1.16's {@code getViewYRot(partialTicks)}: the yaw between the last tick's and this one's. */
    public static float viewYaw(net.minecraft.entity.Entity entity, float partialTicks) {
        return partialTicks == 1.0F ? entity.rotationYaw : entity.prevRotationYaw + partialTicks * (entity.rotationYaw - entity.prevRotationYaw);
    }

    /** 1.16's item entity thrower, a UUID: 1.12 keeps a player's name (or Portium's UUID text). */
    @javax.annotation.Nullable
    public static java.util.UUID itemThrower(net.minecraft.entity.item.EntityItem item) {
        return playerId(item.getThrower(), item.world);
    }

    public static void setItemThrower(net.minecraft.entity.item.EntityItem item, @javax.annotation.Nullable java.util.UUID id) {
        item.setThrower(playerName(id, item.world));
    }

    /** 1.16's item entity owner (who may pick it up), a UUID: 1.12 keeps a player's name. */
    @javax.annotation.Nullable
    public static java.util.UUID itemOwner(net.minecraft.entity.item.EntityItem item) {
        return playerId(item.getOwner(), item.world);
    }

    public static void setItemOwner(net.minecraft.entity.item.EntityItem item, @javax.annotation.Nullable java.util.UUID id) {
        item.setOwner(playerName(id, item.world));
    }

    @javax.annotation.Nullable
    private static java.util.UUID playerId(@javax.annotation.Nullable String name, net.minecraft.world.World world) {
        if (name == null || name.isEmpty()) return null;
        try {
            return java.util.UUID.fromString(name);
        } catch (IllegalArgumentException notId) {
            net.minecraft.entity.player.EntityPlayer player = world.getPlayerEntityByName(name);
            if (player != null) return player.getUniqueID();
            return net.minecraft.entity.player.EntityPlayer.getOfflineUUID(name);
        }
    }

    @javax.annotation.Nullable
    private static String playerName(@javax.annotation.Nullable java.util.UUID id, net.minecraft.world.World world) {
        if (id == null) return null;
        net.minecraft.entity.player.EntityPlayer player = world.getPlayerEntityByUUID(id);
        return player != null ? player.getName() : id.toString();
    }

    /** 1.16's {@code updateInWaterStateAndDoFluidPushing()}: 1.12's water handling; in water or lava. */
    public static boolean updateFluids(net.minecraft.entity.Entity entity) {
        boolean water = entity.handleWaterMovement();
        return water || entity.isInLava();
    }

    /** A mod entity's own {@code findAmmo} (func_213356_f), by class. */
    private static final ClassValue<java.lang.reflect.Method> OWN_FIND_AMMO = new ClassValue<java.lang.reflect.Method>() {
        @Override
        protected java.lang.reflect.Method computeValue(Class<?> type) {
            for (Class<?> at = type; at != null && !at.getName().startsWith("net.minecraft."); at = at.getSuperclass()) {
                try {
                    java.lang.reflect.Method own = at.getDeclaredMethod("func_213356_f", net.minecraft.item.ItemStack.class);
                    own.setAccessible(true);
                    return own;
                } catch (NoSuchMethodException e) {
                    // Not here.
                }
            }
            return null;
        }
    };

    /**
     * 1.16's {@code living.findAmmo(weapon)}: a mod's own, or 1.16's: an arrow held in either hand, else for a monster
     * a plain arrow (MonsterEntity), for a player one from the inventory, for anything else none.
     */
    public static net.minecraft.item.ItemStack findAmmo(net.minecraft.entity.EntityLivingBase living, net.minecraft.item.ItemStack weapon) {
        java.lang.reflect.Method own = OWN_FIND_AMMO.get(living.getClass());
        if (own != null) {
            try {
                return (net.minecraft.item.ItemStack) own.invoke(living, weapon);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("findAmmo of " + living, e);
            }
        }
        for (net.minecraft.util.EnumHand hand : new net.minecraft.util.EnumHand[] {net.minecraft.util.EnumHand.OFF_HAND, net.minecraft.util.EnumHand.MAIN_HAND}) {
            net.minecraft.item.ItemStack held = living.getHeldItem(hand);
            if (held.getItem() instanceof net.minecraft.item.ItemArrow) return held;
        }
        if (living instanceof net.minecraft.entity.player.EntityPlayer) {
            net.minecraft.entity.player.EntityPlayer player = (net.minecraft.entity.player.EntityPlayer) living;
            for (int slot = 0; slot < player.inventory.getSizeInventory(); slot++) {
                net.minecraft.item.ItemStack stack = player.inventory.getStackInSlot(slot);
                if (stack.getItem() instanceof net.minecraft.item.ItemArrow) return stack;
            }
            return player.capabilities.isCreativeMode ? new net.minecraft.item.ItemStack(net.minecraft.init.Items.ARROW) : net.minecraft.item.ItemStack.EMPTY;
        }
        if (living instanceof net.minecraft.entity.monster.IMob) return new net.minecraft.item.ItemStack(net.minecraft.init.Items.ARROW);
        return net.minecraft.item.ItemStack.EMPTY;
    }
}
