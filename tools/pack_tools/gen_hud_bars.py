"""Generate the hunger and thirst bar icons in the style of the Overgrown Flowery Hotbar pack.

Problem: the pack draws hunger as water drops, but this modpack has a real thirst bar
(Legendary Survival Overhaul), so both bars looked like water.

Result:
- thirst uses the pack's drop (full, half, empty and the effect variants);
- hunger uses the vanilla drumstick recolored with the pack's own colors;
- the LSO temperature symbol is a ball held by the flowering branches of the pack GUIs. In the
  heat the ball turns red and the branches go bare; in the cold the branches are gone and the
  ball becomes a frozen flower. The rising/falling arrows use the pack's honey and ice colors;
- the ParCool stamina bolt keeps its shape and takes the pack's gold, heat red and ice blue;
- overlays drawn on these bars follow the new shapes (AppleSkin, Farmer's Delight
  nourishment, LSO cold hunger, saturation outlines and exhaustion bars).

The files go to kubejs/assets. kubejs/client_scripts/hudBarIcons.js republishes the ones
the pack also ships in the "last" asset stage, which loads above every resource pack.
Rerun after updating the pack, LSO, AppleSkin, Farmer's Delight or ParCool.

Usage: python3 -I tools/pack_tools/gen_hud_bars.py [--preview OUT.png]   (from the instance root)
"""
import argparse
import glob
import io
import math
import os
import zipfile

from PIL import Image

INSTANCE = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(INSTANCE, "kubejs", "assets")
PACK = os.path.join(INSTANCE, "resourcepacks", "Overgrown Flowery Hotbar.zip")
VANILLA = os.path.join(INSTANCE, "..", "..", "Install", "versions", "1.21.1", "1.21.1.jar")
FOOD = "assets/minecraft/textures/gui/sprites/hud/food_%s.png"
APPLESKIN = "assets/appleskin/textures/icons.png"
NOURISHMENT = "assets/farmersdelight/textures/gui/fd_icons.png"
LSO = "assets/legendarysurvivaloverhaul/textures/gui/overlay.png"

# Vanilla drumstick colors, from highlight to shadow, then the bone.
DRUMSTICK = ["dfb18f", "e8c4a4", "d7977a", "d42a2a", "b21818", "b88458", "9d6d43", "7b512d", "613c1b", "e2d5aa", "fff7dc"]
# Same order, using only colors already present in the pack (clay pot, petals, leaves, ice, drop).
CLAY = ["f2cd86", "f2cd86", "ecb468", "dea051", "bf8240", "d6994f", "b5763d", "a1632c", "674b26", "f2cd86", "f4d9eb"]
ROTTEN = ["c5d59f", "c5d59f", "b7cb85", "9bb656", "7b9b2f", "7b9b2f", "597e16", "4c710b", "406500", "ab902b", "caac47"]
FROZEN = ["e8f9ff", "e8f9ff", "d1eff9", "c0e9f6", "7dcdea", "abdff2", "7dcdea", "63bee3", "5c7fb8", "d1eff9", "e8f9ff"]
FROZEN_ROTTEN = ["e8f9ff", "e8f9ff", "d1eff9", "c0e9f6", "7dcdea", "9bb656", "7b9b2f", "597e16", "406500", "caac47", "e7cc5a"]
# Farmer's Delight nourishment: golden glaze, pink while it is not healing.
GLAZE = {"f3b300": "e7cc5a", "ffedb1": "f2cd86", "bd7700": "b89949", "98640b": "b89949", "925d04": "8b7224",
         "e65390": "cd8eb8", "c31f63": "b46e9e"}
# AppleSkin saturation outline (golden petals) and its rotten variant.
GOLD = {"e9d262": "e7cc5a", "ddc241": "e4c16f", "c2a100": "caac47", "9f8609": "b89949"}
AMBER = "e78429"
RED = "e01700"
# Pack drop recolored for LSO's heat thirst, from shadow to highlight.
HEAT = ["674b26", "c8850f", "f4b238", "fdd860", "f7f77c"]

