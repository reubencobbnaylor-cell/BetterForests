package com.wildwood.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Scatters leaf litter, ferns, flowers and mushrooms; more and different ones under tree canopy. */
public class GroundCoverFeature extends Feature<NoneFeatureConfiguration> {
    public GroundCoverFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    private static boolean shaded(WorldGenLevel level, int x, int y, int z) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int k = 1; k <= 18; k++) {
            BlockState s = level.getBlockState(m.set(x, y + k, z));
            if (s.is(BlockTags.LEAVES)) return true;
            if (!s.isAir() && !s.is(BlockTags.LOGS)) return false;
        }
        return false;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource rand = ctx.random();
        BlockPos o = ctx.origin();
        Profiles.P profile = BiomeProfiles.of(level.getBiome(o));
        if (profile == null || profile.cover.isEmpty()) return false;

        boolean any = false;
        for (int i = 0; i < 26; i++) {
            int x = o.getX() + rand.nextInt(15) - 7;
            int z = o.getZ() + rand.nextInt(15) - 7;
            int h = FeatureUtil.surface(level, x, z);
            boolean shade = shaded(level, x, h, z);
            if (rand.nextDouble() >= (shade ? profile.coverShade : profile.coverOpen)) continue;

            int total = 0;
            for (Profiles.Cover c : profile.cover) total += shade ? c.shade() : c.open();
            if (total <= 0) continue;
            int v = rand.nextInt(total);
            String id = null;
            for (Profiles.Cover c : profile.cover) {
                v -= shade ? c.shade() : c.open();
                if (v < 0) { id = c.block(); break; }
            }
            if (id == null) continue;
            if (FeatureUtil.placeCover(level, x, z, FeatureUtil.block(id).defaultBlockState())) any = true;
        }
        return any;
    }
}
