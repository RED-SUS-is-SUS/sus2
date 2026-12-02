package dev.potatodimensions.item;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Registers the plugin's food and The Sift's Paper-compatible crafting progression. */
public final class RecipeRegistry implements Listener {
    private final JavaPlugin plugin;
    private final CustomItems items;
    private final List<NamespacedKey> registeredKeys = new ArrayList<>();

    public RecipeRegistry(JavaPlugin plugin, CustomItems items) {
        this.plugin = plugin;
        this.items = items;
    }

    public void register() {
        unregister();
        if (plugin.getConfig().getBoolean("items.fries.recipe-enabled", true)) {
            shaped("potato_fries", items.fries(3), new String[]{"PP", "PK"},
                    Map.of(), Map.of('P', Material.POTATO, 'K', Material.DRIED_KELP));
        }
        if (plugin.getConfig().getBoolean("items.sift-shake.recipe-enabled", true)) {
            shaped("sift_shake", items.siftShake(), new String[]{"SIS", " M "},
                    Map.of(), Map.of('S', Material.SUGAR, 'M', Material.MILK_BUCKET, 'I', Material.PACKED_ICE));
        }
        if (plugin.getConfig().getBoolean("items.sift-compass.recipe-enabled", true)) {
            shaped("sift_compass", items.siftCompass(), new String[]{" S ", "SCS", " S "},
                    Map.of('S', items.siftShard(1)), Map.of('C', Material.COMPASS));
        }

        registerSiftPlantRecipes();
        registerSoulshaleRecipes();
        registerOreStorageRecipes();
        registerOvergrownWillowRecipes();
        registerDyeRecipes();
        registerPotatoRecipes();

        shaped("sifter_cap", items.sifterCap(), new String[]{"HHH", "H H"},
                Map.of('H', items.sifterHide(1)), Map.of());
        shaped("siftite_ingot_from_nuggets", items.siftiteIngot(1), new String[]{"NNN", "NNN", "NNN"},
                Map.of('N', items.siftiteNugget(1)), Map.of());
        shaped("soul_absorption_one", items.soulAbsorptionScroll(1), new String[]{" C ", "CSC", " S "},
                Map.of('C', items.charoite(1), 'S', items.soulBlock(1)), Map.of());
        shaped("soul_absorption_two", items.soulAbsorptionScroll(2), new String[]{" C ", "CSC", " E "},
                Map.of('C', items.charoite(1), 'S', items.soulBlock(1), 'E', items.echoShard()), Map.of());

        for (Player player : Bukkit.getOnlinePlayers()) discover(player);
    }

    private void registerSiftPlantRecipes() {
        // Several Sift plant species can be milled into dye pigments.
        dye("sift_dye_chard", "sift_plant_overgrown_chard", Material.PINK_DYE);
        dye("sift_dye_sunburst", "sift_plant_sunburst_plant", Material.YELLOW_DYE);
        dye("sift_dye_whisperbloom", "sift_plant_whisperbloom", Material.MAGENTA_DYE);
        dye("sift_dye_fronds", "sift_plant_overgrown_fronds", Material.LIME_DYE);
        dye("sift_dye_healthy_sprouts", "sift_plant_healthy_sculk_sprouts", Material.CYAN_DYE);
        dye("sift_dye_dry_sprouts", "sift_plant_dry_healthy_sculk_sprouts", Material.BLACK_DYE);
        dye("sift_dye_lotus", "sift_plant_overgrown_lotus", Material.LIGHT_BLUE_DYE);
        dye("sift_dye_sculkflower", "sift_plant_sculkflower", Material.BLACK_DYE);
    }

