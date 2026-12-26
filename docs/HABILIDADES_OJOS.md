# Habilidades oculares: Sharingan, Mangekyō, Rinnegan y Rinne-Sharingan

> **Tandas 0, 1 y 2 hechas (DJT-350 a DJT-365), y tres decisiones más (DJT-366 a DJT-368).** Las fichas y §2 describen el mod **antes** de ellas; lo ya arreglado está en «Ticket».
> Inventario del 2026-12-23, rama `arte-ojos`. Tickets reservados: DJT-350 a DJT-399 y DJT-500 a DJT-549.
> **Aprobado el 2026-12-23:** las tandas 0 y 1, y el resto de decisiones de §9.
> El datapack es la fuente de verdad del comportamiento. Las propuestas del investigador se apoyan en cómo es en Naruto.
> **Norma del usuario: no se reutiliza arte de ProfTechnic** (autor del datapack y de su resource pack), porque quiere acabar
> quitando todo lo suyo. Ni modelos ni texturas; tampoco como base para retocar ni para calcar siluetas.
> Todo el arte se hace desde cero, con el manga y el anime como referencia. Donde una ficha dice «el datapack dibuja…», es
> solo para comparar. **Sus sonidos y la forma de jugar del datapack se quedan**; los sonidos se sustituirán en otra etapa.
> Todo sale de **leer** el código y los `.mcfunction`: nada de esto se ha probado en partida.

## 1. Cómo leer las fichas

- **20 ticks = 1 segundo. 6 de daño = 3 corazones** (`instant_damage` 0 = 6, 1 = 12, 2 = 24, 5 = 192).
- **Fatiga**: lo que se cansa el ojo. Con el Mangekyō Eterno no se paga por lanzar.
- **Se ve** y **Se juega** van separados: se puede aprobar lo uno sin lo otro.
- **Piezas**: `Existe` = se puede hacer con lo que ya hay; `C1`..`C6` = necesita código compartido (§3), que es del hub.
- Las rutas del datapack son relativas a `data/dojutsu/functions/dojutsu/`. Las clases del mod están en
  `common/src/main/java/com/zamu/dojutsu/dojutsu/ability/`.

## 2. Lo más importante

### Cómo se ve

1. **Siete habilidades vuelan con forma de bola de nieve.** `NinjaProjectile` usa ese dibujo si nadie le da otro, y estas
   no se lo dan: Tengai Shinsei, Hinokagutsuchi, Chakra Blades, Beams of Light, Phase Shift, Control de llama y Asura Path.
2. **Ninguna tiene modelo 3D.** Todo son partículas de Minecraft.
3. **No hay arte aprovechable.** El resource pack original trae modelos, pero son de ProfTechnic: cada modelo se hace desde cero.
4. **El mod aún usa sonidos suyos.** Los 15 de `sounds/dojutsu` son copias exactas (comparados byte a byte); 9 son de este
   chat. Se quedan por ahora: ver §3. Los ojos de `textures/eye` ya son dibujos propios (DJT-381 a DJT-385).

### Cómo se juega

5. **Ninguna técnica del Rinnegan tiene espera** en el mod. En el datapack todas la tienen, y además comparten una pausa.
6. **El Mangekyō comparte una sola espera** entre sus técnicas en el datapack. En el mod cada una lleva la suya (solo las
   dos de Kamui comparten).
7. **Varias son otra técnica distinta**: Amaterasu, Beams of Light, Bansho Ten'in, Chibaku Tensei, Preta y Asura.
8. **Amaterasu, Tsukuyomi, Bansho Ten'in, Chibaku Tensei y Control de llama cobran aunque fallen.** En el datapack solo
   cobran si aciertan.
9. **Susanoo de nivel 5 y 6 hace invulnerable**: Resistencia V quita el 100 % del daño normal. El datapack lo limita al nivel 3 (60 %).
10. **Amenominaka al End usa tus coordenadas.** El datapack te lleva siempre a (0, 68, 0). En el mod, lejos del centro,
   caerías al vacío. Parece un **fallo**, no una decisión.
11. **Control de llama borra cosas que no debe.** Quita toda ancla propia a 3 bloques, sea o no Amaterasu: también el avatar
    de tu Susanoo y tu Kotoamatsukami. Es un **fallo**. Lo encontró el investigador; confirmado en el código.
12. **Faltan por portar 11 técnicas** (§8), dos de ellas descartadas, y la página de Mangekyō del Rinne-Sharingan.

## 3. Piezas compartidas

**Ya existe:** proyectil con modelo 3D, tamaño, giro, estela y fotogramas (`NinjaProjectile`); modelo suelto en el mundo que
crece, cae del cielo o mira a la cámara (`JutsuVisual`); onda que crece y golpea al llegar (`WaveGrowth`, DJT-342);
modelo pegado al cuerpo o a la mano de **un jugador** (`AttachedVisualService`); ancla que sigue a alguien (`AbilityAnchor`).

| Pieza | Qué falta | Por qué |
|---|---|---|
| **C1** | Números de modelo 3D para habilidades oculares | `JutsuModelData` y `VfxService` solo conocen jutsus; las oculares no tienen JSON propio |
| **C2** | Estelas nuevas (llama negra, luz, gravedad…) | Solo hay fuego, dragón, tierra, agua y viento. Se añaden al final del enum |
| **C3** | Efecto pegado a **cualquier criatura** | Hoy solo se pega a jugadores. Hace falta para la llama negra sobre la víctima y los genjutsus |
| **C4** | Efecto en **toda la pantalla** de un jugador | Existe: `TsukuyomiView` (DJT-390) y `VictimView` para los demás (DJT-394), con la opción `ScreenEffects` (DJT-388). Si coinciden dos se ve uno: viaje, Tsukuyomi, Genjutsu y luz, por ese orden. Para verlos jugando solo: `/dojutsudojutsu victim <técnica>` (DJT-399) |
| **C5** | Espera común por ojo y cobro al acertar | `EyeAbilityService` cobra siempre antes de lanzar y guarda la espera por técnica |
| **C6** | Estructura de bloques temporal que se retira sola | Para Chibaku Tensei e Inukai. Comprobar antes con el hub qué hay hecho en los jutsus de tierra |

### Piezas que propone el investigador (sin aprobar)

| Pieza | Qué es | Para qué | Dificultad según él | Equivale a |
|---|---|---|---|---|
| **P1** | Llama negra animada, con borde gris verdoso para verse de noche | M1, M2, M7 | Media | C1 + C2 |
| **P2** | Remolino: espiral que gira y encoge | M4, M5, M11 | Media | C1 |
| **P3** | Capa sobre la pantalla de quien lo sufre, suave y **reducible** en opciones | S1, M3, M8, M9, RS1 | Alta la primera vez, baja después | C4; puede ir sobre `HudOverlays` |
| **P4** | Modelo pegado a cualquier víctima | M1 y genjutsus | Media | C3 |
| **P5** | Onda y burbuja translúcidas | R1, R2, R5 | Media | C1; la onda ya crece con `WaveGrowth` |
| **P6** | Destello del ojo al usar la técnica; lágrima de sangre con el Mangekyō | Todas | Baja o media | Nueva: ampliar `EyeOverlayLayer` y avisar a los clientes. No debe depender de la forma de los ojos actuales: se van a redibujar |

### Arte de ProfTechnic que el mod usa hoy, por sustituir

| Qué | Ficheros | Quién lo usa |
|---|---|---|
| Sonido del Mangekyō | `sounds/dojutsu/sharingan/mangekyo/activate` | M2, M3, M6-M11 y despertar (también del Sharingan) |
| Sonido del Susanoo | `sounds/dojutsu/sharingan/mangekyo/susanoo/activate_1` | M12 |
| Sonido de genjutsu | `sounds/dojutsu/sharingan/genjutsu` | S1 |
| Sonido de ceguera | `sounds/dojutsu/sharingan/blind` | ninguna ficha |
| Sonidos del Rinnegan | `sounds/dojutsu/rinnegan/activate`, `bansho_tenin`, `amenotejikara` | R1, R4, R5, R6; R2; R3 |
| Sonidos del Rinne-Sharingan | `sounds/dojutsu/rinne_sharingan/activate`, `amenominaka` | despertar; RS1 |

Los ojos ya son propios: 24 dibujos de `tools/modelos/ojos.py`. El Naka se queda sin dibujo. **Los sonidos se quedan por ahora** (decisión del usuario): se
sustituirán en otra etapa, y mientras tanto se pueden seguir usando los que ya están en el mod. **Fuera de este chat** hay más copias exactas: los sonidos de
las otras familias, 11 sonidos de jutsus y los iconos de `textures/item` y `textures/gui/clan`.

## 4. Qué ojo tiene cada habilidad

| Ojo | Hoy en el mod | En el datapack |
|---|---|---|
| Sharingan | Genjutsu, Copiar | Igual, pero el genjutsu pide **3 tomoe** |
| Itachi | Amaterasu, Tsukuyomi, Susanoo | Igual |
| Obito | Kamui, Kamui a otros, Susanoo | Igual, con «marcar» y «volver» por separado |
| Sasuke | Amaterasu, Control de llama, Susanoo | Igual |
| Madara | Tengai Shinsei, Susanoo | Igual |
| Indra | Hinokagutsuchi, Susanoo | Igual |
| Shisui | Kotoamatsukami, Beams of Light, Susanoo | Igual |
| Fugaku | Tsukuyomi, Susanoo | Igual (Susanoo de Itachi) |
| Shin | Chakra Blades, Phase Shift, Susanoo | Igual (Susanoo rojo, el del autor) |
| ProfTechnic | No existe | Bakuhatsu, Yatagarasu, Susanoo. Es el ojo personal del autor: descartado |
| Naka | Vacío (`implemented: false`) | También es un hueco sin técnicas propias |
| Rinnegan | Shinra Tensei, Bansho Ten'in, Amenotejikara, Chibaku Tensei, los otros cinco caminos y receptor negro | Los **seis** caminos, estatua, receptor negro, Chibaku y Bansho; Amenotejikara solo con 6 tomoe |
| Rinnegan variantes 2, 3 y 4 | No existen | Una técnica extra: origami, Gyokko o Inukai |
| Rinne-Sharingan | Shinra, Amenominaka (4), Bansho, Amenotejikara, Chibaku, los otros cinco caminos, Copiar, Genjutsu, Susanoo | Shinra (versión grande), Amenominaka, los seis caminos, Copiar, Susanoo y **las técnicas de tu Mangekyō** |

En el mod, todos los Mangekyō conservan la visión de chakra. En el datapack también pueden copiar jutsus; en el mod ya no.
El Rinne-Sharingan del mod añade cuatro que su menú original no tenía: Bansho, Amenotejikara, Chibaku y Genjutsu.

## 5. Sharingan

### S1 · Genjutsu (`genjutsu_stun`)

- **Ficheros:** `GenjutsuStunAbility` · `sharingan/stun/`
- **Qué hace hoy:** paraliza 5 segundos a quien miras. La víctima conserva las manos: puede pegar, usar objetos y lanzar técnicas.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 0 / 0 | 0 / 0 |
| Espera | 200 ticks | 200 (10 si falla) |
| Tomoe | exige tres (DJT-394) | exige tres |
| Alcance | a quien se mira, 10 bloques, sin pared en medio (DJT-394) | sale recto, 1 bloque por tick, y afecta a quien esté a 3 bloques; exige alguien a 10 |
| Duración | 100 ticks | 100 |
| Daño | 0 | 0 |

- **Se ve hoy:** tinta al empezar, que no ve la víctima, y tres tomoe rojos girando sobre su cabeza mientras dura (DJT-395). La víctima, si es jugador, ve los bordes azul verdoso y, el primer segundo, un Sharingan transparente en el centro (DJT-394); se reduce o se apaga en el menú.
- **Se oye hoy:** Sonido de genjutsu (de ProfTechnic), fuerte y cercano, como el datapack.
- **Desvío en cómo se ve:** el datapack repite tinta y polvo negro cada tick durante los 5 segundos.
- **Desvío en cómo se juega:** afecta a uno solo y no a todos los que estén a 3 bloques; exige mirar (decisión del usuario).
- **Piezas:** Existe para partículas; C3 para algo pegado a la víctima; C4 si ella debe ver algo en pantalla.
- **Propuesta del investigador — cómo se ve:** (ficha 3.40)
  - Lanza: destello rojo en los ojos (P6), sin proyectil.
  - Desde fuera: tres tomoe rojos pequeños giran sobre la cabeza de la víctima (P4). Es inventado, para que se entienda.
  - La víctima, si es jugador: ondas rojas suaves en los bordes y el ojo un instante, sin taparle la vista (P3).
  - Al acabar: los tomoe se apagan de uno en uno en el último segundo, como aviso.
  - Dificultad media; baja con P3 y P4 hechas.
  - **Cotejo:** necesita C1, C3 y C4 (código compartido). El destello P6 es ampliar `EyeOverlayLayer`, también compartido.
- **Propuesta del investigador — cómo se juega:** exigir que el lanzador **mire** a la víctima. No recomienda exigir que ella también mire.
  - **Cotejo:** cierto, hoy puede coger a alguien detrás (unos 5 bloques). Va en la línea del datapack, que lanza un proyectil recto. No necesita código compartido.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: `sharingan/genjutsu`.
- **Decisión del usuario:** mirar a la víctima (ella no tiene que mirar), exigir 3 tomoe, bordes en su pantalla y tres tomoe rojos sobre ella, también en criaturas ✅
- **Ticket:** DJT-394 y DJT-395 ✅

### S2 · Copiar jutsu (`copy_jutsu`)

- **Ficheros:** `CopyJutsuAbility` · `sharingan/copy_jutsu`
- **Qué hace hoy:** aprendes el último jutsu que alguien haya lanzado a 20 bloques y recibes su pergamino.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 0 / 0 | 0 / 0 |
| Espera | 200 ticks | sin espera propia |
| Mano | vacía | vacía |

- **Se ve hoy:** 30 partículas de encantamiento.
- **Se oye hoy:** Nada, igual que el datapack.
- **Desvío en cómo se ve:** el datapack no muestra nada; las partículas son del mod.
- **Desvío en cómo se juega:** la espera es un añadido del mod. Los Mangekyō ya no la ofrecen, y en el datapack sí.
- **Piezas:** Existe.
- **Propuesta del investigador — cómo se ve:** (ficha 3.41) las letras viajan en rojo **desde el ninja copiado** hasta los ojos de quien copia, medio segundo, con destello al llegar (P6). El copiado no recibe aviso. Dificultad baja.
  - **Cotejo:** se puede con lo que existe, salvo P6. El registro guarda quién lanzó el jutsu y dónde: las letras pueden salir del ninja o, si ya no está, del sitio.
- **Propuesta del investigador — cómo se juega:** ningún cambio.
- **Arte de ProfTechnic en uso, por sustituir:** el pergamino que recibes lleva un icono suyo (`textures/item`). El ojo ya es propio. Sonido: ninguno suyo.
- **Decisión del usuario:** _pendiente_
- **Ticket:** DJT-360 (letras rojas) ✅

### S3 · Visión de chakra y visión nocturna (pasiva)

- **Ficheros:** `vision/ChakraVisionService` · `chakra_vision`
- **Qué hace hoy (DJT-516 y DJT-517):** quien lleva el ojo ve el contorno de las criaturas a 30 bloques, a través de las paredes, con los cuatro colores del datapack. Nadie más lo ve. Además ve de noche: Sharingan desde 2 tomoe, Mangekyō, Rinnegan y Rinne-Sharingan. La vista nocturna se va al apagar el ojo o con la fatiga al 98, salvo en el Rinne-Sharingan. También la dan el Byakugan, el Ketsuryugan y el Tenseigan, con el mismo límite de fatiga (DJT-520).

| | Mod | Datapack |
|---|---|---|
| Radio | 30 | 30 |
| Sharingan | desde 3 tomoe | desde 3 tomoe |

- **Se ve hoy:** contorno de Minecraft, solo en la pantalla del dueño.
- **Se oye hoy:** Nada.
- **Desvío en cómo se ve (corregido):** el datapack usa partículas de color que **solo ve el dueño** del ojo; el contorno del mod lo veían todos (decisión ya anotada en el código).
- **Desvío en cómo se juega (corregido):** en multijugador, tu visión delataba a los demás. **Faltaba la visión nocturna**: el original la da con el Sharingan (desde 2 tomoe), el Mangekyō, el Rinnegan de 6 tomoe y el Rinne-Sharingan; en el código no aparece.
- **Piezas:** Un contorno privado por jugador sería código compartido nuevo.
- **Propuesta del investigador — cómo se ve:** un contorno que solo vea el dueño, con el color del chakra en vez de amigo o enemigo; es idea suya. Si no, volver a las partículas privadas del datapack (baja).
  - **Cotejo:** el contorno privado es código compartido nuevo. Las partículas se pueden hacer ya, pero deshacen la mejora de rendimiento por la que se cambió: hay que medirlo.
