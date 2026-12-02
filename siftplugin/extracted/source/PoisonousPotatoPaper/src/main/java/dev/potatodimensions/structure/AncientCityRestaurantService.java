package dev.potatodimensions.structure;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.text.Component;
import org.bukkit.Art;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Rotation;
import org.bukkit.block.Barrel;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Painting;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.AsyncStructureSpawnEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.generator.structure.GeneratedStructure;
import org.bukkit.generator.structure.Structure;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.BoundingBox;
import org.bukkit.World;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

/**
 * Detects natural Ancient Cities and places the user-supplied Litematic at at most three sites.
 * The listener copies the event's immutable geometry and never reads or mutates world blocks on
 * the generation thread. All validation, chunk loading requests, and block edits run on the server
 * thread. Chunk requests use Paper's asynchronous chunk API and the placed chunks get temporary
 * plugin tickets until the batched placement finishes.
 */
public final class AncientCityRestaurantService implements Listener {
    private static final int SITE_LIMIT = 3;
    private static final double SEARCH_RADIUS = 5000.0;
    private static final int KITCHEN_BARREL_X = 20;
    private static final int KITCHEN_BARREL_Y = 1;
    private static final int KITCHEN_BARREL_Z = 13;

    private final JavaPlugin plugin;
    private final SiteRegistry registry;
    private final LitematicStructureData structure;
    private final NamespacedKey decorationSiteKey;
    private final NamespacedKey barrelSiteKey;
    private final BlockData[] paletteData;
    private final Set<String> seenCityKeys = new HashSet<>();
    private final Map<String, BukkitTask> placementTasks = new HashMap<>();
    private final Map<String, List<org.bukkit.Chunk>> heldChunks = new HashMap<>();
    private final Map<String, Integer> finalizeAttempts = new HashMap<>();
    private final Map<String, Integer> placementRetries = new HashMap<>();

    public AncientCityRestaurantService(JavaPlugin plugin, SiteRegistry registry) throws IOException {
        this.plugin = plugin;
        this.registry = registry;
        this.decorationSiteKey = new NamespacedKey(plugin, "restaurant_decoration_site");
        this.barrelSiteKey = new NamespacedKey(plugin, "restaurant_kitchen_site");
        try (InputStream in = plugin.getResource("structures/mcdonalds.ppstruct.gz")) {
            if (in == null) throw new IOException("Missing bundled resource structures/mcdonalds.ppstruct.gz");
            this.structure = LitematicStructureData.read(in);
        }
        this.paletteData = new BlockData[structure.palette().size()];
        for (int i = 0; i < paletteData.length; i++) {
            try {
                paletteData[i] = Bukkit.createBlockData(structure.palette().get(i));
            } catch (IllegalArgumentException ex) {
                plugin.getLogger().warning("Unknown structure block state '" + structure.palette().get(i)
                        + "'; using air for that palette entry.");
                paletteData[i] = Bukkit.createBlockData(Material.AIR);
            }
        }
        for (RestaurantSite site : registry.all()) seenCityKeys.add(site.cityKey());
        plugin.getLogger().info("Loaded McDonald's structure resource " + structure.width() + "x"
                + structure.height() + "x" + structure.length() + ", palette " + structure.palette().size()
                + ", " + structure.signs().size() + " signs, " + structure.decorations().size() + " decorations.");
    }

    /**
     * Paper reports the complete bounding box when a natural structure is spawned. The event
     * may run off-thread and explicitly warns against accessing its origin chunk, so this
     * handler only copies the bounding-box numbers and World reference. All world access and
     * placement is deferred to the main thread, two ticks after the spawn event.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onNaturalStructureSpawn(AsyncStructureSpawnEvent event) {
        if (!Structure.ANCIENT_CITY.equals(event.getStructure())) return;
        World world = event.getWorld();
        BoundingBox box = event.getBoundingBox();
        double minX = box.getMinX(), minY = box.getMinY(), minZ = box.getMinZ();
        double maxX = box.getMaxX(), maxY = box.getMaxY(), maxZ = box.getMaxZ();
        int originChunkX = event.getChunkX();
        int originChunkZ = event.getChunkZ();
        try {
            Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getScheduler().runTaskLater(plugin,
                    () -> considerCity(world, minX, minY, minZ, maxX, maxY, maxZ,
                            originChunkX, originChunkZ), 2L));
        } catch (RuntimeException pluginDisabling) {
            // The plugin is stopping; no world state has been accessed or modified.
        }
    }

    /** Existing Ancient Cities are discovered when saved chunks are loaded (or via /pp scan). */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkLoad(ChunkLoadEvent event) {
        if (event.isNewChunk()) return;
        if (!event.getWorld().getName().equals(plugin.getConfig().getString("mcdonalds.overworld-name", "world"))) return;
        scanChunk(event.getChunk());
    }

