package com.michaelsebero.portium.mods107.shim;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.List;

/**
 * What 1.7.10's block and world calls share: positions from three ints, the 16 metadata values as a block-state property (a 1.7.10
 * block here has one state per metadata value), and the conversions between 1.7.10's absolute collision boxes and 1.12's.
 */
public final class LegacyBlocks107 {

    /** A material's map colour (what 1.12 asks of a fence besides its material). */
    public static net.minecraft.block.material.MapColor mapColour(net.minecraft.block.material.Material material) {
        return material.getMaterialMapColor();
    }

    /** 1.7.10's chest kind (0 plain, 1 trapped) as 1.12's. */
    public static net.minecraft.block.BlockChest.Type chestType(int kind) {
        return kind == 1 ? net.minecraft.block.BlockChest.Type.TRAP : net.minecraft.block.BlockChest.Type.BASIC;
    }

    /** A 1.7.10 fence gate's wood (1.7.10 had only oak's). */
    public static net.minecraft.block.BlockPlanks.EnumType oakPlanks() {
        return net.minecraft.block.BlockPlanks.EnumType.OAK;
    }


    /** The metadata of a 1.7.10 block, as 1.12 sees its state. */
    public static final PropertyInteger META = PropertyInteger.create("meta", 0, 15);

    /**
     * Forge 1.7.10's {@code block.canHarvestBlock(player, meta)}: Forge 1.12's check, with the state the data value
     * gives (1.12's asks the world for it, and 1.7.10's call has no position: a chopping golem's fake player).
     */
    @SuppressWarnings("deprecation")
    public static boolean canHarvest(net.minecraft.block.Block block, net.minecraft.entity.player.EntityPlayer player, int meta) {
        IBlockState state = block.getStateFromMeta(meta);
        if (state.getMaterial().isToolNotRequired()) return true;
        net.minecraft.item.ItemStack stack = player.getHeldItemMainhand();
        String tool = block.getHarvestTool(state);
        if (stack.isEmpty() || tool == null) return player.canHarvestBlock(state);
        int level = stack.getItem().getHarvestLevel(stack, tool, player, state);
        if (level < 0) return player.canHarvestBlock(state);
        return level >= block.getHarvestLevel(state);
    }

    public static BlockPos pos(int x, int y, int z) {
        return new BlockPos(x, y, z);
    }

    public static IBlockState state(IBlockAccess world, int x, int y, int z) {
        return world.getBlockState(new BlockPos(x, y, z));
    }

    /**
     * The state a block is asked about at a place: the world's there if it's that block, else the block's own (a
     * block that takes another's shape, as Thaumcraft's warded blocks do, asks the other block at its own place).
     */
    public static IBlockState stateFor(Block block, IBlockAccess world, int x, int y, int z) {
        IBlockState there = world.getBlockState(new BlockPos(x, y, z));
        return there.getBlock() == block ? there : block.getDefaultState();
    }

    /** The state of a block holding this metadata (vanilla blocks by their own metadata mapping). */
    @SuppressWarnings("deprecation")
    public static IBlockState stateOf(Block block, int meta) {
        if (block == null) return Blocks.AIR.getDefaultState();
        try {
            return block.getStateFromMeta(meta & 15);
        } catch (RuntimeException e) {
            return block.getDefaultState();
        }
    }

    @SuppressWarnings("deprecation")
    public static int meta(IBlockAccess world, int x, int y, int z) {
        IBlockState state = world.getBlockState(new BlockPos(x, y, z));
        return state.getBlock().getMetaFromState(state);
    }

    public static void markForUpdate(World world, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        IBlockState state = world.getBlockState(pos);
        world.notifyBlockUpdate(pos, state, state, 3);
    }

    /** A sound by its 1.7.10 name. */
    public static SoundEvent sound(String name) {
        SoundEvent sound = SoundEvent.REGISTRY.getObject(new ResourceLocation(Sounds107.modernName(name)));
        return sound != null ? sound : SoundEvent.REGISTRY.getObject(new ResourceLocation("entity.item.pickup"));
    }

    /** {@code world.spawnParticle(name, ...)}: 1.7.10's particle names are mostly 1.12's. */
    public static void spawnParticle(World world, String name, double x, double y, double z, double vx, double vy, double vz) {
        EnumParticleTypes type = EnumParticleTypes.getByName(name);
        if (type != null) world.spawnParticle(type, x, y, z, vx, vy, vz);
    }

