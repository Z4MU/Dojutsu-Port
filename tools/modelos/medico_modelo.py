"""Los modelos de Medico y Sustitucion (DJT-424 a 427).

    py -3 tools/modelos/medico_modelo.py ver <foto.png>          los pinta y los dibuja sin Blockbench
    py -3 tools/modelos/medico_modelo.py montar <modelo> <grupo> crea ese grupo en su pestana, a la vista
    py -3 tools/modelos/medico_modelo.py montar <modelo> textura lo pinta y escribe todos los fotogramas
    py -3 tools/modelos/medico_modelo.py exportar <modelo>       el de la pestana manda sobre el suyo escrito por script

    mystical_palm         la luz de la mano: capas que envuelven la palma y la muneca; +Z sale de la palma. 4 fotogramas en bucle
    healing               la luz pegada al cuerpo, con los pies en Y -8. 4 en bucle
    healing_beast         la misma, para un cuerpo mas largo que alto: sin el tramo de la cabeza. 4 en bucle
    rebirth_glow          lo mismo, fino y rosado. 4 en bucle
    healing_flame         la llama azul baja de quien cura a un grupo. 4 en bucle
    regenerative_healing  el vapor: cubos que suben, crecen y se deshacen. 10 en bucle
    creation_rebirth      las marcas de la cara, en una lamina delante; Y 8 es el centro de la cabeza. 10, una vez
    wide_healing          el circulo de escritura. 4: se va dibujando
    substitution          el tronco que salta, cae y se queda. 8, una vez. El suelo esta en Y -8
"""
import math
import os
import sys

import numpy as np

import fotogramas
import hornear

MODELS = {                                                   # pestana, fotograma que se ve en ella, tamano y densidad de la textura
    "mystical_palm": ("palma_mistica", 0, 128, 1.5), "healing": ("luz_curacion", 0, 256, 1),
    "healing_beast": ("luz_curacion_animal", 0, 256, 1),
    "rebirth_glow": ("luz_renacimiento", 0, 256, 1), "healing_flame": ("llama_curacion", 0, 256, 1),
    "regenerative_healing": ("vapor_curacion", 0, 256, 1), "creation_rebirth": ("marcas_renacimiento", 5, 128, 2),
    "wide_healing": ("circulo_curacion", 3, 512, 256 / 48), "substitution": ("tronco_sustitucion", 7, 256, 1.5)}
DISPLAY = {"ground": {"scale": [1, 1, 1], "translation": [0, 0, 0]}}


def rgb(code):
    return np.array([int(code[i:i + 2], 16) for i in (0, 2, 4)], float)


def box(name, a, b, rot=None, faces=None, **more):
    out = dict(name=name, g=name.split("_")[0], rot=rot, **more, **{"from": list(a), "to": list(b)})
    if faces:
        out["faces"] = faces
    return out


def waves(p, turn, f=1.0):
    """Ondas que suben y se repiten a los cuatro fotogramas. turn: 0 a 1."""
    x, y, z = p[:, 0] * f, p[:, 1] * f, p[:, 2] * f
    t = turn * math.tau
    return (np.sin(y * .8 - t + 1.4 * np.sin(x * .55 + z * .4)) + np.sin(y * .45 - t + 2.1 * np.sin(z * .6 - x * .3) + 2)) / 2


def steps(v, n=5):
    return np.round(np.clip(v, 0, 1) * n) / n                # a escalones: se lee como pixel y no como niebla borrosa


# --- La luz ---
SIDES = ("north", "south", "east", "west")


def palm(frame):
    out = []
    for i, (w, a, b, turned) in enumerate(((2.7, -4.5, 2.2, 0), (3.5, -3, 3.4, 45), (4.3, -1.6, 2.6, 0))):
        out.append(box("capa%d" % i, (8 - w, 8 - w, 8 + a), (8 + w, 8 + w, 8 + b), ("z", turned, (8, 8, 8)) if turned else None, kind="palm", layer=i, turn=frame / 4))
    return out


