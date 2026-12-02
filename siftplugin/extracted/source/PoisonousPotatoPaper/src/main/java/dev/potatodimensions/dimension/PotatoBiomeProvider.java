package dev.potatodimensions.dimension;

import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.WorldInfo;

import java.util.List;

/** The five custom Potato biomes mapped to the closest registered Bukkit biome keys. */
public final class PotatoBiomeProvider extends BiomeProvider {
    private static final Biome ARBORETUM = find("OLD_GROWTH_BIRCH_FOREST", Biome.FOREST);
    private static final Biome CORRUPTION = find("DARK_FOREST", Biome.DARK_FOREST);
    private static final Biome FIELDS = find("PLAINS", Biome.PLAINS);
    private static final Biome HASH = find("BADLANDS", Biome.DESERT);
    private static final Biome WASTELAND = find("ERODED_BADLANDS", Biome.BADLANDS);
    private static final List<Biome> BIOMES = List.of(ARBORETUM, CORRUPTION, FIELDS, HASH, WASTELAND)
            .stream().distinct().toList();

    @Override
    public Biome getBiome(WorldInfo worldInfo, int x, int y, int z) {
        return switch (PotatoNoise.biome(worldInfo.getSeed(), x, z)) {
            case ARBORETUM -> ARBORETUM;
            case CORRUPTION -> CORRUPTION;
            case FIELDS -> FIELDS;
            case HASH -> HASH;
            case WASTELAND -> WASTELAND;
        };
    }

    @Override public List<Biome> getBiomes(WorldInfo worldInfo) { return BIOMES; }

    private static Biome find(String name, Biome fallback) {
        try { return Biome.valueOf(name); }
        catch (IllegalArgumentException ignored) { return fallback; }
    }
}
