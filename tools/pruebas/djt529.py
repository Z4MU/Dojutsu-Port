"""Escribe djt529.json: el Susanoo de nivel 3 de Itachi (DJT-529): como se ve, como sale del esqueleto, como se mueve y lo que cuesta.

    py -3 tools/pruebas/djt529.py [palabras] && py -3 tools/pruebas/probar.py tools/pruebas/djt529.json --loader neoforge
    py -3 tools/pruebas/djt529.py dos_ && py -3 tools/pruebas/probar.py tools/pruebas/djt529.json --loader neoforge --dos
    py -3 tools/pruebas/djt527.py resumen <registro.txt>

Con palabras, solo las escenas cuyo nombre empiece por alguna. En las "fps_", el caso 0 es sin Susanoo, el 3 es ya
formado y el 4, saliendo sin parar del esqueleto; el 7 es quien juega sin Susanoo, el 8, con el suyo, y el 9, saliendo.
"""
import json
import os
import sys

AQUI = os.path.dirname(os.path.abspath(__file__))
E = [json.load(open(os.path.join(AQUI, "djt390_dos.json"), encoding="utf-8"))["escenas"][0]]
SUELO = ["fill 100 200 0 140 206 40 air", "fill 100 207 0 140 212 40 air", "fill 100 197 0 140 198 40 dirt", "fill 100 199 0 140 199 40 grass_block"]
PULSA = "dojutsudojutsu cast susanoo"


def testigo(orden):
    return "execute as Testigo at @s run " + orden


def pulsa(*ticks, quien=str):
    return ["@%d %s" % (t - d, quien(o)) for t in ticks for d, o in ((1, "dojutsudojutsu clearcd"), (0, PULSA))]


def listo(ojo, nivel, quien=str):
    return [quien(o) for o in ("dojutsudojutsu clearcd", "dojutsuchakra setmax 90000", "dojutsuchakra full", "dojutsudojutsu strain 0", "dojutsudojutsu use sharingan 216000")] + [
        "@2 " + quien("dojutsudojutsu activate mangekyo_" + ojo), "@2 " + quien("dojutsudojutsu eternal true"), quien("dojutsudojutsu susanoo level %d" % nivel)]


def escena(nombre, fotos, vista, comandos=None, ojo="itachi", nivel=3, hora="day", sitio="120.5 200 8.5", yaw=0, pitch=0, suelo=()):
    E.append({"nombre": nombre, "vista": vista, "yaw": yaw, "pitch": pitch, "fotos": fotos, "comandos": [
        "VENTANA 1280 720 2", "dojutsudojutsu deactivate", "gamemode survival @s", "effect clear @s", "ride @s dismount",
        "execute in overworld run tp @s %s %s %s" % (sitio, yaw, pitch), "time set " + hora, "PANTALLA full", "CHAT HIDDEN", "kill @e[type=!player]", "clear @s",
        "effect give @s instant_health 1 5"] + SUELO + list(suelo) + listo(ojo, nivel) + (pulsa(*range(4, 4 + 4 * nivel, 4)) if comandos is None else comandos)})


FRENTE, DIAGONAL, LADO, DETRAS = "camara:120.5,202.6,16.4,180,2", "camara:115.4,203.4,14.8,-141,8", "camara:112.2,202.6,8.5,-90,2", "camara:125.6,203.6,2.2,39,9"
CERCA = "camara:119.0,203.9,12.2,-158,2"
# --- como se ve
for nombre, vista in (("frente", FRENTE), ("diagonal", DIAGONAL), ("lado", LADO), ("detras", DETRAS), ("cerca", CERCA), ("lejos", "camara:120.5,203,30.5,180,3")):
    for hora in ("day", "midnight"):
        escena("ver_%s_%s" % (nombre, "dia" if hora == "day" else "noche"), [56], vista, hora=hora)
escena("ver_nieve", [56], FRENTE, suelo=["fill 100 199 0 140 199 40 snow_block"])
escena("ver_tarde", [56], DIAGONAL, hora="12700")
for nivel in (2, 4, 5, 6):
    escena("nivel_%d" % nivel, [70], DIAGONAL, nivel=nivel)
escena("nivel_sasuke", [56], DIAGONAL, ojo="sasuke")
# --- sale del esqueleto, y a medias
MEDIAS = [47, 51, 54, 57, 60, 63, 66, 69, 72, 91, 94, 97, 103]
for nombre, vista in (("fuera", DIAGONAL), ("frente", FRENTE), ("dentro", "primera")):
    escena("medias_" + nombre, MEDIAS, vista, pulsa(8, 25, 50, 90))
escena("medias_sube_antes", [12, 15, 18, 21, 24, 28, 34, 50], DIAGONAL, pulsa(8, 11, 14))  # sin esperar a las costillas ni al esqueleto
escena("medias_apaga", [56, 59, 61, 63, 66, 72], DIAGONAL, pulsa(8, 25, 50, 58))
escena("medias_apaga_dentro", [59, 61, 63, 66, 72], "primera", pulsa(8, 25, 50, 58))
escena("medias_sube_otra", [51, 60, 70, 78], DIAGONAL, pulsa(8, 25, 50, 60), nivel=4)  # subir al 4 no repite nada
# --- desde dentro
for nombre, pitch, hora in (("recto", 0, "day"), ("abajo", 45, "day"), ("arriba", -40, "day"), ("noche", 0, "midnight")):
    escena("dentro_" + nombre, [56], "primera", pitch=pitch, hora=hora)
