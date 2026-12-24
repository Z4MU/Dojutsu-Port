"""Columna de luz de Beams of Light (DJT-364): nucleo blanco casi liso y borde dorado.

    py -3 tools/modelos/beams_of_light_modelo.py <foto.png>      (Blockbench abierto y con el turno)

Hecha desde cero con la ficha 3.48 de INVESTIGACION_VISUAL_NARUTO.md. +Y es arriba. Tres fotogramas: la ancha, la
fina y un hilo. Al acabar se afina en vez de encogerse hacia el centro, y las columnas finas son las dos ultimas.
"""
import sys

import numpy as np

import hornear
import montar

HEIGHT, WIDTH = 15.0, 2.0               # bloques; el ancho cuenta el halo
SCALE_Y = round(HEIGHT * 16 / 48, 3)
THIN = (1.0, 0.32, 0.12)
CORE = [(0, 0xFFE27A), (0.45, 0xFFF1B8), (1, 0xFFFFFF)]
GLOW = [(0, 0xE89B1E), (0.6, 0xFFC93C), (1, 0xFFE99A)]


def boxes():
    out = []
    for name, half, angle in (("nucleo_a", 2.6, 0), ("nucleo_b", 2.55, 45), ("halo_a", 5.2, 0), ("halo_b", 5.1, 45)):
        out.append({"name": name, "g": "columna", "kind": name[:-2], "half": half, "from": (8 - half, -16, 8 - half),
                    "to": (8 + half, 32, 8 + half), "rot": ("y", 45, (8, 8, 8)) if angle else None,
                    "faces": ("north", "south", "west", "east")})
    return out


def colour(p, n, box):
    kind, half = box["kind"], box["half"]
    up = (p[:, 1] + 16) / 48
    if box.get("rot"):
        p = hornear.turn(p - 8, "y", -45) + 8
    d = np.clip(np.minimum(np.abs(p[:, 0] - 8), np.abs(p[:, 2] - 8)) / half, 0, 1)
    streak = np.sin(np.round((p[:, 0] + p[:, 2]) * 3) * 12.9898 + (n[0] + 2 * n[2])) * 0.5 + 0.5
    fade = np.clip((1 - up) / 0.3, 0, 1)                     # arriba se pierde en el cielo
    if kind == "halo":
        alpha = (12 + 140 * np.exp(-((d - 0.7) / 0.16) ** 2) * (0.6 + 0.4 * streak)) * np.clip((1 - d) * 5, 0, 1) * fade
        return np.concatenate([hornear.ramp(GLOW, 1 - d), alpha[:, None]], 1)
    light = np.clip(1.6 - d * 0.95 - 0.08 * streak, 0, 1)
    return np.concatenate([hornear.ramp(CORE, light), (225 * fade)[:, None]], 1)


if __name__ == "__main__":
    for frame in (2, 1, 0):
        wide = round(WIDTH * 16 / 10.4 * THIN[frame], 3)
        n = hornear.mount("beams_of_light" + ("_%d" % frame if frame else ""), boxes(), colour, 512, 3,
                          {"ground": {"scale": [wide / 2, SCALE_Y / 2, wide / 2]}}, "beams_of_light")
    montar.shots(sys.argv[1], [([p[0], p[1] + 8, p[2]], [0, 8, 0]) for p in
                               ((45, 10, 60), (0, 0, 75), (0, 70, 0.1))], crop=.42)
    print(n, "cubos; hay que dibujarla al doble (la escala del modelo no pasa de 4)")
