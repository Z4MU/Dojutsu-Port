"""Escribe djt526.json: las manos y los movimientos del Susanoo (DJT-526): agacharse, pasillos, techos y montar.

    py -3 tools/pruebas/djt526.py [palabras] && py -3 tools/pruebas/probar.py tools/pruebas/djt526.json --loader neoforge

Con palabras, solo las escenas cuyo nombre contenga alguna. Las paredes y los techos son de cristal para que se vea dentro. Con vista
"camara:" y nombre "andando_", el arnes hace andar al jugador; en las "agachando_" se agacha del tick 30 al 60.
"""
import json
import os
import sys

AQUI = os.path.dirname(os.path.abspath(__file__))
E = [json.load(open(os.path.join(AQUI, "djt390_dos.json"), encoding="utf-8"))["escenas"][0]]
SUELO = ["fill 100 199 0 140 206 40 air", "fill 100 207 0 140 212 40 air", "fill 100 197 0 140 198 40 dirt", "fill 100 199 0 140 199 40 grass_block"]
PULSA = "dojutsudojutsu cast susanoo"


def pulsa(*ticks):
    return ["@%d %s" % (t - d, o) for t in ticks for d, o in ((1, "dojutsudojutsu clearcd"), (0, PULSA))]


def escena(nombre, fotos, vista, ojo="itachi", etapa=2, z=8.5, yaw=0, pitch=0, suelo=(), comandos=()):
    E.append({"nombre": nombre, "vista": vista, "yaw": yaw, "pitch": pitch, "fotos": fotos, "comandos": [
        "VENTANA 1280 720 2", "dojutsudojutsu deactivate", "gamemode survival @s", "effect clear @s", "ride @s dismount",
        "execute in overworld run tp @s 120.5 200 %s %s %s" % (z, yaw, pitch), "time set day", "PANTALLA full", "CHAT HIDDEN", "kill @e[type=!player]",
        "clear @s", "effect give @s instant_health 1 5"] + SUELO + list(suelo) + [
        "dojutsudojutsu clearcd", "dojutsuchakra setmax 90000", "dojutsuchakra full", "dojutsudojutsu strain 0", "dojutsudojutsu use sharingan 216000",
        "@2 dojutsudojutsu activate mangekyo_" + ojo, "@2 dojutsudojutsu eternal true", "dojutsudojutsu susanoo level 2"]
        + pulsa(*(4, 8)[:etapa]) + list(comandos)})


FRENTE = "camara:120.5,202.4,14.6,180,3"
DIAGONAL = "camara:116.6,202.9,13.3,-141,8"
LADO = "camara:112.6,202.6,14.5,-90,6"
PASILLO = ["fill 119 200 12 119 202 18 glass", "fill 121 200 12 121 202 18 glass", "fill 119 203 12 121 203 18 glass"]
TECHO3 = ["fill 117 203 12 123 203 18 glass"]
TECHO2 = ["fill 117 202 12 123 202 18 glass"]
SUELTO = ["setblock 120 203 14 glass"]
LARGA = list(range(20, 100))
for ojo in ("itachi", "sasuke"):
    escena("manos_" + ojo, [44], "camara:120.9,201.9,11.6,-164,24", ojo=ojo)
    escena("lejos_" + ojo, [44], "camara:120.5,202.4,19.6,180,3", ojo=ojo)
# --- quieto en cada sitio
AQUI_PASILLO = [o.replace(" 12 ", " 5 ").replace(" 18 ", " 11 ") for o in PASILLO]
for etapa in (1, 2):
    escena("quieto%d_pasillo" % etapa, [48], FRENTE, etapa=etapa, suelo=AQUI_PASILLO)
    escena("quieto%d_techo3" % etapa, [48], DIAGONAL, etapa=etapa, suelo=[o.replace(" 12 ", " 5 ").replace(" 18 ", " 11 ") for o in TECHO3])
    escena("quieto%d_techo2" % etapa, [48], DIAGONAL, etapa=etapa, suelo=[o.replace(" 12 ", " 5 ").replace(" 18 ", " 11 ") for o in TECHO2])
escena("quieto2_pared", [48], FRENTE, suelo=["fill 122 200 4 122 204 12 glass"])
escena("agachando_frente", list(range(24, 80)), FRENTE)
escena("agachando_lado", list(range(24, 80)), DIAGONAL, ojo="sasuke")
CABALLO = ["summon horse 120.5 200 8.5 {Rotation:[0f,0f],Tame:1b,NoAI:1b,SaddleItem:{id:\"minecraft:saddle\",count:1},Variant:1}"]
for vista, donde in (("lado", "camara:126.6,202.6,8.5,90,4"), ("diagonal", DIAGONAL)):
    escena("monta_" + vista, list(range(24, 80)), donde, comandos=CABALLO + ["@30 ride @s mount @e[type=horse,limit=1]", "@60 ride @s dismount"])
# --- andando
escena("andando_pasillo_lado", LARGA, LADO, suelo=PASILLO)
escena("andando_techo3_lado", LARGA, LADO, suelo=TECHO3)
escena("andando_techo2_lado", LARGA, LADO, suelo=TECHO2)
escena("andando_suelto_lado", LARGA, LADO, suelo=SUELTO)
escena("andando_pasillo_frente", LARGA, "camara:120.5,202.4,24.5,180,4", suelo=PASILLO)
escena("andando_pasillo_espalda", LARGA, "espalda", pitch=8, suelo=PASILLO)
escena("andando_pasillo_dentro", LARGA, "primera", suelo=PASILLO)
escena("corriendo_nada", [55], "espalda", pitch=4, suelo=["fill 114 199 4 127 206 36 water"])
escena("planea_salta", [60], "espalda", z=-60.5, pitch=8, comandos=["item replace entity @s armor.chest with elytra", "@1 execute in overworld run tp @s 120.5 260 -60.5 0 8"])

if len(sys.argv) > 1:
    E = E[:1] + [e for e in E[1:] if any(p in e["nombre"] for p in sys.argv[1:])]
json.dump({"libres": [], "escenas": E}, open(os.path.join(AQUI, "djt526.json"), "w", encoding="utf-8"), indent=1)
print(len(E), "escenas")
