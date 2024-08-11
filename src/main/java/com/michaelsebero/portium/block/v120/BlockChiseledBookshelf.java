package com.michaelsebero.portium.block.v120;

import com.michaelsebero.portium.init.PortiumSoundTypes;
import com.michaelsebero.portium.init.PortiumSounds;

import net.minecraft.block.BlockContainer;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * The chiseled bookshelf (1.20): six books, three to a row, put in or taken out where its front is clicked; a
 * comparator reads the slot last touched. Which slots hold books is the tile entity's (1.12 has 16 meta values for
 * the facing alone), shown through the actual state.
 */
public class BlockChiseledBookshelf extends BlockContainer {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;
    public static final PropertyBool[] SLOTS = new PropertyBool[6];

    static {
        for (int i = 0; i < 6; i++) SLOTS[i] = PropertyBool.create("slot_" + i + "_occupied");
    }

    public BlockChiseledBookshelf() {
        super(Material.WOOD, MapColor.WOOD);
        this.setHardness(1.5F);
        this.setSoundType(PortiumSoundTypes.CHISELED_BOOKSHELF);
        this.setCreativeTab(CreativeTabs.BUILDING_BLOCKS);
        IBlockState state = this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH);
        for (PropertyBool slot : SLOTS) state = state.withProperty(slot, false);
        this.setDefaultState(state);
        this.setHarvestLevel("axe", 0);
    }

    public static boolean isBook(ItemStack stack) {
        Item item = stack.getItem();
        return item == Items.BOOK || item == Items.WRITTEN_BOOK || item == Items.ENCHANTED_BOOK || item == Items.WRITABLE_BOOK || item == Items.KNOWLEDGE_BOOK;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, SLOTS[0], SLOTS[1], SLOTS[2], SLOTS[3], SLOTS[4], SLOTS[5]);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex();
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        TileEntity tile = world instanceof net.minecraft.world.ChunkCache ? ((net.minecraft.world.ChunkCache) world).getTileEntity(pos, net.minecraft.world.chunk.Chunk.EnumCreateEntityType.CHECK)
                : world.getTileEntity(pos);
        if (tile instanceof TileEntityChiseledBookshelf) {
            TileEntityChiseledBookshelf shelf = (TileEntityChiseledBookshelf) tile;
            for (int i = 0; i < 6; i++) state = state.withProperty(SLOTS[i], !shelf.getStackInSlot(i).isEmpty());
        }
        return state;
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.MODEL;
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta, EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState().withProperty(FACING, placer.getHorizontalFacing().getOpposite());
    }

    /** ChiseledBookShelfBlock.getHitSlot from where on the front the click landed. */
    public static int hitSlot(EnumFacing facing, float hitX, float hitY, float hitZ) {
        float x;
        switch (facing) {
            case NORTH: x = 1.0F - hitX; break;
            case SOUTH: x = hitX; break;
            case WEST: x = hitZ; break;
            default: x = 1.0F - hitZ; break;
        }
        int row = hitY >= 0.5F ? 0 : 1;
        int column = x < 0.375F ? 0 : x < 0.6875F ? 1 : 2;
        return column + row * 3;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ) {
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof TileEntityChiseledBookshelf) || side != state.getValue(FACING)) return false;
        TileEntityChiseledBookshelf shelf = (TileEntityChiseledBookshelf) tile;
        int slot = hitSlot(side, hitX, hitY, hitZ);
        ItemStack held = player.getHeldItem(hand);
        if (!shelf.getStackInSlot(slot).isEmpty()) {
            if (!world.isRemote) {
                ItemStack book = shelf.decrStackSize(slot, 1);
                world.playSound(null, pos, book.getItem() == Items.ENCHANTED_BOOK ? PortiumSounds.BLOCK_CHISELED_BOOKSHELF_PICKUP_ENCHANTED
                        : PortiumSounds.BLOCK_CHISELED_BOOKSHELF_PICKUP, SoundCategory.BLOCKS, 1.0F, 1.0F);
                if (!player.inventory.addItemStackToInventory(book)) player.dropItem(book, false);
            }
            return true;
        }
        if (!isBook(held)) return hand == EnumHand.MAIN_HAND;
        if (!world.isRemote) {
            world.playSound(null, pos, held.getItem() == Items.ENCHANTED_BOOK ? PortiumSounds.BLOCK_CHISELED_BOOKSHELF_INSERT_ENCHANTED
                    : PortiumSounds.BLOCK_CHISELED_BOOKSHELF_INSERT, SoundCategory.BLOCKS, 1.0F, 1.0F);
            ItemStack one = held.copy();
            one.setCount(1);
            shelf.setInventorySlotContents(slot, one);
            if (!player.capabilities.isCreativeMode) held.shrink(1);
        }
        return true;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileEntityChiseledBookshelf) {
            InventoryHelper.dropInventoryItems(world, pos, (TileEntityChiseledBookshelf) tile);
            world.updateComparatorOutputLevel(pos, this);
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        TileEntity tile = world.getTileEntity(pos);
        return tile instanceof TileEntityChiseledBookshelf ? ((TileEntityChiseledBookshelf) tile).lastInteractedSlot() + 1 : 0;
    }

    /** It drops itself only to silk touch (1.20's loot table), books aside. */
    @Override
    public int quantityDropped(java.util.Random random) {
        return 0;
    }

    @Override
    protected boolean canSilkHarvest() {
        return true;
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return state.withProperty(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return state.withRotation(mirror.toRotation(state.getValue(FACING)));
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityChiseledBookshelf();
    }
}
