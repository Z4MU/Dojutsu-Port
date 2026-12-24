# Habilidades oculares: Sharingan, Mangekyō, Rinnegan y Rinne-Sharingan

> Inventario del 2026-12-23, rama `arte-ojos`. Tickets reservados: DJT-350 a DJT-389. **Ningún cambio está aprobado.**
> El datapack es la fuente de verdad del comportamiento. Las propuestas del investigador hablan de cómo se ve en Naruto.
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
3. **El resource pack original ya trae modelos aprovechables**: el meteorito (`meteor`, 480 cubos), el misil de Asura
   (`weapons/missile`), el receptor negro (`weapons/black_receiver`), las grullas (`orizuru`), la estatua
   (`demonic_statue_*`) y los Susanoo. El datapack no usa `meteor` para el Tengai Shinsei: allí solo hay partículas.

### Cómo se juega

4. **Ninguna técnica del Rinnegan tiene espera** en el mod. En el datapack todas la tienen, y además comparten una pausa.
5. **El Mangekyō comparte una sola espera** entre sus técnicas en el datapack. En el mod cada una lleva la suya (solo las
   dos de Kamui comparten).
6. **Varias son otra técnica distinta**: Amaterasu, Beams of Light, Bansho Ten'in, Chibaku Tensei, Preta y Asura.
7. **Amaterasu, Tsukuyomi, Bansho Ten'in, Chibaku Tensei y Control de llama cobran aunque fallen.** En el datapack solo
   cobran si aciertan.
8. **Susanoo de nivel 5 y 6 hace invulnerable**: Resistencia V quita el 100 % del daño normal. El datapack lo limita al nivel 3 (60 %).
9. **Amenominaka al End usa tus coordenadas.** El datapack te lleva siempre a (0, 68, 0). En el mod, lejos del centro,
   caerías al vacío. Parece un **fallo**, no una decisión.
10. **Control de llama borra cosas que no debe.** Quita toda ancla propia a 3 bloques, sea o no Amaterasu: también el avatar
    de tu Susanoo y tu Kotoamatsukami. Es un **fallo**. Lo encontró el investigador; confirmado en el código.
11. **Faltan por portar 11 técnicas** (§8) y la página de Mangekyō del Rinne-Sharingan.

## 3. Piezas compartidas

**Ya existe:** proyectil con modelo 3D, tamaño, giro, estela y fotogramas (`NinjaProjectile`); modelo suelto en el mundo que
crece, cae del cielo o mira a la cámara (`JutsuVisual`); onda que crece y golpea al llegar (`WaveGrowth`, DJT-342);
modelo pegado al cuerpo o a la mano de **un jugador** (`AttachedVisualService`); ancla que sigue a alguien (`AbilityAnchor`).

| Pieza | Qué falta | Por qué |
|---|---|---|
| **C1** | Números de modelo 3D para habilidades oculares | `JutsuModelData` y `VfxService` solo conocen jutsus; las oculares no tienen JSON propio |
| **C2** | Estelas nuevas (llama negra, luz, gravedad…) | Solo hay fuego, dragón, tierra, agua y viento. Se añaden al final del enum |
| **C3** | Efecto pegado a **cualquier criatura** | Hoy solo se pega a jugadores. Hace falta para la llama negra sobre la víctima y los genjutsus |
| **C4** | Efecto en **toda la pantalla** de un jugador | No existe. Serviría para Tsukuyomi, Kamui o Amenominaka |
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
| **P6** | Destello del ojo al usar la técnica; lágrima de sangre con el Mangekyō | Todas | Baja o media | Nueva: ampliar `EyeOverlayLayer` y avisar a los clientes |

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
| ProfTechnic | No existe | Bakuhatsu, Yatagarasu, Susanoo. Es el ojo personal del autor |
| Naka | Vacío (`implemented: false`) | También es un hueco sin técnicas propias |
| Rinnegan | Shinra Tensei, Bansho Ten'in, Amenotejikara, Chibaku Tensei, Preta, Asura | Los **seis** caminos, estatua, receptor negro, Chibaku y Bansho; Amenotejikara solo con 6 tomoe |
| Rinnegan variantes 2, 3 y 4 | No existen | Una técnica extra: origami, Gyokko o Inukai |
| Rinne-Sharingan | Shinra, Amenominaka (4), Bansho, Amenotejikara, Chibaku, Preta, Asura, Copiar, Genjutsu, Susanoo | Shinra (versión grande), Amenominaka, los seis caminos, Copiar, Susanoo y **las técnicas de tu Mangekyō** |

