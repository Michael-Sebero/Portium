package com.michaelsebero.portium.mods107.shim;

import com.michaelsebero.portium.mods107.api.LegacyCreature107;
import net.minecraft.entity.EntityLiving;

/** When 1.7.10's old AI runs for a mod's mob (see {@link LegacyCreature107}). */
public final class LegacyAI107 {

    private LegacyAI107() {}

    /** 1.7.10's {@code isAIEnabled()} of the mob's class, if it (or a 1.7.10 superclass) declares it: off by default. */
    private static final ClassValue<java.lang.reflect.Method> AI = new ClassValue<java.lang.reflect.Method>() {
        @Override
        protected java.lang.reflect.Method computeValue(Class<?> type) {
            for (Class<?> each = type; each != null && each != EntityLiving.class; each = each.getSuperclass()) {
                try {
                    java.lang.reflect.Method method = each.getDeclaredMethod("func_70650_aV");
                    if (method.getReturnType() != boolean.class) continue;
                    method.setAccessible(true);
                    return method;
                } catch (NoSuchMethodException ignored) {
                }
            }
            return null;
        }
    };

    public static boolean aiEnabled(EntityLiving mob) {
        java.lang.reflect.Method method = AI.get(mob.getClass());
        if (method == null) return false;
        try {
            return (Boolean) method.invoke(mob);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    /** Old AI: no isAIEnabled, and no AI tasks (a mob on a 1.12 class with its own AI, a zombie or a spider, keeps 1.12's). */
    public static boolean oldAi(EntityLiving mob) {
        return !aiEnabled(mob) && mob.tasks.taskEntries.isEmpty() && mob.targetTasks.taskEntries.isEmpty();
    }

    /** A mod's {@code super.updateEntityActionState()} (1.12's is final): the old AI of a creature, else nothing. */
    public static void superActionState(Object self) {
        if (self instanceof LegacyCreature107 && self instanceof EntityLiving && oldAi((EntityLiving) self)) ((LegacyCreature107) self).portium$legacyAI();
    }
}
