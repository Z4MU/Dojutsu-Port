"""Los seis fotogramas de Water Prison (DJT-283): charco, lenguas que suben y se cierran, y la esfera.

    py -3 tools/modelos/water_prison_montaje.py <carpeta>    los escribe para verlos sin Blockbench
    py -3 tools/modelos/water_prison_montaje.py              los monta en Blockbench y los exporta

8 unidades por bloque (escala 2). El centro del modelo es el de la esfera, a 2,5 bloques del suelo de la jaula, que queda
en y = -12. La esfera es de cubos de medio bloque: solo se dibujan sus caras de fuera.
"""
import sys

import numpy as np

import fotogramas
from water_prison_textura import CELL, HALVES, N, PX, SIDE, SLOTS, ball, sheet

NAME = "water_prison"
DISPLAY = {"ground": {"scale": [2, 2, 2]}}
FLOOR = -12.0
ALPHA = np.max([f[..., 3] for f in sheet()], axis=0)


BALL = np.pad(ball(), 1)


def rects(mask):
    """Junta las casillas de un plano en rectangulos grandes."""
    mask = mask.copy()
    for i in range(N):
        for j in range(N):
            if not mask[i, j]:
                continue
            b = j
            while b + 1 < N and mask[i, b + 1]:
                b += 1
            a = i
            while a + 1 < N and mask[a + 1, j:b + 1].all():
                a += 1
            mask[i:a + 1, j:b + 1] = False
            yield i, j, a + 1, b + 1


def uv(slot, u0, v0, u1, v1):
    x, y = HALVES[slot] if slot in HALVES else SLOTS[slot]
    return [round(k, 4) for k in ((x + u0) / 16, (y + v0) / 16, (x + u1) / 16, (y + v1) / 16)]


def visible(r):
    x0, x1 = sorted((r[0], r[2]))
    y0, y1 = sorted((r[1], r[3]))
    return ALPHA[round(y0 * 16):round(y1 * 16), round(x0 * 16):round(x1 * 16)].any()


def shell(slots, inside, top=N):
    """Las caras de la esfera con las casillas de textura `slots`; con `inside`, tambien por dentro. Hasta la fila `top`."""
    els, half = [], SIDE / 2
    core = BALL[1:-1, 1:-1, 1:-1]
    for side, axis, step in (("east", 0, 1), ("west", 0, -1), ("up", 1, 1), ("down", 1, -1), ("south", 2, 1), ("north", 2, -1)):
        slot = slots.get(side if axis == 1 else "ew" if axis == 0 else "ns")
        if not slot:
            continue
        open_ = core & ~np.roll(BALL, -step, axis)[1:-1, 1:-1, 1:-1]
        open_[:, top:] = False
        if side == "down":
            open_[:, 0] = False                         # la de abajo del todo esta contra el suelo
        for k in range(N):
            plane = np.take(open_, k, axis)
            found = list(rects(plane))
            if slot in HALVES:                          # media casilla: cada mitad por su lado
                far = np.arange(N) >= N // 2
                found = [r for part in (plane & far, plane & ~far) for r in rects(part)]
            for i, j, a, b in found:
                lo, hi = [0, 0, 0], [0, 0, 0]
                others = [n for n in range(3) if n != axis]
                lo[axis] = hi[axis] = (k + (step > 0)) * CELL
                for n, p, q in zip(others, (i, j), (a, b)):
                    lo[n], hi[n] = p * CELL, q * CELL
                c = [v - N * CELL / 2 for v in lo], [v - N * CELL / 2 for v in hi]   # desde el centro
                (x0, y0, z0), (x1, y1, z1) = c
                u = {"south": (x0, x1), "north": (-x1, -x0), "east": (-z1, -z0), "west": (z0, z1), "up": (x0, x1), "down": (x0, x1)}[side]
                v = {"up": (z0, z1), "down": (-z1, -z0)}.get(side, (-y1, -y0))
                turn = -1 if slot in HALVES and v[1] > 0 else 1
                r = uv(slot, *(half + turn * n * PX for n in (u[0], v[0], u[1], v[1])))
                if not visible(r):
                    continue
                faces = {side: {"uv": r}}
                if inside:
                    back = {"east": "west", "west": "east", "south": "north", "north": "south", "up": "down", "down": "up"}[side]
                    faces[back] = {"uv": [r[0], r[3], r[2], r[1]] if axis == 1 else [r[2], r[1], r[0], r[3]]}
                els.append({"g": "esfera", "name": side, "from": [8 + n for n in c[0]], "to": [8 + n for n in c[1]],
                            "faces": faces, "rot": None})
    return els


def pool(half):
    r = uv("puddle", 0, 0, 64, 64)
    return [{"g": "charco", "name": "charco", "from": [8 - half, FLOOR + .4, 8 - half], "to": [8 + half, FLOOR + .4, 8 + half],
             "faces": {"up": {"uv": r}}, "rot": None}]


def crown(radius, high, lean=22.5):
    """Espuma en picos alrededor de la base, abierta hacia fuera."""
    els, half = [], radius * 0.62
    rows = uv("crown", 4, 0, 60, 16), uv("crown", 4, 16, 60, 32)
    for i, s in enumerate((1, -1)):
        p = 8 + s * radius
        a, b = rows[i], rows[1 - i]
        flip = lambda r: [r[2], r[1], r[0], r[3]]
        els.append({"g": "espuma", "name": "espuma", "from": [8 - half, FLOOR, p], "to": [8 + half, FLOOR + high, p],
                    "faces": {"south": {"uv": a}, "north": {"uv": flip(a)}}, "rot": ["x", s * lean, [8, FLOOR, p]]})
        els.append({"g": "espuma", "name": "espuma", "from": [p, FLOOR, 8 - half], "to": [p, FLOOR + high, 8 + half],
                    "faces": {"east": {"uv": b}, "west": {"uv": flip(b)}}, "rot": ["z", -s * lean, [p, FLOOR, 8]]})
        els.append({"g": "espuma", "name": "esquina", "from": [8 - half, FLOOR, p], "to": [8 + half, FLOOR + high * .8, p],
                    "faces": {"south": {"uv": b}, "north": {"uv": flip(b)}}, "rot": ["y", 45, [8, FLOOR, 8]]})
        els.append({"g": "espuma", "name": "esquina", "from": [p, FLOOR, 8 - half], "to": [p, FLOOR + high * .8, 8 + half],
                    "faces": {"east": {"uv": a}, "west": {"uv": flip(a)}}, "rot": ["y", 45, [8, FLOOR, 8]]})
    return els


def cut(step):
    slots = {v: "%s_%s" % (step, v) for v in ("ns", "ew", "up", "down")}
    return {v: s for v, s in slots.items() if s in SLOTS or s in HALVES}


def frames():
    return [pool(12) + crown(6, 5),
            pool(19) + crown(12, 7) + shell(cut("f2"), True, N // 2),
            pool(21) + crown(14, 7) + shell(cut("f3"), True),
            pool(21) + crown(14, 7) + shell(cut("f4"), True),
            pool(21) + crown(14, 7) + shell(cut("f5") | {"down": "ball_down"}, True),
            pool(21) + crown(14, 7) + shell({v: "ball_" + v for v in ("ns", "ew", "up", "down")}, False)]


if __name__ == "__main__":
    if len(sys.argv) > 1:
        fotogramas.write(NAME, frames(), DISPLAY, sys.argv[1])
    else:
        fotogramas.build(NAME, frames(), DISPLAY)
