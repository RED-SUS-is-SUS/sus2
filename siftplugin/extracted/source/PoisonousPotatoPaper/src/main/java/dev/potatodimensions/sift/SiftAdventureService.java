package dev.potatodimensions.sift;

import dev.potatodimensions.dimension.DimensionWorlds;
import dev.potatodimensions.dimension.SiftChunkGenerator;
import dev.potatodimensions.dimension.SiftNoise;
import dev.potatodimensions.item.CustomItems;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.DyeColor;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.EndGateway;
import org.bukkit.block.data.type.NoteBlock;
import org.bukkit.block.data.Levelled;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Bee;
import org.bukkit.entity.CaveSpider;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Husk;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Snowball;
import org.bukkit.entity.Rabbit;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Slime;
import org.bukkit.entity.Sniffer;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerBedEnterEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.SmithingInventory;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.Note;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.CompassMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.concurrent.ThreadLocalRandom;

/** Sift regions, tides, Ichor, generated structures, mobs, and progression. */
public final class SiftAdventureService implements Listener {
    public enum Tide { FLOW, ENDURE, THRIVE }

    private final JavaPlugin plugin;
    private final DimensionWorlds dimensions;
    private final CustomItems items;
    private final SiftProgressionService progression;
    private final NamespacedKey cacheLootKey;
    private final NamespacedKey siftMobKey;
    private final NamespacedKey ownerKey;
    private final NamespacedKey surveyKey;
    private final NamespacedKey regionKey;
    private final NamespacedKey tideKey;
    private final NamespacedKey coreCooldownKey;
    private final NamespacedKey soulAbsorptionKey;
    private final NamespacedKey companionGiftKey;
    private final NamespacedKey sifterProvokedKey;
    private final NamespacedKey snifferInfectionKey;
    private final NamespacedKey slabberFedKey;
    private final NamespacedKey siftiteGearKey;
    private final NamespacedKey charoiteEnchantedKey;
    private final NamespacedKey monarchElytraKey;
    private final NamespacedKey monarchLiftCooldownKey;
    private final NamespacedKey riftExpiresKey;
    private final NamespacedKey siftTimeKey;
    private final NamespacedKey siftLastActiveKey;
    private final NamespacedKey riftNextAttemptKey;
    private final NamespacedKey portalAnchorKey;
    private final NamespacedKey portalSequenceKey;
    private final NamespacedKey pendingMiniRiftKey;
    private final NamespacedKey sifterAttackCooldownKey;
    private final NamespacedKey mapGuidanceKey;
    private final NamespacedKey monarchPhaseKey;
    private final NamespacedKey monarchPulseKey;
    private final NamespacedKey slabberGrowthKey;
    private final NamespacedKey blubTrustKey;
    private BossBar monarchBar;
    private final java.util.Map<String, Long> ichorDripTicks = new java.util.HashMap<>();
    private final java.util.Set<Long> pendingItemsAdderChunks = new java.util.HashSet<>();
    private long nextIchorDripScanAt;
    private BukkitTask atmosphereTask;
    private BukkitTask mobTask;
    private BukkitTask riftTask;
    private BukkitTask creatureAbilityTask;

    public SiftAdventureService(JavaPlugin plugin, DimensionWorlds dimensions, CustomItems items,
                                SiftProgressionService progression) {
        this.plugin = plugin;
        this.dimensions = dimensions;
        this.items = items;
        this.progression = progression;
        cacheLootKey = new NamespacedKey(plugin, "sift_cache_looted");
        siftMobKey = new NamespacedKey(plugin, "sift_mob_kind");
        ownerKey = new NamespacedKey(plugin, "sift_companion_owner");
        surveyKey = new NamespacedKey(plugin, "sift_survey_progress");
        regionKey = new NamespacedKey(plugin, "sift_region");
        tideKey = new NamespacedKey(plugin, "sift_tide");
        coreCooldownKey = new NamespacedKey(plugin, "sift_core_cooldown");
        soulAbsorptionKey = new NamespacedKey(plugin, "sift_soul_absorption");
        companionGiftKey = new NamespacedKey(plugin, "sift_companion_last_gift");
        sifterProvokedKey = new NamespacedKey(plugin, "sift_sifter_provoked");
        snifferInfectionKey = new NamespacedKey(plugin, "sift_sniffer_infection_at");
        slabberFedKey = new NamespacedKey(plugin, "sift_slabber_fed");
        siftiteGearKey = new NamespacedKey(plugin, "siftite_gear");
        charoiteEnchantedKey = new NamespacedKey(plugin, "charoite_enchanted");
        monarchElytraKey = new NamespacedKey(plugin, "monarch_elytra");
        monarchLiftCooldownKey = new NamespacedKey(plugin, "monarch_lift_cooldown");
        riftExpiresKey = new NamespacedKey(plugin, "sift_rift_expires_at");
        siftTimeKey = new NamespacedKey(plugin, "sift_time_ms");
        siftLastActiveKey = new NamespacedKey(plugin, "sift_last_active_at");
        riftNextAttemptKey = new NamespacedKey(plugin, "sift_rift_next_attempt");
        portalAnchorKey = new NamespacedKey(plugin, "sift_portal_anchor");
        portalSequenceKey = new NamespacedKey(plugin, "sift_portal_sequence");
        pendingMiniRiftKey = new NamespacedKey(plugin, "sift_mini_rift_items");
        sifterAttackCooldownKey = new NamespacedKey(plugin, "sifter_attack_ready_at");
        mapGuidanceKey = new NamespacedKey(plugin, "sift_map_guidance_at");
        monarchPhaseKey = new NamespacedKey(plugin, "sift_monarch_phase");
        monarchPulseKey = new NamespacedKey(plugin, "sift_monarch_pulse_at");
        slabberGrowthKey = new NamespacedKey(plugin, "sift_slabber_grow_at");
        blubTrustKey = new NamespacedKey(plugin, "sift_blub_trust");
    }

