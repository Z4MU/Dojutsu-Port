"""La burbuja comun de Shinra Tensei y Preta (DJT-501) y el cuello de luz por el que Preta se traga un jutsu.

    py -3 tools/modelos/gravity_shell_modelo.py                  (no necesita Blockbench)

Hechas desde cero con las fichas 3.53 y 3.57 de INVESTIGACION_VISUAL_NARUTO.md. La esfera es de cubos: el juego lleva sus
esquinas a la esfera de verdad y le pone color y transparencia (JutsuVisual.shell), asi que aqui la textura es blanca con grano.
El cuello va de Z -16, la boca ancha junto al jutsu, a Z 32, la punta que entra en la burbuja.
"""
import json
import os
import subprocess
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, "../../common/src/main/resources/assets/dojutsu")
RADIUS = 8       # en cubos de 2 pixeles: 1 bloque de radio
SIDES = (("east", 0, 1), ("west", 0, -1), ("up", 1, 1), ("down", 1, -1), ("south", 2, 1), ("north", 2, -1))
OPPOSITE = {"east": "west", "west": "east", "up": "down", "down": "up", "south": "north", "north": "south"}


def grain(size, low, seed):
    g = np.random.default_rng(seed).integers(low, 256, (size, size))
    px = np.full((size, size, 4), 255, np.uint8)
    px[..., :3] = g[..., None]
    return px


def shell():
    axis = np.arange(-RADIUS, RADIUS) + 0.5
    x, y, z = np.meshgrid(axis, axis, axis, indexing="ij")
    solid = np.pad(x * x + y * y + z * z <= RADIUS * RADIUS, 1)
    elements = []
    for side, ax, step in SIDES:
        open_ = solid & ~np.roll(solid, -step, ax)
        for cell in np.argwhere(open_):
            low = (cell - 1 - RADIUS) * 2 + 8
            a, b = low.copy(), low + 2
            a[ax] = b[ax] = low[ax] + (2 if step > 0 else 0)
            u, v = (int(n) % 8 * 2 for n in np.delete(cell, ax))
            face = {"uv": [u, v, u + 2, v + 2], "texture": "#0"}
            elements.append({"name": "burbuja", "from": a.tolist(), "to": b.tolist(), "shade": False,
                             "faces": {side: face, OPPOSITE[side]: dict(face)}})
    return elements


def neck(grow):
    """Tres tramos, cada vez mas finos. Dos modelos: la luz de dentro y el borde, mas ancho, que coge el color del jutsu."""
    out = []
    for i, half in enumerate((6.0, 3.4, 1.6)):
        h = half + grow
        out.append({"name": "tramo_%d" % i, "from": [8 - h, 8 - h, -16 + 16 * i], "to": [8 + h, 8 + h, 16 * i], "shade": False,
                    "faces": {s: {"uv": [0, 0, 16, 16], "texture": "#0"} for s in ("east", "west", "up", "down")}})
    return out


def write(name, elements, texture):
    Image.fromarray(texture, "RGBA").save(os.path.join(ASSETS, "textures/item/jutsu_3d", name + ".png"))
    ref = "dojutsu:item/jutsu_3d/" + name
    model = {"credit": "Dojutsu Port", "textures": {"0": ref, "particle": ref}, "elements": elements,
             "display": {"ground": {"scale": [1, 1, 1]}}}
    with open(os.path.join(ASSETS, "models/item/jutsu_3d", name + ".json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(model, f, separators=(",", ":"))
    print(name, len(elements), "piezas")


if __name__ == "__main__":
    # BORRADORES: el modelo bueno se monta en Blockbench (lo pidio el usuario). No pisar lo que haya.
    if any(os.path.exists(os.path.join(HERE, n + ".bbmodel")) for n in ("gravity_shell", "preta_neck", "preta_neck_1")):
        sys.exit("ya hay .bbmodel: se corrigen en Blockbench, no aqui")
    write("gravity_shell", shell(), grain(16, 214, 1))
    for name, grow, alpha in (("preta_neck", 0.0, 215), ("preta_neck_1", 1.6, 90)):
        light = grain(16, 236, 2)
        light[..., 3] = alpha
        write(name, neck(grow), light)
    names = ["gravity_shell", "preta_neck", "preta_neck_1"]
    subprocess.check_call([sys.executable, os.path.join(HERE, "a_bbmodel.py"), "beams_of_light"] + names)
