"""Misil del Camino Asura (DJT-362): corto, gordo, de punta redonda y sin aletas, con la llama en estrella.

    py -3 tools/modelos/asura_path_modelo.py <foto.png>      (Blockbench abierto y con el turno)

Hecho desde cero con la ficha 3.58 de INVESTIGACION_VISUAL_NARUTO.md. +Z es la punta. Tres fotogramas: solo cambia la llama.
"""
import math
import sys

import numpy as np

import hornear
import montar

LENGTH = 1.95                           # bloques, de la tobera a la punta
# z desde, z hasta, ancho, color
STEPS = [(-4, -1, 5.0, "tobera"), (-1, 10, 8.0, "atras"), (10, 12, 9.0, "banda"), (12, 23, 8.0, "delante"),
         (23, 25.5, 7.0, "delante"), (25.5, 27, 5.0, "delante"), (27, 28, 2.6, "delante")]
PIXELS = STEPS[-1][1] - STEPS[0][0]
SCALE = round(LENGTH * 16 / PIXELS, 3)
CENTRE = (STEPS[0][0] + STEPS[-1][1]) / 2
COLOURS = {"tobera": (0x17161B, 0x24232A, 0x3A3942), "atras": (0x2C2B34, 0x4A4853, 0x6D6B78),
           "banda": (0x1B1A20, 0x2B2A31, 0x4A4955), "delante": (0x77757F, 0xA7A5B2, 0xE4E3EC)}
FIRE = [(0, 0xE8561A), (0.35, 0xFF8A1E), (0.65, 0xFFC94A), (1, 0xFFF3B0)]


def boxes(frame):
    out = []
    for i, (z0, z1, width, kind) in enumerate(STEPS):
        narrow = width * 0.4142                              # cuatro cajas asi dan un contorno de ocho lados
        for k, (w, h, angle) in enumerate(((width, narrow, 0), (narrow, width, 0), (width, narrow, 45), (narrow, width, 45))):
            z = 0.06 * k                                     # nunca dos caras en el mismo plano
            out.append({"name": "bola_%s_%d_%d" % (kind, i, k), "g": "misil", "kind": kind, "from": (8 - w / 2, 8 - h / 2, z0 + z),
                        "to": (8 + w / 2, 8 + h / 2, z1 - z), "rot": ("z", 45, (8, 8, 8)) if angle else None})
    tail = (9.0, 11.0, 7.5)[frame]
    for k, axis in enumerate((0, 1)):                        # a lo largo del vuelo: la ven los demas
        a, b = [2.0, 2.0, STEPS[0][0] - tail], [14.0, 14.0, STEPS[0][0] + 1.0]
        a[axis] = b[axis] = 8.0
        for angle in (0, 45):
            out.append({"name": "llama_%d_%d" % (k, angle), "g": "llama", "kind": "llama", "tail": tail, "frame": frame, "from": a, "to": b,
                        "rot": ("z", 45, (8, 8, 8)) if angle else None, "faces": ("west", "east") if axis == 0 else ("down", "up")})
    out.append({"name": "llama_estrella", "g": "llama", "kind": "estrella", "frame": frame, "from": (1.0, 1.0, STEPS[0][0] - 1.0), "to": (15.0, 15.0, STEPS[0][0] - 1.0),
                "faces": ("north", "south")})                # de frente: la ve quien lo dispara
    return out


def colour(p, n, box):
    kind = box["kind"]
    d = p - 8
    r = np.hypot(d[:, 0], d[:, 1])
    if kind == "llama":
        along = np.clip((STEPS[0][0] + 1 - p[:, 2]) / (box["tail"] + 1), 0, 1)
        waves = 0.75 + 0.25 * np.sin(p[:, 2] * 1.7 + box["frame"] * 2.1 + np.sign(d[:, 0] + d[:, 1]) * 0.9)
        width = 3.0 * (1 - along) ** 0.7 * waves
        heat = 1 - r / np.maximum(width, 0.01)
        return np.concatenate([hornear.ramp(FIRE, np.clip(heat * 1.2 * (1 - 0.5 * along), 0, 1)), np.where(heat > 0, 255, 0)[:, None]], 1)
    if kind == "estrella":
        angle = np.arctan2(d[:, 1], d[:, 0]) + box["frame"] * 0.35
        reach = 2.0 + 1.5 * np.abs(np.cos(angle * 3.5)) ** 5      # mas estrecha que el cuerpo: por detras se ve el misil (DJT-522)
        heat = 1 - r / reach
        return np.concatenate([hornear.ramp(FIRE, np.clip(heat * 1.5, 0, 1)), np.where(heat > 0, 255, 0)[:, None]], 1)
    low, mid, high = COLOURS[kind]
    if n[2] > 0.5 and kind == "delante":                      # la punta, redondeada con la luz
        lit = 0.95 - 0.16 * r + 0.06 * d[:, 1]
        return hornear.opaque(hornear.ramp([(0, low), (0.5, mid), (1, high)], np.clip(lit, 0, 1)))
    lit = 0.5 + 0.42 * (n[1] * 0.85 + n[0] * 0.35) + (0.12 * n[2] if n[2] > 0 else 0)
    lit = np.full(len(p), lit)
    lit += np.where(np.abs(np.mod(p[:, 2], 5.5) - 0.3) < 0.3, -0.16, 0) * (kind in ("delante", "atras"))   # juntas de chapa
    lit += np.where((np.abs(np.mod(p[:, 2], 5.5) - 1.6) < 0.3) & (np.abs(d @ np.array([n[1], -n[0], 0])) < 0.35), -0.2, 0) \
        * (kind == "atras")                                  # remaches
    return hornear.opaque(hornear.ramp([(0, low), (0.5, mid), (1, high)], np.round(np.clip(lit, 0, 1) * 8) / 8))


if __name__ == "__main__":
    ground = {"ground": {"scale": [SCALE] * 3, "translation": [0, 0, round(-(CENTRE - 8) * SCALE, 3)]}}
    for frame in (2, 1, 0):
        name = "asura_path" + ("_%d" % frame if frame else "")
        n = hornear.mount(name, boxes(frame), colour, 256, 2, ground)
    montar.shots(sys.argv[1], [([p[0], p[1] + 8, p[2]], [0, 8, 0]) for p in
                               ((35, 16, 40), (55, 0, 0), (0, 0, -50), (0, 50, 0.1), (20, 10, -45), (0, 0, 50))], crop=.42)
    print(n, "cubos; escala", SCALE)
