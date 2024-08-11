package com.michaelsebero.portium.mods107.adapter;

import com.michaelsebero.portium.mods107.api.IIcon;
import com.michaelsebero.portium.mods107.api.IIconRegister;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Explosion;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.List;
import java.util.Random;

/**
 * 1.7.10's {@code Block} as its mods see it: the methods and fields they override and call, under the ids they use (1.7.10's SRG ids; the
 * translator keeps those ids for what 1.12 doesn't have), with 1.7.10's defaults. {@link Block107} makes 1.12 call them.
 * Bounds are the block's own fields, set by {@code setBlockBounds}, as in 1.7.10.
 */
public class Block107Legacy extends Block implements LegacyBlock107 {

    @Override
    public void portium$initState() {}

    /** minX, minY, minZ, maxX, maxY, maxZ of 1.7.10's block. */
    protected double field_149759_B;
    protected double field_149760_C;
    protected double field_149754_D;
    protected double field_149755_E = 1.0D;
    protected double field_149756_F = 1.0D;
    protected double field_149757_G = 1.0D;
    /** {@code blockIcon}. */
    protected IIcon field_149761_L;
    protected Material legacyMaterial;
    protected String legacyTextureName;
    protected String legacyUnlocalizedName;

    public Block107Legacy(Material material) {
        super(material);
        this.legacyMaterial = material;
        portium$initMaterial();
    }

    /**
     * What the constructor's field initializers set (a full block's bounds), as a method: a copy of this adapter onto a
     * game class (TraitCopy107) has constructors of its own, which call this instead (logs, bushes and the like had no
     * bounds, so no collision and no outline, without it); the material is the one its constructor gave.
     */
    @Override
    public void portium$initMaterial() {
        this.field_149755_E = 1.0D;
        this.field_149756_F = 1.0D;
        this.field_149757_G = 1.0D;
        if (this.legacyMaterial == null) this.legacyMaterial = getDefaultState().getMaterial();
    }

    /** {@code setBlockBounds(minX, minY, minZ, maxX, maxY, maxZ)}. */
    public void func_149676_a(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
        this.field_149759_B = minX;
        this.field_149760_C = minY;
        this.field_149754_D = minZ;
        this.field_149755_E = maxX;
        this.field_149756_F = maxY;
        this.field_149757_G = maxZ;
    }

    /** The bounds as 1.12's box (relative to the block). */
    protected AxisAlignedBB legacyBounds() {
        return new AxisAlignedBB(this.field_149759_B, this.field_149760_C, this.field_149754_D, this.field_149755_E, this.field_149756_F, this.field_149757_G);
    }

    @Override
    public double portium$bound(int which) {
        switch (which) {
            case 0: return this.field_149759_B;
            case 1: return this.field_149760_C;
            case 2: return this.field_149754_D;
            case 3: return this.field_149755_E;
            case 4: return this.field_149756_F;
            default: return this.field_149757_G;
        }
    }

    @Override
    public String portium$textureName() {
        return this.legacyTextureName;
    }

    @Override
    public void portium$setTextureName(String name) {
        this.legacyTextureName = name;
    }

    /** 1.12's removal goes through 1.7.10's (a mod's block overrides that); its default, the 5-argument form, then 1.12's own. */
    @Override
    public boolean removedByPlayer(net.minecraft.block.state.IBlockState state, net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos,
                                   net.minecraft.entity.player.EntityPlayer player, boolean willHarvest) {
        return removedByPlayer(world, player, pos.getX(), pos.getY(), pos.getZ(), willHarvest);
    }

    /** Forge 1.7.10's {@code removedByPlayer(world, player, x, y, z, willHarvest)}. */
    public boolean removedByPlayer(net.minecraft.world.World world, net.minecraft.entity.player.EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        return removedByPlayer(world, player, x, y, z);
    }

    /** Forge 1.7.10's older {@code removedByPlayer(world, player, x, y, z)}: 1.12's removal. */
    public boolean removedByPlayer(net.minecraft.world.World world, net.minecraft.entity.player.EntityPlayer player, int x, int y, int z) {
        net.minecraft.util.math.BlockPos pos = new net.minecraft.util.math.BlockPos(x, y, z);
        return super.removedByPlayer(world.getBlockState(pos), world, pos, player, false);
    }

