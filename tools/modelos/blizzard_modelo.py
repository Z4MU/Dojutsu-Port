"""Blizzard (DJT-408): una rafaga hueca de trazos de nieve, y los jirones que quedan cuando se abre.

    py -3 tools/modelos/blizzard_modelo.py

Fotogramas: 0 a 5, el vuelo, en bucle; 6 a 9, se abre y cae. Se mide en bloques del juego, con el morro en +Z y el centro en la entidad.

El bucle no salta porque cada trazo tiene un gemelo que va medio recorrido por detras: en seis fotogramas cada uno llega adonde estaba el
otro. En los dos extremos adelgazan hasta perderse, que es donde vuelven a empezar.

El modelo mide la cuarta parte y el proyectil crece hasta 4 (growTo): recien lanzado, a tamano real, envolveria la camara.
"""
import math
import os

import numpy as np

import fotogramas
import hornear

NAME = "blizzard"
FLIGHT, OPEN = 6, 4
UNIT = 8.0                                                   # unidades de modelo por bloque ya crecido
PIVOT = 12.0                                                 # donde cae la entidad, en Z
FRONT, BACK = 1.3, -2.2
TWIST = 1.7                                                  # radianes que gira un trazo de punta a punta de la rafaga
FLY = {"ground": {"translation": [0, 0, -2], "scale": [.5, .5, .5]}}      # (8 - PIVOT) x escala
OPENED = {"ground": {"scale": [2, 2, 2]}}                    # sin crecer: UNIT unidades son un bloque
SIZE, DENSITY = 256, 2.0

# trazos: angulo, radio, largo, ancho, grueso, recorrido inicial y si es celeste
LANES = [(i * math.tau / 19 + (.13, -.09, .05)[i % 3], (1.13, .97, 1.2, 1.04)[i % 4], (1.9, 1.0, 1.4, 2.3, 1.2)[i % 5],
          (.25, .16, .3, .12, .21, .1)[i % 6], (.1, .07, .12, .06)[i % 4], (i * 7 % 19) / 38, i % 4 == 1) for i in range(19)]
FLAKES = [(i * 2.4, (1.28, .9, 1.16, 1.22, .98)[i % 5], i * .618 % .5) for i in range(22)]


def smooth(t):
    t = min(1.0, max(0.0, t))
    return t * t * (3 - 2 * t)


def presence(z):
    """De 0 a 1: los trazos nacen en el morro y se pierden detras."""
    return smooth((FRONT - z) / .55) * smooth((z - BACK) / .8)


def on_ring(angle, radius, z):
    wide = 1 - .16 * ((z + .5) / 1.8) ** 2                   # algo mas cerrada por los extremos
    return math.cos(angle) * radius * 1.04 * wide, math.sin(angle) * radius * .96 * wide


def upright(angle):
    """El giro de un cubo tumbado sobre el aro, al escalon de 22,5 que admite Minecraft; y si hay que cambiar ancho por grueso."""
    step = round((math.degrees(angle) - 90) / 22.5) * 22.5 % 180
    swap = 45 < step < 135
    turn = step - 90 if swap else step - 180 if step >= 135 else step
    return turn, swap


def piece(name, x, y, z, w, t, length, angle, of):
    turn, swap = upright(angle)
    dx, dy = (t, w) if swap else (w, t)
    return dict(name=name, of=of, at=(x, y, z), half=(dx / 2, dy / 2, length / 2), rot=("z", turn), angle=angle)


