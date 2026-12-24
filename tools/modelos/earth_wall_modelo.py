"""Earth Wall (DJT-275): UNA columna del muro, de un bloque de ancho, que sube del suelo.

El muro tiene tres tamanos y solo hay diez fotogramas por jutsu, asi que el modelo es una columna y el muro se hace con varias.
Cada fotograma es una altura: una columna corta se para en el sexto (5 bloques) y una alta llega al ultimo (8).
Se mide en bloques, con el suelo en y = 0; la escala en el juego es 2.75.

Se coloca SIN girar (yaw 0) mire donde mire el muro: la columna es cuadrada y la luz pintada es la de cada cara de un bloque. En
las columnas alternas vale yaw 180, para que no se repita el dibujo del borde.
"""
import math
import sys

from earth_instantaneous_body_modelo import AXES, NORMALS, turn

NAME = "earth_wall"
SCALE = 2.75
GROUND = -15.0
UNIT = 16 / SCALE
LIGHTS = [1.0, 0.8, 0.6, 0.34]
DISPLAY = {"ground": {"translation": [0, 23, 0]}}           # 8 - GROUND
HEIGHTS = [0.4, 1.1, 2.0, 3.0, 4.0, 5.0, 5.8, 6.6, 7.4, 8.0]


def cube(name, a, b, rot=None):
    r = [rot[0], rot[1], list(rot[2])] if rot else None
    faces = {}
    for side, normal in NORMALS.items():
        if side == "down":
            continue
        n = turn(normal, r)
        light = n[0] ** 2 * 0.6 + n[2] ** 2 * 0.8 + n[1] ** 2 * (1.0 if n[1] > 0 else 0.34)
        q = min(range(4), key=lambda i: abs(LIGHTS[i] - light))
        w, h = (min(4.0, b[k] - a[k]) for k in AXES[side])
        u, v = min(4 - w, (a[AXES[side][0]] + 0.5) % 1), min(4 - h, -b[1] % 1 if AXES[side][1] == 1 else (a[2] + 0.5) % 1)
        x, y = q % 2 * 8 + 2 * u, q // 2 * 8 + 2 * v
        faces[side] = {"uv": [round(k, 3) for k in (x, y, x + 2 * w, y + 2 * h)]}
    to = lambda p: [round(8 + p[0] * UNIT, 3), round(GROUND + p[1] * UNIT, 3), round(8 + p[2] * UNIT, 3)]
    return {"name": name, "from": to(a), "to": to(b), "faces": faces, "g": "columna", "rot": [r[0], r[1], to(r[2])] if r else None}


def elements(frame):
    top = HEIGHTS[frame]
    done = frame in (5, 9)                                  # alturas en las que una columna se queda: lisas, como los bloques
    s = 0.506 if done else 0.49
    els, y = [], -0.1
    while y < top - 0.01:                                   # tramos de 4 bloques: es lo que cabe en la textura
        nxt = min(top, (0 if y < 0 else y) + 4)
        els.append(cube("columna_%d" % len(els), [-s, y, -s], [s, nxt + (0.006 if done and nxt == top else 0), s]))
        y = nxt
    if not done:                                            # el borde roto de arriba
        for i, (x, z, w, h) in enumerate(((-0.22, -0.18, 0.24, 0.30), (0.24, 0.14, 0.22, 0.20), (-0.14, 0.27, 0.18, 0.13), (0.22, -0.28, 0.17, 0.38))):
            els.append(cube("borde_%d" % i, [x - w, top, z - w * 0.9], [x + w, top + h * (0.7 + 0.3 * (frame % 2)), z + w * 0.9]))
    for i, (x, z) in enumerate(((-0.3, -0.62), (0.28, -0.66), (-0.24, 0.66), (0.34, 0.60),
                                (-0.62, 0.26), (-0.66, -0.3), (0.66, -0.22), (0.6, 0.3))):      # terrones al pie, a los cuatro lados
        w, h = 0.15 + 0.04 * (i * 3 % 4), (0.16 + 0.07 * (i % 3)) * (1 if frame < 9 else 0.6)
        els.append(cube("terron_%d" % i, [x - w, -0.1, z - w], [x + w, h, z + w], ("y", (22.5, 45, -22.5, 45)[i % 4], (x, 0, z))))
    if not done:                                            # trozos que se desprenden
        for i in range(3):
            t, r = 2.1 * i + frame, 0.62 + 0.08 * i
            x, z, d = r * math.sin(t), (0.68 if math.cos(t) > 0 else -0.68), 0.05 + 0.02 * i
            y = max(0.1, top - 0.5 - 0.6 * i)
            els.append(cube("trozo_%d" % i, [x - d, y, z - d], [x + d, y + 1.6 * d, z + d], ("y", 45, (x, y, z))))
    return els


def model(frame):
    """El mismo modelo que exporta Blockbench, para verlo y probarlo sin abrirlo."""
    out = []
    for e in elements(frame):
        d = {"name": e["name"], "from": e["from"], "to": e["to"], "shade": False,
             "faces": {k: {"uv": f["uv"], "texture": "#0"} for k, f in e["faces"].items()}}
        if e["rot"]:
            d["rotation"] = {"angle": e["rot"][1], "axis": e["rot"][0], "origin": e["rot"][2]}
        out.append(d)
    t = "dojutsu:item/jutsu_3d/" + NAME
    return {"textures": {"0": t, "particle": t}, "elements": out, "display": DISPLAY}


if __name__ == "__main__":
    import montar

    for frame in range(len(HEIGHTS)):
        name = NAME + ("_%d" % frame if frame else "")
        if not montar.bb.js("ModelProject.all.some(p => p.name == '%s')" % name):
            montar.bb.call("create_project", {"name": name, "format": "java_block"})
            montar.bb.js("(()=>{ new Texture({name:'%s.png'}).fromPath('%scommon/src/main/resources/assets/dojutsu/textures/item/"
                         "jutsu_3d/%s.png').add(false); return 1 })()" % (NAME, montar.R, NAME))
        print(name, montar.build(name, elements(frame), ["columna"], display=DISPLAY, texture=NAME), "cubos")
        montar.export(name)
        montar.shots(sys.argv[1].replace(".png", "_%d.png" % frame),
                     [(p, [8, 8, 8]) for p in ((60, 40, -52), (80, 16, 8), (8, 90, 8.1))], crop=.5)