    private void registerSoulshaleRecipes() {
        ItemStack raw = items.customSiftPlaceable("sift_block_soulshale", 1);
        ItemStack polished = items.customSiftPlaceable("sift_block_polished_soulshale", 1);
        ItemStack bricks = items.customSiftPlaceable("sift_block_soulshale_bricks", 1);
        ItemStack chiseled = items.customSiftPlaceable("sift_block_chiseled_soulshale", 1);

        shaped("soulshale_polished", items.customSiftPlaceable("sift_block_polished_soulshale", 4),
                new String[]{"SS", "SS"}, Map.of('S', raw), Map.of());
        shaped("soulshale_bricks", items.customSiftPlaceable("sift_block_soulshale_bricks", 4),
                new String[]{"SS", "SS"}, Map.of('S', polished), Map.of());
        shaped("soulshale_chiseled", items.customSiftPlaceable("sift_block_chiseled_soulshale", 1),
                new String[]{"S", "S"}, Map.of('S', items.customSiftPlaceable("sift_block_soulshale_slab", 1)), Map.of());
        shaped("soulshale_stairs", items.customSiftPlaceable("sift_block_soulshale_stairs", 4),
                new String[]{"S  ", "SS ", "SSS"}, Map.of('S', bricks), Map.of());
        shaped("soulshale_slab", items.customSiftPlaceable("sift_block_soulshale_slab", 6),
                new String[]{"SSS"}, Map.of('S', bricks), Map.of());
        shaped("soulshale_wall", items.customSiftPlaceable("sift_block_soulshale_wall", 6),
                new String[]{"SSS", "SSS"}, Map.of('S', bricks), Map.of());
    }

    private void registerOreStorageRecipes() {
        ItemStack charoite = items.charoite(1);
        ItemStack siftite = items.siftiteIngot(1);
        shaped("charoite_storage_block", items.customSiftPlaceable("sift_storage_charoite", 1),
                new String[]{"CCC", "CCC", "CCC"}, Map.of('C', charoite), Map.of());
        shaped("siftite_storage_block", items.customSiftPlaceable("sift_storage_siftite", 1),
                new String[]{"SSS", "SSS", "SSS"}, Map.of('S', siftite), Map.of());

        shapeless("charoite_from_storage_block", items.charoite(9),
                items.customSiftPlaceable("sift_storage_charoite", 1));
        shapeless("siftite_from_storage_block", items.siftiteIngot(9),
                items.customSiftPlaceable("sift_storage_siftite", 1));
    }

