"""Los modelos de Madera de combate (DJT-431 a 434).

    py -3 tools/modelos/madera_modelo.py ver <modelo>              lo pinta y escribe sus fotogramas, sin Blockbench
    py -3 tools/modelos/madera_modelo.py montar <modelo> <grupo>   crea ese grupo en su pestana (ver GROUPS)
    py -3 tools/modelos/madera_modelo.py montar <modelo> textura   pinta el modelo entero en su pestana
    py -3 tools/modelos/madera_modelo.py rehacer <modelo> <grupo>  quita ese grupo y lo vuelve a crear. Solo si el usuario no lo ha tocado
    py -3 tools/modelos/madera_modelo.py exportar <modelo>         lo que haya en la pestana manda sobre lo escrito por script

    wood_dome         pilares que suben por los lados y se cierran arriba, de 9 x 6 x 9. Luego, trozos.py wood_dome
    great_spear_tree  seis raices que se trenzan en una lanza de 7 de alto. 4 fotogramas: sube. Luego, trozos.py great_spear_tree
    tree_bind_flourishing_burial   raices que suben por el cuerpo y lo atan. 5 fotogramas de subida y uno seco. Pies en Y -8
    tree_bind_beast   lo mismo para un cuerpo mas largo que alto: no llega a la cabeza
    great_forest      el haz de ramas que sale de la mano hacia +Z. 4 fotogramas: corto, medio, entero y casi recogido

Todo se describe en bloques y se convierte a unidades al final. Los giros solo pueden ser de 22.5 en 22.5 grados y en un eje: cada
tramo se pone en el que mas se parece a su direccion, y los tramos se solapan un poco. La luz va pintada. Se trabaja en la pestana de
este modelo y se vuelve en el acto a la que hubiera delante.
"""
import itertools
import json
import math
import os
import random
import sys

import numpy as np

import fotogramas
import hornear

MODELS = {                                                   # pestana, fotograma que se ve en ella, textura, unidades por bloque, donde cae el suelo o la mano, escala
    "wood_dome": ("cupula_madera", 0, 512, 16 / 3.5, (8, -15.8, 8), None),
    "great_spear_tree": ("lanza_madera", 3, 512, 16 / 2.4, (8, -15, 8), {"translation": [0, 23, 0]}),
    "tree_bind_flourishing_burial": ("atadura_madera", 4, 512, 16, (8, -8, 8), {"scale": [1, 1, 1], "translation": [0, 0, 0]}),
    "tree_bind_beast": ("atadura_madera_animal", 4, 512, 16, (8, -8, 8), {"scale": [1, 1, 1], "translation": [0, 0, 0]}),
    "great_forest": ("bosque_madera", 2, 256, 48 / 4.3, (8, 8, -16 + .3 * 48 / 4.3), {"scale": [1.4333] * 3, "translation": [0, 0, 29.6]})}
JUTSU = "common/src/main/resources/assets/dojutsu/models/item/jutsu_3d/"
BARK = [np.array(c, float) for c in ((123, 90, 58), (107, 77, 49), (138, 103, 68))]
DARK, TIP = np.array((70, 49, 31), float), np.array((217, 186, 134), float)
# la cupula y el brazo, en la obra, son madera cortada mas clara y rojiza: a medio camino de A06F43 y de 9E6B58 (DJT-435)
WARM = {"wood_dome": np.array([1.37, 1.33, 1.28]), "great_forest": np.array([1.36, 1.30, 1.53])}
LEAF = [np.array(c, float) for c in ((78, 138, 60), (106, 168, 79), (63, 116, 50))]
AXES = "xyz"
ANGLES = (0, 22.5, -22.5, 45, -45)


