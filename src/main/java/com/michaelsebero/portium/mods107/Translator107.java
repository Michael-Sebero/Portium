package com.michaelsebero.portium.mods107;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Makes a 1.7.10 mod's class a 1.12 one: classes renamed ({@link Classes107}), members named as 1.12 names them
 * ({@link Names107}), members 1.12 has differently redirected ({@link Redirects107}); and what is still missing in 1.12 afterwards is
 * reported ({@link Report107}), since it fails only when the code runs.
 */
final class Translator107 {

    private final ClassLoader game;
    private final Set<String> modClasses;
    private java.util.function.Function<String, byte[]> raw = name -> null;
    private final Map<String, String> supers = new HashMap<>();
    private final Map<String, Boolean> exists = new HashMap<>();
    /** Interfaces a mod's class is given here (by its name). */
    private final Map<String, List<String>> addedInterfaces = new java.util.concurrent.ConcurrentHashMap<>();
    /** The copies of adapters made for game classes: name -> {the game class's internal name, the class, the templates}. */
    private final Map<String, Object[]> generated = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<String, Class<?>> loaded = new HashMap<>();

    Translator107(ClassLoader game, Set<String> modClasses) {
        this.game = game;
        this.modClasses = modClasses;
    }

    void setRaw(java.util.function.Function<String, byte[]> raw) {
        this.raw = raw;
    }

    /** The superclass of a mod's class, from its bytes. */
    private String superOf(String modClass) {
        return this.supers.computeIfAbsent(modClass, name -> {
            byte[] bytes = this.raw.apply(name);
            return bytes == null ? "java/lang/Object" : new ClassReader(bytes).getSuperName();
        });
    }

    /**
     * The name 1.12 has for a method the mod calls or declares by its 1.7.10 id: its readable name (in the development environment) where a
     * 1.12 method of that name takes the same parameters, else the id as it is (1.12's own member of that id, or a method of Portium's adapter).
     */
    private String methodName(String owner, String name, String desc) {
        if (!name.startsWith("func_")) return name;
        String readable = Names107.readable(name);
        if (readable == null) return name;
        // The classes whose methods it could be: the game class (or its adapter) the mod's classes stand on, its superclasses, and the interfaces of
        // all of them and of the mod's classes on the way.
        java.util.LinkedHashSet<Class<?>> types = new java.util.LinkedHashSet<>();
        String start = owner;
        while (this.modClasses.contains(start)) {
            byte[] bytes = this.raw.apply(start);
            for (String face : this.addedInterfaces.getOrDefault(start, java.util.Collections.emptyList())) {
                Class<?> loaded = load(face);
                if (loaded != null) types.add(loaded);
            }
            if (bytes != null) {
                for (String face : new ClassReader(bytes).getInterfaces()) {
                    if (this.modClasses.contains(face)) continue;
                    Class<?> loaded = load(Classes107.map(face, this::existsIn112));
                    if (loaded != null) types.add(loaded);
                }
            }
            start = superOf(start);
        }
        String adapter = adapterFor(start);
        Class<?> type = load(adapter != null ? adapter : Classes107.map(start, this::existsIn112));
        if (type == null && types.isEmpty()) return name;
        for (Class<?> each = type; each != null; each = each.getSuperclass()) types.add(each);
        java.util.ArrayDeque<Class<?>> faces = new java.util.ArrayDeque<>(types);
        while (!faces.isEmpty()) {
            Class<?> each = faces.poll();
            try {
                for (Class<?> face : each.getInterfaces()) if (types.add(face)) faces.add(face);
            } catch (LinkageError ignored) {
            }
        }
        Type[] wanted = Type.getArgumentTypes(desc);
        for (Class<?> each : types) {
            try {
                for (Method candidate : each.getDeclaredMethods()) {
                    if (!candidate.getName().equals(readable) || candidate.getParameterTypes().length != wanted.length) continue;
                    boolean same = true;
                    Type[] have = Type.getArgumentTypes(Type.getMethodDescriptor(candidate));
                    for (int i = 0; i < wanted.length && same; i++) {
                        String want = wanted[i].getSort() == Type.OBJECT ? Type.getObjectType(Classes107.map(wanted[i].getInternalName(), this::existsIn112)).getDescriptor() : wanted[i].getDescriptor();
                        same = want.equals(have[i].getDescriptor());
                    }
                    if (same) return readable;
                }
            } catch (LinkageError e) {
                if (LINKAGE_LOGGED.add(each.getName())) org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").warn("Couldn't read the methods of {}: {}", each.getName(), e.toString());
            }
        }
        return name;
    }

