package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.Srg;
import net.minecraft.inventory.Container;

import javax.annotation.Nullable;

/**
 * What a 1.16 mod's containers (menus) extend in place of 1.16's {@code Container}: 1.12's, made with 1.16's menu type
 * and window id. 1.16's container keeps its slots, window id and clicks where 1.12's does (the same SRG names); the
 * type, Minecraft 1.16.5's own class here, is kept loosely for {@code getType}.
 */
public abstract class Container116 extends Container {

    @Nullable
    private Object type;

    protected Container116(@Nullable Object type, int windowId) {
        this.type = type;
        this.windowId = windowId;
    }

    /** 1.16's check that an inventory has at least the slots a menu shows. */
    @Srg("func_216962_a")
    protected static void assertInventorySize(net.minecraft.inventory.IInventory inventory, int size) {
        if (inventory.getSizeInventory() < size) {
            throw new IllegalArgumentException("Container size " + inventory.getSizeInventory() + " is smaller than expected " + size);
        }
    }

    /** 1.16's {@code menuType} field, which a menu may set after construction (Curios does). */
    @Nullable
    public Object type116() {
        return this.type;
    }

    public void setType116(@Nullable Object type) {
        this.type = type;
    }

    /** 1.16's: the menu type it was made with (which the client opens the same menu by). */
    @Srg("func_216957_a")
    public Object getType() {
        if (this.type == null) throw new UnsupportedOperationException("Unable to construct this menu by type");
        return this.type;
    }

    // ---- 1.16's tracked numbers (trackInt / trackIntArray): synced to the client as 1.12 window properties ----

    /** The menu's tracked numbers (1.16 IntReferenceHolders, Minecraft 1.16.5's own class), by window property id. */
    private final java.util.List<Object> tracked = new java.util.ArrayList<>();

    /** 1.16's {@code trackIntArray(data)}: a holder per slot of the array. */
    public static void trackIntArray(Object container, Object array) {
        int size = (Integer) call(array, "func_221478_a");
        for (int index = 0; index < size; index++) {
            trackInt(container, Ints.invokeStatic(array, "func_221493_a", index));
        }
    }

    /** 1.16's {@code trackInt(holder)}. */
    public static Object trackInt(Object container, Object holder) {
        if (container instanceof Container116) ((Container116) container).tracked.add(holder);
        return holder;
    }

    /** 1.16's {@code assertIntArraySize(data, size)}. */
    public static void assertIntArraySize(Object array, int size) {
        int has = (Integer) call(array, "func_221478_a");
        if (has < size) throw new IllegalArgumentException("Container data count " + has + " is smaller than expected " + size);
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        for (int id = 0; id < this.tracked.size(); id++) {
            Object holder = this.tracked.get(id);
            if (!(Boolean) call(holder, "func_221496_c")) continue;
            int value = (Integer) call(holder, "func_221495_b");
            for (net.minecraft.inventory.IContainerListener listener : this.listeners) listener.sendWindowProperty(this, id, value);
        }
    }

    @Override
    public void addListener(net.minecraft.inventory.IContainerListener listener) {
        super.addListener(listener);
        if (!this.listeners.contains(listener)) return;
        for (int id = 0; id < this.tracked.size(); id++) {
            listener.sendWindowProperty(this, id, (Integer) call(this.tracked.get(id), "func_221495_b"));
        }
    }

    @Override
    public void updateProgressBar(int id, int data) {
        super.updateProgressBar(id, data);
        if (id >= 0 && id < this.tracked.size()) Ints.call(this.tracked.get(id), "func_221494_a", data);
    }

    private static Object call(Object target, String name) {
        return Ints.call(target, name);
    }

    /** Reflective calls to 1.16's IIntArray / IntReferenceHolder (Minecraft 1.16.5's own classes, not compiled against). */
    private static final class Ints {
        private static final java.util.Map<String, java.lang.reflect.Method> METHODS = new java.util.concurrent.ConcurrentHashMap<>();

        static Object call(Object target, String name, Object... args) {
            java.lang.reflect.Method method = find(target.getClass(), name, args.length);
            try {
                return method.invoke(target, args);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("1.16 tracked number: " + name, e);
            }
        }

        /** IntReferenceHolder.create(array, index), found from the array's loader. */
        static Object invokeStatic(Object array, String name, int index) {
            try {
                Class<?> holder = Class.forName("net.minecraft.util.IntReferenceHolder", true, array.getClass().getClassLoader());
                for (java.lang.reflect.Method method : holder.getMethods()) {
                    if (method.getName().equals(name) && method.getParameterCount() == 2) return method.invoke(null, array, index);
                }
                throw new NoSuchMethodException(name);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("1.16 tracked number: " + name, e);
            }
        }

        /** The public declaration of a method (the 1.16 class's or interface's), callable on a mod's own non-public subclass. */
        private static java.lang.reflect.Method find(Class<?> type, String name, int arity) {
            String key = type.getName() + '#' + name + '/' + arity;
            java.lang.reflect.Method found = METHODS.get(key);
            if (found != null) return found;
            java.util.ArrayDeque<Class<?>> queue = new java.util.ArrayDeque<>();
            queue.add(type);
            while (!queue.isEmpty()) {
                Class<?> at = queue.poll();
                if (java.lang.reflect.Modifier.isPublic(at.getModifiers())) {
                    for (java.lang.reflect.Method method : at.getDeclaredMethods()) {
                        if (method.getName().equals(name) && method.getParameterCount() == arity
                                && java.lang.reflect.Modifier.isPublic(method.getModifiers())) {
                            METHODS.put(key, method);
                            return method;
                        }
                    }
                }
                if (at.getSuperclass() != null) queue.add(at.getSuperclass());
                java.util.Collections.addAll(queue, at.getInterfaces());
            }
            throw new IllegalStateException("1.16 tracked number: no " + name + " on " + type.getName());
        }
    }
}
