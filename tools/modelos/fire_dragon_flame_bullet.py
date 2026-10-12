"""Genera el modelo de cubos y la textura 16x16 de la Bala de llama de dragon (DJT-250).

Fuente: imagenes referencias jutsus/Fuego/Bala de llama de dragon.png y docs/REFERENCIA_ARTE_JUTSUS.md §3.4.
  - Forma: esfera erizada. Masa central densa y rugosa con lenguetas de llama DESIGUALES: unas afiladas hacia
    delante, otras barridas hacia atras por la velocidad. Es el contrapunto de la Bala de fuego (ovoide liso).
  - Vista frontal de la lamina: estrella de ocho puntas con el nucleo amarillo en el centro.
  - Paleta: nucleo amarillo, fuego claro, naranja saturado, fuego oscuro, puntas rojo oscuro.
  - Escala: la lamina dice 1.5 ~ 2 bloques y el documento 0.9. Se queda en medio: bola (hitbox) de 1 bloque y
    puas hasta ~1.7, mas grande que la Bala de fuego (0.8) y mas pequena que la Gran bola de fuego (2).

Se construye directamente con la nariz en +Z, que es lo que NinjaProjectileRenderer apunta en la direccion de
vuelo (DJT-240), y con el centro de la bola en (8, 8, 8): asi el pivote no necesita traslacion.

Los cubos de la bola se llaman "bola_*" (pivote y hitbox, DJT-241; Jutsu3dFitTest lo comprueba en el build).

Unidades: 16 = 1 bloque. Limites vanilla: coordenadas en [-16, 32]; rotacion un eje, +-22.5/45.
Giros de Minecraft (regla de la mano derecha): sobre x, un angulo positivo lleva +y hacia +z; sobre y, lleva
+x hacia -z; sobre z, lleva +x hacia +y.
"""
import json
import sys
from PIL import Image

OUT_MODEL, OUT_TEX = sys.argv[1], sys.argv[2]
JUTSU = "fire_dragon_flame_bullet"

# ---------------------------------------------------------------- textura 16x16
# Mas roja y saturada que la Bala de fuego: aqui el cuerpo es naranja intenso y las puntas rojo oscuro.
# Nada de cremas: el nucleo es amarillo saturado (la leccion del nucleo gris de DJT-240).
PALETTE = {
    "core":  (255, 214, 72),    # NUCLEO BRILLANTE
    "light": (255, 160, 30),    # FUEGO CLARO
    "mid":   (246, 98, 12),     # NARANJA SATURADO (cuerpo)
    "dark":  (214, 52, 8),      # FUEGO OSCURO
    "tip":   (164, 30, 6),      # PUNTAS rojo oscuro
}
BANDS = {"core": (0, 3), "light": (3, 6), "mid": (6, 10), "dark": (10, 13), "tip": (13, 16)}

