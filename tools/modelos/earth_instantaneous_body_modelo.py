"""Earth Instantaneous Body (DJT-271): una corona de terrones que brota del suelo y se hunde. Cuatro fotogramas.

    py -3 tools/modelos/earth_instantaneous_body_modelo.py <foto.png>      (Blockbench abierto y con el turno)

El suelo esta en y = 8 del modelo; lo que queda por debajo lo tapa el terreno, asi que hundirse es bajar. Quien salta cabe
en el hueco del centro (0,6 bloques). La luz va pintada: cada cara lleva el tono que le toca segun hacia donde mira.
"""
import math
import sys

GROUND = 8.0
LIGHT = (0.38, 0.86, 0.34)
NORMALS = {"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0), "down": (0, -1, 0), "up": (0, 1, 0)}
NAME = "earth_instantaneous_body"
AXES = {"north": (0, 1), "south": (0, 1), "west": (2, 1), "east": (2, 1), "down": (0, 2), "up": (0, 2)}
# lado, distancia al centro, desvio lateral, ancho, alto, grueso, dibujo, inclinacion. Desiguales a proposito: si no,
# parece una flor o la corona de un rey.
SIDES = [("n", 11.6, -2.5, 6.0, 7.0, 4.0, 0, 22.5), ("s", 11.4, 1.5, 9.5, 10.5, 4.5, 1, 22.5), ("e", 11.2, -2.0, 10.0, 8.5, 3.5, 1, 45), ("o", 12.4, 2.5, 6.5, 11.5, 5.0, 0, 22.5)]
# lado x, lado z, distancia, ancho, fondo, alto, giro, dibujo
CORNERS = [(1, 1, 9.4, 4.5, 6.0, 4.5, 22.5, 0), (-1, 1, 8.4, 7.0, 5.0, 8.0, -22.5, 1), (1, -1, 8.2, 5.5, 7.5, 6.5, 45, 1), (-1, -1, 9.6, 5.0, 4.0, 5.0, 22.5, 0)]
# por fotograma: cuanto asoma lo grande (0 a 1), cuanto se abre y a que altura van los trozos sueltos
FRAMES = [(0.55, 0.0, 1.0), (1.0, 0.4, 6.0), (0.68, 1.4, 8.0), (0.3, 1.8, 2.0)]


def turn(v, rot):
    if not rot:
        return v
    a = math.radians(rot[1])
    c, s = math.cos(a), math.sin(a)
    x, y, z = v
    return {"x": (x, y * c - z * s, y * s + z * c), "y": (x * c + z * s, y, z * c - x * s), "z": (x * c - y * s, x * s + y * c, z)}[rot[0]]


def cube(name, a, b, rot, pattern, dark=0.0):
    faces = {}
    for side, normal in NORMALS.items():
        lit = sum(p * q for p, q in zip(turn(normal, rot), LIGHT)) - dark
        tile = pattern * 8 + max(0, min(7, round(2.7 + 3.6 * lit)))
        u, v = tile % 4 * 4, tile // 4 * 4                  # cada dibujo ocupa 4 x 4 de los 16 de UV
        w, h = (min(16, b[k] - a[k]) / 4 for k in AXES[side])
        ou, ov = (round(a[0] + a[2]) % 4 / 4 if w <= 3 else 0), 0
        faces[side] = {"uv": [round(k, 3) for k in (u + ou, v + ov, u + ou + w, v + ov + h)]}
    return {"name": name, "from": [round(k, 3) for k in a], "to": [round(k, 3) for k in b], "faces": faces, "g": "corona", "rot": rot}


def elements(frame):
    up, out, fly = FRAMES[frame]
    els = []
    for name, dist, off, w, h, d, pattern, tilt in SIDES:       # cuatro losas que se vencen hacia fuera
        dist, top = dist + out, GROUND + h * up
        flip = -1 if name in "no" else 1
        axis = "x" if name in "ns" else "z"
        angle = tilt * flip * (1 if axis == "x" else -1)
        for part, (pw, pd, lo, hi, shift) in enumerate(((w, d, GROUND - 6, top, 0.0), (w * 0.55, d + 1.5, GROUND - 6, top - h * 0.35 * up, w * 0.2))):
            c = 8 + flip * dist
            lateral = 8 + off + shift
            across, along = (lateral - pw / 2, lateral + pw / 2), (c - pd / 2, c + pd / 2)
            a = (across[0], lo, along[0]) if axis == "x" else (along[0], lo, across[0])
            b = (across[1], hi, along[1]) if axis == "x" else (along[1], hi, across[1])
            origin = [8 + off, GROUND, c] if axis == "x" else [c, GROUND, 8 + off]
            els.append(cube("losa_%s%d" % (name, part), a, b, [axis, angle, origin], (pattern + part) % 2))
    for i, (sx, sz, r, w, d, h, giro, pattern) in enumerate(CORNERS):   # cuatro terrones bajos en las esquinas
        cx, cz = 8 + sx * (r + out), 8 + sz * (r + out)
        els.append(cube("terron_%d" % i, (cx - w / 2, GROUND - 4, cz - d / 2), (cx + w / 2, GROUND + h * up, cz + d / 2),
                        ["y", giro, [cx, GROUND, cz]], pattern))
    for i in range(8):                                      # tierra removida: placas bajas bajo la corona
        t, w, d = math.pi * i / 4, 9.0 + i % 3, 8.0 + 1.5 * (i % 2)
        cx, cz = 8 + (12.0 + out) * math.sin(t), 8 + (12.0 + out) * math.cos(t)
        thick = (0.7 + 0.25 * (i % 3)) * min(1.0, 0.4 + up)
        size = (d, w) if i in (2, 6) else (w, d)
        els.append(cube("placa_%d" % i, (cx - size[0] / 2, GROUND - 1, cz - size[1] / 2), (cx + size[0] / 2, GROUND + thick, cz + size[1] / 2),
                        ["y", 45, [cx, GROUND, cz]] if i % 2 else None, i % 2, 0.55))
    for i in range(8):                                      # trozos que saltan hacia fuera
        t = 2 * math.pi * (i + 0.35 + 0.2 * (i % 3)) / 8
        r, s = 13.0 + 2.2 * out + i % 3, 1.6 + 0.5 * (i % 3)
        cx, cz, y = 8 + r * math.cos(t), 8 + r * math.sin(t), GROUND + fly * (0.55 + 0.25 * (i % 4))
        els.append(cube("trozo_%d" % i, (cx - s / 2, y, cz - s / 2), (cx + s / 2, y + s, cz + s / 2), ["xyz"[i % 3], 45 if i % 2 else 22.5, [cx, y + s / 2, cz]], i % 2, 0.1))
    return els


def model(frame):
    """El mismo modelo que exporta Blockbench, para verlo y probarlo sin abrirlo."""
    out = []
    for e in elements(frame):
        d = {"name": e["name"], "from": e["from"], "to": e["to"], "shade": False,
             "faces": {k: {"uv": f["uv"], "texture": "#0"} for k, f in e["faces"].items() if k != "down" or e["name"].startswith("trozo")}}
        if e["rot"]:
            d["rotation"] = {"angle": e["rot"][1], "axis": e["rot"][0], "origin": [round(k, 3) for k in e["rot"][2]]}
        out.append(d)
    t = "dojutsu:item/jutsu_3d/" + NAME
    return {"textures": {"0": t, "particle": t}, "elements": out}


if __name__ == "__main__":
    import montar

    for frame in range(len(FRAMES)):
        name = NAME + ("_%d" % frame if frame else "")
        if not montar.bb.js("ModelProject.all.some(p => p.name == '%s')" % name):
            montar.bb.call("create_project", {"name": name, "format": "java_block"})
            montar.bb.js("(()=>{ new Texture({name:'%s.png'}).fromPath('%scommon/src/main/resources/assets/dojutsu/textures/item/"
                         "jutsu_3d/%s.png').add(false); return 1 })()" % (NAME, montar.R, NAME))
        els = elements(frame)
        for e in els:
            if not e["name"].startswith("trozo"):
                e["faces"].pop("down")                      # contra el suelo: no se ve nunca
        print(name, montar.build(name, els, ["corona"], texture=NAME), "cubos")
        montar.export(name)
        montar.shots(sys.argv[1].replace(".png", "_%d.png" % frame),
                     [([p[0], p[1] + 14, p[2]], [0, 12, 0]) for p in ((36, 26, 44), (0, 6, 60), (0, 62, 0.1))], crop=.5)
