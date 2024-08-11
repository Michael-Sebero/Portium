package com.michaelsebero.portium.mods107.shim;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;

/**
 * A live {@code ArrayList} view of one of 1.12's lists, where 1.7.10 had an {@code ArrayList} field mods read and
 * change (a block's harvest drops): what the mod adds or removes is 1.12's list.
 */
public final class LiveList107<T> extends ArrayList<T> {

    private final List<T> list;

    private LiveList107(List<T> list) {
        super(0);
        this.list = list;
    }

    public static <T> ArrayList<T> of(List<T> list) {
        return list instanceof ArrayList ? (ArrayList<T>) list : new LiveList107<>(list);
    }

    /** {@code harvestDropsEvent.drops}. */
    public static ArrayList<net.minecraft.item.ItemStack> harvestDrops(net.minecraftforge.event.world.BlockEvent.HarvestDropsEvent event) {
        return of(event.getDrops());
    }

    @Override public int size() { return this.list.size(); }
    @Override public boolean isEmpty() { return this.list.isEmpty(); }
    @Override public boolean contains(Object o) { return this.list.contains(o); }
    @Override public int indexOf(Object o) { return this.list.indexOf(o); }
    @Override public int lastIndexOf(Object o) { return this.list.lastIndexOf(o); }
    @Override public Object[] toArray() { return this.list.toArray(); }
    @Override public <T> T[] toArray(T[] a) { return this.list.toArray(a); }
    @Override public T get(int index) { return this.list.get(index); }
    @Override public T set(int index, T element) { return this.list.set(index, element); }
    @Override public boolean add(T e) { return this.list.add(e); }
    @Override public void add(int index, T element) { this.list.add(index, element); }
    @Override public T remove(int index) { return this.list.remove(index); }
    @Override public boolean remove(Object o) { return this.list.remove(o); }
    @Override public void clear() { this.list.clear(); }
    @Override public boolean addAll(Collection<? extends T> c) { return this.list.addAll(c); }
    @Override public boolean addAll(int index, Collection<? extends T> c) { return this.list.addAll(index, c); }
    @Override public boolean removeAll(Collection<?> c) { return this.list.removeAll(c); }
    @Override public boolean retainAll(Collection<?> c) { return this.list.retainAll(c); }
    @Override public boolean containsAll(Collection<?> c) { return this.list.containsAll(c); }
    @Override public Iterator<T> iterator() { return this.list.iterator(); }
    @Override public ListIterator<T> listIterator() { return this.list.listIterator(); }
    @Override public ListIterator<T> listIterator(int index) { return this.list.listIterator(index); }
    @Override public List<T> subList(int from, int to) { return this.list.subList(from, to); }
    @Override public java.util.stream.Stream<T> stream() { return this.list.stream(); }
    @Override public void forEach(java.util.function.Consumer<? super T> action) { this.list.forEach(action); }
    @Override public boolean equals(Object o) { return this.list.equals(o); }
    @Override public int hashCode() { return this.list.hashCode(); }
    @Override public String toString() { return this.list.toString(); }
    @Override public Object clone() { return new ArrayList<>(this.list); }
}