    private static final Set<String> LINKAGE_LOGGED = java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<>());

    /**
     * The name 1.12 has for a field of a class by its 1.7.10 id: its readable name (in the development environment) where the class has a field of that
     * name, else the id (1.12's own, or a field of one of Portium's stand-ins, which are named by id).
     */
    private String fieldName(String owner, String name) {
        String readable = Names107.member(name);
        if (readable.equals(name)) return name;
        String start = owner;
        while (this.modClasses.contains(start)) start = superOf(start);
        String adapter = adapterFor(start);
        Class<?> type = load(adapter != null ? adapter : Classes107.map(start, this::existsIn112));
        if (type == null) return readable;
        try {
            for (Class<?> each = type; each != null; each = each.getSuperclass()) {
                for (Field field : each.getDeclaredFields()) if (field.getName().equals(readable)) return readable;
                for (Class<?> face : each.getInterfaces()) {
                    for (Field field : face.getFields()) if (field.getName().equals(readable)) return readable;
                }
            }
        } catch (LinkageError e) {
            return readable;
        }
        return name;
    }

    /** What a mod class extending this game class (by its 1.7.10 name) extends in its place, or null: Portium's adapter, or a copy of it made for the class. */
    private String adapterFor(String raw) {
        String direct = Redirects107.ADAPTED.get(raw);
        if (direct != null) return direct;
        if (raw == null || raw.startsWith("java/") || this.modClasses.contains(raw)) return null;
        // Already Portium's (an adapter, or a copy of one): it is what it is.
        if (raw.startsWith("com/michaelsebero/portium/")) return raw;
        for (Map.Entry<String, String[]> trait : Redirects107.TRAITS.entrySet()) {
            Class<?> root = load(Classes107.map(trait.getKey(), this::existsIn112));
            Class<?> type = load(Classes107.map(raw, this::existsIn112));
            if (root == null || type == null || !root.isAssignableFrom(type)) continue;
            String[] templates = trait.getValue();
            String last = templates[0];
            for (String template : templates) if (!template.startsWith("-")) last = template;
            String name = TraitCopy107.nameFor(raw, last);
            this.generated.computeIfAbsent(name, key -> new Object[]{Type.getInternalName(type), type, templates});
            return name;
        }
        return null;
    }

    Set<String> generatedNames() {
        return new java.util.TreeSet<>(this.generated.keySet());
    }

    boolean hasGenerated(String internal) {
        return this.generated.containsKey(internal);
    }

    byte[] generate(String internal) throws java.io.IOException {
        Object[] spec = this.generated.get(internal);
        return TraitCopy107.make(internal, (String) spec[0], (Class<?>) spec[1], java.util.Arrays.asList((String[]) spec[2]), this.game);
    }

    private boolean existsIn112(String internal) {
        return this.exists.computeIfAbsent(internal, name -> this.game.getResource(name + ".class") != null);
    }

    byte[] translate(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.EXPAND_FRAMES);
        if (SERVER) stripClientMembers(node);
        String adapter = adapterFor(node.superName);
        if (adapter != null) {
            String original = node.superName;
            node.superName = adapter;
            for (MethodNode method : node.methods) {
                // Super calls go to the adapter; a new object of the game class (new EntityItem(...) in a class that
                // extends it, Witchery's waystone) keeps its own constructor.
                java.util.ArrayDeque<String> made = new java.util.ArrayDeque<>();
                for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                    if (insn.getOpcode() == Opcodes.NEW) {
                        made.push(((TypeInsnNode) insn).desc);
                        continue;
                    }
                    if (!(insn instanceof MethodInsnNode) || insn.getOpcode() != Opcodes.INVOKESPECIAL) continue;
                    MethodInsnNode call = (MethodInsnNode) insn;
                    if (call.name.equals("<init>") && !made.isEmpty() && made.peek().equals(call.owner)) {
                        made.pop();
                        continue;
                    }
                    if (call.owner.equals(original)) call.owner = adapter;
                }
            }
        }
        actionState(node);
        chunkGenerators(node);
        interfaceDefaults(node);
        particles(node);
        particleCasts(node);
        particleArguments(node);
        guarded(node);
        inventory(node);
        recipeOutputs(node);
        worldGenerator(node);
        dataKey(node);
        eventClass(node);
        renderItemCasts(node);
        for (MethodNode method : node.methods) {
            constructors(method);
            redirect(method);
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        Remapper remapper = new Remapper() {
            @Override
            public String map(String type) {
                if (Translator107.this.modClasses.contains(type)) return type;
                return Classes107.map(type, Translator107.this::existsIn112);
            }

            @Override
            public String mapMethodName(String owner, String name, String desc) {
                return methodName(owner, name, desc);
            }

            @Override
            public String mapFieldName(String owner, String name, String desc) {
                return fieldName(owner, name);
            }
        };
        node.accept(new ClassRemapper(writer, remapper));
        return fixup(writer.toByteArray());
    }

    /**
     * {@code (RenderItem) renderManager.entityRenderMap.get(EntityItem.class)}: 1.7.10 drew dropped items with its item
     * renderer, 1.12 with another class; a cast to 1.7.10's item renderer takes Portium's (ClientShims107.asRenderItem).
     */
    private void renderItemCasts(ClassNode node) {
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn.getOpcode() != Opcodes.CHECKCAST || !"net/minecraft/client/renderer/entity/RenderItem".equals(((TypeInsnNode) insn).desc)) continue;
                MethodInsnNode cast = new MethodInsnNode(Opcodes.INVOKESTATIC, "com/michaelsebero/portium/mods107/shim/ClientShims107", "asRenderItem",
                        "(Ljava/lang/Object;)Lcom/michaelsebero/portium/mods107/adapter/RenderItem107;", false);
                method.instructions.set(insn, cast);
                insn = cast;
            }
        }
    }

    /**
     * What 1.12 Forge's EventSubscriptionTransformer (and 1.7.10 FML's own) does to every event class as it loads, which
     * 1.7.10 mods' classes (loaded here, not by the game's loader) don't go through: a public constructor without
     * arguments (the event bus makes one to find the event's listeners), the event's own listener list
     * ({@code setup}/{@code getListenerList}), and {@code isCancelable}/{@code hasResult} from its annotations. Without them
     * a mod's own events (Ars Magica 2's spell and skill events) can't be listened for.
     */
    private void eventClass(ClassNode node) {
        if ((node.access & Opcodes.ACC_INTERFACE) != 0 || node.superName == null) return;
        String root = node.superName;
        while (this.modClasses.contains(root)) root = superOf(root);
        Class<?> base = load(Classes107.map(root, this::existsIn112));
        if (base == null || !net.minecraftforge.fml.common.eventhandler.Event.class.isAssignableFrom(base)) return;
        String list = "net/minecraftforge/fml/common/eventhandler/ListenerList";
        String listDesc = "L" + list + ";";
        boolean hasSetup = false;
        boolean hasGetListenerList = false;
        boolean hasDefault = false;
        boolean hasCancelable = false;
        boolean hasResult = false;
        for (MethodNode method : node.methods) {
            if (method.name.equals("setup") && method.desc.equals("()V") && (method.access & Opcodes.ACC_PROTECTED) != 0) hasSetup = true;
            if ((method.access & Opcodes.ACC_PUBLIC) != 0) {
                if (method.name.equals("getListenerList") && method.desc.endsWith("ListenerList;")) hasGetListenerList = true;
                if (method.name.equals("isCancelable") && method.desc.equals("()Z")) hasCancelable = true;
                if (method.name.equals("hasResult") && method.desc.equals("()Z")) hasResult = true;
            }
            if (method.name.equals("<init>") && method.desc.equals("()V")) {
                hasDefault = true;
                method.access = (method.access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC;
            }
        }
        if (node.visibleAnnotations != null) {
            for (org.objectweb.asm.tree.AnnotationNode annotation : node.visibleAnnotations) {
                boolean result = annotation.desc.endsWith("eventhandler/Event$HasResult;");
                boolean cancelable = annotation.desc.endsWith("eventhandler/Cancelable;");
                if ((result && !hasResult) || (cancelable && !hasCancelable)) {
                    MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, result ? "hasResult" : "isCancelable", "()Z", null, null);
                    method.instructions.add(new InsnNode(Opcodes.ICONST_1));
                    method.instructions.add(new InsnNode(Opcodes.IRETURN));
                    node.methods.add(method);
                    if (result) hasResult = true;
                    else hasCancelable = true;
                }
            }
        }
        if (hasSetup && hasGetListenerList) return;
        node.fields.add(new org.objectweb.asm.tree.FieldNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "LISTENER_LIST", listDesc, null, null));
        if (!hasDefault) {
            MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
            init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, node.superName, "<init>", "()V", false));
            init.instructions.add(new InsnNode(Opcodes.RETURN));
            node.methods.add(init);
        }
        MethodNode setup = new MethodNode(Opcodes.ACC_PROTECTED, "setup", "()V", null, null);
        setup.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        setup.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, node.superName, "setup", "()V", false));
        setup.instructions.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETSTATIC, node.name, "LISTENER_LIST", listDesc));
        org.objectweb.asm.tree.LabelNode make = new org.objectweb.asm.tree.LabelNode();
        setup.instructions.add(new org.objectweb.asm.tree.JumpInsnNode(Opcodes.IFNULL, make));
        setup.instructions.add(new InsnNode(Opcodes.RETURN));
        setup.instructions.add(make);
        setup.instructions.add(new org.objectweb.asm.tree.FrameNode(Opcodes.F_NEW, 1, new Object[]{node.name}, 0, new Object[0]));
        setup.instructions.add(new TypeInsnNode(Opcodes.NEW, list));
        setup.instructions.add(new InsnNode(Opcodes.DUP));
        setup.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        setup.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, node.superName, "getListenerList", "()" + listDesc, false));
        setup.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, list, "<init>", "(" + listDesc + ")V", false));
        setup.instructions.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.PUTSTATIC, node.name, "LISTENER_LIST", listDesc));
        setup.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(setup);
        MethodNode get = new MethodNode(Opcodes.ACC_PUBLIC, "getListenerList", "()" + listDesc, null, null);
        get.instructions.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETSTATIC, node.name, "LISTENER_LIST", listDesc));
        get.instructions.add(new InsnNode(Opcodes.ARETURN));
        node.methods.add(get);
    }

    /**
     * 1.12's {@code updateEntityActionState} is final: a mod's override of it becomes {@code portium$actionState} of {@link ActionState107}, which
     * a mixin calls after it; a call of its super's becomes nothing (the game's does its work where it is).
     */
    private void actionState(ClassNode node) {
        boolean declared = false;
        for (MethodNode method : node.methods) {
            if (method.name.equals("func_70626_be") && method.desc.equals("()V")) {
                method.name = "portium$actionState";
                method.access = (method.access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC;
                declared = true;
            }
        }
        if (declared) node.interfaces.add("com/michaelsebero/portium/mods107/api/ActionState107");
        for (MethodNode method : node.methods) {
            AbstractInsnNode following;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = following) {
                following = insn.getNext();
                if (!(insn instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) insn;
                if (!call.name.equals("func_70626_be") || !call.desc.equals("()V")) continue;
                if (this.modClasses.contains(call.owner)) call.name = "portium$actionState";
                // The game's super: 1.7.10's old AI where the mob is a creature without AI (LegacyAI107), else nothing.
                else if (insn.getOpcode() == Opcodes.INVOKESPECIAL) method.instructions.set(insn, new MethodInsnNode(Opcodes.INVOKESTATIC,
                        "com/michaelsebero/portium/mods107/shim/LegacyAI107", "superActionState", "(Ljava/lang/Object;)V", false));
            }
        }
    }

    /**
     * A particle passed where 1.7.10 code takes an Entity (its particles were entities: Ars Magica 2's lightning hands
     * itself to its bolt's common part, its particle controllers make vectors of their particles). The argument (the
     * call's last, so the instruction before the call makes it) becomes the particle's stand-in entity.
     */
    private void particleArguments(ClassNode node) {
        boolean selfParticle = isParticle(node.name);
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (!(insn instanceof MethodInsnNode)) continue;
                Type[] arguments = Type.getArgumentTypes(((MethodInsnNode) insn).desc);
                if (arguments.length == 0 || !"Lnet/minecraft/entity/Entity;".equals(arguments[arguments.length - 1].getDescriptor())) continue;
                AbstractInsnNode before = insn.getPrevious();
                while (before != null && before.getOpcode() < 0) before = before.getPrevious();
                if (before == null || !makesParticle(method, before, selfParticle)) continue;
                method.instructions.insert(before, new TypeInsnNode(Opcodes.CHECKCAST, "net/minecraft/entity/Entity"));
                method.instructions.insert(before, new MethodInsnNode(Opcodes.INVOKESTATIC, "com/michaelsebero/portium/mods107/shim/ClientShims107", "particleEntity",
                        "(Ljava/lang/Object;)Ljava/lang/Object;", false));
            }
        }
    }

    /** Whether an instruction leaves a particle on the stack (by the type it names: a load of this particle, a cast, a field, a call). */
    private boolean makesParticle(MethodNode method, AbstractInsnNode insn, boolean selfParticle) {
        if (insn.getOpcode() == Opcodes.ALOAD) {
            int slot = ((org.objectweb.asm.tree.VarInsnNode) insn).var;
            if (slot == 0 && selfParticle && (method.access & Opcodes.ACC_STATIC) == 0) return true;
            if (method.localVariables != null) {
                for (org.objectweb.asm.tree.LocalVariableNode local : method.localVariables) {
                    if (local.index == slot && local.desc.startsWith("L") && isParticle(local.desc.substring(1, local.desc.length() - 1))) return true;
                }
            }
            return false;
        }
        String type = null;
        if (insn.getOpcode() == Opcodes.CHECKCAST) type = ((TypeInsnNode) insn).desc;
        else if (insn instanceof org.objectweb.asm.tree.FieldInsnNode) type = Type.getType(((org.objectweb.asm.tree.FieldInsnNode) insn).desc).getSort() == Type.OBJECT
                ? Type.getType(((org.objectweb.asm.tree.FieldInsnNode) insn).desc).getInternalName() : null;
        else if (insn instanceof MethodInsnNode) {
            Type returned = Type.getReturnType(((MethodInsnNode) insn).desc);
            type = returned.getSort() == Type.OBJECT ? returned.getInternalName() : null;
        }
        return type != null && isParticle(type);
    }

    /** Whether a class (by its 1.7.10 name) is a particle: 1.7.10's own, or a mod's that extends one. */
    private boolean isParticle(String raw) {
        String each = raw;
        for (int depth = 0; depth < 32 && each != null && this.modClasses.contains(each); depth++) each = superOf(each);
        return each != null && each.startsWith("net/minecraft/client/particle/");
    }

    /**
     * {@code ((Entity) something).isDead} where 1.7.10 kept particles among entities (a taint swarm's particles): 1.12's
     * particles aren't entities, so the cast and the read become one check that takes either.
     */
    private void particleCasts(ClassNode node) {
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn.getOpcode() != Opcodes.CHECKCAST || !"net/minecraft/entity/Entity".equals(((TypeInsnNode) insn).desc)) continue;
                AbstractInsnNode next = insn.getNext();
                while (next != null && next.getOpcode() < 0) next = next.getNext();
                if (next instanceof MethodInsnNode && next.getOpcode() == Opcodes.INVOKEVIRTUAL && "func_70106_y".equals(((MethodInsnNode) next).name)
                        && "()V".equals(((MethodInsnNode) next).desc)) {
                    // ((Entity) effectOrEntity).setDead(): a swarm's effects kept beside entities.
                    MethodInsnNode kill = new MethodInsnNode(Opcodes.INVOKESTATIC, "com/michaelsebero/portium/mods107/shim/EntityShims107", "setDeadEntityOrParticle",
                            "(Ljava/lang/Object;)V", false);
                    method.instructions.remove(next);
                    method.instructions.set(insn, kill);
                    insn = kill;
                    continue;
                }
                if (!(next instanceof FieldInsnNode) || next.getOpcode() != Opcodes.GETFIELD) continue;
                FieldInsnNode read = (FieldInsnNode) next;
                if (!"field_70128_L".equals(read.name) || !"Z".equals(read.desc)) continue;
                MethodInsnNode check = new MethodInsnNode(Opcodes.INVOKESTATIC, "com/michaelsebero/portium/mods107/shim/EntityShims107", "deadEntityOrParticle",
                        "(Ljava/lang/Object;)Z", false);
                method.instructions.remove(read);
                method.instructions.set(insn, check);
                insn = check;
            }
        }
    }

    private static final String INVENTORY = "net/minecraft/inventory/IInventory";
    private static final String SIDED = "net/minecraft/inventory/ISidedInventory";
    private static final String STACK = "Lnet/minecraft/item/ItemStack;";
    private static final String HELPERS = "com/michaelsebero/portium/mods107/shim/LegacyBlocks107";
    /** A 1.7.10 inventory's slot methods (empty is null) -> the names they take; 1.12's are added in their place, with empty as 1.12's empty stack. */
    private static final Map<String, String> SLOTS = new HashMap<>();

    static {
        SLOTS.put("func_70301_a(I)" + STACK, "portium$getStackInSlot");
        SLOTS.put("func_70298_a(II)" + STACK, "portium$decrStackSize");
        SLOTS.put("func_70304_b(I)" + STACK, "portium$removeStackFromSlot");
        SLOTS.put("func_70299_a(I" + STACK + ")V", "portium$setInventorySlotContents");
    }

    /** The interfaces a mod's class and its mod superclasses list (by their 1.7.10 names). */
    private Set<String> modInterfaces(String modClass) {
        Set<String> faces = new HashSet<>();
        for (String each = modClass; this.modClasses.contains(each); each = superOf(each)) {
            byte[] bytes = this.raw.apply(each);
            if (bytes != null) java.util.Collections.addAll(faces, new ClassReader(bytes).getInterfaces());
        }
        return faces;
    }

    /** Whether a mod class or one of its mod superclasses declares a method. */
    private boolean chainDeclares(String owner, String name, String desc) {
        for (String each = owner; this.modClasses.contains(each); each = superOf(each)) {
            byte[] bytes = this.raw.apply(each);
            if (bytes == null) continue;
            boolean[] found = new boolean[1];
            new ClassReader(bytes).accept(new org.objectweb.asm.ClassVisitor(Opcodes.ASM5) {
                @Override
                public org.objectweb.asm.MethodVisitor visitMethod(int access, String n, String d, String signature, String[] exceptions) {
                    if (n.equals(name) && d.equals(desc)) found[0] = true;
                    return null;
                }
            }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            if (found[0]) return true;
        }
        return false;
    }

    /**
     * A mod's crafting recipe: 1.7.10 recipes answer null for no output, which 1.12 reads as a stack (its stats
     * list every recipe's output when the registries settle): its outputs become the empty stack instead.
     */
    private void recipeOutputs(ClassNode node) {
        if (!modInterfaces(node.name).contains("net/minecraft/item/crafting/IRecipe")) return;
        for (MethodNode method : node.methods) {
            boolean output = "func_77571_b".equals(method.name) && ("()" + STACK).equals(method.desc);
            boolean result = "func_77572_b".equals(method.name) && method.desc.endsWith(")" + STACK);
            if (!output && !result || (method.access & Opcodes.ACC_ABSTRACT) != 0) continue;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn.getOpcode() == Opcodes.ARETURN) {
                    method.instructions.insertBefore(insn, new MethodInsnNode(Opcodes.INVOKESTATIC, HELPERS, "nn", "(" + STACK + ")" + STACK, false));
                }
            }
        }
    }

    /**
     * A mod's inventory: its slot methods keep 1.7.10's null for empty under new names, with 1.12's added around them; its own calls of them go to
     * those; the methods 1.12 added to inventories (and to sided ones, by facing) are made from 1.7.10's.
     */
    private void inventory(ClassNode node) {
        Set<String> faces = modInterfaces(node.name);
        boolean inventory = faces.contains(INVENTORY) || faces.contains(SIDED);
        if (inventory) {
            Set<String> declared = new HashSet<>();
            for (MethodNode method : node.methods) declared.add(method.name + method.desc);
            List<MethodNode> bridges = new java.util.ArrayList<>();
            for (MethodNode method : node.methods) {
                String renamed = SLOTS.get(method.name + method.desc);
                if (renamed == null || (method.access & Opcodes.ACC_STATIC) != 0) continue;
                String original = method.name;
                method.name = renamed;
                MethodNode bridge = new MethodNode(Opcodes.ACC_PUBLIC, original, method.desc, null, null);
                bridge.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
                Type[] args = Type.getArgumentTypes(method.desc);
                int slot = 1;
                for (Type arg : args) {
                    bridge.instructions.add(new org.objectweb.asm.tree.VarInsnNode(arg.getOpcode(Opcodes.ILOAD), slot));
                    if (arg.getDescriptor().equals(STACK)) bridge.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPERS, "nul", "(" + STACK + ")" + STACK, false));
                    slot += arg.getSize();
                }
                bridge.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, renamed, method.desc, false));
                if (method.desc.endsWith(STACK)) {
                    bridge.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPERS, "nn", "(" + STACK + ")" + STACK, false));
                    bridge.instructions.add(new InsnNode(Opcodes.ARETURN));
                } else {
                    bridge.instructions.add(new InsnNode(Opcodes.RETURN));
                }
                bridge.maxStack = slot + 1;
                bridge.maxLocals = slot;
                bridges.add(bridge);
            }
            node.methods.addAll(bridges);
            if (node.interfaces.contains(INVENTORY) || node.interfaces.contains(SIDED)) addInventoryMethods(node, declared);
            if (faces.contains(SIDED)) addSidedMethods(node, declared);
        }
        // Calls of a mod inventory's slot methods through a mod class go to its 1.7.10 ones.
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (!(insn instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) insn;
                String renamed = SLOTS.get(call.name + call.desc);
                if (renamed == null || !this.modClasses.contains(call.owner)) continue;
                if (call.owner.equals(node.name) ? inventory : chainDeclares(call.owner, call.name, call.desc)) call.name = renamed;
            }
        }
    }

    private static MethodNode simple(String name, String desc) {
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        method.maxStack = 6;
        method.maxLocals = Type.getArgumentsAndReturnSizes(desc) >> 2;
        return method;
    }

    /**
     * Whether a class declares a game method already: by its id, or (a development game, where ids are renamed to
     * readable names) by the readable name it would be renamed to (Witchery's brazier has its own isEmpty), which a
     * second copy would clash with.
     */
    private static boolean declaresGame(Set<String> declared, String id, String desc) {
        if (declared.contains(id + desc)) return true;
        String readable = Names107.member(id);
        return readable != null && !readable.equals(id) && declared.contains(readable + desc);
    }

    /** What 1.12's inventory has that 1.7.10's didn't. */
    private void addInventoryMethods(ClassNode node, Set<String> declared) {
        String player = "(Lnet/minecraft/entity/player/EntityPlayer;)V";
        String[][] hooks = {{"func_174889_b", "func_70295_k_"}, {"func_174886_c", "func_70305_f"}};
        for (String[] hook : hooks) {
            if (declaresGame(declared, hook[0], player)) continue;
            MethodNode method = simple(hook[0], player);
            if (declared.contains(hook[1] + "()V")) {
                method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
                method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, hook[1], "()V", false));
            }
            method.instructions.add(new InsnNode(Opcodes.RETURN));
            node.methods.add(method);
        }
        String inv = "(L" + INVENTORY + ";)";
        if (!declaresGame(declared, "func_191420_l", "()Z")) {
            MethodNode method = simple("func_191420_l", "()Z");
            method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPERS, "inventoryEmpty", inv + "Z", false));
            method.instructions.add(new InsnNode(Opcodes.IRETURN));
            node.methods.add(method);
        }
        if (!declaresGame(declared, "func_174888_l", "()V")) {
            MethodNode method = simple("func_174888_l", "()V");
            method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPERS, "clearInventory", inv + "V", false));
            method.instructions.add(new InsnNode(Opcodes.RETURN));
            node.methods.add(method);
        }
        if (!declared.contains("func_174887_a_(I)I")) {
            MethodNode method = simple("func_174887_a_", "(I)I");
            method.instructions.add(new InsnNode(Opcodes.ICONST_0));
            method.instructions.add(new InsnNode(Opcodes.IRETURN));
            node.methods.add(method);
        }
        if (!declared.contains("func_174885_b(II)V")) {
            MethodNode method = simple("func_174885_b", "(II)V");
            method.instructions.add(new InsnNode(Opcodes.RETURN));
            node.methods.add(method);
        }
        if (!declared.contains("func_174890_g()I")) {
            MethodNode method = simple("func_174890_g", "()I");
            method.instructions.add(new InsnNode(Opcodes.ICONST_0));
            method.instructions.add(new InsnNode(Opcodes.IRETURN));
            node.methods.add(method);
        }
        if (!declared.contains("func_70005_c_()Ljava/lang/String;")) {
            MethodNode method = simple("func_70005_c_", "()Ljava/lang/String;");
            if (declared.contains("func_145825_b()Ljava/lang/String;")) {
                method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
                method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, "func_145825_b", "()Ljava/lang/String;", false));
            } else {
                method.instructions.add(new org.objectweb.asm.tree.LdcInsnNode("container.inventory"));
            }
            method.instructions.add(new InsnNode(Opcodes.ARETURN));
            node.methods.add(method);
        }
        if (!declared.contains("func_145818_k_()Z")) {
            MethodNode method = simple("func_145818_k_", "()Z");
            method.instructions.add(new InsnNode(Opcodes.ICONST_0));
            method.instructions.add(new InsnNode(Opcodes.IRETURN));
            node.methods.add(method);
        }
        if (!declared.contains("func_145748_c_()Lnet/minecraft/util/text/ITextComponent;") && !declared.contains("func_145748_c_()Lnet/minecraft/util/IChatComponent;")) {
            MethodNode method = simple("func_145748_c_", "()Lnet/minecraft/util/IChatComponent;");
            method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPERS, "displayName", inv + "Lnet/minecraft/util/text/ITextComponent;", false));
            method.instructions.add(new InsnNode(Opcodes.ARETURN));
            node.methods.add(method);
        }
    }

    /** A sided inventory's methods by facing, from 1.7.10's by side number. */
    private void addSidedMethods(ClassNode node, Set<String> declared) {
        String facing = "Lnet/minecraft/util/EnumFacing;";
        if (declared.contains("func_94128_d(I)[I") && !declared.contains("func_180463_a(" + facing + ")[I")) {
            MethodNode method = simple("func_180463_a", "(" + facing + ")[I");
            method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPERS, "side", "(" + facing + ")I", false));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, "func_94128_d", "(I)[I", false));
            method.instructions.add(new InsnNode(Opcodes.ARETURN));
            node.methods.add(method);
        }
        String[][] moves = {{"func_180462_a", "func_102007_a"}, {"func_180461_b", "func_102008_b"}};
        for (String[] move : moves) {
            String legacy = "(I" + STACK + "I)Z";
            if (!declared.contains(move[1] + legacy) || declared.contains(move[0] + "(I" + STACK + facing + ")Z")) continue;
            MethodNode method = simple(move[0], "(I" + STACK + facing + ")Z");
            method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ILOAD, 1));
            method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 2));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPERS, "nul", "(" + STACK + ")" + STACK, false));
            method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 3));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPERS, "side", "(" + facing + ")I", false));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, move[1], legacy, false));
            method.instructions.add(new InsnNode(Opcodes.IRETURN));
            node.methods.add(method);
        }
    }

    /**
     * A mod's world generator (FML's IWorldGenerator) has 1.7.10's {@code generate}, whose fifth argument was a chunk provider where 1.12's is a chunk
     * generator: the 1.12 method is added, passing the world's chunk provider for both.
     */
    private void worldGenerator(ClassNode node) {
        if (!node.interfaces.contains("cpw/mods/fml/common/IWorldGenerator")) return;
        String legacy = "(Ljava/util/Random;IILnet/minecraft/world/World;Lnet/minecraft/world/chunk/IChunkProvider;Lnet/minecraft/world/chunk/IChunkProvider;)V";
        boolean has = false;
        for (MethodNode method : node.methods) has |= method.name.equals("generate") && method.desc.equals(legacy);
        if (!has) return;
        // 1.12's generate runs the 1.7.10 one through LegacyGen107 (which places blocks faster in worlds without sky light).
        String gen = "com/michaelsebero/portium/mods107/api/LegacyWorldGen107";
        node.interfaces.add(gen);
        this.addedInterfaces.computeIfAbsent(node.name, k -> new java.util.ArrayList<>()).add(gen);
        MethodNode own = new MethodNode(Opcodes.ACC_PUBLIC, "portium$generate", legacy, null, null);
        for (int i = 0; i <= 6; i++) {
            int op = i == 2 || i == 3 ? Opcodes.ILOAD : Opcodes.ALOAD;
            own.instructions.add(new org.objectweb.asm.tree.VarInsnNode(op, i));
        }
        own.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, "generate", legacy, false));
        own.instructions.add(new InsnNode(Opcodes.RETURN));
        own.maxStack = 7;
        own.maxLocals = 7;
        node.methods.add(own);
        MethodNode bridge = new MethodNode(Opcodes.ACC_PUBLIC, "generate",
                "(Ljava/util/Random;IILnet/minecraft/world/World;Lnet/minecraft/world/gen/IChunkGenerator;Lnet/minecraft/world/chunk/IChunkProvider;)V", null, null);
        bridge.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
        bridge.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
        bridge.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ILOAD, 2));
        bridge.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ILOAD, 3));
        bridge.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 4));
        bridge.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 6));
        bridge.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/michaelsebero/portium/mods107/shim/LegacyGen107", "run",
                "(L" + gen + ";Ljava/util/Random;IILnet/minecraft/world/World;Lnet/minecraft/world/chunk/IChunkProvider;)V", false));
        bridge.instructions.add(new InsnNode(Opcodes.RETURN));
        bridge.maxStack = 6;
        bridge.maxLocals = 7;
        node.methods.add(bridge);
    }

    /** Whether this is a dedicated server (the headless checker counts as a client). */
    private static final boolean SERVER = isServer();

    private static boolean isServer() {
        try {
            return net.minecraftforge.fml.common.FMLCommonHandler.instance().getSide() == net.minecraftforge.fml.relauncher.Side.SERVER;
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    /**
     * On a dedicated server, the fields and methods a 1.7.10 mod marked {@code @SideOnly(Side.CLIENT)} go, as FML 1.7.10's
     * side transformer took them out (they name client classes a server hasn't: Baubles' config, Thaumcraft's packet
     * handlers). 1.12's transformer never sees these classes, which Portium defines itself.
     */
    /** A generated class (a template's copy) as a dedicated server has it: without its client-only members. */
    static byte[] forSide(byte[] bytes) {
        if (!SERVER) return bytes;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        int before = node.fields.size() + node.methods.size();
        stripClientMembers(node);
        if (node.fields.size() + node.methods.size() == before) return bytes;
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static void stripClientMembers(ClassNode node) {
        node.fields.removeIf(field -> clientOnly(field.visibleAnnotations) || clientOnly(field.invisibleAnnotations));
        node.methods.removeIf(method -> clientOnly(method.visibleAnnotations) || clientOnly(method.invisibleAnnotations));
    }

    private static boolean clientOnly(@javax.annotation.Nullable List<org.objectweb.asm.tree.AnnotationNode> annotations) {
        if (annotations == null) return false;
        for (org.objectweb.asm.tree.AnnotationNode annotation : annotations) {
            if (!annotation.desc.equals("Lcpw/mods/fml/relauncher/SideOnly;") && !annotation.desc.equals("Lnet/minecraftforge/fml/relauncher/SideOnly;")) continue;
            if (annotation.values == null) continue;
            for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
                Object value = annotation.values.get(i + 1);
                if (value instanceof String[] && "CLIENT".equals(((String[]) value)[1])) return true;
            }
        }
        return false;
    }

    private static final String POS = "Lnet/minecraft/util/math/BlockPos;";

    /**
     * A mod's chunk provider (a 1.7.10 IChunkProvider of its own, which generated a dimension's chunks) is 1.12's chunk generator: it implements that, and
     * 1.12's methods call its 1.7.10 ones. A world provider's {@code createChunkGenerator} returns it as one.
     */
    private void chunkGenerators(ClassNode node) {
        String provider = "net/minecraft/world/chunk/IChunkProvider";
        String generator = "net/minecraft/world/gen/IChunkGenerator";
        for (MethodNode method : node.methods) {
            if (method.name.equals("func_76555_c") && method.desc.equals("()L" + provider + ";")) {
                method.name = "func_186060_c";
                method.desc = "()L" + generator + ";";
            }
        }
        if (!node.interfaces.contains(provider)) return;
        node.interfaces.remove(provider);
        node.interfaces.add(generator);
        this.addedInterfaces.computeIfAbsent(node.name, k -> new java.util.ArrayList<>()).add(generator);
        Set<String> declared = new HashSet<>();
        for (MethodNode method : node.methods) declared.add(method.name + method.desc);
        String chunk = "Lnet/minecraft/world/chunk/Chunk;";
        if (declared.contains("func_73154_d(II)" + chunk)) {
            MethodNode method = simple("func_185932_a", "(II)" + chunk);
            method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ILOAD, 1));
            method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ILOAD, 2));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, "func_73154_d", "(II)" + chunk, false));
            method.instructions.add(new InsnNode(Opcodes.ARETURN));
            node.methods.add(method);
        }
        if (declared.contains("func_73153_a(L" + provider + ";II)V")) {
            MethodNode method = simple("func_185931_b", "(II)V");
            method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
            method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ILOAD, 1));
            method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ILOAD, 2));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, "func_73153_a", "(L" + provider + ";II)V", false));
            method.instructions.add(new InsnNode(Opcodes.RETURN));
            node.methods.add(method);
        }
        MethodNode structures = simple("func_185933_a", "(" + chunk + "II)Z");
        structures.instructions.add(new InsnNode(Opcodes.ICONST_0));
        structures.instructions.add(new InsnNode(Opcodes.IRETURN));
        node.methods.add(structures);
        String type = "Lnet/minecraft/entity/EnumCreatureType;";
        MethodNode creatures = simple("func_177458_a", "(" + type + POS + ")Ljava/util/List;");
        if (declared.contains("func_73155_a(" + type + "III)Ljava/util/List;")) {
            creatures.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
            creatures.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
            expand(creatures.instructions, 2);
            creatures.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, "func_73155_a", "(" + type + "III)Ljava/util/List;", false));
        } else {
            creatures.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/util/Collections", "emptyList", "()Ljava/util/List;", false));
        }
        creatures.instructions.add(new InsnNode(Opcodes.ARETURN));
        node.methods.add(creatures);
        MethodNode nearest = simple("func_180513_a", "(Lnet/minecraft/world/World;Ljava/lang/String;" + POS + "Z)" + POS);
        nearest.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        nearest.instructions.add(new InsnNode(Opcodes.ARETURN));
        node.methods.add(nearest);
        MethodNode recreate = simple("func_180514_a", "(" + chunk + "II)V");
        if (declared.contains("func_82695_e(II)V")) {
            recreate.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
            recreate.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ILOAD, 2));
            recreate.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ILOAD, 3));
            recreate.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, "func_82695_e", "(II)V", false));
        }
        recreate.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(recreate);
        MethodNode inside = simple("func_193414_a", "(Lnet/minecraft/world/World;Ljava/lang/String;" + POS + ")Z");
        inside.instructions.add(new InsnNode(Opcodes.ICONST_0));
        inside.instructions.add(new InsnNode(Opcodes.IRETURN));
        node.methods.add(inside);
    }

    /** Loads the coordinates of the BlockPos in a local onto the stack. */
    private static void expand(org.objectweb.asm.tree.InsnList code, int local) {
        for (String axis : new String[]{"posX", "posY", "posZ"}) {
            code.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, local));
            code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/michaelsebero/portium/mods107/shim/LegacyBlocks107", axis, "(" + POS + ")I", false));
        }
    }

    /**
     * Methods 1.12 added to interfaces a mod's class implements (it lists the interface itself), made of its 1.7.10 ones where they have a counterpart:
     * shearing and planting by coordinates, a ranged mob's arm pose, a recipe's fit. A recipe of a mod's own class stands on Forge's registry entry.
     */
    private void interfaceDefaults(ClassNode node) {
        if ((node.access & (Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT)) != 0) return;
        Set<String> declared = new HashSet<>();
        for (MethodNode method : node.methods) declared.add(method.name + method.desc);
        Set<String> faces = new HashSet<>(node.interfaces);
        String stack = "Lnet/minecraft/item/ItemStack;";
        String access = "Lnet/minecraft/world/IBlockAccess;";
        if (faces.contains("net/minecraft/entity/IRangedAttackMob") && !declared.contains("func_184724_a(Z)V")) {
            MethodNode method = simple("func_184724_a", "(Z)V");
            method.instructions.add(new InsnNode(Opcodes.RETURN));
            node.methods.add(method);
        }
        if (faces.contains("net/minecraft/item/crafting/IRecipe")) {
            if (!declared.contains("func_194133_a(II)Z")) {
                MethodNode method = simple("func_194133_a", "(II)Z");
                method.instructions.add(new InsnNode(Opcodes.ICONST_1));
                method.instructions.add(new InsnNode(Opcodes.IRETURN));
                node.methods.add(method);
            }
            if (node.superName.equals("java/lang/Object")) {
                node.superName = "net/minecraftforge/registries/IForgeRegistryEntry$Impl";
                for (MethodNode method : node.methods) {
                    for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                        if (insn instanceof MethodInsnNode && insn.getOpcode() == Opcodes.INVOKESPECIAL && ((MethodInsnNode) insn).owner.equals("java/lang/Object")
                                && ((MethodInsnNode) insn).name.equals("<init>")) ((MethodInsnNode) insn).owner = node.superName;
                    }
                }
            }
        }
        // A mod's own block reader (1.7.10's IBlockAccess): 1.12's methods from its 1.7.10 ones (LegacyBlockAccess107's defaults).
        if (faces.contains("net/minecraft/world/IBlockAccess") && !node.interfaces.contains("com/michaelsebero/portium/mods107/api/LegacyBlockAccess107")) {
            node.interfaces.add("com/michaelsebero/portium/mods107/api/LegacyBlockAccess107");
        }
        // Likewise 1.7.10's growables, fluid blocks, commands and merchants (Witchery's crops, brews, chant, traders).
        String[][] legacyFaces = {{"net/minecraft/block/IGrowable", "LegacyGrowable107"}, {"net/minecraftforge/fluids/IFluidBlock", "LegacyFluidBlock107"},
                {"net/minecraft/command/ICommand", "LegacyCommand107"}, {"net/minecraft/entity/IMerchant", "LegacyMerchant107"}};
        for (String[] face : legacyFaces) {
            String legacy = "com/michaelsebero/portium/mods107/api/" + face[1];
            if (faces.contains(face[0]) && !node.interfaces.contains(legacy)) node.interfaces.add(legacy);
        }
        if (faces.contains("net/minecraftforge/common/IShearable")) {
            String legacyIs = "(" + stack + access + "III)Z";
            if (declared.contains("isShearable" + legacyIs) && !declared.contains("isShearable(" + stack + access + POS + ")Z")) {
                MethodNode method = simple("isShearable", "(" + stack + access + POS + ")Z");
                method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
                method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
                method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 2));
                expand(method.instructions, 3);
                method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, "isShearable", legacyIs, false));
                method.instructions.add(new InsnNode(Opcodes.IRETURN));
                node.methods.add(method);
            }
            String legacyOn = "(" + stack + access + "IIII)Ljava/util/ArrayList;";
            if (declared.contains("onSheared" + legacyOn) && !declared.contains("onSheared(" + stack + access + POS + "I)Ljava/util/List;")) {
                MethodNode method = simple("onSheared", "(" + stack + access + POS + "I)Ljava/util/List;");
                method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
                method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
                method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 2));
                expand(method.instructions, 3);
                method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ILOAD, 4));
                method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, "onSheared", legacyOn, false));
                method.instructions.add(new InsnNode(Opcodes.ARETURN));
                node.methods.add(method);
            }
        }
        if (faces.contains("net/minecraftforge/common/IPlantable")) {
            String plantType = "Lnet/minecraftforge/common/EnumPlantType;";
            if (declared.contains("getPlantType(" + access + "III)" + plantType) && !declared.contains("getPlantType(" + access + POS + ")" + plantType)) {
                MethodNode method = simple("getPlantType", "(" + access + POS + ")" + plantType);
                method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
                method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
                expand(method.instructions, 2);
                method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, "getPlantType", "(" + access + "III)" + plantType, false));
                method.instructions.add(new InsnNode(Opcodes.ARETURN));
                node.methods.add(method);
            }
            String block = "Lnet/minecraft/block/Block;";
            if (declared.contains("getPlant(" + access + "III)" + block) && !declared.contains("getPlant(" + access + POS + ")Lnet/minecraft/block/state/IBlockState;")) {
                MethodNode method = simple("getPlant", "(" + access + POS + ")Lnet/minecraft/block/state/IBlockState;");
                method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
                method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
                expand(method.instructions, 2);
                method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, "getPlant", "(" + access + "III)" + block, false));
                boolean meta = declared.contains("getPlantMetadata(" + access + "III)I");
                if (meta) {
                    method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
                    method.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
                    expand(method.instructions, 2);
                    method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, "getPlantMetadata", "(" + access + "III)I", false));
                } else {
                    method.instructions.add(new InsnNode(Opcodes.ICONST_0));
                }
                method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/michaelsebero/portium/mods107/shim/LegacyBlocks107", "stateOf", "(" + block + "I)Lnet/minecraft/block/state/IBlockState;", false));
                method.instructions.add(new InsnNode(Opcodes.ARETURN));
                node.methods.add(method);
            }
        }
        if (faces.contains("cpw/mods/fml/client/IModGuiFactory")) {
            // A mod's config screen factory: 1.12's FML asks it whether it has a screen, and for it (the mod isn't FML's here: neither).
            MethodNode has = simple("hasConfigGui", "()Z");
            has.instructions.add(new InsnNode(Opcodes.ICONST_0));
            has.instructions.add(new InsnNode(Opcodes.IRETURN));
            node.methods.add(has);
            MethodNode create = simple("createConfigGui", "(Lnet/minecraft/client/gui/GuiScreen;)Lnet/minecraft/client/gui/GuiScreen;");
            create.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
            create.instructions.add(new InsnNode(Opcodes.ARETURN));
            node.methods.add(create);
        }
        if (faces.contains("net/minecraft/entity/IEntityOwnable") && !declared.contains("func_184753_b()Ljava/util/UUID;")) {
            MethodNode method = simple("func_184753_b", "()Ljava/util/UUID;");
            method.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
            method.instructions.add(new InsnNode(Opcodes.ARETURN));
            node.methods.add(method);
        }
    }

    /** A mod's particle's {@code onUpdate} (1.7.10's entity update) takes Particle107's name for it, as do the calls of it through the mod's classes. */
    private void particles(ClassNode node) {
        String root = node.name;
        while (this.modClasses.contains(root)) root = superOf(root);
        if (!root.equals("net/minecraft/client/particle/EntityFX") && !root.equals("com/michaelsebero/portium/mods107/adapter/Particle107")) return;
        for (MethodNode method : node.methods) {
            if (method.name.equals("func_70071_h_") && method.desc.equals("()V")) method.name = "portium$particleUpdate";
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (!(insn instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) insn;
                if (call.name.equals("func_70071_h_") && call.desc.equals("()V") && (this.modClasses.contains(call.owner) || call.owner.startsWith("com/michaelsebero/portium/")))
                    call.name = "portium$particleUpdate";
            }
        }
    }

    /** Overrides of the methods in {@link Redirects107#GUARDED}, and the calls of them through the mod's classes, take the guarded name. */
    private void guarded(ClassNode node) {
        for (MethodNode method : node.methods) {
            String renamed = Redirects107.GUARDED.get(method.name + method.desc);
            if (renamed != null) method.name = renamed;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (!(insn instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) insn;
                String to = Redirects107.GUARDED.get(call.name + call.desc);
                if (to != null && (this.modClasses.contains(call.owner) || call.owner.startsWith("com/michaelsebero/portium/"))) call.name = to;
            }
        }
    }

    /** A mod's entity class right under a game entity class gets the key of its data watcher (see DataWatcher107). */
    private void dataKey(ClassNode node) {
        if (node.superName == null || this.modClasses.contains(node.superName) || node.superName.startsWith("java/")) return;
        Class<?> parent = load(Classes107.map(node.superName, this::existsIn112));
        if (parent == null || !net.minecraft.entity.Entity.class.isAssignableFrom(parent)) return;
        node.fields.add(new org.objectweb.asm.tree.FieldNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL | Opcodes.ACC_SYNTHETIC, "portium$data",
                "Lnet/minecraft/network/datasync/DataParameter;", null, null));
        MethodNode clinit = null;
        for (MethodNode method : node.methods) if (method.name.equals("<clinit>")) clinit = method;
        org.objectweb.asm.tree.InsnList code = new org.objectweb.asm.tree.InsnList();
        code.add(new org.objectweb.asm.tree.LdcInsnNode(Type.getObjectType(node.name)));
        code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/michaelsebero/portium/mods107/api/DataWatcher107", "key", "(Ljava/lang/Class;)Lnet/minecraft/network/datasync/DataParameter;", false));
        code.add(new FieldInsnNode(Opcodes.PUTSTATIC, node.name, "portium$data", "Lnet/minecraft/network/datasync/DataParameter;"));
        if (clinit == null) {
            clinit = new MethodNode(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
            clinit.instructions.add(code);
            clinit.instructions.add(new InsnNode(Opcodes.RETURN));
            node.methods.add(clinit);
        } else {
            clinit.instructions.insert(code);
        }
    }

    /** {@code new X(...)} that 1.12's X lacks the constructor of becomes a call of a static factory. */
    private void constructors(MethodNode method) {
        java.util.ArrayDeque<TypeInsnNode> news = new java.util.ArrayDeque<>();
        AbstractInsnNode following;
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = following) {
            following = insn.getNext();
            if (insn.getOpcode() == Opcodes.NEW) {
                news.push((TypeInsnNode) insn);
            } else if (insn.getOpcode() == Opcodes.INVOKESPECIAL && ((MethodInsnNode) insn).name.equals("<init>")) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if (news.isEmpty() || !news.peek().desc.equals(call.owner)) continue;
                TypeInsnNode made = news.pop();
                String target = Redirects107.CONSTRUCTORS.get(call.owner + ".<init>" + call.desc);
                if (target == null) continue;
                int dot = target.lastIndexOf('.');
                int paren = target.indexOf('(', dot);
                AbstractInsnNode dup = made.getNext();
                method.instructions.remove(dup);
                method.instructions.remove(made);
                MethodInsnNode factory = new MethodInsnNode(Opcodes.INVOKESTATIC, target.substring(0, dot).replace('.', '/'), target.substring(dot + 1, paren),
                        target.substring(paren), false);
                method.instructions.set(call, factory);
            }
        }
    }

    /** Calls and field reads 1.12 has differently go to their shims, written in the 1.7.10 names the mod used. */
    private void redirect(MethodNode method) {
        AbstractInsnNode following;
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = following) {
            following = insn.getNext();
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                String target = Redirects107.METHODS.get(call.owner + "." + call.name + call.desc);
                // A call through a subclass (a game one, or a mod's) of the class the redirect is for.
                if (target == null && !call.owner.startsWith("[") && !call.owner.startsWith("java/") && insn.getOpcode() != Opcodes.INVOKESPECIAL) {
                    target = viaChain(Redirects107.METHODS, call.owner, call.name, call.desc);
                }
                if (target == null) continue;
                int dot = target.lastIndexOf('.');
                int paren = target.indexOf('(', dot);
                String shimClass = target.substring(0, dot).replace('.', '/');
                String shimName = target.substring(dot + 1, paren);
                String shimDesc = target.substring(paren);
                call.setOpcode(Opcodes.INVOKESTATIC);
                call.owner = shimClass;
                call.name = shimName;
                call.desc = shimDesc;
                call.itf = false;
            } else if (insn instanceof FieldInsnNode) {
                FieldInsnNode field = (FieldInsnNode) insn;
                boolean instance = field.getOpcode() == Opcodes.GETFIELD || field.getOpcode() == Opcodes.PUTFIELD;
                String statics = instance ? viaChain(Redirects107.STATIC_ACCESSORS, field.owner, field.name, ":" + field.desc) : null;
                if (statics != null) {
                    String[] targets = statics.split("\\|");
                    boolean read = field.getOpcode() == Opcodes.GETFIELD;
                    String target = read ? targets[0] : targets[1];
                    if (target.equals("-")) {
                        // A write 1.12 has nowhere to keep: the value and the object are dropped.
                        org.objectweb.asm.tree.InsnList drop = new org.objectweb.asm.tree.InsnList();
                        drop.add(new InsnNode(Type.getType(field.desc).getSize() == 2 ? Opcodes.POP2 : Opcodes.POP));
                        drop.add(new InsnNode(Opcodes.POP));
                        method.instructions.insert(field, drop);
                        method.instructions.remove(field);
                    } else {
                        int dot = target.lastIndexOf('.');
                        int paren = target.indexOf('(', dot);
                        method.instructions.set(field, new MethodInsnNode(Opcodes.INVOKESTATIC, target.substring(0, dot).replace('.', '/'), target.substring(dot + 1, paren), target.substring(paren), false));
                    }
                    continue;
                }
                String accessors = instance ? viaChain(Redirects107.ACCESSORS, field.owner, field.name, "") : null;
                if (accessors != null) {
                    String[] names = accessors.split(",");
                    boolean read = field.getOpcode() == Opcodes.GETFIELD;
                    method.instructions.set(field, new MethodInsnNode(Opcodes.INVOKEVIRTUAL, field.owner, read ? names[0] : names[1], read ? "()" + field.desc : "(" + field.desc + ")V", false));
                    continue;
                }
                if (field.getOpcode() == Opcodes.GETSTATIC && moveStatic(field)) continue;
                String renamed = viaChain(Redirects107.FIELD_RENAMES, field.owner, field.name, "");
                if (renamed != null) {
                    int at = renamed.lastIndexOf('.');
                    field.owner = renamed.substring(0, at);
                    field.name = renamed.substring(at + 1);
                    // 1.12's field may be of a subclass of the type 1.7.10's was (Blocks.OAK_DOOR is a BlockDoor): the reads take its type.
                    Class<?> holder = load(Classes107.map(field.owner, this::existsIn112));
                    if (holder != null) {
                        for (String candidate : new String[]{field.name, Names107.member(field.name)}) {
                            try {
                                Field declared = holder.getDeclaredField(candidate);
                                if (!declared.getType().isPrimitive() && field.getOpcode() == Opcodes.GETSTATIC) field.desc = Type.getDescriptor(declared.getType());
                                break;
                            } catch (NoSuchFieldException | LinkageError ignored) {
                            }
                        }
                    }
                    continue;
                }
                if (field.getOpcode() != Opcodes.GETFIELD && field.getOpcode() != Opcodes.GETSTATIC) continue;
                String target = viaChain(Redirects107.FIELDS, field.owner, field.name, ":" + field.desc);
                if (target == null) {
                    retype(method, field);
                    continue;
                }
                int dot = target.lastIndexOf('.');
                int paren = target.indexOf('(', dot);
                MethodInsnNode getter = new MethodInsnNode(Opcodes.INVOKESTATIC, target.substring(0, dot).replace('.', '/'),
                        target.substring(dot + 1, paren), target.substring(paren), false);
                method.instructions.set(field, getter);
            }
        }
    }

    /**
     * The entry for a member under an owner or any class it extends: a field the mod reads through its own class ({@code this.boundingBox} is
     * {@code EntityZombieSub.boundingBox} in the bytecode) is the entry of the class that has it. Entries are keyed by 1.7.10's class names.
     */
    private String viaChain(Map<String, String> table, String owner, String name, String suffix) {
        String hit = table.get(owner + "." + name + suffix);
        if (hit != null) return hit;
        String raw = owner;
        while (this.modClasses.contains(raw)) {
            raw = superOf(raw);
            hit = table.get(raw + "." + name + suffix);
            if (hit != null) return hit;
        }
        Class<?> type = load(Classes107.map(raw, this::existsIn112));
        for (Class<?> up = type; up != null; up = up.getSuperclass()) {
            hit = table.get(Classes107.raw(up.getName().replace('.', '/')) + "." + name + suffix);
            if (hit != null) return hit;
        }
        return null;
    }

    /**
     * A read of a game field whose 1.12 type is a subclass of the type 1.7.10 gave it ({@code Blocks.iron_door} is a Block there, a BlockDoor here) takes the
     * 1.12 type in its descriptor (the code after it treats the value as the old type, which the new one is).
     */
    private void retype(FieldInsnNode field) {
        retype(null, field);
    }

    private void retype(MethodNode method, FieldInsnNode field) {
        if (this.modClasses.contains(field.owner) && !this.modClasses.contains(superOf(field.owner))) {
            // A field of a game class read through a mod's class.
        }
        String raw = field.owner;
        while (this.modClasses.contains(raw)) {
            if (declaredByMod(raw, field.name)) return;
            raw = superOf(raw);
        }
        Class<?> type = load(Classes107.map(raw, this::existsIn112));
        if (type == null || field.desc.length() < 3 || field.desc.charAt(0) != 'L') return;
        String readable = Names107.member(field.name);
        for (String candidate : new String[]{readable, field.name}) {
            for (Class<?> each = type; each != null; each = each.getSuperclass()) {
                try {
                    Field declared = each.getDeclaredField(candidate);
                    Class<?> have = declared.getType();
                    if (have.isPrimitive() || have.isArray() || Type.getDescriptor(have).equals(field.desc)) return;
                    Class<?> wanted = load(Classes107.map(Type.getType(field.desc).getInternalName(), this::existsIn112));
                    if (wanted != null && wanted.isAssignableFrom(have)) {
                        field.desc = Type.getDescriptor(have);
                    } else if (wanted != null && have.isAssignableFrom(wanted) && (field.getOpcode() == Opcodes.GETSTATIC || field.getOpcode() == Opcodes.GETFIELD) && method != null) {
                        // 1.12's is of a supertype (Items.ENCHANTED_BOOK is an Item there): read as it is, cast to what the code expects.
                        String expected = Type.getType(field.desc).getInternalName();
                        field.desc = Type.getDescriptor(have);
                        method.instructions.insert(field, new TypeInsnNode(Opcodes.CHECKCAST, expected));
                    }
                    return;
                } catch (NoSuchFieldException | LinkageError ignored) {
                }
            }
        }
    }

    private boolean declaredByMod(String modClass, String field) {
        byte[] bytes = this.raw.apply(modClass);
        if (bytes == null) return false;
        boolean[] found = new boolean[1];
        new ClassReader(bytes).accept(new org.objectweb.asm.ClassVisitor(Opcodes.ASM5) {
            @Override
            public org.objectweb.asm.FieldVisitor visitField(int access, String name, String desc, String signature, Object value) {
                if (name.equals(field)) found[0] = true;
                return null;
            }
        }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return found[0];
    }

    /** Statics that 1.12 moved to another class (the potions of {@code Potion} to {@code MobEffects}), under the same ids. */
    private boolean moveStatic(FieldInsnNode field) {
        String holder = Redirects107.STATIC_HOLDERS.get(field.owner);
        if (holder == null) return false;
        String mapped = Names107.member(field.name);
        Class<?> from = load(Classes107.map(field.owner, this::existsIn112));
        Class<?> to = load(holder);
        if (from == null || to == null) return false;
        try {
            from.getField(mapped);
            return false;
        } catch (NoSuchFieldException | LinkageError e) {
            // 1.12's own class doesn't have it: look at the holder.
        }
        try {
            to.getField(mapped);
            field.owner = holder;
            return true;
        } catch (NoSuchFieldException | LinkageError e) {
            return false;
        }
    }

    /**
     * What is left to do on the translated class: a read of a field that 1.12 keeps private (an event's {@code entity}, {@code gui}) becomes a
     * call of its getter, and the references that 1.12 still can't answer are listed.
     */
    private byte[] fixup(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.EXPAND_FRAMES);
        boolean changed = false;
        Set<String> seen = new HashSet<>();
        List<MethodNode> bridges = new java.util.ArrayList<>();
        for (MethodNode method : node.methods) {
            AbstractInsnNode following;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = following) {
                following = insn.getNext();
                if (insn instanceof MethodInsnNode && emptyForNull(method, (MethodInsnNode) insn)) changed = true;
                if ((insn instanceof FieldInsnNode || insn instanceof MethodInsnNode) && inaccessible(node, method, insn, bridges)) {
                    changed = true;
                    continue;
                }
                if (insn instanceof FieldInsnNode) {
                    FieldInsnNode field = (FieldInsnNode) insn;
                    if (field.getOpcode() == Opcodes.GETFIELD && getter(method, field)) {
                        changed = true;
                        continue;
                    }
                    checkMember(field.owner, field.name, field.desc, true, seen);
                } else if (insn instanceof MethodInsnNode) {
                    MethodInsnNode call = (MethodInsnNode) insn;
                    if (sameParametersOtherReturn(method, call)) {
                        changed = true;
                        continue;
                    }
                    checkMember(call.owner, call.name, call.desc, false, seen);
                }
            }
        }
        // A world provider's createChunkGenerator (1.7.10's createChunkProvider, renamed by chunkGenerators) returning
        // WorldType.getChunkGenerator's result: 1.7.10's was an IChunkProvider and the call's result got that cast back,
        // but 1.12's is an IChunkGenerator, which this method returns as it is (the cast failed: Witchery's dream world).
        for (MethodNode method : node.methods) {
            if (!method.desc.equals("()Lnet/minecraft/world/gen/IChunkGenerator;")) continue;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                AbstractInsnNode next = insn.getNext();
                if (insn.getOpcode() == Opcodes.CHECKCAST && ((TypeInsnNode) insn).desc.equals("net/minecraft/world/chunk/IChunkProvider")
                        && next != null && next.getOpcode() == Opcodes.ARETURN) {
                    insn = insn.getPrevious();
                    method.instructions.remove(insn.getNext());
                    changed = true;
                }
            }
        }
        changed |= otherReturnOverrides(node, bridges);
        node.methods.addAll(bridges);
        if (!changed) return bytes;
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    /** 1.12 return types a 1.7.10 method's result can be turned into, by Returns107's method of that name. */
    private static final Map<String, String> RETURNS = new HashMap<>();

    static {
        RETURNS.put("Lnet/minecraft/item/ItemStack;", "stack");
        RETURNS.put("Lnet/minecraft/item/Item;", "item");
    }

    /**
     * A mod's method with a 1.12 method's id and parameters but another return (a creative tab's icon: 1.7.10's an
     * item, 1.12's a stack) doesn't override it, so 1.12's (abstract, or its default) is what the game calls. A method
     * of 1.12's return is added beside the mod's, calling it and converting the result.
     */
    private boolean otherReturnOverrides(ClassNode node, List<MethodNode> bridges) {
        if ((node.access & Opcodes.ACC_INTERFACE) != 0) return false;
        Class<?> game = gameAncestor(node.name);
        if (game == null) return false;
        boolean changed = false;
        Set<String> declared = new HashSet<>();
        for (MethodNode method : node.methods) declared.add(method.name + method.desc);
        for (MethodNode method : new java.util.ArrayList<>(node.methods)) {
            if ((method.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_ABSTRACT)) != 0 || method.name.startsWith("<")) continue;
            Type returned = Type.getReturnType(method.desc);
            if (returned.getSort() != Type.OBJECT) continue;
            String parameters = method.desc.substring(0, method.desc.indexOf(')') + 1);
            for (Class<?> each = game; each != null; each = each.getSuperclass()) {
                Method found = null;
                try {
                    for (Method candidate : each.getDeclaredMethods()) {
                        if (candidate.getName().equals(method.name) && Type.getMethodDescriptor(candidate).startsWith(parameters)
                                && !Modifier.isStatic(candidate.getModifiers()) && !Modifier.isPrivate(candidate.getModifiers())) found = candidate;
                    }
                } catch (LinkageError e) {
                    break;
                }
                if (found == null) continue;
                String wanted = Type.getDescriptor(found.getReturnType());
                String converter = RETURNS.get(wanted);
                if (wanted.equals(returned.getDescriptor()) || converter == null || !declared.add(method.name + parameters + wanted)) break;
                MethodNode bridge = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_SYNTHETIC, method.name, parameters + wanted, null, null);
                bridge.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
                int slot = 1;
                for (Type argument : Type.getArgumentTypes(method.desc)) {
                    bridge.instructions.add(new org.objectweb.asm.tree.VarInsnNode(argument.getOpcode(Opcodes.ILOAD), slot));
                    slot += argument.getSize();
                }
                bridge.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, method.name, method.desc, false));
                bridge.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
                bridge.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/michaelsebero/portium/mods107/shim/Returns107", converter,
                        "(Ljava/lang/Object;Ljava/lang/Object;)" + wanted, false));
                bridge.instructions.add(new InsnNode(Opcodes.ARETURN));
                bridge.maxLocals = slot;
                bridge.maxStack = slot + 2;
                bridges.add(bridge);
                changed = true;
                break;
            }
        }
        return changed;
    }

    /**
     * A stack handed to one of the game's methods as its last argument (a slot's contents, an item entity's stack):
     * 1.7.10 code gives null for nothing, which 1.12's lists and stacks refuse; the empty stack instead.
     */
    private boolean emptyForNull(MethodNode method, MethodInsnNode call) {
        if (this.modClasses.contains(call.owner) || call.owner.startsWith("[") || call.owner.startsWith("java/") || call.owner.startsWith("com/michaelsebero/")) return false;
        Type[] arguments = Type.getArgumentTypes(call.desc);
        if (arguments.length == 0 || !STACK.equals(arguments[arguments.length - 1].getDescriptor())) return false;
        AbstractInsnNode before = call.getPrevious();
        if (before instanceof MethodInsnNode && "nn".equals(((MethodInsnNode) before).name) && HELPERS.equals(((MethodInsnNode) before).owner)) return false;
        method.instructions.insertBefore(call, new MethodInsnNode(Opcodes.INVOKESTATIC, HELPERS, "nn", "(" + STACK + ")" + STACK, false));
        return true;
    }

    private static final String ACCESS = "com/michaelsebero/portium/mods107/shim/Access107";

    /**
     * A member of a game class that 1.7.10 had public and 1.12 hides from the mod's class (private; protected outside its subclasses, or
     * on another class's object; package-private): reached through {@link com.michaelsebero.portium.mods107.shim.Access107} instead, as
     * the JVM would refuse it (IllegalAccessError). Super calls stay as they are (reflection would call the override).
     */
    private boolean inaccessible(ClassNode node, MethodNode method, AbstractInsnNode insn, List<MethodNode> bridges) {
        String owner = insn instanceof FieldInsnNode ? ((FieldInsnNode) insn).owner : ((MethodInsnNode) insn).owner;
        String name = insn instanceof FieldInsnNode ? ((FieldInsnNode) insn).name : ((MethodInsnNode) insn).name;
        String desc = insn instanceof FieldInsnNode ? ((FieldInsnNode) insn).desc : ((MethodInsnNode) insn).desc;
        if (owner.startsWith("[") || owner.startsWith("java/") || owner.startsWith("com/michaelsebero/") || name.startsWith("<")
                || insn.getOpcode() == Opcodes.INVOKESPECIAL) return false;
        boolean throughMod = this.modClasses.contains(owner);
        // Through a mod's class: the game member it inherits, unless the mod's classes declare one of their own.
        if (throughMod && modDeclares(owner, name, desc)) return false;
        Class<?> type = throughMod ? gameAncestor(owner) : load(owner);
        if (type == null) return false;
        java.lang.reflect.Member member = insn instanceof FieldInsnNode ? declaredField(type, name, desc) : declaredMethod(type, name, desc);
        if (member == null) return false;
        int modifiers = member.getModifiers();
        if (insn instanceof MethodInsnNode && Modifier.isStatic(modifiers) && insn.getOpcode() != Opcodes.INVOKESTATIC) {
            // 1.7.10's instance method is static in 1.12 (an enchanted book's stack of an enchantment): the object is dropped.
            String bridgeDesc = "(L" + owner + ";" + desc.substring(1);
            MethodNode bridge = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, "portium$static$" + bridges.size(), bridgeDesc, null, null);
            int slot = 1;
            for (Type argument : Type.getArgumentTypes(desc)) {
                bridge.instructions.add(new org.objectweb.asm.tree.VarInsnNode(argument.getOpcode(Opcodes.ILOAD), slot));
                slot += argument.getSize();
            }
            String declarerName = member.getDeclaringClass().getName().replace('.', '/');
            bridge.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, declarerName, name, desc, member.getDeclaringClass().isInterface()));
            bridge.instructions.add(new InsnNode(Type.getReturnType(desc).getOpcode(Opcodes.IRETURN)));
            bridge.maxLocals = slot;
            bridge.maxStack = slot + 1;
            bridges.add(bridge);
            method.instructions.set(insn, new MethodInsnNode(Opcodes.INVOKESTATIC, node.name, bridge.name, bridgeDesc, (node.access & Opcodes.ACC_INTERFACE) != 0));
            return true;
        }
        // A write to a field 1.12 made final (Vec3d's coordinates, mutable in 1.7.10) is refused like a hidden one.
        boolean finalWrite = insn instanceof FieldInsnNode && Modifier.isFinal(modifiers)
                && (insn.getOpcode() == Opcodes.PUTFIELD || insn.getOpcode() == Opcodes.PUTSTATIC);
        if (Modifier.isPublic(modifiers) && !finalWrite) return false;
        if (Modifier.isProtected(modifiers) && !finalWrite) {
            Class<?> caller = gameAncestor(node.name);
            boolean subclass = caller != null && member.getDeclaringClass().isAssignableFrom(caller);
            // Through this class's own kind of object (owner a mod class of this line, or this class) a subclass may.
            boolean ownKind = Modifier.isStatic(modifiers) || owner.equals(node.name) || throughMod;
            if (subclass && ownKind) return false;
        }
        boolean isStatic = Modifier.isStatic(modifiers);
        String declarer = member.getDeclaringClass().getName().replace('.', '/');
        InsnList code = new InsnList();
        if (insn instanceof FieldInsnNode) {
            String key = declarer + "." + name + ":" + desc;
            Type fieldType = Type.getType(desc);
            switch (insn.getOpcode()) {
                case Opcodes.GETFIELD:
                    code.add(new LdcInsnNode(key));
                    code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, ACCESS, "get", "(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/Object;", false));
                    unbox(code, fieldType);
                    break;
                case Opcodes.GETSTATIC:
                    code.add(new LdcInsnNode(key));
                    code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, ACCESS, "getStatic", "(Ljava/lang/String;)Ljava/lang/Object;", false));
                    unbox(code, fieldType);
                    break;
                case Opcodes.PUTFIELD:
                    box(code, fieldType);
                    code.add(new LdcInsnNode(key));
                    code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, ACCESS, "set", "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/String;)V", false));
                    break;
                default:
                    box(code, fieldType);
                    code.add(new LdcInsnNode(key));
                    code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, ACCESS, "setStatic", "(Ljava/lang/Object;Ljava/lang/String;)V", false));
                    break;
            }
        } else {
            // A bridge in the mod's class taking the call's stack: packs the arguments and calls through Access107.
            String bridgeDesc = isStatic ? desc : "(L" + owner + ";" + desc.substring(1);
            MethodNode bridge = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, "portium$access$" + bridges.size(), bridgeDesc, null, null);
            Type[] arguments = Type.getArgumentTypes(desc);
            int slot = 0;
            InsnList body = bridge.instructions;
            if (isStatic) {
                body.add(new InsnNode(Opcodes.ACONST_NULL));
            } else {
                body.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
                slot = 1;
            }
            body.add(new LdcInsnNode(arguments.length));
            body.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/Object"));
            for (int i = 0; i < arguments.length; i++) {
                body.add(new InsnNode(Opcodes.DUP));
                body.add(new LdcInsnNode(i));
                body.add(new org.objectweb.asm.tree.VarInsnNode(arguments[i].getOpcode(Opcodes.ILOAD), slot));
                box(body, arguments[i]);
                body.add(new InsnNode(Opcodes.AASTORE));
                slot += arguments[i].getSize();
            }
            body.add(new LdcInsnNode(declarer + "." + name + desc));
            body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, ACCESS, "invoke", "(Ljava/lang/Object;[Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/Object;", false));
            Type returned = Type.getReturnType(desc);
            if (returned.getSort() == Type.VOID) {
                body.add(new InsnNode(Opcodes.POP));
                body.add(new InsnNode(Opcodes.RETURN));
            } else {
                unbox(body, returned);
                body.add(new InsnNode(returned.getOpcode(Opcodes.IRETURN)));
            }
            bridge.maxLocals = slot;
            bridge.maxStack = 8;
            bridges.add(bridge);
            code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, node.name, bridge.name, bridgeDesc, (node.access & Opcodes.ACC_INTERFACE) != 0));
        }
        method.instructions.insert(insn, code);
        method.instructions.remove(insn);
        return true;
    }

    private final Map<String, Set<String>> modMembers = new HashMap<>();

    /** Whether a mod's class or one of its mod superclasses declares this field or method (name and descriptor). */
    private boolean modDeclares(String modClass, String name, String desc) {
        for (String each = modClass; this.modClasses.contains(each); each = superOf(each)) {
            Set<String> members = this.modMembers.computeIfAbsent(each, type -> {
                Set<String> found = new HashSet<>();
                byte[] bytes = this.raw.apply(type);
                if (bytes == null) return found;
                ClassNode read = new ClassNode();
                new ClassReader(bytes).accept(read, ClassReader.SKIP_CODE);
                for (org.objectweb.asm.tree.FieldNode field : read.fields) found.add(field.name);
                for (MethodNode method : read.methods) found.add(method.name);
                return found;
            });
            // By name: the mod's own names are 1.7.10's (ids or its own), as the reference is before renaming.
            if (members.contains(name)) return true;
        }
        return false;
    }

    /** The game class a mod class (by its translated name) finally extends, or null. */
    @javax.annotation.Nullable
    private Class<?> gameAncestor(String modClass) {
        String name = modClass;
        for (int guard = 0; guard < 64 && this.modClasses.contains(name); guard++) name = superOf(name);
        return load(this.modClasses.contains(name) ? null : Classes107.map(name, this::existsIn112));
    }

    @javax.annotation.Nullable
    private static java.lang.reflect.Member declaredField(Class<?> type, String name, String desc) {
        for (Class<?> each = type; each != null; each = each.getSuperclass()) {
            try {
                Field found = each.getDeclaredField(name);
                return Type.getDescriptor(found.getType()).equals(desc) ? found : null;
            } catch (NoSuchFieldException | LinkageError e) {
                // Up.
            }
        }
        return null;
    }

    @javax.annotation.Nullable
    private static java.lang.reflect.Member declaredMethod(Class<?> type, String name, String desc) {
        for (Class<?> each = type; each != null; each = each.getSuperclass()) {
            try {
                for (Method method : each.getDeclaredMethods()) if (method.getName().equals(name) && Type.getMethodDescriptor(method).equals(desc)) return method;
            } catch (LinkageError e) {
                return null;
            }
        }
        return null;
    }

    private static void box(InsnList code, Type type) {
        String wrapper;
        switch (type.getSort()) {
            case Type.BOOLEAN: wrapper = "java/lang/Boolean"; break;
            case Type.BYTE: wrapper = "java/lang/Byte"; break;
            case Type.CHAR: wrapper = "java/lang/Character"; break;
            case Type.SHORT: wrapper = "java/lang/Short"; break;
            case Type.INT: wrapper = "java/lang/Integer"; break;
            case Type.LONG: wrapper = "java/lang/Long"; break;
            case Type.FLOAT: wrapper = "java/lang/Float"; break;
            case Type.DOUBLE: wrapper = "java/lang/Double"; break;
            default: return;
        }
        code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, wrapper, "valueOf", "(" + type.getDescriptor() + ")L" + wrapper + ";", false));
    }

    private static void unbox(InsnList code, Type type) {
        String wrapper;
        String getter;
        switch (type.getSort()) {
            case Type.BOOLEAN: wrapper = "java/lang/Boolean"; getter = "booleanValue"; break;
            case Type.BYTE: wrapper = "java/lang/Byte"; getter = "byteValue"; break;
            case Type.CHAR: wrapper = "java/lang/Character"; getter = "charValue"; break;
            case Type.SHORT: wrapper = "java/lang/Short"; getter = "shortValue"; break;
            case Type.INT: wrapper = "java/lang/Integer"; getter = "intValue"; break;
            case Type.LONG: wrapper = "java/lang/Long"; getter = "longValue"; break;
            case Type.FLOAT: wrapper = "java/lang/Float"; getter = "floatValue"; break;
            case Type.DOUBLE: wrapper = "java/lang/Double"; getter = "doubleValue"; break;
            default:
                code.add(new TypeInsnNode(Opcodes.CHECKCAST, type.getSort() == Type.ARRAY ? type.getDescriptor() : type.getInternalName()));
                return;
        }
        code.add(new TypeInsnNode(Opcodes.CHECKCAST, wrapper));
        code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, wrapper, getter, "()" + type.getDescriptor(), false));
    }

    /**
     * 1.12's method of the same name and parameters but another return type (a writer that returns itself where 1.7.10's returned
     * nothing): the call is made to it, and its result dropped or cast as the mod expects.
     */
    private boolean sameParametersOtherReturn(MethodNode method, MethodInsnNode call) {
        if (this.modClasses.contains(call.owner) || call.owner.startsWith("[") || call.owner.startsWith("java/") || call.owner.startsWith("com/michaelsebero/")
                || call.name.startsWith("<")) return false;
        Class<?> type = load(call.owner);
        if (type == null) return false;
        String parameters = call.desc.substring(0, call.desc.indexOf(')') + 1);
        Method exact = null;
        Method other = null;
        for (Class<?> each = type; each != null && exact == null; each = each.getSuperclass()) {
            try {
                for (Method candidate : each.getDeclaredMethods()) {
                    if (!candidate.getName().equals(call.name) || Modifier.isPrivate(candidate.getModifiers())) continue;
                    String desc = Type.getMethodDescriptor(candidate);
                    if (desc.equals(call.desc)) exact = candidate;
                    else if (desc.startsWith(parameters) && other == null) other = candidate;
                }
                for (Class<?> itf : each.getInterfaces()) {
                    for (Method candidate : itf.getMethods()) {
                        if (!candidate.getName().equals(call.name)) continue;
                        String desc = Type.getMethodDescriptor(candidate);
                        if (desc.equals(call.desc)) exact = candidate;
                        else if (desc.startsWith(parameters) && other == null) other = candidate;
                    }
                }
            } catch (LinkageError e) {
                return false;
            }
        }
        if (exact != null || other == null) return false;
        Type was = Type.getReturnType(call.desc);
        Type now = Type.getReturnType(Type.getMethodDescriptor(other));
        call.desc = Type.getMethodDescriptor(other);
        if (was.getSort() == Type.VOID && now.getSort() != Type.VOID) {
            method.instructions.insert(call, new org.objectweb.asm.tree.InsnNode(now.getSize() == 2 ? Opcodes.POP2 : Opcodes.POP));
        } else if (now.getSort() == Type.VOID && was.getSort() != Type.VOID) {
            return false;
        } else if (was.getSort() == Type.OBJECT && now.getSort() == Type.OBJECT && !was.equals(now)) {
            method.instructions.insert(call, new TypeInsnNode(Opcodes.CHECKCAST, was.getInternalName()));
        }
        return true;
    }

    /** Replaces a read of a private field of a game class by a call of its public getter, when it has one. */
    private boolean getter(MethodNode method, FieldInsnNode field) {
        if (this.modClasses.contains(field.owner) || field.owner.startsWith("com/michaelsebero/")) return false;
        Class<?> type = load(field.owner);
        if (type == null) return false;
        for (Class<?> each = type; each != null; each = each.getSuperclass()) {
            Field found;
            try {
                found = each.getDeclaredField(field.name);
            } catch (NoSuchFieldException | LinkageError e) {
                continue;
            }
            if (Modifier.isPublic(found.getModifiers()) || Modifier.isProtected(found.getModifiers())) return false;
            String base = Character.toUpperCase(field.name.charAt(0)) + field.name.substring(1);
            for (String prefix : new String[] {"get", "is"}) {
                try {
                    Method access = type.getMethod(prefix + base);
                    String returned = Type.getDescriptor(access.getReturnType());
                    MethodInsnNode call = new MethodInsnNode(Opcodes.INVOKEVIRTUAL, field.owner, access.getName(), "()" + returned, false);
                    method.instructions.set(field, call);
                    if (!returned.equals(field.desc) && field.desc.startsWith("L")) method.instructions.insert(call, new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST, Type.getType(field.desc).getInternalName()));
                    return true;
                } catch (NoSuchMethodException | LinkageError e) {
                    // The other prefix.
                }
            }
            return false;
        }
        return false;
    }

    private void checkMember(String owner, String name, String desc, boolean isField, Set<String> seen) {
        if (owner.startsWith("[") || owner.startsWith("java/") || owner.startsWith("com/michaelsebero/") || this.modClasses.contains(owner)) return;
        if (!seen.add(owner + "." + name + desc)) return;
        String adapter = adapterFor(owner);
        Class<?> type = load(owner);
        if (adapter != null && !name.equals("<init>")) {
            Class<?> adapted = load(adapter);
            if (adapted != null) type = adapted;
        }
        if (type == null) {
            if (owner.startsWith("net/minecraft/") || owner.startsWith("net/minecraftforge/") || owner.startsWith("cpw/")) Report107.missingClass(owner);
            return;
        }
        if (name.equals("<init>")) {
            if (!hasConstructor(type, Type.getArgumentTypes(desc).length)) Report107.missingMember(owner, name, desc);
            return;
        }
        boolean found = isField ? hasField(type, name) : hasMethod(type, name, Type.getArgumentTypes(desc).length);
        if (!found) Report107.missingMember(owner, name, desc);
    }

    private Class<?> load(String internal) {
        // A copy of an adapter isn't loadable here: its members are those of its templates, which are.
        // A copy of an adapter isn't loadable here: for the game's members it has, the game class it stands on.
        Object[] spec = internal == null ? null : this.generated.get(internal);
        if (spec != null) return (Class<?>) spec[1];
        if (this.loaded.containsKey(internal)) return this.loaded.get(internal);
        Class<?> type = null;
        try {
            type = Class.forName(internal.replace('/', '.'), false, this.game);
        } catch (ClassNotFoundException | LinkageError ignored) {
        }
        this.loaded.put(internal, type);
        return type;
    }

    private static boolean hasConstructor(Class<?> type, int arguments) {
        try {
            for (java.lang.reflect.Constructor<?> constructor : type.getDeclaredConstructors()) if (constructor.getParameterTypes().length == arguments) return true;
        } catch (LinkageError ignored) {
        }
        return false;
    }

    private static boolean hasMethod(Class<?> type, String name, int arguments) {
        for (Class<?> each = type; each != null; each = each.getSuperclass()) {
            try {
                for (Method method : each.getDeclaredMethods()) if (method.getName().equals(name) && method.getParameterTypes().length == arguments && !Modifier.isPrivate(method.getModifiers())) return true;
                for (Class<?> itf : each.getInterfaces()) if (hasMethod(itf, name, arguments)) return true;
            } catch (LinkageError ignored) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasField(Class<?> type, String name) {
        for (Class<?> each = type; each != null; each = each.getSuperclass()) {
            try {
                for (Field field : each.getDeclaredFields()) if (field.getName().equals(name) && !Modifier.isPrivate(field.getModifiers())) return true;
                for (Class<?> itf : each.getInterfaces()) if (hasField(itf, name)) return true;
            } catch (LinkageError ignored) {
                return true;
            }
        }
        return false;
    }
}
