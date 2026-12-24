# Los 89 jutsus sin modelo propio

**Estado:** propuesta del 2026-12-24 (DJT-400). No se ha cambiado nada del mod. Falta la aprobación del usuario.

Comparado leyendo el datapack y el código del mod. **Nada de esto está probado en partida.**

## 1. Resumen

- **Comportamiento frente al datapack:** 52 con diferencia grande, 25 media, 11 menor y 1 igual (`healing`).
- **Arte:** 67 necesitan modelo, a 11 les bastan partículas, 3 se hacen con bloques, 2 reutilizan el fuego negro y 6 son de pantalla.
- **Por qué:** estos jutsus se añadieron de golpe (DJT-092 a 111) con versiones aproximadas. Nadie las había revisado.
- **Consecuencia:** en casi todos hay que arreglar primero lo que hacen. Un modelo de ola no sirve en un jutsu que hoy no avanza.

## 2. Orden propuesto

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

## 3. Primera tanda: hielo

Bocetos: `build/bocetos_tanda1/` (no van en el commit; hay copia en la carpeta de notas, `jutsus_tanda1_hielo/`). Son cubos propios dibujados fuera del juego, con una persona de 1,8 bloques al lado.

El investigador ha comparado los cinco con la obra: ficha 3.63 de `INVESTIGACION_VISUAL_NARUTO.md`, todavía sin commit en la carpeta principal. **Color:** blanco con celeste; el azul medio, solo en la sombra.

| Jutsu | Medidas en bloques | Cómo entra | Cuánto dura | Cómo acaba | En la obra |
|---|---|---|---|---|---|
| Blizzard | 2,7 ancho × 2,3 alto × 3,7 largo | Nace a la mitad de tamaño y crece en 0,25 s | 1,5 s; avanza unos 10 bloques | Se deshace en copos | Ráfaga de nieve sin animal. El dragón de Dotō es negro y es otra técnica |
| Frozen Waste | 2,9 × 1,4, más una fila de hielo de 1 × 1 | Los picos brotan del suelo | 0,75 s; avanza 4-5 bloques | Los picos se rompen; la fila se queda | Lo más parecido: columnas de hielo en fila. Sin equivalente exacto |
| Ice Golem | 1,2 ancho × 2 alto | Sale del suelo en 0,5 s | Hasta que muere | Se rompe en trozos; no suelta nada | No se ha encontrado; diseño libre |
| Ice Rock Dome | 9 × 6 × 9; hueco de 7 × 5 × 7 | Sube por capas en 0,6 s | No caduca | Se pica | De Haku: redonda, de placas irregulares, casi transparente |
| Ice Spear | Abanico de 5,5 × 7; quedan 41 bloques | Sube bajo el enemigo en 0,5 s | Los bloques no caducan | El abanico se rompe; los bloques se pican | De Haku: muchos pinchos finos en abanico |

**Lo que hacen**, igual que en el datapack: la columna «En el datapack» de la sección 5. En Blizzard y Frozen Waste, quien lanza queda quieto mientras avanza la ráfaga, hasta 1 s. Los tiempos de entrada son propuesta mía, porque el datapack coloca los bloques de golpe.

### Lo que decide el usuario

1. **¿Forma propia para la cúpula y la lanza?** Las construcciones del datapack llevan el nombre de ProfTechnic. *Recomiendo* forma propia, con sus medidas y su efecto. Valdría también para la madera, el acero, el cristal y la casa.
2. **¿Cúpula con cristal?** *Recomiendo* marcos de hielo compacto y placas de cristal claro, para ver fuera. El datapack usa solo hielo compacto, que es opaco.
3. **¿La lanza deja los bloques?** *Recomiendo* que sí, como el datapack: la víctima queda dentro y se asfixia. La otra opción es que se rompa a los 3 s y haga daño directo.
4. **¿Frozen Waste por el suelo?** *Recomiendo* que sí. En el datapack sigue la mirada y deja la fila flotando a un bloque del suelo.
5. **¿Alcance corto de Frozen Waste?** *Recomiendo* 4-5 bloques, como se juega hoy el datapack. Parece un fallo suyo: resta el tiempo dos veces, y sin él llegaría a unos 10.
6. **¿Golem con aspecto propio?** *Recomiendo* el del boceto, con el comportamiento del golem de nieve del juego. El datapack usa ese golem tal cual, sin calabaza.
7. **¿Sonidos?** El datapack no pone ninguno en estos cinco. *Recomiendo* los de nieve y cristal del propio Minecraft.
8. **¿Esperas del datapack en las 15 tandas?** *Recomiendo* que sí. Difieren en 72 de los 89 (sección 4).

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
- **`secret_sword_snowstorm_beheading`** gasta 1.000 de chakra en el datapack y 100 en el mod.

**Fallos que se repiten:**

