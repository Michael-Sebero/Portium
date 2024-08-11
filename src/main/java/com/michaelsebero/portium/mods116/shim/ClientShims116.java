package com.michaelsebero.portium.mods116.shim;

import net.minecraft.client.resources.Language;

/** 1.16's client methods 1.12 has otherwise. Client only. */
public final class ClientShims116 {

    /** Mojang's {@code language.getCode()}: 1.12's language code. */
    public static String languageCode(Language language) {
        return language.getLanguageCode();
    }

    /** {@code blockColors.getColor(state, world, pos, tintIndex)}. */
    public static int blockColor(net.minecraft.client.renderer.color.BlockColors colors, net.minecraft.block.state.IBlockState state,
                                 @javax.annotation.Nullable net.minecraft.world.IBlockAccess world, @javax.annotation.Nullable net.minecraft.util.math.BlockPos pos, int tintIndex) {
        return colors.colorMultiplier(state, world, pos, tintIndex);
    }

    /** 1.16's particle atlas: its sprites are in 1.12's block atlas. */
    public static net.minecraft.util.ResourceLocation particleAtlas() {
        return net.minecraft.client.renderer.texture.TextureMap.LOCATION_BLOCKS_TEXTURE;
    }

    public static boolean fancyGraphics(Object settings) {
        return ((net.minecraft.client.settings.GameSettings) settings).fancyGraphics;
    }

    public static net.minecraft.client.settings.KeyBinding self(net.minecraft.client.settings.KeyBinding binding) {
        return binding;
    }

    private static Language english;

    /** {@code languageManager.getSelected()}: never null (English until the languages have loaded). */
    public static Language currentLanguage(net.minecraft.client.resources.LanguageManager manager) {
        Language current = manager.getCurrentLanguage();
        if (current != null) return current;
        if (english == null) english = new Language("en_us", "US", "English", false);
        return english;
    }

    public static String languageName(Language language) {
        return language.toString();
    }

    /** Forge 1.16's {@code item.getItemStackTileEntityRenderer()}: Forge 1.12's. */
    public static net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer itemRenderer(net.minecraft.item.Item item) {
        return item.getTileEntityItemStackRenderer();
    }

    public static boolean shiftDown() {
        return net.minecraft.client.gui.GuiScreen.isShiftKeyDown();
    }

    public static boolean controlDown() {
        return net.minecraft.client.gui.GuiScreen.isCtrlKeyDown();
    }

    public static boolean altDown() {
        return net.minecraft.client.gui.GuiScreen.isAltKeyDown();
    }

    /** 1.16's {@code keyBinding.func_238171_j_()}: the bound key's name, as a component (1.12's display name). */
    public static net.minecraft.util.text.ITextComponent keyMessage(net.minecraft.client.settings.KeyBinding binding) {
        return new net.minecraft.util.text.TextComponentString(binding.getDisplayName());
    }

    /** 1.16's {@code BiomeColors}: 1.12's blended biome colours at a position. */
    public static int grassColor(net.minecraft.world.IBlockAccess world, net.minecraft.util.math.BlockPos pos) {
        return net.minecraft.world.biome.BiomeColorHelper.getGrassColorAtPos(world, pos);
    }

    public static int foliageColor(net.minecraft.world.IBlockAccess world, net.minecraft.util.math.BlockPos pos) {
        return net.minecraft.world.biome.BiomeColorHelper.getFoliageColorAtPos(world, pos);
    }

    public static int waterColor(net.minecraft.world.IBlockAccess world, net.minecraft.util.math.BlockPos pos) {
        return net.minecraft.world.biome.BiomeColorHelper.getWaterColorAtPos(world, pos);
    }

    private ClientShims116() {}

    /** 1.16's {@code new ConfirmOpenLinkScreen(callback, url, trusted)}: 1.12's, answering the callback. */
    public static net.minecraft.client.gui.GuiConfirmOpenLink confirmOpenLink(Object callback, String url, boolean trusted) {
        // fastutil's BooleanConsumer is newer than 1.12's fastutil: the 1.16 runtime's, called by name.
        return new net.minecraft.client.gui.GuiConfirmOpenLink((result, id) -> {
            try {
                callback.getClass().getMethod("accept", boolean.class).invoke(callback, result);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Can't answer " + callback, e);
            }
        }, url, 0, trusted);
    }

