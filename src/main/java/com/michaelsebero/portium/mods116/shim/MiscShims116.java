package com.michaelsebero.portium.mods116.shim;

import net.minecraft.item.EnumAction;
import net.minecraft.util.EnumActionResult;

/** 1.16 enum constants and helpers 1.12's versions of those enums lack, given their nearest 1.12 equivalents. */
public final class MiscShims116 {

    /** 1.16's CONSUME: an action that worked without the swing; 1.12 knows success. */
    public static net.minecraft.block.material.MapColor dyeMapColor(net.minecraft.item.EnumDyeColor color) {
        return net.minecraft.block.material.MapColor.getBlockColor(color);
    }

    public static int dyeFireworkColor(net.minecraft.item.EnumDyeColor color) {
        return net.minecraft.item.ItemDye.DYE_COLORS[color.getDyeDamage()];
    }

    public static int dyeTextColor(net.minecraft.item.EnumDyeColor color) {
        return com.michaelsebero.portium.util.SideSafe.dyeColor(color);
    }

    /** The name 1.12's inventory wants, for 1.16's that has none. */
    public static String inventoryName(int size) {
        return "container.inventory";
    }

    public static boolean notCustom(int size) {
        return false;
    }

    public static Throwable pauseDevMode(Throwable error) {
        return error;
    }

    public static double spawnX(net.minecraftforge.event.entity.living.LivingSpawnEvent event) {
        return event.getX();
    }

    public static double spawnY(net.minecraftforge.event.entity.living.LivingSpawnEvent event) {
        return event.getY();
    }

    public static double spawnZ(net.minecraftforge.event.entity.living.LivingSpawnEvent event) {
        return event.getZ();
    }

    public static EnumActionResult consume() {
        return EnumActionResult.SUCCESS;
    }

    /** 1.16's {@code sidedSuccess}: SUCCESS on the client, CONSUME on the server, both success here. */
    public static EnumActionResult sidedSuccess(boolean client) {
        return EnumActionResult.SUCCESS;
    }

    public static boolean isSuccessOrConsume(EnumActionResult result) {
        return result == EnumActionResult.SUCCESS;
    }

    public static boolean isSuccess(EnumActionResult result) {
        return result == EnumActionResult.SUCCESS;
    }

    /** 1.16's trident hold: drawn back like a bow. */
    public static EnumAction spear() {
        return EnumAction.BOW;
    }

    /** 1.16's crossbow hold, nearest to a bow's. */
    public static EnumAction crossbow() {
        return EnumAction.BOW;
    }

    /**
     * 1.16's attribute modifier operation (ADDITION, MULTIPLY_BASE, MULTIPLY_TOTAL, an enum 1.12 lacks) as 1.12's
     * operation number, which counts them in the same order.
     */
    public static int operation(Object operation) {
        return ((Enum<?>) operation).ordinal();
    }

    /** No format arguments, for 1.16's {@code new TranslationTextComponent(key)}: 1.12's takes them as varargs. */
    public static Object[] noArgs(String key) {
        return new Object[0];
    }

    /** 1.16's {@code potion.setItem(stack)}, which 1.16 has on its item projectiles (1.12's potion is its own). */
    public static void setPotionItem(net.minecraft.entity.projectile.EntityPotion potion, net.minecraft.item.ItemStack stack) {
        potion.setItem(stack);
    }

    /** 1.16's {@code server.execute(task)}: 1.12 schedules it. */
    public static void execute(net.minecraft.server.MinecraftServer server, Runnable task) {
        server.addScheduledTask(task);
    }

    /** 1.16's {@code minecraft.execute(task)}. */
    public static void executeClient(net.minecraft.client.Minecraft minecraft, Runnable task) {
        ((net.minecraft.util.IThreadListener) (Object) minecraft).addScheduledTask(task);
    }

    /** 1.16's hover event value: text for 1.12's (which only shows text). */
    public static net.minecraft.util.text.ITextComponent hoverValue(Object value) {
        return value instanceof net.minecraft.util.text.ITextComponent ? (net.minecraft.util.text.ITextComponent) value
                : new net.minecraft.util.text.TextComponentString(String.valueOf(value));
    }

    /**
     * 1.16's {@code shoot} on 1.12 entities that 1.16 makes projectiles (fireworks): 1.12's own aim for its
     * projectiles, else 1.16's.
     */
    public static void shoot(net.minecraft.entity.Entity entity, double x, double y, double z, float velocity, float inaccuracy) {
        if (entity instanceof net.minecraft.entity.IProjectile) {
            ((net.minecraft.entity.IProjectile) entity).shoot(x, y, z, velocity, inaccuracy);
            return;
        }
        java.util.Random random = entity.world == null ? new java.util.Random() : entity.world.rand;
        net.minecraft.util.math.Vec3d motion = new net.minecraft.util.math.Vec3d(x, y, z).normalize()
                .add(random.nextGaussian() * 0.0075D * inaccuracy, random.nextGaussian() * 0.0075D * inaccuracy, random.nextGaussian() * 0.0075D * inaccuracy)
                .scale(velocity);
        entity.motionX = motion.x;
        entity.motionY = motion.y;
        entity.motionZ = motion.z;
        float horizontal = net.minecraft.util.math.MathHelper.sqrt(motion.x * motion.x + motion.z * motion.z);
        entity.rotationYaw = (float) (net.minecraft.util.math.MathHelper.atan2(motion.x, motion.z) * (180D / Math.PI));
        entity.rotationPitch = (float) (net.minecraft.util.math.MathHelper.atan2(motion.y, horizontal) * (180D / Math.PI));
        entity.prevRotationYaw = entity.rotationYaw;
        entity.prevRotationPitch = entity.rotationPitch;
    }

    /** Forge 1.16's largest shaped recipe pattern, which mods raise (Create's mechanical crafting goes to 9 by 9). */
    private static volatile int craftingWidth = 3;
    private static volatile int craftingHeight = 3;

