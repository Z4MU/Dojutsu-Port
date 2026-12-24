"""Pruebas en el juego sin nadie al teclado: arranca los dos loaders, ejecuta escenas, saca fotos y se cierra.

    py -3 tools/pruebas/probar.py escenas.json [--loader fabric|neoforge] [--monitor secundario|principal]

El juego se abre en el monitor SECUNDARIO, sin sonido y sin quitar el foco. Las fotos las hace el propio Minecraft (no
se captura el escritorio) y acaban juntas en build/pruebas/. Agrupa muchas escenas en una sola pasada: casi todo el
tiempo se va en arrancar.

escenas.json:
  {"libres": ["lightning/chidori"],                         opcional: jutsus sin coste, enfriamiento ni afinidad
   "datapack": {"jutsu/lightning/chidori.json": {...}},     opcional: sustituye datos solo durante la prueba
   "escenas": [{"nombre": "chidori", "vista": "frente", "yaw": 0, "pitch": 0, "fotos": [10], "comandos": ["..."]}]}
Un jutsu exige tener su naturaleza: /dojutsunatures grant <naturaleza>. Copia la cabecera de djt249_y_ola.json, que
ademas construye un escenario con escalon y muro.
vista: primera | espalda | frente | camara:x,y,z,yaw,pitch (coordenadas del mundo). "fotos": ticks tras los comandos.
"@20 comando" se ejecuta 20 ticks despues. Una escena cuyo nombre empieza por "andando" o "corriendo" avanza.
Para moverse o chocar usa espalda, frente o primera: con "camara:" Minecraft no mueve al jugador ni manda su posicion.
"data get ..." escribe el numero en la salida (DATO). "ESTADO nota" escribe chakra, fatiga y la vida de todos.
"APAGAR" quita la llama negra a todos.
"SITIO nota" escribe donde esta cada jugador y cada criatura con la etiqueta v, en cualquier dimension, y el peor tick
reciente del servidor. "MARCA dimension x y z" pone la marca de Kamui a mano.
Con --dos, "ECHAR" desconecta al testigo; en una escena que empiece por "agachado" o "nadando" lo hace y a los 3 segundos vuelve a entrar.
En una escena con "tsuku" o "vict_" en el nombre, registro.txt lleva una linea TRAZA por tick: posicion, vida, chakra y ticks atrapado.
Con "salta" en el nombre se mantiene pulsado saltar. "PANTALLA full|reduced|off" cambia los efectos de pantalla del
anfitrion y "CHAT FULL|HIDDEN" ensena su chat.
"HAZ GOLPEA|USA|SUELTA|HUECO n|PON x y z|EMPIEZA x y z|ACABA x y z|OJO|INTERRUPTOR" manda esa accion al servidor sin pasar por
el cliente, y "HAZ CLIC left|right", "HAZ MANTEN" y "HAZ DEJA" (clic derecho sin soltar) pasan por el. "MANOS nota" escribe que ha conseguido. "LECHE" es beberse una.
"VENTANA ancho alto escala" cambia el tamano de la ventana y de la interfaz.
Con "@8 tick freeze" se puede fotografiar un proyectil desde varios angulos en las escenas siguientes.

Con --dos se abre ademas un segundo Minecraft ("Testigo") que entra en la partida del primero, y se guardan las fotos de
los dos. Al testigo se le mueve y se le hace lanzar desde los comandos: "tp Testigo ...", "execute as Testigo at @s run ...".
La conexion es solo por dentro del ordenador. Un loader cada vez: son dos juegos abiertos.

Lo que esto NO prueba: si un movimiento es suave, los sonidos y el teclado.
"""
import argparse, ctypes, glob, json, os, re, shutil, subprocess, sys, threading, time
from ctypes import wintypes as w

RAIZ = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
JAVA = os.path.join(RAIZ, "common/src/main/java/com/zamu/dojutsu")
MOD = os.path.join(JAVA, "DojutsuMod.java")
ARNES = os.path.join(JAVA, "client/ArnesDePruebas.java")
MUNDO = "dojutsu-qa"
GANCHO = "        HudOverlays.register();"
SALIDA = os.path.join(RAIZ, "build/pruebas")
LIMITE = 420


class Monitor(ctypes.Structure):
    _fields_ = [("cb", w.DWORD), ("area", w.RECT), ("util", w.RECT), ("flags", w.DWORD)]


def zona(cual):
    """Rectangulo util del monitor pedido; None si no hay secundario."""
    u, hallados = ctypes.windll.user32, []
    tipo = ctypes.WINFUNCTYPE(ctypes.c_int, w.HMONITOR, w.HDC, ctypes.POINTER(w.RECT), w.LPARAM)

    def ver(h, *_):
        m = Monitor(); m.cb = ctypes.sizeof(m); u.GetMonitorInfoW(w.HMONITOR(h), ctypes.byref(m))
        hallados.append((bool(m.flags & 1), (m.util.left, m.util.top, m.util.right, m.util.bottom)))
        return 1
    u.EnumDisplayMonitors(None, None, tipo(ver), 0)
    return next((r for principal, r in hallados if principal == (cual == "principal")), None)


