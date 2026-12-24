"""Textura y piezas del Kirin (DJT-295): un dragon de rayo que baja de las nubes con la boca abierta y acaba en una columna.

    py -3 tools/modelos/kirin_textura.py <salida.png>      pinta la textura
    piezas(f), GRUPOS                                      el dibujo f de MODELOS

Las medidas van en unidades del modelo, desde su centro: de -24 a 24. Con vfxModelScale 5 son 15 bloques de alto. El dragon va de
frente a quien mira, en laminas una delante de otra (de atras adelante: cuello, melena, boca, mandibula, cara, morro, garras).
Lineas casi blancas de borde cian y relleno cian translucido; el ojo es lo unico que no es cian.
"""
import sys

import numpy as np
from PIL import Image, ImageDraw

from rayos import WHITE, bolt, draw

FRAMES, LADO, PX = 8, 256, 2
CYAN, DEEP, RED, NIGHT = (72, 208, 248), (32, 120, 216), (204, 48, 36), (8, 16, 40)
FILL, FAINT, MOUTH = (56, 176, 232, 84), (56, 176, 232, 48), (6, 14, 40, 225)
MODELOS = ("asoma", "abierto", "columna", "hilo", "restos")
GRUPOS = ["cuello", "melena", "cabeza", "garras", "rayos"]


class Lienzo:
    """Un hueco de w x h pixeles centrado en (0, 0) unidades, a px pixeles por unidad."""

    def __init__(self, rnd, w, h, px=PX):
        self.rnd, self.w, self.h, self.px, self.lines = rnd, w, h, px, []
        self.img = np.zeros((h, w, 4), np.uint8)

    def pixel(self, p):
        return np.array((self.w / 2 + p[0] * self.px, self.h / 2 - p[1] * self.px))

    def relleno(self, pts, colour):
        im = Image.fromarray(self.img)
        ImageDraw.Draw(im).polygon([tuple(self.pixel(p)) for p in pts], fill=colour)
        self.img = np.array(im)

    def linea(self, pts, wide=1.0, core=0.0, sway=1.0):
        """Linea quebrada que pasa por los puntos; core None: fina y solo azul."""
        out = []
        for a, b in zip(pts, pts[1:]):
            a, b = self.pixel(a), self.pixel(b)
            n = max(1, int(round(np.hypot(*(b - a)) / 5)))
            out += [a + (b - a) * k / n + (self.rnd.uniform(-sway, sway, 2) if k else 0) for k in range(n)]
        self.lines.append((out + [b], wide, core))

    def doble(self, pts, *args, **kw):
        """La misma linea a los dos lados: la cara es simetrica, pero cada lado tiembla por su cuenta."""
        for s in (-1, 1):
            self.linea([(s * x, y) for x, y in pts], *args, **kw)

    def pinta(self):
        for pts, wide, core in self.lines:
            draw(self.img, pts, DEEP if core is None else CYAN, 0 if core is None else wide)
        for pts, wide, core in self.lines:
            if core is not None:
                draw(self.img, pts, WHITE, core)
        return self.img


def espejo(pts):
    return pts + [(-x, y) for x, y in reversed(pts)]


# ---- el dragon, de frente. Cada dibujo, en unidades desde el centro de su lamina ------------------------------------------
def cara(rnd, w, h):
    """26 x 24: frente, cenio, ojos y mejillas de pelo en pico."""
    c = Lienzo(rnd, w, h, 3)
    half = [(0, 8), (2.5, 10.5), (4, 8), (8, 11.5), (8.5, 7), (12.5, 6), (10, 2.5), (11.5, -1), (8, -2.5), (8.5, -6.5), (5.5, -6), (4, -9)]
    c.relleno(espejo(half), FILL)
    c.doble(half)
    c.doble([(2, 1.4), (5.5, 4), (10, 7)], 1.0, 0.5, sway=0.5)                       # el cenio
    c.doble([(1.5, 10), (2.5, 6), (1, 2)], core=None)
    c.doble([(4.5, -4), (6.5, -2), (9, -0.5)], core=None)
    img = c.pinta()
    im = Image.fromarray(img)
    d = ImageDraw.Draw(im)
    for s in (-1, 1):
        eye = [(2.8, 1), (9.2, 5.2), (8.4, 2.2), (5.4, 0.2)]
        d.polygon([tuple(c.pixel((s * x, y))) for x, y in eye], fill=NIGHT + (255,))
        x, y = c.pixel((s * 6.2, 2.2))
        d.rectangle([x - 2, y - 2, x + 2, y + 2], fill=RED + (255,))
    return np.array(im)


