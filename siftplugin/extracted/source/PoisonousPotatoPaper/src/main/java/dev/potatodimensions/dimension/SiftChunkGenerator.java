package dev.potatodimensions.dimension;

import org.bukkit.HeightMap;
import org.bukkit.block.BlockFace;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.block.data.type.Snow;

import java.util.Random;

/**
 * Paper-safe terrain implementation inspired by Mielon's The Sift 2.0.
 * Custom block IDs/models are represented with vanilla blocks; the biome provider supplies
 * the closest Bukkit biome for each custom region because Paper plugins cannot register new biome keys.
 */
public final class SiftChunkGenerator extends ChunkGenerator {
    private static final Material SIFTSLATE = Material.DEEPSLATE;
    private static final Material SOULSHALE = Material.POLISHED_DEEPSLATE;
    private static final Material ICHOR_MARKER = mat("CYAN_GLAZED_TERRACOTTA", Material.PRISMARINE);

    @Override
    public BiomeProvider getDefaultBiomeProvider(WorldInfo worldInfo) {
        return new SiftBiomeProvider();
    }

    @Override public boolean shouldGenerateNoise() { return false; }
    @Override public boolean shouldGenerateSurface() { return false; }
    @Override public boolean shouldGenerateCaves() { return false; }
    @Override public boolean shouldGenerateDecorations() { return false; }
    @Override public boolean shouldGenerateMobs() { return false; }
    @Override public boolean shouldGenerateStructures() { return false; }

    @Override
    public void generateNoise(WorldInfo info, Random random, int chunkX, int chunkZ, ChunkData data) {
        long seed = info.getSeed();
        int minY = data.getMinHeight();
        int maxY = data.getMaxHeight();
        for (int x = 0; x < 16; x++) {
            int wx = chunkX * 16 + x;
            for (int z = 0; z < 16; z++) {
                int wz = chunkZ * 16 + z;
                SiftNoise.SurfaceBiome biome = SiftNoise.surfaceBiome(seed, wx, wz);
                int surface = Math.min(maxY - 8, SiftNoise.surfaceHeight(seed, wx, wz));
                for (int y = minY + 5; y < surface; y++) {
                    Material base;
                    if (y < -20) {
                        base = biome == SiftNoise.SurfaceBiome.CORRUPTED_SIFT
                                ? SOULSHALE : SIFTSLATE;
                    } else {
                        double geology = SiftNoise.noise3(seed ^ 0x6A09E667F3BCC909L,
                                wx * 0.062, y * 0.067, wz * 0.062);
                        base = switch (biome) {
                            case ORGANIC_DESERT -> geology > 0.66 ? Material.SANDSTONE
                                    : geology > 0.30 ? Material.TERRACOTTA : SIFTSLATE;
                            case CORRUPTED_SIFT -> geology > 0.45 ? Material.BLACKSTONE
                                    : geology < -0.28 ? Material.TUFF : SIFTSLATE;
                            case ICHOR_SNOWY_PEAKS -> geology > 0.60 ? Material.PACKED_ICE
                                    : geology < -0.30 ? Material.CALCITE : SIFTSLATE;
                            case SOUL_CANYONS -> geology > 0.55 ? Material.RED_SANDSTONE
                                    : geology < -0.25 ? Material.BONE_BLOCK : SIFTSLATE;
                            case ICHOR_LAKES -> geology > 0.62 ? Material.CLAY
                                    : geology < -0.28 ? Material.CALCITE : SIFTSLATE;
                            case CORAL_FOREST, CORAL_MEADOW -> geology > 0.72 ? Material.CALCITE
                                    : geology < -0.30 ? Material.TUFF : SIFTSLATE;
                            case OVERGROWN_FOREST -> geology > 0.70 ? Material.ROOTED_DIRT
                                    : geology < -0.28 ? Material.MOSS_BLOCK : SIFTSLATE;
                        };
                    }
                    // Siftslate-hosted ores. Deepslate ore variants stand in for the four
                    // Siftslate ores; Ancient Debris is the Siftite ore stand-in because Paper
                    // cannot register custom ore block IDs.
                    if (y < 64 && y > minY + 8 && (base == SIFTSLATE || base == SOULSHALE)) {
                        // Ore fields are clustered rather than isolated single blocks. The first
                        // field controls the vein's footprint; the second makes each vein irregular.
                        double oreField = SiftNoise.noise3(seed ^ 0xA0761D6478BD642FL,
                                wx * 0.073, y * 0.092, wz * 0.073);
                        double oreDetail = SiftNoise.noise3(seed ^ 0xE7037ED1A0B428DBL,
                                wx * 0.19, y * 0.17, wz * 0.19);
                        double ore = oreField * 0.78 + oreDetail * 0.22;
                        if (y < -20 && ore > 0.69) base = Material.ANCIENT_DEBRIS; // Siftite
                        else if (y < 18 && ore > 0.79) base = Material.DEEPSLATE_DIAMOND_ORE;
                        else if (y < 36 && ore > 0.76) base = mat("DEEPSLATE_EMERALD_ORE", Material.DEEPSLATE_DIAMOND_ORE);
                        else if (y < 38 && ore > 0.70) base = Material.DEEPSLATE_LAPIS_ORE; // Charoite
                        else if (y < 58 && ore > 0.62) base = Material.DEEPSLATE_COAL_ORE;
                    }
                    data.setBlock(x, y, z, base);
                }
            }
        }
    }

