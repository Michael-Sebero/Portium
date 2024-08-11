package com.michaelsebero.portium.world.v118.surface;

import com.michaelsebero.portium.world.v118.noise.Mth118;
import com.michaelsebero.portium.world.v118.noise.NormalNoise118;
import com.michaelsebero.portium.world.v118.noise.Noises118;
import com.michaelsebero.portium.world.v118.noise.PositionalRandom;
import com.michaelsebero.portium.world.v118.terrain.NoiseChunk118;
import com.michaelsebero.portium.world.v118.terrain.NoiseRouter118;
import net.minecraft.block.state.IBlockState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/** 1.18.2's SurfaceRules: conditions and rules over a column, evaluated lazily per column (XZ) or per block (Y). */
public final class SurfaceRules118 {

    public interface Condition {
        boolean test();
    }

    public interface ConditionSource extends Function<Context, Condition> {}

    public interface SurfaceRule {
        IBlockState tryApply(int x, int y, int z);
    }

    public interface RuleSource extends Function<Context, SurfaceRule> {}

    /** 1.18's VerticalAnchor over the overworld's generation height (-64 to 319). */
    public static final class VerticalAnchor {
        private final int y;

        private VerticalAnchor(int y) {
            this.y = y;
        }

        public static VerticalAnchor absolute(int y) {
            return new VerticalAnchor(y);
        }

        public static VerticalAnchor aboveBottom(int offset) {
            return new VerticalAnchor(NoiseRouter118.MIN_Y + offset);
        }

        public static VerticalAnchor belowTop(int offset) {
            return new VerticalAnchor(NoiseRouter118.HEIGHT - 1 + NoiseRouter118.MIN_Y - offset);
        }

        public static VerticalAnchor bottom() {
            return aboveBottom(0);
        }

        public static VerticalAnchor top() {
            return belowTop(0);
        }

        int resolveY() {
            return this.y;
        }
    }

    public static final ConditionSource ON_FLOOR = stoneDepthCheck(0, false, 0, false);
    public static final ConditionSource UNDER_FLOOR = stoneDepthCheck(0, true, 0, false);
    public static final ConditionSource DEEP_UNDER_FLOOR = stoneDepthCheck(0, true, 6, false);
    public static final ConditionSource VERY_DEEP_UNDER_FLOOR = stoneDepthCheck(0, true, 30, false);
    public static final ConditionSource ON_CEILING = stoneDepthCheck(0, false, 0, true);
    public static final ConditionSource UNDER_CEILING = stoneDepthCheck(0, true, 0, true);

    private static ConditionSource stoneDepthCheck(int offset, boolean addSurfaceDepth, int secondaryDepthRange, boolean ceiling) {
        return c -> c.new LazyY() {
            @Override
            boolean compute() {
                int depth = ceiling ? this.context().stoneDepthBelow : this.context().stoneDepthAbove;
                int surface = addSurfaceDepth ? this.context().surfaceDepth : 0;
                int secondary = secondaryDepthRange == 0 ? 0 : (int) Mth118.map(this.context().getSurfaceSecondary(), -1.0D, 1.0D, 0.0D, secondaryDepthRange);
                return depth <= 1 + offset + surface + secondary;
            }
        };
    }

    public static ConditionSource not(ConditionSource target) {
        return c -> {
            Condition condition = target.apply(c);
            return () -> !condition.test();
        };
    }

    public static ConditionSource yBlockCheck(VerticalAnchor anchor, int surfaceDepthMultiplier) {
        return yCheck(anchor, surfaceDepthMultiplier, false);
    }

    public static ConditionSource yStartCheck(VerticalAnchor anchor, int surfaceDepthMultiplier) {
        return yCheck(anchor, surfaceDepthMultiplier, true);
    }

    private static ConditionSource yCheck(VerticalAnchor anchor, int multiplier, boolean addStoneDepth) {
        return c -> c.new LazyY() {
            @Override
            boolean compute() {
                Context x = this.context();
                return x.blockY + (addStoneDepth ? x.stoneDepthAbove : 0) >= anchor.resolveY() + x.surfaceDepth * multiplier;
            }
        };
    }

    public static ConditionSource waterBlockCheck(int offset, int multiplier) {
        return waterCheck(offset, multiplier, false);
    }

    public static ConditionSource waterStartCheck(int offset, int multiplier) {
        return waterCheck(offset, multiplier, true);
    }

    private static ConditionSource waterCheck(int offset, int multiplier, boolean addStoneDepth) {
        return c -> c.new LazyY() {
            @Override
            boolean compute() {
                Context x = this.context();
                return x.waterHeight == Integer.MIN_VALUE
                        || x.blockY + (addStoneDepth ? x.stoneDepthAbove : 0) >= x.waterHeight + offset + x.surfaceDepth * multiplier;
            }
        };
    }