def palm_colour(p, n, b):
    along = (p[:, 2] - b["from"][2]) / (b["to"][2] - b["from"][2])
    q = p[:, [0, 2, 1]]
    w = waves(q, b["turn"], 1.3)
    out = np.empty((len(p), 4))
    deep, soft, white = rgb("4cdcc2"), rgb("81e6cc"), rgb("e2fff6")
    k = steps(.45 + .4 * w)[:, None]
    out[:, :3] = deep * (1 - k) + soft * k
    out[:, :3] = np.where((w > .72)[:, None], white, out[:, :3])
    side = 1 - np.abs(along - .5) * 2 if abs(n[2]) < .5 else np.full(len(p), .3)
    ragged = side + .28 * w                                  # los bordes de cada capa, a lenguas
    out[:, 3] = np.where(ragged < .12, 0, (105, 80, 58)[b["layer"]] * (.55 + .45 * steps(ragged)))
    return out


def aura(frame, top=27):
    """Pegada al cuerpo: piernas, torso y cabeza, cada tramo un poco mas ancho que lo que cubre."""
    out = []
    for name, w, d, a, b in (("piernas", 5.2, 3.6, -8, 5), ("torso", 9.0, 3.8, 3, 17), ("cabeza", 5.2, 5.2, 15, top)):
        out.append(box(name, (8 - w, a, 8 - d), (8 + w, b, 8 + d), None, SIDES, kind="aura", turn=frame / 4))
    return out


def beast(frame):
    """A lo largo del lomo. FlameFit ya la estira a lo ancho y a lo largo."""
    return [box(name, (8 - w, -8, 8 - w), (8 + w, top, 8 + w), None, SIDES, kind="aura", turn=(frame / 4 + shift) % 1)
            for name, w, top, shift in (("lomo", 6.0, 17, 0), ("fuera", 7.4, 10, .5))]


def light(p, n, b, stops, strength, edge=False):
    """Luz que sube: mas llena abajo, deshecha en lenguas arriba. edge: solo se marca el contorno."""
    a, c = np.array(b["from"]), np.array(b["to"])
    w = waves(p, b["turn"], .8)
    up = (p[:, 1] - a[1]) / (c[1] - a[1])
    across = 0 if abs(n[2]) > .5 else 2
    rim = np.abs(p[:, across] - 8) / ((c - a)[across] / 2)
    k = steps(.5 + .45 * w)[:, None]
    out = np.empty((len(p), 4))
    low, high, white = (rgb(s) for s in stops)
    out[:, :3] = low * (1 - k) + high * k
    out[:, :3] = np.where((w > .82)[:, None], white, out[:, :3])
    fade = np.clip((1 - up) * 2.4 + .35 * w, 0, 1) * np.clip(up * 5 + .5, 0, 1)
    shape = .25 + .75 * rim ** 2 if not edge else np.where(rim > .72 + .12 * w, 1, .06)
    out[:, 3] = np.where(fade < .15, 0, strength * steps(fade) * shape)
    return out


def flame(frame):
    out = []
    for i, (w, h, turned) in enumerate(((6.2, 15, 0), (7.6, 11, 45), (9.4, 7, 22.5))):
        out.append(box("llama%d" % i, (8 - w, -8, 8 - w), (8 + w, -8 + h, 8 + w), ("y", turned, (8, 8, 8)) if turned else None, SIDES,
                       kind="flame", layer=i, turn=frame / 4))
    return out


def flame_colour(p, n, b):
    y = (p[:, 1] + 8) / (b["to"][1] + 8)
    angle = np.arctan2(p[:, 2] - 8, p[:, 0] - 8)
    t = b["turn"] * math.tau
    top = .62 + .2 * np.sin(angle * 5 + b["layer"] * 2 + t) + .16 * np.sin(angle * 9 - t + b["layer"])
    left = top - y
    k = steps(np.clip(left * 1.6, 0, 1))[:, None]
    out = np.empty((len(p), 4))
    out[:, :3] = rgb("3f86f0") * (1 - k) + rgb("a9dcff") * k
    out[:, 3] = np.where(left <= 0, 0, (150, 115, 80)[b["layer"]] * np.clip(.45 + left, 0, 1))
    return out