    /** 1.16's {@code keyShift} ({@code field_228046_af_}; 1.12's sneak key has another id). */
    public static net.minecraft.client.settings.KeyBinding sneakKey(Object settings) {
        return ((net.minecraft.client.settings.GameSettings) settings).keyBindSneak;
    }

    /** 1.16's movement input {@code sneaking} ({@code field_228350_h_}): 1.12's {@code sneak}. */
    public static boolean sneaking(net.minecraft.util.MovementInput input) {
        return input.sneak;
    }

    public static void setSneaking(net.minecraft.util.MovementInput input, boolean sneaking) {
        input.sneak = sneaking;
    }

    /**
     * Forge 1.16 registers an entity's renderer by its type; Forge 1.12 by its class, and only before the render
     * manager is made, which 1.16 mods' client setup comes after: so it also goes straight into the render manager.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void registerEntityRenderer(com.michaelsebero.portium.modern.mc.entity.EntityType type,
                                              net.minecraftforge.fml.client.registry.IRenderFactory factory) {
        Class entityClass = type.getEntityClass();
        if (entityClass == null) return;
        net.minecraftforge.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(entityClass, factory);
        net.minecraft.client.renderer.entity.RenderManager manager = net.minecraft.client.Minecraft.getMinecraft().getRenderManager();
        if (manager == null) return;
        try {
            java.util.Map renderers = net.minecraftforge.fml.common.ObfuscationReflectionHelper.getPrivateValue(
                    net.minecraft.client.renderer.entity.RenderManager.class, manager, "field_78729_o");
            renderers.put(entityClass, factory.createRenderFor(manager));
        } catch (RuntimeException | LinkageError e) {
            org.apache.logging.log4j.LogManager.getLogger("Portium/1.16.5").warn("Couldn't make the renderer for {}", entityClass.getName(), e);
        }
    }

    /**
     * The 1.16 widgets mods added to 1.12 screens as they were set up (Forge 1.16's {@code InitGuiEvent} widgets:
     * Patchouli's inventory book button, Create's menu button). 1.12's screens only know their buttons, so these are
     * drawn and clicked from Forge 1.12's screen events ({@code ModernClientEvents}). Reset each time a screen sets up.
     */
    private static final java.util.Map<net.minecraft.client.gui.GuiScreen, java.util.List<com.michaelsebero.portium.mods116.adapter.Widget116>> EXTRA_WIDGETS =
            new java.util.WeakHashMap<>();

    public static java.util.List<com.michaelsebero.portium.mods116.adapter.Widget116> extraWidgets(net.minecraft.client.gui.GuiScreen screen) {
        java.util.List<com.michaelsebero.portium.mods116.adapter.Widget116> widgets = EXTRA_WIDGETS.get(screen);
        return widgets == null ? java.util.Collections.<com.michaelsebero.portium.mods116.adapter.Widget116>emptyList() : widgets;
    }

    public static void resetWidgets(net.minecraft.client.gui.GuiScreen screen) {
        EXTRA_WIDGETS.remove(screen);
    }

    /** Forge 1.16's widgets of a screen being set up: those mods added (1.12's buttons aren't 1.16 widgets). */
    @SuppressWarnings("rawtypes")
    public static java.util.List widgets(net.minecraftforge.client.event.GuiScreenEvent.InitGuiEvent event) {
        return EXTRA_WIDGETS.computeIfAbsent(event.getGui(), screen -> new java.util.ArrayList<>());
    }

    public static void addWidget(net.minecraftforge.client.event.GuiScreenEvent.InitGuiEvent event,
                                 com.michaelsebero.portium.mods116.adapter.Widget116 widget) {
        EXTRA_WIDGETS.computeIfAbsent(event.getGui(), screen -> new java.util.ArrayList<>()).add(widget);
    }

