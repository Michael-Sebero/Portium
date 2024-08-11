package com.michaelsebero.portium.mods107.shim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;

/** 1.7.10's client statics, on 1.12's (the render manager is the game's, not a static). */
public final class ClientShims107 {

    // ---- Second round (Ars Magica 2 / Witchery): client-only calls ----

    @SuppressWarnings("deprecation")
    public static int blockBrightness(net.minecraft.block.Block block, net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        net.minecraft.util.math.BlockPos pos = new net.minecraft.util.math.BlockPos(x, y, z);
        return world.getBlockState(pos).getPackedLightmapCoords(world, pos);
    }

    /** 1.7.10's {@code player.getHideCape()}. */
    public static boolean hidesCape(net.minecraft.entity.player.EntityPlayer player) {
        return !player.isWearing(net.minecraft.entity.player.EnumPlayerModelParts.CAPE);
    }

    public static com.michaelsebero.portium.mods107.api.GuiAchievement107 guiAchievement(net.minecraft.client.Minecraft minecraft) {
        return com.michaelsebero.portium.mods107.api.GuiAchievement107.INSTANCE;
    }

    public static int drawString(net.minecraft.client.gui.FontRenderer font, String text, int x, int y, int color, boolean shadow) {
        return font.drawString(text, (float) x, (float) y, color, shadow);
    }

    /** 1.7.10's {@code windowClick(window, slot, button, mode, player)}: 1.12 names the mode. */
    public static net.minecraft.item.ItemStack windowClick(net.minecraft.client.multiplayer.PlayerControllerMP controller, int window, int slot, int button, int mode,
                                                         net.minecraft.entity.player.EntityPlayer player) {
        net.minecraft.inventory.ClickType[] types = net.minecraft.inventory.ClickType.values();
        net.minecraft.item.ItemStack result = controller.windowClick(window, slot, button, types[Math.max(0, Math.min(mode, types.length - 1))], player);
        return result.isEmpty() ? null : result;
    }

    /** Forge 1.7.10's {@code renderInventoryItem}: the stack drawn by 1.12's item renderer at the place given. */
    public static boolean renderInventoryItem(com.michaelsebero.portium.mods107.api.RenderBlocks blocks, net.minecraft.client.renderer.texture.TextureManager textures,
                                              net.minecraft.item.ItemStack stack, boolean effect, float z, float x, float y) {
        if (stack == null || stack.isEmpty()) return false;
        net.minecraft.client.Minecraft.getMinecraft().getRenderItem().renderItemAndEffectIntoGUI(stack, (int) x, (int) y);
        return true;
    }

    private static java.lang.reflect.Field Z_LEVEL;