# LSO temperature symbol: 16x16 cells in one row, colors from shadow to highlight.
SYMBOL_ROW = 48
CREAM = ["654643", "b09687", "ceb8a4", "ebdfca", "fff7dc"]
CREAM_FLASH = ["b09687", "ceb8a4", "ebdfca", "fff7dc", "fff7dc"]
WARM = ["5e2320", "b5452f", "d4694a", "e88f6c", "f8c39f"]
WARM_FLASH = ["b5452f", "d4694a", "e88f6c", "f8c39f", "fff7dc"]
HOT = ["4f1416", "96201c", "c5301f", "e5532f", "fda55c"]
HOT_FLASH = ["96201c", "c5301f", "e5532f", "fda55c", "fff7dc"]
# Branch colors: s/S wood, g/G/l leaves, p/P/w petals. Only the wood is left in the heat.
BLOOM = {"s": "4c710b", "S": "7b9b2f", "g": "597e16", "G": "9bb656", "l": "b7cb85", "p": "b46e9e", "P": "cd8eb8", "w": "f4d9eb"}
BLOOM_FLASH = {**BLOOM, "s": "7b9b2f", "S": "9bb656", "g": "7b9b2f", "G": "b7cb85", "l": "c5d59f", "p": "cd8eb8", "P": "ebbcdd"}
BARE = {"s": "613c1b", "S": "a1632c"}
BARE_FLASH = {"s": "8a5a34", "S": "c8925a"}
CHARRED = {"s": "3d2b29", "S": "7b512d"}
CHARRED_FLASH = {"s": "674b26", "S": "a1632c"}
# A vine cradling the ball: it hugs the rim on both sides and closes at the bottom, leaving the front clean.
# Every row reaches as far to the left as to the right, so the symbol stays centered in its cell.
BRANCHES = {
    8: ".S............S.",
    9: ".sSS.........Ss.",
    10: "..ssS.......Ss..",
    11: "...sS......SSs..",
    12: "...ssS....Sss...",
    13: "....ssSSSsss....",
    14: "......ssSS......",
    15: ".......ss.......",
}
# Leaves and two blossoms gathered on the sides, over the vine; nothing grows across the middle.
FOLIAGE = {
    6: "..ll............",
    7: "..lGG......Gll..",
    8: ".SgGg......GGlS.",
    9: ".sgg........GSs.",
    10: "..gG........Gg..",
    11: "..wPG......GwP..",
    12: "..Pp........Pp..",
    13: "...lGg....sGl...",
    14: "....gg....gg....",
}
# Frozen flower: shadow, edge, body, light and shine of the petals, then the two heart colors.
FROST = ["7a6aa8", "a394cc", "c9bde6", "ddd4f2", "ece6fa", "b46e9e", "f4d9eb"]
FROST_FLASH = ["a394cc", "c9bde6", "ddd4f2", "f3effc", "ffffff", "cd8eb8", "fff7dc"]
FROZEN_SOLID = ["2a4d86", "4a8fcb", "7dcdea", "c0e9f6", "ffffff", "365992", "e8f9ff"]
FROZEN_SOLID_FLASH = ["5c7fb8", "7dcdea", "c0e9f6", "e8f9ff", "ffffff", "5c7fb8", "ffffff"]
BALLS = {3: (CREAM, BLOOM), 6: (CREAM_FLASH, BLOOM_FLASH), 11: (WARM, BARE), 9: (WARM_FLASH, BARE_FLASH),
         4: (HOT, CHARRED), 7: (HOT_FLASH, CHARRED_FLASH)}
FLOWERS = {12: (FROST, False, False), 10: (FROST_FLASH, False, True), 5: (FROZEN_SOLID, True, False), 8: (FROZEN_SOLID_FLASH, True, True)}
# Ice left on the flower: o outline, i ice, c light ice, W shine. The deep cold gets the longer crust.
ICE = {"o": "2f6fae", "i": "6cc4ec", "c": "bdeafa", "W": "ffffff"}
ICE_FLASH = {"o": "5c9fd6", "i": "a5def5", "c": "e3f7ff", "W": "ffffff"}
CRUST = {
    0: "......WWcc......",
    1: ".....WWccii.....",
    2: ".....ci.ci......",
    3: ".....i...o......",
    4: "Wcc..........cc.",
    5: "Wci.........icci",
    6: "ci...........cio",
    7: "io............i.",
    8: "i.............o.",
    9: "o...............",
    11: "...........cW...",
    12: "...Wc......ccW..",
    13: "...cci.....iic..",
    14: "...i.o......i...",
    15: "...o........o...",
}
DEEP_CRUST = {
    **CRUST,
    8: "i.............ii",
    9: "o.............o.",
    11: "...Wc......cW...",
    12: "..Wcc......ccW..",
    13: "..cci..WW..icc..",
    14: "..i.i..ci..i.i..",
    15: "..o.o...o....o..",
}
# Sweat drops on the hot ball: 8 frames per row in free space of the LSO sheet, drawn by pipinha_hudfade.
SWEAT_POS = (128, 144)
SWEAT_FRAMES = 8
SWEAT = {"dark": "3f7fc4", "body": "7dcdea", "shine": "ffffff"}
# Per level: where each drop is born (x, y), how far it runs and the frame it starts on.
SWEAT_DROPS = (((4, 3, 7, 0), (11, 5, 7, 4)),
               ((5, 3, 7, 0), (11, 4, 8, 3), (7, 5, 8, 6), (1, 7, 7, 5), (14, 6, 7, 1)))
