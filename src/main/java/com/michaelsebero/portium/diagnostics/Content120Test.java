package com.michaelsebero.portium.diagnostics;

import com.michaelsebero.portium.block.v120.BlockChiseledBookshelf;
import com.michaelsebero.portium.block.v120.BlockPitcherCrop;
import com.michaelsebero.portium.block.v120.DecoratedPots;
import com.michaelsebero.portium.block.v120.RecipeDecoratedPot;
import com.michaelsebero.portium.block.v120.TileEntityBrushable;
import com.michaelsebero.portium.block.v120.TileEntityChiseledBookshelf;
import com.michaelsebero.portium.entity.passive.EntityGoat;
import com.michaelsebero.portium.entity.vehicle.EntityBoat120;
import com.michaelsebero.portium.entity.vehicle.EntityChestBoat120;
import com.michaelsebero.portium.handler.Items120;
import com.michaelsebero.portium.init.Content120;
import com.michaelsebero.portium.init.PortiumEntities;
import com.michaelsebero.portium.init.PortiumItems;
import com.michaelsebero.portium.inventory.ContainerSmithing;
import com.michaelsebero.portium.item.ItemGoatHorn;
import com.michaelsebero.portium.item.trim.ArmorTrims;
import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

import java.util.List;
import java.util.Random;
import java.util.function.BiConsumer;

/**
 * The dedicated-server test's checks of 1.20's blocks and items: hanging signs, the chiseled bookshelf, decorated pots,
 * brushing suspicious sand, the sniffer's crops, boats and chest boats, goat horns, smithing (trims and the netherite
 * upgrade), the recovery compass's death record, and 1.20.1's loot tables (fetched from its jar).
 */
final class Content120Test {

    private static final String WHAT = "1.20 blocks and items";

    private final WorldServer world;
    private final BiConsumer<String, String> fail;
    private final FakePlayer player;
    /** 1.20.1's loot tables come out of its jar through AssetMover, on a launch after the first. */
    private static final boolean DATA_120 = new java.io.File("assetmover/assets/portium/vanilla_data_120/data/minecraft/loot_tables/archaeology").isDirectory();

    private Content120Test(WorldServer world, BiConsumer<String, String> fail) {
        this.world = world;
        this.fail = fail;
        this.player = FakePlayerFactory.getMinecraft(world);
    }

    static void run(WorldServer world, BlockPos origin, BiConsumer<String, String> fail, BiConsumer<String, Integer> count) {
        Content120Test test = new Content120Test(world, fail);
        for (BlockPos pos : BlockPos.getAllInBox(origin.add(-4, -2, -4), origin.add(90, 8, 6))) world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
        for (BlockPos pos : BlockPos.getAllInBox(origin.add(-4, -1, -4), origin.add(90, -1, 6))) world.setBlockState(pos, Blocks.STONE.getDefaultState(), 2);
        int checks = 0;
        try {
            checks += test.registered();
            checks += test.hangingSign(origin);
            checks += test.bookshelf(origin.add(6, 0, 0));
            checks += test.pot();
            checks += test.brushing(origin.add(12, 0, 0));
            checks += test.crops(origin.add(18, 0, 0));
            checks += test.boats(origin.add(26, 0, 0));
            checks += test.goatHorn(origin.add(36, 0, 0));
            checks += test.smithing();
            checks += test.lastDeath(origin.add(44, 0, 0));
            checks += test.mobs(origin.add(50, 0, 0), count);
            checks += test.worldGen(origin.add(0, 0, 40), count);
            checks += test.signs(origin.add(-20, 0, 40));
            if (DATA_120) {
                checks += test.lootTables();
            } else {
                count.accept("1.20 loot checks skipped (AssetMover hasn't extracted 1.20.1's data yet)", 1);
            }
        } catch (Throwable e) {
            fail.accept(WHAT, "threw " + e);
            e.printStackTrace();
        }
        count.accept(WHAT, checks);
    }

