package dev.potatodimensions.item;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.map.MapView;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Objects;
import java.util.Map;

/** Creates all custom food by tagging vanilla base items; names/lore are presentation only. */
public final class CustomItems {
    private final JavaPlugin plugin;
    private final NamespacedKey itemTypeKey;
    private final NamespacedKey restaurantIdKey;
    private final NamespacedKey explorerXKey;
    private final NamespacedKey explorerZKey;
    private ItemsAdderBridge itemsAdder;

    // These use vanilla block/item materials as Paper-compatible visual stand-ins. Persistent item
    // tags keep each Sift item distinct even when two items share a vanilla material.
    private static final Map<String, String> SIFT_PLANTS = Map.ofEntries(
            Map.entry("sift_plant_healthy_sculk", "SCULK_CATALYST"),
            Map.entry("sift_plant_healthy_sculk_sprouts", "SCULK_VEIN"),
            Map.entry("sift_plant_dry_healthy_sculk", "SCULK"),
            Map.entry("sift_plant_dry_healthy_sculk_sprouts", "WARPED_ROOTS"),
            Map.entry("sift_plant_dry_healthy_sculk_growth", "SCULK_SENSOR"),
            Map.entry("sift_plant_siftslate_growth", "CRIMSON_ROOTS"),
            Map.entry("sift_plant_overgrown_chard", "PINK_PETALS"),
            Map.entry("sift_plant_overgrown_fronds", "FERN"),
            Map.entry("sift_plant_overgrown_stalks", "BAMBOO"),
            Map.entry("sift_plant_overgrown_lotus", "BIG_DRIPLEAF"),
            Map.entry("sift_plant_overgrown_hanging_roots", "HANGING_ROOTS"),
            Map.entry("sift_plant_siftslate_hanging_roots", "MOSS_CARPET"),
            Map.entry("sift_plant_siftslate_stalks", "POINTED_DRIPSTONE"),
            Map.entry("sift_plant_sunburst_plant", "YELLOW_TULIP"),
            Map.entry("sift_plant_whisperbloom", "AZALEA"),
            Map.entry("sift_plant_sculkflower", "WITHER_ROSE")
    );

    private static final Map<String, String> SOULSHALE_BLOCKS = Map.ofEntries(
            Map.entry("sift_block_soulshale", "POLISHED_DEEPSLATE"),
            Map.entry("sift_block_polished_soulshale", "POLISHED_BLACKSTONE"),
            Map.entry("sift_block_soulshale_bricks", "POLISHED_BLACKSTONE_BRICKS"),
            Map.entry("sift_block_chiseled_soulshale", "CHISELED_POLISHED_BLACKSTONE"),
            Map.entry("sift_block_soulshale_stairs", "POLISHED_BLACKSTONE_BRICK_STAIRS"),
            Map.entry("sift_block_soulshale_slab", "POLISHED_BLACKSTONE_BRICK_SLAB"),
            Map.entry("sift_block_soulshale_wall", "POLISHED_BLACKSTONE_BRICK_WALL")
    );

    private static final Map<String, String> SIFT_SPECIAL_BLOCKS = Map.of(
            "sift_block_siftslate", "DEEPSLATE",
            "sift_block_ichor_snow", "SNOW",
            "sift_block_ichor_snow_block", "SNOW_BLOCK"
    );

    private static final Map<String, String> SIFT_STORAGE_BLOCKS = Map.of(
            "sift_storage_charoite", "AMETHYST_BLOCK",
            "sift_storage_siftite", "NETHERITE_BLOCK"
    );

    private static final Map<String, String> OVERGROWN_WILLOW_BLOCKS = Map.ofEntries(
            Map.entry("overgrown_willow_log", "MANGROVE_LOG"),
            Map.entry("overgrown_willow_stripped_log", "STRIPPED_MANGROVE_LOG"),
            Map.entry("overgrown_willow_wood", "MANGROVE_WOOD"),
            Map.entry("overgrown_willow_stripped_wood", "STRIPPED_MANGROVE_WOOD"),
            Map.entry("overgrown_willow_planks", "MANGROVE_PLANKS"),
            Map.entry("overgrown_willow_stairs", "MANGROVE_STAIRS"),
            Map.entry("overgrown_willow_slab", "MANGROVE_SLAB"),
            Map.entry("overgrown_willow_fence", "MANGROVE_FENCE"),
            Map.entry("overgrown_willow_fence_gate", "MANGROVE_FENCE_GATE"),
            Map.entry("overgrown_willow_door", "MANGROVE_DOOR"),
            Map.entry("overgrown_willow_trapdoor", "MANGROVE_TRAPDOOR"),
            Map.entry("overgrown_willow_pressure_plate", "MANGROVE_PRESSURE_PLATE"),
            Map.entry("overgrown_willow_button", "MANGROVE_BUTTON"),
            Map.entry("overgrown_willow_sign", "MANGROVE_SIGN"),
            Map.entry("overgrown_willow_hanging_sign", "MANGROVE_HANGING_SIGN"),
            Map.entry("overgrown_willow_shelf", "MANGROVE_SHELF"),
            Map.entry("overgrown_willow_leaves", "MANGROVE_LEAVES"),
            Map.entry("overgrown_willow_roots", "MANGROVE_ROOTS"),
            Map.entry("overgrown_willow_vines", "VINE"),
            Map.entry("overgrown_willow_sapling", "MANGROVE_PROPAGULE")
    );