- **Salen alrededor en vez de avanzar o caer:** `blizzard`, `frozen_waste`, `steel_spike`, `iron_sand_drizzle`, `sand_wave`, `the_gods_crossing`, `intense_flow`, `raining_debris`, `landslide`, `extremely_steaming_murder`, `multiple_falling_suns`, `kagutsuchi`, `great_consecutive_bursting_extreme_winds`, `meltdown`, `insect_tornado`, `unknown_fire`.
- **No se lanzan sin nadie cerca**, aunque el datapack no lo pide (37): `blizzard`, `frozen_waste`, `creation_rebirth`, `regenerative_healing`, `steel_spike`, `iron_sand_drizzle`, `sand_wave`, `the_gods_crossing`, `intense_flow`, `raining_debris`, `landslide`, `extremely_steaming_murder`, `multiple_falling_suns`, `kagutsuchi`, `c0`, `c3`, `exploding_palm`, `explosive_landmine`, `thunder_cloud_inner_wave`, `weather_manipulation`, `great_consecutive_bursting_extreme_winds`, `meltdown`, `skilled_mist`, `inhaling_maw`, `insect_tornado`, `cherry_blossom_impact`, `crimson_drizzle`, `assassination_technique`, `chakra_shock_slash`, `chakra_shockwave_slash`, `dancing_blade_risk`, `secret_sword_snowstorm_beheading`, `creation_of_all_things`, `six_paths_cross_lantern`, `detachment_of_the_primitive_world`, `four_symbols_seal`, `reverse_four_symbols_sealing`.
- **Se lanzan sin enemigo**, aunque el datapack lo exige: `four_pillar_prison`, `great_spear_tree`, `ice_spear`, `jade_crystal_prison`.
- **Falta pedir que se pise suelo** (13): `crystal_wall`, `jade_crystal_prison`, `the_gods_crossing`, `steel_shield`, `clay_doll`, `explosive_landmine`, `landslide`, `mud_doll`, `muddy_water_wall`, `kagutsuchi`, `nativity_of_a_world_of_trees`, `wood_dome`, `ice_golem`.
- **Genjutsu:** falta la resistencia de la víctima según sus ojos y su nivel.

**Esperas distintas** (72), en ticks, datapack / mod (20 ticks son 1 s):

`frozen_waste` 200 / 100 · `ice_rock_dome` 600 / 200 · `ice_spear` 600 / 100 · `mystical_palm` 5 / 100 · `regenerative_healing` 600 / 200 · `wide_healing` 1200 / 300 · `wood_dome` 600 / 200 · `great_spear_tree` 600 / 100 · `tree_bind_flourishing_burial` 600 / 100 · `great_forest` 100 / 200 · `impervious_armor` 200 / 400 · `steel_shield` 600 / 200 · `steel_spike` 400 / 200 · `iron_sand_wave` 200 / 100 · `sand_binding_coffin` 600 / 300 · `sand_waterfall_funeral` 600 / 400 · `sand_wave` 200 / 100 · `crystal_needles` 200 / 100 · `crystal_wall` 600 / 100 · `jade_crystal_prison` 600 / 200 · `the_gods_crossing` 600 / 300 · `intense_flow` 1200 / 300 · `lava_snake_bullet` 200 / 100 · `raining_debris` 400 / 200 · `landslide` 600 / 200 · `mud_doll` 800 / 300 · `extremely_steaming_murder` 600 / 400 · `multiple_falling_suns` 100 / 300 · `c1` 300 / 100 · `c3` 600 / 300 · `clay_doll` 800 / 300 · `exploding_palm` 180 / 200 · `explosive_landmine` 200 / 100 · `laser_circus` 200 / 100 · `thunder_cloud_inner_wave` 200 / 100 · `weather_manipulation` 1200 / 400 · `great_consecutive_bursting_extreme_winds` 600 / 300 · `instantaneous_movement` 200 / 100 · `shadowless_flight` 100 / 300 · `boiling_mist_dragon` 400 / 100 · `erupting_propulsion_fist` 100 / 200 · `meltdown` 600 / 300 · `skilled_mist` 1200 / 400 · `inhaling_maw` 400 / 200 · `judgment` 400 / 100 · `insect_sphere` 200 / 100 · `insect_tornado` 400 / 200 · `spontaneous_tree_summoning` 1200 / 300 · `four_pillar_prison` 2400 / 400 · `four_pillar_house` 6000 / 600 · `chakra_enhanced_strength` 200 / 100 · `cherry_blossom_impact` 600 / 300 · `crimson_drizzle` 400 / 200 · `heavenly_foot_of_pain` 400 / 150 · `assassination_technique` 200 / 60 · `chakra_shock_slash` 200 / 60 · `chakra_shockwave_slash` 200 / 60 · `dancing_blade_risk` 200 / 60 · `secret_sword_snowstorm_beheading` 1200 / 60 · `six_paths_cross_lantern` 800 / 400 · `sword_of_nunoboko` 0 / 200 · `truth_seeking_scorched_earth` 800 / 300 · `detachment_of_the_primitive_world` 2400 / 1200 · `four_red_yang_formation` 12000 / 1200 · `four_symbols_seal` 1200 / 300 · `reverse_four_symbols_sealing` 24000 / 600 · `bringer_of_darkness` 600 / 200 · `flower_hill` 800 / 200 · `hundred_blooming_flowers` 1200 / 300 · `paralysis` 600 / 200 · `phantom_sound_chains` 400 / 200 · `unknown_fire` 1200 / 300

