"""Pinta la textura de Earth Instantaneous Body (DJT-271): tierra removida con guijarros.

    py -3 tools/modelos/earth_instantaneous_body_textura.py <salida.png>

64 x 64: 16 dibujos de 16 x 16, 8 tonos (de sombra a luz) por 2 dibujos. Como en Rock Gun, el modelo va sin sombreado y
la luz se elige cara a cara. Semilla fija.
"""
import sys

import numpy as np
from PIL import Image

# Marron grisaceo de los trozos de la ficha 3.29 (#8A7458 a la luz, #5E4C3A en sombra), de sombra a luz.
RAMP = [(44, 34, 25), (60, 48, 36), (77, 62, 47), (94, 76, 58), (110, 91, 69), (126, 105, 79), (142, 120, 92), (158, 136, 106),
        (174, 153, 122), (190, 170, 140)]
PEBBLE = [(70, 64, 56), (92, 85, 75), (116, 108, 96), (142, 133, 119), (164, 154, 138)]


def soil(tone, pattern):
    rnd = np.random.default_rng(70 + pattern)
    n = rnd.uniform(0, 1, (16, 16))
    n = (3 * n + np.roll(n, 1, 1) + np.roll(n, 1, 0)) / 5
    low, high = np.quantile(n, [0.2, 0.86])
    step = np.where(n < low, -1, np.where(n > high, 1, 0))
    img = np.array(RAMP, np.uint8)[np.clip(tone + 1 + step, 0, len(RAMP) - 1)]
    for _ in range(2):                                      # guijarros de 2 x 1 o 2 x 2, con su sombra debajo
        x, y, h = rnd.integers(0, 14), rnd.integers(0, 13), rnd.integers(1, 3)
        img[y:y + h, x:x + 2] = PEBBLE[min(4, tone // 2 + 1)]
        img[y + h, x:x + 2] = RAMP[max(0, tone - 1)]
    return img


if __name__ == "__main__":
    tiles = [soil(t, p) for p in (0, 1) for t in range(8)]
    Image.fromarray(np.vstack([np.hstack(tiles[r * 4:r * 4 + 4]) for r in range(4)])).save(sys.argv[1])
