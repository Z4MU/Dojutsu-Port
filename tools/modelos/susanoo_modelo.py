"""Modelos del Susanoo, primera parte (DJT-524): costillas y llamas.

    py -3 tools/modelos/susanoo_modelo.py costillas|llamas <foto.png>      (Blockbench abierto y con el turno)

Hechos desde cero con la ficha 3.52 de INVESTIGACION_VISUAL_NARUTO.md. Van en gris: el juego los tine con el color de cada
personaje. `susanoo_ribs` es el hueso y `susanoo_ribs_1`, con las mismas piezas, solo el borde, que lleva otro color.
Un bloque son 16 unidades; los pies de quien lo lleva quedan en Y -12 y mira a +Z.
"""
import sys

import numpy as np

import hornear
import montar
from chibaku_modelo import around, assemble, noise

FEET = -12.0
MID = 8.0

# De abajo arriba: altura del par, ancho, fondo por detras y por delante
PAIRS = ((6.5, 12.6, 11.5, 11.2), (13.8, 14.6, 12.5, 12.4), (21.0, 15.6, 13.0, 12.8), (28.0, 14.8, 12.6, 12.2), (34.8, 11.4, 11.0, 10.4))
CORNER, TURN = 5.5, 4.0                                      # lo que se come cada esquina a 45 grados, detras y delante


def ribs():
    """Cinco pares flotando, sin columna. Cada costilla son cinco tramos en C, cada uno un poco mas bajo y mas fino."""
    boxes = []
    for level, (y, wide, back, front) in enumerate(PAIRS):
        for sign, side in ((1, "izq"), (-1, "der")):
            tip = wide * 0.36
            path = ((1.8, -back), (wide - CORNER, -back), (wide, CORNER - back), (wide, front - TURN), (wide - TURN, front), (tip, front))
            for k, name in enumerate(("espalda", "esquina", "costado", "vuelta", "punta")):
                (x0, z0), (x1, z1) = path[k], path[k + 1]
                tall, thick = (3.4, 3.4, 3.2, 2.9, 2.4)[k], (1.7, 1.7, 1.6, 1.5, 1.3)[k]
                length = np.hypot(x1 - x0, z1 - z0) + (0.5 if k < 4 else 0.0)
                centre = np.array([MID + sign * (x0 + x1) / 2, FEET + y - 0.62 * k, MID + (z0 + z1) / 2])
                along = 2 if name == "costado" else 0        # el costado va a lo largo; los demas, a lo ancho
                half = np.array([thick, tall, length] if along == 2 else [length, tall, thick]) / 2
                ends = {"espalda": ("west",) if sign > 0 else ("east",), "punta": ("west",) if sign > 0 else ("east",)}.get(name, ())
                sides = ("east", "west") if along == 2 else ("north", "south")
                turn = {"esquina": -45 * sign, "vuelta": 45 * sign}.get(name)
                boxes.append({"name": "costilla_%d_%s_%s" % (level + 1, side, name), "g": "par_%d_%s" % (level + 1, side),
                              "from": list(centre - half), "to": list(centre + half), "half": half, "centre": centre, "along": along, "free": bool(ends),
                              "faces": sides + ("up", "down") + ends, "rot": ("y", turn, tuple(centre)) if turn else None})
    return boxes


def edge_of(p, n, box):
    """Lo que falta hasta el borde de la cara, sin contar las juntas entre tramos."""
    d, m = p - box["centre"], n
    if box["rot"]:
        d, m = hornear.turn(d, "y", -box["rot"][1]), hornear.turn(n, "y", -box["rot"][1])
    face = int(np.argmax(np.abs(m)))
    gaps = [box["half"][k] - np.abs(d[:, k]) for k in range(3) if k != face and k != box["along"]]
    return np.min(gaps, 0)


def bone(p, n, box):
    """El hueso: humo en tres tonos, mas claro por arriba y por fuera."""
    out = np.sign((p - MID)[:, 0] * n[0] + (p - MID)[:, 2] * n[2])
    light = 0.74 + 0.14 * n[1] + 0.08 * out + 0.05 * noise(p, 1.0) + 0.10 * noise(p * (1, 0.5, 1), 2.0)
    grey = np.round(np.clip(light, 0.45, 1.0) * 12) / 12 * 255
    alpha = np.where(edge_of(p, n, box) < 0.5, 90, 152)
    return np.stack([grey, grey, grey, alpha], 1)


