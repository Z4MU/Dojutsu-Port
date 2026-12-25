"""Escribe djt506_dos.json y djt506_reabrir.json: Chibaku Tensei (DJT-506 a DJT-509).

    py -3 tools/pruebas/djt506_dos.py && py -3 tools/pruebas/probar.py tools/pruebas/djt506_dos.json --loader neoforge --dos
    py -3 tools/pruebas/probar.py tools/pruebas/djt506_reabrir.json --loader neoforge   (despues, y sin borrar el mundo)

La ultima escena de djt506_dos cierra el mundo con dos dentro de la bola; djt506_reabrir mira donde han quedado. "execute if ..."
comprueba: si no se cumple, registro.txt dice COMANDO FALLIDO. ESTADO y TRAZA dan vida, sitio y chakra.
"""
import json
import os
import sys

AQUI = os.path.dirname(os.path.abspath(__file__))
E = [json.load(open(os.path.join(AQUI, "djt390_dos.json"), encoding="utf-8"))["escenas"][0]]
RIN = ("rinnegan", "rinnegan")
SUELO = ["fill 100 170 0 140 189 40 air", "fill 100 200 0 140 215 40 air", "fill 100 216 0 140 230 40 air", "fill 100 190 0 140 196 40 stone", "fill 100 197 0 140 198 40 dirt", "fill 100 199 0 140 199 40 grass_block"]


def testigo(orden):
    return "execute as Testigo at @s run " + orden


def listo(quien):
    return [quien(o) for o in ("dojutsudojutsu clearcd", "dojutsuchakra setmax 90000", "dojutsuchakra full", "dojutsudojutsu strain 0",
                               "dojutsudojutsu use rinnegan 216000", "dojutsudojutsu activate rinnegan")]


def escena(nombre, comandos, fotos, yo="120.5 200 8.5 0 0", otro="120.5 200 26.5 180 0", vista="primera", campo=(), hora="day", yaw=0, pitch=-8):
    E.append({"nombre": nombre, "vista": vista, "yaw": yaw, "pitch": pitch, "fotos": fotos, "comandos": [
        "gamemode survival @a", "gamerule fallDamage true", "effect clear @a", "execute in overworld run tp @s " + yo, "execute in overworld run tp Testigo " + otro, "time set " + hora,
        "PANTALLA full", "CHAT HIDDEN", "kill @e[type=!player]", "clear @a", "effect give @a instant_health 1 5"]
        + SUELO + list(campo) + listo(str) + listo(testigo) + comandos})


LANZA = "dojutsudojutsu cast chibaku_tensei"
FUERA = "camara:90.5,212,26.5,-90,3"
SUYA = testigo(LANZA)  # con los papeles cambiados: lanza el testigo


def cerdo(x, z, mas=""):
    return 'summon pig %s 200 %s {NoAI:1b,Tags:["v"]%s}' % (x, z, mas)


FUERTE = ',Health:60f,attributes:[{id:"generic.max_health",base:60}]'
BOLA, SIN_BOLA = "execute if entity @e[type=dojutsu:rock_ball]", "execute unless entity @e[type=dojutsu:rock_ball]"

# --- aspecto. El testigo es la victima y fotografia a la vez
escena("fuera_day", ["@10 " + LANZA], [20, 24, 32, 40, 48, 58, 61, 66, 120, 163, 172, 178, 186, 200], vista=FUERA)
escena("fuera_midnight", ["@10 " + LANZA], [24, 40, 61, 120, 172, 180], vista=FUERA, hora="midnight")
escena("lanza_day", ["@10 " + LANZA], [13, 17, 21, 26, 40, 61, 120, 163, 172, 180], pitch=-10)
escena("arriba_day", ["@10 " + LANZA], [17, 21, 24, 32, 40, 48, 58, 61, 120, 163, 172], otro="120.5 200 26.5 180 -60", vista="camara:114.5,201,2.5,-28,-8")
escena("arriba_midnight", ["@10 " + LANZA], [24, 40, 61, 120], otro="120.5 200 26.5 180 -60", hora="midnight", pitch=-10)
escena("hud_day", ["@10 " + LANZA], [90], vista="camara:117.5,201.5,12.5,-143,8")
escena("poses", ["@10 " + LANZA], [14, 30], vista="camara:117.5,201.5,12.5,-143,8")

