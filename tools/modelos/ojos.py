"""Dibuja los ojos del mod (DJT-381 a DJT-385): py -3 tools/modelos/ojos.py [grupo ...]

Cada ojo es una formula propia sobre un cuadrado que va de -1 a 1, con el cero en el centro. No lee ni calca ningun
dibujo: la forma de cada uno sale de la ficha 3.61 de INVESTIGACION_VISUAL_NARUTO.md. Las comas y las aspas giran en el
sentido del reloj, y los dos ojos de la cara llevan la misma textura.
"""
import math
import os
import sys
from PIL import Image

LADO = 32
MUESTRAS = 9  # por lado de cada pixel: gana el color que mas ocupa, sin mezclar, para que no salgan tonos de mas
SALIDA = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                      "../../common/src/main/resources/assets/dojutsu/textures/eye")

NEGRO = (14, 8, 12)
ROJO, ROJO_OSCURO, ROJO_CLARO = (206, 22, 24), (128, 8, 16), (236, 58, 44)
TERCIO = 2 * math.pi / 3
ARRIBA = -math.pi / 2


def pinta(ojo):
    im = Image.new("RGB", (LADO, LADO))
    for y in range(LADO):
        for x in range(LADO):
            votos = {}
            for j in range(MUESTRAS):
                for i in range(MUESTRAS):
                    u = (x + (i + .5) / MUESTRAS) / LADO * 2 - 1
                    v = (y + (j + .5) / MUESTRAS) / LADO * 2 - 1
                    color = ojo(u, v, math.hypot(u, v), math.atan2(v, u))
                    votos[color] = votos.get(color, 0) + 1
            im.putpixel((x, y), max(votos, key=votos.get))
    return im


def giro(a, b):
    """Diferencia entre dos angulos, de -pi a pi; positiva en el sentido del reloj."""
    return (a - b + math.pi) % (2 * math.pi) - math.pi


def eje(a, cuantos, desde=ARRIBA):
    """Angulo hasta la mas cercana de varias direcciones repartidas por igual."""
    paso = 2 * math.pi / cuantos
    return giro(a, desde + round((a - desde) / paso) * paso)


def aspa(r, a, cuantas, ancho, curva, nace=.30, largo=.65):
    """Aspas que se doblan al alejarse y acaban en punta."""
    p = (r - nace) / largo
    return 0 <= p < 1 and abs(eje(a, cuantas, ARRIBA + p * p * curva)) * r < ancho * (1 - p) ** .75 + .01


def iris(r):
    return ROJO_OSCURO if r > .95 else ROJO


# ---- Sharingan ----

def sharingan(comas):
    def ojo(u, v, r, a):
        if r < .20:
            return NEGRO
        for t in range(comas):
            c = ARRIBA + t * 2 * math.pi / comas
            if math.hypot(u - .58 * math.cos(c), v - .58 * math.sin(c)) < .19:
                return NEGRO
            p = giro(a, c)  # la cola sigue el giro y se va afinando hacia fuera
            if 0 < p < 1 and abs(r - (.58 + .19 * .45 + p * .10)) < .19 * .62 * (1 - p) + .015:
                return NEGRO
        if r > .93 or abs(r - .58) < .030 or r < .29:
            return ROJO_OSCURO
        return ROJO_CLARO if r > .62 and -2.6 < a < -2.15 else ROJO
    return ojo


# ---- Mangekyo ----

def itachi(u, v, r, a):
    if r < .15:
        return ROJO
    if r < .33 or aspa(r, a, 3, .29, .95):
        return NEGRO
    return iris(r)


def flor(r, a):
    """Seis petalos en punta."""
    d = eje(a, 6)
    s = r * math.cos(d)
    return s < .96 and abs(r * math.sin(d)) < .31 * (1 - (s / .96) ** 2)


def sasuke(u, v, r, a):
    if r < .14 or not flor(r, a):
        return NEGRO
    raya = abs(r * math.sin(eje(a, 6, ARRIBA + math.pi / 6))) < .036  # separa los petalos hasta donde ya se abren solos
    return NEGRO if raya and r > .26 else ROJO


def sasuke_eterno(u, v, r, a):
    if r < .09:
        return ROJO
    return NEGRO if r < .21 or not flor(r, a) or aspa(r, a, 3, .17, .80, nace=.15, largo=.55) else ROJO


def obito(u, v, r, a):
    if r < .23:
        return ROJO
    for t in range(3):
        c = ARRIBA + t * TERCIO
        s = u * math.cos(c) + v * math.sin(c)
        w = -u * math.sin(c) + v * math.cos(c)
        if 0 < s < .92 and -.13 < w < .46 * (1 - s / .92):  # un canto recto y el otro en diagonal: una vela
            return NEGRO
    return NEGRO if abs(r - .66) < .055 else iris(r)


def madara(u, v, r, a):
    if r < .17:
        return NEGRO
    for t in range(3):
        c = ARRIBA + t * TERCIO
        if math.hypot(u - .57 * math.cos(c), v - .57 * math.sin(c)) < .15:
            return ROJO
    return NEGRO if .33 < r < .72 + .09 * math.cos(3 * (a - ARRIBA)) else iris(r)


def madara_eterno(u, v, r, a):
    d = eje(a, 3, -ARRIBA)
    if r > .5 and abs(math.sin(d)) * r < .115:
        return NEGRO
    return madara(u, v, r, a)


