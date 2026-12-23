"""Earth Prison (DJT-274): el suelo se agrieta, suben losas alrededor de la victima y se cierran por arriba.

Se mide en BLOQUES desde el centro de la caja (x y z de -1.5 a 1.5, y de 0 a 4) y se pasa a unidades de modelo con la
escala 1.5 del juego (`vfxModelScale`), porque a escala 1 un modelo no pasa de 3 bloques. El suelo queda en y = -12 y
`display.ground` lo sube 20. El ultimo fotograma es la misma caja de 3 x 4 x 3 que ponen los bloques de granito.
"""
import math
import sys

from earth_instantaneous_body_modelo import AXES, NORMALS, turn

NAME = "earth_prison"
SCALE = 1.5
GROUND = -12.0
UNIT = 16 / SCALE                                           # un bloque, en unidades de modelo
DISPLAY = {"ground": {"translation": [0, 20, 0]}}           # 8 - GROUND
LIGHTS = [1.0, 0.8, 0.6, 0.34]
# por fotograma: alto de las losas de los lados, su inclinacion hacia fuera, alto de las esquinas, tapa, cuanto rompe el suelo
FRAMES = [(0.0, 0, 0.0, None, 0.35), (0.45, 22.5, 0.2, None, 0.75), (1.2, 22.5, 0.7, None, 1.0), (2.0, 22.5, 1.5, None, 1.0), (2.7, 0, 2.3, None, 1.0),
          (3.0, 0, 2.8, ("alta", 0), 0.9), (3.0, 0, 3.0, ("alta", 22.5), 0.75), (3.0, 0, 3.0, ("plana", 45), 0.6), (3.0, 0, 3.0, ("plana", 22.5), 0.5), (3.0, 0, 3.0, ("plana", 0), 0.4)]
UNEVEN = [0.0, 0.35, -0.3, 0.2, -0.15, 0.3, -0.35, 0.1]     # cuanto se adelanta o retrasa cada losa


def cube(name, a, b, rot=None, dark=False):
    """`a` y `b` en bloques; `rot` = (eje, grados, origen en bloques)."""
    lo = [8 + a[0] * UNIT, GROUND + a[1] * UNIT, 8 + a[2] * UNIT]
    hi = [8 + b[0] * UNIT, GROUND + b[1] * UNIT, 8 + b[2] * UNIT]
    r = [rot[0], rot[1], [8 + rot[2][0] * UNIT, GROUND + rot[2][1] * UNIT, 8 + rot[2][2] * UNIT]] if rot and rot[1] else None
    faces = {}
    for side, normal in NORMALS.items():
        if side == "down" and b[1] < 2.5:
            continue                                        # contra el suelo
        n = turn(normal, r)
        light = n[0] ** 2 * 0.6 + n[2] ** 2 * 0.8 + n[1] ** 2 * (1.0 if n[1] > 0 else 0.34)
        q = 3 if dark else min(range(4), key=lambda i: abs(LIGHTS[i] - light))
        w, h = (min(4.0, b[k] - a[k]) for k in AXES[side])
        u = min(4 - w, (a[AXES[side][0]] + 1.5) % 4)
        v = min(4 - h, (4 - b[1]) % 4 if AXES[side][1] == 1 else (a[2] + 1.5) % 4)
        x, y = q % 2 * 8 + 2 * u, q // 2 * 8 + 2 * v         # 2 de UV por bloque
        faces[side] = {"uv": [round(k, 3) for k in (x, y, x + 2 * w, y + 2 * h)]}
    return {"name": name, "from": [round(k, 3) for k in lo], "to": [round(k, 3) for k in hi], "faces": faces, "g": "prision", "rot": r}


