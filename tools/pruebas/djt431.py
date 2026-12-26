"""Madera de combate (DJT-431 a 434): Wood Dome, Great Spear Tree, Tree Bind y Great Forest.

    py -3 tools/pruebas/djt431.py    escribe djt431.json, djt431_corto.json, djt431_dos.json (con --dos), y djt431_sale.json y djt431_vuelve.json (seguidas)

Las comprobaciones son "execute if/unless": COMANDO FALLIDO solo es lo correcto en las escenas que acaban en _no.
"""
import json, os

import djt409 as hielo
import djt410 as golem

AQUI = os.path.dirname(os.path.abspath(__file__))
KG = ["dojutsunatures grant earth", "dojutsunatures grant water", "dojutsunatures aff earth 500", "dojutsunatures aff water 500", "dojutsunatures kg grant wood"]
DOMO, LANZA, ATA, RAMAS = "wood_dome", "great_spear_tree", "tree_bind_flourishing_burial", "great_forest"
NADA_SUELTO = "execute unless entity @e[type=item]"
V = golem.HUSK
# los de la escena anterior mueren lejos: ni cadaver, ni humo, ni botin
LIMPIA = ["execute as @e[type=!player] at @s run tp @s ~ ~-400 ~"] + hielo.BASE + golem.LLANO + ["time set day", "gamemode survival"]


def hay(x, y, z, bloque, no=False):
    return "execute %s block %s %s %s %s" % ("unless" if no else "if", x, y, z, bloque)


def bicho(tipo, x, z, nota="v", mas=""):
    return 'summon %s %s 200 %s {Silent:1b,PersistenceRequired:1b,Tags:["v","%s"],Rotation:[180f,0f]%s}' % (tipo, x, z, nota, mas)


viajar = dict(hielo.E[0], comandos=hielo.E[0]["comandos"] + ["gamerule doMobLoot false", "gamerule doDaylightCycle false"] + KG)
E = [viajar, dict(hielo.E[1])]


def escena(nombre, vista, fotos, *comandos, pitch=0):
    E.append({"nombre": nombre, "vista": vista, "yaw": 0, "pitch": pitch, "fotos": list(fotos), "comandos": LIMPIA + list(comandos)})


def lanza(jutsu, tick=9):
    return "@%d dojutsujutsu cast %s" % (tick, jutsu)


# --- Wood Dome ---
F_DOMO = "camara:-9.5,207,-8,-43,30"
escena("domo_fuera", F_DOMO, range(8, 40, 2), lanza(DOMO), "@38 " + hay(4, 200, 0, "dojutsu:wood_dome"), "@38 " + hay(0, 201, 0, "air"))
escena("domo_dentro", "primera", (12, 16, 20, 40), lanza(DOMO))
escena("domo_arriba", "primera", (40,), lanza(DOMO), pitch=-70)
escena("domo_respeta", F_DOMO, (40,), "fill 4 200 -2 4 201 2 stone_bricks", 'setblock 0 200 4 chest{Items:[{Slot:0b,id:"minecraft:diamond",count:3}]}', bicho("villager", "-3.5", "0.5", mas=",NoAI:1b"),
       lanza(DOMO), "@38 " + hay(4, 200, 0, "stone_bricks"), '@38 execute if data block 0 200 4 Items[0]', "@38 " + NADA_SUELTO, "@38 ESTADO aldeano entero")
escena("domo_picado", "camara:.5,201.6,-9,0,4", (40, 60), lanza(DOMO), "@44 setblock 0 200 -4 air destroy", "@44 setblock 0 201 -4 air destroy", "@55 " + NADA_SUELTO)
escena("domo_fuego", F_DOMO, (40, 120), lanza(DOMO), "@30 setblock 5 200 0 lava", "@30 setblock 0 206 0 fire", "@110 " + hay(4, 200, 0, "dojutsu:wood_dome"))
escena("domo_noche", "primera", (40,), "time set midnight", lanza(DOMO))
escena("domo_aire_no", F_DOMO, (12, 30), "tp @s 0.5 205 0.5", lanza(DOMO, 3))
escena("domo_caduca", F_DOMO, (600, 616, 624, 632, 650), lanza(DOMO), "@600 " + hay(4, 200, 0, "dojutsu:wood_dome"),
       "@648 " + hay(4, 200, 0, "air"), "@648 " + hay(0, 205, 0, "air"), "@648 " + NADA_SUELTO)
