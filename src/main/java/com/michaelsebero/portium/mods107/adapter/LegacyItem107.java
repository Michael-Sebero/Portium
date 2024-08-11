package com.michaelsebero.portium.mods107.adapter;

import com.michaelsebero.portium.mods107.api.IIcon;
import com.michaelsebero.portium.mods107.api.IIconRegister;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import java.util.List;

/** The 1.7.10 item methods a mod's item has (Item107, and its copies for items under other game items). */
public interface LegacyItem107 {

    ItemStack func_77659_a(ItemStack stack, World world, EntityPlayer player);

    boolean func_77648_a(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hx, float hy, float hz);

    boolean onItemUseFirst(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hx, float hy, float hz);

    void func_77624_a(ItemStack stack, EntityPlayer player, List list, boolean advanced);

    void func_150895_a(Item item, CreativeTabs tab, List list);

    void func_77615_a(ItemStack stack, World world, EntityPlayer player, int remaining);

    ItemStack func_77654_b(ItemStack stack, World world, EntityPlayer player);

    boolean func_111207_a(ItemStack stack, EntityPlayer player, EntityLivingBase target);

    boolean func_150894_a(ItemStack stack, World world, Block block, int x, int y, int z, EntityLivingBase user);

    IIcon func_77617_a(int damage);

    void func_94581_a(IIconRegister register);

    int func_82790_a(ItemStack stack, int pass);

    boolean func_77623_v();

    /** {@code getIconFromDamageForRenderPass(damage, pass)}: a mod's multi-pass item overrides it. */
    default IIcon func_77618_c(int damage, int pass) {
        return func_77617_a(damage);
    }

    float func_150893_a(ItemStack stack, Block block);

    boolean canHarvestBlock(Block block, ItemStack stack);

    /** {@code setTextureName(name)} and its getter. */
    Item func_111206_d(String name);

    String portium$textureName();
}
