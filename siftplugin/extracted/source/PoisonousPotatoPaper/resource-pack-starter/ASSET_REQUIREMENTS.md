# Resource pack requirements — PoisonousPotato / Mielon's The Sift

The project includes `resource-pack-starter/` and a separate starter ZIP. It targets **Minecraft Java 26.1.2, resource-pack format 84.0**. The scaffold is valid but intentionally uses vanilla fallback models: it has model/item JSON definitions, not finished artwork.

## What is needed from the art side

### 1. Item textures (PNG)

Provide transparent PNG icons for the custom items below. Start at 32×32 or 64×64 for crisp icons; 16×16 is also valid if matching vanilla pixel density is preferred.

- Sift Shard, Sift Core, Sift Compass, Charoite, Siftite Nugget, Siftite Ingot, Siftite Template.
- Soul Block, Echo Shard, Blubby Berries, Sifter Hide, Sifter Cap, Ichor Bottle, Ichor Bucket, Ichor Snowball.
- Sculkflower, Fossil Fragment, Monarch Membrane, Monarch Upgrade Template.
- Raw Sifter Meat, Raw Nuzzle Meat, Raw Slabber Meat, all Nuzzle Wool colors.
- Rift Music Disc, Wellspring Music Disc.
- All 16 Sift plants and all tagged Soulshale/Siftslate/Ichor Snow/Charoite/Siftite/Overgrown Willow items.
- Existing McDonald's burger/fries and Luke's Mom's Leftovers if those should share the same visual theme.

The Explorer Maps intentionally retain vanilla map rendering and do not need a custom item-model override.

### 2. Placed block and plant textures/models

Supply tileable block textures (16×16 or 32×32 pixel art) and block models/blockstates for:

- Siftslate, Soulshale, Polished Soulshale, Soulshale Bricks, Chiseled Soulshale, stairs, slabs and walls.
- Charoite and Siftite ores and their storage blocks.
- Ichor Snow layers/block, Ichor water effects, cave and surface palette blocks.
- Overgrown Willow log/wood/stripped variants, planks, leaves, roots, vines, propagule, shelf, doors, trapdoors, fences, gates, signs and hanging signs.
- Healthy/Dry Healthy Sculk families, Siftslate Growth, Overgrown Chard/Fronds/Stalks/Lotus/Hanging Roots, Siftslate Hanging Roots/Stalks, Sunburst Plant, Whisperbloom and Sculkflower.
- Structures: Abandoned Camps, Ichor Domes, Soulshale Shelters/Towers, Abandoned Portals and the Sculkers' Lair.

Important: the current Paper implementation stores plugin tags on vanilla block materials. A normal resource pack can retexture those vanilla materials but cannot show two different textures for two plugin tags sharing the same block state. To give each tagged Sift block a truly unique appearance, the plugin needs a custom-block implementation (custom block-state mapping or a compatible custom-block framework) in addition to pack blockstates/models.

### 3. Creature models and animations

The intended creature art set is:

- Sifter Seedling, Sifter Nester, Sifter Pollinator.
- Blub variants, Nuzzle variants, Slabber.
- Singer, Echo Golem, Stalker, Scavenger, Dark Sniffer and Monarch.

For each, the art handoff should contain a model/geometry file, texture atlas (PNG), animation file(s), and a short note mapping animations to behaviour (idle, walk/fly, attack, hurt, death, special ability). **A standard Java resource pack alone cannot add custom animated entity geometry.** The current server-side stand-ins need an entity-model/animation system such as a compatible server entity model plugin, or a client mod. The exact framework and file format must be chosen before final mob model files are authored.

### 4. Audio

Supply original or properly licensed `.ogg` files:

- Rift music track and Wellspring music track.
- Ambient loops for the eight surface regions and two cave regions.
- Creature idle/alert/attack/hurt/death sounds, especially Pollinator drool, Singer trade, Echo Golem, Dark Sniffer and Monarch.
- Optional Ichor, Rift opening/closing and portal melody effects.

A sound registry (`assets/poisonouspotato/sounds.json`) must map event IDs to files under `assets/poisonouspotato/sounds/`. The two discs currently have separate jukebox-song IDs but use vanilla sound-event fallbacks; custom soundtrack files require a deliberate sound-event/data-pack update as well as the resource-pack audio files. Do not use the original mod's music or sounds unless you have permission to redistribute them.

### 5. Optional polish

- `pack.png` icon, 128×128.
- Custom advancement icons for the 21 milestones.
- Custom paintings/decals, map icons/markers, UI textures and portal particles where supported.

## What the plugin/source side needs

- Keep `resource-pack.apply-item-models: false` until a complete matching item pack is installed. Then set it to `true`, restart, and reissue plugin-generated items. Existing item stacks do not gain the new `item_model` component automatically.
- Add the pack in each player's resource-pack menu, or host it at an HTTPS URL and configure Paper's server resource-pack prompt/hash. The starter ZIP itself does not host or distribute the pack to players.
- Use a custom-block mapping system for unique placed-block textures and a compatible entity model/animation framework for original creature geometry.
- Custom biome IDs, dimension sky renderers and world-generation behaviour remain server/mod-side; a resource pack only supplies supported client assets.

## Included starter layout

```text
resource-pack-starter/
├── pack.mcmeta
├── README.md
└── assets/poisonouspotato/
    ├── items/       # item model selectors
    └── models/item/ # starter models inheriting vanilla parents
```

The starter pack does not contain finished PNG textures, mob geometry, animations or original audio yet. Those are the exact assets still needed from the art/audio side.