    /** Forge 1.16's {@code ShapedRecipe.setCraftingSize}: raises the largest pattern 1.16 recipes may have. */
    public static synchronized void setCraftingSize(int width, int height) {
        if (craftingWidth < width) craftingWidth = width;
        if (craftingHeight < height) craftingHeight = height;
    }

    public static int craftingWidth() {
        return craftingWidth;
    }

    public static int craftingHeight() {
        return craftingHeight;
    }

    /** 1.13's {@code map.add(value)}: under the next free number. */
    @SuppressWarnings("unchecked")
    public static void addIdentity(net.minecraft.util.ObjectIntIdentityMap map, Object value) {
        map.put(value, map.size());
    }

    /** 1.16's {@code profiler.incrementCounter(name)}: 1.12's profiler keeps no counters. */
    public static void incrementCounter(net.minecraft.profiler.Profiler profiler, String name) {}

    /** 1.16's goal selector profiler, given as a supplier: 1.12's selector takes the profiler itself. */
    public static net.minecraft.profiler.Profiler suppliedProfiler(java.util.function.Supplier<?> profiler) {
        Object value = profiler == null ? null : profiler.get();
        return value instanceof net.minecraft.profiler.Profiler ? (net.minecraft.profiler.Profiler) value : new net.minecraft.profiler.Profiler();
    }

    /** No parent attribute: 1.16's attributes have none, 1.12's constructor takes one. */
    public static net.minecraft.entity.ai.attributes.IAttribute noParent(String name) {
        return null;
    }

    /** {@code new AxisAlignedBB(from, to)}: 1.12 has that constructor on clients only. */
    public static net.minecraft.util.math.AxisAlignedBB box(net.minecraft.util.math.Vec3d from, net.minecraft.util.math.Vec3d to) {
        return new net.minecraft.util.math.AxisAlignedBB(from.x, from.y, from.z, to.x, to.y, to.z);
    }

    /** 1.16's {@code server.getCommandManager().handleCommand(source, command)}: Portium's dispatcher runs it. */
    public static int handleCommand(Object commandManager, com.michaelsebero.portium.command.CommandSource source, String command) {
        return com.michaelsebero.portium.command.PortiumCommands.execute(source, command);
    }

    /** 1.16's {@code new Tessellator()}: 1.12's takes the buffer size 1.16's default is. */
    public static net.minecraft.client.renderer.Tessellator tessellator() {
        return new net.minecraft.client.renderer.Tessellator(2097152);
    }

    /** Forge 1.16's {@code event.getPlayer()}: Forge 1.12's {@code getEntityPlayer()}. */
    public static net.minecraft.entity.player.EntityPlayer eventPlayer(net.minecraftforge.event.entity.player.PlayerEvent event) {
        return event.getEntityPlayer();
    }

    public static net.minecraft.entity.player.EntityPlayer tooltipPlayer(net.minecraftforge.event.entity.player.ItemTooltipEvent event) {
        return event.getEntityPlayer();
    }

    private MiscShims116() {}

    // Forge 1.16's IForge* interfaces give each object to itself ({@code block.getBlock()}); 1.12's classes don't.

    public static net.minecraft.block.Block self(net.minecraft.block.Block block) {
        return block;
    }

    public static net.minecraft.block.state.IBlockState self(net.minecraft.block.state.IBlockState state) {
        return state;
    }

    public static net.minecraft.item.Item self(net.minecraft.item.Item item) {
        return item;
    }

    public static net.minecraft.item.ItemStack self(net.minecraft.item.ItemStack stack) {
        return stack;
    }

    public static net.minecraft.tileentity.TileEntity self(net.minecraft.tileentity.TileEntity tileEntity) {
        return tileEntity;
    }

    public static net.minecraft.entity.Entity self(net.minecraft.entity.Entity entity) {
        return entity;
    }

    /** Forge 1.16's {@code BlockSnapshot.create(dimension, world, pos)}: Forge 1.12's snapshot of the world's block. */
    public static net.minecraftforge.common.util.BlockSnapshot blockSnapshot(Object dimension, net.minecraft.world.World world,
                                                                              net.minecraft.util.math.BlockPos pos) {
        return net.minecraftforge.common.util.BlockSnapshot.getBlockSnapshot(world, pos);
    }

    /** As {@link #blockSnapshot(Object, net.minecraft.world.World, net.minecraft.util.math.BlockPos)}, with its update flags. */
    public static net.minecraftforge.common.util.BlockSnapshot blockSnapshot(Object dimension, net.minecraft.world.World world,
                                                                              net.minecraft.util.math.BlockPos pos, int flag) {
        return net.minecraftforge.common.util.BlockSnapshot.getBlockSnapshot(world, pos, flag);
    }

    /** A 1.12 attribute modifier's operation number (for 1.16's {@code getOperation()}, made an enum by the glue). */
    public static int operationOf(Object modifier) {
        return ((net.minecraft.entity.ai.attributes.AttributeModifier) modifier).getOperation();
    }

    public static boolean isBadEffect(Object potion) {
        return ((net.minecraft.potion.Potion) potion).isBadEffect();
    }

    public static boolean isBeneficialEffect(Object potion) {
        return com.michaelsebero.portium.util.SideSafe.beneficial((net.minecraft.potion.Potion) potion);
    }

    /**
     * 1.16's {@code Attribute.getDescriptionId()}: 1.16 mods' attributes are named by it already; 1.12's own (named
     * {@code generic.maxHealth}) have 1.12's lang keys under {@code attribute.name.}.
     */
    public static String attributeDescription(net.minecraft.entity.ai.attributes.IAttribute attribute) {
        String name = attribute.getName();
        return name.startsWith("attribute.") ? name : "attribute.name." + name;
    }

    /** 1.16's {@code attribute.setShouldWatch(watch)}: 1.12's base attributes have it; others are left as they are. */
    public static net.minecraft.entity.ai.attributes.IAttribute setShouldWatch(net.minecraft.entity.ai.attributes.IAttribute attribute, boolean watch) {
        if (attribute instanceof net.minecraft.entity.ai.attributes.BaseAttribute) ((net.minecraft.entity.ai.attributes.BaseAttribute) attribute).setShouldWatch(watch);
        return attribute;
    }

