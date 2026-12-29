"""Builds the resource pack. Run from the project folder: python3 tools/make_pack.py"""
import hashlib
import json
import math
import random
import re
import zipfile
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
PACK = ROOT / "resourcepack"
NS = PACK / "assets" / "superabilities"
OUT = ROOT / "SuperAbilities-ResourcePack.zip"
EMBLEM = ROOT / "tools" / "art" / "hercules_emblem.png"

FRAMES = 8  # animation steps of the slide-out

# ====================== emblem icons (drawn at 512, saved at 128) ======================

TAN = (172, 122, 82, 255)
DARK = (40, 22, 17, 255)
MID = (72, 42, 28, 255)


def qbez(a, b, c, n=16):
    return [((1 - t) ** 2 * a[0] + 2 * (1 - t) * t * b[0] + t * t * c[0],
             (1 - t) ** 2 * a[1] + 2 * (1 - t) * t * b[1] + t * t * c[1])
            for t in (i / n for i in range(n + 1))]


def leaf(d, a, b, width, color=TAN):
    mx, my = (a[0] + b[0]) / 2, (a[1] + b[1]) / 2
    dx, dy = b[0] - a[0], b[1] - a[1]
    length = math.hypot(dx, dy) or 1
    px, py = -dy / length * width, dx / length * width
    d.polygon(qbez(a, (mx + px, my + py), b) + qbez(b, (mx - px, my - py), a), fill=color)


def curve(d, a, b, c, width, color=TAN, taper=False):
    pts = qbez(a, b, c, 40)
    for i, (x, y) in enumerate(pts):
        r = width / 2 * (1 - 0.75 * i / 40 if taper else 1)
        d.ellipse([x - r, y - r, x + r, y + r], fill=color)


def circle(d, x, y, r, color=TAN):
    d.ellipse([x - r, y - r, x + r, y + r], fill=color)


def both(points):
    return [points, [(512 - x, y) for x, y in points]]


def hercules_fallback(d):
    for y, h in ((150, 26), (190, 34)):
        d.rectangle([150, y, 362, y + h], fill=TAN)
    d.rectangle([190, 240, 322, 410], fill=TAN)
    for x in (215, 250, 285):
        d.rounded_rectangle([x, 252, x + 14, 400], 7, fill=DARK)


def phoenix(d):
    for side in (1, -1):
        def m(x, y):
            return (256 + side * (x - 256), y)
        for tip, root, w in (((70, 105), (240, 290), 34), ((62, 175), (238, 300), 30),
                             ((78, 243), (240, 315), 27), ((115, 300), (244, 325), 23)):
            leaf(d, m(*root), m(*tip), w * side)
    leaf(d, (256, 200), (256, 370), 54)
    circle(d, 256, 180, 34)
    leaf(d, (256, 165), (252, 78), 22)
    d.polygon([(284, 176), (318, 192), (280, 196)], fill=TAN)
    circle(d, 266, 172, 8, DARK)
    for x, y in ((180, 440), (256, 462), (332, 440)):
        leaf(d, (256, 340), (x, y), 24)


def cyclops(d):
    d.polygon(qbez((80, 256), (256, 90), (432, 256)) + qbez((432, 256), (256, 420), (80, 256)), fill=TAN)
    circle(d, 256, 256, 80, DARK)
    circle(d, 256, 256, 54)
    circle(d, 256, 256, 24, DARK)
    circle(d, 282, 232, 13)
    curve(d, (95, 175), (256, 40), (417, 175), 30)
    for x in (150, 256, 362):
        leaf(d, (x, 370 if x == 256 else 345), (x + (x - 256) * 0.3, 440 if x == 256 else 405), 16)


def minotaur(d):
    for side in (1, -1):
        def m(x, y):
            return (256 + side * (x - 256), y)
        curve(d, m(200, 190), m(55, 210), m(92, 72), 52, taper=True)
        leaf(d, m(182, 245), m(92, 268), 26 * side)
    d.polygon([(175, 160), (337, 160), (372, 245), (322, 400), (190, 400), (140, 245)], fill=TAN)
    for side in (1, -1):
        def m(x, y):
            return (256 + side * (x - 256), y)
        d.polygon([m(172, 235), m(238, 268), m(232, 285), m(186, 272)], fill=DARK)
        circle(d, *m(222, 370), 16, DARK)
    d.arc([184, 300, 328, 372], 190, 350, fill=DARK, width=14)
    d.arc([214, 372, 298, 452], 0, 180, fill=TAN, width=18)


