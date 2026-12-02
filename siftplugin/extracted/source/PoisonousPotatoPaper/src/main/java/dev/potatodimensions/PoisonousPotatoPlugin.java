package dev.potatodimensions;

import dev.potatodimensions.boss.LukesMomBossService;
import dev.potatodimensions.command.AdminCommand;
import dev.potatodimensions.command.ConfigValidator;
import dev.potatodimensions.command.DimensionCommand;
import dev.potatodimensions.dimension.DimensionWorlds;
import dev.potatodimensions.item.CustomItems;
import dev.potatodimensions.item.FoodListener;
import dev.potatodimensions.item.ItemsAdderBridge;
import dev.potatodimensions.item.RecipeRegistry;
import dev.potatodimensions.structure.AncientCityRestaurantService;
import dev.potatodimensions.structure.SiteRegistry;
import dev.potatodimensions.sift.SiftAdventureService;
import dev.potatodimensions.sift.SiftMaterialService;
import dev.potatodimensions.sift.SiftProgressionService;
import dev.potatodimensions.potato.PotatoDimensionService;
import dev.potatodimensions.travel.TravelService;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.util.logging.Level;

public final class PoisonousPotatoPlugin extends JavaPlugin {
    private SiteRegistry sites;
    private CustomItems items;
    private RecipeRegistry recipes;
    private ItemsAdderBridge itemsAdder;
    private DimensionWorlds dimensions;
    private TravelService travel;
    private AncientCityRestaurantService restaurants;
    private LukesMomBossService bossService;
    private SiftAdventureService siftService;
    private SiftMaterialService siftMaterials;
    private SiftProgressionService siftProgression;
    private PotatoDimensionService potatoService;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        ConfigValidator.validate(this);

        sites = new SiteRegistry(this);
        sites.load();
        items = new CustomItems(this);
        itemsAdder = new ItemsAdderBridge(this);
        items.setItemsAdderBridge(itemsAdder);
        recipes = new RecipeRegistry(this, items);
        dimensions = new DimensionWorlds(this);
        try {
            dimensions.loadOrCreate();
        } catch (RuntimeException ex) {
            getLogger().log(Level.SEVERE, "Could not load the two adventure worlds. Travel commands will be unavailable.", ex);
        }
        travel = new TravelService(this, dimensions);
        siftProgression = new SiftProgressionService(this, dimensions);
        siftProgression.installDatapack();
        try {
            restaurants = new AncientCityRestaurantService(this, sites);
        } catch (IOException ex) {
            getLogger().log(Level.SEVERE, "McDonald's structure resource could not be loaded. The restaurant feature is disabled.", ex);
        }
        bossService = new LukesMomBossService(this, sites, items);
        siftService = new SiftAdventureService(this, dimensions, items, siftProgression);
        siftMaterials = new SiftMaterialService(this, dimensions, items);
        potatoService = new PotatoDimensionService(this, dimensions, travel, items);

        recipes.register();
        getServer().getPluginManager().registerEvents(recipes, this);
        itemsAdder.initialize(() -> {
            // ItemsAdder loads content asynchronously (and can reload it with /iareload).
            // Re-register recipes after its registry is ready so recipe results use IA stacks.
            if (recipes != null) recipes.register();
            if (potatoService != null) {
                potatoService.refreshLoadedChunksForItemsAdder();
                potatoService.refreshLoadedOverworldPedestals();
                potatoService.refreshLoadedEntitiesForItemsAdder();
            }
            if (siftService != null) {
                siftService.refreshLoadedChunksForItemsAdder();
                siftService.refreshLoadedEntitiesForItemsAdder();
            }
        });
        if (restaurants != null) getServer().getPluginManager().registerEvents(restaurants, this);
        getServer().getPluginManager().registerEvents(bossService, this);
        getServer().getPluginManager().registerEvents(new FoodListener(this, items, bossService), this);
        getServer().getPluginManager().registerEvents(siftService, this);
        getServer().getPluginManager().registerEvents(siftMaterials, this);
        getServer().getPluginManager().registerEvents(potatoService, this);
        siftService.start();
        potatoService.start();
        potatoService.scanLoadedOverworldChunks();
        bossService.recoverPendingEncounters();

        AdminCommand admin = new AdminCommand(this);
        if (getCommand("pp") != null) {
            getCommand("pp").setExecutor(admin);
            getCommand("pp").setTabCompleter(admin);
        }
        registerDimensionCommand("potato");
        registerDimensionCommand("sift");

        if (restaurants != null) {
            restaurants.resumeIncompleteSites();
            // Inspect already loaded chunks so existing Ancient Cities are eligible without forcing new generation.
            Bukkit.getScheduler().runTask(this, () -> {
                World overworld = Bukkit.getWorld(getConfig().getString("mcdonalds.overworld-name", "world"));
                if (overworld == null) {
                    getLogger().warning("Configured Overworld '" + getConfig().getString("mcdonalds.overworld-name", "world")
                            + "' is not loaded; McDonald's site discovery is paused until it is available.");
                    return;
                }
                for (org.bukkit.Chunk chunk : overworld.getLoadedChunks()) restaurants.scanChunk(chunk);
            });
        }
        getLogger().info("PoisonousPotato enabled. Restaurant placement is capped at three Ancient Cities within 5,000 blocks of Overworld spawn.");
        getLogger().info("Poisonous Potato Isles: floating islands, five biome regions, Potato villages, Mineshafts, Ruined Portatols, Colosseums, Potato mobs and the ten-phase Mega Spud are enabled for new chunks.");
        getLogger().info("Mielon's The Sift Paper adaptation: 10 biome regions, expanded flora, Soulshale variants, ore veins, tides, Ichor and adventure progression are enabled for new chunks.");
    }

    private void registerDimensionCommand(String label) {
        DimensionCommand executor = new DimensionCommand(dimensions, travel, label, siftService, potatoService);
        if (getCommand(label) != null) {
            getCommand(label).setExecutor(executor);
            getCommand(label).setTabCompleter(executor);
        }
    }

    @Override
    public void onDisable() {
        if (travel != null) travel.safelyReturnOnlinePlayers();
        if (restaurants != null) restaurants.shutdown();
        if (bossService != null) bossService.shutdown();
        if (siftService != null) siftService.shutdown();
        if (potatoService != null) potatoService.shutdown();
        if (siftMaterials != null) siftMaterials.save();
        if (recipes != null) recipes.unregister();
        if (sites != null) sites.save();
        for (World world : Bukkit.getWorlds()) {
            try {
                world.removePluginChunkTickets(this);
            } catch (RuntimeException ignored) {
                // Server shutdown may already be tearing down world chunk providers.
            }
        }
    }

    public void reloadPluginConfig() {
        reloadConfig();
        ConfigValidator.validate(this);
        if (recipes != null) recipes.register();
    }

    public SiteRegistry sites() { return sites; }
    public CustomItems items() { return items; }
    public ItemsAdderBridge itemsAdder() { return itemsAdder; }
    public DimensionWorlds dimensions() { return dimensions; }
    public AncientCityRestaurantService restaurants() { return restaurants; }
    public TravelService travel() { return travel; }
    public SiftAdventureService sift() { return siftService; }
    public PotatoDimensionService potato() { return potatoService; }
}
