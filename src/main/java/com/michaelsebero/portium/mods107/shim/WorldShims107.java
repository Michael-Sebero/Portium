package com.michaelsebero.portium.mods107.shim;

import net.minecraft.entity.Entity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

/** 1.7.10's world calls, on 1.12's (coordinates are ints there, blocks have metadata). */
public final class WorldShims107 {

    /**
     * 1.7.10's {@code new S26PacketMapChunkBulk(chunks)} (several chunks in one packet, which 1.12 doesn't have): each
     * chunk is sent at once, whole, to the players watching it (Witchery's climate rite); what's returned is the first
     * chunk's packet, which the mod then sends on as it meant to.
     */
    public static net.minecraft.network.play.server.SPacketChunkData chunkBulk(java.util.List<?> chunks) {
        net.minecraft.network.play.server.SPacketChunkData first = null;
        for (Object each : chunks) {
            if (!(each instanceof net.minecraft.world.chunk.Chunk)) continue;
            net.minecraft.world.chunk.Chunk chunk = (net.minecraft.world.chunk.Chunk) each;
            net.minecraft.network.play.server.SPacketChunkData packet = new net.minecraft.network.play.server.SPacketChunkData(chunk, 65535);
            if (first == null) {
                first = packet;
                continue;
            }
            if (chunk.getWorld() instanceof net.minecraft.world.WorldServer) {
                net.minecraft.server.management.PlayerChunkMapEntry entry =
                        ((net.minecraft.world.WorldServer) chunk.getWorld()).getPlayerChunkMap().getEntry(chunk.x, chunk.z);
                if (entry != null) entry.sendPacket(packet);
            }
        }
        if (first == null) throw new IllegalArgumentException("no chunks to send");
        return first;
    }


    /** {@code world.playSoundAtEntity(entity, name, volume, pitch)}: the sound by its 1.7.10 name ("random.pop"). */
    public static void playSoundAtEntity(World world, Object source, String name, float volume, float pitch) {
        double[] at = position(source);
        if (at == null) return;
        SoundEvent sound = SoundEvent.REGISTRY.getObject(new ResourceLocation(Sounds107.modernName(name)));
        if (sound != null) world.playSound(null, at[0], at[1], at[2], sound, SoundCategory.NEUTRAL, volume, pitch);
    }

    /** Where an entity, or a particle (an entity in 1.7.10), is. */
    public static double[] position(Object source) {
        if (source instanceof Entity) return new double[]{((Entity) source).posX, ((Entity) source).posY, ((Entity) source).posZ};
        if (source instanceof net.minecraft.client.particle.Particle) {
            net.minecraft.util.math.AxisAlignedBB box = ((net.minecraft.client.particle.Particle) source).getBoundingBox();
            return new double[]{(box.minX + box.maxX) / 2, box.minY, (box.minZ + box.maxZ) / 2};
        }
        return null;
    }

    /** {@code world.getCollidingBoundingBoxes(entity, box)}. */
    public static java.util.List<net.minecraft.util.math.AxisAlignedBB> collidingBoxes(World world, Object source, net.minecraft.util.math.AxisAlignedBB box) {
        return world.getCollisionBoxes(source instanceof Entity ? (Entity) source : null, box);
    }

    /** {@code world.getClosestPlayerToEntity(entity, range)}. */
    public static net.minecraft.entity.player.EntityPlayer closestPlayer(World world, Object source, double range) {
        double[] at = position(source);
        return at == null ? null : world.getClosestPlayer(at[0], at[1], at[2], range, false);
    }

    private WorldShims107() {}

    /** {@code WorldChunkManager.allowedBiomes}: the biomes a player can start in. */
    public static java.util.ArrayList<net.minecraft.world.biome.Biome> allowedBiomes() {
        return new java.util.ArrayList<>(java.util.Arrays.asList(net.minecraft.init.Biomes.FOREST, net.minecraft.init.Biomes.PLAINS, net.minecraft.init.Biomes.TAIGA,
                net.minecraft.init.Biomes.TAIGA_HILLS, net.minecraft.init.Biomes.FOREST_HILLS, net.minecraft.init.Biomes.JUNGLE, net.minecraft.init.Biomes.JUNGLE_HILLS));
    }

    /** {@code BiomeGenBase.getBiomeGenArray()}: the biomes by id. */
    public static net.minecraft.world.biome.Biome[] biomeArray() {
        net.minecraft.world.biome.Biome[] array = new net.minecraft.world.biome.Biome[256];
        for (net.minecraft.world.biome.Biome biome : net.minecraft.world.biome.Biome.REGISTRY) {
            int id = net.minecraft.world.biome.Biome.getIdForBiome(biome);
            if (id >= 0 && id < array.length) array[id] = biome;
        }
        return array;
    }

