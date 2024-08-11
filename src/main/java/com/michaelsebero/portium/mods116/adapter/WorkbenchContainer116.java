package com.michaelsebero.portium.mods116.adapter;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ContainerWorkbench;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.function.BiFunction;

/**
 * What a 1.16 mod's crafting menu extends in place of 1.16's {@code WorkbenchContainer}: 1.12's crafting table menu,
 * made with the window id and the world and position 1.16's {@code IWorldPosCallable} holds.
 */
public class WorkbenchContainer116 extends ContainerWorkbench {

    public WorkbenchContainer116(int windowId, InventoryPlayer inventory) {
        this(windowId, inventory, (Object) null);
    }

    public WorkbenchContainer116(int windowId, InventoryPlayer inventory, Object callable) {
        super(inventory, world(inventory, callable), pos(callable));
        this.windowId = windowId;
    }

    private static Object[] where(Object callable) {
        Object[] found = new Object[2];
        if (callable == null) return found;
        try {
            // 1.16's IWorldPosCallable.func_221484_a(BiFunction): the world and position it was made with, if any.
            java.lang.reflect.Method method = callable.getClass().getMethod("func_221484_a", BiFunction.class);
            method.setAccessible(true);
            BiFunction<Object, Object, Object> take = (world, pos) -> {
                found[0] = world;
                found[1] = pos;
                return Boolean.TRUE;
            };
            method.invoke(callable, take);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // no place: the menu works from the player's own
        }
        return found;
    }

    private static World world(InventoryPlayer inventory, Object callable) {
        Object world = where(callable)[0];
        return world instanceof World ? (World) world : inventory.player.world;
    }

    private static BlockPos pos(Object callable) {
        Object pos = where(callable)[1];
        return pos instanceof BlockPos ? (BlockPos) pos : BlockPos.ORIGIN;
    }
}