# --- quieto en cada sitio
PASILLO = ["fill 119 200 5 119 202 11 glass", "fill 121 200 5 121 202 11 glass", "fill 119 203 5 121 203 11 glass"]
escena("quieto_pasillo", [58], FRENTE, suelo=PASILLO)
escena("quieto_techo3", [58], DIAGONAL, suelo=["fill 117 203 5 123 203 11 glass"])
escena("quieto_techo2", [58], DIAGONAL, suelo=["fill 117 202 5 123 202 11 glass"])
escena("quieto_pared_derecha", [58], FRENTE, suelo=["fill 118 200 4 118 205 12 glass"])
escena("quieto_pared_izquierda", [58], FRENTE, suelo=["fill 122 200 4 122 205 12 glass"])
for nombre, vista in (("frente", FRENTE), ("diagonal", DIAGONAL)):
    escena("agachando_" + nombre, list(range(24, 80)), vista)
CABALLO = ["summon horse 120.5 200 8.5 {Rotation:[0f,0f],Tame:1b,NoAI:1b,SaddleItem:{id:\"minecraft:saddle\",count:1},Variant:1}"]
escena("monta_diagonal", list(range(24, 80)), DIAGONAL, CABALLO + pulsa(4, 8, 12) + ["@30 ride @s mount @e[type=horse,limit=1]", "@60 ride @s dismount"])
# --- videos y movimiento
VIDEO = pulsa(10, 30, 56, 112)
escena("video_sale", list(range(6, 128)), DIAGONAL, VIDEO)
escena("video_frente", list(range(6, 128)), FRENTE, VIDEO)
escena("video_noche", list(range(6, 128)), DIAGONAL, VIDEO, hora="midnight")
escena("andando_espalda", list(range(30, 126)), "espalda", VIDEO, pitch=10)
escena("andando_frente", list(range(30, 126)), "frente", VIDEO, pitch=4)
escena("andando_dentro", list(range(30, 126)), "primera", VIDEO)
CORREDOR = ["fill 119 200 12 119 202 18 glass", "fill 121 200 12 121 202 18 glass", "fill 119 203 12 121 203 18 glass"]
escena("andando_pasillo", list(range(20, 100)), "camara:112.6,202.6,14.5,-90,6", suelo=CORREDOR)
escena("corriendo_nada", [40, 55], "espalda", sitio="120.5 194 8.5", pitch=4, suelo=["fill 114 190 4 127 199 36 water", "fill 113 190 3 128 190 37 stone"])
escena("planea_salta", [45, 60], "espalda", ["item replace entity @s armor.chest with elytra"] + pulsa(4, 8, 12), sitio="120.5 260 -60.5", pitch=8)
# --- dos jugadores
OTRO = ["execute in overworld run tp Testigo 120.5 200 17.5 180 0", testigo("dojutsudojutsu deactivate"), "effect clear Testigo"]
escena("dos_medias", [31, 54, 60, 66, 78, 94], "primera", OTRO + listo("itachi", 3, testigo) + pulsa(8, 25, 50, 90) + pulsa(8, 25, 50, 90, quien=testigo), pitch=-4)
escena("agachado_dos_entra_tarde", [28, 40, 240], "primera", OTRO + listo("itachi", 3, testigo) + pulsa(4, 8, 12) + pulsa(6, 10, 14, quien=testigo)
       + ["@30 ECHAR", "@36 execute store result score @s q run list"], pitch=-4)
# --- fotogramas por segundo
DIEZ = " ".join("%.1f,%.1f" % (110.5 + 5 * i + 2.5 * f, 17.5 + 6 * f) for f in (0, 1) for i in range(5))
CASOS = (0, 3, 4)
FORMA = ["@%d FORMAR" % t for t in range(40, 210, 19)]                   # vuelve a empezar justo antes de acabar
for ronda in range(4):
    for i in range(3):
        caso = CASOS[(i + ronda) % 3] if ronda % 2 == 0 else CASOS[(ronda - i) % 3]
        escena("fps_etapa%d_ronda%d" % (caso, ronda), [205], "camara:121.7,203.5,5.5,0,8", ["SINTOPE", "@5 SUSANOOS %d %s" % (3 if caso == 4 else caso, DIEZ)]
               + (FORMA if caso == 4 else []) + ["@%d FPS" % t for t in range(100, 201, 20)], sitio="120.5 200 4.5")
    for caso in ((7, 8, 9), (9, 8, 7))[ronda % 2]:
        escena("fps_etapa%d_ronda%d" % (caso, ronda), [205], "primera", ["SINTOPE"] + (pulsa(4, 8, 12) if caso > 7 else []) + (FORMA if caso == 9 else [])
               + ["@%d FPS" % t for t in range(100, 201, 20)], sitio="120.5 200 4.5")

# con camara fija se sigue andando tras una escena en la que se anda: las quietas, antes
E.sort(key=lambda e: e["nombre"].startswith(("corriendo", "planea", "andando")))
if len(sys.argv) > 1:
    E = E[:1] + [e for e in E[1:] if e["nombre"].startswith(tuple(sys.argv[1:])) or "dos_" in sys.argv[1:] and "dos_" in e["nombre"]]
else:
    E = [e for e in E if "dos_" not in e["nombre"]]
json.dump({"libres": [], "escenas": E}, open(os.path.join(AQUI, "djt529.json"), "w", encoding="utf-8"), indent=1)
print(len(E), "escenas")