    private void registerOvergrownWillowRecipes() {
        ItemStack log = items.customSiftPlaceable("overgrown_willow_log", 1);
        ItemStack strippedLog = items.customSiftPlaceable("overgrown_willow_stripped_log", 1);
        ItemStack planks = items.customSiftPlaceable("overgrown_willow_planks", 1);

        shaped("overgrown_willow_planks_from_log", items.customSiftPlaceable("overgrown_willow_planks", 4),
                new String[]{"L"}, Map.of('L', log), Map.of());
        shaped("overgrown_willow_planks_from_stripped_log", items.customSiftPlaceable("overgrown_willow_planks", 4),
                new String[]{"L"}, Map.of('L', strippedLog), Map.of());
        shaped("overgrown_willow_planks_from_wood", items.customSiftPlaceable("overgrown_willow_planks", 4),
                new String[]{"L"}, Map.of('L', items.customSiftPlaceable("overgrown_willow_wood", 1)), Map.of());
        shaped("overgrown_willow_planks_from_stripped_wood", items.customSiftPlaceable("overgrown_willow_planks", 4),
                new String[]{"L"}, Map.of('L', items.customSiftPlaceable("overgrown_willow_stripped_wood", 1)), Map.of());
        shaped("overgrown_willow_wood", items.customSiftPlaceable("overgrown_willow_wood", 3),
                new String[]{"LL", "LL"}, Map.of('L', log), Map.of());
        shaped("overgrown_willow_stripped_wood", items.customSiftPlaceable("overgrown_willow_stripped_wood", 3),
                new String[]{"LL", "LL"}, Map.of('L', strippedLog), Map.of());
        shaped("overgrown_willow_stairs", items.customSiftPlaceable("overgrown_willow_stairs", 4),
                new String[]{"P  ", "PP ", "PPP"}, Map.of('P', planks), Map.of());
        shaped("overgrown_willow_slab", items.customSiftPlaceable("overgrown_willow_slab", 6),
                new String[]{"PPP"}, Map.of('P', planks), Map.of());
        shaped("overgrown_willow_fence", items.customSiftPlaceable("overgrown_willow_fence", 3),
                new String[]{"PSP", "PSP"}, Map.of('P', planks), Map.of('S', Material.STICK));
        shaped("overgrown_willow_fence_gate", items.customSiftPlaceable("overgrown_willow_fence_gate", 1),
                new String[]{"SPS", "SPS"}, Map.of('P', planks), Map.of('S', Material.STICK));
        shaped("overgrown_willow_door", items.customSiftPlaceable("overgrown_willow_door", 3),
                new String[]{"PP", "PP", "PP"}, Map.of('P', planks), Map.of());
        shaped("overgrown_willow_trapdoor", items.customSiftPlaceable("overgrown_willow_trapdoor", 2),
                new String[]{"PPP", "PPP"}, Map.of('P', planks), Map.of());
        shaped("overgrown_willow_pressure_plate", items.customSiftPlaceable("overgrown_willow_pressure_plate", 1),
                new String[]{"PP"}, Map.of('P', planks), Map.of());
        shaped("overgrown_willow_button", items.customSiftPlaceable("overgrown_willow_button", 1),
                new String[]{"P"}, Map.of('P', planks), Map.of());
        shaped("overgrown_willow_sign", items.customSiftPlaceable("overgrown_willow_sign", 3),
                new String[]{"PPP", "PPP", " S "}, Map.of('P', planks), Map.of('S', Material.STICK));
        shaped("overgrown_willow_hanging_sign", items.customSiftPlaceable("overgrown_willow_hanging_sign", 6),
                new String[]{"C C", "LLL", "LLL"}, Map.of('L', strippedLog), Map.of('C', Material.CHAIN));
        shaped("overgrown_willow_shelf", items.customSiftPlaceable("overgrown_willow_shelf", 1),
                new String[]{"PPP", " S "}, Map.of('P', planks), Map.of('S', Material.STICK));
        shaped("overgrown_willow_boat", items.customSiftItem("overgrown_willow_boat", 1),
                new String[]{"P P", "PPP"}, Map.of('P', planks), Map.of());
        shaped("overgrown_willow_chest_boat", items.customSiftItem("overgrown_willow_chest_boat", 1),
                new String[]{"C", "B"},
                Map.of('B', items.customSiftItem("overgrown_willow_boat", 1)),
                Map.of('C', Material.CHEST));
    }

