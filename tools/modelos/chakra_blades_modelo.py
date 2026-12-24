"""Hojas de Shin (DJT-363): una bandada de seis hojas planas, sin mango, con punta en los dos extremos y agujeros.

    py -3 tools/modelos/chakra_blades_modelo.py <foto.png>      (Blockbench abierto y con el turno)

Hechas desde cero con la ficha 3.50 de INVESTIGACION_VISUAL_NARUTO.md. +Z es hacia donde vuelan. No salen del chakra_blade
del mod.
"""
import sys

import numpy as np

import hornear
import montar

LENGTH, WIDE, THICK = 20.0, 3.6, 0.8
BLOCKS = 1.2                            # largo de cada hoja en el juego
SCALE = round(BLOCKS * 16 / LENGTH, 3)
# centro de cada hoja (x, y, z) y cuanto se ladea sobre su eje
FLOCK = [(8, 11, 15, 0), (-3, 14, 9, -22.5), (18.5, 15, 7, 22.5), (1, 3, 8, 45), (16, 2.5, 11, -45), (8, 7, 2, 22.5)]
# cada tramo: desde y hasta a lo largo, y desde y hasta a lo ancho; las puntas, cortadas en diagonal
CUTS = [(-7, 7, -0.5, 0.5), (7, 8.2, -0.5, 0.25), (8.2, 9.2, -0.5, 0.0), (9.2, 10, -0.5, -0.25),
        (-8.2, -7, -0.25, 0.5), (-9.2, -8.2, 0.0, 0.5), (-10, -9.2, 0.25, 0.5)]
HOLES = [(0, 0.95)] + [(s * z, 0.45) for s in (-1, 1) for z in (2.6, 4.3, 6.0)]
FACE, EDGE, SIDE = 0x45484C, 0x8E949B, 0x26282B


def boxes():
    out = []
    for i, (x, y, z, roll) in enumerate(FLOCK):
        for k, (z0, z1, a, b) in enumerate(CUTS):
            out.append({"name": "bola_%d_%d" % (i, k), "g": "hoja_%d" % i, "at": (x, y, z),
                        "from": (x + a * WIDE, y - THICK / 2, z + z0), "to": (x + b * WIDE, y + THICK / 2, z + z1),
                        "rot": ("z", roll, (x, y, z)) if roll else None})
    return out


def colour(p, n, box):
    q = p - np.array(box["at"])
    up = n
    if box["rot"]:
        q, n = hornear.turn(q, "z", -box["rot"][1]), hornear.turn(n, "z", -box["rot"][1])
    x, z = q[:, 0], q[:, 2]
    if abs(n[1]) < 0.5:
        return hornear.opaque(hornear.ramp([(0, SIDE), (1, EDGE)], np.full(len(p), 0.15 + 0.35 * abs(n[2]) + 0.2 * max(0, up[1]))))
    # lo que falta hasta el borde de la hoja, contando el corte en diagonal de las puntas
    border = np.minimum(WIDE / 2 - np.abs(x), np.minimum(10.2 - z - (x + WIDE / 2) * 0.85, 10.2 + z - (WIDE / 2 - x) * 0.85))
    lit = 0.18 + 0.75 * (border < 0.55) + 0.14 * up[1] + 0.12 * (np.mod(z * 0.8 + x, 6.5) < 0.6)
    alpha = np.full(len(p), 255.0)
    for at, radius in HOLES:
        r = np.hypot(x, z - at)
        lit = np.where(r < radius + 0.35, 0.0, lit)          # cerco oscuro
        alpha = np.where(r < radius, 0, alpha)
    rgb = hornear.ramp([(0, SIDE), (0.25, FACE), (0.9, EDGE), (1, 0xC2C8D0)], np.clip(lit, 0, 1))
    return np.concatenate([rgb, alpha[:, None]], 1)


if __name__ == "__main__":
    z = [b[k][2] for b in boxes() for k in ("from", "to")]
    n = hornear.mount("chakra_blades", boxes(), colour, 256, 3, {"ground": {
        "scale": [SCALE] * 3, "translation": [0, 0, round(-((min(z) + max(z)) / 2 - 8) * SCALE, 3)]}})
    montar.shots(sys.argv[1], [([p[0], p[1] + 8, p[2]], [0, 8, 0]) for p in
                               ((35, 25, 40), (60, 0, 0), (0, 12, -55), (0, 60, 0.1), (30, 25, -45), (0, 0, 60))], crop=.42)
    print(n, "cubos; escala", SCALE)
