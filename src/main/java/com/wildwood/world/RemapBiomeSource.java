package com.wildwood.world;

import com.google.common.base.Supplier;
import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Wraps another biome source (the normal vanilla overworld one, including anything other mods have injected into it)
 * and swaps a few vanilla biomes: see {@link BiomeRemap}. Biomes from other mods pass through unchanged.
 */
public class RemapBiomeSource extends BiomeSource {
    public static final Codec<RemapBiomeSource> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            BiomeSource.CODEC.fieldOf("source").forGetter(s -> s.delegate)
    ).apply(inst, RemapBiomeSource::new));

    private final BiomeSource delegate;
    private final Supplier<Map<String, Holder<Biome>>> byId;

    public RemapBiomeSource(BiomeSource delegate) {
        this.delegate = delegate;
        this.byId = Suppliers.memoize(() -> {
            Map<String, Holder<Biome>> map = new HashMap<>();
            for (Holder<Biome> h : delegate.possibleBiomes()) {
                h.unwrapKey().ifPresent(k -> map.put(k.location().toString(), h));
            }
            return map;
        });
    }

    private static String id(Holder<Biome> h) {
        return h.unwrapKey().map(k -> k.location().toString()).orElse("");
    }

    @Override
    protected Codec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return this.delegate.possibleBiomes().stream().filter(h -> !BiomeRemap.removed(id(h)));
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        Holder<Biome> original = this.delegate.getNoiseBiome(x, y, z, sampler);
        String from = id(original);
        String to = BiomeRemap.remap(from, x, z);
        if (to.equals(from)) {
            return original;
        }
        Holder<Biome> replacement = this.byId.get().get(to);
        return replacement != null ? replacement : original;
    }
}
