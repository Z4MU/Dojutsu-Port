"""El hielo de jutsu (DJT-414): se ve, encierra, se pica por trozos, se derrite solo y tambien tras estar la zona descargada.

    py -3 tools/pruebas/djt414.py     escribe djt414.json
"""
import json, os

import djt412 as p

E = [dict(x) for x in p.E[:2]]
p.E.clear()
M = p.bicho("m", 0.5, 6.5)
CERCA, HAY, NO = "camara:-5,203.5,1.5,-50,12", "execute if block %d %d %d dojutsu:ice_spear", "execute unless block %d %d %d dojutsu:ice_spear"
RAPIDO = {"meltTicks": 100}


def escena(nombre, *extra, vista=CERCA, fotos=(11, 13, 15, 16, 17, 18, 24, 40), hora="day", antes=()):
    E.append({"nombre": nombre, "vista": vista, "fotos": list(fotos), "comandos": p.hielo.BASE + ["time set " + hora, "tp @s 0.5 200 0.5 0 0", "dojutsuchakra full", "dojutsudojutsu deactivate", M]
              + list(antes) + ["@9 dojutsujutsu cast ice_spear"] + list(extra)})


escena("dia", "@30 " + HAY % (0, 200, 6), "@30 " + HAY % (1, 201, 7))
escena("primera", vista="primera")
escena("noche", hora="midnight")
escena("otro_lado", vista="camara:6,205,12,140,25", fotos=(18, 40))
escena("dentro", "@25 tp @s 0.5 200 6.5 0 0", "@24 kill @e[tag=m]", "@29 ESTADO asfixia", "@58 ESTADO asfixia", vista="primera", fotos=(28, 40, 60))
escena("picado", "@20 setblock 0 201 5 air destroy", "@20 setblock 0 200 5 air destroy", "@30 " + NO % (0, 201, 5), "@30 " + HAY % (1, 201, 5), "@30 execute unless entity @e[type=item,nbt=!{Item:{id:\"minecraft:rotten_flesh\"}}]",
       fotos=(19, 24, 40), vista="camara:0.5,202,0.5,0,8")
escena("techo", fotos=(18, 40), antes=("fill -3 203 3 3 203 9 stone",))
escena("ladera", fotos=(18, 40), antes=("fill -3 200 7 3 200 9 stone",))
# se derrite a los 5 segundos: las esquirlas, de arriba abajo
escena("se_derrite", "@110 " + HAY % (0, 200, 6), "@140 " + NO % (0, 200, 6), "@140 " + NO % (0, 206, 6), "@140 execute unless entity @e[type=item,nbt=!{Item:{id:\"minecraft:rotten_flesh\"}}]",
       "@140 execute unless block 0 200 6 water", fotos=(110, 116, 119, 122, 125, 128, 134, 142))
# lejos del punto de aparicion, que no se descarga nunca: se va antes de que se derrita y vuelve despues
CAMPO = ["fill 990 196 -10 1012 212 24 air", "fill 990 199 -10 1012 199 24 grass_block", 'summon husk 1000.5 200 6.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:["m"]}']
ALLI = "tp @s 1000.5 200 0.5 0 0"
E.append({"nombre": "lejos", "vista": "primera", "fotos": [150, 290, 350], "comandos": ["kill @e[type=!player]", "forceload add 990 -10 1012 24", "@118 forceload remove 990 -10 1012 24", "effect give @s resistance 60 4 true", "tp @s 1000.5 230 0.5 0 0"]
          + ["@120 " + c for c in CAMPO] + ["@124 " + ALLI, "@130 dojutsujutsu cast ice_spear", "@150 " + HAY % (1000, 200, 6), "@152 tp @s 4000.5 230 0.5",
             "@290 execute unless loaded 1000 200 6", "@295 " + ALLI, "@345 " + NO % (1000, 200, 6), "@345 " + NO % (1000, 206, 6)]})
E.append({"nombre": "limpiar", "vista": "primera", "fotos": [4], "comandos": p.hielo.BASE})
if __name__ == "__main__":
    aqui = os.path.dirname(os.path.abspath(__file__))
    d = json.load(open(os.path.join(aqui, "../../common/src/main/resources/data/dojutsu/jutsu/ice/ice_spear.json"), encoding="utf8"))
    d.update(chakraCost=0, cooldownTicks=0)
    d["effectParams"]["cells"].update(RAPIDO)
    json.dump({"datapack": {"jutsu/ice/ice_spear.json": d}, "escenas": E}, open(os.path.join(aqui, "djt414.json"), "w", encoding="utf8"), ensure_ascii=False, indent=1)
    # guardar y volver a entrar: una partida lo deja puesto y se cierra; la siguiente lo encuentra y espera a que se derrita
    d["effectParams"]["cells"]["meltTicks"] = 500
    sale = [E[0], {"nombre": "deja", "vista": "primera", "fotos": [52], "comandos": ["kill @e[type=!player]", "tp @s 1000.5 230 0.5 0 0"] + ["@30 " + c for c in CAMPO]
                   + ["@34 " + ALLI, "@40 dojutsujutsu cast ice_spear", "@50 " + HAY % (1000, 206, 6)]}]
    vuelve = [{"nombre": "sigue", "vista": "primera", "fotos": [30], "comandos": [ALLI, "@25 " + HAY % (1000, 200, 6), "@25 " + HAY % (1000, 206, 6)]},
              {"nombre": "ya_no", "vista": "primera", "fotos": [560], "comandos": [ALLI, "@555 " + NO % (1000, 200, 6), "@555 " + NO % (1000, 206, 6)]}]
    for nombre, escenas in (("djt414_sale", sale), ("djt414_vuelve", vuelve)):
        json.dump({"datapack": {"jutsu/ice/ice_spear.json": d}, "escenas": escenas}, open(os.path.join(aqui, nombre + ".json"), "w", encoding="utf8"), indent=1)
    print(len(E), "escenas")
