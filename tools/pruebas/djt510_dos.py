"""Escribe djt510_dos.json: la tanda corta (DJT-510 a DJT-520).

    py -3 tools/pruebas/djt510_dos.py [palabras] && py -3 tools/pruebas/probar.py tools/pruebas/djt510_dos.json --loader neoforge --dos

Con palabras, solo las escenas cuyo nombre contenga alguna. "execute if ..." comprueba: si no se cumple, registro.txt dice
COMANDO FALLIDO. ESTADO y TRAZA dan vida, sitio, chakra y fatiga.
"""
import json
import os
import sys

AQUI = os.path.dirname(os.path.abspath(__file__))
E = [json.load(open(os.path.join(AQUI, "djt390_dos.json"), encoding="utf-8"))["escenas"][0]]
SUELO = ["fill 100 190 0 140 202 40 air", "fill 100 203 0 140 215 40 air", "fill 100 197 0 140 198 40 dirt", "fill 100 199 0 140 199 40 grass_block"]


def testigo(orden):
    return "execute as Testigo at @s run " + orden


def listo(quien, ojo):
    return [quien(o) for o in ("dojutsudojutsu clearcd", "dojutsuchakra setmax 90000", "dojutsuchakra full", "dojutsudojutsu strain 0",
                               "dojutsudojutsu use sharingan 216000", "dojutsudojutsu activate " + ojo)]


def escena(nombre, comandos, fotos, yo="120.5 200 8.5 0 0", otro="103.5 200 2.5 0 0", vista="primera", hora="day", yaw=0, pitch=0, ojo="rinnegan"):
    E.append({"nombre": nombre, "vista": vista, "yaw": yaw, "pitch": pitch, "fotos": fotos, "comandos": [
        "gamemode survival @a", "effect clear @a", "execute in overworld run tp @s " + yo, "execute in overworld run tp Testigo " + otro, "time set " + hora,
        "PANTALLA full", "CHAT HIDDEN", "kill @e[type=!player]", "clear @a", "effect give @a instant_health 1 5"] + SUELO + listo(str, ojo) + comandos})


def lanza(que):
    return "dojutsudojutsu cast " + que


def bicho(x, z, tipo="pig", vida=300, mas=""):
    return 'summon %s %s 200 %s {NoAI:1b,Tags:["v"],Health:%df,attributes:[{id:"generic.max_health",base:%d}]%s}' % (tipo, x, z, vida, vida, mas)


LADO = "camara:112.5,203,16.5,-90,12"

# --- DJT-510 y 511
escena("vict_cuchillas", [bicho(120.5, 18.5), "@10 " + lanza("chakra_blades"), "@80 ESTADO final"], [14, 25, 40, 56, 81], vista=LADO, ojo="mangekyo_shin")
escena("cuchillas_ojos", ["@10 " + lanza("chakra_blades")], [12, 20, 40], ojo="mangekyo_shin")
escena("vict_asura_cerca", [bicho(120.5, 12.7), "@10 " + lanza("asura_path"), "@40 ESTADO los_cinco_8"], [12, 14, 41], pitch=12)
escena("vict_asura_lejos", [bicho(120.5, 28.5), "@10 " + lanza("asura_path"), "@40 ESTADO uno_1_6"], [12, 14, 17, 41], pitch=3.4)
escena("asura_lado", ["@10 " + lanza("asura_path")], [12, 14, 16], vista="camara:120.5,209,16.5,0,90")
# --- DJT-512
MURO = "fill 112 200 26 128 206 26 stone"
escena("vict_receptor", [MURO, bicho(120.5, 14.5), bicho(122.5, 19.5), bicho(125.5, 19.5), bicho(119.5, 22.5, "zombie", 100, ',ArmorItems:[{},{},{},{id:"stone",count:1}]'),
                         "@10 " + lanza("black_receiver"), "@12 ESTADO cobrado", "@60 ESTADO final"], [16, 24, 50, 140, 175], vista="camara:113.5,203,17.5,-65,12")
escena("receptor_ojos", [MURO, "@10 " + lanza("black_receiver")], [12, 16, 24, 50], pitch=3)
escena("receptor_suelo", ["@10 " + lanza("black_receiver")], [50], pitch=35)
# --- DJT-513
LOBO = "execute if entity @e[type=wolf,tag=dojutsu.animal_path,distance=..10]"
escena("vict_lobo", ["@10 " + lanza("animal_path"), "@15 " + LOBO, "@15 data get entity @e[type=wolf,limit=1] Owner", "@15 ESTADO cobra_300", "@20 dojutsudojutsu clearcd",
                     "@22 " + lanza("animal_path"), "@30 ESTADO no_cobra_otra_vez", "@30 execute if entity @e[type=wolf,limit=2]"], [12, 16, 31], vista="camara:117.5,201.8,12.5,-143,15")
