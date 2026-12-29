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

OUTLINE = (20, 14, 24, 255)


def canvas():
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    return img, ImageDraw.Draw(img)


def outline(img):
    out = img.copy()
    for x in range(32):
        for y in range(32):
            if img.getpixel((x, y))[3]:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < 32 and 0 <= ny < 32 and img.getpixel((nx, ny))[3]:
                    out.putpixel((x, y), OUTLINE)
                    break
    return out


def hercules():  # club
    img, d = canvas()
    d.polygon([(5, 25), (8, 28), (18, 19), (27, 14), (28, 7), (24, 3), (17, 4), (12, 13)], fill=(150, 95, 50))
    d.line([(8, 25), (17, 15), (22, 7)], fill=(190, 135, 80), width=3)
    for p in [(20, 8), (24, 11), (17, 12), (23, 5)]:
        d.rectangle([p, (p[0] + 1, p[1] + 1)], fill=(100, 60, 30))
    d.line([(6, 23), (10, 27)], fill=(230, 190, 70), width=2)
    return img


def phoenix():  # flaming bird
    img, d = canvas()
    for side in (1, -1):
        def m(x, y):
            return (x if side == 1 else 31 - x, y)
        d.polygon([m(15, 14), m(2, 3), m(4, 10), m(2, 12), m(6, 15), m(4, 18), m(14, 21)], fill=(235, 90, 25))
        d.polygon([m(15, 15), m(6, 8), m(8, 13), m(8, 16), m(14, 19)], fill=(255, 175, 40))
    d.polygon([(13, 22), (18, 22), (21, 30), (16, 26), (15, 26), (10, 30)], fill=(235, 90, 25))
    d.ellipse([12, 11, 19, 23], fill=(255, 205, 60))
    d.ellipse([13, 6, 18, 12], fill=(255, 225, 100))
    d.polygon([(15, 2), (17, 6), (14, 6)], fill=(235, 90, 25))
    d.point([(14, 9), (17, 9)], fill=OUTLINE)
    return img


def cyclops():  # one big eye
    img, d = canvas()
    d.ellipse([3, 4, 28, 28], fill=(130, 150, 110))
    d.polygon([(4, 11), (16, 3), (27, 11), (16, 8)], fill=(85, 100, 70))
    d.ellipse([7, 10, 24, 23], fill=(245, 240, 225))
    d.ellipse([11, 11, 21, 22], fill=(200, 60, 40))
    d.ellipse([14, 14, 18, 19], fill=OUTLINE)
    d.rectangle([13, 13, 14, 14], fill=(255, 255, 255))
    return img


def minotaur():  # horned bull head
    img, d = canvas()
    d.polygon([(10, 9), (3, 9), (1, 2), (5, 6), (11, 6)], fill=(235, 225, 195))
    d.polygon([(21, 9), (28, 9), (30, 2), (26, 6), (20, 6)], fill=(235, 225, 195))
    d.polygon([(9, 7), (22, 7), (25, 14), (21, 28), (10, 28), (6, 14)], fill=(125, 70, 45))
    d.ellipse([10, 19, 21, 29], fill=(185, 125, 95))
    d.rectangle([12, 22, 13, 24], fill=OUTLINE)
    d.rectangle([18, 22, 19, 24], fill=OUTLINE)
    d.rectangle([10, 13, 12, 15], fill=(255, 60, 40))
    d.rectangle([19, 13, 21, 15], fill=(255, 60, 40))
    d.arc([13, 23, 18, 30], 0, 180, fill=(240, 200, 60))
    return img


def ares():  # war helmet
    img, d = canvas()
    d.polygon([(8, 9), (12, 2), (22, 2), (28, 9), (26, 16), (21, 8), (14, 7)], fill=(200, 35, 40))
    d.pieslice([6, 6, 25, 26], 180, 360, fill=(190, 145, 60))
    d.rectangle([6, 15, 25, 20], fill=(190, 145, 60))
    d.polygon([(6, 20), (13, 20), (13, 29), (9, 27)], fill=(160, 115, 45))
    d.polygon([(25, 20), (18, 20), (18, 29), (22, 27)], fill=(160, 115, 45))
    d.rectangle([9, 16, 22, 18], fill=OUTLINE)
    d.rectangle([15, 16, 16, 24], fill=(235, 195, 90))
    d.line([(9, 12), (13, 9)], fill=(250, 220, 130), width=2)
    return img


