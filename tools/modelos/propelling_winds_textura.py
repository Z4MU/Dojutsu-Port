"""Pinta la textura de Propelling Winds (DJT-269). El modelo se hace en Blockbench; esto, solo el .png.

    py -3 tools/modelos/propelling_winds_textura.py <salida.png>

256 x 256, sin animar: el movimiento son los cinco fotogramas del modelo, y cada uno tiene su sitio aqui (DISCS, WALLS, HOOPS, JETS).
Un anillo denso a ras de suelo con el borde en jirones, que al final se rompe y sale hacia fuera, dos aros finos a trozos encima y un chorro corto en el centro. Guia: Boruto Stream
(ficha 3.8 de docs/INVESTIGACION_VISUAL_NARUTO.md).
"""
import sys

import numpy as np

import viento

# por fotograma: radio interior y exterior del anillo en pixeles de modelo, y opacidad
RINGS = ((1.5, 7, 235), (4, 12, 230), (8, 16, 205), (11, 20.5, 190), (14, 23.5, 125))
DISCS = ((0, 90, 28), (212, 0, 44), (0, 0, 64), (64, 0, 76), (140, 0, 72))      # x, y, lado
WALLS = tuple((0, 130 + 9 * f) for f in range(3))                                # 128 x 8
HOOPS = tuple((0, 180 + 3 * f) for f in range(3))                                # 128 x 2
JETS = tuple((130 + 20 * f, 130) for f in range(5))                              # 16 x 48
JET = ((0, .30, 235), (0, .75, 235), (.15, 1, 200), (.5, 1, 140), None)

if __name__ == "__main__":
    img = np.zeros((256, 256, 4), np.uint8)

    def paste(at, piece):
        x, y = at[:2]
        img[y:y + piece.shape[0], x:x + piece.shape[1]] = piece

    for f, (inner, outer, alpha) in enumerate(RINGS):
        # a 2 pixeles por pixel de modelo; los dos ultimos, algo menos para que quepan
        paste(DISCS[f], viento.disc(DISCS[f][2], inner, outer, 7, alpha, DISCS[f][2] / (2 * outer + 1), 0.02 * f, keep=(1, 1, 1, .72, .45)[f]))
        if f < 3:                                                 # despues ya no hay ni pared ni aros: solo jirones
            paste(WALLS[f], viento.strip(8, 11 + f, alpha, low=0.2))
            paste(HOOPS[f], viento.hoop(20 + f, (0, 230, 200)[f]))
        if JET[f]:
            paste(JETS[f], viento.jet(48, 16, *JET[f][:2], 30, JET[f][2]))
    viento.write(img, sys.argv[1])
