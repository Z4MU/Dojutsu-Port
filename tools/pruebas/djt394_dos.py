"""Escribe djt394_dos.json: lo que ve y sufre la victima de las demas tecnicas del ojo (DJT-394 a 399).

    py -3 tools/pruebas/djt394_dos.py [palabras] && py -3 tools/pruebas/probar.py tools/pruebas/djt394_dos.json --loader neoforge --dos

Con palabras, solo las escenas que las contengan: todas juntas no caben en el tiempo de una pasada. Usa dos: "genju tomoe" y
"beams amen koto doble comando manos". La victima es quien juega y lanza el Testigo, que mira de frente a seis bloques.
"""
import json
import os
import sys

AQUI = os.path.dirname(os.path.abspath(__file__))
E = [json.load(open(os.path.join(AQUI, "djt390_dos.json"), encoding="utf-8"))["escenas"][0]]


def testigo(orden):
    return "execute as Testigo at @s run " + orden


def listo(ojo, quien=testigo):
    otros = ["dojutsudojutsu clearcd", "dojutsuchakra full", "dojutsudojutsu strain 0", "dojutsudojutsu use sharingan 216000", "dojutsudojutsu activate " + ojo]
    return [quien(o) for o in otros]


def escena(nombre, ojo, comandos, fotos, yo="0.5 200 0.5 0 0", otro="0.5 200 6.5 180 0", vista="primera", modo="full", hora="day", mundo="overworld", chat="HIDDEN"):
    E.append({"nombre": nombre, "vista": vista, "yaw": 0, "pitch": 0, "fotos": fotos, "comandos": [
        "execute in %s run tp @s %s" % (mundo, yo), "execute in %s run tp Testigo %s" % (mundo, otro), "time set " + hora, "PANTALLA " + modo, "CHAT " + chat,
        "kill @e[type=!player]", "clear @a", "effect clear @a", "effect give @a instant_health 1 5"] + listo(ojo) + comandos})


GENJU, TSUKU = testigo("dojutsudojutsu cast genjutsu_stun"), testigo("dojutsudojutsu cast tsukuyomi")
BEAMS, KOTO = testigo("dojutsudojutsu cast beams_of_light"), testigo("dojutsudojutsu cast kotoamatsukami")
TECHO = {"yo": "-9.5 201 5.5 0 0", "otro": "-9.5 201 10.5 180 0"}
NETHER = {"yo": "0.5 100 0.5 0 0", "otro": "0.5 100 6.5 180 0", "mundo": "the_nether"}

# lo que se ve, en cada caso
for nombre, ojo, orden, foto, seguidas in (("genju", "sharingan", GENJU, [17, 60], range(3, 126)), ("beams", "mangekyo_shisui", BEAMS, [15, 45], range(3, 50)),
                                          ("koto", "mangekyo_shisui", KOTO, [15, 45, 70], [])):
    lanza = ["@5 " + orden]
    escena("vict_%s_dia" % nombre, ojo, lanza + ["@60 ESTADO medio", "@124 ESTADO fin"], list(seguidas) or foto + [125])
    if nombre != "koto":
        escena("vict_%s_reducido" % nombre, ojo, lanza, foto, modo="reduced")
    escena("andando_vict_%s_apagado" % nombre, ojo, lanza + ["@15 ESTADO medio"], foto + [124], modo="off")
    escena("vict_%s_noche" % nombre, ojo, lanza, foto, hora="midnight")
    escena("vict_%s_techo" % nombre, ojo, lanza, foto, **TECHO)
    escena("vict_%s_nether" % nombre, ojo, ["@30 " + orden], [42, 80], **NETHER)
    escena("vict_%s_chat" % nombre, ojo, lanza + ["give @s bread 5", "@8 tellraw @a \"Hola, esto es el chat\"", "@9 say Se lee bien?"], [17], chat="FULL")

