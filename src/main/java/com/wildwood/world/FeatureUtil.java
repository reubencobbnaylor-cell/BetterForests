package com.wildwood.world;

import com.wildwood.block.LeafLitterBlock;
import com.wildwood.block.WildPlantBlock;
import net.minecraft.core.BlockPos;
import com.wildwood.WildwoodConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class FeatureUtil {
    private static final Map<String, Block> BLOCKS = new ConcurrentHashMap<>();

    private FeatureUtil() {}

    /** Wildwood only changes vanilla biomes; biomes added by other mods are left untouched. */
    public static boolean vanilla(Holder<Biome> biome) {
        return biome.unwrapKey().map(k -> "minecraft".equals(k.location().getNamespace())).orElse(false);
    }

    public static final TagKey<Biome> EXCLUDED = TagKey.create(Registries.BIOME, new ResourceLocation("wildwood", "excluded"));

    /** True if the biome is on the #wildwood:excluded tag or in the excludedBiomes config. */
    public static boolean excluded(Holder<Biome> biome) {
        if (biome.is(EXCLUDED)) return true;
        try {
            java.util.List<? extends String> list = WildwoodConfig.EXCLUDED_BIOMES.get();
            if (list.isEmpty()) return false;
            return biome.unwrapKey().map(k -> {
                String id = k.location().toString();
                String ns = k.location().getNamespace();
                for (String e : list) {
                    if (e.equals(id) || e.equals(ns)) return true;
                }
                return false;
            }).orElse(false);
        } catch (IllegalStateException notLoadedYet) {
            return false;
        }
    }

    /** Wildwood may touch this biome: it is a vanilla biome and not excluded. */
    public static boolean active(Holder<Biome> biome) {
        return vanilla(biome) && !excluded(biome);
    }

    static Block block(String id) {
        return BLOCKS.computeIfAbsent(id, k -> {
            Block b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(k));
            return b == null ? Blocks.AIR : b;
        });
    }

    /** Things a log or leaf may overwrite: air, plants, leaves, snow, our own ground cover. */
    static boolean airLike(BlockState s) {
        return s.isAir()
                || s.is(BlockTags.REPLACEABLE_BY_TREES)
                || s.is(Blocks.SNOW)
                || s.getBlock() instanceof LeafLitterBlock
                || s.getBlock() instanceof WildPlantBlock;
    }

    static boolean groundLike(BlockState s) {
        return s.getFluidState().isEmpty()
                && (s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(Blocks.GRAVEL)
                || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(Blocks.CLAY));
    }

    /** Terrain surface from the noise stage: y of the first free block above the ground. */
    static int surface(WorldGenLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
    }

    /** Places a ground-cover block on dirt-like ground if the spot is free and the block can survive there. */
    static boolean placeCover(WorldGenLevel level, int x, int z, BlockState state) {
        int h = surface(level, x, z);
        BlockPos pos = new BlockPos(x, h, z);
        if (!level.getBlockState(pos.below()).is(BlockTags.DIRT)) return false;
        BlockState here = level.getBlockState(pos);
        if (!(here.isAir() || here.is(Blocks.GRASS) || here.is(Blocks.FERN))) return false;
        if (!here.getFluidState().isEmpty()) return false;
        if (!level.getFluidState(pos.below()).isEmpty()) return false;
        if (!state.canSurvive(level, pos)) return false;
        level.setBlock(pos, state, 2);
        return true;
    }
}
