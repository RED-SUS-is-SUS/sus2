import json
cfg = json.load(open(r"c:\Users\batch_3f\OneDrive\Documents\Books\ais\siftplugin\urmom\extracted\config.json"))
def count(elems):
    n=0
    for e in elems:
        n+=1
        if "children" in e: n+=count(e["children"])
    return n
def names(elems):
    r=[]
    for e in elems:
        if "name" in e: r.append(e["name"])
        if "children" in e: r+=names(e["children"])
    return r
sx = cfg["scalingEx"]
print("total elements:", count(cfg.get("elements",[])))
print("hitbox_width:", sx["hitbox_width"])
print("hitbox_height:", sx["hitbox_height"])
print("health:", sx["health"])
print("attack_dmg:", sx["attack_dmg"])
print("skinType:", cfg.get("skinType"))
all_names = names(cfg.get("elements",[]))
print("named parts:", all_names[:40])
# Look at walking animation
w = json.load(open(r"c:\Users\batch_3f\OneDrive\Documents\Books\ais\siftplugin\urmom\extracted\v_walking__6254.json"))
print("walk anim keys:", list(w.keys())[:10])
