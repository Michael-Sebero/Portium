package com.michaelsebero.portium.advancements;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.michaelsebero.portium.Tags;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.critereon.AbstractCriterionInstance;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The triggers of the advancements 1.17 to 1.20.1 added, under {@code portium:v120_<name>}: their criteria keep
 * 1.20's conditions as they are, checked by {@link Predicates120} (data pack advancements naming these vanilla
 * triggers are pointed here by DataPackAdvancements). Fired with an {@link Event} of what happened.
 */
public final class Triggers120 {

    private static final Map<String, Trigger> TRIGGERS = new LinkedHashMap<>();

    public static final Trigger AVOID_VIBRATION = register("avoid_vibration");
    public static final Trigger RECIPE_CRAFTED = register("recipe_crafted");
    public static final Trigger FALL_FROM_HEIGHT = register("fall_from_height");
    public static final Trigger RIDE_ENTITY_IN_LAVA = register("ride_entity_in_lava");
    public static final Trigger KILL_MOB_NEAR_SCULK_CATALYST = register("kill_mob_near_sculk_catalyst");
    public static final Trigger LIGHTNING_STRIKE = register("lightning_strike");
    public static final Trigger ITEM_USED_ON_BLOCK = register("item_used_on_block");
    public static final Trigger PLACED_BLOCK = register("placed_block");
    public static final Trigger ALLAY_DROP_ITEM_ON_BLOCK = register("allay_drop_item_on_block");
    public static final Trigger CONTAINER_LOOT = register("player_generates_container_loot");
    public static final Trigger INVENTORY_CHANGED = register("inventory_changed");
    public static final Trigger USING_ITEM = register("using_item");
    public static final Trigger VILLAGER_TRADE = register("villager_trade");
    public static final Trigger LOCATION = register("location");
    public static final Trigger THROWN_ITEM_PICKED_UP_BY_PLAYER = register("thrown_item_picked_up_by_player");
    public static final Trigger FILLED_BUCKET = register("filled_bucket");
    public static final Trigger PLAYER_INTERACTED_WITH_ENTITY = register("player_interacted_with_entity");
    public static final Trigger EFFECTS_CHANGED = register("effects_changed");
    public static final Trigger STARTED_RIDING = register("started_riding");

    /** Loads the class (registering the triggers). */
    public static void init() {}

    private static Trigger register(String name) {
        Trigger trigger = CriteriaTriggers.register(new Trigger(name));
        TRIGGERS.put(name, trigger);
        return trigger;
    }

    /** The id a 1.20 criterion's vanilla trigger has here, or null if Portium has none. */
    @Nullable
    public static ResourceLocation idFor(String vanillaTrigger) {
        Trigger trigger = TRIGGERS.get(Predicates120.bare(vanillaTrigger));
        return trigger == null ? null : trigger.getId();
    }

    /** What happened, for whichever conditions a criterion has. */
    public static final class Event {
        final EntityPlayerMP player;
        @Nullable
        ItemStack item;
        @Nullable
        Entity entity;
        @Nullable
        BlockPos pos;
        @Nullable
        IBlockState state;
        @Nullable
        Vec3d start;
        @Nullable
        String recipe;
        List<ItemStack> ingredients = Collections.emptyList();
        List<Entity> bystanders = Collections.emptyList();
        @Nullable
        String lootTable;

        public Event(EntityPlayerMP player) {
            this.player = player;
        }

        public Event item(ItemStack item) {
            this.item = item;
            return this;
        }

        public Event entity(@Nullable Entity entity) {
            this.entity = entity;
            return this;
        }

        /** A block used, placed or dropped on, as it was ({@code state}) or as it is now (null). */
        public Event block(BlockPos pos, @Nullable IBlockState state) {
            this.pos = pos;
            this.state = state;
            return this;
        }

        public Event start(Vec3d start) {
            this.start = start;
            return this;
        }

        public Event recipe(String recipe, List<ItemStack> ingredients) {
            this.recipe = recipe;
            this.ingredients = ingredients;
            return this;
        }

        public Event bystanders(List<Entity> bystanders) {
            this.bystanders = bystanders;
            return this;
        }

        public Event lootTable(String lootTable) {
            this.lootTable = lootTable;
            return this;
        }
    }

    public static final class Conditions extends AbstractCriterionInstance {
        final JsonObject json;

