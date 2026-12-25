"""Modelos de la tanda corta del Rinnegan: receptor negro (DJT-512), alma (DJT-514) y Rey del Infierno (DJT-515).

    py -3 tools/modelos/caminos_modelo.py receptor|alma|rey <foto.png>      (Blockbench abierto y con el turno)

Hechos desde cero con la ficha 3.60 de INVESTIGACION_VISUAL_NARUTO.md. Se montan en Blockbench por partes con nombre, cada
uno en su pestana, y desde ahi se exportan.
"""
import sys

import numpy as np

import hornear
import montar
from chibaku_modelo import around, assemble, noise


# ---------------------------------------------------------------- receptor negro: +Z es la punta

def receiver():
    def rod(name, group, half, z0, z1):
        return {"name": name, "g": group, "from": [8 - half, 8 - half, z0], "to": [8 + half, 8 + half, z1]}

    boxes = [rod("vara", "vara", 1.0, -3, 14.5), rod("punta_1", "punta", 0.7, 14.5, 17), rod("punta_2", "punta", 0.35, 17, 19)]

    def colour(p, n, box):
        half = (box["to"][0] - box["from"][0]) / 2
        edge = np.sort(np.abs(p - 8)[:, :2], 1)[:, 0] > half - 0.3          # el canto, apenas mas claro; nada de brillo
        base = np.where(edge[:, None], np.array([0x2E, 0x2E, 0x34]), np.array([0x17, 0x17, 0x1A]))
        return hornear.opaque(base * (1 + 0.10 * noise(p, 0.5))[:, None])

    return hornear.bake(boxes, colour, 64, 2)


# ---------------------------------------------------------------- alma: jirones de luz, de la victima (-Z) a la mano (+Z)

SOUL = (-10.0, 24.0)


def soul(frame):
    boxes = []
    for k, angle in enumerate((-45, -22.5, 0, 22.5, 45)):    # laminas a lo largo, en abanico alrededor del eje
        for flat in (0, 1):
            a, b = [-1.0, -1.0, SOUL[0]], [17.0, 17.0, SOUL[1]]
            a[flat] = b[flat] = 8.0
            if abs(angle) == 45 and flat:
                continue                                     # a 45 grados las dos series coinciden
            boxes.append({"name": "jiron_%d_%d" % (k, flat), "g": "jirones", "k": k * 2 + flat, "from": a, "to": b,
                          "rot": ("z", angle, (8, 8, 8)) if angle else None, "faces": ("west", "east") if flat == 0 else ("down", "up")})
    # un resplandor de frente, para quien tira de ella: visto de canto no habria nada
    for k, z in enumerate((-4.0, 6.0)):
        boxes.append({"name": "resplandor_%d" % k, "g": "resplandor", "k": 20 + k, "from": [1.0, 1.0, z], "to": [15.0, 15.0, z], "faces": ("north", "south")})

    def colour(p, n, box):
        d = p - 8
        r = np.hypot(d[:, 0], d[:, 1])
        if box["g"] == "resplandor":
            reach = 5.5 if box["k"] == 20 else 3.0
            ang = np.arctan2(d[:, 1], d[:, 0])
            glow = np.clip(1 - r / (reach * (1 + 0.18 * np.sin(ang * 5 + frame * 2.1))), 0, 1)
            rgb = hornear.ramp([(0, 0x8A5BE0), (0.5, 0xC3A2FF), (1, 0xF4ECFF)], glow)
            return np.concatenate([rgb, (150 * glow ** 0.8)[:, None]], 1)
        t = (p[:, 2] - SOUL[0]) / (SOUL[1] - SOUL[0])        # 0 en el cuerpo, 1 en la mano
        side = d @ np.array([n[1], -n[0], 0.0])
        body = np.where(t < 0.18, np.sqrt(np.clip(t / 0.18, 0, 1)), np.clip(1 - (t - 0.18) / 0.82, 0, 1) ** 1.15)
        half = 0.35 + 6.2 * body
        light = np.zeros(len(p))
        for j in range(3):                                   # cada lamina lleva tres hebras que ondulan
            phase = box["k"] * 1.9 + j * 2.4 + frame * 2.1
            path = half * 0.72 * np.sin(t * (5.0 + j) + phase)
            width = 0.35 + 1.5 * body
            light = np.maximum(light, np.clip(1 - np.abs(side - path) / width, 0, 1) * np.clip((1.02 - 0.14 * j - t) * 9, 0, 1))
        haze = 0.30 * np.clip(1 - np.abs(side) / half, 0, 1)
        light = np.maximum(light, haze)
        rgb = hornear.ramp([(0, 0x7A4BD6), (0.45, 0xB58CFF), (0.8, 0xE2D2FF), (1, 0xFFFFFF)], np.clip(light * 0.75 + t * 0.4, 0, 1))
        return np.concatenate([rgb, (205 * light ** 0.9 * np.clip(t * 14, 0, 1))[:, None]], 1)

    return hornear.bake(boxes, colour, 256, 2)


if __name__ == "__main__":
    what, photo = sys.argv[1], sys.argv[2]
    if what == "receptor":
        assemble("black_receiver", *receiver(), 1.0)
        montar.shots(photo, around(1, ((30, 14, 20), (40, 0, 0), (4, 5, 34))), crop=.45)
    elif what == "alma":
        for f in (2, 1, 0):
            assemble("human_soul" + ("_%d" % f if f else ""), *soul(f), 1.0)
        montar.shots(photo, around(1, ((44, 0, 6), (30, 18, 34), (0, 3, 48))), crop=.45)
