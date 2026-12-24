"""Abre modelos ya guardados en el Blockbench del usuario, cada uno en una pestana nueva. No cierra ni cambia las que haya.

    py -3 tools/modelos/abrir.py <modelo> [modelo...]
    py -3 tools/modelos/abrir.py --pestanas
"""
import json
import os
import sys

from blockbench import Blockbench

HERE = os.path.dirname(os.path.abspath(__file__))


def tabs(b):
    """Nombre, si tiene cambios sin guardar y cuantos cubos, de cada pestana."""
    return b.js("JSON.stringify(ModelProject.all.map(p => [p.name, !p.saved, p.elements.length]))")


def open_model(b, name):
    path = os.path.join(HERE, name + ".bbmodel")
    with open(path, encoding="utf-8") as f:
        model = json.dumps(json.load(f)).replace("/", "\\/")          # risky_eval rechaza dos barras seguidas
    where = json.dumps(path.replace("\\", "/")).replace("/", "\\/")
    b.js("(() => { const m = %s; setupProject(Formats[m.meta.model_format]); Codecs.project.parse(m, %s);"
         " Project.name = %s; Project.saved = true; return Project.elements.length; })()" % (model, where, json.dumps(name)))


if __name__ == "__main__":
    b = Blockbench()
    if sys.argv[1:] == ["--pestanas"]:
        print(tabs(b))
    else:
        for name in sys.argv[1:]:
            open_model(b, name)
        print(tabs(b))
