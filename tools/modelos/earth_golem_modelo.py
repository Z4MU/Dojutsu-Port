"""Earth Golem (DJT-273): un golem de rocas encajadas, con las articulaciones del golem de hierro.

    py -3 tools/modelos/earth_golem_modelo.py [foto.png]

Escribe la textura y la geometria para Java; con una foto, tambien el proyecto de Blockbench.

Es una ENTIDAD, no un modelo de item: las partes (cabeza, cuerpo, brazos, piernas) giran en los mismos puntos que en
`IronGolemModel`, para usar sus animaciones de andar y golpear. Medidas en pixeles, con el suelo en y = 0 y la cara hacia -Z;
en Java, `y_java = 24 - y`. Cada caja lleva su desplegado normal de entidad en una textura de 256 x 256.
"""
import sys

import numpy as np
from PIL import Image

SIZE = 256
PIVOT = {"cabeza": (0, 31, -2), "cuerpo": (0, 31, 0), "brazo_d": (0, 31, 0), "brazo_i": (0, 31, 0), "pierna_d": (-5, 13, 0), "pierna_i": (5, 13, 0)}
# parte, nombre, desde, hasta (pixeles enteros), piedra
HALF = [("brazo", "hombro", (10, 26, -6), (19, 37, 6), "clara"), ("brazo", "hombro_canto", (12, 36, -4), (17, 40, 3), "media"),
        ("brazo", "antebrazo", (12, 15, -4), (18, 27, 4), "oscura"), ("brazo", "palma", (11, 9, -6), (20, 17, 5), "media"),
        ("brazo", "dedo_1", (11, 3, -5), (13, 9, 3), "clara"), ("brazo", "dedo_2", (14, 2, -5), (17, 9, 3), "clara"),
        ("brazo", "dedo_3", (18, 3, -5), (20, 9, 3), "clara"), ("brazo", "pulgar", (9, 6, -7), (12, 13, -3), "clara"),
        ("pierna", "pierna", (2, 3, -4), (9, 14, 4), "oscura"), ("pierna", "pie", (1, 0, -7), (10, 5, 5), "media")]
BOXES = [("cuerpo", "torso", (-11, 18, -7), (11, 34, 7), "media"), ("cuerpo", "joroba", (-9, 30, -3), (10, 39, 8), "clara"),
         ("cuerpo", "vientre", (-8, 12, -5), (8, 19, 5), "oscura"), ("cuerpo", "placa_1", (-10, 23, -9), (0, 32, -6), "clara"),
         ("cuerpo", "placa_2", (1, 20, -9), (10, 29, -6), "media"), ("cuerpo", "roca_espalda", (-7, 21, 5), (3, 31, 9), "oscura"),
         ("cabeza", "craneo", (-6, 35, -13), (6, 42, -3), "cara"), ("cabeza", "ceja", (-5, 41, -12), (5, 43, -4), "clara"),
         ("cabeza", "boca", (-5, 29, -10), (5, 36, -4), "hueco"), ("cabeza", "mandibula", (-7, 26, -15), (7, 30, -5), "clara"),
         ("cabeza", "carrillo_i", (5, 30, -14), (7, 36, -6), "media"), ("cabeza", "carrillo_d", (-7, 30, -14), (-5, 36, -6), "media")]
for limb, name, a, b, stone in HALF:
    BOXES += [(limb + "_i", name + "_i", a, b, stone), (limb + "_d", name + "_d", (-b[0], a[1], a[2]), (-a[0], b[1], b[2]), stone)]

# marron ocre algo rosado de la ficha 3.30 (#A07C60): junta, sombra, media, clara, canto
STONE = {"clara": [(70, 49, 36), (146, 112, 86), (166, 129, 100), (184, 146, 115), (204, 168, 136)],
         "media": [(62, 43, 32), (124, 94, 71), (144, 111, 85), (161, 126, 98), (182, 146, 116)],
         "oscura": [(50, 34, 26), (98, 73, 55), (116, 88, 67), (133, 102, 79), (153, 120, 94)],
         "hueco": [(20, 12, 10), (24, 15, 12), (28, 18, 14), (34, 22, 17), (34, 22, 17)]}
