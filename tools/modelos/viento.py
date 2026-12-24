"""Piezas comunes de los modelos de viento que van por fotogramas (DJT-267..269): colores, discos y tiras desgarradas.

Regla de la familia: blanco, gris azulado en el borde de abajo o de fuera, para que se lea en la nieve, y verde solo en las puntas.
"""
import numpy as np
from PIL import Image

WHITE, PALE, EDGE = (255, 255, 255), (228, 240, 238), (112, 136, 156)
MINT, GREEN = (143, 235, 200), (0, 215, 137)


def put(img, mask, colour, alpha):
    img[mask] = colour + (0,)
    img[..., 3] = np.where(mask, np.minimum(alpha, 255), img[..., 3])


def shreds(seed, low, high, count=64):
    """Largo de cada jiron alrededor de la vuelta, de `low` a `high`; casa consigo mismo."""
    r = np.random.default_rng(seed).uniform(0, 1, count)
    r[::2] = 0.45 + 0.55 * r[::2]                                # uno largo y uno corto
    r[1::2] *= 0.55
    return low + (high - low) * r


def disc(size, inner, outer, seed, alpha, scale=2.0, turn=0.0, green=True, keep=1.0):
    """Un anillo plano visto desde arriba, de radios en pixeles de modelo, con el borde de fuera en jirones que se curvan.
    `keep`: por debajo de 1, el anillo se rompe y solo queda esa parte, en grupos de jirones sueltos."""
    y, x = np.mgrid[0:size, 0:size] + 0.5 - size / 2
    r = np.hypot(x, y) / scale
    a = (np.arctan2(y, x) / (2 * np.pi) + turn + 0.012 * r) % 1
    cut = shreds(seed, inner + 0.45 * (outer - inner), outer)
    lane = (a * len(cut)).astype(int) % len(cut)
    end = cut[lane]
    hole = inner + 0.10 * (outer - inner) * shreds(seed + 1, 0, 1, 40)[(a * 40).astype(int) % 40]
    on = (r >= hole) & (r < end)
    if keep < 1:
        group = lane // 4
        out = np.random.default_rng(seed + 2).uniform(0, 1, 16)[group]         # cada grupo, a su distancia
        inside = np.abs(lane % 4 + 0.5 - 2 + (a * len(cut) % 1 - 0.5)) < 2 * keep
        r = r - out * 0.35 * (outer - inner)
        on = inside & (r >= hole) & (r < end - 0.35 * (outer - inner))
        end = end - 0.35 * (outer - inner)
    img = np.zeros((size, size, 4), np.uint8)
    put(img, on, PALE, alpha * 0.62)
    put(img, on & (lane % 4 == 0), WHITE, alpha)
    put(img, on & (lane % 4 == 3) & (r > inner + 0.3 * (outer - inner)), EDGE, alpha * 0.85)
    put(img, on & (r < hole + 1.0), WHITE, alpha)
    if green:
        put(img, on & (r > end - 2.4) & (lane % 2 == 0), MINT, alpha * 0.95)
        put(img, on & (r > end - 1.2) & (lane % 2 == 0), GREEN, alpha * 0.95)
    return img


