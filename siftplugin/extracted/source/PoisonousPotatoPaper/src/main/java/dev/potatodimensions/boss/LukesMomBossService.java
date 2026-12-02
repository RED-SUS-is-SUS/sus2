package dev.potatodimensions.boss;

import dev.potatodimensions.item.CustomItems;
import dev.potatodimensions.structure.RestaurantSite;
import dev.potatodimensions.structure.SiteRegistry;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Ravager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

/** Site-bound burger encounter. The Ravager is a vanilla-entity stand-in, not a new entity type. */
public final class LukesMomBossService implements Listener {
    private final JavaPlugin plugin;
    private final SiteRegistry sites;
    private final CustomItems items;
    private final NamespacedKey bossSiteKey;
    private final Map<UUID, BossBar> bars = new HashMap<>();
    private final Map<UUID, BukkitTask> barTasks = new HashMap<>();
    private final Set<String> pendingSites = new HashSet<>();

    public LukesMomBossService(JavaPlugin plugin, SiteRegistry sites, CustomItems items) {
        this.plugin = plugin;
        this.sites = sites;
        this.items = items;
        this.bossSiteKey = new NamespacedKey(plugin, "lukes_mom_site");
    }

    /**
     * Reserves a restaurant during the HIGH-priority consume event. The actual boss is spawned
     * only after MONITOR confirms that no other plugin cancelled the consumption event.
     */
    public boolean reserveStart(Player player, String siteId) {
        RestaurantSite site = sites.get(siteId);
        if (site == null || site.state() != RestaurantSite.State.READY) {
            tell(player, "That restaurant's encounter has already been used or is unavailable.");
            return false;
        }
        if (pendingSites.contains(siteId)) {
            tell(player, "Someone is already activating this restaurant's burger.");
            return false;
        }
        World restaurantWorld = Bukkit.getWorld(site.worldId());
        if (restaurantWorld == null) {
            tell(player, "The restaurant world is currently unavailable. Your burger was not consumed.");
            return false;
        }
        // The burger is a site-bound encounter key. It can only be activated inside the
        // restaurant, preventing copied burgers from summoning a boss from another location.
        if (!player.getWorld().getUID().equals(site.worldId())) {
            tell(player, "You need to eat this burger inside its McDonald's restaurant.");
            return false;
        }
        double centerX = site.anchorX() + 16.0;
        double centerY = site.baseY() + 6.0;
        double centerZ = site.anchorZ() + 19.0;
        Location playerLocation = player.getLocation();
        double dx = playerLocation.getX() - centerX;
        double dy = playerLocation.getY() - centerY;
        double dz = playerLocation.getZ() - centerZ;
        if (dx * dx + dz * dz > 26.0 * 26.0 || Math.abs(dy) > 16.0) {
            tell(player, "You need to eat this burger inside its McDonald's restaurant.");
            return false;
        }
        // Persist the consume transaction before vanilla removes the burger. If the process stops
        // between HIGH-priority validation and the MONITOR/next-tick commit, startup recovery will
        // either find the tagged boss or return a replacement burger to this restaurant.
        pendingSites.add(siteId);
        site.setState(RestaurantSite.State.BOSS_PENDING);
        site.setBurgerConsumed(false);
        site.setBossUuid(null);
        sites.save();
        return true;
    }

    public void cancelReservation(String siteId) {
        if (siteId == null) return;
        pendingSites.remove(siteId);
        RestaurantSite site = sites.get(siteId);
        if (site != null && site.state() == RestaurantSite.State.BOSS_PENDING && site.bossUuid() == null) {
            site.setState(RestaurantSite.State.READY);
            site.setBurgerConsumed(false);
            sites.save();
        }
    }

