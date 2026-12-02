# PoisonousPotato 1.7.0 — build and verification status

## Scope in this source package

### ItemsAdder integration (1.7.0)

- Optional `softdepend: [ItemsAdder]`; the plugin falls back to vanilla-backed Paper items/blocks/entities if it is not installed.
- Reflection-based API bridge waits for `ItemsAdderLoadDataEvent`, supports item stack lookup and custom block registry checks/placement; custom-block removal and existing-mob model conversion are best-effort reflective hooks that still require live API testing. Published ItemsAdder Java examples document custom-entity spawning/lookup, not a guaranteed way to convert an existing Bukkit mob.
- Custom item recipes are rebuilt after ItemsAdder loads. `/pp itemsadder` reports integration status and sample registration counts.
- Newly generated Potato Isles and The Sift chunks receive custom blocks in a limited near-surface band; pending chunks are converted when ItemsAdder finishes loading. Existing chunks are not mass-converted.
- Includes `itemsadder-content/contents/poisonouspotato/` with 55 item definitions, 85 block definitions, 55 placeholder item icons, 85 placeholder block textures, 26 basic cross-plane foliage models, 5 `ENTITY` blocks with auto-generated cube visuals and solid fallback blocks, 2 synthesized placeholder jukebox tracks, and 18 inactive creature model templates.


This is a source update that adds the Poisonous Potato Isles world implementation on top of the previous McDonald's/Luke's Mom and Mielon's The Sift work.

### Poisonous Potato Isles

- `PotatoChunkGenerator` is attached to the `world_potato` Paper world. It generates separated floating islands with irregular top surfaces, shaped undersides, internal cave pockets and Floatato cloud patches above the islands.
- `PotatoNoise` deterministically chooses five region identities: Arboretum, Corruption, Fields, Hash and Wasteland. `PotatoBiomeProvider` maps these identities onto the closest registered Bukkit biomes because Paper plugins cannot add custom biome registry keys through the portable world-folder path.
- The surfaces use region-specific Potato Tree groves, roots, ferns, corrupted growth, field crops/flowers, Hash desert plants, Wasteland slime/bone details and farmland-backed Potato crops.
- Newly generated island chunks can receive Potato Villages, Ruined Portatols, Potato Mineshafts, Hash Wells, Potato Shipwrecks, Potato Witch Huts, buried Potato Treasure, Potato Geodes and rare Colosseums. Site records are saved in `plugins/PoisonousPotato/potato-dimension.yml`.
- The dimension spawns tagged Poisonous Potato Zombies, Batatos, Toxifin Slabs and Plaguewhale Slabs, with passive farm animals retaining vanilla drops. Colosseums run a ten-phase Mega Spud boss encounter with a boss bar, minion waves, persistent defeat state and a trophy reward. These use vanilla entity stand-ins, not new registered entity types or original models.
- The Potato Eye locates Overworld Pedestals and Isles landmarks. Generated Overworld villages, ruined portals and strongholds receive Pedestals when their chunks are scanned. Using a Poisonous Potato on a registered Pedestal opens a tagged portal; first entry builds a permanent return portal on the spawn island. Portal state and site data persist.
- Player progress tracks the five region discoveries, hostile creature defeats, landmark discoveries, portal activation and Mega Spud defeat. Commands include `/potato enter`, `/potato exit`, `/potato status`, `/potato locate` and `/potato progress`.
- Potato Eye, Potato Peeler, Potato Fruit, Potato Oil, Poisonous Potato Oil, Hash Browns, Poisonous Mashed Potato, Potato Poison Path, Potato blocks/wood, compression blocks, battery, frying table and refinery recipes/interactions are included. Poison Path is generated on Corruption surfaces and has a tagged drop and crafting recipe. Poisonous Mashed Potato has a crafting recipe, Frying Table output, custom item model and Poison/Nausea effects. Custom block identities are stored by world UUID and block coordinates.

### Prior features retained