En el mod, todos los Mangekyō conservan la visión de chakra. En el datapack también pueden copiar jutsus; en el mod ya no.
El Rinne-Sharingan del mod añade cuatro que su menú original no tenía: Bansho, Amenotejikara, Chibaku y Genjutsu.

## 5. Sharingan

### S1 · Genjutsu (`genjutsu_stun`)

- **Ficheros:** `GenjutsuStunAbility` · `sharingan/stun/`
- **Qué hace hoy:** paraliza al más cercano al punto que miras.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 0 / 0 | 0 / 0 |
| Espera | 200 ticks | 200 (10 si falla) |
| Alcance | 10 bloques alrededor de un punto 5 bloques delante | sale recto, 1 bloque por tick, y afecta a quien esté a 3 bloques; exige alguien a 10 |
| Duración | 100 ticks | 100 |
| Daño | 0 | 0 |

- **Se ve hoy:** 10 partículas de tinta sobre la víctima, **una sola vez**.
- **Se oye hoy:** Sonido propio de genjutsu, fuerte y cercano, como el datapack.
- **Desvío en cómo se ve:** el datapack repite tinta y polvo negro cada tick durante los 5 segundos.
- **Desvío en cómo se juega:** afecta a uno solo y no a todos los que estén a 3 bloques; no exige 3 tomoe; no hay que apuntar bien.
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
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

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
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### S3 · Visión de chakra y visión nocturna (pasiva)

- **Ficheros:** `vision/ChakraVisionService` · `chakra_vision`
- **Qué hace hoy:** resalta criaturas a 30 bloques con un contorno de color según sean amigas, neutrales u hostiles.

| | Mod | Datapack |
|---|---|---|
| Radio | 30 | 30 |
| Sharingan | desde 3 tomoe | desde 3 tomoe |

- **Se ve hoy:** contorno brillante de Minecraft.
- **Se oye hoy:** Nada.
- **Desvío en cómo se ve:** el datapack usa partículas de color que **solo ve el dueño** del ojo; el contorno del mod lo ven todos (decisión ya anotada en el código).
- **Desvío en cómo se juega:** en multijugador, tu visión delata a los demás. **Falta la visión nocturna**: el original la da con el Sharingan (desde 2 tomoe), el Mangekyō, el Rinnegan de 6 tomoe y el Rinne-Sharingan; en el código no aparece.
- **Piezas:** Un contorno privado por jugador sería código compartido nuevo.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

## 6. Mangekyō Sharingan

### M1 · Amaterasu (`amaterasu`) — Itachi y Sasuke

- **Ficheros:** `AmaterasuAbility` · `sharingan/mangekyo/sasuke/amaterasu`, `run`, `hit_run`
- **Qué hace hoy:** deja una zona de llama negra donde miras.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 40 / 10 | 40 / 10, **solo si acierta** |
| Espera | **ninguna** | 100 propia + 20 común |
| Alcance | 20 bloques | llama que avanza 1.2 bloques por tick; prende a quien pase a 3 bloques |
| Duración | 200 ticks, en el suelo | 300 ticks, **pegada a la víctima** |
| Daño | 2 por golpe, unos 20 golpes si no sales | 6 cada 20 ticks: hasta unos 90 |

