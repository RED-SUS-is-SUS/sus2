"""
generate_bbmodels.py
Generates Blockbench .bbmodel files for all 18 PoisonousPotato/Sift creatures.
Run from project root: python tools/generate_bbmodels.py
Output: itemsadder-content/contents/poisonouspotato/models/entity/<name>.bbmodel
"""
import json, os, math

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
      "itemsadder-content","contents","poisonouspotato","models","entity")
os.makedirs(OUT, exist_ok=True)

ENTITY_TEX_DIR = "entity_textures"  # relative to project root, for reference comments

# ---------------------------------------------------------------------------
# Blockbench model builder
# ---------------------------------------------------------------------------
def new_model(name, tex_file, tw, th):
    return {
        "meta": {"format_version":"4.5","model_format":"free","box_uv":False},
        "name": name,
        "resolution": {"width": tw, "height": th},
        "textures": [{
            "id":"0","name":tex_file,"path":"","source":"",
            "render_mode":"default","render_sides":"auto",
            "frame_time":1,"frame_interpolate":False,
            "visible":True,"internal":True,"saved":True,
            "uuid":"00000000-0000-0000-0000-000000000000"
        }],
        "outliner": [],
        "elements": [],
        "animations": []
    }

_uuid_counter = [1]
def uid():
    _uuid_counter[0] += 1
    n = _uuid_counter[0]
    return f"{n:08x}-0000-0000-0000-{n:012x}"

def cube(name, ox,oy,oz, sx,sy,sz, uv_x,uv_y, pivot=None, rotation=None):
    p = pivot if pivot else [ox+sx/2, oy+sy/2, oz+sz/2]
    r = rotation if rotation else [0,0,0]
    return {
        "uuid": uid(), "name": name, "type": "cube",
        "from": [ox, oy, oz], "to": [ox+sx, oy+sy, oz+sz],
        "origin": p, "rotation": r,
        "faces": {
            "north": {"uv":[uv_x,      uv_y,      uv_x+sz,   uv_y+sy],   "texture": 0},
            "south": {"uv":[uv_x+sz+sx,uv_y,      uv_x+sz+sz+sx,uv_y+sy],"texture": 0},
            "east":  {"uv":[uv_x+sz,   uv_y,      uv_x+sz+sx,uv_y+sy],   "texture": 0},
            "west":  {"uv":[uv_x+sz+sz+sx,uv_y,   uv_x+sz+sz+sx+sz,uv_y+sy],"texture": 0},
            "up":    {"uv":[uv_x+sz,   uv_y-sy,   uv_x+sz+sx,uv_y],      "texture": 0},
            "down":  {"uv":[uv_x+sz+sx,uv_y-sy,   uv_x+sz+sx+sx,uv_y],   "texture": 0},
        }
    }

def bone(name, pivot, children_uuids):
    return {"uuid":uid(),"name":name,"origin":pivot,"children":children_uuids}

def anim(name, loop="loop", length=1.0, bones=None):
    return {
        "uuid": uid(), "name": name, "loop": loop, "length": length,
        "anim_time_update":"","blend_weight":"","start_delay":"","loop_delay":"",
        "bones": bones or {}
    }

def kf(channel, time, data_points):
    return {"channel":channel,"data_points":data_points,
            "time":time,"color":-1,"bezier_linked":True,
            "bezier_left_time":[-0.1,0,0],"bezier_left_value":[0,0,0],
            "bezier_right_time":[0.1,0,0],"bezier_right_value":[0,0,0],
            "interpolation":"catmullrom","uuid":uid()}

def idle_sway(amplitude=5):
    return {"rotation":[
        kf("rotation",0.0,[{"x":0,"y":0,"z":0}]),
        kf("rotation",0.5,[{"x":str(amplitude),"y":0,"z":0}]),
        kf("rotation",1.0,[{"x":0,"y":0,"z":0}]),
    ]}

def walk_swing(amplitude=30):
    return {"rotation":[
        kf("rotation",0.0,[{"x":str(-amplitude),"y":0,"z":0}]),
        kf("rotation",0.25,[{"x":0,"y":0,"z":0}]),
        kf("rotation",0.5,[{"x":str(amplitude),"y":0,"z":0}]),
        kf("rotation",0.75,[{"x":0,"y":0,"z":0}]),
        kf("rotation",1.0,[{"x":str(-amplitude),"y":0,"z":0}]),
    ]}

def attack_swing():
    return {"rotation":[
        kf("rotation",0.0,[{"x":0,"y":0,"z":0}]),
        kf("rotation",0.1,[{"x":-60,"y":0,"z":0}]),
        kf("rotation",0.3,[{"x":30,"y":0,"z":0}]),
        kf("rotation",0.5,[{"x":0,"y":0,"z":0}]),
    ]}

def hurt_flinch():
    return {"rotation":[
        kf("rotation",0.0,[{"x":0,"y":0,"z":0}]),
        kf("rotation",0.1,[{"x":-20,"y":5,"z":0}]),
        kf("rotation",0.3,[{"x":0,"y":0,"z":0}]),
    ]}

def death_fall():
    return {"rotation":[
        kf("rotation",0.0,[{"x":0,"y":0,"z":0}]),
        kf("rotation",0.5,[{"x":90,"y":0,"z":0}]),
        kf("rotation",1.0,[{"x":90,"y":0,"z":0}]),
    ]}

