"""Escribe djt530.json: el Susanoo de nivel 4 de Itachi (DJT-530), como djt529.py: como se ve, como sale del nivel 3, donde no cabe y lo que cuesta.

    py -3 tools/pruebas/djt530.py [palabras] && py -3 tools/pruebas/probar.py tools/pruebas/djt530.json --loader neoforge
    py -3 tools/pruebas/djt530.py dos_ && py -3 tools/pruebas/probar.py tools/pruebas/djt530.json --loader neoforge --dos

En las "fps_", el caso 4 sale sin parar del esqueleto; los demas son los de djt529.py.
"""
import json
import os
import sys

quiere, sys.argv = sys.argv[1:], sys.argv[:1]
import djt529 as b

PREP = b.E[0]
del b.E[1:]


def escena(nombre, fotos, vista, comandos=None, **mas):
    mas.setdefault("nivel", 4)
    b.escena(nombre, fotos, vista, comandos, **mas)


SUBE = b.pulsa(8, 25, 46, 72, 122)
for nombre, vista, hora in (("frente", b.FRENTE, "day"), ("lado", b.LADO, "day"), ("detras", b.DETRAS, "day"), ("cerca", b.CERCA, "day"), ("noche", b.FRENTE, "midnight")):
    escena("ver_" + nombre, [60], vista, hora=hora)
for nivel in (3, 6):
    escena("nivel_%d" % nivel, [70], b.DIAGONAL, nivel=nivel)
escena("medias", [70, 77, 82, 87, 95, 124, 127, 135], b.DIAGONAL, SUBE)
escena("medias_dentro", [77, 87, 95], "primera", SUBE)
for nombre, pitch in (("recto", 0), ("arriba", -40)):
    escena("dentro_" + nombre, [60], "primera", pitch=pitch)
escena("quieto_pasillo", [62], b.FRENTE, suelo=b.PASILLO)
for alto in (3, 5, 7):
    escena("quieto_techo%d" % alto, [62], b.DIAGONAL, suelo=["fill 115 20%d 5 125 20%d 11 glass" % (alto, alto)])
escena("quieto_pared_derecha", [62], b.FRENTE, suelo=["fill 118 200 4 118 207 12 glass"])
escena("quieto_pared_izquierda", [62], b.FRENTE, suelo=["fill 123 200 4 123 207 12 glass"])
escena("agachando_frente", list(range(30, 86)), b.FRENTE)
escena("video_sale", list(range(40, 140)), b.DIAGONAL, SUBE)
escena("andando_espalda", list(range(66, 126, 2)), "espalda", SUBE, pitch=10)
escena("andando_frente", list(range(66, 126, 2)), "frente", SUBE, pitch=4)
escena("andando_pasillo", list(range(20, 100)), "camara:112.6,202.6,14.5,-90,6", suelo=b.CORREDOR)
escena("corriendo_nada", [60], "espalda", sitio="120.5 194 8.5", pitch=4, suelo=["fill 114 190 4 127 199 36 water", "fill 113 190 3 128 190 37 stone"])
escena("dos_medias", [60, 77, 87, 100, 126], "primera", b.OTRO + b.listo("itachi", 4, b.testigo) + SUBE + b.pulsa(8, 25, 46, 72, 122, quien=b.testigo), pitch=-4)
for ronda in range(4):
    for i in range(3):
        caso = b.CASOS[(i + ronda) % 3] if ronda % 2 == 0 else b.CASOS[(ronda - i) % 3]
        escena("fps_etapa%d_ronda%d" % (caso, ronda), [205], "camara:121.7,203.5,5.5,0,8", ["SINTOPE", "@5 SUSANOOS %d %s" % (caso and 4, b.DIEZ)]
               + (b.FORMA if caso == 4 else []) + ["@%d FPS" % t for t in range(100, 201, 20)], sitio="120.5 200 4.5")

E = [PREP] + sorted(b.E[1:], key=lambda e: e["nombre"].startswith(("corriendo", "andando")))
if quiere:
    E = E[:1] + [e for e in E[1:] if e["nombre"].startswith(tuple(quiere))]
else:
    E = [e for e in E if not e["nombre"].startswith("dos_")]
json.dump({"libres": [], "escenas": E}, open(os.path.join(b.AQUI, "djt530.json"), "w", encoding="utf-8"), indent=1)
print(len(E), "escenas")
