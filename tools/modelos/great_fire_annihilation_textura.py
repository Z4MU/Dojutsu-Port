"""Pinta la textura animada de la Gran aniquilacion de fuego (DJT-255), la ola. El modelo se hace en Blockbench.

    py -3 tools/modelos/great_fire_annihilation_textura.py <salida.png>

128 x 128 por fotograma; 2 pixeles por unidad de modelo. Las caras del cuerpo son proyecciones planas de la ola entera:
    frente  48x40 en (0,0)     espalda 48x40 en (48,0)    lado 36x40 en (0,40), con el frente a la derecha
    techo   48x36 en (36,40)   cinco llamas recortadas de 24x24 en la fila y = 80
"""
import sys

import numpy as np

from llamas import BLOTCH, DEEP, FRAMES, LIGHT, ORANGE, YELLOW, flame, rising, save, smooth_noise, tones

SKIN = ((-9, BLOTCH), (0.08, DEEP), (0.30, ORANGE), (0.60, LIGHT), (0.74, YELLOW))


def skin(seed, width, height, glow, patch=9):
    """Fuego macizo que sube, en parches amarillos sobre naranja. glow(x, y): calor base, con y = 0 abajo."""
    noise = smooth_noise(np.random.default_rng(seed), 32, width, patch, 3)
    y, x = np.mgrid[0:height, 0:width] + 0.5
    base = glow(x / width, 1 - y / height)
    return [tones(base + (rising(noise, f, height) - 0.5) * 0.95, SKIN) for f in range(FRAMES)]


# Frente: pie muy claro, hueco oscuro bajo la cresta (da la curva de la ola) y cresta clara.
front = skin(11, 48, 40, lambda x, y: 0.56 - 0.62 * np.exp(-((y - 0.56) / 0.13) ** 2) * (1 - 1.6 * np.abs(x - 0.5) ** 1.5)
             + 0.28 * np.exp(-(y / 0.22) ** 2) + 0.10 * (y > 0.72), 6)
# Espalda: lo que ve quien lanza. Toda viva, mas clara hacia arriba.
back = skin(12, 48, 40, lambda x, y: 0.42 + 0.22 * y)
side = skin(13, 36, 40, lambda x, y: 0.40 + 0.24 * np.exp(-(y / 0.25) ** 2) + 0.18 * (y > 0.75))
roof = skin(14, 48, 36, lambda x, y: 0.56 + 0 * x)
SPRITES = [
    flame(21, 24, ((0.20, 0.55, 0.17), (0.45, 1.00, 0.19), (0.74, 0.66, 0.18)), 0.10),   # alta
    flame(22, 24, ((0.16, 0.42, 0.16), (0.40, 0.70, 0.17), (0.64, 0.50, 0.15), (0.86, 0.34, 0.13)), 0.08),  # media
    flame(23, 24, ((0.10, 0.36, 0.12), (0.30, 0.54, 0.13), (0.52, 0.40, 0.12), (0.72, 0.58, 0.13), (0.92, 0.32, 0.12)), 0.0),  # baja
    flame(24, 24, ((0.14, 0.62, 0.17), (0.36, 0.92, 0.19), (0.62, 0.60, 0.17), (0.84, 0.36, 0.14)), 0.34),  # barrida
    flame(25, 24, ((0.24, 0.80, 0.19), (0.52, 0.58, 0.18), (0.78, 0.90, 0.19)), 0.22),   # doble
]
if __name__ == "__main__":
    frames = []
    for f in range(FRAMES):
        img = np.zeros((128, 128, 4), np.uint8)
        img[0:40, 0:48], img[0:40, 48:96], img[40:80, 0:36], img[40:76, 36:84] = front[f], back[f], side[f], roof[f]
        for i, s in enumerate(SPRITES):
            img[80:104, 24 * i:24 * i + 24] = s[f]
        frames.append(img)
    save(frames, sys.argv[1])
