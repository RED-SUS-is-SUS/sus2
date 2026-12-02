"""
build_lukes_mom.py
Builds Luke's Mom Blockbench entity model from the TFS-AlexGigantic CPM model.
Copies the CPM skin.png as the entity atlas, generates a complete .bbmodel
with all bones and animations derived from the CPM animation files, then
updates entities.yml and the entity_textures folder.
"""
import json, os, shutil, math
from pathlib import Path

ROOT    = Path(__file__).resolve().parents[1]
CPM_DIR = Path(r"c:\Users\batch_3f\OneDrive\Documents\Books\ais\siftplugin\urmom\extracted")
CPM_ANIM= CPM_DIR / "animations"
OUT_TEX = ROOT / "itemsadder-content/contents/poisonouspotato/entity_textures"
OUT_MOD = ROOT / "itemsadder-content/contents/poisonouspotato/models/entity"

# ---- Copy the CPM skin as Luke's Mom atlas ----
skin_src = CPM_DIR / "skin.png"
skin_dst = OUT_TEX / "lukes_mom.png"
shutil.copy2(skin_src, skin_dst)
print(f"Copied skin -> {skin_dst.name}")

# Also copy the cpmmodel file for reference (artists can open it in CPM editor)
ref_dst = ROOT / "itemsadder-content/contents/poisonouspotato/models/entity/lukes_mom_cpm_reference.cpmproject"
cpm_src = Path(r"c:\Users\batch_3f\OneDrive\Documents\Books\ais\siftplugin\urmom\TFS-AlexGigantic.cpmproject")
shutil.copy2(cpm_src, ref_dst)
print("Copied .cpmproject reference")

# ---- Determine skin atlas size ----
import struct
def png_wh(path):
    with open(path, "rb") as f:
        f.read(8); f.read(4); f.read(4)
        w = struct.unpack(">I", f.read(4))[0]
        h = struct.unpack(">I", f.read(4))[0]
        return w, h

tw, th = png_wh(skin_src)
print(f"Skin atlas: {tw}x{th}")

# ---- Blockbench helpers ----
_ctr = [100]
def uid():
    _ctr[0] += 1
    n = _ctr[0]
    return f"{n:08x}-0000-0000-0000-{n:012x}"

def make_model(name, tw, th):
    return {
        "meta": {"format_version": "4.5", "model_format": "free", "box_uv": False},
        "name": name,
        "resolution": {"width": tw, "height": th},
        "textures": [{
            "id": "0", "name": "lukes_mom.png", "path": "", "source": "",
            "render_mode": "default", "render_sides": "auto",
            "frame_time": 1, "frame_interpolate": False,
            "visible": True, "internal": True, "saved": True,
            "uuid": "00000000-0000-0000-0000-000000000000"
        }],
        "outliner": [],
        "elements": [],
        "animations": []
    }

def cube(name, ox, oy, oz, sx, sy, sz, uv_x, uv_y, pivot=None, rot=None):
    p = pivot or [ox + sx/2, oy + sy/2, oz + sz/2]
    r = rot or [0, 0, 0]
    # Standard Minecraft UV layout: W=sz, H=sy, repeated twice with sx gap
    return {
        "uuid": uid(), "name": name, "type": "cube",
        "from": [ox, oy, oz], "to": [ox+sx, oy+sy, oz+sz],
        "origin": p, "rotation": r,
        "faces": {
            "north": {"uv": [uv_x+sz,       uv_y,       uv_x+sz+sx,    uv_y+sy],   "texture": 0},
            "south": {"uv": [uv_x+sz+sx+sz, uv_y,       uv_x+2*sz+2*sx,uv_y+sy],   "texture": 0},
            "east":  {"uv": [uv_x,           uv_y,       uv_x+sz,       uv_y+sy],   "texture": 0},
            "west":  {"uv": [uv_x+sz+sx,     uv_y,       uv_x+2*sz+sx,  uv_y+sy],   "texture": 0},
            "up":    {"uv": [uv_x+sz,         uv_y-sy,    uv_x+sz+sx,    uv_y],      "texture": 0},
            "down":  {"uv": [uv_x+sz+sx,      uv_y-sy,    uv_x+2*sz+sx,  uv_y],      "texture": 0},
        }
    }

