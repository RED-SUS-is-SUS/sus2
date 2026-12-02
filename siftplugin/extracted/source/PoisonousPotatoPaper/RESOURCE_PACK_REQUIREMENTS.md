# Resource-pack requirements — PoisonousPotato 1.7.0

The project now uses ItemsAdder as its optional custom item/block/entity resource-pack provider. The full inventory, exact registered ID lists, counts, art requirements, block model requirements, 18 creature model work orders, sound list, installation steps and remaining limitations are documented in:

- `itemsadder-content/ITEMSADDER_RESOURCEPACK_REPORT.md` — complete report.
- `itemsadder-content/contents/poisonouspotato/README.md` — ItemsAdder content package installation.
- `itemsadder-content/contents/poisonouspotato/templates/ENTITY_MODEL_CHECKLIST.md` — per-creature Blockbench/export checklist.
- `itemsadder-content/contents/poisonouspotato/docs/manifest.json` — machine-readable item/block/entity inventory.

**Current included assets are placeholders.** All 55 inventory icons and 85 block textures have generic generated PNGs; two short synthesized OGG sound loops are included. The 18 creature entries are templates only and have no final `.iaentitymodel` geometry, texture atlases or animation files. Final art and audio still need to be authored.

The plugin source includes optional ItemsAdder integration. It retrieves custom item stacks, checks and places custom blocks, rebuilds recipes after ItemsAdder loads, and converts mapped near-surface materials in newly generated Potato Isles and The Sift chunks. Existing AI mobs remain vanilla stand-ins; a reflective conversion probe is experimental, and custom entity model templates are inactive until model assets and a tested spawn/model strategy are supplied. Existing chunks are not swept to avoid modifying player builds.
