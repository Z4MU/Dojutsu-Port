"""Earth Dragon Blast (DJT-272): fauces de barro que salen del suelo bajo la victima y se cierran. Diez fotogramas.

La cabeza mira hacia ARRIBA y la victima queda en medio (el centro del modelo, x = z = 8): el craneo a un lado (-Z), con
ojos y cuernos, y la mandibula al otro (+Z). El suelo esta en y = -10 y `display.ground` lo sube 18, asi el modelo se
coloca a ras de suelo y caben 2,6 bloques de alto. Lo que baja del suelo lo tapa el terreno.
"""
import math
import sys

from earth_instantaneous_body_modelo import AXES, NORMALS, turn

NAME = "earth_dragon_blast"
DISPLAY = {"ground": {"translation": [0, 18, 0]}}             # 8 - GROUND
LIGHT = (0.3, 0.8, -0.5)                                    # la cara mira a -Z: que le de la luz
GROUND, FLOOR = -10.0, -16.0
SPECIAL = {"ojo": 8, "diente": 9, "garganta": 10, "boca": 11, "cuerno": 12}
# por fotograma (2 ticks): cuanto asoma (0 a 1), giro del craneo, giro de la mandibula, cuanto se juntan al morder
FRAMES = [(0.12, 0, 0, 0), (0.55, 0, 22.5, 0), (0.92, 22.5, 45, 0), (1.0, 22.5, 22.5, 1), (1.0, 0, 0, 3.4), (1.0, 0, 0, 3), (0.94, 0, 0, 3), (0.7, 0, 0, 3), (0.42, 0, 0, 3),
          (0.14, 0, 0, 3)]
RISE = 40.0


def both(name, x0, x1, *rest):
    """La misma pieza a los dos lados de la cara."""
    return [(name + "_i", (x0, x1)) + rest, (name + "_d", (16 - x1, 16 - x0)) + rest]


# nombre, x, y, z, material, giro propio (se suma al del hueso)
SKULL = [("craneo", (-2, 18), (-16, 9), (-7, 1), "barro", 0), ("frente", (1, 15), (4, 14), (-8.5, 1), "barro", 0),
         ("hocico", (1.5, 14.5), (9, 25), (-5, 1), "barro", 0), ("nariz", (3, 13), (22, 29), (-6.5, 2.5), "barro", 0),
         ("paladar", (2, 14), (-8, 24), (0.6, 1.6), "boca", 0), ("cresta", (6.8, 9.2), (-12, 13), (-11, -7), "cuerno", 0),
         ("cresta_morro", (7, 9), (14, 21), (-6.8, -4), "cuerno", 0), ("pico", (3.8, 12.2), (24.5, 30.5), (-1.5, 4.4), "barro", 0), ("gancho", (5.6, 10.4), (22, 28), (3.5, 6.4), "diente", 0)]
SKULL += both("ceja", -3.2, 5, (8, 11.5), (-10.5, -3), "barro", 0) + both("ojo", -2.8, 3, (4, 8), (-8.8, -3.5), "ojo", 0)
SKULL += both("mejilla", -3.6, 1, (-16, 3.6), (-8.4, 2.4), "barro", 0) + both("orificio", 3.6, 6, (25, 27.4), (-7, -4), "boca", 0)
SKULL += both("cuerno", -4.4, -0.8, (-9, 6), (-13, -9.4), "cuerno", 22.5) + both("cuerno_punta", -5, -2.8, (-14, -5), (-15, -12.6), "cuerno", 22.5)
for i, (y, l) in enumerate(((7, 4.5), (12, 3.5), (17, 4.0), (22, 5.5))):
    SKULL += both("colmillo%d" % i, 1.6 + 0.35 * i, 3.6 + 0.35 * i, (y, y + 2.6), (0.6, 1 + l * 0.55), "diente", 0)
    SKULL += both("punta%d" % i, 2.0 + 0.35 * i, 3.2 + 0.35 * i, (y + 0.9, y + 2.2), (1, 1.4 + l), "diente", 0)
JAW = [("quijada", (-1, 17), (-16, 6), (15, 20.5), "barro", 0), ("menton", (1.5, 14.5), (4, 21), (15, 19.5), "barro", 0), ("barbilla", (3.4, 12.6), (18.5, 23), (12, 19), "barro", 0),
       ("lengua", (2.5, 13.5), (-8, 20), (14.4, 15.4), "boca", 0), ("papada", (5, 11), (0, 9), (19, 22), "barro", 0)]
for i, (y, l) in enumerate(((9.5, 3.5), (14.5, 4.0), (19.5, 5.0))):
    JAW += both("diente%d" % i, 1.6 + 0.5 * i, 3.5 + 0.5 * i, (y, y + 2.4), (15 - l * 0.55, 15.4), "diente", 0)
    JAW += both("filo%d" % i, 2.0 + 0.5 * i, 3.1 + 0.5 * i, (y + 0.8, y + 2.0), (14.6 - l, 15), "diente", 0)


