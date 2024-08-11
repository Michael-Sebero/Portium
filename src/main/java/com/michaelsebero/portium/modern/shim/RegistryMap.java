package com.michaelsebero.portium.modern.shim;

import net.minecraft.util.registry.IRegistry;

import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/** 1.12's simple registries (the baked model registry, say) as the maps 1.13 has in their place. */
public final class RegistryMap<K, V> extends AbstractMap<K, V> {

    private final IRegistry<K, V> registry;

    public RegistryMap(IRegistry<K, V> registry) {
        this.registry = registry;
    }

    // IRegistry's getObject and getKeys exist on the client only; RegistrySimple's on both sides.
    @SuppressWarnings("unchecked")
    private V object(Object key) {
        return this.registry instanceof net.minecraft.util.registry.RegistrySimple
                ? ((net.minecraft.util.registry.RegistrySimple<K, V>) this.registry).getObject((K) key) : this.registry.getObject((K) key);
    }

    @SuppressWarnings("unchecked")
    private Set<K> keys() {
        return this.registry instanceof net.minecraft.util.registry.RegistrySimple
                ? ((net.minecraft.util.registry.RegistrySimple<K, V>) this.registry).getKeys() : this.registry.getKeys();
    }

    @Override
    @SuppressWarnings("unchecked")
    public V get(Object key) {
        return object((K) key);
    }

    @Override
    public V put(K key, V value) {
        V old = object(key);
        this.registry.putObject(key, value);
        return old;
    }

    @Override
    public boolean containsKey(Object key) {
        return keys().contains(key);
    }

    @Override
    public Set<Entry<K, V>> entrySet() {
        return new AbstractSet<Entry<K, V>>() {
            @Override
            public Iterator<Entry<K, V>> iterator() {
                Iterator<K> keys = RegistryMap.this.keys().iterator();
                return new Iterator<Entry<K, V>>() {
                    @Override
                    public boolean hasNext() {
                        return keys.hasNext();
                    }

                    @Override
                    public Entry<K, V> next() {
                        K key = keys.next();
                        return new SimpleEntry<K, V>(key, RegistryMap.this.object(key)) {
                            @Override
                            public V setValue(V value) {
                                RegistryMap.this.registry.putObject(key, value);
                                return super.setValue(value);
                            }
                        };
                    }
                };
            }

            @Override
            public int size() {
                return RegistryMap.this.keys().size();
            }
        };
    }
}