**Fallos del datapack que no conviene copiar:** el coste de arena de `magnet` llama a un archivo que no existe y nunca se cobra; `insect_sphere` llama a su final con el nombre mal escrito y no termina.

**Por decidir en su tanda:** `truth_seeking_scorched_earth` resta el tiempo dos veces y dura la mitad, como `frozen_waste`.

## 5. Los 89, uno a uno

- **Distancias** en bloques, **velocidades** en bloques por tick, **daño** en puntos de vida (2 son un corazón).
- **Diferencia:** cuánto se aparta hoy el mod del datapack en lo que hace.
- **Arte:** «Partículas» quiere decir que no necesita modelo.

### Tanda 1. Hielo (5)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `blizzard` | Una ráfaga de nieve avanza 0,36 por tick durante 30 ticks (unos 10 bloques). A 5 bloques hace 12 cada medio segundo, inmoviliza 1 s y mata al instante a 19 criaturas (blazes, murciélagos, peces…). Hiela el agua bajo ella. | Área de 8 alrededor: sin daño, lentitud 6 s, ceguera 4 s. | 24 salpicaduras | grande | Modelo | Proyectil lento con `damageRadius` y `growTo`, como Wind Torpedo |
| `frozen_waste` | Avanza a la misma velocidad, pero solo 15 ticks (4-5 bloques), porque su contador se resta dos veces. A 5 bloques, 12 cada medio segundo. Deja una fila de hielo compacto. | Área de 5 alrededor: sin daño, lentitud 6 s. | 24 salpicaduras | grande | Modelo | Lo de la Ventisca, más un rastro de bloques |
| `ice_golem` | Invoca un golem de nieve sin calabaza, a 2 bloques, que no suelta nada. Pide pisar suelo. | Muro plano de 3 × 3 a 2 de distancia. | Bloques de nieve | grande | Modelo de criatura | `summon` y la salida del suelo de `EarthGolemEntity` |
| `ice_rock_dome` | Cúpula hueca de hielo compacto alrededor de quien lanza: 9 × 6 × 9, 121 bloques. No caduca. | Muro plano de 5 × 4, sobre quien lanza. | Bloques de hielo compacto | grande | Modelo y bloques | El mecanismo de `RisingStructure`, con forma de cúpula |
| `ice_spear` | Un pincho de hielo compacto (base de 5, alto 7, 41 bloques) sale bajo el enemigo más cercano, a 10 bloques, y lo deja dentro. No hace daño directo: asfixia. No caduca. | Un solo bloque a 5 de distancia. | Bloques de hielo compacto | grande | Modelo y bloques | El mecanismo de `RisingStructure` |

### Tanda 2. Médico y Sustitución (6)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `creation_rebirth` | Se cura quien lanza: quita efectos malos y da regeneración XI 1 s. | Solo al más cercano, a 3: regeneración 5 s, absorción 30 s, debilidad 15 s. | 24 humo sobre el curado | grande | Modelo en el cuerpo | `vfxAttach: body` |
| `healing` | Cura al más cercano, a 3 bloques: regeneración XXI 2 s. | Solo al más cercano, a 3: regeneración 2 s. | 24 letras de encantamiento sobre el curado | — | Partículas | Las verdes comunes a los cinco |
| `mystical_palm` | Cura al más cercano, a 3 bloques, con regeneración II 2 s. Se puede repetir casi sin parar. | Solo al más cercano, a 3: regeneración 3 s. | 24 letras de encantamiento sobre el curado | menor | Modelo en la mano | `vfxAttach: hand` |
| `regenerative_healing` | Se cura quien lanza: regeneración III 4 s. | Solo al más cercano, a 3: regeneración 8 s. | 24 letras de encantamiento sobre el curado | grande | Modelo en el cuerpo | El de Creation Rebirth, más suave |
| `wide_healing` | Cura a todos a 8 bloques, sin contarse a sí mismo: regeneración XXI 2 s. | Solo al más cercano, a 6: regeneración 4 s. | 24 letras de encantamiento sobre el curado | media | Modelo de onda | La onda de Vacuum Wave |
| `substitution` | Humo, invisible 6 s, salta de 5 a 10 bloques y deja un tronco 2 s, que se va con otro humo. | Salto al azar de 5 a 10 bloques. | Humo; falta el tronco | menor | Modelo pequeño | `JutsuVisual` en el origen |

