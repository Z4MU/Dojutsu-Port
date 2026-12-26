"""Ice Rock Dome (DJT-415): la cupula de placas de hielo, de 9 x 6 x 9 bloques.

    py -3 tools/modelos/ice_rock_dome_modelo.py ver                cuantas casillas se quedan sin dibujo, sin tocar nada
    py -3 tools/modelos/ice_rock_dome_modelo.py montar <grupo>     crea ese grupo en la pestana de Blockbench (ver PARTS)
    py -3 tools/modelos/ice_rock_dome_modelo.py montar textura     la pinta
    py -3 tools/modelos/ice_rock_dome_modelo.py exportar           la saca de la pestana; y luego, trozos.py ice_rock_dome

Cada placa va cortada en losas de un bloque como mucho, para que al picar una casilla caiga solo lo suyo; las caras entre losas no se dibujan.
La cara de dentro es mucho mas transparente: hay que ver fuera. Medidas en bloques, suelo en y = 0; la escala en el juego es 3.5.
"""
import math
import sys

import numpy as np

import hornear
from ice_spear_modelo import DEEP, MID, PALE, SUN, WHITE, noise

NAME = "ice_rock_dome"
SCALE = 3.5
UNIT, GROUND = 16 / SCALE, -15.8
SIZE, DENSITY = 512, 3.5                                     # 16 pixeles por bloque
THICK = .28
OUTSIDE, INSIDE = 205, 66


def plate(name, at, yaw, tilt, wide, tall):
    """Una placa mirando hacia yaw, echada hacia dentro tilt grados; solo uno de los dos giros puede no ser recto."""
    at, turn_y, lean = np.array(at, float), math.radians(yaw), math.radians(tilt)
    out = np.array([math.sin(turn_y) * math.cos(lean), math.sin(lean), math.cos(turn_y) * math.cos(lean)])
    side = np.array([math.cos(turn_y), 0, -math.sin(turn_y)])
    up = np.cross(out, side)
    nx, ny = math.ceil(wide - .05), math.ceil(tall - .05)
    tiles = []
    for i in range(nx):
        for j in range(ny):
            u, v = ((i + .5) / nx - .5) * wide, ((j + .5) / ny - .5) * tall
            centre = at + side * u + up * v
            # ejes del cubo antes de girar: la mirada recta mas cercana
            quarter = round(yaw / 90) % 4
            rest = yaw - round(yaw / 90) * 90
            along = "xz"[quarter % 2]
            half = {"x": wide / nx / 2, "z": wide / nx / 2, "y": tall / ny / 2}
            half["z" if along == "x" else "x"] = THICK / 2
            front = ("south", "east", "north", "west")[quarter]
            back = ("north", "west", "south", "east")[quarter]
            right = ("east", "north", "west", "south")[quarter]
            left = ("west", "south", "east", "north")[quarter]
            if tilt == 90:                                   # techo: tumbada, sin giro
                half, rot = {"x": wide / nx / 2, "y": THICK / 2, "z": tall / ny / 2}, ("y", 45 if yaw % 180 == 45 else -45) if yaw % 90 else None
                front, back, right, left, top, bottom = "up", "down", "east", "west", "north", "south"
            else:
                top, bottom = "up", "down"
                rot = ("y", rest) if rest else (along, tilt * (-1 if quarter in (0, 3) else 1)) if tilt else None
            faces = [front, back] + [f for f, edge in ((right, i == nx - 1), (left, i == 0), (top, j == ny - 1), (bottom, j == 0)) if edge or tilt == 90 and rot]
            tiles.append(dict(name="%s_%d%d" % (name, i, j), centre=centre, half=half, rot=rot, faces=faces,
                              plate=(at, side, up, wide, tall, out)))
    return tiles


def ring(count, far, start=0.0):
    for i in range(count):
        yaw = start + i * 360 / count
        yield i, yaw, math.sin(math.radians(yaw)) * far, math.cos(math.radians(yaw)) * far


