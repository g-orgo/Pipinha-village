"""Generate the hunger and thirst bar icons in the style of the Overgrown Flowery Hotbar pack.

Problem: the pack draws hunger as water drops, but this modpack has a real thirst bar
(Legendary Survival Overhaul), so both bars looked like water.

Result:
- thirst uses the pack's drop (full, half, empty and the effect variants);
- hunger uses the vanilla drumstick recolored with the pack's own colors;
- overlays drawn on these bars follow the new shapes (AppleSkin, Farmer's Delight
  nourishment, LSO cold hunger, saturation outlines and exhaustion bars).

The files go to kubejs/assets. kubejs/client_scripts/hudBarIcons.js republishes the ones
the pack also ships in the "last" asset stage, which loads above every resource pack.
Rerun after updating the pack, LSO, AppleSkin or Farmer's Delight.

Usage: python3 -I tools/pack_tools/gen_hud_bars.py [--preview OUT.png]   (from the instance root)
"""
import argparse
import glob
import io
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
    out[LSO] = lso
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
    sheet = Image.new("RGBA", (172, 24 * len(hunger) + 2), backdrop)
    for index, (top, bottom) in enumerate(zip(thirst, hunger)):
        if top:
            sheet.alpha_composite(top, (2, 2 + index * 24))
        sheet.alpha_composite(bottom, (2, 12 + index * 24))
        if index == len(hunger) - 1:
            sheet.alpha_composite(bar(*fed(9), 13, under=food("")), (88, 12 + index * 24))
    sheet.alpha_composite(cell(icons, 0, 27, 28, 14), (90, 4))
    for index, heart in enumerate(("heart/full", "heart/half", "armor_full", "heart/frozen_full")):
        sheet.alpha_composite(read(PACK, "assets/minecraft/textures/gui/sprites/hud/%s.png" % heart), (90 + index * 11, 28))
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
