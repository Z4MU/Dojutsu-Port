"""Pinta la textura animada de Wind Mode (DJT-265). El modelo se hace en Blockbench; esto, solo el .png.

    py -3 tools/modelos/wind_mode_textura.py <salida.png>      (escribe tambien <salida.png>.mcmeta)

128 x 128 por fotograma, 16 fotogramas en vertical. Dos cintas desenrolladas: la que sube, de 70 x 40, en (0,0), y la que
baja, mas corta, de 49 x 40, en (0,40). Cada 7 columnas son un plano del modelo de 22,5 grados.

Ficha 3.13 de docs/INVESTIGACION_VISUAL_NARUTO.md: arcos abiertos, anchos en el centro y afilados en las puntas, translucidos y
sin contorno. Blanco con las puntas verdes, a eleccion del usuario; el verde dominante se guarda para Wind Cloak.
"""
import sys

import numpy as np

from llamas import FRAMES, save

WHITE, PALE, GREY = (255, 255, 255), (232, 240, 240), (112, 136, 156)
MINT, GREEN = (143, 235, 200), (0, 215, 137)
SEGMENT, HIGH = 7, 40


def ribbon(f, segments, start, end, half=3.4, tip=0.18):
    """Una cinta de `segments` planos, de la fila `start` a la `end`; `half` es la media altura en el centro."""
    wide = SEGMENT * segments
    y, x = np.mgrid[0:HIGH, 0:wide] + 0.5
    s = x / wide
    d = y - (start + (end - start) * s + 1.1 * np.sin(2 * np.pi * s))
    thick = 0.5 + (half - 0.5) * np.sin(np.pi * s) ** 1.4
    edge = np.minimum(s, 1 - s)                                  # 0 en las dos puntas
    on = np.abs(d) < thick
    core = on & (d > -thick * 0.62) & (d < -thick * 0.08)        # nucleo blanco y fino; el resto, velo y rendijas
    img = np.zeros((HIGH, wide, 4), np.uint8)
    alpha = np.where(on, 128, 0)
    img[on] = PALE + (0,)
    low = on & (d > thick * 0.62)
    img[low], alpha[low] = GREY + (0,), 217      # oscuro: es lo que se ve sobre la nieve
    img[core], alpha[core] = WHITE + (0,), 235
    # todo corre a lo largo, hacia la punta; dos periodos por cinta, para que repita exacto
    period = wide / 2
    along = (x - wide * f / FRAMES) % period
    for lane, offset, length in ((-0.86, 0.10, 0.50), (0.14, 0.45, 0.62), (0.52, 0.0, 0.46)):
        slit = on & (np.abs(d - lane * thick) < 0.55) & ((along - offset * period) % period < length * period) & (edge > 0.13)
        alpha[slit] = 0
    streak = on & ~core & (np.abs(d - 0.33 * thick) < 0.5) & ((along - 0.1 * period) % period < 0.3 * period)
    img[streak], alpha[streak] = WHITE + (0,), 190
    img[on & (edge < tip)] = MINT + (0,)
    img[on & (edge < tip * 0.62)] = GREEN + (0,)
    alpha = np.where(on & (edge < tip), np.interp(edge, (0, 0.05, tip), (120, 185, 190)), alpha)
    # dos hebras sueltas: una por encima y otra mas corta por debajo
    for side, length, phase in ((-1, 0.36, 0.0), (1, 0.22, 0.55)):
        a = (s - f / FRAMES + phase) % 1
        strand = (np.abs(d - side * (thick + 1.9)) < 0.5) & (a < length) & (edge > 0.12)
        img[strand], alpha[strand] = WHITE + (0,), 140
    img[..., 3] = alpha
    return img


if __name__ == "__main__":
    frames = []
    for f in range(FRAMES):
        img = np.zeros((128, 128, 4), np.uint8)
        img[0:HIGH, 0:70] = ribbon(f, 10, 34, 5)
        img[HIGH:2 * HIGH, 0:49] = ribbon(f, 7, 7, 27)
        frames.append(img)
    save(frames, sys.argv[1], 1)
