"""La burbuja comun de Shinra Tensei y Preta (DJT-501) y el cuello de luz por el que Preta se traga un jutsu.

Solo calcula las medidas de las piezas; los modelos estan montados en Blockbench (pestanas gravity_shell, preta_neck y preta_neck_1) y su
fuente es el .bbmodel. El JSON y la textura se exportan desde alli.

Hechas desde cero con las fichas 3.53 y 3.57 de INVESTIGACION_VISUAL_NARUTO.md. La esfera es de cubos: el juego lleva sus
esquinas a la esfera de verdad y le pone color y transparencia (JutsuVisual.shell), asi que aqui la textura es blanca con grano.
El cuello va de Z -16, la boca ancha junto al jutsu, a Z 32, la punta que entra en la burbuja.
"""

import numpy as np

RADIUS = 8       # en cubos de 2 pixeles: 1 bloque de radio
SIDES = (("east", 0, 1), ("west", 0, -1), ("up", 1, 1), ("down", 1, -1), ("south", 2, 1), ("north", 2, -1))
OPPOSITE = {"east": "west", "west": "east", "up": "down", "down": "up", "south": "north", "north": "south"}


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