    /** 1.7.10's {@code getMixedBrightnessForBlock(world, x, y, z)} (drawing). */
    public int func_149677_c(net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        return com.michaelsebero.portium.mods107.shim.ClientShims107.blockBrightness(this, world, x, y, z);
    }

    /** {@code setBlockBoundsForItemRender()}: 1.7.10's sets the full cube. */
    @Override
    public void func_149683_g() {}

    /** 1.7.10's {@code dropBlockAsItem(world, x, y, z, stack)}: one stack dropped where the block is. */
    protected void func_149642_a(World world, int x, int y, int z, ItemStack stack) {
        if (stack != null && !stack.isEmpty()) spawnAsEntity(world, new BlockPos(x, y, z), stack);
    }

    /** 1.7.10's door {@code func_150014_a(world, x, y, z, open)} (open or shut it). */
    public void func_150014_a(World world, int x, int y, int z, boolean open) {
        com.michaelsebero.portium.mods107.shim.ApiShims107.toggleDoor(this, world, x, y, z, open);
    }

    /** 1.7.10's door {@code func_150015_f(world, x, y, z)} (whether it's open). */
    public boolean func_150015_f(IBlockAccess world, int x, int y, int z) {
        return net.minecraft.block.BlockDoor.isOpen(world, new BlockPos(x, y, z));
    }

    /** 1.7.10's fence {@code canConnectFenceTo(world, x, y, z)}. */
    public boolean func_149826_e(IBlockAccess world, int x, int y, int z) {
        return com.michaelsebero.portium.mods107.shim.ApiShims107.fenceConnects(this, world, x, y, z);
    }

    /** 1.7.10's pressure plate {@code func_150065_e(world, x, y, z)} (the power it gives). */
    protected int func_150065_e(World world, int x, int y, int z) {
        return com.michaelsebero.portium.mods107.shim.ApiShims107.plateStrength(this, world, x, y, z);
    }

    /** {@code setBlockTextureName(name)}. */
    public Block func_149658_d(String name) {
        this.legacyTextureName = name;
        return this;
    }

    // ---- 1.7.10's overridable methods, with its defaults ----

    public boolean func_149727_a(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy, float hz) { return false; }

    public void func_149689_a(World w, int x, int y, int z, EntityLivingBase e, ItemStack s) {}

    public void func_149695_a(World w, int x, int y, int z, Block neighbor) {}

    public void func_149749_a(World w, int x, int y, int z, Block old, int meta) {}

    public void func_149726_b(World w, int x, int y, int z) {}

    public void func_149674_a(World w, int x, int y, int z, Random r) {}

    public void func_149734_b(World w, int x, int y, int z, Random r) {}

    public void func_149670_a(World w, int x, int y, int z, Entity e) {}

    public void func_149724_b(World w, int x, int y, int z, Entity e) {}

    public boolean func_149742_c(World w, int x, int y, int z) {
        return w.getBlockState(new BlockPos(x, y, z)).getBlock().isReplaceable(w, new BlockPos(x, y, z));
    }

    public boolean func_149707_d(World w, int x, int y, int z, int side) { return func_149742_c(w, x, y, z); }

    public boolean func_149718_j(World w, int x, int y, int z) { return true; }

    public int func_149660_a(World w, int x, int y, int z, int side, float hx, float hy, float hz, int meta) { return meta; }

    public int func_149692_a(int meta) { return 0; }

    public Item func_149650_a(int meta, Random r, int fortune) { return Item.getItemFromBlock(this); }

    public int func_149745_a(Random r) { return 1; }

    public int func_149679_a(int fortune, Random r) { return func_149745_a(r); }

    public void func_149636_a(World w, EntityPlayer p, int x, int y, int z, int meta) {}

    public void func_149681_a(World w, int x, int y, int z, int meta, EntityPlayer p) {}

    public void func_149697_b(World w, int x, int y, int z, int meta, int fortune) {}

    public void func_149690_a(World w, int x, int y, int z, int meta, float chance, int fortune) {}

