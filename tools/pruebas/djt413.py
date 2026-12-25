"""Punteria de Rock Gun, Rising Water Slicer, Water Severing Wave, Wind Torpedo y Kirin (DJT-413): py -3 tools/pruebas/djt413.py

Como en djt412: "m" es el mirado; "o", otro mas cerca a un lado. Lo que no se cumple sale como COMANDO FALLIDO.
"""
import json, os

import djt412 as p

E = [dict(x) for x in p.E[:2]]
E[0]["comandos"] = E[0]["comandos"] + ["dojutsunatures grant " + n for n in ("earth", "lightning")] + ["dojutsunatures aff %s 500" % n for n in ("earth", "lightning")]
p.E.clear()
LADO, FUERA = p.bicho("o", 3.0, 3.5), "camara:-7,207,1,-55,30"
for jutsu in ("rock_gun", "rising_water_slicer", "water_severing_wave", "wind_torpedo"):
    lento = jutsu in ("rising_water_slicer", "wind_torpedo")
    fotos = (22, 32, 42, 53) if lento else (13, 15, 17, 53)
    p.escena(jutsu + "_dos", jutsu, [p.bicho("m", 0.5, 9.5), LADO, p.bicho("d", 0.5, -0.8, "cow")], "m", "od", fotos=fotos, vista=FUERA, fin=50)
    p.escena(jutsu + "_primera", jutsu, [p.bicho("m", 0.5, 9.5), LADO], "m", "o", fotos=fotos, vista="primera", fin=50)
    p.escena(jutsu + "_muro", jutsu, [p.bicho("m", 0.5, 7.5), "fill -4 200 6 4 204 6 stone_bricks"], "", "m", fotos=(50,), fin=47)
p.E.append({"nombre": "tormenta", "vista": "primera", "fotos": [125], "comandos": p.hielo.BASE + ["weather thunder"]})
p.escena("kirin_dos", "kirin", [p.bicho("m", 0.5, 12.5), p.bicho("n", 4.5, 12.5), p.bicho("o", 4.0, 5.0)], "mn", "o", fotos=(14, 24, 31, 40, 53), vista="camara:-14,207,6,-75,12", fin=50)
p.escena("kirin_primera", "kirin", [p.bicho("m", 0.5, 12.5), LADO], "m", "o", fotos=(14, 24, 31, 53), vista="primera", fin=50)
p.escena("kirin_lejos", "kirin", [p.bicho("m", 0.5, 19.5)], "m", "", fotos=(53,), vista="primera", fin=50)
p.escena("kirin_demasiado", "kirin", [p.bicho("m", 0.5, 22.5)], "", "m", fotos=(53,), vista="primera", fin=50)
p.escena("kirin_nadie", "kirin", [LADO], "", "o", fotos=(53,), vista="primera", fin=50)
for e in p.E:
    e["comandos"] = [c for c in e["comandos"] if c != "weather clear"]
p.E.append({"nombre": "limpiar", "vista": "primera", "fotos": [4], "comandos": p.hielo.BASE + ["weather clear"]})
aqui = os.path.dirname(os.path.abspath(__file__))
d = json.load(open(os.path.join(aqui, "../../common/src/main/resources/data/dojutsu/jutsu/lightning/kirin.json"), encoding="utf8"))
d["cooldownTicks"] = 0  # con su coste: hay que ver que sin mirar a nadie no gasta
json.dump({"libres": ["earth/rock_gun", "water/rising_water_slicer", "water/water_severing_wave", "wind/wind_torpedo"],
           "datapack": {"jutsu/lightning/kirin.json": d}, "escenas": E + p.E}, open(os.path.join(aqui, "djt413.json"), "w", encoding="utf8"), ensure_ascii=False, indent=1)
print(len(E + p.E), "escenas")