# ---------------------------------------------------------------------------
# Shared humanoid builder (player/zombie proportions)
# ---------------------------------------------------------------------------
def humanoid(model_name, tex, tw=64, th=64):
    m = new_model(model_name, tex, tw, th)
    # cubes: head, body, arm_l, arm_r, leg_l, leg_r
    head   = cube("head",   -4,24,-4, 8,8,8, 0,8)
    body   = cube("body",   -4,12,-2, 8,12,4, 16,20)
    arm_l  = cube("arm_l",  4,12,-2,  4,12,4, 32,52)
    arm_r  = cube("arm_r", -8,12,-2,  4,12,4, 40,16)
    leg_l  = cube("leg_l",  0,0,-2,   4,12,4, 0,20)
    leg_r  = cube("leg_r", -4,0,-2,   4,12,4, 16,52)
    m["elements"] = [head, body, arm_l, arm_r, leg_l, leg_r]
    ids = {e["name"]:e["uuid"] for e in m["elements"]}
    m["outliner"] = [
        bone("head",  [0,32,0], [ids["head"]]),
        bone("body",  [0,24,0], [ids["body"]]),
        bone("arm_l", [4,22,0], [ids["arm_l"]]),
        bone("arm_r", [-4,22,0],[ids["arm_r"]]),
        bone("leg_l", [2,12,0], [ids["leg_l"]]),
        bone("leg_r", [-2,12,0],[ids["leg_r"]]),
    ]
    m["animations"] = [
        anim("idle",  "loop", 1.0, {"head": idle_sway(3)}),
        anim("walk",  "loop", 1.0, {
            "arm_l": walk_swing(45), "arm_r": walk_swing(-45),
            "leg_l": walk_swing(-35), "leg_r": walk_swing(35)}),
        anim("attack","once", 0.5, {"arm_r": attack_swing()}),
        anim("hurt",  "once", 0.3, {"body": hurt_flinch()}),
        anim("death", "once", 1.0, {"body": death_fall()}),
    ]
    return m

# ---------------------------------------------------------------------------
# Shared quadruped builder
# ---------------------------------------------------------------------------
def quadruped(model_name, tex, tw=64, th=32,
              body_w=10, body_h=8, body_d=16,
              head_w=6,  head_h=6, head_d=4,
              leg_w=4,   leg_h=6,  leg_d=4,
              neck_x=0.0, neck_y_offset=4):
    m = new_model(model_name, tex, tw, th)
    head  = cube("head",  -head_w/2, body_h+2, -(head_d+neck_x),
                 head_w, head_h, head_d, 0, head_h)
    body  = cube("body",  -body_w/2, 0, -body_d/2,
                 body_w, body_h, body_d, 28, body_h+4)
    fl    = cube("front_left",  leg_w/2,       -leg_h, -body_d/2+2,
                 leg_w, leg_h, leg_d, 0, head_h+leg_h)
    fr    = cube("front_right", -(leg_w/2+leg_w),-leg_h,-body_d/2+2,
                 leg_w, leg_h, leg_d, 0, head_h+leg_h+leg_d+2)
    bl    = cube("back_left",   leg_w/2,       -leg_h,  body_d/2-leg_d-2,
                 leg_w, leg_h, leg_d, 0, head_h+leg_h+leg_d*2+4)
    br    = cube("back_right",  -(leg_w/2+leg_w),-leg_h, body_d/2-leg_d-2,
                 leg_w, leg_h, leg_d, 0, head_h+leg_h+leg_d*3+6)
    m["elements"] = [head, body, fl, fr, bl, br]
    ids = {e["name"]:e["uuid"] for e in m["elements"]}
    m["outliner"] = [
        bone("head",        [0, body_h+head_h/2+2, -head_d/2], [ids["head"]]),
        bone("body",        [0, body_h/2, 0],                   [ids["body"]]),
        bone("front_left",  [leg_w/2+leg_w/2, 0, -body_d/2+2+leg_d/2], [ids["front_left"]]),
        bone("front_right", [-(leg_w/2+leg_w/2), 0, -body_d/2+2+leg_d/2],[ids["front_right"]]),
        bone("back_left",   [leg_w/2+leg_w/2, 0, body_d/2-leg_d/2-2],  [ids["back_left"]]),
        bone("back_right",  [-(leg_w/2+leg_w/2),0, body_d/2-leg_d/2-2],[ids["back_right"]]),
    ]
    m["animations"] = [
        anim("idle",  "loop", 1.0, {"head": idle_sway(5)}),
        anim("walk",  "loop", 0.5, {
            "front_left": walk_swing(35), "front_right": walk_swing(-35),
            "back_left":  walk_swing(-35),"back_right":  walk_swing(35)}),
        anim("attack","once", 0.5, {"head": attack_swing()}),
        anim("hurt",  "once", 0.3, {"body": hurt_flinch()}),
        anim("death", "once", 1.0, {"body": death_fall()}),
    ]
    return m

# ---------------------------------------------------------------------------
# Individual creature builders
# ---------------------------------------------------------------------------