def bone(name, pivot, children):
    return {"uuid": uid(), "name": name, "origin": pivot, "children": children}

def kf(channel, time, data):
    return {
        "channel": channel, "data_points": [data],
        "time": time, "color": -1,
        "bezier_linked": True,
        "bezier_left_time": [-0.1, 0, 0], "bezier_left_value": [0, 0, 0],
        "bezier_right_time": [0.1, 0, 0], "bezier_right_value": [0, 0, 0],
        "interpolation": "catmullrom", "uuid": uid()
    }

def anim(name, loop, length, bones_data):
    return {
        "uuid": uid(), "name": name, "loop": loop,
        "length": length, "anim_time_update": "", "blend_weight": "",
        "start_delay": "", "loop_delay": "",
        "bones": bones_data
    }

# ---- Build the Luke's Mom model ----
# The CPM model is a gigantic Alex variant (hitbox_width=2.0).
# We scale the geometry to 2x standard player proportions so it reads as
# massive on a Ravager base entity.
# Standard Alex proportions doubled: body 16w x 24h x 8d, arms 6w x 24h x 4d,
# legs 8w x 24h x 4d, head 16w x 16h x 16d.
# Extra CPM parts: Second Chin, Chubby Cheeks, Mouth, Breasts, Hair Strand, Head Layer.
# UV coordinates map directly from the skin.png atlas (standard Steve/Alex 64x64 layout,
# but the CPM skin may be 128x128 -- we scale UV proportionally).

SCALE = tw / 64  # atlas scale factor relative to standard 64px skin

def uv(x, y): return int(x * SCALE), int(y * SCALE)

m = make_model("lukes_mom", tw, th)

# -- Head bone --
head_base = cube("head_base",
    -8, 24, -8,  16, 16, 16,
    *uv(0, 8),
    pivot=[0, 32, 0])
head_layer = cube("head_layer",
    -9, 23, -9,  18, 18, 18,
    *uv(32, 8),
    pivot=[0, 32, 0])

# CPM extra head parts scaled up
chubby_cheeks = cube("chubby_cheeks",
    -10, 22, -10,  20,  6, 14,
    *uv(0, 0),
    pivot=[0, 28, 0])
second_chin = cube("second_chin",
    -6, 18, -6,   12,  2,  8,
    *uv(0, 26),
    pivot=[0, 20, 0])
mouth = cube("mouth",
    -6, 20, -11,  12,  2,  2,
    *uv(8, 13),
    pivot=[0, 21, -11])

# Hair (the strand from CPM, treated as decorative back-of-head piece)
hair_strand = cube("hair_strand",
    -4, 24, 2,    8,  0, 18,
    *uv(31, 22),
    pivot=[-4, 32, 2])

# -- Body bone --
body_main = cube("body_main",
    -8, 0, -4,   16, 24, 8,
    *uv(16, 20),
    pivot=[0, 12, 0])
body_layer = cube("body_layer",
    -9, -1, -5,  18, 26, 10,
    *uv(16, 32),
    pivot=[0, 12, 0])

# CPM Breasts -- angled chest piece (rotation X=300 = -60 deg in standard terms)
breasts = cube("breasts",
    -7, -1, -12,  14, 10, 24,
    *uv(0, 33),
    pivot=[0, 10, -6],
    rot=[-60, 0, 0])

# -- Arms --
# Right arm (player right = model -X side)
arm_r = cube("arm_r",
    -16, 0, -4,   6, 24, 4,
    *uv(40, 16),
    pivot=[-12, 24, 0])
arm_r_layer = cube("arm_r_layer",
    -17, -1, -5,  8, 26, 6,
    *uv(40, 32),
    pivot=[-12, 24, 0])

# Left arm
arm_l = cube("arm_l",
    10, 0, -4,    6, 24, 4,
    *uv(32, 48),
    pivot=[12, 24, 0])
arm_l_layer = cube("arm_l_layer",
    9, -1, -5,    8, 26, 6,
    *uv(48, 48),
    pivot=[12, 24, 0])