def kraken():  # octopus
    img, d = canvas()
    body = (60, 110, 160)
    for pts in ([(10, 17), (4, 21), (3, 27), (7, 29)], [(13, 18), (10, 25), (12, 30)],
                [(18, 18), (21, 25), (19, 30)], [(21, 17), (27, 21), (28, 27), (24, 29)]):
        d.line(pts, fill=body, width=3, joint="curve")
    d.ellipse([7, 2, 24, 20], fill=body)
    d.ellipse([10, 4, 16, 8], fill=(105, 165, 205))
    for x in (11, 18):
        d.rectangle([x, 12, x + 2, 15], fill=(255, 215, 70))
        d.point([(x + 1, 13), (x + 1, 14)], fill=OUTLINE)
    return img


def artemis():  # bow with moon arrow
    img, d = canvas()
    d.arc([-10, 3, 24, 37], 270, 360, fill=(150, 100, 60), width=3)
    d.line([(7, 4), (23, 20)], fill=(220, 220, 230), width=1)
    d.line([(4, 27), (24, 7)], fill=(190, 200, 225), width=2)
    d.polygon([(29, 2), (20, 5), (26, 11)], fill=(150, 225, 255))
    d.polygon([(3, 22), (3, 28), (9, 28), (7, 24)], fill=(235, 240, 255))
    d.ellipse([2, 2, 12, 12], fill=(235, 240, 200))
    d.ellipse([5, 1, 14, 10], fill=(0, 0, 0, 0))
    return img


def medusa():  # snake hair
    img, d = canvas()
    snake = (70, 160, 70)
    for pts in ([(11, 12), (5, 11), (3, 6)], [(13, 9), (10, 4), (12, 2)], [(18, 9), (22, 4), (19, 2)],
                [(20, 12), (26, 10), (28, 5)], [(10, 16), (4, 17), (3, 23)], [(21, 16), (27, 18), (28, 24)]):
        d.line(pts, fill=snake, width=3, joint="curve")
        x, y = pts[-1]
        d.rectangle([x - 2, y - 2, x + 2, y + 1], fill=(100, 195, 90))
        d.point((x, y - 1), fill=(255, 220, 50))
    d.ellipse([9, 8, 22, 28], fill=(180, 205, 165))
    d.rectangle([11, 15, 13, 17], fill=(255, 215, 40))
    d.rectangle([18, 15, 20, 17], fill=(255, 215, 40))
    d.point([(12, 16), (19, 16)], fill=OUTLINE)
    d.line([(13, 23), (18, 23)], fill=(120, 60, 80), width=1)
    return img


def werewolf():  # wolf head and moon
    img, d = canvas()
    d.ellipse([1, 1, 30, 30], fill=(60, 55, 100))
    d.ellipse([19, 3, 27, 11], fill=(240, 240, 200))
    fur = (130, 130, 140)
    d.polygon([(6, 3), (13, 11), (18, 11), (24, 6), (24, 17), (28, 21), (20, 23), (16, 30),
               (11, 23), (3, 21), (7, 17)], fill=fur)
    d.polygon([(8, 7), (11, 11), (8, 13)], fill=(200, 140, 140))
    d.polygon([(12, 21), (19, 21), (16, 29)], fill=(200, 200, 205))
    d.rectangle([10, 16, 12, 17], fill=(255, 190, 30))
    d.rectangle([19, 16, 21, 17], fill=(255, 190, 30))
    d.rectangle([14, 26, 17, 28], fill=OUTLINE)
    return img


def atlas():  # carrying the world
    img, d = canvas()
    d.ellipse([7, 1, 24, 18], fill=(55, 130, 200))
    d.polygon([(10, 5), (15, 3), (17, 7), (13, 10), (10, 9)], fill=(90, 175, 80))
    d.polygon([(17, 11), (22, 9), (22, 14), (18, 16)], fill=(90, 175, 80))
    skin = (215, 160, 115)
    d.line([(11, 24), (5, 21), (6, 13)], fill=skin, width=3, joint="curve")
    d.line([(20, 24), (26, 21), (25, 13)], fill=skin, width=3, joint="curve")
    d.ellipse([12, 18, 19, 25], fill=skin)
    d.polygon([(9, 25), (22, 25), (20, 31), (11, 31)], fill=(170, 120, 80))
    return img


def pegasus():  # wing
    img, d = canvas()
    d.polygon([(3, 27), (5, 14), (13, 5), (29, 2), (26, 7), (29, 9), (24, 12), (26, 15),
               (20, 17), (21, 21), (14, 22), (13, 26)], fill=(245, 245, 255))
    for a, b in (((7, 22), (26, 7)), ((8, 24), (23, 13)), ((8, 26), (18, 20))):
        d.line([a, b], fill=(160, 190, 235), width=2)
    d.line([(4, 24), (7, 13), (15, 7), (26, 3)], fill=(245, 205, 80), width=2)
    return img