### Tanda 3. Madera de combate (4)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `wood_dome` | La misma cúpula de 9 × 6 × 9, en madera de roble. Pide pisar suelo. No caduca. | Muro plano de 5 × 4, sobre quien lanza. | Bloques de troncos de roble | grande | Modelo y bloques | La cúpula de la tanda 1 |
| `great_spear_tree` | Un pincho de madera de 3 × 7 × 3 sale bajo el enemigo más cercano, a 10 bloques. | Un solo bloque a 5 de distancia. | Bloques de troncos de roble | grande | Modelo y bloques | El pincho de la tanda 1 |
| `tree_bind_flourishing_burial` | Solo el más cercano, a 10 bloques: 10 s inmóvil, envuelto en madera. | Área de 4 alrededor: sin daño, lentitud 5 s, fatiga minera 5 s. | 24 estrellitas de golpe | media | Modelo sobre la víctima | El ataúd de arena; `vfxOn: nearest` |
| `great_forest` | Una rama de madera avanza unos 5 bloques en 6 ticks. A 5 bloques, 12 cada medio segundo. No deja hojas ni bloques. | Muro plano de 5 × 4 a 3 de distancia. | Bloques de hojas de roble | grande | Modelo | Earth Dragon Blast como receta |

### Tanda 4. Acero (4)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `impervious_armor` | 10 s de resistencia IV y lentitud I, con trozos de yunque alrededor. | Resistencia 30 s, lentitud 30 s. | 24 estrellitas de golpe, y siguen al jugador | menor | Modelo en el cuerpo | `vfxAttach: body`, como Fireproof |
| `steel_projectile` | Bola de acero a 1,2 por tick, de 20 a 100 ticks según la afinidad de tierra. A 5 bloques, 6 cada medio segundo. | Proyectil a 1,7 por tick; 9 al primero que toca. | Un objeto volando: lingote de hierro | media | Modelo | Proyectil, `damageRadius`, `lifetimeByAffinity`; estela de Rock Gun |
| `steel_shield` | La misma cúpula de 9 × 6 × 9 que el hielo y la madera, en terracota cian. Pide pisar suelo. No caduca. | Muro plano de 5 × 4 a 1 de distancia. | Bloques de hierro | grande | Modelo y bloques | La cúpula de la tanda 1 |
| `steel_spike` | Una púa de acero vuela a 1,2 por tick durante 30 ticks. A 5 bloques, 6 cada medio segundo. | Área de 5 alrededor: daño 12, lentitud 3 s. | 24 estrellitas de golpe | grande | Modelo | Proyectil y `damageRadius` |

### Tanda 5. Arena y arena de hierro (6)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `iron_sand_drizzle` | Vuela a 6 por tick, de 20 a 100 ticks según el viento. A 5 bloques, 12 cada medio segundo. | Área de 6 alrededor: daño 10, lentitud 3 s. | 24 estrellitas de golpe | grande | Modelo | Proyectil; una sola arena negra para las tres de hierro |
| `iron_sand_wall` | No es un muro: 10 s de resistencia IV y resistencia al fuego, con arena negra girando alrededor. | Muro plano de 5 × 4 a 1 de distancia. | Bloques de hierro | grande | Modelo en el cuerpo | `buff` y `vfxAttach: body`, como Wind Cloak |
| `iron_sand_wave` | Ola lenta, 0,36 por tick, de 20 a 100 ticks según el viento. A 3 bloques, 12 cada medio segundo. | Proyectil a 1,6 por tick; 9 al primero que toca. | Un objeto volando: pepita de hierro | media | Modelo | Ola a ras de suelo, `damageRadius` |
| `sand_binding_coffin` | Solo el enemigo más cercano, a 10 bloques: 5 s inmóvil, cubierto de arena. Sin daño. | Área de 4 alrededor: daño 8, lentitud 8 s, debilidad 8 s. | 24 estrellitas de golpe | media | Modelo sobre la víctima | `vfxOn: nearest` y la medida de su cuerpo |
| `sand_waterfall_funeral` | Solo el más cercano: 5 s inmóvil bajo la arena y 6 de daño cada 2 s. | Área de 8 alrededor: daño 15, lentitud 5 s. | 24 estrellitas de golpe | media | Modelo sobre la víctima | El ataúd de arena, cerrándose |
| `sand_wave` | La ola de hierro en arena normal. A 3 bloques, 6 cada medio segundo. | Área de 6 alrededor: daño 8, lentitud 4 s. | 24 estrellitas de golpe | grande | Modelo | La ola de hierro con otra textura |

