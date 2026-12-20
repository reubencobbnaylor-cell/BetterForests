package com.wildwood.world;

import com.mojang.serialization.Codec;
import com.wildwood.Wildwood;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.common.world.BiomeModifier;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(ForgeRegistries.FEATURES, Wildwood.MODID);
    public static final DeferredRegister<Codec<? extends BiomeModifier>> MODIFIERS =
            DeferredRegister.create(ForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, Wildwood.MODID);

    public static final DeferredRegister<Codec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, Wildwood.MODID);
    public static final RegistryObject<Codec<RemapBiomeSource>> REMAPPED =
            BIOME_SOURCES.register("remapped", () -> RemapBiomeSource.CODEC);

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> TREES =
            FEATURES.register("trees", () -> new WildTreeFeature(NoneFeatureConfiguration.CODEC));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> GROUND_COVER =
            FEATURES.register("ground_cover", () -> new GroundCoverFeature(NoneFeatureConfiguration.CODEC));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> CLIFF_CAVE =
            FEATURES.register("cliff_cave", () -> new CliffCaveFeature(NoneFeatureConfiguration.CODEC));

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> FALLEN_LOG =
            FEATURES.register("fallen_log", () -> new FallenLogFeature(NoneFeatureConfiguration.CODEC));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> DESIRE_PATH =
            FEATURES.register("desire_path", () -> new DesirePathFeature(NoneFeatureConfiguration.CODEC));

    public static final RegistryObject<Codec<ClearVanillaModifier>> CLEAR_VANILLA =
            MODIFIERS.register("clear_vanilla", () -> ClearVanillaModifier.CODEC);

    private ModFeatures() {}
}