        Conditions(ResourceLocation id, JsonObject json) {
            super(id);
            this.json = json;
        }

        boolean test(Event event) {
            EntityPlayerMP player = event.player;
            for (Map.Entry<String, JsonElement> entry : this.json.entrySet()) {
                JsonElement value = entry.getValue();
                switch (entry.getKey()) {
                    case "player":
                        if (!Predicates120.entityField(value, player, player)) return false;
                        break;
                    case "entity":
                    case "source":
                    case "lightning":
                        if (!Predicates120.entityField(value, player, event.entity)) return false;
                        break;
                    case "bystander": {
                        boolean any = false;
                        for (Entity bystander : event.bystanders) any |= Predicates120.entityField(value, player, bystander);
                        if (!any) return false;
                        break;
                    }
                    case "item":
                        if (!Predicates120.item(value.getAsJsonObject(), event.item == null ? ItemStack.EMPTY : event.item)) return false;
                        break;
                    case "items": {
                        // inventory_changed: each predicate matched by some slot.
                        for (JsonElement wanted : value.getAsJsonArray()) {
                            boolean found = false;
                            for (int slot = 0; slot < player.inventory.getSizeInventory() && !found; slot++) {
                                found = Predicates120.item(wanted.getAsJsonObject(), player.inventory.getStackInSlot(slot));
                            }
                            if (!found) return false;
                        }
                        break;
                    }
                    case "location": {
                        if (event.pos == null) {
                            // The location trigger: the player's place.
                            if (value.isJsonObject() && !value.getAsJsonObject().has("condition")) {
                                if (!Predicates120.location(value.getAsJsonObject(), player.world, player.posX, player.posY, player.posZ,
                                        new BlockPos(player))) return false;
                            } else if (!Predicates120.conditions(value, new Predicates120.Place(player.world, new BlockPos(player), null, ItemStack.EMPTY, player))) {
                                return false;
                            }
                            break;
                        }
                        if (value.isJsonObject() && !value.getAsJsonObject().has("condition")) {
                            if (!Predicates120.location(value.getAsJsonObject(), player.world, event.pos.getX() + 0.5D, event.pos.getY() + 0.5D,
                                    event.pos.getZ() + 0.5D, event.pos)) return false;
                        } else if (!Predicates120.conditions(value, new Predicates120.Place(player.world, event.pos, event.state,
                                event.item == null ? ItemStack.EMPTY : event.item, player))) {
                            return false;
                        }
                        break;
                    }
                    case "distance":
                        if (event.start == null || !Predicates120.distance(value.getAsJsonObject(), event.start.x, event.start.y, event.start.z,
                                player.posX, player.posY, player.posZ)) return false;
                        break;
                    case "start_position":
                        if (event.start == null || !Predicates120.location(value.getAsJsonObject(), player.world, event.start.x, event.start.y, event.start.z,
                                new BlockPos(event.start))) return false;
                        break;
                    case "recipe_id":
                        if (!new ResourceLocation(value.getAsString()).toString().equals(event.recipe)) return false;
                        break;
                    case "ingredients": {
                        // RecipeCraftedTrigger: each predicate takes a different ingredient.
                        List<ItemStack> left = new ArrayList<>(event.ingredients);
                        for (JsonElement wanted : value.getAsJsonArray()) {
                            boolean found = false;
                            for (int i = 0; i < left.size() && !found; i++) {
                                if (Predicates120.item(wanted.getAsJsonObject(), left.get(i))) {
                                    left.remove(i);
                                    found = true;
                                }
                            }
                            if (!found) return false;
                        }
                        break;
                    }
                    case "loot_table":
                        if (!new ResourceLocation(value.getAsString()).toString().equals(event.lootTable)) return false;
                        break;
                    default:
                        return false;
                }
            }
            return true;
        }
    }

    public static final class Trigger extends PortiumTrigger<Conditions> {

        Trigger(String name) {
            super(new ResourceLocation(Tags.MOD_ID, "v120_" + name));
        }

        @Override
        public Conditions deserializeInstance(JsonObject json, JsonDeserializationContext context) {
            return new Conditions(this.getId(), json);
        }

        public void fire(Event event) {
            this.trigger(event.player, conditions -> conditions.test(event));
        }

        public void fire(EntityPlayerMP player) {
            this.fire(new Event(player));
        }
    }

    private Triggers120() {}
}