- **Propuesta del investigador — cómo se juega:** añadir la visión nocturna del datapack. Lo importante es dejar de delatar a los demás.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: ninguno suyo.
- **Decisión del usuario:** contorno privado y visión nocturna, aprobados.
- **Ticket:** DJT-516, DJT-517 y DJT-520 ✅

## 6. Mangekyō Sharingan

### M1 · Amaterasu (`amaterasu`) — Itachi y Sasuke

- **Ficheros:** `AmaterasuAbility` · `sharingan/mangekyo/sasuke/amaterasu`, `run`, `hit_run`
- **Qué hace hoy:** la mirada avanza sin verse y prende a todos los que tenga a 3 bloques; la llama se les queda pegada.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 40 / 10, solo si acierta (una vez por lanzamiento) | 40 / 10, **solo si acierta** |
| Espera | 100 propia si acierta, 10 si falla | 100 propia + 20 común |
| Alcance | igual que el datapack | unos 8, más 3 alrededor: avanza 1.2 por tick y prende a **todos** los que roce; el agua la para |
| Duración | 300 ticks, pegada | 300 ticks, **pegada a la víctima** |
| Daño | **1 por segundo, 15 en total: decisión del usuario** | 6 cada 20 ticks: 15 golpes, 90. La armadura no lo frena |

- **Se ve hoy:** lenguas negras con borde ceniza pegadas al cuerpo, con la cabeza libre, estiradas al tamaño de cada criatura. Brotan en medio segundo y menguan en los dos últimos, soltando ceniza (DJT-370, borrador).
- **Se oye hoy:** el sonido del Mangekyō al acertar, como en `sasuke/cost` (el código decía que era muda, por error).
- **Desvío en cómo se ve:** modelo 3D en vez de partículas; el tamaño sale de la caja de la criatura.
- **Desvío en cómo se juega:** solo el daño. Hasta DJT-369 era una zona en el suelo con fuego normal.
- **Piezas:** C1, C2 y **C3** (es la que más la necesita); C5 para cobrar al acertar.
- **Propuesta del investigador — cómo se ve:** (ficha 3.42) masa negra de lenguas rasgadas que **aparece sobre el objetivo**, sin proyectil. Media (P1 + P4).
  - Lanza: destello y lágrima de sangre (P6).
  - Durante: brota de abajo arriba en medio segundo; sobre el cuerpo si hay víctima, en el suelo si no. La víctima ve llamas negras en el borde inferior, no el fuego naranja.
  - Al acabar: baja y deja ceniza gris.
  - **Cotejo:** necesita C1, C2 y C3; las llamas en su pantalla, C4.
- **Propuesta del investigador — cómo se juega:** apuntar también a criaturas; que el agua no la apague.
  - **Cotejo:** cierto, hoy la mira atraviesa a las criaturas. Las dos cosas acercan al datapack. Falta decidir si se recupera su efecto: 15 segundos pegada y 6 de daño por segundo.
- **Ajuste del investigador (envío 5):** pegar la llama a la víctima. Los 90 de daño matarían a casi cualquiera: el total lo decide el usuario. Va junto a M2, que es lo único que la quita.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: ninguno suyo.
- **Decisión del usuario:** que se juegue como en el datapack, con menos daño; «sí a todo, con 1 de daño por segundo» (24 de diciembre): 15 en total en vez de 90.
- **Añadido nuestro:** quien arde no se cura con la comida mientras dure la llama. El datapack no lo hace; lo pidió el usuario (24 de diciembre).
- **Ticket:** DJT-355 (apuntar) ✅; DJT-369 (cómo se juega) ✅; DJT-370 (cómo se ve) ✅; DJT-373 (sin curación por comida) ✅; DJT-375 (vista tumbado y dragón) ✅
- **Decisión del usuario:** el Susanoo frena el Amaterasu (unos 3 de daño en vez de 15); se queda así (24 de diciembre).

### M2 · Control de llama (`flame_control`) — Sasuke

- **Ficheros:** `FlameControlAbility` · `sasuke/extinguish/`
- **Qué hace hoy:** apaga la llama negra de cualquiera, incluida la propia, y el fuego normal.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 20 / 10, solo si apaga algo | 20 / 10, **solo si apaga algo** |
| Espera | 100 ticks si apaga algo, 10 si no | igual |
| Alcance | 60 bloques, radio 3 | 12 bloques por tick, unos 70 en total, radio 3 al final de cada tick |
| Daño | 0 | 0 |

- **Se ve hoy:** **bola de nieve** y nubes blancas.
- **Se oye hoy:** Fuego apagándose (añadido del mod) y el sonido del Mangekyō.
- **Desvío en cómo se ve:** el datapack no dibuja nada.
- **Desvío en cómo se juega:** el original solo quita Amaterasu; el mod apaga además el fuego normal, y eso también cuenta como acertar: **lo conserva el usuario**. La onda va más despacio (1.5 bloques por tick).
- **Piezas:** Existe + C1/C2.
- **Propuesta del investigador — cómo se ve:** (ficha 3.45) mínimo: quitar la bola; una onda negra fina recoge las llamas, que vuelven encogiendo hacia el ojo. Baja.
  - **Cotejo:** necesita C1 o C2; hacerla junto a M1.
- **Propuesta del investigador — cómo se juega:** arreglar que borra el Susanoo. Aparte, levantar una **barrera de picos negros** con la llama ya puesta (media).
  - **Cotejo:** el arreglo es local. La barrera es una habilidad nueva que no está en el datapack: la decide el usuario.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: `sharingan/mangekyo/activate`.
- **Decisión del usuario:** arreglar lo que borraba de más, aprobado. Que apague el Amaterasu de cualquiera y cobre solo si apaga algo: «sí a todo» (24 de diciembre).
- **Ticket:** DJT-353 ✅; DJT-359 (onda negra) ✅; DJT-371 (de cualquiera, cobro y cómo se apaga)

### M3 · Tsukuyomi (`tsukuyomi`) — Itachi y Fugaku

- **Ficheros:** `TsukuyomiAbility` · `fugaku/tsukuyomi/`
- **Qué hace hoy:** atrapa 5 segundos a quien miras, hasta 12 bloques. No puede moverse, pero sí girar la cabeza, pegar y usar objetos.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 100 / 30 | 100 / 30, **solo si acierta** |
| Espera | 600, solo para Tsukuyomi (DJT-366) | 600, para **todo el Mangekyō** |
| Duración | 100 ticks (DJT-389) | 200 |
| Daño | 6, una vez | 6 cada 40 ticks: unos 30 |
| Parálisis | total: ni andar, ni pegar, ni usar objetos, ni bloques, ni lanzar nada; solo gira la cabeza. La leche no la quita (DJT-389, 391 y 392) | total |
| Ceguera | solo a criaturas (DJT-389) | a todos |
| Apuntado | hay que mirar a la víctima, sin pared en medio, 12 bloques (DJT-389) | sale recto, 1.2 bloques por tick, radio 3 |

- **Se ve hoy:** desde fuera, 40 partículas moradas de bruja, una vez, y tres tomoe rojos girando despacio sobre la víctima, también si es una criatura (DJT-395). La víctima, si es jugador, ve el mundo gris con cielo y luna rojos (DJT-390); se reduce o se apaga en el menú (DJT-388).
- **Se oye hoy:** El sonido del Mangekyō, muy bajo (0.1, 10 bloques), igual que el datapack.
- **Desvío en cómo se ve:** el original echa tinta negra los 10 segundos.
- **Desvío en cómo se juega:** un golpe de 6 en vez de unos 30, y la mitad de duración. Faltan los golpes metálicos que oye la víctima.
- **Piezas:** C3 y **C4** (el mundo rojo y la luna, solo en la pantalla de la víctima); C5.
- **Propuesta del investigador — cómo se ve:** (ficha 3.43) desde fuera casi nada: la víctima quieta. Ella ve la pantalla gris con cielo y luna rojos (P3). La cruz y las copias, solo si gusta la primera versión. Al acabar, corte seco y un segundo borroso. Alta.
  - **Cotejo:** necesita C4. Contra criaturas no se vería nada: conviene dejar una señal pequeña fuera.
- **Propuesta del investigador — cómo se juega:** no cobrar sin objetivo; exigir mirar a la víctima; quitar la ceguera, que tapa el efecto; durar unos 5 segundos.
  - **Cotejo:** los dos primeros acercan al datapack. Quitar la ceguera y los 5 segundos se desvían: el original ciega y dura 10. No habla de la espera: el original tiene 30 segundos y el mod ninguna.
- **Ajuste del investigador (envío 5):** parálisis total y espera de 600 ticks, como el datapack. Mantiene unos 5 segundos de duración: 10 sin poder jugar es mucho.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: `sharingan/mangekyo/activate`.
- **Decisión del usuario:** no cobrar sin objetivo; mirar a la víctima; parálisis total de 5 segundos; tres tomoe rojos sobre ella, también en criaturas.
  **Distinto del datapack, aprobado:** no ciega a los jugadores y dura la mitad. El daño se queda en 6: se le avisó y no pidió subirlo.
- **Ticket:** DJT-354 ✅, DJT-389 a DJT-392 ✅

### M4 · Kamui (`kamui`) — Obito

- **Ficheros:** `KamuiMarkAbility`, `KamuiAbility`, `KamuiArrival`, `KamuiMarkSight`, `KamuiVfx` · `obito/kamui_set`, `kamui_tp`
- **Qué hace hoy:** una opción marca el sitio y la otra te lleva a él, las veces que quieras.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 0 al marcar; 20 / 2 al volver | igual |
| Espera | 300 ticks al volver | 300 |
| Marca | se queda hasta poner otra, también al salir o morir | igual |
| Sitio tapado o en lava | al sitio seguro más cercano, hasta 15 bloques; si no hay, no viaja ni cobra | apareces dentro |

- **Se ve hoy:** agujero negro en el ojo derecho y el cuerpo deshecho en cintas; al llegar, al revés. La marca, un agujero pequeño que ven ciertos ojos a 8 bloques.
- **Se oye hoy:** Enderman muy grave, como el datapack.
- **Desvío en cómo se ve:** el original no pone nada al viajar. La marca solo se ve con su dueño conectado, y falta el Jōgan, que el mod no tiene.
- **Desvío en cómo se juega:** la llegada segura, decidida por el usuario. Kamui a otros no la tiene: va al punto exacto, aunque haya lava o piedra.
- **Piezas:** Existe + C1 (remolino con `JutsuVisual`, que ya puede mirar a la cámara); C4 opcional.
- **Propuesta del investigador — cómo se ve:** (ficha 3.44) remolino gris oscuro con hilos claros junto al ojo derecho; el jugador gira y encoge dentro, 0.7 segundos. Al llegar, al revés, medio segundo. En la marca, una espiral tenue que solo ve el dueño. Media (P2).
  - **Cotejo:** remolino con C1. **Encoger al jugador** es dibujo nuevo y compartido. La marca visible solo para el dueño también está en el datapack (para portadores).
- **Propuesta del investigador — cómo se juega:** esperar a que se cierre el remolino para viajar. Idea aparte: volverse intangible.
  - **Cotejo:** el datapack viaja al instante. La intangibilidad es una habilidad nueva. No menciona que la marca se gaste, que es otro desvío por decidir.
- **Ajuste del investigador (envío 5):** que la marca no se gaste. La espiral tenue, para los portadores a 8 bloques, como la mancha del datapack.
- **Respuesta del investigador (tanda 4), que cambia lo anterior:** no es un disco, es un **agujero negro pequeño** a la altura del ojo derecho (0.4 bloques), con unos 6 hilos oscuros de rayitas sueltas alrededor (2 bloques en total) y mucho aire. No encoger al jugador: 4 a 6 **cintas** oscuras que entran en el agujero en 8 a 10 ticks, donde estaba. La llegada, al revés. La marca, el mismo agujero en pequeño (0.3) y casi quieto; es cosa del datapack, en la obra no existe.
- **Propuesta para la tanda 4 (aprobada):** dos modelos, agujero y cintas, que sirven también para M5 y la marca. El viaje sigue siendo instantáneo. «Marcar» y «volver» por separado, y que la marca no se gaste ni se pierda al salir o morir, como el datapack.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: ninguno suyo.
- **Decisión del usuario:** «sí a todo» a la propuesta de la tanda 4; sobre el sitio tapado o con lava, «sí, déjalo así con la trampa incluida».
- **Ticket:** DJT-377 (marcar y volver) ✅; DJT-378 (llegada) ✅; DJT-379 (cómo se ve) ✅; DJT-380 (ver la marca) ✅

### M5 · Kamui a otros (`kamui_others`) — Obito

- **Ficheros:** `KamuiOthersAbility` · `obito/kamui_others`
- **Qué hace hoy:** manda a la marca a todos los que estén cerca.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 20 / 3 | 20 / 3 |
| Espera | 300, común con Kamui | 300 |
| Radio | 6 | 6 |

- **Se ve hoy:** un agujero negro y cintas en **cada** víctima, al irse y al llegar.
- **Se oye hoy:** Enderman grave.
- **Desvío en cómo se ve:** el original no muestra nada.
- **Desvío en cómo se juega:** al dragón no se le saca del End: su combate crearía otro. El mod avisa y no cobra si no hay nadie.
- **Piezas:** Existe + C1: un remolino en cada víctima.
- **Propuesta del investigador — cómo se ve:** (ficha 3.44) un remolino sobre **cada** víctima. En primera persona, la vista gira y se cierra a negro un instante (P3).
  - **Cotejo:** remolinos con C1; la pantalla, C4.
- **Propuesta del investigador — cómo se juega:** igual que M4: el traslado espera al remolino.
- **Propuesta para la tanda 4 (aprobada):** los mismos modelos de M4, un agujero en cada víctima, a la altura del pecho y algo mayor (2.5 bloques). El traslado, instantáneo. Mandar también a otra dimensión, como el datapack.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: ninguno suyo.
- **Decisión del usuario:** «sí a todo» a la propuesta de la tanda 4.
- **Ticket:** DJT-378 (otra dimensión) ✅; DJT-379 (cómo se ve) ✅

### M6 · Tengai Shinsei (`tengai_shinsei`) — Madara

- **Ficheros:** `TengaiShinseiAbility` · `madara/`
- **Qué hace hoy:** cae un meteorito donde miras.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 200 / 13 | 200 / 13 |
| Espera | 200 ticks | 200 |
| Alcance | 40 bloques | 1.3 bloques por tick, 40 ticks: unos 50 |
| Caída | desde 30, 1.2 por tick y acelerando: alrededor de 1 segundo | desde 30, 0.6 por tick: unos 2.5 segundos |
| Daño | explosión de fuerza 5 con fuego | 12 repetido a todos a 8 bloques **mientras cae** + 6 vagonetas de TNT |

- **Se ve hoy:** **bola de nieve** con humo y llamas.
- **Se oye hoy:** Trueno y el sonido del Mangekyō.
- **Desvío en cómo se ve:** el original dibuja una masa de piedra con 200 partículas por tick.
- **Desvío en cómo se juega:** cae más rápido, no daña al caer y añade fuego.
- **Piezas:** Existe: `JutsuVisual` ya cae del cielo y `NinjaProjectile` acepta modelo. Falta C1.
- **Propuesta del investigador — cómo se ve:** (ficha 3.49) roca gris enorme y casi redonda, sin fuego. **Modelo propio** de 5 a 8 bloques, girando muy lento, con piedras y polvo. Sombra en el suelo que crece como aviso (media). Al acabar, cráter y columna de polvo. Media: hay que modelarlo.
  - **Cotejo:** se puede con lo que hay más C1. Al hacerlo desde cero, usar pocas cajas grandes para que no pese.
- **Propuesta del investigador — cómo se juega:** que caiga más despacio; bajo techo, avisar o no dejar lanzarlo.
  - **Cotejo:** caer despacio acerca al datapack (2.5 segundos). Lo del techo es cierto por el código: nace 30 bloques arriba sin mirar si hay roca.
- **Ajuste del investigador (envío 5):** proponía el modelo `meteor`. **Retirado** por la norma del usuario: modelo propio.
- **Ajuste del investigador (envío 6):** modelo desde cero: bola de 7 capas con la cima rota, unas 22 cajas. La cara de abajo es la que se ve: cuencos casi negros separados por aristas claras. Media.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: `sharingan/mangekyo/activate`.
- **Decisión del usuario:** _pendiente_
- **Ticket:** DJT-359 (cascotes) ✅; DJT-361 ✅

### M7 · Hinokagutsuchi (`hinokagutsuchi`) — Indra

- **Ficheros:** `HinokagutsuchiAbility` · `indra/`
- **Qué hace hoy:** bola de llama negra que quema todo a 8 bloques y explota.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 20 / 5 | 20 / 5 |
| Espera | 200 ticks | 200 |
| Vuelo | 0.8 por tick, 60 ticks: 48 bloques | 1.2 por tick, hasta chocar |
| Daño | 12 repetido, fuego 20 segundos | igual |
| Final | explosión 3 con fuego | 3 vagonetas de TNT |
| Protección propia | 40 ticks | 20 |