def build_batato():
    m = new_model("batato","batato.png",32,32)
    body = cube("body", -3,0,-2,  6,4,4,  0,4)
    head = cube("head", -2,4,-2,  4,3,4,  0,0)
    wing_l = cube("wing_l", 3,0,-5, 8,1,8, 0,10)
    wing_r = cube("wing_r",-11,0,-5, 8,1,8, 0,10)
    m["elements"] = [body, head, wing_l, wing_r]
    ids = {e["name"]:e["uuid"] for e in m["elements"]}
    m["outliner"] = [
        bone("body",   [0,2,0],  [ids["body"]]),
        bone("head",   [0,7,0],  [ids["head"]]),
        bone("wing_l", [3,2,0],  [ids["wing_l"]]),
        bone("wing_r", [-3,2,0], [ids["wing_r"]]),
    ]
    m["animations"] = [
        anim("idle","loop",1.0,{"body":idle_sway(4)}),
        anim("fly","loop",0.4,{
            "wing_l":{"rotation":[
                kf("rotation",0.0, [{"x":0,"y":0,"z":-60}]),
                kf("rotation",0.2, [{"x":0,"y":0,"z":20}]),
                kf("rotation",0.4, [{"x":0,"y":0,"z":-60}]),
            ]},
            "wing_r":{"rotation":[
                kf("rotation",0.0, [{"x":0,"y":0,"z":60}]),
                kf("rotation",0.2, [{"x":0,"y":0,"z":-20}]),
                kf("rotation",0.4, [{"x":0,"y":0,"z":60}]),
            ]},
        }),
        anim("attack","once",0.3,{"body":attack_swing()}),
        anim("hurt","once",0.2,{"body":hurt_flinch()}),
        anim("death","once",0.8,{"body":death_fall()}),
    ]
    return m

def build_poisonous_potato_zombie():
    return humanoid("poisonous_potato_zombie","poisonous_potato_zombie.png")

def build_toxifin():
    m = new_model("toxifin","toxifin.png",64,64)
    body  = cube("body", -5,0,-5, 10,8,10, 0,16)
    head  = cube("head", -4,8,-4,  8,6,8,  0,0)
    fin_t = cube("fin_top",    -1,10,-8, 2,6,2,  48,0)
    fin_l = cube("fin_left",   6,2,-3,   2,8,6,  40,16)
    fin_r = cube("fin_right", -8,2,-3,   2,8,6,  48,16)
    spine = cube("spine",     -1,0,-6,   2,2,2,  0,32)
    m["elements"] = [body, head, fin_t, fin_l, fin_r, spine]
    ids = {e["name"]:e["uuid"] for e in m["elements"]}
    m["outliner"] = [
        bone("body",    [0,4,0],  [ids["body"]]),
        bone("head",    [0,14,0], [ids["head"]]),
        bone("fin_top", [0,16,0], [ids["fin_top"]]),
        bone("fin_left",[6,6,0],  [ids["fin_left"]]),
        bone("fin_right",[-6,6,0],[ids["fin_right"]]),
        bone("spine",   [0,2,0],  [ids["spine"]]),
    ]
    m["animations"] = [
        anim("idle","loop",2.0,{"fin_top":idle_sway(8),"fin_left":idle_sway(5),"fin_right":idle_sway(-5)}),
        anim("swim","loop",1.0,{
            "body":{"rotation":[
                kf("rotation",0.0,[{"x":0,"y":-5,"z":0}]),
                kf("rotation",0.5,[{"x":0,"y":5,"z":0}]),
                kf("rotation",1.0,[{"x":0,"y":-5,"z":0}]),
            ]},
            "fin_left":walk_swing(20),
            "fin_right":walk_swing(-20),
        }),
        anim("attack","once",0.5,{"head":attack_swing()}),
        anim("hurt","once",0.3,{"body":hurt_flinch()}),
        anim("death","once",1.0,{"body":death_fall()}),
    ]
    return m

def build_plaguewhale():
    m = new_model("plaguewhale","plaguewhale.png",64,64)
    body  = cube("body", -8,-4,-16, 16,12,32, 0,16)
    head  = cube("head", -7,0,-22,  14,10,8,  0,0)
    tail  = cube("tail", -4,-2,16,   8,8,10,  32,32)
    fl    = cube("fin_l", 8,0,-8,    8,3,10,  0,40)
    fr    = cube("fin_r",-16,0,-8,   8,3,10,  0,40)
    spout = cube("spout",-2,8,-16,   4,4,2,   48,0)
    m["elements"] = [body, head, tail, fl, fr, spout]
    ids = {e["name"]:e["uuid"] for e in m["elements"]}
    m["outliner"] = [
        bone("body",  [0,2,0],   [ids["body"]]),
        bone("head",  [0,5,-18], [ids["head"]]),
        bone("tail",  [0,-2,18], [ids["tail"]]),
        bone("fin_l", [8,2,-4],  [ids["fin_l"]]),
        bone("fin_r", [-8,2,-4], [ids["fin_r"]]),
        bone("spout", [0,8,-15], [ids["spout"]]),
    ]
    m["animations"] = [
        anim("idle","loop",3.0,{"tail":idle_sway(10),"body":idle_sway(3)}),
        anim("swim","loop",2.0,{
            "tail":{"rotation":[
                kf("rotation",0.0,[{"x":0,"y":-15,"z":0}]),
                kf("rotation",1.0,[{"x":0,"y":15,"z":0}]),
                kf("rotation",2.0,[{"x":0,"y":-15,"z":0}]),
            ]},
            "fin_l":walk_swing(15),"fin_r":walk_swing(-15),
        }),
        anim("attack","once",0.6,{"head":attack_swing()}),
        anim("hurt","once",0.4,{"body":hurt_flinch()}),
        anim("death","once",1.5,{"body":death_fall()}),
    ]
    return m