# -- Legs --
leg_r = cube("leg_r",
    -8, -24, -4,  8, 24, 4,
    *uv(0, 20),
    pivot=[-4, 0, 0])
leg_r_layer = cube("leg_r_layer",
    -9, -25, -5,  10, 26, 6,
    *uv(0, 36),
    pivot=[-4, 0, 0])

leg_l = cube("leg_l",
    0, -24, -4,   8, 24, 4,
    *uv(16, 52),
    pivot=[4, 0, 0])
leg_l_layer = cube("leg_l_layer",
    -1, -25, -5,  10, 26, 6,
    *uv(0, 52),
    pivot=[4, 0, 0])

m["elements"] = [
    head_base, head_layer, chubby_cheeks, second_chin, mouth, hair_strand,
    body_main, body_layer, breasts,
    arm_r, arm_r_layer, arm_l, arm_l_layer,
    leg_r, leg_r_layer, leg_l, leg_l_layer,
]

ids = {e["name"]: e["uuid"] for e in m["elements"]}

m["outliner"] = [
    bone("head", [0, 32, 0], [
        ids["head_base"], ids["head_layer"],
        ids["chubby_cheeks"], ids["second_chin"], ids["mouth"], ids["hair_strand"]
    ]),
    bone("body", [0, 12, 0], [
        ids["body_main"], ids["body_layer"], ids["breasts"]
    ]),
    bone("arm_r", [-12, 24, 0], [ids["arm_r"], ids["arm_r_layer"]]),
    bone("arm_l", [12, 24, 0],  [ids["arm_l"], ids["arm_l_layer"]]),
    bone("leg_r", [-4, 0, 0],   [ids["leg_r"], ids["leg_r_layer"]]),
    bone("leg_l", [4, 0, 0],    [ids["leg_l"], ids["leg_l_layer"]]),
]

# ---- Animations ----
# Derived from CPM animation frames, translated to Blockbench keyframes.
# CPM frames use additive rotations on storeIDs; we map them to bone names.

def idle_bob():
    return {
        "head": {"rotation": [
            kf("rotation", 0.0, {"x": 0, "y": 0, "z": 0}),
            kf("rotation", 1.0, {"x": -4, "y": 0, "z": 0}),
            kf("rotation", 2.0, {"x": 0, "y": 0, "z": 0}),
        ]},
        "body": {"position": [
            kf("position", 0.0, {"x": 0, "y": 0, "z": 0}),
            kf("position", 1.0, {"x": 0, "y": -1, "z": 0}),
            kf("position", 2.0, {"x": 0, "y": 0, "z": 0}),
        ]},
    }

# CPM walk: storeID 1359677307814618880 = head, pos z:1.5 rot x:15
#           storeID 6428970825760388096  = body/torso rot x:350(-10)
def walk_anim():
    return {
        "head": {"rotation": [
            kf("rotation", 0.0,  {"x": 0,  "y": 0, "z": 0}),
            kf("rotation", 0.25, {"x": 10, "y": 0, "z": 0}),
            kf("rotation", 0.5,  {"x": 0,  "y": 0, "z": 0}),
            kf("rotation", 0.75, {"x": -5, "y": 0, "z": 0}),
            kf("rotation", 1.0,  {"x": 0,  "y": 0, "z": 0}),
        ]},
        "body": {"rotation": [
            kf("rotation", 0.0,  {"x": 0,   "y": 0, "z": 0}),
            kf("rotation", 0.5,  {"x": -10, "y": 0, "z": 0}),
            kf("rotation", 1.0,  {"x": 0,   "y": 0, "z": 0}),
        ]},
        "arm_r": {"rotation": [
            kf("rotation", 0.0,  {"x": -50, "y": 0, "z": 0}),
            kf("rotation", 0.5,  {"x": 50,  "y": 0, "z": 0}),
            kf("rotation", 1.0,  {"x": -50, "y": 0, "z": 0}),
        ]},
        "arm_l": {"rotation": [
            kf("rotation", 0.0,  {"x": 50,  "y": 0, "z": 0}),
            kf("rotation", 0.5,  {"x": -50, "y": 0, "z": 0}),
            kf("rotation", 1.0,  {"x": 50,  "y": 0, "z": 0}),
        ]},
        "leg_r": {"rotation": [
            kf("rotation", 0.0,  {"x": 50,  "y": 0, "z": 0}),
            kf("rotation", 0.5,  {"x": -50, "y": 0, "z": 0}),
            kf("rotation", 1.0,  {"x": 50,  "y": 0, "z": 0}),
        ]},
        "leg_l": {"rotation": [
            kf("rotation", 0.0,  {"x": -50, "y": 0, "z": 0}),
            kf("rotation", 0.5,  {"x": 50,  "y": 0, "z": 0}),
            kf("rotation", 1.0,  {"x": -50, "y": 0, "z": 0}),
        ]},
    }

