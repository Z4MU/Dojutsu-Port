"""Pinta la textura animada de la Gran bola de fuego (DJT-254). El modelo se hace en Blockbench; esto, solo el .png.

    py -3 tools/modelos/great_fireball_textura.py <salida.png>      (escribe tambien <salida.png>.mcmeta)

64 x 64 por fotograma, 16 fotogramas en vertical, en cuatro cuadrantes de 32 x 32:

    lava A | lava B      Discos de lava para las caras de la bola. Borde claro y manchas oscuras DENTRO, como en el
    -------+-------      anime (docs/INVESTIGACION_VISUAL_NARUTO.md, 3.6): al reves que la version de DJT-251.
    lava C | llamas      Lengua 1 | lengua 2 / arco | cola, de 16 x 16, con el fondo recortado.

Todo da la vuelta completa en los 16 fotogramas, asi que el bucle no salta. Semilla fija: sale igual cada vez.
"""
import json
import sys

import numpy as np
from PIL import Image

FRAMES, DISC, SPRITE = 16, 32, 16
YELLOW, LIGHT, ORANGE, DEEP = (255, 214, 84), (255, 180, 44), (255, 144, 24), (242, 104, 16)
BLOTCH, DARK = (204, 72, 14), (158, 46, 12)


def lava(seed):
    """FRAMES discos de lava. Las manchas son grupos de circulos que se mecen; donde se juntan, se funden."""
    rnd = np.random.default_rng(seed)
    n = 13
    angle, dist = rnd.uniform(0, 2 * np.pi, n), 11.5 * np.sqrt(rnd.uniform(0, 1, n))
    cx, cy = 16 + dist * np.cos(angle), 16 + dist * np.sin(angle)
    size, phase, turn = rnd.uniform(1.4, 2.8, n), rnd.uniform(0, 2 * np.pi, n), rnd.choice([-1, 1], n)
    y, x = np.mgrid[0:DISC, 0:DISC] + 0.5
    grain = rnd.uniform(-0.09, 0.09, (DISC, DISC))
    out = []
    for f in range(FRAMES):
        a = phase + turn * 2 * np.pi * f / FRAMES
        field = sum(np.exp(-(((x - cx[i] - 1.8 * np.cos(a[i])) / 1.35) ** 2 + (y - cy[i] - 1.8 * np.sin(a[i])) ** 2)
                           / (size[i] * (1 + 0.18 * np.sin(a[i] * 1 + i))) ** 2) for i in range(n)) + grain
        r = np.hypot(x - 16, y - 16) + 0.7 * np.sin(5 * np.arctan2(y - 16, x - 16) + 2 * np.pi * f / FRAMES)
        img = np.zeros((DISC, DISC, 4), np.uint8)
        img[...] = ORANGE + (255,)
        img[(field > 0.12) & (field < 0.24)] = DEEP + (255,)
        img[(field >= 0.24) & (field < 0.40)] = LIGHT + (255,)    # la veta clara que rodea cada mancha
        img[(field >= 0.40) & (field < 0.50)] = YELLOW + (255,)
        img[(field >= 0.50) & (field < 1.02)] = BLOTCH + (255,)
        img[field >= 1.02] = DARK + (255,)
        img[(r > 11.8) & (field < 0.50)] = LIGHT + (255,)         # aro claro: el borde de la bola brilla
        img[(r > 13.6)] = YELLOW + (255,)
        out.append(img)
    return out


def flames(seed, kind):
    """FRAMES llamas recortadas de 16 x 16, con la base abajo. El ruido sube un pixel por fotograma."""
    rnd = np.random.default_rng(seed)
    noise = rnd.uniform(0, 1, (SPRITE, SPRITE))
    noise = (noise + np.roll(noise, 1, 0) + np.roll(noise, 1, 1) + np.roll(noise, -1, 0)) / 4
    noise = (noise - noise.min()) / (noise.max() - noise.min())
    y, x = np.mgrid[0:SPRITE, 0:SPRITE] + 0.5
    up = (SPRITE - y) / SPRITE                                    # 0 en la base, 1 en la punta
    out = []
    for f in range(FRAMES):
        n = np.roll(noise, -f, 0)
        sway = np.sin(2 * np.pi * f / FRAMES + 3 * up)
        if kind == "arco":
            # Arco de fuego que sale de la bola y vuelve a ella, como una protuberancia solar: fino y mas ancho en
            # los pies. Si es grueso y regular parece el asa de una taza.
            band = np.abs(np.hypot((x - 8) / 6.6, (SPRITE - y) / (12.5 + 1.2 * sway)) - 1) * 6
            heat = 0.95 - band * 0.95 - 0.45 * up + (n - 0.5) * 0.9
        else:
            # Varias puntas de distinta altura que se inclinan al subir, como el fuego de Minecraft: (sitio, alto, ancho).
            peaks = {"lengua1": ((3.6, 0.52, 2.6), (7.2, 0.98, 3.0), (11.6, 0.62, 2.8)),
                     "lengua2": ((4.6, 0.80, 2.8), (9.4, 0.50, 2.8), (12.6, 0.34, 2.2)),
                     "cola": ((4.0, 0.62, 3.0), (8.2, 1.05, 3.4), (12.2, 0.72, 2.8))}[kind]
            lean = 0.0 if kind == "cola" else 4.5
            xs = x - lean * up ** 1.6 - 0.9 * sway * up
            top = np.max([h * (1 - (np.abs(xs - c) / w) ** 1.6) + 0.07 * np.sin(2 * np.pi * f / FRAMES + 2 * c)
                          for c, h, w in peaks], axis=0)
            heat = (top - up) * 2.6 + (n - 0.5) * 0.55 * (0.3 + up)
        img = np.zeros((SPRITE, SPRITE, 4), np.uint8)
        for limit, colour in ((0.0, DEEP), (0.18, ORANGE), (0.62, LIGHT), (1.15, YELLOW)):
            img[heat > limit] = colour + (255,)
        out.append(img)
    return out


if __name__ == "__main__":
    A, B, C = lava(7), lava(21), lava(33)
    T1, T2, ARC, TAIL = flames(1, "lengua1"), flames(2, "lengua2"), flames(3, "arco"), flames(4, "cola")
    sheet = np.vstack([np.vstack([np.hstack([A[f], B[f]]),
                                  np.hstack([C[f], np.vstack([np.hstack([T1[f], T2[f]]),
                                                              np.hstack([ARC[f], TAIL[f]])])])])
                       for f in range(FRAMES)])
    Image.fromarray(sheet).save(sys.argv[1])
    with open(sys.argv[1] + ".mcmeta", "w", encoding="utf-8") as f:
        json.dump({"animation": {"frametime": 2}}, f, indent=2)
        f.write("\n")
