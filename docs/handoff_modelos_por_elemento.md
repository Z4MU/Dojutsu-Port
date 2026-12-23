# Traspaso — modelos 3D de jutsus, un chat por elemento

> Escrito el 2026-10-11, al cerrar DJT-242. Es el punto de partida de cada chat de elemento. Léelo entero antes de
> tocar nada: casi todo lo que hay aquí costó una prueba en partida averiguarlo.

## 1. Dónde estamos

- Rama de trabajo: `djt-230-toggle-dojutsu`, subida a `origin`. Último commit: DJT-242.
- **La Bala de fuego es el piloto terminado**: modelo 3D, orientación en vuelo, hitbox ajustada, estela, estallido,
  animación, sonidos y parada en el agua. Validada en partida en los dos loaders. **Es la plantilla.**
- Blockbench está conectado por MCP (plugin de jasonjgardner, `http://localhost:3000/bb-mcp`).

| Ticket | Qué hizo |
|---|---|
| DJT-239 | `EffectVfx`/`VfxService`: partícula por afinidad y `vfxModel` (un `ItemDisplay`) para area/buff/heal/primed_strike |
| DJT-240 | Primer modelo 3D, rango `CustomModelData` 3000+, `NinjaProjectileRenderer` orientado según el vuelo |
| DJT-241 | Hitbox por proyectil, pivote del modelo, estela de fuego en cliente, estallido, brillo máximo, giro y latido, crecer al salir, `casterEffects` |
| DJT-242 | Sonidos de la estela de fuego, `stopInWater` en los 19 proyectiles que el datapack paraba en el agua |

## 2. Reparto entre chats

| Chat | Tickets | Jutsus |
|---|---|---|
| **Hub** (el chat original) | DJT-243..249 | Infraestructura compartida (ver §5) |
| **Fuego** | DJT-250..259 | 7: 5 proyectiles, 1 buff, 1 teleport |
| **Viento** | DJT-260..269 | 10: 3 proyectiles, 4 buff, 2 primed_strike, 1 area, 1 teleport |
| **Tierra** | DJT-270..279 | 7: 2 proyectiles, 2 structure, 2 teleport, 1 area |
| **Agua** | DJT-280..289 | 7: 2 proyectiles, 2 area, 1 buff, 1 structure, 1 teleport |
| **Rayo** | DJT-290..299 | 8: **ningún proyectil** — 4 primed_strike, 3 area, 1 teleport |

Desde el 2026-12-23 hay un chat por elemento a la vez (§11). Orden recomendado para modelar: **Fuego → Viento → Tierra → Agua → Rayo**. Fuego tiene la tubería lista; Rayo depende casi
entero de infraestructura que aún no existe.

### Reglas para no pisarse

- **Solo un chat usa Blockbench a la vez.** Hay una instancia y un puerto; dos chats mandando órdenes a la misma
  escena se destrozan el trabajo.
- Cada chat trabaja en **su rama** creada desde la última del hub (`arte-fuego`, `arte-viento`…). Si dos van en
  paralelo, cada uno en **su worktree**. Se integran de uno en uno.
- Ficheros compartidos — cambios solo **añadiendo**:
  - `assets/dojutsu/models/item/jutsu.json`: overrides en **orden ascendente** (se resuelven con `>=`, gana la
    última). `JutsuModelDataTest` lo comprueba.
  - `entity/ProjectileTrail.java`: el ordinal **es el id de red**. Los estilos nuevos van **al final**; insertar
    uno en medio cambia el significado de los bytes ya sincronizados.
  - `entity/ProjectileTrailFx.java`: una rama `if (trail == …)` por estilo.
  - `docs/development_log.md`: entradas nuevas al final.
- Si un chat de elemento necesita cambiar un **sistema** (renderer, raycast, `VfxService`, una familia de
  efecto), se para y lo plantea: eso es del hub.

## 3. Cómo se hace un modelo (la receta de la Bala de fuego)

1. **Referencia**: lámina en `imagenes referencias jutsus/<Elemento>/` (ignorada por git). Cómo pedirla a un
   generador de imágenes: `docs/REFERENCIA_ARTE_JUTSUS.md` §2.
2. **Modelo** en Blockbench (o con un generador estilo `tools/modelos/fire_bullet.py`):
   - Coordenadas en **[-16, 32]**; rotación en **un eje**, ±22.5°/±45°.
   - `"shade": false` en todo lo que brille; **nada de cremas casi blancos** (se leen grises de día).
   - Proyectiles: **nariz hacia +Z**; los cubos de la masa principal se llaman **`bola_*`**.
   - **Pivote**: `display.ground.translation.z = -(centro_z_de_bola_* - 8) × escala`.
3. **Ficheros**: `models/item/jutsu_3d/<id>.json` + `textures/item/jutsu_3d/<id>.png` (la textura **tiene** que
   estar bajo `textures/item/`: el atlas solo escanea `block/` e `item/`).
