"""
gen_lukes_mom_model.py
Generates the lukes_mom.bbmodel Blockbench file for the PoisonousPotatoPaper plugin.

Character: lukes_mom - gigantic intimidating woman boss who spawns in a McDonald's
restaurant when a player eats a burger. Based on TFS-AlexGigantic CPM variant
(2x scale Alex with extra geometry).

Skin atlas: 256x256 (4x standard 64x64 layout).
"""

import json
import os
import uuid

# ---------------------------------------------------------------------------
# Output path
# ---------------------------------------------------------------------------
OUTPUT_PATH = os.path.join(
    os.path.dirname(__file__),
    "..",
    "itemsadder-content",
    "contents",
    "poisonouspotato",
    "models",
    "entity",
    "lukes_mom.bbmodel",
)
OUTPUT_PATH = os.path.normpath(OUTPUT_PATH)

# ---------------------------------------------------------------------------
# Helpers
# ---------------------------------------------------------------------------

def _uuid():
    return str(uuid.uuid4())


def make_cube(name, origin, size, uv_x, uv_y, inflate=0.0, mirror=False, visibility=True):
    """Create a Blockbench cube element dict."""
    ox, oy, oz = origin
    sx, sy, sz = size
    return {
        "name": name,
        "box_uv": True,
        "rescale": False,
        "locked": False,
        "render_order": "default",
        "allow_mirror_modeling": True,
        "from": [ox, oy, oz],
        "to": [ox + sx, oy + sy, oz + sz],
        "autouv": 0,
        "color": 0,
        "inflate": inflate,
        "origin": [ox + sx / 2, oy, oz + sz / 2],
        "uv_offset": [uv_x, uv_y],
        "visibility": visibility,
        "uuid": _uuid(),
        "faces": {
            "north": {"uv": [uv_x, uv_y, uv_x + sz, uv_y + sy], "texture": 0},
            "south": {"uv": [uv_x + sz + sx, uv_y, uv_x + sz + sx + sz, uv_y + sy], "texture": 0},
            "east":  {"uv": [uv_x, uv_y, uv_x + sz, uv_y + sy], "texture": 0},
            "west":  {"uv": [uv_x + sz + sx, uv_y, uv_x + sz + sx + sz, uv_y + sy], "texture": 0},
            "up":    {"uv": [uv_x + sz, uv_y, uv_x + sz + sx, uv_y + sz], "texture": 0},
            "down":  {"uv": [uv_x + sz + sx, uv_y, uv_x + sz + sx + sx, uv_y + sz], "texture": 0},
        },
    }


def make_bone(name, pivot, rotation=None, children=None):
    """Create a Blockbench group (bone) dict."""
    bone = {
        "name": name,
        "origin": pivot,
        "rotation": rotation if rotation else [0, 0, 0],
        "bedrock_binding": "",
        "color": 0,
        "uuid": _uuid(),
        "export": True,
        "isOpen": True,
        "locked": False,
        "visibility": True,
        "autouv": 0,
        "children": children if children else [],
    }
    return bone


# ---------------------------------------------------------------------------
# Cubes  (all coords: origin = bottom-left-front corner, size = w/h/d)
# Atlas is 256x256; UVs already given in 256-space.
# Standard Alex body layout scaled 4x.
# ---------------------------------------------------------------------------

# HEAD group
c_head = make_cube("head",        origin=[-8, 24, -8], size=[16, 16, 16], uv_x=0,   uv_y=32)
c_head_layer = make_cube("head_layer", origin=[-9, 23, -9], size=[18, 18, 18], uv_x=128, uv_y=32, inflate=0.5)

# Extra head geometry
c_cheeks = make_cube("chubby_cheeks",  origin=[-10, 28, -10], size=[20, 6, 14], uv_x=0,   uv_y=0)
c_chin2  = make_cube("second_chin",   origin=[-6,  22, -6],  size=[12, 2,  8], uv_x=64,  uv_y=0)
c_mouth  = make_cube("mouth",         origin=[-6,  26, -9],  size=[12, 2,  2], uv_x=96,  uv_y=0)
c_hair   = make_cube("hair_strand",   origin=[-8,  40, -4],  size=[16, 4,  2], uv_x=192, uv_y=0)

