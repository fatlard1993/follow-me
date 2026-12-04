#!/usr/bin/env python3
"""Generate Follow Me's mod menu icon: a player walking ahead across the grass,
and behind them, the follower riding a horse along their trail, hands off.

Side view, both facing the way they go. The leader is Steve mid-stride, cut
from the default skin's right-side faces, the far arm and leg drawn behind and
swung the other way. The follower is Alex, sat the way the game sits a rider:
legs out forward along the horse's back, arms reaching forward. The horse is
vanilla's brown horse cut from its own UVs: the body's flank, four legs, the
neck, head and muzzle tilted down at the model's thirty degrees, the mane and
the tail. One texel scale for all of it, on a 64 pixel grid drawn at x2, over
a clean sky and a strip of grass.

Pure stdlib PNG reader and writer (zlib + struct) so it runs without Pillow,
the same script generated art approach as the rest of the suite. Deterministic:
re-running produces identical bytes. Source pixels are read straight out of the
vanilla Minecraft jar and scaled nearest neighbour, never smoothed.

Usage: python3 generate_icon.py [path/to/minecraft.jar]
"""

import glob
import math
import os
import struct
import sys
import zipfile
import zlib

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "src/main/resources/assets/follow-me/icon.png")

CLEAR = (0, 0, 0, 0)
_JAR = None


def minecraft_version():
    """The version this mod targets, so the icon is cut from the same jar the
    mod is built against rather than whatever happens to be cached."""
    path = os.path.join(HERE, "gradle.properties")
    if not os.path.exists(path):
        return None
    for line in open(path):
        key, sep, value = line.partition("=")
        if sep and key.strip() == "minecraft_version":
            return value.strip()
    return None


def find_jar():
    """Loom caches the remapped Minecraft jars after a build; that is where the
    vanilla art comes from. Override with an argument or $MINECRAFT_JAR."""
    global _JAR
    if _JAR:
        return _JAR
    if len(sys.argv) > 1:
        _JAR = sys.argv[1]
        return _JAR
    if os.environ.get("MINECRAFT_JAR"):
        _JAR = os.environ["MINECRAFT_JAR"]
        return _JAR
    cache = os.path.expanduser("~/.gradle/caches/fabric-loom")
    names = ("minecraft-merged.jar", "minecraft-client.jar")
    found = []
    version = minecraft_version()
    if version:
        for name in names:
            found += glob.glob(os.path.join(cache, version, name))
    if not found:
        for name in names:
            found += glob.glob(os.path.join(cache, "*", name))
    if not found:
        sys.exit("no cached Minecraft jar found: build the mod once, "
                 "or pass a jar path as the first argument")
    _JAR = max(found, key=os.path.getmtime)
    return _JAR


def vanilla(name):
    """Read assets/minecraft/textures/<name> out of the vanilla jar."""
    with zipfile.ZipFile(find_jar()) as jar:
        return decode_png(jar.read("assets/minecraft/textures/" + name))