def stick(name, p, q, w0, w1=None, tone=0, over=1.14, tip=0, flat=1.0):
    """Un tramo de raiz de p a q. tip: 0 corteza, 1 la punta clara. flat: lo aplastado que va en su segundo ancho."""
    p, q = np.array(p, float), np.array(q, float)
    d = q - p
    length = float(np.linalg.norm(d))
    d /= length
    best = None
    for long, spin in itertools.permutations(range(3), 2):
        for angle in ANGLES if best is None or long != best[1] else ANGLES:
            unit = np.zeros(3)
            unit[long] = 1
            near = abs(float(hornear.turn(unit, AXES[spin], angle) @ d))
            if best is None or near > best[0] + 1e-6:
                best = (near, long, spin, angle)
    _, long, spin, angle = best
    w = (w0 + (w0 if w1 is None else w1)) / 2
    half = np.full(3, w / 2)
    half[[k for k in range(3) if k != long][-1]] *= flat
    half[long] = length * over / 2
    return dict(name=name, g=name.split("_")[0], centre=(p + q) / 2, half=half, rot=(AXES[spin], angle) if angle else None, long=long, tone=tone,
                tip=tip, kind="bark")


def root(name, points, w0, w1, tone=0, tip=True, flat=1.0):
    """Una raiz entera, de mas gruesa a mas fina; el ultimo tramo, claro y en punta."""
    n, out = len(points) - 1, []
    for i in range(n):
        a, b = (w0 + (w1 - w0) * (i + k) / n for k in (0, 1))
        p, q = np.array(points[i], float), np.array(points[i + 1], float)
        if tip and i == n - 1:                               # la punta, en tres escalones
            for k, (s, e, wide) in enumerate(((0, .45, .82), (.45, .78, .55), (.78, 1, .28))):
                out.append(stick("%s_%d%s" % (name, i, "abc"[k]), p + (q - p) * s, p + (q - p) * e, a * wide, None, tone, 1.05, (s + e) / 2))
        else:
            out.append(stick("%s_%d" % (name, i), p, q, a, b, tone + i % 3, flat=flat))
    return out


def leaf(name, at, turn, size=.13, deep=1.3):
    return dict(name=name, g=name.split("_")[0], centre=np.array(at, float), half=np.array([size, .02, size * deep]) * .8,
                rot=(("x", 22.5), ("z", 22.5), ("x", -22.5), ("z", -22.5))[turn % 4], long=2, tone=turn, tip=0, kind="leaf")


# --- La cupula: 44 pilares, 11 por lado, rectos a su lado y metidos hacia el centro al subir ---
RADIUS, HEIGHT = 4.24, 5.5


def dome(frame):
    out, rnd = [], random.Random(431)
    for side in range(4):
        out_x, out_z = ((1, 0), (0, 1), (-1, 0), (0, -1))[side]
        for i in range(11):
            c = (i - 5) * .56
            lift = .13 * ((i + side) % 2)                    # en lo alto se montan unos sobre otros
            points = []
            for k in range(60):
                a = k / 59 * math.pi / 2
                r, y = RADIUS * math.cos(a) ** .8, HEIGHT * math.sin(a)
                far = math.sqrt(max(0, r * r - c * c)) if r > abs(c) else 0
                points.append((far, y))
                if far <= abs(c) * .92:
                    break
            line, at = [points[0]], points[0]
            for p in points[1:]:                             # a tramos de casi un bloque
                if math.dist(p, at) >= .93 or p is points[-1]:
                    line.append(p)
                    at = p
            if len(line) > 2 and math.dist(line[-1], line[-2]) < .45:
                line.pop(-2)
            wide, group = .485 - .025 * (i % 2), ("lado%d" % side)
            for k in range(len(line) - 1):
                (f0, y0), (f1, y1) = line[k], line[k + 1]
                s, wob = lift * k / len(line), rnd.uniform(-.03, .03)
                p, q = ((f * out_x + (c + wob) * out_z, y + s, f * out_z + (c + wob) * -out_x) for f, y in ((f0, y0), (f1, y1)))
                piece = stick("%s_%d_%d" % (group, i, k), p, q, wide, None, i * 2 + side, 1.1)
                out.append(piece)
    for i in range(4):                                       # un pilar corto tapa la puerta que dejan dos lados al juntarse (DJT-435)
        x, z = ((1, 1), (-1, 1), (-1, -1), (1, -1))[i]
        for k, (y, tall, far) in enumerate(((0, 1.0, 4.16), (.92, .98, 4.06), (1.8, .95, 3.86), (2.62, .8, 3.56))):
            at = far * math.sqrt(.5)
            out.append(dict(name="esquinas_%d_%d" % (i, k), g="esquinas", centre=np.array([x * at, y + tall / 2, z * at]), half=np.array([.2, tall / 2, .2]),
                            rot=("y", 45), long=1, tone=i + 1, tip=0, kind="bark"))
    for i in range(12):
        t = (i + .5) * math.tau / 12
        ray = lambda r, y: (math.cos(t) * r, y, math.sin(t) * r)
        out += root("raices_%d" % i, [ray(4.2, .55), ray(4.62, .2), ray(5.08, .02)], .34, .16, i, False)
    return out