    @Override
    public void generateSurface(WorldInfo info, Random random, int chunkX, int chunkZ, ChunkData data) {
        long seed = info.getSeed();
        int minY = data.getMinHeight();
        for (int x = 0; x < 16; x++) {
            int wx = chunkX * 16 + x;
            for (int z = 0; z < 16; z++) {
                int wz = chunkZ * 16 + z;
                int y = SiftNoise.surfaceHeight(seed, wx, wz);
                if (y < minY + 10 || y >= data.getMaxHeight() - 8) continue;
                SiftNoise.SurfaceBiome biome = SiftNoise.surfaceBiome(seed, wx, wz);
                switch (biome) {
                    case CORAL_MEADOW -> surfaceLayers(data, x, z, y, mat("PINK_TERRACOTTA", Material.TERRACOTTA),
                            Material.MOSS_BLOCK, Material.ROOTED_DIRT, 3);
                    case CORAL_FOREST -> surfaceLayers(data, x, z, y, Material.MOSS_BLOCK,
                            Material.PODZOL, Material.ROOTED_DIRT, 4);
                    case ORGANIC_DESERT -> surfaceLayers(data, x, z, y, Material.SAND,
                            Material.SANDSTONE, Material.SANDSTONE, 5);
                    case CORRUPTED_SIFT -> surfaceLayers(data, x, z, y,
                            SiftNoise.feature(seed + 9, wx, wz) > 0.2 ? Material.SCULK : Material.BLACKSTONE,
                            SOULSHALE, SIFTSLATE, 5);
                    case ICHOR_SNOWY_PEAKS -> surfaceLayers(data, x, z, y,
                            SiftNoise.feature(seed + 7, wx, wz) > 0.15
                                    ? Material.PACKED_ICE : Material.CALCITE,
                            SiftNoise.feature(seed + 71, wx, wz) > 0.0 ? Material.CALCITE : SIFTSLATE,
                            SIFTSLATE, 5);
                    case SOUL_CANYONS -> surfaceLayers(data, x, z, y,
                            Material.RED_SAND, Material.RED_SANDSTONE, Material.TERRACOTTA, 6);
                    case ICHOR_LAKES -> generateIchorLakeColumn(data, x, z, y, wx, wz, seed);
                    case OVERGROWN_FOREST -> surfaceLayers(data, x, z, y,
                            Material.MOSS_BLOCK, Material.ROOTED_DIRT, Material.PODZOL, 4);
                }
                placeSurfacePlants(data, seed, x, z, wx, wz, y, biome);
            }
        }
        generateSurfaceFeatures(info, chunkX, chunkZ, data);
        generateFloraPatches(info, chunkX, chunkZ, data);
        generateLandmark(info, chunkX, chunkZ, data);
    }

