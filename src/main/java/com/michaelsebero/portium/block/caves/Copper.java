package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.init.PortiumItems;
import com.michaelsebero.portium.init.PortiumSounds;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * 1.17's copper: blocks that weather (copper, exposed, weathered, oxidized) on random ticks, more readily next to
 * copper further along and not at all next to copper behind it ({@code ChangeOverTimeBlock}); waxed with a honeycomb
 * so they stop; scraped back a stage, or unwaxed, with an axe.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class Copper {

    public enum Age { UNAFFECTED, EXPOSED, WEATHERED, OXIDIZED }

    /** A copper block, stairs or slab. Waxed ones keep their age and don't weather. */
    public interface Weathering {
        Age getAge();

        boolean isWaxed();
    }

    private static final Map<Block, Block> NEXT = new HashMap<>();
    private static final Map<Block, Block> PREVIOUS = new HashMap<>();
    private static final Map<Block, Block> WAXED = new HashMap<>();
    private static final Map<Block, Block> UNWAXED = new HashMap<>();

    /** {@code next} is the stage after {@code block} (for slabs, the half and double blocks each). */
    public static void ages(Block block, Block next) {
        NEXT.put(block, next);
        PREVIOUS.put(next, block);
    }

    public static void waxes(Block block, Block waxed) {
        WAXED.put(block, waxed);
        UNWAXED.put(waxed, block);
    }

    /** The same state on another copper block of the same shape (stairs keep facing and half; slabs their half). */
    /** The state one stage less weathered, or null for unaffected and waxed copper. */
    @javax.annotation.Nullable
    public static IBlockState previous(IBlockState state) {
        Block block = PREVIOUS.get(state.getBlock());
        return block == null ? null : convert(state, block);
    }

    /** The unaffected stage of a weathering (unwaxed) copper state, or null if it isn't one. */
    @javax.annotation.Nullable
    public static IBlockState first(IBlockState state) {
        if (!NEXT.containsKey(state.getBlock()) && !PREVIOUS.containsKey(state.getBlock())) return null;
        IBlockState first = state;
        for (IBlockState back = previous(first); back != null; back = previous(first)) first = back;
        return first;
    }

    public static IBlockState convert(IBlockState state, Block to) {
        return to.getStateFromMeta(state.getBlock().getMetaFromState(state));
    }

    /** 1.18.2's ChangeOverTimeBlock.onRandomTick. */
    public static void randomTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (!(state.getBlock() instanceof Weathering)) return;
        Weathering self = (Weathering) state.getBlock();
        if (self.isWaxed() || random.nextFloat() >= 0.05688889F) return;
        Block next = NEXT.get(state.getBlock());
        if (next == null) return;
        int age = self.getAge().ordinal();
        int same = 0, older = 0;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    int distance = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
                    if (distance > 4 || distance == 0) continue;
                    at.setPos(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                    if (!world.isBlockLoaded(at)) continue;
                    Block block = world.getBlockState(at).getBlock();
                    if (!(block instanceof Weathering) || ((Weathering) block).isWaxed()) continue;
                    int other = ((Weathering) block).getAge().ordinal();
                    if (other < age) return;
                    if (other > age) older++;
                    else same++;
                }
            }
        }
        float share = (float) (older + 1) / (float) (older + same + 1);
        float chance = share * share * (self.getAge() == Age.UNAFFECTED ? 0.75F : 1.0F);
        if (random.nextFloat() < chance) world.setBlockState(pos, convert(state, next), 3);
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        IBlockState state = world.getBlockState(pos);
        Block block = state.getBlock();
        if (!(block instanceof Weathering)) return;
        ItemStack stack = event.getItemStack();
        EntityPlayer player = event.getEntityPlayer();
        Block to;
        SoundEvent sound;
        boolean axe = !stack.isEmpty() && stack.getItem().getToolClasses(stack).contains("axe");
        if (PortiumItems.HONEYCOMB != null && stack.getItem() == PortiumItems.HONEYCOMB && WAXED.containsKey(block)) {
            to = WAXED.get(block);
            sound = PortiumSounds.ITEM_HONEYCOMB_WAX_ON;
        } else if (axe && UNWAXED.containsKey(block)) {
            to = UNWAXED.get(block);
            sound = PortiumSounds.ITEM_AXE_WAX_OFF;
        } else if (axe && PREVIOUS.containsKey(block)) {
            to = PREVIOUS.get(block);
            sound = PortiumSounds.ITEM_AXE_SCRAPE;
        } else {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
        world.playSound(player, pos, sound, SoundCategory.BLOCKS, 1.0F, 1.0F);
        player.swingArm(event.getHand());
        if (world.isRemote) return;
        world.setBlockState(pos, convert(state, to), 11);
        if (world instanceof WorldServer) {
            // 1.17 has particles of its own for this (wax on, wax off, scrape); 1.12's nearest.
            EnumParticleTypes particle = sound == PortiumSounds.ITEM_HONEYCOMB_WAX_ON ? EnumParticleTypes.VILLAGER_HAPPY : EnumParticleTypes.CRIT;
            ((WorldServer) world).spawnParticle(particle, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.4, 0.4, 0.4, 0.0);
        }
        if (player.capabilities.isCreativeMode) return;
        if (sound == PortiumSounds.ITEM_HONEYCOMB_WAX_ON) stack.shrink(1);
        else stack.damageItem(1, player);
    }

    private Copper() {}
}
