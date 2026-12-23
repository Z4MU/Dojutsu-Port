"""Pinta la textura animada de Water Instantaneous Body (DJT-282), comun a sus cinco fotogramas.

    py -3 tools/modelos/water_instantaneous_body_textura.py <salida.png>

128 x 128 por fotograma de textura; 2 pixeles por unidad de modelo:
    charco 64x64 en (0,0)    velo de la columna 28x44 en (64,0)    nucleo 16x44 en (92,0)
    coronas de gotas: 48x24 en (0,64) y (0,88), baja 40x16 en (48,64)    gota suelta 8x8 en (112,0)
"""
import sys

import numpy as np

from agua import FRAMES, drops, puddle, streaks, veil
from llamas import save


def falling(seed, wide, high, cut):
    """Vetas que caen: una tira de agua.streaks puesta de pie, con la punta abajo."""
    return [np.rot90(img, -1) for img in streaks(seed, wide, high, cut)]


PIECES = (
    (0, 0, puddle(100, 64)),
    (64, 0, [veil(i) for i in falling(101, 28, 44, lambda u, d: 0.30 + 1.05 * d + 0.9 * np.clip(0.12 - u, 0, 1) / 0.12)]),
    (92, 0, falling(102, 16, 44, lambda u, d: 0.38 + 0 * u)),
    (0, 64, drops(103, 24, 48, ((4, 13, 2.2), (11, 20, 2.8), (18, 15, 2.2), (25, 23, 3.1), (33, 16, 2.3), (39, 21, 2.7), (45, 12, 2)))),
    (0, 88, drops(104, 24, 48, ((3, 11, 2), (9, 17, 2.5), (16, 22, 3), (23, 14, 2.2), (30, 20, 2.8), (37, 15, 2.3), (44, 18, 2.4)))),
    (48, 64, drops(105, 16, 40, ((4, 9, 2), (11, 13, 2.4), (18, 10, 2), (25, 14, 2.5), (32, 9, 2), (37, 12, 1.9)))),
    (112, 0, streaks(106, 8, 8, lambda u, d: 0.25 + 0 * u)),
)

if __name__ == "__main__":
    frames = []
    for f in range(FRAMES):
        img = np.zeros((128, 128, 4), np.uint8)
        for x, y, piece in PIECES:
            h, w = piece[f].shape[:2]
            img[y:y + h, x:x + w] = piece[f]
        frames.append(img)
    save(frames, sys.argv[1], 1)
