"""Pinta la textura animada de Wind Cloak (DJT-266). El modelo se hace en Blockbench; esto, solo el .png.

    py -3 tools/modelos/wind_cloak_textura.py <salida.png>      (escribe tambien <salida.png>.mcmeta)

128 x 128 por fotograma, 16 fotogramas en vertical, a 3 pixeles por pixel de modelo:
    espalda, 27 x 36, en (0,0)             solapa, 12 x 36, en (30,0)
    cuello por detras, 39 x 13, en (45,0)  cuello por un lado, 24 x 13, en (45,18); el frente, a la derecha
    faldon por detras, 39 x 29, en (0,40)  la raja de atras, a la izquierda; la punta, abajo a la derecha
    faldon por un lado, 33 x 33, en (48,40)  el frente a la izquierda; la punta, abajo a la derecha

Ficha 3.16 de docs/INVESTIGACION_VISUAL_NARUTO.md: un abrigo abierto, como el del modo Kurama de Naruto. El aire corre del cuello
a las puntas, hacia abajo: hacia arriba pareceria fuego. Blanco con las puntas verdes, a eleccion del usuario.
"""
import sys

import numpy as np

from llamas import FRAMES, save

WHITE, PALE, EDGE = (255, 255, 255), (228, 240, 238), (112, 136, 156)
MINT, GREEN = (143, 235, 200), (0, 215, 137)


def cloth(f, high, wide, left, right, green, phases, tail=False, joined=0.0, drop=0):
    """Un pano entre las curvas left(v) y right(v), en fracciones del ancho; v va de 0 arriba a 1 en la punta.
    `green`: a partir de que v empieza el color. `phases`: un hilo de aire por cada una. Hasta `joined` el borde izquierdo es la
    costura con el otro lado y no se dibuja; `drop`: filas de tela que hay por encima, para que los hilos pasen seguidos."""
    y, x = np.mgrid[0:high, 0:wide] + 0.5
    v, u = y / high, x / wide
    lo, hi = left(v), right(v)
    wave = 0.02 * np.sin(2 * np.pi * (2 * v - f / FRAMES)) * v
    a = (u - lo - wave) / np.maximum(hi - lo, 1e-6)               # 0 en un borde, 1 en el otro
    on = (a >= 0) & (a <= 1)
    near = np.minimum(a, 1 - a) * (hi - lo) * wide                # pixeles hasta el borde mas cercano
    img = np.zeros((high, wide, 4), np.uint8)
    img[on] = PALE + (0,)
    alpha = np.where(on, 138, 0)
    # hilos de aire que siguen la caida del pano y corren hacia abajo; cada uno repite cada 16 filas
    phases = np.array(phases)
    count = len(phases)
    lane = np.clip((a * count).astype(int), 0, count - 1)
    middle = np.abs(a * count - lane - 0.5) * (hi - lo) * wide / count
    run = (y + drop - 2 * f + phases[lane]) % 16
    thread = on & (middle < 0.62)
    img[thread & (run < 10)], alpha[thread & (run < 10)] = WHITE + (0,), 215
    if tail:                                                      # rendijas: se ve a traves
        slit = on & (np.abs(a * count - lane - 0.98) * (hi - lo) * wide / count < 0.5) & (run > 8) & (v > 0.25) & (near > 1.2)
        alpha[slit] = 0
    # el color baja por hilos: unos se tinen antes que otros
    start = green + 0.10 * ((phases[lane] % 7) / 6 - 0.5)
    img[on & (v > start)] = MINT + (0,)
    img[on & (v > start + 0.45 * (1 - green))] = GREEN + (0,)
    alpha = np.where(on & (v > start), np.maximum(alpha, 165), alpha)
    rim = on & (near < 1.0) & ((v > joined) | (a > 0.5))
    img[rim & (v < start) & (a > 0.5)], alpha[rim & (v < start) & (a > 0.5)] = EDGE + (0,), 205
    img[rim & (v < start) & (a <= 0.5)], alpha[rim & (v < start) & (a <= 0.5)] = WHITE + (0,), 225
    img[..., 3] = alpha
    return img


def collar(f, wide, behind):
    """El cuello, con las esquinas de atras en pico. Por detras, el centro baja; por el lado, muere hacia el frente."""
    high = 13
    y, x = np.mgrid[0:high, 0:wide] + 0.5
    up, u = 1 - y / high, x / wide
    lean = 0.12 if behind else 0.19                               # se abre hacia arriba, para casar en las esquinas
    if behind:
        top = 0.56 + 0.44 * np.abs(2 * u - 1) ** 1.6
        on = (np.minimum(u, 1 - u) > lean * (1 - up)) & (up < top)
    else:
        top = 1 - 0.95 * np.clip((u - 0.05) / 0.95, 0, 1) ** 1.3
        on = (u > lean * (1 - up)) & (up < top)
    img = np.zeros((high, wide, 4), np.uint8)
    img[on] = PALE + (150,)
    img[on & (x % 5 < 1) & ((y - f + 5 * (x // 5)) % 8 < 5)] = WHITE + (215,)
    rim = on & ((top - up) * high < 1.1)
    img[rim] = WHITE + (230,)
    corner = np.minimum(u, 1 - u) if behind else u
    img[on & (up > 0.62) & (corner < 0.20)] = MINT + (195,)
    img[on & (up > 0.80) & (corner < 0.14)] = GREEN + (205,)
    return img


def strand(img, f, path, phase, length=0.3):
    """Una hebra suelta junto al borde, que baja y se va."""
    high, wide = img.shape[:2]
    for i in range(3 * high):
        v = i / (3 * high)
        if (v - f / FRAMES - phase) % 1 < length and v > 0.12:
            r, c = int(v * high), int(path(v) * wide)
            if 0 <= c < wide and img[r, c, 3] == 0:
                img[r, c] = (WHITE if v < 0.6 else MINT) + (170,)


if __name__ == "__main__":
    frames = []
    for f in range(FRAMES):
        img = np.zeros((128, 128, 4), np.uint8)
        img[0:36, 0:27] = cloth(f, 36, 27, lambda v: 0.0 * v, lambda v: 1 + 0.0 * v, 2.0,
                                (14, 6, 11, 3, 3, 11, 6, 14))
        img[0:36, 30:42] = cloth(f, 36, 12, lambda v: 0.55 * v ** 1.6, lambda v: 1 - 0.25 * v ** 3, 0.82, (5, 12, 1))
        img[0:13, 45:84], img[18:31, 45:69] = collar(f, 39, True), collar(f, 24, False)
        seam = 0.36                                               # la raja no empieza en la cintura: seria una cola
        slit = lambda v: np.clip((v - seam) / (1 - seam), 0, 1) ** 1.35
        back = cloth(f, 29, 39, slit, lambda v: 0.35 + 0.65 * v ** 0.9, 0.62, (3, 11, 6, 14), True, seam, 36)
        strand(back, f, lambda v: slit(v) - 0.07, 0.0)
        strand(back, f, lambda v: 0.35 + 0.65 * v ** 0.9 + 0.06, 0.5, 0.22)
        side = cloth(f, 33, 33, lambda v: 0.02 + 0.98 * v ** 2.1, lambda v: 0.55 + 0.45 * v ** 0.7, 0.62, (9, 2, 13, 5), True)
        strand(side, f, lambda v: 0.02 + 0.98 * v ** 2.1 - 0.08, 0.35)
        img[40:69, 0:39], img[40:73, 48:81] = back, side
        frames.append(img)
    save(frames, sys.argv[1], 1)
