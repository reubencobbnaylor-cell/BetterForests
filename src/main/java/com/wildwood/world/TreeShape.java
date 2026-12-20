package com.wildwood.world;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleSupplier;

/**
 * Pure geometry for one tree (no Minecraft types, so it is unit-tested outside the game).
 * Coordinates are relative to the tree origin: y=0 is the first air block above the ground,
 * y=-1 is the top ground block. x/z are relative to the origin block.
 */
final class TreeShape {
    static final int LIMIT = 13;
    static final int AX_Y = 0, AX_X = 1, AX_Z = 2, AX_BRANCH = 3;

    final SpeciesDef sp;
    final int height;
    private final DoubleSupplier rng;

    /** packed position -> log axis */
    final Map<Long, Integer> logs = new LinkedHashMap<>();
    final Set<Long> leaves = new LinkedHashSet<>();

    private final double cOff;
    private double bendX, bendZ;

    TreeShape(SpeciesDef sp, DoubleSupplier rng, int height) {
        this.sp = sp;
        this.rng = rng;
        this.height = height;
        this.cOff = sp.thick ? 1.0 : 0.5;
    }

    static int rollHeight(SpeciesDef sp, DoubleSupplier rng) {
        return sp.hMin + (int) (rng.getAsDouble() * (sp.hMax - sp.hMin + 1));
    }

    // ------------------------------------------------------------------ packing

    static long pack(int x, int y, int z) {
        return ((long) (x + 2048) << 42) | ((long) (y + 2048) << 21) | (long) (z + 2048);
    }

    static int ux(long k) { return (int) ((k >> 42) & 0x1FFFFF) - 2048; }
    static int uy(long k) { return (int) ((k >> 21) & 0x1FFFFF) - 2048; }
    static int uz(long k) { return (int) (k & 0x1FFFFF) - 2048; }

    // ------------------------------------------------------------------ small helpers

    private double rnd() { return rng.getAsDouble(); }
    private double rnd(double a, double b) { return a + (b - a) * rnd(); }
    private int rndInt(int a, int b) { return a + (int) (rnd() * (b - a + 1)); }
    private static double clamp(double v, double a, double b) { return Math.max(a, Math.min(b, v)); }
    private static int clampI(int v, int a, int b) { return Math.max(a, Math.min(b, v)); }
    private static int floor(double d) { return (int) Math.floor(d); }

    private boolean inBounds(int x, int z) {
        return Math.abs(x) <= LIMIT && Math.abs(z) <= LIMIT;
    }

    private void addLog(int x, int y, int z, int axis) {
        if (!inBounds(x, z)) return;
        logs.putIfAbsent(pack(x, y, z), axis);
    }

    private void addLeaf(int x, int y, int z) {
        if (!inBounds(x, z)) return;
        leaves.add(pack(x, y, z));
    }

    // ------------------------------------------------------------------ trunk

    double tcx(double y) {
        double t = clamp(y / height, 0, 1);
        return cOff + bendX * t * t;
    }

    double tcz(double y) {
        double t = clamp(y / height, 0, 1);
        return cOff + bendZ * t * t;
    }

    double trunkR(double y) {
        double t = clamp(y / height, 0, 1);
        double base = sp.r * (1.0 - sp.taper * t);
        double fl = sp.flare * Math.exp(-Math.max(y, 0) / sp.flareH);
        return base + fl;
    }

