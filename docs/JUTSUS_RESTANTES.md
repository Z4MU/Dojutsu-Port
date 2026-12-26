# Los 89 jutsus sin modelo propio

**Estado:** propuesta del 2026-12-24 (DJT-400). No se ha cambiado nada del mod. Falta la aprobación del usuario.

Comparado leyendo el datapack y el código del mod. **Nada de esto está probado en partida.**

## 1. Resumen

- **Comportamiento frente al datapack:** 56 con diferencia grande, 28 media, 4 menor y 1 igual (`healing`).
- **Arte:** 63 necesitan modelo, a 12 les bastan partículas, 6 se hacen con bloques, 2 reutilizan el fuego negro y 6 son de pantalla.
- **Por qué:** estos jutsus se añadieron de golpe (DJT-092 a 111) con versiones aproximadas. Nadie las había revisado.
- **Consecuencia:** en casi todos hay que arreglar primero lo que hacen. Un modelo de ola no sirve en un jutsu que hoy no avanza.
- **Revisión por grupos:** 24 de 24 hechas.

## 2. Orden propuesto

**Cómo va cada tanda** (regla del usuario, 2026-12-26: "sus propuestas siempre deben pasar por el investigador primero"). Desde la tanda 4:

1. Se escriben `PROPUESTA.md` y los bocetos, y se mandan al chat investigador con las dudas de fidelidad.
2. Se corrige lo que diga. Si hay desacuerdo, se anotan los dos motivos.
3. Se avisa al chat principal con una línea por jutsu: qué dijo el investigador y qué se cambió.
4. **Aprueba el usuario.** El visto bueno del investigador no sustituye al suyo. Hasta entonces no hay código ni modelos.

| Tanda | Jutsus | Por qué ahí |
|---|---|---|
| 1. Hielo | 5 | Una sola paleta y cinco usos distintos. Deja hechas tres piezas para después: cúpula, pincho bajo el enemigo y ráfaga que hiere al pasar. |
| 2. Médico y Sustitución | 6 | Casi sin modelos. Arregla pronto las curas que hoy no curan a quien deben. |
| 3. Madera de combate | 4 | Aprovecha la cúpula y el pincho del hielo. Añade el agarre de una sola víctima. |
| 4. Acero | 4 | Aprovecha la cúpula. Quita el muro que hoy regala bloques de hierro. |
| 5. Arena y arena de hierro | 6 | Seis jutsus con dos arenas. Aprovecha el agarre y añade la ola a ras de suelo. |
| 6. Cristal | 4 | Usa el muro de Earth Wall y añade la prisión de cristal. |
| 7. Lava y barro | 6 | Aprovecha la ola. Añade el rastro de lava y las rocas que caen. |
| 8. Abrasión y fuego negro | 5 | Aprovecha la caída y las bolas de fuego. El fuego negro ya existe. |
| 9. Arcilla explosiva | 7 | Añade las figuras de arcilla y las explosiones con espera. El doble de arcilla comparte base con el de barro de la tanda 7. |
| 10. Tormenta, tifón y velocidad | 7 | Muchas partículas, pocos modelos. Añade el tornado y la nube que sigue al jugador. |
| 11. Vapor, oscuridad e insectos | 8 | Aprovecha el tornado, el agarre, la llama y los chorros. |
| 12. Madera de construcción | 4 | Es construir en el mundo, no combatir. La casa necesita un diseño propio grande. |
| 13. Taijutsu y kenjutsu | 9 | Casi todo son partículas. Es donde más cambia la forma de jugar: exige arma y acertar el golpe. |
| 14. Yin-yang, polvo y sellos | 8 | Los más difíciles: borrar terreno, barrera de 21 bloques y sellos ligados a las bestias. |
| 15. Genjutsu | 6 | Espera a los efectos de pantalla del chat de ojos. |

Cada tanda se prueba en una sola partida. Las que pasan de seis pueden partirse en dos si se hacen largas.

### Un agente por grupo

Cada grupo tiene su agente: primero revisa el estudio y, tras la aprobación, hace sus modelos. Lo que devuelve se comprueba antes de entrar aquí.

| Agente | Categoría | Jutsus | Revisión |
|---|---|---|---|
| hielo | `ice` | 5 | hecha |
| médico | `medical` | 5 | hecha |
| sustitución | `universal` | 1 | hecha |
| madera | `wood` | 8 | hecha |
| acero | `steel` | 4 | hecha |
| arena | `magnet` | 6 | hecha |
| cristal | `crystal` | 4 | hecha |
| lava | `lava` | 3 | hecha |
| barro | `mud` | 3 | hecha |
| abrasión | `scorch` | 3 | hecha |
| fuego negro | `blaze` | 2 | hecha |
| arcilla explosiva | `explosion` | 7 | hecha |
| tormenta | `storm` | 3 | hecha |
| tifón | `typhoon` | 2 | hecha |
| velocidad | `swift` | 2 | hecha |
| vapor | `boil` | 4 | hecha |
| oscuridad | `dark` | 2 | hecha |
| insectos | `aburame` | 2 | hecha |
| taijutsu | `taijutsu` | 4 | hecha |
| kenjutsu | `kenjutsu` | 5 | hecha |
| yin-yang | `yin_yang` | 4 | hecha |
| polvo | `dust` | 1 | hecha |
| sellos | `fuinjutsu` | 3 | hecha |
| genjutsu | `genjutsu` | 6 | hecha |

## 3. Primera tanda: hielo

Bocetos: `build/bocetos_tanda1/` (no van en el commit; hay copia en la carpeta de notas, `jutsus_tanda1_hielo/`). Son cubos propios dibujados fuera del juego, con una persona de 1,8 bloques al lado.

El investigador ha comparado los cinco con la obra: ficha 3.63 de `INVESTIGACION_VISUAL_NARUTO.md`, todavía sin commit en la carpeta principal. **Color:** blanco con celeste; el azul medio, solo en la sombra.

| Jutsu | Medidas en bloques | Cómo entra | Cuánto dura | Cómo acaba | En la obra |
|---|---|---|---|---|---|
| Blizzard | 2,6 ancho × 2,4 alto × 3,5 largo | Nace a la mitad y crece en 0,25 s | Hasta 1,5 s y 10 bloques | Al primer golpe se abre, cae como nieve y deja escarcha en los pies | Ráfaga de nieve sin animal. El dragón de Dotō es negro y es otra técnica |
| Frozen Waste | 2 ancho × 2 alto × 5 largo | Un grupo de picos por bloque, inclinados hacia delante | 0,75 s; 4-5 bloques | Los picos se rompen; queda una fila de 1 × 1 | Lo más parecido: columnas de hielo en fila. Sin equivalente exacto |
| Ice Golem | 1,3 ancho × 2 alto | Sale del suelo en 0,5 s | Hasta que muere | Se rompe en placas; no suelta nada | No se ha encontrado; diseño libre |
| Ice Rock Dome | 9 × 6 × 9; hueco de 7 × 5 × 7 | Sube por capas en 0,6 s | No caduca | Se pica bloque a bloque | De Haku: redonda, de placas irregulares, casi transparente |
| Ice Spear | Un pincho de 7 y ocho menores; quedan 37 bloques | Sube bajo el enemigo en 0,2 s | Los bloques no caducan | El abanico se rompe; los bloques se pican | De Haku: muchos pinchos finos en abanico |

**Lo que hacen**, igual que en el datapack: la columna «En el datapack» de la sección 5. Los tiempos de entrada son propuesta mía, porque el datapack coloca los bloques de golpe. La lanza sube muy rápido para que la víctima no se escape.

### Lo que decide el usuario

