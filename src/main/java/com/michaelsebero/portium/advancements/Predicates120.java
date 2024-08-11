package com.michaelsebero.portium.advancements;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.michaelsebero.portium.Portium;
import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.command.arguments.selector.EntityTypes;
import com.michaelsebero.portium.compat.LegacyBiomes;
import com.michaelsebero.portium.compat.LegacyBlock;
import com.michaelsebero.portium.compat.LegacyBlockStates;
import com.michaelsebero.portium.compat.LegacyItem;
import com.michaelsebero.portium.compat.LegacyItems;
import com.michaelsebero.portium.datapack.DataPackManager;
import com.michaelsebero.portium.datapack.Tag;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 1.17-1.20's advancement predicates, read as they are (1.12's can't say most of them: a player's spyglass target,
 * a vehicle's passengers, a frog's variant, a block next to the one used). Entity, item, location, block and
 * distance predicates, and the loot conditions criteria give as lists ({@code entity_properties},
 * {@code location_check} with offsets, {@code match_tool}, {@code block_state_property}, {@code any_of},
 * {@code all_of}, {@code inverted}). Names are 1.20's and resolve as Portium's data packs resolve them. A field
 * Portium can't check fails the predicate, so a criterion is never met more easily than in 1.20.
 */
public final class Predicates120 {

    private static final Set<String> WARNED = new HashSet<>();

    /** What a list of loot conditions about a place sees: the place, its block, the tool used and the player. */
    public static final class Place {
        final World world;
        final BlockPos pos;
        @Nullable
        final IBlockState state;
        final ItemStack tool;
        @Nullable
        final EntityPlayerMP player;

        public Place(World world, BlockPos pos, @Nullable IBlockState state, ItemStack tool, @Nullable EntityPlayerMP player) {
            this.world = world;
            this.pos = pos;
            this.state = state;
            this.tool = tool;
            this.player = player;
        }
    }

    // ---- Loot conditions

    /** Every condition of a list (or the one condition) holds at a place. */
    public static boolean conditions(JsonElement list, Place place) {
        if (list.isJsonArray()) {
            for (JsonElement condition : list.getAsJsonArray()) {
                if (!condition(condition, place)) return false;
            }
            return true;
        }
        return condition(list, place);
    }

    private static boolean condition(JsonElement element, Place place) {
        if (!element.isJsonObject()) return false;
        JsonObject condition = element.getAsJsonObject();
        String type = bare(string(condition, "condition", ""));
        switch (type) {
            case "location_check": {
                BlockPos at = place.pos.add(integer(condition, "offsetX"), integer(condition, "offsetY"), integer(condition, "offsetZ"));
                return !condition.has("predicate") || location(condition.getAsJsonObject("predicate"), place.world, at.getX() + 0.5D, at.getY() + 0.5D,
                        at.getZ() + 0.5D, at);
            }
            case "match_tool":
                return !condition.has("predicate") || item(condition.getAsJsonObject("predicate"), place.tool);
            case "block_state_property": {
                IBlockState state = place.state != null ? place.state : place.world.getBlockState(place.pos);
                return blockMatches(state, condition.has("block") ? condition.get("block").getAsString() : null,
                        condition.has("properties") ? condition.getAsJsonObject("properties") : null);
            }
            case "entity_properties":
                return place.player != null && condition.has("predicate") && entity(condition.getAsJsonObject("predicate"), place.player, place.player);
            case "any_of":
            case "alternative": {
                for (JsonElement term : array(condition, "terms")) {
                    if (condition(term, place)) return true;
                }
                return false;
            }
            case "all_of": {
                for (JsonElement term : array(condition, "terms")) {
                    if (!condition(term, place)) return false;
                }
                return true;
            }
            case "inverted":
                return condition.has("term") && !condition(condition.get("term"), place);
            default:
                return unsupported("loot condition " + type);
        }
    }

    // ---- Entities

    /**
     * An entity field of a criterion: a predicate, or 1.20's list of loot conditions on the entity
     * ({@code entity_properties} with {@code "entity": "this"}, and their any_of, all_of, inverted).
     */
    public static boolean entityField(JsonElement field, EntityPlayerMP player, @Nullable Entity entity) {
        if (field.isJsonObject()) {
            JsonObject object = field.getAsJsonObject();
            if (!object.has("condition")) return entity(object, player, entity);
        }
        if (field.isJsonArray()) {
            for (JsonElement condition : field.getAsJsonArray()) {
                if (!entityCondition(condition, player, entity)) return false;
            }
            return true;
        }
        return entityCondition(field, player, entity);
    }

