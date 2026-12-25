"""Frozen Waste (DJT-409): el grupo de picos que brota en cada casilla, inclinado hacia +Z, que es hacia donde se lanza.

    py -3 tools/modelos/frozen_waste_modelo.py montar <paso>    crea o pinta en la pestana de Blockbench (pasos: ver GROUPS y "textura")
    py -3 tools/modelos/frozen_waste_modelo.py derivar          saca los demas fotogramas del modelo ya exportado

Lo que se edita es la pestana frozen_waste, el grupo entero. De ella salen los otros ocho, asi que un retoque a mano llega a todos:
    0 a 2  el grupo, de entero a recien salido (el juego los pasa al reves)
    3 a 5  la variante: en espejo y con otras alturas
    6 a 8  los trozos al romperse
Medidas en bloques, suelo en y = 0. Misma escala, facetas y pintura que Ice Spear.
"""
import json
import math
import os
import sys

import numpy as np

import fotogramas
import hornear
from ice_spear_modelo import DENSITY, DISPLAY, GROUND, LEAN, TAPER, UNIT, ice

NAME = "frozen_waste"
SIZE = 128
RISE = [1.0, .68, .34]
BREAK = 3
MODELS = os.path.join(hornear.ROOT, "common/src/main/resources/assets/dojutsu/models/item/jutsu_3d")
# grupo: picos con x, z, largo, ancho y giro
GROUPS = {
    "principal": [(0, -.14, 2.06, .5, ("x", LEAN))],
    "laterales": [(-.42, -.2, 1.42, .42, ("x", LEAN)), (.45, -.02, 1.62, .4, ("x", LEAN))],
    "bordes": [(-.7, .06, .86, .28, ("z", LEAN)), (.7, -.24, .74, .28, ("z", -LEAN))],
    "frente": [(.17, .3, .92, .3, ("x", 45)), (-.24, .3, .74, .25, ("x", LEAN)), (.3, -.42, .8, .27, ("x", LEAN)), (-.16, -.46, .62, .24, ("x", LEAN))],
    "esquirlas": [(-.52, .42, .36, .15, ("x", 45)), (.6, .34, .42, .16, ("x", LEAN)), (-.86, -.24, .34, .14, ("z", LEAN)),
                  (.92, .1, .3, .13, ("z", -LEAN)), (-.5, -.52, .4, .15, ("x", LEAN)), (0, .5, .32, .15, ("x", 45))],
}
# la variante: cuanto mide cada grupo frente al original
OTHER = {"principal": .84, "laterales": 1.17, "bordes": 1.25, "frente": .8, "esquirlas": 1.1}


def prong(name, x, z, length, width, rot, seed):
    """Un pico: tramos cada vez mas finos, cada uno de dos prismas cruzados, que le dan las aristas."""
    out, taper = [], TAPER if length > .5 else [(0, 1), (.45, .66), (.78, .34)]
    to = lambda px, py, pz: [round(8 + px * UNIT, 3), round(GROUND + py * UNIT, 3), round(8 + pz * UNIT, 3)]
    for i, (start, k) in enumerate(taper):
        end = taper[i + 1][0] + .035 if i + 1 < len(taper) else 1.0
        a = (start + (.03 * math.sin(seed * 2.1 + i * 1.7) if i else 0)) * length if i else -.1
        w = width * k / 2
        shapes = [(w, w)] if length <= .5 or k < .4 else [(w, w * .66), (w * .66, w)]
        for n, (dx, dz) in enumerate(shapes):
            b = (end - .05 * n * (i + 1 < len(taper))) * length
            out.append({"name": "%s_%d%s" % (name, i, "ab"[n]), "from": to(x - dx, a, z - dz), "to": to(x + dx, b, z + dz),
                        "rot": (rot[0], rot[1], to(x, 0, z)), "tall": max(length, .8), "g": name.rstrip("0123456789")})
    return out


def group(name):
    first = sum(len(GROUPS[g]) for g in list(GROUPS)[:list(GROUPS).index(name)])
    return [box for i, p in enumerate(GROUPS[name]) for box in prong("%s%d" % (name, i), *p, first + i)]


