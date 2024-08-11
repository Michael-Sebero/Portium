package com.michaelsebero.portium.loot;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.michaelsebero.portium.compat.LegacyItem;
import com.michaelsebero.portium.compat.LegacyItems;
import com.michaelsebero.portium.datapack.DataPackManager;
import com.michaelsebero.portium.datapack.Tag;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IWorldNameable;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/**
 * The drops of a 1.13+ mod's block from its loot table ({@code data/<mod>/loot_tables/blocks/<name>.json}), as 1.16
 * works them out, for 1.12's drop calls. 1.12's loot tables have none of what block tables use (the block's state,
 * the tool and its enchantments, the block entity's data, alternatives), so the table is read and run here, in 1.16's
 * format: pools, rolls, weighted, alternative, group and sequence entries; the conditions and functions block tables
 * use. A table with anything else unknown falls back to the block's own drops ({@code null} from {@link #drops}).
 */
public final class BlockLoot116 {

    private BlockLoot116() {}

    /** What broke the block, when 1.12 doesn't pass it down to its drops: the block entity, the tool, who. */
    private static final class Harvest {
        @Nullable final TileEntity tile;
        final ItemStack tool;
        @Nullable final Entity breaker;

        Harvest(@Nullable TileEntity tile, ItemStack tool, @Nullable Entity breaker) {
            this.tile = tile;
            this.tool = tool == null ? ItemStack.EMPTY : tool;
            this.breaker = breaker;
        }
    }

    private static final ThreadLocal<Harvest> HARVEST = new ThreadLocal<>();

    /** Called around 1.12's harvest (and 1.16's static drops), which have the block entity and tool. */
    public static void begin(@Nullable TileEntity tile, ItemStack tool, @Nullable Entity breaker) {
        HARVEST.set(new Harvest(tile, tool, breaker));
    }

    public static void end() {
        HARVEST.remove();
    }

    /** What the harvest under way broke the block with: its block entity, tool, breaker (null outside one). */
    @Nullable
    public static TileEntity harvestTile() {
        Harvest harvest = HARVEST.get();
        return harvest == null ? null : harvest.tile;
    }

    public static ItemStack harvestTool() {
        Harvest harvest = HARVEST.get();
        return harvest == null ? ItemStack.EMPTY : harvest.tool;
    }

    @Nullable
    public static Entity harvestBreaker() {
        Harvest harvest = HARVEST.get();
        return harvest == null ? null : harvest.breaker;
    }

    /** Thrown for what this doesn't know, so the block's own drops are used instead. */
    private static final class Unsupported extends RuntimeException {
        Unsupported(String what) {
            super(what, null, false, false);
        }
    }

    private static final class Context {
        final World world;
        final BlockPos pos;
        final IBlockState state;
        @Nullable final TileEntity tile;
        final ItemStack tool;
        @Nullable final Entity breaker;
        final int fortune;
        final Random random;

        Context(World world, BlockPos pos, IBlockState state, @Nullable TileEntity tile, ItemStack tool, @Nullable Entity breaker, int fortune) {
            this.world = world;
            this.pos = pos;
            this.state = state;
            this.tile = tile;
            this.tool = tool;
            this.breaker = breaker;
            this.fortune = fortune;
            this.random = world.rand;
        }

        int level(String enchantment) {
            Enchantment found = Enchantment.getEnchantmentByLocation(enchantment);
            int level = found == null || this.tool.isEmpty() ? 0 : EnchantmentHelper.getEnchantmentLevel(found, this.tool);
            return found != null && "minecraft:fortune".equals(found.getRegistryName() == null ? "" : found.getRegistryName().toString()) ? Math.max(level, this.fortune) : level;
        }
    }

    // ---- Tables ----

    private static final Map<ResourceLocation, Optional<JsonObject>> TABLES = new HashMap<>();
    @Nullable private static DataPackManager tablesOf;