    public static ConditionSource isBiome(String... biomes) {
        Set<String> set = new HashSet<>(Arrays.asList(biomes));
        return c -> c.new LazyY() {
            @Override
            boolean compute() {
                return set.contains(this.context().biome());
            }
        };
    }

    public static ConditionSource noiseCondition(Noises118.Key noise, double min) {
        return noiseCondition(noise, min, Double.MAX_VALUE);
    }

    public static ConditionSource noiseCondition(Noises118.Key noise, double min, double max) {
        return c -> {
            NormalNoise118 n = c.system.noise(noise);
            return c.new LazyXZ() {
                @Override
                boolean compute() {
                    double v = n.getValue(this.context().blockX, 0.0D, this.context().blockZ);
                    return v >= min && v <= max;
                }
            };
        };
    }

    public static ConditionSource verticalGradient(String name, VerticalAnchor trueAtAndBelow, VerticalAnchor falseAtAndAbove) {
        return c -> {
            int below = trueAtAndBelow.resolveY();
            int above = falseAtAndAbove.resolveY();
            PositionalRandom random = c.system.randomFactory(name);
            return c.new LazyY() {
                @Override
                boolean compute() {
                    int y = this.context().blockY;
                    if (y <= below) return true;
                    if (y >= above) return false;
                    double chance = Mth118.map(y, below, above, 1.0D, 0.0D);
                    return (double) random.at(this.context().blockX, y, this.context().blockZ).nextFloat() < chance;
                }
            };
        };
    }

    public static ConditionSource steep() {
        return c -> c.steep;
    }

    public static ConditionSource hole() {
        return c -> c.hole;
    }

    public static ConditionSource abovePreliminarySurface() {
        return c -> () -> c.blockY >= c.getMinSurfaceLevel();
    }

    public static ConditionSource temperature() {
        return c -> c.temperature;
    }

    public static RuleSource ifTrue(ConditionSource condition, RuleSource then) {
        return c -> {
            Condition test = condition.apply(c);
            SurfaceRule rule = then.apply(c);
            return (x, y, z) -> test.test() ? rule.tryApply(x, y, z) : null;
        };
    }

    public static RuleSource sequence(RuleSource... rules) {
        if (rules.length == 0) throw new IllegalArgumentException("Need at least 1 rule for a sequence");
        return c -> {
            if (rules.length == 1) return rules[0].apply(c);
            List<SurfaceRule> applied = new ArrayList<>();
            for (RuleSource rule : rules) applied.add(rule.apply(c));
            SurfaceRule[] array = applied.toArray(new SurfaceRule[0]);
            return (x, y, z) -> {
                for (SurfaceRule rule : array) {
                    IBlockState state = rule.tryApply(x, y, z);
                    if (state != null) return state;
                }
                return null;
            };
        };
    }

    public static RuleSource state(IBlockState state) {
        return c -> (x, y, z) -> state;
    }

    public static RuleSource bandlands() {
        return c -> c.system::getBand;
    }

    /** 1.18's SurfaceRules.Context for one chunk. */
    public static final class Context {
        final SurfaceSystem118 system;
        final NoiseChunk118 noiseChunk;
        final SurfaceSystem118.Column column;
        private final SurfaceSystem118.BiomeGetter biomes;
        final Condition temperature;
        final Condition steep;
        final Condition hole;
        long lastUpdateXZ = -9223372036854775807L;
        long lastUpdateY = -9223372036854775807L;
        int blockX;
        int blockZ;
        int surfaceDepth;
        private long lastSurfaceSecondaryUpdate = this.lastUpdateXZ - 1L;
        private double surfaceSecondary;
        private long lastMinSurfaceLevelUpdate = this.lastUpdateXZ - 1L;
        private int minSurfaceLevel;
        private long lastPreliminarySurfaceCellOrigin = Long.MAX_VALUE;
        private final int[] preliminarySurfaceCache = new int[4];
        int blockY;
        int waterHeight;
        int stoneDepthBelow;
        int stoneDepthAbove;
        private long biomeUpdate = Long.MIN_VALUE;
        private String biome;