def low():
    return [t for i, yaw, x, z in ring(16, 4.3) for h in [2.15 + .25 * (i * 5 % 3 - 1)] for t in plate("muro%d" % i, (x, h / 2, z), yaw, 0, 1.8, h)]


def high():
    return [t for i, yaw, x, z in ring(16, 4.12) for t in plate("alto%d" % i, (x, 2.55 + .14 * (i * 7 % 3), z), yaw, 0, 1.72, 1.98)]


def shoulders():
    out = []
    for q, yaw, s, k in ring(4, 1):
        for n, d in enumerate((-.98, .98)):
            out += plate("falda%d%d" % (q, n), (s * 3.62 + k * d, 3.95 + .06 * n, k * 3.62 - s * d), yaw, 22.5, 1.9, 1.7)
            out += plate("hombro%d%d" % (q, n), (s * 2.72 + k * d * .92, 4.98 + .06 * n, k * 2.72 - s * d * .92), yaw, 45, 1.8, 1.6)
    for q, yaw, s, k in ring(4, 1, 45):                      # las esquinas, en tres escalones con su repisa
        for n, (far, y, wide, tall) in enumerate(((3.78, 3.75, 2.5, 1.2), (3.22, 4.42, 2.6, 1.0), (2.56, 5.05, 2.5, .9))):
            out += plate("esquina%d%d" % (q, n), (s * far, y, k * far), yaw, 0, wide, tall)
            out += plate("repisa%d%d" % (q, n), (s * (far - .32), y + tall / 2 - .1, k * (far - .32)), yaw, 90, wide - .1, .8)
    return out


def roof():
    return [t for n, (x, z, y) in enumerate(((-1.02, -1.02, 5.66), (1.02, -1.02, 5.74), (-1.02, 1.02, 5.72), (1.02, 1.02, 5.62)))
            for t in plate("techo%d" % n, (x, y, z), 0, 90, 2.1, 2.1)]


def prong(name, x, z, y, length, width):
    """Una pua que sale hacia fuera, en tres tramos."""
    rot = ("z", -22.5 if x > 0 else 22.5) if abs(x) > abs(z) else ("x", 22.5 if z > 0 else -22.5)
    out = []
    for n, (a, b, k) in enumerate(((0, .45, 1), (.45, .78, .66), (.78, 1, .34))):
        middle = hornear.turn(np.array([0, (a + b) / 2 * length, 0]), *rot) + [x, y, z]
        out.append(dict(name="%s_%d" % (name, n), centre=middle, half={"x": width * k / 2, "y": (b - a) * length / 2, "z": width * k / 2},
                        rot=rot, faces=[f for f in hornear.FACES if f != "down"], plate=None, tip=(a + b) / 2))
    return out


def prongs():
    out = []
    for i, yaw, x, z in ring(20, 4.42, 5):
        out += prong("pie%d" % i, x, z, 0, .8 + .2 * (i * 7 % 4), .42)
    for i, yaw, x, z in ring(8, 4.2, 22.5):
        out += prong("junta%d" % i, x, z, 2.7, 1.0 + .15 * (i % 3), .36)
    return out


PARTS = {"muro": low, "muro_alto": high, "hombros": shoulders, "techo": roof, "puas": prongs}


def box(part, group):
    """A unidades del modelo, girando cada pieza sobre si misma."""
    c = np.array([8, GROUND, 8]) + part["centre"] * UNIT
    h = np.array([part["half"][k] for k in "xyz"]) * UNIT
    return dict(part, g=group, rot=part["rot"] and (*part["rot"], [round(float(v), 3) for v in c]),
                **{"from": [round(float(v), 3) for v in c - h], "to": [round(float(v), 3) for v in c + h]})


def boxes(groups=PARTS):
    return [box(p, g) for g in groups for p in PARTS[g]()]


