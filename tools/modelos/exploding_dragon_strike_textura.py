"""Pinta la textura animada del Golpe explosivo (DJT-257), la cabeza de dragon. El modelo se hace en Blockbench.

    py -3 tools/modelos/exploding_dragon_strike_textura.py <salida.png>

128 x 128 por fotograma; 2 pixeles por unidad de modelo. La piel son proyecciones planas de la cabeza entera:
    lado 64x40 en (0,0), con el morro a la derecha    frente 32x40 en (64,0)    espalda 32x40 en (96,0)
    techo 32x64 en (0,40), con el morro abajo         melena 48x24 en (32,40) y (80,40), con la punta a la izquierda
    corona 24x24 en (32,64) y (56,64)                 muestras: diente (80,64), ojo (88,64), boca (104,64),
    cuerno (80,80), ceja (96,80), bigote 48x4 en (32,88), brasa (112,80)
"""
import sys

import numpy as np

from llamas import BLOTCH, DARK, DEEP, FRAMES, LIGHT, ORANGE, YELLOW, flame, save, smooth_noise, tones

SKIN = ((-9, BLOTCH), (0.10, DEEP), (0.30, ORANGE), (0.58, LIGHT), (0.80, YELLOW))
TOOTH, TOOTH_SHADE = (255, 246, 204, 255), (255, 214, 130, 255)


def skin(seed, width, height, glow, flow):
    """Piel de fuego: las manchas corren hacia atras y las escamas, lineas de 1 pixel, se quedan quietas."""
    rows, cols = (height, 32) if flow == 1 else (32, width)
    noise = smooth_noise(np.random.default_rng(seed), rows, cols, 6, 5)
    y, x = np.mgrid[0:height, 0:width]
    base = glow((x + 0.5) / width, 1 - (y + 0.5) / height)
    # escamas: arcos al tresbolillo, de 8 x 5
    row = y // 5
    scale = ((y % 5 == 4) & ((x + 4 * (row % 2)) % 8 < 5)) | ((y % 5 == 3) & ((x + 4 * (row % 2)) % 8 == 5))
    out = []
    for f in range(FRAMES):
        n = np.roll(noise, -2 * f, flow)
        n = np.tile(n, (1, 2))[:, :width] if flow == 1 else np.tile(n, (2, 1))[:height]
        out.append(tones(base + (n - 0.5) * 0.7 - 0.24 * scale, SKIN))
    return out


side = skin(41, 64, 40, lambda x, y: 0.26 + 0.55 * y, 1)
front = skin(42, 32, 40, lambda x, y: 0.26 + 0.55 * y, 0)
back = skin(43, 32, 40, lambda x, y: 0.62 + 0 * x, 0)
roof = skin(44, 32, 64, lambda x, y: 0.62 - 0.5 * np.abs(x - 0.5), 0)
mane_a = flame(45, (48, 24), ((0.22, 0.62, 0.22), (0.52, 0.98, 0.26), (0.80, 0.72, 0.20)), 0.10)
mane_b = flame(46, (48, 24), ((0.20, 0.92, 0.24), (0.50, 0.58, 0.22), (0.78, 0.84, 0.22)), 0.10)
crown_a = flame(47, (24, 24), ((0.20, 0.60, 0.18), (0.48, 1.00, 0.22), (0.78, 0.66, 0.18)), 0.06)
crown_b = flame(48, (24, 24), ((0.18, 0.80, 0.18), (0.46, 0.60, 0.18), (0.76, 0.94, 0.20)), 0.06)


def put(img, x, y, rows, colours):
    for j, line in enumerate(rows):
        for i, c in enumerate(line):
            img[y + j, x + i] = colours[c]


def rgba(c):
    return (*c[:3], 255)


COLOURS = {".": (0, 0, 0, 0), "d": rgba(DARK), "b": rgba(BLOTCH), "D": rgba(DEEP), "o": rgba(ORANGE), "l": rgba(LIGHT), "y": rgba(YELLOW),
           "w": (255, 250, 214, 255), "k": (52, 10, 6, 255), "t": TOOTH, "s": TOOTH_SHADE}
if __name__ == "__main__":
    frames = []
    for f in range(FRAMES):
        img = np.zeros((128, 128, 4), np.uint8)
        img[0:40, 0:64], img[0:40, 64:96], img[0:40, 96:128], img[40:104, 0:32] = side[f], front[f], back[f], roof[f]
        img[40:64, 32:80], img[40:64, 80:128] = np.rot90(mane_a[f]), np.rot90(mane_b[f])
        img[64:88, 32:56], img[64:88, 56:80] = crown_a[f], crown_b[f]
        put(img, 80, 64, ["tttt", "tttt", "ttts", "ttss", ".ts.", ".ss."], COLOURS)
        put(img, 88, 64, ["dddddddd", "dywwkwwd", "dywwkwyd", "byywkyyb", "bbbbbbbb"], COLOURS)
        mouth = ["k" * 16] * 5 + ["kkkkkkbbbbkkkkkk", "kkkkbbDDDDbbkkkk", "kkkbDDooooDDbkkk", "kkbDoollllooDbkk"] + ["kkkbDDooooDDbkkk"] * 7
        put(img, 104, 64, mouth, COLOURS)
        put(img, 80, 80, ["ddddbbbbDDDDoooo", "dddbbbbDDDDooooo"] * 8, COLOURS)
        put(img, 96, 80, ["DDDDbbbDDDDDbbbb", "bbbbbbbbbbbbbbbb", "bbbbbDDDbbbbbbbb", "dddbbbbbbbddddbb"] * 4, COLOURS)
        put(img, 32, 88, ["DDooooooooooooollllllllllllllllyyyyyyyyyyyyyyyyy", "ooooooooolllllllllllllyyyyyyyyyyyyyyyyyyyyyyywww"] * 2, COLOURS)
        put(img, 116, 88, ["yyll", "wyyl"] * 4, COLOURS)
        frames.append(img)
    save(frames, sys.argv[1])
