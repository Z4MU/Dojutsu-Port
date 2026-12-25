"""Ice Golem (DJT-410): cuerpo ancho de nieve con placas y puas de hielo. Diseno propio.

    py -3 tools/modelos/ice_golem_modelo.py textura           pinta textures/entity/ice_golem.png
    py -3 tools/modelos/ice_golem_modelo.py montar <parte>    crea esa parte en la pestana ice_golem de Blockbench (o "todas")
    py -3 tools/modelos/ice_golem_modelo.py exportar          guarda el .bbmodel y escribe la malla para Java, leida de la pestana

Es una ENTIDAD: pixeles (16 por bloque), suelo en y = 0 y cara hacia -Z; en Java, y = 24 - y. Cada caja gira sobre su centro y en Java es
una pieza suelta de su parte, para que al morir se separen. Lo que manda es la pestana: `exportar` lee de ella, con lo que se haya
retocado a mano.
"""
import json
import math
import sys

import numpy as np
from PIL import Image

NAME, SIZE = "ice_golem", 128
ROOT = __file__.replace("\\", "/").rsplit("tools/", 1)[0]
PNG = ROOT + "common/src/main/resources/assets/dojutsu/textures/entity/ice_golem.png"
PIVOT = {"cabeza": (0, 23, 0), "cuerpo": (0, 13, 0), "brazo_d": (-8, 20, 0), "brazo_i": (8, 20, 0), "pierna_d": (-3.75, 11, 0), "pierna_i": (3.75, 11, 0)}
JAVA = {"cabeza": "head", "cuerpo": "body", "brazo_d": "right_arm", "brazo_i": "left_arm", "pierna_d": "right_leg", "pierna_i": "left_leg"}


def box(part, name, centre, size, kind, rot=(0, 0, 0)):
    """centre: x y z del centro. size: ancho, alto y fondo, enteros. rot: grados en x y z."""
    return dict(g=part, name=name, c=centre, s=size, kind=kind, rot=rot)


def spike(part, name, foot, tilt, lean, base, tip):
    """Una pua de dos tramos que nace en foot; tilt la abre hacia fuera y lean, hacia atras."""
    z, x = math.radians(tilt), math.radians(lean)
    axis = np.array([-math.sin(z), math.cos(z) * math.cos(x), math.cos(z) * math.sin(x)])
    at = lambda d: tuple(round(float(v), 2) for v in np.array(foot) + axis * d)
    return [box(part, name + "_base", at(base[1] / 2 - 1), base, "claro", (lean, 0, tilt)),
            box(part, name + "_punta", at(base[1] - 1.6 + tip[1] / 2), tip, "blanco", (lean, 0, tilt))]


BOXES = [box("cuerpo", "torso", (0, 18.5, 0), (13, 10, 8), "nieve"), box("cuerpo", "cadera", (0, 12, 0), (9, 5, 6), "sombra"),
         box("cuerpo", "peto_d", (-3.1, 19.7, -4.4), (6, 7, 2), "claro", (0, 0, 5)), box("cuerpo", "peto_i", (3.2, 19, -4.5), (5, 8, 2), "blanco", (0, 0, -6)),
         box("cuerpo", "cinto", (0, 12.8, -3.4), (7, 4, 2), "celeste"),
         box("cuerpo", "espalda_d", (-2.4, 19.5, 4.5), (7, 7, 2), "medio", (0, 0, -5)), box("cuerpo", "espalda_i", (3.6, 17.6, 4.3), (4, 6, 2), "claro", (0, 0, 8)),
         box("cabeza", "cara", (0, 25.5, -1), (7, 6, 6), "cara"), box("cabeza", "casco", (0, 28, -.8), (8, 3, 8), "medio", (0, 0, 3)),
         box("cabeza", "ceja", (0, 26.6, -4.4), (7, 1, 1), "celeste"), box("cabeza", "menton", (.4, 23.3, -4), (4, 2, 1), "claro", (0, 0, -4))]
