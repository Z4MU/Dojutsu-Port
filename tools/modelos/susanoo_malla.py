"""Saca de los .bbmodel del Susanoo del usuario las mallas y las texturas que carga el mod (DJT-529).

Los modelos de Minecraft no admiten cajas giradas en varios ejes, y estos tienen cientos: por eso van como malla propia. Los .bbmodel
no se cambian. Uso: py -3 tools/modelos/susanoo_malla.py
"""
import base64, hashlib, io, json, math, os, struct
import numpy as np
from PIL import Image

AQUI = os.path.dirname(os.path.abspath(__file__))
RECURSOS = os.path.join(AQUI, "../../common/src/main/resources/assets/dojutsu")
# archivo, nombre en el mod y alto en bloques, de los pies a la punta del pelo: ni las llamas ni las armas cuentan
MODELOS = [("susanoo_itachi", "itachi", 5.0), ("susanoo_blindado_armas", "itachi_armour", 6.0), ("susanoo_morado", "sasuke", 5.0),
           ("susanoo_morado_blindado_arco", "sasuke_armour", 6.0)]  # el del escudo es el mismo, con el otro modo a la vista: sobra convertirlo
MODELOS += [("susanoo_madara", "madara", 5.0), ("susanoo_madara_manto_v2", "madara_armour", 6.0), ("susanoo_shisui_ligero", "shisui", 5.0)]
# Todas las texturas van en una sola imagen, cada una en su sitio: cambiar de textura cuesta mas que los cubos
HOJA = (3072, 6592)
SITIOS = {"itachi_armour": (0, 0), "itachi": (2048, 0), "itachi_armour_flames": (2048, 1024), "itachi_flames": (2560, 1024),
          "sasuke": (0, 1280), "sasuke_flames": (2048, 1536), "sasuke_armour": (0, 2048), "sasuke_armour_flames": (2048, 2048),
          "madara": (0, 3840), "madara_flames": (2048, 2560), "madara_armour": (0, 4864), "madara_armour_flames": (2048, 3072),
          "shisui": (2048, 3280), "shisui_flames": (2560, 3072)}  # las del cuerpo solo ocupan la parte de arriba
# Su textura no cabe a lo ancho en lo que queda libre: se reparte de nuevo, cara a cara, en una columna de estos puntos. Asi la hoja no crece.
COLUMNA = {"shisui": 1024}
# El nivel 3 viene naranja; el usuario quiere todos los de Itachi del rojo anaranjado del 4 (DJT-531). Solo se gira el tono, en grados, de
# lo que no son los ojos: el brillo y la saturacion, que hacen el sombreado, se quedan. Su .bbmodel no se toca.
TONOS = {"itachi": ([0, 10, 26, 30, 50, 60], [0, 10, 15, 19, 24, 60])}
ARMAS = {"espada_totsuka": "arma_sup_der", "escudo_yata": "arma_sup_izq", "llama_arma": "arma_sup_izq",
         "llama_negra": "arma_sup_der", "espada_negra": "arma_inf_der", "escudo_arco": "arma_sup_izq",
         "taladro": "arma_sup_der", "modo_arco": "arma_sup_izq_arco", "modo_escudo": "arma_sup_izq_escudo"}  # los dos modos, vengan ocultos o no: el mod ensena uno
NEGRAS = ("arma_sup_der", "arma_inf_der")  # las de sasuke_armour: casi opacas y con el borde entero, o de noche no se verian
HUESO, BORDE, NEGRO = 165, 215, 245          # transparencia: es chakra, y dentro tiene que verse a quien lo lleva
# Por debajo es mas transparente, para ver a quien lo lleva (DJT-532): cuanto queda ahi del cuerpo, de sus costados
# y de los brazos, que de lado se suman; hasta que altura, y desde cual ya esta entero.
CLARO = {"itachi": (0.36, 0.17, 0.16, 2.0, 3.0), "itachi_armour": (0.38, 0.38, 0.2, 1.9, 3.3), "sasuke": (0.36, 0.17, 0.5, 2.0, 3.0),
         "sasuke_armour": (0.38, 0.38, 0.5, 1.9, 3.3), "madara": (0.36, 0.17, 0.4, 2.0, 3.0),
         "madara_armour": (0.38, 0.38, 0.5, 1.9, 3.3), "shisui": (0.36, 0.17, 0.4, 2.0, 3.0)}
