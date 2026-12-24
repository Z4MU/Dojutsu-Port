"""Textura animada del fuego negro de Hinokagutsuchi (DJT-374): dos dibujos de 32x32 con ocho fotogramas.

    py -3 tools/modelos/black_fire_textura.py [foto.png]      (no necesita Blockbench)

Dibujada desde cero, con los mismos colores que la llama del Amaterasu (black_flame_modelo.py): lenguas negras rasgadas,
con el borde gris a trozos. Cada lengua sube y se mece sin salto al repetirse; las del lado izquierdo casan con las del
derecho, para que dos bloques seguidos no dejen costura.
"""
import json
import pathlib
import sys

import numpy as np
from PIL import Image

BLACK, STREAK, GLOOM, ASH = (5, 5, 6), (16, 17, 20), (27, 29, 32), (138, 145, 140)
SIZE, FRAMES = 32, 8
OUT = pathlib.Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/dojutsu/textures/block"


def inside(x, y, frame, tongues):
    """Verdadero dentro de la llama. x da la vuelta al bloque; y va de 0 en el suelo a 1 arriba."""
    t = 2 * np.pi * frame / FRAMES
    out = np.zeros(x.shape, bool)
    for centre, wide, tall, phase in tongues:
        top = tall + 0.10 * np.sin(t + phase)
        sway = 0.05 * np.sin(t + phase - 5 * y) * y
        away = np.abs((x - centre - sway + 0.5) % 1 - 0.5)
        along = np.clip(y / top, 0, 1)
        width = wide * (1 - along) ** 0.7 * (1 + 0.28 * np.sin(18 * y + 3 * phase - t))
        out |= (y < top) & (away < width)
        # una punta que se suelta y sube
        rise = (frame / FRAMES + phase / 6.283) % 1
        spot = tall * 0.85 + 0.30 * rise
        out |= (away * 1.6) ** 2 + (y - spot) ** 2 < (0.055 * (1 - rise)) ** 2
    return out


def draw(seed):
    rnd = np.random.default_rng(seed)
    tongues = [((k + rnd.uniform(0.2, 0.8)) / 6, rnd.uniform(0.09, 0.14), rnd.uniform(0.42, 0.88), rnd.uniform(0, 6.283)) for k in range(6)]
    strip = np.zeros((SIZE * FRAMES, SIZE, 4), np.uint8)
    col, row = np.meshgrid((np.arange(SIZE) + 0.5) / SIZE, 1 - (np.arange(SIZE) + 0.5) / SIZE)
    px = 1 / SIZE
    for frame in range(FRAMES):
        body = inside(col, row, frame, tongues)
        t = 2 * np.pi * frame / FRAMES
        edge = body & ~(inside(col + px, row, frame, tongues) & inside(col - px, row, frame, tongues) & inside(col, row + px, frame, tongues))
        edge &= (np.sin(25 * row + 12.566 * col - t + seed) > -0.35) & (row > 0.12)
        streak = np.sin(25.13 * col + 2.2 * np.sin(8 * row - t + seed))
        image = np.zeros((SIZE, SIZE, 4), np.uint8)
        for mask, colour in ((body, BLACK), (body & (streak > 0.7), STREAK), (body & (streak > 0.94), GLOOM), (edge, ASH)):
            image[mask] = (*colour, 255)
        strip[frame * SIZE:(frame + 1) * SIZE] = image
    return strip


if __name__ == "__main__":
    strips = []
    for index, seed in enumerate((3, 11)):
        strips.append(draw(seed))
        Image.fromarray(strips[-1]).save(OUT / f"black_fire_{index}.png", optimize=True)
        (OUT / f"black_fire_{index}.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 2}}) + "\n", encoding="utf-8", newline="\n")
    if len(sys.argv) > 1:
        sheet = Image.new("RGB", (SIZE * FRAMES, SIZE * 2), (110, 140, 90))
        for index, strip in enumerate(strips):
            for frame in range(FRAMES):
                tile = Image.fromarray(strip[frame * SIZE:(frame + 1) * SIZE])
                sheet.paste(tile, (frame * SIZE, index * SIZE), tile)
        sheet.resize((SIZE * FRAMES * 6, SIZE * 12), Image.NEAREST).save(sys.argv[1])