    private static boolean entityCondition(JsonElement element, EntityPlayerMP player, @Nullable Entity entity) {
        if (!element.isJsonObject()) return false;
        JsonObject condition = element.getAsJsonObject();
        String type = bare(string(condition, "condition", ""));
        switch (type) {
            case "entity_properties":
                if (!"this".equals(string(condition, "entity", "this"))) return unsupported("entity_properties of " + condition.get("entity"));
                return !condition.has("predicate") || entity(condition.getAsJsonObject("predicate"), player, entity);
            case "any_of":
            case "alternative": {
                for (JsonElement term : array(condition, "terms")) {
                    if (entityCondition(term, player, entity)) return true;
                }
                return false;
            }
            case "all_of": {
                for (JsonElement term : array(condition, "terms")) {
                    if (!entityCondition(term, player, entity)) return false;
                }
                return true;
            }
            case "inverted":
                return condition.has("term") && !entityCondition(condition.get("term"), player, entity);
            default:
                return unsupported("entity condition " + type);
        }
    }

    /** 1.20's EntityPredicate.matches, {@code player} being whom distances are measured from. */
    public static boolean entity(JsonObject predicate, EntityPlayerMP player, @Nullable Entity entity) {
        if (predicate.size() == 0) return true;
        if (entity == null) return false;
        for (Map.Entry<String, JsonElement> entry : predicate.entrySet()) {
            JsonElement value = entry.getValue();
            switch (entry.getKey()) {
                case "type":
                    if (!type(entity, value.getAsString())) return false;
                    break;
                case "distance":
                    if (!distance(value.getAsJsonObject(), player.posX, player.posY, player.posZ, entity.posX, entity.posY, entity.posZ)) return false;
                    break;
                case "location":
                    if (!location(value.getAsJsonObject(), entity.world, entity.posX, entity.posY, entity.posZ, new BlockPos(entity))) return false;
                    break;
                case "stepping_on": {
                    // Entity.getOnPos: the block 0.2 under its feet.
                    BlockPos on = new BlockPos(entity.posX, entity.posY - 0.2D, entity.posZ);
                    if (!location(value.getAsJsonObject(), entity.world, on.getX() + 0.5D, on.getY() + 0.5D, on.getZ() + 0.5D, on)) return false;
                    break;
                }
                case "effects":
                    if (!effects(value.getAsJsonObject(), entity)) return false;
                    break;
                case "nbt":
                    if (!nbt(value.getAsString(), entity)) return false;
                    break;
                case "flags":
                    if (!flags(value.getAsJsonObject(), entity)) return false;
                    break;
                case "equipment":
                    if (!equipment(value.getAsJsonObject(), entity)) return false;
                    break;
                case "type_specific":
                    if (!typeSpecific(value.getAsJsonObject(), player, entity)) return false;
                    break;
                case "vehicle":
                    if (!entity(value.getAsJsonObject(), player, entity.getRidingEntity())) return false;
                    break;
                case "passenger": {
                    boolean any = false;
                    for (Entity passenger : entity.getPassengers()) any |= entity(value.getAsJsonObject(), player, passenger);
                    if (!any) return false;
                    break;
                }
                case "targeted_entity":
                    if (!(entity instanceof EntityLiving) || !entity(value.getAsJsonObject(), player, ((EntityLiving) entity).getAttackTarget())) return false;
                    break;
                case "team":
                    if (entity.getTeam() == null || !entity.getTeam().getName().equals(value.getAsString())) return false;
                    break;
                default:
                    return unsupported("entity predicate field " + entry.getKey());
            }
        }
        return true;
    }

