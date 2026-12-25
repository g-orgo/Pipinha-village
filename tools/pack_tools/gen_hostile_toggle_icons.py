"""Builds the 16x16 faces of the hostile spawn toggle button used by
kubejs/startup_scripts/hostileSpawnToggle.js.

The button frame is drawn by the game from the active resource packs, so only
the face lives here: "on" is "hostile mobs spawn", "off" is the same face with a
red slash. Each palette uses the colors of the lock button of its interface pack.

Usage (from the instance root): python3 tools/pack_tools/gen_hostile_toggle_icons.py
"""
from pathlib import Path

from PIL import Image

OUT_DIR = Path("kubejs/assets/kubejs/textures/gui/sprites")
SIZE = 16

# Creeper face, 8x8 inside a 1 px outline. "F" face, "L" lit top edge, "D" feature.
FACE = [
    "LLLLLLLL",
    "FDDFFDDF",
    "FDDFFDDF",
    "FFFDDFFF",
    "FFDDDDFF",
    "FFDDDDFF",
    "FFDFFDFF",
    "FFFFFFFF",
]

PALETTES = {
    "hostile_spawns": {
        "outline": (0, 0, 0),
        "L": (214, 214, 214),
        "F": (170, 170, 170),
        "D": (69, 69, 69),
        "slash": (176, 46, 38),
    },
    "hostile_spawns_excalibur": {
        "outline": (42, 34, 28),
        "L": (187, 160, 131),
        "F": (156, 130, 101),
        "D": (42, 34, 28),
        "slash": (138, 51, 36),
    },
    "hostile_spawns_flowery": {
        "outline": (90, 58, 57),
        "L": (236, 225, 205),
        "F": (201, 177, 161),
        "D": (90, 58, 57),
        "slash": (176, 46, 38),
    },
}


def build(pal, slashed):
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))

    def put(x, y, key):
        img.putpixel((x, y), pal[key] + (255,))

    origin = 3
    for i in range(10):
        put(origin + i, origin, "outline")
        put(origin + i, origin + 9, "outline")
        put(origin, origin + i, "outline")
        put(origin + 9, origin + i, "outline")
    for y, line in enumerate(FACE):
        for x, key in enumerate(line):
            put(origin + 1 + x, origin + 1 + y, key)
    if slashed:
        for i in range(1, 15):
            put(i, i, "slash")
            if i + 1 <= 14:
                put(i + 1, i, "slash")
    return img


def main():
    for folder, pal in PALETTES.items():
        out = OUT_DIR / folder
        out.mkdir(parents=True, exist_ok=True)
        build(pal, False).save(out / "on.png")
        build(pal, True).save(out / "off.png")
        print("written:", out)


if __name__ == "__main__":
    main()
