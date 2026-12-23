"""Pinta la textura animada del Rasengan (DJT-260). El modelo se hace en Blockbench; esto, solo el .png.

    py -3 tools/modelos/rasengan_textura.py <salida.png>      (escribe tambien <salida.png>.mcmeta)

128 x 128 por fotograma, 16 fotogramas en vertical:
    corteza X en (0,0), Y en (32,0), Z en (0,32), de 32 x 32: azul translucido con vetas. Una por eje de la bola
    cara interior de la corteza, casi opaca: X en (0,64), Y en (32,64), Z en (0,96). Es la que da cuerpo a la bola; la de
        fuera va muy transparente para no tenir el centro
    colores lisos de 8 x 8 en y=0: blanco del nucleo (64) y cian del resplandor (80)
    corona de 64 x 64 en (64,64): banda de rayitas radiales, separada de la bola por un hueco vacio

Como en el anime (docs/INVESTIGACION_VISUAL_NARUTO.md, 3.14): azul medio hasta el canto, sin contorno, y el blanco es
solo un punto con un resplandor cian. Las vetas son arcos finos de circulos maximos, cada uno con su eje, porque el chakra
gira en muchas direcciones a la vez; se calculan en la esfera y por eso casan entre las tres cortezas.
"""
import sys

import numpy as np

from llamas import FRAMES, save

WHITE, CYAN, VEIN, RAY = (255, 255, 255), (168, 236, 255), (156, 204, 250), (112, 184, 236)
DEEP, BLUE, SOFT = (78, 150, 232), (92, 164, 240), (112, 180, 246)     # manchas suaves, casi del mismo tono
SHEET, SIZE, ARCS, RAYS = 128, 32, 7, 60
rnd = np.random.default_rng(260)
AXES = rnd.normal(size=(ARCS, 3))
AXES /= np.linalg.norm(AXES, axis=1)[:, None]
START, LENGTH = rnd.uniform(0, 2 * np.pi, ARCS), rnd.uniform(1.8, 3.0, ARCS)
TURN = rnd.choice([-1, 1], ARCS)
OFFSET = rnd.uniform(-0.5, 0.5, ARCS)       # no todos pasan por el centro: si no, se cruzan en los mismos sitios


def sphere(axis):
    """El punto de la esfera que cae en cada pixel mirando por `axis`."""
    y, x = np.mgrid[0:SIZE, 0:SIZE] + 0.5
    u, v = (x - 16) / 16, (16 - y) / 16
    depth = np.sqrt(np.clip(1 - u ** 2 - v ** 2, 0, 1))
    p = np.stack({"x": (depth, v, u), "y": (u, depth, v), "z": (u, v, depth)}[axis], -1)
    return p / np.linalg.norm(p, axis=-1)[..., None]


def patches(axis, f, alpha):
    """Manchas curvas de tres azules proximos, que dan una vuelta alrededor del eje Y en el bucle."""
    p, t = sphere(axis), 2 * np.pi * f / FRAMES
    a, b, c = p[..., 0] * np.cos(t) + p[..., 2] * np.sin(t), p[..., 1], p[..., 2] * np.cos(t) - p[..., 0] * np.sin(t)
    field = np.sin(3.1 * a + 2.2 * np.sin(2.4 * b + 1)) + np.sin(3.7 * b + 2.0 * np.sin(2.1 * c)) + np.sin(2.9 * c + a)
    img = np.zeros((SIZE, SIZE, 4), np.uint8)
    img[...] = BLUE + (alpha,)
    img[field > 0.75] = SOFT + (alpha,)
    img[field < -0.75] = DEEP + (alpha,)
    return img


def shell(axis, f):
    p, img = sphere(axis), patches(axis, f, 45)
    for i in range(ARCS):
        a = AXES[i]
        side = np.cross(a, (0.3, 0.9, 0.2))
        side /= np.linalg.norm(side)
        angle = np.arctan2(p @ np.cross(a, side), p @ side)
        run = (angle * TURN[i] - START[i] - 2 * np.pi * f / FRAMES) % (2 * np.pi)
        t = run / LENGTH[i]                                     # 0 en la cola del arco, 1 en la cabeza
        near = np.abs(p @ a - OFFSET[i]) < 0.036
        img[near & (t < 1)] = VEIN + (190,)
    return img


def corona(f):
    """De 0,65 a 0,8 diametros del centro; el plano mide 26 unidades y la bola, 16. Las rayitas tiemblan un pixel."""
    y, x = np.mgrid[0:64, 0:64] + 0.5
    dx, dy = x - 32, y - 32
    dist = np.hypot(dx, dy)
    n = np.round(np.arctan2(dy, dx) / (2 * np.pi) * RAYS).astype(int) % RAYS
    a = n * 2 * np.pi / RAYS
    off = np.abs(dy * np.cos(a) - dx * np.sin(a))               # separacion al eje de su rayita, en pixeles
    wave = np.sin(2 * np.pi * f / FRAMES + n * 2.4)
    img = np.zeros((64, 64, 4), np.uint8)
    img[(off < 0.6) & (dist > 25.6) & (dist < 30.6 + 0.9 * wave)] = RAY + (200,)
    return img


if __name__ == "__main__":
    frames = []
    for f in range(FRAMES):
        img = np.zeros((SHEET, SHEET, 4), np.uint8)
        img[0:32, 0:32], img[0:32, 32:64], img[32:64, 0:32] = shell("x", f), shell("y", f), shell("z", f)
        img[64:96, 0:32], img[64:96, 32:64] = patches("x", f, 235), patches("y", f, 235)
        img[96:128, 0:32] = patches("z", f, 235)
        img[0:8, 64:72], img[0:8, 80:88] = WHITE + (255,), CYAN + (100,)
        img[64:, 64:] = corona(f)
        frames.append(img)
    save(frames, sys.argv[1], 1)
