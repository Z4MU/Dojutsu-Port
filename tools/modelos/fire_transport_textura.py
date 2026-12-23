"""Pinta la textura animada de Fire Transport (DJT-320), el remolino de fuego. El modelo se hace en Blockbench.

    py -3 tools/modelos/fire_transport_textura.py <salida.png>

64 x 64 por fotograma:
    cinta de la espiral, dos tramos de 16x24 en (0,0) y (16,0): el dibujo sube hacia la derecha, para que casen
    nucleo 16x48 en (32,0)    llamas del pie 16x12 en (0,24) y (16,24)    hilo 4x48 en (48,0)
"""
import sys

import numpy as np

from llamas import DEEP, FRAMES, LIGHT, ORANGE, YELLOW, flame, save, smooth_noise, tones

HOT = (255, 244, 176)
RISE = 0.222        # lo que sube la cinta en un tramo, en fracciones del alto del dibujo


def ribbon(seed):
    """Tramo de cinta: maciza y clara por debajo, con lenguas por arriba, inclinada para seguir la espiral."""
    rnd = np.random.default_rng(seed)
    noise = smooth_noise(rnd, 32, 16, 5, 4)
    y, x = np.mgrid[0:24, 0:16] + 0.5
    up = 1 - y / 24 - RISE * (x / 16 - 0.0)               # altura dentro de la cinta: 0 en su borde de abajo
    tips = 0.46 + 0.16 * np.sin(2 * np.pi * (x / 16 * 2 + seed)) + 0.09 * np.sin(2 * np.pi * (x / 16 * 5 + 0.3 * seed))
    out = []
    for f in range(FRAMES):
        n = np.roll(noise, -2 * f, 0)[:24]
        wave = tips + 0.07 * np.sin(2 * np.pi * (x / 16 + f / FRAMES))
        heat = 1.05 - up / wave + (n - 0.5) * 0.55
        img = tones(heat, ((0.0, DEEP), (0.16, ORANGE), (0.42, LIGHT), (0.66, YELLOW), (1.02, HOT)))
        img[up < 0.02 + 0.05 * n] = 0
        out.append(img)
    return out


def thread(seed):
    noise = smooth_noise(np.random.default_rng(seed), 48, 4, 5, 1)
    y, x = np.mgrid[0:48, 0:4] + 0.5
    return [tones(1.05 - np.abs(x - 2) * (0.30 + 1.1 * np.abs(y / 48 - 0.5) ** 2 * 4) - 0.9 * np.clip(np.abs(y / 48 - 0.5) * 2 - 0.7, 0, 1) + (np.roll(noise, -3 * f, 0) - 0.5) * 0.7,
                  ((0.18, ORANGE), (0.45, LIGHT), (0.62, YELLOW), (0.85, HOT))) for f in range(FRAMES)]


BAND = [ribbon(1), ribbon(2)]
CORE = flame(83, (48, 16), ((0.30, 0.72, 0.30), (0.54, 0.98, 0.36), (0.78, 0.60, 0.26)), 0.04)
FOOT = [flame(84, (12, 16), ((0.18, 0.62, 0.20), (0.46, 0.98, 0.22), (0.78, 0.70, 0.22)), 0.16),
        flame(85, (12, 16), ((0.22, 0.90, 0.22), (0.54, 0.56, 0.20), (0.80, 0.84, 0.22)), 0.16)]
THREAD = thread(86)
if __name__ == "__main__":
    frames = []
    for f in range(FRAMES):
        img = np.zeros((64, 64, 4), np.uint8)
        for i in range(2):
            img[0:24, 16 * i:16 * i + 16], img[24:36, 16 * i:16 * i + 16] = BAND[i][f], FOOT[i][f]
        img[0:48, 32:48], img[0:48, 48:52] = CORE[f], THREAD[f]
        frames.append(img)
    save(frames, sys.argv[1])
