package com.wildwood.world;

import com.mojang.serialization.Codec;
import com.wildwood.block.LeafLitterBlock;
import com.wildwood.block.WildPlantBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Small, winding "desire paths": narrow, broken trails of worn dirt and coarse dirt that animals have
 * trampled. They wander over gentle ground, stop at water or steep slopes and end in a small worn patch.
 */
public class DesirePathFeature extends Feature<NoneFeatureConfiguration> {
    public DesirePathFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    private static boolean wear(WorldGenLevel level, RandomSource rand, int x, int y, int z, float pathChance) {
        BlockPos ground = new BlockPos(x, y - 1, z);
        BlockState g = level.getBlockState(ground);
        if (!(g.is(Blocks.GRASS_BLOCK) || g.is(Blocks.DIRT) || g.is(Blocks.PODZOL) || g.is(Blocks.COARSE_DIRT))) return false;
        BlockPos above = ground.above();
        BlockState a = level.getBlockState(above);
        boolean clear = a.isAir() || a.is(Blocks.GRASS) || a.is(Blocks.FERN)
                || a.getBlock() instanceof WildPlantBlock || a.getBlock() instanceof LeafLitterBlock;
        if (!clear) return false;
        level.setBlock(above, Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(ground, (rand.nextFloat() < pathChance ? Blocks.DIRT_PATH : Blocks.COARSE_DIRT).defaultBlockState(), 2);
        return true;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource rand = ctx.random();
        BlockPos o = ctx.origin();
        if (!FeatureUtil.vanilla(level.getBiome(o))) return false;
        int minX = (o.getX() >> 4) << 4;
        int minZ = (o.getZ() >> 4) << 4;
        int x0 = minX + 4 + rand.nextInt(8);
        int z0 = minZ + 4 + rand.nextInt(8);
        int h0 = FeatureUtil.surface(level, x0, z0);
        if (!level.getFluidState(new BlockPos(x0, h0, z0)).isEmpty()) return false;
        if (!level.getBlockState(new BlockPos(x0, h0 - 1, z0)).is(Blocks.GRASS_BLOCK)) return false;

        // small worn patch where the animals start
        int placed = 0;
        for (int dx = 0; dx <= 1; dx++) {
            for (int dz = 0; dz <= 1; dz++) {
                int h = FeatureUtil.surface(level, x0 + dx, z0 + dz);
                if (Math.abs(h - h0) <= 1 && rand.nextFloat() < 0.8F && wear(level, rand, x0 + dx, h, z0 + dz, 0.3F)) placed++;
            }
        }

        double ang = rand.nextDouble() * Math.PI * 2.0D;
        int len = 14 + rand.nextInt(22);
        double fx = x0 + 0.5D, fz = z0 + 0.5D;
        int lastH = h0;
        int endX = x0, endZ = z0, endH = h0;
        for (int i = 0; i < len; i++) {
            fx += Math.cos(ang);
            fz += Math.sin(ang);
            ang += (rand.nextDouble() - 0.5D) * 0.55D;
            int bx = Mth.floor(fx), bz = Mth.floor(fz);
            if (bx < minX - 12 || bx > minX + 27 || bz < minZ - 12 || bz > minZ + 27) break;
            int bh = FeatureUtil.surface(level, bx, bz);
            if (Math.abs(bh - lastH) > 1) break;
            if (!level.getFluidState(new BlockPos(bx, bh, bz)).isEmpty()
                    || !level.getFluidState(new BlockPos(bx, bh - 1, bz)).isEmpty()) break;
            lastH = bh;
            endX = bx; endZ = bz; endH = bh;
            if (rand.nextFloat() < 0.12F) continue;                    // worn-out gap
            if (wear(level, rand, bx, bh, bz, 0.6F)) placed++;
            if (rand.nextFloat() < 0.18F) {                             // occasionally two wide
                int sx = bx + (rand.nextBoolean() ? 1 : 0), sz = bz + (rand.nextBoolean() ? 1 : 0);
                int sh = FeatureUtil.surface(level, sx, sz);
                if (Math.abs(sh - bh) <= 1 && wear(level, rand, sx, sh, sz, 0.4F)) placed++;
            }
        }
        // a worn resting spot at the far end
        for (int dx = -1; dx <= 0; dx++) {
            for (int dz = -1; dz <= 0; dz++) {
                int h = FeatureUtil.surface(level, endX + dx, endZ + dz);
                if (Math.abs(h - endH) <= 1 && rand.nextFloat() < 0.7F) wear(level, rand, endX + dx, h, endZ + dz, 0.2F);
            }
        }
        return placed > 4;
    }
}
