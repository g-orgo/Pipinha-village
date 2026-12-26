#!/usr/bin/env python3
"""Punchy versions of the 12 Quark chat emotes, for the Punchy! Moves emote menu.

Writes to kubejs/assets/punchy_moves:
  compat/pipinha_emotes.json                 menu entries, listed after the ones of the resource pack
  animations/pipinha/emotes.animation.json   the clips, baked at 24 fps
The chat buttons play the same clips through pipinha_eating (package emote).

Usage: python3 -I tools/pack_tools/gen_chat_emotes.py [--preview DIR]   (the preview needs Pillow)

Channels (degrees and pixels; every pose is added on top of the idle one):
  w = torso around the hip, h = head, r/l = right/left arm, R/L = right/left leg, o = whole body
  x y z = rotation, X Y Z = offset (Y up, Z back). +wx leans forward, +hx looks down, -rx raises the arm
  forward, +rz and -lz open the arms (the other way round once they are above the head), -ry and +ly bring the hands together, hy > 0 looks to the player's right.
"""
import json
import math
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "kubejs/assets/punchy_moves"
FPS = 24
BONES = {"o": "root", "h": "head", "r": "right_arm", "l": "left_arm", "R": "right_leg", "L": "left_leg"}


def back(t):
    return 1 + 2.7 * (t - 1) ** 3 + 1.7 * (t - 1) ** 2


EASE = {
    "s": lambda t: t * t * (3 - 2 * t),     # soft
    "i": lambda t: t ** 3,                  # accelerates into a hit
    "o": lambda t: 1 - (1 - t) ** 3,        # leaves fast, settles
    "b": back,                              # overshoots and settles
}


class Emote:
    def __init__(self, name, face, length):
        self.name, self.face, self.length = name, face, length
        self.keys, self.waves = {}, []

    def k(self, channel, *keys):
        """Keys as (time, value[, ease]); the ease shapes the way into that key. Starts at 0."""
        self.keys[channel] = [(0, 0, "s")] + [(*key, "s")[:3] for key in keys]
        return self

    def wave(self, channel, start, end, hertz, amount, phase=0.0, decay=0.0):
        """Oscillation added on top of the keys, faded at both ends."""
        self.waves.append((channel, start, end, hertz, amount, phase, decay))
        return self

    def value(self, channel, time):
        total = 0.0
        keys = self.keys.get(channel)
        if keys:
            total = keys[-1][1]
            for (t0, v0, _), (t1, v1, ease) in zip(keys, keys[1:]):
                if time < t1:
                    total = v0 + (v1 - v0) * EASE[ease](max(0.0, (time - t0) / (t1 - t0)))
                    break
        for name, start, end, hertz, amount, phase, decay in self.waves:
            if name == channel and start < time < end:
                fade = min(1.0, (time - start) / 0.08, (end - time) / 0.12)
                total += amount * fade * math.exp(-decay * (time - start)) * math.sin(math.tau * (hertz * (time - start) + phase))
        return total

    def pose(self, time):
        def vec(part, axes):
            return [self.value(part + axis, time) for axis in axes]
        out = {bone: (vec(part, "xyz"), vec(part, "XYZ")) for part, bone in BONES.items()}
        # The game turns the virtual waist around the neck; move it so that the hip stays in place.
        turn, move = vec("w", "xyz"), vec("w", "XYZ")
        hip = rotate(turn, (0, 12, 0))
        out["waist"] = (turn, [move[0] - hip[0], move[1] - (12 - hip[1]), move[2] - hip[2]])
        return out


def rotate(degrees, point):
    """Same order as the game: X, then Y, then Z."""
    x, y, z = point
    a, b, c = (math.radians(d) for d in degrees)
    y, z = y * math.cos(a) - z * math.sin(a), y * math.sin(a) + z * math.cos(a)
    x, z = x * math.cos(b) + z * math.sin(b), -x * math.sin(b) + z * math.cos(b)
    x, y = x * math.cos(c) - y * math.sin(c), x * math.sin(c) + y * math.cos(c)
    return x, y, z


def bake(emote):
    frames = round(emote.length * FPS)
    poses = [emote.pose(i / FPS) for i in range(frames + 1)]
    bones = {}
    for bone in poses[0]:
        tracks = {}
        for index, kind in enumerate(("rotation", "position")):
            rows = [[round(v, 2) + 0.0 for v in pose[bone][index]] for pose in poses]
            if any(any(row) for row in rows):
                tracks[kind] = {str(round(i / FPS, 4)): row for i, row in enumerate(rows)}
        if tracks:
            bones[bone] = tracks
    return {"animation_length": round(frames / FPS, 4), "bones": bones}


def main():
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    from chat_emotes_moves import EMOTES
    entries = [{"id": "quark_" + e.name, "display_name": e.name.capitalize(),
                "animation": "pipinha_emote_" + e.name, "face": e.face} for e in EMOTES]
    clips = {"pipinha_emote_" + e.name: bake(e) for e in EMOTES}
    files = {
        "compat/pipinha_emotes.json": json.dumps({"format_version": 2, "emotes": {"entries": entries}}, indent=2),
        "animations/pipinha/emotes.animation.json":
            json.dumps({"format_version": "1.8.0", "animations": clips}, separators=(",", ":")),
    }
    for name, text in files.items():
        path = OUT / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text + "\n", encoding="utf-8")
        print(path.relative_to(ROOT), len(text))
    if "--preview" in sys.argv:
        from chat_emotes_preview import render
        render(EMOTES, Path(sys.argv[sys.argv.index("--preview") + 1]))


if __name__ == "__main__":
    # The moves module imports this file by name; share the same classes with it.
    sys.modules["gen_chat_emotes"] = sys.modules["__main__"]
    main()
