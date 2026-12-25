"""Escribe djt501_dos.json: Shinra Tensei (las dos), su crater y el Camino Preta (DJT-501 a DJT-505).

    py -3 tools/pruebas/djt501_dos.py && py -3 tools/pruebas/probar.py tools/pruebas/djt501_dos.json --loader neoforge --dos

"execute if ..." comprueba: si no se cumple, registro.txt dice COMANDO FALLIDO. ESTADO y TRAZA dan vida y chakra.
"""
import json
import os

AQUI = os.path.dirname(os.path.abspath(__file__))
E = [json.load(open(os.path.join(AQUI, "djt390_dos.json"), encoding="utf-8"))["escenas"][0]]
RIN, RINNE = ("rinnegan", "rinnegan"), ("rinne_sharingan", "rinne_sharingan")
LIBRES = ["fire/fire_bullet", "fire/great_fireball", "water/water_severing_wave", "wind/rasenshuriken"]
PUA = json.load(open(os.path.join(AQUI, "../../common/src/main/resources/data/dojutsu/jutsu/steel/steel_spike.json"), encoding="utf-8"))
for clave in ("affinity", "kekkeiGenkai"):  # "libres" no quita estas dos
    PUA.pop(clave)
PUA.update(chakraCost=0, cooldownTicks=0)
# otro campo, con cinco bloques de tierra y piedra debajo: x 100..140, z 0..40, los pies en y 200
SUELO = ["fill 100 200 0 140 215 40 air", "fill 100 190 0 140 196 40 stone", "fill 100 197 0 140 198 40 dirt", "fill 100 199 0 140 199 40 grass_block"]


def testigo(orden):
    return "execute as Testigo at @s run " + orden


def listo(ojo, quien):
    return [quien(o) for o in ("dojutsudojutsu clearcd", "dojutsuchakra setmax 90000", "dojutsuchakra full", "dojutsudojutsu strain 0",
                               "dojutsudojutsu use %s 216000" % ojo[0], "dojutsudojutsu activate " + ojo[1])]


def escena(nombre, comandos, fotos, yo="120.5 200 20.5 0 0", otro="120.5 200 26.5 180 0", ojo=RIN, vista="primera", campo=(), hora="day", suyo=None):
    E.append({"nombre": nombre, "vista": vista, "yaw": 0, "pitch": 0, "fotos": fotos, "comandos": [
        "gamemode survival @a", "execute in overworld run tp @s " + yo, "execute in overworld run tp Testigo " + otro, "time set " + hora, "PANTALLA full", "CHAT HIDDEN",
        "kill @e[type=!player]", "clear @a", "effect clear @a", "effect give @a instant_health 1 5", "gamerule mobGriefing true"]
        + SUELO + list(campo) + listo(ojo, str) + listo(suyo or ojo, testigo) + comandos})


SHINRA, PRETA = "dojutsudojutsu cast shinra_tensei", "dojutsudojutsu cast preta_path"
FUERA = "camara:%s"
LADO, LEJOS = FUERA % "106.5,206,20.5,-90,16", FUERA % "100.5,212,8.5,-55,28"
CERCA = FUERA % "115.5,202,22.5,-90,8"
CERDO = 'summon pig 124.5 200 20.5 {NoAI:1b,Health:200f,attributes:[{id:"generic.max_health",base:200}],Tags:["v"]}'

# --- aspecto, de dia y de noche: quien lanza (o fuera) y, a la vez, el testigo como victima
DETRAS, VIVE = CERDO.replace("124.5 200 20.5", "118.5 200 14.5"), "effect give Testigo resistance 30 4 true"
for hora in ("day", "midnight"):
    escena("normal_lanza_" + hora, [DETRAS, VIVE, "@20 " + SHINRA], [22, 24, 27, 32], hora=hora)
    escena("normal_fuera_" + hora, [DETRAS, VIVE, "@20 " + SHINRA], [22, 24, 27, 32], hora=hora, vista=LADO)
    escena("grande_lanza_" + hora, [DETRAS, VIVE, "@20 " + SHINRA], [21, 24, 30, 38, 60], hora=hora, ojo=RINNE)
    escena("grande_fuera_" + hora, [DETRAS, VIVE, "@20 " + SHINRA], [21, 24, 30, 38, 60, 110], hora=hora, ojo=RINNE, vista=LEJOS)
    escena("preta_lanza_" + hora, ["@20 " + PRETA, "@40 " + testigo("dojutsujutsu cast fire_bullet")], [30, 48, 52, 55, 58, 62, 218], otro="120.5 200 34.5 180 0", hora=hora)
    escena("preta_fuera_" + hora, ["@20 " + PRETA, "@40 " + testigo("dojutsujutsu cast fire_bullet")], [30, 50, 52, 54, 56, 58, 60, 63], otro="120.5 200 34.5 180 0", hora=hora, vista=CERCA)
    escena("robo_fuera_" + hora, ["@20 " + PRETA, "@40 HAZ GOLPEA"], [42, 46, 50, 54], otro="120.5 200 22.8 180 0", hora=hora, vista=CERCA)