    public static void removeWidget(net.minecraftforge.client.event.GuiScreenEvent.InitGuiEvent event,
                                    com.michaelsebero.portium.mods116.adapter.Widget116 widget) {
        java.util.List<com.michaelsebero.portium.mods116.adapter.Widget116> widgets = EXTRA_WIDGETS.get(event.getGui());
        if (widgets != null) widgets.remove(widget);
    }

    /** 1.16's {@code global} sound (heard the same everywhere): 1.12's sound without attenuation. */
    public static boolean isGlobal(net.minecraft.client.audio.PositionedSound sound) {
        return sound.getAttenuationType() == net.minecraft.client.audio.ISound.AttenuationType.NONE;
    }

    /** 1.16's sound priority: 1.12 has none, so it reads as unset and setting it does nothing. */
    public static boolean soundPriority(net.minecraft.client.audio.PositionedSound sound) {
        return false;
    }

    public static void setSoundPriority(net.minecraft.client.audio.PositionedSound sound, boolean priority) {}

    /** 1.16's {@code sound.getX()/getY()/getZ()}, in doubles: 1.12's float getters. */
    public static double positionX(net.minecraft.client.audio.ISound sound) {
        return sound.getXPosF();
    }

    public static double positionY(net.minecraft.client.audio.ISound sound) {
        return sound.getYPosF();
    }

    public static double positionZ(net.minecraft.client.audio.ISound sound) {
        return sound.getZPosF();
    }

    /** 1.16's sound position, in doubles: 1.12's float fields. */
    public static double soundX(net.minecraft.client.audio.PositionedSound sound) {
        return sound.getXPosF();
    }

    public static double soundY(net.minecraft.client.audio.PositionedSound sound) {
        return sound.getYPosF();
    }

    public static double soundZ(net.minecraft.client.audio.PositionedSound sound) {
        return sound.getZPosF();
    }

    public static void setSoundX(net.minecraft.client.audio.PositionedSound sound, double x) {
        com.michaelsebero.portium.mixin.client.AccessorPositionedSound116.class.cast(sound).portium$setX((float) x);
    }

    public static void setSoundY(net.minecraft.client.audio.PositionedSound sound, double y) {
        com.michaelsebero.portium.mixin.client.AccessorPositionedSound116.class.cast(sound).portium$setY((float) y);
    }

    public static void setSoundZ(net.minecraft.client.audio.PositionedSound sound, double z) {
        com.michaelsebero.portium.mixin.client.AccessorPositionedSound116.class.cast(sound).portium$setZ((float) z);
    }

    public static void setGlobal(net.minecraft.client.audio.PositionedSound sound, boolean global) {
        net.minecraftforge.fml.common.ObfuscationReflectionHelper.setPrivateValue(net.minecraft.client.audio.PositionedSound.class, sound,
                global ? net.minecraft.client.audio.ISound.AttenuationType.NONE : net.minecraft.client.audio.ISound.AttenuationType.LINEAR, "field_147666_i");
    }

    /** Forge 1.16's {@code ClientRegistry.bindTileEntityRenderer(type, factory)}: the renderer, made now, bound to the type. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void bindTileEntityRenderer(com.michaelsebero.portium.modern.mc.tileentity.TileEntityType type, java.util.function.Function factory) {
        Object renderer = factory.apply(net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher.instance);
        if (renderer instanceof net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer) {
            com.michaelsebero.portium.client.TileEntityRendering116.register(type, (net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer) renderer);
        }
    }

    /** 1.16's {@code atlas.getTextureLocation()}: 1.12's blocks atlas goes by the same name 1.16's does. */
    /**
     * 1.16's atlases besides the block atlas, whose stitch events mods add their sprites in (a chest's in the chest
     * atlas): 1.12 has only the block atlas, so its stitch is announced to mods once as each of them.
     */
    public static final String[] ATLASES_116 = {"textures/atlas/chest.png", "textures/atlas/shulker_boxes.png", "textures/atlas/beds.png",
            "textures/atlas/banner_patterns.png", "textures/atlas/shield_patterns.png", "textures/atlas/signs.png"};
    /** While the block atlas is announced as another of 1.16's atlases: that atlas's name. */
    @javax.annotation.Nullable
    public static net.minecraft.util.ResourceLocation announcedAtlas;

