"""Medicos y Sustitucion (DJT-417 a 427): a quien cura cada uno, cuanto, y como se ve.

    py -3 tools/pruebas/djt417.py     escribe djt417.json

En "ESTADO", la vida de cada uno: cerca y lejos son vacas con 10 de 100; quien lanza empieza con 10 de 60.
"""
import json, os

import djt409 as hielo

E = [dict(hielo.E[0]), dict(hielo.E[1])]
E[0]["comandos"] = E[0]["comandos"] + ["dojutsuprogression xp medical 200000", "dojutsunatures grant yin", "dojutsunatures aff yin 500"]
VACA = 'summon cow %s 200 %s {Silent:1b,PersistenceRequired:1b,NoAI:1b,Tags:["%s"],attributes:[{id:"minecraft:generic.max_health",base:100}],Health:10f}'
VIDA = ["gamerule naturalRegeneration false", "attribute @s minecraft:generic.max_health base set 60", "effect give @s instant_health 1 5 true",
        "damage @s 50 minecraft:generic"]
CERCA, MEDIO, LEJOS = VACA % ("0.5", "2.5", "cerca"), VACA % ("3.5", "5.5", "medio"), VACA % ("0.5", "10.5", "lejos")
ZOMBI = 'summon zombie -2.5 200 3.5 {Silent:1b,PersistenceRequired:1b,NoAI:1b,Tags:["zombi"],attributes:[{id:"minecraft:generic.max_health",base:100}],Health:10f}'
MIRA = "tp @s 0.5 200 0.5 0 20"                              # al pecho de la vaca de cerca
FUERA, LADO, CARA = "camara:-5,203,-1,-50,20", "camara:-2.6,201.6,1.6,-90,8", "camara:0.5,201.7,2.6,180,2"


def escena(nombre, jutsu, *extra, vista=FUERA, fotos=(8, 10, 12, 16, 20, 28, 40, 60, 100), antes=(CERCA, MEDIO, LEJOS)):
    E.append({"nombre": nombre, "vista": vista, "fotos": list(fotos), "comandos": hielo.BASE + VIDA + ["dojutsuchakra setmax 20000", "dojutsuchakra full"]
              + list(antes) + [MIRA, "@5 ESTADO antes", "@9 dojutsujutsu cast " + jutsu, "@95 ESTADO despues"] + list(extra)})


SOLO = dict(antes=(), fotos=(12, 100))
APARTA = "@61 tp @s 0.5 200 0.5 180 0"
for vista, sufijo in ((LADO, ""), ("primera", "_primera")):
    escena("healing" + sufijo, "healing", vista=vista)
    # cura seguida: a los 61 aparta la vista; a los 95 ya no puede haber gastado mas que en ESTADO a los 75
    escena("mystical_palm" + sufijo, "mystical_palm", "@40 ESTADO a los 40", APARTA, "@75 ESTADO cortada", vista=vista, fotos=(8, 10, 12, 20, 28, 40, 60, 66, 75, 100))
    escena("regenerative_healing" + sufijo, "regenerative_healing", vista=vista if sufijo else FUERA)
    escena("wide_healing" + sufijo, "wide_healing", vista=vista if sufijo else "camara:-6,207,-4,-45,40", antes=(CERCA, MEDIO, LEJOS, ZOMBI))
    escena("creation_rebirth" + sufijo, "creation_rebirth", vista=vista if sufijo else CARA, antes=(), fotos=(8, 10, 12, 16, 22, 30, 40, 50, 60, 70, 100))
    escena("sustitucion" + sufijo, "substitution", "@30 execute if entity @e[type=item,distance=..30] run say HAY OBJETOS",
           vista=vista if sufijo else FUERA, fotos=(8, 10, 11, 12, 14, 16, 18, 20, 24, 40, 48, 51, 60, 100), antes=())
escena("healing_solo", "healing", **SOLO)                    # sin nadie: no se lanza ni gasta
escena("mystical_palm_solo", "mystical_palm", **SOLO)
escena("wide_healing_solo_zombi", "wide_healing", antes=(ZOMBI,), fotos=(12, 100))
escena("rebirth_sin_chakra_maximo", "creation_rebirth", antes=("dojutsuchakra setmax 9999", "dojutsuchakra full"), fotos=(12, 100))
escena("limpia_venenos", "creation_rebirth", *["@11 execute if entity @s[nbt={active_effects:[{id:\"minecraft:%s\"}]}] run say queda %s" % (x, x) for x in ("wither", "slowness")],
       antes=("effect give @s wither 30 0", "effect give @s slowness 30 0"), fotos=(12, 100))
E.append({"nombre": "limpiar", "vista": "primera", "fotos": [4], "comandos": hielo.BASE + ["gamerule naturalRegeneration true"]})
if __name__ == "__main__":
    # mystical_palm no: hay que ver lo que gasta
    ids = ["universal/healing", "universal/substitution"] + ["medical/" + j for j in ("regenerative_healing", "wide_healing", "creation_rebirth")]
    json.dump({"libres": ids, "escenas": E}, open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "djt417.json"), "w", encoding="utf8", newline="\n"),
              ensure_ascii=False, indent=1)
    print(len(E), "escenas")