def ares(d):
    d.polygon(qbez((130, 210), (150, 40), (330, 70)) + qbez((330, 70), (455, 110), (420, 300))
              + qbez((420, 300), (380, 150), (240, 140)), fill=TAN)
    for k in range(5):
        curve(d, (200 + k * 40, 128 + k * 9), (230 + k * 40, 100 + k * 14), (245 + k * 38, 92 + k * 25), 9, DARK)
    d.pieslice([128, 142, 384, 420], 180, 360, fill=TAN)
    d.polygon([(128, 278), (384, 278), (378, 370), (330, 452), (288, 440), (288, 350), (224, 350),
               (224, 440), (182, 452), (134, 370)], fill=TAN)
    for side in (1, -1):
        def m(x, y):
            return (256 + side * (x - 256), y)
        d.polygon([m(155, 290), m(236, 298), m(232, 325), m(180, 332)], fill=DARK)
    d.line([(132, 262), (380, 262)], fill=DARK, width=10)
    d.polygon([(242, 160), (270, 160), (272, 360), (256, 385), (240, 360)], fill=TAN, outline=DARK)


def kraken(d):
    d.ellipse([160, 70, 352, 300], fill=TAN)
    for side in (1, -1):
        def m(x, y):
            return (256 + side * (x - 256), y)
        curve(d, m(196, 260), m(60, 250), m(72, 355), 44, taper=True)
        curve(d, m(215, 280), m(120, 360), m(165, 440), 44, taper=True)
        curve(d, m(240, 290), m(205, 390), m(250, 450), 38, taper=True)
        d.polygon([m(180, 185), m(240, 215), m(232, 238), m(192, 228)], fill=DARK)
    for y in (100, 124):
        d.arc([200, y, 312, y + 60], 210, 330, fill=DARK, width=8)


def artemis(d):
    curve(d, (150, 90), (470, 135), (420, 420), 28)
    d.line([(150, 90), (420, 420)], fill=TAN, width=8)
    d.line([(105, 405), (370, 140)], fill=TAN, width=20)
    d.polygon([(428, 82), (322, 118), (392, 188)], fill=TAN)
    for k in (0, 30):
        leaf(d, (130 + k, 380 - k), (62 + k, 388 - k), 16)
        leaf(d, (130 + k, 380 - k), (122 + k, 450 - k), 16)
    circle(d, 150, 235, 70)
    circle(d, 182, 215, 62, DARK)


def medusa(d):
    for side in (1, -1):
        def m(x, y):
            return (256 + side * (x - 256), y)
        for a, b, c in (((215, 200), (90, 230), (110, 120)), ((230, 180), (170, 60), (245, 75)),
                        ((200, 265), (60, 280), (80, 370)), ((205, 320), (120, 420), (180, 440))):
            curve(d, m(*a), m(*b), m(*c), 30)
            x, y = m(*c)
            circle(d, x, y, 25)
            circle(d, x, y - 4, 6, DARK)
    d.polygon(qbez((180, 190), (256, 140), (332, 190)) + qbez((332, 190), (350, 370), (256, 430))
              + qbez((256, 430), (162, 370), (180, 190)), fill=TAN, outline=DARK)
    for side in (1, -1):
        def m(x, y):
            return (256 + side * (x - 256), y)
        leaf(d, m(194, 262), m(242, 272), 16 * side, DARK)
        curve(d, m(190, 232), m(215, 232), m(246, 252), 10, DARK)
    curve(d, (262, 270), (240, 320), (268, 322), 7, DARK)
    leaf(d, (222, 362), (290, 362), 17, DARK)


