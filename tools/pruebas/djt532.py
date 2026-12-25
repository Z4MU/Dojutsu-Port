"""Escribe djt532.json: quien lleva el Susanoo se ve a traves de la parte de abajo (DJT-532). Con --dos, el otro jugador lo lleva y se mira de frente.

    py -3 tools/pruebas/djt532.py [palabras] && py -3 tools/pruebas/probar.py tools/pruebas/djt532.json --loader neoforge
"""
import json
import os
import sys

quiere, sys.argv = sys.argv[1:], sys.argv[:1]
import djt529 as b

PREP = b.E[0]
del b.E[1:]
FRENTE, LADO = "camara:120.5,202.2,15.4,180,4", "camara:113.4,202.2,8.5,-90,4"
for nivel in (3, 4):
    for nombre, vista in (("frente", FRENTE), ("lado", LADO), ("detras", b.DETRAS), ("cerca", "camara:117.6,202.0,12.6,-145,4")):
        for hora in ("dia", "noche"):
            b.escena("ver%d_%s_%s" % (nivel, nombre, hora), [64], vista, nivel=nivel, hora="day" if hora == "dia" else "midnight")
LEJOS = "120.5,-40.5 122.5,-40.5 "  # SUSANOOS reparte los personajes por orden: el tercero es el de Itachi
for nombre, hora in (("dia", "day"), ("noche", "midnight")):
    b.escena("fases_" + nombre, [60], "camara:120.5,204.2,1.5,0,6", ["@4 dojutsudojutsu deactivate"]
             + ["@5 SUSANOOS %d %s%.1f,17.5" % (nivel, LEJOS, x) for nivel, x in ((1, 134.5), (2, 129.0), (3, 122.0), (4, 112.0))], hora=hora, sitio="120.5 200 -3.5")
SUBE = b.pulsa(8, 25, 46, 72, 122)
b.escena("medias", [20, 40, 52, 60, 77, 82, 87, 95, 126], b.DIAGONAL, SUBE, nivel=4)
b.escena("dentro", [40, 66, 95], "primera", SUBE, nivel=4)
b.escena("agachando_frente", [30, 58, 80], FRENTE, nivel=4)
for nivel in (3, 4):
    b.escena("dos_%d" % nivel, [70], "primera", b.OTRO + b.listo("itachi", nivel, b.testigo) + b.pulsa(*range(4, 4 + 4 * nivel, 4), quien=b.testigo), pitch=-2)
E = [e for e in b.E[1:] if (e["nombre"].startswith(tuple(quiere)) if quiere else not e["nombre"].startswith("dos_"))]
json.dump({"libres": [], "escenas": [PREP] + E}, open(os.path.join(b.AQUI, "djt532.json"), "w", encoding="utf-8"), indent=1)
print(len(E), "escenas")
