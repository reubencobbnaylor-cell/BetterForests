package com.wildwood.world;

import java.util.LinkedHashMap;
import java.util.Map;

/** Pure-data description of one tree type (no Minecraft types, so it can be unit-tested). */
final class SpeciesDef {
    enum Shape { OAK, BIRCH, SPRUCE, PINE, DARK, JUNGLE, ACACIA, BAOBAB, SNAG }

    static final Map<String, SpeciesDef> ALL = new LinkedHashMap<>();

    final String name;
    final Shape shape;
    final String log;
    final String leaves;   // may be null (snags)
    final String litter;   // ground litter block id

    int hMin = 8, hMax = 12;
    double r = 0.5;          // trunk radius at the top of the flare
    double taper = 0.35;     // fraction the trunk thins out towards the top
    double flare = 0.6;      // extra radius at ground level
    double flareH = 2.5;     // height over which the flare fades
    double lean = 1.0;       // sideways bend of the trunk
    boolean thick = false;   // trunk centred on a block corner (2x2)
    int roots = 4, rootLen = 4;
    double rootHigh = 1.0;   // how high roots start above ground
    double crown = 1.0;      // crown size multiplier
    double branchStart = 0.45;
    double maxReach = 10;
    double crownR = 3.5;     // spruce / pine crown radius
    double crownStart = 0.2; // spruce crown start (fraction of height)
    double vines = 0.0;
    int stubs = 2;
    int litterN = 14;
    boolean podzol = false;

    private SpeciesDef(String name, Shape shape, String log, String leaves, String litter) {
        this.name = name;
        this.shape = shape;
        this.log = log;
        this.leaves = leaves;
        this.litter = litter;
        ALL.put(name, this);
    }

    private SpeciesDef h(int a, int b) { hMin = a; hMax = b; return this; }
    private SpeciesDef trunk(double r, double taper, double flare, double flareH, double lean) {
        this.r = r; this.taper = taper; this.flare = flare; this.flareH = flareH; this.lean = lean; return this;
    }
    private SpeciesDef thick() { thick = true; return this; }
    private SpeciesDef roots(int n, int len, double high) { roots = n; rootLen = len; rootHigh = high; return this; }
    private SpeciesDef crown(double c, double start, double reach) { crown = c; branchStart = start; maxReach = reach; return this; }
    private SpeciesDef cone(double R, double start) { crownR = R; crownStart = start; return this; }
    private SpeciesDef vines(double v) { vines = v; return this; }
    private SpeciesDef stubs(int s) { stubs = s; return this; }
    private SpeciesDef litter(int n) { litterN = n; return this; }
    private SpeciesDef podzol() { podzol = true; return this; }

    private static final String OAK = "minecraft:oak_log", OAKL = "minecraft:oak_leaves", LOAK = "wildwood:litter_oak";
    private static final String BIR = "minecraft:birch_log", BIRL = "minecraft:birch_leaves", LBIR = "wildwood:litter_birch";
    private static final String SPR = "minecraft:spruce_log", SPRL = "minecraft:spruce_leaves", LSPR = "wildwood:litter_spruce";
    private static final String DRK = "minecraft:dark_oak_log", DRKL = "minecraft:dark_oak_leaves", LDRK = "wildwood:litter_dark_oak";
    private static final String JUN = "minecraft:jungle_log", JUNL = "minecraft:jungle_leaves", LJUN = "wildwood:litter_jungle";
    private static final String ACA = "minecraft:acacia_log", ACAL = "minecraft:acacia_leaves", LACA = "wildwood:litter_acacia";
    private static final String CHE = "minecraft:cherry_log", CHEL = "minecraft:cherry_leaves", LCHE = "wildwood:litter_cherry";