    @Nullable
    private static synchronized JsonObject table(ResourceLocation id) {
        DataPackManager packs = DataPackManager.get();
        if (packs == null) return null;
        if (packs != tablesOf) {
            TABLES.clear();
            tablesOf = packs;
        }
        return TABLES.computeIfAbsent(id, key -> {
            try (InputStream in = packs.open(key, "loot_tables", ".json")) {
                if (in == null) return Optional.empty();
                return Optional.of(new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
            } catch (IOException | RuntimeException e) {
                return Optional.empty();
            }
        }).orElse(null);
    }

    /**
     * The block's drops from its 1.16 loot table, or null when it has none here (or one this can't run): then the
     * block's own drops are used. {@code lootFrom} is the block whose table it shares, if any.
     */
    @Nullable
    public static List<ItemStack> drops(Block block, @Nullable Block lootFrom, IBlockState state, World world, BlockPos pos, int fortune) {
        if (world.isRemote) return null;
        ResourceLocation name = (lootFrom != null ? lootFrom : block).getRegistryName();
        if (name == null || "minecraft".equals(name.getNamespace())) return null;
        JsonObject table = table(new ResourceLocation(name.getNamespace(), "blocks/" + name.getPath()));
        if (table == null) return null;
        Harvest harvest = HARVEST.get();
        TileEntity tile = harvest != null && harvest.tile != null ? harvest.tile : world.getTileEntity(pos);
        Context context = new Context(world, pos, state, tile, harvest != null ? harvest.tool : ItemStack.EMPTY, harvest != null ? harvest.breaker : null, fortune);
        try {
            List<ItemStack> out = new ArrayList<>();
            run(table, context, out);
            return out;
        } catch (Unsupported | IllegalStateException | ClassCastException | UnsupportedOperationException e) {
            if (WARNED.add(name)) com.michaelsebero.portium.Portium.LOGGER.warn("Block {}'s loot table uses {}, which Portium can't run yet; it drops itself", name, e.getMessage());
            return null;
        }
    }

    private static final java.util.Set<ResourceLocation> WARNED = Collections.synchronizedSet(new java.util.HashSet<>());

    private static void run(JsonObject table, Context context, List<ItemStack> out) {
        List<ItemStack> made = new ArrayList<>();
        for (JsonElement pool : array(table, "pools")) pool(pool.getAsJsonObject(), context, made);
        for (ItemStack stack : made) out.add(functions(table, stack, context));
    }

    private static void pool(JsonObject pool, Context context, List<ItemStack> out) {
        if (!conditions(pool, context)) return;
        int rolls = count(pool.get("rolls"), context, 1.0F);
        List<ItemStack> made = new ArrayList<>();
        for (int roll = 0; roll < rolls; roll++) {
            List<JsonObject> choices = new ArrayList<>();
            for (JsonElement entry : array(pool, "entries")) expand(entry.getAsJsonObject(), context, choices);
            if (choices.isEmpty()) continue;
            JsonObject chosen = choices.get(0);
            if (choices.size() > 1) {
                int total = 0;
                for (JsonObject choice : choices) total += weight(choice);
                int pick = context.random.nextInt(Math.max(total, 1));
                for (JsonObject choice : choices) {
                    pick -= weight(choice);
                    if (pick < 0) {
                        chosen = choice;
                        break;
                    }
                }
            }
            generate(chosen, context, made);
        }
        for (ItemStack stack : made) out.add(functions(pool, stack, context));
    }

    private static int weight(JsonObject entry) {
        return entry.has("weight") ? entry.get("weight").getAsInt() : 1;
    }

    /** An entry's choices among the pool's: itself, or what a composite entry (alternatives, group, sequence) gives. */
    private static boolean expand(JsonObject entry, Context context, List<JsonObject> into) {
        if (!conditions(entry, context)) return false;
        String type = bare(entry.has("type") ? entry.get("type").getAsString() : "item");
        switch (type) {
            case "alternatives":
                for (JsonElement child : array(entry, "children")) {
                    if (expand(child.getAsJsonObject(), context, into)) return true;
                }
                return false;
            case "group":
                for (JsonElement child : array(entry, "children")) expand(child.getAsJsonObject(), context, into);
                return true;
            case "sequence":
                for (JsonElement child : array(entry, "children")) {
                    if (!expand(child.getAsJsonObject(), context, into)) return true;
                }
                return true;
            case "item":
            case "tag":
            case "empty":
            case "loot_table":
                into.add(entry);
                return true;
            case "dynamic":
                // 1.16's dynamic drops (a shulker box's contents) come from blocks 1.12 makes its own way.
                return true;
            default:
                throw new Unsupported("entry type " + type);
        }
    }

    private static void generate(JsonObject entry, Context context, List<ItemStack> out) {
        String type = bare(entry.has("type") ? entry.get("type").getAsString() : "item");
        List<ItemStack> made = new ArrayList<>();
        switch (type) {
            case "item": {
                ItemStack stack = stack(entry.get("name").getAsString());
                if (!stack.isEmpty()) made.add(stack);
                break;
            }
            case "tag": {
                Tag<LegacyItem> tag = itemTag(entry.get("name").getAsString());
                if (tag != null && !tag.getValues().isEmpty()) {
                    if (entry.has("expand") && entry.get("expand").getAsBoolean()) {
                        made.add(tag.getValues().get(context.random.nextInt(tag.getValues().size())).createStack(1));
                    } else {
                        for (LegacyItem item : tag.getValues()) made.add(item.createStack(1));
                    }
                }
                break;
            }
            case "loot_table": {
                JsonObject table = table(new ResourceLocation(entry.get("name").getAsString()));
                if (table != null) run(table, context, made);
                break;
            }
            default:
                break;
        }
        for (ItemStack stack : made) {
            ItemStack done = functions(entry, stack, context);
            if (!done.isEmpty()) out.add(done);
        }
    }

    private static ItemStack stack(String name) {
        LegacyItem item = LegacyItems.resolve(name);
        if (item != null) return item.createStack(1);
        Item found = Item.REGISTRY.getObject(new ResourceLocation(name));
        return found == null ? ItemStack.EMPTY : new ItemStack(found);
    }

    @Nullable
    private static Tag<LegacyItem> itemTag(String name) {
        DataPackManager packs = DataPackManager.get();
        return packs == null || packs.getTags() == null ? null : packs.getTags().getItems().get(new ResourceLocation(name));
    }

    // ---- Conditions ----

    private static boolean conditions(JsonObject owner, Context context) {
        for (JsonElement condition : array(owner, "conditions")) {
            if (!condition(condition.getAsJsonObject(), context)) return false;
        }
        return true;
    }

    private static boolean condition(JsonObject condition, Context context) {
        String type = bare(condition.get("condition").getAsString());
        switch (type) {
            case "survives_explosion":
                return true;
            case "inverted":
                return !condition(condition.getAsJsonObject("term"), context);
            case "alternative":
                for (JsonElement term : array(condition, "terms")) {
                    if (condition(term.getAsJsonObject(), context)) return true;
                }
                return false;
            case "random_chance":
            case "random_chance_with_looting":
                return context.random.nextFloat() < condition.get("chance").getAsFloat();
            case "table_bonus": {
                JsonArray chances = condition.getAsJsonArray("chances");
                int level = Math.min(context.level(condition.get("enchantment").getAsString()), chances.size() - 1);
                return context.random.nextFloat() < chances.get(level).getAsFloat();
            }
            case "match_tool":
                return matchesTool(condition.has("predicate") ? condition.getAsJsonObject("predicate") : new JsonObject(), context);
            case "block_state_property":
                return matchesState(condition, context);
            case "killed_by_player":
                return context.breaker instanceof net.minecraft.entity.player.EntityPlayer;
            case "entity_properties":
                return context.breaker != null;
            default:
                throw new Unsupported("condition " + type);
        }
    }

    private static boolean matchesTool(JsonObject predicate, Context context) {
        ItemStack tool = context.tool;
        if (predicate.has("items")) {
            boolean any = false;
            for (JsonElement name : predicate.getAsJsonArray("items")) {
                ItemStack wanted = stack(name.getAsString());
                if (!wanted.isEmpty() && !tool.isEmpty() && wanted.getItem() == tool.getItem()) any = true;
            }
            if (!any) return false;
        }
        if (predicate.has("item")) {
            ItemStack wanted = stack(predicate.get("item").getAsString());
            if (tool.isEmpty() || wanted.isEmpty() || wanted.getItem() != tool.getItem()) return false;
        }
        if (predicate.has("tag")) {
            Tag<LegacyItem> tag = itemTag(predicate.get("tag").getAsString());
            if (tool.isEmpty() || tag == null || !tag.anyMatch(item -> item.test(tool))) return false;
        }
        for (JsonElement element : array(predicate, "enchantments")) {
            JsonObject wanted = element.getAsJsonObject();
            int level = wanted.has("enchantment") ? context.level(wanted.get("enchantment").getAsString()) : 0;
            if (!inRange(wanted.get("levels"), level, 1)) return false;
        }
        if (predicate.has("nbt")) throw new Unsupported("match_tool nbt");
        return true;
    }

    /** Whether a value is in a 1.16 range ({@code n}, or {@code {min, max}}); with no range, at least {@code atLeast}. */
    private static boolean inRange(@Nullable JsonElement range, int value, int atLeast) {
        if (range == null) return value >= atLeast;
        if (range.isJsonPrimitive()) return value == range.getAsInt();
        JsonObject bounds = range.getAsJsonObject();
        return (!bounds.has("min") || value >= bounds.get("min").getAsFloat()) && (!bounds.has("max") || value <= bounds.get("max").getAsFloat());
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static boolean matchesState(JsonObject condition, Context context) {
        if (condition.has("block")) {
            ResourceLocation name = context.state.getBlock().getRegistryName();
            if (name == null || !name.toString().equals(new ResourceLocation(condition.get("block").getAsString()).toString())) return false;
        }
        if (!condition.has("properties")) return true;
        for (Map.Entry<String, JsonElement> wanted : condition.getAsJsonObject("properties").entrySet()) {
            IProperty property = null;
            for (IProperty<?> each : context.state.getPropertyKeys()) {
                if (each.getName().equals(wanted.getKey())) property = each;
            }
            if (property == null) return false;
            String value = property.getName(context.state.getValue(property));
            JsonElement expected = wanted.getValue();
            if (expected.isJsonPrimitive()) {
                if (!value.equals(expected.getAsString())) return false;
            } else {
                int number;
                try {
                    number = Integer.parseInt(value);
                } catch (NumberFormatException e) {
                    return false;
                }
                if (!inRange(expected, number, Integer.MIN_VALUE)) return false;
            }
        }
        return true;
    }

    // ---- Functions ----

    private static ItemStack functions(JsonObject owner, ItemStack stack, Context context) {
        for (JsonElement element : array(owner, "functions")) {
            if (stack.isEmpty()) break;
            JsonObject function = element.getAsJsonObject();
            if (!conditions(function, context)) continue;
            stack = function(function, stack, context);
        }
        return stack;
    }

    private static ItemStack function(JsonObject function, ItemStack stack, Context context) {
        String type = bare(function.get("function").getAsString());
        switch (type) {
            case "explosion_decay":
                return stack;
            case "set_count": {
                int count = count(function.get("count"), context, 1.0F);
                if (function.has("add") && function.get("add").getAsBoolean()) count += stack.getCount();
                stack.setCount(Math.max(0, Math.min(count, stack.getMaxStackSize())));
                return stack;
            }
            case "limit_count": {
                JsonElement limit = function.get("limit");
                int count = stack.getCount();
                if (limit.isJsonPrimitive()) {
                    count = Math.min(count, limit.getAsInt());
                } else {
                    JsonObject bounds = limit.getAsJsonObject();
                    if (bounds.has("min")) count = Math.max(count, bounds.get("min").getAsInt());
                    if (bounds.has("max")) count = Math.min(count, bounds.get("max").getAsInt());
                }
                stack.setCount(count);
                return stack;
            }
            case "apply_bonus":
                return applyBonus(function, stack, context);
            case "copy_name": {
                if (context.tile instanceof IWorldNameable && ((IWorldNameable) context.tile).hasCustomName()) {
                    stack.setStackDisplayName(((IWorldNameable) context.tile).getName());
                }
                return stack;
            }
            case "copy_nbt":
                return copyNbt(function, stack, context);
            case "set_nbt":
                try {
                    NBTTagCompound tag = JsonToNBT.getTagFromJson(function.get("tag").getAsString());
                    NBTTagCompound existing = stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound();
                    existing.merge(tag);
                    stack.setTagCompound(existing);
                } catch (NBTException e) {
                    throw new Unsupported("set_nbt " + e.getMessage());
                }
                return stack;
            case "set_contents":
                // The contents 1.16 puts here are dynamic drops (a shulker box's): 1.12's own block entities keep theirs.
                return stack;
            case "furnace_smelt": {
                ItemStack smelted = FurnaceRecipes.instance().getSmeltingResult(stack);
                if (smelted.isEmpty()) return stack;
                ItemStack result = smelted.copy();
                result.setCount(stack.getCount());
                return result;
            }
            default:
                throw new Unsupported("function " + type);
        }
    }

    private static ItemStack applyBonus(JsonObject function, ItemStack stack, Context context) {
        int level = context.level(function.get("enchantment").getAsString());
        String formula = bare(function.get("formula").getAsString());
        JsonObject parameters = function.has("parameters") ? function.getAsJsonObject("parameters") : new JsonObject();
        int count = stack.getCount();
        switch (formula) {
            case "ore_drops":
                if (level > 0) {
                    int bonus = context.random.nextInt(level + 2) - 1;
                    count *= Math.max(bonus, 0) + 1;
                }
                break;
            case "uniform_bonus_count":
                count += context.random.nextInt(level * parameters.get("bonusMultiplier").getAsInt() + 1);
                break;
            case "binomial_with_bonus_count": {
                int trials = level + parameters.get("extra").getAsInt();
                float chance = parameters.get("probability").getAsFloat();
                for (int i = 0; i < trials; i++) {
                    if (context.random.nextFloat() < chance) count++;
                }
                break;
            }
            default:
                throw new Unsupported("apply_bonus formula " + formula);
        }
        stack.setCount(Math.min(count, stack.getMaxStackSize()));
        return stack;
    }

    /** {@code copy_nbt} from the block entity: each operation's source path into the stack's tag at its target path. */
    private static ItemStack copyNbt(JsonObject function, ItemStack stack, Context context) {
        String source = function.has("source") ? bare(function.get("source").getAsString()) : "block_entity";
        if (!"block_entity".equals(source)) throw new Unsupported("copy_nbt from " + source);
        if (context.tile == null) return stack;
        NBTTagCompound from = context.tile.writeToNBT(new NBTTagCompound());
        NBTTagCompound to = stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound();
        for (JsonElement element : array(function, "ops")) {
            JsonObject op = element.getAsJsonObject();
            NBTBase value = get(from, op.get("source").getAsString());
            if (value == null) continue;
            put(to, op.get("target").getAsString(), value.copy(), op.has("op") ? op.get("op").getAsString() : "replace");
        }
        if (!to.isEmpty()) stack.setTagCompound(to);
        return stack;
    }

    @Nullable
    private static NBTBase get(NBTTagCompound root, String path) {
        if (path.isEmpty() || "{}".equals(path)) return root;
        NBTBase current = root;
        for (String key : split(path)) {
            if (!(current instanceof NBTTagCompound) || !((NBTTagCompound) current).hasKey(key)) return null;
            current = ((NBTTagCompound) current).getTag(key);
        }
        return current;
    }

    private static void put(NBTTagCompound root, String path, NBTBase value, String op) {
        String[] keys = split(path);
        NBTTagCompound parent = root;
        for (int i = 0; i < keys.length - 1; i++) {
            if (!parent.hasKey(keys[i], 10)) parent.setTag(keys[i], new NBTTagCompound());
            parent = parent.getCompoundTag(keys[i]);
        }
        String last = keys[keys.length - 1];
        NBTBase existing = parent.getTag(last);
        if ("merge".equals(op) && existing instanceof NBTTagCompound && value instanceof NBTTagCompound) {
            ((NBTTagCompound) existing).merge((NBTTagCompound) value);
        } else if ("append".equals(op) && existing instanceof NBTTagList && value instanceof NBTTagList) {
            NBTTagList list = (NBTTagList) existing;
            for (NBTBase each : (NBTTagList) value) list.appendTag(each.copy());
        } else {
            parent.setTag(last, value);
        }
    }

    private static String[] split(String path) {
        if (path.contains("[") || path.contains("\"")) throw new Unsupported("NBT path " + path);
        return path.split("\\.");
    }

    // ---- Numbers ----

    /** A 1.16 number provider: a constant, {@code {min, max}} (uniform), or typed uniform/binomial/constant. */
    private static int count(@Nullable JsonElement value, Context context, float fallback) {
        if (value == null) return (int) fallback;
        if (value.isJsonPrimitive()) return Math.round(value.getAsFloat());
        JsonObject range = value.getAsJsonObject();
        String type = range.has("type") ? bare(range.get("type").getAsString()) : "uniform";
        switch (type) {
            case "uniform": {
                float min = range.has("min") ? range.get("min").getAsFloat() : 0.0F;
                float max = range.has("max") ? range.get("max").getAsFloat() : min;
                int low = (int) Math.floor(min);
                int high = (int) Math.floor(max);
                return high <= low ? low : low + context.random.nextInt(high - low + 1);
            }
            case "binomial": {
                int trials = range.get("n").getAsInt();
                float chance = range.get("p").getAsFloat();
                int count = 0;
                for (int i = 0; i < trials; i++) {
                    if (context.random.nextFloat() < chance) count++;
                }
                return count;
            }
            case "constant":
                return Math.round(range.get("value").getAsFloat());
            default:
                throw new Unsupported("number " + type);
        }
    }

    // ---- JSON ----

    private static Iterable<JsonElement> array(JsonObject owner, String key) {
        return owner.has(key) && owner.get(key).isJsonArray() ? owner.getAsJsonArray(key) : Collections.<JsonElement>emptyList();
    }

    private static String bare(String name) {
        return name.startsWith("minecraft:") ? name.substring("minecraft:".length()) : name;
    }
}
