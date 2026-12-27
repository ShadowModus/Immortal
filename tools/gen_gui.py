#!/usr/bin/env python3
"""Генератор GUI-текстур (оригинальная графика). Запуск из корня репозитория: python3 tools/gen_gui.py
Все координаты заданы в GUI-пикселях холста 480x280, текстуры пишутся в двойном разрешении."""
import math, random
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageFont, ImageChops

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/renegadeimmortal/textures/gui"
W, H, S = 480, 280, 2
GOLD, GOLD_DIM = (216, 179, 107), (122, 96, 58)
CYAN, RED = (120, 226, 232), (168, 38, 46)
CJK = "/usr/share/fonts/opentype/noto/NotoSerifCJK-Bold.ttc"
SERIF = "/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf"

def layer(size): return Image.new("RGBA", size, (0, 0, 0, 0))

def glow(img, xy, r, color, alpha):
    l = layer(img.size); x, y = xy
    ImageDraw.Draw(l).ellipse((x-r, y-r, x+r, y+r), fill=color + (alpha,))
    img.alpha_composite(l.filter(ImageFilter.GaussianBlur(r * .55)))

def ridge(img, base, amp, color, alpha, seed):
    rnd = random.Random(seed); w, h = img.size
    pts = [(0, base), (w, base + rnd.randint(-20, 20))]
    step = amp
    for _ in range(7):
        new = []
        for a, b in zip(pts, pts[1:]):
            new += [a, ((a[0]+b[0])/2, (a[1]+b[1])/2 + rnd.uniform(-step, step))]
        pts = new + [pts[-1]]; step *= .55
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).polygon(pts + [(w, h), (0, h)], fill=alpha)
    # тушевая размывка: плотный гребень, растворяющийся вниз
    fade = Image.new("L", img.size, 0); fd = ImageDraw.Draw(fade)
    top = min(p[1] for p in pts)
    for y in range(h):
        t = max(0, min(1, (y - top) / (h - top)))
        fd.line((0, y, w, y), fill=int(255 * (1 - .75 * t)))
    l = Image.new("RGBA", img.size, color + (0,)); l.putalpha(ImageChops.multiply(mask, fade))
    img.alpha_composite(l)

