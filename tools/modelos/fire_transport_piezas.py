"""Monta Fire Transport (DJT-320) en Blockbench y exporta sus posturas.

    py -3 tools/modelos/fire_transport_piezas.py

Con turno de Blockbench. Posturas 0 a 4, al irse: brota, envuelve y se estrecha hasta un hilo. Posturas 5 a 9, al llegar:
la columna se abre y se deshace hacia fuera. La 0 es el modelo base (y el .bbmodel); las demas, <nombre>_<f>.json.
"""
import math

NAME = "fire_transport"
FLOOR = -12.0       # los pies: 1,25 bloques por debajo del centro del modelo (vfxModelOffsetY)
SEGMENTS = 12       # tramos de 45 grados de cada cinta: vuelta y media
# alto, radio, alto de la cinta, nucleo, llamas del pie, tamano de las lenguas sueltas (0 = cinta entera); 16 = 1 bloque
POSES = [(20, 9.5, .32, .5, 1, 0), (38, 9.5, .30, .5, 1, 0), (40, 7.5, .30, .5, .8, 0), (40, 3.6, .30, .6, .3, 0), None,
         (40, 9.5, .30, 0, 1, 0), (35, 12, .30, 0, 1, 0), (26, 14.5, .32, 0, 1.1, 0), (20, 17, 0, 0, 1, .95), (13, 18.5, 0, 0, .7, .6)]


def piezas(f):
    els = []

    def plane(group, name, phi, r, y, w, h, uv):
        """Lamina de w x h tangente al circulo de radio r, mirando a phi (0 = +z, 90 = +x), multiplo de 22,5."""
        phi %= 360
        side = round((phi + 22.5) // 90) % 4
        angle = phi - 90 * side
        if angle > 45:
            angle -= 360
        u = [v / 4 for v in uv]
        back = [u[2], u[1], u[0], u[3]]
        at = 8 + r if side < 2 else 8 - r
        if side % 2 == 0:
            lo, hi, out, inn = [8 - w / 2, y, at], [8 + w / 2, y + h, at], "south", "north"
        else:
            lo, hi, out, inn = [at, y, 8 - w / 2], [at, y + h, 8 + w / 2], "east", "west"
        if side >= 2:
            out, inn = inn, out
        els.append({"g": group, "name": "%s_%02d" % (name, len(els)), "from": [round(v, 3) for v in lo],
                    "to": [round(v, 3) for v in hi], "rot": ["y", angle, [8, round(y, 3), 8]] if angle else None,
                    "faces": {out: {"uv": u}, inn: {"uv": back}}})

    if POSES[f] is None:
        for a in (0, 45, 90, 135):
            plane("nucleo", "hilo", a, 0, FLOOR, 1.6, 38, [48, 0, 52, 48])
        return els
    height, radius, band, core, foot, loose = POSES[f]
    turn = -45 * f
    for s in (0, 1):
        for i in range(SEGMENTS):
            r = min(radius * (1 + .16 * math.cos(2 * math.pi * i / (SEGMENTS - 1))), 20)
            k = 16 * ((i + s) % 2)
            if loose:       # ya se ha roto: una lengua por tramo, unas mas altas que otras
                size = loose * (1, .7, .85)[(i + 2 * s) % 3]
                plane("espiral", "lengua%d" % s, 180 * s + 45 * i + turn + 22.5 * (i % 2), r,
                      FLOOR + height * .0667 * i, 9 * size, 9 * size, [k, 24, k + 16, 36])
                continue
            plane("espiral", "cinta%d" % s, 180 * s + 45 * i + turn, r, FLOOR + height * (.0667 * i - .006),
                  2 * r * math.tan(math.radians(22.5)) * 1.04, band * height, [k, 0, k + 16, 24])
    if core:
        for a in (0, 45, 90, 135):
            plane("nucleo", "nucleo", a + 22.5 * (f % 2), 0, FLOOR, 2 * radius * core, .92 * height, [32, 0, 48, 48])
    for i in range(8):
        k = 16 * (i % 2)
        plane("pie", "pie", 45 * i + 22.5 + turn, min(radius * 1.12, 20), FLOOR, 8.5 * foot, 8 * foot, [k, 24, k + 16, 36])
    return els


GROUPS = ["espiral", "nucleo", "pie"]
DISPLAY = {"ground": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]}}

if __name__ == "__main__":
    from montar import R as ROOT, bb, build, export
    if not bb.js("ModelProject.all.some(p => p.name == '%s')" % NAME):       # la primera vez aun no hay .bbmodel
        bb.call("create_project", {"name": NAME, "format": "java_block"})
        bb.js("(()=>{ new Texture({name:'%s.png'}).fromPath('%scommon/src/main/resources/assets/dojutsu/textures/item/"
              "jutsu_3d/%s.png').add(false); return 1 })()" % (NAME, ROOT, NAME))
    for f in list(range(1, len(POSES))) + [0]:
        build(NAME, piezas(f), GROUPS, DISPLAY)
        if f:
            path = ROOT + "common/src/main/resources/assets/dojutsu/models/item/jutsu_3d/%s_%d.json" % (NAME, f)
            assert "wrote" in bb.call("export_model", {"codec_id": "java_block", "path": path, "overwrite": True, "max_content_length": 0})
        else:
            export(NAME)