    private static final net.minecraft.world.biome.Biome[] KEPT_BIOMES = new net.minecraft.world.biome.Biome[256];

    /** A mod's biome made with its id. */
    public static void keepBiome(int id, net.minecraft.world.biome.Biome biome) {
        if (id >= 0 && id < KEPT_BIOMES.length) KEPT_BIOMES[id] = biome;
    }

    public static java.util.List<net.minecraft.world.biome.Biome> keptBiomes() {
        java.util.List<net.minecraft.world.biome.Biome> list = new java.util.ArrayList<>();
        for (net.minecraft.world.biome.Biome biome : KEPT_BIOMES) if (biome != null) list.add(biome);
        return list;
    }

    /** The name of a game field here: its id in the obfuscated game, its readable name in the development one. */
    public static String srgOr(String id, String readable) {
        return srgOrIn(net.minecraft.world.biome.Biome.class, id, readable);
    }

    public static String srgOrIn(Class<?> type, String id, String readable) {
        try {
            type.getDeclaredField(id);
            return id;
        } catch (NoSuchFieldException e) {
            return readable;
        }
    }

    /** {@code BiomeDictionary.getBiomesForType(type)}. */
    public static net.minecraft.world.biome.Biome[] biomesForType(net.minecraftforge.common.BiomeDictionary.Type type) {
        return net.minecraftforge.common.BiomeDictionary.getBiomes(type).toArray(new net.minecraft.world.biome.Biome[0]);
    }

    /** {@code BiomeDictionary.getTypesForBiome(biome)}. */
    public static net.minecraftforge.common.BiomeDictionary.Type[] typesForBiome(net.minecraft.world.biome.Biome biome) {
        return net.minecraftforge.common.BiomeDictionary.getTypes(biome).toArray(new net.minecraftforge.common.BiomeDictionary.Type[0]);
    }

    /** {@code BiomeDictionary.isBiomeOfType(biome, type)}. */
    public static boolean isBiomeOfType(net.minecraft.world.biome.Biome biome, net.minecraftforge.common.BiomeDictionary.Type type) {
        return net.minecraftforge.common.BiomeDictionary.hasType(biome, type);
    }

    private static boolean biomesRegistered;
    private static final java.util.List<Object[]> PENDING_TYPES = new java.util.ArrayList<>();

    /** Called when the mods' biomes have been given to the registry: the types asked for before are given to the dictionary. */
    public static void biomesRegistered() {
        biomesRegistered = true;
        for (Object[] each : PENDING_TYPES) {
            net.minecraftforge.common.BiomeDictionary.addTypes((net.minecraft.world.biome.Biome) each[0], (net.minecraftforge.common.BiomeDictionary.Type[]) each[1]);
        }
        PENDING_TYPES.clear();
    }

    /** {@code BiomeDictionary.registerBiomeType(biome, types...)}. */
    public static boolean registerBiomeType(net.minecraft.world.biome.Biome biome, net.minecraftforge.common.BiomeDictionary.Type[] types) {
        if (biomesRegistered) {
            if (!net.minecraftforge.fml.common.registry.ForgeRegistries.BIOMES.containsValue(biome)) GameShims107.lateBiome(biome);
            net.minecraftforge.common.BiomeDictionary.addTypes(biome, types);
        }
        else PENDING_TYPES.add(new Object[]{biome, types});
        return true;
    }

    /** {@code new Fluid(name)}: its textures are the mod's by name. */
    public static net.minecraftforge.fluids.Fluid fluid(String name) {
        return new net.minecraftforge.fluids.Fluid(name, new ResourceLocation("minecraft", "blocks/water_still"), new ResourceLocation("minecraft", "blocks/water_flow"));
    }

    /** {@code BlockFlower.field_149859_a}: the red flowers' names. */
    public static String[] flowerNames() {
        return new String[]{"poppy", "blueOrchid", "allium", "houstonia", "tulipRed", "tulipOrange", "tulipWhite", "tulipPink", "oxeyeDaisy"};
    }

    /** The 1.7.10 names of the mods' entities ("Thaumcraft.Firebat") and the game's, as 1.12's keys. */
    private static final java.util.Map<String, ResourceLocation> ENTITY_NAMES = new java.util.HashMap<>();

