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
    """Hoja plana (3x1), de canto a 45 grados para que se vea igual de lado que desde arriba; la punta, en bisel."""
    def blade(name, group, low, high, z0, z1):
        return {"name": name, "g": group, "from": [7.5, 8 + low, z0], "to": [8.5, 8 + high, z1], "rot": ("z", 45, (8, 8, 8))}

    boxes = [blade("hoja", "hoja", -1.5, 1.5, -3, 14.5), blade("bisel_1", "bisel", -1.5, 0.5, 14.5, 16.5),
             blade("bisel_2", "bisel", -1.5, -0.5, 16.5, 18.5)]

    def colour(p, n, box):
        d, n = hornear.turn(p - 8, "z", -45), hornear.turn(n, "z", -45)      # como si no estuviera girada
        ridge = (np.abs(n[0]) > 0.5) & (np.abs(d[:, 1] - 0.25) < 0.26)       # la arista, a lo largo de cada cara
        rgb = np.where(ridge[:, None], np.array([0x3A, 0x3A, 0x40]), np.array([0x17, 0x17, 0x1A]))
        rgb = np.where((np.abs(n[0]) < 0.5) & ~ridge[:, None], np.array([0x24, 0x24, 0x29]), rgb)            # los cantos; nada de brillo
        return hornear.opaque(rgb * (1 + 0.10 * noise(p, 0.5))[:, None])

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


# ---------------------------------------------------------------- Rey del Infierno: mira a +Z, el suelo en Y -16

X = 8.0
KING_SCALE = 1.6


# La lengua en cada fotograma: hasta donde llega (Z), largo y giro de los brazos, y alto del antebrazo con la mano
TONGUES = {4: (12.5, 2.0, 22.5, 4.0), 5: (16.5, 4.5, 45, 7.0), 6: (20.0, 6.5, 45, 8.5), 7: (20.0, 6.5, 45, 8.5)}


def arms_of_the_tongue(box, reach, arm, spread, fore, sway):
    """La lengua morada sale de la garganta, cae un poco y se parte en dos brazos con las manos abiertas (ficha 3.60)."""
    box("lengua", "lengua_raiz", -3.4, 3.4, -9.5, -6.0, 7.4, min(13.5, reach))
    if reach > 13.5:
        box("lengua", "lengua_caida", -3.0, 3.0, -11.0, -7.8, 12.5, reach)
    base = -10.6 if reach > 13.5 else -9.2                   # por donde salen los brazos
    box("lengua", "lengua_punta", -3.6, 3.6, base - 0.5, base + 2.9, reach - 1.5, reach + 1.0)
    turn = np.radians(spread)
    for sign, side in ((1, "izq"), (-1, "der")):
        def limb(name, x0, x1, y0, y1, z0, z1, rot):
            box("brazos", name + "_" + side, min(x0, x1), max(x0, x1), y0, y1, z0, z1, kind="lengua", rot=rot)

        root = (sign * 2.2, base + 1.2, reach)
        limb("brazo", root[0] - 1.1, root[0] + 1.1, base, base + 2.2, reach - 0.6, reach + arm, ("y", spread * sign, (X + root[0], root[1], root[2])))
        ex, ez = root[0] + sign * arm * np.sin(turn), reach + arm * np.cos(turn)       # el codo
        lean = ("x", 22.5, (X + ex, base, ez))
        top = base + fore * 0.62 + sway
        limb("antebrazo", ex - 1.0, ex + 1.0, base - 0.3, top, ez - 1.0, ez + 0.9, lean)
        limb("palma", ex - 1.5, ex + 1.5, top - 0.2, top + 2.2, ez - 0.6, ez + 0.6, lean)
        long = fore * 0.30
        for i, (x, tall) in enumerate(((-1.5, 0.8), (-0.7, 1.0), (0.1, 0.95), (0.9, 0.75))):
            limb("dedo_%d" % i, ex + x, ex + x + 0.6, top + 2.2, top + 2.2 + long * tall, ez - 0.3, ez + 0.5, lean)
        limb("pulgar", ex - sign * 1.5, ex - sign * 2.4, top + 0.6, top + 2.4, ez - 0.3, ez + 0.5, lean)