# --- La lanza ---
def spear(frame):
    tall, out = (.283, .57, .865, 1)[frame], []
    for i in range(6):
        points = []
        for j in range(11):
            t = j / 10
            a, r = i * math.tau / 6 + t * 3.6, 1.18 * (1 - t) ** 1.25 + .13
            points.append((math.cos(a) * r, .05 + t * (6.89 - (0, .5, 1, .4, .5, 1)[i]) * tall, math.sin(a) * r))
        out += root("raiz%d" % i, points, .66, .26, i)
    for i in range(7):
        a = i * .9 + .3
        ray = lambda r, y, more=0: (math.cos(a + more) * r, y, math.sin(a + more) * r)
        out += root("pie_%d" % i, [ray(.9, .32), ray(1.45, .22), ray(1.95, .05, .15)], .36, .17, i, False)
    for i, (y, a) in enumerate(((2.6, .4), (3.4, 2.5), (4.2, 4.4), (4.9, 1.2)) if frame == 3 else ()):
        ray = lambda r, y: (math.cos(a) * r, y, math.sin(a) * r)
        out += root("pua_%d" % i, [ray(.4, y), ray(1, y + .47), ray(1.31, y + 1.27)], .24, .15, i)
    return out


# --- Las raices que atan ---
def bind(frame, tall=1.42, turns=7.2, spread=1.0, deep=.6, blade=1.3):
    grown, out = (.2, .4, .6, .8, 1, 1)[frame], []
    dry = frame == 5
    # empieza con tres raices finas y acaba con cinco gruesas y pegadas al cuerpo, como la de Yamato (DJT-435)
    thick = frame >= 2
    for i in range(5) if thick else (0, 2, 4):
        points, n = [], round(24 * grown)
        for j in range(n + 1):
            t = j / 24
            a, y = i * math.tau / 5 + t * turns, t * tall
            r = (.6 if y > .62 and tall > 1 else .46) * (1.35 - .35 * min(1, t * 4))
            points.append((math.cos(a) * r, y + .07, math.sin(a) * r * (deep if thick else .8)))
        out += root("raiz%d" % i, points, *((.27, .19) if thick else (.19, .13)), i, grown < 1)
        for j in range(4, n, 5) if not dry else ():
            x, y, z = points[j]
            out.append(leaf("hojas_%d%d" % (i, j), (x * 1.12, y + .07, z * 1.12), i + j, deep=blade))
    for i in range(6):
        a = i * math.tau / 6 + .4
        far = (.35 + .65 * min(1, grown * 1.6)) * spread
        ray = lambda r, y, more=0: (math.cos(a + more) * r, y, math.sin(a + more) * r)
        out += root("suelo_%d" % i, [ray(.42, .13), ray(.42 + .5 * far, .11), ray(.42 + .78 * far, .05, .2), ray(.42 + .98 * far, -.01, .3)], .2, .07, i, False)
    return [dict(b, dry=dry) for b in out]