    /** {@code block.addCollisionBoxesToList(...)} of a block that isn't Portium's: 1.12's boxes (relative) given back absolute. */
    @SuppressWarnings("unchecked")
    public static void collisionBoxes(Block block, World world, int x, int y, int z, AxisAlignedBB mask, List list, Entity entity) {
        BlockPos pos = new BlockPos(x, y, z);
        // 1.12's boxes are in the world's coordinates already, as 1.7.10's mask and list are.
        block.addCollisionBoxToList(stateFor(block, world, x, y, z), world, pos, mask, list, entity, false);
    }

    public static AxisAlignedBB collisionBox(Block block, World world, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        AxisAlignedBB box = stateFor(block, world, x, y, z).getCollisionBoundingBox(world, pos);
        return box == null || box == Block.NULL_AABB ? null : box.offset(x, y, z);
    }

    @SuppressWarnings("unchecked")
    public static void subBlocks(Block block, CreativeTabs tab, List list) {
        NonNullList<ItemStack> stacks = NonNullList.create();
        block.getSubBlocks(tab, stacks);
        list.addAll(stacks);
    }

    /**
     * A vanilla block's 1.7.10 icon (Thaumcraft draws the water in its crucible with water's): its 1.12 model's texture,
     * on the client; none on a server, which draws nothing.
     */
    @javax.annotation.Nullable
    @SuppressWarnings("deprecation")
    public static com.michaelsebero.portium.mods107.api.IIcon vanillaIcon(Block block, @javax.annotation.Nullable IBlockAccess world, @javax.annotation.Nullable BlockPos pos, int meta) {
        if (!net.minecraftforge.fml.common.FMLCommonHandler.instance().getSide().isClient()) return null;
        IBlockState state = world != null && pos != null && world.getBlockState(pos).getBlock() == block ? world.getBlockState(pos) : block.getStateFromMeta(meta);
        return com.michaelsebero.portium.mods107.shim.ClientShims107.iconOf(state);
    }

    /** A vanilla item's 1.7.10 icon (a golem's fishing rod, a mod drawing a vanilla item): its 1.12 model's texture, on the client. */
    @javax.annotation.Nullable
    public static com.michaelsebero.portium.mods107.api.IIcon vanillaItemIcon(net.minecraft.item.Item item, int meta) {
        if (item == null || !net.minecraftforge.fml.common.FMLCommonHandler.instance().getSide().isClient()) return null;
        return com.michaelsebero.portium.mods107.shim.ClientShims107.itemIconOf(item, meta);
    }

    /** A texture of the game's atlas by name, as a 1.7.10 icon (the fishing rod's cast one), on the client. */
    @javax.annotation.Nullable
    public static com.michaelsebero.portium.mods107.api.IIcon vanillaSpriteIcon(String name) {
        if (!net.minecraftforge.fml.common.FMLCommonHandler.instance().getSide().isClient()) return null;
        return com.michaelsebero.portium.mods107.shim.ClientShims107.spriteIcon(name);
    }

    private LegacyBlocks107() {}

    /** 1.7.10's empty stack is null. */
    public static ItemStack nul(ItemStack stack) {
        return stack == null || stack.isEmpty() ? null : stack;
    }

    /** 1.12's null is the empty stack. */
    public static ItemStack nn(ItemStack stack) {
        return stack == null ? ItemStack.EMPTY : stack;
    }

    /** 1.7.10's equipment slot number (0 the hand, 1 to 4 the boots to the helmet) as 1.12's. */
    public static net.minecraft.inventory.EntityEquipmentSlot slot(int slot) {
        switch (slot) {
            case 1: return net.minecraft.inventory.EntityEquipmentSlot.FEET;
            case 2: return net.minecraft.inventory.EntityEquipmentSlot.LEGS;
            case 3: return net.minecraft.inventory.EntityEquipmentSlot.CHEST;
            case 4: return net.minecraft.inventory.EntityEquipmentSlot.HEAD;
            default: return net.minecraft.inventory.EntityEquipmentSlot.MAINHAND;
        }
    }

    /** The one variant of a mod's slab (1.12's slab is abstract in its variant, which 1.7.10's was not). */
    public enum SlabVariant implements net.minecraft.util.IStringSerializable {
        ONLY;

        @Override
        public String getName() {
            return "only";
        }
    }

    public static final net.minecraft.block.properties.PropertyEnum<SlabVariant> SLAB_VARIANT = net.minecraft.block.properties.PropertyEnum.create("variant", SlabVariant.class);

