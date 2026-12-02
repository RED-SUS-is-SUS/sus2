package dev.potatodimensions.structure;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/** Main-thread-only persistent registry. Saves through a temp file to avoid truncated YAML on crashes. */
public final class SiteRegistry {
    private final JavaPlugin plugin;
    private final File file;
    private final Map<String, RestaurantSite> sites = new LinkedHashMap<>();
    private int nextId = 1;

    public SiteRegistry(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "sites.yml");
    }

    public void load() {
        sites.clear();
        nextId = 1;
        if (!file.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = yaml.getConfigurationSection("sites");
        if (section == null) return;
        for (String id : section.getKeys(false)) {
            ConfigurationSection s = section.getConfigurationSection(id);
            if (s == null) continue;
            try {
                RestaurantSite site = new RestaurantSite(
                        id,
                        s.getString("city-key", ""),
                        UUID.fromString(s.getString("world-uuid", "")),
                        s.getString("world-name", "world"),
                        s.getInt("origin-chunk-x"), s.getInt("origin-chunk-z"),
                        s.getDouble("city-bounds.min-x"), s.getDouble("city-bounds.min-y"), s.getDouble("city-bounds.min-z"),
                        s.getDouble("city-bounds.max-x"), s.getDouble("city-bounds.max-y"), s.getDouble("city-bounds.max-z"),
                        s.getInt("anchor.x"), s.getInt("anchor.y"), s.getInt("anchor.z"),
                        RestaurantSite.State.valueOf(s.getString("state", "FAILED")),
                        s.getInt("placed-blocks", 0),
                        s.getBoolean("burger-consumed", false),
                        s.getString("boss-uuid") == null ? null : UUID.fromString(s.getString("boss-uuid"))
                );
                sites.put(id, site);
                String digits = id.replaceAll("\\D", "");
                if (!digits.isEmpty()) nextId = Math.max(nextId, Integer.parseInt(digits) + 1);
            } catch (Exception ex) {
                plugin.getLogger().log(Level.WARNING, "Skipping invalid saved McDonald's site " + id, ex);
            }
        }
        plugin.getLogger().info("Loaded " + sites.size() + " saved McDonald's site record(s).");
    }

    public RestaurantSite create(String cityKey, UUID worldId, String worldName,
                                 int originChunkX, int originChunkZ,
                                 double minX, double minY, double minZ,
                                 double maxX, double maxY, double maxZ,
                                 int anchorX, int baseY, int anchorZ) {
        String id = "mcdonalds-%03d".formatted(nextId++);
        RestaurantSite site = new RestaurantSite(id, cityKey, worldId, worldName,
                originChunkX, originChunkZ, minX, minY, minZ, maxX, maxY, maxZ,
                anchorX, baseY, anchorZ, RestaurantSite.State.PLACING, 0, false, null);
        sites.put(id, site);
        save();
        return site;
    }

    public RestaurantSite get(String id) { return sites.get(id); }

    public RestaurantSite getByCityKey(String cityKey) {
        for (RestaurantSite site : sites.values()) {
            if (site.cityKey().equals(cityKey)) return site;
        }
        return null;
    }

    public Collection<RestaurantSite> all() { return List.copyOf(sites.values()); }

    public List<RestaurantSite> activeSites() {
        List<RestaurantSite> result = new ArrayList<>();
        for (RestaurantSite site : sites.values()) {
            if (site.state() != RestaurantSite.State.FAILED || site.placedBlocks() > 0) result.add(site);
        }
        result.sort(Comparator.comparing(RestaurantSite::id));
        return result;
    }

    /**
     * Counts every committed site reservation, including a failed partial placement. A failed
     * placement that wrote any blocks still occupies a physical footprint and must not free a
     * slot for a fourth restaurant. Only a failure before the first block write releases a slot.
     */
    public int activeCount() {
        int count = 0;
        for (RestaurantSite site : sites.values()) {
            if (site.state() != RestaurantSite.State.FAILED || site.placedBlocks() > 0) count++;
        }
        return count;
    }

    public void save() {
        if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
            plugin.getLogger().severe("Could not create plugin data directory; site progress may not be saved.");
            return;
        }
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("format-version", 1);
        yaml.set("sites", null);
        for (RestaurantSite site : sites.values()) {
            String path = "sites." + site.id() + ".";
            yaml.set(path + "city-key", site.cityKey());
            yaml.set(path + "world-uuid", site.worldId().toString());
            yaml.set(path + "world-name", site.worldName());
            yaml.set(path + "origin-chunk-x", site.originChunkX());
            yaml.set(path + "origin-chunk-z", site.originChunkZ());
            yaml.set(path + "city-bounds.min-x", site.cityMinX());
            yaml.set(path + "city-bounds.min-y", site.cityMinY());
            yaml.set(path + "city-bounds.min-z", site.cityMinZ());
            yaml.set(path + "city-bounds.max-x", site.cityMaxX());
            yaml.set(path + "city-bounds.max-y", site.cityMaxY());
            yaml.set(path + "city-bounds.max-z", site.cityMaxZ());
            yaml.set(path + "anchor.x", site.anchorX());
            yaml.set(path + "anchor.y", site.baseY());
            yaml.set(path + "anchor.z", site.anchorZ());
            yaml.set(path + "state", site.state().name());
            yaml.set(path + "placed-blocks", site.placedBlocks());
            yaml.set(path + "burger-consumed", site.burgerConsumed());
            yaml.set(path + "boss-uuid", site.bossUuid() == null ? null : site.bossUuid().toString());
        }
        File temporary = new File(plugin.getDataFolder(), "sites.yml.tmp");
        try {
            yaml.save(temporary);
            try {
                Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException unsupportedAtomicMove) {
                Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            plugin.getLogger().log(Level.SEVERE, "Could not save McDonald's site registry", ex);
        }
    }
}
