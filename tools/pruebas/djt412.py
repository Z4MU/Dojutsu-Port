"""Punteria de los tres de hielo (DJT-412): py -3 tools/pruebas/djt412.py escribe djt412.json.

"m" es el blanco al que se mira y "o" otro mas cerca, a un lado. Si algo no se cumple, registro.txt dice COMANDO FALLIDO.
"""
import json, os

import djt409 as hielo

E = [e for e in hielo.E[:2]]
VIDA = 'attributes:[{id:"minecraft:generic.max_health",base:200}],Health:200f'
FUERA = "camara:-6,205,1,-55,28"
INTACTO, HERIDO = "execute if entity @e[tag=%s,nbt={Health:200f}]", "execute if entity @e[tag=%s] unless entity @e[tag=%s,nbt={Health:200f}]"


def bicho(marca, x, z, tipo="husk", y=200):
    return 'summon %s %s %s %s {Silent:1b,NoAI:1b,PersistenceRequired:1b,Tags:["%s"],Rotation:[180f,0f],%s}' % (tipo, x, y, z, marca, VIDA)


def escena(nombre, jutsu, bichos, herido=(), intacto=(), extra=(), fotos=(14, 22, 30, 47), vista=FUERA, fin=44, mira="0"):
    E.append({"nombre": nombre, "vista": vista, "fotos": list(fotos), "comandos": hielo.BASE + ["time set day", "tp @s 0.5 200 0.5 %s 0" % mira, "dojutsuchakra full"]
              + list(bichos) + ["@7 ESTADO antes", "@9 dojutsujutsu cast " + jutsu] + ["@%d " % fin + HERIDO % (m, m) for m in herido]
              + ["@%d " % fin + INTACTO % m for m in intacto] + ["@%d data get entity @e[tag=%s,limit=1] Health" % (fin, m) for m in herido]
              + ["@%d ESTADO despues" % fin] + list(extra)})


def hielo_en(x, z, si=True):
    return "@40 execute %s block %d 200 %d packed_ice" % ("if" if si else "unless", x, z)


LADO = bicho("o", 3.5, 3.5)
escena("blizzard_dos", "blizzard", [bicho("m", 0.5, 8.5), LADO], "m", "o")
escena("blizzard_primera", "blizzard", [bicho("m", 0.5, 8.5), LADO], "m", "o", vista="primera")
escena("blizzard_animales", "blizzard", [bicho("m", 0.5, 8.5), bicho("o", 1.5, 0.5, "cow"), bicho("d", 0.5, -0.6, "cow")], "m", "od")
escena("blizzard_pegado", "blizzard", [bicho("m", 0.5, 2.0), bicho("d", 0.5, -0.6, "cow")], "m", "d")
escena("blizzard_abre", "blizzard", [bicho("m", 0.5, 8.5), bicho("n", 2.5, 8.5), bicho("o", 4.5, 8.5)], "mn", "o")
escena("blizzard_muro", "blizzard", [bicho("m", 0.5, 7.5), "fill -4 200 6 4 204 6 stone_bricks"], "", "m")
escena("blizzard_lejos", "blizzard", [bicho("m", 0.5, 11.5)], "m", "")
escena("frozen_dos", "frozen_waste", [bicho("m", 0.5, 4.5), bicho("o", 3.0, 2.5)], "m", "o")
escena("frozen_primera", "frozen_waste", [bicho("m", 0.5, 4.5), bicho("o", 3.0, 2.5)], "m", "o", vista="primera")
escena("frozen_pegado", "frozen_waste", [bicho("m", 0.5, 2.0), bicho("d", 0.5, -0.6, "cow"), bicho("o", 2.0, 0.5, "cow")], "m", "do")
escena("frozen_diagonal", "frozen_waste", [bicho("m", -2.3, 3.3), bicho("o", 0.5, 3.5)], "m", "o", mira="45")
escena("frozen_escalon", "frozen_waste", [bicho("m", 0.5, 4.5, y=201), "fill -4 200 3 4 200 9 stone"], "m", "")
escena("lanza_dos", "ice_spear", [bicho("m", 0.5, 8.5), LADO], "", "o", [hielo_en(0, 8), hielo_en(3, 3, False)])
escena("lanza_primera", "ice_spear", [bicho("m", 0.5, 8.5), LADO], "", "o", [hielo_en(0, 8), hielo_en(3, 3, False)], vista="primera")
escena("lanza_nadie", "ice_spear", [LADO], "", "o", [hielo_en(3, 3, False)], vista="primera")
escena("lanza_muro", "ice_spear", [bicho("m", 0.5, 7.5), "fill -4 200 4 4 204 4 stone_bricks"], "", "m", [hielo_en(0, 7, False)])
escena("lanza_lejos", "ice_spear", [bicho("m", 0.5, 12.5)], "", "m", [hielo_en(0, 12, False)])
E.append({"nombre": "limpiar", "vista": "primera", "fotos": [4], "comandos": hielo.BASE})
if __name__ == "__main__":
    # Ice Spear cuesta lo suyo, sin espera: hay que ver que sin mirar a nadie no gasta
    lanza = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../common/src/main/resources/data/dojutsu/jutsu/ice/ice_spear.json"), encoding="utf8"))
    lanza["cooldownTicks"] = 0
    json.dump({"libres": ["ice/blizzard", "ice/frozen_waste"], "datapack": {"jutsu/ice/ice_spear.json": lanza}, "escenas": E},
              open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "djt412.json"), "w", encoding="utf8"), ensure_ascii=False, indent=1)
    print(len(E), "escenas")
