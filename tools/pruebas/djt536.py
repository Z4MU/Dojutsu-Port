"""Escribe djt536.json: el Susanoo de nivel 4 de Madara (DJT-536): como se ve, los ojos vistos desde el suelo, sus cuatro fases juntas, donde no cabe y lo que cuesta.

    py -3 tools/pruebas/djt536.py [palabras] && py -3 tools/pruebas/probar.py tools/pruebas/djt536.json --loader neoforge
    py -3 tools/pruebas/djt536.py dos_ && py -3 tools/pruebas/probar.py tools/pruebas/djt536.json --loader neoforge --dos
"""
import json
import os
import sys

quiere, sys.argv = sys.argv[1:], sys.argv[:1]
import djt529 as b

PREP = b.E[0]
del b.E[1:]
FRENTE, LADO = "camara:121.5,202.8,17.4,180,4", "camara:111.4,202.8,8.5,-90,4"


def escena(nombre, fotos, vista, comandos=None, **mas):
    mas.setdefault("nivel", 4)
    b.escena(nombre, fotos, vista, comandos, ojo="madara", **mas)


for nombre, vista in (("frente", FRENTE), ("lado", LADO), ("detras", b.DETRAS), ("cerca", "camara:117.0,202.4,14.0,-147,4")):
    for hora in ("dia", "noche"):
        escena("ver_%s_%s" % (nombre, hora), [60], vista, hora="day" if hora == "dia" else "midnight")
for nombre, hora in (("dia", "day"), ("noche", "midnight")):
    escena("fases_" + nombre, [60], "camara:120.5,204.2,1.5,0,6", ["@4 dojutsudojutsu deactivate"]
           + ["@5 SUSANOOS %d:madara %.1f,17.5" % (nivel, x) for nivel, x in ((1, 131.0), (2, 126.0), (3, 119.5), (4, 110.0))], hora=hora, sitio="120.5 200 -3.5")
escena("ver_ojos_desde_el_suelo", [60], "camara:120.5,201.6,17.5,180,-10")
escena("ver_espalda", [60], "camara:120.5,203.0,-1.5,0,4")
escena("nivel_6", [70], b.DIAGONAL, nivel=6)
SUBE = b.pulsa(8, 25, 46, 72, 122)
escena("medias", [70, 77, 82, 87, 95, 124, 127, 135], b.DIAGONAL, SUBE)
escena("dentro", [77, 87, 95], "primera", SUBE)
escena("quieto_pasillo", [62], b.FRENTE, suelo=b.PASILLO)
for alto in (3, 5, 7, 9):
    escena("quieto_techo%d" % alto, [62], b.DIAGONAL, suelo=["fill 115 20%d 5 125 20%d 11 glass" % (alto, alto)])
escena("quieto_pared_derecha", [62], b.FRENTE, suelo=["fill 118 200 4 118 207 12 glass"])
escena("quieto_pared_izquierda", [62], b.FRENTE, suelo=["fill 123 200 4 123 207 12 glass"])
escena("agachando_formado", list(range(54, 122)), FRENTE)
escena("agachando_lado", [58], LADO)
escena("agachando_noche", [58], FRENTE, hora="midnight")
escena("video_sale", list(range(40, 140)), b.DIAGONAL, SUBE)
escena("andando_espalda", list(range(66, 126)), "espalda", SUBE, pitch=10)
escena("andando_pasillo", list(range(20, 100)), "camara:112.6,202.6,14.5,-90,6", suelo=b.CORREDOR)
escena("corriendo_nada", [60], "espalda", sitio="120.5 194 8.5", pitch=4, suelo=["fill 114 190 4 127 199 36 water", "fill 113 190 3 128 190 37 stone"])
b.escena("dos_medias", [60, 77, 87, 100, 126], "primera", b.OTRO + b.listo("madara", 4, b.testigo) + SUBE + b.pulsa(8, 25, 46, 72, 122, quien=b.testigo), ojo="madara", nivel=4, pitch=-4)
for ronda in range(4):
    for i in range(3):
        caso = b.CASOS[(i + ronda) % 3] if ronda % 2 == 0 else b.CASOS[(ronda - i) % 3]
        b.escena("fps_etapa%d_ronda%d" % (caso, ronda), [205], "camara:121.7,203.5,5.5,0,8", ["SINTOPE", "@5 SUSANOOS %d:madara %s" % (caso and 4, b.DIEZ)]
                 + (b.FORMA if caso == 4 else []) + ["@%d FPS" % t for t in range(100, 201, 20)], sitio="120.5 200 4.5")

E = sorted(b.E[1:], key=lambda e: e["nombre"].startswith(("corriendo", "andando")))
E = [e for e in E if (e["nombre"].startswith(tuple(quiere)) if quiere else not e["nombre"].startswith("dos_"))]
json.dump({"libres": [], "escenas": [PREP] + E}, open(os.path.join(b.AQUI, "djt536.json"), "w", encoding="utf-8"), indent=1)
print(len(E), "escenas")
