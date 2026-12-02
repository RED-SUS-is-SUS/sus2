package dev.potatodimensions.dimension;

/** Deterministic fields for the five-biome floating-island Poisonous Potato dimension. */
public final class PotatoNoise {
    public enum Biome { ARBORETUM, CORRUPTION, FIELDS, HASH, WASTELAND }

    public record Island(double centerX, double centerZ, double radiusX, double radiusZ,
                         double centerY, double radial) { }

    private static final int GRID = 256;

    private PotatoNoise() { }

    public static Biome biome(long seed, int x, int z) {
        double climate = (noise2(seed ^ 0x41C64E6DL, x * 0.00055, z * 0.00055) + 1.0) * 0.5;
        double detail = noise2(seed ^ 0x9E3779B97F4A7C15L, x * 0.0013, z * 0.0013);
        int band = Math.min(4, (int) (climate * 5.0));
        return switch (band) {
            case 0 -> detail > 0.16 ? Biome.ARBORETUM : Biome.FIELDS;
            case 1 -> detail > -0.12 ? Biome.CORRUPTION : Biome.ARBORETUM;
            case 2 -> Biome.FIELDS;
            case 3 -> detail > 0.10 ? Biome.HASH : Biome.WASTELAND;
            default -> Biome.WASTELAND;
        };
    }

    /** Returns the strongest island footprint at a horizontal coordinate, or null in the void. */
    public static Island islandAt(long seed, int x, int z) {
        int cellX = Math.floorDiv(x, GRID);
        int cellZ = Math.floorDiv(z, GRID);
        Island best = null;
        double bestRadial = Double.POSITIVE_INFINITY;
        for (int gx = cellX - 1; gx <= cellX + 1; gx++) {
            for (int gz = cellZ - 1; gz <= cellZ + 1; gz++) {
                Island candidate = island(seed, gx, gz, x, z);
                if (candidate != null && candidate.radial() < bestRadial) {
                    best = candidate;
                    bestRadial = candidate.radial();
                }
            }
        }
        return best;
    }

    public static double islandCenterX(long seed, int cellX, int cellZ) {
        return center(seed, cellX, cellZ, true);
    }

    public static double islandCenterZ(long seed, int cellX, int cellZ) {
        return center(seed, cellX, cellZ, false);
    }

    public static int surfaceHeight(long seed, int x, int z) {
        Island island = islandAt(seed, x, z);
        if (island == null) return Integer.MIN_VALUE;
        double broad = noise2(seed + 0x632BE59BD9B4E019L, x * 0.018, z * 0.018);
        double detail = noise2(seed ^ 0xD1B54A32D192ED03L, x * 0.075, z * 0.075);
        double edgeDrop = Math.max(0.0, island.radial() - 0.40) * 25.0;
        return (int) Math.round(island.centerY() + 9.0 + broad * 7.0 + detail * 2.5 - edgeDrop);
    }

    public static int bottomHeight(long seed, int x, int z) {
        Island island = islandAt(seed, x, z);
        if (island == null) return Integer.MAX_VALUE;
        double underside = noise2(seed ^ 0x94D049BB133111EBL, x * 0.032, z * 0.032) * 5.0;
        return (int) Math.floor(island.centerY() - 18.0 - (1.0 - island.radial()) * 28.0 + underside);
    }

    public static double caveField(long seed, int x, int y, int z) {
        double a = noise3(seed ^ 0xC6BC279692B5CC83L, x * 0.045, y * 0.052, z * 0.045);
        double b = noise3(seed ^ 0x165667B19E3779F9L, x * 0.091, y * 0.088, z * 0.091);
        return a * 0.68 + b * 0.32;
    }

    public static double cloudField(long seed, int x, int y, int z) {
        double broad = noise3(seed ^ 0xA0761D6478BD642FL, x * 0.035, y * 0.052, z * 0.035);
        double detail = noise3(seed ^ 0xE7037ED1A0B428DBL, x * 0.12, y * 0.15, z * 0.12);
        return broad * 0.76 + detail * 0.24;
    }

