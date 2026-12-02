# PoisonousPotato ItemsAdder content — namespace `poisonouspotato`

This is the ItemsAdder content package for PoisonousPotato Paper 1.7.0. It defines **140 custom IDs**: 55 non-block items and 85 custom placeable blocks.

## Install

1. Install an ItemsAdder 4 release whose compatibility list explicitly includes your exact Paper/Minecraft build. This source project targets Paper 26.2 (Paper API `26.2.build.135-stable`) and Java 25. Confirm your installed ItemsAdder release explicitly supports this exact Paper/Minecraft build; the five `ENTITY` block definitions also require ItemsAdder 4.0.18+ and Minecraft 1.21.4+ on both server and client.
2. Stop the server and back up `plugins/ItemsAdder/contents/`, `plugins/PoisonousPotato/`, `world_potato/`, and `world_the_sift/`.
3. Copy this folder (`poisonouspotato/`) into `plugins/ItemsAdder/contents/`. The final path must be `plugins/ItemsAdder/contents/poisonouspotato/configs/items.yml`.
4. Start the server, run `/iareload`, then `/iazip`. Configure ItemsAdder's pack delivery/hosting and ensure players accept the pack.
5. Run `/pp itemsadder`. The plugin waits for `ItemsAdderLoadDataEvent`, then rebuilds recipe outputs and refreshes pending generated chunks/entities.
6. Test `/iaget poisonouspotato:potato_eye`, `/iaget poisonouspotato:potato_pedestal`, `/iaget poisonouspotato:sift_block_soulshale`, and `/iaget poisonouspotato:overgrown_willow_log`.
7. Give plugin-generated items again after installing the pack; existing inventory stacks may retain their previous model data.

## Included files

- `configs/items.yml`: 55 item definitions with placeholder icons.
- `configs/blocks.yml`: 85 placed block definitions: 54 `REAL_NOTE`, 26 `REAL_TRANSPARENT`, 5 `ENTITY`. The five `ENTITY` definitions currently use ItemsAdder's auto-generated cube model from each placeholder texture and have explicit solid fallback blocks; custom machine silhouettes can replace those cubes later.
- `configs/sounds.yml`: two distinct jukebox song registrations.
- `textures/item/`: 55 generic 32x32 placeholder item PNGs.
- `textures/block/`: 85 generic 16x16 placeholder block PNGs.
- `models/block/`: 26 cross-plane foliage models.
- `sounds/`: Rift and Wellspring synthesized OGG placeholder loops.
- `templates/entities.yml.template`: 18 inactive custom-entity configs; no custom entity geometry is included yet.
- `docs/manifest.json`: exact machine-readable ID inventory.

## What the plugin does with ItemsAdder

ItemsAdder is an optional `softdepend`; the Paper plugin also runs without it. The Java bridge uses reflection so no ItemsAdder API jar is needed at compile time. It waits for the ItemsAdder content registry, retrieves custom stacks, checks and places custom blocks, and recognizes placed custom blocks. A reflected custom-block removal call supports machinery state changes but needs live testing against the installed ItemsAdder build. The bridge contains an experimental existing-entity conversion probe; the public API examples document custom entity spawning and lookup, not a guaranteed conversion method for existing Bukkit AI mobs. The 18 creature models are therefore inactive templates, not functioning custom appearances. `/pp itemsadder` checks representative items and blocks and reports entity-model readiness.

New Potato Isles and The Sift chunks are generated normally and then mapped near-surface materials are replaced with registered ItemsAdder blocks. If a chunk is generated before ItemsAdder finishes loading, it is queued and converted after the registry is ready. Known Potato Pedestals are refreshed too. Old chunks are not mass-converted because that could overwrite player builds; back up and regenerate old dimension folders to apply the new appearance everywhere. Conversion is limited to a surface band, so deep cave walls, ores and some structure internals remain vanilla-backed.

## Artist work still required

Every PNG included here is generic placeholder art, not finished Mielon's The Sift or Poisonous Potato artwork. Replace 55 item icons and 85 block textures with final pixel art. The 26 transparent plant models are basic cross planes; stateful models are still needed for logs, foliage, crops, stairs, slabs, walls, fences, gates, doors, trapdoors, signs, shelves, and machinery. All 18 custom entity models need Blockbench `.iaentitymodel` exports, texture atlases and animations before the template can be moved to `configs/entities.yml`. Soundtrack and environmental sound requirements are in `../../ITEMSADDER_RESOURCEPACK_REPORT.md`.

## Known limits

- ItemsAdder supplies client-side pack assets, not new server biome IDs or custom sky/fog rendering.
- The plugin retains vanilla Bukkit AI entities. Custom creature geometry is not active; it requires Blockbench model exports, texture atlases, active `entities.yml` definitions, and a tested ItemsAdder spawn/model strategy.
- `ENTITY` blocks keep a full-block collision box even when the displayed geometry is smaller. The current five definitions use automatically generated cube visuals from placeholder textures; bespoke machinery geometry is still art work, not a registry prerequisite.
- Placeholder textures and synthesized tracks must be replaced before treating the pack as a finished release.

## Commands

```text
/pp itemsadder
/iareload
/iazip
/iaget poisonouspotato:potato_eye
/iaget poisonouspotato:potato_pedestal
/iaget poisonouspotato:sift_block_soulshale
```
