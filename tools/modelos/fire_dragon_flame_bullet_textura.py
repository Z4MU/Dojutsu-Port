"""Pinta la textura animada de la Bala de llama de dragon (DJT-259), la serpiente. El modelo se hace en Blockbench.

    py -3 tools/modelos/fire_dragon_flame_bullet_textura.py <salida.png>

128 x 128 por fotograma; 2 pixeles por unidad de modelo:
    cuerpo: costado 64x16 en (0,0) y lomo 64x16 en (64,0), con la cabeza a la derecha
    cabeza: lado 48x24 en (0,16), con el morro a la derecha; frente 24x24 en (48,16); techo 24x48 en (72,16)
    boca 16x16 en (96,16)    ojo 8x5 en (112,16)    dientes 16x6 en (96,32)
    crestas 16x16 en (0,64), (16,64) y (32,64)    lenguas 32x16 en (48,64) y (80,64), con la punta a la izquierda
"""
import sys

import numpy as np

from llamas import BLOTCH, DARK, DEEP, FRAMES, LIGHT, ORANGE, YELLOW, flame, save, smooth_noise, tones

# Naranja de base y parches amarillos grandes con el borde de llama, como en el anime.
BASE = (232, 122, 28)
SKIN = ((-9, DEEP), (0.24, BASE), (0.47, ORANGE), (0.53, LIGHT), (0.58, YELLOW))


def skin(seed, width, height, glow):
    noise = smooth_noise(np.random.default_rng(seed), height, 64, 2 if height <= 16 else 3, 7)
    y, x = (np.mgrid[0:height, 0:width] + 0.5)
    base = glow(x / width, 1 - y / height)
    return [tones(base + 0.5 + (np.roll(noise, -4 * f, 1)[:, :width] - 0.5) * 1.1, SKIN) for f in range(FRAMES)]


side = skin(71, 64, 16, lambda x, y: 0.16 * (y - 0.5))
back = skin(72, 64, 16, lambda x, y: 0 * x)
head_side = skin(73, 48, 24, lambda x, y: 0.22 * (y - 0.5))
head_front = skin(74, 24, 24, lambda x, y: 0.22 * (y - 0.5))
head_top = skin(75, 24, 48, lambda x, y: 0.04 - 0.3 * np.abs(x - 0.5))
CREST = [flame(76, 16, ((0.30, 0.98, 0.34), (0.68, 0.60, 0.26)), 0.24), flame(77, 16, ((0.26, 0.62, 0.26), (0.62, 0.92, 0.34)), 0.24),
         flame(78, 16, ((0.44, 0.76, 0.40),), 0.24)]
LONG = flame(79, (32, 16), ((0.26, 0.70, 0.28), (0.60, 0.98, 0.34)), 0.10)
FORK = flame(80, (32, 16), ((0.24, 0.94, 0.28), (0.52, 0.50, 0.22), (0.80, 0.78, 0.26)), 0.10)
KEY = {".": (0, 0, 0, 0), "w": (255, 252, 232, 255), "k": (52, 10, 6, 255), "d": (*DARK[:3], 255), "b": (*BLOTCH[:3], 255),
       "D": (*DEEP[:3], 255), "o": (*ORANGE[:3], 255), "y": (*YELLOW[:3], 255), "c": (255, 236, 160, 255)}
EYE = ["dd......", "dwwdd...", "dwwwwdd.", ".ddwwkwd", "...ddddd"]
TEETH = ["DDDDDDDDDDDDDDDD", "cyDDcycDcyDcyDcy", "cy.Dcyc.cy.cy.cy", "cc..ccc..c.cc..c", ".c...cc..c..c..c", ".....c......c..."]
MOUTH = ["dddddddddddddddd"] * 3 + ["dbbbbbbbbbbbbbbd"] * 4 + ["bDDDDDDDDDDDDDDb"] * 3 + ["DoooooooooooooD" + "D"] * 3 + ["bDDDDDDDDDDDDDDb"] * 3


def put(img, x, y, rows):
    for j, line in enumerate(rows):
        for i, c in enumerate(line):
            img[y + j, x + i] = KEY[c]


if __name__ == "__main__":
    frames = []
    for f in range(FRAMES):
        img = np.zeros((128, 128, 4), np.uint8)
        img[0:16, 0:64], img[0:16, 64:128] = side[f], back[f]
        img[16:40, 0:48], img[16:40, 48:72], img[16:64, 72:96] = head_side[f], head_front[f], head_top[f]
        for i, c in enumerate(CREST):
            img[64:80, 16 * i:16 * i + 16] = c[f]
        img[64:80, 48:80], img[64:80, 80:112] = np.rot90(LONG[f]), np.rot90(FORK[f])
        put(img, 96, 16, MOUTH), put(img, 112, 16, EYE), put(img, 96, 32, TEETH)
        frames.append(img)
    save(frames, sys.argv[1])
