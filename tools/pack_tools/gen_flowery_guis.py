"""Restyle the vanilla-gray mod GUIs with the look of the Overgrown Flowery GUI pack.

The pack covers the vanilla screens and a few mods. Every other mod screen that still uses the
vanilla gray panel is converted here: white panel, cream and brown frame, beige slots, vines
around the slot grids and lavender next to the player inventory. The layout never changes, only
the colors and the decoration on free pixels.

Skipped: textures already shipped by an active resource pack (Immersive Interfaces, the flowery
packs, Create Style for Refined Storage), everything from Curios, and screens with their own art.

The files go to kubejs/assets, which loads above the mod jars and below the resource packs.
Rerun after updating the pack or adding a mod with a gray screen.

Usage: python3 -I tools/pack_tools/gen_flowery_guis.py [--only SUBSTR] [--out DIR] [--list]
"""
import argparse
import glob
import io
import json
import os
import zipfile
from collections import Counter, deque
from concurrent.futures import ProcessPoolExecutor

from PIL import Image

INSTANCE = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
KUBEJS = os.path.join(INSTANCE, "kubejs")
PACKS = os.path.join(INSTANCE, "resourcepacks")
PACK_LIST = os.path.join(INSTANCE, "config", "resourcepackoverrides.json")
FLOWERY = os.path.join(PACKS, "Overgrown Flowery GUI.zip")
CONTAINER = "assets/minecraft/textures/gui/container/"

# Share of the opaque pixels that must be the vanilla panel gray.
MIN_PANEL_SHARE = 0.12
# Curios belongs to another change; the others draw brass screens in the Create style, with their own art.
SKIP_NAMESPACES = {"curios", "create", "createrailwaysnavigator", "let_it_walk", "mechanicals", "numismatics", "railways"}
KEEP_FILES = {"create/textures/gui/player_inventory.png", "mechanicals/textures/gui/player_inventory.png"}
# Book illustrations, a minigame, a transparency pattern and screens that follow another style.
SKIP_FILES = {
    "botania/textures/gui/entries/baubles.png",
    "botania/textures/gui/entries/trinkets.png",
    "portable_blueprints/textures/gui/projecte_gui.png",
    "refinedstorage/textures/gui/tenth_anniversary.png",
    "refurbished_furniture/textures/gui/program/paddle_ball.png",
    "zetter/textures/gui/easel/checker.png",
}
# Loose white pieces that are drawings (camera parts, film, health bars), not progress arrows.
WHITE_PIECES = {
    "exposure/textures/gui/camera_attachments.png",
    "exposure/textures/gui/film_frame_inspect.png",
    "exposure/textures/gui/jei/photograph_stacking.png",
    "legendarysurvivaloverhaul/textures/gui/body_health_screen.png",
}
# Button sprites of the storage terminals: no panel gray, recolored like the pack buttons.
BUTTONS = "assets/toms_storage/textures/gui/sprites/widget/"

PANEL, SHADE, FILL, DARK, WHITE, BLACK = 198, 85, 139, 55, 255, 0


def rgb(value):
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4))


OUTLINE, CLAY, CREAM, LINE = rgb("684847"), rgb("c4a993"), rgb("fff8e2"), rgb("b69b8a")
PAPER, SLOT, SLOT_SHADE = rgb("fffdfc"), rgb("e9d7c1"), rgb("d5bda9")
PETAL = rgb("cd8eb8")
BASE = {OUTLINE, CLAY, CREAM, LINE, PAPER, SLOT, SLOT_SHADE}
# Vanilla stonecutter lists and anvil text fields, paired with the pack version of the same sprites.
OLIVE = {rgb(k): rgb(v) for k, v in {
    "a09172": "e9d7c1", "e0ca9f": "fff8e2", "544c3b": "d5bda9", "51493a": "d5bda9", "6b614c": "e9d7c1",
    "211d17": "c4a993", "6e6552": "c4a993", "7e745d": "d5bda9", "5c533e": "b69b8a", "4e4737": "684847", "6d634d": "684847", "29251c": "684847"}.items()}
FIELD, FIELD_FILL = rgb("816160"), rgb("a09172")
# Warm grays used as slot fill by the Let's Do mods.
TINTED = {rgb("877f7a"): FILL, rgb("807773"): 119, rgb("57514f"): SHADE}
# Tinted outlines that play the part of the vanilla black; the same color inside the art is left alone.
SOFT_BLACK = {rgb("0e0705"), rgb("060402")}
BUTTON_RAMP = [(0, rgb("5a3a39")), (55, rgb("8e7168")), (139, LINE), (195, rgb("dac9b5")), (255, CREAM)]
HOVER_RAMP = [(0, rgb("833c6c")), (62, rgb("b46e9e")), (138, PETAL), (200, rgb("ebbcdd")), (255, CREAM)]
FRAME = {1: OUTLINE, 2: CLAY, 3: CREAM, 4: LINE}
RAMP = [(0, OUTLINE), (55, rgb("95766a")), (85, LINE), (139, SLOT_SHADE), (198, PAPER), (255, CREAM)]
SIDES = ((1, 0), (-1, 0), (0, 1), (0, -1))


