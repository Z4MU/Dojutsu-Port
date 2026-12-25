"""Modelos de la tanda corta del Rinnegan: receptor negro (DJT-512), alma (DJT-514) y Rey del Infierno (DJT-515).

    py -3 tools/modelos/caminos_modelo.py receptor|alma|rey <foto.png>      (Blockbench abierto y con el turno)

Hechos desde cero con la ficha 3.60 de INVESTIGACION_VISUAL_NARUTO.md. Se montan en Blockbench por partes con nombre, cada
uno en su pestana, y desde ahi se exportan.
"""
import sys

import numpy as np

import hornear
import montar
from chibaku_modelo import around, assemble, noise


# ---------------------------------------------------------------- receptor negro: +Z es la punta

def receiver():
    def rod(name, group, half, z0, z1):
        return {"name": name, "g": group, "from": [8 - half, 8 - half, z0], "to": [8 + half, 8 + half, z1]}

    boxes = [rod("vara", "vara", 1.0, -3, 14.5), rod("punta_1", "punta", 0.7, 14.5, 17), rod("punta_2", "punta", 0.35, 17, 19)]

    def colour(p, n, box):
        half = (box["to"][0] - box["from"][0]) / 2
        edge = np.sort(np.abs(p - 8)[:, :2], 1)[:, 0] > half - 0.3          # el canto, apenas mas claro; nada de brillo
        base = np.where(edge[:, None], np.array([0x2E, 0x2E, 0x34]), np.array([0x17, 0x17, 0x1A]))
        return hornear.opaque(base * (1 + 0.10 * noise(p, 0.5))[:, None])

    return hornear.bake(boxes, colour, 64, 2)


if __name__ == "__main__":
    what, photo = sys.argv[1], sys.argv[2]
    if what == "receptor":
        assemble("black_receiver", *receiver(), 1.0)
        montar.shots(photo, around(1, ((30, 14, 20), (40, 0, 0), (4, 5, 34))), crop=.45)
