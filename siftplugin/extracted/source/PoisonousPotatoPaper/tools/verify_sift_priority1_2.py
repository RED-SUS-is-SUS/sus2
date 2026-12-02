#!/usr/bin/env python3
"""Static source-contract checks for The Sift biome/plant and material progression work."""
from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
custom = (ROOT / "src/main/java/dev/potatodimensions/item/CustomItems.java").read_text()
gen = (ROOT / "src/main/java/dev/potatodimensions/dimension/SiftChunkGenerator.java").read_text()
noise = (ROOT / "src/main/java/dev/potatodimensions/dimension/SiftNoise.java").read_text()
provider = (ROOT / "src/main/java/dev/potatodimensions/dimension/SiftBiomeProvider.java").read_text()
recipes = (ROOT / "src/main/java/dev/potatodimensions/item/RecipeRegistry.java").read_text()
material = (ROOT / "src/main/java/dev/potatodimensions/sift/SiftMaterialService.java").read_text()

checks = []
def check(name, condition):
    checks.append((name, bool(condition)))

plants = [
    "sift_plant_healthy_sculk", "sift_plant_healthy_sculk_sprouts",
    "sift_plant_dry_healthy_sculk", "sift_plant_dry_healthy_sculk_sprouts",
    "sift_plant_dry_healthy_sculk_growth", "sift_plant_siftslate_growth",
    "sift_plant_overgrown_chard", "sift_plant_overgrown_fronds",
    "sift_plant_overgrown_stalks", "sift_plant_overgrown_lotus",
    "sift_plant_overgrown_hanging_roots", "sift_plant_siftslate_hanging_roots",
    "sift_plant_siftslate_stalks", "sift_plant_sunburst_plant",
    "sift_plant_whisperbloom", "sift_plant_sculkflower",
]
check("all 16 named plant item IDs", all(f'"{name}"' in custom for name in plants))
natural_section = custom.split("private static final Map<String, String> NATURAL_SIFT_DROPS", 1)[-1].split("    );", 1)[0]
check("natural drops cover all named plant items", all(f'"{name}"' in natural_section for name in plants))

soulshale = [
    "sift_block_soulshale", "sift_block_polished_soulshale", "sift_block_soulshale_bricks",
    "sift_block_chiseled_soulshale", "sift_block_soulshale_stairs",
    "sift_block_soulshale_slab", "sift_block_soulshale_wall",
]
check("seven Soulshale block variants", all(f'"{name}"' in custom for name in soulshale))
check("all Soulshale block recipes", all(f'"{name}"' in recipes for name in [
    "soulshale_polished", "soulshale_bricks", "soulshale_chiseled",
    "soulshale_stairs", "soulshale_slab", "soulshale_wall"]))

willow_blocks = [
    "overgrown_willow_log", "overgrown_willow_stripped_log", "overgrown_willow_wood",
    "overgrown_willow_stripped_wood", "overgrown_willow_planks", "overgrown_willow_stairs",
    "overgrown_willow_slab", "overgrown_willow_fence", "overgrown_willow_fence_gate",
    "overgrown_willow_door", "overgrown_willow_trapdoor", "overgrown_willow_pressure_plate",
    "overgrown_willow_button", "overgrown_willow_sign", "overgrown_willow_hanging_sign",
    "overgrown_willow_shelf", "overgrown_willow_leaves", "overgrown_willow_roots",
    "overgrown_willow_vines", "overgrown_willow_sapling",
]
willow_items = ["overgrown_willow_boat", "overgrown_willow_chest_boat"]
check("Overgrown Willow block set", all(f'"{name}"' in custom for name in willow_blocks))
check("Overgrown Willow boat and chest boat tagged items", all(f'"{name}"' in custom for name in willow_items))
check("Overgrown Willow boat recipes", '"overgrown_willow_boat"' in recipes and '"overgrown_willow_chest_boat"' in recipes)
check("Overgrown Willow stripping and persistent ItemsAdder block identity", "STRIPPED_MANGROVE_LOG" in material and "items.removeItemsAdderBlock(block)" in material and "items.placeItemsAdderBlock(strippedType, block)" in material and 'placedTypes.put(locationKey, replaced ? "ia:" + strippedType : strippedType)' in material)

ore_materials = ["DEEPSLATE_COAL_ORE", "DEEPSLATE_DIAMOND_ORE", "DEEPSLATE_LAPIS_ORE", "ANCIENT_DEBRIS", "DEEPSLATE_EMERALD_ORE"]
check("five Siftslate ore stand-ins", all(token in gen for token in ore_materials))
check("Charoite and Siftite storage blocks", '"sift_storage_charoite"' in custom and '"sift_storage_siftite"' in custom)
check("storage compression and decompression recipes", all(token in recipes for token in [
    "charoite_storage_block", "siftite_storage_block", "charoite_from_storage_block", "siftite_from_storage_block"]))
check("Siftite beacon material compatibility", '"NETHERITE_BLOCK"' in custom and 'Material.NETHERITE_INGOT' in custom)

surface_enum = re.search(r"public enum SurfaceBiome \{(.*?)\n    }", noise, re.S)
cave_enum = re.search(r"public enum CaveBiome \{(.*?)\n    }", noise, re.S)
surface_count = len(re.findall(r"\b[A-Z][A-Z_]+\b", surface_enum.group(1))) if surface_enum else 0
cave_count = len(re.findall(r"\b[A-Z][A-Z_]+\b", cave_enum.group(1))) if cave_enum else 0
check("eight generated surface regions", surface_count == 8)
check("two cave biome identities", cave_count == 2)
check("deep Soulshale pockets represented as subregion", "isSoulshalePocket" in noise and "SOULSHALE_CAVES" not in noise)
check("Ichor Snow remains capped at two layers", "snowLayer.setLayers(Math.floorMod(key >>> 8, 2) + 1)" in gen)
check("new plants are generated by biome patches", "generateFloraPatches" in gen and "buildOvergrownPatch" in gen and "buildHealthySculkPatch" in gen)

# Catch duplicate keys within each individual Map.ofEntries table. The same
# vanilla material may intentionally appear in different maps (for example,
# POINTED_DRIPSTONE backs one Sift plant and one Potato bud).
entry_tables = re.findall(r'Map\.ofEntries\((.*?)\);', custom, re.S)
duplicates = []
for table_index, table in enumerate(entry_tables):
    entries = re.findall(r'Map\.entry\("([^"]+)"\s*,', table)
    duplicates.extend(f"table {table_index + 1}:{key}" for key in sorted({key for key in entries if entries.count(key) > 1}))
check("no duplicate keys inside individual Map.ofEntries tables", not duplicates)

for name, ok in checks:
    print(f"{'PASS' if ok else 'FAIL'}  {name}")
if duplicates:
    print("Duplicate keys:", ", ".join(duplicates))
print(f"\n{sum(ok for _, ok in checks)}/{len(checks)} checks passed")
sys.exit(0 if all(ok for _, ok in checks) else 1)