img = Image.new("RGBA", (16, 16))
JITTER = [0, 8, -6, 5, -4, 7, -7, 3, 6, -3, 4, -8, 2, -5, 9, -2]
for name, (y0, y1) in BANDS.items():
    r, g, b = PALETTE[name]
    for y in range(y0, y1):
        for x in range(16):
            j = JITTER[(x * 7 + y * 3) % 16]
            img.putpixel((x, y), (max(0, min(255, r + j)), max(0, min(255, g + j)),
                                  max(0, min(255, b + j // 2)), 255))
img.save(OUT_TEX)


# ---------------------------------------------------------------- cubos
def uv(band):
    y0, y1 = BANDS[band]
    return [0, y0, 16, y1]


def cube(frm, to, band, name, rotation=None):
    faces = {f: {"uv": uv(band), "texture": "#fire"} for f in
             ("north", "south", "east", "west", "up", "down")}
    # shade=false: el fuego no se oscurece segun la orientacion de la cara.
    e = {"name": name, "from": list(frm), "to": list(to), "shade": False, "faces": faces}
    if rotation:
        e["rotation"] = rotation
    return e


C = 8.0  # centro de la bola en los tres ejes
R = 4.0  # radio de la bola


def rot(axis, angle):
    return {"angle": angle, "axis": axis, "origin": [C, C, C]}


def spike(direction, length, name, axis=None, angle=0.0, z=C, thick=1.0):
    """Lengueta que sale de la bola en una direccion cardinal (+x, -x, +y, -y) y se afina en tres tramos: base
    naranja, medio oscuro y punta rojo oscuro. El giro opcional (siempre alrededor del centro de la bola) la barre
    hacia atras/delante o la lleva a una diagonal. `z` desplaza la lengueta a lo largo del vuelo."""
    sign = 1.0 if direction[0] == "+" else -1.0
    along = direction[1]
    r0, r1, r2, r3 = R - 1.0, R + length * 0.4, R + length * 0.75, R + length

    def box(a0, a1, half, band, suffix):
        lo, hi = sorted((C + sign * a0, C + sign * a1))
        if along == "x":
            frm, to = [lo, C - half, z - half], [hi, C + half, z + half]
        else:
            frm, to = [C - half, lo, z - half], [C + half, hi, z + half]
        return cube(frm, to, band, name + suffix, rot(axis, angle) if axis else None)

    return [box(r0, r1, thick, "mid", "_base"),
            box(r1 - 0.25, r2, thick * 0.6, "dark", "_medio"),
            box(r2 - 0.25, r3, thick * 0.3, "tip", "_punta")]


elements = []

# Bola: tres cajas cruzadas recortan las esquinas de un cubo de 8. El cuerpo es naranja; la caja del eje de vuelo
# asoma mas clara por delante y por detras, y la nariz amarilla es el centro de la estrella que ve el objetivo.
# (Con las tres cajas en amarillo la bola se leia como un bloque plano, no como fuego.)
elements += [
    cube([C - R, C - 3, C - 3], [C + R, C + 3, C + 3], "mid", "bola_ancha"),
    cube([C - 3, C - R, C - 3], [C + 3, C + R, C + 3], "mid", "bola_alta"),
    cube([C - 3, C - 3, C - R], [C + 3, C + 3, C + R], "light", "bola_nucleo"),
]
# Rugosidad: bultos sueltos sobre la superficie, de dos tonos, para que no sea una esfera limpia (eso es la
# Gran bola de fuego).
elements += [
    cube([C + 1.0, C + 3.0, C + 1.5], [C + 3.0, C + 4.5, C + 3.5], "mid", "bulto_1"),
    cube([C - 3.5, C - 4.5, C - 1.0], [C - 1.5, C - 3.0, C + 1.5], "mid", "bulto_2"),
    cube([C + 3.0, C - 2.5, C - 2.5], [C + 4.5, C - 0.5, C + 0.0], "light", "bulto_3"),
    cube([C - 4.5, C + 1.0, C + 0.5], [C - 3.0, C + 3.0, C + 2.5], "dark", "bulto_4"),
    cube([C - 1.5, C - 1.5, C + 4.0], [C + 1.5, C + 1.5, C + 5.0], "core", "nariz"),
]

# Puas cardinales, de longitudes desiguales y barridas hacia atras (-Z) por la velocidad. Ver el giro en la
# cabecera: +y atras = angulo negativo sobre x; -y atras = positivo; +x atras = positivo sobre y; -x = negativo.
elements += spike("+y", 6.0, "pua_arriba", "x", -22.5, thick=1.25)
elements += spike("-y", 4.5, "pua_abajo", "x", 22.5)
elements += spike("+x", 5.0, "pua_derecha", "y", 45.0)
elements += spike("-x", 5.5, "pua_izquierda", "y", -22.5, thick=1.25)
# Dos que apuntan hacia delante: "unas afiladas hacia delante".
elements += spike("+y", 3.5, "pua_frente_arriba", "x", 45.0, z=C + 1.5, thick=0.75)
elements += spike("-x", 3.0, "pua_frente_izquierda", "y", 45.0, z=C + 1.5, thick=0.75)
# Diagonales del plano frontal (una sola rotacion: no pueden barrerse a la vez). Con las cardinales forman la
# estrella de ocho puntas de la vista frontal de la lamina.
elements += spike("+y", 5.0, "pua_diag_1", "z", 45.0, z=C - 0.5)
elements += spike("+y", 3.5, "pua_diag_2", "z", -45.0, z=C + 0.5, thick=0.75)
elements += spike("-y", 5.5, "pua_diag_3", "z", 45.0, z=C - 1.0)
elements += spike("-y", 3.0, "pua_diag_4", "z", -45.0, z=C + 0.5, thick=0.75)

# Cola: jirones de llama largos y finos que el vuelo arrastra detras (-Z), separados entre si (no una estela
# maciza como la de la Bala de fuego), mas unas chispas sueltas.
elements += [
    cube([C - 2.5, C - 2.5, C - 7.0], [C + 2.5, C + 2.5, C - 4.0], "mid", "cola_raiz"),
    cube([C + 0.5, C + 0.5, C - 12.0], [C + 2.0, C + 2.0, C - 7.0], "dark", "cola_1"),
    cube([C - 2.0, C - 0.5, C - 10.0], [C - 0.5, C + 1.0, C - 7.0], "dark", "cola_2"),
    cube([C - 0.5, C - 2.0, C - 14.0], [C + 0.5, C - 1.0, C - 7.0], "tip", "cola_3"),
    cube([C + 1.0, C - 2.5, C - 9.0], [C + 2.0, C - 1.5, C - 7.0], "tip", "cola_4"),
    cube([C + 4.0, C + 2.0, C - 9.0], [C + 5.0, C + 3.0, C - 8.0], "light", "chispa_1"),
    cube([C - 5.0, C - 3.0, C - 11.0], [C - 4.0, C - 2.0, C - 10.0], "light", "chispa_2"),
    cube([C + 2.5, C - 5.0, C - 13.0], [C + 3.5, C - 4.0, C - 12.0], "mid", "chispa_3"),
    cube([C - 3.0, C + 4.0, C - 15.0], [C - 2.0, C + 5.0, C - 14.0], "dark", "chispa_4"),
]

for e in elements:
    for v in e["from"] + e["to"]:
        assert -16 <= v <= 32, (e["name"], v)

# PIVOTE e HITBOX (DJT-241). La bola esta centrada en z=8, asi que la traslacion de ground sale 0; se calcula
# igual por si alguien mueve la bola.
GROUND_SCALE = 2.0
ball = [e for e in elements if e["name"].startswith("bola_")]
ball_z = (min(e["from"][2] for e in ball) + max(e["to"][2] for e in ball)) / 2.0
ground_z = round(-(ball_z - 8.0) * GROUND_SCALE, 2)
ball_diameter = (max(e["to"][0] for e in ball) - min(e["from"][0] for e in ball)) * GROUND_SCALE / 16.0
print("bola: centro z=%.2f, traslacion ground z=%.2f, diametro=%.2f bloques (= hitboxSize del jutsu)"
      % (ball_z, ground_z, ball_diameter))

model = {
    "credit": "Dojutsu Port - DJT-250, generado por tools/modelos/fire_dragon_flame_bullet.py",
    "textures": {"fire": "dojutsu:item/jutsu_3d/" + JUTSU, "particle": "dojutsu:item/jutsu_3d/" + JUTSU},
    "elements": elements,
    "display": {
        "ground":            {"rotation": [0, 0, 0],   "translation": [0, 0, ground_z],
                              "scale": [GROUND_SCALE, GROUND_SCALE, GROUND_SCALE]},
        "fixed":             {"rotation": [0, 90, 0],  "translation": [0, 0, 0],   "scale": [1.0, 1.0, 1.0]},
        "gui":               {"rotation": [30, 45, 0], "translation": [0, 0, 0],   "scale": [0.6, 0.6, 0.6]},
        "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
        "firstperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    },
}
with open(OUT_MODEL, "w", encoding="utf-8") as f:
    json.dump(model, f, indent=2)

print("cubos:", len(elements))