    public static int spawnX(long seed) { return (int) Math.round(islandCenterX(seed, 0, 0)); }
    public static int spawnZ(long seed) { return (int) Math.round(islandCenterZ(seed, 0, 0)); }

    private static Island island(long seed, int cellX, int cellZ, int x, int z) {
        long key = mix64(seed ^ ((long) cellX * 0x9E3779B185EBCA87L)
                ^ ((long) cellZ * 0xC2B2AE3D27D4EB4FL));
        // Keep the origin cell guaranteed so the dimension always has a safe spawn island.
        boolean exists = cellX == 0 && cellZ == 0 || unit(key) > 0.18;
        if (!exists) return null;
        double cx = center(seed, cellX, cellZ, true);
        double cz = center(seed, cellX, cellZ, false);
        double rx = 82.0 + unit(mix64(key + 11)) * 34.0;
        double rz = 78.0 + unit(mix64(key + 23)) * 38.0;
        double dx = (x - cx) / rx;
        double dz = (z - cz) / rz;
        double radial = Math.sqrt(dx * dx + dz * dz);
        if (radial > 1.0) return null;
        double cy = 120.0 + unit(mix64(key + 37)) * 44.0;
        return new Island(cx, cz, rx, rz, cy, radial);
    }

    private static double center(long seed, int cellX, int cellZ, boolean xAxis) {
        if (cellX == 0 && cellZ == 0) return 0.0;
        long key = mix64(seed ^ ((long) cellX * 0x9E3779B185EBCA87L)
                ^ ((long) cellZ * 0xC2B2AE3D27D4EB4FL) ^ (xAxis ? 0x1234ABCDL : 0x7654DCBAL));
        int cell = xAxis ? cellX : cellZ;
        double jitter = (unit(key) - 0.5) * 64.0;
        return cell * (double) GRID + jitter;
    }

    public static double noise2(long seed, double x, double z) {
        int x0 = floor(x), z0 = floor(z);
        double tx = fade(x - x0), tz = fade(z - z0);
        return lerp(lerp(lattice(seed, x0, 0, z0), lattice(seed, x0 + 1, 0, z0), tx),
                lerp(lattice(seed, x0, 0, z0 + 1), lattice(seed, x0 + 1, 0, z0 + 1), tx), tz);
    }

    public static double noise3(long seed, double x, double y, double z) {
        int x0 = floor(x), y0 = floor(y), z0 = floor(z);
        double tx = fade(x - x0), ty = fade(y - y0), tz = fade(z - z0);
        double c000 = lattice(seed, x0, y0, z0), c100 = lattice(seed, x0 + 1, y0, z0);
        double c010 = lattice(seed, x0, y0 + 1, z0), c110 = lattice(seed, x0 + 1, y0 + 1, z0);
        double c001 = lattice(seed, x0, y0, z0 + 1), c101 = lattice(seed, x0 + 1, y0, z0 + 1);
        double c011 = lattice(seed, x0, y0 + 1, z0 + 1), c111 = lattice(seed, x0 + 1, y0 + 1, z0 + 1);
        double a = lerp(lerp(c000, c100, tx), lerp(c010, c110, tx), ty);
        double b = lerp(lerp(c001, c101, tx), lerp(c011, c111, tx), ty);
        return lerp(a, b, tz);
    }

    private static double lattice(long seed, int x, int y, int z) {
        long h = seed ^ ((long) x * 0x9E3779B185EBCA87L)
                ^ ((long) y * 0xC2B2AE3D27D4EB4FL) ^ ((long) z * 0x165667B19E3779F9L);
        return unit(mix64(h)) * 2.0 - 1.0;
    }

    private static double unit(long value) { return (mix64(value) >>> 11) * 0x1.0p-53; }
    private static long mix64(long value) {
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }
    private static int floor(double value) { int i = (int) value; return value < i ? i - 1 : i; }
    private static double fade(double t) { return t * t * t * (t * (t * 6.0 - 15.0) + 10.0); }
    private static double lerp(double a, double b, double t) { return a + (b - a) * t; }
}
