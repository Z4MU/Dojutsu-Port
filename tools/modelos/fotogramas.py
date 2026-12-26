"""Sacar los fotogramas de un modelo: uno por fichero, todos con la misma textura.

Cada elemento es {"g": grupo, "name", "from", "to", "faces": {cara: {"uv"}}, "rot": (eje, angulo, origen) o None}.
"""
import json
import os


def file_name(name, frame):
    return name + ("_%d" % frame if frame else "")


def write(name, frames, display, folder, first=0, texture=None):
    """Los escribe tal como los exportaria Blockbench, para verlos sin abrirlo. first: el numero del primero."""
    t = "dojutsu:item/jutsu_3d/" + (texture or name)
    for i, els in enumerate(frames):
        out = []
        for e in els:
            el = {"name": e["name"], "from": e["from"], "to": e["to"], "shade": False,
                  "faces": {k: dict(v, texture="#0") for k, v in e["faces"].items()}}
            if e["rot"]:
                el["rotation"] = {"axis": e["rot"][0], "angle": e["rot"][1], "origin": e["rot"][2]}
            out.append(el)
        with open(os.path.join(folder, file_name(name, first + i) + ".json"), "w", encoding="utf-8") as f:
            json.dump({"textures": {"0": t, "particle": t}, "elements": out, "display": display}, f)


def build(name, frames, display):
    """Los monta en Blockbench, cada uno en su proyecto, y los exporta. La textura ya tiene que estar en su sitio."""
    import montar
    for i, els in enumerate(frames):
        project = file_name(name, i)
        if not montar.bb.js("ModelProject.all.some(p => p.name == '%s')" % project):
            montar.bb.call("create_project", {"name": project, "format": "java_block"})
            montar.bb.js("(()=>{ new Texture({name:'%s.png'}).fromPath('%scommon/src/main/resources/assets/dojutsu/textures/"
                         "item/jutsu_3d/%s.png').add(false); return 1 })()" % (name, montar.R, name))
        groups = list(dict.fromkeys(e["g"] for e in els))
        print(project, montar.build(project, els, groups, display, texture=name), "cubos")
        montar.export(project)
