"""Generate the Punchy Moves rider animations for Pipinha's Village mounts."""
import json
import math
import os
import sys

out_root = sys.argv[1]
STEP = 0.04


def track(length, fn):
    """Sample fn(phase 0..1) -> [x, y, z] into a closed keyframe map."""
    count = max(4, round(length / STEP))
    keys = {}
    for i in range(count + 1):
        t = length * i / count
        p = i / count
        keys[f"{t:.4f}".rstrip("0").rstrip(".") if i else "0.0"] = [round(v, 3) for v in fn(p)]
    return keys


def s(p, k=1.0, off=0.0):
    return math.sin(2 * math.pi * (k * p + off))


def clip(length, bones):
    return {
        "loop": True,
        "animation_length": length,
        "bones": {
            name: {ch: track(length, fn) for ch, fn in chans.items()}
            for name, chans in bones.items()
        },
    }


# Gallop: one rise per stride, rider leans forward and pumps with the reins.
gallop = clip(0.48, {
    "root": {
        "rotation": lambda p: [7 + 3 * s(p, off=0.1), 0, 0],
        "position": lambda p: [0, 0.9 + 0.9 * s(p), 0.5 * s(p, off=0.25)],
    },
    "head": {"rotation": lambda p: [-6 - 2.5 * s(p, off=0.1), 0, 0]},
    "right_arm": {"rotation": lambda p: [7 * s(p, off=0.6), 0, 0]},
    "left_arm": {"rotation": lambda p: [7 * s(p, off=0.6), 0, 0]},
    "right_leg": {"rotation": lambda p: [4 * s(p, off=0.5), 0, 0]},
    "left_leg": {"rotation": lambda p: [4 * s(p, off=0.5), 0, 0]},
})

# Sway: tall, slow mounts (camel, llama, elephant, giraffe) roll side to side.
sway = clip(0.9, {
    "root": {
        "rotation": lambda p: [3 + 1.5 * s(p, 2), 0, 4 * s(p)],
        "position": lambda p: [0.4 * s(p), 0.4 + 0.4 * s(p, 2), 0],
    },
    "head": {"rotation": lambda p: [-2.5 - 1.2 * s(p, 2), 0, -2.5 * s(p)]},
    "right_arm": {"rotation": lambda p: [4 * s(p, 2, 0.3), 0, 0]},
    "left_arm": {"rotation": lambda p: [4 * s(p, 2, 0.3), 0, 0]},
    "right_leg": {"rotation": lambda p: [3 * s(p), 0, 0]},
    "left_leg": {"rotation": lambda p: [-3 * s(p), 0, 0]},
})

# Trot: small, quick mounts (pig, strider, frostbiter, cochineal) bounce lightly.
trot = clip(0.36, {
    "root": {
        "rotation": lambda p: [4 + 2 * s(p, off=0.1), 0, 1.5 * s(p, 0.5)],
        "position": lambda p: [0, 0.5 + 0.5 * s(p), 0],
    },
    "head": {"rotation": lambda p: [-3 - 1.5 * s(p, off=0.1), 0, 0]},
    "right_arm": {"rotation": lambda p: [5 * s(p, off=0.6), 0, 0]},
    "left_arm": {"rotation": lambda p: [5 * s(p, off=0.6), 0, 0]},
    "right_leg": {"rotation": lambda p: [3 * s(p, off=0.5), 0, 0]},
    "left_leg": {"rotation": lambda p: [3 * s(p, off=0.5), 0, 0]},
})

# Seat: static base pose, always on. Punchy Moves resets the vanilla pose first, so
# this repeats the vanilla riding angles; the moving clips are added on top of it.
# The arms also turn inward on Y only, which brings the hands closer at the same height.
ARM_INWARD = 10

seat = {
    "loop": True,
    "animation_length": 1.0,
    "bones": {
        "right_arm": {"rotation": [-36, -ARM_INWARD, 0]},
        "left_arm": {"rotation": [-36, ARM_INWARD, 0]},
        "right_leg": {"rotation": [-81, 18, 4.5]},
        "left_leg": {"rotation": [-81, -18, -4.5]},
    },
}

animations = {
    "format_version": "1.8.0",
    "animations": {
        "pipinha_ride_seat": seat,
        "pipinha_ride_gallop": gallop,
        "pipinha_ride_sway": sway,
        "pipinha_ride_trot": trot,
    },
}

HORSES = [
    "minecraft:horse", "minecraft:donkey", "minecraft:mule",
    "minecraft:skeleton_horse", "minecraft:zombie_horse",
]
TALL = [
    "minecraft:camel", "minecraft:llama", "minecraft:trader_llama",
    "wildernature:elephant", "wildernature:giraffe",
]
SMALL = [
    "minecraft:pig", "minecraft:strider",
    "windswept:frostbiter", "atmospheric:cochineal",
]


# The mod compares the full 3D speed and starts blending at 65% of the threshold. A mount
# standing on the ground still reports 0.0784 of gravity, so 65% must stay above that.
MOVING_SPEED = 0.122


def rule(entities, moving, bank, tilt):
    return {
        "entities": entities,
        "pose": "pipinha_ride_seat",
        "moving": moving,
        "speed_threshold": MOVING_SPEED,
        "dynamics": {
            "bank_degrees": bank,
            "bank_sensitivity": 1.2,
            "vertical_tilt_degrees": tilt,
            "vertical_sensitivity": 4,
            "response": 5,
        },
    }


compat = {
    "format_version": 2,
    "defaults": {
        "animations": {
            "passenger_state": [
                rule(HORSES, "pipinha_ride_gallop", 10, 8),
                rule(TALL, "pipinha_ride_sway", 6, 5),
                rule(SMALL, "pipinha_ride_trot", 6, 6),
            ]
        }
    },
}

for rel, data in (
    ("animations/pipinha_riding.animation.json", animations),
    ("compat/pipinha_riding.json", compat),
):
    path = os.path.join(out_root, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as handle:
        json.dump(data, handle, indent=1)
        handle.write("\n")
    print(path, os.path.getsize(path))
