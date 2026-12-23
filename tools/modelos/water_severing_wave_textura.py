"""Pinta la textura animada de Water Severing Wave (DJT-280). El modelo se hace en Blockbench.

    py -3 tools/modelos/water_severing_wave_textura.py <salida.png>

64 x 64 por fotograma; 2 pixeles por unidad de modelo. La punta del chorro, a la derecha:
    nucleo 48x4 en (0,0)    velo 48x8 en (0,8)    velo de la cola 48x8 en (0,16)
    lascas 20x8 en (0,24) y (0,32), base a la izquierda    corona 16x16 en (32,24)    frente 8x8 en (48,0)
"""
import sys

import numpy as np

from agua import FRAMES, rosette, splash, streaks, veil
from llamas import save

CORE = streaks(80, 4, 48, lambda u, d: 0.10 + 0.55 * (d > 0.6))
SHEET = streaks(81, 8, 48, lambda u, d: 0.35 + 1.0 * d + 2.2 * np.clip((u - 0.84) / 0.16, 0, 1) * d)
TAIL = streaks(82, 8, 48, lambda u, d: 0.35 + 1.0 * d + 1.5 * (1 - u) ** 1.6)
FRONT = streaks(83, 8, 16, lambda u, d: 0.0 + 0.45 * d)
SHARD = [splash(84, 20, 8, ((0.28, 0.58, 0.24), (0.60, 0.98, 0.32))),
         splash(85, 20, 8, ((0.42, 0.90, 0.34), (0.80, 0.50, 0.20)))]
CROWN = rosette(86, 16, 9)

if __name__ == "__main__":
    frames = []
    for f in range(FRAMES):
        img = np.zeros((64, 64, 4), np.uint8)
        img[0:4, 0:48] = CORE[f]
        img[8:16, 0:48], img[16:24, 0:48] = veil(SHEET[f]), veil(TAIL[f])
        img[0:8, 48:56] = FRONT[f][:, :8]
        img[24:32, 0:20], img[32:40, 0:20] = np.rot90(SHARD[0][f], -1), np.rot90(SHARD[1][f], -1)
        img[24:40, 32:48] = veil(CROWN[f])
        frames.append(img)
    save(frames, sys.argv[1], 1)