def shisui(u, v, r, a):
    if r < .11:
        return NEGRO
    if r < .25:
        return ROJO
    return NEGRO if r < .42 or aspa(r, a, 4, .37, .45, nace=.36, largo=.60) else iris(r)


def fugaku(u, v, r, a):
    if r < .10 or .19 < r < .31 or aspa(r, a, 3, .15, 1.25, nace=.25, largo=.68):
        return NEGRO
    for t in range(3):
        c = ARRIBA - .62 + t * TERCIO
        if math.hypot(u - .60 * math.cos(c), v - .60 * math.sin(c)) < .135:
            return NEGRO
    return iris(r)


def indra(u, v, r, a):
    vuelta = (a - ARRIBA) / (2 * math.pi) % 1
    if r < .10:
        return NEGRO
    return NEGRO if r < .76 and (r / .29 - vuelta) % 1 < .46 else iris(r)


def shin(u, v, r, a):
    d = eje(a, 3)
    pico = r * math.cos(d) < .90 and abs(r * math.sin(d)) < (.90 - r * math.cos(d)) * .50
    return NEGRO if r < .60 or pico else iris(r)


def con_muescas(ojo, desde, reparto=3):
    """La senal de los eternos inventados: el mismo ojo con tres cunas negras en el borde, donde no pisan el dibujo."""
    def eterno(u, v, r, a):
        d = min((giro(a, desde + n * 2 * math.pi / reparto) for n in range(3)), key=abs)
        if .62 < r < 1.0 and abs(d) < 1 and abs(math.sin(d)) * r < (r - .62) * .85:
            return NEGRO
        return ojo(u, v, r, a)
    return eterno


# ---- Rinnegan ----

def rinnegan(u, v, r, a):
    if r < .115:
        return NEGRO
    if any(abs(r - aro) < .040 for aro in (.36, .62, .88, 1.14)):
        return 44, 32, 66
    return (192, 178, 222) if r < .36 else (166, 148, 204) if r < .88 else (120, 102, 164)


def rinne_sharingan(u, v, r, a):
    if r < .115:
        return NEGRO
    for n, aro in enumerate((.36, .62, .88)):
        for t in range(3):
            c = ARRIBA + t * TERCIO + n * TERCIO / 2
            if math.hypot(u - aro * math.cos(c), v - aro * math.sin(c)) < .10:
                return NEGRO
            p = giro(a, c) * aro
            if 0 < p < .24 and abs(r - aro - .05) < .06:
                return NEGRO
        if abs(r - aro) < .035:
            return 74, 4, 14
    return ROJO if r < .88 else ROJO_OSCURO


# ---- Otras familias ----

def byakugan(u, v, r, a):
    if r < .20:
        return 226, 219, 240
    if abs(r - .74) < .045:
        return 190, 178, 216
    return (247, 245, 252) if r < .74 else (228, 222, 241)


def tenseigan(u, v, r, a):
    if r < .24:
        return (34, 88, 118) if r < .13 else (52, 117, 143)
    d = eje(a, 8)
    p = (r - .20) / .62
    if 0 < p < 1 and abs(d) * r < .19 * math.sin(math.pi * min(1, p * .80 + .20)) + .02:
        return (255, 255, 255) if p < .55 else (248, 239, 203)
    return (142, 181, 210) if r < .90 else (74, 124, 160)


def ketsuryugan(u, v, r, a):
    if abs(u) < .33 and abs(v) < .11:
        return 255, 208, 216
    if r < .56:
        return 31, 10, 14
    return (107, 24, 24) if r > .95 else (222, 110, 122) if r < .66 else (200, 86, 100)


ENTRE = -ARRIBA  # a medio camino entre tres aspas que empiezan arriba
GRUPOS = {
    "sharingan": {"sharingan_%d" % n: sharingan(n) for n in (1, 2, 3)},
    "mangekyo": {"mangekyo_" + f.__name__: f for f in (itachi, sasuke, obito, madara, shisui, fugaku, indra, shin)},
    "eternos": {
        "mangekyo_sasuke_eternal": sasuke_eterno,
        "mangekyo_madara_eternal": madara_eterno,
        "mangekyo_itachi_eternal": con_muescas(itachi, ENTRE + .75),
        "mangekyo_obito_eternal": con_muescas(obito, ENTRE + .10),
        "mangekyo_shisui_eternal": con_muescas(shisui, ARRIBA + 1.20, reparto=4),
        "mangekyo_fugaku_eternal": con_muescas(fugaku, ENTRE + .90),
        "mangekyo_indra_eternal": con_muescas(indra, ENTRE),
        "mangekyo_shin_eternal": con_muescas(shin, ENTRE),
    },
    "rinnegan": {"rinnegan": rinnegan, "rinne_sharingan": rinne_sharingan},
    "otras": {"byakugan": byakugan, "tenseigan": tenseigan, "ketsuryugan": ketsuryugan},
}

if __name__ == "__main__":
    salida = os.environ.get("OJOS_SALIDA", SALIDA)
    for grupo in sys.argv[1:] or GRUPOS:
        for nombre, ojo in GRUPOS[grupo].items():
            pinta(ojo).save(os.path.join(salida, nombre + ".png"))
            print(nombre)
