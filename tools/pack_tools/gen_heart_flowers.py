"""Generate the Colorful Hearts icons as flowers that grow, in the style of the Overgrown Flowery Hotbar pack.

The pack draws the base heart as a sprout. Colorful Hearts draws the extra rows (one per 10 hearts)
with its own vanilla-shaped hearts, so the rows above the first one left the pack style.

Result, for health and for absorption:
- row 1: the sprout of the pack (untouched);
- row 2: the same sprout with a closed bud;
- row 3: the open flower;
- row 4 and up: the open flower in the other colors of config/colorfulhearts.toml.
Poison, wither and freezing only have two alternating drawings in the mod: sprout and bud.

How it works: the mod tints heart/<type>/<state>.png with each config color and pastes
<state>_normal.png on top, so the petals are gray and the plant goes in _normal. The bud needs another
shape, so atlases/gui.json replaces the sprites of the first config color with ready-made ones.
Rerun after changing the colors in the config or updating the pack or the mod.

Usage: python3 -I tools/pack_tools/gen_heart_flowers.py [--preview OUT.png]   (from the instance root)
"""
import argparse
import glob
import io
import json
import os
import tomllib
import zipfile

from PIL import Image

INSTANCE = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(INSTANCE, "kubejs", "assets")
HEARTS = os.path.join(ASSETS, "colorfulhearts", "textures", "heart")
PACK = os.path.join(INSTANCE, "resourcepacks", "Overgrown Flowery Hotbar.zip")
PACK_HEART = "assets/minecraft/textures/gui/sprites/hud/heart/%s.png"
MOD_HEART = "assets/colorfulhearts/textures/heart/"
SIZE = 9
HALF_WIDTH = 5  # the stem column belongs to the left half

# H, M, S: petal highlight, middle and shadow. g: sepal, in the color of the stem. Y, y: flower center.
BUD = ["....H....", "...HMS...", "...HMS...", "...gMg...", "....g...."]
FLOWER = ["...HHM...", "..HMMMS..", "..MMYMS..", "..MMyMS..", "...MSS..."]
SPROUT = []
ABSORBING_EFFECT = "absorbing_%s"  # absorption sprout with the stem of the effect
GRAYS = {"H": 178, "M": 132, "S": 100}
BLINK_GRAYS = {"H": 226, "M": 198, "S": 172}
CENTER = {"Y": (247, 247, 124, 255), "y": (200, 133, 15, 255)}
STATES = [(half, blink) for half in (False, True) for blink in (False, True)]
EFFECTS = ("poisoned", "withered", "frozen")


def state_name(half, blink, hardcore=False):
    return ("hardcore_" if hardcore else "") + ("half" if half else "full") + ("_blinking" if blink else "")


def left_half(image):
    result = Image.new("RGBA", image.size)
    result.paste(image.crop((0, 0, HALF_WIDTH, SIZE)), (0, 0))
    return result


def layers(plant, shape, grays, gray_leaves=False):
    """Split a drawing into the gray layer the mod tints and the plant layer pasted on top."""
    tinted, top = Image.new("RGBA", plant.size), plant.copy()
    stem = plant.getpixel((4, 6))
    if gray_leaves:
        for y in range(6):
            for x in range(SIZE):
                if x != 4 and (x, y) != (5, 5) and plant.getpixel((x, y))[3]:
                    level = "H" if y < 4 else "M" if y == 4 else "S"
                    tinted.putpixel((x, y), (grays[level],) * 3 + (255,))
                    top.putpixel((x, y), (0, 0, 0, 0))
    for y, row in enumerate(shape):
        for x, key in enumerate(row):
            if key in grays:
                tinted.putpixel((x, y), (grays[key],) * 3 + (255,))
                top.putpixel((x, y), (0, 0, 0, 0))
            elif key == "g":
                tinted.putpixel((x, y), (0, 0, 0, 0))
                top.putpixel((x, y), stem)
            elif key in CENTER:
                tinted.putpixel((x, y), (0, 0, 0, 0))
                top.putpixel((x, y), CENTER[key])
    return tinted, top