# BODY group
c_body       = make_cube("body",       origin=[-8, 0, -4],  size=[16, 24, 8],  uv_x=64,  uv_y=80)
c_body_layer = make_cube("body_layer", origin=[-9, -1, -5], size=[18, 26, 10], uv_x=64,  uv_y=128, inflate=0.5)
# Breasts: front chest extra cube, slight downward angle (rotation applied on bone level)
c_breasts    = make_cube("breasts",    origin=[-7, 8, -8],  size=[14, 10, 4],  uv_x=128, uv_y=80)

# ARM_R group  (right arm = -x side)
c_arm_r       = make_cube("arm_r",       origin=[-4, 0, -2], size=[6, 24, 4], uv_x=160, uv_y=64)
c_arm_r_layer = make_cube("arm_r_layer", origin=[-4.5, -0.5, -2.5], size=[7, 25, 5], uv_x=192, uv_y=64, inflate=0.5)

# ARM_L group  (left arm = +x side)
c_arm_l       = make_cube("arm_l",       origin=[-2, 0, -2], size=[6, 24, 4], uv_x=128, uv_y=192)
c_arm_l_layer = make_cube("arm_l_layer", origin=[-2.5, -0.5, -2.5], size=[7, 25, 5], uv_x=160, uv_y=192, inflate=0.5)

# LEG_R group
c_leg_r       = make_cube("leg_r",       origin=[-4, 0, -2], size=[8, 24, 4], uv_x=0,   uv_y=80)
c_leg_r_layer = make_cube("leg_r_layer", origin=[-4.5, -0.5, -2.5], size=[9, 25, 5], uv_x=0, uv_y=128, inflate=0.5)

# LEG_L group
c_leg_l       = make_cube("leg_l",       origin=[-4, 0, -2], size=[8, 24, 4], uv_x=64,  uv_y=208)
c_leg_l_layer = make_cube("leg_l_layer", origin=[-4.5, -0.5, -2.5], size=[9, 25, 5], uv_x=96, uv_y=208, inflate=0.5)

# ---------------------------------------------------------------------------
# Gather all cube UUIDs in a flat list (Blockbench elements array)
# ---------------------------------------------------------------------------
ALL_CUBES = [
    c_head, c_head_layer, c_cheeks, c_chin2, c_mouth, c_hair,
    c_body, c_body_layer, c_breasts,
    c_arm_r, c_arm_r_layer,
    c_arm_l, c_arm_l_layer,
    c_leg_r, c_leg_r_layer,
    c_leg_l, c_leg_l_layer,
]

# ---------------------------------------------------------------------------
# Bone hierarchy  (outliner)
# Pivot points in 2x scale space (player standing, feet at y=0):
#   head   [0, 48, 0]  (neck top = body top)
#   body   [0, 24, 0]  (waist)
#   arm_r  [-12, 48, 0]
#   arm_l  [12, 48, 0]
#   leg_r  [-4, 24, 0]  (hip joint)
#   leg_l  [4, 24, 0]
# ---------------------------------------------------------------------------

bone_head = make_bone(
    "head", pivot=[0, 48, 0],
    children=[
        c_head["uuid"], c_head_layer["uuid"],
        c_cheeks["uuid"], c_chin2["uuid"], c_mouth["uuid"], c_hair["uuid"],
    ],
)

# Breasts sub-bone parented to body, rotated x=-60 degrees
bone_breasts = make_bone(
    "breasts_bone", pivot=[0, 24, 0], rotation=[-60, 0, 0],
    children=[c_breasts["uuid"]],
)
bone_breasts["uuid"] = _uuid()

bone_body = make_bone(
    "body", pivot=[0, 24, 0],
    children=[
        c_body["uuid"], c_body_layer["uuid"],
        bone_breasts,
    ],
)

bone_arm_r = make_bone(
    "arm_r", pivot=[-12, 48, 0],
    children=[c_arm_r["uuid"], c_arm_r_layer["uuid"]],
)

bone_arm_l = make_bone(
    "arm_l", pivot=[12, 48, 0],
    children=[c_arm_l["uuid"], c_arm_l_layer["uuid"]],
)

bone_leg_r = make_bone(
    "leg_r", pivot=[-4, 24, 0],
    children=[c_leg_r["uuid"], c_leg_r_layer["uuid"]],
)

bone_leg_l = make_bone(
    "leg_l", pivot=[4, 24, 0],
    children=[c_leg_l["uuid"], c_leg_l_layer["uuid"]],
)

