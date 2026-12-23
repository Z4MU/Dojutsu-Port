"""Cliente minimo del MCP de Blockbench por HTTP, para los chats que no cargan sus herramientas.

    py -3 tools/modelos/blockbench.py --list
    py -3 tools/modelos/blockbench.py <herramienta> '<json de argumentos>' [imagen.png]

Blockbench abierto, con su plugin MCP en http://localhost:3000/bb-mcp. Solo un chat a la vez.
"""
import base64
import json
import sys
import urllib.request

URL = "http://localhost:3000/bb-mcp"


class Blockbench:
    def __init__(self):
        self.sid = None
        self._post("initialize", {"protocolVersion": "2025-03-26", "capabilities": {},
                                  "clientInfo": {"name": "dojutsu-port", "version": "1"}})
        self._post("notifications/initialized", None)

    def _post(self, method, params):
        payload = {"jsonrpc": "2.0", "method": method}
        if params is not None:
            payload.update(id=1, params=params)
        headers = {"Content-Type": "application/json", "Accept": "application/json, text/event-stream"}
        if self.sid:
            headers["mcp-session-id"] = self.sid
        with urllib.request.urlopen(urllib.request.Request(URL, json.dumps(payload).encode(), headers),
                                    timeout=60) as r:
            self.sid = r.headers.get("mcp-session-id") or self.sid
            body = r.read().decode("utf-8")
        for line in body.splitlines():
            line = line[5:].strip() if line.startswith("data:") else line
            if line.startswith("{"):
                return json.loads(line)
        return None

    def tools(self):
        return self._post("tools/list", {})["result"]["tools"]

    def call(self, tool, args=None, image=None):
        """Texto que devuelve la herramienta; si devuelve una imagen y se da `image`, la guarda ahi."""
        r = self._post("tools/call", {"name": tool, "arguments": args or {}})
        if "error" in r or r["result"].get("isError"):
            raise RuntimeError("%s: %s" % (tool, json.dumps(r, ensure_ascii=False)[:800]))
        text = []
        for c in r["result"].get("content", []):
            if c["type"] == "text":
                text.append(c["text"])
            elif c["type"] == "image" and image:
                with open(image, "wb") as f:
                    f.write(base64.b64decode(c["data"]))
        return "\n".join(text)

    def js(self, code):
        """Evalua JavaScript en Blockbench y devuelve su resultado."""
        text = self.call("risky_eval", {"code": code})
        try:
            return json.loads(text)
        except ValueError:
            return text


if __name__ == "__main__":
    bb = Blockbench()
    if sys.argv[1] == "--list":
        for t in bb.tools():
            print(t["name"], "-", (t.get("description") or "").split("\n")[0][:110])
    else:
        print(bb.call(sys.argv[1], json.loads(sys.argv[2]) if len(sys.argv) > 2 else {},
                      sys.argv[3] if len(sys.argv) > 3 else None))