1. **¿Forma propia para la cúpula y la lanza?** Las construcciones del datapack llevan el nombre de ProfTechnic. *Recomiendo* forma propia, con sus medidas y su efecto. Valdría también para la madera, el acero, el cristal y la casa.
2. **¿Cúpula con cristal?** *Recomiendo* marcos de hielo compacto y placas de cristal claro, para ver fuera. El datapack usa solo hielo compacto, que es opaco.
3. **¿La lanza deja los bloques?** *Recomiendo* que sí, como el datapack: la víctima queda dentro y se asfixia. La otra opción es que se rompa a los 3 s y haga daño directo.
4. **¿Frozen Waste por el suelo?** *Recomiendo* que sí. En el datapack sigue la mirada y deja la fila flotando a dos bloques del suelo.
5. **¿Alcance corto de Frozen Waste?** *Recomiendo* 4-5 bloques, como se juega hoy el datapack. Parece un fallo suyo: resta el tiempo dos veces, y sin él llegaría a unos 10.
6. **¿Golem con aspecto propio?** *Recomiendo* el del boceto, con el comportamiento del golem de nieve del juego. Como él, se derrite con el calor y sufre con la lluvia. El datapack usa ese golem tal cual, sin calabaza.
7. **¿Sonidos?** El datapack no pone ninguno en estos cinco. *Recomiendo* los de nieve y cristal del propio Minecraft.
8. **¿Respetar suelo y cofres?** En el datapack la cúpula y la lanza vacían el hueco que ocupan. *Recomiendo* no borrar nada: poner bloques solo donde haya aire. Valdría para todas las construcciones.
9. **¿Puede Frozen Waste herir a quien lo lanza?** En el datapack, sí, si choca cerca. *Recomiendo* que no: parece un descuido.
10. **¿Esperas del datapack en las 15 tandas?** *Recomiendo* que sí. Difieren en 69 de los 89 (sección 4).

### Tickets

DJT-401 Ice Rock Dome · DJT-402 Ice Spear · DJT-403 Blizzard · DJT-404 Frozen Waste · DJT-405 Ice Golem. Uno por commit.

## 4. Fallos de comportamiento

**Los que más se notan:**

- **`ice_rock_dome` y `wood_dome` ponen un bloque en la cabeza de quien lanza** y lo asfixian: el muro cruza su propia casilla (`forward: 0`). `four_red_yang_formation` también lo cruza, pero es cristal y no asfixia.
- **`regenerative_healing` y `creation_rebirth` curan a otro**, nunca a quien lanza. En el datapack es al revés. `creation_rebirth` además debilita al curado.
- **`wide_healing` y `creation_of_all_things` curan a uno solo**, no al grupo.
- **`weather_manipulation` no cambia el tiempo**: hace daño alrededor.
- **`steel_shield` e `iron_sand_wall` dejan bloques de hierro**, que se pueden picar y quedarse.
- **`honoikazuchi` y `kagutsuchi` están cambiados entre sí**: el que debe estallar alrededor vuela, y el que debe volar estalla alrededor. Ninguno usa el fuego negro.
- **`four_symbols_seal` y `reverse_four_symbols_sealing` atacan.** El primero debe servir para sellar una bestia; el segundo, activarse al morir.
- **Los cinco de kenjutsu no piden arma** ni esperan a que se acierte el golpe.
- **Los muros rompen lo que haya**, también cofres y bloques irrompibles (`StructureEffect.place`).
- **Kenjutsu no sube jugando.** En el mod solo le da experiencia un comando de pruebas; en el datapack la da golpear con espada. Propongo un ticket propio antes de la tanda 13.
- **Un golpe armado se gasta con otro jutsu:** cualquier daño propio lo descarga (`PrimedStrikeManager.java:109`).
- **No se puede sellar una bestia jugando.** Al morir no suelta su chakra, el objeto no existe y el sellado solo lo llama un comando de pruebas.
- **Nadie comprueba los Seis Caminos** en los jutsus que los piden. También le pasa a `drilling_hand_of_sage_lightning`, que es de otro grupo.
- **Falta un jutsu entero:** `creation_of_all_things_split`, que parte al Diez Colas en los chakras de las nueve bestias. Propongo un ticket aparte.
- **Los jutsus médicos no dan experiencia de Medicina.** En el datapack la dan cuatro de los cinco.
- **`great_steaming_explosive_blast` y `lava_snake_bullet` no prenden nada.**
- **`substitution` echa humo también al llegar**, y delata dónde estás.
- **Kirin pide tormenta**, pero nada en el mod cambia el tiempo: depende del clima natural.
- **`secret_sword_snowstorm_beheading`** gasta 1.000 de chakra en el datapack y 100 en el mod.

**Fallos que se repiten:**

- **Salen alrededor en vez de avanzar o caer:** `blizzard`, `frozen_waste`, `steel_spike`, `iron_sand_drizzle`, `sand_wave`, `the_gods_crossing`, `intense_flow`, `raining_debris`, `landslide`, `extremely_steaming_murder`, `multiple_falling_suns`, `kagutsuchi`, `great_consecutive_bursting_extreme_winds`, `meltdown`, `insect_tornado`, `six_paths_cross_lantern`, `unknown_fire`.
- **No se lanzan sin nadie cerca**, aunque el datapack no lo pide (37): `blizzard`, `frozen_waste`, `creation_rebirth`, `regenerative_healing`, `steel_spike`, `iron_sand_drizzle`, `sand_wave`, `the_gods_crossing`, `intense_flow`, `raining_debris`, `landslide`, `extremely_steaming_murder`, `multiple_falling_suns`, `kagutsuchi`, `c0`, `c3`, `exploding_palm`, `explosive_landmine`, `thunder_cloud_inner_wave`, `weather_manipulation`, `great_consecutive_bursting_extreme_winds`, `meltdown`, `skilled_mist`, `inhaling_maw`, `insect_tornado`, `cherry_blossom_impact`, `crimson_drizzle`, `assassination_technique`, `chakra_shock_slash`, `chakra_shockwave_slash`, `dancing_blade_risk`, `secret_sword_snowstorm_beheading`, `creation_of_all_things`, `six_paths_cross_lantern`, `detachment_of_the_primitive_world`, `four_symbols_seal`, `reverse_four_symbols_sealing`.
- **Se lanzan sin enemigo**, aunque el datapack lo exige: `four_pillar_prison`, `great_spear_tree`, `ice_spear`, `jade_crystal_prison`.
- **Falta pedir que se pise suelo** (13): `crystal_wall`, `jade_crystal_prison`, `the_gods_crossing`, `steel_shield`, `clay_doll`, `explosive_landmine`, `landslide`, `mud_doll`, `muddy_water_wall`, `kagutsuchi`, `nativity_of_a_world_of_trees`, `wood_dome`, `ice_golem`.
- **Genjutsu:** falta la resistencia de la víctima según sus ojos y su nivel. Tampoco hay tope de víctimas: el mod afecta a todos y el datapack a uno, tres o cinco.

**Esperas distintas** (69), en ticks, datapack / mod (20 ticks son 1 s):

