package dev.potatodimensions.item;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Locale;
import java.util.logging.Level;

/**
 * Optional ItemsAdder 4 bridge. Reflection keeps ItemsAdder a soft dependency, so the core
 * plugin still loads on servers that do not install ItemsAdder. The API calls mirror the
 * official CustomStack, CustomBlock and CustomEntity APIs.
 */
public final class ItemsAdderBridge {
    private static final String API = "dev.lone.itemsadder.api.";
    private static final String LOAD_EVENT = API + "Events.ItemsAdderLoadDataEvent";

    private final JavaPlugin plugin;
    private final String namespace;
    private volatile boolean installed;
    private volatile boolean ready;
    private Class<?> customStackClass;
    private Class<?> customBlockClass;
    private Class<?> customEntityClass;
    private Runnable readyCallback = () -> { };

    public ItemsAdderBridge(JavaPlugin plugin) {
        this.plugin = plugin;
        this.namespace = plugin.getConfig().getString("itemsadder.namespace", "poisonouspotato")
                .toLowerCase(Locale.ROOT).trim();
    }

    /**
     * Hooks ItemsAdder's async data reload event. If this plugin enables after the first IA
     * load event, a delayed registry probe catches the already-loaded state.
     */
    @SuppressWarnings("unchecked")
    public void initialize(Runnable onReady) {
        this.readyCallback = onReady == null ? () -> { } : onReady;
        if (!plugin.getConfig().getBoolean("itemsadder.enabled", true)) {
            plugin.getLogger().info("ItemsAdder integration is disabled in config; using Paper fallback items.");
            return;
        }

        Plugin itemsAdder = Bukkit.getPluginManager().getPlugin("ItemsAdder");
        if (itemsAdder == null || !itemsAdder.isEnabled()) {
            plugin.getLogger().info("ItemsAdder was not found. PoisonousPotato will use its Paper fallback items and blocks.");
            return;
        }

        try {
            customStackClass = Class.forName(API + "CustomStack", true, itemsAdder.getClass().getClassLoader());
            customBlockClass = Class.forName(API + "CustomBlock", true, itemsAdder.getClass().getClassLoader());
            customEntityClass = Class.forName(API + "CustomEntity", true, itemsAdder.getClass().getClassLoader());
            installed = true;

            Class<?> loadEvent = Class.forName(LOAD_EVENT, true, itemsAdder.getClass().getClassLoader());
            if (!Event.class.isAssignableFrom(loadEvent)) {
                throw new IllegalStateException("ItemsAdderLoadDataEvent is not a Bukkit Event");
            }
            Listener listener = new Listener() { };
            Bukkit.getPluginManager().registerEvent((Class<? extends Event>) loadEvent, listener,
                    EventPriority.NORMAL,
                    (ignored, event) -> Bukkit.getScheduler().runTask(plugin, this::markReady),
                    plugin, true);

            // ItemsAdder may already have fired ItemsAdderLoadDataEvent because of softdepend
            // startup ordering. Probe a known item after its async loader has had time to run.
            Bukkit.getScheduler().runTaskLater(plugin, this::probeAlreadyLoaded, 40L);
            plugin.getLogger().info("ItemsAdder API detected. Waiting for its custom content registry.");
        } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
            installed = false;
            ready = false;
            plugin.getLogger().log(Level.WARNING,
                    "ItemsAdder is installed but its API could not be initialized. Using Paper fallbacks.", exception);
        }
    }

    private void probeAlreadyLoaded() {
        if (!installed || ready) return;
        try {
            Method isInRegistry = customStackClass.getMethod("isInRegistry", String.class);
            Object exists = isInRegistry.invoke(null, namespaced("potato_eye"));
            if (Boolean.TRUE.equals(exists)) markReady();
            else plugin.getLogger().warning("ItemsAdder is installed but poisonouspotato:potato_eye was not found. "
                    + "Install the generated ItemsAdder content pack, then run /iareload.");
        } catch (ReflectiveOperationException | RuntimeException exception) {
            plugin.getLogger().log(Level.WARNING, "Could not query the ItemsAdder item registry.", exception);
        }
    }

    private void markReady() {
        if (!installed) return;
        ready = true;
        plugin.getLogger().info("ItemsAdder content is ready for namespace '" + namespace + "'. Refreshing plugin recipes.");
        try {
            readyCallback.run();
        } catch (RuntimeException exception) {
            plugin.getLogger().log(Level.WARNING, "Could not refresh recipes after ItemsAdder loaded.", exception);
        }
    }

    /** True when an item or custom block item exists in the loaded ItemsAdder registry. */
    public boolean hasCustomItem(String id) {
        if (!installed || !ready || id == null || id.isBlank()
                || !plugin.getConfig().getBoolean("itemsadder.use-custom-items", true)) return false;
        try {
            Method isInRegistry = customStackClass.getMethod("isInRegistry", String.class);
            return Boolean.TRUE.equals(isInRegistry.invoke(null, namespaced(id)));
        } catch (ReflectiveOperationException | RuntimeException exception) {
            plugin.getLogger().log(Level.FINE, "ItemsAdder registry query failed for " + id, exception);
            return false;
        }
    }

    /** Resolves an ItemsAdder item stack back to its ID in this plugin namespace. */
    public String customItemId(ItemStack stack) {
        if (!installed || !ready || stack == null || stack.getType().isAir()
                || !plugin.getConfig().getBoolean("itemsadder.use-custom-items", true)) return null;
        try {
            Object wrapper = customStackClass.getMethod("byItemStack", ItemStack.class).invoke(null, stack);
            if (wrapper == null) return null;
            Object value = wrapper.getClass().getMethod("getNamespacedID").invoke(wrapper);
            if (!(value instanceof String namespacedId)) return null;
            String prefix = namespace + ":";
            return namespacedId.startsWith(prefix) ? namespacedId.substring(prefix.length()) : null;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return null;
        }
    }

    /** Returns a fresh ItemsAdder stack when that ID is registered, otherwise null. */
    public ItemStack customItem(String id) {
        if (!installed || !ready || !plugin.getConfig().getBoolean("itemsadder.use-custom-items", true)) return null;
        try {
            Object customStack = customStackClass.getMethod("getInstance", String.class).invoke(null, namespaced(id));
            if (customStack == null) return null;
            Object stack = customStack.getClass().getMethod("getItemStack").invoke(customStack);
            return stack instanceof ItemStack item ? item.clone() : null;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            plugin.getLogger().log(Level.FINE, "ItemsAdder item lookup failed for " + id, exception);
            return null;
        }
    }

    /** Places a registered ItemsAdder block at a generated or plugin-managed location. */
    public boolean placeCustomBlock(String id, Location location) {
        if (!installed || !ready || location == null || !plugin.getConfig().getBoolean("itemsadder.use-custom-blocks", true)) return false;
        try {
            Object customBlock = customBlockClass.getMethod("getInstance", String.class).invoke(null, namespaced(id));
            if (customBlock == null) return false;
            customBlock.getClass().getMethod("place", Location.class).invoke(customBlock, location);
            return true;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            plugin.getLogger().log(Level.FINE, "ItemsAdder block placement failed for " + id, exception);
            return false;
        }
    }

    /** True when a custom block definition exists in this plugin namespace. */
    public boolean hasCustomBlock(String id) {
        if (!installed || !ready || id == null || id.isBlank()
                || !plugin.getConfig().getBoolean("itemsadder.use-custom-blocks", true)) return false;
        try {
            Method isInRegistry = customBlockClass.getMethod("isInRegistry", String.class);
            return Boolean.TRUE.equals(isInRegistry.invoke(null, namespaced(id)));
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return false;
        }
    }

    /** True when the installed ItemsAdder build exposes its entity registry lookup and the ID exists. */
    public boolean hasCustomEntity(String id) {
        if (!installed || !ready || id == null || id.isBlank()
                || !plugin.getConfig().getBoolean("itemsadder.use-custom-entities", true)) return false;
        try {
            Method method = customEntityClass.getMethod("isInRegistry", String.class);
            return Boolean.TRUE.equals(method.invoke(null, namespaced(id)));
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return false;
        }
    }

    /** Returns this plugin namespace's ItemsAdder block path for an already placed block. */
    public String customBlockId(Block block) {
        if (!installed || block == null || !plugin.getConfig().getBoolean("itemsadder.use-custom-blocks", true)) return null;
        try {
            Object result = customBlockClass.getMethod("byAlreadyPlaced", Block.class).invoke(null, block);
            if (result == null) return null;
            Object namespacedId = result.getClass().getMethod("getNamespacedID").invoke(result);
            if (!(namespacedId instanceof String value)) return null;
            String prefix = namespace + ":";
            return value.startsWith(prefix) ? value.substring(prefix.length()) : null;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return null;
        }
    }

    /** Removes ItemsAdder's custom-block registry entry before a plugin transforms that block. */
    public boolean removeCustomBlock(Location location) {
        if (!installed || location == null || !plugin.getConfig().getBoolean("itemsadder.use-custom-blocks", true)) return false;
        try {
            Method remove = customBlockClass.getMethod("remove", Location.class);
            Object result = remove.invoke(null, location);
            return !(result instanceof Boolean value) || value;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            plugin.getLogger().log(Level.FINE, "ItemsAdder block removal failed", exception);
            return false;
        }
    }

    /** True when an already placed Bukkit block is owned by ItemsAdder. */
    public boolean isCustomBlock(Block block) {
        if (!installed || block == null || !plugin.getConfig().getBoolean("itemsadder.use-custom-blocks", true)) return false;
        try {
            Object result = customBlockClass.getMethod("byAlreadyPlaced", Block.class).invoke(null, block);
            return result != null;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return false;
        }
    }

    /** Returns the custom entity path in our namespace when an entity is already converted. */
    public String customEntityId(LivingEntity entity) {
        if (!installed || entity == null || !plugin.getConfig().getBoolean("itemsadder.use-custom-entities", true)) return null;
        try {
            Method byAlreadySpawned = customEntityClass.getMethod("byAlreadySpawned", org.bukkit.entity.Entity.class);
            Object wrapper = byAlreadySpawned.invoke(null, entity);
            if (wrapper == null) return null;
            Object value = wrapper.getClass().getMethod("getNamespacedID").invoke(wrapper);
            if (!(value instanceof String namespacedId)) return null;
            String prefix = namespace + ":";
            return namespacedId.startsWith(prefix) ? namespacedId.substring(prefix.length()) : null;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return null;
        }
    }

    /**
     * Best-effort compatibility hook for ItemsAdder builds that expose a convert-existing-entity
     * method. The public Java API examples currently document spawn and byAlreadySpawned, not
     * convert; this returns false safely when that optional method is absent.
     */
    public boolean convertEntity(String id, LivingEntity entity) {
        if (!installed || !ready || entity == null
                || !plugin.getConfig().getBoolean("itemsadder.use-custom-entities", true)) return false;
        String namespacedId = namespaced(id);
        try {
            Object inRegistry = customEntityClass.getMethod("isInRegistry", String.class).invoke(null, namespacedId);
            if (!Boolean.TRUE.equals(inRegistry)) return false;
            for (Method method : customEntityClass.getMethods()) {
                if (!method.getName().equals("convert") || !Modifier.isStatic(method.getModifiers())) continue;
                Class<?>[] parameters = method.getParameterTypes();
                if (parameters.length == 2 && parameters[0] == String.class
                        && parameters[1].isAssignableFrom(entity.getClass())) {
                    Object result = method.invoke(null, namespacedId, entity);
                    if (result != null) return true;
                    // Some API builds expose a void conversion method. Confirm the conversion
                    // through the public lookup API instead of interpreting its void return as failure.
                    Method lookup = customEntityClass.getMethod("byAlreadySpawned", org.bukkit.entity.Entity.class);
                    return lookup.invoke(null, entity) != null;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException exception) {
            plugin.getLogger().log(Level.FINE, "ItemsAdder entity conversion failed for " + id, exception);
        }
        return false;
    }

    public String status() {
        if (!plugin.getConfig().getBoolean("itemsadder.enabled", true)) return "disabled in config";
        if (!installed) return "not installed (Paper fallbacks active)";
        if (!ready) return "installed; waiting for content registry";
        return "loaded; namespace=" + namespace;
    }

    public boolean isInstalled() { return installed; }
    public boolean isReady() { return ready; }
    public String namespace() { return namespace; }

    private String namespaced(String id) {
        return id != null && id.contains(":") ? id : namespace + ":" + id;
    }
}