def streaks(phase):
    out = []
    for i, (angle, radius, length, width, thick, start, _) in enumerate(LANES):
        count = max(3, round(length / .23))
        for twin in (0, .5):
            head = FRONT - ((start + twin + phase) % 1.0) * (FRONT - BACK + length) + length
            for k in range(count):
                back = k / (count - 1)
                z = head - (k + .5) * length / count
                here = presence(z)
                if z > FRONT or here < .12:
                    continue
                a = angle + TWIST * (FRONT - z) / (FRONT - BACK)
                # empieza fino, se llena enseguida y se deshilacha hacia atras
                w = width * (.5 if k == 0 else .8 if k == 1 else 1 - .62 * back) * (1 + .12 * math.sin(i + k * 2.4)) * (.35 + .65 * here)
                t = thick * (1 - .5 * back) * (.35 + .65 * here)
                r = radius + .05 * math.sin(i * 1.9 + k * 1.3)
                of = "trazo%d_%d" % (i, k)
                long = length / count + .05
                if back > .6 and width > .15:                # la punta de atras se parte en dos hebras
                    for side in (-1, 1):
                        x, y = on_ring(a + side * width * .42 / radius, r + side * .04, z)
                        out.append(piece("%s_%d%s" % (of, twin * 2, "ab"[side > 0]), x, y, z + side * .05, w * .42, t * .8, long * (1.1 - .25 * side), a, of))
                else:
                    x, y = on_ring(a, r, z)
                    out.append(piece("%s_%d" % (of, twin * 2), x, y, z, w, t, long, a, of))
    for i, (angle, radius, start) in enumerate(FLAKES):
        for twin in (0, .5):
            z = FRONT - ((start + twin + phase) % 1.0) * (FRONT - BACK)
            here = presence(z)
            if here < .15:
                continue
            a = angle + TWIST * 1.4 * (FRONT - z) / (FRONT - BACK)
            x, y = on_ring(a, radius, z)
            s = (.05 + .02 * (i % 3)) * (.4 + .6 * here)
            out.append(piece("copo%d_%d" % (i, twin * 2), x, y, z, s, s, s * 1.4, a, "copo%d" % (i % 4)))
    return out


def painted_boxes():
    """Un cubo por dibujo, en su sitio y a tamano completo: de el toman la pintura los de todos los fotogramas."""
    out = []
    for i, (angle, radius, length, width, thick, _, pale) in enumerate(LANES):
        count = max(3, round(length / .23))
        for k in range(count):
            back = k / (count - 1)
            z = .8 - (k + .5) * length / count
            x, y = on_ring(angle, radius, z)
            box = piece("trazo%d_%d" % (i, k), x, y, z, width * (1 - .5 * back), thick * (1 - .4 * back), length / count + .05, angle, None)
            out.append(dict(box, back=back, pale=pale, lane=i))
    for i in range(4):
        out.append(dict(piece("copo%d" % i, 0, 1, i * .4, .12, .12, .12, math.pi / 2, None), back=0, pale=i == 1, lane=i))
    return out


def place(box, pivot=PIVOT):
    c = [8 + box["at"][0] * UNIT, 8 + box["at"][1] * UNIT, pivot + box["at"][2] * UNIT]
    h = [v * UNIT for v in box["half"]]
    return dict(box, g=box["name"].split("_")[0].rstrip("0123456789"), rot=(box["rot"][0], box["rot"][1], c),
                **{"from": [a - b for a, b in zip(c, h)], "to": [a + b for a, b in zip(c, h)]})


SHADE, SKY, GREY, SNOW = (np.array([int(c[i:i + 2], 16) for i in (0, 2, 4)], float) for c in ("6f9fc6", "a9d2ea", "dbe6ee", "f8fcff"))


def snow(p, normal, box):
    """Nieve llevada por el viento: vetas a lo largo del vuelo y bordes comidos hacia atras. La sombra, por dentro del aro."""
    out = np.array([math.cos(box["angle"]), math.sin(box["angle"]), 0])
    facing = float(normal @ out)
    x, y, z = p[:, 0], p[:, 1], p[:, 2]
    across = x * -out[1] + y * out[0]
    cell = np.floor(across * DENSITY) * 12.9898 + np.floor(z * DENSITY * .45) * 78.233 + np.floor((x * out[0] + y * out[1]) * DENSITY) * 37.719
    grain = np.modf(np.abs(np.sin(cell + box["lane"] * 4.1) * 43758.5453))[0]
    band = np.sin(across * 2.6 + box["lane"] + .5 * np.sin(z * .5))
    tone = .62 + .24 * facing + .16 * band + .22 * (grain - .5) - .16 * box["back"] - (.2 if box["pale"] else 0)
    tone = np.round(np.clip(tone, 0, 1) * 8) / 8
    rgb = np.stack([np.interp(tone, [0, .36, .66, 1], [c[k] for c in (SHADE, SKY, GREY, SNOW)]) for k in range(3)], -1)
    torn = grain < max(0.0, box["back"] - .35) * .6
    return np.concatenate([rgb, np.where(torn, 0.0, 255.0)[:, None]], 1)


