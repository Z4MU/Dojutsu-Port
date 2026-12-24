"""Textura y piezas de Tiger Scissors (DJT-296): un cepo de caza hecho de rayo que brota del suelo y se cierra sobre la victima.

    py -3 tools/modelos/tiger_scissors_textura.py <salida.png>      pinta la textura
    piezas(f), GRUPOS                                               el dibujo f de MODELOS

Medidas en 1/16 de bloque, con el suelo en y = 0 y vfxModelScale 1.5. Cada mandibula se describe de pie, como (x, alto, hacia
dentro), y se inclina entera sobre su bisagra: tumbada, a 45 grados y vencida 22,5 hacia la victima. Las dos muerden a la
altura del pecho, con los dientes alternados.
"""
import sys

import numpy as np
from PIL import Image, ImageDraw

from rayos import WHITE, bolt, draw

ESCALA, FRAMES, LADO, PX = 1.5, 8, 128, 2
SKY, BLUE, DEEP = (150, 220, 255), (64, 148, 248), (32, 84, 200)
MODELOS = ("abierto", "medio", "cerrado", "restos")
GRUPOS = ["mandibula_a", "mandibula_b", "suelo", "rayos"]
BISAGRA = 9


# ---- dibujos -------------------------------------------------------------------------------------------------------------
def barra(rnd, w, h):
    """Barra de rayo macizo: borde azul mordido, celeste y un nervio blanco que tiembla."""
    img = np.zeros((h, w, 4), np.uint8)
    img[:] = BLUE + (255,)
    img[1:-1, 1:-1] = SKY + (255,)
    y, step = h / 2, 5
    pts = [np.array((x, y + rnd.uniform(-1, 1) * (h / 2 - 2))) for x in range(0, w + step, step)]
    draw(img, pts, WHITE, 1.0)
    for x in rnd.integers(0, w, w // 8):
        img[rnd.choice((0, h - 1)), x] = DEEP + (255,)
    return img


def diente(rnd, w, h):
    """Punta que sale del borde de la izquierda."""
    im = Image.new("RGBA", (w, h))
    d = ImageDraw.Draw(im)
    d.polygon([(0, 0), (w - 1, h // 2), (0, h - 1)], fill=BLUE + (255,))
    d.polygon([(0, 2), (w - 4, h // 2), (0, h - 3)], fill=WHITE + (255,))
    return np.array(im)


def rayo(rnd, w, h):
    """Arco suelto, de lado a lado."""
    img = np.zeros((h, w, 4), np.uint8)
    pts = [np.array((x, h / 2 + rnd.uniform(-1, 1) * (h / 2 - 2))) for x in np.linspace(1, w - 1, max(4, w // 7))]
    draw(img, pts, BLUE, 1.0)
    draw(img, pts, WHITE)
    return img


def suelo(rnd, w, h):
    """Aro roto con chispas que salen hacia fuera."""
    img = np.zeros((h, w, 4), np.uint8)
    c = np.array((w / 2, h / 2))
    ring = [c + (w * 0.33 + rnd.uniform(-1.5, 1.5)) * np.array((np.cos(a), np.sin(a))) for a in np.linspace(0, 2 * np.pi, 25)]
    ring[-1] = ring[0]
    arms = [bolt(rnd, ring[k], np.arctan2(*(ring[k] - c)[::-1]) + rnd.uniform(-0.4, 0.4), w * 0.13, 4, 0.6) for k in range(0, 24, 3)]
    for part in [ring] + arms:
        draw(img, part, BLUE, 1.0)
    for part in [ring] + arms:
        draw(img, part, WHITE)
    return img


def trozos(rnd, w, h):
    """Lo que queda: trozos sueltos."""
    img = np.zeros((h, w, 4), np.uint8)
    for _ in range(9):
        part = bolt(rnd, (rnd.uniform(6, w - 6), rnd.uniform(4, h - 4)), rnd.uniform(0, 6.28), rnd.uniform(5, 10), 4, 0.6)
        draw(img, part, BLUE, 0.5)
        draw(img, part, SKY)
    return img


HUECOS = {
    "larga": (0, 0, 64, 8, barra), "larga2": (64, 0, 64, 8, barra), "corta": (0, 8, 24, 8, barra), "corta2": (24, 8, 24, 8, barra),
    "punta": (48, 8, 8, 8, barra), "diente": (56, 8, 16, 8, diente), "rayo": (0, 16, 72, 12, rayo), "rayo2": (0, 28, 72, 12, rayo),
    "suelo": (0, 40, 80, 80, suelo), "trozos": (80, 16, 48, 48, trozos), "trozos2": (80, 64, 48, 48, trozos),
}


def textura():
    rnd = np.random.default_rng(351)
    img = np.zeros((LADO * FRAMES, LADO, 4), np.uint8)
    for f in range(FRAMES):
        for col, row, w, h, paint in HUECOS.values():
            img[f * LADO + row:f * LADO + row + h, col:col + w] = paint(rnd, w, h)
    return img


# ---- piezas -------------------------------------------------------------------------------------------------------------
def uv(name, giro=0, flip=False):
    c, r, w, h, _ = HUECOS[name]
    k = LADO / 16
    box = [c / k, r / k, (c + w) / k, (r + h) / k]
    if flip:
        box = [box[2], box[1], box[0], box[3]]
    return {"uv": box, "rotation": giro} if giro else {"uv": box}


def pieza(name, g, lo, hi, faces, rot=None):
    m = lambda p: [round(8 + v / ESCALA, 3) for v in p]
    lo, hi = [min(a, b) for a, b in zip(lo, hi)], [max(a, b) for a, b in zip(lo, hi)]
    return dict(name=name, g=g, rot=[rot[0], rot[1], m(rot[2])] if rot else None, faces=faces, **{"from": m(lo), "to": m(hi)})


# x, alto, grueso (dentro) de cada caja de la mandibula, y el dibujo a lo largo
ARCO = [("poste", (-20, 0, -1.5), (-16.5, 9, 1.5), "corta"), ("poste2", (16.5, 0, -1.5), (20, 9, 1.5), "corta2"),
        ("hombro", (-18, 8, -1.4), (-13, 14, 1.4), "corta2"), ("hombro2", (13, 8, -1.4), (18, 14, 1.4), "corta"),
        ("codo", (-15, 13, -1.3), (-9, 17.5, 1.3), "corta"), ("codo2", (9, 13, -1.3), (15, 17.5, 1.3), "corta2"),
        ("arco", (-10, 15, -1.5), (10, 19, 1.5), "larga")]
DIENTES = [(-14.5, 11), (-9.5, 15.5), (-4.8, 17), (0, 17), (4.8, 17), (9.5, 15.5), (14.5, 11)]


def mandibula(s, estado):
    """s: a que lado de la victima (+z o -z)."""
    g, z = "mandibula_" + "ab"[s > 0], BISAGRA * s
    tumbada = estado == "abierto"
    rot = None if tumbada else ("x", {"medio": 45, "cerrado": -22.5}[estado] * s, (0, 0, z))
    # (x, alto, dentro) -> mundo. De pie, dentro es hacia la victima; tumbada, el alto va hacia fuera y dentro es arriba.
    pon = (lambda p: (p[0], p[2] + 1.6, z + p[1] * s)) if tumbada else (lambda p: (p[0], p[1], z - p[2] * s))
    e = []
    for name, lo, hi, tile in ARCO:
        tall = hi[1] - lo[1] > hi[0] - lo[0]
        a, end = uv(tile, 90 if tall else 0), uv("punta")
        faces = {k: a for k in ("north", "south", "up", "down")}
        faces.update(east=end if not tall else a, west=end if not tall else a)
        if tall:
            faces["down" if not tumbada else "north"] = faces["up" if not tumbada else "south"] = end
        e.append(pieza(name, g, pon(lo), pon(hi), faces, rot))
    # Los dientes: de pie con el cepo abierto; al cerrarse se cruzan en aspa con los de enfrente, por encima de los arcos.
    lean = {"abierto": 0, "medio": 22.5, "cerrado": -45}[estado] * s
    for i, (x, h) in enumerate(DIENTES):
        x, y, zz = x + 1.4 * s, *punto(h, s, estado)
        up = uv("diente", 270)
        for plano, lo, hi, faces in (("a", (x - 2.6, y, zz), (x + 2.6, y + 10, zz), dict(south=up, north=up)),
                                     ("b", (x, y, zz - 2.6), (x, y + 10, zz + 2.6), dict(east=up, west=up))):
            e.append(pieza("diente_%d%s" % (i, plano), g, lo, hi, faces, ("x", lean, (x, y, zz)) if lean else None))
    return e


def punto(h, s, estado):
    """(alto, z) del punto que esta a h de la bisagra, segun lo inclinada que este la mandibula."""
    a = np.radians({"abierto": 90, "medio": 45, "cerrado": -22.5}[estado])
    return max(1.5, h * np.cos(a)), (BISAGRA + h * np.sin(a)) * s


def piezas(f):
    kind = MODELOS[f]
    size = {"abierto": 24, "medio": 26, "cerrado": 28, "restos": 30}[kind]
    ground = uv("suelo")
    e = [pieza("suelo", "suelo", (-size, 0.3, -size), (size, 0.3, size), dict(up=ground, down=ground))]
    if kind == "restos":
        for i, (ang, tile) in enumerate(((22.5, "trozos"), (-22.5, "trozos2"))):
            for s in (-1, 1):
                face, back = uv(tile), uv(tile, 0, True)
                e.append(pieza("trozos_%d%d" % (i, s), "rayos", (-16, 1, 9 * s), (16, 27, 9 * s), dict(south=face, north=back), ("y", ang, (0, 0, 0))))
        return e
    for s in (-1, 1):
        e += mandibula(s, kind)
        e.append(pieza("eje_%d" % s, "suelo", (-20, 0, BISAGRA * s - 1.5), (20, 2.4, BISAGRA * s + 1.5),
                       {**{k: uv("larga2") for k in ("north", "south", "up", "down")}, "east": uv("punta"), "west": uv("punta")}))
        e.append(pieza("muelle_%d" % s, "suelo", (18 * s, 0, -9), (22 * s, 3, 9), {**{k: uv("corta", 0) for k in ("east", "west")},
                       "up": uv("corta", 90), "down": uv("corta", 90), "north": uv("punta"), "south": uv("punta")}))
    if kind == "cerrado":                                                                  # la descarga entre las mandibulas
        for i, (y, z, ang) in enumerate(((7, 0, 45), (12, 0, -45), (20, 0, 22.5))):
            face, back = uv("rayo2" if i % 2 else "rayo"), uv("rayo2" if i % 2 else "rayo", 0, True)
            e.append(pieza("descarga_%d" % i, "rayos", (-17, y - 3, z), (17, y + 3, z), dict(south=face, north=back), ("y", ang, (0, 0, 0))))
    return e


if __name__ == "__main__":
    Image.fromarray(textura()).save(sys.argv[1])