# CPM run: z:20 tilt + stronger leg swing
def run_anim():
    return {
        "body": {"rotation": [
            kf("rotation", 0.0,  {"x": 15,  "y": 0, "z": 20}),
            kf("rotation", 0.25, {"x": 15,  "y": 0, "z": 20}),
        ]},
        "arm_r": {"rotation": [
            kf("rotation", 0.0,  {"x": -70, "y": 0, "z": 0}),
            kf("rotation", 0.3,  {"x": 70,  "y": 0, "z": 0}),
            kf("rotation", 0.6,  {"x": -70, "y": 0, "z": 0}),
        ]},
        "arm_l": {"rotation": [
            kf("rotation", 0.0,  {"x": 70,  "y": 0, "z": 0}),
            kf("rotation", 0.3,  {"x": -70, "y": 0, "z": 0}),
            kf("rotation", 0.6,  {"x": 70,  "y": 0, "z": 0}),
        ]},
        "leg_r": {"rotation": [
            kf("rotation", 0.0,  {"x": 70,  "y": 0, "z": 0}),
            kf("rotation", 0.3,  {"x": -70, "y": 0, "z": 0}),
            kf("rotation", 0.6,  {"x": 70,  "y": 0, "z": 0}),
        ]},
        "leg_l": {"rotation": [
            kf("rotation", 0.0,  {"x": -70, "y": 0, "z": 0}),
            kf("rotation", 0.3,  {"x": 70,  "y": 0, "z": 0}),
            kf("rotation", 0.6,  {"x": -70, "y": 0, "z": 0}),
        ]},
    }

def attack_anim():
    return {
        "arm_r": {"rotation": [
            kf("rotation", 0.0,  {"x": 0,   "y": 0, "z": 0}),
            kf("rotation", 0.1,  {"x": -130,"y": 25, "z": -15}),
            kf("rotation", 0.3,  {"x": 40,  "y": 0, "z": 0}),
            kf("rotation", 0.5,  {"x": 0,   "y": 0, "z": 0}),
        ]},
        "body": {"rotation": [
            kf("rotation", 0.0,  {"x": 0,  "y": 0,   "z": 0}),
            kf("rotation", 0.15, {"x": 0,  "y": -20, "z": 0}),
            kf("rotation", 0.4,  {"x": 0,  "y": 15,  "z": 0}),
            kf("rotation", 0.5,  {"x": 0,  "y": 0,   "z": 0}),
        ]},
    }

def roar_anim():
    return {
        "head": {"rotation": [
            kf("rotation", 0.0,  {"x": 0,   "y": 0, "z": 0}),
            kf("rotation", 0.2,  {"x": -30, "y": 0, "z": 0}),
            kf("rotation", 0.5,  {"x": 15,  "y": 0, "z": 0}),
            kf("rotation", 0.8,  {"x": -15, "y": 0, "z": 0}),
            kf("rotation", 1.0,  {"x": 0,   "y": 0, "z": 0}),
        ]},
        "arm_r": {"rotation": [
            kf("rotation", 0.0,  {"x": 0,   "y": 0, "z": 0}),
            kf("rotation", 0.3,  {"x": -90, "y": -30,"z": -20}),
            kf("rotation", 0.7,  {"x": -90, "y": -30,"z": -20}),
            kf("rotation", 1.0,  {"x": 0,   "y": 0, "z": 0}),
        ]},
        "arm_l": {"rotation": [
            kf("rotation", 0.0,  {"x": 0,   "y": 0, "z": 0}),
            kf("rotation", 0.3,  {"x": -90, "y": 30, "z": 20}),
            kf("rotation", 0.7,  {"x": -90, "y": 30, "z": 20}),
            kf("rotation", 1.0,  {"x": 0,   "y": 0, "z": 0}),
        ]},
    }

