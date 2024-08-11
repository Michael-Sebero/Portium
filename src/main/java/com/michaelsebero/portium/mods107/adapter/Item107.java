package com.michaelsebero.portium.mods107.adapter;

import com.michaelsebero.portium.mods107.api.IIcon;
import com.michaelsebero.portium.mods107.api.IIconRegister;
import com.michaelsebero.portium.mods107.shim.LegacyBlocks107;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * What a 1.7.10 mod's items extend (and the template of the copies made for items under other game items, see TraitCopy107): 1.7.10's item with its
 * methods under the ids the mods use and its defaults, called by 1.12's callbacks. A stack that 1.7.10 left null is null here.
 */
public class Item107 extends Item implements LegacyItem107 {

    private static final java.util.Set<Class<?>> TOOLTIP_FAILED = java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<>());

    protected String legacyTextureName;
    protected IIcon field_77791_bV;

    /** {@code setTextureName(name)}. */
    public Item func_111206_d(String name) {
        this.legacyTextureName = name;
        return this;
    }

    /** {@code getTextureName()}. */
    public String portium$textureName() {
        return this.legacyTextureName;
    }

    /** Forge 1.7.10's {@code hasEffect(stack, pass)} (the glint, by render pass). */
    public boolean hasEffect(ItemStack stack, int pass) {
        // 1.12's hasEffect is client-only: on a dedicated server (a mod asking there) the stack's enchantments answer.
        if (net.minecraftforge.fml.common.FMLCommonHandler.instance().getSide().isServer()) return stack != null && stack.isItemEnchanted();
        return super.hasEffect(stack);
    }

    /** The game asks the one-argument form; a mod's item answers the two-argument one (which may itself ask the one-argument form of its super). */
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    @Override
    public boolean hasEffect(ItemStack stack) {
        ThreadLocal<Boolean> asking = com.michaelsebero.portium.mods107.shim.ApiShims107.GLINT;
        if (asking.get()) return super.hasEffect(stack);
        asking.set(Boolean.TRUE);
        try {
            return hasEffect(stack, 0);
        } finally {
            asking.set(Boolean.FALSE);
        }
    }

    /** Forge 1.7.10's {@code IPlantable.getPlantType(world, x, y, z)}, for seeds. */
    public net.minecraftforge.common.EnumPlantType getPlantType(net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        Object self = this;
        return self instanceof net.minecraftforge.common.IPlantable ? ((net.minecraftforge.common.IPlantable) self).getPlantType(world, new net.minecraft.util.math.BlockPos(x, y, z))
                : net.minecraftforge.common.EnumPlantType.Plains;
    }

    // ---- 1.7.10's overridable methods, with its defaults ----

    @Override
    public ItemStack func_77659_a(ItemStack stack, World world, EntityPlayer player) {
        return stack;
    }

    @Override
    public boolean func_77648_a(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hx, float hy, float hz) {
        return false;
    }

    @Override
    public boolean onItemUseFirst(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hx, float hy, float hz) {
        return false;
    }

    @Override
    public void func_77624_a(ItemStack stack, EntityPlayer player, List list, boolean advanced) {}

    @Override
    public void func_150895_a(Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(item, 1, 0));
    }

    @Override
    public void func_77615_a(ItemStack stack, World world, EntityPlayer player, int remaining) {}

    @Override
    public ItemStack func_77654_b(ItemStack stack, World world, EntityPlayer player) {
        return stack;
    }

    @Override
    public boolean func_111207_a(ItemStack stack, EntityPlayer player, EntityLivingBase target) {
        return false;
    }

    @Override
    public boolean func_150894_a(ItemStack stack, World world, Block block, int x, int y, int z, EntityLivingBase user) {
        return false;
    }

    @Override
    public IIcon func_77617_a(int damage) {
        return this.field_77791_bV;
    }

    @Override
    public void func_94581_a(IIconRegister register) {
        // 1.7.10's Item.registerIcons: getIconString(), which mods override (Thaumcraft's spawn eggs: "spawn_egg").
        String name = com.michaelsebero.portium.mods107.shim.ApiShims107.iconString(this);
        if (name != null) this.field_77791_bV = register.func_94245_a(name);
    }

    @Override
    public int func_82790_a(ItemStack stack, int pass) {
        return 16777215;
    }

    @Override
    public boolean func_77623_v() {
        return false;
    }

    /** The mod's {@code getItemStackDisplayName} (renamed, see Redirects107.GUARDED). */
    public String portium$displayName(ItemStack stack) {
        return super.getItemStackDisplayName(stack);
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        try {
            return portium$displayName(stack);
        } catch (RuntimeException e) {
            return super.getItemStackDisplayName(stack);
        }
    }

    /** Forge 1.7.10's {@code onBlockStartBreak(stack, x, y, z, player)}. */
    public boolean onBlockStartBreak(ItemStack stack, int x, int y, int z, EntityPlayer player) {
        return false;
    }

    @Override
    public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, EntityPlayer player) {
        return onBlockStartBreak(stack, pos.getX(), pos.getY(), pos.getZ(), player);
    }

    /** {@code getDigSpeed(stack, block)}. */
    public float func_150893_a(ItemStack stack, Block block) {
        return super.getDestroySpeed(stack, block.getDefaultState());
    }

    /** Forge 1.7.10's {@code getDigSpeed(stack, block, meta)}: the vanilla one by default (mods' tools override this). */
    public float getDigSpeed(ItemStack stack, Block block, int meta) {
        return func_150893_a(stack, block);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, IBlockState state) {
        return getDigSpeed(stack, state.getBlock(), state.getBlock().getMetaFromState(state));
    }

    /** 1.7.10's {@code getItemAttributeModifiers()} (no slot: the held item's; a weapon's damage). */
    public com.google.common.collect.Multimap<String, net.minecraft.entity.ai.attributes.AttributeModifier> func_111205_h() {
        return super.getItemAttributeModifiers(net.minecraft.inventory.EntityEquipmentSlot.MAINHAND);
    }

    /** Forge 1.7.10's {@code getAttributeModifiers(stack)}: the held item's, by default {@code getItemAttributeModifiers()}. */
    public com.google.common.collect.Multimap<String, net.minecraft.entity.ai.attributes.AttributeModifier> getAttributeModifiers(ItemStack stack) {
        return func_111205_h();
    }

    @Override
    public com.google.common.collect.Multimap<String, net.minecraft.entity.ai.attributes.AttributeModifier> getItemAttributeModifiers(net.minecraft.inventory.EntityEquipmentSlot slot) {
        return slot == net.minecraft.inventory.EntityEquipmentSlot.MAINHAND ? func_111205_h() : super.getItemAttributeModifiers(slot);
    }

    @Override
    public com.google.common.collect.Multimap<String, net.minecraft.entity.ai.attributes.AttributeModifier> getAttributeModifiers(net.minecraft.inventory.EntityEquipmentSlot slot, ItemStack stack) {
        return slot == net.minecraft.inventory.EntityEquipmentSlot.MAINHAND ? getAttributeModifiers(stack) : super.getAttributeModifiers(slot, stack);
    }

    /** Forge 1.7.10's {@code getIcon(stack, pass, player, using, useRemaining)}: the pass icon by default. */
    public IIcon getIcon(ItemStack stack, int pass, EntityPlayer player, ItemStack using, int useRemaining) {
        return getIcon(stack, pass);
    }

    /** Forge 1.7.10's {@code onUsingTick(stack, player, count)}. */
    public void onUsingTick(ItemStack stack, EntityPlayer player, int count) {}

    @Override
    public void onUsingTick(ItemStack stack, EntityLivingBase user, int count) {
        if (user instanceof EntityPlayer) onUsingTick(stack, (EntityPlayer) user, count);
    }

    /** {@code getIconFromDamageForRenderPass(damage, pass)}. */
    public IIcon func_77618_c(int damage, int pass) {
        return func_77617_a(damage);
    }

    /** Forge 1.7.10's {@code getIcon(stack, pass)}. */
    public IIcon getIcon(ItemStack stack, int pass) {
        return func_77618_c(stack.getItemDamage(), pass);
    }

    /** {@code canHarvestBlock(block)}, 1.7.10's without the stack. */
    public boolean func_150897_b(Block block) {
        return super.canHarvestBlock(block.getDefaultState());
    }

    /** Forge 1.7.10's {@code canHarvestBlock(block, stack)}. */
    public boolean canHarvestBlock(Block block, ItemStack stack) {
        return func_150897_b(block);
    }

    @Override
    public boolean canHarvestBlock(IBlockState state, ItemStack stack) {
        return canHarvestBlock(state.getBlock(), stack);
    }

    /** Forge 1.7.10's {@code isValidArmor(stack, armorType, entity)}. */
    public boolean isValidArmor(ItemStack stack, int armorType, Entity entity) {
        return super.isValidArmor(stack, com.michaelsebero.portium.mods107.shim.ItemShims107.armorSlot(armorType), entity);
    }

    @Override
    public boolean isValidArmor(ItemStack stack, net.minecraft.inventory.EntityEquipmentSlot slot, Entity entity) {
        int type = slot == net.minecraft.inventory.EntityEquipmentSlot.HEAD ? 0 : slot == net.minecraft.inventory.EntityEquipmentSlot.CHEST ? 1
                : slot == net.minecraft.inventory.EntityEquipmentSlot.LEGS ? 2 : slot == net.minecraft.inventory.EntityEquipmentSlot.FEET ? 3 : -1;
        return type >= 0 ? isValidArmor(stack, type, entity) : super.isValidArmor(stack, slot, entity);
    }

    /** (Not a switch: an enum switch makes a synthetic class the adapter's copies, in another package, can't reach.) */
    private static int legacySlot(net.minecraft.inventory.EntityEquipmentSlot slot) {
        return slot == net.minecraft.inventory.EntityEquipmentSlot.HEAD ? 0 : slot == net.minecraft.inventory.EntityEquipmentSlot.CHEST ? 1
                : slot == net.minecraft.inventory.EntityEquipmentSlot.LEGS ? 2 : slot == net.minecraft.inventory.EntityEquipmentSlot.FEET ? 3 : -1;
    }

    /** Forge 1.7.10's {@code getArmorTexture(stack, entity, slot, type)}: the slot a number, 0 the helmet. */
    @Nullable
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return null;
    }

    @Nullable
    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, net.minecraft.inventory.EntityEquipmentSlot slot, String type) {
        int legacy = legacySlot(slot);
        String texture = legacy < 0 ? null : getArmorTexture(stack, entity, legacy, type);
        return texture != null ? texture : super.getArmorTexture(stack, entity, slot, type);
    }

    /** Forge 1.7.10's {@code getArmorModel(entity, stack, slot)}: drawn while the 1.7.10 mods' drawing is on. */
    @Nullable
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    public net.minecraft.client.model.ModelBiped getArmorModel(EntityLivingBase entity, ItemStack stack, int slot) {
        return null;
    }

    @Nullable
    @Override
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    public net.minecraft.client.model.ModelBiped getArmorModel(EntityLivingBase entity, ItemStack stack, net.minecraft.inventory.EntityEquipmentSlot slot, net.minecraft.client.model.ModelBiped fallback) {
        if (!com.michaelsebero.portium.mods107.Mods107.rendering()) return null;
        int legacy = legacySlot(slot);
        return legacy < 0 ? null : getArmorModel(entity, stack, legacy);
    }

    /** {@code doesContainerItemLeaveCraftingGrid(stack)}. */
    public boolean func_77630_h(ItemStack stack) {
        return true;
    }

    // ---- 1.12's callbacks, passed to 1.7.10's methods ----

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        ItemStack result = func_77659_a(stack, world, player);
        if (result == null || result.isEmpty()) {
            player.setHeldItem(hand, ItemStack.EMPTY);
            return new ActionResult<>(EnumActionResult.SUCCESS, ItemStack.EMPTY);
        }
        if (result != stack) player.setHeldItem(hand, result);
        return new ActionResult<>(result == stack && result.equals(stack) && !wasUsed(stack) ? EnumActionResult.PASS : EnumActionResult.SUCCESS, result);
    }

    private static boolean wasUsed(ItemStack stack) {
        return false;
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hx, float hy, float hz) {
        ItemStack stack = player.getHeldItem(hand);
        return func_77648_a(stack, player, world, pos.getX(), pos.getY(), pos.getZ(), facing.getIndex(), hx, hy, hz) ? EnumActionResult.SUCCESS : EnumActionResult.PASS;
    }

    @Override
    public EnumActionResult onItemUseFirst(EntityPlayer player, World world, BlockPos pos, EnumFacing facing, float hx, float hy, float hz, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        return onItemUseFirst(stack, player, world, pos.getX(), pos.getY(), pos.getZ(), facing.getIndex(), hx, hy, hz) ? EnumActionResult.SUCCESS : EnumActionResult.PASS;
    }

    @Override
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        // 1.7.10 asked for tooltips only with a player there (1.12 also does while it builds the creative search when the game starts).
        EntityPlayer player = net.minecraft.client.Minecraft.getMinecraft().player;
        if (player == null) return;
        try {
            func_77624_a(stack, player, tooltip, flag.isAdvanced());
        } catch (RuntimeException | LinkageError e) {
            // A gap of Portium's (a missing method is an Error) must not end the thread asking: the integrated server
            // asks for tooltips too, and its thread dying left the game hung (Witchery's markup book).
            if (TOOLTIP_FAILED.add(getClass())) org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").warn("Tooltip of {} failed", getRegistryName(), e);
        }
    }

    @Override
    public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
        if (!isInCreativeTab(tab)) return;
        List<ItemStack> list = new ArrayList<>();
        try {
            func_150895_a(this, tab, list);
        } catch (RuntimeException | LinkageError e) {
            // One item's broken list (a missing member, a registry it reads not filled) mustn't take the tab with it.
            com.michaelsebero.portium.diagnostics.ProblemReport.record("1.7.10 item " + getRegistryName() + ": its creative-tab sub-items", e);
            list.clear();
            list.add(new ItemStack(this));
        }
        for (ItemStack stack : list) if (stack != null && !stack.isEmpty()) items.add(stack);
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityLivingBase user, int timeLeft) {
        if (user instanceof EntityPlayer) func_77615_a(stack, world, (EntityPlayer) user, timeLeft);
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase user) {
        if (!(user instanceof EntityPlayer)) return stack;
        ItemStack result = func_77654_b(stack, world, (EntityPlayer) user);
        return result == null ? ItemStack.EMPTY : result;
    }

    @Override
    public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer player, EntityLivingBase target, EnumHand hand) {
        return func_111207_a(stack, player, target);
    }

    @Override
    public boolean onBlockDestroyed(ItemStack stack, World world, IBlockState state, BlockPos pos, EntityLivingBase user) {
        return func_150894_a(stack, world, state.getBlock(), pos.getX(), pos.getY(), pos.getZ(), user);
    }
}