BOXES += spike("cabeza", "cresta_1", (-.4, 29.4, 0), 8, 10, (3, 3, 3), (2, 2, 2)) + spike("cabeza", "cresta_2", (2.2, 29.2, .8), -16, 14, (2, 2, 2), (1, 2, 1))
for side, s in (("d", -1), ("i", 1)):
    arm, leg = "brazo_" + side, "pierna_" + side
    BOXES += [box("cuerpo", "hombro_" + side, (s * 8, 21.6, 0), (6, 6, 8), "celeste", (0, 0, -s * 10)),
              box("cuerpo", "hombro_canto_" + side, (s * 8.4, 24.6, .2), (4, 2, 6), "claro", (0, 0, -s * 10))]
    BOXES += spike("cuerpo", "pua_alta_" + side, (s * 7.6, 25, .6), -s * 14, 8, (3, 5, 3), (2, 4, 2))
    BOXES += spike("cuerpo", "pua_fuera_" + side, (s * 9.8, 24, -.6), -s * 32, 0, (2, 4, 2), (1, 3, 1))
    BOXES += spike("cuerpo", "pua_atras_" + side, (s * 7.8, 23.6, 3), -s * 16, 34, (2, 4, 2), (1, 3, 1))
    BOXES += [box(arm, "brazo_alto_" + side, (s * 8.6, 16.4, 0), (4, 8, 4), "nieve"), box(arm, "guante_" + side, (s * 9, 9.4, -.2), (6, 8, 7), "medio"),
              box(arm, "guante_placa_" + side, (s * 9.4, 9.8, -3.8), (4, 5, 1), "blanco"), box(arm, "guante_canto_" + side, (s * 11.9, 11, .2), (1, 4, 5), "claro", (0, 0, -s * 6)),
              box(arm, "puno_" + side, (s * 8.8, 4.8, -.2), (4, 2, 5), "sombra"),
              box(leg, "pierna_" + side, (s * 3.7, 7, 0), (5, 9, 5), "nieve"), box(leg, "rodillera_" + side, (s * 3.8, 7, -2.8), (4, 4, 1), "claro"),
              box(leg, "pie_" + side, (s * 3.9, 1.5, -.6), (6, 3, 7), "celeste"), box(leg, "pie_punta_" + side, (s * 3.9, 1, -4.4), (4, 2, 1), "claro")]

# paleta de Ice Spear: borde bajo, sombra, base, luz, canto
ICE = {"celeste": ["#4f83a6", "#7fb3d0", "#97c7df", "#b2d8ea", "#d9eef7"], "medio": ["#6b9dbc", "#9dcbe1", "#b3d8e8", "#cbe6f1", "#edf7fb"],
       "claro": ["#86b4cc", "#bcdcea", "#cfe6f0", "#e2f1f7", "#ffffff"], "blanco": ["#a5c8da", "#d8eaf2", "#e8f4f9", "#f6fbfd", "#ffffff"],
       "nieve": ["#a9bccb", "#d0dbe4", "#e3eaf0", "#f0f5f8", "#ffffff"], "sombra": ["#90a6b8", "#b3c3d0", "#c6d3dd", "#d7e1e8", "#e9f0f4"]}
ICE["cara"] = ICE["nieve"]
RGB = {k: [tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) for c in v] for k, v in ICE.items()}


def layout():
    """Donde va cada desplegado: por estantes, de mas alto a mas bajo."""
    place, x, y, shelf = {}, 0, 0, 0
    for b in sorted(BOXES, key=lambda b: -(b["s"][1] + b["s"][2])):
        w, h, d = b["s"]
        if x + 2 * (w + d) > SIZE:
            x, y, shelf = 0, y + shelf, 0
        place[b["name"]], shelf = (x, y), max(shelf, h + d)
        x += 2 * (w + d)
    assert y + shelf <= SIZE, y + shelf
    return place


def rects(at, size):
    (x, y), (w, h, d) = at, size
    return {"up": (x + d, y, w, d), "down": (x + d + w, y, w, d), "west": (x, y + d, d, h), "north": (x + d, y + d, w, h),
            "east": (x + d + w, y + d, d, h), "south": (x + 2 * d + w, y + d, w, h)}