`frozen_waste` 200 / 100 · `ice_rock_dome` 600 / 200 · `ice_spear` 600 / 100 · `mystical_palm` 5 / 100 · `regenerative_healing` 600 / 200 · `wide_healing` 1200 / 300 · `wood_dome` 600 / 200 · `great_spear_tree` 600 / 100 · `tree_bind_flourishing_burial` 600 / 100 · `great_forest` 100 / 200 · `impervious_armor` 200 / 400 · `steel_shield` 600 / 200 · `steel_spike` 400 / 200 · `sand_binding_coffin` 600 / 300 · `sand_waterfall_funeral` 600 / 400 · `crystal_needles` 200 / 100 · `crystal_wall` 600 / 100 · `jade_crystal_prison` 600 / 200 · `the_gods_crossing` 600 / 300 · `intense_flow` 1200 / 300 · `raining_debris` 400 / 200 · `landslide` 600 / 200 · `mud_doll` 800 / 300 · `extremely_steaming_murder` 600 / 400 · `multiple_falling_suns` 180 / 300 · `c1` 300 / 100 · `c3` 600 / 300 · `clay_doll` 800 / 300 · `exploding_palm` 180 / 200 · `explosive_landmine` 200 / 100 · `laser_circus` 200 / 100 · `thunder_cloud_inner_wave` 200 / 100 · `weather_manipulation` 1200 / 400 · `great_consecutive_bursting_extreme_winds` 600 / 300 · `instantaneous_movement` 200 / 100 · `shadowless_flight` 100 / 300 · `boiling_mist_dragon` 400 / 100 · `erupting_propulsion_fist` 100 / 200 · `meltdown` 600 / 300 · `skilled_mist` 1200 / 400 · `inhaling_maw` 400 / 200 · `judgment` 400 / 100 · `insect_sphere` 200 / 100 · `insect_tornado` 400 / 200 · `spontaneous_tree_summoning` 1200 / 300 · `four_pillar_prison` 2400 / 400 · `four_pillar_house` 6000 / 600 · `chakra_enhanced_strength` 200 / 100 · `cherry_blossom_impact` 600 / 300 · `crimson_drizzle` 400 / 200 · `heavenly_foot_of_pain` 400 / 150 · `assassination_technique` 200 / 60 · `chakra_shock_slash` 200 / 60 · `chakra_shockwave_slash` 200 / 60 · `dancing_blade_risk` 200 / 60 · `secret_sword_snowstorm_beheading` 1200 / 60 · `six_paths_cross_lantern` 800 / 400 · `sword_of_nunoboko` 0 / 200 · `truth_seeking_scorched_earth` 800 / 300 · `detachment_of_the_primitive_world` 2400 / 1200 · `four_red_yang_formation` 12000 / 1200 · `four_symbols_seal` 1200 / 300 · `reverse_four_symbols_sealing` 24000 / 600 · `bringer_of_darkness` 600 / 200 · `flower_hill` 800 / 200 · `hundred_blooming_flowers` 1200 / 300 · `paralysis` 600 / 200 · `phantom_sound_chains` 400 / 200 · `unknown_fire` 1200 / 300

**Esperas que el propio datapack se pisa:** `iron_sand_drizzle`, `iron_sand_wave`, `sand_wave` y `lava_snake_bullet` ponen 200, pero otra función lo cambia por lo que dura el vuelo (20 a 100). `multiple_falling_suns` pone 100 y acaba en 180.

**Fallos del datapack que no conviene copiar:**

- Casi todo corre una vez por jugador conectado: con dos jugadores, muchas técnicas van al doble de rápido.
- Quien ya usó una técnica puede cortar la misma técnica de otro.
- El coste de arena llama a un archivo que no existe y nunca se cobra.
- `insect_sphere` llama a su final con el nombre mal escrito y no termina.
- El orbe de `truth_seeking_scorched_earth` y el viaje de `instantaneous_movement` no tienen fin: su límite está mal escrito.
- Genjutsu: tras topar con alguien inmune, ese lanzador falla siempre, porque la marca no se quita.
- `inhaling_maw` cobra 160 por tick y los muros la hacen perder chakra sin parar.
- `sand_waterfall_funeral` cura a los no-muertos.
- Si matan al muñeco de barro antes de tiempo, deja un resto que estorba al siguiente.

## 5. Los 89, uno a uno

- **Distancias** en bloques, **velocidades** en bloques por tick, **daño** en puntos de vida (2 son un corazón).
- **Diferencia:** cuánto se aparta hoy el mod del datapack en lo que hace.
- **Arte:** «Partículas» quiere decir que no necesita modelo.

### Tanda 1. Hielo (5)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `blizzard` | Una ráfaga de nieve avanza 0,36 por tick, hasta unos 10 bloques en 30 ticks. **Un solo golpe:** en cuanto hay alguien a 5 bloques, 12 a todos, 1 s inmóviles, y se acaba. Mata al instante a 19 criaturas. Hiela el agua bajo ella. Quien lanza queda quieto. | Área de 8 alrededor: sin daño, lentitud 6 s, ceguera 4 s. | 24 salpicaduras | grande | Modelo | `projectile`; falta acabar al golpear, efectos a la víctima y helar el agua |
| `frozen_waste` | Avanza 0,36 por tick durante 15 ticks (4-5 bloques), porque su contador se resta dos veces. A 5 bloques, 12, hasta dos golpes. Deja una fila de hielo compacto a 2 bloques del suelo. Quien lanza queda quieto; si choca cerca, también recibe 12. | Área de 5 alrededor: sin daño, lentitud 6 s. | 24 salpicaduras | grande | Modelo | `projectile` con `followGround`; falta el rastro de bloques |
| `ice_golem` | Invoca un golem de nieve sin calabaza, a 2 bloques, que no suelta nada. Pide pisar suelo. | Muro plano de 3 × 3 a 2 de distancia. | Bloques de nieve | grande | Modelo de criatura | `summon`; criatura propia a partir del golem de nieve, como `EarthGolemEntity` |
| `ice_rock_dome` | Cúpula hueca de hielo compacto alrededor de quien lanza: 9 × 6 × 9, 121 bloques. Vacía lo que hubiera dentro. No caduca. | Muro plano de 5 × 4, sobre quien lanza. | Bloques de hielo compacto | grande | Bloques y partículas | Forma nueva por capas; sirve después para madera y acero |
| `ice_spear` | Un pincho de hielo compacto (base de 5, alto 7, 41 bloques) sale bajo el enemigo más cercano, a 10 bloques, y lo deja dentro. No hace daño directo: asfixia. Vacía el resto de su caja. No caduca. | Un solo bloque a 5 de distancia. | Bloques de hielo compacto | grande | Modelo y bloques | La forma por capas de la cúpula y la búsqueda de `PrisonEffect` |

### Tanda 2. Médico y Sustitución (6)

> **Al día (2026-12-25):** «Hoy en el mod» es de antes de DJT-417 a 430, que ya hacen las reglas y el arte de los seis. Reglas y dibujos vistos en
> NeoForge y Fabric, tambien con dos jugadores y cerrando el mundo con el tronco puesto (no queda nada).

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `creation_rebirth` | Se cura solo quien lanza: quita siete efectos malos y da regeneración XI 1 s. | Solo al más cercano, a 3: regeneración 5 s, absorción 30 s, debilidad 15 s. | 24 humo sobre el curado | grande | Modelo en el cuerpo | `playAttached`; `HealEffect` hoy no lo usa |
| `healing` | Cura al más cercano, a 3 bloques: regeneración XXI 2 s. | Solo al más cercano, a 3: regeneración 2 s. | 24 letras de encantamiento sobre el curado | — | Partículas | Las verdes comunes a los cinco |
| `mystical_palm` | Cura al más cercano, a 3 bloques, con regeneración II 2 s. Se puede repetir casi sin parar. | Solo al más cercano, a 3: regeneración 3 s. | 24 letras de encantamiento sobre el curado | media | Modelo en la mano | `playAttached` en la mano; `HealEffect` hoy no lo usa |
| `regenerative_healing` | Se cura solo quien lanza: regeneración III 4 s. | Solo al más cercano, a 3: regeneración 8 s. | 24 letras de encantamiento sobre el curado | grande | Modelo en el cuerpo | El de Creation Rebirth, más suave |
| `wide_healing` | Cura a todos a 8 bloques, menos a sí mismo: regeneración XXI 2 s. | Solo al más cercano, a 6: regeneración 4 s. | 24 letras de encantamiento sobre el curado | grande | Modelo de onda | La onda de Vacuum Wave |
| `substitution` | Humo, invisible 6 s sin partículas, salta hasta 10 bloques por lado y deja un tronco 2 s, que se va con otro humo. | Salto al azar de 5 a 10 bloques. | Humo; falta el tronco | media | Modelo pequeño | `JutsuVisual` en el origen; falta poder no dibujar nada al llegar |

