"""Escribe djt391_dos.json: lo que intenta hacer quien esta atrapado en Tsukuyomi, la leche y los botones del menu (DJT-391 a 393).

    py -3 tools/pruebas/djt391_dos.py && py -3 tools/pruebas/probar.py tools/pruebas/djt391_dos.json --loader neoforge --dos

La victima es quien juega; quien lanza es el Testigo. Cada prueba de manos va dos veces: sin Tsukuyomi (sale) y con el (no sale).
"""
import json
import os
import sys

AQUI = os.path.dirname(os.path.abspath(__file__))
E = []


def escena(nombre, comandos, fotos, vista="primera", pitch=0):
    E.append({"nombre": nombre, "vista": vista, "yaw": 0, "pitch": pitch, "fotos": fotos, "comandos": comandos})


def testigo(orden):
    return "execute as Testigo at @s run " + orden


def base(yo="0.5 200 0.5 0 0", otro="0.5 200 6.5 180 0"):
    return ["execute in overworld run tp @s " + yo, "execute in overworld run tp Testigo " + otro, "time set day", "PANTALLA full", "CHAT HIDDEN",
            "kill @e[type=!player]", "clear @a", "effect clear @a", "effect give @a instant_health 1 5",
            "fill -3 200 1 3 202 5 air", testigo("dojutsudojutsu clearcd"), testigo("dojutsuchakra full"), testigo("dojutsudojutsu strain 0"),
            testigo("dojutsudojutsu activate mangekyo_itachi"), "dojutsudojutsu deactivate", "@1 dojutsudojutsu clearcd", "dojutsuchakra full", "dojutsudojutsu strain 0",
            "@1 dojutsudojutsu activate mangekyo_itachi"]


PREP = json.load(open(os.path.join(AQUI, "djt390_dos.json"), encoding="utf-8"))["escenas"][0]
E.append(PREP)
TSUKU = testigo("dojutsudojutsu cast tsukuyomi")

for con in (False, True):
    escena("tsuku_manos_" + ("con" if con else "sin"), base() + [
        "item replace entity @s hotbar.0 with bow", "item replace entity @s hotbar.1 with snowball 16", "item replace entity @s inventory.0 with arrow 5",
        "item replace entity @s weapon.offhand with dirt 16", "summon husk 2 200 1.5 {NoAI:1b,Tags:[\"v\"]}",
        "setblock -1 200 2 short_grass", "setblock 0 200 2 dirt", "setblock 1 200 3 stone",
        "@2 HAZ HUECO 0", "@3 HAZ MANTEN", "@4 HAZ EMPIEZA 0 200 2", "@8 MANOS antes"] + (["@9 " + TSUKU] if con else []) + [
        "@12 MANOS justo_despues", "@31 MANOS arco", "@32 HAZ DEJA", "@32 HAZ SUELTA", "@33 HAZ ACABA 0 200 2", "@35 HAZ HUECO 1", "@37 HAZ USA", "@39 HAZ PON 1 200 3", "@41 HAZ GOLPEA",
        "@43 HAZ EMPIEZA -1 200 2", "@45 MANOS paquetes", "@50 HAZ CLIC right", "@55 HAZ CLIC left", "@60 MANOS clics",
        "@115 MANOS acabado", "@116 HAZ GOLPEA", "@118 HAZ USA", "@120 HAZ EMPIEZA -1 200 2", "@124 MANOS despues"], [60, 126])

    escena("tsuku_tecnicas_" + ("con" if con else "sin"), base() + [
        "dojutsujutsu learn chidori", "@3 dojutsudojutsu cast susanoo", "@5 dojutsujutsu cast chidori", "@8 MANOS antes"] + (["@9 " + TSUKU] if con else []) + [
        "@20 MANOS atrapado", "@22 HAZ OJO", "@30 HAZ INTERRUPTOR", "@35 dojutsujutsu cast great_fireball", "@40 MANOS intentado",
        "@115 MANOS acabado"], [6, 25, 60, 116])

# las criaturas: una que pega, una que hace dano al tocarla y una a punto de explotar
for nombre, bicho in (("husk", "summon husk 0.5 200 1.6 {Tags:[\"v\"]}"), ("slime", "summon slime 0.5 200 1.4 {Size:3,Tags:[\"v\"]}"),
                      ("creeper", "summon creeper 0.5 200 1.9 {Tags:[\"v\"]}")):
    escena("tsuku_bicho_" + nombre, base(otro="6.5 200 1.6 90 10") + [
        bicho, "@2 effect give @s instant_health 1 5", "@16 " + TSUKU, "@18 effect give @s instant_health 1 5", "@20 MANOS atrapado", "@110 MANOS aun",
        "@112 execute as @e[type=slime] run data merge entity @s {Size:0}", "@113 kill @e[type=!player]"], [60, 111], "camara:5,202,2,90,15")