    // Poisonous Potato dimension blocks. These are vanilla-backed Paper stand-ins; their
    // item identities remain distinct through the plugin PDC tag and optional resource pack.
    private static final Map<String, String> POTATO_BLOCKS = Map.ofEntries(
            Map.entry("potato_peelgrass", "GRASS_BLOCK"),
            Map.entry("potato_corrupted_peelgrass", "MYCELIUM"),
            Map.entry("potato_poison_farmland", "FARMLAND"),
            Map.entry("potato_path", "DIRT_PATH"),
            Map.entry("potato_poison_path", "CRIMSON_NYLIUM"),
            Map.entry("potato_gravtater", "SAND"),
            Map.entry("potato_terre_de_pomme", "TERRACOTTA"),
            Map.entry("potato_taterstone", "TUFF"),
            Map.entry("potato_baked_potato_bricks", "BRICKS"),
            Map.entry("potato_floatato", "WHITE_WOOL"),
            Map.entry("potato_block", "HAY_BLOCK"),
            Map.entry("potato_compressed_block", "DRIED_KELP_BLOCK"),
            Map.entry("potato_double_compressed_block", "GOLD_BLOCK"),
            Map.entry("potato_triple_compressed_block", "DIAMOND_BLOCK"),
            Map.entry("potato_quadruple_compressed_block", "NETHERITE_BLOCK"),
            Map.entry("potato_log", "OAK_LOG"),
            Map.entry("potato_wood", "OAK_WOOD"),
            Map.entry("potato_stripped_log", "STRIPPED_OAK_LOG"),
            Map.entry("potato_stripped_wood", "STRIPPED_OAK_WOOD"),
            Map.entry("potato_leaves", "OAK_LEAVES"),
            Map.entry("potato_planks", "OAK_PLANKS"),
            Map.entry("potato_stairs", "OAK_STAIRS"),
            Map.entry("potato_slab", "OAK_SLAB"),
            Map.entry("potato_fence", "OAK_FENCE"),
            Map.entry("potato_fence_gate", "OAK_FENCE_GATE"),
            Map.entry("potato_door", "OAK_DOOR"),
            Map.entry("potato_trapdoor", "OAK_TRAPDOOR"),
            Map.entry("potato_button", "OAK_BUTTON"),
            Map.entry("potato_pressure_plate", "OAK_PRESSURE_PLATE"),
            Map.entry("potato_bud", "POINTED_DRIPSTONE"),
            Map.entry("potato_flower", "ALLIUM"),
            Map.entry("potato_sprout", "OAK_SAPLING"),
            Map.entry("potato_pedestal", "LODESTONE"),
            Map.entry("potato_battery", "REDSTONE_LAMP"),
            Map.entry("potato_frying_table", "SMOKER"),
            Map.entry("potato_refinery", "BREWING_STAND"),
            Map.entry("potato_hash_well", "SANDSTONE")
    );

