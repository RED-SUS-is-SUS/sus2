package dev.potatodimensions.dimension;

/**
 * Deterministic world fields for the Mielon's-The-Sift-inspired Paper dimension.
 * The Paper implementation exposes 8 surface regions and 2 underground biomes (10 total).
 * Deep Soulshale pockets are a cave subregion, not an additional biome. Bukkit's public API
 * cannot register brand-new biome keys.
 */
public final class SiftNoise {
    public enum SurfaceBiome {
        CORAL_MEADOW,
        CORAL_FOREST,
        ORGANIC_DESERT,
        CORRUPTED_SIFT,
        ICHOR_SNOWY_PEAKS,
        SOUL_CANYONS,
        ICHOR_LAKES,
        OVERGROWN_FOREST
    }

    public enum CaveBiome {
        SNIFFER_CAVES,
        ICHOR_CAVES
    }

    private SiftNoise() { }

    /** Large, coherent climate cells keep each surface region large enough to explore. */
    public static SurfaceBiome surfaceBiome(long seed, int x, int z) {
        double selector = (noise2(seed ^ 0x5DEECE66DL, x * 0.00042, z * 0.00042) + 1.0) * 0.5;
        double secondary = noise2(seed ^ 0xA24BAED4963EE407L, x * 0.0011, z * 0.0011);
        int band = Math.min(7, (int) (selector * 8.0));
        // A few wide transitional cells are reassigned by a second field so lakes and willow
        // country do not become simple checkerboard strips at biome boundaries.
        return switch (band) {
            case 0 -> SurfaceBiome.CORAL_MEADOW;
            case 1 -> secondary > 0.05 ? SurfaceBiome.CORAL_FOREST : SurfaceBiome.CORAL_MEADOW;
            case 2 -> SurfaceBiome.ORGANIC_DESERT;
            case 3 -> secondary > 0.12 ? SurfaceBiome.CORRUPTED_SIFT : SurfaceBiome.SOUL_CANYONS;
            case 4 -> SurfaceBiome.ICHOR_SNOWY_PEAKS;
            case 5 -> SurfaceBiome.SOUL_CANYONS;
            case 6 -> secondary > -0.15 ? SurfaceBiome.ICHOR_LAKES : SurfaceBiome.OVERGROWN_FOREST;
            default -> SurfaceBiome.OVERGROWN_FOREST;
        };
    }

    /** Two cave biomes are blended spatially and by depth. */
    public static CaveBiome caveBiome(long seed, int x, int y, int z) {
        double field = noise3(seed ^ 0xC6BC279692B5CC83L, x * 0.010, y * 0.014, z * 0.010);
        double moisture = noise2(seed ^ 0x94D049BB133111EBL, x * 0.0018, z * 0.0018);
        if (moisture > 0.10 || field < -0.47) return CaveBiome.ICHOR_CAVES;
        return CaveBiome.SNIFFER_CAVES;
    }

    /** Deep Soulshale pockets are a material subregion within the cave biomes, not a third biome. */
    public static boolean isSoulshalePocket(long seed, int x, int y, int z) {
        if (y >= -30) return false;
        double field = noise3(seed ^ 0xC6BC279692B5CC83L, x * 0.010, y * 0.014, z * 0.010);
        return field > -0.28;
    }

