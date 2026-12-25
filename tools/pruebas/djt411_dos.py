"""Escribe djt411_dos.json: Preta contra Blizzard, que se absorbe, y contra Frozen Waste, que no (DJT-411).

    py -3 tools/pruebas/djt411_dos.py && py -3 tools/pruebas/probar.py tools/pruebas/djt411_dos.json --loader neoforge --dos
"""
import json
import os

import djt501_dos as base

E = [base.E[0]]
CERCA, LADO = "camara:114.5,203.5,23.5,-80,18", "camara:113.5,204,26.5,-75,20"
HIELO = [base.testigo("dojutsunatures " + o) for o in ("grant wind", "grant water", "aff wind 500", "aff water 500", "kg grant ice")]


def escena(nombre, jutsu, lejos, fotos, preta=True, vista="primera", hora="day"):
    base.E.clear()
    # apagar el ojo quita la barrera de la escena anterior; con 60 de vida aguanta los dos golpes de Frozen Waste
    base.escena(nombre, HIELO + ["attribute @s generic.max_health base set 60", "effect give @s instant_health 1 9", "dojutsudojutsu deactivate",
                                 "@4 dojutsudojutsu activate rinnegan", "@6 dojutsudojutsu clearcd", "dojutsuchakra consume 89000", "@15 ESTADO antes"]
                + (["@20 " + base.PRETA] if preta else [])
                + ["@29 ESTADO con_barrera", "@30 " + base.TIRA + jutsu, "@%d ESTADO despues" % fotos[-1]], fotos, otro="120.5 200 %s 180 0" % lejos, vista=vista, hora=hora)
    E.extend(base.E)


escena("vict_blizzard_primera", "blizzard", 32.5, [36, 44, 48, 50, 52, 54, 58, 64])
escena("vict_blizzard_fuera", "blizzard", 32.5, [36, 44, 46, 48, 50, 52, 54, 58, 64], vista=LADO)
escena("vict_blizzard_noche", "blizzard", 32.5, [40, 48, 51, 54, 64], vista=LADO, hora="midnight")
escena("vict_blizzard_pegado", "blizzard", 23.5, [31, 33, 36, 40, 60], vista=CERCA)
escena("vict_blizzard_sin_preta", "blizzard", 32.5, [48, 52, 64], preta=False, vista=LADO)
escena("vict_frozen", "frozen_waste", 26.5, [36, 42, 46, 52, 60], vista=CERCA)
E[-1]["comandos"].append("@61 attribute @s generic.max_health base set 20")
json.dump({"libres": ["ice/blizzard", "ice/frozen_waste"], "escenas": E}, open(os.path.join(base.AQUI, "djt411_dos.json"), "w", encoding="utf-8"),
          ensure_ascii=False, indent=1)
print(len(E), "escenas")