    private static final Map<String, String> NATURAL_POTATO_DROPS = Map.ofEntries(
            Map.entry("GRASS_BLOCK", "potato_peelgrass"),
            Map.entry("MYCELIUM", "potato_corrupted_peelgrass"),
            Map.entry("FARMLAND", "potato_poison_farmland"),
            Map.entry("DIRT_PATH", "potato_path"),
            Map.entry("CRIMSON_NYLIUM", "potato_poison_path"),
            Map.entry("SAND", "potato_gravtater"),
            Map.entry("TERRACOTTA", "potato_terre_de_pomme"),
            Map.entry("TUFF", "potato_taterstone"),
            Map.entry("BRICKS", "potato_baked_potato_bricks"),
            Map.entry("WHITE_WOOL", "potato_floatato"),
            Map.entry("HAY_BLOCK", "potato_block"),
            Map.entry("OAK_LOG", "potato_log"),
            Map.entry("OAK_WOOD", "potato_wood"),
            Map.entry("STRIPPED_OAK_LOG", "potato_stripped_log"),
            Map.entry("STRIPPED_OAK_WOOD", "potato_stripped_wood"),
            Map.entry("OAK_LEAVES", "potato_leaves"),
            Map.entry("OAK_SAPLING", "potato_sprout"),
            Map.entry("POINTED_DRIPSTONE", "potato_bud"),
            Map.entry("ALLIUM", "potato_flower"),
            Map.entry("LODESTONE", "potato_pedestal"),
            Map.entry("REDSTONE_LAMP", "potato_battery"),
            Map.entry("SMOKER", "potato_frying_table"),
            Map.entry("BREWING_STAND", "potato_refinery")
    );

    // Non-block Overgrown Willow items use the matching mangrove vehicle materials. They are
    // separately tagged so boats and chest boats remain usable by vanilla vehicle interactions.
    private static final Map<String, String> OVERGROWN_WILLOW_ITEMS = Map.of(
            "overgrown_willow_boat", "MANGROVE_BOAT",
            "overgrown_willow_chest_boat", "MANGROVE_CHEST_BOAT"
    );

    private static final Map<String, String> NATURAL_SIFT_DROPS = Map.ofEntries(
            Map.entry("SCULK_CATALYST", "sift_plant_healthy_sculk"),
            Map.entry("SCULK_VEIN", "sift_plant_healthy_sculk_sprouts"),
            Map.entry("SCULK", "sift_plant_dry_healthy_sculk"),
            Map.entry("WARPED_ROOTS", "sift_plant_dry_healthy_sculk_sprouts"),
            Map.entry("SCULK_SENSOR", "sift_plant_dry_healthy_sculk_growth"),
            Map.entry("CRIMSON_ROOTS", "sift_plant_siftslate_growth"),
            Map.entry("PINK_PETALS", "sift_plant_overgrown_chard"),
            Map.entry("FERN", "sift_plant_overgrown_fronds"),
            Map.entry("BAMBOO", "sift_plant_overgrown_stalks"),
            Map.entry("BIG_DRIPLEAF", "sift_plant_overgrown_lotus"),
            Map.entry("HANGING_ROOTS", "sift_plant_overgrown_hanging_roots"),
            Map.entry("GLOW_LICHEN", "sift_plant_siftslate_hanging_roots"),
            Map.entry("MOSS_CARPET", "sift_plant_siftslate_hanging_roots"),
            Map.entry("POINTED_DRIPSTONE", "sift_plant_siftslate_stalks"),
            Map.entry("YELLOW_TULIP", "sift_plant_sunburst_plant"),
            Map.entry("AZALEA", "sift_plant_whisperbloom"),
            Map.entry("WITHER_ROSE", "sift_plant_sculkflower"),
            Map.entry("MANGROVE_LOG", "overgrown_willow_log"),
            Map.entry("STRIPPED_MANGROVE_LOG", "overgrown_willow_stripped_log"),
            Map.entry("MANGROVE_WOOD", "overgrown_willow_wood"),
            Map.entry("STRIPPED_MANGROVE_WOOD", "overgrown_willow_stripped_wood"),
            Map.entry("MANGROVE_LEAVES", "overgrown_willow_leaves"),
            Map.entry("MANGROVE_ROOTS", "overgrown_willow_roots"),
            Map.entry("MANGROVE_PROPAGULE", "overgrown_willow_sapling"),
            Map.entry("MANGROVE_SHELF", "overgrown_willow_shelf"),
            Map.entry("BOOKSHELF", "overgrown_willow_shelf"),
            Map.entry("VINE", "overgrown_willow_vines"),
            Map.entry("DEEPSLATE", "sift_block_siftslate"),
            Map.entry("POLISHED_DEEPSLATE", "sift_block_soulshale"),
            Map.entry("POLISHED_BLACKSTONE", "sift_block_polished_soulshale"),
            Map.entry("POLISHED_BLACKSTONE_BRICKS", "sift_block_soulshale_bricks"),
            Map.entry("CHISELED_POLISHED_BLACKSTONE", "sift_block_chiseled_soulshale"),
            Map.entry("POLISHED_BLACKSTONE_BRICK_STAIRS", "sift_block_soulshale_stairs"),
            Map.entry("POLISHED_BLACKSTONE_BRICK_SLAB", "sift_block_soulshale_slab"),
            Map.entry("POLISHED_BLACKSTONE_BRICK_WALL", "sift_block_soulshale_wall"),
            Map.entry("SNOW", "sift_block_ichor_snow"),
            Map.entry("SNOW_BLOCK", "sift_block_ichor_snow_block")
    );

