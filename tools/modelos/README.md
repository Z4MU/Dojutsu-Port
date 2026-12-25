# Herramientas de modelos de jutsu

Scripts para construir y previsualizar los modelos 3D de los jutsus **sin abrir el juego**.
Nacieron con el piloto de la Bala de fuego (DJT-240).

## preview.py — vista previa de cualquier modelo

```
py -3 tools/modelos/preview.py <modelo.json> <textura.png> <salida.png>
```

Dibuja cuatro vistas: **lo que ve el objetivo**, **lo que ve quien lanza**, lateral y 3/4. Los modelos 3D
de jutsu se orientan según la dirección de vuelo (`NinjaProjectileRenderer`), así que el objetivo ve la
nariz y quien lanza ve la estela alejándose. No es el render exacto del juego, pero basta para juzgar
silueta y color.

Respeta `"shade": false` igual que Minecraft.

## fire_bullet.py — ejemplo de modelo generado

Construye el modelo de cubos y su textura 16×16 a partir de la paleta de la referencia
(`imagenes referencias jutsus/Fuego/Bala de fuego.png`). Sirve de plantilla para los siguientes.

## Reglas que hay que respetar (o el modelo no carga, sin avisar)

- Coordenadas dentro de **[-16, 32]**. Fuera de ahí sale el cubo morado.
- Rotación en **un solo eje**, a ±22.5° o ±45°.
- La nariz del proyectil va hacia **+Z**: el renderer la apunta en la dirección de vuelo.
- Evita colores muy desaturados en lo que deba brillar: con luz de día, un crema casi blanco se lee como
  **gris** en partida. Pasó con el primer núcleo de la Bala de fuego.
- Para fuego, rayo y todo lo que deba brillar: `"shade": false` en cada cubo.
- `custom_model_data` del modelo 3D = **3000 + el del pergamino** (`JutsuModelData.worldModelOf`).
- Los cubos de la bola se llaman **`bola_*`**. De ellos salen el pivote y la hitbox (abajo).
- **Pivote:** Minecraft centra el modelo en (8, 8, 8), pero la bola va delante de la estela. La traslación Z de
  `display.ground` debe llevar el centro de la bola a la posición de la entidad:
  `translation.z = -(centro_z_bola - 8) × escala`. Sin ella, la Bala de fuego volaba un bloque por delante de
  su hitbox (DJT-241). `fire_bullet.py` la calcula sola.

## Conectar un modelo nuevo

1. Modelo en `assets/dojutsu/models/item/jutsu_3d/<jutsu>.json` y textura en
   `assets/dojutsu/textures/item/jutsu_3d/<jutsu>.png`.
2. Override en `assets/dojutsu/models/item/jutsu.json` con el número 3D, **en orden ascendente**.
3. En el JSON del jutsu: `"displayModel3d": true` (proyectiles) o `"vfxModel"` (el resto, DJT-239).
4. Si es proyectil, también `"hitboxSize"` (el diámetro de la bola en bloques: ancho de `bola_*` × escala / 16,
   que `fire_bullet.py` imprime) y `"trail"` (la estela; hoy existe `"fire"`).

5. Opcional, `"animation"` (DJT-243): cómo se mueve en vuelo. Lo que no pongas toma el valor de siempre.

   ```json
   "animation": { "spin": 14, "pulseAmplitude": 0.1, "pulseRate": 1.2, "overshoot": 0.3, "frames": 3, "frameTicks": 2 }
   ```

   | Campo | Qué hace | De siempre |
   |---|---|---|
   | `spin` | Giro sobre el eje de vuelo, grados por tick (negativo = al revés) | 9 |
   | `pulseAmplitude` | Cuánto late: 0.06 = 6 % arriba y abajo (máx. 0.5) | 0.06 |
   | `pulseRate` | Ritmo del latido, radianes por tick | 0.9 |
   | `overshoot` | Estallido al salir: sube a `1 + overshoot` y vuelve a 1 (máx. 1) | 0 |
   | `frames` | Fotogramas del modelo, 1 a 10 | 1 |
   | `frameTicks` | Ticks que dura cada fotograma | 2 |

   **Fotogramas.** El modelo de item de Java es estático (los keyframes de Blockbench no sirven), así que una
   animación son **varios modelos** que se alternan. El fotograma 0 es el modelo normal (`3000 + pergamino`); el
   fotograma `f` usa el número `10000 + pergamino × 10 + f` (`JutsuModelData.frameModelOf`). Ejemplo, Bala de
   fuego con 3 fotogramas: 3356, 13561, 13562. Cada uno necesita su override (en orden ascendente) y su modelo, y
   **todos con la misma bola**: mismo tamaño y mismo pivote, o la bola daría saltos al cambiar. Lo que cambie
   entre fotogramas son las púas, las llamas, la cola.