OUTLINER = [bone_head, bone_body, bone_arm_r, bone_arm_l, bone_leg_r, bone_leg_l]

# ---------------------------------------------------------------------------
# Animations
# All use catmullrom interpolation.
# Bone channel format: {"timestamp": {"post": [rx, ry, rz], "interpolation": "catmullrom"}}
# ---------------------------------------------------------------------------

def kf(t, rx=0.0, ry=0.0, rz=0.0, tx=0.0, ty=0.0, tz=0.0, interp="catmullrom"):
    """Return (timestamp_str, rotation_channel_entry) tuple."""
    return str(round(t, 4)), {
        "post": [rx, ry, rz],
        "interpolation": interp,
    }


def kf_pos(t, tx=0.0, ty=0.0, tz=0.0, interp="catmullrom"):
    return str(round(t, 4)), {
        "post": [tx, ty, tz],
        "interpolation": interp,
    }


def anim(name, loop, length, bones_channels):
    """
    bones_channels: dict of bone_name -> {"rotation": {ts: ...}, "position": {ts: ...}}
    """
    anim_bones = {}
    for bone_name, channels in bones_channels.items():
        anim_bones[bone_name] = {}
        if "rotation" in channels:
            anim_bones[bone_name]["rotation"] = {
                ts: entry for ts, entry in channels["rotation"]
            }
        if "position" in channels:
            anim_bones[bone_name]["position"] = {
                ts: entry for ts, entry in channels["position"]
            }
    return {
        "uuid": _uuid(),
        "name": name,
        "loop": loop,          # "loop" | "once" | "hold"
        "override": False,
        "anim_time_update": "",
        "blend_weight": "",
        "length": length,
        "snapping": 24,
        "selected": False,
        "saved": True,
        "path": "",
        "bones": anim_bones,
    }


# ---- 1. IDLE (loop 2.0s gentle bob) ----
anim_idle = anim("idle", "loop", 2.0, {
    "body": {
        "rotation": [
            kf(0.0,  rx=0.0),
            kf(1.0,  rx=1.5),
            kf(2.0,  rx=0.0),
        ],
        "position": [
            kf_pos(0.0,  ty=0.0),
            kf_pos(1.0,  ty=-0.5),
            kf_pos(2.0,  ty=0.0),
        ],
    },
    "head": {
        "rotation": [
            kf(0.0,  rx=0.0,  ry=0.0),
            kf(0.5,  rx=1.0,  ry=1.0),
            kf(1.0,  rx=0.0,  ry=0.0),
            kf(1.5,  rx=-0.5, ry=-1.0),
            kf(2.0,  rx=0.0,  ry=0.0),
        ],
    },
    "arm_r": {
        "rotation": [
            kf(0.0,  rz=4.0),
            kf(1.0,  rz=5.0),
            kf(2.0,  rz=4.0),
        ],
    },
    "arm_l": {
        "rotation": [
            kf(0.0,  rz=-4.0),
            kf(1.0,  rz=-5.0),
            kf(2.0,  rz=-4.0),
        ],
    },
})

# ---- 2. WALK (loop 1.0s full limb swing) ----
anim_walk = anim("walk", "loop", 1.0, {
    "body": {
        "rotation": [
            kf(0.0,  ry=0.0),
            kf(0.25, ry=4.0),
            kf(0.5,  ry=0.0),
            kf(0.75, ry=-4.0),
            kf(1.0,  ry=0.0),
        ],
    },
    "head": {
        "rotation": [
            kf(0.0,  ry=0.0),
            kf(0.25, ry=-4.0),
            kf(0.5,  ry=0.0),
            kf(0.75, ry=4.0),
            kf(1.0,  ry=0.0),
        ],
    },
    "arm_r": {
        "rotation": [
            kf(0.0,  rx=30.0),
            kf(0.5,  rx=-30.0),
            kf(1.0,  rx=30.0),
        ],
    },
    "arm_l": {
        "rotation": [
            kf(0.0,  rx=-30.0),
            kf(0.5,  rx=30.0),
            kf(1.0,  rx=-30.0),
        ],
    },
    "leg_r": {
        "rotation": [
            kf(0.0,  rx=-30.0),
            kf(0.5,  rx=30.0),
            kf(1.0,  rx=-30.0),
        ],
    },
    "leg_l": {
        "rotation": [
            kf(0.0,  rx=30.0),
            kf(0.5,  rx=-30.0),
            kf(1.0,  rx=30.0),
        ],
    },
    "body": {
        "position": [
            kf_pos(0.0,  ty=0.0),
            kf_pos(0.25, ty=-1.0),
            kf_pos(0.5,  ty=0.0),
            kf_pos(0.75, ty=-1.0),
            kf_pos(1.0,  ty=0.0),
        ],
    },
})