    static {
        String[][] vanilla = {{"Zombie", "zombie"}, {"Skeleton", "skeleton"}, {"Spider", "spider"}, {"CaveSpider", "cave_spider"}, {"Creeper", "creeper"}, {"PigZombie", "zombie_pigman"},
                {"Blaze", "blaze"}, {"Enderman", "enderman"}, {"Witch", "witch"}, {"Silverfish", "silverfish"}, {"Slime", "slime"}, {"LavaSlime", "magma_cube"}, {"Ghast", "ghast"},
                {"Pig", "pig"}, {"Sheep", "sheep"}, {"Cow", "cow"}, {"Chicken", "chicken"}, {"Wolf", "wolf"}, {"Villager", "villager"}, {"Bat", "bat"}, {"Squid", "squid"},
                {"WitherBoss", "wither"}, {"EnderDragon", "ender_dragon"}, {"VillagerGolem", "villager_golem"}, {"SnowMan", "snowman"}, {"Ozelot", "ocelot"}, {"EntityHorse", "horse"}};
        for (String[] each : vanilla) ENTITY_NAMES.put(each[0], new ResourceLocation("minecraft", each[1]));
    }

    /** An entity's 1.7.10 name as 1.12's key. */
    public static ResourceLocation entityKey(String name) {
        ResourceLocation known = ENTITY_NAMES.get(name);
        return known != null ? known : new ResourceLocation(name.toLowerCase(java.util.Locale.ROOT).replace('.', ':'));
    }

    /** {@code EntityList.createEntityByName(name, world)}. */
    public static Entity createEntityByName(String name, World world) {
        return net.minecraft.entity.EntityList.createEntityByIDFromName(entityKey(name), world);
    }

    /** {@code EntityList.stringToClassMapping}: by 1.7.10's names. */
    public static java.util.Map<String, Class<? extends Entity>> stringToClassMapping() {
        java.util.Map<String, Class<? extends Entity>> map = new java.util.HashMap<>();
        for (java.util.Map.Entry<String, ResourceLocation> entry : ENTITY_NAMES.entrySet()) {
            Class<? extends Entity> type = net.minecraft.entity.EntityList.getClass(entry.getValue());
            if (type != null) map.put(entry.getKey(), type);
        }
        return map;
    }

