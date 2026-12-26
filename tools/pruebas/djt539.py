"""Escribe djt539.json: el propio Susanoo con la camara detras, que en Shisui y en la armadura de Madara se aclara junto a la mira (DJT-539).

    py -3 tools/pruebas/djt539.py [palabras] && py -3 tools/pruebas/probar.py tools/pruebas/djt539.json --loader neoforge
    py -3 tools/pruebas/djt539.py dos_ && py -3 tools/pruebas/probar.py tools/pruebas/djt539.json --loader neoforge --dos
"""
import json
import os
import sys

quiere, sys.argv = sys.argv[1:], sys.argv[:1]
import djt529 as b

PREP = b.E[0]
del b.E[1:]
CLAROS = (("shisui", 3), ("madara", 4))
OTROS = (("itachi", 3), ("itachi", 4), ("sasuke", 3), ("sasuke", 4), ("madara", 3))
for ojo, nivel in CLAROS:
    nombre = "%s_%d" % (ojo, nivel)
    for vista, pitch, hora in (("espalda", 10, "day"), ("espalda", 10, "midnight"), ("espalda", 45, "day"), ("espalda", -25, "day"), ("frente", 5, "day")):
        b.escena("ver_%s_%s_%d_%s" % (nombre, vista, pitch, hora), [60], vista, ojo=ojo, nivel=nivel, pitch=pitch, hora=hora)
for ojo, nivel in OTROS:
    b.escena("otros_%s_%d" % (ojo, nivel), [60], "espalda", ojo=ojo, nivel=nivel, pitch=10)
for ojo, nivel in CLAROS:
    GIRO = ["@%d execute at @s run tp @s ~ ~ ~ %d 10" % (t, 6 * (t - 60)) for t in range(61, 121)]
    b.escena("gira_%s_%d" % (ojo, nivel), list(range(56, 124)), "espalda", ojo=ojo, nivel=nivel, pitch=10,
             comandos=b.pulsa(*range(4, 4 + 4 * nivel, 4)) + GIRO)
    b.escena("andando_%s_%d" % (ojo, nivel), list(range(20, 130)), "espalda", b.pulsa(*range(8, 8 + 16 * nivel, 16)), ojo=ojo, nivel=nivel, pitch=10)
    # los dos con la camara detras: el testigo ve claro el suyo, y el otro, a su espalda y sin Susanoo, lo ve como siempre
    b.escena("dos_%s_%d" % (ojo, nivel), [60, 64], "espalda", ["execute in overworld run tp Testigo 120.5 200 15.5 0 10", b.testigo("dojutsudojutsu deactivate"),
             "effect clear Testigo"] + b.listo(ojo, nivel, b.testigo) + b.pulsa(*range(8, 8 + 8 * nivel, 8), quien=b.testigo), ojo=ojo, nivel=nivel, pitch=0)

E = sorted(b.E[1:], key=lambda e: e["nombre"].startswith("andando"))
E = [e for e in E if (e["nombre"].startswith(tuple(quiere)) if quiere else not e["nombre"].startswith("dos_"))]
json.dump({"libres": [], "escenas": [PREP] + E}, open(os.path.join(b.AQUI, "djt539.json"), "w", encoding="utf-8"), indent=1)
print(len(E), "escenas")
