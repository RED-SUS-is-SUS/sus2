"""
generate_textures.py -- Generates pixel-art PNG textures for the PoisonousPotato
ItemsAdder namespace.  Produces 55 item textures (32x32) and 85 block textures (16x16).
Run from the project root:  python tools/generate_textures.py
Requires only the Python standard library.
"""
import os, struct, zlib, math

# ---- PNG writer ----
def _chunk(tag, data):
    c = struct.pack(">I", len(data)) + tag + data
    return c + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

def write_png(path, pixels):
    h = len(pixels); w = len(pixels[0]) if h else 0
    raw = b""
    for row in pixels:
        raw += b"\x00"
        for (r,g,b,a) in row:
            raw += bytes([r&255,g&255,b&255,a&255])
    compressed = zlib.compress(raw, 9)
    ihdr = struct.pack(">II",w,h)+bytes([8,6,0,0,0])
    png = b"\x89PNG\r\n\x1a\n"+_chunk(b"IHDR",ihdr)+_chunk(b"IDAT",compressed)+_chunk(b"IEND",b"")
    os.makedirs(os.path.dirname(path),exist_ok=True)
    open(path,"wb").write(png)

# ---- Drawing helpers ----
def canvas(size, fill=(0,0,0,0)):
    return [[list(fill) for _ in range(size)] for _ in range(size)]
def px(g,x,y,c):
    if 0<=y<len(g) and 0<=x<len(g[0]): g[y][x]=list(c)
def rect(g,x0,y0,x1,y1,c,fill=True):
    for y in range(y0,y1+1):
        for x in range(x0,x1+1):
            if fill or x in(x0,x1) or y in(y0,y1): px(g,x,y,c)
def row(g,y,x0,x1,c):
    for x in range(x0,x1+1): px(g,x,y,c)
def col(g,x,y0,y1,c):
    for y in range(y0,y1+1): px(g,x,y,c)
def as_rows(g): return [[tuple(c) for c in r] for r in g]
def circ(g,cx,cy,r,edge,fill=None):
    for dy in range(-r,r+1):
        for dx in range(-r,r+1):
            if dx*dx+dy*dy<=r*r:
                c=fill if fill and dx*dx+dy*dy<(r-1)**2 else edge
                px(g,cx+dx,cy+dy,c)

# ---- Palette ----
TEAL=(0,180,160,255); TEAL_D=(0,120,108,255); TEAL_L=(100,220,200,255)
SCULK_B=(10,55,68,255); SCULK_L=(20,90,100,255); SCULK_HL=(60,160,150,255)
SOUL_B=(22,18,38,255); SOUL_M=(60,42,90,255); SOUL_L=(120,90,180,255)
SILT_B=(40,42,55,255); SILT_M=(65,68,85,255); SILT_L=(100,104,128,255)
SOULSHALE_B=(28,22,42,255); SOULSHALE_M=(58,48,72,255); SOULSHALE_L=(88,76,110,255)
MOSS_G=(68,110,42,255); MOSS_L=(96,148,60,255)
ICE_B=(140,200,240,255); ICE_L=(200,230,255,255); ICE_D=(80,140,180,255)
BONE_W=(220,215,190,255); BONE_Y=(180,170,130,255)
SAND_B=(200,180,120,255); SAND_L=(230,215,160,255)
PURPLE_D=(60,20,90,255); PURPLE_M=(120,50,160,255); PURPLE_L=(180,100,220,255)
WHITE=(240,240,240,255); GREY=(140,140,140,255); DARK_G=(60,60,60,255)
BLACK=(10,10,10,255); TRANS=(0,0,0,0)
GREEN=(60,160,60,255); GREEN_L=(100,200,80,255)
PINK=(230,130,160,255); PINK_L=(255,175,200,255)
ORANGE=(220,110,30,255); ORANGE_L=(255,165,60,255)
YELLOW=(230,210,50,255); YELLOW_L=(255,240,100,255)
AMBER=(200,160,40,255); AMBER_L=(240,200,80,255); GOLD_D=(160,110,10,255)
BROWN=(120,70,30,255); BROWN_L=(165,110,55,255); RUST=(160,70,30,255)
BRICK_R=(170,65,50,255); DARK_RED=(100,30,20,255)
NETHERITE=(50,45,55,255); NETHERITE_L=(90,80,95,255)
AMETHYST=(140,80,200,255); AMETHYST_L=(190,130,240,255)
MANGROVE_R=(110,42,24,255); MANGROVE_O=(145,72,42,255)
POTATO_Y=(220,190,60,255); POTATO_L=(255,230,100,255); POTATO_D=(160,130,20,255)
BURGER_B=(180,100,30,255); BURGER_L=(220,150,60,255)
LETTUCE=(90,160,50,255); TOMATO_R=(200,60,40,255)
BEEF_D=(130,50,20,255); BEEF_L=(180,90,40,255)
ICHOR_C=(40,180,160,255); ICHOR_L=(80,220,200,255); ICHOR_D=(10,110,95,255)
WILLOW_B=(60,90,42,255); WILLOW_L=(90,140,62,255); WILLOW_D=(30,55,20,255)

# ======= BLOCK GENERATORS (16x16) =======

def siftslate():
    g=canvas(16,SILT_B)
    for y in range(16):
        for x in range(16):
            if (x+y*3)%7==0: px(g,x,y,SILT_M)
            if (x*2+y)%11==0: px(g,x,y,SILT_L)
    for i in range(16): px(g,i,0,SILT_M); px(g,0,i,SILT_M)
    return g

def soulshale():
    g=canvas(16,SOULSHALE_B)
    for y in range(16):
        for x in range(16):
            v=(x*7+y*13)%29
            if v<4: px(g,x,y,SOULSHALE_M)
            if v==2: px(g,x,y,SOULSHALE_L)
    for y in range(2,16,5):
        for x in range(16):
            if (x+y)%3!=0: px(g,x,y,SOULSHALE_M)
    return g

def polished_soulshale():
    g=soulshale()
    for x in range(16): px(g,x,1,SOULSHALE_L)
    return g

def soulshale_bricks():
    g=canvas(16,SOULSHALE_M)
    for y in [4,9]: row(g,y,0,15,SOULSHALE_B)
    for x in [3,11]: col(g,x,0,3,SOULSHALE_B); col(g,x,10,15,SOULSHALE_B)
    col(g,7,5,8,SOULSHALE_B)
    for y in range(16):
        for x in range(16):
            if g[y][x]!=list(SOULSHALE_B) and (x+y)%9==0: px(g,x,y,SOULSHALE_L)
    return g

def chiseled_soulshale():
    g=soulshale()
    for dy in range(-3,4):
        for dx in range(-3,4):
            if dx*dx+dy*dy<=10: px(g,8+dx,8+dy,SOULSHALE_L)
    for dy in range(-1,2):
        for dx in range(-1,2): px(g,8+dx,8+dy,SOULSHALE_B)
    return g

def soulshale_slab():
    g=soulshale_bricks()
    for y in range(8):
        for x in range(16):
            c=g[y][x]; g[y][x]=[max(0,c[0]-20),max(0,c[1]-20),max(0,c[2]-20),c[3]]
    return g

def soulshale_stairs():
    g=soulshale_bricks()
    for x in range(8): px(g,x,8,SOULSHALE_B)
    for y in range(8): px(g,8,y,SOULSHALE_B)
    return g

