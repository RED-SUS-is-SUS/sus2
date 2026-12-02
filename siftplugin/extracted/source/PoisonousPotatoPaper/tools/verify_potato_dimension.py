#!/usr/bin/env python3
"""Source-contract checks and a deterministic smoke test for Poisonous Potato Isles."""
from pathlib import Path
import json
import re
import subprocess
import tempfile
import textwrap
import sys

ROOT = Path(__file__).resolve().parents[1]
read = lambda p: (ROOT / p).read_text(encoding="utf-8")
noise = read("src/main/java/dev/potatodimensions/dimension/PotatoNoise.java")
gen = read("src/main/java/dev/potatodimensions/dimension/PotatoChunkGenerator.java")
provider = read("src/main/java/dev/potatodimensions/dimension/PotatoBiomeProvider.java")
worlds = read("src/main/java/dev/potatodimensions/dimension/DimensionWorlds.java")
service = read("src/main/java/dev/potatodimensions/potato/PotatoDimensionService.java")
items = read("src/main/java/dev/potatodimensions/item/CustomItems.java")
recipes = read("src/main/java/dev/potatodimensions/item/RecipeRegistry.java")
commands = read("src/main/java/dev/potatodimensions/command/DimensionCommand.java")
plugin = read("src/main/java/dev/potatodimensions/PoisonousPotatoPlugin.java")

checks = []
def check(label, condition):
    checks.append((label, bool(condition)))

expected_biomes = ["ARBORETUM", "CORRUPTION", "FIELDS", "HASH", "WASTELAND"]
biome_enum = re.search(r"public enum Biome \{([^}]+)\}", noise)
actual_biomes = re.findall(r"\b[A-Z][A-Z_]+\b", biome_enum.group(1)) if biome_enum else []
check("five Potato region identities", actual_biomes == expected_biomes)
check("custom floating-island terrain is attached to Potato world", 'creator.generator(new PotatoChunkGenerator())' in worlds)
check("five-region biome provider is attached", 'new PotatoBiomeProvider()' in gen and 'PotatoNoise.biome' in provider)
check("island spacing, shaped surfaces, undersides and caves are generated", all(token in noise for token in ["islandAt", "surfaceHeight", "bottomHeight", "caveField"]))
check("Floatato cloud fields are generated above islands", "cloudField" in noise and "FLOATATO" in gen and "y = 174; y <= 238" in gen)
check("all five biomes have separate surface vegetation", all(f"case {b} ->" in gen or f"case {b} {{" in gen for b in expected_biomes))
check("Potato crops are planted on farmland", "data.setBlock(x, y - 1, z, Material.FARMLAND)" in gen)
check("Potato Eye can locate Overworld Pedestals and Isles landmarks", 'targetKinds = Set.of("overworld_pedestal")' in service and '"potato_return_portal"' in service)
check("Overworld structures receive registered Pedestals", "chunk.getStructures()" in service and "generateOverworldPedestals" in service)
check("Poisonous Potato activates registered Pedestal portals", 'Material.POISONOUS_POTATO' in service and "openPortal(block, player)" in service)
check("crafted Pedestals can be placed in Overworld and Isles", 'boolean portablePedestal' in service and '"potato_pedestal".equals(type)' in service)
check("portal opening is idempotent and can repair broken frames", "portalIsActive(pedestal)" in service and "private boolean portalIsActive" in service)
check("first entry creates a permanent return portal", "ensurePotatoReturnPortal(player.getWorld())" in service and "buildPortalFrame(pedestal)" in service)
check("portal blocks are persisted and used for two-way travel", "portalBlocks.add(blockKey(portal))" in service and "travel.exit(player)" in service and 'travel.enter(player, "potato")' in service)
check("newly generated island chunks receive landmark structures", "event.isNewChunk()" in service and "generateChunkFeatures" in service)
check("all signature landmarks are generated", all(name in service for name in ["buildColosseum", "buildVillage", "buildRuinedPortatol", "buildMineshaft", "buildHashWell", "buildPotatoShipwreck", "buildPotatoWitchHut", "buildPotatoTreasure", "buildPotatoGeode"]))
check("five dimension-specific creature families are spawned", all(token in service for token in ["poisonous_potato_zombie", "batato", "toxifin_slab", "plaguewhale_slab", "mega_spud"]))
check("Mega Spud boss loop has ten phases and defeat reward", 'set(phaseKey, PersistentDataType.INTEGER, 10)' in service and 'items.megaSpudHeart()' in service)
check("Potato machinery interactions are implemented", all(token in service for token in ["potato_frying_table", "potato_refinery", "potato_battery", "potato_peeler"]))
check("Potato items and wood/material family have tagged identities", all(token in items for token in ["potato_peelgrass", "potato_compressed_block", "potato_log", "potato_pedestal", "potato_battery"]))
check("Poison Path is a generated, tagged and craftable Corruption ground block", all(token in items for token in ["potato_poison_path", "CRIMSON_NYLIUM"]) and "Material.CRIMSON_NYLIUM" in gen and "potato_poison_path" in recipes)
check("Poisonous Mashed Potato has a recipe, Frying Table output and food effects", all(token in items for token in ["poisonous_mashed_potato", "poisonousMashedPotato"]) and "poisonous_mashed_potato" in recipes and "items.poisonousMashedPotato()" in service and "POISON" in read("src/main/java/dev/potatodimensions/item/FoodListener.java"))
check("Potato recipes include Wood, compression and workstation recipes", all(token in recipes for token in ["potato_planks_from_log", "potato_poisonous_block", "potato_compressed_block", "potato_hash_browns", "potato_oil"]))
check("player biome, landmark, kill, portal and boss progress is persistent", all(token in service for token in ["potato_biome_", "potato_landmarks_found", "potato_mob_kills", "potatoPortalUsedKey", "potatoBossDefeatedKey"]))
check("commands support entering, locating and reading progress", all(token in commands for token in ["case \"enter\"", "case \"locate\"", "case \"progress\"", "potato.sendProgress(player)"]))
check("service is registered and started during plugin enable", "registerEvents(potatoService, this)" in plugin and "potatoService.start()" in plugin)
check("existing McDonald's structure path is retained", (ROOT / "src/main/resources/structures/McDonalds-from-abfielder.litematic").is_file() and (ROOT / "src/main/resources/structures/mcdonalds.ppstruct.gz").is_file())

