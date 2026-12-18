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
    h, w = len(img), len(img[0])
    raw = b"".join(b"\x00" + b"".join(bytes(px) for px in row) for row in img)

    def chunk(tag, data):
        body = tag + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)

    data = b"\x89PNG\r\n\x1a\n"
    data += chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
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



# ------------------------------------------------------------------ branches, nests, birds

WOODS = ["oak", "birch", "spruce", "jungle", "acacia", "dark_oak", "cherry"]

# id: model dims (px), behaviour and spawn data. Dims here are copied into BirdSpecies.java
# (generated from this table) - tools/check_consistency keeps them in sync.
#   body=(w,h,l) head beak=(w,h,l) tail=(w,l) wing=(len,chord) leg crest hook
BIRDS = {
    "robin": dict(body=(4, 4, 7), head=4, beak=(1, 1, 2), tail=(3, 5), wing=(5, 4), leg=3, crest=0, hook=0,
                  site="TREE", clutch=3, incubate=6000, shy=True, peck=True, hunter=False, name="Robin",
                  weight=10, count=(2, 4),
                  biomes=["forest", "flower_forest", "birch_forest", "old_growth_birch_forest", "plains",
                          "sunflower_plains", "meadow", "windswept_forest"],
                  c=dict(back=(112, 90, 68), wing=(96, 78, 62), wtip=(70, 56, 44), belly=(232, 220, 200),
                         breast=(232, 112, 44), head=(98, 82, 68), throat=(236, 130, 56), beak=(236, 190, 60),
                         beak2=(180, 140, 40), tail=(86, 70, 56), legs=(150, 116, 92), crest=(98, 82, 68))),
    "jay": dict(body=(5, 5, 9), head=5, beak=(2, 2, 2), tail=(3, 7), wing=(7, 5), leg=3, crest=3, hook=0,
                site="TREE", clutch=3, incubate=6600, shy=False, peck=False, hunter=False, name="Blue Jay",
                weight=6, count=(1, 3),
                biomes=["forest", "birch_forest", "dark_forest", "taiga", "old_growth_pine_taiga",
                        "old_growth_spruce_taiga", "cherry_grove", "windswept_forest"],
                c=dict(back=(64, 108, 204), wing=(46, 86, 190), wtip=(20, 30, 90), belly=(226, 230, 238),
                       breast=(210, 216, 228), head=(78, 120, 214), throat=(226, 230, 238), beak=(36, 36, 46),
                       beak2=(24, 24, 30), tail=(52, 96, 196), legs=(50, 50, 58), crest=(70, 112, 208))),
    "crow": dict(body=(6, 6, 11), head=5, beak=(2, 2, 4), tail=(4, 8), wing=(9, 6), leg=4, crest=0, hook=0,
                 site="TREE", clutch=3, incubate=7200, shy=False, peck=True, hunter=False, name="Crow",
                 weight=6, count=(2, 4),
                 biomes=["dark_forest", "plains", "swamp", "windswept_hills", "windswept_gravelly_hills",
                         "windswept_forest", "mangrove_swamp"],
                 c=dict(back=(34, 36, 46), wing=(28, 30, 40), wtip=(18, 18, 26), belly=(44, 46, 58),
                        breast=(40, 42, 54), head=(30, 32, 42), throat=(40, 42, 54), beak=(22, 22, 28),
                        beak2=(14, 14, 18), tail=(26, 28, 38), legs=(30, 30, 34), crest=(30, 32, 42))),
    "toucan": dict(body=(5, 6, 10), head=5, beak=(3, 4, 8), tail=(3, 7), wing=(7, 5), leg=4, crest=0, hook=0,
                   site="TREE", clutch=2, incubate=7800, shy=False, peck=False, hunter=False, name="Toucan",
                   weight=8, count=(1, 3),
                   biomes=["jungle", "sparse_jungle", "bamboo_jungle"],
                   c=dict(back=(24, 24, 32), wing=(20, 20, 28), wtip=(12, 12, 18), belly=(30, 30, 38),
                          breast=(252, 232, 120), head=(26, 26, 34), throat=(252, 248, 220), beak=(252, 170, 30),
                          beak2=(40, 30, 30), tail=(22, 22, 30), legs=(110, 140, 170), crest=(26, 26, 34))),
    "seagull": dict(body=(6, 6, 12), head=5, beak=(2, 2, 3), tail=(4, 6), wing=(13, 5), leg=5, crest=0, hook=0,
                    site="SHORE", clutch=3, incubate=7200, shy=False, peck=True, hunter=False, name="Seagull",
                    weight=14, count=(2, 5),
                    biomes=["beach", "snowy_beach", "stony_shore", "river", "frozen_river"],
                    c=dict(back=(156, 166, 178), wing=(150, 160, 172), wtip=(28, 28, 34), belly=(248, 248, 250),
                           breast=(248, 248, 250), head=(248, 248, 250), throat=(248, 248, 250), beak=(244, 204, 56),
                           beak2=(200, 160, 40), tail=(244, 244, 248), legs=(232, 152, 120), crest=(248, 248, 250))),
    "hawk": dict(body=(7, 7, 13), head=6, beak=(2, 3, 3), tail=(5, 11), wing=(16, 8), leg=6, crest=0, hook=1,
                 site="LEDGE", clutch=2, incubate=9000, shy=False, peck=False, hunter=True, name="Mountain Hawk",
                 weight=4, count=(1, 1),
                 biomes=["windswept_hills", "windswept_gravelly_hills", "windswept_forest", "grove", "meadow",
                         "snowy_slopes", "jagged_peaks", "frozen_peaks", "stony_peaks", "cherry_grove"],
                 c=dict(back=(112, 84, 58), wing=(104, 78, 54), wtip=(44, 32, 24), belly=(228, 212, 184),
                        breast=(222, 200, 166), head=(126, 98, 72), throat=(240, 230, 210), beak=(206, 186, 92),
                        beak2=(60, 56, 50), tail=(112, 84, 58), legs=(236, 204, 64), crest=(126, 98, 72))),
    "cardinal": dict(body=(4, 5, 8), head=4, beak=(2, 2, 2), tail=(3, 6), wing=(5, 4), leg=3, crest=3, hook=0,
                     site="TREE", clutch=3, incubate=6000, shy=True, peck=False, hunter=False, name="Cardinal",
                     weight=8, count=(1, 3),
                     biomes=["taiga", "snowy_taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga",
                             "snowy_plains", "grove", "snowy_slopes"],
                     c=dict(back=(196, 34, 40), wing=(160, 28, 36), wtip=(120, 22, 30), belly=(214, 52, 52),
                            breast=(214, 52, 52), head=(204, 40, 44), throat=(22, 18, 20), beak=(244, 140, 44),
                            beak2=(210, 110, 30), tail=(150, 26, 34), legs=(150, 110, 90), crest=(204, 40, 44),
                            mask=(22, 18, 20))),
    "hoopoe": dict(body=(5, 5, 9), head=4, beak=(1, 1, 5), tail=(4, 7), wing=(7, 5), leg=4, crest=4, hook=0,
                   site="GROUND", clutch=3, incubate=6600, shy=True, peck=True, hunter=False, name="Hoopoe",
                   weight=8, count=(1, 3),
                   biomes=["savanna", "savanna_plateau", "windswept_savanna", "badlands", "wooded_badlands",
                           "eroded_badlands", "desert"],
                   c=dict(back=(214, 150, 100), wing=(30, 30, 36), wtip=(30, 30, 36), belly=(236, 190, 150),
                          breast=(226, 168, 120), head=(222, 160, 108), throat=(236, 190, 150), beak=(54, 44, 40),
                          beak2=(40, 32, 30), tail=(28, 28, 34), legs=(130, 120, 120), crest=(226, 140, 70),
                          stripe=(244, 240, 230))),
}