def soulshale_wall():
    g=soulshale_bricks()
    for y in range(16): px(g,0,y,SOULSHALE_B); px(g,15,y,SOULSHALE_B)
    return g

def siftslate_growth():
    g=canvas(16,TRANS)
    for x in [3,7,11]:
        col(g,x,10,15,SCULK_L); px(g,x,9,TEAL_D); px(g,x,8,TEAL)
        px(g,x-1,7,TEAL_L); px(g,x+1,7,TEAL_L)
    for x in [5,9]:
        col(g,x,12,15,SILT_M); px(g,x,11,TEAL_D)
        px(g,x-1,10,TEAL); px(g,x+1,10,TEAL)
    return g

def healthy_sculk():
    g=canvas(16,SCULK_B)
    for y in range(16):
        for x in range(16):
            d=abs((x+y*2)%8-4)
            if d<2: px(g,x,y,SCULK_L)
            elif d==2: px(g,x,y,TEAL_D)
    for i in range(0,16,3): px(g,i,4,TEAL_L); px(g,i,12,TEAL_L)
    return g

def healthy_sculk_sprouts():
    g=canvas(16,TRANS)
    for x in [2,5,8,11,14]:
        col(g,x,8,15,SCULK_L); px(g,x-1,7,TEAL); px(g,x+1,7,TEAL); px(g,x,6,TEAL_L)
    return g

def dry_healthy_sculk():
    g=canvas(16,SCULK_B)
    for y in range(16):
        for x in range(16):
            if (x*3+y*5)%13<4: px(g,x,y,SILT_M)
    for y in [3,8,12]:
        for x in range(16):
            if (x+y)%4==0: px(g,x,y,DARK_G)
    return g

def dry_sculk_sprouts():
    g=canvas(16,TRANS)
    for x in [3,7,11]:
        col(g,x,10,15,SILT_M); px(g,x-1,9,SCULK_L); px(g,x+1,9,SCULK_L); px(g,x,8,SCULK_HL)
    return g

def dry_sculk_growth():
    g=canvas(16,TRANS)
    for x in [4,10]:
        col(g,x,11,15,SILT_M); px(g,x,10,SCULK_L)
        px(g,x-1,9,SCULK_L); px(g,x+1,9,SCULK_L)
        px(g,x,8,TEAL_D); px(g,x-2,8,TEAL_D); px(g,x+2,8,TEAL_D)
    return g

def siftslate_hanging_roots():
    g=canvas(16,TRANS)
    for x in [1,4,7,10,13]:
        length=6+(x*3)%5; col(g,x,0,length,TEAL_D); px(g,x,length+1,TEAL_L)
        col(g,x+1,2,length-1,SCULK_L)
    return g

def siftslate_stalks():
    g=canvas(16,TRANS)
    for x in [2,6,10,14]:
        h=6+(x*2)%4; col(g,x,16-h,15,SILT_M); px(g,x,16-h-1,SILT_L)
        px(g,x-1,16-h-2,TEAL); px(g,x+1,16-h-2,TEAL)
    return g

def overgrown_chard():
    g=canvas(16,TRANS)
    for y in range(4,15):
        spread=min(y-4,14-y,4)
        for x in range(8-spread,8+spread+1): px(g,x,y,PINK)
    for y in range(6,13): px(g,8,y,PINK_L)
    col(g,8,13,15,MOSS_G)
    return g

def overgrown_fronds():
    g=canvas(16,TRANS)
    for ox,d in [(-3,-1),(0,0),(3,1)]:
        base=7+ox
        for y in range(3,14):
            x=base+(y-3)*d//3; px(g,x,y,MOSS_G); px(g,x+(1 if d>=0 else -1),y,MOSS_L)
    return g

def overgrown_stalks():
    g=canvas(16,TRANS)
    for x in [4,8,12]:
        col(g,x,2,15,MOSS_G)
        for y in range(4,14,3): px(g,x-1,y,MOSS_L); px(g,x+1,y,MOSS_L)
    return g

def overgrown_lotus():
    g=canvas(16,TRANS)
    for dy in range(-4,5):
        for dx in range(-4,5):
            if dx*dx+dy*dy<=18:
                c=MOSS_L if dx*dx+dy*dy<=6 else MOSS_G; px(g,8+dx,8+dy,c)
    for dy in range(-1,2):
        for dx in range(-1,2): px(g,8+dx,5+dy,PINK)
    px(g,8,4,PINK_L)
    return g

def overgrown_hanging_roots():
    g=canvas(16,TRANS)
    for x in [2,5,8,11,14]:
        length=7+(x*2)%5; col(g,x,0,length,MOSS_G); col(g,x,length+1,length+3,MOSS_L)
        if x>2: col(g,x-1,2,length-1,WILLOW_B)
    return g

def sculkflower():
    g=canvas(16,TRANS)
    for dy in range(-2,3):
        for dx in range(-3,4):
            if abs(dx)+abs(dy)<=4: px(g,8+dx,13+dy,SCULK_B)
    for dx,dy in [(-3,7),(-1,5),(1,5),(3,7),(0,4),(0,10),(-2,10),(2,10)]:
        px(g,8+dx,dy,PURPLE_D); px(g,8+dx,dy+1,PURPLE_M)
    px(g,8,7,PURPLE_L); px(g,8,8,SOUL_L)
    return g

