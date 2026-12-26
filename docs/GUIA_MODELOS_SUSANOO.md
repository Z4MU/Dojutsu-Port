# Guía para los modelos del Susanoo

Los modelos los hace el usuario en Blockbench; el mod los carga con `tools/modelos/susanoo_malla.py`. Esta guía dice qué necesita el mod para que un modelo entre sin tocar el diseño. Está sacada de los niveles 3 y 4 de Itachi (DJT-529 y DJT-530), los dos primeros que entraron.

## Lo imprescindible

| Cosa | Cómo |
|---|---|
| Formato | `.bbmodel` libre (*Generic Model*), con las texturas dentro del archivo |
| Hacia dónde mira | Al norte, como en Blockbench por defecto. La derecha del Susanoo queda en X positiva |
| Centro | X = 0 y Z = 0 en medio del cuerpo: ahí va de pie quien lo lleva |
| Tamaño | El que quieras: el mod lo ajusta. Importan las proporciones |
| Giros | **Libres**, en cualquier ángulo y en varios ejes. No hace falta enderezar nada |
| Giro de los grupos | **A cero.** Gira los cubos, no los grupos |
| Textura girada en una cara | Todavía no se admite: deja a cero la rotación del UV |

**Alto en el juego**, de los pies a la punta de la cabeza, sin contar llamas ni armas:

| Nivel | Etapa | Alto |
|---|---|---|
| 3 | Humanoide | 5 bloques |
| 4 | Armadura | 6 bloques |
| 5 | Cuerpo entero | 7 bloques |
| 6 | Completo | 8 a 10 bloques |

## Nombres de los grupos

El mod busca estos nombres para mover los brazos. Lo demás puede llamarse como quieras y cuenta como cuerpo.

| Grupo | Qué lleva dentro | Dónde va su punto de giro |
|---|---|---|
| `brazo_sup_der`, `brazo_sup_izq` | Del hombro al codo, y dentro el antebrazo | En el hombro |
| `antebrazo_sup_der`, `antebrazo_sup_izq` | Del codo a la mano, con la mano | En el codo |
| `brazo_inf_…` y `antebrazo_inf_…` | Lo mismo, para los dos brazos de abajo | Igual |
| `brazo_der`, `brazo_izq`, `antebrazo_der`… | Si solo hay dos brazos, valen sin `sup` | Igual |
| El arma, dentro de su mano (`espada_totsuka`, `escudo_yata`, `llama_arma`) | Solo el arma | En el puño: hacia ahí se encoge donde no cabe |
| `llamas` | Planos de llama; se ven por los dos lados | Da igual |

- **El punto de giro es lo más importante.** Si no está en el hombro o en el codo, el brazo se separa del cuerpo al moverse.
- `der` e `izq` son los lados del Susanoo, no los de quien lo mira.
- Cada arma, en un grupo propio. Dime cómo se llama el grupo y a qué mano va.
- Si un arma tiene dos formas, un grupo para cada una y otro para lo común, como `modo_arco`, `modo_escudo` y `cuerpo_escudo`. Basta un archivo: da igual cuál dejes oculta.
- Con el cuerpo apoyado en el suelo, mira que ningún arma baje por debajo de los pies, o se clavará en la tierra.
- Un cuerpo muy ancho encoge en los pasillos. El nivel 4 de Itachi mide unos 6 bloques de ancho sin armas.
- Deja los brazos en la postura normal. El mod los recoge junto a una pared, al agacharse y al nadar.

## Texturas

- Una para el cuerpo y otra para las llamas. En el nivel 3 miden 1024 y 256; en el 4, 2048 y 512. El mod las junta en una sola imagen.
- **Con sus colores.** El mod no las tiñe, salvo que lo pidas: al nivel 3 de Itachi se le giró el naranja hacia el rojo anaranjado del 4 (DJT-531).
- Usa el mismo tono en todos los niveles de un personaje.
- **Pinta el cuerpo opaco:** el mod lo hace translúcido. Los ojos amarillos se quedan opacos y los bordes claros, casi.
- La parte de abajo la aclara el mod para que se vea a quien lo lleva. Tú no tienes que hacer nada.
- Las llamas sí llevan su propia transparencia.
- El borde, dibujado en la textura. No dupliques cubos para hacerlo: cuestan el doble.

## Cuántos cubos

El límite es perder un 10 % de fotogramas con diez Susanoos a la vez.

| Modelo | Cubos | Formados | Formándose |
|---|---|---|---|
| Nivel 3 de Itachi, NeoForge | 502 | −6,8 % | −8,6 % |
| Nivel 3 de Itachi, Fabric | 502 | −8,1 % | −9,2 % |
| Nivel 4 de Itachi, NeoForge | 1064 | −4,3 % | −7,2 % |
| Nivel 4 de Itachi, Fabric | 1064 | −7,4 % | −8,5 % |
| Nivel 3 de Sasuke, NeoForge | 896 | −7,0 % | −8,4 % |
| Nivel 3 de Sasuke, Fabric | 896 | −6,3 % | −8,1 % |
| Nivel 4 de Sasuke, NeoForge | 1328 (1258 a la vista) | −7,4 % | −9,4 % |
| Nivel 4 de Sasuke, Fabric | 1328 (1258 a la vista) | −5,3 % | −8,9 % |
| Nivel 3 de Madara, NeoForge | 1062 | −4,0 % | −9,4 % |
| Nivel 3 de Madara, Fabric | 1062 | −5,6 % | −9,9 % |
| Nivel 4 de Madara, NeoForge | 1260 | −1,1 % | −5,8 % |
| Nivel 4 de Madara, Fabric | 1260 | −9,3 % | −7,0 % |
| Nivel 3 de Shisui, NeoForge | 1083 | −7,3 % | −9,7 % |
| Nivel 3 de Shisui, Fabric | 1083 | −6,1 % | −9,1 % |

- El nivel 4 se midió ya con las texturas en una sola imagen; el 3, antes. Por eso el 4 sale mejor con el doble de cubos.
- «Formándose» es, en el 3, salir del esqueleto, y en el 4, salir del 3, con los dos modelos a la vez.
- **Consejo: hasta unos 1000 cubos** por modelo. Con unos 1260 a la vista todavía cumple, pero ya casi sin margen: no pases de ahí.
- Pesa más en cuántas piezas sueltas se dibuja que el número de cubos: no hace falta que recortes detalle.
- Si un modelo se pasa, lo primero es el pelo, la espalda y lo que queda tapado por dentro. Se pregunta antes de quitar nada.

## Al entregarlo

Basta con decir la ruta del `.bbmodel`, el personaje y el nivel. El original no se toca: el mod usa una copia en `tools/modelos/`.