def morro(rnd, w, h):
    """15 x 14: hocico largo que se ensancha hacia abajo, con la nariz al final y la fila de dientes de arriba."""
    c = Lienzo(rnd, w, h, 3)
    half = [(0, 6.4), (1.8, 6), (2.2, 2), (3.4, -1), (6.6, -1.6), (7, -3.6), (3, -3.4), (0, -4)]
    c.relleno(espejo(half), FILL)
    for x in (-5.8, -3.5, -1.2, 1.2, 3.5, 5.8):
        c.relleno([(x - 1, -3.4), (x + 1, -3.4), (x, -6.8 if abs(x) > 5 else -5.3)], WHITE + (255,))
    c.doble(half, sway=0.6)
    for y in (4, 2, 0):                                                                   # arrugas del hocico
        c.linea([(-2, y + 0.8), (0, y), (2, y + 0.8)], core=None, sway=0.3)
    img = c.pinta()
    for s in (-1, 1):
        x, y = c.pixel((s * 4.3, -2.2))
        yy, xx = np.mgrid[0:h, 0:w] + 0.5
        img[np.hypot((xx - x) / 1.4, yy - y) < 1.9] = NIGHT + (255,)
    return img


def mandibula(rnd, w, h):
    """18 x 10: cuadrada, con colmillos en zigzag."""
    c = Lienzo(rnd, w, h, 3)
    half = [(7.8, 4), (8, -1), (5.5, -4), (0, -4.3)]
    c.relleno(espejo([(6, 1), (7.8, 4), (8, -1), (5.5, -4), (0, -4.3)]), FILL)
    for x in (-5.4, -2.8, 0, 2.8, 5.4):
        c.relleno([(x - 1.3, -0.6), (x + 1.3, -0.6), (x, 3.4 if abs(x) > 5 else 1.6)], WHITE + (255,))
    c.doble(half, sway=0.6)
    c.linea([(-6.5, 0.4), (-5.4, -0.8), (0, -1.2), (5.4, -0.8), (6.5, 0.4)], 0.5, sway=0.4)
    return c.pinta()


def boca(rnd, w, h):
    """14 x 12: el hueco oscuro, con una chispa al fondo."""
    c = Lienzo(rnd, w, h, 3)
    c.relleno(espejo([(0, 6), (6.5, 6), (6.6, -4), (4, -6), (0, -6)]), MOUTH)
    c.linea([(rnd.uniform(-4, -2), 3), (0, 0), (rnd.uniform(2, 4), -4)], core=None)
    return c.pinta()


def melena(rnd, w, h):
    """44 x 40: mechones quebrados alrededor de toda la cara. Es lo que mas silueta da."""
    c = Lienzo(rnd, w, h)
    for a in np.radians((-52, -32, -13, 6, 25, 43, 61, 80)):
        for s in (-1, 1):
            u, v = np.array((s * np.cos(a), np.sin(a))), np.array((-np.sin(a) * s, np.cos(a)))
            long = rnd.uniform(0.8, 1.0) * 20.5
            base, mid, tip = u * 6, u * long * 0.62 + v * 2.4, u * long * 0.95 + (0, 1.5)
            a1, b1 = base + v * 2.4, base - v * 2.4
            c.relleno([a1, mid, tip, mid - v * 3.2, b1], FAINT)
            c.linea([a1, mid, tip], 1.0)
            c.linea([tip, mid - v * 3.2, b1], 0.5)
    return c.pinta()


def cuello(rnd, w, h):
    """20 x 30: grueso, con escamas, y arriba se deshace en lineas."""
    c = Lienzo(rnd, w, h, 3)
    c.relleno(espejo([(7.5, -15), (8, -6), (6.5, 2), (7, 7)]), FAINT)
    c.doble([(7.5, -15), (8, -6), (6.5, 2), (7.5, 8), (6, 14.5)])
    for y in (-11, -7, -3, 1, 5):
        c.linea([(-7, y + 1.5), (-3, y - 1), (3, y - 1), (7, y + 1.5)], core=None)
    for x in (-3.5, 0, 3.5):
        c.linea([(x, 4), (x + rnd.uniform(-2, 2), 9), (x + rnd.uniform(-2, 2), 14)], 0.5)
    return c.pinta()