    public static net.minecraft.util.ResourceLocation atlasLocation(net.minecraft.client.renderer.texture.TextureMap map) {
        if (map == net.minecraft.client.Minecraft.getMinecraft().getTextureMapBlocks()) {
            return announcedAtlas != null ? announcedAtlas : net.minecraft.client.renderer.texture.TextureMap.LOCATION_BLOCKS_TEXTURE;
        }
        return new net.minecraft.util.ResourceLocation(map.getBasePath());
    }

    /** 1.16's {@code atlas.getSprite(name)}. */
    public static net.minecraft.client.renderer.texture.TextureAtlasSprite sprite(net.minecraft.client.renderer.texture.TextureMap map,
                                                                              net.minecraft.util.ResourceLocation name) {
        return map.getAtlasSprite(name.toString());
    }

    /** 1.16's {@code minecraft.getAtlasSpriteGetter(atlas)}: every atlas's sprites are in 1.12's block atlas. */
    public static java.util.function.Function<net.minecraft.util.ResourceLocation, net.minecraft.client.renderer.texture.TextureAtlasSprite> atlasSprites(
            net.minecraft.client.Minecraft minecraft, net.minecraft.util.ResourceLocation atlas) {
        return name -> minecraft.getTextureMapBlocks().getAtlasSprite(name.toString());
    }

    /** Forge 1.16's {@code TextureStitchEvent.Pre.addSprite(name)}. */
    public static boolean addSprite(net.minecraftforge.client.event.TextureStitchEvent.Pre event, net.minecraft.util.ResourceLocation name) {
        event.getMap().registerSprite(name);
        return true;
    }

    /**
     * 1.16's {@code dispatcher.getModelForState(state)}: 1.12's, but nothing where 1.12 answers an invisible block
     * (air) with the missing model; 1.16's air has an empty model. Create's shafts and cogs ask for air's model when
     * they have no bracket, and draw it.
     */
    public static net.minecraft.client.renderer.block.model.IBakedModel modelForState(net.minecraft.client.renderer.BlockRendererDispatcher dispatcher,
                                                                                      net.minecraft.block.state.IBlockState state) {
        return orEmpty(dispatcher.getBlockModelShapes(), state, dispatcher.getModelForState(state));
    }

    /** 1.16's {@code shapes.getModel(state)}, as {@link #modelForState}. */
    public static net.minecraft.client.renderer.block.model.IBakedModel modelFor(net.minecraft.client.renderer.BlockModelShapes shapes,
                                                                                 net.minecraft.block.state.IBlockState state) {
        return orEmpty(shapes, state, shapes.getModelForState(state));
    }

    private static net.minecraft.client.renderer.block.model.IBakedModel orEmpty(net.minecraft.client.renderer.BlockModelShapes shapes,
                                                                                 net.minecraft.block.state.IBlockState state,
                                                                                 net.minecraft.client.renderer.block.model.IBakedModel model) {
        if (state != null && state.getRenderType() == net.minecraft.util.EnumBlockRenderType.INVISIBLE && model == shapes.getModelManager().getMissingModel()) {
            return com.michaelsebero.portium.client.model.EmptyBakedModel.INSTANCE;
        }
        return model;
    }

    /** 1.16's {@code lightTexture.enableLightmap()}: 1.12's lightmap, which its renderer keeps (Create's ponder particles). */
    public static void enableLightmap(Object lightTexture) {
        net.minecraft.client.Minecraft.getMinecraft().entityRenderer.enableLightmap();
    }

    /** 1.16's {@code lightTexture.disableLightmap()}. */
    public static void disableLightmap(Object lightTexture) {
        net.minecraft.client.Minecraft.getMinecraft().entityRenderer.disableLightmap();
    }

    /** 1.16's {@code framebuffer.framebufferClear(onMac)}: 1.12's clear. */
    public static void clearFramebuffer(net.minecraft.client.shader.Framebuffer framebuffer, boolean onMac) {
        framebuffer.framebufferClear();
    }