def elements(frame):
    side, lean, corner, lid, broken = FRAMES[frame]
    last, els = frame == len(FRAMES) - 1, []
    out = 0.006 if last else 0.0                            # tapa los bloques que salen debajo, sin parpadeo
    for i in range(8):
        t = math.pi * i / 4
        cx, cz = round(math.sin(t)), round(math.cos(t))
        is_side = i % 2 == 0
        full = side if is_side else corner
        top = full if full >= 3 else max(0.0, full + UNEVEN[i] * min(1.0, full))
        if top < 0.1:
            continue
        gap = 0.0 if last else 0.04                    # rendijas entre las losas mientras suben
        a, b = [cx - 0.5 + gap, -0.3, cz - 0.5 + gap], [cx + 0.5 - gap, top, cz + 0.5 - gap]
        for k, c in ((0, cx), (2, cz)):
            a[k] -= out if c < 0 else 0
            b[k] += out if c > 0 else 0
        rot = None
        if is_side and lean:
            rot = ("z", -lean * cx, (cx * 1.0, 0, 0)) if cx else ("x", lean * cz, (0, 0, cz * 1.0))
        els.append(cube("losa_%d" % i, a, b, rot))
        if full < 3 and top > 0.6:                          # el canto roto de arriba
            els.append(cube("canto_%d" % i, [cx - 0.3, top, cz - 0.25], [cx + 0.2, top + 0.16, cz + 0.3], rot))
    if lid:
        kind, angle = lid
        for s in (-1, 1):
            if kind == "alta":
                z = sorted((s * 1.5, s * 0.75))
                box = [-1.42, 2.62, z[0]], [1.42, 4.1 if angle else 3.7, z[1]]
                rot = ("x", -s * angle, (0, 2.9, s * 1.5))
            else:
                inward = {45: 0.4, 22.5: 0.08, 0: 0.0}[angle]    # al caer no asoma tanto por fuera
                z = sorted((s * (1.5 + out - inward), -s * inward))
                box = [-1.5 - out, 3.0, z[0]], [1.5 + out, 4.0 + out, z[1]]
                rot = ("x", s * angle, (0, 3.0, s * (1.5 - inward)))
            els.append(cube("tapa_%d" % (s > 0), *box, rot))
    for i in range(8):                                      # grietas que salen de la victima
        if frame > 7:
            break
        t, r0, r1 = math.pi * i / 4, 0.35 if frame < 2 else 1.3, (1.3 + 0.35 * (i * 3 % 4) / 3 + 0.35) * min(1, 0.55 + 0.45 * broken)
        turn_ = {0: 0, 1: 45, 2: 0, 3: -45, 4: 0, 5: 45, 6: 0, 7: -45}[i]
        w = 0.05 + 0.03 * (i % 3)
        along_z = i % 4 != 2
        s = 1 if math.cos(t) > 0.01 or (abs(math.cos(t)) < 0.01 and math.sin(t) > 0) else -1
        lo, hi = sorted((s * r0, s * r1))
        a, b = ([-w, 0, lo], [w, 0.03, hi]) if along_z else ([lo, 0, -w], [hi, 0.03, w])
        els.append(cube("grieta_%d" % i, a, b, ("y", turn_, (0, 0, 0)), dark=True))
    for i in range(12):                                     # terrones levantados al pie de las losas
        t, h = 2 * math.pi * (i + 0.3) / 12, (0.14 + 0.09 * (i * 5 % 4)) * broken
        r, w = 1.62 + 0.12 * (i % 3), 0.17 + 0.05 * (i * 7 % 3)
        r = max(r, 1.72 / max(abs(math.sin(t)), abs(math.cos(t)))) if frame > 3 else r
        r = min(r, 2.05)
        cx, cz = r * math.sin(t), r * math.cos(t)
        els.append(cube("terron_%d" % i, [cx - w, -0.1, cz - w], [cx + w, h, cz + w], ("y", (22.5, 45, -22.5)[i % 3], (cx, 0, cz))))
    if frame in (1, 2, 3, 4, 7, 8, 9):                      # trozos que saltan: al romper el suelo y al cerrarse la tapa
        closing = frame > 6
        for i in range(7):
            step, t = (frame - 6) / 4 if closing else frame / 5, 2 * math.pi * (i + 0.6 * closing) / 7
            r, s = 1.75 + 0.2 * step, 0.06 + 0.03 * (i % 3)
            y = 3.6 - 3.0 * step * (0.7 + 0.1 * (i % 4)) if closing else 0.15 + (0.8 + 0.35 * (i % 3)) * math.sin(math.pi * step)
            cx, cz = r * math.sin(t), r * math.cos(t)
            if max(abs(cx), abs(cz)) < 1.6:
                k = 1.65 / max(abs(cx), abs(cz))
                cx, cz = cx * k, cz * k
            els.append(cube("trozo_%d" % i, [cx - s, y, cz - s], [cx + s, y + 1.6 * s, cz + s], ("y", 45, (cx, y, cz))))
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
        print(name, montar.build(name, elements(frame), ["prision"], display=DISPLAY, texture=NAME), "cubos")
        montar.export(name)
        montar.shots(sys.argv[1].replace(".png", "_%d.png" % frame),
                     [(p, [8, 8, 8]) for p in ((70, 50, -60), (100, 20, 8), (8, 110, 8.1))], crop=.5)