    private static final ThreadLocal<Boolean> SLAB_FLAG = new ThreadLocal<>();
    private static final java.util.Map<Object, Boolean> SLABS = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** {@code super(isDouble, material)} of 1.7.10's slab: the flag is kept for the block being made. */
    /** 1.7.10's {@code new BlockWoodSlab(isDouble)}: a slab of wood, whole or half. */
    public static Material woodSlab(boolean isDouble) {
        return slab(isDouble, Material.WOOD);
    }

    public static Material slab(boolean isDouble, Material material) {
        SLAB_FLAG.set(isDouble);
        return material;
    }

    /** Whether a slab is a double slab: what its constructor said (asked while it's being made, then kept). */
    public static boolean slabDouble(Object block) {
        Boolean flag = SLAB_FLAG.get();
        if (flag != null) {
            SLABS.put(block, flag);
            return flag;
        }
        Boolean kept = SLABS.get(block);
        return kept != null && kept;
    }

    /** {@code inventory.hasItem(item)}. */
    public static boolean hasItem(net.minecraft.entity.player.InventoryPlayer inventory, net.minecraft.item.Item item) {
        for (ItemStack stack : inventory.mainInventory) if (!stack.isEmpty() && stack.getItem() == item) return true;
        return false;
    }

    /** {@code inventory.consumeInventoryItem(item)}. */
    public static boolean consumeItem(net.minecraft.entity.player.InventoryPlayer inventory, net.minecraft.item.Item item) {
        for (ItemStack stack : inventory.mainInventory) {
            if (!stack.isEmpty() && stack.getItem() == item) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    public static com.michaelsebero.portium.mods107.api.ChunkPosition chunkPosition(BlockPos pos) {
        return pos == null ? null : new com.michaelsebero.portium.mods107.api.ChunkPosition(pos.getX(), pos.getY(), pos.getZ());
    }

    public static void enterDoors(net.minecraft.pathfinding.PathNavigate navigator, boolean doors) {
        if (navigator instanceof net.minecraft.pathfinding.PathNavigateGround) ((net.minecraft.pathfinding.PathNavigateGround) navigator).setEnterDoors(doors);
    }

    public static void canSwim(net.minecraft.pathfinding.PathNavigate navigator, boolean swim) {
        if (navigator instanceof net.minecraft.pathfinding.PathNavigateGround) ((net.minecraft.pathfinding.PathNavigateGround) navigator).setCanSwim(swim);
    }

    public static void breakDoors(net.minecraft.pathfinding.PathNavigate navigator, boolean open) {
        if (navigator instanceof net.minecraft.pathfinding.PathNavigateGround) ((net.minecraft.pathfinding.PathNavigateGround) navigator).setBreakDoors(open);
    }

    /** A sound type's sound by 1.7.10's name: 0 breaking, 1 stepping, 2 placing (a mod's sound type says its own). */
    public static String soundName(net.minecraft.block.SoundType type, int which) {
        if (type instanceof com.michaelsebero.portium.mods107.adapter.SoundType107) {
            com.michaelsebero.portium.mods107.adapter.SoundType107 legacy = (com.michaelsebero.portium.mods107.adapter.SoundType107) type;
            return which == 0 ? legacy.func_150495_a() : which == 1 ? legacy.func_150498_e() : legacy.func_150496_b();
        }
        net.minecraft.util.SoundEvent sound = which == 0 ? type.getBreakSound() : which == 1 ? type.getStepSound() : type.getPlaceSound();
        return sound == null ? "" : com.michaelsebero.portium.util.SideSafe.soundName(sound).toString();
    }

    /** 1.7.10's {@code openInventory()} / {@code closeInventory()}, which took no player (1.12's game inventories may use theirs: none is given). */
    public static void openInventory(net.minecraft.inventory.IInventory inventory, boolean open) {
        try {
            if (open) inventory.openInventory(null);
            else inventory.closeInventory(null);
        } catch (NullPointerException ignored) {
            // A game inventory that counts its viewers by player.
        }
    }

    /** {@code isEmpty()} of a 1.7.10 mod's inventory, which 1.7.10 didn't ask. */
    public static boolean inventoryEmpty(net.minecraft.inventory.IInventory inventory) {
        for (int i = 0; i < inventory.getSizeInventory(); i++) if (!inventory.getStackInSlot(i).isEmpty()) return false;
        return true;
    }

    /** {@code clear()} of a 1.7.10 mod's inventory. */
    public static void clearInventory(net.minecraft.inventory.IInventory inventory) {
        for (int i = 0; i < inventory.getSizeInventory(); i++) inventory.setInventorySlotContents(i, ItemStack.EMPTY);
    }

    /** {@code getDisplayName()} of a 1.7.10 mod's inventory: its name. */
    public static net.minecraft.util.text.ITextComponent displayName(net.minecraft.inventory.IInventory inventory) {
        return inventory.hasCustomName() ? new net.minecraft.util.text.TextComponentString(inventory.getName())
                : new net.minecraft.util.text.TextComponentTranslation(inventory.getName());
    }

    /** A side as 1.7.10's number. */
    public static int side(net.minecraft.util.EnumFacing side) {
        return side == null ? 6 : side.getIndex();
    }

    public static void avoidSun(net.minecraft.pathfinding.PathNavigate navigator, boolean avoid) {
        if (navigator instanceof net.minecraft.pathfinding.PathNavigateGround) ((net.minecraft.pathfinding.PathNavigateGround) navigator).setAvoidSun(avoid);
    }

    /** {@code entity.copyDataFrom(old, portal)}: what 1.12's private copyDataFromOld does. */
    public static void copyEntityData(net.minecraft.entity.Entity entity, net.minecraft.entity.Entity old) {
        net.minecraft.nbt.NBTTagCompound tag = old.writeToNBT(new net.minecraft.nbt.NBTTagCompound());
        tag.removeTag("Dimension");
        entity.readFromNBT(tag);
    }

    /** {@code entity.mountEntity(other)}: null dismounts. */
    public static void mount(net.minecraft.entity.Entity entity, net.minecraft.entity.Entity other) {
        if (other == null) entity.dismountRidingEntity();
        else entity.startRiding(other, true);
    }

    /** {@code OreDictionary.getOreID(stack)}: its first, or -1. */
    public static int oreId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return -1;
        int[] ids = net.minecraftforge.oredict.OreDictionary.getOreIDs(stack);
        return ids.length == 0 ? -1 : ids[0];
    }

    /** FML 1.7.10's {@code ReflectionHelper.findMethod(class, instance, names, types)}. */
    public static java.lang.reflect.Method findMethod(Class<?> type, String[] names, Class<?>[] types) {
        names = ReflectShims107.names(names);
        for (String name : names) {
            try {
                java.lang.reflect.Method method = type.getDeclaredMethod(name, types);
                method.setAccessible(true);
                return method;
            } catch (NoSuchMethodException ignored) {
            }
        }
        throw new net.minecraftforge.fml.relauncher.ReflectionHelper.UnableToFindMethodException(names, new NoSuchMethodException(String.join(",", names)));
    }

    /** {@code CommandBase.parseInt...(sender, text, min, max)}: thrown as unchecked, as 1.7.10's was. */
    public static int parseInt(String text, int min, int max) {
        try {
            return net.minecraft.command.CommandBase.parseInt(text, min, max);
        } catch (net.minecraft.command.NumberInvalidException e) {
            throw new RuntimeException(e);
        }
    }

    /** {@code CommandBase.getPlayer(sender, name)}. */
    public static net.minecraft.entity.player.EntityPlayerMP player(net.minecraft.command.ICommandSender sender, String name) {
        try {
            return net.minecraft.command.CommandBase.getPlayer(net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance(), sender, name);
        } catch (net.minecraft.command.CommandException e) {
            throw new RuntimeException(e);
        }
    }

    /** Forge 1.7.10's {@code block.getDrops(world, x, y, z, meta, fortune)}: a mod block's own, or the game's. */
    @SuppressWarnings("unchecked")
    public static java.util.ArrayList<ItemStack> drops(Block block, World world, int x, int y, int z, int meta, int fortune) {
        if (block instanceof com.michaelsebero.portium.mods107.adapter.LegacyBlock107) return ((com.michaelsebero.portium.mods107.adapter.LegacyBlock107) block).getDrops(world, x, y, z, meta, fortune);
        net.minecraft.util.NonNullList<ItemStack> list = net.minecraft.util.NonNullList.create();
        block.getDrops(list, world, pos(x, y, z), stateOf(block, meta), fortune);
        return new java.util.ArrayList<>(list);
    }

    /** Forge 1.7.10's {@code item.getSubItems(item, tab, list)}: a mod item's own, or the game's. */
    @SuppressWarnings("unchecked")
    public static void subItems(net.minecraft.item.Item item, CreativeTabs tab, List list) {
        if (item instanceof com.michaelsebero.portium.mods107.adapter.LegacyItem107) {
            ((com.michaelsebero.portium.mods107.adapter.LegacyItem107) item).func_150895_a(item, tab, list);
            return;
        }
        net.minecraft.util.NonNullList<ItemStack> items = net.minecraft.util.NonNullList.create();
        item.getSubItems(tab == null ? CreativeTabs.SEARCH : tab, items);
        list.addAll(items);
    }

    private static final java.lang.reflect.Field[] VEC = new java.lang.reflect.Field[3];
    private static final java.lang.reflect.Field[] BOX = new java.lang.reflect.Field[6];

    private static void set(java.lang.reflect.Field[] cache, Class<?> type, String[][] names, Object target, double[] values) {
        try {
            for (int i = 0; i < cache.length; i++) {
                if (cache[i] == null) {
                    java.lang.reflect.Field field;
                    try {
                        field = type.getDeclaredField(names[i][0]);
                    } catch (NoSuchFieldException e) {
                        field = type.getDeclaredField(names[i][1]);
                    }
                    // Final instance fields: writable once accessible, on any Java.
                    field.setAccessible(true);
                    cache[i] = field;
                }
                cache[i].setDouble(target, values[i]);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 1.7.10's {@code vec.rotateAroundX/Y/Z(angle)}, which changed the vector (1.12's are immutable: its fields are set). */
    public static void rotate(net.minecraft.util.math.Vec3d vec, float angle, int axis) {
        double cos = Math.cos(angle), sin = Math.sin(angle);
        double x = vec.x, y = vec.y, z = vec.z;
        double[] out = axis == 0 ? new double[]{x, y * cos + z * sin, z * cos - y * sin}
                : axis == 1 ? new double[]{x * cos + z * sin, y, z * cos - x * sin} : new double[]{x * cos + y * sin, y * cos - x * sin, z};
        set(VEC, net.minecraft.util.math.Vec3d.class, new String[][]{{"field_72450_a", "x"}, {"field_72448_b", "y"}, {"field_72449_c", "z"}}, vec, out);
    }

    /** Sets a vector's coordinates in place (1.7.10's were mutable; a mod's code adds to a vector it was passed). */
    public static void setVec(net.minecraft.util.math.Vec3d vec, double x, double y, double z) {
        set(VEC, net.minecraft.util.math.Vec3d.class, new String[][]{{"field_72450_a", "x"}, {"field_72448_b", "y"}, {"field_72449_c", "z"}}, vec, new double[]{x, y, z});
    }

    /** 1.7.10's {@code box.setBB(other)}. */
    public static void setBox(AxisAlignedBB box, AxisAlignedBB other) {
        set(BOX, AxisAlignedBB.class, new String[][]{{"field_72340_a", "minX"}, {"field_72338_b", "minY"}, {"field_72339_c", "minZ"}, {"field_72336_d", "maxX"}, {"field_72337_e", "maxY"},
                {"field_72334_f", "maxZ"}}, box, new double[]{other.minX, other.minY, other.minZ, other.maxX, other.maxY, other.maxZ});
    }

    /** {@code renderPlayer.renderFirstPersonArm(player)}. */
    public static void renderArm(net.minecraft.client.renderer.entity.RenderPlayer render, net.minecraft.entity.player.EntityPlayer player) {
        if (player instanceof net.minecraft.client.entity.AbstractClientPlayer) render.renderRightArm((net.minecraft.client.entity.AbstractClientPlayer) player);
    }

    /** A position's coordinates, for the bridges a translated class gets. */
    public static int posX(BlockPos pos) {
        return pos.getX();
    }

    public static int posY(BlockPos pos) {
        return pos.getY();
    }

    public static int posZ(BlockPos pos) {
        return pos.getZ();
    }

    /** A sound by its 1.7.10 name ("mob.zombie.say"), or null for none. */
    public static SoundEvent soundOrNull(String name) {
        return name == null || name.isEmpty() ? null : sound(name);
    }

    /**
     * What a 1.7.10 mod's ore replaces ({@code isReplaceableOreGen(..., target)}): that block; for stone, the plain
     * stone alone, as 1.12's ores (1.7.10 had no granite, diorite or andesite in stone's place).
     */
    public static com.google.common.base.Predicate<IBlockState> oreTarget(Block target) {
        if (target == net.minecraft.init.Blocks.STONE) {
            return state -> state != null && state.getBlock() == net.minecraft.init.Blocks.STONE
                    && state.getValue(net.minecraft.block.BlockStone.VARIANT) == net.minecraft.block.BlockStone.EnumType.STONE;
        }
        return state -> state != null && state.getBlock() == target;
    }
}