# --- Great Spear Tree ---
F_LANZA = "camara:7.5,204.5,0,48,14"
escena("lanza_fuera", F_LANZA, range(8, 40, 1), V % "6.5", lanza(LANZA), "@38 " + hay(0, 201, 6, "dojutsu:great_spear_tree"), "@38 " + hay(0, 199, 6, "grass_block"), "@38 " + NADA_SUELTO)
escena("lanza_primera", "primera", (10, 13, 16, 20, 36), V % "6.5", lanza(LANZA))
escena("lanza_asfixia", F_LANZA, (110,), V % "6.5", lanza(LANZA), "@30 ESTADO dentro", "@110 ESTADO dentro mas tarde")
escena("lanza_respeta", F_LANZA, (40,), V % "6.5", 'setblock 1 200 6 chest{Items:[{Slot:0b,id:"minecraft:diamond",count:3}]}', "fill -3 204 4 3 204 8 stone_bricks", lanza(LANZA),
       "@38 execute if data block 1 200 6 Items[0]", "@38 " + hay(0, 204, 6, "stone_bricks"), "@38 " + hay(0, 205, 6, "air"), "@38 " + NADA_SUELTO)
escena("lanza_nadie_no", "primera", (20,), bicho("cow", "4.5", "4.5", mas=",NoAI:1b"), "@8 ESTADO antes", lanza(LANZA), "@18 ESTADO igual")
escena("lanza_caduca", F_LANZA, (600, 616, 626, 640), V % "6.5", lanza(LANZA), "@600 " + hay(0, 206, 6, "dojutsu:great_spear_tree"), "@638 " + hay(0, 200, 6, "air"), "@638 " + NADA_SUELTO)
# --- Tree Bind ---
F_ATA = "camara:-2.6,201.6,3.4,-42,16"
for tipo in ("husk", "cow", "chicken", "iron_golem", "spider", "villager"):
    escena("ata_" + tipo, F_ATA, list(range(8, 34, 2)) + [100], "tp @s 0.5 200 0.5 0 %d" % {"chicken": 13, "spider": 11}.get(tipo, 0), bicho(tipo, "0.5", "6.5"), lanza(ATA), "@12 SITIO al atar", "@98 SITIO en el mismo sitio")
ARMADURA = ',NoAI:1b,ArmorItems:[%s]' % ",".join('{id:"minecraft:netherite_%s",count:1}' % q for q in ("boots", "leggings", "chestplate", "helmet"))
escena("ata_armadura", F_ATA, (16, 20, 24, 30, 60), bicho("husk", "0.5", "6.5", mas=ARMADURA), lanza(ATA))
escena("ata_armadura_perfil", "camara:3.6,201.4,6.5,90,6", (60,), bicho("husk", "0.5", "6.5", mas=ARMADURA), lanza(ATA))
escena("ata_primera", "primera", (12, 20, 32), bicho("husk", "0.5", "5.5"), lanza(ATA))
escena("ata_noche", F_ATA, (40,), "time set midnight", bicho("husk", "0.5", "6.5"), lanza(ATA))
escena("ata_cae", F_ATA, list(range(206, 226, 2)), bicho("cow", "0.5", "6.5"), lanza(ATA), "@200 execute if entity @e[tag=v,nbt={active_effects:[{id:\"dojutsu:grounded\"}]}]",
       "@216 execute unless entity @e[tag=v,nbt={active_effects:[{id:\"dojutsu:grounded\"}]}]", "@225 execute unless entity @e[type=dojutsu:jutsu_visual]")
