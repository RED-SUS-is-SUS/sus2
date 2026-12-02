import os, shutil

src_root = r"c:\Users\batch_3f\OneDrive\Documents\Books\ais\siftplugin\why\assets\reimaginingpotatoes\textures"
ia_root  = r"c:\Users\batch_3f\OneDrive\Documents\Books\ais\siftplugin\extracted\source\PoisonousPotatoPaper\itemsadder-content\contents\poisonouspotato\textures"

def cp(src_rel, dst_rel):
    src = os.path.join(src_root, src_rel)
    dst = os.path.join(ia_root, dst_rel)
    if not os.path.exists(src):
        print(f"  MISSING: {src_rel}"); return
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    shutil.copy2(src, dst)
    print(f"  OK  {dst_rel}")

# Items
ITEMS = {
    "item/potato_eye.png":                "item/potato_eye.png",
    "item/potato_peeler.png":             "item/potato_peeler.png",
    "item/hash_browns.png":               "item/hash_browns.png",
    "item/poisonous_potato_fries.png":    "item/potato_fries.png",
    "item/potato_bud.png":                "item/potato_fruit.png",
    "item/poisonous_potato_chips.png":    "item/poisonous_mashed_potato.png",
    "item/toxic_resin.png":               "item/poisonous_potato_oil.png",
    "item/corrupted_potato_peels.png":    "item/potato_oil.png",
    "item/black_potato_peels.png":        "item/nuzzle_wool_black.png",
    "item/brown_potato_peels.png":        "item/nuzzle_wool_brown.png",
    "item/cyan_potato_peels.png":         "item/nuzzle_wool_cyan.png",
    "item/gray_potato_peels.png":         "item/nuzzle_wool_gray.png",
    "item/green_potato_peels.png":        "item/nuzzle_wool_green.png",
    "item/light_blue_potato_peels.png":   "item/nuzzle_wool_light_blue.png",
    "item/light_gray_potato_peels.png":   "item/nuzzle_wool_light_gray.png",
    "item/lime_potato_peels.png":         "item/nuzzle_wool_lime.png",
    "item/magenta_potato_peels.png":      "item/nuzzle_wool_magenta.png",
    "item/orange_potato_peels.png":       "item/nuzzle_wool_orange.png",
    "item/pink_potato_peels.png":         "item/nuzzle_wool_pink.png",
    "item/purple_potato_peels.png":       "item/nuzzle_wool_purple.png",
    "item/red_potato_peels.png":          "item/nuzzle_wool_red.png",
    "item/potato_peels.png":              "item/nuzzle_wool_white.png",
    "item/yellow_potato_peels.png":       "item/nuzzle_wool_yellow.png",
    "item/poisonous_pota_toes.png":       "item/mega_spud_heart.png",
    "item/snektato.png":                  "item/raw_slabber_meat.png",
    "item/amber_gem.png":                 "item/sift_shard.png",
    "item/potato_staff.png":              "item/sift_compass.png",
    "item/potato_door.png":               "item/overgrown_willow_boat.png",
    "item/potato_hanging_sign.png":       "item/overgrown_willow_chest_boat.png",
}
for s, d in ITEMS.items():
    cp(s, d)

# Blocks
BLOCKS = {
    "block/peelgrass_block_top.png":                          "block/potato_peelgrass.png",
    "block/corrupted_peelgrass_block.png":                    "block/potato_corrupted_peelgrass.png",
    "block/taterstone.png":                                   "block/potato_taterstone.png",
    "block/terredepomme.png":                                 "block/potato_terre_de_pomme.png",
    "block/gravtater.png":                                    "block/potato_gravtater.png",
    "block/baked_potato_bricks.png":                          "block/potato_baked_potato_bricks.png",
    "block/floatato.png":                                     "block/potato_floatato.png",
    "block/poisonous_potato_block.png":                       "block/potato_block.png",
    "block/compressed_poisonous_potato_block.png":            "block/potato_compressed_block.png",
    "block/double_compressed_poisonous_potato_block.png":     "block/potato_double_compressed_block.png",
    "block/triple_compressed_poisonous_potato_block.png":     "block/potato_triple_compressed_block.png",
    "block/quadruple_compressed_poisonous_potato_block.png":  "block/potato_quadruple_compressed_block.png",
    "block/potato_planks.png":                                "block/potato_planks.png",
    "block/potato_leaves.png":                                "block/potato_leaves.png",
    "block/potato_trapdoor.png":                              "block/potato_trapdoor.png",
    "block/potato_door_bottom.png":                           "block/potato_door.png",
    "block/potato_door_top.png":                              "block/potato_stairs.png",
    "block/potato_sprouts.png":                               "block/potato_sprout.png",
    "block/potato_flower.png":                                "block/potato_flower.png",
    "block/poison_farmland.png":                              "block/potato_poison_farmland.png",
    "block/poison_path_top.png":                              "block/potato_poison_path.png",
    "block/pedestal.png":                                     "block/potato_pedestal.png",
    "block/potato_battery_side.png":                          "block/potato_battery.png",
    "block/frying_table.png":                                 "block/potato_frying_table.png",
    "block/potato_refinery_front.png":                        "block/potato_refinery.png",
    "block/potato_bud_up_tip.png":                            "block/potato_bud.png",
    "block/peelgrass_block_side.png":                         "block/potato_path.png",
    "block/poison_farmland.png":                              "block/potato_peelgrass.png",
    "block/peelgrass_block_top.png":                          "block/potato_peelgrass.png",
    "block/strong_roots.png":                                 "block/overgrown_willow_roots.png",
    "block/weak_roots.png":                                   "block/overgrown_willow_vines.png",
    "block/potato_stem.png":                                  "block/potato_log.png",
    "block/potato_stem.png":                                  "block/potato_wood.png",
    "block/potato_stem_top.png":                              "block/potato_stripped_log.png",
    "block/potato_stem_top.png":                              "block/potato_stripped_wood.png",
    "block/potato_peels_block.png":                           "block/potato_slab.png",
    "block/potato_peels_block.png":                           "block/potato_fence.png",
    "block/potato_peels_block.png":                           "block/potato_fence_gate.png",
    "block/potato_peels_block.png":                           "block/potato_pressure_plate.png",
    "block/potato_peels_block.png":                           "block/potato_button.png",
    "block/potato_bud_down_tip.png":                          "block/potato_bud.png",
    "block/vicious_potato.png":                               "block/potato_battery.png",
    "block/potato_battery_top.png":                           "block/potato_battery.png",
}
for s, d in BLOCKS.items():
    cp(s, d)

# Entity textures - copy to dedicated folder for Blockbench/ItemsAdder model atlases
entity_out = os.path.join(ia_root, "..", "entity_textures")
os.makedirs(entity_out, exist_ok=True)
ENTITIES = [
    "batato.png", "mega_spud.png", "plaguewhale.png",
    "poisonous_potato_zombie.png", "toxifin.png", "toxifin_beam.png",
    "giant_potato.png", "husk_potato.png", "wither_armor.png",
    "poisonous_polytra.png", "sheep_potato.png", "sheep_fur_potato.png",
    "pig_potato.png", "rabbit_potato.png", "villager_potato.png",
    "spider_potato.png", "bee_potato.png",
]
for name in ENTITIES:
    src = os.path.join(src_root, "entity", name)
    if os.path.exists(src):
        shutil.copy2(src, os.path.join(entity_out, name))
        print(f"  entity  {name}")
    else:
        print(f"  MISSING entity: {name}")

print("\nDone.")