# --- cuanto
escena("vict_cifras", ["@5 ESTADO antes", "@10 " + LANZA, "@12 ESTADO cobrado", "@165 ESTADO dentro", "@240 ESTADO final", "@240 " + SIN_BOLA], [241])
escena("vict_nadie", ["@10 " + LANZA, "@20 ESTADO no_cobra"], [25], otro="120.5 200 2.5 180 0")
escena("vict_creativo", ["gamemode creative Testigo", "@10 " + LANZA, "@20 ESTADO no_cobra"], [25])
escena("vict_muro", ["fill 110 200 14 130 210 14 stone", "@10 " + LANZA, "@20 ESTADO no_cobra"], [25])
escena("vict_no_muerto", ['summon zombie 120.5 200 26.5 {NoAI:1b,Tags:["v"],Health:20f,ArmorItems:[{},{},{},{id:"stone",count:1}]}', "@10 " + LANZA], [240], otro="103.5 200 2.5 0 0")
escena("vict_enorme", ['summon wither 120.5 200 26.5 {NoAI:1b,Tags:["v"],Health:200f}', "@10 " + LANZA, "@70 " + SIN_BOLA], [80], otro="103.5 200 2.5 0 0", vista=FUERA)
escena("vict_varios", [cerdo(118.5, 26.5), cerdo(122.5, 27.5), cerdo(120.5, 29.5), cerdo(129.5, 26.5), "@10 " + LANZA, "@100 SITIO dentro", "@260 SITIO final"], [100, 261], vista=FUERA)
escena("vict_dos_ninjas", [cerdo(120.5, 26.5), "@10 " + LANZA, "@30 " + SUYA, "@40 ESTADO el_segundo_no_cobra"], [60], otro="116.5 200 10.5 -14 -8")

# --- escapar
escena("vict_golpea", ["@10 " + LANZA, "@75 " + BOLA, "@200 ESTADO final"], [90, 110, 130, 150, 201])
escena("vict_shinra", ["@10 " + LANZA, "@40 " + testigo("dojutsudojutsu cast shinra_tensei"), "@58 SITIO libre", "@75 " + SIN_BOLA, "@170 ESTADO final"], [171])
escena("vict_encerrado_no_puede", ["@10 " + LANZA, "@80 " + testigo("dojutsudojutsu cast shinra_tensei"), "@90 ESTADO final"], [91])
escena("vict_ajeno", ["@10 " + LANZA, "@80 execute as @e[type=dojutsu:rock_ball] run damage @s 100 magic by @p", "@90 " + BOLA, "@90 execute as @e[type=dojutsu:rock_ball] run damage @s 40 magic",
                      "@95 " + BOLA, "@95 execute as @e[type=dojutsu:rock_ball] run damage @s 20 magic", "@100 " + SIN_BOLA, "@240 ESTADO final"], [89, 96, 110, 241], vista=FUERA)
escena("vict_aliado", [cerdo(120.5, 34.5), "@10 " + SUYA] + ["@%d dojutsujutsu cast rasenshuriken" % t for t in (72, 82, 92)]
       + ["@124 " + BOLA, "@125 dojutsujutsu cast water_severing_wave", "@133 dojutsujutsu cast water_severing_wave", "@168 " + SIN_BOLA], [100, 169]  # 18 x 3 + 6
      , yo="120.5 200 14.5 0 0", otro="124.5 200 26.5 27 0", pitch=-43)

