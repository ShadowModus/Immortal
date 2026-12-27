#!/usr/bin/env python3
"""3D-модели и материалы для пилюль и духовных камней. Запуск: python3 tools/gen_items.py

Каждая модель — набор кубоидов Minecraft. Материалы лежат на листе 32x32 из 16 плиток 8x8."""
import json, math
from pathlib import Path
from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/renegadeimmortal"
TEX, MODELS, MOD = ASSETS / "textures/item", ASSETS / "models/item", "renegadeimmortal"
FRAMES = 12

# плитки листа
RAMP = range(0, 5)          # 0..4 — от тени к свету
SEAL, SMOKE, JADE_D, JADE, JADE_L = range(13, 18)
SMOOTH = range(24, 40)      # 16 оттенков для гладкой пилюли
VEIN, CORE, ROCK_D, ROCK, ROCK_L, DIM_D, DIM, DIM_L = range(5, 13)

PALETTES = {
    "lesser_healing_pill":    ([(18,84,66), (34,130,96), (66,182,128), (138,226,164), (218,255,224)], (206,240,150)),
    "healing_pill":           ([(122,52,12), (182,92,18), (232,142,32), (255,196,76), (255,238,176)], (255,244,190)),
    "superior_healing_pill":  ([(82,8,30), (134,14,40), (190,30,48), (238,84,66), (255,190,150)], (255,206,92)),
    "low_grade_spirit_stone":     ([(70,108,120), (110,154,164), (150,192,198), (192,226,226), (236,252,250)], (255,255,255)),
    "mid_grade_spirit_stone":     ([(20,52,128), (34,92,184), (56,140,228), (120,196,255), (218,244,255)], (200,240,255)),
    "high_grade_spirit_stone":    ([(54,22,112), (90,40,164), (134,68,212), (188,126,250), (236,210,255)], (250,225,255)),
    "supreme_spirit_stone":       ([(148,80,14), (204,128,24), (244,184,48), (255,224,110), (255,250,214)], (255,255,240)),
}

def mix(a, b, k): return tuple(round(a[i] + (b[i]-a[i])*k) for i in range(3))