- **Se ve hoy:** 10 partículas negras por tick en un punto fijo.
- **Se oye hoy:** Nada. El código dice que el original es mudo, pero **es un error**: el sonido del Mangekyō está en `sasuke/cost`.
- **Desvío en cómo se ve:** la llama debería envolver a la víctima y crecer con su tamaño (`hit_particles` tiene varios tamaños).
- **Desvío en cómo se juega:** es otra técnica: hoy basta con salir de la zona; en el original te persigue 15 segundos y solo la quita Control de llama. El mod añade fuego normal.
- **Piezas:** C1, C2 y **C3** (es la que más la necesita); C5 para cobrar al acertar.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### M2 · Control de llama (`flame_control`) — Sasuke

- **Ficheros:** `FlameControlAbility` · `sasuke/extinguish/`
- **Qué hace hoy:** onda que apaga fuego a su paso.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 20 / 10 | 20 / 10, **solo si apaga algo** |
| Espera | 100 ticks | 100 |
| Alcance | 60 bloques, radio 3 | 1 bloque por tick, radio 3 |
| Daño | 0 | 0 |

- **Se ve hoy:** **bola de nieve** y nubes blancas.
- **Se oye hoy:** Fuego apagándose (añadido del mod) y el sonido del Mangekyō.
- **Desvío en cómo se ve:** el datapack no dibuja nada.
- **Desvío en cómo se juega:** el original solo quita Amaterasu, incluso a uno mismo; el mod apaga cualquier fuego y las zonas de Amaterasu **propias**. Si se cambia Amaterasu, hay que cambiar esta a la vez.
- **Piezas:** Existe + C1/C2.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### M3 · Tsukuyomi (`tsukuyomi`) — Itachi y Fugaku

- **Ficheros:** `TsukuyomiAbility` · `fugaku/tsukuyomi/`
- **Qué hace hoy:** ciega y frena al más cercano a 12 bloques, aunque no lo mires.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 100 / 30 | 100 / 30, **solo si acierta** |
| Espera | **ninguna** | 600 ticks |
| Duración | 60 ticks | 200 |
| Daño | 6, una vez | 6 cada 40 ticks: unos 30 |
| Parálisis | lentitud V: aún se mueve | total |
| Apuntado | automático, 12 bloques | sale recto, 1.2 bloques por tick, radio 3 |

- **Se ve hoy:** 40 partículas moradas de bruja, una vez.
- **Se oye hoy:** El sonido del Mangekyō, muy bajo (0.1, 10 bloques), igual que el datapack.
- **Desvío en cómo se ve:** el original echa tinta negra los 10 segundos.
- **Desvío en cómo se juega:** mucho más débil, pero sin espera ni puntería. Faltan los golpes metálicos que oye la víctima. Cobra aunque no haya nadie.
- **Piezas:** C3 y **C4** (el mundo rojo y la luna, solo en la pantalla de la víctima); C5.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### M4 · Kamui (`kamui`) — Obito

- **Ficheros:** `KamuiAbility`, `KamuiWaypoints` · `obito/kamui_set`, `kamui_tp`
- **Qué hace hoy:** la primera vez marca el sitio; la segunda te lleva a él.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 0 al marcar; 20 / 2 al volver | igual |
| Espera | 300 ticks al volver | 300 |
| Marca | **se gasta** al volver y se pierde al salir | **se queda** hasta poner otra |

- **Se ve hoy:** partículas de portal al salir y al llegar.
- **Se oye hoy:** Enderman muy grave, como el datapack.
- **Desvío en cómo se ve:** el original no pone nada al viajar, pero deja una mancha negra pequeña en la marca, que solo ven los portadores a 8 bloques. Falta en el mod.
- **Desvío en cómo se juega:** marcar y volver son dos opciones separadas en el original, y la marca no se gasta.
- **Piezas:** Existe + C1 (remolino con `JutsuVisual`, que ya puede mirar a la cámara); C4 opcional.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### M5 · Kamui a otros (`kamui_others`) — Obito

- **Ficheros:** `KamuiOthersAbility` · `obito/kamui_others`
- **Qué hace hoy:** manda a la marca a todos los que estén cerca.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 20 / 3 | 20 / 3 |
| Espera | 300, común con Kamui | 300 |
| Radio | 6 | 6 |

