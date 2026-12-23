"""Monta Rock Gun en Blockbench (DJT-270): un pedrusco aplanado de cantos vivos.

    py -3 tools/modelos/rock_gun_modelo.py <foto.png>      (Blockbench abierto y con el turno)

Cubos girados que se cruzan para que el contorno no se lea como un cubo. La luz va pintada: cada cara mira hacia donde
le toca tras el giro y de ahi sale su tono (ver rock_gun_textura.py).
"""
import math
import sys

import montar

S = 0.4                                                     # 16 pixeles de ancho x 0.4 = 0.4 bloques al salir
LIGHT = (0.38, 0.86, 0.34)
# nombre, desde, hasta, giro (eje y grados), dibujo
ROCK = [
    # cintura: cuatro cajas cruzadas a 0 y 45 grados dan un contorno de ocho lados
    ("bola_ancha", (0.0, 5.2, 4.2), (16.0, 9.7, 11.6), None, 0),
    ("bola_larga", (4.0, 4.7, 0.9), (11.8, 10.3, 15.1), None, 1),
    ("bola_giro", (0.3, 5.5, 4.4), (15.5, 10.0, 11.4), ("y", 45), 0),
    ("bola_giro2", (4.6, 4.9, 0.8), (11.6, 9.3, 15.0), ("y", 45), 0),
    # lomo inclinado y desplazado: la cara grande de arriba
    ("lomo", (2.2, 7.4, 2.6), (12.8, 11.4, 12.9), ("z", 22.5), 1),
    ("lomo_bajo", (3.0, 8.0, 3.5), (12.4, 11.4, 11.9), ("y", 45), 0),
    ("panza", (3.0, 4.2, 3.2), (13.2, 7.6, 12.6), ("z", -22.5), 0),
    ("panza_baja", (3.8, 3.6, 3.8), (12.4, 7.0, 12.2), ("y", 45), 0),
]
NORMALS = {"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0), "down": (0, -1, 0), "up": (0, 1, 0)}


def turn(v, rot):
    if not rot:
        return v
    a = math.radians(rot[1])
    c, s = math.cos(a), math.sin(a)
    x, y, z = v
    return {"x": (x, y * c - z * s, y * s + z * c), "y": (x * c + z * s, y, z * c - x * s), "z": (x * c - y * s, x * s + y * c, z)}[rot[0]]


def faces(a, b, rot, pattern):
    out = {}
    for side, normal in NORMALS.items():
        n = turn(normal, rot)
        n = (n[0], n[1], n[2] if n[2] > 0 else n[2] * 0.2)     # la espalda, algo mas clara: es lo que ve quien lanza
        lit = sum(p * q for p, q in zip(n, LIGHT))
        tile = pattern * 8 + max(0, min(7, round(3.1 + 4.0 * lit)))
        u, v = tile % 4 * 4, tile // 4 * 4                  # cada dibujo ocupa 4 x 4 de los 16 de UV
        axes = {"north": (0, 1), "south": (0, 1), "west": (2, 1), "east": (2, 1), "down": (0, 2), "up": (0, 2)}[side]
        h, w = (a[axes[0]], b[axes[0]]), (a[axes[1]], b[axes[1]])
        w = w if axes[1] == 2 else (16 - w[1], 16 - w[0])   # la V de la textura va hacia abajo
        out[side] = {"uv": [round(k, 3) for k in (u + h[0] / 4, v + w[0] / 4, u + h[1] / 4, v + w[1] / 4)]}
    return out


def elements():
    els = []
    for name, a, b, rot, pattern in ROCK:
        centre = [round((p + q) / 2, 3) for p, q in zip(a, b)]
        els.append({"name": name, "from": a, "to": b, "faces": faces(a, b, rot, pattern), "g": "roca",
                    "rot": [rot[0], rot[1], centre] if rot else None})
    return els


if __name__ == "__main__":
    n = montar.build("rock_gun", elements(), ["roca"], {"ground": {"scale": [S, S, S]}})
    montar.export("rock_gun")
    montar.shots(sys.argv[1], [([p[0], p[1] + 8, p[2]], [0, 8, 0]) for p in
                               ((17, 13, 20), (0, 0, 28), (0, 0, -28), (28, 0, 0), (0, 28, 0.1), (-16, -12, 20))], crop=.42)
    print(n, "cubos")