4. **Override** en `models/item/jutsu.json` con `3000 + JutsuModelData.of(id)`.
5. **JSON del jutsu** (`data/dojutsu/jutsu/<elemento>/<id>.json`):
   - Proyectil: `displayModel3d: true`, `hitboxSize` (diámetro de `bola_*` × escala / 16), `trail`.
   - Resto: `vfxModel`, `vfxModelScale`, `vfxModelOffsetY`, `vfxLifetimeTicks` (DJT-239).
6. **Vista previa** sin abrir el juego: `py -3 tools/modelos/preview.py <modelo> <textura> <salida.png>`.
7. **Tests**: `./gradlew build`. `Jutsu3dFitTest` falla si la hitbox no mide lo que la bola, si la bola no cae en
   la entidad o si falta `trail`.
8. **Checklist** `CHECKLIST_PRUEBAS_DJT<n>.txt` con comandos reales (`/dojutsujutsu learn|select|cast <id>`,
   `/dojutsuchakra full`) y el usuario lo prueba **en los dos loaders**.

## 4. Lo que se aprendió a golpes (no repetir)

| Síntoma en partida | Causa | Dónde está resuelto |
|---|---|---|
| El núcleo miraba a quien lanzaba | `ThrownItemRenderer` gira el ítem hacia la cámara | `NinjaProjectileRenderer` (solo CMD ≥ 3000) |
| La nariz no seguía un arco | El `tick()` propio había perdido `updateRotation()` | `NinjaProjectile.tick()` |
| La hitbox "no encajaba" | Caja de 0.25 contra bola de 0.8, **y** la bola 1 bloque por delante (Minecraft centra el modelo en 8,8,8) | `hitboxSize` + pivote + `Jutsu3dFitTest` |
| Llamas gigantes en pantalla | **El lanzador ardía**: el datapack daba `fire_resistance 2 255` al lanzar y el port lo había perdido | `casterEffects` |
| Pantalla entera amarilla al lanzar | La cola del modelo atravesaba la cámara | El modelo crece entre los ticks 2 y 6 |
| Marrón contra el cielo | Luz del mundo | `LightTexture.FULL_BRIGHT` |
| Atravesaba el agua | 19 de 23 proyectiles se paraban en `#dojutsu:waters` | `stopInWater` |
| Media pantalla tapada al salir (dragón, DJT-250) | Modelo grande × estallido × latido, muy cerca de la cámara | `Jutsu3dFitTest`: tamaño aparente < 0.35 (DJT-244) |
| Fuego en los pies de quien lanza (DJT-251) | El suelo se prendía desde la base de la caja, que con hitbox grande cae en la fila de los pies | Se prende desde el centro (DJT-245) |
| Fuego junto a la cara pegado a hojas | El fuego sobrevive en el aire junto a bloques inflamables | Nada de fuego a menos de 2 bloques de quien lanza (DJT-246) |

**Antes de activar un efecto en el suelo o alrededor**, lee el `cast.mcfunction` del jutsu buscando protecciones
para el propio lanzador.

