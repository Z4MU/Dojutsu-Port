"""Textura y piezas del Cuerpo instantaneo de rayo (DJT-294): cuatro rayos cruzados que se cierran en un haz y en una chispa.

    py -3 tools/modelos/lightning_instantaneous_body_textura.py <salida.png>      pinta la textura
    piezas(f), GRUPOS                                                             el fotograma f, de 0 a 6

Al irse: abiertos, juntos, haz, chispa. Al llegar hay un cuerpo en medio que taparia el haz: los rayos lo rodean, se abren
hacia fuera y se deshacen ("arrivalFrames": 3). Los fotogramas son MODELOS, no textura animada: asi empiezan siempre por el primero. Todos usan la misma textura.

Va A MITAD DE TAMANO, con vfxModelScale 2; las medidas de aqui son las reales, en 1/16 de bloque, y el suelo es y = 0.
256 x 256, 2 pixeles por unidad: tiras de 24x72; desde la fila 144, luz del suelo (64x64) y dos chispas (48x24).
"""
import sys

import numpy as np
from PIL import Image

from rayos import SKY, WHITE, bolt, draw

ESCALA = 2
EDGE, GLOW = (56, 132, 240), (72, 120, 200)
ANCHO, ALTO, SUELO, PECHO = 12, 36, 32, 20
FOTOGRAMAS = ("abiertos", "juntos", "haz", "chispa", "rodean", "estallan", "deshechos")
TIRAS = {"abiertos": 0, "juntos": 4, "deshechos": 8, "haz": 12, "rodean": 4, "estallan": 0}
ALTURA = {"abiertos": (70, 66, 71, 63), "juntos": (68, 62, 66, 60), "deshechos": (70, 66, 71, 63), "haz": (70, 66)}
# Donde nace cada rayo (x, z) y hacia donde se vence: con 22,5 grados se cruzan a media altura y no parecen una jaula.
SITIOS = ((-9, 2, "z", -22.5), (9, -2, "z", 22.5), (2, 8, "x", -22.5), (-2, -8, "x", 22.5))
# Al llegar: por fuera del cuerpo, y vencidos hacia fuera.
FUERA = ((-10, 4, "z", 22.5), (10, -3, "z", -22.5), (5, 8, "x", 22.5), (-5, -8, "x", -22.5))
ARRIBA = -np.pi / 2


