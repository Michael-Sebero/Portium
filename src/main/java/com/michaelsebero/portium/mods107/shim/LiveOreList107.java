package com.michaelsebero.portium.mods107.shim;

import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;

/**
 * 1.7.10's {@code OreDictionary.getOres(name)}, an {@code ArrayList} mods keep and cast back to it (Thaumcraft's
 * arcane recipes): a live view of 1.12's ore list (a {@code NonNullList}), so ores registered later still show.
 */
public final class LiveOreList107 extends ArrayList<ItemStack> {

    private final List<ItemStack> ores;

    private LiveOreList107(List<ItemStack> ores) {
        super(0);
        this.ores = ores;
    }

    public static ArrayList<ItemStack> of(String name) {
        return new LiveOreList107(net.minecraftforge.oredict.OreDictionary.getOres(name));
    }

    public static ArrayList<ItemStack> of(Integer id) {
        return of(net.minecraftforge.oredict.OreDictionary.getOreName(id));
    }

    @Override public int size() { return this.ores.size(); }
    @Override public boolean isEmpty() { return this.ores.isEmpty(); }
    @Override public boolean contains(Object o) { return this.ores.contains(o); }
    @Override public int indexOf(Object o) { return this.ores.indexOf(o); }
    @Override public int lastIndexOf(Object o) { return this.ores.lastIndexOf(o); }
    @Override public Object[] toArray() { return this.ores.toArray(); }
    @Override public <T> T[] toArray(T[] a) { return this.ores.toArray(a); }
    @Override public ItemStack get(int index) { return this.ores.get(index); }
    @Override public ItemStack set(int index, ItemStack element) { return this.ores.set(index, element); }
    @Override public boolean add(ItemStack e) { return this.ores.add(e); }
    @Override public void add(int index, ItemStack element) { this.ores.add(index, element); }
    @Override public ItemStack remove(int index) { return this.ores.remove(index); }
    @Override public boolean remove(Object o) { return this.ores.remove(o); }
    @Override public void clear() { this.ores.clear(); }
    @Override public boolean addAll(Collection<? extends ItemStack> c) { return this.ores.addAll(c); }
    @Override public boolean addAll(int index, Collection<? extends ItemStack> c) { return this.ores.addAll(index, c); }
    @Override public boolean removeAll(Collection<?> c) { return this.ores.removeAll(c); }
    @Override public boolean retainAll(Collection<?> c) { return this.ores.retainAll(c); }
    @Override public boolean containsAll(Collection<?> c) { return this.ores.containsAll(c); }
    @Override public Iterator<ItemStack> iterator() { return this.ores.iterator(); }
    @Override public ListIterator<ItemStack> listIterator() { return this.ores.listIterator(); }
    @Override public ListIterator<ItemStack> listIterator(int index) { return this.ores.listIterator(index); }
    @Override public List<ItemStack> subList(int from, int to) { return this.ores.subList(from, to); }
    @Override public java.util.stream.Stream<ItemStack> stream() { return this.ores.stream(); }
    @Override public void forEach(java.util.function.Consumer<? super ItemStack> action) { this.ores.forEach(action); }
    @Override public boolean equals(Object o) { return this.ores.equals(o); }
    @Override public int hashCode() { return this.ores.hashCode(); }
    @Override public String toString() { return this.ores.toString(); }
    @Override public Object clone() { return new ArrayList<>(this.ores); }
}