def cube(name, a, b, rot, material):
    faces = {}
    for side, normal in NORMALS.items():
        lit = sum(p * q for p, q in zip(turn(normal, rot), LIGHT))
        tile = SPECIAL.get(material, max(0, min(7, round(3.6 + 3.4 * lit))))
        u, v = tile % 4 * 4, tile // 4 * 4                  # cada dibujo ocupa 4 x 4 de los 16 de UV
        w, h = (min(16, b[k] - a[k]) / 4 for k in AXES[side])
        if material == "ojo":
            w = h = 1                                       # una pupila por cara
        faces[side] = {"uv": [round(k, 3) for k in (u, v, u + w, v + h)]}
    return {"name": name, "from": [round(k, 3) for k in a], "to": [round(k, 3) for k in b], "faces": faces, "g": "fauces", "rot": rot}


def elements(frame):
    up, skull, jaw, bite = FRAMES[frame]
    down = RISE * (1 - up)
    els = []
    for pieces, angle, hinge, shift in ((SKULL, -skull, -1.0, bite), (JAW, jaw, 17.0, -bite)):
        for name, x, y, z, material, own in pieces:
            z = (z[0] + shift, z[1] + shift)
            y0, y1 = max(FLOOR, y[0] - down), y[1] - down
            if y1 <= GROUND - 4 or y1 - y0 < 0.5:
                continue                                    # enterrada entera
            turned = angle - own if pieces is SKULL else angle + own
            origin = [8, max(-16, -12 - down), hinge + shift]
            if own and not angle:
                origin = [8, y1, (z[0] + z[1]) / 2]
            elif own:
                turned = angle                              # al abrirse, el cuerno va con el craneo
            els.append(cube(name, (x[0], y0, z[0]), (x[1], y1, z[1]), ["x", turned, origin] if turned else None, material))
    if up > 0.4:
        els.append(cube("garganta", (2, FLOOR, 1.5), (14, GROUND + 1.5, 14.5), None, "garganta"))
    wide = 0.55 + 0.45 * min(1.0, up * 1.6)
    for i in range(8):                                      # el charco de barro del que sale, a borbotones
        t, w = math.pi * i / 4, (9.0 + i % 3) * wide
        r, h = (15.5 + (i * 5 % 4) * 0.6) * wide, (1.0 + (i * 3 % 4) * 0.7) * (0.6 + 0.6 * wide)
        cx, cz = 8 + r * math.sin(t), 8 + r * math.cos(t)
        els.append(cube("charco_%d" % i, (cx - w / 2, FLOOR, cz - w / 2), (cx + w / 2, GROUND + h, cz + w / 2),
                        ["y", 45 if i % 2 else (22.5 if i % 4 else -22.5), [cx, GROUND, cz]], "barro"))
    if 0 < frame < 5:                                       # salpicaduras
        for i in range(8):
            t, s = 2 * math.pi * (i + 0.4) / 8, 1.4 + 0.6 * (i % 3)
            r = 16.0 + 1.0 * frame
            cx, cz = 8 + r * math.sin(t), 8 + r * math.cos(t)
            y = GROUND + (4 + 3 * (i % 3)) * math.sin(math.pi * frame / 5) + 1
            els.append(cube("gota_%d" % i, (cx - s / 2, y, cz - s / 2), (cx + s / 2, y + s * 1.4, cz + s / 2), ["y", 45, [cx, y, cz]], "barro"))
    for e in els:
        if e["from"][1] == FLOOR:
            e["faces"].pop("down")                          # bajo tierra: no se ve nunca
    return els


def model(frame):
    """El mismo modelo que exporta Blockbench, para verlo y probarlo sin abrirlo."""
    out = []
    for e in elements(frame):
        d = {"name": e["name"], "from": e["from"], "to": e["to"], "shade": False,
             "faces": {k: {"uv": f["uv"], "texture": "#0"} for k, f in e["faces"].items()}}
        if e["rot"]:
            d["rotation"] = {"angle": e["rot"][1], "axis": e["rot"][0], "origin": [round(k, 3) for k in e["rot"][2]]}
        out.append(d)
    t = "dojutsu:item/jutsu_3d/" + NAME
    return {"textures": {"0": t, "particle": t}, "elements": out, "display": DISPLAY}


if __name__ == "__main__":
    import montar

    for frame in range(len(FRAMES)):
        name = NAME + ("_%d" % frame if frame else "")
        if not montar.bb.js("ModelProject.all.some(p => p.name == '%s')" % name):
            montar.bb.call("create_project", {"name": name, "format": "java_block"})
            montar.bb.js("(()=>{ new Texture({name:'%s.png'}).fromPath('%scommon/src/main/resources/assets/dojutsu/textures/item/"
                         "jutsu_3d/%s.png').add(false); return 1 })()" % (NAME, montar.R, NAME))
        print(name, montar.build(name, elements(frame), ["fauces"], display=DISPLAY, texture=NAME), "cubos")
        montar.export(name)
        montar.shots(sys.argv[1].replace(".png", "_%d.png" % frame),
                     [(p, [8, 8, 8]) for p in ((60, 34, -48), (90, 14, 8), (-50, 30, 66))], crop=.5)