### Tanda 6. Cristal (4)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `crystal_needles` | Tres agujas a la vez, a 12 bloques por tick durante 25 ticks. A 8 bloques, 6 cada medio segundo. | Proyectil a 1,6 por tick; 8 al primero que toca. | Un objeto volando: fragmento de amatista | media | Modelo | Proyectil; falta lanzar tres |
| `crystal_wall` | Muro de cristal magenta de 3 × 4; con más afinidad de tierra, de 5 y de 7 de ancho con doble fila. Pide pisar suelo. | Muro plano de 7 × 5 a 1 de distancia. | Bloques de amatista | media | Modelo y bloques | `rise` de Earth Wall con sus tres tamaños |
| `jade_crystal_prison` | Encierra al enemigo más cercano, a 10 bloques, en un cristal morado de 4 × 6 × 5 sin caducidad, y lo inmoviliza 3 s. Pide pisar suelo. | Muro plano de 3 × 3 a 2 de distancia. | Bloques de amatista | grande | Modelo y bloques | `prison`, con otra forma |
| `the_gods_crossing` | Una línea que avanza 12 bloques por tick durante 15 ticks y va dejando racimos de amatista. A 8 bloques, 6 cada medio segundo. Pide pisar suelo. | Área de 8 alrededor: daño 14, lentitud 4 s. | 24 estrellitas de golpe | grande | Modelo | Proyectil a ras de suelo (`followGround`) y rastro de bloques |

### Tanda 7. Lava y barro (6)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `intense_flow` | Una corriente de lava avanza 10 bloques a 0,36 por tick y cambia el suelo por lava de verdad. A 5 bloques, 24 cada medio segundo. | Área de 8 alrededor: daño 13, lentitud 4 s. | 24 estrellitas de golpe | grande | Modelo | Ola a ras de suelo y rastro de bloques |
| `lava_snake_bullet` | Serpiente de lava a 0,36 por tick, de 20 a 100 ticks según el fuego. Prende suelo y seres a 3 bloques; no hace más daño. | Proyectil a 1,5 por tick; 9 al primero que toca. | Un objeto volando: crema de magma | menor | Modelo animado | Fotogramas y estela de Fire Dragon Flame Bullet |
| `raining_debris` | De 2 a 10 tandas de tres rocas de lava que caen cerca, una cada 2 s. A 5 bloques, 12 y fuego. Dejan magma y fuego. | Área de 6 alrededor: daño 10, lentitud 3 s. | 24 estrellitas de golpe | grande | Modelo | La caída del meteorito de Tengai Shinsei |
| `landslide` | Tres frentes de barro a 3 por tick durante 36 ticks. A 3 bloques, 6 cada medio segundo. Pide pisar suelo. | Área de 6 alrededor: daño 10, lentitud 5 s. | 24 estrellitas de golpe | grande | Modelo | Ola a ras de suelo |
| `mud_doll` | Una criatura de barro defiende a quien lanza 10 s y se deshace. Pide pisar suelo. | Área de 5 alrededor: daño 12, lentitud 4 s. | 24 estrellitas de golpe | grande | Modelo de criatura | El doble de arcilla con otro cuerpo |
| `muddy_water_wall` | No es un muro: una ola de barro de tres frentes que empuja y ralentiza, sin daño. Pide pisar suelo. | Muro plano de 5 × 4 a 1 de distancia. | Bloques de barro | grande | Modelo | La ola de Landslide y `ProjectileDrag` |

### Tanda 8. Abrasión y fuego negro (5)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `extremely_steaming_murder` | Tres bolas de calor a 0,84 por tick durante 30 ticks. A 5 bloques, 12 cada medio segundo y 10 s de fuego. Estallan al acabar. | Área de 6 alrededor: daño 16, debilidad 8 s, marchitar 4 s. | 24 llamas | grande | Modelo | La bola de Great Steaming, repetida tres veces |
| `great_steaming_explosive_blast` | Una bola a 1,2 por tick durante 30 ticks. A 5 bloques, 12 cada medio segundo y fuego. Estalla al acabar. | Proyectil a 1,6 por tick; 11 al primero que toca. | Un objeto volando: polvo de blaze | menor | Modelo | Proyectil, `damageRadius`; la bola de Great Fireball como receta |
| `multiple_falling_suns` | Hasta tres tandas de nueve soles que caen alrededor. A 5 bloques, 12 y fuego. | Área de 7 alrededor: daño 13, lentitud 3 s. | 24 llamas | grande | Modelo | La bola de Great Steaming y la caída de Raining Debris |
| `honoikazuchi` | Fuego negro alrededor de quien lanza, en el momento: 24 y 40 s de fuego a 3 bloques. No vuela. | Proyectil a 1,7 por tick; 12 al primero que toca. | Un objeto volando: carbón | grande | Reutilizar | `black_flame`, `BlackBurn` |
| `kagutsuchi` | Llama negra a 1,2 por tick durante 30 ticks. A 3 bloques, 24 cada medio segundo y 40 s de fuego. Pide pisar suelo. | Área de 6 alrededor: daño 12, debilidad 6 s, lentitud 4 s. | 24 letras de encantamiento | grande | Reutilizar y retocar | La esfera de Hinokagutsuchi, `BlackFireBlock`, `BlackBurn` |

