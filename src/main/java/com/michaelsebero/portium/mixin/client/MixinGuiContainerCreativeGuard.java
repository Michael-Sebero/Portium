package com.michaelsebero.portium.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.michaelsebero.portium.diagnostics.ProblemReport;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * A mod's creative tab whose icon or item list throws (Witchery's when its items failed to load: its icon reads them)
 * crashed the game as soon as the tab's page was shown. The icon becomes a barrier and the list keeps what it got,
 * and the problem goes in Portium's report once per tab.
 */
@Mixin(GuiContainerCreative.class)
public abstract class MixinGuiContainerCreativeGuard {

    private static final Set<CreativeTabs> PORTIUM$REPORTED = Collections.newSetFromMap(new WeakHashMap<>());

    private static void portium$report(CreativeTabs tab, String what, Throwable e) {
        synchronized (PORTIUM$REPORTED) {
            if (!PORTIUM$REPORTED.add(tab)) return;
        }
        ProblemReport.record("creative tab " + tab.getTabLabel() + " (" + tab.getClass().getName() + "): " + what, e);
    }

    @WrapOperation(method = "drawTab", at = @At(value = "INVOKE", target = "Lnet/minecraft/creativetab/CreativeTabs;getIcon()Lnet/minecraft/item/ItemStack;"))
    private ItemStack portium$safeIcon(CreativeTabs tab, Operation<ItemStack> original) {
        try {
            ItemStack icon = original.call(tab);
            return icon == null ? new ItemStack(Blocks.BARRIER) : icon;
        } catch (RuntimeException | LinkageError e) {
            portium$report(tab, "its icon", e);
            return new ItemStack(Blocks.BARRIER);
        }
    }

    @WrapOperation(method = "setCurrentCreativeTab", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/creativetab/CreativeTabs;displayAllRelevantItems(Lnet/minecraft/util/NonNullList;)V"))
    private void portium$safeList(CreativeTabs tab, NonNullList<ItemStack> items, Operation<Void> original) {
        try {
            original.call(tab, items);
        } catch (RuntimeException | LinkageError e) {
            portium$report(tab, "its items", e);
        }
    }
}
