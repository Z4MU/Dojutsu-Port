"""Modelos de Chibaku Tensei (DJT-506): bolita negra, bola de losas y rocas sueltas.

    py -3 tools/modelos/chibaku_modelo.py core|ball|rocks <foto.png>      (Blockbench abierto y con el turno)

Hechos desde cero con la ficha 3.56 de INVESTIGACION_VISUAL_NARUTO.md. Se montan en Blockbench por partes con nombre, y
desde ahi se exportan. Los fotogramas de la bola son la misma bola, con las losas que ya han llegado; el ultimo, agrietada.
Las juntas se pintan donde una losa toca a otra, asi que siguen a las losas si se mueven. Semilla fija.
"""
import base64
import io
import json
import sys
import time

import numpy as np

import hornear
import montar

bb = montar.bb
C = np.array([8.0, 8.0, 8.0])
rnd = np.random.default_rng(439)
NOISE = rnd.uniform(-1, 1, (48, 48, 48))


def noise(p, step):
    q = np.floor(p / step).astype(int) % 48
    return NOISE[q[:, 0], q[:, 1], q[:, 2]]


# ---------------------------------------------------------------- montaje en Blockbench

def tab(name, image):
    """Abre la pestana (o la crea) y le pone la textura; si ya tenia piezas, las quita: la rehace entera."""
    buffer = io.BytesIO()
    image.save(buffer, "PNG")
    url = "data:image/png;base64," + base64.b64encode(buffer.getvalue()).decode().replace("/", "\\u002f")   # el plugin rechaza dos barras seguidas
    print(bb.js("""(()=>{ const old=ModelProject.all.find(p=>p.name=='%s'); if(old) old.select(); else { newProject(Formats.java_block); Project.name='%s'; }
 Project.java_block_version='1.9.0'; Project.texture_width=16; Project.texture_height=16; Undo.initEdit({outliner:true,elements:Cube.all,textures:Texture.all});
 Cube.all.slice().forEach(c=>c.remove()); Group.all.slice().forEach(g=>g.remove()); Texture.all.slice().forEach(t=>t.remove(true));
 const t=new Texture({name:'%s'}).fromDataURL('%s').add(false); t.namespace='dojutsu'; t.folder='item/jutsu_3d'; t.particle=true; t.uv_width=16; t.uv_height=16;
 Undo.finishEdit('textura',{outliner:true,elements:[],textures:Texture.all}); return Project.name; })()""" % (name, name, name, url)))
    time.sleep(0.8)


def part(group, els):
    bb.js("""(()=>{ const E=%s, t=Texture.all[0]; Undo.initEdit({outliner:true,elements:[]});
 const G=new Group({name:'%s',origin:[8,8,8]}).init(); const N=[];
 E.forEach(e=>{ const faces={}; ['north','south','east','west','up','down'].forEach(s=>{ const f=e.faces[s]; faces[s]=f?{uv:f.uv,rotation:0,texture:t.uuid}:{texture:null}; });
  const r=[0,0,0]; if(e.rot) r['xyz'.indexOf(e.rot[0])]=e.rot[1];
  N.push(new Cube({name:e.name,from:e.from,to:e.to,origin:e.rot?e.rot[2]:[8,8,8],rotation:r,shade:false,autouv:0,box_uv:false,faces}).init().addTo(G)); });
 Canvas.updateAll(); Undo.finishEdit('%s',{outliner:true,elements:N}); return 1; })()""" % (json.dumps(els), group, group))
    time.sleep(0.5)


def assemble(name, els, image, scale, texture=None):
    image.save(hornear.TEXTURES % (texture or name))
    tab(name, image)
    if texture and texture != name:
        bb.js("Texture.all[0].name='%s'; 1" % texture)
    for group in dict.fromkeys(e["g"] for e in els):
        part(group, [e for e in els if e["g"] == group])
    there = bb.js("Cube.all.length")
    assert there == len(els), "%s: en Blockbench hay %s piezas de %d; vuelve a montarlo" % (name, there, len(els))   # una vez se perdieron grupos
    bb.call("set_display_transform", {"slot": "ground", "scale": [scale] * 3})
    montar.export(name)
    print(name, len(els), "piezas")