- **Se ve hoy:** partículas de portal **en ti**, no en los que se van.
- **Se oye hoy:** Enderman grave.
- **Desvío en cómo se ve:** quien desaparece no muestra nada. El original tampoco.
- **Desvío en cómo se juega:** el mod no deja mandar a otra dimensión; el original no lo comprueba. El mod avisa y no cobra si no hay nadie.
- **Piezas:** Existe + C1: un remolino en cada víctima.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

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
- **Desvío en cómo se ve:** el original dibuja una masa de piedra con 200 partículas por tick. Ya hay modelo `meteor` en el resource pack.
- **Desvío en cómo se juega:** cae más rápido, no daña al caer y añade fuego.
- **Piezas:** Existe: `JutsuVisual` ya cae del cielo y `NinjaProjectile` acepta modelo. Falta C1.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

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

- **Se ve hoy:** **bola de nieve** con humo gris y llamas **azules** de alma.
- **Se oye hoy:** El sonido del Mangekyō, muy bajo (0.1, 10 bloques), igual que el datapack.
- **Desvío en cómo se ve:** debería ser **negra**: 120 partículas negras por tick. El azul no es suyo.
- **Desvío en cómo se juega:** si no choca, se apaga sin explotar. Faltan destruir flechas cercanas y las flechas de fuego sobre jugadores.
- **Piezas:** Existe + C1 + C2 (llama negra, la misma de Amaterasu).
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### M8 · Kotoamatsukami (`kotoamatsukami`) — Shisui

- **Ficheros:** `KotoamatsukamiAbility` · `shisui/afterglow`, `run_afterglow`
- **Qué hace hoy:** domina al más cercano: ciego, lento y con media vuelta cada 2.5 segundos.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 50 / 15 | 50 / 15 |
| Espera | 500 ticks | 500 |
| Radio | 10 | 10 |
| Duración | 500 ticks | 500 |

- **Se ve hoy:** partículas de tinta sobre la víctima.
- **Se oye hoy:** El sonido del Mangekyō, muy bajo (0.1, 10 bloques), igual que el datapack.
- **Desvío en cómo se ve:** casi ninguno: es la más fiel al datapack.
- **Desvío en cómo se juega:** ninguno apreciable.
- **Piezas:** C3 para algo mejor sobre la víctima; C4 opcional.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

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
- **Se oye hoy:** El sonido del Mangekyō. **Falta** el trueno de tridente en cada víctima.
- **Desvío en cómo se ve:** debería ser una columna de luz amarilla que baja del cielo.
- **Desvío en cómo se juega:** la dirección y el número de objetivos son otros. En el original, las criaturas no jugadoras se quedan clavadas para siempre: es un fallo suyo que no conviene copiar.
- **Piezas:** Existe: `JutsuVisual` con caída + C1.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### M10 · Chakra Blades (`chakra_blades`) — Shin

- **Ficheros:** `ChakraBladesAbility` · `shin/blades/`
- **Qué hace hoy:** cuchillas que cortan todo a 5 bloques de su paso.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 20 / 6 | 20 / 6 |
| Espera | 60 ticks | 60 |
| Vuelo | 1.6 por tick: unos 64 bloques | 0.36 por tick: unos 17 bloques, **muy lento** |
| Daño | 6 repetido | 6 repetido |

- **Se ve hoy:** **bola de nieve** con chispas de crítico.
- **Se oye hoy:** El sonido del Mangekyō, muy bajo (0.1, 10 bloques), igual que el datapack.
- **Desvío en cómo se ve:** el original usa trozos de netherita: metal oscuro.
- **Desvío en cómo se juega:** vuela unas 4 veces más rápido y más lejos, así que pega menos veces a cada uno.
- **Piezas:** Existe + C1.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### M11 · Phase Shift (`phase_shift`) — Shin

- **Ficheros:** `PhaseShiftAbility` · `shin/teleport/`
- **Qué hace hoy:** sale una grieta y a los 10 ticks apareces donde llegó.