# que se quita siempre: acabar (vict_*_dia), morir, otra dimension y desconectarse (la victima es el Testigo, que vuelve)
escena("andando_vict_genju_muerte", "sharingan", ["@5 " + GENJU, "@25 kill @s", "@60 MANOS luego"], [24, 60])
escena("andando_vict_genju_dimension", "sharingan", ["@5 " + GENJU, "@25 execute in the_nether run tp @s 0.5 100 -4.5 0 0", "@60 MANOS luego"], [24, 60])
escena("agachado_vict_genju_desconexion", "sharingan", listo("sharingan", str) + ["@5 dojutsudojutsu cast genjutsu_stun", "@20 MANOS Testigo dentro", "@25 ECHAR", "@115 MANOS Testigo vuelto"], [20, 116])
escena("andando_vict_beams_muerte", "mangekyo_shisui", ["@5 " + BEAMS, "@14 kill @s"], [13, 24, 40])
escena("andando_vict_beams_dimension", "mangekyo_shisui", ["@5 " + BEAMS, "@14 execute in the_nether run tp @s 0.5 100 -4.5 0 0"], [13, 24, 60])

# al anfitrion la prueba le sujeta la mirada: la media vuelta de cada 2,5 segundos se ve en el Testigo
escena("vict_koto_vueltas", "mangekyo_shisui", listo("mangekyo_shisui", str) + ["@5 dojutsudojutsu cast kotoamatsukami", "@30 MANOS Testigo dentro"], [30, 50, 65, 100, 115])

# a quien no coge, sin gastar la espera: el segundo intento, bien puesto, sale
escena("vict_genju_detras", "sharingan", [GENJU, "@20 MANOS de_espaldas", "@25 tp Testigo 0.5 200 6.5 180 0", "@30 " + GENJU, "@40 MANOS de_frente"], [15, 45], otro="0.5 200 6.5 0 0")
escena("vict_genju_pared", "sharingan", ["fill -2 200 3 3 203 3 stone", "@5 " + GENJU, "@20 MANOS con_pared", "@25 fill -2 200 3 3 203 3 air", "@30 " + GENJU, "@40 MANOS sin_pared"], [15, 45])
escena("vict_genju_dos_tomoe", "sharingan", [testigo("dojutsudojutsu use sharingan 150000"), "@5 " + GENJU, "@20 MANOS con_dos", "@25 " + testigo("dojutsudojutsu use sharingan 216000"), "@30 " + GENJU, "@40 MANOS con_tres"], [15, 45])

# los tomoe, desde fuera
for nombre, bicho in (("husk", "husk 0.5 200 0.5 {Tags:[\"v\"]}"), ("gallina", "chicken 0.5 200 0.5 {NoAI:1b,Tags:[\"v\"]}"), ("golem", "iron_golem 0.5 200 0.5 {Tags:[\"v\"]}")):
    escena("vict_tomoe_genju_" + nombre, "sharingan", ["summon " + bicho, "@3 " + "execute as Testigo at @s anchored eyes facing entity @e[tag=v,limit=1] eyes run tp @s ~ ~ ~ ~ ~", "@6 " + GENJU, "@20 ESTADO medio", "@120 ESTADO fin"], [30, 40, 100, 124],
           yo="5.5 200 -0.5 80 0", otro="0.5 200 5.5 180 0", vista="camara:4,201.62,0.5,90,-8")
escena("vict_tomoe_tsuku_husk", "mangekyo_itachi", ["summon husk 0.5 200 0.5 {Tags:[\"v\"]}", "@5 " + TSUKU, "@20 ESTADO medio", "@120 ESTADO fin"], [30, 40, 124],
       yo="5.5 200 -0.5 80 0", otro="0.5 200 5.5 180 0", vista="camara:4,201.62,0.5,90,-8", hora="midnight")
