package dev.potatodimensions.command;

import org.bukkit.plugin.java.JavaPlugin;

public final class ConfigValidator {
    private ConfigValidator() { }

    public static void validate(JavaPlugin plugin) {
        var config = plugin.getConfig();
        forceInt(plugin, "mcdonalds.max-sites", 3);
        forceInt(plugin, "mcdonalds.spawn-radius", 5000);
        config.set("mcdonalds.blocks-per-tick", clamp(config.getInt("mcdonalds.blocks-per-tick", 350), 32, 1000));
        config.set("boss.lukes-mom.max-health", clamp(config.getDouble("boss.lukes-mom.max-health", 250.0), 40.0, 2048.0));
        config.set("boss.lukes-mom.attack-damage", clamp(config.getDouble("boss.lukes-mom.attack-damage", 18.0), 1.0, 100.0));
        config.set("boss.lukes-mom.follow-range", clamp(config.getDouble("boss.lukes-mom.follow-range", 48.0), 16.0, 128.0));
        config.set("boss.lukes-mom.boss-bar-view-distance", clamp(config.getDouble("boss.lukes-mom.boss-bar-view-distance", 64.0), 16.0, 192.0));
        config.set("travel.max-return-depth", clamp(config.getInt("travel.max-return-depth", 16), 1, 64));
        for (String dimension : new String[]{"potato", "sift"}) {
            String path = "dimensions." + dimension;
            config.set(path + ".border-size", clamp(config.getDouble(path + ".border-size", 12000.0), 256.0, 59_999_968.0));
        }
        config.set("dimensions.sift.mobs.max-nearby", clamp(
                config.getInt("dimensions.sift.mobs.max-nearby", 6), 1, 16));
        config.set("dimensions.potato.mobs.max-nearby", clamp(
                config.getInt("dimensions.potato.mobs.max-nearby", 10), 2, 24));
        String overworld = config.getString("mcdonalds.overworld-name", "world");
        if (overworld == null || overworld.isBlank()) {
            overworld = "world";
            config.set("mcdonalds.overworld-name", overworld);
        }
        String potatoWorld = config.getString("dimensions.potato.world-name", "world_potato");
        String siftWorld = config.getString("dimensions.sift.world-name", "world_the_sift");
        if (potatoWorld == null || potatoWorld.isBlank() || potatoWorld.equalsIgnoreCase(overworld)) {
            potatoWorld = "world_potato";
            if (potatoWorld.equalsIgnoreCase(overworld)) potatoWorld = "world_potato_dimension";
            config.set("dimensions.potato.world-name", potatoWorld);
        }
        if (siftWorld == null || siftWorld.isBlank() || siftWorld.equalsIgnoreCase(overworld)
                || siftWorld.equalsIgnoreCase(potatoWorld)) {
            siftWorld = "world_the_sift";
            if (siftWorld.equalsIgnoreCase(overworld) || siftWorld.equalsIgnoreCase(potatoWorld)) {
                siftWorld = "world_the_sift_dimension";
            }
            config.set("dimensions.sift.world-name", siftWorld);
        }
        String fallback = config.getString("travel.fallback-world", overworld);
        if (fallback == null || fallback.isBlank() || fallback.equalsIgnoreCase(potatoWorld)
                || fallback.equalsIgnoreCase(siftWorld)) {
            config.set("travel.fallback-world", overworld);
        }
        plugin.saveConfig();
    }

    private static void forceInt(JavaPlugin plugin, String path, int required) {
        int actual = plugin.getConfig().getInt(path, required);
        if (actual != required) {
            plugin.getLogger().warning(path + " is fixed at " + required + " by the design rules; resetting the configured value.");
            plugin.getConfig().set(path, required);
        }
    }

    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }
    private static double clamp(double value, double min, double max) { return Math.max(min, Math.min(max, value)); }
}