- **Se ve hoy:** esfera negra de 3.5 bloques, de trazos cortos que corren hacia atrás y con pelillos en el borde; en el suelo deja la lengua del Amaterasu, baja (DJT-372, borrador).
- **Se oye hoy:** El sonido del Mangekyō, muy bajo (0.1, 10 bloques), igual que el datapack.
- **Desvío en cómo se ve:** modelo 3D en vez de 120 partículas negras por tick. El fuego de verdad que deja es negro, no naranja (DJT-374).
- **Añadido del mod, que se queda:** el choque deja fuego; las vagonetas de TNT del datapack, no.
- **Desvío en cómo se juega:** si no choca, se apaga sin explotar. Faltan destruir flechas cercanas y las flechas de fuego sobre jugadores.
- **Piezas:** Existe + C1 + C2 (llama negra, la misma de Amaterasu).
- **Propuesta del investigador — cómo se ve:** (ficha 3.46) bola de llama negra (P1) de 3 a 4 bloques, girando lento, con lenguas hacia atrás y rastro negro. Al acabar se aplasta y se abre en un anillo negro, sin explosión blanca. Media.
  - **Cotejo:** C1 y C2; el anillo, con `WaveGrowth`. Un rastro negro **que queme** necesitaría un bloque propio.
- **Propuesta del investigador — cómo se juega:** que el daño (8 bloques) y el tamaño se parezcan: agrandar el modelo o bajar el radio.
  - **Cotejo:** el 8 es del datapack; bajar el radio es un desvío. Recomiendo agrandar el modelo.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: `sharingan/mangekyo/activate`.
- **Decisión del usuario:** «sí a todo» (24 de diciembre): bola de 3 o 4 bloques, solo dibujo; se juega igual.
- **Ticket:** DJT-359 (bola negra) ✅; DJT-372 (modelo) ✅; DJT-374 (fuego negro) ✅; DJT-376 (llamas negras sobre quien se quema) ✅

### M8 · Kotoamatsukami (`kotoamatsukami`) — Shisui

- **Ficheros:** `KotoamatsukamiAbility` · `shisui/afterglow`, `run_afterglow`
- **Qué hace hoy:** domina al más cercano: lento y con media vuelta cada 2.5 segundos.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 50 / 15 | 50 / 15 |
| Espera | 500 ticks | 500 |
| Radio | 10 | 10 |
| Duración | 500 ticks | 500 |
| Ceguera | solo a criaturas (DJT-398) | a todos |

- **Se ve hoy:** partículas de tinta sobre la víctima, que ella no ve. En su pantalla, nada a propósito.
- **Se oye hoy:** El sonido del Mangekyō, muy bajo (0.1, 10 bloques), igual que el datapack.
- **Desvío en cómo se ve:** casi ninguno: es la más fiel al datapack.
- **Desvío en cómo se juega:** ninguno apreciable.
- **Piezas:** C3 para algo mejor sobre la víctima; C4 opcional.
- **Propuesta del investigador — cómo se ve:** (ficha 3.47) un aro de iris naranja y amarillo detrás de Shisui, 1 segundo. Después, nada desde fuera; la víctima, bordes algo ondulados (P3). Media.
  - **Cotejo:** el aro, con C1; la pantalla, con C4.
- **Propuesta del investigador — cómo se juega:** cambiar la ceguera por una confusión suave, porque en la obra la víctima no se entera.
  - **Cotejo:** se desvía del datapack, que ciega. Lo decide el usuario.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: `sharingan/mangekyo/activate`.
- **Decisión del usuario:** nada en pantalla. **Distinto del datapack, aprobado:** no ciega a los jugadores; sigue frenando y dando la vuelta ✅
- **Ticket:** DJT-398 ✅

### M9 · Beams of Light (`beams_of_light`) — Shisui

- **Ficheros:** `BeamsOfLightAbility` · `shisui/beams_of_light`, `summon_beam`, `beam_hit`
- **Qué hace hoy:** lanza un rayo **desde ti** hacia el más cercano y lo clava.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 80 / 20 | 80 / 20 |
| Espera | 800 ticks | 800 |
| Radio | 10 | 10 |
| Objetivos | **uno** | **todos** los que haya; un haz para cada uno |
| Haz | horizontal, 1.4 por tick | **cae del cielo** desde 30 bloques, 0.6 por tick |
| Parálisis | 60 ticks | mientras cae el haz, unos 50 |
| Daño | 12 repetido, radio 8 | igual |

- **Se ve hoy:** **bola de nieve** con destellos blancos.
  La víctima, si es jugador, ve segundo y medio de luz dorada desde arriba (DJT-396).
- **Se oye hoy:** El sonido del Mangekyō. **Falta** el trueno de tridente en cada víctima.
- **Desvío en cómo se ve:** debería ser una columna de luz amarilla que baja del cielo.
- **Desvío en cómo se juega:** la dirección y el número de objetivos son otros. En el original, las criaturas no jugadoras se quedan clavadas para siempre: es un fallo suyo que no conviene copiar.
- **Piezas:** Existe: `JutsuVisual` con caída + C1.
- **Propuesta del investigador — cómo se ve:** (ficha 3.48) un iris tenue a unos 10 bloques sobre la víctima, un hilo de luz de aviso medio segundo, y cae una columna blanca y dorada con 4 a 6 finas alrededor. La víctima ve un fogonazo cálido. Media.
  - **Cotejo:** C1 y `JutsuVisual`, que ya cae del cielo; el fogonazo, C4.
- **Propuesta del investigador — cómo se juega:** el daño cae del cielo en vez de viajar desde quien lanza.
  - **Cotejo:** coincide con el datapack. Falta decidir si alcanza a todos los que estén a 10 bloques, como el original.
- **Ajuste del investigador (envío 5):** sube de prioridad, porque es volver al datapack. Un haz por víctima.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: `sharingan/mangekyo/activate`.
- **Decisión del usuario:** _pendiente_
- **Ticket:** DJT-359 (haz dorado) ✅; DJT-364 ✅; DJT-396 ✅; DJT-500 (saltaba más de 300 bloques) ✅

### M10 · Chakra Blades (`chakra_blades`) — Shin

- **Ficheros:** `ChakraBladesAbility` · `shin/blades/`
- **Qué hace hoy (DJT-510 y DJT-523):** cuchillas que avanzan despacio y cortan, una y otra vez, a quien queda a 2 bloques de ellas sin una pared por medio. Cruzan a las criaturas; solo las paran los bloques y el agua, como en el datapack.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 20 / 6 | 20 / 6 |
| Espera | 60 ticks | 60 |
| Vuelo | 0.36 por tick: unos 17 bloques (DJT-510) | 0.36 por tick: unos 17 bloques, **muy lento** |
| Daño | 6 repetido | 6 repetido |
| Corta a | 2 bloques, sin pared por medio (DJT-523) | 5 bloques, también tras una pared |

- **Se ve hoy:** **bola de nieve** con chispas de crítico.
- **Se oye hoy:** El sonido del Mangekyō, muy bajo (0.1, 10 bloques), igual que el datapack.
- **Desvío en cómo se ve:** el original usa trozos de netherita: metal oscuro.
- **Desvío en cómo se juega (corregido):** volaba unas 4 veces más rápido y más lejos, así que pegaba menos veces a cada uno.
- **Piezas:** Existe + C1.
- **Propuesta del investigador — cómo se ve:** (ficha 3.50) un solo modelo con 6 a 8 hojas de **metal**, unos 3 bloques, que salen de detrás del lanzador y giran. Al acabar se clavan un momento. Baja o media.
  - **Cotejo:** se puede con lo que existe más C1. El datapack también usa metal.
- **Propuesta del investigador — cómo se juega:** ningún cambio. **Cotejo:** queda por decidir la velocidad, 4 veces mayor que la original.
- **Ajuste del investigador (envío 6):** cuchilla de 5 cajas, seis en abanico. No usar el `chakra_blade` que ya tiene el mod: su textura es de ProfTechnic.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: `sharingan/mangekyo/activate`.
- **Decisión del usuario:** a la velocidad del datapack, y que corten a 2 bloques. **Distinto del datapack**, que corta a 5 y también tras una pared.
- **Ticket:** DJT-359 (metal) ✅; DJT-363 ✅; DJT-510 y DJT-523 ✅

### M11 · Phase Shift (`phase_shift`) — Shin

- **Ficheros:** `PhaseShiftAbility` · `shin/teleport/`
- **Qué hace hoy:** sale una grieta y a los 10 ticks apareces donde llegó.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 100 / 8 | 100 / 8 |
| Espera | 200 ticks | 200, **aparte** de la común |
| Distancia | unos 20 bloques | hasta la primera pared, con un máximo de unos 250 (42 por tick, unos 6 ticks). Leído en `teleport/move`, sin probar en juego |
| Caída lenta | 100 ticks | 20 |

- **Se ve hoy:** **bola de nieve** con partículas de portal.
- **Se oye hoy:** El sonido del Mangekyō al lanzar y Enderman al llegar.
- **Desvío en cómo se ve:** el original no dibuja nada.
- **Desvío en cómo se juega:** el original toca el sonido del Mangekyō **al llegar**; el Enderman es del mod. La distancia de 20 bloques es una interpretación: esta ficha decía «muy corta» por contar un solo avance por tick, y son 42.
- **Piezas:** Existe + C1.
- **Propuesta del investigador — cómo se ve:** (ficha 3.51) disco de espiral gris y plano (P2): uno al salir, uno pequeño viajando y otro al llegar. Baja si P2 existe.
  - **Cotejo:** se puede con lo que existe más C1.
- **Propuesta del investigador — cómo se juega:** ningún cambio.
- **Propuesta para la tanda 4 (aprobada):** ningún modelo ni cambio de aspecto; lo confirma el investigador. Se distinguen porque Kamui es un agujero y Phase Shift una rueda.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: `sharingan/mangekyo/activate`.
- **Decisión del usuario:** aspecto aprobado (DJT-365). Se queda en 20 bloques.
- **Ticket:** DJT-359 (espiral) ✅; DJT-365 ✅

### M12 · Susanoo (`susanoo`) — todos los Mangekyō

- **Ficheros:** `SusanooAbility`, `susanoo/SusanooService`, `SusanooAvatar`, `SusanooCostTable` · `susanoo/`
- **Qué hace hoy:** coraza que protege, frena y crece por etapas. No ataca.

| | Mod | Datapack |
|---|---|---|
| Activar | 5 de chakra mínimo, espera 14 | igual |
| Coste nivel 1 / 2 / 3 | 6+3 fatiga cada 20 ticks / 4+2 cada 20 / 2+1 cada 40 | igual |
| Ojo eterno | 0+1 cada 160 | igual |
| Resistencia nivel 1 / 2 / 3 | 20 / 40 / 60 % | igual |
| Nivel máximo | **6**: 80 % al 4 y **100 % al 5 y 6** | **3**; más arriba lo devuelve a 3 (`temp_cap`) |
| Subir de nivel | 32000 ticks de uso | igual |
| Apagar | otra pulsación al llegar al tope, quedarse sin el ojo (DJT-368) o morir (DJT-524) | opción propia, quedarse sin el ojo o morir |

- **Se ve hoy (DJT-524):** costillas en 3D del color del personaje, en los seis niveles. Se forman y se consumen de abajo arriba en medio segundo. En primera persona solo asoman, muy tenues, por los bordes.
- **Se ve hoy (DJT-525):** la etapa 1 son las costillas. Al subir a la 2 sale un esqueleto de 4 bloques, de abajo arriba y en 1 segundo: tórax con columna, dos brazos con seis dedos y calavera con dientes. Los ojos son lo único opaco. Acaba en la cintura y quien lo lleva queda dentro del pecho. Al andar mece los brazos. Los niveles 3 a 6 enseñan el mismo esqueleto, con una capa más de llamas por nivel, menos en Itachi. Todo se apaga en medio segundo. En primera persona se nota más que antes, arriba y a los lados; abajo sigue igual y la mira, libre.
- **Se ve hoy (DJT-529), solo Itachi:** al subir al nivel 3 sale el modelo **hecho por el usuario**, `susanoo_itachi`: 5 bloques, mitad hueso y mitad músculo, con cuatro brazos, melena y sus propias llamas. Crece desde el suelo en 1 segundo y el esqueleto se va por donde él llega. Al agacharse cruza los cuatro brazos.
- **Se ve hoy (DJT-530), solo Itachi:** al subir al nivel 4 sale la armadura, `susanoo_blindado_armas`, también **hecha por el usuario**: 6 bloques de los pies a la melena, dos brazos, espada Totsuka y escudo Yata. Sube desde el suelo en 1 segundo y el modelo de cuatro brazos se va por donde ella llega. Los niveles 5 y 6 enseñan la misma hasta que tengan la suya. Las armas son solo dibujo: ni pegan ni protegen más. Donde no caben se encogen hacia el puño: junto a una pared, la de ese lado; bajo un techo de menos de 7,6 bloques, la espada; nadando o planeando, las dos. Entre paredes encoge, porque el cuerpo mide unos 6 bloques de ancho. Al agacharse pone el escudo delante.
- **Se ve hoy (DJT-533), Sasuke:** al subir al nivel 3 sale su modelo, `susanoo_morado`, también **hecho por el usuario**: 5 bloques, cuatro brazos, casco con cuernos y un arma de llamas en la mano izquierda de arriba. El arma es solo dibujo y se encoge donde no cabe. Por debajo es transparente, como los de Itachi. Las costillas y el esqueleto van del mismo lila, con el borde morado oscuro. El Rinne Sharingan sin dueño conocido comparte el Susanoo de Sasuke, así que también enseña este.
- **Se ve hoy (DJT-534), la armadura de Sasuke:** en el nivel 4 sale `susanoo_morado_blindado`, **hecho por el usuario**: 6 bloques, tres brazos, una llama y una espada negras, y un arco que al agacharse se pliega y se abre como escudo por delante. Es solo dibujo: ni dispara ni protege más. Cada arma se encoge donde no cabe. Los niveles 5 y 6 enseñan el mismo hasta que tengan el suyo.
- **Se ve hoy (DJT-535), Madara:** en el nivel 3 sale `susanoo_madara`, **hecho por el usuario**: 5 bloques, dos brazos y cuatro magatamas entre las manos. Son solo dibujo: no atacan, y se desvanecen cuando un brazo se recoge. Las costillas y el esqueleto van del mismo azul, con el borde celeste.
- **Se ve hoy (DJT-536), la armadura de Madara:** en el nivel 4 sale `susanoo_madara_manto_v2`, **hecho por el usuario**: 6 bloques hasta la capucha, las manos juntas ante el pecho, un manto de fuego y dos arcos altos. Los arcos y las chispas se desvanecen donde no caben. Al agacharse solo se encorva: no lleva arma ni escudo. Los niveles 5 y 6 enseñan el mismo hasta que tengan el suyo.
- **Se ve hoy (DJT-538), el Susanoo de Shisui:** desde el nivel 3 sale su modelo, **hecho por el usuario**, en una copia más ligera que aprobó: 5 bloques de alto y, en la mano derecha, la lanza en forma de taladro, solo como dibujo. La lanza se desvanece donde no cabe. Al agacharse se encorva: no tiene escudo. Las costillas y el esqueleto llevan el verde de su modelo. Los niveles 4 a 6 enseñan el mismo hasta que tengan el suyo.
- **Se mueve (DJT-526):** al agacharse cruza los brazos delante del pecho; al nadar y planear los pega al cuerpo; junto a una pared recoge el brazo de ese lado, y en un pasillo los dos; bajo un techo encoge lo justo para caber, hasta un 60 %; al montar sube a la cintura del jinete. Al correr, las llamas se inclinan hacia atrás. Todo cambia poco a poco, y empieza a encoger un poco antes de llegar al techo. Es solo dibujo.
- **Orden de los niveles 3 y 4 (DJT-525):** ya van como en la obra, humanoide y luego armadura (decisión 2). Solo cambia el nombre. Itachi va del mismo **rojo anaranjado** en los seis niveles (DJT-531), el del modelo del nivel 4: al del nivel 3 se le gira el tono en la copia del mod, y su archivo queda como estaba. Las costillas y el esqueleto llevan el color más lleno que los demás personajes (DJT-532).
- **Se ve a quien lo lleva (DJT-532):** los modelos de los niveles 3 y 4 de Itachi son más transparentes por debajo, con un paso suave entre los 2 y los 3 bloques de alto. Las manos, las armas, la cara y la melena, no. En primera persona no cambia nada. El coste y la protección de cada nivel son los del datapack.
- **Con la cámara detrás (DJT-539):** quien lleva el nivel 3 de Shisui o el 4 de Madara ve el suyo más claro alrededor de la mira, porque la espalda le tapaba lo que tenía delante; hacia los bordes de la pantalla queda casi como siempre. Solo lo nota él: los demás, y él mismo de frente, lo ven como antes.
- **Se oye hoy:** Sonido del Susanoo (de ProfTechnic) al encender y apagar.
- **Falta de cómo se ve:** las etapas 3 y 4 de los demás, y la 5 y la 6 de todos. **Los modelos los hace el usuario** (guía en `GUIA_MODELOS_SUSANOO.md`); hasta entonces se ve el más alto que tenga cada uno, o el esqueleto.
- **Desvío en cómo se juega:** **la invulnerabilidad de los niveles 5 y 6** es consecuencia de quitar el tope. Llegar al 5 cuesta unas 1.8 horas de uso.
- **Piezas:** Su arte sigue pendiente por decisión del usuario. El color por personaje se puede hacer ya, sin modelos.
- **Propuesta del investigador — cómo se ve:** (ficha 3.52) modelos **propios**, hechos desde cero, translúcidos y con llamas. El investigador lo veía como la mejor inversión cuando contaba con los modelos originales; **ya no vale**.
  - Etapas, en el orden de la obra. Las cajas son una estimación:

    | Etapa | Qué se ve | Cajas |
    |---|---|---|
    | 1 Costillas | cinco pares **flotando**, sin columna ni cabeza | 30 |
    | 2 Esqueleto | calavera, columna, costillas y brazos; el usuario, dentro del pecho | 60 |
    | 3 Humanoide | cuerpo con vetas de músculo, cara propia y arma | 40 |
    | 4 Armadura | manto con capucha en forma de tengu; los ojos brillan dentro de la boca | 40 |
    | 5 Cuerpo entero | con piernas, sin alas | sin dato |
    | 6 Completo | samurái con hombreras de placas y dos alas de plumas | 80 |

  - Una base común teñida. Por personaje cambian cabeza, arma y capucha. [L] = leído, no visto en imagen:

    | Personaje | Color | Lo suyo |
    |---|---|---|
    | Itachi | rojo en esqueleto y armadura; naranja en humanoide y completo | espada Totsuka y espejo Yata |
    | Sasuke | morado, contorno oscuro | cuernos, tengu de pico de cuervo, arco en la muñeca |
    | Madara | azul | dos cuerpos unidos por la espalda [L], capucha abierta por la mitad, espadas onduladas [L] |
    | Indra | morado rosado | ojos cuadrados, espada corta; humanoide y armadura **sin fuente** |
    | Shisui | verde | solo sale en juegos [L]; dos filas de botones, lanza en taladro |
    | Obito | azul claro | sin Susanoo propio [L]: se basa en el de Kakashi, que sale de sus ojos [L]; shuriken con forma de Mangekyō, sin la cicatriz |
    | Fugaku | rojo oscuro | **sin fuente**, idea del investigador: katana simple, sin las armas de Itachi |
    | Shin | gris ceniza | **sin fuente**, idea del investigador: cuchillas flotando |

  - Obito, Fugaku y Shin: también sería fiel a la obra no darles Susanoo.
  - Medidas y piezas completas en la ficha 3.52 de la investigación.
  - Al activar sube del suelo en medio segundo; al apagar se deshace hacia arriba.
  - En primera persona, solo contornos tenues en los bordes.
  - **Dificultad:** costillas y esqueleto comunes, **media**; el resto, **alta**. Todo junto es lo más caro del documento.
    Empezar por las costillas y enseñarlas antes de seguir. No hay esqueleto animado: solo un balanceo leve y las llamas.
  - **Cotejo:** el color por personaje se puede hacer ya, sin modelos. El datapack también lo cambia por personaje, pero estos tonos son de la obra: Fugaku y Shin no coinciden con él. Los modelos necesitan C1 y dibujo translúcido compartido. El usuario había dejado este arte para más adelante: hay que preguntarle. Si se recupera el tope de nivel 3 del datapack, el cuerpo completo **no hace falta**.