    /** Whether an entity is of a 1.20 type ("minecraft:boat") or in an entity type tag ("#minecraft:raiders"). */
    public static boolean type(Entity entity, String type) {
        if (type.startsWith("#")) {
            DataPackManager packs = DataPackManager.get();
            Tag<ResourceLocation> tag = packs == null ? null : packs.getTags().getEntityTypes().get(new ResourceLocation(type.substring(1)));
            return tag != null && tag.anyMatch(id -> type(entity, id.toString()));
        }
        ResourceLocation wanted = new ResourceLocation(type);
        // 1.20's boats of every wood are minecraft:boat or minecraft:chest_boat; Portium's are subclasses of 1.12's boat.
        boolean chest = entity instanceof com.michaelsebero.portium.entity.vehicle.EntityChestBoat120;
        if (wanted.toString().equals("minecraft:boat")) return entity instanceof EntityBoat && !chest;
        if (wanted.toString().equals("minecraft:chest_boat")) return chest;
        if (entity instanceof EntityPlayer) return wanted.toString().equals("minecraft:player");
        ResourceLocation key = EntityList.getKey(entity);
        if (key == null) return false;
        ResourceLocation legacy = EntityTypes.toLegacy(wanted);
        return key.equals(legacy) || EntityTypes.toModern(key).equals(wanted);
    }

    private static boolean flags(JsonObject flags, Entity entity) {
        for (Map.Entry<String, JsonElement> flag : flags.entrySet()) {
            boolean wanted = flag.getValue().getAsBoolean();
            boolean actual;
            switch (flag.getKey()) {
                case "is_on_fire": actual = entity.isBurning(); break;
                case "is_sneaking": actual = entity.isSneaking(); break;
                case "is_sprinting": actual = entity.isSprinting(); break;
                case "is_swimming": actual = entity.isInWater() && entity.isSprinting(); break;
                case "is_baby": actual = entity instanceof EntityLivingBase && ((EntityLivingBase) entity).isChild(); break;
                default: return unsupported("entity flag " + flag.getKey());
            }
            if (actual != wanted) return false;
        }
        return true;
    }

    private static boolean equipment(JsonObject equipment, Entity entity) {
        if (!(entity instanceof EntityLivingBase)) return false;
        for (Map.Entry<String, JsonElement> slot : equipment.entrySet()) {
            EntityEquipmentSlot which;
            try {
                which = EntityEquipmentSlot.fromString(slot.getKey());
            } catch (IllegalArgumentException e) {
                return unsupported("equipment slot " + slot.getKey());
            }
            if (!item(slot.getValue().getAsJsonObject(), ((EntityLivingBase) entity).getItemStackFromSlot(which))) return false;
        }
        return true;
    }

    private static boolean effects(JsonObject effects, Entity entity) {
        if (!(entity instanceof EntityLivingBase)) return false;
        for (Map.Entry<String, JsonElement> effect : effects.entrySet()) {
            Potion potion = Potion.getPotionFromResourceLocation(effect.getKey());
            if (potion == null) potion = Potion.getPotionFromResourceLocation(Tags.MOD_ID + ":" + new ResourceLocation(effect.getKey()).getPath());
            net.minecraft.potion.PotionEffect active = potion == null ? null : ((EntityLivingBase) entity).getActivePotionEffect(potion);
            if (active == null) return false;
            JsonObject wanted = effect.getValue().getAsJsonObject();
            if (wanted.has("amplifier") && !bounds(wanted.get("amplifier"), active.getAmplifier())) return false;
            if (wanted.has("duration") && !bounds(wanted.get("duration"), active.getDuration())) return false;
            if (wanted.has("ambient") && wanted.get("ambient").getAsBoolean() != active.getIsAmbient()) return false;
            if (wanted.has("visible") && wanted.get("visible").getAsBoolean() != active.doesShowParticles()) return false;
        }
        return true;
    }

    private static boolean nbt(String snbt, Entity entity) {
        try {
            NBTTagCompound wanted = JsonToNBT.getTagFromJson(snbt);
            NBTTagCompound actual = entity.writeToNBT(new NBTTagCompound());
            if (entity instanceof EntityPlayer) {
                ItemStack held = ((EntityPlayer) entity).inventory.getCurrentItem();
                if (!held.isEmpty()) actual.setTag("SelectedItem", held.writeToNBT(new NBTTagCompound()));
            }
            return NBTUtil.areNBTEquals(wanted, actual, true);
        } catch (NBTException e) {
            return false;
        }
    }

