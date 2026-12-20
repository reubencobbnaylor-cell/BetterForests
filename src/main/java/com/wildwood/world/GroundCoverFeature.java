package com.wildwood.world;

import com.mojang.serialization.Codec;
import com.wildwood.block.LeafLitterBlock;
import com.wildwood.block.WildPlantBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.Random;

/**
 * Forest floor. Instead of sprinkling everything evenly, the world is divided into 8x8 patches: a third of the
 * patches stay bare, the rest favour one or two plant types, and plants avoid crowding each other.
 */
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

    private static long patchHash(long seed, int px, int pz) {
        long h = seed ^ (px * 341873128712L) ^ (pz * 132897987541L);
        h ^= h >>> 31;
        h *= 0x9E3779B97F4A7C15L;
        h ^= h >>> 29;
        return h;
    }

    private static int weightedIndex(Profiles.P profile, boolean shade, double r) {
        int total = 0;
        for (Profiles.Cover c : profile.cover) total += shade ? c.shade() : c.open();
        if (total <= 0) return -1;
        int v = (int) (r * total);
        for (int i = 0; i < profile.cover.size(); i++) {
            Profiles.Cover c = profile.cover.get(i);
            v -= shade ? c.shade() : c.open();
            if (v < 0) return i;
        }
        return -1;
    }

    private static boolean isCover(BlockState s) {
        return s.getBlock() instanceof LeafLitterBlock || s.getBlock() instanceof WildPlantBlock
                || s.is(Blocks.SWEET_BERRY_BUSH);
    }

    private static BlockState stateFor(String id, RandomSource rand) {
        Block b = FeatureUtil.block(id);
        BlockState st = b.defaultBlockState();
        if (b == Blocks.SWEET_BERRY_BUSH) {
            st = st.setValue(SweetBerryBushBlock.AGE, 2 + rand.nextInt(2));
        }
        return st;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource rand = ctx.random();
        BlockPos o = ctx.origin();
        Profiles.P profile = BiomeProfiles.of(level.getBiome(o));
        if (profile == null || profile.cover.isEmpty()) return false;
        long seed = level.getSeed();

        boolean any = false;
        for (int i = 0; i < 14; i++) {
            int x = o.getX() + rand.nextInt(15) - 7;
            int z = o.getZ() + rand.nextInt(15) - 7;
            long ph = patchHash(seed, x >> 3, z >> 3);
            double density = (ph & 255) / 255.0D;
            if (density < 0.3D) continue;                               // bare patch
            int h = FeatureUtil.surface(level, x, z);
            boolean shade = shaded(level, x, h, z);
            double chance = (shade ? profile.coverShade : profile.coverOpen) * (0.6D + density);
            if (rand.nextDouble() >= chance) continue;

            Random pr = new Random(ph);
            int idx;
            if (rand.nextFloat() < 0.8F) {                              // the patch's favourites
                idx = weightedIndex(profile, shade, pr.nextDouble());
                if (rand.nextBoolean()) idx = weightedIndex(profile, shade, pr.nextDouble());
            } else {
                idx = weightedIndex(profile, shade, rand.nextDouble());
            }
            if (idx < 0) continue;

            int crowd = 0;
            int[][] nb = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] d : nb) {
                int nh = FeatureUtil.surface(level, x + d[0], z + d[1]);
                if (isCover(level.getBlockState(new BlockPos(x + d[0], nh, z + d[1])))) crowd++;
            }
            if (crowd >= 2) continue;

            if (FeatureUtil.placeCover(level, x, z, stateFor(profile.cover.get(idx).block(), rand))) any = true;
        }

        // the occasional fairy ring of toadstools
        boolean hasToadstool = false;
        for (Profiles.Cover c : profile.cover) {
            if (c.block().equals("wildwood:toadstool")) hasToadstool = true;
        }
        if (hasToadstool && rand.nextInt(120) == 0) {
            int cx = o.getX() + rand.nextInt(9) - 4;
            int cz = o.getZ() + rand.nextInt(9) - 4;
            BlockState toad = FeatureUtil.block("wildwood:toadstool").defaultBlockState();
            for (int k = 0; k < 8; k++) {
                double a = k * Math.PI / 4.0D;
                if (FeatureUtil.placeCover(level, cx + (int) Math.round(Math.cos(a) * 2.0D),
                        cz + (int) Math.round(Math.sin(a) * 2.0D), toad)) any = true;
            }
        }
        return any;
    }
}
