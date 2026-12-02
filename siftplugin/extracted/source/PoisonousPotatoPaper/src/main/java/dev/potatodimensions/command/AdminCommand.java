package dev.potatodimensions.command;

import dev.potatodimensions.PoisonousPotatoPlugin;
import dev.potatodimensions.structure.RestaurantSite;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public final class AdminCommand implements CommandExecutor, TabCompleter {
    private final PoisonousPotatoPlugin plugin;

    public AdminCommand(PoisonousPotatoPlugin plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(Component.text("Usage: /pp <status|sites|scan|give|reload|itemsadder>"));
            return true;
        }
        String sub = args[0].toLowerCase();
        if (sub.equals("status")) {
            sendStatus(sender);
            return true;
        }
        if (!sender.hasPermission("poisonouspotato.admin")) {
            sender.sendMessage(Component.text("You do not have permission to administer PoisonousPotato."));
            return true;
        }
        switch (sub) {
            case "sites" -> listSites(sender);
            case "scan" -> scanLoadedChunks(sender);
            case "reload" -> {
                plugin.reloadPluginConfig();
                sender.sendMessage(Component.text("PoisonousPotato configuration reloaded. World names, seeds, and borders require a server restart."));
            }
            case "itemsadder", "ia" -> {
                sender.sendMessage(Component.text("ItemsAdder integration: " + plugin.itemsAdder().status()));
                sender.sendMessage(Component.text("Namespace: " + plugin.itemsAdder().namespace()));
                String[] itemIds = {"potato_eye", "potato_peeler", "rift_disc", "wellspring_disc",
                        "sift_compass", "mcdonalds_burger", "mega_spud_heart"};
                String[] blockIds = {"potato_pedestal", "potato_battery", "potato_frying_table",
                        "potato_refinery", "potato_poison_path", "sift_block_soulshale",
                        "sift_block_siftslate", "overgrown_willow_log"};
                String[] entityIds = {"mega_spud", "lukes_mom", "monarch", "blub", "nuzzle",
                        "sifter_pollinator", "echo_golem"};
                sender.sendMessage(Component.text("Registered sample items: "
                        + registeredItems(itemIds) + "/" + itemIds.length));
                sender.sendMessage(Component.text("Registered sample blocks: "
                        + registeredBlocks(blockIds) + "/" + blockIds.length));
                sender.sendMessage(Component.text("Registered sample entity models: "
                        + registeredEntities(entityIds) + "/" + entityIds.length
                        + " (0 is expected until Blockbench exports and active ItemsAdder entity definitions are supplied; existing-mob conversion still needs live API verification)"));
                sender.sendMessage(Component.text("Install contents/poisonouspotato, run /iareload and /iazip, then check again."));
            }
            case "give" -> give(sender, args);
            default -> sender.sendMessage(Component.text("Usage: /pp <status|sites|scan|give|reload|itemsadder>"));
        }
        return true;
    }

    private int registeredItems(String[] ids) {
        int count = 0;
        for (String id : ids) if (plugin.itemsAdder().hasCustomItem(id)) count++;
        return count;
    }

    private int registeredBlocks(String[] ids) {
        int count = 0;
        for (String id : ids) if (plugin.itemsAdder().hasCustomBlock(id)) count++;
        return count;
    }

    private int registeredEntities(String[] ids) {
        int count = 0;
        for (String id : ids) if (plugin.itemsAdder().hasCustomEntity(id)) count++;
        return count;
    }

    private void sendStatus(CommandSender sender) {
        World overworld = Bukkit.getWorld(plugin.getConfig().getString("mcdonalds.overworld-name", "world"));
        sender.sendMessage(Component.text("PoisonousPotato " + plugin.getDescription().getVersion() + " | Paper 26.1.2 | Java 25 target"));
        sender.sendMessage(Component.text("McDonald's sites: " + plugin.sites().activeCount() + "/3"));
        sender.sendMessage(Component.text("Overworld listener: " + (overworld == null ? "configured world missing" : "active in " + overworld.getName())));
        sender.sendMessage(Component.text("Potato Isles: " + loaded(plugin.dimensions().get("potato"))
                + " | floating-island generator, five regions, Potato Pedestals, structures, mobs and Mega Spud"));
        sender.sendMessage(Component.text("The Sift: " + loaded(plugin.dimensions().get("sift")) + " | Mielon-inspired terrain, tides, Ichor and mobs"));
    }

    private String loaded(World world) {
        return world == null ? "not loaded" : world.getName() + " loaded";
    }

    private void listSites(CommandSender sender) {
        List<RestaurantSite> sites = new ArrayList<>(plugin.sites().all());
        if (sites.isEmpty()) {
            sender.sendMessage(Component.text("No McDonald's sites have been found yet. Explore naturally generated Ancient Cities within 5,000 blocks of spawn."));
            return;
        }
        sender.sendMessage(Component.text("McDonald's sites (maximum 3):"));
        for (RestaurantSite site : sites) {
            sender.sendMessage(Component.text(site.id() + " | " + site.statusLabel() + " | "
                    + site.anchorX() + ", " + site.baseY() + ", " + site.anchorZ()
                    + " | origin chunk " + site.originChunkX() + "," + site.originChunkZ()));
        }
    }

    private void scanLoadedChunks(CommandSender sender) {
        World world = Bukkit.getWorld(plugin.getConfig().getString("mcdonalds.overworld-name", "world"));
        if (world == null) {
            sender.sendMessage(Component.text("Configured Overworld is not loaded."));
            return;
        }
        if (plugin.restaurants() == null) {
            sender.sendMessage(Component.text("The McDonald's structure resource failed to load; placement is disabled."));
            return;
        }
        int scanned = 0;
        for (org.bukkit.Chunk chunk : world.getLoadedChunks()) {
            plugin.restaurants().scanChunk(chunk);
            scanned++;
        }
        plugin.potato().scanLoadedOverworldChunks();
        sender.sendMessage(Component.text("Scanned " + scanned + " loaded Overworld chunks for Ancient Cities and Potato Pedestal candidates. This does not force-load or generate terrain."));
    }

    private void give(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can receive items."));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /pp give <fries|shake|leftovers|shard|fossil|core|compass|charoite|siftite|potatoeye|potatopeeler|potatooil|poisonoil|potatofruit|hashbrowns|poisonousmash|megaspudheart|potatoblocks|sift items...|burger <site-id>>"));
            return;
        }
        switch (args[1].toLowerCase()) {
            case "fries" -> giveItem(player, plugin.items().fries(4));
            case "shake" -> giveItem(player, plugin.items().siftShake());
            case "leftovers" -> giveItem(player, plugin.items().leftovers());
            case "shard" -> giveItem(player, plugin.items().siftShard(8));
            case "fossil" -> giveItem(player, plugin.items().fossilFragment(8));
            case "core" -> giveItem(player, plugin.items().siftCore());
            case "compass" -> giveItem(player, plugin.items().siftCompass());
            case "potatoeye" -> giveItem(player, plugin.items().potatoEye());
            case "potatopeeler" -> giveItem(player, plugin.items().potatoPeeler());
            case "potatooil" -> giveItem(player, plugin.items().potatoOil(false));
            case "poisonoil" -> giveItem(player, plugin.items().potatoOil(true));
            case "potatofruit" -> giveItem(player, plugin.items().potatoFruit());
            case "hashbrowns" -> giveItem(player, plugin.items().hashBrowns(8));
            case "poisonousmash", "mashedpotato" -> giveItem(player, plugin.items().poisonousMashedPotato());
            case "megaspudheart" -> giveItem(player, plugin.items().megaSpudHeart());
            case "potatoblocks" -> {
                for (String type : dev.potatodimensions.item.CustomItems.potatoBlockTypes().keySet()) {
                    giveItem(player, plugin.items().potatoPlaceable(type, 8));
                }
            }
            case "charoite" -> giveItem(player, plugin.items().charoite(16));
            case "siftite" -> giveItem(player, plugin.items().siftiteIngot(4));
            case "siftite_template" -> giveItem(player, plugin.items().siftiteTemplate());
            case "monarch_template" -> giveItem(player, plugin.items().monarchTemplate());
            case "membrane" -> giveItem(player, plugin.items().monarchMembrane());
            case "ichor_bucket" -> giveItem(player, plugin.items().ichorBucket());
            case "soulblock" -> giveItem(player, plugin.items().soulBlock(8));
            case "echo" -> giveItem(player, plugin.items().echoShard());
            case "berries" -> giveItem(player, plugin.items().blubbyBerries(16));
            case "siftercap" -> giveItem(player, plugin.items().sifterCap());
            case "scroll1" -> giveItem(player, plugin.items().soulAbsorptionScroll(1));
            case "scroll2" -> giveItem(player, plugin.items().soulAbsorptionScroll(2));
            case "sculkflower" -> giveItem(player, plugin.items().sculkFlower());
            case "ichorsnowball" -> giveItem(player, plugin.items().ichorSnowball());
            case "rift_disc" -> giveItem(player, plugin.items().riftDisc());
            case "charoite_block" -> giveItem(player, plugin.items().customSiftPlaceable("sift_storage_charoite", 1));
            case "siftite_block" -> giveItem(player, plugin.items().customSiftPlaceable("sift_storage_siftite", 1));
            case "ichorsnow" -> giveItem(player, plugin.items().customSiftPlaceable("sift_block_ichor_snow", 16));
            case "soulshale" -> {
                for (String type : dev.potatodimensions.item.CustomItems.soulshaleBlockTypes().keySet()) {
                    giveItem(player, plugin.items().customSiftPlaceable(type, 16));
                }
            }
            case "flora" -> {
                for (String type : dev.potatodimensions.item.CustomItems.siftPlantTypes().keySet()) {
                    giveItem(player, plugin.items().customSiftPlaceable(type, 8));
                }
            }
            case "siftblocks" -> {
                for (String type : dev.potatodimensions.item.CustomItems.siftSpecialBlockTypes().keySet()) {
                    giveItem(player, plugin.items().customSiftPlaceable(type, 16));
                }
            }
            case "overgrownwillow", "ashwillow" -> {
                for (String type : dev.potatodimensions.item.CustomItems.overgrownWillowBlockTypes().keySet()) {
                    giveItem(player, plugin.items().customSiftPlaceable(type, 8));
                }
                for (String type : dev.potatodimensions.item.CustomItems.overgrownWillowItemTypes().keySet()) {
                    giveItem(player, plugin.items().customSiftItem(type, 1));
                }
            }
            case "burger" -> {
                if (args.length != 3) {
                    player.sendMessage(Component.text("Usage: /pp give burger <site-id>"));
                    return;
                }
                RestaurantSite site = plugin.sites().get(args[2]);
                if (site == null || site.state() != RestaurantSite.State.READY) {
                    player.sendMessage(Component.text("That site does not exist or its encounter has already been used."));
                    return;
                }
                giveItem(player, plugin.items().burger(site.id()));
            }
            default -> player.sendMessage(Component.text("Unknown item. Use /pp give to view the available item names."));
        }
    }

    private void giveItem(Player player, org.bukkit.inventory.ItemStack item) {
        var leftovers = player.getInventory().addItem(item);
        leftovers.values().forEach(stack -> player.getWorld().dropItemNaturally(player.getLocation(), stack));
        player.sendMessage(Component.text("Item given."));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return List.of("status", "sites", "scan", "give", "reload");
        if (args.length == 2 && args[0].equalsIgnoreCase("give")) return List.of("fries", "shake", "leftovers", "shard", "fossil", "core", "compass", "charoite", "siftite", "siftite_template", "monarch_template", "membrane", "ichor_bucket", "soulblock", "echo", "berries", "siftercap", "scroll1", "scroll2", "sculkflower", "ichorsnowball", "rift_disc", "potatoeye", "potatopeeler", "potatooil", "poisonoil", "potatofruit", "hashbrowns", "poisonousmash", "megaspudheart", "potatoblocks", "flora", "soulshale", "siftblocks", "overgrownwillow", "ashwillow", "charoite_block", "siftite_block", "ichorsnow", "burger");
        if (args.length == 3 && args[0].equalsIgnoreCase("give") && args[1].equalsIgnoreCase("burger")) {
            return plugin.sites().all().stream().filter(s -> s.state() == RestaurantSite.State.READY).map(RestaurantSite::id).toList();
        }
        return List.of();
    }
}