    public CustomItems(JavaPlugin plugin) {
        this.plugin = plugin;
        itemTypeKey = new NamespacedKey(plugin, "custom_item");
        restaurantIdKey = new NamespacedKey(plugin, "restaurant_id");
        explorerXKey = new NamespacedKey(plugin, "sift_explorer_x");
        explorerZKey = new NamespacedKey(plugin, "sift_explorer_z");
    }

    public void setItemsAdderBridge(ItemsAdderBridge bridge) {
        this.itemsAdder = bridge;
    }

    /** Returns true when a world block is managed by ItemsAdder's custom-block registry. */
    public boolean isItemsAdderBlock(Block block) {
        return itemsAdder != null && itemsAdder.isCustomBlock(block);
    }

    /** Places a registered ItemsAdder block; returns false when the content pack is unavailable. */
    public boolean placeItemsAdderBlock(String type, Block block) {
        return itemsAdder != null && itemsAdder.placeCustomBlock(type, block.getLocation());
    }

    /** Returns the custom block path when this block belongs to our ItemsAdder namespace. */
    public String itemsAdderBlockId(Block block) {
        return itemsAdder == null ? null : itemsAdder.customBlockId(block);
    }

    /** Removes the ItemsAdder block registry entry before a block is transformed. */
    public boolean removeItemsAdderBlock(Block block) {
        return itemsAdder != null && itemsAdder.removeCustomBlock(block.getLocation());
    }

    public boolean isItemsAdderReady() {
        return itemsAdder != null && itemsAdder.isReady();
    }

    /** True when the registered ItemsAdder item definition exists for this custom identity. */
    public boolean isItemsAdderItem(String type) {
        return itemsAdder != null && itemsAdder.hasCustomItem(type);
    }

    /** Applies an ItemsAdder custom entity model if the matching entity definition is installed. */
    public boolean applyItemsAdderEntityModel(String entityId, LivingEntity entity) {
        return itemsAdder != null && itemsAdder.convertEntity(entityId, entity);
    }

    public String itemsAdderEntityId(LivingEntity entity) {
        return itemsAdder == null ? null : itemsAdder.customEntityId(entity);
    }

    public ItemStack fries(int amount) {
        return make(Material.BAKED_POTATO, "potato_fries", "Potato Fries", List.of(
                Component.text("Crispy fries from the McDonald's kitchen."),
                Component.text("A little extra energy for the road.")), amount);
    }

    public ItemStack siftShake() {
        return make(Material.HONEY_BOTTLE, "sift_shake", "Sift Shake", List.of(
                Component.text("A cold, strange shake with a faint echo."),
                Component.text("The Sift's favorite questionable refreshment.")), 1);
    }

    public ItemStack burger(String siteId) {
        ItemStack result = make(Material.COOKED_BEEF, "mcdonalds_burger", "McDonald's Burger", List.of(
                Component.text("A burger from a hidden Ancient City restaurant."),
                Component.text("Eating it awakens Luke's Mom."),
                Component.text("Restaurant: " + siteId)), 1);
        ItemMeta meta = result.getItemMeta();
        meta.getPersistentDataContainer().set(restaurantIdKey, PersistentDataType.STRING, siteId);
        result.setItemMeta(meta);
        return result;
    }

    public ItemStack leftovers() {
        return make(Material.PUMPKIN_PIE, "lukes_moms_leftovers", "Luke's Mom's Leftovers", List.of(
                Component.text("A very unusual victory meal."),
                Component.text("A keepsake from the Ancient City encounter.")), 1);
    }

    public ItemStack siftShard(int amount) {
        return make(Material.AMETHYST_SHARD, "sift_shard", "Sift Shard", List.of(
                Component.text("A crystal formed under The Sift."),
                Component.text("Used to craft a Sift Compass.")), amount);
    }

    public ItemStack fossilFragment(int amount) {
        return make(Material.BONE, "fossil_fragment", "Fossil Fragment", List.of(
                Component.text("A fragment from something buried long ago."),
                Component.text("A record of The Sift's lost layers.")), amount);
    }

    public ItemStack siftCore() {
        return make(Material.HEART_OF_THE_SEA, "sift_core", "Sift Core", List.of(
                Component.text("A dense crystal recovered from a Sift Archive."),
                Component.text("A rare trophy from the buried world.")), 1);
    }

