"""Modelos del Susanoo, primera parte: costillas y llamas (DJT-524) y esqueleto (DJT-525).

    py -3 tools/modelos/susanoo_modelo.py costillas|llamas|torax|calavera|brazo <foto.png>      (Blockbench abierto y con el turno)

Hechos desde cero con la ficha 3.52 de INVESTIGACION_VISUAL_NARUTO.md. Van en gris: el juego los tine con el color de cada
personaje. `susanoo_ribs` es el hueso y `susanoo_ribs_1`, con las mismas piezas, solo el borde, que lleva otro color.
Un bloque son 16 unidades; mira a +Z. Los pies de quien lo lleva quedan en Y -12 en las costillas y las llamas, y en Y -16 en el
torax. La calavera y el brazo tienen su propio origen: donde van lo dice `SusanooRenderer`.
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


def ribs(pairs=PAIRS, feet=FEET, tall_by=(3.4, 3.4, 3.2, 2.9, 2.4)):
    """Cinco pares flotando, sin columna. Cada costilla son cinco tramos en C, cada uno un poco mas bajo y mas fino."""
    boxes = []
    for level, (y, wide, back, front) in enumerate(pairs):
        for sign, side in ((1, "izq"), (-1, "der")):
            tip = wide * 0.36
            path = ((1.8, -back), (wide - CORNER, -back), (wide, CORNER - back), (wide, front - TURN), (wide - TURN, front), (tip, front))
            for k, name in enumerate(("espalda", "esquina", "costado", "vuelta", "punta")):
                (x0, z0), (x1, z1) = path[k], path[k + 1]
                tall, thick = tall_by[k], (1.7, 1.7, 1.6, 1.5, 1.3)[k]
                length = np.hypot(x1 - x0, z1 - z0) + (0.5 if k < 4 else 0.0)
                centre = np.array([MID + sign * (x0 + x1) / 2, feet + y - 0.62 * k, MID + (z0 + z1) / 2])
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
        d = p - np.array(box["rot"][2])                      # el giro puede no ser por su centro
        d, m = hornear.turn(d, box["rot"][0], -box["rot"][1]), hornear.turn(n, box["rot"][0], -box["rot"][1])
        d = d + np.array(box["rot"][2]) - box["centre"]
    face = int(np.argmax(np.abs(m)))
    gaps = [box["half"][k] - np.abs(d[:, k]) for k in range(3) if k != face and k != box["along"]]
    return np.min(gaps, 0)


def bone(p, n, box):
    """El hueso: humo en tres tonos, mas claro por arriba y por fuera."""
    out = np.sign((p - MID)[:, 0] * n[0] + (p - MID)[:, 2] * n[2])
    light = 0.74 + 0.14 * n[1] + 0.08 * out + 0.05 * noise(p, 1.0) + 0.10 * noise(p * (1, 0.5, 1), 2.0)
    grey = np.round(np.clip(light, 0.45, 1.0) * 12) / 12 * 255
    alpha = np.where(edge_of(p, n, box) < box.get("line", 0.5), 90, 152)
    return np.stack([grey, grey, grey, alpha], 1)


def rim(p, n, box):
    """Solo el contorno."""
    alpha = np.where(edge_of(p, n, box) < box.get("line", 0.5), 205, 0)
    return np.stack([np.full(len(p), 255.0)] * 3 + [alpha], 1)


# ---------------------------------------------------------------- esqueleto (DJT-525): de cintura para arriba

def piece(name, group, low, high, rot=None, kind="hueso"):
    low, high = np.array(low, float), np.array(high, float)
    return {"name": name, "g": group, "from": list(low), "to": list(high), "half": (high - low) / 2, "centre": (high + low) / 2, "along": -1, "rot": rot, "kind": kind}


CHEST = ((9.9, 13.1, 13.2, 13.0), (15.7, 16.0, 13.4, 13.6), (21.4, 17.9, 13.5, 13.8), (27.2, 18.9, 13.5, 13.8), (33.0, 17.9, 13.4, 13.4), (38.4, 14.7, 13.0, 12.2))


def chest():
    """Columna de vertebras gordas, seis pares de costillas, claviculas y omoplatos."""
    feet = -16.0
    boxes = []
    for i in range(9):
        y = feet + 5.2 + 4.95 * i
        boxes.append(piece("vertebra_%d" % (i + 1), "columna", (MID - 2.4, y - 1.8, MID - 16.0), (MID + 2.4, y + 1.8, MID - 11.8)))
        boxes.append(piece("espina_%d" % (i + 1), "columna", (MID - 0.8, y - 1.4, MID - 18.6), (MID + 0.8, y + 0.8, MID - 16.0)))
    boxes += ribs(CHEST, feet, (2.8, 2.8, 2.7, 2.5, 2.2))
    for sign, side in ((1, "izq"), (-1, "der")):
        def span(name, x0, x1, y0, y1, z0, z1, turn):
            pivot = (MID + sign * x0, (y0 + y1) / 2 + feet, MID + (z0 + z1) / 2)
            boxes.append(piece(name + "_" + side, "hombros", (min(MID + sign * x0, MID + sign * x1), feet + y0, MID + z0),
                               (max(MID + sign * x0, MID + sign * x1), feet + y1, MID + z1), ("y", turn * sign, pivot)))

        span("clavicula", 1.6, 18.6, 43.4, 45.9, 4.4, 6.9, 22.5)
        span("omoplato", 4.6, 15.0, 39.6, 46.4, -17.2, -15.8, -22.5)
    return boxes


SKULL = [("craneo", "craneo", 7.2, 12.8, 19.2, -8.8, 6.2), ("coronilla", "craneo", 5.5, 19.2, 21.1, -7.0, 4.8), ("nuca", "craneo", 5.6, 5.9, 11.4, -8.3, 0.6),
         ("sien", "craneo", 7.4, 11.4, 12.8, -8.3, 4.6), ("ceja", "cara", 7.2, 12.4, 14.3, 6.2, 7.6), ("maxilar", "cara", 4.6, 5.2, 6.9, 3.4, 6.9),
         ("tabique", "cara", 1.0, 8.4, 12.4, 5.4, 7.3), ("mandibula", "mandibula", 4.6, 0.2, 2.0, 2.4, 7.0), ("cuello", "cuello", 2.2, 1.6, 5.9, -11.0, -6.6)]


def skull():
    """La calavera, con el cuello. Su origen, abajo, va a 2,7 bloques de los pies."""
    boxes = [piece(name, group, (MID - w, y0, MID + z0), (MID + w, y1, MID + z1)) for name, group, w, y0, y1, z0, z1 in SKULL]
    boxes.append(piece("nariz", "cara", (MID - 0.9, 6.9, MID + 5.4), (MID + 0.9, 8.4, MID + 6.4), kind="hueco"))
    for sign, side in ((1, "izq"), (-1, "der")):
        def part(name, group, x0, x1, y0, y1, z0, z1, kind="hueso"):
            a, b = sorted((MID + sign * x0, MID + sign * x1))
            boxes.append(piece(name + "_" + side, group, (a, y0, MID + z0), (b, y1, MID + z1), kind=kind))

        part("pomulo", "cara", 4.9, 7.4, 7.6, 11.4, 2.6, 7.2)
        part("cuenca", "ojos", 1.0, 4.9, 8.4, 12.4, 4.9, 5.4, "hueco")
        part("ojo", "ojos", 1.8, 4.3, 9.3, 11.3, 5.5, 6.0, "ojo")
        part("rama", "mandibula", 5.0, 6.6, 0.8, 7.6, -1.6, 2.6)
    for row, y0, y1 in (("arriba", 3.5, 5.2), ("abajo", 2.0, 3.4)):
        for i in range(6):
            x = MID - 3.6 + 1.44 * i
            boxes.append(piece("diente_%s_%d" % (row, i + 1), "dientes", (x - 0.5, y0, MID + 5.6), (x + 0.5, y1, MID + 6.8), kind="diente"))
    boxes.append(piece("boca", "dientes", (MID - 4.4, 2.0, MID + 4.6), (MID + 4.4, 5.2, MID + 5.2), kind="hueco"))
    return boxes


JOINT = np.array([MID, 26.0, MID])                           # el hombro en el brazo, y el codo en el antebrazo


def bone_of(boxes, name, group, sign, x0, x1, y0, y1, z0, z1, origin=JOINT, rot=None, line=0.5):
    a, b = sorted((sign * x0, sign * x1))
    boxes.append(piece(name, group, origin + (a, y0, z0), origin + (b, y1, z1), rot and (rot[0], rot[1], tuple(origin))))
    boxes[-1]["line"] = line


def upper_arm():
    """Del hombro al codo, recto hacia abajo; vale para los dos lados. `SusanooRenderer` lo gira."""
    boxes = []
    bone_of(boxes, "hombro", "brazo", 1, -2.7, 2.7, -2.7, 2.7, -2.7, 2.7)
    bone_of(boxes, "humero", "brazo", 1, -1.6, 1.6, -14.9, -2.7, -1.6, 1.6)
    bone_of(boxes, "codo", "brazo", 1, -2.1, 2.1, -19.1, -14.9, -2.1, 2.1)
    return boxes


def forearm(sign):
    """Del codo a la mano, de seis dedos, recto hacia abajo y con la palma hacia atras."""
    side = "izq" if sign > 0 else "der"
    boxes = []
    bone_of(boxes, "radio", "antebrazo_" + side, sign, -2.1, -0.5, -15.0, -1.9, -0.8, 0.8)
    bone_of(boxes, "cubito", "antebrazo_" + side, sign, 0.5, 2.1, -15.0, -1.9, -0.8, 0.8)
    hand = "mano_" + side
    bone_of(boxes, "palma", hand, sign, -4.1, 4.1, -19.6, -15.0, -1.2, 1.2)
    for i in range(5):                                       # los dedos son finos: con el borde normal no se veria hueso
        x, long = -3.5 + 1.75 * i, (3.0, 3.6, 3.8, 3.5, 2.8)[i]
        bone_of(boxes, "dedo_%d" % (i + 1), hand, sign, x - 0.6, x + 0.6, -19.6 - long, -19.6, -0.6, 0.6, line=0.25)
        bone_of(boxes, "garra_%d" % (i + 1), hand, 1, -0.5, 0.5, -2.6, 0.1, -0.5, 0.5, JOINT + (sign * x, -19.6 - long, 0), ("x", 22.5), 0.25)
    bone_of(boxes, "dedo_6", hand, sign, -6.4, -4.1, -18.4, -17.1, -0.6, 0.6, line=0.25)
    bone_of(boxes, "garra_6", hand, sign, -6.4, -5.4, -21.0, -18.4, -0.5, 0.5, line=0.25)
    return boxes


def bones(p, n, box):
    """Hueso, y los huecos de la calavera."""
    kind = box.get("kind", "hueso")
    out = bone(p, n, box)
    if kind == "hueco":
        out[:, :3], out[:, 3] = 38, 215
    return out


def rims(p, n, box):
    return rim(p, n, box) if box.get("kind", "hueso") == "hueso" else np.zeros((len(p), 4))


def eyes(p, n, box):
    """Lo unico opaco, dos luces sin pupila; y los dientes, igual de claros pero translucidos."""
    out = np.full((len(p), 4), 255.0)
    if box["kind"] == "diente":
        out[:, :3], out[:, 3] = 225, 165
    return out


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
    elif what == "torax":
        for name, paint in (("susanoo_spine_1", rims), ("susanoo_spine", bones)):
            assemble(name, *hornear.bake(chest(), paint, 512, 2), 1.0)
        montar.shots(photo, around(1, ((0, 8, 85), (62, 18, 56), (85, 6, 0), (-56, 34, -62))), crop=.45)
    elif what == "calavera":
        lights = [b for b in skull() if b["kind"] in ("ojo", "diente")]
        rest = [b for b in skull() if b["kind"] not in ("ojo", "diente")]
        for name, boxes, paint in (("susanoo_skull_2", lights, eyes), ("susanoo_skull_1", rest, rims), ("susanoo_skull", rest, bones)):
            assemble(name, *hornear.bake(boxes, paint, 256, 2), 1.0)
        montar.shots(photo, around(1, ((0, 6, 45), (30, 10, 32), (45, 4, 0))), crop=.45)
    elif what == "brazo":
        for f, boxes, paint in ((5, forearm(-1), rims), (4, forearm(-1), bones), (3, forearm(1), rims), (1, upper_arm(), rims), (0, upper_arm(), bones), (2, forearm(1), bones)):
            assemble("susanoo_arm" + ("_%d" % f if f else ""), *hornear.bake(boxes, paint, 256, 4), 1.0)
        montar.shots(photo, around(1, ((0, 4, 65), (46, 10, 46), (65, 4, 0))), crop=.45)
    elif what == "llamas":
        for f in (3, 2, 1, 0):
            assemble("susanoo_flames" + ("_%d" % f if f else ""), *flames(f), 1.0)
        montar.shots(photo, around(1, ((0, 8, 75), (55, 16, -50), (75, 6, 0))), crop=.45)