# --- El haz de ramas. Aqui el origen es la mano y Z, hacia delante ---
def forest(frame):
    f, out = (.35, .7, 1, .15)[frame], []
    full = 4.0
    for i in range(5):
        a, reach = i * math.tau / 5 + .3, full * f * (1 - .045 * i)
        s = .16 + .74 * f
        points = []
        for j in range(10):
            t = j / 9
            bend = a + .8 * math.sin(t * 3) * (1 - t)
            r = .07 + (s - .07) * t ** 1.35
            points.append((math.cos(bend) * r, math.sin(bend) * r * .8, -.22 + (reach + .22) * t))
        out += root("rama%d" % i, points, .38, .18, i)
        for n, (j, k) in enumerate(((4, 1), (6, -1), (7, 1)) if f > .5 else ()):
            b, turned = np.array(points[j]), a + k * .9
            away = np.array([math.cos(turned), math.sin(turned), 0])
            out += root("ramitas_%d%d" % (i, n), [b, b + away * .28 * f + [0, 0, .36 * f], np.minimum(b + away * .42 * f + [0, 0, .88 * f], [9, 9, full * f])],
                        .13, .08, i + j)
    return out


BUILD = {"wood_dome": (dome, 1), "great_spear_tree": (spear, 4), "tree_bind_flourishing_burial": (bind, 6),
         "tree_bind_beast": (lambda f: bind(f, .92, 5.4, .55, .8, .7), 6), "great_forest": (forest, 4)}


def hashed(*v):
    """De 0 a 1, siempre lo mismo para lo mismo."""
    n = sum(np.asarray(x, float) * k for x, k in zip(v, (12.9898, 78.233, 37.719, 4.581)))
    return np.abs(np.sin(n) * 43758.5453) % 1


def bark(p, normal, b):
    unit, home = b["unit"], b["home"]
    q = (p - home) / unit - b["centre"]
    n = normal
    if b["turned"]:
        q, n = hornear.turn(q, b["turned"][0], -b["turned"][1]), hornear.turn(n, b["turned"][0], -b["turned"][1])
    lit = .8 + .2 * normal[1] + .07 * normal[0] + .05 * normal[2]
    face = int(np.argmax(np.abs(n)))
    if b["kind"] == "leaf":
        c = np.tile(LEAF[b["tone"] % 3], (len(p), 1))
        c = np.where((np.abs(q[:, 0]) < .025)[:, None], c * 1.25, c)
        out = hornear.opaque(c * (.85 + .2 * abs(normal[1])))
        edge = np.abs(q[:, 0]) / b["half"][0] + np.abs(q[:, 2]) / b["half"][2]
        out[edge > 1.25, 3] = 0                              # en rombo
        return out
    warm = WARM.get(b["model"], 1)
    seed = b["tone"] * 1.7 + float(b["centre"] @ [3.1, 1.7, 2.3])
    base = BARK[b["tone"] % 3] * warm * (.94 + .12 * float(hashed(seed)))
    if face == b["long"]:                                    # el corte: anillos
        others = [k for k in range(3) if k != face]
        r = np.hypot(q[:, others[0]] / b["half"][others[0]], q[:, others[1]] / b["half"][others[1]])
        c = base * np.where(np.floor(r * 3.2) % 2 == 0, 1.12, .84)[:, None]
    else:
        across = q[:, [k for k in range(3) if k not in (face, b["long"])][0]]
        along = q[:, b["long"]]
        lane = np.floor(across * 16 + 40 + .8 * np.sin(along * 5 + seed))
        streak = hashed(lane, seed, face)
        c = base * (.92 + .16 * streak)[:, None]
        crack = (hashed(lane, seed + 3, face) > .74) & (np.sin(along * 5 + hashed(lane, seed) * 6.3) > .1)
        c = np.where(crack[:, None], c * .5 + DARK * warm * .5, c)
        light = (hashed(lane, seed + 9) > .8) & (np.sin(along * 9 + lane) > .35)
        c = np.where(light[:, None], c * 1.1, c)
        side = b["half"][[k for k in range(3) if k not in (face, b["long"])][0]]
        rim = np.abs(across) > side - max(1 / 16, side * .16)                    # el canto, oscuro: separa cada raiz de la de al lado
        c = np.where(rim[:, None], c * .74, c)
    if b["tip"]:
        k = min(1, .45 + b["tip"] * .7)
        c = c * (1 - k) + TIP * k
    if b.get("dry"):                                         # seca: sin color y mas palida
        c = c.mean(1, keepdims=True) * .75 * [1.08, 1, .88] + c * .25 + 12
    return hornear.opaque(c * lit)