# Backgrounds LSO draws below the flame and the snowflake.
BACKGROUNDS = (1, 2)
UNKNOWN = 13
ARROWS = {"f4d919": "fdd860", "ea8c15": "e78429", "cb5112": "a1632c", "41240e": "3d2b29",
          "596ae5": "5c7fb8", "6aa1e5": "7dcdea", "c4deff": "e8f9ff", "232c50": "2a4d86"}

# ParCool stamina bolt: normal, exhausted, inexhaustible and the flash when it fills up.
# The white translucent stamina_bright_overlay has no hue and stays as the mod ships it.
STAMINA = "assets/parcool/textures/gui/sprites/hud/stamina_%s.png"
STAMINA_COLORS = {
    "": {"202000": "3a271a", "606000": "674b26", "ffffc4": "fff7dc", "ffff8c": "fff7dc", "ffff70": "f7f77c",
         "ffff38": "eddb5c", "ffff1c": "e7cc5a", "fefe00": "caac47", "ecec00": "b89949"},
    "exhausted_": {"200000": "2c1407", "600000": "5e2320", "ffc4c4": "f8c39f", "ff5454": "e88f6c",
                   "ff3838": "d4694a", "ff1c1c": "e5532f", "fe0000": "c5301f", "e00000": "b5452f"},
    "inexhaustible_": {"000020": "2a4d86", "000060": "3b5e97", "fefefe": "ffffff", "9fcfff": "e8f9ff",
                       "7fbfff": "c0e9f6", "3f9fff": "abdff2", "1f8fff": "7dcdea", "0080ff": "63bee3"},
}
STAMINA_FLUSH = {"ffff8c": "f7f77c", "ffffe0": "ffffff", "ffffc4": "fff7dc", "ffffa8": "f7f77c"}


def rgb(value):
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4))


def read(path, name):
    with zipfile.ZipFile(path) as archive:
        return Image.open(io.BytesIO(archive.read(name))).convert("RGBA")


def mod_jar(pattern):
    found = glob.glob(os.path.join(INSTANCE, "mods", pattern))
    if len(found) != 1:
        raise SystemExit("expected one jar for %s, found %d" % (pattern, len(found)))
    return found[0]


def map_pixels(image, function):
    out = Image.new("RGBA", image.size)
    for y in range(image.height):
        for x in range(image.width):
            pixel = image.getpixel((x, y))
            if pixel[3]:
                out.putpixel((x, y), function(pixel, x, y))
    return out


def recolor(image, colors, strict=True):
    table = {rgb(key): rgb(value) for key, value in colors.items()}

    def swap(pixel, x, y):
        if pixel[:3] not in table:
            if strict:
                raise SystemExit("unexpected source color %02x%02x%02x" % pixel[:3])
            return pixel
        return table[pixel[:3]] + (pixel[3],)
    return map_pixels(image, swap)


def flat(image, color):
    # Drops the pack's nearly invisible leftover pixels along the way.
    return map_pixels(image, lambda p, x, y: rgb(color) + (255,) if p[3] > 60 else (0, 0, 0, 0))


