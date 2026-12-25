"""Cierre de la tanda de hielo: los cinco jutsus de dia y de noche, desde fuera y desde quien lanza, para las fotos y los videos.

    py -3 tools/pruebas/tanda_hielo.py && py -3 tools/pruebas/probar.py tools/pruebas/tanda_hielo.json
"""
import json, os

import djt409 as hielo
import djt410 as golem

E, VACA = list(hielo.E[:2]), hielo.VACA
V = golem.HUSK
# jutsu: camara de fuera, hasta que tick, cada cuantos, y lo que hay delante
PLAN = {"ice_rock_dome": ("camara:-9.5,207,-8,-43,30", 40, 1, []),
        "ice_spear": ("camara:7.5,204.5,0,48,14", 40, 1, [V % "6.5"]),
        "blizzard": ("camara:-7,203.5,3,-65,14", 46, 1, [V % "11.5"]),
        "frozen_waste": ("camara:-5,203,1.5,-60,24", 42, 1, [V % "5.5"]),
        "ice_golem": ("camara:-5.5,202.6,4.5,-75,14", 130, 2, [V % "14.5", "@104 damage %s 50 minecraft:generic" % golem.G])}
for hora in ("day", "midnight"):
    for jutsu, (fuera, fin, paso, delante) in PLAN.items():
        for vista, camara in (("fuera", fuera), ("primera", "primera")):
            E.append({"nombre": "%s_%s_%s" % (jutsu, "dia" if hora == "day" else "noche", vista), "vista": camara,
                      "fotos": list(range(8, fin, paso * (1 if vista == "fuera" else 2))),
                      "comandos": ["time set " + hora, "dojutsudojutsu deactivate"] + hielo.BASE + golem.LLANO + delante + ["@9 dojutsujutsu cast " + jutsu]})
E.append(golem.E[-1])
json.dump({"libres": ["ice/" + j for j in PLAN], "escenas": E}, open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "tanda_hielo.json"), "w", encoding="utf8"),
          ensure_ascii=False, indent=1)
print(len(E), sum(len(e["fotos"]) for e in E), "fotos", sum(max(e["fotos"]) + 13 for e in E) // 20, "s")
