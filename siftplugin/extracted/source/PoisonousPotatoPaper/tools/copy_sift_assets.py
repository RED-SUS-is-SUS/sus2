import os, shutil, json
from pathlib import Path

SIFT = Path(r"c:\Users\batch_3f\OneDrive\Documents\Books\ais\siftplugin\Mielons-The-Sift-main\src\main\resources\assets\the_sift\textures")
IA   = Path(r"c:\Users\batch_3f\OneDrive\Documents\Books\ais\siftplugin\extracted\source\PoisonousPotatoPaper\itemsadder-content\contents\poisonouspotato\textures")
GEO  = Path(r"c:\Users\batch_3f\OneDrive\Documents\Books\ais\siftplugin\Mielons-The-Sift-main\src\main\resources\assets\the_sift\geckolib")
MODELS = Path(r"c:\Users\batch_3f\OneDrive\Documents\Books\ais\siftplugin\extracted\source\PoisonousPotatoPaper\itemsadder-content\contents\poisonouspotato\models\entity")
ENTITY_TEX = Path(r"c:\Users\batch_3f\OneDrive\Documents\Books\ais\siftplugin\extracted\source\PoisonousPotatoPaper\itemsadder-content\contents\poisonouspotato\entity_textures")

def cp(src, dst):
    dst.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(src, dst)
    print(f"  OK  {dst.name}")

# ---- BLOCK textures ----
BLOCK_MAP = {
    "siftslate.png":                       "sift_block_siftslate.png",
    "siftslate_charoite_ore.png":          "sift_storage_charoite.png",
    "siftslate_siftite_ore.png":           "sift_storage_siftite.png",
    "dry_healthy_sculk.png":               "sift_plant_dry_healthy_sculk.png",
    "dry_healthy_sculk_growth_side.png":   "sift_plant_dry_healthy_sculk_growth.png",
    "dry_healthy_sculk_sprouts.png":       "sift_plant_dry_healthy_sculk_sprouts.png",
    "healthy_sculk.png":                   "sift_plant_healthy_sculk.png",
    "healthy_sculk_sprouts.png":           "sift_plant_healthy_sculk_sprouts.png",
    "overgrown_chard.png":                 "sift_plant_overgrown_chard.png",
    "overgrown_fronds.png":                "sift_plant_overgrown_fronds.png",
    "overgrown_hanging_roots.png":         "sift_plant_overgrown_hanging_roots.png",
    "overgrown_lotus_1.png":               "sift_plant_overgrown_lotus.png",
    "overgrown_stalks.png":                "sift_plant_overgrown_stalks.png",
    "sculkflower.png":                     "sift_plant_sculkflower.png",
    "siftslate_growth_side.png":           "sift_plant_siftslate_growth.png",
    "siftslate_hanging_roots.png":         "sift_plant_siftslate_hanging_roots.png",
    "siftslate_stalks.png":                "sift_plant_siftslate_stalks.png",
    "sunburst_plant_1.png":                "sift_plant_sunburst_plant.png",
    "whisperbloom.png":                    "sift_plant_whisperbloom.png",
    "ichor_snow.png":                      "sift_block_ichor_snow.png",
    "soul_block.png":                      "sift_block_soulshale.png",
    "reinforced_siftslate_top.png":        "sift_block_polished_soulshale.png",
    "reinforced_siftslate_side.png":       "sift_block_soulshale_bricks.png",
    "reinforced_siftslate_bottom.png":     "sift_block_chiseled_soulshale.png",
    "overgrown_willow_log.png":            "overgrown_willow_log.png",
    "overgrown_willow_log_top.png":        "overgrown_willow_stripped_log.png",
    "stripped_overgrown_willow_log.png":   "overgrown_willow_stripped_wood.png",
    "stripped_overgrown_willow_log_top.png":"overgrown_willow_stripped_log.png",
    "overgrown_willow_planks.png":         "overgrown_willow_planks.png",
    "overgrown_willow_foliage.png":        "overgrown_willow_leaves.png",
    "overgrown_willow_sapling.png":        "overgrown_willow_sapling.png",
    "overgrown_willow_trapdoor.png":       "overgrown_willow_trapdoor.png",
    "overgrown_willow_door_bottom.png":    "overgrown_willow_door.png",
    "overgrown_willow_vines.png":          "overgrown_willow_vines.png",
    "overgrown_willow_shelf.png":          "overgrown_willow_shelf.png",
    "overgrown_willow_sign.png":           "overgrown_willow_sign.png",
    "overgrown_willow_hanging_sign.png":   "overgrown_willow_hanging_sign.png",
}

