package com.michaelsebero.portium.client.gui;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.inventory.ContainerSmithing;
import com.michaelsebero.portium.item.ItemSmithingTemplate;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;

/**
 * 1.20.1's SmithingScreen: the template, base and addition slots with their cycling outlines of what fits, the error
 * arrow, and an armour stand showing the result.
 */
public class GuiSmithing extends GuiContainer {

    private static final ResourceLocation TEXTURE = new ResourceLocation(Tags.MOD_ID, "textures/gui/container/smithing_120.png");
    private static final String[] TEMPLATE_ICONS = {"empty_slot_smithing_template_armor_trim", "empty_slot_smithing_template_netherite_upgrade"};
    private static final String[] ARMOR_ICONS = {"empty_armor_slot_helmet", "empty_armor_slot_chestplate", "empty_armor_slot_leggings",
            "empty_armor_slot_boots"};
    private static final String[] UPGRADE_ICONS = {"empty_armor_slot_helmet", "empty_slot_sword", "empty_armor_slot_chestplate", "empty_slot_pickaxe",
            "empty_armor_slot_leggings", "empty_slot_axe", "empty_armor_slot_boots", "empty_slot_hoe", "empty_slot_shovel"};
    private static final String[] MATERIAL_ICONS = {"empty_slot_ingot", "empty_slot_redstone_dust", "empty_slot_lapis_lazuli", "empty_slot_quartz",
            "empty_slot_diamond", "empty_slot_emerald", "empty_slot_amethyst_shard"};
    private static final String[] INGOT_ICON = {"empty_slot_ingot"};

    private final ContainerSmithing container;
    private EntityArmorStand preview;
    private ItemStack shown = ItemStack.EMPTY;

    public GuiSmithing(ContainerSmithing container) {
        super(container);
        this.container = container;
    }

    @Override
    public void initGui() {
        super.initGui();
        this.preview = new EntityArmorStand(this.mc.world) {
            {
                NBTTagCompound tag = new NBTTagCompound();
                tag.setBoolean("ShowArms", true);
                tag.setBoolean("NoBasePlate", true);
                readEntityFromNBT(tag);
            }
        };
        this.preview.renderYawOffset = 210.0F;
        this.preview.rotationPitch = 25.0F;
        this.shown = ItemStack.EMPTY;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        renderHoveredToolTip(mouseX, mouseY);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        this.fontRenderer.drawString(I18n.format("container.portium.upgrade"), 44, 15, 0x404040);
        this.fontRenderer.drawString(this.mc.player.inventory.getDisplayName().getUnformattedText(), 8, this.ySize - 94, 0x404040);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(TEXTURE);
        drawTexturedModalRect(this.guiLeft, this.guiTop, 0, 0, this.xSize, this.ySize);
        ItemStack template = this.container.getTemplate();
        String[] base = null, addition = null;
        if (template.getItem() instanceof ItemSmithingTemplate) {
            boolean upgrade = ((ItemSmithingTemplate) template.getItem()).getPattern() == null;
            base = upgrade ? UPGRADE_ICONS : ARMOR_ICONS;
            addition = upgrade ? INGOT_ICON : MATERIAL_ICONS;
        }
        drawIcon(ContainerSmithing.TEMPLATE, TEMPLATE_ICONS);
        drawIcon(ContainerSmithing.BASE, base);
        drawIcon(ContainerSmithing.ADDITION, addition);
        boolean error = slot(ContainerSmithing.TEMPLATE).getHasStack() && slot(ContainerSmithing.BASE).getHasStack()
                && slot(ContainerSmithing.ADDITION).getHasStack() && !slot(ContainerSmithing.RESULT).getHasStack();
        if (error) {
            this.mc.getTextureManager().bindTexture(TEXTURE);
            drawTexturedModalRect(this.guiLeft + 65, this.guiTop + 46, this.xSize, 0, 28, 21);
        }
        updatePreview(slot(ContainerSmithing.RESULT).getStack());
        GuiInventory.drawEntityOnScreen(this.guiLeft + 141, this.guiTop + 75, 25, -30.0F, -15.0F, this.preview);
    }

    private Slot slot(int index) {
        return this.inventorySlots.getSlot(index);
    }

    /** 1.20's CyclingSlotBackground: what fits an empty slot, one outline every 1.5 seconds. */
    private void drawIcon(int index, String[] icons) {
        Slot slot = slot(index);
        if (icons == null || icons.length == 0 || slot.getHasStack()) return;
        String icon = icons[(int) (this.mc.world.getTotalWorldTime() / 30 % icons.length)];
        this.mc.getTextureManager().bindTexture(new ResourceLocation(Tags.MOD_ID, "textures/items/" + icon + ".png"));
        GlStateManager.enableBlend();
        drawModalRectWithCustomSizedTexture(this.guiLeft + slot.xPos, this.guiTop + slot.yPos, 0, 0, 16, 16, 16, 16);
        GlStateManager.disableBlend();
    }

    private void updatePreview(ItemStack result) {
        if (ItemStack.areItemStacksEqual(result, this.shown)) return;
        this.shown = result.copy();
        for (EntityEquipmentSlot slot : EntityEquipmentSlot.values()) this.preview.setItemStackToSlot(slot, ItemStack.EMPTY);
        if (result.isEmpty()) return;
        if (result.getItem() instanceof ItemArmor) {
            this.preview.setItemStackToSlot(((ItemArmor) result.getItem()).armorType, result.copy());
        } else {
            this.preview.setItemStackToSlot(EntityEquipmentSlot.OFFHAND, result.copy());
        }
    }
}
