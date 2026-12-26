"""Ice Spear (DJT-407): el abanico de carambanos que sale bajo la victima, y como se rompe.

    py -3 tools/modelos/ice_spear_modelo.py montar <grupo>     lo crea en la pestana ice_spear_hielo (ver GROUPS)
    py -3 tools/modelos/ice_spear_modelo.py montar textura     lo pinta
    py -3 tools/modelos/ice_spear_modelo.py exportar           saca de la pestana el abanico entero, y por script los fotogramas de subir
    py -3 tools/modelos/trozos.py ice_spear                    y el trozo de cada casilla, que es lo que se queda (DJT-414)

Fotogramas: 0 a 3, sube (2, 4, 6 y 7 bloques de alto); 4 a 6, los trozos saltan. Comparten la textura, pintada sobre el abanico entero:
una pua a medio salir es la misma, mas baja. Se mide en bloques, con el suelo en y = 0; la escala en el juego es 2.4.

Las ocho puas van a las ocho direcciones de los bloques que quedan (CellShape.SPEAR). Un cubo solo gira en un eje, asi que las cuatro
de las esquinas no pueden ir inclinadas: son lonchas finas, cada una un poco mas afuera.
"""
import math
import os
import sys

import numpy as np

import fotogramas
import hornear

NAME = "ice_spear"
TAB = TEXTURE = "ice_spear_hielo"                           # la pestana y la textura, aparte de las de DJT-407
GROUPS = ("centro", "lado", "esquina", "esquirla", "pie")
SCALE = 2.4
UNIT = 16 / SCALE
GROUND = -15.0
DISPLAY = {"ground": {"translation": [0, 23, 0]}}            # 8 - GROUND
RISE = [2 / 7, 4 / 7, 6 / 7, 1.0]
BREAK = 3
SIZE, DENSITY = 512, 2.4                                     # 16 pixeles por bloque, como el juego
LEAN = 22.5
# lo que miden de alto las ocho, empezando por +X y girando hacia +Z
HEIGHTS = [4.9, 3.4, 4.4, 3.2, 5.0, 3.5, 4.2, 3.3]
# tramos de una pua: donde empieza y que ancho tiene, en partes
TAPER = [(0, 1), (.2, .86), (.38, .72), (.54, .58), (.68, .45), (.8, .32), (.91, .19)]
SUN = np.array([0.52, 0.72, 0.46])
SUN = SUN / np.linalg.norm(SUN)


def spike(name, height, width, x=0.0, z=0.0, rot=None, seed=0):
    """Una pua recta o inclinada en un eje: prismas cada vez mas estrechos, y otros girados 45 grados que le dan mas caras."""
    out = []
    for i, (start, k) in enumerate(TAPER):
        end = TAPER[i + 1][0] if i + 1 < len(TAPER) else 1.0
        # el borde de cada tramo no cae a la misma altura en todas
        lift = 0.03 * math.sin(seed * 2.1 + i * 1.7) if i else 0
        a, w = (start + lift) * height, width * k / 2
        out.append(dict(name="%s_%d" % (name, i), at=(x, z), y=(a, (end + 0.035 * (i + 1 < len(TAPER))) * height), half=(w, w), rot=rot, tall=height))
        if rot is None and i < 6:
            out.append(dict(name="%s_canto_%d" % (name, i), at=(x, z), y=(a, (start + (end - start) * 0.72) * height), half=(w * .94, w * .94),
                            rot=("y", 45), tall=height))
    return out


def stepped(name, height, width, angle):
    """Una pua hacia una esquina, en lonchas giradas 45 grados."""
    out, lean, count = [], math.radians(26), int(height / 0.2)
    dx, dz = math.cos(angle), math.sin(angle)
    top = height * math.cos(lean)
    for i in range(count):
        t = i / count
        out_by = 0.36 + t * height * math.sin(lean)
        w = width * (1 - t) ** .8 / 2 + 0.05
        out.append(dict(name="%s_%d" % (name, i), at=(dx * out_by, dz * out_by), y=(t * top, (t + 1 / count) * top + 0.05), half=(w, w), rot=("y", 45),
                        tall=top))
    return out


