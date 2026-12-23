"""Textura animada y piezas de Drilling Hand of Sage Lightning (DJT-293): bola enorme de puas finas alrededor del puno.

    py -3 tools/modelos/drilling_hand_of_sage_lightning_textura.py <salida.png>      pinta la textura y su .mcmeta
    PIEZAS, GRUPOS                                                                   lo que montar.py lleva a Blockbench

A pesar del nombre no hay taladro (ficha 3.25). Es la mas blanca de las cuatro de mano: el azul, solo en las puntas.

Va A MITAD DE TAMANO, con vfxModelScale 2; las medidas de aqui son las reales, en 1/16 de bloque.
256 x 256 por fotograma, 2 pixeles por unidad real: cinco cuadros de 80x80 (tres arriba, dos debajo) y dos caras de la bola
de 20x20 en (0,160) y (24,160).

Con el brazo colgando, -Z sube por el brazo: los rayos gruesos salen hacia arriba y a los lados.
"""
import sys

import numpy as np

from llamas import save
from rayos import FRAMES, WHITE, arch, bolt, draw

ESCALA = 2
PALE, SOFT, EDGE = (236, 242, 252), (192, 216, 240), (112, 160, 220)
SIDE, SIZE = 40, 80                                         # lado del plano (real) y en pixeles
CORE = 10                                                   # lado de los cubos; cruzados a 45 grados, bola de unas 14
CENTRO = (8, 8, 8 - 3 / ESCALA)
UP, RIGHT, LEFT = -np.pi / 2, 0.0, np.pi                    # en la imagen, la Y crece hacia abajo

# rayos gruesos de cada cuadro: (rumbo, caida)
RAYOS = (((RIGHT - 0.6, 0.5), (LEFT + 0.6, -0.5)), ((UP + 0.7, 0.5),), ((UP - 0.6, 0),), (), ())
GIRADO = 1                                                  # el plano de lado tiene -Z a la derecha de su dibujo


def puas(rnd, rays):
    """Corona de puas finas que asoma tras la bola, y los rayos gruesos por encima."""
    img, c = np.zeros((SIZE, SIZE, 4), np.uint8), SIZE / 2
    y, x = np.mgrid[0:SIZE, 0:SIZE] + 0.5 - c
    turn, r = np.arctan2(y, x), np.hypot(x, y)
    count, first = 16, rnd.uniform(0, 6.3)
    for i in range(count):
        a = first + (i + rnd.uniform(-0.25, 0.25)) * 2 * np.pi / count
        tip = rnd.uniform(21, 31)
        off = np.abs((turn - a + np.pi) % (2 * np.pi) - np.pi) * r
        width = 2.2 * (1 - (r - 10) / (tip - 10))           # ancha en la bola, un pixel en la punta
        body = (r > 8) & (r < tip) & (off < np.maximum(width, 0.55))
        img[body] = WHITE + (255,)
        img[body & (r > tip - 9)] = SOFT + (255,)
        img[body & (r > tip - 4)] = EDGE + (255,)
    lines = []
    for angle, droop in rays:
        a = angle + rnd.uniform(-0.3, 0.3)
        lines.append(arch(rnd, (c + np.cos(a) * 11, c + np.sin(a) * 11), a, rnd.uniform(24, 28), droop, 7))
    for line in lines:
        draw(img, line, EDGE, 1.0)
        draw(img, line[:len(line) // 2 + 1], EDGE, 2.0)
    for line in lines:
        draw(img, line, WHITE)
        draw(img, line[:-1], WHITE, 0.5)
        draw(img, line[:len(line) // 2 + 1], WHITE, 1.0)
    return img


def cara(rnd):
    """Un trozo de bola: blanca, con hebras palidas que saltan."""
    img = np.zeros((20, 20, 4), np.uint8)
    img[:] = WHITE + (255,)
    for i in range(9):
        line = bolt(rnd, rnd.uniform(1, 19, 2), rnd.uniform(0, 6.3), rnd.uniform(5, 11), 3)
        draw(img, line, SOFT if i > 3 else PALE)
    return img


def textura():
    rnd = np.random.default_rng(465)
    frames = []
    for _ in range(FRAMES):
        img = np.zeros((256, 256, 4), np.uint8)
        for i, rays in enumerate(RAYOS):
            picture = puas(rnd, rays)
            row, col = i // 3 * SIZE, i % 3 * SIZE
            img[row:row + SIZE, col:col + SIZE] = np.rot90(picture, -1) if i == GIRADO else picture
        img[160:180, 0:20], img[160:180, 24:44] = cara(rnd), cara(rnd)
        frames.append(img)
    return frames


def uv(row, col, size, flip_u=False, flip_v=False):
    u, v = [col / 16, (col + size) / 16], [row / 16, (row + size) / 16]
    u, v = u[::-1] if flip_u else u, v[::-1] if flip_v else v
    return {"uv": [u[0], v[0], u[1], v[1]]}


def caja(name, rot=None):
    h = CORE / 2 / ESCALA
    return dict(name=name, g="bola", rot=[*rot, CENTRO] if rot else None,
                **{"from": [a - h for a in CENTRO], "to": [a + h for a in CENTRO]},
                faces={s: uv(160, i % 2 * 24, 20, i > 2) for i, s in
                       enumerate(("north", "south", "east", "west", "up", "down"))})


def plano(name, thin, cell, rot=None, flip=False):
    h = SIDE / 2 / ESCALA
    f = lambda **k: uv(cell // 3 * SIZE, cell % 3 * SIZE, SIZE, **k)
    lo, hi = [a - h for a in CENTRO], [a + h for a in CENTRO]
    lo[thin] = hi[thin] = CENTRO[thin]
    faces = {2: dict(south=f(flip_u=flip), north=f(flip_u=not flip)), 0: dict(east=f(), west=f(flip_u=True)),
             1: dict(up=f(flip_u=flip), down=f(flip_u=flip, flip_v=True))}[thin]
    return dict(name=name, g="puas", rot=[*rot, CENTRO] if rot else None, faces=faces, **{"from": lo, "to": hi})


PIEZAS = [
    caja("bola"), caja("bola_giro_x", ("x", 45)), caja("bola_giro_y", ("y", 45)), caja("bola_giro_z", ("z", 45)),
    plano("puas_dos_lados", 1, 0), plano("puas_atras", 0, 1), plano("puas_diagonal_a", 1, 2, ("z", 45)),
    plano("puas_diagonal_b", 1, 3, ("z", -45)), plano("puas_tumbadas", 2, 4),
    plano("puas_inclinadas_a", 2, 3, ("x", 45), True), plano("puas_inclinadas_b", 2, 4, ("x", -45), True),
]
GRUPOS = ["bola", "puas"]

if __name__ == "__main__":
    save(textura(), sys.argv[1])
