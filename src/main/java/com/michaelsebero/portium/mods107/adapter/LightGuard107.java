package com.michaelsebero.portium.mods107.adapter;

/**
 * Whether a block's light value or opacity by position is being asked on this thread already (see Block107): a block
 * that answers from its tile entity can be asked again while that lookup runs, and the nested question gets the
 * block's plain answer. Its own class, as Block107's methods are copied into other classes.
 */
public final class LightGuard107 {

    private static final ThreadLocal<boolean[]> ASKING = ThreadLocal.withInitial(() -> new boolean[2]);

    private LightGuard107() {}

    /** Starts a question (0 light value, 1 opacity); false if one is running already. */
    public static boolean enter(int which) {
        boolean[] asking = ASKING.get();
        if (asking[which]) return false;
        asking[which] = true;
        return true;
    }

    public static void exit(int which) {
        ASKING.get()[which] = false;
    }
}
