"""Escenas de Frozen Waste (DJT-409): py -3 tools/pruebas/djt409.py escribe djt409.json."""
import json, os

BASE = ["kill @e[type=!player]", "fill -12 196 -10 12 212 24 air", "fill -12 199 -10 12 199 24 grass_block", "tp @s 0.5 200 0.5 0 0", "effect clear @s"]
VACA = 'summon cow %s 200 %s {Silent:1b,PersistenceRequired:1b,Tags:["v"],NoAI:1b,attributes:[{id:"minecraft:generic.max_health",base:100}],Health:100f}'
LADO, FUERA = "camara:-6,203,3.5,-80,25", "camara:-4.5,204.5,-2,-40,35"
E = []


def escena(nombre, vista, fotos, *extra, jutsu="frozen_waste"):
    E.append({"nombre": nombre, "vista": vista, "fotos": fotos, "comandos": BASE + list(extra) + ["@9 dojutsujutsu cast " + jutsu]})


E.append({"nombre": "viajar", "vista": "primera", "fotos": [20], "comandos": [
    "gamemode spectator", "gamerule doMobSpawning false", "time set day", "weather clear", "forceload add -14 -12 14 40", "tp @s 0.5 205 0.5 0 0",
    "dojutsuchakra setmax 1000", "dojutsunatures grant wind", "dojutsunatures grant water", "dojutsunatures aff wind 500",
    "dojutsunatures aff water 500", "dojutsunatures kg grant ice"]})
E.append({"nombre": "escenario", "vista": "primera", "fotos": [12], "comandos": BASE + ["gamemode survival"]})
escena("lado", LADO, [10, 11, 12, 13, 14, 16, 18, 20, 22, 23, 24, 25, 26, 27, 28, 30, 34], "@36 ESTADO fin")
escena("primera", "primera", [10, 12, 14, 17, 20, 23, 25, 27, 29, 34])
escena("frente", "camara:0.5,201.6,9.5,180,15", [12, 16, 20, 27, 34])
escena("diagonal", "camara:-3,206,0,-50,45", [14, 20, 23, 27, 34], "tp @s 0.5 200 0.5 -45 0")
escena("escalones", LADO, [14, 20, 23, 34], "fill -3 200 3 3 200 9 stone", "fill -3 201 5 3 201 9 stone")
escena("precipicio", LADO, [16, 20, 23, 34], "fill -12 196 4 12 199 24 air")
escena("agua", LADO, [16, 20, 34], "fill -3 199 4 3 199 8 water")
escena("techo", LADO, [16, 20, 27, 34], "fill -1 202 -1 1 202 9 stone")
escena("cofre", FUERA, [16, 20, 34], "setblock 0 200 3 chest", "setblock 0 199 5 chest")
escena("vaca", LADO, [14, 18, 22, 27, 34], VACA % ("0.5", "4.5"), "@36 ESTADO vaca")
escena("muro", LADO, [16, 20, 27, 34], "fill -4 200 4 4 204 4 stone_bricks")
escena("noche", LADO, [16, 20, 23, 27, 34], "time set midnight")
escena("noche_primera", "primera", [16, 23, 34])
escena("lanza", "camara:8,202.5,6.5,90,0", [13, 14, 15, 16, 17, 18], "time set day", 'summon husk 0.5 200 6.5 {Silent:1b,PersistenceRequired:1b,Tags:["v"]}',
       jutsu="ice_spear")
if __name__ == "__main__":
    json.dump({"libres": ["ice/frozen_waste", "ice/ice_spear"], "escenas": E},
              open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "djt409.json"), "w", encoding="utf8"), ensure_ascii=False, indent=1)
    print(len(E), sum(len(e["fotos"]) for e in E))