escena("ata_muere", F_ATA, (40, 44, 50, 60), bicho("husk", "0.5", "6.5"), lanza(ATA), "@40 kill @e[tag=v]", "@58 execute unless entity @e[type=dojutsu:jutsu_visual]")
escena("ata_muere_quien_lanza", F_ATA, (40, 46, 60), "gamerule doImmediateRespawn true", "gamerule keepInventory true", bicho("cow", "0.5", "6.5"), lanza(ATA), "@40 kill @s",
       "@44 execute unless entity @e[tag=v,nbt={active_effects:[{id:\"dojutsu:grounded\"}]}]", "@58 execute unless entity @e[type=dojutsu:jutsu_visual]")
escena("ata_nadie_no", "primera", (20,), lanza(ATA))
# --- Great Forest ---
F_RAMAS = "camara:-4.6,202.4,1.2,-68,14"
TRES = [bicho("husk", x, z, n, ",NoAI:1b") for x, z, n in (("0.5", "4.7", "delante"), ("3.0", "3.0", "lado"), ("0.5", "-1.5", "detras"))]
escena("ramas_fuera", F_RAMAS, range(8, 36, 1), *TRES, lanza(RAMAS), "@8 ESTADO antes", "@34 ESTADO solo el de delante", "@34 " + NADA_SUELTO)
escena("ramas_primera", "primera", range(9, 34, 2), *TRES, lanza(RAMAS))
escena("ramas_espalda", "espalda", range(9, 34, 4), *TRES[:2], lanza(RAMAS))
escena("ramas_pared", F_RAMAS, range(9, 38, 4), "fill -2 200 2 2 203 2 stone_bricks", *TRES, lanza(RAMAS), "@8 ESTADO antes", "@34 ESTADO nadie, hay pared")
escena("ramas_pared_primera", "primera", (12, 16, 20), "fill -2 200 2 2 203 2 stone_bricks", lanza(RAMAS))
escena("ramas_varios", F_RAMAS, (14, 18, 36), *[bicho("husk", x, z, "g", ",NoAI:1b") for x, z in (("0.2", "2.2"), ("0.8", "3.4"), ("-0.3", "4.6"))], lanza(RAMAS), "@8 ESTADO antes", "@34 ESTADO doce a cada uno")
E.append({"nombre": "limpiar", "vista": "primera", "fotos": [4], "comandos": hielo.BASE})


# --- Con dos jugadores: lanza el testigo; al anfitrion le toca. Y al reves para la primera persona de quien lanza ---
def t(orden):
    return "execute as Testigo at @s run " + orden


D = [{"nombre": "prep", "vista": "primera", "fotos": [60], "comandos": ["gamemode survival @a", "gamerule doMobSpawning false", "gamerule keepInventory true", "gamerule doDaylightCycle false",
      "gamerule doImmediateRespawn true", "gamerule doMobLoot false", "time set day", "weather clear", "difficulty normal", "forceload add -14 -12 14 40", "tp @a 0.5 201 0.5"] + hielo.BASE[:3] + KG + [t(o) for o in KG]}]


def dos(nombre, jutsu, vista, fotos, *extra, yo="0.5 200 5.5 180 0", tick=10):
    D.append({"nombre": nombre, "vista": vista, "yaw": 180, "pitch": 0, "fotos": list(fotos), "comandos": hielo.BASE[:3] + ["clear @a", "effect clear @a", "tp @s " + yo, "tp Testigo 0.5 200 0.5 0 0"]
              + [o for q in (str, t) for o in map(q, ("attribute @s minecraft:generic.max_health base set 60", "effect give @s instant_health 1 5 true", "dojutsuchakra setmax 20000", "dojutsuchakra full"))]
              + ["@8 ESTADO antes", "@%d %s" % (tick, t("dojutsujutsu cast " + jutsu)), "@%d ESTADO despues" % (max(fotos) - 1)] + list(extra)})