    @Override
    public void generateBedrock(WorldInfo info, Random random, int chunkX, int chunkZ, ChunkData data) {
        long seed = mix(info.getSeed() ^ (((long) chunkX) << 32) ^ (chunkZ & 0xffffffffL));
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            for (int y = data.getMinHeight(); y < data.getMinHeight() + 5; y++) {
                long hash = mix(seed + x * 341873128712L + z * 132897987541L + y * 17L);
                if (y == data.getMinHeight() || Math.floorMod(hash, 5) >= y - data.getMinHeight()) {
                    data.setBlock(x, y, z, Material.BEDROCK);
                }
            }
        }
    }

    @Override
    public void generateCaves(WorldInfo info, Random random, int chunkX, int chunkZ, ChunkData data) {
        long seed = info.getSeed();
        int minY = data.getMinHeight() + 8;
        for (int x = 0; x < 16; x++) {
            int wx = chunkX * 16 + x;
            for (int z = 0; z < 16; z++) {
                int wz = chunkZ * 16 + z;
                int surface = SiftNoise.surfaceHeight(seed, wx, wz) - 10;
                int top = Math.min(68, Math.min(surface, data.getMaxHeight() - 2));
                for (int y = minY; y < top; y++) {
                    if (y < -54) continue;
                    double cave = SiftNoise.caveCarve(seed, wx, y, wz);
                    if (cave > 0.55) {
                        data.setBlock(x, y, z, y < -43 && cave > 0.78 ? Material.LAVA : Material.AIR);
                    }
                }
            }
        }
        generateCaveBiomes(data, info.getSeed(), chunkX, chunkZ);
        generateCaveDecorations(data, info.getSeed(), chunkX, chunkZ);
        generateSculkersLair(data, info.getSeed(), chunkX, chunkZ);
    }

    @Override
    public int getBaseHeight(WorldInfo info, Random random, int x, int z, HeightMap heightMap) {
        return SiftNoise.surfaceHeight(info.getSeed(), x, z) - 1;
    }

    @Override
    public boolean canSpawn(World world, int x, int z) {
        int y = SiftNoise.surfaceHeight(world.getSeed(), x, z) + 1;
        return y > world.getMinHeight() && y < world.getMaxHeight() - 2;
    }

    private void surfaceLayers(ChunkData data, int x, int z, int y,
                               Material top, Material second, Material third, int depth) {
        data.setBlock(x, y, z, top);
        for (int d = 1; d <= depth; d++) {
            data.setBlock(x, y - d, z, d <= 2 ? second : third);
        }
    }

    private void generateIchorLakeColumn(ChunkData data, int x, int z, int y, int wx, int wz, long seed) {
        // Ichor is represented by water over a distinct marker block. The plugin recognises this
        // exact floor marker for its exposure, bottle, and bucket mechanics.
        boolean pool = y < 69 || SiftNoise.feature(seed + 0x1A2B3C4DL, wx, wz) > -0.12;
        if (!pool) {
            surfaceLayers(data, x, z, y, Material.CLAY, Material.CALCITE, SIFTSLATE, 4);
            return;
        }
        int waterTop = Math.max(y, 66);
        data.setBlock(x, y - 1, z, ICHOR_MARKER);
        data.setBlock(x, y - 2, z, Material.CLAY);
        data.setBlock(x, y - 3, z, SIFTSLATE);
        for (int level = y; level <= waterTop && level < data.getMaxHeight(); level++) {
            data.setBlock(x, level, z, Material.WATER);
        }
    }

    private void placeSurfacePlants(ChunkData data, long seed, int x, int z, int wx, int wz, int y,
                                    SiftNoise.SurfaceBiome biome) {
        if (y + 2 >= data.getMaxHeight()) return;
        double chance = SiftNoise.feature(seed + 0x7F4A7C15L, wx, wz);
        Material topPlant = null;
        switch (biome) {
            case ORGANIC_DESERT -> {
                if (chance > 0.84) topPlant = Material.DEAD_BUSH;
            }
            case CORRUPTED_SIFT -> {
                if (chance > 0.91) topPlant = mat("SCULK_SENSOR", Material.SCULK);
                else if (chance > 0.76) topPlant = mat("CRIMSON_ROOTS", Material.DEAD_BUSH);
            }
            case ICHOR_SNOWY_PEAKS -> {
                if (chance > 0.82) {
                    BlockData layerData = Material.SNOW.createBlockData();
                    if (layerData instanceof Snow snowLayer) {
                        snowLayer.setLayers(Math.floorMod((long) (chance * 10000), 2) + 1);
                        data.setBlock(x, y + 1, z, snowLayer);
                    }
                }
            }
            case ICHOR_LAKES -> {
                if (chance > 0.72 && data.getType(x, y, z) == Material.WATER) {
                    topPlant = mat("SEAGRASS", Material.KELP);
                }
            }
            case CORAL_MEADOW -> {
                if (chance > 0.88) topPlant = mat("PINK_PETALS", Material.POPPY);
                else if (chance > 0.76) topPlant = mat("YELLOW_TULIP", Material.DANDELION);
            }
            case CORAL_FOREST -> {
                if (chance > 0.91) topPlant = mat("BIG_DRIPLEAF", Material.FERN);
                else if (chance > 0.79) topPlant = Material.FERN;
            }
            case SOUL_CANYONS -> {
                if (chance > 0.90) topPlant = mat("POINTED_DRIPSTONE", Material.DEAD_BUSH);
                else if (chance > 0.81) topPlant = mat("CRIMSON_ROOTS", Material.DEAD_BUSH);
            }
            case OVERGROWN_FOREST -> {
                if (chance > 0.94) topPlant = mat("BIG_DRIPLEAF", Material.FERN);
                else if (chance > 0.84) topPlant = mat("AZALEA", Material.FERN);
                else if (chance > 0.73) topPlant = Material.FERN;
            }
        }
        if (topPlant == null || data.getType(x, y + 1, z) != Material.AIR) return;
        if (topPlant == Material.PINK_PETALS || topPlant == Material.YELLOW_TULIP) {
            data.setBlock(x, y, z, Material.MOSS_BLOCK);
        } else if (topPlant == Material.CRIMSON_ROOTS || topPlant == Material.WARPED_ROOTS) {
            data.setBlock(x, y, z, Material.SOUL_SOIL);
        } else if (topPlant == Material.POINTED_DRIPSTONE) {
            data.setBlock(x, y, z, Material.CALCITE);
        }
        data.setBlock(x, y + 1, z, topPlant);
        if (topPlant == Material.BAMBOO) data.setBlock(x, y + 2, z, Material.AIR);
    }

    private void generateSurfaceFeatures(WorldInfo info, int chunkX, int chunkZ, ChunkData data) {
        long seed = info.getSeed();
        int cx = 5 + Math.floorMod((int) mix(seed + chunkX * 31L + chunkZ * 17L), 6);
        int cz = 5 + Math.floorMod((int) mix(seed + chunkX * 71L + chunkZ * 43L), 6);
        int wx = chunkX * 16 + cx;
        int wz = chunkZ * 16 + cz;
        int y = SiftNoise.surfaceHeight(seed, wx, wz) + 1;
        if (y + 18 >= data.getMaxHeight()) return;
        SiftNoise.SurfaceBiome biome = SiftNoise.surfaceBiome(seed, wx, wz);
        long featureRoll = mix(seed ^ ((long) chunkX * 0x9E3779B97F4A7C15L) ^ ((long) chunkZ * 0xC2B2AE3D27D4EB4FL));

        switch (biome) {
            case CORAL_MEADOW -> {
                if (Math.floorMod(featureRoll, 4) == 0) buildCoralCluster(data, cx, cz, y);
            }
            case CORAL_FOREST -> {
                if (Math.floorMod(featureRoll, 3) == 0) buildWillowTree(data, cx, cz, y, featureRoll);
                else if (Math.floorMod(featureRoll, 5) == 0) buildCoralCluster(data, cx, cz, y);
            }
            case ORGANIC_DESERT -> {
                if (Math.floorMod(featureRoll, 3) == 0) buildRibFossil(data, 8, 8, y, featureRoll);
            }
            case CORRUPTED_SIFT -> {
                if (Math.floorMod(featureRoll, 3) == 0) buildSculkGrowth(data, cx, cz, y);
            }
            case ICHOR_SNOWY_PEAKS -> {
                if (Math.floorMod(featureRoll, 5) == 0) buildIchorSpring(data, cx, cz, y);
            }
            case SOUL_CANYONS -> {
                if (Math.floorMod(featureRoll, 3) == 0) buildCliffArch(data, 8, 8, y);
            }
            case ICHOR_LAKES -> {
                if (Math.floorMod(featureRoll, 4) == 0) buildIchorSpring(data, cx, cz, y);
            }
            case OVERGROWN_FOREST -> {
                if (Math.floorMod(featureRoll, 2) == 0) buildWillowTree(data, cx, cz, y, featureRoll);
            }
        }
    }

    /** Adds clustered species and small vegetation structures across each surface region. */
    private void generateFloraPatches(WorldInfo info, int chunkX, int chunkZ, ChunkData data) {
        long seed = info.getSeed();
        for (int attempt = 0; attempt < 18; attempt++) {
            long key = mix(seed ^ ((long) chunkX * 0x9E3779B97F4A7C15L)
                    ^ ((long) chunkZ * 0xC2B2AE3D27D4EB4FL) ^ attempt * 0x165667B19E3779F9L);
            int x = 2 + Math.floorMod((int) key, 12);
            int z = 2 + Math.floorMod((int) (key >>> 20), 12);
            int wx = chunkX * 16 + x, wz = chunkZ * 16 + z;
            int y = SiftNoise.surfaceHeight(seed, wx, wz);
            if (y < data.getMinHeight() + 2 || y + 5 >= data.getMaxHeight()) continue;
            SiftNoise.SurfaceBiome biome = SiftNoise.surfaceBiome(seed, wx, wz);
            boolean ichorWater = biome == SiftNoise.SurfaceBiome.ICHOR_LAKES
                    && data.getType(x, y, z) == Material.WATER;
            if (ichorWater) {
                while (y + 1 < data.getMaxHeight() && data.getType(x, y + 1, z) == Material.WATER) y++;
            }
            if ((!data.getType(x, y, z).isSolid() && !ichorWater)
                    || data.getType(x, y + 1, z) != Material.AIR) continue;
            switch (biome) {
                case CORAL_MEADOW -> buildCoralPlantPatch(data, x, z, y, key);
                case CORAL_FOREST -> buildCoralForestUnderstory(data, x, z, y, key);
                case ORGANIC_DESERT -> {
                    if (Math.floorMod(key, 5) == 0) data.setBlock(x, y + 1, z, Material.DEAD_BUSH);
                }
                case CORRUPTED_SIFT -> buildHealthySculkPatch(data, x, z, y, key);
                case ICHOR_SNOWY_PEAKS -> buildIchorSnowPatch(data, x, z, y, key);
                case SOUL_CANYONS -> buildSiftslateGrowth(data, x, z, y, key);
                case ICHOR_LAKES -> buildIchorShorePlants(data, x, z, y, key);
                case OVERGROWN_FOREST -> buildOvergrownPatch(data, x, z, y, key);
            }
        }
    }

    private void buildCoralPlantPatch(ChunkData data, int x, int z, int y, long key) {
        data.setBlock(x, y, z, Material.MOSS_BLOCK);
        Material flower = Math.floorMod(key, 3) == 0
                ? mat("PINK_PETALS", Material.POPPY) : mat("YELLOW_TULIP", Material.DANDELION);
        data.setBlock(x, y + 1, z, flower);
        if (Math.floorMod(key >>> 8, 3) == 0 && x + 1 < 15) {
            data.setBlock(x + 1, y, z, Material.MOSS_BLOCK);
            data.setBlock(x + 1, y + 1, z, mat("PINK_PETALS", Material.POPPY));
        }
        if (Math.floorMod(key >>> 16, 5) == 0 && z > 1) {
            data.setBlock(x, y + 1, z - 1, mat("FERN", Material.SHORT_GRASS));
        }
    }

    private void buildCoralForestUnderstory(ChunkData data, int x, int z, int y, long key) {
        Material ground = Math.floorMod(key, 3) == 0 ? mat("ROOTED_DIRT", Material.DIRT) : Material.MOSS_BLOCK;
        data.setBlock(x, y, z, ground);
        if (Math.floorMod(key >>> 8, 4) == 0) {
            data.setBlock(x, y + 1, z, mat("BIG_DRIPLEAF", Material.FERN));
        } else if (Math.floorMod(key >>> 12, 3) == 0) {
            data.setBlock(x, y + 1, z, mat("SMALL_DRIPLEAF", Material.FERN));
        } else {
            data.setBlock(x, y + 1, z, mat("FERN", Material.SHORT_GRASS));
        }
        if (Math.floorMod(key >>> 18, 5) == 0 && x > 1 && z > 1) {
            data.setBlock(x - 1, y + 1, z - 1, mat("MOSS_CARPET", Material.MOSS_BLOCK));
        }
    }

    private void buildHealthySculkPatch(ChunkData data, int x, int z, int y, long key) {
        data.setBlock(x, y, z, Material.SCULK); // Dry Healthy Sculk analogue
        if (Math.floorMod(key >>> 5, 3) == 0) {
            data.setBlock(x, y + 1, z, Material.SCULK_CATALYST); // Healthy Sculk
        }
        if (x + 1 < 15) data.setBlock(x + 1, y, z, Material.SCULK);
        if (z + 1 < 15) data.setBlock(x, y, z + 1, Material.SCULK);
        if (Math.floorMod(key >>> 8, 2) == 0 && x > 1) {
            data.setBlock(x - 1, y + 1, z, mat("SCULK_VEIN", Material.SCULK)); // Healthy sprouts
        }
        if (Math.floorMod(key >>> 12, 4) == 0 && z > 1) {
            data.setBlock(x, y + 1, z - 1, Material.SCULK_SENSOR); // Dry growth
        }
        if (Math.floorMod(key >>> 17, 3) == 0 && x > 1 && z > 1) {
            data.setBlock(x - 1, y, z - 1, Material.SOUL_SOIL);
            data.setBlock(x - 1, y + 1, z - 1, mat("WARPED_ROOTS", Material.DEAD_BUSH)); // Dry sprouts
        }
    }

    private void buildIchorSnowPatch(ChunkData data, int x, int z, int y, long key) {
        // Vanilla snow layers stand in for the mod's translucent Ichor Snow; cap the feature at
        // two layers as in the reference mod rather than building deep snow drifts.
        // The original Ichor Snow accumulates up to two layers. Vanilla Snow block-data
        // provides the closest Paper-compatible visual and can be harvested as the tagged item.
        BlockData layerData = Material.SNOW.createBlockData();
        if (layerData instanceof Snow snowLayer) {
            snowLayer.setLayers(Math.floorMod(key >>> 8, 2) + 1);
            data.setBlock(x, y + 1, z, snowLayer);
        }
        if (x + 1 < 15 && Math.floorMod(key >>> 12, 4) == 0) {
            BlockData sideLayer = Material.SNOW.createBlockData();
            if (sideLayer instanceof Snow sideSnow) {
                sideSnow.setLayers(1);
                data.setBlock(x + 1, y + 1, z, sideSnow);
            }
        }
        if (z + 1 < 15 && Math.floorMod(key >>> 16, 4) == 0) {
            BlockData sideLayer = Material.SNOW.createBlockData();
            if (sideLayer instanceof Snow sideSnow) {
                sideSnow.setLayers(2);
                data.setBlock(x, y + 1, z + 1, sideSnow);
            }
        }
        if (Math.floorMod(key >>> 20, 7) == 0 && x > 1) data.setBlock(x - 1, y, z, Material.BLUE_ICE);
    }

    private void buildSiftslateGrowth(ChunkData data, int x, int z, int y, long key) {
        // Nether-root analogues require a compatible substrate; Soul Soil keeps these patches
        // from being silently discarded by block support checks on the red-sand canyon floor.
        data.setBlock(x, y, z, Material.SOUL_SOIL);
        data.setBlock(x, y + 1, z, mat("CRIMSON_ROOTS", Material.DEAD_BUSH));
        if (Math.floorMod(key >>> 8, 3) == 0 && x + 1 < 15) {
            data.setBlock(x + 1, y, z, Material.SOUL_SOIL);
            data.setBlock(x + 1, y + 1, z, mat("WARPED_ROOTS", Material.DEAD_BUSH));
        }
        if (Math.floorMod(key >>> 12, 4) == 0 && z + 1 < 15) {
            data.setBlock(x, y, z + 1, Material.CALCITE);
            data.setBlock(x, y + 1, z + 1, mat("POINTED_DRIPSTONE", Material.DEAD_BUSH));
        }
    }

    private void buildIchorShorePlants(ChunkData data, int x, int z, int y, long key) {
        if (data.getType(x, y, z) == Material.WATER) {
            data.setBlock(x, y + 1, z, mat("LILY_PAD", Material.SEAGRASS));
            if (Math.floorMod(key >>> 8, 4) == 0 && x + 1 < 15) {
                data.setBlock(x + 1, y, z, mat("SEAGRASS", Material.KELP));
            }
        } else {
            data.setBlock(x, y + 1, z, mat("HANGING_ROOTS", Material.FERN));
        }
    }

    private void buildOvergrownPatch(ChunkData data, int x, int z, int y, long key) {
        // All of the mod's named plant types have a natural home in the Sift generator. These
        // are vanilla-backed Paper stand-ins, but harvesting them returns their own tagged item.
        int choice = Math.floorMod((int) (key >>> 9), 10);
        Material plant = switch (choice) {
            case 0 -> mat("PINK_PETALS", Material.POPPY);             // Overgrown Chard
            case 1 -> mat("FERN", Material.SHORT_GRASS);               // Overgrown Fronds
            case 2 -> mat("BAMBOO", Material.SUGAR_CANE);              // Overgrown Stalks
            case 3 -> mat("BIG_DRIPLEAF", Material.FERN);              // Overgrown Lotus
            case 4 -> mat("MOSS_CARPET", Material.MOSS_BLOCK);         // Siftslate Hanging Roots
            case 5 -> mat("POINTED_DRIPSTONE", Material.DEAD_BUSH);    // Siftslate Stalks
            case 6 -> mat("YELLOW_TULIP", Material.DANDELION);         // Sunburst Plant
            case 7 -> mat("AZALEA", Material.FERN);                    // Whisperbloom
            case 8 -> mat("WITHER_ROSE", Material.POPPY);              // Sculkflower
            default -> mat("MANGROVE_PROPAGULE", Material.SPRUCE_SAPLING);
        };
        if (choice == 5) {
            data.setBlock(x, y, z, Material.CALCITE);
        }
        if (choice == 8) {
            // Wither Rose is the closest built-in sculkflower analogue; Soul Soil avoids
            // unsupported placement variants and makes the patch visually read as corrupted.
            data.setBlock(x, y, z, Material.SOUL_SOIL);
        }
        data.setBlock(x, y + 1, z, plant);
        if (plant == Material.BAMBOO && y + 2 < data.getMaxHeight()) {
            data.setBlock(x, y + 2, z, Material.BAMBOO);
        }
        if (Math.floorMod(key >>> 18, 7) == 0 && x > 1 && z > 1) {
            data.setBlock(x - 1, y + 1, z - 1, mat("PINK_PETALS", Material.PINK_TULIP));
        }
    }

    private void buildCoralCluster(ChunkData data, int x, int z, int y) {
        Material[] coral = {Material.TUBE_CORAL_BLOCK, Material.BRAIN_CORAL_BLOCK,
                Material.BUBBLE_CORAL_BLOCK, Material.FIRE_CORAL_BLOCK, Material.HORN_CORAL_BLOCK};
        for (int i = 0; i < coral.length; i++) {
            int dx = (i % 3) - 1;
            int dz = (i / 3) - 1;
            data.setBlock(x + dx, y, z + dz, coral[i]);
            if (i % 2 == 0) data.setBlock(x + dx, y + 1, z + dz, Material.TUBE_CORAL_FAN);
        }
        data.setBlock(x, y, z, Material.MOSS_BLOCK);
        data.setBlock(x, y + 1, z, mat("PINK_PETALS", Material.PINK_TULIP));
    }

    private void buildWillowTree(ChunkData data, int x, int z, int y, long key) {
        Material log = mat("MANGROVE_LOG", Material.CHERRY_LOG);
        Material leaves = mat("MANGROVE_LEAVES", Material.CHERRY_LEAVES);
        int height = 7 + Math.floorMod((int) key, 4);
        for (int h = 0; h < height; h++) data.setBlock(x, y + h, z, log);
        int crownY = y + height - 1;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            int radius = Math.abs(dx) + Math.abs(dz);
            if (radius > 4) continue;
            data.setBlock(x + dx, crownY, z + dz, leaves);
            if (radius <= 2) data.setBlock(x + dx, crownY + 1, z + dz, leaves);
        }
        for (int[] branch : new int[][]{{-2, 0}, {2, 0}, {0, -2}, {0, 2}}) {
            for (int h = 0; h < 3; h++) data.setBlock(x + branch[0], crownY - h, z + branch[1], leaves);
        }
        // Overgrown Willow-like buttress roots and hanging root curtains.
        Material roots = mat("MANGROVE_ROOTS", Material.ROOTED_DIRT);
        for (int[] root : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
            data.setBlock(x + root[0], y, z + root[1], roots);
            if (root[0] != 0) data.setBlock(x + root[0], crownY - 1, z + root[1], mat("HANGING_ROOTS", Material.VINE));
        }
        // Trailing vine strands are separate tagged Overgrown Willow flora items.
        placeWillowVine(data, x - 2, crownY - 2, z, BlockFace.EAST);
        placeWillowVine(data, x + 2, crownY - 2, z, BlockFace.WEST);
        placeWillowVine(data, x, crownY - 2, z - 2, BlockFace.SOUTH);
        placeWillowVine(data, x, crownY - 2, z + 2, BlockFace.NORTH);
        if (Math.floorMod(key >>> 12, 3) == 0) {
            data.setBlock(x + 2, y, z + 1, mat("MANGROVE_ROOTS", Material.ROOTED_DIRT));
            data.setBlock(x + 2, y + 1, z + 1, mat("MANGROVE_PROPAGULE", Material.SPRUCE_SAPLING));
        }
    }

    private void placeWillowVine(ChunkData data, int x, int y, int z, BlockFace face) {
        BlockData vineData = Material.VINE.createBlockData();
        if (vineData instanceof MultipleFacing vine) {
            vine.setFace(face, true);
            data.setBlock(x, y, z, vine);
        }
    }

    private void buildRibFossil(ChunkData data, int x, int z, int y, long key) {
        int span = 5 + Math.floorMod((int) (key >>> 8), 3);
        for (int dx = -span; dx <= span; dx++) {
            int rise = Math.max(0, 5 - Math.abs(dx));
            data.setBlock(x + dx, y + rise, z, Material.BONE_BLOCK);
            if (Math.abs(dx) < span) data.setBlock(x + dx, y + rise - 1, z, Material.BONE_BLOCK);
            if (Math.abs(dx) % 2 == 0) data.setBlock(x + dx, y + rise, z + 1, Material.BONE_BLOCK);
        }
        data.setBlock(x - span, y + 1, z, Material.BONE_BLOCK);
        data.setBlock(x + span, y + 1, z, Material.BONE_BLOCK);
    }

    private void buildSculkGrowth(ChunkData data, int x, int z, int y) {
        data.setBlock(x, y, z, Material.SCULK_CATALYST);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if (Math.abs(dx) + Math.abs(dz) <= 3) data.setBlock(x + dx, y, z + dz, Material.SCULK);
        }
        data.setBlock(x, y + 1, z, Material.SCULK_SENSOR);
        data.setBlock(x + 1, y + 1, z, mat("SCULK_VEIN", Material.SCULK));
    }

    private void buildIchorSpring(ChunkData data, int x, int z, int y) {
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            int dist = dx * dx + dz * dz;
            if (dist <= 6) {
                data.setBlock(x + dx, y - 1, z + dz, ICHOR_MARKER);
                data.setBlock(x + dx, y, z + dz, Material.WATER);
            }
        }
        data.setBlock(x, y - 2, z, Material.CALCITE);
        data.setBlock(x, y + 1, z, Material.POINTED_DRIPSTONE);
    }

    private void buildCliffArch(ChunkData data, int x, int z, int y) {
        for (int h = 0; h <= 6; h++) {
            int curve = Math.max(0, 4 - Math.abs(h - 3));
            data.setBlock(x - 4 + curve, y + h, z, Material.RED_SANDSTONE);
            data.setBlock(x + 4 - curve, y + h, z, Material.RED_SANDSTONE);
        }
        for (int dx = -4; dx <= 4; dx++) {
            int curve = Math.max(0, 4 - Math.abs(dx));
            data.setBlock(x + dx, y + 6 + curve / 2, z, Material.RED_SANDSTONE);
        }
    }

    private void generateCaveBiomes(ChunkData data, long seed, int chunkX, int chunkZ) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            int wx = chunkX * 16 + x, wz = chunkZ * 16 + z;
            for (int y = -52; y < 45; y += 4) {
                if (y < data.getMinHeight() + 2 || y >= data.getMaxHeight() - 2) continue;
                if (data.getType(x, y, z) != Material.AIR) continue;
                SiftNoise.CaveBiome cave = SiftNoise.caveBiome(seed, wx, y, wz);
                if (cave == SiftNoise.CaveBiome.SNIFFER_CAVES) {
                    if (data.getType(x, y - 1, z).isSolid() && SiftNoise.feature(seed + y, wx, wz) > 0.2) {
                        boolean deepSoulshale = SiftNoise.isSoulshalePocket(seed, wx, y, wz);
                        data.setBlock(x, y - 1, z, deepSoulshale ? SOULSHALE : Material.MOSS_BLOCK);
                        if (deepSoulshale) {
                            data.setBlock(x, y + 1, z, Material.SCULK_SENSOR);
                        } else {
                            data.setBlock(x, y + 1, z, mat("GLOW_LICHEN", Material.VINE));
                        }
                    }
                }
            }
        }
    }

    private void generateCaveDecorations(ChunkData data, long seed, int chunkX, int chunkZ) {
        for (int attempt = 0; attempt < 12; attempt++) {
            long key = mix(seed + chunkX * 0x9E3779B9L + chunkZ * 0xC2B2AE35L + attempt * 0x165667B1L);
            int x = 2 + Math.floorMod((int) key, 12);
            int z = 2 + Math.floorMod((int) (key >>> 16), 12);
            int y = -44 + Math.floorMod((int) (key >>> 32), 74);
            if (y <= data.getMinHeight() + 3 || y >= data.getMaxHeight() - 5) continue;
            if (data.getType(x, y, z) != Material.AIR || !data.getType(x, y - 1, z).isSolid()) continue;
            SiftNoise.CaveBiome cave = SiftNoise.caveBiome(seed, chunkX * 16 + x, y, chunkZ * 16 + z);
            if (cave == SiftNoise.CaveBiome.ICHOR_CAVES) {
                data.setBlock(x, y - 1, z, ICHOR_MARKER);
                data.setBlock(x, y, z, Material.WATER);
                if (x + 1 < 15 && data.getType(x + 1, y - 1, z).isSolid()) {
                    data.setBlock(x + 1, y - 1, z, ICHOR_MARKER);
                    data.setBlock(x + 1, y, z, Material.WATER);
                }
                if (data.getType(x, y + 2, z).isSolid()) {
                    data.setBlock(x, y + 1, z, mat("POINTED_DRIPSTONE", Material.CALCITE));
                }
                if (Math.floorMod(key >>> 8, 3) == 0 && z + 1 < 15) {
                    data.setBlock(x, y - 1, z + 1, Material.CLAY);
                    data.setBlock(x, y, z + 1, Material.WATER);
                }
            } else if (cave == SiftNoise.CaveBiome.SNIFFER_CAVES
                    && SiftNoise.isSoulshalePocket(seed, chunkX * 16 + x, y, chunkZ * 16 + z)) {
                data.setBlock(x, y - 1, z, SOULSHALE);
                data.setBlock(x, y, z, Material.SCULK_SENSOR);
                if (x + 1 < 15) data.setBlock(x + 1, y - 1, z, Material.SCULK);
                if (Math.floorMod(key >>> 8, 3) == 0 && z > 1) {
                    data.setBlock(x, y + 1, z - 1, Material.SCULK_CATALYST);
                }
            } else {
                data.setBlock(x, y - 1, z, Material.MOSS_BLOCK);
                Material groundPlant = Math.floorMod(key >>> 8, 4) == 0
                        ? mat("SMALL_DRIPLEAF", Material.FERN)
                        : Math.floorMod(key >>> 12, 4) == 0 ? mat("FERN", Material.SHORT_GRASS)
                        : Math.floorMod(key >>> 16, 4) == 0 ? mat("SCULK_VEIN", Material.MOSS_CARPET)
                        : mat("MOSS_CARPET", Material.MOSS_BLOCK);
                data.setBlock(x, y, z, groundPlant);
                if (x + 1 < 15 && Math.floorMod(key >>> 20, 3) == 0) {
                    data.setBlock(x + 1, y - 1, z, Material.ROOTED_DIRT);
                    data.setBlock(x + 1, y, z, mat("HANGING_ROOTS", Material.VINE));
                }
                if (data.getType(x, y + 3, z).isSolid()) {
                    data.setBlock(x, y + 2, z, mat("HANGING_ROOTS", Material.VINE));
                }
            }
        }
    }

    public record LairSite(int localX, int localZ, int worldX, int worldY, int worldZ) { }

    public static LairSite lairForChunk(long seed, int chunkX, int chunkZ) {
        long key = mix(seed ^ ((long) chunkX * 0xD6E8FEB86659FD93L)
                ^ ((long) chunkZ * 0xA5A3564E27F8862BL));
        if (Math.floorMod(key, 4096) != 0) return null;
        int lx = 5 + Math.floorMod((int) (key >>> 8), 6);
        int lz = 5 + Math.floorMod((int) (key >>> 16), 6);
        int wx = chunkX * 16 + lx, wz = chunkZ * 16 + lz;
        return new LairSite(lx, lz, wx, -28, wz);
    }

    private void generateSculkersLair(ChunkData data, long seed, int chunkX, int chunkZ) {
        LairSite lair = lairForChunk(seed, chunkX, chunkZ);
        if (lair == null) return;
        int cx = lair.localX(), cz = lair.localZ(), cy = lair.worldY();
        if (cy < data.getMinHeight() + 12 || cy + 12 >= data.getMaxHeight()) return;
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            for (int dy = -2; dy <= 5; dy++) {
                int x = cx + dx, y = cy + dy, z = cz + dz;
                if (Math.abs(dx) == 4 || Math.abs(dz) == 4 || dy == -2 || dy == 5) {
                    data.setBlock(x, y, z, Math.abs(dx) == 4 || Math.abs(dz) == 4
                            ? SOULSHALE : Material.SCULK);
                } else {
                    data.setBlock(x, y, z, Material.AIR);
                }
            }
        }
        // The lair contains the incomplete Monarch altar. Players place a Sculkflower to awaken it.
        data.setBlock(cx, cy, cz, Material.SCULK_CATALYST); // Royal Sculk stand-in
        data.setBlock(cx, cy + 1, cz, Material.AIR);
        for (int[] offset : new int[][]{{-2, 0}, {2, 0}, {0, -2}, {0, 2}}) {
            data.setBlock(cx + offset[0], cy - 1, cz + offset[1], Material.SOUL_SOIL);
        }
        for (int[] offset : new int[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
            data.setBlock(cx + offset[0], cy - 1, cz + offset[1], SOULSHALE);
        }
        data.setBlock(cx + 1, cy, cz, ICHOR_MARKER);
        data.setBlock(cx + 1, cy + 1, cz, Material.WATER);
        data.setBlock(cx, cy + 1, cz + 3, Material.CHEST);
        for (int dx : new int[]{-2, 2}) for (int dz : new int[]{-2, 2}) {
            data.setBlock(cx + dx, cy, cz + dz, Material.SCULK_SENSOR);
        }
    }

    public record Landmark(int type, int localX, int localZ, int worldX, int worldY, int worldZ) { }

    /** 0 camp, 1 Ichor dome, 2 Soulshale shelter, 3 Soulshale tower, 4 abandoned portal. */
    public static Landmark landmarkForChunk(long seed, int chunkX, int chunkZ) {
        long key = mix(seed ^ ((long) chunkX * 0x9E3779B97F4A7C15L) ^ ((long) chunkZ * 0xC2B2AE3D27D4EB4FL));
        int roll = Math.floorMod((int) key, 1000);
        if (roll > 5) return null;
        int lx = 6 + Math.floorMod((int) (key >>> 8), 4);
        int lz = 6 + Math.floorMod((int) (key >>> 16), 4);
        int wx = chunkX * 16 + lx, wz = chunkZ * 16 + lz;
        int type = roll == 0 ? 0 : roll == 1 ? 1 : roll == 2 ? 2 : roll == 3 ? 3 : 4;
        int surface = SiftNoise.surfaceHeight(seed, wx, wz);
        return new Landmark(type, lx, lz, wx, surface + 1, wz);
    }

    private void generateLandmark(WorldInfo info, int chunkX, int chunkZ, ChunkData data) {
        Landmark landmark = landmarkForChunk(info.getSeed(), chunkX, chunkZ);
        if (landmark == null || landmark.worldY() + 16 >= data.getMaxHeight()) return;
        switch (landmark.type()) {
            case 0 -> buildAbandonedCamp(data, landmark.localX(), landmark.localZ(), landmark.worldY());
            case 1 -> buildIchorDome(data, landmark.localX(), landmark.localZ(), landmark.worldY());
            case 2 -> buildSoulshaleShelter(data, landmark.localX(), landmark.localZ(), landmark.worldY());
            case 3 -> buildSoulshaleTower(data, landmark.localX(), landmark.localZ(), landmark.worldY());
            case 4 -> buildAbandonedPortal(data, landmark.localX(), landmark.localZ(), landmark.worldY());
            default -> { }
        }
    }

    private void buildAbandonedCamp(ChunkData data, int x, int z, int y) {
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            if (Math.abs(dx) == 3 || Math.abs(dz) == 3) data.setBlock(x + dx, y, z + dz, Material.COBBLESTONE);
        }
        data.setBlock(x - 2, y + 1, z - 1, Material.WHITE_WOOL);
        data.setBlock(x - 1, y + 1, z - 1, Material.WHITE_WOOL);
        data.setBlock(x - 2, y + 1, z, Material.WHITE_WOOL);
        data.setBlock(x - 1, y + 1, z, Material.WHITE_WOOL);
        data.setBlock(x + 2, y + 1, z + 1, Material.CAMPFIRE);
        data.setBlock(x, y + 1, z, Material.CHEST);
        data.setBlock(x + 1, y + 1, z - 2, Material.BARREL);
        data.setBlock(x - 3, y + 1, z + 2, Material.OAK_FENCE);
        data.setBlock(x + 3, y + 1, z + 2, Material.OAK_FENCE);
        data.setBlock(x, y + 1, z + 3, Material.LANTERN);
    }

    private void buildIchorDome(ChunkData data, int x, int z, int y) {
        Material glass = mat("CYAN_STAINED_GLASS", Material.LIGHT_BLUE_STAINED_GLASS);
        for (int dy = 0; dy <= 6; dy++) {
            int radius = dy <= 2 ? 4 : dy <= 4 ? 3 : dy == 5 ? 2 : 1;
            for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz <= radius * radius + 1) {
                    if (dy == 0) data.setBlock(x + dx, y + dy, z + dz, Material.CALCITE);
                    else if (Math.abs(dx) == radius || Math.abs(dz) == radius || dy == 6) {
                        data.setBlock(x + dx, y + dy, z + dz, glass);
                    }
                }
            }
        }
        data.setBlock(x, y + 1, z, ICHOR_MARKER);
        data.setBlock(x, y + 2, z, Material.WATER);
        data.setBlock(x, y + 3, z, Material.WATER);
        data.setBlock(x, y + 1, z + 1, Material.CHEST);
        data.setBlock(x - 2, y + 1, z, Material.SEA_LANTERN);
        data.setBlock(x + 2, y + 1, z, Material.SEA_LANTERN);
    }

    private void buildSoulshaleShelter(ChunkData data, int x, int z, int y) {
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            data.setBlock(x + dx, y, z + dz, SOULSHALE);
            if (Math.abs(dx) == 3 || Math.abs(dz) == 3) {
                for (int dy = 1; dy <= 3; dy++) data.setBlock(x + dx, y + dy, z + dz, SOULSHALE);
            }
        }
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if (Math.abs(dx) == 2 || Math.abs(dz) == 2) data.setBlock(x + dx, y + 4, z + dz, Material.POLISHED_BLACKSTONE_BRICKS);
        }
        data.setBlock(x, y + 1, z, Material.CHEST);
        data.setBlock(x, y + 1, z - 3, Material.SOUL_LANTERN);
        data.setBlock(x, y + 1, z + 3, Material.SOUL_LANTERN);
    }

    private void buildSoulshaleTower(ChunkData data, int x, int z, int y) {
        for (int dy = 0; dy <= 12; dy++) {
            int radius = dy < 8 ? 2 : dy < 11 ? 1 : 0;
            for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                if (Math.abs(dx) == radius || Math.abs(dz) == radius || dy == 0) {
                    data.setBlock(x + dx, y + dy, z + dz,
                            dy % 3 == 0 ? Material.CHISELED_POLISHED_BLACKSTONE : SOULSHALE);
                }
            }
        }
        data.setBlock(x, y + 1, z, Material.CHEST);
        data.setBlock(x, y + 13, z, Material.SOUL_LANTERN);
    }

    private void buildAbandonedPortal(ChunkData data, int x, int z, int y) {
        for (int dy = 0; dy <= 5; dy++) {
            data.setBlock(x - 2, y + dy, z, Material.OBSIDIAN);
            data.setBlock(x + 2, y + dy, z, Material.OBSIDIAN);
        }
        for (int dx = -2; dx <= 2; dx++) {
            data.setBlock(x + dx, y, z, Material.OBSIDIAN);
            data.setBlock(x + dx, y + 5, z, Material.OBSIDIAN);
        }
        data.setBlock(x - 1, y + 1, z, Material.CRYING_OBSIDIAN);
        data.setBlock(x + 1, y + 4, z, Material.CRYING_OBSIDIAN);
        data.setBlock(x, y + 1, z + 2, Material.CHEST);
        data.setBlock(x, y + 1, z - 2, Material.GOLD_BLOCK);
        data.setBlock(x, y + 1, z, Material.SCULK_CATALYST);
    }

    private static Material mat(String name, Material fallback) {
        Material found = Material.matchMaterial(name);
        return found == null ? fallback : found;
    }

    private static long mix(long value) {
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }
}