    /** 1.20's two-sided, re-editable, waxable signs, as a player right-clicks them from either side. */
    private int signs(BlockPos at) {
        int checks = 0;
        net.minecraft.server.MinecraftServer server = this.world.getMinecraftServer();
        if (server == null) return 0;
        net.minecraftforge.common.util.FakePlayer player = net.minecraftforge.common.util.FakePlayerFactory.get((net.minecraft.world.WorldServer) this.world,
                new com.mojang.authlib.GameProfile(java.util.UUID.fromString("5f0e0b1a-1c2d-4e3f-9a8b-7c6d5e4f3a21"), "[PortiumSigns]"));
        if (player.connection == null) {
            new net.minecraft.network.NetHandlerPlayServer(server, new net.minecraft.network.NetworkManager(net.minecraft.network.EnumPacketDirection.SERVERBOUND), player);
        }
        for (BlockPos pos : BlockPos.getAllInBox(at.add(-1, -1, -4), at.add(1, 3, 4))) this.world.setBlockState(pos, pos.getY() < at.getY() ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState(), 2);
        // A standing sign at rotation 0: its front faces south (+z).
        net.minecraft.block.state.IBlockState state = Blocks.STANDING_SIGN.getDefaultState().withProperty(net.minecraft.block.BlockStandingSign.ROTATION, 0);
        this.world.setBlockState(at, state, 2);
        net.minecraft.tileentity.TileEntitySign sign = (net.minecraft.tileentity.TileEntitySign) this.world.getTileEntity(at);
        com.michaelsebero.portium.block.sign.SignSides.Sided sides = (com.michaelsebero.portium.block.sign.SignSides.Sided) sign;
        BlockPos southOf = at.south(3);
        BlockPos northOf = at.north(3);
        // Red dye from behind colours the back only.
        player.setLocationAndAngles(northOf.getX() + 0.5, northOf.getY(), northOf.getZ() + 0.5, 0.0F, 0.0F);
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(net.minecraft.init.Items.DYE, 1, net.minecraft.item.EnumDyeColor.RED.getDyeDamage()));
        Blocks.STANDING_SIGN.onBlockActivated(this.world, at, state, player, EnumHand.MAIN_HAND, net.minecraft.util.EnumFacing.NORTH, 0.5F, 0.5F, 0.5F);
        checks++;
        if (sides.portium$getBackColor() != net.minecraft.item.EnumDyeColor.RED || ((com.michaelsebero.portium.block.sign.IDyedSign) sign).portium$getColor() != net.minecraft.item.EnumDyeColor.BLACK) {
            fail("red dye from behind a sign: back " + sides.portium$getBackColor() + ", front " + ((com.michaelsebero.portium.block.sign.IDyedSign) sign).portium$getColor());
        }
        // An empty hand from behind edits the back; the text sent goes there.
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        Blocks.STANDING_SIGN.onBlockActivated(this.world, at, state, player, EnumHand.MAIN_HAND, net.minecraft.util.EnumFacing.NORTH, 0.5F, 0.5F, 0.5F);
        checks++;
        if (!sides.portium$isEditingBack() || sign.getPlayer() != player || !sign.getIsEditable()) fail("right-clicking a sign from behind didn't open its back for editing");
        this.signText(player, at, "Back", "Two");
        checks++;
        if (!"Back".equals(sides.portium$getBackText()[0].getUnformattedText()) || !sign.signText[0].getUnformattedText().isEmpty() || sign.getIsEditable()) {
            fail("text edited from behind: back '" + sides.portium$getBackText()[0].getUnformattedText() + "', front '" + sign.signText[0].getUnformattedText()
                    + "', still editable " + sign.getIsEditable());
        }
        // From the front it edits the front, any time (1.12: only when placed).
        player.setLocationAndAngles(southOf.getX() + 0.5, southOf.getY(), southOf.getZ() + 0.5, 180.0F, 0.0F);
        Blocks.STANDING_SIGN.onBlockActivated(this.world, at, state, player, EnumHand.MAIN_HAND, net.minecraft.util.EnumFacing.SOUTH, 0.5F, 0.5F, 0.5F);
        this.signText(player, at, "Front", "");
        checks++;
        if (!"Front".equals(sign.signText[0].getUnformattedText()) || !"Back".equals(sides.portium$getBackText()[0].getUnformattedText())) {
            fail("re-editing a sign's front: front '" + sign.signText[0].getUnformattedText() + "', back '" + sides.portium$getBackText()[0].getUnformattedText() + "'");
        }
        // Saved and read back as 1.20 keeps it.
        net.minecraft.tileentity.TileEntitySign copy = new net.minecraft.tileentity.TileEntitySign();
        copy.readFromNBT(sign.writeToNBT(new net.minecraft.nbt.NBTTagCompound()));
        com.michaelsebero.portium.block.sign.SignSides.Sided copySides = (com.michaelsebero.portium.block.sign.SignSides.Sided) copy;
        checks++;
        if (!"Two".equals(copySides.portium$getBackText()[1].getUnformattedText()) || copySides.portium$getBackColor() != net.minecraft.item.EnumDyeColor.RED) {
            fail("a sign's back text or colour didn't survive saving");
        }
        // Honeycomb waxes it: no more dye, no more editing.
        if (PortiumItems.HONEYCOMB != null) {
            player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(PortiumItems.HONEYCOMB));
            Blocks.STANDING_SIGN.onBlockActivated(this.world, at, state, player, EnumHand.MAIN_HAND, net.minecraft.util.EnumFacing.SOUTH, 0.5F, 0.5F, 0.5F);
            player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(net.minecraft.init.Items.DYE, 1, net.minecraft.item.EnumDyeColor.BLUE.getDyeDamage()));
            Blocks.STANDING_SIGN.onBlockActivated(this.world, at, state, player, EnumHand.MAIN_HAND, net.minecraft.util.EnumFacing.SOUTH, 0.5F, 0.5F, 0.5F);
            player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
            Blocks.STANDING_SIGN.onBlockActivated(this.world, at, state, player, EnumHand.MAIN_HAND, net.minecraft.util.EnumFacing.SOUTH, 0.5F, 0.5F, 0.5F);
            checks++;
            if (!sides.portium$isWaxed() || ((com.michaelsebero.portium.block.sign.IDyedSign) sign).portium$getColor() != net.minecraft.item.EnumDyeColor.BLACK || sign.getIsEditable()) {
                fail("a waxed sign: waxed " + sides.portium$isWaxed() + ", front colour " + ((com.michaelsebero.portium.block.sign.IDyedSign) sign).portium$getColor()
                        + ", editable " + sign.getIsEditable());
            }
        }
        this.world.setBlockToAir(at);
        return checks;
    }

    /** What a player's sign editor sends when closed. */
    private void signText(net.minecraft.entity.player.EntityPlayerMP player, BlockPos at, String first, String second) {
        net.minecraft.network.PacketBuffer buffer = new net.minecraft.network.PacketBuffer(io.netty.buffer.Unpooled.buffer());
        buffer.writeBlockPos(at);
        buffer.writeString(first);
        buffer.writeString(second);
        buffer.writeString("");
        buffer.writeString("");
        net.minecraft.network.play.client.CPacketUpdateSign packet = new net.minecraft.network.play.client.CPacketUpdateSign();
        try {
            packet.readPacketData(buffer);
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
        player.connection.processUpdateSign(packet);
    }

    private void fail(String line) {
        this.fail.accept(WHAT, line);
    }

    private int registered() {
        int checks = 0;
        Object[][] things = {{"oak hanging sign", Content120.HANGING_SIGNS.get("oak")}, {"chiseled bookshelf", Content120.CHISELED_BOOKSHELF},
                {"decorated pot", Content120.DECORATED_POT}, {"suspicious sand", Content120.SUSPICIOUS_SAND}, {"suspicious gravel", Content120.SUSPICIOUS_GRAVEL},
                {"calibrated sculk sensor", Content120.CALIBRATED_SCULK_SENSOR}, {"torchflower crop", Content120.TORCHFLOWER_CROP},
                {"pitcher crop", Content120.PITCHER_CROP}, {"brush", Content120.BRUSH}, {"mangrove boat", Content120.BOATS[6]},
                {"bamboo raft", Content120.BOATS[8]}, {"oak chest boat", Content120.CHEST_BOATS[0]}, {"goat horn", Content120.GOAT_HORN},
                {"recovery compass", Content120.RECOVERY_COMPASS}, {"music disc 5", Content120.MUSIC_DISC_5}, {"music disc relic", Content120.MUSIC_DISC_RELIC}};
        for (Object[] thing : things) {
            checks++;
            if (thing[1] == null) fail(thing[0] + " is not registered");
        }
        checks++;
        if (Content120.SHERDS.size() != 20) fail("sherds: " + Content120.SHERDS.size() + " of 20");
        checks++;
        if (Content120.TEMPLATES.size() != 17) fail("smithing templates: " + Content120.TEMPLATES.size() + " of 17");
        for (int wood = 0; wood < 9; wood++) {
            checks++;
            if (Content120.CHEST_BOATS[wood] == null) fail(EntityBoat120.WOODS[wood] + " chest boat is not registered");
        }
        return checks;
    }

    private int hangingSign(BlockPos origin) {
        Block ceiling = Content120.HANGING_SIGNS.get("oak");
        if (ceiling == null) return 0;
        BlockPos above = origin.up(3);
        this.world.setBlockState(above, Blocks.PLANKS.getDefaultState());
        Item item = Item.getItemFromBlock(ceiling) != Item.getItemFromBlock(Blocks.AIR) ? Item.getItemFromBlock(ceiling)
                : Item.REGISTRY.getObject(new ResourceLocation("minecraft", "oak_hanging_sign"));
        if (item == null) item = Item.REGISTRY.getObject(new ResourceLocation("portium", "oak_hanging_sign"));
        if (item == null) {
            fail("no oak hanging sign item");
            return 1;
        }
        this.player.setPosition(origin.getX() + 0.5D, origin.getY(), origin.getZ() + 0.5D);
        this.player.rotationPitch = -90.0F;
        this.player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(item));
        item.onItemUse(this.player, this.world, above, EnumHand.MAIN_HAND, EnumFacing.DOWN, 0.5F, 0.0F, 0.5F);
        IBlockState placed = this.world.getBlockState(above.down());
        int checks = 1;
        if (placed.getBlock() != ceiling) fail("hanging sign under planks: " + placed);
        // Its support gone, it drops.
        this.world.setBlockState(above, Blocks.AIR.getDefaultState());
        this.world.neighborChanged(above.down(), Blocks.AIR, above);
        checks++;
        if (this.world.getBlockState(above.down()).getBlock() == ceiling) fail("hanging sign stayed with nothing above");
        this.player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        this.player.rotationPitch = 0.0F;
        return checks;
    }

    private int bookshelf(BlockPos pos) {
        Block shelf = Content120.CHISELED_BOOKSHELF;
        if (shelf == null) return 0;
        this.world.setBlockState(pos, shelf.getDefaultState());
        TileEntity tile = this.world.getTileEntity(pos);
        int checks = 1;
        if (!(tile instanceof TileEntityChiseledBookshelf)) {
            fail("chiseled bookshelf has no tile entity: " + tile);
            return checks;
        }
        TileEntityChiseledBookshelf books = (TileEntityChiseledBookshelf) tile;
        books.setInventorySlotContents(4, new ItemStack(Items.BOOK));
        IBlockState actual = this.world.getBlockState(pos).getActualState(this.world, pos);
        checks++;
        if (!actual.getValue(BlockChiseledBookshelf.SLOTS[4]) || actual.getValue(BlockChiseledBookshelf.SLOTS[0])) fail("bookshelf slots: " + actual);
        checks++;
        if (shelf.getComparatorInputOverride(actual, this.world, pos) != 5) fail("bookshelf comparator: " + shelf.getComparatorInputOverride(actual, this.world, pos));
        checks++;
        if (books.isItemValidForSlot(0, new ItemStack(Blocks.DIRT))) fail("bookshelf takes dirt");
        return checks;
    }

    private int pot() {
        if (Content120.DECORATED_POT == null || Content120.SHERDS.isEmpty()) return 0;
        Item pot = Item.getItemFromBlock(Content120.DECORATED_POT);
        RecipeDecoratedPot recipe = new RecipeDecoratedPot(pot);
        InventoryCrafting grid = new InventoryCrafting(new Container() {
            @Override
            public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer player) {
                return true;
            }
        }, 3, 3);
        grid.setInventorySlotContents(1, new ItemStack(Content120.SHERDS.get("heart")));
        grid.setInventorySlotContents(3, new ItemStack(Items.BRICK));
        grid.setInventorySlotContents(5, new ItemStack(Items.BRICK));
        grid.setInventorySlotContents(7, new ItemStack(Content120.SHERDS.get("skull")));
        int checks = 1;
        if (!recipe.matches(grid, this.world)) {
            fail("decorated pot recipe doesn't match a diamond of sherds and bricks");
            return checks;
        }
        ItemStack made = recipe.getCraftingResult(grid);
        Item[] faces = DecoratedPots.load(made.getSubCompound("BlockEntityTag"));
        checks++;
        if (made.getItem() != pot || faces[0] != Content120.SHERDS.get("heart") || faces[3] != Content120.SHERDS.get("skull")) {
            fail("decorated pot faces: " + java.util.Arrays.toString(faces));
        }
        return checks;
    }

    private int brushing(BlockPos pos) {
        if (Content120.SUSPICIOUS_SAND == null) return 0;
        this.world.setBlockState(pos, Content120.SUSPICIOUS_SAND.getDefaultState());
        TileEntity tile = this.world.getTileEntity(pos);
        int checks = 1;
        if (!(tile instanceof TileEntityBrushable)) {
            fail("suspicious sand has no tile entity");
            return checks;
        }
        ((TileEntityBrushable) tile).setLootTable(new ResourceLocation("archaeology/desert_well"), 7L);
        long time = this.world.getTotalWorldTime();
        boolean done = false;
        for (int stroke = 0; stroke < 20 && !done; stroke++) done = ((TileEntityBrushable) tile).brush(time + stroke * 10L, this.player, EnumFacing.UP);
        checks++;
        if (!done) fail("brushing never finished");
        checks++;
        if (this.world.getBlockState(pos).getBlock() != Blocks.SAND) fail("brushed suspicious sand became " + this.world.getBlockState(pos));
        List<EntityItem> drops = this.world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(pos).grow(2.0D));
        checks++;
        if (drops.isEmpty() && DATA_120) fail("brushing the desert well's sand gave nothing (is 1.20.1's archaeology loot table fetched?)");
        for (EntityItem drop : drops) drop.setDead();
        return checks;
    }

    private int crops(BlockPos pos) {
        int checks = 0;
        Random random = new Random(3);
        if (Content120.TORCHFLOWER_CROP != null) {
            this.world.setBlockState(pos.down(), Blocks.FARMLAND.getDefaultState());
            this.world.setBlockState(pos, Content120.TORCHFLOWER_CROP.getDefaultState());
            for (int i = 0; i < 4 && this.world.getBlockState(pos).getBlock() == Content120.TORCHFLOWER_CROP; i++) {
                ((IGrowable) Content120.TORCHFLOWER_CROP).grow(this.world, random, pos, this.world.getBlockState(pos));
            }
            checks++;
            if (this.world.getBlockState(pos).getBlock() != Content120.TORCHFLOWER) fail("torchflower crop grew into " + this.world.getBlockState(pos));
        }
        if (Content120.PITCHER_CROP != null) {
            BlockPos at = pos.add(3, 0, 0);
            this.world.setBlockState(at.down(), Blocks.FARMLAND.getDefaultState());
            this.world.setBlockState(at, Content120.PITCHER_CROP.getDefaultState());
            for (int i = 0; i < 12; i++) {
                IBlockState state = this.world.getBlockState(at);
                if (!(state.getBlock() instanceof BlockPitcherCrop) || state.getValue(BlockPitcherCrop.AGE) >= 4) break;
                ((IGrowable) state.getBlock()).grow(this.world, random, at, state);
            }
            IBlockState lower = this.world.getBlockState(at), upper = this.world.getBlockState(at.up());
            checks++;
            if (!(lower.getBlock() instanceof BlockPitcherCrop) || lower.getValue(BlockPitcherCrop.AGE) != 4
                    || !(upper.getBlock() instanceof BlockPitcherCrop) || !upper.getValue(BlockPitcherCrop.UPPER)) {
                fail("grown pitcher crop: " + lower + " / " + upper);
            }
        }
        return checks;
    }

    private int boats(BlockPos pos) {
        if (Content120.BOATS[6] == null || !PortiumEntities.isRegistered(EntityBoat120.class)) return 0;
        int checks = 1;
        EntityBoat120 boat = new EntityBoat120(this.world, pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 6);
        if (boat.getItemBoat() != Content120.BOATS[6]) fail("mangrove boat drops " + boat.getItemBoat());
        NBTTagCompound saved = boat.writeToNBT(new NBTTagCompound());
        EntityBoat120 loaded = new EntityBoat120(this.world);
        loaded.readFromNBT(saved);
        checks++;
        if (!"mangrove".equals(loaded.getWoodName())) fail("saved boat came back " + loaded.getWoodName());
        EntityChestBoat120 chest = new EntityChestBoat120(this.world, pos.getX() + 3.5D, pos.getY(), pos.getZ() + 0.5D, 7);
        this.world.spawnEntity(chest);
        chest.setInventorySlotContents(3, new ItemStack(Items.DIAMOND, 5));
        saved = chest.writeToNBT(new NBTTagCompound());
        EntityChestBoat120 reloaded = new EntityChestBoat120(this.world);
        reloaded.readFromNBT(saved);
        checks++;
        if (reloaded.getStackInSlot(3).getItem() != Items.DIAMOND || reloaded.getStackInSlot(3).getCount() != 5) fail("chest boat lost its contents on saving");
        checks++;
        if (chest.getItemBoat() != Content120.CHEST_BOATS[7]) fail("cherry chest boat drops " + chest.getItemBoat());
        chest.setDead();
        List<EntityItem> drops = this.world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(pos).grow(6.0D));
        checks++;
        if (drops.stream().noneMatch(drop -> drop.getItem().getItem() == Items.DIAMOND)) fail("broken chest boat didn't drop its contents");
        for (EntityItem drop : drops) drop.setDead();
        return checks;
    }

    private int goatHorn(BlockPos pos) {
        if (Content120.GOAT_HORN == null || !PortiumEntities.isRegistered(EntityGoat.class)) return 0;
        EntityGoat goat = new EntityGoat(this.world);
        goat.setLocationAndAngles(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.0F, 0.0F);
        this.world.spawnEntity(goat);
        int checks = 1;
        if (!goat.hasLeftHorn() || !goat.hasRightHorn()) fail("a new goat lacks horns");
        goat.dropHorn();
        checks++;
        if (goat.hasLeftHorn() && goat.hasRightHorn()) fail("dropHorn kept both horns");
        List<EntityItem> drops = this.world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(pos).grow(3.0D));
        checks++;
        EntityItem horn = drops.stream().filter(drop -> drop.getItem().getItem() == Content120.GOAT_HORN).findFirst().orElse(null);
        if (horn == null) {
            fail("goat dropped no horn");
        } else {
            int instrument = ItemGoatHorn.instrument(horn.getItem());
            checks++;
            if (instrument < 0 || instrument > 3) fail("a regular goat's horn plays instrument " + instrument);
        }
        for (EntityItem drop : drops) drop.setDead();
        goat.setDead();
        return checks;
    }

    private int smithing() {
        int checks = 0;
        Item coast = Content120.TEMPLATES.get("coast");
        if (coast != null) {
            ItemStack trimmed = ContainerSmithing.resultFor(new ItemStack(coast), new ItemStack(Items.IRON_CHESTPLATE), new ItemStack(Items.GOLD_INGOT));
            checks++;
            if (!"coast".equals(ArmorTrims.pattern(trimmed)) || ArmorTrims.material(trimmed) != ArmorTrims.Material.GOLD) {
                fail("coast template, iron chestplate and gold gave " + trimmed + " " + trimmed.getTagCompound());
            }
            checks++;
            if (!ContainerSmithing.resultFor(new ItemStack(coast), trimmed, new ItemStack(Items.GOLD_INGOT)).isEmpty()) fail("the same trim twice was allowed");
            checks++;
            if (!ContainerSmithing.resultFor(new ItemStack(coast), new ItemStack(Items.DIAMOND_SWORD), new ItemStack(Items.GOLD_INGOT)).isEmpty()) {
                fail("a sword took an armour trim");
            }
        }
        Item upgrade = Content120.TEMPLATES.get("netherite_upgrade");
        if (upgrade != null && PortiumItems.NETHERITE_SWORD != null) {
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.setItemDamage(12);
            ItemStack made = ContainerSmithing.resultFor(new ItemStack(upgrade), sword, new ItemStack(PortiumItems.NETHERITE_INGOT));
            checks++;
            if (made.getItem() != PortiumItems.NETHERITE_SWORD || made.getItemDamage() != 12) fail("netherite upgrade gave " + made);
            checks++;
            if (!ContainerSmithing.resultFor(ItemStack.EMPTY, sword, new ItemStack(PortiumItems.NETHERITE_INGOT)).isEmpty()) {
                fail("the netherite upgrade worked without its template");
            }
        }
        return checks;
    }

    private int lastDeath(BlockPos pos) {
        if (Content120.RECOVERY_COMPASS == null) return 0;
        this.player.setPosition(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        Items120.onDeath(new LivingDeathEvent(this.player, net.minecraft.util.DamageSource.GENERIC));
        BlockPos death = Items120.lastDeath(this.player);
        if (death == null || !death.equals(pos) || Items120.lastDeathDimension(this.player) != this.world.provider.getDimension()) {
            fail("last death recorded as " + death);
        }
        this.player.getEntityData().removeTag("portium:LastDeath");
        return 1;
    }

    private int lootTables() {
        int checks = 0;
        for (String name : new String[] {"archaeology/trail_ruins_rare", "chests/ancient_city", "chests/pillager_outpost"}) {
            boolean found = false;
            Random random = new Random(11);
            for (int roll = 0; roll < 30 && !found; roll++) {
                List<ItemStack> loot = this.world.getLootTableManager().getLootTableFromLocation(new ResourceLocation(name))
                        .generateLootForPools(random, new LootContext.Builder(this.world).build());
                found = !loot.isEmpty();
            }
            checks++;
            if (!found) fail("loot table " + name + " gave nothing in 30 rolls (is 1.20.1's data fetched?)");
        }
        return checks;
    }

    private static void tickMob(net.minecraft.entity.EntityLiving mob) {
        if (mob.isDead) return;
        mob.ticksExisted++;
        mob.onUpdate();
    }

    /** The camel, sniffer (and its egg) and allay. */
    private int mobs(BlockPos origin, BiConsumer<String, Integer> count) {
        int checks = 0;
        // Camel: sits and stands with 1.20's pose timing; a saddled camel can dash, then cools down.
        if (com.michaelsebero.portium.init.PortiumEntities.isRegistered(com.michaelsebero.portium.entity.passive.EntityCamel.class)) {
            com.michaelsebero.portium.entity.passive.EntityCamel camel = new com.michaelsebero.portium.entity.passive.EntityCamel(this.world);
            camel.setLocationAndAngles(origin.getX() + 0.5D, origin.getY(), origin.getZ() + 0.5D, 0.0F, 0.0F);
            this.world.spawnEntity(camel);
            // A camel stands fully 52 ticks after its last pose change, which can't be before tick 0 (as 1.20): give a new
            // test world the time.
            if (this.world.getTotalWorldTime() < 100L) this.world.getWorldInfo().setWorldTotalTime(100L);
            camel.standUpInstantly();
            checks++;
            if (camel.isCamelSitting() || camel.refuseToMove()) fail("a new camel is sitting or refuses to move");
            camel.sitDown();
            checks++;
            if (!camel.isCamelSitting() || !camel.refuseToMove()) fail("a camel told to sit isn't sitting");
            camel.standUpInstantly();
            net.minecraft.nbt.NBTTagCompound tag = new net.minecraft.nbt.NBTTagCompound();
            camel.writeEntityToNBT(tag);
            tag.setTag("SaddleItem", new ItemStack(net.minecraft.init.Items.SADDLE).writeToNBT(new net.minecraft.nbt.NBTTagCompound()));
            tag.setBoolean("Tame", true);
            camel.readEntityFromNBT(tag);
            for (int i = 0; i < 10; i++) tickMob(camel);
            checks++;
            if (!camel.canJump()) fail("a saddled, standing camel can't dash (saddled " + camel.isHorseSaddled() + ", on ground " + camel.onGround + ")");
            checks++;
            if (camel.height < 2.3F) fail("a camel is " + camel.height + " tall, not 2.375");
            camel.setDead();
        }
        // Sniffer: digs on dirt and drops a torchflower seed or pitcher pod; won't dig the same block again.
        if (com.michaelsebero.portium.init.PortiumEntities.isRegistered(com.michaelsebero.portium.entity.passive.EntitySniffer.class)) {
            BlockPos at = origin.add(8, 0, 0);
            for (BlockPos pos : BlockPos.getAllInBox(at.add(-6, -1, -6), at.add(6, -1, 6))) this.world.setBlockState(pos, Blocks.DIRT.getDefaultState(), 2);
            com.michaelsebero.portium.entity.passive.EntitySniffer sniffer = new com.michaelsebero.portium.entity.passive.EntitySniffer(this.world);
            sniffer.setLocationAndAngles(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, 0.0F, 0.0F);
            this.world.spawnEntity(sniffer);
            checks++;
            if (!com.michaelsebero.portium.entity.passive.EntitySniffer.isDiggable(Blocks.DIRT.getDefaultState())
                    || com.michaelsebero.portium.entity.passive.EntitySniffer.isDiggable(Blocks.STONE.getDefaultState())) fail("sniffer_diggable_block is wrong for dirt or stone");
            int seeds = 0, ticks;
            boolean dug = false;
            for (ticks = 0; ticks < 6000 && seeds == 0; ticks++) {
                tickMob(sniffer);
                if (sniffer.getState() == com.michaelsebero.portium.entity.passive.EntitySniffer.State.DIGGING) dug = true;
                if (ticks % 20 == 0) {
                    for (net.minecraft.entity.item.EntityItem item : this.world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class, sniffer.getEntityBoundingBox().grow(4.0D))) {
                        if (item.getItem().getItem() == Content120.TORCHFLOWER_SEEDS || item.getItem().getItem() == Content120.PITCHER_POD) {
                            seeds++;
                            item.setDead();
                        }
                    }
                }
            }
            checks++;
            if (seeds == 0) fail("a sniffer on dirt dug up nothing in 6000 ticks (it dug: " + dug + ", state " + sniffer.getState() + ")");
            else count.accept("1.20 sniffer ticks to dig up a seed", ticks);
            sniffer.setDead();
            // Sniffer egg: three random ticks' worth of updates hatch a baby sniffer.
            if (Content120.SNIFFER_EGG != null) {
                BlockPos egg = at.add(0, 0, 4);
                this.world.setBlockState(egg, Content120.SNIFFER_EGG.getDefaultState(), 2);
                for (int i = 0; i < 3; i++) Content120.SNIFFER_EGG.updateTick(this.world, egg, this.world.getBlockState(egg), this.world.rand);
                List<com.michaelsebero.portium.entity.passive.EntitySniffer> babies = this.world.getEntitiesWithinAABB(
                        com.michaelsebero.portium.entity.passive.EntitySniffer.class, new net.minecraft.util.math.AxisAlignedBB(egg).grow(2.0D));
                // The adult above was only setDead: it stays in the entity list until the world ticks.
                babies.removeIf(baby -> baby.isDead || !baby.isChild());
                checks++;
                if (babies.isEmpty()) fail("a sniffer egg didn't hatch a baby sniffer after cracking twice (" + this.world.getBlockState(egg) + ")");
                for (net.minecraft.entity.Entity baby : babies) baby.setDead();
            }
        }
        // Allay: given an item, it collects a matching one from the ground and brings it to the player.
        if (com.michaelsebero.portium.init.PortiumEntities.isRegistered(com.michaelsebero.portium.entity.passive.EntityAllay.class)) {
            BlockPos at = origin.add(20, 0, 0);
            com.michaelsebero.portium.entity.passive.EntityAllay allay = new com.michaelsebero.portium.entity.passive.EntityAllay(this.world);
            allay.setLocationAndAngles(at.getX() + 0.5D, at.getY() + 1.0D, at.getZ() + 0.5D, 0.0F, 0.0F);
            this.world.spawnEntity(allay);
            this.player.setPosition(at.getX() + 0.5D, at.getY(), at.getZ() - 1.5D);
            this.player.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, new ItemStack(net.minecraft.init.Items.DIAMOND));
            allay.processInteract(this.player, net.minecraft.util.EnumHand.MAIN_HAND);
            checks++;
            if (allay.getHeldItemMainhand().getItem() != net.minecraft.init.Items.DIAMOND) fail("an allay given a diamond isn't holding it");
            // A fake player isn't in the world's player list, so the deposit target is a note block it heard.
            BlockPos note = at.add(-3, 0, 0);
            this.world.setBlockState(note, Blocks.NOTEBLOCK.getDefaultState(), 2);
            allay.hearNoteblock(note);
            net.minecraft.entity.item.EntityItem loose = new net.minecraft.entity.item.EntityItem(this.world, at.getX() + 6.5D, at.getY(), at.getZ() + 0.5D,
                    new ItemStack(net.minecraft.init.Items.DIAMOND, 3));
            this.world.spawnEntity(loose);
            int ticks;
            boolean collected = false;
            for (ticks = 0; ticks < 600; ticks++) {
                tickMob(allay);
                if (!loose.isDead) {
                    loose.onUpdate();
                } else {
                    collected = true;
                }
                if (collected && allay.getInventory().getStackInSlot(0).isEmpty()) break;
            }
            checks++;
            if (!collected) fail("an allay holding a diamond didn't pick up diamonds 6 blocks away in 600 ticks (at " + allay.getPosition() + ")");
            else count.accept("1.20 allay ticks to fetch and deliver", ticks);
            checks++;
            if (collected && !allay.getInventory().getStackInSlot(0).isEmpty()) fail("an allay kept the diamonds it collected instead of bringing them to the note block it heard");
            allay.setDead();
            this.player.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, ItemStack.EMPTY);
        }
        return checks;
    }

    private int countSuspicious(net.minecraft.world.gen.structure.StructureBoundingBox box, @javax.annotation.Nullable String lootPrefix) {
        int found = 0;
        for (BlockPos pos : BlockPos.getAllInBoxMutable(new BlockPos(box.minX, box.minY, box.minZ), new BlockPos(box.maxX, box.maxY, box.maxZ))) {
            net.minecraft.block.Block block = this.world.getBlockState(pos).getBlock();
            if (block != Content120.SUSPICIOUS_SAND && block != Content120.SUSPICIOUS_GRAVEL) continue;
            net.minecraft.tileentity.TileEntity tile = this.world.getTileEntity(pos);
            NBTTagCompound tag = tile == null ? null : tile.writeToNBT(new NBTTagCompound());
            if (lootPrefix == null || tag != null && tag.getString("LootTable").contains(lootPrefix)) found++;
        }
        return found;
    }

    /** 1.20.1 world generation: archaeology in desert wells and pyramids, trail ruins and ancient cities from 1.20.1's jigsaw data. */
    private int worldGen(BlockPos origin, BiConsumer<String, Integer> count) {
        int checks = 0;
        if (Content120.SUSPICIOUS_SAND == null) return 0;
        // Desert well, on a sand pad.
        BlockPos well = origin;
        for (BlockPos pos : BlockPos.getAllInBox(well.add(-4, -4, -4), well.add(4, 6, 4))) {
            this.world.setBlockState(pos, pos.getY() < well.getY() ? Blocks.SAND.getDefaultState() : Blocks.AIR.getDefaultState(), 2);
        }
        boolean placed = new net.minecraft.world.gen.feature.WorldGenDesertWells().generate(this.world, new java.util.Random(7L), well);
        checks++;
        int wellSand = countSuspicious(new net.minecraft.world.gen.structure.StructureBoundingBox(well.add(-3, -4, -3), well.add(3, 1, 3)), "desert_well");
        if (!placed || wellSand == 0) fail("a desert well in a 1.20.1 world has no suspicious sand with its loot table (placed " + placed + ")");
        // Desert pyramid, its 1.20 cellar.
        BlockPos pyramid = origin.add(12, 0, -10);
        net.minecraft.world.gen.structure.ComponentScatteredFeaturePieces.DesertPyramid piece = new net.minecraft.world.gen.structure.ComponentScatteredFeaturePieces.DesertPyramid(
                new java.util.Random(3L), pyramid.getX(), pyramid.getZ());
        net.minecraft.world.gen.structure.StructureBoundingBox pyramidBox = new net.minecraft.world.gen.structure.StructureBoundingBox(piece.getBoundingBox());
        pyramidBox.minY -= 20;
        piece.addComponentParts(this.world, new java.util.Random(3L), pyramidBox);
        int pyramidSand = countSuspicious(pyramidBox, "desert_pyramid");
        checks++;
        if (pyramidSand < 5 || pyramidSand > 8) fail("a desert pyramid's cellar has " + pyramidSand + " suspicious sands, not 6 to 8");
        else count.accept("1.20 desert pyramid suspicious sand", pyramidSand);
        // Jigsaw data.
        checks++;
        List<com.michaelsebero.portium.world.gen.jigsaw.JigsawAssembler.Placed> city = com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.testLayout(
                this.world, com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.ANCIENT_CITY, origin.add(0, 0, 400), 11L);
        if (city.size() < 20) fail("an ancient city laid out from 1.20.1's pools has " + city.size() + " pieces (are its pools and templates fetched?)");
        else count.accept("1.20 ancient city pieces", city.size());
        if (!city.isEmpty() && city.get(0).box.minY > 40) fail("an ancient city's start is at y " + city.get(0).box.minY + ", above its anchor's -27 (37 here)");
        checks++;
        List<com.michaelsebero.portium.world.gen.jigsaw.JigsawAssembler.Placed> ruins = com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.testLayout(
                this.world, com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.TRAIL_RUINS, origin.add(0, 0, 200), 5L);
        if (ruins.size() < 3) {
            fail("trail ruins laid out from 1.20.1's pools have " + ruins.size() + " pieces (are its pools and templates fetched?)");
        } else {
            count.accept("1.20 trail ruins pieces", ruins.size());
            com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.testPlace(this.world, ruins);
            int gravel = 0;
            for (com.michaelsebero.portium.world.gen.jigsaw.JigsawAssembler.Placed ruin : ruins) gravel += countSuspicious(ruin.box, "trail_ruins");
            checks++;
            if (gravel == 0) fail("placed trail ruins have no suspicious gravel with trail ruins loot (capped processors)");
            else count.accept("1.20 trail ruins suspicious gravel", gravel);
        }
        checks += this.terrainFit(origin, count);
        // 1.20.1's desert town centres (their own templates) have a jigsaw for village/desert/camel.
        int camels = 0;
        for (long seed = 1; seed <= 12; seed++) {
            for (com.michaelsebero.portium.world.gen.jigsaw.JigsawAssembler.Placed villagePiece : com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.testLayout(this.world,
                    com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.VILLAGE, "village/desert/town_centers", origin.add(seed * 200, 0, -300), seed)) {
                if (villagePiece.element instanceof com.michaelsebero.portium.world.gen.jigsaw.JigsawPools.Single
                        && ((com.michaelsebero.portium.world.gen.jigsaw.JigsawPools.Single) villagePiece.element).template.endsWith("village/desert/camel_spawn")) camels++;
            }
        }
        checks++;
        if (camels == 0) fail("no camel_spawn piece in 12 desert village layouts (1.20.1's town centres and village/desert/camel fetched?)");
        else count.accept("1.20 desert villages with a camel, of 12", camels);
        // 1.20.1 worlds take the outpost's features from 1.20.1's pool: 13 entries by weight, one of them the allay cage.
        com.michaelsebero.portium.world.gen.jigsaw.JigsawData jigsaw = com.michaelsebero.portium.world.gen.jigsaw.JigsawData.get();
        if (jigsaw != null) {
            com.michaelsebero.portium.world.gen.jigsaw.JigsawPools.Pool features120 = jigsaw.pools().getPool("pillager_outpost/features", true);
            com.michaelsebero.portium.world.gen.jigsaw.JigsawPools.Pool features116 = jigsaw.pools().getPool("pillager_outpost/features", false);
            checks++;
            if (features120 == null || features116 == null || features120.elements.size() != 13 || features116.elements.size() != 12) {
                fail("outpost features: 1.20.1's pool has " + (features120 == null ? "no" : features120.elements.size()) + " entries (13), 1.16's "
                        + (features116 == null ? "no" : features116.elements.size()) + " (12)");
            }
        }
        // A dispenser facing water puts a 1.19 boat in it.
        if (Content120.CHEST_BOATS[6] != null) {
            BlockPos dispenser = origin.add(-12, 0, 0);
            this.world.setBlockState(dispenser, Blocks.DISPENSER.getDefaultState().withProperty(net.minecraft.block.BlockDispenser.FACING, net.minecraft.util.EnumFacing.EAST), 2);
            this.world.setBlockState(dispenser.east(), Blocks.WATER.getDefaultState(), 2);
            this.world.setBlockState(dispenser.east().down(), Blocks.STONE.getDefaultState(), 2);
            this.world.setBlockState(dispenser.east().up(), Blocks.AIR.getDefaultState(), 2);
            net.minecraft.item.ItemStack boat = new net.minecraft.item.ItemStack(Content120.CHEST_BOATS[6]);
            net.minecraft.block.BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.getObject(boat.getItem()).dispense(new net.minecraft.block.BlockSourceImpl(this.world, dispenser), boat);
            List<com.michaelsebero.portium.entity.vehicle.EntityBoat120> boats = this.world.getEntitiesWithinAABB(com.michaelsebero.portium.entity.vehicle.EntityBoat120.class,
                    new net.minecraft.util.math.AxisAlignedBB(dispenser).grow(3.0D));
            checks++;
            if (boats.isEmpty() || !boat.isEmpty()) fail("a dispenser facing water didn't put a mangrove chest boat in it");
            for (com.michaelsebero.portium.entity.vehicle.EntityBoat120 dispensed : boats) dispensed.setDead();
        }
        return checks;
    }

    /** 1.20.1's terrain adaptations on a made-up 1.18 column set, and an ancient city's spawn override. */
    private int terrainFit(BlockPos origin, BiConsumer<String, Integer> count) {
        int checks = 0;
        int height = 384;
        net.minecraft.block.state.IBlockState stone = Blocks.STONE.getDefaultState();
        net.minecraft.block.state.IBlockState air = Blocks.AIR.getDefaultState();
        // Stone up to y 150, a cave from 30 to 59 everywhere.
        java.util.function.Supplier<net.minecraft.block.state.IBlockState[]> column = () -> {
            net.minecraft.block.state.IBlockState[] blocks = new net.minecraft.block.state.IBlockState[16 * 16 * height];
            for (int c = 0; c < 256; c++) for (int y = 0; y < height; y++) blocks[c * height + y] = y <= 150 && (y < 30 || y >= 60) ? stone : air;
            return blocks;
        };
        com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.FitBox piece;
        // beard_box: a piece standing on the cave floor at y 40 (ground 41): the cave below fills, the air above it stays.
        net.minecraft.block.state.IBlockState[] blocks = column.get();
        piece = new com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.FitBox(new net.minecraft.world.gen.structure.StructureBoundingBox(4, 40, 4, 11, 50, 11), 1,
                com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.BEARD_BOX);
        com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.fitTerrain118(blocks, height, 0, 0, java.util.Collections.singletonList(piece), stone, Blocks.WATER.getDefaultState(), 127);
        int middle = (8 * 16 + 8) * height;
        checks++;
        if (blocks[middle + 38] != stone || blocks[middle + 37] != stone) fail("beard_box didn't fill the cave under a piece (y 38: " + blocks[middle + 38] + ")");
        if (blocks[middle + 45] != air || blocks[middle + 55] != air) fail("beard_box filled the cave inside/above a piece's ground (y 45: " + blocks[middle + 45] + ")");
        if (blocks[middle + 100] != stone) fail("beard_box cleared rock 50 blocks under the surface");
        // bury: the same cave, around a piece in it, fills.
        blocks = column.get();
        piece = new com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.FitBox(new net.minecraft.world.gen.structure.StructureBoundingBox(6, 42, 6, 9, 46, 9), 1,
                com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.BURY);
        com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.fitTerrain118(blocks, height, 0, 0, java.util.Collections.singletonList(piece), stone, Blocks.WATER.getDefaultState(), 127);
        int filled = 0;
        for (int y = 30; y < 60; y++) if (blocks[(5 * 16 + 5) * height + y] == stone) filled++;
        checks++;
        if (filled < 8 || blocks[(0 * 16 + 15) * height + 59] != air) fail("bury filled " + filled + " cells of the cave beside a piece (or reached 9 blocks away)");
        else count.accept("1.20 bury: cave cells filled beside a piece", filled);
        // beard_thin: a house standing at y 152 (ground 153), two blocks over the stone's top (150): ground under it, nothing above.
        blocks = column.get();
        piece = new com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.FitBox(new net.minecraft.world.gen.structure.StructureBoundingBox(4, 152, 4, 11, 160, 11), 1,
                com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.BEARD_THIN);
        com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.fitTerrain118(blocks, height, 0, 0, java.util.Collections.singletonList(piece), stone, Blocks.WATER.getDefaultState(), 63);
        checks++;
        if (blocks[middle + 152] != stone || blocks[middle + 155] != air) fail("beard_thin didn't raise the ground to a piece's (y 152: " + blocks[middle + 152] + ", 155: " + blocks[middle + 155] + ")");
        // Nothing spawns in an ancient city.
        BlockPos city = com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.findNearest(this.world, "Ancient_City", origin);
        checks++;
        if (city == null) {
            fail("no ancient city within 100 regions");
        } else {
            List<net.minecraft.world.biome.Biome.SpawnListEntry> spawns = new java.util.ArrayList<>(java.util.Collections.singletonList(new net.minecraft.world.biome.Biome.SpawnListEntry(net.minecraft.entity.monster.EntityZombie.class, 1, 1, 1)));
            net.minecraftforge.event.world.WorldEvent.PotentialSpawns event = new net.minecraftforge.event.world.WorldEvent.PotentialSpawns(this.world,
                    net.minecraft.entity.EnumCreatureType.MONSTER, city, spawns);
            com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.onPotentialSpawns(event);
            if (!event.getList().isEmpty()) fail("a zombie may spawn in the ancient city at " + city);
            else count.accept("1.20 ancient city found at x", city.getX());
            // Its real terrain: generated, the cells just under its start piece are filled (beard_box), caves or not.
            List<com.michaelsebero.portium.world.gen.jigsaw.JigsawAssembler.Placed> pieces = com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.piecesAt(
                    this.world, com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.ANCIENT_CITY, city);
            checks++;
            if (pieces.isEmpty()) {
                fail("the ancient city at " + city + " has no pieces");
            } else {
                net.minecraft.world.gen.structure.StructureBoundingBox start = pieces.get(0).box;
                int chunkX = ((start.minX + start.maxX) / 2) >> 4;
                int chunkZ = ((start.minZ + start.maxZ) / 2) >> 4;
                long started = System.nanoTime();
                net.minecraft.world.chunk.Chunk chunk = this.world.getChunk(chunkX, chunkZ);
                count.accept("1.20 ancient city chunk ms", (int) ((System.nanoTime() - started) / 1_000_000L));
                int solid = 0;
                int cells = 0;
                java.util.Map<String, Integer> other = new java.util.TreeMap<>();
                for (int x = Math.max(start.minX, chunkX << 4); x <= Math.min(start.maxX, (chunkX << 4) + 15); x++) {
                    for (int z = Math.max(start.minZ, chunkZ << 4); z <= Math.min(start.maxZ, (chunkZ << 4) + 15); z++) {
                        for (int y = start.minY - 2; y <= start.minY - 1; y++) {
                            cells++;
                            net.minecraft.block.state.IBlockState there = chunk.getBlockState(x, y, z);
                            if (there.getMaterial().isSolid()) solid++;
                            else other.merge(there.getBlock().getRegistryName() + "@" + (y - start.minY), 1, Integer::sum);
                        }
                    }
                }
                // Carvers cut through afterwards, as vanilla's do; the fit itself is checked on the terrain before them.
                if (cells > 0) count.accept("1.20 ancient city: solid cells under its start piece after carvers, %", solid * 100 / cells);
                net.minecraft.world.gen.IChunkGenerator generator = ((net.minecraft.world.gen.ChunkProviderServer) this.world.getChunkProvider()).chunkGenerator;
                if (generator instanceof com.michaelsebero.portium.world.v118.gen.ChunkGenerator118) {
                    net.minecraft.block.state.IBlockState[] fitted = ((com.michaelsebero.portium.world.v118.gen.ChunkGenerator118) generator).fittedTerrain(chunkX, chunkZ);
                    int terrainHeight = com.michaelsebero.portium.world.v118.gen.ChunkGenerator118.terrainHeight();
                    int fittedSolid = 0;
                    for (int x = Math.max(start.minX, chunkX << 4); x <= Math.min(start.maxX, (chunkX << 4) + 15); x++) {
                        for (int z = Math.max(start.minZ, chunkZ << 4); z <= Math.min(start.maxZ, (chunkZ << 4) + 15); z++) {
                            for (int y = start.minY - 2; y <= start.minY - 1; y++) {
                                if (fitted[((x & 15) * 16 + (z & 15)) * terrainHeight + y].getMaterial().isSolid()) fittedSolid++;
                            }
                        }
                    }
                    if (cells == 0 || fittedSolid < cells) fail("under the ancient city's start piece, the fitted terrain has " + fittedSolid + " of " + cells + " cells solid (piece " + start + ")");
                    else count.accept("1.20 ancient city: solid cells under its start piece as fitted, %", 100);
                }
            }
        }
        return checks;
    }
}
