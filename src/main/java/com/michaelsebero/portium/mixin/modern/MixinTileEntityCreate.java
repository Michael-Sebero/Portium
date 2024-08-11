package com.michaelsebero.portium.mixin.modern;

import com.michaelsebero.portium.modern.TileEntityFactories;
import net.minecraft.tileentity.TileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.lang.reflect.Constructor;

/**
 * Saved tile entities of newer mods are remade by their type's factory (see {@link TileEntityFactories}). Forge makes
 * the tile by {@code Class.newInstance()}; Cleanroom by {@code getConstructor().newInstance()}: one of the two applies
 * (and on Cleanroom the constructor lookup too).
 */
@Mixin(TileEntity.class)
public abstract class MixinTileEntityCreate {

    @Group(name = "portium$tileCreate", min = 1, max = 1)
    @Redirect(method = "create", require = 0, at = @At(value = "INVOKE", target = "Ljava/lang/Class;newInstance()Ljava/lang/Object;"))
    private static Object portium$makeByType(Class<?> tileClass) throws InstantiationException, IllegalAccessException {
        return TileEntityFactories.make(tileClass);
    }

    @Group(name = "portium$tileCreate", min = 1, max = 1)
    @Redirect(method = "create", require = 0, at = @At(value = "INVOKE", target = "Ljava/lang/reflect/Constructor;newInstance([Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object portium$makeByConstructor(Constructor<?> constructor, Object[] args) throws ReflectiveOperationException {
        return TileEntityFactories.newInstance(constructor, args);
    }

    /** Cleanroom looks the constructor up first: one made by a factory has none taking nothing (Forge has no such call). */
    @Redirect(method = "create", require = 0, at = @At(value = "INVOKE", target = "Ljava/lang/Class;getConstructor([Ljava/lang/Class;)Ljava/lang/reflect/Constructor;"))
    private static Constructor<?> portium$constructorByType(Class<?> tileClass, Class<?>[] parameters) throws NoSuchMethodException {
        return TileEntityFactories.constructor(tileClass, parameters);
    }
}
