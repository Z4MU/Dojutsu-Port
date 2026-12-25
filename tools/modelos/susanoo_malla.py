"""Saca del .bbmodel del Susanoo del usuario la malla y las texturas que carga el mod (DJT-529).

Los modelos de Minecraft no admiten cajas giradas en varios ejes, y este tiene cientos: por eso va como malla propia. El .bbmodel no
se cambia. Uso: py -3 tools/modelos/susanoo_malla.py
"""
import base64, io, json, math, os, struct
import numpy as np
from PIL import Image

AQUI = os.path.dirname(os.path.abspath(__file__))
RECURSOS = os.path.join(AQUI, "../../common/src/main/resources/assets/dojutsu")
ALTO = 5.0                       # bloques, de los pies a la punta del pelo
BRAZOS = [a + "_" + b for a in ("sup", "inf") for b in ("der", "izq")]
HUESO, BORDE = 165, 215          # transparencia: es chakra, y dentro tiene que verse a quien lo lleva


def giro(r):
    x, y, z = [math.radians(v) for v in r]
    c, s = math.cos, math.sin
    return (np.array([[c(z), -s(z), 0], [s(z), c(z), 0], [0, 0, 1]]) @ np.array([[c(y), 0, s(y)], [0, 1, 0], [-s(y), 0, c(y)]])
            @ np.array([[1, 0, 0], [0, c(x), -s(x)], [0, s(x), c(x)]]))


def caras(e):
    a, b, i = np.array(e["from"], float), np.array(e["to"], float), e.get("inflate", 0)
    (x0, y0, z0), (x1, y1, z1) = a - i, b + i
    o, m = np.array(e.get("origin", [0, 0, 0]), float), giro(e.get("rotation", [0, 0, 0]))
    # arriba izquierda, arriba derecha, abajo derecha y abajo izquierda, vistas desde fuera
    lados = {"north": [(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)], "south": [(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)],
             "east": [(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)], "west": [(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)],
             "up": [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], "down": [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)]}
    for lado, f in e["faces"].items():
        if f.get("texture") is None:
            continue
        assert not f.get("rotation"), "cara con la textura girada: sin hacer"
        p = [m @ (np.array(q) - o) + o for q in lados[lado]]
        u0, v0, u1, v1 = [v / 1024 for v in f["uv"]]
        q = list(zip(p, [(u0, v0), (u1, v0), (u1, v1), (u0, v1)]))
        yield [q[0], q[3], q[2], q[1]]


d = json.load(open(os.path.join(AQUI, "susanoo_itachi.bbmodel"), encoding="utf-8"))
cajas = {e["uuid"]: e for e in d["elements"]}
grupos = {g["uuid"]: g for g in d["groups"]}
partes, ejes = {}, {}


def recorrer(n, parte):
    g = grupos[n["uuid"]]
    assert not any(g.get("rotation", [0])), "grupo girado: sin hacer"
    if g["name"] == "llamas" or g["name"].startswith(("brazo_", "antebrazo_")):
        parte = g["name"]
    ejes.setdefault(parte, g["origin"])
    for h in n["children"]:
        if isinstance(h, str):
            partes.setdefault(parte, []).extend(caras(cajas[h]))
        else:
            recorrer(h, parte)


recorrer(d["outliner"][0], "cuerpo")
partes["llamas"] += [c[::-1] for c in partes["llamas"]]  # se ven por los dos lados
y = [p[1] for n, cs in partes.items() if n != "llamas" for c in cs for p, _ in c]
k, suelo = ALTO / (max(y) - min(y)), min(y)
en_juego = lambda p: (-p[0] * k, (p[1] - suelo) * k, -p[2] * k)  # el modelo mira al norte, y el juego lo quiere al sur

salida = io.BytesIO()
salida.write(struct.pack(">i", len(partes)))
for nombre, cs in partes.items():
    letras = nombre.encode()
    salida.write(struct.pack(">H", len(letras)) + letras + struct.pack(">3fi", *en_juego(ejes[nombre]), len(cs)))
    for c in cs:
        for p, uv in c:
            salida.write(struct.pack(">5f", *en_juego(p), *uv))
    q = np.array([en_juego(p) for c in cs for p, _ in c])
    print(nombre, len(cs), "eje", np.round(en_juego(ejes[nombre]), 2), q.min(0).round(2), q.max(0).round(2))
os.makedirs(os.path.join(RECURSOS, "susanoo"), exist_ok=True)
open(os.path.join(RECURSOS, "susanoo/itachi.mesh"), "wb").write(salida.getvalue())

for t in d["textures"]:
    im = np.array(Image.open(io.BytesIO(base64.b64decode(t["source"].split(",")[1]))).convert("RGBA"))
    if t["name"] == "susanoo.png":
        r, g, b, a = [im[..., i].astype(int) for i in range(4)]
        ojos = (r > 220) & (g > 200) & (b < 150)
        borde = (r > 235) & (g > 190) & (b > 130)
        im[..., 3] = np.where(a == 0, 0, np.where(ojos, 255, np.where(borde, BORDE, HUESO)))
    nombre = {"susanoo.png": "itachi", "llamas.png": "itachi_flames"}[t["name"]]
    os.makedirs(os.path.join(RECURSOS, "textures/susanoo"), exist_ok=True)
    Image.fromarray(im).save(os.path.join(RECURSOS, "textures/susanoo", nombre + ".png"), optimize=True)