- **Propuesta del investigador — cómo se juega:** ningún cambio de entrada. Atacar con brazo o espada sería otra tanda.
  - **Cotejo:** antes hay que decidir el nivel máximo (§2).
- **Ajuste del investigador (envío 5):** quitar la invulnerabilidad. Mientras el usuario no reabra el arte del Susanoo, hacer solo el color por personaje.
- **Ajuste del investigador (envío 6):** recomienda poner el humanoide antes que la armadura, como en la obra. **Cotejo:** cierto, en `SusanooCostTable` el nivel 3 es Armored y el 4 Humanoid; ese orden viene del datapack, así que cambiarlo es un desvío que decide el usuario. Con el tope de nivel 3 cambiaría la última etapa que se ve.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: `sharingan/mangekyo/susanoo/activate_1`.
- **Decisión del usuario:** 6 niveles, quitando como mucho el 80 % del daño. Ahora, solo el color de cada personaje; el 3D, al final.
- **Ticket:** DJT-352 (tope del 80 %) ✅; DJT-356 (color) ✅. El 3D: propuesta de abajo, aprobada; DJT-524 (costillas) ✅; DJT-525 (esqueleto) ✅; DJT-526 (movimientos) ✅; DJT-527 (rendimiento) ✅. Primera parte terminada. DJT-528 (formarse y consumirse en la tarjeta gráfica) ✅. Segunda parte, tanda A: tamaños y movimientos aprobados; el diseño se rehace con guerreros originales

#### Propuesta del Susanoo en 3D, primera parte: costillas y esqueleto (2026-12-25, aprobada entera)

Sin código ni modelos. Bocetos en la carpeta de notas, `propuesta_susanoo`: desde fuera, colores, primera persona, situaciones, y cómo aparece y se va. Las cifras del datapack salen de leer sus funciones, no de jugarlo.

**Cómo es hoy, nivel a nivel**

El **nivel** es lo que dominas: sube con 32000 ticks de uso (unos 27 minutos) y decide el coste y la protección. La **etapa** es lo que se ve: cada pulsación la sube una, hasta tu nivel. Es igual en el mod y en el datapack.

| Nivel | Nombre | Chakra + fatiga | Protección mod | Protección datapack | Frena | Se ve en el datapack |
|---|---|---|---|---|---|---|
| 1 | Costillas | 6 + 3 cada 20 ticks | 20 % | 20 % | no | un modelo |
| 2 | Esqueleto | 4 + 2 cada 20 | 40 % | 40 % | no | un modelo |
| 3 | Humanoide (en el datapack, Armadura) | 2 + 1 cada 40 | 60 % | 60 % | sí | un modelo |
| 4 | Armadura (en el datapack, Humanoide) | 1 + 1 cada 50 | 80 % | no se alcanza | sí | nada |
| 5 | Cuerpo entero | 1 + 1 cada 60 | 80 % | no se alcanza | no | nada |
| 6 | Completo | 1 + 1 cada 80 | 80 % | no se alcanza | no | nada |

- El datapack tiene escritos los niveles 4 a 6, pero el uso deja de contar en el 3. Sus modelos son de ProfTechnic: no se usan.
- **En el mod** los seis niveles se ven casi igual: dos anillos de polvo y llamitas del color del personaje, de 2,5 a 8 bloques de alto. No hay cuerpo.
- **Se mantiene lo decidido:** 80 % como máximo, color por personaje, y Obito, Fugaku y Shin conservan el suyo. Coste, protección, freno, espera y sonido no cambian.

**Qué aspecto toca a cada nivel**

| Nivel | Aspecto final | En esta primera parte | Alto |
|---|---|---|---|
| 1 | Costillas: cinco pares flotando, sin columna, abiertos por delante | **se hace** | 2,5 |
| 2 | Esqueleto: calavera, columna, clavículas, seis pares de costillas y dos brazos con seis dedos | **se hace** | 4 |
| 3 | Humanoide: cuerpo con músculo, cara propia y arma (decisión 2) | esqueleto, con más llamas | 5 |
| 4 | Armadura: manto con capucha de tengu (decisión 2) | esqueleto, con más llamas | 6 |
| 5 | Cuerpo entero, con piernas | esqueleto, con más llamas | 7 |
| 6 | Completo: samurái con alas | esqueleto, con más llamas | 8 a 10 |

Hasta la segunda parte, los niveles 3 a 6 enseñan el esqueleto de 4 bloques. Los anillos de polvo desaparecen en los seis.

**Cómo se ve**
- **Color:** una textura gris que el juego tiñe con el color que ya tiene cada personaje. Borde claro en Itachi, Madara y Shisui; oscuro en Sasuke e Indra, como en la obra. Obito, borde claro; Fugaku y Shin, oscuro: estos tres son idea nuestra.
- **Transparencia:** hueso al 60 %, borde al 80 %, llamas al 35 %. Se ve a quien va dentro. Los ojos de la calavera son lo único opaco.
- **Llamas:** cuatro fotogramas, solo por la espalda y los hombros. Por delante no hay.
- **De noche:** brilla con luz propia, pero no ilumina los bloques. Hacer que alumbre obligaría a poner y quitar luces en el mundo.

**Aparecer y desaparecer**

| Momento | Qué pasa | Cuánto |
|---|---|---|
| Encender | Llamarada a los pies; las costillas se dibujan de abajo arriba con el borde encendido | 0,5 s |
| Subir de etapa | El esqueleto se dibuja igual, de abajo arriba: tórax, brazos y calavera | 1 s |
| Apagar o quedarse sin chakra | Se consume de abajo arriba, entre llamas | 0,5 s |
| Morir o desconectarse | Se quita de golpe y queda apagado | — |
| Cambiar de dimensión | Sigue encendido, como en el datapack: se quita de golpe y sale ya formado al otro lado | — |

En la obra, el de Itachi hace lo mismo pero tarda unos 3 segundos en formarse y 1 en irse; aquí va más rápido para que el combate no espere. La protección empieza y acaba como hoy: al momento, sin esperar al dibujo.

**Cómo se mueve**

| Situación | Qué hace |
|---|---|
| Quieto | Se mece muy poco, como si respirara |
| Andar y correr | Va con el cuerpo sin retraso. Los brazos se balancean y las llamas se inclinan hacia atrás |
| Agacharse | Baja un poco y cruza los brazos por delante. Solo es un gesto: no protege más |
| Nadar o planear con élitros | Se tumba con el cuerpo, con los brazos pegados |
| Montar | Sale de la cintura del jinete. A la montura no la cubre ni la protege |
| Pasillo estrecho | Cierra los brazos |
| Techo bajo | Encoge hasta un 60 %. Con menos de 2,5 bloques, lo que sobra queda dentro del techo |

Es solo un dibujo: no choca, no empuja, no cambia el tamaño de quien lo lleva y no se le puede golpear. En un pasillo de un bloque entra unos 0,7 bloques en la pared, así que no asoma por el otro lado de un muro normal.

**En primera persona**
- **A, mi propuesta:** los huesos se borran hacia el centro de la pantalla. En la zona de la mira no hay nada; por los bordes asoman tenues.
- **B, como en la obra:** desde dentro se ve todo teñido de su color, sin huesos. Es más fiel, pero el Susanoo puede durar muchos minutos y el tinte cambia los colores de todo.
- Tus propias llamas no se te dibujan. Nadando o planeando no ves nada de tu Susanoo, como con el fuego negro.
- En tercera persona te lo ves entero.

**Rendimiento**
- **Hoy:** el servidor manda entre 34 y 79 partículas por tick y por Susanoo a cada jugador cercano.
- **Propuesta:** un solo aviso al encender, al cambiar de etapa y al apagar. Todo lo demás lo dibuja cada ordenador. Quien entra a la partida recibe los que haya puestos, como ya pasa con las auras.
- **Piezas:** unas 30 cajas las costillas y unas 60 el esqueleto, más las llamas. Diez esqueletos juntos rondan las 600 cajas.
- **De lejos:** sin llamas a más de 32 bloques; sin nada a más de 96. Con más de ocho a la vista, solo los ocho más cercanos llevan llamas.
- **Prueba prevista:** diez a la vez en NeoForge y en Fabric, comparando los fotogramas por segundo con y sin ellos. Si baja más de un 10 %, se recorta antes de darlo por bueno.
- Es código común. Cada loader solo pone el enganche, que ya existe.

**Modelos, en Blockbench, a la vista y con piezas con nombre**

| Pieza | Qué lleva | Sirve para |
|---|---|---|
| `susanoo_ribs` | cinco pares de costillas | los ocho, nivel 1 |
| `susanoo_spine` | columna, clavículas, omóplatos y seis pares | los ocho, nivel 2 |
| `susanoo_skull` | calavera con los dientes; la mandíbula no se mueve | los ocho, nivel 2 |
| `susanoo_arm` | un brazo en dos tramos y la mano; el otro es su reflejo | los ocho, nivel 2 |
| `susanoo_flames` | cuatro fotogramas | los ocho, **todos los niveles** |

Van sueltas para poder moverlas, y porque un solo modelo no admite más de 3 bloques sin agrandarle los píxeles. Nada de ProfTechnic, tampoco como guía.

**Segunda parte, para hacerse una idea** (tendrá su propia propuesta)

| Tanda | Qué | Común a los ocho | Por personaje |
|---|---|---|---|
| A | Humanoide y armadura de Itachi y Sasuke | cuerpo, cuatro brazos, manto y mangas | cara, capucha y armas. Itachi: Totsuka y Yata. Sasuke: cuernos, pico de cuervo y arco |
| B | Humanoide y armadura de Madara, Indra y Shisui | nada nuevo | cara, capucha y armas. Madara, además, dos cuerpos unidos por la espalda |
| C | Obito, Fugaku y Shin | nada nuevo | cara, capucha y arma; Fugaku y Shin, inventados |
| D | Cuerpo entero | piernas, falda y espinilleras | nada |
| E | Completo | armadura de placas y alas | casco y arma de cada uno |

Son unas 10 piezas comunes y de 3 a 5 por personaje: unas 40 en total. La B y la E son las más pesadas. Los cuernos de Sasuke y los ojos cuadrados de Indra ya salen en su calavera en la obra; aquí llegarían en las tandas A y B.

**Qué dice el investigador** (respuesta del 25 de diciembre, tras mirar cuatro vídeos del anime)
- **Coincide:** el esqueleto tiene dos brazos y ninguna pierna, y brilla de noche sin teñir lo de alrededor (solo pudo mirar una escena nocturna). Sasuke se dobla y se agacha con las costillas puestas.
- **He cambiado por él** cómo aparece y se va, y he quitado el movimiento de la mandíbula: no lo ha visto.
- **Es idea mía, sin fuente:** correr, nadar y montar con él puesto, los brazos cruzados al agacharse, y encoger bajo un techo.

**Decisiones para el usuario**
1. **Aspecto** de costillas y esqueleto como en los bocetos. *Recomiendo sí.*
2. **Orden de los niveles 3 y 4:** humanoide y luego armadura, como en la obra, en vez de armadura y luego humanoide, como en el datapack. Solo cambian el nombre y el aspecto. *Recomiendo el de la obra: la armadura va encima del cuerpo.*
3. **Niveles 3 a 6 mientras tanto:** enseñan el esqueleto, con más llamas. *Recomiendo sí.*
4. **Tamaño:** 2,5 bloques las costillas y 4 el esqueleto. *Recomiendo sí.*
5. **Transparencia:** hueso al 60 %, con el borde más marcado. *Recomiendo sí.*
6. **Noche:** brilla, pero no alumbra. *Recomiendo sí.*
7. **Primera persona:** A) huesos tenues por los bordes; B) todo teñido, como en la obra. *Recomiendo A: con B se ven peor los colores durante mucho rato.*
8. **Tiempos:** medio segundo para encender y apagar, uno para subir; la protección, al momento. *Recomiendo sí.*
9. **Agacharse, nadar y montar** como en la tabla, sin cambiar la protección. *Recomiendo sí.*
10. **Techos y pasillos:** cierra los brazos y encoge, en vez de no dejar encenderlo. *Recomiendo sí.*
11. **Con poción de invisibilidad** el Susanoo se sigue viendo, como hoy. *Recomiendo sí.*
12. **Calavera igual para todos** en esta parte. *Recomiendo sí; los cuernos de Sasuke y los ojos de Indra, en la segunda.*

**Aprobadas las doce como se recomiendan** (opción A en la 7), con un cambio del usuario: en primera persona los huesos van **más tenues que en la hoja 4**, sobre todo los de abajo, junto a la barra de objetos. Sin cajas ni bordes marcados, y la mira libre.

**Reparto:** costillas, con encender y apagar; esqueleto, con subir de etapa; movimientos, pasillos y primera persona; y la prueba con diez a la vez. Un ticket cada uno, desde DJT-524.

#### Propuesta del Susanoo en 3D, segunda parte, tanda A: dos guardianes propios (2026-12-25, cancelada)

**Cancelada por el usuario:** no le gustaron los diseños. Los modelos de los niveles 3 a 6 los hace él. Lo de abajo queda solo como registro.

