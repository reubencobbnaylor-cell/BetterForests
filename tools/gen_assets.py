#!/usr/bin/env python3
"""Generates Wildwood's textures, models, blockstates and lang file (standard library only).

Usage: gen_assets.py <output-resources-dir>
The block names below MUST match ModBlocks.java.
"""
import json
import os
import random
import struct
import sys
import zlib

MODID = "wildwood"

LITTER = {
    "litter_oak": "Leaf Litter (Oak)",
    "litter_birch": "Leaf Litter (Birch)",
    "litter_spruce": "Needle Litter (Spruce)",
    "litter_dark_oak": "Leaf Litter (Dark Oak)",
    "litter_jungle": "Leaf Litter (Jungle)",
    "litter_acacia": "Leaf Litter (Acacia)",
    "litter_cherry": "Fallen Cherry Petals",
    "litter_autumn": "Autumn Leaf Litter",
    "twigs": "Twigs",
    "pinecones": "Pine Cones",
}
PLANTS = {
    "clover": "Clover",
    "bluebell": "Bluebell",
    "foxglove": "Foxglove",
    "buttercup": "Buttercup",
    "heather": "Heather",
    "wild_garlic": "Wild Garlic",
    "bracken": "Bracken",
    "forest_fern": "Forest Fern",
    "meadow_tuft": "Meadow Tuft",
    "dry_tuft": "Dry Tuft",
    "toadstool": "Toadstool",
    "violet": "Violet",
    "lavender": "Lavender",
    "marsh_marigold": "Marsh Marigold",
    "reed_grass": "Reed Grass",
    "moss_sprout": "Moss Sprout",
}

# ------------------------------------------------------------------ tiny image toolkit

def blank():
    return [[(0, 0, 0, 0) for _ in range(16)] for _ in range(16)]


def put(img, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16:
        img[y][x] = (c[0], c[1], c[2], 255)


def shade(c, f):
    return (max(0, min(255, int(c[0] * f))), max(0, min(255, int(c[1] * f))), max(0, min(255, int(c[2] * f))))


def write_png(path, img):
    raw = b"".join(b"\x00" + b"".join(bytes(px) for px in row) for row in img)

    def chunk(tag, data):
        body = tag + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)

    data = b"\x89PNG\r\n\x1a\n"
    data += chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0))
    data += chunk(b"IDAT", zlib.compress(raw, 9))
    data += chunk(b"IEND", b"")
    with open(path, "wb") as f:
        f.write(data)


def line(img, x0, y0, x1, y1, c):
    n = max(abs(x1 - x0), abs(y1 - y0), 1)
    for i in range(n + 1):
        put(img, round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n), c)


# ------------------------------------------------------------------ litter

LEAF_SHAPES = [
    [(0, 0), (1, 0), (2, 0), (1, 1)],
    [(0, 0), (0, 1), (1, 1), (1, 2)],
    [(0, 1), (1, 0), (1, 1), (2, 0)],
    [(0, 0), (1, 0), (0, 1), (1, 1)],
    [(0, 0), (1, 1), (2, 1), (1, 0)],
    [(0, 0), (1, 0)],
]

PALETTES = {
    "litter_oak": [(122, 96, 40), (96, 74, 30), (148, 120, 52), (110, 104, 38)],
    "litter_birch": [(214, 184, 60), (190, 160, 48), (232, 206, 90), (170, 140, 40)],
    "litter_spruce": [(88, 66, 34), (110, 82, 44), (66, 70, 36), (126, 96, 52)],
    "litter_dark_oak": [(70, 48, 26), (88, 62, 32), (54, 42, 24), (104, 72, 36)],
    "litter_jungle": [(80, 116, 36), (62, 94, 30), (102, 132, 48), (92, 74, 34)],
    "litter_acacia": [(158, 130, 70), (184, 152, 84), (138, 108, 56), (120, 98, 48)],
    "litter_cherry": [(238, 170, 190), (250, 196, 212), (220, 140, 166), (246, 222, 230)],
    "litter_autumn": [(176, 64, 28), (204, 98, 34), (222, 142, 40), (150, 48, 26)],
}