MANOS = {"sasuke": 0.85, "sasuke_armour": 0.85, "madara": 0.85, "madara_armour": 0.85, "shisui": 0.85}     # lo menos que quedan las manos: las de abajo caen a los lados, y sin ellas parecerian sueltas
CUBOS_DE_LLAMA = 0.5         # los que rodean la cintura
# Con el cuerpo en el suelo, la punta de la espada negra se clavaba 0,6 bloques: el antebrazo sube estos grados, por el codo. Es solo postura.
SUBIDO = {("sasuke_armour", "antebrazo_inf_der"): 20, ("sasuke_armour", "arma_inf_der"): 20,
          ("shisui", "antebrazo_sup_der"): 14, ("shisui", "arma_sup_der"): 14}  # la lanza llegaba justo al suelo, y se clavaba al andar
# Los huesos de Madara, mas cerca del azul de su cuerpo para que no parezcan puestos encima (DJT-535): cuanto, y cuanto el esternon.
# Lo pidio el usuario; se hace aqui, y su .bbmodel no se toca.
AZUL, HUNDIDO, ESTERNON = (50, 70, 222), 0.45, 0.62
# Lo que no va sujeto a los brazos y se desvanece donde no cabe: las magatamas, los arcos altos y las chispas de encima
SUELTOS = ("magatamas", "colmillos", "chispas")
# De los cubos traseros de «tunica» que tapa el manto, los 56 que menos se ven desde fuera (como mucho, un 3 %): el usuario aprobo quitarlos
# para bajar a 1260 (DJT-536). Se saltan aqui, por el principio de su uuid, y la copia sigue identica.
FUERA = set("""
0acd8be1 0e8bec94 0fcf31ca 153e7c2a 15bd448f 18f135d2 1d87cec3 1eb20109 230d977e 46f5a1b4 49952399 4fd58dbe 535b6a43 53b97377
5685d624 616499c9 65dc9f50 66d22876 67ec326a 73c1cd2c 7691b06f 7a86f7a2 7f150524 7f1b103c 83c8cb28 842e7fc2 84768b8c 87ddaeb7
8cdb305f 907a70c3 92276658 923a7369 973f7986 988af3fb 9b2bd6c0 a2c68e45 a49636a2 a7e6529b ae97ba94 b0a844e5 b401ba85 b6246771
bfeaa155 c215a82a c6c80e2b c6f87718 ceaf4915 d86f40f6 e39639be e4ddf9b9 f237e45a f3b7a50d f5f554ed fa529ba3 fc891b4a fe3c9c8f
""".split())
RAYOS = 24


# Lo que apenas se nota tapa igual lo que tenga detras: nadando, desde los pies, el fondo del relleno del torso dejaba un hueco (DJT-537).
# Se saltan esos fondos si no llegan a esta opacidad, y todo lo que no se nota nada.
FONDO, INVISIBLE = 0.5, 0.02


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
        yield f["texture"], [q[0], q[3], q[2], q[1]]


def en_columna(d, puntos):
    """Reparte las caras de la primera textura en una columna, de la mas alta a la mas baja."""
    t = d["textures"][0]
    im = np.array(Image.open(io.BytesIO(base64.b64decode(t["source"].split(",")[1]))).convert("RGBA"))
    trozos = [(f, [int(round(v)) for v in f["uv"]]) for e in d["elements"] for f in e["faces"].values() if f.get("texture") == 0]
    nueva, x, y, fila = np.zeros((8192, puntos, 4), np.uint8), 0, 0, 0
    for f, (a, b, c, e) in sorted(trozos, key=lambda v: (v[1][1] - v[1][3], v[1][0] - v[1][2])):
        if x + c - a > puntos:
            x, y, fila = 0, y + fila + 1, 0
        nueva[y:y + e - b, x:x + c - a] = im[b:e, a:c]
        f["uv"] = [x, y, x + c - a, y + e - b]
        x, fila = x + c - a + 1, max(fila, e - b)
    salida = io.BytesIO()
    Image.fromarray(nueva[:y + fila]).save(salida, "PNG")
    t["source"] = "data:image/png;base64," + base64.b64encode(salida.getvalue()).decode()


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


