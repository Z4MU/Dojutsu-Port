"""Crea el .bbmodel de un modelo del juego que solo existe como JSON (fotogramas y modelos hechos por script).

    py -3 tools/modelos/a_bbmodel.py <plantilla> <modelo> [modelo...]

La plantilla es un .bbmodel ya guardado: de ella salen el formato y los ajustes. No necesita Blockbench abierto.
"""
import base64
import copy
import json
import os
import struct
import sys
import uuid

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, "../../common/src/main/resources/assets/dojutsu")


def convert(template, name):
    with open(os.path.join(ASSETS, "models/item/jutsu_3d", name + ".json"), encoding="utf-8") as f:
        game = json.load(f)
    out = copy.deepcopy(template)
    uid = lambda key: str(uuid.uuid5(uuid.NAMESPACE_URL, "dojutsu/%s/%s" % (name, key)))
    out["name"] = name
    texture_name = game["textures"]["0"].split("/")[-1]
    path = os.path.join(ASSETS, "textures/item/jutsu_3d", texture_name + ".png")
    with open(path, "rb") as f:
        png = f.read()
    width, height = struct.unpack(">II", png[16:24])
    texture = out["textures"][0]
    out["textures"] = [texture]
    texture.update(name=texture_name + ".png", uuid=uid("textura"), width=width, height=height,
                   source="data:image/png;base64," + base64.b64encode(png).decode())
    for key in ("path", "relative_path"):
        texture.pop(key, None)
    sample = {k: v for k, v in template["elements"][0].items() if k not in ("from", "to", "faces", "rotation", "origin")}
    out["elements"] = []
    for i, e in enumerate(game["elements"]):
        cube = copy.deepcopy(sample)
        cube.update(name=e.get("name", "cubo_%d" % i), uuid=uid(i), shade=e.get("shade", True), origin=[0, 0, 0])
        cube["from"], cube["to"] = e["from"], e["to"]
        turn = e.get("rotation")
        if turn:
            cube["rotation"] = [turn["angle"] if axis == turn["axis"] else 0 for axis in "xyz"]
            cube["origin"] = turn["origin"]
            cube["rescale"] = turn.get("rescale", False)
        cube["faces"] = {}
        for side in ("north", "east", "south", "west", "up", "down"):
            face = e["faces"].get(side)
            cube["faces"][side] = dict(face, texture=0) if face else {"uv": [0, 0, 0, 0], "texture": None}
        out["elements"].append(cube)
    if "groups" in out:
        out["groups"] = []
    out["outliner"] = [c["uuid"] for c in out["elements"]]
    if "display" in game:
        out["display"] = game["display"]
    return out


if __name__ == "__main__":
    with open(os.path.join(HERE, sys.argv[1] + ".bbmodel"), encoding="utf-8") as source:
        base = json.load(source)
    for model in sys.argv[2:]:
        target = os.path.join(HERE, model + ".bbmodel")
        if os.path.exists(target):
            sys.exit("ya existe " + target)
        with open(target, "w", encoding="utf-8", newline="\n") as f:
            json.dump(convert(base, model), f, ensure_ascii=False)
        print(model)
