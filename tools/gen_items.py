#!/usr/bin/env python3
"""Пиксельные текстуры 32x32 для пилюль и духовных камней. Запуск: python3 tools/gen_items.py"""
import json, math
from pathlib import Path
from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/renegadeimmortal/textures/item"
N, FRAMES = 32, 12

def rgba(c, a=255): return tuple(c) + (a,)

def outline(img, color):
    src = img.copy(); s = src.load(); d = img.load()
    for y in range(N):
        for x in range(N):
            if s[x, y][3] < 200 and any(0 <= x+i < N and 0 <= y+j < N and s[x+i, y+j][3] >= 200
                                        for i, j in ((1,0), (-1,0), (0,1), (0,-1))):
                d[x, y] = rgba(color)

def sparkle(img, x, y, color, size):
    p = img.load()
    for i in range(-size, size+1):
        for px, py in ((x+i, y), (x, y+i)):
            if 0 <= px < N and 0 <= py < N:
                p[px, py] = rgba((255, 255, 255) if i == 0 else color, 255 - abs(i)*70)

def pill(ramp, vein, veins, sparks, aura=None, phase=None):
    """Даньяо: лакированный шарик с золотыми «узорами пилюли» (丹纹)."""
    img = Image.new("RGBA", (N, N)); p = img.load()
    cx, cy, r = 15.5, 16.5, 10.5
    for y in range(N):
        for x in range(N):
            dx, dy = (x-cx)/r, (y-cy)/r; q = dx*dx + dy*dy
            if q > 1: continue
            light = -dx*.55 - dy*.65 + math.sqrt(1-q)*.55
            i = 0 if light < -.05 else 1 if light < .28 else 2 if light < .62 else 3 if light < .9 else 4
            if q > .72 and dx + dy > .55: i = 1          # отсвет снизу
            p[x, y] = rgba(ramp[i])
    for k in range(veins):                               # изогнутые дуги-узоры
        off = (k - (veins-1)/2) * 5.2
        for t in range(-40, 41):
            u = t/40*9
            x, y = round(cx + u), round(cy + off + 2.6*math.sin(u/3.1 + k*1.7) - u*.25)
            if 0 <= x < N and 0 <= y < N and (x-cx)**2 + (y-cy)**2 < (r-1.3)**2: p[x, y] = rgba(vein)
    for x, y in ((11, 11), (12, 11), (11, 12), (13, 10)): p[x, y] = (255, 255, 255, 255)
    outline(img, tuple(v//3 for v in ramp[0]))
    if aura:                                             # ци вокруг пилюли
        for i in range(36):
            a = math.tau*i/36 + (0 if phase is None else math.tau*phase/3)
            if i % 12 < 6:
                x, y = round(cx + 13.6*math.cos(a)), round(cy + 13.6*math.sin(a))
                if 0 <= x < N and 0 <= y < N: p[x, y] = rgba(aura, 90 + (i % 12)*32)
    for j, (x, y) in enumerate(sparks):
        size = 2 if phase is None else (0, 1, 2, 1)[int(phase*4 + j) % 4]
        sparkle(img, x, y, ramp[4], size)
    return img

def crystal(d, base, top, width, ramp):
    """Гранёный кристалл: светлая, средняя и тёмная грани."""
    (bx, by), (tx, ty) = base, top
    ax, ay = tx-bx, ty-by; length = math.hypot(ax, ay); nx, ny = -ay/length*width, ax/length*width
    if nx > 0: nx, ny = -nx, -ny                          # nx смотрит влево, к свету
    at = lambda t, k: (round(bx + ax*t + nx*k), round(by + ay*t + ny*k))
    d.polygon([at(0, .6), at(.72, 1), at(1, 0), at(.72, -1), at(0, -.6)], fill=rgba(ramp[1]))
    d.polygon([at(0, .6), at(.72, 1), at(1, 0), at(.7, .2), at(0, .15)], fill=rgba(ramp[3]))
    d.polygon([at(0, -.6), at(.72, -1), at(1, 0), at(.7, -.35), at(0, -.3)], fill=rgba(ramp[0]))
    d.polygon([at(.72, 1), at(1, 0), at(.7, .2)], fill=rgba(ramp[4]))
    d.line([at(.08, .15), at(.68, .2)], fill=rgba(ramp[4]))

def stone(ramp, shards, sparks, rock=(70, 66, 82), phase=None):
    img = Image.new("RGBA", (N, N)); d = ImageDraw.Draw(img)
    for base, top, w in shards: crystal(d, base, top, w, ramp)
    d.polygon([(6, 28), (8, 24), (13, 26), (18, 23), (24, 25), (26, 28), (21, 30), (11, 30)], fill=rgba(rock))
    d.line([(8, 24), (13, 26), (18, 23), (24, 25)], fill=rgba(tuple(min(255, v+45) for v in rock)))
    outline(img, tuple(v//3 for v in ramp[0]))
    for j, (x, y) in enumerate(sparks):
        size = 1 if phase is None else (0, 1, 2, 1)[int(phase*4 + j) % 4]
        sparkle(img, x, y, ramp[3], size)
    return img

def save(name, frames):
    sheet = Image.new("RGBA", (N, N*len(frames)))
    for i, f in enumerate(frames): sheet.paste(f, (0, i*N))
    sheet.save(OUT / f"{name}.png")
    if len(frames) > 1:
        (OUT / f"{name}.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 3}}) + "\n")

JADE  = [(18, 84, 66), (34, 130, 96), (66, 182, 128), (138, 226, 164), (218, 255, 224)]
AMBER = [(122, 52, 12), (182, 92, 18), (232, 142, 32), (255, 196, 76), (255, 238, 176)]
CRIM  = [(82, 8, 30), (134, 14, 40), (190, 30, 48), (238, 84, 66), (255, 190, 150)]
PALE  = [(70, 108, 120), (110, 154, 164), (150, 192, 198), (192, 226, 226), (236, 252, 250)]
AZURE = [(20, 52, 128), (34, 92, 184), (56, 140, 228), (120, 196, 255), (218, 244, 255)]
VIOL  = [(54, 22, 112), (90, 40, 164), (134, 68, 212), (188, 126, 250), (236, 210, 255)]
GOLD  = [(148, 80, 14), (204, 128, 24), (244, 184, 48), (255, 224, 110), (255, 250, 214)]

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    save("lesser_healing_pill", [pill(JADE, (206, 240, 150), 1, [(25, 7)])])
    save("healing_pill", [pill(AMBER, (255, 240, 170), 2, [(25, 7), (5, 25)], aura=(255, 190, 70))])
    save("superior_healing_pill", [pill(CRIM, (255, 206, 92), 3, [(26, 6), (5, 9), (25, 27)],
                                        aura=(255, 176, 60), phase=i/FRAMES) for i in range(FRAMES)])
    save("low_grade_spirit_stone", [stone(PALE, [((16, 27), (14, 6), 5)], [(22, 9)])])
    save("mid_grade_spirit_stone", [stone(AZURE, [((19, 27), (26, 11), 3.5), ((14, 27), (12, 3), 5)],
                                          [(22, 6), (5, 17)])])
    save("high_grade_spirit_stone", [stone(VIOL, [((11, 27), (4, 12), 3.5), ((20, 27), (28, 10), 3.5),
                                                  ((16, 27), (16, 2), 5.5)], [(25, 4), (6, 6)])])
    save("supreme_spirit_stone", [stone(GOLD, [((9, 26), (2, 16), 3), ((22, 26), (30, 15), 3),
                                               ((12, 27), (7, 7), 3.5), ((20, 27), (25, 5), 3.5),
                                               ((16, 28), (16, 1), 6)], [(5, 4), (27, 22), (22, 2)],
                                        rock=(92, 34, 44), phase=i/FRAMES) for i in range(FRAMES)])
