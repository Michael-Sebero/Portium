package com.michaelsebero.portium.inventory;

import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.init.PortiumItems;
import com.michaelsebero.portium.init.PortiumSounds;
import com.michaelsebero.portium.item.ItemSmithingTemplate;
import com.michaelsebero.portium.item.trim.ArmorTrims;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.InventoryCraftResult;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * 1.20's smithing table (SmithingMenu): a template, a base and an addition. The netherite upgrade template turns
 * diamond gear into netherite with a netherite ingot (1.16's upgrade, which needed no template); a trim template puts
 * its pattern in the addition's material on a piece of armour.
 */
public class ContainerSmithing extends Container {

    public static final int TEMPLATE = 0, BASE = 1, ADDITION = 2, RESULT = 3;
    private static final Map<Item, Item> UPGRADES = new IdentityHashMap<>();

    private final InventoryBasic inputs = new InventoryBasic("Smithing", false, 3) {
        @Override
        public void markDirty() {
            super.markDirty();
            onCraftMatrixChanged(this);
        }
    };
    private final InventoryCraftResult result = new InventoryCraftResult();
    private final World world;
    private final BlockPos pos;

    public ContainerSmithing(InventoryPlayer player, World world, BlockPos pos) {
        this.world = world;
        this.pos = pos;
        addSlotToContainer(new Slot(this.inputs, TEMPLATE, 8, 48) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return stack.getItem() instanceof ItemSmithingTemplate;
            }
        });
        addSlotToContainer(new Slot(this.inputs, BASE, 26, 48));
        addSlotToContainer(new Slot(this.inputs, ADDITION, 44, 48));
        addSlotToContainer(new Slot(this.result, RESULT, 98, 48) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return false;
            }

            @Override
            public ItemStack onTake(EntityPlayer taker, ItemStack stack) {
                stack.onCrafting(taker.world, taker, stack.getCount());
                if (taker instanceof net.minecraft.entity.player.EntityPlayerMP) craftedTrigger((net.minecraft.entity.player.EntityPlayerMP) taker);
                inputs.decrStackSize(TEMPLATE, 1);
                inputs.decrStackSize(BASE, 1);
                inputs.decrStackSize(ADDITION, 1);
                if (!world.isRemote && PortiumSounds.BLOCK_SMITHING_TABLE_USE != null) {
                    world.playSound(null, ContainerSmithing.this.pos, PortiumSounds.BLOCK_SMITHING_TABLE_USE, SoundCategory.BLOCKS, 1.0F,
                            world.rand.nextFloat() * 0.1F + 0.9F);
                }
                return super.onTake(taker, stack);
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) addSlotToContainer(new Slot(player, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
        }
        for (int column = 0; column < 9; column++) addSlotToContainer(new Slot(player, column, 8 + column * 18, 142));
    }

    /** The netherite piece a diamond one becomes, or null. */
    @Nullable
    public static Item upgrade(Item item) {
        if (UPGRADES.isEmpty() && PortiumItems.NETHERITE_INGOT != null) {
            UPGRADES.put(Items.DIAMOND_SWORD, PortiumItems.NETHERITE_SWORD);
            UPGRADES.put(Items.DIAMOND_PICKAXE, PortiumItems.NETHERITE_PICKAXE);
            UPGRADES.put(Items.DIAMOND_AXE, PortiumItems.NETHERITE_AXE);
            UPGRADES.put(Items.DIAMOND_SHOVEL, PortiumItems.NETHERITE_SHOVEL);
            UPGRADES.put(Items.DIAMOND_HOE, PortiumItems.NETHERITE_HOE);
            UPGRADES.put(Items.DIAMOND_HELMET, PortiumItems.NETHERITE_HELMET);
            UPGRADES.put(Items.DIAMOND_CHESTPLATE, PortiumItems.NETHERITE_CHESTPLATE);
            UPGRADES.put(Items.DIAMOND_LEGGINGS, PortiumItems.NETHERITE_LEGGINGS);
            UPGRADES.put(Items.DIAMOND_BOOTS, PortiumItems.NETHERITE_BOOTS);
        }
        return UPGRADES.get(item);
    }

    public ItemStack getTemplate() {
        return this.inputs.getStackInSlot(TEMPLATE);
    }

    @Override
    public void onCraftMatrixChanged(IInventory inventory) {
        super.onCraftMatrixChanged(inventory);
        if (inventory == this.inputs) {
            this.result.setInventorySlotContents(0, resultFor(this.inputs.getStackInSlot(TEMPLATE), this.inputs.getStackInSlot(BASE),
                    this.inputs.getStackInSlot(ADDITION)));
        }
    }

    /**
     * 1.20's recipe_crafted, with the id vanilla's recipe has: {@code <template>_smithing_trim} for a trim,
     * {@code netherite_<piece>_smithing} for an upgrade.
     */
    private void craftedTrigger(net.minecraft.entity.player.EntityPlayerMP player) {
        ItemStack template = this.inputs.getStackInSlot(TEMPLATE);
        ItemStack base = this.inputs.getStackInSlot(BASE);
        java.util.List<ItemStack> used = new java.util.ArrayList<>();
        for (ItemStack stack : new ItemStack[] {template, base, this.inputs.getStackInSlot(ADDITION)}) {
            if (!stack.isEmpty()) used.add(stack.copy());
        }
        String recipe;
        if (template.getItem() instanceof ItemSmithingTemplate && ((ItemSmithingTemplate) template.getItem()).getPattern() != null) {
            recipe = "minecraft:" + template.getItem().getRegistryName().getPath() + "_smithing_trim";
        } else {
            Item upgraded = upgrade(base.getItem());
            if (upgraded == null || upgraded.getRegistryName() == null) return;
            recipe = "minecraft:" + upgraded.getRegistryName().getPath() + "_smithing";
        }
        com.michaelsebero.portium.advancements.ModernTriggerEvents.recipeCrafted(player, new net.minecraft.util.ResourceLocation(recipe), used);
    }

    /** 1.20's SmithingTransformRecipe and SmithingTrimRecipe. */
    public static ItemStack resultFor(ItemStack template, ItemStack base, ItemStack addition) {
        // With templates switched off, 1.16's upgrade (no template) stays.
        if (template.isEmpty() && com.michaelsebero.portium.init.Content120.TEMPLATES.isEmpty() && !base.isEmpty()
                && addition.getItem() == PortiumItems.NETHERITE_INGOT && upgrade(base.getItem()) != null) {
            ItemStack made = new ItemStack(upgrade(base.getItem()));
            if (base.hasTagCompound()) made.setTagCompound(base.getTagCompound().copy());
            made.setItemDamage(base.getItemDamage());
            return made;
        }
        if (template.isEmpty() || base.isEmpty() || addition.isEmpty() || !(template.getItem() instanceof ItemSmithingTemplate)) return ItemStack.EMPTY;
        String pattern = ((ItemSmithingTemplate) template.getItem()).getPattern();
        if (pattern == null) {
            if (addition.getItem() != PortiumItems.NETHERITE_INGOT) return ItemStack.EMPTY;
            Item upgraded = upgrade(base.getItem());
            if (upgraded == null) return ItemStack.EMPTY;
            ItemStack made = new ItemStack(upgraded);
            if (base.hasTagCompound()) made.setTagCompound(base.getTagCompound().copy());
            made.setItemDamage(base.getItemDamage());
            return made;
        }
        ArmorTrims.Material material = ArmorTrims.Material.of(addition);
        if (material == null || !(base.getItem() instanceof ItemArmor)) return ItemStack.EMPTY;
        if (pattern.equals(ArmorTrims.pattern(base)) && material == ArmorTrims.material(base)) return ItemStack.EMPTY;
        return ArmorTrims.withTrim(base, pattern, material);
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return this.world.getBlockState(this.pos).getBlock() == PortiumBlocks.SMITHING_TABLE
                && player.getDistanceSq(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        if (!this.world.isRemote) clearContainer(player, this.world, this.inputs);
    }

    /** Which input slot a stack moved in from the inventory goes to, or -1 (1.20's SmithingMenu.findSlotToQuickMoveTo). */
    private int slotFor(ItemStack stack) {
        if (stack.getItem() instanceof ItemSmithingTemplate) return TEMPLATE;
        if (stack.getItem() instanceof ItemArmor || upgrade(stack.getItem()) != null) return BASE;
        if (ArmorTrims.Material.of(stack) != null) return ADDITION;
        return -1;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = this.inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();
        if (index == RESULT) {
            if (!mergeItemStack(stack, 4, 40, true)) return ItemStack.EMPTY;
            slot.onSlotChange(stack, original);
        } else if (index < RESULT) {
            if (!mergeItemStack(stack, 4, 40, false)) return ItemStack.EMPTY;
        } else {
            int target = slotFor(stack);
            if (target >= 0 && mergeItemStack(stack, target, target + 1, false)) {
                // moved
            } else if (index < 31) {
                if (!mergeItemStack(stack, 31, 40, false)) return ItemStack.EMPTY;
            } else if (!mergeItemStack(stack, 4, 31, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.putStack(ItemStack.EMPTY);
        } else {
            slot.onSlotChanged();
        }
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }
}