def litter_tex(name, seed):
    rnd = random.Random(seed)
    img = blank()
    pal = PALETTES[name]
    count = 34 if name != "litter_spruce" else 22
    for _ in range(count):
        x, y = rnd.randrange(-1, 16), rnd.randrange(-1, 16)
        c = rnd.choice(pal)
        pts = rnd.choice(LEAF_SHAPES)
        if name == "litter_spruce":
            pts = rnd.choice([[(0, 0), (0, 1), (0, 2)], [(0, 0), (1, 1), (2, 2)], [(0, 0), (1, 0), (2, 0)], [(0, 2), (1, 1), (2, 0)]])
        if name == "litter_cherry":
            pts = rnd.choice([[(0, 0), (1, 0)], [(0, 0), (0, 1)], [(0, 0), (1, 0), (0, 1)], [(0, 0)]])
        for i, (dx, dy) in enumerate(pts):
            put(img, x + dx, y + dy, shade(c, 0.78 if i == 0 else 1.0))
    return img


def twigs_tex(seed):
    rnd = random.Random(seed)
    img = blank()
    for _ in range(6):
        x, y = rnd.randrange(1, 15), rnd.randrange(1, 15)
        ang = rnd.choice([(1, 0), (0, 1), (1, 1), (1, -1)])
        ln = rnd.randrange(4, 8)
        col = rnd.choice([(92, 66, 38), (110, 80, 46), (74, 54, 32)])
        for i in range(ln):
            put(img, x + ang[0] * i, y + ang[1] * i, shade(col, 1.0 if i < ln - 1 else 0.7))
        if rnd.random() < 0.6:
            mid = ln // 2
            put(img, x + ang[0] * mid + ang[1], y + ang[1] * mid - ang[0], col)
    return img


def pinecones_tex(seed):
    rnd = random.Random(seed)
    img = blank()
    for _ in range(9):
        x, y = rnd.randrange(0, 16), rnd.randrange(0, 16)
        c = (96, 76, 40)
        put(img, x, y, c)
        put(img, x + 1, y, shade(c, 0.8))
        put(img, x, y + 1, shade(c, 1.2))
    for _ in range(4):
        x, y = rnd.randrange(1, 14), rnd.randrange(1, 13)
        base = (104, 72, 38)
        for dy in range(4):
            w = 2 if dy in (1, 2) else 1
            for dx in range(w + 1):
                put(img, x + dx - (1 if w == 2 else 0) + 1, y + dy, shade(base, 1.0 - 0.18 * ((dx + dy) % 2)))
        put(img, x + 1, y + 4, (80, 58, 30))
    return img


# ------------------------------------------------------------------ plants

def blade(img, x, h, top_x, c_lo, c_hi, y_base=15):
    for i in range(h):
        t = i / max(1, h - 1)
        px = round(x + (top_x - x) * t * t)
        c = tuple(int(c_lo[k] * (1 - t) + c_hi[k] * t) for k in range(3))
        put(img, px, y_base - i, c)


def flower(img, x, y, c, center=None, r=1):
    for dx in range(-r, r + 1):
        for dy in range(-r, r + 1):
            if abs(dx) + abs(dy) <= r + (1 if r == 1 else 0):
                put(img, x + dx, y + dy, c if (dx or dy) else (center or shade(c, 0.8)))
    if center:
        put(img, x, y, center)


def base_leaves(img, rnd, n, lo=(34, 96, 34), hi=(70, 150, 56), hmax=4):
    for _ in range(n):
        x = rnd.randrange(2, 14)
        blade(img, x, rnd.randrange(2, hmax + 1), x + rnd.choice([-2, -1, 1, 2]), lo, hi)


