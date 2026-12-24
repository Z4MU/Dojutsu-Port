"""Pinta la textura animada de Wind Torpedo (DJT-264). El modelo se hace en Blockbench; esto, solo el .png.

    py -3 tools/modelos/wind_torpedo_textura.py <salida.png>      (escribe tambien <salida.png>.mcmeta)

128 x 128 por fotograma, 16 fotogramas en vertical:
    el costado del tubo, de 96 x 32, en (0,0): la cola a la izquierda, el morro a la derecha. Las rayas corren hacia atras
    las caras del morro, de 32 x 32, en (0,64); el escalon de la cola, igual pero tenue, en (32,64)
    la boca de atras, de 32 x 32, en (64,64): el borde del tubo tal como lo ve quien lanza

Ficha 3.9 de docs/INVESTIGACION_VISUAL_NARUTO.md: un chorro de aire recto y translucido, con los bordes largos mas claros que
el centro. El morro es lo mas opaco, para que se lea contra el cielo, y la cola se deshace. Sin verde ni arcos en helice:
eso es de Drilling Air Bullet.
"""
import sys

import numpy as np

from llamas import FRAMES, save

WHITE, PALE, GREY, SHADE = (255, 255, 255), (232, 238, 242), (204, 213, 220), (132, 148, 163)
# rayas: fila (0-31, en espejo), largo y punto de partida en pixeles, media anchura
DASHES = ((2, 52, 10, 1), (5, 26, 62, 1), (8, 58, 34, 1), (11, 30, 84, 1), (14, 50, 0, 1))


def side(f):
    y, x = np.mgrid[0:32, 0:96]
    row = np.minimum(y, 31 - y)                                  # 0 en la arista, 15 en el centro
    z = (x + 0.5) / 96                                           # 0 en la cola, 1 en el morro
    img = np.zeros((32, 96, 4), np.uint8)
    img[...] = GREY + (0,)
    alpha = np.interp(z, (0, 0.12, 0.45, 0.80, 0.88, 1), (0, 40, 84, 108, 200, 236))
    img[z > 0.80] = PALE + (0,)
    img[z > 0.88] = WHITE + (0,)
    edge = (row >= 4) & (row <= 5) & (z > 0.25) | (row <= 1) & (z > 0.02)     # aristas del tubo, algo mas claras
    img[edge] = WHITE + (0,)
    alpha = np.where(edge, np.minimum(alpha * 1.7, 236), alpha)
    for k, (at, length, start, half) in enumerate(DASHES):
        run = (x + start + 6 * f) % 96                           # hacia atras: el aire que deja el chorro
        on = (np.abs(row - at) < half) & (run < length)
        img[on] = (WHITE if k % 2 else SHADE) + (0,)
        alpha = np.where(on, np.minimum(alpha * 2.3 + 14 * (z > 0.06), 236), alpha)
    img[..., 3] = alpha
    return img


def cap(alpha):
    y, x = np.mgrid[0:32, 0:32] - 15.5
    r = np.hypot(x, y)
    img = np.zeros((32, 32, 4), np.uint8)
    img[...] = WHITE + (alpha,)
    img[r > 6.5] = PALE + (alpha,)
    img[r > 10.5] = GREY + (alpha,)
    return img


def mouth():
    """Un filo claro y fino con sombra por dentro. Mas ancho parecia un engranaje."""
    y, x = np.mgrid[0:32, 0:32] - 15.5
    r = np.hypot(x, y)
    img = np.zeros((32, 32, 4), np.uint8)
    img[(r > 11.4) & (r < 14)] = SHADE + (80,)
    img[(r > 12.4) & (r < 14)] = WHITE + (130,)
    return img


if __name__ == "__main__":
    frames = []
    for f in range(FRAMES):
        img = np.zeros((128, 128, 4), np.uint8)
        img[0:32, 0:96] = side(f)
        img[64:96, 0:32], img[64:96, 32:64] = cap(232), cap(60)
        img[64:96, 64:96] = mouth()
        frames.append(img)
    save(frames, sys.argv[1], 1)