`JutsuModelDataTest` comprueba los puntos 1 y 2: una override 3D huérfana o un modelo que no existe
hacen fallar el build. `Jutsu3dFitTest` comprueba el 4 y el pivote: si la hitbox no mide lo que la bola, si la
bola no cae en la entidad o si falta la estela, el build falla. También comprueba el 5: que cada fotograma
tenga modelo y encaje como el base, y que **la cola no alcance la cámara de quien lanza** con la velocidad, el
estallido y el latido de ese jutsu (el fallo de la pantalla amarilla de DJT-241).

## Modelar en Blockbench (desde DJT-250)

La fuente de un modelo es su **`.bbmodel`** en esta carpeta (`fire_dragon_flame_bullet.bbmodel`…): se abre, se
retoca y se vuelve a exportar. El `.json` de `assets` es un producto de la exportación; no se edita a mano.
`fire_bullet.py` queda como el piloto que fue.

Tres cosas que Blockbench 5 hace mal por defecto, y que en partida no avisan:

1. **Versión del formato.** Un proyecto *Java Block/Item* nuevo nace para **1.21.11+** (y Blockbench prepara
   `shade_direction_override` para 26.3). Nuestro juego es 1.21.1: en *File > Project* pon **Minecraft version
   = 1.9 - 1.21.5**. Con eso exporta `"shade": false` y limita los giros a un eje y ±22.5/45.
2. **Ruta de la textura.** Si no se le dice, exporta `"0": "<nombre>"` a secas, que Minecraft busca en
   `minecraft:` → cubo morado. En las propiedades de la textura: **namespace `dojutsu`**, **carpeta
   `item/jutsu_3d`**, y márcala como **textura de partícula**.
3. **Transformaciones neutras.** No escribe una `translation` que valga 0 ni una `rotation` nula. Es correcto
   (Minecraft usa esos valores por defecto) y `Jutsu3dFitTest` lo tiene en cuenta.

Exporta con *File > Export > Java Block/Item* a `assets/dojutsu/models/item/jutsu_3d/<jutsu>.json`.

## Textura animada y llamas recortadas (desde DJT-254)

- **Hablar con Blockbench** desde un chat sin sus herramientas: `tools/modelos/blockbench.py`.
- **Animar:** fotogramas en vertical y un `<textura>.png.mcmeta` con `{"animation": {"frametime": 2}}`. En Blockbench,
  la textura lleva `uv_width` y `uv_height` de 16; el modelo no cambia.
- **Llamas:** cubos de grosor 0 con las dos caras pintadas, sin llamarlos `bola_*`. De canto no se ven: hacen falta de
  frente al vuelo (para quien lanza) y a lo largo de él (para los demás).
- **Superficies grandes:** UV por proyección plana sobre un solo dibujo por lado; así los escalones no se notan.

## Estilo nuevo (DJT-254 en adelante)

- `llamas.py`: pinta fuego animado (16 fotogramas y su `.mcmeta`). Lo usan los `*_textura.py`.
- `a_bbmodel.py`: crea el `.bbmodel` de un modelo que solo existe como JSON del juego (fotogramas, modelos hechos por script). Todo modelo de
  `jutsu_3d` debe tener el suyo (DJT-347).
- `montar.py`: monta, exporta y fotografía un proyecto en Blockbench a través de `blockbench.py`.
- `agua.py`: lo mismo para el agua (DJT-280).
- `fotogramas.py`: escribe o monta en Blockbench los fotogramas de un modelo que comparten textura (DJT-283).
- `abrir.py`: abre modelos ya guardados en el Blockbench del usuario, en pestañas nuevas, y lista las que hay (`--pestanas`).
- `cubos.py`: las caras visibles de un modelo hecho de cubos, en los menos rectángulos posibles (DJT-284).
- `fire_bullet.py` está **obsoleto** desde DJT-258: no lo ejecutes, pisa el modelo hecho en Blockbench.

## Modelos translúcidos (DJT-260)

- Se hacen con el alfa de la textura; ejemplo, `rasengan_textura.py`.
- No solapes cubos: se verían sus caras de dentro. Deja solo las caras exteriores.
- Ordena las piezas de dentro a fuera. Blockbench dibuja en ese orden y, si no, salen huecos.
- Para que el borde tenga cuerpo y el centro sea claro: fuera casi transparente y la cara interior casi opaca.