def build_mega_spud():
    m = new_model("mega_spud","mega_spud.png",64,32)
    body  = cube("body",  -8,0,-6,  16,14,12, 0,16)
    head  = cube("head",  -6,14,-5, 12,10,10, 0,0)
    arm_l = cube("arm_l",  8,8,-3,   5,10,6,  44,16)
    arm_r = cube("arm_r", -13,8,-3,  5,10,6,  44,16)
    leg_l = cube("leg_l",  2,-8,-3,  5,8,6,   28,0)
    leg_r = cube("leg_r", -7,-8,-3,  5,8,6,   28,0)
    spike = cube("spike", -2,24,-2,  4,6,4,   56,0)
    m["elements"] = [body, head, arm_l, arm_r, leg_l, leg_r, spike]
    ids = {e["name"]:e["uuid"] for e in m["elements"]}
    m["outliner"] = [
        bone("body",  [0,7,0],  [ids["body"]]),
        bone("head",  [0,24,0], [ids["head"], ids["spike"]]),
        bone("arm_l", [8,16,0], [ids["arm_l"]]),
        bone("arm_r",[-8,16,0], [ids["arm_r"]]),
        bone("leg_l", [4,0,0],  [ids["leg_l"]]),
        bone("leg_r",[-4,0,0],  [ids["leg_r"]]),
    ]
    m["animations"] = [
        anim("idle","loop",2.0,{"head":idle_sway(4),"body":idle_sway(2)}),
        anim("walk","loop",0.8,{
            "arm_l":walk_swing(40),"arm_r":walk_swing(-40),
            "leg_l":walk_swing(-30),"leg_r":walk_swing(30)}),
        anim("attack","once",0.5,{"arm_l":attack_swing(),"arm_r":attack_swing()}),
        anim("roar","once",1.0,{
            "head":{"rotation":[
                kf("rotation",0.0,[{"x":0,"y":0,"z":0}]),
                kf("rotation",0.2,[{"x":-25,"y":0,"z":0}]),
                kf("rotation",0.5,[{"x":10,"y":0,"z":0}]),
                kf("rotation",1.0,[{"x":0,"y":0,"z":0}]),
            ]}}),
        anim("hurt","once",0.3,{"body":hurt_flinch()}),
        anim("death","once",1.5,{"body":death_fall()}),
        anim("phase_transition","once",1.5,{
            "body":{"rotation":[
                kf("rotation",0.0,[{"x":0,"y":0,"z":0}]),
                kf("rotation",0.5,[{"x":0,"y":180,"z":0}]),
                kf("rotation",1.0,[{"x":0,"y":360,"z":0}]),
                kf("rotation",1.5,[{"x":0,"y":360,"z":0}]),
            ]}}),
    ]
    return m

def build_monarch():
    m = new_model("monarch","poisonous_polytra.png",64,32)
    body   = cube("body",   -5,0,-4,   10,8,8,   28,8)
    head   = cube("head",   -4,8,-3,    8,6,6,   0,0)
    wing_l = cube("wing_l",  5,2,-10,  14,2,18,  0,16)
    wing_r = cube("wing_r",-19,2,-10,  14,2,18,  0,16)
    tail   = cube("tail",   -2,-4,-2,   4,4,10,  40,0)
    fang_l = cube("fang_l",  2,8,-7,    2,4,4,   56,0)
    fang_r = cube("fang_r", -4,8,-7,    2,4,4,   56,0)
    m["elements"] = [body, head, wing_l, wing_r, tail, fang_l, fang_r]
    ids = {e["name"]:e["uuid"] for e in m["elements"]}
    m["outliner"] = [
        bone("body",   [0,4,0],   [ids["body"]]),
        bone("head",   [0,14,0],  [ids["head"], ids["fang_l"], ids["fang_r"]]),
        bone("wing_l", [5,6,0],   [ids["wing_l"]]),
        bone("wing_r", [-5,6,0],  [ids["wing_r"]]),
        bone("tail",   [0,-2,4],  [ids["tail"]]),
    ]
    m["animations"] = [
        anim("idle","loop",2.0,{
            "body":{"position":[
                kf("position",0.0,[{"x":0,"y":0,"z":0}]),
                kf("position",1.0,[{"x":0,"y":2,"z":0}]),
                kf("position",2.0,[{"x":0,"y":0,"z":0}]),
            ]}}),
        anim("fly","loop",0.5,{
            "wing_l":{"rotation":[
                kf("rotation",0.0,[{"x":0,"y":0,"z":-50}]),
                kf("rotation",0.25,[{"x":0,"y":0,"z":30}]),
                kf("rotation",0.5,[{"x":0,"y":0,"z":-50}]),
            ]},
            "wing_r":{"rotation":[
                kf("rotation",0.0,[{"x":0,"y":0,"z":50}]),
                kf("rotation",0.25,[{"x":0,"y":0,"z":-30}]),
                kf("rotation",0.5,[{"x":0,"y":0,"z":50}]),
            ]},
        }),
        anim("attack","once",0.5,{"head":attack_swing()}),
        anim("swoop","once",1.0,{
            "body":{"rotation":[
                kf("rotation",0.0,[{"x":0,"y":0,"z":0}]),
                kf("rotation",0.3,[{"x":60,"y":0,"z":0}]),
                kf("rotation",0.7,[{"x":-30,"y":0,"z":0}]),
                kf("rotation",1.0,[{"x":0,"y":0,"z":0}]),
            ]}}),
        anim("hurt","once",0.3,{"body":hurt_flinch()}),
        anim("death","once",1.5,{"body":death_fall()}),
        anim("phase2","once",1.0,{
            "wing_l":{"rotation":[
                kf("rotation",0.0,[{"x":0,"y":0,"z":-50}]),
                kf("rotation",0.5,[{"x":0,"y":0,"z":-80}]),
                kf("rotation",1.0,[{"x":0,"y":0,"z":-50}]),
            ]},
            "wing_r":{"rotation":[
                kf("rotation",0.0,[{"x":0,"y":0,"z":50}]),
                kf("rotation",0.5,[{"x":0,"y":0,"z":80}]),
                kf("rotation",1.0,[{"x":0,"y":0,"z":50}]),
            ]},
        }),
        anim("soul_pulse","once",0.8,{
            "body":{"scale":[
                kf("scale",0.0,[{"x":1,"y":1,"z":1}]),
                kf("scale",0.4,[{"x":1.3,"y":1.3,"z":1.3}]),
                kf("scale",0.8,[{"x":1,"y":1,"z":1}]),
            ]}}),
    ]
    return m