    static {
        // ---- oak family (small, tidy flares; roots mostly buried)
        new SpeciesDef("oak_young", Shape.OAK, OAK, OAKL, LOAK).h(7, 10).trunk(0.5, 0.35, 0.25, 1.6, 1.0)
                .roots(2, 2, 0.8).crown(1.0, 0.45, 5.5).stubs(1).litter(10);
        new SpeciesDef("oak", Shape.OAK, OAK, OAKL, LOAK).h(11, 16).trunk(0.5, 0.35, 0.35, 2.0, 1.3)
                .roots(3, 3, 1.0).crown(1.0, 0.42, 6.5).stubs(2).litter(18);
        new SpeciesDef("oak_tall", Shape.OAK, OAK, OAKL, LOAK).h(17, 23).trunk(0.55, 0.35, 0.45, 2.2, 1.5)
                .roots(3, 3, 1.0).crown(1.05, 0.5, 8).stubs(3).litter(26);
        new SpeciesDef("oak_ancient", Shape.OAK, OAK, OAKL, LOAK).h(22, 30).trunk(0.8, 0.12, 0.5, 2.5, 1.8).thick()
                .roots(4, 4, 1.2).crown(1.1, 0.5, 9.5).stubs(4).litter(46);
        new SpeciesDef("swamp_oak", Shape.OAK, OAK, OAKL, LOAK).h(8, 13).trunk(0.5, 0.3, 0.5, 2.2, 2.2)
                .roots(4, 3, 1.0).crown(1.0, 0.35, 7).vines(0.35).stubs(2).litter(10);
        new SpeciesDef("cherry", Shape.OAK, CHE, CHEL, LCHE).h(7, 12).trunk(0.6, 0.3, 0.3, 2.0, 2.0)
                .roots(2, 3, 0.8).crown(1.15, 0.4, 6.5).stubs(2).litter(16);
        new SpeciesDef("cherry_tall", Shape.OAK, CHE, CHEL, LCHE).h(12, 17).trunk(0.65, 0.3, 0.4, 2.2, 2.2)
                .roots(3, 3, 1.0).crown(1.1, 0.45, 7.5).stubs(3).litter(22);

        // ---- birch
        new SpeciesDef("birch", Shape.BIRCH, BIR, BIRL, LBIR).h(10, 15).trunk(0.45, 0.3, 0.2, 1.6, 1.5)
                .roots(2, 2, 0.7).crown(1.0, 0.42, 4).stubs(2).litter(12);
        new SpeciesDef("birch_tall", Shape.BIRCH, BIR, BIRL, LBIR).h(16, 23).trunk(0.5, 0.3, 0.3, 2.0, 1.8)
                .roots(2, 3, 0.8).crown(1.0, 0.45, 4).stubs(3).litter(18);

        // ---- spruce / fir / redwood / pine
        new SpeciesDef("fir", Shape.SPRUCE, SPR, SPRL, LSPR).h(10, 15).trunk(0.5, 0.3, 0.25, 1.6, 0.4)
                .roots(2, 2, 0.7).cone(2.5, 0.15).stubs(2).podzol().litter(10);
        new SpeciesDef("spruce", Shape.SPRUCE, SPR, SPRL, LSPR).h(10, 15).trunk(0.5, 0.3, 0.3, 1.8, 0.4)
                .roots(2, 3, 0.8).cone(3.2, 0.2).stubs(3).podzol().litter(12);
        new SpeciesDef("spruce_tall", Shape.SPRUCE, SPR, SPRL, LSPR).h(17, 26).trunk(0.6, 0.3, 0.4, 2.2, 0.6)
                .roots(3, 3, 1.0).cone(4.4, 0.25).stubs(4).podzol().litter(22);
        new SpeciesDef("redwood", Shape.SPRUCE, SPR, SPRL, LSPR).h(34, 48).trunk(1.5, 0.25, 0.7, 3.0, 0.8)
                .roots(5, 5, 1.6).cone(5.6, 0.38).stubs(6).podzol().litter(50);
        new SpeciesDef("pine", Shape.PINE, SPR, SPRL, LSPR).h(18, 28).trunk(0.55, 0.3, 0.35, 2.2, 1.6)
                .roots(3, 3, 1.0).stubs(5).podzol().litter(16);

        // ---- dark oak
        new SpeciesDef("dark_oak", Shape.DARK, DRK, DRKL, LDRK).h(11, 17).trunk(0.8, 0.1, 0.5, 2.5, 1.0).thick()
                .roots(4, 4, 1.2).stubs(2).litter(36);

        // ---- jungle
        new SpeciesDef("jungle", Shape.JUNGLE, JUN, JUNL, LJUN).h(14, 22).trunk(0.6, 0.25, 0.4, 2.2, 0.8)
                .roots(4, 4, 1.4).vines(0.15).stubs(1).litter(14);
        new SpeciesDef("jungle_tall", Shape.JUNGLE, JUN, JUNL, LJUN).h(24, 34).trunk(0.85, 0.1, 0.5, 2.5, 1.0).thick()
                .roots(5, 5, 1.6).crown(1.1, 0.7, 6.5).vines(0.12).stubs(2).litter(26);
        new SpeciesDef("jungle_giant", Shape.JUNGLE, JUN, JUNL, LJUN).h(36, 46).trunk(0.9, 0.1, 0.6, 3.0, 1.0).thick()
                .roots(5, 6, 1.8).crown(1.25, 0.72, 7.5).vines(0.12).stubs(3).litter(44);

        // ---- savanna
        new SpeciesDef("acacia", Shape.ACACIA, ACA, ACAL, LACA).h(7, 11).trunk(0.5, 0.2, 0.25, 1.6, 0.8)
                .roots(2, 3, 0.8).crown(1.0, 0.55, 6.5).stubs(0).litter(8);
        new SpeciesDef("baobab", Shape.BAOBAB, ACA, ACAL, LACA).h(11, 15).trunk(2.3, 0.25, 0.5, 2.0, 0.4)
                .roots(4, 4, 1.2).crown(1.0, 0.8, 8).stubs(0).litter(24);

        // ---- dead trees
        new SpeciesDef("snag_oak", Shape.SNAG, OAK, null, LOAK).h(6, 12).trunk(0.5, 0.3, 0.3, 1.8, 2.0)
                .roots(2, 2, 0.8).litter(4);
        new SpeciesDef("snag_dark", Shape.SNAG, DRK, null, LDRK).h(7, 13).trunk(0.55, 0.3, 0.35, 2.0, 2.0)
                .roots(3, 3, 1.0).litter(4);
        new SpeciesDef("snag_spruce", Shape.SNAG, SPR, null, LSPR).h(8, 14).trunk(0.5, 0.3, 0.3, 1.8, 1.0)
                .roots(2, 2, 0.8).podzol().litter(4);
    }
}
