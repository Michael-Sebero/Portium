package com.michaelsebero.portium.mods107.api;

import java.util.HashMap;
import java.util.Map;

/** 1.7.10's {@code LongHashMap}: a map from longs. */
public class LongHashMap {

    private final Map<Long, Object> map = new HashMap<>();

    public int func_76162_a() {
        return this.map.size();
    }

    public Object func_76164_a(long key) {
        return this.map.get(key);
    }

    public boolean func_76161_b(long key) {
        return this.map.containsKey(key);
    }

    public void func_76163_a(long key, Object value) {
        this.map.put(key, value);
    }

    public Object func_76159_d(long key) {
        return this.map.remove(key);
    }
}