### Tanda 9. Arcilla explosiva (7)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `c0` | Una columna de explosiones de 10 bloques de alto en el sitio de quien lanza, cuatro por tick durante 5 s. Rompe terreno y también le hiere. | Área de 10 alrededor: daño 20, lentitud 5 s. | 24 estrellitas de golpe | grande | Modelo | `field`; explosiones contadas, no 400 |
| `c1` | Pone delante una de tres figuras de arcilla. A los 5 s estalla: 12 a 3 bloques, sin romper terreno. | Proyectil a 1,5 por tick; 10 al primero que toca. | Un objeto volando: bola de arcilla | grande | Tres modelos pequeños | `JutsuVisual` y el temporizador |
| `c3` | Suelta una figura grande a sus pies. A los 5 s, siete explosiones en cruz que rompen terreno. | Área de 8 alrededor: daño 16. | 24 estrellitas de golpe | grande | Modelo | La colocación y la cuenta de C1 |
| `clay_doll` | Un doble de arcilla con la cara de quien lanza, que lo defiende 10 s. Al morir o acabar, estalla. Pide pisar suelo. | Área de 6 alrededor: daño 14, lentitud 3 s. | 24 estrellitas de golpe | grande | Modelo de criatura | `summon` y el renderer de `ShinobiEntity` |
| `exploding_palm` | Explosión inmediata delante de la mano: 6 a 4 bloques, con lava y humo. No rompe nada. | Área de 5 alrededor: daño 12. | 24 estrellitas de golpe | menor | Partículas | Partículas a 2,5 bloques, como `launchGust` |
| `explosive_landmine` | Entierra una mina que dura hasta 20 minutos y estalla cuando alguien se acerca a 5 bloques. Pide pisar suelo. | Área de 4 alrededor: daño 10, lentitud 3 s. | 24 estrellitas de golpe | grande | Modelo pequeño | `ExplosiveTagEntity` |
| `landmine_fist` | 30 ticks para golpear; al dar, explosión de TNT sobre la víctima. Se cobra al golpear. | 60 ticks para golpear; 12 de daño. | Estrellitas de golpe en la mano | menor | Modelo en la mano | `primed_strike`; falta el estallido |

### Tanda 10. Tormenta, tifón y velocidad (7)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `laser_circus` | Un rayo blanco a 2,4 por tick durante hasta 200 ticks. A 5 bloques, 12 cada medio segundo. | Proyectil a 1,8 por tick; 11 al primero que toca. | Un objeto volando: vara del End | menor | Modelo | Proyectil; chispas de `ImpactArcs` |
| `thunder_cloud_inner_wave` | Una nube de tormenta rodea y sigue a quien lanza 10 s. A 5 bloques, 12 cada 2 s. | Área de 6 alrededor: daño 10, lentitud 3 s. | 24 chispas | media | Modelo en el cuerpo | `vfxAttach: body` y un campo que acompañe |
| `weather_manipulation` | Cambia el tiempo: si llueve, despeja; si no, tormenta. Sin daño ni objetivo. Truena en todo el mundo. | Área de 8 alrededor: daño 14, lentitud 4 s. | 24 chispas | grande | Partículas y sonido | Nada que modelar |
| `consecutive_bursting_strong_winds` | Empuja hacia atrás a todos a 10 bloques, hasta 20 bloques en un segundo. Sin daño. | Área de 6 alrededor: daño 10, lentitud 4 s. | 24 salpicaduras | media | Partículas | `gust` y el empuje del viento |
| `great_consecutive_bursting_extreme_winds` | Un tornado avanza 0,2 por tick durante 80 ticks (16 bloques). A 5 bloques, 6 cada medio segundo. | Área de 8 alrededor: daño 14, lentitud 5 s. | 24 salpicaduras | grande | Modelo | Propelling Winds; sirve luego para Insectos y Ventisca de espada |
| `instantaneous_movement` | Salta hacia donde mira, hasta 2 bloques por tick durante 60 ticks o el primer muro. | Salto al azar de 6 a 14 bloques. | Chispas al salir y al llegar | media | Partículas | La estela de los Cuerpos Parpadeantes; falta el salto dirigido |
| `shadowless_flight` | Invisible 2 s, velocidad XI y salto I 6 s, prisa III 5 s. | Velocidad 20 s, salto 20 s, invisible 20 s. | 24 chispas | menor | Partículas | Basta un golpe de aire y sus dos sonidos |