def werewolf(d):
    circle(d, 350, 140, 68)
    circle(d, 374, 124, 56, DARK)
    d.polygon([(118, 95), (205, 185), (307, 185), (394, 95), (385, 260), (440, 320), (372, 322), (395, 372),
               (320, 368), (256, 455), (192, 368), (117, 372), (140, 322), (72, 320), (127, 260)], fill=TAN)
    for side in (1, -1):
        def m(x, y):
            return (256 + side * (x - 256), y)
        d.polygon([m(140, 135), m(188, 190), m(146, 225)], fill=DARK)
        d.polygon([m(160, 245), m(236, 280), m(228, 300), m(180, 286)], fill=DARK)
    d.line([(214, 300), (256, 345), (298, 300)], fill=DARK, width=9)
    d.polygon([(228, 345), (284, 345), (256, 380)], fill=DARK)
    d.polygon([(214, 388), (298, 388), (256, 428)], fill=DARK)
    for x in (228, 270):
        d.polygon([(x, 388), (x + 14, 388), (x + 7, 412)], fill=TAN)


def atlas(d):
    circle(d, 256, 188, 122)
    for box in ([134, 160, 378, 216], [196, 66, 316, 310]):
        d.arc(box, 0, 360, fill=DARK, width=9)
    d.line([(134, 188), (378, 188)], fill=DARK, width=9)
    for side in (1, -1):
        def m(x, y):
            return (256 + side * (x - 256), y)
        curve(d, m(208, 405), m(80, 400), m(130, 270), 46)
        circle(d, *m(138, 260), 28)
    circle(d, 256, 360, 44)
    d.polygon([(186, 405), (326, 405), (350, 468), (162, 468)], fill=TAN)


def pegasus(d):
    for tip, root, w in (((430, 82), (130, 370), 62), ((452, 160), (140, 385), 42),
                         ((440, 232), (150, 398), 36), ((405, 298), (155, 410), 32),
                         ((345, 352), (160, 420), 27), ((278, 398), (150, 428), 22)):
        leaf(d, root, tip, w)
        curve(d, root, ((root[0] + tip[0]) / 2, (root[1] + tip[1]) / 2 - 4), tip, 6, DARK)
    curve(d, (118, 390), (110, 150), (420, 74), 26)
    circle(d, 128, 392, 40)
    circle(d, 128, 392, 18, DARK)


def anubis(d):
    d.polygon([(258, 210), (298, 60), (332, 228)], fill=TAN)
    d.polygon([(150, 66), (232, 196), (300, 215), (345, 258), (452, 318), (445, 348), (318, 345),
               (306, 420), (160, 420), (142, 270)], fill=TAN, outline=DARK)
    d.polygon([(170, 122), (212, 190), (178, 205)], fill=DARK)
    leaf(d, (248, 265), (320, 272), 20, DARK)
    curve(d, (300, 280), (325, 310), (350, 322), 10, DARK)
    for k in range(5):
        d.line([(150, 265 + k * 30), (215, 255 + k * 30)], fill=DARK, width=13)
    d.polygon([(148, 408), (320, 408), (390, 462), (84, 462)], fill=TAN, outline=DARK)
    for x in range(140, 350, 44):
        d.line([(x + 8, 422), (x, 455)], fill=DARK, width=14)


def locked(d):
    d.arc([176, 90, 336, 280], 180, 360, fill=TAN, width=40)
    d.rectangle([176, 182, 216, 250], fill=TAN)
    d.rectangle([296, 182, 336, 250], fill=TAN)
    d.rounded_rectangle([136, 238, 376, 420], 30, fill=TAN)
    circle(d, 256, 310, 32, DARK)
    d.polygon([(240, 325), (272, 325), (284, 385), (228, 385)], fill=DARK)


ICONS = [phoenix, cyclops, minotaur, ares, kraken, artemis, medusa, werewolf, atlas, pegasus, anubis, locked]


def grain(img, seed, strength=9):
    rng = random.Random(seed)
    px = img.load()
    for x in range(img.width):
        for y in range(img.height):
            r, g, b, a = px[x, y]
            if a:
                n = rng.randint(-strength, strength)
                px[x, y] = (max(0, min(255, r + n)), max(0, min(255, g + n)), max(0, min(255, b + n)), a)


