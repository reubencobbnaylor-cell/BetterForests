package com.wildwood;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

/** config/wildwood-common.toml */
public final class WildwoodConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> EXCLUDED_BIOMES;
    public static final ForgeConfigSpec.BooleanValue MOLES_EAT_CROPS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        EXCLUDED_BIOMES = b.comment(
                "Biomes Wildwood must leave completely alone (no trees, plants, caves, paths, birds or critters).",
                "Entries are biome ids like \"mymod:haunted_woods\" or a whole mod namespace like \"mymod\".",
                "Biomes from other mods are already skipped automatically; use this for a vanilla-named biome",
                "that another mod or datapack has replaced. You can also add biomes to the tag #wildwood:excluded.")
                .defineListAllowEmpty("excludedBiomes", List.of(), o -> o instanceof String);
        MOLES_EAT_CROPS = b.comment("Moles dig under farmland and eat fully grown crops.")
                .define("molesEatCrops", true);
        SPEC = b.build();
    }

    private WildwoodConfig() {}
}
