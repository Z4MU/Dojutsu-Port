"""Los cinco fotogramas de Water Instantaneous Body (DJT-282): una columna de agua del tamano de una persona que se
desploma en una corona de gotas y acaba en un charco con ondas.

    py -3 tools/modelos/water_instantaneous_body_montaje.py <carpeta>    los escribe para verlos sin Blockbench
    py -3 tools/modelos/water_instantaneous_body_montaje.py              los monta en Blockbench y los exporta

El suelo es y = 8, el centro del modelo: asi, al formarse y al encogerse, crece desde los pies.
"""
import json
import os
import sys

NAME = "water_instantaneous_body"
SCALE = 1.5
DISPLAY = {"ground": {"scale": [SCALE] * 3}}
G = 8  # suelo


def uv(x, y, w, h):
    return [x / 8, y / 8, (x + w) / 8, (y + h) / 8]


def flip(r):
    return [r[2], r[1], r[0], r[3]]


VEIL, CORE, DROP = uv(64, 0, 28, 44), uv(92, 0, 16, 44), uv(112, 0, 8, 8)
CROWN = uv(0, 64, 48, 24), uv(0, 88, 48, 24)
LOW = uv(48, 64, 40, 16)


class Frame:
    def __init__(self):
        self.els = []

    def add(self, group, name, a, b, faces, rot=None):
        self.els.append({"g": group, "name": name, "from": a, "to": b, "faces": faces, "rot": rot})

    def puddle(self, half, y=0.5):
        self.add("charco", "charco", [8 - half, G + y, 8 - half], [8 + half, G + y, 8 + half],
                 {"up": {"uv": uv(0, 0, 64, 64)}, "down": {"uv": uv(0, 0, 64, 64)}})

    def box(self, half_x, half_z, y0, y1, r=CORE):
        self.add("columna", "nucleo", [8 - half_x, G + y0, 8 - half_z], [8 + half_x, G + y1, 8 + half_z],
                 {s: {"uv": r} for s in ("north", "south", "east", "west")} | {"up": {"uv": uv(20, 20, 24, 24)}})

    def veils(self, half, high):
        """Planos cruzados, dos de ellos a 45 grados."""
        for turn in (0, 45):
            rot = ("y", turn, [8, G, 8]) if turn else None
            self.add("columna", "velo", [8 - half, G, 8], [8 + half, G + high, 8], {"north": {"uv": VEIL}, "south": {"uv": VEIL}}, rot)
            self.add("columna", "velo", [8, G, 8 - half], [8, G + high, 8 + half], {"east": {"uv": VEIL}, "west": {"uv": VEIL}}, rot)

    def crown(self, radius, half, high, lean, strips=CROWN, corners=True):
        """Cuatro abanicos de gotas que se abren hacia fuera, y otros cuatro rectos en las esquinas."""
        for i, s in enumerate((1, -1)):
            a, b = strips[0], strips[-1]
            z, x = 8 + s * radius, 8 + s * radius
            self.add("corona", "abanico", [8 - half, G, z], [8 + half, G + high, z],
                     {"north": {"uv": flip(a)}, "south": {"uv": a}}, ("x", s * lean, [8, G, z]))
            self.add("corona", "abanico", [x, G, 8 - half], [x, G + high, 8 + half],
                     {"east": {"uv": b}, "west": {"uv": flip(b)}}, ("z", -s * lean, [x, G, 8]))
            if corners:
                self.add("corona", "esquina", [8 - half * .8, G, 8 + s * radius * 1.1], [8 + half * .8, G + high * .85, 8 + s * radius * 1.1],
                         {"north": {"uv": flip(b)}, "south": {"uv": b}}, ("y", 45, [8, G, 8]))
                self.add("corona", "esquina", [8 + s * radius * 1.1, G, 8 - half * .8], [8 + s * radius * 1.1, G + high * .85, 8 + half * .8],
                         {"east": {"uv": a}, "west": {"uv": flip(a)}}, ("y", 45, [8, G, 8]))

    def drops(self, *spots):
        for x, y, z, half in spots:
            self.add("gotas", "gota", [8 + x - half, G + y - half, 8 + z - half], [8 + x + half, G + y + half, 8 + z + half],
                     {s: {"uv": DROP} for s in ("north", "south", "east", "west", "up", "down")})


def frames():
    a, b, c, d, e = (Frame() for _ in range(5))
    a.box(3.6, 2.2, 0, 19); a.box(2.2, 3.6, 0, 19); a.box(2.4, 2.4, 19, 21.5)  # columna del alto de una persona
    a.veils(6, 22); a.crown(4, 6, 5, 22.5, (LOW,), corners=False); a.puddle(7)
    b.box(4.6, 3, 0, 11); b.box(3, 4.6, 0, 11)  # se desploma y empieza a abrirse
    b.veils(7.5, 14); b.crown(4.5, 9, 10, 22.5); b.puddle(10)
    b.drops((3, 17, -2, .8), (-4, 15.5, 3, .7), (1, 19, 4, .6))
    c.box(4, 4, 0, 4)  # la corona, en su mejor momento
    c.crown(6, 12, 13, 22.5); c.crown(2.5, 7, 9, 0, (LOW,), corners=False); c.puddle(13)
    c.drops((7, 15, 3, .9), (-8, 14, -4, .9), (3, 17, -8, .8), (-4, 16.5, 8, .7), (0, 13, 1, .8))
    d.crown(9.5, 13, 8, 45, (LOW,)); d.puddle(15)  # cae
    d.drops((12, 7, 5, .8), (-13, 6, -5, .8), (5, 8, -13, .7), (-6, 7, 13, .7))
    e.puddle(15.5)  # queda el charco
    e.drops((9, 1, 4, .6), (-8, 1.2, -6, .6), (3, .8, -10, .5))
    return [x.els for x in (a, b, c, d, e)]


def model(els):
    out = []
    for e in els:
        el = {"name": e["name"], "from": e["from"], "to": e["to"], "shade": False,
              "faces": {k: dict(v, texture="#0") for k, v in e["faces"].items()}}
        if e["rot"]:
            el["rotation"] = {"axis": e["rot"][0], "angle": e["rot"][1], "origin": e["rot"][2]}
        out.append(el)
    t = "dojutsu:item/jutsu_3d/" + NAME
    return {"textures": {"0": t, "particle": t}, "elements": out, "display": DISPLAY}


def file_name(frame):
    return NAME + ("_%d" % frame if frame else "")


if __name__ == "__main__":
    if len(sys.argv) > 1:
        for i, els in enumerate(frames()):
            with open(os.path.join(sys.argv[1], file_name(i) + ".json"), "w", encoding="utf-8") as f:
                json.dump(model(els), f)
    else:
        import montar
        for i, els in enumerate(frames()):
            name = file_name(i)
            if not montar.bb.js("ModelProject.all.some(p => p.name == '%s')" % name):
                montar.bb.call("create_project", {"name": name, "format": "java_block"})
                montar.bb.js("(()=>{ new Texture({name:'%s.png'}).fromPath('%scommon/src/main/resources/assets/dojutsu/textures/"
                             "item/jutsu_3d/%s.png').add(false); return 1 })()" % (NAME, montar.R, NAME))
            groups = list(dict.fromkeys(e["g"] for e in els))
            print(name, montar.build(name, els, groups, DISPLAY, texture=NAME), "cubos")
            montar.export(name)
