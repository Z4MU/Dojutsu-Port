"""Escribe djt525.json: el esqueleto del Susanoo (DJT-525), y dos jugadores, nadar y planear.

    py -3 tools/pruebas/djt525.py [palabras] && py -3 tools/pruebas/probar.py tools/pruebas/djt525.json --loader neoforge
    py -3 tools/pruebas/djt525.py dos_ && py -3 tools/pruebas/probar.py tools/pruebas/djt525.json --loader neoforge --dos

Con palabras, solo las escenas cuyo nombre contenga alguna; las que tienen "dos_" necesitan --dos. "execute if ..." comprueba:
si no se cumple, registro.txt dice COMANDO FALLIDO.
"""
import json
import os
import sys

AQUI = os.path.dirname(os.path.abspath(__file__))
E = [json.load(open(os.path.join(AQUI, "djt390_dos.json"), encoding="utf-8"))["escenas"][0]]
SUELO = ["fill 100 190 0 140 202 40 air", "fill 100 203 0 140 208 40 air", "fill 100 197 0 140 198 40 dirt", "fill 100 199 0 140 199 40 grass_block"]
V = ["VENTANA 1280 720 2"]
PULSA = "dojutsudojutsu cast susanoo"
VISUAL = "@e[type=dojutsu:jutsu_visual]"
UNO = "execute if entity @e[type=dojutsu:jutsu_visual,limit=1]"
NINGUNO = "execute unless entity " + VISUAL


def testigo(orden):
    return "execute as Testigo at @s run " + orden


def listo(ojo, nivel, quien=str):
    return [quien(o) for o in ("dojutsudojutsu clearcd", "dojutsuchakra setmax 90000", "dojutsuchakra full", "dojutsudojutsu strain 0", "dojutsudojutsu use sharingan 216000")] + [
        "@2 " + quien("dojutsudojutsu activate mangekyo_" + ojo), "@2 " + quien("dojutsudojutsu eternal true"), quien("dojutsudojutsu susanoo level %d" % nivel)]


def pulsa(*ticks, quien=str):
    """Cada pulsacion sube una etapa; la que sigue a la ultima, lo apaga."""
    return ["@%d %s" % (t - d, quien(o)) for t in ticks for d, o in ((1, "dojutsudojutsu clearcd"), (0, PULSA))]


def escena(nombre, comandos, fotos, ojo="itachi", vista="primera", hora="day", yaw=0, pitch=0, sitio="120.5 200 8.5", nivel=2, suelo=()):
    E.append({"nombre": nombre, "vista": vista, "yaw": yaw, "pitch": pitch, "fotos": fotos, "comandos": V + [
        "dojutsudojutsu deactivate", "gamemode survival @s", "effect clear @s", "execute in overworld run tp @s %s %s %s" % (sitio, yaw, pitch), "time set " + hora,
        "PANTALLA full", "CHAT HIDDEN", "kill @e[type=!player]", "clear @s", "effect give @s instant_health 1 5"] + SUELO + list(suelo) + listo(ojo, nivel) + comandos})


DIAGONAL = "camara:116.6,202.9,13.3,-141,8"
FRENTE = "camara:120.5,202.4,14.6,180,3"
CERCA = "camara:119.3,203.6,11.6,-158,2"
# --- como se ve
for ojo in ("itachi", "sasuke", "shisui", "madara"):
    escena("color_" + ojo, pulsa(4, 8), [44], ojo=ojo, vista=DIAGONAL)
for ojo in ("itachi", "sasuke", "shisui"):
    escena("noche_" + ojo, pulsa(4, 8), [44], ojo=ojo, vista=DIAGONAL, hora="midnight")
    escena("calavera_" + ojo, pulsa(4, 8), [44], ojo=ojo, vista=CERCA)
escena("frente", pulsa(4, 8), [44], vista=FRENTE)
escena("lado", pulsa(4, 8), [44], vista="camara:114.4,202.2,8.5,-90,3")
escena("detras", pulsa(4, 8), [44], vista="camara:124.2,203,3.4,36,10")
for nivel in (3, 4, 6):
    escena("nivel_%d" % nivel, pulsa(*range(4, 4 + 4 * nivel, 4)), [64], vista=DIAGONAL, nivel=nivel)
escena("tiempo", pulsa(8, 28, 60), [27, 30, 33, 36, 39, 42, 45, 49, 61, 63, 65, 68], vista=DIAGONAL)
# --- desde dentro
for etapa in (1, 2):
    for nombre, pitch, hora in (("recto", 0, "day"), ("abajo", 45, "day"), ("arriba", -40, "day"), ("noche", 0, "midnight")):
        escena("dentro%d_%s" % (etapa, nombre), pulsa(*(4, 8)[:etapa]), [44], pitch=pitch, hora=hora, nivel=etapa)