def ventanas():
    """Ventanas visibles de Minecraft, por su identificador."""
    u, out = ctypes.windll.user32, set()
    tipo = ctypes.WINFUNCTYPE(ctypes.c_int, w.HWND, w.LPARAM)

    def ver(h, _):
        t = ctypes.create_unicode_buffer(256); c = ctypes.create_unicode_buffer(64)
        u.GetWindowTextW(w.HWND(h), t, 256); u.GetClassNameW(w.HWND(h), c, 64)
        if u.IsWindowVisible(w.HWND(h)) and c.value.startswith("GLFW") and t.value.startswith("Minecraft"):
            out.add(h)
        return 1
    u.EnumWindows(tipo(ver), 0)
    return out


def colocar(area, previas, fin):
    """Mueve cada ventana nueva al monitor en cuanto aparece, una debajo de otra, y devuelve el foco a quien lo tenia."""
    u, puestas = ctypes.windll.user32, {}
    foco = u.GetForegroundWindow()
    while not fin.is_set():
        for h in ventanas() - previas:
            hueco = puestas.setdefault(h, len(puestas))
            r = w.RECT(); u.GetWindowRect(w.HWND(h), ctypes.byref(r))
            x, y = area[0] + 60, area[1] + 40 + hueco * 560
            if (r.left, r.top) != (x, y):
                u.SetWindowPos(w.HWND(h), None, x, y, 0, 0, 0x0001 | 0x0004 | 0x0010)  # sin tamano, orden ni foco
            if u.GetForegroundWindow() == h and h not in ventanas.__dict__.setdefault("vistas", set()):
                ventanas.vistas.add(h); u.SetForegroundWindow(w.HWND(foco))
        time.sleep(0.1)


def main():
    a = argparse.ArgumentParser(); a.add_argument("escenas"); a.add_argument("--loader")
    a.add_argument("--monitor", default="secundario", choices=["secundario", "principal"])
    a.add_argument("--dos", action="store_true")
    a = a.parse_args()
    if a.dos and not a.loader:
        sys.exit("--dos necesita --loader: son dos juegos a la vez")
    plan = json.load(open(a.escenas, encoding="utf-8"))
    loaders = [a.loader] if a.loader else ["neoforge", "fabric"]
    origen = open(MOD, encoding="utf-8", newline="").read()
    if "ArnesDePruebas" in origen or os.path.exists(ARNES):
        sys.exit("El arnes ya esta puesto: hay otra prueba en marcha o una que murio. Revisa git status.")
    if origen.count(GANCHO) != 1:
        sys.exit("No encuentro donde enganchar el arnes en DojutsuMod.java")
    lineas = ["|".join([e["nombre"], e.get("vista", "primera"), str(e.get("yaw", 0)), str(e.get("pitch", 0)),
                        ",".join(map(str, e.get("fotos", [10]))), ";;".join(e.get("comandos", []))])
              for e in plan["escenas"]]
    area = zona(a.monitor)
    ctypes.windll.user32.SetProcessDPIAware()
    fin, copias, packs = threading.Event(), {}, []
    try:
        shutil.copyfile(os.path.join(os.path.dirname(__file__), "Arnes.java.txt"), ARNES)
        with open(MOD, "w", encoding="utf-8", newline="") as f:
            f.write(origen.replace(GANCHO, GANCHO + " com.zamu.dojutsu.client.ArnesDePruebas.register();"))
        for l in loaders:
            run = os.path.join(RAIZ, l, "run")
            mundo = os.path.join(run, "saves", MUNDO)
            if not os.path.isdir(mundo):
                sys.exit("Falta el mundo de pruebas " + mundo)
            with open(os.path.join(run, "pruebas.txt"), "w", encoding="utf-8") as f:
                f.write("\n".join(lineas))
            for v in glob.glob(os.path.join(run, "screenshots", "prueba_*.png")):
                os.remove(v)
            opciones = os.path.join(run, "options.txt")
            texto = open(opciones, encoding="utf-8").read() if os.path.exists(opciones) else ""
            copias[opciones] = texto
            for k, v in {"soundCategory_master": "0.0", "fullscreen": "false", "fov": "0.0",
                         "pauseOnLostFocus": "false", "guiScale": "2", "tutorialStep": "none", "chatVisibility": "2"}.items():
                texto = re.sub(r"(?m)^%s:.*\n?" % k, "", texto) + "%s:%s\n" % (k, v)
            open(opciones, "w", encoding="utf-8").write(texto)
            for ruta in plan.get("libres", []):  # el jutsu de verdad, pero sin coste, enfriamiento ni nivel de afinidad
                d = json.load(open(os.path.join(RAIZ, "common/src/main/resources/data/dojutsu/jutsu", ruta + ".json"),
                                   encoding="utf-8"))
                d.update(chakraCost=0, cooldownTicks=0)
                if isinstance(d.get("affinity"), dict):
                    d["affinity"]["amount"] = 0
                plan.setdefault("datapack", {}).setdefault("jutsu/%s.json" % ruta, d)
            if plan.get("datapack"):
                pack = os.path.join(mundo, "datapacks", "pruebas"); packs.append(pack)
                for ruta, datos in plan["datapack"].items():
                    destino = os.path.join(pack, "data/dojutsu", ruta); os.makedirs(os.path.dirname(destino), exist_ok=True)
                    json.dump(datos, open(destino, "w", encoding="utf-8"))
                json.dump({"pack": {"pack_format": 48, "description": "pruebas"}}, open(os.path.join(pack, "pack.mcmeta"), "w"))
        if area:
            threading.Thread(target=colocar, args=(area, ventanas(), fin), daemon=True).start()
        cmd = [os.path.join(RAIZ, "gradlew.bat"), "--parallel", "--console=plain"]
        for l in loaders:
            cmd += [":%s:runClient" % l, "--args=--quickPlaySingleplayer " + MUNDO]
        entorno = dict(os.environ)
        if a.dos:
            entorno["JAVA_TOOL_OPTIONS"] = preparar_testigo(loaders[0])
        os.makedirs(SALIDA, exist_ok=True)
        registro = os.path.join(SALIDA, "registro.txt")
        with open(registro, "w", encoding="utf-8") as log:
            p = subprocess.Popen(cmd, cwd=RAIZ, stdout=log, stderr=subprocess.STDOUT, env=entorno)
            try:
                p.wait(LIMITE)
            except subprocess.TimeoutExpired:
                subprocess.run(["taskkill", "/T", "/F", "/PID", str(p.pid)], capture_output=True)
                print("Se paso de %d s y se ha cortado" % LIMITE)
        print("codigo", p.returncode)
        for linea in open(registro, encoding="utf-8", errors="replace"):
            if re.search(r"DATO |COMANDO FALLIDO|error: |What went wrong|Mixin apply|---- Minecraft Crash|\bFATAL\b|Unknown or incomplete", linea):
                print(linea.rstrip()[:220])
        for v in glob.glob(os.path.join(SALIDA, "*.png")):
            os.remove(v)
        for l in loaders:
            fotos = sorted(glob.glob(os.path.join(RAIZ, l, "run/screenshots/prueba_*.png")))
            for f in fotos:
                shutil.move(f, os.path.join(SALIDA, l + "_" + os.path.basename(f)))
            print(l, len(fotos), "fotos")
            if a.dos:
                otras = sorted(glob.glob(os.path.join(testigo(l), "screenshots/prueba_*.png")))
                for f in otras:
                    shutil.move(f, os.path.join(SALIDA, l + "-testigo_" + os.path.basename(f)))
                print("testigo", len(otras), "fotos")
                shutil.copyfile(os.path.join(testigo(l), "registro.txt"), os.path.join(SALIDA, "registro_testigo.txt"))
        hoja(loaders + [l + "-testigo" for l in loaders if a.dos])
    finally:
        fin.set()
        with open(MOD, "w", encoding="utf-8", newline="") as f:
            f.write(origen)
        if os.path.exists(ARNES):
            os.remove(ARNES)
        for ruta, texto in copias.items():
            open(ruta, "w", encoding="utf-8").write(texto)
        for pack in packs:
            shutil.rmtree(pack, ignore_errors=True)