def build_blub():
    m = new_model("blub","sheep_potato.png",64,32)
    body = cube("body",  -3,2,-4,  6,5,8,  28,8)
    head = cube("head",  -3,7,-5,  6,5,5,  0,0)
    ear_l= cube("ear_l",  3,10,-3, 2,2,1,  0,10)
    ear_r= cube("ear_r", -5,10,-3, 2,2,1,  0,10)
    fl   = cube("front_left",  2,-2,-3,  2,4,2,  0,13)
    fr   = cube("front_right",-4,-2,-3,  2,4,2,  0,13)
    bl   = cube("back_left",   2,-2, 1,  2,4,2,  0,13)
    br   = cube("back_right", -4,-2, 1,  2,4,2,  0,13)
    m["elements"] = [body, head, ear_l, ear_r, fl, fr, bl, br]
    ids = {e["name"]:e["uuid"] for e in m["elements"]}
    m["outliner"] = [
        bone("body",        [0,4,0],  [ids["body"]]),
        bone("head",        [0,12,0], [ids["head"], ids["ear_l"], ids["ear_r"]]),
        bone("front_left",  [2,0,-2], [ids["front_left"]]),
        bone("front_right", [-2,0,-2],[ids["front_right"]]),
        bone("back_left",   [2,0,2],  [ids["back_left"]]),
        bone("back_right",  [-2,0,2], [ids["back_right"]]),
    ]
    m["animations"] = [
        anim("idle","loop",1.0,{"head":idle_sway(5)}),
        anim("hop","loop",0.6,{"body":{"position":[
            kf("position",0.0,[{"x":0,"y":0,"z":0}]),
            kf("position",0.3,[{"x":0,"y":3,"z":0}]),
            kf("position",0.6,[{"x":0,"y":0,"z":0}]),
        ]}}),
        anim("stack","once",0.3,{"body":{"position":[
            kf("position",0.0,[{"x":0,"y":0,"z":0}]),
            kf("position",0.3,[{"x":0,"y":8,"z":0}]),
        ]}}),
        anim("attack","once",0.3,{"head":attack_swing()}),
        anim("hurt","once",0.2,{"body":hurt_flinch()}),
        anim("death","once",0.6,{"body":death_fall()}),
    ]
    return m

def build_nuzzle():
    m = quadruped("nuzzle","sheep_potato.png",64,32,
                  body_w=9,body_h=7,body_d=14,
                  head_w=5,head_h=5,head_d=4,
                  leg_w=3,leg_h=5,leg_d=3)
    # add wool layer cube
    wool = cube("wool", -4.5,-0.5,-7, 10,8,15, 28,20)
    m["elements"].append(wool)
    ids = {e["name"]:e["uuid"] for e in m["elements"]}
    m["outliner"].append(bone("wool",[0,4,0],[ids["wool"]]))
    return m

def build_slabber():
    m = new_model("slabber","sheep_potato.png",64,32)
    body  = cube("body",  -5,0,-5,  10,8,10, 0,16)
    face  = cube("face",  -4,2,-6,   8,5,2,  0,0)
    eye_l = cube("eye_l",  2,4,-7,   2,2,1,  0,8)
    eye_r = cube("eye_r", -4,4,-7,   2,2,1,  4,8)
    m["elements"] = [body, face, eye_l, eye_r]
    ids = {e["name"]:e["uuid"] for e in m["elements"]}
    m["outliner"] = [
        bone("body", [0,4,0],  [ids["body"]]),
        bone("face", [0,6,-6], [ids["face"], ids["eye_l"], ids["eye_r"]]),
    ]
    m["animations"] = [
        anim("idle","loop",1.0,{"body":{"scale":[
            kf("scale",0.0,[{"x":1,"y":1,"z":1}]),
            kf("scale",0.5,[{"x":1.05,"y":0.95,"z":1.05}]),
            kf("scale",1.0,[{"x":1,"y":1,"z":1}]),
        ]}}),
        anim("bounce","loop",0.8,{"body":{"position":[
            kf("position",0.0,[{"x":0,"y":0,"z":0}]),
            kf("position",0.4,[{"x":0,"y":5,"z":0}]),
            kf("position",0.8,[{"x":0,"y":0,"z":0}]),
        ]}}),
        anim("split","once",0.5,{"body":{"scale":[
            kf("scale",0.0,[{"x":1,"y":1,"z":1}]),
            kf("scale",0.25,[{"x":1.5,"y":0.5,"z":1.5}]),
            kf("scale",0.5,[{"x":0.5,"y":0.5,"z":0.5}]),
        ]}}),
        anim("attack","once",0.3,{"face":attack_swing()}),
        anim("hurt","once",0.2,{"body":hurt_flinch()}),
        anim("death","once",0.8,{"body":death_fall()}),
    ]
    return m

