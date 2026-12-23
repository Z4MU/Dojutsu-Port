"""Textura animada y piezas de Lightning Bolt (DJT-292): el golpe mas debil. Chispas sueltas por la mano, sin nucleo.

    py -3 tools/modelos/lightning_bolt_textura.py <salida.png>      pinta la textura y su .mcmeta
    PIEZAS, GRUPOS                                                  lo que montar.py lleva a Blockbench

64 x 64 por fotograma, 2 pixeles por unidad de modelo: nueve casillas de 20x20 con una chispa cada una. Las cuatro
que rodean la mano la llevan siempre, para que se vea alguna desde cualquier lado; las demas faltan a ratos.

Va con vfxModelScale 1.25. La mano mide 4 unidades y acaba 2 detras de la palma, ya escaladas. Cuatro planos la rodean, uno tapa la punta de los dedos y
tres salen de ella.
"""
import sys

import numpy as np

from llamas import save
from rayos import FRAMES, SKY, WHITE, bolt, draw

SIDE, SIZE = 10, 20                                         # lado del plano en unidades y en pixeles
ESCALA = 1.25
X, Y, DEDOS = 8, 8, 8 - 2 / ESCALA                          # eje de la mano y punta de los dedos
FUERA = 2.6 / ESCALA                                        # de ese eje a los planos que la rodean


def chispa(rnd, out, blank):
    """Una linea quebrada corta. out: nace en el centro (los dedos) y sale; si no, cruza la casilla por donde caiga.
    blank: probabilidad de que no haya ninguna."""
    img, c = np.zeros((SIZE, SIZE, 4), np.uint8), SIZE / 2
    if rnd.random() < blank:
        return img
    a = rnd.uniform(0, 2 * np.pi)
    if out:
        line = bolt(rnd, (c, c), a, rnd.uniform(8, 10), 3)
    else:
        start = (c - np.cos(a) * 7 + rnd.uniform(-2, 2), c - np.sin(a) * 7 + rnd.uniform(-2, 2))
        line = bolt(rnd, start, a, rnd.uniform(11, 15), 3)
    draw(img, line[:-1], SKY, 0.5)
    draw(img, line, SKY)
    draw(img, line[:-1], WHITE)
    return img


def textura():
    rnd = np.random.default_rng(302)
    frames = []
    for _ in range(FRAMES):
        img = np.zeros((64, 64, 4), np.uint8)
        for i in range(9):
            row, col = i // 3 * SIZE, i % 3 * SIZE
            img[row:row + SIZE, col:col + SIZE] = chispa(rnd, i > 4, 0.0 if i < 4 else 0.25)
        frames.append(img)
    return frames


def plano(name, cell, thin, centre, rot=None):
    """Un cuadro de una casilla, visible por las dos caras. thin: el eje sin grosor."""
    u, v = cell % 3 * SIZE / 4, cell // 3 * SIZE / 4
    uv, mirror = [u, v, u + SIZE / 4, v + SIZE / 4], [u + SIZE / 4, v, u, v + SIZE / 4]
    flipped = [u, v + SIZE / 4, u + SIZE / 4, v]            # la cara de abajo tiene la V al reves que la de arriba
    lo, hi = [a - SIDE / 2 for a in centre], [a + SIDE / 2 for a in centre]
    lo[thin] = hi[thin] = centre[thin]
    a, b = (("east", "west"), ("up", "down"), ("south", "north"))[thin]
    return dict(name=name, g="chispas", rot=[*rot, centre] if rot else None, **{"from": lo, "to": hi},
                faces={a: {"uv": uv}, b: {"uv": flipped if thin == 1 else mirror}})


PIEZAS = [
    plano("chispa_fuera", 0, 0, (X + FUERA, Y, DEDOS - 1.5)), plano("chispa_dentro", 1, 0, (X - FUERA, Y, DEDOS - 1.5)),
    plano("chispa_delante", 2, 1, (X, Y + FUERA, DEDOS - 1.5)), plano("chispa_detras", 3, 1, (X, Y - FUERA, DEDOS - 1.5)),
    plano("chispa_dedos", 4, 2, (X, Y, DEDOS + 0.7)),
    plano("punta_a", 5, 0, (X, Y, DEDOS)), plano("punta_b", 6, 1, (X, Y, DEDOS), ("z", 45)),
    plano("punta_c", 7, 1, (X, Y, DEDOS), ("z", -45)), plano("punta_d", 8, 1, (X, Y, DEDOS)),
]
GRUPOS = ["chispas"]

if __name__ == "__main__":
    save(textura(), sys.argv[1])
