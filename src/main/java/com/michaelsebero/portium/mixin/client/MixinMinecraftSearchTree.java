package com.michaelsebero.portium.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import org.apache.logging.log4j.LogManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The creative search tree is filled with every item's stacks as the game starts, before a 1.16 mod's setup has run: an item
 * of one that reads what its setup makes (a tag) while listing its stacks fails then, which would stop the game starting.
 * Its stacks are left out of the tree, once reported.
 */
@Mixin(Minecraft.class)
public abstract class MixinMinecraftSearchTree {

    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    @Redirect(method = "populateSearchTreeManager", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/item/Item;getSubItems(Lnet/minecraft/creativetab/CreativeTabs;Lnet/minecraft/util/NonNullList;)V"))
    private void portium$safeSubItems(Item item, CreativeTabs tab, NonNullList<ItemStack> stacks) {
        try {
            item.getSubItems(tab, stacks);
        } catch (RuntimeException | LinkageError e) {
            if (REPORTED.add(item.getClass().getName())) {
                LogManager.getLogger("Portium").warn("{} couldn't list its stacks for the search tree yet: {}", item.getClass().getName(), e.toString());
            }
        }
    }
}
