"""Las piezas de Rising Water Slicer (DJT-281): una hoja de picos de agua que brota del suelo y avanza hacia +Z.

    py -3 tools/modelos/rising_water_slicer_montaje.py <borrador.json>    para verlo sin Blockbench
    py -3 tools/modelos/rising_water_slicer_montaje.py                    lo monta y exporta (Blockbench abierto)
"""
import json
import sys

NAME = "rising_water_slicer"
BASE = [3.2, 0, 5], [12.8, 2.5, 17]  # bola_base: su ancho es la hitbox (0.6) y su centro, el pivote
HALF = (BASE[1][0] - BASE[0][0]) / 2
DISPLAY = {"ground": {"translation": [0, 8 - HALF, 8 - (BASE[0][2] + BASE[1][2]) / 2]}}  # y = 0 pisa el suelo
Z0, Z1 = -3, 23
els = []


def uv(x, y, w, h):
    return [x / 8, y / 8, (x + w) / 8, (y + h) / 8]


def flip(r):
    return [r[2], r[1], r[0], r[3]]


def add(group, name, a, b, faces, rot=None):
    els.append({"g": group, "name": name, "from": a, "to": b, "faces": faces, "rot": rot})


def blade(x, high, r, z0=Z0, z1=Z1):
    """Una hoja de canto al vuelo, con las puntas hacia +Z por las dos caras."""
    add("hojas", "hoja", [x, 0, z0], [x, high, z1], {"west": {"uv": r}, "east": {"uv": flip(r)}})


def fan(z, wide, high, r, x=8, lean=22.5):
    """Picos de frente al vuelo, inclinados hacia delante: lo que ve quien lanza."""
    add("abanicos", "abanico", [x - wide / 2, 0, z], [x + wide / 2, high, z], {"north": {"uv": flip(r)}, "south": {"uv": r}},
        ("x", lean, [8, 0, z]) if lean else None)


SIDE, MID, OUT = uv(0, 0, 52, 42), uv(52, 0, 52, 32), uv(0, 42, 52, 20)
FAN, FAN2 = uv(52, 42, 36, 40), uv(88, 42, 28, 30)
SPRAY = uv(0, 62, 32, 16), uv(0, 78, 32, 16)
STRIP = uv(0, 94, 24, 5)
add("bola", "bola_base", BASE[0], BASE[1], {"north": {"uv": uv(0, 94, 19, 5)}, "south": {"uv": uv(8, 94, 19, 5)},
    "west": {"uv": STRIP}, "east": {"uv": flip(STRIP)}, "up": {"uv": uv(0, 94, 24, 8), "rotation": 90}})
blade(8, 21, SIDE)
for s, r, high, off in ((1, MID, 16, 1.7), (-1, MID, 16, 1.7), (1, OUT, 10, 3.4), (-1, OUT, 10, 3.4)):
    shift = 1.5 * s if high == 10 else -s  # que los dos lados no sean un espejo exacto
    blade(8 + s * off, high, r, max(Z0 + shift, -4), Z1 + shift - 1)
fan(-1, 12, 13, FAN2, lean=0)
fan(3, 15, 17, FAN, lean=0)
fan(7, 16, 18, flip(FAN))
fan(12.5, 13, 14, FAN2)
fan(16, 11, 11, flip(FAN2), lean=45)  # la punta afilada y tumbada del frente
fan(18.5, 8, 6.5, FAN2, lean=45)
# Espuma al pie: lenguas que se abren a los lados y una proa que salpica por delante
for s in (1, -1):
    x = 8 + s * 4
    for z, r in ((-2, SPRAY[0]), (10, SPRAY[1])):
        add("espuma", "lengua", [x, 0, z], [x, 6, z + 13], {"west": {"uv": r}, "east": {"uv": flip(r)}}, ("z", -45 * s, [x, 0, z]))
add("espuma", "proa", [2, 0, 19.5], [14, 5, 19.5], {"north": {"uv": SPRAY[0]}, "south": {"uv": SPRAY[0]}}, ("x", 45, [8, 0, 19.5]))
add("espuma", "popa", [2.5, 0, -1], [13.5, 5, -1], {"north": {"uv": SPRAY[1]}, "south": {"uv": SPRAY[1]}}, ("x", -45, [8, 0, -1]))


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
        print(montar.build(NAME, els, ["bola", "hojas", "abanicos", "espuma"], DISPLAY))
        montar.export(NAME)
