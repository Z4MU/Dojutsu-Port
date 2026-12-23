"""Pinta la textura animada de Hidden Mist (DJT-284), comun a todos sus fotogramas.

    py -3 tools/modelos/hidden_mist_textura.py <salida.png>

256 x 256 por fotograma: los bancos vistos desde arriba, los bajos a la izquierda y los altos, mas blancos, a la derecha
(128 x 128 cada uno); debajo, dos tiras de 128 x 25 con sus costados: norte-sur y este-oeste. Blanca y gris a proposito: es la excepcion al azul de Agua.
"""
import sys

import numpy as np

from llamas import FRAMES, save, smooth_noise

TOP, LAYER, LAYERS = 128, 5, 5                      # pixeles de lado, y por capa de altura
ROWS = {"ns": 128, "ew": 128 + LAYER * LAYERS}
WHITE, LIGHT, GREY, SHADE = (244, 246, 246), (222, 225, 225), (196, 200, 201), (170, 175, 177)
ALPHA = 215


def drifting(seed, high, wide, soft):
    """FRAMES ruidos que cambian despacio y vuelven al principio."""
    rnd = np.random.default_rng(seed)
    a, b, c = (smooth_noise(rnd, high, wide, *soft) - 0.5 for _ in range(3))
    turn = 2 * np.pi * np.arange(FRAMES) / FRAMES
    return [a + 0.45 * (b * np.cos(t) + c * np.sin(t)) for t in turn]


def flat(value, steps):
    img = np.zeros(value.shape + (4,), np.uint8)
    for limit, colour in steps:
        img[value > limit] = colour + (ALPHA,)
    return img


def sheet():
    top = drifting(400, TOP, TOP, (14, 14))
    sides = {k: drifting(401 + i, LAYER * LAYERS, TOP, (2, 10)) for i, k in enumerate(ROWS)}
    up = 1 - (np.arange(LAYER * LAYERS)[:, None] + 0.5) / (LAYER * LAYERS)
    out = []
    for f in range(FRAMES):
        img = np.zeros((256, 256, 4), np.uint8)
        img[:TOP, :TOP] = flat(top[f], ((-9, SHADE), (-0.20, GREY), (0.10, LIGHT)))
        img[:TOP, TOP:] = flat(top[f], ((-9, GREY), (-0.24, LIGHT), (-0.02, WHITE)))
        for k, y in ROWS.items():
            img[y:y + LAYER * LAYERS, :TOP] = flat(up + sides[k][f] * 0.7, ((-9, SHADE), (0.24, GREY), (0.46, LIGHT), (0.70, WHITE)))
        out.append(img)
    return out


if __name__ == "__main__":
    save(sheet(), sys.argv[1], 4)