    public ItemStack siftCompass() {
        return make(Material.COMPASS, "sift_compass", "Sift Compass", List.of(
                Component.text("Points toward the entrance of The Sift."),
                Component.text("Right-click while inside The Sift to rebind it.")), 1);
    }

    // Mielon's The Sift-inspired items. These use vanilla base items with persistent tags;
    // custom textures and true new item IDs require a client resource pack or a mod loader.
    public ItemStack soulBlock(int amount) {
        return make(Material.SOUL_SOIL, "soul_block", "Soul Block", List.of(
                Component.text("A dense piece of resonant soul matter."),
                Component.text("Blubs are drawn to its quiet pulse.")), amount);
    }

    public ItemStack echoShard() {
        return make(Material.ECHO_SHARD, "echo_shard", "Echo Shard", List.of(
                Component.text("A shard that answers distant sounds."),
                Component.text("Can bond an Echo Golem to you.")), 1);
    }

    public ItemStack blubbyBerries(int amount) {
        return make(Material.SWEET_BERRIES, "blubby_berries", "Blubby Berries", List.of(
                Component.text("A sweet berry loved by Blubs.")), amount);
    }

    public ItemStack ichorBottle() {
        return make(Material.HONEY_BOTTLE, "ichor_bottle", "Bottle of Ichor", List.of(
                Component.text("Restorative Ichor gathered from the Sift."),
                Component.text("Its effects depend on Soul Absorption.")), 1);
    }

    public ItemStack ichorBucket() {
        return make(Material.WATER_BUCKET, "ichor_bucket", "Bucket of Ichor", List.of(
                Component.text("A bucket filled with Ichor from The Sift."),
                Component.text("Can be poured into the world or a cauldron.")), 1);
    }

    public ItemStack charoite(int amount) {
        return make(Material.AMETHYST_SHARD, "charoite", "Charoite", List.of(
                Component.text("A rare Sift crystal used for enchanting.")), amount);
    }

    public ItemStack siftiteIngot(int amount) {
        return make(Material.NETHERITE_INGOT, "siftite_ingot", "Siftite Ingot", List.of(
                Component.text("An endgame metal recovered from deep Sift deposits.")), amount);
    }

    public ItemStack siftiteNugget(int amount) {
        return make(Material.GOLD_NUGGET, "siftite_nugget", "Siftite Nugget", List.of(
                Component.text("A small fragment of Siftite.")), amount);
    }

    public ItemStack siftiteTemplate() {
        return make(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE, "siftite_template", "Siftite Upgrade Template", List.of(
                Component.text("Upgrades Netherite equipment with Siftite.")), 1);
    }

    public ItemStack customSiftPlaceable(String type, int amount) {
        Material material = materialForCustomType(type);
        if (material == null) throw new IllegalArgumentException("Unknown Sift block or plant type: " + type);
        String label = displayName(type);
        return make(material, type, label, List.of(
                Component.text("A buildable material from The Sift."),
                Component.text("Paper visual stand-in; the item identity is plugin-tagged.")), amount);
    }

    /** Creates a tagged non-block Sift item such as an Overgrown Willow boat. */
    public ItemStack customSiftItem(String type, int amount) {
        String materialName = OVERGROWN_WILLOW_ITEMS.get(type);
        Material material = materialName == null ? null : Material.matchMaterial(materialName);
        if (material == null) throw new IllegalArgumentException("Unknown Sift item type: " + type);
        return make(material, type, displayName(type), List.of(
                Component.text("An Overgrown Willow item from The Sift."),
                Component.text("Uses a vanilla vehicle with a plugin item identity.")), amount);
    }

    public static boolean isCustomSiftPlaceableType(String type) {
        return type != null && (SIFT_PLANTS.containsKey(type) || SOULSHALE_BLOCKS.containsKey(type)
                || SIFT_SPECIAL_BLOCKS.containsKey(type) || SIFT_STORAGE_BLOCKS.containsKey(type)
                || OVERGROWN_WILLOW_BLOCKS.containsKey(type));
    }

