package com.michaelsebero.portium.world.v118.noise;

/** 1.18.2's noise parameters (NoiseData), by name, and Noises.instantiate: each noise seeded by the hash of its id. */
public final class Noises118 {

    public static final Key TEMPERATURE = new Key("temperature", -10, 1.5D, 0.0D, 1.0D, 0.0D, 0.0D, 0.0D);
    public static final Key VEGETATION = new Key("vegetation", -8, 1.0D, 1.0D, 0.0D, 0.0D, 0.0D, 0.0D);
    public static final Key CONTINENTALNESS = new Key("continentalness", -9, 1.0D, 1.0D, 2.0D, 2.0D, 2.0D, 1.0D, 1.0D, 1.0D, 1.0D);
    public static final Key EROSION = new Key("erosion", -9, 1.0D, 1.0D, 0.0D, 1.0D, 1.0D);
    public static final Key RIDGE = new Key("ridge", -7, 1.0D, 2.0D, 1.0D, 0.0D, 0.0D, 0.0D);
    public static final Key SHIFT = new Key("offset", -3, 1.0D, 1.0D, 1.0D, 0.0D);
    public static final Key AQUIFER_BARRIER = new Key("aquifer_barrier", -3, 1.0D);
    public static final Key AQUIFER_FLUID_LEVEL_FLOODEDNESS = new Key("aquifer_fluid_level_floodedness", -7, 1.0D);
    public static final Key AQUIFER_LAVA = new Key("aquifer_lava", -1, 1.0D);
    public static final Key AQUIFER_FLUID_LEVEL_SPREAD = new Key("aquifer_fluid_level_spread", -5, 1.0D);
    public static final Key PILLAR = new Key("pillar", -7, 1.0D, 1.0D);
    public static final Key PILLAR_RARENESS = new Key("pillar_rareness", -8, 1.0D);
    public static final Key PILLAR_THICKNESS = new Key("pillar_thickness", -8, 1.0D);
    public static final Key SPAGHETTI_2D = new Key("spaghetti_2d", -7, 1.0D);
    public static final Key SPAGHETTI_2D_ELEVATION = new Key("spaghetti_2d_elevation", -8, 1.0D);
    public static final Key SPAGHETTI_2D_MODULATOR = new Key("spaghetti_2d_modulator", -11, 1.0D);
    public static final Key SPAGHETTI_2D_THICKNESS = new Key("spaghetti_2d_thickness", -11, 1.0D);
    public static final Key SPAGHETTI_3D_1 = new Key("spaghetti_3d_1", -7, 1.0D);
    public static final Key SPAGHETTI_3D_2 = new Key("spaghetti_3d_2", -7, 1.0D);
    public static final Key SPAGHETTI_3D_RARITY = new Key("spaghetti_3d_rarity", -11, 1.0D);
    public static final Key SPAGHETTI_3D_THICKNESS = new Key("spaghetti_3d_thickness", -8, 1.0D);
    public static final Key SPAGHETTI_ROUGHNESS = new Key("spaghetti_roughness", -5, 1.0D);
    public static final Key SPAGHETTI_ROUGHNESS_MODULATOR = new Key("spaghetti_roughness_modulator", -8, 1.0D);
    public static final Key CAVE_ENTRANCE = new Key("cave_entrance", -7, 0.4D, 0.5D, 1.0D);
    public static final Key CAVE_LAYER = new Key("cave_layer", -8, 1.0D);
    public static final Key CAVE_CHEESE = new Key("cave_cheese", -8, 0.5D, 1.0D, 2.0D, 1.0D, 2.0D, 1.0D, 0.0D, 2.0D, 0.0D);
    public static final Key ORE_VEININESS = new Key("ore_veininess", -8, 1.0D);
    public static final Key ORE_VEIN_A = new Key("ore_vein_a", -7, 1.0D);
    public static final Key ORE_VEIN_B = new Key("ore_vein_b", -7, 1.0D);
    public static final Key ORE_GAP = new Key("ore_gap", -5, 1.0D);
    public static final Key NOODLE = new Key("noodle", -8, 1.0D);
    public static final Key NOODLE_THICKNESS = new Key("noodle_thickness", -8, 1.0D);
    public static final Key NOODLE_RIDGE_A = new Key("noodle_ridge_a", -7, 1.0D);
    public static final Key NOODLE_RIDGE_B = new Key("noodle_ridge_b", -7, 1.0D);
    public static final Key JAGGED = new Key("jagged", -16, 1.0D, 1.0D, 1.0D, 1.0D, 1.0D, 1.0D, 1.0D, 1.0D, 1.0D, 1.0D, 1.0D, 1.0D, 1.0D, 1.0D, 1.0D, 1.0D);
    public static final Key SURFACE = new Key("surface", -6, 1.0D, 1.0D, 1.0D);
    public static final Key SURFACE_SECONDARY = new Key("surface_secondary", -6, 1.0D, 1.0D, 0.0D, 1.0D);
    public static final Key CLAY_BANDS_OFFSET = new Key("clay_bands_offset", -8, 1.0D);
    public static final Key BADLANDS_PILLAR = new Key("badlands_pillar", -2, 1.0D, 1.0D, 1.0D, 1.0D);
    public static final Key BADLANDS_PILLAR_ROOF = new Key("badlands_pillar_roof", -8, 1.0D);
    public static final Key BADLANDS_SURFACE = new Key("badlands_surface", -6, 1.0D, 1.0D, 1.0D);
    public static final Key ICEBERG_PILLAR = new Key("iceberg_pillar", -6, 1.0D, 1.0D, 1.0D, 1.0D);
    public static final Key ICEBERG_PILLAR_ROOF = new Key("iceberg_pillar_roof", -3, 1.0D);
    public static final Key ICEBERG_SURFACE = new Key("iceberg_surface", -6, 1.0D, 1.0D, 1.0D);
    public static final Key SWAMP = new Key("surface_swamp", -2, 1.0D);
    public static final Key CALCITE = new Key("calcite", -9, 1.0D, 1.0D, 1.0D, 1.0D);
    public static final Key GRAVEL = new Key("gravel", -8, 1.0D, 1.0D, 1.0D, 1.0D);
    public static final Key POWDER_SNOW = new Key("powder_snow", -6, 1.0D, 1.0D, 1.0D, 1.0D);
    public static final Key PACKED_ICE = new Key("packed_ice", -7, 1.0D, 1.0D, 1.0D, 1.0D);
    public static final Key ICE = new Key("ice", -4, 1.0D, 1.0D, 1.0D, 1.0D);
    public static final Key PATCH = new Key("patch", -5, 1.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.013333333333333334D);

    /** A noise's id and parameters. */
    public static final class Key {
        public final String id;
        public final NormalNoise118.Parameters parameters;

        Key(String id, int firstOctave, double... amplitudes) {
            this.id = id;
            this.parameters = new NormalNoise118.Parameters(firstOctave, amplitudes);
        }
    }

    /** Noises.instantiate: the noise seeded from the hash of its id. */
    public static NormalNoise118 instantiate(PositionalRandom random, Key key) {
        return NormalNoise118.create(random.fromHashOf("minecraft:" + key.id), key.parameters);
    }

    private Noises118() {}
}