# --- cuanto: chakra, vida y espera
escena("vict_normal_cifras", [CERDO, "@10 ESTADO antes", "@20 " + SHINRA, "@22 ESTADO despues", "@25 " + SHINRA, "@30 ESTADO sin_repetir"], [35])
escena("vict_grande_cifras", [CERDO, "@10 ESTADO antes", "@20 " + SHINRA, "@22 ESTADO despues"], [35], ojo=RINNE)
escena("vict_normal_lejos", ["@10 ESTADO antes", "@20 " + SHINRA, "@30 ESTADO despues"], [35], otro="120.5 200 32.5 180 0")

# --- desviar
for t in (3, 5, 7):
    escena("vict_desvia_bala_%d" % t, ["@20 " + testigo("dojutsujutsu cast fire_bullet"), "@%d %s" % (20 + t, SHINRA), "@80 ESTADO final"], [20 + t + 1, 20 + t + 6, 81], otro="120.5 200 33.5 180 0")
escena("vict_desvia_flechas", ["@20 summon arrow 120.5 201.2 28.5 {Tags:[\"v\"],Motion:[0.0,0.1,-1.5]}", "@20 summon arrow 128.5 201.2 20.5 {Tags:[\"v\"],Motion:[-1.5,0.1,0.0]}", "@24 " + SHINRA, "@60 SITIO final", "@60 ESTADO final"], [24, 27, 34, 61], otro="120.5 200 38.5 180 0", vista=LEJOS)

# --- crater: que se abre, que respeta
escena("crater_si", ["@20 " + SHINRA, "@50 execute if block 120 197 20 air", "@50 execute if block 120 196 20 stone", "@50 execute positioned 120 200 20 unless entity @e[type=item,distance=..30]", "@51 SITIO fin"], [60, 110], ojo=RINNE, vista=LEJOS)
escena("crater_normal_no", ["@20 " + SHINRA, "@50 execute if block 120 199 20 grass_block"], [51], vista=LEJOS)
escena("crater_griefing", ["gamerule mobGriefing false", "@20 " + SHINRA, "@50 execute if block 120 199 20 grass_block", "@51 gamerule mobGriefing true"], [52], ojo=RINNE, vista=LEJOS)
escena("crater_cofre", ['setblock 122 199 20 chest{Items:[{Slot:0b,id:"diamond",count:5}]}', "setblock 118 200 20 barrel", "setblock 120 199 23 obsidian", "setblock 120 199 17 bedrock",
                        "@20 " + SHINRA, "@50 execute if block 122 199 20 chest", '@50 execute if data block 122 199 20 Items[{id:"minecraft:diamond",count:5}]', "@50 execute if block 118 200 20 barrel",
                        "@50 execute if block 120 199 23 obsidian", "@50 execute if block 120 199 17 bedrock", "@50 execute positioned 120 200 20 unless entity @e[type=item,distance=..30]"], [60], ojo=RINNE, vista=LEJOS)
