package dev.potatodimensions.dimension;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.GameRule;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Creates two independently saved normal-environment worlds, one per adventure dimension. */
public final class DimensionWorlds {
    private final JavaPlugin plugin;
    private final Map<String, World> worlds = new LinkedHashMap<>();

    public DimensionWorlds(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadOrCreate() {
        worlds.clear();
        worlds.put("potato", create("dimensions.potato"));
        worlds.put("sift", create("dimensions.sift"));
    }

    private World create(String path) {
        String worldName = plugin.getConfig().getString(path + ".world-name", path.endsWith("potato")
                ? "world_potato" : "world_the_sift");
        long seed = plugin.getConfig().getLong(path + ".seed", 0L);
        boolean siftDimension = path.endsWith(".sift");
        boolean potatoDimension = path.endsWith(".potato");
        WorldCreator creator = new WorldCreator(worldName)
                .environment(World.Environment.NORMAL)
                .type(WorldType.NORMAL)
                .seed(seed)
                .generateStructures(false);
        if (siftDimension) creator.generator(new SiftChunkGenerator());
        if (potatoDimension) creator.generator(new PotatoChunkGenerator());
        World world = Bukkit.createWorld(creator);
        if (world == null) throw new IllegalStateException("Paper could not load or create world " + worldName);
        if (siftDimension || potatoDimension) {
            // Both custom worlds calculate a safe spawn from their deterministic terrain fields.
            // Setting the spawn does not force-generate chunks during plugin startup.
            if (siftDimension) {
                int spawnY = SiftNoise.surfaceHeight(world.getSeed(), 0, 0) + 2;
                world.setSpawnLocation(0, spawnY, 0);
            } else {
                int spawnX = PotatoNoise.spawnX(world.getSeed());
                int spawnZ = PotatoNoise.spawnZ(world.getSeed());
                int spawnY = PotatoNoise.surfaceHeight(world.getSeed(), spawnX, spawnZ) + 2;
                world.setSpawnLocation(spawnX, spawnY, spawnZ);
            }
            world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
            world.setGameRule(GameRule.DO_INSOMNIA, false);
            world.setGameRule(GameRule.DO_WEATHER_CYCLE, true);
            world.setStorm(false);
            world.setThundering(false);
        }
        double border = Math.max(256.0, plugin.getConfig().getDouble(path + ".border-size", 12000.0));
        var spawn = world.getSpawnLocation();
        world.getWorldBorder().setCenter(spawn.getX(), spawn.getZ());
        world.getWorldBorder().setSize(border);
        return world;
    }

    public World get(String label) { return worlds.get(label.toLowerCase()); }
    public boolean isManaged(World world) {
        if (world == null) return false;
        return worlds.values().stream().anyMatch(w -> w.getUID().equals(world.getUID()));
    }
    public boolean isManaged(UUID worldId) {
        return worldId != null && worlds.values().stream().anyMatch(w -> w.getUID().equals(worldId));
    }
    public World fallbackWorld() {
        String name = plugin.getConfig().getString("travel.fallback-world", "world");
        World world = Bukkit.getWorld(name);
        if (world != null) return world;
        for (World candidate : Bukkit.getWorlds()) {
            if (!isManaged(candidate)) return candidate;
        }
        return Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().getFirst();
    }
}
