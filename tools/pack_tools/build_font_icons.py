"""Build the pack's dedicated font provider for the colored tooltip icons.

Problem: the tooltip icons (coin U+25CF, sun, seasons, weather, tools, heart...) used to be
colored cells inside minecraft:font/nonlatin_european.png. Any resource pack that ships its
own copy of that sheet (Excalibur, Extra Flowery GUI...) and sits above ours turns them into
white dots.

Fix: the icons get their own sheet with a unique path (society:font/pipinha_icons.png) and a
bitmap provider in kubejs/assets/minecraft/font/default.json. KubeJS assets are always loaded
above vanilla, font definitions from every pack are merged, and a higher pack's providers are
tried first, so these glyphs win over whatever nonlatin_european.png is active. No resource
pack overrides a texture it does not know about.

Source of the icon pixels: pipinha_overrides.zip (cells listed in ICON_CELLS). Codepoints come
from the vanilla 1.21.1 include/default.json layout of nonlatin_european.png.

The same file keeps the default font white: Extra Flowery GUI ships pink copies of ascii.png,
accented.png and nonlatin_european.png, and the text color is multiplied by the texture. The
vanilla sheets are copied to society:font/pipinha_*.png and listed after the icons, so they are
tried before the sheets of the active resource pack.

Usage: python3 -I tools/pack_tools/build_font_icons.py   (from the instance root)
"""
import io
import json
import os
import sys
import zipfile

from PIL import Image

BASE = os.path.dirname(os.path.abspath(__file__))
INSTANCE = os.path.dirname(os.path.dirname(BASE))
SHEET = "assets/minecraft/textures/font/nonlatin_european.png"
ICON_SOURCE = os.path.join(INSTANCE, "resourcepacks", "pipinha_overrides.zip")
VANILLA_JAR = os.path.expanduser(
    "~/Documentos/curseforge/minecraft/Install/versions/1.21.1/1.21.1.jar")
OUT_PNG = os.path.join(INSTANCE, "kubejs/assets/society/textures/font/pipinha_icons.png")
OUT_JSON = os.path.join(INSTANCE, "kubejs/assets/minecraft/font/default.json")
TEXTURE_ID = "society:font/pipinha_icons.png"
CELL = 8
COLS = 16

# (row, column) of each custom icon in the vanilla 1.21.1 nonlatin_european layout.
ICON_CELLS = [
    (17, 3),  # U+2600 sun
    (19, 12), (19, 13), (19, 14), (19, 15),  # season icons
    (29, 13),  # U+25CF coin (tooltip.society.coins)
    (52, 1), (52, 2), (52, 3), (52, 4), (52, 10), (52, 12), (52, 13), (52, 14), (52, 15),
    (53, 0),
    (62, 13), (62, 15),
    (63, 9), (63, 10), (63, 11), (63, 12), (63, 13),
    (64, 4), (64, 5), (64, 6), (64, 7), (64, 8),
    (65, 4),
]


def vanilla_rows():
    with zipfile.ZipFile(VANILLA_JAR) as z:
        data = json.loads(z.read("assets/minecraft/font/include/default.json"))
    for provider in data["providers"]:
        if provider.get("file") == "minecraft:font/nonlatin_european.png":
            return provider["chars"]
    sys.exit("nonlatin_european provider not found in vanilla include/default.json")


def white_providers():
    """Copy the vanilla sheets to society:font/ and return their bitmap providers."""
    providers = []
    with zipfile.ZipFile(VANILLA_JAR) as z:
        data = json.loads(z.read("assets/minecraft/font/include/default.json"))
        for provider in data["providers"]:
            name = provider["file"].rsplit("/", 1)[1]
            target = os.path.join(os.path.dirname(OUT_PNG), f"pipinha_{name}")
            with open(target, "wb") as f:
                f.write(z.read(f"assets/minecraft/textures/font/{name}"))
            # Same filter as vanilla: step aside when "Force Unicode Font" is on.
            providers.append({**provider, "file": f"society:font/pipinha_{name}",
                              "filter": {"uniform": False}})
    return providers


def main():
    with zipfile.ZipFile(ICON_SOURCE) as z:
        icons = Image.open(io.BytesIO(z.read(SHEET))).convert("RGBA")
    chars = vanilla_rows()
    rows = sorted({row for row, _ in ICON_CELLS})
    sheet = Image.new("RGBA", (COLS * CELL, len(rows) * CELL), (0, 0, 0, 0))
    out_chars = []
    for out_row, row in enumerate(rows):
        line = ["\u0000"] * COLS
        for r, col in ICON_CELLS:
            if r != row:
                continue
            src = (col * CELL, row * CELL, (col + 1) * CELL, (row + 1) * CELL)
            dst = (col * CELL, out_row * CELL)
            sheet.paste(icons.crop(src), dst)
            line[col] = chars[row][col]
        out_chars.append("".join(line))

    os.makedirs(os.path.dirname(OUT_PNG), exist_ok=True)
    sheet.save(OUT_PNG, format="PNG", optimize=True)
    os.makedirs(os.path.dirname(OUT_JSON), exist_ok=True)
    font = {"providers": [
        {"type": "bitmap", "file": TEXTURE_ID, "ascent": 7, "chars": out_chars},
        # Space widths must win over the blank cells of ascii.png, as in vanilla.
        {"type": "reference", "id": "minecraft:include/space"},
        *white_providers(),
    ]}
    with open(OUT_JSON, "w", encoding="utf-8") as f:
        json.dump(font, f, ensure_ascii=True, indent=2)
        f.write("\n")
    mapped = [(chars[r][c], f"U+{ord(chars[r][c]):04X}") for r, c in ICON_CELLS]
    print(f"{len(ICON_CELLS)} icons -> {OUT_PNG} ({sheet.size[0]}x{sheet.size[1]})")
    print(" ".join(code for _, code in mapped))


if __name__ == "__main__":
    main()
