"""Pinta la textura de Earth Dragon Blast (DJT-272): barro mojado, ojos, dientes y garganta.

    py -3 tools/modelos/earth_dragon_blast_textura.py <salida.png>

64 x 64 en dibujos de 16 x 16. Los 8 primeros son el barro en 8 tonos, de sombra a luz, con brillos de mojado; despues, ojo,
diente, garganta, interior de la boca y cuerno. El modelo va sin sombreado: la luz se elige cara a cara. Semilla fija.
"""
import sys

import numpy as np
from PIL import Image

# Marron chocolate de la ficha 3.31 de INVESTIGACION_VISUAL_NARUTO.md, de sombra a luz.
MUD = [(26, 14, 9), (40, 23, 14), (55, 32, 20), (72, 43, 27), (90, 55, 34), (109, 69, 43), (129, 85, 55), (150, 103, 70), (176, 130, 96)]
WET = (214, 184, 156)
SPECIAL = ["ojo", "diente", "garganta", "boca", "cuerno"]


def mud(tone):
    rnd = np.random.default_rng(90)
    n = rnd.uniform(0, 1, (16, 16))
    n = (2 * n + np.roll(n, 1, 0) + np.roll(n, 2, 0) + np.roll(n, 1, 1)) / 5          # vetas hacia abajo: chorrea
    low, high = np.quantile(n, [0.18, 0.84])
    img = np.array(MUD, np.uint8)[np.clip(tone + np.where(n < low, -1, np.where(n > high, 1, 0)), 0, 8)]
    if tone >= 4:
        for x, y, h in ((2, 1, 3), (7, 4, 2), (11, 0, 2), (13, 8, 3), (5, 11, 2), (9, 13, 2)):
            img[y:y + h, x] = WET if tone >= 6 else MUD[min(8, tone + 2)]
    return img


def special(name):
    rnd = np.random.default_rng(5)
    n = rnd.integers(0, 2, (16, 16))
    img = np.zeros((16, 16, 3), np.uint8)
    if name == "ojo":                                       # 4 x 4 que se repite: pupila vertical en medio
        img[...] = (255, 140, 20)
        img[::4, :], img[3::4, :] = (222, 92, 10), (222, 92, 10)
        for y in (1, 2):
            img[y::4, 1::4], img[y::4, 2::4] = (255, 206, 70), (48, 14, 6)
    else:
        a, b = {"diente": ((206, 190, 158), (226, 212, 182)), "garganta": ((255, 226, 170), (255, 244, 214)),
                "boca": ((74, 26, 20), (92, 34, 25)), "cuerno": ((92, 74, 58), (116, 96, 76))}[name]
        img[n == 0], img[n == 1] = a, b
        if name in ("diente", "cuerno"):
            img[12:] = np.array(a) * 3 // 4                 # la raiz, mas oscura
    return img


if __name__ == "__main__":
    tiles = [mud(t) for t in range(8)] + [special(s) for s in SPECIAL]
    tiles += [mud(0)] * (16 - len(tiles))
    Image.fromarray(np.vstack([np.hstack(tiles[r * 4:r * 4 + 4]) for r in range(4)])).save(sys.argv[1])
