"""Pinta la textura animada de Drilling Air Bullet (DJT-263). El modelo se hace en Blockbench; esto, solo el .png.

    py -3 tools/modelos/drilling_air_bullet_textura.py <salida.png>      (escribe tambien <salida.png>.mcmeta)

128 x 128 por fotograma, 16 fotogramas en vertical:
    la burbuja, una cara de 36 x 36 por lado: arriba +X +Y +Z y debajo -X -Y -Z, cada columna un eje. El vuelo va hacia +Z
    las estelas de detras, de 48 x 48, en (0,80): rectas, algo cerradas hacia atras y perdiendose

Ficha 3.12 de docs/INVESTIGACION_VISUAL_NARUTO.md: una burbuja de aire hueca, sin nucleo ni azul, con vapor blanco en el
frente y un remolino de arcos alrededor del eje de vuelo. Van en helice: perpendiculares al vuelo parecian aros de barril.
Sin caras interiores: dos capas translucidas dibujaban una cuadricula. No es un taladro ni un cometa.
"""
import sys

import numpy as np

from llamas import FRAMES, save

WHITE, VAPOR, GREY = (255, 255, 255), (240, 245, 248), (206, 214, 220)
SHADE = (158, 172, 184)         # filo de los arcos: sin el, el blanco se perdia contra el cielo
CELLS, R2, SIZE = 12, 35.5, 36
# arcos: angulo al frente de su cabeza (0 = punta, pi = cola), giro donde esta la cabeza, largo y media anchura. La cola de
# cada arco, fina, queda atras en el giro y en el vuelo; ninguno pasa de un tercio de vuelta
ARCS = ((0.30, 1.0, 2.1, 0.20), (0.42, 3.5, 1.3, 0.16), (0.36, 5.4, 1.7, 0.18), (0.95, 2.3, 1.9, 0.18), (1.05, 4.6, 1.5, 0.16),
        (0.98, 6.2, 1.2, 0.14), (1.55, 1.2, 1.6, 0.16), (1.65, 3.6, 2.0, 0.18), (1.58, 5.5, 1.3, 0.16), (2.05, 0.2, 1.9, 0.20),
        (2.20, 2.6, 1.1, 0.16), (2.10, 4.4, 1.5, 0.19))
PITCH = 0.52                    # unos 27 grados respecto al plano perpendicular al vuelo


def surface(axis, sign):
    """El punto de los bloques del modelo que cae en cada pixel mirando por `axis`, del lado `sign`."""
    y, x = np.mgrid[0:SIZE, 0:SIZE] + 0.5
    half = CELLS / 2
    u, v = CELLS * x / SIZE - half, half - CELLS * y / SIZE
    cu, cv = np.floor(u) + 0.5, np.floor(v) + 0.5
    depth = (np.floor(np.sqrt(np.clip(R2 - cu ** 2 - cv ** 2, 0.25, None)) - 0.5) + 1).clip(0, half) * sign
    p = np.stack({"x": (depth, v, u), "y": (u, depth, v), "z": (u, v, depth)}[axis], -1)
    return p / np.linalg.norm(p, axis=-1)[..., None]


def face(axis, sign, f):
    p, t = surface(axis, sign), 2 * np.pi * f / FRAMES
    polar, turn = np.arccos(p[..., 2].clip(-1, 1)), np.arctan2(p[..., 1], p[..., 0])
    img = np.zeros((SIZE, SIZE, 4), np.uint8)
    img[...] = GREY + (46,)
    front = p[..., 2] + 0.07 * np.sin(3 * turn + t)
    for edge, alpha in ((0.30, 60), (0.52, 100), (0.72, 140)):                  # casquete de vapor
        img[front > edge] = VAPOR + (alpha,)
    for i, (lat, head, length, half) in enumerate(ARCS):
        run = ((head - turn) % (2 * np.pi)) / length                            # 0 en la cabeza, 1 en la cola
        shape = np.sin(np.pi * np.clip(run, 0, 1) ** 0.6)                       # mas ancha cerca de la cabeza
        width = half * (1 + 0.18 * np.sin(t + i * 2.1)) * shape
        gap = np.abs(polar - lat - PITCH * length * run)
        img[(gap < width) & (run < 1)] = SHADE + (170,)
        img[(gap < width * 0.68) & (run < 1)] = WHITE + (225,)
    return img


def wake(f):
    """Estelas: la cola a la izquierda (z menor), la burbuja a la derecha."""
    y, x = np.mgrid[0:48, 0:48] + 0.5
    img = np.zeros((48, 48, 4), np.uint8)
    for k, (at, length, half) in enumerate(((6.5, 34, 1.7), (15.5, 46, 1.2), (32.0, 40, 1.4), (41.5, 30, 1.8))):
        back = (48 - x) / (length + 3 * np.sin(2 * np.pi * f / FRAMES + k * 1.7))
        line = at + (24 - at) * 0.28 * (48 - x) / 48
        on = (back < 1) & (np.abs(y - line) < half * (1 - 0.6 * back))
        img[on] = VAPOR + (0,)
        img[..., 3] = np.where(on, (150 * (1 - np.floor(back * 5) / 5)).clip(0, 255), img[..., 3])
    return img


if __name__ == "__main__":
    frames = []
    for f in range(FRAMES):
        img = np.zeros((128, 128, 4), np.uint8)
        for k, axis in enumerate("xyz"):
            for row, sign in enumerate((1, -1)):
                img[SIZE * row:SIZE * (row + 1), SIZE * k:SIZE * (k + 1)] = face(axis, sign, f)
        img[80:128, 0:48] = wake(f)
        frames.append(img)
    save(frames, sys.argv[1], 1)
