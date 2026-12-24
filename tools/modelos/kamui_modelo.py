"""El agujero y las cintas de Kamui (DJT-379).

    py -3 tools/modelos/kamui_modelo.py agujero|cintas <foto.png>      (Blockbench abierto y con el turno)

Hechos desde cero con la ficha 3.44 de INVESTIGACION_VISUAL_NARUTO.md: un agujero negro menor que una cabeza y pocos hilos
de rayitas sueltas alrededor, con mucho aire; y el cuerpo deshecho en cintas curvas que se enrollan hacia el.

kamui_hole: plano, mira a +Z; el juego lo encara a quien lo mira y lo gira. El fotograma 1 es el de la marca: tres hilos cortos.
kamui_ribbons: ocho fotogramas, las cintas entrando en el centro (8, 8, 8), que queda a la altura del ojo.
"""
import math
import sys

import numpy as np

import hornear
import montar

BLACK, DARK, PALE = (0x08, 0x08, 0x0A), (0x26, 0x26, 0x2A), (0xA8, 0xA8, 0xAE)
CORE = 3.2                              # radio del agujero: 0.4 bloques de ancho


def painted(p, n, box):
    return hornear.opaque(np.tile(np.array([box["tone"]], float), (len(p), 1)))


def hole(strands, reach, dashes):
    rnd = np.random.default_rng(344)
    out = []
    for k, (w, h) in enumerate(((CORE, 1.4), (2.7, 2.2), (2.2, 2.7), (1.4, CORE))):   # disco escalonado
        out.append({"name": "agujero_%d" % k, "g": "agujero", "tone": BLACK, "from": [8 - w, 8 - h, 7.6 - k * 0.05], "to": [8 + w, 8 + h, 8.4 + k * 0.05]})
    for s in range(strands):
        start = 2 * math.pi * s / strands + rnd.uniform(-0.2, 0.2)
        for d in range(dashes):
            t = (d + 0.5) / dashes + rnd.uniform(-0.03, 0.03)
            r = CORE + 1.0 + (reach - CORE - 1.0) * t
            a = start + 2.3 * math.log(r / CORE)                     # espiral abierta
            x, y = 8 + r * math.cos(a), 8 + r * math.sin(a)
            heading = math.degrees(a + math.atan(2.3)) % 180         # tangente de esa espiral
            step = round(heading / 22.5) * 22.5
            tall = 45 < step < 135                                   # vanilla solo gira hasta 45: lo demas, tumbando la caja
            turn = step - 90 if tall else (step - 180 if step >= 135 else step)
            long = (1.5 + 2.6 * t) * rnd.uniform(0.75, 1.1) / 2
            thin = (0.75 - 0.35 * t) / 2
            z = 8 + rnd.uniform(-1.2, 1.2)
            hx, hy = (thin, long) if tall else (long, thin)
            tone = PALE if (d + s * 2) % 4 == 1 else DARK if (d + s) % 3 == 0 else BLACK
            out.append({"name": "hilo_%d_%d" % (s, d), "g": "hilo_%d" % s, "tone": tone, "from": [x - hx, y - hy, z - thin], "to": [x + hx, y + hy, z + thin],
                        "rot": ("z", turn, (round(x, 3), round(y, 3), round(z, 3))) if turn else None})
    return out


FRAMES = 8


CELL = 0.5                              # las cintas van en media rejilla: mas finas, sin escalones gordos


def ribbons(frame):
    """Cada cinta va de su punta suelta (s=0) al agujero (s=1); con los fotogramas, la punta suelta corre hacia dentro."""
    out = []
    head, tail = min(1.0, 0.75 + 0.15 * frame), max(0.0, (frame - 1) / (FRAMES - 1.0)) ** 0.8
    for k in range(6):
        above = k >= 4                                               # cuatro suben del cuerpo y dos bajan de la cabeza
        height, wide, turns = (8.0, 6.0, 0.55) if above else ((22.0, 17.5, 21.0, 14.5)[k], (9.0, 11.0, 7.0, 10.0)[k], (0.8, 0.95, 1.05, 0.7)[k])
        phase = 2 * math.pi * (k / 4 if not above else 0.12 + (k - 4) / 2)
        cells = {}
        for s in np.linspace(tail, head, 400):
            if s >= 0.995:
                continue
            r = wide * (1 - s) ** 0.75 * (0.55 + 0.45 * math.sin(math.pi * min(1, 0.15 + s * 1.3)))
            a = phase + 2 * math.pi * turns * s ** 1.2 + frame * 0.2
            y = height * (1 - s) ** 1.2 * (1 if above else -1) + 1.2 * math.sin(s * 9 + k * 2) * (1 - s)
            half = (1.5 * (1 - s) ** 0.6 + 0.25) * min(1.0, (s - tail) * 5 + 0.1)   # la punta suelta acaba en pico
            x, z = r * math.cos(a), r * math.sin(a)
            for v in np.arange(-half, half + 0.01, 0.25):
                key = tuple(math.floor(c / CELL) for c in (x, y + v, z))
                light = k % 3 == 0 and v > half - 0.5 and half > 0.6 and int(s * 24) % 3
                cells[key] = PALE if light else cells.get(key, DARK if v < -half + 0.5 or k % 2 else BLACK)
        for tone in (BLACK, DARK, PALE):
            mine = [c for c, t in cells.items() if t == tone]
            if not mine:
                continue
            low = np.min(mine, axis=0)
            grid = np.zeros(np.max(mine, axis=0) - low + 1, bool)
            grid[tuple((np.array(mine) - low).T)] = True
            for a, b in hornear.merge(grid):
                out.append({"name": "cinta_%d_%d" % (k, len(out)), "g": "cinta_%d" % k, "tone": tone,
                            "from": [float(8 + (low[i] + a[i]) * CELL) for i in range(3)], "to": [float(8 + (low[i] + b[i]) * CELL) for i in range(3)]})
    for box in out:
        assert min(box["from"]) >= -16 and max(box["to"]) <= 32, box
    return out


if __name__ == "__main__":
    ground = {"ground": {"scale": [1, 1, 1], "translation": [0, 0, 0]}}
    if sys.argv[1] == "agujero":
        print(hornear.mount("kamui_hole_1", hole(3, 9.0, 4), painted, 256, 1, ground), "cubos en la marca")
        print(hornear.mount("kamui_hole", hole(6, 16.0, 9), painted, 256, 1, ground), "cubos")
        montar.shots(sys.argv[2], [([8 + x, 8 + y, 8 + z], [8, 8, 8]) for x, y, z in ((0, 0, 60), (30, 15, 45), (0, 40, 40))], crop=.5)
    else:
        for f in reversed(range(FRAMES)):
            name = "kamui_ribbons" + ("_%d" % f if f else "")
            print(f, hornear.mount(name, ribbons(f), painted, 512, 1, ground), "cubos")
            montar.shots(sys.argv[2].replace(".png", "_%d.png" % f), [([8 + x, y, 8 + z], [8, 0, 8]) for x, y, z in ((0, 5, 75), (55, 20, 50), (0, 75, 1))], crop=.5)
