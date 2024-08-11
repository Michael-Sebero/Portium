package com.michaelsebero.portium.block.candle;

import com.michaelsebero.portium.init.PortiumSounds;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCake;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/** What candles and candle cakes share: lighting with flint and steel or a fire charge, putting out, flames, cakes. */
@Mod.EventBusSubscriber
public final class Candles {

    /** Things with wicks. */
    public interface Lightable {
        boolean canLight(IBlockState state);

        IBlockState lit(IBlockState state, boolean lit);

        Vec3d[] wicks(IBlockState state);
    }

    static final Map<BlockCandle, BlockCandleCake> CAKES = new HashMap<>();

    static void light(World world, BlockPos pos, IBlockState state, Lightable block) {
        world.setBlockState(pos, block.lit(state, true), 11);
    }

    static void extinguish(World world, BlockPos pos, IBlockState state, Lightable block) {
        world.setBlockState(pos, block.lit(state, false), 11);
        if (world.isRemote) BlockCandle.spawnSmoke(world, pos, block.wicks(state));
        world.playSound(null, pos, PortiumSounds.BLOCK_CANDLE_EXTINGUISH, SoundCategory.BLOCKS, 1.0F, 1.0F);
    }

    /** AbstractCandleBlock.addParticlesAndSound: smoke now and then, a crackle more rarely, and a flame at each wick. */
    static void flames(World world, BlockPos pos, Vec3d[] wicks, Random random) {
        for (Vec3d wick : wicks) {
            double x = pos.getX() + wick.x, y = pos.getY() + wick.y, z = pos.getZ() + wick.z;
            float f = random.nextFloat();
            if (f < 0.3F) {
                world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, x, y, z, 0.0, 0.0, 0.0);
                if (f < 0.17F) {
                    world.playSound(x + 0.5, y + 0.5, z + 0.5, PortiumSounds.BLOCK_CANDLE_AMBIENT, SoundCategory.BLOCKS, 1.0F + random.nextFloat(),
                            random.nextFloat() * 0.7F + 0.3F, false);
                }
            }
            // 1.12 has no small flame: its flame is the nearest.
            world.spawnParticle(EnumParticleTypes.FLAME, x, y, z, 0.0, 0.0, 0.0);
        }
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        IBlockState state = world.getBlockState(pos);
        ItemStack held = event.getItemStack();
        EntityPlayer player = event.getEntityPlayer();
        // Flint and steel and fire charges light wicks rather than setting fire next to them.
        if (state.getBlock() instanceof Lightable && (held.getItem() == Items.FLINT_AND_STEEL || held.getItem() == Items.FIRE_CHARGE)) {
            Lightable block = (Lightable) state.getBlock();
            if (!block.canLight(state)) return;
            event.setCanceled(true);
            event.setCancellationResult(EnumActionResult.SUCCESS);
            if (held.getItem() == Items.FLINT_AND_STEEL) {
                world.playSound(player, pos, SoundEvents.ITEM_FLINTANDSTEEL_USE, SoundCategory.BLOCKS, 1.0F, world.rand.nextFloat() * 0.4F + 0.8F);
                if (!world.isRemote) held.damageItem(1, player);
            } else {
                world.playSound(player, pos, SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.BLOCKS, 1.0F, (world.rand.nextFloat() - world.rand.nextFloat()) * 0.2F + 1.0F);
                if (!player.capabilities.isCreativeMode) held.shrink(1);
            }
            if (!world.isRemote) light(world, pos, state, block);
            player.swingArm(event.getHand());
            return;
        }
        // A candle on a whole cake makes a candle cake.
        if (state.getBlock() == Blocks.CAKE && state.getValue(BlockCake.BITES) == 0 && held.getItem() instanceof ItemBlock) {
            Block block = ((ItemBlock) held.getItem()).getBlock();
            BlockCandleCake cake = block instanceof BlockCandle ? CAKES.get(block) : null;
            if (cake == null) return;
            event.setCanceled(true);
            event.setCancellationResult(EnumActionResult.SUCCESS);
            if (!player.capabilities.isCreativeMode) held.shrink(1);
            world.playSound(player, pos, PortiumSounds.BLOCK_CAKE_ADD_CANDLE, SoundCategory.BLOCKS, 1.0F, 1.0F);
            if (!world.isRemote) world.setBlockState(pos, cake.getDefaultState(), 3);
            player.swingArm(event.getHand());
        }
    }

    private Candles() {}
}
