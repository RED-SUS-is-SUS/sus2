# Full ItemsAdder resource-pack report — PoisonousPotato 1.7.0

## Summary

The resource-pack portion is now implemented as an ItemsAdder namespace package (`contents/poisonouspotato/`) and the Paper plugin has an optional ItemsAdder bridge. The pack currently has **140 definitions**: **55 non-block item IDs** and **85 placed block IDs**. It contains placeholder artwork and working configuration references, not final artist-made textures or original mod assets.

| Asset type | Included | Still needed |
|---|---:|---|
| Item definitions | 55 | Replace placeholder icons with final art |
| Placeable block definitions | 85 | Replace placeholder textures and refine state/model files |
| `REAL_NOTE` blocks | 54 | Final art/models |
| `REAL_TRANSPARENT` blocks | 26 | Final plant textures and growth stages |
| `ENTITY` display blocks | 5 | Basic cube models auto-generated from placeholder textures; custom Blockbench geometry is still needed for finished machine silhouettes; full-block collision |
| Cross-plane plant models | 26 | Improved geometry and state-aware models |
| Jukebox songs | 2 | Final Rift/Wellspring songs and any license/permission |
| Creature configs | 18 templates | 18 `.iaentitymodel` files, atlases, active configs and animations |
| Biome ambience | 0 final tracks | 15 ambience loops |
| Creature sound sets | 0 final sets | Per-creature sounds and special ability audio |

## 1. Item icons — 55 required final PNGs

All 55 files already exist under `textures/item/` as 32x32 RGBA placeholders. Replace each with a recognizable, individually designed pixel-art icon. 64x64 is also suitable if all textures retain the same pixel-art scale. Use transparency where appropriate, avoid blurry resampling, and keep silhouettes readable at the normal inventory size.

Exact item IDs:

**Poisonous Potato Isles:** `blubby_berries`, `hash_browns`, `mega_spud_heart`, `poisonous_mashed_potato`, `poisonous_potato_oil`, `potato_eye`, `potato_fries`, `potato_fruit`, `potato_oil`, `potato_peeler`

**The Sift:** `charoite`, `echo_shard`, `fossil_fragment`, `ichor_bottle`, `ichor_bucket`, `ichor_snowball`, `monarch_membrane`, `monarch_template`, `nuzzle_wool_black`, `nuzzle_wool_brown`, `nuzzle_wool_cyan`, `nuzzle_wool_gray`, `nuzzle_wool_green`, `nuzzle_wool_light_blue`, `nuzzle_wool_light_gray`, `nuzzle_wool_lime`, `nuzzle_wool_magenta`, `nuzzle_wool_orange`, `nuzzle_wool_pink`, `nuzzle_wool_purple`, `nuzzle_wool_red`, `nuzzle_wool_white`, `nuzzle_wool_yellow`, `raw_nuzzle_meat`, `raw_sifter_meat`, `raw_slabber_meat`, `sculkflower`, `sift_compass`, `sift_core`, `sift_shake`, `sift_shard`, `siftite_ingot`, `siftite_nugget`, `siftite_template`, `soul_absorption_1`, `soul_absorption_2`, `soul_block`

**Other/plugin content:** `lukes_moms_leftovers`, `mcdonalds_burger`, `overgrown_willow_boat`, `overgrown_willow_chest_boat`, `rift_disc`, `wellspring_disc`

## 2. Placed block textures and models — 85 required final textures

All 85 files exist under `textures/block/` as 16x16 RGBA placeholder textures. Replace them with final tileable pixel art, generally 16x16 or 32x32. Use separate textures for top, bottom and side faces where the material has grain or layering. Ore textures should preserve a readable base rock with unique mineral clusters. Plant textures require clean transparency.

Exact block IDs grouped by dimension/material family:

**Potato Isles:** `potato_baked_potato_bricks`, `potato_battery`, `potato_block`, `potato_bud`, `potato_button`, `potato_compressed_block`, `potato_corrupted_peelgrass`, `potato_door`, `potato_double_compressed_block`, `potato_fence`, `potato_fence_gate`, `potato_floatato`, `potato_flower`, `potato_frying_table`, `potato_gravtater`, `potato_hash_well`, `potato_leaves`, `potato_log`, `potato_path`, `potato_pedestal`, `potato_peelgrass`, `potato_planks`, `potato_poison_farmland`, `potato_poison_path`, `potato_pressure_plate`, `potato_quadruple_compressed_block`, `potato_refinery`, `potato_slab`, `potato_sprout`, `potato_stairs`, `potato_stripped_log`, `potato_stripped_wood`, `potato_taterstone`, `potato_terre_de_pomme`, `potato_trapdoor`, `potato_triple_compressed_block`, `potato_wood`

