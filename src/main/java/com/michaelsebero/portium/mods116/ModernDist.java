package com.michaelsebero.portium.mods116;

import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.Type;

import javax.annotation.Nullable;
import java.util.List;

/**
 * What Forge 1.13's runtime dist cleaner does to classes as they load: members marked {@code @OnlyIn} another side
 * than this one are removed, as are interfaces marked so through {@code _interface}, and a class marked so can't load.
 * 1.13 mods count on it as 1.12 mods count on {@code @SideOnly}: a client-only method referring to client classes,
 * say, never reaches a dedicated server.
 */
final class ModernDist {

    private static final String ONLY_IN = "Lnet/minecraftforge/api/distmarker/OnlyIn;";
    private static final String ONLY_INS = "Lnet/minecraftforge/api/distmarker/OnlyIns;";

    static void clean(ClassNode node, String dist) {
        String classDist = dist(node.visibleAnnotations);
        if (classDist == null) classDist = dist(node.invisibleAnnotations);
        if (classDist != null && !classDist.equals(dist)) {
            throw new RuntimeException("Attempted to load class " + node.name + " for invalid dist " + dist);
        }
        cleanInterfaces(node, node.visibleAnnotations, dist);
        cleanInterfaces(node, node.invisibleAnnotations, dist);
        node.fields.removeIf(field -> wrongDist(field.visibleAnnotations, field.invisibleAnnotations, dist));
        node.methods.removeIf(method -> wrongDist(method.visibleAnnotations, method.invisibleAnnotations, dist));
    }

    private static boolean wrongDist(@Nullable List<AnnotationNode> visible, @Nullable List<AnnotationNode> invisible, String dist) {
        String marked = dist(visible);
        if (marked == null) marked = dist(invisible);
        return marked != null && !marked.equals(dist);
    }

    /** The side an {@code @OnlyIn} among these marks for the member itself, or null if none does. */
    @Nullable
    private static String dist(@Nullable List<AnnotationNode> annotations) {
        if (annotations == null) return null;
        for (AnnotationNode annotation : annotations) {
            if (ONLY_IN.equals(annotation.desc) && interfaceOf(annotation) == null) return value(annotation);
        }
        return null;
    }

