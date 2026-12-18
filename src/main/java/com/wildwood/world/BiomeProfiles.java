package com.wildwood.world;

import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

final class BiomeProfiles {
    private BiomeProfiles() {}

    private static Profiles.P get(String key) {
        return Profiles.MAP.get(key);
    }

    /** Returns the profile for a biome, or null if this biome gets no trees / cover. */
    static Profiles.P of(Holder<Biome> b) {
        if (!FeatureUtil.vanilla(b)) return null;
        if (b.is(Biomes.DARK_FOREST)) return get("dark_forest");
        if (b.is(Biomes.BIRCH_FOREST) || b.is(Biomes.OLD_GROWTH_BIRCH_FOREST)) return get("birch");
        if (b.is(Biomes.FLOWER_FOREST)) return get("flower_forest");
        if (b.is(Biomes.FOREST)) return get("forest");
        if (b.is(Biomes.WINDSWEPT_FOREST)) return get("windswept_forest");
        if (b.is(Biomes.WINDSWEPT_HILLS) || b.is(Biomes.WINDSWEPT_GRAVELLY_HILLS)) return get("hills");
        if (b.is(Biomes.OLD_GROWTH_PINE_TAIGA) || b.is(Biomes.OLD_GROWTH_SPRUCE_TAIGA)) return get("old_taiga");
        if (b.is(Biomes.TAIGA) || b.is(Biomes.SNOWY_TAIGA)) return get("taiga");
        if (b.is(Biomes.GROVE)) return get("grove");
        if (b.is(Biomes.SPARSE_JUNGLE)) return get("sparse_jungle");
        if (b.is(Biomes.JUNGLE) || b.is(Biomes.BAMBOO_JUNGLE)) return get("jungle");
        if (b.is(BiomeTags.IS_SAVANNA)) return get("savanna");
        if (b.is(Biomes.SWAMP)) return get("swamp");
        if (b.is(Biomes.CHERRY_GROVE)) return get("cherry");
        if (b.is(Biomes.MEADOW)) return get("meadow");
        if (b.is(Biomes.PLAINS) || b.is(Biomes.SUNFLOWER_PLAINS)) return get("plains");
        if (b.is(Biomes.SNOWY_PLAINS)) return get("snowy_plains");
        if (b.is(Biomes.WOODED_BADLANDS)) return get("badlands");
        return null;
    }
}