def around(distance, places):
    return [([8 + x * distance, 8 + y * distance, 8 + z * distance], [8, 8, 8]) for x, y, z in places]


# ---------------------------------------------------------------- bolita

def core(frame):
    i = np.arange(8) + 0.5 - 4
    grid = np.stack(np.meshgrid(i, i, i, indexing="ij"), -1)
    out = [{"name": "bola_%d" % k, "g": "bolita_negra", "from": [4 + c for c in a], "to": [4 + c for c in b]}
           for k, (a, b) in enumerate(hornear.merge(np.linalg.norm(grid, axis=-1) < 3.45))]
    out.append({"name": "halo", "g": "halo_blanco", "from": [-6, -6, 8], "to": [22, 22, 8], "faces": ["south", "north"]})

    def colour(p, n, box):
        c = p - C
        if box["g"] == "bolita_negra":
            tone = np.where((c[:, 1] > 1.6) & (n[1] > 0), 0x1C, 0x0B)[:, None] * np.array([1, 1, 1.15])
            return hornear.opaque(tone)
        r, a = np.hypot(c[:, 0], c[:, 1]), np.arctan2(c[:, 1], c[:, 0])
        if frame == 0:
            alpha = np.where(r < 4.6, 1.0, np.clip((9.5 - r) / 6.5, 0, 1) ** 1.6)
        else:                                                # la luz se abre en rayos desiguales
            alpha = np.where(r < 5.0, 1.0, np.clip((8.5 - r) / 5.0, 0, 1) ** 1.6)
            for k in range(11):
                at = 2 * np.pi * (k + 0.33 * np.sin(k * 5.1)) / 11
                off = np.abs((a - at + np.pi) % (2 * np.pi) - np.pi) * r
                reach = 9.5 + 4.2 * abs(np.sin(k * 2.7 + 0.6))
                alpha = np.maximum(alpha, (off < 1.0 * (1 - r / reach) + 0.12) * (r < reach) * 0.9)
        alpha = np.round(alpha * 10) / 10
        return np.stack([np.full(len(p), 255.0)] * 3 + [alpha * 255], 1)
    return hornear.bake(out, colour, 128, 2)


# ---------------------------------------------------------------- losas

def slab(name, group, axis, side, angle, out, thick, wide, high, u=0.0, v=0.0, spin="y", tone=0.0):
    """Una losa a esa distancia del centro, con la cara hacia el eje y girada en torno al centro de la bola."""
    k = "xyz".index(axis)
    a, b = [(k + 1) % 3, (k + 2) % 3]
    lo, hi = np.zeros(3), np.zeros(3)
    lo[k], hi[k] = (out - thick, out) if side > 0 else (-out, thick - out)
    lo[a], hi[a], lo[b], hi[b] = u - wide / 2, u + wide / 2, v - high / 2, v + high / 2
    return {"name": name, "g": group, "from": list(C + lo), "to": list(C + hi), "tone": tone,
            "rot": (spin, angle, list(C)) if angle else None}