# --- a mitad de formarse, de subir y de consumirse (DJT-528)
MEDIAS = [11, 13, 16, 27, 31, 35, 39, 42, 62, 64, 67]
for ojo in ("itachi", "sasuke"):
    escena("medias_fuera_" + ojo, pulsa(8, 25, 60), MEDIAS, ojo=ojo, vista=DIAGONAL)
escena("medias_dentro", pulsa(8, 25, 60), MEDIAS)
escena("medias_sube_antes", pulsa(8, 13), [12, 14, 18, 24, 40], vista=DIAGONAL) # sube sin que hayan acabado las costillas
escena("medias_apaga_costillas", pulsa(8, 13), [12, 14, 17, 26], vista=DIAGONAL, nivel=1)
escena("medias_apaga_esqueleto", pulsa(8, 25, 33), [32, 34, 37, 46], vista=DIAGONAL)
escena("medias_apaga_dentro", pulsa(8, 25, 33), [32, 34, 37, 46])
# --- que hace
escena("mide_subir", pulsa(10) + ["@15 " + UNO] + pulsa(20) + ["@30 " + UNO, "@30 execute if entity @s[nbt={active_effects:[{id:'minecraft:resistance'}]}]"]
       + pulsa(50) + ["@55 " + UNO, "@66 " + NINGUNO, "@66 execute unless entity @s[nbt={active_effects:[{id:'minecraft:resistance'}]}]"], [48, 67], vista=DIAGONAL)
escena("mide_apagar_a_medias", pulsa(10, 20, 30), [29, 32, 34, 37, 45], vista=DIAGONAL)
escena("mide_perdido", pulsa(4, 8) + ["@40 kill " + VISUAL, "@44 " + UNO], [43, 46], vista=DIAGONAL)
# --- nadar y planear
AGUA = ["fill 114 190 4 127 199 36 water", "fill 113 190 3 128 190 37 stone"]
for etapa in (1, 2):
    escena("corriendo_nada%d" % etapa, pulsa(*(4, 8)[:etapa]), [20, 40, 55], sitio="120.5 194 8.5", vista="espalda", pitch=4, nivel=etapa, suelo=AGUA)
    escena("planea%d_salta" % etapa, ["item replace entity @s armor.chest with elytra"] + pulsa(*(4, 8)[:etapa]), [30, 45, 60], sitio="120.5 260 -60.5", vista="espalda",
           pitch=8, nivel=etapa)
escena("corriendo_nada_dentro", pulsa(4, 8), [50], sitio="120.5 194 8.5", pitch=4, suelo=AGUA)
# --- videos: una foto por tick
SUBE = pulsa(14, 34, 104)
escena("video_quieto", pulsa(10, 30, 76), list(range(4, 96)), vista=FRENTE)
escena("video_calavera", pulsa(4, 10), list(range(10, 70)), ojo="sasuke", vista=CERCA)
escena("andando_espalda", SUBE, list(range(6, 124)), vista="espalda", pitch=10)
escena("andando_frente", SUBE, list(range(6, 124)), vista="frente", pitch=4, ojo="sasuke")
escena("andando_dentro", SUBE, list(range(6, 124)))
# --- dos jugadores: cada uno ve el del otro, y quien entra despues, tambien
OTRO = ["execute in overworld run tp Testigo 120.5 200 15.5 180 0", testigo("dojutsudojutsu deactivate"), "effect clear Testigo"]
escena("dos_se_ven", OTRO + listo("madara", 2, testigo) + pulsa(4, 8) + pulsa(6, 10, quien=testigo), [50], pitch=-4)
escena("dos_medias", OTRO + listo("sasuke", 2, testigo) + pulsa(8, 25, 60) + pulsa(8, 25, 60, quien=testigo), [12, 31, 38, 50, 64], pitch=-4)
escena("agachado_dos_entra_tarde", OTRO + listo("madara", 1, testigo) + pulsa(4, 8) + pulsa(6, quien=testigo) + ["@30 ECHAR", "@36 execute store result score @s q run list"],
       [28, 40, 240], pitch=-4)

# con camara fija se sigue andando tras una escena en la que se anda: las quietas, antes
E.sort(key=lambda e: e["nombre"].startswith(("corriendo", "planea", "andando")))
if len(sys.argv) > 1:
    E = E[:1] + [e for e in E[1:] if any(p in e["nombre"] for p in sys.argv[1:])]
else:
    E = [e for e in E if "dos_" not in e["nombre"]]
json.dump({"libres": [], "escenas": E}, open(os.path.join(AQUI, "djt525.json"), "w", encoding="utf-8"), indent=1)
print(len(E), "escenas")