def snap(level):
    """Mods redraw the vanilla shades slightly off; pull them back to the exact value."""
    for value, low, high in ((DARK, 49, 66), (SHADE, 83, 86), (FILL, 138, 142), (PANEL, 197, 200), (WHITE, 215, 255)):
        if low <= level <= high:
            return value
    return level


def ramp(level, stops=RAMP):
    for (low, a), (high, b) in zip(stops, stops[1:]):
        if level <= high:
            t = (level - low) / (high - low)
            return tuple(round(x + (y - x) * t) for x, y in zip(a, b))
    return CREAM


def load_decor(name, box):
    """Vine and flower pixels of a pack screen, relative to the top left slot of the grid."""
    image = Image.open(io.BytesIO(zipfile.ZipFile(FLOWERY).read(CONTAINER + name))).convert("RGBA")
    left, top, right, bottom, slot_x, slot_y = box
    decor = {}
    for y in range(top, bottom):
        for x in range(left, right):
            r, g, b, a = image.getpixel((x, y))
            if a and (r, g, b) not in BASE:
                decor[(x - slot_x, y - slot_y)] = (r, g, b)
    return decor


def components(pixels, accept):
    """4-connected groups of the pixels accepted by the predicate."""
    seen, groups = set(), []
    for start in pixels:
        if start in seen or not accept(start):
            continue
        group, queue = [], deque([start])
        seen.add(start)
        while queue:
            x, y = queue.popleft()
            group.append((x, y))
            for dx, dy in SIDES:
                point = (x + dx, y + dy)
                if point in pixels and point not in seen and accept(point):
                    seen.add(point)
                    queue.append(point)
        groups.append(group)
    return groups


def framed_panel(region, gray, claimed):
    """Outer edge distance (1 to 4) for the pixels of a panel with the vanilla black outline, or None."""
    inside = set(region)
    panel = inside | {(x + dx, y + dy) for x, y in region for dx, dy in SIDES
                      if gray.get((x + dx, y + dy)) == BLACK and (x + dx, y + dy) not in claimed}
    left, right = min(p[0] for p in panel) - 1, max(p[0] for p in panel) + 1
    top, bottom = min(p[1] for p in panel) - 1, max(p[1] for p in panel) + 1
    outside, queue = {(left, top)}, deque([(left, top)])
    while queue:
        x, y = queue.popleft()
        for dx, dy in SIDES:
            point = (x + dx, y + dy)
            if left <= point[0] <= right and top <= point[1] <= bottom and point not in panel and point not in outside:
                outside.add(point)
                queue.append(point)
    border = [p for p in panel if any((p[0] + dx, p[1] + dy) in outside for dx, dy in SIDES)]
    edge = [p for p in border if gray.get(p) == BLACK]
    if len(edge) < len(border) * 0.4:
        return None
    depth, queue = {p: 1 for p in edge}, deque(edge)
    while queue:
        x, y = queue.popleft()
        if depth[(x, y)] == 4:
            continue
        for dx, dy in SIDES:
            point = (x + dx, y + dy)
            if point in inside and point not in depth:
                depth[point] = depth[(x, y)] + 1
                queue.append(point)
    rounded = dict(depth)
    for (x, y), value in depth.items():
        if value >= 3 and any(depth.get((x + dx, y)) == value - 1 for dx in (1, -1)) \
                and any(depth.get((x, y + dy)) == value - 1 for dy in (1, -1)):
            rounded[(x, y)] = value - 1
    return rounded


def find_slots(gray):
    slots = set()
    for (x, y), level in gray.items():
        if level == DARK and all(gray.get((x + i, y)) == DARK and gray.get((x, y + i)) == DARK for i in (1, 8, 16)) \
                and all(gray.get((x + 17, y + i)) == WHITE and gray.get((x + i, y + 17)) == WHITE for i in (1, 8, 17)):
            slots.add((x, y))
    return slots