def rayo(rnd, kind, alto):
    """Un rayo quebrado que sube desde el centro del borde de abajo: tramos rectos que cambian de lado de golpe."""
    w, h = ANCHO * 2, ALTO * 2
    img = np.zeros((h, w, 4), np.uint8)
    line, y, side, sway = [np.array((w / 2, h))], h, rnd.choice((-1, 1)), (1, 3) if kind == "haz" else (1.5, 6)
    while y > h - alto + 5:
        y = max(y - rnd.uniform(7, 14), h - alto)
        line.append(np.array((w / 2 + side * rnd.uniform(*sway), y)))
        side = -side if rnd.random() < 0.85 else side
    if kind == "deshechos":
        for a in range(0, len(line) - 1, 2):
            draw(img, line[a:a + 2], EDGE, 0.5)
            draw(img, line[a:a + 2], SKY)
        return img
    twigs = [] if kind == "haz" else [bolt(rnd, line[k], ARRIBA + s * rnd.uniform(0.7, 1.0), rnd.uniform(6, 10), 4, 0.5)
                                      for k, s in ((2, 1), (4, -1)) if len(line) > k + 1]
    low = line[:len(line) * 2 // 3 + 1]
    draw(img, low, GLOW, 2.5)
    for part in twigs + [line]:
        draw(img, part, EDGE, 1.0 if part is line else 0.5)
    draw(img, low, EDGE, 1.5)
    for part in twigs + [line]:
        draw(img, part[-2:], SKY)
        draw(img, part[:-1], WHITE)
    draw(img, low, WHITE, 0.5)
    return img


def chispa(rnd):
    """Lo que queda del haz: una chispa tumbada, con las puntas afiladas."""
    img = np.zeros((24, 48, 4), np.uint8)
    c = np.array((24, 12.0))
    for colour, width, cut in ((GLOW, 2.5, 0.45), (EDGE, 1.0, 1.0), (WHITE, 0.0, 0.8), (WHITE, 1.0, 0.3)):
        for tip in ((-21, 2), (21, -3), (-7, -8), (8, 7)):
            mid = np.array(tip) * 0.5 + (0, 2 * np.sign(tip[0]))
            draw(img, [c, c + mid * cut, c + np.array(tip) * cut], colour, width)
    return img


def suelo(rnd):
    """Luz azul plana: una mancha rota que se aclara hacia fuera."""
    n = SUELO * 2
    y, x = np.mgrid[0:n, 0:n] + 0.5 - SUELO
    r, a = np.hypot(x, y), np.arctan2(y, x)
    edge = 21 + 3 * np.sin(3 * a + 1) + 3 * np.sin(5 * a)
    img = np.zeros((n, n, 4), np.uint8)
    img[rnd.random((n, n)) < np.clip((edge - r) / 14, 0, 0.75)] = GLOW + (255,)
    img[rnd.random((n, n)) < np.clip((edge - 9 - r) / 14, 0, 0.5)] = EDGE + (255,)
    return img


def textura():
    rnd = np.random.default_rng(304)
    img = np.zeros((256, 256, 4), np.uint8)
    for kind in ALTURA:
        first = TIRAS[kind]
        for i, alto in enumerate(ALTURA[kind]):
            row, col = casilla(first + i)
            img[row:row + 72, col:col + 24] = rayo(rnd, kind, alto)
    img[144:208, 0:64] = suelo(rnd)
    img[144:168, 64:112], img[168:192, 64:112] = chispa(rnd), chispa(rnd)[::-1]
    return img


def casilla(i):
    return i // 8 * 72, i % 8 * 24


def uv(col, row, w, h, flip=False):
    a, b, c, d = col / 16, row / 16, (col + w) / 16, (row + h) / 16
    return {"uv": [c, b, a, d] if flip else [a, b, c, d]}


def cruz(name, x, z, w, y, h, first, second, rot=None):
    """Dos planos en cruz. first, second: (columna, fila, ancho, alto) de lo que lleva cada uno."""
    m = lambda p: [8 + v / ESCALA for v in p]
    rot = [*rot, m((x, 0, z))] if rot else None
    return [dict(name=name + "_a", g="rayos", rot=rot, faces=dict(south=uv(*first), north=uv(*first, True)),
                 **{"from": m((x - w / 2, y, z)), "to": m((x + w / 2, y + h, z))}),
            dict(name=name + "_b", g="rayos", rot=rot, faces=dict(east=uv(*second), west=uv(*second, True)),
                 **{"from": m((x, y, z - w / 2)), "to": m((x, y + h, z + w / 2))})]


def piezas(f):
    kind = FOTOGRAMAS[f]
    if kind == "chispa":
        return cruz("chispa", 0, 0, 24, PECHO - 6, 12, (64, 144, 48, 24), (64, 168, 48, 24), ("y", 22.5))
    strip = lambda i: (*casilla(TIRAS[kind] + i)[::-1], 24, 72)
    if kind == "haz":
        out = cruz("haz", 0, 0, ANCHO, 0, ALTO, strip(0), strip(1), ("y", 22.5))
    else:
        out = []
        for i, (x, z, axis, angle) in enumerate(SITIOS if f < 4 else FUERA):
            if kind == "juntos":
                out += cruz("rayo_%d" % i, x * 0.45, z * 0.45, ANCHO, 0, ALTO, strip(i), strip(i), ("y", 22.5))
            elif kind == "rodean":
                out += cruz("rayo_%d" % i, x, z, ANCHO, 0, ALTO, strip(i), strip(i), ("y", 22.5))
            else:
                out += cruz("rayo_%d" % i, x, z, ANCHO, 0, ALTO, strip(i), strip(i), (axis, angle))
    h = SUELO / 2 * {"abiertos": 1, "juntos": 0.8, "haz": 0.5, "rodean": 0.8, "estallan": 1, "deshechos": 0.7}[kind]
    m = lambda p: [8 + v / ESCALA for v in p]
    return out + [dict(name="luz", g="suelo", rot=None, faces=dict(up=uv(0, 144, 64, 64), down=uv(0, 144, 64, 64)),
                       **{"from": m((-h, 0.3, -h)), "to": m((h, 0.3, h))})]


GRUPOS = ["rayos", "suelo"]

if __name__ == "__main__":
    Image.fromarray(textura()).save(sys.argv[1])