def rim(p, n, box):
    """Solo el contorno."""
    alpha = np.where(edge_of(p, n, box) < 0.5, 205, 0)
    return np.stack([np.full(len(p), 255.0)] * 3 + [alpha], 1)


# ---------------------------------------------------------------- llamas: por la espalda y los costados, nunca por delante

def flames(frame):
    boxes = []

    def sheet(name, x0, x1, z0, z1, start, turn=None):
        flat = 2 if z0 == z1 else 0
        boxes.append({"name": name, "g": "llamas", "from": [MID + x0, FEET, MID + z0], "to": [MID + x1, 32.0, MID + z1], "start": start, "flat": flat,
                      "origin": np.array([MID + (x0 + x1) / 2, 0.0, MID + (z0 + z1) / 2]), "faces": ("north", "south") if flat == 2 else ("west", "east"),
                      "rot": ("y", turn, (MID + (x0 + x1) / 2, 10.0, MID + (z0 + z1) / 2)) if turn else None})

    sheet("llama_espalda", -8, 8, -15, -15, 0)
    sheet("llama_esquina_izq", 5.5, 17.5, -10.5, -10.5, 20, -45)
    sheet("llama_esquina_der", -17.5, -5.5, -10.5, -10.5, 40, 45)
    sheet("llama_costado_izq", 16, 16, -6, 5, 60)
    sheet("llama_costado_der", -16, -16, -6, 5, 80)

    def colour(p, n, box):
        d = p - box["origin"]
        if box["rot"]:
            d = hornear.turn(d, "y", -box["rot"][1])
        across, y = d[:, 0 if box["flat"] == 2 else 2], p[:, 1] - FEET
        seed = np.random.default_rng(int(box["start"]))
        light = np.zeros(len(p))
        for tongue in range(11):
            foot, tall = seed.uniform(0, 25), seed.uniform(12, 19)
            foot += (frame + tongue) % 4 * 1.0                   # sube a pequenos saltos
            tall *= 0.86 + 0.14 * np.sin(frame * np.pi / 2 + tongue * 1.7)
            middle, wide = seed.uniform(-5.5, 5.5), seed.uniform(2.0, 3.4)
            t = (y - foot) / tall
            body = np.where(t < 0.25, np.sqrt(np.clip(t / 0.25, 0, 1)), np.clip(1 - (t - 0.25) / 0.75, 0, 1) ** 0.8)
            sway = middle + 1.3 * np.sin(t * 5 + tongue + frame * np.pi / 2) * np.clip(t, 0, 1)
            inside = np.clip(1.25 - np.abs(across - sway) / (wide * body + 0.01), 0, 1) * (t > 0) * (t < 1)
            light = np.maximum(light, inside * (1.0 - 0.55 * t) * np.clip(t * 5, 0, 1))
        grey = 175 + 80 * light
        light = light * np.clip((box["to"][1] - p[:, 1]) / 6, 0, 1)
        alpha = np.where(light > 0.12, 50 + np.round(np.clip(light, 0, 1) * 4) / 4 * 68, 0)     # el juego no pinta por debajo de 26
        return np.stack([grey, grey, grey, alpha], 1)

    return hornear.bake(boxes, colour, 128, 1)


if __name__ == "__main__":
    what, photo = sys.argv[1], sys.argv[2]
    if what == "costillas":
        pieces = ribs()
        for name, paint in (("susanoo_ribs_1", rim), ("susanoo_ribs", bone)):
            assemble(name, *hornear.bake(pieces, paint, 256, 2), 1.0)
        montar.shots(photo, around(1, ((0, 8, 75), (55, 16, 50), (75, 6, 0), (-50, 30, -55))), crop=.45)
    elif what == "llamas":
        for f in (3, 2, 1, 0):
            assemble("susanoo_flames" + ("_%d" % f if f else ""), *flames(f), 1.0)
        montar.shots(photo, around(1, ((0, 8, 75), (55, 16, -50), (75, 6, 0))), crop=.45)
