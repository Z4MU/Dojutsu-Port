"""Los dibujos del Genjutsu y de lo que ve la victima (DJT-394, 395 y 397): py -3 tools/modelos/genjutsu_dibujos.py

Dibujo propio, sin Blockbench: son planos.
- genjutsu_tomoe: tres tomoe sueltos, sin aro, tumbados y con 2 pixeles de grueso. La cabeza va delante en el giro y la cola
  detras, como una estela. Centro en 8,8,8 y un bloque de diametro.
- dojutsu_victim_eyes: el Sharingan de tres tomoe y el ojo de la frente, uno al lado del otro, de nuestras propias texturas de ojos.
"""
import json
import math
import os

from PIL import Image

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../common/src/main/resources/assets/dojutsu/")
LADO = 48                      # celdas por lado
CUERPO, SOMBRA, BORDE = (200, 30, 30, 255), (122, 15, 15, 255), (16, 6, 6, 255)
ANILLO, CABEZA, COLA = 0.33, 0.125, math.radians(78)   # en bloques, y lo que ocupa la cola


def dentro(x, z, margen):
    """0 fuera, 1 dentro; la cabeza en el angulo 0 de su tercio y la cola hacia atras."""
    radio, angulo = math.hypot(x, z), math.atan2(z, x) % math.radians(120)
    detras = angulo
    cerca = min(angulo, math.radians(120) - angulo)
    if math.hypot(radio * math.cos(cerca) - ANILLO, radio * math.sin(cerca)) <= CABEZA + margen:
        return True
    if detras > COLA + margen / ANILLO:
        return False
    ancho = CABEZA * max(0.0, 1 - detras / COLA) ** 0.8
    return abs(radio - (ANILLO + (CABEZA - ancho) * 0.9)) <= ancho + margen


def tomoe():
    im = Image.new("RGBA", (LADO, LADO))
    for j in range(LADO):
        for i in range(LADO):
            x, z = (i + 0.5) / LADO - 0.5, (j + 0.5) / LADO - 0.5
            if dentro(x, z, -0.024):
                im.putpixel((i, j), SOMBRA if math.hypot(x, z) < ANILLO - 0.045 else CUERPO)
            elif dentro(x, z, 0.0):
                im.putpixel((i, j), BORDE)
    im.save(ASSETS + "textures/item/jutsu_3d/genjutsu_tomoe.png")
    paso, piezas = 16 / LADO, []
    for j in range(LADO):
        i = 0
        while i < LADO:
            if im.getpixel((i, j))[3] == 0:
                i += 1
                continue
            fin = i
            while fin < LADO and im.getpixel((fin, j))[3]:
                fin += 1
            caja = [i * paso, j * paso, fin * paso, (j + 1) * paso]
            borde = [round(c, 4) for c in ((i + 0.2) * paso, (j + 0.2) * paso, (i + 0.8) * paso, (j + 0.8) * paso)]
            caras = {"up": caja, "down": [caja[0], caja[3], caja[2], caja[1]], "north": borde, "south": borde, "west": borde, "east": borde}
            piezas.append({"name": "fila_%d" % len(piezas), "from": [round(caja[0], 4), 7.5, round(caja[1], 4)],
                           "to": [round(caja[2], 4), 8.5, round(caja[3], 4)], "shade": False,
                           "faces": {k: {"uv": [round(c, 4) for c in v], "texture": "#0"} for k, v in caras.items()}})
            i = fin
    ruta = "dojutsu:item/jutsu_3d/genjutsu_tomoe"
    with open(ASSETS + "models/item/jutsu_3d/genjutsu_tomoe.json", "w", encoding="utf-8", newline="\n") as f:
        json.dump({"textures": {"0": ruta, "particle": ruta}, "elements": piezas, "display": {}}, f, indent=1)
    print(len(piezas), "piezas")


def ojos():
    im = Image.new("RGBA", (64, 32))
    for k, nombre in enumerate(("sharingan_3", "rinne_sharingan")):
        im.paste(Image.open(ASSETS + "textures/eye/%s.png" % nombre).convert("RGBA").resize((32, 32), Image.NEAREST), (32 * k, 0))
    # en la carpeta de Minecraft, como el sombreador que la usa: sin NeoForge no la busca en otra
    im.save(ASSETS + "../minecraft/textures/effect/dojutsu_victim_eyes.png")


if __name__ == "__main__":
    tomoe()
    ojos()