def opened(step):
    """Los jirones: el aro se tumba, se abre y cae. El juego, ademas, lo ensancha poco a poco."""
    out, t = [], step / (OPEN - 1)
    for i in range(24):
        lane = i % len(LANES)
        _, _, length, width, thick, _, _ = LANES[lane]
        angle = i * math.tau / 24 + .1 * math.sin(i * 2.3) + .22 * t
        reach = (1.35, 1.9, 1.6)[i % 3] * (.8 + .32 * t)
        y = (.75, -.1, .35, -.45, .1)[i % 5] * (1 - .35 * t) - (1.05 + .25 * (i % 2)) * t * t
        count = max(3, round(length / .23))
        for k in range(3):                                   # tres tramos en curva, cada uno mas fino y mas caido
            a = angle - k * .21 / reach * 1.6
            turn, swap = upright(a + math.pi / 2)            # aqui el giro es en Y: a lo largo del aro
            long, w, high = .36 * (1 - .2 * t), max(.05, width * (1 - .28 * k) * (1.5 - .8 * t)), max(.04, thick * (1 - .2 * k) * (1.5 - .8 * t))
            half = (w / 2, high / 2, long / 2) if swap else (long / 2, high / 2, w / 2)
            out.append(dict(name="jiron%d_%d" % (i, k), of="trazo%d_%d" % (lane, min(count - 1, k + step)), rot=("y", -turn), angle=a, half=half,
                            at=(math.cos(a) * reach, y - .06 * k * (1 + t), math.sin(a) * reach)))
    for i in range(34):
        a, reach = i * 2.4, (.5 + (i * .618 % 1) * 1.7) * (.85 + .3 * t)
        y = -.7 + (i * .377 % 1) * 1.9 - (.7 + .3 * (i % 3)) * t
        s = (.07 + .025 * (i % 3)) * (1 - .35 * t)
        out.append(dict(name="copo%d" % i, of="copo%d" % (i % 4), rot=("y", 0), angle=a, half=(s / 2,) * 3, at=(math.cos(a) * reach, y, math.sin(a) * reach)))
    return out


def frames():
    painted, image = hornear.bake([place(b) for b in painted_boxes()], snow, SIZE, DENSITY)
    faces = {e["name"]: e["faces"] for e in painted}
    clean = lambda v: [round(float(c), 3) for c in v]

    def tidy(b):
        return {"name": b["name"], "g": b["g"], "faces": faces[b["of"]], "from": clean(b["from"]), "to": clean(b["to"]),
                "rot": (b["rot"][0], float(b["rot"][1]), clean(b["rot"][2])) if b["rot"][1] else None}

    # El centro de la rafaga no se dibuja: es la caja del proyectil, y lo miden los tests. Minecraft pide al menos una cara.
    empty = [16 - 16 / SIZE, 16 - 16 / SIZE, 16, 16]
    assert np.asarray(image)[-1, -1, 3] == 0
    core = {"name": "bola_centro", "g": "bola", "rot": None, "faces": {"north": {"uv": empty}},
            "from": [7, 7, PIVOT - 1], "to": [9, 9, PIVOT + 1]}
    flight = [[core] + [tidy(place(b)) for b in streaks(i / FLIGHT / 2)] for i in range(FLIGHT)]
    return flight, [[tidy(place(b, 8)) for b in opened(i)] for i in range(OPEN)], image


if __name__ == "__main__":
    flight, falling, sheet = frames()
    sheet.save(hornear.TEXTURES % NAME)
    folder = os.path.join(hornear.ROOT, "common/src/main/resources/assets/dojutsu/models/item/jutsu_3d")
    fotogramas.write(NAME, flight, FLY, folder)
    fotogramas.write(NAME, falling, OPENED, folder, first=FLIGHT)
    for i, els in enumerate(flight + falling):
        points = [v for e in els for v in e["from"] + e["to"]]
        assert -16 <= min(points) and max(points) <= 32, (i, min(points), max(points))
        print(fotogramas.file_name(NAME, i), len(els), "cubos")