**El datapack es la fuente de verdad (regla 16)**, no las fichas ni los docs: los colores de partícula, los
radios y los sonidos salen del `.mcfunction`. El datapack está en `D:\Projectos claude\Dojutsu reverse\data\`.
Ojo: los comandos aparecen con y sin `minecraft:`; un grep de una sola forma ya dio un recuento falso.

## 5. Lo que falta de infraestructura (es del hub)

Verificado en el código el 2026-10-11:

- ~~Los teletransportes no podian mostrar modelo~~ **HECHO en DJT-303**, ver §10.
- ~~Auras y modelos en el puño~~ **HECHO en DJT-249**, ver §8.
- **`structure`**: coloca bloques vanilla; si se quiere identidad visual son bloques propios (decisión de diseño).
- **Estelas** solo existe `fire`. Cada elemento añadirá la suya **al final** del enum.
- Variantes de fuego azul y negro (`d.blue`/`d.black`) sin portar.

## 6. Cómo trabaja el usuario

- Habla en español; código, javadoc y docs del repo también en español.
- **Un ticket cada vez**, esperando su autorización entre uno y otro.
- **Commits por ticket**; **nunca subir sin que lo pida** (cada vez).
- Prueba con un checklist con comandos y suele mandar **vídeos .mp4** de la prueba: velos fotograma a fotograma
  (el plugin de vídeo), sobre todo el instante del lanzamiento. Encontraron fallos que él no había nombrado.
- Valida en **NeoForge y Fabric** antes de cerrar.
- Un build verde no prueba nada de cliente: los tests no arrancan Minecraft. Dilo cuando sea el caso.

## 7. Arte que ya existe (portar, no inventar)

El resource pack original trae el **modelo 3D del Rasenshuriken** (chat de Viento: portarlo, no modelarlo de
cero). Detalle en la memoria `dojutsu-art-references` y en `docs/REFERENCIA_ARTE_TECNICAS.md`.

## 8. Modelos pegados al jugador (DJT-249)

Los buffs van solos **alrededor del cuerpo** y los golpes cargados **en la mano**; duran lo que el efecto o la ventana
del golpe, los ven todos y relanzar los renueva sin apilar. Sin modelo se ven las partículas de su afinidad. Para darle
uno, en `effectParams`:

| Campo | Qué hace |
|---|---|
| `"vfxModel3d": true` | Usa el modelo 3D de la técnica (3000 + pergamino), con su override, como `displayModel3d` |
| `"vfxModelScale"` | Tamaño |
| `"vfxAttach"` | `hand`, `body` o `none`, si no vale lo que decide la familia |
| `"vfxCount": 0` | Sin partículas: solo el modelo |
| `"animation"` | Giro, latido y fotogramas, igual que un proyectil |

**Pivote:** el centro del modelo (8, 8, 8) más `display.ground.translation`. En el cuerpo cae en el centro del jugador
(a la altura de la cintura), +Y arriba, y gira en Y; el jugador mide 0.6 de ancho y 1.8 de alto. En la mano cae en la
palma, con +Z saliendo de ella, y gira en Z. En primera persona el de la mano se ve a la mitad de tamaño y el del cuerpo
no se dibuja (taparía la vista).

## 9. Pruebas en el juego: agrupadas y en el monitor 2

Norma del usuario (2026-12-23): abrir el juego las menos veces posible y siempre en el **monitor secundario**, dejando
libre el principal. Se hace con `py -3 tools/pruebas/probar.py <escenas.json>`: arranca los dos loaders a la vez, sin
sonido, ejecuta las escenas, saca fotos y se cierra (unos 2 minutos, casi todo en arrancar). Ejemplo completo, con
escenario de escalón y muro: `tools/pruebas/djt249_y_ola.json`.

- **Coordinadlo entre chats**: quien vaya a probar avisa antes y mete en la misma tanda lo de los demás.
- `/dojutsujutsu cast` **sí** exige naturaleza, afinidad y chakra. En las escenas: `libres` y `dojutsunatures grant`.
- No sustituye al usuario: no prueba movimiento suave, sonido, teclado ni dos jugadores.

## 10. Modelos en teletransportes y técnicas de área (DJT-303)

Con `"vfxModel3d": true` en `effectParams`, el modelo de la técnica aparece solo:
- **teletransportes** (`"effect": "teleport"`): en los dos extremos, al salir y al llegar. Quien llega no lo ve en primera
  persona; los demás, sí.
- **área y curación**: en quien la lanza o en el objetivo.

Ajustes: `vfxModelScale`, `vfxModelOffsetY` (altura del **centro** del modelo sobre los pies), `vfxLifetimeTicks` y
`animation` (`spin`, `pulseAmplitude`, `pulseRate`, `overshoot`, `frames`, `frameTicks`). Se forma en unos ticks y se encoge en los 4
últimos. Colores exactos, como en los proyectiles.

## 11. Varios chats a la vez (2026-12-23)

El usuario quiere un chat por elemento. Todos parten de la rama `base-modelos`, que lleva toda la infraestructura
(modelos pegados al jugador, teletransportes, embestida del Chidori y el Rasengan) y lo hecho en Fuego.

| Elemento | Rama | Carpeta (worktree propio) |
|---|---|---|
| Fuego | `arte-fuego` | `Dojutsu Port` |
| Viento | `arte-viento` | `Dojutsu Port-viento` |
| Tierra | `arte-tierra` | `Dojutsu Port-tierra` |
| Agua | `arte-agua` | `Dojutsu Port-agua` |
| Rayo | `arte-rayo` | `Dojutsu Port-rayo` |

- Trabaja solo en tu carpeta y tu rama. Las de los demas se leen, no se tocan.
- **Blockbench y el juego van por turnos.** Pide el turno al chat principal y avisa al soltarlo. Sin turno no se abre
  Blockbench ni se lanza `probar.py`: hay un solo Blockbench y un solo monitor secundario.
- Lo que no necesita turno (leer, proponer, tests, `preview.py`) se hace cuando se quiera.
- El rayo del cielo solo lo piden `lightning_bolt` y `kirin` (`skyBolts`). El golpe del Chidori y el Raikiri ya tiene
  destello y arcos (`impactArcs`, DJT-305).
- Que aspecto tiene cada tecnica en Naruto: `docs/INVESTIGACION_VISUAL_NARUTO.md`, en la carpeta `Dojutsu Port` mientras
  no se integre. Que hace en el juego lo decide el datapack.