    private static boolean typeSpecific(JsonObject predicate, EntityPlayerMP player, Entity entity) {
        String type = bare(string(predicate, "type", ""));
        switch (type) {
            case "player": {
                if (!(entity instanceof EntityPlayerMP)) return false;
                EntityPlayerMP subject = (EntityPlayerMP) entity;
                for (Map.Entry<String, JsonElement> entry : predicate.entrySet()) {
                    switch (entry.getKey()) {
                        case "type":
                            break;
                        case "looking_at":
                            if (!entity(entry.getValue().getAsJsonObject(), player, lookedAt(subject))) return false;
                            break;
                        case "level":
                            if (!bounds(entry.getValue(), subject.experienceLevel)) return false;
                            break;
                        case "gamemode":
                            if (!subject.interactionManager.getGameType().getName().equals(entry.getValue().getAsString())) return false;
                            break;
                        default:
                            return unsupported("player predicate field " + entry.getKey());
                    }
                }
                return true;
            }
            case "frog":
                return entity instanceof com.michaelsebero.portium.entity.passive.EntityFrog && (!predicate.has("variant")
                        || ("minecraft:" + ((com.michaelsebero.portium.entity.passive.EntityFrog) entity).getVariant().name)
                        .equals(new ResourceLocation(predicate.get("variant").getAsString()).toString()));
            case "lightning": {
                if (!(entity instanceof net.minecraft.entity.effect.EntityLightningBolt)) return false;
                if (predicate.has("blocks_set_on_fire") && !bounds(predicate.get("blocks_set_on_fire"),
                        ((ILightning120) entity).portium$getBlocksSetOnFire())) return false;
                if (predicate.has("entity_struck")) {
                    boolean any = false;
                    for (Entity struck : ((ILightning120) entity).portium$getHitEntities()) any |= entity(predicate.getAsJsonObject("entity_struck"), player, struck);
                    if (!any) return false;
                }
                return true;
            }
            default:
                return unsupported("type_specific " + type);
        }
    }

    /** 1.20's PlayerPredicate.looking_at: the entity 100 blocks along the player's view, if they can see it. */
    @Nullable
    public static Entity lookedAt(EntityPlayer player) {
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d end = eye.add(player.getLook(1.0F).scale(100.0D));
        AxisAlignedBB area = new AxisAlignedBB(eye.x, eye.y, eye.z, end.x, end.y, end.z).grow(1.0D);
        Entity best = null;
        double nearest = Double.MAX_VALUE;
        for (Entity candidate : player.world.getEntitiesInAABBexcluding(player, area, e -> e != null && !(e instanceof EntityPlayer && ((EntityPlayer) e).isSpectator()))) {
            AxisAlignedBB box = candidate.getEntityBoundingBox().grow(candidate.getCollisionBorderSize());
            RayTraceResult hit = box.calculateIntercept(eye, end);
            double distance = box.contains(eye) ? 0.0D : hit == null ? Double.MAX_VALUE : eye.squareDistanceTo(hit.hitVec);
            if (distance < nearest) {
                nearest = distance;
                best = candidate;
            }
        }
        return best != null && player.canEntityBeSeen(best) ? best : null;
    }

    // ---- Items

    /** 1.20's ItemPredicate: {@code items}, {@code tag}, {@code count}, {@code durability}, {@code nbt}, {@code potion}. */
    public static boolean item(JsonObject predicate, ItemStack stack) {
        if (predicate.size() == 0) return true;
        if (stack.isEmpty()) return false;
        for (Map.Entry<String, JsonElement> entry : predicate.entrySet()) {
            JsonElement value = entry.getValue();
            switch (entry.getKey()) {
                case "items": {
                    boolean any = false;
                    for (JsonElement name : value.getAsJsonArray()) {
                        LegacyItem item = LegacyItems.resolve(name.getAsString());
                        any |= item != null && item.test(stack);
                    }
                    if (!any) return false;
                    break;
                }
                case "item": {
                    LegacyItem item = LegacyItems.resolve(value.getAsString());
                    if (item == null || !item.test(stack)) return false;
                    break;
                }
                case "tag": {
                    DataPackManager packs = DataPackManager.get();
                    Tag<LegacyItem> items = packs == null ? null : packs.getTags().getItems().get(new ResourceLocation(value.getAsString()));
                    if (items == null || !items.anyMatch(item -> item.test(stack))) return false;
                    break;
                }
                case "count":
                    if (!bounds(value, stack.getCount())) return false;
                    break;
                case "durability":
                    if (!stack.isItemStackDamageable() || !bounds(value, stack.getMaxDamage() - stack.getItemDamage())) return false;
                    break;
                case "nbt":
                    try {
                        if (!stack.hasTagCompound() || !NBTUtil.areNBTEquals(JsonToNBT.getTagFromJson(value.getAsString()), stack.getTagCompound(), true)) return false;
                    } catch (NBTException e) {
                        return false;
                    }
                    break;
                default:
                    return unsupported("item predicate field " + entry.getKey());
            }
        }
        return true;
    }

