"""Pinta la textura de un modelo a partir de una funcion de color y prepara sus cajas para montar.py (DJT-361).

Cada cara recibe su propio hueco en la textura y cada pixel se pinta preguntando el color del punto del espacio donde cae:
el dibujo pasa de una caja a otra sin costuras y la luz puede ir pintada (en el juego estos modelos van sin sombreado).
"""
import math
import os
import time

import numpy as np
from PIL import Image

FACES = {"north": (2, 0, 0, 1), "south": (2, 1, 0, 1), "west": (0, 0, 2, 1), "east": (0, 1, 2, 1),
         "down": (1, 0, 0, 2), "up": (1, 1, 0, 2)}          # eje, lado (0 desde, 1 hasta), eje de la U y de la V
FLIP_U = {"north", "east"}                                   # la U corre al reves que su eje
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))).replace(os.sep, "/") + "/"
TEXTURES = ROOT + "common/src/main/resources/assets/dojutsu/textures/item/jutsu_3d/%s.png"


def turn(v, axis, degrees):
    a = math.radians(degrees)
    c, s = math.cos(a), math.sin(a)
    x, y, z = v[..., 0], v[..., 1], v[..., 2]
    return np.stack({"x": (x, y * c - z * s, y * s + z * c), "y": (x * c + z * s, y, z * c - x * s),
                     "z": (x * c - y * s, x * s + y * c, z)}[axis], -1)


def bake(boxes, colour, size, density):
    """boxes: dicts con name, from, to, g y, si acaso, rot (eje, grados, centro) y faces (cuales pintar; todas si falta).

    colour(puntos Nx3, normal, caja) devuelve Nx4 de 0 a 255. density: pixeles de textura por unidad de modelo.
    """
    sheet = np.zeros((size, size, 4), np.uint8)
    jobs = []
    for box in boxes:
        a, b = np.array(box["from"], float), np.array(box["to"], float)
        for side in box.get("faces", FACES):
            axis, end, u, v = FACES[side]
            w, h = (max(1, round((b - a)[k] * density)) for k in (u, v))
            jobs.append((h, w, box, side))
    jobs.sort(key=lambda j: (-j[0], -j[1]))
    x = y = row = 0
    out = {id(box): {} for box in boxes}
    for h, w, box, side in jobs:
        if x + w > size:
            x, y, row = 0, y + row, 0
        assert y + h <= size, "la textura de %d se queda corta" % size
        axis, end, u, v = FACES[side]
        a, b = np.array(box["from"], float), np.array(box["to"], float)
        s, t = np.meshgrid((np.arange(w) + 0.5) / w, (np.arange(h) + 0.5) / h)
        s = 1 - s if side in FLIP_U else s
        t = 1 - t if side != "up" else t                     # en la textura, la V va hacia abajo
        p = np.zeros((h, w, 3))
        p[..., axis] = (a, b)[end][axis]
        p[..., u], p[..., v] = a[u] + (b - a)[u] * s, a[v] + (b - a)[v] * t
        n = np.zeros(3)
        n[axis] = 1 if end else -1
        if box.get("rot"):
            r_axis, degrees, centre = box["rot"]
            p, n = turn(p - np.array(centre), r_axis, degrees) + np.array(centre), turn(n, r_axis, degrees)
        sheet[y:y + h, x:x + w] = np.clip(colour(p.reshape(-1, 3), n, box), 0, 255).reshape(h, w, 4).astype(np.uint8)
        k = 16.0 / size
        out[id(box)][side] = {"uv": [round(x * k, 4), round(y * k, 4), round((x + w) * k, 4), round((y + h) * k, 4)]}
        x, row = x + w, max(row, h)
    els = [dict(name=b["name"], g=b["g"], rot=b.get("rot"), faces=out[id(b)],
                **{"from": [round(float(c), 3) for c in b["from"]], "to": [round(float(c), 3) for c in b["to"]]})
           for b in boxes]
    return els, Image.fromarray(sheet)


def merge(solid):
    """Junta los cubos de una rejilla de booleanos en cajas grandes: [(desde, hasta), ...] en celdas."""
    left, boxes = solid.copy(), []
    for x, y, z in np.argwhere(solid):
        if not left[x, y, z]:
            continue
        end = [x + 1, y + 1, z + 1]
        for axis in (0, 1, 2):
            while end[axis] < solid.shape[axis]:
                grown = [slice(x, end[0]), slice(y, end[1]), slice(z, end[2])]
                grown[axis] = slice(end[axis], end[axis] + 1)
                if not left[tuple(grown)].all():
                    break
                end[axis] += 1
        left[x:end[0], y:end[1], z:end[2]] = False
        boxes.append(((x, y, z), tuple(end)))
    return boxes


def ramp(stops, value):
    """Color de una escala [(0..1, 0xRRGGBB), ...], a saltos suaves."""
    xs = [s[0] for s in stops]
    return np.stack([np.interp(value, xs, [(s[1] >> shift) & 255 for s in stops]) for shift in (16, 8, 0)], -1)


def opaque(rgb):
    return np.concatenate([rgb, np.full((len(rgb), 1), 255.0)], 1)


def mount(name, boxes, colour, size, density, display, texture=None):
    """Pinta, monta en Blockbench (en un proyecto propio, que crea si no existe) y exporta."""
    import montar                                            # aqui, para poder pintar sin Blockbench abierto

    els, image = bake(boxes, colour, size, density)
    path = TEXTURES % (texture or name)
    image.save(path)
    if not montar.bb.js("ModelProject.all.some(p=>p.name=='%s')" % name) \
            and not os.path.exists(montar.R + "tools/modelos/%s.bbmodel" % name):
        montar.bb.js("(()=>{newProject(Formats.java_block); Project.name='%s';"
                     "new Texture({name:'%s'}).fromPath('%s').add(false); return 1})()"
                     % (name, os.path.basename(path), path))
    count = montar.build(name, els, sorted({b["g"] for b in boxes}), display, texture)
    montar.bb.js("Texture.all.forEach(t=>t.reloadTexture()); 1")   # si no, se queda con la pintura de la vez anterior
    time.sleep(0.4)
    montar.export(name)
    return count