    /** 1.7.10's {@code drawTexturedModelRectFromIcon(x, y, icon, width, height)}: the icon's part of the bound texture. */
    public static void drawIcon(Object gui, int x, int y, com.michaelsebero.portium.mods107.api.IIcon icon, int width, int height) {
        if (icon == null) return;
        float z = 0.0F;
        if (gui instanceof net.minecraft.client.gui.Gui) {
            try {
                if (Z_LEVEL == null) Z_LEVEL = net.minecraftforge.fml.relauncher.ReflectionHelper.findField(net.minecraft.client.gui.Gui.class, "field_73735_i", "zLevel");
                z = Z_LEVEL.getFloat(gui);
            } catch (RuntimeException | IllegalAccessException ignored) {
            }
        }
        net.minecraft.client.renderer.Tessellator tessellator = net.minecraft.client.renderer.Tessellator.getInstance();
        net.minecraft.client.renderer.BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, net.minecraft.client.renderer.vertex.DefaultVertexFormats.POSITION_TEX);
        buffer.pos(x, y + height, z).tex(icon.func_94209_e(), icon.func_94210_h()).endVertex();
        buffer.pos(x + width, y + height, z).tex(icon.func_94212_f(), icon.func_94210_h()).endVertex();
        buffer.pos(x + width, y, z).tex(icon.func_94212_f(), icon.func_94206_g()).endVertex();
        buffer.pos(x, y, z).tex(icon.func_94209_e(), icon.func_94206_g()).endVertex();
        tessellator.draw();
    }


    private static final java.util.Map<Object, com.michaelsebero.portium.mods107.api.ParticleEntity107> PARTICLE_ENTITIES =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /**
     * A particle handed to 1.7.10 code that takes an Entity (Translator107.particleArguments): its stand-in entity, at
     * the particle's place. Anything else passes through.
     */
    public static Object particleEntity(Object value) {
        if (!(value instanceof net.minecraft.client.particle.Particle)) return value;
        net.minecraft.client.particle.Particle particle = (net.minecraft.client.particle.Particle) value;
        net.minecraft.world.World world = net.minecraft.client.Minecraft.getMinecraft().world;
        if (world == null) return null;
        com.michaelsebero.portium.mods107.api.ParticleEntity107 entity = PARTICLE_ENTITIES.get(particle);
        if (entity == null || entity.world != world) {
            entity = new com.michaelsebero.portium.mods107.api.ParticleEntity107(world, particle);
            PARTICLE_ENTITIES.put(particle, entity);
        }
        net.minecraft.util.math.AxisAlignedBB box = particle.getBoundingBox();
        entity.setPosition((box.minX + box.maxX) / 2.0D, box.minY, (box.minZ + box.maxZ) / 2.0D);
        return entity;
    }


    /** A cast to 1.7.10's item renderer: Portium's, where 1.12 has another class (its dropped-item renderer). */
    public static com.michaelsebero.portium.mods107.adapter.RenderItem107 asRenderItem(Object renderer) {
        if (renderer == null || renderer instanceof com.michaelsebero.portium.mods107.adapter.RenderItem107) {
            return (com.michaelsebero.portium.mods107.adapter.RenderItem107) renderer;
        }
        return guiItemRender();
    }


    /** 1.7.10's {@code new GuiTextField(font, x, y, width, height)}: 1.12's takes an id first. */
    public static net.minecraft.client.gui.GuiTextField textField(net.minecraft.client.gui.FontRenderer font, int x, int y, int width, int height) {
        return new net.minecraft.client.gui.GuiTextField(0, font, x, y, width, height);
    }


    /** 1.7.10's smoke particle's {@code noClip}. */
    public static boolean smokeNoClip(com.michaelsebero.portium.mods107.api.ParticleSmoke107 particle) {
        return particle.portium$noClip();
    }

    public static void setSmokeNoClip(com.michaelsebero.portium.mods107.api.ParticleSmoke107 particle, boolean noClip) {
        particle.portium$setNoClip(noClip);
    }


    /** {@code RenderManager.instance}. */
    public static RenderManager renderManager() {
        return Minecraft.getMinecraft().getRenderManager();
    }

    /** {@code renderManager.renderEntityWithPosYaw(entity, x, y, z, yaw, partialTicks)}. */
    public static boolean renderEntity(RenderManager manager, Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        manager.renderEntity(entity, x, y, z, yaw, partialTicks, false);
        return true;
    }

    private ClientShims107() {}

    /** A block state's 1.7.10 icon: its model's texture. */
    public static com.michaelsebero.portium.mods107.api.IIcon iconOf(net.minecraft.block.state.IBlockState state) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        net.minecraft.client.renderer.texture.TextureAtlasSprite sprite = state.getMaterial().isLiquid() && state.getBlock() instanceof net.minecraft.block.BlockLiquid
                ? mc.getTextureMapBlocks().getAtlasSprite(state.getMaterial() == net.minecraft.block.material.Material.LAVA ? "minecraft:blocks/lava_still" : "minecraft:blocks/water_still")
                : mc.getBlockRendererDispatcher().getBlockModelShapes().getTexture(state);
        return new com.michaelsebero.portium.mods107.api.SpriteIcon107(sprite);
    }

    /** A vanilla item's texture (its model's particle texture) as a 1.7.10 icon. */
    public static com.michaelsebero.portium.mods107.api.IIcon itemIconOf(net.minecraft.item.Item item, int meta) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        return new com.michaelsebero.portium.mods107.api.SpriteIcon107(mc.getRenderItem().getItemModelMesher().getParticleIcon(item, meta));
    }

    /** A sprite of the game's atlas as a 1.7.10 icon (the missing texture if the atlas lacks it). */
    public static com.michaelsebero.portium.mods107.api.IIcon spriteIcon(String name) {
        return new com.michaelsebero.portium.mods107.api.SpriteIcon107(net.minecraft.client.Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(name));
    }

    /** Item renderers the mods registered, by item (drawn by the stand-in render path as it is written). */
    private static final java.util.Map<net.minecraft.item.Item, com.michaelsebero.portium.mods107.api.IItemRenderer> ITEM_RENDERERS = new java.util.IdentityHashMap<>();
    private static final java.util.Map<Integer, com.michaelsebero.portium.mods107.api.ISimpleBlockRenderingHandler> BLOCK_HANDLERS = new java.util.HashMap<>();
    private static int renderIds = 40;

    /** {@code MinecraftForgeClient.registerItemRenderer(item, renderer)}. */
    public static void registerItemRenderer(net.minecraft.item.Item item, com.michaelsebero.portium.mods107.api.IItemRenderer renderer) {
        ITEM_RENDERERS.put(item, renderer);
    }

    public static com.michaelsebero.portium.mods107.api.IItemRenderer itemRenderer(net.minecraft.item.Item item) {
        return ITEM_RENDERERS.get(item);
    }

    /** {@code RenderingRegistry.getNextAvailableRenderId()}. */
    public static int nextRenderId() {
        return renderIds++;
    }

    /** {@code RenderingRegistry.registerBlockHandler(handler)}. */
    public static void registerBlockHandler(com.michaelsebero.portium.mods107.api.ISimpleBlockRenderingHandler handler) {
        BLOCK_HANDLERS.put(handler.getRenderId(), handler);
    }

    public static com.michaelsebero.portium.mods107.api.ISimpleBlockRenderingHandler blockHandler(int id) {
        return BLOCK_HANDLERS.get(id);
    }

    /** {@code new RenderSnowball(item, damage)}. */
    public static net.minecraft.client.renderer.entity.RenderSnowball<net.minecraft.entity.Entity> snowball(net.minecraft.item.Item item, int damage) {
        return new com.michaelsebero.portium.mods107.adapter.RenderSnowball107(item, damage);
    }

    /** {@code new EntitySpellParticleFX(world, x, y, z, mx, my, mz)}. */
    public static net.minecraft.client.particle.ParticleSpell spellParticle(net.minecraft.world.World world, double x, double y, double z, double mx, double my, double mz) {
        return (net.minecraft.client.particle.ParticleSpell) new net.minecraft.client.particle.ParticleSpell.Factory().createParticle(0, world, x, y, z, mx, my, mz);
    }

    /** {@code minecraft.renderViewEntity}: 1.7.10's was a living entity. */
    public static net.minecraft.entity.EntityLivingBase renderViewEntity(net.minecraft.client.Minecraft minecraft) {
        net.minecraft.entity.Entity entity = minecraft.getRenderViewEntity();
        return entity instanceof net.minecraft.entity.EntityLivingBase ? (net.minecraft.entity.EntityLivingBase) entity : minecraft.player;
    }

    /** {@code RenderingRegistry.registerEntityRenderingHandler(class, render)}: the mod's renderer, or a box while the mods' drawing is off. */
    @SuppressWarnings({"unchecked", "rawtypes", "deprecation"})
    public static void registerEntityRenderer(Class type, net.minecraft.client.renderer.entity.Render render) {
        if (com.michaelsebero.portium.mods107.Mods107.rendering()) {
            net.minecraftforge.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(type, new com.michaelsebero.portium.mods107.adapter.GuardedRender107(render));
        } else {
            net.minecraftforge.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(type, net.minecraft.client.renderer.entity.RenderEntity::new);
        }
    }

    /**
     * {@code particle.renderParticle(tessellator, partialTicks, rotX, rotXZ, rotZ, rotYZ, rotXY)}: a 1.7.10 mod's particle
     * draws itself with the tessellator; one of 1.12's into the tessellator's buffer, as 1.12 draws it.
     */
    public static void renderParticle(Object particle, com.michaelsebero.portium.mods107.api.Tessellator107 tessellator, float partialTicks,
                                      float rotX, float rotXZ, float rotZ, float rotYZ, float rotXY) {
        if (particle instanceof com.michaelsebero.portium.mods107.adapter.Particle107) {
            ((com.michaelsebero.portium.mods107.adapter.Particle107) particle).func_70539_a(tessellator, partialTicks, rotX, rotXZ, rotZ, rotYZ, rotXY);
            return;
        }
        net.minecraft.client.renderer.Tessellator legacy = net.minecraft.client.renderer.Tessellator.getInstance();
        net.minecraft.client.renderer.BufferBuilder buffer = legacy.getBuffer();
        buffer.begin(org.lwjgl.opengl.GL11.GL_QUADS, net.minecraft.client.renderer.vertex.DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP);
        ((net.minecraft.client.particle.Particle) particle).renderParticle(buffer, net.minecraft.client.Minecraft.getMinecraft().getRenderViewEntity(), partialTicks,
                rotX, rotZ, rotYZ, rotXY, rotXZ);
        legacy.draw();
    }

    /** A particle's {@code isDead} (1.12's protected isExpired). */
    /** {@code ModelZombieVillager.func_82897_a()}: the version of the villager models, which never changes here. */
    public static int zombieVillagerModelVersion(net.minecraft.client.model.ModelZombieVillager model) {
        return 1;
    }

    /** {@code renderGlobal.spawnParticle(name, ...)}: in the client's world (here: checking it in GeneratedShims107 would load the client's world class on a server). */
    public static void renderGlobalParticle(String name, double x, double y, double z, double vx, double vy, double vz) {
        LegacyBlocks107.spawnParticle(net.minecraft.client.Minecraft.getMinecraft().world, name, x, y, z, vx, vy, vz);
    }

    /**
     * {@code stack.getTooltip(player, advanced)}. Here, not in GeneratedShims107: checking that call there would make
     * a dedicated server load the client's tooltip flags, failing every 1.7.10 shim with it.
     */
    public static java.util.List<String> tooltip(net.minecraft.item.ItemStack stack, net.minecraft.entity.player.EntityPlayer player, boolean advanced) {
        return stack.getTooltip(player, advanced ? net.minecraft.client.util.ITooltipFlag.TooltipFlags.ADVANCED : net.minecraft.client.util.ITooltipFlag.TooltipFlags.NORMAL);
    }

    /** {@code box.render(tessellator, scale)}: 1.12's box draws through the game's buffer, as its model parts do. */
    public static void renderBox(net.minecraft.client.model.ModelBox box, com.michaelsebero.portium.mods107.api.Tessellator107 tessellator, float scale) {
        box.render(net.minecraft.client.renderer.Tessellator.getInstance().getBuffer(), scale);
    }

    public static boolean particleDead(Object particle) {
        return !((net.minecraft.client.particle.Particle) particle).isAlive();
    }

    public static void setParticleDead(Object particle, boolean dead) {
        if (dead) ((net.minecraft.client.particle.Particle) particle).setExpired();
    }

    /** {@code ActiveRenderInfo.rotationX} and the rest: 1.12's getters. */
    public static float rotationX() {
        return net.minecraft.client.renderer.ActiveRenderInfo.getRotationX();
    }

    public static float rotationXZ() {
        return net.minecraft.client.renderer.ActiveRenderInfo.getRotationXZ();
    }

    public static float rotationZ() {
        return net.minecraft.client.renderer.ActiveRenderInfo.getRotationZ();
    }

    public static float rotationYZ() {
        return net.minecraft.client.renderer.ActiveRenderInfo.getRotationYZ();
    }

    public static float rotationXY() {
        return net.minecraft.client.renderer.ActiveRenderInfo.getRotationXY();
    }

    /** A 1.7.10 field 1.12 has no place for, read as nothing. */
    public static int zero(Object owner) {
        return 0;
    }

    public static boolean no(Object owner) {
        return false;
    }

    /** {@code new EntityLavaFX(world, x, y, z)}. */
    public static net.minecraft.client.particle.ParticleLava lava(net.minecraft.world.World world, double x, double y, double z) {
        return (net.minecraft.client.particle.ParticleLava) new net.minecraft.client.particle.ParticleLava.Factory().createParticle(0, world, x, y, z, 0.0D, 0.0D, 0.0D);
    }

    /** {@code new EntityDiggingFX(world, x, y, z, mx, my, mz, block, side, meta)}. */
    public static net.minecraft.client.particle.ParticleDigging digging(net.minecraft.world.World world, double x, double y, double z, double mx, double my, double mz,
                                                                        net.minecraft.block.Block block, int side, int meta) {
        int state = net.minecraft.block.Block.getStateId(com.michaelsebero.portium.mods107.shim.LegacyBlocks107.stateOf(block, meta));
        return (net.minecraft.client.particle.ParticleDigging) new net.minecraft.client.particle.ParticleDigging.Factory().createParticle(0, world, x, y, z, mx, my, mz, state);
    }

    /** {@code ActiveRenderInfo.objectX/Y/Z}: the camera's position relative to the viewer. */
    public static float cameraX() {
        return (float) net.minecraft.client.renderer.ActiveRenderInfo.getCameraPosition().x;
    }

    public static float cameraY() {
        return (float) net.minecraft.client.renderer.ActiveRenderInfo.getCameraPosition().y;
    }

    public static float cameraZ() {
        return (float) net.minecraft.client.renderer.ActiveRenderInfo.getCameraPosition().z;
    }

    /** {@code timer.renderPartialTicks}. */
    public static float partialTicks(net.minecraft.util.Timer timer) {
        return net.minecraft.client.Minecraft.getMinecraft().getRenderPartialTicks();
    }

    /** {@code AbstractClientPlayer.locationStevePng}. */
    public static net.minecraft.util.ResourceLocation stevePng() {
        return net.minecraft.client.resources.DefaultPlayerSkin.getDefaultSkinLegacy();
    }

    /** {@code TextureMap.locationItemsTexture}: items share the blocks' atlas in 1.12. */
    public static net.minecraft.util.ResourceLocation itemAtlas() {
        return net.minecraft.client.renderer.texture.TextureMap.LOCATION_BLOCKS_TEXTURE;
    }

    /** {@code renderManager.itemRenderer}. */
    public static net.minecraft.client.renderer.ItemRenderer itemRenderer(net.minecraft.client.renderer.entity.RenderManager manager) {
        return net.minecraft.client.Minecraft.getMinecraft().getItemRenderer();
    }

    private static com.michaelsebero.portium.mods107.adapter.RenderItem107 guiItems;

    /** {@code screen.itemRender}: 1.7.10's item renderer (its GUI drawing methods). */
    public static com.michaelsebero.portium.mods107.adapter.RenderItem107 guiItemRender() {
        if (guiItems == null) guiItems = new com.michaelsebero.portium.mods107.adapter.RenderItem107();
        return guiItems;
    }

    /** {@code new ScaledResolution(minecraft, width, height)}. */
    public static net.minecraft.client.gui.ScaledResolution scaled(net.minecraft.client.Minecraft minecraft, int width, int height) {
        return new net.minecraft.client.gui.ScaledResolution(minecraft);
    }

    /** {@code MinecraftForgeClient.getItemRenderer(stack, type)}. */
    public static com.michaelsebero.portium.mods107.api.IItemRenderer itemRenderer(net.minecraft.item.ItemStack stack, com.michaelsebero.portium.mods107.api.IItemRenderer.ItemRenderType type) {
        if (stack == null || stack.isEmpty()) return null;
        com.michaelsebero.portium.mods107.api.IItemRenderer renderer = itemRenderer(stack.getItem());
        return renderer != null && renderer.handleRenderType(stack, type) ? renderer : null;
    }

    /** {@code particle.onUpdate()} through EntityFX: 1.12's update (a 1.7.10 particle's runs its own, Particle107). */
    public static void particleTick(net.minecraft.client.particle.Particle particle) {
        particle.onUpdate();
    }

    /** {@code particle.getBrightnessForRender(partialTicks)} through EntityFX. */
    public static int particleBrightness(net.minecraft.client.particle.Particle particle, float partialTicks) {
        return particle.getBrightnessForRender(partialTicks);
    }

    /** {@code particle.setPosition(x, y, z)} through EntityFX. */
    public static void particlePosition(net.minecraft.client.particle.Particle particle, double x, double y, double z) {
        particle.setPosition(x, y, z);
    }

    /** {@code button.drawButton(mc, mouseX, mouseY)} on any button: a 1.7.10 mod's own drawing, or 1.12's. */
    public static void drawButton(net.minecraft.client.gui.GuiButton button, net.minecraft.client.Minecraft mc, int mouseX, int mouseY) {
        if (button instanceof com.michaelsebero.portium.mods107.adapter.GuiButton107) {
            ((com.michaelsebero.portium.mods107.adapter.GuiButton107) button).func_146112_a(mc, mouseX, mouseY);
        } else {
            button.drawButton(mc, mouseX, mouseY, mc.getRenderPartialTicks());
        }
    }

    // ---- Witchery, third round: client-only calls ----

    private static <T extends net.minecraft.client.renderer.entity.Render<?>> T made(T render) {
        com.michaelsebero.portium.mods107.adapter.RenderManagers107.made(render);
        return render;
    }

    private static RenderManager manager() {
        return com.michaelsebero.portium.mods107.adapter.RenderManagers107.manager();
    }

    public static net.minecraft.client.renderer.entity.RenderBat renderBat() {
        return made(new net.minecraft.client.renderer.entity.RenderBat(manager()));
    }

    public static net.minecraft.client.renderer.entity.RenderOcelot renderOcelot(net.minecraft.client.model.ModelBase model, float shadow) {
        return made(new net.minecraft.client.renderer.entity.RenderOcelot(manager()));
    }

    public static net.minecraft.client.renderer.entity.RenderPlayer renderPlayer() {
        return made(new net.minecraft.client.renderer.entity.RenderPlayer(manager()));
    }

    public static net.minecraft.client.renderer.entity.RenderVillager renderVillager() {
        return made(new net.minecraft.client.renderer.entity.RenderVillager(manager()));
    }

    public static net.minecraft.client.renderer.entity.RenderWolf renderWolf(net.minecraft.client.model.ModelBase model, net.minecraft.client.model.ModelBase collar, float shadow) {
        return made(new net.minecraft.client.renderer.entity.RenderWolf(manager()));
    }

    /** {@code render.setRenderManager(manager)} on a game renderer. */
    public static void setRenderManager(Object render, RenderManager manager) {
        if (render instanceof net.minecraft.client.renderer.entity.Render && manager != null) {
            com.michaelsebero.portium.mods107.adapter.RenderManagers107.set((net.minecraft.client.renderer.entity.Render<?>) render, manager);
        }
    }

    private static java.lang.reflect.Method bindTexture;

    /** {@code render.bindEntityTexture(entity)} (protected in 1.12). */
    public static void bindEntityTexture(Object render, Entity entity) {
        try {
            if (bindTexture == null) {
                for (java.lang.reflect.Method method : net.minecraft.client.renderer.entity.Render.class.getDeclaredMethods()) {
                    Class<?>[] params = method.getParameterTypes();
                    if (method.getReturnType() == boolean.class && params.length == 1 && params[0] == Entity.class) {
                        method.setAccessible(true);
                        bindTexture = method;
                    }
                }
            }
            if (bindTexture != null) bindTexture.invoke(render, entity);
        } catch (ReflectiveOperationException ignored) {
        }
    }

    public static void renderBat(net.minecraft.client.renderer.entity.RenderBat render, net.minecraft.entity.passive.EntityBat bat, double x, double y, double z,
                                 float yaw, float partialTicks) {
        render.doRender(bat, x, y, z, yaw, partialTicks);
    }

    private static com.michaelsebero.portium.mods107.api.RenderBlocks renderBlocks;

    /** {@code render.field_147909_c} (its block renderer): one for all. */
    public static com.michaelsebero.portium.mods107.api.RenderBlocks renderBlocks(Object render) {
        if (renderBlocks == null) renderBlocks = new com.michaelsebero.portium.mods107.api.RenderBlocks();
        return renderBlocks;
    }

    private static java.lang.reflect.Method hotbarItem;

    /** 1.7.10's {@code GuiIngame.renderInventorySlot(slot, x, y, partialTicks)}: 1.12's {@code renderHotbarItem} with that slot's stack. */
    public static void renderInventorySlot(Object gui, int slot, int x, int y, float partialTicks) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.player == null || slot < 0 || slot >= minecraft.player.inventory.mainInventory.size()) return;
        net.minecraft.item.ItemStack stack = minecraft.player.inventory.mainInventory.get(slot);
        if (stack.isEmpty()) return;
        try {
            if (hotbarItem == null) {
                for (java.lang.reflect.Method method : net.minecraft.client.gui.GuiIngame.class.getDeclaredMethods()) {
                    Class<?>[] params = method.getParameterTypes();
                    if (params.length == 5 && params[0] == int.class && params[2] == float.class && params[4] == net.minecraft.item.ItemStack.class) {
                        method.setAccessible(true);
                        hotbarItem = method;
                    }
                }
            }
            Object target = gui instanceof net.minecraft.client.gui.GuiIngame ? gui : minecraft.ingameGUI;
            if (hotbarItem != null) hotbarItem.invoke(target, x, y, partialTicks, minecraft.player, stack);
        } catch (ReflectiveOperationException ignored) {
        }
    }

    /** 1.7.10's {@code renderSkull(x, y, z, face, rotation, type, profile)}: the face is 1.12's facing number (1 the floor). */
    public static void renderSkull(net.minecraft.client.renderer.tileentity.TileEntitySkullRenderer renderer, float x, float y, float z, int face, float rotation, int type,
                                   com.mojang.authlib.GameProfile profile) {
        renderer.renderSkull(x, y, z, net.minecraft.util.EnumFacing.byIndex(face), rotation, type, profile, -1, 0.0F);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void renderTileEntityAt(Object renderer, net.minecraft.tileentity.TileEntity tile, double x, double y, double z, float partialTicks) {
        ((net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer) renderer).render(tile, x, y, z, partialTicks, -1, 1.0F);
    }

    public static void setRenderViewEntity(Minecraft minecraft, net.minecraft.entity.EntityLivingBase entity) {
        minecraft.setRenderViewEntity(entity);
    }

    public static net.minecraft.block.Block blockAtViewpoint(net.minecraft.world.World world, net.minecraft.entity.EntityLivingBase entity, float partialTicks) {
        return net.minecraft.client.renderer.ActiveRenderInfo.getBlockStateAtEntityViewpoint(world, entity, partialTicks).getBlock();
    }

    public static void enableLightmap(net.minecraft.client.renderer.EntityRenderer renderer, double partialTicks) {
        renderer.enableLightmap();
    }

    public static void disableLightmap(net.minecraft.client.renderer.EntityRenderer renderer, double partialTicks) {
        renderer.disableLightmap();
    }

    public static void updateCameraAndRender(net.minecraft.client.renderer.EntityRenderer renderer, float partialTicks) {
        renderer.updateCameraAndRender(partialTicks, System.nanoTime());
    }

    private static final net.minecraft.inventory.EntityEquipmentSlot[] ARMOUR_BY_1710_SLOT = {net.minecraft.inventory.EntityEquipmentSlot.HEAD,
            net.minecraft.inventory.EntityEquipmentSlot.CHEST, net.minecraft.inventory.EntityEquipmentSlot.LEGS, net.minecraft.inventory.EntityEquipmentSlot.FEET};

    public static String armorTexture(Entity entity, net.minecraft.item.ItemStack stack, String fallback, int slot, String type) {
        return net.minecraftforge.client.ForgeHooksClient.getArmorTexture(entity, stack == null ? net.minecraft.item.ItemStack.EMPTY : stack, fallback,
                ARMOUR_BY_1710_SLOT[Math.max(0, Math.min(3, slot))], type);
    }

    /** Forge 1.7.10's custom dropped-item rendering: there's none in 1.12 (the caller then draws the item itself). */
    public static boolean renderEntityItem(net.minecraft.entity.item.EntityItem entity, net.minecraft.item.ItemStack stack, float bob, float spin, java.util.Random random,
                                           net.minecraft.client.renderer.texture.TextureManager textures, com.michaelsebero.portium.mods107.api.RenderBlocks blocks, int count) {
        return false;
    }

    public static com.michaelsebero.portium.mods107.api.IIcon fireIcon(net.minecraft.block.BlockFire fire, int layer) {
        return new com.michaelsebero.portium.mods107.api.SpriteIcon107(Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite("minecraft:blocks/fire_layer_" + (layer & 1)));
    }

    public static net.minecraft.client.audio.ISound soundResult(net.minecraftforge.client.event.sound.PlaySoundEvent event) {
        return event.getResultSound();
    }

    public static void setSoundResult(net.minecraftforge.client.event.sound.PlaySoundEvent event, net.minecraft.client.audio.ISound sound) {
        event.setResultSound(sound);
    }

    public static net.minecraft.client.audio.ISound soundOf(net.minecraftforge.client.event.sound.PlaySoundEvent event) {
        return event.getSound();
    }

    public static String soundName(net.minecraftforge.client.event.sound.PlaySoundEvent event) {
        return event.getName();
    }
}