def emblem(motif):
    """Bronze medallion: ring, dark disc, flat tan artwork."""
    img = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    circle(d, 256, 256, 252, TAN)
    circle(d, 256, 256, 232, DARK)
    for r in range(200, 0, -10):  # soft glow in the middle
        t = 1 - r / 200
        circle(d, 256, 250, r, tuple(int(DARK[i] + (MID[i] - DARK[i]) * t) for i in range(3)) + (255,))
    art = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    motif(ImageDraw.Draw(art))
    # darker toward the bottom, like the reference emblem
    shade = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    sd = ImageDraw.Draw(shade)
    for y in range(512):
        sd.line([(0, y), (511, y)], fill=(40, 20, 10, max(0, int((y - 180) * 0.28))))
    shade.putalpha(Image.composite(shade.getchannel("A"), Image.new("L", (512, 512), 0), art.getchannel("A")))
    art.alpha_composite(shade)
    img.alpha_composite(art)
    grain(img, 5)
    return img.resize((128, 128), Image.LANCZOS)


def hercules_emblem():
    if not EMBLEM.exists():
        return emblem(hercules_fallback)
    src = Image.open(EMBLEM).convert("RGBA")
    k = src.width / 1254
    src = src.crop(tuple(int(v * k) for v in (49, 48, 1197, 1196))).resize((512, 512), Image.LANCZOS)
    mask = Image.new("L", (512, 512), 0)
    ImageDraw.Draw(mask).ellipse([2, 2, 509, 509], fill=255)
    src.putalpha(mask)
    return src.resize((128, 128), Image.LANCZOS)


# ====================== bronze menu ======================
# Picture pixels are GUI pixels. The picture's left edge is the chest's left edge, its top is 5px above it.
import random

H = 133
BACK, HEAD, EDGE, DIM, HI = (36, 25, 15), (70, 48, 26), (166, 122, 66, 255), (112, 80, 44, 255), (214, 172, 104, 255)
LINES = [10, 27, 38, 45, 63, 70, 81, 82, 94, 99, 106, 117, 118]  # text tops; Menu.java uses the same list


def plate(width, split):
    rng = random.Random(7)
    img = Image.new("RGBA", (width, H), BACK + (255,))
    d = ImageDraw.Draw(img)

    def grime(box, base, count):
        d.rectangle(box, fill=base + (255,))
        for _ in range(count):
            x, y = rng.randint(box[0], box[2]), rng.randint(box[1], box[3])
            k = rng.choice((-7, -4, 4, 7))
            c = tuple(max(0, v + k) for v in base) if rng.random() > .05 else (52, 70, 52)
            d.rectangle([x, y, min(x + rng.randint(0, 2), box[2]), y], fill=c + (255,))

    grime([0, 0, width - 1, H - 1], BACK, width * 7)
    grime([0, 0, width - 1, 19], HEAD, width * 2)
    d.rectangle([0, 0, width - 1, H - 1], outline=EDGE)
    d.rectangle([2, 2, width - 3, H - 3], outline=DIM)
    d.line([(2, 20), (width - 3, 20)], fill=EDGE)
    for x in range(100 if split else 130, width - 30, 10):
        d.line([(x, 15), (x, 6), (x + 8, 6), (x + 8, 13), (x + 3, 13), (x + 3, 9), (x + 5, 9)], fill=DIM)
        d.line([(x, 15), (x + 10, 15)], fill=DIM)
    for x, y in ((4, 4), (width - 7, 4), (4, H - 7), (width - 7, H - 7)):
        d.rectangle([x, y, x + 2, y + 2], fill=EDGE)
        d.point((x, y), fill=HI)
    if split:
        d.line([(116, 21), (116, H - 3)], fill=DIM)
        d.rectangle([123, 23, 162, 62], fill=HEAD + (255,))
        d.line([(123, 66), (width - 9, 66)], fill=DIM)
    return img


def slide(image, step):
    """Frame `step` of the menu sliding down out of its top edge (ease-out)."""
    t = (step + 1) / FRAMES
    visible = max(8, round(H * (1 - (1 - t) ** 3)))
    out = Image.new("RGBA", image.size, (0, 0, 0, 0))
    out.paste(image.crop((0, H - visible, image.width, H)), (0, 0))
    ImageDraw.Draw(out).line([(0, visible - 1), (image.width - 1, visible - 1)], fill=EDGE, width=1)
    # keeps every frame the same width in the font, so the title never shifts
    return out


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def bitmap(file, ascent, height, chars):
    return {"type": "bitmap", "file": file, "ascent": ascent, "height": height, "chars": chars}