Sustituye a la propuesta anterior, que copiaba demasiado de cerca los diseños de Naruto. Sus hojas (`propuesta_susanoo_2`) quedan descartadas. Las nuevas están en las notas, en `propuesta_susanoo_3`: 1 Tomori, 2 Narukaze, 3 de cerca, 4 tamaños, 5 primera persona, 6 formarse, 7 situaciones.

Los dos son inventados para este mod. Toman ideas sueltas del folclore japonés, no un personaje concreto. Sin código ni modelos.

**Ya aprobado por el usuario:** 5 y 6 bloques, un segundo por nivel, encoger en sitios estrechos, objetos solo como dibujo, y los otros seis con el esqueleto hasta su tanda. No cambian coste, protección, freno, espera ni sonidos.

**Los dos guardianes**

| | Tomori, el guardián del farol | Narukaze, la bestia de la tormenta |
|---|---|---|
| Lo lleva | El Mangekyō de Itachi | El Mangekyō de Sasuke y el Rinne-Sharingan sin dueño conocido |
| De dónde sale | Los faroles de piedra y las campanas de los templos | La bestia del trueno y los tambores de la tormenta |
| Cabeza | Un farol con tejado; mira por las ventanas, con la brasa dentro | Máscara de tejón, orejas redondas y dos franjas |
| Cuerpo, nivel 3 | Pilar de piedra con una brasa en el pecho | Nube en capas, melena, un rayo en el pecho y dos colas |
| Nivel 4 | Faldón de campana, hombreras de tejado, cuerda con papeles y doble tejado | Falda de nube, solapas, cinto, cresta de rayo y arco con cuatro tambores |
| Objeto | Mazo de templo | Dos baquetas |
| Colores | Bronce verde, borde dorado y brasa | Azul de tormenta, borde claro y rayo amarillo |

- **Brazos:** dos cada uno. Desaparece la mano de más.
- **Quien lo lleva** va de pie en la parte baja y se ve teñido, como hoy.

**Cajas** (contadas en los bocetos; el borde es una copia de cada pieza, como ahora)

| Pieza | Tomori 3 / 4 | Narukaze 3 / 4 |
|---|---|---|
| Parte baja | 24 / 60 | 22 / 42 |
| Pecho | 7 / 7 | 7 / 10 |
| Brazos y manos | 14 / 14 | 14 / 14 |
| Cabeza | 20 / 28 | 18 / 23 |
| Hombreras | – / 10 | – / 10 |
| Melena y colas | – | 17 / 17 |
| Cuerda / arco de tambores | – / 19 | – / 36 |
| Mazo / baquetas | 6 / 6 | 6 / 6 |
| **Total** | **71 / 144** | **84 / 158** |

El esqueleto de hoy tiene 135. Casi todo es propio de cada uno; lo común es la colocación de los brazos y el código. Los modelos se harán en Blockbench, a la vista, con piezas con nombre y desde cero.

**Cómo se forma y cómo se mueve**

| Situación | Qué hace |
|---|---|
| Subir al nivel 3 | El guardián crece desde el suelo y el esqueleto se va por donde él llega, como ya hacen las costillas |
| Subir al nivel 4 | El faldón rodea la base, luego hombros y pecho, y al final el remate y los objetos |
| Agacharse | Cruza los brazos; Tomori, con el mazo delante. No protege más |
| Pared, pasillo o techo | Recoge los brazos y desvanece los objetos; encoge hasta unos 3 bloques. **En un pasillo de 1 de ancho hay que estrecharlo además a un tercio**, porque los faldones son anchos |
| Nadar y planear | Tumbado, brazos pegados, sin objetos |
| Montar | Sale de la cintura del jinete |
| Primera persona | La mira libre, sin contornos, y tenue por los bordes |

**Rendimiento**

- **Formarse:** resuelto en DJT-528. Diez a la vez, en el peor caso: -9,8 % en NeoForge y -8,8 % en Fabric.
- **Lo nuevo:** el coste depende sobre todo de cuántas piezas se mueven sueltas. Serían las mismas que en el esqueleto: el objeto va pegado a su mano, y las colas y los tambores, al cuerpo. Espero números parecidos, pero **casi no queda margen**. Se mide en cada ticket, y si pasa del 10 % se recorta antes de darlo por bueno.

**Mientras tanto:** los niveles 5 y 6 de estos dos enseñan su nivel 4 con más llamas. Los otros seis siguen con el esqueleto.

**Reparto en tickets** (cancelado con los dos guardianes: del DJT-529 en adelante, esos números son ahora los modelos del usuario)

| Ticket | Qué |
|---|---|
| DJT-528 | ✅ Formarse y consumirse en la tarjeta gráfica |
| DJT-529 | Tomori, nivel 3, y el paso desde el esqueleto |
| DJT-530 | Narukaze, nivel 3 |
| DJT-531 | Tomori, nivel 4 |
| DJT-532 | Narukaze, nivel 4 |
| DJT-533 | Agacharse, pasillos, techos, nadar y montar con los dos, y medida final en los dos loaders |

**Decisiones para el usuario**
1. **Diseño:** Tomori y Narukaze, como en las hojas 1 a 3. *Recomiendo sí.*
2. **Colores:** cada guardián con los suyos. Las costillas y el esqueleto siguen rojos y morados, así que el color cambia al subir al nivel 3, durante ese segundo. *Recomiendo sí: verde y azul son parte del diseño. Si el salto no gusta al verlo en el juego, la otra opción es teñir también las dos primeras etapas; no lo haría sin tu permiso.*
3. **Agacharse:** los dos cruzan los brazos, Tomori con el mazo delante. *Recomiendo sí.*
4. **Pasillos de 1 de ancho:** estrecharlos además de encogerlos. *Recomiendo sí; sin eso, atraviesan las paredes.*

## 7. Rinnegan y Rinne-Sharingan

Ninguna de las seis primeras tiene espera en el mod. En el datapack hay una espera propia y una pausa común (`rin_timer`).

### R1 · Shinra Tensei / Camino Deva (`shinra_tensei`)

- **Ficheros:** `ShinraTenseiAbility` · `rinnegan/six_paths/deva`, `rinne_sharingan/shinra_tensei/`
- **Qué hace hoy:** empuja y daña a todos a 6 bloques.

| | Mod | Datapack |
|---|---|---|
| Chakra | 600 | Rinnegan **750**; Rinne-Sharingan 600 |
| Espera | **ninguna** | 200 + 40 común; Rinne 300 común |
| Radio | 6 | jugadores entre 2 y 10, más las explosiones |
| Daño | 4 | 6 a jugadores + 4 vagonetas de TNT; Rinne: **54** en una cuadrícula de 10×10 |
| Defensa propia | no | 1 segundo sin daño |
| Terreno | intacto | lo rompe |

- **Se ve hoy:** 8 nubes de explosión.
- **Se oye hoy:** El sonido del Rinnegan (0.5, 10 bloques), igual que el datapack.
- **Desvío en cómo se ve:** el original se ve por las propias explosiones.
- **Desvío en cómo se juega:** dos versiones distintas se han unido en una; empuja sin romper nada. El Rinne-Sharingan debería tener la enorme.
- **Piezas:** Existe: `WaveGrowth` da justo la onda que crece y empuja al llegar. Falta C1.
- **Propuesta del investigador — cómo se ve:** (ficha 3.53) la fuerza es invisible: se ve lo que empuja. Medio segundo de calma y destello del ojo (P6); burbuja casi transparente de 1 a 6 bloques en 0.3 segundos (P5) y anillo de polvo con partículas del bloque pisado. Al acabar, tierra removida solo visual. Media; **baja** con solo polvo.
  - **Cotejo:** la versión de polvo se puede hacer ya, sin código compartido. La burbuja necesita C1 y dibujo translúcido.
- **Propuesta del investigador — cómo se juega:** desviar proyectiles; 5 segundos de espera; la versión grande con cráter, solo como carga larga.
  - **Cotejo:** el datapack espera **10** segundos en el Rinnegan y 15 en el Rinne-Sharingan. Desviar y cargar son añadidos. El medio segundo de calma retrasaría el golpe.
- **Ajuste del investigador (envío 5):** dos versiones, como el datapack: onda de polvo en el Rinnegan; la grande, con destello blanco y cráter, en el Rinne-Sharingan. No romper terreno por defecto. Recuperar la espera.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: `rinnegan/activate`.
- **Decisión del usuario:** espera, aprobada. Tanda 7 aprobada entera el 2026-12-24.
- **Hoy, tras la tanda 7:** dos versiones. Rinnegan: 750 de chakra, 10 bloques, 10 de daño hasta 4 bloques y 6 hasta el borde, sin romper nada. Rinne-Sharingan: 600, 12 bloques, de 30 a 8, con cráter. Las dos lanzan hacia fuera los proyectiles, que pasan a ser de quien los desvía.
- **Distinto del datapack, aprobado:** daño menor de cerca (allí hasta unos 35 y 46); desvía proyectiles; la normal no rompe terreno; la grande abre un cráter propio que no suelta bloques, no toca cofres ni agua y respeta `mobGriefing`, en vez de 54 vagonetas de TNT.
- **Ticket:** DJT-351 ✅; DJT-357 (polvo) ✅; DJT-501, DJT-502 y DJT-503 ✅

### R2 · Bansho Ten'in (`bansho_tenin`)

- **Ficheros:** `BanshoTeninAbility` · `rinnegan/bansho_tenin/`
- **Qué hace hoy:** da un tirón hacia ti a los que estén a 5 bloques **de ti**.

| | Mod | Datapack |
|---|---|---|
| Chakra | 360 | 360, **solo si acierta** |
| Espera | **ninguna** | 300 + 40 común |
| Alcance | 5 bloques alrededor de ti | **donde miras**, unos 40 bloques; coge a los que estén a 5 de ese punto |
| Tirón | un impulso | 1 bloque por tick hasta quedar a 2 de ti |
| Daño | 0 | 0 |

- **Se ve hoy:** 20 partículas de portal.
- **Se oye hoy:** Sonido específico de la técnica (de ProfTechnic).
- **Desvío en cómo se ve:** el original no dibuja nada.
- **Desvío en cómo se juega:** hoy solo atrae a quien ya está cerca: pierde su utilidad. Cobra aunque no haya nadie.
- **Piezas:** Existe para el arrastre (`AbilityAnchor`); C1 y C5.
- **Propuesta del investigador — cómo se ve:** (ficha 3.54) líneas finas claras que convergen en la mano, estela de polvo tras la víctima y golpe de polvo al llegar. Nada morado. Baja.
  - **Cotejo:** se puede con lo que existe.
- **Propuesta del investigador — cómo se juega:** **apuntar** a uno y arrastrarlo hasta 2 bloques. Muy recomendable.
  - **Cotejo:** acerca al datapack, que apunta a unos 40 bloques, pero allí arrastra a **todos** los que estén a 5 de ese punto, no solo a uno.
- **Ajuste del investigador (envío 5):** recuperar la espera. No cobrar sin objetivo.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: `rinnegan/bansho_tenin`.
- **Decisión del usuario:** que se juegue como en el datapack. Espera, aprobada. Lo visual, en su tanda.
- **Ticket:** DJT-351 y DJT-354 ✅; DJT-358 (líneas) ✅

### R3 · Amenotejikara (`amenotejikara`)

- **Ficheros:** `AmenotejikaraAbility` · `rinnegan/amenotejikara/`
- **Qué hace hoy:** te teletransporta donde miras, o **te cambia el sitio** con quien apuntes.

| | Mod | Datapack |
|---|---|---|
| Chakra | 600 | 600, al llegar |
| Espera | **ninguna** | 210 + 60 común |
| Alcance | 20 bloques | 2 bloques por tick, hasta 200 ticks o chocar |
| Intercambio | sí, a 2.5 bloques de la mira | **no existe** |
| Llegada | sin protección | 2 segundos de caída lenta |
| Quién | cualquier Rinnegan | solo el de 6 tomoe |

- **Se ve hoy:** 30 partículas de portal, solo donde estabas.
- **Se oye hoy:** Sonido específico de la técnica (de ProfTechnic).
- **Desvío en cómo se ve:** el original no dibuja nada.
- **Desvío en cómo se juega:** el intercambio es lo que hace en Naruto, pero no está en el datapack: conviene que el usuario lo confirme. Sin caída lenta puedes matarte.
- **Piezas:** Existe + C1.
- **Propuesta del investigador — cómo se ve:** (ficha 3.55) más limpio: destello del ojo y, en los **dos** sitios a la vez, un parpadeo morado oscuro de 0.15 segundos con la silueta de quien estaba. La víctima ve un parpadeo (P3). Baja.
  - **Cotejo:** el parpadeo con partículas se puede ya. La **silueta** es dibujo nuevo y compartido; la pantalla, C4.
- **Propuesta del investigador — cómo se juega:** cambiarse también con objetos o proyectiles, en una segunda tanda.
  - **Cotejo:** no está en el datapack, como tampoco el intercambio actual. Faltan la espera y la caída lenta.
- **Ajuste del investigador (envío 5):** mantener el intercambio, que en la obra es la técnica en sí, y añadir la caída lenta y la espera.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: `rinnegan/amenotejikara`.
- **Decisión del usuario:** espera, aprobada. Lo demás, en su tanda.
- **Ticket:** DJT-351 ✅; DJT-358 (parpadeo) ✅

### R4 · Chibaku Tensei (`chibaku_tensei`)

- **Ficheros:** `ChibakuTenseiAbility` · `rinnegan/chibaku_tensei/`
- **Qué hace hoy (DJT-506 a DJT-509):** apuntas con la mirada, hasta 64 bloques, y coge a los que estén a 5 de ese punto (6 como mucho). Suben a 20 bloques, se encierran 5 segundos en una bola de roca y al reventar reciben 12, más 6 como mucho por la caída. Cuesta 600 y no cobra si no hay a quién coger o no hay sitio encima.
- **Salidas:** Shinra Tensei, Kamui o Amenotejikara mientras sube; 12 golpes desde dentro; 60 de daño directo desde fuera (quemar no cuenta); o que caiga quien la lanzó. Entonces no hay daño y se baja despacio.
- **Terreno:** no pone ni quita ningún bloque. Las rocas y las grietas son dibujo.
- **Ficheros nuevos:** `ChibakuAim` (a quién coge), `ChibakuPrison` (la bola y sus casos), `ChibakuFall` (cómo se baja), `ChibakuReturns` (de dónde salió cada uno, guardado con el mundo), `ChibakuFx` (lo que se ve), `EntombedEffect`, `RockBallEntity`.
- **Pruebas:** `tools/pruebas/djt506_dos.py`.

Lo que sigue es el análisis de antes de hacerla.

| | Mod | Datapack |
|---|---|---|
| Chakra | 600 | 600, **solo si acierta** |
| Espera | **ninguna** | 600 + 60 común |
| Alcance | 7 bloques alrededor de ti | **donde miras**, unos 65 bloques; coge a los que estén a 5 de ese punto |
| Efecto | levitación 3 segundos | encierra a cada uno en una **bola de roca de 7×7×7 a 20 bloques de altura**, 5 segundos |
| Daño | 12 al empezar | 12 al romperse, más la caída |

- **Se ve hoy:** 60 partículas de portal.
- **Se oye hoy:** El sonido del Rinnegan (0.5, 10 bloques), igual que el datapack.
- **Desvío en cómo se ve:** **falta la bola de roca**, que es la técnica. La estructura del datapack es de ProfTechnic: no se usa.
- **Desvío en cómo se juega:** es otra técnica: ni se apunta ni encierra.
- **Piezas:** C1 para una bola modelada (con ancla, sin tocar el mundo) o **C6** si debe ser de bloques.
- **Propuesta del investigador — cómo se ve:** (ficha 3.56) una bola negra mate con halo blanco sale de las manos y sube a unos 12 bloques sobre el objetivo; 6 a 8 trozos de roca se pegan y en 2 segundos forman una esfera de 7 bloques con la víctima dentro. Al acabar se agrieta y revienta. Alta: la más vistosa del Rinnegan.
  - **Cotejo:** el tamaño es el del datapack, que la pone a 20 bloques. Con modelo por fotogramas basta C1; no hace falta C6.
- **Propuesta del investigador — cómo se juega:** apuntar al objetivo en vez de centrarse en uno mismo. No poner bloques de verdad.
  - **Cotejo:** apuntar y encerrar acercan al datapack. No usar bloques es más seguro y evita romper el mundo.
- **Ajuste del investigador (envío 5):** recuperar la espera.
- **Ajuste del investigador (envío 6):** núcleo negro con halo blanco y 12 a 16 losas que aparecen por fotogramas. No copiar la estructura `.nbt`.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: `rinnegan/activate`.
- **Decisión del usuario:** que se juegue como en el datapack. Espera, aprobada. Lo visual, en su tanda.
- **Ticket:** DJT-351 ✅ · DJT-506 a DJT-509 ✅

#### Propuesta de la tanda 8 (2026-12-24, aprobada entera)

Sin código ni modelos. Bocetos en la carpeta de notas, `propuesta_tanda8`: desde fuera, desde quien lanza y desde la víctima. Las cifras del datapack salen de leer sus funciones, no de jugarlo.