**Decidirá el usuario** (con mi recomendación):

- Igualar los cinco jutsus médicos al datapack, también en la experiencia de Medicina que hoy no dan. Sí.
- `mystical_palm` con su espera de 5 ticks. Sí, probándolo.
- Tronco de pie y de 1,6 de alto; el del datapack es un cubo que flota. Sí.
- Sustitución: seguir saltando de 5 a 10 bloques. En el datapack puede caer al lado. Sí.
- Añadir la técnica de curación del sello de la Fuerza de un Centenar, que falta. Como tarea aparte.

### Tanda 3. Madera de combate (4)

**Estado (2026-12-26):** aprobada por el usuario, escrita y probada en NeoForge y Fabric, con uno y dos jugadores (DJT-431 a 435). La tabla describe cómo estaban antes.

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `wood_dome` | La misma cúpula de 9 × 6 × 9, en madera de roble. Pide pisar suelo. No caduca. | Muro plano de 5 × 4, sobre quien lanza. | Bloques de troncos de roble | grande | Bloques y partículas | La cúpula de la tanda 1 |
| `great_spear_tree` | Un pincho de madera de 3 × 7 × 3, con una base enterrada, sale bajo el enemigo más cercano, a 10 bloques. Lo deja dentro y lo asfixia. No caduca. | Un solo bloque a 5 de distancia. | Bloques de troncos de roble | grande | Modelo y bloques | El pincho de la tanda 1 |
| `tree_bind_flourishing_burial` | Solo el más cercano, a 10 bloques: 10 s inmóvil, envuelto en partículas de roble. Sin daño. | Área de 4 alrededor: sin daño, lentitud 5 s, fatiga minera 5 s. | 24 estrellitas de golpe | media | Modelo sobre la víctima | `JutsuVisual.follow` y `FlameFit`, como el fuego negro sobre criaturas |
| `great_forest` | Un haz de ramas avanza 1,2 por tick hasta 4,6 bloques. Un golpe de 12 a todos a 5 bloques. No deja hojas ni bloques. Quien lanza queda quieto. | Muro plano de 5 × 4 a 3 de distancia. | Bloques de hojas de roble | grande | Modelo | `projectile` con `damageRadius` |

**Decidirá el usuario** (con mi recomendación):

- Raíces visibles en Tree Bind; el datapack solo pone partículas. Sí.
- Usar en los mudos el sonido de madera que ya suena en los otros. Sí (también en la tanda 12).

### Tanda 4. Acero (4)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `impervious_armor` | 10 s de resistencia IV y lentitud I, con trozos de yunque alrededor. Se puede encadenar sin pausa. | Resistencia 30 s, lentitud 30 s. | 24 estrellitas de golpe, y siguen al jugador | menor | Modelo en el cuerpo | `vfxAttach: body`, como Fireproof |
| `steel_projectile` | Vuela a 1,2 por tick, de 20 a 100 ticks según la afinidad de tierra. A 5 bloques, 6 cada medio segundo. No tiene modelo: solo trozos de yunque. | Proyectil a 1,7 por tick; 9 al primero que toca. | Un objeto volando: lingote de hierro | media | Modelo | Proyectil, `damageRadius`, `lifetimeByAffinity`; estela de Rock Gun |
| `steel_shield` | La misma cúpula de 9 × 6 × 9, en terracota cian. Vacía lo que hubiera dentro. Pide pisar suelo. No caduca. | Muro plano de 5 × 4 a 1 de distancia. | Bloques de hierro | grande | Bloques y partículas | La cúpula de la tanda 1 |
| `steel_spike` | Una púa de acero vuela a 1,2 por tick durante 30 ticks (unos 32 bloques). A 5 bloques, 6 cada medio segundo. | Área de 5 alrededor: daño 12, lentitud 3 s. | 24 estrellitas de golpe | grande | Modelo | Proyectil y `damageRadius` |

**Decidirá el usuario** (con mi recomendación):

- Cúpula en terracota cian, como el datapack. Sí: no regala hierro.
- Armadura de 10 s que se puede encadenar. Sí.

### Tanda 5. Arena y arena de hierro (6)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `iron_sand_drizzle` | Vuela a 6 por tick, de 20 a 100 ticks según el viento. A 5 bloques, 12 cada medio segundo. Sigue la mirada. | Área de 6 alrededor: daño 10, lentitud 3 s. | 24 estrellitas de golpe | grande | Modelo | Proyectil; una sola arena negra para las tres de hierro |
| `iron_sand_wall` | No es un muro: 10 s de resistencia IV y resistencia al fuego, con arena negra girando alrededor. | Muro plano de 5 × 4 a 1 de distancia. | Bloques de hierro | grande | Modelo en el cuerpo | `buff` y `vfxAttach: body`, como Wind Cloak |
| `iron_sand_wave` | Una ola avanza 0,36 por tick, de 20 a 100 ticks según el viento. A 3 bloques, 12 cada medio segundo. Sigue la mirada, no el suelo. | Proyectil a 1,6 por tick; 9 al primero que toca. | Un objeto volando: pepita de hierro | media | Modelo | `projectile` como `rising_water_slicer` |
| `sand_binding_coffin` | Solo el enemigo más cercano, a 10 bloques: 5 s inmóvil, cubierto de arena. Sin daño. | Área de 4 alrededor: daño 8, lentitud 8 s, debilidad 8 s. | 24 estrellitas de golpe | media | Modelo sobre la víctima | El agarre de una víctima de Tree Bind (tanda 3) |
| `sand_waterfall_funeral` | Solo el más cercano, a 10 bloques: 5 s inmóvil bajo la arena y dos golpes de 6, al segundo 1 y al 3. | Área de 8 alrededor: daño 15, lentitud 5 s. | 24 estrellitas de golpe | media | Modelo sobre la víctima | El ataúd de arena, cerrándose |
| `sand_wave` | La ola de hierro en arena normal: avanza 0,36 por tick. A 3 bloques, 6 cada medio segundo. | Área de 6 alrededor: daño 8, lentitud 4 s. | 24 estrellitas de golpe | grande | Modelo | La ola de hierro con otra textura |

**Decidirá el usuario** (con mi recomendación):

- Cobrar arena. No: en el datapack está roto y nunca se cobra.
- Espera de los tres proyectiles: 200, lo que escribió el autor, o 20-100, lo que pasa de verdad. 200.
- Olas por el suelo en vez de seguir la mirada. Sí.
- Iron Sand Drizzle a 3 por tick en vez de 6, para que se vea. Sí.