def tint(gray, color):
    """Same math as ImageUtils.getColorOverlayOperator in the mod."""
    result = gray.copy()
    for y in range(SIZE):
        for x in range(SIZE):
            base = gray.getpixel((x, y))
            if base[3]:
                result.putpixel((x, y), tuple(
                    2 * (b * c // 255) if b < 128 else 255 - 2 * (255 - b) * (255 - c) // 255
                    for b, c in zip(base, color)) + (255,))
    return result


def rgb(value):
    return tuple(bytes.fromhex(value.lstrip("#")))


class Generator:
    def __init__(self):
        self.pack = zipfile.ZipFile(PACK)
        jar = glob.glob(os.path.join(INSTANCE, "mods", "colorfulhearts-neoforge-*.jar"))
        self.mod_files = set(zipfile.ZipFile(jar[0]).namelist())
        with open(os.path.join(INSTANCE, "config", "colorfulhearts.toml"), "rb") as file:
            self.config = tomllib.load(file)
        self.files = {}
        self.plants = {}
        self.sources = []
        self.sprites = {}

    def plant(self, name, blink):
        if name in self.plants:
            return self.plants[name].copy()
        data = self.pack.read(PACK_HEART % (name + ("_blinking" if blink else "")))
        return Image.open(io.BytesIO(data)).convert("RGBA")

    def effect_sprout(self, effect):
        """The mod has no pack sprout for absorption under an effect: take the leaves of the
        absorption sprout and the stem of the effect."""
        image, stem = self.plant("absorbing_full", False), self.plant(effect + "_full", False)
        for y in range(5, SIZE):
            image.putpixel((4, y), stem.getpixel((4, max(y, 6))))
        image.putpixel((5, 5), stem.getpixel((4, 8)))
        return image

    def draw(self, name, shape, grays_blink, gray_leaves=False):
        """Layers of every state of one drawing."""
        for half, blink in STATES:
            tinted, top = layers(self.plant(name, blink), shape,
                                 BLINK_GRAYS if blink and grays_blink else GRAYS, gray_leaves)
            if half:
                tinted, top = left_half(tinted), left_half(top)
                if gray_leaves:
                    self.fallen_petal(tinted)
            yield half, blink, tinted, top

    @staticmethod
    def fallen_petal(image):
        for x, y, level in ((7, 7, "S"), (8, 7, "M"), (6, 8, "S"), (7, 8, "M")):
            image.putpixel((x, y), (GRAYS[level],) * 3 + (255,))

    def tintable(self, folder, name, shape, colors, blink_light, gray_leaves=False):
        """Textures the mod tints with each config color."""
        blank = Image.new("RGBA", (SIZE, SIZE))
        for half, blink, tinted, top in self.draw(name, shape, blink_light, gray_leaves):
            for hardcore in (False, True):
                state = "%s/%s" % (folder, state_name(half, blink, hardcore))
                self.files[state] = tinted
                self.files[state + "_normal"] = top
                # The mod ships shine overlays shaped like its own hearts: blank them.
                if MOD_HEART + state + "_screen.png" in self.mod_files:
                    self.files[state + "_screen"] = blank
            for color in colors:
                self.sprites[folder, color, half, blink] = Image.alpha_composite(tint(tinted, rgb(color)), top)

    def replaced(self, folder, name, shape, color, blink_light):
        """Ready-made bud that takes the place of the sprites of one config color."""
        for half, blink, tinted, top in self.draw(name, shape, blink_light):
            image = Image.alpha_composite(top, tint(tinted, rgb(color)))
            texture = "%s/bud_%s" % (folder, state_name(half, blink))
            self.files[texture] = image
            self.sprites[folder, color, half, blink] = image
            for hardcore in (False, True):
                self.sources.append({
                    "type": "single",
                    "resource": "colorfulhearts:heart/" + texture,
                    "sprite": "colorfulhearts:heart/%s/%s_%d" % (
                        folder, state_name(half, blink, hardcore), int(color.lstrip("#"), 16)),
                })

    def run(self):
        for folder, section, name, light in (("health", "health", "full", True),
                                             ("absorbing", "absorption", "absorbing_full", False)):
            colors = self.config[section]["colors"]
            self.tintable(folder, name, FLOWER, colors[1:], light)
            self.replaced(folder, name, BUD, colors[0], light)
        for effect in EFFECTS:
            color = self.config["health"][effect + "Colors"]
            if len(color) != 1:
                raise SystemExit("health.%sColors must have one color, so row 1 keeps the pack sprout" % effect)
            self.tintable("health/" + effect, effect + "_full", BUD, color, True)
            first, second = self.config["absorption"][effect + "Colors"]
            folder, sprout = "absorbing/" + effect, ABSORBING_EFFECT % effect
            self.plants[sprout] = self.effect_sprout(effect)
            self.tintable(folder, sprout, SPROUT, [first], False, gray_leaves=True)
            self.plants[sprout] = self.sprites[folder, first, False, False]
            self.replaced(folder, sprout, BUD, second, False)
        # The container of the pack is invisible; the mod has its own outline for an odd max health.
        for name in ("container_half", "container_half_blinking",
                     "container_hardcore_half", "container_hardcore_half_blinking"):
            self.files[name] = Image.new("RGBA", (SIZE, SIZE))

    def save(self):
        for name, image in self.files.items():
            path = os.path.join(HEARTS, name + ".png")
            os.makedirs(os.path.dirname(path), exist_ok=True)
            image.save(path, optimize=True)
        path = os.path.join(ASSETS, "minecraft", "atlases", "gui.json")
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w", encoding="utf-8") as file:
            json.dump({"sources": self.sources}, file, indent=2)
            file.write("\n")
        print("%d textures, %d atlas sources" % (len(self.files), len(self.sources)))

    def preview(self, out):
        """Rows as HeartUtils.calculateHearts draws them, with the health values on the left."""
        from PIL import ImageDraw
        scale, bars = 6, []

        def sprite(kind, effect, row, half, blink):
            section = "health" if kind == "health" else "absorption"
            folder = kind + ("/" + effect if effect else "")
            colors = self.config[section][effect + "Colors" if effect else "colors"]
            if kind == "health" or not effect:
                if row % (len(colors) + 1) == 0:
                    base = effect + "_" if effect else "absorbing_" if kind == "absorbing" else ""
                    return self.plant(base + ("half" if half else "full"), blink)
                return self.sprites[folder, colors[row % (len(colors) + 1) - 1], half, blink]
            return self.sprites[folder, colors[row % 2], half, blink]

        def bar(kind, effect, value, blink=False):
            image = Image.new("RGBA", (82, 11))
            bottom, top = max(0, value // 20 - 1), value % 20 if value > 20 else 0
            for i in range(10):
                v, parts = i * 2, []
                if v < top:
                    parts = [(bottom, False), (bottom + 1, True)] if v + 1 == top else [(bottom + 1, False)]
                elif v < value:
                    parts = [(bottom, v + 1 == value)]
                for row, half in parts:
                    image.alpha_composite(sprite(kind, effect, row, half, blink), (i * 8, 1))
            bars.append(("%s %s %d%s" % (kind, effect, value, " blink" if blink else ""), image))

        for value in (13, 20, 27, 40, 51, 60) + tuple(range(73, 221, 20)):
            bar("health", "", value)
        for value in (13, 27, 40, 51, 60, 73, 100, 120, 140, 160, 180, 200, 220):
            bar("absorbing", "", value)
        for blink_value in (27, 51, 73):
            bar("health", "", blink_value, True)
        for effect in EFFECTS:
            for value in (13, 27, 40, 47):
                bar("health", effect, value)
            for value in (13, 27, 40):
                bar("absorbing", effect, value)
        rows = (len(bars) + 2) // 3
        sheet = Image.new("RGB", (3 * 650, rows * 70), (70, 92, 70))
        pen = ImageDraw.Draw(sheet)
        for i, (label, image) in enumerate(bars):
            x, y = i // rows * 650, i % rows * 70
            big = image.resize((image.width * scale, image.height * scale), Image.NEAREST)
            sheet.paste(big, (x + 150, y), big)
            pen.text((x + 4, y + 26), label, fill="white")
        sheet.save(out)


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--preview", metavar="OUT.png", help="only draw the bars to this file")
    options = parser.parse_args()
    generator = Generator()
    generator.run()
    if options.preview:
        generator.preview(options.preview)
    else:
        generator.save()