def build_singer():
    m = humanoid("singer","villager_potato.png")
    # add robe extension
    robe = cube("robe",-4,-4,-2, 8,16,4, 20,32)
    m["elements"].append(robe)
    ids = {e["name"]:e["uuid"] for e in m["elements"]}
    m["outliner"].append(bone("robe",[0,12,0],[ids["robe"]]))
    # add song animation
    m["animations"].append(anim("sing","loop",2.0,{
        "arm_l":{"rotation":[
            kf("rotation",0.0,[{"x":0,"y":0,"z":0}]),
            kf("rotation",0.5,[{"x":-30,"y":0,"z":20}]),
            kf("rotation",1.0,[{"x":0,"y":0,"z":0}]),
            kf("rotation",1.5,[{"x":-30,"y":0,"z":-20}]),
            kf("rotation",2.0,[{"x":0,"y":0,"z":0}]),
        ]},
        "arm_r":{"rotation":[
            kf("rotation",0.0,[{"x":0,"y":0,"z":0}]),
            kf("rotation",0.5,[{"x":-30,"y":0,"z":-20}]),
            kf("rotation",1.0,[{"x":0,"y":0,"z":0}]),
            kf("rotation",1.5,[{"x":-30,"y":0,"z":20}]),
            kf("rotation",2.0,[{"x":0,"y":0,"z":0}]),
        ]},
    }))
    return m

def build_echo_golem():
    m = new_model("echo_golem","husk_potato.png",64,64)
    body  = cube("body",  -6,0,-4,  12,14,8,  16,20)
    head  = cube("head",  -5,14,-4, 10,10,8,  0,0)
    arm_l = cube("arm_l",  6,4,-3,   6,14,6,  44,22)
    arm_r = cube("arm_r",-12,4,-3,   6,14,6,  44,22)
    leg_l = cube("leg_l",  2,-10,-3, 5,10,5,  0,22)
    leg_r = cube("leg_r", -7,-10,-3, 5,10,5,  16,32)
    core  = cube("core",  -2,5,-1,   4,4,2,   48,0)
    m["elements"] = [body, head, arm_l, arm_r, leg_l, leg_r, core]
    ids = {e["name"]:e["uuid"] for e in m["elements"]}
    m["outliner"] = [
        bone("body",  [0,7,0],  [ids["body"], ids["core"]]),
        bone("head",  [0,24,0], [ids["head"]]),
        bone("arm_l", [6,16,0], [ids["arm_l"]]),
        bone("arm_r",[-6,16,0], [ids["arm_r"]]),
        bone("leg_l", [4,0,0],  [ids["leg_l"]]),
        bone("leg_r",[-4,0,0],  [ids["leg_r"]]),
    ]
    m["animations"] = [
        anim("idle","loop",2.0,{"core":idle_sway(0)}),
        anim("walk","loop",0.8,{
            "arm_l":walk_swing(40),"arm_r":walk_swing(-40),
            "leg_l":walk_swing(-30),"leg_r":walk_swing(30)}),
        anim("attack","once",0.6,{"arm_r":attack_swing()}),
        anim("bond","once",1.0,{"arm_l":{"rotation":[
            kf("rotation",0.0,[{"x":0,"y":0,"z":0}]),
            kf("rotation",0.5,[{"x":-80,"y":0,"z":0}]),
            kf("rotation",1.0,[{"x":0,"y":0,"z":0}]),
        ]}}),
        anim("hurt","once",0.3,{"body":hurt_flinch()}),
        anim("death","once",1.2,{"body":death_fall()}),
    ]
    return m

def build_dark_sniffer():
    m = new_model("dark_sniffer","husk_potato.png",64,64)
    body  = cube("body",  -6,-2,-8,  12,8,16, 0,20)
    head  = cube("head",  -6,6,-8,   12,8,10, 0,0)
    snout = cube("snout", -4,6,-12,   8,4,6,  44,0)
    fl    = cube("front_left",  4,-8,-6, 4,6,4, 36,20)
    fr    = cube("front_right",-8,-8,-6, 4,6,4, 36,20)
    bl    = cube("back_left",   4,-8, 2, 4,6,4, 36,26)
    br    = cube("back_right", -8,-8, 2, 4,6,4, 36,26)
    m["elements"] = [body, head, snout, fl, fr, bl, br]
    ids = {e["name"]:e["uuid"] for e in m["elements"]}
    m["outliner"] = [
        bone("body",        [0,2,0],  [ids["body"]]),
        bone("head",        [0,10,-4],[ids["head"], ids["snout"]]),
        bone("front_left",  [4,-2,-4],[ids["front_left"]]),
        bone("front_right",[-4,-2,-4],[ids["front_right"]]),
        bone("back_left",   [4,-2,4], [ids["back_left"]]),
        bone("back_right",  [-4,-2,4],[ids["back_right"]]),
    ]
    m["animations"] = [
        anim("idle","loop",3.0,{"head":idle_sway(8)}),
        anim("walk","loop",0.6,{
            "front_left":walk_swing(30),"front_right":walk_swing(-30),
            "back_left":walk_swing(-30),"back_right":walk_swing(30)}),
        anim("sniff","loop",1.5,{"snout":{"position":[
            kf("position",0.0,[{"x":0,"y":0,"z":0}]),
            kf("position",0.75,[{"x":0,"y":-2,"z":0}]),
            kf("position",1.5,[{"x":0,"y":0,"z":0}]),
        ]}}),
        anim("pull","once",0.6,{"body":{"position":[
            kf("position",0.0,[{"x":0,"y":0,"z":0}]),
            kf("position",0.3,[{"x":0,"y":0,"z":3}]),
            kf("position",0.6,[{"x":0,"y":0,"z":0}]),
        ]}}),
        anim("attack","once",0.4,{"head":attack_swing()}),
        anim("hurt","once",0.3,{"body":hurt_flinch()}),
        anim("death","once",1.0,{"body":death_fall()}),
    ]
    return m

