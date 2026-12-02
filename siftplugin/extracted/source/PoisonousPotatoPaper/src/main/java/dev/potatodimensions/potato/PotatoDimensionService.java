package dev.potatodimensions.potato;

import dev.potatodimensions.dimension.DimensionWorlds;
import dev.potatodimensions.dimension.PotatoNoise;
import dev.potatodimensions.item.CustomItems;
import dev.potatodimensions.travel.TravelService;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Lightable;
import org.bukkit.block.data.Orientable;
import org.bukkit.block.BlockFace;
import org.bukkit.generator.structure.GeneratedStructure;
import org.bukkit.util.BoundingBox;
import org.bukkit.Axis;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Bat;
import org.bukkit.entity.CaveSpider;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Guardian;
import org.bukkit.entity.Husk;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Slime;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.attribute.Attribute;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Gameplay, structure and portal controller for Poisonous Potato Isles.
 * New block and entity IDs are represented by tagged vanilla-backed equivalents on Paper.
 */
public final class PotatoDimensionService implements Listener {
    private static final String STATE_READY = "READY";
    private static final String STATE_ACTIVE = "ACTIVE";
    private static final String STATE_DEFEATED = "DEFEATED";

    private final JavaPlugin plugin;
    private final DimensionWorlds dimensions;
    private final TravelService travel;
    private final CustomItems items;
    private final File file;
    private final NamespacedKey mobKey;
    private final NamespacedKey siteKey;
    private final NamespacedKey phaseKey;
    private final NamespacedKey potatoKillCountKey;
    private final NamespacedKey potatoBossDefeatedKey;
    private final NamespacedKey potatoPortalUsedKey;
    private final NamespacedKey potatoEnteredKey;
    private final Map<String, PotatoSite> sites = new LinkedHashMap<>();
    private final Set<String> portalBlocks = new HashSet<>();
    private final Set<String> pendingItemsAdderChunks = new HashSet<>();
    private final Map<String, String> placedTypes = new HashMap<>();
    private final Map<UUID, Long> portalCooldown = new HashMap<>();
    private final Map<UUID, Long> batteryCooldown = new HashMap<>();
    private final Map<UUID, BossBar> bossBars = new HashMap<>();
    private int populationTask = -1;

    public PotatoDimensionService(JavaPlugin plugin, DimensionWorlds dimensions,
                                  TravelService travel, CustomItems items) {
        this.plugin = plugin;
        this.dimensions = dimensions;
        this.travel = travel;
        this.items = items;
        this.file = new File(plugin.getDataFolder(), "potato-dimension.yml");
        this.mobKey = new NamespacedKey(plugin, "potato_mob");
        this.siteKey = new NamespacedKey(plugin, "potato_site");
        this.phaseKey = new NamespacedKey(plugin, "mega_spud_phase");
        this.potatoKillCountKey = new NamespacedKey(plugin, "potato_mob_kills");
        this.potatoBossDefeatedKey = new NamespacedKey(plugin, "potato_mega_spud_defeated");
        this.potatoPortalUsedKey = new NamespacedKey(plugin, "potato_portal_used");
        this.potatoEnteredKey = new NamespacedKey(plugin, "potato_dimension_entered");
        load();
    }