SPIRAL = ["#######", "......#", "#####.#", "#...#.#", "#.###.#", "#.....#", "#######"]    # tallada en los hombros
STONE["cara"] = STONE["media"]
EYE, EYE_CORE = (170, 24, 30), (236, 58, 52)
LIGHT = {"up": 1.0, "down": 0.5, "north": 0.86, "south": 0.8, "west": 0.64, "east": 0.72}


def layout():
    """Donde va cada desplegado: por estantes, de mas alto a mas bajo."""
    place, x, y, shelf = {}, 0, 0, 0
    dims = {n: tuple(int(q - p) for p, q in zip(a, b)) for _, n, a, b, _ in BOXES}
    for n in sorted(dims, key=lambda k: -(dims[k][1] + dims[k][2])):
        w, h, d = dims[n]
        if x + 2 * (w + d) > SIZE:
            x, y, shelf = 0, y + shelf, 0
        place[n], shelf = (x, y), max(shelf, h + d)
        x += 2 * (w + d)
    assert y + shelf <= SIZE, y + shelf
    return place, dims


def rects(name, place, dims):
    (x, y), (w, h, d) = place[name], dims[name]
    return {"up": (x + d, y, w, d), "down": (x + d + w, y, w, d), "west": (x, y + d, d, h), "north": (x + d, y + d, w, h),
            "east": (x + d + w, y + d, d, h), "south": (x + 2 * d + w, y + d, w, h)}


def stone(w, h, colors, rnd):
    n = rnd.uniform(0, 1, (h, w))
    n = n + 0.6 * np.roll(n, 1, 1) + 0.5 * np.roll(n, 1, 0)
    img = np.array(colors, np.uint8)[1 + np.digitize(n, np.quantile(n, [0.22, 0.72, 0.93]))]
    if w > 7 and h > 6:                                     # una grieta que baja torcida
        x = int(rnd.integers(2, w - 2))
        for y in range(int(rnd.integers(3, max(4, h - 2)))):
            img[y, x] = colors[0]
            x = int(np.clip(x + rnd.integers(-1, 2), 1, w - 2))
    img[0], img[:, 0] = colors[4], np.where(rnd.uniform(0, 1, (h, 1)) < 0.6, colors[3], colors[2])
    img[-1], img[:, -1] = colors[0], colors[0]              # la junta oscura entre rocas
    return img


def texture(lit=False, red=False):
    place, dims = layout()
    out, rnd = np.zeros((SIZE, SIZE, 4), np.uint8), np.random.default_rng(273)
    for _, name, _, _, kind in BOXES:
        for side, (x, y, w, h) in rects(name, place, dims).items():
            img, glow = stone(w, h, STONE[kind], rnd), np.zeros((h, w), bool)
            if kind == "cara" and side == "north":          # dos ojos redondos tallados, sin color, como en el anime
                for ex in (1, 7):
                    img[1:5, ex + 1:ex + 3] = img[2:4, ex:ex + 4] = STONE["oscura"][0]
                    img[2:4, ex + 1:ex + 3] = EYE if red else STONE["clara"][3]
                    glow[2:4, ex + 1:ex + 3] = red
                    if red:
                        img[2, ex + 1] = EYE_CORE
            if name.startswith("hombro_") and "canto" not in name and side not in ("up", "down"):
                x0, y0 = (w - 7) // 2, (h - 7) // 2
                for r, row in enumerate(SPIRAL):
                    for c, mark in enumerate(row if name.endswith("i") else row[::-1]):
                        img[y0 + r, x0 + c] = STONE["oscura"][0] if mark == "#" else STONE["clara"][3]
            if lit:
                img = np.where(glow[..., None], img, (img * LIGHT[side]).astype(np.uint8))
            out[y:y + h, x:x + w, :3], out[y:y + h, x:x + w, 3] = img, 255
    return Image.fromarray(out)