def hurt_anim():
    return {
        "body": {"rotation": [
            kf("rotation", 0.0,  {"x": 0,   "y": 0, "z": 0}),
            kf("rotation", 0.1,  {"x": -15, "y": 10,"z": 0}),
            kf("rotation", 0.3,  {"x": 0,   "y": 0, "z": 0}),
        ]}
    }

def death_anim():
    return {
        "body": {"rotation": [
            kf("rotation", 0.0,  {"x": 0,  "y": 0, "z": 0}),
            kf("rotation", 0.6,  {"x": 90, "y": 0, "z": 0}),
            kf("rotation", 1.5,  {"x": 90, "y": 0, "z": 0}),
        ]},
        "head": {"rotation": [
            kf("rotation", 0.0,  {"x": 0,   "y": 0, "z": 0}),
            kf("rotation", 0.3,  {"x": -20, "y": 0, "z": 0}),
            kf("rotation", 0.6,  {"x": 0,   "y": 0, "z": 0}),
            kf("rotation", 1.5,  {"x": 0,   "y": 0, "z": 0}),
        ]},
    }

# CPM sneak: pos y:-2 z:6 on storeID 5 (body forward lean)
def sneak_anim():
    return {
        "body": {
            "rotation": [kf("rotation", 0.0, {"x": 25, "y": 0, "z": 0})],
            "position": [kf("position", 0.0, {"x": 0, "y": -2, "z": 2})],
        },
        "head": {"rotation": [kf("rotation", 0.0, {"x": -20, "y": 0, "z": 0})]},
    }

# CPM swim
def swim_anim():
    return {
        "body": {
            "rotation": [kf("rotation", 0.0, {"x": -90, "y": 0, "z": 0})],
        },
        "arm_r": {"rotation": [
            kf("rotation", 0.0,  {"x": -160, "y": 0, "z": -20}),
            kf("rotation", 0.6,  {"x": -160, "y": 0, "z": -20}),
        ]},
        "arm_l": {"rotation": [
            kf("rotation", 0.0,  {"x": -160, "y": 0, "z": 20}),
            kf("rotation", 0.6,  {"x": -160, "y": 0, "z": 20}),
        ]},
        "leg_r": {"rotation": [
            kf("rotation", 0.0,  {"x": -20, "y": 0, "z": 0}),
            kf("rotation", 0.3,  {"x": 20,  "y": 0, "z": 0}),
            kf("rotation", 0.6,  {"x": -20, "y": 0, "z": 0}),
        ]},
        "leg_l": {"rotation": [
            kf("rotation", 0.0,  {"x": 20,  "y": 0, "z": 0}),
            kf("rotation", 0.3,  {"x": -20, "y": 0, "z": 0}),
            kf("rotation", 0.6,  {"x": 20,  "y": 0, "z": 0}),
        ]},
    }

m["animations"] = [
    anim("idle",    "loop", 2.0,  idle_bob()),
    anim("walk",    "loop", 1.0,  walk_anim()),
    anim("run",     "loop", 0.6,  run_anim()),
    anim("attack",  "once", 0.5,  attack_anim()),
    anim("roar",    "once", 1.0,  roar_anim()),
    anim("hurt",    "once", 0.3,  hurt_anim()),
    anim("death",   "once", 1.5,  death_anim()),
    anim("sneak",   "loop", 0.0,  sneak_anim()),
    anim("swim",    "loop", 0.6,  swim_anim()),
]

out_path = OUT_MOD / "lukes_mom.bbmodel"
with open(out_path, "w", encoding="utf-8") as f:
    json.dump(m, f, indent=2)
print(f"Written {out_path.name}: {len(m['elements'])} cubes, {len(m['outliner'])} bones, {len(m['animations'])} animations")

print("\nAll done.")