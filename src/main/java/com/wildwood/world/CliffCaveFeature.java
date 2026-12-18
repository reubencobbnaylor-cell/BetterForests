package com.wildwood.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.common.Tags;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Looks for sheer cliff faces. Where it finds one it carves a cave mouth into the rock and a winding,
 * descending tunnel that opens into a large cavern, then (usually) a second, deeper cavern.
 * Flat ground is never carved, so there are no holes or cracks in the ground.
 */
public class CliffCaveFeature extends Feature<NoneFeatureConfiguration> {
    private static final int[] DX = {1, -1, 0, 0};
    private static final int[] DZ = {0, 0, 1, -1};

    public CliffCaveFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    private record Box(int minX, int maxX, int minZ, int maxZ) {
        boolean contains(int x, int z) { return x >= minX && x <= maxX && z >= minZ && z <= maxZ; }
        double room(double x, double z) {
            return Math.min(Math.min(x - minX, maxX - x), Math.min(z - minZ, maxZ - z));
        }
    }

    private static boolean canCarve(BlockState s) {
        return (s.is(BlockTags.OVERWORLD_CARVER_REPLACEABLES) || s.is(Tags.Blocks.ORES)) && s.getFluidState().isEmpty();
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource rand = ctx.random();
        BlockPos o = ctx.origin();
        if (!FeatureUtil.vanilla(level.getBiome(o))) return false;
        int minX = (o.getX() >> 4) << 4;
        int minZ = (o.getZ() >> 4) << 4;
        Box box = new Box(minX - 13, minX + 28, minZ - 13, minZ + 28);
        Map<Long, Integer> heights = new HashMap<>();

        for (int attempt = 0; attempt < 18; attempt++) {
            int x0 = minX + rand.nextInt(16);
            int z0 = minZ + rand.nextInt(16);
            int d = rand.nextInt(4);
            int prev = surf(level, heights, x0, z0);
            for (int i = 1; i <= 8; i++) {
                int x = x0 + DX[d] * i, z = z0 + DZ[d] * i;
                int h = surf(level, heights, x, z);
                if (prev - h >= 6) {
                    // column i-1 is the top of the cliff, column i is the lower ground in front of it
                    if (tryCave(level, rand, box, heights, x - DX[d], z - DZ[d], DX[d], DZ[d], h, prev)) return true;
                    break;
                }
                prev = h;
            }
        }
        return false;
    }

    private static int surf(WorldGenLevel level, Map<Long, Integer> cache, int x, int z) {
        long key = ((long) x << 32) ^ (z & 0xFFFFFFFFL);
        Integer v = cache.get(key);
        if (v == null) {
            v = FeatureUtil.surface(level, x, z);
            cache.put(key, v);
        }
        return v;
    }

    private boolean tryCave(WorldGenLevel level, RandomSource rand, Box box, Map<Long, Integer> heights,
                            int fx, int fz, int dx, int dz, int footH, int topH) {
        int room = Math.min(4, topH - 5 - footH);
        if (room < 1) return false;
        int ey = footH + 1 + rand.nextInt(room);
        int minY = level.getMinBuildHeight();
        if (ey < minY + 24) return false;

        BlockPos face = new BlockPos(fx, ey, fz);
        if (!canCarve(level.getBlockState(face))) return false;
        if (!level.getBlockState(face.offset(dx, 0, dz)).isAir()) return false;

        Carver c = new Carver(level, box, heights, minY + 8);
        double x = fx + 0.5, y = ey + 1.2, z = fz + 0.5;
        double yaw = Math.atan2(-dz, -dx);       // into the rock

        c.ellipsoid(x, y, z, 2.9, 2.3, 2.9, 0.6, false);

        for (int stage = 0; stage < 3; stage++) {
            double R = (stage == 0 ? 6.5 : 5.5) + rand.nextDouble() * 2.5;
            int margin = (int) Math.ceil(R * 1.15) + 1;
            int steps = (stage == 0 ? 16 : 11) + rand.nextInt(7);
            double r0 = 1.9 + rand.nextDouble() * 0.5;
            double phase = rand.nextDouble() * 6.28;
            for (int s = 0; s < steps; s++) {
                double rr = r0 + 0.45 * Math.sin(s * 0.55 + phase);
                c.ellipsoid(x, y, z, rr * 1.15, rr, rr * 1.15, 0.75, false);
                yaw += (rand.nextDouble() - 0.5) * 0.45;
                double nx = x + Math.cos(yaw), nz = z + Math.sin(yaw);
                if (box.room(nx, nz) < margin) break;
                x = nx;
                z = nz;
                double slope = (stage == 0 && s < 3) ? 0.0 : (stage == 0 ? -0.3 : -0.5);
                y += slope + (rand.nextDouble() - 0.5) * 0.18;
                if (y < minY + 14) break;
            }
            double avail = box.room(x, z) - 2.0;
            double cr = Math.min(R, avail / 1.15);
            if (cr < 3.5) break;
            double ry = cr * 0.55;
            int sh = c.surf(Mth.floor(x), Mth.floor(z));
            double cy = Math.min(y - 0.5, sh - 6.0 - ry);
            double floorMin = minY + 10 + ry;
            if (cy < floorMin) cy = floorMin;
            c.ellipsoid(x, cy, z, cr, ry, cr, 0.5, true);
            int lumps = 4 + rand.nextInt(3);
            for (int l = 0; l < lumps; l++) {
                double a = rand.nextDouble() * Math.PI * 2;
                double dd = cr * (0.25 + 0.3 * rand.nextDouble());
                double lr = cr * (0.4 + 0.25 * rand.nextDouble());
                c.ellipsoid(x + Math.cos(a) * dd, cy + (rand.nextDouble() - 0.5) * ry * 0.6, z + Math.sin(a) * dd,
                        lr, lr * 0.65, lr, 0.5, true);
            }
            decorate(level, rand, c.cells);
            c.cells.clear();
            y = cy - ry * 0.35;
            yaw += (rand.nextDouble() - 0.5) * 2.0;
            if (rand.nextDouble() < 0.25) break;
        }
        return true;
    }