- McDonald's Litematic structure resource, maximum three Ancient City sites within 5,000 blocks of Overworld spawn, burger encounter and Luke's Mom boss service.
- The Sift Paper adaptation: ten region identities, custom surface/cave generator, 16 flora items, Soulshale and Siftslate analogues, Charoite/Siftite ore and storage progression, creatures, 21 progression advancements, maps, Ichor, tides and Sculkers' Lair systems.
- Existing resource-pack starter with Sift and Potato Isles model selectors. The scaffold contains 140 item selector/model JSON pairs using vanilla fallback assets; it does not contain finished original artwork, blockstates, custom entity geometry, animations or soundtrack files.

## Verification performed in this environment

- `python tools/verify_potato_dimension.py`: **31/31 checks passed**, including a standalone `PotatoNoise` Java smoke test confirming all five region identities appear in a 10,000-block sampling square and the default-seed spawn resolves to the center island at Y=169.
- `python tools/verify_sift_priority1_2.py`: **18/18 checks passed**.
- `python tools/verify_sift_progression.py`: **23/23 checks passed**; 51 ItemsAdder/advancement JSON files parsed and all 140 resource-pack item selector/model pairs matched.
- `python tools/verify_mcdonalds.py`: structure verifier passed; 32×12×38, palette 54, 2,606 non-air blocks, 8 signs and 29 decorations.
- YAML validation: plugin config, plugin metadata and all three ItemsAdder content YAML files parse successfully; item/block texture references, 26 custom block model references and both OGG sound paths resolve.
- Java syntax parse: JDK 21's compiler parser parsed all **25 Java source files** with zero syntax errors. This is a parser check only, not symbol resolution or a Paper API compile.
- ZIP integrity is checked when the source and resource-pack packages are assembled.

- ItemsAdder namespace validation: 55 item definitions, 85 block definitions, two jukebox tracks, 55 item PNGs (32x32), 85 block PNGs (16x16), 26 block models, 18 inactive entity templates; all texture/model/audio references and JSON/YAML parse. Five `ENTITY` block definitions have explicit safe fallback blocks. The actual ItemsAdder parser/registry and client pack generation require an installed compatible ItemsAdder server. `ENTITY` blocks need ItemsAdder 4.0.18+ and Minecraft 1.21.4+ on both ends.

## Not verified

- Full Gradle/Paper compilation and a live Minecraft server test have **not** been completed. This environment has Java 21, while the project targets Java 25, no Gradle 9.2.1 installation/wrapper and no cached Paper API dependency. No compiled JAR is included. ItemsAdder is an optional soft dependency; see `itemsadder-content/ITEMSADDER_RESOURCEPACK_REPORT.md` for the custom-content package and remaining artist asset work.
- New world generation affects new chunks only. For a fully fresh Potato Isles map, stop the server and back up/rename `world_potato` before starting 1.7.0. The plugin does not delete old world data.
- Portal activation, asynchronous destination loading, chunk event timing, custom structure placement, mob AI and persisted progress need live Paper 26.1.2 testing.

## Important adaptation limits

This is a **Paper plugin adaptation** of the snapshot's Poisonous Potato dimension, not a byte-for-byte snapshot or a Fabric/Forge mod. It cannot register custom biome/block/entity IDs using the stable portable-world approach here. Region identities map to built-in Bukkit biomes; blocks and mobs use tagged vanilla materials/entities. ItemsAdder supplies custom item and block visuals when installed and the namespace is loaded. The plugin integrates its custom item, block and entity APIs reflectively. Original mob geometry/animations still require artist-made ItemsAdder entity models; custom sky/fog and custom registered biome IDs need client-mod or server-registry support beyond this Paper plugin. Custom dimension sky/fog and original soundtracks also need additional client asset/framework work.

## Build target

- Minecraft/Paper: 26.1.2
- Paper API: `io.papermc.paper:paper-api:26.1.2.build.74-stable`
- Java toolchain/runtime: 25
- Gradle: 9.2.1
- Plugin version: 1.7.0

Build on a Java 25 environment with Gradle 9.2.1 using `gradle clean build`. Expected output: `build/libs/PoisonousPotato-1.7.0.jar`.