        Context(SurfaceSystem118 system, NoiseChunk118 noiseChunk, SurfaceSystem118.Column column, SurfaceSystem118.BiomeGetter biomes) {
            this.system = system;
            this.noiseChunk = noiseChunk;
            this.column = column;
            this.biomes = biomes;
            this.temperature = new LazyY() {
                @Override
                boolean compute() {
                    Context c = this.context();
                    return system.coldEnoughToSnow(c.biome(), c.blockX, c.blockY, c.blockZ);
                }
            };
            this.steep = new LazyXZ() {
                @Override
                boolean compute() {
                    Context c = this.context();
                    int x = c.blockX & 15;
                    int z = c.blockZ & 15;
                    int north = c.column.surfaceHeight(x, Math.max(z - 1, 0));
                    int south = c.column.surfaceHeight(x, Math.min(z + 1, 15));
                    if (south >= north + 4) return true;
                    int west = c.column.surfaceHeight(Math.max(x - 1, 0), z);
                    int east = c.column.surfaceHeight(Math.min(x + 1, 15), z);
                    return west >= east + 4;
                }
            };
            this.hole = new LazyXZ() {
                @Override
                boolean compute() {
                    return this.context().surfaceDepth <= 0;
                }
            };
        }

        void updateXZ(int x, int z) {
            ++this.lastUpdateXZ;
            ++this.lastUpdateY;
            this.blockX = x;
            this.blockZ = z;
            this.surfaceDepth = this.system.getSurfaceDepth(x, z);
        }

        void updateY(int stoneDepthAbove, int stoneDepthBelow, int waterHeight, int x, int y, int z) {
            ++this.lastUpdateY;
            this.blockY = y;
            this.waterHeight = waterHeight;
            this.stoneDepthBelow = stoneDepthBelow;
            this.stoneDepthAbove = stoneDepthAbove;
        }

        String biome() {
            if (this.biomeUpdate != this.lastUpdateY) {
                this.biomeUpdate = this.lastUpdateY;
                this.biome = this.biomes.biome(this.blockX, this.blockY, this.blockZ);
            }
            return this.biome;
        }

        double getSurfaceSecondary() {
            if (this.lastSurfaceSecondaryUpdate != this.lastUpdateXZ) {
                this.lastSurfaceSecondaryUpdate = this.lastUpdateXZ;
                this.surfaceSecondary = this.system.getSurfaceSecondary(this.blockX, this.blockZ);
            }
            return this.surfaceSecondary;
        }

        int getMinSurfaceLevel() {
            if (this.lastMinSurfaceLevelUpdate != this.lastUpdateXZ) {
                this.lastMinSurfaceLevelUpdate = this.lastUpdateXZ;
                int cx = this.blockX >> 4;
                int cz = this.blockZ >> 4;
                long key = (long) cx & 4294967295L | ((long) cz & 4294967295L) << 32;
                if (this.lastPreliminarySurfaceCellOrigin != key) {
                    this.lastPreliminarySurfaceCellOrigin = key;
                    this.preliminarySurfaceCache[0] = this.noiseChunk.preliminarySurfaceLevel(cx << 4, cz << 4);
                    this.preliminarySurfaceCache[1] = this.noiseChunk.preliminarySurfaceLevel(cx + 1 << 4, cz << 4);
                    this.preliminarySurfaceCache[2] = this.noiseChunk.preliminarySurfaceLevel(cx << 4, cz + 1 << 4);
                    this.preliminarySurfaceCache[3] = this.noiseChunk.preliminarySurfaceLevel(cx + 1 << 4, cz + 1 << 4);
                }
                int level = Mth118.floor(Mth118.lerp2((double) ((float) (this.blockX & 15) / 16.0F), (double) ((float) (this.blockZ & 15) / 16.0F),
                        this.preliminarySurfaceCache[0], this.preliminarySurfaceCache[1], this.preliminarySurfaceCache[2], this.preliminarySurfaceCache[3]));
                this.minSurfaceLevel = level + this.surfaceDepth - 8;
            }
            return this.minSurfaceLevel;
        }

        /** A condition computed once per update of its kind. */
        abstract class Lazy implements Condition {
            private long lastUpdate = this.contextLastUpdate() - 1L;
            private boolean result;

            abstract long contextLastUpdate();

            abstract boolean compute();

            Context context() {
                return Context.this;
            }

            @Override
            public boolean test() {
                long update = this.contextLastUpdate();
                if (update != this.lastUpdate) {
                    this.lastUpdate = update;
                    this.result = this.compute();
                }
                return this.result;
            }
        }

        abstract class LazyXZ extends Lazy {
            @Override
            long contextLastUpdate() {
                return Context.this.lastUpdateXZ;
            }
        }

        abstract class LazyY extends Lazy {
            @Override
            long contextLastUpdate() {
                return Context.this.lastUpdateY;
            }
        }
    }

    private SurfaceRules118() {}
}