    private void decorate(WorldGenLevel level, RandomSource rand, List<BlockPos> cells) {
        BlockState moss = Blocks.MOSS_BLOCK.defaultBlockState();
        BlockState up = Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.UP);
        BlockState down = Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN);
        for (BlockPos p : cells) {
            if (!level.getBlockState(p).isAir()) continue;
            BlockState below = level.getBlockState(p.below());
            BlockState above = level.getBlockState(p.above());
            boolean floor = below.is(BlockTags.BASE_STONE_OVERWORLD) || below.is(BlockTags.DIRT);
            boolean ceil = above.is(BlockTags.BASE_STONE_OVERWORLD) || above.is(BlockTags.DIRT);
            float r = rand.nextFloat();
            if (floor) {
                if (r < 0.06f) {
                    level.setBlock(p.below(), moss, 2);
                    if (rand.nextBoolean()) level.setBlock(p, Blocks.MOSS_CARPET.defaultBlockState(), 2);
                } else if (r < 0.095f) {
                    level.setBlock(p, up, 2);
                }
            } else if (ceil && r < 0.06f) {
                level.setBlock(p, down, 2);
            }
        }
    }

    private static final class Carver {
        private final WorldGenLevel level;
        private final Box box;
        private final Map<Long, Integer> heights;
        private final int minY;
        private final BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        private final BlockPos.MutableBlockPos n = new BlockPos.MutableBlockPos();
        final List<BlockPos> cells = new ArrayList<>();

        Carver(WorldGenLevel level, Box box, Map<Long, Integer> heights, int minY) {
            this.level = level;
            this.box = box;
            this.heights = heights;
            this.minY = minY;
        }

        int surf(int x, int z) {
            return CliffCaveFeature.surf(level, heights, x, z);
        }

        private static double jitter(int x, int y, int z) {
            int h = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791);
            return ((h >>> 3) & 255) / 255.0 - 0.5;
        }

        private boolean touchesFluid(int x, int y, int z) {
            n.set(x + 1, y, z); if (!level.getFluidState(n).isEmpty()) return true;
            n.set(x - 1, y, z); if (!level.getFluidState(n).isEmpty()) return true;
            n.set(x, y + 1, z); if (!level.getFluidState(n).isEmpty()) return true;
            n.set(x, y - 1, z); if (!level.getFluidState(n).isEmpty()) return true;
            n.set(x, y, z + 1); if (!level.getFluidState(n).isEmpty()) return true;
            n.set(x, y, z - 1); return !level.getFluidState(n).isEmpty();
        }

        /** Carves an ellipsoid; the lower half is squashed by floorScale so caverns get flat-ish floors. */
        void ellipsoid(double cx, double cy, double cz, double rx, double ry, double rz, double floorScale, boolean record) {
            int x0 = Mth.floor(cx - rx), x1 = Mth.ceil(cx + rx);
            int y0 = Mth.floor(cy - ry), y1 = Mth.ceil(cy + ry);
            int z0 = Mth.floor(cz - rz), z1 = Mth.ceil(cz + rz);
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    if (!box.contains(x, z)) continue;
                    int top = surf(x, z) - 3;       // always keep a roof so the ground is never breached
                    for (int y = y0; y <= y1; y++) {
                        if (y < minY || y > top) continue;
                        double dx = (x + 0.5 - cx) / rx;
                        double dz = (z + 0.5 - cz) / rz;
                        double dy = y + 0.5 - cy;
                        dy = dy < 0 ? dy / (ry * floorScale) : dy / ry;
                        double d = dx * dx + dy * dy + dz * dz + jitter(x, y, z) * 0.25;
                        if (d >= 1.0) continue;
                        m.set(x, y, z);
                        if (!canCarve(level.getBlockState(m))) continue;
                        if (touchesFluid(x, y, z)) continue;
                        level.setBlock(m, Blocks.CAVE_AIR.defaultBlockState(), 2);
                        if (record) cells.add(m.immutable());
                    }
                }
            }
        }
    }
}
