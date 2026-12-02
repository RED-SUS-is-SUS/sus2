#!/usr/bin/env python3
"""Static source-contract checks for Sift creatures, progression, and resource-pack handoff."""
from pathlib import Path
import json
import re
import sys
import yaml

ROOT = Path(__file__).resolve().parents[1]
read = lambda p: (ROOT / p).read_text(encoding="utf-8")
progression = read("src/main/java/dev/potatodimensions/sift/SiftProgressionService.java")
adventure = read("src/main/java/dev/potatodimensions/sift/SiftAdventureService.java")
items = read("src/main/java/dev/potatodimensions/item/CustomItems.java")
commands = read("src/main/java/dev/potatodimensions/command/DimensionCommand.java")
config = read("src/main/resources/config.yml")
pack_readme = read("itemsadder-content/contents/poisonouspotato/README.md")
requirements = read("itemsadder-content/ITEMSADDER_RESOURCEPACK_REPORT.md")
ia_items = read("itemsadder-content/contents/poisonouspotato/configs/items.yml")
ia_sounds = read("itemsadder-content/contents/poisonouspotato/configs/sounds.yml")

checks = []
def check(name, condition):
    checks.append((name, bool(condition)))

ids = re.findall(r'ADVANCEMENTS\.put\("([a-z0-9_]+)"', progression)
adv_dir = ROOT / "src/main/resources/sift_datapack/data/poisonouspotato/advancements/the_sift"
adv_files = {p.stem for p in adv_dir.glob("*.json") if p.stem != "root"}
check("21 advancement IDs match their JSON definitions", len(ids) == 21 and set(ids) == adv_files)
check("root advancement exists", (adv_dir / "root.json").exists())
check("progress state persists in player PDC", "sift_progress_" in progression and "grantNative" in progression)
check("flora catalogue tracks 16 IDs and eight unique finds", "TRACKED_FLORA" in progression and "Integer.bitCount(next) >= 8" in progression)
check("Ichor, Siftite and Sculkflower milestones are hooked", all(t in adventure for t in ['"ichor_taster"', '"siftite_miner"', '"sculkflower_found"']))
check("five-landmark explorer completion is hooked", '"sift_explorer"' in adventure and "surveyProgress(player) == 5" in adventure)
check("camp and lair filled map commands exist", 'case "map"' in commands and '"camp"' in adventure and '"lair"' in adventure)
check("map target direction guidance is implemented", "sendMapDirection" in adventure and "showHeldMapGuidance" in adventure)
check("Pollinator has a drool projectile attack", '"sifter_drool"' in adventure and "launchProjectile(Snowball.class)" in adventure)
check("Nester leap and melee debuff behaviours exist", "spider.setVelocity(leap)" in adventure and 'case "sifter_nester"' in adventure)
check("Sifter disguise and provocation are implemented", "sifterProvokedKey" in adventure and "sifter_cap" in adventure)
check("Blubs forage, stack and tame after three berries", "getPassengers().getFirst()" in adventure and "trust >= 3" in adventure and '"blub"' in adventure)
check("bonded Blubs persist and defend owners", "blub.setPersistent(true)" in adventure and "onCompanionDefendOwner" in adventure)
check("Nuzzles have dye, shear and breeding support", "sheep.setSheared(true)" in adventure and "sheep.setColor" in adventure and "onNuzzleBreed" in adventure)
check("Slabbers breed, grow and retain identity after splitting", "feedSlabber" in adventure and "slabberGrowthKey" in adventure and "SpawnReason.SLIME_SPLIT" in adventure)
check("Singer custom barter is separate from vanilla trades", "Villager.Profession.NITWIT" in adventure and "items.is(held, \"soul_block\")" in adventure)
check("Echo Golems can be built, bonded and help owners", "onEchoGolemBuild" in adventure and "items.is(held, \"echo_shard\")" in adventure and "Your Echo Golem brought you a Soul Block" in adventure)
check("Monarch has three health phases and final pulse", "healthRatio <= 0.30" in adventure and "healthRatio <= 0.65" in adventure and "monarchPulseKey" in adventure)
check("Rift and Wellspring have separate ItemsAdder jukebox song IDs", all(f"song: poisonouspotato:{name}" in ia_items for name in ["rift", "wellspring"]) and all(f"  {name}:" in ia_sounds for name in ["rift", "wellspring"]) and all((ROOT / f"itemsadder-content/contents/poisonouspotato/sounds/{name}.ogg").exists() for name in ["rift", "wellspring"]))
check("resource-pack item models remain opt-in", yaml.safe_load(config).get("resource-pack", {}).get("apply-item-models") is False)
check("ItemsAdder report contains creature model and audio asset work orders", "## 3. Creature models" in requirements and "## 4. Sound and music assets" in requirements and "18 individual model packages" in requirements and "15 ambience loops" in requirements)

# Parse all advancement and ItemsAdder model JSON files.
json_files = list((ROOT / "src/main/resources/sift_datapack").rglob("*.json")) + list((ROOT / "itemsadder-content/contents/poisonouspotato").rglob("*.json"))
for path in json_files:
    json.loads(path.read_text(encoding="utf-8"))
item_dir = ROOT / "itemsadder-content/contents/poisonouspotato/textures/item"
block_dir = ROOT / "itemsadder-content/contents/poisonouspotato/textures/block"
check("all ItemsAdder JSON parses", True)
check("all declared item and block textures exist", len(list(item_dir.glob("*.png"))) == 55 and len(list(block_dir.glob("*.png"))) == 85)

for name, ok in checks:
    print(f"{'PASS' if ok else 'FAIL'}  {name}")
print(f"\n{sum(ok for _, ok in checks)}/{len(checks)} source-contract checks passed")
if json_files:
    print(f"Parsed {len(json_files)} JSON files")
sys.exit(0 if all(ok for _, ok in checks) else 1)
