"""Pinta la textura animada de Water Prison (DJT-283), comun a todos sus fotogramas.

    py -3 tools/modelos/water_prison_textura.py <salida.png>

256 x 256 por fotograma de textura, en casillas de 64: la esfera vista de frente (norte y sur), de lado (este y oeste) y
desde arriba, y lo mismo cortado a la altura a la que van las lenguas en cada paso del cierre. Cada pixel se pinta segun
el punto de la esfera al que cae, asi que la espiral pasa de una cara a otra sin cortes. SLOTS dice donde esta cada cosa.
"""
import sys

import numpy as np

from agua import CYAN, DEEP, FOAM, FRAMES, PALE, crest, puddle
from llamas import save, smooth_noise

SIDE = 64
PX = 1.5            # pixeles por unidad de modelo
CELL, N = 4.0, 10    # la esfera: cubos de medio bloque, diez por lado
BODY = 120          # lo que tapa el agua: dentro hay que ver a la victima
# por donde va el borde en cada paso del cierre, de -1 (suelo) a 1 (arriba): valles y puntas de las lenguas
CLOSING = {"f2": (-1.3, -0.2), "f3": (-0.95, 0.5), "f4": (-0.35, 1.02), "f5": (0.55, 1.2)}
SLOTS = {}
for i, key in enumerate(["ball_ns", "ball_ew", "ball_up", "puddle", "f2_ns", "f2_ew", "f3_ns", "f3_ew", "f4_ns", "f4_ew",
                         "f4_up", "f5_ns", "f5_ew", "f5_up", "crown", "f2_down"]):
    SLOTS[key] = (i % 4 * SIDE, i // 4 * SIDE)
# Lo que se ve desde abajo, a media casilla: la otra media es igual girada 180 grados. Caben en lo que dejan libre las
# lenguas bajas (f2), que no pasan de la mitad de la esfera, y la espuma.
HALVES = {"ball_down": (0, 64), "f3_down": (64, 64), "f4_down": (128, 224)}


def ball():
    """Que cubos forman la esfera."""
    c = (np.arange(N) - N / 2 + 0.5) * CELL
    x, y, z = np.meshgrid(c, c, c, indexing="ij")
    return np.sqrt(x * x + y * y + z * z) < 21.2


def surface(view):
    """Angulo y altura (-1..1) del punto de la esfera que hay detras de cada pixel, contando los escalones de los cubos:
    asi lo pintado en una cara sigue en la de al lado."""
    v, u = (np.mgrid[0:SIDE, 0:SIDE] + 0.5 - SIDE / 2) / PX
    cells = ball().sum(axis=2)
    i, j = (np.clip(np.floor(k / CELL + N / 2).astype(int), 0, N - 1) for k in (u, v))
    depth = cells[i, j] * CELL / 2
    x, y, z = {"ns": (u, -v, depth), "ew": (depth, -v, -u), "up": (u, depth, v), "down": (u, -depth, -v)}[view]
    return np.arctan2(x, z), y / (N * CELL / 2)


def water(view, cut=None):
    angle, high = surface(view)
    grain = smooth_noise(np.random.default_rng(300), SIDE, SIDE, 6, 6)
    out = []
    for f in range(FRAMES):
        t = 2 * np.pi * f / FRAMES
        img = np.zeros((SIDE, SIDE, 4), np.uint8)
        img[:] = CYAN + (BODY,)
        img[np.sin(3.1 * high * np.pi + 2 * angle - t) + 1.2 * grain < 0.0] = DEEP + (BODY,)
        spiral = np.cos(2 * angle + 6.5 * high - t)     # dos brazos: igual vista desde el lado contrario
        img[spiral > 0.80 + 0.12 * grain] = PALE + (210,)
        img[spiral > 0.925 + 0.05 * grain] = FOAM + (255,)
        if cut:
            low, top = cut
            a = angle + 0.75 * high                     # las lenguas suben torcidas
            lobe = np.clip(np.cos(3 * a) ** 2, 0, 1) ** 1.3 * (0.86 + 0.14 * np.cos(2 * a + 1))
            left = low + (top - low) * lobe - high + 0.03 * np.sin(8 * a + t)
            img[left < 0.20 + 0.08 * grain] = PALE + (235,)
            img[left < 0.10] = FOAM + (255,)
            img[left < 0] = 0
        out.append(img)
    return out


def pieces():
    out = {"ball_" + v: water(v) for v in ("ns", "ew", "up")}
    for key in HALVES:
        out[key] = water("down", CLOSING.get(key[:2]))
    out["puddle"] = puddle(301, SIDE, 3)
    for key in SLOTS:
        if key[:2] in CLOSING:
            out[key] = water(key[3:], CLOSING[key[:2]])
    rows = [crest(302 + i, 16, 64, p) for i, p in enumerate((
        ((.08, .55, .07), (.20, .92, .08), (.33, .5, .08), (.48, 1, .09), (.62, .6, .08), (.76, .88, .08), (.91, .5, .07)),
        ((.07, .8, .07), (.19, .45, .07), (.32, .9, .08), (.46, .55, .08), (.60, 1, .09), (.75, .5, .08), (.90, .8, .08))))]
    out["crown"] = [np.vstack([rows[0][f], rows[1][f]]) for f in range(FRAMES)]
    return out


def sheet():
    art = pieces()
    frames = []
    for f in range(FRAMES):
        img = np.zeros((256, 256, 4), np.uint8)
        for key, (x, y) in SLOTS.items():
            h, w = art[key][f].shape[:2]
            img[y:y + h, x:x + w] = art[key][f]
        for key, (x, y) in HALVES.items():
            img[y:y + SIDE // 2, x:x + SIDE] = art[key][f][:SIDE // 2]
        frames.append(img)
    return frames


if __name__ == "__main__":
    save(sheet(), sys.argv[1], 2)