    /** 1.16's {@code framebuffer.resize(width, height, onMac)}: 1.12's remaking at that size. */
    public static void resizeFramebuffer(net.minecraft.client.shader.Framebuffer framebuffer, int width, int height, boolean onMac) {
        framebuffer.createBindFramebuffer(width, height);
    }

    /** 1.16's {@code tickableSound.finishPlaying()}: done, as 1.12's moving sounds end (Create's machine sounds stop so). */
    public static void finishPlaying(net.minecraft.client.audio.MovingSound sound) {
        ((com.michaelsebero.portium.mixin.client.MovingSoundAccessor) sound).portium$setDonePlaying(true);
    }

    /** Forge 1.16's {@code event.getWindow()} on the overlay events: the window, as 1.16 code sees it. */
    public static com.michaelsebero.portium.modern.mc.client.MainWindow overlayWindow(net.minecraftforge.client.event.RenderGameOverlayEvent event) {
        return com.michaelsebero.portium.modern.mc.client.MainWindow.get();
    }

    /** 1.12's third person view setting (0 first person, 1 behind, 2 in front). */
    public static int thirdPersonView() {
        return net.minecraft.client.Minecraft.getMinecraft().gameSettings.thirdPersonView;
    }

    public static void setThirdPersonView(int view) {
        net.minecraft.client.Minecraft.getMinecraft().gameSettings.thirdPersonView = view;
    }

    /** 1.16's {@code minecraft.getForceUnicodeFont()}. */
    public static boolean forceUnicodeFont(net.minecraft.client.Minecraft minecraft) {
        return minecraft.gameSettings.forceUnicodeFont;
    }

    /** 1.12's particle setting number (0 all, 1 decreased, 2 minimal). */
    public static int particleSetting() {
        return net.minecraft.client.Minecraft.getMinecraft().gameSettings.particleSetting;
    }

    /**
     * 1.16's {@code minecraft.isGameFocused()}: whether the window has the focus. Key presses only reach a window that has it, so a
     * mod asking while it handles one (Curios) is always told yes: a window with the focus lost between the press and the tick
     * would otherwise drop it.
     */
    public static boolean windowFocused(net.minecraft.client.Minecraft minecraft) {
        return true;
    }

    /** 1.16's {@code InventoryScreen.drawEntityOnScreen(x, y, scale, mouseX, mouseY, entity)}: 1.12's. */
    public static void drawEntityOnScreen(int x, int y, int scale, float mouseX, float mouseY, net.minecraft.entity.EntityLivingBase entity) {
        net.minecraft.client.gui.inventory.GuiInventory.drawEntityOnScreen(x, y, scale, mouseX, mouseY, entity);
    }

    /** {@code new BipedArmorLayer(renderer, innerModel, outerModel)}: 1.12's armor layer of the renderer (it makes its own models). */
    public static net.minecraft.client.renderer.entity.layers.LayerBipedArmor armorLayer(Object renderer, Object inner, Object outer) {
        return new net.minecraft.client.renderer.entity.layers.LayerBipedArmor((net.minecraft.client.renderer.entity.RenderLivingBase<?>) renderer);
    }

    /** A layer that draws nothing, for a 1.16 layer 1.12's renderer can't carry. */
    public static net.minecraft.client.renderer.entity.layers.LayerRenderer<net.minecraft.entity.EntityLivingBase> inertLayer(Object renderer) {
        return new net.minecraft.client.renderer.entity.layers.LayerRenderer<net.minecraft.entity.EntityLivingBase>() {
            @Override
            public void doRenderLayer(net.minecraft.entity.EntityLivingBase entity, float limbSwing, float limbSwingAmount, float partialTicks,
                                      float ageInTicks, float netHeadYaw, float headPitch, float scale) {}

            @Override
            public boolean shouldCombineTextures() {
                return false;
            }
        };
    }