def slabs():
    """Seis losas grandes, doce medianas en las esquinas de los tres circulos y ocho trozos que tapan los huecos."""
    r = np.random.default_rng(7)
    out = []
    add = lambda *a, **k: out.append(slab("losa_%02d" % len(out), *a, tone=r.uniform(-0.11, 0.11), **k))
    # las grandes: ninguna del mismo tamano, y descentradas
    for g, axis, side, angle, spin, reach, w, h, u, v in (
            ("losas_suelo", "y", -1, 22.5, "y", 21.0, 20, 25, 2, -1), ("losas_cima", "y", 1, -22.5, "y", 21.4, 24, 18, -1, 2),
            ("losas_frente", "z", 1, 22.5, "z", 21.9, 24, 17, -2, 1), ("losas_espalda", "z", -1, 22.5, "x", 20.6, 16, 22, 1, -2),
            ("losas_costado_este", "x", 1, -22.5, "x", 21.4, 19, 23, 1, 1), ("losas_costado_oeste", "x", -1, 45, "x", 21.7, 21, 18, -1, -1)):
        add(g, axis, side, angle, reach, 6.5, w, h, u=u, v=v, spin=spin)
    # las medianas: unas salen mucho y otras quedan hundidas
    for g, axis, side, angle, spin, reach, w, h, u, v in (
            ("losas_cintura", "x", 1, 45, "y", 20.2, 20, 12, 1, 0), ("losas_cintura", "x", 1, -45, "y", 22.0, 14.2, 17, -1.35, 1),
            ("losas_cintura", "x", -1, 45, "y", 21.6, 15, 14, 2, -1), ("losas_cintura", "x", -1, -45, "y", 19.8, 21, 17, 0, 1),
            ("losas_altas", "y", 1, 45, "x", 21.9, 12, 18, 1, -1), ("losas_altas", "y", 1, -45, "x", 20.0, 17, 21, -1, 2),
            ("losas_altas", "y", 1, 45, "z", 19.7, 20, 13, 1, -1), ("losas_altas", "y", 1, -45, "z", 21.7, 14, 17, -1, 2),
            ("losas_bajas", "y", -1, 45, "x", 19.9, 21, 14, -2, 0), ("losas_bajas", "y", -1, -45, "x", 22.1, 13, 19, 2, 1),
            ("losas_bajas", "y", -1, 45, "z", 21.5, 16, 12, 0, 2), ("losas_bajas", "y", -1, -45, "z", 20.1, 18, 20, 1, -1)):
        add(g, axis, side, angle, reach, 6.0, w, h, u=u, v=v, spin=spin)
    # los trozos de las ocho esquinas: cajas de canto, giradas en horizontal
    for k, (side, angle, up) in enumerate((s, a, u) for u in (1, -1) for s in (1, -1) for a in (45, -45)):
        reach, tall, wide = 17.6 + r.uniform(-1.4, 1.6), r.uniform(9, 14), r.uniform(12, 17)
        add("losas_altas" if up > 0 else "losas_bajas", "x", side, angle, reach, 7.0, tall, wide, u=up * r.uniform(11.0, 12.6), v=r.uniform(-1.5, 1.5))
    # rocas pequenas clavadas encima, para romper la silueta
    for k in range(11):
        axis, side = "xyz"[k % 3], 1 if k % 2 else -1
        spin = axis if k % 3 else "xyz"[(k % 3 + 1 + k % 2) % 3]          # casi todas giradas sobre si mismas
        add("piedras_clavadas", axis, side, float(r.choice([-45, -22.5, 22.5, 45])), r.uniform(22.8, 23.9), 5.0, r.uniform(4, 8), r.uniform(4, 9),
            u=r.uniform(-8, 8), v=r.uniform(-8, 8), spin=spin)
    return out


def local(p, box):
    if not box["rot"]:
        return p
    axis, degrees, centre = box["rot"]
    return hornear.turn(p - np.array(centre), axis, -degrees) + np.array(centre)


def outside(p, box):
    """Distancia con signo a la losa: negativa dentro."""
    q = local(p, box)
    a, b = np.array(box["from"]), np.array(box["to"])
    d = np.maximum(a - q, q - b)
    return np.linalg.norm(np.maximum(d, 0), axis=1) + np.minimum(d.max(1), 0)


