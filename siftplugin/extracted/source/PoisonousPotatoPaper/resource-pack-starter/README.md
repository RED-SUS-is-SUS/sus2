# PoisonousPotato — The Sift Resource Pack Starter

Target: **Minecraft Java 26.1.2**, resource-pack format **84.0**.

This is a model scaffold, not finished original artwork. It contains the Sift and Poisonous Potato Isles item selectors and model JSON files (140 selector/model pairs total). Each Potato Isles model currently inherits an available vanilla texture so the pack can be loaded before custom art exists.

## Enable the item models

1. Install this ZIP in the Minecraft client resource-pack folder and enable it, or host the pack and configure Paper to send it to clients.
2. In `plugins/PoisonousPotato/config.yml`, set:

```yaml
resource-pack:
  apply-item-models: true
```

3. Restart the server and reissue plugin-created items. Existing stacks do not automatically receive the `item_model` component.

## Add the art

- Item PNGs: `assets/poisonouspotato/textures/item/<id>.png`
- Block PNGs: `assets/poisonouspotato/textures/block/<id>.png`
- Item selectors: `assets/poisonouspotato/items/<id>.json`
- Item models: `assets/poisonouspotato/models/item/<id>.json`
- Audio: `assets/poisonouspotato/sounds.json` plus `.ogg` files under `assets/poisonouspotato/sounds/`

For a flat item icon, make its model inherit `minecraft:item/generated` and set `layer0` to `poisonouspotato:item/<id>`. Then add the matching PNG under `textures/item`. Block-like icons should inherit a block model and use your block texture.

Potato Isles item models are provided for its terrain materials, Potato Wood set, machines, Potato Eye, Potato Peeler, Potato Oil, Hash Browns, Poisonous Mashed Potato, Potato Poison Path, Potato Fruit and Mega Spud Heart. These are inventory/item models only; they do not alter the world block textures or mob geometry. Replace the vanilla fallback textures with original art in `textures/item` and `textures/block`.

See `ASSET_REQUIREMENTS.md` for the complete item, block/plant, creature and audio handoff list. See the project root `POTATO_DIMENSION_ASSETS.md` for Potato Isles-specific asset requirements.

## Important limits

- Item models affect inventory, hand and item-frame appearance. They do not automatically change a block placed in the world.
- The plugin currently represents most Sift blocks using tagged vanilla block materials. Unique placed-block art needs a compatible custom-block implementation and matching blockstates/models.
- A standard resource pack alone cannot add new animated entity geometry. Unique Sifter, Blub, Nuzzle, Slabber, Singer, Echo Golem, Stalker, Scavenger, Dark Sniffer and Monarch models/animations need an entity-model/animation system or a client mod.
- Biome IDs, dimension sky rendering and world generation remain server/mod-side features.
- The Rift and Wellspring discs have different jukebox-song IDs but currently use vanilla audio fallback events. Custom original music needs two `.ogg` tracks and matching sound-event/data-pack definitions.

The included starter contains no original Mielon mod textures, models, animations or music. Use original or properly licensed assets only.