### Tanda 11. Vapor, oscuridad e insectos (8)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `boiling_mist_dragon` | Dragón de vapor a 0,36 por tick, de 20 a 100 ticks según el fuego. Abre túnel en los bloques, 6 cada medio segundo a 5 bloques y estalla. | Proyectil a 1,5 por tick; 10 al primero que toca. | Un objeto volando: crema de magma | media | Modelo animado | El dragón de fuego como receta; `TunnelEffect` para los bloques |
| `erupting_propulsion_fist` | Un chorro de vapor de 10 ticks a 1,2 por tick (10 bloques). A 5 bloques, 12 cada medio segundo. No hace falta golpear. | 60 ticks para golpear; 12 de daño. | Llamas en la mano | grande | Modelo | Drilling Air Bullet y su humo |
| `meltdown` | Chorro lento de vapor: 10 bloques a 0,36 por tick. Quema a 3 bloques y estalla al acabar. | Área de 6 alrededor: daño 12, debilidad 6 s, fatiga minera 6 s. | 24 llamas | grande | Modelo | El chorro anterior |
| `skilled_mist` | 10 s de vapor pegado a quien lanza, que prende una vez a quien entre a 3 bloques. | Área de 8 alrededor: daño 14, debilidad 8 s, lentitud 6 s. | 24 llamas | grande | Modelo en el cuerpo | `field` y Hidden Mist |
| `inhaling_maw` | Durante 10 s absorbe los jutsus que pasen a 8 bloques y da 100 de chakra por cada uno. Solo cobra si absorbe. | Área de 5 alrededor: daño 8, debilidad 8 s, lentitud 5 s. | 24 nubes | grande | Modelo en la mano | La absorción de Preta Path |
| `judgment` | Llama azul a 1,2 por tick durante 25 ticks. Prende a 3 bloques; no hace otro daño. | Proyectil a 1,6 por tick; 10 al primero que toca. | Un objeto volando: carbón | media | Modelo | Proyectil y fuego en azul |
| `insect_sphere` | Solo el más cercano, a 10 bloques: lo clava 5 s y hace 6 cada 2 s. | Área de 4 alrededor: sin daño, lentitud 5 s, debilidad 5 s. | 24 letras de encantamiento | media | Modelo sobre la víctima | El ataúd de arena con insectos |
| `insect_tornado` | Un tornado de insectos avanza 0,36 por tick durante 60 ticks (unos 20 bloques). A 5 bloques, 6 cada medio segundo. Zumba. | Área de 6 alrededor: daño 8, lentitud 4 s. | 24 letras de encantamiento | grande | Modelo | El tornado de Great Consecutive |

### Tanda 12. Madera de construcción (4)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `spontaneous_tree_summoning` | Un roble brota donde mira, hasta el primer bloque. | Muro plano de 3 × 8 a 2 de distancia. | Bloques de troncos de roble | grande | Bloques y partículas | El mismo árbol |
| `nativity_of_a_world_of_trees` | Hasta 24 robles brotan en unos 20 bloques, de tres formas. Pide pisar suelo. | Muro plano de 9 × 6 a 4 de distancia. | Bloques de hojas de roble | grande | Bloques y partículas | Un árbol, compartido con el siguiente |
| `four_pillar_prison` | Jaula de 5 × 5 × 5 con barrotes de valla sobre el enemigo más cercano, a 10 bloques. No caduca. | Muro plano de 5 × 5 a 2 de distancia. | Bloques de troncos de roble | grande | Modelo y bloques | `prison`, con barrotes |
| `four_pillar_house` | Coloca una casa de 17 × 8 × 7 con camas, cofres y mesa de trabajo, mirando hacia donde mira quien lanza. | Muro plano de 7 × 5 a 3 de distancia. | Bloques de troncos de roble | grande | Bloques | `rise` por columnas |

### Tanda 13. Taijutsu y kenjutsu (9)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `chakra_enhanced_strength` | 60 ticks para golpear; el golpe suma 12. | 60 ticks para golpear; 8 de daño. | Letras de encantamiento en la mano | menor | Partículas | Grietas y polvo de Shinra Tensei |
| `cherry_blossom_impact` | Tres explosiones de TNT a los pies, con quien lanza protegido y un poco elevado. Rompe terreno. | Área de 6 alrededor: daño 14, lentitud 4 s. | 24 letras de encantamiento | media | Modelo breve | El suelo que levanta Shinra Tensei |
| `crimson_drizzle` | Una explosión de TNT a los pies, igual de protegido. | Área de 4 alrededor: daño 8, lentitud 3 s. | 24 letras de encantamiento | media | Partículas | La anterior, en pequeño |
| `heavenly_foot_of_pain` | Sube 8 bloques y, al caer, hace 6 a todos a 4 bloques y los lanza. No hay que golpear. | 60 ticks para golpear; 11 de daño. | Letras de encantamiento alrededor | grande | Partículas y grieta | `riseBlocks`, `effectsUntilLanding`; el suelo de Shinra Tensei |
| `assassination_technique` | Con un arma en la mano, el siguiente golpe da 6 más a tres enemigos cercanos. | Área de 3 alrededor: daño 8. | 24 letras de encantamiento | media | Partículas | `sweep_attack`; `primed_strike` |
| `chakra_shock_slash` | Con arma: el siguiente golpe suma 6 a su víctima, con destello celeste. | Área de 4 alrededor: daño 8. | 24 letras de encantamiento | media | Modelo breve | Un tajo celeste para tres técnicas |
| `chakra_shockwave_slash` | Con arma: el golpe empuja a todos a 5 bloques, hasta 20 atrás. | Área de 6 alrededor: daño 10. | 24 letras de encantamiento | media | Modelo breve | El mismo tajo, mayor |
| `dancing_blade_risk` | Con arma: embiste hacia delante hasta 10 ticks y hace 6 a quien alcance. | Área de 4 alrededor: daño 6. | 24 letras de encantamiento | grande | Partículas | La embestida del Rasengan |
| `secret_sword_snowstorm_beheading` | Con arma: el golpe abre un tornado quieto 10 s que hace 6 cada medio segundo y empuja. Pide 100 de chakra y gasta 1.000. | Área de 6 alrededor: daño 14. | 24 letras de encantamiento | grande | Modelo | El tornado de Great Consecutive |

