package com.michaelsebero.portium.mods107.adapter;

import com.michaelsebero.portium.mods107.shim.LegacyBlocks107;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.List;
import java.util.Random;

/**
 * What a 1.7.10 mod's blocks extend: 1.7.10's block (with its metadata in the block state, 16 states, as 1.12's own metadata) whose
 * 1.12 callbacks call the 1.7.10 methods the mod overrides.
 */
public class Block107 extends Block107Legacy {

    public Block107(Material material) {
        super(material);
        portium$initState();
    }

    @Override
    public void portium$initState() {
        setDefaultState(this.blockState.getBaseState().withProperty(LegacyBlocks107.META, 0));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, LegacyBlocks107.META);
    }

    /*
     * The block's data value. A block on one of 1.12's blocks with properties of its own (pillars, stairs, slabs:
     * copies of this class that keep their parent's state) has no meta property; its parent's mapping is used.
     */

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getPropertyKeys().contains(LegacyBlocks107.META) ? state.getValue(LegacyBlocks107.META) : super.getMetaFromState(state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().getPropertyKeys().contains(LegacyBlocks107.META)
                ? getDefaultState().withProperty(LegacyBlocks107.META, meta & 15) : super.getStateFromMeta(meta);
    }

    private static int meta(IBlockState state) {
        return state.getPropertyKeys().contains(LegacyBlocks107.META) ? state.getValue(LegacyBlocks107.META) : state.getBlock().getMetaFromState(state);
    }

    // ---- 1.12's callbacks, passed to 1.7.10's methods ----

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        return hand == EnumHand.MAIN_HAND && func_149727_a(world, pos.getX(), pos.getY(), pos.getZ(), player, facing.getIndex(), hitX, hitY, hitZ);
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        func_149689_a(world, pos.getX(), pos.getY(), pos.getZ(), placer, stack);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, net.minecraft.block.Block block, BlockPos from) {
        func_149695_a(world, pos.getX(), pos.getY(), pos.getZ(), block);
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        func_149726_b(world, pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        func_149749_a(world, pos.getX(), pos.getY(), pos.getZ(), this, meta(state));
        super.breakBlock(world, pos, state);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        func_149674_a(world, pos.getX(), pos.getY(), pos.getZ(), random);
    }

    @Override
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        func_149734_b(world, pos.getX(), pos.getY(), pos.getZ(), random);
    }

    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        func_149670_a(world, pos.getX(), pos.getY(), pos.getZ(), entity);
    }

    @Override
    public void onEntityWalk(World world, BlockPos pos, Entity entity) {
        func_149724_b(world, pos.getX(), pos.getY(), pos.getZ(), entity);
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return func_149742_c(world, pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
        return func_149707_d(world, pos.getX(), pos.getY(), pos.getZ(), side.getIndex());
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta, EntityLivingBase placer, EnumHand hand) {
        return getStateFromMeta(func_149660_a(world, pos.getX(), pos.getY(), pos.getZ(), facing.getIndex(), hitX, hitY, hitZ, meta));
    }

    @Override
    public int damageDropped(IBlockState state) {
        return func_149692_a(meta(state));
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return func_149650_a(meta(state), random, fortune);
    }

    // quantityDropped(random) and quantityDroppedWithBonus(fortune, random) have 1.7.10's ids and shapes in 1.12
    // (func_149745_a, func_149679_a): 1.7.10's overrides are 1.12's, so there's no bridge (one would call itself).

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess access, BlockPos pos, IBlockState state, int fortune) {
        if (access instanceof World) drops.addAll(getDrops((World) access, pos.getX(), pos.getY(), pos.getZ(), meta(state), fortune));
        else super.getDrops(drops, access, pos, state, fortune);
    }

    @Override
    public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state, TileEntity te, ItemStack stack) {
        func_149636_a(world, player, pos.getX(), pos.getY(), pos.getZ(), meta(state));
        super.harvestBlock(world, player, pos, state, te, stack);
    }

    @Override
    public void onBlockHarvested(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        func_149681_a(world, pos.getX(), pos.getY(), pos.getZ(), meta(state), player);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        func_149719_a(source, pos.getX(), pos.getY(), pos.getZ());
        return legacyBounds();
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB entityBox, List<AxisAlignedBB> list, Entity entity, boolean actual) {
        // 1.12's entity box and the list are in world coordinates, as 1.7.10's mask and boxes were.
        java.util.ArrayList<AxisAlignedBB> boxes = new java.util.ArrayList<>();
        func_149743_a(world, pos.getX(), pos.getY(), pos.getZ(), entityBox, boxes, entity);
        for (AxisAlignedBB box : boxes) {
            if (box != null && entityBox.intersects(box)) list.add(box);
        }
    }

    /** 1.7.10's render type of the game class the block is built on: bushes, reeds and webs drew as crossed squares (1). */
    @Override
    protected int portium$gameRenderType() {
        Object self = this;
        return self instanceof net.minecraft.block.BlockBush || self instanceof net.minecraft.block.BlockReed || self instanceof net.minecraft.block.BlockWeb ? 1 : 0;
    }

    /** The game class's opacity and full-cube answers (through the copies' super: BlockBush's are no; Block's yes). */
    @Override
    @SuppressWarnings("deprecation")
    protected boolean portium$gameOpaque() {
        return super.isOpaqueCube(getDefaultState());
    }

    @Override
    @SuppressWarnings("deprecation")
    protected boolean portium$gameFullCube() {
        return super.isFullCube(getDefaultState());
    }

    /**
     * 1.7.10's default collision box: the game class's (a 1.7.10 bush, built on 1.12's, has none; a plain block, its
     * bounds). Called through the copies' super, so a mod block on BlockBush gets BlockBush's.
     */
    @Override
    protected AxisAlignedBB portium$gameCollision(World w, int x, int y, int z) {
        // 1.7.10's box is the bounds as they are now: a mod sets them box by box in addCollisionBoxesToList (the
        // crucible's walls). 1.12's answer goes through getBoundingBox, which runs setBlockBoundsBasedOnState first
        // and would turn each of those boxes into the whole block; it's asked only whether the game class has a box.
        AxisAlignedBB bounds = legacyBounds();
        BlockPos pos = new BlockPos(x, y, z);
        // 1.7.10 asked a block for its box where it isn't yet (placing: will it fit?); 1.12's code reads its own
        // properties from the state it's given, so it gets its own default state there, not the air that's there.
        IBlockState there = w.getBlockState(pos);
        AxisAlignedBB box = super.getCollisionBoundingBox(there.getBlock() == this ? there : getDefaultState(), w, pos);
        func_149676_a((float) bounds.minX, (float) bounds.minY, (float) bounds.minZ, (float) bounds.maxX, (float) bounds.maxY, (float) bounds.maxZ);
        return box == null || box == NULL_AABB ? null : bounds.offset(x, y, z);
    }

    /** 1.7.10's collision box ({@code getCollisionBoundingBoxFromPool}, in world coordinates; none for plants, nodes). */
    @Override
    @javax.annotation.Nullable
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (!(world instanceof World)) return super.getCollisionBoundingBox(state, world, pos);
        AxisAlignedBB box = func_149668_a((World) world, pos.getX(), pos.getY(), pos.getZ());
        return box == null ? NULL_AABB : box.offset(-pos.getX(), -pos.getY(), -pos.getZ());
    }

    @Override
    public AxisAlignedBB getSelectedBoundingBox(IBlockState state, World world, BlockPos pos) {
        return func_149633_g(world, pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return func_149662_c();
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return func_149686_d();
    }

    @Override
    public boolean isNormalCube(IBlockState state, IBlockAccess world, BlockPos pos) {
        return isNormalCube(world, pos.getX(), pos.getY(), pos.getZ());
    }

    /**
     * A model to 1.12 (it draws the block's model, or, for a 1.7.10 block drawn by its own code, LegacyBlockRendering107
     * draws it in the model's place), unless 1.7.10 had it drawn by nothing (-1).
     */
    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return func_149645_b() == -1 ? EnumBlockRenderType.INVISIBLE : EnumBlockRenderType.MODEL;
    }

    /** A block drawn by its own code is drawn in the layer of its 1.7.10 render pass (0: cutout, 1: translucent); others as 1.12 has them. */
    @Override
    public boolean canRenderInLayer(IBlockState state, net.minecraft.util.BlockRenderLayer layer) {
        int type = func_149645_b();
        if (type != 0 && type != -1 && com.michaelsebero.portium.mods107.Mods107.rendering()) {
            return layer == (func_149701_w() == 1 ? net.minecraft.util.BlockRenderLayer.TRANSLUCENT : net.minecraft.util.BlockRenderLayer.CUTOUT_MIPPED);
        }
        // A plain block: 1.7.10 drew render pass 0 with the alpha test on (leaves' holes cut out), pass 1 blended.
        if (func_149701_w() == 1) return layer == net.minecraft.util.BlockRenderLayer.TRANSLUCENT;
        // (An opaque one in its class's layer: SOLID, or a 1.12 game class's own, a bush's CUTOUT.)
        return func_149662_c() ? super.canRenderInLayer(state, layer) : layer == net.minecraft.util.BlockRenderLayer.CUTOUT_MIPPED;
    }

    @Override
    public int getLightValue(IBlockState state) {
        return func_149750_m();
    }

    @Override
    public int getLightOpacity(IBlockState state) {
        return func_149717_k();
    }

    /**
     * Forge's light by position: 1.7.10's {@code getLightValue(world, x, y, z)}, which a mod overrides for light that
     * depends on the block's data (nitor is one data value of Thaumcraft's air block).
     */
    @Override
    public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (world == null || pos == null || !LightGuard107.enter(0)) return func_149750_m();
        try {
            return getLightValue(world, pos.getX(), pos.getY(), pos.getZ());
        } finally {
            LightGuard107.exit(0);
        }
    }

    /**
     * Forge's light opacity by position: 1.7.10's {@code getLightOpacity(world, x, y, z)}. A block that answers from
     * its tile entity (a warded block, which looks like another) can be asked while the chunk is still setting it, and
     * its lookup asks again: the nested question gets the block's plain answer.
     */
    @Override
    public int getLightOpacity(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (world == null || pos == null || !LightGuard107.enter(1)) return func_149717_k();
        try {
            return getLightOpacity(world, pos.getX(), pos.getY(), pos.getZ());
        } finally {
            LightGuard107.exit(1);
        }
    }


    @Override
    public boolean hasTileEntity(IBlockState state) {
        return hasTileEntity(meta(state));
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return createTileEntity(world, meta(state));
    }

    @Override
    public int quantityDropped(IBlockState state, int fortune, Random random) {
        return quantityDropped(meta(state), fortune, random);
    }

    @Override
    public float getExplosionResistance(World world, BlockPos pos, Entity exploder, net.minecraft.world.Explosion explosion) {
        net.minecraft.util.math.Vec3d at = explosion.getPosition();
        return getExplosionResistance(exploder, world, pos.getX(), pos.getY(), pos.getZ(), at.x, at.y, at.z);
    }

    @Override
    public void onBlockExploded(World world, BlockPos pos, net.minecraft.world.Explosion explosion) {
        onBlockExploded(world, pos.getX(), pos.getY(), pos.getZ(), explosion);
    }

    @Override
    public boolean canEntityDestroy(IBlockState state, IBlockAccess world, BlockPos pos, Entity entity) {
        return canEntityDestroy(world, pos.getX(), pos.getY(), pos.getZ(), entity);
    }

    @Override
    public boolean canConnectRedstone(IBlockState state, IBlockAccess world, BlockPos pos, @javax.annotation.Nullable EnumFacing side) {
        int legacy = side == null || side.getAxis() == EnumFacing.Axis.Y ? -1 : side == EnumFacing.NORTH ? 0 : side == EnumFacing.EAST ? 1 : side == EnumFacing.SOUTH ? 2 : 3;
        return canConnectRedstone(world, pos.getX(), pos.getY(), pos.getZ(), legacy);
    }

    @Override
    public boolean canBeReplacedByLeaves(IBlockState state, IBlockAccess world, BlockPos pos) {
        return canBeReplacedByLeaves(world, pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return func_149740_M();
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        return func_149736_g(world, pos.getX(), pos.getY(), pos.getZ(), 0);
    }

    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    @Override
    public boolean addDestroyEffects(World world, BlockPos pos, net.minecraft.client.particle.ParticleManager manager) {
        return addDestroyEffects(world, pos.getX(), pos.getY(), pos.getZ(), meta(world.getBlockState(pos)), manager);
    }

    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    @Override
    public boolean addHitEffects(IBlockState state, World world, net.minecraft.util.math.RayTraceResult target, net.minecraft.client.particle.ParticleManager manager) {
        return addHitEffects(world, target, manager);
    }

    @Override
    public boolean eventReceived(IBlockState state, World world, BlockPos pos, int id, int param) {
        return func_149696_a(world, pos.getX(), pos.getY(), pos.getZ(), id, param);
    }

    @Override
    public float getBlockHardness(IBlockState state, World world, BlockPos pos) {
        return func_149712_f(world, pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    public void getSubBlocks(CreativeTabs tab, NonNullList<ItemStack> items) {
        java.util.ArrayList<ItemStack> list = new java.util.ArrayList<>();
        func_149666_a(Item.getItemFromBlock(this), tab, list);
        items.addAll(list);
    }

    @Override
    public boolean isSideSolid(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return isSideSolid(world, pos.getX(), pos.getY(), pos.getZ(), com.michaelsebero.portium.mods107.api.ForgeDirection.of(side));
    }

    @Override
    public boolean canSustainPlant(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side, net.minecraftforge.common.IPlantable plant) {
        return canSustainPlant(world, pos.getX(), pos.getY(), pos.getZ(), com.michaelsebero.portium.mods107.api.ForgeDirection.of(side), plant);
    }

    @Override
    public net.minecraft.block.material.EnumPushReaction getPushReaction(IBlockState state) {
        int flag = func_149656_h();
        return flag == 1 ? net.minecraft.block.material.EnumPushReaction.DESTROY : flag == 2 ? net.minecraft.block.material.EnumPushReaction.BLOCK : net.minecraft.block.material.EnumPushReaction.NORMAL;
    }

    @Override
    protected ItemStack getSilkTouchDrop(IBlockState state) {
        return LegacyBlocks107.nn(func_149644_j(meta(state)));
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, net.minecraft.util.math.RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
        return LegacyBlocks107.nn(getPickBlock(target, world, pos.getX(), pos.getY(), pos.getZ()));
    }

    @Override
    public int getFlammability(IBlockAccess world, BlockPos pos, EnumFacing face) {
        return getFlammability(world, pos.getX(), pos.getY(), pos.getZ(), com.michaelsebero.portium.mods107.api.ForgeDirection.of(face));
    }

    @Override
    public int getFireSpreadSpeed(IBlockAccess world, BlockPos pos, EnumFacing face) {
        return getFireSpreadSpeed(world, pos.getX(), pos.getY(), pos.getZ(), com.michaelsebero.portium.mods107.api.ForgeDirection.of(face));
    }

    @Override
    public boolean isFlammable(IBlockAccess world, BlockPos pos, EnumFacing face) {
        return isFlammable(world, pos.getX(), pos.getY(), pos.getZ(), com.michaelsebero.portium.mods107.api.ForgeDirection.of(face));
    }

    @Override
    public boolean isBeaconBase(IBlockAccess world, BlockPos pos, BlockPos beacon) {
        return isBeaconBase(world, pos.getX(), pos.getY(), pos.getZ(), beacon.getX(), beacon.getY(), beacon.getZ());
    }

    @Override
    public boolean canSustainLeaves(IBlockState state, IBlockAccess world, BlockPos pos) {
        return canSustainLeaves(world, pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    public boolean canHarvestBlock(IBlockAccess world, BlockPos pos, EntityPlayer player) {
        return canHarvestBlock(player, meta(world.getBlockState(pos)));
    }

    /** IShearable's, where a copy of this stands on a shearable game block (leaves). */
    public boolean isShearable(ItemStack stack, IBlockAccess world, BlockPos pos) {
        return isShearable(stack, world, pos.getX(), pos.getY(), pos.getZ());
    }

    public List<ItemStack> onSheared(ItemStack stack, IBlockAccess world, BlockPos pos, int fortune) {
        return onSheared(stack, world, pos.getX(), pos.getY(), pos.getZ(), fortune);
    }

    /** IPlantable's, where a copy of this stands on a plantable game block (a bush). */
    public net.minecraftforge.common.EnumPlantType getPlantType(IBlockAccess world, BlockPos pos) {
        return getPlantType(world, pos.getX(), pos.getY(), pos.getZ());
    }

    public IBlockState getPlant(IBlockAccess world, BlockPos pos) {
        return LegacyBlocks107.stateOf(getPlant(world, pos.getX(), pos.getY(), pos.getZ()), getPlantMetadata(world, pos.getX(), pos.getY(), pos.getZ()));
    }

    @Override
    public boolean canProvidePower(IBlockState state) {
        return func_149744_f();
    }

    @Override
    public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return func_149709_b(world, pos.getX(), pos.getY(), pos.getZ(), side.getIndex());
    }

    @Override
    public int getStrongPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return func_149748_c(world, pos.getX(), pos.getY(), pos.getZ(), side.getIndex());
    }

    /*
     * Forge 1.7.10 hooks a mod's block overrides (TC's aura nodes and flux gas: air/replaceable; Witchery's Spanish moss and
     * vines: ladders): 1.12 asks these, which ask the 1.7.10 ones; those default to the game class's (through the copies' super).
     */

    @Override
    public boolean isAir(IBlockState state, IBlockAccess world, BlockPos pos) {
        return isAir(world, pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    protected boolean portium$gameAir(IBlockAccess world, BlockPos pos) {
        return super.isAir(world.getBlockState(pos), world, pos);
    }

    @Override
    public boolean isReplaceable(IBlockAccess world, BlockPos pos) {
        return isReplaceable(world, pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    protected boolean portium$gameReplaceable(IBlockAccess world, BlockPos pos) {
        return super.isReplaceable(world, pos);
    }

    @Override
    public boolean isLadder(IBlockState state, IBlockAccess world, BlockPos pos, EntityLivingBase entity) {
        return isLadder(world, pos.getX(), pos.getY(), pos.getZ(), entity);
    }

    @Override
    protected boolean portium$gameLadder(IBlockAccess world, BlockPos pos, EntityLivingBase entity) {
        return super.isLadder(world.getBlockState(pos), world, pos, entity);
    }

    // ---- More Forge 1.7.10 hooks (leaf decay, torches, crops, beds, look rays, currents, neighbours, silk touch, spawning).

    @Override
    public boolean isLeaves(IBlockState state, IBlockAccess world, BlockPos pos) {
        return isLeaves(world, pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    protected boolean portium$gameLeaves(IBlockAccess world, BlockPos pos) {
        return super.isLeaves(world.getBlockState(pos), world, pos);
    }

    @Override
    public boolean isFoliage(IBlockAccess world, BlockPos pos) {
        return isFoliage(world, pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    protected boolean portium$gameFoliage(IBlockAccess world, BlockPos pos) {
        return super.isFoliage(world, pos);
    }

    @Override
    public float getEnchantPowerBonus(World world, BlockPos pos) {
        return getEnchantPowerBonus(world, pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    protected float portium$gameEnchant(World world, BlockPos pos) {
        return super.getEnchantPowerBonus(world, pos);
    }

    @Override
    public boolean canSilkHarvest(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        return canSilkHarvest(world, player, pos.getX(), pos.getY(), pos.getZ(), meta(state));
    }

    @Override
    @SuppressWarnings("deprecation")
    protected boolean portium$gameSilk(World world, BlockPos pos, int meta, EntityPlayer player) {
        return super.canSilkHarvest(world, pos, getStateFromMeta(meta), player);
    }

    @Override
    public boolean canCreatureSpawn(IBlockState state, IBlockAccess world, BlockPos pos, net.minecraft.entity.EntityLiving.SpawnPlacementType type) {
        net.minecraft.entity.EnumCreatureType kind = type == net.minecraft.entity.EntityLiving.SpawnPlacementType.IN_WATER
                ? net.minecraft.entity.EnumCreatureType.WATER_CREATURE : net.minecraft.entity.EnumCreatureType.MONSTER;
        return canCreatureSpawn(kind, world, pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    protected boolean portium$gameSpawn(IBlockAccess world, BlockPos pos, net.minecraft.entity.EnumCreatureType kind) {
        return super.canCreatureSpawn(world.getBlockState(pos), world, pos, kind == net.minecraft.entity.EnumCreatureType.WATER_CREATURE
                ? net.minecraft.entity.EntityLiving.SpawnPlacementType.IN_WATER : net.minecraft.entity.EntityLiving.SpawnPlacementType.ON_GROUND);
    }

    @Override
    public boolean isWood(IBlockAccess world, BlockPos pos) {
        return isWood(world, pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    protected boolean portium$gameWood(IBlockAccess world, BlockPos pos) {
        return super.isWood(world, pos);
    }

    @Override
    public void beginLeavesDecay(IBlockState state, World world, BlockPos pos) {
        beginLeavesDecay(world, pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    protected void portium$gameDecay(World world, BlockPos pos) {
        super.beginLeavesDecay(world.getBlockState(pos), world, pos);
    }

    @Override
    public boolean canPlaceTorchOnTop(IBlockState state, IBlockAccess world, BlockPos pos) {
        return world instanceof World ? canPlaceTorchOnTop((World) world, pos.getX(), pos.getY(), pos.getZ()) : super.canPlaceTorchOnTop(state, world, pos);
    }

    @Override
    protected boolean portium$gameTorch(IBlockAccess world, BlockPos pos) {
        return super.canPlaceTorchOnTop(world.getBlockState(pos), world, pos);
    }

    @Override
    public boolean isFertile(World world, BlockPos pos) {
        return isFertile(world, pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    protected boolean portium$gameFertile(World world, BlockPos pos) {
        return super.isFertile(world, pos);
    }

    @Override
    public boolean isBed(IBlockState state, IBlockAccess world, BlockPos pos, @javax.annotation.Nullable Entity sleeper) {
        return isBed(world, pos.getX(), pos.getY(), pos.getZ(), sleeper instanceof EntityLivingBase ? (EntityLivingBase) sleeper : null);
    }

    @Override
    protected boolean portium$gameBed(IBlockAccess world, BlockPos pos, @javax.annotation.Nullable Entity sleeper) {
        return super.isBed(world.getBlockState(pos), world, pos, sleeper);
    }

    /*
     * A 1.7.10 bed not built on 1.12's (Witchery's coffin) keeps 1.7.10's bed metadata: direction in bits 0-1, occupied 4,
     * head 8. 1.12's defaults read BlockBed's properties, which it hasn't.
     */

    private boolean portium$gameBedBlock() {
        Object self = this;
        return self instanceof net.minecraft.block.BlockBed;
    }

    @Override
    public EnumFacing getBedDirection(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (portium$gameBedBlock()) return super.getBedDirection(state, world, pos);
        return EnumFacing.byHorizontalIndex(meta(world.getBlockState(pos)) & 3);
    }

    @Override
    public boolean isBedFoot(IBlockAccess world, BlockPos pos) {
        if (portium$gameBedBlock()) return super.isBedFoot(world, pos);
        return (meta(world.getBlockState(pos)) & 8) == 0;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void setBedOccupied(IBlockAccess world, BlockPos pos, EntityPlayer player, boolean occupied) {
        if (portium$gameBedBlock()) {
            super.setBedOccupied(world, pos, player, occupied);
            return;
        }
        if (!(world instanceof World)) return;
        int meta = meta(world.getBlockState(pos));
        ((World) world).setBlockState(pos, getStateFromMeta(occupied ? meta | 4 : meta & ~4), 4);
    }

    @Override
    @javax.annotation.Nullable
    public BlockPos getBedSpawnPosition(IBlockState state, IBlockAccess world, BlockPos pos, @javax.annotation.Nullable EntityPlayer player) {
        if (portium$gameBedBlock()) return super.getBedSpawnPosition(state, world, pos, player);
        if (!(world instanceof World)) return null;
        // A free spot next to the bed: solid ground, two blocks of room (nearest first).
        for (int r = 1; r <= 2; ++r) {
            for (BlockPos each : BlockPos.getAllInBoxMutable(pos.add(-r, -1, -r), pos.add(r, 1, r))) {
                if (Math.max(Math.abs(each.getX() - pos.getX()), Math.abs(each.getZ() - pos.getZ())) != r) continue;
                BlockPos below = each.down();
                if (world.getBlockState(below).isSideSolid(world, below, EnumFacing.UP) && !world.getBlockState(each).getMaterial().isSolid()
                        && !world.getBlockState(each.up()).getMaterial().isSolid()) return each.toImmutable();
            }
        }
        return null;
    }

    @Override
    public boolean canCollideCheck(IBlockState state, boolean hitIfLiquid) {
        return func_149678_a(meta(state), hitIfLiquid);
    }

    @Override
    @SuppressWarnings("deprecation")
    protected boolean portium$gameCollide(int meta, boolean hitIfLiquid) {
        return super.canCollideCheck(getStateFromMeta(meta), hitIfLiquid);
    }

    @Override
    public net.minecraft.util.math.Vec3d modifyAcceleration(World world, BlockPos pos, Entity entity, net.minecraft.util.math.Vec3d motion) {
        net.minecraft.util.math.Vec3d out = new net.minecraft.util.math.Vec3d(motion.x, motion.y, motion.z);
        func_149640_a(world, pos.getX(), pos.getY(), pos.getZ(), entity, out);
        return out;
    }

    @Override
    protected net.minecraft.util.math.Vec3d portium$gameAccel(World world, BlockPos pos, Entity entity, net.minecraft.util.math.Vec3d motion) {
        return super.modifyAcceleration(world, pos, entity, motion);
    }

    @Override
    public void onNeighborChange(IBlockAccess world, BlockPos pos, BlockPos from) {
        onNeighborChange(world, pos.getX(), pos.getY(), pos.getZ(), from.getX(), from.getY(), from.getZ());
    }

    @Override
    protected void portium$gameNeighbor(IBlockAccess world, BlockPos pos, BlockPos from) {
        super.onNeighborChange(world, pos, from);
    }

    /**
     * A 1.7.10 liquid that isn't a 1.12 one (Witchery's brews: water material, metadata only). 1.12 would read BlockLiquid's LEVEL
     * from it when an entity is in it (IllegalArgumentException); 1.7.10 took the metadata as the level.
     */
    @Override
    @javax.annotation.Nullable
    public Boolean isEntityInsideMaterial(IBlockAccess world, BlockPos pos, IBlockState state, Entity entity, double yToTest, Material material, boolean testingHead) {
        Boolean answer = super.isEntityInsideMaterial(world, pos, state, entity, yToTest, material, testingHead);
        if (answer != null || testingHead || state.getMaterial() != material || state.getPropertyKeys().contains(net.minecraft.block.BlockLiquid.LEVEL)) return answer;
        double top = pos.getY() + 1 - net.minecraft.block.BlockLiquid.getLiquidHeightPercent(meta(state));
        return yToTest >= top;
    }
}