def build():
    for old in (PACK / "assets").rglob("*"):
        if old.is_file():
            old.unlink()
    write_json(PACK / "pack.mcmeta", {"pack": {
        "description": "SuperAbilities icons and menus",
        "pack_format": 46, "supported_formats": [46, 75], "min_format": 46, "max_format": 75,
    }})
    gui = NS / "textures" / "gui"
    gui.mkdir(parents=True, exist_ok=True)
    (NS / "textures" / "item").mkdir(parents=True, exist_ok=True)

    icons = {"hercules": hercules_emblem()}
    icons.update({m.__name__: emblem(m) for m in ICONS})
    for name, image in icons.items():
        image.save(NS / "textures" / "item" / f"{name}.png")
        write_json(NS / "models" / "item" / f"{name}.json",
                   {"parent": "minecraft:item/generated", "textures": {"layer0": f"superabilities:item/{name}"}})
        write_json(NS / "items" / f"{name}.json",
                   {"model": {"type": "minecraft:model", "model": f"superabilities:item/{name}"}})
    icons["hercules"].save(PACK / "pack.png")

    # space: F801 = -8, F803 = -1, F804 = back to the start after the wide picture, F805 = same for admin
    spaces = {"\uf801": -8, "\uf803": -1, "\uf804": -313, "\uf805": -169}
    for bit in range(10):
        spaces[chr(0xF820 + bit)] = -(1 << bit)
        spaces[chr(0xF830 + bit)] = 1 << bit
    providers = [{"type": "space", "advances": spaces}]

    menu, admin = plate(320, True), plate(176, False)
    for step in range(FRAMES):
        picture = slide(menu, step)
        for half in range(2):
            name = f"menu_{step}_{half}.png"
            picture.crop((half * 160, 0, half * 160 + 160, H)).save(gui / name)
            providers.append(bitmap(f"superabilities:gui/{name}", 18, H, [chr(0xE000 + step * 2 + half)]))
        slide(admin, step).save(gui / f"admin_{step}.png")
        providers.append(bitmap(f"superabilities:gui/admin_{step}.png", 18, H, [chr(0xE020 + step)]))

    # highlighted row (E030 + row) and the big emblem (E040 + ability, in the order below)
    mark = Image.new("RGBA", (112, 18), (86, 59, 31, 255))
    ImageDraw.Draw(mark).rectangle([0, 0, 1, 17], fill=(238, 206, 140, 255))
    mark.save(gui / "mark.png")
    for row in range(5):
        providers.append(bitmap("superabilities:gui/mark.png", 18 - (22 + row * 18), 18, [chr(0xE030 + row)]))
    for i, name in enumerate(["hercules", "phoenix", "cyclops", "minotaur", "ares", "kraken",
                              "artemis", "medusa", "werewolf", "atlas", "pegasus", "anubis"]):
        providers.append(bitmap(f"superabilities:item/{name}.png", 18 - 25, 34, [chr(0xE040 + i)]))

    # Minecraft's own letters, once per text line. Character c on line n is 0xE200 + n * 0x80 + c - 32.
    for n, top in enumerate(LINES):
        base = 0xE200 + n * 0x80
        rows = ["\0" * 16] * 16
        for r in range(2, 8):
            rows[r] = "".join("\0" if r * 16 + c in (32, 127) else chr(base + r * 16 + c - 32) for c in range(16))
        providers[0]["advances"][chr(base)] = 4
        providers.append(bitmap("minecraft:font/ascii.png", 18 - top, 8, rows))
    write_json(PACK / "assets" / "minecraft" / "font" / "default.json", {"providers": providers})

    with zipfile.ZipFile(OUT, "w") as z:
        for file in sorted(p for p in PACK.rglob("*") if p.is_file()):
            info = zipfile.ZipInfo(file.relative_to(PACK).as_posix(), (2026, 1, 1, 0, 0, 0))
            info.compress_type = zipfile.ZIP_DEFLATED
            z.writestr(info, file.read_bytes())
    sha = hashlib.sha1(OUT.read_bytes()).hexdigest()
    java = ROOT / "src/main/java/com/supercool/abilities/SuperAbilities.java"
    java.write_text(re.sub(r'PACK_SHA1 = "[0-9a-f]{40}"', f'PACK_SHA1 = "{sha}"', java.read_text()))
    print("sha1", sha)


if __name__ == "__main__":
    build()