def bird_sizes(sp):
    bw, bh, bl = sp["body"]
    hs = sp["head"]
    kw, kh, kl = sp["beak"]
    tw, tl = sp["tail"]
    wl, wc = sp["wing"]
    parts = [("body", 2 * (bl + bw), bl + bh), ("head", 4 * hs, 2 * hs), ("beak", 2 * (kl + kw), kl + kh),
             ("tail", 2 * (tl + tw), tl + 1), ("wing", 2 * (wc + wl), wc + 1), ("leg", 16, 10), ("eye", 4, 2)]
    if sp["crest"]:
        parts.append(("crest", 8, 3 + sp["crest"]))
    return parts


def bird_layout(sp):
    parts = sorted(bird_sizes(sp), key=lambda p: -p[2])
    pos, x, y, rowh = {}, 0, 0, 0
    for name, w, h in parts:
        if x + w > 64:
            y += rowh
            x, rowh = 0, 0
        pos[name] = (x, y)
        x += w
        rowh = max(rowh, h)
    assert y + rowh <= 64, "bird texture overflow"
    return pos


def bird_hit(sp):
    bw, bh, bl = sp["body"]
    height = sp["leg"] + bh + max(0, sp["head"] - 2.5)
    return round(max(0.3, bw / 16 + 0.12), 2), round(height / 16 + 0.05, 2)


