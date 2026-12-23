"""Piezas comunes para pintar texturas de fuego animadas (DJT-255). Las usan los <jutsu>_textura.py.

Reglas del estilo: tonos planos sin degradado, llamas recortadas, borde claro y oscuro solo por dentro. Todo se repite
exacto en FRAMES fotogramas y con semilla fija, para que la textura salga igual cada vez.
"""
import json

import numpy as np
from PIL import Image

FRAMES = 16
YELLOW, LIGHT, ORANGE, DEEP = (255, 214, 84), (255, 180, 44), (255, 144, 24), (242, 104, 16)
BLOTCH, DARK = (204, 72, 14), (158, 46, 12)
FLAME = ((0.0, DEEP), (0.18, ORANGE), (0.62, LIGHT), (1.15, YELLOW))


def tones(heat, steps, mask=None):
    """Imagen RGBA de tonos planos: cada (limite, color) pinta donde heat lo supera. Bajo el primero, recortado."""
    img = np.zeros(heat.shape + (4,), np.uint8)
    for limit, colour in steps:
        img[heat > limit] = colour + (255,)
    if mask is not None:
        img[~mask] = 0
    return img


def smooth_noise(rnd, height, width, tall=2, wide=1):
    """Ruido 0..1 que casa consigo mismo por los bordes, alargado en vertical como las lenguas de fuego."""
    n = rnd.uniform(0, 1, (height, width))
    for axis, times in ((0, tall), (1, wide)):
        for _ in range(times):
            n = (np.roll(n, 1, axis) + 2 * n + np.roll(n, -1, axis)) / 4
    return (n - n.min()) / (n.max() - n.min())


def rising(noise, f, height):
    """El ruido, subiendo: da una vuelta completa en FRAMES. Repite en vertical hasta cubrir `height` filas."""
    n = np.roll(noise, -round(f * noise.shape[0] / FRAMES), 0)
    return n[np.arange(height) % noise.shape[0]]


def flame(seed, size, peaks, lean):
    """FRAMES llamas recortadas de size (lado, o (alto, ancho)), base abajo. peaks: (sitio, alto, ancho), en fracciones.
    lean: cuanto se inclina la punta hacia la derecha, tambien en fraccion."""
    rnd = np.random.default_rng(seed)
    high, wide = size if isinstance(size, tuple) else (size, size)
    noise = smooth_noise(rnd, FRAMES, wide, 1, 1)
    y, x = np.mgrid[0:high, 0:wide] + 0.5
    y, x = y / high, x / wide
    up = 1 - y
    out = []
    for f in range(FRAMES):
        t = 2 * np.pi * f / FRAMES
        xs = x - lean * up ** 1.6 - 0.05 * np.sin(t + 3 * up) * up
        top = np.max([h * (1 - (np.abs(xs - c) / w) ** 1.6) + 0.06 * np.sin(t + 30 * c) for c, h, w in peaks], axis=0)
        out.append(tones((top - up) * 2.6 + (rising(noise, f, high) - 0.5) * 0.55 * (0.3 + up), FLAME))
    return out


def save(frames, path, frametime=2):
    """Los fotogramas en vertical y su .mcmeta al lado."""
    Image.fromarray(np.vstack(frames)).save(path)
    with open(path + ".mcmeta", "w", encoding="utf-8", newline="\n") as f:
        json.dump({"animation": {"frametime": frametime}}, f, indent=2)
        f.write("\n")