def a_la_vista(q, cuales):
    """Que parte de cada cara se ve desde fuera, de 0 a 1: si no se ve ninguna, por dentro solo estorba."""
    guardado = os.path.join(AQUI, "../../build/susanoo_vista_%s.npy" % hashlib.sha1(q.tobytes() + cuales.tobytes()).hexdigest()[:16])
    if os.path.exists(guardado):  # tarda un minuto por modelo
        return np.load(guardado)
    i = np.arange(RAYOS) + 0.5
    y, g = i / RAYOS - 0.25, i * 2.399963
    rayos = np.stack([np.sqrt(1 - y * y) * np.cos(g), y, np.sqrt(1 - y * y) * np.sin(g)], 1).astype(np.float32)
    a, b, c = np.concatenate([q[:, [0, 1, 2]], q[:, [0, 2, 3]]]).transpose(1, 0, 2)
    e1, e2 = b - a, c - a
    n = np.cross(q[:, 1] - q[:, 0], q[:, 2] - q[:, 0])
    n /= np.linalg.norm(n, axis=1, keepdims=True) + 1e-12
    total, libres = np.zeros(len(q)), np.zeros(len(q))
    puntos = np.array([(0.25, 0.25, 0.25, 0.25)] + [np.roll((0.61, 0.13, 0.13, 0.13), v) for v in range(4)], np.float32)
    for d in rayos:
        h = np.cross(d, e2)
        det = (e1 * h).sum(1)
        ok = np.abs(det) > 1e-9
        a0, u1, u2, h0, det0 = a[ok], e1[ok], e2[ok], h[ok], det[ok]
        mira = cuales[n[cuales] @ d > 0.08]
        for punto in puntos:
            desde = np.einsum("k,nkj->nj", punto, q[mira]) + n[mira] * 0.004
            for z in range(0, len(mira), 200):
                s = desde[z:z + 200, None] - a0[None]
                u = (s * h0).sum(2) / det0
                w = np.cross(s, u1[None])
                v, t = w @ d / det0, (w * u2[None]).sum(2) / det0
                total[mira[z:z + 200]] += 1
                libres[mira[z:z + 200]] += ~((u >= 0) & (v >= 0) & (u + v <= 1) & (t > 1e-4)).any(1)
    vista = (libres / np.maximum(total, 1))[cuales]
    os.makedirs(os.path.dirname(guardado), exist_ok=True)
    np.save(guardado, vista)
    return vista


def suave(v, desde, hasta):
    t = np.clip((v - desde) / (hasta - desde), 0, 1)
    return t * t * (3 - 2 * t)


def opacidad(nombre, parte, q, manos, planos):
    """La de cada esquina, de 0 a 1. Las armas, las llamas, las manos y de la cintura para arriba, enteras."""
    todo = np.ones(q.shape[:2])
    if parte.startswith("arma_") or parte == "flotante":
        return todo
    cuerpo, costados, brazos, bajo, alto = CLARO[nombre]
    claro = 1 - suave(q[:, :, 1], bajo, alto)
    if parte == "llamas":
        return 1 - claro * np.where(planos, 0, 1 - CUBOS_DE_LLAMA)[:, None]
    n = np.cross(q[:, 1] - q[:, 0], q[:, 2] - q[:, 0])
    de_lado = suave(np.abs(n[:, 0]) / (np.linalg.norm(n, axis=1) + 1e-12), 0.4, 0.8)
    capa = cuerpo + (costados - cuerpo) * de_lado if parte == "cuerpo" else np.full(len(q), brazos)
    cuales = np.where(q[:, :, 1].min(1) < alto)[0]
    if len(cuales):
        capa[cuales] *= suave(a_la_vista(q.astype(np.float32), cuales), 0.0, 0.12)
    if parte != "cuerpo":
        claro *= 1 - suave(q[:, :, 2], 0.5, 1.3)  # las manos van por delante y no tapan a nadie
    return np.maximum(1 - claro * (1 - capa[:, None]), np.where(manos, MANOS.get(nombre, 0), 0)[:, None])