def build_sifter_seedling():
    m = humanoid("sifter_seedling","husk_potato.png")
    # smaller scale - Blockbench scale note
    sprout = cube("sprout",-2,32,-2, 4,6,4, 24,0)
    m["elements"].append(sprout)
    ids = {e["name"]:e["uuid"] for e in m["elements"]}
    m["outliner"].append(bone("sprout",[0,38,0],[ids["sprout"]]))
    return m

def build_sifter_nester():
    m = new_model("sifter_nester","spider_potato.png",64,32)
    body   = cube("body",  -5,0,-6,  10,6,12, 0,12)
    head   = cube("head",  -4,2,-10,  8,6,6,  0,0)
    fang_l = cube("fang_l", 2,2,-11,  2,3,2,  44,0)
    fang_r = cube("fang_r",-4,2,-11,  2,3,2,  44,0)
    leg1l  = cube("leg1_l", 5,2,-4,  7,1,1,  0,20)
    leg1r  = cube("leg1_r",-12,2,-4, 7,1,1,  0,20)
    leg2l  = cube("leg2_l", 5,2,-1,  7,1,1,  0,21)
    leg2r  = cube("leg2_r",-12,2,-1, 7,1,1,  0,21)
    leg3l  = cube("leg3_l", 5,2, 2,  7,1,1,  0,22)
    leg3r  = cube("leg3_r",-12,2, 2, 7,1,1,  0,22)
    leg4l  = cube("leg4_l", 5,2, 5,  7,1,1,  0,23)
    leg4r  = cube("leg4_r",-12,2, 5, 7,1,1,  0,23)
    m["elements"] = [body, head, fang_l, fang_r,
                     leg1l,leg1r,leg2l,leg2r,leg3l,leg3r,leg4l,leg4r]
    ids = {e["name"]:e["uuid"] for e in m["elements"]}
    m["outliner"] = [
        bone("body", [0,3,0],   [ids["body"]]),
        bone("head", [0,5,-8],  [ids["head"], ids["fang_l"], ids["fang_r"]]),
        bone("leg1_l",[5,3,-3], [ids["leg1_l"]]),
        bone("leg1_r",[-5,3,-3],[ids["leg1_r"]]),
        bone("leg2_l",[5,3,0],  [ids["leg2_l"]]),
        bone("leg2_r",[-5,3,0], [ids["leg2_r"]]),
        bone("leg3_l",[5,3,3],  [ids["leg3_l"]]),
        bone("leg3_r",[-5,3,3], [ids["leg3_r"]]),
        bone("leg4_l",[5,3,6],  [ids["leg4_l"]]),
        bone("leg4_r",[-5,3,6], [ids["leg4_r"]]),
    ]
    m["animations"] = [
        anim("idle","loop",1.5,{"head":idle_sway(4)}),
        anim("walk","loop",0.5,{
            "leg1_l":walk_swing(25),"leg1_r":walk_swing(-25),
            "leg2_l":walk_swing(-25),"leg2_r":walk_swing(25),
            "leg3_l":walk_swing(25),"leg3_r":walk_swing(-25),
            "leg4_l":walk_swing(-25),"leg4_r":walk_swing(25),
        }),
        anim("leap","once",0.4,{"body":{"position":[
            kf("position",0.0,[{"x":0,"y":0,"z":0}]),
            kf("position",0.2,[{"x":0,"y":5,"z":4}]),
            kf("position",0.4,[{"x":0,"y":0,"z":0}]),
        ]}}),
        anim("attack","once",0.3,{"head":attack_swing()}),
        anim("hurt","once",0.2,{"body":hurt_flinch()}),
        anim("death","once",0.8,{"body":death_fall()}),
    ]
    return m

def build_sifter_pollinator():
    m = new_model("sifter_pollinator","bee_potato.png",64,64)
    body   = cube("body",  -4,0,-4,  8,8,8,  0,16)
    head   = cube("head",  -3,8,-3,  6,5,5,  0,0)
    stinger= cube("stinger",-1,-2,-1, 2,2,2, 48,0)
    wing_l = cube("wing_l", 4,6,-5,  8,1,8,  0,28)
    wing_r = cube("wing_r",-12,6,-5, 8,1,8,  0,28)
    m["elements"] = [body, head, stinger, wing_l, wing_r]
    ids = {e["name"]:e["uuid"] for e in m["elements"]}
    m["outliner"] = [
        bone("body",    [0,4,0],  [ids["body"], ids["stinger"]]),
        bone("head",    [0,13,0], [ids["head"]]),
        bone("wing_l",  [4,8,0],  [ids["wing_l"]]),
        bone("wing_r",  [-4,8,0], [ids["wing_r"]]),
    ]
    m["animations"] = [
        anim("idle","loop",0.5,{"body":{"position":[
            kf("position",0.0,[{"x":0,"y":0,"z":0}]),
            kf("position",0.25,[{"x":0,"y":1,"z":0}]),
            kf("position",0.5,[{"x":0,"y":0,"z":0}]),
        ]}}),
        anim("fly","loop",0.3,{
            "wing_l":{"rotation":[
                kf("rotation",0.0,[{"x":0,"y":0,"z":-55}]),
                kf("rotation",0.15,[{"x":0,"y":0,"z":25}]),
                kf("rotation",0.3,[{"x":0,"y":0,"z":-55}]),
            ]},
            "wing_r":{"rotation":[
                kf("rotation",0.0,[{"x":0,"y":0,"z":55}]),
                kf("rotation",0.15,[{"x":0,"y":0,"z":-25}]),
                kf("rotation",0.3,[{"x":0,"y":0,"z":55}]),
            ]},
        }),
        anim("shoot","once",0.5,{"body":{"rotation":[
            kf("rotation",0.0,[{"x":0,"y":0,"z":0}]),
            kf("rotation",0.2,[{"x":-20,"y":0,"z":0}]),
            kf("rotation",0.5,[{"x":0,"y":0,"z":0}]),
        ]}}),
        anim("attack","once",0.3,{"head":attack_swing()}),
        anim("hurt","once",0.2,{"body":hurt_flinch()}),
        anim("death","once",0.6,{"body":death_fall()}),
    ]
    return m