### Tanda 6. Cristal (4)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `crystal_needles` | Tres agujas a la vez, a 1 bloque por tick durante 25 ticks (unos 22 bloques). A 8 bloques, 6 cada medio segundo. Atraviesan a la gente. | Proyectil a 1,6 por tick; 8 al primero que toca. | Un objeto volando: fragmento de amatista | media | Modelo | `projectile` con `damageRadius`; falta lanzar tres |
| `crystal_wall` | Muro de cristal magenta a 2 bloques: 3 × 4; con más afinidad de tierra, 5 × 4 y 7 de ancho con doble fila, la de atrás de 7 de alto. Pide pisar suelo. No caduca. | Muro plano de 7 × 5 a 1 de distancia. | Bloques de amatista | media | Modelo y bloques | `rise` de Earth Wall con sus tres tamaños |
| `jade_crystal_prison` | Un pincho macizo de cristal magenta y morado (caja de 4 × 6 × 5, 46 bloques) atrapa al enemigo más cercano, a 10 bloques. Fatiga minera 3 s. Sin daño. Pide pisar suelo. No caduca. | Muro plano de 3 × 3 a 2 de distancia. | Bloques de amatista | grande | Modelo y bloques | `prison`; falta la forma por capas |
| `the_gods_crossing` | Una línea avanza 1 bloque por tick, unos 12 bloques, y deja unos 13 racimos de amatista a un bloque del suelo. A 8 bloques, 6 cada medio segundo. Quien lanza queda quieto. Pide pisar suelo. | Área de 8 alrededor: daño 14, lentitud 4 s. | 24 estrellitas de golpe | grande | Modelo | `projectile` con `followGround` y el rastro de bloques de Frozen Waste |

**Decidirá el usuario** (con mi recomendación):

- Gods' Crossing por el suelo. Sí.
- Velocidad real de 1 por tick, aunque el autor quizá quería 12. Sí.
- Muro recto y desde el suelo, como Earth Wall. Sí.
- Que la prisión no borre lo que hay alrededor. Sí.

### Tanda 7. Lava y barro (6)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `intense_flow` | Una corriente de lava avanza 0,36 por tick, unos 10 bloques, y deja de 10 a 14 fuentes de lava. A 5 bloques, 24 cada medio segundo (hasta 96). Quien lanza queda quieto 1 s. | Área de 8 alrededor: daño 13, lentitud 4 s. | 24 estrellitas de golpe | grande | Modelo | `projectile` con `followGround` y el rastro de bloques de Frozen Waste |
| `lava_snake_bullet` | Serpiente de lava a 0,36 por tick, de 20 a 100 ticks según el fuego (6 a 35 bloques). Prende suelo y seres a 3 bloques; no hace más daño. Atraviesa a la gente. | Proyectil a 1,5 por tick; 9 al primero que toca. | Un objeto volando: crema de magma | media | Modelo animado | Basta con datos: `projectile` y los fotogramas del dragón de fuego como método |
| `raining_debris` | De 2 a 10 tandas de tres rocas de lava, una cada 2 s, que caen de 50 bloques de altura en 7 s, hasta a 20 bloques de distancia. A 5 bloques, 12 y fuego. Dejan magma y fuego, y rompen lo que hubiera. | Área de 6 alrededor: daño 10, lentitud 3 s. | 24 estrellitas de golpe | grande | Modelo | `NinjaProjectile` hacia abajo, como Tengai Shinsei; falta la familia «caída» |
| `landslide` | Tres frentes de barro avanzan 0,5 por tick, unos 16 bloques. A 3 bloques, 6 cada medio segundo (unos dos golpes). Pide pisar suelo. | Área de 6 alrededor: daño 10, lentitud 5 s. | 24 estrellitas de golpe | grande | Modelo | Ola a ras de suelo |
| `mud_doll` | Una criatura de barro defiende a quien lanza 10 s y se deshace. Pide pisar suelo y alguien a 10 bloques. | Área de 5 alrededor: daño 12, lentitud 4 s. | 24 estrellitas de golpe | grande | Modelo de criatura | `summon` y la receta de `EarthGolemEntity` |
| `muddy_water_wall` | No es un muro: una ola de barro de tres frentes avanza 0,5 por tick, unos 16 bloques, y se lleva por delante a quien pille a 3 bloques. Lentitud II 6 s, sin daño. Pide pisar suelo. | Muro plano de 5 × 4 a 1 de distancia. | Bloques de barro | grande | Modelo | La ola de Landslide y `ProjectileDrag` |

**Decidirá el usuario** (con mi recomendación):

- Lava y magma: para siempre, como el datapack, o que se retiren a los 10-15 s. Que se retiren.
- Olas y corriente por el suelo. Sí.
- Que las rocas no hieran a quien las lanza. Sí.
- Espera de Lava Snake Bullet: 200 o la real, 20-100. 200.

### Tanda 8. Abrasión y fuego negro (5)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `extremely_steaming_murder` | Tres bolas de calor en triángulo a 0,84 por tick, unos 23 bloques. A 5 bloques, 12 cada medio segundo y 10 s de fuego. Si una choca, estallan las tres y rompen terreno. | Área de 6 alrededor: daño 16, debilidad 8 s, marchitar 4 s. | 24 llamas | grande | Modelo | La bola de Great Steaming, repetida tres veces |
| `great_steaming_explosive_blast` | Una bola a 1,2 por tick, unos 32 bloques. A 5 bloques, 12 y 10 s de fuego. Al chocar o acabar estalla y rompe terreno. | Proyectil a 1,6 por tick; 11 al primero que toca. | Un objeto volando: polvo de blaze | media | Modelo | `projectile`, con `great_fireball` como receta; falta la explosión |
| `multiple_falling_suns` | Tres tandas de nueve soles que caen alrededor, de 50 bloques de altura en unos 7 s. A 5 bloques, 12 y fuego. Dejan fuego en el suelo; no estallan. | Área de 7 alrededor: daño 13, lentitud 3 s. | 24 llamas | grande | Modelo | La bola anterior y la caída de Raining Debris |
| `honoikazuchi` | Fuego negro alrededor de quien lanza, en el momento: un golpe de 24 a 3 bloques y 40 s de fuego a las criaturas. No vuela. | Proyectil a 1,7 por tick; 12 al primero que toca. | Un objeto volando: carbón | grande | Reutilizar | Las lenguas de `black_flame`, puestas en corona, y `BlackBurning` |
| `kagutsuchi` | Llama negra a 1,2 por tick, unos 32 bloques. Un golpe de 24 a 3 bloques y 40 s de fuego a las criaturas. No deja fuego en el suelo. Pide pisar suelo. | Área de 6 alrededor: daño 12, debilidad 6 s, lentitud 4 s. | 24 letras de encantamiento | grande | Reutilizar y retocar | La esfera de Hinokagutsuchi, más pequeña, y `BlackBurning` |

**Decidirá el usuario** (con mi recomendación):

- Que los jutsus de fuego maten al instante a bichos pequeños y borren flechas, como el datapack. Vale también para el vapor y Judgment. Sí.
- Que las explosiones rompan terreno, como el datapack, respetando la regla del mundo. Sí.
- Que los soles no hieran a quien los lanza. Sí.
- Dejar los 7 s de caída. Sí.
- Fuego negro a los jugadores: 40 s, como a las criaturas, o unos 5 s, como acaba pasando en el datapack. 5 s.