    public static int surfaceHeight(long seed, int x, int z) {
        double broad = noise2(seed + 0x632BE59BD9B4E019L, x * 0.0019, z * 0.0019);
        double detail = noise2(seed ^ 0x9E3779B97F4A7C15L, x * 0.012, z * 0.012);
        double ridgeNoise = noise2(seed ^ 0xD1B54A32D192ED03L, x * 0.0037, z * 0.0037);
        double ridges = 1.0 - Math.abs(ridgeNoise);
        SurfaceBiome biome = surfaceBiome(seed, x, z);
        double height = switch (biome) {
            case CORAL_MEADOW -> 76.0 + broad * 11.0 + detail * 3.0;
            case CORAL_FOREST -> 82.0 + broad * 13.0 + detail * 4.0 + ridges * 5.0;
            case ORGANIC_DESERT -> 72.0 + broad * 9.0 + detail * 3.0 + ridges * 12.0;
            case CORRUPTED_SIFT -> 70.0 + broad * 12.0 + detail * 3.5 + ridges * 8.0;
            case ICHOR_SNOWY_PEAKS -> 104.0 + broad * 17.0 + detail * 4.0 + ridges * 15.0;
            case SOUL_CANYONS -> 78.0 + broad * 8.0 + detail * 2.5 + ridges * 15.0;
            case ICHOR_LAKES -> 64.0 + broad * 4.0 + detail * 1.5;
            case OVERGROWN_FOREST -> 80.0 + broad * 12.0 + detail * 3.5 + ridges * 4.0;
        };
        return (int) Math.round(Math.max(54.0, Math.min(145.0, height)));
    }

    public static boolean isIchorLake(long seed, int x, int z) {
        return surfaceBiome(seed, x, z) == SurfaceBiome.ICHOR_LAKES;
    }

    public static double caveCarve(long seed, int x, int y, int z) {
        double broad = noise3(seed ^ 0xD6E8FEB86659FD93L, x * 0.043, y * 0.048, z * 0.043);
        double tunnel = noise3(seed ^ 0x165667B19E3779F9L, x * 0.083, y * 0.092, z * 0.083);
        return broad * 0.72 + tunnel * 0.28;
    }

    public static double feature(long seed, int x, int z) {
        return noise2(seed, x * 0.055, z * 0.055);
    }

    public static double noise3(long seed, double x, double y, double z) {
        int x0 = fastFloor(x), y0 = fastFloor(y), z0 = fastFloor(z);
        double tx = fade(x - x0), ty = fade(y - y0), tz = fade(z - z0);
        double c000 = lattice(seed, x0, y0, z0);
        double c100 = lattice(seed, x0 + 1, y0, z0);
        double c010 = lattice(seed, x0, y0 + 1, z0);
        double c110 = lattice(seed, x0 + 1, y0 + 1, z0);
        double c001 = lattice(seed, x0, y0, z0 + 1);
        double c101 = lattice(seed, x0 + 1, y0, z0 + 1);
        double c011 = lattice(seed, x0, y0 + 1, z0 + 1);
        double c111 = lattice(seed, x0 + 1, y0 + 1, z0 + 1);
        double x00 = lerp(c000, c100, tx);
        double x10 = lerp(c010, c110, tx);
        double x01 = lerp(c001, c101, tx);
        double x11 = lerp(c011, c111, tx);
        return lerp(lerp(x00, x10, ty), lerp(x01, x11, ty), tz);
    }

    public static double noise2(long seed, double x, double z) {
        int x0 = fastFloor(x), z0 = fastFloor(z);
        double tx = fade(x - x0), tz = fade(z - z0);
        double a = lattice(seed, x0, 0, z0);
        double b = lattice(seed, x0 + 1, 0, z0);
        double c = lattice(seed, x0, 0, z0 + 1);
        double d = lattice(seed, x0 + 1, 0, z0 + 1);
        return lerp(lerp(a, b, tx), lerp(c, d, tx), tz);
    }

    private static double lattice(long seed, int x, int y, int z) {
        long h = seed;
        h ^= (long) x * 0x9E3779B185EBCA87L;
        h ^= (long) y * 0xC2B2AE3D27D4EB4FL;
        h ^= (long) z * 0x165667B19E3779F9L;
        h = mix64(h);
        return ((h >>> 11) * 0x1.0p-52) - 1.0;
    }

    private static long mix64(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static int fastFloor(double value) {
        int i = (int) value;
        return value < i ? i - 1 : i;
    }

    private static double fade(double t) { return t * t * t * (t * (t * 6.0 - 15.0) + 10.0); }
    private static double lerp(double a, double b, double t) { return a + (b - a) * t; }
}