def sheet(name, phase=0.0):
    ramp, vein = PALETTES[name]
    pulse = .5 + .5*math.sin(math.tau*phase)
    rock = (92,34,44) if name == "supreme_spirit_stone" else (70,66,82)
    dim = [mix(c, (72,72,80), .78) for c in (ramp[0], ramp[2], ramp[3])]
    colors = ramp + [mix(vein, (255,255,255), pulse*.6), mix(ramp[4], (255,255,255), .3 + pulse*.7),
                     mix(rock, (0,0,0), .35), rock, mix(rock, (255,255,255), .22)] + dim
    img = Image.new("RGBA", (64, 64)); p = img.load()
    for i, c in enumerate(colors):
        for y in range(8):
            for x in range(8):
                k = (3.5 - y)/28                               # лёгкий вертикальный перелив
                col = mix(c, (255,255,255), k) if k > 0 else mix(c, (0,0,0), -k)
                if i < 5 or i >= 10:
                    if i >= 10 and x + y in (5, 6): col = mix(col, (255,255,255), .16)   # косой блик грани
                    if i >= 10 and (x == 0 or y == 7): col = mix(col, (0,0,0), .08)
                p[i % 8*8 + x, i//8*8 + y] = col + (255,)
    def paint(tile, fn):
        for y in range(8):
            for x in range(8): p[tile % 8*8 + x, tile//8*8 + y] = fn(x, y)
    def smoke(x, y):
        q = math.hypot(x-3.5, y-3.5)
        return mix(ramp[4], (235,240,245), .6) + (max(0, int(190 - 34*q)),)
    paint(SMOKE, smoke)
    glow_col = mix(ramp[3], (255,255,255), pulse*.5) + (255,)
    for y in range(16):                                        # печать 16x16: два кольца и восемь рун
        for x in range(16):
            dx, dy = x-7.5, y-7.5; q = math.hypot(dx, dy); a = math.atan2(dy, dx)
            rune = 5.0 < q < 6.4 and math.cos(8*a) > .75
            p[x, 40 + y] = glow_col if 6.9 < q < 7.9 or 4.0 < q < 4.7 or rune else (0, 0, 0, 0)
    for tile, col in zip((JADE_D, JADE, JADE_L), ((38,104,86), (92,168,136), (174,226,196))):
        paint(tile, lambda x, y, col=col: mix(col, (255,255,255), .12 if (x*3 + y*5) % 11 < 2 else 0) + (255,))
    for k, tile in enumerate(SMOOTH):                          # плавный переход между пятью цветами
        t = k/15*4; a = min(3, int(t))
        paint(tile, lambda x, y, c=mix(ramp[a], ramp[a+1], t-a): c + (255,))
    return img

def uv(tile):
    x, y = tile % 8*2, tile//8*2
    return [x+.125, y+.125, x+1.875, y+1.875]

def box(a, b, tiles, rot=None, glow=False):
    """tiles: одна плитка или словарь грань->плитка."""
    if not isinstance(tiles, dict):
        tiles = {f: tiles for f in ("north","south","east","west","up","down")}
    e = {"from": [round(v,3) for v in a], "to": [round(v,3) for v in b],
         "faces": {f: {"uv": uv(t), "texture": "#all"} for f, t in tiles.items()}}
    if rot: e["rotation"] = {"origin": list(rot[0]), "axis": rot[1], "angle": rot[2]}
    if glow: e["forge_data"] = {"block_light": 15, "sky_light": 15}
    return e

# ---------- пилюли: воксельный шар с «узорами пилюли» ----------
DIRS = {"east":(1,0,0), "west":(-1,0,0), "up":(0,1,0), "down":(0,-1,0), "south":(0,0,1), "north":(0,0,-1)}

def octagon(cx, cz, half, y0, y1, tiles):
    a = (cx-half, y0, cz-half); b = (cx+half, y1, cz+half)
    return [box(a, b, tiles), box((a[0], y0, a[2]), (b[0], y1-.02, b[2]), tiles, ((cx, y0, cz), "y", 45))]

def lotus():
    """Нефритовое блюдце-лотос под пилюлей."""
    def t(side, top): return {"north": side, "south": side, "east": side, "west": side, "up": top, "down": JADE_D}
    out = octagon(8, 8, 2.2, 1.0, 2.0, t(JADE_D, JADE))
    out += octagon(8, 8, 3.6, 2.0, 2.8, t(JADE, JADE_L))
    for dx, dz, axis, angle in ((1,0,"z",22.5), (-1,0,"z",-22.5), (0,1,"x",-22.5), (0,-1,"x",22.5)):
        x, z = 8 + dx*3.9, 8 + dz*3.9
        hx, hz = (.5, 1.5) if dx else (1.5, .5)
        out.append(box((x-hx, 2.4, z-hz), (x+hx, 3.9, z+hz), t(JADE, JADE_L), ((x, 2.4, z), axis, angle)))
    return out

def smoke_wisps(grade):
    """Полупрозрачный дымок лекарственной Ци."""
    spots = [(1.2,6,9,2.2), (12.8,8.5,5,2.0), (2.4,11.5,4.5,1.6), (12.2,12.8,9.5,1.4), (6.5,14,10,1.2)]
    count = 3 if grade == 0 else 4 if grade < 3 else 5
    return [box((x,y,z), (x+s,y+s,z+s), SMOKE, ((x+s/2,y+s/2,z+s/2), "y", 45), True) for x,y,z,s in spots[:count]]

def pill(veins, motes):
    n, r, k_, o = 14, 7.05, .62, 3.66
    cells = {(x,y,z) for x in range(n) for y in range(n) for z in range(n)
             if (x-6.5)**2 + (y-6.5)**2 + (z-6.5)**2 <= r*r}
    light = (.45, .75, .48)
    def material(c):
        v = [(c[i]-6.5) for i in range(3)]; L = math.hypot(*v); v = [t/L for t in v]
        for k in range(veins):                                   # волнистые пояса
            axis = [(.2,1,.15), (1,.25,-.5), (-.35,.3,1)][k]; m = math.hypot(*axis)
            d = sum(v[i]*axis[i]/m for i in range(3))
            if abs(d - .17*math.sin(4*math.atan2(v[2], v[0]) + k*2)) < .075: return VEIN
        s = sum(v[i]*light[i] for i in range(3))
        return SMOOTH[max(0, min(15, int((s + .75)/1.75*16)))]
    elements = lotus() + smoke_wisps(len(motes))
    for face, d in DIRS.items():                                 # жадное объединение граней
        axis = next(i for i in range(3) if d[i]); u, w = [i for i in range(3) if i != axis]
        for s in range(n):
            todo = {(c[u], c[w]): material(c) for c in cells
                    if c[axis] == s and tuple(c[i]+d[i] for i in range(3)) not in cells}
            while todo:
                (a, b) = min(todo); m = todo[(a, b)]; wu = 1
                while todo.get((a+wu, b)) == m: wu += 1
                hw = 1
                while all(todo.get((a+i, b+hw)) == m for i in range(wu)): hw += 1
                for i in range(wu):
                    for j in range(hw): del todo[(a+i, b+j)]
                lo, hi = [0]*3, [0]*3
                plane = o + (s + (1 if d[axis] > 0 else 0))*k_ + (1.0 if axis == 1 else 0)
                lo[axis] = hi[axis] = plane
                lo[u], hi[u], lo[w], hi[w] = o+a*k_+(u == 1), o+(a+wu)*k_+(u == 1), o+b*k_+(w == 1), o+(b+hw)*k_+(w == 1)
                elements.append(box(lo, hi, {face: m}, glow=(m == VEIN)))
    for x, y, z, s in motes:                                     # искры Ци вокруг пилюли
        elements.append(box((x,y,z), (x+s,y+s,z+s), VEIN, rot=((x+s/2,y+s/2,z+s/2), "y", 45), glow=True))
    return elements

# ---------- духовные камни ----------
def faces(dim):
    a, b, c, top = (DIM_D, DIM, DIM, DIM_L) if dim else (2, 4, 3, 4)
    return {"west": a, "east": b, "north": b, "south": c, "up": top, "down": a}

def crystal(x, z, width, height, level, tilt=None, base=2.0, twist=False):
    """Призма из трёх сужающихся секций; ниже уровня level — светится Ци, выше — тусклый камень."""
    rot = ((x, base, z), tilt[0], tilt[1]) if tilt else None
    fill = base + height*level
    out = []
    y = base
    for part, scale in ((.68, 1.0), (.2, .7), (.12, .36)):
        top = y + height*part; h = width*scale/2
        cuts = [y] + ([fill] if y < fill < top else []) + [top]
        for lo, hi in zip(cuts, cuts[1:]):
            dim = (lo+hi)/2 > fill
            out.append(box((x-h, lo, z-h), (x+h, hi, z+h), faces(dim), rot))
            if twist and scale == 1.0:
                out.append(box((x-h*.96, lo, z-h*.96), (x+h*.96, hi-.02, z+h*.96), faces(dim), ((x, base, z), "y", 45)))
        y = top
    if level > 0:                                                # светящаяся прожилка
        front = z + width/2*(1.36 if twist else 1) + .02
        out.append(box((x-.3, base+.8, front-.02), (x+.3, min(fill, base+height*.62), front+.12), CORE, rot, True))
    return out

def rock():
    parts = [((3.5,0,4), (12.5,1.6,12)), ((2.5,0,6), (5,1,10.5)), ((10.5,0,3), (13.5,1.2,7.5)),
             ((5,1.6,5), (11,2.5,11)), ((9,0,10.5), (12,1,13.5))]
    return [box(a, b, {"up": ROCK_L, "down": ROCK_D, "north": ROCK, "west": ROCK_D, "south": ROCK_D, "east": ROCK})
            for a, b in parts]

def qi_seal():
    plate = box((1.2, 1.65, 1.2), (14.8, 1.65, 14.8), {"up": SEAL}, glow=True)
    plate["faces"]["up"]["uv"] = [0, 10, 4, 14]
    return [plate]

def vortex(grade, level):
    """Спираль Ци вокруг кристаллов: у полного камня длиннее."""
    count = int((8 + grade*3)*level)
    out = []
    for i in range(count):
        angle = i*.85; radius = 5.6 - i*.08; y = 3 + i*(9.5*level/max(1, count))
        x, z, h = 8 + radius*math.cos(angle), 8 + radius*math.sin(angle), .22 + .2*(i % 3)/2
        out.append(box((x-h, y, z-h), (x+h, y+h*2, z+h), CORE, ((x, y, z), "y", 45), True))
    return out

def stone(grade, level):
    out = rock() + (qi_seal() if level > .3 else []) + (vortex(grade, level) if level > .3 else [])
    if grade == 0:
        out += crystal(8, 8, 4.4, 11.5, level, twist=True)
    elif grade == 1:
        out += crystal(7.2, 8, 4.2, 12, level, twist=True)
        out += crystal(10.8, 8.4, 2.8, 8, level, ("z", -22.5))
    elif grade == 2:
        out += crystal(8, 8, 4.4, 12.5, level, twist=True)
        out += crystal(5.4, 8, 2.6, 8, level, ("z", 22.5))
        out += crystal(10.6, 8, 2.6, 8.8, level, ("z", -22.5))
        out += crystal(8, 10.6, 2.4, 7, level, ("x", 22.5))
    else:
        out += crystal(8, 8, 4.8, 13.5, level, twist=True)
        for x, z, w, h, tilt in ((5, 8, 2.8, 10, ("z", 22.5)), (11, 8, 2.8, 10, ("z", -22.5)),
                                 (8, 11, 2.6, 8.5, ("x", 22.5)), (8, 5, 2.4, 6, ("x", -22.5))):
            out += crystal(x, z, w, h, level, tilt)
        out += crystal(3.8, 11, 1.8, 4.5, level, ("z", 22.5), 1.0)
        out += crystal(12.4, 4.6, 1.8, 5, level, ("z", -22.5), 1.0)
    if level == 1.0 and grade > 0:                               # парящие осколки только у полного
        for x, y, z, s in [(2,11,8,.9), (13.5,13,7,.8), (11,15,11,.6), (4,14.5,6,.6)][:grade+1]:
            out.append(box((x,y,z), (x+s,y+s*1.6,z+s), CORE, ((x+s/2,y,z+s/2), "y", 45), True))
    return out

def display(scale, lift):
    def t(rot, move, s): return {"rotation": rot, "translation": move, "scale": [round(s,3)]*3}
    return {"gui": t([30,45,0], [0,lift,0], scale), "ground": t([0,0,0], [0,2,0], scale*.5),
            "fixed": t([0,0,0], [0,0,0], scale*.8),
            "thirdperson_righthand": t([75,45,0], [0,2.5,0], scale*.42),
            "firstperson_righthand": t([0,45,0], [0,3,0], scale*.55),
            "firstperson_lefthand": t([0,225,0], [0,3,0], scale*.55)}

def write(model, texture, elements, scale, lift, extra=None):
    data = {"gui_light": "front" if "pill" in model else "side", "textures": {"all": f"{MOD}:item/{texture}", "particle": f"{MOD}:item/{texture}"},
            "elements": elements, "display": display(scale, lift)}
    data.update(extra or {})
    (MODELS / f"{model}.json").write_text(json.dumps(data, separators=(",", ":")) + "\n")

def texture(name, animated):
    frames = [sheet(name, i/FRAMES) for i in range(FRAMES if animated else 1)]
    img = Image.new("RGBA", (64, 64*len(frames)))
    for i, f in enumerate(frames): img.paste(f, (0, i*64))
    img.save(TEX / f"{name}.png")
    if animated:
        (TEX / f"{name}.png.mcmeta").write_text('{"animation":{"frametime":3,"interpolate":true}}\n')

if __name__ == "__main__":
    TEX.mkdir(parents=True, exist_ok=True)
    for name in PALETTES: texture(name, True)
    write("lesser_healing_pill", "lesser_healing_pill", pill(1, []), 1.05, 0)
    write("healing_pill", "healing_pill", pill(2, [(1.2,11,9,1), (13.6,5,6,.9)]), 1.05, 0)
    write("superior_healing_pill", "superior_healing_pill",
          pill(3, [(1,11.5,8,1.1), (13.8,4,7,1), (12.5,13.5,6,.8), (2.5,2.5,11,.8)]), 1.05, 0)
    for grade, q in enumerate(("low", "mid", "high", "supreme")):
        name = f"{q}_grade_spirit_stone" if grade < 3 else "supreme_spirit_stone"
        scale = (.95, .93, .9, .86)[grade]
        write(f"{name}_half", name, stone(grade, .45), scale, .6)
        write(f"{name}_low", name, stone(grade, .2), scale, .6)
        write(name, name, stone(grade, 1.0), scale, .6, {"overrides": [
            {"predicate": {f"{MOD}:depleted": .34}, "model": f"{MOD}:item/{name}_half"},
            {"predicate": {f"{MOD}:depleted": .67}, "model": f"{MOD}:item/{name}_low"}]})