escena("crater_agua", ["fill 124 197 14 132 199 26 water", "@20 " + SHINRA, "@50 execute if block 120 197 20 air", "@50 execute if block 123 199 20 grass_block", "@90 execute if block 120 197 20 air"], [60, 100], ojo=RINNE, vista=LEJOS)
escena("crater_cueva", ["fill 112 191 12 128 197 28 air", "@20 " + SHINRA, "@50 execute if block 120 199 20 air", "@50 execute if block 120 198 20 dirt", "@51 SITIO fin"], [60], ojo=RINNE, vista=LEJOS)
escena("crater_cueva_arena", ["fill 112 191 12 128 197 28 air", "fill 112 197 12 128 197 28 stone", "fill 112 198 12 128 199 28 sand", "@20 " + SHINRA, "@50 execute if block 120 197 20 stone", "@51 SITIO fin"], [60], ojo=RINNE, vista=LEJOS)
escena("crater_precipicio", ["fill 122 170 0 140 199 40 air", "@20 " + SHINRA, "@50 execute if block 119 196 20 stone", "@51 SITIO fin"], [60], otro="120.5 200 24.5 180 0", ojo=RINNE, vista=LEJOS)
escena("crater_isla", ["fill 100 190 0 140 198 40 air", "@20 " + SHINRA, "@50 execute if block 120 199 20 grass_block", "@50 execute if blocks 108 200 8 132 202 32 108 206 8 all", "@51 SITIO fin"], [60], otro="120.5 200 21.5 180 0", ojo=RINNE, vista=LEJOS)
escena("crater_en_el_aire", ["@17 execute in overworld run tp @s 120.5 208 20.5", "@20 " + SHINRA, "@50 execute if block 120 199 20 grass_block"], [60], ojo=RINNE, vista=LEJOS)
escena("crater_casa", ["fill 116 200 16 124 204 24 oak_planks hollow", "setblock 118 200 18 torch", "@20 " + SHINRA, "@50 execute if block 124 202 20 oak_planks", "@50 execute if block 120 204 20 oak_planks", "@50 execute if block 116 203 20 oak_planks", "@50 execute if block 124 203 24 oak_planks", "@50 execute if block 120 200 20 oak_planks", "@51 SITIO fin"], [60], otro="120.5 201 22.5 180 0", yo="120.5 201 20.5 0 0", ojo=RINNE, vista=LEJOS)
escena("crater_diamante", ["fill 100 199 0 140 199 40 diamond_block", "@20 " + SHINRA, "@50 execute unless block 129 200 20 diamond_block", "@50 execute positioned 120 200 20 unless entity @e[type=item,distance=..30]"], [60], ojo=RINNE, vista=LEJOS)
escena("vict_crater_borde", ["@20 " + SHINRA, "@51 SITIO fin", "@52 ESTADO fin"], [60], otro="130.5 200 20.5 90 0", ojo=RINNE, vista=LEJOS)

COMO = 'summon pig %s {NoAI:1b,Health:200f,attributes:[{id:"generic.max_health",base:200}],Tags:["v"]}'
DENTRO = ["effect give @a resistance 30 4 true"]
# gente en el centro, en el medio, en la punta de un petalo y dentro de una cueva: nadie enterrado ni al vacio
escena("vict_crater_dentro", DENTRO + [COMO % "130.5 200 20.5", COMO % "120.5 200 30.5", COMO % "127.5 200 27.5", COMO % "125.5 200 20.5", "@20 " + SHINRA, "@51 SITIO fin", "@90 ESTADO fin"],
       [60, 91], otro="120.5 200 23.5 180 0", ojo=RINNE, vista=LEJOS)
escena("vict_crater_cueva_dentro", DENTRO + ["fill 112 191 12 128 197 28 air", "@20 " + SHINRA, "@51 SITIO fin", "@90 ESTADO fin"], [60, 91], otro="120.5 191 22.5 180 0", ojo=RINNE, vista=LEJOS)
escena("crater_cuesta", ["fill 124 200 0 140 200 40 dirt", "fill 126 201 0 140 201 40 grass_block", "@20 " + SHINRA, "@50 execute if block 126 201 20 air"], [60], ojo=RINNE, vista=LEJOS)

# --- Preta
TIRA = testigo("dojutsujutsu cast ")
escena("vict_preta_cifras", ["dojutsuchakra consume 89000", "@20 " + PRETA, "@30 " + TIRA + "fire_bullet", "@50 ESTADO tras_bala", "@60 " + TIRA + "great_fireball", "@90 ESTADO tras_bola",
                             "@100 " + TIRA + "water_severing_wave", "@125 ESTADO tras_agua", "@130 " + TIRA + "rasenshuriken", "@160 ESTADO tras_rasen", "@240 " + PRETA, "@242 ESTADO aun_descansa",
                             "@430 " + PRETA, "@432 ESTADO otra_vez"], [240, 433], otro="120.5 200 34.5 180 0")