| | Mod | Datapack |
|---|---|---|
| Chakra / fatiga | 100 / 8 | 100 / 8 |
| Espera | 200 ticks | 200, **aparte** de la común |
| Distancia | unos 20 bloques | muy corta según el código (1 bloque por tick, pocos ticks); por probar |
| Caída lenta | 100 ticks | 20 |

- **Se ve hoy:** **bola de nieve** con partículas de portal.
- **Se oye hoy:** El sonido del Mangekyō al lanzar y Enderman al llegar.
- **Desvío en cómo se ve:** el original no dibuja nada.
- **Desvío en cómo se juega:** el original toca el sonido del Mangekyō **al llegar**; el Enderman es del mod. La distancia de 20 bloques es una interpretación.
- **Piezas:** Existe + C1.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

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
| Apagar | otra pulsación al llegar al tope | opción propia |

- **Se ve hoy:** dos anillos de partículas y llamas azules; el color depende del **nivel**.
- **Se oye hoy:** Sonido propio al encender y apagar.
- **Desvío en cómo se ve:** el original pone modelos 3D (costillas, esqueleto, armadura) y el color depende del **personaje**. El resource pack trae 7 personajes, 8 ficheros cada uno, con etapas aún no usadas.
- **Desvío en cómo se juega:** **la invulnerabilidad de los niveles 5 y 6** es consecuencia de quitar el tope. Llegar al 5 cuesta unas 1.8 horas de uso.
- **Piezas:** Su arte sigue pendiente por decisión del usuario. El color por personaje se puede hacer ya, sin modelos.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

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
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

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
- **Se oye hoy:** Sonido propio.
- **Desvío en cómo se ve:** el original no dibuja nada.
- **Desvío en cómo se juega:** hoy solo atrae a quien ya está cerca: pierde su utilidad. Cobra aunque no haya nadie.
- **Piezas:** Existe para el arrastre (`AbilityAnchor`); C1 y C5.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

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
- **Se oye hoy:** Sonido propio.
- **Desvío en cómo se ve:** el original no dibuja nada.
- **Desvío en cómo se juega:** el intercambio es lo que hace en Naruto, pero no está en el datapack: conviene que el usuario lo confirme. Sin caída lenta puedes matarte.
- **Piezas:** Existe + C1.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### R4 · Chibaku Tensei (`chibaku_tensei`)

- **Ficheros:** `ChibakuTenseiAbility` · `rinnegan/chibaku_tensei/`
- **Qué hace hoy:** hace flotar y daña a los que estén a 7 bloques de ti.

| | Mod | Datapack |
|---|---|---|
| Chakra | 600 | 600, **solo si acierta** |
| Espera | **ninguna** | 600 + 60 común |
| Alcance | 7 bloques alrededor de ti | **donde miras**, unos 65 bloques; coge a los que estén a 5 de ese punto |
| Efecto | levitación 3 segundos | encierra a cada uno en una **bola de roca de 7×7×7 a 20 bloques de altura**, 5 segundos |
| Daño | 12 al empezar | 12 al romperse, más la caída |

- **Se ve hoy:** 60 partículas de portal.
- **Se oye hoy:** El sonido del Rinnegan (0.5, 10 bloques), igual que el datapack.
- **Desvío en cómo se ve:** **falta la bola de roca**, que es la técnica. Existe como estructura en el datapack (`chibaku_tensei.nbt`).
- **Desvío en cómo se juega:** es otra técnica: ni se apunta ni encierra.
- **Piezas:** C1 para una bola modelada (con ancla, sin tocar el mundo) o **C6** si debe ser de bloques.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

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
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### R6 · Camino Asura (`asura_path`)

- **Ficheros:** `AsuraPathAbility` · `rinnegan/six_paths/asura/`
- **Qué hace hoy:** dispara un proyectil recto.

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
- **Desvío en cómo se ve:** el misil ya tiene modelo (`weapons/missile`); el cañón echa llamas y lava; la energía, un rayo azul.
- **Desvío en cómo se juega:** faltan dos armas de tres y las explosiones.
- **Piezas:** Existe + C1.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### RS1 · Amenominaka (`amenominaka_*`) — Rinne-Sharingan