    public void start() {
        if (populationTask != -1) Bukkit.getScheduler().cancelTask(populationTask);
        populationTask = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, this::tickDimension, 100L, 60L);
    }

    public void shutdown() {
        if (populationTask != -1) Bukkit.getScheduler().cancelTask(populationTask);
        for (BossBar bar : bossBars.values()) bar.removeAll();
        bossBars.clear();
        save();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkLoad(ChunkLoadEvent event) {
        ChunkRef ref = new ChunkRef(event.getWorld().getUID(), event.getChunk().getX(), event.getChunk().getZ());
        World potato = dimensions.get("potato");
        World overworld = Bukkit.getWorld(plugin.getConfig().getString("mcdonalds.overworld-name", "world"));
        if (potato != null && event.getWorld().getUID().equals(potato.getUID())) {
            String pendingKey = ref.x + ":" + ref.z;
            if (event.isNewChunk() || pendingItemsAdderChunks.contains(pendingKey)) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!potato.isChunkLoaded(ref.x, ref.z)) return;
                    if (event.isNewChunk()) generateChunkFeatures(potato, ref.x, ref.z);
                    if (items.isItemsAdderReady()) {
                        applyItemsAdderSurfaceBlocks(potato, ref.x, ref.z);
                        pendingItemsAdderChunks.remove(pendingKey);
                    } else if (plugin.getConfig().getBoolean("itemsadder.use-custom-blocks", true)) {
                        pendingItemsAdderChunks.add(pendingKey);
                    }
                });
            }
        } else if (overworld != null && event.getWorld().getUID().equals(overworld.getUID())) {
            // Scan both newly generated and previously explored chunks. The site ID prevents repeats.
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (overworld.isChunkLoaded(ref.x, ref.z)) generateOverworldPedestals(overworld.getChunkAt(ref.x, ref.z));
            });
        }
    }

    /** Scans already-loaded Overworld chunks so existing villages/portals can receive Potato Pedestals. */
    public void scanLoadedOverworldChunks() {
        Bukkit.getScheduler().runTask(plugin, () -> {
            World overworld = Bukkit.getWorld(plugin.getConfig().getString("mcdonalds.overworld-name", "world"));
            if (overworld == null) return;
            for (org.bukkit.Chunk chunk : overworld.getLoadedChunks()) generateOverworldPedestals(chunk);
        });
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        String type = items.typeOf(event.getItemInHand());
        boolean isItemsAdderBlockItem = items.isItemsAdderItem(type);
        boolean portablePedestal = "potato_pedestal".equals(type)
                && (event.getBlockPlaced().getType() == Material.LODESTONE || isItemsAdderBlockItem);
        if (!isPotatoWorld(event.getBlockPlaced().getWorld()) && !portablePedestal) return;
        if (CustomItems.isCustomPotatoPlaceableType(type)
                && (isItemsAdderBlockItem || event.getBlockPlaced().getType() == CustomItems.materialForPotatoType(type))) {
            placedTypes.put(blockKey(event.getBlockPlaced()), isItemsAdderBlockItem ? "ia:" + type : type);
            save();
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (!isPotatoWorld(block.getWorld())) {
            String stored = placedTypes.remove(blockKey(block));
            String placed = stored != null && stored.startsWith("ia:") ? stored.substring(3) : stored;
            if ("potato_pedestal".equals(placed) && (block.getType() == Material.LODESTONE || stored != null && stored.startsWith("ia:"))) {
                if (stored != null && stored.startsWith("ia:") || items.isItemsAdderBlock(block)) {
                    // ItemsAdder is configured to drop its own custom pedestal item.
                    save();
                    return;
                }
                event.setDropItems(false);
                event.setExpToDrop(0);
                giveOrDrop(event.getPlayer(), block.getLocation(), items.potatoPlaceable("potato_pedestal", 1));
                save();
                return;
            }
            if (portalBlocks.remove(blockKey(block))) save();
            return;
        }
        String key = blockKey(block);
        if (portalBlocks.remove(key)) save();

        String stored = placedTypes.remove(key);
        if (stored != null) {
            boolean itemsAdderOwned = stored.startsWith("ia:") || items.isItemsAdderBlock(block);
            String placed = stored.startsWith("ia:") ? stored.substring(3) : stored;
            if (itemsAdderOwned) {
                save();
                return;
            }
            Material expected = CustomItems.materialForPotatoType(placed);
            if (expected != null && expected == block.getType()) {
                event.setDropItems(false);
                event.setExpToDrop(0);
                giveOrDrop(event.getPlayer(), block.getLocation(), items.potatoPlaceable(placed, 1));
                save();
                return;
            }
            save();
        }
        if (block.getType() == Material.GLOW_BERRIES) {
            event.setDropItems(false);
            event.setExpToDrop(0);
            giveOrDrop(event.getPlayer(), block.getLocation(), items.potatoFruit());
            return;
        }
        if (block.getType() == Material.POTATOES && block.getBlockData() instanceof org.bukkit.block.data.Ageable ageable
                && ageable.getAge() >= ageable.getMaximumAge() && ThreadLocalRandom.current().nextInt(5) == 0) {
            giveOrDrop(event.getPlayer(), block.getLocation(), items.potatoFruit());
        }
        String natural = CustomItems.naturalPotatoDropType(block.getType());
        if (natural == null) return;
        event.setDropItems(false);
        event.setExpToDrop(0);
        giveOrDrop(event.getPlayer(), block.getLocation(), items.potatoPlaceable(natural, 1));
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            if (event.getAction() == Action.RIGHT_CLICK_AIR && event.getHand() == EquipmentSlot.HAND
                    && items.is(event.getItem(), "potato_eye")) {
                event.setCancelled(true);
                locateNearest(event.getPlayer());
            }
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null) return;
        Player player = event.getPlayer();

        String pedestalStoredType = placedTypes.get(blockKey(block));
        boolean registeredPedestal = "potato_pedestal".equals(pedestalStoredType)
                || "ia:potato_pedestal".equals(pedestalStoredType)
                || sites.values().stream().anyMatch(site -> site.worldId.equals(block.getWorld().getUID().toString())
                && site.x == block.getX() && site.y == block.getY() && site.z == block.getZ()
                && Set.of("overworld_pedestal", "potato_village", "ruined_portatol", "colosseum", "potato_return_portal").contains(site.kind));
        if ((block.getType() == Material.LODESTONE || items.isItemsAdderBlock(block)) && registeredPedestal
                && event.getItem() != null && event.getItem().getType() == Material.POISONOUS_POTATO) {
            event.setCancelled(true);
            openPortal(block, player);
            return;
        }

        if (!isPotatoWorld(block.getWorld())) return;
        String storedCustomType = placedTypes.get(blockKey(block));
        String customType = storedCustomType != null && storedCustomType.startsWith("ia:")
                ? storedCustomType.substring(3) : storedCustomType;
        if ("potato_frying_table".equals(customType)) {
            event.setCancelled(true);
            ItemStack held = player.getInventory().getItemInMainHand();
            if (held.getType() == Material.POTATO && held.getAmount() >= 2) {
                consumeMainHand(player, 2);
                giveOrDrop(player, player.getLocation(), items.hashBrowns(2));
                player.sendActionBar(Component.text("The Frying Table made two Hash Browns."));
            } else if (held.getType() == Material.POISONOUS_POTATO && held.getAmount() >= 2) {
                consumeMainHand(player, 2);
                giveOrDrop(player, player.getLocation(), items.poisonousMashedPotato());
                player.sendActionBar(Component.text("The Frying Table made Poisonous Mashed Potato."));
            } else {
                player.sendMessage(Component.text("Hold two ordinary potatoes for Hash Browns or two poisonous potatoes for Poisonous Mashed Potato."));
            }
            return;
        }
        if ("potato_refinery".equals(customType)) {
            event.setCancelled(true);
            ItemStack held = player.getInventory().getItemInMainHand();
            boolean poisonous = held.getType() == Material.POISONOUS_POTATO;
            if ((held.getType() == Material.POTATO || poisonous) && held.getAmount() >= 2
                    && player.getInventory().contains(Material.GLASS_BOTTLE)) {
                consumeMainHand(player, 2);
                player.getInventory().removeItem(new ItemStack(Material.GLASS_BOTTLE, 1));
                giveOrDrop(player, player.getLocation(), items.potatoOil(poisonous));
                player.sendActionBar(Component.text(poisonous ? "The Refinery pressed Poisonous Potato Oil." : "The Refinery pressed Potato Oil."));
            } else {
                player.sendMessage(Component.text("Hold two potatoes and carry an empty glass bottle to refine oil."));
            }
            return;
        }
        if ("potato_battery".equals(customType) || block.getType() == Material.REDSTONE_LAMP) {
            event.setCancelled(true);
            // ItemsAdder ENTITY blocks are visual display blocks rather than Lightable states.
            // Toggle them through a lit vanilla redstone lamp, then restore the custom block when
            // switched off. This keeps the battery interactive without requiring another model ID.
            if (items.isItemsAdderBlock(block)) {
                if (!items.removeItemsAdderBlock(block)) {
                    player.sendMessage(Component.text("The Potato Battery could not change state."));
                    return;
                }
                block.setType(Material.REDSTONE_LAMP, false);
                BlockData litData = block.getBlockData();
                if (litData instanceof Lightable lightable) {
                    lightable.setLit(true);
                    block.setBlockData(lightable, false);
                }
                placedTypes.put(blockKey(block), "potato_battery");
                save();
                player.sendActionBar(Component.text("Potato Battery: ON"));
                return;
            }

            BlockData data = block.getBlockData();
            if (data instanceof Lightable lightable) {
                boolean turnOn = !lightable.isLit();
                lightable.setLit(turnOn);
                block.setBlockData(lightable, false);
                if (!turnOn && items.isItemsAdderReady()
                        && items.placeItemsAdderBlock("potato_battery", block)) {
                    placedTypes.put(blockKey(block), "ia:potato_battery");
                } else {
                    placedTypes.put(blockKey(block), "potato_battery");
                }
                save();
                player.sendActionBar(Component.text(turnOn ? "Potato Battery: ON" : "Potato Battery: OFF"));
            }
        }

        if (items.is(event.getItem(), "potato_peeler")
                && (block.getType() == Material.GRASS_BLOCK || block.getType() == Material.MYCELIUM)) {
            event.setCancelled(true);
            block.setType(Material.TERRACOTTA, false);
            giveOrDrop(player, block.getLocation(), items.potatoPlaceable("potato_terre_de_pomme", 1));
            damagePeeler(event.getItem());
            player.getWorld().spawnParticle(Particle.BLOCK, block.getLocation().add(0.5, 0.7, 0.5),
                    10, 0.25, 0.2, 0.25, Material.TERRACOTTA.createBlockData());
            player.sendActionBar(Component.text("You peeled the ground into Terre de Pomme."));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null || event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) return;
        Player player = event.getPlayer();
        Location to = event.getTo();
        if (isPotatoWorld(to.getWorld())) {
            recordBiomeDiscovery(player, PotatoNoise.biome(to.getWorld().getSeed(), to.getBlockX(), to.getBlockZ()));
            recordNearbyLandmarks(player);
        }
        String key = locationKey(to.getWorld(), to.getBlockX(), to.getBlockY(), to.getBlockZ());
        String below = locationKey(to.getWorld(), to.getBlockX(), to.getBlockY() - 1, to.getBlockZ());
        boolean onPortal = (portalBlocks.contains(key) && to.getBlock().getType() == Material.NETHER_PORTAL)
                || (portalBlocks.contains(below) && to.getBlock().getRelative(BlockFace.DOWN).getType() == Material.NETHER_PORTAL);
        if (onPortal) {
            long now = System.currentTimeMillis();
            if (portalCooldown.getOrDefault(player.getUniqueId(), 0L) < now) {
                portalCooldown.put(player.getUniqueId(), now + 3500L);
                Bukkit.getScheduler().runTaskLater(plugin, () -> portalCooldown.remove(player.getUniqueId()), 75L);
                player.getPersistentDataContainer().set(potatoPortalUsedKey, PersistentDataType.BYTE, (byte) 1);
                if (isPotatoWorld(player.getWorld())) travel.exit(player);
                else travel.enter(player, "potato");
            }
        }

        Block floor = to.getBlock().getRelative(BlockFace.DOWN);
        if (isPotatoWorld(to.getWorld()) && floor.getType() == Material.REDSTONE_LAMP
                && floor.getBlockData() instanceof Lightable lightable && lightable.isLit()) {
            long now = System.currentTimeMillis();
            if (batteryCooldown.getOrDefault(player.getUniqueId(), 0L) < now) {
                batteryCooldown.put(player.getUniqueId(), now + 1000L);
                player.damage(1.0);
                player.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, floor.getLocation().add(0.5, 1, 0.5), 6, 0.25, 0.1, 0.25, 0.02);
            }
        }
    }

    @EventHandler
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        if (!isPotatoWorld(player.getWorld())) return;
        ensurePotatoReturnPortal(player.getWorld());
        boolean firstVisit = !player.getPersistentDataContainer().has(potatoEnteredKey, PersistentDataType.BYTE);
        player.getPersistentDataContainer().set(potatoEnteredKey, PersistentDataType.BYTE, (byte) 1);
        if (firstVisit) player.sendMessage(Component.text("You have entered Poisonous Potato Isles. Discover all five regions and find a Colosseum."));
        recordBiomeDiscovery(player, PotatoNoise.biome(player.getWorld().getSeed(), player.getLocation().getBlockX(), player.getLocation().getBlockZ()));
    }

    @EventHandler(ignoreCancelled = true)
    public void onPotatoMobAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof LivingEntity attacker)) return;
        String kind = attacker.getPersistentDataContainer().get(mobKey, PersistentDataType.STRING);
        if (kind == null || !(event.getEntity() instanceof LivingEntity victim)) return;
        switch (kind) {
            case "poisonous_potato_zombie" -> victim.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 60, 0));
            case "toxifin_slab" -> victim.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 50, 0));
            case "plaguewhale_slab" -> {
                victim.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 80, 1));
                victim.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 40, 0));
            }
            default -> { }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBossDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Slime slime)) return;
        String kind = slime.getPersistentDataContainer().get(mobKey, PersistentDataType.STRING);
        if (!"mega_spud".equals(kind)) return;
        int phase = slime.getPersistentDataContainer().getOrDefault(phaseKey, PersistentDataType.INTEGER, 1);
        double maxHealth = maxHealth(slime);
        if (slime.getHealth() - event.getFinalDamage() > 0) return;
        if (phase <= 1) return;

        event.setCancelled(true);
        int nextPhase = phase - 1;
        slime.getPersistentDataContainer().set(phaseKey, PersistentDataType.INTEGER, nextPhase);
        setMaxHealth(slime, 64.0);
        slime.setHealth(64.0);
        slime.setSize(Math.max(1, Math.min(5, (nextPhase + 1) / 2)));
        slime.getWorld().spawnParticle(Particle.EXPLOSION, slime.getLocation().add(0, 1, 0), 1, 0.2, 0.2, 0.2, 0);
        slime.getWorld().spawnParticle(Particle.POOF, slime.getLocation(), 24, 0.7, 0.4, 0.7, 0.04);
        slime.getWorld().playSound(slime.getLocation(), org.bukkit.Sound.ENTITY_SLIME_SQUISH, 1.0f, 0.65f + nextPhase * 0.045f);
        updateBossBar(slime, nextPhase);
        if (nextPhase == 7 || nextPhase == 4 || nextPhase == 2) spawnBossWave(slime, nextPhase);
    }

    @EventHandler
    public void onMobDeath(EntityDeathEvent event) {
        Entity entity = event.getEntity();
        String kind = entity.getPersistentDataContainer().get(mobKey, PersistentDataType.STRING);
        if (kind == null || kind.equals("potato_farm_animal")) return;
        event.getDrops().clear();
        event.setDroppedExp(0);
        Player killer = entity instanceof LivingEntity living ? living.getKiller() : null;
        if (killer != null) {
            var pdc = killer.getPersistentDataContainer();
            pdc.set(potatoKillCountKey, PersistentDataType.INTEGER,
                    pdc.getOrDefault(potatoKillCountKey, PersistentDataType.INTEGER, 0) + 1);
        }
        switch (kind) {
            case "poisonous_potato_zombie" -> event.getDrops().add(new ItemStack(Material.POISONOUS_POTATO, 1 + ThreadLocalRandom.current().nextInt(2)));
            case "batato" -> event.getDrops().add(new ItemStack(Material.POTATO, 1));
            case "toxifin_slab" -> event.getDrops().add(new ItemStack(Material.PRISMARINE_SHARD, 2 + ThreadLocalRandom.current().nextInt(3)));
            case "plaguewhale_slab" -> event.getDrops().add(new ItemStack(Material.PRISMARINE_CRYSTALS, 2 + ThreadLocalRandom.current().nextInt(3)));
            case "mega_spud" -> {
                event.getDrops().add(items.megaSpudHeart());
                event.getDrops().add(new ItemStack(Material.POISONOUS_POTATO, 16));
                String siteId = entity.getPersistentDataContainer().get(siteKey, PersistentDataType.STRING);
                PotatoSite site = siteId == null ? null : sites.get(siteId);
                if (site != null) {
                    site.state = STATE_DEFEATED;
                    site.bossUuid = null;
                    save();
                }
                if (killer != null) killer.getPersistentDataContainer().set(potatoBossDefeatedKey, PersistentDataType.BYTE, (byte) 1);
                BossBar bar = bossBars.remove(entity.getUniqueId());
                if (bar != null) bar.removeAll();
                for (Player viewer : entity.getWorld().getPlayers()) {
                    viewer.sendMessage(Component.text("The Mega Spud has been defeated! The Colosseum falls quiet."));
                }
            }
            default -> { }
        }
    }

    public void sendStatus(Player player) {
        World potato = dimensions.get("potato");
        if (potato == null) {
            player.sendMessage(Component.text("Poisonous Potato Isles is not loaded."));
            return;
        }
        if (isPotatoWorld(player.getWorld())) {
            PotatoNoise.Biome biome = PotatoNoise.biome(potato.getSeed(), player.getLocation().getBlockX(), player.getLocation().getBlockZ());
            player.sendMessage(Component.text("Current region: " + pretty(biome.name())
                    + " | altitude: " + player.getLocation().getBlockY()));
        }
        long colosseums = sites.values().stream().filter(site -> site.kind.equals("colosseum")).count();
        long portatols = sites.values().stream().filter(site -> site.kind.equals("ruined_portatol")).count();
        long pedestals = sites.values().stream().filter(site -> site.kind.equals("overworld_pedestal")).count();
        player.sendMessage(Component.text("Poisonous Potato Isles: five regions | floating islands | "
                + colosseums + " Colosseums | " + portatols + " Ruined Portatols | "
                + pedestals + " Overworld Pedestals | Potato mobs and Mega Spud"));
    }

    public void sendProgress(Player player) {
        var pdc = player.getPersistentDataContainer();
        int discovered = 0;
        for (PotatoNoise.Biome biome : PotatoNoise.Biome.values()) {
            NamespacedKey key = biomeKey(biome);
            boolean done = pdc.has(key, PersistentDataType.BYTE);
            if (done) discovered++;
            player.sendMessage(Component.text((done ? "[✓] " : "[ ] ") + pretty(biome.name())));
        }
        int kills = pdc.getOrDefault(potatoKillCountKey, PersistentDataType.INTEGER, 0);
        boolean boss = pdc.has(potatoBossDefeatedKey, PersistentDataType.BYTE);
        boolean portal = pdc.has(potatoPortalUsedKey, PersistentDataType.BYTE);
        long discoveredStructures = pdc.getOrDefault(new NamespacedKey(plugin, "potato_landmarks_found"), PersistentDataType.INTEGER, 0);
        player.sendMessage(Component.text("Potato Isles progress: " + discovered + "/5 regions, " + kills
                + " hostile creatures defeated, " + discoveredStructures + " landmarks found, portal used: "
                + (portal ? "yes" : "no") + ", Mega Spud defeated: " + (boss ? "yes" : "no")));
    }

    private void recordBiomeDiscovery(Player player, PotatoNoise.Biome biome) {
        NamespacedKey key = biomeKey(biome);
        var pdc = player.getPersistentDataContainer();
        if (pdc.has(key, PersistentDataType.BYTE)) return;
        pdc.set(key, PersistentDataType.BYTE, (byte) 1);
        player.sendMessage(Component.text("New Potato region discovered: " + pretty(biome.name()) + "!"));
    }

    private void recordNearbyLandmarks(Player player) {
        var pdc = player.getPersistentDataContainer();
        int found = pdc.getOrDefault(new NamespacedKey(plugin, "potato_landmarks_found"), PersistentDataType.INTEGER, 0);
        for (PotatoSite site : sites.values()) {
            if (!site.worldId.equals(player.getWorld().getUID().toString())) continue;
            if (player.getLocation().distanceSquared(new Location(player.getWorld(), site.x + 0.5, site.y, site.z + 0.5)) > 14 * 14) continue;
            NamespacedKey key = new NamespacedKey(plugin, "potato_landmark_" + site.kind);
            if (pdc.has(key, PersistentDataType.BYTE)) continue;
            pdc.set(key, PersistentDataType.BYTE, (byte) 1);
            found++;
            player.sendMessage(Component.text("Landmark discovered: " + pretty(site.kind) + "!"));
        }
        pdc.set(new NamespacedKey(plugin, "potato_landmarks_found"), PersistentDataType.INTEGER, found);
    }

    private NamespacedKey biomeKey(PotatoNoise.Biome biome) {
        return new NamespacedKey(plugin, "potato_biome_" + biome.name().toLowerCase(Locale.ROOT));
    }

    public void locateNearest(Player player) {
        World potato = dimensions.get("potato");
        if (potato == null) return;
        World overworld = Bukkit.getWorld(plugin.getConfig().getString("mcdonalds.overworld-name", "world"));
        World targetWorld;
        Set<String> targetKinds;
        if (overworld != null && player.getWorld().getUID().equals(overworld.getUID())) {
            targetWorld = overworld;
            targetKinds = Set.of("overworld_pedestal");
        } else if (isPotatoWorld(player.getWorld())) {
            targetWorld = potato;
            targetKinds = Set.of("colosseum", "ruined_portatol", "potato_mineshaft", "hash_well",
                    "potato_shipwreck", "potato_witch_hut", "potato_treasure", "potato_geode", "potato_return_portal");
        } else {
            player.sendMessage(Component.text("The Potato Eye works in the Overworld and Poisonous Potato Isles."));
            return;
        }
        Location origin = player.getLocation();
        PotatoSite nearest = sites.values().stream()
                .filter(site -> targetKinds.contains(site.kind) && site.worldId.equals(targetWorld.getUID().toString()))
                .min(java.util.Comparator.comparingDouble(site -> origin.distanceSquared(
                        new Location(targetWorld, site.x + 0.5, site.y, site.z + 0.5))))
                .orElse(null);
        if (nearest == null) {
            player.sendMessage(Component.text(targetWorld.equals(potato)
                    ? "No Potato Eye landmark has been discovered yet. Explore newly generated islands."
                    : "No Potato Pedestal has been found in a generated village, ruined portal or stronghold yet."));
            return;
        }
        Location target = new Location(targetWorld, nearest.x + 0.5, nearest.y, nearest.z + 0.5);
        player.sendMessage(Component.text("Potato Eye points toward " + pretty(nearest.kind)
                + " at X " + nearest.x + ", Y " + nearest.y + ", Z " + nearest.z + "."));
        if (player.getWorld().getUID().equals(targetWorld.getUID())) {
            player.setCompassTarget(target);
            player.getWorld().spawnParticle(Particle.PORTAL, target, 28, 0.8, 1.0, 0.8, 0.05);
        } else {
            player.sendMessage(Component.text("The Eye has found a target in " + targetWorld.getName()
                    + ". Coordinates: " + nearest.x + ", " + nearest.y + ", " + nearest.z + ". Travel there to follow the compass."));
        }
    }

    private void generateOverworldPedestals(org.bukkit.Chunk chunk) {
        World world = chunk.getWorld();
        World configured = Bukkit.getWorld(plugin.getConfig().getString("mcdonalds.overworld-name", "world"));
        if (configured == null || !world.getUID().equals(configured.getUID())) return;
        for (GeneratedStructure generated : chunk.getStructures()) {
            String path = generated.getStructure().getKey().getKey();
            if (!(path.startsWith("village") || path.startsWith("ruined_portal") || path.equals("stronghold"))) continue;
            BoundingBox box = generated.getBoundingBox();
            int x = (int) Math.floor((box.getMinX() + box.getMaxX()) * 0.5);
            int z = (int) Math.floor((box.getMinZ() + box.getMaxZ()) * 0.5);
            if ((x >> 4) != chunk.getX() || (z >> 4) != chunk.getZ()) continue;
            String siteId = "overworld_pedestal_" + x + "_" + z;
            if (sites.containsKey(siteId)) continue;
            int groundY = world.getHighestBlockYAt(x, z);
            if (groundY < world.getMinHeight() + 2 || groundY >= world.getMaxHeight() - 8) continue;
            fill(world, x - 1, groundY, z - 1, x + 1, groundY, z + 1, Material.TUFF);
            Block pedestal = world.getBlockAt(x, groundY + 1, z);
            pedestal.setType(Material.LODESTONE, false);
            boolean customPedestal = items.placeItemsAdderBlock("potato_pedestal", pedestal);
            if (customPedestal) placedTypes.put(blockKey(pedestal), "ia:potato_pedestal");
            sites.put(siteId, new PotatoSite(siteId, "overworld_pedestal", world.getUID().toString(),
                    x, groundY + 1, z, STATE_READY, null));
            world.spawnParticle(Particle.END_ROD, pedestal.getLocation().add(0.5, 1.0, 0.5), 6, 0.25, 0.3, 0.25, 0.01);
            save();
        }
    }

    /** Converts already spawned Potato Isles creatures after the ItemsAdder entity registry is ready. */
    public void refreshLoadedEntitiesForItemsAdder() {
        if (!items.isItemsAdderReady() || !plugin.getConfig().getBoolean("itemsadder.use-custom-entities", true)) return;
        World potato = dimensions.get("potato");
        if (potato == null) return;
        for (org.bukkit.entity.Entity entity : potato.getEntities()) {
            if (!(entity instanceof LivingEntity living)) continue;
            String kind = living.getPersistentDataContainer().get(mobKey, PersistentDataType.STRING);
            if (kind == null || kind.equals(items.itemsAdderEntityId(living))) continue;
            items.applyItemsAdderEntityModel(kind, living);
        }
    }

    /** Converts known Overworld portal pedestals after ItemsAdder has loaded its block registry. */
    public void refreshLoadedOverworldPedestals() {
        World overworld = Bukkit.getWorld(plugin.getConfig().getString("mcdonalds.overworld-name", "world"));
        if (overworld == null || !plugin.getConfig().getBoolean("itemsadder.use-custom-blocks", true)) return;
        for (PotatoSite site : sites.values()) {
            if (!"overworld_pedestal".equals(site.kind)
                    || !overworld.getUID().toString().equals(site.worldId)) continue;
            int chunkX = site.x >> 4, chunkZ = site.z >> 4;
            if (!overworld.isChunkLoaded(chunkX, chunkZ)) continue;
            Block pedestal = overworld.getBlockAt(site.x, site.y, site.z);
            if (pedestal.getType() == Material.LODESTONE && !items.isItemsAdderBlock(pedestal)) {
                if (items.placeItemsAdderBlock("potato_pedestal", pedestal)) {
                    placedTypes.put(blockKey(pedestal), "ia:potato_pedestal");
                    save();
                }
            }
        }
    }

    /** Applies ItemsAdder custom block models to newly generated Potato Isles surface palette blocks. */
    private void applyItemsAdderSurfaceBlocks(World world, int chunkX, int chunkZ) {
        if (!plugin.getConfig().getBoolean("itemsadder.use-custom-blocks", true)) return;
        boolean saveRecords = false;
        for (int localX = 0; localX < 16; localX++) {
            int x = chunkX * 16 + localX;
            for (int localZ = 0; localZ < 16; localZ++) {
                int z = chunkZ * 16 + localZ;
                int surfaceY = PotatoNoise.surfaceHeight(world.getSeed(), x, z);
                if (surfaceY == Integer.MIN_VALUE) continue;
                int fromY = Math.max(world.getMinHeight() + 1, surfaceY - 5);
                int toY = Math.min(world.getMaxHeight() - 2, surfaceY + 14);
                for (int y = fromY; y <= toY; y++) {
                    Block block = world.getBlockAt(x, y, z);
                    String customId = CustomItems.naturalPotatoDropType(block.getType());
                    if (customId == null || items.isItemsAdderBlock(block)) continue;
                    if (!items.placeItemsAdderBlock(customId, block)) continue;
                    if (Set.of("potato_pedestal", "potato_battery", "potato_frying_table", "potato_refinery")
                            .contains(customId)) {
                        placedTypes.put(blockKey(block), "ia:" + customId);
                        saveRecords = true;
                    }
                }
            }
        }
        if (saveRecords) save();
    }

    /** Converts already-loaded Potato Isles chunks after ItemsAdder finishes loading its content registry. */
    public void refreshLoadedChunksForItemsAdder() {
        World potato = dimensions.get("potato");
        if (potato == null || !items.isItemsAdderReady()
                || !plugin.getConfig().getBoolean("itemsadder.use-custom-blocks", true)) return;
        for (String key : new HashSet<>(pendingItemsAdderChunks)) {
            String[] parts = key.split(":");
            if (parts.length != 2) continue;
            try {
                int chunkX = Integer.parseInt(parts[0]), chunkZ = Integer.parseInt(parts[1]);
                if (!potato.isChunkLoaded(chunkX, chunkZ)) continue;
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (potato.isChunkLoaded(chunkX, chunkZ)) {
                        applyItemsAdderSurfaceBlocks(potato, chunkX, chunkZ);
                        pendingItemsAdderChunks.remove(key);
                    }
                });
            } catch (NumberFormatException ignored) {
                pendingItemsAdderChunks.remove(key);
            }
        }
    }

    private void generateChunkFeatures(World world, int chunkX, int chunkZ) {
        int anchorX = chunkX * 16 + 8;
        int anchorZ = chunkZ * 16 + 8;
        int y = PotatoNoise.surfaceHeight(world.getSeed(), anchorX, anchorZ);
        if (y == Integer.MIN_VALUE) return;
        PotatoNoise.Biome biome = PotatoNoise.biome(world.getSeed(), anchorX, anchorZ);
        Random random = new Random(world.getSeed() ^ ((long) chunkX * 0x9E3779B185EBCA87L)
                ^ ((long) chunkZ * 0xC2B2AE3D27D4EB4FL));
        int roll = random.nextInt(1000);
        if (roll < 2) {
            buildColosseum(world, anchorX, y, anchorZ, chunkX, chunkZ);
        } else if (roll < 12 && (biome == PotatoNoise.Biome.ARBORETUM
                || biome == PotatoNoise.Biome.CORRUPTION || biome == PotatoNoise.Biome.FIELDS)) {
            buildVillage(world, anchorX, y, anchorZ, random, chunkX, chunkZ);
        } else if (roll < 52) {
            buildRuinedPortatol(world, anchorX, y, anchorZ, chunkX, chunkZ);
        } else if (roll < 90) {
            buildMineshaft(world, anchorX, Math.max(world.getMinHeight() + 12, y - 18), anchorZ, random, chunkX, chunkZ);
        } else if (roll < 125 && biome == PotatoNoise.Biome.HASH) {
            buildHashWell(world, anchorX, y, anchorZ, random, chunkX, chunkZ);
        } else if (roll < 145 && biome == PotatoNoise.Biome.WASTELAND) {
            buildPotatoShipwreck(world, anchorX, y, anchorZ, random, chunkX, chunkZ);
        } else if (roll < 160 && (biome == PotatoNoise.Biome.CORRUPTION || biome == PotatoNoise.Biome.HASH)) {
            buildPotatoWitchHut(world, anchorX, y, anchorZ, chunkX, chunkZ);
        } else if (roll < 184) {
            buildPotatoTreasure(world, anchorX, y, anchorZ, random, chunkX, chunkZ);
        } else if (roll < 205 && y - 18 > world.getMinHeight() + 4) {
            buildPotatoGeode(world, anchorX, y - 18, anchorZ, random, chunkX, chunkZ);
        }
    }

    private int findSurface(long seed, int chunkX, int chunkZ) {
        for (int radius = 0; radius <= 7; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    int x = chunkX * 16 + 8 + dx;
                    int z = chunkZ * 16 + 8 + dz;
                    int y = PotatoNoise.surfaceHeight(seed, x, z);
                    if (y != Integer.MIN_VALUE) return y;
                }
            }
        }
        return Integer.MIN_VALUE;
    }

    private void buildRuinedPortatol(World world, int x, int y, int z, int chunkX, int chunkZ) {
        int floor = y;
        fill(world, x - 3, floor, z - 3, x + 3, floor, z + 3, Material.TUFF);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = 1; dy <= 5; dy++) {
                if (Math.abs(dx) == 2 || dy == 1 || dy == 5) {
                    Material frame = ((dx + dy) % 4 == 0) ? Material.CRYING_OBSIDIAN : Material.OBSIDIAN;
                    world.getBlockAt(x + dx, floor + dy, z).setType(frame, false);
                }
            }
        }
        world.getBlockAt(x, floor + 1, z + 3).setType(Material.LODESTONE, false);
        world.getBlockAt(x, floor + 1, z - 2).setType(Material.CHEST, false);
        fill(world, x - 3, floor + 1, z - 3, x - 3, floor + 2, z - 3, Material.MOSSY_COBBLESTONE);
        registerSite("ruined_portatol", world, x, floor + 1, z + 3, chunkX, chunkZ);
    }

    private void buildVillage(World world, int x, int y, int z, Random random, int chunkX, int chunkZ) {
        fill(world, x - 6, y, z - 6, x + 6, y, z + 6, Material.PACKED_MUD);
        fill(world, x - 1, y, z - 6, x + 1, y, z + 6, Material.DIRT_PATH);
        fill(world, x - 6, y, z - 1, x + 6, y, z + 1, Material.DIRT_PATH);
        buildPotatoHouse(world, x - 4, y + 1, z - 4, random.nextBoolean());
        buildPotatoHouse(world, x + 4, y + 1, z - 4, random.nextBoolean());
        buildPotatoHouse(world, x - 4, y + 1, z + 4, random.nextBoolean());
        buildPotatoHouse(world, x + 4, y + 1, z + 4, random.nextBoolean());
        world.getBlockAt(x, y + 1, z).setType(Material.LODESTONE, false);
        world.getBlockAt(x, y + 1, z + 2).setType(Material.SMOKER, false);
        Block chest = world.getBlockAt(x + 1, y + 1, z);
        chest.setType(Material.CHEST, false);
        fillChest(chest, List.of(items.potatoEye(), new ItemStack(Material.POTATO, 12), items.potatoPlaceable("potato_sprout", 2)));
        Villager villager = world.spawn(new Location(world, x + 0.5, y + 1, z + 0.5), Villager.class);
        villager.setCustomName("Potato Villager");
        villager.setCustomNameVisible(false);
        villager.setProfession(Villager.Profession.FARMER);
        List<MerchantRecipe> trades = new ArrayList<>();
        MerchantRecipe eyeTrade = new MerchantRecipe(items.potatoEye(), 12);
        eyeTrade.addIngredient(new ItemStack(Material.POISONOUS_POTATO, 8));
        eyeTrade.addIngredient(new ItemStack(Material.EMERALD, 2));
        trades.add(eyeTrade);
        MerchantRecipe oilTrade = new MerchantRecipe(items.potatoOil(false), 16);
        oilTrade.addIngredient(new ItemStack(Material.POTATO, 12));
        oilTrade.addIngredient(new ItemStack(Material.EMERALD, 1));
        trades.add(oilTrade);
        MerchantRecipe berryTrade = new MerchantRecipe(items.potatoFruit(), 8);
        berryTrade.addIngredient(new ItemStack(Material.EMERALD, 3));
        trades.add(berryTrade);
        villager.setRecipes(trades);
        registerSite("potato_village", world, x, y + 1, z, chunkX, chunkZ);
    }

    private void buildPotatoHouse(World world, int cx, int y, int cz, boolean brickRoof) {
        fill(world, cx - 2, y, cz - 2, cx + 2, y + 4, cz + 2, Material.AIR);
        fill(world, cx - 2, y, cz - 2, cx + 2, y, cz + 2, Material.BRICKS);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if (Math.abs(dx) == 2 || Math.abs(dz) == 2) {
                for (int dy = 1; dy <= 3; dy++) {
                    if (!(dx == 0 && dz == -2 && dy < 3)) world.getBlockAt(cx + dx, y + dy, cz + dz).setType(Material.OAK_PLANKS, false);
                }
            }
        }
        Material roof = brickRoof ? Material.BRICKS : Material.HAY_BLOCK;
        fill(world, cx - 2, y + 4, cz - 2, cx + 2, y + 4, cz + 2, roof);
        world.getBlockAt(cx, y + 1, cz - 2).setType(Material.OAK_DOOR, false);
        world.getBlockAt(cx - 1, y + 2, cz - 2).setType(Material.GLASS_PANE, false);
        world.getBlockAt(cx + 1, y + 2, cz - 2).setType(Material.GLASS_PANE, false);
    }

    private void buildColosseum(World world, int x, int y, int z, int chunkX, int chunkZ) {
        fill(world, x - 6, y, z - 6, x + 6, y, z + 6, Material.BRICKS);
        for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
            if (Math.abs(dx) == 6 || Math.abs(dz) == 6) {
                for (int dy = 1; dy <= 4; dy++) {
                    Material wall = (dy == 4 || ((dx + dz) & 3) == 0) ? Material.POLISHED_BLACKSTONE_BRICKS : Material.BRICKS;
                    world.getBlockAt(x + dx, y + dy, z + dz).setType(wall, false);
                }
            }
        }
        for (int dx : new int[]{-4, 4}) for (int dz : new int[]{-4, 4}) {
            fill(world, x + dx - 1, y + 1, z + dz - 1, x + dx + 1, y + 6, z + dz + 1, Material.BROWN_TERRACOTTA);
        }
        fill(world, x - 2, y + 1, z - 2, x + 2, y + 1, z + 2, Material.GOLD_BLOCK);
        world.getBlockAt(x, y + 2, z).setType(Material.LODESTONE, false);
        Block chest = world.getBlockAt(x + 2, y + 2, z);
        chest.setType(Material.CHEST, false);
        fillChest(chest, List.of(items.potatoEye(), items.potatoPeeler(), new ItemStack(Material.POISONOUS_POTATO, 16)));
        registerSite("colosseum", world, x, y + 2, z, chunkX, chunkZ);
    }

    private void buildMineshaft(World world, int x, int y, int z, Random random, int chunkX, int chunkZ) {
        fill(world, x - 6, y, z - 2, x + 6, y + 3, z + 2, Material.AIR);
        for (int dx = -6; dx <= 6; dx++) {
            if (dx % 3 == 0) {
                for (int dz = -2; dz <= 2; dz++) {
                    world.getBlockAt(x + dx, y, z + dz).setType(Material.OAK_PLANKS, false);
                    world.getBlockAt(x + dx, y + 3, z + dz).setType(Material.OAK_LOG, false);
                }
                for (int dy = 1; dy <= 2; dy++) {
                    world.getBlockAt(x + dx, y + dy, z - 2).setType(Material.OAK_FENCE, false);
                    world.getBlockAt(x + dx, y + dy, z + 2).setType(Material.OAK_FENCE, false);
                }
            }
            if (dx > -6) world.getBlockAt(x + dx, y + 1, z).setType(Material.RAIL, false);
        }
        Block chest = world.getBlockAt(x + 4, y + 1, z + 1);
        chest.setType(Material.CHEST, false);
        fillChest(chest, List.of(items.potatoEye(), new ItemStack(Material.POTATO, 8), items.potatoPlaceable("potato_bud", 2)));
        registerSite("potato_mineshaft", world, x, y, z, chunkX, chunkZ);
    }

    private void buildHashWell(World world, int x, int y, int z, Random random, int chunkX, int chunkZ) {
        fill(world, x - 2, y, z - 2, x + 2, y, z + 2, Material.SANDSTONE);
        fill(world, x - 1, y + 1, z - 1, x + 1, y + 2, z + 1, Material.AIR);
        for (int dx : new int[]{-2, 2}) for (int dz : new int[]{-2, 2}) {
            fill(world, x + dx, y + 1, z + dz, x + dx, y + 3, z + dz, Material.SANDSTONE_WALL);
        }
        world.getBlockAt(x, y + 1, z).setType(Material.WATER, false);
        Block chest = world.getBlockAt(x + 1, y + 1, z + 1);
        chest.setType(Material.CHEST, false);
        fillChest(chest, List.of(items.potatoEye(), items.potatoOil(true), new ItemStack(Material.POISONOUS_POTATO, 8 + random.nextInt(9))));
        registerSite("hash_well", world, x, y + 1, z, chunkX, chunkZ);
    }

    private void buildPotatoShipwreck(World world, int x, int y, int z, Random random, int chunkX, int chunkZ) {
        Material wood = Material.MANGROVE_PLANKS;
        fill(world, x - 6, y, z - 2, x + 6, y, z + 2, wood);
        fill(world, x - 5, y + 1, z - 1, x + 5, y + 1, z + 1, wood);
        for (int dx = -4; dx <= 4; dx += 2) {
            world.getBlockAt(x + dx, y + 2, z).setType(Material.MANGROVE_LOG, false);
        }
        world.getBlockAt(x - 5, y + 1, z - 2).setType(Material.MANGROVE_STAIRS, false);
        world.getBlockAt(x + 5, y + 1, z + 2).setType(Material.MANGROVE_STAIRS, false);
        Block chest = world.getBlockAt(x + random.nextInt(-2, 3), y + 2, z);
        chest.setType(Material.CHEST, false);
        fillChest(chest, List.of(items.potatoEye(), items.potatoPeeler(), items.potatoOil(false), new ItemStack(Material.POISONOUS_POTATO, 8)));
        registerSite("potato_shipwreck", world, x, y + 1, z, chunkX, chunkZ);
    }

    private void buildPotatoWitchHut(World world, int x, int y, int z, int chunkX, int chunkZ) {
        fill(world, x - 4, y, z - 4, x + 4, y, z + 4, Material.MANGROVE_PLANKS);
        fill(world, x - 3, y + 1, z - 3, x + 3, y + 3, z + 3, Material.AIR);
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            if (Math.abs(dx) == 3 || Math.abs(dz) == 3) {
                fill(world, x + dx, y + 1, z + dz, x + dx, y + 3, z + dz, Material.MANGROVE_PLANKS);
            }
        }
        fill(world, x - 4, y + 4, z - 4, x + 4, y + 4, z + 4, Material.MANGROVE_SLAB);
        world.getBlockAt(x, y + 1, z).setType(Material.BREWING_STAND, false);
        Block chest = world.getBlockAt(x + 1, y + 1, z + 1);
        chest.setType(Material.CHEST, false);
        fillChest(chest, List.of(items.potatoOil(true), items.potatoFruit(), new ItemStack(Material.POISONOUS_POTATO, 12)));
        org.bukkit.entity.Witch witch = world.spawn(new Location(world, x + 0.5, y + 1, z + 0.5), org.bukkit.entity.Witch.class);
        witch.setCustomName("Potato Witch");
        witch.setCustomNameVisible(false);
        registerSite("potato_witch_hut", world, x, y + 1, z, chunkX, chunkZ);
    }

    private void buildPotatoTreasure(World world, int x, int y, int z, Random random, int chunkX, int chunkZ) {
        fill(world, x - 2, y - 1, z - 2, x + 2, y, z + 2, Material.GRAVEL);
        world.getBlockAt(x, y - 1, z).setType(Material.CHEST, false);
        Block chest = world.getBlockAt(x, y - 1, z);
        fillChest(chest, List.of(items.potatoEye(), items.potatoFruit(), items.potatoOil(false),
                new ItemStack(Material.POISONOUS_POTATO, 12 + random.nextInt(13))));
        world.getBlockAt(x, y + 1, z).setType(Material.GRAVEL, false);
        registerSite("potato_treasure", world, x, y - 1, z, chunkX, chunkZ);
    }

    private void buildPotatoGeode(World world, int x, int y, int z, Random random, int chunkX, int chunkZ) {
        for (int dx = -4; dx <= 4; dx++) for (int dy = -3; dy <= 3; dy++) for (int dz = -4; dz <= 4; dz++) {
            double d = (dx * dx) / 16.0 + (dy * dy) / 9.0 + (dz * dz) / 16.0;
            if (d > 1.15) continue;
            Material block = d > 0.83 ? Material.TUFF : d > 0.62 ? Material.CALCITE : Material.AMETHYST_BLOCK;
            world.getBlockAt(x + dx, y + dy, z + dz).setType(block, false);
        }
        for (int i = 0; i < 9; i++) {
            int dx = random.nextInt(-2, 3), dy = random.nextInt(-1, 2), dz = random.nextInt(-2, 3);
            world.getBlockAt(x + dx, y + dy, z + dz).setType(Material.AMETHYST_CLUSTER, false);
        }
        registerSite("potato_geode", world, x, y, z, chunkX, chunkZ);
    }

    private void registerSite(String kind, World world, int x, int y, int z, int chunkX, int chunkZ) {
        String id = kind + "_" + chunkX + "_" + chunkZ;
        PotatoSite site = new PotatoSite(id, kind, world.getUID().toString(), x, y, z,
                STATE_READY, null);
        sites.putIfAbsent(id, site);
        save();
    }

    private void openPortal(Block pedestal, Player player) {
        World world = pedestal.getWorld();
        if (portalIsActive(pedestal)) {
            player.sendMessage(Component.text("This Potato Portal is already active."));
            return;
        }
        buildPortalFrame(pedestal);
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType() == Material.POISONOUS_POTATO && player.getGameMode() != org.bukkit.GameMode.CREATIVE) {
            if (hand.getAmount() <= 1) player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
            else hand.setAmount(hand.getAmount() - 1);
        }
        save();
        world.spawnParticle(Particle.PORTAL, pedestal.getLocation().add(0.5, 2.5, 0.5), 80, 0.5, 1.0, 0.5, 0.1);
        world.playSound(pedestal.getLocation(), org.bukkit.Sound.BLOCK_PORTAL_TRIGGER, 1.0f, 0.7f);
        player.sendMessage(Component.text("The Poisonous Potato portal opens. Step into it to travel."));
    }

    /** A permanent return portal is built on the origin island after the first successful entry. */
    private void ensurePotatoReturnPortal(World potato) {
        String id = "potato_return_portal_spawn";
        PotatoSite existing = sites.get(id);
        int x = PotatoNoise.spawnX(potato.getSeed()) + 8;
        int z = PotatoNoise.spawnZ(potato.getSeed()) + 4;
        int surface = PotatoNoise.surfaceHeight(potato.getSeed(), x, z);
        if (surface == Integer.MIN_VALUE) {
            x = PotatoNoise.spawnX(potato.getSeed()) + 6;
            z = PotatoNoise.spawnZ(potato.getSeed());
            surface = PotatoNoise.surfaceHeight(potato.getSeed(), x, z);
        }
        if (surface == Integer.MIN_VALUE) return;
        int y = Math.min(potato.getMaxHeight() - 8, surface);
        if (existing == null) {
            fill(potato, x - 2, y, z - 2, x + 2, y, z + 2, Material.TUFF);
            Block pedestal = potato.getBlockAt(x, y + 1, z);
            pedestal.setType(Material.LODESTONE, false);
            sites.put(id, new PotatoSite(id, "potato_return_portal", potato.getUID().toString(),
                    x, y + 1, z, STATE_READY, null));
            existing = sites.get(id);
            save();
        }
        Block pedestal = potato.getBlockAt(existing.x, existing.y, existing.z);
        if (!items.isItemsAdderBlock(pedestal) && pedestal.getType() != Material.LODESTONE) {
            pedestal.setType(Material.LODESTONE, false);
        }
        if (!items.isItemsAdderBlock(pedestal)
                && items.placeItemsAdderBlock("potato_pedestal", pedestal)) {
            placedTypes.put(blockKey(pedestal), "ia:potato_pedestal");
            save();
        }
        buildPortalFrame(pedestal);
    }

    private boolean portalIsActive(Block pedestal) {
        World world = pedestal.getWorld();
        for (int dx = 0; dx < 2; dx++) {
            for (int dy = 2; dy <= 4; dy++) {
                Block interior = world.getBlockAt(pedestal.getX() + dx, pedestal.getY() + dy, pedestal.getZ());
                if (!portalBlocks.contains(blockKey(interior)) || interior.getType() != Material.NETHER_PORTAL) return false;
            }
        }
        return true;
    }

    private void buildPortalFrame(Block pedestal) {
        if (portalIsActive(pedestal)) return;
        World world = pedestal.getWorld();
        int x = pedestal.getX();
        int y = pedestal.getY();
        int z = pedestal.getZ();
        for (int dx = -1; dx <= 2; dx++) {
            for (int dy = 1; dy <= 5; dy++) {
                if (dx == -1 || dx == 2 || dy == 1 || dy == 5) {
                    world.getBlockAt(x + dx, y + dy, z).setType(Material.OBSIDIAN, false);
                } else {
                    Block portal = world.getBlockAt(x + dx, y + dy, z);
                    portal.setType(Material.NETHER_PORTAL, false);
                    BlockData data = portal.getBlockData();
                    if (data instanceof Orientable orientable) {
                        orientable.setAxis(Axis.X);
                        portal.setBlockData(orientable, false);
                    }
                    portalBlocks.add(blockKey(portal));
                }
            }
        }
        save();
        world.spawnParticle(Particle.PORTAL, pedestal.getLocation().add(0.5, 2.5, 0.5), 36, 0.5, 0.8, 0.5, 0.04);
    }

    private void tickDimension() {
        World potato = dimensions.get("potato");
        if (potato == null) return;
        for (Player player : potato.getPlayers()) {
            tickColosseumTriggers(player);
            spawnNearbyPotatoMobs(player);
        }
        for (Entity entity : potato.getEntities()) {
            if (!(entity instanceof Slime slime)) continue;
            if (!"mega_spud".equals(slime.getPersistentDataContainer().get(mobKey, PersistentDataType.STRING))) continue;
            updateBossBar(slime, slime.getPersistentDataContainer().getOrDefault(phaseKey, PersistentDataType.INTEGER, 1));
            Player target = potato.getNearbyEntities(slime.getLocation(), 30, 20, 30).stream()
                    .filter(e -> e instanceof Player)
                    .map(e -> (Player) e)
                    .min(java.util.Comparator.comparingDouble(p -> p.getLocation().distanceSquared(slime.getLocation())))
                    .orElse(null);
            if (target != null) slime.setTarget(target);
        }
    }

    private void tickColosseumTriggers(Player player) {
        for (PotatoSite site : sites.values()) {
            if (!site.kind.equals("colosseum") || !site.worldId.equals(player.getWorld().getUID().toString())
                    || site.state.equals(STATE_DEFEATED)) continue;
            Location arena = new Location(player.getWorld(), site.x + 0.5, site.y, site.z + 0.5);
            if (player.getLocation().distanceSquared(arena) > 28 * 28) continue;
            Entity existing = site.bossUuid == null ? null : player.getWorld().getEntity(UUID.fromString(site.bossUuid));
            if (existing instanceof Slime slime && !slime.isDead()) {
                updateBossBar(slime, slime.getPersistentDataContainer().getOrDefault(phaseKey, PersistentDataType.INTEGER, 1));
                continue;
            }
            // If the server restarted between phase changes, recover an ACTIVE site whose boss entity is gone.
            if (site.state.equals(STATE_ACTIVE)) {
                site.state = STATE_READY;
                site.bossUuid = null;
                save();
            }
            spawnMegaSpud(player.getWorld(), site);
        }
    }

    private void spawnMegaSpud(World world, PotatoSite site) {
        // Keep the boss clear of the central lodestone/pedestal; the arena floor is one block below site.y.
        Location location = new Location(world, site.x + 3.5, site.y - 0.8, site.z + 0.5);
        Slime boss = world.spawn(location, Slime.class);
        boss.setSize(5);
        boss.setCustomName("Mega Spud");
        boss.setCustomNameVisible(true);
        boss.setRemoveWhenFarAway(false);
        boss.getPersistentDataContainer().set(mobKey, PersistentDataType.STRING, "mega_spud");
        boss.getPersistentDataContainer().set(siteKey, PersistentDataType.STRING, site.id);
        boss.getPersistentDataContainer().set(phaseKey, PersistentDataType.INTEGER, 10);
        setMaxHealth(boss, 64.0);
        boss.setHealth(64.0);
        items.applyItemsAdderEntityModel("mega_spud", boss);
        site.state = STATE_ACTIVE;
        site.bossUuid = boss.getUniqueId().toString();
        save();
        updateBossBar(boss, 10);
        for (Player viewer : world.getPlayers()) {
            if (viewer.getLocation().distanceSquared(location) <= 64 * 64) {
                viewer.sendMessage(Component.text("The Colosseum trembles... MEGA SPUD has awakened!"));
            }
        }
        world.playSound(location, org.bukkit.Sound.ENTITY_WARDEN_ROAR, 1.4f, 0.65f);
    }

    private void spawnBossWave(Slime boss, int phase) {
        World world = boss.getWorld();
        for (int i = 0; i < 2 + (phase == 2 ? 2 : 0); i++) {
            double angle = Math.PI * 2 * i / 4.0;
            Location at = boss.getLocation().clone().add(Math.cos(angle) * 5.0, 0.2, Math.sin(angle) * 5.0);
            Husk minion = world.spawn(at, Husk.class);
            minion.setCustomName("Poisonous Potato Zombie");
            minion.getPersistentDataContainer().set(mobKey, PersistentDataType.STRING, "poisonous_potato_zombie");
            minion.setTarget(world.getPlayers().stream().min(java.util.Comparator.comparingDouble(p -> p.getLocation().distanceSquared(at))).orElse(null));
            items.applyItemsAdderEntityModel("poisonous_potato_zombie", minion);
        }
        if (phase == 4) {
            Guardian guardian = world.spawn(boss.getLocation().clone().add(0, 1, 0), Guardian.class);
            guardian.setCustomName("Toxifin Slab");
            guardian.getPersistentDataContainer().set(mobKey, PersistentDataType.STRING, "toxifin_slab");
            items.applyItemsAdderEntityModel("toxifin_slab", guardian);
        }
        if (phase == 2) {
            org.bukkit.entity.ElderGuardian guardian = world.spawn(boss.getLocation().clone().add(0, 1, 0), org.bukkit.entity.ElderGuardian.class);
            guardian.setCustomName("Plaguewhale Slab");
            guardian.getPersistentDataContainer().set(mobKey, PersistentDataType.STRING, "plaguewhale_slab");
            items.applyItemsAdderEntityModel("plaguewhale_slab", guardian);
        }
    }

    private void updateBossBar(Slime boss, int phase) {
        BossBar bar = bossBars.computeIfAbsent(boss.getUniqueId(), ignored ->
                Bukkit.createBossBar("Mega Spud — Phase " + phase + "/10", BarColor.GREEN, BarStyle.SEGMENTED_10));
        bar.setTitle("Mega Spud — Phase " + phase + "/10");
        double max = maxHealth(boss);
        bar.setProgress(Math.max(0.0, Math.min(1.0, boss.getHealth() / Math.max(1.0, max))));
        for (Player viewer : boss.getWorld().getPlayers()) {
            if (viewer.getLocation().distanceSquared(boss.getLocation()) <= 48 * 48) bar.addPlayer(viewer);
            else bar.removePlayer(viewer);
        }
    }

    private void spawnNearbyPotatoMobs(Player player) {
        if (!plugin.getConfig().getBoolean("dimensions.potato.mobs.enabled", true)) return;
        int cap = Math.max(2, Math.min(20, plugin.getConfig().getInt("dimensions.potato.mobs.max-nearby", 10)));
        long nearby = player.getWorld().getNearbyEntities(player.getLocation(), 48, 32, 48).stream()
                .filter(entity -> entity.getPersistentDataContainer().has(mobKey, PersistentDataType.STRING)).count();
        if (nearby >= cap || ThreadLocalRandom.current().nextInt(3) != 0) return;
        World world = player.getWorld();
        Random random = new Random(ThreadLocalRandom.current().nextLong());
        for (int attempt = 0; attempt < 8; attempt++) {
            int x = player.getLocation().getBlockX() + random.nextInt(-30, 31);
            int z = player.getLocation().getBlockZ() + random.nextInt(-30, 31);
            if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
            int y = PotatoNoise.surfaceHeight(world.getSeed(), x, z);
            if (y == Integer.MIN_VALUE || y < world.getMinHeight() + 2 || y > world.getMaxHeight() - 4) continue;
            if (!world.getBlockAt(x, y + 1, z).isPassable() || !world.getBlockAt(x, y + 2, z).isPassable()) continue;
            PotatoNoise.Biome biome = PotatoNoise.biome(world.getSeed(), x, z);
            EntityType type;
            String kind;
            if (biome == PotatoNoise.Biome.CORRUPTION || biome == PotatoNoise.Biome.HASH
                    || biome == PotatoNoise.Biome.WASTELAND && random.nextBoolean()) {
                type = random.nextInt(4) == 0 ? EntityType.BAT : EntityType.HUSK;
                kind = type == EntityType.BAT ? "batato" : "poisonous_potato_zombie";
            } else if (biome == PotatoNoise.Biome.WASTELAND && random.nextBoolean()) {
                // Guardian-family slabs are aquatic; create a small, shallow basin before spawning.
                type = random.nextInt(5) == 0 ? EntityType.ELDER_GUARDIAN : EntityType.GUARDIAN;
                kind = type == EntityType.ELDER_GUARDIAN ? "plaguewhale_slab" : "toxifin_slab";
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    world.getBlockAt(x + dx, y + 1, z + dz).setType(Material.WATER, false);
                }
            } else {
                type = switch (random.nextInt(3)) {
                    case 0 -> EntityType.CHICKEN;
                    case 1 -> EntityType.COW;
                    default -> EntityType.SHEEP;
                };
                kind = "potato_farm_animal";
            }
            Entity spawned = world.spawnEntity(new Location(world, x + 0.5, y + 1, z + 0.5), type);
            spawned.getPersistentDataContainer().set(mobKey, PersistentDataType.STRING, kind);
            if (spawned instanceof LivingEntity living && !kind.equals("potato_farm_animal")) {
                living.setCustomName(switch (kind) {
                    case "batato" -> "Batato";
                    case "toxifin_slab" -> "Toxifin Slab";
                    case "plaguewhale_slab" -> "Plaguewhale Slab";
                    default -> "Poisonous Potato Zombie";
                });
                living.setCustomNameVisible(false);
                items.applyItemsAdderEntityModel(kind, living);
            }
            if (spawned instanceof Mob mob && mob instanceof Husk husk) {
                setAttribute(husk, Attribute.MAX_HEALTH, 32.0);
                husk.setHealth(32.0);
                setAttribute(husk, Attribute.ATTACK_DAMAGE, 5.0);
            }
            return;
        }
    }

    private void fillChest(Block block, List<ItemStack> loot) {
        if (!(block.getState() instanceof Chest chest)) return;
        for (ItemStack item : loot) chest.getBlockInventory().addItem(item);
        chest.update(true, false);
    }

    private void fill(World world, int x1, int y1, int z1, int x2, int y2, int z2, Material material) {
        int minX = Math.min(x1, x2), maxX = Math.max(x1, x2);
        int minY = Math.min(y1, y2), maxY = Math.max(y1, y2);
        int minZ = Math.min(z1, z2), maxZ = Math.max(z1, z2);
        for (int x = minX; x <= maxX; x++) for (int y = minY; y <= maxY; y++) for (int z = minZ; z <= maxZ; z++) {
            if (y < world.getMinHeight() || y >= world.getMaxHeight()) continue;
            world.getBlockAt(x, y, z).setType(material, false);
        }
    }

    private void giveOrDrop(Player player, Location location, ItemStack item) {
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(item);
        overflow.values().forEach(stack -> location.getWorld().dropItemNaturally(location.clone().add(0.5, 0.5, 0.5), stack));
    }

    private void consumeMainHand(Player player, int amount) {
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getAmount() <= amount) player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
        else hand.setAmount(hand.getAmount() - amount);
    }

    private void damagePeeler(ItemStack tool) {
        if (tool == null || !tool.hasItemMeta() || !(tool.getItemMeta() instanceof Damageable damageable)) return;
        int next = damageable.getDamage() + 1;
        int max = tool.getType().getMaxDurability();
        if (max > 0 && next >= max) {
            tool.setAmount(0);
            return;
        }
        damageable.setDamage(next);
        tool.setItemMeta(damageable);
    }

    private boolean isPotatoWorld(World world) {
        World potato = dimensions.get("potato");
        return potato != null && world != null && potato.getUID().equals(world.getUID());
    }

    private String blockKey(Block block) { return locationKey(block.getWorld(), block.getX(), block.getY(), block.getZ()); }
    private String locationKey(World world, int x, int y, int z) { return world.getUID() + ":" + x + ":" + y + ":" + z; }

    private void load() {
        if (!file.isFile()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        for (String key : yaml.getStringList("portals")) portalBlocks.add(key);
        ConfigurationSection placed = yaml.getConfigurationSection("placed");
        if (placed != null) for (String key : placed.getKeys(false)) {
            String storedType = placed.getString(key);
            String type = storedType != null && storedType.startsWith("ia:") ? storedType.substring(3) : storedType;
            if (CustomItems.isCustomPotatoPlaceableType(type)) placedTypes.put(key, storedType);
        }
        ConfigurationSection storedSites = yaml.getConfigurationSection("sites");
        if (storedSites != null) for (String id : storedSites.getKeys(false)) {
            String path = "sites." + id;
            PotatoSite site = new PotatoSite(id, yaml.getString(path + ".kind", "ruined_portatol"),
                    yaml.getString(path + ".world", ""), yaml.getInt(path + ".x"), yaml.getInt(path + ".y"),
                    yaml.getInt(path + ".z"), yaml.getString(path + ".state", STATE_READY),
                    yaml.getString(path + ".boss", null));
            sites.put(id, site);
        }
    }

    private void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("format", 1);
        yaml.set("portals", new ArrayList<>(portalBlocks));
        for (Map.Entry<String, String> entry : placedTypes.entrySet()) yaml.set("placed." + entry.getKey(), entry.getValue());
        for (PotatoSite site : sites.values()) {
            String path = "sites." + site.id;
            yaml.set(path + ".kind", site.kind);
            yaml.set(path + ".world", site.worldId);
            yaml.set(path + ".x", site.x);
            yaml.set(path + ".y", site.y);
            yaml.set(path + ".z", site.z);
            yaml.set(path + ".state", site.state);
            yaml.set(path + ".boss", site.bossUuid);
        }
        try {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) throw new IOException("Could not create plugin data folder");
            yaml.save(file);
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not save Potato dimension data: " + exception.getMessage());
        }
    }

    private static void setMaxHealth(LivingEntity entity, double value) {
        setAttribute(entity, Attribute.MAX_HEALTH, value);
    }
    private static double maxHealth(LivingEntity entity) {
        var attribute = entity.getAttribute(Attribute.MAX_HEALTH);
        return attribute == null ? Math.max(1.0, entity.getHealth()) : attribute.getValue();
    }
    private static void setAttribute(LivingEntity entity, Attribute attribute, double value) {
        var instance = entity.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }
    private static String pretty(String value) {
        String[] words = value.toLowerCase(Locale.ROOT).split("_");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (result.length() > 0) result.append(' ');
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return result.toString();
    }

    private record ChunkRef(UUID worldId, int x, int z) { }

    private static final class PotatoSite {
        private final String id;
        private final String kind;
        private final String worldId;
        private final int x, y, z;
        private String state;
        private String bossUuid;
        private PotatoSite(String id, String kind, String worldId, int x, int y, int z, String state, String bossUuid) {
            this.id = id; this.kind = kind; this.worldId = worldId;
            this.x = x; this.y = y; this.z = z; this.state = state; this.bossUuid = bossUuid;
        }
    }
}
