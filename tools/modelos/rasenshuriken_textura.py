"""Pinta la textura animada del Rasenshuriken (DJT-262). El modelo se hace en Blockbench; esto, solo el .png.

    py -3 tools/modelos/rasenshuriken_textura.py <salida.png>      (escribe tambien <salida.png>.mcmeta)

128 x 128 por fotograma, 16 fotogramas en vertical:
    aspas de 96 x 96 en (0,0): las del resource pack original (rasenshuriken_aspas_original.png), con sus colores. Los
        huecos entre ellas llevan un disco de aire casi transparente con trazos curvos
    corteza de la bola, de 32 x 32: X en (96,0), Y en (96,32), Z en (96,64)
    cara interior de la corteza, de 32 x 32: X en (0,96), Y en (32,96), Z en (64,96)
    colores lisos de 8 x 8 en y=96: blanco del nucleo (96), resplandor (104), canto de las aspas (112)

La bola es la del Rasengan: usa sus mismas funciones, para que quien conozca una reconozca la otra.
"""
import os
import sys

import numpy as np
from PIL import Image

from llamas import FRAMES, save
from rasengan_textura import CYAN, WHITE, patches, shell

AIR, RIM = (214, 238, 252), (226, 244, 252)


def lighten(img, amount=0.5):
    """La bola va mas clara que la del Rasengan: con el azul de aquella, junto a aspas blancas parecia oscura."""
    img[..., :3] = np.round(img[..., :3] + (np.array((196, 246, 255)) - img[..., :3]) * amount)
    return img


def blades():
    """El dibujo original, de 97 x 97, sin la fila sobrante y sin la bola pintada del centro."""
    path = os.path.join(os.path.dirname(os.path.abspath(__file__)), "rasenshuriken_aspas_original.png")
    art = np.asarray(Image.open(path).convert("RGBA"))[:96, :96].copy()
    y, x = np.mgrid[0:96, 0:96] - 47.5
    art[np.hypot(x, y) < 9] = (238, 247, 248, 255)              # donde estaba la bola pintada
    art[art[..., 3] < 128] = 0
    art[art[..., 3] >= 128, 3] = 255
    art[np.hypot(x, y) < 10] = (255, 255, 255, 255)             # cerco blanco alrededor de la bola
    art[np.hypot(x, y) < 6.5] = 0                               # dentro de la bola 3D: se veria a traves de ella
    return art


def disc(f):
    """Disco de aire: tenue, mas denso cerca del centro y con trazos en arco que corren."""
    y, x = np.mgrid[0:96, 0:96] - 47.5
    r, a = np.hypot(x, y), np.arctan2(y, x)
    img = np.zeros((96, 96, 4), np.uint8)
    img[r < 45] = AIR + (38,)
    img[r < 30] = AIR + (58,)
    img[r < 6.5] = 0
    for k, radius in enumerate((14, 19, 24, 28, 33, 37, 41, 44)):
        run = (a + k * 2.1 + 2 * np.pi * f / FRAMES) % (2 * np.pi)
        img[(np.abs(r - radius) < 0.6) & (run < 1.0 + 0.25 * (k % 3))] = AIR + (125,)
    return img


if __name__ == "__main__":
    art, frames = blades(), []
    for f in range(FRAMES):
        img = np.zeros((128, 128, 4), np.uint8)
        img[0:96, 0:96] = np.where(art[..., 3:] > 0, art, disc(f))
        for k, axis in enumerate("xyz"):
            img[32 * k:32 * k + 32, 96:128] = lighten(shell(axis, f))
            img[96:128, 32 * k:32 * k + 32] = lighten(patches(axis, f, 235))
        img[96:104, 96:104], img[96:104, 104:112], img[96:104, 112:120] = WHITE + (255,), CYAN + (100,), RIM + (255,)
        frames.append(img)
    save(frames, sys.argv[1], 1)
