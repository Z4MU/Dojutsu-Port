"""Pinta la textura animada del impacto de Drilling Air Bullet (DJT-263): una bola de humo gris.

    py -3 tools/modelos/drilling_air_bullet_humo_textura.py <salida.png>      (escribe tambien <salida.png>.mcmeta)

64 x 64 por fotograma, 16 fotogramas: cuatro tonos de 32 x 32, de claro a oscuro: (0,0), (32,0), (0,32) y (32,32). Cada cara
del modelo usa el de su sitio en el bulto: claro arriba y gris abajo. Dentro de cada tono, solo ondas muy suaves: con
manchas de contraste parecia piedra. Sin el naranja del anime, que pareceria una tecnica de fuego (ficha 3.12).
"""
import sys

import numpy as np

from llamas import FRAMES, save

TONES = (218, 219, 221), (190, 191, 194), (160, 161, 165), (112, 113, 118)


def tone(color, f, k):
    y, x = (np.mgrid[0:32, 0:32] + 0.5) * 2 * np.pi / 32
    t = 2 * np.pi * f / FRAMES
    wave = np.sin(x + 1.2 * np.sin(y + t) + k) + np.sin(2 * y + 1.1 * np.sin(x - t) + 2 * k)
    img = np.zeros((32, 32, 4), np.uint8)
    img[..., :3] = np.clip(np.array(color) + np.where(wave > 0.9, 6, np.where(wave < -0.9, -9, 0))[..., None], 0, 255)
    img[..., 3] = 205
    return img


if __name__ == "__main__":
    frames = []
    for f in range(FRAMES):
        a, b, c, d = (tone(color, f, k) for k, color in enumerate(TONES))
        frames.append(np.vstack([np.hstack([a, b]), np.hstack([c, d])]))
    save(frames, sys.argv[1], 2)