**The Sift:** `sift_block_chiseled_soulshale`, `sift_block_ichor_snow`, `sift_block_ichor_snow_block`, `sift_block_polished_soulshale`, `sift_block_siftslate`, `sift_block_soulshale`, `sift_block_soulshale_bricks`, `sift_block_soulshale_slab`, `sift_block_soulshale_stairs`, `sift_block_soulshale_wall`, `sift_plant_dry_healthy_sculk`, `sift_plant_dry_healthy_sculk_growth`, `sift_plant_dry_healthy_sculk_sprouts`, `sift_plant_healthy_sculk`, `sift_plant_healthy_sculk_sprouts`, `sift_plant_overgrown_chard`, `sift_plant_overgrown_fronds`, `sift_plant_overgrown_hanging_roots`, `sift_plant_overgrown_lotus`, `sift_plant_overgrown_stalks`, `sift_plant_sculkflower`, `sift_plant_siftslate_growth`, `sift_plant_siftslate_hanging_roots`, `sift_plant_siftslate_stalks`, `sift_plant_sunburst_plant`, `sift_plant_whisperbloom`, `sift_storage_charoite`, `sift_storage_siftite`

**Overgrown Willow:** `overgrown_willow_button`, `overgrown_willow_door`, `overgrown_willow_fence`, `overgrown_willow_fence_gate`, `overgrown_willow_hanging_sign`, `overgrown_willow_leaves`, `overgrown_willow_log`, `overgrown_willow_planks`, `overgrown_willow_pressure_plate`, `overgrown_willow_roots`, `overgrown_willow_sapling`, `overgrown_willow_shelf`, `overgrown_willow_sign`, `overgrown_willow_slab`, `overgrown_willow_stairs`, `overgrown_willow_stripped_log`, `overgrown_willow_stripped_wood`, `overgrown_willow_trapdoor`, `overgrown_willow_vines`, `overgrown_willow_wood`

### Block models still needing proper geometry/state definitions

- Potato Tree and Overgrown Willow logs/wood: directional log end-grain and side-grain, horizontal/vertical orientations, stripped variants.
- Leaves, roots, vines, sprouts, flowers and crop blocks: proper transparent geometry, growth states and attach/placement behavior.
- All doors, trapdoors, stairs, slabs, fences, fence gates, pressure plates, buttons, signs, hanging signs, walls and shelves: state-aware models rather than one cube texture.
- Machines and landmarks: Potato Battery, Frying Table, Refinery, Hash Well and Potato Pedestal need designed geometry and distinct top/front/side textures.
- Ores and storage blocks: proper multi-face textures and material identity.
- Ichor Snow: surface and edge/layer forms.

### ItemsAdder block placement modes

