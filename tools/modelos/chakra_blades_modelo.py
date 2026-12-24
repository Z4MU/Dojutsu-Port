"""Hojas de Shin (DJT-363): una bandada de seis hojas planas, sin mango, con punta en los dos extremos y agujeros.

    py -3 tools/modelos/chakra_blades_modelo.py <foto.png>      (Blockbench abierto y con el turno)

Hechas desde cero con la ficha 3.50 de INVESTIGACION_VISUAL_NARUTO.md; retoque pedido por el usuario: mas grandes y con mas punta. +Z es hacia donde vuelan. No salen del chakra_blade
del mod.
"""
import sys

import numpy as np

import hornear
import montar

LENGTH, WIDE, THICK = 20.0, 4.4, 0.8
BLOCKS = 1.5                            # largo de cada hoja en el juego
SCALE = round(BLOCKS * 16 / LENGTH, 3)
# centro de cada hoja, si va de canto (ancha en vertical) y su giro. Se cierran hacia el objetivo: desde cualquier lado se ve la cara ancha de alguna
FLOCK = [((8, 9, 16), False, ("z", 45)), ((-3, 11, 8), True, ("y", 22.5)), ((19, 12, 7), True, ("y", -22.5)),
         ((8, 17, 6), False, ("z", -45)), ((1, 2, 9), True, ("z", 22.5)), ((16, 1.5, 6), True, ("z", -22.5))]
# la punta ocupa casi media hoja por delante y un cuarto por detras, cortada en diagonal hacia lados opuestos
FRONT, BACK, STEPS = 8.0, 5.0, 7


def cuts():
    """Tramos de una hoja: desde y hasta a lo largo, y desde y hasta a lo ancho (de -0.5 a 0.5)."""
    half = LENGTH / 2
    out = [(-half + BACK, half - FRONT, -0.5, 0.5)]
    for k in range(STEPS):
        a, b, cut = k / STEPS, (k + 1) / STEPS, (k + 0.6) / STEPS
        out.append((half - FRONT + a * FRONT, half - FRONT + b * FRONT, -0.5, 0.5 - cut))
        out.append((-half + BACK - b * BACK, -half + BACK - a * BACK, -0.5 + cut, 0.5))
    return out


HOLES = [(-1.2, 1.0)] + [(z, 0.5) for z in (-4.8, -3.1, 0.8, 2.4)]
FACE, EDGE, SIDE = 0x3A3D42, 0xD6DBE2, 0x26282B


def boxes():
    out = []
    for i, (at, tall, (axis, degrees)) in enumerate(FLOCK):
        for k, (z0, z1, a, b) in enumerate(cuts()):
            low, high = ([a * WIDE, -THICK / 2, z0], [b * WIDE, THICK / 2, z1])
            if tall:
                low[:2], high[:2] = low[1::-1], high[1::-1]
            out.append({"name": "hoja_%d_%d" % (i, k), "g": "hoja_%d" % i, "at": at, "tall": tall,
                        "from": [c + d for c, d in zip(at, low)], "to": [c + d for c, d in zip(at, high)],
                        "rot": (axis, degrees, at)})
    return out


def colour(p, n, box):
    axis, degrees, at = box["rot"]
    up = n[1]
    q, n = hornear.turn(p - np.array(at), axis, -degrees), hornear.turn(n, axis, -degrees)
    x, z = q[:, 1 if box["tall"] else 0], q[:, 2]
    if abs(n[0 if box["tall"] else 1]) < 0.5:                 # el canto: claro, que es el filo
        return hornear.opaque(hornear.ramp([(0, SIDE), (1, EDGE)], np.full(len(p), 0.55 + 0.25 * abs(n[2]) + 0.15 * max(0, up))))
    half = LENGTH / 2
    # lo que falta hasta el borde de la hoja, contando el corte en diagonal de las puntas
    border = np.minimum(WIDE / 2 - np.abs(x), np.minimum(half - z - (x + WIDE / 2) * FRONT / WIDE,
                                                         half + z - (WIDE / 2 - x) * BACK / WIDE) * 0.55)
    lit = np.where(border < 0.75, 0.95, np.where(border < 1.05, 0.0, 0.3)) + 0.1 * up
    lit = lit + 0.12 * ((np.mod(z * 0.8 + x, 6.5) < 0.6) & (border >= 1.05))
    alpha = np.full(len(p), 255.0)
    for hole, radius in HOLES:
        r = np.hypot(x, z - hole)
        lit = np.where(r < radius + 0.35, 0.0, lit)          # cerco oscuro
        alpha = np.where(r < radius, 0, alpha)
    rgb = hornear.ramp([(0, SIDE), (0.3, FACE), (1, EDGE)], np.clip(lit, 0, 1))
    return np.concatenate([rgb, alpha[:, None]], 1)


if __name__ == "__main__":
    z = [b[k][2] for b in boxes() for k in ("from", "to")]
    n = hornear.mount("chakra_blades", boxes(), colour, 512, 3, {"ground": {
        "scale": [SCALE] * 3, "translation": [0, 0, round(-((min(z) + max(z)) / 2 - 8) * SCALE, 3)]}})
    montar.shots(sys.argv[1], [([p[0], p[1] + 8, p[2]], [0, 8, 0]) for p in
                               ((35, 25, 40), (60, 0, 0), (0, 12, -55), (0, 60, 0.1), (30, 25, -45), (0, 0, 60))], crop=.42)
    print(n, "cubos; escala", SCALE)
