"""Pinta la textura animada de Breathing Underwater (DJT-285).

    py -3 tools/modelos/breathing_underwater_textura.py <salida.png>

64 x 64 por fotograma, en casillas de 16: la burbuja grande y la mediana (cara de frente y tapa), la pequena y el reventon.
"""
import sys

import numpy as np

from agua import FOAM, FRAMES, PALE
from llamas import save

CELLS = {"big": (0, 0), "mid": (16, 0), "small": (32, 0), "pop": (48, 0)}
SIZE = {"big": 12, "mid": 9, "small": 7}
BODY = 190                                           # blancas y casi opacas, como en el anime
SHADOW = (150, 186, 208)


def bubble(size, f):
    y, x = np.mgrid[0:size, 0:size] + 0.5 - size / 2
    r = np.hypot(x, y) / (size / 2)
    a = np.arctan2(y, x)
    img = np.zeros((size, size, 4), np.uint8)
    img[:] = (214, 236, 247, BODY)
    t = 2 * np.pi * f / FRAMES
    img[(r > 0.72) & (np.cos(a - 0.8) > 0.1 + 0.15 * np.sin(t))] = SHADOW + (215,)   # sombra abajo a la derecha
    ax, ay = size / 2 - np.abs(x), size / 2 - np.abs(y)          # pixeles hasta el borde
    edge = (ax < 1) | (ay < 1) | ((ax < 3) & (ay < 3))
    img[edge] = FOAM + (235,)
    k = size / 16
    img[(np.abs(x + 3.5 * k) < 2 * k) & (np.abs(y + 3.5 * k) < 1.2 * k)] = FOAM + (255,)   # brillo
    img[(np.abs(x + 4.5 * k) < 1.1 * k) & (np.abs(y + 2 * k) < 1.6 * k)] = FOAM + (255,)
    return img


def pop(f):
    """Lo que queda al reventar: rayitas que salen hacia fuera."""
    y, x = np.mgrid[0:16, 0:16] + 0.5 - 8
    r, a = np.hypot(x, y), np.arctan2(y, x)
    img = np.zeros((16, 16, 4), np.uint8)
    ray = np.abs((a / (2 * np.pi) * 8 + 0.5) % 1 - 0.5) * r < 0.75
    img[ray & (r > 4) & (r < 8)] = FOAM + (255,)
    img[ray & (r > 6.6) & (r < 8)] = PALE + (255,)
    return img


def sheet():
    out = []
    for f in range(FRAMES):
        img = np.zeros((64, 64, 4), np.uint8)
        for key, (x, y) in CELLS.items():
            art = pop(f) if key == "pop" else bubble(SIZE[key], f)
            img[y:y + len(art), x:x + len(art)] = art
        out.append(img)
    return out


if __name__ == "__main__":
    save(sheet(), sys.argv[1], 2)