    private void registerPotatoRecipes() {
        ItemStack log = items.potatoPlaceable("potato_log", 1);
        ItemStack strippedLog = items.potatoPlaceable("potato_stripped_log", 1);
        ItemStack wood = items.potatoPlaceable("potato_wood", 1);
        ItemStack strippedWood = items.potatoPlaceable("potato_stripped_wood", 1);
        ItemStack planks = items.potatoPlaceable("potato_planks", 1);

        shaped("potato_planks_from_log", items.potatoPlaceable("potato_planks", 4),
                new String[]{"L"}, Map.of('L', log), Map.of());
        shaped("potato_planks_from_stripped_log", items.potatoPlaceable("potato_planks", 4),
                new String[]{"L"}, Map.of('L', strippedLog), Map.of());
        shaped("potato_wood", items.potatoPlaceable("potato_wood", 3),
                new String[]{"LL", "LL"}, Map.of('L', log), Map.of());
        shaped("potato_stripped_wood", items.potatoPlaceable("potato_stripped_wood", 3),
                new String[]{"LL", "LL"}, Map.of('L', strippedLog), Map.of());
        shaped("potato_planks_from_wood", items.potatoPlaceable("potato_planks", 4),
                new String[]{"L"}, Map.of('L', wood), Map.of());
        shaped("potato_planks_from_stripped_wood", items.potatoPlaceable("potato_planks", 4),
                new String[]{"L"}, Map.of('L', strippedWood), Map.of());
        shaped("potato_stairs", items.potatoPlaceable("potato_stairs", 4),
                new String[]{"P  ", "PP ", "PPP"}, Map.of('P', planks), Map.of());
        shaped("potato_slab", items.potatoPlaceable("potato_slab", 6),
                new String[]{"PPP"}, Map.of('P', planks), Map.of());
        shaped("potato_fence", items.potatoPlaceable("potato_fence", 3),
                new String[]{"PSP", "PSP"}, Map.of('P', planks), Map.of('S', Material.STICK));
        shaped("potato_fence_gate", items.potatoPlaceable("potato_fence_gate", 1),
                new String[]{"SPS", "SPS"}, Map.of('P', planks), Map.of('S', Material.STICK));
        shaped("potato_door", items.potatoPlaceable("potato_door", 3),
                new String[]{"PP", "PP", "PP"}, Map.of('P', planks), Map.of());
        shaped("potato_trapdoor", items.potatoPlaceable("potato_trapdoor", 2),
                new String[]{"PPP", "PPP"}, Map.of('P', planks), Map.of());
        shaped("potato_button", items.potatoPlaceable("potato_button", 1),
                new String[]{"P"}, Map.of('P', planks), Map.of());
        shaped("potato_pressure_plate", items.potatoPlaceable("potato_pressure_plate", 1),
                new String[]{"PP"}, Map.of('P', planks), Map.of());

        shaped("potato_baked_bricks", items.potatoPlaceable("potato_baked_potato_bricks", 4),
                new String[]{"TT", "TT"}, Map.of('T', items.potatoPlaceable("potato_taterstone", 1)), Map.of());
        shapeless("potato_poison_path", items.potatoPlaceable("potato_poison_path", 1),
                new ItemStack(Material.POISONOUS_POTATO), items.potatoPlaceable("potato_path", 1));
        shaped("potato_poisonous_block", items.potatoPlaceable("potato_block", 1),
                new String[]{"PPP", "PPP", "PPP"}, Map.of(), Map.of('P', Material.POISONOUS_POTATO));
        shaped("potato_compressed_block", items.potatoPlaceable("potato_compressed_block", 1),
                new String[]{"PPP", "PPP", "PPP"}, Map.of('P', items.potatoPlaceable("potato_block", 1)), Map.of());
        shaped("potato_double_compressed_block", items.potatoPlaceable("potato_double_compressed_block", 1),
                new String[]{"PPP", "PPP", "PPP"}, Map.of('P', items.potatoPlaceable("potato_compressed_block", 1)), Map.of());
        shaped("potato_triple_compressed_block", items.potatoPlaceable("potato_triple_compressed_block", 1),
                new String[]{"PPP", "PPP", "PPP"}, Map.of('P', items.potatoPlaceable("potato_double_compressed_block", 1)), Map.of());
        shaped("potato_quadruple_compressed_block", items.potatoPlaceable("potato_quadruple_compressed_block", 1),
                new String[]{"PPP", "PPP", "PPP"}, Map.of('P', items.potatoPlaceable("potato_triple_compressed_block", 1)), Map.of());
        shapeless("potato_from_compressed", new ItemStack(Material.POISONOUS_POTATO, 9), items.potatoPlaceable("potato_block", 1));
        shapeless("potato_from_compressed_2", items.potatoPlaceable("potato_block", 9), items.potatoPlaceable("potato_compressed_block", 1));
        shapeless("potato_from_compressed_3", items.potatoPlaceable("potato_compressed_block", 9), items.potatoPlaceable("potato_double_compressed_block", 1));
        shapeless("potato_from_compressed_4", items.potatoPlaceable("potato_double_compressed_block", 9), items.potatoPlaceable("potato_triple_compressed_block", 1));
        shapeless("potato_from_compressed_5", items.potatoPlaceable("potato_triple_compressed_block", 9), items.potatoPlaceable("potato_quadruple_compressed_block", 1));

        shaped("potato_eye", items.potatoEye(), new String[]{" P ", "PEP", " P "},
                Map.of(), Map.of('P', Material.POISONOUS_POTATO, 'E', Material.ENDER_EYE));
        shaped("potato_peeler", items.potatoPeeler(), new String[]{"II", " S"},
                Map.of(), Map.of('I', Material.IRON_INGOT, 'S', Material.STICK));
        shaped("potato_pedestal", items.potatoPlaceable("potato_pedestal", 1),
                new String[]{"TTT", "T T", "TTT"}, Map.of('T', items.potatoPlaceable("potato_taterstone", 1)), Map.of());
        shaped("potato_battery", items.potatoPlaceable("potato_battery", 1),
                new String[]{" R ", "RGR", " R "}, Map.of(), Map.of('R', Material.REDSTONE, 'G', Material.GOLD_INGOT));
        shaped("potato_frying_table", items.potatoPlaceable("potato_frying_table", 1),
                new String[]{"BBB", "BFB", "III"}, Map.of('B', items.potatoPlaceable("potato_baked_potato_bricks", 1)), Map.of('F', Material.FURNACE, 'I', Material.IRON_INGOT));
        shaped("potato_refinery", items.potatoPlaceable("potato_refinery", 1),
                new String[]{" I ", "TBT", "III"}, Map.of('T', items.potatoPlaceable("potato_taterstone", 1)), Map.of('I', Material.IRON_INGOT, 'B', Material.BLAZE_ROD));
        shaped("potato_hash_browns", items.hashBrowns(2), new String[]{"PK", "PK"},
                Map.of(), Map.of('P', Material.POTATO, 'K', Material.DRIED_KELP));
        shaped("poisonous_mashed_potato", items.poisonousMashedPotato(), new String[]{"PPP", " K "},
                Map.of(), Map.of('P', Material.POISONOUS_POTATO, 'K', Material.DRIED_KELP));
        shapeless("potato_oil", items.potatoOil(false), new ItemStack(Material.POTATO), new ItemStack(Material.GLASS_BOTTLE));
        shapeless("poisonous_potato_oil", items.potatoOil(true), new ItemStack(Material.POISONOUS_POTATO), new ItemStack(Material.GLASS_BOTTLE));
    }

