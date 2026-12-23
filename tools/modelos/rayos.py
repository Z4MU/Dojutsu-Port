"""Piezas comunes para pintar texturas de rayo animadas (DJT-290). Hermano de llamas.py: tonos planos y semilla fija.

Un rayo no se mueve: salta. Cada fotograma es un dibujo nuevo, y basta una textura animada; el modelo no cambia.
"""
import numpy as np

FRAMES = 16
WHITE, PALE, SKY, SHADE = (255, 255, 255), (216, 240, 240), (168, 216, 240), (120, 168, 216)


def bolt(rnd, start, angle, length, step=3.0, bend=0.75):
    """Puntos de una linea quebrada: tramos rectos que se desvian a un lado y a otro del angulo."""
    pts, side, done = [np.array(start, float)], rnd.choice((-1, 1)), 0.0
    while done < length:
        leg = min(length - done, step * rnd.uniform(0.7, 1.3))
        a = angle + side * bend * rnd.uniform(0.6, 1.2)
        pts.append(pts[-1] + leg * np.array((np.cos(a), np.sin(a))))
        side, done = -side, done + leg
    return pts


def draw(img, pts, colour, width=0.0):
    """Pinta la linea en img (alto, ancho, 4), sin suavizar. width: radio extra alrededor, en pixeles."""
    h, w = img.shape[:2]
    y, x = np.mgrid[0:h, 0:w] + 0.5
    for a, b in zip(pts, pts[1:]):
        for t in np.linspace(0, 1, int(np.hypot(*(b - a)) * 3) + 2):
            p = a + (b - a) * t
            img[(np.maximum(np.abs(x - p[0]), np.abs(y - p[1])) <= 0.5 + width)] = colour + (255,)


def star(rnd, size, count, reach, body, edge=SKY):
    """Una estrella de rayos centrada en un cuadro de size x size, recortada.

    reach: funcion angulo -> largo desde el centro. body: radio del halo de puas, que asoma tras el nucleo."""
    img = np.zeros((size, size, 4), np.uint8)
    c = size / 2
    y, x = np.mgrid[0:size, 0:size] + 0.5 - c
    turn, r = np.arctan2(y, x), np.hypot(x, y)
    wave = body * 0.16 * sum(rnd.uniform(0.5, 1.0) * np.sin(k * turn + rnd.uniform(0, 6.3)) for k in (7, 11, 16))
    img[r < body + wave] = edge + (255,)
    img[r < body * 0.86 + wave * 0.8] = WHITE + (255,)
    first = rnd.uniform(0, 2 * np.pi)
    lines = []
    for i in range(count):
        a = first + (i + rnd.uniform(-0.3, 0.3)) * 2 * np.pi / count
        long = reach(a) * rnd.uniform(0.72, 1.0)
        line = bolt(rnd, (c + np.cos(a) * body * 0.6, c + np.sin(a) * body * 0.6), a, long - body * 0.6, size / 11)
        lines.append((line, 0.5))
        if len(line) > 4 and rnd.random() < 0.6:                                  # una rama corta
            lines.append((bolt(rnd, line[2], a + rnd.choice((-1, 1)) * 0.9, size / 8, size / 14), 0.0))
    for line, thick in lines:                # grueso cerca de la mano, fino en la punta
        draw(img, line, edge, 0.5)
        draw(img, line[:len(line) // 3 + 1], edge, 0.5 + thick)
    for line, thick in lines:
        draw(img, line, WHITE)
        draw(img, line[:len(line) // 3 + 1], WHITE, thick)
    return img


def patch(rnd, high, wide):
    """Cara del nucleo: blanca, con unas pocas manchas palidas junto al borde."""
    y, x = np.mgrid[0:high, 0:wide] + 0.5
    near = np.minimum(np.minimum(x, wide - x), np.minimum(y, high - y)) + rnd.uniform(-1.2, 1.2, (high, wide))
    img = np.zeros((high, wide, 4), np.uint8)
    img[:] = WHITE + (255,)
    img[near < 0.1] = PALE + (255,)
    return img


def arch(rnd, start, angle, length, droop, step=8, bend=0.55):
    """Como bolt, pero el rumbo se va curvando `droop` radianes a lo largo del rayo: cae como la varilla de un paraguas."""
    pts, side, done = [np.array(start, float)], rnd.choice((-1, 1)), 0.0
    while done < length:
        leg = min(length - done, step * rnd.uniform(0.7, 1.3))
        a = angle + droop * done / length + side * bend * rnd.uniform(0.6, 1.2)
        pts.append(pts[-1] + leg * np.array((np.cos(a), np.sin(a))))
        side, done = -side, done + leg
    return pts


def fan(rnd, size, rays, body, edge, tip=None):
    """Abanico de rayos largos y ramificados: linea blanca de punta a punta con borde `edge`; la punta se afina y se apaga.

    rays: (angulo, desvio maximo, largo, caida) de cada rayo, desde el centro. tip: color para la punta del primero."""
    img = star(rnd, size, 0, None, body, edge)
    c, lines = size / 2, []
    for angle, sway, reach, droop in rays:
        a, long = angle + rnd.uniform(-sway, sway), reach * rnd.uniform(0.85, 1.0) - body * 0.6
        line = arch(rnd, (c + np.cos(a) * body * 0.6, c + np.sin(a) * body * 0.6), a, long, droop)
        s = rnd.choice((-1, 1))
        twigs = [bolt(rnd, line[k], a + droop * k / len(line) + s * (-1) ** (k // 2) * rnd.uniform(0.6, 0.95),
                      long * rnd.uniform(0.18, 0.3), 5, 0.6) for k in range(2, len(line) - 1, 2)]
        lines.append((line, twigs))
    for line, twigs in lines:
        for part in twigs + [line]:
            draw(img, part, edge, 0.5)
        draw(img, line[:len(line) // 2 + 1], edge, 1.0)
    for i, (line, twigs) in enumerate(lines):
        for part in twigs + [line]:
            draw(img, part[-2:], SKY)
            draw(img, part[:-1], WHITE)
        draw(img, line[:len(line) // 3 + 1], WHITE, 0.5)
        if tip and i == 0:
            draw(img, line[-3:], tip, 0.5)
            draw(img, line[-3:-1], WHITE)
    return img
