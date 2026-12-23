"""Pinta la textura de Rock Gun (DJT-270). El modelo se hace en Blockbench (rock_gun_modelo.py); esto, solo el .png.

    py -3 tools/modelos/rock_gun_textura.py <salida.png>

64 x 64: 16 dibujos de 16 x 16. Los 8 primeros (dos filas de arriba) son la misma piedra en 8 tonos, del mas oscuro al
mas claro; los 8 siguientes, lo mismo con una grieta. En vuelo el modelo va sin sombreado, asi que la luz
sobre las facetas se elige aqui: cada cara usa el tono que le toca segun hacia donde mira. Semilla fija.
"""
import sys

import numpy as np
from PIL import Image

# Gris pardo de la ficha 3.27 de INVESTIGACION_VISUAL_NARUTO.md, de sombra a luz.
RAMP = [(34, 30, 27), (48, 43, 38), (63, 57, 50), (79, 71, 62), (96, 87, 76), (114, 104, 91),
        (134, 123, 108), (154, 143, 126), (174, 163, 145), (193, 183, 165)]
CRACKS = ([],
          [(13, 2), (12, 3), (12, 4), (11, 5), (10, 5), (9, 6), (9, 7), (8, 8), (8, 9), (7, 10), (6, 11), (6, 12)])


def stone(tone, pattern):
    rnd = np.random.default_rng(40 + pattern)
    n = rnd.uniform(0, 1, (16, 16))
    n = (2 * n + np.roll(n, 1, 1) + np.roll(n, 1, 0) + np.roll(n, -1, 1)) / 5     # manchas de 2-3 pixeles, no ruido suelto
    low, high = np.quantile(n, [0.12, 0.9])
    step = np.where(n < low, -1, np.where(n > high, 1, 0))
    for x, y in CRACKS[pattern]:
        step[y, x] = -3
        if x + 1 < 16 and step[y, x + 1] > -3:
            step[y, x + 1] = 1                                                    # canto claro junto a la grieta
    img = np.array(RAMP, np.uint8)[np.clip(tone + 1 + step, 0, len(RAMP) - 1)]
    return img


if __name__ == "__main__":
    tiles = [stone(t, p) for p in (0, 1) for t in range(8)]
    Image.fromarray(np.vstack([np.hstack(tiles[r * 4:r * 4 + 4]) for r in range(4)])).save(sys.argv[1])
