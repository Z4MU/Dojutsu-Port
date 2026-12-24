"""Pinta la textura de Vacuum Wave (DJT-267). El modelo se hace en Blockbench; esto, solo el .png.

    py -3 tools/modelos/vacuum_wave_textura.py <salida.png>

512 x 512, sin animar. Un barrido de aire: un solo anillo desigual que gira mientras crece, y dos fotogramas mas en los que se
apaga. Aparte, las rayas que suben por cada victima, en tres fotogramas. Guia: Danzo, Shippuden 199 (ficha 3.11 de
docs/INVESTIGACION_VISUAL_NARUTO.md): una media luna que le da la vuelta, brillante en la cabeza y apagada en la cola.
"""
import sys

import numpy as np

import viento

SIZE = 240                                                       # lado de cada disco, 48 pixeles de modelo
DISCS = ((0, 0), (244, 0), (0, 244))
EDGES = ((0, 490), (0, 497), (0, 504))                           # 256 x 6
INNERS = ((250, 250), (250, 264), (250, 278))                    # 256 x 10
STREAKS = ((260, 300), (300, 300), (340, 300))                   # 32 x 88: dos planos de 16
LINES = ((2, 0, .27), (7, .10, .16), (12, .03, .22), (19, .06, .18), (27, 0, .25))   # columna, retraso y largo: pocas y desiguales
ALPHA = (245, 165, 80)
BLOCK = 23.5 / 10                                                # pixeles de modelo por bloque, a 10 bloques de radio

if __name__ == "__main__":
    img = np.zeros((512, 512, 4), np.uint8)
    for f, alpha in enumerate(ALPHA):
        x, y = DISCS[f]
        img[y:y + SIZE, x:x + SIZE] = viento.crescent(SIZE, 23.5, alpha, 0.75 * BLOCK, 0.12 * BLOCK, SIZE / 48)
        x, y = EDGES[f]
        img[y:y + 6, x:x + 256] = viento.edge_strip(6, 256, alpha)
        x, y = INNERS[f]
        img[y:y + 10, x:x + 256] = viento.inner_strip(10, 256, alpha)
    for f, (low, top, alpha) in enumerate(((0, .7, 240), (.25, 1.35, 225), (.62, 1.25, 140))):
        x, y = STREAKS[f]
        img[y:y + 88, x:x + 32] = viento.lifts(88, 32, [(c, low + d, min(1, low + d + n * top)) for c, d, n in LINES], alpha)
    viento.write(img, sys.argv[1])
