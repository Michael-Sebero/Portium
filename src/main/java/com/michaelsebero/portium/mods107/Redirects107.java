package com.michaelsebero.portium.mods107;

import java.util.HashMap;
import java.util.Map;

/**
 * Members of 1.7.10 that 1.12 has differently: a call becomes a static call on a shim (the receiver first), a field read a call of a
 * getter. Keys use the 1.7.10 owner and SRG id; targets are "class.method(descriptor)" in 1.12's types. Grown as the report lists them.
 */
final class Redirects107 {

    /** Method redirects by "owner.name(desc)ret" of 1.7.10. */
    static final Map<String, String> METHODS = new HashMap<>();
    /** Field read redirects by "owner.name:desc". */
    static final Map<String, String> FIELDS = new HashMap<>();

    /** Constructors by "owner.<init>(desc)V" of 1.7.10: {@code new} becomes a static factory call. */
    static final Map<String, String> CONSTRUCTORS = new HashMap<>();
    /** A static or instance field of 1.7.10 that is another class's or another name's in 1.12: "owner.name" -> "newOwner.newName". */
    static final Map<String, String> FIELD_RENAMES = new HashMap<>();
    /** Superclasses that a 1.7.10 class extends in place of 1.7.10's: the adapter has 1.7.10's methods and passes 1.12's calls to them. */
    static final Map<String, String> ADAPTED = new HashMap<>();
    /** Fields read and written by static helpers: "owner.name:desc" -> "reader|writer" ("-" drops a write). */
    static final Map<String, String> STATIC_ACCESSORS = new HashMap<>();
    /** Fields that 1.12 has as a getter and a setter: "owner.name" -> "getter,setter" (a read or a write is that call on the object). */
    static final Map<String, String> ACCESSORS = new HashMap<>();

    /** Classes whose statics 1.12 keeps in another class: "owner" -> "holder". */
    static final Map<String, String> STATIC_HOLDERS = new HashMap<>();

    /** Methods 1.12 made final or took away, called under the name of what takes their place: "name+desc" -> "name". */
    static final Map<String, String> METHOD_RENAMES = new HashMap<>();

    /** Game classes whose descendants take a copy of Portium's adapter made for them (TraitCopy107): "root" -> templates (internal names), the last the adapter. */
    static final Map<String, String[]> TRAITS = new java.util.LinkedHashMap<>();

    /**
     * 1.12 methods a mod overrides that 1.12 calls where 1.7.10 didn't (a display name for the stats, made from a bare stack): the override is renamed
     * ("name+desc" -> new name) and the adapter's method calls it, falling back to the game's if it throws.
     */
    static final Map<String, String> GUARDED = new HashMap<>();

    private static final String SHIMS = "com.michaelsebero.portium.mods107.shim.";

    private static void method(String owner, String name, String desc, String shim, String shimName, String shimDesc) {
        METHODS.put(owner + "." + name + desc, SHIMS + shim + "." + shimName + shimDesc);
    }

