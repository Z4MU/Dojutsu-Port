"""Dibuja los iconos de los estados del mod (DJT-389): py -3 tools/modelos/iconos_estado.py

Dibujo propio, 18x18 como los de Minecraft: la luna roja de Tsukuyomi sobre su cielo.
"""
import os
from PIL import Image

SALIDA = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                      "../../common/src/main/resources/assets/dojutsu/textures/mob_effect")
CIELO, LUNA, SOMBRA, SUELO = (100, 42, 42, 255), (200, 106, 90, 255), (176, 90, 78, 255), (84, 84, 84, 255)


def tsukuyomi():
    im = Image.new("RGBA", (18, 18))
    for y in range(18):
        for x in range(18):
            if (x - 8.5) ** 2 + (y - 8.5) ** 2 > 74:
                continue
            luna = (x - 8.5) ** 2 + (y - 7) ** 2 <= 21
            im.putpixel((x, y), SUELO if y >= 13 else SOMBRA if (x, y) in {(7, 6), (7, 7), (8, 7), (10, 9), (11, 5)}
                        else LUNA if luna else CIELO)
    return im


if __name__ == "__main__":
    tsukuyomi().save(os.path.join(SALIDA, "tsukuyomi.png"))