    // ---- Places and blocks

    /** 1.20's LocationPredicate at a point ({@code block} the block there). */
    public static boolean location(JsonObject predicate, World world, double x, double y, double z, BlockPos block) {
        for (Map.Entry<String, JsonElement> entry : predicate.entrySet()) {
            JsonElement value = entry.getValue();
            switch (entry.getKey()) {
                case "position": {
                    JsonObject position = value.getAsJsonObject();
                    if (position.has("x") && !bounds(position.get("x"), x)) return false;
                    if (position.has("y") && !bounds(position.get("y"), y)) return false;
                    if (position.has("z") && !bounds(position.get("z"), z)) return false;
                    break;
                }
                case "biome": {
                    Biome biome = world.getBiome(block);
                    if (biome.getRegistryName() == null || !biome.getRegistryName().toString().equals(LegacyBiomes.toLegacy(value.getAsString()))) return false;
                    break;
                }
                case "dimension": {
                    String dimension = new ResourceLocation(value.getAsString()).toString();
                    int id = world.provider.getDimension();
                    boolean match = dimension.equals("minecraft:overworld") ? id == 0 : dimension.equals("minecraft:the_nether") ? id == -1
                            : dimension.equals("minecraft:the_end") ? id == 1 : dimension.equals(world.provider.getDimensionType().getName());
                    if (!match) return false;
                    break;
                }
                case "block":
                    if (!block(value.getAsJsonObject(), world.getBlockState(block))) return false;
                    break;
                case "fluid": {
                    JsonObject fluid = value.getAsJsonObject();
                    net.minecraft.block.material.Material material = world.getBlockState(block).getMaterial();
                    String name = fluid.has("fluid") ? bare(fluid.get("fluid").getAsString()) : fluid.has("tag") ? bare(fluid.get("tag").getAsString()) : "";
                    if (name.contains("water") ? material != net.minecraft.block.material.Material.WATER
                            : name.contains("lava") ? material != net.minecraft.block.material.Material.LAVA : !material.isLiquid()) return false;
                    break;
                }
                case "light":
                    if (value.getAsJsonObject().has("light") && !bounds(value.getAsJsonObject().get("light"), world.getLightFromNeighbors(block))) return false;
                    break;
                case "smokey":
                    return unsupported("location field smokey");
                default:
                    return unsupported("location field " + entry.getKey());
            }
        }
        return true;
    }

    /** 1.20's BlockPredicate: {@code blocks}, {@code tag}, {@code state}. */
    public static boolean block(JsonObject predicate, IBlockState state) {
        boolean listed = !predicate.has("blocks") && !predicate.has("tag");
        if (predicate.has("blocks")) {
            for (JsonElement name : predicate.getAsJsonArray("blocks")) listed |= blockMatches(state, name.getAsString(), null);
        }
        if (predicate.has("tag")) {
            DataPackManager packs = DataPackManager.get();
            Tag<LegacyBlock> blocks = packs == null ? null : packs.getTags().getBlocks().get(new ResourceLocation(predicate.get("tag").getAsString()));
            listed |= blocks != null && blocks.anyMatch(block -> block.test(state));
        }
        if (!listed) return false;
        if (predicate.has("state")) return blockMatches(state, null, predicate.getAsJsonObject("state"));
        return !predicate.has("nbt") || unsupported("block nbt");
    }

    /**
     * Whether a 1.12 state is a 1.20 block (any of the 1.12 blocks it became: both comparators, say) with the given
     * 1.20 properties, compared by name in 1.12's form.
     */
    private static boolean blockMatches(IBlockState state, @Nullable String name, @Nullable JsonObject properties) {
        Map<String, String> wanted = new java.util.HashMap<>();
        if (properties != null) {
            for (Map.Entry<String, JsonElement> property : properties.entrySet()) {
                if (property.getValue().isJsonPrimitive()) wanted.put(property.getKey(), property.getValue().getAsString());
            }
        }
        if (name != null) {
            LegacyBlock block = LegacyBlockStates.resolve(name);
            if (block == null) return false;
            if (!sameBlock(block, state, name)) return false;
        }
        if (wanted.isEmpty()) return true;
        // The 1.12 form of the wanted properties, from the block named or the one there.
        String source = name != null ? name : modernName(state);
        if (source == null) return false;
        IBlockState converted = LegacyBlockStates.convert(source, wanted);
        for (IProperty<?> property : converted.getPropertyKeys()) {
            if (!wanted.containsKey(property.getName())) continue;
            IProperty<?> actual = find(state, property.getName());
            if (actual == null || !valueName(state, actual).equals(valueName(converted, property))) return false;
        }
        return true;
    }

