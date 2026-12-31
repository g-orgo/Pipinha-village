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


# Seat: static base pose, always on. Punchy Moves resets the vanilla pose first, so
# this repeats the vanilla riding angles; the moving clips are added on top of it.
# The arms also turn inward on Y only, which brings the hands closer at the same height.
ARM_INWARD = 10
SEAT_ARM = -36

seat = {
    "loop": True,
    "animation_length": 1.0,
    "bones": {
        "right_arm": {"rotation": [SEAT_ARM, -ARM_INWARD, 0]},
        "left_arm": {"rotation": [SEAT_ARM, ARM_INWARD, 0]},
        "right_leg": {"rotation": [-81, 18, 4.5]},
        "left_leg": {"rotation": [-81, -18, -4.5]},
    },
}

HIP = 12         # height of the hip below the neck, where the body and head pivot
SHOULDER = (5, 2)
PALM = 9         # from the shoulder joint to the middle of the hand


def rider(lean, roll, rise, hands, nod, grip):
    """Bones of a rider whose torso bends at the hip, so the legs stay on the mount.

    Every argument is fn(phase). lean and roll in degrees; rise = pixels off the saddle;
    hands = (half gap, height below the neck, distance ahead of the hip) of the reins, in
    pixels; nod = degrees of the head; grip = degrees of the thighs. The arms are aimed at the
    reins from wherever the lean leaves the shoulders, and the seat pose is taken off the
    result because the game adds both.
    """
    def torso(p, x, up):
        """Where a point of the straight torso goes: x to the side, up from the hip."""
        a, c = math.radians(lean(p)), math.radians(roll(p))
        y, z = -up * math.cos(a), -up * math.sin(a)
        return x * math.cos(c) - y * math.sin(c), HIP + x * math.sin(c) + y * math.cos(c) - rise(p), z

    def neck(p):
        x, y, z = torso(p, 0, HIP)
        return [x, -y, z]

    def shoulder(side):
        def move(p):
            x, y, z = torso(p, side * SHOULDER[0], HIP - SHOULDER[1])
            return [x - side * SHOULDER[0], SHOULDER[1] - y, z]
        return move

    def arm(side):
        def turn(p):
            x, y, z = torso(p, side * SHOULDER[0], HIP - SHOULDER[1])
            gap, height, ahead = hands(p)
            dx, dy, dz = side * gap - x, height - y, -ahead - z
            yaw = 0.0
            for _ in range(4):  # the hand is a pixel to the outside of the joint
                yaw = math.atan2(-(dx - side * math.cos(yaw)), -(dz + side * math.sin(yaw)))
            pitch = -math.atan2(math.hypot(dx - side * math.cos(yaw), dz + side * math.sin(yaw)), dy)
            return [math.degrees(pitch) - SEAT_ARM, math.degrees(yaw) - side * ARM_INWARD, 0]
        return turn

    legs = {"rotation": lambda p: [grip(p), 0, 0], "position": lambda p: [0, rise(p), 0]}
    return {
        "body": {"rotation": lambda p: [lean(p), 0, roll(p)], "position": neck},
        "head": {"rotation": lambda p: [nod(p), 0, roll(p) * -0.5], "position": neck},
        "right_arm": {"rotation": arm(-1), "position": shoulder(-1)},
        "left_arm": {"rotation": arm(1), "position": shoulder(1)},
        "right_leg": legs,
        "left_leg": legs,
    }


# Gallop: one rise per stride. The rider stays bent over the neck of the horse with the hands
# together on the reins, which follow the neck a quarter of a stride after the body.
gallop = clip(0.48, rider(
    lean=lambda p: 24 + 4 * s(p, off=0.1),
    roll=lambda p: 0,
    rise=lambda p: 0.9 + 0.9 * s(p),
    hands=lambda p: (2.4, 8.4 - 0.7 * s(p, off=0.75), 10.6 + 1.3 * s(p, off=0.85)),
    nod=lambda p: 4 - 2.5 * s(p),
    grip=lambda p: 4 * s(p, off=0.5),
))

# Sway: tall, slow mounts (camel, llama, elephant, giraffe) roll side to side.
sway = clip(0.9, rider(
    lean=lambda p: 11 + 2 * s(p, 2),
    roll=lambda p: 4 * s(p),
    rise=lambda p: 0.4 + 0.4 * s(p, 2),
    hands=lambda p: (2.8, 8.6 - 0.3 * s(p, 2, 0.8), 8.8 + 0.6 * s(p, 2, 0.85)),
    nod=lambda p: 2 - 1.5 * s(p, 2),
    grip=lambda p: 2 * s(p, 2, 0.5),
))

# Trot: small, quick mounts (pig, strider, frostbiter, cochineal) bounce lightly.
trot = clip(0.36, rider(
    lean=lambda p: 15 + 2.5 * s(p, off=0.1),
    roll=lambda p: 0,
    rise=lambda p: 0.5 + 0.5 * s(p),
    hands=lambda p: (2.6, 8.5 - 0.5 * s(p, off=0.75), 9.4 + 0.7 * s(p, off=0.85)),
    nod=lambda p: 3 - 1.5 * s(p),
    grip=lambda p: 3 * s(p, off=0.5),
))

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