def strip(high, seed, alpha, segments=16, segment=8, low=0.25, green=True):
    """La pared del anillo desenrollada: jirones hacia arriba, de base blanca."""
    wide = segments * segment
    y, x = np.mgrid[0:high, 0:wide]
    tall = shreds(seed, low, 1.0, wide // 2)[(x + (high - y) // 3) // 2 % (wide // 2)] * high   # inclinados: rectos, parecen almenas
    up = high - y - 0.5
    on = up < tall
    img = np.zeros((high, wide, 4), np.uint8)
    put(img, on, PALE, alpha * 0.6)
    put(img, on & (x // 2 % 4 == 0), WHITE, alpha)
    put(img, on & (up < 1), EDGE, alpha * 0.85)
    if green:
        put(img, on & (up > tall - 1.2) & (x // 2 % 2 == 0), GREEN, alpha * 0.9)
    return img


def hoop(seed, alpha, broken=0.4, segments=16, segment=8):
    """Un aro muy fino, con cortes."""
    wide = segments * segment
    x = np.arange(wide)
    gone = np.random.default_rng(seed).uniform(0, 1, wide // 8)[x // 8] < broken
    img = np.zeros((2, wide, 4), np.uint8)
    img[0] = WHITE + (int(alpha),)
    img[1] = EDGE + (int(alpha * 0.8),)
    img[:, gone] = 0
    return img


def jet(high, wide, low, top, seed, alpha):
    """Rayas verticales cortas, entre las fracciones de altura `low` y `top`."""
    rnd = np.random.default_rng(seed)
    img = np.zeros((high, wide, 4), np.uint8)
    for c in range(1, wide - 1, 5):                               # pocas y desiguales: seguidas parecen un cepillo
        a, b = sorted(np.clip(rnd.uniform(-0.30, 0.10, 2) * (-1, 1) + (low, top), 0, 1))
        rows = slice(int(high * (1 - b)), int(high * (1 - a)))
        fade = np.linspace(0.45, 1, max(rows.stop - rows.start, 1))
        img[rows, c, :3], img[rows, c, 3] = WHITE, alpha * fade
        img[rows, c + 1, :3], img[rows, c + 1, 3] = PALE, alpha * 0.5 * fade
    return img


def write(img, path):
    Image.fromarray(img).save(path)


def ribbon(high, climb, thick, alpha, f, segments=14, segment=8, tip=0.0, vivid=False):
    """Una cinta que sube, desenrollada: en cada plano la cinta sube la fraccion `climb` de la altura, y el siguiente plano
    empieza donde este acaba. `thick`: su media altura en el centro, en filas. `tip`: fraccion final que va verde."""
    wide = segments * segment
    y, x = np.mgrid[0:high, 0:wide] + 0.5
    s = x / wide
    middle = high * (1 - climb) / 2
    d = y - (high - middle - (x % segment) / segment * high * climb)
    half = 0.5 + (thick - 0.5) * np.interp(s, (0, 0.3, 0.6, 1), (0, 1, 0.85, 0)) ** 0.9   # acaba en una punta larga
    on = np.abs(d) < half
    img = np.zeros((high, wide, 4), np.uint8)
    put(img, on, PALE, alpha * 0.55)
    put(img, on & (np.abs(d + half * 0.35) < 0.8), WHITE, alpha)
    run = (x + 9 * f + 11 * np.floor(d / 2)) % 28
    put(img, on & (run < 9) & (np.abs(d) < half * 0.8), WHITE, alpha * 0.9)
    slit = on & (np.abs(d - half * 0.25) < 0.5) & (run > 12) & (half > 2)
    img[slit] = 0
    put(img, on & (d > half - 1.0), EDGE, alpha * 0.9)
    if tip:
        t = np.clip((s - 1 + tip) / tip, 0, 1)[..., None]
        green = np.array(PALE) * (1 - t) + np.array(GREEN if vivid else MINT) * t
        end = on & (s > 1 - tip)
        img[end, :3] = green[end]
        img[end, 3] = alpha
    return img


def fade(a):
    """Brillo del barrido a lo largo de la vuelta: los ultimos 140 grados no se ven, y por eso no parece un aro."""
    return np.interp(a, (0, 0.05, 0.22, 0.45, 0.61, 1), (0.6, 1, 0.8, 0.35, 0, 0))


def crescent(size, radius, alpha, width=0.6, tail=0.1, scale=1.0):
    """El barrido de Vacuum Wave desde arriba: un solo anillo desigual. La cabeza, ancha y opaca, en el angulo 0; detras se
    apaga hasta desaparecer (`fade`)."""
    y, x = np.mgrid[0:size, 0:size] + 0.5 - size / 2
    r = np.hypot(x, y) / scale
    # 0 en la cabeza; crece hacia la cola, contra el giro. El 1/32 la casa con el canto, que empieza en el borde de un lado
    a = (-np.arctan2(y, x) / (2 * np.pi) - 1 / 32) % 1
    body = np.clip(a / 0.05, 0, 1) * (1 - a) ** 1.1               # la cabeza tambien acaba en punta
    wide = tail + (width - tail) * body
    depth = radius - r                                            # desde el filo hacia dentro
    glow = fade(a) * alpha
    on = (depth >= 0) & (depth < wide)
    img = np.zeros((size, size, 4), np.uint8)
    put(img, on, PALE, glow * 0.55)
    px = 1 / scale
    put(img, on & (depth < 1.3 * px), WHITE, glow)                # el filo, hacia fuera
    put(img, on & (depth > wide - 2.6 * px), EDGE, glow)    # el canto de dentro: es lo que ve quien lanza
    # rayas por dentro, que se quedan atras siguiendo el giro
    for lag, reach, off in ((0.10, 0.22, 1.25), (0.05, 0.16, 1.7), (0.20, 0.15, 2.2)):
        streak = (np.abs(depth - width * off * (1 - 0.25 * a)) < 0.6 * px) & (a > lag) & (a < lag + reach)
        put(img, streak, WHITE, glow * 0.7)
    put(img, on & (a < 0.045), MINT, glow)
    put(img, on & (a < 0.025), GREEN, glow)
    return img


def edge_strip(high, wide, alpha):
    """El mismo barrido visto de canto, para que no desaparezca a la altura de los ojos: un filo fino con un velo."""
    y, x = np.mgrid[0:high, 0:wide] + 0.5
    a = x / wide
    glow = fade(a) * alpha
    d = y - high / 2
    half = 0.6 + (high / 2 - 0.6) * np.clip(a / 0.06, 0, 1) * (1 - a) ** 1.6
    img = np.zeros((high, wide, 4), np.uint8)
    put(img, np.abs(d) < half, PALE, glow * 0.4)
    put(img, (np.abs(d) < half) & (d > half - 1), EDGE, glow * 0.8)
    put(img, np.abs(d) < 0.9, WHITE, glow)
    put(img, (np.abs(d) < half) & (a < 0.03), GREEN, glow)
    return img


def inner_strip(high, wide, alpha):
    """El canto de dentro, mas bajo que el filo: gris azulado por abajo y con rayas. Junto a `edge_strip` hace de cinta inclinada."""
    y, x = np.mgrid[0:high, 0:wide] + 0.5
    a = x / wide
    glow = fade(a) * alpha
    deep = high * np.clip(a / 0.10, 0, 1) * (1 - a) ** 1.1
    on = y < deep
    img = np.zeros((high, wide, 4), np.uint8)
    put(img, on, PALE, glow * 0.45)
    put(img, on & (y > deep - 2), EDGE, glow)
    for row, lag, reach in ((2, 0.03, 0.26), (5, 0.08, 0.30), (7, 0.16, 0.14)):
        put(img, on & (np.floor(y) == row) & (a > lag) & (a < lag + reach), WHITE, glow)
    return img


def lifts(high, wide, lines, alpha):
    """Rayas de aire que suben: `lines`, una tupla (columna, abajo, arriba) por raya, en fracciones de la altura."""
    img = np.zeros((high, wide, 4), np.uint8)
    for c, low, top in lines:
        rows = slice(round(high * (1 - top)), round(high * (1 - low)))
        glow = np.linspace(1, 0.25, rows.stop - rows.start)       # brillante arriba, y se queda atras
        img[rows, c, :3], img[rows, c, 3] = WHITE, alpha * glow
        img[rows, c + 1, :3], img[rows, c + 1, 3] = EDGE, alpha * 0.6 * glow
    return img
