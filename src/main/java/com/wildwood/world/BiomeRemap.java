package com.wildwood.world;

/**
 * Pure logic for the "Wildwood" world type: removes desert, savanna and badlands biomes and turns patches of
 * forest into plains so the world feels less crowded and more like vanilla Minecraft. Works on biome ids as
 * strings so it can be unit-tested; only vanilla (minecraft:) biomes are ever remapped.
 */
final class BiomeRemap {
    private BiomeRemap() {}

    static boolean removed(String id) {
        return switch (id) {
            case "minecraft:desert", "minecraft:savanna", "minecraft:savanna_plateau", "minecraft:windswept_savanna",
                    "minecraft:badlands", "minecraft:eroded_badlands", "minecraft:wooded_badlands" -> true;
            default -> false;
        };
    }

    private static long hash(long x, long z) {
        long h = x * 341873128712L ^ z * 132897987541L ^ 0x2545F4914F6CDD1DL;
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        return h;
    }

    private static double cell(long x, long z) {
        return (hash(x, z) >>> 11) / (double) (1L << 53);
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    /** Smooth value noise in 0..1; one grid cell is {@code size} biome quarts (4 blocks each). */
    static double noise(int qx, int qz, int size) {
        double fx = qx / (double) size, fz = qz / (double) size;
        long x0 = (long) Math.floor(fx), z0 = (long) Math.floor(fz);
        double tx = smooth(fx - x0), tz = smooth(fz - z0);
        double a = cell(x0, z0), b = cell(x0 + 1, z0), c = cell(x0, z0 + 1), d = cell(x0 + 1, z0 + 1);
        return (a + (b - a) * tx) * (1 - tz) + (c + (d - c) * tx) * tz;
    }

    /** Roughly a third of the land ends up in "more plains" patches several hundred blocks across. */
    static boolean plainsPatch(int qx, int qz) {
        double n = noise(qx, qz, 56) * 0.7 + noise(qx + 1000, qz - 1000, 20) * 0.3;
        return n > 0.60;
    }

    /** Returns the biome id that should be used instead of {@code id} at quart position (qx, qz). */
    static String remap(String id, int qx, int qz) {
        switch (id) {
            case "minecraft:desert":
            case "minecraft:savanna":
            case "minecraft:badlands":
                return "minecraft:plains";
            case "minecraft:savanna_plateau":
                return "minecraft:meadow";
            case "minecraft:windswept_savanna":
                return "minecraft:windswept_hills";
            case "minecraft:eroded_badlands":
                return "minecraft:windswept_gravelly_hills";
            case "minecraft:wooded_badlands":
                return "minecraft:forest";
            default:
                break;
        }
        if (plainsPatch(qx, qz)) {
            switch (id) {
                case "minecraft:forest":
                case "minecraft:birch_forest":
                    return (hash(qx >> 5, qz >> 5) & 7) == 0 ? "minecraft:sunflower_plains" : "minecraft:plains";
                case "minecraft:flower_forest":
                    return "minecraft:meadow";
                case "minecraft:old_growth_birch_forest":
                    return "minecraft:birch_forest";
                default:
                    break;
            }
        }
        return id;
    }
}
