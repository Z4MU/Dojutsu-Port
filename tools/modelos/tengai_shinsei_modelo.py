"""Meteorito de Tengai Shinsei (DJT-361): roca casi redonda, con cuencos tallados y la cima rota.

    py -3 tools/modelos/tengai_shinsei_modelo.py <foto.png>      (Blockbench abierto y con el turno)

Hecho desde cero con la ficha 3.49 de INVESTIGACION_VISUAL_NARUTO.md. +Z es hacia donde cae: la cara que se ve venir. La
forma sale de una bola de cubos de 4 pixeles; los cuencos y sus aristas son celdas repartidas por la superficie, y la
misma cuenta los talla y los pinta. Semilla fija.
"""
import sys

import numpy as np

import hornear
import montar

UNIT, CELLS = 4, 10                     # 40 pixeles de ancho
BLOCKS = 7.0                            # ancho en el juego
SCALE = round(BLOCKS * 16 / (UNIT * CELLS), 3)
HALF = CELLS / 2
rnd = np.random.default_rng(49)
SEEDS = rnd.normal(size=(34, 3))
SEEDS /= np.linalg.norm(SEEDS, axis=1, keepdims=True)
for _ in range(40):                     # se separan solas, para que los cuencos salgan parecidos
    push = SEEDS[:, None] - SEEDS[None]
    far = np.linalg.norm(push, axis=2) + np.eye(len(SEEDS))
    SEEDS += 0.02 * (push / far[..., None] ** 3).sum(1)
    SEEDS /= np.linalg.norm(SEEDS, axis=1, keepdims=True)
NOISE = rnd.uniform(-1, 1, (48, 48, 48))


def rim(d):
    """0 en el fondo de un cuenco, 1 en la arista que lo separa del vecino."""
    d = d / np.maximum(np.linalg.norm(d, axis=-1, keepdims=True), 1e-6)
    near = np.sort(np.linalg.norm(d[..., None, :] - SEEDS, axis=-1), axis=-1)
    return 1 - np.clip((near[..., 1] - near[..., 0]) / 0.34, 0, 1)


def solid_cells():
    i = np.arange(CELLS) + 0.5 - HALF
    c = np.stack(np.meshgrid(i, i, i, indexing="ij"), -1)
    r = np.linalg.norm(c, axis=-1)
    solid = r < HALF + 0.15 - 1.0 * (1 - rim(c)) ** 1.3
    top = rnd.integers(0, 3, (CELLS, CELLS))                 # la cima (-Z), arrancada a alturas distintas
    for x in range(CELLS):
        for y in range(CELLS):
            solid[x, y, :1 + top[x, y]] = False
    return solid


def merge(solid):
    """Junta los cubos en cajas grandes."""
    left, boxes = solid.copy(), []
    for x, y, z in np.argwhere(solid):
        if not left[x, y, z]:
            continue
        end = [x + 1, y + 1, z + 1]
        for axis in (0, 1, 2):
            while end[axis] < CELLS:
                grown = [slice(x, end[0]), slice(y, end[1]), slice(z, end[2])]
                grown[axis] = slice(end[axis], end[axis] + 1)
                if not left[tuple(grown)].all():
                    break
                end[axis] += 1
        left[x:end[0], y:end[1], z:end[2]] = False
        boxes.append(((x, y, z), tuple(end)))
    return boxes


SOLID = solid_cells()
PAD = np.pad(SOLID, 1)


def boxes():
    out = []
    for a, b in merge(SOLID):
        shown = []
        for side, (axis, end, _, _) in hornear.FACES.items():
            cut = [slice(p + 1, q + 1) for p, q in zip(a, b)]
            at = (b[axis] + 1) if end else a[axis]
            cut[axis] = slice(at, at + 1)
            if not PAD[tuple(cut)].all():
                shown.append(side)
        if shown:
            out.append({"name": "bola_%d" % len(out), "g": "roca", "faces": shown,
                        "from": [8 + (p - HALF) * UNIT for p in a], "to": [8 + (q - HALF) * UNIT for q in b]})
    return out


def noise(p, step):
    q = np.floor(p / step).astype(int) % 48
    return NOISE[q[:, 0], q[:, 1], q[:, 2]]


def colour(p, n, _):
    c = (p - 8) / UNIT
    edge = rim(c)
    tone = 0.23 + 0.58 * edge ** 2.2 + 0.07 * noise(p, 1.0) + 0.07 * noise(p + 90, 2.5)
    # lo que tapan los cubos de alrededor queda mas oscuro
    q = c + n * 0.55
    hidden = np.zeros(len(p))
    ways = [np.array(w) for w in np.ndindex(3, 3, 3)]
    for w in ways:
        cell = np.floor(q + (w - 1) * 0.6 + HALF).astype(int) + 1
        ok = ((cell >= 0) & (cell < CELLS + 2)).all(1)
        cell = np.clip(cell, 0, CELLS + 1)
        hidden += PAD[cell[:, 0], cell[:, 1], cell[:, 2]] & ok
    tone -= 0.55 * np.clip(hidden / len(ways) - 0.36, 0, 1)
    tone += 0.10 * -n[2] + 0.03 * n[0]                       # la luz le da por la cima
    rgb = hornear.ramp([(0, 0x121413), (0.2, 0x222523), (0.42, 0x3A403B), (0.65, 0x646B65), (0.9, 0x8C938D), (1, 0xA2A9A3)],
                       np.round(np.clip(tone, 0, 1) * 13) / 13)
    moss = np.clip((-c[:, 2] - 1.6) / 1.6, 0, 1) * (noise(p + 40, 3.0) > -0.35)
    return hornear.opaque(rgb * (1 - 0.45 * moss[:, None]) + rgb * np.array([0.72, 1.0, 0.72]) * 0.45 * moss[:, None])


if __name__ == "__main__":
    parts = boxes()
    n = hornear.mount("tengai_shinsei", parts, colour, 512, 2, {"ground": {
        "scale": [SCALE] * 3, "translation": [0, 0, -BLOCKS * 8]}}   # toca el suelo con la base, no con el centro
    )
    montar.shots(sys.argv[1], [([p[0], p[1] + 8, p[2]], [0, 8, 0]) for p in
                               ((0, 0, 90), (60, 20, 60), (90, 0, 0), (0, 0, -90), (50, 40, -65), (-40, -30, 75))], crop=.42)
    print(n, "cubos; escala", SCALE)
