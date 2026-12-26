"""Generates the wheel icons "whistle" (music note) and "stay" (open hand) and the two second whistle
sound of pipinha_curiosfix. Needs Pillow and ffmpeg.
Usage: python3 tools/pack_tools/pet_wheel_assets/gen_pet_wheel_assets.py"""
import array
import math
import random
import subprocess
import tempfile
import wave
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parents[3] / "custom-mods/pipinha_curiosfix/res/assets/pipinha_curiosfix"
OUTLINE = (31, 21, 26, 255)
RATE = 44100
SECONDS = 2.0


def cells(*rects):
    return {(x, y) for x0, y0, x1, y1 in rects for x in range(x0, x1 + 1) for y in range(y0, y1 + 1)}


def icon(name, body, light, dark, colors):
    """Shaded body plus a dark outline around it, closed on every side."""
    image = Image.new("RGBA", (16, 16))
    for x, y in body:
        assert 1 <= x <= 14 and 1 <= y <= 14, "no room for the outline: %s" % ((x, y),)
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (x + dx, y + dy) not in body:
                image.putpixel((x + dx, y + dy), OUTLINE)
    for cell in body:
        image.putpixel(cell, colors[0] if cell in light else colors[2] if cell in dark else colors[1])
    image.save(ASSETS / "textures/gui/wheel" / (name + ".png"))


def hand():
    body = cells((4, 3, 5, 8), (7, 1, 8, 8), (10, 2, 11, 8), (13, 5, 14, 9), (1, 7, 2, 9), (1, 10, 3, 10), (2, 11, 3, 11),
                 (4, 9, 14, 11), (3, 12, 13, 12), (5, 13, 12, 13), (6, 14, 11, 14))
    light = cells((4, 3, 4, 8), (7, 1, 7, 8), (10, 2, 10, 8), (13, 5, 13, 8), (1, 7, 1, 9))
    dark = cells((13, 10, 14, 11), (11, 12, 13, 12), (9, 13, 12, 13), (7, 14, 11, 14))
    icon("stay", body, light, dark, ((255, 224, 189, 255), (240, 184, 136, 255), (198, 138, 92, 255)))


def note():
    body = cells((4, 10, 7, 13), (3, 11, 3, 13), (5, 14, 6, 14), (8, 1, 9, 12), (10, 2, 10, 5), (11, 3, 11, 6),
                 (12, 4, 12, 7), (13, 6, 13, 9))
    light = cells((8, 1, 8, 9), (4, 10, 5, 11), (10, 2, 10, 2), (11, 3, 11, 3))
    dark = cells((6, 13, 7, 13), (5, 14, 6, 14), (9, 9, 9, 12), (12, 7, 12, 7), (13, 8, 13, 9))
    icon("whistle", body, light, dark, ((255, 240, 150, 255), (246, 196, 60, 255), (190, 134, 14, 255)))


def glide(points, t):
    for (t0, v0), (t1, v1) in zip(points, points[1:]):
        if t <= t1:
            k = max(0.0, (t - t0) / (t1 - t0))
            return v0 + (v1 - v0) * (k * k * (3 - 2 * k))
    return points[-1][1]


def whistle():
    """A calling whistle: a short rising note, then a long one that rises and falls away."""
    pitch = [(0.0, 1150), (0.45, 1950), (0.62, 1500), (0.95, 2250), (1.35, 2200), (2.0, 1250)]
    volume = [(0.0, 0), (0.05, 0.8), (0.42, 0.75), (0.52, 0), (0.6, 0), (0.7, 0.95), (1.4, 0.85), (1.97, 0), (2.0, 0)]
    rng = random.Random(7)
    samples = array.array("h")
    phase = breath = 0.0
    for i in range(int(RATE * SECONDS)):
        t = i / RATE
        frequency = glide(pitch, t) * (1 + 0.006 * math.sin(2 * math.pi * 5.5 * t))
        phase += 2 * math.pi * frequency / RATE
        breath += 0.35 * (rng.uniform(-1, 1) - breath)
        tone = math.sin(phase) + 0.07 * math.sin(2 * phase) + 0.12 * breath
        samples.append(int(32767 * 0.7 * glide(volume, t) * tone / 1.19))
    target = ASSETS / "sounds/whistle.ogg"
    target.parent.mkdir(exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav") as raw:
        with wave.open(raw.name, "wb") as out:
            out.setnchannels(1)
            out.setsampwidth(2)
            out.setframerate(RATE)
            out.writeframes(samples.tobytes())
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", raw.name, "-c:a", "libvorbis", "-q:a", "4", str(target)], check=True)


hand()
note()
whistle()