def ramp(image, colors):
    """Recolor by luminance, keeping the shading of the original sprite."""
    light = lambda p: 0.3 * p[0] + 0.59 * p[1] + 0.11 * p[2]
    values = [light(p) for p in (image.getpixel((x, y)) for y in range(image.height) for x in range(image.width)) if p[3]]
    low, span = min(values), max(values) - min(values)

    def shade(pixel, x, y):
        step = (light(pixel) - low) / span * (len(colors) - 1)
        return rgb(colors[round(step)]) + (pixel[3],)
    return map_pixels(image, shade)


def ball(colors, wood):
    """Ball lit from the top left, with vines coiled around it; the foliage needs its colors in the palette."""
    out = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            distance = (dx * dx + dy * dy) ** 0.5
            if distance > 6.1:
                continue
            glow = ((dx + 1.8) ** 2 + (dy + 2.1) ** 2) ** 0.5
            step = 0 if distance > 5.2 else 4 if glow < 1.4 else 3 if glow < 3.2 else 2 if glow < 5.4 else 1
            out.putpixel((x, y), rgb(colors[step]) + (255,))
    for art in (BRANCHES, FOLIAGE):
        for y, row in art.items():
            for x, key in enumerate(row):
                if key in wood:
                    out.putpixel((x, y), rgb(wood[key]) + (255,))
    return out


def frozen_flower(colors, spikes, flash):
    """Five petals of ice; the deep cold adds ice crystals between them."""
    shadow, edge, body, light, shine, heart, core = (rgb(color) + (255,) for color in colors)
    out = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.4
            distance = math.hypot(dx, dy)
            # 0 at the middle of a petal, 1 at the gap between two petals.
            turn = (math.atan2(dx, -dy) / (2 * math.pi) * 5) % 1
            gap = 2 * min(turn, 1 - turn)
            reach = 7.7 - 3.6 * gap ** 2.2
            if distance > reach:
                if spikes and gap > 0.86 and distance < 7.4:
                    out.putpixel((x, y), light if distance < 6.2 else shine)
                continue
            if distance < 1.2:
                color = core
            elif distance < 2.3:
                color = heart
            elif distance > reach - 1:
                color = shadow
            elif gap > 0.74:
                color = edge
            else:
                color = shine if gap < 0.25 and distance > 4.6 else light if gap < 0.45 else body
            out.putpixel((x, y), color)
    ice = ICE_FLASH if flash else ICE
    for y, row in (DEEP_CRUST if spikes else CRUST).items():
        for x, key in enumerate(row):
            if key in ice:
                out.putpixel((x, y), rgb(ice[key]) + (255,))
    return out


def sweat(level, frame):
    """One frame of the drops: each one swells, runs down the ball and falls off."""
    out = Image.new("RGBA", (16, 16))
    dark, body, shine = (rgb(SWEAT[key]) + (255,) for key in ("dark", "body", "shine"))
    for x, y, run, start in SWEAT_DROPS[level]:
        age = (frame - start) % SWEAT_FRAMES
        if age == SWEAT_FRAMES - 1:
            continue
        top = y + round(run * (age / (SWEAT_FRAMES - 2)) ** 1.6)
        out.putpixel((x, top), shine if age < 2 else body)
        if age and top + 1 < 16:
            out.putpixel((x, top + 1), body if age < 2 else shine)
        if age > 1 and top + 2 < 16:
            out.putpixel((x, top + 2), dark)
    return out


def cell(image, u, v, width=9, height=9):
    return image.crop((u, v, u + width, v + height))


