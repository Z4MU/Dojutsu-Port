"""Escribe djt527.json: diez Susanoos a la vez, los fotogramas por segundo y los limites de distancia (DJT-527).

    py -3 tools/pruebas/djt527.py [palabras] && py -3 tools/pruebas/probar.py tools/pruebas/djt527.json --loader neoforge
    py -3 tools/pruebas/djt527.py resumen <registro.txt>

Los llevan diez criaturas quietas; en el caso 0 estan las mismas, sin Susanoo. Cada medida son los fotogramas de diez segundos
seguidos, tras cuatro de espera; los casos se alternan para que un cambio del ordenador no caiga siempre en el mismo.
"""
import json
import os
import re
import sys

AQUI = os.path.dirname(os.path.abspath(__file__))
if sys.argv[1:2] == ["resumen"]:
    veces = {}
    for caso, ronda, fps in re.findall(r"FPS fps_etapa(\d)_ronda(\d) (\d+)", open(sys.argv[2], encoding="utf-8", errors="replace").read()):
        veces.setdefault(caso, {}).setdefault(ronda, []).append(int(fps))
    medias = {c: [sum(v) / len(v) for _, v in sorted(r.items())] for c, r in veces.items()}
    for c, m in sorted(medias.items()):
        base = medias.get("7" if c > "6" else "0")
        sin = sum(base) / len(base)
        media = sum(m) / len(m)
        print("etapa %s: rondas %s | media %.1f | %+.2f %% | %.3f ms por fotograma" % (c, " ".join("%.0f" % x for x in m), media, 100 * (media / sin - 1), 1000 / media))
    sys.exit()

E = [json.load(open(os.path.join(AQUI, "djt390_dos.json"), encoding="utf-8"))["escenas"][0]]
SUELO = ["fill 100 199 0 140 206 40 air", "fill 100 207 0 140 212 40 air", "fill 100 197 0 140 198 40 dirt", "fill 100 199 0 140 199 40 grass_block"]


def escena(nombre, comandos, fotos, vista="primera", sitio="120.5 200 4.5", pitch=0):
    E.append({"nombre": nombre, "vista": vista, "yaw": 0, "pitch": pitch, "fotos": fotos, "comandos": [
        "VENTANA 1280 720 2", "SINTOPE", "dojutsudojutsu deactivate", "gamemode creative @s", "effect clear @s", "execute in overworld run tp @s %s 0 %d" % (sitio, pitch),
        "time set day", "PANTALLA full", "CHAT HIDDEN", "kill @e[type=!player]", "clear @s"] + SUELO + comandos})


DIEZ = " ".join("%.1f,%.1f" % (110.5 + 5 * i + 2.5 * f, 17.5 + 6 * f) for f in (0, 1) for i in range(5))
CAMARA = "camara:121.7,203.5,5.5,0,8"
CASOS = (0, 1, 2, 6)
for ronda in range(4):
    for i in range(4):
        etapa = CASOS[(i + ronda) % 4] if ronda % 2 == 0 else CASOS[(ronda - i) % 4]
        escena("fps_etapa%d_ronda%d" % (etapa, ronda), ["@5 SUSANOOS %d %s" % (etapa, DIEZ)] + ["@%d FPS" % t for t in range(100, 300, 20)], [282], vista=CAMARA)
# --- el propio: 7, sin encender; 8, costillas y 9, esqueleto en primera persona
PROPIO = ["dojutsudojutsu clearcd", "dojutsuchakra setmax 90000", "dojutsuchakra full", "dojutsudojutsu strain 0", "dojutsudojutsu use sharingan 216000",
          "@2 dojutsudojutsu activate mangekyo_itachi", "@2 dojutsudojutsu eternal true", "dojutsudojutsu susanoo level 2"]
for ronda in range(4):
    for caso in ((7, 8, 9), (9, 8, 7))[ronda % 2]:
        escena("fps_etapa%d_ronda%d" % (caso, ronda), PROPIO + ["@%d %s" % (4 + 4 * i, o) for i in range(caso - 7) for o in ("dojutsudojutsu clearcd", "dojutsudojutsu cast susanoo")]
               + ["@%d FPS" % t for t in range(100, 220, 20)], [202])
# --- limites, desde los ojos de quien juega
for lejos in (31, 33, 95, 97):
    escena("limite_%d" % lejos, ["@5 SUSANOOS 2 120.5,%.1f" % (4.5 + lejos)], [60], pitch=0)
escena("limite_ocho", ["@5 SUSANOOS 2 " + " ".join("%.1f,%.1f" % (120.5 + (i - 4.5) * 3.4, 18.5 + i * 0.6) for i in range(10))], [60], vista="camara:120.5,203,2.5,0,4")

if len(sys.argv) > 1:
    E = E[:1] + [e for e in E[1:] if any(p in e["nombre"] for p in sys.argv[1:])]
json.dump({"libres": [], "escenas": E}, open(os.path.join(AQUI, "djt527.json"), "w", encoding="utf-8"), indent=1)
print(len(E), "escenas")
