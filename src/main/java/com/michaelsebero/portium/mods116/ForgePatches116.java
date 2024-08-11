package com.michaelsebero.portium.mods116;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Forge 1.16's patches to Minecraft 1.16.5's classes that 1.16 mods rely on, made to the copies Portium runs (Mojang's
 * classes, unpatched), by SRG names as they're read. Only what's needed is redone, each from what Forge's patch does.
 */
final class ForgePatches116 {

    private static final String BUFFER_BUILDER = "net/minecraft/client/renderer/BufferBuilder";
    private static final String VERTEX_FORMAT = "Lnet/minecraft/client/renderer/vertex/VertexFormat;";

    static void apply(ClassNode node) {
        if (BUFFER_BUILDER.equals(node.name)) bufferBuilder(node);
        if (FOOD_BUILDER.equals(node.name)) foodBuilder(node);
        if (MUSIC_DISC.equals(node.name)) musicDisc(node);
        if ("net/minecraft/world/biome/Biome$Builder".equals(node.name)) biomeBuilder(node);
        if ("net/minecraft/potion/PotionBrewing$MixPredicate".equals(node.name)) mixPredicate(node);
        if ("net/minecraft/resources/ResourcePackList".equals(node.name)) packFinders(node);
        if (VECTOR_3F.equals(node.name)) vector3f(node);
        if ("net/minecraft/item/BowItem".equals(node.name)) bowItem(node);
        if ("net/minecraft/block/WoodType".equals(node.name)) woodType(node);
        if ("com/mojang/blaze3d/vertex/IVertexBuilder".equals(node.name)) vertexBuilder(node);
        if ("net/minecraft/client/gui/widget/list/AbstractList".equals(node.name)) abstractList(node);
        if (MATRIX_4F.equals(node.name)) matrix4f(node);
        if (REGISTRY_KEY.equals(node.name)) registryKey(node);
        if (CODEC_ONLY.contains(node.name)) codecsWithoutInit(node);
        else guardCodecs(node);
        if ("net/minecraft/village/PointOfInterestType".equals(node.name)) skipDuplicateStates(node);
        if ("net/minecraft/world/gen/settings/DimensionStructuresSettings".equals(node.name)) structuresWithoutDefaults(node);
        // Forge 1.16's access transformer makes the structures that shape terrain writable; mods add theirs (Wither Storm).
        if ("net/minecraft/world/gen/feature/structure/Structure".equals(node.name)) {
            for (org.objectweb.asm.tree.FieldNode field : node.fields) {
                if ("field_236384_t_".equals(field.name)) field.access &= ~Opcodes.ACC_FINAL;
            }
        }
        if (DATA_REGISTRIES.equals(node.name)) node.methods.removeIf(method -> !DATA_REGISTRY_GETTERS.contains(method.name));
    }