def build():
    out = {}
    drumstick = {kind: read(VANILLA, FOOD % kind) for kind in ("full", "half")}
    drops = {kind: read(PACK, FOOD % kind) for kind in ("full", "half", "full_hunger", "half_hunger")}
    blank = Image.new("RGBA", (9, 9))

    food = {}
    for name, colors in (("clay", CLAY), ("rotten", ROTTEN), ("frozen", FROZEN), ("frozen_rotten", FROZEN_ROTTEN)):
        for kind, sprite in drumstick.items():
            food[name, kind] = recolor(sprite, dict(zip(DRUMSTICK, colors)))
    for kind in ("full", "half"):
        out[FOOD % kind] = food["clay", kind]
        out[FOOD % (kind + "_hunger")] = food["rotten", kind]
    # The pack draws no empty containers for hearts, armor or food: keep it that way.
    out[FOOD % "empty"] = blank
    out[FOOD % "empty_hunger"] = blank

    pack_icons = read(PACK, APPLESKIN)
    vanilla_icons = read(mod_jar("appleskin-*.jar"), APPLESKIN)
    icons = pack_icons.copy()
    outlines = recolor(cell(vanilla_icons, 0, 0, 36, 9), GOLD)
    icons.paste(outlines, (0, 0))
    icons.paste(flat(outlines, AMBER), (0, 9))
    icons.paste(recolor(cell(vanilla_icons, 0, 27, 36, 14), GOLD, strict=False), (0, 27))
    out[APPLESKIN] = icons

    pack_fd = read(PACK, NOURISHMENT)
    vanilla_fd = read(mod_jar("FarmersDelight-*.jar"), NOURISHMENT)
    fd = pack_fd.copy()
    fd.paste(blank, (0, 0))
    fd.paste(recolor(cell(vanilla_fd, 9, 0, 36, 9), {**dict(zip(DRUMSTICK, CLAY)), **GLAZE}), (9, 0))
    out[NOURISHMENT] = fd

    lso = read(mod_jar("legendarysurvivaloverhaul-*.jar"), LSO)
    heat_thirst = {}
    for kind in ("full", "half"):
        green = drops[kind + "_hunger"]
        hot = ramp(drops[kind], HEAT)
        heat_thirst[kind] = hot
        # Thirst and heat together: green drop with a hot base.
        both = map_pixels(green, lambda p, x, y, hot=hot: hot.getpixel((x, y)) if y >= 6 else p)
        heat_thirst["both_" + kind] = both
    rows = {
        (0, 0): (blank, drops["full"], drops["half"]),
        (27, 0): (blank, drops["full_hunger"], drops["half_hunger"]),
        (0, 9): (blank, heat_thirst["full"], heat_thirst["half"]),
        (27, 9): (blank, heat_thirst["both_full"], heat_thirst["both_half"]),
        (54, 9): (blank, food["frozen", "full"], food["frozen", "half"]),
        (81, 9): (blank, food["frozen_rotten", "full"], food["frozen_rotten", "half"]),
    }
    for (u, v), sprites in rows.items():
        for index, sprite in enumerate(sprites):
            lso.paste(sprite, (u + index * 9, v))
    # Saturation outlines (full, half): the pack's own drop outline.
    full, half = cell(pack_icons, 27, 0), cell(pack_icons, 9, 0)
    for u, color in ((54, "3f49b5"), (72, "eddb5c"), (126, RED)):
        lso.paste(flat(full, color), (u, 0))
        lso.paste(flat(half, color), (u + 9, 0))
    lso.paste(cell(icons, 27, 0), (108, 9))
    lso.paste(cell(icons, 18, 0), (117, 9))
    # Thirst exhaustion bar: the same vines the pack uses behind hunger.
    lso.paste(cell(pack_icons, 0, 18, 81, 9), (122, 18))
    symbols = {index: ball(*look) for index, look in BALLS.items()}
    symbols.update({index: frozen_flower(*look) for index, look in FLOWERS.items()})
    symbols.update({index: Image.new("RGBA", (16, 16)) for index in BACKGROUNDS})
    symbols[UNKNOWN] = ramp(cell(lso, UNKNOWN * 16, SYMBOL_ROW, 16, 16), CREAM)
    for index, symbol in symbols.items():
        lso.paste(symbol, (index * 16, SYMBOL_ROW))
    lso.paste(recolor(cell(lso, 0, SYMBOL_ROW + 16, 224, 32), ARROWS), (0, SYMBOL_ROW + 16))
    for level in range(len(SWEAT_DROPS)):
        for frame in range(SWEAT_FRAMES):
            lso.paste(sweat(level, frame), (SWEAT_POS[0] + frame * 16, SWEAT_POS[1] + level * 16))
    out[LSO] = lso

    parcool = mod_jar("ParCool-1*.jar")
    for state, colors in STAMINA_COLORS.items():
        for kind in ("full", "half", "empty"):
            out[STAMINA % (state + kind)] = recolor(read(parcool, STAMINA % (state + kind)), colors)
    out[STAMINA % "flush"] = recolor(read(parcool, STAMINA % "flush"), STAMINA_FLUSH)
    return out