# ---- 3. RUN (loop 0.6s aggressive swing) ----
anim_run = anim("run", "loop", 0.6, {
    "body": {
        "rotation": [
            kf(0.0,  rx=-15.0, ry=0.0),
            kf(0.15, rx=-15.0, ry=6.0),
            kf(0.3,  rx=-15.0, ry=0.0),
            kf(0.45, rx=-15.0, ry=-6.0),
            kf(0.6,  rx=-15.0, ry=0.0),
        ],
        "position": [
            kf_pos(0.0,  ty=0.0),
            kf_pos(0.15, ty=-2.0),
            kf_pos(0.3,  ty=0.0),
            kf_pos(0.45, ty=-2.0),
            kf_pos(0.6,  ty=0.0),
        ],
    },
    "head": {
        "rotation": [
            kf(0.0,  rx=15.0),
        ],
    },
    "arm_r": {
        "rotation": [
            kf(0.0,  rx=55.0),
            kf(0.3,  rx=-55.0),
            kf(0.6,  rx=55.0),
        ],
    },
    "arm_l": {
        "rotation": [
            kf(0.0,  rx=-55.0),
            kf(0.3,  rx=55.0),
            kf(0.6,  rx=-55.0),
        ],
    },
    "leg_r": {
        "rotation": [
            kf(0.0,  rx=-60.0),
            kf(0.3,  rx=60.0),
            kf(0.6,  rx=-60.0),
        ],
    },
    "leg_l": {
        "rotation": [
            kf(0.0,  rx=60.0),
            kf(0.3,  rx=-60.0),
            kf(0.6,  rx=60.0),
        ],
    },
})

# ---- 4. ATTACK (once 0.5s arm strike) ----
anim_attack = anim("attack", "once", 0.5, {
    "arm_r": {
        "rotation": [
            kf(0.0,  rx=-90.0, rz=5.0),
            kf(0.1,  rx=-130.0, rz=10.0),
            kf(0.3,  rx=20.0,  rz=5.0),
            kf(0.5,  rx=0.0,   rz=5.0),
        ],
    },
    "body": {
        "rotation": [
            kf(0.0,  ry=-15.0),
            kf(0.15, ry=-20.0),
            kf(0.3,  ry=5.0),
            kf(0.5,  ry=0.0),
        ],
    },
    "head": {
        "rotation": [
            kf(0.0,  ry=15.0),
            kf(0.15, ry=20.0),
            kf(0.3,  ry=-5.0),
            kf(0.5,  ry=0.0),
        ],
    },
})

# ---- 5. ROAR (once 1.0s both arms raised head back) ----
anim_roar = anim("roar", "once", 1.0, {
    "head": {
        "rotation": [
            kf(0.0,  rx=0.0),
            kf(0.2,  rx=-35.0),
            kf(0.5,  rx=-40.0),
            kf(0.8,  rx=-30.0),
            kf(1.0,  rx=0.0),
        ],
    },
    "arm_r": {
        "rotation": [
            kf(0.0,  rx=0.0,   rz=5.0),
            kf(0.2,  rx=-130.0, rz=-30.0),
            kf(0.5,  rx=-140.0, rz=-40.0),
            kf(0.8,  rx=-130.0, rz=-30.0),
            kf(1.0,  rx=0.0,   rz=5.0),
        ],
    },
    "arm_l": {
        "rotation": [
            kf(0.0,  rx=0.0,   rz=-5.0),
            kf(0.2,  rx=-130.0, rz=30.0),
            kf(0.5,  rx=-140.0, rz=40.0),
            kf(0.8,  rx=-130.0, rz=30.0),
            kf(1.0,  rx=0.0,   rz=-5.0),
        ],
    },
    "body": {
        "rotation": [
            kf(0.0,  rx=0.0),
            kf(0.2,  rx=-10.0),
            kf(0.5,  rx=-15.0),
            kf(0.8,  rx=-10.0),
            kf(1.0,  rx=0.0),
        ],
        "position": [
            kf_pos(0.0,  ty=0.0),
            kf_pos(0.5,  ty=2.0),
            kf_pos(1.0,  ty=0.0),
        ],
    },
})

