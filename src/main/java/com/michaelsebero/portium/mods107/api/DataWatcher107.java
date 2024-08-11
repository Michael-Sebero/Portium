package com.michaelsebero.portium.mods107.api;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 1.7.10's {@code DataWatcher}: values by id (a byte, short, int, float, string or stack) an entity keeps in step between the server and the client. 1.12's
 * is by typed key, made once per class; here every entity of a mod gets one key holding all its values as a tag, so they're kept in step by 1.12's
 * own sync. The key is made in a static field of the mod's entity class ({@code portium$data}, added when the class is translated); an entity
 * without it (a vanilla one) keeps its values here without syncing.
 */
public final class DataWatcher107 {

    private static final Map<Entity, DataWatcher107> WATCHERS = new WeakHashMap<>();
    private static final Map<Class<?>, Field> KEYS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Field NONE;

    static {
        Field none = null;
        try {
            none = DataWatcher107.class.getDeclaredField("WATCHERS");
        } catch (NoSuchFieldException ignored) {
        }
        NONE = none;
    }

    /** The key of an entity class: made for it when it's translated. */
    public static DataParameter<NBTTagCompound> key(Class<? extends Entity> type) {
        return EntityDataManager.createKey(type, DataSerializers.COMPOUND_TAG);
    }

    /** {@code entity.dataWatcher}. */
    public static synchronized DataWatcher107 of(Entity entity) {
        return WATCHERS.computeIfAbsent(entity, DataWatcher107::new);
    }

    private final Entity entity;
    private DataParameter<NBTTagCompound> key;
    private NBTTagCompound local = new NBTTagCompound();

    @SuppressWarnings("unchecked")
    private DataWatcher107(Entity entity) {
        this.entity = entity;
        for (Class<?> type = entity.getClass(); type != null && this.key == null; type = type.getSuperclass()) {
            Field field = KEYS.computeIfAbsent(type, t -> {
                try {
                    Field f = t.getDeclaredField("portium$data");
                    f.setAccessible(true);
                    return f;
                } catch (NoSuchFieldException e) {
                    return NONE;
                } catch (LinkageError e) {
                    // Listing the class's fields loads every field's type, and a mod's entity may have one this side lacks
                    // (Witchery's corpse: a client skin download, on a server). The key is looked up on its own instead.
                    return null;
                }
            });
            if (field == NONE) continue;
            if (field == null) {
                try {
                    this.key = (DataParameter<NBTTagCompound>) java.lang.invoke.MethodHandles.publicLookup()
                            .findStaticGetter(type, "portium$data", DataParameter.class).invoke();
                } catch (Throwable ignored) {
                    // not this class's
                }
                continue;
            }
            try {
                this.key = (DataParameter<NBTTagCompound>) field.get(null);
            } catch (IllegalAccessException ignored) {
            }
        }
        if (this.key != null) this.entity.getDataManager().register(this.key, new NBTTagCompound());
    }

    private NBTTagCompound tag() {
        return this.key == null ? this.local : this.entity.getDataManager().get(this.key);
    }

    private void store(NBTTagCompound tag) {
        if (this.key == null) this.local = tag;
        else this.entity.getDataManager().set(this.key, tag);
    }

    private void put(int id, Object value) {
        NBTTagCompound tag = tag().copy();
        String name = "d" + id;
        if (value instanceof Byte) {
            tag.setByte(name, (Byte) value);
            tag.setByte("t" + id, (byte) 0);
        } else if (value instanceof Short) {
            tag.setShort(name, (Short) value);
            tag.setByte("t" + id, (byte) 1);
        } else if (value instanceof Integer) {
            tag.setInteger(name, (Integer) value);
            tag.setByte("t" + id, (byte) 2);
        } else if (value instanceof Float) {
            tag.setFloat(name, (Float) value);
            tag.setByte("t" + id, (byte) 3);
        } else if (value instanceof String) {
            tag.setString(name, (String) value);
            tag.setByte("t" + id, (byte) 4);
        } else if (value instanceof ItemStack) {
            tag.setTag(name, ((ItemStack) value).writeToNBT(new NBTTagCompound()));
            tag.setByte("t" + id, (byte) 5);
        } else {
            throw new IllegalArgumentException("Unsupported data value " + value + " for " + id);
        }
        store(tag);
    }

    /** {@code addObject(id, value)}. */
    public void func_75682_a(int id, Object value) {
        put(id, value);
    }

    /** {@code addObjectByDataType(id, type)}: a default of the type. */
    public void func_82709_a(int id, int type) {
        switch (type) {
            case 0: put(id, (byte) 0); break;
            case 1: put(id, (short) 0); break;
            case 2: put(id, 0); break;
            case 3: put(id, 0.0F); break;
            case 4: put(id, ""); break;
            default: put(id, ItemStack.EMPTY); break;
        }
    }

    /** {@code updateObject(id, value)}. */
    public void func_75692_b(int id, Object value) {
        put(id, value);
    }

    /** {@code setObjectWatched(id)}: the value is sent as it is. */
    public void func_82708_h(int id) {
        store(tag().copy());
    }

    /** {@code getWatchableObjectByte(id)}. */
    public byte func_75683_a(int id) {
        return tag().getByte("d" + id);
    }

    /** {@code getWatchableObjectShort(id)}. */
    public short func_75693_b(int id) {
        return tag().getShort("d" + id);
    }

    /** {@code getWatchableObjectInt(id)}. */
    public int func_75679_c(int id) {
        return tag().getInteger("d" + id);
    }

    /** {@code getWatchableObjectFloat(id)}. */
    public float func_111145_d(int id) {
        return tag().getFloat("d" + id);
    }

    /** {@code getWatchableObjectString(id)}. */
    public String func_75681_e(int id) {
        return tag().getString("d" + id);
    }

    /** {@code getWatchableObjectItemStack(id)}: null for none. */
    public ItemStack func_82710_f(int id) {
        if (!tag().hasKey("d" + id)) return null;
        ItemStack stack = new ItemStack(tag().getCompoundTag("d" + id));
        return stack.isEmpty() ? null : stack;
    }
}