    public static Material materialForCustomType(String type) {
        if (type == null) return null;
        String name = SIFT_PLANTS.get(type);
        if (name == null) name = SOULSHALE_BLOCKS.get(type);
        if (name == null) name = SIFT_SPECIAL_BLOCKS.get(type);
        if (name == null) name = SIFT_STORAGE_BLOCKS.get(type);
        if (name == null) name = OVERGROWN_WILLOW_BLOCKS.get(type);
        if (name == null) return null;
        Material material = Material.matchMaterial(name);
        if (material != null) return material;
        // The project targets modern Paper. These fallbacks keep older dev environments readable.
        return switch (type) {
            case "sift_block_soulshale", "sift_block_polished_soulshale" -> Material.POLISHED_DEEPSLATE;
            case "sift_block_soulshale_bricks" -> Material.POLISHED_BLACKSTONE_BRICKS;
            case "sift_block_soulshale_stairs" -> Material.POLISHED_BLACKSTONE_BRICK_STAIRS;
            case "sift_block_soulshale_slab" -> Material.POLISHED_BLACKSTONE_BRICK_SLAB;
            case "sift_block_soulshale_wall" -> Material.POLISHED_BLACKSTONE_BRICK_WALL;
            case "sift_block_chiseled_soulshale" -> Material.CHISELED_POLISHED_BLACKSTONE;
            case "overgrown_willow_shelf" -> Material.BOOKSHELF;
            case "sift_block_ichor_snow" -> Material.SNOW;
            case "sift_storage_siftite" -> Material.NETHERITE_BLOCK;
            case "sift_storage_charoite" -> Material.AMETHYST_BLOCK;
            default -> Material.MANGROVE_PLANKS;
        };
    }

    public static String naturalSiftDropType(Material material) {
        return material == null ? null : NATURAL_SIFT_DROPS.get(material.name());
    }

    public static Map<String, String> siftPlantTypes() { return SIFT_PLANTS; }
    public static Map<String, String> soulshaleBlockTypes() { return SOULSHALE_BLOCKS; }
    public static Map<String, String> siftSpecialBlockTypes() { return SIFT_SPECIAL_BLOCKS; }
    public static Map<String, String> overgrownWillowBlockTypes() { return OVERGROWN_WILLOW_BLOCKS; }
    public static Map<String, String> overgrownWillowItemTypes() { return OVERGROWN_WILLOW_ITEMS; }

    private static String displayName(String type) {
        String raw;
        if (type.startsWith("sift_storage_")) {
            raw = type.substring("sift_storage_".length()).replace('_', ' ') + " block";
        } else {
            raw = type.replace("sift_plant_", "").replace("sift_block_", "")
                    .replace("overgrown_willow_", "Overgrown Willow ").replace('_', ' ');
        }
        String[] words = raw.split(" ");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (word.isBlank()) continue;
            if (result.length() > 0) result.append(' ');
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return result.toString();
    }

    public ItemStack potatoPlaceable(String type, int amount) {
        Material material = materialForPotatoType(type);
        if (material == null) throw new IllegalArgumentException("Unknown Potato block type: " + type);
        return make(material, type, potatoDisplayName(type), List.of(
                Component.text("A material from Poisonous Potato Isles."),
                Component.text("Paper visual stand-in; custom identity is plugin-tagged.")), amount);
    }

    public ItemStack potatoEye() {
        return make(Material.ENDER_EYE, "potato_eye", "Potato Eye", List.of(
                Component.text("Finds Overworld Potato Pedestals and Potato Isles landmarks.")), 1);
    }

    public ItemStack potatoPeeler() {
        return make(Material.IRON_HOE, "potato_peeler", "Potato Peeler", List.of(
                Component.text("A tool for harvesting the Potato dimension's strange ground.")), 1);
    }

    public ItemStack potatoOil(boolean poisonous) {
        return make(Material.HONEY_BOTTLE, poisonous ? "poisonous_potato_oil" : "potato_oil",
                poisonous ? "Poisonous Potato Oil" : "Potato Oil", List.of(
                        Component.text(poisonous ? "A sharp, unstable oil pressed from poisonous potatoes."
                                : "A smooth oil pressed from ordinary potatoes.")), 1);
    }

    public ItemStack hashBrowns(int amount) {
        return make(Material.BAKED_POTATO, "hash_browns", "Hash Browns", List.of(
                Component.text("Crisped potato shavings from a frying table.")), amount);
    }

    public ItemStack poisonousMashedPotato() {
        return make(Material.POTATO, "poisonous_mashed_potato", "Poisonous Mashed Potato", List.of(
                Component.text("A warm mash made from poisonous potatoes."),
                Component.text("Restores hunger, but its effects are unpredictable.")), 1);
    }

    public ItemStack potatoFruit() {
        return make(Material.GLOW_BERRIES, "potato_fruit", "Potato Fruit", List.of(
                Component.text("A glowing fruit grown on the potato trees."),
                Component.text("Restores hunger but causes a brief poison effect.")), 1);
    }