    public void scanChunk(org.bukkit.Chunk chunk) {
        if (!chunk.getWorld().getName().equals(plugin.getConfig().getString("mcdonalds.overworld-name", "world"))
                || chunk.getWorld().getEnvironment() != World.Environment.NORMAL) return;
        for (GeneratedStructure generated : chunk.getStructures(Structure.ANCIENT_CITY)) {
            BoundingBox box = generated.getBoundingBox();
            int originX = (int) Math.floor(box.getCenterX()) >> 4;
            int originZ = (int) Math.floor(box.getCenterZ()) >> 4;
            considerCity(chunk.getWorld(), box.getMinX(), box.getMinY(), box.getMinZ(),
                    box.getMaxX(), box.getMaxY(), box.getMaxZ(), originX, originZ);
        }
    }

    private void considerCity(World world, double minX, double minY, double minZ,
                              double maxX, double maxY, double maxZ,
                              int originChunkX, int originChunkZ) {
        if (!plugin.isEnabled() || !plugin.getConfig().getBoolean("mcdonalds.enabled", true)) return;
        if (!world.getName().equals(plugin.getConfig().getString("mcdonalds.overworld-name", "world"))
                || world.getEnvironment() != World.Environment.NORMAL) return;

        String cityKey = cityKey(world.getUID(), minX, minY, minZ, maxX, maxY, maxZ);
        if (seenCityKeys.contains(cityKey) || registry.getByCityKey(cityKey) != null) return;
        if (registry.activeCount() >= SITE_LIMIT) return;

        Location spawn = world.getSpawnLocation();
        double centerX = (minX + maxX) * 0.5;
        double centerZ = (minZ + maxZ) * 0.5;
        double dx = centerX - spawn.getX();
        double dz = centerZ - spawn.getZ();
        if (dx * dx + dz * dz > SEARCH_RADIUS * SEARCH_RADIUS) return;

        int minBlockX = (int) Math.ceil(minX);
        int minBlockZ = (int) Math.ceil(minZ);
        int maxBlockX = (int) Math.floor(maxX);
        int maxBlockZ = (int) Math.floor(maxZ);
        if (maxBlockX - minBlockX + 1 < structure.width()
                || maxBlockZ - minBlockZ + 1 < structure.length()) {
            plugin.getLogger().info("Skipped Ancient City at " + (int) centerX + ", " + (int) centerZ
                    + ": its bounding box is smaller than the supplied McDonald's build.");
            seenCityKeys.add(cityKey);
            return;
        }

        // Center the restaurant vertically in the actual city bounds, then clamp it so the
        // complete structure stays underground (highest placed block must be below Y=0).
        int lowestAllowedBase = Math.max(world.getMinHeight() + 2, (int) Math.ceil(minY));
        int highestAllowedBase = Math.min((int) Math.floor(maxY) - structure.height() + 1,
                -structure.height());
        if (lowestAllowedBase > highestAllowedBase) {
            plugin.getLogger().info("Skipped Ancient City at " + (int) centerX + ", " + (int) centerZ
                    + ": its bounds do not contain 12 underground blocks for the restaurant.");
            seenCityKeys.add(cityKey);
            return;
        }
        int preferredBaseY = (int) Math.floor((minY + maxY - (structure.height() - 1)) / 2.0);
        int baseY = clamp(preferredBaseY, lowestAllowedBase, highestAllowedBase);

        int anchorX = clamp((int) Math.floor(centerX - structure.width() / 2.0),
                minBlockX, maxBlockX - structure.width() + 1);
        int anchorZ = clamp((int) Math.floor(centerZ - structure.length() / 2.0),
                minBlockZ, maxBlockZ - structure.length() + 1);

        RestaurantSite site = registry.create(cityKey, world.getUID(), world.getName(),
                originChunkX, originChunkZ, minX, minY, minZ, maxX, maxY, maxZ,
                anchorX, baseY, anchorZ);
        seenCityKeys.add(cityKey);
        plugin.getLogger().info("Reserved McDonald's site " + site.id() + " inside Ancient City centered at "
                + (int) centerX + ", " + (int) centerZ + " (" + registry.activeCount() + "/" + SITE_LIMIT + ").");
        beginOrResumePlacement(site, world);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private String cityKey(UUID worldId, double minX, double minY, double minZ,
                           double maxX, double maxY, double maxZ) {
        return worldId + ":" + Math.round(minX * 100) + ":" + Math.round(minY * 100) + ":"
                + Math.round(minZ * 100) + ":" + Math.round(maxX * 100) + ":"
                + Math.round(maxY * 100) + ":" + Math.round(maxZ * 100);
    }

    public void resumeIncompleteSites() {
        for (RestaurantSite site : registry.all()) {
            if (site.state() != RestaurantSite.State.PLACING) continue;
            World world = Bukkit.getWorld(site.worldId());
            if (world == null) {
                site.setState(RestaurantSite.State.FAILED);
                registry.save();
                plugin.getLogger().warning("Could not resume " + site.id() + ": world " + site.worldName() + " is missing.");
                continue;
            }
            beginOrResumePlacement(site, world);
        }
    }

    private void beginOrResumePlacement(RestaurantSite site, World world) {
        if (placementTasks.containsKey(site.id())) return;
        int minChunkX = site.anchorX() >> 4;
        int maxChunkX = (site.anchorX() + structure.width() - 1) >> 4;
        int minChunkZ = site.anchorZ() >> 4;
        int maxChunkZ = (site.anchorZ() + structure.length() - 1) >> 4;
        List<CompletableFuture<org.bukkit.Chunk>> futures = new ArrayList<>();
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                futures.add(world.getChunkAtAsync(cx, cz, true));
            }
        }
        CompletableFuture<?>[] array = futures.toArray(CompletableFuture[]::new);
        CompletableFuture.allOf(array).whenComplete((ignored, error) -> {
            try {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!plugin.isEnabled()) return;
                    if (error != null) {
                        pausePlacement(site, "could not load all structure chunks: " + error.getMessage());
                        return;
                    }
                    List<org.bukkit.Chunk> chunks = new ArrayList<>();
                    try {
                        for (CompletableFuture<org.bukkit.Chunk> future : futures) {
                            org.bukkit.Chunk chunk = future.join();
                            chunk.addPluginChunkTicket(plugin);
                            chunks.add(chunk);
                        }
                    } catch (RuntimeException ex) {
                        for (org.bukkit.Chunk chunk : chunks) chunk.removePluginChunkTicket(plugin);
                        pausePlacement(site, "chunk preparation failed: " + ex.getMessage());
                        return;
                    }
                    heldChunks.put(site.id(), chunks);
                    startBatchedPlacement(site, world);
                });
            } catch (RuntimeException pluginAlreadyDisabling) {
                // No chunks have been ticketed yet. The persistent PLACING record is resumed on next enable.
            }
        });
    }

    private void startBatchedPlacement(RestaurantSite site, World world) {
        int batchSize = Math.max(32, Math.min(1000, plugin.getConfig().getInt("mcdonalds.blocks-per-tick", 350)));
        BukkitTask task = new BukkitRunnable() {
            private int cursor = Math.max(0, Math.min(site.placedBlocks(), structure.volume()));
            @Override
            public void run() {
                if (!plugin.isEnabled()) {
                    cancelPlacement(site.id());
                    return;
                }
                int end = Math.min(structure.volume(), cursor + batchSize);
                try {
                    for (; cursor < end; cursor++) {
                        int x = cursor % structure.width();
                        int z = (cursor / structure.width()) % structure.length();
                        int y = cursor / (structure.width() * structure.length());
                        Block block = world.getBlockAt(site.anchorX() + x, site.baseY() + y, site.anchorZ() + z);
                        block.setBlockData(paletteData[structure.paletteIndex(cursor)], false);
                    }
                } catch (RuntimeException ex) {
                    site.setPlacedBlocks(cursor);
                    registry.save();
                    pausePlacement(site, "block placement stopped at index " + cursor + ": " + ex.getMessage());
                    return;
                }
                site.setPlacedBlocks(cursor);
                if (cursor == structure.volume() || cursor % 1000 < batchSize) registry.save();
                if (cursor >= structure.volume()) {
                    cancelPlacement(site.id());
                    finalizeSite(site, world);
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
        placementTasks.put(site.id(), task);
    }

    private void finalizeSite(RestaurantSite site, World world) {
        try {
            placeSigns(site, world);
            placeDecorations(site, world);
            placeKitchenBarrel(site, world);
            finalizeAttempts.remove(site.id());
            placementRetries.remove(site.id());
            site.setState(RestaurantSite.State.READY);
            registry.save();
            plugin.getLogger().info("McDonald's site " + site.id() + " is ready at "
                    + site.anchorX() + "," + site.baseY() + "," + site.anchorZ() + ".");
        } catch (RuntimeException ex) {
            plugin.getLogger().log(Level.SEVERE, "Finalizing McDonald's site " + site.id() + " failed", ex);
            // Finalization is idempotent (entity PDC + barrel tag prevent duplicate contents).
            // Retry twice during this session; after that leave PLACING for recovery next startup.
            registry.save();
            int attempts = finalizeAttempts.merge(site.id(), 1, Integer::sum);
            if (attempts <= 2 && plugin.isEnabled()) {
                Bukkit.getScheduler().runTaskLater(plugin, () -> beginOrResumePlacement(site, world), 100L);
            } else {
                plugin.getLogger().warning("McDonald's site " + site.id()
                        + " remains PLACING and will be retried after the next restart.");
            }
        } finally {
            releaseChunkTickets(site.id());
        }
    }

    private void placeSigns(RestaurantSite site, World world) {
        for (LitematicStructureData.SignData signData : structure.signs()) {
            Block block = world.getBlockAt(site.anchorX() + signData.x(), site.baseY() + signData.y(),
                    site.anchorZ() + signData.z());
            if (!(block.getState() instanceof Sign sign)) continue;
            for (int line = 0; line < 4; line++) {
                sign.getSide(Side.FRONT).line(line, Component.text(signData.lines().get(line)));
            }
            sign.update(true, false);
        }
    }

    private void placeDecorations(RestaurantSite site, World world) {
        for (LitematicStructureData.Decoration decoration : structure.decorations()) {
            double x = site.anchorX() + decoration.x();
            double y = site.baseY() + decoration.y();
            double z = site.anchorZ() + decoration.z();
            Location location = new Location(world, x, y, z);
            boolean alreadyPlaced = false;
            for (Entity nearby : world.getNearbyEntities(location, 0.35, 0.35, 0.35)) {
                if (site.id().equals(nearby.getPersistentDataContainer().get(decorationSiteKey, PersistentDataType.STRING))) {
                    alreadyPlaced = true;
                    break;
                }
            }
            if (alreadyPlaced) continue;
            try {
                if (decoration.kind() == 0) {
                    Material material = Material.matchMaterial(decoration.itemOrVariant());
                    ItemStack display = material == null || material.isAir() ? null : new ItemStack(material);
                    ItemFrame frame = world.spawn(location, ItemFrame.class, spawned -> {
                        spawned.setFacingDirection(itemFrameFace(decoration.facing()), true);
                        spawned.setItem(display, false);
                        spawned.setVisible(!decoration.invisible());
                        spawned.setFixed(decoration.fixed());
                        spawned.setItemDropChance(0.0f);
                        Rotation[] rotations = Rotation.values();
                        spawned.setRotation(rotations[Math.floorMod(decoration.rotation(), rotations.length)]);
                        spawned.getPersistentDataContainer().set(decorationSiteKey, PersistentDataType.STRING, site.id());
                    });
                } else {
                    String artKey = decoration.itemOrVariant().replace("minecraft:", "");
                    NamespacedKey key = NamespacedKey.minecraft(artKey);
                    Art art = RegistryAccess.registryAccess().getRegistry(RegistryKey.PAINTING_VARIANT).get(key);
                    if (art == null) art = Art.KEBAB;
                    Art chosenArt = art;
                    world.spawn(location, Painting.class, spawned -> {
                        spawned.setFacingDirection(paintingFace(decoration.facing()), true);
                        if (!spawned.setArt(chosenArt)) spawned.setArt(Art.KEBAB);
                        spawned.getPersistentDataContainer().set(decorationSiteKey, PersistentDataType.STRING, site.id());
                    });
                }
            } catch (RuntimeException ex) {
                plugin.getLogger().warning("Could not restore a decorative entity in " + site.id() + ": " + ex.getMessage());
            }
        }
    }

    private BlockFace itemFrameFace(int facing) {
        return switch (facing) {
            case 0 -> BlockFace.DOWN;
            case 1 -> BlockFace.UP;
            case 2 -> BlockFace.NORTH;
            case 3 -> BlockFace.SOUTH;
            case 4 -> BlockFace.WEST;
            case 5 -> BlockFace.EAST;
            default -> BlockFace.NORTH;
        };
    }

    private BlockFace paintingFace(int facing) {
        return switch (facing) {
            case 0 -> BlockFace.SOUTH;
            case 1 -> BlockFace.WEST;
            case 2 -> BlockFace.NORTH;
            case 3 -> BlockFace.EAST;
            default -> BlockFace.SOUTH;
        };
    }

    private void placeKitchenBarrel(RestaurantSite site, World world) {
        Block block = world.getBlockAt(site.anchorX() + KITCHEN_BARREL_X,
                site.baseY() + KITCHEN_BARREL_Y, site.anchorZ() + KITCHEN_BARREL_Z);
        if (block.getType() != Material.BARREL) block.setType(Material.BARREL, false);
        if (!(block.getState() instanceof Barrel barrel)) return;
        String existingSite = barrel.getPersistentDataContainer().get(barrelSiteKey, PersistentDataType.STRING);
        if (site.id().equals(existingSite)) return; // Do not refill after a restart or partial finalization.
        barrel.customName(Component.text("McDonald's Kitchen Stock"));
        barrel.getPersistentDataContainer().set(barrelSiteKey, PersistentDataType.STRING, site.id());
        barrel.getInventory().clear();
        barrel.getInventory().setItem(0, pluginItemsBurger(site.id()));
        barrel.getInventory().setItem(1, pluginItemsFries());
        barrel.update(true, false);
    }

    private ItemStack pluginItemsBurger(String siteId) {
        return ((dev.potatodimensions.PoisonousPotatoPlugin) plugin).items().burger(siteId);
    }

    private ItemStack pluginItemsFries() {
        return ((dev.potatodimensions.PoisonousPotatoPlugin) plugin).items().fries(4);
    }

    private void pausePlacement(RestaurantSite site, String reason) {
        BukkitTask task = placementTasks.remove(site.id());
        if (task != null) task.cancel();
        releaseChunkTickets(site.id());
        registry.save();
        int attempts = placementRetries.merge(site.id(), 1, Integer::sum);
        plugin.getLogger().warning("McDonald's site " + site.id() + " is paused at block "
                + site.placedBlocks() + ": " + reason);
        if (attempts <= 3 && plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                World world = Bukkit.getWorld(site.worldId());
                if (world != null && site.state() == RestaurantSite.State.PLACING) beginOrResumePlacement(site, world);
            }, 100L * attempts);
        } else {
            plugin.getLogger().warning("Placement for " + site.id()
                    + " remains saved as PLACING and will resume on the next restart.");
        }
    }

    private void failSite(RestaurantSite site, String reason) {
        BukkitTask task = placementTasks.remove(site.id());
        if (task != null) task.cancel();
        releaseChunkTickets(site.id());
        site.setState(RestaurantSite.State.FAILED);
        registry.save();
        plugin.getLogger().warning("McDonald's site " + site.id() + " was marked failed: " + reason
                + ". Another eligible Ancient City may be selected instead.");
    }

    private void cancelPlacement(String siteId) {
        BukkitTask task = placementTasks.remove(siteId);
        if (task != null) task.cancel();
    }

    private void releaseChunkTickets(String siteId) {
        List<org.bukkit.Chunk> chunks = heldChunks.remove(siteId);
        if (chunks == null) return;
        for (org.bukkit.Chunk chunk : chunks) {
            if (chunk.isLoaded()) chunk.removePluginChunkTicket(plugin);
        }
    }

    public void shutdown() {
        for (String siteId : new ArrayList<>(placementTasks.keySet())) cancelPlacement(siteId);
        for (String siteId : new ArrayList<>(heldChunks.keySet())) releaseChunkTickets(siteId);
        finalizeAttempts.clear();
        placementRetries.clear();
        registry.save();
    }

    public LitematicStructureData structure() { return structure; }
    public int siteCount() { return registry.activeCount(); }
}
