"""Pinta la textura de Wind Instantaneous Body (DJT-268). El modelo se hace en Blockbench; esto, solo el .png.

    py -3 tools/modelos/wind_instantaneous_body_textura.py <salida.png>

256 x 256, sin animar. Un remolino conico de tres cintas: cinco fotogramas de salida (se estrecha y se va hacia arriba) y cuatro de
llegada (baja, toca el suelo y se abre). Cada cinta de cada fotograma tiene su tira de 88 x 16 (`place`). Verde solo en la punta
de arriba. No hay version de viento en el canon (ficha 3.10 de docs/INVESTIGACION_VISUAL_NARUTO.md).
"""
import sys

import numpy as np

import viento

SEGMENTS = 11
# por fotograma, en pixeles del jugador: altura de abajo y de arriba, radio abajo y arriba, alto de la cinta, opacidad
FRAMES = ((0, 20, 12, 8, 5, 220), (0, 36, 12, 4, 5.5, 235), (5, 41, 8.5, 2.5, 5.5, 225), (15, 43, 5.5, 1.5, 5, 195), (28, 47, 3, .8, 3.5, 135),
          (16, 46, 1.5, 5.5, 5, 200), (0, 34, 3, 9, 6.5, 235), (0, 15, 14, 10, 4.5, 215), (0, 3, 22, 24, 3, 150))


def span(f, j):
    """Altura de salida de la cinta j y lo que sube por plano."""
    low, top, _, _, thick, _ = FRAMES[f]
    total = top - low - thick
    return low + 0.09 * j * total, 0.82 * total / SEGMENTS


def planes(f):
    """Planos de cada cinta: al final de la llegada quedan tres trozos cortos que se alejan por el suelo."""
    return 4 if f == len(FRAMES) - 1 else SEGMENTS


def place(f, j):
    k = 3 * f + j
    return k % 2 * 128, k // 2 * 17


if __name__ == "__main__":
    img = np.zeros((256, 256, 4), np.uint8)
    for f, (_, _, _, _, thick, alpha) in enumerate(FRAMES):
        for j in range(3):
            climb = span(f, j)[1] / (thick + span(f, j)[1])
            x, y = place(f, j)
            img[y:y + 16, x:x + 8 * planes(f)] = viento.ribbon(16, climb, 8 * (1 - climb), alpha, 2 * f + 5 * j, planes(f), 8, 0.14, j == 2)
    viento.write(img, sys.argv[1])