    /**
     * Classes whose static initialiser only makes their codec, out of 1.16's registry of such codecs, which Portium
     * doesn't have: left without (nothing of Portium's saves or reads them by codec), so the classes can be used.
     */
    /**
     * 1.16's point-of-interest types each claim their blocks' states, and two claiming one state is an error. Here
     * several 1.16 blocks are one 1.12 block (every bed colour is 1.12's bed), so the second claim is skipped: the
     * error made in the state-claiming lambda is dropped instead of thrown.
     */
    private static void skipDuplicateStates(ClassNode node) {
        for (MethodNode method : node.methods) {
            if (!"func_234169_a_".equals(method.name)) continue;
            for (org.objectweb.asm.tree.AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn.getOpcode() == Opcodes.ATHROW) {
                    InsnNode pop = new InsnNode(Opcodes.POP);
                    method.instructions.set(insn, pop);
                    insn = pop;
                }
            }
        }
    }

    /**
     * 1.16's structure settings check, as the class is first used, that every registered structure has default spacing,
     * which holds in 1.16 because the class is used before mods register theirs. Here it may be first used after (a mod
     * adding its own structures' spacing, Cataclysm), so a structure without defaults is let be.
     */
    private static void structuresWithoutDefaults(ClassNode node) {
        // Forge 1.16 makes the default spacing and a world's spacing map writable (its access transformer), and mods
        // set them so (Cataclysm adds its structures to both).
        for (org.objectweb.asm.tree.FieldNode field : node.fields) {
            if ("field_236191_b_".equals(field.name) || "field_236193_d_".equals(field.name)) field.access &= ~Opcodes.ACC_FINAL;
        }
        for (MethodNode method : node.methods) {
            if (!"<clinit>".equals(method.name)) continue;
            for (org.objectweb.asm.tree.AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn.getOpcode() == Opcodes.ATHROW) {
                    InsnNode pop = new InsnNode(Opcodes.POP);
                    method.instructions.set(insn, pop);
                    insn = pop;
                }
            }
        }
    }

    private static final String DATA_REGISTRIES = "net/minecraft/resources/DataPackRegistries";
    /**
     * What's kept of 1.16's server data registries, which Portium makes without their constructor and fills with
     * what it has (the recipes, the data's resource manager): the getters. The rest builds and reloads 1.16's own
     * managers, which 1.12 has others of.
     */
    private static final java.util.Set<String> DATA_REGISTRY_GETTERS = new java.util.HashSet<>(java.util.Arrays.asList(
            "func_240960_a_", "func_240964_b_", "func_240965_c_", "func_240967_e_", "func_240968_f_", "func_240969_g_", "func_240970_h_"));

    private static final java.util.Set<String> CODEC_ONLY = new java.util.HashSet<>(java.util.Arrays.asList(
            "net/minecraft/world/gen/ChunkGenerator", "net/minecraft/world/biome/provider/BiomeProvider", "net/minecraft/world/gen/NoiseChunkGenerator",
            // Their vanilla types are 1.12's serializers (registered by 1.12); the static helpers stay.
            "net/minecraft/loot/conditions/LootConditionManager", "net/minecraft/loot/functions/LootFunctionManager"));

    /**
     * Forge's {@code customArrow(arrow)} on the bow, which a bow's release passes the arrow it made through (Ars's spell
     * bow makes its spell arrows there).
     */
    private static void bowItem(ClassNode node) {
        String arrow = "Lnet/minecraft/entity/projectile/AbstractArrowEntity;";
        String desc = "(" + arrow + ")" + arrow;
        if (declares(node, "customArrow", desc)) return;
        MethodNode custom = new MethodNode(Opcodes.ACC_PUBLIC, "customArrow", desc, null, null);
        custom.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        custom.instructions.add(new InsnNode(Opcodes.ARETURN));
        custom.maxStack = 1;
        custom.maxLocals = 2;
        node.methods.add(custom);
        for (MethodNode method : node.methods) {
            if (!"func_77615_a".equals(method.name)) continue;
            for (org.objectweb.asm.tree.AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode && "func_200887_a".equals(((MethodInsnNode) insn).name)) {
                    org.objectweb.asm.tree.InsnList call = new org.objectweb.asm.tree.InsnList();
                    call.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    call.add(new InsnNode(Opcodes.SWAP));
                    call.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, "customArrow", desc, false));
                    method.instructions.insert(insn, call);
                    method.maxStack += 1;
                    break;
                }
            }
        }
    }

    /**
     * Forge's {@code addVertexData(entry, quad, red, green, blue, alpha, light, overlay)} on the vertex builder (Ars
     * draws its intangible blocks' quads with it): vanilla's quad drawing at that colour (its alpha is the quad's).
     */
    private static void vertexBuilder(ClassNode node) {
        String entry = "Lcom/mojang/blaze3d/matrix/MatrixStack$Entry;";
        String quad = "Lnet/minecraft/client/renderer/model/BakedQuad;";
        String desc = "(" + entry + quad + "FFFFII)V";
        if (declares(node, "addVertexData", desc)) return;
        MethodNode add = new MethodNode(Opcodes.ACC_PUBLIC, "addVertexData", desc, null, null);
        add.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        add.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        add.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        add.instructions.add(new VarInsnNode(Opcodes.FLOAD, 3));
        add.instructions.add(new VarInsnNode(Opcodes.FLOAD, 4));
        add.instructions.add(new VarInsnNode(Opcodes.FLOAD, 5));
        add.instructions.add(new VarInsnNode(Opcodes.ILOAD, 7));
        add.instructions.add(new VarInsnNode(Opcodes.ILOAD, 8));
        add.instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, node.name, "func_227889_a_", "(" + entry + quad + "FFFII)V", true));
        add.instructions.add(new InsnNode(Opcodes.RETURN));
        add.maxStack = 8;
        add.maxLocals = 9;
        node.methods.add(add);
    }

    /** Forge's getters of a widget list's bounds (Create's config screens size themselves by them). */
    private static void abstractList(ClassNode node) {
        String[][] getters = {{"getWidth", "field_230670_d_"}, {"getHeight", "field_230671_e_"}, {"getTop", "field_230672_i_"},
                {"getBottom", "field_230673_j_"}, {"getRight", "field_230674_k_"}, {"getLeft", "field_230675_l_"}};
        for (String[] getter : getters) {
            if (declares(node, getter[0], "()I")) continue;
            MethodNode get = new MethodNode(Opcodes.ACC_PUBLIC, getter[0], "()I", null, null);
            get.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            get.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, node.name, getter[1], "I"));
            get.instructions.add(new InsnNode(Opcodes.IRETURN));
            get.maxStack = 1;
            get.maxLocals = 1;
            node.methods.add(get);
        }
    }

    private static final String REGISTRY_KEY = "net/minecraft/util/RegistryKey";

    /** Forge's {@code getRegistryName()} of a registry key: the name of the registry it's a key of. */
    private static void registryKey(ClassNode node) {
        if (declares(node, "getRegistryName", "()Lnet/minecraft/util/ResourceLocation;")) return;
        MethodNode name = new MethodNode(Opcodes.ACC_PUBLIC, "getRegistryName", "()Lnet/minecraft/util/ResourceLocation;", null, null);
        name.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        name.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, REGISTRY_KEY, "field_240899_b_", "Lnet/minecraft/util/ResourceLocation;"));
        name.instructions.add(new InsnNode(Opcodes.ARETURN));
        name.maxStack = 1;
        name.maxLocals = 1;
        node.methods.add(name);
    }

    /**
     * A class whose static initialiser only makes its codec (see {@link #CODEC_ONLY}) loses it, and its codec fields are a codec
     * of nothing instead of null, so a mod that builds its own codec on them (Quark's and Botania's chunk generators) can make it.
     */
    /** A 1.16 class's codecs built as it loads go through CodecGlue, which gives an empty codec where one can't be built. */
    private static void guardCodecs(ClassNode node) {
        for (MethodNode method : node.methods) {
            if (!"<clinit>".equals(method.name)) continue;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode) || insn.getOpcode() != Opcodes.INVOKESTATIC) continue;
                MethodInsnNode call = (MethodInsnNode) insn;
                if (!"com/mojang/serialization/codecs/RecordCodecBuilder".equals(call.owner)) continue;
                if (!"create".equals(call.name) && !"mapCodec".equals(call.name)) continue;
                call.owner = "com/michaelsebero/portium/mods116/host/CodecGlue";
                call.itf = false;
            }
        }
    }

    private static void codecsWithoutInit(ClassNode node) {
        node.methods.removeIf(method -> "<clinit>".equals(method.name));
        MethodNode init = new MethodNode(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
        boolean any = false;
        for (org.objectweb.asm.tree.FieldNode field : node.fields) {
            if ((field.access & Opcodes.ACC_STATIC) == 0) continue;
            String holder = "Lcom/mojang/serialization/Codec;".equals(field.desc) ? "com/mojang/serialization/Codec"
                    : "Lcom/mojang/serialization/MapCodec;".equals(field.desc) ? "com/mojang/serialization/MapCodec" : null;
            if (holder == null) continue;
            init.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
            init.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, holder, "unit", "(Ljava/lang/Object;)L" + holder + ";", false));
            init.instructions.add(new FieldInsnNode(Opcodes.PUTSTATIC, node.name, field.name, field.desc));
            field.access &= ~Opcodes.ACC_FINAL;
            any = true;
        }
        if (!any) return;
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        init.maxStack = 1;
        init.maxLocals = 0;
        node.methods.add(init);
    }

    private static final String VECTOR_3F = "net/minecraft/util/math/vector/Vector3f";

    /** Forge's {@code setX}, {@code setY} and {@code setZ} on the float vector (GeckoLib sets a cube's size and pivot with them). */
    private static void vector3f(ClassNode node) {
        String[][] setters = {{"setX", "field_229184_g_"}, {"setY", "field_229185_h_"}, {"setZ", "field_229186_i_"}};
        for (String[] setter : setters) {
            if (declares(node, setter[0], "(F)V")) continue;
            MethodNode set = new MethodNode(Opcodes.ACC_PUBLIC, setter[0], "(F)V", null, null);
            set.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            set.instructions.add(new VarInsnNode(Opcodes.FLOAD, 1));
            set.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, VECTOR_3F, setter[1], "F"));
            set.instructions.add(new InsnNode(Opcodes.RETURN));
            set.maxStack = 2;
            set.maxLocals = 2;
            node.methods.add(set);
        }
    }

    /** Forge's {@code addPackFinder(finder)} on the list of resource packs: nothing reads this list here, so a finder given is not kept. */
    private static void packFinders(ClassNode node) {
        String desc = "(Lnet/minecraft/resources/IPackFinder;)V";
        if (declares(node, "addPackFinder", desc)) return;
        MethodNode add = new MethodNode(Opcodes.ACC_PUBLIC, "addPackFinder", desc, null, null);
        add.instructions.add(new InsnNode(Opcodes.RETURN));
        add.maxStack = 0;
        add.maxLocals = 2;
        node.methods.add(add);
    }

    /**
     * Forge bounds a brew mix's types to registry entries, so its constructor takes those where vanilla's takes objects: a mod finds
     * the constructor by reflection with those types (Quark's potion reflection), so one taking them calls the other.
     */
    private static void mixPredicate(ClassNode node) {
        String entry = "Lnet/minecraftforge/registries/ForgeRegistryEntry;";
        String desc = "(" + entry + "Lnet/minecraft/item/crafting/Ingredient;" + entry + ")V";
        if (declares(node, "<init>", desc)) return;
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", desc, null, null);
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 3));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, node.name, "<init>", "(Ljava/lang/Object;Lnet/minecraft/item/crafting/Ingredient;Ljava/lang/Object;)V", false));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        init.maxStack = 4;
        init.maxLocals = 4;
        node.methods.add(init);
    }

    /** Forge's {@code WoodType.create(name)}: a wood type of a mod's (Tinkers' Construct's), which on 1.16 picks a sign texture. */
    private static void woodType(ClassNode node) {
        String desc = "(Ljava/lang/String;)Lnet/minecraft/block/WoodType;";
        if (declares(node, "create", desc) || !declares(node, "<init>", "(Ljava/lang/String;)V")) return;
        MethodNode create = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "create", desc, null, null);
        create.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.NEW, node.name));
        create.instructions.add(new InsnNode(Opcodes.DUP));
        create.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        create.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, node.name, "<init>", "(Ljava/lang/String;)V", false));
        create.instructions.add(new InsnNode(Opcodes.ARETURN));
        create.maxStack = 3;
        create.maxLocals = 1;
        node.methods.add(create);
    }

    private static final String MUSIC_DISC = "net/minecraft/item/MusicDiscItem";

    /**
     * Forge's constructor taking a supplier of the disc's sound, which a mod's own disc class calls up to. The sound is
     * asked at once if it is there; a mod that registers its sounds after its items (BOP) gets it on the first
     * {@code getSound()} (kept in {@code portium$sound}).
     */
    private static void musicDisc(ClassNode node) {
        String desc = "(ILjava/util/function/Supplier;Lnet/minecraft/item/Item$Properties;)V";
        if (declares(node, "<init>", desc)) return;
        String shims = "com/michaelsebero/portium/mods116/shim/ItemShims116";
        node.fields.add(new org.objectweb.asm.tree.FieldNode(Opcodes.ACC_PUBLIC, "portium$sound", "Ljava/util/function/Supplier;", null, null));
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", desc, null, null);
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new VarInsnNode(Opcodes.ILOAD, 1));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, shims, "soundIfMade", "(Ljava/util/function/Supplier;)Ljava/lang/Object;", false));
        init.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST, "net/minecraft/util/SoundEvent"));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 3));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, MUSIC_DISC, "<init>", "(ILnet/minecraft/util/SoundEvent;Lnet/minecraft/item/Item$Properties;)V", false));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        init.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, MUSIC_DISC, "portium$sound", "Ljava/util/function/Supplier;"));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        init.maxStack = 4;
        init.maxLocals = 4;
        node.methods.add(init);
        // getSound(): the supplier's sound once it is made (no branches added, so the frames stand).
        for (MethodNode method : node.methods) {
            if (!"func_185075_h".equals(method.name) || method.instructions.size() == 0) continue;
            org.objectweb.asm.tree.InsnList resolve = new org.objectweb.asm.tree.InsnList();
            resolve.add(new VarInsnNode(Opcodes.ALOAD, 0));
            resolve.add(new MethodInsnNode(Opcodes.INVOKESTATIC, shims, "resolveDiscSound", "(Ljava/lang/Object;)V", false));
            method.instructions.insert(resolve);
            method.maxStack = Math.max(method.maxStack, 1);
        }
    }

    /**
     * 1.16's biome builder makes Minecraft 1.16.5's biome, but a mod's biome type is 1.12's (and its {@code build()} returns
     * one, so the class didn't even verify): it builds a 1.12 biome from its settings instead (BiomeShims116.build).
     */
    private static void biomeBuilder(ClassNode node) {
        for (MethodNode method : node.methods) {
            if (!"func_242455_a".equals(method.name) || !method.desc.startsWith("()")) continue;
            method.instructions.clear();
            method.tryCatchBlocks.clear();
            if (method.localVariables != null) method.localVariables.clear();
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/michaelsebero/portium/mods116/shim/BiomeShims116", "build",
                    "(Ljava/lang/Object;)L" + ModernMappings.LEGACY + "net/minecraft/world/biome/Biome;", false));
            method.instructions.add(new InsnNode(Opcodes.ARETURN));
            method.maxStack = 1;
            method.maxLocals = 1;
        }
    }

    private static final String FOOD_BUILDER = "net/minecraft/item/Food$Builder";

    /**
     * Forge's {@code effect(Supplier<EffectInstance>, float)} on the food builder (a mod's food names its effects
     * without reading the registry while its items are made): the supplier is asked at once, which is when 1.16 code
     * built with the vanilla one would have made the effect.
     */
    private static void foodBuilder(ClassNode node) {
        String builder = "L" + FOOD_BUILDER + ";";
        String desc = "(Ljava/util/function/Supplier;F)" + builder;
        if (declares(node, "effect", desc)) return;
        MethodNode effect = new MethodNode(Opcodes.ACC_PUBLIC, "effect", desc, null, null);
        effect.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        effect.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        effect.instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "java/util/function/Supplier", "get", "()Ljava/lang/Object;", true));
        effect.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST, "net/minecraft/potion/EffectInstance"));
        effect.instructions.add(new VarInsnNode(Opcodes.FLOAD, 2));
        effect.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, FOOD_BUILDER, "func_221452_a", "(Lnet/minecraft/potion/EffectInstance;F)" + builder, false));
        effect.instructions.add(new InsnNode(Opcodes.ARETURN));
        effect.maxStack = 3;
        effect.maxLocals = 3;
        node.methods.add(effect);
    }

    private static final String MATRIX_4F = "net/minecraft/util/math/vector/Matrix4f";
    /** Matrix4f's sixteen floats, m00 to m33 row by row, by SRG name. */
    private static final String[] MATRIX_4F_FIELDS = {"field_226575_a_", "field_226576_b_", "field_226577_c_", "field_226578_d_", "field_226579_e_",
            "field_226580_f_", "field_226581_g_", "field_226582_h_", "field_226583_i_", "field_226584_j_", "field_226585_k_", "field_226586_l_",
            "field_226587_m_", "field_226588_n_", "field_226589_o_", "field_226590_p_"};

    /**
     * Forge's additions to the 4x4 matrix, which render libraries use (Flywheel works out its view projection with
     * them): a constructor from sixteen floats row by row, {@code set} copying another matrix, {@code multiplyBackward}
     * (this becomes other times this) and {@code setTranslation}.
     */
    private static void matrix4f(ClassNode node) {
        String self = "L" + MATRIX_4F + ";";
        if (!declares(node, "<init>", "([F)V")) {
            MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "([F)V", null, null);
            init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false));
            for (int i = 0; i < 16; i++) {
                init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
                init.instructions.add(new org.objectweb.asm.tree.IntInsnNode(Opcodes.BIPUSH, i));
                init.instructions.add(new InsnNode(Opcodes.FALOAD));
                init.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, MATRIX_4F, MATRIX_4F_FIELDS[i], "F"));
            }
            init.instructions.add(new InsnNode(Opcodes.RETURN));
            init.maxStack = 3;
            init.maxLocals = 2;
            node.methods.add(init);
        }
        if (!declares(node, "set", "(" + self + ")V")) {
            MethodNode set = new MethodNode(Opcodes.ACC_PUBLIC, "set", "(" + self + ")V", null, null);
            for (String field : MATRIX_4F_FIELDS) {
                set.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                set.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
                set.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, MATRIX_4F, field, "F"));
                set.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, MATRIX_4F, field, "F"));
            }
            set.instructions.add(new InsnNode(Opcodes.RETURN));
            set.maxStack = 2;
            set.maxLocals = 2;
            node.methods.add(set);
        }
        if (!declares(node, "multiplyBackward", "(" + self + ")V")) {
            // Matrix4f copy = other.copy(); copy.mul(this); this.set(copy);
            MethodNode backward = new MethodNode(Opcodes.ACC_PUBLIC, "multiplyBackward", "(" + self + ")V", null, null);
            backward.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            backward.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, MATRIX_4F, "func_226601_d_", "()" + self, false));
            backward.instructions.add(new VarInsnNode(Opcodes.ASTORE, 2));
            backward.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
            backward.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            backward.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, MATRIX_4F, "func_226595_a_", "(" + self + ")V", false));
            backward.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            backward.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
            backward.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, MATRIX_4F, "set", "(" + self + ")V", false));
            backward.instructions.add(new InsnNode(Opcodes.RETURN));
            backward.maxStack = 2;
            backward.maxLocals = 3;
            node.methods.add(backward);
        }
        if (!declares(node, "setTranslation", "(FFF)V")) {
            MethodNode translation = new MethodNode(Opcodes.ACC_PUBLIC, "setTranslation", "(FFF)V", null, null);
            int[][] slots = {{1, 3}, {2, 7}, {3, 11}};
            for (int[] slot : slots) {
                translation.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                translation.instructions.add(new VarInsnNode(Opcodes.FLOAD, slot[0]));
                translation.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, MATRIX_4F, MATRIX_4F_FIELDS[slot[1]], "F"));
            }
            translation.instructions.add(new InsnNode(Opcodes.RETURN));
            translation.maxStack = 2;
            translation.maxLocals = 4;
            node.methods.add(translation);
        }
    }

    private static boolean declares(ClassNode node, String name, String desc) {
        for (MethodNode method : node.methods) {
            if (method.name.equals(name) && method.desc.equals(desc)) return true;
        }
        return false;
    }

    /**
     * The buffer builder's finished vertices come as a slice of its buffer, which Java makes big-endian whatever the
     * buffer's order; Forge keeps the buffer's order, as mods read the vertices back (Flywheel's reader). Forge also
     * adds {@code getVertexFormat()}.
     */
    private static void bufferBuilder(ClassNode node) {
        for (MethodNode method : node.methods) {
            if (!"func_227832_f_".equals(method.name)) continue;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn.getOpcode() != Opcodes.INVOKEVIRTUAL) continue;
                MethodInsnNode call = (MethodInsnNode) insn;
                if (!"java/nio/ByteBuffer".equals(call.owner) || !"slice".equals(call.name)) continue;
                MethodInsnNode nativeOrder = new MethodInsnNode(Opcodes.INVOKESTATIC, "java/nio/ByteOrder", "nativeOrder", "()Ljava/nio/ByteOrder;", false);
                MethodInsnNode order = new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/nio/ByteBuffer", "order", "(Ljava/nio/ByteOrder;)Ljava/nio/ByteBuffer;", false);
                method.instructions.insert(call, order);
                method.instructions.insert(call, nativeOrder);
                method.maxStack += 1;
                break;
            }
        }
        boolean hasFormatGetter = false;
        for (MethodNode method : node.methods) hasFormatGetter |= "getVertexFormat".equals(method.name);
        if (!hasFormatGetter) {
            MethodNode getter = new MethodNode(Opcodes.ACC_PUBLIC, "getVertexFormat", "()" + VERTEX_FORMAT, null, null);
            getter.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            getter.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, node.name, "field_179011_q", VERTEX_FORMAT));
            getter.instructions.add(new InsnNode(Opcodes.ARETURN));
            getter.maxStack = 1;
            getter.maxLocals = 1;
            node.methods.add(getter);
        }
    }

    private ForgePatches116() {}
}