# --- desconexion, muerte, cambio de dimension
escena("agachado_vict_se_va_dentro", ["@10 " + LANZA, "@100 ECHAR", "@105 " + SIN_BOLA, "@330 ESTADO vuelve"], [331], vista=FUERA)
escena("agachado_vict_se_va_subiendo", ["@10 " + LANZA, "@45 ECHAR", "@330 ESTADO vuelve"], [331], vista=FUERA)
escena("agachado_vict_se_va_cayendo", ["@10 " + LANZA, "@80 execute as @e[type=dojutsu:rock_ball] run damage @s 60 magic", "@100 ECHAR", "@330 ESTADO vuelve"], [331], vista=FUERA)
escena("agachado_vict_se_va_quien_lanza", ["@10 " + SUYA, "@100 ECHAR", "@105 " + SIN_BOLA, "@330 ESTADO vuelve"], [331])
escena("vict_muere_dentro", [cerdo(121.5, 27.5), "@10 " + LANZA, "@100 kill Testigo", "@110 " + BOLA, "@240 ESTADO final"], [241], vista=FUERA)
escena("vict_muere_quien_lanza", ["@10 " + SUYA, "@100 kill Testigo", "@105 " + SIN_BOLA, "@240 ESTADO final"], [241])
escena("vict_otra_dimension", ["@10 " + LANZA, "@100 execute in the_end run tp Testigo 100 60 0", "@105 " + SIN_BOLA, "@130 ESTADO final"], [131], vista=FUERA)
escena("vict_lanza_otra_dimension", ["@10 " + SUYA, "@100 execute in the_end run tp Testigo 100 60 0", "@105 " + SIN_BOLA, "@240 ESTADO final"], [241])

# --- techo y precipicio
escena("vict_techo", ["fill 105 214 10 135 214 40 stone", "@10 " + LANZA, "@100 SITIO dentro", "@240 ESTADO final"], [62, 100, 241], vista="camara:98.5,206,26.5,-90,3")
escena("vict_techo_bajo", ["fill 105 207 10 135 207 40 stone", "@10 " + LANZA, "@20 ESTADO no_cobra", "@70 " + SIN_BOLA], [71])
escena("vict_precipicio", [*[cerdo(x, z, FUERTE) for x, z in ((119.6, 25.6), (121.4, 25.6), (120.5, 25.2))], "@10 " + LANZA, "@300 SITIO final", "@300 ESTADO final"], [301], campo=["fill 100 170 27 140 199 40 air"], vista=FUERA)
escena("vict_sin_suelo", ["@10 " + LANZA, "@100 fill 112 170 20 128 199 34 air", "@260 SITIO final", "@260 ESTADO final"], [261], vista=FUERA)

# --- varias a la vez, para el ritmo: tres bolas no pueden ser con dos ninjas; dos
escena("vict_dos_bolas", [cerdo(110.5, 26.5), cerdo(130.5, 26.5), "@10 " + LANZA, "@10 " + SUYA, "@120 SITIO ritmo", "@240 SITIO final"], [61, 120], yo="110.5 200 8.5 0 0", otro="130.5 200 8.5 0 0", vista="camara:120.5,210,-8.5,0,0")

# --- cerrar el mundo con quien juega y un cerdo dentro
escena("vict_cierre", [cerdo(121.5, 9.5), "@10 " + SUYA, "@100 SITIO al_cerrar", "@100 " + BOLA], [58, 66, 110])

# --- lo mismo, pero el juego se cae de golpe tras un guardado automatico. Solo si se pide: corta la pasada
if "caida" in sys.argv:
    escena("vict_caida", [cerdo(121.5, 9.5), "@10 " + SUYA, "@100 save-all flush", "@120 CAIDA"], [130])

if len(sys.argv) > 1:  # solo las escenas cuyo nombre contenga alguna de estas palabras
    E = E[:1] + [e for e in E[1:] if any(p in e["nombre"] for p in sys.argv[1:])]
json.dump({"libres": ["wind/rasenshuriken", "water/water_severing_wave"], "escenas": E}, open(os.path.join(AQUI, "djt506_dos.json"), "w", encoding="utf-8"), indent=1)
json.dump({"escenas": [{"nombre": "vict_reabrir", "vista": "primera", "yaw": 0, "pitch": 0, "fotos": [40], "comandos": [
    "SITIO al_volver", "ESTADO al_volver", "execute unless entity @s[nbt={active_effects:[{id:'dojutsu:entombed'}]}]"]}]},
    open(os.path.join(AQUI, "djt506_reabrir.json"), "w", encoding="utf-8"), indent=1)
print(len(E), "escenas")
