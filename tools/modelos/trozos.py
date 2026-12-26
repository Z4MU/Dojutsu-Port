"""Parte un modelo de jutsu ya exportado en un trozo por casilla, para el hielo y la madera de jutsu (DJT-414 y 431).

    py -3 tools/modelos/trozos.py ice_spear

Cada pieza va a la casilla donde cae su centro o a la mas cercana de la forma. Un trozo no puede salirse mas de un bloque de la suya: es el
limite de Minecraft, y si alguno se pasa, el script lo dice y no escribe. El orden de las casillas es el de CellShape.java.
"""
import json
import os
import re
import sys

import numpy as np
from PIL import Image

import hornear

COMMON = os.path.join(hornear.ROOT, "common/src/main")
ASSETS = os.path.join(COMMON, "resources/assets/dojutsu")
SHAPES = open(os.path.join(COMMON, "java/com/zamu/dojutsu/jutsu/effect/CellShape.java"), encoding="utf8").read()


def drawn(name):
    """Las casillas de una forma dibujada con letras en CellShape, en su orden."""
    start = SHAPES.index(name + " = {")
    layers = [re.findall(r'"([.#]+)"', row) for row in re.findall(r"\{((?:\"[.#]+\"(?:, )?)+)\}", SHAPES[start:SHAPES.index(";", start)])]
    return [(x - len(rows) // 2, y, z - len(rows) // 2) for y, rows in enumerate(layers) for z, row in enumerate(rows) for x, c in enumerate(row) if c == "#"]


def spear():
    return drawn("SPEAR")


def roots():
    return drawn("ROOTS")


def dome():
    """Las casillas de CellShape.dome(), en su orden."""
    inside = lambda x, y, z: (x * x + z * z) / 20.3 + (y / 5.6) ** 2 <= 1
    return [(x, y, z) for y in range(6) for x in range(-4, 5) for z in range(-4, 5) if inside(x, y, z) and not (
        inside(x + 1, y, z) and inside(x - 1, y, z) and inside(x, y + 1, z) and inside(x, y, z + 1) and inside(x, y, z - 1))]


# modelo: sus casillas, el fotograma entero, su textura, la escala con que se ve, donde tiene el suelo y lo opaco que es
# (sin textura propia: ya esta pintada en su sitio); y los bloques que la usan
JUTSU = "common/src/main/resources/assets/dojutsu/models/item/jutsu_3d/"
MODELS = {"ice_spear": (spear, JUTSU + "ice_spear_3.json", "ice_spear_hielo", 2.4, -15.0, 205, ["ice_spear"]),
          "ice_rock_dome": (dome, "build/ice_rock_dome.json", None, 3.5, -15.8, 255, ["ice_rock_dome", "ice_rock_dome_plate"]),
          "wood_dome": (dome, "build/wood_dome.json", None, 3.5, -15.8, 255, ["wood_dome"]),
          "great_spear_tree": (roots, JUTSU + "great_spear_tree_3.json", "great_spear_tree", 2.4, -15.0, 255, ["great_spear_tree"])}
SOLID = ("wood_dome", "great_spear_tree")                               # las que no dejan ver a traves


def fill_empty(cells, out):
    """Una casilla maciza sin dibujo no se veria: coge la pieza mas cercana de una vecina que tenga mas."""
    for i, cell in enumerate(cells):
        near = []
        for j, other in enumerate(cells):
            step = (np.array(other) - cell) * 16
            if not out[i] and len(out[j]) > 1 and abs(step).max() <= 16:
                near += [(float(((np.add(p["from"], p["to"]) / 2 + step - 8) ** 2).sum()), j, k, step) for k, p in enumerate(out[j])]
        for far, j, k, step in sorted(near, key=lambda n: n[0]):
            p = out[j][k]
            moved = dict(p, **{"from": (np.array(p["from"]) + step).round(3).tolist(), "to": (np.array(p["to"]) + step).round(3).tolist()})
            if min(moved["from"]) >= -16 and max(moved["to"]) <= 32:
                if "rotation" in p:
                    moved["rotation"] = dict(p["rotation"], origin=(np.array(p["rotation"]["origin"]) + step).round(3).tolist())
                out[i].append(moved)
                del out[j][k]
                break


def split(name):
    shape, source, painted, scale, ground, alpha, blocks = MODELS[name]
    cells = shape()
    model = json.load(open(os.path.join(hornear.ROOT, source), encoding="utf8"))
    centers = np.array(cells) * 16 + 8.0
    out = [[] for _ in cells]
    big = lambda p: (np.array(p, float) - [8, ground, 8]) * scale + [8, 0, 8]  # unidades de la casilla del centro
    for e in model["elements"]:
        a, b, rot = big(e["from"]), big(e["to"]), e.get("rotation")
        middle = (a + b) / 2
        if rot:
            o = big(rot["origin"])
            turned = hornear.turn(middle - o, rot["axis"], rot["angle"]) + o
            a, b, middle = a + turned - middle, b + turned - middle, turned  # gira sobre si misma: con el eje en el pie, se saldria del limite
        i = int(np.argmin(((centers - middle) ** 2).sum(1)))
        base = np.array(cells[i]) * 16
        piece = dict(e, **{"from": np.round(a - base, 3).tolist(), "to": np.round(b - base, 3).tolist()})
        if rot:
            piece["rotation"] = dict(rot, origin=np.round(middle - base, 3).tolist())
        if min(piece["from"]) < -16 or max(piece["to"]) > 32:
            raise SystemExit("%s se sale de su casilla %s: %s %s" % (e["name"], cells[i], piece["from"], piece["to"]))
        out[i].append(piece)
    fill_empty(cells, out)
    folder = os.path.join(ASSETS, "models/block", name)
    os.makedirs(folder, exist_ok=True)
    texture = "dojutsu:block/" + name
    for i, pieces in enumerate(out):
        json.dump({"ambientocclusion": False, "render_type": "minecraft:" + ("solid" if name in SOLID else "translucent"), "textures": {"0": texture, "particle": texture}, "elements": pieces},
                  open(os.path.join(folder, "%d.json" % i), "w"), separators=(",", ":"))
    states = {"part=%d" % i: {"model": "dojutsu:block/%s/%d" % (name, min(i, len(cells) - 1))} for i in range(256)}
    for block in blocks:
        json.dump({"variants": states}, open(os.path.join(ASSETS, "blockstates/%s.json" % block), "w"), indent=0)
    print(name, len(cells), "casillas,", sum(map(len, out)), "piezas,", sum(not p for p in out), "vacias")
    if painted is None:
        return
    image = Image.open(os.path.join(ASSETS, "textures/item/jutsu_3d/%s.png" % painted)).convert("RGBA")
    pixels = np.array(image)
    pixels[..., 3] = np.minimum(pixels[..., 3], alpha)
    os.makedirs(os.path.join(ASSETS, "textures/block"), exist_ok=True)
    Image.fromarray(pixels).save(os.path.join(ASSETS, "textures/block/%s.png" % name))


if __name__ == "__main__":
    split(sys.argv[1])