    public void start() {
        atmosphereTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickAtmosphere, 40L, 40L);
        mobTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickMobs, 100L, 100L);
        riftTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickRifts, 1200L, 1200L);
        creatureAbilityTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickSiftCreatureAbilities, 20L, 10L);
    }

    public void shutdown() {
        if (atmosphereTask != null) atmosphereTask.cancel();
        if (mobTask != null) mobTask.cancel();
        if (riftTask != null) riftTask.cancel();
        if (creatureAbilityTask != null) creatureAbilityTask.cancel();
        long now = System.currentTimeMillis();
        World sift = dimensions.get("sift");
        if (sift != null) for (Player player : sift.getPlayers()) {
            accrueSiftTime(player, now);
            player.getPersistentDataContainer().set(siftLastActiveKey, PersistentDataType.LONG, 0L);
        }
        if (monarchBar != null) monarchBar.removeAll();
    }

    public boolean isSiftWorld(World world) {
        World sift = dimensions.get("sift");
        return world != null && sift != null && world.getUID().equals(sift.getUID());
    }

    /** Applies registered ItemsAdder blocks to generated surface palettes and nearby flora. */
    private void applyItemsAdderSurfaceBlocks(World world, int chunkX, int chunkZ) {
        if (!plugin.getConfig().getBoolean("itemsadder.use-custom-blocks", true)) return;
        for (int localX = 0; localX < 16; localX++) {
            int x = chunkX * 16 + localX;
            for (int localZ = 0; localZ < 16; localZ++) {
                int z = chunkZ * 16 + localZ;
                int surfaceY = SiftNoise.surfaceHeight(world.getSeed(), x, z);
                int fromY = Math.max(world.getMinHeight() + 1, surfaceY - 7);
                int toY = Math.min(world.getMaxHeight() - 2, surfaceY + 14);
                for (int y = fromY; y <= toY; y++) {
                    Block block = world.getBlockAt(x, y, z);
                    String customId = CustomItems.naturalSiftDropType(block.getType());
                    if (customId == null && block.getType() == Material.PACKED_ICE) {
                        customId = "sift_block_ichor_snow_block";
                    }
                    if (customId == null || items.isItemsAdderBlock(block)) continue;
                    items.placeItemsAdderBlock(customId, block);
                }
            }
        }
    }

    /** Converts loaded Sift chunks after ItemsAdder finishes loading its custom block registry. */
    public void refreshLoadedChunksForItemsAdder() {
        World sift = dimensions.get("sift");
        if (sift == null || !items.isItemsAdderReady()
                || !plugin.getConfig().getBoolean("itemsadder.use-custom-blocks", true)) return;
        for (long pendingKey : new java.util.HashSet<>(pendingItemsAdderChunks)) {
            int chunkX = (int) (pendingKey >> 32), chunkZ = (int) pendingKey;
            if (!sift.isChunkLoaded(chunkX, chunkZ)) continue;
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (sift.isChunkLoaded(chunkX, chunkZ)) {
                    applyItemsAdderSurfaceBlocks(sift, chunkX, chunkZ);
                    pendingItemsAdderChunks.remove(pendingKey);
                }
            });
        }
    }

    /** Converts already spawned Sift creatures after the ItemsAdder entity registry becomes ready. */
    public void refreshLoadedEntitiesForItemsAdder() {
        if (!items.isItemsAdderReady() || !plugin.getConfig().getBoolean("itemsadder.use-custom-entities", true)) return;
        World sift = dimensions.get("sift");
        if (sift == null) return;
        for (org.bukkit.entity.Entity entity : sift.getEntities()) {
            if (!(entity instanceof LivingEntity living)) continue;
            String kind = living.getPersistentDataContainer().get(siftMobKey, PersistentDataType.STRING);
            if (kind == null || kind.equals(items.itemsAdderEntityId(living))) continue;
            items.applyItemsAdderEntityModel(kind, living);
        }
    }

    private long chunkKey(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffffffffL);
    }

    public Tide tide(World world) {
        if (world == null) return Tide.FLOW;
        long time = Math.floorMod(world.getTime(), 24_000L);
        if (time < 8_000L) return Tide.FLOW;
        if (time < 16_000L) return Tide.ENDURE;
        return Tide.THRIVE;
    }

    public String regionName(Location location) {
        if (location == null || location.getWorld() == null) return "Unknown";
        long seed = location.getWorld().getSeed();
        int x = location.getBlockX(), y = location.getBlockY(), z = location.getBlockZ();
        if (y < 48) {
            return switch (SiftNoise.caveBiome(seed, x, y, z)) {
                case SNIFFER_CAVES -> "Sniffer Caves";
                case ICHOR_CAVES -> "Ichor Caves";
            };
        }
        return switch (SiftNoise.surfaceBiome(seed, x, z)) {
            case CORAL_MEADOW -> "Coral Meadow";
            case CORAL_FOREST -> "Coral Forest";
            case ORGANIC_DESERT -> "Organic Desert";
            case CORRUPTED_SIFT -> "Corrupted Sift";
            case ICHOR_SNOWY_PEAKS -> "Ichor-Snowy Peaks";
            case SOUL_CANYONS -> "Soul Canyons";
            case ICHOR_LAKES -> "Ichor Lakes";
            case OVERGROWN_FOREST -> "Overgrown Forest";
        };
    }

    public int surveyProgress(Player player) {
        int mask = player.getPersistentDataContainer().getOrDefault(surveyKey, PersistentDataType.INTEGER, 0);
        return Integer.bitCount(mask & 0b1_1111);
    }

    public void sendStatus(Player player) {
        player.sendMessage(Component.text("The Sift | " + regionName(player.getLocation())
                + " | Tide: " + tide(player.getWorld()) + " | Structures discovered: " + surveyProgress(player) + "/5"));
        player.sendMessage(Component.text("Explore Abandoned Camps, Ichor Domes, Soulshale Shelters and Towers, and Abandoned Portals."));
        player.sendMessage(Component.text("Find the Sculkers' Lair below ground, recover a Sculkflower, and awaken the Monarch altar."));
        player.sendMessage(Component.text("Use /sift progress to review your story, or /sift map camp|lair to obtain a survey map."));
    }

    public void sendProgress(Player player) {
        if (progression != null) progression.sendProgress(player);
    }

    public void giveExplorerMap(Player player, String kind) {
        if (!isSiftWorld(player.getWorld())) {
            player.sendMessage(Component.text("Explorer maps can only be surveyed while you are in The Sift."));
            return;
        }
        if (!kind.equals("camp") && !kind.equals("lair")) {
            player.sendMessage(Component.text("Choose either camp or lair."));
            return;
        }
        int[] target = findNearestMapTarget(player.getWorld(), player.getLocation().getBlockX(),
                player.getLocation().getBlockZ(), kind, kind.equals("lair") ? 144 : 112);
        if (target == null) {
            player.sendMessage(Component.text("No matching landmark was found in the survey radius. Explore farther and try again."));
            return;
        }
        addReward(player, items.explorerMap(player.getWorld(), kind, target[0], target[1]));
        player.sendMessage(Component.text("Survey map created for " + (kind.equals("lair") ? "the Sculkers' Lair" : "an Abandoned Camp")
                + " at X " + target[0] + ", Z " + target[1] + "."));
    }

    private int[] findNearestMapTarget(World world, int originX, int originZ, String kind, int radiusChunks) {
        int centerX = originX >> 4, centerZ = originZ >> 4;
        double bestDistance = Double.MAX_VALUE;
        int[] best = null;
        long seed = world.getSeed();
        for (int ring = 0; ring <= radiusChunks; ring++) {
            int minX = centerX - ring, maxX = centerX + ring;
            int minZ = centerZ - ring, maxZ = centerZ + ring;
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (ring > 0 && Math.abs(x - centerX) != ring && Math.abs(z - centerZ) != ring) continue;
                    int targetX, targetZ;
                    if (kind.equals("lair")) {
                        SiftChunkGenerator.LairSite site = SiftChunkGenerator.lairForChunk(seed, x, z);
                        if (site == null) continue;
                        targetX = site.worldX(); targetZ = site.worldZ();
                    } else {
                        SiftChunkGenerator.Landmark landmark = SiftChunkGenerator.landmarkForChunk(seed, x, z);
                        if (landmark == null || landmark.type() != 0) continue;
                        targetX = landmark.worldX(); targetZ = landmark.worldZ();
                    }
                    double dx = targetX - originX, dz = targetZ - originZ;
                    double distance = dx * dx + dz * dz;
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = new int[]{targetX, targetZ};
                    }
                }
            }
            // Once a candidate exists and the next ring cannot possibly beat it, stop early.
            if (best != null) {
                double nextRingMin = Math.max(0, (ring + 1) * 16.0 - 23.0);
                if (nextRingMin * nextRingMin > bestDistance) break;
            }
        }
        return best;
    }

    private void sendMapDirection(Player player, int targetX, int targetZ) {
        double dx = targetX - player.getLocation().getX();
        double dz = targetZ - player.getLocation().getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        double angle = Math.toDegrees(Math.atan2(dx, dz));
        String[] compass = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
        int index = Math.floorMod((int) Math.round(angle / 45.0), 8);
        player.sendMessage(Component.text("Map target: X " + targetX + ", Z " + targetZ
                + " | " + compass[index] + " | " + Math.round(distance) + " blocks away."));
    }

    private void showHeldMapGuidance(Player player, long now) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (!items.is(held, "explorer_map_lair") && !items.is(held, "explorer_map_camp")) return;
        long last = player.getPersistentDataContainer().getOrDefault(mapGuidanceKey, PersistentDataType.LONG, 0L);
        if (now - last < 1800L) return;
        Integer x = items.explorerX(held), z = items.explorerZ(held);
        if (x == null || z == null) return;
        player.getPersistentDataContainer().set(mapGuidanceKey, PersistentDataType.LONG, now);
        double dx = x - player.getLocation().getX(), dz = z - player.getLocation().getZ();
        String direction = directionName(Math.toDegrees(Math.atan2(dx, dz)));
        player.sendActionBar(Component.text("Explorer Map  •  " + direction + "  •  " + Math.round(Math.sqrt(dx * dx + dz * dz)) + " blocks"));
    }

    private String directionName(double angle) {
        String[] directions = {"South", "Southwest", "West", "Northwest", "North", "Northeast", "East", "Southeast"};
        int index = Math.floorMod((int) Math.round(angle / 45.0), 8);
        return directions[index];
    }

    @EventHandler
    public void onJoinProgression(PlayerJoinEvent event) {
        if (progression != null) progression.synchronize(event.getPlayer());
    }

    @EventHandler
    public void onRiftTravel(PlayerTeleportEvent event) {
        if (event.getCause() != PlayerTeleportEvent.TeleportCause.END_GATEWAY || event.getTo() == null) return;
        boolean fromSift = isSiftWorld(event.getFrom().getWorld());
        boolean toSift = isSiftWorld(event.getTo().getWorld());
        if (fromSift != toSift && progression != null) progression.award(event.getPlayer(), "rift_walker");
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        // Temporary rifts are stored on their EndGateway block states so expiry survives restarts.
        for (var state : event.getChunk().getTileEntities()) {
            if (state instanceof EndGateway gateway) {
                long expires = gateway.getPersistentDataContainer().getOrDefault(
                        riftExpiresKey, PersistentDataType.LONG, 0L);
                if (expires > 0L && expires <= System.currentTimeMillis()) {
                    state.getBlock().setType(Material.AIR, false);
                }
            }
        }
        if (!isSiftWorld(event.getWorld())) return;
        if (event.isNewChunk() || pendingItemsAdderChunks.contains(chunkKey(event.getChunk().getX(), event.getChunk().getZ()))) {
            World chunkWorld = event.getWorld();
            int chunkX = event.getChunk().getX(), chunkZ = event.getChunk().getZ();
            long pendingKey = chunkKey(chunkX, chunkZ);
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!chunkWorld.isChunkLoaded(chunkX, chunkZ)) return;
                if (items.isItemsAdderReady()) {
                    applyItemsAdderSurfaceBlocks(chunkWorld, chunkX, chunkZ);
                    pendingItemsAdderChunks.remove(pendingKey);
                } else if (plugin.getConfig().getBoolean("itemsadder.use-custom-blocks", true)) {
                    pendingItemsAdderChunks.add(pendingKey);
                }
            });
        }
        SiftChunkGenerator.LairSite lair = SiftChunkGenerator.lairForChunk(
                event.getWorld().getSeed(), event.getChunk().getX(), event.getChunk().getZ());
        if (lair != null) {
            for (var state : event.getChunk().getTileEntities()) {
                if (state instanceof Chest chest && state.getX() == lair.worldX()
                        && state.getY() == lair.worldY() + 1 && state.getZ() == lair.worldZ() + 3
                        && !chest.getPersistentDataContainer().has(cacheLootKey, PersistentDataType.BYTE)) {
                    fillLairCache(chest);
                }
            }
        }
        SiftChunkGenerator.Landmark landmark = SiftChunkGenerator.landmarkForChunk(
                event.getWorld().getSeed(), event.getChunk().getX(), event.getChunk().getZ());
        if (landmark == null) return;
        int chestX = landmark.worldX();
        int chestY = landmark.worldY() + 1;
        int chestZ = switch (landmark.type()) {
            case 1 -> landmark.worldZ() + 1; // Ichor Dome
            case 4 -> landmark.worldZ() + 2; // Abandoned Portal
            default -> landmark.worldZ();
        };
        for (var state : event.getChunk().getTileEntities()) {
            if (!(state instanceof Chest chest)) continue;
            if (state.getX() != chestX || state.getY() != chestY || state.getZ() != chestZ) continue;
            if (chest.getPersistentDataContainer().has(cacheLootKey, PersistentDataType.BYTE)) continue;
            fillStructureCache(chest, landmark.type());
        }
    }

    private void fillStructureCache(Chest chest, int structureType) {
        Inventory inventory = chest.getBlockInventory();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        addCacheItem(inventory, items.charoite(random.nextInt(1, 4)), random);
        addCacheItem(inventory, items.siftShard(random.nextInt(2, 5)), random);
        if (random.nextDouble() < 0.52) addCacheItem(inventory, items.soulBlock(random.nextInt(1, 3)), random);
        if (random.nextDouble() < 0.36) addCacheItem(inventory, items.echoShard(), random);
        if (random.nextDouble() < 0.28) addCacheItem(inventory, items.sifterHide(random.nextInt(1, 3)), random);
        if (random.nextDouble() < 0.18) addCacheItem(inventory, items.siftiteNugget(1), random);
        if (structureType == 4 && random.nextDouble() < 0.40) {
            addCacheItem(inventory, items.siftiteTemplate(), random);
        }
        if (structureType == 4 && random.nextDouble() < 0.50) {
            addCacheItem(inventory, items.riftDisc(), random);
        }
        if (structureType == 0 && random.nextDouble() < 0.28) {
            ItemStack map = createExplorerMap(chest.getWorld(), chest.getX(), chest.getZ(), "lair");
            if (map != null) addCacheItem(inventory, map, random);
        }
        if (structureType == 4 && random.nextDouble() < 0.30) {
            ItemStack map = createExplorerMap(chest.getWorld(), chest.getX(), chest.getZ(), "camp");
            if (map != null) addCacheItem(inventory, map, random);
        }
        chest.getPersistentDataContainer().set(cacheLootKey, PersistentDataType.BYTE, (byte) 1);
        chest.update(true, false);
    }

    private void fillLairCache(Chest chest) {
        Inventory inventory = chest.getBlockInventory();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        addCacheItem(inventory, items.sculkFlower(), random);
        addCacheItem(inventory, items.monarchTemplate(), random);
        addCacheItem(inventory, items.echoShard(), random);
        addCacheItem(inventory, items.soulBlock(random.nextInt(2, 5)), random);
        addCacheItem(inventory, items.charoite(random.nextInt(3, 7)), random);
        if (random.nextBoolean()) addCacheItem(inventory, items.siftiteNugget(1), random);
        ItemStack campMap = createExplorerMap(chest.getWorld(), chest.getX(), chest.getZ(), "camp");
        if (campMap != null) addCacheItem(inventory, campMap, random);
        chest.getPersistentDataContainer().set(cacheLootKey, PersistentDataType.BYTE, (byte) 1);
        chest.update(true, false);
    }

    private ItemStack createExplorerMap(World world, int originX, int originZ, String kind) {
        int[] target = findNearestMapTarget(world, originX, originZ, kind, kind.equals("lair") ? 144 : 112);
        return target == null ? null : items.explorerMap(world, kind, target[0], target[1]);
    }

    private void addCacheItem(Inventory inventory, ItemStack item, ThreadLocalRandom random) {
        int start = random.nextInt(inventory.getSize());
        for (int offset = 0; offset < inventory.getSize(); offset++) {
            int slot = (start + offset) % inventory.getSize();
            if (inventory.getItem(slot) == null) {
                inventory.setItem(slot, item);
                return;
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (!isSiftWorld(event.getBlock().getWorld())) return;
        Block block = event.getBlock();
        if (block.getType() == Material.DEEPSLATE_LAPIS_ORE) {
            event.setDropItems(false);
            event.setExpToDrop(2);
            block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5),
                    items.charoite(ThreadLocalRandom.current().nextInt(1, 4)));
        } else if (block.getType() == Material.BONE_BLOCK && ThreadLocalRandom.current().nextDouble() < 0.72) {
            block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5),
                    items.fossilFragment(ThreadLocalRandom.current().nextInt(1, 3)));
        } else if (block.getType() == Material.ANCIENT_DEBRIS) {
            event.setDropItems(false);
            block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), items.siftiteNugget(1));
            if (progression != null) progression.award(event.getPlayer(), "siftite_miner");
        } else if (block.getType() == Material.SWEET_BERRY_BUSH
                && block.getBlockData() instanceof Ageable ageable
                && ageable.getAge() >= ageable.getMaximumAge()) {
            event.setDropItems(false);
            block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5),
                    items.blubbyBerries(ThreadLocalRandom.current().nextInt(1, 4)));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEchoGolemBuild(BlockPlaceEvent event) {
        Block pumpkin = event.getBlockPlaced();
        if (!isSiftWorld(pumpkin.getWorld()) || pumpkin.getType() != Material.CARVED_PUMPKIN) return;
        Block lower = pumpkin.getRelative(0, -1, 0);
        Block base = pumpkin.getRelative(0, -2, 0);
        if (lower.getType() != Material.POLISHED_DEEPSLATE || base.getType() != Material.POLISHED_DEEPSLATE) return;
        Location spawnAt = pumpkin.getLocation().add(0.5, -1.0, 0.5);
        pumpkin.setType(Material.AIR, false);
        lower.setType(Material.AIR, false);
        base.setType(Material.AIR, false);
        spawnEchoGolem(spawnAt);
        pumpkin.getWorld().playSound(spawnAt, org.bukkit.Sound.BLOCK_SCULK_CATALYST_BLOOM, 1.0f, 0.75f);
        event.getPlayer().sendMessage(Component.text("You assembled an Echo Golem. Use an Echo Shard to bond with it."));
    }

    @EventHandler(ignoreCancelled = true)
    public void onRightClick(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        if (event.getClickedBlock() != null && handleSonorousNoteBlock(event, player)) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack held = event.getItem();
        if (held == null) return;

        if (held.getType() == Material.GOAT_HORN && !isSiftWorld(player.getWorld())
                && startAncientCityPortal(player)) {
            event.setCancelled(true);
            return;
        }

        if (items.is(held, "sift_core")) {
            activateCore(player);
            return;
        }
        if (items.is(held, "sift_compass")) {
            bindCompass(player, held);
            return;
        }
        if (items.is(held, "charoite") && event.getClickedBlock() != null
                && event.getClickedBlock().getType() == Material.ENCHANTING_TABLE) {
            event.setCancelled(true);
            applyCharoiteEnchant(player, held);
            return;
        }
        if (items.is(held, "soul_absorption_1") || items.is(held, "soul_absorption_2")) {
            applySoulAbsorption(player, held);
            event.setCancelled(true);
            return;
        }
        if (items.is(held, "explorer_map_lair") || items.is(held, "explorer_map_camp")) {
            Integer x = items.explorerX(held), z = items.explorerZ(held);
            if (x != null && z != null) sendMapDirection(player, x, z);
            // Do not cancel: vanilla must still open the actual filled map view.
            return;
        }
        if (items.is(held, "sculkflower") && isSiftWorld(player.getWorld())
                && event.getClickedBlock() != null && isMonarchTotem(event.getClickedBlock())) {
            event.setCancelled(true);
            consumeOne(held);
            spawnMonarch(event.getClickedBlock().getLocation().add(0.5, 2.0, 0.5));
            if (progression != null) progression.award(player, "monarch_awakened");
            return;
        }
        if (items.is(held, "ichor_snowball")) {
            event.setCancelled(true);
            held.setAmount(Math.max(0, held.getAmount() - 1));
            Snowball projectile = player.launchProjectile(Snowball.class);
            projectile.setItem(new ItemStack(Material.SNOWBALL));
            projectile.getPersistentDataContainer().set(siftMobKey, PersistentDataType.STRING, "ichor_snowball");
            return;
        }
        if (isSiftWorld(player.getWorld()) && event.getClickedBlock() != null
                && items.is(held, "ichor_bucket")) {
            event.setCancelled(true);
            Block clicked = event.getClickedBlock();
            if (clicked.getType() == Material.CAULDRON) {
                clicked.setType(Material.WATER_CAULDRON, false);
                if (clicked.getBlockData() instanceof Levelled levelled) {
                    levelled.setLevel(levelled.getMaximumLevel());
                    clicked.setBlockData(levelled, false);
                }
                clicked.getRelative(0, -1, 0).setType(ICHOR_FLOOR_MARKER, false);
                consumeOne(held);
                giveBack(player, new ItemStack(Material.BUCKET));
                return;
            }
            Block target = clicked.getRelative(event.getBlockFace());
            if (target.getType().isAir() || target.isPassable()) {
                target.setType(Material.WATER, false);
                target.getRelative(0, -1, 0).setType(ICHOR_FLOOR_MARKER, false);
                consumeOne(held);
                giveBack(player, new ItemStack(Material.BUCKET));
                player.playSound(player.getLocation(), org.bukkit.Sound.ITEM_BUCKET_EMPTY, 1.0f, 0.9f);
            }
            return;
        }
        if (held.getType() == Material.BUCKET && isSiftWorld(player.getWorld())
                && event.getClickedBlock() != null && isIchorWater(event.getClickedBlock())
                && isSourceWater(event.getClickedBlock())) {
            event.setCancelled(true);
            Block source = event.getClickedBlock();
            source.setType(Material.AIR, false);
            source.getRelative(0, -1, 0).setType(Material.AIR, false);
            consumeOne(held);
            giveBack(player, items.ichorBucket());
            player.playSound(player.getLocation(), org.bukkit.Sound.ITEM_BUCKET_FILL, 1.0f, 0.9f);
            return;
        }
        if (held.getType() == Material.GLASS_BOTTLE && isSiftWorld(player.getWorld())
                && event.getClickedBlock() != null
                && (isIchorWater(event.getClickedBlock()) || isIchorCauldron(event.getClickedBlock()))) {
            event.setCancelled(true);
            if (isIchorCauldron(event.getClickedBlock())) lowerCauldronLevel(event.getClickedBlock());
            held.setAmount(held.getAmount() - 1);
            giveBack(player, items.ichorBottle());
            player.playSound(player.getLocation(), org.bukkit.Sound.ITEM_BOTTLE_FILL, 1.0f, 0.9f);
        }
    }

    // --- Mielon's Ancient City melody portal (Paper approximation) ---
    private boolean startAncientCityPortal(Player player) {
        World world = player.getWorld();
        if (world.getEnvironment() != World.Environment.NORMAL || player.getLocation().getBlockY() > 0) return false;
        Block anchor = findReinforcedDeepslate(world, player.getLocation(), 12);
        if (anchor == null || anchor.getY() > 0) return false;
        // Ancient City centers are in the Deep Dark. Requiring that biome prevents Goat Horns
        // in ordinary caves from unexpectedly starting the ritual.
        if (world.getBiome(anchor.getLocation()) != org.bukkit.block.Biome.DEEP_DARK) return false;

        for (int i = 0; i < 8; i++) {
            Block sonorous = world.getBlockAt(anchor.getX() - 4 + i, anchor.getY() - 1, anchor.getZ() + 3);
            sonorous.setType(Material.REINFORCED_DEEPSLATE, false);
            Block note = sonorous.getRelative(0, 1, 0);
            if (note.getType() != Material.NOTE_BLOCK) note.setType(Material.AIR, false);
        }
        player.getPersistentDataContainer().set(portalAnchorKey, PersistentDataType.STRING,
                world.getName() + "|" + anchor.getX() + "|" + anchor.getY() + "|" + anchor.getZ());
        player.getPersistentDataContainer().set(portalSequenceKey, PersistentDataType.INTEGER, 0);
        Location singerAt = anchor.getLocation().add(0.5, 1.0, 2.0);
        spawnSinger(singerAt);
        world.playSound(anchor.getLocation(), org.bukkit.Sound.ITEM_GOAT_HORN_SOUND_0, 1.0f, 0.75f);
        world.spawnParticle(Particle.SONIC_BOOM, anchor.getLocation().add(0.5, 1.0, 0.5), 1);
        player.sendMessage(Component.text("A Singer awakens eight Sonorous Deepslate pads. Place a Note Block on each pad."));
        player.sendMessage(Component.text("Tune them to notes 1–8, then play: 1 → 3 → 7 → 6 → 5 → 2 → 4 → 8."));
        return true;
    }

    private Block findReinforcedDeepslate(World world, Location center, int radius) {
        Block closest = null;
        double best = Double.MAX_VALUE;
        int cx = center.getBlockX(), cy = center.getBlockY(), cz = center.getBlockZ();
        for (int x = cx - radius; x <= cx + radius; x++) {
            for (int y = Math.max(world.getMinHeight(), cy - 6); y <= Math.min(world.getMaxHeight() - 1, cy + 4); y++) {
                for (int z = cz - radius; z <= cz + radius; z++) {
                    if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
                    Block block = world.getBlockAt(x, y, z);
                    if (block.getType() != Material.REINFORCED_DEEPSLATE) continue;
                    double distance = block.getLocation().distanceSquared(center);
                    if (distance < best) { best = distance; closest = block; }
                }
            }
        }
        return closest;
    }

    private boolean handleSonorousNoteBlock(PlayerInteractEvent event, Player player) {
        Block block = event.getClickedBlock();
        if (block == null || block.getType() != Material.NOTE_BLOCK
                || block.getRelative(0, -1, 0).getType() != Material.REINFORCED_DEEPSLATE) return false;
        String anchorText = player.getPersistentDataContainer().get(portalAnchorKey, PersistentDataType.STRING);
        int[] anchor = parsePortalAnchor(anchorText, block.getWorld());
        if (anchor == null || !isSonorousPad(block, anchor)) return false;
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && event.getHand() == EquipmentSlot.HAND) {
            event.setCancelled(true);
            if (block.getBlockData() instanceof NoteBlock noteBlock) {
                int next = (noteBlock.getNote().getId() + 1) % 8;
                noteBlock.setNote(new Note(next));
                block.setBlockData(noteBlock, false);
                block.getWorld().playNote(block.getLocation().add(0.5, 1.0, 0.5), org.bukkit.Instrument.BELL, new Note(next));
                player.sendActionBar(Component.text("Sonorous note tuned to " + (next + 1)));
            }
            return true;
        }
        if (event.getAction() == Action.LEFT_CLICK_BLOCK) {
            event.setCancelled(true);
            if (!allEightNoteBlocksPresent(block.getWorld(), anchor)) {
                player.sendMessage(Component.text("Place Note Blocks on all eight Sonorous Deepslate pads first."));
                return true;
            }
            int note = block.getBlockData() instanceof NoteBlock data ? data.getNote().getId() : -1;
            int[] melody = {0, 2, 6, 5, 4, 1, 3, 7};
            int progress = player.getPersistentDataContainer().getOrDefault(portalSequenceKey, PersistentDataType.INTEGER, 0);
            if (note != melody[progress]) {
                player.getPersistentDataContainer().set(portalSequenceKey, PersistentDataType.INTEGER, 0);
                block.getWorld().playSound(block.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 0.55f);
                player.sendMessage(Component.text("The melody falters. Start again at note 1."));
                return true;
            }
            player.getPersistentDataContainer().set(portalSequenceKey, PersistentDataType.INTEGER, progress + 1);
            block.getWorld().playNote(block.getLocation().add(0.5, 1.0, 0.5), org.bukkit.Instrument.BELL, new Note(note));
            player.sendActionBar(Component.text("Sift melody: " + (progress + 1) + "/8"));
            if (progress + 1 == melody.length) {
                player.getPersistentDataContainer().set(portalSequenceKey, PersistentDataType.INTEGER, 0);
                openAncientCityGateway(player, block.getWorld(), anchor);
            }
            return true;
        }
        return false;
    }

    private int[] parsePortalAnchor(String text, World world) {
        if (text == null) return null;
        String[] parts = text.split("\\|");
        if (parts.length != 4 || !parts[0].equals(world.getName())) return null;
        try { return new int[]{Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3])}; }
        catch (NumberFormatException ignored) { return null; }
    }

    private boolean isSonorousPad(Block noteBlock, int[] anchor) {
        int index = noteBlock.getX() - (anchor[0] - 4);
        return index >= 0 && index < 8 && noteBlock.getY() == anchor[1]
                && noteBlock.getZ() == anchor[2] + 3;
    }

    private boolean allEightNoteBlocksPresent(World world, int[] anchor) {
        for (int i = 0; i < 8; i++) {
            Block base = world.getBlockAt(anchor[0] - 4 + i, anchor[1] - 1, anchor[2] + 3);
            if (base.getType() != Material.REINFORCED_DEEPSLATE
                    || base.getRelative(0, 1, 0).getType() != Material.NOTE_BLOCK) return false;
        }
        return true;
    }

    private void openAncientCityGateway(Player player, World overworld, int[] anchor) {
        World sift = dimensions.get("sift");
        if (sift == null) {
            player.sendMessage(Component.text("The Sift world is unavailable; the melody was accepted but no gateway could open."));
            return;
        }
        Location overworldFeet = safeFeetNear(overworld, anchor[0], anchor[2], anchor[1] + 1, 4);
        Location siftFeet = safeFeetNear(sift, anchor[0], anchor[2], SiftNoise.surfaceHeight(sift.getSeed(), anchor[0], anchor[2]) + 1, 8);
        if (overworldFeet == null || siftFeet == null) {
            player.sendMessage(Component.text("The melody rings true, but the portal has no safe landing space nearby."));
            return;
        }
        Block from = overworldFeet.getBlock();
        Block to = siftFeet.getBlock();
        if (!createGateway(from, to.getLocation().add(0.5, 1.0, 0.5), 0L)
                || !createGateway(to, from.getLocation().add(0.5, 1.0, 0.5), 0L)) {
            if (from.getType() == Material.END_GATEWAY) from.setType(Material.AIR, false);
            if (to.getType() == Material.END_GATEWAY) to.setType(Material.AIR, false);
            player.sendMessage(Component.text("The gateway could not stabilize here. Clear a safe 1×2 space and try again."));
            return;
        }
        overworld.playSound(overworldFeet, org.bukkit.Sound.BLOCK_END_PORTAL_SPAWN, 1.0f, 0.8f);
        overworld.spawnParticle(Particle.PORTAL, overworldFeet, 80, 1.0, 1.5, 1.0, 0.08);
        player.sendMessage(Component.text("The melody is answered. The Ancient City portal to The Sift has opened."));
    }

    // --- Five-minute natural Rifts and Mini Rift recovery ---
    private void accrueSiftTime(Player player, long now) {
        long last = player.getPersistentDataContainer().getOrDefault(siftLastActiveKey, PersistentDataType.LONG, 0L);
        if (last > 0L && now > last) {
            long total = player.getPersistentDataContainer().getOrDefault(siftTimeKey, PersistentDataType.LONG, 0L);
            player.getPersistentDataContainer().set(siftTimeKey, PersistentDataType.LONG, total + Math.min(now - last, 120_000L));
        }
        player.getPersistentDataContainer().set(siftLastActiveKey, PersistentDataType.LONG, isSiftWorld(player.getWorld()) ? now : 0L);
    }

    private void tickRifts() {
        long now = System.currentTimeMillis();
        World sift = dimensions.get("sift");
        World overworld = dimensions.fallbackWorld();
        if (sift == null || overworld == null) return;
        for (Player player : sift.getPlayers()) {
            accrueSiftTime(player, now);
            long spent = player.getPersistentDataContainer().getOrDefault(siftTimeKey, PersistentDataType.LONG, 0L);
            if (spent < 5 * 60_000L) continue;
            long next = player.getPersistentDataContainer().getOrDefault(riftNextAttemptKey, PersistentDataType.LONG, 0L);
            if (now < next) continue;
            player.getPersistentDataContainer().set(riftNextAttemptKey, PersistentDataType.LONG, now + 180_000L);
            if (ThreadLocalRandom.current().nextInt(3) != 0) continue;
            spawnNaturalRift(player, overworld, sift, now + 5 * 60_000L);
        }
        cleanupExpiredRifts(sift, now);
        if (overworld != sift) cleanupExpiredRifts(overworld, now);
    }

    private void spawnNaturalRift(Player player, World overworld, World sift, long expiresAt) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double angle = random.nextDouble(0, Math.PI * 2.0);
        int distance = random.nextInt(22, 39);
        int x = player.getLocation().getBlockX() + (int) Math.round(Math.cos(angle) * distance);
        int z = player.getLocation().getBlockZ() + (int) Math.round(Math.sin(angle) * distance);
        Location siftFeet = safeFeetNear(sift, x, z, SiftNoise.surfaceHeight(sift.getSeed(), x, z) + 1, 8);
        Location overworldFeet = safeFeetNear(overworld, x, z, overworld.getHighestBlockYAt(x, z) + 1, 12);
        if (siftFeet == null || overworldFeet == null) return;
        Block a = siftFeet.getBlock(), b = overworldFeet.getBlock();
        if (!createGateway(a, b.getLocation().add(0.5, 1.0, 0.5), expiresAt)
                || !createGateway(b, a.getLocation().add(0.5, 1.0, 0.5), expiresAt)) {
            if (a.getType() == Material.END_GATEWAY) a.setType(Material.AIR, false);
            if (b.getType() == Material.END_GATEWAY) b.setType(Material.AIR, false);
            return;
        }
        sift.spawnParticle(Particle.PORTAL, siftFeet, 65, 1.0, 1.3, 1.0, 0.08);
        sift.playSound(siftFeet, org.bukkit.Sound.BLOCK_END_PORTAL_SPAWN, 0.8f, 1.25f);
        player.sendMessage(Component.text("An unstable Rift has opened nearby. It will collapse in five minutes."));
    }

    private Location safeFeetNear(World world, int x, int z, int preferredY, int radius) {
        for (int r = 0; r <= radius; r++) {
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (r > 0 && Math.abs(dx) != r && Math.abs(dz) != r) continue;
                int bx = x + dx, bz = z + dz;
                if (!world.isChunkLoaded(bx >> 4, bz >> 4)) world.getChunkAt(bx >> 4, bz >> 4);
                int groundY = Math.max(world.getMinHeight() + 1,
                        Math.min(world.getMaxHeight() - 3, world.getHighestBlockYAt(bx, bz)));
                if (preferredY > world.getMinHeight() && preferredY < world.getMaxHeight() - 2) {
                    int proposedGround = preferredY - 1;
                    if (proposedGround >= world.getMinHeight() && world.getBlockAt(bx, proposedGround, bz).getType().isSolid()) {
                        groundY = proposedGround;
                    }
                }
                Block ground = world.getBlockAt(bx, groundY, bz);
                Block feet = ground.getRelative(0, 1, 0);
                Block head = ground.getRelative(0, 2, 0);
                if (ground.isLiquid() || !ground.getType().isSolid() || !feet.isPassable() || !head.isPassable()) continue;
                return feet.getLocation().add(0.5, 0.0, 0.5);
            }
        }
        return null;
    }

    private boolean createGateway(Block gatewayBlock, Location exit, long expiresAt) {
        if (gatewayBlock == null || exit == null || (!gatewayBlock.getType().isAir() && !gatewayBlock.isPassable())) return false;
        gatewayBlock.setType(Material.END_GATEWAY, false);
        if (!(gatewayBlock.getState() instanceof EndGateway gateway)) {
            gatewayBlock.setType(Material.AIR, false);
            return false;
        }
        gateway.setExitLocation(exit);
        gateway.setExactTeleport(true);
        if (expiresAt > 0L) gateway.getPersistentDataContainer().set(riftExpiresKey, PersistentDataType.LONG, expiresAt);
        return gateway.update(true, false);
    }

    private void cleanupExpiredRifts(World world, long now) {
        for (org.bukkit.Chunk chunk : world.getLoadedChunks()) {
            for (var state : chunk.getTileEntities()) {
                if (state instanceof EndGateway gateway) {
                    long expiry = gateway.getPersistentDataContainer().getOrDefault(riftExpiresKey, PersistentDataType.LONG, 0L);
                    if (expiry > 0L && expiry <= now) state.getBlock().setType(Material.AIR, false);
                }
            }
        }
    }

    private void bindCompass(Player player, ItemStack stack) {
        if (!isSiftWorld(player.getWorld())) {
            player.sendMessage(Component.text("The Sift Compass only binds while you are inside The Sift."));
            return;
        }
        if (!(stack.getItemMeta() instanceof CompassMeta meta)) return;
        meta.setLodestone(dimensions.get("sift").getSpawnLocation());
        meta.setLodestoneTracked(false);
        stack.setItemMeta(meta);
        player.sendActionBar(Component.text("Sift Compass bound to the entrance."));
    }

    private void applyCharoiteEnchant(Player player, ItemStack charoite) {
        ItemStack target = player.getInventory().getItemInOffHand();
        if (target == null || target.getType().isAir() || player.getLevel() < 20) {
            player.sendMessage(Component.text("Place an enchanted item in your offhand and have 20 levels to use Charoite."));
            return;
        }
        var meta = target.getItemMeta();
        boolean upgraded = false;
        for (var entry : meta.getEnchants().entrySet()) {
            Enchantment enchantment = entry.getKey();
            int current = entry.getValue();
            if (current < enchantment.getMaxLevel()) {
                target.addUnsafeEnchantment(enchantment, current + 1);
                upgraded = true;
            }
        }
        if (!upgraded) {
            player.sendMessage(Component.text("This item has no enchantment that Charoite can increase."));
            return;
        }
        var updatedMeta = target.getItemMeta();
        updatedMeta.getPersistentDataContainer().set(charoiteEnchantedKey, PersistentDataType.BYTE, (byte) 1);
        target.setItemMeta(updatedMeta);
        player.setLevel(player.getLevel() - 20);
        consumeOne(charoite);
        player.sendMessage(Component.text("Charoite raised every eligible enchantment by one level. This item cannot be combined in an anvil."));
        if (progression != null) progression.award(player, "charoite_enchant");
        player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.1f);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSiftSmithingResult(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || event.getSlot() != 3
                || !(event.getInventory() instanceof SmithingInventory)) return;
        ItemStack result = event.getCurrentItem();
        if (result == null || !result.hasItemMeta()) return;
        var pdc = result.getItemMeta().getPersistentDataContainer();
        if (pdc.has(siftiteGearKey, PersistentDataType.BYTE) && progression != null) {
            progression.award(player, "siftite_upgrade");
        }
        if (pdc.has(monarchElytraKey, PersistentDataType.BYTE) && progression != null) {
            progression.award(player, "monarch_elytra");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        if (hasCharoiteEnchantment(event.getInventory().getFirstItem())
                || hasCharoiteEnchantment(event.getInventory().getSecondItem())) {
            event.setResult(null);
        }
    }

    private boolean hasCharoiteEnchantment(ItemStack stack) {
        return stack != null && stack.hasItemMeta()
                && stack.getItemMeta().getPersistentDataContainer().has(charoiteEnchantedKey, PersistentDataType.BYTE);
    }

    private boolean isNetheriteEquipment(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) return false;
        String name = stack.getType().name();
        return name.equals("NETHERITE_SWORD") || name.equals("NETHERITE_PICKAXE")
                || name.equals("NETHERITE_AXE") || name.equals("NETHERITE_SHOVEL")
                || name.equals("NETHERITE_HOE") || name.equals("NETHERITE_HELMET")
                || name.equals("NETHERITE_CHESTPLATE") || name.equals("NETHERITE_LEGGINGS")
                || name.equals("NETHERITE_BOOTS");
    }

    @EventHandler(ignoreCancelled = true)
    public void onPrepareSiftiteSmithing(PrepareSmithingEvent event) {
        ItemStack template = event.getInventory().getInputTemplate();
        ItemStack equipment = event.getInventory().getInputEquipment();
        ItemStack mineral = event.getInventory().getInputMineral();
        if (!items.is(template, "siftite_template") || !items.is(mineral, "siftite_ingot")
                || !isNetheriteEquipment(equipment)) return;
        ItemStack result = equipment.clone();
        var meta = result.getItemMeta();
        meta.getPersistentDataContainer().set(siftiteGearKey, PersistentDataType.BYTE, (byte) 1);
        meta.lore(java.util.List.of(Component.text("Upgraded with Siftite from The Sift."),
                Component.text("A rare endgame upgrade for Netherite equipment.")));
        result.setItemMeta(meta);
        event.setResult(result);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPrepareMonarchElytraSmithing(PrepareSmithingEvent event) {
        ItemStack template = event.getInventory().getInputTemplate();
        ItemStack equipment = event.getInventory().getInputEquipment();
        ItemStack mineral = event.getInventory().getInputMineral();
        if (!items.is(template, "monarch_template") || !items.is(mineral, "monarch_membrane")
                || equipment == null || equipment.getType() != Material.ELYTRA) return;
        ItemStack result = equipment.clone();
        var meta = result.getItemMeta();
        meta.getPersistentDataContainer().set(monarchElytraKey, PersistentDataType.BYTE, (byte) 1);
        meta.displayName(Component.text("Monarch Elytra"));
        meta.lore(java.util.List.of(Component.text("A membrane-bound Elytra from the Monarch."),
                Component.text("While gliding, sneak to gain a burst of lift.")));
        result.setItemMeta(meta);
        event.setResult(result);
    }

    @EventHandler(ignoreCancelled = true)
    public void onMonarchElytraLift(PlayerToggleSneakEvent event) {
        Player player = event.getPlayer();
        if (!event.isSneaking() || !player.isGliding()) return;
        ItemStack chest = player.getInventory().getChestplate();
        if (chest == null || !chest.hasItemMeta()
                || !chest.getItemMeta().getPersistentDataContainer().has(monarchElytraKey, PersistentDataType.BYTE)) return;
        long now = System.currentTimeMillis();
        long ready = player.getPersistentDataContainer().getOrDefault(monarchLiftCooldownKey, PersistentDataType.LONG, 0L);
        if (ready > now) return;
        player.getPersistentDataContainer().set(monarchLiftCooldownKey, PersistentDataType.LONG, now + 1_500L);
        Vector velocity = player.getVelocity();
        player.setVelocity(new Vector(velocity.getX(), Math.min(1.0, velocity.getY() + 0.58), velocity.getZ()));
        player.getWorld().playSound(player.getLocation(), org.bukkit.Sound.ENTITY_PHANTOM_FLAP, 0.7f, 1.35f);
        player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation(), 10, 0.35, 0.25, 0.35, 0.02);
    }

    private void applySoulAbsorption(Player player, ItemStack scroll) {
        ItemStack chestplate = player.getInventory().getChestplate();
        if (chestplate == null || chestplate.getType().isAir()) {
            player.sendMessage(Component.text("Wear a chestplate before using this scroll."));
            return;
        }
        int level = items.is(scroll, "soul_absorption_2") ? 2 : 1;
        var meta = chestplate.getItemMeta();
        meta.getPersistentDataContainer().set(soulAbsorptionKey, PersistentDataType.INTEGER, level);
        chestplate.setItemMeta(meta);
        scroll.setAmount(scroll.getAmount() - 1);
        player.sendMessage(Component.text("Soul Absorption " + (level == 1 ? "I" : "II") + " applied to your chestplate."));
    }

    private int soulAbsorptionLevel(Player player) {
        ItemStack chestplate = player.getInventory().getChestplate();
        if (chestplate == null || !chestplate.hasItemMeta()) return 0;
        return chestplate.getItemMeta().getPersistentDataContainer()
                .getOrDefault(soulAbsorptionKey, PersistentDataType.INTEGER, 0);
    }

    private boolean isIchorWater(Block block) {
        if (block.getType() != Material.WATER) return false;
        for (int depth = 1; depth <= 4; depth++) {
            Material below = block.getRelative(0, -depth, 0).getType();
            if (below == Material.CYAN_GLAZED_TERRACOTTA || below == Material.PRISMARINE) return true;
            if (below != Material.WATER && below != Material.CLAY) return false;
        }
        return false;
    }

    private static final Material ICHOR_FLOOR_MARKER = Material.CYAN_GLAZED_TERRACOTTA;

    private boolean isSourceWater(Block block) {
        if (block.getType() != Material.WATER) return false;
        return !(block.getBlockData() instanceof Levelled levelled) || levelled.getLevel() == 0;
    }

    private boolean isIchorCauldron(Block block) {
        return block.getType() == Material.WATER_CAULDRON
                && block.getRelative(0, -1, 0).getType() == ICHOR_FLOOR_MARKER;
    }

    private void lowerCauldronLevel(Block cauldron) {
        if (!(cauldron.getBlockData() instanceof Levelled levelled)) return;
        int next = Math.max(0, levelled.getLevel() - 1);
        if (next == 0) cauldron.setType(Material.CAULDRON, false);
        else {
            levelled.setLevel(next);
            cauldron.setBlockData(levelled, false);
        }
    }

    private void giveBack(Player player, ItemStack stack) {
        player.getInventory().addItem(stack).values()
                .forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
    }

    private boolean isMonarchTotem(Block altar) {
        if (altar.getType() != Material.SCULK_CATALYST) return false;
        Block[] soulBlocks = {altar.getRelative(0, -1, -2), altar.getRelative(0, -1, 2),
                altar.getRelative(-2, -1, 0), altar.getRelative(2, -1, 0)};
        for (Block block : soulBlocks) if (block.getType() != Material.SOUL_SOIL) return false;
        Block[] soulshale = {altar.getRelative(-1, -1, -1), altar.getRelative(1, -1, -1),
                altar.getRelative(-1, -1, 1), altar.getRelative(1, -1, 1)};
        for (Block block : soulshale) if (block.getType() != Material.POLISHED_DEEPSLATE) return false;
        Block ichorMarker = altar.getRelative(1, 0, 0);
        return (ichorMarker.getType() == Material.CYAN_GLAZED_TERRACOTTA
                || ichorMarker.getType() == Material.PRISMARINE)
                && ichorMarker.getRelative(0, 1, 0).getType() == Material.WATER;
    }

    private void spawnMonarch(Location location) {
        location.getWorld().spawn(location, Phantom.class, CreatureSpawnEvent.SpawnReason.CUSTOM, false, monarch -> {
            tagMob(monarch, "monarch");
            monarch.customName(Component.text("The Monarch"));
            monarch.setCustomNameVisible(true);
            monarch.setPersistent(true);
            monarch.setRemoveWhenFarAway(false);
            setAttribute(monarch, Attribute.MAX_HEALTH, 220.0);
            setAttribute(monarch, Attribute.ATTACK_DAMAGE, 12.0);
            setAttribute(monarch, Attribute.MOVEMENT_SPEED, 0.32);
            monarch.setHealth(220.0);
            items.applyItemsAdderEntityModel("monarch", monarch);
        });
        if (monarchBar == null) monarchBar = Bukkit.createBossBar("The Monarch", BarColor.PURPLE, BarStyle.SEGMENTED_10);
        monarchBar.setVisible(true);
        for (Player player : location.getWorld().getPlayers()) {
            if (player.getLocation().distanceSquared(location) <= 48 * 48) monarchBar.addPlayer(player);
        }
        location.getWorld().playSound(location, org.bukkit.Sound.ENTITY_ENDER_DRAGON_GROWL, 1.2f, 0.8f);
        location.getWorld().spawnParticle(Particle.PORTAL, location, 90, 2.5, 2.0, 2.5, 0.08);
        for (Player player : location.getWorld().getPlayers()) {
            player.sendMessage(Component.text("The Monarch has awakened. Defeat it to claim the Monarch Membrane."));
        }
    }

    private void activateCore(Player player) {
        if (!isSiftWorld(player.getWorld())) {
            player.sendMessage(Component.text("The Sift Core only resonates inside The Sift."));
            return;
        }
        long now = System.currentTimeMillis();
        long readyAt = player.getPersistentDataContainer().getOrDefault(coreCooldownKey, PersistentDataType.LONG, 0L);
        if (readyAt > now) {
            player.sendMessage(Component.text("The Sift Core is still recharging for " + Math.max(1, (readyAt - now + 999) / 1000) + " seconds."));
            return;
        }
        player.getPersistentDataContainer().set(coreCooldownKey, PersistentDataType.LONG, now + 120_000L);
        player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 20 * 30, 0, true, false, true));
        player.sendMessage(Component.text("The Sift Core reveals the buried paths for 30 seconds."));
    }

    @EventHandler(ignoreCancelled = true)
    public void onSiftiteDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (!isSiftWorld(player.getWorld())) return;
        java.util.List<ItemStack> protectedItems = new java.util.ArrayList<>();
        var iterator = event.getDrops().iterator();
        while (iterator.hasNext()) {
            ItemStack stack = iterator.next();
            if (stack != null && stack.hasItemMeta()
                    && stack.getItemMeta().getPersistentDataContainer().has(siftiteGearKey, PersistentDataType.BYTE)) {
                protectedItems.add(stack.clone());
                iterator.remove();
            }
        }
        if (!protectedItems.isEmpty()) {
            player.getPersistentDataContainer().set(pendingMiniRiftKey, PersistentDataType.BYTE_ARRAY,
                    ItemStack.serializeItemsAsBytes(protectedItems));
        }
    }

    @EventHandler
    public void onMiniRiftRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        byte[] encoded = player.getPersistentDataContainer().get(pendingMiniRiftKey, PersistentDataType.BYTE_ARRAY);
        if (encoded == null || encoded.length == 0) return;
        player.getPersistentDataContainer().remove(pendingMiniRiftKey);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            ItemStack[] recovered;
            try {
                recovered = ItemStack.deserializeItemsFromBytes(encoded);
            } catch (RuntimeException ex) {
                plugin.getLogger().warning("Could not deserialize a player's Mini Rift recovery items: " + ex.getMessage());
                return;
            }
            Location at = player.getLocation().clone().add(0, 1.0, 0);
            player.getWorld().spawnParticle(Particle.PORTAL, at, 75, 0.8, 1.0, 0.8, 0.10);
            player.getWorld().spawnParticle(Particle.END_ROD, at, 18, 0.5, 0.8, 0.5, 0.02);
            player.getWorld().playSound(at, org.bukkit.Sound.BLOCK_END_PORTAL_SPAWN, 0.7f, 1.4f);
            for (ItemStack stack : recovered) {
                if (stack == null || stack.getType().isAir()) continue;
                java.util.Map<Integer, ItemStack> leftovers = player.getInventory().addItem(stack);
                leftovers.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
            }
            player.sendMessage(Component.text("A Mini Rift returned your lost Siftite equipment."));
        }, 30L);
    }

    @EventHandler(ignoreCancelled = true)
    public void onConsumeIchor(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        if (!items.is(event.getItem(), "ichor_bottle") || !isSiftWorld(player.getWorld())) return;
        if (progression != null) progression.award(player, "ichor_taster");
        int absorption = soulAbsorptionLevel(player);
        if (absorption >= 2) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 20 * 8, 0, true, true, true));
        } else if (absorption == 1) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 20 * 3, 0, true, true, true));
        } else {
            player.damage(2.0);
            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20 * 4, 0, true, false, true));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onSiftProjectileHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof Snowball snowball)) return;
        String projectileKind = snowball.getPersistentDataContainer().get(siftMobKey, PersistentDataType.STRING);
        if ("sifter_drool".equals(projectileKind)) {
            Entity shooter = snowball.getShooter() instanceof Entity entity ? entity : null;
            Location impact = snowball.getLocation();
            World world = impact.getWorld();
            world.spawnParticle(Particle.EXPLOSION, impact, 1, 0, 0, 0, 0);
            world.spawnParticle(Particle.ITEM_SLIME, impact, 18, 0.55, 0.4, 0.55, 0.1);
            world.playSound(impact, org.bukkit.Sound.ENTITY_SLIME_SQUISH, 1.0f, 0.65f);
            for (Entity entity : snowball.getNearbyEntities(2.8, 2.2, 2.8)) {
                if (!(entity instanceof LivingEntity living) || entity == shooter || entity instanceof Bee) continue;
                if (!isSiftWorld(entity.getWorld())) continue;
                living.damage(4.0, shooter instanceof LivingEntity source ? source : snowball);
                living.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 50, 0, true, true, true));
                Vector push = living.getLocation().toVector().subtract(impact.toVector()).normalize().multiply(0.35);
                living.setVelocity(living.getVelocity().add(push));
            }
            return;
        }
        if (!"ichor_snowball".equals(projectileKind)) return;
        for (Entity entity : snowball.getNearbyEntities(4, 4, 4)) {
            if (!(entity instanceof LivingEntity living) || living == event.getHitEntity()) continue;
            int absorption = living instanceof Player player ? soulAbsorptionLevel(player) : 0;
            if (absorption >= 2) living.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 60, 0, true, true, true));
            else if (absorption == 0) {
                living.damage(2.0, snowball);
                living.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 0, true, true, true));
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerEnterBed(PlayerBedEnterEvent event) {
        if (!isSiftWorld(event.getPlayer().getWorld())) return;
        if (tide(event.getPlayer().getWorld()) != Tide.ENDURE && !event.getPlayer().getWorld().isThundering()) {
            event.setCancelled(true);
            event.getPlayer().sendActionBar(Component.text("You can only sleep during the Endure Tide or a thunderstorm."));
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (!isSiftWorld(player.getWorld())) return;
        accrueSiftTime(player, System.currentTimeMillis());
        player.getPersistentDataContainer().set(siftLastActiveKey, PersistentDataType.LONG, 0L);
    }

    @EventHandler
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        long now = System.currentTimeMillis();
        if (isSiftWorld(event.getFrom())) accrueSiftTime(player, now);
        if (isSiftWorld(player.getWorld())) {
            player.getPersistentDataContainer().set(siftLastActiveKey, PersistentDataType.LONG, now);
            player.sendTitle("THE SIFT", "A strange dimension of Ichor, sculk, and resonant souls", 10, 65, 15);
            if (progression != null) progression.award(player, "entry");
            player.sendMessage(Component.text("Explore 8 surface regions and 2 cave biomes, with independent tides and Ichor."));
            player.sendMessage(Component.text("Find Abandoned Camps, Ichor Domes, Soulshale Shelters, Towers, and Abandoned Portals."));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        if (!event.hasExplicitlyChangedBlock() || event.getTo() == null || !isSiftWorld(event.getPlayer().getWorld())) return;
        Player player = event.getPlayer();
        showHeldMapGuidance(player, System.currentTimeMillis());
        if (items.is(player.getInventory().getHelmet(), "sifter_cap") && progression != null) {
            boolean nearSifter = player.getNearbyEntities(12, 8, 12).stream().anyMatch(entity -> {
                String kind = entity.getPersistentDataContainer().get(siftMobKey, PersistentDataType.STRING);
                return kind != null && kind.startsWith("sifter_");
            });
            if (nearSifter) progression.award(player, "sifter_disguise");
        }
        String region = regionName(event.getTo());
        String oldRegion = player.getPersistentDataContainer().get(regionKey, PersistentDataType.STRING);
        if (!region.equals(oldRegion)) {
            player.getPersistentDataContainer().set(regionKey, PersistentDataType.STRING, region);
            player.sendActionBar(Component.text("THE SIFT  •  " + region.toUpperCase()));
        }
        discoverNearbyLandmark(player);
        if (event.getTo().getBlock().getType() == Material.END_PORTAL) {
            // The plugin's return stack provides the matching exit destination for travellers.
            // No vanilla End portal is generated by this dimension's terrain.
        }
    }

    private void discoverNearbyLandmark(Player player) {
        World world = player.getWorld();
        int chunkX = player.getLocation().getBlockX() >> 4;
        int chunkZ = player.getLocation().getBlockZ() >> 4;
        int mask = player.getPersistentDataContainer().getOrDefault(surveyKey, PersistentDataType.INTEGER, 0);
        for (int x = chunkX - 2; x <= chunkX + 2; x++) {
            for (int z = chunkZ - 2; z <= chunkZ + 2; z++) {
                SiftChunkGenerator.Landmark landmark = SiftChunkGenerator.landmarkForChunk(world.getSeed(), x, z);
                if (landmark != null && (mask & (1 << landmark.type())) == 0
                        && world.isChunkLoaded(x, z) && isLandmarkPresent(world, landmark)) {
                    double dx = player.getLocation().getX() - (landmark.worldX() + 0.5);
                    double dy = player.getLocation().getY() - landmark.worldY();
                    double dz = player.getLocation().getZ() - (landmark.worldZ() + 0.5);
                    if (dx * dx + dz * dz <= 18.0 * 18.0 && Math.abs(dy) <= 26.0) {
                        mask |= 1 << landmark.type();
                        player.getPersistentDataContainer().set(surveyKey, PersistentDataType.INTEGER, mask);
                        rewardSurveyDiscovery(player, landmark.type());
                    }
                }
                SiftChunkGenerator.LairSite lair = SiftChunkGenerator.lairForChunk(world.getSeed(), x, z);
                if (lair != null && world.isChunkLoaded(x, z)
                        && world.getBlockAt(lair.worldX(), lair.worldY(), lair.worldZ()).getType() == Material.SCULK_CATALYST) {
                    double dx = player.getLocation().getX() - (lair.worldX() + 0.5);
                    double dy = player.getLocation().getY() - (lair.worldY() + 0.5);
                    double dz = player.getLocation().getZ() - (lair.worldZ() + 0.5);
                    if (dx * dx + dz * dz <= 24.0 * 24.0 && Math.abs(dy) <= 22.0 && progression != null) {
                        progression.award(player, "find_lair");
                    }
                }
            }
        }
    }

    private boolean isLandmarkPresent(World world, SiftChunkGenerator.Landmark landmark) {
        int x = landmark.worldX(), y = landmark.worldY(), z = landmark.worldZ();
        return switch (landmark.type()) {
            case 0 -> world.getBlockAt(x + 2, y + 1, z + 1).getType() == Material.CAMPFIRE;
            case 1 -> world.getBlockAt(x, y + 2, z).getType() == Material.WATER;
            case 2 -> world.getBlockAt(x, y + 1, z - 3).getType() == Material.SOUL_LANTERN;
            case 3 -> world.getBlockAt(x, y + 13, z).getType() == Material.SOUL_LANTERN;
            case 4 -> world.getBlockAt(x, y + 1, z).getType() == Material.SCULK_CATALYST;
            default -> false;
        };
    }

    private void rewardSurveyDiscovery(Player player, int type) {
        String name = switch (type) {
            case 0 -> "Abandoned Camp";
            case 1 -> "Ichor Dome";
            case 2 -> "Soulshale Shelter";
            case 3 -> "Soulshale Tower";
            case 4 -> "Abandoned Portal";
            default -> "Sift Landmark";
        };
        player.sendMessage(Component.text("Discovered " + name + " (" + surveyProgress(player) + "/5)."));
        if (type == 0 && progression != null) progression.award(player, "first_camp");
        addReward(player, items.charoite(2));
        if (type == 4) addReward(player, items.siftiteNugget(1));
        if (surveyProgress(player) == 5) {
            if (progression != null) progression.award(player, "sift_explorer");
            addReward(player, items.siftCore());
            player.sendTitle("SIFT EXPLORER", "All five landmark types discovered", 10, 70, 20);
        }
    }

    private void addReward(Player player, ItemStack stack) {
        player.getInventory().addItem(stack).values()
                .forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
    }


    @EventHandler(ignoreCancelled = true)
    public void onSiftItemPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player) || !isSiftWorld(player.getWorld())) return;
        ItemStack stack = event.getItem().getItemStack();
        String type = items.typeOf(stack);
        if (type == null || progression == null) return;
        if (type.startsWith("sift_plant_")) progression.recordFlora(player, type);
        if (type.equals("sculkflower")) progression.award(player, "sculkflower_found");
    }

    @EventHandler(ignoreCancelled = true)
    public void onSiftMobInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !isSiftWorld(event.getPlayer().getWorld())) return;
        Entity target = event.getRightClicked();
        String kind = target.getPersistentDataContainer().get(siftMobKey, PersistentDataType.STRING);
        if (kind == null) return;
        Player player = event.getPlayer();
        ItemStack held = player.getInventory().getItemInMainHand();

        if (kind.equals("singer") && progression != null) progression.award(player, "meet_singer");

        if (kind.equals("nuzzle") && target instanceof Sheep sheep && held.getType() == Material.SHEARS) {
            event.setCancelled(true);
            if (sheep.isSheared()) {
                player.sendActionBar(Component.text("This Nuzzle has already been sheared."));
                return;
            }
            sheep.setSheared(true);
            int amount = ThreadLocalRandom.current().nextInt(1, 4);
            giveBack(player, items.nuzzleWool(sheep.getColor(), amount));
            sheep.getWorld().playSound(sheep.getLocation(), org.bukkit.Sound.ENTITY_SHEEP_SHEAR, 1.0f, 1.0f);
            return;
        }
        if (kind.equals("nuzzle") && target instanceof Sheep sheep && held.getType().name().endsWith("_DYE")) {
            event.setCancelled(true);
            String dye = held.getType().name().substring(0, held.getType().name().length() - 4);
            try {
                sheep.setColor(DyeColor.valueOf(dye));
                consumeOne(held);
                player.sendActionBar(Component.text("Nuzzle dyed " + dye.toLowerCase(java.util.Locale.ROOT) + "."));
            } catch (IllegalArgumentException ignored) {
                // A non-vanilla dye name is ignored; the event remains cancelled to avoid accidental use.
            }
            return;
        }
        if (kind.equals("blub") && items.is(held, "blubby_berries") && target instanceof Rabbit blub) {
            event.setCancelled(true);
            if (blub.getPersistentDataContainer().has(ownerKey, PersistentDataType.STRING)) {
                player.sendActionBar(Component.text("This Blub already has a companion."));
                return;
            }
            consumeOne(held);
            int trust = blub.getPersistentDataContainer().getOrDefault(blubTrustKey, PersistentDataType.INTEGER, 0) + 1;
            if (trust >= 3) {
                blub.getPersistentDataContainer().remove(blubTrustKey);
                blub.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, player.getUniqueId().toString());
                blub.setPersistent(true);
                blub.setRemoveWhenFarAway(false);
                blub.customName(Component.text(player.getName() + "'s Blub"));
                blub.getWorld().playSound(blub.getLocation(), org.bukkit.Sound.ENTITY_RABBIT_AMBIENT, 1.0f, 1.4f);
                player.sendMessage(Component.text("The Blub trusts you now. It will follow and defend you."));
                if (progression != null) progression.award(player, "blub_friend");
            } else {
                blub.getPersistentDataContainer().set(blubTrustKey, PersistentDataType.INTEGER, trust);
                player.sendActionBar(Component.text("The Blub's trust: " + trust + "/3 berries."));
                blub.getWorld().playSound(blub.getLocation(), org.bukkit.Sound.ENTITY_RABBIT_EAT, 0.8f, 1.2f);
            }
        } else if (kind.equals("echo_golem") && items.is(held, "echo_shard")) {
            event.setCancelled(true);
            consumeOne(held);
            target.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, player.getUniqueId().toString());
            if (target instanceof LivingEntity companion) {
                companion.setPersistent(true);
                companion.setRemoveWhenFarAway(false);
                companion.customName(Component.text(player.getName() + "'s Echo Golem"));
            }
            player.sendMessage(Component.text("The Echo Golem is bound to you and will follow you."));
            if (progression != null) progression.award(player, "echo_friend");
        } else if (kind.equals("singer") && items.is(held, "soul_block")) {
            event.setCancelled(true);
            consumeOne(held);
            ThreadLocalRandom random = ThreadLocalRandom.current();
            ItemStack reward;
            int roll = random.nextInt(100);
            if (roll < 4) reward = items.wellspringDisc();
            else if (roll < 16) reward = items.riftDisc();
            else if (roll < 28) {
                ItemStack map = createExplorerMap(player.getWorld(), player.getLocation().getBlockX(),
                        player.getLocation().getBlockZ(), "lair");
                reward = map == null ? items.charoite(3) : map;
            } else if (roll < 40) {
                ItemStack map = createExplorerMap(player.getWorld(), player.getLocation().getBlockX(),
                        player.getLocation().getBlockZ(), "camp");
                reward = map == null ? items.siftShard(3) : map;
            } else if (roll < 68) reward = items.charoite(random.nextInt(2, 5));
            else if (roll < 88) reward = items.siftShard(random.nextInt(2, 5));
            else reward = items.sifterHide(1);
            addReward(player, reward);
            player.sendMessage(Component.text("The Singer accepts the Soul Block and offers a gift."));
            target.getWorld().playSound(target.getLocation(), org.bukkit.Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 0.85f);
            if (progression != null) progression.award(player, "singer_trade");
        } else if (kind.equals("nuzzle") && isOvergrownFood(held) && target instanceof Sheep sheep) {
            event.setCancelled(true);
            consumeOne(held);
            sheep.setLoveModeTicks(600);
            player.sendMessage(Component.text("The Nuzzle is ready to breed."));
        } else if (kind.equals("slabber") && isOvergrownFood(held) && target instanceof Slime slime) {
            event.setCancelled(true);
            feedSlabber(player, slime, held);
        }
    }

    @EventHandler
    public void onSlabberSplit(CreatureSpawnEvent event) {
        if (!isSiftWorld(event.getLocation().getWorld())
                || event.getSpawnReason() != CreatureSpawnEvent.SpawnReason.SLIME_SPLIT
                || !(event.getEntity() instanceof Slime child)) return;
        // Vanilla Slimes split when defeated. Keep their offspring in the custom Slabber family.
        tagMob(child, "slabber");
        child.customName(Component.text("Slabber"));
        child.setCustomNameVisible(true);
        child.setRemoveWhenFarAway(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onNuzzleBreed(EntityBreedEvent event) {
        if (!(event.getEntity() instanceof Sheep baby)) return;
        if (!(event.getMother() instanceof Sheep mother) || !(event.getFather() instanceof Sheep father)) return;
        String motherKind = mother.getPersistentDataContainer().get(siftMobKey, PersistentDataType.STRING);
        String fatherKind = father.getPersistentDataContainer().get(siftMobKey, PersistentDataType.STRING);
        if (!"nuzzle".equals(motherKind) && !"nuzzle".equals(fatherKind)) return;
        tagMob(baby, "nuzzle");
        Sheep colourParent = ThreadLocalRandom.current().nextBoolean() ? mother : father;
        baby.setColor(colourParent.getColor());
        baby.customName(Component.text("Nuzzle"));
        baby.setCustomNameVisible(true);
        if (event.getBreeder() != null && progression != null) progression.award(event.getBreeder(), "wildlife_keeper");
    }

    private boolean isOvergrownFood(ItemStack stack) {
        return stack != null && (items.is(stack, "blubby_berries") || stack.getType() == Material.MOSS_BLOCK
                || stack.getType() == Material.GLOW_BERRIES || stack.getType() == Material.FERN);
    }

    private void feedSlabber(Player player, Slime fed, ItemStack food) {
        Entity mate = fed.getNearbyEntities(6, 4, 6).stream()
                .filter(entity -> entity instanceof Slime)
                .filter(entity -> "slabber".equals(entity.getPersistentDataContainer().get(siftMobKey, PersistentDataType.STRING)))
                .filter(entity -> entity.getPersistentDataContainer().getOrDefault(slabberFedKey, PersistentDataType.BYTE, (byte) 0) == 1)
                .findFirst().orElse(null);
        consumeOne(food);
        if (mate == null) {
            fed.getPersistentDataContainer().set(slabberFedKey, PersistentDataType.BYTE, (byte) 1);
            player.sendMessage(Component.text("The Slabber is ready. Feed another nearby Slabber to breed them."));
            return;
        }
        fed.getPersistentDataContainer().remove(slabberFedKey);
        mate.getPersistentDataContainer().remove(slabberFedKey);
        Location babyLocation = fed.getLocation();
        babyLocation.getWorld().spawn(babyLocation, Slime.class, CreatureSpawnEvent.SpawnReason.BREEDING, false, baby -> {
            baby.setSize(1);
            tagMob(baby, "slabber");
            baby.getPersistentDataContainer().set(slabberGrowthKey, PersistentDataType.LONG, System.currentTimeMillis() + 360_000L);
            baby.customName(Component.text("Slabber"));
            baby.setCustomNameVisible(true);
            baby.setRemoveWhenFarAway(true);
        });
        player.sendMessage(Component.text("Two Slabbers have produced a small Slabber."));
        if (progression != null) progression.award(player, "wildlife_keeper");
    }

    private void consumeOne(ItemStack stack) {
        if (stack.getAmount() <= 1) stack.setAmount(0);
        else stack.setAmount(stack.getAmount() - 1);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSiftCreatureAttack(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)
                || !(event.getDamager() instanceof LivingEntity attacker)
                || !isSiftWorld(victim.getWorld())) return;
        String kind = attacker.getPersistentDataContainer().get(siftMobKey, PersistentDataType.STRING);
        if (kind == null) return;
        switch (kind) {
            case "sifter_seedling" -> victim.addPotionEffect(new PotionEffect(
                    PotionEffectType.SLOWNESS, 50, 0, true, true, true));
            case "sifter_nester", "scavenger" -> victim.addPotionEffect(new PotionEffect(
                    PotionEffectType.POISON, 50, 0, true, true, true));
            case "stalker" -> victim.addPotionEffect(new PotionEffect(
                    PotionEffectType.DARKNESS, 35, 0, true, false, true));
            case "dark_sniffer" -> victim.addPotionEffect(new PotionEffect(
                    PotionEffectType.WEAKNESS, 45, 0, true, false, true));
            default -> { }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onSifterProvoke(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof LivingEntity target)
                || !(event.getDamager() instanceof Player player)) return;
        String kind = target.getPersistentDataContainer().get(siftMobKey, PersistentDataType.STRING);
        if (kind != null && kind.startsWith("sifter_")) {
            target.getPersistentDataContainer().set(sifterProvokedKey, PersistentDataType.BYTE, (byte) 1);
            if (target instanceof Mob mob) mob.setTarget(player);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onSifterTarget(EntityTargetLivingEntityEvent event) {
        String kind = event.getEntity().getPersistentDataContainer().get(siftMobKey, PersistentDataType.STRING);
        if (kind == null || !kind.startsWith("sifter_") || !(event.getTarget() instanceof Player player)) return;
        boolean provoked = event.getEntity().getPersistentDataContainer()
                .getOrDefault(sifterProvokedKey, PersistentDataType.BYTE, (byte) 0) == 1;
        if (!provoked && items.is(player.getInventory().getHelmet(), "sifter_cap")) event.setCancelled(true);
    }

    @EventHandler
    public void onSiftMobDeath(EntityDeathEvent event) {
        String kind = event.getEntity().getPersistentDataContainer().get(siftMobKey, PersistentDataType.STRING);
        if (kind == null) return;
        if (kind.equals("monarch") && monarchBar != null) {
            monarchBar.removeAll();
            monarchBar.setVisible(false);
        }
        switch (kind) {
            case "sifter_seedling", "sifter_nester", "sifter_pollinator" -> {
                event.getDrops().add(items.rawSifterMeat(ThreadLocalRandom.current().nextInt(1, 3)));
                if (ThreadLocalRandom.current().nextDouble() < 0.45) event.getDrops().add(items.sifterHide(1));
            }
            case "stalker", "scavenger", "dark_sniffer" -> event.getDrops().add(items.siftShard(2));
            case "echo_golem" -> event.getDrops().add(items.soulBlock(1));
            case "blub" -> event.getDrops().add(items.blubbyBerries(1));
            case "nuzzle" -> {
                event.getDrops().clear();
                event.getDrops().add(items.rawNuzzleMeat(ThreadLocalRandom.current().nextInt(1, 3)));
                if (event.getEntity() instanceof Sheep sheep && !sheep.isSheared()) {
                    event.getDrops().add(items.nuzzleWool(sheep.getColor(), ThreadLocalRandom.current().nextInt(1, 4)));
                }
            }
            case "slabber" -> {
                event.getDrops().clear();
                event.getDrops().add(items.rawSlabberMeat(ThreadLocalRandom.current().nextInt(1, 3)));
            }
            case "monarch" -> {
                event.getDrops().add(items.monarchMembrane());
                for (Player player : event.getEntity().getWorld().getPlayers()) {
                    if (player.getLocation().distanceSquared(event.getEntity().getLocation()) <= 64 * 64
                            && progression != null) progression.award(player, "monarch_slayer");
                }
            }
            default -> { }
        }
        event.setDroppedExp(event.getDroppedExp() + 4);
    }

    private void tickAtmosphere() {
        World sift = dimensions.get("sift");
        if (sift == null) return;
        Tide phase = tide(sift);
        for (Player player : sift.getPlayers()) {
            Location location = player.getLocation();
            Location at = location.clone().add(0, 1.5, 0);
            if (phase == Tide.FLOW) player.spawnParticle(Particle.END_ROD, at, 2, 1.8, 0.8, 1.8, 0.002);
            else if (phase == Tide.ENDURE) player.spawnParticle(Particle.ASH, at, 7, 2.5, 1.0, 2.5, 0.004);
            else player.spawnParticle(Particle.SPORE_BLOSSOM_AIR, at, 4, 2.0, 0.8, 2.0, 0.002);
            if (sift.hasStorm()) player.spawnParticle(Particle.WITCH, at, 5, 2.0, 1.0, 2.0, 0.01);

            String previous = player.getPersistentDataContainer().get(tideKey, PersistentDataType.STRING);
            if (!phase.name().equals(previous)) {
                player.getPersistentDataContainer().set(tideKey, PersistentDataType.STRING, phase.name());
                player.sendActionBar(Component.text("THE SIFT  •  " + phase + " TIDE"));
            }

            if (isIchorWater(location.getBlock()) || isIchorWater(location.clone().subtract(0, 1, 0).getBlock())) {
                int absorption = soulAbsorptionLevel(player);
                if (absorption >= 2) {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 65, 0, true, false, true));
                    if (progression != null) progression.award(player, "ichor_protection");
                } else {
                    if (absorption == 1 && progression != null) progression.award(player, "ichor_protection");
                    if (absorption == 0) player.damage(1.0);
                    player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 65, 0, true, false, true));
                }
            }
            for (Entity nearby : player.getNearbyEntities(6, 4, 6)) {
                if (!(nearby instanceof LivingEntity living) || nearby instanceof Player) continue;
                Location mobAt = living.getLocation();
                if (isIchorWater(mobAt.getBlock()) || isIchorWater(mobAt.clone().subtract(0, 1, 0).getBlock())) {
                    living.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 65, 0, true, false, true));
                    living.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 65, 0, true, false, true));
                }
            }
            if (location.getBlockY() < 28 && location.getBlockY() > sift.getMinHeight() + 6) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 45, 0, true, false, false));
            }
        }
        tickIchorDripstone(sift);
    }

    private void tickIchorDripstone(World sift) {
        long now = System.currentTimeMillis();
        if (now < nextIchorDripScanAt) return;
        nextIchorDripScanAt = now + 30_000L;
        for (Player player : sift.getPlayers()) {
            Location center = player.getLocation();
            for (int dx = -6; dx <= 6; dx++) for (int dy = -3; dy <= 3; dy++) for (int dz = -6; dz <= 6; dz++) {
                Block cauldron = center.getBlock().getRelative(dx, dy, dz);
                if (cauldron.getType() != Material.CAULDRON && cauldron.getType() != Material.WATER_CAULDRON) continue;
                Block dripstone = cauldron.getRelative(0, 1, 0);
                Block source = cauldron.getRelative(0, 2, 0);
                if (dripstone.getType() != Material.POINTED_DRIPSTONE || !isIchorWater(source)) continue;
                String id = cauldron.getWorld().getUID() + ":" + cauldron.getX() + ":" + cauldron.getY() + ":" + cauldron.getZ();
                long next = ichorDripTicks.getOrDefault(id, 0L);
                if (now < next) continue;
                ichorDripTicks.put(id, now + 600_000L);
                if (cauldron.getType() == Material.CAULDRON) cauldron.setType(Material.WATER_CAULDRON, false);
                if (cauldron.getBlockData() instanceof Levelled levelled && levelled.getLevel() < levelled.getMaximumLevel()) {
                    levelled.setLevel(levelled.getLevel() + 1);
                    cauldron.setBlockData(levelled, false);
                }
            }
        }
        ichorDripTicks.entrySet().removeIf(entry -> entry.getValue() < now - 3_600_000L);
    }

    private void tickSiftCreatureAbilities() {
        World sift = dimensions.get("sift");
        if (sift == null || sift.getPlayers().isEmpty()) return;
        long now = System.currentTimeMillis();
        for (Player observer : sift.getPlayers()) {
            for (Entity entity : observer.getNearbyEntities(28, 18, 28)) {
                String kind = entity.getPersistentDataContainer().get(siftMobKey, PersistentDataType.STRING);
                if ("sifter_pollinator".equals(kind) && entity instanceof Bee bee && !bee.isDead()) {
                    long readyAt = bee.getPersistentDataContainer().getOrDefault(
                            sifterAttackCooldownKey, PersistentDataType.LONG, 0L);
                    if (now >= readyAt) {
                        Player target = sift.getNearbyEntities(bee.getLocation(), 16, 10, 16).stream()
                                .filter(candidate -> candidate instanceof Player)
                                .map(candidate -> (Player) candidate)
                                .filter(candidate -> !items.is(candidate.getInventory().getHelmet(), "sifter_cap"))
                                .min(java.util.Comparator.comparingDouble(candidate -> candidate.getLocation()
                                        .distanceSquared(bee.getLocation())))
                                .orElse(null);
                        if (target != null && bee.hasLineOfSight(target)) {
                            bee.setTarget(target);
                            Snowball drool = bee.launchProjectile(Snowball.class);
                            drool.getPersistentDataContainer().set(siftMobKey, PersistentDataType.STRING, "sifter_drool");
                            Vector direction = target.getEyeLocation().toVector()
                                    .subtract(bee.getEyeLocation().toVector()).normalize();
                            drool.setVelocity(direction.multiply(0.72));
                            bee.getWorld().playSound(bee.getLocation(), org.bukkit.Sound.ENTITY_BEE_STING, 0.8f, 0.7f);
                            bee.getPersistentDataContainer().set(sifterAttackCooldownKey, PersistentDataType.LONG, now + 6_500L);
                        }
                    }
                } else if ("sifter_nester".equals(kind) && entity instanceof CaveSpider spider && !spider.isDead()) {
                    long readyAt = spider.getPersistentDataContainer().getOrDefault(
                            sifterAttackCooldownKey, PersistentDataType.LONG, 0L);
                    if (now >= readyAt) {
                        Player target = sift.getNearbyEntities(spider.getLocation(), 9, 5, 9).stream()
                                .filter(candidate -> candidate instanceof Player)
                                .map(candidate -> (Player) candidate)
                                .filter(candidate -> !items.is(candidate.getInventory().getHelmet(), "sifter_cap"))
                                .min(java.util.Comparator.comparingDouble(candidate -> candidate.getLocation()
                                        .distanceSquared(spider.getLocation())))
                                .orElse(null);
                        if (target != null && spider.hasLineOfSight(target)) {
                            Vector leap = target.getLocation().toVector().subtract(spider.getLocation().toVector())
                                    .normalize().multiply(0.48);
                            leap.setY(0.32);
                            spider.setVelocity(leap);
                            spider.getPersistentDataContainer().set(sifterAttackCooldownKey, PersistentDataType.LONG, now + 4_800L);
                            spider.getWorld().playSound(spider.getLocation(), org.bukkit.Sound.ENTITY_SPIDER_AMBIENT, 0.8f, 1.25f);
                        }
                    }
                } else if ("stalker".equals(kind) && entity instanceof Husk stalker && !stalker.isDead()) {
                    Player target = sift.getNearbyEntities(stalker.getLocation(), 14, 8, 14).stream()
                            .filter(candidate -> candidate instanceof Player)
                            .map(candidate -> (Player) candidate)
                            .filter(candidate -> !items.is(candidate.getInventory().getHelmet(), "sifter_cap"))
                            .min(java.util.Comparator.comparingDouble(candidate -> candidate.getLocation()
                                    .distanceSquared(stalker.getLocation())))
                            .orElse(null);
                    if (target != null) stalker.setTarget(target);
                } else if ("slabber".equals(kind) && entity instanceof Slime slime && !slime.isDead()) {
                    long growAt = slime.getPersistentDataContainer().getOrDefault(slabberGrowthKey, PersistentDataType.LONG, 0L);
                    if (growAt > 0L && now >= growAt) {
                        slime.setSize(2);
                        slime.getPersistentDataContainer().remove(slabberGrowthKey);
                        slime.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, slime.getLocation().add(0, 0.5, 0), 10, 0.3, 0.3, 0.3, 0.02);
                    }
                } else if ("blub".equals(kind) && entity instanceof Rabbit rabbit && !rabbit.isDead()
                        && !rabbit.getPersistentDataContainer().has(ownerKey, PersistentDataType.STRING)) {
                    // Wild Blubs nibble fully ripe berry bushes, which grow back after being eaten.
                    boolean ate = false;
                    Location at = rabbit.getLocation();
                    for (int dx = -3; dx <= 3 && !ate; dx++) for (int dz = -3; dz <= 3 && !ate; dz++) {
                        Block bush = at.getBlock().getRelative(dx, 0, dz);
                        if (bush.getType() != Material.SWEET_BERRY_BUSH || !(bush.getBlockData() instanceof Ageable age)) continue;
                        if (age.getAge() < age.getMaximumAge()) continue;
                        age.setAge(Math.max(0, age.getMaximumAge() - 2));
                        bush.setBlockData(age, false);
                        var health = rabbit.getAttribute(Attribute.MAX_HEALTH);
                        if (health != null) rabbit.setHealth(Math.min(health.getValue(), rabbit.getHealth() + 2.0));
                        rabbit.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, rabbit.getLocation().add(0, 0.5, 0), 2, 0.25, 0.25, 0.25, 0.0);
                        ate = true;
                    }
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCompanionDefendOwner(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player owner) || !(event.getDamager() instanceof LivingEntity attacker)) return;
        if (!isSiftWorld(owner.getWorld())) return;
        for (Entity companion : owner.getNearbyEntities(12, 8, 12)) {
            String savedOwner = companion.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
            if (!owner.getUniqueId().toString().equals(savedOwner)) continue;
            String kind = companion.getPersistentDataContainer().get(siftMobKey, PersistentDataType.STRING);
            if ("echo_golem".equals(kind) && companion instanceof Mob mob) {
                mob.setTarget(attacker);
            } else if ("blub".equals(kind) && !attacker.isDead()) {
                attacker.damage(2.0, companion);
                Vector shove = attacker.getLocation().toVector().subtract(companion.getLocation().toVector()).normalize().multiply(0.18);
                attacker.setVelocity(attacker.getVelocity().add(shove));
            }
        }
    }

    private void tickMobs() {
        if (!plugin.getConfig().getBoolean("dimensions.sift.mobs.enabled", true)) return;
        World sift = dimensions.get("sift");
        if (sift == null) return;
        int cap = Math.max(1, Math.min(16, plugin.getConfig().getInt("dimensions.sift.mobs.max-nearby", 8)));
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (Player player : sift.getPlayers()) {
            tickOwnedCompanions(player);
            if (random.nextInt(3) != 0) continue;
            long nearby = sift.getNearbyEntities(player.getLocation(), 48, 32, 48).stream()
                    .filter(entity -> entity.getPersistentDataContainer().has(siftMobKey, PersistentDataType.STRING)).count();
            if (nearby >= cap) continue;
            int angle = random.nextInt(360);
            double radians = Math.toRadians(angle);
            int horizontal = player.getLocation().getBlockY() < 48 ? random.nextInt(8, 16) : random.nextInt(18, 34);
            int x = player.getLocation().getBlockX() + (int) Math.round(Math.cos(radians) * horizontal);
            int z = player.getLocation().getBlockZ() + (int) Math.round(Math.sin(radians) * horizontal);
            if (!sift.isChunkLoaded(x >> 4, z >> 4)) continue;
            boolean cave = player.getLocation().getBlockY() < 48;
            Location spawn;
            if (cave) {
                int y = player.getLocation().getBlockY() + random.nextInt(-4, 5);
                Block floor = sift.getBlockAt(x, y - 1, z);
                Block body = sift.getBlockAt(x, y, z);
                Block head = sift.getBlockAt(x, y + 1, z);
                if (!floor.getType().isSolid() || !body.isPassable() || !head.isPassable()) continue;
                spawn = new Location(sift, x + 0.5, y, z + 0.5);
            } else {
                Block ground = sift.getHighestBlockAt(x, z);
                if (ground.isLiquid() || !ground.getRelative(0, 1, 0).isPassable()
                        || !ground.getRelative(0, 2, 0).isPassable()) continue;
                spawn = ground.getLocation().add(0.5, 1.0, 0.5);
            }
            SiftNoise.SurfaceBiome biome = SiftNoise.surfaceBiome(sift.getSeed(), x, z);
            if (tide(sift) == Tide.ENDURE && (cave || biome == SiftNoise.SurfaceBiome.CORRUPTED_SIFT)) {
                if (random.nextBoolean()) spawnTaggedHusk(spawn, "stalker", "Stalker", 34.0, 6.0, 0.29);
                else spawnTaggedCaveSpider(spawn, "scavenger", "Scavenger");
                continue;
            }
            if (cave) {
                spawnCaveCreature(spawn, SiftNoise.caveBiome(sift.getSeed(), x, spawn.getBlockY(), z), random);
            } else {
                spawnSurfaceCreature(spawn, biome, random);
            }
        }
        tickNearbySpecialEntities(sift);
        tickMonarchBar(sift);
    }

    private void spawnSurfaceCreature(Location spawn, SiftNoise.SurfaceBiome biome, ThreadLocalRandom random) {
        switch (biome) {
            case CORAL_MEADOW, CORAL_FOREST, OVERGROWN_FOREST -> {
                int roll = random.nextInt(100);
                if (roll < 36) spawnBlub(spawn);
                else if (roll < 53) spawnNuzzle(spawn);
                else if (roll < 77) spawnSifterSeedling(spawn);
                else if (roll < 88) spawnSifterPollinator(spawn);
                else spawnSinger(spawn);
            }
            case ORGANIC_DESERT -> {
                if (random.nextBoolean()) spawnSifterSeedling(spawn);
                else spawnSifterNester(spawn);
            }
            case CORRUPTED_SIFT -> {
                if (random.nextBoolean()) spawnTaggedHusk(spawn, "dark_sniffer", "Dark Sniffer", 36.0, 7.0, 0.23);
                else spawnTaggedCaveSpider(spawn, "scavenger", "Scavenger");
            }
            case ICHOR_SNOWY_PEAKS -> {
                if (random.nextBoolean()) spawnSlabber(spawn);
                else spawnSifterPollinator(spawn);
            }
            case SOUL_CANYONS -> {
                if (random.nextInt(4) == 0) spawnEchoGolem(spawn);
                else spawnSifterNester(spawn);
            }
            case ICHOR_LAKES -> {
                if (random.nextBoolean()) spawnSlabber(spawn);
                else spawnSinger(spawn);
            }
        }
    }

    private void spawnCaveCreature(Location spawn, SiftNoise.CaveBiome cave, ThreadLocalRandom random) {
        boolean deepSoulshalePocket = SiftNoise.isSoulshalePocket(spawn.getWorld().getSeed(),
                spawn.getBlockX(), spawn.getBlockY(), spawn.getBlockZ());
        if (deepSoulshalePocket || random.nextInt(4) == 0) {
            spawnTaggedHusk(spawn, "dark_sniffer", "Dark Sniffer", 36.0, 7.0, 0.23);
        } else if (cave == SiftNoise.CaveBiome.ICHOR_CAVES && random.nextBoolean()) {
            spawnSifterNester(spawn);
        } else {
            spawnTaggedHusk(spawn, "scavenger", "Scavenger", 26.0, 5.0, 0.26);
        }
    }

    private void tickNearbySpecialEntities(World sift) {
        long now = System.currentTimeMillis();
        for (Player player : sift.getPlayers()) {
            for (Entity entity : player.getNearbyEntities(24, 16, 24)) {
                if (entity instanceof Sniffer sniffer && sniffer.getLocation().getBlock().getRelative(0, -1, 0).getType() == Material.SCULK) {
                    long infectedAt = sniffer.getPersistentDataContainer().getOrDefault(snifferInfectionKey, PersistentDataType.LONG, 0L);
                    if (infectedAt == 0L) sniffer.getPersistentDataContainer().set(snifferInfectionKey, PersistentDataType.LONG, now);
                    else if (now - infectedAt >= 30_000L) {
                        Location at = sniffer.getLocation().clone();
                        sniffer.remove();
                        spawnTaggedHusk(at, "dark_sniffer", "Dark Sniffer", 36.0, 7.0, 0.23);
                        player.sendMessage(Component.text("A Sniffer has been corrupted by the sculk."));
                    }
                }
                String kind = entity.getPersistentDataContainer().get(siftMobKey, PersistentDataType.STRING);
                if ("dark_sniffer".equals(kind) && entity instanceof LivingEntity dark && entity.getLocation().distanceSquared(player.getLocation()) < 20 * 20) {
                    Vector pull = dark.getLocation().toVector().subtract(player.getLocation().toVector()).normalize().multiply(0.20);
                    player.setVelocity(player.getVelocity().add(pull));
                }
            }
        }
    }

    private void tickMonarchBar(World sift) {
        if (monarchBar == null) return;
        Entity monarch = null;
        for (Player player : sift.getPlayers()) {
            for (Entity nearby : player.getNearbyEntities(80, 60, 80)) {
                if ("monarch".equals(nearby.getPersistentDataContainer().get(siftMobKey, PersistentDataType.STRING))) {
                    monarch = nearby;
                    break;
                }
            }
            if (monarch != null) break;
        }
        if (!(monarch instanceof LivingEntity living) || living.isDead()) {
            monarchBar.removeAll();
            monarchBar.setVisible(false);
            return;
        }
        double maxHealth = living.getAttribute(Attribute.MAX_HEALTH) == null ? 220.0
                : living.getAttribute(Attribute.MAX_HEALTH).getValue();
        double healthRatio = living.getHealth() / maxHealth;
        int phase = healthRatio <= 0.30 ? 3 : healthRatio <= 0.65 ? 2 : 1;
        int oldPhase = living.getPersistentDataContainer().getOrDefault(monarchPhaseKey, PersistentDataType.INTEGER, 1);
        if (phase > oldPhase) {
            living.getPersistentDataContainer().set(monarchPhaseKey, PersistentDataType.INTEGER, phase);
            setAttribute(living, Attribute.MOVEMENT_SPEED, phase == 2 ? 0.38 : 0.45);
            setAttribute(living, Attribute.ATTACK_DAMAGE, phase == 2 ? 15.0 : 18.0);
            living.getWorld().spawnParticle(Particle.REVERSE_PORTAL, living.getLocation(), 55, 2.2, 1.6, 2.2, 0.08);
            living.getWorld().playSound(living.getLocation(), org.bukkit.Sound.ENTITY_PHANTOM_SWOOP, 1.2f, phase == 2 ? 0.8f : 0.6f);
            for (Player player : sift.getPlayers()) {
                if (player.getLocation().distanceSquared(living.getLocation()) <= 64 * 64) {
                    player.sendTitle("THE MONARCH", phase == 2 ? "The Monarch grows restless" : "The Monarch enters its final tide", 5, 45, 10);
                }
            }
        }
        long pulseAt = living.getPersistentDataContainer().getOrDefault(monarchPulseKey, PersistentDataType.LONG, 0L);
        if (phase == 3 && System.currentTimeMillis() >= pulseAt) {
            living.getPersistentDataContainer().set(monarchPulseKey, PersistentDataType.LONG, System.currentTimeMillis() + 8_000L);
            Location center = living.getLocation();
            living.getWorld().spawnParticle(Particle.SOUL, center, 45, 3.0, 2.0, 3.0, 0.08);
            for (Player player : sift.getPlayers()) {
                if (player.getLocation().distanceSquared(center) > 8 * 8) continue;
                player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 50, 0, true, false, true));
                player.setVelocity(player.getVelocity().add(new Vector(0, 0.45, 0)));
            }
        }
        monarchBar.setProgress(Math.max(0.0, Math.min(1.0, healthRatio)));
        for (Player player : sift.getPlayers()) {
            if (player.getLocation().distanceSquared(living.getLocation()) <= 48 * 48) monarchBar.addPlayer(player);
            else monarchBar.removePlayer(player);
        }
    }

    private void spawnBlub(Location location) {
        location.getWorld().spawn(location, Rabbit.class, CreatureSpawnEvent.SpawnReason.CUSTOM, false, rabbit -> {
            tagMob(rabbit, "blub");
            rabbit.customName(Component.text("Blub"));
            rabbit.setCustomNameVisible(true);
            rabbit.setPersistent(false);
            rabbit.setRemoveWhenFarAway(true);
            Rabbit.Type[] variants = {Rabbit.Type.BROWN, Rabbit.Type.WHITE, Rabbit.Type.BLACK,
                    Rabbit.Type.BLACK_AND_WHITE, Rabbit.Type.GOLD, Rabbit.Type.SALT_AND_PEPPER};
            rabbit.setRabbitType(variants[ThreadLocalRandom.current().nextInt(variants.length)]);
            items.applyItemsAdderEntityModel("blub", rabbit);
            Entity base = rabbit.getNearbyEntities(3, 2, 3).stream()
                    .filter(entity -> "blub".equals(entity.getPersistentDataContainer().get(siftMobKey, PersistentDataType.STRING)))
                    .min(java.util.Comparator.comparingDouble(entity -> entity.getLocation().distanceSquared(rabbit.getLocation())))
                    .orElse(null);
            int height = 1;
            if (base != null) {
                Entity top = base;
                while (!top.getPassengers().isEmpty() && height < 5) {
                    Entity next = top.getPassengers().getFirst();
                    if (!"blub".equals(next.getPersistentDataContainer().get(siftMobKey, PersistentDataType.STRING))) break;
                    top = next;
                    height++;
                }
                if (height < 5 && top.addPassenger(rabbit)) height++;
            }
            if (height >= 3 && progression != null) {
                for (Player player : location.getWorld().getPlayers()) {
                    if (player.getLocation().distanceSquared(location) <= 16 * 16) progression.award(player, "wildlife_keeper");
                }
            }
        });
    }

    private void spawnNuzzle(Location location) {
        location.getWorld().spawn(location, Sheep.class, CreatureSpawnEvent.SpawnReason.CUSTOM, false, sheep -> {
            tagMob(sheep, "nuzzle");
            DyeColor[] colors = {DyeColor.CYAN, DyeColor.LIGHT_BLUE, DyeColor.LIME, DyeColor.PINK, DyeColor.PURPLE, DyeColor.YELLOW};
            sheep.setColor(colors[ThreadLocalRandom.current().nextInt(colors.length)]);
            sheep.customName(Component.text("Nuzzle"));
            sheep.setCustomNameVisible(true);
            sheep.setPersistent(false);
            sheep.setRemoveWhenFarAway(true);
            items.applyItemsAdderEntityModel("nuzzle", sheep);
        });
    }

    private void spawnSlabber(Location location) {
        location.getWorld().spawn(location, Slime.class, CreatureSpawnEvent.SpawnReason.CUSTOM, false, slime -> {
            slime.setSize(2);
            tagMob(slime, "slabber");
            slime.customName(Component.text("Slabber"));
            slime.setCustomNameVisible(true);
            slime.setPersistent(false);
            slime.setRemoveWhenFarAway(true);
            items.applyItemsAdderEntityModel("slabber", slime);
        });
    }

    private void spawnSinger(Location location) {
        location.getWorld().spawn(location, Villager.class, CreatureSpawnEvent.SpawnReason.CUSTOM, false, villager -> {
            tagMob(villager, "singer");
            villager.setProfession(Villager.Profession.NITWIT);
            villager.customName(Component.text("Singer"));
            villager.setCustomNameVisible(true);
            villager.setPersistent(false);
            villager.setRemoveWhenFarAway(true);
            items.applyItemsAdderEntityModel("singer", villager);
        });
    }

    private void spawnEchoGolem(Location location) {
        location.getWorld().spawn(location, IronGolem.class, CreatureSpawnEvent.SpawnReason.CUSTOM, false, golem -> {
            tagMob(golem, "echo_golem");
            golem.customName(Component.text("Echo Golem"));
            golem.setCustomNameVisible(true);
            golem.setPersistent(false);
            golem.setRemoveWhenFarAway(true);
            setAttribute(golem, Attribute.MAX_HEALTH, 70.0);
            golem.setHealth(70.0);
            items.applyItemsAdderEntityModel("echo_golem", golem);
        });
    }

    private void spawnSifterSeedling(Location location) {
        spawnTaggedHusk(location, "sifter_seedling", "Sifter Seedling", 24.0, 4.0, 0.34);
    }

    private void spawnSifterNester(Location location) {
        spawnTaggedCaveSpider(location, "sifter_nester", "Sifter Nester");
    }

    private void spawnSifterPollinator(Location location) {
        location.getWorld().spawn(location, Bee.class, CreatureSpawnEvent.SpawnReason.CUSTOM, false, bee -> {
            tagMob(bee, "sifter_pollinator");
            bee.customName(Component.text("Sifter Pollinator"));
            bee.setCustomNameVisible(true);
            bee.setPersistent(false);
            bee.setRemoveWhenFarAway(true);
            setAttribute(bee, Attribute.MAX_HEALTH, 24.0);
            bee.setHealth(24.0);
            items.applyItemsAdderEntityModel("sifter_pollinator", bee);
        });
    }

    private void spawnTaggedHusk(Location location, String kind, String name, double health, double damage, double speed) {
        location.getWorld().spawn(location, Husk.class, CreatureSpawnEvent.SpawnReason.CUSTOM, false, husk -> {
            tagMob(husk, kind);
            husk.customName(Component.text(name));
            husk.setCustomNameVisible(true);
            husk.setPersistent(false);
            husk.setRemoveWhenFarAway(true);
            setAttribute(husk, Attribute.MAX_HEALTH, health);
            setAttribute(husk, Attribute.ATTACK_DAMAGE, damage);
            setAttribute(husk, Attribute.MOVEMENT_SPEED, speed);
            husk.setHealth(health);
            items.applyItemsAdderEntityModel(kind, husk);
        });
    }

    private void spawnTaggedCaveSpider(Location location, String kind, String name) {
        location.getWorld().spawn(location, CaveSpider.class, CreatureSpawnEvent.SpawnReason.CUSTOM, false, spider -> {
            tagMob(spider, kind);
            spider.customName(Component.text(name));
            spider.setCustomNameVisible(true);
            spider.setPersistent(false);
            spider.setRemoveWhenFarAway(true);
            setAttribute(spider, Attribute.MAX_HEALTH, 22.0);
            setAttribute(spider, Attribute.ATTACK_DAMAGE, 4.0);
            spider.setHealth(22.0);
            items.applyItemsAdderEntityModel(kind, spider);
        });
    }

    private void tagMob(LivingEntity entity, String kind) {
        entity.getPersistentDataContainer().set(siftMobKey, PersistentDataType.STRING, kind);
    }

    private void setAttribute(LivingEntity entity, Attribute attribute, double value) {
        var instance = entity.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }

    private void tickOwnedCompanions(Player player) {
        long now = System.currentTimeMillis();
        for (Entity entity : player.getNearbyEntities(32, 16, 32)) {
            String owner = entity.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
            if (!player.getUniqueId().toString().equals(owner) || entity.isDead()) continue;
            double distance = entity.getLocation().distanceSquared(player.getLocation());
            if (distance > 256.0) {
                Location target = player.getLocation().clone().add(1.0, 0.0, 1.0);
                if (target.getBlock().isPassable() && target.clone().add(0, 1, 0).getBlock().isPassable()) entity.teleport(target);
            } else if (distance > 16.0) {
                Vector direction = player.getLocation().toVector().subtract(entity.getLocation().toVector()).normalize();
                entity.setVelocity(direction.multiply(entity instanceof IronGolem ? 0.22 : 0.16));
            }
            String kind = entity.getPersistentDataContainer().get(siftMobKey, PersistentDataType.STRING);
            if ("echo_golem".equals(kind)) {
                long lastGift = entity.getPersistentDataContainer().getOrDefault(companionGiftKey, PersistentDataType.LONG, 0L);
                if (now - lastGift >= 60_000L) {
                    entity.getPersistentDataContainer().set(companionGiftKey, PersistentDataType.LONG, now);
                    addReward(player, items.soulBlock(1));
                    player.sendActionBar(Component.text("Your Echo Golem brought you a Soul Block."));
                }
            }
        }
    }
}
