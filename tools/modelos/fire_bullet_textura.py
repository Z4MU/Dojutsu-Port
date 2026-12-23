"""Pinta la textura animada de la Bala de fuego (DJT-258). El modelo se hace en Blockbench.

    py -3 tools/modelos/fire_bullet_textura.py <salida.png>

64 x 64 por fotograma; 2 pixeles por unidad de modelo:
    bola: frente, espalda, lado y techo de 16x16 en la fila y = 0
    lenguas 32x16 en (0,16), (32,16) y (32,32), con la punta a la izquierda    coronas 16x16 en (0,32) y (16,32)
"""
import sys

import numpy as np

from llamas import DEEP, FRAMES, LIGHT, ORANGE, YELLOW, flame, save, smooth_noise, tones

# Naranja claro casi uniforme con manchas algo mas oscuras, como en el anime: sin rojos.
SKIN = ((-9, DEEP), (0.16, ORANGE), (0.40, LIGHT), (0.62, YELLOW), (1.02, (255, 244, 176)))


def skin(seed, flow, glow):
    noise = smooth_noise(np.random.default_rng(seed), 32, 32, 6, 6)
    y, x = (np.mgrid[0:16, 0:16] + 0.5) / 16
    return [tones(glow(x, 1 - y) + (np.roll(noise, -2 * f, flow)[:16, :16] - 0.5) * 0.9, SKIN) for f in range(FRAMES)]


def centre(x, y):
    return 0.92 - 0.95 * np.hypot(x - 0.5, y - 0.5)


BALL = [skin(61, 0, centre), skin(62, 0, centre), skin(63, 1, lambda x, y: 0.34 + 0.36 * x), skin(64, 0, lambda x, y: 0.34 + 0.36 * (1 - y))]
LONG = flame(65, (32, 16), ((0.24, 0.66, 0.24), (0.54, 0.99, 0.28), (0.82, 0.50, 0.20)), 0.08)
FORK = flame(66, (32, 16), ((0.22, 0.95, 0.26), (0.52, 0.52, 0.22), (0.80, 0.80, 0.24)), 0.08)
THIN = flame(67, (32, 16), ((0.30, 0.50, 0.24), (0.62, 0.92, 0.30)), 0.08)
CROWN = [flame(68, 16, ((0.22, 0.60, 0.22), (0.50, 1.00, 0.24), (0.80, 0.66, 0.20)), 0.06),
         flame(69, 16, ((0.20, 0.84, 0.22), (0.50, 0.58, 0.20), (0.78, 0.94, 0.22)), 0.06)]
if __name__ == "__main__":
    frames = []
    for f in range(FRAMES):
        img = np.zeros((64, 64, 4), np.uint8)
        for i, b in enumerate(BALL):
            img[0:16, 16 * i:16 * i + 16] = b[f]
        img[16:32, 0:32], img[16:32, 32:64], img[32:48, 32:64] = np.rot90(LONG[f]), np.rot90(FORK[f]), np.rot90(THIN[f])
        img[32:48, 0:16], img[32:48, 16:32] = CROWN[0][f], CROWN[1][f]
        frames.append(img)
    save(frames, sys.argv[1])