    private static final java.util.Map<Object, net.minecraft.util.ResourceLocation> ATTRIBUTE_NAMES =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** 1.16's {@code attribute.setRegistryName(name)}: 1.12's attributes aren't registry entries, so the name is kept here. */
    public static Object setAttributeName(Object attribute, net.minecraft.util.ResourceLocation name) {
        ATTRIBUTE_NAMES.put(attribute, name);
        return attribute;
    }

    public static Object setAttributeName(Object attribute, String name) {
        return setAttributeName(attribute, name.indexOf(':') >= 0 ? new net.minecraft.util.ResourceLocation(name)
                : new net.minecraft.util.ResourceLocation(net.minecraftforge.fml.common.Loader.instance().activeModContainer() == null ? "minecraft"
                        : net.minecraftforge.fml.common.Loader.instance().activeModContainer().getModId(), name));
    }

    public static Object setAttributeName(Object attribute, String namespace, String path) {
        return setAttributeName(attribute, new net.minecraft.util.ResourceLocation(namespace, path));
    }

    /** 1.16's {@code attribute.getRegistryName()}: the name given, else 1.12's attribute name (as {@code minecraft:}). */
    public static net.minecraft.util.ResourceLocation attributeName(Object attribute) {
        net.minecraft.util.ResourceLocation name = ATTRIBUTE_NAMES.get(attribute);
        if (name != null || !(attribute instanceof net.minecraft.entity.ai.attributes.IAttribute)) return name;
        String own = ((net.minecraft.entity.ai.attributes.IAttribute) attribute).getName();
        String modern = VANILLA_ATTRIBUTES.inverse().get(own);
        try {
            return new net.minecraft.util.ResourceLocation(modern != null ? modern : own.toLowerCase(java.util.Locale.ROOT));
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** 1.16's ids of the game's attributes, to 1.12's names. */
    private static final com.google.common.collect.BiMap<String, String> VANILLA_ATTRIBUTES = com.google.common.collect.HashBiMap.create();

    static {
        String[] pairs = {"generic.max_health", "generic.maxHealth", "generic.follow_range", "generic.followRange", "generic.knockback_resistance",
                "generic.knockbackResistance", "generic.movement_speed", "generic.movementSpeed", "generic.flying_speed", "generic.flyingSpeed",
                "generic.attack_damage", "generic.attackDamage", "generic.attack_speed", "generic.attackSpeed", "generic.armor", "generic.armor",
                "generic.armor_toughness", "generic.armorToughness", "generic.luck", "generic.luck", "horse.jump_strength", "horse.jumpStrength",
                "zombie.spawn_reinforcements", "zombie.spawnReinforcements"};
        for (int i = 0; i < pairs.length; i += 2) VANILLA_ATTRIBUTES.put("minecraft:" + pairs[i], pairs[i + 1]);
    }

    /** The attribute with a 1.16 id: a 1.16 mod's (as it named it), else the game's. */
    @javax.annotation.Nullable
    public static Object attributeById(net.minecraft.util.ResourceLocation id) {
        if (id == null) return null;
        synchronized (ATTRIBUTE_NAMES) {
            for (java.util.Map.Entry<Object, net.minecraft.util.ResourceLocation> entry : ATTRIBUTE_NAMES.entrySet()) {
                if (id.equals(entry.getValue()) && entry.getKey() instanceof net.minecraft.entity.ai.attributes.IAttribute) {
                    return (net.minecraft.entity.ai.attributes.IAttribute) entry.getKey();
                }
            }
        }
        String legacy = VANILLA_ATTRIBUTES.get(id.toString());
        if (legacy == null) return null;
        for (net.minecraft.entity.ai.attributes.IAttribute attribute : new net.minecraft.entity.ai.attributes.IAttribute[] {
                net.minecraft.entity.SharedMonsterAttributes.MAX_HEALTH, net.minecraft.entity.SharedMonsterAttributes.FOLLOW_RANGE,
                net.minecraft.entity.SharedMonsterAttributes.KNOCKBACK_RESISTANCE, net.minecraft.entity.SharedMonsterAttributes.MOVEMENT_SPEED,
                net.minecraft.entity.SharedMonsterAttributes.FLYING_SPEED, net.minecraft.entity.SharedMonsterAttributes.ATTACK_DAMAGE,
                net.minecraft.entity.SharedMonsterAttributes.ATTACK_SPEED, net.minecraft.entity.SharedMonsterAttributes.ARMOR,
                net.minecraft.entity.SharedMonsterAttributes.ARMOR_TOUGHNESS, net.minecraft.entity.SharedMonsterAttributes.LUCK}) {
            if (attribute.getName().equals(legacy)) return attribute;
        }
        return null;
    }

    /** Every attribute with a 1.16 id: the game's and those 1.16 mods named. */
    public static java.util.Map<net.minecraft.util.ResourceLocation, Object> attributesById() {
        java.util.Map<net.minecraft.util.ResourceLocation, Object> all = new java.util.LinkedHashMap<>();
        for (String id : VANILLA_ATTRIBUTES.keySet()) {
            net.minecraft.util.ResourceLocation key = new net.minecraft.util.ResourceLocation(id);
            Object attribute = attributeById(key);
            if (attribute != null) all.put(key, attribute);
        }
        synchronized (ATTRIBUTE_NAMES) {
            for (java.util.Map.Entry<Object, net.minecraft.util.ResourceLocation> entry : ATTRIBUTE_NAMES.entrySet()) all.put(entry.getValue(), entry.getKey());
        }
        return all;
    }

    /** 1.16's {@code profiler.endStartSection(name)}. */
    public static void endStartSection(net.minecraft.profiler.Profiler profiler, String name) {
        profiler.endStartSection(name);
    }

    /** 1.16's {@code profiler.endStartSection(() -> name)}. */
    public static void endStartSection(net.minecraft.profiler.Profiler profiler, java.util.function.Supplier<String> name) {
        profiler.endSection();
        profiler.func_194340_a(name);
    }

    /** 1.16's {@code DyeColor.byId(id)}: 1.12's by metadata (the same numbers). */
    public static net.minecraft.item.EnumDyeColor dyeById(int id) {
        return net.minecraft.item.EnumDyeColor.byMetadata(id);
    }

    /** 1.16's {@code DyeColor.byTranslationKey(key, fallback)}: by 1.16's name (light_gray is 1.12's silver). */
    public static net.minecraft.item.EnumDyeColor dyeByName(String name, net.minecraft.item.EnumDyeColor fallback) {
        for (net.minecraft.item.EnumDyeColor color : net.minecraft.item.EnumDyeColor.values()) {
            String modern = color == net.minecraft.item.EnumDyeColor.SILVER ? "light_gray" : color.getName();
            if (modern.equals(name)) return color;
        }
        return fallback;
    }

    /** Forge 1.16's {@code IForgeBlock.getBlock()}: the block itself. */
    public static net.minecraft.block.Block selfBlock(Object block) {
        return (net.minecraft.block.Block) block;
    }

    /** Forge 1.16's {@code IForgeItem.getItem()}: the item itself. */
    public static net.minecraft.item.Item selfItem(Object item) {
        return (net.minecraft.item.Item) item;
    }

    /** 1.16's {@code entity.entityDropItem(item, offsetY)}: one of the item, dropped at the entity. */
    @javax.annotation.Nullable
    public static net.minecraft.entity.item.EntityItem dropItem(net.minecraft.entity.Entity entity, com.michaelsebero.portium.modern.mc.util.IItemProvider item, int offsetY) {
        return entity.entityDropItem(new net.minecraft.item.ItemStack(item.asItem()), offsetY);
    }

    private static final long START = System.nanoTime();

    /** 1.16's {@code NativeUtil.getTime()}: seconds since the window opened, from GLFW (LWJGL 3), which 1.12 hasn't. */
    public static double nativeTime() {
        return (System.nanoTime() - START) / 1.0E9D;
    }

    /** 1.16's {@code arrow.rayTraceEntities(start, end)} ({@code func_213866_a}): the entity the arrow's path meets first, if any. */
    @javax.annotation.Nullable
    public static com.michaelsebero.portium.modern.mc.util.math.EntityRayTraceResult arrowEntityOnPath(net.minecraft.entity.projectile.EntityArrow arrow,
            net.minecraft.util.math.Vec3d start, net.minecraft.util.math.Vec3d end) {
        net.minecraft.entity.Entity found = ((com.michaelsebero.portium.mixin.accessor.EntityArrowAccessor) arrow).portium$findEntityOnPath(start, end);
        return found == null ? null : new com.michaelsebero.portium.modern.mc.util.math.EntityRayTraceResult(found);
    }

    /** 1.16's {@code horse.horseChest} ({@code field_110296_bG}): 1.12's horse chest, typed as the 1.12 inventory 1.16's {@code Inventory} is. */
    public static net.minecraft.inventory.InventoryBasic horseInventory(net.minecraft.entity.passive.AbstractHorse horse) {
        return ((com.michaelsebero.portium.mixin.accessor.AbstractHorseAccessor) horse).portium$getHorseChest();
    }

    /** Forge 1.16's {@code state.getHarvestLevel()}: the level of tool the block needs. */
    public static int harvestLevel(net.minecraft.block.state.IBlockState state) {
        return state.getBlock().getHarvestLevel(state);
    }

    /** 1.16's {@code KeyBinding.func_193626_b(name)}: a supplier of the key's name as a text component (1.12's gives text). */
    public static java.util.function.Supplier<Object> keyDisplay(String name) {
        return () -> new net.minecraft.util.text.TextComponentString(net.minecraft.client.settings.KeyBinding.getDisplayString(name).get());
    }

    /** Forge 1.16's {@code state.getExpDrop(world, pos, fortune, silkTouch)}: 1.12's block asks with the fortune level. */
    public static int expDrop(net.minecraft.block.state.IBlockState state, net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos, int fortune, int silkTouch) {
        return state.getBlock().getExpDrop(state, world, pos, fortune);
    }

    /** 1.16's {@code JSONUtils.getItem(element, key)}: the item named, by 1.13's names too. */
    public static net.minecraft.item.Item jsonItem(com.google.gson.JsonElement element, String key) {
        if (!element.isJsonPrimitive()) throw new com.google.gson.JsonSyntaxException("Expected " + key + " to be an item, was " + element);
        String name = element.getAsString();
        Object found = com.michaelsebero.portium.modern.mc.util.registry.IRegistry.ITEM.getNullable(new net.minecraft.util.ResourceLocation(name));
        if (!(found instanceof net.minecraft.item.Item)) throw new com.google.gson.JsonSyntaxException("Expected " + key + " to be an item, was unknown string '" + name + "'");
        return (net.minecraft.item.Item) found;
    }

    public static net.minecraft.item.Item jsonItem(com.google.gson.JsonObject object, String key) {
        if (!object.has(key)) throw new com.google.gson.JsonSyntaxException("Missing " + key + ", expected to find an item");
        return jsonItem(object.get(key), key);
    }

    /** 1.16's {@code CriteriaTriggers.register(trigger)}: the trigger itself, registered unless one of that id already is. */
    public static net.minecraft.advancements.ICriterionTrigger<?> registerTrigger(net.minecraft.advancements.ICriterionTrigger<?> trigger) {
        net.minecraft.advancements.ICriterionTrigger<?> existing = net.minecraft.advancements.CriteriaTriggers.get(trigger.getId());
        // Portium's own is the one advancements listen to; 1.16's, a class of its own, stays unregistered (its triggers do nothing).
        return existing != null ? trigger : net.minecraft.advancements.CriteriaTriggers.register(trigger);
    }

    /** 1.16's {@code new Inventory(stacks...)}: a plain inventory holding them. */
    public static net.minecraft.inventory.InventoryBasic inventoryOf(net.minecraft.item.ItemStack[] stacks) {
        net.minecraft.inventory.InventoryBasic inventory = new net.minecraft.inventory.InventoryBasic("container.inventory", false, stacks.length);
        for (int i = 0; i < stacks.length; i++) inventory.setInventorySlotContents(i, stacks[i]);
        return inventory;
    }

    /** 1.16's chest menu of a type, window id, inventories and rows, as 1.12's. */
    public static net.minecraft.inventory.ContainerChest chestMenu(Object type, int windowId, net.minecraft.entity.player.InventoryPlayer player,
                                                                   net.minecraft.inventory.IInventory chest, int rows) {
        net.minecraft.inventory.ContainerChest menu = new net.minecraft.inventory.ContainerChest(player, chest, player.player);
        menu.windowId = windowId;
        return menu;
    }

    public static net.minecraft.inventory.ContainerChest chestMenu(Object type, int windowId, net.minecraft.entity.player.InventoryPlayer player, int rows) {
        return chestMenu(type, windowId, player, new net.minecraft.inventory.InventoryBasic("container.chest", false, rows * 9), rows);
    }

    /** 1.16's {@code block.blastResistance} ({@code field_235689_au_}): 1.12's resistance times its fifth back. */
    public static float blastResistance(net.minecraft.block.Block block) {
        return block.getExplosionResistance(null) * 5.0F;
    }

    /** A 1.16 {@code ChanneledLightningTrigger.trigger(player, struck)}: Portium's registered trigger of that id is told. */
    public static void channeledLightning(Object ignored, net.minecraft.entity.player.EntityPlayerMP player, java.util.Collection<? extends net.minecraft.entity.Entity> struck) {
        net.minecraft.advancements.ICriterionTrigger<?> trigger = net.minecraft.advancements.CriteriaTriggers.get(new net.minecraft.util.ResourceLocation("channeled_lightning"));
        if (trigger instanceof com.michaelsebero.portium.advancements.ChanneledLightningTrigger) {
            ((com.michaelsebero.portium.advancements.ChanneledLightningTrigger) trigger).trigger(player, struck);
        }
    }

    /** 1.16's {@code goalSelector.goals}: the entries of 1.12's task list, as 1.16's wrappers. */
    public static java.util.Set<com.michaelsebero.portium.mods116.adapter.PrioritizedGoal116> goals(net.minecraft.entity.ai.EntityAITasks tasks) {
        java.util.Set<com.michaelsebero.portium.mods116.adapter.PrioritizedGoal116> goals = new java.util.LinkedHashSet<>();
        java.util.Set<net.minecraft.entity.ai.EntityAITasks.EntityAITaskEntry> running = executing(tasks);
        for (net.minecraft.entity.ai.EntityAITasks.EntityAITaskEntry entry : tasks.taskEntries) {
            com.michaelsebero.portium.mods116.adapter.PrioritizedGoal116 wrapper = new com.michaelsebero.portium.mods116.adapter.PrioritizedGoal116(entry.priority, entry.action);
            wrapper.setRunning116(running.contains(entry));
            goals.add(wrapper);
        }
        return goals;
    }

    /** 1.16's {@code goalSelector.getRunningGoals()}: the goals being run, as wrappers. */
    public static java.util.stream.Stream<com.michaelsebero.portium.mods116.adapter.PrioritizedGoal116> runningGoals(net.minecraft.entity.ai.EntityAITasks tasks) {
        java.util.List<com.michaelsebero.portium.mods116.adapter.PrioritizedGoal116> running = new java.util.ArrayList<>();
        for (net.minecraft.entity.ai.EntityAITasks.EntityAITaskEntry entry : executing(tasks)) {
            com.michaelsebero.portium.mods116.adapter.PrioritizedGoal116 wrapper = new com.michaelsebero.portium.mods116.adapter.PrioritizedGoal116(entry.priority, entry.action);
            wrapper.setRunning116(true);
            running.add(wrapper);
        }
        return running.stream();
    }

    /** Replacing the set of goals (a mod emptying its goals): what stays is the entries whose goal is in the new set. */
    public static void setGoals(net.minecraft.entity.ai.EntityAITasks tasks, java.util.Set<com.michaelsebero.portium.mods116.adapter.PrioritizedGoal116> goals) {
        java.util.Set<net.minecraft.entity.ai.EntityAIBase> kept = new java.util.HashSet<>();
        for (com.michaelsebero.portium.mods116.adapter.PrioritizedGoal116 goal : goals) kept.add(goal.getGoal116());
        tasks.taskEntries.removeIf(entry -> !kept.contains(entry.action));
        executing(tasks).removeIf(entry -> !kept.contains(entry.action));
    }

    /** 1.16's {@code BlockPos.getAllInBox(from, to)} (a stream of positions, one reused as it goes): 1.12's walk of the box. */
    public static java.util.stream.Stream<net.minecraft.util.math.BlockPos> allInBox(net.minecraft.util.math.BlockPos from, net.minecraft.util.math.BlockPos to) {
        return java.util.stream.StreamSupport.stream(net.minecraft.util.math.BlockPos.getAllInBox(from, to).spliterator(), false);
    }

    /** 1.16.2's {@code BlockPos.getClosestMatchingPosition(origin, rangeXZ, rangeY, test)}: the nearest position the test accepts. */
    public static java.util.Optional<net.minecraft.util.math.BlockPos> closestMatching(net.minecraft.util.math.BlockPos origin, int rangeXZ, int rangeY,
                                                                                   java.util.function.Predicate<net.minecraft.util.math.BlockPos> test) {
        net.minecraft.util.math.BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int dx = -rangeXZ; dx <= rangeXZ; dx++) {
            for (int dy = -rangeY; dy <= rangeY; dy++) {
                for (int dz = -rangeXZ; dz <= rangeXZ; dz++) {
                    double distance = dx * dx + dy * dy + dz * dz;
                    if (distance >= bestDistance) continue;
                    net.minecraft.util.math.BlockPos pos = origin.add(dx, dy, dz);
                    if (test.test(pos)) {
                        best = pos;
                        bestDistance = distance;
                    }
                }
            }
        }
        return java.util.Optional.ofNullable(best);
    }

    // The recipe book's calls: it does nothing.
    public static void noRecipeBook(Object book) {}

    public static void noRecipeBook(Object book, boolean visible) {}

    public static void noRecipeBook(Object book, net.minecraft.inventory.Slot slot) {}

    public static void noRecipeBook(Object book, int width, int height, net.minecraft.client.Minecraft minecraft, boolean narrow, net.minecraft.inventory.Container container) {}

    public static void noRecipeBook(Object book, Object matrix, int a, int b, float partialTicks) {}

    public static void noRecipeBook(Object book, Object matrix, int a, int b, boolean slot, float partialTicks) {}

    public static boolean recipeBookFalse(Object book) {
        return false;
    }

    public static boolean recipeBookFalse(Object book, double x, double y, int button) {
        return false;
    }

    public static boolean recipeBookFalse(Object book, double x, double y, int a, int b, int c, int d, int button) {
        return false;
    }

    /** 1.16's {@code container.menuType}. */
    public static Object menuType(net.minecraft.inventory.Container container) {
        return container instanceof com.michaelsebero.portium.mods116.adapter.Container116 ? ((com.michaelsebero.portium.mods116.adapter.Container116) container).type116()
                : ContainerShims116.ownType(container);
    }

    public static void setMenuType(net.minecraft.inventory.Container container, Object type) {
        if (container instanceof com.michaelsebero.portium.mods116.adapter.Container116) {
            ((com.michaelsebero.portium.mods116.adapter.Container116) container).setType116(type);
        } else {
            ContainerShims116.ownType(container, type);
        }
    }

    /** 1.16's {@code overrideList.overrideBakedModels} ({@code field_209582_c}): 1.12 doesn't keep them; a list to edit that does nothing. */
    public static java.util.List<Object> overrideModels(Object overrides) {
        return new java.util.ArrayList<>();
    }

    /** Whether a (1.12) spawn check is for a spawner's spawn. */
    public static boolean spawnedBySpawner(Object event) {
        return event instanceof net.minecraftforge.event.entity.living.LivingSpawnEvent.CheckSpawn && ((net.minecraftforge.event.entity.living.LivingSpawnEvent.CheckSpawn) event).isSpawner();
    }

    /** 1.16's {@code tieredItem.getTier()}: the tier a mod's tool was made with, or the 1.12 material of a vanilla one (an enum, named as 1.16's tiers are). */
    public static Object toolTier(Object item) {
        if (item instanceof com.michaelsebero.portium.mods116.adapter.Tiered116) return ((com.michaelsebero.portium.mods116.adapter.Tiered116) item).portium$tier116();
        String name = item instanceof net.minecraft.item.ItemTool ? ((net.minecraft.item.ItemTool) item).getToolMaterialName()
                : item instanceof net.minecraft.item.ItemSword ? ((net.minecraft.item.ItemSword) item).getToolMaterialName()
                : item instanceof net.minecraft.item.ItemHoe ? ((net.minecraft.item.ItemHoe) item).getMaterialName() : "WOOD";
        try {
            return net.minecraft.item.Item.ToolMaterial.valueOf(name);
        } catch (IllegalArgumentException e) {
            return net.minecraft.item.Item.ToolMaterial.WOOD;
        }
    }

    /** Forge 1.16's {@code ModelLoaderRegistry.registerLoader(name, loader)}: no loader is kept. */
    public static void ignoreModelLoader(net.minecraft.util.ResourceLocation name, Object loader) {}

    /** 1.16's {@code vector3i.withinDistance(position, distance)}: the block's centre within the distance of the point (a Vec3d here). */
    public static boolean withinDistanceOf(net.minecraft.util.math.Vec3i block, Object point, double distance) {
        double x;
        double y;
        double z;
        if (point instanceof net.minecraft.util.math.Vec3d) {
            net.minecraft.util.math.Vec3d vec = (net.minecraft.util.math.Vec3d) point;
            x = vec.x;
            y = vec.y;
            z = vec.z;
        } else if (point instanceof net.minecraft.util.math.Vec3i) {
            net.minecraft.util.math.Vec3i vec = (net.minecraft.util.math.Vec3i) point;
            x = vec.getX();
            y = vec.getY();
            z = vec.getZ();
        } else {
            return false;
        }
        double dx = block.getX() + 0.5D - x;
        double dy = block.getY() + 0.5D - y;
        double dz = block.getZ() + 0.5D - z;
        return dx * dx + dy * dy + dz * dz < distance * distance;
    }

    /** 1.16's {@code vector3i.distanceSq(position, useCentre)}: squared distance from the block (its centre if asked) to the point (a Vec3d here). */
    public static double distanceSqToPosition(net.minecraft.util.math.Vec3i block, Object point, boolean center) {
        double x;
        double y;
        double z;
        if (point instanceof net.minecraft.util.math.Vec3d) {
            net.minecraft.util.math.Vec3d vec = (net.minecraft.util.math.Vec3d) point;
            x = vec.x;
            y = vec.y;
            z = vec.z;
        } else if (point instanceof net.minecraft.util.math.Vec3i) {
            net.minecraft.util.math.Vec3i vec = (net.minecraft.util.math.Vec3i) point;
            x = vec.getX();
            y = vec.getY();
            z = vec.getZ();
        } else {
            return Double.MAX_VALUE;
        }
        double offset = center ? 0.5D : 0.0D;
        double dx = block.getX() + offset - x;
        double dy = block.getY() + offset - y;
        double dz = block.getZ() + offset - z;
        return dx * dx + dy * dy + dz * dz;
    }

    /** The name a modifier's supplier gives (1.12 keeps the name itself). */
    public static String suppliedName(java.util.function.Supplier<String> name) {
        String given = name.get();
        // 1.12 refuses an empty name; an effect's supplier answers before its own name exists.
        return given == null || given.isEmpty() ? "effect.modifier" : given;
    }

    /** 1.16's {@code property.parseValue(text)}: Java's optional of what 1.12's (Guava) one holds. */
    public static java.util.Optional<?> parseValue(net.minecraft.block.properties.IProperty<?> property, String text) {
        com.google.common.base.Optional<?> value = property.parseValue(text);
        return value.isPresent() ? java.util.Optional.of(value.get()) : java.util.Optional.empty();
    }

    /** A registry entry's name for 1.16 code: 1.12's oak fence and fence gate under the names 1.13 gave them. */
    public static net.minecraft.util.ResourceLocation entryName(net.minecraftforge.registries.IForgeRegistryEntry<?> entry) {
        net.minecraft.util.ResourceLocation name = entry.getRegistryName();
        if (name == null || !"minecraft".equals(name.getNamespace())) return name;
        if (name.getPath().equals("fence")) return new net.minecraft.util.ResourceLocation("minecraft", "oak_fence");
        if (name.getPath().equals("fence_gate")) return new net.minecraft.util.ResourceLocation("minecraft", "oak_fence_gate");
        return name;
    }

    /** 1.16's {@code ClientWorld.getAllEntities()} ({@code func_217416_b}): the entities the client world has. */
    public static Iterable<net.minecraft.entity.Entity> clientEntities(net.minecraft.world.World world) {
        return new java.util.ArrayList<>(world.loadedEntityList);
    }

    /** 1.16's chat line text ({@code ChatLine.getText()}, {@code func_238169_a_}): what 1.12's calls its chat component. */
    public static Object chatLineText(net.minecraft.client.gui.ChatLine line) {
        return line.getChatComponent();
    }

    /** 1.16's {@code properties.lightLevel} (the function; one of no light when none was given). */
    public static java.util.function.ToIntFunction<?> lightLevelOf(com.michaelsebero.portium.modern.mc.block.Block$Properties properties) {
        java.util.function.ToIntFunction<?> level = properties.getLightLevel();
        return level != null ? level : state -> 0;
    }

    /** 1.16's {@code server.getOverworld()} ({@code func_241755_D_}). */
    public static net.minecraft.world.WorldServer overworld(net.minecraft.server.MinecraftServer server) {
        return server.getWorld(0);
    }

    /** 1.16's {@code server.registryAccess()}: the overworld's registries (Portium's registries are global). */
    public static com.michaelsebero.portium.modern.mc.util.registry.DynamicRegistries serverRegistries(net.minecraft.server.MinecraftServer server) {
        // Not getWorld(0): asked as the server is about to start (Waystones), before 1.12 has loaded the overworld.
        return new com.michaelsebero.portium.modern.mc.util.registry.DynamicRegistries(server);
    }

    /** 1.16's {@code server.getLootTables()}: 1.12's loot table manager (the overworld's). */
    public static net.minecraft.world.storage.loot.LootTableManager lootTables(net.minecraft.server.MinecraftServer server) {
        net.minecraft.world.WorldServer overworld = net.minecraftforge.common.DimensionManager.getWorld(0);
        return overworld != null ? overworld.getLootTableManager() : new net.minecraft.world.storage.loot.LootTableManager(null);
    }

    /** 1.16's {@code lootTableManager.getLootTableKeys()} ({@code func_215304_a}): the tables 1.12 has registered. */
    public static java.util.Set<net.minecraft.util.ResourceLocation> lootTableIds(Object manager) {
        return net.minecraft.world.storage.loot.LootTableList.getAll();
    }

    /** 1.16's {@code BlockPos.getAllInBox(center, xRange, yRange, zRange)}: every position within the ranges of the centre. */
    public static Iterable<net.minecraft.util.math.BlockPos> allAround(net.minecraft.util.math.BlockPos center, int xRange, int yRange, int zRange) {
        return net.minecraft.util.math.BlockPos.getAllInBox(center.add(-xRange, -yRange, -zRange), center.add(xRange, yRange, zRange));
    }

    /** Forge 1.16's {@code BoneMealItem.applyBonemeal(stack, world, pos, player)}: 1.12's, which also takes the hand. */
    public static boolean applyBonemeal(net.minecraft.item.ItemStack stack, net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos,
                                        net.minecraft.entity.player.EntityPlayer player) {
        return net.minecraft.item.ItemDye.applyBonemeal(stack, world, pos, player, net.minecraft.util.EnumHand.MAIN_HAND);
    }

    /** Forge 1.16's {@code entity.getClassification(forSpawnCount)}. */
    public static net.minecraft.entity.EnumCreatureType classificationOf(net.minecraft.entity.Entity entity, boolean forSpawnCount) {
        net.minecraft.entity.EnumCreatureType found = null;
        com.michaelsebero.portium.modern.mc.entity.EntityType<?> type = entity == null ? null
                : (com.michaelsebero.portium.modern.mc.entity.EntityType<?>) com.michaelsebero.portium.mods116.ModernEntityTypes.typeOf(entity);
        if (type != null && !com.michaelsebero.portium.modern.ModernEntityTypes.isStandIn(type)) found = type.getClassification();
        if (found != null) return found;
        if (entity instanceof net.minecraft.entity.monster.IMob) return net.minecraft.entity.EnumCreatureType.MONSTER;
        if (entity instanceof net.minecraft.entity.passive.EntityWaterMob) return net.minecraft.entity.EnumCreatureType.WATER_CREATURE;
        if (entity instanceof net.minecraft.entity.passive.EntityAmbientCreature) return net.minecraft.entity.EnumCreatureType.AMBIENT;
        if (entity instanceof net.minecraft.entity.passive.EntityAnimal) return net.minecraft.entity.EnumCreatureType.CREATURE;
        return net.minecraft.entity.EnumCreatureType.CREATURE;
    }

    /** 1.16's {@code HangingEntity.IS_HANGING_ENTITY}. */
    public static java.util.function.Predicate<net.minecraft.entity.Entity> hangingEntityTest() {
        return entity -> entity instanceof net.minecraft.entity.EntityHanging;
    }

    /** A task list's running entries (private in 1.12). */
    private static java.util.Set<net.minecraft.entity.ai.EntityAITasks.EntityAITaskEntry> executing(net.minecraft.entity.ai.EntityAITasks tasks) {
        return net.minecraftforge.fml.relauncher.ReflectionHelper.getPrivateValue(net.minecraft.entity.ai.EntityAITasks.class, tasks, "executingTaskEntries", "field_75780_b");
    }

    private static final java.util.Map<net.minecraft.block.Block, net.minecraft.util.ResourceLocation> LOOT_TABLES =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /**
     * 1.16's {@code block.lootTable} ({@code field_220085_g}), which 1.12's blocks lack: what 1.16 code set it to (a block
     * without drops sets the empty table), else 1.16's own default, {@code <namespace>:blocks/<name>}. 1.16's
     * {@code getLootTable} reads it (a cart assembler's drops).
     */
    public static net.minecraft.util.ResourceLocation lootTableId(net.minecraft.block.Block block) {
        net.minecraft.util.ResourceLocation set = LOOT_TABLES.get(block);
        if (set != null) return set;
        net.minecraft.util.ResourceLocation name = block.getRegistryName();
        return name == null ? null : new net.minecraft.util.ResourceLocation(name.getNamespace(), "blocks/" + name.getPath());
    }

    /** 1.16 code setting {@code block.lootTable}. */
    public static void setLootTableId(net.minecraft.block.Block block, net.minecraft.util.ResourceLocation table) {
        if (table != null) LOOT_TABLES.put(block, table);
        else LOOT_TABLES.remove(block);
    }

    /** 1.16's {@code gameSettings.fov} ({@code field_74334_X}), a double; 1.12's field of that id is the float fovSetting. */
    public static double fov(Object settings) {
        return ((net.minecraft.client.settings.GameSettings) settings).fovSetting;
    }

    public static void setFov(Object settings, double fov) {
        ((net.minecraft.client.settings.GameSettings) settings).fovSetting = (float) fov;
    }

    /**
     * 1.16's {@code state.getDrops(builder)} ({@code func_215693_a}): a 1.16 block's own (Block116's, by 1.12's loot), a 1.12
     * block's drops where the builder says (a cart assembler dropping the rail inside it).
     */
    public static java.util.List<net.minecraft.item.ItemStack> stateDrops(net.minecraft.block.state.IBlockState state, net.minecraft.world.storage.loot.LootContext.Builder builder) {
        net.minecraft.block.Block block = state.getBlock();
        if (block instanceof com.michaelsebero.portium.mods116.adapter.Block116) return ((com.michaelsebero.portium.mods116.adapter.Block116) block).getDrops(state, builder);
        net.minecraft.world.WorldServer world = com.michaelsebero.portium.loot.LootBuilders116.world(builder);
        Object origin = com.michaelsebero.portium.loot.LootBuilders116.param(builder, "origin");
        net.minecraft.util.math.BlockPos pos = origin instanceof net.minecraft.util.math.Vec3d ? new net.minecraft.util.math.BlockPos((net.minecraft.util.math.Vec3d) origin)
                : origin instanceof net.minecraft.util.math.BlockPos ? (net.minecraft.util.math.BlockPos) origin : net.minecraft.util.math.BlockPos.ORIGIN;
        net.minecraft.util.NonNullList<net.minecraft.item.ItemStack> drops = net.minecraft.util.NonNullList.create();
        block.getDrops(drops, world, pos, state, 0);
        return drops;
    }

    private static final net.minecraft.profiler.Profiler EMPTY_PROFILER = new net.minecraft.profiler.Profiler();

    /** 1.16's {@code EmptyProfiler.INSTANCE}: a profiler that is never switched on, so it records nothing. */
    public static net.minecraft.profiler.Profiler emptyProfiler() {
        EMPTY_PROFILER.profilingEnabled = false;
        return EMPTY_PROFILER;
    }

    /** 1.16's {@code Util.attemptDataFix(type, name)}: no data fixer type (1.12 has none of 1.16's fixers). */
    @javax.annotation.Nullable
    public static Object noDataFixType(Object reference, String name) {
        return null;
    }

    /** 1.16's {@code dedicatedServer.getServerProperties()}: 1.12's property manager. */
    @javax.annotation.Nullable
    public static Object serverProperties(Object server) {
        return findPropertyManager(server);
    }

    @javax.annotation.Nullable
    private static Object findPropertyManager(Object server) {
        for (Class<?> type = server.getClass(); type != null; type = type.getSuperclass()) {
            for (java.lang.reflect.Field field : type.getDeclaredFields()) {
                if (field.getType().getName().endsWith("PropertyManager")) {
                    try {
                        field.setAccessible(true);
                        return field.get(server);
                    } catch (ReflectiveOperationException | RuntimeException e) {
                        return null;
                    }
                }
            }
        }
        return null;
    }

    /** 1.16's {@code enableJmxMonitoring}: 1.12 has no JMX monitoring of the server. */
    public static boolean jmxMonitoring(Object properties) {
        return false;
    }

    /** 1.16's {@code server.getWorldPath(folder)}: in the save folder of the world the server runs. */
    public static java.nio.file.Path worldPath(Object server, Object folder) {
        String name = ".";
        try {
            Object found = folder.getClass().getMethod("func_237255_a_").invoke(folder);
            if (found instanceof String) name = (String) found;
        } catch (ReflectiveOperationException | RuntimeException e) {
            name = String.valueOf(folder);
        }
        java.io.File root = net.minecraftforge.common.DimensionManager.getCurrentSaveRootDirectory();
        if (root == null && server instanceof net.minecraft.server.MinecraftServer) {
            net.minecraft.server.MinecraftServer mc = (net.minecraft.server.MinecraftServer) server;
            root = new java.io.File(mc.getDataDirectory(), mc.getFolderName());
        }
        return root.toPath().resolve(name).normalize();
    }
}
