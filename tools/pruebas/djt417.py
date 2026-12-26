"""Medicos y Sustitucion (DJT-417, 418 y 419): a quien cura cada uno, cuanto, y donde sale el humo.

    py -3 tools/pruebas/djt417.py     escribe djt417.json

En "ESTADO", la vida de cada uno: cerca y lejos son vacas con 10 de 100; quien lanza empieza con 10 de 60.
"""
import json, os

import djt409 as hielo

E = [dict(hielo.E[0]), dict(hielo.E[1])]
E[0]["comandos"] = E[0]["comandos"] + ["dojutsuprogression xp medical 200000", "dojutsunatures aff yin 500"]
VACA = 'summon cow %s 200 %s {Silent:1b,PersistenceRequired:1b,NoAI:1b,Tags:["%s"],attributes:[{id:"minecraft:generic.max_health",base:100}],Health:10f}'
VIDA = ["gamerule naturalRegeneration false", "attribute @s minecraft:generic.max_health base set 60", "effect give @s instant_health 1 5 true",
        "damage @s 50 minecraft:generic"]
CERCA, MEDIO, LEJOS = VACA % ("0.5", "2.5", "cerca"), VACA % ("3.5", "5.5", "medio"), VACA % ("0.5", "10.5", "lejos")
FUERA = "camara:-5,203,-1,-50,20"


def escena(nombre, jutsu, *extra, vista=FUERA, fotos=(8, 10, 12, 16, 20, 28, 40, 60, 100), antes=(CERCA, MEDIO, LEJOS)):
    E.append({"nombre": nombre, "vista": vista, "fotos": list(fotos), "comandos": hielo.BASE + VIDA + ["dojutsuchakra full"] + list(antes)
              + ["@5 ESTADO antes", "@9 dojutsujutsu cast " + jutsu, "@95 ESTADO despues"] + list(extra)})


for j in ("healing", "mystical_palm", "regenerative_healing", "wide_healing", "creation_rebirth"):
    escena(j, j)
    escena(j + "_primera", j, vista="primera")
    escena(j + "_solo", j, antes=(), fotos=(12, 100))
escena("limpia_venenos", "creation_rebirth", *["@11 execute if entity @s[nbt={active_effects:[{id:\"minecraft:%s\"}]}] run say queda %s" % (x, x) for x in ("wither", "slowness")],
       antes=("effect give @s wither 30 0", "effect give @s slowness 30 0"), fotos=(12, 100))
for vista in (FUERA, "primera"):
    escena("sustitucion_" + ("fuera" if vista == FUERA else "primera"), "substitution", vista=vista, fotos=(8, 10, 11, 12, 14, 18, 24, 40, 50, 60, 100), antes=(CERCA,))
E.append({"nombre": "limpiar", "vista": "primera", "fotos": [4], "comandos": hielo.BASE + ["gamerule naturalRegeneration true"]})
if __name__ == "__main__":
    ids = ["universal/healing", "universal/substitution"] + ["medical/" + j for j in ("mystical_palm", "regenerative_healing", "wide_healing", "creation_rebirth")]
    json.dump({"libres": ids, "escenas": E}, open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "djt417.json"), "w", encoding="utf8", newline="\n"),
              ensure_ascii=False, indent=1)
    print(len(E), "escenas")
