"""El hielo de jutsu de Ice Rock Dome (DJT-415) y de Frozen Waste (DJT-416), y lo que cuestan varias cupulas a la vez.

    py -3 tools/pruebas/djt415.py     escribe djt415.json, djt415_coste.json y djt415_sale y _vuelve (estos dos, seguidos)
"""
import json, os

import djt412 as p

AQUI = os.path.dirname(os.path.abspath(__file__))
E = [dict(x) for x in p.E[:2]]
p.E.clear()
BASE = p.hielo.BASE + ["dojutsudojutsu deactivate"]
FUERA, HAY, NO = "camara:-9.5,207,-8,-43,30", "execute if block %d %d %d dojutsu:%s", "execute unless block %d %d %d dojutsu:%s"
SIN_OBJETOS = "execute unless entity @e[type=item,nbt=!{Item:{id:\"minecraft:leather\"}},nbt=!{Item:{id:\"minecraft:beef\"}}]"  # lo de la vaca de antes no cuenta


def escena(nombre, jutsu, vista, fotos, *extra, hora="day", antes=()):
    E.append({"nombre": nombre, "vista": vista, "fotos": list(fotos), "comandos": BASE + ["time set " + hora, "dojutsuchakra full"] + list(antes)
              + ["@9 dojutsujutsu cast " + jutsu] + list(extra)})


D, F = "ice_rock_dome", "frozen_waste"
VACA = p.hielo.VACA
escena("cupula_dia", D, FUERA, (11, 14, 17, 20, 23, 30), "@28 " + HAY % (4, 200, 0, D), "@28 " + HAY % (-1, 201, 4, D + "_plate"), antes=[VACA % ("5.5", "7.5")])
escena("cupula_dentro", D, "primera", (14, 20, 30), antes=["setblock 0 200 9 oak_log", VACA % ("2.5", "8.5")])
escena("cupula_dentro_alto", D, "primera", (30,), "@25 tp @s 0.5 200 0.5 30 -50")
escena("cupula_dentro_noche", D, "primera", (30,), hora="midnight")
escena("cupula_noche", D, FUERA, (17, 30), hora="midnight")
escena("cupula_picada", D, "camara:1.5,202.5,11,175,12", (24, 30, 40), *["@26 setblock %d %d 4 air destroy" % (x, y) for x in (0, 1) for y in (200, 201)], "@35 " + SIN_OBJETOS)
escena("cupula_ladera", D, FUERA, (30,), antes=["fill -12 200 2 12 200 12 stone", "fill -12 199 -10 -3 199 0 air", "fill -12 198 -10 -3 198 0 dirt"])
escena("cupula_techo", D, FUERA, (30,), antes=["fill -6 204 -6 6 204 6 oak_planks"])
escena("cupula_derrite", D, FUERA, (118, 122, 126, 130, 134, 138, 146), "@144 " + NO % (4, 200, 0, D), "@144 " + SIN_OBJETOS)
escena("picos_dia", F, p.hielo.LADO, (12, 16, 20, 22, 23, 24, 25, 26, 27, 28, 34), "@32 " + HAY % (0, 200, 3, F), "@32 " + HAY % (0, 200, 5, F))
escena("picos_primera", F, "primera", (16, 23, 27, 34))
escena("picos_diagonal", F, "camara:-3,206,0,-50,45", (22, 34), antes=["tp @s 0.5 200 0.5 -37 0"])
escena("picos_noche", F, p.hielo.LADO, (22, 34), hora="midnight")
escena("picos_vaca", F, p.hielo.LADO, (22, 26, 28, 34), antes=[VACA % ("0.5", "4.5")])
escena("picos_picado", F, p.hielo.LADO, (34, 40), "@36 setblock 0 200 3 air destroy", "@39 " + SIN_OBJETOS)
escena("picos_derrite", F, p.hielo.LADO, (118, 122, 125, 128, 131, 134, 137, 146), "@144 " + NO % (0, 200, 3, F), "@144 " + NO % (0, 200, 5, F), "@144 " + SIN_OBJETOS)
E.append({"nombre": "limpiar", "vista": "primera", "fotos": [4], "comandos": p.hielo.BASE})


def jutsu(nombre, melt=100, **mas):
    d = json.load(open(os.path.join(AQUI, "../../common/src/main/resources/data/dojutsu/jutsu/ice/%s.json" % nombre), encoding="utf8"))
    d.update(chakraCost=0, cooldownTicks=0)
    for k in ("cells", "trailModel"):
        if k in d["effectParams"]:
            d["effectParams"][k].update(meltTicks=melt)
    return d


def escribe(nombre, escenas, **datos):
    json.dump({"datapack": datos, "escenas": escenas}, open(os.path.join(AQUI, nombre + ".json"), "w", encoding="utf8", newline="\n"), ensure_ascii=False, indent=1)


if __name__ == "__main__":
    nuevos = lambda melt: {"jutsu/ice/%s.json" % j: jutsu(j, melt) for j in (D, F)}
    escribe("djt415", E, **nuevos(100))
    # guardar y volver a entrar
    puestos = [HAY % (4, 200, 0, D), HAY % (-1, 201, 4, D + "_plate"), HAY % (0, 200, 11, F)]
    escribe("djt415_sale", [E[0], {"nombre": "deja", "vista": "primera", "fotos": [70], "comandos": BASE + [
        "@9 dojutsujutsu cast " + D, "@30 tp @s 0.5 200 7.5 0 0", "@34 dojutsujutsu cast " + F] + ["@68 " + c for c in puestos]}], **nuevos(600))
    escribe("djt415_vuelve", [{"nombre": "sigue", "vista": "camara:-9.5,207,-2,-43,30", "fotos": [30], "comandos": ["@25 " + c for c in puestos]},
                              {"nombre": "ya_no", "vista": FUERA, "fotos": [660], "comandos": ["@655 " + c.replace(" if ", " unless ") for c in puestos]}], **nuevos(600))
    # el coste: nueve cupulas a la vista; "ice_spear" hace aqui la de antes, de bloques
    vieja = jutsu(D)
    vieja.update(id="ice_spear")
    vieja["effectParams"].update(block="minecraft:packed_ice")
    vieja["effectParams"]["cells"] = {"shape": "dome", "plate": "minecraft:glass", "riseTicks": 12}
    coste = [E[0]]
    for ronda in (1, 2):
        for caso, id_ in (("nada", None), ("nuevas", D), ("de_antes", "ice_spear")):
            lanza = [c for i in range(9) if id_ for c in ("@%d tp @s %d.5 200 %d.5 0 0" % (30 + 4 * i, i % 3 * 11 - 11, i // 3 * 11), "@%d dojutsujutsu cast %s" % (32 + 4 * i, id_))]
            coste.append({"nombre": "fps_%s_ronda%d" % (caso, ronda), "vista": "camara:0.5,209,-14,0,28", "fotos": [205], "comandos": [
                "SINTOPE", "kill @e[type=!player]", "gamemode creative @s", "fill -18 200 -8 18 208 30 air", "fill -18 199 -8 18 199 30 grass_block"]
                + lanza + ["@80 tp @s 0.5 200 -12 0 0"] + ["@%d FPS" % t for t in range(110, 201, 15)] + ["@200 tick query"]})
    escribe("djt415_coste", coste + [{"nombre": "limpiar", "vista": "primera", "fotos": [4], "comandos": ["fill -18 200 -8 18 208 30 air", "gamemode survival @s"]}],
            **{"jutsu/ice/ice_rock_dome.json": jutsu(D, 2000), "jutsu/ice/ice_spear.json": vieja})