def build_stalker():
    m = humanoid("stalker","husk_potato.png")
    cloak = cube("cloak", -5,-2,-3, 10,20,6, 0,32)
    m["elements"].append(cloak)
    ids = {e["name"]:e["uuid"] for e in m["elements"]}
    m["outliner"].append(bone("cloak",[0,16,0],[ids["cloak"]]))
    return m

def build_scavenger():
    return build_sifter_nester()  # same geometry, different texture/name wired in YAML

def build_lukes_mom():
    m = new_model("lukes_mom","mega_spud.png",64,32)
    body   = cube("body",   -7,0,-5,  14,14,10, 0,16)
    head   = cube("head",   -6,14,-5, 12,10,10, 0,0)
    arm_l  = cube("arm_l",   7,8,-3,   6,10,6,  44,16)
    arm_r  = cube("arm_r", -13,8,-3,   6,10,6,  44,16)
    leg_l  = cube("leg_l",   2,-8,-3,  5,8,6,   28,0)
    leg_r  = cube("leg_r",  -7,-8,-3,  5,8,6,   28,0)
    apron  = cube("apron",  -5,0,-6,  10,10,2,  40,0)
    m["elements"] = [body, head, arm_l, arm_r, leg_l, leg_r, apron]
    ids = {e["name"]:e["uuid"] for e in m["elements"]}
    m["outliner"] = [
        bone("body",  [0,7,0],  [ids["body"], ids["apron"]]),
        bone("head",  [0,24,0], [ids["head"]]),
        bone("arm_l", [8,16,0], [ids["arm_l"]]),
        bone("arm_r",[-8,16,0], [ids["arm_r"]]),
        bone("leg_l", [4,0,0],  [ids["leg_l"]]),
        bone("leg_r",[-4,0,0],  [ids["leg_r"]]),
    ]
    m["animations"] = [
        anim("idle","loop",1.0,{"head":idle_sway(3),"body":idle_sway(2)}),
        anim("walk","loop",0.6,{
            "arm_l":walk_swing(35),"arm_r":walk_swing(-35),
            "leg_l":walk_swing(-25),"leg_r":walk_swing(25)}),
        anim("attack","once",0.5,{"arm_l":attack_swing(),"arm_r":attack_swing()}),
        anim("roar","once",0.8,{"head":{"rotation":[
            kf("rotation",0.0,[{"x":0,"y":0,"z":0}]),
            kf("rotation",0.3,[{"x":-20,"y":0,"z":0}]),
            kf("rotation",0.6,[{"x":10,"y":0,"z":0}]),
            kf("rotation",0.8,[{"x":0,"y":0,"z":0}]),
        ]}}),
        anim("hurt","once",0.3,{"body":hurt_flinch()}),
        anim("death","once",1.2,{"body":death_fall()}),
    ]
    return m

# ---------------------------------------------------------------------------
# Build and write all models
# ---------------------------------------------------------------------------
MODELS = {
    "batato":              build_batato,
    "poisonous_potato_zombie": build_poisonous_potato_zombie,
    "toxifin":             build_toxifin,
    "plaguewhale":         build_plaguewhale,
    "mega_spud":           build_mega_spud,
    "monarch":             build_monarch,
    "blub":                build_blub,
    "nuzzle":              build_nuzzle,
    "slabber":             build_slabber,
    "singer":              build_singer,
    "echo_golem":          build_echo_golem,
    "dark_sniffer":        build_dark_sniffer,
    "sifter_seedling":     build_sifter_seedling,
    "sifter_nester":       build_sifter_nester,
    "sifter_pollinator":   build_sifter_pollinator,
    "stalker":             build_stalker,
    "scavenger":           build_scavenger,
    "lukes_mom":           build_lukes_mom,
}

errors = []
for name, builder in MODELS.items():
    path = os.path.join(OUT, f"{name}.bbmodel")
    try:
        model = builder()
        with open(path, "w", encoding="utf-8") as f:
            json.dump(model, f, indent=2)
        print(f"  OK  {name}.bbmodel")
    except Exception as e:
        errors.append(f"{name}: {e}")
        print(f"  ERR {name}: {e}")

print(f"\n{len(MODELS)-len(errors)}/{len(MODELS)} models written.")
if errors:
    for e in errors: print(f"  {e}")