# --- El vapor ---
def steam(frame):
    rnd, out = np.random.default_rng(424), []
    for i in range(24):
        angle, far, low, size, phase = i * 2.4 + rnd.uniform(-.3, .3), rnd.uniform(5.2, 8.2), rnd.uniform(-6, 15), rnd.uniform(2.2, 3.8), i * 7 % 24 / 24
        t = (phase + frame / 10) % 1
        s = size * math.sin(math.pi * min(1, t * 1.15 + .08)) ** .7 / 2 if t < .8 else 0
        if s < .35:
            continue
        x, y, z = 8 + math.cos(angle + t * .5) * (far + t * 1.5), low + t * 10, 8 + math.sin(angle + t * .5) * (far + t * 1.5) * .8
        out.append(box("vapor_%d" % i, (x - s, y - s, z - s), (x + s, y + s, z + s), ("y", (0, 22.5, 45, -22.5)[i % 4], (x, y, z)), kind="steam"))
    return out


def steam_colour(p, n, b):
    out = np.empty((len(p), 4))
    c = (np.array(b["from"]) + np.array(b["to"])) / 2
    k = steps(.62 + .3 * n[1] + .1 * np.sin(p[:, 0] * 2 + p[:, 2] * 1.7) + .05 * (p[:, 1] - c[1]), 4)[:, None]
    out[:, :3] = rgb("c9d8de") * (1 - k) + rgb("ffffff") * k
    out[:, 3] = 175
    return out


# --- Las marcas ---
# En una cuadricula de 16 sobre la cara (8 pixeles de la piel): lo que se dibuja en el lado izquierdo, y en que paso aparece. El otro lado, igual.
MARKS = {1: ["6,3", "5,2", "5,3", "4,2"], 2: ["3,2", "2,3", "3,3", "1,4", "2,4", "1,5"], 3: ["1,6", "0,7", "1,7", "1,8", "1,9", "2,9", "3,10", "2,10"],
         4: ["2,11", "2,12", "3,12", "3,13", "4,13", "5,14", "4,14", "5,12", "4,11"]}
STAGE = (0, 1, 2, 3, 4, 4, 4, 3, 2, 0)                       # cuanto hay dibujado en cada fotograma


def face(frame):
    return [box("marcas", (4, 4, 12.62), (12, 12, 12.63), None, ("south",), kind="face", stage=STAGE[frame]),
            box("rombo", (7, 10, 12.62), (9, 12, 12.8), None, ("south",), kind="face", stage=-1)]


def face_colour(p, n, b):
    col, row = np.floor((p[:, 0] - 4) * 2).astype(int), np.floor((12 - p[:, 1]) * 2).astype(int)
    out = np.zeros((len(p), 4))
    if b["stage"] < 0:
        d = np.abs(p[:, 0] - 8) + np.abs(p[:, 1] - 11)
        out[d < 1.05] = [*rgb("9a3fc4"), 255]
        out[d < .6] = [*rgb("d58af0"), 255]
        return out
    ink = {tuple(map(int, s.split(","))) for step, cells in MARKS.items() if step <= b["stage"] for s in cells}
    on = np.array([(c, r) in ink or (15 - c, r) in ink for c, r in zip(col, row)])
    out[on] = [*rgb("17121c"), 255]
    return out


# --- El circulo ---
def circle(frame):
    return [box("circulo", (-16, 8, -16), (32, 8.02, 32), None, ("up",), kind="circle", part=(frame + 1) / 4)]


def _glyphs():
    """Letras inventadas de 5x7, simetricas a medias, para la banda de escritura."""
    rnd, out = np.random.default_rng(426), []
    for _ in range(12):
        g = np.zeros((7, 5), bool)
        for _ in range(3):
            if rnd.random() < .5:
                r, a = rnd.integers(0, 7), rnd.integers(0, 2)
                g[r, a:rnd.integers(3, 6)] = True
            else:
                c, a = rnd.integers(0, 5), rnd.integers(0, 3)
                g[a:rnd.integers(4, 8), c] = True
        out.append(g)
    return out


