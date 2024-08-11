package com.michaelsebero.portium.loot;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.michaelsebero.portium.item.ItemGoatHorn;
import net.minecraft.item.ItemStack;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.functions.LootFunction;

import java.util.Random;

/** 1.19's {@code set_instrument}: a random goat horn instrument from 1.19's tags (regular, screaming or all goat horns). */
public class SetInstrument extends LootFunction {

    private final String options;

    SetInstrument(LootCondition[] conditions, String options) {
        super(conditions);
        this.options = options;
    }

    @Override
    public ItemStack apply(ItemStack stack, Random random, LootContext context) {
        if (!(stack.getItem() instanceof ItemGoatHorn)) return stack;
        int instrument;
        if (this.options.endsWith("screaming_goat_horns")) instrument = 4 + random.nextInt(4);
        else if (this.options.endsWith("regular_goat_horns")) instrument = random.nextInt(4);
        else instrument = random.nextInt(ItemGoatHorn.INSTRUMENTS.length);
        ItemStack horn = ItemGoatHorn.withInstrument(stack.getItem(), instrument);
        horn.setCount(stack.getCount());
        return horn;
    }

    public static class Serializer extends LootFunction.Serializer<SetInstrument> {

        public Serializer() {
            super(new ResourceLocation("set_instrument"), SetInstrument.class);
        }

        @Override
        public void serialize(JsonObject json, SetInstrument value, JsonSerializationContext context) {
            json.addProperty("options", value.options);
        }

        @Override
        public SetInstrument deserialize(JsonObject json, JsonDeserializationContext context, LootCondition[] conditions) {
            return new SetInstrument(conditions, JsonUtils.getString(json, "options", "#minecraft:goat_horns"));
        }
    }
}