    /** Whether a state is a resolved 1.20 block; 1.12 splits a few (lit/unlit furnaces, powered comparators) into two. */
    private static boolean sameBlock(LegacyBlock block, IBlockState state, String name) {
        if (block.getBlock() == state.getBlock()) return true;
        String path = new ResourceLocation(name).getPath();
        if (path.equals("comparator")) return state.getBlock() instanceof net.minecraft.block.BlockRedstoneComparator;
        if (path.equals("repeater")) return state.getBlock() instanceof net.minecraft.block.BlockRedstoneRepeater;
        if (path.equals("redstone_lamp")) return state.getBlock() instanceof net.minecraft.block.BlockRedstoneLight;
        if (path.equals("furnace")) return state.getBlock() instanceof net.minecraft.block.BlockFurnace;
        if (path.equals("daylight_detector")) return state.getBlock() instanceof net.minecraft.block.BlockDaylightDetector;
        return false;
    }

    @Nullable
    private static String modernName(IBlockState state) {
        ResourceLocation id = state.getBlock().getRegistryName();
        if (id == null) return null;
        return Tags.MOD_ID.equals(id.getNamespace()) ? "minecraft:" + id.getPath() : id.toString();
    }

    @Nullable
    private static IProperty<?> find(IBlockState state, String name) {
        for (IProperty<?> property : state.getPropertyKeys()) {
            if (property.getName().equals(name)) return property;
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static String valueName(IBlockState state, IProperty property) {
        return property.getName(state.getValue(property));
    }

    // ---- Numbers

    /** 1.20's DistancePredicate between two points: {@code x}, {@code y}, {@code z} (absolute), {@code horizontal}, {@code absolute}. */
    public static boolean distance(JsonObject predicate, double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        double dz = z1 - z2;
        if (predicate.has("x") && !bounds(predicate.get("x"), Math.abs(dx))) return false;
        if (predicate.has("y") && !bounds(predicate.get("y"), Math.abs(dy))) return false;
        if (predicate.has("z") && !bounds(predicate.get("z"), Math.abs(dz))) return false;
        if (predicate.has("horizontal") && !bounds(predicate.get("horizontal"), Math.sqrt(dx * dx + dz * dz))) return false;
        return !predicate.has("absolute") || bounds(predicate.get("absolute"), Math.sqrt(dx * dx + dy * dy + dz * dz));
    }

    /** A number, or {@code {min, max}} (either may be left out). */
    public static boolean bounds(JsonElement bounds, double value) {
        if (bounds.isJsonPrimitive()) return value == bounds.getAsDouble();
        JsonObject range = bounds.getAsJsonObject();
        if (range.has("min") && value < range.get("min").getAsDouble()) return false;
        return !range.has("max") || value <= range.get("max").getAsDouble();
    }

    // ---- Json

    static String bare(String name) {
        return name.startsWith("minecraft:") ? name.substring("minecraft:".length()) : name;
    }

    private static String string(JsonObject json, String key, String fallback) {
        return json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsString() : fallback;
    }

    private static int integer(JsonObject json, String key) {
        return json.has(key) ? json.get(key).getAsInt() : 0;
    }

    private static Iterable<JsonElement> array(JsonObject json, String key) {
        return json.has(key) && json.get(key).isJsonArray() ? json.getAsJsonArray(key) : new JsonArray();
    }

    /** A predicate Portium can't check: never met, and logged once. */
    private static boolean unsupported(String what) {
        if (WARNED.add(what)) Portium.LOGGER.warn("1.20 advancement predicates: {} isn't supported; criteria using it can't be met", what);
        return false;
    }

    /** The entities a lightning bolt struck and the fires it lit (1.20's LightningBolt, through a mixin). */
    public interface ILightning120 {
        int portium$getBlocksSetOnFire();

        List<Entity> portium$getHitEntities();
    }

    private Predicates120() {}
}
