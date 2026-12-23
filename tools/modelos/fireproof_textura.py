"""Pinta la textura animada de Fireproof (DJT-256), la armadura de llamas. El modelo se hace en Blockbench.

    py -3 tools/modelos/fireproof_textura.py <salida.png>

64 x 64 por fotograma, 1 pixel por unidad de modelo (se dibuja a escala 1: 16 pixeles por bloque):
    contorno 16x32 en (0,0) y (16,0)    cresta 16x24 en (32,0)    hombro 16x12 en (48,0)    pie 16x12 en (48,12)
    banda 32x8 en (32,24)               brasa de las hombreras 16x16 en (0,32)
"""
import sys

import numpy as np

from llamas import BLOTCH, DEEP, FRAMES, LIGHT, ORANGE, YELLOW, flame, rising, save, smooth_noise, tones

SKIN = ((-9, BLOTCH), (0.10, DEEP), (0.30, ORANGE), (0.56, LIGHT), (0.74, YELLOW))


def band(seed):
    """Cinta de fuego que corre a lo largo, con los dos bordes comidos."""
    noise = smooth_noise(np.random.default_rng(seed), 32, 8, 3, 1).T          # 8 x 32: casa a lo largo
    y, x = np.mgrid[0:8, 0:32] + 0.5
    out = []
    for f in range(FRAMES):
        n = np.roll(noise, 2 * f, 1)
        out.append(tones(1.55 - np.abs(y - 4.4) * 0.42 + (n - 0.5) * 1.5, ((0, DEEP), (0.3, ORANGE), (0.8, LIGHT), (1.35, YELLOW))))
    return out


side_a = flame(31, (32, 16), ((0.26, 0.97, 0.26), (0.60, 0.60, 0.24), (0.86, 0.34, 0.16)), 0.06)
side_b = flame(32, (32, 16), ((0.20, 0.52, 0.20), (0.50, 0.90, 0.26), (0.80, 0.64, 0.20)), 0.06)
crest = flame(33, (24, 16), ((0.18, 0.55, 0.20), (0.42, 0.95, 0.24), (0.74, 0.66, 0.22)), 0.18)
shoulder = flame(34, (12, 16), ((0.18, 0.62, 0.19), (0.46, 0.98, 0.21), (0.76, 0.70, 0.20)), 0.12)
foot = flame(35, (12, 16), ((0.12, 0.60, 0.15), (0.36, 0.95, 0.17), (0.60, 0.56, 0.15), (0.84, 0.82, 0.16)), 0.04)
ribbon = band(36)
noise = smooth_noise(np.random.default_rng(37), 16, 16, 3, 2)
if __name__ == "__main__":
    frames = []
    for f in range(FRAMES):
        img = np.zeros((64, 64, 4), np.uint8)
        img[0:32, 0:16], img[0:32, 16:32], img[0:24, 32:48] = side_a[f], side_b[f], crest[f]
        img[0:12, 48:64], img[12:24, 48:64], img[24:32, 32:64] = shoulder[f], foot[f], ribbon[f]
        img[32:48, 0:16] = tones(0.45 + (rising(noise, f, 16) - 0.5) * 0.95, SKIN)
        frames.append(img)
    save(frames, sys.argv[1])
