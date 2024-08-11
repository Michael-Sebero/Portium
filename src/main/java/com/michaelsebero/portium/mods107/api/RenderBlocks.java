package com.michaelsebero.portium.mods107.api;

import com.michaelsebero.portium.mods107.adapter.LegacyBlock107;
import com.michaelsebero.portium.mods107.shim.ClientShims107;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 1.7.10's {@code RenderBlocks}: draws blocks into the tessellator (see {@link Tessellator107}: into a chunk's buffer
 * while a 1.7.10 block's rendering handler runs, else drawn at once). What 1.7.10 block rendering handlers and item
 * renderers use: render bounds, the six faces, the standard block (flat shading: 1.7.10's without smooth lighting),
 * crossed squares, an override texture, a block drawn as an item. Fields and methods carry 1.7.10's ids.
 */
public class RenderBlocks {

    /** {@code blockAccess}. */
    public IBlockAccess field_147845_a;
    /** {@code overrideBlockTexture}. */
    public IIcon field_147840_d;
    /** {@code flipTexture}. */
    public boolean field_147842_e;
    /** 1.7.10's late flag (kept for mods that set it). */
    public boolean field_152631_f;
    /** {@code renderAllFaces}. */
    public boolean field_147837_f;
    /** {@code fancyGrass}. */
    public static boolean field_147843_b = true;
    /** {@code useInventoryTint}. */
    public boolean field_147844_c = true;
    /** {@code renderFromInside}. */
    public boolean field_147838_g;
    /** {@code renderMinX}, {@code renderMaxX}, {@code renderMinY}, {@code renderMaxY}, {@code renderMinZ}, {@code renderMaxZ}. */
    public double field_147859_h;
    public double field_147861_i = 1.0D;
    public double field_147855_j;
    public double field_147857_k = 1.0D;
    public double field_147851_l;
    public double field_147853_m = 1.0D;
    /** {@code lockBlockBounds}, {@code partialRenderBounds}. */
    public boolean field_147847_n;
    public boolean field_147849_o;
    /** {@code uvRotateEast}, {@code West}, {@code South}, {@code North}, {@code Top}, {@code Bottom} (kept; faces are drawn unrotated). */
    public int field_147875_q;
    public int field_147873_r;
    public int field_147871_s;
    public int field_147869_t;
    public int field_147867_u;
    public int field_147865_v;
    /** {@code enableAO}. */
    public boolean field_147863_w;

    public RenderBlocks() {}

    public RenderBlocks(IBlockAccess world) {
        this.field_147845_a = world;
    }

    private static Tessellator107 tessellator() {
        return Tessellator107.field_78398_a;
    }

    // ---- Texture override and bounds ----

    /** {@code setOverrideBlockTexture(icon)}. */
    public void func_147757_a(IIcon icon) {
        this.field_147840_d = icon;
    }

    /** {@code clearOverrideBlockTexture()}. */
    public void func_147771_a() {
        this.field_147840_d = null;
    }

    /** {@code hasOverrideBlockTexture()}. */
    public boolean func_147744_b() {
        return this.field_147840_d != null;
    }

    /** {@code setRenderFromInside(inside)}. */
    public void func_147786_a(boolean inside) {
        this.field_147838_g = inside;
    }

    /** {@code setRenderAllFaces(all)}. */
    public void func_147753_b(boolean all) {
        this.field_147837_f = all;
    }

    /** {@code setRenderBounds(minX, minY, minZ, maxX, maxY, maxZ)}. */
    public void func_147782_a(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        if (this.field_147847_n) return;
        this.field_147859_h = minX;
        this.field_147861_i = maxX;
        this.field_147855_j = minY;
        this.field_147857_k = maxY;
        this.field_147851_l = minZ;
        this.field_147853_m = maxZ;
        this.field_147849_o = minX > 0.0D || maxX < 1.0D || minY > 0.0D || maxY < 1.0D || minZ > 0.0D || maxZ < 1.0D;
    }

    /** {@code setRenderBoundsFromBlock(block)}. */
    public void func_147775_a(Block block) {
        if (this.field_147847_n) return;
        double[] bounds = bounds(block);
        func_147782_a(bounds[0], bounds[1], bounds[2], bounds[3], bounds[4], bounds[5]);
    }

    /** {@code overrideBlockBounds(...)}: bounds kept until unlocked. */
    public void func_147770_b(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        this.field_147847_n = false;
        func_147782_a(minX, minY, minZ, maxX, maxY, maxZ);
        this.field_147847_n = true;
    }

    /** {@code unlockBlockBounds()}. */
    public void func_147762_c() {
        this.field_147847_n = false;
    }

    private static final Map<Class<?>, Field[]> BOUND_FIELDS = new ConcurrentHashMap<>();
    private static final String[] BOUND_NAMES = {"field_149759_B", "field_149760_C", "field_149754_D", "field_149755_E", "field_149756_F", "field_149757_G"};

    /** A 1.7.10 block's bounds as it set them (minX, minY, minZ, maxX, maxY, maxZ); a whole block for others. */
    static double[] bounds(Block block) {
        Field[] fields = BOUND_FIELDS.computeIfAbsent(block.getClass(), type -> {
            Field[] found = new Field[6];
            for (int i = 0; i < 6; i++) {
                for (Class<?> each = type; each != null && found[i] == null; each = each.getSuperclass()) {
                    try {
                        found[i] = each.getDeclaredField(BOUND_NAMES[i]);
                        found[i].setAccessible(true);
                    } catch (NoSuchFieldException e) {
                        // Up.
                    }
                }
                if (found[i] == null) return new Field[0];
            }
            return found;
        });
        if (fields.length == 0) return new double[] {0, 0, 0, 1, 1, 1};
        double[] bounds = new double[6];
        try {
            for (int i = 0; i < 6; i++) bounds[i] = fields[i].getDouble(block);
        } catch (IllegalAccessException e) {
            return new double[] {0, 0, 0, 1, 1, 1};
        }
        return bounds;
    }

    // ---- Icons ----

    @Nullable
    private static IIcon missing;

    private static IIcon missingIcon() {
        if (missing == null) missing = new SpriteIcon107(Minecraft.getMinecraft().getTextureMapBlocks().getMissingSprite());
        return missing;
    }

    /** A vanilla block's icon: its model's texture. */
    private static IIcon spriteOf(IBlockState state) {
        return new SpriteIcon107(Minecraft.getMinecraft().getBlockRendererDispatcher().getBlockModelShapes().getTexture(state));
    }

    /** {@code getIconSafe(icon)}. */
    public IIcon func_147758_b(@Nullable IIcon icon) {
        return icon != null ? icon : missingIcon();
    }

    /** {@code getBlockIconFromSideAndMetadata(block, side, meta)}. */
    public IIcon func_147787_a(Block block, int side, int meta) {
        if (this.field_147840_d != null) return this.field_147840_d;
        if (block instanceof LegacyBlock107) return func_147758_b(((LegacyBlock107) block).func_149691_a(side, meta));
        @SuppressWarnings("deprecation") IBlockState state = block.getStateFromMeta(meta);
        return spriteOf(state);
    }

    /** {@code getBlockIconFromSide(block, side)}. */
    public IIcon func_147777_a(Block block, int side) {
        return func_147787_a(block, side, 0);
    }

    /** {@code getBlockIcon(block)}. */
    public IIcon func_147745_b(Block block) {
        return func_147777_a(block, 1);
    }

    /** {@code getBlockIcon(block, world, x, y, z, side)}. */
    public IIcon func_147793_a(Block block, IBlockAccess world, int x, int y, int z, int side) {
        if (this.field_147840_d != null) return this.field_147840_d;
        if (block instanceof LegacyBlock107) return func_147758_b(((LegacyBlock107) block).func_149673_e(world, x, y, z, side));
        IBlockState state = world.getBlockState(new BlockPos(x, y, z));
        return spriteOf(state.getBlock() == block ? state : block.getDefaultState());
    }

    // ---- Faces (1.7.10's vertex order and texture coordinates; unrotated) ----

    private double u(IIcon icon, double at, boolean whole, boolean max) {
        return whole ? (max ? icon.func_94212_f() : icon.func_94209_e()) : icon.func_94214_a(at * 16.0D);
    }

    private double v(IIcon icon, double at, boolean whole, boolean max) {
        return whole ? (max ? icon.func_94210_h() : icon.func_94206_g()) : icon.func_94207_b(at * 16.0D);
    }

    /** {@code renderFaceYNeg(block, x, y, z, icon)}. */
    public void func_147768_a(Block block, double x, double y, double z, IIcon icon) {
        if (this.field_147840_d != null) icon = this.field_147840_d;
        boolean wholeU = this.field_147859_h < 0.0D || this.field_147861_i > 1.0D, wholeV = this.field_147851_l < 0.0D || this.field_147853_m > 1.0D;
        double u0 = u(icon, this.field_147859_h, wholeU, false), u1 = u(icon, this.field_147861_i, wholeU, true);
        double v0 = v(icon, this.field_147851_l, wholeV, false), v1 = v(icon, this.field_147853_m, wholeV, true);
        if (this.field_147842_e) { double t = u0; u0 = u1; u1 = t; }
        double x0 = x + this.field_147859_h, x1 = x + this.field_147861_i, y0 = y + this.field_147855_j, z0 = z + this.field_147851_l, z1 = z + this.field_147853_m;
        Tessellator107 t = tessellator();
        t.func_78374_a(x0, y0, z1, u0, v1);
        t.func_78374_a(x0, y0, z0, u0, v0);
        t.func_78374_a(x1, y0, z0, u1, v0);
        t.func_78374_a(x1, y0, z1, u1, v1);
    }

    /** {@code renderFaceYPos(block, x, y, z, icon)}. */
    public void func_147806_b(Block block, double x, double y, double z, IIcon icon) {
        if (this.field_147840_d != null) icon = this.field_147840_d;
        boolean wholeU = this.field_147859_h < 0.0D || this.field_147861_i > 1.0D, wholeV = this.field_147851_l < 0.0D || this.field_147853_m > 1.0D;
        double u0 = u(icon, this.field_147859_h, wholeU, false), u1 = u(icon, this.field_147861_i, wholeU, true);
        double v0 = v(icon, this.field_147851_l, wholeV, false), v1 = v(icon, this.field_147853_m, wholeV, true);
        if (this.field_147842_e) { double t = u0; u0 = u1; u1 = t; }
        double x0 = x + this.field_147859_h, x1 = x + this.field_147861_i, y1 = y + this.field_147857_k, z0 = z + this.field_147851_l, z1 = z + this.field_147853_m;
        Tessellator107 t = tessellator();
        t.func_78374_a(x1, y1, z1, u1, v1);
        t.func_78374_a(x1, y1, z0, u1, v0);
        t.func_78374_a(x0, y1, z0, u0, v0);
        t.func_78374_a(x0, y1, z1, u0, v1);
    }

    /** {@code renderFaceZNeg(block, x, y, z, icon)}. */
    public void func_147761_c(Block block, double x, double y, double z, IIcon icon) {
        if (this.field_147840_d != null) icon = this.field_147840_d;
        boolean wholeU = this.field_147859_h < 0.0D || this.field_147861_i > 1.0D, wholeV = this.field_147855_j < 0.0D || this.field_147857_k > 1.0D;
        double u0 = u(icon, this.field_147859_h, wholeU, false), u1 = u(icon, this.field_147861_i, wholeU, true);
        double v0 = v(icon, 1.0D - this.field_147857_k, wholeV, false), v1 = v(icon, 1.0D - this.field_147855_j, wholeV, true);
        if (this.field_147842_e) { double t = u0; u0 = u1; u1 = t; }
        double x0 = x + this.field_147859_h, x1 = x + this.field_147861_i, y0 = y + this.field_147855_j, y1 = y + this.field_147857_k, z0 = z + this.field_147851_l;
        Tessellator107 t = tessellator();
        t.func_78374_a(x0, y1, z0, u1, v0);
        t.func_78374_a(x1, y1, z0, u0, v0);
        t.func_78374_a(x1, y0, z0, u0, v1);
        t.func_78374_a(x0, y0, z0, u1, v1);
    }

    /** {@code renderFaceZPos(block, x, y, z, icon)}. */
    public void func_147734_d(Block block, double x, double y, double z, IIcon icon) {
        if (this.field_147840_d != null) icon = this.field_147840_d;
        boolean wholeU = this.field_147859_h < 0.0D || this.field_147861_i > 1.0D, wholeV = this.field_147855_j < 0.0D || this.field_147857_k > 1.0D;
        double u0 = u(icon, this.field_147859_h, wholeU, false), u1 = u(icon, this.field_147861_i, wholeU, true);
        double v0 = v(icon, 1.0D - this.field_147857_k, wholeV, false), v1 = v(icon, 1.0D - this.field_147855_j, wholeV, true);
        if (this.field_147842_e) { double t = u0; u0 = u1; u1 = t; }
        double x0 = x + this.field_147859_h, x1 = x + this.field_147861_i, y0 = y + this.field_147855_j, y1 = y + this.field_147857_k, z1 = z + this.field_147853_m;
        Tessellator107 t = tessellator();
        t.func_78374_a(x0, y1, z1, u0, v0);
        t.func_78374_a(x0, y0, z1, u0, v1);
        t.func_78374_a(x1, y0, z1, u1, v1);
        t.func_78374_a(x1, y1, z1, u1, v0);
    }

    /** {@code renderFaceXNeg(block, x, y, z, icon)}. */
    public void func_147798_e(Block block, double x, double y, double z, IIcon icon) {
        if (this.field_147840_d != null) icon = this.field_147840_d;
        boolean wholeU = this.field_147851_l < 0.0D || this.field_147853_m > 1.0D, wholeV = this.field_147855_j < 0.0D || this.field_147857_k > 1.0D;
        double u0 = u(icon, this.field_147851_l, wholeU, false), u1 = u(icon, this.field_147853_m, wholeU, true);
        double v0 = v(icon, 1.0D - this.field_147857_k, wholeV, false), v1 = v(icon, 1.0D - this.field_147855_j, wholeV, true);
        if (this.field_147842_e) { double t = u0; u0 = u1; u1 = t; }
        double x0 = x + this.field_147859_h, y0 = y + this.field_147855_j, y1 = y + this.field_147857_k, z0 = z + this.field_147851_l, z1 = z + this.field_147853_m;
        Tessellator107 t = tessellator();
        t.func_78374_a(x0, y1, z1, u1, v0);
        t.func_78374_a(x0, y1, z0, u0, v0);
        t.func_78374_a(x0, y0, z0, u0, v1);
        t.func_78374_a(x0, y0, z1, u1, v1);
    }

    /** {@code renderFaceXPos(block, x, y, z, icon)}. */
    public void func_147764_f(Block block, double x, double y, double z, IIcon icon) {
        if (this.field_147840_d != null) icon = this.field_147840_d;
        boolean wholeU = this.field_147851_l < 0.0D || this.field_147853_m > 1.0D, wholeV = this.field_147855_j < 0.0D || this.field_147857_k > 1.0D;
        double u0 = u(icon, this.field_147851_l, wholeU, false), u1 = u(icon, this.field_147853_m, wholeU, true);
        double v0 = v(icon, 1.0D - this.field_147857_k, wholeV, false), v1 = v(icon, 1.0D - this.field_147855_j, wholeV, true);
        if (this.field_147842_e) { double t = u0; u0 = u1; u1 = t; }
        double x1 = x + this.field_147861_i, y0 = y + this.field_147855_j, y1 = y + this.field_147857_k, z0 = z + this.field_147851_l, z1 = z + this.field_147853_m;
        Tessellator107 t = tessellator();
        t.func_78374_a(x1, y0, z1, u0, v1);
        t.func_78374_a(x1, y0, z0, u1, v1);
        t.func_78374_a(x1, y1, z0, u1, v0);
        t.func_78374_a(x1, y1, z1, u0, v0);
    }

    // ---- Whole blocks ----

    private IBlockAccess world() {
        return this.field_147845_a != null ? this.field_147845_a : Minecraft.getMinecraft().world;
    }

    private static int lightValue(Block block, IBlockAccess world, BlockPos pos) {
        if (block instanceof LegacyBlock107) return ((LegacyBlock107) block).func_149750_m();
        IBlockState state = world.getBlockState(pos);
        return state.getBlock() == block ? state.getLightValue(world, pos) : 0;
    }

    /** {@code block.getMixedBrightnessForBlock(world, x, y, z)}: the light there, at least the block's own. */
    private static int brightness(Block block, IBlockAccess world, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        return world.getCombinedLight(pos, lightValue(block, world, pos));
    }

    private static boolean sideShown(Block block, IBlockAccess world, int x, int y, int z, int side) {
        EnumFacing facing = EnumFacing.byIndex(side);
        if (block instanceof LegacyBlock107) {
            // 1.7.10 asks about the neighbour's place.
            return ((LegacyBlock107) block).func_149646_a(world, x + facing.getXOffset(), y + facing.getYOffset(), z + facing.getZOffset(), side);
        }
        BlockPos pos = new BlockPos(x, y, z);
        IBlockState state = world.getBlockState(pos);
        return state.shouldSideBeRendered(world, pos, facing);
    }

    private static int colorMultiplier(Block block, IBlockAccess world, int x, int y, int z) {
        if (block instanceof LegacyBlock107) return ((LegacyBlock107) block).func_149720_d(world, x, y, z);
        BlockPos pos = new BlockPos(x, y, z);
        int color = Minecraft.getMinecraft().getBlockColors().colorMultiplier(world.getBlockState(pos), world, pos, 0);
        return color == -1 ? 0xFFFFFF : color;
    }

    /** {@code renderStandardBlock(block, x, y, z)}. */
    public boolean func_147784_q(Block block, int x, int y, int z) {
        int color = colorMultiplier(block, world(), x, y, z);
        return func_147736_d(block, x, y, z, (color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F);
    }

    /** {@code renderStandardBlockWithColorMultiplier(block, x, y, z, r, g, b)}: 1.7.10's flat shading. */
    public boolean func_147736_d(Block block, int x, int y, int z, float r, float g, float b) {
        IBlockAccess world = world();
        Tessellator107 t = tessellator();
        boolean drawn = false;
        if (this.field_147837_f || sideShown(block, world, x, y, z, 0)) {
            t.func_78380_c(this.field_147855_j > 0.0D ? brightness(block, world, x, y, z) : brightness(block, world, x, y - 1, z));
            t.func_78386_a(0.5F * r, 0.5F * g, 0.5F * b);
            func_147768_a(block, x, y, z, func_147793_a(block, world, x, y, z, 0));
            drawn = true;
        }
        if (this.field_147837_f || sideShown(block, world, x, y, z, 1)) {
            t.func_78380_c(this.field_147857_k < 1.0D ? brightness(block, world, x, y, z) : brightness(block, world, x, y + 1, z));
            t.func_78386_a(r, g, b);
            func_147806_b(block, x, y, z, func_147793_a(block, world, x, y, z, 1));
            drawn = true;
        }
        if (this.field_147837_f || sideShown(block, world, x, y, z, 2)) {
            t.func_78380_c(this.field_147851_l > 0.0D ? brightness(block, world, x, y, z) : brightness(block, world, x, y, z - 1));
            t.func_78386_a(0.8F * r, 0.8F * g, 0.8F * b);
            func_147761_c(block, x, y, z, func_147793_a(block, world, x, y, z, 2));
            drawn = true;
        }
        if (this.field_147837_f || sideShown(block, world, x, y, z, 3)) {
            t.func_78380_c(this.field_147853_m < 1.0D ? brightness(block, world, x, y, z) : brightness(block, world, x, y, z + 1));
            t.func_78386_a(0.8F * r, 0.8F * g, 0.8F * b);
            func_147734_d(block, x, y, z, func_147793_a(block, world, x, y, z, 3));
            drawn = true;
        }
        if (this.field_147837_f || sideShown(block, world, x, y, z, 4)) {
            t.func_78380_c(this.field_147859_h > 0.0D ? brightness(block, world, x, y, z) : brightness(block, world, x - 1, y, z));
            t.func_78386_a(0.6F * r, 0.6F * g, 0.6F * b);
            func_147798_e(block, x, y, z, func_147793_a(block, world, x, y, z, 4));
            drawn = true;
        }
        if (this.field_147837_f || sideShown(block, world, x, y, z, 5)) {
            t.func_78380_c(this.field_147861_i < 1.0D ? brightness(block, world, x, y, z) : brightness(block, world, x + 1, y, z));
            t.func_78386_a(0.6F * r, 0.6F * g, 0.6F * b);
            func_147764_f(block, x, y, z, func_147793_a(block, world, x, y, z, 5));
            drawn = true;
        }
        return drawn;
    }

    /** {@code renderBlockAllFaces(block, x, y, z)}. */
    public void func_147769_a(Block block, int x, int y, int z) {
        this.field_147837_f = true;
        func_147784_q(block, x, y, z);
        this.field_147837_f = false;
    }

    /** {@code renderBlockUsingTexture(block, x, y, z, icon)}. */
    public void func_147792_a(Block block, int x, int y, int z, IIcon icon) {
        func_147757_a(icon);
        func_147805_b(block, x, y, z);
        func_147771_a();
    }

    /** {@code renderBlockByRenderType(block, x, y, z)}. */
    public boolean func_147805_b(Block block, int x, int y, int z) {
        IBlockAccess world = world();
        if (!(block instanceof LegacyBlock107)) {
            // A vanilla block, as 1.12 draws it, into the chunk being built.
            net.minecraft.client.renderer.BufferBuilder sink = Tessellator107.portium$currentSink();
            if (sink == null) return false;
            BlockPos pos = new BlockPos(x, y, z);
            IBlockState state = world.getBlockState(pos);
            return Minecraft.getMinecraft().getBlockRendererDispatcher().renderBlock(state.getBlock() == block ? state : block.getDefaultState(), pos, world, sink);
        }
        LegacyBlock107 legacy = (LegacyBlock107) block;
        int type = legacy.func_149645_b();
        if (type == -1) return false;
        legacy.func_149719_a(world, x, y, z);
        func_147775_a(block);
        ISimpleBlockRenderingHandler handler = type == 0 ? null : ClientShims107.blockHandler(type);
        if (handler != null) return handler.renderWorldBlock(world, x, y, z, block, type, this);
        if (type == 1) return func_147746_l(block, x, y, z);
        return func_147784_q(block, x, y, z);
    }

    /** {@code renderCrossedSquares(block, x, y, z)}. */
    public boolean func_147746_l(Block block, int x, int y, int z) {
        IBlockAccess world = world();
        Tessellator107 t = tessellator();
        t.func_78380_c(brightness(block, world, x, y, z));
        int color = colorMultiplier(block, world, x, y, z);
        t.func_78386_a((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F);
        BlockPos pos = new BlockPos(x, y, z);
        IBlockState state = world.getBlockState(pos);
        int meta = state.getBlock() == block ? block.getMetaFromState(state) : 0;
        func_147765_a(func_147787_a(block, 2, meta), x, y, z, 1.0F);
        return true;
    }

    /** {@code drawCrossedSquares(icon, x, y, z, scale)}. */
    public void func_147765_a(IIcon icon, double x, double y, double z, float scale) {
        if (this.field_147840_d != null) icon = this.field_147840_d;
        double u0 = icon.func_94209_e(), v0 = icon.func_94206_g(), u1 = icon.func_94212_f(), v1 = icon.func_94210_h();
        double half = 0.45D * scale;
        double x0 = x + 0.5D - half, x1 = x + 0.5D + half, z0 = z + 0.5D - half, z1 = z + 0.5D + half, top = y + scale;
        Tessellator107 t = tessellator();
        t.func_78374_a(x0, top, z0, u0, v0);
        t.func_78374_a(x0, y, z0, u0, v1);
        t.func_78374_a(x1, y, z1, u1, v1);
        t.func_78374_a(x1, top, z1, u1, v0);
        t.func_78374_a(x1, top, z1, u0, v0);
        t.func_78374_a(x1, y, z1, u0, v1);
        t.func_78374_a(x0, y, z0, u1, v1);
        t.func_78374_a(x0, top, z0, u1, v0);
        t.func_78374_a(x0, top, z1, u0, v0);
        t.func_78374_a(x0, y, z1, u0, v1);
        t.func_78374_a(x1, y, z0, u1, v1);
        t.func_78374_a(x1, top, z0, u1, v0);
        t.func_78374_a(x1, top, z0, u0, v0);
        t.func_78374_a(x1, y, z0, u0, v1);
        t.func_78374_a(x0, y, z1, u1, v1);
        t.func_78374_a(x0, top, z1, u1, v0);
    }

    /** {@code renderBlockSandFalling(block, world, x, y, z, meta)}: the block's cube about the origin, drawn at once. */
    public void func_147749_a(Block block, World world, int x, int y, int z, int meta) {
        func_147775_a(block);
        Tessellator107 t = tessellator();
        t.func_78382_b();
        t.func_78380_c(brightness(block, world, x, y, z));
        for (int side = 0; side < 6; side++) {
            float shade = side == 0 ? 0.5F : side == 1 ? 1.0F : side < 4 ? 0.8F : 0.6F;
            t.func_78386_a(shade, shade, shade);
            face(block, side, -0.5D, -0.5D, -0.5D, func_147787_a(block, side, meta));
        }
        t.func_78381_a();
    }

    private void face(Block block, int side, double x, double y, double z, IIcon icon) {
        switch (side) {
            case 0: func_147768_a(block, x, y, z, icon); break;
            case 1: func_147806_b(block, x, y, z, icon); break;
            case 2: func_147761_c(block, x, y, z, icon); break;
            case 3: func_147734_d(block, x, y, z, icon); break;
            case 4: func_147798_e(block, x, y, z, icon); break;
            default: func_147764_f(block, x, y, z, icon); break;
        }
    }

    private static final float[][] NORMALS = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};

    /** {@code renderBlockAsItem(block, meta, brightness)}: in an inventory or a hand, drawn at once. */
    public void func_147800_a(Block block, int meta, float multiplier) {
        int type = block instanceof LegacyBlock107 ? ((LegacyBlock107) block).func_149645_b() : 0;
        if (this.field_147844_c) {
            int color = block instanceof LegacyBlock107 ? ((LegacyBlock107) block).func_149741_i(meta) : 0xFFFFFF;
            GL11.glColor4f((color >> 16 & 255) / 255.0F * multiplier, (color >> 8 & 255) / 255.0F * multiplier, (color & 255) / 255.0F * multiplier, 1.0F);
        }
        ISimpleBlockRenderingHandler handler = type <= 1 ? null : ClientShims107.blockHandler(type);
        if (handler != null) {
            handler.renderInventoryBlock(block, meta, type, this);
            return;
        }
        Tessellator107 t = tessellator();
        if (type == 1) {
            t.func_78382_b();
            t.func_78375_b(0.0F, -1.0F, 0.0F);
            func_147765_a(func_147787_a(block, 2, meta), -0.5D, -0.5D, -0.5D, 1.0F);
            t.func_78381_a();
            return;
        }
        func_147775_a(block);
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
        for (int side = 0; side < 6; side++) {
            t.func_78382_b();
            t.func_78375_b(NORMALS[side][0], NORMALS[side][1], NORMALS[side][2]);
            face(block, side, 0.0D, 0.0D, 0.0D, func_147787_a(block, side, meta));
            t.func_78381_a();
        }
        GL11.glTranslatef(0.5F, 0.5F, 0.5F);
    }

    /** {@code renderItemIn3d(renderType)}: whether an item of a block of that render type is drawn as a block. */
    public static boolean func_147739_a(int type) {
        if (type == 0 || type == 31 || type == 39 || type == 13 || type == 10 || type == 11 || type == 27 || type == 22 || type == 21 || type == 16
                || type == 26 || type == 32 || type == 34 || type == 35) return true;
        ISimpleBlockRenderingHandler handler = ClientShims107.blockHandler(type);
        return handler != null && handler.shouldRender3DInInventory(type);
    }
}
