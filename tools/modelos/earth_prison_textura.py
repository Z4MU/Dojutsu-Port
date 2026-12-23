"""Pinta la textura de Earth Prison (DJT-274): granito en cuatro luces, las que Minecraft da a cada cara de un bloque.

    py -3 tools/modelos/earth_prison_textura.py <salida.png>

128 x 128: cuatro cuadros de 64 x 64 (4 bloques de lado, 16 pixeles por bloque). Luz 1 arriba, 0.8 norte y sur, 0.6 este y
oeste, y casi negro para grietas y caras de abajo. El dibujo se repite en cada bloque, con motas sueltas oscuras y claras como
el granito del juego, para que el cambio del modelo a los bloques de verdad no se note.
"""
import sys

import numpy as np
from PIL import Image

LIGHTS = [1.0, 0.8, 0.6, 0.34]
DAY = 0.94                                                  # al sol, un bloque sale algo mas oscuro que un modelo a plena luz
# color y cuantos pixeles de los 256
GRANITE = [((78, 54, 45), 6), ((96, 65, 53), 14), ((127, 86, 70), 50), ((146, 99, 81), 40), ((159, 108, 89), 88), ((169, 119, 100), 40),
           ((181, 142, 128), 14), ((212, 172, 153), 4)]


def block():
    """Un bloque de 16 x 16 que casa consigo mismo por los bordes."""
    rnd = np.random.default_rng(274)
    n = rnd.uniform(0, 1, (16, 16))
    base = n + 0.45 * np.roll(n, 1, 1) + 0.35 * np.roll(n, 1, 0)     # manchas pequenas
    order = np.argsort(base, axis=None)
    img, start = np.zeros((256, 3)), 0
    for color, count in GRANITE[2:6]:
        share = round(count * 256 / sum(c for _, c in GRANITE[2:6]))
        img[order[start:start + share]] = color
        start += share
    img[order[start:]] = GRANITE[5][0]
    specks = rnd.permutation(256)                           # las motas, sueltas y encima de todo
    start = 0
    for color, count in GRANITE[:2] + GRANITE[6:]:
        img[specks[start:start + count]] = color
        start += count
    return img.reshape(16, 16, 3)


if __name__ == "__main__":
    base = np.tile(block(), (4, 4, 1)) * DAY
    q = [np.clip(base * k, 0, 255).astype(np.uint8) for k in LIGHTS]
    Image.fromarray(np.vstack([np.hstack(q[:2]), np.hstack(q[2:])])).save(sys.argv[1])