def ice(p, normal, part):
    """La pintura de Ice Spear, con el canto y la veta de cada placa entera y no de cada losa."""
    world = (p - [8, GROUND, 8]) / UNIT
    lit = .5 + .5 * float(normal @ SUN)
    dither = ((np.floor(p[:, 0] * DENSITY) + np.floor(p[:, 1] * DENSITY) + np.floor(p[:, 2] * DENSITY)) % 2 - .5) * .06
    tone = .30 + .42 * (lit - .4) + .15 * noise(p, .6) + .05 * world[:, 1] / 6 + dither
    alpha = np.full(len(p), float(OUTSIDE))
    if part["plate"] is None:
        tone = tone + .3 * part["tip"]
    else:
        at, side, up, wide, tall, out = part["plate"]
        u, v = (world - at) @ side, (world - at) @ up
        tone = tone + .1 * math.sin(at[0] * 5 + at[2] * 3 + at[1] * 2)       # unas placas mas oscuras que otras
        tone = tone + np.where(u / wide + .5 + .3 * np.sin(v * 1.6 + at[0]) > .55, .07, -.07)
    tone = np.round(np.clip(tone, 0, 1) * 9) / 9
    rgb = np.stack([np.interp(tone, [0, .32, .66, 1], [c[k] for c in (DEEP, MID, PALE, WHITE)]) for k in range(3)], -1)
    vein = np.abs(noise(p + 7.3, .42))
    rgb = np.where((vein < .05)[:, None], rgb * .35 + WHITE * .65, rgb)
    if part["plate"] is not None:
        rim = np.minimum(wide / 2 - np.abs(u), tall / 2 - np.abs(v)) < 1.6 / 16
        rgb = np.where(rim[:, None], rgb * .25 + WHITE * .75, rgb)
        if float(normal @ out) < -.5:                        # por dentro: casi cristal, con el canto y la veta a la vista
            alpha = np.where(rim, 150.0, np.where(vein < .05, 110.0, float(INSIDE)))
        else:
            alpha = np.where(rim, 235.0, alpha)
    return np.concatenate([rgb, alpha[:, None]], 1)


def main():
    if sys.argv[1] == "ver":
        import trozos
        cells = np.array(trozos.dome()) + [0, .5, 0]
        hits = np.zeros(len(cells), int)
        far = 0
        for b in boxes():
            d = ((cells - b["centre"]) ** 2).sum(1)
            hits[d.argmin()] += 1
            far = max(far, d.min() ** .5)
        limits = [v for b in boxes() for v in b["from"] + b["to"]]
        print(len(boxes()), "piezas;", len(cells), "casillas,", int((hits == 0).sum()), "sin dibujo; la mas lejana, a %.2f" % far, "; limites", min(limits), max(limits))
        print([tuple(int(v) for v in c - [0, .5, 0]) for c, h in zip(cells, hits) if not h])
        return
    import montar
    montar.start(NAME)
    if sys.argv[1] == "exportar":
        for codec, path in (("java_block", "build/%s.json" % NAME), ("project", "tools/modelos/%s.bbmodel" % NAME)):
            assert "wrote" in montar.bb.call("export_model", {"codec_id": codec, "path": montar.R + path, "overwrite": True, "max_content_length": 0})
    elif sys.argv[2] in PARTS:
        print(montar.add(NAME, sys.argv[2], [{k: b[k] for k in ("name", "from", "to", "rot")} for b in boxes([sys.argv[2]])]))
    elif sys.argv[2] == "textura":
        painted, image = hornear.bake(boxes(), ice, SIZE, DENSITY)
        image.save(hornear.ROOT + "common/src/main/resources/assets/dojutsu/textures/block/%s.png" % NAME)
        print(montar.paint(NAME, {e["name"]: e["faces"] for e in painted}, folder="block"))


if __name__ == "__main__":
    main()