- **Ficheros:** `AmenominakaAbility` · `rinne_sharingan/amenominaka/`
- **Qué hace hoy:** te lleva a ti y a los jugadores a 10 bloques a otra dimensión, o de vuelta.

| | Mod | Datapack |
|---|---|---|
| Chakra | 8000 | 8000 |
| Espera | 100 ticks | 100 |
| Radio | 10 | 10 |
| Llegada al End | **tus coordenadas** | **siempre (0, 68, 0)** |

- **Se ve hoy:** partículas de portal al salir; nada al llegar.
- **Se oye hoy:** Sonido propio.
- **Desvío en cómo se ve:** el original no dibuja nada.
- **Desvío en cómo se juega:** **probable fallo grave en el End**, ver §2. En el Nether usa tus coordenadas igual que el original: puedes salir dentro de roca.
- **Piezas:** Existe + C1; C4 opcional.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

## 8. Lo que falta por portar

Comprobado: no hay ninguna en el código. `black_receiver` existe en el datapack. `six_paths` no es una técnica: es la carpeta de los seis caminos.

### F1 · Camino Humano

- **Ficheros del datapack:** `rinnegan/six_paths/human`
- **Qué hace y números:** 1500 de chakra, espera 1200 + 50 común. **192 de daño** a todos a 6 bloques: mata a casi cualquiera. Exige que haya alguien.
- **Qué se ve y se oye en el datapack:** el sonido del Rinnegan; ningún dibujo.
- **Piezas:** C3 para mostrar el alma saliendo.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### F2 · Camino Animal

- **Ficheros del datapack:** `rinnegan/six_paths/animal`
- **Qué hace y números:** 300 de chakra, espera 600 + 40 común. Invoca un lobo domado; solo uno a la vez.
- **Qué se ve y se oye en el datapack:** el sonido del Rinnegan; ningún dibujo.
- **Piezas:** Existe (lobo de Minecraft). Un animal propio sería entidad nueva.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### F3 · Camino Naraka

- **Ficheros del datapack:** `rinnegan/six_paths/naraka`
- **Qué hace y números:** 900 de chakra, espera 1200 + 60 común. Curación completa.
- **Qué se ve y se oye en el datapack:** el sonido del Rinnegan; ningún dibujo.
- **Piezas:** Existe + C1.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### F4 · Receptor negro

- **Ficheros del datapack:** `rinnegan/black_receiver/`, `throwing/move`
- **Qué hace y números:** 90 de chakra, espera 90 + 20 común. Lanza una barra a 0.8 por tick, 120 ticks como mucho, 6 de daño a los que estén a 3 bloques.
- **Qué se ve y se oye en el datapack:** modelo `weapons/black_receiver`; tridente grave que solo oye quien lanza.
- **Piezas:** Existe: parecido a los kunais. Modelo ya hecho.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### F5 · Chibaku Tensei de los Seis Caminos

- **Ficheros del datapack:** `rinnegan/chibaku_tensei/six_paths/`
- **Qué hace y números:** 900 de chakra, espera 600 + 60 común. Sustituye al normal en ese modo sabio: bola de 13×13×13 a 40 bloques y 24 de daño.
- **Qué se ve y se oye en el datapack:** bola de roca y 1400 partículas al romperse.
- **Piezas:** Igual que R4. Hacerla con ella.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### F6 · Estatua Demoníaca (Gedō)

- **Ficheros del datapack:** `jinchuriki/ten_tails/statue/`
- **Qué hace y números:** exige 1000 de chakra y te deja en 1 (o en la mitad, según el clan). Es el camino para revivir al Diez Colas.
- **Qué se ve y se oye en el datapack:** estatua en 3D (`demonic_statue_*`), nubes y rugido de dragón.
- **Piezas:** Es del sistema de bestias, cuyo arte está pendiente. Propongo dejarla fuera de este chat.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### F7 · Sustitución de origami (Rinnegan variante 2)

