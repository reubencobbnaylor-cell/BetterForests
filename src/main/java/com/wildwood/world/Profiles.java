package com.wildwood.world;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Pure data: which trees / ground cover each biome group gets. */
final class Profiles {
    record Tree(String species, int weight) {}
    record Cover(String block, int open, int shade) {}

    static final class P {
        final String key;
        double density = 0.5;      // chance that a tree attempt (14 per chunk) is used
        double coverOpen = 0.10;   // chance a ground-cover attempt succeeds in the open
        double coverShade = 0.32;   // ... and under tree canopy
        final List<Tree> trees = new ArrayList<>();
        final List<Cover> cover = new ArrayList<>();

        P(String key) { this.key = key; MAP.put(key, this); }

        P density(double d) { density = d; return this; }
        P chance(double open, double shade) { coverOpen = open; coverShade = shade; return this; }
        P t(String species, int w) { trees.add(new Tree(species, w)); return this; }
        P c(String block, int open, int shade) { cover.add(new Cover("wildwood:" + block, open, shade)); return this; }
        P v(String fullId, int open, int shade) { cover.add(new Cover(fullId, open, shade)); return this; }
    }

    static final Map<String, P> MAP = new LinkedHashMap<>();

    static {
        new P("forest").density(0.34).chance(0.10, 0.35)
                .t("oak", 22).t("oak_tall", 20).t("oak_young", 18).t("oak_ancient", 3)
                .t("birch", 10).t("birch_tall", 5).t("snag_oak", 3)
                .c("litter_oak", 2, 10).c("litter_autumn", 1, 4).c("twigs", 2, 8)
                .c("clover", 8, 2).c("bluebell", 3, 6).c("foxglove", 2, 3).c("buttercup", 4, 1)
                .c("wild_garlic", 1, 6).c("bracken", 2, 7).c("forest_fern", 3, 8).c("meadow_tuft", 6, 1)
                .c("toadstool", 0, 4).c("violet", 3, 3).c("moss_sprout", 0, 3)
                .c("acorns", 1, 7).v("minecraft:sweet_berry_bush", 1, 2);

        new P("flower_forest").density(0.30).chance(0.17, 0.30)
                .t("oak", 18).t("oak_young", 14).t("birch", 16).t("birch_tall", 6).t("cherry", 4)
                .c("litter_oak", 1, 4).c("twigs", 1, 3)
                .c("bluebell", 8, 6).c("foxglove", 6, 3).c("buttercup", 8, 2).c("lavender", 6, 1)
                .c("violet", 6, 3).c("clover", 8, 2).c("meadow_tuft", 6, 1).c("wild_garlic", 2, 4)
                .c("acorns", 0, 2);

        new P("birch").density(0.42).chance(0.10, 0.33)
                .t("birch", 40).t("birch_tall", 40).t("oak_young", 8).t("oak", 5).t("snag_oak", 2)
                .c("litter_birch", 3, 12).c("litter_autumn", 1, 4).c("twigs", 2, 6)
                .c("bluebell", 3, 5).c("wild_garlic", 2, 5).c("buttercup", 4, 1).c("violet", 3, 3)
                .c("forest_fern", 2, 6).c("clover", 6, 2).c("meadow_tuft", 5, 1)
                .v("minecraft:sweet_berry_bush", 1, 2);

        new P("dark_forest").density(0.36).chance(0.10, 0.35)
                .t("dark_oak", 60).t("oak_tall", 8).t("oak", 8).t("snag_dark", 8).t("birch", 2)
                .c("litter_dark_oak", 5, 14).c("twigs", 2, 8).c("toadstool", 1, 8)
                .c("forest_fern", 2, 8).c("bracken", 2, 8).c("moss_sprout", 1, 7)
                .c("wild_garlic", 0, 3).c("violet", 0, 2)
                .c("acorns", 1, 6);

        new P("taiga").density(0.50).chance(0.09, 0.30)
                .t("spruce", 40).t("spruce_tall", 25).t("fir", 20).t("pine", 10).t("snag_spruce", 3)
                .c("litter_spruce", 3, 12).c("pinecones", 2, 8).c("twigs", 2, 6)
                .c("forest_fern", 3, 7).c("bracken", 2, 6).c("toadstool", 0, 4)
                .c("heather", 2, 1).c("moss_sprout", 1, 6).c("clover", 3, 1)
                .v("minecraft:sweet_berry_bush", 2, 3);

        new P("old_taiga").density(0.44).chance(0.10, 0.35)
                .t("spruce_tall", 35).t("redwood", 12).t("spruce", 20).t("pine", 18).t("fir", 8).t("snag_spruce", 4)
                .c("litter_spruce", 4, 14).c("pinecones", 3, 10).c("twigs", 2, 6)
                .c("forest_fern", 4, 9).c("bracken", 3, 8).c("toadstool", 1, 6).c("moss_sprout", 2, 8)
                .v("minecraft:sweet_berry_bush", 1, 3);

        new P("grove").density(0.38).chance(0.06, 0.25)
                .t("spruce", 35).t("fir", 35).t("spruce_tall", 15)
                .c("pinecones", 2, 6).c("twigs", 2, 4).c("heather", 3, 1).c("forest_fern", 1, 4)
                .v("minecraft:sweet_berry_bush", 1, 1);

        new P("jungle").density(0.38).chance(0.11, 0.38)
                .t("jungle", 40).t("jungle_tall", 35).t("jungle_giant", 8).t("oak_young", 5)
                .c("litter_jungle", 4, 12).c("twigs", 2, 5).c("forest_fern", 4, 9).c("bracken", 2, 6)
                .c("moss_sprout", 2, 7).c("toadstool", 0, 4).c("violet", 1, 2);

        new P("sparse_jungle").density(0.24).chance(0.10, 0.30)
                .t("jungle", 50).t("oak_young", 15).t("jungle_tall", 15)
                .c("litter_jungle", 3, 8).c("forest_fern", 3, 6).c("meadow_tuft", 5, 1).c("clover", 3, 1).c("bracken", 2, 4);

        new P("savanna").density(0.07).chance(0.06, 0.20)
                .t("acacia", 85).t("baobab", 5).t("snag_oak", 10)
                .c("litter_acacia", 2, 6).c("dry_tuft", 10, 3).c("twigs", 1, 2);

        new P("swamp").density(0.30).chance(0.11, 0.30)
                .t("swamp_oak", 85).t("snag_oak", 15)
                .c("litter_oak", 2, 6).c("marsh_marigold", 5, 3).c("reed_grass", 6, 3)
                .c("toadstool", 1, 5).c("moss_sprout", 2, 5).c("forest_fern", 2, 3);

        new P("cherry").density(0.26).chance(0.10, 0.30)
                .t("cherry", 55).t("cherry_tall", 35).t("birch", 5)
                .c("litter_cherry", 3, 12).c("clover", 6, 2).c("violet", 4, 3).c("lavender", 2, 1)
                .c("meadow_tuft", 5, 1).c("buttercup", 3, 1);

        new P("plains").density(0.012).chance(0.08, 0.25)
                .t("oak_young", 55).t("oak", 30).t("oak_tall", 10).t("birch", 5)
                .c("clover", 8, 2).c("buttercup", 6, 1).c("lavender", 3, 0).c("violet", 4, 2)
                .c("meadow_tuft", 8, 1).c("bluebell", 2, 1).c("litter_oak", 0, 8);

        new P("meadow").density(0.02).chance(0.10, 0.25)
                .t("oak_young", 40).t("birch", 30).t("spruce", 30)
                .c("clover", 8, 2).c("buttercup", 6, 1).c("lavender", 5, 0).c("violet", 5, 2)
                .c("meadow_tuft", 8, 1).c("bluebell", 3, 1);

        new P("snowy_plains").density(0.015).chance(0.04, 0.20)
                .t("spruce", 50).t("fir", 50)
                .c("twigs", 1, 3).c("pinecones", 1, 3).c("dry_tuft", 2, 0);

        new P("hills").density(0.14).chance(0.07, 0.25)
                .t("spruce", 35).t("fir", 20).t("oak", 15).t("oak_young", 15).t("birch", 10).t("snag_spruce", 5)
                .c("heather", 8, 2).c("dry_tuft", 3, 0).c("twigs", 2, 3).c("pinecones", 1, 3).c("litter_spruce", 1, 4);

        new P("windswept_forest").density(0.40).chance(0.08, 0.30)
                .t("spruce", 35).t("spruce_tall", 20).t("fir", 15).t("oak", 15).t("birch", 10).t("pine", 5)
                .c("litter_spruce", 3, 10).c("pinecones", 2, 6).c("heather", 3, 1).c("forest_fern", 2, 5).c("twigs", 2, 5);

        new P("badlands").density(0.1).chance(0.05, 0.15)
                .t("oak_young", 70).t("oak", 20).t("snag_oak", 10)
                .c("dry_tuft", 8, 2).c("twigs", 2, 2);
    }