def face(w, h, kind, rnd):
    """Hielo: canto claro arriba y a un lado, base oscura y uno o dos brillos en diagonal. Nieve: moteada y suave."""
    colors, soft = RGB[kind], kind in ("nieve", "sombra", "cara")
    img = np.zeros((h, w, 3), np.uint8)
    img[:] = colors[2]
    noise = rnd.uniform(0, 1, (h, w))
    img[noise < (.16 if soft else .08)] = colors[1]
    img[noise > (.8 if soft else .95)] = colors[3]
    if not soft and w > 2 and h > 2:
        start, yy, xx = int(rnd.integers(0, w)), *np.mgrid[0:h, 0:w]
        band = (xx + yy - start) % max(6, w + h - 5)
        img[band == 0], img[band == 1] = colors[4], colors[3]
        img[(h + 1) // 2:][band[(h + 1) // 2:] == 4] = colors[1]
    if min(w, h) > 1:
        img[-1], img[:, -1] = colors[0 if not soft else 1], colors[1]
        img[0], img[1:-1, 0] = colors[4], colors[3]
    return img


def texture():
    out, rnd, place = np.zeros((SIZE, SIZE, 4), np.uint8), np.random.default_rng(410), layout()
    for b in BOXES:
        for side, (x, y, w, h) in rects(place[b["name"]], b["s"]).items():
            img = face(w, h, b["kind"], rnd)
            if b["kind"] == "cara" and side == "north":     # los ojos, justo debajo de la ceja
                for ex in (1, 4):
                    img[2, ex:ex + 2], img[3, ex:ex + 2] = (28, 74, 112), (72, 156, 206)
            out[y:y + h, x:x + w, :3], out[y:y + h, x:x + w, 3] = img, 255
    Image.fromarray(out).save(PNG)


def assemble(part):
    """Anade una parte a la pestana. Si ya esta, no la toca: podria llevar cambios del usuario."""
    import montar

    if not montar.bb.js("ModelProject.all.some(p => p.name == '%s')" % NAME):
        montar.bb.call("create_project", {"name": NAME, "format": "modded_entity"})
        montar.bb.js("(()=>{ Project.box_uv=true; Project.texture_width=%d; Project.texture_height=%d; "
                     "new Texture({name:'%s.png'}).fromPath('%s').add(false); return 1 })()" % (SIZE, SIZE, NAME, PNG))
    assert montar.bb.js("(()=>{ModelProject.all.find(p=>p.name=='%s').select(); return Project.name})()" % NAME) == NAME
    place = layout()
    cubes = [dict(name=b["name"], o=b["c"], rot=b["rot"], uv=place[b["name"]], a=[c - s / 2 for c, s in zip(b["c"], b["s"])],
                  b=[c + s / 2 for c, s in zip(b["c"], b["s"])]) for b in BOXES if b["g"] == part]
    return montar.bb.js("""(()=>{ if(Project.name!='%s') throw 'otra pestana'; if(Group.all.some(g=>g.name=='%s')) throw 'ya existe';
Undo.initEdit({outliner:true,elements:[]}); const t=Texture.all[0], G=new Group({name:'%s',origin:%s}).init(), made=[];
%s.forEach(c=>made.push(new Cube({name:c.name,from:c.a,to:c.b,origin:c.o,rotation:c.rot,box_uv:true,uv_offset:c.uv,autouv:0,
 faces:Object.fromEntries(['north','south','east','west','up','down'].map(s=>[s,{texture:t.uuid}]))}).init().addTo(G)));
Canvas.updateAll(); Undo.finishEdit('%s',{outliner:true,elements:made}); return Cube.all.length })()""" % (
        NAME, part, part, json.dumps(PIVOT[part]), json.dumps(cubes), part))


def export():
    import montar

    montar.open_project(NAME)
    assert "wrote" in montar.bb.call("export_model", {"codec_id": "project", "path": ROOT + "tools/modelos/%s.bbmodel" % NAME, "overwrite": True, "max_content_length": 0})
    with open(ROOT + "tools/modelos/%s_capa.java.txt" % NAME, "w", encoding="utf-8", newline="\n") as f:
        f.write(java(montar.bb.js("({v:Group.all.map(g=>({name:g.name,o:g.origin,cubes:g.children.map(c=>({name:c.name,a:c.from,b:c.to,"
                                  "o:c.origin,r:c.rotation,uv:c.uv_offset}))}))})")["v"]))


def java(groups):
    """La malla, con una pieza por caja. La y de Java va al reves, asi que los giros en x y en z cambian de signo."""
    num = lambda *v: ", ".join("%sF" % (round(float(k), 3) + 0.0) for k in v)
    out = []
    for g in groups:
        px, py, pz = g["o"]
        out.append('        PartDefinition %s = root.addOrReplaceChild("%s", CubeListBuilder.create(), PartPose.offset(%s));' % (g["name"], JAVA[g["name"]], num(px, 24 - py, pz)))
        for c in g["cubes"]:
            (ox, oy, oz), a, b, r = c["o"], c["a"], c["b"], c["r"]
            shape = num(a[0] - ox, oy - b[1], a[2] - oz, *(q - p for p, q in zip(a, b)))
            pose = "PartPose.offsetAndRotation(%s, %s)" % (num(ox - px, py - oy, oz - pz), num(*(math.radians(k) for k in (-r[0], r[1], -r[2])))) if any(r) \
                else "PartPose.offset(%s)" % num(ox - px, py - oy, oz - pz)
            out.append('        %s.addOrReplaceChild("%s", CubeListBuilder.create().texOffs(%d, %d)\n                .addBox(%s), %s);' % (g["name"], c["name"], *c["uv"], shape, pose))
    return "\n".join(out) + "\n"


if __name__ == "__main__":
    if sys.argv[1] == "textura":
        texture()
        print(len(BOXES), "cajas")
    elif sys.argv[1] == "montar":
        for p in (PIVOT if sys.argv[2] == "todas" else [sys.argv[2]]):
            print(p, assemble(p), "cubos")
    else:
        export()