def garra(rnd, w, h):
    """18 x 26: el brazo sale de detras de la melena, dobla el codo hacia fuera y acaba en una garra grande de tres unas."""
    c = Lienzo(rnd, w, h, 3)
    c.relleno([(-9, 9), (3, 12), (7.5, 8.5), (6.4, 0), (1.4, 0), (2.4, 6.5), (-9, 4)], FILL)
    c.linea([(-9, 9), (3, 12), (7.5, 8.5), (6.4, 0)])
    c.linea([(-9, 4), (2.4, 6.5), (1.4, 0)])
    palm = [(1.4, 0), (-3.4, -2), (-4, -5), (0, -6.6), (5, -6.6), (8, -4.4), (6.4, 0)]
    c.relleno(palm, FILL)
    c.linea(palm, sway=0.6)
    for a, b, tip in (((-4.4, -3.6), (-1.4, -6.4), (-6, -11.8)), ((0, -6.4), (3.6, -6.6), (1, -12.8)), ((4.8, -6.4), (8.2, -4.4), (7.6, -11.8))):
        c.relleno([a, b, tip], WHITE + (255,))
        c.linea([a, tip, b], 0.5, sway=0.3)
    return c.pinta()


def bigote(rnd, w, h):
    """20 x 32: sale del borde de abajo, junto a la nariz, y sube en rizo."""
    c = Lienzo(rnd, w, h, 1)
    c.linea([(-9, -15), (-1, -11), (4, -3), (2, 6), (7, 14)], 0.5)
    return c.pinta()