escena("vict_preta_quemarropa", ["dojutsuchakra consume 89000", "@20 " + PRETA, "@30 " + TIRA + "fire_bullet", "@50 ESTADO tras_bala"], [51], otro="120.5 200 22.3 180 0")
escena("vict_preta_maximo", ["@10 dojutsuchakra setmax 1000", "@11 dojutsuchakra full", "@20 " + PRETA, "@30 " + TIRA + "fire_bullet", "@60 " + TIRA + "great_fireball", "@90 ESTADO tope"], [91], otro="120.5 200 34.5 180 0")
escena("vict_preta_zona", ["dojutsuchakra consume 89000", "@20 " + PRETA, "@30 " + TIRA + "steel_spike", "@40 ESTADO tras_pua"], [31, 34, 41], otro="120.5 200 24.0 180 0", vista=CERCA)
# dos Preta, el proyectil sale de un cristal de prueba: lo lanza el testigo hacia quien juega, y el suyo no lo traga
escena("vict_preta_dos", ["dojutsuchakra consume 89000", testigo("dojutsuchakra consume 89000"), "@20 " + PRETA, "@20 " + testigo(PRETA), "@30 " + TIRA + "fire_bullet", "@50 ESTADO uno_solo"], [51], otro="120.5 200 26.5 180 0")
escena("vict_preta_golpe", ["dojutsuchakra consume 89000", testigo("dojutsuchakra consume 89870"), "@20 " + PRETA, "@30 HAZ GOLPEA", "@31 HAZ GOLPEA", "@32 HAZ GOLPEA", "@35 ESTADO uno", "@49 tp Testigo 120.5 200 22.8 180 0", "@50 HAZ GOLPEA", "@55 ESTADO los_30",
                            "@69 tp Testigo 120.5 200 22.8 180 0", "@70 HAZ GOLPEA", "@75 ESTADO nada"], [76], otro="120.5 200 22.8 180 0")
escena("vict_preta_golpe_creativo", ["dojutsuchakra consume 89000", testigo("dojutsuchakra consume 89500"), "gamemode creative Testigo", "@20 " + PRETA, "@30 HAZ GOLPEA", "@35 ESTADO creativo", "@36 gamemode survival Testigo"], [37], otro="120.5 200 22.8 180 0")
escena("vict_preta_golpe_cerdo", ["dojutsuchakra consume 89000", CERDO.replace("124.5 200 20.5", "120.5 200 22.5"), "@20 " + PRETA, "@30 HAZ GOLPEA", "@35 ESTADO cerdo"], [36], otro="120.5 200 34.5 180 0")
for nombre, quita in (("muerte", ["@40 kill @s"]), ("dimension", ["@40 execute in the_nether run tp @s 0.5 100 0.5", "@60 execute in overworld run tp @s 120.5 200 20.5 0 0"]),
                      ("apagar", ["@40 HAZ INTERRUPTOR"]), ("quitar_ojo", ["@40 dojutsudojutsu deactivate"])):
    escena("vict_preta_" + nombre, ["@20 " + PRETA, "@30 ESTADO puesta"] + quita + ["@69 dojutsuchakra full", "@70 dojutsuchakra consume 89000", "@71 ESTADO quitada", "@72 dojutsudojutsu activate rinnegan", "@73 execute in overworld run tp @s 120.5 200 20.5 0 0",
           "@80 " + TIRA + "fire_bullet", "@110 ESTADO no_absorbe"], [111], otro="120.5 200 34.5 180 0")
# el testigo se va con ella puesta y vuelve: ya no la tiene
escena("vict_preta_desconexion", ["@20 " + testigo(PRETA), "@30 ESTADO puesta", "@35 ECHAR", "@60 ESTADO sin_burbuja", "@200 ESTADO ha_vuelto"], [201], otro="120.5 200 34.5 180 0")

if __name__ == "__main__":
    json.dump({"libres": LIBRES, "datapack": {"jutsu/steel/steel_spike.json": PUA}, "escenas": E}, open(os.path.join(AQUI, "djt501_dos.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    print(len(E), "escenas", sum(max(e["fotos"]) + 13 for e in E) // 20, "s")
