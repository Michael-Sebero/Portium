package com.michaelsebero.portium.mods107;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A copy of Portium's adapter for a 1.7.10 mod's block (or item) standing on another game class: the adapters ({@code Block107} and its base) extend
 * {@code Block}, so a mod block that extends {@code BlockBush} or {@code BlockSlab} can't take them as its superclass. This makes a class with the
 * same members that extends that game class instead (each of its constructors calling the game class's and then setting the adapter up).
 */
final class TraitCopy107 {

    /** A 1.7.10 constructor the game class doesn't have, and how the game's own is called in its place. */
    private static final class Extra {
        final String desc;
        final String superDesc;
        final int dropFirst;
        /** Applied to the last argument, or to all that are passed (when {@code all}); null for none. */
        final String[] helper;
        final boolean all;
        /** Float constants given to the game constructor after the arguments. */
        float[] constants = new float[0];
        /** A value made from the last argument and given after it (a fence's map colour from its material); null for none. */
        String[] derived;

        Extra deriving(String owner, String name, String desc) {
            this.derived = new String[]{owner, name, desc};
            return this;
        }

        Extra(String desc, String superDesc, int dropFirst, String[] helper, boolean all) {
            this.desc = desc;
            this.superDesc = superDesc;
            this.dropFirst = dropFirst;
            this.helper = helper;
            this.all = all;
        }

        Extra with(float... constants) {
            this.constants = constants;
            return this;
        }
    }

    private static final java.util.Map<String, java.util.List<Extra>> EXTRA_CONSTRUCTORS = new java.util.HashMap<>();

    private static void extra(String game, Extra extra) {
        EXTRA_CONSTRUCTORS.computeIfAbsent(game, key -> new java.util.ArrayList<>()).add(extra);
    }

    static {
        String legacy = "com/michaelsebero/portium/mods107/shim/LegacyBlocks107";
        String items = "com/michaelsebero/portium/mods107/shim/ItemShims107";
        extra("net/minecraft/block/BlockSlab", new Extra("(ZLnet/minecraft/block/material/Material;)V", "(Lnet/minecraft/block/material/Material;)V", 0,
                new String[]{legacy, "slab", "(ZLnet/minecraft/block/material/Material;)Lnet/minecraft/block/material/Material;"}, true));
        extra("net/minecraft/block/BlockStairs", new Extra("(Lnet/minecraft/block/Block;I)V", "(Lnet/minecraft/block/state/IBlockState;)V", 0,
                new String[]{legacy, "stateOf", "(Lnet/minecraft/block/Block;I)Lnet/minecraft/block/state/IBlockState;"}, true));
        // 1.7.10's wooden slab (now a plain slab): whole or half, of wood.
        extra("net/minecraft/block/BlockSlab", new Extra("(Z)V", "(Lnet/minecraft/block/material/Material;)V", 0,
                new String[]{legacy, "woodSlab", "(Z)Lnet/minecraft/block/material/Material;"}, true));
        // 1.7.10 block bases that took texture names first (glass, panes, pressure plates): 1.12's don't.
        extra("net/minecraft/block/BlockBreakable", new Extra("(Ljava/lang/String;Lnet/minecraft/block/material/Material;Z)V",
                "(Lnet/minecraft/block/material/Material;Z)V", 1, null, false));
        extra("net/minecraft/block/BlockPane", new Extra("(Ljava/lang/String;Ljava/lang/String;Lnet/minecraft/block/material/Material;Z)V",
                "(Lnet/minecraft/block/material/Material;Z)V", 2, null, false));
        extra("net/minecraft/block/BlockBasePressurePlate", new Extra("(Ljava/lang/String;Lnet/minecraft/block/material/Material;)V",
                "(Lnet/minecraft/block/material/Material;)V", 1, null, false));
        // 1.7.10's fences took a texture name and a material; 1.12's a material and its map colour.
        extra("net/minecraft/block/BlockFence", new Extra("(Ljava/lang/String;Lnet/minecraft/block/material/Material;)V",
                "(Lnet/minecraft/block/material/Material;Lnet/minecraft/block/material/MapColor;)V", 1, null, false)
                .deriving(legacy, "mapColour", "(Lnet/minecraft/block/material/Material;)Lnet/minecraft/block/material/MapColor;"));
        // 1.7.10's chests took their kind as a number (0 plain, 1 trapped); 1.12's an enum.
        extra("net/minecraft/block/BlockChest", new Extra("(I)V", "(Lnet/minecraft/block/BlockChest$Type;)V", 0,
                new String[]{legacy, "chestType", "(I)Lnet/minecraft/block/BlockChest$Type;"}, false));
        // 1.7.10's pressure plates took a texture name first; 1.12's don't.
        extra("net/minecraft/block/BlockPressurePlate", new Extra("(Ljava/lang/String;Lnet/minecraft/block/material/Material;Lnet/minecraft/block/BlockPressurePlate$Sensitivity;)V",
                "(Lnet/minecraft/block/material/Material;Lnet/minecraft/block/BlockPressurePlate$Sensitivity;)V", 1, null, false));
        // 1.7.10's fence gates took nothing; 1.12's their wood (oak).
        extra("net/minecraft/block/BlockFenceGate", new Extra("()V", "(Lnet/minecraft/block/BlockPlanks$EnumType;)V", 0,
                new String[]{legacy, "oakPlanks", "()Lnet/minecraft/block/BlockPlanks$EnumType;"}, true));
        // 1.7.10's flowers took their kind as a number; 1.12's take none (Ars Magica 2's flowers).
        extra("net/minecraft/block/BlockFlower", new Extra("(I)V", "()V", 1, null, false));
        extra("net/minecraft/item/ItemSlab", new Extra("(Lnet/minecraft/block/Block;Lnet/minecraft/block/BlockSlab;Lnet/minecraft/block/BlockSlab;Z)V",
                "(Lnet/minecraft/block/Block;Lnet/minecraft/block/BlockSlab;Lnet/minecraft/block/BlockSlab;)V", 0, null, false));
        extra("net/minecraft/item/ItemArmor", new Extra("(Lnet/minecraft/item/ItemArmor$ArmorMaterial;II)V", "(Lnet/minecraft/item/ItemArmor$ArmorMaterial;ILnet/minecraft/inventory/EntityEquipmentSlot;)V", 0,
                new String[]{items, "armorSlot", "(I)Lnet/minecraft/inventory/EntityEquipmentSlot;"}, false));
        // 1.12's axe takes its damage and speed from tables by the material's ordinal, which a mod's material is past the end of.
        extra("net/minecraft/item/ItemAxe", new Extra("(Lnet/minecraft/item/Item$ToolMaterial;)V", "(Lnet/minecraft/item/Item$ToolMaterial;FF)V", 0, null, false).with(6.0F, -3.1F));
        // 1.7.10's village pieces took their facing as a number.
        String piece = "net/minecraft/world/gen/structure/StructureVillagePieces$";
        for (String kind : new String[]{"Church", "Field1", "Field2", "Hall", "House1", "House2", "House3", "House4Garden", "WoodHut", "Torch"}) {
            extra(piece + kind, new Extra("(L" + piece + "Start;ILjava/util/Random;Lnet/minecraft/world/gen/structure/StructureBoundingBox;I)V",
                    "(L" + piece + "Start;ILjava/util/Random;Lnet/minecraft/world/gen/structure/StructureBoundingBox;Lnet/minecraft/util/EnumFacing;)V", 0,
                    new String[]{"com/michaelsebero/portium/mods107/shim/ApiShims107", "facing", "(I)Lnet/minecraft/util/EnumFacing;"}, false));
        }
        extra("net/minecraft/item/ItemTool", new Extra("(FLnet/minecraft/item/Item$ToolMaterial;Ljava/util/Set;)V", "(Lnet/minecraft/item/Item$ToolMaterial;Ljava/util/Set;)V", 1, null, false));
    }

    static final String PACKAGE = "com/michaelsebero/portium/mods107/gen/";

    /** The name of the copy of templates (the last one's name) for a game class. */
    static String nameFor(String gameClass, String template) {
        return PACKAGE + gameClass.substring(gameClass.lastIndexOf('/') + 1) + "$" + template.substring(template.lastIndexOf('/') + 1);
    }

    /** The game class's final methods (its own and inherited, not private), as name+descriptor. */
    private static Set<String> finalMethods(Class<?> type) {
        Set<String> finals = new HashSet<>();
        for (Class<?> each = type; each != null; each = each.getSuperclass()) {
            for (java.lang.reflect.Method method : each.getDeclaredMethods()) {
                int access = method.getModifiers();
                if (java.lang.reflect.Modifier.isFinal(access) && !java.lang.reflect.Modifier.isPrivate(access) && !java.lang.reflect.Modifier.isStatic(access)) {
                    finals.add(method.getName() + Type.getMethodDescriptor(method));
                }
            }
        }
        return finals;
    }

    static byte[] make(String name, String superName, Class<?> superClass, List<String> templates, ClassLoader game) throws IOException {
        ClassNode out = new ClassNode();
        out.version = Opcodes.V1_8;
        out.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER | Opcodes.ACC_ABSTRACT;
        out.name = name;
        out.superName = superName;
        Set<String> templateNames = new HashSet<>(templates);
        templateNames.remove("-state");
        Set<String> have = new HashSet<>();
        Set<String> finals = finalMethods(superClass);
        // Earlier templates' methods a later template's super call reaches (by "name+desc"), under their private names.
        java.util.Map<String, String> previous = new java.util.HashMap<>();
        List<MethodNode> superCopies = new java.util.ArrayList<>();
        for (String template : templates) {
            if (template.equals("-state")) {
                // The metadata property and what goes with it are left out of what's been gathered (the game class has its own states).
                // By their readable names in a development game, their SRG ids in a production one.
                out.methods.removeIf(m -> ((m.name.equals("createBlockState") || m.name.equals("func_180661_e")) && m.desc.equals("()Lnet/minecraft/block/state/BlockStateContainer;"))
                        || ((m.name.equals("getMetaFromState") || m.name.equals("func_176201_c")) && m.desc.equals("(Lnet/minecraft/block/state/IBlockState;)I"))
                        || ((m.name.equals("getStateFromMeta") || m.name.equals("func_176203_a")) && m.desc.equals("(I)Lnet/minecraft/block/state/IBlockState;"))
                        || m.name.equals("portium$initState"));
                MethodNode empty = new MethodNode(Opcodes.ACC_PUBLIC, "portium$initState", "()V", null, null);
                empty.instructions.add(new InsnNode(Opcodes.RETURN));
                empty.maxStack = 0;
                empty.maxLocals = 1;
                out.methods.add(empty);
                have.add("portium$initState()V");
                for (String id : new String[]{"createBlockState", "func_180661_e"}) have.remove(id + "()Lnet/minecraft/block/state/BlockStateContainer;");
                for (String id : new String[]{"getMetaFromState", "func_176201_c"}) have.remove(id + "(Lnet/minecraft/block/state/IBlockState;)I");
                for (String id : new String[]{"getStateFromMeta", "func_176203_a"}) have.remove(id + "(I)Lnet/minecraft/block/state/IBlockState;");
                continue;
            }
            ClassNode node = new ClassNode();
            try (InputStream in = game.getResourceAsStream(template + ".class")) {
                if (in == null) throw new IOException("No template " + template);
                new ClassReader(in).accept(node, ClassReader.EXPAND_FRAMES);
            }
            for (String face : node.interfaces) if (!out.interfaces.contains(face)) out.interfaces.add(face);
            for (FieldNode field : node.fields) out.fields.add(field);
            // super.x() in this template: an earlier template's x (kept under its own private name), else the game class's.
            for (MethodNode method : node.methods) {
                for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                    if (!(insn instanceof MethodInsnNode) || insn.getOpcode() != Opcodes.INVOKESPECIAL) continue;
                    MethodInsnNode call = (MethodInsnNode) insn;
                    if (!templateNames.contains(call.owner) || call.owner.equals(template) || call.name.equals("<init>")) continue;
                    String key = call.name + call.desc;
                    if (!have.contains(key)) {
                        call.owner = superName;
                        continue;
                    }
                    String kept = previous.get(key);
                    if (kept == null) {
                        for (MethodNode earlier : out.methods) {
                            if (!(earlier.name + earlier.desc).equals(key) || (earlier.access & Opcodes.ACC_ABSTRACT) != 0) continue;
                            kept = "portium$super$" + (previous.size() + 1) + "$" + earlier.name;
                            MethodNode copy = new MethodNode(Opcodes.ASM5, (earlier.access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PRIVATE,
                                    kept, earlier.desc, earlier.signature, earlier.exceptions == null ? null : earlier.exceptions.toArray(new String[0]));
                            earlier.accept(copy);
                            copy.name = kept;
                            superCopies.add(copy);
                            break;
                        }
                        if (kept == null) {
                            call.owner = superName;
                            continue;
                        }
                        previous.put(key, kept);
                    }
                    call.name = kept;
                }
            }
            for (MethodNode method : node.methods) {
                if (method.name.equals("<init>") || method.name.equals("<clinit>")) continue;
                String key = method.name + method.desc;
                // A final method of the game class can't be overridden (VerifyError). In a production game a template's
                // 1.7.10 bridge can have the very id of one (EntityZombie's setSize is func_70105_a): that's the method itself.
                if (finals.contains(key)) continue;
                if (!have.add(key)) {
                    // A later template's method replaces an earlier one's.
                    out.methods.removeIf(each -> (each.name + each.desc).equals(key));
                }
                out.methods.add(method);
            }
        }
        out.methods.addAll(superCopies);
        // Constructors: the game class's, then the adapter's set-up.
        for (Constructor<?> ctor : superClass.getDeclaredConstructors()) {
            if (!Modifier.isPublic(ctor.getModifiers()) && !Modifier.isProtected(ctor.getModifiers())) continue;
            String desc = Type.getConstructorDescriptor(ctor);
            boolean replaced = false;
            for (Extra extra : EXTRA_CONSTRUCTORS.getOrDefault(superName, java.util.Collections.emptyList())) replaced |= extra.desc.equals(desc);
            if (replaced) continue;
            MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", desc, null, null);
            init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            int slot = 1;
            for (Type argument : Type.getArgumentTypes(desc)) {
                init.instructions.add(new VarInsnNode(argument.getOpcode(Opcodes.ILOAD), slot));
                slot += argument.getSize();
            }
            init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, superName, "<init>", desc, false));
            if (have.contains("portium$initMaterial()V")) {
                init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                init.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, name, "portium$initMaterial", "()V", false));
            }
            if (have.contains("portium$initState()V")) {
                init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                init.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, name, "portium$initState", "()V", false));
            }
            if (have.contains("portium$initAfter()V")) {
                init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                init.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, name, "portium$initAfter", "()V", false));
            }
            init.instructions.add(new InsnNode(Opcodes.RETURN));
            init.maxStack = slot + 1;
            init.maxLocals = slot;
            out.methods.add(init);
        }
        // 1.7.10 constructors the game class doesn't have: the arguments become the ones it does.
        for (Extra extra : EXTRA_CONSTRUCTORS.getOrDefault(superName, java.util.Collections.emptyList())) {
            MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", extra.desc, null, null);
            init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            Type[] given = Type.getArgumentTypes(extra.desc);
            int slot = 1;
            int passed = Type.getArgumentTypes(extra.superDesc).length - extra.constants.length - (extra.derived != null ? 1 : 0) + extra.dropFirst;
            for (int index = 0; index < given.length; index++) {
                Type argument = given[index];
                boolean take = extra.all ? true : index >= extra.dropFirst && index < passed;
                if (take) init.instructions.add(new VarInsnNode(argument.getOpcode(Opcodes.ILOAD), slot));
                if (take && !extra.all && extra.helper != null && index == passed - 1) {
                    init.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, extra.helper[0], extra.helper[1], extra.helper[2], false));
                }
                slot += argument.getSize();
            }
            if (extra.derived != null) {
                init.instructions.add(new InsnNode(Opcodes.DUP));
                init.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, extra.derived[0], extra.derived[1], extra.derived[2], false));
            }
            for (float constant : extra.constants) init.instructions.add(new org.objectweb.asm.tree.LdcInsnNode(constant));
            if (extra.all && extra.helper != null) init.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, extra.helper[0], extra.helper[1], extra.helper[2], false));
            init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, superName, "<init>", extra.superDesc, false));
            if (have.contains("portium$initMaterial()V")) {
                init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                init.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, name, "portium$initMaterial", "()V", false));
            }
            if (have.contains("portium$initState()V")) {
                init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                init.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, name, "portium$initState", "()V", false));
            }
            if (have.contains("portium$initAfter()V")) {
                init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                init.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, name, "portium$initAfter", "()V", false));
            }
            init.instructions.add(new InsnNode(Opcodes.RETURN));
            init.maxStack = slot + 2;
            init.maxLocals = slot;
            out.methods.add(init);
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        out.accept(new ClassRemapper(writer, new Remapper() {
            @Override
            public String map(String type) {
                return templateNames.contains(type) ? name : type;
            }
        }));
        return writer.toByteArray();
    }

    private TraitCopy107() {}
}