def find_grids(slots):
    """(x, y, rows) of every block of nine slots per row."""
    rows = {(x, y) for x, y in slots
            if (x - 18, y) not in slots and (x + 162, y) not in slots
            and all((x + 18 * i, y) in slots for i in range(9))}
    grids = []
    for x, y in sorted(rows):
        if (x, y - 18) in rows:
            continue
        count = 1
        while (x, y + 18 * count) in rows:
            count += 1
        grids.append((x, y, count))
    return grids


def ring(decor, rows):
    """Vines of the six row chest cut down (or repeated) to the given number of rows."""
    result, height = {}, rows * 18
    for (x, y), color in decor.items():
        if y < 9:
            result[(x, y)] = color
        elif y >= 99:
            result[(x, y - 108 + height)] = color
        else:
            for offset in range(y, height - 9, 90):
                result[(x, offset)] = color
    return result


def restyle(image, chest_decor, inventory_decor, plant_decor, bare_decor, pink=True):
    image = image.convert("RGBA")
    width, height = image.size
    source = image.load()
    pixels, gray, olive, out, soft = {}, {}, {}, {}, set()
    for y in range(height):
        for x in range(width):
            r, g, b, a = source[x, y]
            if a:
                pixels[(x, y)] = a
                if (r, g, b) in TINTED:
                    gray[(x, y)] = TINTED[(r, g, b)]
                elif (r, g, b) in SOFT_BLACK:
                    gray[(x, y)] = BLACK
                    soft.add((x, y))
                elif max(r, g, b) - min(r, g, b) <= 8:
                    gray[(x, y)] = snap(round((r + g + b) / 3))
                elif (r, g, b) in OLIVE:
                    olive[(x, y)] = (r, g, b)

    for group in components(olive, lambda p: True):
        wide = max(p[0] for p in group) - min(p[0] for p in group) > 30
        low = max(p[1] for p in group) - min(p[1] for p in group) <= 18
        field = wide and low and any(olive[p] == FIELD_FILL for p in group)
        for p in group:
            out[p] = (FIELD if olive[p] == FIELD_FILL else OUTLINE) if field else OLIVE[olive[p]]

    depth, petals, free = {}, set(), set()
    # Biggest first: a loose piece that touches the panel must not reuse its outline.
    for region in sorted(components(pixels, lambda p: gray.get(p) != BLACK), key=len, reverse=True):
        found = framed_panel(region, gray, depth) if any(gray.get(p) == PANEL for p in region) else None
        if found:
            depth.update(found)
        elif pink:
            # Loose pieces: progress arrows and bars, drawn white over the panel.
            petals.update(p for p in region if gray.get(p) == WHITE)

    boxes = components(gray, lambda p: gray[p] in (DARK, SHADE, FILL, WHITE) and depth.get(p, 9) > 3)
    sunken, filled = set(), set()
    for box in boxes:
        levels = {gray[p] for p in box}
        if FILL in levels and levels & {DARK, SHADE}:
            sunken.update(box)
            # An outlined arrow painted mostly white is the full state of a progress arrow.
            white = [p for p in box if p in petals]
            if len(white) > sum(gray[p] == FILL for p in box):
                filled.update(white)
    fills = {}
    for fill in components(gray, lambda p: gray[p] == FILL and p in sunken):
        w = max(p[0] for p in fill) - min(p[0] for p in fill) + 1
        h = max(p[1] for p in fill) - min(p[1] for p in fill) + 1
        if w > 28 and h <= 16:
            color = LINE
        elif w > 28 or h > 28:
            color = SLOT_SHADE
        else:
            color = SLOT
        fills.update(dict.fromkeys(fill, color))

    for point, level in gray.items():
        if point in soft and point not in depth:
            continue
        if point in filled:
            out[point] = PETAL
        elif point in sunken:
            out[point] = fills.get(point) or (CREAM if level == WHITE else SLOT_SHADE)
        elif depth.get(point, 9) <= 4:
            out[point] = FRAME[depth[point]]
        elif point in petals:
            out[point] = PETAL
        elif level == PANEL and any((point[0] + dx, point[1] + dy) in sunken for dx, dy in SIDES):
            out[point] = LINE
        else:
            out[point] = ramp(level)
            if level == PANEL:
                free.add(point)

    open_pixels = free | {p for p in sunken} | {p for p, c in out.items() if c == LINE and depth.get(p, 4) == 4}

    def paint(decor, x, y, allowed):
        for (dx, dy), color in decor.items():
            if (x + dx, y + dy) in allowed:
                out[(x + dx, y + dy)] = color

    grids = find_grids(find_slots(gray))
    hotbars = {(x, y) for x, y, rows in grids if rows == 1}
    for x, y, rows in grids:
        if rows == 3 and (x, y + 58) in hotbars:
            if all((x + dx, y + dy) in free for dx, dy in plant_decor if dy < -4):
                paint(inventory_decor, x, y, open_pixels)
                paint(plant_decor, x, y, open_pixels)
            else:
                paint(bare_decor, x, y, open_pixels)
        elif rows >= 2:
            paint(ring(chest_decor, rows), x, y, open_pixels)

    result = image.copy()
    target = result.load()
    for point, color in out.items():
        target[point] = color + (pixels[point],)
    return result