### Tanda 9. Arcilla explosiva (7)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `c0` | Una columna de explosiones en el sitio de quien lanza, unas 400 en 5 s, de unos 13 bloques de alto. Rompe terreno y también le hiere. | Área de 10 alrededor: daño 20, lentitud 5 s. | 24 estrellitas de golpe | grande | Modelo | `JutsuVisual`; con unas 40 explosiones se logra lo mismo |
| `c1` | Pone delante una de tres figuras de arcilla, que solo cambian de aspecto. A los 5 s estalla: 12 a 3 bloques, también a quien lanza, sin romper terreno. | Proyectil a 1,5 por tick; 10 al primero que toca. | Un objeto volando: bola de arcilla | grande | Tres modelos pequeños | Pieza nueva: figura con cuenta atrás |
| `c3` | Suelta una figura grande a sus pies. A los 5 s, siete explosiones en cruz que rompen terreno. | Área de 8 alrededor: daño 16. | 24 estrellitas de golpe | grande | Modelo | La figura con cuenta atrás de C1 |
| `clay_doll` | Un doble de arcilla con la cara de quien lanza distrae a los enemigos 10 s, sin hacer daño. Al acabar, estalla y rompe terreno. Pide pisar suelo y alguien a 10 bloques. | Área de 6 alrededor: daño 14, lentitud 3 s. | 24 estrellitas de golpe | grande | Modelo de criatura | La criatura de barro de la tanda 7 |
| `exploding_palm` | Explosión inmediata delante de la mano: 6 a 4 bloques alrededor, con lava y humo. No rompe nada. | Área de 5 alrededor: daño 12. | 24 estrellitas de golpe | menor | Partículas | Partículas a 2,5 bloques, como `launchGust` |
| `explosive_landmine` | Entierra una mina que no caduca y estalla cuando casi cualquier ser se acerca a 5 bloques. A los 20 minutos también la dispara quien la puso. Rompe terreno. Pide pisar suelo. | Área de 4 alrededor: daño 10, lentitud 3 s. | 24 estrellitas de golpe | grande | Modelo pequeño | `ExplosiveTagEntity` |
| `landmine_fist` | 30 ticks para golpear; al dar, explosión de TNT sobre la víctima, que también hiere a quien golpea. Si falla, espera 30 ticks; si acierta, 200. | 60 ticks para golpear; 12 de daño. | Estrellitas de golpe en la mano | media | Modelo en la mano | `primed_strike`; falta el estallido |

**Decidirá el usuario** (con mi recomendación):

- Que rompan terreno como el datapack, respetando la regla del mundo. Sí.
- Que puedan herir a quien las lanza. Sí, aunque C0 a sus pies casi siempre lo mata.
- C0 con unas 40 explosiones en vez de 400: mismo daño y menos carga. Sí.
- Que la mina asome un poco; en el datapack es invisible. Sí.

### Tanda 10. Tormenta, tifón y velocidad (7)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `laser_circus` | Un rayo blanco a 2,4 por tick durante hasta 200 ticks. A 5 bloques, 12 cada medio segundo. Atraviesa a la gente. Quien lanza queda clavado hasta 1 s. | Proyectil a 1,8 por tick; 11 al primero que toca. | Un objeto volando: vara del End | media | Modelo | Solo datos y modelo: `projectile` |
| `thunder_cloud_inner_wave` | Una nube de tormenta rodea y sigue a quien lanza 10 s. A 5 bloques, 12 cada 2 s. | Área de 6 alrededor: daño 10, lentitud 3 s. | 24 chispas | media | Modelo en el cuerpo | `vfxAttach: body` y un campo que acompañe |
| `weather_manipulation` | Cambia el tiempo de todo el mundo: si llueve, despeja; si no, tormenta. Sin daño ni objetivo. Truena. | Área de 8 alrededor: daño 14, lentitud 4 s. | 24 chispas | grande | Partículas y sonido | Nada; hace falta una familia nueva y pequeña |
| `consecutive_bursting_strong_winds` | Empuja un segundo, 1 bloque por tick, a todos los que estén a 10 bloques: hacia la espalda de cada uno, mire donde mire. Sin daño. Quien lanza queda clavado 2 s. Pide a alguien cerca. | Área de 6 alrededor: daño 10, lentitud 4 s. | 24 salpicaduras | media | Partículas | Falta la pieza de empuje; sirve después para kenjutsu |
| `great_consecutive_bursting_extreme_winds` | Un tornado avanza 0,2 por tick, unos 15 bloques. A 5 bloques, 6 cada medio segundo. No empuja. Sigue la mirada. | Área de 8 alrededor: daño 14, lentitud 5 s. | 24 salpicaduras | grande | Modelo | `projectile` con `followGround`; sirve luego para Insectos y la espada |
| `instantaneous_movement` | Quien lanza espera quieto mientras un punto invisible avanza hacia donde mira, 2 bloques por tick, hasta un muro o agua, y aparece allí con caída lenta 2 s. El límite de 60 ticks está escrito, pero no funciona. | Salto al azar de 6 a 14 bloques. | Chispas al salir y al llegar | grande | Partículas | El salto dirigido de `PhaseShiftAbility` |
| `shadowless_flight` | Invisible 2 s, velocidad XI y salto I 6 s, prisa III 5 s. | Velocidad 20 s, salto 20 s, invisible 20 s. | 24 chispas | media | Partículas | Basta un golpe de aire y sus dos sonidos |

**Decidirá el usuario** (con mi recomendación):

- Salto dirigido con un máximo de 120 bloques, que es lo que quiso el autor, y cobrado al lanzar. Sí.
- Que el viento empuje siempre lejos de quien lanza. En el datapack depende de hacia dónde mire la víctima. Sí.
- Tornado por el suelo en vez de seguir la mirada. Sí.
- Que el jutsu del tiempo cambie el de todo el servidor. Sí: además es lo que necesita Kirin.
- La nube hiere a los no-muertos cuatro veces más por una errata del datapack. No copiarla.

### Tanda 11. Vapor, oscuridad e insectos (8)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `boiling_mist_dragon` | Dragón de vapor a 0,36 por tick, de 20 a 100 ticks según el fuego (6 a 35 bloques). A 5 bloques, 6 cada medio segundo. Al chocar o acabar estalla y rompe terreno. | Proyectil a 1,5 por tick; 10 al primero que toca. | Un objeto volando: crema de magma | media | Modelo animado | El dragón de fuego como receta; falta el estallido |
| `erupting_propulsion_fist` | Un chorro de vapor de medio segundo a 1,2 por tick, unos 7 bloques. Un golpe de 12 a 5 bloques. No hace falta golpear. | 60 ticks para golpear; 12 de daño. | Llamas en la mano | grande | Modelo | Drilling Air Bullet y su humo |
| `meltdown` | Chorro lento de vapor: unos 10 bloques a 0,36 por tick. A 3 bloques, 10 s de fuego, sin más daño. Al chocar o acabar estalla y rompe terreno. | Área de 6 alrededor: daño 12, debilidad 6 s, fatiga minera 6 s. | 24 llamas | grande | Modelo | El chorro anterior |
| `skilled_mist` | 10 s de vapor a los pies de quien lanza, que lo sigue. Prende 10 s, una vez, a quien entre a 3 bloques. | Área de 8 alrededor: daño 14, debilidad 8 s, lentitud 6 s. | 24 llamas | grande | Modelo en el suelo | Hidden Mist como receta; falta que `field` siga al jugador y prenda |
| `inhaling_maw` | Durante 10 s absorbe los jutsus que pasen a 8 bloques. Cada vez resta 160 de chakra y devuelve 100 por jutsu, así que uno solo sale a pérdida. No cobra si no absorbe. | Área de 5 alrededor: daño 8, debilidad 8 s, lentitud 5 s. | 24 nubes | grande | Modelo en la mano | Nada: Preta Path en el mod no absorbe jutsus. Pieza nueva para los dos |
| `judgment` | Llama azul a 1,2 por tick, unos 26 bloques. Prende 5 s a 3 bloques y atraviesa a la gente; no hace otro daño. | Proyectil a 1,6 por tick; 10 al primero que toca. | Un objeto volando: carbón | media | Modelo | `projectile` con `fireTicks`; falta una estela azul |
| `insect_sphere` | Solo el más cercano, a 10 bloques: lo clava 5 s y le da tres golpes de 6. Por un nombre mal escrito, en el datapack no termina nunca. | Área de 4 alrededor: sin daño, lentitud 5 s, debilidad 5 s. | 24 letras de encantamiento | media | Modelo sobre la víctima | El agarre de una víctima de Tree Bind (tanda 3) |
| `insect_tornado` | Un tornado de insectos avanza 0,36 por tick, unos 20 bloques. A 5 bloques, 6 cada medio segundo (unos tres golpes). Zumba. Sigue la mirada. | Área de 6 alrededor: daño 8, lentitud 4 s. | 24 letras de encantamiento | grande | Modelo | El tornado de Great Consecutive |

