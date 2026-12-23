"""Las piezas de Water Severing Wave (DJT-280): un chorro recto con penacho de espuma en la punta, hacia +Z.

    py -3 tools/modelos/water_severing_wave_montaje.py <borrador.json>    para verlo sin Blockbench
    py -3 tools/modelos/water_severing_wave_montaje.py                    lo monta y exporta (Blockbench abierto)
"""
import json
import sys

NAME = "water_severing_wave"
SCALE = 1.5  # 48 unidades = 4.5 bloques
BALL = (24.0, 30.0)
DISPLAY = {"ground": {"translation": [0, 0, -((BALL[0] + BALL[1]) / 2 - 8) * SCALE], "scale": [SCALE] * 3}}
els = []


def uv(x, y, w, h):
    return [x / 4, y / 4, (x + w) / 4, (y + h) / 4]


def flip(r):
    return [r[2], r[1], r[0], r[3]]


def along(r):
    """Una tira pintada con la punta a la derecha, puesta con la punta hacia +Z en las cuatro caras largas."""
    return {"west": {"uv": r}, "east": {"uv": flip(r)}, "up": {"uv": r, "rotation": 90},
            "down": {"uv": r, "rotation": 270}}


def add(group, name, a, b, faces, rot=None):
    els.append({"g": group, "name": name, "from": a, "to": b, "faces": faces, "rot": rot})


def bar(group, name, half_x, half_y, z0, z1, strip, end=None):
    faces = along(strip)
    if end:
        faces.update(north={"uv": end}, south={"uv": end})
    add(group, name, [8 - half_x, 8 - half_y, z0], [8 + half_x, 8 + half_y, z1], faces)


def pick(faces, *names):
    return {n: faces[n] for n in names}


FRONT = uv(48, 0, 8, 8)
# Nucleo: macizo, y mas fino hacia la cola
bar("chorro", "nucleo_delante", 1, 1, 8, 29, uv(0, 0, 42, 4), FRONT)
bar("chorro", "nucleo_medio", 0.9, 0.9, -5, 8, uv(20, 0, 26, 4), FRONT)
bar("chorro", "nucleo_cola", 0.5, 0.5, -11, -5, uv(0, 1, 12, 2), FRONT)
bar("chorro", "gota_cola_1", 0.45, 0.45, -13, -12, uv(0, 1, 2, 2), FRONT)
bar("chorro", "gota_cola_2", 0.3, 0.3, -15.2, -14.5, uv(4, 1, 2, 2), FRONT)
# Velo: dos planos cruzados, para que se lea como agua desde cualquier lado
for z0, z1, strip in ((8, 32, uv(0, 8, 48, 8)), (-16, 8, uv(0, 16, 48, 8))):
    add("velo", "velo_vertical", [8, 6, z0], [8, 10, z1], pick(along(strip), "west", "east"))
    add("velo", "velo_horizontal", [6, 8, z0], [10, 8, z1], pick(along(strip), "up", "down"))
# Penacho: la cabeza de espuma (bola_*: de ella salen la hitbox y el pivote), en cruz y afilada
bar("bola", "bola_ancha", 2, 0.8, 25, 28.5, uv(2, 0, 7, 4), FRONT)
bar("bola", "bola_alta", 0.8, 2, 25, 28.5, uv(12, 0, 7, 4), FRONT)
bar("bola", "bola_centro", 1.4, 1.4, 24, 30, uv(22, 0, 12, 4), FRONT)
# Lascas que se abren hacia delante: cuatro largas en cruz y cuatro cortas, mas abiertas, por detras
for i, (angle, z0, z1, off) in enumerate(((22.5, 22, 32, 1.0), (45, 21, 27, 0.9))):
    a, b = uv(0, 24, 20, 8), uv(0, 32, 20, 8)
    for s in (1, -1):
        y = 8 + s * off
        add("lascas", "lasca", [6, y, z0], [10, y, z1], pick(along(a if s > 0 else b), "up", "down"),
            ("x", -s * angle, [8, y, z0]))
        x = 8 + s * off
        add("lascas", "lasca", [x, 6, z0], [x, 10, z1], pick(along(b if s > 0 else a), "west", "east"),
            ("y", s * angle, [x, 8, z0]))
# Coronas de frente al vuelo: es lo unico que ve quien lanza, porque el chorro vuela en su linea de vision
CROWN = uv(32, 24, 16, 16)
for z, half in ((21, 3.2), (6, 2.4), (-6, 1.7)):
    add("coronas", "corona", [8 - half, 8 - half, z], [8 + half, 8 + half, z], {"north": {"uv": CROWN}, "south": {"uv": CROWN}})


def model():
    out = []
    for e in els:
        el = {"name": e["name"], "from": e["from"], "to": e["to"], "shade": False,
              "faces": {k: dict(v, texture="#0") for k, v in e["faces"].items()}}
        if e["rot"]:
            el["rotation"] = {"axis": e["rot"][0], "angle": e["rot"][1], "origin": e["rot"][2]}
        out.append(el)
    return {"elements": out, "display": DISPLAY}


if __name__ == "__main__":
    if len(sys.argv) > 1:
        with open(sys.argv[1], "w", encoding="utf-8") as f:
            json.dump(model(), f)
    else:
        import montar
        print(montar.build(NAME, els, ["bola", "chorro", "velo", "lascas", "coronas"], DISPLAY))
        montar.export(NAME)
