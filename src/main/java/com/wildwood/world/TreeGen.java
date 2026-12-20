package com.wildwood.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import com.wildwood.block.BranchBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Turns a {@link TreeShape} into blocks in the world, then adds vines and ground litter. */
final class TreeGen {
    private TreeGen() {}

    private static Direction.Axis axis(int a) {
        return a == TreeShape.AX_X ? Direction.Axis.X : a == TreeShape.AX_Z ? Direction.Axis.Z : Direction.Axis.Y;
    }

    static boolean generate(WorldGenLevel level, RandomSource rand, BlockPos origin, SpeciesDef sp) {
        // --- the ground must be reasonably flat and dry
        int R = (int) Math.ceil(sp.r + sp.flare) + 1;
        int tol = (sp.thick || sp.r >= 1.0) ? 1 : 2;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -R; dx <= R; dx++) {
            for (int dz = -R; dz <= R; dz++) {
                int x = origin.getX() + dx, z = origin.getZ() + dz;
                int h = FeatureUtil.surface(level, x, z);
                if (Math.abs(h - origin.getY()) > tol) return false;
                if (!level.getFluidState(m.set(x, h, z)).isEmpty()) return false;
                if (!level.getFluidState(m.set(x, h - 1, z)).isEmpty()) return false;
            }
        }
        // --- no other trunk right next to us
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int y = 1; y <= 3; y++) {
                    if (level.getBlockState(m.set(origin.getX() + dx, origin.getY() + y, origin.getZ() + dz)).is(BlockTags.LOGS)) return false;
                }
            }
        }
        // --- height, shortened if something solid is in the way of the trunk
        int height = TreeShape.rollHeight(sp, rand::nextDouble);
        int lo = sp.thick ? 0 : (sp.r >= 1.0 ? -1 : 0);
        int hi = sp.thick ? 1 : (sp.r >= 1.0 ? 1 : 0);
        for (int y = 1; y <= height; y++) {
            boolean blocked = false;
            for (int dx = lo; dx <= hi && !blocked; dx++) {
                for (int dz = lo; dz <= hi && !blocked; dz++) {
                    BlockState s = level.getBlockState(m.set(origin.getX() + dx, origin.getY() + y, origin.getZ() + dz));
                    if (!FeatureUtil.airLike(s) || !s.getFluidState().isEmpty()) blocked = true;
                }
            }
            if (blocked) { height = y - 1; break; }
        }
        if (height < Math.max(4, (int) (sp.hMin * 0.6))) return false;

        TreeShape shape = new TreeShape(sp, rand::nextDouble, height);
        shape.build();

        Block logBlock = FeatureUtil.block(sp.log);
        Block leafBlock = sp.leaves == null ? null : FeatureUtil.block(sp.leaves);
        String wood = sp.log.substring(sp.log.indexOf(':') + 1, sp.log.length() - 4);   // minecraft:oak_log -> oak
        Block branchBlock = FeatureUtil.block("wildwood:branch_" + wood);

        // --- logs
        Set<Long> placedLogs = new HashSet<>();
        java.util.List<BlockPos> branchCells = new java.util.ArrayList<>();
        for (Map.Entry<Long, Integer> e : shape.logs.entrySet()) {
            long k = e.getKey();
            int uy = TreeShape.uy(k);
            m.set(origin.getX() + TreeShape.ux(k), origin.getY() + uy, origin.getZ() + TreeShape.uz(k));
            BlockState ex = level.getBlockState(m);
            if (ex.is(BlockTags.LOGS)) continue;
            boolean ok = (FeatureUtil.airLike(ex) && ex.getFluidState().isEmpty()) || (uy <= 0 && FeatureUtil.groundLike(ex));
            if (!ok) continue;
            if (e.getValue() == TreeShape.AX_BRANCH) {
                level.setBlock(m, branchBlock.defaultBlockState(), 2);
                branchCells.add(m.immutable());
            } else {
                level.setBlock(m, logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis(e.getValue())), 2);
            }
            placedLogs.add(k);
        }
        // thin branches now know which neighbours (logs / other branches) they connect to
        for (BlockPos bp : branchCells) {
            BlockState cur = level.getBlockState(bp);
            if (cur.getBlock() instanceof BranchBlock bb) {
                level.setBlock(bp, bb.connectedState(level, bp, cur), 2);
            }
        }
        if (placedLogs.isEmpty()) return true;

        // --- a squirrel's tree hollow in the trunk of bigger broadleaf and conifer trees
        if (height >= 11 && rand.nextFloat() < 0.2F) {
            Block hollow = FeatureUtil.block("wildwood:tree_hollow_" + wood);
            if (hollow != Blocks.AIR) {
                java.util.List<BlockPos> spots = new java.util.ArrayList<>();
                java.util.List<Direction> faces = new java.util.ArrayList<>();
                for (Map.Entry<Long, Integer> e : shape.logs.entrySet()) {
                    long k = e.getKey();
                    int uy = TreeShape.uy(k);
                    if (e.getValue() != TreeShape.AX_Y || uy < 2 || uy > 5 || !placedLogs.contains(k)) continue;
                    BlockPos p = origin.offset(TreeShape.ux(k), uy, TreeShape.uz(k));
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        BlockState n = level.getBlockState(p.relative(d));
                        if (n.isAir() || n.is(BlockTags.REPLACEABLE_BY_TREES)) {
                            spots.add(p);
                            faces.add(d);
                        }
                    }
                }
                if (!spots.isEmpty()) {
                    int pick = rand.nextInt(spots.size());
                    BlockPos hp = spots.get(pick);
                    level.setBlock(hp, hollow.defaultBlockState()
                            .setValue(com.wildwood.critter.TreeHollowBlock.FACING, faces.get(pick)), 2);
                    net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
                    tag.putString("id", "wildwood:tree_hollow");
                    tag.putInt("x", hp.getX());
                    tag.putInt("y", hp.getY());
                    tag.putInt("z", hp.getZ());
                    tag.putInt("Residents", 1 + rand.nextInt(2));
                    tag.putInt("Nuts", rand.nextInt(4));
                    level.getChunk(hp).setBlockEntityNbt(tag);
                }
            }
        }

        // --- leaves (with vanilla-style distances so nothing decays and nothing floats)
        Set<Long> placedLeaves = new HashSet<>();
        int leafReach = 3;
        if (leafBlock != null) {
            Set<Long> cand = new HashSet<>();
            for (long k : shape.leaves) {
                if (shape.logs.containsKey(k)) continue;
                m.set(origin.getX() + TreeShape.ux(k), origin.getY() + TreeShape.uy(k), origin.getZ() + TreeShape.uz(k));
                BlockState ex = level.getBlockState(m);
                if (ex.getFluidState().isEmpty() && FeatureUtil.airLike(ex)) cand.add(k);
            }
            Map<Long, Integer> dist = TreeShape.leafDistances(placedLogs, cand);
            for (Map.Entry<Long, Integer> e : dist.entrySet()) {
                long k = e.getKey();
                m.set(origin.getX() + TreeShape.ux(k), origin.getY() + TreeShape.uy(k), origin.getZ() + TreeShape.uz(k));
                level.setBlock(m, leafBlock.defaultBlockState()
                        .setValue(LeavesBlock.DISTANCE, e.getValue())
                        .setValue(LeavesBlock.PERSISTENT, false), 2);
                placedLeaves.add(k);
                leafReach = Math.max(leafReach, Math.max(Math.abs(TreeShape.ux(k)), Math.abs(TreeShape.uz(k))));
            }
        }

        // --- hanging vines
        if (sp.vines > 0 && !placedLeaves.isEmpty()) {
            Direction[] dirs = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
            for (long k : placedLeaves) {
                if (rand.nextDouble() >= sp.vines) continue;
                Direction d = dirs[rand.nextInt(4)];
                BlockPos leaf = new BlockPos(origin.getX() + TreeShape.ux(k), origin.getY() + TreeShape.uy(k), origin.getZ() + TreeShape.uz(k));
                BlockPos n = leaf.relative(d);
                if (!level.getBlockState(n).isAir()) continue;
                BlockState vine = Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(d.getOpposite()), true);
                int len = 1 + rand.nextInt(4);
                for (int i = 0; i < len; i++) {
                    BlockPos p = n.below(i);
                    if (!level.getBlockState(p).isAir()) break;
                    level.setBlock(p, vine, 2);
                }
            }
        }

        // --- leaf litter, twigs and podzol on the forest floor
        double lr = Math.max(2.5, Math.min(10.0, leafReach * 0.85));
        Block litter = FeatureUtil.block(sp.litter);
        Block twigs = FeatureUtil.block("wildwood:twigs");
        Block cones = FeatureUtil.block("wildwood:pinecones");
        for (int i = 0; i < sp.litterN / 2; i++) {
            double a = rand.nextDouble() * Math.PI * 2;
            double d = Math.sqrt(rand.nextDouble()) * lr;
            int x = origin.getX() + (int) Math.floor(Math.cos(a) * d);
            int z = origin.getZ() + (int) Math.floor(Math.sin(a) * d);
            double roll = rand.nextDouble();
            Block b = roll < 0.65 ? litter : (roll < 0.85 || !sp.podzol ? twigs : cones);
            FeatureUtil.placeCover(level, x, z, b.defaultBlockState());
        }
        if (sp.podzol) {
            int n = (int) (lr * lr * 0.9);
            for (int i = 0; i < n; i++) {
                double a = rand.nextDouble() * Math.PI * 2;
                double d = Math.sqrt(rand.nextDouble()) * lr * 0.75;
                int x = origin.getX() + (int) Math.floor(Math.cos(a) * d);
                int z = origin.getZ() + (int) Math.floor(Math.sin(a) * d);
                int h = FeatureUtil.surface(level, x, z);
                BlockPos below = new BlockPos(x, h - 1, z);
                BlockState bs = level.getBlockState(below);
                if ((bs.is(Blocks.GRASS_BLOCK) || bs.is(Blocks.DIRT)) && level.getFluidState(new BlockPos(x, h, z)).isEmpty()) {
                    level.setBlock(below, Blocks.PODZOL.defaultBlockState(), 2);
                }
            }
        }
        return true;
    }
}
