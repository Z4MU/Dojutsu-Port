"""Escribe djt524.json: las costillas del Susanoo (DJT-524).

    py -3 tools/pruebas/djt524.py [palabras] && py -3 tools/pruebas/probar.py tools/pruebas/djt524.json --loader neoforge

Con palabras, solo las escenas cuyo nombre contenga alguna. "execute if ..." comprueba: si no se cumple, registro.txt dice
COMANDO FALLIDO.
"""
import json
import os
import sys

AQUI = os.path.dirname(os.path.abspath(__file__))
E = [json.load(open(os.path.join(AQUI, "djt390_dos.json"), encoding="utf-8"))["escenas"][0]]
SUELO = ["fill 100 190 0 140 202 40 air", "fill 100 203 0 140 215 40 air", "fill 100 197 0 140 198 40 dirt", "fill 100 199 0 140 199 40 grass_block"]
V = ["VENTANA 1280 720 2"]
PULSA = "dojutsudojutsu cast susanoo"
HAY = "execute if entity @e[type=dojutsu:jutsu_visual]"
NO_HAY = "execute unless entity @e[type=dojutsu:jutsu_visual]"
PROTEGE = "execute if entity @s[nbt={active_effects:[{id:'minecraft:resistance'}]}]"
NO_PROTEGE = PROTEGE.replace(" if ", " unless ")


def escena(nombre, comandos, fotos, ojo="itachi", vista="primera", hora="day", yaw=0, pitch=0, sitio="120.5 200 8.5", nivel=1):
    E.append({"nombre": nombre, "vista": vista, "yaw": yaw, "pitch": pitch, "fotos": fotos, "comandos": V + [
        "dojutsudojutsu deactivate", "gamemode survival @s", "effect clear @s", "execute in overworld run tp @s %s %s %s" % (sitio, yaw, pitch), "time set " + hora, "PANTALLA full", "CHAT HIDDEN",
        "kill @e[type=!player]", "clear @s", "effect give @s instant_health 1 5"] + SUELO + [
        "dojutsudojutsu clearcd", "dojutsuchakra setmax 90000", "dojutsuchakra full", "dojutsudojutsu strain 0", "dojutsudojutsu use sharingan 216000",
        "@2 dojutsudojutsu activate mangekyo_" + ojo, "dojutsudojutsu eternal true", "dojutsudojutsu susanoo level %d" % nivel] + comandos})


def apaga(t):
    return ["@%d dojutsudojutsu clearcd" % (t - 2), "@%d %s" % (t, PULSA)]


DE_LADO = "camara:117.4,201.9,11.6,-135,10"
# --- como se ve
for ojo in ("itachi", "sasuke", "madara", "indra", "shisui", "obito", "fugaku", "shin"):
    escena("color_" + ojo, ["@4 " + PULSA], [34], ojo=ojo, vista=DE_LADO)
escena("detras", ["@4 " + PULSA], [34], vista="camara:122.9,201.9,5.2,36,10")
for ojo in ("itachi", "sasuke", "shisui"):
    escena("noche_" + ojo, ["@4 " + PULSA], [34], ojo=ojo, vista=DE_LADO, hora="midnight")
escena("tiempo", ["@8 " + PULSA] + apaga(40), [9, 11, 13, 15, 17, 19, 41, 43, 45, 47, 49, 51], vista=DE_LADO)
# --- desde dentro
for nombre, pitch, hora, ojo in (("recto", 0, "day", "itachi"), ("abajo", 45, "day", "itachi"), ("arriba", -40, "day", "madara"), ("noche", 0, "midnight", "itachi")):
    escena("dentro_" + nombre, ["@4 " + PULSA], [34], ojo=ojo, pitch=pitch, hora=hora)
# --- que hace
escena("mide_apagar", ["@8 " + NO_PROTEGE, "@10 " + PULSA, "@12 " + HAY, "@12 " + PROTEGE] + apaga(40) + ["@44 " + HAY, "@46 " + NO_PROTEGE, "@60 " + NO_HAY], [30, 61], vista=DE_LADO)
escena("mide_sin_ojo", ["@10 " + PULSA, "@30 dojutsudojutsu deactivate", "@34 " + HAY, "@50 " + NO_HAY], [36], vista=DE_LADO)
escena("mide_invisible", ["@10 " + PULSA, "effect give @s invisibility 60 0 true"], [40], vista=DE_LADO)
escena("mide_seis", ["@10 " + PULSA, "@20 dojutsudojutsu clearcd", "@22 " + PULSA, "@30 dojutsudojutsu clearcd", "@32 " + PULSA, "@40 dojutsudojutsu clearcd", "@42 " + PULSA,
                     "@60 execute store result score @s q run execute if entity @e[type=dojutsu:jutsu_visual]", "@60 " + HAY], [30, 60], vista=DE_LADO, nivel=6)
escena("mide_perdido", ["@10 " + PULSA, "@30 kill @e[type=dojutsu:jutsu_visual]", "@34 " + HAY], [36], vista=DE_LADO)
# --- movimientos
escena("agachado_lado", ["@4 " + PULSA], [40], vista=DE_LADO)
escena("tumbado", ["@4 " + PULSA, "@20 fill 119 201 7 121 201 9 glass"], [50], vista=DE_LADO)
escena("montado", ["@4 " + PULSA, 'summon pig 120.5 200 8.5 {NoAI:1b,Tags:["v"]}', "@20 ride @s mount @e[tag=v,limit=1]"], [50], vista=DE_LADO)
escena("video_quieto", ["@10 " + PULSA] + apaga(50), list(range(4, 70)), vista=DE_LADO)
# --- videos: una foto por tick
VIDEO = ["@14 " + PULSA] + apaga(84)
escena("andando_espalda", VIDEO, list(range(6, 104)), vista="espalda", pitch=12)
escena("andando_frente", VIDEO, list(range(6, 104)), vista="frente", pitch=8, ojo="madara")
escena("andando_dentro", VIDEO, list(range(6, 104)))
# --- lo ultimo, que acaba en la pantalla de muerte
escena("mide_y_dimension", ["@4 " + PULSA, "@20 execute in the_nether run tp @s 0.5 100 0.5", "@60 execute in the_nether run execute if entity @e[type=dojutsu:jutsu_visual,distance=0..]",
                          "@60 execute in overworld run execute unless entity @e[type=dojutsu:jutsu_visual,distance=0..]"], [60], vista="espalda", pitch=10)
escena("mide_z_muerte", ["gamerule doImmediateRespawn true", "gamerule keepInventory true", "@4 " + PULSA, "@30 kill @s", "@32 " + NO_HAY, "@70 " + NO_HAY, "@70 " + NO_PROTEGE, "@80 ESTADO tras_morir"], [29, 33, 80], vista="espalda", pitch=10)

if len(sys.argv) > 1:
    E = E[:1] + [e for e in E[1:] if any(p in e["nombre"] for p in sys.argv[1:])]
json.dump({"libres": [], "escenas": E}, open(os.path.join(AQUI, "djt524.json"), "w", encoding="utf-8"), indent=1)
print(len(E), "escenas")