def rock(boxes, cracked=False, joint=0.3):
    def colour(p, n, box):
        c = p - C
        away = np.min([outside(p, o) for o in boxes if o is not box] or [np.full(len(p), 9.0)], axis=0)
        q, a, b = local(p, box), np.array(box["from"]), np.array(box["to"])
        edge = np.sort(np.minimum(q - a, b - q), axis=1)[:, 1]                      # a cuanto del canto
        inner = ((c * n).sum(1) < 0) & box["g"].startswith("losas")                  # lo que ve quien esta dentro
        tone = 0.62 + box["tone"] + 0.07 * noise(p, 0.5) + 0.06 * noise(p + 60, 1.5) + 0.07 * noise(p + 20, 4.0)
        tone += 0.17 * n[1] + 0.05 * n[0] + 0.03 * n[2]                             # luz pintada, desde arriba
        tone += 0.10 * (edge < 0.55)                                                # canto gastado
        tone -= 0.16 * np.clip(1 - away / 1.8, 0, 1)                                # se oscurece al llegar a la vecina
        vein = cracks(p, box["tone"])
        tone = np.where((vein < 0.3) & ~inner, tone - 0.24, tone)                 # grietas finas
        tone = np.where(inner, 0.20 + (tone - 0.62) * 0.45, tone)
        rgb = hornear.ramp([(0, 0x14100C), (0.18, 0x2A231A), (0.4, 0x5E5240), (0.62, 0x8A7A5C), (0.85, 0xAE9D7B), (1, 0xC4B592)],
                           np.round(np.clip(tone, 0, 1) * 16) / 16)
        seam = np.abs(away) < joint                                                  # lo enterrado queda pintado: se ve mientras se monta
        rgb[seam] = (0x3B, 0x32, 0x26) if not cracked else (0xFF, 0xF0, 0xC8)
        if cracked:
            rgb[(vein < 0.42) & ~seam] = (0xF4, 0xDC, 0xA0)
        rgb[seam & inner & (not cracked)] = (0x1A, 0x15, 0x10)
        return hornear.opaque(rgb)
    return colour


def cracks(p, seed):
    """A cuanto queda la grieta mas cercana: bordes rectos entre pedazos, y solo en algunas zonas de la losa."""
    r = np.random.default_rng(int(abs(seed) * 1e6))
    seeds = C + r.uniform(-26, 26, (150, 3))
    d = np.sqrt(((p[:, None] - seeds[None]) ** 2).sum(2))
    near = np.argsort(d, axis=1)[:, :2]
    i = np.arange(len(p))
    first, second = seeds[near[:, 0]], seeds[near[:, 1]]
    apart = np.linalg.norm(second - first, axis=1)
    away = (d[i, near[:, 1]] ** 2 - d[i, near[:, 0]] ** 2) / (2 * apart)
    return np.where((near.sum(1) % 5) < 2, away, 9.0)


def seen_faces(boxes):
    """Quita las caras enterradas del todo en otra losa."""
    for box in boxes:
        shown = []
        for side, (axis, end, u, v) in hornear.FACES.items():
            a, b = np.array(box["from"]), np.array(box["to"])
            s, t = [m.ravel() for m in np.meshgrid(np.linspace(0.01, 0.99, 30), np.linspace(0.01, 0.99, 30))]
            p = np.zeros((900, 3))
            p[:, axis] = (a, b)[end][axis]
            p[:, u], p[:, v] = a[u] + (b - a)[u] * s, a[v] + (b - a)[v] * t
            if box["rot"]:
                p = hornear.turn(p - C, box["rot"][0], box["rot"][1]) + C
            if (np.min([outside(p, o) for o in boxes if o is not box], axis=0) > 0).any():
                shown.append(side)
        box["faces"] = shown
    return boxes


def open_part(boxes, eye=(0, 0.6, 0), count=9000):
    """Que parte de lo que se ve desde dentro es cielo."""
    i = np.arange(count) + 0.5
    y, a = 1 - 2 * i / count, i * 2.399963
    d = np.stack([np.sqrt(1 - y * y) * np.cos(a), y, np.sqrt(1 - y * y) * np.sin(a)], 1)
    free = np.ones(count, bool)
    for box in boxes:
        o = local(np.array([C + np.array(eye)]), box)[0]
        dd = local(C + d, box) - local(np.array([C]), box)
        with np.errstate(all="ignore"):
            t1, t2 = (np.array(box["from"]) - o) / dd, (np.array(box["to"]) - o) / dd
        near, far = np.minimum(t1, t2).max(1), np.maximum(t1, t2).min(1)
        free &= ~((near < far) & (far > 0))
    return free.mean(), d[free]


