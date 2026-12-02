package dev.potatodimensions.sift;

import dev.potatodimensions.dimension.DimensionWorlds;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.advancement.Advancement;
import org.bukkit.advancement.AdvancementProgress;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;

/** Installs the native advancement datapack and keeps progress durable if the pack is not loaded yet. */
public final class SiftProgressionService {
    private static final Map<String, String> ADVANCEMENTS = new LinkedHashMap<>();
    static {
        ADVANCEMENTS.put("entry", "Enter The Sift");
        ADVANCEMENTS.put("first_camp", "Find an Abandoned Camp");
        ADVANCEMENTS.put("find_lair", "Discover the Sculkers' Lair");
        ADVANCEMENTS.put("meet_singer", "Meet a Singer");
        ADVANCEMENTS.put("singer_trade", "Trade with a Singer");
        ADVANCEMENTS.put("echo_friend", "Befriend an Echo Golem");
        ADVANCEMENTS.put("blub_friend", "Befriend a Blub");
        ADVANCEMENTS.put("wildlife_keeper", "Care for Sift Wildlife");
        ADVANCEMENTS.put("sifter_disguise", "Walk Among Sifters");
        ADVANCEMENTS.put("ichor_protection", "Master Ichor Protection");
        ADVANCEMENTS.put("charoite_enchant", "Enhance an Enchantment with Charoite");
        ADVANCEMENTS.put("siftite_upgrade", "Upgrade Equipment with Siftite");
        ADVANCEMENTS.put("rift_walker", "Travel Through a Rift");
        ADVANCEMENTS.put("monarch_awakened", "Awaken the Monarch");
        ADVANCEMENTS.put("monarch_slayer", "Defeat the Monarch");
        ADVANCEMENTS.put("monarch_elytra", "Craft Monarch Elytra");
        ADVANCEMENTS.put("flora_collector", "Catalogue Sift Flora");
        ADVANCEMENTS.put("sift_explorer", "Complete the Landmark Survey");
        ADVANCEMENTS.put("siftite_miner", "Find Siftite in the Deep Layers");
        ADVANCEMENTS.put("ichor_taster", "Taste Ichor");
        ADVANCEMENTS.put("sculkflower_found", "Recover the Sculkflower");
    }

    private static final List<String> TRACKED_FLORA = List.of(
            "sift_plant_healthy_sculk", "sift_plant_healthy_sculk_sprouts",
            "sift_plant_dry_healthy_sculk", "sift_plant_dry_healthy_sculk_sprouts",
            "sift_plant_dry_healthy_sculk_growth", "sift_plant_siftslate_growth",
            "sift_plant_overgrown_chard", "sift_plant_overgrown_fronds",
            "sift_plant_overgrown_stalks", "sift_plant_overgrown_lotus",
            "sift_plant_overgrown_hanging_roots", "sift_plant_siftslate_hanging_roots",
            "sift_plant_siftslate_stalks", "sift_plant_sunburst_plant",
            "sift_plant_whisperbloom", "sift_plant_sculkflower");

    private final JavaPlugin plugin;
    private final DimensionWorlds dimensions;
    private final NamespacedKey floraMaskKey;

    public SiftProgressionService(JavaPlugin plugin, DimensionWorlds dimensions) {
        this.plugin = plugin;
        this.dimensions = dimensions;
        this.floraMaskKey = new NamespacedKey(plugin, "sift_flora_mask");
    }

    /**
     * Copies the advancement datapack into the primary world's datapacks folder. Minecraft scans
     * that folder during startup; the first installation therefore needs a server restart and
     * /datapack enable before native advancement toasts become available.
     */
    public void installDatapack() {
        World primary = dimensions.fallbackWorld();
        if (primary == null) {
            plugin.getLogger().warning("Could not install the Sift advancement pack: no primary world is loaded.");
            return;
        }
        Path root = primary.getWorldFolder().toPath().resolve("datapacks/poisonouspotato_sift");
        try {
            copyResource("sift_datapack/pack.mcmeta", root.resolve("pack.mcmeta"));
            copyResource("sift_datapack/README.txt", root.resolve("README.txt"));
            copyResource("sift_datapack/data/poisonouspotato/jukebox_song/rift.json",
                    root.resolve("data/poisonouspotato/jukebox_song/rift.json"));
            copyResource("sift_datapack/data/poisonouspotato/jukebox_song/wellspring.json",
                    root.resolve("data/poisonouspotato/jukebox_song/wellspring.json"));
            copyResource("sift_datapack/data/poisonouspotato/advancements/the_sift/root.json",
                    root.resolve("data/poisonouspotato/advancements/the_sift/root.json"));
            for (String id : ADVANCEMENTS.keySet()) {
                copyResource("sift_datapack/data/poisonouspotato/advancements/the_sift/" + id + ".json",
                        root.resolve("data/poisonouspotato/advancements/the_sift/" + id + ".json"));
            }
            plugin.getLogger().info("Installed the Sift advancement datapack at " + root
                    + ". Enable file/poisonouspotato_sift with /datapack enable, then run /reload or restart once.");
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not install the Sift advancement datapack: " + exception.getMessage());
        }
    }