escena("vict_tomoe_jugador_hud", "sharingan", ["@5 " + GENJU, "@20 tp Testigo 0.5 200 3.5 180 -8"], [30, 50, 70], vista="espalda")
escena("vict_tomoe_muere", "sharingan", ["summon husk 0.5 200 0.5 {Tags:[\"v\"]}", "@5 " + GENJU, "@20 ESTADO vivo", "@21 kill @e[tag=v]", "@45 ESTADO muerto"], [30, 45],
       yo="5.5 200 -0.5 80 0", otro="0.5 200 5.5 180 0", vista="camara:4,201.62,0.5,90,-8")

# Amenominaka arrastra a los dos: el ojo se ve al llegar
for modo in ("full", "reduced", "off"):
    escena("vict_amen_" + modo, "rinne_sharingan", ["@8 " + testigo("dojutsudojutsu cast amenominaka_nether"), "@14 execute in the_nether run tp Testigo 3.5 100 11.5 160 0", "@60 SITIO luego"], list(range(3, 70)) if modo == "full" else [20, 24, 28, 32, 60], modo=modo)
    escena("vict_amen_vuelta_" + modo, "rinne_sharingan", ["@8 " + testigo("dojutsudojutsu cast amenominaka_original"), "@14 execute in overworld run tp Testigo 3.5 200 12.5 160 0", "@60 SITIO luego"], [16, 20, 24, 28, 32, 60], modo=modo, chat="FULL", **NETHER)

# dos a la vez, y el mismo dos veces
escena("vict_doble_genju_tsuku", "sharingan", ["@5 " + GENJU, "@30 " + testigo("dojutsudojutsu activate mangekyo_itachi"), "@35 " + TSUKU, "@60 MANOS medio"], [30, 40, 45, 55, 100, 120, 138, 150])
escena("vict_doble_tsuku_genju", "mangekyo_itachi", ["@5 " + TSUKU, "@55 " + testigo("dojutsudojutsu activate sharingan"), "@60 " + GENJU, "@70 MANOS medio"], [50, 70, 85, 100, 115, 125, 150, 170])
escena("vict_doble_genju_beams", "sharingan", ["@5 " + GENJU, "@30 " + testigo("dojutsudojutsu activate mangekyo_shisui"), "@35 " + BEAMS], [30, 45, 60])
escena("vict_doble_genju_genju", "sharingan", ["@5 " + GENJU, "@45 " + testigo("dojutsudojutsu clearcd"), "@50 " + GENJU], [40, 55, 60, 120, 140, 165])
escena("vict_doble_tsuku_amen", "mangekyo_itachi", ["@5 " + TSUKU, "@30 " + testigo("dojutsudojutsu activate rinne_sharingan"), "@35 " + testigo("dojutsudojutsu cast amenominaka_nether"), "@80 MANOS luego"], [30, 45, 50, 55, 80])

# los comandos para verse a uno mismo de victima, sin el Testigo cerca
for nombre in ("tsukuyomi", "genjutsu", "kotoamatsukami", "beams_of_light", "amenominaka"):
    escena("vict_comando_" + nombre, "sharingan", ["@5 dojutsudojutsu victim " + nombre, "@14 MANOS dentro"], [8, 17, 30, 70], otro="10.5 200 20.5 180 0")

# el Genjutsu no quita las manos ni las tecnicas: eso es solo de Tsukuyomi
escena("vict_manos_genju", "sharingan", ["dojutsujutsu learn great_fireball", "item replace entity @s hotbar.0 with snowball 16", "@2 HAZ HUECO 0", "@5 " + GENJU, "@20 MANOS antes", "@22 HAZ USA",
        "@24 dojutsujutsu cast great_fireball", "@28 MANOS y_puede"], [30])

if sys.argv[1:]:
    E = E[:1] + [e for e in E[1:] if any(p in e["nombre"] for p in sys.argv[1:])]
json.dump({"libres": ["fire/great_fireball"], "escenas": E}, open(os.path.join(AQUI, "djt394_dos.json"), "w", encoding="utf-8"), indent=1)
print(len(E), "escenas", sum(max(e["fotos"]) for e in E) // 20, "s")
