# Guía para los modelos del Susanoo

Los modelos los hace el usuario en Blockbench; el mod los carga con `tools/modelos/susanoo_malla.py`. Esta guía dice qué necesita el mod para que un modelo entre sin tocar el diseño. Está sacada del nivel 3 de Itachi (DJT-529), el primero que entró.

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

**Alto en el juego**, de los pies a la punta de la cabeza, sin contar llamas:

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
| `llamas` | Planos de llama; se ven por los dos lados | Da igual |

- **El punto de giro es lo más importante.** Si no está en el hombro o en el codo, el brazo se separa del cuerpo al moverse.
- `der` e `izq` son los lados del Susanoo, no los de quien lo mira.
- Las armas, en un grupo propio dentro de su mano: así se pueden desvanecer donde no quepan.
- Deja los brazos en la postura normal. El mod los recoge junto a una pared, al agacharse y al nadar.

## Texturas

- Una para el cuerpo y otra para las llamas. En el nivel 3 miden 1024 y 256.
- **Con sus colores.** El mod no las tiñe.
- **Pinta el cuerpo opaco:** el mod lo hace translúcido. Los ojos amarillos se quedan opacos y los bordes claros, casi.
- Las llamas sí llevan su propia transparencia.
- El borde, dibujado en la textura. No dupliques cubos para hacerlo: cuestan el doble.

## Cuántos cubos

El límite es perder un 10 % de fotogramas con diez Susanoos a la vez.

| Modelo | Cubos | Formados | Formándose |
|---|---|---|---|
| Nivel 3 de Itachi, NeoForge | 502 | −6,8 % | −8,6 % |
| Nivel 3 de Itachi, Fabric | 502 | −8,1 % | −9,2 % |

- **Consejo por ahora: hasta unos 500 cubos** por modelo. Con eso se cumple, aunque queda poco margen.
- No hay medida de modelos mayores. Esta cifra se corregirá con el nivel 4 de Itachi, que tiene 1064.
- Donde más se ahorra sin que se note: el pelo, la espalda y lo que queda tapado por dentro.

## Al entregarlo

Basta con decir la ruta del `.bbmodel`, el personaje y el nivel. El original no se toca: el mod usa una copia en `tools/modelos/`.