    public void func_149743_a(World w, int x, int y, int z, AxisAlignedBB mask, List list, Entity e) {
        AxisAlignedBB box = func_149668_a(w, x, y, z);
        if (box != null && mask.intersects(box)) list.add(box);
    }

    public AxisAlignedBB func_149668_a(World w, int x, int y, int z) {
        return portium$gameCollision(w, x, y, z);
    }

    /** The collision box of the game class the block is (a bush's: none), in world coordinates; Block107's. */
    protected AxisAlignedBB portium$gameCollision(World w, int x, int y, int z) {
        return legacyBounds().offset(x, y, z);
    }

    public AxisAlignedBB func_149633_g(World w, int x, int y, int z) {
        func_149719_a(w, x, y, z);
        return legacyBounds().offset(x, y, z);
    }

    public void func_149719_a(IBlockAccess w, int x, int y, int z) {}

    public RayTraceResult func_149731_a(World w, int x, int y, int z, Vec3d from, Vec3d to) {
        func_149719_a(w, x, y, z);
        return legacyBounds().calculateIntercept(from.subtract(x, y, z), to.subtract(x, y, z)) == null ? null
                : legacyRayTrace(x, y, z, from, to);
    }

    private RayTraceResult legacyRayTrace(int x, int y, int z, Vec3d from, Vec3d to) {
        RayTraceResult hit = legacyBounds().calculateIntercept(from.subtract(x, y, z), to.subtract(x, y, z));
        return hit == null ? null : new RayTraceResult(new Vec3d(hit.hitVec.x + x, hit.hitVec.y + y, hit.hitVec.z + z), hit.sideHit, new BlockPos(x, y, z));
    }

    /** {@code isOpaqueCube()} and {@code renderAsNormalBlock()}: the game class's own answer by default (a bush's is no). */
    public boolean func_149662_c() { return portium$gameOpaque(); }

    public boolean func_149686_d() { return portium$gameFullCube(); }

    protected boolean portium$gameOpaque() { return true; }

    protected boolean portium$gameFullCube() { return true; }

    /** {@code getRenderType()}: the 1.7.10 game class's by default (a bush's crossed squares). */
    public int func_149645_b() { return portium$gameRenderType(); }

    protected int portium$gameRenderType() { return 0; }

    public boolean func_149637_q() { return this.legacyMaterial.isOpaque() && func_149686_d() && !func_149744_f(); }

    public boolean func_149721_r() { return this.legacyMaterial.blocksMovement() && func_149686_d(); }

    public int func_149750_m() { return this.lightValue; }

    public int func_149717_k() { return this.lightOpacity; }

    public boolean func_149655_b(IBlockAccess w, int x, int y, int z) { return !this.legacyMaterial.blocksMovement(); }

    public float func_149712_f(World w, int x, int y, int z) { return this.blockHardness; }

    public float func_149638_a(Entity e) { return this.blockResistance / 5.0F; }

    public void func_149666_a(Item item, CreativeTabs tab, List list) { list.add(new ItemStack(item, 1, 0)); }

    public boolean func_149696_a(World w, int x, int y, int z, int id, int param) { return false; }

    public Item func_149694_d(World w, int x, int y, int z) { return Item.getItemFromBlock(this); }

    public int func_149643_k(World w, int x, int y, int z) { return func_149692_a(w.getBlockState(new BlockPos(x, y, z)).getBlock().getMetaFromState(w.getBlockState(new BlockPos(x, y, z)))); }

    public boolean func_149716_u() { return false; }

    public boolean func_149744_f() { return false; }

    public int func_149709_b(IBlockAccess w, int x, int y, int z, int side) { return 0; }

    public int func_149748_c(IBlockAccess w, int x, int y, int z, int side) { return 0; }

    public void func_149651_a(IIconRegister register) {
        if (this.legacyTextureName != null) this.field_149761_L = register.func_94245_a(this.legacyTextureName);
    }

    /** {@code getIcon(world, x, y, z, side)}: 1.7.10's took the block's metadata there. */
    public IIcon func_149673_e(IBlockAccess w, int x, int y, int z, int side) {
        return func_149691_a(side, w == null ? 0 : com.michaelsebero.portium.mods107.shim.LegacyBlocks107.meta(w, x, y, z));
    }