    private void copyResource(String resourceName, Path destination) throws IOException {
        Path parent = destination.getParent();
        if (parent != null) Files.createDirectories(parent);
        try (InputStream input = plugin.getResource(resourceName)) {
            if (input == null) throw new IOException("Missing plugin resource " + resourceName);
            Files.copy(input, destination, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public void award(Player player, String id) {
        if (player == null || !ADVANCEMENTS.containsKey(id)) return;
        PersistentDataContainer pdc = player.getPersistentDataContainer();
        NamespacedKey flag = progressKey(id);
        if (pdc.has(flag, PersistentDataType.BYTE)) return;
        pdc.set(flag, PersistentDataType.BYTE, (byte) 1);
        grantNative(player, id);
        player.sendMessage(Component.text("The Sift progress: " + ADVANCEMENTS.get(id)));
    }

    /** Tracks distinct Sift plant discoveries without relying on inventory names or lore. */
    public void recordFlora(Player player, String itemType) {
        if (player == null) return;
        int index = TRACKED_FLORA.indexOf(itemType);
        if (index < 0) return;
        PersistentDataContainer pdc = player.getPersistentDataContainer();
        int mask = pdc.getOrDefault(floraMaskKey, PersistentDataType.INTEGER, 0);
        int next = mask | (1 << index);
        if (next != mask) pdc.set(floraMaskKey, PersistentDataType.INTEGER, next);
        if (Integer.bitCount(next) >= 8) award(player, "flora_collector");
    }

    public void synchronize(Player player) {
        if (player == null) return;
        for (String id : ADVANCEMENTS.keySet()) {
            if (player.getPersistentDataContainer().has(progressKey(id), PersistentDataType.BYTE)) {
                grantNative(player, id);
            }
        }
    }

    private void grantNative(Player player, String id) {
        Advancement advancement = Bukkit.getAdvancement(new NamespacedKey(plugin, "the_sift/" + id));
        if (advancement == null) return; // Progress is retained in player PDC until the datapack is enabled.
        AdvancementProgress progress = player.getAdvancementProgress(advancement);
        for (String criterion : progress.getRemainingCriteria()) progress.awardCriteria(criterion);
        Advancement root = Bukkit.getAdvancement(new NamespacedKey(plugin, "the_sift/root"));
        if (root != null) {
            AdvancementProgress rootProgress = player.getAdvancementProgress(root);
            for (String criterion : rootProgress.getRemainingCriteria()) rootProgress.awardCriteria(criterion);
        }
    }

    public int completedCount(Player player) {
        int completed = 0;
        for (String id : ADVANCEMENTS.keySet()) {
            if (player.getPersistentDataContainer().has(progressKey(id), PersistentDataType.BYTE)) completed++;
        }
        return completed;
    }

    public void sendProgress(Player player) {
        player.sendMessage(Component.text("The Sift progression: " + completedCount(player) + "/" + ADVANCEMENTS.size()));
        for (Map.Entry<String, String> entry : ADVANCEMENTS.entrySet()) {
            boolean complete = player.getPersistentDataContainer().has(progressKey(entry.getKey()), PersistentDataType.BYTE);
            player.sendMessage(Component.text((complete ? "[✓] " : "[ ] ") + entry.getValue()));
        }
        player.sendMessage(Component.text("Native advancement toasts require the poisonouspotato_sift datapack to be enabled."));
    }

    private NamespacedKey progressKey(String id) {
        return new NamespacedKey(plugin, "sift_progress_" + id);
    }

    public static Map<String, String> definitions() {
        return Map.copyOf(ADVANCEMENTS);
    }
}
