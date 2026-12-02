package dev.potatodimensions.dimension;

import org.bukkit.Material;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.Random;

/**
 * Floating-island terrain for Poisonous Potato Isles, inspired by Java snapshot 24w14potato.
 * New custom blocks are represented by vanilla-backed materials because Bukkit plugins cannot
 * register new block IDs. The generator deliberately leaves the space between islands empty.
 */
public final class PotatoChunkGenerator extends ChunkGenerator {
    private static final Material TATERSTONE = mat("TUFF", Material.STONE);
    private static final Material TERRE_DE_POMME = mat("TERRACOTTA", Material.STONE);
    private static final Material GRAVTATER = mat("SAND", Material.SAND);
    private static final Material FLOATATO = mat("WHITE_WOOL", Material.WHITE_WOOL);

    @Override public BiomeProvider getDefaultBiomeProvider(WorldInfo worldInfo) { return new PotatoBiomeProvider(); }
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
                PotatoNoise.Island island = PotatoNoise.islandAt(seed, wx, wz);
                if (island == null) continue;
                int top = Math.min(maxY - 8, PotatoNoise.surfaceHeight(seed, wx, wz));
                int bottom = Math.max(minY + 8, PotatoNoise.bottomHeight(seed, wx, wz));
                PotatoNoise.Biome biome = PotatoNoise.biome(seed, wx, wz);
                for (int y = bottom; y <= top; y++) {
                    boolean nearSurface = y >= top - 4;
                    boolean nearBottom = y <= bottom + 2;
                    if (y < top - 5 && y > bottom + 4
                            && PotatoNoise.caveField(seed, wx, y, wz) > 0.57) {
                        data.setBlock(x, y, z, Material.CAVE_AIR);
                        continue;
                    }
                    Material material = nearSurface ? surfaceMaterial(biome)
                            : nearBottom ? undersideMaterial(biome) : geology(seed, wx, y, wz, biome);
                    data.setBlock(x, y, z, material);
                }
            }
        }

        // Floatato clouds are small suspended blobs between islands. They are independent of the
        // island footprint so the empty void still has visible navigation landmarks.
        for (int x = 0; x < 16; x++) {
            int wx = chunkX * 16 + x;
            for (int z = 0; z < 16; z++) {
                int wz = chunkZ * 16 + z;
                for (int y = 174; y <= 238; y += 2) {
                    if (PotatoNoise.cloudField(seed, wx, y, wz) > 0.69
                            && PotatoNoise.noise2(seed ^ 0xA0761D6478BD642FL, wx * 0.017, wz * 0.017) > 0.08) {
                        data.setBlock(x, y, z, FLOATATO);
                    }
                }
            }
        }
    }

    @Override
    public void generateSurface(WorldInfo info, Random random, int chunkX, int chunkZ, ChunkData data) {
        long seed = info.getSeed();
        for (int x = 0; x < 16; x++) {
            int wx = chunkX * 16 + x;
            for (int z = 0; z < 16; z++) {
                int wz = chunkZ * 16 + z;
                PotatoNoise.Island island = PotatoNoise.islandAt(seed, wx, wz);
                if (island == null) continue;
                int y = PotatoNoise.surfaceHeight(seed, wx, wz);
                if (y < data.getMinHeight() + 8 || y >= data.getMaxHeight() - 12) continue;
                PotatoNoise.Biome biome = PotatoNoise.biome(seed, wx, wz);
                double feature = PotatoNoise.noise2(seed ^ 0xC6BC279692B5CC83L, wx * 0.13, wz * 0.13);
                if (biome == PotatoNoise.Biome.CORRUPTION && feature < -0.28) {
                    data.setBlock(x, y, z, Material.CRIMSON_NYLIUM);
                }
                switch (biome) {
                    case ARBORETUM -> {
                        if (feature > 0.55 && x >= 3 && x <= 12 && z >= 3 && z <= 12) {
                            potatoTree(data, x, y + 1, z, 6, false);
                        } else if (feature > 0.30) {
                            data.setBlock(x, y + 1, z, Material.FERN);
                        } else if (feature < -0.58) {
                            mushroom(data, x, y + 1, z);
                        } else if (feature > 0.12 && feature < 0.18) {
                            data.setBlock(x, y + 1, z, Material.AZALEA);
                        }
                    }
                    case CORRUPTION -> {
                        if (feature > 0.54 && x >= 3 && x <= 12 && z >= 3 && z <= 12) {
                            potatoTree(data, x, y + 1, z, 7, true);
                        } else if (feature > 0.18) {
                            data.setBlock(x, y + 1, z, mat("CRIMSON_ROOTS", Material.DEAD_BUSH));
                        } else if (feature < -0.67) {
                            data.setBlock(x, y + 1, z, Material.POINTED_DRIPSTONE);
                        } else if (feature < -0.35) {
                            data.setBlock(x, y + 1, z, Material.WITHER_ROSE);
                        }
                    }
                    case FIELDS -> {
                        if (feature > 0.35 && (x + z) % 3 == 0) potatoCrop(data, x, y + 1, z, (int) (Math.abs(feature) * 7.0));
                        else if (feature > 0.08) data.setBlock(x, y + 1, z, Material.SHORT_GRASS);
                        else if (feature < -0.60) data.setBlock(x, y + 1, z, Material.POPPY);
                        else if (feature < -0.42) data.setBlock(x, y + 1, z, Material.SUNFLOWER);
                    }
                    case HASH -> {
                        if (feature > 0.48) data.setBlock(x, y + 1, z, Material.DEAD_BUSH);
                        else if (feature < -0.62 && data.getType(x, y + 1, z).isAir()) data.setBlock(x, y + 1, z, mat("LIME_TERRACOTTA", Material.GREEN_TERRACOTTA));
                        else if (feature > 0.18 && feature < 0.26) potatoCrop(data, x, y + 1, z, 7);
                        else if (feature < -0.78) data.setBlock(x, y + 1, z, Material.CACTUS);
                    }
                    case WASTELAND -> {
                        if (feature > 0.57) data.setBlock(x, y + 1, z, Material.DEAD_BUSH);
                        else if (feature < -0.64) data.setBlock(x, y + 1, z, Material.SLIME_BLOCK);
                        else if (feature > 0.10 && feature < 0.18) data.setBlock(x, y + 1, z, mat("LARGE_FERN", Material.FERN));
                        else if (feature < -0.40 && feature > -0.48) data.setBlock(x, y + 1, z, Material.BONE_BLOCK);
                    }
                }
                if (y > 100 && feature > 0.77 && biome != PotatoNoise.Biome.HASH) {
                    data.setBlock(x, y + 1, z, Material.POTATOES);
                }
            }
        }
    }

    private static Material surfaceMaterial(PotatoNoise.Biome biome) {
        return switch (biome) {
            case ARBORETUM -> Material.GRASS_BLOCK;
            case CORRUPTION -> mat("MYCELIUM", Material.COARSE_DIRT);
            case FIELDS -> Material.GRASS_BLOCK;
            case HASH -> GRAVTATER;
            case WASTELAND -> mat("GRAY_TERRACOTTA", TERRE_DE_POMME);
        };
    }

    private static Material undersideMaterial(PotatoNoise.Biome biome) {
        return switch (biome) {
            case ARBORETUM, FIELDS -> Material.DIRT;
            case CORRUPTION -> mat("ROOTED_DIRT", Material.DIRT);
            case HASH -> GRAVTATER;
            case WASTELAND -> TERRE_DE_POMME;
        };
    }

    private static Material geology(long seed, int x, int y, int z, PotatoNoise.Biome biome) {
        double n = PotatoNoise.noise3(seed ^ 0x94D049BB133111EBL, x * 0.065, y * 0.078, z * 0.065);
        if (n > 0.72) return mat("BAKED_POTATO_BRICKS", Material.BRICKS);
        if (n < -0.72) return TERRE_DE_POMME;
        return switch (biome) {
            case ARBORETUM -> n > 0.34 ? Material.MOSS_BLOCK : TATERSTONE;
            case CORRUPTION -> n > 0.35 ? Material.BLACKSTONE : TATERSTONE;
            case FIELDS -> n > 0.50 ? Material.DIRT : TATERSTONE;
            case HASH -> n > 0.35 ? Material.SANDSTONE : GRAVTATER;
            case WASTELAND -> n > 0.32 ? Material.GRAY_TERRACOTTA : TATERSTONE;
        };
    }

    private static void tree(ChunkData data, int x, int y, int z, int height, Material log, Material leaves) {
        for (int dy = 0; dy < height; dy++) data.setBlock(x, y + dy, z, log);
        for (int dy = height - 3; dy <= height; dy++) {
            int radius = dy == height ? 1 : 2;
            for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                if (Math.abs(dx) + Math.abs(dz) > radius * 2) continue;
                if (x + dx < 0 || x + dx > 15 || z + dz < 0 || z + dz > 15) continue;
                if (dx == 0 && dz == 0 && dy < height) continue;
                data.setBlock(x + dx, y + dy, z + dz, leaves);
            }
        }
        if (y > data.getMinHeight() + 2) data.setBlock(x, y - 1, z, mat("ROOTED_DIRT", Material.DIRT));
    }

    private static void potatoTree(ChunkData data, int x, int y, int z, int height, boolean corrupted) {
        Material log = Material.OAK_LOG;
        Material leaves = Material.OAK_LEAVES;
        for (int dy = 0; dy < height; dy++) data.setBlock(x, y + dy, z, log);
        for (int dy = height - 3; dy <= height + 1; dy++) {
            int radius = dy >= height ? 1 : 2;
            for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                if (Math.abs(dx) + Math.abs(dz) > radius * 2) continue;
                int lx = x + dx, lz = z + dz, ly = y + dy;
                if (lx < 0 || lx > 15 || lz < 0 || lz > 15 || ly >= data.getMaxHeight()) continue;
                if (dx == 0 && dz == 0 && dy < height) continue;
                data.setBlock(lx, ly, lz, leaves);
            }
        }
        if (y > data.getMinHeight() + 2) {
            data.setBlock(x, y - 1, z, mat("ROOTED_DIRT", Material.DIRT));
            if (x > 0) data.setBlock(x - 1, y, z, Material.OAK_LOG);
            if (x < 15) data.setBlock(x + 1, y, z, Material.OAK_LOG);
        }
        if (corrupted) {
            if (x > 1) data.setBlock(x - 1, y + 1, z, Material.CRIMSON_ROOTS);
            if (z < 14) data.setBlock(x, y + 1, z + 1, Material.WEEPING_VINES);
        } else if (y + height + 1 < data.getMaxHeight()) {
            data.setBlock(x, y + height + 1, z, Material.GLOW_BERRIES);
        }
    }

    private static void mushroom(ChunkData data, int x, int y, int z) {
        data.setBlock(x, y, z, Material.BROWN_MUSHROOM);
        if (x > 0) data.setBlock(x - 1, y, z, Material.BROWN_MUSHROOM_BLOCK);
        if (x < 15) data.setBlock(x + 1, y, z, Material.BROWN_MUSHROOM_BLOCK);
        if (z > 0) data.setBlock(x, y, z - 1, Material.BROWN_MUSHROOM_BLOCK);
        if (z < 15) data.setBlock(x, y, z + 1, Material.BROWN_MUSHROOM_BLOCK);
    }

    private static void potatoCrop(ChunkData data, int x, int y, int z, int age) {
        // Potato crops must be planted on farmland or they can pop off during the first updates.
        data.setBlock(x, y - 1, z, Material.FARMLAND);
        BlockData crop = Material.POTATOES.createBlockData();
        if (crop instanceof Ageable plant) plant.setAge(Math.max(0, Math.min(plant.getMaximumAge(), age)));
        data.setBlock(x, y, z, crop);
    }

    private static Material mat(String name, Material fallback) {
        Material material = Material.matchMaterial(name);
        return material == null ? fallback : material;
    }
}
