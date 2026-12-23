"""Piezas comunes para pintar texturas de agua animadas (DJT-280). Las usan los <jutsu>_textura.py.

Mismas reglas que llamas.py: tonos planos sin degradado, bordes recortados y ciclo exacto en FRAMES fotogramas. Solo el
velo del borde es translucido.
"""
import numpy as np

from llamas import FRAMES, rising, smooth_noise, tones

FOAM, PALE, CYAN, DEEP = (240, 251, 255), (174, 228, 250), (92, 188, 238), (46, 140, 208)
VEIL_ALPHA = 165


def veil(img, colour=CYAN, alpha=VEIL_ALPHA):
    """Vuelve translucidos los pixeles de ese color."""
    img[(img[..., :3] == colour).all(-1) & (img[..., 3] > 0), 3] = alpha
    return img


def streaks(seed, rows, length, cut):
    """FRAMES tiras de rows x length con vetas que corren hacia la derecha (una vuelta por ciclo).
    cut(u, d): cuanto se resta segun lo recorrido (0 cola, 1 punta) y la distancia al eje (0..1)."""
    rnd = np.random.default_rng(seed)
    noise = smooth_noise(rnd, length, rows, 5, 0).T
    y, x = np.mgrid[0:rows, 0:length] + 0.5
    base = 1.25 - cut(x / length, np.abs(y / rows - 0.5) * 2)
    out = []
    for f in range(FRAMES):
        heat = base + (np.roll(noise, f * length // FRAMES, 1) - 0.5) * 1.1
        out.append(tones(heat, ((0.0, DEEP), (0.13, CYAN), (0.46, PALE), (0.84, FOAM))))
    return out


def splash(seed, high, wide, peaks):
    """FRAMES lascas de espuma recortadas, base abajo. peaks: (sitio, alto, ancho), en fracciones."""
    noise = smooth_noise(np.random.default_rng(seed), FRAMES, wide, 1, 0)
    y, x = np.mgrid[0:high, 0:wide] + 0.5
    up, x = 1 - y / high, x / wide
    out = []
    for f in range(FRAMES):
        t = 2 * np.pi * f / FRAMES
        top = np.max([h * (1 - (np.abs(x - c) / w) ** 1.3) + 0.07 * np.sin(t + 25 * c) for c, h, w in peaks], axis=0)
        heat = (top - up) * 2.6 + (rising(noise, f, high) - 0.5) * 0.5 * (0.3 + up)
        out.append(tones(heat, ((0.0, DEEP), (0.09, CYAN), (0.26, PALE), (0.50, FOAM))))
    return out


def rosette(seed, side, arms, hole=0.0):
    """FRAMES coronas de salpicadura vistas de frente, con gotas que salen hacia fuera."""
    rnd = np.random.default_rng(seed)
    phase, reach = rnd.uniform(0, 2 * np.pi, arms), rnd.uniform(0.62, 0.98, arms)
    y, x = (np.mgrid[0:side, 0:side] + 0.5) / side * 2 - 1
    r, a = np.hypot(x, y), np.arctan2(y, x)
    out = []
    for f in range(FRAMES):
        t = 2 * np.pi * f / FRAMES
        heat = np.full(r.shape, -1.0)
        for i in range(arms):
            off = np.abs((a - 2 * np.pi * i / arms - 0.25 * np.sin(phase[i]) + np.pi) % (2 * np.pi) - np.pi) * r
            heat = np.maximum(heat, np.minimum(0.17 - off, (reach[i] + 0.08 * np.sin(t + phase[i]) - r) * 0.6) * 5)
        heat[r < hole] = -1
        out.append(tones(heat, ((0.0, CYAN), (0.24, PALE), (0.5, FOAM))))
    return out


def crest(seed, high, wide, peaks, sway=0.03):
    """FRAMES hojas de picos afilados, base abajo: filo blanco, cuerpo celeste palido y vetas que suben.
    peaks: (sitio, alto, ancho[, inclinacion]), en fracciones; la inclinacion lleva la punta hacia la derecha."""
    rnd = np.random.default_rng(seed)
    noise = smooth_noise(rnd, 48, wide, 7, 0)
    y, x = np.mgrid[0:high, 0:wide] + 0.5
    up, x = 1 - y / high, x / wide
    out = []
    for f in range(FRAMES):
        t = 2 * np.pi * f / FRAMES
        inside = np.max([(h * (1 + sway * np.sin(t + 40 * c)) * (1 - np.abs(x - (lean[0] if lean else 0) * up / h - c) / w)
                          - up) * w / h for c, h, w, *lean in peaks], axis=0) * wide  # pixeles hasta el borde, medidos en horizontal
        flow = rising(noise, f, high) - 0.5
        img = tones(0.50 + 0.55 * up + flow * 1.25, ((-9, DEEP), (0.36, CYAN), (0.84, PALE), (1.32, FOAM)))
        img[inside < 1.1 + 0.8 * up + flow] = PALE + (255,)
        img[inside < 0.55 + 0.9 * up + 0.6 * flow] = FOAM + (255,)
        img[up * high < 1.2 + 4 * flow] = FOAM + (255,)
        img[inside <= 0] = 0
        out.append(img)
    return out


def drops(seed, high, wide, stems):
    """FRAMES coronas de gotas: tallos finos con la cabeza redonda, mas ancha que la base. Base abajo.
    stems: (sitio, alto, radio de la cabeza), en pixeles."""
    noise = smooth_noise(np.random.default_rng(seed), 48, wide, 4, 0)
    y, x = np.mgrid[0:high, 0:wide] + 0.5
    up = high - y
    out = []
    for f in range(FRAMES):
        t = 2 * np.pi * f / FRAMES
        inside = 3.0 + 1.5 * np.sin(x * 0.9 + t) - up  # el borde de agua del que salen
        for c, h, r in stems:
            top = h - r + 0.7 * np.sin(t + c)
            stem = np.where(up < top, r * (0.38 + 0.5 * np.clip(1 - up / 5, 0, 1)) - np.abs(x - c), -9)
            inside = np.max([inside, stem, r - np.hypot(x - c, (up - top) * 0.85)], axis=0)
        flow = rising(noise, f, high) - 0.5
        img = tones(0.72 + flow * 1.2, ((-9, DEEP), (0.32, CYAN), (0.78, PALE)))
        img[inside < 0.95 + 0.6 * flow] = PALE + (255,)
        img[inside < 0.35 + 0.035 * up + 0.8 * flow] = FOAM + (255,)
        img[inside <= 0] = 0
        out.append(img)
    return out


def puddle(seed, side, rings=2, alpha=VEIL_ALPHA):
    """FRAMES charcos vistos desde arriba: borde irregular, fondo translucido y aros blancos que se abren."""
    rnd = np.random.default_rng(seed)
    phase = rnd.uniform(0, 2 * np.pi, 4)
    y, x = (np.mgrid[0:side, 0:side] + 0.5) / side * 2 - 1
    r, a = np.hypot(x, y), np.arctan2(y, x)
    edge = 0.86 + 0.05 * np.sin(3 * a + phase[0]) + 0.04 * np.sin(5 * a + phase[1]) + 0.03 * np.sin(9 * a + phase[2])
    out = []
    for f in range(FRAMES):
        img = np.zeros((side, side, 4), np.uint8)
        q = r / edge
        img[q < 1] = CYAN + (alpha,)
        img[(q > 0.55) & (q < 1)] = DEEP + (alpha,)
        for k in range(rings):
            at = (k + f / FRAMES) / rings
            img[(np.abs(q - at) < 0.035 + 0.02 * np.sin(4 * a + k)) & (q < 1)] = PALE + (255,)
        img[(q > 0.92) & (q < 1)] = FOAM + (255,)
        out.append(img)
    return out
