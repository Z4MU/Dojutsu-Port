"""Los fotogramas de Breathing Underwater (DJT-285): un soplo de burbujas que sale de la boca, sube y revienta.

    py -3 tools/modelos/breathing_underwater_montaje.py <carpeta>    los escribe para verlos sin Blockbench
    py -3 tools/modelos/breathing_underwater_montaje.py              los monta en Blockbench y los exporta

16 unidades por bloque. La boca es el punto (8, 0, 12): delante de la cara, que mira a +Z.
"""
import sys

import numpy as np

import cubos
import fotogramas
from breathing_underwater_textura import CELLS, SIZE

NAME = "breathing_underwater"
DISPLAY = {"ground": {"scale": [1, 1, 1]}}
MOUTH = (8, 0, 12.5)
FRAMES = 9
# cuando sale, tamano, cuanto se va a los lados y hacia delante, y cuanto sube por fotograma, en unidades
BUBBLES = [(0, "big", 1.6, 3.5, 2.3), (0, "small", -2.2, 2.5, 2.7), (1, "mid", -1.8, 3.8, 2.4), (3, "mid", 1.2, 3.0, 2.2)]
LIFE = 5                                             # fotogramas enteros; el siguiente es el reventon
BALL = (np.abs(np.indices((3, 3, 3)) - 1).sum(0) < 2)
WIDE = {"big": 3.0, "mid": 2.1, "small": 1.3}      # de 0,08 a 0,19 bloques


def bubble(key, at, wide):
    """Redondeada a la manera de Minecraft: un cubo sin aristas ni esquinas. La textura va proyectada, sin cortes."""
    size, h = SIZE[key], wide / 2
    cuts = [-h, -h + wide * 2 / size, h - wide * 2 / size, h]     # las aristas quitadas miden dos pixeles
    x0, y0 = CELLS[key]
    els = []
    for side, lo, hi in cubos.faces(BALL):
        a, b = [cuts[n] for n in lo], [cuts[n] for n in hi]
        u, v = {"south": ((a[0], b[0]), (-b[1], -a[1])), "north": ((-b[0], -a[0]), (-b[1], -a[1])),
                "east": ((-b[2], -a[2]), (-b[1], -a[1])), "west": ((a[2], b[2]), (-b[1], -a[1])),
                "up": ((a[0], b[0]), (a[2], b[2])), "down": ((a[0], b[0]), (-b[2], -a[2]))}[side]
        px = [(n + h) / wide * size for n in (u[0], v[0], u[1], v[1])]
        els.append({"g": "burbujas", "name": key, "from": [c + n for c, n in zip(at, a)], "to": [c + n for c, n in zip(at, b)],
                    "faces": {side: {"uv": [round(k / 4, 4) for k in (x0 + px[0], y0 + px[1], x0 + px[2], y0 + px[3])]}}, "rot": None})
    return els


def pop(at, wide):
    h, r = wide * 0.75, [CELLS["pop"][0] / 4, 0, 16, 4]
    els = []
    for angle in (45, -45):
        els.append({"g": "burbujas", "name": "reventon", "from": [at[0] - h, at[1] - h, at[2]], "to": [at[0] + h, at[1] + h, at[2]],
                    "faces": {"north": {"uv": r}, "south": {"uv": r}}, "rot": ["y", angle, list(at)]})
    return els


def frames():
    out = []
    for f in range(FRAMES):
        els = []
        for born, key, side, ahead, rise in BUBBLES:
            age = f - born
            life = LIFE if key != "small" else LIFE - 1
            if not 0 <= age <= life:
                continue
            k = min(1, (age + 1) / 3)                # se aparta al principio y luego sube recta
            at = (MOUTH[0] + side * k, MOUTH[1] + rise * age, MOUTH[2] + ahead * k)
            wide = WIDE[key] * (0.6 if age == 0 else 1)
            els += pop(at, wide) if age == life else bubble(key, at, wide)
        out.append(els)
    return out


if __name__ == "__main__":
    if len(sys.argv) > 1:
        fotogramas.write(NAME, frames(), DISPLAY, sys.argv[1])
        print([len(f) for f in frames()])
    else:
        fotogramas.build(NAME, frames(), DISPLAY)
