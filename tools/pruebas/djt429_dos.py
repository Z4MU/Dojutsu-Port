"""Medicos y Sustitucion con dos jugadores (DJT-417 a 429). Lanza el testigo: el anfitrion lo ve desde fuera y el testigo en primera persona.

    py -3 tools/pruebas/djt429_dos.py    escribe djt429_dos.json, djt429_sale.json y djt429_vuelve.json (estas dos, seguidas y sin --dos)

Las fotos, cada 2 ticks: sirven para hacer videos. djt429_sale cierra el mundo con el tronco puesto; djt429_vuelve mira que no queda nada.
"""
import json, os

import djt417 as uno

AQUI = os.path.dirname(os.path.abspath(__file__))


def t(orden):
    return "execute as Testigo at @s run " + orden



NINJA = ["dojutsuprogression xp medical 200000", "dojutsunatures grant yin", "dojutsunatures aff yin 500"]
E = [{"nombre": "prep", "vista": "primera", "fotos": [60], "comandos": ["gamemode survival @a", "gamerule doMobSpawning false", "gamerule keepInventory true", "gamerule doDaylightCycle false",
      "gamerule doImmediateRespawn true", "gamerule naturalRegeneration false", "time set day", "weather clear", "difficulty normal", "forceload add -14 -12 14 40", "tp @a 0.5 201 0.5"]
      + uno.hielo.BASE[:3] + NINJA + [t(o) for o in NINJA]}]
HAY = "execute if entity @e[type=dojutsu:jutsu_visual]"
NADA = "execute unless entity @e[type=dojutsu:jutsu_visual]"
SIN_OBJETOS = "execute unless entity @e[type=item]"
FUERA = "camara:-3.4,202.1,-0.6,-64,14"


def escena(nombre, jutsu, *extra, vista=FUERA, fotos=range(8, 72, 2), antes=(), yo="0.5 200 2.6 180 0", mano="air", mira="5"):
    E.append({"nombre": nombre, "vista": vista, "yaw": 180, "pitch": 5, "fotos": list(fotos), "comandos": uno.hielo.BASE[:3] + [
        "clear @a", "effect clear @a", "tp @s " + yo, "tp Testigo 0.5 200 0.5 0 " + mira, "item replace entity Testigo weapon.mainhand with " + mano]
        + [o for q in (str, t) for o in map(q, ("attribute @s minecraft:generic.max_health base set 60", "effect give @s instant_health 1 5 true", "dojutsuchakra setmax 20000", "dojutsuchakra full",
           ))] + ["@3 damage @s 50 minecraft:generic", "@3 damage Testigo 50 minecraft:generic"] + list(antes)
        + ["@7 ESTADO antes", "@10 " + t("dojutsujutsu cast " + jutsu), "@%d ESTADO despues" % (max(fotos) - 1)] + list(extra)})


APARTA = "@60 tp Testigo 0.5 200 0.5 180 5"
OTROS = (uno.VACA % ("3.0", "4.0", "medio"), uno.MALO)
LEJOS = "0.5 200 12.5 180 0"  # el anfitrion no estorba delante de la camara
escena("v_healing", "healing")
escena("v_mystical_palm", "mystical_palm", "@58 ESTADO a los 58", APARTA, "@76 ESTADO cortada", fotos=range(8, 92, 2))
escena("v_regenerative_healing", "regenerative_healing", vista="camara:0.5,201.6,3.4,180,8", yo=LEJOS)
escena("v_wide_healing", "wide_healing", vista="camara:-5,205.5,-3.5,-48,33", antes=OTROS)
escena("v_creation_rebirth", "creation_rebirth", vista="camara:0.5,201.6,3.4,180,8", yo=LEJOS, fotos=range(8, 84, 2))
escena("v_sustitucion", "substitution", "@30 " + HAY, "@30 " + SIN_OBJETOS, "@70 " + NADA, "@70 " + SIN_OBJETOS, vista="camara:-3.5,203,-3.5,-42,22", yo=LEJOS)
# a quien curan, desde sus ojos: no se le tapa la pantalla
for j in ("healing", "mystical_palm", "wide_healing"):
    escena("curado_" + j, j, APARTA, vista="primera", fotos=(12, 16, 20, 28, 40, 58))
escena("sin_nadie", "healing", yo=LEJOS, fotos=(14, 40))  # COMANDO FALLIDO es lo correcto
# la cara, de cerca. Con las manos vacias y con una espada (DJT-429)
CARA = {"frente": "camara:0.5,201.7,1.8,180,3", "tres_cuartos": "camara:1.42,201.7,1.42,135,3"}
for de, camara in CARA.items():
    for con, mano in (("", "air"), ("_espada", "diamond_sword")):
        escena("cara_%s%s" % (de, con), "creation_rebirth", vista=camara, yo=LEJOS, mano=mano, mira="0", fotos=(12, 16, 20, 24, 30, 36, 42, 50, 56, 62, 68, 74))
E.append({"nombre": "limpiar", "vista": "primera", "fotos": [4], "comandos": uno.hielo.BASE + ["gamerule naturalRegeneration true", "attribute @s minecraft:generic.max_health base set 20"]})
if __name__ == "__main__":
    ids = ["universal/healing", "universal/substitution"] + ["medical/" + j for j in ("regenerative_healing", "wide_healing", "creation_rebirth")]

    def guarda(nombre, escenas):
        json.dump({"libres": ids, "escenas": escenas}, open(os.path.join(AQUI, nombre + ".json"), "w", encoding="utf8", newline="\n"), ensure_ascii=False, indent=1)

    guarda("djt429_dos", E)
    guarda("djt429_sale", [uno.E[0], {"nombre": "deja", "vista": "primera", "fotos": [24], "comandos": uno.hielo.BASE + ["gamemode survival", "@10 dojutsujutsu cast substitution", "@22 " + HAY, "@22 say TRONCO PUESTO"]}])
    guarda("djt429_vuelve", [{"nombre": "nada", "vista": "camara:-4,203,-4,-45,20", "fotos": [6, 20, 60], "comandos": ["@%d %s" % (n, o) for n in (1, 20, 58) for o in (NADA, SIN_OBJETOS)] + ["@59 say MIRADO"]}])
    print(len(E), "escenas")
