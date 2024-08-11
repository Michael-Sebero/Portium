package com.michaelsebero.portium.mods116.shim;

import com.michaelsebero.portium.diagnostics.ProblemReport;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.potion.PotionHelper;
import net.minecraft.potion.PotionType;

import javax.annotation.Nullable;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * Brewing mixes a 1.16 mod put straight into vanilla's lists by reflection (Quark's PotionReflection makes 1.16's
 * {@code PotionBrewing.MixPredicate} and adds it to the list it finds by the field's id, which here is 1.12's
 * PotionHelper's). 1.12's brewing casts each entry to its own MixPredicate, so one such entry broke every brewing check
 * (a brewing stand's, Create's potion mixing). After the mods set up, and before a server starts, each foreign entry is
 * made 1.12's, with the same input, reagent and output.
 */
public final class PotionMixes116 {

    private static final String[] TYPE_CONVERSIONS = {"field_185213_a", "POTION_TYPE_CONVERSIONS"};
    private static final String[] ITEM_CONVERSIONS = {"field_185214_b", "POTION_ITEM_CONVERSIONS"};

    public static void convert() {
        try {
            Class<?> mixClass = Class.forName("net.minecraft.potion.PotionHelper$MixPredicate");
            convert(list(TYPE_CONVERSIONS), mixClass);
            convert(list(ITEM_CONVERSIONS), mixClass);
        } catch (ReflectiveOperationException | RuntimeException e) {
            ProblemReport.record("1.16 mods' brewing mixes (made 1.12's)", e);
        }
    }

    @SuppressWarnings("unchecked")
    private static List<Object> list(String[] names) throws ReflectiveOperationException {
        for (String name : names) {
            try {
                Field field = PotionHelper.class.getDeclaredField(name);
                field.setAccessible(true);
                return (List<Object>) field.get(null);
            } catch (NoSuchFieldException other) {
                // the other name
            }
        }
        throw new NoSuchFieldException("PotionHelper." + names[1]);
    }

    private static void convert(List<Object> mixes, Class<?> mixClass) throws ReflectiveOperationException {
        Constructor<?> make = null;
        for (Constructor<?> constructor : mixClass.getDeclaredConstructors()) {
            if (constructor.getParameterCount() == 3) make = constructor;
        }
        if (make == null) return;
        make.setAccessible(true);
        for (int i = 0; i < mixes.size(); i++) {
            Object mix = mixes.get(i);
            if (mix == null || mixClass.isInstance(mix)) continue;
            Object[] parts = parts(mix);
            if (parts == null) {
                mixes.remove(i--);
                continue;
            }
            mixes.set(i, make.newInstance(parts[0], parts[1], parts[2]));
        }
    }

    /** A foreign mix's input, reagent and output (registry delegates resolved), or null if it can't be read. */
    @Nullable
    private static Object[] parts(Object mix) throws ReflectiveOperationException {
        List<Object> values = new ArrayList<>();
        Ingredient reagent = null;
        for (Class<?> type = mix.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) continue;
                field.setAccessible(true);
                Object value = field.get(mix);
                if (value instanceof Ingredient) reagent = (Ingredient) value;
                else if (value != null) values.add(resolve(value));
            }
        }
        if (reagent == null || values.size() < 2) return null;
        Object input = values.get(0);
        Object output = values.get(values.size() - 1);
        boolean types = input instanceof PotionType && output instanceof PotionType;
        boolean items = input instanceof net.minecraft.item.Item && output instanceof net.minecraft.item.Item;
        return types || items ? new Object[] {input, reagent, output} : null;
    }

    /** A registry delegate's object (1.12's or 1.16's, by its {@code get()}), or the value itself. */
    private static Object resolve(Object value) {
        if (value instanceof net.minecraftforge.registries.IRegistryDelegate) return ((net.minecraftforge.registries.IRegistryDelegate<?>) value).get();
        if (value instanceof PotionType || value instanceof net.minecraft.item.Item) return value;
        try {
            java.lang.reflect.Method get = value.getClass().getMethod("get");
            get.setAccessible(true);
            Object got = get.invoke(value);
            return got != null ? got : value;
        } catch (ReflectiveOperationException | RuntimeException notDelegate) {
            return value;
        }
    }

    private PotionMixes116() {}

    /** {@code instanceof} 1.16's mix: 1.12's mixes stand for them. */
    public static boolean isMix(@Nullable Object mix) {
        return mix != null && (mix.getClass().getName().endsWith("PotionHelper$MixPredicate") || mix.getClass().getName().endsWith("PotionBrewing$MixPredicate"));
    }

    private static final ClassValue<Field[]> MIX_FIELDS = new ClassValue<Field[]>() {
        @Override
        protected Field[] computeValue(Class<?> type) {
            Field[] parts = new Field[3];
            String[][] names = {{"field_185198_a", "input"}, {"field_185199_b", "reagent"}, {"field_185200_c", "output"}};
            for (int i = 0; i < 3; i++) {
                for (String name : names[i]) {
                    try {
                        Field field = type.getDeclaredField(name);
                        field.setAccessible(true);
                        parts[i] = field;
                        break;
                    } catch (NoSuchFieldException | RuntimeException e) {
                        // the other name
                    }
                }
            }
            return parts;
        }
    };

    @Nullable
    private static Object part(Object mix, int index) {
        Field field = MIX_FIELDS.get(mix.getClass())[index];
        try {
            return field == null ? null : field.get(mix);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    public static net.minecraftforge.registries.IRegistryDelegate<?> input(Object mix) {
        return (net.minecraftforge.registries.IRegistryDelegate<?>) part(mix, 0);
    }

    public static Ingredient reagent(Object mix) {
        Object reagent = part(mix, 1);
        return reagent instanceof Ingredient ? (Ingredient) reagent : Ingredient.EMPTY;
    }

    public static net.minecraftforge.registries.IRegistryDelegate<?> output(Object mix) {
        return (net.minecraftforge.registries.IRegistryDelegate<?>) part(mix, 2);
    }
}