GLYPHS = _glyphs()


def circle_colour(p, n, b):
    x, z = p[:, 0] - 8, p[:, 2] - 8
    r, angle = np.hypot(x, z), np.arctan2(z, x) % math.tau
    ink = np.zeros(len(p), bool)
    for at, wide in ((23.4, .55), (19, .4), (8.4, .5)):
        ink |= np.abs(r - at) < wide / 2 + .1
    spoke = np.abs((angle + math.pi / 8) % (math.pi / 4) - math.pi / 8) * r
    ink |= (r > 8.4) & (r < 19) & (spoke < .22)
    count = 44                                               # la banda, mirando hacia fuera
    slot = angle / math.tau * count
    cell, col, row = np.floor(slot).astype(int), np.floor((slot % 1) * 7 - 1).astype(int), np.floor((22.8 - r) / 3.2 * 7).astype(int)
    ok = (col >= 0) & (col < 5) & (row >= 0) & (row < 7)
    ink[ok] |= np.array([GLYPHS[c * 5 % 12][i, j] for c, i, j in zip(cell[ok], row[ok], col[ok])], bool)
    ring = np.floor(slot / count * 8 * 2).astype(int) % 2 == 0
    ink |= (np.abs(r - 13.6) < .25) & ring                   # arcos sueltos entre los radios
    out = np.zeros((len(p), 4))
    out[ink] = [*rgb("121019"), 235]
    out[(angle / math.tau > b["part"])] = 0
    return out


# --- El tronco ---
HALF, THICK = 10, ((5, 2.6), (4, 4), (2.6, 5))
FALL = ((45, 16), (45, 19), (45, 18), (67.5, 13.5), (90, 8), (90, 5), (90, 6.4), (90, 5))   # inclinacion y altura del centro sobre el suelo


def log(frame):
    lean, height = FALL[frame]
    c = (8, -8 + height, 8)
    flat = lean > 45
    rot = ("z", lean - (90 if flat else 0), c) if lean != 90 else None
    out = []

    def part(name, x, y, z, w, h, d, **more):
        # tumbado, el eje del tronco pasa a ser -X: lo de arriba queda a la izquierda, como al girarlo 90 grados
        x, y, w, h = (-y, x, h, w) if flat else (x, y, w, h)
        out.append(box(name, (c[0] + x - w, c[1] + y - h, c[2] + z - d), (c[0] + x + w, c[1] + y + h, c[2] + z + d), rot, kind="log", flat=flat, centre=c, **more))
    for i, (w, d) in enumerate(THICK):
        part("tronco_%d" % i, 0, 0, 0, w, HALF, d)
    part("munon_0", 6, 3.5, .4, 1.6, 1.4, 1.4, stub="x")
    part("munon_1", -1, -4, 5.6, 1.1, 1.1, 1.2, stub="z")
    return out