- **Ficheros del datapack:** `rinnegan/origami_replacement/`
- **Qué hace y números:** 30 de chakra, espera 600. Te lleva a tu cama, o a un sitio al azar entre 50 y 100 bloques.
- **Qué se ve y se oye en el datapack:** 10 grullas de papel que caen (modelo `orizuru`); sonido del Rinnegan.
- **Piezas:** C1. Exige antes la variante del ojo.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### F8 · Gyokko (Rinnegan variante 3)

- **Ficheros del datapack:** `rinnegan/gyokko/`
- **Qué hace y números:** 600 de chakra, espera 100 + 40 común. Bola lenta (1.2 por tick) con 24 de daño repetido a 5 bloques.
- **Qué se ve y se oye en el datapack:** partículas rosas y azules; sin sonido propio.
- **Piezas:** C1 y C2. Exige la variante del ojo.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### F9 · Inukai Takeru no Mikoto (Rinnegan variante 4)

- **Ficheros del datapack:** `rinnegan/inukaitakerunomikoto/`
- **Qué hace y números:** 1800 de chakra, espera 300. Atrapa a los que haya en línea dentro de una estructura de 31×13×11 durante 200 ticks; 24 de daño al acabar.
- **Qué se ve y se oye en el datapack:** estructura de roca (4 orientaciones) y polvo; sonido del Rinnegan.
- **Piezas:** C6. Exige la variante del ojo. **Vacía a aire** la zona al terminar: no copiar eso.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### F10 · Bakuhatsu (ojo del autor)

- **Ficheros del datapack:** `sharingan/mangekyo/custom/proftechnic/bakuhatsu`
- **Qué hace y números:** 100 de chakra al acertar, 14 de fatiga, espera 120. Explosión donde miras, a 10 bloques por tick.
- **Qué se ve y se oye en el datapack:** solo la explosión; sonido del Mangekyō.
- **Piezas:** Existe. Es un personaje propio del autor del datapack, no de Naruto.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

### F11 · Yatagarasu (ojo del autor)

- **Ficheros del datapack:** `sharingan/mangekyo/custom/proftechnic/yatagarasu`
- **Qué hace y números:** 400 de chakra, 35 de fatiga, espera 300 y 1200 propia. Sol lento que explota a su paso, quema y daña 6 repetido a 8 bloques.
- **Qué se ve y se oye en el datapack:** nube naranja grande; sonido del Mangekyō.
- **Piezas:** Existe + C1. Mismo comentario que F10.
- **Propuesta del investigador — cómo se ve:** _pendiente_
- **Propuesta del investigador — cómo se juega:** _pendiente_
- **Decisión del usuario:** _pendiente_
- **Ticket:** _sin asignar_

También falta la **página de Mangekyō del Rinne-Sharingan** (`rinne_sharingan/ms_abilities`): permite usar las técnicas del
Mangekyō que tú despertaste. No necesita arte propio.

## 9. Orden de trabajo sugerido

Es una sugerencia para hablarla con el usuario; las propuestas del investigador pueden cambiarla.

1. **Fallos claros**, casi sin arte: el salto al End, las esperas del Rinnegan y la invulnerabilidad de Susanoo.
2. **Las siete bolas de nieve**, empezando por Tengai Shinsei: su modelo ya existe y es la que más luce.
3. **Llama negra**: Amaterasu, Control de llama e Hinokagutsuchi juntas, porque comparten efecto.
4. **Gravedad del Rinnegan**: Shinra Tensei, Bansho Ten'in y Chibaku Tensei.
5. **Genjutsus y espacio-tiempo**: Tsukuyomi, Kotoamatsukami, Kamui y Amenominaka.
6. **Lo que falta por portar**, si el usuario lo quiere.

## 10. Registro de propuestas y decisiones

| Fecha | Quién | Ficha | Qué |
|---|---|---|---|
| 2026-12-23 | — | todas | Inventario inicial |
| 2026-12-23 | Investigador | S1, S2, P1-P6 | Envío 1 de 4: hallazgos comunes, piezas y Sharingan. Registrado y cotejado; sin decisión del usuario |
