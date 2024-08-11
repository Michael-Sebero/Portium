package com.michaelsebero.portium.mods116.host;

import net.minecraft.util.math.vector.TransformationMatrix;
import net.minecraft.util.math.vector.Vector3f;

/** Forge's additions to 1.16's transformation matrix: moving its origin between a block's centre and its corner. */
public final class TransformGlue {

    private static TransformationMatrix translation(float amount) {
        return new TransformationMatrix(new Vector3f(amount, amount, amount), null, null, null);
    }

    /** {@code matrix.blockCenterToCorner()}: the matrix about a block's corner instead of its centre. */
    public static TransformationMatrix blockCenterToCorner(TransformationMatrix matrix) {
        return translation(0.5F).func_227985_a_(matrix).func_227985_a_(translation(-0.5F));
    }

    /** {@code matrix.blockCornerToCenter()}. */
    public static TransformationMatrix blockCornerToCenter(TransformationMatrix matrix) {
        return translation(-0.5F).func_227985_a_(matrix).func_227985_a_(translation(0.5F));
    }

    private TransformGlue() {}
}