    public IIcon func_149691_a(int side, int meta) { return this.field_149761_L; }

    /** {@code getBlockTextureFromSide(side)}. */
    public IIcon func_149733_h(int side) { return func_149691_a(side, 0); }

    public int func_149720_d(IBlockAccess w, int x, int y, int z) { return 16777215; }

    public int func_149741_i(int meta) { return 16777215; }

    public int func_149701_w() { return 0; }

    public boolean func_149646_a(IBlockAccess w, int x, int y, int z, int side) { return true; }

    public boolean func_149653_t() { return this.needsRandomTick; }

    public void func_149723_a(World w, int x, int y, int z, Explosion e) {}

    public void func_149699_a(World w, int x, int y, int z, EntityPlayer p) {}

    public void func_149664_b(World w, int x, int y, int z, int meta) {}

    public void func_149725_f(World w, int x, int y, int z, int meta) {}

    public void func_149714_e(World w, int x, int y, int z, int meta) {}

    public void func_149746_a(World w, int x, int y, int z, Entity e, float dist) {}

    // ---- Forge's hooks that mods override, under their own names ----

    public java.util.ArrayList<ItemStack> getDrops(World w, int x, int y, int z, int meta, int fortune) {
        java.util.ArrayList<ItemStack> drops = new java.util.ArrayList<>();
        int count = quantityDropped(meta, fortune, w.rand);
        for (int i = 0; i < count; i++) {
            Item item = func_149650_a(meta, w.rand, fortune);
            if (item != null) drops.add(new ItemStack(item, 1, func_149692_a(meta)));
        }
        return drops;
    }

    public boolean isAir(IBlockAccess w, int x, int y, int z) { return portium$gameAir(w, new BlockPos(x, y, z)); }

    /** The game class's answers for the Forge hooks below (Block107 asks its super, so a copy on BlockVine gets BlockVine's). */
    protected boolean portium$gameAir(IBlockAccess w, BlockPos pos) { return this.legacyMaterial == Material.AIR; }

    protected boolean portium$gameReplaceable(IBlockAccess w, BlockPos pos) { return this.legacyMaterial.isReplaceable(); }

    protected boolean portium$gameLadder(IBlockAccess w, BlockPos pos, EntityLivingBase e) { return false; }

    public boolean isLeaves(IBlockAccess w, int x, int y, int z) { return portium$gameLeaves(w, new BlockPos(x, y, z)); }

    public boolean isReplaceable(IBlockAccess w, int x, int y, int z) { return portium$gameReplaceable(w, new BlockPos(x, y, z)); }

    public boolean isSideSolid(IBlockAccess w, int x, int y, int z, com.michaelsebero.portium.mods107.api.ForgeDirection side) { return this.legacyMaterial.isOpaque() && func_149686_d(); }

    public int getLightValue(IBlockAccess w, int x, int y, int z) { return func_149750_m(); }

    public int getLightOpacity(IBlockAccess w, int x, int y, int z) { return func_149717_k(); }

    public boolean canSustainPlant(IBlockAccess w, int x, int y, int z, com.michaelsebero.portium.mods107.api.ForgeDirection side, net.minecraftforge.common.IPlantable plant) { return false; }

    public boolean isNormalCube(IBlockAccess w, int x, int y, int z) { return func_149721_r(); }

    public boolean isFoliage(IBlockAccess w, int x, int y, int z) { return portium$gameFoliage(w, new BlockPos(x, y, z)); }

    public boolean isLadder(IBlockAccess w, int x, int y, int z, EntityLivingBase e) { return portium$gameLadder(w, new BlockPos(x, y, z), e); }

    public int getExpDrop(IBlockAccess w, int meta, int fortune) { return 0; }

    public float getEnchantPowerBonus(World w, int x, int y, int z) { return portium$gameEnchant(w, new BlockPos(x, y, z)); }

    public boolean canSilkHarvest(World w, EntityPlayer p, int x, int y, int z, int meta) { return portium$gameSilk(w, new BlockPos(x, y, z), meta, p); }

    public boolean hasTileEntity(int meta) { return func_149716_u(); }