**Qué hay hoy**

| | Datapack | Mod |
|---|---|---|
| Chakra | 600, solo si acierta | 600, **también sin nadie cerca** |
| Espera | 30 s, más 3 s común | igual |
| Apuntar | donde miras, unos 65 bloques; coge a todos los que estén a 5 de ese punto | no se apunta: 7 bloques alrededor de ti |
| Encierro | al instante, en una bola de 7×7×7 (170 bloques) a 20 de altura | no hay |
| Duración | 5 s | flota 3 s |
| Daño | 12 al romperse, unos 17 de la caída y quizá unos 10 por asfixia | 12 al empezar, más la caída |

**Fallos del mod:** cobra sin objetivo; **cura** a los no-muertos en vez de dañarlos; no encierra a nadie.

**Fallos del datapack, para no copiarlos:**
1. La bola se escribe en el mundo y al acabar deja vacío todo ese cubo: borra lo que hubiera a 20 bloques de altura, también una casa o un cofre.
2. Cada víctima tiene su bola. Si están juntas se pisan, y al acabar una borra parte de la otra.
3. Cuando acaba una bola, reciben el daño **todos** los encerrados del servidor, también los de otra.
4. La víctima queda metida en un bloque macizo, así que parece que se asfixia. Con la caída suma unos 39 de daño: muerte segura sin armadura.
5. No hay salida: la devuelve al centro en cada tick.
6. Quien se desconecta dentro se libra, pero vuelve con la marca puesta y puede recibir el daño de otra bola.

**Cómo es en la obra** (ficha 3.56 y respuesta del investigador)
- Se juntan las manos, nace una bolita negra con halo blanco, más pequeña que un puño, y se suelta con un brazo en alto.
- El suelo se cuartea y se arranca en bloques grandes. La víctima todavía se mueve y ataca mientras sube.
- La esfera se cierra de golpe, con mucho polvo. Queda quieta en el cielo, con juntas oscuras y un halo amarillo por detrás. Caen piedras por debajo.
- No acaba sola: solo consta que saliera el zorro de seis colas, rompiéndola por partes desde dentro. Las grietas rojas son del zorro, no de la técnica.

**Cómo quedaría**

| Fase | Cuándo | Qué pasa |
|---|---|---|
| 1. Núcleo | 0 a 0,5 s | Manos juntas y luego brazo en alto. La bolita sube a 20 bloques sobre la víctima |
| 2. Atracción | 0,5 a 2,5 s | Un solo destello corto en la bolita, nunca en la pantalla. Grietas en el suelo; suben rocas y la víctima, que aún puede actuar |
| 3. Encierro | 2,5 a 7,5 s | Las últimas losas se cierran con un golpe de polvo. La víctima está dentro los 5 s del datapack |
| 4. Final | 7,5 a 8,5 s | Grietas claras medio segundo y revienta por partes. Daño y caída |

- **Quien lanza** se puede mover todo el rato, como en el datapack. El sonido sigue siendo el actual.
- **La víctima** ve subir la bolita, luego el suelo alejarse, y dentro, roca oscura con unas rendijas. Las rendijas son un añadido: en la obra no se ven, pero a oscuras del todo parecería un fallo.
- **Techo:** si no hay 20 bloques libres, la bola se queda más baja. Con menos de 8 no se lanza y no cobra.

**Terreno** (recomendado: que solo lo parezca)
- Las rocas, las grietas y la bola son dibujo. No se quita ni se pone ningún bloque, así que no hay nada que recuperar, y cofres, minerales, agua y `mobGriefing` no intervienen.
- Nadie puede quedar enterrado ni caer a un hoyo. La víctima baja por donde subió. Si debajo hay un precipicio, se la devuelve al sitio donde fue cogida.

**Escapar**
- **Mientras sube (2 s):** puede usar sus técnicas. Shinra Tensei, Kamui o Amenotejikara la sueltan.
- **Dentro:** no puede usar objetos ni técnicas, pero sí golpear la roca. A los 12 golpes se abre. Un aliado puede romperla desde fuera con 60 de daño.
- Si se rompe antes de tiempo, no hay daño de la técnica y cae despacio.

**Casos especiales**

| Caso | Qué pasa |
|---|---|
| Varios a la vez | Una sola bola para todos, hasta 6. Cada uno cuenta sus golpes, y si uno la abre salen todos |
| Dos ninjas sobre la misma víctima | La segunda no la coge ni cobra |
| Muere quien lanza, se desconecta o cambia de dimensión | La bola se abre sin daño y todos caen despacio |
| Muere la víctima | Sale de la cuenta; si no queda nadie, la bola revienta |
| La víctima se desconecta | Recibe los 12 al irse y aparece en el suelo, donde fue cogida |
| La víctima cambia de dimensión | Queda libre |
| Se cierra el mundo o el servidor | Todos vuelven al suelo antes de guardar. Si se cae de golpe, se hace al volver a entrar |
| Criaturas muy grandes (Wither, dragón, bestias con cola) | No caben: reciben los 12 y no se las encierra |
| Creativo y espectador | No les afecta |

**Rendimiento:** cero bloques cambiados. Como mucho 3 dibujos por lanzamiento (núcleo, bola y rocas) y unas 40 partículas por tick a quien esté a menos de 64 bloques. Es código común, igual en los dos loaders. Con bloques de verdad serían 170 por bola, más el hoyo, y guardarlos para devolverlos.

**Modelos, en Blockbench, a la vista y por partes:**
1. `chibaku_core`: bolita negra con halo blanco. 2 fotogramas.
2. `chibaku_ball`: 12 a 16 losas angulosas con juntas oscuras, sin relleno. 6 fotogramas: cinco de montaje y uno agrietado.
3. `chibaku_rocks`: rocas sueltas, para la subida y para el final. 3 formas.

Las grietas del suelo, el polvo y el halo amarillo se dibujan por código. Nada de ProfTechnic.

**Decisiones para el usuario**
1. **Aspecto** como en los bocetos, con la obra de guía. *Recomiendo sí.*
2. **Alcance:** apuntar con la mirada hasta 64 bloques y coger a los que estén a 5, como el datapack. *Recomiendo sí.*
3. **Coste:** 600, y no cobrar si no hay nadie. *Recomiendo sí.*
4. **Tiempo:** 2,5 s de subida y 5 s encerrado; en el datapack el encierro es inmediato. *Recomiendo sí: se ve la técnica y da ocasión de defenderse.*
5. **Daño:** 12 al reventar y 6 como mucho por la caída; 18 en total, un jugador sano sobrevive por poco. El datapack mata. *Recomiendo sí.*
6. **Terreno:** a) solo lo parece; b) hoyo pequeño que se rellena al acabar; c) hoyo para siempre, con las reglas del cráter de Shinra Tensei. *Recomiendo a): el datapack tampoco cava.*
7. **Escapar:** 12 golpes desde dentro, 60 de daño desde fuera, o que caiga quien lanzó. El datapack no deja. *Recomiendo sí.*
8. **Dentro no se usan objetos ni técnicas**, solo golpear la roca. *Recomiendo sí.*
9. **Varios en la misma bola**, hasta 6. *Recomiendo sí.*
10. **Criaturas enormes:** daño sin encierro. *Recomiendo sí.*
11. **Versión de los Seis Caminos** (F5: 900 de chakra, bola de 13 a 40 de altura, 24 de daño): va con el modo sabio, que está sin portar para esto. *Recomiendo dejarla para después; valdrán los mismos modelos.*

**Reparto, si se aprueba:** modelos; subida y encierro; escape y casos especiales; daño y final. Un ticket cada uno, desde DJT-506.

### R5 · Camino Preta (`preta_path`)

- **Ficheros:** `PretaPathAbility` · `rinnegan/six_paths/preta/`
- **Qué hace hoy:** te da corazones extra y resistencia.

| | Mod | Datapack |
|---|---|---|
| Chakra | 150 | pide 150 pero **no los cobra** |
| Espera | **ninguna** | 200 + 60 común |
| Duración | 200 ticks | 200 |
| Efecto | Absorción III y Resistencia II | **absorbe jutsus** a 5 bloques (+100 de chakra) y **roba 100** al más cercano cuando golpeas |

- **Se ve hoy:** 40 partículas de encantamiento.
- **Se oye hoy:** El sonido del Rinnegan (0.5, 10 bloques), igual que el datapack. Falta el sonido de cada absorción.
- **Desvío en cómo se ve:** el original no dibuja nada.
- **Desvío en cómo se juega:** es otra técnica: no absorbe ningún jutsu ni roba chakra.
- **Piezas:** Barrera visible: `AttachedVisualService` ya existe + C1. Absorber exige marcar en código compartido qué jutsus se pueden absorber.
- **Propuesta del investigador — cómo se ve:** (ficha 3.57) burbuja muy tenue pegada al cuerpo, 10 segundos (P5). Al absorber, brilla el punto de impacto y entra un hilo del color del jutsu. Al acabar parpadea dos veces. Media.
  - **Cotejo:** `AttachedVisualService` ya la pega al jugador; falta C1 y dibujo translúcido.
- **Propuesta del investigador — cómo se juega:** recuperar la absorción de jutsus y quitar la resistencia a golpes. Media o alta.
  - **Cotejo:** es lo que hace el datapack: +100 de chakra por jutsu a 5 bloques. Marcar qué jutsus se absorben es código compartido. Falta decidir si también roba chakra al golpear.
- **Ajuste del investigador (envío 5):** recuperar la espera.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: `rinnegan/activate`.
- **Decisión del usuario:** que se juegue como en el datapack. Espera, aprobada. Tanda 7 aprobada entera el 2026-12-24.
- **Hoy, tras la tanda 7:** diez segundos absorbiendo a 5 bloques los jutsus marcados `"absorbable": true` (+100 de chakra cada uno, sin pasar del máximo) y robando hasta 100 de chakra por golpe. Sin Absorción ni Resistencia. No para golpes, flechas ni explosiones.
- **Distinto del datapack, aprobado:** cobra los 150; descansa 10 segundos después de acabar; roba a quien se golpea, y no más de lo que tiene; lo absorbido desaparece siempre; no absorbe los jutsus propios. Como en el datapack, no absorbe el Rasenshuriken, Laser Circus, la ola de arena de hierro, Honoikazuchi, C1 ni Truth Seeking Scorched Earth. **Blizzard sí se absorbe** desde DJT-411, aunque en el datapack no; Frozen Waste, no: son picos que salen del suelo.
- **Ticket:** DJT-351 ✅; DJT-501, DJT-504 y DJT-505 ✅

### R6 · Camino Asura (`asura_path`)

- **Ficheros:** `AsuraPathAbility` · `rinnegan/six_paths/asura/`
- **Qué hace hoy (DJT-511 y DJT-522):** dispara cinco misiles de unos dos bloques, a 1,5 por tick como en el datapack. Salen repartidos a los lados del brazo, a 0,7 bloques, y se abren un grado cada uno. Cada estallido hace 1,6 a quien esté a 2 bloques, sin pared por medio: 8 como mucho por persona. Cuando uno da a alguien, los que pasan a 2 bloques de esa persona estallan también: hasta unos 25 bloques le llegan los cinco. No rompen bloques ni hieren a quien lanza.

| | Mod | Datapack |
|---|---|---|
| Chakra | 450 | 450 |
| Espera | **ninguna** | 200 + 40 común |
| Arma | siempre la misma | **al azar entre tres**: cañón de fuego, misil o disparo de energía |
| Vuelo | 2.2 por tick, 40 ticks | 1.5 por tick; cañón 20 ticks, los otros 100 |
| Daño | 8 al golpear | cañón 12 a 3 bloques; misil y energía, explosión |
| Defensa propia | Resistencia I, 40 ticks | inmune 1 segundo |

- **Se ve hoy:** **bola de nieve** y una nube al chocar.
- **Se oye hoy:** El sonido del Rinnegan (0.5, 10 bloques), igual que el datapack. Faltan los sonidos mecánicos de cada arma.
- **Desvío en cómo se ve:** el misil original es un modelo 3D; el cañón echa llamas y lava; la energía, un rayo azul.
- **Desvío en cómo se juega:** faltan dos armas de tres y las explosiones.
- **Piezas:** Existe + C1.
- **Propuesta del investigador — cómo se ve:** (ficha 3.58) un misil **propio**, hecho desde cero, con llama en la cola y estela de humo gris; fogonazo naranja en la mano y explosión pequeña. Baja o media: es un modelo pequeño.
  - **Cotejo:** se puede con lo que existe más C1.
- **Propuesta del investigador — cómo se juega:** 3 a 5 misiles en abanico con el mismo daño total, sin el azar entre tres armas.
  - **Cotejo:** se desvía del datapack, que lanza un disparo y elige arma al azar. Lo decide el usuario. Un solo misil con modelo propio no cambia el juego.
- **Ajuste del investigador (envío 5):** recuperar la espera. Si se quieren las tres armas, mejor elegirla que al azar; la energía azul claro coincide con el anime.
- **Ajuste del investigador (envío 6):** misil gordo de punta redonda, cuatro veces más largo que ancho, sin aletas, mitad delantera clara y trasera oscura. Unas 8 cajas. Baja.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: `rinnegan/activate`.
- **Decisión del usuario:** espera, aprobada; varios misiles en abanico con el mismo daño total, aprobado. **Distinto del datapack**, que lanza uno y elige arma al azar.
- **Ticket:** DJT-351 ✅; DJT-359 (misil) ✅; DJT-362 ✅; DJT-511 y DJT-522 ✅

### RS1 · Amenominaka (`amenominaka_*`) — Rinne-Sharingan

- **Ficheros:** `AmenominakaAbility` · `rinne_sharingan/amenominaka/`
- **Qué hace hoy:** te lleva a ti y a los jugadores a 10 bloques a otra dimensión, o de vuelta.

| | Mod | Datapack |
|---|---|---|
| Chakra | 8000 | 8000 |
| Espera | 100 ticks | 100 |
| Radio | 10 | 10 |
| Llegada al End | **tus coordenadas** | **siempre (0, 68, 0)** |

- **Se ve hoy:** partículas de portal al salir. Al llegar, el ojo de la frente llena un segundo la pantalla de todos los arrastrados, también la de quien lanza (DJT-397).
- **Se oye hoy:** Sonido específico de la técnica (de ProfTechnic).
- **Desvío en cómo se ve:** el original no dibuja nada.
- **Desvío en cómo se juega:** **probable fallo grave en el End**, ver §2. En el Nether busca suelo firme a 15 bloques (DJT-367); el original usaba tus coordenadas y podías salir dentro de roca.
- **Piezas:** Existe + C1; C4 opcional.
- **Propuesta del investigador — cómo se ve:** (ficha 3.59) no hay portal: cambia el mundo. Se abre el tercer ojo en la frente; un círculo de ondas rojas marca los 10 bloques 1 segundo; el ojo rojo llena la pantalla de **todos** los arrastrados (P3), con un tinte según el destino. Desde fuera, desaparecen con una onda de polvo. Media si P3 existe.
  - **Cotejo:** el ojo en pantalla es C4. El círculo, C1 o partículas.
- **Propuesta del investigador — cómo se juega:** que cada uno conserve su posición respecto a los demás; buscar suelo seguro. El segundo de aviso permite escapar.
  - **Cotejo:** confirma por su cuenta el problema del End (§2). El datapack junta a todos en el mismo punto y viaja al instante: posición relativa y aviso son desvíos. El suelo seguro lo recomiendo, sobre todo en el Nether.
- **Ajuste del investigador (envío 5):** en el End, volver a (0, 68, 0) como el datapack. Buscar suelo seguro solo en el Nether y el Overworld.
- **Arte de ProfTechnic en uso, por sustituir:** ninguno; el ojo ya es propio. Sonido: `rinne_sharingan/amenominaka`.
- **Decisión del usuario:** llegada fija al End y sitio seguro en el Nether, aprobadas. El ojo en pantalla, aprobado y hecho. Lo demás, pendiente.
- **Ticket:** DJT-350 ✅, DJT-367 ✅, DJT-397 ✅

## 8. Lo que falta por portar

Comprobado: no hay ninguna en el código. `black_receiver` existe en el datapack. `six_paths` no es una técnica: es la carpeta de los seis caminos.

### F1 · Camino Humano

- **Ficheros del datapack:** `rinnegan/six_paths/human`
- **Qué hace y números:** 1500 de chakra, espera 1200 + 50 común. **192 de daño** a todos a 6 bloques: mata a casi cualquiera. Exige que haya alguien.
- **Qué se ve y se oye en el datapack:** el sonido del Rinnegan; ningún dibujo.
- **Piezas:** C3 para mostrar el alma saliendo.
- **Propuesta del investigador — cómo se ve:** una mano en la cabeza y un alma morada translúcida que sale del cuerpo. Media.
- **Propuesta del investigador — cómo se juega:** a **uno** y tocándolo. **Cotejo:** el datapack daña a todos a 6 bloques.
- **Qué hace hoy (DJT-514):** a 3 bloques, a quien miras. 192 de daño; a los no-muertos los cura, como en el datapack. Sin nadie, o con alguien en creativo, no cobra. Se ven jirones violetas que salen del cuerpo y se encogen hasta la mano.
- **Decisión del usuario:** portarlo, tocando a **uno solo**. **Distinto del datapack**, que daña a todos a 6 bloques.
- **Ticket:** DJT-514 ✅