print("Block textures:")
for src_name, dst_name in BLOCK_MAP.items():
    src_path = SIFT / "block" / src_name
    if src_path.exists():
        cp(src_path, IA / "block" / dst_name)
    else:
        print(f"  MISSING block: {src_name}")

# ---- ITEM textures ----
ITEM_MAP = {
    "charoite.png":                       "charoite.png",
    "siftite_ingot.png":                  "siftite_ingot.png",
    "siftite_nugget.png":                 "siftite_nugget.png",
    "siftite_upgrade_smithing_template.png":"siftite_template.png",
    "ichor_bottle.png":                   "ichor_bottle.png",
    "ichor_bucket.png":                   "ichor_bucket.png",
    "ichor_snowball.png":                 "ichor_snowball.png",
    "raw_sifter_meat.png":                "raw_sifter_meat.png",
    "music_disc_rift.png":                "rift_disc.png",
    "sculkflower_seeds.png":              "sculkflower.png",
    "overgrown_willow_boat.png":          "overgrown_willow_boat.png",
    "overgrown_willow_chest_boat.png":    "overgrown_willow_chest_boat.png",
}
print("\nItem textures:")
for src_name, dst_name in ITEM_MAP.items():
    src_path = SIFT / "item" / src_name
    if src_path.exists():
        cp(src_path, IA / "item" / dst_name)
    else:
        print(f"  MISSING item: {src_name}")

# ---- ENTITY textures ----
ENTITY_MAP = {
    "blub.png":              "blub.png",
    "blub_mielon.png":       "blub_tamed.png",
    "tamed_blub.png":        "blub_tamed.png",
    "dark_sniffer.png":      "dark_sniffer.png",
    "echo_golem.png":        "echo_golem.png",
    "echo_golem_emissive.png":"echo_golem_emissive.png",
    "sifter.png":            "sifter_nester.png",
    "singer.png":            "singer.png",
    "singer_glowmask.png":   "singer_glowmask.png",
}
print("\nEntity textures:")
for src_name, dst_name in ENTITY_MAP.items():
    # search all entity subdirs
    found = None
    for f in (SIFT / "entity").rglob(src_name):
        found = f
        break
    if found:
        cp(found, ENTITY_TEX / dst_name)
    else:
        print(f"  MISSING entity: {src_name}")

# ---- GeckoLib -> copy geo JSON files for reference ----
# These are GeckoLib format, not Blockbench, but we copy them alongside the models
# so an artist can open them directly in Blockbench (which supports GeckoLib import)
GEO_FILES = ["blub.geo.json","echo_golem.geo.json","sifter.geo.json","singer.geo.json","rift.geo.json"]
ANIM_FILES = ["blub.animation.json","echo_golem.animation.json","sifter.animation.json","singer.animation.json","rift.animation.json"]
print("\nGeckoLib source models (copy for Blockbench import):")
gecko_out = MODELS.parent / "gecko_source"
gecko_out.mkdir(exist_ok=True)
for f in GEO_FILES + ANIM_FILES:
    src_path = GEO / "models" / "entity" / f if "geo" in f else GEO / "animations" / "entity" / f
    if src_path.exists():
        shutil.copy2(src_path, gecko_out / f)
        print(f"  OK  {f}")
    else:
        print(f"  MISSING: {f}")

print("\nDone.")
