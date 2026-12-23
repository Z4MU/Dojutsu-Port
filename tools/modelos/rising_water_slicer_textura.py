"""Pinta la textura animada de Rising Water Slicer (DJT-281). El modelo se hace en Blockbench.

    py -3 tools/modelos/rising_water_slicer_textura.py <salida.png>

128 x 128 por fotograma; 2 pixeles por unidad de modelo. De lado, el avance va hacia la derecha:
    hoja central 52x42 en (0,0)    hoja media 52x32 en (52,0)    hoja exterior 52x20 en (0,42)
    abanicos de frente 36x40 en (52,42) y 28x30 en (88,42)    lenguas 32x16 en (0,62) y (0,78)    base 48x8 en (0,94)
"""
import sys

import numpy as np

from agua import FRAMES, crest, splash, streaks
from llamas import save

# De lado: altos y casi rectos detras, y cada vez mas bajos y tumbados hacia delante (ficha 3.38)
SIDE = ((0.07, 0.42, 0.09, -0.02), (0.20, 0.78, 0.12, 0.01), (0.36, 1.0, 0.14, 0.05), (0.53, 0.80, 0.12, 0.13), (0.66, 0.56, 0.11, 0.20),
        (0.78, 0.30, 0.10, 0.20))
PIECES = (
    (0, 0, crest(90, 42, 52, SIDE, 0.13)),
    (52, 0, crest(91, 32, 52, ((0.12, 0.66, 0.11, 0.0), (0.27, 0.98, 0.13, 0.03), (0.44, 0.88, 0.13, 0.09), (0.60, 0.62, 0.12, 0.16), (0.76, 0.36, 0.10, 0.20)))),
    (0, 42, crest(92, 20, 52, ((0.10, 0.70, 0.10, 0.0), (0.25, 0.98, 0.11, 0.03), (0.42, 0.75, 0.11, 0.07), (0.57, 0.85, 0.11, 0.13), (0.74, 0.5, 0.11, 0.18)))),
    (52, 42, crest(93, 40, 36, ((0.13, 0.52, 0.13), (0.33, 0.82, 0.17), (0.56, 1.0, 0.18), (0.76, 0.70, 0.15), (0.90, 0.42, 0.10)))),
    (88, 42, crest(94, 30, 28, ((0.16, 0.62, 0.16), (0.44, 1.0, 0.21), (0.72, 0.78, 0.18), (0.89, 0.45, 0.11)))),
    (0, 62, splash(95, 16, 32, ((0.15, 0.60, 0.16), (0.40, 0.95, 0.17), (0.66, 0.65, 0.16), (0.88, 0.85, 0.13)))),
    (0, 78, splash(96, 16, 32, ((0.12, 0.85, 0.14), (0.36, 0.55, 0.16), (0.60, 0.98, 0.17), (0.86, 0.60, 0.15)))),
    (0, 94, streaks(97, 8, 48, lambda u, d: 0.15 + 0 * u)),
)

if __name__ == "__main__":
    frames = []
    for f in range(FRAMES):
        img = np.zeros((128, 128, 4), np.uint8)
        for x, y, piece in PIECES:
            h, w = piece[f].shape[:2]
            img[y:y + h, x:x + w] = piece[f]
        frames.append(img)
    save(frames, sys.argv[1])