def sunburst_plant():
    g=canvas(16,TRANS)
    for dy in range(-3,4):
        for dx in range(-3,4):
            if abs(dx)+abs(dy)<=4: px(g,8+dx,8+dy,AMBER)
    for dy in range(-1,2):
        for dx in range(-1,2): px(g,8+dx,8+dy,AMBER_L)
    for i,(dx,dy) in enumerate([(-4,0),(4,0),(0,-4),(0,4),(-3,-3),(3,-3),(-3,3),(3,3)]):
        px(g,8+dx,8+dy,YELLOW_L)
        if i<4: px(g,8+dx*2//3,8+dy*2//3,YELLOW)
    col(g,8,11,15,MOSS_G)
    return g

def whisperbloom():
    g=canvas(16,TRANS)
    for dy in range(-3,1):
        spread=3-abs(dy+1)
        for dx in range(-spread,spread+1):
            px(g,8+dx,7+dy,TEAL_L if abs(dx)==spread else ICE_L)
    for dx in [-3,0,3]: px(g,8+dx,3,TEAL_L); px(g,8+dx,2,TEAL)
    col(g,8,8,15,MOSS_G)
    return g

def ichor_snow():
    g=canvas(16,ICE_B)
    for y in range(16):
        for x in range(16):
            if (x*2+y*3)%11<3: px(g,x,y,ICHOR_L)
    row(g,0,0,15,ICE_L); row(g,1,0,15,ICE_B)
    return g

def ichor_snow_block():
    g=canvas(16,ICE_B)
    for y in range(16):
        for x in range(16):
            d=(x+y*2)%9
            if d<2: px(g,x,y,ICHOR_L)
            elif d==2: px(g,x,y,ICHOR_D)
    row(g,0,0,15,ICE_L); col(g,0,0,15,ICE_L)
    return g

def storage_charoite():
    g=canvas(16,AMETHYST)
    for y in range(16):
        for x in range(16):
            d=abs((x+y)%6-3)
            if d<2: px(g,x,y,AMETHYST_L)
    for dy in range(-2,3):
        for dx in range(-2,3):
            if abs(dx)+abs(dy)<=3: px(g,8+dx,8+dy,AMETHYST_L)
    px(g,8,8,WHITE)
    return g

def storage_siftite():
    g=canvas(16,NETHERITE)
    for y in range(16):
        for x in range(16):
            if (x*3+y*5)%17<3: px(g,x,y,NETHERITE_L)
    for i in range(0,16,4): px(g,i,i,TEAL_D); px(g,15-i,i,TEAL_D)
    row(g,0,0,15,NETHERITE_L); col(g,0,0,15,NETHERITE_L)
    return g

def willow_log():
    g=canvas(16,MANGROVE_R)
    for y in range(16):
        for x in range(16):
            if (y*2+x)%7<2: px(g,x,y,MANGROVE_O)
            if x==0 or x==15: px(g,x,y,WILLOW_D)
    for cx,cy in [(4,5),(10,11),(7,2),(3,13)]:
        for dy in range(-1,2):
            for dx in range(-1,2):
                if abs(dx)+abs(dy)<=1: px(g,cx+dx,cy+dy,WILLOW_B)
    return g

def willow_stripped_log():
    g=canvas(16,MANGROVE_O)
    for y in range(16):
        if y%4==0: row(g,y,0,15,MANGROVE_R)
    return g

def willow_wood():
    g=canvas(16,MANGROVE_R)
    for y in range(16):
        for x in range(16):
            if (x+y)%5==0: px(g,x,y,MANGROVE_O)
    return g

def willow_stripped_wood():
    g=canvas(16,MANGROVE_O)
    for y in range(16):
        for x in range(16):
            if (x*2+y)%9<2: px(g,x,y,MANGROVE_R)
    return g

def willow_planks():
    g=canvas(16,MANGROVE_O)
    for y in [3,8,12]: row(g,y,0,15,MANGROVE_R)
    for x in [5,11]:
        for yy in range(0,3): px(g,x,yy,MANGROVE_R)
        for yy in range(9,12): px(g,x,yy,MANGROVE_R)
    return g

def willow_stairs():
    g=canvas(16,MANGROVE_O)
    for y in range(8): row(g,y,y,15,MANGROVE_R)
    return g

def willow_slab():
    g=canvas(16,MANGROVE_O)
    for y in range(8,16): row(g,y,0,15,MANGROVE_R)
    return g

def willow_fence():
    g=canvas(16,TRANS)
    col(g,2,0,15,MANGROVE_R); col(g,3,0,15,MANGROVE_O)
    col(g,12,0,15,MANGROVE_R); col(g,13,0,15,MANGROVE_O)
    row(g,3,2,13,MANGROVE_R); row(g,4,2,13,MANGROVE_O)
    row(g,11,2,13,MANGROVE_R); row(g,12,2,13,MANGROVE_O)
    return g

def willow_fence_gate():
    g=canvas(16,TRANS)
    for x in [0,14]: col(g,x,0,15,MANGROVE_R)
    for x in [1,15]: col(g,x,0,15,MANGROVE_O)
    row(g,4,1,14,MANGROVE_O); row(g,11,1,14,MANGROVE_O)
    for x in [5,10]: col(g,x,4,11,MANGROVE_R)
    return g

def willow_pressure_plate():
    g=canvas(16,MANGROVE_O)
    rect(g,2,2,13,13,MANGROVE_R,fill=False)
    for y in range(4,12,3): row(g,y,3,12,MANGROVE_R)
    return g

def willow_button():
    g=canvas(16,MANGROVE_O)
    rect(g,5,5,10,10,MANGROVE_R)
    px(g,7,7,MANGROVE_O); px(g,8,8,MANGROVE_O)
    return g

def willow_sign():
    g=canvas(16,MANGROVE_O)
    rect(g,1,2,14,10,MANGROVE_R,fill=False)
    for y in [4,7]: row(g,y,2,13,MANGROVE_R)
    col(g,7,10,15,MANGROVE_R); col(g,8,10,15,MANGROVE_O)
    return g

def willow_hanging_sign():
    g=canvas(16,MANGROVE_O)
    row(g,1,2,13,MANGROVE_R)
    col(g,2,1,4,MANGROVE_R); col(g,13,1,4,MANGROVE_R)
    rect(g,1,4,14,14,MANGROVE_O); rect(g,1,4,14,14,MANGROVE_R,fill=False)
    return g

def willow_shelf():
    g=canvas(16,MANGROVE_O)
    row(g,3,0,15,MANGROVE_R); row(g,11,0,15,MANGROVE_R)
    for x in range(2,14,4): col(g,x,4,10,AMBER); col(g,x+1,4,10,AMBER_L)
    return g

def willow_vines():
    g=canvas(16,TRANS)
    for x in [2,5,9,13]:
        col(g,x,0,15,WILLOW_B); col(g,x+1,2,13,WILLOW_L)
        for y in range(3,15,4): px(g,x-1,y,WILLOW_L); px(g,x+2,y,WILLOW_L)
    return g

def willow_roots():
    g=canvas(16,TRANS)
    for x in [1,5,9,13]:
        for y in range(0,16,2):
            px(g,x+(y//4)%2,y,MANGROVE_R); px(g,x,y+1,MANGROVE_O)
    return g

def willow_door():
    g=canvas(16,MANGROVE_O)
    for y in [4,11]: row(g,y,0,15,MANGROVE_R)
    for x in [5,10]: col(g,x,0,15,MANGROVE_R)
    return g

def willow_trapdoor():
    g=willow_door()
    px(g,1,7,GREY); px(g,1,8,GREY)
    return g

def willow_sapling():
    g=canvas(16,TRANS)
    col(g,8,10,15,BROWN)
    for dy in range(-3,3):
        for dx in range(-3,4):
            if abs(dx)+abs(dy)<=4:
                px(g,8+dx,7+dy,WILLOW_B if abs(dx)+abs(dy)>2 else WILLOW_L)
    return g

# --- Potato blocks ---
def potato_peelgrass():
    g=canvas(16,(88,110,50,255))
    for y in range(16):
        for x in range(16):
            if (x*4+y*7)%23<3: px(g,x,y,POTATO_D)
    for x in range(16): px(g,x,0,POTATO_Y); px(g,x,1,POTATO_L)
    return g

def potato_corrupted_peelgrass():
    g=canvas(16,(60,40,70,255))
    for y in range(16):
        for x in range(16):
            if (x*3+y*5)%17<3: px(g,x,y,(80,55,90,255))
    for x in range(16): px(g,x,0,(90,65,100,255))
    return g

def potato_taterstone():
    g=canvas(16,(95,90,75,255))
    for y in range(16):
        for x in range(16):
            if (x*3+y*7)%19<3: px(g,x,y,(120,115,95,255))
    return g

def potato_terre_de_pomme():
    g=canvas(16,(160,120,60,255))
    for y in range(16):
        for x in range(16):
            if (x+y*3)%11<2: px(g,x,y,(190,150,90,255))
    return g

def potato_gravtater():
    g=canvas(16,SAND_B)
    for y in range(16):
        for x in range(16):
            if (x*2+y*5)%17<3: px(g,x,y,SAND_L)
            if (x+y*2)%13==0: px(g,x,y,POTATO_D)
    return g

def potato_baked_potato_bricks():
    g=canvas(16,BRICK_R)
    for y in [4,9]: row(g,y,0,15,DARK_RED)
    for x in [4,12]: col(g,x,0,3,DARK_RED); col(g,x,10,15,DARK_RED)
    col(g,8,5,8,DARK_RED)
    for y in range(16):
        for x in range(16):
            if g[y][x]!=list(DARK_RED) and (x+y*2)%7==0: px(g,x,y,RUST)
    return g

def potato_floatato():
    g=canvas(16,(220,230,230,255))
    for y in range(16):
        for x in range(16):
            d=abs(x-8)+abs(y-8)
            if d<=5: px(g,x,y,(230,240,255,255))
            if (x+y)%5==0: px(g,x,y,ICE_B)
    return g

def potato_block():
    g=canvas(16,POTATO_Y)
    for y in range(16):
        for x in range(16):
            if (x*2+y*3)%9<2: px(g,x,y,POTATO_L)
    return g

def potato_compressed():
    g=canvas(16,POTATO_D)
    for y in range(16):
        for x in range(16):
            if (x+y)%4==0: px(g,x,y,POTATO_Y)
    return g

def potato_double_compressed():
    g=canvas(16,GOLD_D)
    for y in range(16):
        for x in range(16):
            if (x*2+y*3)%7<2: px(g,x,y,AMBER)
    row(g,0,0,15,AMBER_L); col(g,0,0,15,AMBER_L)
    return g

def potato_triple_compressed():
    g=canvas(16,(40,100,160,255))
    for y in range(16):
        for x in range(16):
            if (x*3+y)%9<2: px(g,x,y,(80,160,220,255))
    return g

def potato_quadruple_compressed():
    g=canvas(16,NETHERITE)
    for y in range(16):
        for x in range(16):
            if (x+y*2)%6<2: px(g,x,y,NETHERITE_L)
    for dy in range(-2,3):
        for dx in range(-2,3):
            if abs(dx)+abs(dy)<=3: px(g,8+dx,8+dy,POTATO_Y)
    px(g,8,8,WHITE)
    return g

def potato_log():
    g=canvas(16,BROWN)
    for y in range(16):
        for x in range(16):
            if (y*2+x)%7<2: px(g,x,y,BROWN_L)
        px(g,0,y,(90,55,20,255)); px(g,15,y,(90,55,20,255))
    return g

def potato_wood():    return potato_log()
def potato_stripped_log():
    g=canvas(16,POTATO_Y)
    for y in range(16):
        if y%4==0: row(g,y,0,15,POTATO_D)
    return g
def potato_stripped_wood(): return potato_stripped_log()

def potato_leaves():
    g=canvas(16,TRANS)
    for y in range(16):
        for x in range(16):
            d=abs(x-8)+abs(y-8)
            if d<=6:
                g[y][x]=list(POTATO_L if d<=3 else POTATO_Y)
            if (x+y*3)%7==0: g[y][x]=list(TRANS)
    return g

def potato_planks():
    g=canvas(16,POTATO_Y)
    for y in [4,10]: row(g,y,0,15,POTATO_D)
    for x in [5,11]:
        for yy in range(0,4): px(g,x,yy,POTATO_D)
        for yy in range(11,16): px(g,x,yy,POTATO_D)
    return g

def potato_stairs():
    g=canvas(16,POTATO_Y)
    for x in range(8): row(g,x,x,15,POTATO_L)
    for x in range(8,16): row(g,x,0,x,POTATO_D)
    return g

def potato_slab():
    g=canvas(16,POTATO_Y)
    for y in range(8,16): row(g,y,0,15,POTATO_D)
    return g

def potato_fence():
    g=canvas(16,TRANS)
    col(g,2,0,15,POTATO_Y); col(g,3,0,15,POTATO_L)
    col(g,12,0,15,POTATO_Y); col(g,13,0,15,POTATO_L)
    row(g,3,2,13,POTATO_Y); row(g,11,2,13,POTATO_Y)
    return g

def potato_fence_gate():
    g=canvas(16,TRANS)
    col(g,0,0,15,POTATO_Y); col(g,15,0,15,POTATO_Y)
    row(g,4,1,14,POTATO_Y); row(g,11,1,14,POTATO_Y)
    for x in [5,10]: col(g,x,4,11,POTATO_D)
    return g

def potato_door():
    g=canvas(16,POTATO_Y)
    for y in [5,11]: row(g,y,0,15,POTATO_D)
    for x in [5,10]: col(g,x,0,15,POTATO_D)
    px(g,12,8,(200,170,50,255))
    return g

def potato_trapdoor():
    g=canvas(16,POTATO_Y)
    for y in [5,10]: row(g,y,0,15,POTATO_D)
    px(g,1,7,GREY); px(g,1,8,GREY)
    return g

def potato_button():
    g=canvas(16,TRANS)
    rect(g,5,6,10,9,POTATO_Y)
    return g

def potato_pressure_plate():
    g=canvas(16,POTATO_Y)
    rect(g,2,2,13,13,POTATO_D,fill=False)
    return g

def potato_bud():
    g=canvas(16,TRANS)
    col(g,8,8,15,POTATO_D)
    for dy in [-1,0,1]:
        for dx in range(-2,3):
            if abs(dx)+abs(dy)<=2: px(g,8+dx,8+dy,POTATO_Y)
    px(g,8,7,POTATO_L)
    return g

def potato_flower():
    g=canvas(16,TRANS)
    for dx,dy in [(-2,8),(2,8),(0,6),(0,10),(-1,7),(1,7),(-1,9),(1,9)]:
        px(g,8+dx,dy,PURPLE_M); px(g,8+dx,dy-1,PURPLE_L)
    px(g,8,8,AMBER_L); col(g,8,11,15,GREEN)
    return g

def potato_sprout():
    g=canvas(16,TRANS)
    col(g,8,10,15,GREEN)
    for dy in range(-3,2):
        for dx in range(-2,3):
            if abs(dx)+abs(dy)<=3: px(g,8+dx,9+dy,POTATO_Y if abs(dx)+abs(dy)>1 else POTATO_L)
    return g

def potato_pedestal():
    g=canvas(16,(170,165,180,255))
    rect(g,1,1,14,14,(200,195,210,255),fill=False)
    rect(g,3,3,12,12,(140,135,150,255),fill=False)
    px(g,8,8,POTATO_Y)
    for dy in range(-1,2):
        for dx in range(-1,2):
            if abs(dx)+abs(dy)==1: px(g,8+dx,8+dy,AMBER)
    return g

def potato_battery():
    g=canvas(16,DARK_G)
    for y in range(2,14):
        for x in range(2,14):
            d=abs(x-8)+abs(y-8)
            if d<=5: px(g,x,y,POTATO_Y if d<=2 else AMBER)
    for i in range(0,16,2):
        px(g,i,0,DARK_G); px(g,i,15,DARK_G)
        px(g,0,i,DARK_G); px(g,15,i,DARK_G)
    return g

def potato_frying_table():
    g=canvas(16,(80,65,50,255))
    row(g,0,0,15,(110,90,70,255)); row(g,1,0,15,(100,80,60,255))
    for y in range(2,8):
        for x in range(2,14):
            px(g,x,y,(140,100,30,255) if (x+y)%3!=0 else (170,130,50,255))
    for x in [2,13]: col(g,x,9,15,(60,50,40,255))
    for x in range(4,12):
        px(g,x,8,ORANGE)
        if (x+8)%3==0: px(g,x,7,ORANGE_L)
    return g

def potato_refinery():
    g=canvas(16,(60,60,80,255))
    for y in range(2,14):
        for x in range(3,13):
            d=abs(x-8)
            px(g,x,y,(90,85,100,255) if d<4 else (70,70,90,255))
    for y in [4,8,11]: row(g,y,3,12,(50,50,70,255))
    rect(g,2,1,13,2,(110,110,130,255))
    col(g,14,6,10,(90,85,100,255)); px(g,15,8,POTATO_Y)
    return g

def potato_hash_well():
    g=canvas(16,SAND_B)
    rect(g,0,0,15,15,SAND_L,fill=False)
    rect(g,2,2,13,13,(170,145,90,255),fill=False)
    for dy in range(-2,3):
        for dx in range(-2,3):
            if abs(dx)+abs(dy)<=3: px(g,8+dx,8+dy,(30,25,20,255))
    return g

def potato_path():
    g=canvas(16,(150,130,80,255))
    for y in range(16):
        for x in range(16):
            if (x*3+y*5)%13<3: px(g,x,y,(130,108,60,255))
    return g

def potato_poison_farmland():
    g=canvas(16,(80,55,90,255))
    for y in range(16):
        for x in range(16):
            if (x*2+y*4)%11<2: px(g,x,y,(100,75,110,255))
    return g

def potato_poison_path():
    g=canvas(16,(90,50,100,255))
    for y in range(16):
        for x in range(16):
            if (x+y*3)%9<2: px(g,x,y,(120,70,130,255))
    return g

# ======= ITEM GENERATORS (32x32) =======

def i32(): return canvas(32,TRANS)

def item_blubby_berries():
    g=i32()
    for cx,cy,c in [(10,10,(200,80,100,255)),(20,9,(220,100,120,255)),(15,20,(190,70,90,255))]:
        circ(g,cx,cy,5,c,(230,130,150,255))
        px(g,cx,cy-5,GREEN); px(g,cx,cy-6,GREEN_L)
    for y in range(16,30): px(g,15,y,BROWN); px(g,16,y,BROWN_L)
    return g

def item_charoite():
    g=i32()
    pts=[(16,4),(24,8),(24,20),(16,26),(8,20),(8,8)]
    for i in range(len(pts)):
        x0,y0=pts[i]; x1,y1=pts[(i+1)%len(pts)]
        steps=max(abs(x1-x0),abs(y1-y0))
        for s in range(steps+1):
            t=s/max(steps,1)
            ix=int(x0+(x1-x0)*t); iy=int(y0+(y1-y0)*t)
            px(g,ix,iy,AMETHYST)
    for y in range(8,22):
        for x in range(8,24):
            if g[y][x]==list(TRANS):
                d=abs(x-16)+abs(y-15)
                if d<8: px(g,x,y,AMETHYST_L if d<4 else AMETHYST)
    px(g,16,15,WHITE)
    return g

def item_echo_shard():
    g=i32()
    for dy in range(-10,11):
        for dx in range(-6,7):
            if abs(dx)/6.0+abs(dy)/10.0<=1.0:
                c=ICE_L if abs(dx)+abs(dy)<8 else ICE_B
                px(g,16+dx,15+dy,c)
    for y in range(8,23):
        if y%3==0:
            for x in range(10,22):
                if g[y][x]!=list(TRANS): px(g,x,y,TEAL_D)
    return g

def item_fossil_fragment():
    g=i32()
    rect(g,7,10,24,20,BONE_Y)
    for y in range(10,21):
        for x in range(7,25):
            if g[y][x]!=list(TRANS):
                if (x+y)%5==0: px(g,x,y,BONE_W)
    circ(g,7,15,5,BONE_Y,BONE_W); circ(g,24,15,5,BONE_Y,BONE_W)
    return g

def item_hash_browns():
    g=i32()
    rect(g,5,8,26,22,(200,160,50,255))
    for y in range(9,22):
        for x in range(6,26):
            if (x*3+y*5)%13<3: px(g,x,y,(230,195,80,255))
            if (x+y*4)%11<2: px(g,x,y,(160,110,20,255))
    for x in range(5,27): px(g,x,8,(220,180,60,255)); px(g,x,9,(240,210,90,255))
    return g

def item_ichor_bottle():
    g=i32()
    col(g,15,5,7,GREY); col(g,16,5,7,GREY)
    for y in range(8,28):
        w=3+min(5,y-8) if y<16 else max(3,8-(y-16))
        for dx in range(-w,w+1): px(g,16+dx,y,TEAL if abs(dx)<w else TEAL_D)
    col(g,12,12,20,TEAL_L)
    for y in range(16,20):
        for x in range(12,20):
            if g[y][x]!=list(TRANS): px(g,x,y,ICE_L)
    return g

def item_ichor_bucket():
    g=i32()
    for y in range(12,28):
        w=7+(y-12)//4
        for dx in range(-w,w+1):
            if abs(dx)==w: px(g,16+dx,y,GREY)
            else: px(g,16+dx,y,TEAL)
    for x in range(10,23): px(g,x,13,TEAL_L)
    for x in range(10,22): px(g,x,8,GREY)
    for y in range(8,13): px(g,10,y,GREY); px(g,21,y,GREY)
    return g

def item_ichor_snowball():
    g=i32()
    circ(g,16,16,10,TEAL_D,TEAL); circ(g,16,16,5,TEAL,TEAL_L)
    for sx,sy in [(10,10),(22,10),(10,22),(22,22)]:
        px(g,sx,sy,ICE_L); px(g,sx+1,sy,ICE_L); px(g,sx,sy+1,ICE_L)
    return g

def item_lukes_moms_leftovers():
    g=i32()
    for y in range(10,25):
        for x in range(5,27):
            if y>15:
                if abs(x-16)<(25-y): px(g,x,y,ORANGE)
            else:
                if abs(x-16)<(y-9): px(g,x,y,ORANGE_L)
    for x in range(5,27): px(g,x,24,BROWN_L); px(g,x,25,BROWN)
    for y in range(10,25): px(g,5,y,BROWN_L); px(g,26,y,BROWN_L)
    circ(g,16,15,4,WHITE)
    return g

def item_mcdonalds_burger():
    g=i32()
    for y in range(5,12):
        w=min(10,y-4,16-y+6)
        for dx in range(-w,w+1): px(g,16+dx,y,BURGER_L if y<=8 else BURGER_B)
    for sx,sy in [(13,6),(18,7),(21,6),(11,8)]: px(g,sx,sy,WHITE)
    for x in range(7,25):
        for y in range(13,15): px(g,x,y,LETTUCE if x%3!=0 else GREEN)
    for x in range(8,24):
        for y in range(15,19): px(g,x,y,BEEF_D if (x+y)%5==0 else BEEF_L)
    for x in range(7,25):
        for y in range(19,23): px(g,x,y,BURGER_B)
    return g

def item_mega_spud_heart():
    g=i32()
    for y in range(4,28):
        for x in range(4,28):
            nx=(x-16)/10.0; ny=-(y-18)/10.0
            if (nx*nx+ny*ny-1)**3-nx*nx*ny*ny*ny<=0:
                d=abs(nx)+abs(ny); px(g,x,y,POTATO_L if d<1.2 else POTATO_Y)
    return g

def item_monarch_membrane():
    g=i32()
    for y in range(8,26):
        for x in range(4,28):
            d=abs(x-16)*0.6+abs(y-17)*0.9
            if d<9:
                v=abs(x-16)/9.0
                r=int(60+v*80); gg=int(40+v*60); b=int(90+v*100)
                px(g,x,y,(r,gg,b,180 if d>7 else 220))
    for i in range(5):
        for y in range(12,25):
            if abs(y-18)<3+i: px(g,8+i*3,y,PURPLE_L)
    return g

def item_monarch_template():
    g=i32()
    for dy in range(-10,11):
        for dx in range(-10,11):
            if abs(dx)/10.0+abs(dy)/10.0<=1.0:
                c=PURPLE_L if abs(dx)+abs(dy)<12 else PURPLE_M; px(g,16+dx,16+dy,c)
    for dy in range(-4,5):
        for dx in range(-4,5):
            if abs(dx)/4.0+abs(dy)/4.0<=1.0: px(g,16+dx,16+dy,PURPLE_D)
    px(g,16,16,SOUL_L)
    return g

def _nuzzle_wool(r,gv,b):
    g=i32()
    for y in range(6,26):
        for x in range(5,27):
            d=abs(x-16)*0.6+abs(y-16)*0.8
            if d<9:
                v=(x*3+y*7)%11
                rb=max(0,r-v*3); gb=max(0,gv-v*3); bb=max(0,b-v*3)
                px(g,x,y,(rb,gb,bb,255))
    for cx in [10,16,22]: circ(g,cx,8,4,(min(255,r+20),min(255,gv+20),min(255,b+20),255))
    return g

NUZZLE_WOOLS={"black":(30,30,30),"brown":(100,60,30),"cyan":(20,160,170),"gray":(100,100,100),
"green":(50,120,30),"light_blue":(100,180,220),"light_gray":(170,170,170),"lime":(90,200,50),
"magenta":(180,60,160),"orange":(210,110,20),"pink":(220,120,160),"purple":(100,30,160),
"red":(180,40,40),"white":(230,230,230),"yellow":(220,200,30)}

def item_overgrown_willow_boat():
    g=i32()
    for y in range(16,24):
        w=6+(y-15)//2
        for dx in range(-w,w+1):
            if abs(dx)==w or y==23: px(g,16+dx,y,MANGROVE_R)
            else: px(g,16+dx,y,MANGROVE_O)
    for y in range(17,23,2):
        for x in range(10,22):
            if g[y][x]==list(MANGROVE_O): px(g,x,y,WILLOW_D)
    rect(g,13,15,19,17,MANGROVE_O)
    return g

def item_overgrown_willow_chest_boat():
    g=item_overgrown_willow_boat()
    rect(g,11,8,20,15,MANGROVE_O); rect(g,11,8,20,15,MANGROVE_R,fill=False)
    row(g,12,11,20,MANGROVE_R); circ(g,15,13,2,AMBER)
    return g

def item_poisonous_mashed_potato():
    g=i32()
    for y in range(16,27):
        w=10-abs(y-21)
        for dx in range(-w,w+1):
            px(g,16+dx,y,(100,75,55,255) if abs(dx)==w or y==26 else (140,110,70,255))
    for dy in range(-5,4):
        for dx in range(-8,9):
            if dx*dx*0.5+dy*dy<=20:
                c=(200,180,100,255) if dy<0 else (230,210,130,255); px(g,16+dx,16+dy,c)
    for sx,sy in [(10,13),(20,12),(14,10),(19,15)]:
        px(g,sx,sy,GREEN); px(g,sx+1,sy,GREEN_L)
    return g

def item_poisonous_potato_oil():
    g=i32()
    col(g,15,4,7,GREY); col(g,16,4,7,GREY)
    for y in range(8,28):
        w=2+min(6,(y-8)//2)
        for dx in range(-w,w+1):
            if abs(dx)==w: px(g,16+dx,y,GREY)
            else: px(g,16+dx,y,(90,60,160,220))
    for x in range(12,20): px(g,x,11,(120,90,180,255))
    return g

def item_potato_eye():
    g=i32()
    circ(g,16,16,12,POTATO_D,POTATO_Y); circ(g,16,16,7,POTATO_L,POTATO_L)
    circ(g,16,16,4,(60,100,30,255),(90,160,40,255)); circ(g,16,16,2,(20,15,10,255))
    for dy in range(-1,2):
        for dx in range(-1,2):
            if abs(dx)+abs(dy)==1: px(g,16+dx,16+dy,POTATO_L)
    return g

def item_potato_fries():
    g=i32()
    for y in range(14,28):
        for x in range(6,26):
            px(g,x,y,(200,40,40,255) if y==14 or y==27 or x==6 or x==25 else (180,30,30,255))
    for x in [9,12,15,18,21]:
        h=5+(x*2)%4
        for y in range(14-h,15):
            px(g,x,y,POTATO_L if y==14-h else POTATO_Y)
            px(g,x+1,y,POTATO_Y)
    return g

def item_potato_fruit():
    g=i32()
    circ(g,16,16,11,POTATO_D,POTATO_Y); circ(g,16,16,7,POTATO_L,POTATO_L)
    circ(g,12,11,2,WHITE)
    col(g,16,5,7,GREEN); px(g,15,5,GREEN_L); px(g,17,5,GREEN_L)
    return g

def item_potato_oil():
    g=i32()
    col(g,15,4,7,GREY); col(g,16,4,7,GREY)
    for y in range(8,28):
        w=2+min(6,(y-8)//2)
        for dx in range(-w,w+1):
            if abs(dx)==w: px(g,16+dx,y,GREY)
            else: px(g,16+dx,y,(220,190,60,180))
    for x in range(12,20): px(g,x,11,POTATO_L)
    return g

def item_potato_peeler():
    g=i32()
    for y in range(8,20):
        w=3-(y-8)//5
        for dx in range(-w,w+1): px(g,10+dx,y,GREY if abs(dx)==w else WHITE)
    for y in range(18,28): px(g,8,y,BROWN); px(g,9,y,BROWN_L); px(g,10,y,BROWN)
    for y in [20,24]: px(g,9,y,GREY)
    return g

def _raw_meat(r,gv,b,spot):
    g=i32()
    for y in range(10,23):
        for x in range(6,25):
            d=abs(x-15)+abs(y-16)
            if d<10: px(g,x,y,(r,gv,b,255))
    for mx,my in [(12,13),(18,15),(14,19),(20,12)]:
        for dy in range(-1,2):
            for dx in range(-1,2):
                if abs(dx)+abs(dy)<=1: px(g,mx+dx,my+dy,spot)
    return g

def item_raw_nuzzle_meat(): return _raw_meat(180,60,60,WHITE)
def item_raw_sifter_meat():  return _raw_meat(100,160,90,TEAL_L)
def item_raw_slabber_meat(): return _raw_meat(100,190,70,(150,220,100,255))

def item_rift_disc():
    g=i32()
    circ(g,16,16,12,(30,30,50,255),(50,50,90,255)); circ(g,16,16,4,(20,20,35,255))
    for i in range(5):
        for d in range(-8,9):
            x=16+int(d*i*0.4); y=16+int(d*(5-i)*0.3)
            if 0<=x<32 and 0<=y<32: px(g,x,y,TEAL_L)
    return g

def item_sculkflower():
    g=i32()
    for i in range(8):
        angle=i*math.pi/4
        for r in range(4,12):
            x=int(16+r*math.cos(angle)); y=int(16+r*math.sin(angle))
            px(g,x,y,PURPLE_M if r<8 else PURPLE_D)
    circ(g,16,16,4,SCULK_B,SCULK_L); px(g,16,16,TEAL_L)
    col(g,16,24,30,SCULK_L)
    return g

def item_sift_compass():
    g=i32()
    circ(g,16,16,13,(150,130,100,255),(180,160,120,255)); circ(g,16,16,10,(40,40,50,255))
    for y in range(8,16): px(g,16,y,(200,50,50,255))
    for y in range(16,24): px(g,16,y,WHITE)
    return g

def item_sift_core():
    g=i32()
    for dy in range(-10,11):
        for dx in range(-10,11):
            d=dx*dx*0.5+dy*dy
            if d<=50:
                c=TEAL_L if d<20 else TEAL; px(g,16+dx,16+dy,c)
    for dy in range(-4,5):
        for dx in range(-4,5):
            if abs(dx)+abs(dy)<=5:
                px(g,16+dx,16+dy,ICE_L if abs(dx)+abs(dy)<3 else TEAL_D)
    px(g,16,16,WHITE)
    return g

def item_sift_shake():
    g=i32()
    for y in range(8,28):
        w=5+(y-8)//5
        for dx in range(-w,w+1):
            if abs(dx)==w: px(g,16+dx,y,GREY)
            else: px(g,16+dx,y,TEAL)
    for dy in range(-4,2):
        for dx in range(-5,6):
            if dx*dx*0.5+dy*dy<=12: px(g,16+dx,9+dy,WHITE)
    col(g,20,4,14,(200,100,180,255))
    return g

def item_sift_shard():
    g=i32()
    for dy in range(-11,12):
        w=max(1,4-abs(dy)//3)
        for dx in range(-w,w+1):
            d=abs(dx)+abs(dy); px(g,16+dx,16+dy,AMETHYST_L if d<10 else AMETHYST)
    px(g,16,5,WHITE)
    return g

def item_siftite_ingot():
    g=i32()
    for y in range(9,24):
        w=7-abs(y-16)//3
        for dx in range(-w,w+1):
            if abs(dx)==w: px(g,16+dx,y,NETHERITE)
            else: px(g,16+dx,y,NETHERITE_L if dx<0 else TEAL_D)
    for y in range(10,23): px(g,10,y,TEAL)
    return g

def item_siftite_nugget():
    g=i32()
    for cx,cy,r in [(12,14,4),(20,16,3),(15,20,3),(19,10,3)]:
        circ(g,cx,cy,r,NETHERITE,NETHERITE_L); px(g,cx,cy-r+1,TEAL_D)
    return g

def item_siftite_template():
    g=i32()
    for dy in range(-11,12):
        for dx in range(-11,12):
            if abs(dx)/11.0+abs(dy)/11.0<=1.0:
                c=NETHERITE_L if abs(dx)+abs(dy)<14 else NETHERITE; px(g,16+dx,16+dy,c)
    for dy in range(-4,5):
        for dx in range(-4,5):
            if abs(dx)/4.0+abs(dy)/4.0<=1.0: px(g,16+dx,16+dy,TEAL_D)
    px(g,16,16,TEAL_L)
    return g

def _scroll(symbol_fn):
    g=i32()
    rect(g,7,5,24,26,(220,200,150,255))
    for y in range(7,25,3): row(g,y,8,23,(180,155,110,255))
    symbol_fn(g)
    return g

def item_soul_absorption_1():
    def sym(g): circ(g,16,15,5,SOUL_B,SOUL_M); px(g,16,15,SOUL_L); col(g,16,10,20,SOUL_L)
    return _scroll(sym)

def item_soul_absorption_2():
    g=item_soul_absorption_1()
    circ(g,20,20,3,SOUL_M,SOUL_L)
    return g

def item_soul_block():
    g=i32()
    rect(g,5,8,26,25,SOUL_M)
    for y in range(9,25):
        for x in range(6,26):
            d=abs(x-16)+abs(y-16)
            if d<8: px(g,x,y,SOUL_L)
            elif (x+y*2)%7<2: px(g,x,y,SOUL_B)
    for y in range(5,9):
        w=11-(8-y)*2
        for dx in range(-w,w+1): px(g,16+dx,y,SOUL_L if dx<0 else SOUL_M)
    return g

def item_wellspring_disc():
    g=i32()
    circ(g,16,16,12,(20,100,80,255),(40,150,120,255)); circ(g,16,16,4,(15,70,55,255))
    for dy in range(-8,9):
        for dx in range(-8,9):
            if 36<=dx*dx+dy*dy<=50: px(g,16+dx,16+dy,TEAL_L)
    return g

def item_sifter_cap():
    g=i32()
    for y in range(8,22):
        w=10-abs(y-14)//2
        for dx in range(-w,w+1):
            if abs(dx)==w or y==21: px(g,16+dx,y,SILT_M)
            else: px(g,16+dx,y,SILT_L)
    row(g,16,10,14,DARK_G); row(g,16,18,22,DARK_G)
    for cx,cy in [(13,11),(19,13),(15,18),(20,17)]: px(g,cx,cy,MOSS_G)
    return g

def item_sifter_hide():
    g=i32()
    rect(g,7,6,24,25,SILT_M)
    for y in range(7,25):
        for x in range(8,24):
            if (x*2+y*3)%11<3: px(g,x,y,SILT_L)
            if (x+y*4)%13<2: px(g,x,y,SILT_B)
    for x in range(7,25,3): px(g,x,6,MOSS_G); px(g,x,25,MOSS_G)
    return g

def willow_leaves():
    g=canvas(16,TRANS)
    for y in range(16):
        for x in range(16):
            d=abs(x-8)+abs(y-8)
            if d<=7:
                g[y][x]=list(WILLOW_L if d<=3 else WILLOW_B)
            if (x+y*2)%7==0: g[y][x]=list(TRANS)
    return g
# ======= DISPATCH TABLES =======

BLOCKS = {
    "sift_block_siftslate": siftslate,
    "sift_block_soulshale": soulshale,
    "sift_block_polished_soulshale": polished_soulshale,
    "sift_block_soulshale_bricks": soulshale_bricks,
    "sift_block_chiseled_soulshale": chiseled_soulshale,
    "sift_block_soulshale_slab": soulshale_slab,
    "sift_block_soulshale_stairs": soulshale_stairs,
    "sift_block_soulshale_wall": soulshale_wall,
    "sift_block_ichor_snow": ichor_snow,
    "sift_block_ichor_snow_block": ichor_snow_block,
    "sift_plant_dry_healthy_sculk": dry_healthy_sculk,
    "sift_plant_dry_healthy_sculk_growth": dry_sculk_growth,
    "sift_plant_dry_healthy_sculk_sprouts": dry_sculk_sprouts,
    "sift_plant_healthy_sculk": healthy_sculk,
    "sift_plant_healthy_sculk_sprouts": healthy_sculk_sprouts,
    "sift_plant_overgrown_chard": overgrown_chard,
    "sift_plant_overgrown_fronds": overgrown_fronds,
    "sift_plant_overgrown_hanging_roots": overgrown_hanging_roots,
    "sift_plant_overgrown_lotus": overgrown_lotus,
    "sift_plant_overgrown_stalks": overgrown_stalks,
    "sift_plant_sculkflower": sculkflower,
    "sift_plant_siftslate_growth": siftslate_growth,
    "sift_plant_siftslate_hanging_roots": siftslate_hanging_roots,
    "sift_plant_siftslate_stalks": siftslate_stalks,
    "sift_plant_sunburst_plant": sunburst_plant,
    "sift_plant_whisperbloom": whisperbloom,
    "sift_storage_charoite": storage_charoite,
    "sift_storage_siftite": storage_siftite,
    "overgrown_willow_button": willow_button,
    "overgrown_willow_door": willow_door,
    "overgrown_willow_fence": willow_fence,
    "overgrown_willow_fence_gate": willow_fence_gate,
    "overgrown_willow_hanging_sign": willow_hanging_sign,
    "overgrown_willow_leaves": willow_leaves,
    "overgrown_willow_log": willow_log,
    "overgrown_willow_planks": willow_planks,
    "overgrown_willow_pressure_plate": willow_pressure_plate,
    "overgrown_willow_roots": willow_roots,
    "overgrown_willow_sapling": willow_sapling,
    "overgrown_willow_shelf": willow_shelf,
    "overgrown_willow_sign": willow_sign,
    "overgrown_willow_slab": willow_slab,
    "overgrown_willow_stairs": willow_stairs,
    "overgrown_willow_stripped_log": willow_stripped_log,
    "overgrown_willow_stripped_wood": willow_stripped_wood,
    "overgrown_willow_trapdoor": willow_trapdoor,
    "overgrown_willow_vines": willow_vines,
    "overgrown_willow_wood": willow_wood,
    "potato_baked_potato_bricks": potato_baked_potato_bricks,
    "potato_battery": potato_battery,
    "potato_block": potato_block,
    "potato_bud": potato_bud,
    "potato_button": potato_button,
    "potato_compressed_block": potato_compressed,
    "potato_corrupted_peelgrass": potato_corrupted_peelgrass,
    "potato_door": potato_door,
    "potato_double_compressed_block": potato_double_compressed,
    "potato_fence": potato_fence,
    "potato_fence_gate": potato_fence_gate,
    "potato_floatato": potato_floatato,
    "potato_flower": potato_flower,
    "potato_frying_table": potato_frying_table,
    "potato_gravtater": potato_gravtater,
    "potato_hash_well": potato_hash_well,
    "potato_leaves": potato_leaves,
    "potato_log": potato_log,
    "potato_path": potato_path,
    "potato_pedestal": potato_pedestal,
    "potato_peelgrass": potato_peelgrass,
    "potato_planks": potato_planks,
    "potato_poison_farmland": potato_poison_farmland,
    "potato_poison_path": potato_poison_path,
    "potato_pressure_plate": potato_pressure_plate,
    "potato_quadruple_compressed_block": potato_quadruple_compressed,
    "potato_refinery": potato_refinery,
    "potato_slab": potato_slab,
    "potato_sprout": potato_sprout,
    "potato_stairs": potato_stairs,
    "potato_stripped_log": potato_stripped_log,
    "potato_stripped_wood": potato_stripped_wood,
    "potato_taterstone": potato_taterstone,
    "potato_terre_de_pomme": potato_terre_de_pomme,
    "potato_trapdoor": potato_trapdoor,
    "potato_triple_compressed_block": potato_triple_compressed,
    "potato_wood": potato_wood,
}

ITEMS = {
    "blubby_berries": item_blubby_berries,
    "charoite": item_charoite,
    "echo_shard": item_echo_shard,
    "fossil_fragment": item_fossil_fragment,
    "hash_browns": item_hash_browns,
    "ichor_bottle": item_ichor_bottle,
    "ichor_bucket": item_ichor_bucket,
    "ichor_snowball": item_ichor_snowball,
    "lukes_moms_leftovers": item_lukes_moms_leftovers,
    "mcdonalds_burger": item_mcdonalds_burger,
    "mega_spud_heart": item_mega_spud_heart,
    "monarch_membrane": item_monarch_membrane,
    "monarch_template": item_monarch_template,
    "overgrown_willow_boat": item_overgrown_willow_boat,
    "overgrown_willow_chest_boat": item_overgrown_willow_chest_boat,
    "poisonous_mashed_potato": item_poisonous_mashed_potato,
    "poisonous_potato_oil": item_poisonous_potato_oil,
    "potato_eye": item_potato_eye,
    "potato_fries": item_potato_fries,
    "potato_fruit": item_potato_fruit,
    "potato_oil": item_potato_oil,
    "potato_peeler": item_potato_peeler,
    "raw_nuzzle_meat": item_raw_nuzzle_meat,
    "raw_sifter_meat": item_raw_sifter_meat,
    "raw_slabber_meat": item_raw_slabber_meat,
    "rift_disc": item_rift_disc,
    "sculkflower": item_sculkflower,
    "sift_compass": item_sift_compass,
    "sift_core": item_sift_core,
    "sift_shake": item_sift_shake,
    "sift_shard": item_sift_shard,
    "siftite_ingot": item_siftite_ingot,
    "siftite_nugget": item_siftite_nugget,
    "siftite_template": item_siftite_template,
    "soul_absorption_1": item_soul_absorption_1,
    "soul_absorption_2": item_soul_absorption_2,
    "soul_block": item_soul_block,
    "wellspring_disc": item_wellspring_disc,
    "sifter_cap": item_sifter_cap,
    "sifter_hide": item_sifter_hide,
}
for color, rgb in NUZZLE_WOOLS.items():
    ITEMS[f"nuzzle_wool_{color}"] = (lambda rgb=rgb: _nuzzle_wool(*rgb))

# ======= MAIN =======

def main():
    root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    bdir = os.path.join(root,"itemsadder-content","contents","poisonouspotato","textures","block")
    idir = os.path.join(root,"itemsadder-content","contents","poisonouspotato","textures","item")
    errors = []
    print(f"Generating {len(BLOCKS)} block textures (16x16)...")
    for name, fn in BLOCKS.items():
        try:
            write_png(os.path.join(bdir, name+".png"), as_rows(fn()))
            print(f"  OK  {name}")
        except Exception as e:
            errors.append(f"block/{name}: {e}"); print(f"  ERR {name}: {e}")
    print(f"Generating {len(ITEMS)} item textures (32x32)...")
    for name, fn in ITEMS.items():
        try:
            write_png(os.path.join(idir, name+".png"), as_rows(fn()))
            print(f"  OK  {name}")
        except Exception as e:
            errors.append(f"item/{name}: {e}"); print(f"  ERR {name}: {e}")
    total = len(BLOCKS)+len(ITEMS)
    print(f"\n{total-len(errors)}/{total} textures generated.")
    if errors:
        for e in errors: print(f"  {e}")

if __name__ == "__main__":
    main()
