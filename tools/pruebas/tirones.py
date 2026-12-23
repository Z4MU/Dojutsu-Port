"""Mide los tirones de los proyectiles: lee las lineas POS del registro de probar.py y busca pasos anomalos."""
import collections, math, re, sys
vuelos = collections.defaultdict(dict)
for l in open(sys.argv[1], encoding="utf-8", errors="replace"):
    m = re.search(r"POS (\d+) (\d+) (\S+) (\S+) (\S+)", l)
    if m:
        vuelos[(("Fab" if "(Minecraft)" in l else "Neo"), int(m[1]))][int(m[2])] = tuple(map(float, m.groups()[2:]))
for k, v in sorted(vuelos.items()):
    t = sorted(v); pasos = [math.dist(v[a][::2], v[b][::2]) for a, b in zip(t, t[1:]) if b == a + 1]
    if len(pasos) > 5:
        normal = sorted(pasos)[len(pasos) // 2]
        malos = ["%d:%.2f" % (t[i], p) for i, p in enumerate(pasos) if abs(p - normal) > 0.25 * normal]
        print(k, "ticks", len(pasos), "paso normal %.2f" % normal, "anomalos", malos or "ninguno")
