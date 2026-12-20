package com.wildwood.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Fallen logs and old stumps lying around the forest, with moss and toadstools growing on and around them. */
public class FallenLogFeature extends Feature<NoneFeatureConfiguration> {
    public FallenLogFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource rand = ctx.random();
        BlockPos o = ctx.origin();
        Profiles.P profile = BiomeProfiles.of(level.getBiome(o));
        if (profile == null || profile.trees.isEmpty() || profile.density < 0.15D) return false;

        SpeciesDef sp = null;
        for (int i = 0; i < 6 && sp == null; i++) {
            SpeciesDef c = SpeciesDef.ALL.get(profile.trees.get(rand.nextInt(profile.trees.size())).species());
            if (c != null && c.shape != SpeciesDef.Shape.SNAG && c.hMax < 30) sp = c;
        }
        if (sp == null) return false;
        Block log = FeatureUtil.block(sp.log);

        int x0 = o.getX() + rand.nextInt(9) - 4;
        int z0 = o.getZ() + rand.nextInt(9) - 4;
        int h0 = FeatureUtil.surface(level, x0, z0);
        if (!level.getBlockState(new BlockPos(x0, h0 - 1, z0)).is(BlockTags.DIRT)) return false;
        if (!level.getFluidState(new BlockPos(x0, h0, z0)).isEmpty()) return false;
        BlockState toad = FeatureUtil.block("wildwood:toadstool").defaultBlockState();
        BlockState sprout = FeatureUtil.block("wildwood:moss_sprout").defaultBlockState();

        if (rand.nextFloat() < 0.35F) {
            // an old stump, one or two blocks tall
            int tall = 1 + rand.nextInt(2);
            for (int y = 0; y < tall; y++) {
                BlockPos p = new BlockPos(x0, h0 + y, z0);
                if (!FeatureUtil.airLike(level.getBlockState(p))) return y > 0;
                level.setBlock(p, log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y), 2);
            }
            for (int k = 0; k < 5; k++) {
                FeatureUtil.placeCover(level, x0 + rand.nextInt(5) - 2, z0 + rand.nextInt(5) - 2, rand.nextBoolean() ? toad : sprout);
            }
            return true;
        }

        boolean alongX = rand.nextBoolean();
        Direction.Axis axis = alongX ? Direction.Axis.X : Direction.Axis.Z;
        int len = 3 + rand.nextInt(4);
        int placed = 0;
        for (int i = 0; i < len; i++) {
            int x = x0 + (alongX ? i : 0), z = z0 + (alongX ? 0 : i);
            int h = FeatureUtil.surface(level, x, z);
            if (Math.abs(h - h0) > 1 || !level.getBlockState(new BlockPos(x, h - 1, z)).is(BlockTags.DIRT)
                    || !level.getFluidState(new BlockPos(x, h, z)).isEmpty()) break;
            BlockPos p = new BlockPos(x, h, z);
            if (!FeatureUtil.airLike(level.getBlockState(p))) break;
            level.setBlock(p, log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis), 2);
            placed++;
            BlockPos above = p.above();
            if (level.getBlockState(above).isAir() && rand.nextFloat() < 0.3F) {
                level.setBlock(above, Blocks.MOSS_CARPET.defaultBlockState(), 2);
            }
            int sx = x + (alongX ? 0 : (rand.nextBoolean() ? 1 : -1));
            int sz = z + (alongX ? (rand.nextBoolean() ? 1 : -1) : 0);
            if (rand.nextFloat() < 0.3F) {
                FeatureUtil.placeCover(level, sx, sz, rand.nextFloat() < 0.5F ? toad : sprout);
            }
        }
        return placed >= 2;
    }
}
