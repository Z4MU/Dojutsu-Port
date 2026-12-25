"""Cuanto dano recibe un blanco quieto, antes y despues de poder apuntar (DJT-413). Escribe djt413_antes.json y djt413_despues.json.

"antes" son los mismos jutsus con los datos de 430485d, con otro nombre (viejo_...). La cuenta la hace la vida de quien recibe: de 400.
"""
import json, os, subprocess

import djt409 as hielo

AQUI = os.path.dirname(os.path.abspath(__file__))
DATOS = "common/src/main/resources/data/dojutsu/jutsu/"
JUTSUS = {"ice/blizzard": (3, 6, 10), "ice/frozen_waste": (1.5, 3, 4, 5), "wind/wind_torpedo": (1.5, 2, 2.5, 3, 6, 10), "water/rising_water_slicer": (2, 3, 3.5, 4, 6, 10),
          "water/water_severing_wave": (3, 6, 10), "earth/rock_gun": (3, 6, 10)}
VIDA = 'attributes:[{id:"minecraft:generic.max_health",base:400}],Health:400f'


def escenas(prefijo):
    e = [dict(x) for x in hielo.E[:2]]
    e[0]["comandos"] = e[0]["comandos"] + ["dojutsunatures grant earth", "dojutsunatures aff earth 500"]
    for ruta, lejos in JUTSUS.items():
        casos = [("a%s" % str(d).replace(".", "_"), "husk", d) for d in lejos]
        casos += [("pegado", "husk", 1), ("grande", "ravager", 3 if "frozen" in ruta else 6)]
        for caso, tipo, d in casos:
            jutsu = prefijo + ruta.split("/")[1]
            e.append({"nombre": jutsu + "__" + caso, "vista": "primera", "fotos": [64], "comandos": hielo.BASE + ["time set day",
                      "tp @s 0.5 200 0.5 0 0", 'summon %s 0.5 200 %s {Silent:1b,NoAI:1b,PersistenceRequired:1b,Tags:["m"],Rotation:[180f,0f],%s}'
                      % (tipo, 0.5 + d, VIDA), "@9 dojutsujutsu cast " + jutsu, "@62 data get entity @e[tag=m,limit=1] Health"]})
    return e


if __name__ == "__main__":
    viejos = {}
    for ruta in JUTSUS:
        d = json.loads(subprocess.run(["git", "show", "430485d:" + DATOS + ruta + ".json"], capture_output=True, check=True).stdout)
        d.update(id="viejo_" + d["id"], chakraCost=0, cooldownTicks=0)
        carpeta, nombre = ruta.split("/")
        viejos["jutsu/%s/viejo_%s.json" % (carpeta, nombre)] = d
    json.dump({"datapack": viejos, "escenas": escenas("viejo_")}, open(os.path.join(AQUI, "djt413_antes.json"), "w", encoding="utf8"), indent=1)
    json.dump({"libres": list(JUTSUS), "escenas": escenas("")}, open(os.path.join(AQUI, "djt413_despues.json"), "w", encoding="utf8"), indent=1)