    /** Commits a previously reserved burger after the consume event completes successfully. */
    public boolean startReserved(Player player, String siteId) {
        if (siteId == null || !pendingSites.remove(siteId)) return false;
        RestaurantSite site = sites.get(siteId);
        if (site == null || site.state() != RestaurantSite.State.BOSS_PENDING) {
            tell(player, "The restaurant encounter could not be started.");
            return false;
        }

        // This method is scheduled one tick after MONITOR, so vanilla has completed consuming
        // the item. Persist that fact before entity creation; recovery can now decide whether a
        // replacement burger is owed without duplicating a burger from an uncommitted event.
        site.setBurgerConsumed(true);
        sites.save();
        World world = Bukkit.getWorld(site.worldId());
        if (world == null) {
            site.setState(RestaurantSite.State.READY);
            site.setBurgerConsumed(false);
            site.setBossUuid(null);
            sites.save();
            tell(player, "The restaurant world is unavailable. Your burger will be returned.");
            return false;
        }

        // The BOSS_PENDING marker was committed before the consume event. If the server stops
        // between entity creation and the final registry save, recoverPendingEncounters() finds
        // the entity by its PDC site tag instead of allowing a second boss to be summoned.

        Location spawn = findBossSpawn(site);
        final double maxHealth = Math.max(40.0, plugin.getConfig().getDouble("boss.lukes-mom.max-health", 250.0));
        final double attackDamage = Math.max(1.0, plugin.getConfig().getDouble("boss.lukes-mom.attack-damage", 18.0));
        final double followRange = Math.max(16.0, plugin.getConfig().getDouble("boss.lukes-mom.follow-range", 48.0));
        Ravager boss;
        try {
            boss = world.spawn(spawn, Ravager.class, CreatureSpawnEvent.SpawnReason.CUSTOM, false, spawned -> {
                var maxHealthAttribute = spawned.getAttribute(Attribute.MAX_HEALTH);
                if (maxHealthAttribute != null) maxHealthAttribute.setBaseValue(maxHealth);
                var attack = spawned.getAttribute(Attribute.ATTACK_DAMAGE);
                if (attack != null) attack.setBaseValue(attackDamage);
                var follow = spawned.getAttribute(Attribute.FOLLOW_RANGE);
                if (follow != null) follow.setBaseValue(followRange);
                spawned.setHealth(maxHealth);
                spawned.customName(Component.text("Luke's Mom"));
                spawned.setCustomNameVisible(true);
                spawned.setPersistent(true);
                spawned.setRemoveWhenFarAway(false);
                spawned.setGlowing(true);
                spawned.getPersistentDataContainer().set(bossSiteKey, PersistentDataType.STRING, siteId);
            });
        } catch (RuntimeException ex) {
            site.setState(RestaurantSite.State.READY);
            site.setBurgerConsumed(false);
            site.setBossUuid(null);
            sites.save();
            plugin.getLogger().log(Level.WARNING, "Could not spawn Luke's Mom for " + siteId, ex);
            tell(player, "The encounter could not start. Your burger will be returned.");
            return false;
        }

        // If its ItemsAdder model exists, replace only the visual model; the boss AI remains a Ravager.
        items.applyItemsAdderEntityModel("lukes_mom", boss);

        site.setBossUuid(boss.getUniqueId());
        site.setState(RestaurantSite.State.BOSS_ACTIVE);
        sites.save();
        showBossBar(boss);
        tell(player, "You take a bite. A tremendous rumble echoes through the restaurant... Luke's Mom has arrived!");
        world.playSound(spawn, org.bukkit.Sound.ENTITY_RAVAGER_ROAR, 2.0f, 0.65f);
        return true;
    }

