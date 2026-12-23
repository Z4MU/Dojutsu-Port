"""Los fotogramas de Hidden Mist (DJT-284): bancos de nube que salen de quien lanza, cubren el circulo y se aclaran.

    py -3 tools/modelos/hidden_mist_montaje.py <carpeta>    los escribe para verlos sin Blockbench
    py -3 tools/modelos/hidden_mist_montaje.py              los monta en Blockbench y los exporta

Son 42 bloques de lado (escala 4 en el modelo y vfxModelScale 3.5): cada unidad es 0,875 bloques. El suelo es y = 8.
"""
import sys

import numpy as np

import cubos
import fotogramas
from hidden_mist_textura import LAYER, LAYERS, ROWS, TOP

NAME = "hidden_mist"
DISPLAY = {"ground": {"scale": [4, 4, 4]}}
SCALE = 3.5
N, CELL = 32, 1.5
UNIT = 0.875                                        # bloques por unidad
RADIUS = 20.0
TALL = 0.75                                          # alto de cada capa, en unidades
ENTER, LEAVE = 5, 5                                  # fotogramas de entrada (el quinto ya es el completo) y de salida


def puffs():
    """(x, z, radio, alto) de cada nube, en bloques: apretadas pero con claros, y ninguna encima de quien lanza."""
    rnd = np.random.default_rng(411)
    out = []
    for _ in range(4000):
        d, a = RADIUS * np.sqrt(rnd.uniform()), rnd.uniform(0, 2 * np.pi)
        r = rnd.uniform(2.6, 4.8)
        x, z = d * np.cos(a), d * np.sin(a)
        if d + r > RADIUS + 0.8 or d - r < 1.6:
            continue
        if all(np.hypot(x - p[0], z - p[1]) > 0.80 * (r + p[2]) for p in out):
            out.append((x, z, r, rnd.uniform(1.2, 2.2) if rnd.uniform() < 0.6 else rnd.uniform(2.6, 3.4)))
    return out


PUFFS = puffs()


def solid(sizes):
    """Que cubos llena la niebla, con cada nube a su tamano (0..1)."""
    c = (np.arange(N) - N / 2 + 0.5) * CELL * UNIT
    x, z = np.meshgrid(c, c, indexing="ij")
    high = np.zeros((N, N))
    for (px, pz, r, h), s in zip(PUFFS, sizes):
        if s > 0.12:
            d = np.hypot(x - px, z - pz) / (r * (0.45 + 0.55 * s))
            high = np.maximum(high, h * s * np.sqrt(np.clip(1 - d ** 2, 0, 1)) + 0.25 * (d < 1))
    layer = (np.arange(LAYERS) + 0.35) * TALL * UNIT
    return np.stack([high > y for y in layer], 1)


def model(sizes):
    els = []
    for side, lo, hi in cubos.faces(solid(sizes), ("east", "west", "up", "south", "north")):
        a, b = ([8 + (v[0] - N / 2) * CELL, 8 + v[1] * TALL, 8 + (v[2] - N / 2) * CELL] for v in (lo, hi))
        px = TOP / N
        if side == "up":
            u = TOP * (hi[1] > 2)                    # las cimas, mas blancas
            r = u + lo[0] * px, lo[2] * px, u + hi[0] * px, hi[2] * px
        else:
            n, y = (0, ROWS["ns"]) if side in ("north", "south") else (2, ROWS["ew"])
            r = lo[n] * px, y + (LAYERS - hi[1]) * LAYER, hi[n] * px, y + (LAYERS - lo[1]) * LAYER
            if side in ("north", "east"):
                r = r[2], r[1], r[0], r[3]
        els.append({"g": "niebla", "name": side, "from": a, "to": b, "faces": {side: {"uv": [round(k / 16, 4) for k in r]}}, "rot": None})
    return els


def frames():
    d = np.array([np.hypot(p[0], p[1]) for p in PUFFS])
    order = np.random.default_rng(412).permutation(len(PUFFS)) / len(PUFFS)
    enter = [np.clip((3 + (RADIUS + 5) * (i + 1) / ENTER - d) / 7, 0, 1) for i in range(ENTER)]
    leave = [np.clip(1 - (1.9 * (i + 1) / (LEAVE + 1) - 0.9 * order), 0, 1) for i in range(LEAVE)]
    return [model(s) for s in enter + leave]


if __name__ == "__main__":
    if len(sys.argv) > 1:
        fotogramas.write(NAME, frames(), DISPLAY, sys.argv[1])
        print([len(f) for f in frames()], len(PUFFS))
    else:
        fotogramas.build(NAME, frames(), DISPLAY)