Current config distribution: 54 `REAL_NOTE`, 26 `REAL_TRANSPARENT`, 5 `ENTITY`. ItemsAdder documents `REAL_NOTE` for opaque real blocks with a limit of 750, `REAL_TRANSPARENT` for real transparent blocks with a limit of 63, and `ENTITY` display blocks for custom models. `ENTITY` requires ItemsAdder 4.0.18+ and Minecraft 1.21.4+ on both server and client; it uses a full block collision box even when the display geometry is smaller. This pack is within the documented `REAL_NOTE` and `REAL_TRANSPARENT` limits. [ItemsAdder block types and entity-block requirements](https://wiki.itemsadder.com/adding-content/blocks/entity-blocks/)

## 3. Creature models — 18 individual model packages

No custom entity geometry or active `configs/entities.yml` is included yet. The Java plugin keeps each creature's server-side vanilla Bukkit AI entity. The bridge contains a best-effort reflective conversion probe for ItemsAdder builds that may expose a conversion method, but the current public Java API examples document `CustomEntity.spawn` and `CustomEntity.byAlreadySpawned`, not a guaranteed convert-existing-entity method. Therefore, existing AI entities are **not counted as model-converted or complete**. Create each creature in Blockbench using the ItemsAdder Entity Model export, provide its `.iaentitymodel` project/export and texture atlas, configure its active entity definition, and then test the specific spawn/model integration against the installed ItemsAdder build. ItemsAdder's model workflow and animation names are documented by ItemsAdder. [ItemsAdder entity-model export workflow](https://wiki.itemsadder.com/adding-content/entities/advanced-method/)

| Entity ID | Existing Paper AI base |
|---|---|
| `batato` | `BAT` |
| `poisonous_potato_zombie` | `HUSK` |
| `toxifin_slab` | `GUARDIAN` |
| `plaguewhale_slab` | `ELDER_GUARDIAN` |
| `mega_spud` | `RAVAGER` |
| `monarch` | `PHANTOM` |
| `blub` | `RABBIT` |
| `nuzzle` | `SHEEP` |
| `slabber` | `SLIME` |
| `singer` | `VILLAGER` |
| `echo_golem` | `IRON_GOLEM` |
| `sifter_seedling` | `HUSK` |
| `sifter_nester` | `CAVE_SPIDER` |
| `sifter_pollinator` | `BEE` |
| `stalker` | `HUSK` |
| `scavenger` | `CAVE_SPIDER` |
| `dark_sniffer` | `SNIFFER` |
| `lukes_mom` | `RAVAGER` |

Every creature should have at least idle, movement (`walk` or `fly`), attack, hurt and death animations. Add special actions for Sifter projectile attack, Blub stacking/trust, Nuzzle behavior, Slabber split, Singer trade, Echo Golem bonding/protection, Dark Sniffer behavior, Potato Isles mob attacks, Luke's Mom's restaurant boss behavior, Mega Spud phases and Monarch phases. For large bosses, document the intended model scale and ensure the art matches the server hitbox/attributes; changing the model does not replace the Bukkit AI entity.

## 4. Sound and music assets

Two sound files already exist: `sounds/rift.ogg` and `sounds/wellspring.ogg`. They are separate 12-second synthesized placeholders, and `items.yml` uses the modern `jukebox_disc` property to connect the discs to the songs. Replace with final original or properly licensed music before release. ItemsAdder's modern jukebox sound setup uses `.ogg` files in the namespace `sounds/`, a sound entry with `jukebox.enabled`, and a disc with `jukebox_disc.song`. [ItemsAdder sounds and jukebox setup](https://wiki.itemsadder.com/adding-content/sounds/)

Still required:

- 10 ambience loops for The Sift: eight surface-region identities and two cave-region identities.
- 5 ambience loops for Poisonous Potato Isles: Arboretum, Corruption, Fields, Hash and Wasteland.
- 18 creature sound packs: idle/ambient, movement, alert, attack, hurt and death as appropriate.
- Boss music for Mega Spud, Monarch and Luke's Mom, including phase/stinger changes.
- Portal and melody sounds: pedestal activation, individual correct/incorrect note feedback, portal opening/closing, Rifts and travel.
- Ichor pickup/use/impact, machinery operation, plant growth/harvest, block break/place/step sounds and optional advancement/UI cues.

Use original recordings or audio that is licensed for redistribution. Mono OGG is the safest starting format for positional effects; check final mixes in-game for volume, loop points and subtitle keys.

## 5. Additional visual assets

Recommended but not required for ItemsAdder registry loading:

- `pack.png`, 128x128, for pack selection screen identity.
- 21 custom Sift advancement icons and Potato Isles biome/landmark/boss advancement icons.
- Explorer map and landmark marker art if the chosen map decoration route supports it.
- Optional UI backgrounds/icons for future dimension status, recipe or Singer trade screens.
- Monarch painting artwork, portal particles/beam textures and Ichor visual effects where supported by the chosen client feature set.

## 6. Plugin-side ItemsAdder implementation

The plugin source includes:

- `softdepend: [ItemsAdder]`; ItemsAdder is optional and the core plugin can fall back to Paper items/materials/entities.
- A reflection-based `ItemsAdderBridge`, avoiding a compile-time dependency on the ItemsAdder API JAR.
- An `ItemsAdderLoadDataEvent` hook plus an already-loaded registry probe.
- `CustomStack.getInstance` for plugin-generated items and `CustomStack.byItemStack` so direct `/iaget` stacks are recognized by gameplay code.
- `CustomBlock.isInRegistry(...)` and `CustomBlock.getInstance(...).place(location)` to apply registered custom blocks, plus `CustomBlock.byAlreadyPlaced(...)` for recognition. A reflective `CustomBlock.remove(Location)` probe is used before selected transformations, but must be verified against the exact installed ItemsAdder build.
- Existing Bukkit entities remain their vanilla AI stand-ins. The bridge has an experimental reflective probe for a static `CustomEntity.convert(...)` method, but the currently published Java API examples document `CustomEntity.spawn(...)` and `CustomEntity.byAlreadySpawned(...)`, not a guaranteed conversion method for already-running entities. The plugin therefore does not claim creature model conversion is working until a real ItemsAdder server test confirms the method and active entity definitions.
- Recipe re-registration after the ItemsAdder registry loads or reloads.
- `/pp itemsadder` diagnostic output for ItemsAdder state and sample item/block registration counts, plus a best-effort entity registry probe (zero is expected until actual models and active entity definitions exist).
- Custom battery interaction logic that swaps between the custom battery appearance and a lit vanilla redstone lamp state, then restores the custom block when switched off.

### Terrain conversion boundary

On newly generated Potato Isles and The Sift chunks, the plugin converts mapped vanilla-backed blocks in a limited near-surface band to registered ItemsAdder blocks. Chunks generated before the ItemsAdder registry is ready are queued and converted after the load event. Known Potato Pedestals/return portals are refreshed separately. Existing loaded chunks are not mass-rewritten because that could replace player builds; back up and regenerate old dimension folders if you want the whole map converted. Deep caves, ores and some structure interiors outside the surface band remain vanilla-backed. The converter maps known material types, so test a fresh world for structure components that share one of those mapped vanilla materials before deploying it to an existing world.

## 7. Features ItemsAdder alone cannot supply

ItemsAdder makes models, textures, sounds and custom block/entity visuals available to clients. It does not create new Paper biome registry IDs, custom world-generation algorithms, custom sky/fog renderers, server-side AI, recipes, boss logic or dimension travel. Those stay in the Java plugin or would require a client mod/resource-pack framework beyond ordinary ItemsAdder content. [ItemsAdder content and entity documentation](https://wiki.itemsadder.com/)

## 8. Installation checklist

1. Confirm an ItemsAdder version whose official compatibility information explicitly includes Paper/Minecraft 26.2 and your exact Paper build. This project targets Paper 26.2 API build 135 and Java 25. The older 26.1.2 compatibility notes for ItemsAdder 4.0.17 do not establish 26.2 compatibility; the `ENTITY` block configs in this pack additionally require ItemsAdder 4.0.18+. Verify both requirements with the current ItemsAdder release notes before deployment. [ItemsAdder compatibility and block documentation](https://wiki.itemsadder.com/)
2. Stop the server and back up ItemsAdder contents, plugin data and both adventure worlds.
3. Extract `contents/poisonouspotato/` into `plugins/ItemsAdder/contents/` so `configs/items.yml` lands in the correct directory.
4. Start the server; run `/iareload`, then `/iazip`; configure ItemsAdder pack hosting/delivery and ensure the client accepts the pack.
5. Keep `resource-pack.apply-item-models: false` because ItemsAdder owns item models; leave `itemsadder.enabled`, `use-custom-items`, `use-custom-blocks` and `use-custom-entities` true.
6. Check `/pp itemsadder`. Sample item/block counts should fill once configs load. Entity model count is expected to be zero until the Blockbench files and active `entities.yml` exist.
7. Test the items listed in the README, placement/mining, Willow stripping, Potato Battery, Frying Table, Refinery, portal pedestal interaction, and fresh generated chunks in both dimensions.

## 9. Build and test limitations

The plugin targets Paper/Minecraft 26.2 (Paper API `26.2.build.135-stable`) and Java 25. This work environment only provides Java 21 and does not have Gradle 9.2.1, the Paper API artifact or an ItemsAdder JAR installed. YAML/JSON/texture-path and source syntax checks can be run, but a full Java/Paper compile, ItemsAdder API runtime test and live Minecraft client pack test cannot be claimed here. No compiled plugin JAR is included.
