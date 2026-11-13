#!/usr/bin/env python3
"""Export the Echo Golem's rest geometry without its Soul Block bone."""
import json
from pathlib import Path

ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/thefict"
source = ASSETS / "geo/echo_golem.geo.json"
destination = ASSETS / "geo/echo_golem_statue.geo.json"
model = json.loads(source.read_text(encoding="utf-8"))

for geometry in model["minecraft:geometry"]:
    bones = geometry["bones"]
    hidden = {"soul_block"}
    for bone in bones:
        if bone.get("parent") in hidden:
            hidden.add(bone["name"])
    geometry["bones"] = [bone for bone in bones if bone["name"] not in hidden]
    if len(geometry["bones"]) == len(bones):
        raise ValueError("The Echo Golem geometry does not contain the Soul Block")
    geometry["description"]["identifier"] = "geometry.echo_golem_statue"

destination.write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")