# ---- 6. HURT (once 0.3s body flinch) ----
anim_hurt = anim("hurt", "once", 0.3, {
    "body": {
        "rotation": [
            kf(0.0,  rx=0.0),
            kf(0.1,  rx=-20.0),
            kf(0.2,  rx=10.0),
            kf(0.3,  rx=0.0),
        ],
        "position": [
            kf_pos(0.0,  ty=0.0),
            kf_pos(0.1,  ty=3.0),
            kf_pos(0.3,  ty=0.0),
        ],
    },
    "head": {
        "rotation": [
            kf(0.0,  rx=0.0),
            kf(0.1,  rx=20.0),
            kf(0.2,  rx=-5.0),
            kf(0.3,  rx=0.0),
        ],
    },
    "arm_r": {
        "rotation": [
            kf(0.0,  rx=0.0),
            kf(0.1,  rx=-30.0, rz=-15.0),
            kf(0.3,  rx=0.0,   rz=0.0),
        ],
    },
    "arm_l": {
        "rotation": [
            kf(0.0,  rx=0.0),
            kf(0.1,  rx=-30.0, rz=15.0),
            kf(0.3,  rx=0.0,   rz=0.0),
        ],
    },
})

# ---- 7. DEATH (once 1.5s fall backwards) ----
anim_death = anim("death", "once", 1.5, {
    "body": {
        "rotation": [
            kf(0.0,  rx=0.0),
            kf(0.5,  rx=-30.0),
            kf(1.0,  rx=-75.0),
            kf(1.5,  rx=-90.0),
        ],
        "position": [
            kf_pos(0.0,  ty=0.0),
            kf_pos(0.5,  ty=-4.0),
            kf_pos(1.0,  ty=-16.0),
            kf_pos(1.5,  ty=-24.0),
        ],
    },
    "head": {
        "rotation": [
            kf(0.0,  rx=0.0),
            kf(0.5,  rx=20.0),
            kf(1.0,  rx=30.0),
            kf(1.5,  rx=15.0),
        ],
    },
    "arm_r": {
        "rotation": [
            kf(0.0,  rx=0.0,   rz=5.0),
            kf(0.5,  rx=-20.0, rz=30.0),
            kf(1.5,  rx=-20.0, rz=80.0),
        ],
    },
    "arm_l": {
        "rotation": [
            kf(0.0,  rx=0.0,   rz=-5.0),
            kf(0.5,  rx=-20.0, rz=-30.0),
            kf(1.5,  rx=-20.0, rz=-80.0),
        ],
    },
    "leg_r": {
        "rotation": [
            kf(0.0,  rx=0.0),
            kf(0.5,  rx=20.0),
            kf(1.5,  rx=10.0),
        ],
    },
    "leg_l": {
        "rotation": [
            kf(0.0,  rx=0.0),
            kf(0.5,  rx=20.0),
            kf(1.5,  rx=10.0),
        ],
    },
})

# ---- 8. SNEAK (loop forward lean) ----
anim_sneak = anim("sneak", "loop", 1.0, {
    "body": {
        "rotation": [
            kf(0.0,  rx=25.0),
            kf(0.5,  rx=27.0),
            kf(1.0,  rx=25.0),
        ],
        "position": [
            kf_pos(0.0,  ty=-6.0, tz=2.0),
        ],
    },
    "head": {
        "rotation": [
            kf(0.0,  rx=-25.0),
        ],
    },
    "arm_r": {
        "rotation": [
            kf(0.0,  rx=-15.0, rz=5.0),
            kf(0.5,  rx=-20.0, rz=5.0),
            kf(1.0,  rx=-15.0, rz=5.0),
        ],
    },
    "arm_l": {
        "rotation": [
            kf(0.0,  rx=-15.0, rz=-5.0),
            kf(0.5,  rx=-20.0, rz=-5.0),
            kf(1.0,  rx=-15.0, rz=-5.0),
        ],
    },
    "leg_r": {
        "rotation": [
            kf(0.0,  rx=-15.0),
            kf(0.5,  rx=-20.0),
            kf(1.0,  rx=-15.0),
        ],
    },
    "leg_l": {
        "rotation": [
            kf(0.0,  rx=-15.0),
            kf(0.5,  rx=-20.0),
            kf(1.0,  rx=-15.0),
        ],
    },
})