**Decidirá el usuario** (con mi recomendación):

- Insect Sphere: que acabe a los 5 s. En el datapack no termina nunca por una errata. Sí.
- Tornado de insectos por el suelo, igual que el de viento. Sí.
- Absorber jutsus, y arreglar a la vez Preta Path, que en el mod no absorbe. Sí.
- Inhaling Maw: cobrar 160 una sola vez y dar 100 por jutsu. Copiado tal cual, absorber uno hace perder chakra. Sí.
- Que no absorba muros, túneles ni jutsus propios. Sí.
- Que los estallidos del vapor rompan terreno, respetando la regla del mundo, pero no hieran a quien los lanza. Sí.

### Tanda 12. Madera de construcción (4)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `spontaneous_tree_summoning` | Un roble brota donde mira, hasta a unos 250 bloques. Si no hay nada delante, sale en el aire. | Muro plano de 3 × 8 a 2 de distancia. | Bloques de troncos de roble | grande | Bloques y partículas | El mismo árbol |
| `nativity_of_a_world_of_trees` | Hasta 24 robles de tres formas brotan en un cuadrado de 40 bloques de lado, separados 8. Pide pisar suelo. | Muro plano de 9 × 6 a 4 de distancia. | Bloques de hojas de roble | grande | Bloques y partículas | Un árbol, compartido con el siguiente |
| `four_pillar_prison` | Jaula de abeto pelado de 5 × 5 × 5 sobre el enemigo más cercano, a 10 bloques, con vallas y algún hueco de 1 × 1. No caduca. | Muro plano de 5 × 5 a 2 de distancia. | Bloques de troncos de roble | grande | Modelo y bloques | `prison`; falta dibujar las paredes |
| `four_pillar_house` | Coloca una casa de 17 × 8 × 7 con dos camas, tres cofres vacíos y mesa de trabajo, con la puerta hacia quien lanza. Vacía el sitio. | Muro plano de 7 × 5 a 3 de distancia. | Bloques de troncos de roble | grande | Bloques | La carga de construcciones de `GodTreeService`; falta subirla por capas |

**Decidirá el usuario** (con mi recomendación):

- Que la casa no se levante si hay cofres en medio. Sí.
- Árbol: ni en el aire ni a más de 64 bloques. Sí.
- Jaula con barrotes completos, sin huecos. Sí.

### Tanda 13. Taijutsu y kenjutsu (9)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `chakra_enhanced_strength` | 60 ticks para golpear; el golpe hace 12. | 60 ticks para golpear; 8 de daño. | Letras de encantamiento en la mano | menor | Partículas | `primed_strike`, como hoy |
| `cherry_blossom_impact` | Tres explosiones de TNT bajo los pies, con quien lanza protegido y clavado en el sitio. Rompe terreno. | Área de 6 alrededor: daño 14, lentitud 4 s. | 24 letras de encantamiento | grande | Partículas | Los trozos de suelo de Shinra Tensei |
| `crimson_drizzle` | Una explosión de TNT a los pies, igual de protegido. | Área de 4 alrededor: daño 8, lentitud 3 s. | 24 letras de encantamiento | grande | Partículas | La anterior, en pequeño |
| `heavenly_foot_of_pain` | Sube 8 bloques, baja en picado y, al caer, hace 6 a todos a 4 bloques y los pone 3 bloques más arriba. No hay que golpear. | 60 ticks para golpear; 11 de daño. | Letras de encantamiento alrededor | grande | Partículas | `Lift` y las grietas de Tunnelling; falta el golpe al caer |
| `assassination_technique` | Espada en mano, 60 ticks para golpear. El golpe da 6 a hasta tres enemigos a 3 bloques. Se cobra al acertar; fallar cuesta 60 ticks de espera. | Área de 3 alrededor: daño 8. | 24 letras de encantamiento | media | Partículas | `sweep_attack`; `primed_strike` |
| `chakra_shock_slash` | Espada en mano, 60 ticks para golpear. Un tajo de chakra celeste da 6 más a la víctima. Se cobra al acertar. | Área de 4 alrededor: daño 8. | 24 letras de encantamiento | media | Modelo | Un tajo celeste para tres técnicas |
| `chakra_shockwave_slash` | Espada en mano y acertar el golpe. Empuja 20 bloques a los que estén cerca, hacia la espalda de cada uno. Sin daño propio. | Área de 6 alrededor: daño 10. | 24 letras de encantamiento | media | Modelo | El tajo anterior, más grande, y el empuje de la tanda 10 |
| `dancing_blade_risk` | Con espada, embiste solo: 1 bloque por tick, unos 10. Da 6 al primero que encuentra y para. | Área de 4 alrededor: daño 6. | 24 letras de encantamiento | grande | Partículas | La embestida del Rasengan |
| `secret_sword_snowstorm_beheading` | Espada en mano y acertar el golpe. Deja a los pies de quien lanza un tornado de nieve quieto de 10 s, que hiere y empuja a 5 bloques. Con 100 de chakra basta, pero gasta hasta 1.000. | Área de 6 alrededor: daño 14. | 24 letras de encantamiento | grande | Modelo | El tornado y el empuje de la tanda 10 |

**Decidirá el usuario** (con mi recomendación):

- Que el daño del jutsu se sume de verdad al golpe. Hoy parece que solo cuenta el mayor de los dos. Sí.
- Exigir espada y cobrar al acertar, como el datapack. Sí.
- La Ventisca pide 100 de chakra, pero gasta hasta 1.000. Mantenerlo y avisarlo en la descripción.
- Dancing Blade Risk solo en horizontal, para que no sirva para volar. Sí.
- Que Cherry Blossom Impact y Crimson Drizzle rompan terreno, respetando la regla del mundo. Sí.
- Heavenly Foot of Pain: empujón hacia arriba en vez de teletransporte, que puede meter a alguien en un bloque. Sí.

### Tanda 14. Yin-yang, polvo y sellos (8)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `creation_of_all_things` | Cura del todo a cualquier ser vivo a 8 bloques, también a quien lanza y a enemigos: vida, hambre, efectos y fatiga. Exige chakra de los Seis Caminos. | Solo al más cercano, a 8: regeneración 3 s, absorción 30 s. | 24 motas de portal sobre el curado | media | Modelo breve | La curación de grupo de la tanda 2 |
| `six_paths_cross_lantern` | Ocho cubos negros en X caen y estallan al segundo como TNT, y rompen terreno. Quien lanza queda protegido 2 s y clavado 1 s. Exige chakra de los Seis Caminos. | Área de 6 alrededor: daño 18, lentitud 4 s. | 24 motas de portal | grande | Modelo | `JutsuVisual` y un temporizador |
| `sword_of_nunoboko` | No se lanza: con ella en la mano, cada golpe gasta 200 y suma 12 e inmoviliza 1 s. Sin espera. | 60 ticks para golpear; 14 de daño. | Motas de portal en la mano | media | Modelo en la mano | Un arma del mod, como las de kenjutsu |
| `truth_seeking_scorched_earth` | Un orbe a 1,2 por tick. A 5 bloques, un golpe de 24. Atraviesa a la gente y no caduca: vuela hasta un muro o agua. | Proyectil a 1,4 por tick; 16 al primero que toca. | Un objeto volando: carbón | media | Modelo | Solo datos y modelo: `projectile` |
| `detachment_of_the_primitive_world` | Primer lanzamiento: dibuja un cubo de luz delante, que sigue la mirada y no caduca. Segundo: borra una caja de unos 5 × 6 × 5, que se deforma según hacia dónde se mire, y hace 24 a 5 bloques. Agacharse lo cancela gratis. | Área de 10 alrededor: daño 22, lentitud 6 s, debilidad 6 s. | 24 llamas | grande | Modelo | Cubo propio; falta la técnica en dos pasos |
| `four_red_yang_formation` | Un cubo de barreras de 21 × 21 × 21 durante 60 s. Al ponerse y al quitarse borra todo lo que haya dentro. | Muro plano de 5 × 4, sobre quien lanza. | Bloques de cristal rojo | grande | Modelo | `PrisonCages`, que devuelve el terreno |
| `four_symbols_seal` | Abre 6 s para sellar una bestia usando su chakra. Si no se sella nada, la espera vuelve a cero. | Área de 6 alrededor: daño 6, lentitud 5 s, debilidad 5 s. | 24 destellos blancos | grande | Modelo breve en el suelo | Enlazar con `SealingService` |
| `reverse_four_symbols_sealing` | Deja un sello que no caduca. Al morir, tres explosiones de TNT, y se gasta. Pide también Yin 400. | Área de 8 alrededor: daño 16, debilidad 6 s. | 24 destellos blancos | grande | Modelo breve al lanzar y al morir | El dibujo del sello anterior |

