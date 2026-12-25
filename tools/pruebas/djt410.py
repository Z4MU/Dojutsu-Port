"""Escenas del aspecto del Ice Golem (DJT-410): py -3 tools/pruebas/djt410.py escribe djt410.json. Lo que hace el golem se prueba en djt405."""
import json, os

import djt409 as hielo

E = [e for e in hielo.E[:2]]
CERCA, G = "camara:3.2,201.7,5.2,140,8", "@e[type=dojutsu:ice_golem,limit=1]"
LLANO = ["fillbiome -12 196 -10 12 212 24 plains", "weather clear", "difficulty normal"]
HUSK = 'summon husk 0.5 200 %s {Silent:1b,NoAI:1b,PersistenceRequired:1b,Tags:["v"],Rotation:[180f,0f],attributes:[{id:"minecraft:generic.max_health",base:200}],Health:200f}'


def escena(nombre, vista, fotos, *extra, hora="day"):
    E.append({"nombre": nombre, "vista": vista, "fotos": fotos,
              "comandos": ["time set " + hora] + hielo.BASE + LLANO + ["@8 dojutsujutsu cast ice_golem"] + list(extra)})


for hora in ("day", "midnight"):
    escena("sale_" + hora, CERCA, [9, 11, 13, 15, 17, 19, 24], hora=hora)
    escena("muere_" + hora, CERCA, [30, 32, 34, 36, 38, 41, 44, 48], "@30 damage %s 50 minecraft:player_attack by @s" % G,
           "@50 execute unless entity %s unless entity @e[type=item] run say NI RESTOS NI BOTIN" % G, hora=hora)
    escena("anda_y_tira_" + hora, "camara:-5.5,202.6,5.5,-80,14", list(range(22, 74, 4)), HUSK % "15.5", hora=hora)
escena("tira_cerca", "camara:-2.6,201.6,6.6,-140,4", list(range(28, 66, 2)), HUSK % "10.5")
escena("primera", "primera", [9, 12, 16, 22, 30])
escena("lados", "camara:0.5,201.4,6.5,180,4", [30, 32, 34, 36], "@29 tp %s 0.5 200 2.5 0 0" % G, "@31 tp %s 0.5 200 2.5 90 0" % G, "@33 tp %s 0.5 200 2.5 180 0" % G)
E.append({"nombre": "limpiar", "vista": "primera", "fotos": [4], "comandos": hielo.BASE + LLANO + ["time set day"]})
if __name__ == "__main__":
    json.dump({"libres": ["ice/ice_golem"], "escenas": E}, open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "djt410.json"), "w", encoding="utf8"),
              ensure_ascii=False, indent=1)
    print(len(E), sum(len(e["fotos"]) for e in E))