# ---- 9. SWIM (loop horizontal rotation) ----
anim_swim = anim("swim", "loop", 1.0, {
    "body": {
        "rotation": [
            kf(0.0,  rx=-90.0),
        ],
        "position": [
            kf_pos(0.0,  ty=0.0),
            kf_pos(0.5,  ty=-2.0),
            kf_pos(1.0,  ty=0.0),
        ],
    },
    "head": {
        "rotation": [
            kf(0.0,  rx=90.0),
            kf(0.5,  rx=80.0),
            kf(1.0,  rx=90.0),
        ],
    },
    "arm_r": {
        "rotation": [
            kf(0.0,  rx=-150.0, rz=20.0),
            kf(0.5,  rx=-140.0, rz=25.0),
            kf(1.0,  rx=-150.0, rz=20.0),
        ],
    },
    "arm_l": {
        "rotation": [
            kf(0.0,  rx=-150.0, rz=-20.0),
            kf(0.5,  rx=-140.0, rz=-25.0),
            kf(1.0,  rx=-150.0, rz=-20.0),
        ],
    },
    "leg_r": {
        "rotation": [
            kf(0.0,  rx=-20.0),
            kf(0.25, rx=-35.0),
            kf(0.5,  rx=-20.0),
            kf(0.75, rx=-5.0),
            kf(1.0,  rx=-20.0),
        ],
    },
    "leg_l": {
        "rotation": [
            kf(0.0,  rx=-5.0),
            kf(0.25, rx=-20.0),
            kf(0.5,  rx=-35.0),
            kf(0.75, rx=-20.0),
            kf(1.0,  rx=-5.0),
        ],
    },
})

ANIMATIONS = [
    anim_idle, anim_walk, anim_run, anim_attack, anim_roar,
    anim_hurt, anim_death, anim_sneak, anim_swim,
]

# ---------------------------------------------------------------------------
# Texture entry
# ---------------------------------------------------------------------------
TEXTURE = {
    "path": "lukes_mom.png",
    "name": "lukes_mom.png",
    "folder": "entity",
    "namespace": "poisonouspotato",
    "id": "0",
    "particle": False,
    "render_mode": "default",
    "render_sides": "auto",
    "frame_time": 1,
    "frame_order_type": "loop",
    "frame_order": "",
    "frame_interpolate": False,
    "visible": True,
    "internal": True,
    "saved": False,
    "uuid": _uuid(),
    "source": "data:image/png;base64,",  # placeholder, artist fills in
}

# ---------------------------------------------------------------------------
# Full model dict
# ---------------------------------------------------------------------------
MODEL = {
    "meta": {
        "format_version": "4.5",
        "model_format": "free",
        "box_uv": True,
    },
    "name": "lukes_mom",
    "geometry_name": "",
    "visible_box": [1, 1, 0],
    "variable_placeholders": "",
    "variable_placeholder_buttons": [],
    "timeline_setups": [],
    "unhandled_root_fields": {},
    "resolution": {
        "width": 256,
        "height": 256,
    },
    "elements": ALL_CUBES,
    "outliner": OUTLINER,
    "textures": [TEXTURE],
    "animations": ANIMATIONS,
    "animation_controllers": [],
    "backgrounds": {},
}

# ---------------------------------------------------------------------------
# Write output
# ---------------------------------------------------------------------------
os.makedirs(os.path.dirname(OUTPUT_PATH), exist_ok=True)
with open(OUTPUT_PATH, "w", encoding="utf-8") as fh:
    json.dump(MODEL, fh, indent=2, ensure_ascii=False)

file_size = os.path.getsize(OUTPUT_PATH)
print(f"[gen_lukes_mom_model] Written: {OUTPUT_PATH}")
print(f"[gen_lukes_mom_model] File size: {file_size:,} bytes")
assert file_size > 30000, f"Output file too small: {file_size} bytes"
print("[gen_lukes_mom_model] DONE - all checks passed.")