**Decidirá el usuario** (con mi recomendación):

- Cubo de polvo fijo de 5 × 5 × 5 que hiera solo dentro. En el datapack el hueco no coincide con el dibujo. Sí.
- Que el cubo respete cofres y bloques irrompibles, y que lo borrado no suelte nada. Sí.
- Exigir chakra de los Seis Caminos en Creation of All Things y Six Paths Cross Lantern. Sí.
- Que los cubos de Cross Lantern rompan terreno, respetando la regla del mundo. Sí.
- Sword of Nunoboko: que sea un arma de verdad. Sí.
- Truth-Seeking Scorched Earth: límite de 120 bloques; el datapack no pone ninguno. Sí.
- Four Red Yang Formation: no borrar lo que haya dentro ni el suelo. Sí.
- Hacer antes, en ticket aparte, que las bestias suelten su chakra. Sin eso Four Symbols Seal no sirve de nada. Sí.
- Que las explosiones al morir rompan terreno, como el datapack. Sí.

### Tanda 15. Genjutsu (6)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `bringer_of_darkness` | Un enemigo a 10 bloques: unos 12 s ciego, con tinta en los ojos. Debían ser 10; un nombre equivocado lo alarga. | Área de 6 alrededor: sin daño, ceguera 8 s, lentitud 6 s. | 24 humo | media | Pantalla | Efectos del chat de ojos |
| `flower_hill` | Un enemigo a 10 bloques queda clavado bajo unas lilas; a los 1,5 s recibe 12. No ciega. | Área de 6 alrededor: sin daño, ceguera 6 s, lentitud 6 s. | 24 humo | grande | Pantalla y modelo | Efectos del chat de ojos |
| `hundred_blooming_flowers` | Hasta cinco enemigos a 10 bloques: 9 s ciegos entre pétalos rosas. Pueden moverse. | Área de 7 alrededor: sin daño, ceguera 8 s, debilidad 6 s. | 24 humo | media | Pantalla y partículas | Efectos del chat de ojos |
| `paralysis` | Hasta tres enemigos a 10 bloques clavados 10 s, sin poder girar. Sí pueden atacar. | Área de 5 alrededor: sin daño, lentitud 6 s, debilidad 6 s. | 24 humo | menor | Pantalla | Efectos del chat de ojos |
| `phantom_sound_chains` | Pide la flauta en la mano y no gasta chakra. Un enemigo a 20 bloques: 10 s ciego e inmóvil, con una melodía. | Área de 5 alrededor: sin daño, lentitud 5 s, debilidad 5 s. | 24 letras de encantamiento | media | Pantalla | Efectos del chat de ojos |
| `unknown_fire` | Una llama falsa avanza 1,2 por tick, unos 20 bloques, y atraviesa. A quien toca a 3 bloques, 2 s inmóvil y tres golpes de 6. Solo cobra si acierta. | Área de 7 alrededor: daño 6, ceguera 6 s, debilidad 6 s. | 24 humo | grande | Pantalla y modelo | Efectos del chat de ojos; la llama azul de Judgment |

**Decidirá el usuario** (con mi recomendación):

- Resistencia de cada víctima por separado. En el datapack, un solo resistente cerca protege a todos. Sí.
- Los que resisten a medias (Sharingan, jinchūriki, genjutsu igual o mayor) caen 1 de cada 3 veces. En el datapack la tirada está rota y nunca caen. Sí.
- Elegir a la víctima más cercana; en el datapack es una cualquiera. Sí.
- Parálisis: dejar girar la cabeza. Sí.
- Unknown Fire: cobrar 120 una sola vez, no por cada víctima. Sí.
- Phantom Sound Chains: exigir la flauta, como el datapack. Sí.

## Cómo se hacen los modelos (todas las tandas)

Lo pidió el usuario el 2026-12-24: quiere inspeccionarlos mientras se hacen, con el mismo flujo que los elementales básicos
(`handoff_modelos_por_elemento.md` apartado 3 y `tools/modelos/README.md`, «Modelar en Blockbench»).

1. Al empezar, se crea la pestaña con el nombre del jutsu y se deja delante. Se avisa al hub con ese nombre, y otra vez al terminar.
2. Se monta ahí por grupos con nombre (base, pinchos, trozos…), no de golpe. Un script puede calcular medidas; las piezas se crean en Blockbench.
3. La textura se aplica en la pestaña, y las correcciones tras una foto se hacen en esa misma pestaña.
4. El JSON del juego y el `.bbmodel` salen de Blockbench. `a_bbmodel.py` es solo para fotogramas derivados de un modelo ya hecho ahí.
5. Antes de cada cambio se mira si el usuario ha tocado la pestaña; si la ha tocado, se parte de lo suyo. No se cierra ninguna.
6. Cada commit de un modelo lleva sus `.bbmodel`, uno por fotograma y con la textura final dentro.

## Estado del hielo (2026-12-25)

Los cinco están hechos y vistos en los dos loaders. Falta que el usuario los pruebe y los dé por buenos.

- **Frozen Waste (DJT-409):** los picos, en Blockbench. **Ice Golem (DJT-410):** cuerpo propio con púas; levanta el brazo al tirar.
- **Desvío del datapack, aprobado por el usuario (DJT-411):** Preta absorbe `blizzard` (+100 de chakra) y la ráfaga desaparece entera. En el datapack no la
  absorbe. `frozen_waste` sigue sin absorberse.
- **Desvío del datapack, pedido por el usuario (DJT-412):** los tres se apuntan. Blizzard y Frozen Waste hieren solo a quien tocan; Ice Spear sale bajo
  aquel a quien se mira. En el datapack herían a todo lo que hubiera a 5 bloques, y el pincho iba al más cercano.
- **Lo mismo en `rock_gun`, `rising_water_slicer`, `water_severing_wave`, `wind_torpedo` y `kirin` (DJT-413):** se apuntan, con el daño total de antes. La
  tabla está en `development_log.md`.
- **Desvío del datapack, aprobado por el usuario (DJT-414, 415 y 416):** ya no quedan cubos de hielo compacto. Ice Spear deja su abanico, Ice Rock Dome es
  una cúpula de placas y Frozen Waste deja sus picos. Son un bloque propio, macizo, que no suelta nada y se derrite solo: a los 30, 30 y 10 segundos. En el
  datapack no caducan. El hielo que ya hubiera en un mundo no se toca.
- **Decidido por el usuario:** Blizzard brilla de noche, como los demás proyectiles. Ice Spear toma la luz del sitio.
- **`arte-ojos` unida (1ccced9):** el daño de los proyectiles es de `shooter()`.