def fan():
    boxes = spike("centro", 6.95, 0.84)
    for i, height in enumerate(HEIGHTS):
        angle = i * math.pi / 4
        if i % 2:
            boxes += stepped("esquina%d" % i, height, 0.5, angle)
        else:
            axis, sign = (("z", -1), ("x", 1), ("z", 1), ("x", -1))[i // 2]
            boxes += spike("lado%d" % i, height, 0.56, 0.36 * round(math.cos(angle)), 0.36 * round(math.sin(angle)), (axis, sign * LEAN), i)
    for i in range(12):                                      # esquirlas al pie
        angle, far = i * math.tau / 12 + 0.26, 0.86 + 0.16 * (i % 3)
        dx, dz = math.cos(angle), math.sin(angle)
        rot = ("z", -LEAN if dx > 0 else LEAN) if abs(dx) > abs(dz) else ("x", LEAN if dz > 0 else -LEAN)
        height, w = 0.55 + 0.3 * (i * 5 % 4) / 3, 0.11 + 0.03 * (i % 2)
        for k, (a, b, s) in enumerate(((0, .6, 1), (.6, 1, .5))):
            boxes.append(dict(name="esquirla%d_%d" % (i, k), at=(dx * far, dz * far), y=(a * height, b * height), half=(w * s, w * s), rot=rot,
                              tall=height * 2.2))
    return boxes + foot()


def foot():
    """El macizo que rodea a la victima (DJT-414): ocho puas gordas, unas rectas y otras de canto."""
    out = []
    for i in range(8):
        angle, height = i * math.pi / 4, 2.4 + .35 * (i * 3 % 4)
        at = (math.cos(angle) * .66, math.sin(angle) * .66)
        for k, (a, b, w) in enumerate(((0, .42, .62), (.42, .68, .46), (.68, .87, .3), (.87, 1, .15))):
            out.append(dict(name="pie%d_%d" % (i, k), at=at, y=(a * height, b * height), half=(w / 2, w / 2), rot=("y", 45) if i % 2 else None, tall=height * 1.5))
    return out


def place(box, rise=1.0):
    """A unidades del modelo, con el pie de los inclinados como centro del giro."""
    (x, z), (a, b), (w, d) = box["at"], box["y"], box["half"]
    to = lambda px, py, pz: [8 + px * UNIT, GROUND + py * UNIT, 8 + pz * UNIT]
    rot = box["rot"] and (box["rot"][0], box["rot"][1], to(x, 0, z))
    if box["name"].startswith("esquina"):                    # la inclinacion la dan las lonchas: todas suben desde el suelo
        grow = 0.36 * (1 - rise)
        far = math.hypot(x, z)
        x, z = (v * (rise + grow / far) for v in (x, z))
        rot = ("y", 45, to(x, 0, z))
    return {"name": box["name"], "g": box["name"].split("_")[0].rstrip("0123456789"), "rot": rot, "tall": box["tall"],
            "from": to(x - w, a * rise, z - d), "to": to(x + w, b * rise, z + d)}


DEEP, MID, PALE, WHITE = (np.array([int(c[i:i + 2], 16) for i in (0, 2, 4)], float) for c in ("4f8fc0", "8cc6e4", "c6e6f5", "f6fcff"))


def noise(p, f):
    """Ruido suave de senos, sin repetirse a la vista."""
    x, y, z = p[:, 0] * f, p[:, 1] * f, p[:, 2] * f
    return (np.sin(x * 1.7 + 1.3 * np.sin(y * .9 + z)) + np.sin(y * 1.1 + 1.7 * np.sin(z * 1.3 - x * .7)) + np.sin(z * 1.9 + 1.1 * np.sin(x + y * .5))) / 3


def ice(p, normal, box):
    a, b = np.array(box["from"]), np.array(box["to"])
    axis, degrees, centre = box["rot"] or ("y", 0, (8, 0, 8))
    local = hornear.turn(p - np.array(centre), axis, -degrees) + np.array(centre)
    flat = int(np.argmax(np.abs(hornear.turn(normal, axis, -degrees))))
    up = np.clip((local[:, 1] - GROUND) / UNIT / box["tall"], 0, 1)
    lit = 0.5 + 0.5 * float(normal @ SUN)                    # 1 al sol, 0 a la sombra
    dither = ((np.floor(p[:, 0] * DENSITY) + np.floor(p[:, 1] * DENSITY) + np.floor(p[:, 2] * DENSITY)) % 2 - .5) * 0.06
    grain = noise(p, .55)
    tone = 0.10 + 0.46 * up + 0.46 * (lit - .4) + 0.13 * grain + dither
    if flat != 1:                                            # una faceta cruza la cara en diagonal: a un lado, mas clara
        across = 2 - flat
        s = (local[:, across] - a[across]) / (b[across] - a[across])
        tone = tone + np.where(s + 0.35 * np.sin(local[:, 1] * .8 + a[across]) > .5, .09, -.09)
    tone = np.round(np.clip(tone, 0, 1) * 9) / 9             # a escalones, como una textura del juego
    rgb = np.stack([np.interp(tone, [0, .32, .66, 1], [c[k] for c in (DEEP, MID, PALE, WHITE)]) for k in range(3)], -1)
    vein = np.abs(noise(p + 7.3, .42))                       # vetas claras y, al lado, su sombra
    rgb = np.where((vein < .045)[:, None], rgb * .35 + WHITE * .65, rgb)
    rgb = np.where(((vein > .075) & (vein < .11))[:, None], rgb * .72 + DEEP * .28, rgb)
    if flat != 1:                                            # arista clara; en las caras al sol, casi blanca
        edge = np.minimum(local[:, across] - a[across], b[across] - local[:, across]) < 1 / DENSITY
        wide = b[across] - a[across] > 4 / DENSITY
        rgb = np.where((edge & wide)[:, None], rgb * (.55 - .2 * lit) + WHITE * (.45 + .2 * lit), rgb)
        rim = b[1] - local[:, 1] < 1 / DENSITY
        rgb = np.where(rim[:, None], rgb * .45 + WHITE * .55, rgb)
    elif normal[1] > 0:
        rgb = rgb * .35 + WHITE * .65
    out = hornear.opaque(rgb)
    if box["g"] in ("pie", "centro"):                        # se tiene que ver a la victima: lo que la rodea, casi cristal
        low = p[:, 1] < GROUND + 2.3 * UNIT
        solid = np.zeros(len(p), bool) if flat == 1 else np.minimum(local[:, across] - a[across], b[across] - local[:, across]) < 1 / DENSITY
        out[:, 3] = np.where(low, np.where(solid, 170, 72 if box["g"] == "pie" else 90), 255)
    return out


def shatter(step):
    """Los trozos que saltan. Los bloques ya estan puestos: salen de las puas y de la columna hacia fuera."""
    rnd, out = np.random.default_rng(407), []
    for i, box in enumerate(fan()):
        if box["name"].startswith(("esquirla", "pie")) or (box["name"].startswith("esquina") and i % 3):
            continue
        far, turned, spin, fall = rnd.uniform(.25, .75), rnd.uniform(-.7, .7), rnd.choice(["x", "y", "z"]), rnd.uniform(-.25, .5)
        x, y, z = middle(box)
        away = math.atan2(z, x) + turned if math.hypot(x, z) > .2 else i * 2.4
        t = (step + 1) / BREAK
        reach = min(3.3, max(math.hypot(x, z), .75) + far * (0.5 + 1.1 * t))
        x, z = reach * math.cos(away), reach * math.sin(away)
        y = max(.15, min(6.6, y + .5 * fall - .55 * t * t))
        size = min(box["y"][1] - box["y"][0], .7) * (1.0, .8, .5)[step] / 2
        half = min(max(box["half"][0], .1) * (1.0, .8, .5)[step], .28)
        c = [8 + x * UNIT, GROUND + y * UNIT, 8 + z * UNIT]
        out.append({"name": "trozo_%d" % i, "of": box["name"], "g": "trozos", "rot": (spin, float((22.5, 45, -22.5)[(i + step) % 3]), c),
                    "from": [c[0] - half * UNIT, c[1] - size * UNIT, c[2] - half * UNIT], "to": [c[0] + half * UNIT, c[1] + size * UNIT, c[2] + half * UNIT]})
    return out


def middle(box):
    """El centro de un tramo, ya inclinado, en bloques."""
    (x, z), y = box["at"], sum(box["y"]) / 2
    if box["rot"] and box["rot"][0] != "y":
        lean = math.radians(box["rot"][1])
        off = y * math.sin(lean)
        return (x, y * math.cos(lean), z + off) if box["rot"][0] == "x" else (x - off, y * math.cos(lean), z)
    return x, y, z


def frames():
    painted, image = hornear.bake([place(b) for b in fan()], ice, SIZE, DENSITY)
    faces = {e["name"]: e["faces"] for e in painted}
    tidy = lambda b: dict(b, faces=faces[b.get("of", b["name"])],
                          rot=b["rot"] and (b["rot"][0], b["rot"][1], [round(float(v), 3) for v in b["rot"][2]]),
                          **{k: [round(float(v), 3) for v in b[k]] for k in ("from", "to")})
    rising = [[tidy(place(b, r)) for b in fan()] for r in RISE]
    return rising + [[tidy(b) for b in shatter(i)] for i in range(BREAK)], image


def main():
    import montar
    montar.start(TAB)
    if sys.argv[1] == "exportar":                            # el abanico entero manda desde Blockbench
        for codec, path in (("java_block", "common/src/main/resources/assets/dojutsu/models/item/jutsu_3d/%s_3.json" % NAME), ("project", "tools/modelos/%s.bbmodel" % TAB)):
            assert "wrote" in montar.bb.call("export_model", {"codec_id": codec, "path": montar.R + path, "overwrite": True, "max_content_length": 0})
        return
    all_frames, sheet = frames()
    whole = all_frames[len(RISE) - 1]
    if sys.argv[2] in GROUPS:
        print(montar.add(TAB, sys.argv[2], [e for e in whole if e["g"] == sys.argv[2]]))
    elif sys.argv[2] == "textura":
        sheet.save(hornear.TEXTURES % TEXTURE)
        print(montar.paint(TAB, {e["name"]: e["faces"] for e in whole}, TEXTURE))
        montar.bb.call("set_display_transform", dict(slot="ground", **DISPLAY["ground"]))
        fotogramas.write(NAME, all_frames, DISPLAY, os.path.join(hornear.ROOT, "common/src/main/resources/assets/dojutsu/models/item/jutsu_3d"), texture=TEXTURE)
        for i, els in enumerate(all_frames):
            points = [v for e in els for v in e["from"] + e["to"]]
            assert -16 <= min(points) and max(points) <= 32, (i, min(points), max(points))


if __name__ == "__main__":
    main()