# ---------------------------------------------------------------- rocas sueltas

def loose(shape):
    r = np.random.default_rng(90 + shape)
    long = ((13, 8, 10), (9, 13, 8), (14, 7, 11))[shape]
    out = []
    for k, (axis, angle, size) in enumerate(((None, 0, 0.8), ("y", 45, 0.92), ("z", -22.5, 0.88), ("x", 45, 0.8))):
        half = np.roll(long, k % 2) * size / 2 * r.uniform(0.85, 1.1, 3)
        move = r.uniform(-2.2, 2.2, 3) * (k > 0)
        out.append({"name": "roca_%d" % k, "g": ("cuerpo", "canto_girado", "saliente", "pico")[k], "tone": r.uniform(-0.06, 0.06),
                    "from": list(C + move - half), "to": list(C + move + half), "rot": (axis, angle, list(C)) if axis else None})
    return out


if __name__ == "__main__":
    what, photo = sys.argv[1], sys.argv[2]
    if what == "core":
        for f in (1, 0):
            els, image = core(f)
            assemble("chibaku_core" + ("_1" if f else ""), els, image, 1.0)
            montar.shots(photo.replace(".png", "_%d.png" % f), around(1, ((0, 0, 48), (20, 14, 40), (0, 0, -48))), crop=.5)
    elif what == "medir":
        part_open, where = open_part(slabs())
        print("abierto", round(part_open * 100, 2), "%", np.round(where[:: max(1, len(where) // 25)], 2).tolist())
    elif what == "ball":
        whole = seen_faces(slabs())
        order = np.argsort([(-1 if b["g"] == "piedras_clavadas" else 0) * -100 + (i * 7) % 26 for i, b in enumerate(whole)])
        arrived = {int(b): k for k, b in enumerate(order)}
        scale = 2.42
        for f in (5, 0, 1, 2, 3, 4):
            if f == 5:                                       # agrietada: cada losa se ha soltado un poco
                loose_r = np.random.default_rng(5)
                moved = []
                for b in whole:
                    c = (np.array(b["from"]) + np.array(b["to"])) / 2 - C
                    k = int(np.argmax(np.abs(c)))
                    push = np.zeros(3)
                    push[k] = np.sign(c[k]) * loose_r.uniform(0.2, 0.6) * (b["g"] != "piedras_clavadas")   # esas ya rozan el limite de vanilla
                    moved.append(dict(b, **{"from": list(np.array(b["from"]) + push), "to": list(np.array(b["to"]) + push)}))
                els, image = hornear.bake(moved, rock(moved, True), 512, 2)
                assemble("chibaku_ball_5", els, image, scale)
            else:
                els, image = hornear.bake(whole, rock(whole), 512, 2)
                count = (5, 11, 17, 23, len(whole))[f]
                mine = [e for i, e in enumerate(els) if arrived[i] < count]
                assemble("chibaku_ball" + ("_%d" % f if f else ""), mine, image, scale, "chibaku_ball")
            if f in (2, 4, 5):
                montar.shots(photo.replace(".png", "_%d.png" % f), around(1, ((0, 15, 78), (55, 30, 50), (-60, -25, 45))), crop=.42)
    elif what == "rocks":
        for f in (2, 1, 0):
            shape = seen_faces(loose(f))
            els, image = hornear.bake(shape, rock(shape), 128, 2)
            assemble("chibaku_rocks" + ("_%d" % f if f else ""), els, image, 1.0)
            montar.shots(photo.replace(".png", "_%d.png" % f), around(1, ((0, 10, 34), (24, 16, 22), (-25, -12, 18))), crop=.42)
