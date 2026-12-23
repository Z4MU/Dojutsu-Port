"""Pinta la textura animada del Big Ball Rasengan (DJT-261). El modelo se hace en Blockbench; esto, solo el .png.

    py -3 tools/modelos/big_ball_rasengan_textura.py <salida.png>      (escribe tambien <salida.png>.mcmeta)

128 x 128 por fotograma, 16 fotogramas en vertical:
    corteza de 48 x 48: X en (0,0), Y en (48,0), Z en (0,48). Muy transparente, con muchas vetas finas que se cruzan
    cara interior de 24 x 24, casi opaca: X en (96,0), Y en (96,24), Z en (0,96)
    colores lisos de 8 x 8: blanco del nucleo en (48,48), resplandor en (56,48), celeste de la bola en (48,56)
        y un celeste intermedio en (56,56), para los cantos que quedan delante del centro: en azul harian un marco
    cuatro rayas de 32 x 4 desde (64,64), una debajo de otra: destellos rectos que se pierden hacia la punta (derecha).
        Cada raya es una pieza girada y no un dibujo torcido, para que salga recta. Sin la corona del Rasengan

El azul medio solo se ve en el canto: una esfera celeste, algo menor, tapa el resto por detras del nucleo.

Ficha 3.15 de docs/INVESTIGACION_VISUAL_NARUTO.md: centro blanco mucho mayor que el del Rasengan, bola celeste
clara y vetas cruzadas de un tono parecido.
"""
import sys

import numpy as np

from llamas import FRAMES, save

WHITE, GLOW, PALE = (255, 255, 255), (216, 244, 255), (150, 218, 250)
EDGE = (128, 200, 250)
VEINS = (186, 234, 255), (92, 176, 238)
DEEP, BLUE, SOFT = (84, 158, 236), (94, 168, 240), (108, 180, 244)
RAY = (232, 248, 255)
ARCS = 22
rnd = np.random.default_rng(261)
AXES = rnd.normal(size=(ARCS, 3))
AXES /= np.linalg.norm(AXES, axis=1)[:, None]
START, LENGTH = rnd.uniform(0, 2 * np.pi, ARCS), rnd.uniform(1.6, 3.6, ARCS)
TURN, OFFSET = rnd.choice([-1, 1], ARCS), rnd.uniform(-0.75, 0.75, ARCS)


def sphere(axis, size):
    """El punto de la esfera que cae en cada pixel mirando por `axis`."""
    y, x = np.mgrid[0:size, 0:size] + 0.5
    u, v = 2 * x / size - 1, 1 - 2 * y / size
    depth = np.sqrt(np.clip(1 - u ** 2 - v ** 2, 0, 1))
    p = np.stack({"x": (depth, v, u), "y": (u, depth, v), "z": (u, v, depth)}[axis], -1)
    return p / np.linalg.norm(p, axis=-1)[..., None]


def patches(axis, size, f, alpha):
    """Manchas curvas de tres azules proximos, que dan una vuelta alrededor del eje Y en el bucle."""
    p, t = sphere(axis, size), 2 * np.pi * f / FRAMES
    a, b, c = p[..., 0] * np.cos(t) + p[..., 2] * np.sin(t), p[..., 1], p[..., 2] * np.cos(t) - p[..., 0] * np.sin(t)
    field = np.sin(4.1 * a + 2.2 * np.sin(3.4 * b + 1)) + np.sin(4.7 * b + 2 * np.sin(3.1 * c)) + np.sin(3.9 * c + a)
    img = np.zeros((size, size, 4), np.uint8)
    img[...] = BLUE + (alpha,)
    img[field > 0.75] = SOFT + (alpha,)
    img[field < -0.75] = DEEP + (alpha,)
    return img


def shell(axis, f):
    p, img = sphere(axis, 48), patches(axis, 48, f, 32)
    for i in range(ARCS):
        a = AXES[i]
        side = np.cross(a, (0.3, 0.9, 0.2))
        side /= np.linalg.norm(side)
        run = (np.arctan2(p @ np.cross(a, side), p @ side) * TURN[i] - START[i] - 2 * np.pi * f / FRAMES) % (2 * np.pi)
        img[(np.abs(p @ a - OFFSET[i]) < 0.022) & (run < LENGTH[i])] = VEINS[i % 2] + (120,)
    return img


def ray(k, f):
    """Una raya de 32 x 4: opaca en la bola y perdiendose hacia la punta. Cada una late a su ritmo."""
    img = np.zeros((4, 32, 4), np.uint8)
    reach = 1 - (np.arange(32) + 0.5) / (26 + 6 * np.sin(2 * np.pi * f / FRAMES + k * np.pi / 2))
    img[...] = RAY + (0,)
    img[..., 3] = np.where(reach > 0, 60 + np.floor(reach * 4) * 45, 0).clip(0, 215)
    return img


if __name__ == "__main__":
    frames = []
    for f in range(FRAMES):
        img = np.zeros((128, 128, 4), np.uint8)
        img[0:48, 0:48], img[0:48, 48:96], img[48:96, 0:48] = shell("x", f), shell("y", f), shell("z", f)
        img[0:24, 96:120], img[24:48, 96:120] = patches("x", 24, f, 235), patches("y", 24, f, 235)
        img[96:120, 0:24] = patches("z", 24, f, 235)
        img[48:56, 48:56], img[48:56, 56:64] = WHITE + (255,), GLOW + (130,)
        img[56:64, 48:56], img[56:64, 56:64] = PALE + (235,), EDGE + (200,)
        for k in range(4):
            img[64 + 4 * k:68 + 4 * k, 64:96] = ray(k, f)
        frames.append(img)
    save(frames, sys.argv[1], 2)
