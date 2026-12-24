"""Escribe djt500_dos.json: quien esta clavado no puede saltar, y un golpe tira al agua a quien camina sobre ella (DJT-500).

    py -3 tools/pruebas/djt500_dos.py && py -3 tools/pruebas/probar.py tools/pruebas/djt500_dos.json --loader neoforge --dos

Quien juega mantiene pulsado el salto ("salta" en el nombre de la escena); lo que sube se lee en las lineas TRAZA.
"""
import json
import os

AQUI = os.path.dirname(os.path.abspath(__file__))
E = [json.load(open(os.path.join(AQUI, "djt390_dos.json"), encoding="utf-8"))["escenas"][0]]


def testigo(orden):
    return "execute as Testigo at @s run " + orden


def listo(ojo, quien):
    return [quien(o) for o in ("dojutsudojutsu clearcd", "dojutsuchakra full", "dojutsudojutsu strain 0", "dojutsudojutsu use %s 216000" % ojo[0], "dojutsudojutsu activate " + ojo[1])]


SHISUI, TENSEIGAN = ("sharingan", "mangekyo_shisui"), ("tenseigan", "tenseigan")
BEAMS = testigo("dojutsudojutsu cast beams_of_light")


def escena(nombre, comandos, fotos, yo="0.5 200 0.5 0 0", otro="0.5 200 6.5 180 0", quien=testigo, ojo=SHISUI, vista="primera"):
    E.append({"nombre": nombre, "vista": vista, "yaw": 0, "pitch": 0, "fotos": fotos, "comandos": [
        "execute in overworld run tp @s " + yo, "execute in overworld run tp Testigo " + otro, "time set day", "PANTALLA full", "CHAT HIDDEN",
        "dojutsuchakra setmax 90000", "dojutsuchakra full",
        "kill @e[type=!player]", "clear @a", "effect clear @a", "effect give @a instant_health 1 5"] + listo(ojo, quien) + comandos})


HOYO = ["fill 20 180 0 30 199 10 stone", "fill 21 191 1 29 199 9 water"]  # once de lado, nueve de agua hasta el borde
escena("salta_vict_suelo", ["@5 " + BEAMS, "@30 MANOS clavado"], [40, 90])
escena("salta_vict_con_salto_iv", ["effect give @s jump_boost 30 3 true", "effect give @s resistance 30 4 true", "@5 " + BEAMS], [40, 90])
escena("andando_salta_vict_borde", ["fill -30 200 0 -26 215 8 air", "fill -30 215 0 -26 215 4 stone", "@1 " + BEAMS, "@58 tp @s 0.5 200 0.5 0 0"], [40, 58], yo="-27.5 216 4.0 0 0", otro="-29.5 216 2.5 -90 0")
escena("salta_vict_agua_honda", HOYO + ["dojutsuchakra setmax 100", "@30 " + BEAMS], [40, 90], yo="25.5 194 5.5 0 0", otro="25.5 200 -1.5 0 0")
escena("salta_vict_charco", ["fill 21 191 1 29 198 9 stone", "fill 21 199 1 29 199 9 water[level=5]", "dojutsuchakra setmax 100", "@5 " + BEAMS], [40, 90], yo="25.5 199 5.5 0 0", otro="25.5 200 -1.5 0 0")
escena("salta_vict_uno_mismo", ["@5 dojutsudojutsu victim beams_of_light"], [40, 90], otro="0.5 200 30.5 180 0")
escena("salta_vict_kinrin", ["@5 dojutsudojutsu cast kinrin_tensei_baku", "@12 MANOS clavado"], [40, 140], otro="8.5 200 -6.5 0 0", quien=str, ojo=TENSEIGAN)
escena("salta_vict_kinrin_choca", ["fill -2 200 6 3 204 6 stone", "@5 dojutsudojutsu cast kinrin_tensei_baku", "@40 MANOS suelto", "@90 fill -2 200 6 3 204 6 air"], [30, 91], otro="8.5 200 -6.5 0 0", quien=str, ojo=TENSEIGAN)
escena("vict_slime", ["summon slime 0.5 200 3.5 {Size:1,Health:200f,attributes:[{id:\"generic.max_health\",base:200}],Tags:[\"v\"]}", "@40 " + BEAMS], [60, 120], yo="0.5 200 -8.5 0 0")
escena("vict_cava", ["setblock 1 201 3 dirt", "@5 " + BEAMS, "@10 HAZ EMPIEZA 1 201 3", "@50 HAZ ACABA 1 201 3", "@52 MANOS clavado", "@75 setblock 1 201 3 dirt", "@80 HAZ EMPIEZA 1 201 3", "@110 HAZ ACABA 1 201 3", "@112 MANOS suelto", "@114 setblock 1 201 3 air"], [40, 115])
escena("salta_vict_muerte", ["@5 " + BEAMS, "@20 kill @s", "@50 MANOS luego"], [40, 90])
escena("salta_vict_dimension", ["@5 " + BEAMS, "@20 execute in the_nether run tp @s 0.5 100 -4.5 0 0", "@40 MANOS luego"], [40, 90])
escena("vict_desconexion", ["@5 dojutsudojutsu cast beams_of_light", "@10 MANOS Testigo dentro", "@12 ECHAR", "@115 MANOS Testigo vuelto"], [11, 116], quien=str)
# andar sobre el agua: un golpe hunde, sea de quien sea
AGUA = {"yo": "25.5 200 5.5 0 0", "otro": "25.5 200 -1.5 0 0"}
escena("vict_agua_golpe", HOYO + ["@20 damage @s 1", "@60 MANOS luego"], [18, 24, 30, 60], **AGUA)
escena("andando_vict_agua_empujon", HOYO + ["@12 damage @s 1 mob_attack by Testigo"], [10, 18, 60], yo="25.5 200 2.5 0 0", otro="25.5 200 -1.5 0 0")

json.dump({"escenas": E}, open(os.path.join(AQUI, "djt500_dos.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print(len(E), "escenas", sum(max(e["fotos"]) + 13 for e in E) // 20, "s")
