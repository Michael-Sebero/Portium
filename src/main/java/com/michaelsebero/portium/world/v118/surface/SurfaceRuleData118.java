package com.michaelsebero.portium.world.v118.surface;

import com.michaelsebero.portium.world.v118.noise.Noises118;

/**
 * 1.18.2's SurfaceRuleData.overworld(), converted mechanically from the decompiled source by conv_surface.py
 * (Claude/portium/tools): the overworld's surface rules, with biomes by 1.18 id. 1.20.1's three mangrove swamp rules
 * (mud on and under the floor, swamp puddles from y 60) are added by hand.
 */
public final class SurfaceRuleData118 {

   /** The rules' blocks, as 1.12 or Portium has them. */
   static final SurfaceBlocks118 B = new SurfaceBlocks118();

   /** SurfaceRuleData's state rules. */
   private static final class R {
      static final SurfaceRules118.RuleSource AIR = SurfaceRules118.state(B.AIR);
      static final SurfaceRules118.RuleSource BEDROCK = SurfaceRules118.state(B.BEDROCK);
      static final SurfaceRules118.RuleSource WHITE_TERRACOTTA = SurfaceRules118.state(B.WHITE_TERRACOTTA);
      static final SurfaceRules118.RuleSource ORANGE_TERRACOTTA = SurfaceRules118.state(B.ORANGE_TERRACOTTA);
      static final SurfaceRules118.RuleSource TERRACOTTA = SurfaceRules118.state(B.TERRACOTTA);
      static final SurfaceRules118.RuleSource RED_SAND = SurfaceRules118.state(B.RED_SAND);
      static final SurfaceRules118.RuleSource RED_SANDSTONE = SurfaceRules118.state(B.RED_SANDSTONE);
      static final SurfaceRules118.RuleSource STONE = SurfaceRules118.state(B.STONE);
      static final SurfaceRules118.RuleSource DEEPSLATE = SurfaceRules118.state(B.DEEPSLATE);
      static final SurfaceRules118.RuleSource DIRT = SurfaceRules118.state(B.DIRT);
      static final SurfaceRules118.RuleSource PODZOL = SurfaceRules118.state(B.PODZOL);
      static final SurfaceRules118.RuleSource COARSE_DIRT = SurfaceRules118.state(B.COARSE_DIRT);
      static final SurfaceRules118.RuleSource MYCELIUM = SurfaceRules118.state(B.MYCELIUM);
      static final SurfaceRules118.RuleSource GRASS_BLOCK = SurfaceRules118.state(B.GRASS_BLOCK);
      static final SurfaceRules118.RuleSource CALCITE = SurfaceRules118.state(B.CALCITE);
      static final SurfaceRules118.RuleSource GRAVEL = SurfaceRules118.state(B.GRAVEL);
      static final SurfaceRules118.RuleSource SAND = SurfaceRules118.state(B.SAND);
      static final SurfaceRules118.RuleSource SANDSTONE = SurfaceRules118.state(B.SANDSTONE);
      static final SurfaceRules118.RuleSource PACKED_ICE = SurfaceRules118.state(B.PACKED_ICE);
      static final SurfaceRules118.RuleSource SNOW_BLOCK = SurfaceRules118.state(B.SNOW_BLOCK);
      static final SurfaceRules118.RuleSource POWDER_SNOW = SurfaceRules118.state(B.POWDER_SNOW);
      static final SurfaceRules118.RuleSource ICE = SurfaceRules118.state(B.ICE);
      static final SurfaceRules118.RuleSource WATER = SurfaceRules118.state(B.WATER);
      /** 1.19's mangrove swamp floor (only 1.20.1 generation has the biome). */
      static final SurfaceRules118.RuleSource MUD = SurfaceRules118.state(B.MUD);
   }