def restyle_button(image):
    """Gray buttons get the clay shades of the pack, blue (hovered or selected) ones its pink."""
    image = image.convert("RGBA")
    data = image.load()
    for y in range(image.height):
        for x in range(image.width):
            r, g, b, a = data[x, y]
            blue = b - r > 8
            level = (max(r, g, b) + min(r, g, b)) // 2
            # Pure cyan (selected border) and pure blue (hovered cross) must stand out from the fill.
            accent = r < 60 and b > 200 and (g > 200 or g < 100)
            color = HOVER_RAMP[0][1] if accent else ramp(level, HOVER_RAMP if blue else BUTTON_RAMP)
            data[x, y] = color + (a,)
    return image


def find_targets():
    """GUI textures of each mod jar that no active resource pack replaces."""
    with open(PACK_LIST, encoding="utf-8") as handle:
        packs = [p[5:] for p in json.load(handle)["default_packs"] if p.startswith("file/")]
    covered = set()
    for pack in packs:
        covered.update(zipfile.ZipFile(os.path.join(PACKS, pack)).namelist())
    targets, seen = {}, set()
    for jar in sorted(glob.glob(os.path.join(INSTANCE, "mods", "*.jar"))):
        archive = zipfile.ZipFile(jar)
        for name in archive.namelist():
            parts = name.split("/")
            if parts[0] != "assets" or not name.endswith(".png") or "/textures/gui" not in name:
                continue
            if name in covered or name in seen or name[7:] in SKIP_FILES:
                continue
            if parts[1] in SKIP_NAMESPACES and name[7:] not in KEEP_FILES:
                continue
            seen.add(name)
            targets.setdefault(jar, []).append(name)
    return targets


def is_gray_panel(image):
    levels = Counter()
    for count, (r, g, b, a) in image.convert("RGBA").getcolors(1 << 24):
        if a:
            levels[(r, g, b)] += count
    total = sum(levels.values())
    return total and levels[(PANEL,) * 3] / total >= MIN_PANEL_SHARE


def convert(job):
    jar, names, out, decors = job
    archive, done = zipfile.ZipFile(jar), []
    for name in names:
        try:
            image = Image.open(io.BytesIO(archive.read(name)))
            button = name.startswith(BUTTONS) and "floating" not in name
            if not button and not is_gray_panel(image):
                continue
        except OSError:
            continue
        if out:
            path = os.path.join(out, name)
            os.makedirs(os.path.dirname(path), exist_ok=True)
            result = restyle_button(image) if button else restyle(image, *decors, pink=name[7:] not in WHITE_PIECES)
            result.save(path, optimize=True)
            # The game ignores metadata from packs below the texture, so the nine-slice data goes along.
            if name + ".mcmeta" in archive.namelist():
                with open(path + ".mcmeta", "wb") as handle:
                    handle.write(archive.read(name + ".mcmeta"))
        done.append(name)
    return done


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--only", default="", help="only textures whose path contains this text")
    parser.add_argument("--out", default=KUBEJS, help="folder that receives assets/")
    parser.add_argument("--list", action="store_true", help="only list the textures")
    args = parser.parse_args()

    chest = load_decor("generic_54.png", (3, 11, 173, 130, 7, 17))
    inventory = load_decor("crafting_table.png", (3, 78, 173, 163, 7, 83))
    everything = load_decor("crafting_table.png", (3, 50, 173, 85, 7, 83))
    plant = {p: c for p, c in everything.items() if p[0] > 125}
    inventory = {p: c for p, c in inventory.items() if p not in plant or p[1] >= -4}
    # Where the lavender does not fit, the top edge gets the plain vines of the chest.
    bare = {p: c for p, c in inventory.items() if p[1] >= 0}
    bare.update((p, c) for p, c in chest.items() if p[1] < 0)
    decors = (chest, inventory, plant, bare)

    out = None if args.list else args.out
    jobs = [(jar, [n for n in names if args.only in n], out, decors) for jar, names in find_targets().items()]
    with ProcessPoolExecutor() as pool:
        done = [name for names in pool.map(convert, jobs) for name in names]
    print("\n".join(done) if args.list else f"{len(done)} textures written to {out}")


if __name__ == "__main__":
    main()