    private void disc(double cx, double cz, double r, int y, int axis) {
        int x0 = floor(cx - r) - 1, x1 = floor(cx + r) + 1;
        int z0 = floor(cz - r) - 1, z1 = floor(cz + r) + 1;
        boolean any = false;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                double dx = x + 0.5 - cx, dz = z + 0.5 - cz;
                if (dx * dx + dz * dz <= r * r + 1.0E-6) {
                    addLog(x, y, z, axis);
                    any = true;
                }
            }
        }
        if (!any) addLog(floor(cx), y, floor(cz), axis);
    }

    private void trunk(int topY) {
        for (int y = -3; y <= topY; y++) {
            double yy = Math.max(y, 0);
            disc(tcx(yy), tcz(yy), trunkR(yy), y, AX_Y);
        }
    }

    private void roots() {
        int n = sp.roots;
        double a0 = rnd() * Math.PI * 2;
        for (int i = 0; i < n; i++) {
            double a = a0 + Math.PI * 2 * i / n + rnd(-0.35, 0.35);
            double len = sp.rootLen * rnd(0.7, 1.25);
            double rs = trunkR(0) * 0.75;
            double cx = tcx(0), cz = tcz(0);
            int axis = Math.abs(Math.cos(a)) >= Math.abs(Math.sin(a)) ? AX_X : AX_Z;
            for (int s = 0; s <= (int) len; s++) {
                int y = floor(sp.rootHigh - s * 0.6);
                if (y < -5) break;
                int x = floor(cx + Math.cos(a) * (rs + s));
                int z = floor(cz + Math.sin(a) * (rs + s));
                addLog(x, y, z, axis);
            }
        }
    }

    private void stubs(double maxFrac) {
        for (int i = 0; i < sp.stubs; i++) {
            int y = rndInt(2, Math.max(3, (int) (height * maxFrac)));
            double a = rnd() * Math.PI * 2;
            branch(tcx(y), y + 0.4, tcz(y), a, rnd(1.6, 2.8), 0.55, 0.0);
        }
    }

    // ------------------------------------------------------------------ branches & leaves

    /** Branch whose first ~third is real log, the rest thin branch blocks. */
    private double[] branch(double sx, double sy, double sz, double ang, double len, double rise, double curve) {
        return branch(sx, sy, sz, ang, len, rise, curve, Math.min(1.9, len * 0.35));
    }

    /**
     * Draws a branch; returns the tip {x, y, z}. Cells closer than {@code baseT} blocks to the start are logs,
     * further out they are thin branch blocks (code AX_BRANCH).
     */
    private double[] branch(double sx, double sy, double sz, double ang, double len, double rise, double curve, double baseT) {
        int n = (int) Math.ceil(len * 2.5) + 1;
        int px = Integer.MIN_VALUE, py = 0, pz = 0;
        double x = sx, y = sy, z = sz;
        for (int k = 0; k <= n; k++) {
            double t = len * k / n;
            x = sx + Math.cos(ang) * t;
            z = sz + Math.sin(ang) * t;
            y = sy + rise * t + curve * t * t;
            int ix = floor(x), iy = floor(y), iz = floor(z);
            if (ix != px || iy != py || iz != pz) {
                double slope = rise + 2 * curve * t;
                int axis;
                if (t >= baseT) {
                    axis = AX_BRANCH;
                } else {
                    axis = slope > 0.9 ? AX_Y : (Math.abs(Math.cos(ang)) >= Math.abs(Math.sin(ang)) ? AX_X : AX_Z);
                }
                addLog(ix, iy, iz, axis);
                px = ix; py = iy; pz = iz;
            }
        }
        return new double[]{x, y, z};
    }

    private void blob(double cx, double cy, double cz, double rx, double ry, double rz) {
        int x0 = floor(cx - rx) - 1, x1 = floor(cx + rx) + 1;
        int y0 = floor(cy - ry) - 1, y1 = floor(cy + ry) + 1;
        int z0 = floor(cz - rz) - 1, z1 = floor(cz + rz) + 1;
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    double dx = (x + 0.5 - cx) / rx, dy = (y + 0.5 - cy) / ry, dz = (z + 0.5 - cz) / rz;
                    double d = dx * dx + dy * dy + dz * dz;
                    if (d < 1.0 && rnd() < Math.max(0.0, 0.97 - 0.70 * d)) {
                        addLeaf(x, y, z);
                    }
                }
            }
        }
    }

    /** Flat, fairly full canopy pad (two layers) for umbrella-shaped trees. */
    private void pad(double cx, double cy, double cz, double r) {
        int y = floor(cy);
        leafDisc(cx, cz, r, y);
        leafDisc(cx, cz, r - 1.0, y - 1);
        leafDisc(cx, cz, r - 1.8, y + 1);
    }

    private void leafDisc(double cx, double cz, double r, int y) {
        int x0 = floor(cx - r) - 1, x1 = floor(cx + r) + 1;
        int z0 = floor(cz - r) - 1, z1 = floor(cz + r) + 1;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                double dx = x + 0.5 - cx, dz = z + 0.5 - cz;
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= r + 0.15 - (d > r * 0.6 ? rnd() * 0.8 : 0.0) && rnd() > 0.06) addLeaf(x, y, z);
            }
        }
    }

    // ------------------------------------------------------------------ build

    void build() {
        bendX = rnd(-1, 1) * sp.lean;
        bendZ = rnd(-1, 1) * sp.lean;
        switch (sp.shape) {
            case OAK -> crownOak();
            case BIRCH -> crownBirch();
            case SPRUCE -> crownSpruce();
            case PINE -> crownPine();
            case DARK -> crownDark();
            case JUNGLE -> crownJungle();
            case ACACIA -> crownAcacia();
            case BAOBAB -> crownBaobab();
            case SNAG -> crownSnag();
        }
        roots();
        lightShafts();
    }

    /** Opens a few vertical gaps through the foliage so light reaches the ground. */
    private void lightShafts() {
        if (leaves.size() < 40) return;
        java.util.List<Long> list = new java.util.ArrayList<>(leaves);
        int n = 2 + (leaves.size() > 250 ? 1 : 0) + (leaves.size() > 600 ? 2 : 0);
        for (int i = 0; i < n; i++) {
            long k = list.get((int) (rnd() * list.size()));
            int cx = ux(k), cz = uz(k);
            boolean wide = rnd() < 0.4;
            for (long l : list) {
                int dx = ux(l) - cx, dz = uz(l) - cz;
                if (dx * dx + dz * dz <= (wide ? 2 : 1)) leaves.remove(l);
            }
        }
    }

    private void crownOak() {
        int H = height;
        trunk(H);
        stubs(sp.branchStart);
        double tipR = clamp(H * 0.16 * sp.crown, 2.4, 4.6);
        double bStart = H * sp.branchStart;
        int nb = clampI(2 + H / 4 + rndInt(0, 2), 3, 9);
        double a0 = rnd() * Math.PI * 2;
        for (int i = 0; i < nb; i++) {
            double f = (i + 0.5) / nb;
            double y0 = bStart + (H - 1 - bStart) * Math.pow(f, 0.9) * 0.88;
            double ang = a0 + i * 2.39996 + rnd(-0.25, 0.25);
            double len = clamp((0.16 + 0.16 * rnd()) * H * sp.crown * (1.0 - 0.3 * f), 2.5, sp.maxReach - tipR * 0.4);
            double rise = 0.45 + 0.45 * rnd() + 0.2 * f;
            double[] tip = branch(tcx(y0), y0, tcz(y0), ang, len, rise, 0.025 + 0.035 * rnd());
            double r = tipR * rnd(0.8, 1.2) * (1.0 - 0.2 * f);
            blob(tip[0], tip[1] + 0.3, tip[2], r, r * 0.78, r);
            blob(tcx(y0) + Math.cos(ang) * len * 0.55, y0 + rise * len * 0.55 + 0.4, tcz(y0) + Math.sin(ang) * len * 0.55,
                    r * 0.62, r * 0.5, r * 0.62);
            if (len > 4.0) {
                double a2 = ang + (rnd() < 0.5 ? -1 : 1) * rnd(0.6, 1.1);
                double sx = tcx(y0) + Math.cos(ang) * len * 0.6;
                double sz = tcz(y0) + Math.sin(ang) * len * 0.6;
                double sy = y0 + rise * len * 0.6;
                double[] t2 = branch(sx, sy, sz, a2, len * 0.38, 0.45, 0.0);
                blob(t2[0], t2[1] + 0.3, t2[2], r * 0.6, r * 0.5, r * 0.6);
            }
        }
        blob(tcx(H), H + tipR * 0.3, tcz(H), tipR * 1.05, tipR * 0.9, tipR * 1.05);
        double cy = bStart + (H - bStart) * 0.7;
        blob(tcx(cy), cy, tcz(cy), tipR * 0.95, tipR * 0.8, tipR * 0.95);
    }

    private void crownBirch() {
        int H = height;
        trunk(H);
        stubs(sp.branchStart);
        double bStart = H * sp.branchStart;
        int nb = clampI(H / 2 - 1 + rndInt(0, 2), 5, 10);
        double a0 = rnd() * Math.PI * 2;
        for (int i = 0; i < nb; i++) {
            double f = (i + 0.5) / nb;
            double y = bStart + (H - 1 - bStart) * f;
            double ang = a0 + i * 2.39996 + rnd(-0.3, 0.3);
            double len = clamp((1.6 + rnd() * 2.0) * (1.0 - 0.5 * f), 1.2, sp.maxReach);
            double[] tip = branch(tcx(y), y, tcz(y), ang, len, 0.7, 0.0);
            double rx = rnd(1.7, 2.3);
            blob(tip[0], tip[1] + 0.4, tip[2], rx, rx * 1.2, rx);
        }
        double my = (bStart + H) * 0.5;
        blob(tcx(my), my, tcz(my), 2.1, (H - bStart) * 0.5 + 1.0, 2.1);
        blob(tcx(H), H + 1.2, tcz(H), 2.0, 2.8, 2.0);
    }

    private void crownSpruce() {
        int H = height;
        trunk(H + 1);
        double yStart = Math.max(2, H * sp.crownStart);
        double top = H + 2;
        for (int y = (int) yStart; y <= top; y++) {
            double t = (y - yStart) / (top - yStart);
            double r = 0.9 + sp.crownR * (1.0 - t);
            if (y % 2 == 1) r *= 0.62;
            r += rnd(-0.25, 0.25);
            if (y == H + 2) {
                addLeaf(floor(tcx(H)), y, floor(tcz(H)));
                continue;
            }
            if (y == H + 1) r = 1.15;
            if (y == H) r = Math.max(r, 1.6);
            r = Math.max(r, 1.15);
            double cx = floor(tcx(Math.min(y, H))) + 0.5, cz = floor(tcz(Math.min(y, H))) + 0.5;
            leafDisc(cx, cz, r, y);
            if (r > 1.8) {
                int x0 = floor(cx - r - 1), x1 = floor(cx + r + 1);
                int z0 = floor(cz - r - 1), z1 = floor(cz + r + 1);
                for (int x = x0; x <= x1; x++) {
                    for (int z = z0; z <= z1; z++) {
                        double d = Math.hypot(x + 0.5 - cx, z + 0.5 - cz);
                        if (d >= r - 1.0 && d <= r + 0.3 && rnd() < 0.45) addLeaf(x, y - 1, z);
                    }
                }
            }
        }
        stubs(sp.crownStart + 0.35);
    }

    private void crownPine() {
        int H = height;
        trunk(H);
        stubs(0.55);
        int nb = clampI(H / 3 + rndInt(0, 2), 5, 10);
        double a0 = rnd() * Math.PI * 2;
        for (int i = 0; i < nb; i++) {
            double f = (i + 0.5) / nb;
            double y = H * (0.58 + 0.34 * f);
            double ang = a0 + i * 2.39996 + rnd(-0.3, 0.3);
            double len = clamp((3.8 - 2.2 * f) * rnd(0.8, 1.15), 1.8, 5.0);
            double[] tip = branch(tcx(y), y, tcz(y), ang, len, 0.2, 0.0);
            blob(tip[0], tip[1] + 0.3, tip[2], 2.8 - f * 0.6, 1.4, 2.8 - f * 0.6);
            blob(tcx(y) + Math.cos(ang) * len * 0.5, y + 0.3, tcz(y) + Math.sin(ang) * len * 0.5, 2.0, 1.2, 2.0);
        }
        blob(tcx(H), H + 0.8, tcz(H), 2.6, 1.9, 2.6);
    }

    private void crownDark() {
        int H = height;
        trunk(H);
        stubs(0.5);
        double bStart = H * 0.5;
        int nb = rndInt(6, 8);
        double a0 = rnd() * Math.PI * 2;
        for (int i = 0; i < nb; i++) {
            double f = (i + 0.5) / nb;
            double y0 = bStart + (H - 1 - bStart) * f * 0.9;
            double ang = a0 + i * 2.39996 + rnd(-0.2, 0.2);
            double len = rnd(2.8, 4.8);
            double[] tip = branch(tcx(y0), y0, tcz(y0), ang, len, 0.3 + 0.3 * rnd(), 0.01, len * 0.6);
            double rx = rnd(3.0, 4.0);
            blob(tip[0], tip[1] + 0.5, tip[2], rx, rnd(1.8, 2.4), rx);
            blob(tcx(y0) + Math.cos(ang) * len * 0.5, y0 + 1.0, tcz(y0) + Math.sin(ang) * len * 0.5, 2.4, 1.5, 2.4);
        }
        blob(tcx(H), H + 0.5, tcz(H), 4.8, 2.6, 4.8);
        blob(tcx(H - 2), H - 2, tcz(H - 2), 5.4, 1.8, 5.4);
    }

    private void crownJungle() {
        int H = height;
        trunk(H);
        stubs(0.5);
        double sc = sp.crown;
        int nb = rndInt(4, 6);
        double a0 = rnd() * Math.PI * 2;
        for (int i = 0; i < nb; i++) {
            double y0 = H * rnd(0.6, 0.86);
            double ang = a0 + i * (Math.PI * 2 / nb) + rnd(-0.3, 0.3);
            double len = rnd(2.4, 3.8) * sc;
            double[] tip = branch(tcx(y0), y0, tcz(y0), ang, len, 0.35, 0.0);
            blob(tip[0], tip[1] + 0.4, tip[2], 2.6 * sc, 1.6, 2.6 * sc);
        }
        blob(tcx(H * 0.84), H * 0.84, tcz(H * 0.84), 4.2 * sc, 1.8, 4.2 * sc);
        blob(tcx(H), H + 0.8, tcz(H), 3.6 * sc, 2.0, 3.6 * sc);
    }

    private void crownAcacia() {
        int H = height;
        int h1 = Math.max(3, (int) (H * sp.branchStart));
        trunk(h1);
        double ang = Math.floor(rnd() * 8) * Math.PI / 4 + rnd(-0.15, 0.15);
        double sx = tcx(h1), sz = tcz(h1);
        double[] tip = branch(sx, h1 + 0.2, sz, ang, (H - h1) * 0.95, 1.0, 0.0, 1.0E9);
        pad(tip[0], tip[1] + 1.0, tip[2], 4.8);
        pad(tip[0], tip[1] + 2.0, tip[2], 3.0);
        double a2 = ang + Math.PI + rnd(-0.6, 0.6);
        double[] t2 = branch(sx, h1 - 0.8, sz, a2, (H - h1) * 0.6, 0.9, 0.0, 1.0E9);
        pad(t2[0], t2[1] + 1.0, t2[2], 3.6);
    }

    private void crownBaobab() {
        int H = height;
        trunk(H);
        int nb = rndInt(5, 7);
        double a0 = rnd() * Math.PI * 2;
        for (int i = 0; i < nb; i++) {
            double y0 = H * rnd(0.78, 0.95);
            double ang = a0 + i * (Math.PI * 2 / nb) + rnd(-0.25, 0.25);
            double[] tip = branch(tcx(y0), y0, tcz(y0), ang, rnd(4.0, 6.5), 0.55, 0.0, 3.5);
            pad(tip[0], tip[1] + 1.0, tip[2], 3.6);
        }
        pad(tcx(H), H + 1.5, tcz(H), 5.6);
        pad(tcx(H), H + 2.5, tcz(H), 3.6);
    }

    private void crownSnag() {
        int H = height;
        trunk(H);
        stubs(0.5);
        int nb = rndInt(3, 5);
        double a0 = rnd() * Math.PI * 2;
        for (int i = 0; i < nb; i++) {
            double y = H * rnd(0.5, 0.95);
            double ang = a0 + i * 2.39996;
            double len = rnd(2.0, 4.5);
            double[] tip = branch(tcx(y), y, tcz(y), ang, len, 0.5, 0.0);
            if (rnd() < 0.7) branch(tip[0], tip[1], tip[2], ang + rnd(-1.0, 1.0), rnd(1.2, 2.4), 0.6, 0.0);
        }
    }

    // ------------------------------------------------------------------ leaf distances

    /**
     * Vanilla-style leaf distance: 1 for leaves touching a log, up to 6. Leaves farther than 6
     * away from every log are dropped (they would decay).
     */
    static Map<Long, Integer> leafDistances(Set<Long> logSet, Set<Long> leafSet) {
        Map<Long, Integer> dist = new HashMap<>();
        ArrayDeque<Long> queue = new ArrayDeque<>();
        Map<Long, Integer> d0 = new HashMap<>();
        for (long l : logSet) {
            d0.put(l, 0);
            queue.add(l);
        }
        int[][] dirs = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        while (!queue.isEmpty()) {
            long k = queue.poll();
            int d = d0.get(k);
            if (d >= 6) continue;
            for (int[] v : dirs) {
                long n = pack(ux(k) + v[0], uy(k) + v[1], uz(k) + v[2]);
                if (leafSet.contains(n) && !dist.containsKey(n)) {
                    dist.put(n, d + 1);
                    d0.put(n, d + 1);
                    queue.add(n);
                }
            }
        }
        return dist;
    }
}