   public static SurfaceRules118.RuleSource overworld() {
      final boolean p_198381_ = true, p_198382_ = false, p_198383_ = true;
      SurfaceRules118.ConditionSource surfacerules$conditionsource = SurfaceRules118.yBlockCheck(SurfaceRules118.VerticalAnchor.absolute(97), 2);
      SurfaceRules118.ConditionSource surfacerules$conditionsource1 = SurfaceRules118.yBlockCheck(SurfaceRules118.VerticalAnchor.absolute(256), 0);
      SurfaceRules118.ConditionSource surfacerules$conditionsource2 = SurfaceRules118.yStartCheck(SurfaceRules118.VerticalAnchor.absolute(63), -1);
      SurfaceRules118.ConditionSource surfacerules$conditionsource3 = SurfaceRules118.yStartCheck(SurfaceRules118.VerticalAnchor.absolute(74), 1);
      SurfaceRules118.ConditionSource surfacerules$conditionsource4 = SurfaceRules118.yBlockCheck(SurfaceRules118.VerticalAnchor.absolute(62), 0);
      SurfaceRules118.ConditionSource surfacerules$conditionsource5 = SurfaceRules118.yBlockCheck(SurfaceRules118.VerticalAnchor.absolute(63), 0);
      SurfaceRules118.ConditionSource surfacerules$conditionsource6 = SurfaceRules118.waterBlockCheck(-1, 0);
      SurfaceRules118.ConditionSource surfacerules$conditionsource7 = SurfaceRules118.waterBlockCheck(0, 0);
      SurfaceRules118.ConditionSource surfacerules$conditionsource8 = SurfaceRules118.waterStartCheck(-6, -1);
      SurfaceRules118.ConditionSource surfacerules$conditionsource9 = SurfaceRules118.hole();
      SurfaceRules118.ConditionSource surfacerules$conditionsource10 = SurfaceRules118.isBiome("frozen_ocean", "deep_frozen_ocean");
      SurfaceRules118.ConditionSource surfacerules$conditionsource11 = SurfaceRules118.steep();
      SurfaceRules118.RuleSource surfacerules$rulesource = SurfaceRules118.sequence(SurfaceRules118.ifTrue(surfacerules$conditionsource7, R.GRASS_BLOCK), R.DIRT);
      SurfaceRules118.RuleSource surfacerules$rulesource1 = SurfaceRules118.sequence(SurfaceRules118.ifTrue(SurfaceRules118.ON_CEILING, R.SANDSTONE), R.SAND);
      SurfaceRules118.RuleSource surfacerules$rulesource2 = SurfaceRules118.sequence(SurfaceRules118.ifTrue(SurfaceRules118.ON_CEILING, R.STONE), R.GRAVEL);
      SurfaceRules118.ConditionSource surfacerules$conditionsource12 = SurfaceRules118.isBiome("warm_ocean", "beach", "snowy_beach");
      SurfaceRules118.ConditionSource surfacerules$conditionsource13 = SurfaceRules118.isBiome("desert");
      SurfaceRules118.RuleSource surfacerules$rulesource3 = SurfaceRules118.sequence(SurfaceRules118.ifTrue(SurfaceRules118.isBiome("stony_peaks"), SurfaceRules118.sequence(SurfaceRules118.ifTrue(SurfaceRules118.noiseCondition(Noises118.CALCITE, -0.0125D, 0.0125D), R.CALCITE), R.STONE)), SurfaceRules118.ifTrue(SurfaceRules118.isBiome("stony_shore"), SurfaceRules118.sequence(SurfaceRules118.ifTrue(SurfaceRules118.noiseCondition(Noises118.GRAVEL, -0.05D, 0.05D), surfacerules$rulesource2), R.STONE)), SurfaceRules118.ifTrue(SurfaceRules118.isBiome("windswept_hills"), SurfaceRules118.ifTrue(surfaceNoiseAbove(1.0D), R.STONE)), SurfaceRules118.ifTrue(surfacerules$conditionsource12, surfacerules$rulesource1), SurfaceRules118.ifTrue(surfacerules$conditionsource13, surfacerules$rulesource1), SurfaceRules118.ifTrue(SurfaceRules118.isBiome("dripstone_caves"), R.STONE));
      SurfaceRules118.RuleSource surfacerules$rulesource4 = SurfaceRules118.ifTrue(SurfaceRules118.noiseCondition(Noises118.POWDER_SNOW, 0.45D, 0.58D), SurfaceRules118.ifTrue(surfacerules$conditionsource7, R.POWDER_SNOW));
      SurfaceRules118.RuleSource surfacerules$rulesource5 = SurfaceRules118.ifTrue(SurfaceRules118.noiseCondition(Noises118.POWDER_SNOW, 0.35D, 0.6D), SurfaceRules118.ifTrue(surfacerules$conditionsource7, R.POWDER_SNOW));
      SurfaceRules118.RuleSource surfacerules$rulesource6 = SurfaceRules118.sequence(SurfaceRules118.ifTrue(SurfaceRules118.isBiome("frozen_peaks"), SurfaceRules118.sequence(SurfaceRules118.ifTrue(surfacerules$conditionsource11, R.PACKED_ICE), SurfaceRules118.ifTrue(SurfaceRules118.noiseCondition(Noises118.PACKED_ICE, -0.5D, 0.2D), R.PACKED_ICE), SurfaceRules118.ifTrue(SurfaceRules118.noiseCondition(Noises118.ICE, -0.0625D, 0.025D), R.ICE), SurfaceRules118.ifTrue(surfacerules$conditionsource7, R.SNOW_BLOCK))), SurfaceRules118.ifTrue(SurfaceRules118.isBiome("snowy_slopes"), SurfaceRules118.sequence(SurfaceRules118.ifTrue(surfacerules$conditionsource11, R.STONE), surfacerules$rulesource4, SurfaceRules118.ifTrue(surfacerules$conditionsource7, R.SNOW_BLOCK))), SurfaceRules118.ifTrue(SurfaceRules118.isBiome("jagged_peaks"), R.STONE), SurfaceRules118.ifTrue(SurfaceRules118.isBiome("grove"), SurfaceRules118.sequence(surfacerules$rulesource4, R.DIRT)), surfacerules$rulesource3, SurfaceRules118.ifTrue(SurfaceRules118.isBiome("windswept_savanna"), SurfaceRules118.ifTrue(surfaceNoiseAbove(1.75D), R.STONE)), SurfaceRules118.ifTrue(SurfaceRules118.isBiome("windswept_gravelly_hills"), SurfaceRules118.sequence(SurfaceRules118.ifTrue(surfaceNoiseAbove(2.0D), surfacerules$rulesource2), SurfaceRules118.ifTrue(surfaceNoiseAbove(1.0D), R.STONE), SurfaceRules118.ifTrue(surfaceNoiseAbove(-1.0D), R.DIRT), surfacerules$rulesource2)), SurfaceRules118.ifTrue(SurfaceRules118.isBiome("mangrove_swamp"), R.MUD), R.DIRT);
      SurfaceRules118.RuleSource surfacerules$rulesource7 = SurfaceRules118.sequence(SurfaceRules118.ifTrue(SurfaceRules118.isBiome("frozen_peaks"), SurfaceRules118.sequence(SurfaceRules118.ifTrue(surfacerules$conditionsource11, R.PACKED_ICE), SurfaceRules118.ifTrue(SurfaceRules118.noiseCondition(Noises118.PACKED_ICE, 0.0D, 0.2D), R.PACKED_ICE), SurfaceRules118.ifTrue(SurfaceRules118.noiseCondition(Noises118.ICE, 0.0D, 0.025D), R.ICE), SurfaceRules118.ifTrue(surfacerules$conditionsource7, R.SNOW_BLOCK))), SurfaceRules118.ifTrue(SurfaceRules118.isBiome("snowy_slopes"), SurfaceRules118.sequence(SurfaceRules118.ifTrue(surfacerules$conditionsource11, R.STONE), surfacerules$rulesource5, SurfaceRules118.ifTrue(surfacerules$conditionsource7, R.SNOW_BLOCK))), SurfaceRules118.ifTrue(SurfaceRules118.isBiome("jagged_peaks"), SurfaceRules118.sequence(SurfaceRules118.ifTrue(surfacerules$conditionsource11, R.STONE), SurfaceRules118.ifTrue(surfacerules$conditionsource7, R.SNOW_BLOCK))), SurfaceRules118.ifTrue(SurfaceRules118.isBiome("grove"), SurfaceRules118.sequence(surfacerules$rulesource5, SurfaceRules118.ifTrue(surfacerules$conditionsource7, R.SNOW_BLOCK))), surfacerules$rulesource3, SurfaceRules118.ifTrue(SurfaceRules118.isBiome("windswept_savanna"), SurfaceRules118.sequence(SurfaceRules118.ifTrue(surfaceNoiseAbove(1.75D), R.STONE), SurfaceRules118.ifTrue(surfaceNoiseAbove(-0.5D), R.COARSE_DIRT))), SurfaceRules118.ifTrue(SurfaceRules118.isBiome("windswept_gravelly_hills"), SurfaceRules118.sequence(SurfaceRules118.ifTrue(surfaceNoiseAbove(2.0D), surfacerules$rulesource2), SurfaceRules118.ifTrue(surfaceNoiseAbove(1.0D), R.STONE), SurfaceRules118.ifTrue(surfaceNoiseAbove(-1.0D), surfacerules$rulesource), surfacerules$rulesource2)), SurfaceRules118.ifTrue(SurfaceRules118.isBiome("old_growth_pine_taiga", "old_growth_spruce_taiga"), SurfaceRules118.sequence(SurfaceRules118.ifTrue(surfaceNoiseAbove(1.75D), R.COARSE_DIRT), SurfaceRules118.ifTrue(surfaceNoiseAbove(-0.95D), R.PODZOL))), SurfaceRules118.ifTrue(SurfaceRules118.isBiome("ice_spikes"), SurfaceRules118.ifTrue(surfacerules$conditionsource7, R.SNOW_BLOCK)), SurfaceRules118.ifTrue(SurfaceRules118.isBiome("mangrove_swamp"), R.MUD), SurfaceRules118.ifTrue(SurfaceRules118.isBiome("mushroom_fields"), R.MYCELIUM), surfacerules$rulesource);
      SurfaceRules118.ConditionSource surfacerules$conditionsource14 = SurfaceRules118.noiseCondition(Noises118.SURFACE, -0.909D, -0.5454D);
      SurfaceRules118.ConditionSource surfacerules$conditionsource15 = SurfaceRules118.noiseCondition(Noises118.SURFACE, -0.1818D, 0.1818D);
      SurfaceRules118.ConditionSource surfacerules$conditionsource16 = SurfaceRules118.noiseCondition(Noises118.SURFACE, 0.5454D, 0.909D);
      SurfaceRules118.RuleSource surfacerules$rulesource8 = SurfaceRules118.sequence(SurfaceRules118.ifTrue(SurfaceRules118.ON_FLOOR, SurfaceRules118.sequence(SurfaceRules118.ifTrue(SurfaceRules118.isBiome("wooded_badlands"), SurfaceRules118.ifTrue(surfacerules$conditionsource, SurfaceRules118.sequence(SurfaceRules118.ifTrue(surfacerules$conditionsource14, R.COARSE_DIRT), SurfaceRules118.ifTrue(surfacerules$conditionsource15, R.COARSE_DIRT), SurfaceRules118.ifTrue(surfacerules$conditionsource16, R.COARSE_DIRT), surfacerules$rulesource))), SurfaceRules118.ifTrue(SurfaceRules118.isBiome("swamp"), SurfaceRules118.ifTrue(surfacerules$conditionsource4, SurfaceRules118.ifTrue(SurfaceRules118.not(surfacerules$conditionsource5), SurfaceRules118.ifTrue(SurfaceRules118.noiseCondition(Noises118.SWAMP, 0.0D), R.WATER)))), SurfaceRules118.ifTrue(SurfaceRules118.isBiome("mangrove_swamp"), SurfaceRules118.ifTrue(SurfaceRules118.yBlockCheck(SurfaceRules118.VerticalAnchor.absolute(60), 0), SurfaceRules118.ifTrue(SurfaceRules118.not(surfacerules$conditionsource5), SurfaceRules118.ifTrue(SurfaceRules118.noiseCondition(Noises118.SWAMP, 0.0D), R.WATER)))))), SurfaceRules118.ifTrue(SurfaceRules118.isBiome("badlands", "eroded_badlands", "wooded_badlands"), SurfaceRules118.sequence(SurfaceRules118.ifTrue(SurfaceRules118.ON_FLOOR, SurfaceRules118.sequence(SurfaceRules118.ifTrue(surfacerules$conditionsource1, R.ORANGE_TERRACOTTA), SurfaceRules118.ifTrue(surfacerules$conditionsource3, SurfaceRules118.sequence(SurfaceRules118.ifTrue(surfacerules$conditionsource14, R.TERRACOTTA), SurfaceRules118.ifTrue(surfacerules$conditionsource15, R.TERRACOTTA), SurfaceRules118.ifTrue(surfacerules$conditionsource16, R.TERRACOTTA), SurfaceRules118.bandlands())), SurfaceRules118.ifTrue(surfacerules$conditionsource6, SurfaceRules118.sequence(SurfaceRules118.ifTrue(SurfaceRules118.ON_CEILING, R.RED_SANDSTONE), R.RED_SAND)), SurfaceRules118.ifTrue(SurfaceRules118.not(surfacerules$conditionsource9), R.ORANGE_TERRACOTTA), SurfaceRules118.ifTrue(surfacerules$conditionsource8, R.WHITE_TERRACOTTA), surfacerules$rulesource2)), SurfaceRules118.ifTrue(surfacerules$conditionsource2, SurfaceRules118.sequence(SurfaceRules118.ifTrue(surfacerules$conditionsource5, SurfaceRules118.ifTrue(SurfaceRules118.not(surfacerules$conditionsource3), R.ORANGE_TERRACOTTA)), SurfaceRules118.bandlands())), SurfaceRules118.ifTrue(SurfaceRules118.UNDER_FLOOR, SurfaceRules118.ifTrue(surfacerules$conditionsource8, R.WHITE_TERRACOTTA)))), SurfaceRules118.ifTrue(SurfaceRules118.ON_FLOOR, SurfaceRules118.ifTrue(surfacerules$conditionsource6, SurfaceRules118.sequence(SurfaceRules118.ifTrue(surfacerules$conditionsource10, SurfaceRules118.ifTrue(surfacerules$conditionsource9, SurfaceRules118.sequence(SurfaceRules118.ifTrue(surfacerules$conditionsource7, R.AIR), SurfaceRules118.ifTrue(SurfaceRules118.temperature(), R.ICE), R.WATER))), surfacerules$rulesource7))), SurfaceRules118.ifTrue(surfacerules$conditionsource8, SurfaceRules118.sequence(SurfaceRules118.ifTrue(SurfaceRules118.ON_FLOOR, SurfaceRules118.ifTrue(surfacerules$conditionsource10, SurfaceRules118.ifTrue(surfacerules$conditionsource9, R.WATER))), SurfaceRules118.ifTrue(SurfaceRules118.UNDER_FLOOR, surfacerules$rulesource6), SurfaceRules118.ifTrue(surfacerules$conditionsource12, SurfaceRules118.ifTrue(SurfaceRules118.DEEP_UNDER_FLOOR, R.SANDSTONE)), SurfaceRules118.ifTrue(surfacerules$conditionsource13, SurfaceRules118.ifTrue(SurfaceRules118.VERY_DEEP_UNDER_FLOOR, R.SANDSTONE)))), SurfaceRules118.ifTrue(SurfaceRules118.ON_FLOOR, SurfaceRules118.sequence(SurfaceRules118.ifTrue(SurfaceRules118.isBiome("frozen_peaks", "jagged_peaks"), R.STONE), SurfaceRules118.ifTrue(SurfaceRules118.isBiome("warm_ocean", "lukewarm_ocean", "deep_lukewarm_ocean"), surfacerules$rulesource1), surfacerules$rulesource2)));
      java.util.List<SurfaceRules118.RuleSource> builder = new java.util.ArrayList<>();
      if (p_198382_) {
         builder.add(SurfaceRules118.ifTrue(SurfaceRules118.not(SurfaceRules118.verticalGradient("bedrock_roof", SurfaceRules118.VerticalAnchor.belowTop(5), SurfaceRules118.VerticalAnchor.top())), R.BEDROCK));
      }

      if (p_198383_) {
         builder.add(SurfaceRules118.ifTrue(SurfaceRules118.verticalGradient("bedrock_floor", SurfaceRules118.VerticalAnchor.bottom(), SurfaceRules118.VerticalAnchor.aboveBottom(5)), R.BEDROCK));
      }

      SurfaceRules118.RuleSource surfacerules$rulesource9 = SurfaceRules118.ifTrue(SurfaceRules118.abovePreliminarySurface(), surfacerules$rulesource8);
      builder.add(p_198381_ ? surfacerules$rulesource9 : surfacerules$rulesource8);
      builder.add(SurfaceRules118.ifTrue(SurfaceRules118.verticalGradient("deepslate", SurfaceRules118.VerticalAnchor.absolute(0), SurfaceRules118.VerticalAnchor.absolute(8)), R.DEEPSLATE));
      return SurfaceRules118.sequence(builder.toArray(new SurfaceRules118.RuleSource[0]));
   }

   private static SurfaceRules118.ConditionSource surfaceNoiseAbove(double value) {
      return SurfaceRules118.noiseCondition(Noises118.SURFACE, value / 8.25D, Double.MAX_VALUE);
   }

   private SurfaceRuleData118() {}
}
