# PoisonousPotato 1.7.0 — McDonald's, Luke's Mom, Poisonous Potato Isles, and Mielon's The Sift adaptation

## Current build status

This repository contains the source implementation and resources. The McDonald's Litematic conversion and Java structure-reader path have been tested independently, and the YAML files have been parsed successfully. **The full Gradle/Paper build and in-server integration tests have not been run in this environment**, because it does not have JDK 25, Gradle 9.2.1, or the Paper API artifact installed and cannot download dependencies. No compiled JAR is included. ItemsAdder is an optional soft dependency; see `itemsadder-content/ITEMSADDER_RESOURCEPACK_REPORT.md` for the custom-content package and remaining artist asset work. Treat the Paper-facing Java as source pending a real Paper 26.1.2 build and server test; do not install it until `gradle clean build` succeeds.

This folder contains the **Java source project** for a Paper plugin. It implements the uploaded McDonald's Litematic as a naturally selected Ancient City structure, the restaurant burger encounter with Luke's Mom, custom foods and recipes, and persistent player travel between two separately saved Paper worlds. Poisonous Potato Isles now uses a custom floating-island generator, five region identities, Potato vegetation, landmarks, creatures, the Mega Spud encounter and a pedestal-activated portal loop. The Sift is a Paper adaptation inspired by Mielon's The Sift 2.0: procedural surface/cave regions, Siftslate and Soulshale block analogues, Ichor, tides, landmarks, Sculkers' Lair, Sifters, Blubs, Nuzzles, Slabbers, Singers, Echo Golems, Dark Sniffers and the Monarch encounter.

## 1. Exact build target

| Component | Pinned version |
|---|---|
| Minecraft | 26.1.2 |
| Server | Paper 26.1.2 |
| Paper API dependency | `io.papermc.paper:paper-api:26.1.2.build.74-stable` |
| Java toolchain / runtime | Java 25 |
| Java bytecode release | 25 |
| Gradle | 9.2.1 |
| Plugin version | 1.7.0 |

The plugin uses `plugin.yml` and stable Bukkit/Paper APIs; it does not import NMS or CraftBukkit internals. Its one Paper-specific structure hook is `AsyncStructureSpawnEvent`. This notification may run away from the main thread and is treated as metadata only: the handler copies the bounding-box coordinates and schedules all world access onto the server thread. It never loads or edits the event's origin chunk from the event callback.

Paper API references:

- [Paper project setup](https://docs.papermc.io/paper/dev/project-setup/)
- [AsyncStructureSpawnEvent](https://jd.papermc.io/paper/26.1.2/org/bukkit/event/world/AsyncStructureSpawnEvent.html)
- [GeneratedStructure and its bounding box](https://jd.papermc.io/paper/26.1.2/org/bukkit/generator/structure/GeneratedStructure.html)
- [Chunk#getStructures](https://jd.papermc.io/paper/26.1.2/org/bukkit/Chunk.html)

## 2. McDonald's structure placement

The original user-supplied file is included unchanged:

```text
src/main/resources/structures/McDonalds-from-abfielder.litematic
```

The plugin also bundles a compact binary resource made from the same file:

```text
src/main/resources/structures/mcdonalds.ppstruct.gz
```

The uploaded Litematic was inspected and converted with these verified properties:

| Property | Value |
|---|---:|
| Region | `McDonalds` |
| Dimensions | 32 × 12 × 38 blocks |
| Palette entries | 54 |
| Non-air blocks | 2,606 |
| Sign block entities | 8 |
| Decorative entities | 29 item frames / paintings |
| Furnace tile entities | 4, empty inventories |
| Brewing-stand tile entities | 2, empty inventories |

The block palette and all block positions are retained, including air positions. The sign text is restored, and item frames / paintings are recreated using vanilla materials and vanilla painting variants. There is no resource-pack requirement. The supplied furnaces and brewing stands have empty item inventories in the source file, so their blocks are reproduced without inventing contents.

### Hard placement rules

1. Only natural `minecraft:ancient_city` structures in the configured main Overworld are eligible.
2. The Ancient City's bounding-box center must be no more than **5,000 blocks horizontally** from the Overworld's current world spawn (Euclidean X/Z distance).
3. The plugin can reserve no more than **three** distinct Ancient City bounding boxes. It does not place a restaurant in every Ancient City.
4. The restaurant's complete 32×12×38 volume must fit inside the city's horizontal bounds and the selected vertical position must remain below Y=0.
5. The restaurant is centered within the city's X/Z bounding box and vertically centered in its bounds, clamped so its highest block remains underground.
6. The plugin writes the Litematic's block states in batches over multiple server ticks. It requests the footprint chunks through Paper's asynchronous chunk API and temporarily holds plugin chunk tickets during placement.
7. A persistent `sites.yml` registry stores the city key, world UUID, bounding box, anchor, Y coordinate, placement cursor, state, and boss UUID. It is saved through a temporary file and atomic move where supported.

**Important placement behavior:** the Litematic contains air. Those air positions are written too, so the plugin clears the structure's own 32×12×38 footprint. The build can replace blocks or part of the Ancient City inside that footprint. The current implementation does not run a full collision/cavity scan or restore the Ancient City blocks it replaces. It does preserve everything outside the selected footprint.

### How the three-site limit is filled

“Three” is a hard maximum, not a guarantee that every seed will immediately have three suitable cities. The plugin discovers newly generated Ancient Cities through Paper's structure-spawn notification. It can also discover saved Ancient Cities when their existing chunks load, when already-loaded chunks are scanned at startup, or when an administrator runs `/pp scan`.

It does **not** force-generate or pre-scan every chunk in the 5,000-block radius. Therefore a fresh server/world may show zero, one, or two sites until enough eligible Ancient Cities have actually been generated or loaded. A city is skipped if its bounding box is too small or it cannot contain the structure below Y=0. Failed chunk preparation before placement releases the reservation; a placement interrupted after writing blocks remains persisted as `PLACING` and retries rather than quietly reserving a fourth location.

The event's city bounding box is the identity key, so a single Ancient City intersecting many chunks cannot consume multiple slots. Command-placed/custom structure types and structures in other worlds are not considered.

## 3. Kitchen stock and Luke's Mom

After a structure finishes placing, the plugin creates a tagged barrel at structure-relative coordinate `(20, 1, 13)`. The source Litematic has air at this coordinate, above a chiseled-quartz floor block. The kitchen barrel contains:

- One site-bound **McDonald's Burger** (`COOKED_BEEF`).
- Four **Potato Fries** (`BAKED_POTATO`).

Each burger stores its restaurant site ID using `PersistentDataContainer`; names and lore are not used as an identity check. The barrel itself is also tagged with the site ID, so a restart or a partial finalization does not refill the same barrel and duplicate its burger.

Eating a valid burger starts one Luke's Mom encounter for that restaurant. The custom boss is currently implemented as a persistent, named, glowing **Ravager stand-in** with configurable health, attack damage, follow range, and a boss bar. This gives it combat behavior without NMS, but it is not a newly registered entity type or custom model. On death it drops **Luke's Mom's Leftovers** and the site becomes `DEFEATED`.

The burger activation uses a persisted transaction. At high event priority the site is changed to `BOSS_PENDING` and saved before vanilla consumes the burger. At `MONITOR`, a cancelled event rolls the site back to `READY`; a successful consume schedules the boss commit for the next tick. The `burger-consumed` flag is persisted when that next-tick commit begins. The Ravager receives its site ID in the pre-spawn consumer, then the boss UUID and `BOSS_ACTIVE` state are saved. If the server stops during the commit, startup recovery loads the restaurant chunks and searches for the tagged boss. It either restores `BOSS_ACTIVE`, returns a burger if the saved transaction says consumption completed, or simply rolls back an uncommitted reservation without issuing an extra burger. A hard process crash at the exact boundary between vanilla saving the player's inventory and the plugin saving its transaction marker can still require an administrator to inspect the site and player inventory; Bukkit cannot make those two independent save operations a single atomic transaction.

Only one successful encounter is allowed per site. A copied/duplicated burger for a used site is not consumed and cannot spawn another boss.

## 4. Custom food and recipes

All custom food is based on edible vanilla items and tagged with plugin `PersistentDataContainer` keys.

| Custom item | Vanilla base | Recipe/source | Effect |
|---|---|---|---|
| McDonald's Burger | Cooked Beef | One in each restaurant kitchen barrel; not craftable | Starts Luke's Mom once for that site |
| Potato Fries | Baked Potato | 3 Potatoes + 1 Dried Kelp; crafts 3 | 1 second of Saturation |
| Sift Shake | Honey Bottle | 2 Sugar + 1 Packed Ice + 1 Milk Bucket | Speed I for 45 seconds; vanilla bottle remainder behavior |
| Luke's Mom's Leftovers | Pumpkin Pie | Luke's Mom death drop | Regeneration II for 8 seconds |
| Sift Shard | Amethyst Shard | Legacy cache/reward item | Legacy exploration material |
| Fossil Fragment | Bone | Organic Desert rib fossils and legacy rewards | Exploration material |
| Sift Core | Heart of the Sea | Rare cache loot | Right-click inside The Sift for 30 seconds of Night Vision; 120-second cooldown |
| Sift Compass | Compass | Four tagged Sift Shards around a compass | Right-click inside The Sift to bind to its entrance |
| Charoite | Amethyst Shard | Charoite ore analogues and caches | Enchanting-table upgrade interaction |
| Siftite Nugget / Ingot | Gold Nugget / Netherite Ingot | Rare Siftite veins; nine nuggets craft an ingot | Netherite smithing upgrade ingredient |
| Siftite Upgrade Template | Netherite Upgrade Template | Abandoned Portal loot | Unlocks the Siftite smithing upgrade |
| Soul Absorption I / II | Enchanted Book | Sift crafting recipes and caches | Applied to a chestplate for Ichor protection |
| Ichor Bottle / Bucket | Honey Bottle / Water Bucket | Bottle or bucket marked Ichor sources | Ichor effects; bucket can place pools and fill cauldrons |
| Blubby Berries | Sweet Berries | Mature Overgrown Forest berry bushes | Used to tame Blubs |
| Sifter Hide / Cap | Rabbit Hide / Leather Helmet | Sifter drops; craft five hides into a cap | Disguises the wearer from unprovoked Sifters |
| Monarch Membrane / Upgrade Template | Phantom Membrane / Netherite Upgrade Template | Monarch drop / Sculkers' Lair loot | Smith together with Elytra to create Monarch Elytra |
| Rift Music Disc | Music Disc | Abandoned Portal cache or Singer barter | Vanilla disc sound stand-in for the mod's disc |

The custom recipes are namespaced to this plugin and automatically discovered for players when they join. The burger intentionally has no recipe: it is the site-specific one-time boss key, not a renewable crafting output. It only activates within the restaurant footprint (same world, within 26 blocks horizontally and 16 vertically of the building center); eating it elsewhere is cancelled so it cannot summon Luke's Mom remotely.

## 5. Separate worlds, The Sift, and persistent travel

The plugin creates/loads two distinct, separately saved Paper worlds:

| Label | Default folder | Default seed | Generation |
|---|---|---:|---|
| Poisonous Potato Isles | `world_potato` | `651234` | Custom floating-island `PotatoChunkGenerator` and five-region `PotatoBiomeProvider` |
| The Sift | `world_the_sift` | `982451` | Custom `SiftChunkGenerator` and `SiftBiomeProvider` |

### The Sift world generation

The Sift is a procedural Paper dimension inspired by **Mielon's The Sift 2.0**. The mod's current README describes 10 biomes, Siftslate as the main stone, Ichor Lakes and springs, Soul Canyons, Sniffer Caves, monoliths, cliff arches, sculk formations and abandoned portals. This Paper port uses eight surface-region identities and two cave-biome identities. Deep Soulshale pockets are a material subregion inside the Sniffer Caves, not an extra biome. The plugin recreates terrain and gameplay themes that can be built with Paper; it is not the original Fabric mod.

**Surface region analogues:**

- **Coral Meadow** — pale stone and meadow ground, coral formations and low vegetation.
- **Coral Forest** — dense, mossy woodland with Overgrown Willow-like trees and coral growths.
- **Organic Desert** — sand and sandstone fields with large fossilized rib structures.
- **Corrupted Sift** — blackstone, Siftslate and sculk growths.
- **Ichor-Snowy Peaks** — high ridges with snow/packed-ice surfaces and Ichor springs.
- **Soul Canyons** — eroded red-sandstone ravines, cliff arches and exposed fossils.
- **Ichor Lakes** — clay/calcite terraces with Ichor pools and springs.
- **Overgrown Forest** — rooted soil, moss, hanging roots and dense willow-like trees.

**Underground region analogues:**

- **Sniffer Caves** — lush cave pockets, roots, moss, hanging plants and Sniffer activity; the deepest pockets include Soulshale and sculk formations.
- **Ichor Caves** — dripstone, clay/calcite shelves and Ichor pools/springs.

The generator uses **deepslate as Siftslate** and **polished deepslate as base Soulshale**. It adds biome-specific ground cover, clustered flora, cliff/coral/fossil features, Ichor terraces and cave formations. Overgrown Willow trees use mangrove logs, leaves, roots, propagules and hanging-root/vine curtains. Overgrown Willow logs and wood can be stripped with an axe; the building set includes planks, stairs, slabs, fences/gates, doors/trapdoors, pressure plates, buttons, signs, hanging signs, shelves and tagged mangrove boats/chest boats. The vegetation collection exposes all 16 named plant items from the reference mod: Healthy Sculk, Healthy Sculk Sprouts, Dry Healthy Sculk, Dry Healthy Sculk Sprouts, Dry Healthy Sculk Growth, Siftslate Growth, Overgrown Chard/Fronds/Stalks/Lotus/Hanging Roots, Siftslate Hanging Roots/Stalks, Sunburst Plant, Whisperbloom and Sculkflower. Their natural vanilla-backed materials are harvested as the corresponding tagged item. Ichor Snow uses capped one- or two-layer vanilla Snow block-data patches, matching the reference mod's two-layer limit; this is a material approximation, not a translucent custom block.

The ore field places Siftslate-hosted coal, diamond, emerald, Charoite and Siftite veins. Charoite uses deepslate lapis ore and drops tagged Charoite; Siftite uses rare Ancient Debris and drops tagged Siftite Nuggets, which craft into Siftite Ingots. Charoite and Siftite each have nine-to-one compressed storage blocks and shapeless decompression recipes. The Siftite storage item is backed by Netherite Block, so a placed Siftite block counts as a vanilla beacon pyramid block; Siftite Ingots are backed by Netherite Ingots, so they can be used in the beacon payment slot wherever vanilla accepts Netherite Ingots. Soulshale has tagged base, polished, brick, chiseled, stair, slab and wall variants, represented by polished deepslate and the polished-blackstone family. The Overgrown Willow set is represented by the mangrove wood family, including tagged boats and chest boats.

Because Paper does not register new custom block IDs, items are plugin-tagged vanilla block items. When a player places one, its custom identity is saved by world UUID and block coordinates in `sift-placed-materials.yml`, so breaking it later returns the same named item across restarts. Natural Sift flora and the Siftslate/Soulshale stand-ins also drop their matching tagged items. Plants can be milled into several dye colors; Soulshale variants, Charoite/Siftite storage blocks and the Overgrown Willow wood set (including boats and chest boats) have plugin recipes. The provider maps custom region identities to the closest built-in Bukkit biome. It does not register new biome registry keys, so clients see vanilla biome names/ambience unless a compatible resource pack or mod is added.

**Generated structures:**

1. **Abandoned Camps** with a one-time loot cache.
2. **Ichor Domes** with an Ichor pool and cache.
3. **Soulshale Shelters** and **Soulshale Towers**.
4. **Abandoned Portals** with biome-themed block palettes and a chance to contain the Siftite Upgrade Template and Rift Music Disc.
5. **Sculkers' Lair**, a rare underground chamber with an incomplete Monarch altar, Royal Sculk analogue, Stalkers/Scavengers and a cache containing the Sculkflower and Monarch Upgrade Template.

Caches are filled only at the generated structures' exact chest coordinates and are tagged after first fill. Player-placed chests do not receive structure loot.

### Sift gameplay and progression

- **Tides:** FLOW, ENDURE and THRIVE cycle through the Sift day. Beds work only during ENDURE or thunderstorms. Stalkers and Scavengers become more common during ENDURE.
- **Ichor:** tagged water sources in the Sift can be collected with glass bottles or buckets, poured as a marked pool, and placed into cauldrons. Pointed dripstone over an Ichor source slowly fills a cauldron. Unprotected players take exposure damage and are slowed; Soul Absorption I prevents the damage, while Soul Absorption II turns exposure into Regeneration. Ichor bottles and Ichor Snowballs use the same protection levels.
- **Charoite:** mined from Charoite ore analogues and found in caches. Right-click an enchanting table with Charoite while holding an enchanted item in the offhand to raise eligible existing enchantments by one level (20 XP levels are required). The operation prevents that item from being combined in an anvil as a balancing rule; it is a plugin interaction, not a new enchanting-table slot.
- **Siftite:** rare deep ore drops Siftite Nuggets. Nine nuggets craft an ingot. Use a Siftite Upgrade Template, a tagged Siftite Ingot and Netherite equipment in a smithing table to create tagged Siftite-upgraded gear.
- **Monarch progression:** recover a Sculkflower and place it on the incomplete altar in the Sculkers' Lair. The altar is represented with a Sculk Catalyst for Royal Sculk, Soul Soil for Soul Blocks, polished deepslate for Soulshale Totems and marked water for Ichor. Defeating the Monarch drops a Monarch Membrane. Combine it with an Elytra and the Monarch Upgrade Template in a smithing table; while gliding, sneak for a short lift burst.
- **Creatures:** tagged vanilla stand-ins recreate Sifters (Seedling/Husk, Nester/Cave Spider and Pollinator/Bee), Blubs (Rabbit), Nuzzles (Sheep), Slabbers (Slime), Singers (Nitwit Villager), Echo Golems (Iron Golem), Dark Sniffers and the Monarch (Phantom). The behaviours now include Sifter disguise, poison/slow/darkness attacks, Pollinator drool projectiles, Nester leaps, Blub berry-foraging and stacking, three-berry Blub bonding, companion following/defence, Nuzzle dyeing/shearing/breeding, Slabber breeding and growth, Singer Soul Block barter, Echo Golem bonding/defence/Soul Block gifts, Dark Sniffer pull aura and three Monarch health phases with a final pulse attack. Creature drops are tagged Sift materials/meats. These are gameplay behaviours attached to vanilla entity types, not new registered entities or original models.
- **Progression:** 21 tracked Sift advancements are installed as a companion datapack and backed by player persistent data. Milestones include entering the Sift, meeting/trading with Singers, bonding companions, disguising from Sifters, collecting eight different flora, discovering the Sculkers' Lair and all five landmark types, mining Siftite, drinking Ichor, upgrading equipment and defeating/using the Monarch. Use `/sift progress` to review every milestone. The datapack is copied to the primary world's `datapacks/poisonouspotato_sift` folder on startup; enable it with `/datapack enable file/poisonouspotato_sift` and then run `/reload` or restart once. PDC progress is saved even before native advancement toasts are enabled.
- **Explorer Maps:** `/sift map camp` and `/sift map lair` create actual filled maps centered on the nearest generated matching landmark. Holding the map shows a short compass/distance direction; right-click still opens the regular filled map. Structure caches and player survey progress persist across restarts.
- **Ancient City melody portal:** in an Overworld Ancient City, use a Goat Horn below Y=0 near the reinforced-deepslate center. The plugin awakens a Singer and lays out eight reinforced-deepslate pads as a stand-in for Sonorous Deepslate. Place one Note Block on each pad. Right-click a pad to cycle its pitch through the eight notes; left-click to play it. Play the notes in this order: **1 → 3 → 7 → 6 → 5 → 2 → 4 → 8**. Completing the melody creates paired, permanent End Gateway blocks linking the Ancient City to The Sift. `/sift enter` and `/sift exit` remain available as command-based travel/fallback.
- **Natural Rifts:** after at least five cumulative minutes spent in The Sift, the plugin checks every three minutes for a natural Rift, with a one-in-three chance per check. A successful event creates paired Overworld/Sift End Gateways that remain for five minutes, then collapse. The gateways use vanilla End Gateway entity transport rather than a custom portal renderer.
- **Mini Rift:** if a player dies in The Sift, any Siftite-upgraded Netherite equipment in their death drops is temporarily held in their persistent player data and returned after respawn. Other dropped items follow normal death rules.

**Important Paper limitations:** these are approximations built from vanilla blocks, items, biomes and entity types with plugin metadata. They do not have the mod's custom textures/models, exact mob AI/animations, unique registered biome IDs, custom sky renderer, original music or sounds. The portal's Sonorous Deepslate pads are reinforced-deepslate stand-ins, the Singer is a tagged villager, and the portal endpoints are vanilla End Gateways. The generator affects new chunks only.

**Existing world folder warning:** Paper does not retroactively regenerate chunks already saved in `world_the_sift`. On an existing server, old chunks keep their previous terrain while newly generated chunks use the Sift generator. For a fully consistent new Sift map, stop the server and make a backup of the existing `world_the_sift` folder before moving/renaming it out of the server's world folders. The plugin never deletes existing world data.

### Poisonous Potato Isles world generation and gameplay

Poisonous Potato Isles is a separate, custom-generated floating-island world inspired by Minecraft Java snapshot **24w14potato**. The snapshot's distinctive ideas include floating potato islands, five biomes, Potato Trees, Floatato clouds, Potato Geodes, Hash Wells, and structures such as villages, ruined Portatols, mineshafts, shipwrecks, witch huts, buried treasure and a Colosseum. This Paper project recreates those ideas with stable plugin APIs and vanilla-backed stand-ins; it is not the original snapshot or a mod-loader port.

**Five region identities:**

- **Arboretum** — green island tops, Potato Tree groves, roots, ferns and glow-berry fruit.
- **Corruption** — mycelium-like ground, dark stone, crimson roots, dripstone and corrupted trees.
- **Fields** — grassland, naturally generated Potato crop patches and scattered flowers.
- **Hash** — gravtater/sand-like desert ground, dead bushes, cactus, crop pockets and Hash Wells.
- **Wasteland** — gray/brown terracotta, slime/bone details, shipwrecks and harsher creature spawns.

The deterministic generator creates irregular islands suspended above the void, with a safe central spawn island, shaped stone undersides, occasional internal caves and scattered **Floatato** cloud formations above the islands. The Bukkit biome provider maps the five region identities to the closest available built-in biomes; it does not register five new biome IDs. The central island is at the origin for the default seed, and the generator keeps island spacing and surface heights deterministic for the same world seed.

**Landmarks and structures:** the plugin builds Potato Villages, Ruined Portatols, Potato Mineshafts, Hash Wells, Potato Shipwrecks, Potato Witch Huts, buried Potato Treasure caches, Potato Geodes and rare Colosseums on newly generated island chunks. Sites are recorded by world UUID and coordinates in `potato-dimension.yml`. The Colosseum awakens the ten-phase **Mega Spud** encounter when a player approaches; defeating it awards a Mega Spud Heart and marks that Colosseum as defeated. Structures are plugin-built block assemblies, not registered vanilla worldgen structure types.

**Creatures:** the Isles spawn Poisonous Potato Zombies (Husk stand-ins), Batatos (Bat stand-ins), Toxifin Slabs (Guardian stand-ins), Plaguewhale Slabs (Elder Guardian stand-ins), and passive potato farm animals. The farm animals keep their vanilla drops. The hostile creatures have dimension-specific names, effects and tagged drops. Mega Spud uses a Slime stand-in with a ten-phase health loop, boss bar, minion waves and a trophy drop. Custom entity IDs, models, animations and original mob AI are not available from a resource pack alone.

**Items, blocks and machines:** Potato Eye locates Overworld Potato Pedestals and generated Isles landmarks. Pedestal items can be crafted and placed as plugin-tagged Lodestones. The Potato Peeler changes grass/mycelium ground into Terre de Pomme. Potato Batteries toggle a redstone-lamp stand-in; Frying Tables turn ordinary potatoes into Hash Browns; Refineries press Potato Oil or Poisonous Potato Oil from potatoes and glass bottles. The block set includes Peelgrass, Corrupted Peelgrass, Poison Farmland, Potato Path, Gravtater, Terre de Pomme, Taterstone, Baked Potato Bricks, Floatato, potato-compression blocks, Potato Wood pieces, Buds/Flowers/Sprouts, Pedestals, Batteries and workstations. These are tagged vanilla blocks/items with distinct plugin identities, not new registry block IDs.

**Portal loop:** naturally generated Overworld villages, ruined portals and strongholds can receive a Potato Pedestal when their chunks are scanned. Use a **Poisonous Potato** on a registered Pedestal/Lodestone to open the vertical Potato Portal. When a player first enters the Isles, a permanent return portal is built on the safe spawn island. Stepping into a tagged portal transfers the player using the plugin's persistent nested return stack. The `/potato enter` and `/potato exit` commands remain as travel fallbacks. Use the **Potato Eye** (right-click air) or `/potato locate` to find the nearest Overworld Pedestal or Isles landmark.

**Exploration progression:** the plugin tracks the five regions discovered, tagged hostile creatures defeated, landmarks found, portal use and Mega Spud defeat in the player's persistent data. `/potato progress` shows the current checklist. `/potato status` reports the current region and generated landmark totals. `/pp scan` also scans already-loaded Overworld chunks for pedestal candidates without force-generating terrain.

**New-chunk behaviour and world reset:** the Potato generator and plugin-built structures affect newly generated chunks only. Existing chunks in `world_potato` are not retroactively replaced. To use the complete new world generation, stop the server and back up/rename the existing `world_potato` folder before starting this plugin version. The plugin never deletes old world data automatically. The plugin's separate portal/site data is stored in `plugins/PoisonousPotato/potato-dimension.yml`.

**Paper adaptation limits:** the five region labels map to existing Bukkit biomes; custom biome registry IDs, custom block IDs, dimension sky/fog rendering, custom mob geometry, original animations, textures and audio require a mod/custom-block/entity-model stack and corresponding client assets. Vanilla-backed stand-ins can look different from the reference snapshot until the resource pack/custom-entity layer is finished.

### Travel

```text
/potato enter
/potato exit
/potato status
/potato locate
/potato progress
/sift enter
/sift exit
/sift status
```

Before a transfer, the plugin requests the destination chunk asynchronously. It only updates the player's return stack after a successful teleport. Each player's return stack is stored in their own `PersistentDataContainer` and records world UUID/name plus exact X/Y/Z/yaw/pitch. This supports nested travel such as Overworld → Potato Isles → The Sift → Potato Isles → Overworld, and persists through logout and server restart. A missing saved world returns the player to the configured fallback-world spawn. If the plugin is disabled while players are in a managed world, it tries to move them to their most recent non-managed saved location or the fallback world.

## 6. Commands and permissions

| Command | Permission | Description |
|---|---|---|
| `/pp status` | none | Plugin, world, and restaurant counts |
| `/pp sites` | `poisonouspotato.admin` | List restaurant IDs, status, and coordinates |
| `/pp scan` | `poisonouspotato.admin` | Scan currently loaded Overworld chunks; does not force-load terrain |
| `/pp reload` | `poisonouspotato.admin` | Reload config and recipes; world names/seeds/borders take effect on restart |
| `/pp give fries` | `poisonouspotato.admin` | Give Potato Fries for testing |
| `/pp give shake` | `poisonouspotato.admin` | Give a Sift Shake for testing |
| `/pp give leftovers` | `poisonouspotato.admin` | Give Luke's Mom's Leftovers for testing |
| `/pp give shard` | `poisonouspotato.admin` | Give eight Sift Shards for testing |
| `/pp give fossil` | `poisonouspotato.admin` | Give eight Fossil Fragments for testing |
| `/pp give core` | `poisonouspotato.admin` | Give a Sift Core for testing |
| `/pp give compass` | `poisonouspotato.admin` | Give a Sift Compass for testing |
| `/pp give potatoeye` | `poisonouspotato.admin` | Give the Potato Eye locator |
| `/pp give potatopeeler` | `poisonouspotato.admin` | Give the Potato Peeler |
| `/pp give potatoblocks` | `poisonouspotato.admin` | Give the Potato Isles tagged block set |
| `/pp give megaspudheart` | `poisonouspotato.admin` | Give the Mega Spud trophy for testing |
| `/pp give burger <site-id>` | `poisonouspotato.admin` | Give a site-bound burger for a READY restaurant (testing only) |
| `/potato enter\|exit\|status\|locate\|progress` | `poisonouspotato.potato.use` | Travel, locate Potato Pedestals/landmarks, and review dimension progress |
| `/sift enter\|exit\|status\|progress` | `poisonouspotato.sift.use` | Travel to/from The Sift or show your current region and survey progress |
| `/sift progress` | `poisonouspotato.sift.use` | Show the 21 Sift progression milestones and completion count |
| `/sift map camp` | `poisonouspotato.sift.use` | Create a filled map to the nearest generated Abandoned Camp |
| `/sift map lair` | `poisonouspotato.sift.use` | Create a filled map to the nearest generated Sculkers' Lair |

`poisonouspotato.admin` defaults to operators. Dimension-use permissions default to all players.

## 7. Configuration

`src/main/resources/config.yml` is copied into `plugins/PoisonousPotato/config.yml` on first startup.

| Setting | Meaning |
|---|---|
| `mcdonalds.enabled` | Enable or pause discovery of future restaurants |
| `mcdonalds.overworld-name` | Name of the main Overworld used for restaurant discovery |
| `mcdonalds.max-sites` | Fixed to 3 by validation |
| `mcdonalds.spawn-radius` | Fixed to 5,000 by validation |
| `mcdonalds.blocks-per-tick` | Placement work budget, clamped from 32 to 1,000 blocks/tick |
| `boss.lukes-mom.max-health` | Boss max health, clamped to 40–2,048 |
| `boss.lukes-mom.attack-damage` | Boss base attack damage, clamped to 1–100 |
| `boss.lukes-mom.follow-range` | Boss follow range, clamped to 16–128 |
| `boss.lukes-mom.boss-bar-view-distance` | Boss bar display range, clamped to 16–192 blocks |
| `dimensions.potato.*` | Potato world name, seed, display name, and border size |
| `dimensions.sift.*` | Sift world name, seed, display name, border size, and custom mob settings |
| `dimensions.sift.mobs.enabled` | Enable or disable the Sift's custom mob controller |
| `dimensions.sift.mobs.max-nearby` | Maximum tagged Sift mobs allowed near an exploring player (1–16) |
| `items.sift-compass.recipe-enabled` | Enable or disable the Sift Compass recipe |
| `travel.max-return-depth` | Nested return points, clamped to 1–64 |
| `travel.fallback-world` | World used when a saved return world is missing |
| `items.*.recipe-enabled` | Enable/disable custom recipes |

Validation prevents either adventure world from sharing a world name with the Overworld or with the other adventure world. Existing world folders are never deleted. Changing a seed only affects a world the first time it is generated; an existing folder keeps its existing terrain.

## 8. Resource pack

A resource-pack starter is included separately as `PoisonousPotato-MielonSift-ResourcePack-Starter.zip`; the source tree also contains `resource-pack-starter/` and the detailed `RESOURCE_PACK_REQUIREMENTS.md` checklist. It targets Minecraft Java 26.1.2 resource-pack format 84.0. The starter has item-model selectors for the Sift and Poisonous Potato Isles, currently inheriting vanilla models; it does not contain finished artwork, custom block states, mob geometry, animations, or original audio.

To enable those starter item models, install the resource pack on clients, set `resource-pack.apply-item-models: true` in `plugins/PoisonousPotato/config.yml`, restart the server, and reissue plugin-created items. Existing items need to be reissued to receive the `item_model` component. See `RESOURCE_PACK_REQUIREMENTS.md` for the exact art/audio asset list and technical boundaries.

## 9. Build and install

Requirements: JDK 25 and Gradle 9.2.1.

From the project root:

```bash
gradle clean build
```

The plugin JAR will be written to:

```text
build/libs/PoisonousPotato-1.7.0.jar
```

Put that JAR in the `plugins/` directory of a Paper 26.1.2 server running Java 25 and restart the server. Back up the world folders first. Do not use `/reload` to replace the plugin; use a full server restart.

Verify that the bundled Litematic and runtime resource match:

```bash
python tools/verify_mcdonalds.py
```

To regenerate the compact resource after changing the Litematic:

```bash
python tools/convert_litematic.py \
  src/main/resources/structures/McDonalds-from-abfielder.litematic \
  src/main/resources/structures/mcdonalds.ppstruct.gz
```

The converter uses only Python's standard library. Python is not needed by the server at runtime.

## 10. Test checklist

1. **Build:** run `gradle clean build`; confirm `build/libs/PoisonousPotato-1.7.0.jar` is created.
2. **Clean startup:** start Paper 26.1.2 on Java 25; check that the plugin enables, creates both world folders, and logs the restaurant resource as 32×12×38 / palette 54 / 8 signs / 29 decorations.
3. **Existing-city discovery:** visit or load a saved Ancient City in the configured Overworld within 5,000 blocks of spawn, then run `/pp scan` if needed. Verify the plugin discovers it without force-generating chunks. For a fresh world, the plugin discovers cities as normal world generation reaches them.
4. **Natural discovery:** generate a new Ancient City after enabling the plugin. Check the log and wait for batched placement to finish.
5. **Location rules:** confirm the restaurant is inside the selected city's bounding box, is fully below Y=0, and has not appeared in the Nether, End, Potato Isles, The Sift, or beyond the spawn radius.
6. **Three-site cap:** load more than three eligible Ancient Cities. `/pp sites` must show no more than three non-failed restaurant sites. A single city intersecting many chunks must still create one site only.
7. **Structure fidelity:** compare the build to the supplied Litematic: blocks, signs, furnaces, brewing stands, 29 decor entities, and orientation. Expect source inventories of the four furnaces and two brewing stands to be empty.
8. **Kitchen stock:** open the barrel at relative `(20,1,13)`. Confirm one burger and four fries. Take the burger, restart, and verify the barrel does not refill.
9. **Boss:** stand inside the McDonald's structure and eat that site's burger. Verify one Luke's Mom Ravager, the boss bar, configurable attributes, and the roar. Try eating that burger outside the restaurant or using a copied burger from the same site after the encounter starts; verify consumption is cancelled. Defeat the boss and verify leftovers drop and status becomes `DEFEATED`. For recovery testing, stop the server immediately after burger validation, after consumption, and just after the boss appears. On restart, a tagged boss should be recovered as `BOSS_ACTIVE`; if no tagged boss exists, the site should return to `READY` and make the burger available again.
10. **Recipes:** craft Potato Fries, a Sift Shake, and a Sift Compass using tagged Sift Shards. Verify recipe-book discovery after joining and vanilla bottle/bucket remainder behavior.
11. **The Sift:** create a fresh Sift world; inspect all eight surface regions and two cave biomes; find coral groves, Organic Desert rib fossils, Corrupted Sift sculk, snowy peaks, Ichor springs, Soul Canyons, and Overgrown Forests; visit an Abandoned Camp, Ichor Dome, Soulshale Shelter/Tower, Abandoned Portal and Sculkers' Lair; check that only generated structure chests receive one-time loot; verify all three tides, Ichor bottle/bucket/cauldron/dripstone behavior, Soul Absorption I/II, Charoite enchanting, Siftite smithing, Blub three-berry bonding/foraging/stacking, Nuzzle dyeing/shearing/breeding, Slabber breeding/growth/splitting, Pollinator drool, Nester leaps, Sifter Cap disguise, Singer bartering, Echo Golem construction/bonding, Dark Sniffer transformation, and Monarch phase attacks. Test `/sift map camp`, `/sift map lair`, and `/sift progress`; enable the companion advancement datapack and verify all 21 milestones. Confirm caches, companion PDC tags and survey progress persist after relog/restart.
12. **Travel:** test Overworld → Potato Isles → The Sift and reverse exit. Confirm exact return world and coordinates.
13. **Persistence:** restart after a restaurant is complete and during a test placement. Confirm the registry reloads, placement resumes without duplicate frames or barrel stock, and player travel stacks survive quit/rejoin.
14. **Permissions and bad config:** test admin commands as op and non-op; set duplicate world names and invalid numeric config values; confirm startup validation repairs them.
15. **Potato terrain:** create a fresh `world_potato` with the default seed. Confirm the origin spawn is on a floating island, islands are separated by void, Floatato clouds form overhead, and all five region identities occur during exploration. Confirm Potato crops sit on farmland and the surface plants match each region.
16. **Potato structures and mobs:** generate new island chunks and inspect Potato Villages, Ruined Portatols, Mineshafts, Hash Wells, Shipwrecks, Witch Huts, Treasure, Geodes and rare Colosseums. Confirm potato-hostile mobs appear while farm animals retain normal vanilla drops.
17. **Potato portal loop:** use a Poisonous Potato on a generated Overworld Pedestal. Enter the portal, verify a permanent return portal appears on the Isles spawn island, use it, and confirm the nested return stack returns the player to their exact previous Overworld location. Repeat using `/potato enter`, `/potato exit`, Potato Eye and `/potato locate`.
18. **Potato progression and boss:** discover all five regions, visit generated landmarks, defeat tagged potato mobs, activate a portal and defeat Mega Spud. Confirm `/potato progress` changes and persists through logout/restart. Confirm a defeated Colosseum does not respawn Mega Spud.
19. **Potato items and machinery:** craft/place/break tagged Potato blocks; use the Peeler, Battery, Frying Table and Refinery; confirm the correct tagged item is returned after breaking placed custom blocks and that recipe ingredients are consumed correctly.
20. **Shutdown:** disable the plugin with a player in each adventure world. Confirm players are moved to a non-managed world when one is available and no plugin chunk tickets remain.

## 11. Known limitations and next development stage

- The restaurant placement chooses a deterministic position within the Ancient City's bounding box; it does not calculate a full empty-cavity path or preserve the blocks replaced inside the restaurant's footprint.
- The hard rule is a maximum of three restaurant reservations across the configured Overworld, each inside an eligible Ancient City and within 5,000 horizontal blocks of spawn. A server may temporarily have fewer than three until enough eligible Ancient Cities are naturally generated or loaded; the plugin never force-generates terrain or invents Ancient Cities just to fill the cap. Candidate order is the order the server discovers the cities, not a guarantee that they are the three nearest cities.
- A placement that fails before writing any blocks can release its slot. A failed partial placement continues to occupy a slot so it cannot leave a partial restaurant behind and then create a fourth restaurant elsewhere.
- The source's sign text and decorative item frames/paintings are recreated using vanilla items and painting variants. Arbitrary NBT display metadata on framed items is not cloned; framed items use their base vanilla material.
- The boss is a named Ravager stand-in, not a custom entity model or independently registered entity type.
- The Sift is an approximation of Mielon's The Sift 2.0 on Paper: custom block IDs, exact new biome IDs, custom entity models/animations and a fully custom portal renderer need a client/server mod or additional resource/data-pack work. Mob variants use tagged vanilla entities (Husk, Cave Spider, Bee, Rabbit, Sheep, Slime, Nitwit Villager, Iron Golem and Phantom); their AI is extended by plugin code but their base geometry/animations remain vanilla. The region provider maps custom region identities to vanilla Bukkit biomes.
- Poisonous Potato Isles is a Paper recreation of the Java 24w14potato snapshot's themes, not its internal source implementation. It uses vanilla fallback biomes and block/entity materials with plugin tags; a custom biome registry, custom blocks, dimension sky/fog renderer, original models/animations and audio still need an appropriate resource-pack plus custom-block/entity framework or a mod-loader port.
- A Paper plugin using stable Bukkit APIs cannot register a fully custom client-side dimension codec or resource-driven sky implementation without moving beyond the portable world-folder approach. This project intentionally avoids NMS.

## 12. Source layout

```text
PoisonousPotatoPaper/
├── README.md
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── tools/
│   ├── convert_litematic.py
│   └── verify_mcdonalds.py
└── src/main/
    ├── java/dev/potatodimensions/
    │   ├── PoisonousPotatoPlugin.java
    │   ├── boss/LukesMomBossService.java
    │   ├── command/AdminCommand.java
    │   ├── command/ConfigValidator.java
    │   ├── command/DimensionCommand.java
    │   ├── dimension/DimensionWorlds.java
    │   ├── dimension/PotatoBiomeProvider.java
    │   ├── dimension/PotatoChunkGenerator.java
    │   ├── dimension/PotatoNoise.java
    │   ├── dimension/SiftBiomeProvider.java
    │   ├── dimension/SiftChunkGenerator.java
    │   ├── dimension/SiftNoise.java
    │   ├── potato/PotatoDimensionService.java
    │   ├── sift/SiftAdventureService.java
    │   ├── item/CustomItems.java
    │   ├── item/FoodListener.java
    │   ├── item/RecipeRegistry.java
    │   ├── structure/AncientCityRestaurantService.java
    │   ├── structure/LitematicStructureData.java
    │   ├── structure/RestaurantSite.java
    │   ├── structure/SiteRegistry.java
    │   └── travel/TravelService.java
    └── resources/
        ├── config.yml
        ├── plugin.yml
        ├── sift_datapack/
        └── resource-pack-starter/ (also provided as a separate ZIP)
        └── structures/
            ├── McDonalds-from-abfielder.litematic
            └── mcdonalds.ppstruct.gz
```


## ItemsAdder integration (1.7.0)

ItemsAdder is an optional soft dependency. Confirm that your ItemsAdder release supports the exact Paper/Minecraft build, then copy `itemsadder-content/contents/poisonouspotato/` to `plugins/ItemsAdder/contents/poisonouspotato/`. Start the server, run `/iareload` and `/iazip`, configure resource-pack delivery, and use `/pp itemsadder` to audit the registry. The plugin waits for `ItemsAdderLoadDataEvent`, then uses `CustomStack` for plugin-created item stacks and `CustomBlock` for custom block placement/recognition. Existing-mob model conversion is only an experimental reflective probe: published Java examples document custom entity spawning and lookup, not a guaranteed conversion method for already-running Bukkit mobs. The plugin does **not** claim its 18 creature models are active.

The plugin post-processes newly generated Potato Isles and The Sift chunks, replacing mapped near-surface vanilla blocks with ItemsAdder blocks once the ItemsAdder registry is ready. Chunks generated before that registry loads are queued for conversion. Existing chunks are not mass-rewritten because this could overwrite player builds; deep caves, ores and some structure interiors remain vanilla-backed. The five machine/landmark `ENTITY` blocks use ItemsAdder-generated cube models from their textures with solid fallback blocks. They require ItemsAdder 4.0.18+ and Minecraft 1.21.4+ on both the server and client, and always have full-block collision.

All included item/block textures and the two jukebox tracks are starter placeholders, not finished Mielon artwork or original soundtrack files. The 18 inactive creature templates still need Blockbench `.iaentitymodel` files, texture atlases, animation definitions and active `configs/entities.yml`, plus a verified spawn/model integration strategy. The 26 foliage models are basic cross-plane geometry; stateful block models and machine silhouettes need further artist/model work. ItemsAdder supplies visual assets but does not add custom Bukkit biome IDs, custom dimension sky/fog, or new server AI by itself.

Keep `resource-pack.apply-item-models: false` while ItemsAdder manages item models. Set `itemsadder.enabled: false` to use the Paper fallback items/blocks. See `itemsadder-content/ITEMSADDER_RESOURCEPACK_REPORT.md` for the full asset-by-asset work order, and `itemsadder-content/contents/poisonouspotato/README.md` for installation steps.
