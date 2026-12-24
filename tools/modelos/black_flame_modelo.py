"""Llama negra del Amaterasu (DJT-370): lenguas rasgadas alrededor de un cuerpo, con la cabeza libre.

    py -3 tools/modelos/black_flame_modelo.py <foto.png>      (Blockbench abierto y con el turno)

Hecho desde cero con la ficha 3.42 de INVESTIGACION_VISUAL_NARUTO.md. Las medidas son las de un jugador: pies en Y -8,
cuello en 16, delante en +Z; el juego lo estira a la criatura que arda. Cada lengua es un plano recortado. Cuatro
fotogramas: cambian el alto y el vaiven de cada una, desfasados.
"""
import sys

import numpy as np

import hornear
import montar

BLACK, STREAK, GLOOM, ASH = 0x050506, 0x101114, 0x1B1D20, 0x8A918C
# nombre, centro x, centro z, base, ancho, alto, giro (0 de cara, 90 de lado, +-45), semilla
TONGUES = [
    ("pecho", 6.6, 11.4, 3, 9, 14, 0, 1), ("pecho_b", 11, 12.2, 5.5, 7, 12, 0, 2), ("espalda", 9.4, 4.6, 3, 9, 14, 0, 3),
    ("espalda_b", 5, 3.8, 5.5, 7, 12, 0, 4),
    ("brazo_d", -1.2, 8, 3, 7, 13, 90, 5), ("brazo_i", 17.2, 8, 3, 7, 13, 90, 6),
    ("esquina_1", 14.6, 11.6, 4, 7, 12, 45, 7), ("esquina_2", 1.4, 4.4, 4, 7, 12, 45, 8),
    ("esquina_3", 1.4, 11.6, 3, 7, 11, -45, 9), ("esquina_4", 14.6, 4.4, 3, 7, 11, -45, 10),
    ("canto_1", 4.5, 8, 6, 15, 12, 90, 11), ("canto_2", 11.5, 8, 5, 15, 12, 90, 12),
    ("pierna_1", 5.6, 10.8, -6, 5, 9, 0, 13), ("pierna_2", 10.8, 5.2, -5, 5, 9, 0, 14),
    ("pierna_3", 12.6, 9, -7, 5, 9, 90, 15), ("pierna_4", 3.4, 7, -5, 5, 9, 90, 16)]


def boxes(frame):
    out = []
    for name, x, z, y, w, h, turn, seed in TONGUES:
        side = turn == 90
        a = [x - (0 if side else w / 2), y, z - (w / 2 if side else 0)]
        b = [x + (0 if side else w / 2), y + h, z + (w / 2 if side else 0)]
        out.append({"name": name, "g": "llama", "from": a, "to": b, "frame": frame, "seed": seed, "size": (w, h), "axis": 2 if side else 0,
                    "centre": (x, y, z), "turn": turn, "faces": ("west", "east") if side else ("north", "south"),
                    "rot": ("y", turn, (x, y, z)) if abs(turn) == 45 else None})
    return out


def shape(u, v, box):
    """Mayor que 0 dentro de la llama. u de -1 a 1 a lo ancho; v de 0 a 1 hacia arriba."""
    rnd = np.random.default_rng(box["seed"])
    t = 2 * np.pi * (box["frame"] / 4 + rnd.uniform())
    peaks = 2 if box["size"][0] < 8 else 3 if box["size"][0] < 12 else 5
    inside = np.full(u.shape, -1.0)
    for k in range(peaks):
        centre = (k + 0.5) / peaks * 2 - 1
        centre = centre * 0.72 + rnd.uniform(-0.1, 0.1)
        phase = rnd.uniform(0, 6.28)
        top = rnd.uniform(0.62, 0.86) + 0.13 * np.sin(t + phase)
        bottom = rnd.uniform(0.0, 0.16)
        wide = 1.5 / peaks * rnd.uniform(0.8, 1.1)
        sway = 0.16 * np.sin(t + phase - 3.2 * v) * v
        along = np.clip((v - bottom) / max(top - bottom, 0.05), 0, 1)
        width = wide * np.minimum(1, along * 5 + 0.35) * (1 - along) ** 0.75
        width *= 1 + 0.22 * np.sin(v * 17 + phase * 3 - t)                       # bordes rasgados
        inside = np.maximum(inside, np.where((v >= bottom) & (v <= top), width - np.abs(u - centre - sway), -1))
    return inside


def colour(p, n, box):
    q = p
    if box["rot"]:
        q = hornear.turn(p - np.array(box["centre"]), "y", -box["turn"]) + np.array(box["centre"])
    w, h = box["size"]
    axis = box["axis"]
    u = (q[:, axis] - box["centre"][axis]) / (w / 2)
    v = (q[:, 1] - box["centre"][1]) / h
    here = shape(u, v, box)
    px, py = 0.5 / (w / 2), 0.5 / h
    edge = np.zeros(len(u), bool)
    for du, dv in ((px, 0), (-px, 0), (0, py)):
        edge |= shape(u + du, v + dv, box) <= 0
    rnd = np.random.default_rng(box["seed"] + 50)
    broken = np.sin(v * 23 + u * 5 + rnd.uniform(0, 6) - box["frame"] * 1.57) > -0.25       # el borde, a trozos
    edge &= broken & (v > 0.18)
    streak = np.sin(u * 9 + 2.2 * np.sin(v * 7 - box["frame"] * 1.57 + box["seed"]))
    rgb = np.empty((len(u), 3))
    for mask, c in ((np.ones(len(u), bool), BLACK), (streak > 0.72, STREAK), (streak > 0.95, GLOOM), (edge, ASH)):
        rgb[mask] = [(c >> s) & 255 for s in (16, 8, 0)]
    return np.concatenate([rgb, np.where(here > 0, 255, 0)[:, None]], 1)


if __name__ == "__main__":
    ground = {"ground": {"scale": [1, 1, 1], "translation": [0, 0, 0]}}
    for frame in (3, 2, 1, 0):
        name = "black_flame" + ("_%d" % frame if frame else "")
        n = hornear.mount(name, boxes(frame), colour, 256, 2, ground)
    montar.shots(sys.argv[1], [(p, [8, 6, 8]) for p in
                               ((8, 8, 62), (62, 8, 8), (48, 22, 48), (8, 70, 8.1), (-32, 14, -36), (8, 8, -50))], crop=.42)
    print(n, "lenguas")
