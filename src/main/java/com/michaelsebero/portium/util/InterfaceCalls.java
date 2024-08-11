package com.michaelsebero.portium.util;

import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Translated code calls a static or private method through an owner whose kind changed in translation (1.16's
 * {@code Registry}, a class, is Portium's interface). The constant naming the method must say whether its owner is an
 * interface: Java 8 let a wrong one pass, Java 9 and later (Cleanroom's Java 25) throw {@code IncompatibleClassChangeError}.
 * Sets the flag on {@code invokestatic}/{@code invokespecial} calls and their method handles from the owner as it is now.
 */
public final class InterfaceCalls {

    private InterfaceCalls() {}

    /** A cache of a lookup that answers null for an owner it can't tell (the call is left as it is). */
    public static Function<String, Boolean> cached(Function<String, Boolean> lookup) {
        Map<String, Object> known = new ConcurrentHashMap<>();
        Object unknown = new Object();
        return owner -> {
            Object v = known.get(owner);
            if (v == null) {
                Boolean found = lookup.apply(owner);
                v = found == null ? unknown : found;
                known.put(owner, v);
            }
            return v == unknown ? null : (Boolean) v;
        };
    }

    public static void fix(ClassNode node, Function<String, Boolean> isInterface) {
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode) {
                    MethodInsnNode call = (MethodInsnNode) insn;
                    int op = call.getOpcode();
                    if ((op != Opcodes.INVOKESTATIC && op != Opcodes.INVOKESPECIAL) || !relevant(call.owner) || call.owner.equals(node.name)) continue;
                    Boolean itf = isInterface.apply(call.owner);
                    if (itf != null) call.itf = itf;
                } else if (insn instanceof InvokeDynamicInsnNode) {
                    Object[] args = ((InvokeDynamicInsnNode) insn).bsmArgs;
                    for (int i = 0; i < args.length; i++) {
                        if (!(args[i] instanceof Handle)) continue;
                        Handle h = (Handle) args[i];
                        int tag = h.getTag();
                        if ((tag != Opcodes.H_INVOKESTATIC && tag != Opcodes.H_INVOKESPECIAL) || !relevant(h.getOwner())) continue;
                        Boolean itf = isInterface.apply(h.getOwner());
                        if (itf != null && itf != h.isInterface()) args[i] = new Handle(tag, h.getOwner(), h.getName(), h.getDesc(), itf);
                    }
                }
            }
        }
    }

    /** Owners translation renames; the JDK's and libraries' calls were compiled right. */
    private static boolean relevant(String owner) {
        return owner.startsWith("net/minecraft") || owner.startsWith("com/michaelsebero/portium/") || owner.startsWith("com/mojang/");
    }
}