    public ItemStack megaSpudHeart() {
        return make(Material.NETHER_STAR, "mega_spud_heart", "Mega Spud Heart", List.of(
                Component.text("The hardened core left by the Colosseum's champion."),
                Component.text("A trophy from Poisonous Potato Isles.")), 1);
    }

    public static boolean isCustomPotatoPlaceableType(String type) {
        return type != null && POTATO_BLOCKS.containsKey(type);
    }

    public static Material materialForPotatoType(String type) {
        if (type == null) return null;
        String materialName = POTATO_BLOCKS.get(type);
        if (materialName == null) return null;
        Material material = Material.matchMaterial(materialName);
        return material == null ? Material.STONE : material;
    }

    public static String naturalPotatoDropType(Material material) {
        return material == null ? null : NATURAL_POTATO_DROPS.get(material.name());
    }

    public static Map<String, String> potatoBlockTypes() { return POTATO_BLOCKS; }

    private static String potatoDisplayName(String type) {
        String raw = type.replace("potato_", "").replace('_', ' ');
        StringBuilder name = new StringBuilder();
        for (String word : raw.split(" ")) {
            if (word.isBlank()) continue;
            if (!name.isEmpty()) name.append(' ');
            name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return name.toString();
    }

    public ItemStack sifterHide(int amount) {
        return make(Material.RABBIT_HIDE, "sifter_hide", "Sifter Hide", List.of(
                Component.text("A tough hide taken from a Sifter.")), amount);
    }

    public ItemStack sifterCap() {
        return make(Material.LEATHER_HELMET, "sifter_cap", "Sifter Cap", List.of(
                Component.text("Sifters ignore its wearer unless provoked.")), 1);
    }

    public ItemStack rawSifterMeat(int amount) {
        return make(Material.RABBIT, "raw_sifter_meat", "Raw Sifter Meat", List.of(
                Component.text("Raw meat from a Sifter.")), amount);
    }

    public ItemStack rawNuzzleMeat(int amount) {
        return make(Material.MUTTON, "raw_nuzzle_meat", "Raw Nuzzle Meat", List.of(
                Component.text("Food gathered from a raised Nuzzle.")), amount);
    }

    public ItemStack rawSlabberMeat(int amount) {
        return make(Material.PORKCHOP, "raw_slabber_meat", "Raw Slabber Meat", List.of(
                Component.text("Food gathered from a raised Slabber.")), amount);
    }

    public ItemStack soulAbsorptionScroll(int level) {
        int safeLevel = Math.max(1, Math.min(2, level));
        return make(Material.ENCHANTED_BOOK, "soul_absorption_" + safeLevel,
                "Soul Absorption " + (safeLevel == 1 ? "I" : "II"), List.of(
                        Component.text("Right-click while wearing a chestplate to apply."),
                        Component.text(safeLevel == 1 ? "Prevents Ichor exposure damage." : "Turns Ichor exposure into Regeneration.")), 1);
    }

    public ItemStack monarchMembrane() {
        return make(Material.PHANTOM_MEMBRANE, "monarch_membrane", "Monarch Membrane", List.of(
                Component.text("A remnant of the Monarch's wings.")), 1);
    }

    public ItemStack monarchTemplate() {
        return make(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE, "monarch_template", "Monarch Upgrade Template", List.of(
                Component.text("A template recovered from the Sculkers' Lair.")), 1);
    }


    public ItemStack sculkFlower() {
        return make(Material.WITHER_ROSE, "sculkflower", "Sculkflower", List.of(
                Component.text("A rare flower found in the Sculkers' Lair."),
                Component.text("Place it on the incomplete Royal Sculk altar to summon the Monarch.")), 1);
    }

    public ItemStack explorerMap(World world, String kind, int x, int z) {
        String label = kind.equals("lair") ? "Sculkers' Lair Explorer Map" : "Abandoned Camp Explorer Map";
        ItemStack stack = make(Material.FILLED_MAP, "explorer_map_" + kind, label, List.of(
                Component.text("A survey map of The Sift."),
                Component.text("The map is centered on the marked destination."),
                Component.text("Target: X " + x + ", Z " + z)), 1);
        if (world == null) return stack;
        MapView view = Bukkit.createMap(world);
        view.setWorld(world);
        view.setCenterX(x);
        view.setCenterZ(z);
        view.setScale(MapView.Scale.NORMAL);
        view.setTrackingPosition(true);
        if (stack.getItemMeta() instanceof MapMeta meta) {
            meta.setMapView(view);
            meta.setLocationName(kind.equals("lair") ? "Sculkers' Lair" : "Abandoned Camp");
            meta.getPersistentDataContainer().set(explorerXKey, PersistentDataType.INTEGER, x);
            meta.getPersistentDataContainer().set(explorerZKey, PersistentDataType.INTEGER, z);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public ItemStack nuzzleWool(DyeColor color, int amount) {
        DyeColor safeColor = color == null ? DyeColor.WHITE : color;
        Material wool = Material.matchMaterial(safeColor.name() + "_WOOL");
        if (wool == null) wool = Material.WHITE_WOOL;
        return make(wool, "nuzzle_wool_" + safeColor.name().toLowerCase(java.util.Locale.ROOT),
                safeColor.name().toLowerCase(java.util.Locale.ROOT) + " Nuzzle Wool", List.of(
                        Component.text("Soft wool sheared from a Sift Nuzzle.")), amount);
    }

    public ItemStack riftDisc() {
        ItemStack stack = make(Material.MUSIC_DISC_OTHERSIDE, "rift_disc", "Rift Music Disc", List.of(
                Component.text("A melody carried through the unstable Rifts."),
                Component.text("A separate Sift song entry; custom audio is supplied by the resource pack.")), 1);
        return setJukeboxSong(stack, "rift");
    }

    public ItemStack wellspringDisc() {
        ItemStack stack = make(Material.MUSIC_DISC_5, "wellspring_disc", "Wellspring Music Disc", List.of(
                Component.text("A quiet melody traded by Singers."),
                Component.text("A separate Sift song entry; custom audio is supplied by the resource pack.")), 1);
        return setJukeboxSong(stack, "wellspring");
    }

    private ItemStack setJukeboxSong(ItemStack stack, String songId) {
        ItemMeta meta = stack.getItemMeta();
        var playable = meta.getJukeboxPlayable();
        String namespace = itemsAdder != null ? itemsAdder.namespace()
                : plugin.getConfig().getString("itemsadder.namespace", "poisonouspotato");
        playable.setSongKey(new NamespacedKey(namespace, songId));
        meta.setJukeboxPlayable(playable);
        stack.setItemMeta(meta);
        return stack;
    }

    public ItemStack ichorSnowball() {
        return make(Material.SNOWBALL, "ichor_snowball", "Ichor Snowball", List.of(
                Component.text("A snowball touched by Ichor."),
                Component.text("Its effect changes with Soul Absorption.")), 1);
    }

    public Integer explorerX(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return null;
        return stack.getItemMeta().getPersistentDataContainer().get(explorerXKey, PersistentDataType.INTEGER);
    }

    public Integer explorerZ(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return null;
        return stack.getItemMeta().getPersistentDataContainer().get(explorerZKey, PersistentDataType.INTEGER);
    }

    private ItemStack make(Material material, String type, String name, List<Component> lore, int amount) {
        ItemStack stack = itemsAdder == null ? null : itemsAdder.customItem(type);
        boolean suppliedByItemsAdder = stack != null;
        if (stack == null) stack = new ItemStack(material, Math.max(1, amount));
        else stack.setAmount(Math.max(1, amount));

        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Component.text(name));
        meta.lore(lore);
        meta.getPersistentDataContainer().set(itemTypeKey, PersistentDataType.STRING, type);
        // ItemsAdder owns its item_model component. Only use the older standalone pack mapping
        // when an ItemsAdder item definition was not found for this ID.
        if (!suppliedByItemsAdder && plugin.getConfig().getBoolean("resource-pack.apply-item-models", false)
                && !type.startsWith("explorer_map_")) {
            meta.setItemModel(new NamespacedKey("poisonouspotato", type));
        }
        stack.setItemMeta(meta);
        return stack;
    }

    public String typeOf(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) return null;
        if (stack.hasItemMeta()) {
            String tagged = stack.getItemMeta().getPersistentDataContainer().get(itemTypeKey, PersistentDataType.STRING);
            if (tagged != null) return tagged;
        }
        // Also recognise stacks issued directly by /iaget or another ItemsAdder-aware plugin.
        return itemsAdder == null ? null : itemsAdder.customItemId(stack);
    }

    public String restaurantId(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return null;
        return stack.getItemMeta().getPersistentDataContainer().get(restaurantIdKey, PersistentDataType.STRING);
    }

    public boolean is(ItemStack stack, String type) {
        return Objects.equals(typeOf(stack), type);
    }

    public NamespacedKey itemTypeKey() { return itemTypeKey; }
    public NamespacedKey restaurantIdKey() { return restaurantIdKey; }
}
