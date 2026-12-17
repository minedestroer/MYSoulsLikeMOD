#!/usr/bin/env python3
"""Builds tools/preview/preview.html from the mod's animation files. Open it in any browser."""
import json
from pathlib import Path

HERE = Path(__file__).resolve().parent
RES = HERE.parent.parent / "src/main/resources"
load = lambda p: json.loads(p.read_text())

moveset = load(RES / "data/soulscombat/movesets/straight_sword.json")
files = sorted((RES / "assets/soulscombat/player_animations/straight_sword").glob("*.json"))
order = ["sword_idle", "sword_walk", "sword_run", "sword_light_1", "sword_light_2", "sword_light_3", "sword_heavy"]
files.sort(key=lambda p: order.index(p.stem) if p.stem in order else len(order))
data = {"animations": [load(f) for f in files], "moveset": moveset}
html = (HERE / "viewer.html").read_text()
html = html.replace("/*LIB*/", (HERE / "player_anim.js").read_text())
html = html.replace("/*DATA*/null", json.dumps(data, separators=(",", ":")))
(HERE / "preview.html").write_text(html)
print(f"Wrote {HERE / 'preview.html'} with {len(files)} animations")