def anubis():  # jackal head with gold collar
    img, d = canvas()
    black = (45, 40, 55)
    d.polygon([(8, 1), (13, 10), (17, 11), (19, 1), (22, 14), (29, 19), (28, 22), (19, 21),
               (19, 25), (7, 25), (7, 13)], fill=black)
    d.polygon([(9, 5), (11, 10), (9, 11)], fill=(230, 185, 60))
    d.polygon([(18, 5), (20, 12), (17, 11)], fill=(230, 185, 60))
    d.rectangle([15, 15, 18, 16], fill=(255, 215, 60))
    d.polygon([(5, 25), (21, 25), (24, 30), (3, 30)], fill=(230, 185, 60))
    for x in range(6, 22, 4):
        d.rectangle([x, 26, x + 1, 29], fill=(45, 110, 190))
    return img


def locked():
    img, d = canvas()
    d.arc([9, 3, 22, 20], 180, 360, fill=(170, 170, 180), width=3)
    d.rectangle([9, 11, 11, 15], fill=(170, 170, 180))
    d.rectangle([20, 11, 22, 15], fill=(170, 170, 180))
    d.rectangle([6, 14, 25, 28], fill=(110, 105, 120))
    d.ellipse([13, 17, 18, 22], fill=OUTLINE)
    d.rectangle([15, 20, 16, 25], fill=OUTLINE)
    return img


ICONS = [hercules, phoenix, cyclops, minotaur, ares, kraken, artemis, medusa, werewolf,
         atlas, pegasus, anubis, locked]

# ---------- menu backgrounds (176 x 72: the top part of a 3-row chest) ----------

GOLD = (222, 176, 74, 255)
DARK_GOLD = (130, 96, 38, 255)


def panel():
    rng = random.Random(7)
    img = Image.new("RGBA", (176, 72), (0, 0, 0, 255))
    for x in range(176):
        for y in range(72):
            n = rng.randint(-5, 5)
            img.putpixel((x, y), (36 + n, 29 + n, 50 + n, 255))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 175, 71], outline=OUTLINE)
    d.rectangle([1, 1, 174, 70], outline=GOLD)
    d.rectangle([2, 2, 173, 69], outline=DARK_GOLD)
    d.line([(4, 15), (171, 15)], fill=DARK_GOLD)
    return img


def slot(d, index, border, fill=(20, 15, 30, 255)):
    x, y = 7 + (index % 9) * 18, 17 + (index // 9) * 18
    d.rectangle([x, y, x + 17, y + 17], fill=fill, outline=border)


def ability_menu():
    img = panel()
    d = ImageDraw.Draw(img)
    # lines joining your ability to its three powers
    d.line([(88, 34), (88, 36)], fill=GOLD)
    d.line([(52, 35), (124, 35)], fill=DARK_GOLD)
    slot(d, 4, GOLD, (62, 40, 70, 255))
    for i in (11, 13, 15):
        slot(d, i, GOLD)
    slot(d, 22, (140, 90, 190, 255))
    for x in (22, 153):  # diamonds
        d.polygon([(x, 37), (x + 7, 44), (x, 51), (x - 7, 44)], outline=DARK_GOLD)
    return img


def admin_menu():
    img = panel()
    d = ImageDraw.Draw(img)
    for i in range(12):
        slot(d, i, GOLD)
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
    for draw in ICONS:
        name = draw.__name__
        outline(draw()).save(ASSETS / "textures" / "item" / f"{name}.png")
        write_json(ASSETS / "models" / "item" / f"{name}.json",
                   {"parent": "minecraft:item/generated",
                    "textures": {"layer0": f"superabilities:item/{name}"}})
        write_json(ASSETS / "items" / f"{name}.json",
                   {"model": {"type": "minecraft:model", "model": f"superabilities:item/{name}"}})
    ability_menu().save(ASSETS / "textures" / "gui" / "ability_menu.png")
    admin_menu().save(ASSETS / "textures" / "gui" / "admin_menu.png")
    outline(phoenix()).resize((64, 64), Image.NEAREST).save(PACK / "pack.png")

    def bitmap(file, char):
        return {"type": "bitmap", "file": f"superabilities:gui/{file}.png",
                "ascent": 13, "height": 72, "chars": [char]}

    write_json(ASSETS / "font" / "gui.json", {"providers": [
        {"type": "space", "advances": {"\uf801": -8, "\uf802": -169}},
        bitmap("ability_menu", "\ue000"),
        bitmap("admin_menu", "\ue001"),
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