def log_colour(p, n, b):
    if b["rot"]:
        axis, degrees, centre = b["rot"]
        p, n = hornear.turn(p - np.array(centre), axis, -degrees) + np.array(centre), hornear.turn(n, axis, -degrees)
    q = p - np.array(b["centre"])
    if b["flat"]:
        q, n = np.stack([q[:, 1], -q[:, 0], q[:, 2]], -1), np.array([n[1], -n[0], n[2]])
    x, y, z = q[:, 0], q[:, 1], q[:, 2]
    grain = np.sin(x * 12.9 + y * 7.1 + z * 4.7) * .5 + .5
    stub = b.get("stub")
    end = abs(n[1]) > .5 and not stub or stub == "x" and abs(n[0]) > .5 or stub == "z" and abs(n[2]) > .5
    if end:
        r = np.hypot(x, z) if not stub else np.hypot(y - (3.5 if stub == "x" else -4), (z - .4) if stub == "x" else (x + 1)) * 2.6
        k = steps(.62 + .3 * np.cos(r * 2.6) + .1 * grain)[:, None]
        col = rgb("a27c49") * (1 - k) + rgb("dcbc83") * k
        col = np.where((r > (4.6 if not stub else 3.1))[:, None], rgb("4d3a24"), col)
        return hornear.opaque(np.where((r < .5)[:, None], rgb("8a6536"), col))
    angle = np.arctan2(z, x)
    ridge = np.sin(angle * 11 + 1.3 * np.sin(y * .55 + angle * 2))
    k = np.clip(.45 + .3 * ridge + .18 * (grain - .5) + .15 * n[2] + .1 * n[0], 0, 1)
    k = steps(k, 6)[:, None]
    col = rgb("33261a") * (1 - k) + rgb("85694a") * k
    moss = np.sin(angle * 2 + 1) + np.sin(y * .5 + angle * 3) * .6 > 1.15
    col = np.where((moss & (ridge > -.2))[:, None], col * .5 + rgb("5d7340") * .5, col)
    col = np.where((np.abs(np.abs(y) - 9.4) < .5)[:, None], col * .75, col)
    return hornear.opaque(col)


COLD, WARM = ("4cdcc2", "81e6cc", "dffff6"), ("ff8f86", "ffb59a", "fff0e4")
BUILD = {"mystical_palm": (palm, 4, palm_colour), "healing": (aura, 4, lambda p, n, b: light(p, n, b, COLD, 205)),
         "healing_beast": (beast, 4, lambda p, n, b: light(p, n, b, COLD, 190)),
         "rebirth_glow": (lambda f: aura(f, 24.6), 4, lambda p, n, b: light(p, n, b, WARM, 210, True)), "healing_flame": (flame, 4, flame_colour),
         "regenerative_healing": (steam, 10, steam_colour), "creation_rebirth": (face, 10, face_colour),
         "wide_healing": (circle, 4, circle_colour), "substitution": (log, 8, log_colour)}


def bake(model):
    """Todos los fotogramas en una textura."""
    make, count, colour = BUILD[model]
    boxes = [dict(b, frame=f) for f in range(count) for b in make(f)]
    els, image = hornear.bake(boxes, colour, *MODELS[model][2:])
    frames = [[] for _ in range(count)]
    for b, e in zip(boxes, els):
        if e["rot"]:
            e["rot"] = (e["rot"][0], e["rot"][1], [round(float(v), 3) for v in e["rot"][2]])
        frames[b["frame"]].append(e)
    points = [v for els in frames for e in els for v in e["from"] + e["to"]]
    assert -16 <= min(points) and max(points) <= 32, (model, min(points), max(points))
    return frames, image


def write(model):
    frames, image = bake(model)
    image.save(hornear.TEXTURES % model)
    fotogramas.write(model, frames, DISPLAY, os.path.join(hornear.ROOT, "common/src/main/resources/assets/dojutsu/models/item/jutsu_3d"))
    return frames


def main():
    if sys.argv[1] == "ver":
        for model in MODELS:
            print(model, [len(f) for f in write(model)])
        return
    import montar
    model = sys.argv[2]
    tab, shown = MODELS[model][:2]
    montar.start(tab)
    if sys.argv[1] == "exportar":
        for codec, path in (("java_block", "common/src/main/resources/assets/dojutsu/models/item/jutsu_3d/%s.json" % fotogramas.file_name(model, shown)),
                            ("project", "tools/modelos/%s.bbmodel" % tab)):
            assert "wrote" in montar.bb.call("export_model", {"codec_id": codec, "path": montar.R + path, "overwrite": True, "max_content_length": 0})
        return
    if sys.argv[3] == "textura":
        whole = write(model)[shown]
        print(montar.paint(tab, {e["name"]: e["faces"] for e in whole}, model))
        montar.bb.call("set_display_transform", dict(slot="ground", **DISPLAY["ground"]))
    else:
        print(montar.add(tab, sys.argv[3], [e for e in bake(model)[0][shown] if e["g"] == sys.argv[3]]))


if __name__ == "__main__":
    main()