### Tanda 14. Yin-yang, polvo y sellos (8)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `creation_of_all_things` | Cura a todos a 8 bloques y también a quien lanza; quita efectos malos, hambre y fatiga ocular. | Solo al más cercano, a 8: regeneración 3 s, absorción 30 s. | 24 motas de portal sobre el curado | media | Modelo breve | La curación de grupo de la tanda 2 |
| `six_paths_cross_lantern` | Ocho cubos negros aparecen alrededor y estallan a la vez en 1 s. Quien lanza queda protegido 2 s. | Área de 6 alrededor: daño 18, lentitud 4 s. | 24 motas de portal | grande | Modelo | `JutsuVisual` y un temporizador |
| `sword_of_nunoboko` | No se lanza: con ella en la mano, cada golpe gasta 200 y suma 12 e inmoviliza 1 s. Sin espera. | 60 ticks para golpear; 14 de daño. | Motas de portal en la mano | media | Modelo en la mano | Un arma del mod, como las de kenjutsu |
| `truth_seeking_scorched_earth` | Orbe negro y morado a 1,2 por tick durante 15 ticks (se resta dos veces). A 5 bloques, 24 cada medio segundo. | Proyectil a 1,4 por tick; 16 al primero que toca. | Un objeto volando: carbón | media | Modelo | Proyectil; cubos de Cross Lantern |
| `detachment_of_the_primitive_world` | Primer lanzamiento: dibuja un cubo de luz delante, que sigue la mirada. Segundo: borra 5 × 6 × 5 bloques y hace 24. Agacharse lo cancela. | Área de 10 alrededor: daño 22, lentitud 6 s, debilidad 6 s. | 24 llamas | grande | Modelo | Cubo propio; falta la técnica en dos pasos |
| `four_red_yang_formation` | Barrera invisible de 21 × 21 × 21 alrededor durante 60 s; después desaparece. | Muro plano de 5 × 4, sobre quien lanza. | Bloques de cristal rojo | grande | Modelo | `PrisonCages`, que devuelve el terreno |
| `four_symbols_seal` | No ataca: abre 6 s para sellar una bestia con su chakra en la mano. | Área de 6 alrededor: daño 6, lentitud 5 s, debilidad 5 s. | 24 destellos blancos | grande | Modelo breve en el suelo | Enlazar con `SealingService` |
| `reverse_four_symbols_sealing` | No ataca: queda activo y, al morir, tres explosiones. | Área de 8 alrededor: daño 16, debilidad 6 s. | 24 destellos blancos | grande | Modelo breve al lanzar y al morir | El dibujo del sello anterior |

### Tanda 15. Genjutsu (6)

| Jutsu | En el datapack | Hoy en el mod | Hoy se ve | Diferencia | Arte | Se reutiliza |
|---|---|---|---|---|---|---|
| `bringer_of_darkness` | Un enemigo a 10 bloques: 10 s ciego, con tinta en los ojos. | Área de 6 alrededor: sin daño, ceguera 8 s, lentitud 6 s. | 24 humo | media | Pantalla | Efectos del chat de ojos |
| `flower_hill` | Un enemigo atrapado bajo unas lilas; a los 1,5 s recibe 12. No ciega. | Área de 6 alrededor: sin daño, ceguera 6 s, lentitud 6 s. | 24 humo | grande | Pantalla y modelo | Efectos del chat de ojos |
| `hundred_blooming_flowers` | Hasta cinco enemigos: 9 s ciegos entre pétalos rosas. | Área de 7 alrededor: sin daño, ceguera 8 s, debilidad 6 s. | 24 humo | media | Pantalla y partículas | Efectos del chat de ojos |
| `paralysis` | Hasta tres enemigos clavados en su sitio 10 s. | Área de 5 alrededor: sin daño, lentitud 6 s, debilidad 6 s. | 24 humo | menor | Pantalla | Efectos del chat de ojos |
| `phantom_sound_chains` | Un enemigo a 20 bloques: 10 s ciego e inmóvil, con una melodía de flauta. | Área de 5 alrededor: sin daño, lentitud 5 s, debilidad 5 s. | 24 letras de encantamiento | media | Pantalla | Efectos del chat de ojos |
| `unknown_fire` | Una llama falsa avanza 1,2 por tick durante 20 ticks. A quien toca, 2 s inmóvil y 6 de daño repetido. Solo cobra si acierta. | Área de 7 alrededor: daño 6, ceguera 6 s, debilidad 6 s. | 24 humo | grande | Pantalla y modelo | Efectos del chat de ojos; la llama azul de Judgment |