escena("tsuku_leche", base() + ["effect give @s speed 60 1", "effect give @s poison 60 0", "@5 " + TSUKU, "@30 MANOS antes", "@31 LECHE", "@32 MANOS leche",
                               "@80 MANOS sigue", "@110 MANOS acabado"], [40, 111])

# la via lleva energia solo al principio: despues, si nadie la frena, la vagoneta sigue rodando un buen trecho
for con in (False, True):
    escena("andando_tsuku_vagoneta_" + ("con" if con else "sin"), base("0.5 200 -10.5 0 0", "0.5 200 5.5 180 0") + [
        "fill 0 199 -13 0 199 -9 redstone_block", "fill 0 200 -13 0 200 -9 powered_rail[shape=north_south]", "fill 0 200 -8 0 200 12 rail[shape=north_south]",
        "setblock 0 200 13 stone", "setblock 0 200 -14 stone", "tp Testigo 0.5 200 5.5 180 5",
        "summon minecart 0.5 200 -11.5 {Tags:[\"v\"]}", "@2 ride @s mount @e[type=minecart,limit=1,sort=nearest]", "@20 SITIO antes"] + (["@32 " + TSUKU] if con else [])
        + ["@%d SITIO t%d" % (t, t) for t in (31, 33, 35, 40, 60, 90)] + ["@50 MANOS mitad", "@135 MANOS acabado",
        "@136 fill 0 199 -13 0 200 13 air", "@137 fill 0 199 -13 0 199 13 grass_block"], [60, 138])

# el bloqueo no se queda puesto: morir, otra dimension y desconectarse (aqui la victima es el Testigo, que vuelve a entrar)
LUEGO = ["@60 item replace entity @s hotbar.0 with snowball 16", "@61 HAZ HUECO 0", "@63 MANOS luego", "@64 HAZ USA", "@66 dojutsujutsu cast great_fireball", "@70 MANOS y_puede"]
escena("andando_tsuku_suelta_muerte", base() + ["@5 " + TSUKU, "@20 MANOS dentro", "@25 kill @s"] + LUEGO, [30, 71])
escena("andando_tsuku_suelta_dimension", base() + ["@5 " + TSUKU, "@20 MANOS dentro", "@25 execute in the_nether run tp @s 0.5 100 -4.5 0 0"] + LUEGO, [30, 71])
escena("agachado_tsuku_suelta_desconexion", base() + ["@5 dojutsudojutsu cast tsukuyomi", "@20 MANOS Testigo dentro", "@25 ECHAR", "@115 MANOS Testigo vuelto",
       "@116 " + testigo("dojutsudojutsu clearcd"), "@117 " + testigo("dojutsudojutsu cast amaterasu"), "@120 MANOS Testigo lanza"], [121])

# el menu, en cada pestana y con cada tamano
for ancho, alto, escala in ((854, 480, 2), (640, 480, 2), (640, 480, 1), (1280, 720, 3), (1280, 720, 4), (480, 360, 1), (400, 300, 1)):
    for pestana in range(3):
        escena("pantalla_menu%d_%dx%d_e%d" % (pestana, ancho, alto, escala), ["VENTANA %d %d %d" % (ancho, alto, escala), "dojutsudojutsu activate " + ("rinnegan" if alto == 480 or escala == 4 else "mangekyo_itachi"),
               "PANTALLA reduced", "@4 MENU %d" % pestana] + (["@12 RUEDA -1", "@13 RUEDA -1"] if alto == 300 or escala == 4 else []), [11, 16] if alto == 300 or escala == 4 else [11])
escena("pantalla_fin", ["VENTANA 854 480 2"], [5])

if sys.argv[1:]: # solo las que contengan alguna de estas palabras
    E = [e for e in E if e is PREP or any(p in e["nombre"] for p in sys.argv[1:])]
json.dump({"libres": ["lightning/chidori", "fire/great_fireball"], "escenas": E}, open(os.path.join(AQUI, "djt391_dos.json"), "w", encoding="utf-8"), indent=1)
print(len(E), "escenas")
