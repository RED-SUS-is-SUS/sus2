package dev.potatodimensions.item;

import dev.potatodimensions.boss.LukesMomBossService;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.IdentityHashMap;
import java.util.Map;

/** Applies custom-food effects only after other plugins have had their chance to cancel consumption. */
public final class FoodListener implements Listener {
    private final JavaPlugin plugin;
    private final CustomItems items;
    private final LukesMomBossService bossService;
    private final Map<PlayerItemConsumeEvent, String> burgerReservations = new IdentityHashMap<>();

    public FoodListener(JavaPlugin plugin, CustomItems items, LukesMomBossService bossService) {
        this.plugin = plugin;
        this.items = items;
        this.bossService = bossService;
    }

    /** Reserve a one-time restaurant encounter before vanilla consumes the burger. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void validateBurger(PlayerItemConsumeEvent event) {
        if (!items.is(event.getItem(), "mcdonalds_burger")) return;
        String siteId = items.restaurantId(event.getItem());
        if (siteId == null || !bossService.reserveStart(event.getPlayer(), siteId)) {
            event.setCancelled(true);
            return;
        }
        burgerReservations.put(event, siteId);
    }

    /**
     * MONITOR sees the final cancellation state. The boss starts one tick later so another plugin
     * cannot cancel eating after the boss has already spawned and thereby duplicate the encounter.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void afterConsume(PlayerItemConsumeEvent event) {
        String reservedSite = burgerReservations.remove(event);
        if (event.isCancelled()) {
            bossService.cancelReservation(reservedSite);
            return;
        }

        String type = items.typeOf(event.getItem());
        if (type == null) {
            bossService.cancelReservation(reservedSite);
            return;
        }
        if (reservedSite != null && !type.equals("mcdonalds_burger")) {
            // Another plugin changed the consumed stack after our HIGH-priority validation.
            bossService.cancelReservation(reservedSite);
        }
        if (type.equals("mcdonalds_burger") && reservedSite == null) return;
        Player player = event.getPlayer();
        switch (type) {
            case "mcdonalds_burger" -> plugin.getServer().getScheduler().runTask(plugin, () -> {
                // A disconnect between consumption and this one-tick commit must not silently
                // consume the site's only burger. The encounter still starts while the world is
                // available; if spawning fails, return the burger to the player or restaurant.
                if (!bossService.startReserved(player, reservedSite)) {
                    if (player.isOnline()) refund(player, items.burger(reservedSite));
                    else bossService.returnBurgerToSite(reservedSite);
                }
            });
            case "potato_fries" -> plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) return;
                player.addPotionEffect(new PotionEffect(PotionEffectType.SATURATION, 20, 0, true, false, true));
                player.sendMessage(Component.text("The fries hit the spot."));
            });
            case "sift_shake" -> plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) return;
                player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 45, 0, true, true, true));
                player.sendMessage(Component.text("A cool echo runs through you."));
            });
            case "lukes_moms_leftovers" -> plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 20 * 8, 1, true, true, true));
            });
            case "hash_browns" -> plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) player.addPotionEffect(new PotionEffect(PotionEffectType.SATURATION, 20 * 2, 0, true, false, true));
            });
            case "potato_fruit" -> plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) return;
                player.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 20 * 2, 0, true, true, true));
                player.sendMessage(Component.text("The glowing potato fruit was filling, but not entirely safe."));
            });
            case "poisonous_mashed_potato" -> plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) return;
                player.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 20 * 8, 0, true, true, true));
                player.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 20 * 5, 0, true, true, true));
                player.sendMessage(Component.text("The poisonous mash fills you up, but leaves you feeling unwell."));
            });
            default -> { }
        }
    }

    private void refund(Player player, ItemStack burger) {
        if (!player.isOnline()) return;
        var overflow = player.getInventory().addItem(burger);
        overflow.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
        player.sendMessage(Component.text("Your burger was returned because the boss could not be created."));
    }
}