    public net.minecraft.tileentity.TileEntity createTileEntity(World w, int meta) {
        return this instanceof net.minecraft.block.ITileEntityProvider ? ((net.minecraft.block.ITileEntityProvider) this).createNewTileEntity(w, meta) : null;
    }

    public int quantityDropped(int meta, int fortune, Random r) { return func_149679_a(fortune, r); }

    public float getExplosionResistance(Entity exploder, World w, int x, int y, int z, double ex, double ey, double ez) { return func_149638_a(exploder); }

    public void onBlockExploded(World w, int x, int y, int z, Explosion explosion) {
        w.setBlockToAir(new BlockPos(x, y, z));
        func_149723_a(w, x, y, z, explosion);
    }

    public boolean canEntityDestroy(IBlockAccess w, int x, int y, int z, Entity e) {
        return !(e instanceof net.minecraft.entity.boss.EntityDragon) && !(e instanceof net.minecraft.entity.boss.EntityWither);
    }

    public boolean canCreatureSpawn(net.minecraft.entity.EnumCreatureType type, IBlockAccess w, int x, int y, int z) { return portium$gameSpawn(w, new BlockPos(x, y, z), type); }

    /** Forge 1.7.10's {@code canConnectRedstone}: the side is -1 (up), 0 north, 1 east, 2 south, 3 west. */
    public boolean canConnectRedstone(IBlockAccess w, int x, int y, int z, int side) { return func_149744_f() && side != -1; }

    public boolean canBeReplacedByLeaves(IBlockAccess w, int x, int y, int z) { return !func_149662_c(); }

    public ItemStack getPickBlock(RayTraceResult target, World w, int x, int y, int z) {
        Item item = func_149694_d(w, x, y, z);
        return item == null ? null : new ItemStack(item, 1, func_149643_k(w, x, y, z));
    }

    public int getFlammability(IBlockAccess w, int x, int y, int z, com.michaelsebero.portium.mods107.api.ForgeDirection face) { return net.minecraft.init.Blocks.FIRE.getFlammability(this); }

    public int getFireSpreadSpeed(IBlockAccess w, int x, int y, int z, com.michaelsebero.portium.mods107.api.ForgeDirection face) { return net.minecraft.init.Blocks.FIRE.getEncouragement(this); }

    public boolean isFlammable(IBlockAccess w, int x, int y, int z, com.michaelsebero.portium.mods107.api.ForgeDirection face) { return getFlammability(w, x, y, z, face) > 0; }

    public boolean isBeaconBase(IBlockAccess w, int x, int y, int z, int bx, int by, int bz) { return false; }

    public boolean canSustainLeaves(IBlockAccess w, int x, int y, int z) { return false; }

    public boolean canHarvestBlock(EntityPlayer p, int meta) { return net.minecraftforge.common.ForgeHooks.canHarvestBlock(this, p, p.world, new BlockPos(p)); }

    /** Forge 1.7.10's shearing (for a block that is shearable): by coordinates. */
    public boolean isShearable(ItemStack stack, IBlockAccess w, int x, int y, int z) { return this instanceof net.minecraftforge.common.IShearable; }

    public java.util.ArrayList<ItemStack> onSheared(ItemStack stack, IBlockAccess w, int x, int y, int z, int fortune) {
        java.util.ArrayList<ItemStack> list = new java.util.ArrayList<>();
        list.add(new ItemStack(this, 1, getMetaFromState(w.getBlockState(new BlockPos(x, y, z))) & 3));
        return list;
    }

    /** Forge 1.7.10's planting (for a block that is plantable): by coordinates. */
    public net.minecraftforge.common.EnumPlantType getPlantType(IBlockAccess w, int x, int y, int z) { return net.minecraftforge.common.EnumPlantType.Plains; }

    public Block getPlant(IBlockAccess w, int x, int y, int z) { return this; }

    public int getPlantMetadata(IBlockAccess w, int x, int y, int z) { return getMetaFromState(w.getBlockState(new BlockPos(x, y, z))); }

    /** {@code hasComparatorInputOverride()}. */
    public boolean func_149740_M() { return false; }

    /** {@code getComparatorInputOverride(world, x, y, z, side)}. */
    public int func_149736_g(World w, int x, int y, int z, int side) { return 0; }

