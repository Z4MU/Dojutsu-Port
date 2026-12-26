"""Escribe djt537.json: los seis Susanoo en malla nadando, vistos desde los pies, donde se veia un hueco (DJT-537), y de frente y de lado, que no cambian.

    py -3 tools/pruebas/djt537.py && py -3 tools/pruebas/probar.py tools/pruebas/djt537.json --loader neoforge
"""
import json
import os
import sys

sys.argv = sys.argv[:1]
import djt529 as b

PREP = b.E[0]
del b.E[1:]
AGUA = ["fill 114 190 4 127 199 36 water", "fill 113 190 3 128 190 37 stone"]
TODOS = [(ojo, nivel) for nivel in (3, 4) for ojo in ("itachi", "sasuke", "madara")]
for ojo, nivel in TODOS:
    b.escena("ver_%s_%d" % (ojo, nivel), [60], "camara:119.0,202.8,16.4,-170,4", ojo=ojo, nivel=nivel)
for ojo, nivel in TODOS:
    b.escena("corriendo_nada_%s_%d" % (ojo, nivel), [60], "espalda", ojo=ojo, nivel=nivel, sitio="120.5 194 8.5", pitch=4, suelo=AGUA)
json.dump({"libres": [], "escenas": [PREP] + b.E[1:]}, open(os.path.join(b.AQUI, "djt537.json"), "w", encoding="utf-8"), indent=1)
print(len(b.E) - 1, "escenas")