# ---- los demas rayos -----------------------------------------------------------------------------------------------------
def chorro(rnd, w, h):
    """Rayo suelto que nace en el centro del borde de abajo y sube."""
    c = Lienzo(rnd, w, h)
    t, half, side = h / 2 / PX, w / 2 / PX, rnd.choice((-1, 1))
    pts, y = [(0, -t)], -t
    while y < t - 4:
        y = min(t - 0.5, y + rnd.uniform(4, 8))
        pts.append((side * rnd.uniform(0.1, 0.55) * half, y))
        side = -side
    for k in range(1, len(pts) - 1, 2):
        x, y = pts[k]
        c.linea([(x, y), (np.sign(x) * half * 0.85, y + 3.5)], 0.5)
    c.linea(pts)
    c.linea(pts[:len(pts) // 2 + 1], 1.5, 0.5)
    return c.pinta()


def haz(rnd, w, h):
    """La columna: blanca, con el borde azul mordido."""
    img = np.zeros((h, w, 4), np.uint8)
    rows, x = np.arange(h) + 0.5, np.arange(w)[None] + 0.5
    ys = np.linspace(0, h, 15)
    lo, hi = [np.interp(rows, ys, edge + rnd.uniform(-1.8, 1.8, 15))[:, None] for edge in (w * 0.24, w * 0.76)]
    for extra, colour in ((3.5, DEEP), (2, CYAN), (0, WHITE)):
        img[(x > lo - extra) & (x < hi + extra)] = colour + (255,)
    return img


def suelo(rnd, w, h):
    """Rayos que corren por el suelo desde el centro."""
    img = np.zeros((h, w, 4), np.uint8)
    arms = [bolt(rnd, (w / 2, h / 2), a + rnd.uniform(-0.2, 0.2), w * rnd.uniform(0.32, 0.46), 7, 0.55) for a in np.arange(9) * 2 * np.pi / 9]
    for part in arms:
        draw(img, part, CYAN, 1.0)
    for part in arms:
        draw(img, part[:-1], WHITE)
    return img


# nombre -> (columna, fila, ancho, alto, dibujo)
HUECOS = {
    "melena": (0, 0, 88, 80, melena), "cara": (88, 0, 78, 72, cara), "cuello": (166, 0, 60, 90, cuello), "haz": (226, 0, 24, 96, haz),
    "hilo": (0, 96, 24, 96, chorro), "hilo2": (24, 96, 24, 96, chorro), "garra": (48, 96, 54, 78, garra),
    "suelo": (102, 96, 64, 64, suelo), "restos": (166, 96, 64, 64, suelo), "morro": (102, 162, 45, 42, morro), "boca": (150, 162, 42, 36, boca),
    "crin0": (0, 192, 20, 64, chorro), "crin1": (20, 192, 20, 64, chorro), "crin2": (40, 192, 20, 64, chorro), "crin3": (60, 192, 20, 64, chorro),
    "mandibula": (150, 198, 54, 30, mandibula), "bigote": (80, 192, 20, 32, bigote),
}


def textura():
    rnd = np.random.default_rng(305)
    img = np.zeros((LADO * FRAMES, LADO, 4), np.uint8)
    for f in range(FRAMES):
        for col, row, w, h, paint in HUECOS.values():
            img[f * LADO + row:f * LADO + row + h, col:col + w] = paint(rnd, w, h)
    return img


# ---- piezas -------------------------------------------------------------------------------------------------------------
def uv(name, flip=False):
    c, r, w, h, _ = HUECOS[name]
    k = LADO / 16
    a, b, c, d = c / k, r / k, (c + w) / k, (r + h) / k
    return {"uv": [c, b, a, d] if flip else [a, b, c, d]}


def pieza(name, g, lo, hi, faces, rot=None):
    m = lambda p: [round(8 + v, 3) for v in p]
    return dict(name=name, g=g, rot=[rot[0], rot[1], m(rot[2])] if rot else None, faces=faces, **{"from": m(lo), "to": m(hi)})


def lamina(name, g, x, y, z, w, h, tile, rot=None, plane="z"):
    """Un dibujo plano: centro del borde de abajo en (x, y, z), de w x h. plane: el eje al que mira."""
    if plane == "z":
        lo, hi, faces = (x - w / 2, y, z), (x + w / 2, y + h, z), dict(south=uv(tile), north=uv(tile, True))
    else:
        lo, hi, faces = (x, y, z - w / 2), (x, y + h, z + w / 2), dict(east=uv(tile), west=uv(tile, True))
    return pieza(name, g, lo, hi, faces, (*rot, (x, y, z)) if rot else None)


def dragon(kind):
    """Asoma con la boca entreabierta; al bajar cae la mandibula y se ve el hueco oscuro."""
    low = -20.5 if kind == "asoma" else -24
    e = [lamina("cuello", "cuello", 0, -6, -11, 20, 30, "cuello"), lamina("melena", "melena", 0, -17, -5, 38, 40, "melena"),
         lamina("melena_2", "melena", 0, -13, -2.5, 32, 31, "melena"),
         lamina("boca", "cabeza", 0, low + 4, 0, 13, -12.3 - low - 4, "boca"),
         lamina("mandibula", "cabeza", 0, low, 2, 16, 10, "mandibula"), lamina("cara", "cabeza", 0, -12, 3, 26, 24, "cara"),
         lamina("morro", "cabeza", 0, -16, 7, 15, 14, "morro")]
    for s in (-1, 1):
        n = "ab"[s > 0]
        pair = [lamina("garra_" + n, "garras", 14.9 * s, -22, -7.5, 18, 26, "garra"), lamina("bigote_" + n, "cabeza", 11 * s, -12.5, 6, 10, 16, "bigote")]
        for face in (f for piece in pair for f in piece["faces"].values()):
            if s < 0:
                face["uv"] = [face["uv"][k] for k in (2, 1, 0, 3)]
        e += pair
    return e


def columna(kind):
    r, tiles, ground, size = {"columna": (9, ("haz", "haz"), "suelo", 20), "hilo": (5, ("haz", "haz"), "suelo", 24),
                              "restos": (6, ("hilo", "hilo2"), "restos", 24)}[kind]
    e = []
    for i, ang in enumerate((0, 45) if kind != "restos" else (22.5,)):
        for t, plane in zip(tiles, "zx"):
            e.append(lamina("columna_%d%s" % (i, plane), "rayos", 0, -24, 0, r * 2, 48, t, ("y", ang), plane))
    if kind == "columna":
        for i, (x, z, axis, ang) in enumerate(((4, 0, "z", -45), (-4, 0, "z", 45), (0, 4, "x", 45), (0, -4, "x", -45))):
            e.append(lamina("rama_%d" % i, "rayos", x, -23, z, 7, 18, "crin%d" % i, (axis, ang), axis if axis == "z" else "x"))
    face = uv(ground)
    e.append(pieza("suelo", "rayos", (-size, -23.9, -size), (size, -23.9, size), dict(up=face, down=face)))
    return e


def piezas(f):
    kind = MODELOS[f]
    return dragon(kind) if kind in ("asoma", "abierto") else columna(kind)


if __name__ == "__main__":
    Image.fromarray(textura()).save(sys.argv[1])