def convertir(archivo, nombre, alto):
    d = json.load(open(os.path.join(AQUI, archivo + ".bbmodel"), encoding="utf-8"))
    ancho = d["resolution"]["width"]
    if nombre in COLUMNA:
        en_columna(d, COLUMNA[nombre])
    cajas = {e["uuid"]: e for e in d["elements"]}
    grupos = {g["uuid"]: g for g in d.get("groups", [])}  # segun la version de Blockbench, o van dentro del arbol
    partes, ejes, huesos, quitados, capucha = {}, {}, [], [], []

    def recorrer(n, parte, es_mano=False):
        g = grupos.get(n["uuid"], n)
        es_mano = es_mano or g["name"].startswith("mano_")
        assert not any(g.get("rotation", [0])), "grupo girado: sin hacer"
        if g["name"] == "llamas":
            parte = "llamas"
        elif g["name"] in SUELTOS:
            parte = "flotante"
        elif g["name"] in ARMAS:
            parte = ARMAS[g["name"]]
        elif g["name"].startswith(("brazo_", "antebrazo_")):  # con un solo par, son los de arriba
            parte = g["name"]
            if parte.endswith("_inf"):
                parte = parte[:-4].replace("brazo_", "brazo_inf_")
            elif "_sup_" not in parte and "_inf_" not in parte:
                parte = parte.replace("brazo_", "brazo_sup_")
        ejes.setdefault(parte, g["origin"])
        for h in n["children"]:
            if isinstance(h, str) and nombre == "madara_armour" and h[:8] in FUERA:
                quitados.append(h)
            elif isinstance(h, str):
                if g["name"] == "capucha":
                    capucha.extend(p[1] for _, c in caras(cajas[h], ancho) for p, _ in c)
                if g["name"] == "huesos":
                    huesos.append(cajas[h])
                suya = parte
                if nombre == "shisui" and cajas[h]["name"].startswith("chispa_"):  # sueltas alrededor
                    suya = "flotante"
                    ejes.setdefault(suya, [0, 60, 0])
                elif nombre == "shisui" and cajas[h]["name"].startswith("base_llama_"):
                    suya = "llamas"
                elif nombre == "shisui" and cajas[h]["name"] == "union":  # cierra el antebrazo, que sin la lanza quedaria hueco
                    suya = "antebrazo_sup_der"
                partes.setdefault(suya, []).extend((t, c, es_mano) for t, c in caras(cajas[h], ancho))
            else:
                recorrer(h, parte, es_mano)

    recorrer(d["outliner"][0], "cuerpo")
    assert len(quitados) == (len(FUERA) if nombre == "madara_armour" else 0)
    son_llamas = [t["name"].startswith("llamas") for t in d["textures"]]
    partes["llamas"] += [(t, c[::-1], False) for t, c, _ in partes["llamas"] if son_llamas[t]]  # los planos se ven por los dos lados
    y = [p[1] for n, cs in partes.items() if n != "llamas" and not n.startswith("arma_") and n != "flotante" for _, c, _ in cs for p, _ in c]
    cima = max(capucha) if nombre == "madara_armour" else max(y)  # las puntas de su manto de fuego pasan de la capucha, y no cuentan
    k, suelo = alto / (cima - min(y)), min(y)
    en_juego = lambda p: (-p[0] * k, (p[1] - suelo) * k, -p[2] * k)  # el modelo mira al norte, y el juego lo quiere al sur

    medidas = {}
    for t, llama in zip(d["textures"], son_llamas):
        im = np.array(Image.open(io.BytesIO(base64.b64decode(t["source"].split(",")[1]))).convert("RGBA"))
        if not llama:
            r, g, b, a = [im[..., i].astype(int) for i in range(4)]
            ojos = (r > 220) & (g > 200) & (b < (165 if nombre == "shisui" else 150))
            if nombre == "madara":
                for e in huesos:
                    parte_hundida = ESTERNON if abs(e["from"][0] + e["to"][0]) < 8 and e["from"][2] < 0 else HUNDIDO
                    for f in e["faces"].values():
                        if f.get("texture") is not None:
                            u, v = [sorted((f["uv"][i], f["uv"][i + 2])) for i in (0, 1)]
                            trozo = im[int(v[0]):math.ceil(v[1]), int(u[0]):math.ceil(u[1])]
                            trozo[..., :3] = np.round(trozo[..., :3] * (1 - parte_hundida) + np.array(AZUL) * parte_hundida)
            borde = (r > 235) & (g > 190) & (b > 130) | (im[..., :3].max(2) < 110) & (b > r)  # claro en Itachi y morado oscuro en Sasuke
            if nombre.startswith("madara"):  # celeste
                borde = (r > 140) & (b > 200)
            if nombre == "shisui":  # verde agua
                borde = (g > 230) & (b > 180)
            if nombre in TONOS:
                girar_tono(im, ojos, TONOS[nombre])
            im[..., 3] = np.where(a == 0, 0, np.where(ojos, 255, np.where(borde, BORDE, HUESO)))
            for parte in NEGRAS if nombre == "sasuke_armour" else ():
                for t_cara, c, _ in partes[parte]:
                    if d["textures"][t_cara] is t:
                        u, v = [sorted(uv[i] * ancho for _, uv in c) for i in (0, 1)]
                        trozo = im[int(v[0]):math.ceil(v[3]), int(u[0]):math.ceil(u[3])]
                        trozo[..., 3] = np.where(trozo[..., 3] > 0, NEGRO, 0)
        x, y = SITIOS[nombre + ("_flames" if llama else "")]
        usado = im[..., 3] > 0
        im = im[:np.where(usado.any(1))[0].max() + 1]
        alto_hoja, ancho_hoja = im.shape[:2]
        assert not hoja[y:y + alto_hoja, x:x + ancho_hoja].any(), "dos texturas se pisan"
        hoja[y:y + alto_hoja, x:x + ancho_hoja] = im
        medidas[nombre + ("_flames" if llama else "")] = t["width"], t["height"]

    def en_hoja(uv, textura):
        return [(SITIOS[textura][i] + uv[i] * medidas[textura][i]) / HOJA[i] for i in (0, 1)]

    salida = io.BytesIO()
    salida.write(struct.pack(">i", len(partes)))
    for parte, cs in partes.items():
        letras = parte.encode()
        eje = np.array(en_juego(ejes[parte]))
        q = np.array([[en_juego(p) for p, _ in c] for _, c, _ in cs])
        if (nombre, parte) in SUBIDO:
            codo, m = np.array(en_juego(ejes[parte.replace("arma_", "antebrazo_")])), giro([-SUBIDO[nombre, parte], 0, 0])
            q, eje = (q - codo) @ m.T + codo, m @ (eje - codo) + codo
        notas_de_caras = opacidad(nombre, parte, q, np.array([m for _, _, m in cs]), np.array([son_llamas[t] for t, _, _ in cs]))
        se_ve = notas_de_caras.max(1) >= INVISIBLE
        if parte == "cuerpo":
            n = np.cross(q[:, 1] - q[:, 0], q[:, 3] - q[:, 0])  # hacia fuera, y su largo es lo que mide
            en_medio = (q[:, :, 0].min(1) < 0.05) & (q[:, :, 0].max(1) > -0.05)
            se_ve &= ~((n[:, 1] < -0.5) & en_medio & (notas_de_caras.max(1) < FONDO))
        cs, q, notas_de_caras = [c for c, si in zip(cs, se_ve) if si], q[se_ve], notas_de_caras[se_ve]
        salida.write(struct.pack(">H", len(letras)) + letras + struct.pack(">3fi", *eje, len(cs)))
        for (t, c, _), cara, notas in zip(cs, q, notas_de_caras):
            for (_, uv), p, nota in zip(c, cara, notas):
                salida.write(struct.pack(">6f", *p, *en_hoja(uv, nombre + ("_flames" if son_llamas[t] else "")), nota))
        q = q.reshape(-1, 3)
        print(nombre, parte, len(cs), "eje", np.round(eje, 2), q.min(0).round(2), q.max(0).round(2))
    os.makedirs(os.path.join(RECURSOS, "susanoo"), exist_ok=True)
    open(os.path.join(RECURSOS, "susanoo", nombre + ".mesh"), "wb").write(salida.getvalue())


hoja = np.zeros((HOJA[1], HOJA[0], 4), np.uint8)
for modelo in MODELOS:
    convertir(*modelo)
os.makedirs(os.path.join(RECURSOS, "textures/susanoo"), exist_ok=True)
Image.fromarray(hoja).save(os.path.join(RECURSOS, "textures/susanoo/guardians.png"), optimize=True)