    private static net.minecraft.client.renderer.entity.layers.LayerRenderer<net.minecraft.entity.EntityLivingBase> vanillaLayer(Object renderer, Class<?> rendererType,
                                                                                                                            String layer) {
        if (rendererType.isInstance(renderer)) {
            try {
                @SuppressWarnings("unchecked")
                net.minecraft.client.renderer.entity.layers.LayerRenderer<net.minecraft.entity.EntityLivingBase> made =
                        (net.minecraft.client.renderer.entity.layers.LayerRenderer<net.minecraft.entity.EntityLivingBase>)
                                Class.forName("net.minecraft.client.renderer.entity.layers." + layer).getConstructor(rendererType).newInstance(renderer);
                return made;
            } catch (ReflectiveOperationException | RuntimeException e) {
                // Falls to no layer.
            }
        }
        return inertLayer(renderer);
    }

    // 1.16's vanilla layers of a renderer a mod builds on its own (a 1.16 renderer subclass isn't 1.12's, which 1.12's layer asks for).
    public static net.minecraft.client.renderer.entity.layers.LayerRenderer<net.minecraft.entity.EntityLivingBase> creeperChargeLayer(Object renderer) {
        return vanillaLayer(renderer, net.minecraft.client.renderer.entity.RenderCreeper.class, "LayerCreeperCharge");
    }

    public static net.minecraft.client.renderer.entity.layers.LayerRenderer<net.minecraft.entity.EntityLivingBase> elytraLayer(Object renderer) {
        return vanillaLayer(renderer, net.minecraft.client.renderer.entity.RenderLivingBase.class, "LayerElytra");
    }

    public static net.minecraft.client.renderer.entity.layers.LayerRenderer<net.minecraft.entity.EntityLivingBase> sheepWoolLayer(Object renderer) {
        return vanillaLayer(renderer, net.minecraft.client.renderer.entity.RenderSheep.class, "LayerSheepWool");
    }

    public static net.minecraft.client.renderer.entity.layers.LayerRenderer<net.minecraft.entity.EntityLivingBase> slimeGelLayer(Object renderer) {
        return vanillaLayer(renderer, net.minecraft.client.renderer.entity.RenderSlime.class, "LayerSlimeGel");
    }

    public static net.minecraft.client.renderer.entity.layers.LayerRenderer<net.minecraft.entity.EntityLivingBase> strayClothingLayer(Object renderer) {
        return vanillaLayer(renderer, net.minecraft.client.renderer.entity.RenderSkeleton.class, "LayerStrayClothing");
    }

    public static net.minecraft.client.renderer.entity.layers.LayerRenderer<net.minecraft.entity.EntityLivingBase> witherAuraLayer(Object renderer) {
        return vanillaLayer(renderer, net.minecraft.client.renderer.entity.RenderWither.class, "LayerWitherAura");
    }

    public static net.minecraft.client.renderer.entity.layers.LayerRenderer<net.minecraft.entity.EntityLivingBase> wolfCollarLayer(Object renderer) {
        return vanillaLayer(renderer, net.minecraft.client.renderer.entity.RenderWolf.class, "LayerWolfCollar");
    }

    public static net.minecraft.client.renderer.entity.layers.LayerRenderer<net.minecraft.entity.EntityLivingBase> llamaDecorLayer(Object renderer) {
        return vanillaLayer(renderer, net.minecraft.client.renderer.entity.RenderLlama.class, "LayerLlamaDecor");
    }

    /**
     * {@code new TRSRTransformer(consumer, transformationMatrix)}: 1.12's transformer of the matrix (read through 1.16's own
     * writing of its matrix into a float buffer, which keeps its columns together).
     */
    public static net.minecraftforge.client.model.pipeline.TRSRTransformer trsrTransformer(net.minecraftforge.client.model.pipeline.IVertexConsumer parent, Object matrix) {
        try {
            Object floats = matrix.getClass().getMethod("func_227988_c_").invoke(matrix);
            java.nio.FloatBuffer buffer = java.nio.FloatBuffer.allocate(16);
            floats.getClass().getMethod("func_195879_b", java.nio.FloatBuffer.class).invoke(floats, buffer);
            float[] rows = new float[16];
            for (int i = 0; i < 4; i++) {
                for (int j = 0; j < 4; j++) rows[i * 4 + j] = buffer.get(j * 4 + i);
            }
            return new net.minecraftforge.client.model.pipeline.TRSRTransformer(parent,
                    new net.minecraftforge.common.model.TRSRTransformation(new javax.vecmath.Matrix4f(rows)));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Couldn't read a transformation matrix", e);
        }
    }