    static {
        String item = "Lnet/minecraft/item/Item;";
        String stack = "Lnet/minecraft/item/ItemStack;";
        // Registering: 1.12 takes registrations as the registry events come; they are kept until then.
        method("cpw/mods/fml/common/registry/GameRegistry", "registerItem", "(" + item + "Ljava/lang/String;Ljava/lang/String;)" + item, "GameShims107", "registerItem",
                "(" + item + "Ljava/lang/String;Ljava/lang/String;)" + item);
        method("cpw/mods/fml/common/network/NetworkRegistry", "registerGuiHandler", "(Ljava/lang/Object;Lcpw/mods/fml/common/network/IGuiHandler;)V", "GameShims107",
                "registerGuiHandler", "(Lnet/minecraftforge/fml/common/network/NetworkRegistry;Ljava/lang/Object;Lnet/minecraftforge/fml/common/network/IGuiHandler;)V");
        method("cpw/mods/fml/common/registry/GameRegistry", "registerItem", "(" + item + "Ljava/lang/String;)" + item, "GameShims107", "registerItem", "(" + item + "Ljava/lang/String;)" + item);
        String block = "Lnet/minecraft/block/Block;";
        method("cpw/mods/fml/common/registry/GameRegistry", "registerBlock", "(" + block + "Ljava/lang/String;)" + block, "GameShims107", "registerBlock", "(" + block + "Ljava/lang/String;)" + block);
        method("cpw/mods/fml/common/registry/GameRegistry", "registerBlock", "(" + block + "Ljava/lang/Class;Ljava/lang/String;)" + block, "GameShims107", "registerBlock",
                "(" + block + "Ljava/lang/Class;Ljava/lang/String;)" + block);
        String recipe = "Lnet/minecraft/item/crafting/IRecipe;";
        method("cpw/mods/fml/common/registry/GameRegistry", "addRecipe", "(" + recipe + ")V", "GameShims107", "addRecipe", "(" + recipe + ")V");
        method("cpw/mods/fml/common/registry/GameRegistry", "addRecipe", "(" + stack + "[Ljava/lang/Object;)V", "GameShims107", "addRecipe", "(" + stack + "[Ljava/lang/Object;)V");
        method("cpw/mods/fml/common/registry/GameRegistry", "addShapedRecipe", "(" + stack + "[Ljava/lang/Object;)" + recipe, "GameShims107", "addShapedRecipe", "(" + stack + "[Ljava/lang/Object;)" + recipe);
        method("cpw/mods/fml/common/registry/GameRegistry", "addShapelessRecipe", "(" + stack + "[Ljava/lang/Object;)V", "GameShims107", "addShapelessRecipe", "(" + stack + "[Ljava/lang/Object;)V");
        CONSTRUCTORS.put("net/minecraftforge/oredict/ShapedOreRecipe.<init>(" + stack + "[Ljava/lang/Object;)V", SHIMS + "GameShims107.shapedOre(" + stack + "[Ljava/lang/Object;)Lnet/minecraftforge/oredict/ShapedOreRecipe;");
        CONSTRUCTORS.put("net/minecraftforge/oredict/ShapelessOreRecipe.<init>(" + stack + "[Ljava/lang/Object;)V", SHIMS + "GameShims107.shapelessOre(" + stack + "[Ljava/lang/Object;)Lnet/minecraftforge/oredict/ShapelessOreRecipe;");
        method("cpw/mods/fml/common/registry/EntityRegistry", "registerModEntity", "(Ljava/lang/Class;Ljava/lang/String;ILjava/lang/Object;IIZ)V", "WorldShims107", "registerModEntity",
                "(Ljava/lang/Class;Ljava/lang/String;ILjava/lang/Object;IIZ)V");
        String unique = "Lcom/michaelsebero/portium/mods107/api/UniqueIdentifier;";
        method("cpw/mods/fml/common/registry/GameRegistry", "findUniqueIdentifierFor", "(" + item + ")Lcpw/mods/fml/common/registry/GameRegistry$UniqueIdentifier;", "WorldShims107", "uniqueIdentifier", "(" + item + ")" + unique);
        method("cpw/mods/fml/common/registry/GameRegistry", "findUniqueIdentifierFor", "(" + block + ")Lcpw/mods/fml/common/registry/GameRegistry$UniqueIdentifier;", "WorldShims107", "uniqueIdentifier", "(" + block + ")" + unique);
        method("cpw/mods/fml/common/registry/VillagerRegistry", "registerVillagerId", "(I)V", "WorldShims107", "registerVillagerId", "(Lnet/minecraftforge/fml/common/registry/VillagerRegistry;I)V");
        method("cpw/mods/fml/common/registry/VillagerRegistry", "registerVillagerSkin", "(ILnet/minecraft/util/ResourceLocation;)V", "WorldShims107", "registerVillagerSkin", "(Lnet/minecraftforge/fml/common/registry/VillagerRegistry;ILnet/minecraft/util/ResourceLocation;)V");
        method("cpw/mods/fml/common/registry/VillagerRegistry", "registerVillageTradeHandler", "(ILcpw/mods/fml/common/registry/VillagerRegistry$IVillageTradeHandler;)V", "WorldShims107",
                "registerVillageTradeHandler", "(Lnet/minecraftforge/fml/common/registry/VillagerRegistry;ILcom/michaelsebero/portium/mods107/api/IVillageTradeHandler;)V");
        method("cpw/mods/fml/common/registry/VillagerRegistry", "registerVillageCreationHandler", "(Lcpw/mods/fml/common/registry/VillagerRegistry$IVillageCreationHandler;)V", "WorldShims107",
                "registerVillageCreationHandler", "(Lnet/minecraftforge/fml/common/registry/VillagerRegistry;Lcom/michaelsebero/portium/mods107/api/IVillageCreationHandler;)V");
        String fluid = "Lnet/minecraftforge/fluids/Fluid;";
        method("net/minecraftforge/fluids/Fluid", "getID", "()I", "WorldShims107", "fluidId", "(" + fluid + ")I");
        FIELDS.put("net/minecraftforge/fluids/FluidStack.fluidID:I", SHIMS + "WorldShims107.fluidStackId(Lnet/minecraftforge/fluids/FluidStack;)I");
        method("net/minecraftforge/fluids/Fluid", "setIcons", "(Lnet/minecraft/util/IIcon;Lnet/minecraft/util/IIcon;)" + fluid, "WorldShims107", "setFluidIcons",
                "(" + fluid + "Lcom/michaelsebero/portium/mods107/api/IIcon;Lcom/michaelsebero/portium/mods107/api/IIcon;)" + fluid);
        method("net/minecraftforge/fluids/Fluid", "getIcon", "()Lnet/minecraft/util/IIcon;", "WorldShims107", "fluidIcon", "(" + fluid + ")Lcom/michaelsebero/portium/mods107/api/IIcon;");
        // Items and stacks.
        method("net/minecraft/item/ItemStack", "func_77949_a", "(Lnet/minecraft/nbt/NBTTagCompound;)" + stack, "ItemShims107", "loadItemStackFromNBT",
                "(Lnet/minecraft/nbt/NBTTagCompound;)" + stack);
        FIELD_RENAMES.put("net/minecraft/item/EnumRarity.rare", "net/minecraft/item/EnumRarity.RARE");
        // 1.7.10's static stack comparisons took null for "no stack"; 1.12's throw on it (a golem's empty hands).
        method("net/minecraft/item/ItemStack", "func_77989_b", "(" + stack + stack + ")Z", "ItemShims107", "areItemStacksEqual", "(" + stack + stack + ")Z");
        method("net/minecraft/item/ItemStack", "func_77970_a", "(" + stack + stack + ")Z", "ItemShims107", "areItemStackTagsEqual", "(" + stack + stack + ")Z");
        method("net/minecraftforge/oredict/OreDictionary", "itemMatches", "(" + stack + stack + "Z)Z", "ItemShims107", "itemMatches", "(" + stack + stack + "Z)Z");
        // Crafting: 1.12's manager has no instance, only static finders.
        method("net/minecraft/item/crafting/CraftingManager", "func_77594_a", "()Lnet/minecraft/item/crafting/CraftingManager;", "ItemShims107", "craftingManager",
                "()" + "Lnet/minecraft/item/crafting/CraftingManager;");
        method("net/minecraft/item/crafting/CraftingManager", "func_82787_a", "(Lnet/minecraft/inventory/InventoryCrafting;Lnet/minecraft/world/World;)" + stack,
                "ItemShims107", "findMatchingRecipe", "(Lnet/minecraft/item/crafting/CraftingManager;Lnet/minecraft/inventory/InventoryCrafting;Lnet/minecraft/world/World;)" + stack);
        method("net/minecraft/item/crafting/CraftingManager", "func_92103_a", "(" + stack + "[Ljava/lang/Object;)V", "ItemShims107", "addRecipe", "(Lnet/minecraft/item/crafting/CraftingManager;" + stack + "[Ljava/lang/Object;)V");
        method("net/minecraft/item/crafting/CraftingManager", "func_77596_b", "(" + stack + "[Ljava/lang/Object;)V", "ItemShims107", "addShapelessRecipe", "(Lnet/minecraft/item/crafting/CraftingManager;" + stack + "[Ljava/lang/Object;)V");
        method("net/minecraft/item/crafting/CraftingManager", "func_77592_b", "()Ljava/util/List;", "ItemShims107", "recipeList", "(Lnet/minecraft/item/crafting/CraftingManager;)Ljava/util/List;");
        // Packets carry empty stacks as null.
        method("net/minecraft/network/PacketBuffer", "func_150788_a", "(" + stack + ")V", "ItemShims107", "writeStack", "(Lnet/minecraft/network/PacketBuffer;" + stack + ")V");
        method("net/minecraft/network/PacketBuffer", "func_150791_c", "()" + stack, "ItemShims107", "readStack", "(Lnet/minecraft/network/PacketBuffer;)" + stack);
        // Potions: statics live in MobEffects, effects take a potion, not an id.
        FIELD_RENAMES.put("net/minecraft/potion/Potion.field_76422_e", "net/minecraft/init/MobEffects.field_76422_e");
        CONSTRUCTORS.put("net/minecraft/potion/PotionEffect.<init>(IIIZ)V", SHIMS + "PotionShims107.effect(IIIZ)Lnet/minecraft/potion/PotionEffect;");
        // Rendering helpers of the manager.
        METHODS.put("net/minecraft/client/renderer/entity/RenderManager.func_147940_a(Lnet/minecraft/entity/Entity;DDDFF)Z",
                SHIMS + "ClientShims107.renderEntity(Lnet/minecraft/client/renderer/entity/RenderManager;Lnet/minecraft/entity/Entity;DDDFF)Z");
        FIELDS.put("net/minecraft/client/renderer/entity/RenderManager.field_78727_a:Lnet/minecraft/client/renderer/entity/RenderManager;",
                SHIMS + "ClientShims107.renderManager()Lnet/minecraft/client/renderer/entity/RenderManager;");
        FIELDS.put("net/minecraft/potion/Potion.field_76415_H:I", SHIMS + "PotionShims107.id(Lnet/minecraft/potion/Potion;)I");
        // 1.7.10's yOffset (how far a model sits below its position).
        FIELDS.put("net/minecraft/entity/EntityLivingBase.field_70129_M:F", SHIMS + "EntityShims107.yOffset(Lnet/minecraft/entity/Entity;)F");
        FIELDS.put("net/minecraft/entity/player/EntityPlayer.field_70129_M:F", SHIMS + "EntityShims107.yOffset(Lnet/minecraft/entity/Entity;)F");
        FIELDS.put("net/minecraft/entity/Entity.field_70129_M:F", SHIMS + "EntityShims107.yOffset(Lnet/minecraft/entity/Entity;)F");
        // Event handlers: put straight into the listener lists (see EventShims107).
        method("cpw/mods/fml/common/eventhandler/EventBus", "register", "(Ljava/lang/Object;)V", "EventShims107", "register",
                "(Lnet/minecraftforge/fml/common/eventhandler/EventBus;Ljava/lang/Object;)V");
        // A network channel's bus likewise (1.12's would make the listener where the mod's classes can't be seen; the
        // first packet would then drop the connection).
        method("cpw/mods/fml/common/network/FMLEventChannel", "register", "(Ljava/lang/Object;)V", "EventShims107", "registerChannel",
                "(Lnet/minecraftforge/fml/common/network/FMLEventChannel;Ljava/lang/Object;)V");
        method("cpw/mods/fml/common/network/FMLEventChannel", "unregister", "(Ljava/lang/Object;)V", "EventShims107", "unregisterChannel",
                "(Lnet/minecraftforge/fml/common/network/FMLEventChannel;Ljava/lang/Object;)V");
        // A stack's size is a field in 1.7.10, a getter and a setter in 1.12.
        ACCESSORS.put("net/minecraft/item/ItemStack.field_77994_a", "func_190916_E,func_190920_e");
        // Sounds by name.
        method("net/minecraft/world/World", "func_72956_a", "(Lnet/minecraft/entity/Entity;Ljava/lang/String;FF)V", "WorldShims107", "playSoundAtEntity",
                "(Lnet/minecraft/world/World;Ljava/lang/Object;Ljava/lang/String;FF)V");
        // Containers.
        method("net/minecraft/inventory/Container", "func_75131_a", "([Lnet/minecraft/item/ItemStack;)V", "ItemShims107", "putStacksInSlots",
                "(Lnet/minecraft/inventory/Container;[Lnet/minecraft/item/ItemStack;)V");
        ADAPTED.put("net/minecraft/inventory/Slot", "com/michaelsebero/portium/mods107/adapter/Slot107");
        method("net/minecraftforge/common/util/EnumHelper", "addArmorMaterial", "(Ljava/lang/String;I[II)Lnet/minecraft/item/ItemArmor$ArmorMaterial;", "ItemShims107",
                "addArmorMaterial", "(Ljava/lang/String;I[II)Lnet/minecraft/item/ItemArmor$ArmorMaterial;");
        FIELDS.put("net/minecraft/world/biome/WorldChunkManager.allowedBiomes:Ljava/util/ArrayList;", SHIMS + "WorldShims107.allowedBiomes()Ljava/util/ArrayList;");
        method("net/minecraft/world/biome/BiomeGenBase", "func_150565_n", "()[Lnet/minecraft/world/biome/BiomeGenBase;", "WorldShims107", "biomeArray", "()[Lnet/minecraft/world/biome/Biome;");
        method("net/minecraftforge/client/MinecraftForgeClient", "registerItemRenderer", "(Lnet/minecraft/item/Item;Lnet/minecraftforge/client/IItemRenderer;)V", "ClientShims107",
                "registerItemRenderer", "(Lnet/minecraft/item/Item;Lcom/michaelsebero/portium/mods107/api/IItemRenderer;)V");
        method("cpw/mods/fml/client/registry/RenderingRegistry", "getNextAvailableRenderId", "()I", "ClientShims107", "nextRenderId", "()I");
        // The zombie villager model's version (1.7.10 rebuilt a renderer's villager models when it changed): one version.
        method("net/minecraft/client/model/ModelZombieVillager", "func_82897_a", "()I", "ClientShims107", "zombieVillagerModelVersion", "(Lnet/minecraft/client/model/ModelZombieVillager;)I");
        // A model box drawn into a display list by the mod's own model part (a taintacle's): 1.12's box takes the buffer.
        method("net/minecraft/client/model/ModelBox", "func_78245_a", "(Lnet/minecraft/client/renderer/Tessellator;F)V", "ClientShims107", "renderBox",
                "(Lnet/minecraft/client/model/ModelBox;Lcom/michaelsebero/portium/mods107/api/Tessellator107;F)V");
        method("cpw/mods/fml/client/registry/RenderingRegistry", "registerBlockHandler", "(Lcpw/mods/fml/client/registry/ISimpleBlockRenderingHandler;)V", "ClientShims107",
                "registerBlockHandler", "(Lcom/michaelsebero/portium/mods107/api/ISimpleBlockRenderingHandler;)V");
        ADAPTED.put("net/minecraft/world/biome/BiomeGenBase", "com/michaelsebero/portium/mods107/adapter/Biome107");
        String bio = "Lnet/minecraft/world/biome/BiomeGenBase;";
        String bd = "net/minecraftforge/common/BiomeDictionary";
        String type = "Lnet/minecraftforge/common/BiomeDictionary$Type;";
        method(bd, "getBiomesForType", "(" + type + ")[" + bio, "WorldShims107", "biomesForType", "(" + type + ")[Lnet/minecraft/world/biome/Biome;");
        method(bd, "getTypesForBiome", "(" + bio + ")[" + type, "WorldShims107", "typesForBiome", "(Lnet/minecraft/world/biome/Biome;)[" + type);
        method(bd, "isBiomeOfType", "(" + bio + type + ")Z", "WorldShims107", "isBiomeOfType", "(Lnet/minecraft/world/biome/Biome;" + type + ")Z");
        method(bd, "registerBiomeType", "(" + bio + "[" + type + ")Z", "WorldShims107", "registerBiomeType", "(Lnet/minecraft/world/biome/Biome;[" + type + ")Z");
        CONSTRUCTORS.put("net/minecraftforge/fluids/Fluid.<init>(Ljava/lang/String;)V", SHIMS + "WorldShims107.fluid(Ljava/lang/String;)Lnet/minecraftforge/fluids/Fluid;");
        ADAPTED.put("net/minecraft/client/renderer/entity/Render", "com/michaelsebero/portium/mods107/adapter/Render107");
        ADAPTED.put("net/minecraft/client/renderer/entity/RenderLiving", "com/michaelsebero/portium/mods107/adapter/RenderLiving107");
        ADAPTED.put("net/minecraft/client/renderer/entity/RenderZombie", "com/michaelsebero/portium/mods107/adapter/RenderZombie107");
        ADAPTED.put("net/minecraft/client/renderer/entity/RenderBiped", "com/michaelsebero/portium/mods107/adapter/RenderBiped107");
        FIELDS.put("net/minecraft/block/BlockFlower.field_149859_a:[Ljava/lang/String;", SHIMS + "WorldShims107.flowerNames()[Ljava/lang/String;");
        // 1.7.10's bounding box is a field, 1.12's a getter and a setter.
        ACCESSORS.put("net/minecraft/entity/Entity.field_70121_D", "func_174813_aQ,func_174826_a");
        // A biome's top and filler blocks are blocks in 1.7.10, block states in 1.12 (Biome107 keeps both).
        String biomeShims = SHIMS + "WorldShims107.";
        String bb = "(Lnet/minecraft/world/biome/Biome;";
        STATIC_ACCESSORS.put("net/minecraft/world/biome/BiomeGenBase.field_76752_A:Lnet/minecraft/block/Block;",
                biomeShims + "topBlock" + bb + ")Lnet/minecraft/block/Block;|" + biomeShims + "setTopBlock" + bb + "Lnet/minecraft/block/Block;)V");
        STATIC_ACCESSORS.put("net/minecraft/world/biome/BiomeGenBase.field_76753_B:Lnet/minecraft/block/Block;",
                biomeShims + "fillerBlock" + bb + ")Lnet/minecraft/block/Block;|" + biomeShims + "setFillerBlock" + bb + "Lnet/minecraft/block/Block;)V");
        ADAPTED.put("net/minecraft/enchantment/Enchantment", "com/michaelsebero/portium/mods107/adapter/Enchantment107");
        FIELDS.put("net/minecraft/enchantment/Enchantment.field_77331_b:[Lnet/minecraft/enchantment/Enchantment;", SHIMS + "GameShims107.enchantmentList()[Lnet/minecraft/enchantment/Enchantment;");
        CONSTRUCTORS.put("net/minecraft/client/renderer/entity/RenderSnowball.<init>(Lnet/minecraft/item/Item;I)V",
                SHIMS + "ClientShims107.snowball(Lnet/minecraft/item/Item;I)Lnet/minecraft/client/renderer/entity/RenderSnowball;");
        method("net/minecraft/enchantment/Enchantment", "addToBookList", "(Lnet/minecraft/enchantment/Enchantment;)V", "WorldShims107", "addToBookList", "(Lnet/minecraft/enchantment/Enchantment;)V");
        ADAPTED.put("net/minecraft/tileentity/TileEntity", "com/michaelsebero/portium/mods107/adapter/TileEntity107");
        String shims = SHIMS + "WorldShims107.";
        String te = "Lnet/minecraft/tileentity/TileEntity;";
        FIELDS.put("net/minecraft/tileentity/TileEntity.field_145851_c:I", shims + "tileX(" + te + ")I");
        FIELDS.put("net/minecraft/tileentity/TileEntity.field_145848_d:I", shims + "tileY(" + te + ")I");
        FIELDS.put("net/minecraft/tileentity/TileEntity.field_145849_e:I", shims + "tileZ(" + te + ")I");
        FIELDS.put("net/minecraft/tileentity/TileEntity.field_145847_g:I", shims + "tileMeta(" + te + ")I");
        FIELDS.put("net/minecraft/tileentity/TileEntity.field_145854_h:Lnet/minecraft/block/Block;", shims + "tileBlock(" + te + ")Lnet/minecraft/block/Block;");
        FIELDS.put("net/minecraft/world/World.field_73013_u:Lnet/minecraft/world/EnumDifficulty;", shims + "difficulty(Lnet/minecraft/world/World;)Lnet/minecraft/world/EnumDifficulty;");
        FIELDS.put("net/minecraft/world/World.field_73008_k:I", shims + "skylightSubtracted(Lnet/minecraft/world/World;)I");
        FIELDS.put("net/minecraft/entity/Entity.field_70154_o:Lnet/minecraft/entity/Entity;", shims + "ridingEntity(Lnet/minecraft/entity/Entity;)Lnet/minecraft/entity/Entity;");
        FIELDS.put("net/minecraft/entity/Entity.field_70153_n:Lnet/minecraft/entity/Entity;", shims + "riddenByEntity(Lnet/minecraft/entity/Entity;)Lnet/minecraft/entity/Entity;");
        CONSTRUCTORS.put("net/minecraft/network/play/server/S35PacketUpdateTileEntity.<init>(IIIILnet/minecraft/nbt/NBTTagCompound;)V",
                shims + "tilePacket(IIIILnet/minecraft/nbt/NBTTagCompound;)Lnet/minecraft/network/play/server/SPacketUpdateTileEntity;");
        ADAPTED.put("net/minecraft/block/Block$SoundType", "com/michaelsebero/portium/mods107/adapter/SoundType107");
        CONSTRUCTORS.put("net/minecraft/block/Block$SoundType.<init>(Ljava/lang/String;FF)V", SHIMS + "WorldShims107.soundType(Ljava/lang/String;FF)Lnet/minecraft/block/SoundType;");
        FIELDS.put("net/minecraft/block/BlockDispenser.field_149943_a:Lnet/minecraft/util/IRegistry;", SHIMS + "WorldShims107.dispenseRegistry()Lnet/minecraft/util/registry/IRegistry;");
        FIELDS.put("net/minecraft/entity/Entity.field_70180_af:Lnet/minecraft/entity/DataWatcher;", SHIMS + "WorldShims107.dataWatcher(Lnet/minecraft/entity/Entity;)Lcom/michaelsebero/portium/mods107/api/DataWatcher107;");
        CONSTRUCTORS.put("net/minecraft/client/particle/EntitySpellParticleFX.<init>(Lnet/minecraft/world/World;DDDDDD)V",
                SHIMS + "ClientShims107.spellParticle(Lnet/minecraft/world/World;DDDDDD)Lnet/minecraft/client/particle/ParticleSpell;");
        ACCESSORS.put("net/minecraft/item/ItemStack.field_77990_d", "func_77978_p,func_77982_d");
        // Forge 1.7.10's extended entity properties (gone in 1.12): kept per entity, saved with it (EntityShims107).
        String props = "Lnet/minecraftforge/common/IExtendedEntityProperties;";
        String props12 = "Lcom/michaelsebero/portium/mods107/api/IExtendedEntityProperties;";
        method("net/minecraft/entity/Entity", "registerExtendedProperties", "(Ljava/lang/String;" + props + ")Ljava/lang/String;", "EntityShims107",
                "registerExtendedProperties", "(Lnet/minecraft/entity/Entity;Ljava/lang/String;" + props12 + ")Ljava/lang/String;");
        method("net/minecraft/entity/Entity", "getExtendedProperties", "(Ljava/lang/String;)" + props, "EntityShims107",
                "getExtendedProperties", "(Lnet/minecraft/entity/Entity;Ljava/lang/String;)" + props12);
        // 1.7.10's smoke particle's noClip (an entity field then; 1.12's particles keep canCollide).
        String smoke = "Lcom/michaelsebero/portium/mods107/api/ParticleSmoke107;";
        STATIC_ACCESSORS.put("net/minecraft/client/particle/EntitySmokeFX.field_70145_X:Z", SHIMS + "ClientShims107.smokeNoClip(" + smoke + ")Z|"
                + SHIMS + "ClientShims107.setSmokeNoClip(" + smoke + "Z)V");
        CONSTRUCTORS.put("net/minecraft/network/play/server/S1EPacketRemoveEntityEffect.<init>(ILnet/minecraft/potion/PotionEffect;)V",
                SHIMS + "EntityShims107.removeEffect(ILnet/minecraft/potion/PotionEffect;)Lnet/minecraft/network/play/server/SPacketRemoveEntityEffect;");
        // Ars Magica 2 / Witchery: registering, recipes, entities, biomes, client (ApiShims107).
        String apiShims = "ApiShims107";
        String fmlReg = "cpw/mods/fml/common/registry/GameRegistry";
        method(fmlReg, "registerItem", "(Lnet/minecraft/item/Item;Ljava/lang/String;)V", apiShims, "registerItem", "(Lnet/minecraft/item/Item;Ljava/lang/String;)V");
        method(fmlReg, "findBlock", "(Ljava/lang/String;Ljava/lang/String;)Lnet/minecraft/block/Block;", apiShims, "findBlock", "(Ljava/lang/String;Ljava/lang/String;)Lnet/minecraft/block/Block;");
        method(fmlReg, "findItem", "(Ljava/lang/String;Ljava/lang/String;)Lnet/minecraft/item/Item;", apiShims, "findItem", "(Ljava/lang/String;Ljava/lang/String;)Lnet/minecraft/item/Item;");
        method(fmlReg, "findItemStack", "(Ljava/lang/String;Ljava/lang/String;I)Lnet/minecraft/item/ItemStack;", apiShims, "findItemStack",
                "(Ljava/lang/String;Ljava/lang/String;I)Lnet/minecraft/item/ItemStack;");
        method("cpw/mods/fml/client/registry/RenderingRegistry", "addNewArmourRendererPrefix", "(Ljava/lang/String;)I", apiShims, "addArmourRendererPrefix", "(Ljava/lang/String;)I");
        method("cpw/mods/fml/client/registry/RenderingRegistry", "registerBlockHandler", "(ILcpw/mods/fml/client/registry/ISimpleBlockRenderingHandler;)V", apiShims,
                "registerBlockHandler", "(ILcom/michaelsebero/portium/mods107/api/ISimpleBlockRenderingHandler;)V");
        CONSTRUCTORS.put("net/minecraftforge/oredict/ShapedOreRecipe.<init>(Lnet/minecraft/block/Block;[Ljava/lang/Object;)V",
                SHIMS + "ApiShims107.shapedOre(Lnet/minecraft/block/Block;[Ljava/lang/Object;)Lnet/minecraftforge/oredict/ShapedOreRecipe;");
        CONSTRUCTORS.put("net/minecraftforge/oredict/ShapedOreRecipe.<init>(Lnet/minecraft/item/Item;[Ljava/lang/Object;)V",
                SHIMS + "ApiShims107.shapedOre(Lnet/minecraft/item/Item;[Ljava/lang/Object;)Lnet/minecraftforge/oredict/ShapedOreRecipe;");
        CONSTRUCTORS.put("net/minecraft/item/crafting/ShapelessRecipes.<init>(Lnet/minecraft/item/ItemStack;Ljava/util/List;)V",
                SHIMS + "ApiShims107.shapeless(Lnet/minecraft/item/ItemStack;Ljava/util/List;)Lnet/minecraft/item/crafting/ShapelessRecipes;");
        FIELD_RENAMES.put("net/minecraft/item/Item$ToolMaterial.EMERALD", "net/minecraft/item/Item$ToolMaterial.DIAMOND");
        // Health boost is the one 1.7.10 potion whose field id 1.12's MobEffects doesn't keep.
        FIELD_RENAMES.put("net/minecraft/potion/Potion.field_76434_w", "net/minecraft/init/MobEffects.field_180152_w");
        // 1.7.10's pressure plate sensitivities were lower case, with one for players only (1.12: mobs, the nearest).
        String sensitivity = "net/minecraft/block/BlockPressurePlate$Sensitivity.";
        FIELD_RENAMES.put(sensitivity + "everything", sensitivity + "EVERYTHING");
        FIELD_RENAMES.put(sensitivity + "mobs", sensitivity + "MOBS");
        FIELD_RENAMES.put(sensitivity + "players", sensitivity + "MOBS");
        FIELD_RENAMES.put("net/minecraft/item/ItemArmor$ArmorMaterial.CLOTH", "net/minecraft/item/ItemArmor$ArmorMaterial.LEATHER");
        method("net/minecraft/entity/player/EntityPlayer", "func_82169_q", "(I)Lnet/minecraft/item/ItemStack;", apiShims, "currentArmor",
                "(Lnet/minecraft/entity/player/EntityPlayer;I)Lnet/minecraft/item/ItemStack;");
        method("net/minecraft/entity/Entity", "func_70091_d", "(DDD)V", apiShims, "moveEntity", "(Lnet/minecraft/entity/Entity;DDD)V");
        CONSTRUCTORS.put("net/minecraft/entity/effect/EntityLightningBolt.<init>(Lnet/minecraft/world/World;DDD)V",
                SHIMS + "ApiShims107.lightning(Lnet/minecraft/world/World;DDD)Lnet/minecraft/entity/effect/EntityLightningBolt;");
        FIELDS.put("net/minecraftforge/event/entity/living/LivingAttackEvent.ammount:F", SHIMS + "ApiShims107.attackAmount(Lnet/minecraftforge/event/entity/living/LivingAttackEvent;)F");
        FIELDS.put("net/minecraft/entity/EntityList.field_75626_c:Ljava/util/Map;", SHIMS + "ApiShims107.classToName()Ljava/util/Map;");
        method("net/minecraftforge/common/BiomeDictionary$Type", "values", "()[Lnet/minecraftforge/common/BiomeDictionary$Type;", apiShims, "biomeTypes",
                "()[Lnet/minecraftforge/common/BiomeDictionary$Type;");
        method("net/minecraftforge/common/BiomeDictionary$Type", "ordinal", "()I", apiShims, "biomeTypeOrdinal", "(Lnet/minecraftforge/common/BiomeDictionary$Type;)I");
        method("net/minecraftforge/common/BiomeDictionary", "registerAllBiomes", "()V", apiShims, "registerAllBiomes", "()V");
        FIELDS.put("net/minecraftforge/common/BiomeManager.warmBiomes:Ljava/util/List;", SHIMS + "ApiShims107.warmBiomes()Ljava/util/List;");
        CONSTRUCTORS.put("net/minecraft/client/gui/GuiTextField.<init>(Lnet/minecraft/client/gui/FontRenderer;IIII)V",
                SHIMS + "ClientShims107.textField(Lnet/minecraft/client/gui/FontRenderer;IIII)Lnet/minecraft/client/gui/GuiTextField;");
        CONSTRUCTORS.put("cpw/mods/fml/common/network/internal/FMLProxyPacket.<init>(Lio/netty/buffer/ByteBuf;Ljava/lang/String;)V",
                SHIMS + "ApiShims107.proxyPacket(Lio/netty/buffer/ByteBuf;Ljava/lang/String;)Lnet/minecraftforge/fml/common/network/internal/FMLProxyPacket;");
        // 1.7.10's setTextureName has the id 1.12's static getByNameOrId has: on any item, the adapter's setter.
        method("net/minecraft/item/Item", "func_111206_d", "(Ljava/lang/String;)Lnet/minecraft/item/Item;", apiShims, "setTextureName",
                "(Lnet/minecraft/item/Item;Ljava/lang/String;)Lnet/minecraft/item/Item;");
        // 1.7.10's enchantment maps were keyed by the enchantment's number; 1.12's by the enchantment.
        method("net/minecraft/enchantment/EnchantmentHelper", "func_82781_a", "(Lnet/minecraft/item/ItemStack;)Ljava/util/Map;", apiShims, "enchantments",
                "(Lnet/minecraft/item/ItemStack;)Ljava/util/Map;");
        method("net/minecraft/enchantment/EnchantmentHelper", "func_82782_a", "(Ljava/util/Map;Lnet/minecraft/item/ItemStack;)V", apiShims, "setEnchantments",
                "(Ljava/util/Map;Lnet/minecraft/item/ItemStack;)V");
        CONSTRUCTORS.put("net/minecraft/item/ItemSlab.<init>(Lnet/minecraft/block/Block;Lnet/minecraft/block/BlockSlab;Lnet/minecraft/block/BlockSlab;Z)V",
                SHIMS + "ApiShims107.itemSlab(Lnet/minecraft/block/Block;Lnet/minecraft/block/BlockSlab;Lnet/minecraft/block/BlockSlab;Z)Lnet/minecraft/item/ItemSlab;");
        // Natural spawns of entities not registered (yet): kept until they are, never handed to 1.12's spawner unregistered.
        method("cpw/mods/fml/common/registry/EntityRegistry", "addSpawn", "(Ljava/lang/Class;IIILnet/minecraft/entity/EnumCreatureType;[Lnet/minecraft/world/biome/BiomeGenBase;)V",
                apiShims, "addSpawn", "(Ljava/lang/Class;IIILnet/minecraft/entity/EnumCreatureType;[Lnet/minecraft/world/biome/Biome;)V");
        // 1.7.10's getFullBlockLightValue(x, y, z): the light there, the sky's not lessened by the time of day.
        method("net/minecraft/world/World", "func_72883_k", "(III)I", apiShims, "fullLight", "(Lnet/minecraft/world/World;III)I");
        // 1.7.10's PlayerInteractEvent kept the block's coordinates, face and world as fields.
        String interact = "net/minecraftforge/event/entity/player/PlayerInteractEvent.";
        String interactArg = "(Lnet/minecraftforge/event/entity/player/PlayerInteractEvent;)";
        FIELDS.put(interact + "x:I", SHIMS + "ApiShims107.interactX" + interactArg + "I");
        FIELDS.put(interact + "y:I", SHIMS + "ApiShims107.interactY" + interactArg + "I");
        FIELDS.put(interact + "z:I", SHIMS + "ApiShims107.interactZ" + interactArg + "I");
        FIELDS.put(interact + "face:I", SHIMS + "ApiShims107.interactFace" + interactArg + "I");
        FIELDS.put(interact + "world:Lnet/minecraft/world/World;", SHIMS + "ApiShims107.interactWorld" + interactArg + "Lnet/minecraft/world/World;");
        method("cpw/mods/fml/common/registry/GameRegistry", "registerBlock", "(Lnet/minecraft/block/Block;Ljava/lang/Class;Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/block/Block;",
                "GameShims107", "registerBlock", "(Lnet/minecraft/block/Block;Ljava/lang/Class;Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/block/Block;");
        // 1.7.10's dye name tables (colour names, icon names), which 1.12's dye doesn't keep.
        FIELDS.put("net/minecraft/item/ItemDye.field_150923_a:[Ljava/lang/String;", SHIMS + "ApiShims107.dyeColourNames()[Ljava/lang/String;");
        FIELDS.put("net/minecraft/item/ItemDye.field_150921_b:[Ljava/lang/String;", SHIMS + "ApiShims107.dyeIconNames()[Ljava/lang/String;");
        // A block entity class registered under a second name (Witchery's fetishes): 1.7.10 allowed it, 1.12 refuses.
        method("cpw/mods/fml/common/registry/GameRegistry", "registerTileEntity", "(Ljava/lang/Class;Ljava/lang/String;)V", apiShims, "registerTileEntity",
                "(Ljava/lang/Class;Ljava/lang/String;)V");
        // An armour material's durability and protection were by slot number; 1.12's by the equipment slot.
        String armorMaterial = "net/minecraft/item/ItemArmor$ArmorMaterial";
        method(armorMaterial, "func_78046_a", "(I)I", apiShims, "armorDurability", "(Lnet/minecraft/item/ItemArmor$ArmorMaterial;I)I");
        method(armorMaterial, "func_78044_b", "(I)I", apiShims, "armorReduction", "(Lnet/minecraft/item/ItemArmor$ArmorMaterial;I)I");
        // 1.7.10's EntityList.getStringFromID(id) and a registry's getNameForObject (another id in 1.12).
        method("net/minecraft/entity/EntityList", "func_75617_a", "(I)Ljava/lang/String;", apiShims, "entityNameById", "(I)Ljava/lang/String;");
        method("net/minecraft/util/RegistryNamespaced", "func_148750_c", "(Ljava/lang/Object;)Ljava/lang/String;", apiShims, "registryName",
                "(Lnet/minecraft/util/registry/RegistryNamespaced;Ljava/lang/Object;)Ljava/lang/String;");
        // ---- Ars Magica 2 / Witchery, second round (ApiShims107, ClientShims107) ----
        String b = "net/minecraft/block/Block";
        String blockArg = "(Lnet/minecraft/block/Block;";
        String[][] bounds = {{"func_149704_x", "0"}, {"func_149665_z", "1"}, {"func_149706_B", "2"}, {"func_149753_y", "3"}, {"func_149669_A", "4"}, {"func_149693_C", "5"}};
        for (String[] each : bounds) method(b, each[0], "()D", apiShims, "blockBound" + each[1], blockArg + ")D");
        method(b, "func_149683_g", "()V", apiShims, "blockItemRenderBounds", blockArg + ")V");
        method(b, "getExplosionResistance", "(Lnet/minecraft/entity/Entity;Lnet/minecraft/world/World;IIIDDD)F", apiShims, "blockExplosionResistance",
                blockArg + "Lnet/minecraft/entity/Entity;Lnet/minecraft/world/World;IIIDDD)F");
        method(b, "hasTileEntity", "(I)Z", apiShims, "blockHasTile", blockArg + "I)Z");
        method(b, "isWood", "(Lnet/minecraft/world/IBlockAccess;III)Z", apiShims, "blockIsWood", blockArg + "Lnet/minecraft/world/IBlockAccess;III)Z");
        method(b, "removedByPlayer", "(Lnet/minecraft/world/World;Lnet/minecraft/entity/player/EntityPlayer;IIIZ)Z", apiShims, "blockRemovedByPlayer",
                blockArg + "Lnet/minecraft/world/World;Lnet/minecraft/entity/player/EntityPlayer;IIIZ)Z");
        method(b, "removedByPlayer", "(Lnet/minecraft/world/World;Lnet/minecraft/entity/player/EntityPlayer;III)Z", apiShims, "blockRemovedByPlayer",
                blockArg + "Lnet/minecraft/world/World;Lnet/minecraft/entity/player/EntityPlayer;III)Z");
        method(b, "func_149677_c", "(Lnet/minecraft/world/IBlockAccess;III)I", "ClientShims107", "blockBrightness", blockArg + "Lnet/minecraft/world/IBlockAccess;III)I");
        method("net/minecraft/block/BlockDoor", "func_150012_g", "(Lnet/minecraft/world/IBlockAccess;III)I", apiShims, "doorFullMeta",
                "(Lnet/minecraft/block/BlockDoor;Lnet/minecraft/world/IBlockAccess;III)I");
        STATIC_ACCESSORS.put(b + ".field_149768_d:Ljava/lang/String;", SHIMS + "ApiShims107.blockTextureName" + blockArg + ")Ljava/lang/String;|"
                + SHIMS + "ApiShims107.setBlockTextureNameField" + blockArg + "Ljava/lang/String;)V");
        method("net/minecraft/block/BlockMushroom", "func_149884_c", "(Lnet/minecraft/world/World;IIILjava/util/Random;)Z", apiShims, "growMushroom",
                "(Lnet/minecraft/block/BlockMushroom;Lnet/minecraft/world/World;IIILjava/util/Random;)Z");
        method("net/minecraft/block/BlockTNT", "func_150114_a", "(Lnet/minecraft/world/World;IIIILnet/minecraft/entity/EntityLivingBase;)V", apiShims, "primeTnt",
                "(Lnet/minecraft/block/BlockTNT;Lnet/minecraft/world/World;IIIILnet/minecraft/entity/EntityLivingBase;)V");
        method("net/minecraft/world/gen/feature/WorldGenAbstractTree", "isReplaceable", "(Lnet/minecraft/world/World;III)Z", apiShims, "treeReplaceable",
                "(Ljava/lang/Object;Lnet/minecraft/world/World;III)Z");
        String it = "net/minecraft/item/Item";
        method(it, "func_111205_h", "()Lcom/google/common/collect/Multimap;", apiShims, "itemAttributes", "(Lnet/minecraft/item/Item;)Lcom/google/common/collect/Multimap;");
        method(it, "func_77618_c", "(II)Lnet/minecraft/util/IIcon;", apiShims, "itemPassIcon", "(Lnet/minecraft/item/Item;II)Lcom/michaelsebero/portium/mods107/api/IIcon;");
        method(it, "getIcon", "(Lnet/minecraft/item/ItemStack;ILnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/item/ItemStack;I)Lnet/minecraft/util/IIcon;", apiShims,
                "itemUseIcon", "(Lnet/minecraft/item/Item;Lnet/minecraft/item/ItemStack;ILnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/item/ItemStack;I)Lcom/michaelsebero/portium/mods107/api/IIcon;");
        method(it, "func_77659_a", "(Lnet/minecraft/item/ItemStack;Lnet/minecraft/world/World;Lnet/minecraft/entity/player/EntityPlayer;)Lnet/minecraft/item/ItemStack;", apiShims,
                "itemRightClick", "(Lnet/minecraft/item/Item;Lnet/minecraft/item/ItemStack;Lnet/minecraft/world/World;Lnet/minecraft/entity/player/EntityPlayer;)Lnet/minecraft/item/ItemStack;");
        method("net/minecraft/item/ItemStack", "func_150996_a", "(Lnet/minecraft/item/Item;)V", apiShims, "stackSetItem", "(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/Item;)V");
        for (String recipeType : new String[]{"net/minecraft/item/crafting/ShapelessRecipes", "net/minecraftforge/oredict/ShapelessOreRecipe",
                "net/minecraft/item/crafting/ShapedRecipes", "net/minecraftforge/oredict/ShapedOreRecipe", "net/minecraft/item/crafting/IRecipe"}) {
            method(recipeType, "func_77570_a", "()I", apiShims, "recipeSize", "(Lnet/minecraft/item/crafting/IRecipe;)I");
        }
        method("net/minecraft/enchantment/EnchantmentHelper", "func_77511_a", "(I[Lnet/minecraft/item/ItemStack;)I", apiShims, "maxEnchantmentLevel", "(I[Lnet/minecraft/item/ItemStack;)I");
        STATIC_ACCESSORS.put("net/minecraft/entity/EntityList$EntityEggInfo.field_75613_a:I", SHIMS + "ApiShims107.eggSpawnedId(Lnet/minecraft/entity/EntityList$EntityEggInfo;)I|"
                + SHIMS + "ApiShims107.setEggSpawnedId(Lnet/minecraft/entity/EntityList$EntityEggInfo;I)V");
        method("net/minecraft/entity/monster/EntityEnderman", "func_70817_b", "(I)V", apiShims, "setEndermanCarried", "(Lnet/minecraft/entity/monster/EntityEnderman;I)V");
        method("net/minecraft/entity/monster/EntityEnderman", "func_70824_q", "()I", apiShims, "endermanCarried", "(Lnet/minecraft/entity/monster/EntityEnderman;)I");
        method("net/minecraft/entity/monster/EntitySkeleton", "func_82201_a", "(I)V", apiShims, "setSkeletonType", "(Ljava/lang/Object;I)V");
        method("net/minecraft/entity/monster/EntitySkeleton", "func_82202_m", "()I", apiShims, "skeletonType", "(Ljava/lang/Object;)I");
        method("net/minecraft/entity/passive/EntityTameable", "func_152115_b", "(Ljava/lang/String;)V", apiShims, "setTameableOwner",
                "(Lnet/minecraft/entity/passive/EntityTameable;Ljava/lang/String;)V");
        method("net/minecraft/entity/EntityLivingBase", "func_142012_a", "(Lnet/minecraft/scoreboard/Team;)Z", apiShims, "isOnTeam",
                "(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/scoreboard/Team;)Z");
        method("net/minecraft/entity/EntityLivingBase", "func_82165_m", "(I)Z", apiShims, "isPotionActive", "(Lnet/minecraft/entity/EntityLivingBase;I)Z");
        method("net/minecraft/entity/player/EntityPlayer", "func_146105_b", "(Lnet/minecraft/util/IChatComponent;)V", apiShims, "chatMessage",
                "(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/util/text/ITextComponent;)V");
        method("net/minecraft/entity/player/EntityPlayer", "func_82238_cc", "()Z", "ClientShims107", "hidesCape", "(Lnet/minecraft/entity/player/EntityPlayer;)Z");
        method("net/minecraft/pathfinding/PathNavigate", "func_75486_a", "()Z", apiShims, "avoidsWater", "(Lnet/minecraft/pathfinding/PathNavigate;)Z");
        method("net/minecraft/entity/Entity", "func_70109_d", "(Lnet/minecraft/nbt/NBTTagCompound;)V", apiShims, "entityWriteToNBT",
                "(Lnet/minecraft/entity/Entity;Lnet/minecraft/nbt/NBTTagCompound;)V");
        String tileOwner = "net/minecraft/tileentity/TileEntity.";
        String teArg = "(Lnet/minecraft/tileentity/TileEntity;";
        String[][] coords = {{"field_145851_c", "X"}, {"field_145848_d", "Y"}, {"field_145849_e", "Z"}};
        for (String[] each : coords) STATIC_ACCESSORS.put(tileOwner + each[0] + ":I", SHIMS + "WorldShims107.tile" + each[1] + teArg + ")I|" + SHIMS + "ApiShims107.setTile" + each[1] + teArg + "I)V");
        String w = "net/minecraft/world/World";
        method(w, "func_147478_e", "(IIIZ)Z", apiShims, "canSnowAt", "(Lnet/minecraft/world/World;IIIZ)Z");
        method(w, "func_72861_E", "()Lnet/minecraft/util/ChunkCoordinates;", apiShims, "spawnPoint", "(Lnet/minecraft/world/World;)Lcom/michaelsebero/portium/mods107/api/ChunkCoordinates;");
        method(w, "func_94577_B", "(III)I", apiShims, "blockPowerInput", "(Lnet/minecraft/world/World;III)I");
        method(w, "markAndNotifyBlock", "(IIILnet/minecraft/world/chunk/Chunk;Lnet/minecraft/block/Block;Lnet/minecraft/block/Block;I)V", apiShims, "markAndNotifyBlock",
                "(Lnet/minecraft/world/World;IIILnet/minecraft/world/chunk/Chunk;Lnet/minecraft/block/Block;Lnet/minecraft/block/Block;I)V");
        method("net/minecraft/util/AxisAlignedBB", "func_72331_e", "(DDD)Lnet/minecraft/util/AxisAlignedBB;", apiShims, "contract",
                "(Lnet/minecraft/util/math/AxisAlignedBB;DDD)Lnet/minecraft/util/math/AxisAlignedBB;");
        method("net/minecraft/util/EnumChatFormatting", "func_96298_a", "()C", apiShims, "formattingCode", "(Lnet/minecraft/util/text/TextFormatting;)C");
        FIELD_RENAMES.put("net/minecraft/util/MovementInput.field_78900_b", "net/minecraft/util/MovementInput.field_192832_b");
        STATIC_ACCESSORS.put("net/minecraft/client/Minecraft.field_71458_u:Lnet/minecraft/client/gui/achievement/GuiAchievement;",
                SHIMS + "ClientShims107.guiAchievement(Lnet/minecraft/client/Minecraft;)Lcom/michaelsebero/portium/mods107/api/GuiAchievement107;|-");
        method("net/minecraft/client/gui/FontRenderer", "func_85187_a", "(Ljava/lang/String;IIIZ)I", "ClientShims107", "drawString",
                "(Lnet/minecraft/client/gui/FontRenderer;Ljava/lang/String;IIIZ)I");
        method("net/minecraft/client/multiplayer/PlayerControllerMP", "func_78753_a", "(IIIILnet/minecraft/entity/player/EntityPlayer;)Lnet/minecraft/item/ItemStack;",
                "ClientShims107", "windowClick", "(Lnet/minecraft/client/multiplayer/PlayerControllerMP;IIIILnet/minecraft/entity/player/EntityPlayer;)Lnet/minecraft/item/ItemStack;");
        method("net/minecraftforge/client/ForgeHooksClient", "renderInventoryItem", "(Lnet/minecraft/client/renderer/RenderBlocks;Lnet/minecraft/client/renderer/texture/TextureManager;Lnet/minecraft/item/ItemStack;ZFFF)Z",
                "ClientShims107", "renderInventoryItem", "(Lcom/michaelsebero/portium/mods107/api/RenderBlocks;Lnet/minecraft/client/renderer/texture/TextureManager;Lnet/minecraft/item/ItemStack;ZFFF)Z");
        method("net/minecraft/client/gui/Gui", "func_94065_a", "(IILnet/minecraft/util/IIcon;II)V", "ClientShims107", "drawIcon",
                "(Ljava/lang/Object;IILcom/michaelsebero/portium/mods107/api/IIcon;II)V");
        method("net/minecraft/command/PlayerSelector", "func_82380_c", "(Lnet/minecraft/command/ICommandSender;Ljava/lang/String;)[Lnet/minecraft/entity/player/EntityPlayerMP;",
                apiShims, "matchPlayers", "(Lnet/minecraft/command/ICommandSender;Ljava/lang/String;)[Lnet/minecraft/entity/player/EntityPlayerMP;");
        method("net/minecraftforge/common/IPlantable", "getPlant", "(Lnet/minecraft/world/IBlockAccess;III)Lnet/minecraft/block/Block;", apiShims, "plantBlock",
                "(Lnet/minecraftforge/common/IPlantable;Lnet/minecraft/world/IBlockAccess;III)Lnet/minecraft/block/Block;");
        String snapshot = "net/minecraftforge/common/util/BlockSnapshot.";
        for (String axis : new String[]{"x", "y", "z"}) {
            FIELDS.put(snapshot + axis + ":I", SHIMS + "ApiShims107.snapshot" + axis.toUpperCase(java.util.Locale.ROOT) + "(Lnet/minecraftforge/common/util/BlockSnapshot;)I");
        }
        String forgeEvents = "net/minecraftforge/event/ForgeEventFactory";
        method(forgeEvents, "doPlayerHarvestCheck", "(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/block/Block;Z)Z", apiShims, "harvestCheck",
                "(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/block/Block;Z)Z");
        method(forgeEvents, "onPlayerBlockPlace", "(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraftforge/common/util/BlockSnapshot;Lnet/minecraftforge/common/util/ForgeDirection;)Lnet/minecraftforge/event/world/BlockEvent$PlaceEvent;",
                apiShims, "blockPlace", "(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraftforge/common/util/BlockSnapshot;Lcom/michaelsebero/portium/mods107/api/ForgeDirection;)Lnet/minecraftforge/event/world/BlockEvent$PlaceEvent;");
        method(forgeEvents, "onPlayerMultiBlockPlace", "(Lnet/minecraft/entity/player/EntityPlayer;Ljava/util/List;Lnet/minecraftforge/common/util/ForgeDirection;)Lnet/minecraftforge/event/world/BlockEvent$MultiPlaceEvent;",
                apiShims, "multiBlockPlace", "(Lnet/minecraft/entity/player/EntityPlayer;Ljava/util/List;Lcom/michaelsebero/portium/mods107/api/ForgeDirection;)Lnet/minecraftforge/event/world/BlockEvent$MultiPlaceEvent;");
        method("net/minecraftforge/event/terraingen/TerrainGen", "populate", "(Lnet/minecraft/world/chunk/IChunkProvider;Lnet/minecraft/world/World;Ljava/util/Random;IIZLnet/minecraftforge/event/terraingen/PopulateChunkEvent$Populate$EventType;)Z",
                apiShims, "populate", "(Ljava/lang/Object;Lnet/minecraft/world/World;Ljava/util/Random;IIZLnet/minecraftforge/event/terraingen/PopulateChunkEvent$Populate$EventType;)Z");
        // ---- Witchery, third round (ApiShims107, ClientShims107) ----
        // Forge 1.7.10 gave these their readable names; 1.12 has them under SRG ids (a normal install found nothing).
        method("net/minecraft/block/BlockFire", "setFireInfo", "(Lnet/minecraft/block/Block;II)V", "ApiShims107", "setFireInfo",
                "(Lnet/minecraft/block/BlockFire;Lnet/minecraft/block/Block;II)V");
        // Forge 1.7.10's public event field; 1.12's is private (and named originalTarget under Cleanroom): the getter both have.
        FIELDS.put("net/minecraftforge/event/entity/living/LivingSetAttackTargetEvent.target:Lnet/minecraft/entity/EntityLivingBase;",
                SHIMS + "ApiShims107.attackTarget(Lnet/minecraftforge/event/entity/living/LivingSetAttackTargetEvent;)Lnet/minecraft/entity/EntityLivingBase;");
        // 1.7.10's tameable made its sit task in its constructor; 1.12's subclasses make theirs in initEntityAI, so a
        // 1.7.10 tameable's was null (Witchery's coven witch added it as a task: 1.12's task set failed on it).
        FIELDS.put("net/minecraft/entity/passive/EntityTameable.field_70911_d:Lnet/minecraft/entity/ai/EntityAISit;",
                SHIMS + "ApiShims107.sitTask(Lnet/minecraft/entity/passive/EntityTameable;)Lnet/minecraft/entity/ai/EntityAISit;");
        // 1.7.10 methods both sides had that 1.12 has on the client only (a dedicated server found nothing).
        method("net/minecraft/entity/player/InventoryPlayer", "func_70440_f", "(I)Lnet/minecraft/item/ItemStack;", "ApiShims107", "armorInSlot",
                "(Lnet/minecraft/entity/player/InventoryPlayer;I)Lnet/minecraft/item/ItemStack;");
        method("net/minecraft/entity/player/EntityPlayer", "getDisplayName", "()Ljava/lang/String;", "ApiShims107", "displayNameString",
                "(Lnet/minecraft/entity/player/EntityPlayer;)Ljava/lang/String;");
        String blk = "net/minecraft/block/Block";
        String bA = "(Lnet/minecraft/block/Block;";
        String acc = "Lnet/minecraft/world/IBlockAccess;";
        method(blk, "getBedDirection", "(" + acc + "III)I", apiShims, "bedDirection", bA + acc + "III)I");
        method(blk, "getBedSpawnPosition", "(" + acc + "IIILnet/minecraft/entity/player/EntityPlayer;)Lnet/minecraft/util/ChunkCoordinates;", apiShims, "bedSpawnPosition",
                bA + acc + "IIILnet/minecraft/entity/player/EntityPlayer;)Lcom/michaelsebero/portium/mods107/api/ChunkCoordinates;");
        method(blk, "isBed", "(" + acc + "IIILnet/minecraft/entity/EntityLivingBase;)Z", apiShims, "isBed", bA + acc + "IIILnet/minecraft/entity/EntityLivingBase;)Z");
        method(blk, "quantityDropped", "(IILjava/util/Random;)I", apiShims, "quantityDropped", bA + "IILjava/util/Random;)I");
        FIELDS.put("net/minecraft/block/BlockBed.field_149981_a:[[I", SHIMS + "ApiShims107.bedFootToHead()[[I");
        method("net/minecraft/block/BlockBed", "func_149895_l", "(I)I", apiShims, "bedDirectionOfMeta", "(I)I");
        method("net/minecraft/block/BlockBed", "func_149975_b", "(I)Z", apiShims, "bedHeadOfMeta", "(I)Z");
        method("net/minecraft/block/BlockCauldron", "func_150024_a", "(Lnet/minecraft/world/World;IIII)V", apiShims, "cauldronLevel",
                "(Lnet/minecraft/block/BlockCauldron;Lnet/minecraft/world/World;IIII)V");
        method("net/minecraft/block/BlockCocoa", "func_149987_c", "(I)I", apiShims, "cocoaStage", "(I)I");
        method("net/minecraft/block/BlockDoor", "func_150015_f", "(" + acc + "III)Z", apiShims, "doorOpen", "(Lnet/minecraft/block/BlockDoor;" + acc + "III)Z");
        method("net/minecraft/block/BlockFence", "func_149825_a", bA + ")Z", apiShims, "isFence", bA + ")Z");
        method("net/minecraft/block/BlockFire", "func_149840_c", "(I)Lnet/minecraft/util/IIcon;", "ClientShims107", "fireIcon",
                "(Lnet/minecraft/block/BlockFire;I)Lcom/michaelsebero/portium/mods107/api/IIcon;");
        method("net/minecraft/block/BlockBasePressurePlate", "func_150061_a", "(III)Lnet/minecraft/util/AxisAlignedBB;", apiShims, "plateArea",
                "(Ljava/lang/Object;III)Lnet/minecraft/util/math/AxisAlignedBB;");
        STATIC_ACCESSORS.put("net/minecraft/block/BlockSlab.field_150004_a:Z", SHIMS + "LegacyBlocks107.slabDouble(Ljava/lang/Object;)Z|-");
        String ren = "net/minecraft/client/renderer/entity/Render";
        method(ren, "func_110777_b", "(Lnet/minecraft/entity/Entity;)V", "ClientShims107", "bindEntityTexture", "(Ljava/lang/Object;Lnet/minecraft/entity/Entity;)V");
        method(ren, "func_76976_a", "(Lnet/minecraft/client/renderer/entity/RenderManager;)V", "ClientShims107", "setRenderManager",
                "(Ljava/lang/Object;Lnet/minecraft/client/renderer/entity/RenderManager;)V");
        FIELDS.put(ren + ".field_147909_c:Lnet/minecraft/client/renderer/RenderBlocks;", SHIMS + "ClientShims107.renderBlocks(Ljava/lang/Object;)Lcom/michaelsebero/portium/mods107/api/RenderBlocks;");
        FIELDS.put("net/minecraft/client/gui/GuiIngame.field_73841_b:Lnet/minecraft/client/renderer/entity/RenderItem;",
                SHIMS + "ClientShims107.guiItemRender()Lcom/michaelsebero/portium/mods107/adapter/RenderItem107;");
        method("net/minecraft/client/gui/GuiIngame", "func_73832_a", "(IIIF)V", "ClientShims107", "renderInventorySlot", "(Ljava/lang/Object;IIIF)V");
        method("net/minecraft/client/renderer/entity/RenderBat", "func_76986_a", "(Lnet/minecraft/entity/passive/EntityBat;DDDFF)V", "ClientShims107", "renderBat",
                "(Lnet/minecraft/client/renderer/entity/RenderBat;Lnet/minecraft/entity/passive/EntityBat;DDDFF)V");
        String rman = "Lnet/minecraft/client/renderer/entity/RenderManager;";
        CONSTRUCTORS.put(ren + "Bat.<init>()V", SHIMS + "ClientShims107.renderBat()Lnet/minecraft/client/renderer/entity/RenderBat;");
        CONSTRUCTORS.put(ren + "Ocelot.<init>(Lnet/minecraft/client/model/ModelBase;F)V", SHIMS + "ClientShims107.renderOcelot(Lnet/minecraft/client/model/ModelBase;F)Lnet/minecraft/client/renderer/entity/RenderOcelot;");
        CONSTRUCTORS.put(ren + "Player.<init>()V", SHIMS + "ClientShims107.renderPlayer()Lnet/minecraft/client/renderer/entity/RenderPlayer;");
        CONSTRUCTORS.put(ren + "Villager.<init>()V", SHIMS + "ClientShims107.renderVillager()Lnet/minecraft/client/renderer/entity/RenderVillager;");
        CONSTRUCTORS.put(ren + "Wolf.<init>(Lnet/minecraft/client/model/ModelBase;Lnet/minecraft/client/model/ModelBase;F)V",
                SHIMS + "ClientShims107.renderWolf(Lnet/minecraft/client/model/ModelBase;Lnet/minecraft/client/model/ModelBase;F)Lnet/minecraft/client/renderer/entity/RenderWolf;");
        method("net/minecraft/client/renderer/tileentity/TileEntitySkullRenderer", "func_152674_a", "(FFFIFILcom/mojang/authlib/GameProfile;)V", "ClientShims107", "renderSkull",
                "(Lnet/minecraft/client/renderer/tileentity/TileEntitySkullRenderer;FFFIFILcom/mojang/authlib/GameProfile;)V");
        method("net/minecraft/client/renderer/tileentity/TileEntitySpecialRenderer", "func_147500_a", "(Lnet/minecraft/tileentity/TileEntity;DDDF)V", "ClientShims107", "renderTileEntityAt",
                "(Ljava/lang/Object;Lnet/minecraft/tileentity/TileEntity;DDDF)V");
        STATIC_ACCESSORS.put("net/minecraft/client/Minecraft.field_71451_h:Lnet/minecraft/entity/EntityLivingBase;",
                SHIMS + "ClientShims107.renderViewEntity(Lnet/minecraft/client/Minecraft;)Lnet/minecraft/entity/EntityLivingBase;|"
                        + SHIMS + "ClientShims107.setRenderViewEntity(Lnet/minecraft/client/Minecraft;Lnet/minecraft/entity/EntityLivingBase;)V");
        method("net/minecraft/client/renderer/ActiveRenderInfo", "func_151460_a", "(Lnet/minecraft/world/World;Lnet/minecraft/entity/EntityLivingBase;F)Lnet/minecraft/block/Block;",
                "ClientShims107", "blockAtViewpoint", "(Lnet/minecraft/world/World;Lnet/minecraft/entity/EntityLivingBase;F)Lnet/minecraft/block/Block;");
        String er = "net/minecraft/client/renderer/EntityRenderer";
        STATIC_ACCESSORS.put(er + ".field_78532_q:I", SHIMS + "ApiShims107.zero(Ljava/lang/Object;)I|-");
        method(er, "func_78463_b", "(D)V", "ClientShims107", "enableLightmap", "(Lnet/minecraft/client/renderer/EntityRenderer;D)V");
        method(er, "func_78483_a", "(D)V", "ClientShims107", "disableLightmap", "(Lnet/minecraft/client/renderer/EntityRenderer;D)V");
        method(er, "func_78480_b", "(F)V", "ClientShims107", "updateCameraAndRender", "(Lnet/minecraft/client/renderer/EntityRenderer;F)V");
        method("net/minecraftforge/client/ForgeHooksClient", "getArmorTexture", "(Lnet/minecraft/entity/Entity;Lnet/minecraft/item/ItemStack;Ljava/lang/String;ILjava/lang/String;)Ljava/lang/String;",
                "ClientShims107", "armorTexture", "(Lnet/minecraft/entity/Entity;Lnet/minecraft/item/ItemStack;Ljava/lang/String;ILjava/lang/String;)Ljava/lang/String;");
        method("net/minecraftforge/client/ForgeHooksClient", "renderEntityItem", "(Lnet/minecraft/entity/item/EntityItem;Lnet/minecraft/item/ItemStack;FFLjava/util/Random;Lnet/minecraft/client/renderer/texture/TextureManager;Lnet/minecraft/client/renderer/RenderBlocks;I)Z",
                "ClientShims107", "renderEntityItem", "(Lnet/minecraft/entity/item/EntityItem;Lnet/minecraft/item/ItemStack;FFLjava/util/Random;Lnet/minecraft/client/renderer/texture/TextureManager;Lcom/michaelsebero/portium/mods107/api/RenderBlocks;I)Z");
        String sound = "net/minecraftforge/client/event/sound/PlaySoundEvent17.";
        STATIC_ACCESSORS.put(sound + "result:Lnet/minecraft/client/audio/ISound;", SHIMS + "ClientShims107.soundResult(Lnet/minecraftforge/client/event/sound/PlaySoundEvent;)Lnet/minecraft/client/audio/ISound;|"
                + SHIMS + "ClientShims107.setSoundResult(Lnet/minecraftforge/client/event/sound/PlaySoundEvent;Lnet/minecraft/client/audio/ISound;)V");
        STATIC_ACCESSORS.put(sound + "sound:Lnet/minecraft/client/audio/ISound;", SHIMS + "ClientShims107.soundOf(Lnet/minecraftforge/client/event/sound/PlaySoundEvent;)Lnet/minecraft/client/audio/ISound;|-");
        STATIC_ACCESSORS.put(sound + "name:Ljava/lang/String;", SHIMS + "ClientShims107.soundName(Lnet/minecraftforge/client/event/sound/PlaySoundEvent;)Ljava/lang/String;|-");
        FIELDS.put("net/minecraft/enchantment/Enchantment.field_92090_c:[Lnet/minecraft/enchantment/Enchantment;", SHIMS + "ApiShims107.bookEnchantments()[Lnet/minecraft/enchantment/Enchantment;");
        String eh = "net/minecraft/enchantment/EnchantmentHelper";
        method(eh, "func_77508_a", "([Lnet/minecraft/item/ItemStack;Lnet/minecraft/util/DamageSource;)I", apiShims, "enchantmentDamageModifier", "([Lnet/minecraft/item/ItemStack;Lnet/minecraft/util/DamageSource;)I");
        method(eh, "func_77513_b", "(Ljava/util/Random;Lnet/minecraft/item/ItemStack;I)Ljava/util/List;", apiShims, "buildEnchantmentList", "(Ljava/util/Random;Lnet/minecraft/item/ItemStack;I)Ljava/util/List;");
        method(eh, "func_77519_f", "(Lnet/minecraft/entity/EntityLivingBase;)I", apiShims, "lootingModifier", "(Lnet/minecraft/entity/EntityLivingBase;)I");
        String entity3 = "net/minecraft/entity/Entity";
        STATIC_ACCESSORS.put(entity3 + ".field_70139_V:F", SHIMS + "ApiShims107.zeroF(Ljava/lang/Object;)F|-");
        STATIC_ACCESSORS.put(entity3 + ".field_70153_n:Lnet/minecraft/entity/Entity;", SHIMS + "WorldShims107.riddenByEntity(Lnet/minecraft/entity/Entity;)Lnet/minecraft/entity/Entity;|"
                + SHIMS + "ApiShims107.setRiddenBy(Lnet/minecraft/entity/Entity;Lnet/minecraft/entity/Entity;)V");
        STATIC_ACCESSORS.put(entity3 + ".field_70154_o:Lnet/minecraft/entity/Entity;", SHIMS + "WorldShims107.ridingEntity(Lnet/minecraft/entity/Entity;)Lnet/minecraft/entity/Entity;|"
                + SHIMS + "ApiShims107.setRiding(Lnet/minecraft/entity/Entity;Lnet/minecraft/entity/Entity;)V");
        method(entity3, "func_70063_aa", "()V", apiShims, "setInPortal", "(Lnet/minecraft/entity/Entity;)V");
        method(entity3, "func_70019_c", "(Z)V", apiShims, "setEating", "(Lnet/minecraft/entity/Entity;Z)V");
        method("net/minecraft/entity/EntityCreature", "func_70778_a", "(Lnet/minecraft/pathfinding/PathEntity;)V", apiShims, "setPath",
                "(Lnet/minecraft/entity/EntityCreature;Lnet/minecraft/pathfinding/Path;)V");
        CONSTRUCTORS.put("net/minecraft/entity/EntityList$EntityEggInfo.<init>(III)V", SHIMS + "ApiShims107.eggInfo(III)Lnet/minecraft/entity/EntityList$EntityEggInfo;");
        FIELDS.put("net/minecraft/entity/EntityList.field_75623_d:Ljava/util/Map;", SHIMS + "ApiShims107.idToClass()Ljava/util/Map;");
        FIELDS.put("net/minecraft/entity/EntityList.field_75627_a:Ljava/util/HashMap;", SHIMS + "ApiShims107.legacyEggs()Ljava/util/HashMap;");
        method("net/minecraft/entity/EntityLiving", "func_130225_q", "(I)Lnet/minecraft/item/ItemStack;", apiShims, "currentArmorOf",
                "(Lnet/minecraft/entity/EntityLivingBase;I)Lnet/minecraft/item/ItemStack;");
        method("net/minecraft/entity/EntityLiving", "func_82161_a", "(II)Lnet/minecraft/item/Item;", apiShims, "armorItemForSlot", "(II)Lnet/minecraft/item/Item;");
        STATIC_ACCESSORS.put("net/minecraft/entity/EntityLiving.field_70700_bx:I", SHIMS + "ApiShims107.zero(Ljava/lang/Object;)I|-");
        method("net/minecraft/entity/EntityLivingBase", "func_70035_c", "()[Lnet/minecraft/item/ItemStack;", apiShims, "equipment", "(Lnet/minecraft/entity/EntityLivingBase;)[Lnet/minecraft/item/ItemStack;");
        method("net/minecraft/entity/EntityLivingBase", "func_70113_ah", "()Z", apiShims, "isEating", "(Lnet/minecraft/entity/EntityLivingBase;)Z");
        CONSTRUCTORS.put("net/minecraft/entity/item/EntityItemFrame.<init>(Lnet/minecraft/world/World;IIII)V",
                SHIMS + "ApiShims107.itemFrame(Lnet/minecraft/world/World;IIII)Lnet/minecraft/entity/item/EntityItemFrame;");
        method("net/minecraft/entity/monster/EntityZombie", "func_82229_g", "(Z)V", apiShims, "setZombieVillager", "(Ljava/lang/Object;Z)V");
        method("net/minecraft/entity/passive/EntityHorse", "func_110214_p", "(I)V", apiShims, "setHorseType", "(Ljava/lang/Object;I)V");
        String pl = "net/minecraft/entity/player/EntityPlayer";
        STATIC_ACCESSORS.put(pl + ".field_71081_bT:Lnet/minecraft/util/ChunkCoordinates;", SHIMS + "ApiShims107.bedLocation(Lnet/minecraft/entity/player/EntityPlayer;)Lcom/michaelsebero/portium/mods107/api/ChunkCoordinates;|"
                + SHIMS + "ApiShims107.setBedLocation(Lnet/minecraft/entity/player/EntityPlayer;Lcom/michaelsebero/portium/mods107/api/ChunkCoordinates;)V");
        method(pl, "func_70614_a", "(DF)Lnet/minecraft/util/MovingObjectPosition;", apiShims, "rayTrace", "(Lnet/minecraft/entity/Entity;DF)Lnet/minecraft/util/math/RayTraceResult;");
        method(pl, "func_70632_aY", "()Z", apiShims, "isBlocking", "(Lnet/minecraft/entity/player/EntityPlayer;)Z");
        method(pl, "func_71018_a", "(III)Lnet/minecraft/entity/player/EntityPlayer$EnumStatus;", apiShims, "sleepInBedAt",
                "(Lnet/minecraft/entity/player/EntityPlayer;III)Lnet/minecraft/entity/player/EntityPlayer$SleepResult;");
        method(pl, "func_71030_a", "(Lnet/minecraft/entity/IMerchant;Ljava/lang/String;)V", apiShims, "displayMerchant",
                "(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/entity/IMerchant;Ljava/lang/String;)V");
        method(pl, "func_71041_bz", "()V", apiShims, "clearItemInUse", "(Lnet/minecraft/entity/player/EntityPlayer;)V");
        method("net/minecraft/entity/player/InventoryPlayer", "func_146027_a", "(Lnet/minecraft/item/Item;I)I", apiShims, "clearInventory",
                "(Lnet/minecraft/entity/player/InventoryPlayer;Lnet/minecraft/item/Item;I)I");
        CONSTRUCTORS.put("net/minecraft/entity/projectile/EntityPotion.<init>(Lnet/minecraft/world/World;Lnet/minecraft/entity/EntityLivingBase;I)V",
                SHIMS + "ApiShims107.thrownPotion(Lnet/minecraft/world/World;Lnet/minecraft/entity/EntityLivingBase;I)Lnet/minecraft/entity/projectile/EntityPotion;");
        method("net/minecraft/entity/projectile/EntityPotion", "func_82340_a", "(I)V", apiShims, "setPotionDamage", "(Lnet/minecraft/entity/projectile/EntityPotion;I)V");
        String itm = "net/minecraft/item/Item";
        method(itm, "func_150897_b", bA + ")Z", apiShims, "canHarvestBlock", "(Lnet/minecraft/item/Item;Lnet/minecraft/block/Block;)Z");
        method(itm, "func_94901_k", "()I", apiShims, "spriteNumber", "(Lnet/minecraft/item/Item;)I");
        method(itm, "getHarvestLevel", "(Lnet/minecraft/item/ItemStack;Ljava/lang/String;)I", apiShims, "harvestLevel", "(Lnet/minecraft/item/Item;Lnet/minecraft/item/ItemStack;Ljava/lang/String;)I");
        method(itm, "onBlockStartBreak", "(Lnet/minecraft/item/ItemStack;IIILnet/minecraft/entity/player/EntityPlayer;)Z", apiShims, "blockStartBreak",
                "(Lnet/minecraft/item/Item;Lnet/minecraft/item/ItemStack;IIILnet/minecraft/entity/player/EntityPlayer;)Z");
        method(itm, "func_111208_A", "()Ljava/lang/String;", apiShims, "iconString", "(Lnet/minecraft/item/Item;)Ljava/lang/String;");
        method(blk, "func_149641_N", "()Ljava/lang/String;", apiShims, "blockTextureName", bA + ")Ljava/lang/String;");
        method("net/minecraft/item/ItemDoor", "func_150924_a", "(Lnet/minecraft/world/World;IIIILnet/minecraft/block/Block;)V", apiShims, "placeDoor",
                "(Lnet/minecraft/world/World;IIIILnet/minecraft/block/Block;)V");
        method("net/minecraft/item/ItemDye", "applyBonemeal", "(Lnet/minecraft/item/ItemStack;Lnet/minecraft/world/World;IIILnet/minecraft/entity/player/EntityPlayer;)Z", apiShims, "bonemeal",
                "(Lnet/minecraft/item/ItemStack;Lnet/minecraft/world/World;IIILnet/minecraft/entity/player/EntityPlayer;)Z");
        method("net/minecraft/item/ItemDye", "func_150919_a", "(Lnet/minecraft/item/ItemStack;Lnet/minecraft/world/World;III)Z", apiShims, "bonemeal",
                "(Lnet/minecraft/item/ItemStack;Lnet/minecraft/world/World;III)Z");
        method("net/minecraft/item/ItemPotion", "func_77832_l", "(Lnet/minecraft/item/ItemStack;)Ljava/util/List;", apiShims, "potionEffects",
                "(Ljava/lang/Object;Lnet/minecraft/item/ItemStack;)Ljava/util/List;");
        method("net/minecraft/item/ItemStack", "func_111283_C", "()Lcom/google/common/collect/Multimap;", apiShims, "stackAttributes",
                "(Lnet/minecraft/item/ItemStack;)Lcom/google/common/collect/Multimap;");
        method("net/minecraft/item/ItemStack", "func_77943_a", "(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/world/World;IIIIFFF)Z", apiShims, "tryPlaceItem",
                "(Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/world/World;IIIIFFF)Z");
        method("net/minecraft/item/crafting/ShapedRecipes", "func_92100_c", "()Lnet/minecraft/item/crafting/ShapedRecipes;", apiShims, "copyNbtRecipe",
                "(Lnet/minecraft/item/crafting/ShapedRecipes;)Lnet/minecraft/item/crafting/ShapedRecipes;");
        method("net/minecraft/nbt/NBTUtil", "func_152460_a", "(Lnet/minecraft/nbt/NBTTagCompound;Lcom/mojang/authlib/GameProfile;)V", apiShims, "writeGameProfile",
                "(Lnet/minecraft/nbt/NBTTagCompound;Lcom/mojang/authlib/GameProfile;)V");
        method("net/minecraft/potion/Potion", "func_76389_a", "(Lnet/minecraft/potion/PotionEffect;)Ljava/lang/String;", apiShims, "durationString",
                "(Lnet/minecraft/potion/PotionEffect;)Ljava/lang/String;");
        method("net/minecraft/tileentity/TileEntity", "func_145844_m", "()Lnet/minecraft/network/Packet;", apiShims, "descriptionPacket",
                "(Lnet/minecraft/tileentity/TileEntity;)Lnet/minecraft/network/Packet;");
        STATIC_ACCESSORS.put("net/minecraft/tileentity/TileEntitySign.field_145915_a:[Ljava/lang/String;", SHIMS + "ApiShims107.signText(Lnet/minecraft/tileentity/TileEntitySign;)[Ljava/lang/String;|"
                + SHIMS + "ApiShims107.setSignText(Lnet/minecraft/tileentity/TileEntitySign;[Ljava/lang/String;)V");
        method("net/minecraft/village/MerchantRecipe", "func_77393_a", "(Lnet/minecraft/village/MerchantRecipe;)Z", apiShims, "sameTrade",
                "(Lnet/minecraft/village/MerchantRecipe;Lnet/minecraft/village/MerchantRecipe;)Z");
        method("net/minecraft/village/MerchantRecipeList", "func_77205_a", "(Lnet/minecraft/village/MerchantRecipe;)V", apiShims, "addTrade",
                "(Lnet/minecraft/village/MerchantRecipeList;Lnet/minecraft/village/MerchantRecipe;)V");
        method("net/minecraft/village/Village", "func_75569_c", "(III)Lnet/minecraft/village/VillageDoorInfo;", apiShims, "nearestDoor",
                "(Lnet/minecraft/village/Village;III)Lnet/minecraft/village/VillageDoorInfo;");
        method("net/minecraft/village/VillageDoorInfo", "func_75471_a", "()I", apiShims, "doorInsideX", "(Lnet/minecraft/village/VillageDoorInfo;)I");
        method("net/minecraft/village/VillageDoorInfo", "func_75472_c", "()I", apiShims, "doorInsideZ", "(Lnet/minecraft/village/VillageDoorInfo;)I");
        String wld = "net/minecraft/world/World";
        String wA = "(Lnet/minecraft/world/World;";
        method(wld, "func_147479_m", "(III)V", apiShims, "markForRender", wA + "III)V");
        method(wld, "func_72825_h", "(II)I", apiShims, "topSolidOrLiquid", wA + "II)I");
        method(wld, "func_72844_a", "(Lnet/minecraft/entity/Entity;IIIFZZZZ)Lnet/minecraft/pathfinding/PathEntity;", apiShims, "pathTo",
                wA + "Lnet/minecraft/entity/Entity;IIIFZZZZ)Lnet/minecraft/pathfinding/Path;");
        method(wld, "func_72846_b", "(DDDD)Lnet/minecraft/entity/player/EntityPlayer;", apiShims, "closestVulnerablePlayer", wA + "DDDD)Lnet/minecraft/entity/player/EntityPlayer;");
        method(wld, "func_82739_e", "(IIIII)V", apiShims, "broadcastSound", wA + "IIIII)V");
        method("net/minecraft/world/WorldProvider", "func_76570_a", "(I)Lnet/minecraft/world/WorldProvider;", apiShims, "providerFor", "(I)Lnet/minecraft/world/WorldProvider;");
        method("net/minecraft/world/biome/BiomeGenBase", "func_150564_a", "(III)F", apiShims, "temperature", "(Lnet/minecraft/world/biome/Biome;III)F");
        String ebs = "net/minecraft/world/chunk/storage/ExtendedBlockStorage";
        method(ebs, "func_150818_a", "(IIILnet/minecraft/block/Block;)V", apiShims, "storageSetBlock", "(L" + ebs + ";IIILnet/minecraft/block/Block;)V");
        method(ebs, "func_76654_b", "(IIII)V", apiShims, "storageSetMeta", "(L" + ebs + ";IIII)V");
        STATIC_ACCESSORS.put("net/minecraft/world/gen/ChunkProviderServer.field_73246_d:Lnet/minecraft/world/chunk/IChunkProvider;",
                SHIMS + "ApiShims107.serverProviderItself(Lnet/minecraft/world/gen/ChunkProviderServer;)Lnet/minecraft/world/chunk/IChunkProvider;|-");
        FIELDS.put("net/minecraft/world/gen/ChunkProviderHell.field_73172_c:Lnet/minecraft/world/gen/structure/MapGenNetherBridge;",
                SHIMS + "ApiShims107.netherBridge(Lnet/minecraft/world/gen/ChunkGeneratorHell;)Lnet/minecraft/world/gen/structure/MapGenNetherBridge;");
        // Renderers Witchery extends: 1.7.10's constructors, without a manager.
        ADAPTED.put(ren + "Snowball", "com/michaelsebero/portium/mods107/adapter/RenderSnowball107");
        ADAPTED.put(ren + "Ocelot", "com/michaelsebero/portium/mods107/adapter/RenderOcelot107");
        ADAPTED.put(ren + "Player", "com/michaelsebero/portium/mods107/adapter/RenderPlayer107");
        method("net/minecraft/world/gen/feature/WorldGenerator", "func_76484_a", "(Lnet/minecraft/world/World;Ljava/util/Random;III)Z", apiShims, "generate",
                "(Lnet/minecraft/world/gen/feature/WorldGenerator;Lnet/minecraft/world/World;Ljava/util/Random;III)Z");
        CONSTRUCTORS.put("net/minecraft/world/gen/feature/WorldGenMegaJungle.<init>(ZIIII)V", SHIMS + "ApiShims107.megaJungle(ZIIII)Lnet/minecraft/world/gen/feature/WorldGenMegaJungle;");
        CONSTRUCTORS.put("net/minecraft/world/gen/feature/WorldGenTrees.<init>(ZIIIZ)V", SHIMS + "ApiShims107.trees(ZIIIZ)Lnet/minecraft/world/gen/feature/WorldGenTrees;");
        String sbb = "net/minecraft/world/gen/structure/StructureBoundingBox";
        method(sbb, "func_78881_e", "()I", apiShims, "boxCenterX", "(L" + sbb + ";)I");
        method(sbb, "func_78891_g", "()I", apiShims, "boxCenterZ", "(L" + sbb + ";)I");
        method(sbb, "func_78890_b", "(III)Z", apiShims, "boxContains", "(L" + sbb + ";III)Z");
        String vp = "net/minecraft/world/gen/structure/StructureVillagePieces$";
        String vpDesc = "(L" + vp + "Start;Ljava/util/List;Ljava/util/Random;IIIII)";
        String[][] pieces = {{"Church", "func_74919_a"}, {"Field1", "func_74900_a"}, {"Field2", "func_74902_a"}, {"Hall", "func_74906_a"}, {"House1", "func_74898_a"},
                {"House2", "func_74915_a"}, {"House3", "func_74921_a"}, {"House4Garden", "func_74912_a"}, {"WoodHut", "func_74908_a"}};
        for (String[] piece : pieces) {
            method(vp + piece[0], piece[1], vpDesc + "L" + vp + piece[0] + ";", apiShims, "villagePiece" + piece[0], vpDesc + "L" + vp + piece[0] + ";");
        }
        STATIC_ACCESSORS.put(vp + "Start.field_74927_b:Z", SHIMS + "ApiShims107.villageInDesert(Ljava/lang/Object;)Z|-");
        method("net/minecraft/world/gen/structure/StructureComponent", "func_74881_a", "(Lnet/minecraft/world/World;Lnet/minecraft/world/gen/structure/StructureBoundingBox;Ljava/util/Random;IIII)V",
                apiShims, "placeDoor", "(Ljava/lang/Object;Lnet/minecraft/world/World;Lnet/minecraft/world/gen/structure/StructureBoundingBox;Ljava/util/Random;IIII)V");
        String forge = "net/minecraftforge/";
        method(forge + "common/IPlantable", "getPlantMetadata", "(" + acc + "III)I", apiShims, "plantMeta", "(Lnet/minecraftforge/common/IPlantable;" + acc + "III)I");
        method(forge + "common/IPlantable", "getPlantType", "(" + acc + "III)Lnet/minecraftforge/common/EnumPlantType;", apiShims, "plantType",
                "(Lnet/minecraftforge/common/IPlantable;" + acc + "III)Lnet/minecraftforge/common/EnumPlantType;");
        method(forge + "common/IShearable", "isShearable", "(Lnet/minecraft/item/ItemStack;" + acc + "III)Z", apiShims, "isShearable",
                "(Lnet/minecraftforge/common/IShearable;Lnet/minecraft/item/ItemStack;" + acc + "III)Z");
        method(forge + "common/IShearable", "onSheared", "(Lnet/minecraft/item/ItemStack;" + acc + "IIII)Ljava/util/ArrayList;", apiShims, "onSheared",
                "(Lnet/minecraftforge/common/IShearable;Lnet/minecraft/item/ItemStack;" + acc + "IIII)Ljava/util/ArrayList;");
        STATIC_ACCESSORS.put(forge + "event/ServerChatEvent.component:Lnet/minecraft/util/ChatComponentTranslation;",
                SHIMS + "ApiShims107.chatComponent(Lnet/minecraftforge/event/ServerChatEvent;)Lnet/minecraft/util/text/TextComponentTranslation;|"
                        + SHIMS + "ApiShims107.setChatComponent(Lnet/minecraftforge/event/ServerChatEvent;Lnet/minecraft/util/text/TextComponentTranslation;)V");
        for (String axis : new String[]{"x", "y", "z"}) {
            FIELDS.put(forge + "event/entity/player/PlayerSleepInBedEvent." + axis + ":I",
                    SHIMS + "ApiShims107.sleep" + axis.toUpperCase(java.util.Locale.ROOT) + "(Lnet/minecraftforge/event/entity/player/PlayerSleepInBedEvent;)I");
        }
        method(forge + "event/terraingen/TerrainGen", "saplingGrowTree", "(Lnet/minecraft/world/World;Ljava/util/Random;III)Z", apiShims, "saplingGrowTree",
                "(Lnet/minecraft/world/World;Ljava/util/Random;III)Z");
        CONSTRUCTORS.put(forge + "event/world/BlockEvent$BreakEvent.<init>(IIILnet/minecraft/world/World;Lnet/minecraft/block/Block;ILnet/minecraft/entity/player/EntityPlayer;)V",
                SHIMS + "ApiShims107.breakEvent(IIILnet/minecraft/world/World;Lnet/minecraft/block/Block;ILnet/minecraft/entity/player/EntityPlayer;)Lnet/minecraftforge/event/world/BlockEvent$BreakEvent;");
        FIELDS.put(forge + "event/world/BlockEvent$HarvestDropsEvent.block:Lnet/minecraft/block/Block;", SHIMS + "ApiShims107.dropsBlock(Lnet/minecraftforge/event/world/BlockEvent$HarvestDropsEvent;)Lnet/minecraft/block/Block;");
        FIELDS.put(forge + "event/world/BlockEvent$HarvestDropsEvent.blockMetadata:I", SHIMS + "ApiShims107.dropsMeta(Lnet/minecraftforge/event/world/BlockEvent$HarvestDropsEvent;)I");
        // setBlockTextureName called through a variable of the plain block type: on a 1.7.10 block, its own.
        method("net/minecraft/block/Block", "func_149658_d", "(Ljava/lang/String;)Lnet/minecraft/block/Block;", apiShims, "setBlockTextureName",
                "(Lnet/minecraft/block/Block;Ljava/lang/String;)Lnet/minecraft/block/Block;");
        // A plain item made in 1.7.10 code is a 1.7.10 item (its texture name, icon, tooltip): the adapter.
        CONSTRUCTORS.put("net/minecraft/item/Item.<init>()V", SHIMS + "ApiShims107.plainItem()Lnet/minecraft/item/Item;");
        // Packets 1.12 made differently.
        CONSTRUCTORS.put("net/minecraft/network/play/server/S08PacketPlayerPosLook.<init>(DDDFFZ)V",
                SHIMS + "EntityShims107.posLook(DDDFFZ)Lnet/minecraft/network/play/server/SPacketPlayerPosLook;");
        CONSTRUCTORS.put("net/minecraft/network/play/server/S14PacketEntity$S17PacketEntityLookMove.<init>(IBBBBB)V",
                SHIMS + "EntityShims107.lookMove(IBBBBB)Lnet/minecraft/network/play/server/SPacketEntity$S17PacketEntityLookMove;");
        CONSTRUCTORS.put("net/minecraft/network/play/server/S26PacketMapChunkBulk.<init>(Ljava/util/List;)V",
                SHIMS + "WorldShims107.chunkBulk(Ljava/util/List;)Lnet/minecraft/network/play/server/SPacketChunkData;");
        String hurt = "net/minecraft/entity/ai/EntityAIHurtByTarget.<init>(Lnet/minecraft/entity/EntityCreature;Z)V";
        CONSTRUCTORS.put(hurt, SHIMS + "WorldShims107.hurtByTarget(Lnet/minecraft/entity/EntityCreature;Z)Lnet/minecraft/entity/ai/EntityAIHurtByTarget;");
        CONSTRUCTORS.put("net/minecraft/entity/ai/EntityAINearestAttackableTarget.<init>(Lnet/minecraft/entity/EntityCreature;Ljava/lang/Class;IZZLnet/minecraft/command/IEntitySelector;)V",
                SHIMS + "ApiShims107.nearestTarget(Lnet/minecraft/entity/EntityCreature;Ljava/lang/Class;IZZLcom/michaelsebero/portium/mods107/api/IEntitySelector107;)Lnet/minecraft/entity/ai/EntityAINearestAttackableTarget;");
        CONSTRUCTORS.put("net/minecraft/entity/ai/EntityAINearestAttackableTarget.<init>(Lnet/minecraft/entity/EntityCreature;Ljava/lang/Class;IZZ)V",
                SHIMS + "WorldShims107.nearestTarget(Lnet/minecraft/entity/EntityCreature;Ljava/lang/Class;IZZ)Lnet/minecraft/entity/ai/EntityAINearestAttackableTarget;");
        FIELDS.put("net/minecraft/stats/StatList.field_75951_w:Lnet/minecraft/stats/StatBase;", SHIMS + "WorldShims107.dummyStat()Lnet/minecraft/stats/StatBase;");
        FIELD_RENAMES.put("net/minecraftforge/common/BiomeDictionary$Type.DESERT", "net/minecraftforge/common/BiomeDictionary$Type.SANDY");
        FIELD_RENAMES.put("net/minecraftforge/common/BiomeDictionary$Type.FROZEN", "net/minecraftforge/common/BiomeDictionary$Type.SNOWY");
        GUARDED.put("func_77653_i(Lnet/minecraft/item/ItemStack;)Ljava/lang/String;", "portium$displayName");
        String biome = "Lnet/minecraft/world/biome/Biome;";
        FIELDS.put("net/minecraft/world/biome/BiomeGenBase.field_76756_M:I", SHIMS + "WorldShims107.biomeId(" + biome + ")I");
        FIELDS.put("net/minecraft/world/biome/BiomeGenBase.field_76750_F:F", SHIMS + "WorldShims107.biomeTemperature(" + biome + ")F");
        FIELDS.put("net/minecraft/world/biome/BiomeGenBase.field_76751_G:F", SHIMS + "WorldShims107.biomeRainfall(" + biome + ")F");
        FIELDS.put("net/minecraft/world/biome/BiomeGenBase.field_76791_y:Ljava/lang/String;", SHIMS + "WorldShims107.biomeName(" + biome + ")Ljava/lang/String;");
        // A player's inventory: arrays in 1.7.10, lists in 1.12 (read as arrays of what's there, an empty slot null; a write to the array isn't kept).
        String inv = "Lnet/minecraft/entity/player/InventoryPlayer;";
        FIELDS.put("net/minecraft/entity/player/InventoryPlayer.field_70462_a:[Lnet/minecraft/item/ItemStack;", SHIMS + "ItemShims107.mainInventory(" + inv + ")[Lnet/minecraft/item/ItemStack;");
        FIELDS.put("net/minecraft/entity/player/InventoryPlayer.field_70460_b:[Lnet/minecraft/item/ItemStack;", SHIMS + "ItemShims107.armorInventory(" + inv + ")[Lnet/minecraft/item/ItemStack;");
        CONSTRUCTORS.put("net/minecraft/entity/ai/attributes/RangedAttribute.<init>(Ljava/lang/String;DDD)V",
                SHIMS + "EntityShims107.rangedAttribute(Ljava/lang/String;DDD)Lnet/minecraft/entity/ai/attributes/RangedAttribute;");
        FIELDS.put("net/minecraft/client/Minecraft.field_71451_h:Lnet/minecraft/entity/EntityLivingBase;", SHIMS + "ClientShims107.renderViewEntity(Lnet/minecraft/client/Minecraft;)Lnet/minecraft/entity/EntityLivingBase;");
        method("cpw/mods/fml/client/registry/RenderingRegistry", "registerEntityRenderingHandler", "(Ljava/lang/Class;Lnet/minecraft/client/renderer/entity/Render;)V", "ClientShims107",
                "registerEntityRenderer", "(Ljava/lang/Class;Lnet/minecraft/client/renderer/entity/Render;)V");
        // 1.7.10's ray trace result had the block's coordinates and the side as ints.
        String mop = "net/minecraft/util/MovingObjectPosition.";
        String rtr = "(Lnet/minecraft/util/math/RayTraceResult;)I";
        FIELDS.put(mop + "field_72311_b:I", SHIMS + "WorldShims107.hitX" + rtr);
        FIELDS.put(mop + "field_72312_c:I", SHIMS + "WorldShims107.hitY" + rtr);
        FIELDS.put(mop + "field_72309_d:I", SHIMS + "WorldShims107.hitZ" + rtr);
        FIELDS.put(mop + "field_72310_e:I", SHIMS + "WorldShims107.hitSide" + rtr);
        CONSTRUCTORS.put(mop + "<init>(IIIILnet/minecraft/util/Vec3;)V", SHIMS + "WorldShims107.rayTrace(IIIILnet/minecraft/util/math/Vec3d;)Lnet/minecraft/util/math/RayTraceResult;");
        CONSTRUCTORS.put(mop + "<init>(IIIILnet/minecraft/util/Vec3;Z)V", SHIMS + "WorldShims107.rayTrace(IIIILnet/minecraft/util/math/Vec3d;Z)Lnet/minecraft/util/math/RayTraceResult;");
        ADAPTED.put("net/minecraft/client/particle/EntityFX", "com/michaelsebero/portium/mods107/adapter/Particle107");
        // A particle's entity fields (1.7.10 ids) are the particle's own in 1.12.
        String fx = "net/minecraft/client/particle/EntityFX.";
        String particle = "net/minecraft/client/particle/Particle.";
        String[][] fields = {{"field_70165_t", "field_187126_f"}, {"field_70163_u", "field_187127_g"}, {"field_70161_v", "field_187128_h"}, {"field_70169_q", "field_187123_c"},
                {"field_70167_r", "field_187124_d"}, {"field_70166_s", "field_187125_e"}, {"field_70159_w", "field_187129_i"}, {"field_70181_x", "field_187130_j"},
                {"field_70179_y", "field_187131_k"}, {"field_70170_p", "field_187122_b"}, {"field_70146_Z", "field_187136_p"}, {"field_70122_E", "field_187132_l"},
                {"field_70130_N", "field_187134_n"}, {"field_70131_O", "field_187135_o"}, {"field_70128_L", "field_187133_m"}, {"field_70121_D", "field_187120_G"}};
        for (String[] each : fields) FIELD_RENAMES.put(fx + each[0], particle + each[1]);
        // renderParticle(tessellator, ...) on a particle typed as 1.7.10's EntityFX (1.12's Particle): a mod particle's own.
        // Entity methods called on a particle through EntityFX itself (a mod's particle engine): 1.12's particle's.
        // A development game resolved these by their readable names; a production one has only the ids.
        METHODS.put(fx + "func_70071_h_()V", SHIMS + "ClientShims107.particleTick(Lnet/minecraft/client/particle/Particle;)V");
        METHODS.put(fx + "func_70070_b(F)I", SHIMS + "ClientShims107.particleBrightness(Lnet/minecraft/client/particle/Particle;F)I");
        METHODS.put(fx + "func_70107_b(DDD)V", SHIMS + "ClientShims107.particlePosition(Lnet/minecraft/client/particle/Particle;DDD)V");
        METHODS.put(fx + "func_70539_a(Lnet/minecraft/client/renderer/Tessellator;FFFFFF)V",
                SHIMS + "ClientShims107.renderParticle(Ljava/lang/Object;Lcom/michaelsebero/portium/mods107/api/Tessellator107;FFFFFF)V");
        // isDead is 1.12's protected isExpired: read and set through the public calls (Thaumcraft's particle engine
        // checks other particles').
        for (String owner : new String[]{fx, particle}) {
            STATIC_ACCESSORS.put(owner + "field_70128_L:Z", SHIMS + "ClientShims107.particleDead(Ljava/lang/Object;)Z|" + SHIMS + "ClientShims107.setParticleDead(Ljava/lang/Object;Z)V");
        }
        // Block events: 1.7.10 had the coordinates as fields.
        for (String axis : new String[]{"x", "y", "z"}) {
            FIELDS.put("net/minecraftforge/event/world/BlockEvent." + axis + ":I", SHIMS + "WorldShims107.eventPos" + axis.toUpperCase(java.util.Locale.ROOT) + "(Lnet/minecraftforge/event/world/BlockEvent;)I");
        }
        FIELDS.put("net/minecraft/world/biome/BiomeGenBase.field_76790_z:I", SHIMS + "WorldShims107.biomeColour(Lnet/minecraft/world/biome/Biome;)I");
        CONSTRUCTORS.put("net/minecraftforge/fluids/FluidStack.<init>(II)V", SHIMS + "WorldShims107.fluidStack(II)Lnet/minecraftforge/fluids/FluidStack;");
        CONSTRUCTORS.put("net/minecraftforge/event/terraingen/PopulateChunkEvent$Pre.<init>(Lnet/minecraft/world/chunk/IChunkProvider;Lnet/minecraft/world/World;Ljava/util/Random;IIZ)V",
                SHIMS + "WorldShims107.populatePre(Lnet/minecraft/world/chunk/IChunkProvider;Lnet/minecraft/world/World;Ljava/util/Random;IIZ)Lnet/minecraftforge/event/terraingen/PopulateChunkEvent$Pre;");
        CONSTRUCTORS.put("net/minecraft/inventory/SlotCrafting.<init>(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/inventory/IInventory;Lnet/minecraft/inventory/IInventory;III)V",
                SHIMS + "ItemShims107.craftingSlot(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/inventory/IInventory;Lnet/minecraft/inventory/IInventory;III)Lnet/minecraft/inventory/SlotCrafting;");
        CONSTRUCTORS.put("net/minecraft/world/chunk/Chunk.<init>(Lnet/minecraft/world/World;[Lnet/minecraft/block/Block;[BII)V",
                SHIMS + "WorldShims107.chunk(Lnet/minecraft/world/World;[Lnet/minecraft/block/Block;[BII)Lnet/minecraft/world/chunk/Chunk;");
        // A ray trace result's block and side, written too.
        String hit = "net/minecraft/util/MovingObjectPosition.";
        String rt = "(Lnet/minecraft/util/math/RayTraceResult;";
        String[][] hits = {{"field_72311_b", "X"}, {"field_72312_c", "Y"}, {"field_72309_d", "Z"}, {"field_72310_e", "Side"}};
        for (String[] each : hits) STATIC_ACCESSORS.put(hit + each[0] + ":I", SHIMS + "WorldShims107.hit" + each[1] + rt + ")I|" + SHIMS + "WorldShims107.setHit" + each[1] + rt + "I)V");
        FIELDS.put("net/minecraftforge/event/entity/player/PlayerInteractEvent.action:Lnet/minecraftforge/event/entity/player/PlayerInteractEvent$Action;",
                SHIMS + "EntityShims107.interactAction(Lnet/minecraftforge/event/entity/player/PlayerInteractEvent;)Lcom/michaelsebero/portium/mods107/api/PlayerInteractAction;");
        method("net/minecraftforge/event/ForgeEventFactory", "onPlayerInteract",
                "(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraftforge/event/entity/player/PlayerInteractEvent$Action;IIIILnet/minecraft/world/World;)Lnet/minecraftforge/event/entity/player/PlayerInteractEvent;",
                "EntityShims107", "playerInteract",
                "(Lnet/minecraft/entity/player/EntityPlayer;Lcom/michaelsebero/portium/mods107/api/PlayerInteractAction;IIIILnet/minecraft/world/World;)Lnet/minecraftforge/event/entity/player/PlayerInteractEvent;");
        // Models and limbs: 1.7.10's fields under 1.12's ids.
        String biped = "net/minecraft/client/model/ModelBiped.";
        String[][] parts = {{"field_78112_f", "field_178723_h"}, {"field_78113_g", "field_178724_i"}, {"field_78114_d", "field_178720_f"}, {"field_78123_h", "field_178721_j"},
                {"field_78124_i", "field_178722_k"}};
        for (String[] each : parts) FIELD_RENAMES.put(biped + each[0], biped + each[1]);
        STATIC_ACCESSORS.put(biped + "field_78120_m:I", SHIMS + "ClientShims107.zero(Ljava/lang/Object;)I|-");
        STATIC_ACCESSORS.put(biped + "field_78119_l:I", SHIMS + "ClientShims107.zero(Ljava/lang/Object;)I|-");
        STATIC_ACCESSORS.put(biped + "field_78118_o:Z", SHIMS + "ClientShims107.no(Ljava/lang/Object;)Z|-");
        FIELD_RENAMES.put("net/minecraft/entity/EntityLivingBase.field_70754_ba", "net/minecraft/entity/EntityLivingBase.field_184619_aG");
        FIELD_RENAMES.put("net/minecraft/entity/EntityLivingBase.field_70722_aY", "net/minecraft/entity/EntityLivingBase.field_184618_aE");
        FIELDS.put("net/minecraft/item/crafting/ShapedRecipes.field_77574_d:[Lnet/minecraft/item/ItemStack;", SHIMS + "ItemShims107.recipeItems(Lnet/minecraft/item/crafting/ShapedRecipes;)[Lnet/minecraft/item/ItemStack;");
        // 1.7.10's recipe inputs are stacks (and ore lists); 1.12's, ingredients (Thaumcraft works out aspects from them).
        FIELDS.put("net/minecraft/item/crafting/ShapelessRecipes.field_77579_b:Ljava/util/List;", SHIMS + "ItemShims107.shapelessItems(Lnet/minecraft/item/crafting/ShapelessRecipes;)Ljava/util/List;");
        // The player's eyes over its position (1.7.10's client player stood at its eyes).
        for (String player : new String[]{"net/minecraft/entity/player/EntityPlayer", "net/minecraft/entity/player/EntityPlayerMP", "net/minecraft/client/entity/EntityPlayerSP", "net/minecraft/client/entity/AbstractClientPlayer"}) {
            METHODS.put(player + ".getDefaultEyeHeight()F", SHIMS + "EntityShims107.defaultEyeHeight(Lnet/minecraft/entity/player/EntityPlayer;)F");
        }
        // Reflection by 1.7.10's names and SRG ids (and, in a development game, the readable names of those ids).
        for (String helper : new String[]{"cpw/mods/fml/relauncher/ReflectionHelper", "net/minecraftforge/fml/relauncher/ReflectionHelper"}) {
            METHODS.put(helper + ".getPrivateValue(Ljava/lang/Class;Ljava/lang/Object;[Ljava/lang/String;)Ljava/lang/Object;",
                    SHIMS + "ReflectShims107.getPrivateValue(Ljava/lang/Class;Ljava/lang/Object;[Ljava/lang/String;)Ljava/lang/Object;");
            METHODS.put(helper + ".setPrivateValue(Ljava/lang/Class;Ljava/lang/Object;Ljava/lang/Object;[Ljava/lang/String;)V",
                    SHIMS + "ReflectShims107.setPrivateValue(Ljava/lang/Class;Ljava/lang/Object;Ljava/lang/Object;[Ljava/lang/String;)V");
            METHODS.put(helper + ".findField(Ljava/lang/Class;[Ljava/lang/String;)Ljava/lang/reflect/Field;",
                    SHIMS + "ReflectShims107.findField(Ljava/lang/Class;[Ljava/lang/String;)Ljava/lang/reflect/Field;");
        }
        for (String helper : new String[]{"cpw/mods/fml/common/ObfuscationReflectionHelper", "net/minecraftforge/fml/common/ObfuscationReflectionHelper"}) {
            METHODS.put(helper + ".getPrivateValue(Ljava/lang/Class;Ljava/lang/Object;[Ljava/lang/String;)Ljava/lang/Object;",
                    SHIMS + "ReflectShims107.obfGetPrivateValue(Ljava/lang/Class;Ljava/lang/Object;[Ljava/lang/String;)Ljava/lang/Object;");
            METHODS.put(helper + ".setPrivateValue(Ljava/lang/Class;Ljava/lang/Object;Ljava/lang/Object;[Ljava/lang/String;)V",
                    SHIMS + "ReflectShims107.obfSetPrivateValue(Ljava/lang/Class;Ljava/lang/Object;Ljava/lang/Object;[Ljava/lang/String;)V");
        }
        // Raw GL state calls through 1.12's state manager, so its cache stays true (client code only).
        METHODS.put("org/lwjgl/opengl/GL11.glEnable(I)V", SHIMS + "GLShims107.glEnable(I)V");
        METHODS.put("org/lwjgl/opengl/GL11.glDisable(I)V", SHIMS + "GLShims107.glDisable(I)V");
        METHODS.put("org/lwjgl/opengl/GL11.glBlendFunc(II)V", SHIMS + "GLShims107.glBlendFunc(II)V");
        METHODS.put("org/lwjgl/opengl/GL11.glDepthMask(Z)V", SHIMS + "GLShims107.glDepthMask(Z)V");
        METHODS.put("org/lwjgl/opengl/GL11.glDepthFunc(I)V", SHIMS + "GLShims107.glDepthFunc(I)V");
        METHODS.put("org/lwjgl/opengl/GL11.glAlphaFunc(IF)V", SHIMS + "GLShims107.glAlphaFunc(IF)V");
        METHODS.put("org/lwjgl/opengl/GL11.glShadeModel(I)V", SHIMS + "GLShims107.glShadeModel(I)V");
        METHODS.put("org/lwjgl/opengl/GL11.glColorMask(ZZZZ)V", SHIMS + "GLShims107.glColorMask(ZZZZ)V");
        METHODS.put("org/lwjgl/opengl/GL11.glPolygonOffset(FF)V", SHIMS + "GLShims107.glPolygonOffset(FF)V");
        METHODS.put("org/lwjgl/opengl/GL11.glColor4f(FFFF)V", SHIMS + "GLShims107.glColor4f(FFFF)V");
        METHODS.put("org/lwjgl/opengl/GL11.glColor3f(FFF)V", SHIMS + "GLShims107.glColor3f(FFF)V");
        METHODS.put("org/lwjgl/opengl/GL11.glColor4d(DDDD)V", SHIMS + "GLShims107.glColor4d(DDDD)V");
        METHODS.put("org/lwjgl/opengl/GL11.glColor3d(DDD)V", SHIMS + "GLShims107.glColor3d(DDD)V");
        METHODS.put("org/lwjgl/opengl/GL11.glColor4ub(BBBB)V", SHIMS + "GLShims107.glColor4ub(BBBB)V");
        METHODS.put("org/lwjgl/opengl/GL11.glColor3ub(BBB)V", SHIMS + "GLShims107.glColor3ub(BBB)V");
        METHODS.put("org/lwjgl/opengl/GL11.glBindTexture(II)V", SHIMS + "GLShims107.glBindTexture(II)V");
        METHODS.put("org/lwjgl/opengl/GL11.glPushAttrib(I)V", SHIMS + "GLShims107.glPushAttrib(I)V");
        METHODS.put("org/lwjgl/opengl/GL11.glPopAttrib()V", SHIMS + "GLShims107.glPopAttrib()V");
        METHODS.put("org/lwjgl/opengl/GL13.glActiveTexture(I)V", SHIMS + "GLShims107.glActiveTexture(I)V");
        METHODS.put("net/minecraft/client/renderer/OpenGlHelper.func_77473_a(I)V", SHIMS + "GLShims107.glActiveTexture(I)V");
        // A 1.7.10 mod's own config file and jar (the preInit event the mods get is Portium's).
        for (String event : new String[]{"cpw/mods/fml/common/event/FMLPreInitializationEvent", "net/minecraftforge/fml/common/event/FMLPreInitializationEvent"}) {
            METHODS.put(event + ".getSuggestedConfigurationFile()Ljava/io/File;",
                    SHIMS + "GameShims107.suggestedConfig(Lnet/minecraftforge/fml/common/event/FMLPreInitializationEvent;)Ljava/io/File;");
            METHODS.put(event + ".getSourceFile()Ljava/io/File;",
                    SHIMS + "GameShims107.sourceFile(Lnet/minecraftforge/fml/common/event/FMLPreInitializationEvent;)Ljava/io/File;");
        }
        // A 1.7.10 mod's buttons: 1.7.10's drawButton without the partial ticks (GuiButton107), and calls of it on any button.
        ADAPTED.put("net/minecraft/client/gui/GuiButton", "com/michaelsebero/portium/mods107/adapter/GuiButton107");
        METHODS.put("net/minecraft/client/gui/GuiButton.func_146112_a(Lnet/minecraft/client/Minecraft;II)V",
                SHIMS + "ClientShims107.drawButton(Lnet/minecraft/client/gui/GuiButton;Lnet/minecraft/client/Minecraft;II)V");
        METHODS.put("net/minecraftforge/oredict/ShapedOreRecipe.getInput()[Ljava/lang/Object;", SHIMS + "ItemShims107.oreInput(Lnet/minecraftforge/oredict/ShapedOreRecipe;)[Ljava/lang/Object;");
        METHODS.put("net/minecraftforge/oredict/ShapelessOreRecipe.getInput()Ljava/util/ArrayList;", SHIMS + "ItemShims107.oreInput(Lnet/minecraftforge/oredict/ShapelessOreRecipe;)Ljava/util/ArrayList;");
        // Client packet handlers run on the game's thread (1.7.10 ran them on the network thread; see NetworkShims107).
        String wrapper = "cpw/mods/fml/common/network/simpleimpl/SimpleNetworkWrapper.registerMessage(";
        String legacySide = "ILcpw/mods/fml/relauncher/Side;)V";
        String networkShim = "(Lnet/minecraftforge/fml/common/network/simpleimpl/SimpleNetworkWrapper;";
        METHODS.put(wrapper + "Ljava/lang/Class;Ljava/lang/Class;" + legacySide,
                SHIMS + "NetworkShims107.registerMessage" + networkShim + "Ljava/lang/Class;Ljava/lang/Class;ILnet/minecraftforge/fml/relauncher/Side;)V");
        METHODS.put(wrapper + "Lcpw/mods/fml/common/network/simpleimpl/IMessageHandler;Ljava/lang/Class;" + legacySide,
                SHIMS + "NetworkShims107.registerMessage" + networkShim + "Lnet/minecraftforge/fml/common/network/simpleimpl/IMessageHandler;Ljava/lang/Class;ILnet/minecraftforge/fml/relauncher/Side;)V");
        // A harvest's drops: 1.7.10's public ArrayList, 1.12's list behind a getter (a live ArrayList view of it).
        FIELDS.put("net/minecraftforge/event/world/BlockEvent$HarvestDropsEvent.drops:Ljava/util/ArrayList;",
                SHIMS + "LiveList107.harvestDrops(Lnet/minecraftforge/event/world/BlockEvent$HarvestDropsEvent;)Ljava/util/ArrayList;");
        // 1.12's lava particle's constructor is protected: made by its factory.
        CONSTRUCTORS.put("net/minecraft/client/particle/EntityLavaFX.<init>(Lnet/minecraft/world/World;DDD)V",
                SHIMS + "ClientShims107.lava(Lnet/minecraft/world/World;DDD)Lnet/minecraft/client/particle/ParticleLava;");
        CONSTRUCTORS.put("net/minecraft/client/particle/EntityDiggingFX.<init>(Lnet/minecraft/world/World;DDDDDDLnet/minecraft/block/Block;II)V",
                SHIMS + "ClientShims107.digging(Lnet/minecraft/world/World;DDDDDDLnet/minecraft/block/Block;II)Lnet/minecraft/client/particle/ParticleDigging;");
        // Client: 1.7.10's fields and calls of drawing helpers.
        String ari = "net/minecraft/client/renderer/ActiveRenderInfo.";
        FIELDS.put(ari + "field_74592_a:F", SHIMS + "ClientShims107.cameraX()F");
        // The view's rotation (billboarded particles): private in 1.12, which has getters.
        String[][] rotations = {{"field_74588_d", "rotationX"}, {"field_74589_e", "rotationXZ"}, {"field_74586_f", "rotationZ"}, {"field_74587_g", "rotationYZ"},
                {"field_74596_h", "rotationXY"}};
        for (String[] each : rotations) FIELDS.put(ari + each[0] + ":F", SHIMS + "ClientShims107." + each[1] + "()F");
        FIELDS.put(ari + "field_74590_b:F", SHIMS + "ClientShims107.cameraY()F");
        FIELDS.put(ari + "field_74591_c:F", SHIMS + "ClientShims107.cameraZ()F");
        FIELDS.put("net/minecraft/util/Timer.field_74281_c:F", SHIMS + "ClientShims107.partialTicks(Lnet/minecraft/util/Timer;)F");
        FIELDS.put("net/minecraft/client/entity/AbstractClientPlayer.field_110314_b:Lnet/minecraft/util/ResourceLocation;", SHIMS + "ClientShims107.stevePng()Lnet/minecraft/util/ResourceLocation;");
        FIELDS.put("net/minecraft/client/renderer/texture/TextureMap.field_110576_c:Lnet/minecraft/util/ResourceLocation;", SHIMS + "ClientShims107.itemAtlas()Lnet/minecraft/util/ResourceLocation;");
        FIELDS.put("net/minecraft/client/renderer/entity/RenderManager.field_78721_f:Lnet/minecraft/client/renderer/ItemRenderer;",
                SHIMS + "ClientShims107.itemRenderer(Lnet/minecraft/client/renderer/entity/RenderManager;)Lnet/minecraft/client/renderer/ItemRenderer;");
        String renderItem = "Lnet/minecraft/client/renderer/entity/RenderItem;";
        // 1.7.10's GUI item renderer was a static field of the screen.
        FIELDS.put("net/minecraft/client/gui/GuiScreen.field_146296_j:" + renderItem, SHIMS + "ClientShims107.guiItemRender()Lcom/michaelsebero/portium/mods107/adapter/RenderItem107;");
        STATIC_ACCESSORS.put("net/minecraft/entity/player/InventoryPlayer.field_70459_e:Z", SHIMS + "ClientShims107.no(Ljava/lang/Object;)Z|-");
        STATIC_ACCESSORS.put("net/minecraft/client/settings/GameSettings.field_151443_J:I", SHIMS + "ClientShims107.zero(Ljava/lang/Object;)I|-");
        CONSTRUCTORS.put("net/minecraft/client/gui/ScaledResolution.<init>(Lnet/minecraft/client/Minecraft;II)V", SHIMS + "ClientShims107.scaled(Lnet/minecraft/client/Minecraft;II)Lnet/minecraft/client/gui/ScaledResolution;");
        CONSTRUCTORS.put("net/minecraft/inventory/ContainerChest.<init>(Lnet/minecraft/inventory/IInventory;Lnet/minecraft/inventory/IInventory;)V",
                SHIMS + "ItemShims107.chestContainer(Lnet/minecraft/inventory/IInventory;Lnet/minecraft/inventory/IInventory;)Lnet/minecraft/inventory/ContainerChest;");
        method("net/minecraftforge/fluids/FluidRegistry", "getFluid", "(I)Lnet/minecraftforge/fluids/Fluid;", "WorldShims107", "fluidById", "(I)Lnet/minecraftforge/fluids/Fluid;");
        method("net/minecraft/crash/CrashReportCategory", "func_71500_a", "(Ljava/lang/String;Ljava/util/concurrent/Callable;)V", "WorldShims107", "crashDetail",
                "(Lnet/minecraft/crash/CrashReportCategory;Ljava/lang/String;Ljava/util/concurrent/Callable;)V");
        method("net/minecraftforge/oredict/ShapedOreRecipe", "getInput", "()[Ljava/lang/Object;", "ItemShims107", "shapedInput", "(Lnet/minecraftforge/oredict/ShapedOreRecipe;)[Ljava/lang/Object;");
        method("net/minecraftforge/oredict/ShapelessOreRecipe", "getInput", "()Ljava/util/ArrayList;", "ItemShims107", "shapelessInput", "(Lnet/minecraftforge/oredict/ShapelessOreRecipe;)Ljava/util/ArrayList;");
        method("net/minecraftforge/client/MinecraftForgeClient", "getItemRenderer", "(Lnet/minecraft/item/ItemStack;Lnet/minecraftforge/client/IItemRenderer$ItemRenderType;)Lnet/minecraftforge/client/IItemRenderer;",
                "ClientShims107", "itemRenderer", "(Lnet/minecraft/item/ItemStack;Lcom/michaelsebero/portium/mods107/api/IItemRenderer$ItemRenderType;)Lcom/michaelsebero/portium/mods107/api/IItemRenderer;");
        method("net/minecraft/entity/player/EntityPlayer", "openGui", "(Ljava/lang/Object;ILnet/minecraft/world/World;III)V", "GameShims107", "openGui",
                "(Lnet/minecraft/entity/player/EntityPlayer;Ljava/lang/Object;ILnet/minecraft/world/World;III)V");
        STATIC_HOLDERS.put("net/minecraft/enchantment/Enchantment", "net/minecraft/init/Enchantments");
        // 1.7.10 entity fields 1.12 dropped: kept per entity (or, for the model offset, not kept).
        String ent = "net/minecraft/entity/";
        String store = SHIMS + "EntityShims107.";
        String e = "(Lnet/minecraft/entity/Entity;";
        STATIC_ACCESSORS.put(ent + "Entity.field_70129_M:F", SHIMS + "EntityShims107.yOffset" + e + ")F|-");
        STATIC_ACCESSORS.put(ent + "EntityLivingBase.field_70724_aR:I", store + "extraInt" + e + ")I|" + store + "setExtraInt" + e + "I)V");
        STATIC_ACCESSORS.put(ent + "Entity.field_70174_ab:I", store + "extraInt2" + e + ")I|" + store + "setExtraInt2" + e + "I)V");
        STATIC_ACCESSORS.put(ent + "EntityCreature.field_70789_a:Lnet/minecraft/entity/Entity;", store + "target" + e + ")Lnet/minecraft/entity/Entity;|" + store + "setTarget" + e + "Lnet/minecraft/entity/Entity;)V");
        STATIC_ACCESSORS.put(ent + "projectile/EntityArrow.field_70251_a:I", store + "canBePickedUp(Lnet/minecraft/entity/projectile/EntityArrow;)I|" + store
                + "setCanBePickedUp(Lnet/minecraft/entity/projectile/EntityArrow;I)V");
        // 1.7.10's hasNoSky; 1.12 reuses the id for "nether" and keeps the opposite, hasSkyLight.
        STATIC_ACCESSORS.put("net/minecraft/world/WorldProvider.field_76576_e:Z", SHIMS + "WorldShims107.noSky(Lnet/minecraft/world/WorldProvider;)Z|" + SHIMS
                + "WorldShims107.setNoSky(Lnet/minecraft/world/WorldProvider;Z)V");
        // 1.7.10's handleLavaMovement (in lava); 1.12 reuses the id for EntityLiving.isNotColliding.
        method("net/minecraft/entity/Entity", "func_70058_J", "()Z", "EntityShims107", "inLava", "(Lnet/minecraft/entity/Entity;)Z");
        // 1.7.10's moveForward; 1.12 reuses the id for moveVertical (always 0 for a walking player: the traveller's boots never sped up).
        FIELD_RENAMES.put("net/minecraft/entity/EntityLivingBase.field_70701_bs", "net/minecraft/entity/EntityLivingBase.field_191988_bg");
        STATIC_ACCESSORS.put("net/minecraft/world/WorldProvider.field_76574_g:I", SHIMS + "WorldShims107.dimensionId(Lnet/minecraft/world/WorldProvider;)I|" + SHIMS
                + "WorldShims107.setDimensionId(Lnet/minecraft/world/WorldProvider;I)V");
        String items = SHIMS + "ItemShims107.";
        String entities = SHIMS + "EntityShims107.";
        String worlds = SHIMS + "WorldShims107.";
        FIELDS.put("net/minecraft/enchantment/Enchantment.field_77352_x:I", items + "enchantmentId(Lnet/minecraft/enchantment/Enchantment;)I");
        FIELDS.put("net/minecraft/item/ItemArmor.field_77881_a:I", items + "armorType(Lnet/minecraft/item/ItemArmor;)I");
        FIELDS.put("net/minecraft/entity/passive/EntitySheep.field_70898_d:[[F", entities + "fleeceColors()[[F");
        FIELDS.put("net/minecraft/entity/monster/EntitySpider$GroupData.field_111105_a:I", entities + "spiderEffect(Lnet/minecraft/entity/monster/EntitySpider$GroupData;)I");
        FIELDS.put("net/minecraft/entity/ai/EntityAITasks.field_75782_a:Ljava/util/List;", entities + "taskEntries(Lnet/minecraft/entity/ai/EntityAITasks;)Ljava/util/List;");
        FIELDS.put("net/minecraftforge/event/entity/player/PlayerUseItemEvent$Finish.entityPlayer:Lnet/minecraft/entity/player/EntityPlayer;",
                entities + "usePlayer(Lnet/minecraftforge/event/entity/living/LivingEntityUseItemEvent;)Lnet/minecraft/entity/player/EntityPlayer;");
        FIELDS.put("net/minecraft/entity/EntityList.field_75625_b:Ljava/util/Map;", worlds + "stringToClassMapping()Ljava/util/Map;");
        ACCESSORS.put("net/minecraftforge/event/entity/living/LivingHurtEvent.ammount", "getAmount,setAmount");
        FIELD_RENAMES.put("net/minecraft/world/EnumSkyBlock.Block", "net/minecraft/world/EnumSkyBlock.BLOCK");
        FIELD_RENAMES.put("net/minecraft/world/EnumSkyBlock.Sky", "net/minecraft/world/EnumSkyBlock.SKY");
        String portal = "net/minecraft/world/Teleporter$PortalPosition.";
        FIELDS.put(portal + "field_71574_a:I", worlds + "blockX(Lnet/minecraft/util/math/Vec3i;)I");
        FIELDS.put(portal + "field_71572_b:I", worlds + "blockY(Lnet/minecraft/util/math/Vec3i;)I");
        FIELDS.put(portal + "field_71573_c:I", worlds + "blockZ(Lnet/minecraft/util/math/Vec3i;)I");
        CONSTRUCTORS.put(portal + "<init>(Lnet/minecraft/world/Teleporter;IIIJ)V", worlds + "portalPosition(Lnet/minecraft/world/Teleporter;IIIJ)Lnet/minecraft/world/Teleporter$PortalPosition;");
        CONSTRUCTORS.put("net/minecraft/potion/PotionEffect.<init>(II)V", items + "effect(II)Lnet/minecraft/potion/PotionEffect;");
        CONSTRUCTORS.put("net/minecraft/potion/PotionEffect.<init>(III)V", items + "effect(III)Lnet/minecraft/potion/PotionEffect;");
        CONSTRUCTORS.put("net/minecraft/entity/ai/EntityAINearestAttackableTarget.<init>(Lnet/minecraft/entity/EntityCreature;Ljava/lang/Class;IZ)V",
                entities + "nearestTarget(Lnet/minecraft/entity/EntityCreature;Ljava/lang/Class;IZ)Lnet/minecraft/entity/ai/EntityAINearestAttackableTarget;");
        CONSTRUCTORS.put("net/minecraft/entity/projectile/EntityArrow.<init>(Lnet/minecraft/world/World;Lnet/minecraft/entity/EntityLivingBase;F)V",
                entities + "arrow(Lnet/minecraft/world/World;Lnet/minecraft/entity/EntityLivingBase;F)Lnet/minecraft/entity/projectile/EntityArrow;");
        CONSTRUCTORS.put("net/minecraft/entity/projectile/EntityArrow.<init>(Lnet/minecraft/world/World;Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/entity/EntityLivingBase;FF)V",
                entities + "arrow(Lnet/minecraft/world/World;Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/entity/EntityLivingBase;FF)Lnet/minecraft/entity/projectile/EntityArrow;");
        String events = "net/minecraftforge/event/entity/player/";
        CONSTRUCTORS.put(events + "ArrowLooseEvent.<init>(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/item/ItemStack;I)V",
                entities + "arrowLoose(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/item/ItemStack;I)Lnet/minecraftforge/event/entity/player/ArrowLooseEvent;");
        CONSTRUCTORS.put(events + "ArrowNockEvent.<init>(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/item/ItemStack;)V",
                entities + "arrowNock(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/item/ItemStack;)Lnet/minecraftforge/event/entity/player/ArrowNockEvent;");
        CONSTRUCTORS.put(events + "BonemealEvent.<init>(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/world/World;Lnet/minecraft/block/Block;III)V",
                entities + "bonemeal(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/world/World;Lnet/minecraft/block/Block;III)Lnet/minecraftforge/event/entity/player/BonemealEvent;");
        CONSTRUCTORS.put(events + "PlayerDestroyItemEvent.<init>(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/item/ItemStack;)V",
                entities + "destroyItem(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/item/ItemStack;)Lnet/minecraftforge/event/entity/player/PlayerDestroyItemEvent;");
        CONSTRUCTORS.put("net/minecraftforge/event/terraingen/PopulateChunkEvent$Post.<init>(Lnet/minecraft/world/chunk/IChunkProvider;Lnet/minecraft/world/World;Ljava/util/Random;IIZ)V",
                worlds + "populatePost(Lnet/minecraft/world/chunk/IChunkProvider;Lnet/minecraft/world/World;Ljava/util/Random;IIZ)Lnet/minecraftforge/event/terraingen/PopulateChunkEvent$Post;");
        CONSTRUCTORS.put("net/minecraft/network/play/server/S25PacketBlockBreakAnim.<init>(IIIII)V", entities + "breakAnim(IIIII)Lnet/minecraft/network/play/server/SPacketBlockBreakAnim;");
        CONSTRUCTORS.put("net/minecraft/world/biome/WorldChunkManagerHell.<init>(Lnet/minecraft/world/biome/BiomeGenBase;F)V",
                worlds + "singleBiome(Lnet/minecraft/world/biome/Biome;F)Lnet/minecraft/world/biome/BiomeProviderSingle;");
        CONSTRUCTORS.put("net/minecraft/item/crafting/ShapedRecipes.<init>(II[Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)V",
                items + "shapedRecipes(II[Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)Lnet/minecraft/item/crafting/ShapedRecipes;");
        method("net/minecraft/item/crafting/CraftingManager", "func_92103_a", "(" + stack + "[Ljava/lang/Object;)Lnet/minecraft/item/crafting/ShapedRecipes;", "ItemShims107", "addShapedRecipes",
                "(Lnet/minecraft/item/crafting/CraftingManager;" + stack + "[Ljava/lang/Object;)Lnet/minecraft/item/crafting/ShapedRecipes;");
        method("net/minecraft/potion/PotionHelper", "func_77917_b", "(IZ)Ljava/util/List;", "ItemShims107", "noEffects", "(IZ)Ljava/util/List;");
        method("net/minecraft/item/ItemPotion", "func_77834_f", "(I)Ljava/util/List;", "ItemShims107", "potionEffects", "(Lnet/minecraft/item/ItemPotion;I)Ljava/util/List;");
        method("net/minecraft/entity/EntityList", "func_75620_a", "(Ljava/lang/String;Lnet/minecraft/world/World;)Lnet/minecraft/entity/Entity;", "WorldShims107", "createEntityByName",
                "(Ljava/lang/String;Lnet/minecraft/world/World;)Lnet/minecraft/entity/Entity;");
        method("net/minecraftforge/common/ForgeHooks", "onBlockBreakEvent", "(Lnet/minecraft/world/World;Lnet/minecraft/world/WorldSettings$GameType;Lnet/minecraft/entity/player/EntityPlayerMP;III)Lnet/minecraftforge/event/world/BlockEvent$BreakEvent;",
                "WorldShims107", "blockBreakEvent", "(Lnet/minecraft/world/World;Lnet/minecraft/world/GameType;Lnet/minecraft/entity/player/EntityPlayerMP;III)Lnet/minecraftforge/event/world/BlockEvent$BreakEvent;");
        method("net/minecraftforge/event/ForgeEventFactory", "fireBlockHarvesting", "(Ljava/util/ArrayList;Lnet/minecraft/world/World;Lnet/minecraft/block/Block;IIIIIFZLnet/minecraft/entity/player/EntityPlayer;)F",
                "WorldShims107", "blockHarvesting", "(Ljava/util/ArrayList;Lnet/minecraft/world/World;Lnet/minecraft/block/Block;IIIIIFZLnet/minecraft/entity/player/EntityPlayer;)F");
        STATIC_HOLDERS.put("net/minecraft/potion/Potion", "net/minecraft/init/MobEffects");
        ADAPTED.put("net/minecraft/potion/Potion", "com/michaelsebero/portium/mods107/adapter/Potion107");
        ADAPTED.put("net/minecraft/potion/PotionEffect", "com/michaelsebero/portium/mods107/adapter/PotionEffect107");
        ADAPTED.put("net/minecraftforge/fluids/Fluid", "com/michaelsebero/portium/mods107/adapter/Fluid107");
        ADAPTED.put("net/minecraftforge/oredict/ShapedOreRecipe", "com/michaelsebero/portium/mods107/api/ShapedOreRecipe107");
        ADAPTED.put("net/minecraft/item/crafting/ShapelessRecipes", "com/michaelsebero/portium/mods107/api/ShapelessRecipes107");
        FIELDS.put("net/minecraft/potion/Potion.field_76425_a:[Lnet/minecraft/potion/Potion;", SHIMS + "PotionShims107.potionTypes()[Lnet/minecraft/potion/Potion;");
        ACCESSORS.put("net/minecraftforge/common/config/Property.comment", "getComment,setComment");
        // Fluid blocks keep their own states (the level), so they take the adapter without the metadata property ("-state").
        // A 1.7.10 rotated pillar (a log) keeps its metadata state: its type and axis bits together, which 1.12's axis property can't hold.
        TRAITS.put("net/minecraft/block/BlockRotatedPillar", new String[]{"com/michaelsebero/portium/mods107/adapter/Block107Legacy", "com/michaelsebero/portium/mods107/adapter/Block107",
                "com/michaelsebero/portium/mods107/adapter/PillarExtras107"});
        // 1.12 classes that set their own state in their constructor (a torch's facing, a chest's...): they keep it.
        // Leaves and rails: abstract in 1.12 in what a 1.7.10 mod's own don't say (their wood, their shape property).
        TRAITS.put("net/minecraft/block/BlockLeaves", new String[]{"com/michaelsebero/portium/mods107/adapter/Block107Legacy", "com/michaelsebero/portium/mods107/adapter/Block107", "-state",
                "com/michaelsebero/portium/mods107/adapter/LeavesExtras107"});
        TRAITS.put("net/minecraft/block/BlockRailBase", new String[]{"com/michaelsebero/portium/mods107/adapter/Block107Legacy", "com/michaelsebero/portium/mods107/adapter/Block107", "-state",
                "com/michaelsebero/portium/mods107/adapter/RailExtras107"});
        for (String stateful : new String[]{"net/minecraft/block/BlockStairs",
                "net/minecraft/block/BlockPane", "net/minecraft/block/BlockFence", "net/minecraft/block/BlockDoor",
                "net/minecraft/block/BlockTorch", "net/minecraft/block/BlockVine", "net/minecraft/block/BlockTrapDoor",
                "net/minecraft/block/BlockPressurePlate", "net/minecraft/block/BlockFenceGate", "net/minecraft/block/BlockChest"}) {
            TRAITS.put(stateful, new String[]{"com/michaelsebero/portium/mods107/adapter/Block107Legacy", "com/michaelsebero/portium/mods107/adapter/Block107", "-state"});
        }
        // A flower keeps its own kind state (1.12 asks its colour while constructing it), with one kind (FlowerExtras107).
        TRAITS.put("net/minecraft/block/BlockFlower", new String[]{"com/michaelsebero/portium/mods107/adapter/Block107Legacy", "com/michaelsebero/portium/mods107/adapter/Block107", "-state",
                "com/michaelsebero/portium/mods107/adapter/FlowerExtras107"});
        TRAITS.put("net/minecraft/block/BlockSlab", new String[]{"com/michaelsebero/portium/mods107/adapter/Block107Legacy", "com/michaelsebero/portium/mods107/adapter/Block107", "-state",
                "com/michaelsebero/portium/mods107/adapter/SlabExtras107"});
        TRAITS.put("net/minecraftforge/fluids/BlockFluidBase", new String[]{"com/michaelsebero/portium/mods107/adapter/Block107Legacy", "com/michaelsebero/portium/mods107/adapter/Block107", "-state",
                "com/michaelsebero/portium/mods107/adapter/FluidExtras107"});
        ADAPTED.put("net/minecraft/world/gen/feature/WorldGenerator", "com/michaelsebero/portium/mods107/adapter/WorldGen107");
        TRAITS.put("net/minecraft/world/gen/feature/WorldGenerator", new String[]{"com/michaelsebero/portium/mods107/adapter/WorldGen107"});
        String gen = "net/minecraft/world/gen/feature/";
        CONSTRUCTORS.put(gen + "WorldGenMinable.<init>(Lnet/minecraft/block/Block;IILnet/minecraft/block/Block;)V",
                SHIMS + "WorldShims107.minable(Lnet/minecraft/block/Block;IILnet/minecraft/block/Block;)Lnet/minecraft/world/gen/feature/WorldGenMinable;");
        CONSTRUCTORS.put(gen + "WorldGenMinable.<init>(Lnet/minecraft/block/Block;I)V", SHIMS + "WorldShims107.minable(Lnet/minecraft/block/Block;I)Lnet/minecraft/world/gen/feature/WorldGenMinable;");
        CONSTRUCTORS.put(gen + "WorldGenTallGrass.<init>(Lnet/minecraft/block/Block;I)V", SHIMS + "WorldShims107.tallGrass(Lnet/minecraft/block/Block;I)Lnet/minecraft/world/gen/feature/WorldGenTallGrass;");
        // Entities: the adapter's templates for each level a mod's entity stands on (the first that matches).
        ADAPTED.put("net/minecraft/world/WorldSavedData", "com/michaelsebero/portium/mods107/adapter/WorldSavedData107");
        ADAPTED.put("net/minecraft/world/WorldProvider", "com/michaelsebero/portium/mods107/adapter/WorldProvider107");
        ADAPTED.put("net/minecraft/dispenser/BehaviorProjectileDispense", "com/michaelsebero/portium/mods107/adapter/BehaviorProjectileDispense107");
        ADAPTED.put("net/minecraft/world/Teleporter", "com/michaelsebero/portium/mods107/adapter/Teleporter107");
        ADAPTED.put("net/minecraft/client/renderer/tileentity/TileEntitySpecialRenderer", "com/michaelsebero/portium/mods107/adapter/TileEntitySpecialRenderer107");
        STATIC_ACCESSORS.put("net/minecraft/tileentity/TileEntityFurnace.field_145961_j:I", SHIMS + "WorldShims107.furnaceCookTime(Lnet/minecraft/tileentity/TileEntityFurnace;)I|"
                + SHIMS + "WorldShims107.setFurnaceCookTime(Lnet/minecraft/tileentity/TileEntityFurnace;I)V");
        STATIC_ACCESSORS.put("net/minecraft/tileentity/TileEntityFurnace.field_145956_a:I", SHIMS + "WorldShims107.furnaceBurnTime(Lnet/minecraft/tileentity/TileEntityFurnace;)I|"
                + SHIMS + "WorldShims107.setFurnaceBurnTime(Lnet/minecraft/tileentity/TileEntityFurnace;I)V");
        method("net/minecraft/world/World", "func_147462_b", "(DDD)F", "WorldShims107", "tension", "(Lnet/minecraft/world/World;DDD)F");
        ADAPTED.put("net/minecraft/inventory/Container", "com/michaelsebero/portium/mods107/adapter/Container107");
        ADAPTED.put("net/minecraft/inventory/SlotCrafting", "com/michaelsebero/portium/mods107/adapter/SlotCrafting107");
        ADAPTED.put("net/minecraft/util/MovingObjectPosition", "com/michaelsebero/portium/mods107/adapter/RayTraceResult107");
        ADAPTED.put("net/minecraft/command/CommandBase", "com/michaelsebero/portium/mods107/adapter/CommandBase107");
        ADAPTED.put("net/minecraftforge/oredict/ShapelessOreRecipe", "com/michaelsebero/portium/mods107/adapter/ShapelessOreRecipe107");
        GUARDED.put("func_82846_b(Lnet/minecraft/entity/player/EntityPlayer;I)Lnet/minecraft/item/ItemStack;", "portium$transferStackInSlot");
        TRAITS.put("net/minecraft/world/gen/structure/StructureVillagePieces$Village", new String[]{"com/michaelsebero/portium/mods107/adapter/StructureComponent107", "com/michaelsebero/portium/mods107/adapter/StructureVillage107"});
        TRAITS.put("net/minecraft/world/gen/structure/StructureComponent", new String[]{"com/michaelsebero/portium/mods107/adapter/StructureComponent107"});
        STATIC_ACCESSORS.put("net/minecraft/world/gen/structure/StructureComponent.field_74885_f:I", SHIMS + "WorldShims107.coordBaseMode(Lnet/minecraft/world/gen/structure/StructureComponent;)I|-");
        TRAITS.put("net/minecraft/entity/EntityCreature", new String[]{"com/michaelsebero/portium/mods107/adapter/Entity107", "com/michaelsebero/portium/mods107/adapter/EntityLiving107", "com/michaelsebero/portium/mods107/adapter/EntityCreature107"});
        TRAITS.put("net/minecraft/entity/player/EntityPlayer", new String[]{"com/michaelsebero/portium/mods107/adapter/Entity107", "com/michaelsebero/portium/mods107/adapter/EntityPlayer107"});
        TRAITS.put("net/minecraft/entity/EntityLiving", new String[]{"com/michaelsebero/portium/mods107/adapter/Entity107", "com/michaelsebero/portium/mods107/adapter/EntityLiving107"});
        TRAITS.put("net/minecraft/entity/EntityLivingBase", new String[]{"com/michaelsebero/portium/mods107/adapter/Entity107", "com/michaelsebero/portium/mods107/adapter/EntityLivingBase107"});
        TRAITS.put("net/minecraft/entity/projectile/EntityThrowable", new String[]{"com/michaelsebero/portium/mods107/adapter/Entity107", "com/michaelsebero/portium/mods107/adapter/EntityThrowable107"});
        TRAITS.put("net/minecraft/entity/projectile/EntityArrow", new String[]{"com/michaelsebero/portium/mods107/adapter/Entity107", "com/michaelsebero/portium/mods107/adapter/EntityArrow107"});
        TRAITS.put("net/minecraft/entity/Entity", new String[]{"com/michaelsebero/portium/mods107/adapter/Entity107"});
        TRAITS.put("net/minecraft/item/ItemBlock", new String[]{"com/michaelsebero/portium/mods107/adapter/Item107", "com/michaelsebero/portium/mods107/adapter/ItemBlockExtras107"});
        TRAITS.put("net/minecraft/item/Item", new String[]{"com/michaelsebero/portium/mods107/adapter/Item107"});
        ADAPTED.put("net/minecraft/item/Item", "com/michaelsebero/portium/mods107/adapter/Item107");
        TRAITS.put("net/minecraft/block/Block", new String[]{"com/michaelsebero/portium/mods107/adapter/Block107Legacy", "com/michaelsebero/portium/mods107/adapter/Block107"});
        // A mod's block entity extending one of the game's (Ars Magica 2's on the enchanting table): the adapter copied on top.
        TRAITS.put("net/minecraft/tileentity/TileEntity", new String[]{"com/michaelsebero/portium/mods107/adapter/TileEntity107"});
        ADAPTED.put("net/minecraft/block/Block", "com/michaelsebero/portium/mods107/adapter/Block107");
        ADAPTED.put("net/minecraft/block/BlockContainer", "com/michaelsebero/portium/mods107/adapter/BlockContainer107");
        RedirectsGenerated107.register(METHODS);
        // A 1.7.10 particle was an entity, and was given where entities were taken: these take either.
        method("net/minecraft/world/World", "func_72945_a", "(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/AxisAlignedBB;)Ljava/util/List;", "WorldShims107", "collidingBoxes",
                "(Lnet/minecraft/world/World;Ljava/lang/Object;Lnet/minecraft/util/math/AxisAlignedBB;)Ljava/util/List;");
        method("net/minecraft/world/World", "func_72890_a", "(Lnet/minecraft/entity/Entity;D)Lnet/minecraft/entity/player/EntityPlayer;", "WorldShims107", "closestPlayer",
                "(Lnet/minecraft/world/World;Ljava/lang/Object;D)Lnet/minecraft/entity/player/EntityPlayer;");
        FieldMoves107.register(FIELD_RENAMES);
        FieldMoves107.register(FIELD_RENAMES);
    }

    private Redirects107() {}
}
