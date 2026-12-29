"""Builds the resource pack. Run from the project folder: python3 tools/make_pack.py"""
import hashlib
import json
import random
import zipfile
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
PACK = ROOT / "resourcepack"
ASSETS = PACK / "assets" / "superabilities"
OUT = ROOT / "SuperAbilities-ResourcePack.zip"

OUTLINE = (24, 16, 30, 255)
S = 64  # icon size

GOLD_C = (232, 184, 66)
BONE = (238, 228, 200)


def canvas():
    return Image.new("RGBA", (S, S), (0, 0, 0, 0))


def tone(c, f):
    """f > 0 moves toward white, f < 0 toward a cool dark."""
    target = (255, 250, 235) if f > 0 else (30, 12, 50)
    k = min(abs(f), 1)
    return tuple(int(c[i] + (target[i] - c[i]) * k) for i in range(3)) + (255,)


def part(img, color, kind, *args, shade=True, edge=True, **kw):
    """Draw one shape with a top-left light, a soft gradient and a thin dark edge."""
    mask = Image.new("L", (S, S), 0)
    getattr(ImageDraw.Draw(mask), kind)(*args, fill=255, **kw)
    box = mask.getbbox()
    if not box:
        return
    m, px = mask.load(), img.load()
    inside = lambda x, y: 0 <= x < S and 0 <= y < S and m[x, y] > 0
    x0, y0, x1, y1 = box
    for x in range(x0, x1):
        for y in range(y0, y1):
            if not m[x, y]:
                continue
            f = 0.0
            if shade:
                t = ((x - x0) / max(1, x1 - x0) + (y - y0) / max(1, y1 - y0)) / 2
                f = [0.16, 0.06, 0.0, -0.10, -0.20][min(4, int(t * 5))]
                if not inside(x + 2, y + 2) or not inside(x, y + 3):
                    f -= 0.22
                elif not inside(x - 2, y - 2):
                    f += 0.28
            px[x, y] = tone(color, f)
    if edge:
        for x in range(x0, x1):
            for y in range(y0, y1):
                if m[x, y] and any(not inside(x + dx, y + dy) and 0 <= x + dx < S and 0 <= y + dy < S
                                   and px[x + dx, y + dy][3]
                                   for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    px[x, y] = tone(color, -0.6)


def flat(img, color, kind, *args, **kw):
    part(img, color, kind, *args, shade=False, edge=False, **kw)


def outline(img):
    out = img.copy()
    src, dst = img.load(), out.load()
    for x in range(S):
        for y in range(S):
            if not src[x, y][3] and any(
                    0 <= x + dx < S and 0 <= y + dy < S and src[x + dx, y + dy][3]
                    for dx in (-1, 0, 1) for dy in (-1, 0, 1)):
                dst[x, y] = OUTLINE
    return out


def mirror(points):
    return [(S - 1 - x, y) for x, y in points]


def gem(img, x, y, r, color):
    part(img, color, "ellipse", [x - r, y - r, x + r, y + r])
    flat(img, (255, 255, 255), "rectangle", [x - r // 2, y - r // 2, x - r // 2 + 1, y - r // 2 + 1])


def hercules():  # studded club
    i = canvas()
    wood = (158, 100, 54)
    part(i, wood, "polygon", [(8, 50), (13, 56), (31, 42), (50, 33), (59, 21), (57, 10), (48, 4), (36, 6), (27, 18), (23, 32)])
    for line in ([(17, 46), (32, 31), (41, 15)], [(24, 46), (38, 37), (50, 27)]):
        flat(i, (112, 66, 36), "line", line, width=2)
    for x, y in ((40, 13), (50, 14), (33, 24), (45, 25), (52, 23)):
        gem(i, x, y, 3, (190, 190, 205))
    part(i, (120, 70, 40), "polygon", [(7, 50), (12, 45), (19, 52), (13, 57)])
    for k in (0, 4):
        part(i, GOLD_C, "line", [(9 + k, 47 - k), (16 + k, 54 - k)], width=3)
    part(i, GOLD_C, "ellipse", [3, 52, 12, 61])
    return i


def phoenix():
    i = canvas()
    for flip in (False, True):
        m = mirror if flip else (lambda p: p)
        part(i, (214, 50, 30), "polygon", m([(30, 28), (20, 17), (3, 4), (7, 17), (2, 19), (10, 28), (4, 31), (15, 37), (10, 41), (28, 42)]))
        part(i, (246, 122, 28), "polygon", m([(30, 30), (20, 21), (9, 12), (13, 23), (10, 25), (18, 31), (15, 34), (28, 39)]))
        part(i, (255, 192, 46), "polygon", m([(30, 31), (17, 21), (20, 28), (18, 29), (24, 35), (29, 37)]))
    part(i, (226, 66, 28), "polygon", [(27, 43), (36, 43), (44, 61), (35, 53), (32, 62), (28, 53), (19, 61)])
    part(i, (255, 168, 36), "polygon", [(29, 44), (34, 44), (36, 54), (32, 50), (27, 54)])
    part(i, (255, 196, 52), "ellipse", [24, 25, 39, 49])
    flat(i, (255, 236, 140), "ellipse", [28, 33, 35, 45])
    part(i, (232, 80, 30), "polygon", [(27, 17), (25, 5), (30, 11), (32, 2), (34, 11), (39, 5), (37, 17)])
    part(i, (255, 208, 70), "ellipse", [25, 13, 38, 27])
    for x in (28, 34):
        flat(i, OUTLINE[:3], "rectangle", [x, 18, x + 1, 20])
    part(i, (210, 110, 20), "polygon", [(30, 22), (33, 22), (32, 27)])
    return i


def cyclops():
    i = canvas()
    skin = (138, 164, 112)
    part(i, BONE, "polygon", [(25, 14), (32, 1), (39, 14)])
    for flip in (False, True):
        m = mirror if flip else (lambda p: p)
        part(i, skin, "polygon", m([(10, 26), (1, 20), (4, 36), (11, 40)]))
    part(i, skin, "ellipse", [7, 8, 56, 60])
    part(i, (245, 240, 228), "ellipse", [15, 24, 48, 45])
    part(i, (206, 82, 36), "ellipse", [22, 25, 41, 44])
    flat(i, (250, 160, 50), "ellipse", [26, 29, 37, 40])
    flat(i, OUTLINE[:3], "ellipse", [28, 31, 35, 38])
    flat(i, (255, 255, 255), "rectangle", [27, 29, 30, 31])
    part(i, (82, 100, 68), "polygon", [(12, 22), (22, 16), (32, 22), (41, 16), (51, 22), (50, 28), (41, 23), (32, 28), (22, 23), (13, 28)])
    part(i, (90, 56, 60), "chord", [21, 42, 42, 55], 0, 180)
    for x in (23, 37):
        part(i, BONE, "polygon", [(x, 49), (x + 2, 43), (x + 4, 49)])
    return i


def minotaur():
    i = canvas()
    for flip in (False, True):
        m = mirror if flip else (lambda p: p)
        part(i, BONE, "polygon", m([(21, 22), (10, 21), (4, 14), (3, 3), (9, 11), (15, 13), (24, 14)]))
        part(i, (120, 70, 44), "polygon", m([(18, 24), (6, 24), (9, 30), (18, 33)]))
    part(i, (134, 76, 46), "polygon", [(20, 13), (43, 13), (51, 27), (44, 52), (19, 52), (12, 27)])
    part(i, (86, 46, 32), "polygon", [(22, 13), (41, 13), (37, 22), (32, 18), (27, 23)])
    for flip in (False, True):
        m = mirror if flip else (lambda p: p)
        part(i, (64, 32, 26), "polygon", m([(17, 27), (29, 32), (28, 35), (18, 33)]))
        flat(i, (255, 62, 34), "polygon", m([(19, 31), (27, 34), (26, 36), (20, 35)]))
        flat(i, (255, 220, 90), "rectangle", [38, 33, 39, 34] if flip else [24, 33, 25, 34])
    part(i, (198, 138, 104), "ellipse", [18, 39, 45, 59])
    for x in (23, 36):
        flat(i, (60, 28, 28), "ellipse", [x, 45, x + 4, 50])
    part(i, GOLD_C, "arc", [25, 48, 38, 63], 0, 180, width=3)
    return i


def ares():  # crested helm
    i = canvas()
    part(i, (196, 32, 40), "polygon", [(16, 20), (20, 8), (31, 2), (45, 4), (56, 13), (60, 28), (55, 40), (50, 23), (40, 15), (28, 14)])
    for x in (26, 33, 40, 47):
        flat(i, (132, 16, 34), "line", [(x, 6), (x + 5, 17)], width=2)
    bronze = (196, 148, 62)
    part(i, bronze, "pieslice", [11, 12, 52, 56], 180, 360)
    part(i, bronze, "polygon", [(11, 33), (52, 33), (51, 44), (44, 59), (37, 57), (37, 42), (26, 42), (26, 57), (19, 59), (12, 44)])
    flat(i, OUTLINE[:3], "polygon", [(15, 35), (29, 36), (29, 40), (19, 41)])
    flat(i, OUTLINE[:3], "polygon", [(48, 35), (34, 36), (34, 40), (44, 41)])
    part(i, GOLD_C, "polygon", [(29, 14), (34, 14), (35, 48), (32, 52), (28, 48)])
    part(i, GOLD_C, "rectangle", [11, 30, 52, 34])
    for x in (16, 23, 40, 47):
        flat(i, (255, 236, 160), "rectangle", [x, 31, x + 1, 32])
    flat(i, (255, 232, 160), "arc", [16, 17, 46, 50], 190, 240, width=2)
    return i


def kraken():
    i = canvas()
    body = (52, 108, 164)
    arms = ([(20, 36), (10, 40), (4, 48), (6, 57), (13, 57), (12, 52)], [(26, 39), (20, 48), (20, 56), (26, 61), (29, 57)],
            [(38, 39), (44, 48), (44, 56), (37, 61), (34, 57)], [(43, 36), (53, 40), (59, 48), (57, 57), (50, 57), (51, 52)])
    for arm in arms:
        part(i, body, "line", arm, width=7, joint="curve")
        for x, y in arm[1:4]:
            flat(i, (176, 220, 232), "rectangle", [x - 1, y - 1, x, y])
    part(i, body, "ellipse", [13, 3, 50, 45])
    for x, y, r in ((22, 11, 4), (41, 14, 2), (35, 8, 2)):
        flat(i, (108, 172, 212), "ellipse", [x - r, y - r, x + r, y + r])
    for x in (18, 36):
        part(i, (255, 206, 58), "ellipse", [x, 25, x + 9, 35])
        flat(i, OUTLINE[:3], "rectangle", [x + 4, 27, x + 5, 33])
        flat(i, (255, 255, 255), "rectangle", [x + 2, 27, x + 3, 28])
    part(i, (30, 62, 104), "line", [(16, 22), (28, 26)], width=3)
    part(i, (30, 62, 104), "line", [(47, 22), (35, 26)], width=3)
    return i


def artemis():  # moon bow
    i = canvas()
    part(i, (214, 226, 244), "ellipse", [2, 2, 30, 30])
    cut = Image.new("L", (S, S), 0)
    ImageDraw.Draw(cut).ellipse([11, -2, 37, 25], fill=255)
    i.paste((0, 0, 0, 0), (0, 0), cut)
    part(i, (150, 104, 60), "arc", [-22, 8, 54, 84], 270, 360, width=6)
    for p in ([(16, 8), (21, 12)], [(52, 43), (48, 49)]):
        part(i, GOLD_C, "line", p, width=4)
    flat(i, (228, 232, 244), "line", [(17, 10), (28, 36), (52, 46)], width=1)
    part(i, (176, 190, 220), "line", [(13, 51), (49, 15)], width=4)
    part(i, (140, 222, 255), "polygon", [(61, 3), (41, 9), (48, 16), (55, 23)])
    flat(i, (236, 252, 255), "line", [(49, 15), (58, 6)], width=2)
    part(i, (236, 240, 255), "polygon", [(4, 47), (13, 47), (18, 52), (16, 61), (10, 55), (4, 56)])
    for x, y in ((36, 3), (58, 32), (5, 36)):
        flat(i, (255, 255, 230), "rectangle", [x, y - 2, x + 1, y + 3])
        flat(i, (255, 255, 230), "rectangle", [x - 2, y, x + 3, y + 1])
    return i


def medusa():
    i = canvas()
    snake = (66, 156, 72)
    snakes = ([(22, 24), (10, 26), (8, 17), (13, 12)], [(25, 18), (17, 13), (20, 6)], [(32, 17), (28, 9), (33, 4)],
              [(39, 18), (47, 13), (44, 6)], [(42, 24), (54, 26), (56, 17), (51, 12)],
              [(21, 33), (9, 36), (6, 46), (11, 51)], [(43, 33), (55, 36), (58, 46), (53, 51)])
    for body in snakes:
        part(i, snake, "line", body, width=6, joint="curve")
        x, y = body[-1]
        part(i, (104, 196, 90), "ellipse", [x - 5, y - 4, x + 5, y + 4])
        for dx in (-3, 2):
            flat(i, (255, 224, 40), "rectangle", [x + dx, y - 2, x + dx + 1, y - 1])
        flat(i, (220, 40, 70), "line", [(x, y + 4), (x, y + 7)], width=1)
    part(i, (178, 208, 164), "polygon", [(20, 22), (32, 18), (44, 22), (44, 41), (38, 55), (32, 60), (26, 55), (20, 41)])
    for x in (23, 34):
        part(i, (255, 210, 36), "ellipse", [x, 31, x + 7, 36])
        flat(i, OUTLINE[:3], "rectangle", [x + 3, 32, x + 4, 35])
        flat(i, (72, 104, 70), "line", [(x - 1, 27 if x < 30 else 30), (x + 8, 30 if x < 30 else 27)], width=2)
    flat(i, (130, 160, 122), "line", [(32, 36), (30, 43), (33, 44)], width=1)
    part(i, (138, 54, 84), "polygon", [(26, 49), (32, 47), (38, 49), (32, 53)])
    return i


def werewolf():
    i = canvas()
    part(i, (62, 56, 108), "ellipse", [2, 2, 61, 61])
    part(i, (246, 240, 196), "ellipse", [40, 7, 55, 22])
    fur = (128, 128, 142)
    part(i, fur, "polygon", [(11, 5), (25, 21), (38, 21), (52, 5), (50, 32), (58, 40), (48, 41), (52, 48), (40, 47),
                             (32, 59), (23, 47), (11, 48), (15, 41), (5, 40), (13, 32)])
    for flip in (False, True):
        m = mirror if flip else (lambda p: p)
        part(i, (190, 120, 128), "polygon", m([(15, 12), (22, 21), (16, 27)]))
        part(i, (78, 76, 94), "polygon", m([(17, 27), (30, 34), (29, 36), (18, 32)]))
        flat(i, (255, 184, 26), "polygon", m([(19, 32), (27, 35), (26, 38), (20, 36)]))
    part(i, (208, 206, 214), "polygon", [(27, 34), (36, 34), (43, 48), (32, 58), (20, 48)])
    part(i, (40, 30, 44), "polygon", [(27, 42), (36, 42), (32, 48)])
    part(i, (104, 36, 52), "polygon", [(25, 49), (38, 49), (32, 56)])
    for x in (26, 35):
        flat(i, (255, 255, 255), "polygon", [(x, 49), (x + 2, 49), (x + 1, 53)])
    return i


def atlas():
    i = canvas()
    skin = (218, 160, 114)
    part(i, (170, 108, 76), "polygon", [(18, 50), (45, 50), (48, 62), (15, 62)])
    for flip in (False, True):
        m = mirror if flip else (lambda p: p)
        part(i, skin, "line", m([(22, 52), (7, 45), (10, 28)]), width=8, joint="curve")
    part(i, skin, "ellipse", [23, 39, 40, 56])
    part(i, (92, 60, 46), "chord", [23, 39, 40, 52], 180, 360)
    flat(i, OUTLINE[:3], "line", [(27, 49), (29, 49)], width=1)
    flat(i, OUTLINE[:3], "line", [(34, 49), (36, 49)], width=1)
    part(i, (52, 128, 206), "ellipse", [13, 2, 50, 39])
    land = (92, 178, 78)
    part(i, land, "polygon", [(19, 9), (28, 5), (33, 10), (30, 15), (34, 18), (27, 24), (24, 18), (17, 17)])
    part(i, land, "polygon", [(36, 22), (45, 17), (49, 23), (43, 27), (44, 33), (37, 32)])
    part(i, land, "polygon", [(21, 28), (27, 27), (30, 34), (24, 34)])
    for x in (7, 50):
        part(i, skin, "ellipse", [x, 23, x + 7, 31])
    return i


def pegasus():  # feathered wing
    i = canvas()
    for color, pts in (
            ((150, 182, 236), [(10, 46), (30, 40), (58, 40), (46, 47), (50, 50), (34, 52), (36, 56), (20, 56), (10, 60)]),
            ((196, 214, 248), [(8, 40), (30, 30), (62, 26), (52, 33), (58, 36), (40, 41), (44, 45), (24, 46), (10, 52)]),
            ((246, 248, 255), [(5, 50), (6, 30), (18, 15), (36, 7), (61, 3), (52, 11), (60, 15), (46, 20), (54, 25), (36, 29), (40, 34), (20, 38), (14, 48)])):
        part(i, color, "polygon", pts)
    for a, b in (((14, 32), (44, 14)), ((15, 39), (36, 24)), ((14, 45), (26, 37))):
        flat(i, (164, 190, 236), "line", [a, b], width=2)
    part(i, GOLD_C, "line", [(8, 50), (8, 32), (19, 18), (37, 9), (58, 4)], width=4, joint="curve")
    gem(i, 9, 52, 6, (90, 200, 232))
    return i


def anubis():
    i = canvas()
    black = (54, 46, 70)
    part(i, black, "polygon", [(30, 20), (38, 1), (43, 24)])
    part(i, black, "polygon", [(14, 2), (25, 19), (35, 22), (40, 29), (59, 37), (58, 43), (39, 42), (38, 52), (14, 52), (12, 28)])
    part(i, GOLD_C, "polygon", [(16, 10), (22, 20), (17, 22)])
    part(i, GOLD_C, "polygon", [(37, 9), (39, 21), (35, 19)])
    part(i, (44, 100, 186), "polygon", [(12, 24), (22, 22), (20, 54), (8, 54)])
    for y in (29, 36, 43, 50):
        flat(i, GOLD_C, "line", [(12, y), (20, y - 1)], width=2)
    part(i, GOLD_C, "polygon", [(24, 30), (34, 29), (36, 33), (28, 34)])
    flat(i, OUTLINE[:3], "rectangle", [30, 30, 32, 32])
    flat(i, GOLD_C, "line", [(33, 33), (38, 38)], width=2)
    part(i, (26, 20, 36), "ellipse", [54, 36, 60, 42])
    part(i, GOLD_C, "polygon", [(10, 51), (41, 51), (51, 62), (2, 62)])
    for x in range(10, 44, 8):
        part(i, (44, 100, 186), "polygon", [(x, 54), (x + 4, 54), (x + 5, 60), (x - 1, 60)])
    return i


def locked():
    i = canvas()
    part(i, (178, 180, 196), "arc", [17, 5, 46, 44], 180, 360, width=7)
    for x in (17, 40):
        part(i, (178, 180, 196), "rectangle", [x, 22, x + 6, 32])
    part(i, (108, 100, 126), "rounded_rectangle", [10, 29, 53, 59], radius=6)
    part(i, (148, 140, 164), "rectangle", [14, 33, 49, 36])
    for x in (15, 46):
        for y in (40, 52):
            gem(i, x, y, 2, (190, 190, 205))
    flat(i, OUTLINE[:3], "ellipse", [27, 39, 36, 48])
    flat(i, OUTLINE[:3], "polygon", [(30, 45), (33, 45), (35, 55), (28, 55)])
    return i


ICONS = [hercules, phoenix, cyclops, minotaur, ares, kraken, artemis, medusa, werewolf,
         atlas, pegasus, anubis, locked]

# ---------- menu backgrounds: 352 x 144, drawn at twice the on-screen size ----------

GOLD = (232, 188, 86, 255)
GOLD_LIGHT = (255, 232, 160, 255)
GOLD_DARK = (138, 98, 40, 255)


def panel():
    img = Image.new("RGBA", (352, 144), OUTLINE)
    d = ImageDraw.Draw(img)
    for y in range(144):  # smooth, clean gradient
        t = y / 143
        d.line([(0, y), (351, y)], fill=(int(46 - 20 * t), int(34 - 14 * t), int(66 - 28 * t), 255))
    for box, color in (((0, 0, 351, 143), OUTLINE), ((2, 2, 349, 141), GOLD_DARK), ((3, 3, 348, 140), GOLD),
                       ((4, 4, 347, 139), GOLD), ((5, 5, 346, 138), GOLD_DARK), ((8, 8, 343, 135), (84, 62, 104, 255))):
        d.rectangle(box, outline=color)
    d.line([(6, 3), (345, 3)], fill=GOLD_LIGHT)
    # header bar
    d.rectangle([9, 9, 342, 30], fill=(28, 20, 42, 255))
    d.line([(9, 31), (342, 31)], fill=GOLD)
    d.line([(9, 32), (342, 32)], fill=GOLD_DARK)
    for x in (324, 334):
        diamond(d, x, 20, 3, GOLD, GOLD_DARK)
    for x, y in ((8, 8), (343, 8), (8, 135), (343, 135)):
        diamond(d, x, y, 7, GOLD, OUTLINE)
        diamond(d, x, y, 3, GOLD_LIGHT, GOLD_DARK)
    return img


def diamond(d, x, y, r, fill, edge):
    d.polygon([(x, y - r), (x + r, y), (x, y + r), (x - r, y)], fill=fill, outline=edge)


def slot_xy(index):
    return 2 * (7 + (index % 9) * 18), 2 * (17 + (index // 9) * 18)


def slot(d, index, rim=GOLD, inner=(20, 14, 32, 255)):
    x, y = slot_xy(index)
    d.rectangle([x, y, x + 35, y + 35], fill=OUTLINE)
    d.rectangle([x + 1, y + 1, x + 34, y + 34], fill=rim)
    d.rectangle([x + 3, y + 3, x + 32, y + 32], fill=inner)
    d.line([(x + 3, y + 3), (x + 32, y + 3)], fill=(8, 4, 16, 255), width=2)
    d.line([(x + 3, y + 32), (x + 32, y + 32)], fill=(70, 52, 92, 255))


def pillar(d, x):
    stone, light, dark = (150, 136, 166, 255), (196, 184, 208, 255), (92, 80, 112, 255)
    for y0, y1, grow in ((40, 45, 4), (46, 50, 1), (122, 126, 1), (127, 132, 4)):
        d.rectangle([x - 9 - grow, y0, x + 9 + grow, y1], fill=stone, outline=OUTLINE)
        d.line([(x - 8 - grow, y0 + 1), (x + 8 + grow, y0 + 1)], fill=light)
    d.rectangle([x - 8, 51, x + 8, 121], fill=stone, outline=OUTLINE)
    for dx in (-5, 0, 5):
        d.line([(x + dx, 53), (x + dx, 119)], fill=dark, width=2)
        d.line([(x + dx - 2, 53), (x + dx - 2, 119)], fill=light)


def ability_menu():
    img = panel()
    d = ImageDraw.Draw(img)
    top, left, mid, right = slot_xy(4), slot_xy(11), slot_xy(13), slot_xy(15)
    y = 69
    for width, color in ((4, GOLD_DARK), (2, GOLD)):
        d.line([(left[0] + 18, y), (right[0] + 18, y)], fill=color, width=width)
        for x, _ in (left, mid, right):
            d.line([(x + 18, y), (x + 18, mid[1])], fill=color, width=width)
    for i in (11, 13, 15):
        slot(d, i)
    slot(d, 4, GOLD_LIGHT, (70, 40, 82, 255))
    slot(d, 22, (164, 108, 214, 255))
    for side in (-1, 1):  # laurel flourishes beside your ability
        cx = top[0] + 18
        for n in range(6):
            x = cx + side * (26 + n * 9)
            diamond(d, x, 50 - (n % 2) * 4, 4 - n // 3, GOLD, GOLD_DARK)
        d.line([(cx + side * 19, 51), (cx + side * 76, 51)], fill=GOLD_DARK)
    pillar(d, 40)
    pillar(d, 311)
    return img


ADMIN_SLOTS = (1, 2, 3, 5, 6, 7, 10, 11, 12, 14, 15, 16)


def admin_menu():
    img = panel()
    d = ImageDraw.Draw(img)
    for i in ADMIN_SLOTS:
        slot(d, i)
    x = slot_xy(4)[0] + 18
    d.line([(x, 40), (x, 100)], fill=GOLD_DARK, width=2)
    for y in (40, 70, 100):
        diamond(d, x, y, 6, GOLD, OUTLINE)
    for y0 in (108, 122):
        d.line([(40, y0), (311, y0)], fill=(70, 52, 92, 255))
    for x in range(56, 300, 24):
        diamond(d, x, 115, 4, GOLD_DARK, OUTLINE)
    return img


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def build():
    write_json(PACK / "pack.mcmeta", {"pack": {
        "description": "SuperAbilities icons and menus",
        "pack_format": 46,
        "supported_formats": [46, 75],
        "min_format": 46,
        "max_format": 75,
    }})
    (ASSETS / "textures" / "item").mkdir(parents=True, exist_ok=True)
    (ASSETS / "textures" / "gui").mkdir(parents=True, exist_ok=True)
    for old in (ASSETS / "textures" / "gui").glob("*.png"):
        old.unlink()
    for draw in ICONS:
        name = draw.__name__
        outline(draw()).save(ASSETS / "textures" / "item" / f"{name}.png")
        write_json(ASSETS / "models" / "item" / f"{name}.json",
                   {"parent": "minecraft:item/generated",
                    "textures": {"layer0": f"superabilities:item/{name}"}})
        write_json(ASSETS / "items" / f"{name}.json",
                   {"model": {"type": "minecraft:model", "model": f"superabilities:item/{name}"}})
    # A font picture can be at most 256 px wide, so each menu is split into two halves.
    for name, image in (("ability_menu", ability_menu()), ("admin_menu", admin_menu())):
        image.crop((0, 0, 176, 144)).save(ASSETS / "textures" / "gui" / f"{name}_left.png")
        image.crop((176, 0, 352, 144)).save(ASSETS / "textures" / "gui" / f"{name}_right.png")
    outline(phoenix()).resize((128, 128), Image.NEAREST).save(PACK / "pack.png")

    def bitmap(file, char):
        return {"type": "bitmap", "file": f"superabilities:gui/{file}.png",
                "ascent": 13, "height": 72, "chars": [char]}

    write_json(ASSETS / "font" / "gui.json", {"providers": [
        {"type": "space", "advances": {"\uf801": -8, "\uf802": -169, "\uf803": -1}},
        bitmap("ability_menu_left", "\ue000"),
        bitmap("ability_menu_right", "\ue001"),
        bitmap("admin_menu_left", "\ue002"),
        bitmap("admin_menu_right", "\ue003"),
    ]})

    # Fixed timestamps, so the same art always gives the same SHA-1.
    with zipfile.ZipFile(OUT, "w") as z:
        for file in sorted(p for p in PACK.rglob("*") if p.is_file()):
            info = zipfile.ZipInfo(file.relative_to(PACK).as_posix(), (2026, 1, 1, 0, 0, 0))
            info.compress_type = zipfile.ZIP_DEFLATED
            z.writestr(info, file.read_bytes())
    print("sha1", hashlib.sha1(OUT.read_bytes()).hexdigest())


if __name__ == "__main__":
    build()
