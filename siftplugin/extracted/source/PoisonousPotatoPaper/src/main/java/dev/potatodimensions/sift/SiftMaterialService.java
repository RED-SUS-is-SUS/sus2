package dev.potatodimensions.sift;

import dev.potatodimensions.dimension.DimensionWorlds;
import dev.potatodimensions.item.CustomItems;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Orientable;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Keeps the identity of plugin-defined Sift blocks when they are placed in the world.
 * When ItemsAdder is installed and its content registry is ready, custom blocks are placed
 * and detected through the ItemsAdder API; otherwise the service uses vanilla-backed
 * materials plus persistent location metadata as a safe Paper fallback.
 */
public final class SiftMaterialService implements Listener {
    private final JavaPlugin plugin;
    private final DimensionWorlds dimensions;
    private final CustomItems items;
    private final File file;
    private final Map<String, String> placedTypes = new HashMap<>();

    public SiftMaterialService(JavaPlugin plugin, DimensionWorlds dimensions, CustomItems items) {
        this.plugin = plugin;
        this.dimensions = dimensions;
        this.items = items;
        this.file = new File(plugin.getDataFolder(), "sift-placed-materials.yml");
        load();
    }

    @EventHandler(ignoreCancelled = true)
    public void onCustomMaterialPlace(BlockPlaceEvent event) {
        String locationKey = key(event.getBlockPlaced());
        boolean changed = placedTypes.remove(locationKey) != null;
        String type = items.typeOf(event.getItemInHand());
        if (CustomItems.isCustomSiftPlaceableType(type)) {
            Material expected = CustomItems.materialForCustomType(type);
            boolean itemsAdderBlockItem = items.isItemsAdderItem(type);
            if (itemsAdderBlockItem || expected != null && event.getBlockPlaced().getType() == expected) {
                placedTypes.put(locationKey, itemsAdderBlockItem ? "ia:" + type : type);
                changed = true;
            }
        }
        if (changed) save();
    }

    /**
     * Natural Overgrown Willow logs in The Sift and tagged Overgrown Willow logs placed by players can be
     * stripped with an axe. The block axis is preserved, and the stripped identity survives reloads.
     */
    @EventHandler(ignoreCancelled = true)
    public void onOvergrownWillowStrip(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND) return;
        Block block = event.getClickedBlock();
        if (block == null) return;

        String locationKey = key(block);
        String storedType = placedTypes.get(locationKey);
        String iaType = items.itemsAdderBlockId(block);
        String currentType = iaType != null ? iaType
                : storedType != null && storedType.startsWith("ia:") ? storedType.substring(3) : storedType;

        Material stripped;
        String strippedType;
        boolean iaWillowLog = "overgrown_willow_log".equals(currentType)
                || "overgrown_willow_wood".equals(currentType);
        if (iaWillowLog) {
            stripped = "overgrown_willow_wood".equals(currentType)
                    ? Material.STRIPPED_MANGROVE_WOOD : Material.STRIPPED_MANGROVE_LOG;
            strippedType = "overgrown_willow_wood".equals(currentType)
                    ? "overgrown_willow_stripped_wood" : "overgrown_willow_stripped_log";
        } else if (block.getType() == Material.MANGROVE_LOG) {
            stripped = Material.STRIPPED_MANGROVE_LOG;
            strippedType = "overgrown_willow_stripped_log";
        } else if (block.getType() == Material.MANGROVE_WOOD) {
            stripped = Material.STRIPPED_MANGROVE_WOOD;
            strippedType = "overgrown_willow_stripped_wood";
        } else {
            return;
        }

        boolean taggedOvergrownWillow = iaWillowLog
                || "overgrown_willow_log".equals(storedType)
                || "overgrown_willow_wood".equals(storedType);
        if (!taggedOvergrownWillow && !isSiftWorld(block.getWorld())) return;

        ItemStack tool = event.getPlayer().getInventory().getItemInMainHand();
        if (tool.getType().isAir() || !tool.getType().name().endsWith("_AXE")) return;

        BlockData oldData = block.getBlockData();
        BlockData newData = stripped.createBlockData();
        if (oldData instanceof Orientable oldOrientable && newData instanceof Orientable newOrientable) {
            newOrientable.setAxis(oldOrientable.getAxis());
        }
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setUseItemInHand(Event.Result.DENY);