# --- DJT-514
escena("vict_humano", [bicho(121.9, 10.6), "@8 ESTADO antes", "@10 " + lanza("human_path"), "@12 ESTADO solo_a_uno"], [12, 15, 19, 24, 30], otro="120.5 200 10.7 180 0", vista="camara:117,201.6,9.6,-90,5")
escena("vict_humano_ojos", [bicho(120.5, 10.9), "@10 " + lanza("human_path"), "@20 ESTADO quita_192"], [12, 16, 22, 30], pitch=25)
escena("vict_humano_nadie", [bicho(120.5, 13.5), "@10 " + lanza("human_path"), "@20 ESTADO no_cobra"], [21], pitch=10)
escena("vict_humano_creativo", ["gamemode creative Testigo", "@10 " + lanza("human_path"), "@20 ESTADO no_cobra"], [21], otro="120.5 200 10.7 180 0")
# --- DJT-515
MAL = ["dojutsudojutsu strain 60", "@4 damage @s 12 magic", "effect give @s poison 60 0", "effect give @s slowness 60 1", "effect give @s speed 60 0"]
escena("vict_naraka", MAL + ["@8 ESTADO antes", "@10 " + lanza("naraka_path"), "@60 ESTADO curado", "@60 execute if entity @s[nbt={active_effects:[{id:'minecraft:speed'}]}]",
                             "@60 execute unless entity @s[nbt={active_effects:[{id:'minecraft:poison'}]}]", "@60 execute unless entity @s[nbt={active_effects:[{id:'minecraft:slowness'}]}]"],
       [14, 27, 30, 33, 45, 57, 60, 63, 67, 84])
escena("naraka_lado", ["@10 " + lanza("naraka_path")], [18, 27, 30, 33, 45, 57, 60, 63, 67, 74], vista="camara:127.5,202.5,10,97,2")
escena("naraka_noche_muro", ["fill 112 200 12 128 208 12 stone", "@10 " + lanza("naraka_path")], [35], hora="midnight")
# --- DJT-516 y 517. Quien juega lleva el ojo; el testigo, no: mira lo mismo y no ve nada
CORRAL = [bicho(118.5, 18.5), bicho(120.5, 18.5, "zombie", 20, ',ArmorItems:[{},{},{},{id:"stone",count:1}]'), bicho(122.5, 18.5, "villager", 20), bicho(124.5, 18.5, "enderman", 40),
          "fill 116 200 16 126 201 16 stone", bicho(120.5, 39.5)]
SIN = [testigo("dojutsudojutsu activate byakugan"), testigo("dojutsudojutsu deactivate")]
VE = "execute if entity @s[nbt={active_effects:[{id:'minecraft:night_vision'}]}]"
NO_VE = VE.replace(" if ", " unless ")
escena("vision_dia", CORRAL + SIN + ["@50 execute unless entity @e[nbt={active_effects:[{id:'minecraft:glowing'}]}]"], [51], otro="122.5 200 8.5 0 0")
escena("vision_noche", CORRAL + SIN + ["@50 " + VE, "@50 " + testigo(NO_VE)], [51], otro="122.5 200 8.5 0 0", hora="midnight")
escena("vision_ojo_apagado", CORRAL + ["@30 " + VE, "@32 dojutsudojutsu toggle", "@60 " + NO_VE], [61], hora="midnight")
escena("vision_un_tomoe", CORRAL + ["dojutsudojutsu use sharingan 100000", "@50 " + NO_VE], [51], hora="midnight", ojo="sharingan")
escena("vision_dos_tomoe", CORRAL + ["dojutsudojutsu use sharingan 150000", "@50 " + VE], [51], hora="midnight", ojo="sharingan")
escena("vision_pocion", CORRAL + ["effect give @s night_vision 600", "@30 dojutsudojutsu toggle", "@60 " + VE], [61], hora="midnight")

for otro_ojo in ("byakugan", "ketsuryugan", "tenseigan"):                    # DJT-520
    escena("vision_" + otro_ojo, CORRAL + ["@30 " + VE, "@32 dojutsudojutsu strain 98", "@50 " + NO_VE, "@52 dojutsudojutsu strain 0", "@72 " + VE,
                                           "@74 dojutsudojutsu toggle", "@92 " + NO_VE], [31, 51, 73, 93], hora="midnight", ojo=otro_ojo)

if len(sys.argv) > 1:
    E = E[:1] + [e for e in E[1:] if any(p in e["nombre"] for p in sys.argv[1:])]
json.dump({"libres": [], "escenas": E}, open(os.path.join(AQUI, "djt510_dos.json"), "w", encoding="utf-8"), indent=1)
print(len(E), "escenas")
