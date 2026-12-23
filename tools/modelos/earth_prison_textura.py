"""Pinta la textura de Earth Prison (DJT-274): granito en cuatro luces, las que Minecraft da a cada cara de un bloque.

    py -3 tools/modelos/earth_prison_textura.py <salida.png>

128 x 128: cuatro cuadros de 64 x 64 (4 bloques de lado, 16 pixeles por bloque). Luz 1 arriba, 0.8 norte y sur, 0.6 este y
oeste, y casi negro para grietas y caras de abajo. Asi el cambio del modelo a los bloques de verdad no se nota.
"""
import sys

import numpy as np
from PIL import Image

LIGHTS = [1.0, 0.8, 0.6, 0.34]
GRANITE = np.array([(127, 86, 70), (138, 95, 79), (149, 103, 86), (159, 114, 97), (170, 127, 110), (186, 146, 130)], float)


def granite():
    rnd = np.random.default_rng(273)
    n = rnd.uniform(0, 1, (64, 64))
    n = 1.4 * n + np.roll(n, 1, 1) + 0.6 * np.roll(n, 1, 0) + 0.5 * np.roll(n, (1, 1), (0, 1))    # manchas de 2 pixeles
    tone = np.digitize(n, np.quantile(n, [0.08, 0.30, 0.62, 0.84, 0.95]))
    return GRANITE[tone]


if __name__ == "__main__":
    base = granite()
    q = [np.clip(base * k, 0, 255).astype(np.uint8) for k in LIGHTS]
    Image.fromarray(np.vstack([np.hstack(q[:2]), np.hstack(q[2:])])).save(sys.argv[1])