        if (iaWillowLog) {
            // Unregister the original ItemsAdder block first. If the stripped custom definition
            // is available, put that at the same location; otherwise keep a vanilla wood fallback.
            if (!items.removeItemsAdderBlock(block)) return;
            block.setBlockData(newData, false);
            boolean replaced = items.placeItemsAdderBlock(strippedType, block);
            placedTypes.put(locationKey, replaced ? "ia:" + strippedType : strippedType);
        } else {
            block.setBlockData(newData, false);
            placedTypes.put(locationKey, strippedType);
        }
        save();
        event.getPlayer().sendActionBar(net.kyori.adventure.text.Component.text("Overgrown Willow stripped"));
    }

    @EventHandler(ignoreCancelled = true)
    public void onCustomMaterialBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        String key = key(block);
        String storedType = placedTypes.remove(key);
        if (storedType != null) {
            boolean itemsAdderOwned = storedType.startsWith("ia:") || items.isItemsAdderBlock(block);
            String customType = storedType.startsWith("ia:") ? storedType.substring(3) : storedType;
            if (itemsAdderOwned) {
                // ItemsAdder's drop_when_mined setting owns the custom block drop. Do not create
                // a second plugin drop, but clear the plugin's machine/identity record.
                save();
                return;
            }
            Material expected = CustomItems.materialForCustomType(customType);
            if (expected != null && block.getType() == expected) {
                event.setDropItems(false);
                event.setExpToDrop(0);
                drop(event.getPlayer(), block, items.customSiftPlaceable(customType, 1));
                save();
                return;
            }
            // The block was transformed or consumed by another mechanic (for example, the
            // Echo Golem build pattern). Do not award a stale custom drop.
            save();
        }

        if (!isSiftWorld(block.getWorld())) return;
        String naturalType = CustomItems.naturalSiftDropType(block.getType());
        if (naturalType == null) return;

        // Natural flora and Overgrown Willow trunks/leaves are gathered as their named Sift item.
        // The world generator intentionally uses these same vanilla materials as visual stand-ins.
        event.setDropItems(false);
        event.setExpToDrop(0);
        drop(event.getPlayer(), block, items.customSiftPlaceable(naturalType, 1));
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        String prefix = event.getWorld().getUID() + ":";
        boolean changed = false;
        for (var entry : new java.util.ArrayList<>(placedTypes.entrySet())) {
            if (!entry.getKey().startsWith(prefix)) continue;
            String[] parts = entry.getKey().split(":");
            if (parts.length != 4) continue;
            try {
                int x = Integer.parseInt(parts[1]);
                int y = Integer.parseInt(parts[2]);
                int z = Integer.parseInt(parts[3]);
                if (Math.floorDiv(x, 16) != event.getChunk().getX()
                        || Math.floorDiv(z, 16) != event.getChunk().getZ()) continue;
                String storedType = entry.getValue();
                if (storedType != null && storedType.startsWith("ia:")) continue;
                Material expected = CustomItems.materialForCustomType(storedType);
                if (expected == null || event.getWorld().getBlockAt(x, y, z).getType() != expected) {
                    placedTypes.remove(entry.getKey());
                    changed = true;
                }
            } catch (NumberFormatException ignored) {
                // Ignore malformed stale metadata rather than failing chunk load.
            }
        }
        if (changed) save();
    }

    private void drop(Player player, Block block, ItemStack stack) {
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(stack);
        overflow.values().forEach(item -> block.getWorld().dropItemNaturally(
                block.getLocation().add(0.5, 0.5, 0.5), item));
    }

    private boolean isSiftWorld(org.bukkit.World world) {
        org.bukkit.World sift = dimensions.get("sift");
        return sift != null && world.getUID().equals(sift.getUID());
    }

    private String key(Block block) {
        return block.getWorld().getUID() + ":" + block.getX() + ":" + block.getY() + ":" + block.getZ();
    }

    private void load() {
        if (!file.isFile()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        var section = yaml.getConfigurationSection("placed");
        if (section == null) return;
        for (String locationKey : section.getKeys(false)) {
            String storedType = section.getString(locationKey);
            String type = storedType != null && storedType.startsWith("ia:") ? storedType.substring(3) : storedType;
            if (CustomItems.isCustomSiftPlaceableType(type)) placedTypes.put(locationKey, storedType);
        }
        plugin.getLogger().info("Loaded " + placedTypes.size() + " placed Sift material records.");
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("format", 1);
        for (Map.Entry<String, String> entry : placedTypes.entrySet()) {
            yaml.set("placed." + entry.getKey(), entry.getValue());
        }
        try {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                throw new IOException("Could not create plugin data directory");
            }
            yaml.save(file);
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not save placed Sift material identities: " + exception.getMessage());
        }
    }
}