def mount(step):
    import montar
    montar.start(NAME)
    if step in GROUPS:
        return montar.add(NAME, step, group(step))
    if step == "textura":
        painted, image = hornear.bake([b for g in GROUPS for b in group(g)], ice, SIZE, DENSITY)
        image.save(hornear.TEXTURES % NAME)
        count = montar.paint(NAME, {e["name"]: e["faces"] for e in painted})
        for slot, d in DISPLAY.items():
            montar.bb.call("set_display_transform", dict(slot=slot, **d))
        return count
    raise SystemExit("paso desconocido: " + step)


def owner(e):
    return e["name"].split("_")[0].rstrip("0123456789")


def grown(e, part):
    """Mas bajo o mas alto, sin despegarse del suelo: todos giran sobre su pie."""
    lift = lambda p: [p[0], round(GROUND + (p[1] - GROUND) * part, 3), p[2]]
    return dict(e, **{"from": lift(e["from"]), "to": lift(e["to"])})


def mirrored(e):
    a, b, rot = e["from"], e["to"], e["rot"]
    faces = {{"east": "west", "west": "east"}.get(k, k): {"uv": [f["uv"][2], f["uv"][1], f["uv"][0], f["uv"][3]]} for k, f in e["faces"].items()}
    return dict(e, faces=faces, rot=rot and (rot[0], rot[1] if rot[0] == "x" else -rot[1], [16 - rot[2][0], *rot[2][1:]]),
                **{"from": [round(16 - b[0], 3), *a[1:]], "to": [round(16 - a[0], 3), *b[1:]]})


def middle(e):
    c = (np.array(e["from"]) + np.array(e["to"])) / 2
    return hornear.turn(c - np.array(e["rot"][2]), e["rot"][0], e["rot"][1]) + np.array(e["rot"][2]) if e["rot"] else c


def shatter(els, step):
    """Los trozos saltan hacia fuera del bloque que acaba de salir, y caen."""
    rnd, out, t = np.random.default_rng(409), [], (step + 1) / BREAK
    for i, e in enumerate(els):
        far, turned, fall, spin = rnd.uniform(.2, .8), rnd.uniform(-.6, .6), rnd.uniform(-.1, .5), "xyz"[rnd.integers(3)]
        if i % 2 or owner(e) == "esquirlas":
            continue
        x, y, z = (middle(e) - np.array([8, GROUND, 8])) / UNIT
        away = math.atan2(z, x) + turned
        reach = min(2.2, max(math.hypot(x, z), .7) + far * (.3 + 1.0 * t))
        c = [8 + reach * math.cos(away) * UNIT, GROUND + max(.1, y + .5 * fall - .7 * t * t) * UNIT, 8 + reach * math.sin(away) * UNIT]
        k = (1.0, .8, .5)[step]
        half = [min((q - p) / 2, m * UNIT) * k for p, q, m in zip(e["from"], e["to"], (.2, .22, .2))]
        out.append(dict(e, name="trozo_%d" % i, rot=(spin, (22.5, 45.0, -22.5)[(i // 2 + step) % 3], [round(float(v), 3) for v in c]),
                        **{"from": [round(float(p - h), 3) for p, h in zip(c, half)], "to": [round(float(p + h), 3) for p, h in zip(c, half)]}))
    return out


def derive():
    with open(os.path.join(MODELS, NAME + ".json"), encoding="utf-8") as f:
        game = json.load(f)
    els = [dict(name=e["name"], g="", faces={k: {"uv": v["uv"]} for k, v in e["faces"].items()},
                rot=(e["rotation"]["axis"], e["rotation"]["angle"], e["rotation"]["origin"]) if e.get("rotation", {}).get("angle") else None,
                **{"from": e["from"], "to": e["to"]}) for e in game["elements"]]
    other = [mirrored(grown(e, OTHER.get(owner(e), 1.0))) for e in els]
    frames = [[grown(e, r) for e in els] for r in RISE[1:]] + [[grown(e, r) for e in other] for r in RISE]
    frames += [shatter(els, i) for i in range(BREAK)]
    fotogramas.write(NAME, frames, game["display"], MODELS, first=1)
    for i, f in enumerate([els] + frames):
        points = [v for e in f for v in e["from"] + e["to"]]
        assert -16 <= min(points) and max(points) <= 32, (i, min(points), max(points))
        print(fotogramas.file_name(NAME, i), len(f), "cubos")


if __name__ == "__main__":
    if sys.argv[1] == "derivar":
        derive()
    else:
        print(sys.argv[2], mount(sys.argv[2]))