for j, camara in ((DOMO, "camara:-9.5,207,-8,-43,30"), (LANZA, "camara:7.5,204.5,0,48,14"), (ATA, "camara:-2.6,201.6,2.4,-42,14"), (RAMAS, "camara:-4.6,202.4,1.2,-68,14")):
    dos("ve_" + j, j, camara, range(10, 40, 2))
    dos("recibe_" + j, j, "primera", (12, 16, 20, 28, 40))
dos("ata_armadura_jugador", ATA, "camara:-2.6,201.6,2.4,-42,14", (20, 34, 60), *["@5 item replace entity @s armor.%s with diamond_%s" % q for q in (("head", "helmet"), ("chest", "chestplate"), ("legs", "leggings"), ("feet", "boots"))])
dos("ata_se_va", ATA, "primera", (40, 60), "@40 ECHAR", '@50 execute unless entity @s[nbt={active_effects:[{id:"dojutsu:grounded"}]}]')
D.append({"nombre": "vuelve_testigo", "vista": "primera", "fotos": [100], "comandos": hielo.BASE})
dos("lanza_se_sale", LANZA, "primera", (30, 60, 90), "@24 setblock 0 201 5 air", "@24 setblock 0 200 5 air", "@24 setblock 0 200 4 air", "@24 setblock 0 201 4 air", "@40 tp @s 0.5 200 3 0 0", "@80 ESTADO fuera")
D.append(dict(E[-1], comandos=E[-1]["comandos"] + ["attribute @s minecraft:generic.max_health base set 20"]))
SALE = [viajar, {"nombre": "deja", "vista": "camara:-9.5,207,-8,-43,30", "fotos": [60], "comandos": hielo.BASE + golem.LLANO + ["gamemode survival", V % "6.5", bicho("cow", "3.5", "0.5"),
        lanza(LANZA), lanza(DOMO, 30), "@50 tp @s 0.5 200 0.5 -90 5", "@55 dojutsujutsu cast " + ATA, "@58 say DEJA"]}]
VUELVE = [{"nombre": "sigue", "vista": "camara:-9.5,207,-8,-43,30", "fotos": [6, 40], "comandos": ['@30 execute unless entity @e[type=cow,nbt={active_effects:[{id:"dojutsu:grounded"}]}]',
           "@30 execute unless entity @e[type=dojutsu:jutsu_visual]", "@30 " + hay(4, 200, 0, "dojutsu:wood_dome")]},
          {"nombre": "se_va", "vista": "camara:-9.5,207,-8,-43,30", "fotos": [640], "comandos": ["@630 " + hay(4, 200, 0, "air"), "@630 " + hay(0, 206, 6, "air"), "@630 " + NADA_SUELTO, "@632 say MIRADO"]}]
if __name__ == "__main__":
    for nombre, escenas in (("djt431", E), ("djt431_dos", D), ("djt431_sale", SALE), ("djt431_vuelve", VUELVE)):
        json.dump({"libres": ["wood/" + j for j in (DOMO, LANZA, ATA, RAMAS)], "escenas": escenas}, open(os.path.join(AQUI, nombre + ".json"), "w", encoding="utf8", newline="\n"),
                  ensure_ascii=False, indent=1)
        if nombre == "djt431":  # lo que falta por ver tras arreglar las escenas
            corto = [e for e in escenas if e["nombre"] in ("viajar", "escenario", "lanza_fuera", "lanza_primera", "lanza_asfixia", "ata_husk", "ata_cow", "ata_chicken", "ata_spider", "ata_primera", "ata_armadura",
                     "ata_armadura_perfil", "ramas_fuera", "ramas_primera", "ramas_espalda", "ramas_pared", "ramas_varios", "domo_dentro")]
            json.dump({"libres": ["wood/" + j for j in (DOMO, LANZA, ATA, RAMAS)], "escenas": corto}, open(os.path.join(AQUI, "djt431_corto.json"), "w", encoding="utf8", newline="\n"), ensure_ascii=False, indent=1)
        print(nombre, len(escenas), "escenas,", sum(max(e["fotos"]) + 13 for e in escenas) // 20, "s")
