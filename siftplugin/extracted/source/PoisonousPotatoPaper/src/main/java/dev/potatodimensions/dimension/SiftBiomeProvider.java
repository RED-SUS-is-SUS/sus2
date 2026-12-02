package dev.potatodimensions.dimension;

import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.WorldInfo;

import java.util.List;

/** Maps the 10 Sift biomes to the closest built-in Bukkit biomes. */
public final class SiftBiomeProvider extends BiomeProvider {
    private static final Biome CORAL_MEADOW = find("MEADOW", Biome.PLAINS);
    private static final Biome CORAL_FOREST = find("CHERRY_GROVE", Biome.FOREST);
    private static final Biome ORGANIC_DESERT = find("BADLANDS", Biome.DESERT);
    private static final Biome CORRUPTED_SIFT = find("SOUL_SAND_VALLEY", Biome.DEEP_DARK);
    private static final Biome ICHOR_SNOWY_PEAKS = find("SNOWY_SLOPES", Biome.SNOWY_PLAINS);
    private static final Biome SOUL_CANYONS = find("ERODED_BADLANDS", Biome.BADLANDS);
    private static final Biome ICHOR_LAKES = find("MANGROVE_SWAMP", Biome.SWAMP);
    private static final Biome OVERGROWN_FOREST = find("OLD_GROWTH_BIRCH_FOREST", Biome.BIRCH_FOREST);
    private static final Biome SNIFFER_CAVES = find("LUSH_CAVES", Biome.LUSH_CAVES);
    private static final Biome ICHOR_CAVES = find("DRIPSTONE_CAVES", Biome.DRIPSTONE_CAVES);

    private static final List<Biome> BIOMES = List.of(
            CORAL_MEADOW, CORAL_FOREST, ORGANIC_DESERT, CORRUPTED_SIFT,
            ICHOR_SNOWY_PEAKS, SOUL_CANYONS, ICHOR_LAKES, OVERGROWN_FOREST,
            SNIFFER_CAVES, ICHOR_CAVES
    ).stream().distinct().toList();

    @Override
    public Biome getBiome(WorldInfo worldInfo, int x, int y, int z) {
        if (y < 48) {
            return switch (SiftNoise.caveBiome(worldInfo.getSeed(), x, y, z)) {
                case SNIFFER_CAVES -> SNIFFER_CAVES;
                case ICHOR_CAVES -> ICHOR_CAVES;
            };
        }
        return switch (SiftNoise.surfaceBiome(worldInfo.getSeed(), x, z)) {
            case CORAL_MEADOW -> CORAL_MEADOW;
            case CORAL_FOREST -> CORAL_FOREST;
            case ORGANIC_DESERT -> ORGANIC_DESERT;
            case CORRUPTED_SIFT -> CORRUPTED_SIFT;
            case ICHOR_SNOWY_PEAKS -> ICHOR_SNOWY_PEAKS;
            case SOUL_CANYONS -> SOUL_CANYONS;
            case ICHOR_LAKES -> ICHOR_LAKES;
            case OVERGROWN_FOREST -> OVERGROWN_FOREST;
        };
    }

    @Override
    public List<Biome> getBiomes(WorldInfo worldInfo) {
        return BIOMES;
    }

    private static Biome find(String name, Biome fallback) {
        try {
            return Biome.valueOf(name);
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }
}
