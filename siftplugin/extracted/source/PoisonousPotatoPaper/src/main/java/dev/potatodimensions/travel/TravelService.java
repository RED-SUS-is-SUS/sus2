package dev.potatodimensions.travel;

import dev.potatodimensions.dimension.DimensionWorlds;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A nested travel stack stored in the player's own PersistentDataContainer. It survives quits and
 * server restarts without maintaining a separate online-player database.
 */
public final class TravelService {
    private record SavedPosition(UUID worldId, String worldName, double x, double y, double z, float yaw, float pitch) { }

    private final JavaPlugin plugin;
    private final DimensionWorlds dimensions;
    private final NamespacedKey returnStackKey;
    private final Set<UUID> busy = new HashSet<>();

    public TravelService(JavaPlugin plugin, DimensionWorlds dimensions) {
        this.plugin = plugin;
        this.dimensions = dimensions;
        this.returnStackKey = new NamespacedKey(plugin, "travel_return_stack");
    }

    public void enter(Player player, String dimensionLabel) {
        World destination = dimensions.get(dimensionLabel);
        if (destination == null) {
            player.sendMessage(Component.text("That dimension is not available."));
            return;
        }
        if (player.getWorld().getUID().equals(destination.getUID())) {
            player.sendMessage(Component.text("You are already in that dimension."));
            return;
        }
        List<SavedPosition> stack = readStack(player);
        int maxDepth = Math.max(1, Math.min(64, plugin.getConfig().getInt("travel.max-return-depth", 16)));
        if (stack.size() >= maxDepth) {
            player.sendMessage(Component.text("Your travel return stack is full. Exit a dimension before travelling again."));
            return;
        }
        SavedPosition returnPosition = snapshot(player.getLocation());
        teleportWhenLoaded(player, destination, destination.getSpawnLocation(), () -> {
            stack.add(returnPosition);
            writeStack(player, stack);
            player.sendMessage(Component.text("Entered " + plugin.getConfig().getString(
                    "dimensions." + dimensionLabel + ".display-name", dimensionLabel) + ". Use /"
                    + dimensionLabel + " exit to return."));
        });
    }

    public void exit(Player player) {
        List<SavedPosition> stack = readStack(player);
        if (stack.isEmpty()) {
            World fallback = dimensions.fallbackWorld();
            if (fallback == null) {
                player.sendMessage(Component.text("There is no saved return location and no fallback world is loaded."));
                return;
            }
            teleportWhenLoaded(player, fallback, fallback.getSpawnLocation(), () ->
                    player.sendMessage(Component.text("Returned to the fallback world spawn.")));
            return;
        }
        SavedPosition saved = stack.get(stack.size() - 1);
        World destination = Bukkit.getWorld(saved.worldId());
        if (destination == null) destination = Bukkit.getWorld(saved.worldName());
        Location target;
        if (destination == null) {
            destination = dimensions.fallbackWorld();
            if (destination == null) {
                player.sendMessage(Component.text("Your saved world is missing and no fallback world is available."));
                return;
            }
            target = destination.getSpawnLocation();
        } else {
            target = new Location(destination, saved.x(), saved.y(), saved.z(), saved.yaw(), saved.pitch());
            if (target.getY() < destination.getMinHeight() || target.getY() >= destination.getMaxHeight()) {
                target = destination.getSpawnLocation();
            }
        }
        World finalDestination = destination;
        Location finalTarget = target;
        teleportWhenLoaded(player, finalDestination, finalTarget, () -> {
            stack.remove(stack.size() - 1);
            writeStack(player, stack);
            player.sendMessage(Component.text("Returned to your previous location."));
        });
    }

