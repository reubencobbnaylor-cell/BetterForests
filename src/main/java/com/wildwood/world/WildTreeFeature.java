package com.wildwood.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Picks a tree type for the biome and grows it. Placed ~14 times per chunk; density is per biome. */
public class WildTreeFeature extends Feature<NoneFeatureConfiguration> {
    public WildTreeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource rand = ctx.random();
        BlockPos origin = ctx.origin();
        Profiles.P profile = BiomeProfiles.of(level.getBiome(origin));
        if (profile == null || profile.trees.isEmpty()) return false;
        if (rand.nextDouble() >= profile.density) return false;
        if (origin.getY() <= level.getMinBuildHeight() + 8 || origin.getY() > level.getMaxBuildHeight() - 70) return false;
        if (!level.getBlockState(origin.below()).is(BlockTags.DIRT)) return false;
        if (!FeatureUtil.airLike(level.getBlockState(origin))) return false;

        int total = 0;
        for (Profiles.Tree t : profile.trees) total += t.weight();
        int v = rand.nextInt(total);
        String name = profile.trees.get(0).species();
        for (Profiles.Tree t : profile.trees) {
            v -= t.weight();
            if (v < 0) { name = t.species(); break; }
        }
        SpeciesDef sp = SpeciesDef.ALL.get(name);
        if (sp == null) return false;
        return TreeGen.generate(level, rand, origin, sp);
    }
}
