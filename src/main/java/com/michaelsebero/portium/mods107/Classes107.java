package com.michaelsebero.portium.mods107;

import java.util.HashMap;
import java.util.Map;

/**
 * Which 1.12 class a 1.7.10 class is: Forge's FML moved from {@code cpw.mods.fml} to {@code net.minecraftforge.fml}, and 1.8 to 1.12
 * renamed or moved a good many of Minecraft's own (the vectors and boxes into {@code util.math}, chat components into
 * {@code util.text}, packets from {@code S35Packet...} to {@code SPacket...}). A class that keeps its name and package is left as it is.
 * Entries here only rename: a renamed class whose members differ (a vector's fields, a biome's methods) also needs its members
 * redirected ({@link Redirects107}).
 */
final class Classes107 {

    private static final Map<String, String> RENAMED = new HashMap<>();

    private static void put(String from, String to) {
        RENAMED.put(from, to);
    }

    static {
        String util = "net/minecraft/util/";
        put(util + "Vec3", util + "math/Vec3d");
        put(util + "AxisAlignedBB", util + "math/AxisAlignedBB");
        put(util + "MathHelper", util + "math/MathHelper");
        put(util + "MovingObjectPosition", util + "math/RayTraceResult");
        put(util + "MovingObjectPosition$MovingObjectType", util + "math/RayTraceResult$Type");
        put(util + "ChatComponentText", util + "text/TextComponentString");
        put(util + "ChatComponentTranslation", util + "text/TextComponentTranslation");
        put(util + "EnumChatFormatting", util + "text/TextFormatting");
        put(util + "StatCollector", util + "text/translation/I18n");
        put("net/minecraft/world/ChunkCoordIntPair", util + "math/ChunkPos");
        put("net/minecraft/world/WorldSavedData", "net/minecraft/world/storage/WorldSavedData");
        put("net/minecraft/world/WorldSettings$GameType", "net/minecraft/world/GameType");
        put("net/minecraft/world/biome/BiomeGenBase", "net/minecraft/world/biome/Biome");
        put("net/minecraft/world/biome/BiomeGenBase$SpawnListEntry", "net/minecraft/world/biome/Biome$SpawnListEntry");
        put("net/minecraft/world/biome/WorldChunkManager", "net/minecraft/world/biome/BiomeProvider");
        put("net/minecraft/world/biome/WorldChunkManagerHell", "net/minecraft/world/biome/BiomeProviderSingle");
        put("net/minecraft/block/Block$SoundType", "net/minecraft/block/SoundType");
        put("net/minecraft/client/entity/EntityClientPlayerMP", "net/minecraft/client/entity/EntityPlayerSP");
        put("net/minecraft/client/particle/EffectRenderer", "net/minecraft/client/particle/ParticleManager");
        put("net/minecraft/client/particle/EntityFX", "net/minecraft/client/particle/Particle");
        put("net/minecraft/entity/boss/EntityDragonPart", "net/minecraft/entity/MultiPartEntityPart");
        put("net/minecraft/client/particle/EntityDiggingFX", "net/minecraft/client/particle/ParticleDigging");
        put("net/minecraft/client/particle/EntityLavaFX", "net/minecraft/client/particle/ParticleLava");
        put("net/minecraft/inventory/ICrafting", "net/minecraft/inventory/IContainerListener");
        put("net/minecraft/entity/ai/attributes/BaseAttributeMap", "net/minecraft/entity/ai/attributes/AbstractAttributeMap");
        put("net/minecraft/pathfinding/PathEntity", "net/minecraft/pathfinding/Path");
        put("net/minecraft/server/management/ItemInWorldManager", "net/minecraft/server/management/PlayerInteractionManager");
        put("net/minecraft/server/management/ServerConfigurationManager", "net/minecraft/server/management/PlayerList");
        put("net/minecraft/network/play/server/S35PacketUpdateTileEntity", "net/minecraft/network/play/server/SPacketUpdateTileEntity");
        put("net/minecraft/network/play/server/S25PacketBlockBreakAnim", "net/minecraft/network/play/server/SPacketBlockBreakAnim");
        put("net/minecraft/network/play/server/S2BPacketChangeGameState", "net/minecraft/network/play/server/SPacketChangeGameState");
        put("net/minecraftforge/common/util/ForgeDirection", "com/michaelsebero/portium/mods107/api/ForgeDirection");
        put(util + "IChatComponent", util + "text/ITextComponent");
        put(util + "ChatStyle", util + "text/Style");
        put(util + "Facing", "com/michaelsebero/portium/mods107/api/Facing");
        put("net/minecraftforge/fluids/IFluidHandler", "com/michaelsebero/portium/mods107/api/IFluidHandler");
        put("net/minecraftforge/fluids/FluidContainerRegistry", "com/michaelsebero/portium/mods107/api/FluidContainerRegistry");
        // Classes 1.12 dropped, stood in for by Portium's own.
        String api = "com/michaelsebero/portium/mods107/api/";
        put("cpw/mods/fml/common/registry/VillagerRegistry$IVillageTradeHandler", api + "IVillageTradeHandler");
        put("cpw/mods/fml/common/registry/VillagerRegistry$IVillageCreationHandler", api + "IVillageCreationHandler");
        put("cpw/mods/fml/common/registry/GameRegistry$UniqueIdentifier", api + "UniqueIdentifier");
        put("net/minecraftforge/client/IItemRenderer", api + "IItemRenderer");
        put("net/minecraftforge/client/IItemRenderer$ItemRenderType", api + "IItemRenderer$ItemRenderType");
        put("net/minecraftforge/client/IItemRenderer$ItemRendererHelper", api + "IItemRenderer$ItemRendererHelper");
        put("cpw/mods/fml/client/registry/ISimpleBlockRenderingHandler", api + "ISimpleBlockRenderingHandler");
        put("net/minecraft/client/renderer/RenderBlocks", api + "RenderBlocks");
        put("net/minecraft/world/biome/BiomeGenBase$Height", api + "BiomeHeight");
        put("net/minecraftforge/client/model/IModelCustom", api + "IModelCustom");
        put("net/minecraftforge/client/model/AdvancedModelLoader", api + "AdvancedModelLoader");
        put("net/minecraft/util/IIcon", api + "IIcon");
        put("net/minecraft/client/renderer/texture/IIconRegister", api + "IIconRegister");
        put("net/minecraft/entity/boss/IBossDisplayData", api + "IBossDisplayData");
        put("net/minecraft/util/ChunkCoordinates", api + "ChunkCoordinates");
        put("net/minecraftforge/event/entity/player/EntityInteractEvent", "net/minecraftforge/event/entity/player/PlayerInteractEvent$EntityInteract");
        put("net/minecraftforge/event/entity/player/PlayerUseItemEvent$Start", "net/minecraftforge/event/entity/living/LivingEntityUseItemEvent$Start");
        put("net/minecraftforge/event/entity/player/PlayerUseItemEvent$Tick", "net/minecraftforge/event/entity/living/LivingEntityUseItemEvent$Tick");
        put("net/minecraftforge/event/entity/player/PlayerUseItemEvent$Stop", "net/minecraftforge/event/entity/living/LivingEntityUseItemEvent$Stop");
        put("net/minecraftforge/event/entity/player/PlayerUseItemEvent$Finish", "net/minecraftforge/event/entity/living/LivingEntityUseItemEvent$Finish");
        put("net/minecraft/entity/ai/EntityAIArrowAttack", "net/minecraft/entity/ai/EntityAIAttackRanged");
        put(util + "RegistryDefaulted", util + "registry/RegistryDefaulted");
        put(util + "IRegistry", util + "registry/IRegistry");
        put(util + "RegistryNamespaced", util + "registry/RegistryNamespaced");
        put(util + "RegistrySimple", util + "registry/RegistrySimple");
        put("net/minecraft/stats/Achievement", api + "Achievement");
        put("net/minecraft/stats/AchievementList", api + "AchievementList");
        put("net/minecraft/world/ChunkPosition", api + "ChunkPosition");
        put("net/minecraftforge/fluids/FluidContainerRegistry$FluidContainerData", api + "FluidContainerRegistry$FluidContainerData");
        put("net/minecraft/client/gui/achievement/GuiAchievements", api + "GuiAchievements");
        put("net/minecraft/client/renderer/IconFlipped", api + "IconFlipped");
        put("net/minecraft/command/IEntitySelector", api + "IEntitySelector107");
        put(util + "WeightedRandomFishable", api + "WeightedRandomFishable");
        put(util + "Direction", api + "Direction");
        put("net/minecraftforge/event/entity/player/PlayerInteractEvent$Action", api + "PlayerInteractAction");
        put("cpw/mods/fml/common/registry/GameData", api + "GameData");
        put("cpw/mods/fml/common/registry/FMLControlledNamespacedRegistry", api + "FMLControlledNamespacedRegistry");
        put("cpw/mods/fml/client/IModGuiFactory$RuntimeOptionGuiHandler", api + "RuntimeOptionGuiHandler");
        put("net/minecraft/stats/StatFileWriter", "net/minecraft/stats/StatisticsManager");
        put("net/minecraft/entity/DataWatcher", api + "DataWatcher107");
        put("net/minecraft/entity/boss/BossStatus", api + "BossStatus");
        put(util + "WeightedRandomChestContent", api + "WeightedRandomChestContent");
        put("net/minecraftforge/common/ChestGenHooks", api + "ChestGenHooks");
        put(util + "LongHashMap", api + "LongHashMap");
        put("net/minecraft/client/particle/EntitySpellParticleFX", "net/minecraft/client/particle/ParticleSpell");
        put("net/minecraft/client/renderer/Tessellator", api + "Tessellator107");
        put("net/minecraft/client/renderer/entity/RenderItem", "com/michaelsebero/portium/mods107/adapter/RenderItem107");
        // Ars Magica 2 and Witchery (2026-11-26).
        put("net/minecraft/entity/ai/EntityAIAttackOnCollide", api + "EntityAIAttackOnCollide107");
        put("net/minecraft/inventory/SlotFurnace", "net/minecraft/inventory/SlotFurnaceOutput");
        put("net/minecraftforge/common/IExtendedEntityProperties", api + "IExtendedEntityProperties");
        put("net/minecraft/entity/player/EntityPlayer$EnumStatus", "net/minecraft/entity/player/EntityPlayer$SleepResult");
        put("net/minecraft/network/play/server/S08PacketPlayerPosLook", "net/minecraft/network/play/server/SPacketPlayerPosLook");
        put("net/minecraft/network/play/server/S1DPacketEntityEffect", "net/minecraft/network/play/server/SPacketEntityEffect");
        put("net/minecraft/network/play/server/S14PacketEntity$S17PacketEntityLookMove", "net/minecraft/network/play/server/SPacketEntity$S17PacketEntityLookMove");
        put("net/minecraft/network/play/server/S26PacketMapChunkBulk", "net/minecraft/network/play/server/SPacketChunkData");
        put("net/minecraft/network/play/client/C03PacketPlayer$C05PacketPlayerLook", "net/minecraft/network/play/client/CPacketPlayer$Rotation");
        put("net/minecraft/world/gen/ChunkProviderGenerate", "net/minecraft/world/gen/ChunkGeneratorOverworld");
        put("net/minecraftforge/event/terraingen/BiomeEvent$GetVillageBlockMeta", api + "GetVillageBlockMeta107");
        put("cpw/mods/fml/common/registry/GameRegistry$Type", api + "GameRegistryType107");
        put("cpw/mods/fml/common/event/FMLMissingMappingsEvent", api + "FMLMissingMappingsEvent107");
        put("cpw/mods/fml/common/event/FMLMissingMappingsEvent$MissingMapping", api + "FMLMissingMappingsEvent107$MissingMapping");
        put("net/minecraft/block/BlockWood", api + "BlockWood107");
        put("net/minecraft/block/BlockLeavesBase", api + "BlockLeavesBase107");
        put("cpw/mods/fml/common/registry/LanguageRegistry", api + "LanguageRegistry107");
        put("net/minecraft/world/gen/feature/WorldGenFlowers", api + "WorldGenFlowers107");
        put("net/minecraftforge/event/entity/player/AchievementEvent", api + "AchievementEvent107");
        put("net/minecraft/client/renderer/entity/RenderCreeper", api + "RenderCreeper107");
        put("net/minecraftforge/client/model/obj/WavefrontObject", api + "WavefrontObject");
        put("net/minecraft/item/ItemEditableBook", "net/minecraft/item/ItemWrittenBook");
        // Witchery, third round.
        put("net/minecraft/event/ClickEvent", "net/minecraft/util/text/event/ClickEvent");
        put("net/minecraft/event/ClickEvent$Action", "net/minecraft/util/text/event/ClickEvent$Action");
        put("net/minecraft/event/HoverEvent", "net/minecraft/util/text/event/HoverEvent");
        put("net/minecraft/event/HoverEvent$Action", "net/minecraft/util/text/event/HoverEvent$Action");
        put("net/minecraft/world/gen/feature/WorldGenForest", "net/minecraft/world/gen/feature/WorldGenBirchTree");
        put("net/minecraft/world/gen/ChunkProviderHell", "net/minecraft/world/gen/ChunkGeneratorHell");
        put("net/minecraftforge/client/event/sound/PlaySoundEvent17", "net/minecraftforge/client/event/sound/PlaySoundEvent");
        put("net/minecraft/client/renderer/texture/TextureCompass", api + "TextureCompass107");
        put("net/minecraftforge/event/terraingen/BiomeEvent$GetVillageBlockID", api + "GetVillageBlockID107");
        put("net/minecraft/client/gui/achievement/GuiAchievement", api + "GuiAchievement107");
        // 1.7.10's wooden slab (whole or half by its constructor) is a slab of wood; 1.12's is the planks' variants.
        put("net/minecraft/block/BlockWoodSlab", "net/minecraft/block/BlockSlab");
        put("net/minecraft/client/particle/EntitySmokeFX", api + "ParticleSmoke107");
        put("net/minecraft/client/renderer/entity/RendererLivingEntity", "net/minecraft/client/renderer/entity/RenderLivingBase");
        put("net/minecraft/world/gen/ChunkProviderFlat", "net/minecraft/world/gen/ChunkGeneratorFlat");
        put("net/minecraft/network/play/client/C0CPacketInput", "net/minecraft/network/play/client/CPacketInput");
        put("net/minecraft/network/play/server/S1EPacketRemoveEntityEffect", "net/minecraft/network/play/server/SPacketRemoveEntityEffect");
        put("net/minecraftforge/event/brewing/PotionBrewedEvent", api + "PotionBrewedEvent107");
    }

    private static Map<String, String> reverse;

    /** The 1.7.10 name of a 1.12 class named here (the name itself if nothing here renames to it). */
    static synchronized String raw(String modern) {
        if (reverse == null) {
            reverse = new HashMap<>();
            for (Map.Entry<String, String> entry : RENAMED.entrySet()) reverse.putIfAbsent(entry.getValue(), entry.getKey());
        }
        return reverse.getOrDefault(modern, modern);
    }

    /** The 1.12 name for a 1.7.10 class name (internal form), or the name itself. */
    static String map(String name, java.util.function.Predicate<String> existsIn112) {
        String renamed = RENAMED.get(name);
        if (renamed != null) return renamed;
        if (name.startsWith("cpw/mods/fml/")) {
            String moved = "net/minecraftforge/fml/" + name.substring("cpw/mods/fml/".length());
            if (existsIn112.test(moved)) return moved;
        }
        return name;
    }

    private Classes107() {}
}