### F2 · Camino Animal

- **Ficheros del datapack:** `rinnegan/six_paths/animal`
- **Qué hace y números:** 300 de chakra, espera 600 + 40 común. Invoca un lobo domado; solo uno a la vez.
- **Qué se ve y se oye en el datapack:** el sonido del Rinnegan; ningún dibujo.
- **Piezas:** Existe (lobo de Minecraft). Un animal propio sería entidad nueva.
- **Propuesta del investigador — cómo se ve:** bestias gigantes con Rinnegan y varas clavadas. Alta.
- **Propuesta del investigador — cómo se juega:** invocar esas bestias en vez de un lobo. **Cotejo:** exige criaturas nuevas.
- **Qué hace hoy (DJT-513):** invoca un lobo domado, entre humo blanco. Si ya hay uno invocado a 10 bloques o menos, sea de quien sea, no se lanza ni cobra, como en el datapack.
- **Decisión del usuario:** con el lobo, como en el datapack.
- **Ticket:** DJT-513 ✅

### F3 · Camino Naraka

- **Ficheros del datapack:** `rinnegan/six_paths/naraka`
- **Qué hace y números:** 900 de chakra, espera 1200 + 60 común. Curación completa.
- **Qué se ve y se oye en el datapack:** el sonido del Rinnegan; ningún dibujo.
- **Piezas:** Existe + C1.
- **Propuesta del investigador — cómo se ve:** el Rey del Infierno: una cabeza enorme sale del suelo con llamas moradas y restaura al que entra. Media o alta. No urgente.
- **Propuesta del investigador — cómo se juega:** ningún cambio propuesto.
- **Qué hace hoy (DJT-515):** quita la fatiga del ojo y la de las Ocho Puertas, borra los efectos malos de la lista del datapack y cura 40 de vida en 2 segundos. El Rey del Infierno sale del suelo delante de ti, abre la boca, saca una lengua morada que acaba en dos brazos (DJT-519), te restaura, la recoge y se hunde. Es un dibujo: no se choca con él.
- **Decisión del usuario:** portarlo.
- **Ticket:** DJT-515 y DJT-519 ✅

### F4 · Receptor negro

- **Ficheros del datapack:** `rinnegan/black_receiver/`, `throwing/move`
- **Qué hace y números:** 90 de chakra, espera 90 + 20 común. Lanza una barra a 0.8 por tick, 120 ticks como mucho, 6 de daño a los que estén a 3 bloques.
- **Qué se ve y se oye en el datapack:** una barra negra en 3D; tridente grave que solo oye quien lanza.
- **Piezas:** Existe: parecido a los kunais. Falta el modelo, propio.
- **Propuesta del investigador — cómo se ve:** vara negra mate que sale de la palma y se clava. Modelo **propio** y muy sencillo. Baja: el investigador la portaría la primera.
- **Propuesta del investigador — cómo se juega:** que quede clavada unos segundos frenando el uso de chakra. **Cotejo:** lanzarla es del datapack; frenar el chakra es un añadido.
- **Ajuste del investigador (envío 6):** vara negra mate, 3 o 4 cajas. Baja.
- **Qué hace hoy (DJT-512, DJT-518 y DJT-521):** lanza una hoja negra y plana, con la punta en bisel y unos dos bloques de largo. Sale de la mano hacia el punto de la mira, con una estela oscura fina. Hiere con 6, una sola vez, a cada uno que **toca** (con 0,3 de margen y sin pared por medio), lo cruza y se clava 6 segundos en el primer bloque.
- **Decisión del usuario:** portarlo; hiere solo a quien toca. **Distinto del datapack**, que hiere a todos a 3 bloques, también tras una pared. Frenar el chakra no está aprobado.
- **Ticket:** DJT-512, DJT-518 y DJT-521 ✅

### F5 · Chibaku Tensei de los Seis Caminos

- **Ficheros del datapack:** `rinnegan/chibaku_tensei/six_paths/`
- **Qué hace y números:** 900 de chakra, espera 600 + 60 común. Sustituye al normal en ese modo sabio: bola de 13×13×13 a 40 bloques y 24 de daño.
- **Qué se ve y se oye en el datapack:** bola de roca y 1400 partículas al romperse.
- **Piezas:** Igual que R4. Hacerla con ella.
- **Propuesta del investigador — cómo se ve:** el mismo efecto de R4, más grande y sin arte nuevo. Hacerla con R4.
- **Propuesta del investigador — cómo se juega:** como el datapack.
- **Ajuste del investigador (envío 6):** como R4, con las mismas losas.
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### F6 · Estatua Demoníaca (Gedō)

- **Ficheros del datapack:** `jinchuriki/ten_tails/statue/`
- **Qué hace y números:** exige 1000 de chakra y te deja en 1 (o en la mitad, según el clan). Es el camino para revivir al Diez Colas.
- **Qué se ve y se oye en el datapack:** estatua en 3D, nubes y rugido de dragón.
- **Piezas:** Es del sistema de bestias, cuyo arte está pendiente. Propongo dejarla fuera de este chat.
- **Propuesta del investigador — cómo se ve:** no la ha investigado. De acuerdo en dejarla fuera de este chat.
- **Propuesta del investigador — cómo se juega:** ninguna.
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### F7 · Sustitución de origami (Rinnegan variante 2)

- **Ficheros del datapack:** `rinnegan/origami_replacement/`
- **Qué hace y números:** 30 de chakra, espera 600. Te lleva a tu cama, o a un sitio al azar entre 50 y 100 bloques.
- **Qué se ve y se oye en el datapack:** 10 grullas de papel que caen en 3D; sonido del Rinnegan.
- **Piezas:** C1. Exige antes la variante del ojo.
- **Propuesta del investigador — cómo se ve:** diez grullas **rojas** brillantes que bajan flotando. Modelo **propio**. Es de Urashiki.
- **Propuesta del investigador — cómo se juega:** que salte al **recibir un golpe**. **Cotejo:** en el datapack se lanza a mano y te lleva a la cama o a un sitio al azar.
- **Ajuste del investigador (envío 6):** papel rojo translúcido y encendido, dobleces rosa claro, unas 7 cajas. Baja.
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### F8 · Gyokko (Rinnegan variante 3)

- **Ficheros del datapack:** `rinnegan/gyokko/`
- **Qué hace y números:** 600 de chakra, espera 100 + 40 común. Bola lenta (1.2 por tick) con 24 de daño repetido a 5 bloques.
- **Qué se ve y se oye en el datapack:** partículas rosas y azules; sin sonido propio.
- **Piezas:** C1 y C2. Exige la variante del ojo.
- **Propuesta del investigador — cómo se ve:** sin equivalente encontrado en la obra: la dejaría fuera.
- **Propuesta del investigador — cómo se juega:** ningún cambio propuesto.
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### F9 · Inukai Takeru no Mikoto (Rinnegan variante 4)

- **Ficheros del datapack:** `rinnegan/inukaitakerunomikoto/`
- **Qué hace y números:** 1800 de chakra, espera 300. Atrapa a los que haya en línea dentro de una estructura de 31×13×11 durante 200 ticks; 24 de daño al acabar.
- **Qué se ve y se oye en el datapack:** estructura de roca (4 orientaciones) y polvo; sonido del Rinnegan.
- **Piezas:** C6. Exige la variante del ojo. **Vacía a aire** la zona al terminar: no copiar eso.
- **Propuesta del investigador — cómo se ve:** cabezas de perro de cuello largo que salen del suelo. Es de Momoshiki. Alta.
- **Propuesta del investigador — cómo se juega:** ningún cambio propuesto.
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### F10 · Bakuhatsu (ojo del autor)

- **Ficheros del datapack:** `sharingan/mangekyo/custom/proftechnic/bakuhatsu`
- **Qué hace y números:** 100 de chakra al acertar, 14 de fatiga, espera 120. Explosión donde miras, a 10 bloques por tick.
- **Qué se ve y se oye en el datapack:** solo la explosión; sonido del Mangekyō.
- **Piezas:** Ninguna: descartada. Es un personaje propio del autor del datapack, no de Naruto.
- **Propuesta del investigador — cómo se ve:** invención del autor del datapack: la dejaría fuera.
- **Propuesta del investigador — cómo se juega:** ningún cambio propuesto.
- **Decisión del usuario:** **descartada**, confirmado por el usuario.
- **Ticket:** ninguno

### F11 · Yatagarasu (ojo del autor)

- **Ficheros del datapack:** `sharingan/mangekyo/custom/proftechnic/yatagarasu`
- **Qué hace y números:** 400 de chakra, 35 de fatiga, espera 300 y 1200 propia. Sol lento que explota a su paso, quema y daña 6 repetido a 8 bloques.
- **Qué se ve y se oye en el datapack:** nube naranja grande; sonido del Mangekyō.
- **Piezas:** Ninguna: descartada.
- **Propuesta del investigador — cómo se ve:** invención del autor del datapack: la dejaría fuera.
- **Propuesta del investigador — cómo se juega:** ningún cambio propuesto.
- **Decisión del usuario:** **descartada**, confirmado por el usuario.
- **Ticket:** ninguno

También falta la **página de Mangekyō del Rinne-Sharingan** (`rinne_sharingan/ms_abilities`): permite usar las técnicas del
Mangekyō que tú despertaste. No necesita arte propio.

## 9. Orden de trabajo

Une el orden del investigador con los fallos encontrados aquí.

| Tanda | Qué | Fichas | Código compartido | Dificultad |
|---|---|---|---|---|
| **0. Fallos** ✅ | Salto al End; esperas del Rinnegan; límite del Susanoo; Control de llama borra lo que no debe; Tsukuyomi y Bansho Ten'in cobran sin objetivo; Amaterasu atraviesa al enemigo | RS1, R1-R6, M12, M2, M3, M1 | No | Baja |
| **1. Mejoras sin modelos** ✅ | Polvo, líneas y parpadeos con partículas; cambiar las bolas de nieve por partículas de Minecraft hasta que haya modelo; color del Susanoo por personaje; letras rojas al copiar | R1, R2, R3, M12, S2 y las 7 bolas de nieve | P6 solo para el destello | Baja |
| **2. Modelos propios pequeños** ✅ | Misil, hojas de metal, meteorito y columna de luz. Receptor negro, si se porta | R6, M10, M6, M9, F4 | C1 | Media |
| **3. Llama negra** | P1 | M1, M2, M7 | C1, C2, C3 | Media-alta |
| **4. Remolino** | P2: agujero y cintas | M4, M5 (M11 ya está) | C1 | Media |
| **5. Ojos propios** ✅ | Redibujar 23 ojos. Los sonidos, en otra etapa. Antes de la 6, que enseña ojos en pantalla | todas | No | Media: poca dificultad, mucha cantidad |
| **6. Efectos en pantalla** | P3 | M3, S1, M8, M9, RS1 | C4 | Alta la primera vez |
| **7. Burbuja** ✅ | P5 | R1, R5 | C1, dibujo translúcido, absorción | Media-alta |
| **8. Chibaku Tensei** ✅ | Bola de roca propia, por fotogramas | R4, F5 | C1 | Alta |
| **9. Susanoo, primera parte** | Costillas y esqueleto comunes, teñidos por personaje. | M12 | C1, dibujo translúcido | Media |
| **10. Susanoo, resto** | Humanoide y armadura de Itachi y Sasuke, después Madara y los demás; el completo, al final | M12 | C1, dibujo translúcido | **Alta, y mucha cantidad** |

La antigua tanda 1 («Arte que ya existe») desaparece por la norma del usuario. El Susanoo va al final por
decisión del usuario, partido en dos: primero las costillas y el esqueleto, que sirven para los ocho Mangekyō. Mientras tanto lleva solo
su color (tanda 1). El investigador coincide en este orden; solo no incluía la 5 (ojos).

### Tanda corta (DJT-510 a DJT-523) ✅ (2026-12-25)

Va después de Chibaku Tensei y antes del Susanoo.

1. **Receptor negro:** portarlo.
2. **Camino Naraka:** portarlo.
3. **Camino Humano:** portarlo, pero tocando a uno solo, no a todos a 6 bloques.
4. **Camino Animal:** con el lobo, como en el datapack.
5. **Visión de chakra:** que el contorno solo lo vea quien lleva el ojo, y añadir la visión nocturna.
6. **Camino Asura:** 3 a 5 misiles en abanico, con el mismo daño total.
7. **Chakra Blades:** a la velocidad del datapack.
8. **Susanoo de Obito, Fugaku y Shin:** se queda como está.

Fuera por ahora: Origami, Gyokko e Inukai Takeru; la Estatua Demoníaca, con las bestias. Los sonidos, en otra etapa.

### Decisiones tomadas por el usuario (2026-12-23)

1. Empezar por la tanda 0 y seguir con la 1.
2. Susanoo con 6 niveles, quitando como mucho el 80 % del daño.
3. Bansho Ten'in, Chibaku Tensei, Preta y Amaterasu se juegan como en el datapack; Amaterasu, con menos daño.
4. El Susanoo en 3D, al final. Ahora, solo el color de cada personaje.
5. Bakuhatsu y Yatagarasu, descartados.
6. De ProfTechnic se quita solo el arte. La forma de jugar se queda, y los sonidos también, hasta otra etapa.

### Decisiones que faltan

1. Cuánto daño hace Amaterasu (antes de aplicarlo).
2. ~~Si los genjutsus (S1, M3) exigen mirar a la víctima.~~ Sí; ella no tiene que mirar.
3. ~~Si Obito, Fugaku y Shin conservan el Susanoo, y si el humanoide va antes que la armadura.~~ Sí a las dos. El orden del datapack es el contrario: **decisión del usuario**.
4. ~~Si se quieren efectos en la pantalla del que los sufre, reducibles en opciones.~~ Sí: completo, reducido o apagado (DJT-388).
5. Si Control de llama gana la barrera de picos (habilidad nueva).
6. ~~Qué se porta de §8.~~ F1 a F4 (tanda corta); F5, después.
7. ~~Si Amaterasu y Tsukuyomi recuperan su espera (5 y 30 segundos).~~ Sí (DJT-366). La de Tsukuyomi solo
   frena a Tsukuyomi: **decisión del usuario, distinta del datapack**, donde frena a casi todo el Mangekyō.
8. ~~Si Amenominaka busca un sitio seguro al llegar al Nether.~~ Sí (DJT-367). La vuelta al Overworld sigue usando tus coordenadas.
9. ~~Si el Susanoo se apaga al quitarse el ojo, como en el datapack.~~ Sí (DJT-368). También con un Sharingan normal: **decisión del usuario, distinta del datapack**.

## 10. Registro de propuestas y decisiones

