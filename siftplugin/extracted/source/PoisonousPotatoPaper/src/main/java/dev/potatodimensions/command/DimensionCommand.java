package dev.potatodimensions.command;

import dev.potatodimensions.dimension.DimensionWorlds;
import dev.potatodimensions.travel.TravelService;
import dev.potatodimensions.sift.SiftAdventureService;
import dev.potatodimensions.potato.PotatoDimensionService;
import net.kyori.adventure.text.Component;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

public final class DimensionCommand implements CommandExecutor, TabCompleter {
    private final DimensionWorlds worlds;
    private final TravelService travel;
    private final String dimension;
    private final SiftAdventureService sift;
    private final PotatoDimensionService potato;

    public DimensionCommand(DimensionWorlds worlds, TravelService travel, String dimension,
                            SiftAdventureService sift, PotatoDimensionService potato) {
        this.worlds = worlds;
        this.travel = travel;
        this.dimension = dimension;
        this.sift = sift;
        this.potato = potato;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by a player.");
            return true;
        }
        if (!player.hasPermission("poisonouspotato." + dimension + ".use")) {
            player.sendMessage(Component.text("You do not have permission to use this dimension."));
            return true;
        }
        if (args.length < 1 || args.length > 2) {
            player.sendMessage(Component.text(dimension.equals("sift")
                    ? "Usage: /sift <enter|exit|status|progress|map camp|map lair>"
                    : "Usage: /potato <enter|exit|status|locate|progress>"));
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "enter" -> travel.enter(player, dimension);
            case "exit" -> travel.exit(player);
            case "locate" -> {
                if (dimension.equals("potato") && potato != null) potato.locateNearest(player);
                else player.sendMessage(Component.text("Use /potato locate to follow a Potato Eye target."));
            }
            case "progress" -> {
                if (dimension.equals("sift") && sift != null) sift.sendProgress(player);
                else if (dimension.equals("potato") && potato != null) potato.sendProgress(player);
                else player.sendMessage(Component.text("Progress tracking is not available."));
            }
            case "map" -> {
                if (!dimension.equals("sift") || sift == null || args.length != 2) {
                    player.sendMessage(Component.text("Usage: /sift map <camp|lair>"));
                } else {
                    sift.giveExplorerMap(player, args[1].toLowerCase());
                }
            }
            case "status" -> {
                World world = worlds.get(dimension);
                String display = dimension.equals("potato") ? "Poisonous Potato Isles" : "The Sift";
                player.sendMessage(Component.text(display + ": " + (world == null ? "not loaded" : "loaded")
                        + (world == null ? "" : " | seed " + world.getSeed()
                        + " | border " + Math.round(world.getWorldBorder().getSize()))));
                if (dimension.equals("sift") && world != null && player.getWorld().getUID().equals(world.getUID()) && sift != null) {
                    sift.sendStatus(player);
                } else if (dimension.equals("potato") && world != null && player.getWorld().getUID().equals(world.getUID()) && potato != null) {
                    potato.sendStatus(player);
                }
            }
            default -> player.sendMessage(Component.text(dimension.equals("sift")
                    ? "Usage: /sift <enter|exit|status|progress|map camp|map lair>"
                    : "Usage: /potato <enter|exit|status|locate|progress>"));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return dimension.equals("sift")
                ? List.of("enter", "exit", "status", "progress", "map")
                : List.of("enter", "exit", "status", "locate", "progress");
        if (dimension.equals("sift") && args.length == 2 && args[0].equalsIgnoreCase("map")) {
            return List.of("camp", "lair");
        }
        return List.of();
    }
}