def boxes(model):
    make, count = BUILD[model]
    unit, home = MODELS[model][3], np.array(MODELS[model][4], float)
    out = []
    for frame in range(count):
        for b in make(frame):
            c, h = home + b["centre"] * unit, b["half"] * unit
            low, high = np.maximum(c - h, -16), np.minimum(c + h, 32)            # un pelo de mas en las puntas: es el limite de Minecraft
            assert (np.abs(low - c + h) + np.abs(high - c - h)).max() < .5, b["name"]
            out.append(dict(b, model=model, frame=frame, unit=unit, home=home, turned=b["rot"], rot=b["rot"] and (*b["rot"], [round(float(v), 3) for v in c]),
                            **{"from": low, "to": high}))
    return out


def bake(model):
    """Todos los fotogramas en una textura."""
    raw = boxes(model)
    els, image = hornear.bake(raw, bark, MODELS[model][2], 16 / MODELS[model][3])
    frames = [[] for _ in range(BUILD[model][1])]
    for b, e in zip(raw, els):
        frames[b["frame"]].append(e)
    points = [v for els in frames for e in els for v in e["from"] + e["to"]]
    assert -16 <= min(points) and max(points) <= 32, (model, min(points), max(points))
    for els in frames:
        assert len({e["name"] for e in els}) == len(els), model
    return frames, image


def write(model):
    frames, image = bake(model)
    if model == "wood_dome":
        image.save(hornear.ROOT + "common/src/main/resources/assets/dojutsu/textures/block/wood_dome.png")
        fotogramas.write(model, frames, {}, hornear.ROOT + "build", texture=model)
    else:
        image.save(hornear.TEXTURES % model)
        fotogramas.write(model, frames, {"ground": MODELS[model][5]} if MODELS[model][5] else {}, hornear.ROOT + JUTSU)
    return frames


def main():
    model = sys.argv[2]
    if sys.argv[1] == "ver":
        print(model, [len(f) for f in write(model)])
        return
    import montar
    tab, shown = MODELS[model][:2]
    if sys.argv[1] == "exportar":
        path = "build/wood_dome.json" if model == "wood_dome" else JUTSU + fotogramas.file_name(model, shown) + ".json"
        for codec, where in (("java_block", path), ("project", "tools/modelos/%s.bbmodel" % tab)):
            text = montar.quietly(tab, "return Codecs.%s.compile();" % codec)
            with open(hornear.ROOT + where, "w", encoding="utf8", newline="") as f:
                f.write(text if isinstance(text, str) else json.dumps(text))
    elif sys.argv[3] == "textura":
        whole = write(model)[shown]
        print(montar.quietly(tab, montar.PAINT, {e["name"]: e["faces"] for e in whole}, model, "block" if model == "wood_dome" else "item/jutsu_3d"))
        if MODELS[model][5]:
            montar.quietly(tab, montar.GROUND, MODELS[model][5])
    else:
        if sys.argv[1] == "rehacer":
            montar.quietly(tab, montar.DROP, sys.argv[3])
        print(montar.quietly(tab, montar.ADD, sys.argv[3], [e for e in bake(model)[0][shown] if e["g"] == sys.argv[3]]))


if __name__ == "__main__":
    main()
