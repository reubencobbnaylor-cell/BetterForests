package com.wildwood.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraftforge.common.world.BiomeGenerationSettingsBuilder;
import net.minecraftforge.common.world.BiomeModifier;
import net.minecraftforge.common.world.ModifiableBiomeInfo;

/**
 * Removes the vanilla trees and every vanilla cave/canyon carver from Overworld biomes,
 * so Wildwood's trees and cliff caves replace them (no more holes and cracks in the ground).
 */
public final class ClearVanillaModifier implements BiomeModifier {
    public static final ClearVanillaModifier INSTANCE = new ClearVanillaModifier();
    public static final Codec<ClearVanillaModifier> CODEC = Codec.unit(INSTANCE);

    private ClearVanillaModifier() {}

    @Override
    public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
        if (phase != Phase.REMOVE) return;
        if (biome.is(BiomeTags.IS_NETHER) || biome.is(BiomeTags.IS_END)) return;
        if (!biome.unwrapKey().map(k -> "minecraft".equals(k.location().getNamespace())).orElse(false)) return;   // leave other mods' biomes alone
        BiomeGenerationSettingsBuilder gen = builder.getGenerationSettings();
        gen.getFeatures(GenerationStep.Decoration.VEGETAL_DECORATION).removeIf(ClearVanillaModifier::isVanillaTree);
        gen.getCarvers(GenerationStep.Carving.AIR).clear();
        gen.getCarvers(GenerationStep.Carving.LIQUID).clear();
    }

    private static boolean isVanillaTree(Holder<PlacedFeature> holder) {
        return holder.unwrapKey().map(key -> {
            ResourceLocation id = key.location();
            if (!"minecraft".equals(id.getNamespace())) return false;
            String p = id.getPath();
            if (p.contains("mangrove")) return false;
            return p.startsWith("trees_") || p.equals("birch_tall") || p.equals("dark_forest_vegetation");
        }).orElse(false);
    }

    @Override
    public Codec<? extends BiomeModifier> codec() {
        return CODEC;
    }
}