    /** Forge 1.16's {@code KeyModifier.isKeyCodeModifier(input)}: whether the key is one of the modifier keys. */
    public static boolean isKeyCodeModifier(com.michaelsebero.portium.modern.mc.client.util.InputMappings.Input input) {
        return net.minecraftforge.client.settings.KeyModifier.isKeyCodeModifier(com.michaelsebero.portium.modern.mc.client.util.InputMappings.toLegacy(input));
    }

    /** 1.16's {@code renderManager.renderers}: the renderers by entity type (1.12 keeps them by entity class). */
    public static java.util.Map<Object, Object> renderersByType(net.minecraft.client.renderer.entity.RenderManager manager) {
        java.util.Map<Object, Object> byType = new java.util.LinkedHashMap<>();
        for (java.util.Map.Entry<Class<? extends net.minecraft.entity.Entity>, net.minecraft.client.renderer.entity.Render<? extends net.minecraft.entity.Entity>> entry
                : manager.entityRenderMap.entrySet()) {
            Object type = com.michaelsebero.portium.mods116.ModernEntityTypes.typeOfClass(entry.getKey());
            if (type != null) byType.putIfAbsent(type, entry.getValue());
        }
        return byType;
    }

    /** 1.12's block-breaking particle, whose constructor is protected (1.16's is public: a mod makes them for a block's destroy effects). */
    private static final class DiggingParticle116 extends net.minecraft.client.particle.ParticleDigging {

        DiggingParticle116(net.minecraft.world.World world, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed,
                           net.minecraft.block.state.IBlockState state) {
            super(world, x, y, z, xSpeed, ySpeed, zSpeed, state);
        }
    }

    /** {@code new DiggingParticle(world, x, y, z, xSpeed, ySpeed, zSpeed, state)}. */
    public static net.minecraft.client.particle.ParticleDigging diggingParticle(net.minecraft.world.World world, double x, double y, double z, double xSpeed,
                                                                                double ySpeed, double zSpeed, net.minecraft.block.state.IBlockState state) {
        return new DiggingParticle116(world, x, y, z, xSpeed, ySpeed, zSpeed, state);
    }

    /** Forge 1.16's {@code texture.setBlurMipmap(blur, mipmap)}: 1.12's (by its SRG name in production). */
    public static void setBlurMipmap(Object texture, boolean blur, boolean mipmap) {
        ((net.minecraft.client.renderer.texture.AbstractTexture) texture).setBlurMipmap(blur, mipmap);
    }

    /** Forge 1.16's {@code texture.restoreLastBlurMipmap()}: 1.12's. */
    public static void restoreLastBlurMipmap(Object texture) {
        ((net.minecraft.client.renderer.texture.AbstractTexture) texture).restoreLastBlurMipmap();
    }

    /** Forge 1.16's {@code blockModel.getParentLocation()}: 1.12's. */
    public static net.minecraft.util.ResourceLocation parentLocation(Object model) {
        return ((net.minecraft.client.renderer.block.model.ModelBlock) model).getParentLocation();
    }

    /**
     * {@code new RecipeBookGui()} (1.16's recipe book panel): an inert 1.12 one, which its calls (all no-ops here) never
     * use. Here, not in MiscShims116: a server loading that class would have to load the client's recipe book to check it.
     */
    public static net.minecraft.client.gui.recipebook.GuiRecipeBook recipeBook() {
        return new InertRecipeBook();
    }

    /** The recipe book panel that does nothing, as something a 1.16 screen's children can hold. */
    public static final class InertRecipeBook extends net.minecraft.client.gui.recipebook.GuiRecipeBook implements com.michaelsebero.portium.modern.mc.client.gui.IGuiEventListener {}
}
