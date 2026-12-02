import yaml, json, sys
from pathlib import Path
root = Path(".")
e = yaml.safe_load(open("itemsadder-content/contents/poisonouspotato/configs/entities.yml").read())
print("entities:", len(e.get("entities", {})))
model_dir = root / "itemsadder-content/contents/poisonouspotato/models/entity"
errors = []
for m in sorted(model_dir.glob("*.bbmodel")):
    try:
        d = json.loads(m.read_text())
        print(f"  {m.name}: {len(d[chr(101)+chr(108)+chr(101)+chr(109)+chr(101)+chr(110)+chr(116)+chr(115)])} cubes, {len(d[chr(111)+chr(117)+chr(116)+chr(108)+chr(105)+chr(110)+chr(101)+chr(114)])} bones, {len(d[chr(97)+chr(110)+chr(105)+chr(109)+chr(97)+chr(116)+chr(105)+chr(111)+chr(110)+chr(115)])} anims")
    except Exception as ex:
        errors.append(str(ex))
        print("ERR", m.name, ex)
print(f"{len(list(model_dir.glob(chr(42)+chr(46)+chr(98)+chr(98)+chr(109)+chr(111)+chr(100)+chr(101)+chr(108))))} models written, {len(errors)} errors")
import subprocess
r = subprocess.run([sys.executable, "tools/verify_sift_progression.py"], capture_output=True, text=True)
for l in r.stdout.splitlines():
    if "passed" in l or "FAIL" in l: print(l)