JAVA = {"cabeza": "head", "cuerpo": "body", "brazo_d": "right_arm", "brazo_i": "left_arm", "pierna_d": "right_leg", "pierna_i": "left_leg"}


def java():
    """El metodo que monta el modelo, con los nombres de `IronGolemModel`."""
    place, dims = layout()
    out = ["public static LayerDefinition createBodyLayer() {", "    MeshDefinition mesh = new MeshDefinition();", "    PartDefinition root = mesh.getRoot();"]
    for part, name in JAVA.items():
        px, py, pz = PIVOT[part]
        out.append('    root.addOrReplaceChild("%s", CubeListBuilder.create()' % name)
        for owner, box, a, b, _ in BOXES:
            if owner == part:
                corner = (a[0] - px, py - b[1], a[2] - pz)
                out.append("            .texOffs(%d, %d).addBox(%s) // %s" % (*place[box], ", ".join("%.1fF" % k for k in (*corner, *dims[box])), box))
        out.append("            , PartPose.offset(%.1fF, %.1fF, %.1fF));" % (px, 24 - py, pz))
    return "\n".join(out + ["    return LayerDefinition.create(mesh, %d, %d);" % (SIZE, SIZE), "}"]) + "\n"


def blockbench(root, name="earth_golem"):
    """El proyecto editable, con una carpeta por articulacion."""
    import json

    import montar

    if not montar.bb.js("ModelProject.all.some(p => p.name == '%s')" % name):
        montar.bb.call("create_project", {"name": name, "format": "modded_entity"})
        montar.bb.js("(()=>{ new Texture({name:'%s.png'}).fromPath('%scommon/src/main/resources/assets/dojutsu/textures/entity/%s.png')"
                     ".add(false); return 1 })()" % (name, root, name))
    montar.open_project(name)
    place, _ = layout()
    cubes = [dict(g=p, name=n, a=a, b=b, uv=place[n]) for p, n, a, b, _ in BOXES]
    return montar.bb.js("""(()=>{ Cube.all.slice().forEach(c=>c.remove()); Group.all.slice().forEach(g=>g.remove());
Project.box_uv=true; Project.texture_width=%d; Project.texture_height=%d; const t=Texture.all[0], G={}, P=%s;
Object.keys(P).forEach(n=>G[n]=new Group({name:n,origin:P[n]}).init());
%s.forEach(c=>new Cube({name:c.name,from:c.a,to:c.b,box_uv:true,uv_offset:c.uv,autouv:0,faces:Object.fromEntries(
 ['north','south','east','west','up','down'].map(s=>[s,{texture:t.uuid}]))}).init().addTo(G[c.g]));
Canvas.updateAll(); return Cube.all.length; })()""" % (SIZE, SIZE, json.dumps(PIVOT), json.dumps(cubes)))


if __name__ == "__main__":
    ROOT = __file__.replace("\\", "/").rsplit("tools/", 1)[0]
    texture().save(ROOT + "common/src/main/resources/assets/dojutsu/textures/entity/earth_golem.png")
    with open(ROOT + "tools/modelos/earth_golem_capa.java.txt", "w", encoding="utf-8", newline="\n") as f:
        f.write(java())
    if len(sys.argv) > 1:                                   # con una ruta de foto: tambien el proyecto de Blockbench
        import montar

        print(blockbench(ROOT), "cubos")
        assert "wrote" in montar.bb.call("export_model", {"codec_id": "project", "path": ROOT + "tools/modelos/earth_golem.bbmodel",
                                                          "overwrite": True, "max_content_length": 0})
        montar.shots(sys.argv[1], [(p, [0, 22, 0]) for p in ((60, 42, -84), (0, 30, -100), (-60, 42, 84))], crop=.5)