    /**
     * Completes a boss-spawn transaction interrupted by a server stop. The boss PDC tag is set
     * inside the entity spawn consumer, so a spawned entity can be recovered even if its UUID
     * was not yet written to the site registry. The small chunk rectangle covers every location
     * the deterministic spawn search can choose.
     */
    public void recoverPendingEncounters() {
        for (RestaurantSite site : sites.all()) {
            if (site.state() != RestaurantSite.State.BOSS_PENDING) continue;
            World world = Bukkit.getWorld(site.worldId());
            if (world == null) {
                plugin.getLogger().warning("Luke's Mom recovery for " + site.id()
                        + " is waiting because world " + site.worldName() + " is not loaded.");
                continue;
            }
            int centerX = site.anchorX() + 16;
            int centerZ = site.anchorZ() + 21;
            int minChunkX = (centerX - 8) >> 4;
            int maxChunkX = (centerX + 8) >> 4;
            int minChunkZ = (centerZ - 8) >> 4;
            int maxChunkZ = (centerZ + 8) >> 4;
            List<CompletableFuture<org.bukkit.Chunk>> futures = new ArrayList<>();
            for (int x = minChunkX; x <= maxChunkX; x++) {
                for (int z = minChunkZ; z <= maxChunkZ; z++) futures.add(world.getChunkAtAsync(x, z, true));
            }
            CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).whenComplete((ignored, error) -> {
                try {
                    Bukkit.getScheduler().runTask(plugin, () -> {
                        if (!plugin.isEnabled() || site.state() != RestaurantSite.State.BOSS_PENDING) return;
                        if (error != null) {
                            plugin.getLogger().log(Level.WARNING, "Luke's Mom recovery could not load the restaurant chunks for " + site.id(), error);
                            return; // Leave BOSS_PENDING persisted; the next startup retries safely.
                        }
                        List<org.bukkit.Chunk> chunks = new ArrayList<>();
                        try {
                            for (CompletableFuture<org.bukkit.Chunk> future : futures) {
                                org.bukkit.Chunk chunk = future.join();
                                chunk.addPluginChunkTicket(plugin);
                                chunks.add(chunk);
                            }
                            Ravager found = null;
                            for (org.bukkit.Chunk chunk : chunks) {
                                for (Entity entity : chunk.getEntities()) {
                                    String taggedSite = entity.getPersistentDataContainer().get(bossSiteKey, PersistentDataType.STRING);
                                    if (site.id().equals(taggedSite) && entity instanceof Ravager ravager) {
                                        found = ravager;
                                        break;
                                    }
                                }
                                if (found != null) break;
                            }
                            if (found != null) {
                                site.setBossUuid(found.getUniqueId());
                                site.setBurgerConsumed(true);
                                site.setState(RestaurantSite.State.BOSS_ACTIVE);
                                sites.save();
                                showBossBar(found);
                                plugin.getLogger().info("Recovered the active Luke's Mom encounter for " + site.id() + ".");
                            } else {
                                boolean refundBurger = site.burgerConsumed();
                                site.setBossUuid(null);
                                site.setState(RestaurantSite.State.READY);
                                site.setBurgerConsumed(false);
                                sites.save();
                                if (refundBurger) {
                                    returnBurgerToSite(site.id());
                                    plugin.getLogger().warning("No boss entity was found for pending site " + site.id()
                                            + "; restored the consumed burger to the restaurant.");
                                } else {
                                    plugin.getLogger().info("Rolled back an uncommitted burger reservation for "
                                            + site.id() + "; the original item was not refunded to avoid duplication.");
                                }
                            }
                        } catch (RuntimeException ex) {
                            plugin.getLogger().log(Level.WARNING, "Could not finish Luke's Mom recovery for " + site.id(), ex);
                        } finally {
                            for (org.bukkit.Chunk chunk : chunks) chunk.removePluginChunkTicket(plugin);
                        }
                    });
                } catch (RuntimeException pluginStopping) {
                    // Keep BOSS_PENDING in the registry; recovery repeats on the next enable.
                }
            });
        }
    }

    /** Returns a consumed burger to the restaurant if its eater disconnects during a failed commit. */
    public void returnBurgerToSite(String siteId) {
        RestaurantSite site = sites.get(siteId);
        if (site == null) return;
        World world = Bukkit.getWorld(site.worldId());
        if (world == null) {
            plugin.getLogger().warning("Could not return burger for " + siteId + ": restaurant world is not loaded.");
            return;
        }
        Location drop = new Location(world, site.anchorX() + 16.5, site.baseY() + 1.0, site.anchorZ() + 21.5);
        world.dropItemNaturally(drop, items.burger(siteId));
        plugin.getLogger().info("Returned the unused burger for " + siteId + " to its restaurant after a failed encounter start.");
    }

    private void tell(Player player, String message) {
        if (player != null && player.isOnline()) player.sendMessage(Component.text(message));
    }

    private Location findBossSpawn(RestaurantSite site) {
        var world = Bukkit.getWorld(site.worldId());
        int cx = site.anchorX() + 16;
        int cz = site.anchorZ() + 21;
        // Prefer an unobstructed spot inside the restaurant, but retain a deterministic fallback.
        for (int radius = 0; radius <= 5; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    int x = cx + dx;
                    int z = cz + dz;
                    int y = site.baseY() + 1;
                    if (world.getBlockAt(x, y, z).isPassable()
                            && world.getBlockAt(x, y + 1, z).isPassable()
                            && world.getBlockAt(x, y + 2, z).isPassable()
                            && !world.getBlockAt(x, y - 1, z).isPassable()) {
                        return new Location(world, x + 0.5, y, z + 0.5);
                    }
                }
            }
        }
        return new Location(world, cx + 0.5, site.baseY() + 1.0, cz + 0.5);
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        String siteId = event.getEntity().getPersistentDataContainer().get(bossSiteKey, PersistentDataType.STRING);
        if (siteId == null) return;
        event.getDrops().clear();
        event.getDrops().add(items.leftovers());
        event.setDroppedExp(Math.max(event.getDroppedExp(), 80));
        RestaurantSite site = sites.get(siteId);
        if (site != null) {
            site.setState(RestaurantSite.State.DEFEATED);
            site.setBossUuid(event.getEntity().getUniqueId());
            sites.save();
        }
        removeBossBar(event.getEntity().getUniqueId());
        event.getEntity().getWorld().getPlayers().forEach(p -> {
            if (p.getLocation().distanceSquared(event.getEntity().getLocation()) <= 64 * 64) {
                p.sendMessage(Component.text("Luke's Mom has been defeated. The restaurant falls quiet."));
            }
        });
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        for (Entity entity : event.getChunk().getEntities()) {
            if (entity.getPersistentDataContainer().has(bossSiteKey, PersistentDataType.STRING)
                    && entity instanceof Ravager ravager) {
                showBossBar(ravager);
            }
        }
    }

    private void showBossBar(Ravager boss) {
        UUID id = boss.getUniqueId();
        if (bars.containsKey(id)) return;
        BossBar bar = Bukkit.createBossBar("Luke's Mom", BarColor.RED, BarStyle.SEGMENTED_10);
        bars.put(id, bar);
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (boss.isDead() || !boss.isValid()) {
                removeBossBar(id);
                return;
            }
            double max = boss.getAttribute(Attribute.MAX_HEALTH) == null ? 250.0
                    : boss.getAttribute(Attribute.MAX_HEALTH).getValue();
            bar.setProgress(Math.max(0.0, Math.min(1.0, boss.getHealth() / Math.max(1.0, max))));
            double range = plugin.getConfig().getDouble("boss.lukes-mom.boss-bar-view-distance", 64.0);
            double rangeSquared = range * range;
            for (Player player : boss.getWorld().getPlayers()) {
                if (player.getLocation().distanceSquared(boss.getLocation()) <= rangeSquared) {
                    if (!bar.getPlayers().contains(player)) bar.addPlayer(player);
                } else {
                    bar.removePlayer(player);
                }
            }
        }, 1L, 10L);
        barTasks.put(id, task);
    }

    private void removeBossBar(UUID id) {
        BukkitTask task = barTasks.remove(id);
        if (task != null) task.cancel();
        BossBar bar = bars.remove(id);
        if (bar != null) bar.removeAll();
    }

    public void shutdown() {
        pendingSites.clear();
        for (BukkitTask task : barTasks.values()) task.cancel();
        for (BossBar bar : bars.values()) bar.removeAll();
        barTasks.clear();
        bars.clear();
    }
}