    // ------------------------------------------------------------------ altitude

    /** Fraction of the normal tree density that survives at height y (trees thin out up the mountains). */
    static double altitudeDensity(int y, int sea) {
        double h = y - (sea + 40);
        if (h <= 0) return 1.0;
        return Math.max(0.18, 1.0 - h / 60.0);
    }

    /**
     * Picks a species name for a spot at height y. Higher up, conifers take over and big broadleaf trees
     * disappear; above the alpine line only small hardy conifers remain. Returns null for "no tree here".
     */
    static String pickTree(P p, int y, int sea, java.util.function.DoubleSupplier rnd) {
        boolean high = y > sea + 40;
        boolean alpine = y > sea + 75;
        double total = 0;
        double[] w = new double[p.trees.size()];
        for (int i = 0; i < w.length; i++) {
            Tree t = p.trees.get(i);
            SpeciesDef sp = SpeciesDef.ALL.get(t.species());
            double weight = t.weight();
            boolean conifer = sp.shape == SpeciesDef.Shape.SPRUCE || sp.shape == SpeciesDef.Shape.PINE;
            boolean snag = sp.shape == SpeciesDef.Shape.SNAG;
            if (alpine) {
                weight = (conifer && sp.hMax <= 26) ? weight : 0;
            } else if (high) {
                weight = conifer ? weight * 3 : (snag ? weight : weight * 0.35);
                if (sp.hMax >= 30) weight *= 0.2;
            }
            w[i] = weight;
            total += weight;
        }
        if (total <= 0) {
            // tropical / wetland / dry profiles simply grow nothing above the tree line; the rest get hardy firs
            boolean tropical = p.key.equals("jungle") || p.key.equals("sparse_jungle") || p.key.equals("swamp")
                    || p.key.equals("savanna") || p.key.equals("badlands");
            return alpine && !tropical ? "fir" : null;
        }
        double v = rnd.getAsDouble() * total;
        for (int i = 0; i < w.length; i++) {
            v -= w[i];
            if (v < 0) return p.trees.get(i).species();
        }
        return p.trees.get(0).species();
    }

    private Profiles() {}
}
