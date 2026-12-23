"""Pinta la textura de Earth Wall (DJT-275): tierra en cuatro luces, las que Minecraft da a cada cara de un bloque.

    py -3 tools/modelos/earth_wall_textura.py <salida.png>

Como la de Earth Prison: 128 x 128, cuatro cuadros de 4 x 4 bloques, y el dibujo se repite en cada bloque.
"""
import sys

import numpy as np
from PIL import Image

LIGHTS = [1.0, 0.8, 0.6, 0.34]
DAY = 0.94
# color y cuantos pixeles de los 256; los tres ultimos son piedrecitas sueltas
BASE = [((90, 62, 42), 40), ((122, 86, 59), 108), ((150, 108, 74), 72)]
SPECKS = [((185, 133, 92), 40), ((134, 134, 134), 5), ((108, 108, 108), 6)]


def block():
    rnd = np.random.default_rng(275)
    n = rnd.uniform(0, 1, (16, 16))
    order = np.argsort(n + 0.55 * np.roll(n, 1, 1) + 0.3 * np.roll(n, 1, 0), axis=None)
    img, start, total = np.zeros((256, 3)), 0, sum(c for _, c in BASE)
    for i, (color, count) in enumerate(BASE):
        end = 256 if i == len(BASE) - 1 else start + round(count * 256 / total)
        img[order[start:end]] = color
        start = end
    specks, start = rnd.permutation(256), 0
    for color, count in SPECKS:
        img[specks[start:start + count]] = color
        start += count
    return img.reshape(16, 16, 3)


if __name__ == "__main__":
    base = np.tile(block(), (4, 4, 1)) * DAY
    q = [np.clip(base * k, 0, 255).astype(np.uint8) for k in LIGHTS]
    Image.fromarray(np.vstack([np.hstack(q[:2]), np.hstack(q[2:])])).save(sys.argv[1])