def bars(images, scale=8):
    """Magnified mock of both bars in every state, drawn with the mods' own coordinates."""
    icons, lso, fd = images[APPLESKIN], images[LSO], images[NOURISHMENT]
    backdrop = (52, 74, 42, 255)

    def bar(full, half, empty, level, outline=None, vines=None, under=None):
        row = Image.new("RGBA", (82, 11))
        if vines:
            row.alpha_composite(vines, (0, 1))
        for index in range(10):
            x = 81 - index * 8 - 9
            odd = index * 2 + 1
            for layer in ((under, (full, half, empty)) if under else ((full, half, empty),)):
                row.alpha_composite(layer[0] if odd < level else layer[1] if odd == level else layer[2], (x, 1))
            if outline and index < 5:
                row.alpha_composite(outline[1] if index == 4 else outline[0], (x, 1))
        return row

    food = lambda suffix: tuple(images[FOOD % (kind + suffix)] for kind in ("full", "half", "empty"))
    strip = lambda sheet, u, v: (cell(sheet, u + 9, v), cell(sheet, u + 18, v), cell(sheet, u, v))
    fed = lambda u: (cell(fd, u + 9, 0), cell(fd, u, 0), cell(fd, 0, 0))
    vines, thirst_vines = cell(icons, 0, 18, 81, 9), cell(lso, 122, 18, 81, 9)
    gold = (cell(icons, 27, 0), cell(icons, 18, 0))
    water = lambda u: (cell(lso, u, 0), cell(lso, u + 9, 0))
    thirst = [bar(*strip(lso, 0, 0), 20), bar(*strip(lso, 0, 0), 13, water(54), thirst_vines),
              bar(*strip(lso, 27, 0), 13, water(72)), bar(*strip(lso, 0, 9), 13, water(72)),
              bar(*strip(lso, 27, 9), 13, water(126)), None]
    hunger = [bar(*food(""), 20), bar(*food(""), 13, gold, vines), bar(*food("_hunger"), 13, gold),
              bar(*strip(lso, 54, 9), 13, (cell(lso, 108, 9), cell(lso, 117, 9))),
              bar(*strip(lso, 81, 9), 13), bar(*fed(27), 13, gold, under=food(""))]
    sheet = Image.new("RGBA", (192, 24 * len(hunger) + 2), backdrop)
    for index, (top, bottom) in enumerate(zip(thirst, hunger)):
        if top:
            sheet.alpha_composite(top, (2, 2 + index * 24))
        sheet.alpha_composite(bottom, (2, 12 + index * 24))
        if index == len(hunger) - 1:
            sheet.alpha_composite(bar(*fed(9), 13, under=food("")), (88, 12 + index * 24))
    sheet.alpha_composite(cell(icons, 0, 27, 28, 14), (90, 4))
    for index, heart in enumerate(("heart/full", "heart/half", "armor_full", "heart/frozen_full")):
        sheet.alpha_composite(read(PACK, "assets/minecraft/textures/gui/sprites/hud/%s.png" % heart), (90 + index * 11, 28))
    # Temperature symbol: every state, its flash and the arrows, with the holder below the icon.
    states = [(0, 3, None), (0, 11, 1), (1, 4, 1), (0, 12, 2), (2, 5, 2), (0, 13, None)]
    flashes = [(0, 6, None), (0, 9, None), (1, 7, None), (0, 10, None), (2, 8, None)]
    for row, symbols in enumerate((states, flashes)):
        for index, (holder, icon, arrow) in enumerate(symbols):
            spot = (88 + index * 17, 44 + row * 18)
            sheet.alpha_composite(cell(lso, holder * 16, SYMBOL_ROW, 16, 16), spot)
            sheet.alpha_composite(cell(lso, icon * 16, SYMBOL_ROW, 16, 16), spot)
            if arrow:
                sheet.alpha_composite(cell(lso, 6 * 16, SYMBOL_ROW + 16 * arrow, 16, 16), spot)
    return sheet.resize((sheet.width * scale, sheet.height * scale), Image.NEAREST)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--preview", help="also write a magnified preview of both bars")
    options = parser.parse_args()
    images = build()
    for name, image in images.items():
        target = os.path.join(ASSETS, os.path.relpath(name, "assets"))
        os.makedirs(os.path.dirname(target), exist_ok=True)
        image.save(target)
        print("wrote", os.path.relpath(target, INSTANCE))
    if options.preview:
        bars(images).save(options.preview)


if __name__ == "__main__":
    main()
