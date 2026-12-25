"""Escribe djt510_dos.json: la tanda corta (DJT-510 a DJT-522).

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
        "PANTALLA full", "CHAT HIDDEN", "execute as @e[type=!player] at @s run tp @s ~ -200 ~", "kill @e[type=!player]", "clear @a", "effect give @a instant_health 1 5"] + SUELO + listo(str, ojo) + comandos})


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

# --- DJT-521 y 522: a quien hieren y a quien no
def tocan(si, no):
    """Comprueba la vida de cada etiqueta: los de si han perdido eso; los de no, nada."""
    return ["@60 execute if entity @e[tag=%s,nbt={Health:%sf}]" % (n, v) for n, v in list(si.items()) + [(n, "300.0") for n in no]]


def uno(nombre, x, z):
    return bicho(x, z).replace('Tags:["v"]', 'Tags:["v","%s"]' % nombre)


TOCA = [uno("a", 120.5, 14.5), uno("b", 120.5, 16.0), uno("c", 122.0, 14.5), uno("d", 119.0, 16.0)]
RECEPTOR = TOCA + ["@10 " + lanza("black_receiver")] + tocan({"a": "294.0", "b": "294.0"}, "cd")
escena("vict_r_toca", RECEPTOR + ["@60 ESTADO dos_a_294"], [16, 61], pitch=7.5)
escena("vict_r_pared", ["fill 116 200 14 126 203 14 glass_pane", uno("a", 120.5, 15.1), "@10 " + lanza("black_receiver")] + tocan({}, "a") + ["@60 ESTADO nadie"], [20, 61], pitch=9)
escena("vict_r_pegado", [uno("a", 120.5, 9.4), "@10 " + lanza("black_receiver")] + tocan({"a": "294.0"}, "") + ["@60 ESTADO 294"], [14, 61], pitch=40)
for lejos, pitch in ((4, 14), (10, 5.8), (20, 2.9)):
    escena("vict_a_solo%d" % lejos, [uno("a", 120.5, 8.5 + lejos), "@10 " + lanza("asura_path")]  + ["@60 ESTADO 8_en_total"], [16, 61], pitch=pitch)
escena("vict_a_pared", ["fill 116 200 14 126 203 14 stone", uno("a", 120.5, 15.6), "@10 " + lanza("asura_path")] + tocan({}, "a") + ["@60 execute unless block 120 200 14 air", "@60 ESTADO nadie_y_muro_entero"], [20, 61], pitch=9)
escena("vict_c_pared", ["fill 116 200 13 119 203 20 stone", "fill 116 200 14 118 203 20 air", uno("a", 118.3, 16.5), uno("b", 122.5, 16.5), uno("c", 124.5, 16.5), "@10 " + lanza("chakra_blades"), "@80 ESTADO solo_b_herido"], [30, 81], ojo="mangekyo_shin")
escena("vict_a_pies", ["@10 " + lanza("asura_path"), "@60 ESTADO quien_lanza_20"], [13, 16], pitch=80)

# --- Videos para el usuario: una foto por tick, sin --dos
GRUPO = [uno("a", 120.5, 20.5), uno("b", 122.0, 21.0), uno("c", 119.0, 21.0), uno("d", 120.5, 22.5), uno("e", 127.5, 20.5)]
ASURA = GRUPO + ["@10 " + lanza("asura_path"), "@60 ESTADO grupo"]
V = ["VENTANA 1280 720 2"]
def video(nombre, comandos, desde, hasta, **mas):
    mas["yo"] = "120.5 200 8.5 0 %s" % mas.get("pitch", 0)     # con la camara fuera, el juego no manda hacia donde mira
    escena("video_" + nombre, V + comandos, list(range(desde, hasta)), **mas)


video("receptor_lanza", RECEPTOR, 4, 74, pitch=7.5)
video("receptor_lado", RECEPTOR, 4, 74, pitch=7.5, vista="camara:115.6,203.3,10.6,-60,22")
video("asura_lanza", ASURA, 4, 74, pitch=4.8)
video("asura_lado", ASURA, 4, 74, pitch=4.8, vista="camara:112.3,203.8,14.5,-85,17")
video("rey_lanza", ["@10 " + lanza("naraka_path")], 6, 94, pitch=-4)
video("rey_lado", ["@10 " + lanza("naraka_path")], 6, 94, vista="camara:115.2,203,4.6,-34,6")
video("cuchillas_lado", [uno("a", 120.5, 15.5), uno("b", 120.5, 21.5), "@10 " + lanza("chakra_blades")], 4, 74, vista="camara:112,203.4,15.5,-90,12", ojo="mangekyo_shin")
CAMPO = [bicho(118.5, 16.5), bicho(122.5, 17.5, "sheep"), bicho(121, 21.5, "cow"), "fill 126 200 20 130 204 24 stone", "fill 112 200 24 115 203 27 oak_planks"]
escena("foto_noche_sin_ojo", V + CAMPO + ["dojutsudojutsu toggle"], [60], hora="midnight", pitch=6)
escena("foto_noche_con_ojo", V + CAMPO, [60], hora="midnight", pitch=6)
escena("foto_receptor_pared", V + [MURO, "@10 " + lanza("black_receiver")], [60], vista="camara:118.9,202.3,23.6,-58,18")
escena("foto_receptor_suelo", V + ["@10 " + lanza("black_receiver")], [40], yo="120.5 200 8.5 0 40", vista="camara:117.6,201.3,9.8,-90,18")

if len(sys.argv) > 1:
    E = E[:1] + [e for e in E[1:] if any(p in e["nombre"] for p in sys.argv[1:])]
json.dump({"libres": [], "escenas": E}, open(os.path.join(AQUI, "djt510_dos.json"), "w", encoding="utf-8"), indent=1)
print(len(E), "escenas")