| Fecha | Quién | Ficha | Qué |
|---|---|---|---|
| 2026-12-23 | — | todas | Inventario inicial |
| 2026-12-23 | Investigador | S1, S2, P1-P6 | Envío 1 de 4: hallazgos comunes, piezas y Sharingan. Registrado y cotejado; sin decisión del usuario |
| 2026-12-23 | Investigador | M1-M12 | Envío 2 de 4: Mangekyō. Registrado y cotejado; sin decisión del usuario |
| 2026-12-23 | Investigador | R1-R6, F1-F11 | Envío 3 de 4: Rinnegan y lo no portado. Registrado y cotejado |
| 2026-12-23 | Investigador | RS1, orden | Envío 4 de 4: Rinne-Sharingan y orden. Registrado y cotejado. Todo sin decisión del usuario |
| 2026-12-23 | Investigador | M1-M12, R1-R6, RS1, S3, F5, F6 | Envío 5: correcciones y ajustes. Registrado; sin decisión del usuario |
| 2026-12-23 | Usuario, transmitido por el hub | todas | **Norma: no se reutiliza arte de ProfTechnic.** Retirados sus modelos de las propuestas, marcado lo suyo que ya usa el mod y rehecho el orden de §9 |
| 2026-12-23 | Hub | F10, F11 | Descartadas a propuesta nuestra; falta que el usuario lo confirme |
| 2026-12-23 | Investigador | M6, M10, M12, R4, R6, F4, F5, F7, orden | Envío 6: modelos desde cero, Susanoo reescrito y orden nuevo. Registrado y cotejado; sin decisión del usuario |
| 2026-12-23 | Usuario, transmitido por el hub | todas | «sí a todo, solo quita el arte, los sonidos dejalos por el momento esos seran para otra etapa». Ver §9 |
| 2026-12-24 | Investigador | M12, orden | Los sonidos se quedan por ahora y el Susanoo en 3D pasa al final. No copiar las estructuras de bloques es criterio suyo, no norma del usuario |
| 2026-12-24 | Usuario, transmitido por el hub | tanda 0 | Probada en el juego: «ya lo probe me gusta». Paso a la tanda 1 |
| 2026-12-24 | Usuario, transmitido por el hub | tanda 1 | «vi las priebas asi que pasa al siguiente punto». Ha visto las fotos, no la ha probado en partida. Paso a los borradores de la tanda 2 |
| 2026-12-24 | Investigador | M6, M9, M10, M11, R6 | Corrige las hojas de Shin (sin mango, dos puntas y agujeros) y propone las columnas fijas sobre la víctima. Aplicado en los borradores |
| 2026-12-24 | Usuario, transmitido por el hub | M1, M3, M12, RS1 | «sí, haz las tres»: esperas de Amaterasu y Tsukuyomi (DJT-366), sitio seguro en el Nether (DJT-367) y Susanoo que se apaga sin su ojo (DJT-368) |
| 2026-12-24 | Usuario, transmitido por el hub | M6, M9, M10, M11, R6 | «sí a todo, retoca las hojas de Shin». Visto bueno **por fotos** al meteorito, al misil, a las columnas y a Phase Shift. Falta probarlos en partida: siguen sin cerrar |
| 2026-12-24 | Usuario, transmitido por el hub | tanda 2, M1, M3, M12, RS1 | «ya los probé, sí a todo». Probado en partida, en NeoForge, sobre `ebfec23`. Cierra DJT-361 a DJT-368 |
| 2026-12-24 | Investigador | M1, M2, M7 | Respuesta para la tanda 3. Amaterasu, pegada y en manchas; al apagarse mengua en su sitio con vapor blanco; Hinokagutsuchi, esfera de trazos cortos. Corrige dos cosas suyas: que las llamas vuelvan al ojo era idea propia, y la bola del anime recubre la esfera de Asura. Comparten lengua Amaterasu, el apagado y el rastro; la bola lleva textura propia. Sin decisión del usuario |
| 2026-12-24 | Usuario, transmitido por el hub | M1, M2, M7 | «sí a todo, con 1 de daño por segundo». Aprueba la propuesta de la tanda 3: DJT-369 a DJT-372. Los modelos son borradores hasta que los vea |
| 2026-12-24 | Usuario, transmitido por el hub | M1, M7 | «sí a todo, y ábreme el minecraft para probarlo»: quien arde no se cura con la comida (DJT-373) |
| 2026-12-24 | Usuario, transmitido por el hub | M1, M2, M7 | Probado en partida, en NeoForge, sobre `aa2a4d6`: «se podria que el fuego que deje sea negro? […] fuera de eso todo me gusto». Cierra DJT-369 a DJT-372 y abre DJT-374 |
| 2026-12-24 | Usuario, transmitido por el hub | M1, M7 | Vistas las fotos del fuego negro: «sí a las dos». Llamas negras sobre quien se queme con él (DJT-376) y el Susanoo sigue frenando el Amaterasu. El ghast se queda como está |
| 2026-12-24 | Usuario, transmitido por el hub | M1, M7 | «ya lo probé, me gusta el fuego negro». Probado en partida, en NeoForge, sobre `6946b7b`. Cierra DJT-374. DJT-373 y DJT-375 se cierran por las pruebas automáticas: **no consta** que el usuario los probara en persona. DJT-376 sigue abierto |
| 2026-12-24 | Investigador | M4, M5, M11 | Respuesta para la tanda 4: Kamui es un agujero negro pequeño con pocos hilos y cintas, no un disco; Phase Shift se queda como está. Sin decisión del usuario |
| 2026-12-24 | Usuario, transmitido por el hub | M4, M5, M11 | «sí a todo» a la propuesta de la tanda 4: aspecto de Kamui, marcar y volver por separado, marca que se guarda y ven ciertos ojos a 8 bloques, mandar a otra dimensión, Phase Shift en 20 bloques. Abre DJT-377 a DJT-380 |
| 2026-12-24 | Usuario, transmitido por el hub | M4, M5 | «sí, déjalo así con la trampa incluida»: quien vuelve llega al sitio seguro más cercano (15 bloques) o no viaja ni paga, distinto del datapack; Kamui a otros va al punto exacto, aunque haya lava o piedra, como en el datapack |
| 2026-12-24 | Usuario, transmitido por el hub | M1, M4, M5, M7 | «ya los probé, sí a todo». Probado en partida, en NeoForge, sobre `e4fd8b1`: nada naranja al entrar en el fuego negro, el aspecto de Kamui, y marcar y volver. Cierra DJT-376 a DJT-380. Vistos por el usuario antes de la prueba: la marca solo se ve con su dueño conectado, y al dragón no se le saca del End |
| 2026-12-24 | Usuario, transmitido por el hub | ojos | «sí a todo, con el estilo B el estilo del rinnegan me gusta asi». Aprueba la tanda 5: 24 ojos propios, con el Rinnegan tal como estaba en la muestra, y fuera el dibujo del Naka. DJT-381 a DJT-385, borradores hasta que los vea |
| 2026-12-24 | Usuario | ojos | «sí a todo, no es necesario probarlos». Da por buenos los 24 dibujos, el arreglo del parpadeo (DJT-386) y las muescas más grandes (DJT-387). Cierra la tanda 5 sin prueba suya en partida |
| 2026-12-24 | Investigador | S1, M3, M8, M9, RS1 | Respuesta para la tanda 6. Genjutsu, bordes azul verdoso y no rojos; Tsukuyomi, gris y no negativo; Kotoamatsukami, nada en pantalla; Beams of Light, luz desde arriba; Amenominaka, el ojo de la frente. Como mucho tres destellos por segundo (WCAG 2.3.1) y evitar el rojo muy vivo. Sin decisión del usuario |
| 2026-12-24 | Usuario, transmitido por el hub | S1, M3, M8, M9, RS1 | «si a todo» a los seis puntos de la tanda 6: los efectos como en los bocetos; Genjutsu y Tsukuyomi exigen mirar a la víctima; Tsukuyomi paraliza del todo 5 segundos y no ciega a jugadores; Kotoamatsukami tampoco; tres tomoe sobre la víctima; el Genjutsu pide 3 tomoe. Que Tsukuyomi y Kotoamatsukami no cieguen a jugadores es **distinto del datapack** |
| 2026-12-24 | Usuario, transmitido por el hub | M3 | «sí a todo»: aprueba Tsukuyomi por las fotos. En los 5 segundos la víctima no puede hacer nada con las manos ni con sus técnicas (DJT-391) y la leche no la libera (DJT-392) |
| 2026-12-24 | Usuario, transmitido por el hub | S1, M3, M8, M9, RS1 | «ya los probé, sí a todo». Probado en partida, en NeoForge, sobre `e43347f`: se aplicó los cinco efectos como víctima. **No consta** que lanzara el Genjutsu ni Amenominaka. Cierra DJT-388 a DJT-399. Encontró que Beams of Light le hacía saltar cientos de bloques: DJT-500 |
| 2026-12-24 | Usuario, transmitido por el hub | R1, R5 | «si apruebo todo» a los nueve puntos de la tanda 7, con la recomendación en cada uno. Abre DJT-501 a DJT-505. Los desvíos del datapack están en las fichas R1 y R5 |
| 2026-12-24 | Usuario, transmitido por el hub | R1, R5 | «sí, haz el cambio del borde, ya se hace el cráter» y después «sí a todo, empieza la propuesta de Chibaku Tensei». Confirma el cráter en partida y aprueba la tanda 7. Cierra DJT-501 a DJT-505. **No consta** qué probó de la versión normal, de Preta ni de los sonidos |
| 2026-12-24 | Investigador | R4 | Respuesta para la tanda 8: la esfera no acaba sola, la rompe la víctima desde dentro; mientras sube aún pelea; el terreno se arranca en bloques grandes; halo amarillo por detrás. Sin decisión del usuario |
| 2026-12-24 | Chat de los ojos | R4 | Propuesta de la tanda 8 en la ficha R4, con once decisiones. **Pendiente** del usuario |
| 2026-12-24 | Usuario, transmitido por el hub | R4 | «si los apruebo» a las once decisiones de la tanda 8 con lo recomendado (6: solo parece que se rompe el terreno; 11: la de los Seis Caminos, después), más dos cambios en la bola: losas desiguales con juntas finas, y rendijas más estrechas. Abre DJT-506 a DJT-509 |
| 2026-12-24 | Usuario, transmitido por el hub | F1 a F4, S3, R6, M10, M12 | Aprobada una tanda corta para después de Chibaku. Orden: Chibaku, tanda corta y, al final, Susanoo. Ver §9 |
| 2026-12-24 | Usuario | R4 | «ya lo probé, empieza la tanda corta». Probado en partida. Cierra DJT-506 a DJT-509 y abre DJT-510 a DJT-517 |
| 2026-12-24 | Investigador | F1, F3, F4 | El Rey del Infierno, descrito para hacerlo desde cero; el alma son jirones violetas hasta la mano, no una figura de persona |
| 2026-12-24 | Usuario, transmitido por el hub | S3, F3, F4 | «sí a las tres»: receptor plano, lengua con brazos en el Rey y visión nocturna en el Byakugan, el Ketsuryugan y el Tenseigan (DJT-518 a DJT-520) |
| 2026-12-24 | Usuario, transmitido por el hub | F4, R6 | «sí a los cinco cambios»: el receptor hiere solo a quien toca, sale de la mano y es algo mayor; los misiles de Asura, más lentos, más grandes y separados, con estallidos menores que hieren a 2 bloques, 8 como mucho por persona (DJT-521 y DJT-522) |
| 2026-12-25 | Usuario, transmitido por el hub | F1 a F4, S3, R6, M10 | Vistos los vídeos y las fotos: «sí a todo, y súbelo a github». Cierra DJT-510 a DJT-522; vale también que estallen los misiles de Asura que pasan a 2 bloques de alguien a quien ya dio otro. Chakra Blades corta a 2 bloques en vez de a 5 (DJT-523) |
| 2026-12-25 | Este chat | M12 | Propuesta del Susanoo en 3D, primera parte (costillas y esqueleto), con seis hojas de bocetos y doce decisiones. Sin código ni modelos; espera al usuario |
| 2026-12-25 | Usuario, transmitido por el hub | M12 | Vistos los bocetos: «So a todo con los huesos más tenues» (sí a todo). Aprueba las doce decisiones; los huesos, más tenues en primera persona. Empieza DJT-524 |
| 2026-12-25 | Este chat | M12 | DJT-524: costillas en 3D, con encender y apagar. Dos cambios sobre lo escrito: morir lo apaga, como en el datapack, y al cambiar de dimensión sigue puesto. Falta que lo vea el usuario |
| 2026-12-25 | Usuario, transmitido por el hub | M12 | Vistos los vídeos y las fotos: «sí a todo, y súbelo a github». Cierra DJT-524, con sus dos cambios: morir lo apaga y al cambiar de dimensión sigue puesto. En primera persona, un poco más visibles arriba y a los lados; abajo, igual. Empieza DJT-525, el esqueleto |
| 2026-12-25 | Chat de habilidades oculares | M12 | DJT-525: esqueleto en 3D, subida de etapa en 1 segundo, primera persona más visible y orden humanoide-armadura. Probado en NeoForge y Fabric, con dos jugadores, nadando y planeando. Falta que lo vea el usuario |
| 2026-12-25 | Usuario, transmitido por el hub | M12 | Vistos los vídeos y las fotos del esqueleto: «sí a todo, y súbelo a github». Cierra DJT-525. Retoque de las manos: dedos separados y con borde, para que no parezcan un guante. Siguen DJT-526 (movimientos) y DJT-527 (rendimiento) |
| 2026-12-25 | Chat de habilidades oculares | M12 | DJT-526: movimientos del Susanoo, como en la propuesta. Probado en NeoForge y Fabric. Falta que lo vea el usuario |
| 2026-12-25 | Chat de habilidades oculares | M12 | DJT-527: el Susanoo ya formado se guarda en la tarjeta gráfica, sin cambiar lo que se ve. Diez esqueletos a la vez: de -87 % a -8 % de fotogramas por segundo en NeoForge y de -85 % a -8 % en Fabric. El propio, en primera persona: de -43 % y -41 % a menos de un 2 %. Límites comprobados: llamas hasta 32 bloques y en los ocho más cercanos; nada a más de 96 |
| 2026-12-25 | Usuario, transmitido por el hub | M12 | Vistos los vídeos de los movimientos, las fotos de los diez y los números: «si lo apruebo continua». Cierra DJT-526 y DJT-527, y con ellos la primera parte del Susanoo |
| 2026-12-25 | Chat de habilidades oculares | M12 | Propuesta de la segunda parte, tanda A: humanoide y armadura de Itachi y Sasuke. Sin aprobar |
| 2026-12-25 | Usuario, transmitido por el hub | M12 | «apruebo»: arreglar primero el tirón al formarse y rehacer después los bocetos con guerreros originales basados en la mitología japonesa, con esos tamaños y movimientos |
| 2026-12-25 | Chat de habilidades oculares | M12 | DJT-528: diez formándose a la vez pasan de -91 % a -9,8 % en el peor caso (etapa 6, NeoForge) |
| 2026-12-25 | Chat de habilidades oculares | M12 | Propuesta nueva de la tanda A con dos guardianes propios, Tomori y Narukaze. Sustituye a la anterior. Diseño sin aprobar |
| 2026-12-25 | Usuario, transmitido por el hub | M12 | Cancela Tomori y Narukaze: no le gustan los diseños. Los modelos del Susanoo los hace él; aquí se adaptan al mod |
| 2026-12-25 | Usuario | M12 | Entrega `susanoo_itachi.bbmodel` y confirma, por el hub, que es el nivel 3 de Itachi. También entrega el nivel 4 (`susanoo_blindado_armas`), que va en otro ticket. Los niveles 5 y 6, al final |
| 2026-12-25 | Chat de habilidades oculares | M12 | DJT-529: el nivel 3 de Itachi, con los 502 cubos del usuario. Diez a la vez, en el peor caso: -8,6 % en NeoForge y -9,2 % en Fabric. Falta que lo vea el usuario |
| 2026-12-25 | Chat de habilidades oculares | M12 | DJT-530: el nivel 4 de Itachi, con los 1064 cubos del usuario y las cuatro texturas en una sola. Diez a la vez, pasando del 3 al 4: -7,2 % en NeoForge y -8,5 % en Fabric. Falta que lo vea el usuario |
| 2026-12-25 | Usuario, transmitido por el hub | M12 | Todas las fases del Susanoo de Itachi, del rojo anaranjado de su nivel 4. Hecho en DJT-531; falta su visto bueno con la foto |
| 2026-12-25 | Usuario, transmitido por el hub | M12 | Avivar el rojo de las fases 1 y 2, y aclarar la parte de abajo de la 3 y la 4 para ver al jugador (DJT-532). Después, `susanoo_morado` como nivel 3 de Sasuke |
| 2026-12-25 | Chat de habilidades oculares | M12 | DJT-533: el nivel 3 de Sasuke, con los 896 cubos del usuario. Diez a la vez, en el peor caso: -8,4 % en NeoForge y -8,1 % en Fabric. Visto bueno del usuario |
| 2026-12-25 | Chat de habilidades oculares | M12 | DJT-534: el nivel 4 de Sasuke, con los 1328 cubos del usuario: arco de pie y escudo al agacharse, solo como dibujo. Diez a la vez, en el peor caso: -9,4 % en NeoForge y -8,9 % en Fabric. Falta que lo vea el usuario |
| 2026-12-25 | Chat de habilidades oculares | M12 | DJT-535: el nivel 3 de Madara, con los 1062 cubos del usuario. Diez a la vez, en el peor caso: -9,4 % en NeoForge y -9,9 % en Fabric. Visto bueno del usuario |
| 2026-12-25 | Chat de habilidades oculares | M12 | DJT-536: el nivel 4 de Madara, con la v2 del usuario: 1316 cubos, menos 56 traseros de la túnica que aprobó quitar. Diez a la vez, en el peor caso: -5,8 % en NeoForge y -9,3 % en Fabric. Visto bueno del usuario |
| 2026-12-25 | Chat de habilidades oculares | M12 | DJT-537: nadando, visto desde detrás, ya no se ve un hueco rectangular junto al jugador. Afectaba a cinco de los seis modelos |
| 2026-12-25 | Chat de habilidades oculares | M12 | DJT-538: el nivel 3 de Shisui, con el modelo del usuario en una copia de 1083 cubos (de 1808) que él aprobó. Diez a la vez, en el peor caso: -9,7 % en NeoForge y -9,1 % en Fabric. Falta que lo vea el usuario |
| 2026-12-26 | Chat de habilidades oculares | M12 | DJT-539: el Susanoo propio se aclara con la cámara detrás, por ahora en Shisui 3 y Madara 4, como aprobó el usuario. No cambia el coste |