def king(opened, flicker, tongue=None):
    boxes = []

    def box(group, name, x0, x1, y0, y1, z0, z1, kind=None, **more):
        boxes.append(dict({"name": name, "g": group, "kind": kind or group, "from": [X + x0, y0, z0], "to": [X + x1, y1, z1]}, **more))

    def pair(group, name, x0, x1, *rest, **more):
        box(group, name + "_izq", x0, x1, *rest, **more)
        box(group, name + "_der", -x1, -x0, *rest, **more)

    for i, y in enumerate(range(-16, 20, 4)):                # el gran cuello redondo, detras
        half = np.sqrt(max(0.0, 22.5 ** 2 - (y + 2 + 3) ** 2))
        box("cuello_rojo", "cuello_%d" % i, -half, half, y, y + 4, 1.0, 4.0)
    box("cabeza", "nuca", -9, 9, -16, 20, 4.0, 7.0)
    pair("cabeza", "mejilla", 6, 9, -16, 7, 7.0, 16.0)
    box("cabeza", "frente", -9, 9, 7, 20, 7.0, 16.0)
    pair("cabeza", "arco", 4, 6, 4, 7, 7.0, 16.0)
    pair("cabeza", "pomulo", 6.5, 9.6, 7, 11, 14.5, 16.8)
    box("boca", "garganta", -6, 6, -16, 7, 7.0, 7.4)
    pair("boca", "labio", 6, 7.2, -16, 5, 15.8, 16.9, kind="gris")
    pair("boca", "labio_arco", 4.2, 6.6, 4.6, 6.2, 15.8, 16.9, kind="gris")
    box("boca", "labio_arriba", -4.6, 4.6, 6.2, 7.6, 15.8, 17.1, kind="gris")
    if opened:
        for i, x in enumerate((-5.6, -3.4, -1.1, 1.2, 3.5)):
            top = 4.0 if abs(x + 1.05) > 3.6 else 6.6
            box("dientes", "diente_%d" % i, x, x + 2.1, top - 3.0, top, 13.6, 15.0)
            box("dientes", "punta_%d" % i, x + 0.55, x + 1.55, top - 4.6, top - 3.0, 13.8, 14.8)
        pair("solapa", "solapa", 7.2, 10.6, -15.5, 3.5, 16.4, 17.4)      # plegada a los lados
        if tongue:
            arms_of_the_tongue(box, *tongue, sway=0.5 * flicker)
    else:
        box("solapa", "solapa", -6.2, 6.2, -16, 6.2, 15.4, 16.6)
    box("nariz", "nariz", -3.6, 3.6, 8.0, 12.0, 16.0, 19.0, kind="gris")
    pair("nariz", "aleta", 3.0, 4.6, 8.0, 10.6, 16.0, 18.0, kind="gris")
    box("nariz", "puente", -1.8, 1.8, 12.0, 17.0, 16.0, 17.6, kind="gris")
    pair("ojos", "ojo", 2.6, 7.6, 12.2, 16.2, 15.9, 16.5)
    for sign, side in ((1, "izq"), (-1, "der")):
        x0, x1 = sorted((sign * 1.6, sign * 9.6))
        boxes.append({"name": "ceja_" + side, "g": "cejas", "kind": "cejas", "from": [X + x0, 16.4, 16.4], "to": [X + x1, 18.6, 18.0],
                      "rot": ("z", 22.5 * sign, (X + sign * 1.6, 17.0, 17.0))})
    pair("panos", "pano", 9, 12, -12, 19, 6.0, 14.0)
    box("gorro", "gorro", -10, 10, 20, 27, 3.0, 17.0)
    box("gorro", "borde", -10.6, 10.6, 19.4, 21.0, 2.6, 17.4)
    pair("gorro", "ala", 10, 14, 21, 26, 6.0, 14.0)
    pair("gorro", "ala_punta", 14, 17, 23, 27, 8.0, 12.0)
    pair("plumas", "pluma_1", 4.0, 5.0, 27, 30.5, 9.0, 10.0)
    pair("plumas", "pluma_2", 5.0, 10.5, 30.0, 31.2, 9.0, 10.0)
    pair("plumas", "pluma_3", 10.5, 16.0, 29.0, 30.2, 9.0, 10.0)
    pair("plumas", "pluma_4", 16.0, 20.0, 27.0, 28.6, 9.0, 10.0)
    for i, (z, x0, x1, tall) in enumerate(((19.0, -23, -5, 15), (19.6, 5, 23, 15), (20.6, -8, 8, 7), (0.4, -23, 23, 22))):
        box("llamas", "llama_%d" % i, x0, x1, -16, -16 + tall, z, z, faces=("north", "south"), k=i, tall=tall)
    for i, x in enumerate((-22.0, 22.0)):
        box("llamas", "llama_lado_%d" % i, x, x, -16, 2, 1.0, 19.0, faces=("west", "east"), k=4 + i, tall=18)

    TONES = {"cuello_rojo": (0x3E0D14, 0x7E1B24, 0xA93038), "cabeza": (0x1E1230, 0x3A2452, 0x553A74), "gris": (0x4C5668, 0x76839A, 0x9BA8BC),
             "solapa": (0x8E8778, 0xC2BAA6, 0xE2DCC9), "dientes": (0xB9B7AC, 0xE9E7DC, 0xFFFFFF), "cejas": (0xBFC0C8, 0xECECF0, 0xFFFFFF),
             "lengua": (0x4A1040, 0x85267A, 0xB2479C), "panos": (0x7F7159, 0xB6A588, 0xD6C8AC), "gorro": (0x08080C, 0x15151C, 0x2A2A36), "plumas": (0xB4B6C2, 0xEDEEF4, 0xFFFFFF)}

    def stroke(x, y, x0, x1, y0, y1):
        return (x >= x0) & (x <= x1) & (y >= y0) & (y <= y1)

    def colour(p, n, b):
        kind = b["kind"]
        x, y, z = p[:, 0] - X, p[:, 1], p[:, 2]
        if kind == "llamas":
            across = z if n[0] else x
            up = (y + 16) / b["tall"]
            tongue = 0.62 + 0.24 * np.sin(across * 0.9 + b["k"] * 1.7 + flicker * 2.6) + 0.14 * np.sin(across * 2.3 - flicker * 1.9 + b["k"])
            heat = np.clip((tongue - up) / 0.55, 0, 1)
            rgb = hornear.ramp([(0, 0x6A1590), (0.35, 0xC02AC8), (0.7, 0xF465E0), (1, 0xFFD2F8)], heat)
            return np.concatenate([rgb, np.where(heat > 0.02, 130 + 95 * heat, 0)[:, None]], 1)
        if kind == "boca":                                   # el fondo, casi negro
            deep = np.clip((y + 16) / 22, 0, 1)
            return hornear.opaque(hornear.ramp([(0, 0x1A0820), (0.5, 0x0C0410), (1, 0x050208)], deep))
        if kind == "ojos":
            centre = 5.1 * np.sign(b["from"][0] + b["to"][0] - 2 * X)
            r = np.hypot(x - centre, (y - 14.2) * 1.15)
            rgb = np.where((np.mod(r, 1.0) < 0.36)[:, None], np.array([0x4A, 0x36, 0x72]), np.array([0xB9, 0xA2, 0xE6]))
            rgb = np.where((r < 0.5)[:, None], np.array([0x12, 0x0C, 0x1E]), rgb)
            hidden = (np.abs(y - 14.2) > 1.75) | (n[2] <= 0.5)   # los parpados
            return hornear.opaque(np.where(hidden[:, None], np.array([0x14, 0x0C, 0x20]), rgb))
        low, mid, high = TONES[kind]
        lit = 0.46 + 0.22 * n[1] + 0.10 * n[2] - 0.06 * abs(n[0]) + 0.09 * noise(p, 1.0)
        if kind == "cabeza":
            lit = lit + 0.010 * (y - 2)
            if n[2] > 0.5:                                   # surcos bajo los ojos y en la frente
                lit = lit - 0.22 * ((np.abs(y - 11.6 + 0.12 * np.abs(x)) < 0.4) & (np.abs(x) > 3)) - 0.16 * (np.abs(np.mod(y, 2.4) - 0.4) < 0.35) * (y > 17.5)
        if kind == "gris" and b["g"] == "nariz":             # arrugas
            lit = lit - 0.24 * (np.abs(np.mod(y + 0.35 * np.abs(x), 1.6) - 0.4) < 0.32)
        if kind == "cuello_rojo":
            r = np.hypot(x, y + 3)
            lit = lit - 0.25 * (np.abs(np.mod(np.arctan2(y + 3, x) * 9, 1.0) - 0.5) < 0.09) + 0.35 * (r > 20.3) * (n[2] > 0.5)
        if kind in ("solapa", "panos"):
            lit = lit - 0.20 * (np.abs(np.mod(x, 3.0) - 0.4) < 0.35)
        if kind == "lengua":                                 # humeda: surco en medio y un brillo a lo largo
            lit = lit - 0.22 * ((np.abs(x) < 0.4) & (n[1] > 0.5)) + 0.22 * (np.abs(np.abs(x) - 1.6) < 0.3) * (n[1] > 0.5) - 0.12 * (np.mod(z, 3.0) < 0.5)
        if kind == "cejas":
            lit = lit - 0.18 * (np.mod(np.floor(x) + np.floor(y), 3) == 0)
        rgb = hornear.ramp([(0, low), (0.5, mid), (1, high)], np.round(np.clip(lit, 0, 1) * 10) / 10)
        if kind == "gorro" and b["name"] == "gorro" and n[2] > 0.5:    # el signo del rey
            sign = stroke(x, y, -2.6, 2.6, 25.2, 26.0) | stroke(x, y, -2.1, 2.1, 23.5, 24.3) | stroke(x, y, -3.0, 3.0, 21.5, 22.3) \
                | stroke(x, y, -0.45, 0.45, 21.5, 26.0)
            rgb = np.where(sign[:, None], np.array([0xF2, 0xC6, 0x2E]), rgb)
        return hornear.opaque(rgb)

    return hornear.bake(boxes, colour, 512, 2)


if __name__ == "__main__":
    what, photo = sys.argv[1], sys.argv[2]
    if what == "receptor":
        assemble("black_receiver", *receiver(), 1.5)                 # unos dos bloques de largo (DJT-521)
        montar.shots(photo, around(1, ((30, 14, 20), (40, 0, 0), (4, 5, 34))), crop=.45)
    elif what == "alma":
        for f in (2, 1, 0):
            assemble("human_soul" + ("_%d" % f if f else ""), *soul(f), 1.0)
        montar.shots(photo, around(1, ((44, 0, 6), (30, 18, 34), (0, 3, 48))), crop=.45)
    elif what == "rey":                                      # 0 y 1 con la boca cerrada, 2 y 3 abierta, 4 a 7 con la lengua fuera; cambian las llamas
        for f in [int(sys.argv[3])] if len(sys.argv) > 3 else range(8):
            assemble("king_of_hell" + ("_%d" % f if f else ""), *king(f > 1, f % 2, TONGUES.get(f)), KING_SCALE)
            if f % 2 == 0 or f == 5:
                montar.shots(photo.replace(".png", "_%d.png" % f), around(1, ((0, 2, 105), (62, 12, 70), (-80, 20, 30))), crop=.45)
