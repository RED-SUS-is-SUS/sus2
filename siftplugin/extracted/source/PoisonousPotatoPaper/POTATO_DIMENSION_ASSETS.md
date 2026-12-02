# Poisonous Potato Isles — Resource Pack Asset List

This is a Paper plugin adaptation. The current item-model scaffold is in `resource-pack-starter/`; it contains 45 Potato Isles item selectors/model pairs. All models use vanilla fallback textures until art is supplied.

## Item and block art

Provide original 32x32 or 64x64 pixel-art PNGs for: Peelgrass, Corrupted Peelgrass, Poison Farmland, Potato Path, Poison Path, Gravtater, Terre de Pomme, Taterstone, Baked Potato Bricks, Floatato, Potato Block and its four compression tiers, the full Potato Wood family, Potato Bud, Potato Flower, Potato Sprout, Potato Pedestal, Potato Battery, Frying Table, Refinery, Hash Well, Potato Eye, Potato Peeler, Potato Oil, Poisonous Potato Oil, Hash Browns, Poisonous Mashed Potato, Potato Fruit and Mega Spud Heart.

## Biome and dimension presentation

The generator currently maps five dimension biome regions to the nearest registered vanilla biome. Exact custom biome IDs, custom fog/sky rendering, unique cloud shader rendering and custom placed-block textures require client mod support or a custom-block system; a standard resource pack alone cannot register those server-side features.

## Creatures and structures

Supply original model geometry, texture atlases and idle/walk/attack/hurt/death animations for Batato, Poisonous Potato Zombie, Toxifin Slab, Plaguewhale Slab and Mega Spud. The Paper implementation currently uses vanilla entity models and plugin behavior. Structure artwork is built from tagged vanilla block materials; replacing the placed-block appearance needs custom block support, not just item PNGs.

## Audio

Optional original ambience for each of the five regions, plus portal, Potato Battery, Potato Peeler, Potato mob and Mega Spud sounds. Supply licensed `.ogg` files and a matching `sounds.json`.