    /** {@code EntityRegistry.registerModEntity(class, name, id, mod, range, frequency, velocity)}. */
    public static void registerModEntity(Class<? extends net.minecraft.entity.Entity> type, String name, int id, Object mod, int range, int frequency, boolean velocity) {
        String modid = GameShims107.current();
        ENTITY_NAMES.put(GameShims107.currentOriginal() + "." + name, new ResourceLocation(modid, name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_")));
        // 1.12 keeps the ids by the mod container: the entities are Portium's, under ids that its own don't use.
        Object container = net.minecraftforge.fml.common.Loader.instance().getIndexedModList().get(com.michaelsebero.portium.Portium.MODID).getMod();
        net.minecraftforge.fml.common.registry.EntityRegistry.registerModEntity(new ResourceLocation(modid, name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_")),
                type, modid + "." + name, 1000 + id, container, range, frequency, velocity);
    }

    /** {@code GameRegistry.findUniqueIdentifierFor(item)}. */
    public static com.michaelsebero.portium.mods107.api.UniqueIdentifier uniqueIdentifier(net.minecraft.item.Item item) {
        ResourceLocation name = item.getRegistryName();
        return name == null ? null : new com.michaelsebero.portium.mods107.api.UniqueIdentifier(name.toString());
    }

    public static com.michaelsebero.portium.mods107.api.UniqueIdentifier uniqueIdentifier(net.minecraft.block.Block block) {
        ResourceLocation name = block.getRegistryName();
        return name == null ? null : new com.michaelsebero.portium.mods107.api.UniqueIdentifier(name.toString());
    }

    /** {@code VillagerRegistry.registerVillagerId(id)} and its relatives: villagers are the game's (the trades of mods' professions aren't made yet). */
    public static void registerVillagerId(net.minecraftforge.fml.common.registry.VillagerRegistry registry, int id) {}

    public static void registerVillagerSkin(net.minecraftforge.fml.common.registry.VillagerRegistry registry, int id, ResourceLocation skin) {}

    public static void registerVillageTradeHandler(net.minecraftforge.fml.common.registry.VillagerRegistry registry, int id, com.michaelsebero.portium.mods107.api.IVillageTradeHandler handler) {}

    public static void registerVillageCreationHandler(net.minecraftforge.fml.common.registry.VillagerRegistry registry, com.michaelsebero.portium.mods107.api.IVillageCreationHandler handler) {}

    /**
     * {@code fluid.getID()}: Forge's own number for it, the one {@code FluidRegistry.getRegisteredFluidIDs()} gives (1.7.10
     * code walks those ids and looks fluids up by them: a decanting golem), -1 for an unregistered fluid.
     */
    @SuppressWarnings("deprecation")
    public static int fluidId(net.minecraftforge.fluids.Fluid fluid) {
        if (fluid == null) return -1;
        Integer id = net.minecraftforge.fluids.FluidRegistry.getRegisteredFluidIDs().get(net.minecraftforge.fluids.FluidRegistry.getFluid(fluid.getName()));
        return id == null ? -1 : id;
    }

    /** {@code fluidStack.fluidID}. */
    public static int fluidStackId(net.minecraftforge.fluids.FluidStack stack) {
        return fluidId(stack.getFluid());
    }

    /** {@code fluid.setIcons(still, flowing)}: the textures are the stand-in's. */
    public static net.minecraftforge.fluids.Fluid setFluidIcons(net.minecraftforge.fluids.Fluid fluid, com.michaelsebero.portium.mods107.api.IIcon still, com.michaelsebero.portium.mods107.api.IIcon flowing) {
        return fluid;
    }

    /** {@code fluid.getIcon()}: its still texture (a decanting golem draws the water it carries), on the client. */
    public static com.michaelsebero.portium.mods107.api.IIcon fluidIcon(net.minecraftforge.fluids.Fluid fluid) {
        if (fluid == null || fluid.getStill() == null) return null;
        return LegacyBlocks107.vanillaSpriteIcon(fluid.getStill().toString());
    }

    /** {@code Enchantment.addToBookList(enchantment)}: 1.12's books take any enchantment of the registry. */
    public static void addToBookList(net.minecraft.enchantment.Enchantment enchantment) {}

    // ---- 1.7.10's fields of game classes, read as 1.12's calls

    /** {@code tileEntity.xCoord}. */
    public static int tileX(net.minecraft.tileentity.TileEntity te) {
        return te.getPos().getX();
    }

    public static int tileY(net.minecraft.tileentity.TileEntity te) {
        return te.getPos().getY();
    }

    public static int tileZ(net.minecraft.tileentity.TileEntity te) {
        return te.getPos().getZ();
    }

    /** {@code tileEntity.blockMetadata}. */
    public static int tileMeta(net.minecraft.tileentity.TileEntity te) {
        return te.getWorld() == null ? 0 : com.michaelsebero.portium.mods107.shim.LegacyBlocks107.meta(te.getWorld(), te.getPos().getX(), te.getPos().getY(), te.getPos().getZ());
    }

    /** {@code tileEntity.blockType}. */
    public static net.minecraft.block.Block tileBlock(net.minecraft.tileentity.TileEntity te) {
        return te.getWorld() == null ? net.minecraft.init.Blocks.AIR : te.getWorld().getBlockState(te.getPos()).getBlock();
    }

    /** {@code world.difficultySetting}. */
    public static net.minecraft.world.EnumDifficulty difficulty(World world) {
        return world.getDifficulty();
    }

    /** {@code world.skylightSubtracted}. */
    public static int skylightSubtracted(World world) {
        return world.getSkylightSubtracted();
    }

    /** {@code provider.dimensionId}. */
    public static int dimensionId(net.minecraft.world.WorldProvider provider) {
        return provider.getDimension();
    }

    /** {@code entity.ridingEntity}. */
    public static Entity ridingEntity(Entity entity) {
        return entity.getRidingEntity();
    }

    /** {@code entity.riddenByEntity}. */
    public static Entity riddenByEntity(Entity entity) {
        return entity.getPassengers().isEmpty() ? null : entity.getPassengers().get(0);
    }

    /** {@code new S35PacketUpdateTileEntity(x, y, z, meta, tag)}. */
    public static net.minecraft.network.play.server.SPacketUpdateTileEntity tilePacket(int x, int y, int z, int meta, net.minecraft.nbt.NBTTagCompound tag) {
        return new net.minecraft.network.play.server.SPacketUpdateTileEntity(new net.minecraft.util.math.BlockPos(x, y, z), meta, tag);
    }

    /** {@code new Block.SoundType(name, volume, pitch)}. */
    public static net.minecraft.block.SoundType soundType(String name, float volume, float pitch) {
        return new com.michaelsebero.portium.mods107.adapter.SoundType107(name, volume, pitch);
    }

    /** {@code BlockDispenser.dispenseBehaviorRegistry}. */
    public static net.minecraft.util.registry.IRegistry<?, ?> dispenseRegistry() {
        return net.minecraft.block.BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY;
    }

    /** {@code entity.dataWatcher}. */
    public static com.michaelsebero.portium.mods107.api.DataWatcher107 dataWatcher(Entity entity) {
        return com.michaelsebero.portium.mods107.api.DataWatcher107.of(entity);
    }

    /** {@code new EntityAIHurtByTarget(creature, callForHelp)}. */
    public static net.minecraft.entity.ai.EntityAIHurtByTarget hurtByTarget(net.minecraft.entity.EntityCreature creature, boolean callForHelp) {
        return new net.minecraft.entity.ai.EntityAIHurtByTarget(creature, callForHelp);
    }

    /** {@code new EntityAINearestAttackableTarget(creature, class, chance, needsSight, nearby)}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static net.minecraft.entity.ai.EntityAINearestAttackableTarget nearestTarget(net.minecraft.entity.EntityCreature creature, Class type, int chance, boolean needsSight, boolean nearby) {
        return new net.minecraft.entity.ai.EntityAINearestAttackableTarget(creature, type, chance, needsSight, nearby, null);
    }

    private static net.minecraft.stats.StatBase dummy;

    /** A stat of 1.7.10's {@code StatList} that 1.12 has no counterpart of. */
    public static synchronized net.minecraft.stats.StatBase dummyStat() {
        if (dummy == null) dummy = new com.michaelsebero.portium.mods107.api.Achievement("dummy", "", 0, 0, net.minecraft.init.Items.BOOK, null);
        return dummy;
    }

    /** {@code biome.biomeID}: 1.7.10's id of a mod's biome, the registry's of the game's. */
    public static int biomeId(net.minecraft.world.biome.Biome biome) {
        if (biome instanceof com.michaelsebero.portium.mods107.adapter.Biome107) return ((com.michaelsebero.portium.mods107.adapter.Biome107) biome).field_76756_M;
        return net.minecraft.world.biome.Biome.getIdForBiome(biome);
    }

    public static float biomeTemperature(net.minecraft.world.biome.Biome biome) {
        return biome.getDefaultTemperature();
    }

    public static float biomeRainfall(net.minecraft.world.biome.Biome biome) {
        return biome.getRainfall();
    }

    public static String biomeName(net.minecraft.world.biome.Biome biome) {
        return com.michaelsebero.portium.util.SideSafe.biomeName(biome);
    }

    /** {@code new WorldGenMinable(block, meta, count, target)}. */
    public static net.minecraft.world.gen.feature.WorldGenMinable minable(net.minecraft.block.Block block, int meta, int count, net.minecraft.block.Block target) {
        return new net.minecraft.world.gen.feature.WorldGenMinable(LegacyBlocks107.stateOf(block, meta), count, net.minecraft.block.state.pattern.BlockMatcher.forBlock(target));
    }

    /** {@code new WorldGenMinable(block, count)}: in stone. */
    public static net.minecraft.world.gen.feature.WorldGenMinable minable(net.minecraft.block.Block block, int count) {
        return new net.minecraft.world.gen.feature.WorldGenMinable(block.getDefaultState(), count);
    }

    /** {@code new WorldGenTallGrass(block, meta)}. */
    public static net.minecraft.world.gen.feature.WorldGenTallGrass tallGrass(net.minecraft.block.Block block, int meta) {
        return new net.minecraft.world.gen.feature.WorldGenTallGrass(net.minecraft.block.BlockTallGrass.EnumType.byMetadata(meta));
    }

    public static int hitX(net.minecraft.util.math.RayTraceResult hit) {
        return hit.getBlockPos() == null ? 0 : hit.getBlockPos().getX();
    }

    public static int hitY(net.minecraft.util.math.RayTraceResult hit) {
        return hit.getBlockPos() == null ? 0 : hit.getBlockPos().getY();
    }

    public static int hitZ(net.minecraft.util.math.RayTraceResult hit) {
        return hit.getBlockPos() == null ? 0 : hit.getBlockPos().getZ();
    }

    /** {@code hit.sideHit}: 1.7.10's side number, -1 for none. */
    public static int hitSide(net.minecraft.util.math.RayTraceResult hit) {
        return hit.sideHit == null ? -1 : hit.sideHit.getIndex();
    }

    /** {@code new MovingObjectPosition(x, y, z, side, vec)}: a block hit. */
    public static net.minecraft.util.math.RayTraceResult rayTrace(int x, int y, int z, int side, net.minecraft.util.math.Vec3d vec) {
        return new net.minecraft.util.math.RayTraceResult(vec, side < 0 ? net.minecraft.util.EnumFacing.UP : net.minecraft.util.EnumFacing.byIndex(side), new net.minecraft.util.math.BlockPos(x, y, z));
    }

    public static net.minecraft.util.math.RayTraceResult rayTrace(int x, int y, int z, int side, net.minecraft.util.math.Vec3d vec, boolean isBlock) {
        return isBlock ? rayTrace(x, y, z, side, vec)
                : new net.minecraft.util.math.RayTraceResult(net.minecraft.util.math.RayTraceResult.Type.MISS, vec, net.minecraft.util.EnumFacing.UP, new net.minecraft.util.math.BlockPos(x, y, z));
    }

    /** {@code ForgeHooks.isToolEffective(stack, block, meta)}. */
    public static boolean toolEffective(net.minecraft.item.ItemStack stack, net.minecraft.block.Block block, int meta) {
        if (stack == null || stack.isEmpty()) return false;
        net.minecraft.block.state.IBlockState state = LegacyBlocks107.stateOf(block, meta);
        for (String tool : stack.getItem().getToolClasses(stack)) if (block.isToolEffective(tool, state)) return true;
        return false;
    }

    private static final java.util.Map<Integer, net.minecraft.world.DimensionType> DIMENSION_TYPES = new java.util.HashMap<>();

    /** {@code DimensionManager.registerProviderType(id, provider, keepLoaded)}: a dimension type of the provider. */
    @SuppressWarnings("unchecked")
    public static boolean registerProviderType(int id, Class provider, boolean keepLoaded) {
        String name = GameShims107.current() + "_" + id;
        net.minecraft.world.DimensionType type = net.minecraft.world.DimensionType.register(name, "_" + name, id, provider, keepLoaded);
        DIMENSION_TYPES.put(id, type);
        DIMENSION_TYPES_BY_CLASS.put(provider, type);
        return true;
    }

    private static final java.util.Map<Class<?>, net.minecraft.world.DimensionType> DIMENSION_TYPES_BY_CLASS = new java.util.HashMap<>();

    /** The dimension type registered for a mod's world provider class. */
    public static net.minecraft.world.DimensionType dimensionTypeOf(Class<?> provider) {
        return DIMENSION_TYPES_BY_CLASS.get(provider);
    }

    /** {@code DimensionManager.registerDimension(dimension, providerType)}. */
    public static void registerDimension(int dimension, int providerType) {
        net.minecraft.world.DimensionType type = DIMENSION_TYPES.get(providerType);
        if (type == null) type = net.minecraft.world.DimensionType.getById(providerType);
        net.minecraftforge.common.DimensionManager.registerDimension(dimension, type);
    }

    /** {@code new Teleporter.PortalPosition(teleporter, x, y, z, time)}. */
    public static net.minecraft.world.Teleporter.PortalPosition portalPosition(net.minecraft.world.Teleporter teleporter, int x, int y, int z, long time) {
        return teleporter.new PortalPosition(new net.minecraft.util.math.BlockPos(x, y, z), time);
    }

    public static int blockX(net.minecraft.util.math.Vec3i pos) {
        return pos.getX();
    }

    public static int blockY(net.minecraft.util.math.Vec3i pos) {
        return pos.getY();
    }

    public static int blockZ(net.minecraft.util.math.Vec3i pos) {
        return pos.getZ();
    }

    /** {@code new WorldChunkManagerHell(biome, rainfall)}. */
    public static net.minecraft.world.biome.BiomeProviderSingle singleBiome(net.minecraft.world.biome.Biome biome, float rainfall) {
        return new net.minecraft.world.biome.BiomeProviderSingle(biome);
    }

    /** {@code ForgeHooks.onBlockBreakEvent(world, gameType, player, x, y, z)}: the event, posted. */
    public static net.minecraftforge.event.world.BlockEvent.BreakEvent blockBreakEvent(World world, net.minecraft.world.GameType type, net.minecraft.entity.player.EntityPlayerMP player, int x, int y, int z) {
        net.minecraft.util.math.BlockPos pos = new net.minecraft.util.math.BlockPos(x, y, z);
        net.minecraftforge.event.world.BlockEvent.BreakEvent event = new net.minecraftforge.event.world.BlockEvent.BreakEvent(world, pos, world.getBlockState(pos), player);
        event.setCanceled(net.minecraftforge.common.ForgeHooks.onBlockBreakEvent(world, type, player, pos) == -1);
        return event;
    }

    /** {@code ForgeEventFactory.fireBlockHarvesting(drops, world, block, x, y, z, meta, fortune, chance, silk, player)}. */
    public static float blockHarvesting(java.util.ArrayList<net.minecraft.item.ItemStack> drops, World world, net.minecraft.block.Block block, int x, int y, int z, int meta, int fortune,
                                        float chance, boolean silk, net.minecraft.entity.player.EntityPlayer player) {
        net.minecraft.util.NonNullList<net.minecraft.item.ItemStack> list = net.minecraft.util.NonNullList.create();
        for (net.minecraft.item.ItemStack stack : drops) if (stack != null) list.add(stack);
        float result = net.minecraftforge.event.ForgeEventFactory.fireBlockHarvesting(list, world, new net.minecraft.util.math.BlockPos(x, y, z), LegacyBlocks107.stateOf(block, meta), fortune, chance, silk, player);
        drops.clear();
        drops.addAll(list);
        return result;
    }

    /** {@code new PopulateChunkEvent.Post(provider, world, random, x, z, village)}. */
    public static net.minecraftforge.event.terraingen.PopulateChunkEvent.Post populatePost(net.minecraft.world.chunk.IChunkProvider provider, World world, java.util.Random random, int x, int z, boolean village) {
        return new net.minecraftforge.event.terraingen.PopulateChunkEvent.Post(null, world, random, x, z, village);
    }

    /** A biome's top and filler blocks, as 1.7.10's blocks (1.12 keeps states). */
    public static net.minecraft.block.Block topBlock(net.minecraft.world.biome.Biome biome) {
        return biome.topBlock.getBlock();
    }

    public static void setTopBlock(net.minecraft.world.biome.Biome biome, net.minecraft.block.Block block) {
        biome.topBlock = block.getDefaultState();
    }

    public static net.minecraft.block.Block fillerBlock(net.minecraft.world.biome.Biome biome) {
        return biome.fillerBlock.getBlock();
    }

    public static void setFillerBlock(net.minecraft.world.biome.Biome biome, net.minecraft.block.Block block) {
        biome.fillerBlock = block.getDefaultState();
    }

    /** {@code provider.hasNoSky}: 1.12 has the opposite, {@code hasSkyLight} (the same id is 1.12's {@code nether}). */
    public static boolean noSky(net.minecraft.world.WorldProvider provider) {
        return !provider.hasSkyLight();
    }

    private static java.lang.reflect.Field skyLight;

    /** {@code provider.hasNoSky = value}: a dimension without sky light (the Outer Lands), not a Nether. */
    public static void setNoSky(net.minecraft.world.WorldProvider provider, boolean value) {
        try {
            if (skyLight == null) {
                java.lang.reflect.Field found;
                try {
                    found = net.minecraft.world.WorldProvider.class.getDeclaredField("field_191067_f");
                } catch (NoSuchFieldException e) {
                    found = net.minecraft.world.WorldProvider.class.getDeclaredField("hasSkyLight");
                }
                found.setAccessible(true);
                skyLight = found;
            }
            skyLight.setBoolean(provider, !value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static java.lang.reflect.Field dimensionField;

    /**
     * {@code provider.dimensionId = id}: the field itself (Forge's {@code dimensionId}), not {@code setDimension}, which a
     * mod's provider overrides and which writes this field first (Witchery's dream world: it went round for ever).
     */
    public static void setDimensionId(net.minecraft.world.WorldProvider provider, int id) {
        try {
            if (dimensionField == null) {
                java.lang.reflect.Field field = net.minecraft.world.WorldProvider.class.getDeclaredField("dimensionId");
                field.setAccessible(true);
                dimensionField = field;
            }
            dimensionField.setInt(provider, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("WorldProvider.dimensionId", e);
        }
    }

    /** {@code piece.coordBaseMode}: 1.7.10's number of its facing, -1 for none. */
    public static int coordBaseMode(net.minecraft.world.gen.structure.StructureComponent piece) {
        return piece.getCoordBaseMode() == null ? -1 : piece.getCoordBaseMode().getHorizontalIndex();
    }

    public static int eventPosX(net.minecraftforge.event.world.BlockEvent event) {
        return event.getPos().getX();
    }

    public static int eventPosY(net.minecraftforge.event.world.BlockEvent event) {
        return event.getPos().getY();
    }

    public static int eventPosZ(net.minecraftforge.event.world.BlockEvent event) {
        return event.getPos().getZ();
    }

    /** {@code biome.color}: 1.12 has none (the map colour was its own). */
    public static int biomeColour(net.minecraft.world.biome.Biome biome) {
        return 0x8DB360;
    }

    /** {@code new FluidStack(id, amount)}: the fluid by its place in the registry. */
    /** {@code new FluidStack(fluidID, amount)}: by Forge's own fluid ids, as {@link #fluidId} and {@link #fluidById} number them. */
    public static net.minecraftforge.fluids.FluidStack fluidStack(int id, int amount) {
        net.minecraftforge.fluids.Fluid fluid = fluidById(id);
        return new net.minecraftforge.fluids.FluidStack(fluid == null ? net.minecraftforge.fluids.FluidRegistry.WATER : fluid, amount);
    }

    public static net.minecraftforge.event.terraingen.PopulateChunkEvent.Pre populatePre(net.minecraft.world.chunk.IChunkProvider provider, World world, java.util.Random random, int x, int z, boolean village) {
        return new net.minecraftforge.event.terraingen.PopulateChunkEvent.Pre(null, world, random, x, z, village);
    }

    private static java.lang.reflect.Field hitPos;

    private static void setHitPos(net.minecraft.util.math.RayTraceResult hit, net.minecraft.util.math.BlockPos pos) {
        try {
            if (hitPos == null) {
                hitPos = net.minecraft.util.math.RayTraceResult.class.getDeclaredField(srgOrIn(net.minecraft.util.math.RayTraceResult.class, "field_178783_e", "blockPos"));
                hitPos.setAccessible(true);
            }
            hitPos.set(hit, pos);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("RayTraceResult.blockPos", e);
        }
    }

    private static net.minecraft.util.math.BlockPos hitPosOf(net.minecraft.util.math.RayTraceResult hit) {
        return hit.getBlockPos() == null ? net.minecraft.util.math.BlockPos.ORIGIN : hit.getBlockPos();
    }

    public static void setHitX(net.minecraft.util.math.RayTraceResult hit, int x) {
        net.minecraft.util.math.BlockPos pos = hitPosOf(hit);
        setHitPos(hit, new net.minecraft.util.math.BlockPos(x, pos.getY(), pos.getZ()));
    }

    public static void setHitY(net.minecraft.util.math.RayTraceResult hit, int y) {
        net.minecraft.util.math.BlockPos pos = hitPosOf(hit);
        setHitPos(hit, new net.minecraft.util.math.BlockPos(pos.getX(), y, pos.getZ()));
    }

    public static void setHitZ(net.minecraft.util.math.RayTraceResult hit, int z) {
        net.minecraft.util.math.BlockPos pos = hitPosOf(hit);
        setHitPos(hit, new net.minecraft.util.math.BlockPos(pos.getX(), pos.getY(), z));
    }

    public static void setHitSide(net.minecraft.util.math.RayTraceResult hit, int side) {
        hit.sideHit = side < 0 || side > 5 ? null : net.minecraft.util.EnumFacing.byIndex(side);
    }

    /** {@code new Chunk(world, blocks, metadata, x, z)}: 1.7.10's arrays, a column of (x * 16 + z) * height + y. */
    public static net.minecraft.world.chunk.Chunk chunk(World world, net.minecraft.block.Block[] blocks, byte[] meta, int x, int z) {
        net.minecraft.world.chunk.ChunkPrimer primer = new net.minecraft.world.chunk.ChunkPrimer();
        int height = blocks.length / 256;
        for (int bx = 0; bx < 16; bx++) {
            for (int bz = 0; bz < 16; bz++) {
                for (int by = 0; by < height && by < 256; by++) {
                    int index = (bx * 16 + bz) * height + by;
                    net.minecraft.block.Block block = blocks[index];
                    if (block != null && block != net.minecraft.init.Blocks.AIR) primer.setBlockState(bx, by, bz, LegacyBlocks107.stateOf(block, meta == null ? 0 : meta[index] & 15));
                }
            }
        }
        return new net.minecraft.world.chunk.Chunk(world, primer, x, z);
    }

    public static String srgOrMethod(Class<?> type, String id, String readable) {
        for (java.lang.reflect.Method method : type.getDeclaredMethods()) if (method.getName().equals(id)) return id;
        return readable;
    }

    /** {@code FluidRegistry.getFluid(id)}: by its place in the registry's order. */
    @SuppressWarnings("deprecation")
    public static net.minecraftforge.fluids.Fluid fluidById(int id) {
        for (java.util.Map.Entry<net.minecraftforge.fluids.Fluid, Integer> entry : net.minecraftforge.fluids.FluidRegistry.getRegisteredFluidIDs().entrySet()) {
            if (entry.getValue() == id) return entry.getKey();
        }
        return null;
    }

    /** {@code category.addCrashSectionCallable(name, callable)}. */
    public static void crashDetail(net.minecraft.crash.CrashReportCategory category, String name, java.util.concurrent.Callable<?> callable) {
        category.addDetail(name, () -> String.valueOf(callable.call()));
    }

    /** {@code furnace.furnaceCookTime} and {@code furnaceBurnTime}: 1.12's furnace fields 2 and 0. */
    public static int furnaceCookTime(net.minecraft.tileentity.TileEntityFurnace furnace) {
        return furnace.getField(2);
    }

    public static void setFurnaceCookTime(net.minecraft.tileentity.TileEntityFurnace furnace, int value) {
        furnace.setField(2, value);
    }

    public static int furnaceBurnTime(net.minecraft.tileentity.TileEntityFurnace furnace) {
        return furnace.getField(0);
    }

    public static void setFurnaceBurnTime(net.minecraft.tileentity.TileEntityFurnace furnace, int value) {
        furnace.setField(0, value);
    }

    /** 1.7.10's {@code world.func_147462_b(x, y, z)}: the regional difficulty, 1.12's clamped local difficulty. */
    public static float tension(World world, double x, double y, double z) {
        return world.getDifficultyForLocation(new net.minecraft.util.math.BlockPos(x, y, z)).getClampedAdditionalDifficulty();
    }
}
