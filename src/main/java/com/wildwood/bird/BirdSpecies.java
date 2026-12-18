package com.wildwood.bird;

import java.util.Locale;

/**
 * The bird species. The numbers (model dimensions, texture layout) are generated from
 * tools/gen_assets.py so the models and the generated textures always match.
 */
public enum BirdSpecies {
    ROBIN("robin", 0.37F, 0.58F, new int[]{4, 4, 7, 4, 1, 1, 2, 3, 5, 5, 4, 3, 0, 0}, new int[]{0, 0, 38, 0, 34, 11, 0, 11, 16, 11, 22, 0, 0, 0, 40, 11}, Site.TREE, 3, 6000, true, true, false, 0x705A44, 0xE8702C),
    JAY("jay", 0.43F, 0.71F, new int[]{5, 5, 9, 5, 2, 2, 2, 3, 7, 7, 5, 3, 3, 0}, new int[]{0, 0, 28, 0, 52, 14, 0, 14, 20, 14, 48, 0, 44, 14, 60, 14}, Site.TREE, 3, 6600, false, false, false, 0x406CCC, 0xD2D8E4),
    CROW("crow", 0.49F, 0.83F, new int[]{6, 6, 11, 5, 2, 2, 4, 4, 8, 9, 6, 4, 0, 0}, new int[]{0, 0, 34, 0, 30, 27, 16, 17, 0, 27, 0, 17, 0, 0, 42, 27}, Site.TREE, 3, 7200, false, true, false, 0x22242E, 0x282A36),
    TOUCAN("toucan", 0.43F, 0.83F, new int[]{5, 6, 10, 5, 3, 4, 8, 3, 7, 7, 5, 4, 0, 0}, new int[]{0, 0, 0, 16, 30, 0, 36, 16, 0, 26, 20, 16, 0, 0, 24, 26}, Site.TREE, 2, 7800, false, false, false, 0x181820, 0xFCE878),
    SEAGULL("seagull", 0.49F, 0.89F, new int[]{6, 6, 12, 5, 2, 2, 3, 4, 6, 13, 5, 5, 0, 0}, new int[]{0, 0, 36, 0, 36, 28, 16, 18, 0, 28, 0, 18, 0, 0, 46, 28}, Site.SHORE, 3, 7200, false, true, false, 0x9CA6B2, 0xF8F8FA),
    HAWK("hawk", 0.56F, 1.08F, new int[]{7, 7, 13, 6, 2, 3, 3, 5, 11, 16, 8, 6, 0, 1}, new int[]{0, 0, 40, 0, 48, 32, 0, 20, 0, 32, 32, 20, 0, 0, 58, 32}, Site.LEDGE, 2, 9000, false, false, true, 0x70543A, 0xDEC8A6),
    CARDINAL("cardinal", 0.37F, 0.64F, new int[]{4, 5, 8, 4, 2, 2, 2, 3, 6, 5, 4, 3, 3, 0}, new int[]{0, 0, 40, 0, 44, 13, 0, 13, 26, 13, 24, 0, 18, 13, 52, 13}, Site.TREE, 3, 6000, true, false, false, 0xC42228, 0xD63434),
    HOOPOE("hoopoe", 0.43F, 0.71F, new int[]{5, 5, 9, 4, 1, 1, 5, 4, 7, 7, 5, 4, 4, 0}, new int[]{0, 0, 44, 0, 30, 14, 0, 14, 0, 22, 28, 0, 22, 14, 24, 22}, Site.GROUND, 3, 6600, true, true, false, 0xD69664, 0xE2A878);

    /** Where this bird likes to build its nest. */
    public enum Site { TREE, SHORE, GROUND, LEDGE }

    public final String id;
    public final float hitW;
    public final float hitH;
    /** body w,h,l; head; beak w,h,l; tail w,l; wing length,chord; leg; crest; hook */
    public final int[] dims;
    /** texture offsets: body, head, beak, tail, wing, leg, crest, eye (u,v each) */
    public final int[] uv;
    public final Site site;
    public final int clutch;
    public final int incubate;
    public final boolean shy;
    public final boolean peck;
    public final boolean hunter;
    public final int eggBg;
    public final int eggFg;

    BirdSpecies(String id, float hitW, float hitH, int[] dims, int[] uv, Site site, int clutch, int incubate,
                boolean shy, boolean peck, boolean hunter, int eggBg, int eggFg) {
        this.id = id;
        this.hitW = hitW;
        this.hitH = hitH;
        this.dims = dims;
        this.uv = uv;
        this.site = site;
        this.clutch = clutch;
        this.incubate = incubate;
        this.shy = shy;
        this.peck = peck;
        this.hunter = hunter;
        this.eggBg = eggBg;
        this.eggFg = eggFg;
    }

    public static BirdSpecies byId(String id) {
        String key = id.toLowerCase(Locale.ROOT);
        for (BirdSpecies s : values()) {
            if (s.id.equals(key)) return s;
        }
        return null;
    }
}
