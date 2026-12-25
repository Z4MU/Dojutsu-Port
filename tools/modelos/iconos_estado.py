"""Dibuja los iconos de los estados del mod (DJT-389): py -3 tools/modelos/iconos_estado.py

Dibujo propio, 18x18 como los de Minecraft: la luna roja de Tsukuyomi sobre su cielo, y tres tomoe para el Genjutsu (DJT-394);
una bota sujeta por raices para quien no puede saltar (DJT-500).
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



def genjutsu():
    """Un iris rojo con sus tres tomoe, dentro del verde azulado que ve la victima."""
    im = Image.new("RGBA", (18, 18))
    for y in range(18):
        for x in range(18):
            d = (x - 8.5) ** 2 + (y - 8.5) ** 2
            if d <= 74:
                im.putpixel((x, y), (10, 62, 66, 255) if d > 46 else (24, 8, 8, 255) if d > 34 or d <= 2 else (170, 34, 34, 255))
    for x, y in ((8, 4), (9, 4), (8, 5), (9, 5), (10, 4), (5, 10), (5, 11), (6, 10), (6, 11), (5, 9), (11, 10), (12, 10), (11, 11), (12, 11), (11, 12)):
        im.putpixel((x, y), (24, 8, 8, 255))
    return im


def clavado():
    """Una bota pegada al suelo por dos raices (DJT-500)."""
    dibujo = ["..................", "..................", "......BBBBB.......", "......BMMMB.......", "......BMMMB.......", "......BMMMB.......",
              "......BMMMB.......", "......BMMMBB......", "......BMMMMMBB....", "......BMMMMMMMB...", "...R..BBBBBBBBB.R.", "...RR.SSSSSSSSSRR.",
              "TTTTRRTTTTTTTRRTTT", "OOOOORRRRRRRRROOOO", "OOOROOORROORROOROO", "OOOOOROOOROOOROOOO", "..................", ".................."]
    color = {"B": (52, 32, 18, 255), "M": (124, 84, 48, 255), "S": (30, 20, 12, 255), "R": (150, 176, 92, 255), "T": (92, 74, 52, 255), "O": (66, 52, 38, 255)}
    im = Image.new("RGBA", (18, 18))
    for y, fila in enumerate(dibujo):
        for x, c in enumerate(fila):
            if c != ".":
                im.putpixel((x, y), color[c])
    return im


def encerrado():
    """Una bola de losas con juntas oscuras, y una rendija de luz (DJT-508)."""
    im = Image.new("RGBA", (18, 18))
    losas = [(5, 5), (12, 4), (4, 11), (9, 9), (14, 10), (8, 15), (13, 15)]
    tono = [(150, 133, 101), (138, 122, 92), (120, 105, 78), (164, 147, 113), (132, 116, 88), (112, 98, 73), (126, 110, 83)]
    for y in range(18):
        for x in range(18):
            if (x - 8.5) ** 2 + (y - 8.5) ** 2 > 70:
                continue
            d = sorted(((x - a) ** 2 + (y - b) ** 2, i) for i, (a, b) in enumerate(losas))
            im.putpixel((x, y), (59, 50, 38, 255) if d[1][0] ** .5 - d[0][0] ** .5 < 0.9 else tono[d[0][1]] + (255,))
    for x, y in ((9, 6), (10, 6), (10, 5)):
        im.putpixel((x, y), (255, 240, 200, 255))
    return im


if __name__ == "__main__":
    encerrado().save(os.path.join(SALIDA, "entombed.png"))
    clavado().save(os.path.join(SALIDA, "grounded.png"))
    tsukuyomi().save(os.path.join(SALIDA, "tsukuyomi.png"))
    genjutsu().save(os.path.join(SALIDA, "genjutsu.png"))
