"""Escribe djt528.json: diez Susanoos formandose sin parar, y el propio, en fotogramas por segundo (DJT-528).

    py -3 tools/pruebas/djt528.py [palabras] && py -3 tools/pruebas/probar.py tools/pruebas/djt528.json --loader neoforge
    py -3 tools/pruebas/djt527.py resumen <registro.txt>

Son las escenas de djt527.py, en cuatro rondas, volviendo a empezar a formarse justo antes de acabar.
"""
import json
import os
import re
import subprocess
import sys

AQUI = os.path.dirname(os.path.abspath(__file__))
subprocess.run([sys.executable, os.path.join(AQUI, "djt527.py")], check=True, stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL)
TODAS = json.load(open(os.path.join(AQUI, "djt527.json"), encoding="utf-8"))["escenas"]
E = TODAS[:1]
for escena in TODAS[1:]:
    caso = re.match(r"fps_etapa(\d)_ronda(\d)$", escena["nombre"])
    if not caso:
        continue
    escena["comandos"] = [c for c in escena["comandos"] if not (c.endswith(" FPS") and int(c[1:].split()[0]) > 200)]
    if caso[1] not in "07":
        escena["comandos"] += ["@%d FORMAR" % t for t in range(40, 210, 10 if caso[1] in "18" else 19)]
    escena["fotos"] = [205]
    E.append(escena)
if len(sys.argv) > 1:
    E = E[:1] + [e for e in E[1:] if any(p in e["nombre"] for p in sys.argv[1:])]
json.dump({"libres": [], "escenas": E}, open(os.path.join(AQUI, "djt528.json"), "w", encoding="utf-8"), indent=1)
print(len(E), "escenas")