def plant_tex(name, seed):
    rnd = random.Random(seed)
    img = blank()
    G1, G2 = (38, 100, 36), (84, 160, 60)
    if name == "clover":
        for _ in range(9):
            x, y = rnd.randrange(2, 14), rnd.randrange(9, 15)
            c = rnd.choice([(52, 132, 48), (70, 154, 56), (40, 112, 42)])
            for dx, dy in [(0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)]:
                put(img, x + dx, y + dy, c if (dx or dy) else shade(c, 0.8))
        for _ in range(3):
            x, y = rnd.randrange(3, 13), rnd.randrange(5, 9)
            line(img, x, y + 1, x, 13, (60, 130, 50))
            flower(img, x, y, (244, 244, 240), (250, 216, 220))
    elif name == "bluebell":
        base_leaves(img, rnd, 8, hmax=5)
        for sx in (5, 8, 11):
            top = rnd.randrange(3, 6)
            h = 15 - top
            blade(img, sx, h, sx + rnd.choice([-3, -2, 2, 3]), G1, G2)
            tx = round(sx + (rnd.choice([-3, -2, 2, 3])) * 0)
            for k in range(4):
                c = rnd.choice([(80, 100, 220), (110, 130, 236), (64, 82, 196)])
                put(img, sx + (1 if k % 2 else -1), top + 1 + k, c)
                put(img, sx + (2 if k % 2 else -2), top + 2 + k, shade(c, 0.85))
    elif name == "foxglove":
        base_leaves(img, rnd, 7, lo=(40, 90, 40), hi=(80, 140, 60), hmax=4)
        for sx in (6, 10):
            top = rnd.randrange(0, 3)
            blade(img, sx, 15 - top, sx, G1, G2)
            for k in range(7):
                y = top + 1 + k
                c = rnd.choice([(206, 84, 176), (232, 124, 206), (176, 60, 150)])
                put(img, sx - 1, y, c)
                put(img, sx + 1, y, shade(c, 0.9))
                if k % 2 == 0:
                    put(img, sx, y, shade(c, 1.1))
    elif name == "buttercup":
        base_leaves(img, rnd, 9, hmax=4)
        for sx, top in ((4, 6), (8, 4), (12, 7), (6, 8)):
            line(img, sx, top + 1, sx, 14, (60, 130, 46))
            flower(img, sx, top, (250, 220, 40), (240, 150, 20))
    elif name == "heather":
        for sx in (3, 6, 9, 12):
            top = rnd.randrange(6, 10)
            blade(img, sx, 15 - top + 5, sx + rnd.choice([-2, 2]), (52, 70, 40), (70, 96, 52))
            for k in range(8):
                put(img, sx + rnd.randrange(-2, 3), top + rnd.randrange(0, 6), rnd.choice([(150, 70, 150), (184, 104, 184), (124, 54, 128)]))
    elif name == "wild_garlic":
        for sx in (3, 7, 11):
            for k in range(5):
                put(img, sx + k % 2, 15 - k, (60, 150, 60))
                put(img, sx + 1 + k % 2, 15 - k, (90, 180, 80))
                put(img, sx - 1 - (k > 2), 14 - k, (50, 124, 50))
        for sx, top in ((5, 2), (9, 4), (12, 3)):
            line(img, sx, top + 1, sx, 9, (80, 150, 64))
            flower(img, sx, top, (248, 248, 244), (232, 226, 120))
    elif name in ("bracken", "forest_fern"):
        c1, c2 = ((56, 112, 38), (96, 156, 56)) if name == "bracken" else ((40, 100, 44), (74, 140, 66))
        fronds = [(8, 15, 5, 1), (8, 15, 12, 3), (8, 15, 8, 0)] if name == "bracken" else [(5, 15, 3, 5), (11, 15, 13, 5)]
        for (x0, y0, x1, y1) in fronds:
            n = max(abs(x1 - x0), abs(y1 - y0)) * 2
            for i in range(n + 1):
                t = i / n
                x = round(x0 + (x1 - x0) * t)
                y = round(y0 + (y1 - y0) * t)
                put(img, x, y, shade(c1, 0.8))
                if i % 2 == 0 and 0.15 < t < 0.95:
                    ln = max(1, round(3 * (1 - t) + 1))
                    for s in range(1, ln + 1):
                        put(img, x - s, y - (s // 2), c1 if s < ln else c2)
                        put(img, x + s, y - (s // 2), c1 if s < ln else c2)
    elif name == "meadow_tuft":
        for k in range(10):
            x = 1 + k * 1.4
            blade(img, round(x), rnd.randrange(8, 14), round(x) + rnd.choice([-3, -2, 0, 2, 3]), (50, 118, 40), (130, 190, 80))
    elif name == "dry_tuft":
        for k in range(9):
            x = 2 + k * 1.5
            blade(img, round(x), rnd.randrange(6, 12), round(x) + rnd.choice([-3, -1, 1, 3]), (150, 126, 64), (212, 190, 110))
    elif name == "toadstool":
        for cx, cy, w in ((5, 10, 2), (11, 8, 3), (8, 12, 1)):
            for y in range(cy + 1, 15):
                put(img, cx, y, (232, 224, 200))
                put(img, cx + 1, y, (208, 198, 172))
            for dx in range(-w, w + 2):
                put(img, cx + dx, cy, (196, 40, 40))
            for dx in range(-w + 1, w + 1):
                put(img, cx + dx, cy - 1, (214, 54, 50))
            put(img, cx, cy - 1, (248, 244, 236))
            put(img, cx - 1, cy, (248, 244, 236))
    elif name == "violet":
        for x, y in ((3, 13), (8, 14), (12, 12), (6, 11)):
            for dx, dy in [(0, 0), (1, 0), (-1, 0), (0, -1), (1, -1), (-1, 1)]:
                put(img, x + dx, y + dy, rnd.choice([(40, 110, 46), (58, 134, 58)]))
        for sx, top in ((4, 7), (9, 6), (12, 8)):
            line(img, sx, top + 1, sx, 12, (66, 134, 56))
            flower(img, sx, top, (136, 74, 196), (250, 220, 70), r=1)
    elif name == "lavender":
        for sx, top in ((4, 1), (8, 0), (12, 2)):
            blade(img, sx, 15 - top, sx, (80, 110, 70), (110, 140, 90))
            for k in range(6):
                put(img, sx - 1 + (k % 2) * 2, top + k, rnd.choice([(150, 120, 214), (120, 90, 190), (176, 146, 230)]))
                put(img, sx, top + k, (130, 100, 200))
        base_leaves(img, rnd, 6, lo=(80, 110, 76), hi=(120, 150, 100), hmax=4)
    elif name == "marsh_marigold":
        for x, y in ((4, 13), (9, 14), (12, 12), (7, 12)):
            for dx, dy in [(-1, 0), (0, 0), (1, 0), (0, -1), (0, 1)]:
                put(img, x + dx, y + dy, rnd.choice([(30, 90, 40), (44, 112, 50)]))
        for sx, top in ((4, 6), (9, 4), (12, 7)):
            line(img, sx, top + 1, sx, 12, (50, 120, 46))
            flower(img, sx, top, (255, 214, 30), (240, 150, 20), r=1)
    elif name == "reed_grass":
        for k in range(9):
            x = 2 + k * 1.6
            h = rnd.randrange(11, 16)
            blade(img, round(x), h, round(x) + rnd.choice([-1, 0, 1]), (84, 112, 48), (150, 160, 80))
            if k in (2, 5, 7):
                tx = round(x) + 0
                for dy in range(3):
                    put(img, tx, 15 - h - 1 + dy + 1, (110, 76, 40))
                    put(img, tx + 1, 15 - h + dy + 1, (84, 56, 30))
    elif name == "moss_sprout":
        for _ in range(7):
            x, y = rnd.randrange(1, 14), rnd.randrange(10, 15)
            c = rnd.choice([(30, 140, 56), (60, 176, 70), (84, 196, 82)])
            for dx, dy in [(0, 0), (1, 0), (0, -1), (1, -1), (-1, 0)]:
                put(img, x + dx, y + dy, shade(c, 1.0 - 0.1 * abs(dx)))
            put(img, x, y - 2, (100, 210, 96))
    return img


# ------------------------------------------------------------------ json

def dump(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(obj, f, indent=2)


def main():
    out = sys.argv[1]
    a = os.path.join(out, "assets", MODID)
    lang = {"itemGroup." + MODID: "Wildwood"}

    for i, (name, title) in enumerate(LITTER.items()):
        if name == "twigs":
            img = twigs_tex(11)
        elif name == "pinecones":
            img = pinecones_tex(12)
        else:
            img = litter_tex(name, 100 + i)
        os.makedirs(os.path.join(a, "textures", "block"), exist_ok=True)
        write_png(os.path.join(a, "textures", "block", name + ".png"), img)
        dump(os.path.join(a, "models", "block", name + ".json"), {
            "parent": "minecraft:block/carpet",
            "render_type": "minecraft:cutout",
            "textures": {"wool": MODID + ":block/" + name},
        })
        dump(os.path.join(a, "blockstates", name + ".json"), {"variants": {"": [
            {"model": MODID + ":block/" + name},
            {"model": MODID + ":block/" + name, "y": 90},
            {"model": MODID + ":block/" + name, "y": 180},
            {"model": MODID + ":block/" + name, "y": 270},
        ]}})
        lang["block." + MODID + "." + name] = title

    for i, (name, title) in enumerate(PLANTS.items()):
        write_png(os.path.join(a, "textures", "block", name + ".png"), plant_tex(name, 500 + i))
        dump(os.path.join(a, "models", "block", name + ".json"), {
            "parent": "minecraft:block/cross",
            "render_type": "minecraft:cutout",
            "textures": {"cross": MODID + ":block/" + name},
        })
        dump(os.path.join(a, "blockstates", name + ".json"), {"variants": {"": {"model": MODID + ":block/" + name}}})
        lang["block." + MODID + "." + name] = title

    for name in list(LITTER) + list(PLANTS):
        dump(os.path.join(a, "models", "item", name + ".json"), {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": MODID + ":block/" + name},
        })

    dump(os.path.join(a, "lang", "en_us.json"), lang)
    print("generated %d blocks into %s" % (len(LITTER) + len(PLANTS), out))


if __name__ == "__main__":
    main()
