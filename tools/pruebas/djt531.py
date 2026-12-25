"""Escribe djt531.json: el color del Susanoo de Itachi (DJT-531), con sus cuatro fases juntas y a la misma luz.

    py -3 tools/pruebas/djt531.py && py -3 tools/pruebas/probar.py tools/pruebas/djt531.json --loader neoforge
"""
import json
import os

import djt529 as b

PREP = b.E[0]
del b.E[1:]
LEJOS = "120.5,-40.5 122.5,-40.5 "  # SUSANOOS reparte los personajes por orden: el tercero es el de Itachi
for nombre, hora in (("dia", "day"), ("noche", "midnight")):
    b.escena("fases_" + nombre, [60], "camara:120.5,204.2,1.5,0,6", ["@4 dojutsudojutsu deactivate"]
             + ["@5 SUSANOOS %d %s%.1f,17.5" % (nivel, LEJOS, x) for nivel, x in ((1, 134.5), (2, 129.0), (3, 122.0), (4, 112.0))], hora=hora, sitio="120.5 200 -3.5")
SUBE = b.pulsa(8, 25, 46, 72, 122)
b.escena("medias", [11, 20, 29, 40, 52, 60, 80, 126], b.DIAGONAL, SUBE, nivel=4)
b.escena("dentro", [20, 40, 66, 95], "primera", SUBE, nivel=4)
for nivel in (5, 6):
    b.escena("nivel_%d" % nivel, [70], b.DIAGONAL, nivel=nivel)
b.escena("nivel_sasuke", [56], b.DIAGONAL, ojo="sasuke")
json.dump({"libres": [], "escenas": [PREP] + b.E[1:]}, open(os.path.join(b.AQUI, "djt531.json"), "w", encoding="utf-8"), indent=1)
print(len(b.E), "escenas")
