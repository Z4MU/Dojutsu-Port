"""Pinta la textura animada del Rasenshuriken (DJT-262). El modelo se hace en Blockbench; esto, solo el .png.

    py -3 tools/modelos/rasenshuriken_textura.py <salida.png>      (escribe tambien <salida.png>.mcmeta)

128 x 128 por fotograma, 16 fotogramas en vertical:
    aspas de 96 x 96 en (0,0): dibujo propio, calculado (DJT-346). Los huecos entre ellas llevan un disco de aire casi
        transparente con trazos curvos
    corteza de la bola, de 32 x 32: X en (96,0), Y en (96,32), Z en (96,64)
    cara interior de la corteza, de 32 x 32: X en (0,96), Y en (32,96), Z en (64,96)
    colores lisos de 8 x 8 en y=96: blanco del nucleo (96), resplandor (104), canto de las aspas (112)

La bola es la del Rasengan: usa sus mismas funciones, para que quien conozca una reconozca la otra.
"""
import sys

import numpy as np

from llamas import FRAMES, save
from rasengan_textura import CYAN, WHITE, patches, shell

AIR, RIM = (214, 238, 252), (226, 240, 249)
BLADE, EDGE, SHADE, STROKE = (255, 255, 255), (220, 239, 250), (185, 221, 242), (134, 200, 234)


def lighten(img, amount=0.5):
    """La bola va mas clara que la del Rasengan: con el azul de aquella, junto a aspas blancas parecia oscura."""
    img[..., :3] = np.round(img[..., :3] + (np.array((196, 246, 255)) - img[..., :3]) * amount)
    return img


def blade_field(n=96, turn=0):
    """Un aspa: largo recorrido (0 en la bola, 1 en la punta) y sitio a lo ancho (-1 filo que corta, 1 el de atras).

    Un gancho grueso definido por cuentas (ficha 3.17): nace ancho, se curva hacia atras y acaba en punta. "turn" lo gira
    en cuartos de vuelta. En unidades del modelo, con el centro en 0.
    """
    y, x = (np.mgrid[0:n, 0:n] + 0.5) * 48 / n - 24
    for _ in range(turn):
        x, y = y, -x
    t = np.linspace(0, 1, 400)
    at = (0, 0.3, 0.45, 0.6, 0.74, 0.86, 0.94, 1)
    smooth = np.hanning(61) / np.hanning(61).sum()
    line = lambda values: np.convolve(np.pad(np.interp(t, at, values), 30, "edge"), smooth, "valid")
    along = line((3, 9, 13, 17, 20, 20.9, 19.6, 17.2))         # hacia fuera: en la punta vuelve
    side = line((0, 0, 1.4, 4.2, 8.4, 12.6, 15.6, 17.4))         # cuanto se atrasa
    width = line((8, 7.6, 6.9, 5.4, 4, 2.9, 1.8, 0.4))
    da, ds = np.gradient(along), np.gradient(side)
    norm = np.hypot(da, ds)
    px, py = -x[..., None], -y[..., None]                       # el aspa de arriba, con la punta a la izquierda
    k = np.argmin((py - along) ** 2 + (px - side) ** 2, -1)
    off = ((px[..., 0] - side[k]) * da[k] - (py[..., 0] - along[k]) * ds[k]) / norm[k] / width[k]
    gap = np.hypot(py[..., 0] - along[k], px[..., 0] - side[k]) / width[k]
    return np.where(gap <= 1, t[k], np.nan), off


def blades():
    """Las cuatro aspas, propias: blancas, con pinceladas que siguen la curva y borde escalonado, sin degradado."""
    art = np.zeros((96, 96, 4), np.uint8)
    y, x = np.mgrid[0:96, 0:96] - 47.5
    for turn in range(4):
        t, off = blade_field(96, turn)
        inside = ~np.isnan(t)
        put = lambda where, color: art.__setitem__(inside & where, color + (255,))
        put(art[..., 3] == 0, BLADE)
        put((off > 0.62) & (t > 0.3), EDGE)                     # filo de atras, mas ancho
        put((off < -0.8) & (t > 0.34), EDGE)
        put(t > 0.93, SHADE)
        for at, start, end, color in ((0.3, 0.26, 0.7, STROKE), (-0.3, 0.44, 0.84, SHADE), (0.84, 0.42, 0.92, STROKE)):
            put((np.abs(off - at) < 0.1 + 0.04 * t) & (t > start) & (t < end), color)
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
