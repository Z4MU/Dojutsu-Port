# Prompt para abrir un chat de elemento

Copia el bloque de abajo en un chat nuevo de Claude Code. **Ábrelo con el directorio de trabajo
`D:\Projectos claude\Dojutsu reverse`** (el del datapack): así carga solo la memoria del proyecto. Cambia las tres
líneas marcadas con `<<<` según el elemento (tabla al final).

---

```
Vamos a hacer los modelos 3D de los jutsus de FUEGO del mod Dojutsu Port.   <<< elemento
Tus tickets son DJT-250 a DJT-259.                                          <<< rango
Tu rama: arte-fuego, creada desde djt-230-toggle-dojutsu.                   <<< rama

Contexto:
- Repo del mod: D:\Projectos programacion\Dojutsu Port (Architectury, Minecraft 1.21.1, NeoForge + Fabric).
- Datapack original (fuente de verdad): D:\Projectos claude\Dojutsu reverse\data\
- Antes de nada, lee entero docs/handoff_modelos_por_elemento.md del repo del mod. Ahi esta la receta, el
  reparto entre chats, las reglas para no pisar a otros chats y todo lo que ya fallo en partida.
- Lee tambien tools/modelos/README.md y la seccion de tu elemento en docs/REFERENCIA_ARTE_JUTSUS.md.
- La Bala de fuego (fire_bullet) esta terminada y validada: es la plantilla. Mira su modelo, su JSON y
  tools/modelos/fire_bullet.py.
- Blockbench esta conectado por MCP. Solo un chat lo usa a la vez: si notas que la escena cambia sola, para.
- Las laminas de referencia estan en "imagenes referencias jutsus/<Elemento>/" dentro del repo del mod.

Como quiero trabajar:
- Primero, sin programar nada: dime que jutsus de mi elemento hay, de que familia es cada uno
  (projectile/area/buff/...), cuales pueden llevar modelo ya y cuales necesitan infraestructura que no existe.
  Proponme un orden.
- Despues, un ticket cada vez, esperando mi autorizacion entre uno y otro.
- Commit por ticket. No subas nada sin que te lo pida.
- Al acabar cada ticket, un checklist CHECKLIST_PRUEBAS_DJT<n>.txt con los comandos reales para probarlo.
  Lo pruebo en NeoForge y Fabric y te mando un video; revisalo fotograma a fotograma.
- Para probar en el juego usa tools/pruebas/probar.py (§9 del traspaso): agrupa pruebas, coordinate con los
  otros chats para hacerlas de una vez y abre el juego siempre en el monitor secundario, nunca en el principal.
- Si necesitas cambiar un sistema compartido (renderer, raycast, VfxService, una familia de efecto),
  no lo hagas: dimelo, eso va en el chat principal.
```

---

## Datos por elemento

| Elemento | Tickets | Rama | Qué tener en cuenta |
|---|---|---|---|
| Fuego | DJT-250..259 | `arte-fuego` | 4 proyectiles listos para modelo (dragón de llama, golpe explosivo de dragón, gran bola de fuego, gran aniquilación). Hay lámina para 3 de esos 4 (falta la gran bola de fuego) y para Fire Transport. Fireproof es buff (`vfxModel`). Fire Transport es teleport: bloqueado (§5 del traspaso) |
| Viento | DJT-260..269 | `arte-viento` | 3 proyectiles. **El Rasenshuriken ya tiene modelo en el RP original: portarlo.** Rasengan y Big Ball son primed_strike; Wind Mode y Wind Cloak son auras: las dos cosas necesitan infraestructura |
| Tierra | DJT-270..279 | `arte-tierra` | 2 proyectiles (Rock Gun, Earth Dragon Blast). Earth Wall y Earth Golem son `structure`: decidir antes si se quedan en bloques vanilla |
| Agua | DJT-280..289 | `arte-agua` | 2 proyectiles. Los dos de agua se paran en el agua (`stopInWater`), como en el datapack: decidir si tiene sentido visual |
| Rayo | DJT-290..299 | `arte-rayo` | **Ningún proyectil.** Chidori, Raikiri y compañía necesitan que `primed_strike` muestre el modelo en el puño. Empezar por pedir esa infraestructura al chat principal |
