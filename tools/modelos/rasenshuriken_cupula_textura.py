"""Pinta la textura animada de la cupula del Rasenshuriken (DJT-262): la esfera de viento del impacto.

    py -3 tools/modelos/rasenshuriken_cupula_textura.py <salida.png>      (escribe tambien <salida.png>.mcmeta)

256 x 256 por fotograma, 16 fotogramas en vertical. Una cara de 64 x 64 por cada lado de la esfera, para que los trazos
casen en las juntas: arriba +X +Y +Z y debajo -X -Y -Z, cada columna un eje. Desde y=128, las mismas para las
caras de dentro, a media opacidad: con la de fuera, quien quedaba dentro lo veia todo blanco (prueba del usuario).

Ficha 3.17 de docs/INVESTIGACION_VISUAL_NARUTO.md: blanca y casi opaca, con pinceladas curvas anchas en el centro y
afiladas en las puntas, que siguen la redondez como un remolino. Giran en torno a un mismo eje inclinado y
nunca se cruzan (cruzadas parecian grietas). Cada cuatro fotogramas cambian todas de sitio.
"""
import sys

import numpy as np

from llamas import FRAMES, save

BODY, SHADE, STROKE, CYAN = (250, 253, 255), (236, 243, 247), (206, 211, 214), (158, 222, 246)
ALPHA, INSIDE, HOLD = 226, 113, 4
AXIS = np.array((0.5, 0.7, 0.5)) / np.linalg.norm((0.5, 0.7, 0.5))
SIDE = np.cross(AXIS, (0.0, 0.0, 1.0))
SIDE /= np.linalg.norm(SIDE)
FRONT = np.cross(AXIS, SIDE)


def surface(axis, sign, size=64):
    """El punto de la cupula que cae en cada pixel mirando por `axis`, del lado `sign`.

    Es el de los bloques del modelo (12 celdas de lado, radio^2 = 35,5), no el de una esfera lisa: con la esfera, los trazos
    se rompian en cada escalon.
    """
    y, x = np.mgrid[0:size, 0:size] + 0.5
    u, v = 12 * x / size - 6, 6 - 12 * y / size
    cu, cv = np.floor(u) + 0.5, np.floor(v) + 0.5
    depth = (np.floor(np.sqrt(np.clip(35.5 - cu ** 2 - cv ** 2, 0.25, None)) - 0.5) + 1).clip(0, 6) * sign
    p = np.stack({"x": (depth, v, u), "y": (u, depth, v), "z": (u, v, depth)}[axis], -1)
    return p / np.linalg.norm(p, axis=-1)[..., None]


def stroke(height, angle, lane, start, length, slope):
    """Donde cae una pincelada: su recorrido (0 a 1), la distancia a su centro y su media anchura."""
    run = ((angle - start) % (2 * np.pi)) / length
    half = np.where(run < 1, 0.07 * np.sin(np.pi * np.clip(run, 0, 1)) ** 0.8, 0)
    return run, height - lane - slope * length * (run - 0.5), half


def layout(seed):
    """Siete pinceladas de largos e inclinaciones desiguales, sorteadas hasta que ninguna toque a otra."""
    rnd = np.random.default_rng(seed)
    height, angle = np.meshgrid(np.linspace(-0.98, 0.98, 66), np.linspace(-np.pi, np.pi, 90))
    # las inclinadas (pendiente distinta de 0,14) y la larga primero, que son las dificiles de colocar
    shapes = (3.2, 0.14), (1.5, 0.40), (1.6, -0.14), (1.3, 0.36), (2.2, 0.14), (1.9, 0.14), (0.9, 0.14)
    for _ in range(300):                                                        # si se atasca, empieza de nuevo
        placed, used = [], np.zeros(height.shape, bool)
        for length, slope in shapes:
            for _ in range(40):
                one = (rnd.uniform(-0.75, 0.75), rnd.uniform(0, 2 * np.pi), length, slope)
                _, gap, half = stroke(height, angle, *one)
                area = (half > 0) & (np.abs(gap) < half + 0.02)
                if not (used & area).any():
                    used |= area
                    placed.append(one)
                    break
            else:
                break
        if len(placed) == len(shapes):
            return placed
    raise RuntimeError("no caben las pinceladas: acorta alguna o reduce su pendiente")


LAYOUTS = [layout(262 + k) for k in range(FRAMES // HOLD)]


def face(axis, sign, f):
    p = surface(axis, sign)
    height, angle = p @ AXIS, np.arctan2(p @ FRONT, p @ SIDE)
    img = np.zeros((64, 64, 4), np.uint8)
    img[...] = BODY + (ALPHA,)
    img[np.sin(7 * height + 1.5 * np.sin(angle + f * np.pi / 8)) > 0.6] = SHADE + (ALPHA,)
    for i, one in enumerate(LAYOUTS[f // HOLD]):
        run, gap, half = stroke(height, angle - 0.22 * (f % HOLD), *one)        # avanzan todas a la vez: siguen sin cruzarse
        img[np.abs(gap) < half] = STROKE + (ALPHA,)
        if i % 2:                                                               # filo celeste en tres, y solo a medias
            img[(gap < -half * 0.5) & (gap > -half) & (run > 0.35) & (run < 0.8)] = CYAN + (ALPHA,)
    return img


if __name__ == "__main__":
    frames = []
    for f in range(FRAMES):
        img = np.zeros((256, 256, 4), np.uint8)
        for k, axis in enumerate("xyz"):
            img[0:64, 64 * k:64 * k + 64], img[64:128, 64 * k:64 * k + 64] = face(axis, 1, f), face(axis, -1, f)
        img[128:] = img[:128]
        img[128:, :192, 3] = INSIDE
        frames.append(img)
    save(frames, sys.argv[1], 1)