    private void teleportWhenLoaded(Player player, World world, Location target, Runnable success) {
        if (!busy.add(player.getUniqueId())) {
            player.sendMessage(Component.text("A dimension transfer is already in progress."));
            return;
        }
        int chunkX = target.getBlockX() >> 4;
        int chunkZ = target.getBlockZ() >> 4;
        world.getChunkAtAsync(chunkX, chunkZ, true).whenComplete((chunk, error) -> {
            try {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    try {
                        if (!player.isOnline()) return;
                        if (error != null || chunk == null) {
                            player.sendMessage(Component.text("The destination chunk could not be loaded. You have not been moved."));
                            return;
                        }
                        Location safe = target.clone();
                        if (safe.getY() < world.getMinHeight() || safe.getY() >= world.getMaxHeight()) safe = world.getSpawnLocation();
                        boolean teleported = player.teleport(safe, org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.PLUGIN);
                        if (teleported) success.run();
                        else player.sendMessage(Component.text("The transfer was cancelled; your return location was preserved."));
                    } finally {
                        busy.remove(player.getUniqueId());
                    }
                });
            } catch (RuntimeException pluginDisabling) {
                busy.remove(player.getUniqueId());
            }
        });
    }

    private SavedPosition snapshot(Location location) {
        return new SavedPosition(location.getWorld().getUID(), location.getWorld().getName(),
                location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch());
    }

    private List<SavedPosition> readStack(Player player) {
        String encoded = player.getPersistentDataContainer().get(returnStackKey, PersistentDataType.STRING);
        List<SavedPosition> result = new ArrayList<>();
        if (encoded == null || encoded.isBlank()) return result;
        try {
            String decoded = new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
            for (String row : decoded.split("\\n")) {
                if (row.isBlank()) continue;
                String[] parts = row.split("\\|", -1);
                if (parts.length != 7) continue;
                String worldName = URLDecoder.decode(parts[1], StandardCharsets.UTF_8);
                result.add(new SavedPosition(UUID.fromString(parts[0]), worldName,
                        Double.parseDouble(parts[2]), Double.parseDouble(parts[3]), Double.parseDouble(parts[4]),
                        Float.parseFloat(parts[5]), Float.parseFloat(parts[6])));
            }
        } catch (RuntimeException ex) {
            plugin.getLogger().warning("A player's saved dimension return stack was invalid; it has been reset.");
            result.clear();
        }
        return result;
    }

    private void writeStack(Player player, List<SavedPosition> stack) {
        if (stack.isEmpty()) {
            player.getPersistentDataContainer().remove(returnStackKey);
            return;
        }
        StringBuilder raw = new StringBuilder();
        for (SavedPosition saved : stack) {
            if (!raw.isEmpty()) raw.append('\n');
            raw.append(saved.worldId()).append('|')
                    .append(URLEncoder.encode(saved.worldName(), StandardCharsets.UTF_8)).append('|')
                    .append(saved.x()).append('|').append(saved.y()).append('|').append(saved.z()).append('|')
                    .append(saved.yaw()).append('|').append(saved.pitch());
        }
        String encoded = Base64.getEncoder().encodeToString(raw.toString().getBytes(StandardCharsets.UTF_8));
        player.getPersistentDataContainer().set(returnStackKey, PersistentDataType.STRING, encoded);
    }

    /** Called during disable so no online player is left in a plugin-managed world. */
    public void safelyReturnOnlinePlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!dimensions.isManaged(player.getWorld())) continue;
            List<SavedPosition> stack = readStack(player);
            Location destination = null;
            for (int i = stack.size() - 1; i >= 0; i--) {
                SavedPosition saved = stack.get(i);
                World world = Bukkit.getWorld(saved.worldId());
                if (world == null) world = Bukkit.getWorld(saved.worldName());
                if (world != null && !dimensions.isManaged(world)) {
                    destination = new Location(world, saved.x(), saved.y(), saved.z(), saved.yaw(), saved.pitch());
                    break;
                }
            }
            if (destination == null) {
                World fallback = dimensions.fallbackWorld();
                if (fallback != null) destination = fallback.getSpawnLocation();
            }
            if (destination != null) {
                World world = destination.getWorld();
                boolean moved = player.teleport(destination, org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.PLUGIN);
                if (moved) writeStack(player, List.of());
            }
        }
    }
}
