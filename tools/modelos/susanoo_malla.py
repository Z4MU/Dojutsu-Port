"""Saca de los .bbmodel del Susanoo del usuario las mallas y las texturas que carga el mod (DJT-529).

Los modelos de Minecraft no admiten cajas giradas en varios ejes, y estos tienen cientos: por eso van como malla propia. Los .bbmodel
no se cambian. Uso: py -3 tools/modelos/susanoo_malla.py
"""
import base64, io, json, math, os, struct
import numpy as np
from PIL import Image

AQUI = os.path.dirname(os.path.abspath(__file__))
RECURSOS = os.path.join(AQUI, "../../common/src/main/resources/assets/dojutsu")
# archivo, nombre en el mod y alto en bloques, de los pies a la punta del pelo: ni las llamas ni las armas cuentan
MODELOS = [("susanoo_itachi", "itachi", 5.0), ("susanoo_blindado_armas", "itachi_armour", 6.0)]
# Las cuatro texturas van en una sola imagen, cada una en su sitio: cambiar de textura cuesta mas que los cubos
HOJA = (3072, 2048)
SITIOS = {"itachi_armour": (0, 0), "itachi": (2048, 0), "itachi_armour_flames": (2048, 1024), "itachi_flames": (2560, 1024)}
# El nivel 3 viene naranja; el usuario quiere todos los de Itachi del rojo anaranjado del 4 (DJT-531). Solo se gira el tono, en grados, de
# lo que no son los ojos: el brillo y la saturacion, que hacen el sombreado, se quedan. Su .bbmodel no se toca.
TONOS = {"itachi": ([0, 10, 26, 30, 50, 60], [0, 10, 15, 19, 24, 60])}
ARMAS = {"espada_totsuka": "arma_sup_der", "escudo_yata": "arma_sup_izq"}
HUESO, BORDE = 165, 215          # transparencia: es chakra, y dentro tiene que verse a quien lo lleva


def giro(r):
    x, y, z = [math.radians(v) for v in r]
    c, s = math.cos, math.sin
    return (np.array([[c(z), -s(z), 0], [s(z), c(z), 0], [0, 0, 1]]) @ np.array([[c(y), 0, s(y)], [0, 1, 0], [-s(y), 0, c(y)]])
            @ np.array([[1, 0, 0], [0, c(x), -s(x)], [0, s(x), c(x)]]))


def caras(e, ancho):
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
        u0, v0, u1, v1 = [v / ancho for v in f["uv"]]
        q = list(zip(p, [(u0, v0), (u1, v0), (u1, v1), (u0, v1)]))
        yield [q[0], q[3], q[2], q[1]]


def girar_tono(im, dejar, tonos):
    hsv = np.array(Image.fromarray(im[..., :3]).convert("RGB"), float) / 255
    alto, bajo = hsv.max(2), hsv.min(2)
    gris = np.maximum(alto - bajo, 1e-9)
    r, g, b = [hsv[..., i] for i in range(3)]
    tono = 60 * np.where(alto == r, (g - b) / gris % 6, np.where(alto == g, (b - r) / gris + 2, (r - g) / gris + 4))
    nuevo = np.interp(tono, *tonos)
    color = np.stack([alto, bajo + (alto - bajo) * nuevo / 60, bajo], 2)  # de 0 a 60 grados, el rojo manda y el azul es el menor
    cambia = (tono <= 60) & ~dejar
    im[..., :3] = np.where(cambia[..., None], np.round(color * 255), im[..., :3])


def convertir(archivo, nombre, alto):
    d = json.load(open(os.path.join(AQUI, archivo + ".bbmodel"), encoding="utf-8"))
    ancho = d["resolution"]["width"]
    cajas = {e["uuid"]: e for e in d["elements"]}
    grupos = {g["uuid"]: g for g in d["groups"]}
    partes, ejes = {}, {}

    def recorrer(n, parte):
        g = grupos[n["uuid"]]
        assert not any(g.get("rotation", [0])), "grupo girado: sin hacer"
        if g["name"] == "llamas":
            parte = "llamas"
        elif g["name"] in ARMAS:
            parte = ARMAS[g["name"]]
        elif g["name"].startswith(("brazo_", "antebrazo_")):  # con un solo par, son los de arriba
            parte = g["name"] if "_sup_" in g["name"] or "_inf_" in g["name"] else g["name"].replace("brazo_", "brazo_sup_")
        ejes.setdefault(parte, g["origin"])
        for h in n["children"]:
            if isinstance(h, str):
                partes.setdefault(parte, []).extend(caras(cajas[h], ancho))
            else:
                recorrer(h, parte)

    recorrer(d["outliner"][0], "cuerpo")
    partes["llamas"] += [c[::-1] for c in partes["llamas"]]  # se ven por los dos lados
    y = [p[1] for n, cs in partes.items() if n != "llamas" and not n.startswith("arma_") for c in cs for p, _ in c]
    k, suelo = alto / (max(y) - min(y)), min(y)
    en_juego = lambda p: (-p[0] * k, (p[1] - suelo) * k, -p[2] * k)  # el modelo mira al norte, y el juego lo quiere al sur

    medidas = {}
    for t in d["textures"]:
        im = np.array(Image.open(io.BytesIO(base64.b64decode(t["source"].split(",")[1]))).convert("RGBA"))
        son_llamas = t["name"].startswith("llamas")
        if not son_llamas:
            r, g, b, a = [im[..., i].astype(int) for i in range(4)]
            ojos = (r > 220) & (g > 200) & (b < 150)
            borde = (r > 235) & (g > 190) & (b > 130)
            if nombre in TONOS:
                girar_tono(im, ojos, TONOS[nombre])
            im[..., 3] = np.where(a == 0, 0, np.where(ojos, 255, np.where(borde, BORDE, HUESO)))
        x, y = SITIOS[nombre + ("_flames" if son_llamas else "")]
        hoja[y:y + im.shape[0], x:x + im.shape[1]] = im
        medidas[nombre + ("_flames" if son_llamas else "")] = im.shape[1], im.shape[0]

    def en_hoja(uv, textura):
        return [(SITIOS[textura][i] + uv[i] * medidas[textura][i]) / HOJA[i] for i in (0, 1)]

    salida = io.BytesIO()
    salida.write(struct.pack(">i", len(partes)))
    for parte, cs in partes.items():
        letras = parte.encode()
        salida.write(struct.pack(">H", len(letras)) + letras + struct.pack(">3fi", *en_juego(ejes[parte]), len(cs)))
        for c in cs:
            for p, uv in c:
                salida.write(struct.pack(">5f", *en_juego(p), *en_hoja(uv, nombre + ("_flames" if parte == "llamas" else ""))))
        q = np.array([en_juego(p) for c in cs for p, _ in c])
        print(nombre, parte, len(cs), "eje", np.round(en_juego(ejes[parte]), 2), q.min(0).round(2), q.max(0).round(2))
    os.makedirs(os.path.join(RECURSOS, "susanoo"), exist_ok=True)
    open(os.path.join(RECURSOS, "susanoo", nombre + ".mesh"), "wb").write(salida.getvalue())


hoja = np.zeros((HOJA[1], HOJA[0], 4), np.uint8)
for modelo in MODELOS:
    convertir(*modelo)
os.makedirs(os.path.join(RECURSOS, "textures/susanoo"), exist_ok=True)
Image.fromarray(hoja).save(os.path.join(RECURSOS, "textures/susanoo/itachi.png"), optimize=True)
