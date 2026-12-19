#!/usr/bin/env python3
"""Generates the straight sword animations and moveset from one table, so timings cannot drift.

Run from the project root:  python3 tools/generate_animations.py
Angles are degrees. Animation ticks are game ticks.
"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources"
AXES = ("pitch", "yaw", "roll")
def pose(right, left, torso, right_leg=(0, 0, 0), left_leg=(0, 0, 0)):
    return {"rightArm": right, "leftArm": left, "torso": torso,
            "rightLeg": right_leg, "leftLeg": left_leg}


# Attacks start and end on the idle stance, so they blend out of and into it.
REST = pose((-30, 12, 8), (-12, -8, -12), (0, 14, 0), (-8, 6, 2), (10, -6, -2))


def looping(name, length, keys):
    """keys: (tick, {part: angles}). The first and last pose must match for a clean loop."""
    moves = [{"tick": t, "easing": "INOUTSINE", part: dict(zip(AXES, angles))}
             for t, p in keys for part, angles in p.items()]
    return {"version": 3, "name": name,
            "emote": {"beginTick": 0, "endTick": length, "stopTick": length + 1,
                      "isLoop": True, "returnTick": 0, "degrees": True, "moves": moves}}


def upper(right, left, torso):
    """Walk and run leave the legs unkeyed, so vanilla leg movement still plays."""
    return {"rightArm": right, "leftArm": left, "torso": torso}


BREATH = pose((-34, 12, 10), (-15, -8, -15), (2, 14, 0), (-8, 6, 2), (10, -6, -2))
WALK_A = upper((-38, 10, 10), (-22, -5, -12), (3, 12, 0))
WALK_B = upper((-26, 14, 8), (6, -5, -12), (3, 16, 0))
RUN_A = upper((22, 8, 18), (-50, 0, -12), (7, 8, 0))
RUN_B = upper((34, 8, 18), (30, 0, -12), (7, -4, 0))

STANCES = [
    ("sword_idle", 40, [(0, REST), (20, BREATH), (40, REST)]),
    ("sword_walk", 20, [(0, WALK_A), (10, WALK_B), (20, WALK_A)]),
    ("sword_run", 12, [(0, RUN_A), (6, RUN_B), (12, RUN_A)]),
]


def write(name, data):
    path = ROOT / f"assets/soulscombat/player_animations/straight_sword/{name}.json"
    path.write_text(json.dumps(data, indent=1) + "\n")


def animation(name, duration, active_start, active_end, windup, strike, follow):
    keys = [(0, REST, "OUTQUAD"), (active_start, windup, "INCUBIC"),
            ((active_start + active_end) // 2, strike, "LINEAR"),
            (active_end, follow, "OUTQUAD"),
            (active_end + (duration - active_end) // 3, follow, "INOUTSINE"),
            (duration, REST, "INOUTSINE")]
    # In the Emotecraft format a keyframe's easing shapes the segment that STARTS at it.
    moves = [{"tick": t, "easing": easing, part: dict(zip(AXES, angles))}
             for t, p, easing in keys for part, angles in p.items()]
    return {"version": 3, "name": name,
            "emote": {"beginTick": 0, "endTick": duration, "stopTick": duration + 1,
                      "isLoop": False, "degrees": True, "moves": moves}}


def hand_keys(name, duration, keys):
    """Full control: keys are (tick, easing, {part: (pitch, yaw, roll)}). Parts may include rightItem,
    which turns the held blade separately from the arm."""
    moves = [{"tick": t, "easing": easing,
              part: (angles if isinstance(angles, dict) else dict(zip(AXES, angles)))}
             for t, easing, p in keys for part, angles in p.items()]
    return {"version": 3, "name": name,
            "emote": {"beginTick": 0, "endTick": duration, "stopTick": duration + 1,
                      "isLoop": False, "degrees": True, "moves": moves}}


L = (-8, 6, 2); R = (10, -6, -2)   # idle legs
# Diagonal downward cut from the right shoulder into a lunge (reference: Elden Ring straight sword light 1).
LIGHT_1 = [
    (0, "OUTQUAD", {"head": (0, 0, 0), "rightArm": (-30, 12, 8), "leftArm": (-12, -8, -12), "torso": (0, 14, 0),
                    "rightLeg": L, "leftLeg": R, "rightItem": (0, 0, 0)}),
    (3, "INOUTSINE", {"head": (-4, 14, 4), "rightArm": (-120, 55, 20), "leftArm": (-15, -20, -25), "torso": (-6, 30, 0),
                      "rightLeg": (14, 0, 0), "leftLeg": (-12, 0, 0), "rightItem": (-20, 0, 15)}),
    (6, "INQUART", {"head": (-6, 24, 6), "rightArm": (-170, 40, 28), "leftArm": (-5, -35, -40), "torso": (-10, 42, 0),
                    "rightLeg": (22, 0, 0), "leftLeg": (-22, 0, 0), "rightItem": (-40, 0, 25)}),
    (8, "LINEAR", {"head": (10, -6, -4), "rightArm": (-100, -5, 12), "leftArm": (10, -25, -35), "torso": (20, -22, 0),
                   "rightLeg": (32, 0, 0), "leftLeg": (-45, 0, 0), "rightItem": (30, 0, 10)}),
    (9, "OUTQUAD", {"head": (14, -20, -6), "rightArm": (-55, -55, 6), "leftArm": (22, -15, -30), "torso": (30, -38, 0),
                    "rightLeg": (34, 0, 0), "leftLeg": (-48, 0, 0), "rightItem": (38, 0, -10)}),
    (12, "INOUTSINE", {"head": (12, -20, -6), "rightArm": (-45, -60, 6), "leftArm": (24, -15, -30), "torso": (30, -38, 0),
                       "rightLeg": (34, 0, 0), "leftLeg": (-48, 0, 0), "rightItem": (38, 0, -10)}),
    (20, "INOUTSINE", {"head": (0, 0, 0), "rightArm": (-30, 12, 8), "leftArm": (-12, -8, -12), "torso": (0, 14, 0),
                       "rightLeg": L, "leftLeg": R, "rightItem": (0, 0, 0)}),
]
# Each swing holds its follow-through until chainTick, the moment the next swing can start, and only
# then eases back to idle. That way a chained swing starts from where this one ended.
# "body" moves the whole player. x/y/z are blocks (y up, z forward); angles are degrees.
# Body yaw is the opposite way to torso yaw: positive turns the player LEFT.
BODY_1 = {0: {}, 3: {"y": -0.04, "z": -0.02, "pitch": -3, "yaw": -8},
          6: {"y": -0.10, "z": -0.05, "pitch": -6, "yaw": -16},
          8: {"y": -0.18, "z": 0.18, "pitch": 12, "yaw": 6},
          9: {"y": -0.22, "z": 0.28, "pitch": 20, "yaw": 16},
          12: {"y": -0.22, "z": 0.28, "pitch": 20, "yaw": 16},
          20: {}}
for tick, easing, parts in LIGHT_1:
    parts["body"] = dict(BODY_1[tick], **{k: 0 for k in ("x", "y", "z", "pitch", "yaw", "roll")
                                         if k not in BODY_1[tick]})
# A small overshoot after the cut, then settle: the blade follows through instead of stopping dead.
LIGHT_1.insert(5, (10, "INOUTSINE", {
    "rightArm": (-48, -68, 6), "leftArm": (24, -15, -30), "torso": (32, -42, 0), "head": (12, -22, -6),
    "rightLeg": (34, 0, 0), "leftLeg": (-48, 0, 0), "rightItem": (42, 0, -12),
    "body": {"x": 0, "y": -0.23, "z": 0.30, "pitch": 22, "yaw": 20, "roll": 0}}))


def K(tick, easing, arm, left, torso, head, r_leg, l_leg, item, body):
    """One keyframe of every part. body is a dict of x, y, z (blocks) and pitch, yaw, roll (degrees)."""
    full = {k: 0 for k in ("x", "y", "z", "pitch", "yaw", "roll")}
    full.update(body)
    return (tick, easing, {"rightArm": arm, "leftArm": left, "torso": torso, "head": head,
                           "rightLeg": r_leg, "leftLeg": l_leg, "rightItem": item, "body": full})


IDLE = dict(arm=(-30, 12, 8), left=(-12, -8, -12), torso=(0, 14, 0), head=(0, 0, 0),
            r_leg=L, l_leg=R, item=(0, 0, 0), body={})

# Backhand slash, left to right, stepping through with the other leg.
LIGHT_2 = [
    K(0, "OUTQUAD", **IDLE),
    K(3, "INOUTSINE", (-70, -50, -5), (-10, 10, -20), (2, -22, 0), (-3, -10, -3), (-6, 0, 0), (8, 0, 0),
      (-10, 0, -10), {"y": -0.04, "z": -0.02, "yaw": 8}),
    K(5, "INQUART", (-90, -85, -12), (10, 30, -25), (-2, -38, 0), (-4, -26, -4), (-10, 0, 0), (12, 0, 0),
      (-20, 0, -15), {"y": -0.08, "z": -0.04, "pitch": -3, "yaw": 14}),
    K(6, "LINEAR", (-92, -10, -8), (15, 20, -28), (6, -2, 0), (3, 6, 2), (-30, 0, 0), (24, 0, 0),
      (25, 0, 0), {"y": -0.14, "z": 0.12, "pitch": 6}),
    K(8, "OUTQUAD", (-86, 80, -10), (22, 25, -28), (10, 40, 0), (6, 26, 4), (-40, 0, 0), (28, 0, 0),
      (30, 0, 12), {"y": -0.20, "z": 0.22, "pitch": 12, "yaw": -14}),
    K(9, "INOUTSINE", (-84, 88, -10), (22, 28, -28), (10, 46, 0), (6, 30, 4), (-41, 0, 0), (29, 0, 0),
      (32, 0, 14), {"y": -0.21, "z": 0.24, "pitch": 13, "yaw": -18}),
    K(11, "INOUTSINE", (-80, 82, -10), (22, 25, -28), (10, 42, 0), (6, 26, 4), (-40, 0, 0), (28, 0, 0),
      (30, 0, 12), {"y": -0.20, "z": 0.22, "pitch": 12, "yaw": -15}),
    K(19, "INOUTSINE", **IDLE),
]

# Overhead chop with a big forward step: the combo finisher.
LIGHT_3 = [
    K(0, "OUTQUAD", **IDLE),
    K(4, "INOUTSINE", (-110, 20, 15), (-60, -20, -20), (-8, 10, 0), (-8, 4, 0), (8, 0, 0), (-8, 0, 0),
      (-15, 0, 10), {"y": -0.06, "z": -0.04, "pitch": -8}),
    K(8, "INQUART", (-178, 12, 12), (-80, -30, -25), (-18, 10, 0), (-14, 6, 0), (10, 0, 0), (-14, 0, 0),
      (-35, 0, 0), {"y": -0.10, "z": -0.08, "pitch": -14}),
    K(9, "LINEAR", (-105, -4, 0), (-30, -25, -30), (14, -4, 0), (6, -2, 0), (24, 0, 0), (-34, 0, 0),
      (20, 0, 0), {"y": -0.20, "z": 0.16, "pitch": 10}),
    K(11, "OUTQUAD", (-32, -12, 0), (20, -20, -30), (16, -8, 0), (10, -4, 0), (34, 0, 0), (-50, 0, 0),
      (34, 0, 0), {"y": -0.27, "z": 0.34, "pitch": 16}),
    K(12, "INOUTSINE", (-26, -14, 0), (22, -20, -30), (18, -8, 0), (11, -4, 0), (35, 0, 0), (-51, 0, 0),
      (37, 0, 0), {"y": -0.28, "z": 0.36, "pitch": 17}),
    K(16, "INOUTSINE", (-28, -12, 2), (20, -20, -30), (16, -8, 0), (10, -4, 0), (34, 0, 0), (-50, 0, 0),
      (34, 0, 0), {"y": -0.27, "z": 0.34, "pitch": 16}),
    K(22, "INOUTSINE", **IDLE),
]

# Long wind-up, then a heavy slam.
HEAVY = [
    K(0, "OUTQUAD", **IDLE),
    K(6, "INOUTSINE", (-110, 45, 20), (-90, -10, -10), (-8, 24, 0), (-8, 12, 0), (14, 0, 0), (-14, 0, 0),
      (-20, 0, 10), {"y": -0.10, "z": -0.06, "pitch": -10, "yaw": -6}),
    K(13, "INQUART", (-190, 25, 25), (-150, -20, -15), (-22, 20, 0), (-16, 10, 0), (20, 0, 0), (-20, 0, 0),
      (-45, 0, 20), {"y": -0.04, "z": -0.10, "pitch": -18}),
    K(14, "LINEAR", (-100, -5, 0), (-85, 15, 0), (16, -4, 0), (8, -2, 0), (28, 0, 0), (-36, 0, 0),
      (15, 0, 0), {"y": -0.20, "z": 0.20, "pitch": 14}),
    K(16, "OUTQUAD", (-22, -14, 0), (-26, 18, 0), (20, -10, 0), (12, -4, 0), (36, 0, 0), (-52, 0, 0),
      (40, 0, 0), {"y": -0.30, "z": 0.42, "pitch": 22}),
    K(17, "INOUTSINE", (-18, -16, 0), (-22, 18, 0), (21, -10, 0), (13, -4, 0), (37, 0, 0), (-54, 0, 0),
      (42, 0, 0), {"y": -0.32, "z": 0.44, "pitch": 24}),
    K(24, "INOUTSINE", (-20, -14, 0), (-24, 18, 0), (20, -10, 0), (12, -4, 0), (36, 0, 0), (-52, 0, 0),
      (40, 0, 0), {"y": -0.30, "z": 0.42, "pitch": 22}),
    K(31, "INOUTSINE", **IDLE),
]
CUSTOM = {"sword_light_1": LIGHT_1, "sword_light_2": LIGHT_2, "sword_light_3": LIGHT_3, "sword_heavy": HEAVY}


# name, (activeStart, activeEnd, duration, bufferFrom, chainTick), damage, reach, sweep,
# (lungeTick, lungeStrength), knockback, windup, strike, follow-through
ATTACKS = {
    "light": [
        ("sword_light_1", (6, 9, 20, 5, 12), 1.0, 3.0, (70, -60), (6, 0.18), 0.0,
         pose((-95, 75, 20), (-20, 0, -20), (0, 35, 0), (8, 0, 0), (-8, 0, 0)),
         pose((-90, 0, 10), (10, 0, -30), (5, -5, 0), (-15, 0, 0), (15, 0, 0)),
         pose((-75, -60, 0), (25, 0, -30), (8, -35, 0), (-15, 0, 0), (15, 0, 0))),
        ("sword_light_2", (5, 8, 19, 4, 11), 1.05, 3.0, (-70, 60), (5, 0.18), 0.0,
         pose((-85, -65, -10), (15, 0, -25), (0, -35, 0), (-8, 0, 0), (8, 0, 0)),
         pose((-90, 5, -10), (-10, 0, -30), (5, 5, 0), (12, 0, 0), (-12, 0, 0)),
         pose((-80, 75, -10), (-25, 0, -25), (8, 35, 0), (12, 0, 0), (-12, 0, 0))),
        ("sword_light_3", (8, 11, 22, 7, 16), 1.35, 3.3, (-15, 15), (8, 0.35), 0.25,
         pose((-175, 10, 10), (-60, 0, -20), (-15, 15, 0), (15, 0, 0), (-15, 0, 0)),
         pose((-100, -5, 0), (0, 0, -35), (10, -5, 0), (-25, 0, 0), (20, 0, 0)),
         pose((-30, -10, 0), (30, 0, -35), (25, -10, 0), (-30, 0, 0), (25, 0, 0))),
    ],
    "heavy": [
        ("sword_heavy", (13, 16, 31, 12, 24), 1.9, 3.5, (-20, 20), (13, 0.45), 0.6,
         pose((-190, 25, 25), (-150, -20, -15), (-22, 20, 0), (20, 0, 0), (-20, 0, 0)),
         pose((-95, -5, 0), (-85, 15, 0), (15, -5, 0), (-30, 0, 0), (25, 0, 0)),
         pose((-20, -15, 0), (-25, 20, 0), (35, -10, 0), (-35, 0, 0), (30, 0, 0))),
    ],
}


def main():
    moveset = {"itemTag": "soulscombat:straight_swords"}
    for chain, attacks in ATTACKS.items():
        moveset[chain] = []
        for name, timing, damage, reach, sweep, lunge, knockback, *poses in attacks:
            start, end, duration, buffer_from, chain_tick = timing
            if name in CUSTOM:
                write(name, hand_keys(name, duration, CUSTOM[name]))
            else:
                write(name, animation(name, duration, start, end, *poses))
            moveset[chain].append({
                "id": name, "animation": f"soulscombat:{name}",
                "activeStart": start, "activeEnd": end, "duration": duration,
                "bufferFrom": buffer_from, "chainTick": chain_tick,
                "damageMultiplier": damage, "reach": reach,
                "sweepFrom": sweep[0], "sweepTo": sweep[1],
                "lungeTick": lunge[0], "lungeStrength": lunge[1], "extraKnockback": knockback})
    for name, length, keys in STANCES:
        write(name, looping(name, length, keys))
    stances = {"itemTag": "soulscombat:straight_swords", "idle": "soulscombat:sword_idle",
               "walk": "soulscombat:sword_walk", "run": "soulscombat:sword_run"}
    (ROOT / "assets/soulscombat/weapon_animations/straight_sword.json").write_text(
        json.dumps(stances, indent=2) + "\n")
    out = ROOT / "data/soulscombat/movesets/straight_sword.json"
    out.write_text(json.dumps(moveset, indent=2) + "\n")


if __name__ == "__main__":
    main()