def testigo(loader):
    """Carpeta de juego del segundo jugador."""
    return os.path.join(RAIZ, "build", "testigo_" + loader)


def preparar_testigo(loader):
    """Deja lista la carpeta del segundo jugador y devuelve las propiedades que lee el arnes."""
    run, carpeta = os.path.join(RAIZ, loader, "run"), testigo(loader)
    os.makedirs(os.path.join(carpeta, "config"), exist_ok=True)
    for v in glob.glob(os.path.join(carpeta, "screenshots", "prueba_*.png")):
        os.remove(v)
    for v in ("testigo_listo.txt", "estado.txt"):
        if os.path.exists(os.path.join(run, v)):
            os.remove(os.path.join(run, v))
    shutil.copyfile(os.path.join(run, "options.txt"), os.path.join(carpeta, "options.txt"))
    return '-Ddojutsu.dos=true "-Ddojutsu.dos.carpeta=%s"' % carpeta


def hoja(loaders):
    """Una hoja de contacto por loader, para verlo todo de un vistazo."""
    try:
        from PIL import Image, ImageDraw
    except ImportError:
        return
    for l in loaders:
        fotos = sorted(glob.glob(os.path.join(SALIDA, l + "_prueba_*.png")))
        if not fotos:
            continue
        col = 4; an, al = 420, 236
        s = Image.new("RGB", (col * (an + 4), -(-len(fotos) // col) * (al + 18))); d = ImageDraw.Draw(s)
        for i, f in enumerate(fotos):
            x, y = i % col * (an + 4), i // col * (al + 18)
            s.paste(Image.open(f).convert("RGB").resize((an, al), Image.LANCZOS), (x, y + 16))
            d.text((x + 2, y + 2), os.path.basename(f)[len(l) + 8:-4], fill=(255, 255, 0))
        s.save(os.path.join(SALIDA, "hoja_%s.png" % l)); print(os.path.join(SALIDA, "hoja_%s.png" % l))


if __name__ == "__main__":
    main()