def decode_png(data):
    """Minimal PNG reader: no interlacing, every colour type and bit depth
    vanilla actually ships. Returns rows of RGBA tuples."""
    pos = 8
    idat = b""
    width = height = depth = ctype = None
    palette = trns = None
    while pos < len(data):
        (length,) = struct.unpack(">I", data[pos:pos + 4])
        tag = data[pos + 4:pos + 8]
        body = data[pos + 8:pos + 8 + length]
        pos += 12 + length
        if tag == b"IHDR":
            width, height, depth, ctype, _, _, interlace = struct.unpack(">IIBBBBB", body)
            assert interlace == 0, "interlaced PNG not supported"
        elif tag == b"PLTE":
            palette = body
        elif tag == b"tRNS":
            trns = body
        elif tag == b"IDAT":
            idat += body
        elif tag == b"IEND":
            break

    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[ctype]
    stride = (width * channels * depth + 7) // 8
    step = max(1, (channels * depth) // 8)
    raw = zlib.decompress(idat)
    out = bytearray(stride * height)
    prev = bytearray(stride)
    p = 0
    for y in range(height):
        filt = raw[p]
        p += 1
        line = bytearray(raw[p:p + stride])
        p += stride
        if filt == 1:
            for i in range(step, stride):
                line[i] = (line[i] + line[i - step]) & 0xFF
        elif filt == 2:
            for i in range(stride):
                line[i] = (line[i] + prev[i]) & 0xFF
        elif filt == 3:
            for i in range(stride):
                a = line[i - step] if i >= step else 0
                line[i] = (line[i] + ((a + prev[i]) >> 1)) & 0xFF
        elif filt == 4:
            for i in range(stride):
                a = line[i - step] if i >= step else 0
                b = prev[i]
                c = prev[i - step] if i >= step else 0
                pa, pb, pc = abs(b - c), abs(a - c), abs(a + b - 2 * c)
                pr = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                line[i] = (line[i] + pr) & 0xFF
        out[y * stride:(y + 1) * stride] = line
        prev = line

    pixels = []
    if depth < 8:
        per = 8 // depth
        mask = (1 << depth) - 1
        for y in range(height):
            base = y * stride
            row = []
            for x in range(width):
                i = x * channels
                value = (out[base + i // per] >> (8 - depth * (i % per + 1))) & mask
                if ctype == 3:
                    r, g, b = palette[value * 3:value * 3 + 3]
                    a = trns[value] if trns and value < len(trns) else 255
                    row.append((r, g, b, a))
                else:
                    v = value * 255 // mask
                    row.append((v, v, v, 255))
            pixels.append(row)
        return pixels

    for y in range(height):
        base = y * stride
        row = []
        for x in range(width):
            i = base + x * channels
            if ctype == 6:
                row.append(tuple(out[i:i + 4]))
            elif ctype == 2:
                row.append((out[i], out[i + 1], out[i + 2], 255))
            elif ctype == 4:
                row.append((out[i], out[i], out[i], out[i + 1]))
            elif ctype == 0:
                row.append((out[i], out[i], out[i], 255))
            else:
                r, g, b = palette[out[i] * 3:out[i] * 3 + 3]
                a = trns[out[i]] if trns and out[i] < len(trns) else 255
                row.append((r, g, b, a))
        pixels.append(row)
    return pixels


def write_png(path, pixels):
    """pixels: rows of RGBA tuples."""
    height = len(pixels)
    width = len(pixels[0])
    raw = b"".join(b"\x00" + b"".join(bytes(px) for px in row) for row in pixels)

    def chunk(tag, body):
        c = tag + body
        return struct.pack(">I", len(body)) + c + struct.pack(">I", zlib.crc32(c))

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr)
           + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(png)
    print("wrote %s (%dx%d)" % (path, width, height))


def scale(pixels, n):
    """Nearest neighbour only: these are pixel textures, never smooth them."""
    return [[px for px in row for _ in range(n)] for row in pixels for _ in range(n)]


def paste(canvas, sprite, left, top):
    """Lay a sprite on the canvas, its transparent pixels left out."""
    for y, row in enumerate(sprite):
        for x, px in enumerate(row):
            if px[3] > 0 and 0 <= top + y < len(canvas) and 0 <= left + x < len(canvas[0]):
                canvas[top + y][left + x] = px


def crop(pixels, left, top, width, height):
    return [row[left:left + width] for row in pixels[top:top + height]]


def solid(width, height, colour):
    return [[colour] * width for _ in range(height)]


def outline(canvas, colour):
    """A one pixel rim round everything opaque, so a shape holds its edge when
    the mod menu draws the icon at 32px."""
    h, w = len(canvas), len(canvas[0])
    out = [row[:] for row in canvas]
    for y in range(h):
        for x in range(w):
            if canvas[y][x][3]:
                continue
            if any(0 <= y + dy < h and 0 <= x + dx < w and canvas[y + dy][x + dx][3]
                   for dy, dx in ((-1, 0), (1, 0), (0, -1), (0, 1))):
                out[y][x] = colour
    return out




def rotate_onto(canvas, sprite, deg, pivot, at):
    """Draw a sprite turned `deg` degrees clockwise about its own `pivot`
    (x, y), with that pivot landing on canvas point `at`. Nearest neighbour,
    each canvas pixel looked up back in the sprite, so no texel is smeared."""
    a = math.radians(deg)
    ca, sa = math.cos(a), math.sin(a)
    h, w = len(sprite), len(sprite[0])
    reach = int(math.hypot(w, h)) + 2
    px, py = pivot
    ax, ay = at
    for y in range(ay - reach, ay + reach):
        for x in range(ax - reach, ax + reach):
            if not (0 <= y < len(canvas) and 0 <= x < len(canvas[0])):
                continue
            dx, dy = x + 0.5 - ax, y + 0.5 - ay
            sx = dx * ca + dy * sa + px
            sy = -dx * sa + dy * ca + py
            ix, iy = math.floor(sx), math.floor(sy)
            if 0 <= ix < w and 0 <= iy < h and sprite[iy][ix][3]:
                canvas[y][x] = sprite[iy][ix]


def layered(skin, base, over, width, height):
    """A face of a player skin with its outer layer (hat, jacket, sleeve) laid
    over it."""
    face = crop(skin, base[0], base[1], width, height)
    paste(face, crop(skin, over[0], over[1], width, height), 0, 0)
    return face


def shade(sprite, f):
    """Darken a sprite, for the limbs on the far side of a body."""
    return [[(int(r * f), int(g * f), int(b * f), a) for r, g, b, a in row] for row in sprite]


SKY = (0x8E, 0xB9, 0xF0, 0xFF)
RIM = (0x1A, 0x1A, 0x1E, 0xFF)
N = 64          # the picture's grid, drawn at x2
GROUND = 52     # the row the feet stand on
OX = 20         # where the scene's x = 0 falls on the grid
OY = GROUND - 24  # model y 24 is the ground under a mob


def horse(fig):
    """The brown horse side-on, facing right, at the game's own model
    coordinates (model z forward becomes screen x)."""
    tex = vanilla("entity/horse/horse_brown.png")

    def at(x, y):
        return OX + x, OY + y

    # the far legs first, a shade darker, then the near ones over them
    leg = crop(tex, 48, 25, 4, 11)
    far = shade(leg, 0.72)
    paste(fig, far, *at(-9, 13))
    paste(fig, far, *at(9, 13))
    # tail: hangs from the rump and swings back thirty degrees
    rotate_onto(fig, crop(tex, 42, 40, 4, 14), 30, (4, 0), at(-7, 6))
    # body: the flank, front end to the right
    paste(fig, crop(tex, 0, 54, 22, 10), *at(-10, 3))
    paste(fig, leg, *at(-10, 13))
    paste(fig, leg, *at(8, 13))
    # head, neck, muzzle, mane and ear, laid out upright about the neck's
    # pivot and turned forward thirty degrees the way the model holds them
    head = solid(16, 20, CLEAR)
    px, py = 7, 13                                   # pivot in this sprite
    paste(head, crop(tex, 56, 38, 2, 16), px - 7, py - 11)   # mane
    paste(head, crop(tex, 0, 42, 7, 12), px - 5, py - 6)     # neck
    paste(head, crop(tex, 0, 20, 7, 5), px - 5, py - 11)     # head
    paste(head, crop(tex, 0, 30, 5, 5), px + 2, py - 11)     # muzzle
    paste(head, crop(tex, 19, 17, 1, 3), px - 5, py - 13)    # ear
    rotate_onto(fig, head, 30, (px, py), at(12, 4))


def player_side(skin):
    """The right-side faces of a player, each with its outer layer."""
    return {
        "head": layered(skin, (0, 8), (32, 8), 8, 8),
        "body": layered(skin, (16, 20), (16, 36), 4, 12),
        "arm": layered(skin, (40, 20), (40, 36), 4, 12),
        "leg": layered(skin, (0, 20), (0, 36), 4, 12),
        "far_arm": layered(skin, (32, 52), (48, 52), 4, 12),
        "far_leg": layered(skin, (16, 52), (0, 52), 4, 12),
    }


def rider(fig, hip_x, hip_y):
    """Alex sat on the horse the way the game sits a rider: thighs out
    forward along its back, arms reaching forward for the neck."""
    p = player_side(vanilla("entity/player/wide/alex.png"))
    x, y = OX + hip_x, OY + hip_y
    rotate_onto(fig, shade(p["far_arm"], 0.72), -40, (2, 2), (x, y - 10))
    paste(fig, p["body"], x - 2, y - 12)
    paste(fig, p["head"], x - 4, y - 20)
    rotate_onto(fig, p["leg"], -80, (2, 0), (x, y - 2))
    rotate_onto(fig, p["arm"], -40, (2, 2), (x, y - 10))


def walker(fig, foot_x):
    """Steve mid-stride, walking away to the right: near leg forward and far
    arm with it, the others back, thirty degrees each the way the walk
    animation swings them."""
    p = player_side(vanilla("entity/player/wide/steve.png"))
    x, hip = OX + foot_x, OY + 12
    swing = 28
    rotate_onto(fig, shade(p["far_arm"], 0.72), -swing, (2, 2), (x, hip - 10))
    rotate_onto(fig, shade(p["far_leg"], 0.72), swing, (2, 0), (x, hip))
    rotate_onto(fig, p["leg"], -swing, (2, 0), (x, hip))
    paste(fig, p["body"], x - 2, hip - 12)
    paste(fig, p["head"], x - 4, hip - 20)
    rotate_onto(fig, p["arm"], swing, (2, 2), (x, hip - 10))


def build_icon():
    canvas = solid(N, N, SKY)
    grass = vanilla("block/grass_block_side.png")
    dirt = vanilla("block/dirt.png")
    for y in range(GROUND, N):
        d = y - GROUND
        for x in range(N):
            canvas[y][x] = grass[d][x % 16] if d < 16 else dirt[d % 16][x % 16]

    # each figure gets its own dark rim, so the rider stands off the horse
    # and neither melts into the sky or the grass
    for draw in (horse, lambda f: rider(f, -2, 3), lambda f: walker(f, 31)):
        figure = solid(N, N, CLEAR)
        draw(figure)
        paste(canvas, outline(figure, RIM), 0, 0)
    return scale(canvas, 2)


if __name__ == "__main__":
    icon = build_icon()
    assert len(icon) == 128 and len(icon[0]) == 128, "mod menu icons are 128x128"
    write_png(OUT, icon)
