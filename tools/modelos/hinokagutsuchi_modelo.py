"""Bola de Hinokagutsuchi (DJT-372): esfera cerrada de trazos negros cortos que corren hacia atras.

    py -3 tools/modelos/hinokagutsuchi_modelo.py <foto.png>      (Blockbench abierto y con el turno)

Hecho desde cero con la ficha 3.46 de INVESTIGACION_VISUAL_NARUTO.md: trazos apretados con huecos gris azulado y pelillos
finos arrastrados por el borde, sin lenguas hacia arriba (eso es del Amaterasu). +Z es hacia donde vuela. Cuatro
fotogramas: los trazos avanzan un cuarto de su largo en cada uno.
"""
import sys

import numpy as np

import hornear
import montar

UNIT, CELLS = 1.75, 18                  # 31.5 pixeles de ancho
BLOCKS = 3.5
SCALE = round(BLOCKS * 16 / (UNIT * CELLS), 3)
HALF = CELLS / 2
RADIUS = UNIT * HALF
STROKE = 9.0                            # largo de un trazo con su hueco
TAIL = 8.0                              # lo que cuelgan los pelillos
rnd = np.random.default_rng(346)
SHIFT = rnd.uniform(0, STROKE, 64)
THICK = rnd.uniform(0.45, 0.8, 64)
STEPS = [(0, 0x050506), (0.45, 0x0C0D10), (0.62, 0x22272D), (0.8, 0x4B555F), (1, 0x7D8791)]


def solid_cells():
    i = np.arange(CELLS) + 0.5 - HALF
    c = np.stack(np.meshgrid(i, i, i, indexing="ij"), -1)
    return np.linalg.norm(c, axis=-1) < HALF


SOLID = solid_cells()
PAD = np.pad(SOLID, 1)


def boxes(frame):
    out = []
    for a, b in hornear.merge(SOLID):
        shown = []
        for side, (axis, end, _, _) in hornear.FACES.items():
            cut = [slice(p + 1, q + 1) for p, q in zip(a, b)]
            at = (b[axis] + 1) if end else a[axis]
            cut[axis] = slice(at, at + 1)
            if not PAD[tuple(cut)].all():
                shown.append(side)
        if shown:
            out.append({"name": "bola_%d" % len(out), "g": "bola", "faces": shown, "frame": frame, "kind": "bola",
                        "from": [8 + (p - HALF) * UNIT for p in a], "to": [8 + (q - HALF) * UNIT for q in b]})
    for k, axis in enumerate((0, 1)):                        # ocho planos por el eje de vuelo: los pelillos del borde
        a, b = [8 - RADIUS - 3, 8 - RADIUS - 3, 8 - RADIUS - TAIL], [8 + RADIUS + 3, 8 + RADIUS + 3, 8 + RADIUS]
        a[axis] = b[axis] = 8.0
        for angle in (-22.5, 0, 22.5, 45):
            out.append({"name": "pelillos_%d_%d" % (k, angle), "g": "pelillos", "kind": "pelillos", "frame": frame, "from": a, "to": b,
                        "rot": ("z", angle, (8, 8, 8)) if angle else None, "faces": ("west", "east") if axis == 0 else ("down", "up")})
    return out


def colour(p, n, box):
    d = p - 8
    around = np.arctan2(d[:, 1], d[:, 0])
    r = np.hypot(d[:, 0], d[:, 1])
    if box["kind"] == "pelillos":
        # cada pelillo sale de la superficie, inclinado hacia atras, y acaba en punta
        z = -d[:, 2]                                         # crece hacia la cola
        surface = np.sqrt(np.clip(RADIUS ** 2 - np.clip(z, -RADIUS, RADIUS) ** 2, 0, None))
        root = z - (r - surface) * 1.6                       # por donde sale el que pasa por aqui
        lane = np.floor(root / 1.7).astype(int)
        seed = np.mod(lane * 7 + int(box["rot"][1] * 2 if box["rot"] else 0) * 3 + (d[:, 0] + d[:, 1] > 0) * 13, 64)
        reach = 1.2 + 3.2 * THICK[seed] + 0.9 * np.sin(box["frame"] * np.pi / 2 + SHIFT[seed])
        off = r - surface
        hair = (np.mod(root, 1.7) < 1.0 - 0.6 * off / reach) & (off > -1) & (off < reach) & (root > -RADIUS * 0.45)
        tail = (z > RADIUS * 0.8) & (z < RADIUS + TAIL * THICK[np.mod(np.floor(r / 1.3).astype(int) * 5 + seed, 64)]) \
            & (np.mod(r, 1.3) < 0.75) & (r < RADIUS * 0.6)   # y los de la cola, rectos
        ash = np.mod(seed, 4) == 0
        rgb = np.where(ash[:, None], np.array([[0x6A, 0x74, 0x7C]]), np.array([[0x08, 0x08, 0x0A]]))
        return np.concatenate([rgb, np.where(hair | tail, 255, 0)[:, None]], 1)
    polar = np.arctan2(r, d[:, 2])                            # 0 en la nariz, pi en la cola
    ring = np.sin(polar)
    lanes = np.where(ring > 0.6, 40, np.where(ring > 0.3, 20, 10))
    u = (around + 0.35 * polar) / (2 * np.pi) * lanes        # algo de sesgo: que no parezca un balon
    lane = np.floor(u).astype(int)
    which = np.mod(lane * 11 + lanes, 64)
    s = np.mod(polar * RADIUS * 1.1 - box["frame"] * STROKE / 4 + SHIFT[which], STROKE) / STROKE
    body = THICK[which]
    across = np.mod(u, 1)
    taper = 0.42 * np.sin(np.pi * np.clip(s / body, 0, 1)) ** 0.6     # hueco fino y largo entre dos trazos, en punta
    gap = (s < body) & (across < taper)
    tone = np.where(gap, 0.66 + 0.16 * (across < taper * 0.5), 0.1 + 0.4 * (np.mod(which * 5 + np.floor(s * 5), 7) == 0))
    tone += 0.16 * (d[:, 1] / RADIUS) * gap
    return hornear.opaque(hornear.ramp(STEPS, np.round(np.clip(tone, 0, 1) * 10) / 10))


if __name__ == "__main__":
    ground = {"ground": {"scale": [SCALE] * 3, "translation": [0, 0, 0]}}
    for frame in (3, 2, 1, 0):
        name = "hinokagutsuchi" + ("_%d" % frame if frame else "")
        n = hornear.mount(name, boxes(frame), colour, 512, 2, ground)
    montar.shots(sys.argv[1], [([p[0] + 8, p[1] + 8, p[2] + 8], [8, 8, 8]) for p in
                               ((0, 0, 75), (45, 18, 45), (75, 0, 0), (0, 0, -75), (45, 25, -50), (0, 75, 0.1))], crop=.42)
    print(n, "cubos; escala", SCALE)
