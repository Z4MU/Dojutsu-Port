"""Textura animada y piezas del Chidori (DJT-290).

    py -3 tools/modelos/chidori_textura.py <salida.png>      pinta la textura y su .mcmeta
    PIEZAS, GRUPOS                                           lo que montar.py lleva a Blockbench

128 x 128 por fotograma, 2 pixeles por unidad de modelo, para que los rayos sean finos:
    estrella redonda 56x56 en (0,0)        larga hacia arriba en (56,0) y (0,56)        larga hacia la derecha en (56,56)
    cara del nucleo 12x12 en (112,0)

El nucleo no esta en el pivote (la palma) sino 3 unidades detras: asi tapa la mano entera. +Z sale de la palma y -Z sube
por el brazo; los rayos son mas largos hacia atras, como en la serie.
"""
import sys

import numpy as np

from llamas import save
from rayos import FRAMES, patch, star

SIDE, SIZE, BODY = 28, 56, 10                                # lado del plano en unidades; plano y halo en pixeles
CORE = 6                                                    # lado del nucleo: la mano mide 4
CX, CY, CZ = 8, 8, 5                                        # centro del nucleo, en unidades de modelo
LONG, SHORT = 27, 17


def towards(angle):
    """Largo del rayo: LONG hacia `angle`, SHORT hacia el lado contrario."""
    return lambda a: SHORT + (LONG - SHORT) * (1 + np.cos(a - angle)) / 2


STARS = (((0, 0), 5, lambda a: 23), ((0, 56), 4, towards(-np.pi / 2)),       # (fila, columna), rayos, largo
         ((56, 0), 4, towards(-np.pi / 2)), ((56, 56), 4, towards(0)))
FACE = (0, 112)


def textura():
    rnd = np.random.default_rng(452)
    frames = []
    for _ in range(FRAMES):
        img = np.zeros((128, 128, 4), np.uint8)
        for (row, col), count, reach in STARS:
            img[row:row + SIZE, col:col + SIZE] = star(rnd, SIZE, count, reach, BODY)
        img[FACE[0]:FACE[0] + 12, FACE[1]:FACE[1] + 12] = patch(rnd, 12, 12)
        frames.append(img)
    return frames


def uv(row, col, high, wide, flip_u=False, flip_v=False):
    u, v = [col / 8, (col + wide) / 8], [row / 8, (row + high) / 8]
    u, v = u[::-1] if flip_u else u, v[::-1] if flip_v else v
    return {"uv": [u[0], v[0], u[1], v[1]]}


def caja(name, rot=None):
    c, h = (CX, CY, CZ), CORE / 2
    return dict(name=name, g="nucleo", rot=[*rot, c] if rot else None,
                **{"from": [a - h for a in c], "to": [a + h for a in c]},
                faces={s: uv(*FACE, 12, 12) for s in ("north", "south", "east", "west", "up", "down")})


def plano(name, thin, star_at, rot=None, flip=False):
    """Un plano de rayos por el centro. thin: el eje sin grosor."""
    c, h = (CX, CY, CZ), SIDE / 2
    lo, hi = [a - h for a in c], [a + h for a in c]
    lo[thin] = hi[thin] = c[thin]
    f = lambda **k: uv(*star_at, SIZE, SIZE, **k)
    faces = {2: dict(south=f(flip_u=flip), north=f(flip_u=not flip)),
             1: dict(up=f(flip_u=flip), down=f(flip_u=flip, flip_v=True)),
             0: dict(east=f(flip_v=flip), west=f(flip_u=True, flip_v=flip))}[thin]
    return dict(name=name, g="rayos", rot=[*rot, c] if rot else None, faces=faces, **{"from": lo, "to": hi})


PIEZAS = [
    caja("nucleo"), caja("nucleo_giro_x", ("x", 45)), caja("nucleo_giro_y", ("y", 45)), caja("nucleo_giro_z", ("z", 45)),
    plano("rayos_frente", 2, (0, 0)), plano("rayos_inclinado", 2, (0, 0), ("x", 45), True),
    plano("rayos_suelo", 1, (0, 56)), plano("rayos_lado", 0, (56, 56)),
    plano("rayos_diagonal_a", 1, (56, 0), ("z", 45)), plano("rayos_diagonal_b", 1, (0, 56), ("z", -45), True),
]
GRUPOS = ["nucleo", "rayos"]

if __name__ == "__main__":
    save(textura(), sys.argv[1])
