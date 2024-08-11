package com.michaelsebero.portium.mixin.entity;

import net.minecraft.entity.EntityLiving;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathFinder;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * A path search whose node evaluator (a 1.16 mod's own, for a mob that swims in lava or flies) gives 1.12's finder no start or
 * goal point gets no path, as 1.16's finder answers, rather than a null pointer that stops the mob's ticking.
 */
@Mixin(PathNavigate.class)
public abstract class MixinPathNavigateSafe {

    @Redirect(method = "getPathToPos", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/pathfinding/PathFinder;findPath(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/entity/EntityLiving;Lnet/minecraft/util/math/BlockPos;F)Lnet/minecraft/pathfinding/Path;"))
    private Path portium$safeFindPath(PathFinder finder, IBlockAccess world, EntityLiving entity, BlockPos target, float range) {
        try {
            return finder.findPath(world, entity, target, range);
        } catch (NullPointerException e) {
            return null;
        }
    }
}