    /** {@code getMobilityFlag()}: 0 normal, 1 destroyed by pistons, 2 can't be pushed. */
    public int func_149656_h() { return this.legacyMaterial.getPushReaction().ordinal(); }

    /** {@code createStackedBlock(meta)}: the silk touch drop. */
    public ItemStack func_149644_j(int meta) {
        Item item = Item.getItemFromBlock(this);
        return item == null ? null : new ItemStack(item, 1, item.getHasSubtypes() ? meta : 0);
    }

    /** {@code getBlockColor()}. */
    public int func_149635_D() { return 16777215; }

    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    public boolean addDestroyEffects(World w, int x, int y, int z, int meta, net.minecraft.client.particle.ParticleManager effects) { return false; }

    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    public boolean addHitEffects(World w, RayTraceResult target, net.minecraft.client.particle.ParticleManager effects) { return false; }

    // ---- Forge 1.7.10 hooks 1.12 asks with other arguments (Block107 passes them on). Their defaults are the game class's answers
    // (portium$game*: Block107 asks its super, so a copy on BlockLeaves or BlockFluidBase answers as that class).

    public boolean isWood(IBlockAccess w, int x, int y, int z) { return portium$gameWood(w, new BlockPos(x, y, z)); }

    public void beginLeavesDecay(World w, int x, int y, int z) { portium$gameDecay(w, new BlockPos(x, y, z)); }

    public boolean canPlaceTorchOnTop(World w, int x, int y, int z) { return portium$gameTorch(w, new BlockPos(x, y, z)); }

    public boolean isFertile(World w, int x, int y, int z) { return portium$gameFertile(w, new BlockPos(x, y, z)); }

    public boolean isBed(IBlockAccess w, int x, int y, int z, EntityLivingBase sleeper) { return portium$gameBed(w, new BlockPos(x, y, z), sleeper); }

    /** {@code canCollideCheck(meta, hitIfLiquid)}: whether a look ray stops at the block (a gas or a light doesn't). */
    public boolean func_149678_a(int meta, boolean hitIfLiquid) { return portium$gameCollide(meta, hitIfLiquid); }

    /** {@code velocityToAddToEntity(...)}: adds to {@code motion} in place (a current); 1.12 returns a new vector. */
    public void func_149640_a(World w, int x, int y, int z, Entity entity, Vec3d motion) {
        Vec3d out = portium$gameAccel(w, new BlockPos(x, y, z), entity, motion);
        if (out != motion) com.michaelsebero.portium.mods107.shim.LegacyBlocks107.setVec(motion, out.x, out.y, out.z);
    }

    public void onNeighborChange(IBlockAccess w, int x, int y, int z, int fromX, int fromY, int fromZ) {
        portium$gameNeighbor(w, new BlockPos(x, y, z), new BlockPos(fromX, fromY, fromZ));
    }

    protected boolean portium$gameLeaves(IBlockAccess w, BlockPos pos) { return false; }

    protected boolean portium$gameFoliage(IBlockAccess w, BlockPos pos) { return false; }

    protected float portium$gameEnchant(World w, BlockPos pos) { return 0.0F; }

    protected boolean portium$gameSilk(World w, BlockPos pos, int meta, EntityPlayer p) { return func_149686_d() && !func_149716_u(); }

    protected boolean portium$gameSpawn(IBlockAccess w, BlockPos pos, net.minecraft.entity.EnumCreatureType type) { return true; }

    protected boolean portium$gameWood(IBlockAccess w, BlockPos pos) { return false; }

    protected void portium$gameDecay(World w, BlockPos pos) {}

    protected boolean portium$gameTorch(IBlockAccess w, BlockPos pos) { return false; }

    protected boolean portium$gameFertile(World w, BlockPos pos) { return false; }

    protected boolean portium$gameBed(IBlockAccess w, BlockPos pos, @javax.annotation.Nullable Entity sleeper) { return false; }

    protected boolean portium$gameCollide(int meta, boolean hitIfLiquid) { return true; }

    protected Vec3d portium$gameAccel(World w, BlockPos pos, Entity entity, Vec3d motion) { return motion; }

    protected void portium$gameNeighbor(IBlockAccess w, BlockPos pos, BlockPos from) {}
}