    private void dye(String recipeName, String plantType, Material dye) {
        shapeless(recipeName, new ItemStack(dye, 2), items.customSiftPlaceable(plantType, 1));
    }

    private void shapeless(String name, ItemStack result, ItemStack first, ItemStack second) {
        NamespacedKey key = key(name);
        ShapelessRecipe recipe = new ShapelessRecipe(key, result);
        recipe.addIngredient(new RecipeChoice.ExactChoice(first));
        recipe.addIngredient(new RecipeChoice.ExactChoice(second));
        register(key, recipe);
    }

    private void shaped(String name, ItemStack result, String[] shape,
                        Map<Character, ItemStack> exactItems, Map<Character, Material> vanillaItems) {
        NamespacedKey key = key(name);
        ShapedRecipe recipe = new ShapedRecipe(key, result);
        recipe.shape(shape);
        exactItems.forEach((symbol, ingredient) -> recipe.setIngredient(symbol, new RecipeChoice.ExactChoice(ingredient)));
        vanillaItems.forEach(recipe::setIngredient);
        register(key, recipe);
    }

    private void shapeless(String name, ItemStack result, ItemStack exactIngredient) {
        NamespacedKey key = key(name);
        ShapelessRecipe recipe = new ShapelessRecipe(key, result);
        recipe.addIngredient(new RecipeChoice.ExactChoice(exactIngredient));
        register(key, recipe);
    }

    private NamespacedKey key(String value) { return new NamespacedKey(plugin, value); }

    private void register(NamespacedKey key, org.bukkit.inventory.Recipe recipe) {
        Bukkit.addRecipe(recipe);
        registeredKeys.add(key);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) { discover(event.getPlayer()); }

    private void discover(Player player) {
        for (NamespacedKey key : registeredKeys) player.discoverRecipe(key);
    }

    public void unregister() {
        for (NamespacedKey key : registeredKeys) Bukkit.removeRecipe(key);
        registeredKeys.clear();
    }
}