def mist(img, y, alpha, seed, color=(150, 190, 200)):
    rnd = random.Random(seed); l = layer(img.size); d = ImageDraw.Draw(l)
    for _ in range(38):
        x = rnd.randint(-60, img.width); yy = y + rnd.randint(-22, 22)
        d.ellipse((x, yy, x + rnd.randint(90, 240), yy + rnd.randint(8, 22)), fill=color + (rnd.randint(alpha//3, alpha),))
    img.alpha_composite(l.filter(ImageFilter.GaussianBlur(14)))

def sky():
    w, h = W*S, H*S
    img = Image.new("RGBA", (w, h)); d = ImageDraw.Draw(img)
    stops = [(0, (8, 8, 20)), (.45, (22, 24, 48)), (.7, (44, 26, 42)), (1, (7, 8, 14))]
    for y in range(h):
        t = y / (h - 1)
        for (a, ca), (b, cb) in zip(stops, stops[1:]):
            if a <= t <= b:
                k = (t - a) / (b - a)
                d.line((0, y, w, y), fill=tuple(int(ca[i] + (cb[i]-ca[i])*k) for i in range(3)) + (255,))
    rnd = random.Random(7)
    for _ in range(260):
        x, y = rnd.randrange(w), rnd.randrange(h*2//3)
        d.point((x, y), fill=(220, 232, 255, rnd.randint(50, 190)))
    glow(img, (480, 210), 190, (120, 30, 52), 120)
    ridge(img, 350, 120, (34, 40, 68), 255, 3); mist(img, 390, 60, 1)
    ridge(img, 415, 105, (19, 23, 42), 255, 11); mist(img, 470, 45, 2)
    ridge(img, 490, 80, (6, 8, 16), 255, 23)
    return img

def fret(d, x, y, sx, sy):
    """Угловой меандр."""
    path = [(0, 34), (0, 0), (34, 0), (34, 6), (6, 6), (6, 24), (22, 24), (22, 12), (14, 12), (14, 18)]
    d.line([(x + px*sx, y + py*sy) for px, py in path], fill=GOLD + (255,), width=3)

def frame(img):
    d = ImageDraw.Draw(img); w, h = img.size
    d.rectangle((0, 0, w-1, h-1), outline=(4, 3, 6, 255), width=6)
    d.rectangle((7, 7, w-8, h-8), outline=GOLD_DIM + (255,), width=3)
    d.rectangle((13, 13, w-14, h-14), outline=(86, 24, 32, 255), width=2)
    for x, sx in ((10, 1), (w-11, -1)):
        for y, sy in ((10, 1), (h-11, -1)):
            fret(d, x, y, sx, sy)

def title(img, text):
    d = ImageDraw.Draw(img); f = ImageFont.truetype(SERIF, 30)
    tw = d.textlength(text, font=f); cx = img.width / 2
    glow(img, (int(cx), 45), 80, (90, 40, 30), 90); d = ImageDraw.Draw(img)
    d.text((cx + 2, 44), text, font=f, fill=(0, 0, 0, 220), anchor="mm")
    d.text((cx, 42), text, font=f, fill=(248, 218, 148, 255), anchor="mm")
    for s in (-1, 1):
        a = cx + s*(tw/2 + 18)
        d.line((a, 42, a + s*110, 42), fill=GOLD + (200,), width=2)
        d.polygon([(a, 36), (a+6, 42), (a, 48), (a-6, 42)], fill=CYAN + (255,))
    # печать «仙逆»
    d.rounded_rectangle((34, 22, 74, 88), 4, fill=RED + (240,), outline=(232, 190, 150, 255), width=2)
    sf = ImageFont.truetype(CJK, 30)
    d.text((54, 40), "仙", font=sf, fill=(252, 230, 204, 255), anchor="mm")
    d.text((54, 70), "逆", font=sf, fill=(252, 230, 204, 255), anchor="mm")

def panel(img, box):
    """Полупрозрачный свиток с валиками сверху и снизу."""
    x, y, x2, y2 = [v*S for v in box]
    l = layer(img.size); d = ImageDraw.Draw(l)
    d.rectangle((x, y, x2, y2), fill=(6, 10, 18, 188))
    d.rectangle((x+6, y+6, x2-6, y2-6), outline=GOLD_DIM + (170,), width=1)
    for yy in (y, y2):
        d.rounded_rectangle((x-6, yy-4, x2+6, yy+4), 4, fill=(74, 30, 30, 255), outline=GOLD_DIM + (255,))
        for xx in (x-10, x2+10):
            d.ellipse((xx-5, yy-6, xx+5, yy+6), fill=GOLD + (255,))
    img.alpha_composite(l)

def figure(img):
    """Обезличенный силуэт культиватора в позе лотоса; узлы меридианов рисует игра."""
    l = layer(img.size); d = ImageDraw.Draw(l)
    def P(pts): return [(x*S, y*S) for x, y in pts]
    body = P([(97,100),(111,100),(132,112),(142,132),(150,164),(136,174),(130,160),(126,186),(160,196),(166,208),
              (146,218),(104,222),(62,218),(42,208),(48,196),(82,186),(78,160),(72,174),(58,164),(66,132),(76,112)])
    d.polygon(body, fill=(22, 44, 58, 245))
    d.ellipse((91*S, 72*S, 117*S, 104*S), fill=(22, 44, 58, 245))
    d.ellipse((98*S, 62*S, 110*S, 76*S), fill=(12, 20, 30, 255))
    d.line(P([(96,69),(113,66)]), fill=GOLD + (255,), width=3)
    halo = l.getchannel("A").filter(ImageFilter.MaxFilter(9)).filter(ImageFilter.GaussianBlur(10))
    g = Image.new("RGBA", img.size, (70, 180, 200, 0)); g.putalpha(halo.point(lambda a: a*2//3))
    img.alpha_composite(g); img.alpha_composite(l)
    d = ImageDraw.Draw(img)
    d.line(body + body[:1], fill=(130, 200, 205, 190), width=2)
    for line in ([(104,104),(88,130),(84,160)], [(104,104),(120,130),(124,160)], [(62,208),(104,198),(146,208)]):
        d.line(P(line), fill=(130, 200, 205, 80), width=2)
    # лотос
    for i in (-4, 4, -3, 3, -2, 2, -1, 1, 0):
        cx, top = 104 + i*13, 216 + abs(i)*2
        right = [(cx + 11*math.sin(math.pi*t/12), top + (238-top)*t/12) for t in range(13)]
        left = [(2*cx - x, y) for x, y in reversed(right)]
        d.polygon(P(right + left), fill=(122 - abs(i)*9, 32, 58, 245), outline=(236, 150, 160, 230))

def bead(full):
    """Жемчужина, бросающая вызов небесам — она же шкала Ци."""
    n = 192; img = layer((n, n)); c = n//2; r = 80
    # свечение только у пустой основы: заполнение обрезается по высоте и не должно тащить прямоугольный ореол
    if not full: glow(img, (c, c), r, (40, 120, 170), 100)
    core = layer((n, n)); px = core.load(); rnd = random.Random(5)
    for y in range(n):
        for x in range(n):
            dx, dy = (x-c)/r, (y-c)/r; q = math.hypot(dx, dy)
            if q > 1: continue
            swirl = math.sin(3*math.atan2(dy, dx) + 9*q) * .5 + .5
            light = max(0, 1 - math.hypot(dx+.35, dy+.4)) 
            if full:
                col = (20 + 90*swirl*(1-q) + 170*light, 100 + 110*swirl + 70*light, 145 + 80*swirl + 40*light)
            else:
                col = (14 + 22*swirl + 70*light, 16 + 20*swirl + 70*light, 30 + 30*swirl + 90*light)
            k = 1 - .45*q**3
            px[x, y] = tuple(min(255, int(v*k)) for v in col) + (255,)
    img.alpha_composite(core)
    d = ImageDraw.Draw(img)
    d.ellipse((c-r, c-r, c+r, c+r), outline=(214, 236, 240, 190) if full else (120, 126, 150, 200), width=3)
    d.arc((c-r+12, c-r+12, c+r-12, c+r-12), 195, 262, fill=(255, 255, 255, 170), width=5)
    return img

def halo_ring():
    n = 272; img = layer((n, n)); d = ImageDraw.Draw(img); c = n/2
    for r, a, w in ((128, 190, 3), (112, 110, 2)):
        d.ellipse((c-r, c-r, c+r, c+r), outline=GOLD + (a,), width=w)
    for i in range(48):
        t = math.tau*i/48; a, b = (114, 126) if i % 6 == 0 else (118, 123)
        d.line((c+a*math.cos(t), c+a*math.sin(t), c+b*math.cos(t), c+b*math.sin(t)), fill=GOLD + (210,), width=3)
    f = ImageFont.truetype(CJK, 17)
    for i, ch in enumerate("乾兑离震巽坎艮坤"):
        t = math.tau*i/8 - math.pi/2; x, y = c+120*math.cos(t), c+120*math.sin(t)
        d.ellipse((x-12, y-12, x+12, y+12), fill=(20, 12, 20, 255), outline=GOLD + (230,), width=2)
        d.text((x, y), ch, font=f, fill=(255, 224, 160, 255), anchor="mm")
    return img

def buttons():
    """Три состояния: обычное, наведение, недоступно (140x26 каждое)."""
    img = layer((280, 156))
    for i, (fill, edge) in enumerate((((74, 24, 32), GOLD), ((128, 36, 44), (255, 222, 150)), ((34, 34, 40), (92, 90, 92)))):
        b = layer((280, 52)); d = ImageDraw.Draw(b)
        pts = [(14, 2), (265, 2), (277, 26), (265, 49), (14, 49), (2, 26)]
        d.polygon(pts, fill=fill + (245,))
        for y in range(4, 24): d.line((16, y, 263, y), fill=(255, 255, 255, max(0, 22-y)))
        d.line(pts + pts[:1], fill=edge + (255,), width=3)
        d.line([(20, 8), (259, 8)], fill=edge + (90,)); d.line([(20, 43), (259, 43)], fill=edge + (90,))
        for x in (20, 259): d.polygon([(x, 21), (x+5, 26), (x, 31), (x-5, 26)], fill=edge + (255,))
        img.alpha_composite(b, (0, i*52))
    return img

def node():
    """Белый светящийся узел, окрашивается в игре."""
    img = layer((32, 32)); glow(img, (16, 16), 11, (255, 255, 255), 190)
    d = ImageDraw.Draw(img); d.ellipse((10, 10, 22, 22), fill=(255, 255, 255, 255))
    return img

def effects_bg():
    img = sky(); frame(img); title(img, "ЭФФЕКТЫ КУЛЬТИВАЦИИ")
    panel(img, (18, 68, 214, 232)); panel(img, (266, 68, 462, 232))
    glow(img, (240*S, 150*S), 46, (40, 150, 180), 110)
    d = ImageDraw.Draw(img)
    for x, a in ((224, 110), (236, 180), (248, 255)):
        d.line([(x*S, 140*S), ((x+9)*S, 150*S), (x*S, 160*S)], fill=GOLD + (a,), width=6, joint="curve")
    return img

def icon(kind):
    """Значок эффекта 20x20: меч, щит или сосуд Ци в круглой оправе."""
    n = 80; img = layer((n, n)); d = ImageDraw.Draw(img)
    fill = {"damage": (112, 30, 40), "guard": (28, 70, 74), "qi": (30, 44, 92)}[kind]
    d.ellipse((2, 2, 77, 77), fill=fill + (255,), outline=GOLD + (255,), width=4)
    light = (250, 232, 190, 255)
    if kind == "damage":
        d.polygon([(60, 14), (66, 20), (34, 56), (24, 56), (24, 46)], fill=light)
        d.line((18, 42, 40, 64), fill=GOLD + (255,), width=7); d.line((27, 53, 17, 63), fill=GOLD + (255,), width=8)
    elif kind == "guard":
        d.polygon([(40, 14), (62, 23), (58, 48), (40, 66), (22, 48), (18, 23)], fill=light)
        d.polygon([(40, 24), (52, 30), (50, 46), (40, 55), (30, 46), (28, 30)], fill=fill + (255,))
    else:
        d.ellipse((18, 18, 62, 62), outline=light, width=5)
        d.arc((28, 28, 52, 52), 20, 250, fill=CYAN + (255,), width=6); d.ellipse((36, 36, 44, 44), fill=light)
    return img.resize((40, 40), Image.LANCZOS)

def cultivation_bg():
    img = sky(); frame(img); title(img, "ПУТЬ КУЛЬТИВАЦИИ")
    panel(img, (18, 50, 150, 232)); panel(img, (330, 50, 462, 232))
    return img

def meridian_bg():
    img = sky(); frame(img); title(img, "ВНУТРЕННИЕ МЕРИДИАНЫ")
    panel(img, (18, 50, 190, 248)); panel(img, (200, 50, 462, 248)); figure(img)
    return img

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, im in {"cultivation_bg": cultivation_bg(), "meridian_bg": meridian_bg(), "effects_bg": effects_bg(),
                     "icon_damage": icon("damage"), "icon_guard": icon("guard"), "icon_qi": icon("qi"), "bead_empty": bead(False),
                     "bead_full": bead(True), "halo_ring": halo_ring(), "buttons": buttons(), "node": node()}.items():
        im.save(OUT / f"{name}.png", optimize=True); print(name, im.size)
