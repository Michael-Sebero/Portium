package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.Srg;
import com.michaelsebero.portium.modern.adapter.ModernBlock;
import com.michaelsebero.portium.modern.mc.block.Block$Properties;
import com.michaelsebero.portium.modern.mc.state.StateContainer$Builder;
import com.michaelsebero.portium.modern.mc.util.math.shapes.VoxelShape;
import com.michaelsebero.portium.modern.mc.util.math.shapes.VoxelShapes;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

import java.util.function.Supplier;

/**
 * What a 1.16 mod's {@code FlowingFluidBlock} becomes: a block of a 1.16 fluid (Minecraft 1.16.5's own fluid
 * classes, which 1.12 lacks), with 1.16's level property, no shape, and nothing drawn for the block itself (1.16
 * draws fluids apart from blocks). Forge 1.16's {@code getFluid} returns the fluid.
 */
public class FlowingFluidBlock116 extends ModernBlock {

    @Srg("field_176367_b")
    public static final PropertyInteger LEVEL = BlockLiquid.LEVEL;

    /** The 1.16 fluid's supplier. */
    public final Supplier<?> portium$fluid;

    static {
        // An empty bucket picks up a mod's fluid source here (1.12's only knows its own liquids).
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new Object() {
            @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
            public void onBucket(net.minecraftforge.event.entity.player.FillBucketEvent event) {
                net.minecraft.util.math.RayTraceResult target = event.getTarget();
                if (event.getResult() != net.minecraftforge.fml.common.eventhandler.Event.Result.DEFAULT || target == null
                        || target.typeOfHit != net.minecraft.util.math.RayTraceResult.Type.BLOCK) return;
                // Only the empty bucket: the event fires for full buckets too, which pour (they must not scoop a mod fluid).
                if (event.getEmptyBucket().getItem() != net.minecraft.init.Items.BUCKET) return;
                net.minecraft.world.World world = event.getWorld();
                // The fluid's block has no shape to hit, so the look ray passes through it onto what is behind: the fluid is in front of that face.
                BlockPos pos = target.getBlockPos();
                IBlockState state = world.getBlockState(pos);
                if (!(state.getBlock() instanceof FlowingFluidBlock116)) {
                    pos = pos.offset(target.sideHit);
                    state = world.getBlockState(pos);
                }
                if (!(state.getBlock() instanceof FlowingFluidBlock116) || state.getValue(LEVEL) != 0) return;
                Object fluid = ((FlowingFluidBlock116) state.getBlock()).portium$fluid.get();
                if (!(fluid instanceof com.michaelsebero.portium.modern.mc.fluid.Fluid)) return;
                net.minecraft.item.Item bucket = ((com.michaelsebero.portium.modern.mc.fluid.Fluid) fluid).getFilledBucket();
                if (bucket == null || bucket == net.minecraft.init.Items.AIR) return;
                world.setBlockToAir(pos);
                event.setFilledBucket(new net.minecraft.item.ItemStack(bucket));
                event.setResult(net.minecraftforge.fml.common.eventhandler.Event.Result.ALLOW);
            }
        });
    }

    public FlowingFluidBlock116(Supplier<?> fluid, Block$Properties properties) {
        super(properties);
        this.portium$fluid = fluid;
        setDefaultState(this.blockState.getBaseState().withProperty(LEVEL, 0));
    }

    @Override
    @Srg("func_206840_a")
    protected void fillStateContainer(StateContainer$Builder<Block, IBlockState> builder) {
        builder.add(LEVEL);
    }

    @Override
    @Srg("func_196244_b")
    public VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos) {
        return VoxelShapes.empty();
    }

    @Override
    @SuppressWarnings("deprecation")
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.INVISIBLE;
    }

    @Override
    public boolean canCollideCheck(IBlockState state, boolean hitIfLiquid) {
        return hitIfLiquid && state.getValue(LEVEL) == 0;
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isReplaceable(IBlockAccess world, BlockPos pos) {
        return true;
    }

    /** Forge 1.13's tile entity factory, taking a block reader, which newer blocks override. */
    @javax.annotation.Nullable
    public net.minecraft.tileentity.TileEntity createTileEntity(IBlockState state, net.minecraft.world.IBlockAccess world) {
        return null;
    }

    @javax.annotation.Nullable
    @Override
    public net.minecraft.tileentity.TileEntity createTileEntity(net.minecraft.world.World world, IBlockState state) {
        return createTileEntity(state, (net.minecraft.world.IBlockAccess) world);
    }
}