def bird_tex(name, sp):
    rnd = random.Random(sum(map(ord, name)) * 31)
    img = [[(0, 0, 0, 0) for _ in range(64)] for _ in range(64)]
    c = sp["c"]
    pos = bird_layout(sp)

    def jit(col, amt=9):
        k = rnd.randint(-amt, amt)
        return (max(0, min(255, col[0] + k)), max(0, min(255, col[1] + k)), max(0, min(255, col[2] + k)))

    def mix(a, b, t):
        return tuple(int(a[i] * (1 - t) + b[i] * t) for i in range(3))

    def fill(rect, fn):
        x0, y0, w, h = rect
        for yy in range(h):
            for xx in range(w):
                px, py = x0 + xx, y0 + yy
                if 0 <= px < 64 and 0 <= py < 64:
                    col = fn(xx, yy, w, h)
                    img[py][px] = (col[0], col[1], col[2], 255)

    def faces(u, v, w, h, d):
        return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "west": (u, v + d, d, h),
                "north": (u + d, v + d, w, h), "east": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h)}

    # body
    bw, bh, bl = sp["body"]
    f = faces(*pos["body"], bw, bh, bl)
    fill(f["top"], lambda x, y, w, h: jit(c["back"]))
    fill(f["bottom"], lambda x, y, w, h: jit(c["belly"]))
    side = lambda x, y, w, h: jit(mix(c["back"], c["belly"], max(0.0, min(1.0, (y / max(1, h - 1) - 0.3) * 2.2))))
    fill(f["west"], side)
    fill(f["east"], side)
    fill(f["north"], lambda x, y, w, h: jit(mix(c["back"], c["breast"], max(0.0, min(1.0, y / max(1, h - 1) * 2.0)))))
    fill(f["south"], lambda x, y, w, h: jit(c["tail"]))
    # head
    hs = sp["head"]
    f = faces(*pos["head"], hs, hs, hs)
    mask = c.get("mask")
    fill(f["top"], lambda x, y, w, h: jit(c["head"]))
    fill(f["bottom"], lambda x, y, w, h: jit(mask or c["throat"]))
    for k in ("west", "east"):
        fill(f[k], lambda x, y, w, h: jit(mix(c["head"], c["throat"], max(0.0, (y / max(1, h - 1) - 0.55) * 2.0))))
    fill(f["north"], lambda x, y, w, h: jit(mask or mix(c["head"], c["throat"], max(0.0, (y / max(1, h - 1) - 0.5) * 2.0))))
    fill(f["south"], lambda x, y, w, h: jit(c["head"]))
    # beak
    kw, kh, kl = sp["beak"]
    f = faces(*pos["beak"], kw, kh, kl)
    fill(f["top"], lambda x, y, w, h: jit(c["beak"], 5))
    fill(f["bottom"], lambda x, y, w, h: jit(c["beak2"], 5))
    for k in ("west", "east", "north", "south"):
        fill(f[k], lambda x, y, w, h: jit(mix(c["beak"], c["beak2"], 0.35), 5))
    # tail (bands for hawk / hoopoe)
    tw, tl = sp["tail"]
    f = faces(*pos["tail"], tw, 1, tl)
    banded = name in ("hawk", "hoopoe")
    def tail_top(x, y, w, h):
        if banded and (y // 2) % 2 == 1:
            return jit(c.get("stripe", mix(c["tail"], (30, 24, 20), 0.6)))
        return jit(c["tail"])
    fill(f["top"], tail_top)
    fill(f["bottom"], lambda x, y, w, h: jit(mix(c["tail"], c["belly"], 0.4)))
    for k in ("west", "east", "north", "south"):
        fill(f[k], lambda x, y, w, h: jit(c["tail"]))
    # wing (dark tip on the outer quarter)
    wl, wc = sp["wing"]
    f = faces(*pos["wing"], wl, 1, wc)
    def wing_col(under):
        def fn(x, y, w, h):
            base = mix(c["wing"], c["belly"], 0.55) if under else c["wing"]
            if name == "hoopoe" and not under and (x // 2) % 2 == 0:
                base = c.get("stripe", base)
            if x >= w * 0.72:
                base = c["wtip"]
            return jit(base)
        return fn
    fill(f["top"], wing_col(False))
    fill(f["bottom"], wing_col(True))
    fill(f["north"], wing_col(False))
    fill(f["south"], wing_col(False))
    fill(f["west"], lambda x, y, w, h: jit(c["wing"]))
    fill(f["east"], lambda x, y, w, h: jit(c["wing"]))
    # legs, eyes, crest
    x0, y0 = pos["leg"]
    fill((x0, y0, 16, 10), lambda x, y, w, h: jit(c["legs"], 6))
    x0, y0 = pos["eye"]
    fill((x0, y0, 4, 2), lambda x, y, w, h: (16, 16, 22))
    if sp["crest"]:
        x0, y0 = pos["crest"]
        fill((x0, y0, 8, 3 + sp["crest"]), lambda x, y, w, h: jit(mix(c["crest"], (30, 24, 24), 0.35 if name == "hoopoe" and y % 3 == 2 else 0.0)))
    return img


def egg_tex():
    rnd = random.Random(77)
    img = blank()
    for y in range(16):
        for x in range(16):
            k = rnd.randint(-8, 8)
            put(img, x, y, (232 + k, 228 + k, 208 + k))
    for _ in range(26):
        put(img, rnd.randrange(16), rnd.randrange(16), rnd.choice([(150, 120, 90), (120, 150, 170), (176, 160, 120)]))
    return img


def nest_tex():
    rnd = random.Random(5)
    img = blank()
    for y in range(16):
        for x in range(16):
            base = rnd.choice([(96, 70, 40), (120, 88, 50), (80, 58, 34), (140, 106, 62)])
            if (x + 2 * y) % 5 == 0:
                base = (60, 44, 26)
            put(img, x, y, base)
    for _ in range(18):
        x, y = rnd.randrange(16), rnd.randrange(16)
        line(img, x, y, x + rnd.choice([-4, 4, 3, -3]), y + rnd.choice([-1, 1, 2]), rnd.choice([(150, 116, 66), (110, 80, 44)]))
    for _ in range(14):
        put(img, rnd.randrange(16), rnd.randrange(16), rnd.choice([(96, 130, 60), (180, 170, 120)]))
    return img


def box_el(frm, to, tex):
    return {"from": frm, "to": to, "faces": {f: {"texture": "#" + tex} for f in ("north", "south", "east", "west", "up", "down")}}


def nest_model(eggs):
    els = [box_el([3, 0, 3], [13, 2, 13], "nest"),
           box_el([2, 1, 2], [14, 4, 3], "nest"), box_el([2, 1, 13], [14, 4, 14], "nest"),
           box_el([2, 1, 3], [3, 4, 13], "nest"), box_el([13, 1, 3], [14, 4, 13], "nest")]
    spots = [([7, 2, 7], [10, 5, 10]), ([4, 2, 6], [7, 5, 9]), ([8, 2, 4], [11, 5, 7])]
    for i in range(eggs):
        els.append(box_el(spots[i][0], spots[i][1], "egg"))
    return {"textures": {"nest": MODID + ":block/twig_nest", "egg": MODID + ":block/bird_egg",
                         "particle": MODID + ":block/twig_nest"}, "elements": els}


def gen_bird_assets(out, a, lang):
    for name, sp in BIRDS.items():
        os.makedirs(os.path.join(a, "textures", "entity"), exist_ok=True)
        write_png(os.path.join(a, "textures", "entity", name + ".png"), bird_tex(name, sp))
        dump(os.path.join(a, "models", "item", name + "_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})
        lang["entity." + MODID + "." + name] = sp["name"]
        lang["item." + MODID + "." + name + "_spawn_egg"] = sp["name"] + " Spawn Egg"
        dump(os.path.join(out, "data", MODID, "forge", "biome_modifier", "spawn_" + name + ".json"), {
            "type": "forge:add_spawns",
            "biomes": ["minecraft:" + b for b in sp["biomes"]],
            "spawners": {"type": MODID + ":" + name, "weight": sp["weight"],
                         "minCount": sp["count"][0], "maxCount": sp["count"][1]},
        })


def gen_nest_assets(a, lang):
    os.makedirs(os.path.join(a, "textures", "block"), exist_ok=True)
    write_png(os.path.join(a, "textures", "block", "twig_nest.png"), nest_tex())
    write_png(os.path.join(a, "textures", "block", "bird_egg.png"), egg_tex())
    for n in range(4):
        dump(os.path.join(a, "models", "block", "twig_nest_%d.json" % n), nest_model(n))
    dump(os.path.join(a, "blockstates", "twig_nest.json"), {"variants": {
        "eggs=%d" % n: {"model": MODID + ":block/twig_nest_%d" % n} for n in range(4)}})
    dump(os.path.join(a, "models", "item", "twig_nest.json"), {"parent": MODID + ":block/twig_nest_2"})
    lang["block." + MODID + ".twig_nest"] = "Twig Nest"


def gen_branch_assets(out, a, lang):
    for w in WOODS:
        n = "branch_" + w
        tex = {"bark": "minecraft:block/%s_log" % w, "end": "minecraft:block/%s_log_top" % w,
               "particle": "minecraft:block/%s_log" % w}

        def el(frm, to, ends):
            faces = {}
            for f in ("north", "south", "east", "west", "up", "down"):
                faces[f] = {"texture": "#end" if f in ends else "#bark"}
            return {"from": frm, "to": to, "faces": faces}

        dump(os.path.join(a, "models", "block", n + "_node.json"),
             {"textures": tex, "elements": [el([5, 5, 5], [11, 11, 11], [])]})
        dump(os.path.join(a, "models", "block", n + "_arm.json"),
             {"textures": tex, "elements": [el([5, 5, 0], [11, 11, 5], ["north"])]})
        dump(os.path.join(a, "models", "block", n + "_inv.json"),
             {"parent": "minecraft:block/block", "textures": tex,
              "elements": [el([5, 5, 0], [11, 11, 16], ["north", "south"])]})
        arm = MODID + ":block/" + n + "_arm"
        dump(os.path.join(a, "blockstates", n + ".json"), {"multipart": [
            {"apply": {"model": MODID + ":block/" + n + "_node"}},
            {"when": {"north": "true"}, "apply": {"model": arm}},
            {"when": {"east": "true"}, "apply": {"model": arm, "y": 90}},
            {"when": {"south": "true"}, "apply": {"model": arm, "y": 180}},
            {"when": {"west": "true"}, "apply": {"model": arm, "y": 270}},
            {"when": {"up": "true"}, "apply": {"model": arm, "x": 270}},
            {"when": {"down": "true"}, "apply": {"model": arm, "x": 90}},
        ]})
        dump(os.path.join(a, "models", "item", n + ".json"), {"parent": MODID + ":block/" + n + "_inv"})
        lang["block." + MODID + "." + n] = w.replace("_", " ").title() + " Branch"

    # branches count as logs (so leaves stay alive) and are chopped with an axe
    values = [MODID + ":branch_" + w for w in WOODS]
    dump(os.path.join(out, "data", "minecraft", "tags", "blocks", "logs.json"), {"replace": False, "values": values})
    dump(os.path.join(out, "data", "minecraft", "tags", "blocks", "mineable", "axe.json"),
         {"replace": False, "values": values + [MODID + ":twig_nest"]})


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

    gen_bird_assets(out, a, lang)
    gen_nest_assets(a, lang)
    gen_branch_assets(out, a, lang)
    dump(os.path.join(a, "lang", "en_us.json"), lang)
    print("generated %d blocks into %s" % (len(LITTER) + len(PLANTS), out))


if __name__ == "__main__":
    main()
