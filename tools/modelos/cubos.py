"""Modelos hechos de cubos: solo las caras que se ven, juntas en rectangulos grandes para gastar pocos elementos."""
import numpy as np

SIDES = (("east", 0, 1), ("west", 0, -1), ("up", 1, 1), ("down", 1, -1), ("south", 2, 1), ("north", 2, -1))


def rects(mask):
    """Los rectangulos que cubren el plano, probando a lo largo y a lo ancho y quedandose con los que sean menos."""
    along = list(_rects(mask))
    across = [(i, j, a, b) for j, i, b, a in _rects(mask.T)]
    return min(along, across, key=len)


def _rects(mask):
    mask = mask.copy()
    for i, j in np.argwhere(mask):
        if not mask[i, j]:
            continue
        b = j + 1
        while b < mask.shape[1] and mask[i, b]:
            b += 1
        a = i + 1
        while a < mask.shape[0] and mask[a, j:b].all():
            a += 1
        mask[i:a, j:b] = False
        yield i, j, a, b


def faces(solid, sides=("east", "west", "up", "down", "south", "north")):
    """(lado, esquina baja, esquina alta) de cada cara, contando en cubos."""
    padded = np.pad(solid, 1)
    for side, axis, step in SIDES:
        if side not in sides:
            continue
        open_ = solid & ~np.roll(padded, -step, axis)[1:-1, 1:-1, 1:-1]
        others = [n for n in range(3) if n != axis]
        for k in range(solid.shape[axis]):
            for i, j, a, b in rects(np.take(open_, k, axis)):
                lo, hi = [0, 0, 0], [0, 0, 0]
                lo[axis] = hi[axis] = int(k + (step > 0))
                for n, p, q in zip(others, (i, j), (a, b)):
                    lo[n], hi[n] = int(p), int(q)
                yield side, lo, hi
