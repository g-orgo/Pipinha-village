"""Contact sheets of the chat emotes outside the game (used by gen_chat_emotes.py --preview)."""
from PIL import Image, ImageDraw

from gen_chat_emotes import rotate

# bone: pivot, box min, box max, color (vanilla player model, Y down, front at -Z)
PARTS = {
    "head": ((0, 0, 0), (-4, -8, -4), (4, 0, 4), (232, 184, 140)),
    "body": ((0, 0, 0), (-4, 0, -2), (4, 12, 2), (60, 160, 160)),
    "right_arm": ((-5, 2, 0), (-3, -2, -2), (1, 10, 2), (240, 120, 90)),
    "left_arm": ((5, 2, 0), (-1, -2, -2), (3, 10, 2), (110, 200, 110)),
    "right_leg": ((-1.9, 12, 0), (-2, 0, -2), (2, 12, 2), (70, 70, 160)),
    "left_leg": ((1.9, 12, 0), (-2, 0, -2), (2, 12, 2), (100, 100, 200)),
}
FACES = [((0, 1, 3, 2), 0.8), ((4, 5, 7, 6), 0.8), ((0, 1, 5, 4), 1.1), ((2, 3, 7, 6), 0.6), ((0, 2, 6, 4), 1.0), ((1, 3, 7, 5), 0.5)]
VIEW = (0, 28, 0)
W, H, SCALE, COLUMNS = 110, 130, 2.6, 10
ZERO = ((0, 0, 0), (0, 0, 0))


def place(point, pose, pivot=(0, 0, 0)):
    x, y, z = rotate(pose[0], point)
    return x + pivot[0] + pose[1][0], y + pivot[1] - pose[1][1], z + pivot[2] + pose[1][2]


def frame(pose):
    image = Image.new("RGB", (W, H), (34, 36, 44))
    draw = ImageDraw.Draw(image)

    def screen(p):
        x, y, z = rotate(VIEW, p)
        return W / 2 + x * SCALE, 38 + (y + z * 0.12) * SCALE, z

    ground = 38 + 24 * SCALE
    draw.line((0, ground, W, ground), fill=(80, 84, 96))
    polygons = []
    for bone, (pivot, low, high, color) in PARTS.items():
        corners = []
        for i in range(8):
            p = tuple((low, high)[(i >> s) & 1][axis] for axis, s in ((0, 2), (1, 1), (2, 0)))
            p = place(p, pose.get(bone, ZERO), pivot)
            if not bone.endswith("leg"):
                p = place(p, pose["waist"])
            corners.append(screen(place(p, pose["root"])))
        for face, light in FACES:
            points = [corners[i] for i in face]
            shade = tuple(min(255, int(c * light)) for c in color)
            if bone == "head" and face == (0, 2, 6, 4):
                shade = (255, 236, 150)
            polygons.append((sum(p[2] for p in points) / 4, [p[:2] for p in points], shade))
    for _, points, shade in sorted(polygons, key=lambda item: -item[0]):
        draw.polygon(points, fill=shade, outline=(20, 20, 24))
    return image


def render(emotes, folder):
    folder.mkdir(parents=True, exist_ok=True)
    for emote in emotes:
        count = COLUMNS * 3
        sheet = Image.new("RGB", (W * COLUMNS, H * 3))
        for i in range(count):
            time = emote.length * i / (count - 1)
            image = frame(emote.pose(time))
            ImageDraw.Draw(image).text((3, 2), f"{emote.name} {time:.2f}", fill=(255, 255, 255))
            sheet.paste(image, (W * (i % COLUMNS), H * (i // COLUMNS)))
        sheet.save(folder / (emote.name + ".png"))
        frames = [frame(emote.pose(i / 24)) for i in range(round(emote.length * 24))]
        frames[0].save(folder / (emote.name + ".gif"), save_all=True, append_images=frames[1:], duration=42, loop=0)
