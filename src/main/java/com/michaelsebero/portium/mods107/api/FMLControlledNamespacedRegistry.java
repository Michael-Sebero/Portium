package com.michaelsebero.portium.mods107.api;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;

import java.util.Iterator;

/** FML 1.7.10's item or block registry, by string names ("minecraft:stone"), on 1.12's. */
@SuppressWarnings({"rawtypes", "unchecked"})
public final class FMLControlledNamespacedRegistry implements Iterable {

    private final boolean items;

    FMLControlledNamespacedRegistry(boolean items) {
        this.items = items;
    }

    /** {@code getNameForObject(thing)}. */
    public String func_148750_c(Object thing) {
        ResourceLocation name = this.items ? Item.REGISTRY.getNameForObject((Item) thing) : Block.REGISTRY.getNameForObject((Block) thing);
        return name == null ? null : name.toString();
    }

    public String getNameForObject(Object thing) {
        return func_148750_c(thing);
    }

    /** {@code getObject(name)}. */
    public Object func_82594_a(String name) {
        ResourceLocation key = new ResourceLocation(name);
        return this.items ? Item.REGISTRY.getObject(key) : Block.REGISTRY.getObject(key);
    }

    public Object getObject(String name) {
        return func_82594_a(name);
    }

    /** {@code getObjectById(id)}. */
    public Object func_148754_a(int id) {
        return this.items ? Item.getItemById(id) : Block.getBlockById(id);
    }

    public Object getObjectById(int id) {
        return func_148754_a(id);
    }

    /** {@code getId(thing)}. */
    public int func_148757_b(Object thing) {
        return this.items ? Item.getIdFromItem((Item) thing) : Block.getIdFromBlock((Block) thing);
    }

    public int getId(Object thing) {
        return func_148757_b(thing);
    }

    /** {@code containsKey(name)}. */
    public boolean func_148741_d(String name) {
        ResourceLocation key = new ResourceLocation(name);
        return this.items ? Item.REGISTRY.containsKey(key) : Block.REGISTRY.containsKey(key);
    }

    public boolean containsKey(String name) {
        return func_148741_d(name);
    }

    /** {@code serializeInto(map)}: the names to ids. */
    public void serializeInto(java.util.Map map) {
        for (Object thing : this) map.put(func_148750_c(thing), func_148757_b(thing));
    }

    @Override
    public Iterator iterator() {
        return this.items ? Item.REGISTRY.iterator() : Block.REGISTRY.iterator();
    }
}