# Validate all resource-pack JSON and ensure all declared custom item models exist.
pack = ROOT / "resource-pack-starter"
json_files = list(pack.rglob("*.json"))
json_ok = True
for path in json_files:
    try:
        json.loads(path.read_text(encoding="utf-8"))
    except Exception as exc:
        print(f"Invalid JSON {path.relative_to(ROOT)}: {exc}")
        json_ok = False
check("resource-pack JSON files parse", json_ok)
selector_dir = pack / "assets/poisonouspotato/items"
model_dir = pack / "assets/poisonouspotato/models/item"
selectors = {path.stem for path in selector_dir.glob("*.json")}
models = {path.stem for path in model_dir.glob("*.json")}
check("all 140 resource-pack selector/model pairs match", len(selectors) == 140 and selectors == models)
check("Potato Isles model selectors are present", all(name in selectors for name in ["potato_eye", "potato_peelgrass", "potato_pedestal", "potato_frying_table", "potato_refinery", "mega_spud_heart", "potato_poison_path", "poisonous_mashed_potato"]))

# Standalone deterministic terrain smoke test; this compiles only PotatoNoise, which has no Bukkit dependencies.
smoke_ok = False
try:
    javac = subprocess.run(["javac", "-version"], capture_output=True, text=True)
    if javac.returncode == 0:
        with tempfile.TemporaryDirectory(prefix="potato-noise-check-") as tmp:
            tmp_path = Path(tmp)
            source = ROOT / "src/main/java/dev/potatodimensions/dimension/PotatoNoise.java"
            harness = tmp_path / "TestPotatoNoise.java"
            harness.write_text(textwrap.dedent("""
                import dev.potatodimensions.dimension.PotatoNoise;
                import java.util.EnumMap;
                import java.util.Map;
                public class TestPotatoNoise {
                    public static void main(String[] args) {
                        long seed = 651234L;
                        Map<PotatoNoise.Biome, Integer> counts = new EnumMap<>(PotatoNoise.Biome.class);
                        for (PotatoNoise.Biome b : PotatoNoise.Biome.values()) counts.put(b, 0);
                        for (int x = -5000; x <= 5000; x += 64)
                            for (int z = -5000; z <= 5000; z += 64)
                                counts.merge(PotatoNoise.biome(seed, x, z), 1, Integer::sum);
                        if (counts.values().stream().anyMatch(n -> n == 0)) throw new AssertionError(counts);
                        int sx = PotatoNoise.spawnX(seed), sz = PotatoNoise.spawnZ(seed);
                        if (PotatoNoise.islandAt(seed, sx, sz) == null) throw new AssertionError("No spawn island");
                        int sy = PotatoNoise.surfaceHeight(seed, sx, sz);
                        if (sy < 100 || sy > 200) throw new AssertionError("Bad spawn Y: " + sy);
                        System.out.println("Spawn=" + sx + "," + sy + "," + sz + " biomeSamples=" + counts);
                    }
                }
            """), encoding="utf-8")
            compile_result = subprocess.run(["javac", "-d", str(tmp_path / "classes"), str(source), str(harness)], capture_output=True, text=True)
            if compile_result.returncode == 0:
                run_result = subprocess.run(["java", "-cp", str(tmp_path / "classes"), "TestPotatoNoise"], capture_output=True, text=True)
                smoke_ok = run_result.returncode == 0
                if run_result.stdout.strip(): print(run_result.stdout.strip())
                if run_result.stderr.strip(): print(run_result.stderr.strip())
            else:
                print(compile_result.stderr)
except FileNotFoundError:
    smoke_ok = False
check("PotatoNoise deterministic biome/spawn smoke test", smoke_ok)

for label, ok in checks:
    print(f"{'PASS' if ok else 'FAIL'}  {label}")
print(f"\n{sum(ok for _, ok in checks)}/{len(checks)} checks passed")
sys.exit(0 if all(ok for _, ok in checks) else 1)
