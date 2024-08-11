package com.michaelsebero.portium.mixin.client;

import com.michaelsebero.portium.client.trim.TrimTextures;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.layers.LayerArmorBase;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.20's armour trims (HumanoidArmorLayer.renderTrim): the trim drawn over the armour, before its enchantment glint. */
@Mixin(LayerArmorBase.class)
public abstract class MixinLayerArmorBase<T extends ModelBase> {

    @Shadow @Final private RenderLivingBase<?> renderer;
    @Shadow private float alpha;

    @Shadow
    public abstract T getModelFromSlot(EntityEquipmentSlot slot);

    @Shadow(remap = false)
    protected abstract T getArmorModelHook(EntityLivingBase entity, ItemStack stack, EntityEquipmentSlot slot, T model);

    @Inject(method = "renderArmorLayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;hasEffect()Z"))
    private void portium$renderTrim(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                                    float netHeadYaw, float headPitch, float scale, EntityEquipmentSlot slot, CallbackInfo ci) {
        ItemStack stack = entity.getItemStackFromSlot(slot);
        ResourceLocation trim = TrimTextures.armorTexture(stack, slot == EntityEquipmentSlot.LEGS);
        if (trim == null) return;
        T model = getArmorModelHook(entity, stack, slot, getModelFromSlot(slot));
        this.renderer.bindTexture(trim);
        GlStateManager.color(1.0F, 1.0F, 1.0F, this.alpha);
        model.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
    }
}