    private static void cleanInterfaces(ClassNode node, @Nullable List<AnnotationNode> annotations, String dist) {
        if (annotations == null) return;
        for (AnnotationNode annotation : annotations) {
            if (ONLY_IN.equals(annotation.desc)) {
                removeInterface(node, annotation, dist);
            } else if (ONLY_INS.equals(annotation.desc) && annotation.values != null) {
                for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
                    if (!"value".equals(annotation.values.get(i))) continue;
                    for (Object each : (List<?>) annotation.values.get(i + 1)) removeInterface(node, (AnnotationNode) each, dist);
                }
            }
        }
    }

    private static void removeInterface(ClassNode node, AnnotationNode annotation, String dist) {
        Type type = interfaceOf(annotation);
        String marked = value(annotation);
        if (type != null && marked != null && !marked.equals(dist)) node.interfaces.remove(type.getInternalName());
    }

    @Nullable
    private static Type interfaceOf(AnnotationNode annotation) {
        if (annotation.values == null) return null;
        for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
            if ("_interface".equals(annotation.values.get(i))) return (Type) annotation.values.get(i + 1);
        }
        return null;
    }

    @Nullable
    private static String value(AnnotationNode annotation) {
        if (annotation.values == null) return null;
        for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
            if ("value".equals(annotation.values.get(i))) return ((String[]) annotation.values.get(i + 1))[1];
        }
        return null;
    }

    private ModernDist() {}

    /**
     * On a dedicated server, makes methods that use client classes and wouldn't pass the JVM's verifier there throw
     * instead. A real server has no client classes either, but 1.16 code often hands them on as interfaces the verifier
     * doesn't check (a client world as an {@code IWorld}); renamed to 1.12's classes (its {@code World}), the verifier
     * would load the client class to check it, and fail the whole class. Such a method only runs on a client anyway.
     */
    static void stubClientCode(ClassNode node, ModernRedirects.Hierarchy hierarchy) {
        for (int i = 0; i < node.methods.size(); i++) {
            MethodNode method = node.methods.get(i);
            if (method.instructions.size() == 0 || !usesClientClasses(node.name, method, hierarchy)) continue;
            if (verifies(node, method, hierarchy)) continue;
            // First only the instructions that touch client classes are made to throw: the rest of the method (an
            // entity's tick, whose particles are drawn behind world.isRemote) still runs on a server, as on 1.16's.
            // A method whose own descriptor names client classes takes client values in: only the whole stub is safe.
            if (descNamesClient(method.desc, hierarchy)) {
                stub(method, node.name + "." + method.name + " is client code");
                continue;
            }
            MethodNode isolated = new MethodNode(method.access, method.name, method.desc, method.signature,
                    method.exceptions == null ? null : method.exceptions.toArray(new String[0]));
            method.accept(isolated);
            boolean isolatedSafely = isolateClientCode(node.name, isolated, node.name + "." + method.name + " reached client code", hierarchy);
            if (isolatedSafely && verifies(node, isolated, hierarchy)) {
                node.methods.set(i, isolated);
                continue;
            }
            stub(method, node.name + "." + method.name + " is client code");
        }
    }

    /** Whether one instruction names a client class (as its owner, in its descriptor, or as its type). */
    private static boolean clientInstruction(String self, org.objectweb.asm.tree.AbstractInsnNode insn, ModernRedirects.Hierarchy hierarchy) {
        String owner = null;
        String desc = null;
        if (insn instanceof org.objectweb.asm.tree.MethodInsnNode) {
            owner = ((org.objectweb.asm.tree.MethodInsnNode) insn).owner;
            desc = ((org.objectweb.asm.tree.MethodInsnNode) insn).desc;
        } else if (insn instanceof org.objectweb.asm.tree.FieldInsnNode) {
            owner = ((org.objectweb.asm.tree.FieldInsnNode) insn).owner;
            desc = ((org.objectweb.asm.tree.FieldInsnNode) insn).desc;
        } else if (insn instanceof org.objectweb.asm.tree.TypeInsnNode) {
            owner = ((org.objectweb.asm.tree.TypeInsnNode) insn).desc;
        } else if (insn instanceof org.objectweb.asm.tree.LdcInsnNode && ((org.objectweb.asm.tree.LdcInsnNode) insn).cst instanceof Type) {
            owner = ((Type) ((org.objectweb.asm.tree.LdcInsnNode) insn).cst).getInternalName();
        } else if (insn instanceof org.objectweb.asm.tree.InvokeDynamicInsnNode) {
            desc = ((org.objectweb.asm.tree.InvokeDynamicInsnNode) insn).desc;
        } else if (insn instanceof org.objectweb.asm.tree.MultiANewArrayInsnNode) {
            desc = ((org.objectweb.asm.tree.MultiANewArrayInsnNode) insn).desc;
        }
        if (owner != null && (owner.equals(self) || COMMON.contains(owner))) owner = null;
        if (owner != null && isClient(owner, hierarchy)) return true;
        return descNamesClient(desc, hierarchy);
    }

    /**
     * Replaces each client instruction with: its operands dropped, a call that throws, and a default of the type it
     * would have left (null, zero, nothing), so the code after it stays reachable and the method's stack-map frames
     * still fit (the classes are written with their original frames). Client types in those frames become their
     * nearest supertype that isn't a client class, so the JVM never loads one to check a value passed on.
     */
    private static boolean isolateClientCode(String self, MethodNode method, String message, ModernRedirects.Hierarchy hierarchy) {
        boolean replacedNew = false;
        boolean uninitializedInFrames = false;
        // A constructor call that goes takes its NEW with it (the object would stay uninitialized otherwise); one with
        // no NEW of its own (a constructor's super() or this()) can't go at all.
        java.util.Set<org.objectweb.asm.tree.AbstractInsnNode> forced = new java.util.HashSet<>();
        for (org.objectweb.asm.tree.AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn.getOpcode() != org.objectweb.asm.Opcodes.INVOKESPECIAL || !"<init>".equals(((org.objectweb.asm.tree.MethodInsnNode) insn).name)
                    || !clientInstruction(self, insn, hierarchy)) continue;
            org.objectweb.asm.tree.AbstractInsnNode made = matchingNew((org.objectweb.asm.tree.MethodInsnNode) insn);
            if (made == null) return false;
            forced.add(made);
        }
        org.objectweb.asm.tree.AbstractInsnNode next;
        for (org.objectweb.asm.tree.AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = next) {
            next = insn.getNext();
            if (insn instanceof org.objectweb.asm.tree.FrameNode) {
                org.objectweb.asm.tree.FrameNode frame = (org.objectweb.asm.tree.FrameNode) insn;
                // An uninitialized object (its NEW's label) in a frame: if that NEW is replaced, the frame names nothing.
                if (frame.local != null) for (Object entry : frame.local) uninitializedInFrames |= entry instanceof org.objectweb.asm.tree.LabelNode;
                if (frame.stack != null) for (Object entry : frame.stack) uninitializedInFrames |= entry instanceof org.objectweb.asm.tree.LabelNode;
                if (frame.local != null) frame.local.replaceAll(entry -> commonType(entry, hierarchy));
                if (frame.stack != null) frame.stack.replaceAll(entry -> commonType(entry, hierarchy));
                continue;
            }
            if (!forced.contains(insn) && !clientInstruction(self, insn, hierarchy)) continue;
            replacedNew |= insn.getOpcode() == org.objectweb.asm.Opcodes.NEW;
            org.objectweb.asm.tree.InsnList replacement = new org.objectweb.asm.tree.InsnList();
            for (int size : operandSizes(insn)) replacement.add(new org.objectweb.asm.tree.InsnNode(size == 2 ? org.objectweb.asm.Opcodes.POP2 : org.objectweb.asm.Opcodes.POP));
            replacement.add(new org.objectweb.asm.tree.LdcInsnNode(message));
            replacement.add(new org.objectweb.asm.tree.MethodInsnNode(org.objectweb.asm.Opcodes.INVOKESTATIC, "com/michaelsebero/portium/util/SideSafe", "clientCode",
                    "(Ljava/lang/String;)V", false));
            Type result = resultType(insn);
            if (result != null) replacement.add(new org.objectweb.asm.tree.InsnNode(defaultOf(result)));
            method.instructions.insertBefore(insn, replacement);
            method.instructions.remove(insn);
        }
        method.maxStack = Math.max(method.maxStack, 3);
        return !(replacedNew && uninitializedInFrames);
    }

    /** The NEW a constructor call initializes (nested ones of the same class skipped), or null if there's none. */
    @Nullable
    private static org.objectweb.asm.tree.AbstractInsnNode matchingNew(org.objectweb.asm.tree.MethodInsnNode init) {
        int depth = 0;
        for (org.objectweb.asm.tree.AbstractInsnNode insn = init.getPrevious(); insn != null; insn = insn.getPrevious()) {
            if (insn.getOpcode() == org.objectweb.asm.Opcodes.INVOKESPECIAL && "<init>".equals(((org.objectweb.asm.tree.MethodInsnNode) insn).name)
                    && ((org.objectweb.asm.tree.MethodInsnNode) insn).owner.equals(init.owner)) {
                depth++;
            } else if (insn.getOpcode() == org.objectweb.asm.Opcodes.NEW && ((org.objectweb.asm.tree.TypeInsnNode) insn).desc.equals(init.owner)) {
                if (depth == 0) return insn;
                depth--;
            }
        }
        return null;
    }

    /** A frame entry with a client class (or an array of one) as its nearest supertype that isn't. */
    private static Object commonType(Object entry, ModernRedirects.Hierarchy hierarchy) {
        if (!(entry instanceof String)) return entry;
        String type = (String) entry;
        if (type.startsWith("[")) return isClient(type, hierarchy) ? "java/lang/Object" : type;
        String current = type;
        while (current != null && isClient(current, hierarchy)) {
            String[] supertypes = hierarchy.supertypes(current);
            current = supertypes.length == 0 ? null : supertypes[0];
        }
        return current == null ? "java/lang/Object" : current;
    }

    /** The type of the value an instruction leaves on the stack, or null for none. */
    @Nullable
    private static Type resultType(org.objectweb.asm.tree.AbstractInsnNode insn) {
        int opcode = insn.getOpcode();
        if (insn instanceof org.objectweb.asm.tree.MethodInsnNode) {
            Type type = Type.getReturnType(((org.objectweb.asm.tree.MethodInsnNode) insn).desc);
            return type.getSort() == Type.VOID ? null : type;
        }
        if (insn instanceof org.objectweb.asm.tree.InvokeDynamicInsnNode) {
            Type type = Type.getReturnType(((org.objectweb.asm.tree.InvokeDynamicInsnNode) insn).desc);
            return type.getSort() == Type.VOID ? null : type;
        }
        if (insn instanceof org.objectweb.asm.tree.FieldInsnNode) {
            return opcode == org.objectweb.asm.Opcodes.GETFIELD || opcode == org.objectweb.asm.Opcodes.GETSTATIC
                    ? Type.getType(((org.objectweb.asm.tree.FieldInsnNode) insn).desc) : null;
        }
        if (opcode == org.objectweb.asm.Opcodes.INSTANCEOF) return Type.INT_TYPE;
        return Type.getObjectType("java/lang/Object");
    }

    private static int defaultOf(Type type) {
        switch (type.getSort()) {
            case Type.LONG: return org.objectweb.asm.Opcodes.LCONST_0;
            case Type.FLOAT: return org.objectweb.asm.Opcodes.FCONST_0;
            case Type.DOUBLE: return org.objectweb.asm.Opcodes.DCONST_0;
            case Type.OBJECT: case Type.ARRAY: return org.objectweb.asm.Opcodes.ACONST_NULL;
            default: return org.objectweb.asm.Opcodes.ICONST_0;
        }
    }

    /** The sizes of the stack values an instruction takes, topmost first. */
    private static int[] operandSizes(org.objectweb.asm.tree.AbstractInsnNode insn) {
        java.util.List<Integer> sizes = new java.util.ArrayList<>();
        int opcode = insn.getOpcode();
        if (insn instanceof org.objectweb.asm.tree.MethodInsnNode || insn instanceof org.objectweb.asm.tree.InvokeDynamicInsnNode) {
            String desc = insn instanceof org.objectweb.asm.tree.MethodInsnNode ? ((org.objectweb.asm.tree.MethodInsnNode) insn).desc
                    : ((org.objectweb.asm.tree.InvokeDynamicInsnNode) insn).desc;
            Type[] args = Type.getArgumentTypes(desc);
            for (int i = args.length - 1; i >= 0; i--) sizes.add(args[i].getSize());
            if (opcode != org.objectweb.asm.Opcodes.INVOKESTATIC && opcode != org.objectweb.asm.Opcodes.INVOKEDYNAMIC) sizes.add(1);
        } else if (insn instanceof org.objectweb.asm.tree.FieldInsnNode) {
            int value = Type.getType(((org.objectweb.asm.tree.FieldInsnNode) insn).desc).getSize();
            if (opcode == org.objectweb.asm.Opcodes.PUTSTATIC || opcode == org.objectweb.asm.Opcodes.PUTFIELD) sizes.add(value);
            if (opcode == org.objectweb.asm.Opcodes.GETFIELD || opcode == org.objectweb.asm.Opcodes.PUTFIELD) sizes.add(1);
        } else if (opcode == org.objectweb.asm.Opcodes.ANEWARRAY || opcode == org.objectweb.asm.Opcodes.CHECKCAST || opcode == org.objectweb.asm.Opcodes.INSTANCEOF) {
            sizes.add(1);
        } else if (insn instanceof org.objectweb.asm.tree.MultiANewArrayInsnNode) {
            for (int i = 0; i < ((org.objectweb.asm.tree.MultiANewArrayInsnNode) insn).dims; i++) sizes.add(1);
        }
        int[] out = new int[sizes.size()];
        for (int i = 0; i < out.length; i++) out[i] = sizes.get(i);
        return out;
    }

    private static boolean usesClientClasses(String self, MethodNode method, ModernRedirects.Hierarchy hierarchy) {
        for (org.objectweb.asm.tree.AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            String owner = null;
            String desc = null;
            if (insn instanceof org.objectweb.asm.tree.MethodInsnNode) {
                owner = ((org.objectweb.asm.tree.MethodInsnNode) insn).owner;
                desc = ((org.objectweb.asm.tree.MethodInsnNode) insn).desc;
            } else if (insn instanceof org.objectweb.asm.tree.FieldInsnNode) {
                owner = ((org.objectweb.asm.tree.FieldInsnNode) insn).owner;
                desc = ((org.objectweb.asm.tree.FieldInsnNode) insn).desc;
            } else if (insn instanceof org.objectweb.asm.tree.TypeInsnNode) {
                owner = ((org.objectweb.asm.tree.TypeInsnNode) insn).desc;
            }
            if (owner != null && (owner.equals(self) || COMMON.contains(owner))) owner = null;
            if (descNamesClient(desc, hierarchy)) return true;
            if (owner != null && isClient(owner, hierarchy)) return true;
        }
        return false;
    }

    private static final String CLIENT = "net/minecraft/client/";

    /**
     * Whether a class (internal name, or an array of one) can only load on a client: Minecraft's client package (but
     * the classes both sides use), or a class marked {@code @OnlyIn(CLIENT)} itself or above it (Forge's client
     * events, which aren't in Minecraft's package).
     */
    static boolean isClient(@Nullable String type, ModernRedirects.Hierarchy hierarchy) {
        if (type == null) return false;
        String element = type.startsWith("[") ? type.replaceFirst("^\\[+", "") : type;
        if (element.startsWith("[")) return false;
        if (element.startsWith("L") && element.endsWith(";")) element = element.substring(1, element.length() - 1);
        if (element.length() <= 1) return false;
        if (COMMON.contains(element)) return false;
        if (element.startsWith(CLIENT)) return true;
        return hierarchy.clientOnly(element);
    }

    /** Whether a method or field descriptor names a client class. */
    static boolean descNamesClient(@Nullable String desc, ModernRedirects.Hierarchy hierarchy) {
        if (desc == null) return false;
        Type type = Type.getType(desc);
        if (type.getSort() == Type.METHOD) {
            for (Type argument : type.getArgumentTypes()) if (typeIsClient(argument, hierarchy)) return true;
            return typeIsClient(type.getReturnType(), hierarchy);
        }
        return typeIsClient(type, hierarchy);
    }

    private static boolean typeIsClient(Type type, ModernRedirects.Hierarchy hierarchy) {
        while (type.getSort() == Type.ARRAY) type = type.getElementType();
        return type.getSort() == Type.OBJECT && isClient(type.getInternalName(), hierarchy);
    }
    /** 1.16 classes in the client package that both sides use (the server's recipes and loot load through them). */
    private static final java.util.Set<String> COMMON = new java.util.HashSet<>(java.util.Arrays.asList(
            "net/minecraft/client/resources/ReloadListener", "net/minecraft/client/resources/JsonReloadListener"));
    private static final java.util.regex.Pattern COMMON_IN_DESC = java.util.regex.Pattern.compile(
            "Lnet/minecraft/client/resources/(Json)?ReloadListener;");

    /** Whether the JVM's verifier would pass the method, answering type questions from class files, loading nothing. */
    private static boolean verifies(ClassNode node, MethodNode method, ModernRedirects.Hierarchy hierarchy) {
        java.util.List<Type> interfaces = new java.util.ArrayList<>();
        for (String type : node.interfaces) interfaces.add(Type.getObjectType(type));
        boolean isInterface = (node.access & org.objectweb.asm.Opcodes.ACC_INTERFACE) != 0;
        Type self = Type.getObjectType(node.name);
        Type superType = node.superName == null ? null : Type.getObjectType(node.superName);
        try {
            new org.objectweb.asm.tree.analysis.Analyzer<>(new HierarchyVerifier(self, superType, interfaces, isInterface, hierarchy)).analyze(node.name, method);
            return true;
        } catch (Exception | LinkageError e) {
            if (DEBUG) org.apache.logging.log4j.LogManager.getLogger("Portium/1.16.5").info("dist: {}.{} doesn't verify: {} at {}", node.name, method.name, e.toString(), java.util.Arrays.toString(java.util.Arrays.copyOf(e.getStackTrace(), Math.min(6, e.getStackTrace().length))));
            return false;
        }
    }

    /** -Dportium.dist.debug=true: why a method using client classes was stubbed whole. */
    private static final boolean DEBUG = Boolean.getBoolean("portium.dist.debug");

    /** ASM's verifier with the class loader's view of classes (their supertypes, read from their files). */
    private static final class HierarchyVerifier extends org.objectweb.asm.tree.analysis.SimpleVerifier {

        private static final Type OBJECT = Type.getObjectType("java/lang/Object");
        private final Type self;
        private final Type superType;
        private final boolean selfIsInterface;
        private final ModernRedirects.Hierarchy hierarchy;

        HierarchyVerifier(Type self, Type superType, java.util.List<Type> interfaces, boolean isInterface, ModernRedirects.Hierarchy hierarchy) {
            // With the API version: ASM 6+'s versionless constructor refuses subclasses (IllegalStateException), which
            // under Cleanroom's ASM made every check here fail and every method using a client class a stub.
            super(org.objectweb.asm.Opcodes.ASM5, self, superType, interfaces, isInterface);
            this.self = self;
            this.superType = superType;
            this.selfIsInterface = isInterface;
            this.hierarchy = hierarchy;
        }

        @Override
        protected boolean isInterface(Type type) {
            if (type.equals(this.self)) return this.selfIsInterface;
            if (type.getSort() != Type.OBJECT) return false;
            Boolean isInterface = this.hierarchy.isInterface(type.getInternalName());
            if (isInterface == null) throw new IllegalStateException("Unknown class " + type.getInternalName());
            return isInterface;
        }

        @Override
        protected Type getSuperClass(Type type) {
            if (type.equals(this.self)) return this.superType;
            if (type.getSort() != Type.OBJECT) return OBJECT;
            String[] supertypes = this.hierarchy.supertypes(type.getInternalName());
            if (supertypes.length == 0) {
                if ("java/lang/Object".equals(type.getInternalName())) return null;
                throw new IllegalStateException("Unknown class " + type.getInternalName());
            }
            return supertypes[0] == null ? null : Type.getObjectType(supertypes[0]);
        }

        @Override
        protected boolean isAssignableFrom(Type to, Type from) {
            if (to.equals(from) || to.equals(OBJECT)) return true;
            if (to.getSort() == Type.ARRAY || from.getSort() == Type.ARRAY) {
                if (to.getSort() != Type.ARRAY || from.getSort() != Type.ARRAY) return false;
                Type toElement = Type.getType(to.getDescriptor().substring(1));
                Type fromElement = Type.getType(from.getDescriptor().substring(1));
                if (toElement.getSort() < Type.ARRAY || fromElement.getSort() < Type.ARRAY) return toElement.equals(fromElement);
                return isAssignableFrom(toElement, fromElement);
            }
            // Where the JVM's verifier would load a class to answer, a client class can't be one of them: it loads the
            // target (to see whether it's an interface) and, for a class, the value's type (to walk its supertypes).
            // Answered from class files instead, a method passing a client event on as an Event (Portium's EventGlue)
            // verified here and then failed the whole class on a server.
            if (clientType(to)) throw new IllegalStateException("The JVM would load " + to.getInternalName());
            // The JVM takes any value for an interface.
            if (isInterface(to)) return true;
            if (clientType(from)) throw new IllegalStateException("The JVM would load " + from.getInternalName());
            for (Type current = from; current != null; current = getSuperClass(current)) {
                if (current.equals(to)) return true;
            }
            return false;
        }

        private boolean clientType(Type type) {
            return type.getSort() == Type.OBJECT && isClient(type.getInternalName(), this.hierarchy);
        }

        @Override
        protected Class<?> getClass(Type type) {
            throw new IllegalStateException("Verifying loads no classes");
        }
    }

    /** Replaces a method's code with throwing an {@code IllegalStateException}. */
    private static void stub(MethodNode method, String message) {
        method.instructions.clear();
        method.tryCatchBlocks.clear();
        if (method.localVariables != null) method.localVariables.clear();
        method.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(org.objectweb.asm.Opcodes.NEW, "java/lang/IllegalStateException"));
        method.instructions.add(new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.DUP));
        method.instructions.add(new org.objectweb.asm.tree.LdcInsnNode(message));
        method.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(org.objectweb.asm.Opcodes.INVOKESPECIAL, "java/lang/IllegalStateException", "<init>",
                "(Ljava/lang/String;)V", false));
        method.instructions.add(new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.ATHROW));
        method.maxStack = Math.max(method.maxStack, 3);
    }
}
