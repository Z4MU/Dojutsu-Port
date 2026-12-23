"""Textura animada y piezas del Raikiri (DJT-291). Hermano mayor del Chidori: nucleo algo menor y rayos mucho mas largos.

    py -3 tools/modelos/lightning_cutter_textura.py <salida.png>      pinta la textura y su .mcmeta
    PIEZAS, GRUPOS                                                    lo que montar.py lleva a Blockbench

El modelo va A MITAD DE TAMANO (los rayos no cabrian en [-16, 32]): en el JSON, vfxModelScale 2. Las medidas de aqui son
las reales, en unidades de 1/16 de bloque; ESCALA las reduce al montar.

256 x 256 por fotograma, 2 pixeles por unidad real: cuatro abanicos de 104x104 en (0,0), (104,0), (0,104) y (104,104), y
la cara del nucleo, 11x11, en (208,0).

Los rayos salen a los lados y hacia atras, se abren en arco y caen hasta el suelo, como un paraguas (ficha 3.23: la carga
ante Zabuza). Con el brazo colgando, +Z va al suelo, -Z sube por el brazo, +Y va hacia delante y -Y hacia atras. Hacia
delante solo hay rayos cortos: en primera persona +Y es hacia arriba y taparian la mira.
"""
import sys

import numpy as np

from llamas import save
from rayos import FRAMES, fan, patch

ESCALA = 2
EDGE, LILAC = (96, 168, 240), (196, 170, 246)
SIDE, SIZE, BODY = 52, 104, 8.5                             # lado del plano (real); plano y halo en pixeles
CORE = 5.5
CENTRO = (8, 8, 8 - 3 / ESCALA)                             # 3 unidades reales detras de la palma, como el Chidori
DOWN, UP, RIGHT, LEFT = np.pi / 2, -np.pi / 2, 0.0, np.pi   # en la imagen, la Y crece hacia abajo

# (rumbo, desvio, largo, caida). En los tres primeros, abajo es el suelo. El de arriba es el que va pegado al antebrazo.
DOS_LADOS = ((RIGHT - 0.1, 0.2, 58, 1.8), (LEFT + 0.1, 0.2, 58, -1.8), (DOWN + 0.4, 0.5, 34, 0), (UP, 0.35, 22, 0))
ATRAS = ((LEFT + 0.35, 0.2, 56, -0.6), (LEFT - 0.45, 0.2, 50, -1.4), (RIGHT + 0.6, 0.3, 26, 0.9), (UP, 0.35, 20, 0))
TUMBADO = ((DOWN, 0.3, 46, 0), (DOWN + 1.1, 0.3, 40, 0), (DOWN - 1.1, 0.3, 40, 0), (UP, 1.0, 18, 0))     # abajo: atras
# (sitio, rayos, girado): el plano de lado tiene el suelo a la izquierda de su dibujo
FANS = (((0, 0), DOS_LADOS, False), ((0, 104), ATRAS, False), ((104, 0), ATRAS, True), ((104, 104), TUMBADO, False))
FACE = (0, 208)


def textura():
    rnd = np.random.default_rng(460)
    frames = []
    for f in range(FRAMES):
        img = np.zeros((256, 256, 4), np.uint8)
        for i, ((row, col), rays, turned) in enumerate(FANS):
            turn = f // len(FANS) % 2                       # la punta lila va cambiando de rayo; una por fotograma
            picture = fan(rnd, SIZE, rays[turn:] + rays[:turn], BODY, EDGE, LILAC if i == f % len(FANS) else None)
            img[row:row + SIZE, col:col + SIZE] = np.rot90(picture[:, ::-1], -1) if turned else picture
        img[FACE[0]:FACE[0] + 11, FACE[1]:FACE[1] + 11] = patch(rnd, 11, 11)
        frames.append(img)
    return frames


def uv(row, col, size, flip_u=False, flip_v=False):
    u, v = [col / 16, (col + size) / 16], [row / 16, (row + size) / 16]
    u, v = u[::-1] if flip_u else u, v[::-1] if flip_v else v
    return {"uv": [u[0], v[0], u[1], v[1]]}


def caja(name, rot=None):
    h = CORE / 2 / ESCALA
    return dict(name=name, g="nucleo", rot=[*rot, CENTRO] if rot else None,
                **{"from": [a - h for a in CENTRO], "to": [a + h for a in CENTRO]},
                faces={s: uv(*FACE, 11) for s in ("north", "south", "east", "west", "up", "down")})


def plano(name, thin, at, rot=None, flip=False):
    """Un abanico por el centro. thin: el eje sin grosor."""
    h, f = SIDE / 2 / ESCALA, lambda **k: uv(*at, SIZE, **k)
    lo, hi = [a - h for a in CENTRO], [a + h for a in CENTRO]
    lo[thin] = hi[thin] = CENTRO[thin]
    faces = {2: dict(south=f(flip_u=flip), north=f(flip_u=not flip)), 0: dict(east=f(), west=f(flip_u=True)),
             1: dict(up=f(flip_u=flip), down=f(flip_u=flip, flip_v=True))}[thin]
    return dict(name=name, g="rayos", rot=[*rot, CENTRO] if rot else None, faces=faces, **{"from": lo, "to": hi})


PIEZAS = [
    caja("nucleo"), caja("nucleo_giro_x", ("x", 45)), caja("nucleo_giro_y", ("y", 45)), caja("nucleo_giro_z", ("z", 45)),
    plano("rayos_dos_lados", 1, (0, 0)), plano("rayos_atras", 0, (104, 0)),
    plano("rayos_diagonal_a", 1, (0, 104), ("z", 45)), plano("rayos_diagonal_b", 1, (0, 104), ("z", -45), True),
    plano("rayos_tumbados", 2, (104, 104)),
]
GRUPOS = ["nucleo", "rayos"]

if __name__ == "__main__":
    save(textura(), sys.argv[1])
