# Registro de desarrollo — Dojutsu Port

> Historial técnico cronológico. Cada entrada = un ticket. F0 = andamiaje; F1 = núcleo de dominio y datos.
> Fechas reales de implementación: 2026-07-12 (DJT-001–007) y 2026-07-13 (DJT-008).

---

## F0 · DJT-001 — Estructura Gradle multiloader (Architectury)

- **Qué:** esqueleto Gradle `common`/`neoforge`/`fabric` compilando en vacío + Gradle wrapper.
- **Archivos:** `settings.gradle`, `build.gradle` (raíz), `common/build.gradle`,
  `fabric/build.gradle`, `neoforge/build.gradle`, `gradle.properties`, `neoforge/gradle.properties`,
  `common/src/main/resources/architectury.common.json`, `.gitignore`, `gradle/wrapper/*`.
- **Motivo:** base multiloader (ADR-001 del ADD): 1 lógica común + adaptadores finos por loader.
- **Decisiones técnicas:**
  - Groovy DSL (no Kotlin): es la forma más documentada de la plantilla Architectury → menor riesgo.
  - Fuente única de versiones en `gradle.properties`.
  - Mappings **Mojmap** unificados en los 3 subproyectos (prohibido mezclar con Yarn).
  - Toolchain Java 21 fijada (falla claro si el JDK no es 21).
- **Problemas y resolución (matriz de versiones, riesgo RM-6):**
  1. `Array must have size 1, but has size 0` → causas: `fabric-loader 0.19.3` demasiado nuevo para
     loom 1.7, y `architectury.common.json` con `"accessWidener": []`. **Fix:** loader → `0.16.10`,
     json → `{}`.
  2. `Could not find method neoForge()` → Loom lee la plataforma al aplicar el plugin. **Fix:**
     `neoforge/gradle.properties` con `loom.platform=neoforge` (Fabric no lo necesita).
  3. `ClassNotFound: net.minecraftforge.binarypatcher.ConsoleTool` → loom `1.6.x` demasiado viejo
     para neoforge `21.1.235`. **Fix:** loom → `1.7.435`.
- **Versiones conocidas-buenas fijadas:** loom `1.7.435`, architectury-plugin `3.4.164`,
  architectury API `13.0.8`, fabric-loader `0.16.10`, fabric-api `0.116.13+1.21.1`,
  neoforge `21.1.235`, Gradle wrapper `8.10.2`.
- **Resultado:** `./gradlew build` verde en los 3 subproyectos.

---

## F0 · DJT-002 — Entrypoints y `MOD_ID`

- **Qué:** entrypoint común `DojutsuMod` (`MOD_ID`, `init()`, `initClient()`) + adaptadores por loader.
- **Archivos:** `common/.../DojutsuMod.java`; `fabric/.../DojutsuFabric.java`, `DojutsuFabricClient.java`,
  `fabric.mod.json`; `neoforge/.../DojutsuNeoForge.java`, `META-INF/neoforge.mods.toml`.
  `gradle.properties` (maven_group/mod_author confirmados por el usuario: `com.zamu.dojutsu` / `Zamu`).
- **Motivo:** que el mod se cargue y se separe la inicialización cliente/servidor.
- **Decisiones técnicas:**
  - `initClient()` solo se invoca en cliente: Fabric via entrypoint `client`; NeoForge via
    `FMLEnvironment.dist == Dist.CLIENT`.
  - **NeoForge:** el constructor `@Mod` **no** registra el mod event bus. En Architectury 13.x la
    API pública `EventBuses.registerModEventBus` fue eliminada; Architectury obtiene el bus desde
    `ModList` (`EventBusesHooks`). (Verificado inspeccionando el jar de architectury-neoforge.)
- **Problema:** import a `dev.architectury.platform.forge.EventBuses` (inexistente en 13.0.8) →
  fallo de compilación. **Fix:** quitarlo; constructor sin argumentos.
- **Resultado:** validado en runtime — servidor dedicado de Fabric y NeoForge cargan el mod
  (`Inicializacion comun completada`) y **no** ejecutan `initClient()`.

---

## F0 · DJT-003 — Puerto `RegistrarService`

- **Qué:** puerto de registro diferido cross-loader + fachada `PlatformServices`.
- **Archivos (common):** `platform/PlatformServices.java`, `RegistrarService.java`, `Registrar.java`,
  `RegistryEntry.java`, `SimpleRegistryEntry.java`. **(neoforge/fabric):** `*RegistrarService.java`,
  `*Registrar.java` + `META-INF/services/com.zamu.dojutsu.platform.RegistrarService`.
- **Motivo:** aislar el mecanismo de registro del loader (DIP / hexagonal).
- **Decisiones técnicas:**
  - Resolución por **`ServiceLoader`** (patrón `Services` de Architectury): `PlatformServices` carga
    la impl de cada loader desde `META-INF/services/*`.
  - Impl **nativa por loader**: NeoForge usa `DeferredRegister` (+ bus via `EventBusesHooks`);
    Fabric registra inmediato con `Registry.register` sobre `BuiltInRegistries.REGISTRY.get(key.location())`.
  - `commit()`: NeoForge engancha el `DeferredRegister` al bus; Fabric es no-op.
- **Auto-revisión:** las dos clases anónimas `RegistryEntry` idénticas se colapsaron en
  `SimpleRegistryEntry` (DRY).
- **Resultado:** compila; ficheros de servicio correctamente empaquetados. Validación end-to-end
  diferida a DJT-006 (así lo indica el ticket).

---

## F0 · DJT-004 — Puerto `AttachmentService` + dummy (RM-6)

- **Qué:** puerto de Data Attachments por entidad + attachment dummy + comando de prueba.
- **Archivos (common):** `platform/AttachmentService.java`, `AttachmentHandle.java`;
  `debug/DummyAttachment.java`, `DummyAttachmentCommand.java`. **(por loader):**
  `*AttachmentService.java`, `*AttachmentHandle.java` + service files.
- **Motivo:** ticket de desriesgue clave de F0 (la API de attachments es la que más diverge).
- **Decisiones técnicas:**
  - API: `register(id, defaultSupplier, Codec, copyOnDeath)` → `AttachmentHandle<T>` (`get`/`set`).
  - NeoForge: `DeferredRegister` sobre `NeoForgeRegistries.ATTACHMENT_TYPES` +
    `AttachmentType.builder(...).serialize(codec)[.copyOnDeath()]`; acceso `entity.getData/setData`.
  - Fabric: `AttachmentRegistry.create(id, b -> b.initializer(...).persistent(codec)[.copyOnDeath()])`;
    acceso `((AttachmentTarget) entity).getAttachedOrCreate/setAttached` (cast obligatorio: la interfaz
    se inyecta por mixin).
  - Comando `/dojutsudummy get|set` registrado con `CommandRegistrationEvent` (cross-loader) de Architectury.
- **Problema/validación:** se creó un self-test temporal (`SERVER_STARTED` → set/get sobre entidad
  efímera) que dio **OK en ambos loaders**; luego se **retiró** para no ejecutarse en cada arranque.
- **Política de copia documentada:** persistencia en disco via Codec en ambos loaders; copia en
  respawn solo con `copyOnDeath`. El usuario validó save/relogin/respawn/dimensión con el comando.

---

## F0 · DJT-005 — Puerto `NetworkService` + ping-pong

- **Qué:** puerto de red C2S/S2C sobre `CustomPacketPayload` de 1.21 + ping-pong dummy.
- **Archivos (common):** `platform/NetworkService.java`; `network/PingPayload.java`, `PongPayload.java`;
  `debug/PingPongDebug.java`, `PingPongClientDebug.java`. **(por loader):** `*NetworkService.java`
  (+ `fabric/.../FabricClientNetworking.java`) + service files.
- **Motivo:** base de la sincronización cliente↔servidor.
- **Decisión técnica CLAVE (pivote):**
  - Empecé respaldando el puerto con `NetworkManager` de Architectury, pero al **probar en servidor**
    apareció un `AbstractMethodError` en Fabric (`NetworkManagerImpl$1 does not define registerS2C`) —
    **bug de architectury 13.0.8** (issue architectury-api #518, sin parche upstream).
  - **Pivote a impl nativa por loader** (ServiceLoader): NeoForge `RegisterPayloadHandlersEvent` +
    `PayloadRegistrar.playToServer/playToClient` + `PacketDistributor`; Fabric `PayloadTypeRegistry`
    + `ServerPlayNetworking` con el receptor S2C / envío C2S (client-only) aislados en
    `FabricClientNetworking` bajo comprobación de entorno.
  - Esto además cumple mejor el ticket ("Implementar por loader") y elimina la dependencia del
    networking roto de Architectury.
- **Resultado:** ambos servidores dedicados arrancan sin crash; el usuario confirmó el **round-trip
  completo** en runtime (`Enviando Ping`→`Ping recibido`→`Pong recibido`, nonce=7).

---

## F0 · DJT-006 — Registro base placeholder

- **Qué:** clases `Mod*` con un placeholder por tipo, ejercitando el `RegistrarService`.
- **Archivos (common):** `registry/ModItems.java`, `ModEntities.java`, `ModAttributes.java`,
  `ModSounds.java`, `ModParticles.java`, `ModAttachments.java`; `entity/DebugMarkerEntity.java`.
  **Modificado:** `DojutsuMod` (helper `id(path)` + wiring en `init()`).
  **(fix crash):** `fabric/.../DojutsuFabricClient.java`, `neoforge/.../client/DojutsuNeoForgeClientEvents.java`.
- **Placeholders:** item `ninja_debug`, `EntityType debug_marker`, atributo `max_chakra`
  (`RangedAttribute`), sonido/partícula debug, attachment `placeholder`.
- **Problema encontrado (crash):** al probar `/summon dojutsu:debug_marker`, el **cliente crasheó**
  (`entityRenderer is null`) y el mundo quedó inabrible (crash al recargar la entidad guardada).
  Causa: toda `EntityType` registrada necesita un renderer en cliente.
- **Resolución:** registrar un **`NoopRenderer`** (invisible, como el `Marker` vanilla) por loader:
  Fabric `EntityRendererRegistry.register(...)` en el client initializer; NeoForge clase
  `@EventBusSubscriber(..., Dist.CLIENT)` con `EntityRenderersEvent.RegisterRenderers`. Esto recuperó
  el mundo del usuario.
- **Notas:** el `ERROR: No data fixer registered for debug_marker` es **benigno** (MC lo emite para
  toda entidad modeada sin datafixer). **Deferido:** registrar el atributo no lo **adjunta** a
  `Player` — el attach cross-loader necesita un futuro puerto `AttributeService`.

---

## F0 · DJT-007 — Reload listener del datapack

- **Qué:** listener de datos de servidor que hoy solo loguea (F4/F5 cargará definiciones data-driven).
- **Archivos (common):** `core/DataReloadListener.java`; `resources/data/dojutsu/.gitkeep`.
  **Modificado:** `DojutsuMod.init()`.
- **Decisión técnica:** `DataReloadListener extends SimplePreparableReloadListener<Void>`, registrado
  con `ReloadListenerRegistry.register(PackType.SERVER_DATA, ..., id("data_reload"))` (Architectury,
  cross-loader — sus *registries* sí funcionan; solo su *networking* estaba roto).
- **Resultado:** `apply()` corre al cargar el mundo (y en `/reload`) en ambos loaders.

---

## F0 · DJT-008 — CI + repositorio (cierre de F0)

- **Qué:** pipeline de CI y publicación del proyecto en GitHub.
- **Archivos:** `.github/workflows/ci.yml`, `.gitattributes`; repo git inicializado y subido.
- **Decisiones técnicas:**
  - Workflow en `ubuntu-latest`: `setup-java@v4` (Temurin 21) + `gradle/actions/setup-gradle@v4`
    (caché) + `chmod +x gradlew` + `./gradlew build test`.
  - `.gitattributes` con `gradlew text eol=lf` (imprescindible: gradlew debe ser LF para ejecutarse
    en el runner Linux).
  - `.gitignore` excluye `build/`, `run/`, `.gradle/`, `.idea/`.
- **Repo:** https://github.com/Z4MU/Dojutsu-Port.git (`origin`, rama `main`). Commit inicial de toda
  la F0 (61 archivos versionados).
- **Resultado:** CI **verde** en runner limpio (build ~4 min). Fase 0 cerrada.

---

# Fase 1 — Núcleo de dominio y datos

---

## F1 · DJT-010 — `Resource` + `RegenPolicy` + `RegenFactor` (dominio de recurso)

- **Qué:** primer módulo de dominio puro (sin Minecraft, con TDD): recurso `current/max` con clamp y la
  política de regeneración *timer→pulso* del chakra, reproduciendo la tabla exacta de `[S02]`.
- **Archivos:** `common/.../domain/resource/Resource.java`, `RegenFactor.java`, `RegenPolicy.java`;
  tests `common/src/test/.../domain/resource/ResourceTest.java`, `RegenPolicyTest.java`.
  **Modificado (infra de tests, inexistente hasta hoy):** `common/build.gradle` (JUnit 5 vía BOM,
  `mavenCentral`, `useJUnitPlatform`), `gradle.properties` (`junit_version=5.10.2`).
- **Motivo:** raíz del grafo de dependencias de F1 (DJT-012/013 dependen de `Resource`); desriesga RA-4
  (correctitud de la fórmula de regen). `[ADD/00 §1 patrón 4]`, `[ADD/10 chakra "fórmula"]`, `[ADD/03 §2.1]`.
- **Decisiones técnicas:**
  - `Resource`: clamp `[0,max]` en cada operación; `consume` "todo o nada"; `add` clampa el overshoot
    (S02-R4: el cap se aplica siempre tras la regen); valores negativos rechazados.
  - `RegenPolicy`: umbral+incremento inmutables, timer transitorio. `resolve(Set<RegenFactor>)` mapea a
    las 12 celdas de `[S02]` (modo × clase): estándar 120/+3; acelerada 60/+{4,6,8}; sage1 60/30;
    sage2 30/15. Tasa efectiva `chakra/seg = incremento × (20/umbral)`.
  - `RegenFactor` (enum): factores acumulables (clan Otsutsuki/Uzumaki, ADN Hashirama, modo sabio 1/2).
    La derivación desde el estado real del jugador es del módulo `chakra` (F2).
  - **Decisión de diseño anotada (a confirmar):** `[S02]` no especifica precedencia cuando concurren
    varios factores → se elige "más fuerte gana" (Hashirama > Uzumaki > Otsutsuki) y "modo más alto gana"
    (Sage 2 > Sage 1), coherente con "mejor clan/DNA y mayor modo → regen más veloz".
- **Infra:** se introduce la carpeta `common/src/test` y JUnit 5. El task `test` de CI deja de ser trivial.
- **Validación:** `./gradlew :common:test` → **19 tests verdes** (11 `Resource` + 8 `RegenPolicy`), 0
  fallos. Dominio puro: sin arrancar Minecraft, sin validación por loader (los unit tests son el DoD).
- **Resultado:** contrato de recurso/regen estable y verificado con los números exactos del datapack.

---

## F1 · DJT-011 — `StrainMeter` + `StrainThreshold` (fatiga con umbrales)

- **Qué:** medidor de fatiga puro `0..100` con umbrales escalonados, compartido por eye strain `[S05]`
  y eight-gates strain `[S11]`. Notifica solo al cruzar un umbral (anti-spam) y es agnóstico del efecto.
- **Archivos:** `common/.../domain/strain/StrainThreshold.java`, `StrainListener.java`, `StrainMeter.java`;
  test `common/src/test/.../domain/strain/StrainMeterTest.java`.
- **Motivo:** patrón 3 del ADD; base de S05/S11 (y futuros S24, etc.). `[ADD/00 §1 patrón 3]`, `[S05]`, `[S11]`.
- **Decisiones técnicas:**
  - Umbrales canónicos `25/50/75/90/95/98/100` (`StrainThreshold` con `percent()`). El datapack avisa en
    25/50/75/90/99 y aplica efectos en 95/98/100; el ticket unifica el set en los 7 cortes.
  - `add`/`reduce` clampan a `[0,100]` y disparan `StrainListener.onThresholdCrossed(t, rising)` **una vez
    por cruce**, en orden ascendente al subir / descendente al bajar (rearme). Equivale a las tags anti-spam
    `d.esw_*`/`d.egsw_*`.
  - `reset()` pone a 0 **sin notificar** (dormir, `[S02]`): es un reset de estado, no un cruce.
  - Meter **agnóstico del castigo** (RM-3): weakness/blindness/apagado los aplica el consumidor via listener.
  - `[S05]/[S11]` no definen histéresis → rearme en el mismo umbral (subir a ≥T notifica; bajar a <T rearma).
- **Validación:** `./gradlew :common:test` → **11 tests** de `StrainMeter` verdes (30 en total con DJT-010).
- **Resultado:** contrato de fatiga estable; los consumidores de F5+ enganchan efectos sin tocar el meter.

---

## F1 · DJT-012 — `ToggleableMode` + `ModeContext` (modo activable con coste/castigo)

- **Qué:** framework abstracto activate→run→cost→punish→deactivate con hooks para los matices; base de
  sage (S08), sellos (S10), puertas (S11), SOAH (S12), susanoo (S24) y formas (S09). Solo el contrato.
- **Archivos:** `common/.../domain/mode/ModeContext.java`, `ToggleableMode.java`; test
  `common/src/test/.../domain/mode/ToggleableModeTest.java`.
- **Motivo:** patrón 2 del ADD; colapsa el toggle+coste+castigo compartido por 7 sistemas. `[ADD/00 §1 patrón 2]`,
  `[ADD/10 empowerment]`, `[ADD/08 RM-3]`.
- **Decisiones técnicas:**
  - **Genérico** `ToggleableMode<C extends ModeContext>`: cada modo declara su contexto → sin casts ni
    fugas entre modos (coherente con "caster genérico"). `ModeContext` es la costura (interfaz marcador)
    que el consumidor especializa; no asume jugador (un NPC podría portar un modo).
  - Métodos de ciclo `final` (`activate/deactivate/toggle/tick`), estado `active` encapsulado; los 5 hooks
    (`onActivate` con veto, `onTick`, `onCost`, `onPunish`, `onDeactivate`) por defecto no-op/gratis.
  - **Único automatismo del framework:** en `tick`, si `onCost` no puede pagar → `onPunish` + `deactivate`.
    Los demás matices (letal 8ª puerta, inyección probabilística, tiers SOAH, castigos por umbral de strain)
    los dispara el modo desde sus hooks (p. ej. `onTick` consultando su `StrainMeter`), sin acoplarlos aquí.
  - El coste consume `Resource` (DJT-010) **solo en el modo concreto/test**; el framework lo ignora.
- **Validación:** `./gradlew :common:test` → **9 tests** de `ToggleableMode` verdes (39 en total).
- **Resultado:** contrato de modo activable estable; RM-3 desriesgado (hooks suficientes para los matices).

---

## F1 · DJT-013 — `Jutsu` + `JutsuDefinition` + `CastContext` + `CastResult` (contrato de técnica)

- **Qué:** contrato de técnica (coste, cooldown, afinidad req, nivel req, categoría, ref de efecto) y la
  máquina de precondiciones fiel a `[S06]`, con caster genérico y resultado tipado. Sin efectos (eso es F4).
- **Archivos:** `common/.../domain/jutsu/`: `CastFailureReason.java`, `CastResult.java`, `CastContext.java`,
  `AffinityRequirement.java`, `JutsuDefinition.java`, `Jutsu.java`; test `.../domain/jutsu/JutsuTest.java`.
- **Motivo:** patrón 1 del ADD; contrato estable para ~200 técnicas data-driven (RA-1). `[ADD/00 §1 patrón 1]`,
  `[ADD/10 jutsu]`, `[ADD/03 §5]`.
- **Decisiones técnicas:**
  - `JutsuDefinition` es un `record` inmutable con validación; **efecto, categoría y afinidad se referencian
    por id data-driven (String)** — el efecto NO va en la definición (es `effectId`, lo resuelve F4). Así
    añadir técnicas = añadir datos, sin tocar el contrato (RA-1).
  - `CastContext` interfaz con **caster genérico** (`availableChakra`/`isOnCooldown`/`affinity(natureId)`),
    no tipa `Player` → un NPC IA la implementa (S17-R3). La afinidad se consulta por id de naturaleza (el
    módulo `natures` es F3; el dominio no lo conoce aún).
  - Máquina de precondiciones como `default` de `Jutsu.evaluatePreconditions`, en el orden del datapack
    **chakra → cooldown → afinidad**; `CastResult` con razones tipadas (`CastFailureReason`). F4 reutiliza
    el chequeo y añade el efecto en `cast()`.
  - `levelRequirement` es puerta de **aprendizaje** (S06 learner), no del cast → queda como dato de la
    definición pero **fuera** de `evaluatePreconditions` (fiel a `<jutsu>/cast`).
  - Técnica universal = `affinityRequirement` vacío (`Optional.empty()`), no amount 0.
- **Validación:** `./gradlew :common:test` → **9 tests** de `Jutsu` verdes (48 en total).
- **Resultado:** contrato de técnica estable; RA-1 desriesgado.

---

## F1 · DJT-014 — `LeveledStat` + `XpCurve` + `NinjaRank` (progresión) · #riesgo-alto RA-4

- **Qué:** curva de XP por bandas (cap 500) y rango ninja 0..11, con los números exactos de `[S13]`/`[S20]`.
  TDD obligatorio (un error de curva rompe el balance global, RA-4 alto).
- **Archivos:** `common/.../domain/progression/`: `XpCurve.java`, `LeveledStat.java`, `NinjaRank.java`;
  tests `common/src/test/.../domain/progression/`: `XpCurveTest.java`, `LeveledStatTest.java`, `NinjaRankTest.java`.
- **Motivo:** patrón 5 del ADD; reemplaza ~600 predicates de nivelación y 12 de rango. `[ADD/00 §1 patrón 5]`,
  `[ADD/10 domain/progression]`, `[ADD/03 §5]`.
- **Decisiones técnicas:**
  - `XpCurve.xpForLevel(level)` = 9 bandas de `[S13]` (0-10:10, 11-20:15, 21-40:20, 41-80:30, 81-90:50,
    91-99:60, 100-299:80, 300-499:100, 500:120), `MAX_LEVEL=500`. Todas las fronteras verificadas.
  - `LeveledStat.addXp` **elimina la guardia `d.dolvl`** (1 level-up/tick) del datapack: sube todos los
    niveles que correspondan en una llamada y **arrastra** el sobrante (el datapack ponía `xp=0`, lo que
    impedía el salto multinivel). En el cap 500 no acumula y descarta sobrante.
  - `NinjaRank` (enum de 12) con `minXp` y `title`; `fromXp` mapea por umbrales de `[S20]`; `ordinal()` =
    `d.ninja_rank`. Títulos romanizados sin macrones (Chunin/Jonin) por consistencia de codificación.
  - `XpCurve` (per-afinidad/habilidad) y `NinjaRank` (desde `ninja_xp` global) son ejes independientes.
- **Incidencia (test propio, no del código):** una expectativa de test confundió la banda 0-10 (todos
  cuestan 10) con coste 15 en el nivel 1; corregida. El `xpForLevel` era fiel a `[S13]`. Reafirma el valor
  del TDD por frontera en RA-4.
- **Validación:** `./gradlew :common:test` → **55 tests** de progresión verdes (103 en total).
- **Resultado:** curva y rango reproducen exactamente `[S13]`/`[S20]`; RA-4 desriesgado.

---

## F1 · DJT-015 — `RollTable` + `WeightedEntry` (RNG por pesos)

- **Qué:** tabla de pesos pura que reemplaza las loot-tables-como-RNG (`*_rng`) del datapack, con RNG
  inyectado y determinista (semilla fija en tests).
- **Archivos:** `common/.../domain/rng/WeightedEntry.java`, `RollTable.java`; test
  `common/src/test/.../domain/rng/RollTableTest.java`.
- **Motivo:** `[ADD/00 §1]`, `[ADD/03 §5]`, `[ADD/10 domain/rng]`. Base de S03/S04/S17/S18.
- **Decisiones técnicas:**
  - **Conflicto ficha↔arquitectura resuelto:** la ficha dice "usa `RandomSource`", pero es una clase de
    Minecraft y el dominio exige cero imports de MC. Se usa `java.util.random.RandomGenerator` (JDK),
    inyectado en `roll(...)`. Cumple la intención (inyección + determinismo, sin `Math.random()`) y mantiene
    la pureza. El consumidor (F2+) adaptará el `RandomSource` del mundo a esta interfaz.
  - `RollTable<T>` genérica e inmutable (`List.copyOf`); pesos relativos no normalizados; peso 0 valido pero
    nunca elegido; tabla sin peso total positivo lanza al tirar.
  - Selección por rango acumulado con `random.nextInt(totalWeight)`.
- **Validación:** `./gradlew :common:test` → **8 tests** de `RollTable` verdes (111 en total). Proporción
  probada de forma determinista (recorriendo `r=0..total-1`) + reproducibilidad con semilla fija.
- **Resultado:** RNG por pesos determinista y testeable disponible para las tablas del datapack.

---

## F1 · DJT-016 — `DomainEventBus` + eventos internos (cierra EP-DOMAIN)

- **Qué:** bus de eventos de dominio ligero, **síncrono y server-side**, para desacoplar emisor/observadores,
  más los 8 eventos internos base. No cruzan la red.
- **Archivos:** `common/.../domain/event/`: `DomainEvent.java`, `DomainEventBus.java` y 8 records
  (`NatureGrantedEvent`, `JutsuCastEvent`, `SkillLevelChangedEvent`, `NinjaXpChangedEvent`, `EyeAwakenedEvent`,
  `EyeEvolvedEvent`, `ModeToggledEvent`, `BeastSealedEvent`); test `.../domain/event/DomainEventBusTest.java`.
- **Motivo:** `[ADD/05 §2]`. Reemplaza acoplamientos cableados del datapack (unlocks polling, allow_copy,
  get_rank, chequeos cruzados) por emisor→observador.
- **Decisiones técnicas:**
  - `DomainEvent` marcador; eventos como records inmutables validados. Identidad por `java.util.UUID` y
    conceptos por id `String` (data-driven) → dominio puro; `PlayerRef` (DJT-020) podrá adoptarse sin
    romper el contrato.
  - `DomainEventBus`: `subscribe/unsubscribe/publish`; dispatch por tipo o supertipo (`isInstance`);
    `ConcurrentHashMap` + `CopyOnWriteArrayList` + **instantánea** de handlers en `publish` → seguro ante
    (des)suscripción y reentrancia durante el dispatch.
  - **Aislamiento de fallos:** cada handler en try/catch; el fallo se registra con `System.Logger` (JDK,
    no `LogUtils` de Mojang, para mantener la pureza) y los demás handlers siguen.
  - Síncrono y server-side por diseño; nunca asíncrono ni de red.
- **Validación:** `./gradlew :common:test` → **10 tests** del bus verdes (121 en total). `./gradlew build`
  multiloader verde.
- **Resultado:** **EP-DOMAIN completo.** Las 5 abstracciones + RNG + bus de dominio existen y están testeadas
  (cero imports de Minecraft). Listo para EP-DATA (DJT-017).

---

# Fase 1 — EP-DATA (estado por jugador)

---

## F1 · DJT-017 — `PlayerNinjaData` (agregado raíz) + `Codec` mínimo · #riesgo-alto

- **Qué:** agregado raíz del estado por jugador (reemplaza ~800 scoreboards), mínimo: `OnboardingState` +
  `dataVersion`, con `Codec`/NBT y el patrón de sub-estado enchufable.
- **Archivos:** `common/.../data/PlayerNinjaData.java`, `common/.../data/state/OnboardingState.java`;
  test `common/src/test/.../data/PlayerNinjaDataTest.java`.
- **Motivo:** contrato central (`[ADD/03 §2, §2.12, §2.14]`, `[ADD/10 data]`, `[00 §8]`). Diseñar bien el
  patrón ahora evita reescrituras en 10 fases.
- **Decisiones técnicas:**
  - Capa `data` (no `domain`): usa Mojang/Minecraft (`Codec`, NBT) legítimamente, como `AttachmentService`.
  - **Patrón de sub-estado enchufable:** cada sub-estado = value object inmutable con `DEFAULT` + `CODEC` de
    compound; el agregado tiene un campo privado por sub-estado (getter + puerta de escritura) y su `CODEC`
    los combina con `optionalFieldOf(default)` → tolerante a NBT ausente (saves viejos) y a campos futuros
    desconocidos. Añadir sub-estado = 1 campo + 1 línea de codec + getter/setter, sin reescritura.
  - **Escritura por servicio:** campos privados; puertas `setOnboarding`/`setDataVersion` (nada de campos
    públicos mutables).
  - **Versionado día 1:** `CURRENT_DATA_VERSION=1`; NBT sin `dataVersion` → `INITIAL_DATA_VERSION=0` (esquema
    legado), para que la cadena de migración (DJT-018) sepa que debe migrarlo. Reset = instancia nueva.
  - `OnboardingState` con `Phase` (NOT_STARTED/SELECTING_CLAN/SELECTING_AFFINITY/COMPLETED, fiel a `join_main`
    de `[S01]`); codec de fase tolerante (nombre desconocido → NOT_STARTED).
- **Validación:** `./gradlew :common:test` → **6 tests** verdes; round-trip NBT con `NbtOps` (sin bootstrap de
  Minecraft), tolerancia a NBT ausente/corrupto/futuro, puerta de escritura. 127 tests en total.
- **Resultado:** contrato central estable y serializable; patrón listo para que cada fase enchufe su sub-estado.

---

## F1 · DJT-018 — `DataVersion` + `MigrationChain` + `Migration` (migración idempotente)

- **Qué:** migrar `PlayerNinjaData` de esquemas antiguos al actual, en orden y de forma idempotente. Primera
  migración placeholder v0→v1.
- **Archivos:** `common/.../data/DataVersion.java`, `common/.../data/migration/Migration.java`,
  `MigrationChain.java`; test `common/src/test/.../data/migration/MigrationChainTest.java`.
- **Motivo:** `[ADD/03 §2.14]`, `[ADD/04 §4]`, `[ADD/10 data]`. Migración no idempotente corrompe estado (S20-R4).
- **Decisiones técnicas:**
  - **Migración a nivel de NBT (`CompoundTag→CompoundTag`), antes de decodificar** con el codec. Razón: el
    codec (`optionalFieldOf`) ya tolera cambios aditivos; la cadena existe para cambios estructurales, que
    a nivel de objeto ya se habrían perdido en el decode (campo desconocido → ignorado).
  - **Idempotencia por version-gating:** una vez el NBT está en `CURRENT`, re-migrar no hace nada →
    `migrate(migrate(x)) == migrate(x)`. El input **no se muta** (se copia al entrar).
  - Versión ausente → `DataVersion.INITIAL` (más antigua); versión futura → no migra + aviso; falta de paso
    intermedio → `IllegalStateException` (no se salta ninguna migración).
  - `Migration.of(fromVersion, fn)` para registro cómodo; `MigrationChain.forCurrentSchema()` registra v0→v1
    (placeholder identidad; la cadena escribe la nueva versión).
  - Logging con `System.Logger` (JDK).
- **Validación:** `./gradlew :common:test` → **7 tests** verdes: migra legado→actual, idempotencia, no-muta,
  versión futura, falta de paso, duplicado rechazado, e integración migrar→decodificar (DJT-017). 134 en total.
- **Resultado:** migración idempotente lista; DJT-019 la enganchará en el codec del attachment.

---

## F1 · DJT-019 — `NinjaData.get` sobre `AttachmentService` (attachment real)

- **Qué:** registrar el attachment real de `PlayerNinjaData` (reemplaza el dummy de DJT-004) y la fachada
  `NinjaData.get(player)` (getOrCreate + migración al cargar); política de copia en respawn.
- **Archivos:** `common/.../data/NinjaData.java`; `common/.../registry/ModAttachments.java` (registra
  `player_ninja_data`); `common/.../debug/NinjaDataDebugCommand.java` (temporal, valida runtime);
  `common/.../DojutsuMod.java` (wiring). **Eliminados:** `debug/DummyAttachment.java`,
  `debug/DummyAttachmentCommand.java`. Test: `common/src/test/.../data/NinjaDataTest.java`.
- **Motivo:** `[ADD/04 §4, §7]`, `[ADD/03 §2]`. Habilita a todos los consumidores por jugador. RM-6.
- **Decisiones técnicas:**
  - **Codec migratorio (`NinjaData.PERSISTENT_CODEC`):** al decodificar convierte el input a NBT, corre
    `MigrationChain.forCurrentSchema()` y decodifica con `PlayerNinjaData.CODEC`; al codificar delega en el
    codec normal. Así la migración es transparente y ocurre al deserializar en cualquier loader (encaja
    DJT-018 en el attachment sin hooks por loader).
  - **`copyOnDeath=true`** en el registro → el estado ninja persiste entre respawns. `get()` es getOrCreate
    en ambos loaders; la mutación in-place del objeto adjunto persiste al guardar.
  - **Retirado el andamiaje dummy** de DJT-004 (`DummyAttachment`/`DummyAttachmentCommand`); en su lugar,
    comando temporal `/dojutsuninja get|set <fase>` para validar persistencia (se retira en DJT-026).
  - `ModAttachments` registra el attachment con `NinjaData.PERSISTENT_CODEC`; `NinjaData` lo accede — sin
    ciclo de init (el codec no referencia el handle).
- **Validación:** `./gradlew :common:test` → **3 tests** del codec migratorio verdes (137 en total);
  `./gradlew build` multiloader verde. **Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric**
  (2026-07-12): `set`→relogin→persiste, muerte/respawn→persiste, cambio de dimensión→persiste.
- **Resultado:** estado real por jugador accesible y persistente en ambos loaders. **EP-DATA completo.**

---

# Fase 1 — EP-CORE (motor: identidad, tick, ciclo de vida)

---

## F1 · DJT-020 — `PlayerRef` (identidad por UUID)

- **Qué:** referenciar jugadores/dueños por UUID nativo, eliminando el `player_id 1..10` y su límite de 10.
- **Archivos:** `common/.../core/identity/PlayerRef.java`; test `.../core/identity/PlayerRefTest.java`.
- **Motivo:** `[ADD/00 §2.4]`, `[ADD/04 §4]`, `[S01]`. Base del "owner" de entidades (F4: S05/S06/S15/S16/S09).
- **Decisiones técnicas:**
  - `record PlayerRef(UUID uuid)`: **solo guarda el UUID**, nunca una referencia dura al `Player` (evita
    fugas de memoria); igualdad por UUID.
  - Resolución segura: `resolve(Function<UUID,T>)` genérico (testeable con lookup fake) y `resolve(MinecraftServer)`
    → `Optional<ServerPlayer>` vacío si offline (no asume online, no crashea). `isOnline(server)`.
  - Capa `core` (usa MC); primer paquete `core.identity` de F1.
- **Validación:** `./gradlew :common:test` → **5 tests** verdes (142 en total): guarda UUID, resuelve online,
  vacío si offline, igualdad, UUID nulo rechazado.
- **Resultado:** identidad estable por UUID; sin límite de jugadores ni rastro de player_id.

---

## F1 · DJT-021 — `PlayerTickSystem` + `PlayerTickPipeline` (motor por tick)

- **Qué:** pipeline ordenado por prioridad al que cada módulo se engancha, preservando el orden del datapack.
- **Archivos:** `common/.../core/TickPhase.java`, `PlayerTickSystem.java`, `PlayerTickPipeline.java`;
  test `.../core/PlayerTickPipelineTest.java`.
- **Motivo:** `[ADD/04 §5]`, `[ADD/10 core]`, `[S01 §4]`. Punto de acoplamiento central del motor.
- **Decisiones técnicas:**
  - **`TickPhase` (enum)** expresa el orden invariante completo de `[S01 §4]`: CHAKRA, STRAIN, WATER_WALK,
    JUTSU_TIMERS, DOJUTSU, SAGE, EMPOWERMENT, JINCHURIKI, THROWING, SUMMONING, PROGRESSION, UNLOCKS. Poblado
    desde el día 1 → añadir un sistema en F2+ elige su fase y **no toca `core`** (OCP). CHAKRA primero
    (invariante: repone antes de consumir).
  - `PlayerTickSystem` (interfaz): `phase()` + `tick(ServerPlayer)`; `core` no conoce la lógica concreta
    (inyección).
  - `PlayerTickPipeline`: ordena por fase con `List.sort` (estable → orden de registro dentro de la misma
    fase); registro dinámico respeta prioridad. **Sin reset de input** (no polling). Aislamiento por jugador
    será de DJT-022.
- **Validación:** `./gradlew :common:test` → **5 tests** verdes (147 en total): orden por fase pese al orden
  de registro, chakra primero, estabilidad intra-fase, registro dinámico, pipeline vacío. Sistemas fake (la
  prueba con chakra real llega en F2).
- **Resultado:** motor por tick ordenado y desacoplado; los módulos se enganchan sin tocar `core`.

---

## F1 · DJT-022 — `ServerTickDispatcher` + `ModScheduler` (tick del servidor + tareas diferidas)

- **Qué:** enganchar el tick del servidor y ejecutar 3 fases (jugadores / entidad-global placeholder /
  scheduler); scheduler que reemplaza `schedule 1s/3600s`.
- **Archivos:** `common/.../core/ServerTickDispatcher.java`, `common/.../core/scheduler/ModScheduler.java`;
  `debug/SchedulerDebugCommand.java` (temporal); `DojutsuMod.java` (wiring). Test:
  `common/src/test/.../core/scheduler/ModSchedulerTest.java`.
- **Motivo:** `[ADD/04 §5]`, `[ADD/05 tabla "Tick"]`.
- **Decisiones técnicas:**
  - Hook cross-loader con **`TickEvent.SERVER_POST`** de Architectury (sus eventos funcionan; solo el
    networking estaba roto) — consistente con las convenciones. Corre en el hilo del servidor; **no itera
    `@e` global** (solo `getPlayerList().getPlayers()`).
  - **3 fases:** jugador (`PlayerTickPipeline.run` por jugador, **con try/catch por jugador** para aislar
    fallos), entidad/global (placeholder), scheduler (`ModScheduler.tick`).
  - `ModScheduler`: `PriorityQueue` por (tickVencimiento, secuencia); `schedule(delay)` vence en
    `currentTick+max(0,delay)` (retardo ≤0 → próximo tick, no "en el pasado"); `tick()` drena vencidas
    aislando el fallo de cada tarea. Lógica pura, unit-testeada.
  - Engranaje accesible por `ServerTickDispatcher.get()` (pipeline + scheduler) para que los módulos de F2+
    registren sistemas y programen tareas. Wiring provisional en `init()`; se consolidará en `DojutsuLifecycle`
    (DJT-023).
  - Comando temporal `/dojutsusched count|in <ticks>` (usa `PlayerRef` para no retener al jugador).
- **Validación:** `./gradlew :common:test` → **7 tests** del scheduler verdes (154 en total); `./gradlew build`
  multiloader verde. **Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric** (2026-07-12):
  `/dojutsusched count` crece cada tick, `/dojutsusched in 100` dispara a ~5 s.
- **Resultado:** motor por tick enganchado y scheduler operativo en ambos loaders.

---

## F1 · DJT-023 — `DojutsuLifecycle` (consolida el wiring de listeners)

- **Qué:** punto único de suscripción de listeners del loader y setup de arranque; reemplaza lo estático de
  `main/load`.
- **Archivos:** `common/.../core/DojutsuLifecycle.java`; `DojutsuMod.java` (delega en él; se retira el wiring
  reubicado).
- **Motivo:** `[ADD/04 §2]`, `[ADD/05]`.
- **Decisiones técnicas:**
  - `DojutsuLifecycle.init()` (llamado una vez desde `DojutsuMod.init()`, con guard `initialized`):
    stubs `loadConfig()`/`registerNetworkPayloads()` (TODO DJT-025/027), registra el `ServerTickDispatcher`
    (pipeline+scheduler) y el reload listener (movidos desde `DojutsuMod.init()`), y suscribe `PLAYER_JOIN`
    / `PLAYER_QUIT` (Architectury, server-side).
  - **Suscripción una sola vez** (init no se re-ejecuta en `/reload`; guard defensivo). **Aislado de cliente**
    (solo hooks server-side; el código de cliente sigue en `initClient()`).
  - Muerte/respawn (DJT-024) y carga de nivel + hardcore (DJT-025) se suscribirán aquí en sus tickets; se
    evita registrar handlers vacíos ahora (correrían en cada muerte de entidad sin hacer nada).
- **Validación:** `./gradlew build` multiloader verde (154 unit tests; DJT-023 es wiring, sin nuevos unit
  tests). **Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric** (2026-07-12): logs de
  arranque (init/stubs), `Jugador X se unio`/`salio`, `/dojutsusched count` crece (tick reubicado).
- **Resultado:** wiring de ciclo de vida centralizado y verificado; base lista para enganchar muerte/respawn.

---

## F1 · DJT-024 — `DeathHandler` + `RespawnHandler` (muerte/respawn)

- **Qué:** enganchar muerte/respawn con guards correctos y dejar la estructura + hooks para la penalización
  real (chakra/strain/modos llegan en F2+).
- **Archivos:** `common/.../core/lifecycle/DeathHandler.java`, `RespawnHandler.java`;
  `core/DojutsuLifecycle.java` (suscribe `LIVING_DEATH` y `PLAYER_RESPAWN`); test
  `.../core/lifecycle/DeathHandlerTest.java`.
- **Motivo:** `[ADD/04 §6]` (`main/death`, `main/respawn`).
- **Decisiones técnicas:**
  - **Guard testeable** `DeathHandler.appliesPenalty(GameType)`: penaliza en SURVIVAL/ADVENTURE, no en
    CREATIVE/SPECTATOR (cubre el borde "muerte en creativo/espectador"). `LIVING_DEATH` filtra a
    `ServerPlayer` (no penaliza mobs).
  - **Hooks/TODO F2:** la penalización concreta (½ chakra, strain=0, limpiar mrpills, RFSS) y la
    desactivación de modos (sage/puertas/sellos/soah/susanoo/formas) + recálculos + sync (DJT-027) son
    hooks, porque esos campos/modos no existen aún. Ahora solo el guard + el enganche + logs de traza.
  - Hardcore: la muerte dispara sin lógica destructiva; el respawn no ocurre → `RespawnHandler` no corre.
  - Handlers suscritos desde `DojutsuLifecycle` (punto único, DJT-023).
- **Validación:** `./gradlew build` multiloader verde; **2 tests** del guard verdes (156 en total).
  **Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric** (2026-07-12): morir en survival
  loguea penalización + respawn; en creativo/espectador el guard no penaliza.
- **Resultado:** muerte/respawn enganchados con guards correctos; la penalización real se conectará en F2 sin
  tocar el enganche.

---

## F1 · DJT-025 — `DojutsuConfig` + detección de Hardcore

- **Qué:** config editable equivalente a `properties` y lectura del flag hardcore sin matar al jugador.
- **Archivos:** `common/.../core/config/DojutsuConfig.java`; `core/DojutsuLifecycle.java` (carga config +
  hook de carga de nivel con detección de hardcore); test `.../core/config/DojutsuConfigTest.java`.
- **Motivo:** `[ADD/04 §2]`, `[ADD/05 tabla "Carga de nivel"]`, `[S01]`.
- **Decisiones técnicas:**
  - `DojutsuConfig` (record) con las claves globales de `properties` y **defaults exactos** de `[S01]`
    (verificados contra el datapack): AllowCustomTrader/AllowShinobis/AllowMultJinchuriki=1,
    CheckHardcore/UseTraderSpawnRate=0, CustomMangekyoObtainable=1, KillMob=1/Player=3/Boss=200,
    TraderSpawnRate=1, TraderSpawnChance=1, NatureEnergyCharge=1.
  - `fromProperties(Properties)` **puro y testeable**: clave ausente → default; valor inválido (int/bool) →
    default + aviso; acepta `1/0` y `true/false`. `load()` lee/crea `config/dojutsu.properties` vía
    `Platform.getConfigFolder()`; `get()` expone la instancia.
  - **Detección de hardcore no destructiva** por `level.getServer().isHardcore()` en `SERVER_LEVEL_LOAD`
    (solo overworld), reemplazando el "matar a un jugador" del datapack.
  - Las claves de tuning de Modo Sabio (`GatherTimeLevel_*`) se difieren al módulo sage (no al config global).
- **Validación:** `./gradlew build` multiloader verde; **6 tests** de config verdes (162 en total).
  **Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric** (2026-07-13): `Config cargada` +
  `Mundo hardcore = false` en mundo normal (se crea el .properties); `= true` en hardcore sin matar a nadie.
- **Resultado:** config global cargable/editable con defaults fieles; hardcore detectado sin efectos destructivos.

---

## F1 · DJT-026 — `AdminCommands` (`reset_ninja` + stubs; cierra EP-CORE)

- **Qué:** comandos admin equivalentes a `cheats/`, incluido el reset de ninja (= objeto nuevo).
- **Archivos:** `common/.../core/command/AdminCommands.java`; `data/NinjaData.java` (`reset`); `DojutsuMod.java`
  (registro). `[ADD/00 §2.5]`, `[S00 §7 nota cheats]`, `[ADD/03 §7 invariantes]`.
- **Decisiones técnicas:**
  - `/dojutsu` con **permiso de op (nivel 2)**; `reset_ninja [target]` reemplaza `PlayerNinjaData` por una
    **instancia nueva** (`NinjaData.reset` → `handle.set(player, new PlayerNinjaData())`) — reset total, sin
    reset campo-a-campo, imposible olvidar un campo o desincronizar (corrige S01-R2).
  - Stubs registrados de `give_six_paths`, `reset_cooldowns`, `restore_all`, `set_test_ninja`,
    `spawn_shinobi_villager` (mensaje "pendiente"; se completan en su fase).
  - Target online vía `EntityArgument.player` (self por defecto). Sync completo tras reset = TODO(DJT-027).
  - Comandos de depuración (`/dojutsuninja`, `/dojutsusched`) se mantienen: `/dojutsuninja get/set` es la
    herramienta para observar/validar el reset hasta que el HUD de F2 permita observar el estado.
- **Validación:** `./gradlew build` multiloader verde (162 tests; el reset es "instancia nueva", ya cubierto
  por los defaults de DJT-017; el comando es wiring). **Validación runtime CONFIRMADA por el usuario en
  NeoForge y Fabric** (2026-07-13): set COMPLETED → reset_ninja → get muestra NOT_STARTED; stub responde
  "pendiente"; sin op no aparece.
- **Resultado:** reset total operativo + stubs. **EP-CORE completo.**

---

# Fase 1 — EP-NETWORK-BASE (sync del estado)

---

## F1 · DJT-027 — `SyncNinjaDataPayload` (full+delta) + `DirtyTracker`

- **Qué:** enviar snapshot completo (join/respawn/dimensión) y deltas (cambios) del estado observable al
  cliente (S2C). Retira el ping-pong de F0.
- **Archivos:** `common/.../network/SyncNinjaDataPayload.java`, `NinjaSync.java`; `data/ObservableField.java`,
  `data/DirtyTracker.java`; `PlayerNinjaData.java` (tracker transitorio + marca en `setOnboarding`); wiring en
  `DojutsuLifecycle`/`RespawnHandler`/`AdminCommands`/`NinjaDataDebugCommand`. **Eliminados:** ping-pong F0
  (`PingPongDebug`, `PingPongClientDebug`, `PingPayload`, `PongPayload`). Test: `data/DirtyTrackerTest.java`.
- **Motivo:** `[ADD/07]`, `[ADD/03 §2 "snapshot"]`, `[ADD/10 network]`. Depende de DJT-019 + DJT-005.
- **Decisiones técnicas:**
  - `SyncNinjaDataPayload` (S2C, record) con flag `full` + snapshot observable (en F1, la fase de onboarding
    — único campo observable; `StreamCodec` con `BOOL` + fase por ordinal VAR_INT, con clamp defensivo).
  - `DirtyTracker` (`EnumSet<ObservableField>`), **transitorio** por jugador (no se persiste); la puerta de
    escritura `setOnboarding` lo marca. `PlayerNinjaData` lo lleva como campo no serializado.
  - `NinjaSync`: `sendFull` (join/respawn/dimensión; limpia el tracker), `sendDelta` (no-op si el tracker está
    vacío), `register()` (S2C) y handler de cliente (log; DJT-028 escribirá en `ClientNinjaData`).
  - **Solo viaja lo observable** (`dataVersion` interno no). Con un único campo, el delta lleva el mismo dato
    que el full (solo cambia el flag); F2 ampliará payload/tracker para deltas por-campo reales.
  - Ping-pong F0 retirado (ya no hacía falta; el sync real lo sustituye). `initClient()` queda limpio.
- **Validación:** `./gradlew build` multiloader verde; **5 tests** de `DirtyTracker` verdes (167 en total).
  **Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric** (2026-07-13): log de cliente
  `Sync recibido` en join (full), tras `/dojutsuninja set` (delta), reset y cambio de dimensión (full).
- **Resultado:** sync base del estado observable operativo (full+delta); a falta de la confirmación runtime.

---

## F1 · DJT-028 — `ClientNinjaData` (cache read-only en cliente; cierra F1)

- **Qué:** cache de solo lectura en cliente que recibe los payloads de sync y guarda el snapshot observable
  para el HUD/GUI.
- **Archivos:** `common/.../client/ClientNinjaData.java`; `network/NinjaSync.java` (el handler escribe en la
  cache); `DojutsuMod.initClient()` (limpia al salir del mundo). Test: `client/ClientNinjaDataTest.java`.
- **Motivo:** `[ADD/10 client]`, `[ADD/07]`. Depende de DJT-027.
- **Decisiones técnicas:**
  - `ClientNinjaData` es un **holder estático** (un cliente por proceso) **sin dependencias de MC-cliente**
    (solo `OnboardingState.Phase` + logger) → es client-only por uso, pero inocuo aunque no se cargue en
    servidor dedicado (nunca se referencia desde código de servidor).
  - `applyFull` habilita la cache; `applyDelta` se **ignora antes del primer full** (evita estado incoherente);
    `clear` la vacía al cambiar de mundo (`ClientPlayerEvent.CLIENT_PLAYER_QUIT`, registrado en `initClient`,
    client-only).
  - El handler `NinjaSync.onClientReceive` (común, corre solo en cliente) pasa de loguear a escribir en la cache.
  - Read-only: no se persiste; el cliente **nunca** decide gameplay a partir de ella (autoridad del servidor).
- **Validación:** `./gradlew clean build` multiloader verde; **5 tests** de `ClientNinjaData` verdes
  (172 en total). **Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric** (2026-07-13):
  log de cliente `Cache cliente (full/delta)` en join y tras `/dojutsuninja set`; se limpia y rehidrata al reentrar.
- **Resultado:** cache observable en cliente operativa. **Cierra EP-NETWORK-BASE y la Fase 1.**

---

# CIERRE DE FASE 1 — 2026-07-13

**Fase 1 (Núcleo, dominio y estado) COMPLETADA y validada en runtime en NeoForge y Fabric.**

- **Épicas:** EP-DOMAIN (DJT-010…016), EP-DATA (DJT-017…019), EP-CORE (DJT-020…026), EP-NETWORK-BASE
  (DJT-027…028). **19 tickets, todos ✅.**
- **Cobertura:** 172 tests unitarios de dominio/datos verdes; `./gradlew clean build` multiloader verde.
- **DoD de fase alcanzada:** jugador entra → `PlayerNinjaData` (defaults) → tick pipeline corre → modificar
  estado y reloguear lo persiste → morir aplica guards (½ chakra/strain como hooks F2) → respawn (hooks) →
  `/dojutsu reset_ninja` deja defaults → migración transparente (idempotente) → estado observable
  sincronizado al cliente (full/delta) y cacheado read-only.
- **Contrato central estable:** `PlayerNinjaData` con patrón de sub-estado enchufable + versionado; cada fase
  posterior añade su sub-estado sin reescritura.
- **Deuda/hooks abiertos para F2+:** penalización de muerte real (½ chakra, strain=0) y desactivación de modos
  en respawn (hooks listos); sync HUD real; puerto `AttributeService` (adjuntar atributos a `Player`);
  `GatherTimeLevel_*` (tuning sage) en el módulo sage; deltas por-campo cuando haya >1 observable; retirar
  `/dojutsuninja` y `/dojutsusched` cuando el HUD de F2 permita observar el estado.

---

# FASE 2 — Recursos y progresión (VERTICAL SLICE) · inicio 2026-07-14

> Épicas: EP-CHAKRA, EP-PROGRESSION, EP-CLIENT-BASE. Objetivo: chakra vivo + XP/nivel/rango + HUD/menú
> (validación arquitectónica end-to-end). Un ticket a la vez. Decisión de arranque: se sigue el backlog de
> diseño (fuente de verdad) — el chakra usa `maxChakra` como campo de `ChakraState`, **sin** el puerto
> `AttributeService` (las notas de CLAUDE.md/handoff que lo daban por bloqueante eran más cautas de lo que la
> ficha exige; `AttributeService` se difiere a cuando un sistema necesite modificadores de atributo vanilla).

## F2 · DJT-030 — `ChakraState` + `ChakraService` (consume/restore/has)

- **Qué:** sub-estado de chakra en `PlayerNinjaData` y su única puerta de escritura, con clamp `[0,max]` en
  cada operación; chakra marcado observable y sincronizado al cliente (para el HUD de DJT-041).
- **Archivos (nuevos):** `common/.../data/state/ChakraState.java`, `common/.../chakra/ChakraService.java`,
  `common/.../debug/ChakraDebugCommand.java`; tests `data/state/ChakraStateTest.java`,
  `chakra/ChakraServiceTest.java`.
- **Archivos (editados):** `data/PlayerNinjaData.java` (campo `chakra` + getter + puerta `setChakra` + línea de
  codec), `data/ObservableField.java` (+`CHAKRA`), `network/SyncNinjaDataPayload.java` (+`chakra`/`maxChakra`,
  VAR_INT), `network/NinjaSync.java` (`snapshot()` incluye chakra en full/delta),
  `client/ClientNinjaData.java` (cachea chakra/maxChakra), `DojutsuMod.java` (registra el comando de debug);
  tests `data/PlayerNinjaDataTest.java` y `client/ClientNinjaDataTest.java` (ajustados a las nuevas firmas).
- **Motivo:** `[S02]`, `[ADD/03 §2.1]`, `[ADD/10 chakra]`. Depende de DJT-017, DJT-010, DJT-027.
- **Decisiones técnicas:**
  - `ChakraState` = **value object inmutable** (record) con `DEFAULT`+`CODEC`, patrón de sub-estado enchufable
    (como `OnboardingState`). Campos de `[S02]`: `chakra`/`maxChakra`(=100), `naturalChakra`/`maxNaturalChakra`
    (=100), `chakraTimer`, `jugoTimer`. **Chakra inicial 0** (fiel al datapack: inicializa `d.chakra` a 0). El
    constructor compacto **sanea el invariante** (maxes ≥ 0, actuales en `[0,max]`, timers ≥ 0) como defensa
    ante NBT corrupto.
  - `ChakraService` = **única puerta de escritura** del chakra normal (`has`/`consume` todo-o-nada/`restore`/
    `restoreFull`). Opera sobre `PlayerNinjaData` (capa `data`, sin `ServerPlayer`) → **testeable sin MC**. El
    clamp se **delega en el dominio puro `Resource`** (DRY, ya probado); la escritura pasa por
    `PlayerNinjaData.setChakra`, que marca `ObservableField.CHAKRA` sucio. El disparo del sync es del llamador.
  - `naturalChakra`/timers se **persisten** pero aún no tienen mutador (los escriben la regeneración DJT-031 y
    el Modo Sabio F6). Sin `AttributeService` (acordado): el máximo vive en el estado.
  - **Sync:** el payload lleva ahora `chakra`+`maxChakra`; con pocos observables el delta reenvía todo lo
    observable (delta por-campo real = deuda documentada). Cliente cachea en `ClientNinjaData` (read-only).
  - **NO se bumpea `dataVersion`:** la tolerancia de `optionalFieldOf` da el default a los saves de F1 sin la
    rama `chakra` (sin migración).
  - `/dojutsuchakra get|consume <n>|restore <n>|full` = andamiaje temporal (se retira con el HUD DJT-041);
    usa `integer(0)` para respetar el contrato no-negativo de `Resource`; sincroniza tras cada cambio.
- **Autorrevisión:** una sola puerta de escritura; clamp centralizado en `Resource`; `core` intacto (OCP);
  consumo rechazado no marca observable (no hubo escritura); sin duplicación relevante.
- **Validación:** `./gradlew clean build` multiloader **verde**; **188 tests** verdes (172 + 16 nuevos:
  6 `ChakraState`, 8 `ChakraService`, 2 en `PlayerNinjaData`). **Validación runtime CONFIRMADA por el usuario
  en NeoForge y Fabric** (2026-07-14): `/dojutsuchakra` consume/restaura con clamp, persiste al reloguear y
  sincroniza al cliente.
- **Resultado:** chakra persistente, mutable con clamp por una única puerta, y sincronizado al cliente. Base de
  la regeneración (DJT-031), reposición (DJT-032), penalización de muerte (DJT-033) y HUD (DJT-041).

## F2 · DJT-031 — `RegenService` (regeneración por tick, tabla de `[S02]`)

- **Qué:** regeneración de chakra por tick, fiel a `[S02]` (umbrales 120/60/30/15 e incrementos por factor),
  corriendo **primero** en el pipeline (`TickPhase.CHAKRA`), antes de cualquier consumo. Incluye la regen
  pasiva de chakra natural del clan Jugo (mecanismo presente pero **inactivo** hasta F3).
- **Archivos (nuevo):** `common/.../chakra/RegenService.java` (`PlayerTickSystem`); test
  `chakra/ChakraRegenTest.java`.
- **Archivos (editados):** `chakra/ChakraService.java` (`advanceRegen` / `advanceNaturalRegen`, lógica pura),
  `data/state/ChakraState.java` (withers `withChakraTimer`/`withNaturalChakra`/`withJugoTimer`),
  `data/PlayerNinjaData.java` (`setChakra` marca observable **solo si cambia la proyección observable**),
  `core/DojutsuLifecycle.java` (registro del sistema en el pipeline), `debug/ChakraDebugCommand.java`
  (`/dojutsuchakra regen <factor>` para validar factores in-game).
- **Motivo:** `[S02]`, `[ADD/10 chakra "timer→pulso"]`, `[ADD/03 §2.1]`. Depende de DJT-030, DJT-021, DJT-010.
- **Decisiones técnicas:**
  - **Se reutiliza el dominio `RegenPolicy` (DJT-010)**, que ya reproduce toda la tabla de `[S02]` y la
    resolución de combinaciones. `RegenService` no reimplementa la tabla: solo cablea el tick, deriva los
    factores del jugador y dispara el sync.
  - **El timer vive en `ChakraState.chakraTimer` (persistido)**, no en el objeto transitorio `RegenPolicy`
    (que nace con timer=0 en cada `resolve`). `advanceRegen` acumula el timer persistido y, al umbral, pulsa.
  - **SRP:** `RegenService` conoce jugador/mundo (guards espectador/muerto, factores, sync) — acoplado a MC;
    `ChakraService.advanceRegen/advanceNaturalRegen` es **pura** (sobre `PlayerNinjaData`) → testeable sin MC.
  - **`setChakra` inteligente:** marca `ObservableField.CHAKRA` solo si cambia chakra/maxChakra; así el timer
    (cada tick) y el chakra natural (no observables) **no** generan deltas de red inútiles. Solo el pulso que
    cambia el chakra sincroniza (`NinjaSync.sendDelta`).
  - **Factores inactivos:** clan Otsutsuki/Uzumaki, ADN Hashirama y Modo Sabio 1/2 (F3/F6) y el clan Jugo (F3)
    aún no existen → `activeFactors` devuelve vacío (regen estándar 120/+3) y `hasJugoClan` devuelve `false`.
    Patrón "presente pero inactivo" (igual que `RegenPolicy` ya acepta esos factores). Se enchufan luego sin
    tocar el resto. `/dojutsuchakra regen <none|otsutsuki|uzumaki|hashirama|sage1|sage2>` fuerza factores para
    validar la regen acelerada in-game (andamiaje temporal, se retira con natures/sage).
  - **Guards:** sin regen para espectador ni jugador muerto (`isSpectator()`/`!isAlive()`).
- **Autorrevisión:** timer persistido correctamente; el "clamp cada tick" del datapack queda subsumido por el
  invariante siempre-válido de `ChakraState`; mutación en sitio (misma referencia del attachment); `core`
  intacto (OCP); única puerta de escritura respetada.
- **Validación:** `./gradlew clean build` multiloader **verde**; **197 tests** verdes (188 + 9 de
  `ChakraRegenTest`: tabla estándar/Uzumaki, timer persistido, observable solo en pulso, chakra natural Jugo).
  **Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric** (2026-07-14): regen base +3/6s,
  acelerada con `/dojutsuchakra regen uzumaki`, sin regen al máximo ni en espectador.
- **Resultado:** el chakra se regenera solo por tick a la tasa correcta; base de la reposición (DJT-032) y del
  HUD (DJT-041). Con clanes/sabio (F3/F6) la regen acelerada se activa sin tocar `RegenService`.

## F2 · DJT-032a — Reposición de chakra por dormir (evento real)

> **Nota de división:** DJT-032 se dividió porque los eventos que necesita no son cross-loader en Architectury
> 13.0.8 (verificado). **DJT-032a = dormir→chakra** (este; ambos loaders, sin mixin). **DJT-032b = comer→chakra**
> (pendiente; requiere un mixin de Fabric porque fabric-api no tiene evento de "terminar de comer"). Decisión de
> alcance aprobada por el usuario (2026-07-14).

- **Qué:** al despertar de una noche completa, el chakra se repone al máximo (fiel a `chakra/sleep/wake_up` de
  `[S02]`). Reemplaza el bucle `schedule 1s` + advancement `slept_in_bed` del datapack por el evento nativo.
- **Archivos (nuevos):** `common/.../chakra/SleepChakraHandler.java`;
  `neoforge/.../DojutsuNeoForgeServerEvents.java`; `fabric/.../DojutsuFabricServerEvents.java`.
- **Archivos (editados):** `neoforge/.../DojutsuNeoForge.java` y `fabric/.../DojutsuFabric.java` (registran los
  eventos nativos del server).
- **Motivo:** `[S02]`, `[ADD/05 tabla "Dormir"]`, `[ADD/03 §2.1]`. Depende de DJT-030.
- **Decisiones técnicas:**
  - **Eventos nativos por loader, no Architectury** (que no los tiene): NeoForge `PlayerWakeUpEvent`
    (bus del juego); Fabric `EntitySleepEvents.STOP_SLEEPING` (fabric-api, sin mixin). Se **abstraen en los
    adaptadores** (`Dojutsu<Loader>ServerEvents`), que delegan en el handler común `SleepChakraHandler`
    (patrón "push": el adaptador suscribe, el común decide). Coherente con `[ADD/05 §línea 6]`.
  - **Excepción documentada al "punto único de suscripción":** los eventos loader-nativos se suscriben en el
    adaptador (no en `DojutsuLifecycle`, que solo cubre los cross-loader de Architectury).
  - **`SleepChakraHandler` decide con `Level.isDay()`** (fiel al `is_early_day` del datapack): solo la noche
    completa restaura; un sueño interrumpido de noche no repone. Timing correcto: el servidor avanza la hora a
    la mañana antes de despertar, así que `isDay()` ya es `true` en el evento. Filtra a `ServerPlayer` (aísla
    el lado servidor en ambos loaders).
  - **Reset de strain diferido:** `sleep/wake_up` también pone `eye_strain`/`eg_strain` a 0, pero esos
    sub-estados no existen hasta F5/F6 → hook `// TODO F5/F6` en el handler.
  - **Reposición progresiva (sueño parcial):** el `sleep/inc` (+max/20 por tick) del datapack es refinamiento
    del sueño interrumpido; se omite por ahora (la noche completa deja el chakra al máximo de todos modos).
- **Validación:** `./gradlew build` multiloader **verde**; **197 tests** verdes (la mutación `restoreFull` ya
  está cubierta por `ChakraServiceTest`; el handler es MC-coupled y se valida en runtime). **Validación runtime
  CONFIRMADA por el usuario en NeoForge y Fabric** (2026-07-14).
- **Bug encontrado y corregido en runtime:** el guard usaba `Level.isDay()`, pero `skyDarken` se calcula al
  inicio del tick y aún refleja la noche cuando el salto de sueño despierta al jugador en ese mismo tick →
  falso negativo, no restauraba. Fix: decidir por la hora del mundo (`getDayTime() % 24000 < 12000`, ya
  avanzada a la mañana al despertar) en vez del brillo del cielo. Log temporal de diagnóstico retirado.
- **Resultado:** dormir la noche entera rellena el chakra. Pendiente DJT-032b (comer→chakra, con mixin Fabric).

## F2 · DJT-032b — Reposición de chakra por comer (evento + primer mixin de Fabric)

- **Qué:** comer un alimento repone **+50** chakra (fiel a `chakra/eat_food` de `[S02]`). El `+100` de ramen
  depende del ítem (módulo `items`, S14/F8) → diferido.
- **Archivos (nuevos):** `common/.../chakra/FoodChakraHandler.java`;
  `fabric/.../mixin/LivingEntityMixin.java`; `fabric/src/main/resources/dojutsu.mixins.json`.
- **Archivos (editados):** `neoforge/.../DojutsuNeoForgeServerEvents.java` (+ `LivingEntityUseItemEvent.Finish`);
  `fabric/src/main/resources/fabric.mod.json` (referencia al mixin).
- **Motivo:** `[S02]`, `[ADD/05 tabla "Comer"]`, `[ADD/03 §2.1]`. Depende de DJT-030. Parte 2 del DJT-032 dividido.
- **Decisiones técnicas:**
  - **NeoForge:** evento nativo `LivingEntityUseItemEvent.Finish` (bus del juego) → `FoodChakraHandler`.
  - **Fabric — PRIMER MIXIN del proyecto:** fabric-api no tiene evento de "fin de uso de ítem", así que se
    mixinea `LivingEntity#completeUsingItem` (HEAD) y, solo para `ServerPlayer`, se delega en el handler común
    con `getUseItem()`. Infra: `dojutsu.mixins.json` (`compatibilityLevel JAVA_21`), referenciado en
    `fabric.mod.json`. **architectury-loom auto-genera el refmap** (`dojutsu-fabric-fabric-refmap.json`, target
    resuelto a intermediary `class_1309.method_6040`) y lo auto-inyecta en la config — sin configuración extra
    en `build.gradle`. El mixin vive solo en el módulo `fabric` (NeoForge no lo ve).
  - **Handler común `FoodChakraHandler`:** filtra por componente `DataComponents.FOOD` (excluye pociones/leche,
    fiel a `eat_food`), `ChakraService.restore(50)` (clamp) + `sendDelta`. Loader-agnóstico.
- **Autorrevisión:** guard de comida correcto; sin doble disparo; el mixin solo actúa en `ServerPlayer`
  (lado servidor); comer al máximo clampa y el smart-gate evita delta inútil.
- **Validación:** `./gradlew build` multiloader **verde**; **197 tests** verdes (la mutación `restore` ya está
  cubierta por `ChakraServiceTest`; los handlers son MC-coupled y se validan en runtime); refmap del mixin
  verificado en el jar. **Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric** (2026-07-14):
  comer +50 con clamp; pociones/leche no reponen; el mixin de Fabric aplica correctamente.
- **Resultado:** comer repone chakra en ambos loaders. **Cierra DJT-032** (dormir 032a + comer 032b). Queda
  disponible la infraestructura de mixins de Fabric para futuros hooks sin evento cross-loader.

## F2 · DJT-033 — Penalización de muerte = ½ chakra (wiring en `DeathHandler`)

- **Qué:** al morir en survival/adventure, `chakra = maxChakra/2` (mitad del **máximo**, no del actual). Completa
  el hook dejado en DJT-024. Fiel a `main/death` de `[S01]`.
- **Archivos (editados):** `common/.../core/lifecycle/DeathHandler.java` (rellena el TODO);
  `common/.../chakra/ChakraService.java` (nueva primitiva `set`); test `chakra/ChakraServiceTest.java` (+2).
- **Motivo:** `[S01]`, `[ADD/04 §6]`. Depende de DJT-024, DJT-030.
- **Decisiones técnicas:**
  - `ChakraService.set(data, value)`: puerta de escritura para asignaciones absolutas del datapack (clamp a
    `[0, maxChakra]` vía el invariante de `ChakraState`). `DeathHandler` expresa la política
    (`set(data, maxChakra/2)`); el servicio hace la mutación (SRP).
  - **½ del máximo, no del actual** (S01/`[ADD/04 §6]`): puede *subir* el chakra si el jugador muere con menos
    de la mitad. Cubierto por test.
  - **Guard ya presente** (`appliesPenalty`: solo SURVIVAL/ADVENTURE, nunca CREATIVE/SPECTATOR).
  - **Propagación:** se aplica sobre el jugador que muere; `copyOnDeath` (DJT-019) lo lleva al respawn y
    `RespawnHandler.sendFull` sincroniza al cliente (ya cableado). En hardcore es inocuo (sin respawn útil).
  - **Reset de strain diferido:** `main/death` también pone eye/eg strain a 0; esos sub-estados no existen hasta
    F5/F6 → hook `// TODO`.
- **Validación:** `./gradlew build` multiloader **verde**; **199 tests** verdes (197 + 2: `set` con clamp y
  penalización = ½ del max). **Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric** (2026-07-14).
- **Resultado:** morir en survival deja el chakra a la mitad del máximo, persistente al respawn.
  **Cierra EP-CHAKRA** (chakra vivo: estado, regen, comer/dormir, muerte).

## F2 · DJT-034 — Auditoría de economía (RA-4) + `ProgressionState` (abre EP-PROGRESSION)

- **Qué:** (1) auditoría de **todas** las fuentes de XP/puntos/costes del datapack a un dataset de referencia;
  (2) el sub-estado de progresión (skill points, 7 habilidades como `LeveledStat`, XP ninja, unlocks).
- **Archivos (nuevos):** `common/.../data/state/ProgressionState.java`, `common/.../data/state/Skill.java`,
  `common/src/main/resources/data/dojutsu/balance/xp_sources.json`; test `data/state/ProgressionStateTest.java`.
- **Archivos (editados):** `data/PlayerNinjaData.java` (sub-estado `progression` + puerta `setProgression`);
  `domain/progression/LeveledStat.java` (+`equals`/`hashCode`); test `data/PlayerNinjaDataTest.java` (+2).
- **Motivo:** `[S13]`, `[S20]`, `[S06]`, `[ADD/08 RA-4]`, `[ADD/03 §2.7]`. Depende de DJT-017, DJT-014.
- **Decisiones técnicas:**
  - **Auditoría (RA-4) → `xp_sources.json`** (dataset de REFERENCIA, no cargado por código): kills→puntos
    (config 1/3/200), gasto de punto (+1 stat / +2 ninja_xp; clan afín +3/+6), curva de XP (bandas de S13,
    cap 500), rango (umbrales S20), fuentes de ninja_xp y unlocks. Los valores no cuantificados en la ing.
    inversa se marcan **`TBD_datapack`** (se extraen al portar F3/F4). Nada se omite: base de balance única.
  - **`Skill` (enum, 7):** taijutsu/genjutsu/medical/fuinjutsu/kenjutsu (auto-nivelan) + senjutsu/cc
    (`autoLevels=false`, solo por puntos, `[ADD/00 §3]`). Las **afinidades** viven en `NatureProfile` (F3).
  - **`ProgressionState`:** value object inmutable (patrón enchufable), withers, codec **tolerante** (cada
    habilidad opcional; clamp de nivel/xp corrupto vía `safeLeveledStat`; relleno de habilidades ausentes).
    `unlocked` idempotente. **Escala compartida** afinidad↔skillpoint (`[S13-R1]`) documentada.
  - **Rango DERIVADO, no cacheado:** `rank()` = `NinjaRank.fromXp(ninjaXp)` (getter), no un campo persistido:
    satisface "derivado, no fuente de verdad" sin riesgo de desincronización (DJT-037 solo detectará el cambio).
  - **`LeveledStat.equals/hashCode`** por valor (level+xp): necesario para la igualdad de `ProgressionState`
    (se usa como VALOR del mapa, no clave → la mutabilidad no afecta a colecciones).
  - **`setProgression` aún no marca observable:** la sync de progresión al cliente llega con el menu/HUD
    (DJT-041/042), que añadirán su `ObservableField` y ampliarán el payload. Sin `dataVersion` bump.
- **Validación:** `./gradlew build` multiloader **verde**; **210 tests** verdes (199 + 11: 9 `ProgressionState`
  + 2 agregado). Sin comportamiento in-game todavía (la ficha marca prueba manual **N/A** = dataset + estado);
  la persistencia se cubre por round-trip NBT y usa el attachment ya validado. El comportamiento observable de
  progresión empieza en DJT-035 (kills→puntos).
- **Resultado:** economía auditada y sub-estado de progresión persistente. **Abre EP-PROGRESSION.** Base de
  `SkillPointService` (035), `LevelingService` (036), `RankService` (037) y `UnlockService` (038).

## F2 · DJT-035 — `SkillPointService` (kills → puntos; gasto → sube habilidad)

- **Qué:** matar entidades otorga skill points (por tipo de víctima, valores de config); gastar puntos sube una
  habilidad (+1 nivel y +2 ninja_xp por punto). Reemplaza los advancements `killed_*` y las `try_increase_*`.
- **Archivos (nuevos):** `common/.../progression/SkillPointService.java`;
  `common/.../debug/ProgressionDebugCommand.java` (`/dojutsuprogression get|award|spend`).
- **Archivos (editados):** `core/DojutsuLifecycle.java` (2ª suscripción a `LIVING_DEATH`: el killer gana puntos);
  `DojutsuMod.java` (registra el comando); test `progression/SkillPointServiceTest.java`.
- **Motivo:** `[S13]`, `[ADD/05 tabla "Kill"]`, `[ADD/03 §2.7]`. Depende de DJT-034.
- **Decisiones técnicas:**
  - **SRP:** `award(data, points)` y `spend(data, skill, points)` **puros** (mutan `PlayerNinjaData` por la
    puerta `setProgression`; testeables sin MC). `onKill(victim, source)` es el glue del evento de muerte.
  - **Kills → puntos por evento** (`EntityEvent.LIVING_DEATH`, cross-loader, junto a `DeathHandler`; sin
    advancements). `source.getEntity()` = responsable real → **cuenta al jugador también en kills por
    proyectil**. Guards: no-jugador y auto-muerte se ignoran.
  - **Puntos por víctima** (config `DojutsuConfig`, defaults del datapack): jugador `KillPlayerPoints`=3,
    jefe `KillBossPoints`=200 (jefes vanilla `EnderDragon`/`WitherBoss`; bestias con cola en F7),
    resto `KillMobPoints`=1.
  - **`spend` todo-o-nada:** rechaza si faltan puntos, si la cantidad no es positiva o si excede el cap 500;
    aplica +1 nivel/punto (afines de clan en F3), descuenta puntos y suma +2 ninja_xp/punto. **TODO DJT-036:**
    enrutar el ninja_xp por `XpApi` (única puerta de XP, emitirá `NinjaXpChangedEvent` para el rango).
  - Progresión aún no se sincroniza (sin HUD); se valida server-side con `/dojutsuprogression`.
- **Validación:** `./gradlew build` multiloader **verde**; **218 tests** verdes (210 + 8: award/spend, multi-punto,
  rechazos, cap, habilidad sin auto-nivel). **Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric** (2026-07-15).
- **Resultado:** matar suma skill points; gastarlos sube habilidades. Base de `LevelingService` (036) y del
  handler de gasto validado por payload (042).

## F2 · DJT-036 — `LevelingService` + `XpApi` (auto-nivelación por XP)

- **Qué:** añadir XP a una habilidad sube **todos los niveles que correspondan de una vez** (cap 500, sin la
  guardia "1 level-up/tick" del datapack) y emite eventos; `XpApi` es la **única puerta de escritura de XP**.
- **Archivos (nuevos):** `common/.../core/DomainEvents.java` (holder del bus compartido server-side);
  `common/.../progression/LevelingService.java` (motor puro); `common/.../progression/XpApi.java` (fachada MC);
  test `progression/LevelingServiceTest.java`.
- **Archivos (editados):** `progression/SkillPointService.java` (`spend` puro sin ninja_xp + sobrecarga MC
  `spend(ServerPlayer,...)` que enruta el ninja_xp por `XpApi`); `debug/ProgressionDebugCommand.java`
  (`spend` usa la sobrecarga MC; nuevo `xp <skill> <n>`); test `SkillPointServiceTest.java` (ajustado).
- **Motivo:** `[S13]`, `[ADD/03 §2.7]`, `[ADD/10 progression "subir todo"]`. Depende de DJT-034, DJT-016 (bus).
- **Decisiones técnicas:**
  - **REACTIVO, no por tick (decisión con matiz sobre la ficha):** la ficha decía "registro en pipeline", pero
    eso es el modelo de *polling* del datapack. F1 diseñó `LeveledStat.addXp` para subir multi-nivel al
    escribir; la propia checklist exige "multi-nivel en una operación / sin guardia 1/tick". Por tanto la
    nivelación ocurre **al añadir XP** (evento discreto), no sondeando cada tick. **No se registra ningún
    `PlayerTickSystem`** (no hay nada que sondear). Consistente con F1 y la checklist.
  - **`XpApi` = única puerta de XP** (fachada MC): resuelve estado + UUID y usa el bus compartido
    `DomainEvents.bus()`. `LevelingService` es el motor **puro** (recibe `DomainEventBus` inyectado →
    testeable sin MC, sin tocar el bus global).
  - **Eventos:** `addSkillXp` emite **1 `SkillLevelChangedEvent` agregado** (oldLevel→newLevel) solo si el
    nivel cambia; `addNinjaXp` emite `NinjaXpChangedEvent`. Base de `RankService` (037) y `UnlockService` (038,
    que deberá revisar el rango de niveles del evento agregado).
  - **Bus compartido** (`DomainEvents`): singleton por proceso (handlers sin estado); 037/038 se suscribiran.
  - **`spend` refactor:** la version pura solo sube nivel y descuenta puntos; la sobrecarga MC añade la
    recompensa de ninja_xp (+2/punto) por `XpApi` (emite evento → rango). `senjutsu`/`cc`: gastables por
    puntos, pero `addSkillXp` ignora su XP (sin auto-nivel).
  - **Afinidades:** `addAffinityXp` llega con `NatureProfile` (F3); su estado aún no existe.
- **Validación:** `./gradlew build` multiloader **verde**; **226 tests** verdes (218 + 8: multi-nivel, evento
  agregado, sin evento sin cambio, ignora sin-autonivel/no-positiva, cap, `addNinjaXp`). **Validación runtime
  CONFIRMADA por el usuario en NeoForge y Fabric** (2026-07-15).
- **Resultado:** la XP auto-nivela (multi-nivel, cap 500) y emite eventos. Base reactiva de rango (037) y
  desbloqueos (038).

## F2 · DJT-037 — `RankService` (ninja_xp → rango, reactivo)

- **Qué:** al cambiar la XP ninja, si se cruza un umbral de rango, se detecta y se notifica al jugador. El rango
  0..11 se deriva de `ninja_xp`; solo se reacciona **cuando cambia** (sin recálculo por tick).
- **Archivos (nuevos):** `common/.../progression/RankService.java`; test `progression/RankServiceTest.java`.
- **Archivos (editados):** `core/DojutsuLifecycle.java` (suscribe `RankService` al bus de dominio en el
  arranque); `debug/ProgressionDebugCommand.java` (nuevo `ninjaxp <n>` para cruzar umbrales y ver la notificación).
- **Motivo:** `[S20]`, `[ADD/05 §2]`, `[ADD/03 §2.7]`. Depende de DJT-036, DJT-014.
- **Decisiones técnicas:**
  - **Rango DERIVADO, no cacheado** (coherente con DJT-034): `ProgressionState.rank()` = `NinjaRank.fromXp`. No
    hay campo que actualizar; `RankService` solo **detecta el cambio** para el efecto observable. Satisface
    "cacheado, no fuente de verdad" sin riesgo de desincronización.
  - **Reactivo por evento:** suscrito a `NinjaXpChangedEvent` en el bus compartido `DomainEvents` (server-side).
    Actúa solo si `NinjaRank.fromXp(old) != fromXp(new)` (cruce de umbral). **Sin polling por tick** (`[S20-R3]`).
  - **Efecto = notificación** (`sendSystemMessage`): resuelve `UUID→ServerPlayer` vía `GameInstance.getServer()`
    (Architectury), con guards de servidor/jugador nulos. Cosmético (`[ADD/00 §3]`: el rango no gatea nada).
    La sincronización del rango al HUD llega con el cliente (DJT-041).
  - **Lógica pura testeable:** `rankChangeFrom(oldXp, newXp) -> Optional<NinjaRank>`.
- **Validación:** `./gradlew build` multiloader **verde**; **231 tests** verdes (226 + 5: cruce de umbral, umbral
  exacto, sin cambio, salto de varios rangos, rango máximo). **Validación runtime CONFIRMADA por el usuario en
  NeoForge y Fabric** (2026-07-15).
- **Resultado:** ganar ninja_xp que cruza un umbral sube el rango (mensaje al jugador), una vez por cambio. El
  rango de `/dojutsuprogression get` ya era correcto (derivado); ahora el cruce es observable.

## F2 · DJT-038 — `UnlockService` + `UnlockRegistry` (desbloqueos por hito, reactivo, cierra EP-PROGRESSION)

- **Qué:** al subir una habilidad, se otorgan desbloqueos data-driven cuyo nivel-hito se cruza. Reactivo
  (`SkillLevelChangedEvent`), **idempotente** (`[S20-R4]`), O(hitos) por cambio (sin polling por tick).
- **Archivos (nuevos):** `common/.../progression/UnlockDefinition.java` (record + Codec),
  `UnlockRegistry.java` (holder + consulta), `UnlockService.java` (reactivo), `UnlockReloadListener.java`
  (carga JSON); `common/src/main/resources/data/dojutsu/unlocks/progression.json`; test
  `progression/UnlockServiceTest.java`.
- **Archivos (editados):** `core/DojutsuLifecycle.java` (registra el reload listener + suscribe `UnlockService`);
  `debug/ProgressionDebugCommand.java` (`get` muestra `unlocked`).
- **Motivo:** `[S20]`, `[ADD/05 §Desbloqueos]`, `[ADD/03 §2.7]`. Depende de DJT-036, DJT-016.
- **Decisiones técnicas:**
  - **Data-driven:** `UnlockDefinition(unlockId, skillId, requiredLevel)` cargado de `data/dojutsu/unlocks/*.json`
    (cada archivo un array) por `UnlockReloadListener` (`SimpleJsonResourceReloadListener`, corre en carga de
    mundo y `/reload`, ambos loaders). Establece el **patrón de carga data-driven** que reutilizarán F4/F5.
  - **Reactivo, no por tick:** suscrito a `SkillLevelChangedEvent` en el bus compartido. `unlocksCrossing`
    (`oldLevel < requiredLevel <= newLevel`) maneja el **evento agregado multi-nivel** de DJT-036 (un salto
    otorga todos los hitos del rango) y **no revoca al bajar** de nivel.
  - **Idempotente:** `applyUnlocks` (puro, testeable) solo otorga ids no presentes; `ProgressionState.withUnlock`
    es idempotente por diseño. Acoplado a **nivel de habilidad**, no al rango (`[ADD/00 §3]`).
  - **Efecto F2 = registrar el id** en `ProgressionState.unlocked` + notificar; la entrega del contenido real
    (item de jutsu) es F4 (`// TODO F4`).
  - **JSON provisional:** hitos de kenjutsu (5/10/20/30/40) y fuinjutsu (5/15/30) con niveles **placeholder**;
    los umbrales reales se extraen del datapack al portar los jutsus (F4), como marca `xp_sources.json`.
- **Validación:** `./gradlew build` multiloader **verde**; **237 tests** verdes (231 + 6: cruce de hito, varios
  a la vez, idempotencia, sin hito, otra habilidad, bajar de nivel no revoca). **Validación runtime CONFIRMADA
  por el usuario en NeoForge y Fabric** (2026-07-15).
- **Resultado:** subir una habilidad al hito desbloquea (una sola vez). **Cierra EP-PROGRESSION** (progresión:
  puntos, nivelación, rango, desbloqueos). Falta EP-CLIENT-BASE (keybind/menú/HUD, DJT-039…042).

## F2 · DJT-039 — Keybind "Open Menu" + `MenuActionPayload` (C2S) — abre EP-CLIENT-BASE

- **Qué:** tecla remapeable que abre el menú ninja (Screen real), sin secuestrar el hotbar; y el contrato de
  acciones del menú (`MenuActionPayload` C2S) validado en servidor (el cliente nunca decide gameplay).
- **Archivos (nuevos):** `common/.../network/MenuActionPayload.java`;
  `common/.../client/keybind/KeyBindings.java`; `common/.../client/screen/NinjaMenuScreen.java` (mínima);
  `common/src/main/resources/assets/dojutsu/lang/en_us.json`.
- **Archivos (editados):** `DojutsuMod.initClient()` (registra los keybinds).
- **Motivo:** `[S13]`, `[ADD/05 §Input]`, `[ADD/10 client]`. Depende de DJT-005, DJT-028.
- **Decisiones técnicas:**
  - **Input real por keybind** (`KeyMapping` vía Architectury `KeyMappingRegistry`; sondeo con
    `consumeClick()` en `ClientTickEvent.CLIENT_POST` — NO polling de estado/slot, RM-1). Default `M`,
    remapeable en Controles. Abre la Screen solo con jugador presente y `screen == null` (no colisiona con
    inventario/chat). Reemplaza el "menu item + hotbar secuestrado" del datapack.
  - **Aislamiento cliente:** `KeyBindings`/`NinjaMenuScreen` viven en `client.*` y se invocan **solo** desde
    `initClient()` (no se cargan en servidor dedicado). Lang para el nombre/categoría del keybind y el título.
  - **`MenuActionPayload` (C2S)** en `network` (sin deps de cliente): `Action` (F2: solo `SPEND_SKILL`) +
    `skillId` + `amount`. Contrato de acción extensible (RM-1). **Se define aquí; se registra con handler en
    DJT-042** (no hay stub de handler ni doble registro).
  - **`NinjaMenuScreen` mínima:** read-only, muestra el chakra (`ClientNinjaData`). La lista de habilidades,
    rango, puntos y el gasto llegan en DJT-040 (requieren sincronizar la progresión al cliente).
- **Validación:** `./gradlew build` multiloader **verde**; **237 tests** (sin tests nuevos: keybind/Screen/red se
  validan en runtime). **Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric** (2026-07-15).
- **Resultado:** pulsar la tecla abre el menú ninja (GUI real). Base de input contextual para F5/F6. Falta
  poblar el menú (040), el handler de gasto (042) y el HUD (041).

## F2 · DJT-042 — Handler servidor de `MenuActionPayload` (gasto validado) + sync de progresión

- **Qué:** registrar el payload C2S y aplicar el gasto **solo si es válido** (nunca confiar en el cliente),
  sincronizando el resultado. Incluye **extender el sync con la progresión observable** (necesario para
  "sincroniza el resultado" y para el menú de DJT-040).
- **Archivos (nuevos):** `common/.../network/handler/MenuActionHandler.java`;
  `common/.../network/ProgressionSnapshot.java`; test `network/handler/MenuActionHandlerTest.java`.
- **Archivos (editados):** `network/SyncNinjaDataPayload.java` (+`progression`), `network/NinjaSync.java`,
  `client/ClientNinjaData.java` (cachea progresión), `data/ObservableField.java` (+`PROGRESSION`),
  `data/PlayerNinjaData.java` (`setProgression` marca observable), `core/DojutsuLifecycle.java` (registra el
  handler C2S; `forget` al desconectar), `progression/SkillPointService.java` (sync tras kill),
  `debug/ProgressionDebugCommand.java` (sync tras mutar); test `client/ClientNinjaDataTest.java` (firma).
- **Motivo:** `[ADD/07 "validar todo C2S"]`, `[ADD/10 network]`, `[S13]`. Depende de DJT-035, DJT-039, DJT-027.
- **Decisiones técnicas:**
  - **Validación completa server-side:** emisor real (`ServerPlayer` del `Context`), **anti-spam básico**
    (mín. 50 ms entre acciones por jugador; `forget` en quit → sin fuga de memoria), acción soportada,
    habilidad resuelta **por nombre** (no por índice del cliente), cantidad acotada (`>0` y `<=` cap 500) y
    legalidad del gasto (puntos/cap) delegada en `SkillPointService.spend`. Rechazo **sin efecto** + log.
  - **Sync de progresión:** `ProgressionSnapshot` (skillPoints, ninjaXp, niveles por `Skill.ordinal()`) como 5º
    componente del payload (record anidado: evita el límite de 6 de `StreamCodec.composite`). El **rango no se
    transmite**: se deriva en cliente (`NinjaRank` es dominio común). Desbloqueos y XP por habilidad **no** cruzan
    la red (no son observables del menú).
  - **`setProgression` marca observable siempre** (a diferencia del chakra, la progresión solo cambia en eventos
    discretos: gasto/XP/hito → no genera deltas por tick).
  - **Sync donde cambia lo observable:** el handler tras aplicar, `onKill` tras otorgar puntos, y los comandos de
    debug tras mutar (antes la progresión tardaba hasta un pulso de regen en propagarse).
- **Validación:** `./gradlew build` multiloader **verde**; **244 tests** verdes (237 + 7: parseo por nombre,
  rechazo de índice/inválidos, rate-limit por jugador/intervalo/`forget`). **Sync de progresión CONFIRMADO en
  runtime por el usuario en NeoForge y Fabric** (2026-07-15); el **emisor** del payload (botón "+") llega en
  DJT-040 → el flujo end-to-end se valida con 040.
- **Resultado:** el canal de acciones del menú está cerrado y seguro; la progresión ya viaja al cliente. Listo
  para poblar el menú (DJT-040) y el HUD (DJT-041).

## F2 · DJT-040 — `NinjaMenuScreen` (GUI real con gasto de puntos)

- **Qué:** poblar el menú ninja: chakra, rango/`ninjaXp`, skill points y las 7 habilidades con su nivel y un
  botón "+" que **solicita** gastar 1 punto. Cierra el vertical slice C↔S junto con DJT-042.
- **Archivos (editados):** `common/.../client/screen/NinjaMenuScreen.java` (de mínima a completa);
  `common/src/main/resources/assets/dojutsu/lang/en_us.json` (nombres de habilidades + tooltip).
- **Motivo:** `[S13]`, `[ADD/05 §GUI]`, `[ADD/10 client]`. Depende de DJT-039, DJT-042, DJT-028.
- **Decisiones técnicas:**
  - **El cliente nunca aplica gameplay** (`[ADD/07]`): "+" solo envía `MenuActionPayload(SPEND_SKILL, skill, 1)`
    por `PlatformServices.NETWORK.sendToServer`. El servidor valida (DJT-042), aplica y sincroniza; **la UI se
    refresca cuando llega el sync**, no antes (el `render` lee `ClientNinjaData` en vivo).
  - **Solo lectura de `ClientNinjaData`**; si aún no hay sync (`hasData()==false`) muestra `--`. El **rango** se
    deriva en cliente desde `ninjaXp` (`ProgressionSnapshot.rank()`), no se transmite.
  - **UX:** los "+" se deshabilitan (`tick()`) si no hay puntos observados — es solo UX; la autoridad sigue en el
    servidor (que rechaza igualmente). Tooltip por habilidad; nombres localizables (`skill.dojutsu.*`).
  - **Layout tolerante a valores grandes** (columnas fijas: "Nv 500", chakra de 4+ dígitos) `[ADD/08 §4]`.
  - Reemplaza el "fake-GUI" del datapack (title/actionbar + hotbar secuestrado + sneak) por una `Screen` real.
- **Autorrevisión:** se eliminó un componente sin usar (`SkillRow.skill` → lista de botones) y se importó
  `Tooltip` en vez de cualificarlo inline; tooltip pasado a lang.
- **Validación:** `./gradlew build` multiloader **verde**; **244 tests** (sin tests nuevos: GUI se valida en
  runtime). **Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric** (2026-07-15): con ella queda
  validado también **end-to-end** el handler de DJT-042 (clic "+" → validado → aplicado → sincronizado).
- **Resultado:** el jugador abre el menú, ve su estado real y gasta puntos con feedback tras la confirmación del
  servidor. Falta el HUD (DJT-041) para cerrar la Fase 2.

## F2 · DJT-041 — HUD de chakra y rango (overlays) — cierra EP-CLIENT-BASE y la Fase 2

- **Qué:** overlays permanentes: barra de chakra en tiempo real y rango ninja, leyendo la cache read-only.
- **Archivos (nuevos):** `common/.../client/hud/HudFormat.java` (formato compacto, puro),
  `ChakraHudOverlay.java`, `RankHudOverlay.java`, `HudOverlays.java` (registro + guards);
  test `client/hud/HudFormatTest.java`.
- **Archivos (editados):** `DojutsuMod.initClient()` (registra los overlays).
- **Motivo:** `[S13]`/`[S02]`/`[S20]` (render), `[ADD/10 client]`, `[ADD/08 §4 "valores grandes"]`. Depende de
  DJT-028, DJT-030, DJT-037.
- **Decisiones técnicas:**
  - **Una sola suscripción** a `ClientGuiEvent.RENDER_HUD` (cross-loader, `GuiGraphics`+`DeltaTracker`) en
    `HudOverlays`, con los **guards centralizados**: F1 (`options.hideGui`), espectador, y **sin sync** (no se
    dibujan valores falsos antes del primer full). Los overlays solo dibujan.
  - **Solo lectura de `ClientNinjaData`** (nunca consulta al servidor); el `render` lee la cache en vivo, así la
    barra sigue los deltas (regen/consumo) automáticamente. El **rango se deriva** de la ninja_xp observada.
  - **Formato compacto** (`HudFormat`, clase **pura** → testeable): `8000 -> "8.0k"` (chakra de Jinchuriki
    futuro), `1.5M`. Evita romper el layout con valores grandes.
  - **Sin texturas:** se dibuja con primitivas (`fill`); los assets reales llegan con `EP-ASSETS`. Posicionado
    arriba-izquierda para no solaparse con hotbar/vida/efectos.
- **Validación:** `./gradlew build` multiloader **verde**; **247 tests** verdes (244 + 3 de formato compacto).
  **Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric** (2026-07-15).
- **Resultado:** chakra y rango visibles en todo momento. **Cierra EP-CLIENT-BASE y el código de la Fase 2**
  (vertical slice completo). Tras la validación se genera el cierre documental (`handoff_phase2.md`).

---

# CIERRE DE FASE 2 — 2026-07-15

**Fase 2 (Recursos y progresión — VERTICAL SLICE) COMPLETADA y validada en runtime en NeoForge y Fabric.**

- **Épicas:** EP-CHAKRA (DJT-030…033), EP-PROGRESSION (DJT-034…038), EP-CLIENT-BASE (DJT-039…042).
  **13 tickets, todos ✅** (DJT-032 se dividió en 032a/032b por los eventos loader-nativos).
- **Cobertura:** **247 tests** unitarios verdes; `./gradlew build` multiloader verde. 145 clases Java
  (97 common + 30 tests + 10 fabric + 8 neoforge).
- **DoD de fase alcanzada (demo end-to-end, ambos loaders):** el jugador ve su **chakra regenerar** (barra HUD)
  → **mata mobs** y gana skill points → pulsa **M** y **abre el menú (GUI real)** → **gasta puntos** (payload
  validado en servidor) y **sube de nivel** → gana `ninjaXp` y **sube de rango** (HUD + aviso) → **come/duerme**
  y repone chakra → **muere** y respawnea con **½ chakra** → alcanza hitos y **desbloquea**. Todo persiste al
  reloguear.
- **HITO DE VALIDACIÓN ARQUITECTÓNICA SUPERADO** (`[ADD/08 §6.2]`): red + input + GUI + persistencia + economía
  funcionan juntos. **El resto del proyecto es contenido incremental sobre patrones probados.**

**Decisiones arquitectónicas de F2 (detalle en `handoff_phase2.md`):**
1. `AttributeService` **diferido** (maxChakra es campo de `ChakraState`; F2 no lo exige).
2. **Rango derivado**, no cacheado (no puede desincronizarse).
3. **Auto-nivelación reactiva**, no polling por tick (ningún `PlayerTickSystem` de progresión).
4. **`XpApi` = única puerta de XP** (auto-nivela y emite eventos en un solo sitio).
5. **Eventos loader-nativos** (comer/dormir) suscritos en los **adaptadores**; **primer mixin de Fabric**
   (infraestructura ya montada y reutilizable).
6. `setChakra` marca observable **solo si cambia** lo observable (el timer por tick no genera deltas);
   `setProgression` marca siempre (cambios discretos).
7. `ProgressionSnapshot` **anidado** en el payload (límite de 6 de `StreamCodec.composite`); el rango **no se
   transmite** (se deriva en cliente).
8. **El cliente nunca decide gameplay**: intención por payload, validación server-side (skill **por nombre**,
   rate-limit), UI refrescada tras el sync.
9. **Carga data-driven por reload listener** (`UnlockReloadListener`) = patrón para F4/F5.
10. **Bus de dominio compartido** (`DomainEvents`) para desacoplar emisores de reactivos.

**Bugs encontrados y corregidos durante F2:**
- `SleepChakraHandler` usaba `Level.isDay()`, pero `skyDarken` se calcula al inicio del tick y aún refleja la
  noche cuando el salto de sueño despierta al jugador en ese mismo tick → falso negativo (no reponía). Fix:
  decidir por la **hora del mundo** (`getDayTime() % 24000 < 12000`), ya avanzada al despertar.

**Deuda/hooks abiertos para F3+ (detalle en `handoff_phase2.md`):** `addAffinityXp` (F3, `NatureProfile`);
factores de regen (clan/ADN/sabio) y Jugo inactivos (F3/F6); reset de strain (F5/F6); entrega real de los
desbloqueos y umbrales reales (F4); `TBD_datapack` de `xp_sources.json`; ramen +100 (F8); `AttributeService`;
deltas por-campo; retirar el andamiaje de debug; assets/texturas; `LICENSE`.

---

# FASE 3 — Definición del ninja (natures, clans, onboarding)

**Decisiones acordadas al abrir la fase (antes de escribir código):**
1. **Se mantienen los nombres de fase actuales** de `OnboardingState.Phase` (`NOT_STARTED`/`SELECTING_CLAN`/
   `SELECTING_AFFINITY`/`COMPLETED`). La ficha de diseño habla de `SELECT_CLAN → SELECT_AFFINITY → FINISH →
   DONE`: es nomenclatura, no diseño. "FINISH" es el **paso de transición** a `COMPLETED` (otorgar KG + menu
   item + defaults), no una fase persistida. Se decide en DJT-059.
2. **El módulo `items` nace parcialmente en F3** (DJT-055, solo el learner), aunque `docs/architecture.md §7`
   lo situaba en F5–F9. Manda la ficha de fase. Corregir esa línea al llegar a DJT-055.
3. **Orden de la fase:** 050 → 051 → 052 → 053 → 054 → 055 → 056 → 057 → 058 → **061 → 062** → 059 → 060.
   Desviación consciente respecto a `00_INDICE §6`: 061/062 se adelantan (solo dependen de 056/057) para cerrar
   `ClanService` antes de que el onboarding lo consuma.

## F3 · DJT-050 — `NatureType` + `KekkeiGenkai` + `NatureProfile` — abre EP-NATURES

- **Qué:** el registro del perfil elemental (naturalezas y Kekkei Genkai) y el sub-estado que lo aloja, con las
  afinidades como `LeveledStat`. **Solo estado**: ningún servicio lo escribe todavía (DJT-051).
- **Archivos (nuevos):** `common/.../domain/nature/NatureType.java`, `domain/nature/KekkeiGenkai.java`,
  `common/.../data/state/NatureProfile.java`, `common/.../data/state/LeveledStats.java`; tests
  `domain/nature/NatureTypeTest.java`, `domain/nature/KekkeiGenkaiTest.java`, `data/state/NatureProfileTest.java`.
- **Archivos (editados):** `data/PlayerNinjaData.java` (campo + getter + puerta `setNatures` + 1 línea de codec
  + `toString`); `data/state/ProgressionState.java` (usa el codec compartido); `data/PlayerNinjaDataTest.java`
  (+2 tests).
- **Motivo:** `[S03]`, `[ADD/03 §2.2, §5]`, `[ADD/10 natures]`. Depende de DJT-017 y DJT-014.

**Hallazgos de ingeniería inversa (evidencia directa del datapack, no del resumen de `[S03]`):**
- **`[S03]` dice "18 KG" pero hay 19 ficheros `natures/give/kg/*`** (sin `all`/`random`). Resuelto:
  **`hashirama_cells` NO es un KG** — no escribe ningún `d.kg_*`, escribe **`d.has_hsdna`** (y da medical +10,
  medical_xp +30, ninja_xp +30). Por eso la ficha ya lo modelaba como `boolean hashiramaDna`. Con esa
  corrección, 18 KG + 1 flag de ADN = los 19 ficheros. **El enum tiene 18 constantes.**
- **Hay DOS ejes de afinidad, no uno** (aclara `[S03-R5]`):
  - `d.aff_<nat>` (nivel) + `d.<nat>_xp` (XP) = **la afinidad**. Los predicates `lvl_req/<nat>_0_10`…`_500` leen
    **`d.aff_<nat>`** y las bandas de `menu/leveling/main` son **exactamente la `XpCurve`** ya implementada
    (10/15/20/30/50/60/80/100/120, cap 500). Confirma `[S13-R1]`: **mismo eje que las habilidades**.
  - `d.<nat>_afflvl` + `d.<nat>_aff_xp` = sistema **distinto** (entrenamiento, `jutsu/training/*`, cap **30**)
    cuyo premio al completarse es **otorgar la naturaleza** (`natures/give/<nat>`). **No se modela aquí**: es del
    entrenamiento de jutsus (F4). No confundirlos.
- **Yin-Yang es derivada:** `menu/leveling/affinity/update_yinyang` calcula `d.aff_yinyang = (aff_yin + aff_yang)
  / 2` (división entera) y **no existe `yinyang_xp`**. Además `predicates/has_all_natures` exige solo **7**
  naturalezas (las 5 básicas + yin + yang): **Yin-Yang no cuenta** para el boost. Todo consistente: no almacena
  afinidad propia.
- **Nombres de flag ≠ nombres de fichero:** `shikotsumyaku` → `d.kg_shiko`; `jugo_clan` → `d.kg_jugo`. El mod usa
  el **nombre canónico** del fichero/JSON (no persiste nombres de scoreboard).
- **`TBD_datapack` que quedan cuantificados** (para DJT-051, **no** aplicados aún): ninja_xp por naturaleza =
  **básicas 25, Yin 30, Yang 30, Yin-Yang 100**; por KG **varía** (wood 10, **ice 8**, jugo_clan 20,
  shikotsumyaku 10) → **`[S03]` se equivoca al decir "KG = 10" uniforme**: hay que leer cada fichero. Además
  `give/kg/ice` da **`aff_water +10`** (un KG puede regalar afinidad de un componente) — relevante para DJT-052.
- **Dato para auditar en DJT-051 (fuera de este ticket):** `menu/leveling/inc/fire` sube **`aff_fire +2`** por
  auto-nivel y **resetea** la XP (sin arrastre), y da `ninja_xp +3`. Nuestro `LeveledStat` sube **+1 con
  arrastre** (decisión de F1/DJT-014, `[S13-R3]`). Es una divergencia **consciente y ya cerrada**; se anota aquí
  porque cuantifica el `ninja_xp_per_autolevel` de `xp_sources.json` (= 3 en afinidades).

**Decisiones técnicas:**
- **La afinidad es `LeveledStat`, no un tipo gemelo.** La ficha pedía `Affinity{level,xp}`: es exactamente
  `LeveledStat` (DJT-014), así que se reutiliza. Crear `Affinity` habría duplicado el eje que `[S13-R1]` prohíbe
  duplicar. `NatureProfile` usa `Map<NatureType, LeveledStat>`, igual que `ProgressionState` con `Skill`.
- **Yin-Yang derivada, nunca almacenada** (`affinity(YIN_YANG)` la calcula). Misma postura que el **rango**
  derivado de F2: lo que se puede derivar no se persiste, así no se desincroniza. `withAffinity(YIN_YANG, …)`
  **lanza**: escribirla sería crear una segunda fuente de verdad.
- **`NatureType.withAffinity()` (las 7) coincide exactamente con `predicates/has_all_natures`**, y no por
  casualidad: Yin-Yang queda fuera de ambos por ser derivada. Documentado en el enum y cubierto por test.
- **Codec de `LeveledStat` extraído a `data/state/LeveledStats`** (DRY): lo necesitaban `ProgressionState` y
  `NatureProfile`; era el mismo codec con el mismo saneo. `ProgressionState` pasa a usarlo (mismo NBT, sin
  cambio de formato ni de `dataVersion`).
- **Sets serializados como listas de nombres ordenadas** (salida determinista) y **tolerantes**: un nombre
  desconocido (NBT corrupto o de una versión futura) se **descarta** en vez de romper la carga — misma política
  que `OnboardingState.Phase::byName`. Niveles/XP corruptos se clampan (`LeveledStats.safe`).
- **`setNatures` NO marca observable** (no se añade `ObservableField.NATURES`): hoy ningún consumidor de cliente
  lee el perfil y "solo lo observable cruza la red" (`[ADD/07]`). Se añadirá en DJT-060 (pantalla de creación):
  una línea, igual que con la progresión. **Hook anotado en el Javadoc de la puerta.**
- **`TemporaryGrants` NO entra aquí** aunque la ficha de DJT-050 lo mencione: su clase es de **DJT-053**. Entrará
  por el mismo patrón enchufable sin tocar lo demás (un ticket a la vez).
- **`withoutNature` no borra la afinidad**: el `take/*` del datapack tampoco resetea `d.aff_<nat>`. Fidelidad +
  no perder progreso al revocar. (La política de revocar el **learner**, `[S03-R2]`, es de DJT-051.)
- Sin bumpear `dataVersion`: `optionalFieldOf` cubre los saves de F1/F2 (test explícito).

**Autorrevisión:** (1) un test propio falló al principio por un cálculo mío erróneo (nivel 49 está en la banda
41-80 = 30 XP/nivel, no 10) — el código de producción era correcto; se reescribió el test para que además
demuestre lo que pretendía: la misma XP sobre el mismo nivel da **idéntico resultado** en una afinidad y en una
habilidad. (2) Se eliminó el import `XpCurve` que quedó sin usar en `ProgressionState` tras el refactor. (3) Se
inlineó un alias privado redundante (`LEVELED_STAT_CODEC` → `LeveledStats.CODEC` directo). (4) Se sustituyeron
clases cualificadas inline por imports en los tests.

**Deuda técnica identificada (NO corregida en este ticket → RESUELTA después en DJT-063):** `NatureProfile.DEFAULT` y
`ProgressionState.DEFAULT` son estáticos que contienen `LeveledStat` **mutables**; `DEFAULT.affinity(FIRE)
.addXp(10)` corrompería el default global del proceso. **Es un riesgo latente preexistente de F2**, no
introducido aquí (`ProgressionState` ya lo tenía). No se dispara hoy porque el patrón establecido es
**reemplazar** el stat, nunca mutarlo en sitio. El arreglo limpio es hacer `LeveledStat` inmutable (`addXp`
devolviendo instancia nueva), lo que toca el dominio de F1 y `ProgressionState`/`LevelingService` → merece su
propio ticket. **DJT-051 será el primer escritor de afinidades: decidirlo antes de escribir.**

- **Validación:** `./gradlew build` multiloader **verde**; **273 tests** verdes (247 + 26 nuevos: 7 de
  `NatureType`, 3 de `KekkeiGenkai`, 14 de `NatureProfile`, 2 del agregado). **Sin validación en runtime**: el
  ticket no añade comportamiento observable (es estado puro); la persistencia queda cubierta por los round-trip
  con `NbtOps`. La primera validación en runtime de F3 llegará con DJT-051.
- **Resultado:** el perfil elemental persiste en el agregado con afinidades nivelables en la escala compartida.
  DJT-051 (`NatureService`) ya tiene dónde escribir.

## F3 · DJT-063 — `LeveledStat` inmutable (deuda técnica de F1) — ticket de refactor

- **Qué:** convertir `LeveledStat` (dominio, F1/DJT-014) en un **value object inmutable**: `addXp(int)` (que
  mutaba en sitio y devolvía `void`) pasa a ser **`withXpAdded(int)`**, que devuelve una instancia nueva.
  **Cero cambio de comportamiento de gameplay ni de formato NBT.**
- **Por qué (conflicto técnico real, no estética):** `ProgressionState.DEFAULT` y `NatureProfile.DEFAULT` son
  **estáticos** y contenían `LeveledStat` **mutables**; `DEFAULT.skill(X).addXp(n)` habría envenenado el default
  de **todo el proceso** (todos los jugadores nuevos a partir de ese momento, y el fallo sobreviviría al
  reinicio del mundo sin reiniciar el juego). El estado de `data.state` es inmutable **salvo** en esa hoja, así
  que la garantía se rompía justo en el tipo más manipulado. Detectado en la autorrevisión de DJT-050 y
  **aprobado por el usuario como ticket aparte antes de DJT-051**, que es el primer escritor de afinidades.
- **Numeración:** DJT-063 es el siguiente id libre del rango de F3; **se ejecuta antes que DJT-051**. La
  numeración es orden de asignación, no de ejecución (igual que 061/062, ya reordenados).
- **Archivos (editados):** `common/.../domain/progression/LeveledStat.java` (clase mutable → **record**);
  `common/.../progression/LevelingService.java` (único llamador de producción);
  `data/state/ProgressionState.java` y `data/state/NatureProfile.java` (javadoc: ya no hay advertencia de
  mutabilidad); tests `LeveledStatTest`, `NatureProfileTest`, `ProgressionStateTest`.
- **Motivo:** deuda registrada en la entrada de DJT-050. `[S13]`, `[ADD/00 §3]`. Bloquea a DJT-051.

**Decisiones técnicas:**
- **`record LeveledStat(int level, int xp)`**: el `equals`/`hashCode` por valor que ya se escribía a mano ahora
  lo genera el compilador (menos código, misma semántica). Se conservan la validación (en el constructor
  compacto), el constructor sin argumentos (`new LeveledStat()` = nivel 0) e `isMaxLevel()`.
- **Se renombra a `withXpAdded`, no se mantiene `addXp` devolviendo copia.** Con el nombre viejo,
  `stat.addXp(5);` seguiría **compilando** y sería un no-op silencioso: el peor fallo posible (silencioso y
  plausible). Con `with*` —prefijo que en este proyecto ya significa "copia con"— ignorar el retorno se lee como
  el error que es. **El compilador localizó los 3 usos** (1 de producción, 2 de test): la migración fue completa
  y verificada, no "a ojo".
- **Algoritmo idéntico** (bandas, multi-nivel de una, arrastre del sobrante, descarte en el cap): se trasladó
  tal cual a variables locales. Los 9 tests de comportamiento de DJT-014 pasan **sin cambiar una sola
  aserción** (solo la sintaxis de llamada) — esa es la prueba de que el refactor no toca el gameplay.
- **En el cap `withXpAdded` devuelve `this`** (no una copia): al ser inmutable, compartir la instancia es
  seguro y ahorra basura en el caso más frecuente de un jugador maxeado. Cubierto con `assertSame`.
- **`LevelingService` se simplifica**: su copia defensiva manual (`new LeveledStat(current.level(),
  current.xp())` + `addXp`) desaparece — era un parche para el problema que este ticket elimina de raíz.
  Ahora es `current.withXpAdded(xp)`.
- **No se toca `SkillPointService`**: ya construía instancias nuevas (`new LeveledStat(level + points, xp)`),
  que sigue siendo válido con el record.

**Autorrevisión:** sin hallazgos nuevos. Se revisó que no quedaran referencias al contrato viejo: en código solo
sobreviven **dos menciones deliberadas a `addXp` en el Javadoc** de `LeveledStat` (explican qué se corrigió y por
qué el nombre cambió); en `docs/development_log.md` las menciones son **historial append-only** (no se
reescriben) y la entrada de DJT-050 se anota con un puntero a este ticket; en `docs/handoff_phase2.md` se
corrigió una referencia en prosa que nombraba el método ya inexistente.

- **Validación:** `./gradlew build` multiloader **verde**; **277 tests** verdes (273 + 4 nuevos: no-mutación del
  original, igualdad por valor, y **un test por cada `DEFAULT`** que prueba que operar sobre él ya no lo
  corrompe — el fallo concreto que motivó el ticket). **Sin validación en runtime**: refactor interno sin
  comportamiento nuevo; el gameplay ya cubierto por F2 (nivelación multi-nivel) queda protegido por los tests de
  `LeveledStatTest`/`LevelingServiceTest`, que pasan sin cambios de aserción.
- **Resultado:** el estado del ninja es inmutable **hasta el fondo**. La deuda de F1 queda saldada antes de que
  DJT-051 empiece a escribir afinidades. **Regla para F3+:** un `LeveledStat` nunca se muta; se reemplaza.

## F3 · DJT-051 — `NatureService` (grant/revoke/has) + corrección del bug Yang `[S03-R1]`

- **Qué:** el servicio que otorga, revoca y consulta naturalezas: marca la naturaleza, mueve la ninja_xp
  (simétrica) y emite `NatureGrantedEvent`. Colapsa las 8 funciones `natures/give/<nat>` + 8 `natures/take/<nat>`
  (copy-paste) en una tabla + un servicio. **Primer comportamiento de runtime de la Fase 3.**
- **Archivos (nuevos):** `common/.../natures/NatureService.java`; `common/.../debug/NatureDebugCommand.java`
  (temporal); test `natures/NatureServiceTest.java`.
- **Archivos (editados):** `domain/nature/NatureType.java` (+`ninjaXp()`); `progression/LevelingService.java`
  (+`removeNinjaXp`); `progression/XpApi.java` (+`removeNinjaXp`, javadoc de afinidades); `DojutsuMod.java`
  (registro del comando); `resources/data/dojutsu/balance/xp_sources.json` (RA-4: `gain_nature` cuantificado);
  test `progression/LevelingServiceTest.java` (+3).
- **Motivo:** `[S03]`, `[ADD/00 §2.5]`, `[ADD/05 §2 NatureGrantedEvent]`, `[ADD/03 §2.2]`. Depende de DJT-050,
  DJT-016.

### CONFLICTO DE DISEÑO RESUELTO — la afinidad inicial de 50 **no** es del `grant`

La ficha de DJT-051 pedía, y repetía en su checklist: *"grant(nature) (añade naturaleza, **afinidad inicial =50**
según `[S03]`)"*. **Es una mala lectura de `[S03]`.** Se detuvo el ticket, se expuso la evidencia y **el usuario
aprobó la opción fiel al datapack** antes de escribir código. Evidencia:

- `natures/give/fire` **no fija** `d.aff_fire`: solo lo sanea si fuese negativo (`unless matches 0.. -> set 0`),
  marca `d.has_fire` y suma `ninja_xp 25`.
- El **50 lo pone el onboarding**, justo antes de llamar al give, y solo ahí:
  `main/internal/nature_select_main` (`set @s d.aff_fire 50` → `function natures/give/fire`) y
  `main/internal/random_aff` (idéntico patrón).
- **Prueba definitiva:** `clans/join_uchiha` hace `give/fire` y **luego** `aff_fire += 10` (add, no set). Si el
  grant fijase 50, un Uchiha acabaría con **60 en vez de 10**, y `give/kg/wood` pondría earth/water a 50 en vez
  de 0.

**Decisión:** `grant` **no toca la afinidad**. El 50 es responsabilidad del onboarding (**DJT-059**). Los bonus
de clan (**DJT-057**) suman sobre la afinidad existente, como en el datapack. Registrado también en el Javadoc
de `NatureService` para que no se "recorrija" por la ficha en el futuro.

**Corolario:** el saneo `unless aff_<nat> matches 0.. -> set 0` **no se porta**: la afinidad es un `LeveledStat`,
que no admite negativos por construcción. Era un parche contra scoreboards corruptos.

### Bug Yang `[S03-R1]` — corregido por construcción

En el datapack, `get_random_kg` hace:
`execute ... if score @s d.kg_rng matches 1..2 unless predicate dojutsu:natures/kekkei_genkai/has_yang run function dojutsu:natures/give/kg/yang`
y **ni la función `natures/give/kg/yang` ni el predicate `natures/kekkei_genkai/has_yang` existen** (verificado:
el bug es **doble**, no solo la función como decía `[S03-R1]`). La rama entera está muerta → la tirada 1..2 (2 de
N) **no hacía nada**.

En el mod, Yang **no es un KG**: es un `NatureType`, y `grant(YANG)` es una llamada **tipada** → la referencia
rota es *imposible de escribir*. Cubierto con test explícito. **Mapear la tirada 1..2 → Yang es de DJT-054** (la
tabla de RNG). **Nota para DJT-054:** arreglar esto **cambia las probabilidades reales** respecto al datapack tal
como se ejecuta hoy (donde 1..2 es un no-op); es una corrección intencionada (`[ADD/00 §2.5]`), no un accidente.

**Hallazgo RA-4 adicional:** `[S03]` dice "XP por naturaleza (observado): básicas elementales = 25". **Falso.**
Auditado uno a uno: fire 25, lightning 25, **wind 20, earth 20, water 20**, yin 30, yang 30, yin_yang 100. Los
`take/<nat>` restan **exactamente lo mismo** (simetría verificada en los 8). Cuantificado en
`xp_sources.json` (`gain_nature`) y en `NatureType.ninjaXp()`. De paso queda cuantificado
`ninja_xp_per_autolevel` = **3** (`menu/leveling/inc/<aff>`: `aff +2`, `ninja_xp +3`).

**Decisiones técnicas:**
- **Servicio puro + glue** (patrón de `SkillPointService`): `grant/revoke(data, uuid, nature, bus)` son puros y
  testeables sin MC; las sobrecargas con `ServerPlayer` **solo delegan** y añaden sync + log. La regla de negocio
  vive en **un** sitio (ver Autorrevisión: la primera versión duplicaba la lógica).
- **`ninjaXp()` vive en `NatureType`** (dominio), no en el servicio: es una propiedad intrínseca de la
  naturaleza, y el dominio ya aloja números auditados (`XpCurve`, `NinjaRank`). La XP **de los KG** sí será
  data-driven (JSON) porque varía por KG y la ficha de DJT-052 lo pide.
- **Idempotencia** (`unless has_<nat>` del datapack): re-otorgar no repite XP ni evento **ni resetea la
  afinidad**. Revocar lo que no se tiene es un no-op.
- **`LevelingService.removeNinjaXp` nuevo** (+ `XpApi.removeNinjaXp`): `revoke` debe restar, y `addNinjaXp`
  **ignora por contrato** lo no positivo (hay test de F2 que lo fija). Se añadió un método explícito en vez de
  admitir negativos en `addNinjaXp`, porque relajar aquel contrato convertiría un `addNinjaXp(-5)` accidental en
  una resta silenciosa. La XP sigue pasando por **una sola puerta**.
- **Suelo en 0 para la ninja_xp** (el datapack restaría a negativo): alimenta el rango, y `ProgressionState` ya
  la clampa. Sin cambio ⇒ sin evento.
- **`revoke` no borra la afinidad** (el `take/*` tampoco): no se pierde progreso al revocar y re-otorgar.
- **`addAffinityXp` NO se añade** (la deuda de F2 lo situaba en F3): en el datapack la XP de afinidad se gana
  **usando jutsus** (`jutsu/training/*`), así que su emisor es **F4/DJT-078**. Añadirla hoy sería una API sin
  llamador (YAGNI). Anotado en el Javadoc de `XpApi`.
- **El evento se emite, pero la XP no va por un suscriptor.** La ficha dice que `progression` "consume" el
  evento; se aplica la XP **directamente** (como `SkillPointService.spend`) porque el importe es una propiedad de
  la naturaleza que el emisor ya conoce, y porque el bus **aísla los fallos de los suscriptores** → un error en
  un handler dejaría la economía a medias sin avisar. `NatureGrantedEvent` se emite igual: lo consumirá el
  learner (DJT-055).
- **`TODO DJT-055` (`[S03-R2]`)**: el datapack no revoca el "Skill Learner" al hacer take; la postura del mod es
  revocarlo. Hook anotado en `revoke`.

**Autorrevisión:** (1) **DRY roto**: la sobrecarga de runtime `grant(ServerPlayer)` **duplicaba** la lógica del
servicio puro (marcar + XP + evento) en vez de delegar — dos copias de la misma regla que podían divergir. Se
reescribió para delegar (`XpApi` hace por dentro exactamente lo mismo que el puro con el bus compartido). (2) Se
inventó una clase inexistente (`NinjaSyncSafe`) en el primer borrador → corregido a `NinjaSync`. (3) Import
`NatureProfile` sin usar, eliminado. (4) `CommandSyntaxException` cualificado inline → import; doble
`NinjaData.get` en el comando → una sola resolución.

- **Validación:** `./gradlew build` multiloader **verde**; **293 tests** verdes (277 + 16: 13 de `NatureService`,
  3 de `removeNinjaXp`). **Pendiente de validación en runtime en ambos loaders** (primer ticket de F3 con
  comportamiento observable): ver `/dojutsunatures`.
- **Resultado:** el ninja ya puede ganar y perder naturalezas con su XP exacta, de forma idempotente y emitiendo
  el evento del que colgarán el learner (DJT-055) y los KG (DJT-052). Yang funciona.

## F3 · DJT-052 — Kekkei Genkai data-driven (naturalezas-componente)

- **Qué:** los 18 KG como **datos** (`data/dojutsu/kekkei_genkai/*.json`) + el servicio que los otorga
  **implicando sus naturalezas-componente**. Colapsa las 18 funciones `natures/give/kg/<kg>` (copy-paste) en una
  tabla + un servicio. Recarga con `/reload`.
- **Archivos (nuevos):** `common/.../natures/KekkeiGenkaiDefinition.java`, `KekkeiGenkaiRegistry.java`,
  `KekkeiGenkaiReloadListener.java`, `KekkeiGenkaiService.java`; **18 JSON** en
  `resources/data/dojutsu/kekkei_genkai/`; tests `natures/KekkeiGenkaiServiceTest.java`,
  `natures/KekkeiGenkaiDefinitionTest.java`.
- **Archivos (editados):** `natures/NatureService.java` (+`addAffinityLevels`); `core/DojutsuLifecycle.java`
  (registro del reload listener); `debug/NatureDebugCommand.java` (subcomando `kg`).
- **Motivo:** `[S03]`, `[ADD/03 §5]`, `[ADD/10 natures "Wood=Earth+Water"]`. Depende de DJT-051, DJT-007.

**Datos extraídos del datapack (RA-4, los 18 uno a uno):**

| KG | componentes | ninja_xp | bonus afinidad |
|----|-------------|----------|----------------|
| wood | earth, water | 10 | — |
| ice | wind, water | **8** | **water +10** |
| lava | fire, earth | **12** | — |
| storm | lightning, water | 8 | — |
| boil | fire, water | 8 | — |
| dust | fire, wind, earth | **12** | — |
| magnet | wind, earth | 9 | — |
| explosion | lightning, earth | 10 | — |
| scorch | fire, wind | 8 | — |
| steel | fire, earth, water | 8 | — |
| dark | wind, **yin** | 9 | — |
| swift | wind, lightning | 9 | — |
| crystal | earth, water, **yang** | 9 | — |
| typhoon | wind, water | 9 | — |
| mud | earth, water | 8 | — |
| blaze | **fire** (uno solo) | 10 | **fire +20** |
| shikotsumyaku | **ninguno** | 10 | — |
| jugo_clan | **ninguno** | **20** | — |

**Tercer error de `[S03]` confirmado:** dice "KG = 10" uniforme. **Falso**: va de **8 a 20**. Además el número de
componentes no es siempre 2 (blaze tiene 1; dust/steel/crystal tienen 3; shikotsumyaku y jugo_clan **ninguno**),
dos KG **regalan afinidad** (algo que `[S03]` no menciona en absoluto) y dos usan naturalezas **avanzadas** como
componente (dark→yin, crystal→yang). Ya van **tres** afirmaciones falsas de `[S03]` en tres tickets: por eso se
añadió la **regla 16** a `CLAUDE.md` (el datapack manda sobre los resúmenes de `DOCS/sistemas`).

**Decisiones técnicas:**
- **Los componentes viven en JSON, no en el enum** (`KekkeiGenkai` sigue siendo solo identidad, DJT-050):
  hardcodearlos era el error que la ficha pedía evitar, y así un pack puede redefinir la composición.
- **La implicación reutiliza `NatureService.grant`**, que ya es idempotente → cada componente aporta **su
  propia** ninja_xp y emite **su** `NatureGrantedEvent`, exactamente como el datapack (`give/kg/wood` llama a
  `give/earth` + `give/water`). Wood desde cero = 10 + 20 + 20 = **50** ninja_xp.
- **Refs validadas con codec estricto:** un nombre desconocido (`components: ["plasma"]`, o un `id` que no es
  KG) **falla el parseo** y el archivo se descarta con error en el log. Es lo contrario de los codecs de
  `data.state`, que son **tolerantes** a propósito: allí un dato corrupto no debe impedir cargar una partida;
  aquí una referencia rota en contenido debe **verse**, no colarse como un KG sin componentes. Además el
  listener avisa de cada KG del enum que se quede sin definición ("no se podrá otorgar").
- **Sin definición cargada ⇒ no se otorga** (devuelve `false` y loguea error): mejor nada que un KG a medias.
- **`NatureService.addAffinityLevels`** nuevo (la escritura del perfil sigue pasando por su única puerta):
  `scoreboard players add @s d.aff_<nat> N` del datapack. **Clampa al cap** (500) en vez de rechazar, a
  diferencia de `SkillPointService.spend` — allí el jugador **paga** puntos y perderlos sería injusto; aquí el
  bonus es un regalo. Lo reutilizará DJT-057 (Uchiha: `aff_fire += 10`).
- **`revoke` fiel a `take/kg/<kg>`** (verificado): quita el flag y **solo** la ninja_xp del KG; **no** revoca los
  componentes (quien obtuvo Wood conserva Earth y Water) **ni** retira el bonus de afinidad.
- **Sin evento propio de KG.** No se añade un noveno evento de dominio: hoy no hay consumidor. DJT-055 (learner)
  decidirá si necesita `KekkeiGenkaiGrantedEvent` o le basta con el `NatureGrantedEvent` de los componentes.
  Añadirlo ahora sería especular sobre el contrato del dominio.
- **Los JSON reales están bajo test** (`KekkeiGenkaiDefinitionTest` los lee del classpath): si alguien edita un
  valor o rompe una referencia, falla el build. El contenido enviado se valida, no una copia en el test.

**Hooks anotados (partes de `give/kg/*` que no son de este ticket):** el **learner** por KG (DJT-055; salvo
shikotsumyaku y jugo_clan, que no tienen); los **3 jutsus del clan Kaguya** que `give/kg/shikotsumyaku` entrega
si tienes clan (DJT-061/F4); y `hashirama_cells`, que **no es un KG** (escribe `d.has_hsdna`, +10 medical, +30
medical_xp, +30 ninja_xp) → el flag `NatureProfile.hashiramaDna` existe pero **nadie lo escribe aún**: lo otorgan
ítems/ADN (S14, F8).

**Autorrevisión:** (1) se verificó contra el datapack la afirmación que hice en el Javadoc y en un test sobre
`take/kg/*` (no revoca componentes) — **confirmada**, no asumida. (2) Orden de imports corregido en
`KekkeiGenkaiRegistry`. (3) Los tests resetean el `KekkeiGenkaiRegistry` (estado estático) en `@AfterEach` para
no contaminar a otros. (4) Falsa alarma investigada: un `grep` mío daba 0 JSON en el jar; era el glob de varios
jars — los 18 **sí** se empaquetan (verificado en los tres jars de `common`).

- **Validación:** `./gradlew clean build` multiloader **verde**; **309 tests** verdes (293 + 16: 11 del servicio,
  5 de las definiciones reales). **Pendiente de validación en runtime en ambos loaders.**
- **Resultado:** los 18 KG son datos recargables con `/reload`; otorgar Wood da Wood + Earth + Water con su XP
  correcta. Queda listo el terreno para DJT-054 (el RNG que los reparte).

## F3 · DJT-053 — Naturalezas/KG prestados (`TemporaryGrants`) — corrige `[S03-R3]`

- **Qué:** el modelo de naturalezas y KG **prestados por una fuente** y su retirada. Corrige `[S03-R3]`
  (duplicación permanente/temporal) con **un único** conjunto de naturalezas/KG poseídos + una marca de
  **procedencia** aparte.
- **Archivos (nuevos):** `common/.../data/state/TemporaryGrants.java`,
  `common/.../natures/TemporaryGrantService.java`; test `natures/TemporaryGrantServiceTest.java`.
- **Archivos (editados):** `data/state/NatureProfile.java` (campo `temporary` + wither + codec);
  `debug/NatureDebugCommand.java` (subcomando `tmp` + los préstamos en el `get`).
- **Motivo:** `[S03]`, `[ADD/10 natures S03-R3]`, `[ADD/03 §2.2]`. Depende de DJT-051.

### CONFLICTO DE DISEÑO RESUELTO — "temporal" es PROCEDENCIA, no caducidad

La ficha pedía *"`TemporaryGrants` con **expiración por tick/timestamp**; al vencer, se retiran"* y un *"**tick de
expiración** ligero"*. **En el datapack no existe ninguna expiración por tiempo.** Se detuvo el ticket, se
expuso la evidencia y **el usuario aprobó la opción fiel al datapack** antes de escribir código. Evidencia:

- **`natures/remove_tmp` solo lo llaman los 10 `jinchuriki/removal/*`.** Nadie más. No hay temporizador,
  timestamp, ni tick que sondee.
- **Los únicos que marcan `d.tmp_*`/`d.tkg_*` son los `jinchuriki/sealing/*`**, con este patrón:
  ```
  execute unless predicate dojutsu:natures/has_wind run scoreboard players set @s d.tmp_wind 1
  execute unless predicate dojutsu:natures/has_wind run function dojutsu:natures/give/wind
  ```
  La bestia con cola te **presta** sus naturalezas y marca `tmp_` **solo si no la tenías ya**; al extraerla,
  `remove_tmp` retira **únicamente las prestadas**.

**El flag no es tiempo, es procedencia.** Y ese `unless has_<nat>` es precisamente el mecanismo que garantiza que
retirar un préstamo **nunca** revoque un permanente — el riesgo principal que señalaba la ficha.

**Decisión:** `TemporaryGrants` guarda `naturaleza -> fuente` (p. ej. `"one_tail"`), **sin timestamps y sin
ningún `PlayerTickSystem`** (habría sido polling, prohibido por la regla 11, y además **sin un solo llamador**:
quien presta es el sellado de bijuu, que es **F7**).

**Mejora consciente sobre el datapack:** el datapack **no recuerda la fuente**, así que `remove_tmp` retira
**todos** los préstamos a la vez; con `AllowMultJinchuriki` activo, extraer una bestia te quitaría también lo que
te prestó otra (bug latente). Guardar la fuente lo hace preciso. Con una sola bestia (el caso por defecto) el
comportamiento es **idéntico**. Cubierto con test.

**Decisiones técnicas:**
- **`TemporaryGrants` vive en `data.state`, no en `natures/`** como decía la ficha: es **estado persistido**
  dentro de `NatureProfile` (capa `data`). Ponerlo en `natures/` haría que `data.state` dependiera del módulo de
  servicios, **invirtiendo las capas**. La ruta de la ficha era incompatible con la arquitectura.
- **`TemporaryGrantService` es una clase aparte** y no un método de `NatureService`/`KekkeiGenkaiService`: la
  semántica de préstamo abarca **ambos**, y meterla en cualquiera de los dos crearía un **ciclo** entre ellos.
- **Un solo conjunto de poseídos** (`NatureProfile.natures()`/`kekkeiGenkai()` = todo lo que el ninja tiene, sea
  propio o prestado) + la marca de procedencia. Eso es la corrección de `[S03-R3]`.
- **Prestar un KG NO presta sus componentes implícitamente**: `give/kg/<kg>` los otorga como permanentes, y es el
  **sellado** quien los presta uno a uno **antes** del KG (ver `sealing/ten_tails`, que marca `tmp_earth`/
  `tmp_water` *antes* de `give/kg/wood`). **Contrato anotado para F7** y fijado con un test propio.
- **Sin evento nuevo ni sync nuevo:** los préstamos no son observables (el cliente no los lee); el `sendDelta` va
  por el cambio de ninja_xp, igual que en DJT-051.

**Hooks pendientes:** `d.tmp_sp_chakra` (chakra de seis caminos temporal → `sage/six_paths/take_sp_chakra`) es
del módulo **sage (F6)**: mismo patrón de préstamo, pero su estado no existe aún. El **consumidor real** de todo
este ticket es **F7** (`jinchuriki/sealing|removal`); hoy solo lo ejercita `/dojutsunatures tmp`.

**Autorrevisión — un bug real encontrado por los tests:** `new EnumMap<>(otroMapa)` **lanza
`IllegalArgumentException: Specified map is empty`** si el mapa está vacío y no es ya un `EnumMap` (no puede
inferir la clase de la clave). Es justo el caso de `TemporaryGrants.DEFAULT`, cuyos mapas van envueltos en
`unmodifiableMap` → **los 4 withers petaban en el primer préstamo**. Corregido con un helper que pasa el tipo
explícito (`new EnumMap<>(Type.class)` + `putAll`), documentado para que no se repita. **Verificado que no está
en otro sitio:** `NatureProfile.withAffinity` y `ProgressionState.withSkill` usan el mismo constructor, pero sus
mapas los normaliza el constructor compacto a las **7 entradas siempre**, así que nunca están vacíos y no pueden
lanzar; se dejan como están.

**Otra corrección de autorrevisión:** un test mío esperaba que prestar el KG `magnet` marcase también sus
componentes como prestados. **El código era correcto** (y coincidía con el datapack y con mi propio Javadoc): se
reescribió como `unComponenteNoPrestadoAntesQuedaPermanente`, que ahora **fija ese contrato** para F7 en vez de
contradecirlo.

- **Validación:** `./gradlew build` multiloader **verde**; **319 tests** verdes (309 + 10). **Pendiente de
  validación en runtime en ambos loaders** (`/dojutsunatures tmp`).
- **Resultado:** el ninja puede recibir naturalezas/KG prestados con su procedencia, y al retirar la fuente
  recupera exactamente el estado previo, sin tocar lo propio ni lo prestado por otras fuentes. Sin polling.

## F3 · DJT-054 — `NatureRoll` (asignación aleatoria con los pesos del datapack)

- **Qué:** las tiradas de `main/internal/get_random_kg` + `random_aff` con la **distribución exacta** del
  datapack, data-driven y testeada con semilla. **Solo tira: no aplica nada** (eso es DJT-059).
- **Archivos (nuevos):** `common/.../natures/NatureRollTable.java` (+ `Entry`/`Outcome` anidados),
  `NatureRollRegistry.java`, `NatureRollReloadListener.java`, `NatureRoll.java`, `EnumCodecs.java`;
  `resources/data/dojutsu/rng/nature_roll.json`; test `natures/NatureRollTest.java`.
- **Archivos (editados):** `core/DojutsuLifecycle.java` (reload listener); `debug/NatureDebugCommand.java`
  (subcomando `roll`); `natures/KekkeiGenkaiDefinition.java` (usa `EnumCodecs`).
- **Motivo:** `[S03]`, `[S03-R4]`, `[ADD/10 natures "pesos de RNG"]`. Depende de DJT-015 y DJT-052.

**Pesos extraídos de las loot tables (RA-4):** el truco del datapack (`rolls:{min,max}` + `store result run loot
spawn`) produce un **entero uniforme** en `[1, range]`; el reparto real está en los rangos que compara
`get_random_kg`. Ranges: `random_kg_rng` = **1..50**, `random_aff_rng_2` = 1..10, `gen_ulk_rng` = 1..7,
`random_aff_rng` = 1..5.

| Tirada (1..50) | Resultado | Prob. |
|---|---|---|
| 1..2 | **Yang** (rama rota en el datapack) | 4% |
| 3..17 | un KG concreto (wood, ice, lava, storm, boil, dust, magnet, explosion, scorch, steel, dark, swift, crystal, typhoon, mud) | 2% c/u |
| 30..40 | **Wood, solo Senju** | 22% (Senju) |
| resto | sin premio → tirada de 2ª afinidad (1/10) | 66% / 44% (Senju) |

Siempre, aparte: **genjutsu/Yin 1 de 7**. Con premio: **+20 ninja_xp**.

**Hallazgos:**
- **`blaze`, `shikotsumyaku` y `jugo_clan` NO están en la tirada** (son de clan/evento): la tabla reparte 15 de
  los 18 KG. Cubierto con test.
- **El flag `d.rkg_gkg` se marca por caer en el tramo 1..17 aunque no se otorgue nada** (p. ej. si ya tenías ese
  KG, o por la rama rota de Yang) → **+20 ninja_xp igual** y sin 2ª afinidad. Modelado como `Outcome.claimed`,
  separado de "qué te tocó".
- **Evidencia definitiva del arreglo de Yang** (`[S03-R1]`): la tabla hermana `natures/give/kg/random` tira 1 →
  **`natures/give/yang`**, la referencia **correcta**, mientras que `get_random_kg` llama a la inexistente
  `give/kg/yang`. El arreglo de DJT-051 era exactamente lo que el autor pretendía. **Ojo:** arreglarlo hace que
  ese 4% pase a otorgar Yang de verdad (en el datapack no hacía nada) — corrección intencionada `[ADD/00 §2.5]`.
- **Tabla muerta no portada:** `natures/give/kg/random` (loot `random_kg_rng_alt`, 1..18, con blaze e yin) **no
  la llama nadie**; el propio autor lo admite en un comentario del archivo (*"I legit forgot"*). Portarla sería
  código muerto. Anotado por si un ítem de F8 la necesita.
- `join_finish` salta `get_random_kg` **entero** para el clan Lee (`unless predicate clan/is_lee`) → contrato
  para DJT-059.

**Decisiones técnicas:**
- **El JSON declara `[min, max]` por tramo**, no pesos: así se audita **línea a línea** contra `get_random_kg`.
  `rollTable(senju)` lo convierte al **`RollTable` del dominio** (DJT-015, ya testeado) con peso = tamaño del
  tramo + una entrada "sin premio" con los enteros sobrantes → **distribución idéntica** al entero uniforme.
- **`validate()` al cargar** (`[S03-R4]`): tramos dentro de rango, **sin solaparse** y con un único premio por
  entrada. Una tabla incoherente se **rechaza entera** (log de error + tabla vacía) en vez de repartir premios
  con probabilidades equivocadas **en silencio**, que es el riesgo que señala la ficha.
- **Tira, no aplica.** Devuelve `Outcome` y es DJT-059 quien lo ejecuta por las puertas de siempre
  (`NatureService`/`XpApi`). Mantiene el servicio **puro y determinista con semilla** — que es el DoD del ticket.
- **El clan Senju entra como `boolean`, no como dependencia:** los clanes son DJT-056; `NatureRoll` no debe
  depender de ellos. El onboarding pasará el flag.
- **`EnumCodecs` extraído** (DRY): el codec estricto por nombre estaba **duplicado** entre
  `KekkeiGenkaiDefinition` (DJT-052) y `NatureRollTable`. Además, tenerlo en una clase aparte evita un **ciclo de
  inicialización estática** entre un record y su record anidado (el primero en inicializarse vería `null`).

**Autorrevisión:** (1) el JSON inicial era **anidado** y el codec lo esperaba plano → se rehízo plano (los
codecs ignoran las claves `_comment`, así que la auditoría se conserva). (2) DRY: `EnumCodecs` (arriba). (3) El
reload listener llamaba a `validate()` **dos veces**; ahora una sola, con salida temprana. (4) Imports huérfanos
tras los refactors, eliminados.

- **Validación:** `./gradlew build` multiloader **verde**; **332 tests** verdes (319 + 13), incluidas las de
  **distribución con semilla** (200k tiradas: 4% Yang, 2% por KG, 66% sin premio; Senju 24% Wood) y las que leen
  el **JSON real** del classpath. **Pendiente de validación en runtime en ambos loaders** (`/dojutsunatures roll`).
- **Resultado:** la asignación aleatoria reproduce la distribución canónica y es retunable por datapack. DJT-059
  ya tiene las 4 tiradas que necesita para el FINISH del onboarding.

### F3 · DJT-054 — corrección tras la validación en runtime

**Mis instrucciones de prueba estaban mal, no el código.** Se pidió editar
`common/src/main/resources/data/dojutsu/rng/nature_roll.json` y hacer `/reload` para ver el rechazo de una tabla
incoherente. **`/reload` no lee `src/`**: en dev, el runtime sirve el datapack del mod desde los recursos
**compilados** (`common/build/resources/main/data/dojutsu/...`), que solo se actualizan al ejecutar
`processResources`/`build`. El log lo delató: `Tabla de asignacion aleatoria cargada: rango 1..50, 17 tramo(s)`
= el JSON original. La edición nunca llegó al juego, así que la validación no se ejercitó.

**Cómo probar cambios del datapack del mod en dev** (para futuros tickets data-driven):
- editar `common/build/resources/main/data/dojutsu/**` y `/reload` (rápido, se pierde al recompilar), **o**
- editar `common/src/main/resources/**` + `./gradlew :common:processResources` y luego `/reload`, **o**
- poner un datapack en `<run>/saves/<mundo>/datapacks/` que sobrescriba el id (la vía "de producción").

**Hueco de test cerrado:** el rechazo estaba cubierto solo a nivel de `validate()`; el camino real del
`/reload` (parseo → validate → registro) no. Se añaden **3 tests** que invocan el propio
`NatureRollReloadListener.apply(...)`: tabla con tramos solapados → **registro vacío**; tabla real → cargada
(rango 50, 17 tramos); sin archivo → registro vacío. **335 tests** verdes.

**Lo que sí validó la prueba en runtime:** la distribución. Con 100 tiradas se observó 61% sin premio (esperado
66%), yang 5% (4%), genjutsu 16% (14.3%), cada KG 1-4% (2%) — todo dentro del ruido de n=100.

## F3 · DJT-055 — `LearnerService` + `LearnerItem`/`LearnerComponent` — cierra EP-NATURES

- **Qué:** el "Skill Learner" como **ítem real con data component tipado** (primer uso de data components del
  proyecto, RM-6), entregado reactivamente al obtener una naturaleza o un KG, con validación de posesión al
  usarlo y retirada al perder el elemento. Reemplaza el `carrot_on_a_stick{CustomModelData:1000, LearnId:1b,
  LearnerItem:1b}` multiplexado por NBT, las 24 funciones `give/learner/<elem>` y el `jutsu/learner/check`.
- **Archivos (nuevos):** `common/.../items/LearnerComponent.java`, `items/LearnerItem.java`,
  `registry/ModDataComponents.java`, `natures/LearnerService.java`,
  `domain/event/KekkeiGenkaiGrantedEvent.java`; `assets/dojutsu/models/item/learner.json`;
  test `items/LearnerComponentTest.java`.
- **Archivos (editados):** `registry/ModItems.java` (+`LEARNER`), `natures/KekkeiGenkaiService.java` (emite el
  evento; sweep en revoke), `natures/NatureService.java` (sweep en revoke),
  `natures/TemporaryGrantService.java` (sweep en revoke), `DojutsuMod.java` (+`ModDataComponents.register()`),
  `core/DojutsuLifecycle.java` (+`LearnerService.register()`), `assets/dojutsu/lang/en_us.json` (+33 claves),
  test `KekkeiGenkaiServiceTest` (+1).
- **Motivo:** `[ADD/03 §4 LearnerComponent]`, `[ADD/05 §2]`, `[S03]`, `[S06]`. Depende de DJT-051, DJT-006.

**Cómo funciona el learner en el datapack (evidencia, para F4):** el learner **no se consume al usarlo**. Es un
ítem **reutilizable**: cada click derecho enseña el **siguiente** jutsu de la secuencia fija del elemento
(`d.lrn_<elem>` = índice de progreso; fuego tiene 8), entrega el ítem del jutsu, **reescribe el lore** con el
siguiente y pone cooldown `d.lrn_cd = 14`; solo se consume (`item replace ... with air`) con el **último** jutsu.
`jutsu/learner/check` valida que aún posees el elemento ("Lack required Nature Release." / "Lack required Kekkei
Genkai."). Además `give/learner/<elem>` **resetea `d.lrn_<elem>` a 0**: recibir un learner nuevo reinicia el
progreso del elemento. El "posible error: no consumir el learner" de la ficha partía de un modelo equivocado.
**Todo esto (secuencia, cooldown, entrega, consumo final) es del módulo de jutsus → TODO F4/DJT-075.**

**Alcance F3 del uso:** click derecho → el **servidor** valida la posesión (los dos mensajes exactos del
`check`) y, si posees el elemento, avisa (localizable) de que aún no hay jutsus que aprender. El cliente solo
captura el input.

**Decisiones técnicas:**
- **Componente tipado, no NBT** (`LearnerComponent{element}` con `CODEC` persistente + `STREAM_CODEC` de red):
  el "posible error" que la ficha pedía evitar. `element` se guarda como texto (sobrevive a elementos futuros) y
  se resuelve a `NatureType`/`KekkeiGenkai` al usarse; un elemento desconocido = learner inválido, no crash.
  Los espacios de nombres de naturaleza y KG son disjuntos (verificado).
- **`ModDataComponents`**: primer registro sobre `Registries.DATA_COMPONENT_TYPE` a través del puerto
  `RegistrarService` existente (genérico sobre cualquier registro). **Es el riesgo RM-6 del ticket: validar en
  runtime en ambos loaders.**
- **Entrega reactiva por el bus** (`[ADD/05 §2]`): `LearnerService` se suscribe a `NatureGrantedEvent` (el
  consumidor que el evento esperaba desde F1) y al nuevo `KekkeiGenkaiGrantedEvent`. Así la entrega cubre
  **todos** los caminos de grant (comando, KG que implica componentes, préstamo de bijuu, onboarding y clan
  futuros) sin repetirla en cada llamador — exactamente como cada `give/<elem>` llamaba a `give/learner/<elem>`.
  Con inventario lleno, el ítem se **dropea** (como el `give` vanilla; caso borde de la ficha).
- **`KekkeiGenkaiGrantedEvent` = noveno evento del dominio.** `[ADD/05 §2]` catalogaba 8 y no preveía uno de KG;
  la decisión quedó **explícitamente diferida a este ticket** en la entrada de DJT-052. Se añade porque el KG se
  otorga por varios caminos y sin evento la entrega habría que duplicarla en cada uno (el acoplamiento que el
  bus existe para evitar). Es una **adición** dentro del patrón establecido, no un cambio de arquitectura.
- **Sin learner:** `shikotsumyaku` y `jugo_clan` (verificado: `give/learner/` tiene 24 archivos = 8 naturalezas
  + 16 KG). `LearnerService.hasLearner` lo modela y está bajo test.
- **Política de revoke (`[S03-R2]`, fijada en DJT-051) implementada:** `removeStaleLearners(player)` barre del
  inventario los learners de elementos que ya no se poseen (semántica del `/clear` vanilla). Lo llaman las
  sobrecargas de runtime de los tres revoke (`NatureService`, `KekkeiGenkaiService`, `TemporaryGrantService`).
  El datapack los dejaba como residuo.
- **Modelo del ítem:** reutiliza la **textura vanilla de `carrot_on_a_stick`** (guiño de fidelidad: era el ítem
  base del datapack) — sin assets propios hasta EP-ASSETS. Nombre por elemento vía `ITEM_NAME` +
  `element.dojutsu.<id>` (26 claves de lang con los nombres exactos de los tellraw del datapack, reutilizables
  por la GUI de DJT-060).

**Autorrevisión:** (1) typo de sintaxis (`);` duplicado) en `LearnerItem.use`, corregido antes de compilar.
(2) Orden de imports en `LearnerService` y clase cualificada inline en un test, corregidos. (3) Se verificó que
`hasLearner` no toca registries de MC (testeable sin bootstrap). (4) El javadoc de `KekkeiGenkaiService`
actualizado: el hook de DJT-055 pasó de pendiente a "llega por evento".

- **Validación:** `./gradlew clean build` multiloader **verde**; **341 tests** verdes (335 + 6). **Pendiente de
  validación en runtime en ambos loaders** — imprescindible aquí por RM-6 (primer data component del proyecto).
- **Resultado:** obtener un elemento entrega su Skill Learner con nombre localizado; usarlo valida en servidor;
  perder el elemento lo retira. **Cierra EP-NATURES** (DJT-050…055). Siguen los clanes (DJT-056).

### F3 · DJT-055 — validación en runtime y falsa alarma del barrido

**Validado en runtime en NeoForge y Fabric** (data component persistente y sincronizado: RM-6 desriesgado).
Hubo un reporte de "el learner no se fue" tras `tmp revoke`: los logs demostraron que **toda la cadena
funciona** (entrega → marca → revoke → barrido retirando 1 learner → perfil limpio). La causa del reporte fue
**estado contaminado del mundo de pruebas**: wind ya era propia (quedó de validar DJT-053 en el mismo mundo),
así que `tmp grant wind` fue un no-op (`unless has_wind`) y el learner visible era de la adquisición anterior —
**comportamiento fiel, no bug**. Lección (segunda del mismo tipo tras la de `/reload` en DJT-054): **toda
secuencia de prueba que dependa del estado del ninja debe empezar con `/dojutsu reset_ninja`**, y las
instrucciones de prueba deben incluirlo explícitamente.

## F3 · DJT-056 — `ClanDefinition` (14 clanes en JSON) + `ClanRegistry` + `ClanMembership` — abre EP-CLANS

- **Qué:** los 14 clanes como **datos** (`data/dojutsu/clans/*.json`, recargables con `/reload`) — colapsa las
  14 funciones `clans/join_<clan>` copy-paste — y el sub-estado de pertenencia. **Solo datos + estado**: el
  `join` con bonus es DJT-057.
- **Archivos (nuevos):** `common/.../clans/ClanDefinition.java`, `clans/ClanRegistry.java`,
  `clans/ClanReloadListener.java`, `data/state/ClanMembership.java`, `debug/ClanDebugCommand.java` (temporal);
  **14 JSON** en `resources/data/dojutsu/clans/`; tests `clans/ClanDefinitionTest.java`,
  `data/state/ClanMembershipTest.java`.
- **Archivos (editados):** `data/PlayerNinjaData.java` (sexto sub-estado enchufable: campo + getter + puerta
  `setClan` + 1 línea de codec); `natures/EnumCodecs.java` (+codec de `Skill`); `core/DojutsuLifecycle.java`
  (reload listener); `DojutsuMod.java` (comando); test `PlayerNinjaDataTest` (+2).
- **Motivo:** `[S04]`, `[ADD/03 §2.3, §5]`, `[ADD/10 clans]`. Depende de DJT-007, DJT-050, DJT-017.

**Datos extraídos función a función (RA-4).** La **tabla-resumen de `[S04]` vuelve a tener errores** (regla 16):
omite `kenjutsu +10` de **Hatake** y **Kaguya**, `kenjutsu +5` de **Sarutobi** y `fuinjutsu +10` de
**Namikaze**. Tabla verificada (los 4 omitidos están bajo test):

| clan | naturalezas/KG | aff+ | skill+ | maxChakra | ninjaXp | jutsu/items iniciales | dojutsu potencial |
|---|---|---|---|---|---|---|---|
| hyuga | – | – | taijutsu 10 | 120 | 20 | – | byakugan |
| uchiha | fire | fire 10 | genjutsu 10 | 150 | 30 | – | sharingan |
| otsutsuki | – | – | – | 250 | 0 | – | byakugan, sharingan (50/50) |
| uzumaki | – | – | fuinjutsu 30 | 500 | 15 | – | – |
| chinoike | yin | – | genjutsu 20 | 140 | 60 | – | ketsuryugan |
| nara | yin | yin 10 | – | 100 | 10 | shadow_paralysis | – |
| kaguya | KG shikotsumyaku | – | kenjutsu 10 | 100 | 20 | dance_of_the_camellia | – |
| hatake | lightning | lightning 25 | taijutsu 10, kenjutsu 10, genjutsu 5 | 120 | 85 | white_light_chakra_sabre | – |
| senju | yang | – | medical 20 | 150 | 40 | – | – |
| aburame | – | – | – | 100 | 0 | insect_sphere | – |
| akimichi | yang | – | – | 110 | 0 | three_coloured_pills | – |
| namikaze | KG swift | (aleatorio → 057) | taijutsu 10, fuinjutsu 10 | 140 | 65 | – | – |
| sarutobi | fire (+50% wind → 057) | fire 10 | taijutsu 5, kenjutsu 5 | 180 | 30 | chakra_blade ×2 | – |
| lee | **ninguna** | – | taijutsu 30 | **50** | 90 | – | – |

**Ramas NO estáticas (documentadas, para DJT-057):** Namikaze rollea `random_aff_namikazi` (uniforme 1..2):
1 → wind +25, 2 → lightning +25 (la corrección S04-R3 lo hará **determinista Lightning**); Sarutobi usa la
misma tabla y solo actúa el 1 (**50% de recibir Wind**). La **velocidad 0.15 de Namikaze** (FTG) necesita el
puerto `AttributeService` (diferido). Otsutsuki/Uzumaki activan los `RegenFactor` de regen (hook de F2) — se
enchufan en 057. Nota F4: `join_kaguya` otorga shikotsumyaku **antes** de fijar `d.clan`, así que la rama de
los 3 dances dentro de `give/kg/shikotsumyaku` **no** se dispara en el join (solo da dance_of_the_camellia
explícito).

**Decisiones técnicas:**
- **El clan NO es un enum**: es contenido identificado por id (`"uchiha"`) — un pack puede añadir clanes sin
  tocar código. Por eso `ClanRegistry` es `Map<String, ClanDefinition>` (ordenado por id para listados
  estables) y `ClanMembership` guarda el **id**, nunca el índice numérico `d.clan` del datapack.
- **`ClanDefinition` vive en `clans/`, no en `domain/clan/`** como decía la ficha: el dominio no conoce
  `Codec` (regla dura de EP-DOMAIN). Misma desviación justificada que `TemporaryGrants` (DJT-053) y
  `KekkeiGenkaiDefinition` (DJT-052).
- **`ninjaXp` = solo la explícita del join** (el `add d.ninja_xp N`): las naturalezas/KG otorgados suman la
  suya propia por `NatureService` — igual que en el datapack, donde `join_uchiha` llama a `give/fire` (+25) y
  además añade 30.
- **`potentialDojutsu` como lista de ids** (dato, no predicates `is_*`): Otsutsuki lleva dos (50/50, decide F5).
- **`startingJutsu`/`startingItems` como ids con repetidos permitidos** (Sarutobi lleva 2 chakra_blade): la
  entrega es F4/F8, pero los datos quedan extraídos ya (no habrá que volver al datapack).
- **`ClanMembership.initialized`** = "bonus ya aplicados": la guarda de una-sola-vez que usará el join (057).
  `withClan(id)` marca ambas cosas a la vez.
- **Validación del listener**: codec estricto (`EnumCodecs`, ahora también con `Skill`) + el `id` del JSON debe
  coincidir con el nombre del archivo; archivo inválido se descarta con error en el log sin tumbar el resto.
- **Campos que se añadirán después por diseño** (optionalFieldOf hace las adiciones compatibles): el flag de
  "salta la afinidad" (Lee) lo añadirá DJT-059; el color/sufijo de team, DJT-062; la rama aleatoria de
  Namikaze/Sarutobi la decide DJT-057.

**Autorrevisión:** (1) consistencia del comando de debug: los KG se imprimían en MAYÚSCULAS y las naturalezas
en minúsculas → unificado con `KekkeiGenkaiService::id`. (2) Una clase cualificada inline (`ClanMembership`)
en el comando → import. (3) Los 14 JSON reales están bajo test desde el classpath (mismo patrón que DJT-052):
maxChakra y ninjaXp de los 14, los 4 bonus omitidos por `[S04]`, Lee sin naturalezas, Sarutobi con 2 blades y
las referencias rotas fallando el parseo.

- **Validación:** `./gradlew clean build` multiloader **verde**; **355 tests** verdes (341 + 14: 8 de las
  definiciones reales, 4 del sub-estado, 2 del agregado). **Pendiente de validación en runtime en ambos
  loaders** (`/dojutsuclans`).
- **Resultado:** los 14 clanes son datos recargables y la pertenencia persiste en el agregado. DJT-057
  (`ClanService.join`) ya tiene la tabla y la guarda de idempotencia que necesita.

## F3 · DJT-057 — `ClanService.join` (bonus una vez) + Namikaze determinista + factores de regen enchufados

- **Qué:** unirse a un clan aplica los bonus de su `ClanDefinition` **exactamente una vez** (naturalezas → KG →
  afinidades → habilidades → chakra máximo relleno → ninja_xp → pertenencia), corrige S04-R3 (Namikaze) y
  **salda la deuda de F2**: los factores de regen (Otsutsuki/Uzumaki/Hashirama/Jugo) se derivan del estado real.
- **Archivos (nuevos):** `common/.../clans/ClanService.java`; test `clans/ClanServiceTest.java`.
- **Archivos (editados):** `clans/ClanDefinition.java` (+`randomNature`, +`regenFactor`);
  `data/state/ChakraState.java` (+`withMaxChakra`); `chakra/ChakraService.java` (+`setMax`);
  `chakra/RegenService.java` (**proveedores de factores**; retirado el andamiaje de debug de F2);
  `progression/LevelingService.java` (+`addSkillLevels`); `natures/EnumCodecs.java` (+`REGEN_FACTOR`);
  JSON de namikaze/sarutobi/otsutsuki/uzumaki; `core/DojutsuLifecycle.java`; `debug/ClanDebugCommand.java`
  (+`join`); `debug/ChakraDebugCommand.java` (retirado `regen <factor>`; `get` muestra factores reales);
  tests `ChakraServiceTest` (+2), `LevelingServiceTest` (+2).
- **Motivo:** `[S04]`, `[ADD/00 §2.5]`, `[ADD/03 §2.3]`. Depende de DJT-056, DJT-051, DJT-035.

**Correcciones del datapack aplicadas:**
- **S04-R3 (Namikaze), resuelta EN LOS DATOS:** el datapack rolleaba `random_aff_namikazi` (1..2) sobre el
  temporal global `d.tmp` no garantizado → wind o lightning +25 al azar/frágil. Decisión del mod (ficha):
  `namikaze.json` declara `affinityBonus: lightning 25` **determinista**. Sin código especial: era un dato mal
  modelado. Test con 20 semillas distintas: siempre Lightning 25, nunca Wind.
- **El 50% de Wind de Sarutobi se CONSERVA** (azar intencionado, no bug): campo nuevo
  `randomNature {nature, oneIn}` en `ClanDefinition`, con el azar **inyectado** (`RandomGenerator`) → testeable
  con stubs (siempre-acierta / nunca-acierta).

**Deuda de F2 saldada — factores de regen reales:**
- El clan **declara su factor en datos** (`regenFactor`: `clan_otsutsuki`/`clan_uzumaki` en sus JSON): un pack
  puede dar regen acelerada a un clan propio.
- El **ADN de Hashirama** se deriva de `NatureProfile.hashiramaDna` y el **clan Jugo** (chakra natural) de
  poseer el KG `jugo_clan` — ambos en `RegenService`, puros y bajo test.
- **Retirado el andamiaje de F2**: `RegenService.setDebugForcedFactors`/`debugForcedFactors` y el subcomando
  `/dojutsuchakra regen <factor>` (el handoff lo mandaba al enchufar los factores). `get` ahora muestra los
  factores **derivados del estado real**.

**Autorrevisión — ciclo de módulos detectado y roto:** la primera versión hacía `chakra` → `clans`
(`RegenService` leía `ClanRegistry`) mientras `clans` → `chakra` (`setMax`): **el primer ciclo entre módulos
del proyecto**. Se rompió con **proveedores de factores** (OCP): `RegenService.registerFactorProvider(...)` y
`ClanService.registerRegenFactors()` se registra en el arranque (`DojutsuLifecycle`). Beneficio extra: **F6
(Modo Sabio) registrará su proveedor sin tocar `chakra`** — el `TODO F6: editar factorsFor` desaparece.
También: un sed que rompió el javadoc de `ChakraDebugCommand` (reparado) y tests dedicados para las dos puertas
nuevas (`setMax` con/sin relleno y clamp del caso Lee; `addSkillLevels` con evento, cap y no-positivos).

**Decisiones técnicas:**
- **Puertas nuevas, no escrituras directas:** `ChakraService.setMax(data, max, fill)` (el join rellena; F7
  usará `fill=false` — la extracción del bijuu resta max sin rellenar) y `LevelingService.addSkillLevels`
  (conserva la XP, clampa al cap, **emite `SkillLevelChangedEvent`** → los desbloqueos por hito reaccionan
  también a los bonus de clan; a diferencia de `spend`, clampa en vez de rechazar: el bonus es un regalo, no
  un gasto).
- **Una sola vez:** guard doble (`hasClan() || initialized()`). Re-join del mismo clan, join a otro clan y
  relogin a mitad: **cero re-aplicación** (bajo test).
- **`potentialDojutsu` NO se copia al estado:** el despertar (F5) lo deriva de la pertenencia + registro
  (derivado, nunca cacheado, como el rango).
- **XP del join** = naturalezas/KG (la suya propia, vía `NatureService`) + la explícita del clan. Uchiha desde
  cero: fire 25 + join 30 = **55** (bajo test). Los learners llegan solos por los eventos de DJT-055.
- **Hooks pendientes:** `startingJutsu` (F4) / `startingItems` (F8) se registran en el log al join pero no se
  entregan; team/nametag es DJT-062; la velocidad 0.15 de Namikaze espera al puerto `AttributeService`.
- Los tests del servicio usan las **definiciones reales** de los JSON del classpath (no copias).

- **Validación:** `./gradlew clean build` multiloader **verde**; **369 tests** verdes (355 + 14: 10 del join,
  2 de `setMax`, 2 de `addSkillLevels`). **Pendiente de validación en runtime en ambos loaders**
  (`/dojutsuclans join`).
- **Resultado:** unirse a un clan aplica sus bonus exactos una sola vez, Namikaze es determinista, y
  Otsutsuki/Uzumaki regeneran acelerado de verdad. Falta el reset (DJT-058) para poder cambiar de clan.

## F3 · DJT-058 — `ClanService.reset` (limpia TODO con defaults atómicos) — corrige S04-R2

- **Qué:** el reset de clan reemplaza los **cuatro sub-estados de gameplay** por sus defaults de forma
  **atómica**: pertenencia, perfil elemental (naturalezas, KG, afinidades, ADN, préstamos), progresión
  (habilidades, puntos, ninja_xp, unlocks) y chakra (máximo de vuelta a 100). El **onboarding se conserva**
  (el reset total sigue siendo `reset_ninja`).
- **Archivos (editados):** `clans/ClanService.java` (+`reset` puro y glue); `core/command/AdminCommands.java`
  (`reset_ninja` ahora barre learners residuales); `debug/ClanDebugCommand.java` (+`reset`); test
  `ClanServiceTest` (+3).
- **Motivo:** `[ADD/00 §2.5]`, `[ADD/03 §7 invariantes]`, `[S04]`. Depende de DJT-057.

**Lo que el `reset_clan` original olvidaba** (leído línea a línea): además de lo que documenta S04-R2
(naturalezas `d.has_*`, KG `d.kg_*` y jutsus), **tampoco** limpiaba `d.kenjutsu`, `d.cc`, `d.max_chakra` ni
`d.skill_points` (limpiaba afinidades, ninja_xp y solo 5 de las 7 habilidades). Y un dato más: **nadie llama a
`reset_clan` en el datapack** (solo invocable a mano) — era una utilidad de admin rota. El enfoque atómico de
la ficha ("preferir defaults atómicos" — el error a evitar era exactamente "limpiar campo a campo y olvidar
uno") hace imposible ese tipo de omisión por construcción.

**Decisiones técnicas:**
- **Atómico por las puertas:** el reset escribe `DEFAULT` de cada sub-estado por su puerta (`setClan`,
  `setNatures`, `setProgression`, `setChakra`) — mismo mecanismo que `reset_ninja` (instancia nueva), acotado a
  gameplay. Idempotente y válido **sin clan** (deja el perfil limpio igualmente, como el original).
- **El chakra queda a 0/100** (el `DEFAULT`): la regen lo rellena. El datapack no tocaba el chakra actual, pero
  conservarlo tras volver el máximo a 100 habría requerido lógica parcial — contra el espíritu atómico.
- **Los learners se barren** tras el reset (`removeStaleLearners`, política `[S03-R2]`). **También en
  `reset_ninja`** (ajuste de 1 línea en `AdminCommands`): desde DJT-055 el reset total dejaba learners
  residuales en el inventario — mismo principio "sin residuos", documentado aquí.
- **Préstamos de bijuu (F7):** se borran con el perfil. Cuando exista el sellado, su removal deberá
  reconciliarse con el reset (anotado en el Javadoc).
- **Pregunta abierta para DJT-059:** tras un reset de clan, el jugador queda **sin clan pero con
  `onboarding=COMPLETED`** → el controlador de onboarding debe decidir si un jugador sin clan re-entra en
  `SELECTING_CLAN` (probable) o si el re-join queda solo vía comando/menú. Se decide al diseñar la máquina de
  estados, no aquí.

**Autorrevisión:** sin hallazgos de código; se actualizó el Javadoc del join que aún decía "el reset es
DJT-058". Los 3 tests nuevos cubren el DoD de la ficha: reset tras join + estado poblado → **cero residuos**
(incluidos los campos que el datapack olvidaba: kenjutsu, puntos, max_chakra, unlocks, ADN); reset sin clan y
repetido inofensivos; y **unirse a otro clan tras el reset aplica los bonus correctos sin arrastre** (Uchiha →
reset → Hyuga: sin fire, sin genjutsu, taijutsu 10, maxChakra 120, ninja_xp 20 limpio).

- **Validación:** `./gradlew clean build` multiloader **verde**; **372 tests** verdes (369 + 3). **Pendiente de
  validación en runtime en ambos loaders** (`/dojutsuclans reset`).
- **Resultado:** cambiar de clan es seguro: el reset no deja nada colgando. Quedan 061/062 (stub de jutsu y
  team/nametag) para cerrar EP-CLANS.

## F3 · DJT-061 — Jutsu de clan (stub registrable, una vez por tick) — corrige la doble ejecución

- **Qué:** el **desbloqueo progresivo** de jutsus de clan como `PlayerTickSystem` registrado **una sola vez**
  en el pipeline (`TickPhase.UNLOCKS`), corrigiendo la doble ejecución del datapack. El contador
  (`d.<clan>_time`) avanza y persiste; la **entrega** del jutsu es F4.
- **Archivos (nuevos):** `clans/ClanJutsuUnlockService.java`.
- **Archivos (editados):** `clans/ClanDefinition.java` (+`jutsuUnlockTicks`); `data/state/ClanMembership.java`
  (+`jutsuTime` + wither); JSON de nara/kaguya/akimichi/aburame; `core/DojutsuLifecycle.java` (registro en el
  pipeline); `debug/ClanDebugCommand.java` (`get` muestra el contador); tests `ClanServiceTest` (+3),
  `ClanDefinitionTest` (+1).
- **Motivo:** `[ADD/00 §2.5]`, `[ADD/10 clans "una vez/tick"]`, `[S04]`. Depende de DJT-056, DJT-021.

**La doble ejecución, verificada:** `clans/jutsu/main` estaba registrado en `minecraft/tags/functions/tick.json`
**y** además lo llamaba `main/internal/player_functions` → corría **dos veces por tick** (contadores de
desbloqueo al doble de velocidad, timers de jutsu decrementando 2/tick). En el mod es imposible por
construcción: el sistema se registra en **un único punto** (`DojutsuLifecycle` → pipeline).

**Datos extraídos (RA-4):** los 4 clanes con jutsus ocultos (**Nara, Kaguya, Akimichi, Aburame**; predicates
`new_<clan>_jutsu`) usan el **mismo umbral: 78000 ticks = 65 minutos** de juego por jutsu. Al desbloquear, el
datapack entrega el siguiente de la secuencia y resetea el contador (Nara: shadow_paralysis inicial →
shadow_clutch → shadow_sewing). El umbral vive ahora en `ClanDefinition.jutsuUnlockTicks` (dato, por clan); las
**secuencias** llegan con los jutsus (F4/DJT-075).

**Decisiones técnicas:**
- **El contador se capa en el umbral** (no como el datapack, que seguía sumando hasta que el predicate
  disparaba): llegar al tope no pierde progreso ni puede desbordar; F4 entregará el jutsu al llegar y reseteará
  a 0. `/dojutsuclans get` marca "(LISTO: entrega en F4)".
- **`jutsuTime` vive en `ClanMembership`** (persiste como persistía el scoreboard) y los defaults atómicos del
  reset (DJT-058) lo limpian solos. `withClan` lo arranca en 0.
- **Guards de espectador/muerto**, como el resto de sistemas por tick. Sin clan o clan sin `jutsuUnlockTicks`
  (Uchiha, Lee...): no acumula nada (casos borde de la ficha, bajo test).
- **Escritura por tick sin tráfico de red:** `setClan` no marca observable (mismo patrón que el timer de regen).
- **Nota de rendimiento S04-R6 anotada para F4** (en el Javadoc del servicio): Shadow Clutch recorre y arrastra
  entidades cada tick — diseñar con presupuesto (área acotada, nunca `@e` global).
- La **mecánica** de los jutsus de clan (Shadow Paralysis/Sewing/Clutch, dances, Butterfly Mode, pills, HBT...)
  es F4: este ticket solo porta la pieza por-jugador-por-tick que causaba la doble ejecución.

**Validación del DoD ("contador confirma UNA ejecución por tick"):** el test avanza 100 ticks → contador
exactamente 100 (con doble registro habría sido 200); en runtime, `jutsuTime` debe crecer ≈20/segundo.

- **Validación:** `./gradlew clean build` multiloader **verde**; **376 tests** verdes (372 + 4). **Pendiente de
  validación en runtime en ambos loaders.**
- **Resultado:** el desbloqueo progresivo corre una sola vez por tick con su umbral canónico como dato. Queda
  DJT-062 (team/nametag) para cerrar EP-CLANS.

## F3 · DJT-062 — Team / nametag por clan — cierra EP-CLANS

- **Qué:** el nametag del jugador muestra el color y el sufijo de su clan (`create_teams` de `main/load` +
  `clans/join_team`). Un único punto de entrada (`ClanTeamService.sync`) reconcilia team ↔ clan, llamado desde
  el **join**, el **reset** y el **login** (cubre saves previos al ticket y deriva).
- **Archivos (nuevos):** `clans/ClanTeamService.java`; test `clans/ClanTeamServiceTest.java`.
- **Archivos (editados):** `clans/ClanDefinition.java` (+`teamColor` con codec estricto de `ChatFormatting`);
  los **14 JSON** (+`teamColor`); `clans/ClanService.java` (join/reset llaman a `sync`);
  `core/DojutsuLifecycle.java` (login llama a `sync`).
- **Motivo:** `[ADD/03 §2.3 "render de nametag"]`, `[S00 §3 create_teams]`, `[S04]`. Depende de DJT-057.

**Datos extraídos de `create_teams` (RA-4):** 14 teams con color (Uchiha `dark_red`, Hyuga/Hatake `gray`,
Otsutsuki `white`, Uzumaki/Sarutobi `gold`, Chinoike/Kaguya `red`, Nara `black`, Senju `green`, Aburame
`dark_purple`, Akimichi `dark_red`, Namikaze `yellow`, Lee `dark_green`), sufijo `" <Clan>"` (los 14 coinciden
con el id capitalizado, así que se deriva), `seeFriendlyInvisibles false` y prefix vacío. El team
**`MaskHidden`** (ocultar nametag con máscaras) es de los ítems de **F8** — anotado, no portado.

**Decisiones técnicas:**
- **Teams namespaceados** (`dojutsu_<clan>` en vez del `Uchiha` pelado del datapack): la colisión con teams del
  servidor — el riesgo de la ficha — desaparece por construcción. Creación **perezosa** (no hace falta el
  `create_teams` estático del load).
- **No pisa teams ajenos:** si el jugador está en un team que no es `dojutsu_*`, ni el join ni el reset lo
  tocan (warn en el log **solo** si había un clan que aplicar — corregido en autorrevisión: la primera versión
  habría avisado en cada login de cualquier jugador sin clan metido en un team del servidor). Entre teams
  `dojutsu_*` sí se mueve (cambio de clan tras reset).
- **Color como dato** (`teamColor` en el JSON) con codec estricto: un color inexistente (`fucsia`) o un formato
  que no es color (`bold`) **falla el parseo** del clan.

**Fallo de tests encontrado y resuelto (aprendizaje para F4+):** los 4 tests que **construían `PlayerTeam`**
petaron con `ExceptionInInitializerError`: su constructor arrastra `HoverEvent` → `ItemStack.<clinit>` →
`BuiltInRegistries` → *"Not bootstrapped"*. **`PlayerTeam` no es construible en tests sin bootstrap de MC**, y
la convención del proyecto es testear sin bootstrap. Se reescribió el test dejando lo puro (14 colores, sufijo,
namespacing, codec, y el único camino de `update` que no construye teams); la manipulación de teams (glue fino
sobre la API vanilla) **se valida en runtime**, igual que la GUI/HUD de F2. El build lo verificó el usuario
(incidencia de infraestructura en las herramientas de shell del asistente durante este ticket y el anterior);
el recuento (381, 0 fallos) se verificó leyendo los XML de resultados.

- **Validación:** `./gradlew clean build` multiloader **verde** (ejecutado por el usuario); **381 tests**
  verdes (376 + 5). **Pendiente de validación en runtime en ambos loaders.**
- **Resultado:** el nametag refleja el clan y se limpia al reset, sin tocar teams ajenos. **EP-CLANS completa**
  (DJT-056/057/058/061/062). Quedan solo DJT-059/060 (onboarding) para cerrar la Fase 3.

## F3 · DJT-059 — `OnboardingController` + `OnboardingChoicePayload` (máquina de estados del servidor) — abre EP-ONBOARDING

- **Qué:** la creación del ninja (`main/join` + `join_main` + `join_finish` `[S01]`) como **máquina de estados
  del servidor**: `NOT_STARTED → SELECTING_CLAN → SELECTING_AFFINITY → COMPLETED`, con el paso "finish" (rolls
  de KG/2ª afinidad/genjutsu + cierre) como **transición**, no como fase persistida. El cliente (DJT-060) solo
  enviará **intenciones** (`OnboardingChoicePayload` C2S); el servidor valida fase y elección por nombre.
- **Archivos (nuevos):** `core/onboarding/OnboardingController.java`; `network/OnboardingChoicePayload.java`;
  `network/handler/OnboardingChoiceHandler.java`; `debug/OnboardingDebugCommand.java`
  (`/dojutsuonboarding state|clan <id>|affinity <id>` — simula la Screen hasta DJT-060); test
  `core/onboarding/OnboardingControllerTest.java`.
- **Archivos (editados):** `clans/ClanDefinition.java` (+`skipsAffinity`, default `false`); `clans/lee.json`
  (`"skipsAffinity": true`); `natures/NatureService.java` (+`setAffinityLevel`: SET absoluto preservando XP);
  `core/DojutsuLifecycle.java` (payload registrado; `refresh` en el login **antes** de `sendFull`);
  `debug/ClanDebugCommand.java` (`reset` re-embarca al instante); `DojutsuMod.java` (registro del comando);
  `lang/en_us.json` (+`onboarding.dojutsu.*`, +14 `clan.dojutsu.<id>`).
- **Motivo:** `[ADD/07 flujo onboarding]`, `[S01]`, `[S03 get_random_kg]`. Depende de DJT-054/057; DJT-060
  consume la fase observable.

**Fidelidad al datapack (auditado contra `.mcfunction`, no contra el resumen — regla 16):**
- **La afinidad elegida se FIJA a 50** (`nature_select_main`: `set aff 50` y luego `give`): un Uchiha
  (aff_fire 10 del join) que elige Fuego queda en **50, no 60**. Para eso existe el nuevo gate
  `NatureService.setAffinityLevel` (SET absoluto; `addAffinityLevels` seguía siendo suma).
- **Caso Lee** (`skipsAffinity`): salta la selección de afinidad **y** el roll de KG entero — **ambas** ramas
  del datapack condicionan a `is_lee` (`join_finish: unless is_lee`). Dato en el JSON, no hardcodeado.
- **Finish = `get_random_kg` exacto:** roll principal (Yang en 1–2 `[S03-R1 corregido]`, KG en 3–17, Madera
  30–40 solo Senju); **solo sin premio** se tira la 2ª afinidad (1/10, `set 50 + give`); **siempre** se tira
  genjutsu (1/7: +10 niveles de genjutsu, +10 ninja_xp, naturaleza Yin); el premio da **+20 ninja_xp**.
- **`random` como elección de afinidad** (`random_aff`: uniforme entre las 5 básicas). El clan aleatorio queda
  para DJT-060 (es un botón de la Screen, no una regla del servidor).
- **No portado (obsoleto en el mod):** `assign_plys`/límite de 10 jugadores (UUID desde F1), títulos + hotbar
  secuestrado (serán la Screen de DJT-060) y el "menu item" del finish (el menú es la tecla **M** desde F2).

**Decisiones técnicas:**
- **El avance es SOLO del servidor:** un payload de fase incorrecta o con id inválido se **rechaza sin efecto**
  (y el handler lo loguea). No hace falta rate-limit: el gate de fase convierte los reenvíos en no-ops.
- **Fase observable** (`setOnboarding` marca sync): la Screen de DJT-060 sabrá qué pantalla mostrar sin canal
  nuevo.
- **`refresh` en cada login** reconcilia la fase: nuevo → `SELECTING_CLAN`; **`COMPLETED` sin clan (reset) →
  re-embarque** (la pregunta abierta de DJT-058, decidida aquí); una desconexión a mitad **reanuda** en la fase
  correcta sin repetir bonus (guard `initialized` del join).
- **Puertas únicas respetadas:** el controlador no escribe estado salvo su propia fase — clan vía
  `ClanService.join`, afinidad vía `NatureService`, XP vía `LevelingService`, KG vía `KekkeiGenkaiService`.
- Patrón puro+glue de siempre: métodos puros con `UUID`/`RandomGenerator`/`DomainEventBus` inyectados;
  overloads de `ServerPlayer` delegan y añaden team sync, delta y mensajes traducibles.

**Tests (10):** con los **JSON reales** del classpath (clanes, `wood.json`, `nature_roll.json` — RA-4) y el
azar por **cola de valores**: flujo Uchiha completo (XP exacta 75), SET-50 (no 60), Lee sin ningún roll
(el RNG del test **explota** si se consulta), rechazo por fase/elección inválida, reanudación tras relogin,
re-embarque tras reset, `random`, roll con premio (wood: XP 115 con componentes), Yang + genjutsu + 2ª afinidad.

- **Validación:** `./gradlew clean build` multiloader **verde** (ejecutado por el usuario; incidencia de
  infraestructura del shell del asistente de nuevo); **391 tests** verdes (381 + 10), recuento por los XML.
  **Pendiente de validación en runtime en ambos loaders** (`/dojutsuonboarding`).
- **Resultado:** el ninja se crea entero desde el servidor con la distribución canónica. Queda **DJT-060**
  (la Screen que envía los payloads) para cerrar EP-ONBOARDING y la Fase 3.

## F3 · DJT-060 — `NinjaCreationScreen` + `OnboardingOptionsPayload` + clan aleatorio — cierra EP-ONBOARDING y F3

- **Qué:** la GUI de la creación del ninja que reemplaza el fake-GUI del datapack (`join_main` +
  `join_clan_ab`/`ab2` + `nature_select_main`: títulos + hotbar secuestrado con sneak-para-elegir en páginas
  de 9 slots). Dos páginas decididas por la **fase sincronizada**; cada botón envía la **intención**
  (`OnboardingChoicePayload`) y la pantalla avanza cuando llega el sync del servidor.
- **Archivos (nuevos):** `client/screen/NinjaCreationScreen.java`; `client/screen/NinjaCreationOpener.java`
  (abre/reabre la pantalla por tick de cliente); `network/OnboardingOptionsPayload.java` (S2C: opciones de
  clan `(id, color)`); `network/OnboardingSync.java` (registro + emisor + receptor, patrón `NinjaSync`);
  `client/ClientOnboardingOptions.java` (cache read-only de las opciones).
- **Archivos (editados):** `core/onboarding/OnboardingController.java` (+clan `random`; `refresh` envía las
  opciones cuando queda en `SELECTING_CLAN`; el mensaje de join usa el clan **real** del estado, no el payload);
  `core/DojutsuLifecycle.java` (registro del payload); `DojutsuMod.java` (opener + limpieza de la cache al
  salir); `debug/OnboardingDebugCommand.java` (sugiere `random`); `lang/en_us.json` (+6 claves); tests (+2).
- **Motivo:** `[ADD/05 §GUI]`, `[ADD/10 client]`, `[S01]`, `[S13]`. Depende de DJT-059. **Cierra la Fase 3.**

**Hallazgo de auditoría (RA-4):** el "Random Clan" **existía en el datapack** (`clans/join_random`: loot
`clan_rng` uniforme 1..14 sobre los 14 clanes, **Lee incluido** — puede completar el ninja de una, sin pantalla
de afinidad). Estaba anotado como "diferido a 060" y resultó ser el slot 0 de la primera página del fake-GUI.
En el mod: tirada **del servidor**, uniforme sobre los ids **ordenados** del registro (determinista con semilla
para tests; con los 14 del datapack la distribución es idéntica).

**Decisiones técnicas:**
- **La página la decide la fase sincronizada, nunca el cliente:** `SELECTING_CLAN` → grid Random + clanes;
  `SELECTING_AFFINITY` → Random + 5 básicas; `COMPLETED` → la pantalla se cierra sola. El **caso Lee** sale
  gratis (el servidor salta la fase de afinidad y el delta cierra la pantalla).
- **`OnboardingOptionsPayload` (S2C):** el `ClanRegistry` es data-driven del servidor (en dedicado el cliente
  no lo tiene), así que la lista de clanes viaja por red con el RGB de su `teamColor` (DJT-062). Es **solo
  presentación**: la elección vuelve por nombre y el servidor la re-valida contra el registro real.
- **No se puede saltar, sin brickear el cliente** (riesgo de la ficha): `NinjaCreationOpener` reabre la
  pantalla si se cierra sin elegir, con un **margen de 2 s** que permite llegar al menú de pausa
  (guardar/salir). Con `COMPLETED` deja de actuar.
- **Anti doble-click:** tras enviar una elección los botones se desactivan hasta que el sync cambie la fase
  (con timeout de reactivación por si el servidor rechazara). El `join_delay` de 14 ticks del datapack no se
  porta: era el anti doble-click del truco por slots.
- **Colores fieles:** clanes con su `teamColor`; afinidades con los hex exactos del actionbar de
  `nature_select_main` (fire `red`, wind `#00D789`, lightning `yellow`, earth `#B5741B`, water `#389BFE`).
- **Orden alfabético de clanes** (única desviación cosmética documentada): el orden por páginas del datapack
  era un artefacto de la hotbar de 9 slots, no un ranking de diseño; ordenar hace determinista el índice del
  random y encaja clanes nuevos de packs sin tocar código.
- Fallo de compilación y arreglo: `StreamCodec.map` es invariante en el buffer (`ByteBuf` vs
  `RegistryFriendlyByteBuf`); el codec de la lista se construye con `StreamCodec.composite` (acepta `? super B`).

- **Validación:** `./gradlew clean build` multiloader **verde**; **393 tests** verdes (391 + 2: clan random
  determinista y clan random → Lee salta afinidad). La Screen/opener se validan en runtime (glue fino de
  cliente, como la GUI/HUD de F2). **Validado en runtime en NeoForge y Fabric.**
- **Resultado:** un jugador nuevo crea su ninja entero por GUI (demo de aceptación de la fase).
  **EP-ONBOARDING completa → FASE 3 COMPLETADA** (los 14 tickets validados). Cierre: `docs/handoff_phase3.md`.

---

# Fase 4 — Combate

---

## F4 · DJT-070 — `NinjaProjectile` base (física + colisión por raycast + dueño UUID) · #riesgo-alto RM-4 — abre EP-ENTITY

- **Qué:** la entidad-proyectil reutilizable que reemplaza los armor stands teletransportados del datapack
  (S06-R5/S16-R1): velocidad inicial configurable, gravedad opcional, impacto por **raycast de segmento**
  (bloque/entidad, sin tunneling), dueño por **UUID** (DJT-020), callback de impacto enchufable, vida máxima y
  **no persistente**. Base de 6 sistemas (jutsu/dojutsu/sage/throwing/summon/bijuu).
- **Archivos (nuevos):** `common/.../entity/NinjaProjectile.java`; `common/.../util/ProjectileMath.java`,
  `RaycastHelper.java` (nace el paquete `util`); `debug/ProjectileDebugCommand.java` (temporal); test
  `util/ProjectileMathTest.java`.
- **Archivos (editados):** `registry/ModEntities.java` (+`ninja_projectile`); `DojutsuMod.java` (comando);
  `fabric/DojutsuFabricClient.java` y `neoforge/client/DojutsuNeoForgeClientEvents.java` (+renderer).
- **Motivo:** `[ADD/03 §3]`, `[ADD/08 RM-4]`, `[ADD/10 entity]`, `[S06]`, `[S16]`. Riesgo crítico de F4:
  probar la semántica de colisión ANTES de que las familias de efecto (DJT-076) construyan encima.

**Hallazgo de plataforma (importante para F4+):** el constructor de `Projectile` es **package-private en el
jar vanilla** contra el que compila `common`; NeoForge lo ensancha a `protected` por Access Transformer (por
eso los ejemplos NeoForge-only compilan y `common` no). Verificado con `javap` sobre
`minecraft-merged-mojang.jar` vs `minecraft-merged-mojang-at-patched.jar`. **Solución sin tocar el build:**
extender **`ThrowableItemProjectile`** (constructor público), que además regala el item de display
sincronizado + `ItemSupplier` (compatible con `ThrownItemRenderer` sin assets propios). Alternativa descartada:
access widener común (infra de build innecesaria habiendo base vanilla adecuada).

**Decisiones técnicas:**
- **Física propia, sin fricción:** se sobreescribe `tick()` completo (`baseTick()` + lógica propia) en vez de
  heredar el del throwable vanilla, que frena 1%/tick (0.99) y 20% en agua — los proyectiles del datapack
  volaban a velocidad constante. La física pura vive en `ProjectileMath` (avance, gravedad como resta/tick en Y,
  expiración con frontera inclusiva), **testeable sin Minecraft** (patrón servicio puro + glue).
- **`RaycastHelper` como costura de colisión:** delega en `ProjectileUtil.getHitResultOnMoveVector` (segmento
  posición→posición+velocidad → sin tunneling a ninguna velocidad; dos entidades en la trayectoria → gana la
  más cercana; puede impactar en el mismo tick del spawn). Los sistemas de F4+ dependen del helper, no de la
  utilidad vanilla: un cambio de semántica (piercing, fluidos) se hace en un punto.
- **Detección y expiración solo en servidor;** el avance corre en ambos lados (el cliente interpola suave
  entre syncs con la misma física). **La gravedad es dato sincronizado** (`EntityDataAccessor<Float>`), no un
  campo solo-servidor — ver autorrevisión.
- **Dueño por UUID propio** (campo + `ownerUuid()`/`ownerRef()` → `PlayerRef`): disponible aunque el dueño esté
  offline (el vanilla `getOwner()` devuelve null si no resuelve). El dueño nunca es golpeado por su propio
  proyectil. Al no ejecutar `Projectile.tick()` (flags privados), no se emite el game event `PROJECTILE_SHOOT`
  (sculk) — limitación documentada en el Javadoc, se revisará si algún sistema lo necesita.
- **No persistente por construcción:** `shouldBeSaved()=false` (el DoD exige que desaparezca al recargar el
  chunk). El datapack necesitaba barridos de limpieza de armor stands precisamente porque persistían.
- **Callback tras `super.onHit`** (conserva interacciones vanilla del bloque golpeado) y descarte incondicional.
- Comando temporal `/dojutsuprojectile shoot [speed] [gravity] [life]`: dispara desde los ojos en la dirección
  de la mirada y reporta el impacto por chat. Captura `PlayerRef`, no al jugador (dueño offline al impactar =
  no-op, caso borde de la ficha).

**Autorrevisión — 2 hallazgos corregidos:**
1. **Gravedad no sincronizada:** era un campo solo-servidor pero el cliente ejecuta la misma física → las
   trayectorias curvas darían saltos visuales en cada sync (updateInterval 10). Ahora viaja como synched data.
2. **Callback sin aislamiento de fallos:** una excepción en el callback impedía el `discard()` → el proyectil
   re-impactaría cada tick spameando el error. Try/catch + log (mismo principio que `DomainEventBus`) y el
   descarte ocurre siempre.

- **Validación:** `./gradlew build` multiloader **verde**; **403 tests** verdes (393 + 10 de `ProjectileMath`:
  avance, gravedad solo-Y/acumulada/identidad-en-0, rechazos de gravedad negativa/no-finita, fronteras de
  expiración inclusivas, vida no positiva rechazada). **Validación runtime CONFIRMADA por el usuario en NeoForge
  y Fabric** (2026-07-16): suite manual de colisión (pared / mob / vacío-expira / alta velocidad sin tunneling /
  no persiste al recargar / dueño offline).
- **Resultado:** el proyectil base funciona con colisión real y física testeada — **RM-4 desriesgado**.
  Siguientes: DJT-071 (ancla/marcador) y DJT-072 (consolidación del registro).

## F4 · DJT-071 — `AbilityAnchor` + `MarkerEntity` (ancla posicional + marcador transitorio)

- **Qué:** las otras dos primitivas de EP-ENTITY. `AbilityAnchor`: ancla de una habilidad activa con **tick
  propio** (callback enchufable) y **expiración garantizada por construcción** (base de las habilidades
  ancladas de F5 oculares / F6 sage). `MarkerEntity`: marcador genérico transitorio (posición + caducidad +
  dueño opcional), sin lógica — quien necesite comportamiento usa un ancla. Reemplazan los armor stands "de
  servicio" y "chincheta" del datapack, que exigían barridos de limpieza.
- **Archivos (nuevos):** `common/.../entity/AbilityAnchor.java`, `MarkerEntity.java`;
  `debug/AnchorDebugCommand.java` (temporal).
- **Archivos (editados):** `registry/ModEntities.java` (+`ability_anchor`, +`marker`); `DojutsuMod.java`
  (comando); los renderers por loader (+2 `NoopRenderer` cada uno).
- **Motivo:** `[ADD/03 §3]`, `[ADD/10 entity]`, `[S05]`, `[S08]`. Depende de DJT-070.

**Decisiones técnicas:**
- **Sin anclas colgadas, por construcción** (el riesgo de la ficha): la vida máxima es **parámetro obligatorio**
  de `create(level, owner, lifetimeTicks)` — no existe forma de crear un ancla o marcador eternos. Al expirar
  corre el callback de limpieza (si lo hay) y se descarta. Un modo "mientras esté activo" crea el ancla con la
  vida del modo o la descarta él mismo al desactivar.
- **Huérfana ≠ colgada:** si el dueño se va, el ancla sigue su ciclo y expira igual; su callback resuelve al
  dueño vía `PlayerRef` (offline → no-op). Mismo patrón de dueño por UUID que el proyectil.
- **Aislamiento de fallos como política de EP-ENTITY:** un tick-callback que lanza excepción **descarta el
  ancla** (si solo se logueara, fallaría cada tick y spamearía el log); el expire-callback roto se loguea y el
  descarte ocurre igual. Coherente con `DomainEventBus` y el callback del proyectil.
- **Tracking asimétrico:** el ancla viaja al cliente (`clientTrackingRange 4` — F5/F6 colgarán visuales de
  ella; renderer `Noop` hoy); el marcador **no** (`trackingRange 0`, como el `Marker` vanilla: puro estado de
  servidor, cero tráfico de red).
- **DRY:** la expiración reutiliza `ProjectileMath.isExpired` (ya testeado en DJT-070). Sin tests nuevos: el
  único fragmento puro ya está cubierto y las entidades son glue fino sobre `Entity` (no construible sin
  bootstrap de MC — precedente `PlayerTeam`/DJT-062) → validación en runtime.
- **No persistentes** (`shouldBeSaved()=false`). Si un sistema futuro necesitara anclas persistentes, diseñará
  su persistencia entonces (anotado en el Javadoc; hoy YAGNI).
- `DebugMarkerEntity` (placeholder F0) queda **superado** por `MarkerEntity`: su retirada se propone en
  DJT-072 (consolidación del registro), no aquí.
- Comando temporal `/dojutsuanchor spawn|marker [life] · count`: latido por chat cada segundo de vida, aviso al
  expirar, y recuento por dimensión para verificar que nada queda vivo.

**Autorrevisión:** sin hallazgos de código. Nota de semántica documentada: con vida N, el tick-callback corre
en las edades 1..N-1 y la edad N es el tick de expiración (el `tickCount` se incrementa en `baseTick` antes de
la comprobación); frontera inclusiva, igual que el proyectil.

- **Validación:** `./gradlew build` multiloader **verde**; **403 tests** verdes (sin cambios: no hay lógica pura
  nueva). **Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric** (2026-07-16): latido y expiración
  del ancla, múltiples anclas, marcador silencioso con `count`, no-persistencia al recargar, huérfana sin errores.
- **Resultado:** las tres primitivas de entidad (proyectil/ancla/marcador) existen y funcionan. Queda DJT-072
  (consolidación del registro + retirada propuesta del placeholder) para cerrar EP-ENTITY.

## F4 · DJT-072 — Consolidación de `ModEntities` (retira `DebugMarkerEntity`) — cierra EP-ENTITY

- **Qué:** `ModEntities` queda como registro real de las tres primitivas de EP-ENTITY. Se **retira
  `DebugMarkerEntity`** (placeholder de F0, deuda de andamiaje abierta desde entonces), superada por
  `MarkerEntity` (DJT-071). Retirada **autorizada explícitamente por el usuario**.
- **Archivos (eliminados):** `common/.../entity/DebugMarkerEntity.java`.
- **Archivos (editados):** `registry/ModEntities.java` (registro `debug_marker` retirado; javadoc consolidado);
  `fabric/DojutsuFabricClient.java` y `neoforge/client/DojutsuNeoForgeClientEvents.java` (renderer retirado).
- **Motivo:** `[ADD/01 §3 registry]`, `[ADD/10 entity]`. Depende de DJT-070/071.

**Decisiones técnicas:**
- Verificado por grep antes de retirar: **nada** referenciaba `DebugMarkerEntity` salvo su registro y sus dos
  renderers (ningún comando, ningún recurso). Retirada limpia en 4 puntos.
- **Mundos de prueba con un `debug_marker` guardado:** al desaparecer el tipo, MC descarta la entidad con un
  warning benigno al cargar el chunk (mismo comportamiento que cualquier entidad de un mod desinstalado). Sin
  impacto: la entidad era un marcador invisible de depuración.
- El javadoc de `ModEntities` documenta el cierre de EP-ENTITY y que las entidades de contenido (bestias,
  summons, shinobi IA) se añadirán aquí en F7/F8.

**Autorrevisión:** sin hallazgos; el DoD de la ficha ("cada entidad spawnea en ambos loaders sin crash de
renderer") se cubre con la suite manual de abajo (los comandos de 070/071 + `/summon` de los 3 tipos).

- **Validación:** `./gradlew build` multiloader **verde**; **403 tests** verdes. **Validación runtime CONFIRMADA
  por el usuario en NeoForge y Fabric** (2026-07-16): spawn de las 3 entidades sin crash, `debug_marker`
  inexistente, mundo viejo carga con warning benigno.
- **Resultado:** **EP-ENTITY completa** (DJT-070/071/072): proyectil, ancla y marcador registrados, renderizados
  y sin andamiaje. Siguiente épica: EP-JUTSU-ENGINE (DJT-073, `JutsuRegistry`).

## F4 · DJT-073 — `JutsuRegistry` + carga de `JutsuDefinition` (reload) — abre EP-JUTSU-ENGINE

- **Qué:** los jutsus como **datos recargables**: `JutsuEntry` (codec estricto que construye el
  `JutsuDefinition` **de dominio ya existente** — DJT-013 — + parámetros de efecto en crudo), `JutsuRegistry`
  (id→entrada, ordenado) y `JutsuReloadListener` sobre `data/dojutsu/jutsu/**` (subcarpetas por naturaleza).
  **4 JSON piloto** de fuego/rayo con los valores del datapack real. Reemplaza la tabla de despacho de
  `run_jutsu` (141 ramas `if score matches N`).
- **Archivos (nuevos):** `jutsu/{JutsuEntry, JutsuRegistry, JutsuReloadListener}.java`;
  `debug/JutsuDebugCommand.java` (temporal); `resources/data/dojutsu/jutsu/fire/{great_fireball,fire_bullet}.json`,
  `lightning/{lightning_bolt,chidori}.json`; test `jutsu/JutsuEntryTest.java`.
- **Archivos (editados):** `core/DojutsuLifecycle.java` (listener registrado); `DojutsuMod.java` (comando).
- **Motivo:** `[ADD/03 §5]`, `[ADD/04 §3]`, `[ADD/10 jutsu]`, `[S06]`. Depende de DJT-013, DJT-007. RA-1.

**Valores auditados contra los `cast.mcfunction` (regla 16, no contra `[S06]`):** great_fireball 140 chakra /
cd 100t (timer propio `d.gfbtimer`) / aff fire ≥170 · fire_bullet 60 / 100t (`d.fb_timer`) / ≥30 ·
lightning_bolt 60 / 30t (**timer global compartido `d.jutsu_timer`**) / ≥30 · chidori 100 / **400t**
(`d.chidori_cd`, consumo y cd en `chidori/ready`) / ≥120. **Hallazgo para DJT-077:** el datapack mezcla timers
propios con un timer global compartido entre jutsus; el ADD unifica por-instancia (corrige S06-R3). Los ticks
se registran con semántica corregida de 1 decremento/tick (la doble ejecución del datapack — DJT-061 — los
decrementaba a 2/tick).

**Decisiones técnicas:**
- **El codec vive en `jutsu`, no en `domain`** (regla dura EP-DOMAIN) — misma desviación justificada que
  `KekkeiGenkaiDefinition`/`ClanDefinition`. El dominio (DJT-013) no se toca.
- **Refs validadas:** afinidad **estricta** vía `EnumCodecs.NATURE` (naturaleza desconocida → falla el archivo,
  aislado); id==nombre de archivo (sin subcarpeta); duplicados avisados. La validación estricta de
  `effect` contra el resolver de familias llega en **DJT-074/076** (ese registro aún no existe).
- **`effectParams` es passthrough** (JSON crudo, `ExtraCodecs.JSON`): el esquema lo define cada familia (076)
  con su codec; así los archivos no se reescriben cuando las familias existan.
- **Ids por nombre** (regla 12): el índice numérico `JutsuId` de `run_jutsu` no se porta; la tabla 1..141 es
  solo guía de extracción para DJT-085.
- `levelRequirement` opcional con default 0: la puerta de aprendizaje real la cablea DJT-075 (learner).

**Autorrevisión — 2 hallazgos corregidos (+2 tests):**
1. **Default mutable compartido:** `optionalFieldOf("effectParams", new JsonObject())` reutilizaba la MISMA
   instancia para todas las entradas sin parámetros (la trampa de la regla 10b/DJT-063). Ahora `Optional` +
   instancia fresca por decode (bajo test con `assertNotSame`).
2. **Excepción dentro del `apply` del codec:** un id de solo espacios pasa `NON_EMPTY_STRING` pero el
   constructor de dominio lanza DENTRO del parse (excepción, no `DataResult.error`) → habría tumbado el
   `/reload`. `JutsuReloadListener.parse` ahora captura y descarta el archivo (bajo test).

- **Validación:** `./gradlew build` multiloader **verde**; **417 tests** verdes (403 + 14: los 4 pilotos con
  valores exactos, universal+defaults, params conservados/no compartidos, rechazos de naturaleza desconocida /
  coste negativo / efecto ausente o vacío / id-archivo / id en blanco, nombre base con subcarpetas).
  **Pendiente de validación en runtime en ambos loaders** (`/dojutsujutsu`, `/reload`, ref rota).
- **Resultado:** el catálogo de jutsus es data-driven con validación y aislamiento. Siguiente: **DJT-075**
  (aprendizaje: `JutsuKnowledge` + learner + `JutsuItem`), adelantado a 074 según el orden acordado.
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-16: `/dojutsujutsu list|get`,
  `/reload` con ref rota aislada sin crash.)*

## F4 · DJT-075 — `JutsuKnowledge` + aprendizaje con learner + `JutsuItem` (cierra el TODO de DJT-055)

- **Qué:** el aprendizaje de jutsus completo, fiel al árbol `jutsu/learner/*` del datapack (auditado, regla 16):
  **secuencial por elemento** — cada uso del Skill Learner entrega el **siguiente** jutsu de la secuencia de su
  elemento, con cooldown de **14 ticks por jugador** (compartido entre elementos, como `d.lrn_cd`), y el
  **último de la secuencia consume el learner** (`replace ... with air`). El jutsu queda en
  `JutsuKnowledge.known` (persistente — en el datapack "saber" era tener el carrot) y se entrega como
  `JutsuItem` con `JutsuComponent{jutsuId}` (reemplaza `carrot_on_a_stick{JutsuItem:1b,JutsuId:Nb}`).
- **Archivos (nuevos):** `data/state/JutsuKnowledge.java` (6º sub-estado enchufable: `known` +
  `learnProgress` = los `d.lrn_<elem>`); `jutsu/{LearnSequence, LearnSequenceRegistry,
  LearnSequenceReloadListener, JutsuLearningService}.java`; `items/{JutsuComponent, JutsuItem}.java`;
  `resources/data/dojutsu/learner_sequences/{fire,lightning}.json`; tests `JutsuKnowledgeTest`,
  `JutsuLearningServiceTest`.
- **Archivos (editados):** `PlayerNinjaData` (+campo/puerta `setJutsu`/línea de codec, sin bump de versión);
  `ModItems`/`ModDataComponents` (+`jutsu`); `natures/LearnerService` (su `use` se retira — lo reemplaza
  `JutsuLearningService.use`; expone `possesses`; **la entrega resetea el progreso del elemento**, fiel a
  `give/learner/<elem>` que hacía `set d.lrn_<elem> 0`); `items/LearnerItem` (delega en el nuevo servicio);
  `clans/ClanService` (+`setJutsu(DEFAULT)` en el reset atómico + barrido de ítems de jutsu);
  `core/command/AdminCommands` (ídem en `reset_ninja`); `core/DojutsuLifecycle` (listener + `forget` al
  desconectar); `en_us.json` (+24 claves).
- **Motivo:** `[ADD/03 §4, §2.6]`, `[ADD/10 jutsu]`, `[S06]`. Depende de DJT-055, DJT-073, DJT-017.

**Fidelidad al datapack (auditada contra los `.mcfunction`):**
- **Puerta de aprendizaje = poseer la naturaleza/KG** (`jutsu/learner/check`), NO el nivel de afinidad —
  responde el caso borde de la ficha: aprender sin el elemento **no** está permitido; los mensajes son los
  exactos ("Lack required Nature Release." / "Lack required Kekkei Genkai.").
- Secuencias extraídas: **fire (8)** fire_bullet→fireproof→fire_transport→fire_dragon_flame_bullet→
  exploding_dragon_strike→great_fireball→great_fire_annihilation→fire_cloak; **lightning (9)** …→chidori(5º)→…→
  drilling_hand_of_sage_lightning. El resto de elementos llega con sus lotes (DJT-086+). **Los learners de
  yin/yang eran placeholders** (no enseñaban nada): sin archivo de secuencia = mensaje honesto.
- "Ya los aprendiste todos" tiene **precedencia sobre el cooldown** y re-aplica cd 14 (como `lrnd_all`).
- Re-aprender tras recibir learner nuevo re-entrega ítems duplicados: igual que el datapack.

**Decisiones técnicas:**
- **Dirección de dependencias sin ciclo:** `jutsu` ya importaba `natures` (EnumCodecs), así que el flujo vive
  en `jutsu/JutsuLearningService` y `LearnerItem` (items) lo llama directo: `items → jutsu → natures`. Poner el
  flujo en `LearnerService` habría creado el ciclo `natures↔jutsu` (la lección de DJT-057).
- **Decisión pura + glue:** `JutsuLearningService.evaluate(knowledge, sequence, onCooldown, jutsuLoaded)` es
  estática y testeable sin MC; el glue aplica estado/ítems/mensajes.
- **Contenido incremental:** un jutsu de la secuencia sin definición en el registry → aviso, **sin avanzar la
  secuencia ni aplicar cd** (los ids de secuencia no se validan al cargar: el orden de los reload listeners no
  está garantizado — validación en el momento de aprender).
- **Cooldown transitorio** (mapa por UUID, olvidado al desconectar — patrón `MenuActionHandler.forget`): 14
  ticks de anti-spam no ameritan persistencia ni el riesgo de tick absoluto (eso es de DJT-077).
- **Reset "sin residuos" extendido:** el reset atómico limpia ahora el 5º sub-estado de gameplay
  (`JutsuKnowledge`) y barre los ítems de jutsu no conocidos (`removeStaleJutsuItems`) — el `reset_clan` del
  datapack olvidaba exactamente los jutsus (la clase de bug S04-R2).
- `JutsuItem.use` **no castea** (el cast es keybind+payload, DJT-080): aviso honesto, precedente DJT-055.

**Autorrevisión — 2 hallazgos corregidos:** (1) el mapa de cooldowns no se limpiaba al desconectar → `forget`
en `onQuit` (patrón existente); (2) `Set.copyOf` perdía el **orden estable** prometido para `known` →
`Collections.unmodifiableSet(new TreeSet<>(...))`. Además se corrigió el javadoc de la puerta única (la
entrega del learner también escribe el progreso).

- **Validación:** `./gradlew build` multiloader **verde**; **434 tests** verdes (417 + 17: sub-estado con
  round-trip NBT/saneado/inmutabilidad; secuencias reales contra el orden del datapack; rechazos de elemento
  desconocido/secuencia vacía/element≠archivo; decisión pura: orden exacto, consumo en el último, precedencia
  all-learned>cd, cd bloquea, contenido pendiente no avanza). **Pendiente de validación en runtime en ambos
  loaders.**
- **Resultado:** el learner enseña de verdad y el conocimiento persiste; el pipeline (DJT-074) nace con
  `known` y el `JutsuItem` listos. Siguiente: **DJT-074** (`JutsuCastPipeline`).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-16, incluido el fix de abajo.)*

**Fix post-validación (reportado por el usuario): `/dojutsu reset_ninja` no re-embarcaba al instante.**
Hueco **preexistente de F3** destapado por la suite de prueba de este ticket: `OnboardingController.refresh`
se llamaba en el login y en `/dojutsuclans reset`, pero `AdminCommands.resetNinja` no — tras el reset la fase
quedaba `NOT_STARTED` y la Screen de creación solo reaparecía al reloguear. Fix de 1 línea:
`OnboardingController.refresh(target)` antes del `sendFull`, espejando el orden exacto de
`DojutsuLifecycle.onJoin` (el refresh transiciona a `SELECTING_CLAN` y envía las opciones de clan). Alineado
con el comportamiento documentado en el handoff de F3 ("reset_ninja… re-embarcan"). Build + 434 tests verdes.

## F4 · DJT-074 — `JutsuCastPipeline` (chakra→cd→naturaleza→afinidad→efecto) · caster genérico

- **Qué:** la secuencia canónica de todo lanzamiento — **validar → consumir → cooldown → efecto → evento** —
  como único camino de cast del mod (jutsus, kenjutsu DJT-083, oculares F5, IA F8). Reemplaza las ~141
  máquinas `<jutsu>/cast`. Nacen aquí la interfaz `JutsuEffect` y su registro (resuelve el ciclo 074↔076 de la
  ficha): DJT-076 aporta las implementaciones reales.
- **Archivos (nuevos):** `jutsu/effect/{JutsuEffect, JutsuEffectRegistry, JutsuEffects}.java` (registro en
  código; **placeholders no-op temporales** para projectile/area/buff — el pipeline es validable end-to-end en
  runtime y 076 los reemplaza); `jutsu/{PlayerCastContext, JutsuCastPipeline}.java`; test
  `JutsuCastPipelineTest`.
- **Archivos (editados):** dominio `CastContext`/`CastFailureReason`/`Jutsu` (ver hallazgo); `JutsuTest` (+1
  test, fake ampliado); `debug/JutsuDebugCommand` (+`cast <id>`, temporal hasta la tecla de DJT-080);
  `core/DojutsuLifecycle` (registro de familias); `en_us.json` (+6 claves).
- **Motivo:** `[ADD/10 jutsu]`, `[ADD/05 §2]`, `[ADD/03 §2.6]`, `[S06]`. Depende de 073/030/050/016/075.

**Hallazgo de fidelidad (regla 16) — la puerta de POSESIÓN de la naturaleza:** el datapack valida **cuatro**
puertas, no tres: chakra → cd → **posesión** (`check_affinity`: "Lack required Chakra Nature.") → nivel de
afinidad ("Requires higher X Affinity!"). `[S06]` y la ficha la omiten, y en el mod importa de verdad: revocar
una naturaleza **conserva** el nivel de afinidad (decisión de DJT-051) → sin esta puerta, un ninja sin Fuego
castearía con su afinidad residual. **Edición aditiva del dominio de F1** (misma clase de desviación
documentada que F3): `CastContext.hasNature(String)`, `CastFailureReason.MISSING_NATURE` y la puerta en
`Jutsu.evaluatePreconditions` — bajo test (dominio y pipeline, incluido el caso "revocada con afinidad 170").

**Decisiones técnicas:**
- **Caster genérico por construcción** (S17-R3): la decisión usa `CastContext` y el pago un **`ChakraSink`**
  funcional — la IA de F8 enchufa los suyos sin tocar el pipeline. El núcleo
  (`cast(casterId, entry, ctx, sink, effectRunner, bus)`) es **puro y testeable**; el glue de jugador añade
  mensajes, sonido y sync.
- **Todo-o-nada reforzado:** el chakra se consume solo si TODAS las puertas pasan, **incluida la
  disponibilidad del efecto** — castear un jutsu cuya familia no está implementada (contenido incremental) no
  cuesta nada y avisa.
- **Aislamiento de fallos:** un efecto que lanza excepción no crashea el tick; el chakra ya se pagó y el
  evento se emite igual (fiel: el datapack daba la XP **antes** del summon). Bajo test.
- **Cooldown:** la comprobación pasa por el contexto (`PlayerCastContext.isOnCooldown` → `false` con TODO);
  el almacenamiento llega en DJT-077 (`JutsuKnowledge.cooldowns`). `applyCooldown` es el punto marcado.
- **Mensajes fieles** (`failed_cast`/`check_affinity`): actionbar dorado "Casted: X!"; "Could not cast
  Jutsu." + **sonido de yunque 0.3**; "Lack required Chakra Nature."; "Requires higher X Affinity!".
  Simplificación cosmética documentada: los dos últimos eran subtitles y aquí van por actionbar.
- El registro de efectos es **en código** (las familias son lógica, no datos): `JutsuEffects.register()` en el
  arranque; extensible por F5+ sin tocar el pipeline (OCP).

- **Validación:** `./gradlew build` multiloader **verde**; **443 tests** verdes (434 + 9: éxito consume el
  coste exacto y emite el evento; fallo no consume/ejecuta/emite; efecto no implementado falla sin coste;
  efecto roto no suprime el evento; orden completo de precondiciones; sink que rechaza; adapter sobre estado
  real; naturaleza revocada con afinidad residual bloquea sin coste; +1 en dominio). **Pendiente de validación
  en runtime en ambos loaders** (`/dojutsujutsu cast`).
- **Resultado:** cualquier jutsu definido por datos se castea por el pipeline con las garantías del ADD.
  Siguiente: **DJT-076** (familias de efecto reales).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-16. Nota: durante la
  validación se detectó que los subcomandos documentados en el handoff de F3 eran `give`/`take` cuando los
  literales reales son `grant`/`revoke` — handoff corregido.)*

## F4 · DJT-076 — Familias de efecto (proyectil/área/buff/teleport/estructura/curación)

- **Qué:** las **6 familias del ADD** como implementaciones de `JutsuEffect` parametrizadas desde
  `effectParams` — una clase por **familia**, cero por técnica (RA-1). Reemplazan los placeholders de DJT-074.
  Cada familia queda probada con un **jutsu real del datapack** (valores auditados, regla 16): projectile ←
  fire_bullet/great_fireball · area ← **vacuum_wave** (nuevo) · buff ← **fireproof** (nuevo, ¡el 2º de la
  secuencia del learner de fuego!) · teleport ← **substitution** (nuevo) · structure ← **earth_wall** (nuevo) ·
  heal ← **healing** (nuevo).
- **Archivos (nuevos):** `jutsu/effect/{ProjectileEffect, AreaEffect, BuffEffect, TeleportEffect,
  StructureEffect, HealEffect, MobEffectSpec}.java` (cada familia con record `Params` de parseo **puro y
  testeable**); 5 JSON nuevos (`fire/fireproof`, `wind/vacuum_wave`, `universal/substitution`,
  `earth/earth_wall`, `universal/healing`); test `effect/JutsuEffectParamsTest`.
- **Archivos (editados):** `JutsuEffects` (placeholders → familias reales); `JutsuEffect` (+`canApply`);
  `JutsuCastPipeline` (+outcome `NO_TARGET`); `entity/NinjaProjectile` (+`withFlightTick`, extensión aditiva
  espejo del tick de `AbilityAnchor`); JSON de `great_fireball`/`fire_bullet` (+effectParams) y de
  `lightning_bolt`/`chidori` (corregidos, ver hallazgo); `en_us.json`; tests de 073/074 ajustados.
- **Motivo:** `[ADD/08 RA-1]`, `[ADD/10 jutsu "una clase por familia"]`, `[S06]`. Depende de DJT-070/074.

**Hallazgos de fidelidad (regla 16):**
1. **`lightning_bolt` y `chidori` NO son área/buff: son GOLPE CARGADO** (`primed_strike`): el cast arma el
   golpe ("Attack something to use Jutsu!"), el efecto ocurre en el siguiente melee (`did_hit` en `main`), y
   si la ventana expira → "Jutsu cancelled". El **cd real de lightning_bolt es 200t tras el golpe** (los 30t
   eran la ventana de carga → `effectParams.primingTicks`). JSONs corregidos a `effect: "primed_strike"` —
   familia **pendiente** (necesita el hook de melee): hoy castearlos da `EFFECT_UNAVAILABLE` **sin coste**
   (honesto). Se implementará con el volcado de rayo (DJT-085/086) o un ticket propio.
2. **"Nothing nearby" se valida ANTES de cobrar** (healing, vacuum_wave): nueva precondición
   `JutsuEffect.canApply` + outcome `NO_TARGET` en el pipeline (tras las puertas del dominio, antes del
   consumo — bajo test). Mensaje literal del datapack.
3. **El aura de vuelo del fireball**: los proyectiles de fuego incendian lo cercano DURANTE el vuelo (radio 3,
   `Fire:100` cada tick) y prenden el suelo — no solo al impactar → `NinjaProjectile.withFlightTick` (aditivo,
   con el mismo aislamiento de fallos del tick del ancla).

**Valores auditados de los jutsus nuevos:** fireproof 20 chakra / sin cd / fire ≥50 / fire_resistance 1s ·
vacuum_wave 70 / 300t / wind ≥70 / radio 10, lanza +8 bloques + slow_falling 6s nivel 8 (el "daño" era la
caída) · substitution 20 / 600t / universal / poof + invisibilidad 6s + teleport aleatorio 5..10 (el tronco
señuelo es cosmético → assets) · earth_wall 60 / earth ≥50 / muro dirt 3×4 a 2 bloques, semántica
`setblock destroy` (el timer `d.ewall_timer` se comprueba pero **nada lo setea** en el datapack → cd 0, fiel;
las variantes de ancho 5/7 llegan con el volcado) · healing 40 / 1200t / cura al **más cercano** en radio 3
(no al caster) con regeneración 2s nivel 20. **Nota DJT-083:** la puerta `medical >= 20` de healing es un
requisito de **habilidad** (la clase del req de kenjutsu) — hasta DJT-083, healing se castea sin ella
(desviación temporal documentada).

**Autorrevisión — 1 hallazgo corregido:** `ArmorStand` ES `LivingEntity` en vanilla y el datapack los excluía
(`#dojutsu:ignore`) → área y curación los excluyen explícitamente (un vacuum_wave ya no lanza la decoración
del jugador por los aires).

- **Validación:** `./gradlew build` multiloader **verde**; **452 tests** verdes (443 + 9: los params de las 6
  familias contra los JSON reales, defaults, params vacíos que nunca lanzan, `NO_TARGET` sin coste; el test de
  lightning_bolt de 073 actualizado a la semántica corregida). **Pendiente de validación en runtime en ambos
  loaders.**
- **Resultado:** castear tiene efectos de verdad; el patrón data-driven queda listo para el volcado (RA-1).
  Siguiente: **DJT-077** (cooldowns por-instancia — varios pilotos ya castean en cadena sin cd real).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-16.)*

## F4 · DJT-077 — Cooldowns por-instancia (sin barrido por tick; corrige S06-R3)

- **Qué:** los cooldowns de jutsu como `Map<jutsuId, tickDisponible>` en `JutsuKnowledge` — se **consulta solo
  el jutsu que se castea**, cero decrementos por tick. Corrige S06-R3: el datapack tenía ~80 timers
  `d.<jutsu>_timer` y los decrementaba **todos, cada uno, cada tick** (y a 2/tick por la doble ejecución de
  DJT-061). Cierra el `TODO F4/DJT-077` que dejó el pipeline (DJT-074).
- **Archivos (editados):** `data/state/JutsuKnowledge.java` (+campo `cooldowns` + línea de codec +
  `isOnCooldown`/`remainingCooldown`/`withCooldown`); `jutsu/PlayerCastContext.java` (+`nowTick`;
  `isOnCooldown` real); `jutsu/JutsuCastPipeline.java` (el stub `applyCooldown` → `Runnable cooldownApplier`
  inyectado; el glue de jugador lo cablea con el tick de mundo); `debug/JutsuDebugCommand.java` (`get` muestra
  el cd restante); tests `JutsuKnowledgeTest` (+5), `JutsuCastPipelineTest` (+2).
- **Motivo:** `[ADD/04 §5 nota rendimiento]`, `[ADD/03 §2.6]`, `[ADD/10 jutsu]`, `[S06]`. Depende de DJT-074.

**Decisiones técnicas:**
- **Tick ABSOLUTO de mundo** (`Level.getGameTime`, que **persiste en el save**), no relativo: `now < availableAt`
  → en cooldown. Sobrevive a relogin y a reinicio del servidor sin recalcular (el riesgo de la ficha), y en
  un mundo un jugador pausado el cd "se pausa" con el reloj del mundo — correcto. Los cooldowns se **persisten**
  en el NBT (sub-estado enchufable: +1 línea de codec, sin bump de versión).
- **Sin crecimiento sin límite, sin barrido:** `withCooldown` **poda** de paso los cooldowns ya vencidos al
  tick actual (poda perezosa cada vez que se escribe uno). No hay tarea por tick que recorra el mapa.
- **Frontera inclusiva** documentada y bajo test: con cd N desde `now`, disponible en `now+N` (los N ticks son
  `now..now+N-1`). `cooldownTicks == 0` no registra nada (fireproof, earth_wall — su timer nunca se seteaba en
  el datapack, ya visto en DJT-076).
- **Caster genérico mantenido:** el pipeline recibe un `Runnable cooldownApplier` (la IA de F8 persiste su
  cooldown a su manera); el orden del ADD se respeta: consumir → cooldown → efecto. El cooldown se aplica
  **solo en cast exitoso** (bajo test).
- **Cooldown no observable todavía:** el HUD de cd es DJT-081, que añadirá el `ObservableField` y el sync; hoy
  el estado persiste y el comando de debug lo muestra (`/dojutsujutsu get <id>` → "cooldown restante").

- **Validación:** `./gradlew build` multiloader **verde**; **459 tests** verdes (452 + 7: fronteras del cd,
  cd 0 no registra, poda de vencidos sin barrido, round-trip NBT, cooldown aplicado solo en éxito, contexto de
  jugador lee el cd al tick de mundo). **Pendiente de validación en runtime en ambos loaders.**
- **Resultado:** recastear un jutsu antes de que expire su cd ahora falla; sin coste por tick. Siguiente:
  **DJT-078** (`JutsuCastEvent` → XP de afinidad).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-16.)*

## F4 · DJT-078 — `JutsuCastEvent` → XP de afinidad (cierra el bucle de progresión maestro)

- **Qué:** usar un jutsu sube la XP de la afinidad de su elemento → auto-nivela → habilita jutsus más fuertes
  (`aff >= N`). Cierra el bucle **usar jutsu → XP → nivel → daño/desbloqueos** y salda el hook `addAffinityXp`
  que venía diferido desde F2/F3. Emisor: suscriptor de `JutsuCastEvent` (que emite el pipeline de DJT-074).
- **Archivos (nuevos):** `jutsu/JutsuXpHandler.java` (suscriptor + decisión pura `affinityNatureOf`); tests
  `jutsu/JutsuXpHandlerTest`, +3 en `natures/NatureServiceTest`.
- **Archivos (editados):** `natures/NatureService.java` (+`addAffinityXp` puro + glue de runtime);
  `progression/XpApi.java` (javadoc: la XP de afinidad NO pasa por aquí, ver decisión); `core/DojutsuLifecycle`
  (registro del handler); `debug/NatureDebugCommand` (`get` muestra la XP de afinidad); `xp_sources.json`
  (TBD resuelto).
- **Motivo:** `[ADD/00 §2.3]`, `[ADD/05 §2]`, `[S06]`, `[S13]`. Depende de DJT-074, DJT-036, DJT-034.

**Fidelidad al datapack (RA-4, regla 16):** cada cast exitoso de un jutsu con afinidad hace
`scoreboard players add @s d.<nat>_xp 1` — cantidad **uniforme +1**, verificada en great_fireball/fire_bullet/
fireproof (→ fire_xp), vacuum_wave (→ wind_xp), chidori/lightning_bolt (→ ligh_xp), earth_wall (→ earth_xp).
Los **universales no dan XP de afinidad** (substitution, healing → medical_xp, que es una *habilidad*, DJT-083).
Esto **resuelve el `TBD_datapack_per_jutsu`** de `xp_sources.json` (regla 15): `value_per_jutsu: 1`.

**Decisión de arquitectura — la XP de afinidad NO pasa por `XpApi`:** la ficha decía "`XpApi.addAffinityXp`",
pero `natures` **ya depende de `progression`** (NatureService usa XpApi para la ninja_xp del grant), así que meter
`progression → natures` cerraría un **ciclo entre módulos** — exactamente la clase de problema que DJT-057 tuvo
que romper. La puerta correcta es `NatureService.addAffinityXp` (regla 10: el perfil elemental solo lo escribe
`NatureService`); el emisor vive en `jutsu.JutsuXpHandler` (el módulo `jutsu` ya depende de `natures`). `XpApi`
queda para habilidades/ninja_xp; su javadoc lo documenta.

**Decisiones técnicas:**
- **Puro + glue:** `NatureService.addAffinityXp(data, nature, xp)` es puro (auto-nivela con
  `LeveledStat.withXpAdded` — multi-nivel con arrastre, cap 500, misma curva que las habilidades); la sobrecarga
  de `ServerPlayer` resuelve estado y sincroniza. Bajo test: acumulación/auto-nivel (10 casts = 1 nivel en la
  banda 0-10), ignora no-positiva e `YIN_YANG` (derivada), no progresa en el cap.
- **Reactivo, no polling** (patrón `RankService`/`UnlockService`): el handler se suscribe al bus en el arranque.
  XP **solo en cast exitoso** (el pipeline emite el evento solo tras consumir — sin doble conteo ni XP en fallo)
  y **solo para jutsus con afinidad** (universales excluidos). Caster no-jugador (IA, F8) → ignorado.
- **Decisión pura testeable** (`affinityNatureOf(jutsuId)`): resuelve la naturaleza desde el `JutsuRegistry`;
  jutsu desconocido o universal → vacío.

- **Validación:** `./gradlew build` multiloader **verde**; **466 tests** verdes (459 + 7: 3 de `addAffinityXp`,
  4 del handler). **Pendiente de validación en runtime en ambos loaders** (`/dojutsunatures get` muestra la XP).
- **Resultado:** el bucle de progresión maestro está cerrado: castear entrena la afinidad. Siguiente:
  **DJT-079** (`LastCastRegistry`, para la copia Sharingan de F5).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-16.)*

## F4 · DJT-079 — `LastCastRegistry` (copia Sharingan; corrige S06-R6)

- **Qué:** registro del **último cast observable** por caster (jutsuId, dimensión, posición, tick de expiración)
  — base de la copia del Sharingan (F5). Suscriptor de `JutsuCastEvent`; el Sharingan lo consultará por
  proximidad sin acoplarse al emisor (el pipeline no conoce el Sharingan). Cierra EP-JUTSU-ENGINE salvo el
  keybind/HUD.
- **Archivos (nuevos):** `jutsu/LastCastRegistry.java` (+ record anidado `CastRecord` con la lógica pura de
  candidatura); test `jutsu/LastCastRecordTest`.
- **Archivos (editados):** `core/DojutsuLifecycle` (registro del suscriptor + `clear()` en `SERVER_STOPPING`);
  `debug/JutsuDebugCommand` (+`lastcast`).
- **Motivo:** `[ADD/05 §2, tabla "Copia Sharingan"]`, `[S06]`. Depende de DJT-078.

**Fidelidad al datapack (regla 16):** `jutsu/allow_copy` marcaba a los jugadores con Sharingan/RinneSharingan a
≤20 bloques con el `JutsuId` visto (`d.sharingan_seen`) al lanzarse un jutsu. **Corrige S06-R6 (estado
global):** ese `d.sharingan_seen` no caducaba — el jutsu visto se recordaba para siempre. Aquí:
- **Desacoplado** (emisor publica el evento, el observador consulta el registro) en vez de marcar a cada
  observador — el ADD pide "desacopla emisor/observador".
- **Acotado por tiempo** (`DEFAULT_LIFETIME_TICKS = 200` = 10 s) y **por dimensión + distancia**: nada global,
  nada eterno. El radio 20 lo pone el consumidor (F5), como el datapack.
- **Poda perezosa** al escribir y al consultar (sin barrido por tick, coherente con DJT-077).

**Decisiones técnicas:**
- **Un registro por caster** (su último cast reemplaza al anterior — como `d.sharingan_seen`, que solo guardaba
  el último id). Caster genérico por UUID (jugador o entidad IA, resuelto en cualquier nivel del servidor).
- **Lógica pura testeable:** `CastRecord.isCandidateFor(dim, pos, radio, now, observador)` usa `Vec3`/
  `ResourceKey`, que **no necesitan bootstrap de MC** → bajo test sin arrancar Minecraft (expiración con
  frontera inclusiva, proximidad, dimensión, no-copiarte-a-ti-mismo). El glue (resolver el caster, `getGameTime`)
  se valida en runtime.
- **`clear()` en `SERVER_STOPPING`:** cada mundo tiene su propio `getGameTime` → sin limpiar, un registro del
  mundo anterior podría compararse contra el tick de otro mundo al cambiar de partida (edge case real, no solo
  teórico). La expiración por sí sola no basta porque los contadores de tick difieren entre mundos.
- La posición/caster se guardan porque F5 necesitará **quién** y **qué** para copiar; hoy solo se registra y
  se inspecciona (el consumidor real es F5, como dice la ficha: "validar por log").

- **Validación:** `./gradlew build` multiloader **verde**; **472 tests** verdes (466 + 6 de `CastRecord`).
  **Pendiente de validación en runtime en ambos loaders** (`/dojutsujutsu lastcast`).
- **Resultado:** el último cast queda disponible y acotado para que F5 lo copie. Siguiente: **DJT-080**
  (keybind CastJutsu + payload C2S validado).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-16.)*

## F4 · DJT-080 — Keybind CastJutsu + `CastJutsuPayload` (C2S) + handler validado

- **Qué:** lanzar el jutsu equipado con **input real** (tecla **V** por defecto, remapeable) validado en servidor.
  Reemplaza el polling de `carrot_on_a_stick{JutsuId}` del datapack (RM-1). El click derecho del `JutsuItem`
  también castea (equivalente, server-side) — el datapack usaba click derecho, la tecla es la modernización.
- **Archivos (nuevos):** `network/CastJutsuPayload.java` (C2S, lleva la mano); `network/handler/
  CastJutsuHandler.java`; test `network/handler/CastJutsuHandlerTest`.
- **Archivos (editados):** `client/keybind/KeyBindings.java` (+`CAST_JUTSU`, envía el payload); `items/JutsuItem.
  java` (`use` castea de verdad, cierra el `cast_pending`); `core/DojutsuLifecycle` (registro del handler +
  `forget` al desconectar); `en_us.json` (+nombre de la tecla, −`cast_pending`).
- **Motivo:** `[ADD/05 §Input]`, `[ADD/07]`, `[S06]`. Depende de DJT-074, DJT-075, DJT-039.

**Decisiones técnicas — el cliente NUNCA decide qué jutsu es (RM-1):**
- El `CastJutsuPayload` **solo lleva la mano**, no el jutsuId. El servidor lee el `JutsuComponent` del ítem
  **real** de esa mano → un payload no puede inyectar un jutsu arbitrario (el riesgo de la ficha: "no confiar en
  el cliente sobre qué jutsu es").
- **Puerta `known`:** aunque tengas el ítem en mano, el servidor exige que el jutsu esté en `JutsuKnowledge.known`
  — un ítem dado por `/give` o residual no se castea sin haberlo aprendido (bajo test). Normalmente held ⟹ known
  (el learner los da juntos, DJT-075); la puerta cubre los caminos anómalos.
- **Anti-spam** de la tecla (50 ms, patrón `MenuActionHandler`) además del cooldown por-jutsu del pipeline;
  `forget` al desconectar. El handler delega en `JutsuCastPipeline.cast(player, jutsuId)`, que aplica las puertas
  de chakra/cd/afinidad y da feedback + sync — sin duplicar lógica.
- **Dos vías equivalentes** (tecla y click derecho) porque el tooltip del ítem prometía click derecho y el
  datapack lo usaba; ambas server-autoritativas y terminan en el mismo pipeline. `JutsuItem.use` guarda por
  `ServerPlayer` (en cliente no hace nada).

**Autorrevisión:** sin hallazgos. Los tests cubren lo puro (anti-spam por jugador, `forget`, la puerta
`knows`); el glue de red/inventario/keybind se valida en runtime (precedente: GUI/HUD de F2, payloads C2S).

- **Validación:** `./gradlew build` multiloader **verde**; **476 tests** verdes (472 + 4). **Pendiente de
  validación en runtime en ambos loaders** (tecla V + click derecho, ítem no conocido, sin ítem).
- **Resultado:** castear es input real validado; solo faltan el HUD de cooldown (081) para cerrar
  EP-JUTSU-ENGINE (salvo la familia `primed_strike`). Siguiente: **DJT-081** (HUD de cooldown).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-16.)*

## F4 · DJT-081 — HUD de cooldown (cierra EP-JUTSU-ENGINE salvo `primed_strike`)

- **Qué:** overlay que muestra el jutsu equipado (mano principal) y una barra que decrece con su cooldown
  restante. Cierra el input de casteo: castear → cd visible → recastear cuando esté listo.
- **Archivos (nuevos):** `client/hud/AbilityBarOverlay.java`; +2 tests en `client/ClientNinjaDataTest`.
- **Archivos (editados):** `data/ObservableField.java` (+`JUTSU_COOLDOWNS`); `data/PlayerNinjaData.java`
  (`setJutsu` marca observable **solo si cambian los cooldowns**); `network/SyncNinjaDataPayload.java`
  (+campo `cooldowns` + codec de mapa); `network/NinjaSync.java` (incluye los cooldowns en el snapshot);
  `client/ClientNinjaData.java` (+cache + `remainingCooldown`); `client/hud/HudOverlays.java` (registro).
- **Motivo:** `[ADD/10 client]`, `[S06]`. Depende de DJT-077, DJT-027, DJT-028.

**Decisiones técnicas:**
- **El jutsu equipado se lee del componente del ItemStack** (`JutsuComponent`, ya `networkSynchronized` por
  vanilla), NO del sync del mod — así el HUD reacciona al instante al cambiar de ítem en la hotbar, sin que el
  servidor tenga que empujar "qué hay equipado" (evita polling).
- **Solo el cooldown cruza la red** (regla "solo lo observable"): `SyncNinjaDataPayload` gana un
  `Map<jutsuId, tickDisponible>`; el cliente calcula el **restante** con su propio `level.getGameTime()`
  (sincronizado con el servidor). Un cd ya vencido computa 0 aunque el mapa aún lo tenga → el HUD lo muestra
  "Ready" sin que el servidor tenga que empujar en la expiración.
- **Marca observable con parsimonia:** `setJutsu` marca `JUTSU_COOLDOWNS` dirty **solo si el mapa de cooldowns
  cambió** (mismo criterio que `setChakra`): aprender un jutsu o avanzar el progreso del learner no genera delta
  de red. En la práctica, el cast ya emitía delta por el consumo de chakra; esto lo hace correcto también para
  un hipotético jutsu de coste 0 con cd.
- **Barra cualitativa:** sin el cd total en el cliente (no viaja), la barra usa una escala fija de 200t como
  referencia visual y se rellena al expirar; el texto muestra los segundos exactos. Deuda menor documentada
  (el cd total podría viajar si se quiere una barra proporcional).

**Autorrevisión — 1 hallazgo:** un parámetro sin usar (`jutsuId`) en el helper de la barra → renombrado y
simplificado a `emptyPixels(remaining)`. Sin más hallazgos.

- **Validación:** `./gradlew build` multiloader **verde**; **477 tests** verdes (476 + 1 neto: el cálculo del cd
  restante en cliente y el ajuste de las firmas de `applyFull/applyDelta`). El overlay es glue de cliente → se
  valida en runtime (precedente GUI/HUD de F2). **Pendiente de validación en runtime en ambos loaders.**
- **Resultado:** el bucle de combate está cerrado de punta a punta (aprender → equipar → castear con tecla →
  efecto → XP → cd visible). **EP-JUTSU-ENGINE completa** salvo la familia `primed_strike` (lightning_bolt/
  chidori), diferida. Siguiente: **DJT-082** (EP-KENJUTSU: `WeaponComponent` + atributos reversibles).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-16.)*

## F4 · DJT-082 — `WeaponComponent` + `WeaponAttributeService` (atributos reversibles) — abre EP-KENJUTSU

- **Qué:** armas ninja con bonus de daño que **escala con el nivel de kenjutsu** y se **revierte solo** al
  desequipar (corrige S07-R2, el "atributo pegado"). Primer ticket de EP-KENJUTSU.
- **Archivos (nuevos):** `items/{WeaponComponent, WeaponItem}.java`; `jutsu/kenjutsu/WeaponAttributeService.java`;
  `debug/WeaponDebugCommand.java` (temporal); test `jutsu/kenjutsu/WeaponAttributeServiceTest`.
- **Archivos (editados):** `registry/ModDataComponents` (+`weapon`), `registry/ModItems` (+`chakra_blade`,
  `kubikiribocho` + factories `createWeapon`); `core/DojutsuLifecycle` (registro reactivo + update en join);
  `DojutsuMod` (comando); `en_us.json` (+2 nombres).
- **Motivo:** `[ADD/05 §Atributos]`, `[ADD/03 §4]`, `[ADD/10 jutsu kenjutsu]`, `[S07]`. Depende de DJT-075, DJT-034.

**Decisión de arquitectura (consultada con el usuario): `ItemAttributeModifiers` vanilla, NO el puerto
`AttributeService`.** El bonus vive en el **ItemStack** (data component vanilla 1.21) con un id de modifier
**estable** (`ResourceLocation`): MC lo aplica solo en MAINHAND y lo **retira al desequipar por construcción**.
Reescribir reemplaza (no acumula). Así el "atributo pegado" del datapack (`dmg_calc` añadía el modifier al
**jugador** por tick y `remove_attributes` lo quitaba; si no corría, se pegaba) es **imposible de reproducir**,
y el puerto `AttributeService` **sigue diferido** (menos superficie, menos riesgo).

**Hallazgos de fidelidad (regla 16):**
1. **Escala de kenjutsu:** las bandas de daño del datapack están a `d.kenjutsu` **400/800/1200/1600/2000**
   (+1..+5), pero el mod **capa las habilidades a nivel 500** desde F1 (`XpCurve`). Con el cap, los umbrales
   crudos dejarían inalcanzables los tiers altos. **Reescalado ÷4 → 100/200/300/400/500** (los 5 tiers
   repartidos por todo el rango); divergencia consciente documentada. Bajo test contra los tiers del datapack.
2. **Kenjutsu ya es `Skill.KENJUTSU`** (ProgressionState, F2) — la ficha sugería añadir `kenjutsuLevel/xp` a
   `JutsuKnowledge`; sería **duplicar** el estado. Se usa el skill existente. (Imprecisión de la ficha, como en F3.)
3. **Penalización de velocidad −0.03** al portar arma (`dmg_calc`), que desaparece con dominio (`kenjutsu ≥ 1600`
   datapack = **≥ 400** escala mod): también va en el `ItemAttributeModifiers` (MOVEMENT_SPEED en MAINHAND),
   reversible por construcción.

**Decisiones técnicas:**
- **Reactivo, no polling:** las armas del inventario se recalculan al **subir kenjutsu** (`SkillLevelChangedEvent`)
  y al **entrar** el jugador (cubre armas obtenidas offline). No hay barrido por tick (a diferencia del datapack,
  que corría `dmg_calc` cada tick). Divergencia menor documentada: un arma dada por `/give` sin subir de nivel
  muestra su daño base hasta el siguiente level-up o relog (el debug command aplica el bonus al entregar).
- **Puro + glue:** `proficiencyBonus(level)` y `hasSpeedPenalty(level)` son puros y testeables; `applyModifiers`
  (escribe el component) y `updateInventory` son glue (necesitan `ItemStack`/`Attributes`, bootstrap de MC).
- **2 armas de ejemplo** (chakra_blade +3, kubikiribocho +8 — valores exactos de `give/weapons/*`); el roster
  completo es F8. Sin modelo de ítem todavía (se ven con textura "missing"): assets por fase.

**Autorrevisión:** ajustado el resolver del jugador a `GameInstance.getServer()` (no existe `DomainEvents.
resolvePlayer`) y el recorrido de inventario a iterar `items` + `offhand` limpio.

- **Validación:** `./gradlew build` multiloader **verde**; **481 tests** verdes (477 + 4 de las bandas de
  proficiencia y la penalización de velocidad). **Pendiente de validación en runtime en ambos loaders** (equipar
  sube el daño, desequipar lo revierte sin residuo tras 50 ciclos; el bonus sube con el nivel de kenjutsu).
- **Resultado:** las armas dan daño reversible por nivel, sin atributo pegado. Siguiente: **DJT-083** (técnicas
  de espada como jutsus de categoría kenjutsu).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-16.)*

## F4 · DJT-083 — Técnicas de espada (jutsus de categoría kenjutsu)

- **Qué:** las técnicas de kenjutsu como `JutsuDefinition` de categoría `kenjutsu` con **requisito de nivel de
  habilidad** (kenjutsu) en vez de afinidad, reutilizando el `JutsuCastPipeline` y las familias de efecto.
  Cierra de paso el TODO de DJT-076 (la puerta `medical ≥ N` de healing).
- **Archivos (nuevos):** `domain/jutsu/SkillRequirement.java`; 5 JSON en `data/dojutsu/jutsu/kenjutsu/`.
- **Archivos (editados):** dominio `CastFailureReason` (+`INSUFFICIENT_SKILL`), `CastContext` (+`skillLevel`
  default 0), `JutsuDefinition` (+`skillRequirement`), `Jutsu` (chequeo tras afinidad); `jutsu/JutsuEntry`
  (codec `skill` estricto), `jutsu/PlayerCastContext` (+`skillLevel` real), `jutsu/JutsuCastPipeline`
  (+outcome + feedback "Requires higher X!"); `healing.json` (+`skill medical 5`); `en_us.json` (+6 claves);
  tests `JutsuTest` (+3, fake ampliado), `JutsuEntryTest` (+3).
- **Motivo:** `[ADD/10 jutsu kenjutsu]`, `[S07]`. Depende de DJT-074, DJT-082.

**Hallazgo de fidelidad (regla 16) — la ficha se equivoca en el "qué":** la ficha decía "una técnica de espada
se castea **con arma equipada** y nivel suficiente; sin arma/nivel falla". **Falso según el datapack:** las
técnicas de kenjutsu son **jutsu items** (`carrot_on_a_stick{JutsuItem:1b, JutsuId:136}`, "Right-Click to use
Kenjutsu") — el ítem que sostienes ES la técnica, no un arma aparte. `dancing_blade_risk/cast` solo comprueba
`d.kenjutsu >= 300` y el cooldown, **sin** chequear arma en mano. El `hold_check`/`dmg_calc` (que sí mira el
arma sostenida) es el **bonus pasivo** de DJT-082, un sistema distinto. Se implementa la puerta real (**solo
nivel de kenjutsu**), no "requiere arma". Cuarta imprecisión de ficha del proyecto (patrón F3).

**Valores auditados (reescalados ÷4 como en DJT-082, mod cap 500 = datapack 2000):** dancing_blade_risk
kenjutsu 300→**75** / sin chakra · assassination_technique 350→**88** / sin chakra · chakra_shock_slash 500→
**125** / 60 chakra · chakra_shockwave_slash 600→**150** / 100 chakra · secret_sword_snowstorm_beheading
1400→**350** / 100 chakra. Todas cd 60t. Efecto: familia `area` con daño (mecánica de multi-hit/dash exacta
simplificada — la refinaría el volcado de contenido; el deliverable es la **puerta de nivel**).

**Decisiones técnicas:**
- **`SkillRequirement` en el dominio** (junto a `AffinityRequirement`): edición aditiva de F1, gate en
  `Jutsu.evaluatePreconditions` **tras** la afinidad (orden chakra→cd→naturaleza→afinidad→**habilidad**). Bajo
  test. `CastContext.skillLevel` con default 0 (un caster sin progresión no cumple ningún req de skill).
- **Cierra el `medical ≥ 20` de healing** (deferido en DJT-076): mismo mecanismo, `medical` 20→**5**. Ya no es
  una desviación temporal.
- **Codec `skill` estricto** (`EnumCodecs.SKILL`): una habilidad desconocida falla el archivo (bajo test).
- Las técnicas se **aprenden y castean** como cualquier jutsu (learner + tecla/click, DJT-075/080) — no hay
  camino especial. Su learner/secuencia y modelos de ítem llegan con el contenido (DJT-086+/F8).

- **Validación:** `./gradlew build` multiloader **verde**; **487 tests** verdes (481 + 6: el gate de kenjutsu en
  dominio, el piloto real dancing_blade_risk, healing con medical, habilidad desconocida rechazada). **Pendiente
  de validación en runtime en ambos loaders.**
- **Resultado:** las técnicas de espada existen como jutsus gateados por nivel de kenjutsu. Siguiente:
  **DJT-084** (Samehada, arma especial con absorción de chakra).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-16.)*

## F4 · DJT-084 — Samehada (absorción de chakra) — cierra EP-KENJUTSU

- **Qué:** la Samehada, espada viva que **absorbe chakra al golpear**, fiel a `[S07]`. Cierra EP-KENJUTSU y,
  con ello, el motor de combate de F4 (EP-ENTITY + EP-JUTSU-ENGINE + EP-KENJUTSU).
- **Archivos (nuevos):** `jutsu/kenjutsu/SamehadaService.java`; test `SamehadaServiceTest`.
- **Archivos (editados):** `registry/ModItems` (+`samehada` + factory); `core/DojutsuLifecycle` (registro del
  hook); `debug/WeaponDebugCommand` (+`samehada`); `en_us.json` (+nombre).
- **Motivo:** `[ADD/10 jutsu kenjutsu "Samehada"]`, `[ADD/03 §2.6]`, `[S07]`. Depende de DJT-082, DJT-030.

**Fidelidad al datapack (auditado `samehada/absorb` + `absorb_ply`, regla 16):**
- Golpear un **mob** con la Samehada → el portador gana **+100 chakra** (fijo).
- Golpear un **jugador** → **drena** hasta 100 de su chakra y lo **transfiere** al portador (roba exactamente lo
  que la víctima pierde; si tiene <100, roba lo que haya).
- En ambos casos el chakra del portador se **clampa a su máximo** (`ChakraService`).
- **Requisito:** kenjutsu 1000 (datapack) → **250** (÷4, escala del mod, misma política que DJT-082/083). Sin el
  nivel o sin la Samehada en mano, el golpe es normal (sin absorción).
- **No cancela el daño:** la Samehada golpea normal (base 6) **y además** roba chakra (evento pasado, no
  consumido).

**Decisiones técnicas:**
- **Hook `EntityEvent.LIVING_HURT`** (Architectury, cross-loader — verificado que existe en 13.0.8): filtra al
  atacante directo (`ServerPlayer`), lee su arma en mano y aplica la absorción. Devuelve `EventResult.pass()`.
- **Puro + glue:** `drainFromPlayer(targetChakra)` = `min(100, max(0, targetChakra))` es puro y testeable; el
  glue lee el `ServerPlayer`/`ItemStack` y sincroniza (bajo test lo puro; el hook en runtime).
- **Puertas únicas:** el chakra solo por `ChakraService` (`consume` exacto del drenaje en la víctima, `restore`
  con clamp en el portador); sync a ambos jugadores.
- La Samehada es un `WeaponItem` (DJT-082): su daño base 6 + la penalización/bonus de kenjutsu van por el
  `ItemAttributeModifiers` reversible; el `weaponType: "samehada"` la identifica para la absorción.

**Autorrevisión:** sin hallazgos. Nota: la absorción usa `getDirectEntity()` (el atacante del melee), no
`getEntity()` — evita que un proyectil con dueño Samehada-portador absorba a distancia (fiel: el datapack usa
`did_hit` melee).

- **Validación:** `./gradlew build` multiloader **verde**; **491 tests** verdes (487 + 4 del drenaje/tope/req).
  **Pendiente de validación en runtime en ambos loaders**.
- **Resultado:** la Samehada roba chakra al golpear. **EP-KENJUTSU completa** (DJT-082/083/084) → **el motor de
  combate de F4 está cerrado**. Solo queda el **contenido** (EP-JUTSU-CONTENT: DJT-085 volcado fuego/rayo, 086+
  el resto). Siguiente: **DJT-085**.
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-16.)*

## F4 · DJT-085 — Volcado Fuego + Rayo (naturalezas piloto) — abre EP-JUTSU-CONTENT

- **Qué:** volcar **todas las técnicas de fuego y rayo** del datapack a JSON, validando **RA-1** (que el patrón
  data-driven escala). Sin código nuevo — solo datos e instancias de las familias de DJT-076. **24 jutsus**
  totales cargados (fuego 7, rayo 8, otros 9).
- **Archivos (nuevos):** 10 JSON — `jutsu/fire/{fire_transport, fire_dragon_flame_bullet,
  exploding_dragon_strike, great_fire_annihilation}.json`, `jutsu/lightning/{lightning_instantaneous_body,
  lightning_net, tiger_scissors, lightning_cutter, kirin, drilling_hand_of_sage_lightning}.json`.
- **Archivos (editados):** test `JutsuEntryTest` (+4: valores auditados de fuego/rayo, cap de kirin/drilling,
  primed_strike diferido). El `en_us.json` ya tenía los nombres (DJT-075).
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[ADD/08 RA-1]`, `[S06]`. Depende de DJT-076, DJT-073.

**Valores auditados (chakra / afinidad `d.aff_<nat>`), uno a uno en los `cast.mcfunction`:**
- **Fuego:** fire_transport 80/60 · fire_dragon_flame_bullet 100/100 · exploding_dragon_strike 150/140 ·
  great_fire_annihilation 180/200. (+ los ya volcados: fire_bullet 60/30, great_fireball 140/170, fireproof 20/50.)
- **Rayo:** lightning_instantaneous_body 80/60 · lightning_net 80/80 · tiger_scissors 100/100 · lightning_cutter
  200/200 · kirin 300/**600** · drilling_hand_of_sage_lightning 400/**800**. (+ lightning_bolt 60/30, chidori 100/120.)

**Hallazgos y decisiones (regla 16):**
1. **La afinidad usa las mismas bandas 0-500 que el mod** (verificado en `predicates/natures/leveling/lvl_req/`:
   `d.aff_earth` 0-10, 11-20, …, 500 — idénticas a `XpCurve`). Por eso las afinidades se portan **crudas** (no
   ÷4 como kenjutsu): coherente con lo validado (Uchiha aff 50 no castea great_fireball a 170). **kirin (600) y
   drilling (800) exceden el cap 500 del mod → capados a 500** (jutsus de máxima afinidad; divergencia mínima
   documentada, solo afecta a estos dos, imposibles de otro modo). Nota: kenjutsu SÍ se reescala ÷4 porque su
   escala real es 0-2000 (bandas de daño/req 400-2000); la afinidad es 0-500. Escalas distintas, ambas fieles.
2. **`primed_strike` (golpe cargado) reafirmado:** lightning_cutter y drilling_hand son cargas de golpe como
   chidori → familia `primed_strike`, **aún no implementada** (se castean con `EFFECT_UNAVAILABLE` sin coste).
   Se implementará en un ticket propio o con el hook de melee.
3. **`fire_cloak` / `lightning_cloak` NO se portan:** son **modos de empoderamiento** (chakra cloak), no jutsus
   de cast-y-efecto → pertenecen a **F6 (empowerment)**. Están en las secuencias del learner (últimos de cada
   elemento): al llegar a ellos, el learner avisa "todavía no se puede aprender" (`CONTENT_PENDING`) — el
   comportamiento incremental correcto.
4. **Cooldowns:** los localizables se portaron exactos (fdfb 100, eds 400, gfa 200, lightning_net 800, tiger
   200, kirin 1200); los de teleport/cutter/drilling (set en subfunciones no localizadas) se infirieron por
   tier (100/400/600) — anotado.

**Mapeo a familias** (DJT-076, sin clases nuevas): proyectil (los bullets/dragon de fuego, con aura de fuego),
teleport (los "instantaneous body"), área (lightning_net/tiger_scissors/kirin, con efectos de poción),
primed_strike (los melee-charge, diferido). **RA-1 validado:** 10 técnicas nuevas cubiertas **solo con datos**,
sin tocar el motor.

- **Validación:** `./gradlew build` multiloader **verde**; **495 tests** verdes (491 + 4). **Pendiente de
  validación en runtime en ambos loaders** (aprender y castear una muestra de fuego y rayo).
- **Resultado:** el catálogo de fuego y rayo está volcado; el patrón escala sin tocar código. Siguiente:
  **DJT-086+** (el resto de naturalezas — agua, tierra, viento, yin, yang, taijutsu, KG, jutsu de clan).

**Andamiaje añadido tras DJT-085 (hueco de pruebas detectado por el usuario):** no existía comando para subir
la **afinidad** (solo se lograba casteando, +1/cast — inviable para probar great_fireball 170 o kirin 500). Se
añadió `/dojutsunatures aff <nat> <0-500>`, que fija el nivel por la puerta única `NatureService.setAffinityLevel`
(la del onboarding); rechaza `yin_yang` (afinidad derivada). La afinidad no es observable → no cruza la red (el
server es autoridad; lo leen `get` y el casteo). Temporal, se retira con la GUI de progresión de afinidades.
También se añadió `/dojutsuchakra setmax <n>`: `restore`/`full` clampan al máximo (base 100), insuficiente para
los jutsus caros (great_fire_annihilation 180, kirin 300, drilling 400); `setmax` sube el tope por la puerta
`ChakraService.setMax` (la del join de clan, `fill=true`) y sincroniza (el chakra sí es observable). Temporal.

## F4 · DJT-085b — Assets de jutsus y armas (texturas/modelos) — porte del resource pack

- **Qué:** portar las texturas y modelos del `resource pack` del datapack para que los **24 ítems de jutsu** y
  las **3 armas** dejen de verse con textura "missing" (violeta). Ticket de assets dedicado (fuera del backlog
  de diseño), acordado con el usuario antes de DJT-086.
- **Archivos (nuevos):** `items/JutsuModelData.java` (mapa presentación jutsuId→CustomModelData) + test;
  **assets** — 24 texturas `assets/dojutsu/textures/item/jutsu/*.png` + 24 modelos `models/item/jutsu/*.json` +
  modelo base `models/item/jutsu.json` (overrides); 3 texturas `textures/item/weapon/*.png` + 3 modelos de arma.
- **Archivos (editados):** `items/JutsuItem.java` (`createStack` fija `CUSTOM_MODEL_DATA`).
- **Motivo:** `[S06]`, handoff F3 ("assets por fase"). El resource pack tenía los assets como overrides sobre
  `carrot_on_a_stick`/`iron_sword` vía `CustomModelData`; el mod usa ítems reales.

**Decisión de mecanismo (consultada implícitamente en la elección de enfoque): `custom_model_data` vanilla, sin
código de cliente.** El ítem `dojutsu:jutsu` es uno solo; su modelo se elige por el data component
`minecraft:custom_model_data` (predicado **vanilla** de 1.21) que `createStack` fija — el modelo base mapea cada
número a su modelo. **Cero código de cliente por loader** (funciona idéntico en NeoForge y Fabric por datos).
Las armas son **ítems propios** → cada una su modelo (trivial). Se reutilizan los **CustomModelData auténticos
del datapack** (extraídos de `give/jutsu/*` — fire_bullet 356, great_fireball 301...) para fidelidad.

**Separación presentación/gameplay:** el número de modelo NO va en el JSON de la técnica (coste/cd/efecto) sino
en `JutsuModelData` (Java) — separa el "qué hace" del "cómo se ve". Un jutsu sin entrada usa el modelo por
defecto (pergamino genérico).

**Autorrevisión — 1 bug corregido:** la resolución de overrides de `custom_model_data` en MC toma **el último
de la lista cuyo valor ≤ el del ítem**, así que deben ir **ordenados ascendente**. La primera versión los
generó en orden de inserción (301, 356, 314...) → fire_bullet (356) habría mostrado la textura de otro jutsu.
Regenerado ordenado; el test verifica **(1)** que el mapa y el modelo base declaran los mismos CMD y **(2)** que
el modelo base va ascendente (para que el bug no reaparezca).

**Alcance:** jutsus (24) + armas (3). **El learner queda como seguimiento**: su textura es **por elemento**
(~23 variantes: 7 naturalezas + 16 KG) y requiere la misma técnica de override keyed por `LearnerComponent`;
se porta en un ticket propio o con los ítems de F8. Sigue con textura "missing" por ahora.

- **Validación:** `./gradlew build` multiloader **verde**; **498 tests** verdes (495 + 3: números auténticos,
  default, sincronía mapa↔modelo base + orden ascendente). **Pendiente de validación en runtime en ambos
  loaders** (los ítems de fuego/rayo/kenjutsu y las armas muestran su textura real).
- **Resultado:** los ítems de combate tienen textura; el porte de assets restante (learner, ojos, máscaras,
  bijuu...) sigue el plan "por fase". Siguiente: **DJT-086+** (el resto de naturalezas en JSON).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-17. Reportó bugs menores en armas
  —los deja así— y pidió texturas de learner + efectos de los jutsus de rayo sin efecto → DJT-085c/d.)*

## F4 · DJT-085c — Texturas del Skill Learner (por elemento)

- **Qué:** portar las texturas del learner (una por elemento) — seguía viéndose como carrot_on_a_stick. Mismo
  mecanismo que DJT-085b (`custom_model_data` vanilla), keyed por `LearnerComponent.element`.
- **Archivos (nuevos):** `items/LearnerModelData.java` (elemento→CMD 1000-1023, auténticos del datapack) + test;
  **assets** — 24 texturas `textures/item/learner/*.png` + 24 modelos + modelo base `models/item/learner.json`
  (overrides ascendentes).
- **Archivos (editados):** `natures/LearnerService.createLearner` (fija `CUSTOM_MODEL_DATA` por elemento).
- **Resultado:** el learner de cada elemento muestra su textura real.

## F4 · DJT-085d — Familia de efecto `primed_strike` (golpe cargado del rayo)

- **Qué:** implementar la familia que quedó **diferida** en DJT-076/085 — los jutsus de rayo lightning_bolt,
  chidori, lightning_cutter y drilling_hand_of_sage_lightning no tenían efecto (`EFFECT_UNAVAILABLE`). Ahora
  **arman** el golpe al castear y **el siguiente golpe cuerpo a cuerpo lo descarga** (rayo visual + daño).
- **Archivos (nuevos):** `jutsu/effect/PrimedStrikeEffect.java` (arma el golpe), `jutsu/effect/
  PrimedStrikeManager.java` (estado transitorio + hook `LIVING_HURT` que descarga); test `PrimedStrikeTest`.
- **Archivos (editados):** `jutsu/effect/JutsuEffects` (registra `primed_strike`); `core/DojutsuLifecycle`
  (registro del gestor + `forget` al desconectar); los 4 JSON de rayo (+`damage` en `effectParams`);
  `en_us.json` (+`primed`); `JutsuEntryTest` (nombre de test actualizado).
- **Motivo:** `[S06]` (`lightning_bolt/hit_effect`, `chidori/ready`), petición del usuario. Depende de DJT-074/076.

**Fidelidad al datapack (auditado `lightning_bolt/hit_effect` + `hit_effects`):** el cast arma (`d.lb_ready`,
ventana ~30t); el golpe conecta (`hit_check` a ≤5 bloques) → `summon lightning_bolt` sobre el objetivo + daño +
cooldown; expirar la ventana = "Jutsu cancelled". Implementado: `PrimedStrikeEffect.apply` arma
(`PrimedStrikeManager.arm`, ventana `primingTicks`) y muestra "Attack something to use Jutsu!"; el hook
`LIVING_HURT` descarga sobre el objetivo golpeado un **rayo visual** (`LightningBolt.setVisualOnly`) + el `damage`
del JSON (lightning_bolt 6, chidori 10, lightning_cutter 12, drilling 14); un golpe, una descarga; expiración
perezosa.

**Divergencia documentada:** el datapack consume el chakra **al golpear**; aquí el pipeline lo consume **al
castear** (armar) — armar y fallar el golpe gasta el chakra. Coherente con el "consumir en cast" del pipeline;
divergencia menor. La expiración es silenciosa (sin el "Jutsu cancelled" del datapack, que exigiría un tick).

**Decisiones técnicas:** estado transitorio (mapa por UUID, `forget` al desconectar — patrón `MenuActionHandler`/
Samehada); hook `LIVING_HURT` independiente del de Samehada (Architectury permite varios listeners); caster IA
diferido (solo jugadores arman hoy); `damage` vía `indirectMagic` con el atacante como dueño (no daño de
entorno). Puro y testeable: `Primed.isLiveAt` y `Params.parse`.

- **Validación:** `./gradlew build` multiloader **verde**; **503 tests** verdes (498 + 5: ventana del golpe,
  params de los 4 pilotos, defaults, sincronía del modelo base del learner). **Pendiente de validación en
  runtime en ambos loaders** (learner con textura; castear chidori/lightning_bolt → "Attack something" → golpear
  → rayo + daño). Con esto **la familia `primed_strike` deja de estar diferida**: EP-JUTSU-CONTENT solo espera el
  resto de naturalezas. Siguiente: **DJT-086+**.
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-17: learner con textura por
  elemento; chidori/lightning_bolt/etc. arman y descargan al golpear.)*

## F4 · DJT-086 — Volcado Agua (naturaleza)

- **Qué:** volcar las **7 técnicas de agua** casteables (un ticket por naturaleza, según la ficha), con
  aprendizaje por el learner y texturas. Segundo lote de EP-JUTSU-CONTENT tras Fuego+Rayo.
- **Archivos (nuevos):** 7 JSON `jutsu/water/*.json` + `learner_sequences/water.json` + 7 texturas/modelos de
  jutsu (`custom_model_data`); test en `JutsuEntryTest`.
- **Archivos (editados):** `items/JutsuModelData` (+7 CMD de agua); modelo base `models/item/jutsu.json`
  (regenerado, 31 overrides ordenados); `en_us.json` (+8 nombres); `JutsuModelDataTest` (array ampliado).
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`. Depende de DJT-076/085.

**Valores auditados (chakra / afinidad `d.aff_water`, uno a uno en los `cast.mcfunction`):** water_prison 30/30 ·
water_puddle 30/40 · breathing_underwater 20/50 · water_instantaneous_body 80/60 · hidden_mist 60/80 ·
rising_water_slicer 100/100 · water_severing_wave 140/160. CMD auténticos (310-313, 348, 349, 483).

**Mapeo a familias** (sin código nuevo — RA-1 sigue validado): water_prison → área (slowness), water_puddle →
estructura (bloque water), breathing_underwater → buff (water_breathing 60 s), water_instantaneous_body →
teleport, hidden_mist → área (blindness), rising_water_slicer/water_severing_wave → proyectil (prismarine_shard).

**Diferido:** `water_cloak` es un **modo de empoderamiento** (chakra cloak) → **F6**, como fire_cloak/
lightning_cloak/earth_cloak/wind_cloak. Está en la secuencia del learner (último): el learner avisa
`CONTENT_PENDING` al llegar (incremental correcto).

- **Validación:** `./gradlew build` multiloader **verde**; **504 tests** verdes (503 + 1). **Pendiente de
  validación en runtime en ambos loaders** (aprender y castear una muestra de agua; texturas). **31 jutsus**
  totales. Siguiente: **DJT-087** (Tierra) / **DJT-088** (Viento), mismo patrón.
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-17.)*

## F4 · DJT-087 — Volcado Tierra (naturaleza)

- **Qué:** volcar las **6 técnicas de tierra** nuevas (earth_wall ya estaba desde DJT-076) + secuencia learner +
  texturas. Tercer lote de EP-JUTSU-CONTENT.
- **Archivos (nuevos):** 6 JSON `jutsu/earth/*.json` + `learner_sequences/earth.json` + 6 texturas/modelos;
  test en `JutsuEntryTest`.
- **Archivos (editados):** `items/JutsuModelData` (+6 CMD); modelo base (37 overrides, sin CMD duplicados
  —verificado en el script—); `en_us.json` (+7); `JutsuModelDataTest` (array).
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`. Depende de DJT-076/085/086.

**Valores auditados (chakra / afinidad `d.aff_earth`):** earth_prison 30/30 · rock_gun 60/30 ·
earth_instantaneous_body 80/60 · earth_golem 100/100 · earth_dragon_blast 120/150 · tunnelling 160/180.
CMD auténticos (306, 308, 309, 352, 353, 355; earth_wall 337 ya en el mapa).

**Familias:** earth_prison → área (slowness 5); rock_gun/earth_dragon_blast → proyectil (cobblestone, con
gravedad); earth_instantaneous_body/tunnelling → teleport (tunnelling con rango mayor); earth_wall → estructura
(ya existía).

**Divergencia documentada:** `earth_golem` **invoca una entidad golem** en el datapack → eso es el módulo
**Summoning (F9)**. Se mapea a `structure` (muro de piedra 3×3 defensivo) como aproximación **castable**, para
que la secuencia del learner fluya hasta tunnelling (si no tuviera JSON, el learner se atascaría en él con
`CONTENT_PENDING`, bloqueando earth_dragon_blast y tunnelling). El golem animado real llega con F9. `earth_cloak`
→ F6 (empowerment), como los otros cloaks.

- **Validación:** `./gradlew build` multiloader **verde**; **505 tests** verdes (504 + 1). **Pendiente de
  validación en runtime en ambos loaders**. **37 jutsus** totales. Siguiente: **DJT-088** (Viento).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-17.)*

## F4 · DJT-088 — Volcado Viento (naturaleza) — cierra las 5 naturalezas básicas

- **Qué:** volcar las **9 técnicas de viento** nuevas (vacuum_wave ya estaba desde DJT-076) + secuencia learner +
  texturas. Cuarto lote; con él quedan **completas las 5 naturalezas básicas** (fuego/rayo/agua/tierra/viento).
- **Archivos (nuevos):** 9 JSON `jutsu/wind/*.json` + `learner_sequences/wind.json` + 9 texturas/modelos; test.
- **Archivos (editados):** `items/JutsuModelData` (+9 CMD); modelo base (46 overrides, sin duplicados —
  verificado); `en_us.json` (+9); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`. Depende de DJT-076/085/086/087.

**Valores auditados (chakra / afinidad `d.aff_wind`):** propelling_winds 30/30 · wind_torpedo 60/50 ·
wind_instantaneous_body 80/60 · drilling_air_bullet 100/100 · rasengan 100/150 · big_ball_rasengan 200/200 ·
rasenshuriken 300/**600→500** (capado como kirin/drilling) · wind_mode 100/120 · wind_cloak 150/250.

**Familias:** propelling_winds → buff (jump_boost + slow_falling); wind_torpedo/drilling_air_bullet → proyectil;
wind_instantaneous_body → teleport; **rasengan/big_ball_rasengan → `primed_strike`** (la esfera se estampa en el
enemigo: armar + golpear, como chidori); rasenshuriken → proyectil (con radio, nether_star); vacuum_wave → área
(ya existía).

**Divergencia documentada — dos modos en medio de la secuencia:** `wind_mode` (#6) y `wind_cloak` (#9) van
**antes** de rasengan/rasenshuriken en la secuencia del learner. Son **modos de empoderamiento** (→ F6), pero si
no tuvieran JSON el learner se **atascaría** en ellos (`CONTENT_PENDING`) y **bloquearía** rasengan/rasenshuriken.
Se mapean a `buff` (empoderamiento temporal aproximado: wind_mode = speed+jump, wind_cloak = speed 2+resistance)
para que la secuencia fluya; el toggle real llega con F6. Misma solución que earth_golem (mapear a familia
castable, versión real diferida). Los cloaks que van **al final** de una secuencia (fire/water/earth) sí se
difieren sin JSON.

- **Validación:** `./gradlew build` multiloader **verde**; **507 tests** verdes (505 + 2: valores de viento,
  rasengan primed_strike). **46 jutsus** totales;
  **5 naturalezas básicas completas**. Siguiente: **DJT-089** (Yin + Yang).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-089 — Volcado Yin/Yang (jutsus del Sexto Camino)

- **Qué:** volcar las técnicas de **yin-yang** (Sexto Camino) que sí son learnable + secuencia learner + texturas.
- **Hallazgo (regla 16):** en el datapack los learners de **yin** y **yang por separado eran `placeholder`**
  (no enseñan nada). El contenido learnable está en la secuencia **combinada `yin_yang`** (`learn_yinyang`):
  truth_seeking_scorched_earth, sword_of_nunoboko, six_paths_cross_lantern, creation_of_all_things,
  creation_of_all_things_split.
- **Archivos (nuevos):** 4 JSON `jutsu/yin_yang/*.json` + `learner_sequences/yin_yang.json` + 3 texturas/modelos;
  tests.
- **Archivos (editados):** `items/JutsuModelData` (+3 CMD); modelo base (49 overrides, sin duplicados —
  verificado); `en_us.json` (+4); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`. Depende de DJT-088.

**Valores auditados (chakra / `aff_yinyang` del datapack):** truth_seeking_scorched_earth 900/800 ·
sword_of_nunoboko 200/1000 · six_paths_cross_lantern 1200/1000 · creation_of_all_things 4000/2000 ·
creation_of_all_things_split 6000/2000.

**Divergencia documentada — afinidad yin_yang capada a 500:** `aff_yinyang` es **derivada** en el mod
(`(yin+yang)/2`, `NatureProfile.affinity`), y como yin/yang capan a 500 el máximo derivable es **500**. Los
requisitos del datapack (800-2000) son **inalcanzables** → se capan todos a **500** (misma decisión que
kirin/drilling/rasenshuriken). El **coste de chakra** (200-4000, sin tocar) preserva la diferenciación de tier
(los más caros exigen `/dojutsuchakra setmax` alto). Requieren la naturaleza `yin_yang` (grant) **y** yin+yang
maxeadas.

**Familias (fieles a lo que hace cada cast):** truth_seeking_scorched_earth → **projectile** (bola busca-verdad
que vuela, `tp @s`+daño); sword_of_nunoboko → **primed_strike** (espada de creación, `instant_damage` al golpear;
usa modelo 3D de arma en el datapack → **sin textura plana, sin CMD**, item con textura por defecto);
six_paths_cross_lantern → **area** (explosión AoE, tnt+armor_stands); creation_of_all_things → **heal masivo**
(`full_heals` a sí mismo + aliados ≤8; regeneración + absorción en área).

**Divergencia documentada — `creation_of_all_things_split` diferido a F7:** su cast **no es combate**: divide el
chakra del **Diez Colas en las 9 bestias con cola** (`give/tailed_beast/chakra/1..9_tails`, mecánica jinchuriki).
Pertenece al sistema de bestias con cola (**F7**), no a F4. Es el **#5/último** de la secuencia → diferirlo (sin
JSON) no bloquea nada (mismo patrón que los cloaks finales). La secuencia yin_yang del mod tiene **4** entradas.

- **Validación:** `./gradlew build` multiloader **verde**; **509 tests** verdes (507 + 2: valores yin_yang,
  creation_of_all_things=heal / sword_of_nunoboko=primed_strike). **50 jutsus** totales. Siguiente:
  **DJT-090** (Taijutsu).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-090 — Volcado Taijutsu (técnicas de skill puro)

- **Qué:** volcar las técnicas de **taijutsu** gateadas solo por el **skill de taijutsu** (grupo `taij_req_N`) +
  auto-desbloqueo + texturas.
- **Hallazgo (regla 16):** **no existe learner de taijutsu** — el learner solo cubre naturalezas. Los jutsus de
  taijutsu se dan por **hitos de skill** (`relearn_taijutsu`/`unlocks`), no por item learner. Dos grupos:
  (a) `taij_req_1..4` gateados por `d.taijutsu` 100/150/200/250; (b) **Ocho Puertas** (`eg_req_N`) gateados por
  `d.taijutsu` alto **Y por tener la puerta abierta** (`eight_gates/stage_N_8`).
- **Archivos (nuevos):** 4 JSON `jutsu/taijutsu/*.json` + 4 texturas/modelos; test.
- **Archivos (editados):** `unlocks/progression.json` (+4 hitos taijutsu); `items/JutsuModelData` (+4 CMD);
  modelo base (53 overrides, sin duplicados — verificado); `en_us.json` (+4); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`. Depende de DJT-089.

**Valores auditados (chakra / `d.taijutsu` datapack → /4 mod):** chakra_enhanced_strength 40 / 100→**25** ·
heavenly_foot_of_pain 80 / 150→**38** · crimson_drizzle 100 / 200→**50** · cherry_blossom_impact 200 / 250→**63**.
El skill de taijutsu se **reescala /4** (datapack 0-2000 → mod 0-500), **misma convención que kenjutsu**.

**Familias (fieles al cast):** chakra_enhanced_strength → **primed_strike** (golpe potenciado, `instant_damage`+crit);
heavenly_foot_of_pain → **primed_strike** (patada de hachazo, lunge+daño); crimson_drizzle → **area** (explosión
tnt); cherry_blossom_impact → **area** (impacto mayor, 3× tnt).

**Desbloqueo (sin learner):** como kenjutsu/fuinjutsu, se añaden **hitos en `progression.json`**
(`taijutsu_N_<id>`). A diferencia de los de kenjutsu (provisionales, 5-40), los de taijutsu usan el **valor
auditado** (25/38/50/63): en el datapack el umbral de **casteo == umbral de desbloqueo** (`d.taijutsu` N), así que
alinear ambos es más fiel. `UnlockService` aún solo registra el hito (la **entrega del item es `TODO F4`**, común a
todos los skills); el casteo se prueba con `/dojutsujutsu cast`, que sí valida el skill.

**Divergencia documentada — Ocho Puertas diferidas a F6:** front_lotus, morning_peacock, daytime_tiger,
evening_elephant y night_guy exigen tener la **puerta abierta** para castear (`eight_gates/stage_N_8`). Eso es el
**subsistema de las Ocho Puertas** (apertura de puertas, autodaño, buffs escalados) que el mod **no tiene** → se
difieren a **F6** (empoderamientos), igual que los modes/cloaks. (`reverse_four_symbols_sealing` no es taijutsu:
es un desbloqueo de **fuinjutsu**.)

- **Validación:** `./gradlew build` multiloader **verde**; **510 tests** verdes (509 + 1: valores de taijutsu).
  **54 jutsus** totales. Siguiente: **DJT-091** (Kekkei Genkai / jutsu de clan).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-091 — Contrato de jutsu para KG (afinidad múltiple + gate de posesión) — *infraestructura*

- **Qué:** extender el contrato de técnica para poder volcar jutsus de **Kekkei Genkai**. **No vuelca jutsus**
  (eso es DJT-092+, una naturaleza KG por ticket); habilita el esquema que necesitan.
- **Hallazgo (regla 16) que forzó este ticket:** los jutsus KG del datapack **no** gatean por una "afinidad
  KG" (no existe). Gatean por las **afinidades de sus 2-3 naturalezas básicas componentes** (Madera =
  `aff_earth` **Y** `aff_water`; Cristal = earth+water+yang) **más** poseer el KG (`check_kekkei_genkai`). El
  `JutsuDefinition` solo admitía **una** `AffinityRequirement` y **ningún** gate de KG → bloqueaba todo el
  volcado KG. (Decisión de enfoque aprobada por el usuario: *extender el contrato, fiel*.)
- **Archivos (nuevos):** `domain/jutsu/KekkeiGenkaiRequirement.java` (record: id de KG, puerta de posesión).
- **Archivos (editados):**
  - `domain/jutsu/JutsuDefinition`: `Optional<AffinityRequirement>` → **`List<AffinityRequirement>
    affinityRequirements`** (todas obligatorias) + **`Optional<KekkeiGenkaiRequirement>`**. Constructor de
    conveniencia 8-arg (una afinidad `Optional`, sin KG) que delega al canónico → **cero churn** en call sites y
    tests previos. Accesor `affinityRequirement()` = la primera (feedback/XP).
  - `domain/jutsu/Jutsu.evaluatePreconditions`: nuevo orden **chakra → cd → posesión KG → posesión naturaleza(s)
    → nivel afinidad(es) → skill**; itera **todas** las afinidades.
  - `domain/jutsu/CastContext`: `default boolean hasKekkeiGenkai(id)`; `CastFailureReason.MISSING_KEKKEI_GENKAI`.
  - `jutsu/PlayerCastContext.hasKekkeiGenkai` → `data.natures().has(KekkeiGenkai)` (ya existía en `NatureProfile`).
  - `jutsu/JutsuEntry`: codec de afinidad **objeto-o-array** (`Either`, retrocompat: un objeto suelto sigue
    decodificando; array = varias) + campo `kekkeiGenkai` (`EnumCodecs.KEKKEI_GENKAI`).
  - `jutsu/JutsuCastPipeline`: `CastOutcome.MISSING_KEKKEI_GENKAI` + feedback (mensaje de KG; y con afinidad
    múltiple reporta la **naturaleza deficiente concreta**, no siempre la primera).
  - `en_us.json`: `jutsu.dojutsu.missing_kekkei_genkai` = "Lack required Kekkei Genkai."
- **Motivo:** `[06 §Plantilla-Jutsu]`, regla 16. Extiende el mecanismo de requisitos como ya creció con
  `SkillRequirement` (DJT-083) — no es rediseño, es más contrato data-driven (RA-1).

**Semántica fiel:** el cast de Madera ejecuta `check_kekkei_genkai` **y** comprueba las dos afinidades → ambos
gates son del datapack. La posesión de KG en el cast es defensa en profundidad además del gate del learner.

**Nota para DJT-092 (Madera):** la **XP de afinidad** (`JutsuXpHandler`) usa hoy la primera afinidad
(`affinityRequirement()`), así que un jutsu KG daría XP solo a `earth`. Verificar en DJT-092 qué naturaleza(s)
sube el datapack al castear madera y, si procede, iterar todas. No afecta a ningún jutsu actual (ninguno es
multi-afinidad todavía).

- **Autorrevisión:** retrocompat verificada por test (objeto suelto → 1 requisito; array → varios; sin campo →
  lista vacía). Orden de puertas testeado (KG antes que afinidad). Sin cambios en jutsus existentes.
- **Validación:** `./gradlew build` multiloader **verde**; **520 tests** verdes (510 + 10: 6 de precondiciones
  KG, 4 de codec). **54 jutsus** (sin volcado nuevo). Siguiente: **DJT-092** (volcado Madera/Mokuton, primer KG).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-092 — Volcado Madera / Mokuton (primer Kekkei Genkai)

- **Qué:** volcar las **8 técnicas de Madera** usando el contrato KG de DJT-091 (primer KG real) + secuencia
  learner + texturas + **XP multi-naturaleza**.
- **Archivos (nuevos):** 8 JSON `jutsu/wood/*.json` + `learner_sequences/wood.json` + 8 texturas/modelos; tests.
- **Archivos (editados):** `jutsu/JutsuXpHandler` (→ **multi-naturaleza**: `affinityNaturesOf`); `items/JutsuModelData`
  (+8 CMD); modelo base (61 overrides, sin duplicados — verificado); `en_us.json` (+8); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`, DJT-091. Primer consumidor del gate KG.

**Valores auditados (chakra / `aff_earth`==`aff_water` del datapack):** tree_bind_flourishing_burial 60/100 ·
great_spear_tree 100/120 · great_forest 120/130 · wood_dome 140/160 · spontaneous_tree_summoning 300/250 ·
four_pillar_prison 400/350 · four_pillar_house 800/400 · nativity_of_a_world_of_trees 1000/**800→500**. Cada uno
gatea por **poseer `wood`** (`check_kekkei_genkai`) **Y** las dos afinidades componentes (earth **y** water,
mismo nivel, raw; solo nativity capa a 500 como kirin/rasenshuriken). `"affinity"` va como **array** de dos.

**XP multi-naturaleza (regla 16):** el datapack hace al castear Madera `add d.earth_xp 1` **Y** `add d.water_xp 1`.
`JutsuXpHandler` pasó de resolver **una** naturaleza a `affinityNaturesOf` (itera **todas** las afinidades y da +1
a cada una) → castear Madera sube earth y water. Cierra la nota pendiente de DJT-091. (Los jutsus de una sola
afinidad no cambian: `affinityNatureOf` sigue devolviendo la primera.)

**Familias (fieles al cast — Mokuton construye madera):** casi todos **structure** (`oak_log`/`oak_leaves`, tamaños
según el jutsu: great_spear_tree = viga 1×1×5; wood_dome/prison/house = cajas; great_forest/nativity = follaje);
tree_bind_flourishing_burial → **area** (raíces: slowness+mining_fatigue, `effect give` del datapack).
`earth_golem`/summons reales de árbol con entidad (armor_stand del datapack) siguen siendo **F9**; aquí se
aproximan con structure, fiel al `setblock`/`place` dominante del cast.

- **Validación:** `./gradlew build` multiloader **verde**; **522 tests** verdes (520 + 2: valores de Madera con
  contrato KG, XP multi-naturaleza). **Pendiente de validación en runtime en ambos loaders**. **62 jutsus**
  totales. Siguiente: **DJT-093** (siguiente KG: Hielo, water+wind).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-093 — Volcado Hielo (KG water+wind)

- **Qué:** volcar las **5 técnicas de Hielo** con el contrato KG (DJT-091) + secuencia learner + texturas.
- **Archivos (nuevos):** 5 JSON `jutsu/ice/*.json` + `learner_sequences/ice.json` + 5 texturas/modelos; test.
- **Archivos (editados):** `items/JutsuModelData` (+5 CMD); modelo base (66 overrides, sin duplicados —
  verificado); `en_us.json` (+5); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`, DJT-091/092. Segundo KG.

**Valores auditados (chakra / `aff_water`==`aff_wind`):** frozen_waste 80/60 · blizzard 120/80 · ice_golem 100/100
· ice_spear 100/120 · ice_rock_dome 140/160. KG `ice` (componentes **wind+water**, confirmado con la def del KG);
gate `check_kekkei_genkai` + ambas afinidades (raw, todas ≤500). XP a water y wind (multi-naturaleza, DJT-092).

**Familias (fieles al cast):** frozen_waste/blizzard → **area** (congelación: slowness ± blindness);
ice_spear/ice_rock_dome → **structure** (`packed_ice`: viga 1×1×5 / cúpula); **ice_golem → structure**
(`snow_block` 3×3×2). Divergencia: el cast del datapack hace `summon snow_golem` (entidad vanilla), pero **no hay
familia summon** → se aproxima con structure, igual que `earth_golem`; el summon real de entidad es **F9**.

- **Validación:** `./gradlew build` multiloader **verde**; **523 tests** verdes (522 + 1: valores de Hielo con
  contrato KG). **Pendiente de validación en runtime en ambos loaders**. **67 jutsus** totales. Siguiente:
  **DJT-094** (Lava, earth+fire).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-094 — Volcado Lava (KG earth+fire)

- **Qué:** volcar las **3 técnicas de Lava** con el contrato KG (DJT-091) + secuencia learner + texturas.
- **Archivos (nuevos):** 3 JSON `jutsu/lava/*.json` + `learner_sequences/lava.json` + 3 texturas/modelos; test.
- **Archivos (editados):** `items/JutsuModelData` (+3 CMD); modelo base (69 overrides, sin duplicados —
  verificado); `en_us.json` (+3); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`, DJT-091. Tercer KG.

**Valores auditados (chakra / `aff_earth`==`aff_fire`):** lava_snake_bullet 180/150 · raining_debris 200/200 ·
intense_flow 400/300. KG `lava` (componentes **fire+earth**, confirmado); gate `check_kekkei_genkai` + ambas
afinidades (raw, todas ≤500). XP a earth y fire (multi-naturaleza).

**Familias (fieles al cast):** lava_snake_bullet → **projectile** (`summon arrow` del datapack; bala de lava,
`magma_cream`); raining_debris/intense_flow → **area** (lluvia/flujo de lava: daño + slowness). Nota: MC no tiene
efecto "fuego" como MobEffect, así que el daño representa el calor (igual que las técnicas de fuego).

- **Validación:** `./gradlew build` multiloader **verde**; **524 tests** verdes (523 + 1: valores de Lava con
  contrato KG). **Pendiente de validación en runtime en ambos loaders**. **70 jutsus** totales. Siguiente:
  **DJT-095** (Cristal, earth+water+yang — primer KG de **tres** afinidades).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-095 — Volcado Cristal (KG earth+water+yang, primer KG de tres afinidades)

- **Qué:** volcar las **4 técnicas de Cristal** con el contrato KG (DJT-091) + secuencia learner + texturas. Primer
  KG de **tres** naturalezas componentes — valida que el array de afinidad aguanta >2 sin tocar el contrato.
- **Archivos (nuevos):** 4 JSON `jutsu/crystal/*.json` + `learner_sequences/crystal.json` + 4 texturas/modelos;
  test.
- **Archivos (editados):** `items/JutsuModelData` (+4 CMD); modelo base (73 overrides, sin duplicados —
  verificado); `en_us.json` (+4); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`, DJT-091. Cuarto KG.

**Valores auditados (chakra / `aff_earth`==`aff_water`==`aff_yang`):** crystal_wall 60/50 · crystal_needles 120/80
· jade_crystal_prison 150/120 · the_gods_crossing 150/160. KG `crystal` (componentes **earth+water+yang**,
confirmado); gate `check_kekkei_genkai` + las **tres** afinidades (raw, ≤500). XP a earth, water y yang.

**Familias (fieles al cast):** crystal_wall → **structure** (`amethyst_block`, muro 7×5, del datapack con 77
setblocks); jade_crystal_prison → **structure** (caja de cristal); crystal_needles → **projectile**
(`amethyst_shard`); the_gods_crossing → **area** (cristalización AoE: daño + slowness).

- **Validación:** `./gradlew build` multiloader **verde**; **525 tests** verdes (524 + 1: valores de Cristal con
  **tres** afinidades). **Pendiente de validación en runtime en ambos loaders**. **74 jutsus** totales. Siguiente:
  **DJT-096** (Tormenta/Storm, lightning+water).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-096 — Volcado Tormenta / Storm (KG lightning+water)

- **Qué:** volcar las **3 técnicas de Tormenta** con el contrato KG (DJT-091) + secuencia learner + texturas.
- **Archivos (nuevos):** 3 JSON `jutsu/storm/*.json` + `learner_sequences/storm.json` + 3 texturas/modelos; test.
- **Archivos (editados):** `items/JutsuModelData` (+3 CMD); modelo base (76 overrides, sin duplicados —
  verificado); `en_us.json` (+3); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`, DJT-091. Quinto KG.

**Valores auditados (chakra / `aff_ligh`==`aff_water`):** thunder_cloud_inner_wave 140/120 · laser_circus 180/180
· weather_manipulation 250/250. KG `storm` (componentes **lightning+water**, confirmado; el datapack abrevia
`ligh`, en el mod la id de la naturaleza es `lightning`); gate `check_kekkei_genkai` + ambas afinidades (raw,
≤500). XP a lightning y water.

**Familias (fieles al cast):** thunder_cloud_inner_wave → **area** (onda: daño + slowness); laser_circus →
**projectile** (láseres, `end_rod`); weather_manipulation → **area** (tormenta AoE). Divergencia:
weather_manipulation en el datapack hace `weather`+`summon lightning_bolt` (cambia el clima) — **no hay familia
weather** → se aproxima con area de daño (rayo de tormenta); el cambio de clima real no se modela.

- **Validación:** `./gradlew build` multiloader **verde**; **526 tests** verdes (525 + 1: valores de Tormenta con
  contrato KG). **Pendiente de validación en runtime en ambos loaders**. **77 jutsus** totales. Siguiente:
  **DJT-097** (Ebullición/Boil, water+fire).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-097 — Volcado Ebullición / Boil (KG water+fire)

- **Qué:** volcar las **4 técnicas de Ebullición** con el contrato KG (DJT-091) + secuencia learner + texturas.
- **Archivos (nuevos):** 4 JSON `jutsu/boil/*.json` + `learner_sequences/boil.json` + 4 texturas/modelos; test.
- **Archivos (editados):** `items/JutsuModelData` (+4 CMD); modelo base (80 overrides, sin duplicados —
  verificado); `en_us.json` (+4); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`, DJT-091. Sexto KG.

**Valores auditados (chakra / `aff_fire`==`aff_water`):** boiling_mist_dragon 150/140 · erupting_propulsion_fist
200/180 · meltdown 280/240 · skilled_mist 330/300. KG `boil` (componentes **fire+water**, confirmado); gate
`check_kekkei_genkai` + ambas afinidades (raw, ≤500). XP a fire y water.

**Familias (fieles al cast):** boiling_mist_dragon → **projectile** (`magma_cream`); erupting_propulsion_fist →
**primed_strike** (puño de ebullición, golpe cuerpo a cuerpo); meltdown/skilled_mist → **area** (corrosión ácida:
daño + weakness/mining_fatigue/slowness, la técnica de fusión de Mei).

- **Validación:** `./gradlew build` multiloader **verde**; **527 tests** verdes (526 + 1: valores de Ebullición
  con contrato KG). **Pendiente de validación en runtime en ambos loaders**. **81 jutsus** totales. Siguiente:
  **DJT-098** (Magnetismo/Magnet).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-098 — Volcado Magnetismo / Magnet (KG wind+earth)

- **Qué:** volcar las **6 técnicas de Magnetismo** (arena de Gaara/Tercer Kazekage) con el contrato KG (DJT-091)
  + secuencia learner + texturas.
- **Archivos (nuevos):** 6 JSON `jutsu/magnet/*.json` + `learner_sequences/magnet.json` + 6 texturas/modelos; test.
- **Archivos (editados):** `items/JutsuModelData` (+6 CMD); modelo base (86 overrides, sin duplicados —
  verificado); `en_us.json` (+6); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`, DJT-091. Séptimo KG.

**Valores auditados (chakra / `aff_earth`==`aff_wind`):** sand_wave 120/120 · iron_sand_wall 200/140 ·
iron_sand_wave 140/140 · iron_sand_drizzle 160/160 · sand_binding_coffin 180/180 · sand_waterfall_funeral
300/250. KG `magnet` (componentes **wind+earth**, confirmado); gate `check_kekkei_genkai` + ambas afinidades
(raw, ≤500). XP a earth y wind.

**Familias (fieles al cast):** iron_sand_wall → **structure** (`iron_block`); iron_sand_wave → **projectile**
(`iron_nugget`); sand_wave/iron_sand_drizzle/sand_binding_coffin/sand_waterfall_funeral → **area** (control de
arena: daño + slowness; el ataúd/funeral con slowness fuerte + weakness — el aplastamiento de Gaara).

- **Validación:** `./gradlew build` multiloader **verde**; **528 tests** verdes (527 + 1: valores de Magnetismo
  con contrato KG). **Pendiente de validación en runtime en ambos loaders**. **87 jutsus** totales. Siguiente:
  **DJT-099** (Explosión/Explosion).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-099 — Volcado Explosión / Explosion (KG lightning+earth)

- **Qué:** volcar las **7 técnicas de Explosión** (bombas de arcilla C de Deidara + landmines) con el contrato KG
  (DJT-091) + secuencia learner + texturas.
- **Archivos (nuevos):** 7 JSON `jutsu/explosion/*.json` + `learner_sequences/explosion.json` + 6 texturas/modelos;
  test.
- **Archivos (editados):** `items/JutsuModelData` (+6 CMD); modelo base (92 overrides, sin duplicados —
  verificado); `en_us.json` (+7); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`, DJT-091. Octavo KG.

**Valores auditados (chakra / `aff_earth`==`aff_ligh`):** c1 140/120 · explosive_landmine 120/140 · landmine_fist
180/180 · exploding_palm 250/250 · c3 280/280 · clay_doll 280/300 · c0 600/**500**. KG `explosion` (componentes
**lightning+earth**, confirmado); gate `check_kekkei_genkai` + ambas afinidades (raw, c0 a 500). XP a earth y
lightning.

**Familias (fieles al cast):** c1 → **projectile** (`clay_ball`, bomba lanzada); landmine_fist → **primed_strike**
(puño explosivo); explosive_landmine/exploding_palm/c3/c0 → **area** (explosión, radio y daño crecientes; c0 =
"Arte Definitivo" AoE enorme).

**Divergencia — clay_doll:** su cast hace `summon wolf`+`summon tnt` (muñeco de arcilla que explota) y **no tiene
textura**. Se aproxima con **area** (explosión) — summon de entidad = **F9** — y va **sin CMD** (item con textura
por defecto, como sword_of_nunoboko). Es el **#6** de la secuencia (no final) → necesita JSON castable para no
bloquear c0; el JSON existe aunque sin textura.

- **Validación:** `./gradlew build` multiloader **verde**; **529 tests** verdes (528 + 1: valores de Explosión
  con contrato KG). **Pendiente de validación en runtime en ambos loaders**. **94 jutsus** totales. Siguiente:
  **DJT-100** (Abrasación/Scorch, fire+wind).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-100 — Volcado Abrasación / Scorch (KG fire+wind)

- **Qué:** volcar las **3 técnicas de Abrasación** con el contrato KG (DJT-091) + secuencia learner + texturas.
- **Archivos (nuevos):** 3 JSON `jutsu/scorch/*.json` + `learner_sequences/scorch.json` + 2 texturas/modelos; test.
- **Archivos (editados):** `items/JutsuModelData` (+2 CMD); modelo base (94 overrides, sin duplicados —
  verificado); `en_us.json` (+3); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`, DJT-091. Noveno KG.

**Valores auditados (chakra / `aff_fire`==`aff_wind`):** great_steaming_explosive_blast 180/150 ·
multiple_falling_suns 230/200 · extremely_steaming_murder 300/300. KG `scorch` (componentes **fire+wind**,
confirmado); gate `check_kekkei_genkai` + ambas afinidades (raw, ≤500). XP a fire y wind.

**Familias (fieles al cast):** great_steaming_explosive_blast → **projectile** (`blaze_powder`;
**sin textura → sin CMD**, textura por defecto; es el #1 de la secuencia, JSON castable);
multiple_falling_suns → **area** (soles cayendo, AoE); extremely_steaming_murder → **area** (la abrasación de
Pakura que evapora la humedad: daño + weakness + wither, la "deshidratación").

- **Validación:** `./gradlew build` multiloader **verde**; **530 tests** verdes (529 + 1: valores de Abrasación
  con contrato KG). **Pendiente de validación en runtime en ambos loaders**. **97 jutsus** totales. Siguiente:
  **DJT-101** (Acero/Steel).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-101 — Volcado Acero / Steel (KG fire+earth+water, segundo KG de tres afinidades)

- **Qué:** volcar las **4 técnicas de Acero** con el contrato KG (DJT-091) + secuencia learner + texturas.
- **Archivos (nuevos):** 4 JSON `jutsu/steel/*.json` + `learner_sequences/steel.json` + 4 texturas/modelos; test.
- **Archivos (editados):** `items/JutsuModelData` (+4 CMD); modelo base (98 overrides, sin duplicados —
  verificado); `en_us.json` (+4); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`, DJT-091. Décimo KG (segundo de **tres** afinidades tras Cristal).

**Valores auditados (chakra / `aff_earth`==`aff_fire`==`aff_water`):** steel_projectile 120/80 · impervious_armor
200/160 · steel_shield 140/160 · steel_spike 180/200. KG `steel` (componentes **fire+earth+water**, confirmado);
gate `check_kekkei_genkai` + las **tres** afinidades (raw, ≤500). XP a earth, fire y water.

**Familias (fieles al cast):** steel_projectile → **projectile** (`iron_ingot`); impervious_armor → **buff**
(armadura impenetrable: resistance 3 + slowness, del `effect give` del datapack); steel_shield → **structure**
(`iron_block`); steel_spike → **area** (púas de acero: daño + slowness).

- **Validación:** `./gradlew build` multiloader **verde**; **531 tests** verdes (530 + 1: valores de Acero con
  **tres** afinidades). **Pendiente de validación en runtime en ambos loaders**. **101 jutsus** totales.
  Siguiente: **DJT-102** (Oscuridad/Dark).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-102 — Volcado Oscuridad / Dark (KG wind+yin)

- **Qué:** volcar las **2 técnicas de Oscuridad** (Dark Release/Jiton) con el contrato KG (DJT-091) + secuencia
  learner + texturas.
- **Archivos (nuevos):** 2 JSON `jutsu/dark/*.json` + `learner_sequences/dark.json` + 2 texturas/modelos; test.
- **Archivos (editados):** `items/JutsuModelData` (+2 CMD); modelo base (100 overrides, sin duplicados —
  verificado); `en_us.json` (+2); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`, DJT-091. Undécimo KG (primero con `yin` como componente).

**Valores auditados (chakra / `aff_wind`==`aff_yin`):** judgment 120/140 · inhaling_maw 160/200. KG `dark`
(componentes **wind+yin**, confirmado); gate `check_kekkei_genkai` + ambas afinidades (raw, ≤500). XP a wind y
yin.

**Familias (fieles al cast):** judgment → **projectile** (`coal`, orbe oscuro); inhaling_maw → **area**
(la Fauce Inhaladora que absorbe chakra: drenaje con weakness + slowness).

- **Validación:** `./gradlew build` multiloader **verde**; **532 tests** verdes (531 + 1: valores de Oscuridad
  con contrato KG). **Pendiente de validación en runtime en ambos loaders**. **103 jutsus** totales. Siguiente:
  **DJT-103** (Rapidez/Swift).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-103 — Volcado Rapidez / Swift (KG wind+lightning)

- **Qué:** volcar las **2 técnicas de Rapidez** (Swift Release) con el contrato KG (DJT-091) + secuencia learner
  + texturas.
- **Archivos (nuevos):** 2 JSON `jutsu/swift/*.json` + `learner_sequences/swift.json` + 2 texturas/modelos; test.
- **Archivos (editados):** `items/JutsuModelData` (+2 CMD); modelo base (102 overrides, sin duplicados —
  verificado); `en_us.json` (+2); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`, DJT-091. Duodécimo KG (el del clan Namikaze).

**Valores auditados (chakra / `aff_ligh`==`aff_wind`):** shadowless_flight 100/160 · instantaneous_movement
200/300. KG `swift` (componentes **wind+lightning**, confirmado); gate `check_kekkei_genkai` + ambas afinidades
(raw, ≤500). XP a lightning y wind.

**Familias (fieles al cast):** shadowless_flight → **buff** (vuelo sin sombra: speed 4 + jump_boost 3 +
invisibility, del `effect give` del datapack); instantaneous_movement → **teleport** (parpadeo, como los
`_instantaneous_body`).

- **Validación:** `./gradlew build` multiloader **verde**; **533 tests** verdes (532 + 1: valores de Rapidez con
  contrato KG). **Pendiente de validación en runtime en ambos loaders**. **105 jutsus** totales. Siguiente:
  **DJT-104** (Tifón/Typhoon).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-104 — Volcado Tifón / Typhoon (KG wind+water)

- **Qué:** volcar las **2 técnicas de Tifón** con el contrato KG (DJT-091) + secuencia learner + texturas.
- **Archivos (nuevos):** 2 JSON `jutsu/typhoon/*.json` + `learner_sequences/typhoon.json` + 2 texturas/modelos;
  test.
- **Archivos (editados):** `items/JutsuModelData` (+2 CMD); modelo base (104 overrides, sin duplicados —
  verificado); `en_us.json` (+2); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`, DJT-091. Decimotercer KG.

**Valores auditados (chakra / `aff_water`==`aff_wind`):** consecutive_bursting_strong_winds 180/150 ·
great_consecutive_bursting_extreme_winds 230/250. KG `typhoon` (componentes **wind+water**, confirmado); gate
`check_kekkei_genkai` + ambas afinidades (raw, ≤500). XP a water y wind.

**Familias (fieles al cast):** ambas → **area** (ráfagas de tifón: daño + slowness, radio y daño crecientes).

- **Validación:** `./gradlew build` multiloader **verde**; **534 tests** verdes (533 + 1: valores de Tifón con
  contrato KG). **Pendiente de validación en runtime en ambos loaders**. **107 jutsus** totales. Siguiente:
  **DJT-105** (Lodo/Mud).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-105 — Volcado Lodo / Mud (KG earth+water)

- **Qué:** volcar las **3 técnicas de Lodo** con el contrato KG (DJT-091) + secuencia learner + texturas.
- **Archivos (nuevos):** 3 JSON `jutsu/mud/*.json` + `learner_sequences/mud.json` + 3 texturas/modelos; test.
- **Archivos (editados):** `items/JutsuModelData` (+3 CMD); modelo base (107 overrides, sin duplicados —
  verificado); `en_us.json` (+3); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`, DJT-091. Decimocuarto KG.

**Valores auditados (chakra / `aff_earth`==`aff_water`):** muddy_water_wall 100/100 · landslide 120/130 ·
mud_doll 240/200. KG `mud` (componentes **earth+water**, confirmado); gate `check_kekkei_genkai` + ambas
afinidades (raw, ≤500). XP a earth y water.

**Familias (fieles al cast):** muddy_water_wall → **structure** (`minecraft:mud`); landslide → **area**
(desprendimiento: daño + slowness); mud_doll → **area** (muñeco de lodo: daño + slowness). Divergencia: mud_doll
hace `summon wolf` (muñeco animado); se aproxima con area — summon de entidad = **F9** — pero **sí tiene textura**
(a diferencia de clay_doll), así que conserva su CMD.

- **Validación:** `./gradlew build` multiloader **verde**; **535 tests** verdes (534 + 1: valores de Lodo con
  contrato KG). **Pendiente de validación en runtime en ambos loaders**. **110 jutsus** totales. Siguiente:
  **DJT-106** (Ígnea/Blaze — la Llama de Amaterasu de Sasuke).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-106 — Volcado Ígnea / Blaze (KG solo posesión, sin afinidad)

- **Qué:** volcar las **2 técnicas de Ígnea** (Enton, las llamas negras de Amaterasu) con el contrato KG
  (DJT-091) + secuencia learner + texturas.
- **Archivos (nuevos):** 2 JSON `jutsu/blaze/*.json` + `learner_sequences/blaze.json` + 2 texturas/modelos; test.
- **Archivos (editados):** `items/JutsuModelData` (+2 CMD); modelo base (109 overrides, sin duplicados —
  verificado); `en_us.json` (+2); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`, DJT-091. Decimoquinto KG.

**Hallazgo (regla 16) — dos divergencias del patrón KG habitual:**
- **Gate solo por posesión:** el KG `blaze` tiene **una** componente (`fire`) y sus casts gatean **solo** por
  `check_kekkei_genkai` + chakra 180 — **sin `aff_X matches N`**. Es el **primer KG sin requisito de afinidad**:
  el array `affinity` va **vacío**, solo `kekkeiGenkai: "blaze"`. Buen caso del contrato (puerta de KG sola). Como
  no hay afinidad, **no da XP** (`affinityNaturesOf` vacío) — fiel (el cast no hace `add d.X_xp`).
- **`kagutsuchi_blade` es un arma, no un jutsu:** el datapack lo da como `iron_sword{KagutsuchiBlade:1b, +8
  attack, CustomModelData:1004}` ("Requirements: None") — pertenece al **sistema de armas** (como
  samehada/kubikiribocho), no al volcado de jutsus. Se **excluye** de la secuencia (que queda
  `[honoikazuchi, kagutsuchi]`); su implementación como arma es trabajo aparte de F4.

**Valores auditados (chakra, sin afinidad):** honoikazuchi 180 · kagutsuchi 180. Gate: poseer `blaze`.

**Familias (fieles al cast):** honoikazuchi → **projectile** (llama negra, `coal`); kagutsuchi → **area** (las
llamas negras moldeadas: daño + weakness + slowness).

- **Validación:** `./gradlew build` multiloader **verde**; **536 tests** verdes (535 + 1: gate de Ígnea solo por
  KG, afinidad vacía). **Pendiente de validación en runtime en ambos loaders**. **112 jutsus** totales.
  Siguiente: **DJT-107** (Polvo/Dust — último KG, earth+wind+fire, primer KG de 3 afinidades con las 3 básicas).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-107 — Volcado Polvo / Dust (último KG) — **cierra los 16 Kekkei Genkai**

- **Qué:** volcar la **técnica definitiva de Polvo** (Jinton de Onoki) con el contrato KG (DJT-091) + secuencia
  learner. **Último KG** — con él quedan **completos los 16**.
- **Archivos (nuevos):** 1 JSON `jutsu/dust/*.json` + `learner_sequences/dust.json`; test.
- **Archivos (editados):** `en_us.json` (+1); tests. (Sin textura → **no** toca JutsuModelData ni el modelo base.)
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`, DJT-091. Decimosexto y último KG.

**Valores auditados (chakra / afinidad):** detachment_of_the_primitive_world 600 / fire=wind=earth **500**
(todas al **máximo**). KG `dust` (componentes **fire+wind+earth**, confirmado); gate `check_kekkei_genkai` + las
**tres** afinidades básicas a 500. Es el jutsu más exigente del mod (endgame absoluto). **Sin textura → sin CMD**
(textura por defecto). XP a fire, wind y earth.

**Familia:** **area** (la Separación del Mundo Primitivo atomiza un cubo enorme: `504 particle dust`+`fill` →
AoE masivo de daño 22, radio 10, con slowness+weakness fuertes).

- **Validación:** `./gradlew build` multiloader **verde**; **537 tests** verdes (536 + 1: Polvo con las tres
  afinidades a 500). **Pendiente de validación en runtime en ambos loaders**. **113 jutsus** totales, **16 KG
  completos** (madera, hielo, lava, cristal, tormenta, ebullición, magnetismo, explosión, abrasación, acero,
  oscuridad, rapidez, tifón, lodo, ígnea, polvo). Siguiente: **DJT-108** (jutsu de clan — investigar qué queda:
  técnicas específicas de clan no cubiertas por naturaleza/KG).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-108 — Volcado Genjutsu (skill genjutsu + afinidad yin)

- **Qué:** volcar las **6 técnicas de genjutsu** (ilusiones) que gatean por skill genjutsu + afinidad yin +
  hitos de auto-desbloqueo. **Decisión de alcance aprobada por el usuario:** de los 22 jutsus sin volcar, este
  ticket cubre el grupo genjutsu; los **dōjutsu** (Sharingan/Rinnegan/Ketsuryugan) se difieren a **F5** (sistema
  de ojos), los **modos/Ocho Puertas** a **F6**, el **Diez Colas** a **F7** y los **summons de entidad** a **F9**.
- **Archivos (nuevos):** 6 JSON `jutsu/genjutsu/*.json` + 5 texturas/modelos; test.
- **Archivos (editados):** `unlocks/progression.json` (+6 hitos genjutsu); `items/JutsuModelData` (+5 CMD);
  modelo base (114 overrides, sin duplicados — verificado); `en_us.json` (+6); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`, DJT-090/091.

**Primer caso de skill + afinidad juntos:** estos jutsus exigen **ambos** — nivel de `genjutsu` (reescalado **/4**
como kenjutsu/taijutsu) **y** afinidad `yin` (raw). El contrato ya lo soportaba (`evaluatePreconditions` valida
afinidades y luego skill); es el primer volcado que ejercita las dos puertas a la vez.

**Valores auditados (chakra / genjutsu datapack→/4 / `aff_yin`):** paralysis 40 / 60→**15** / 20 ·
phantom_sound_chains **0** / 60→**15** / — · bringer_of_darkness 60 / 70→**18** / 10 · flower_hill 70 / 70→**18** /
30 · hundred_blooming_flowers 80 / 80→**20** / 30 · unknown_fire 120 / 150→**38** / 60. `phantom_sound_chains`
(la Flauta Demoníaca) no gasta chakra ni pide afinidad, solo skill; **sin textura → sin CMD**.

**Familia:** todos **area** — el genjutsu es ilusión, no impacto físico: aplican **debuffs**
(blindness/slowness/weakness, "paralysis" con slowness amp 4). Solo `unknown_fire` (el fuego ilusorio que "quema")
lleva algo de daño. Desbloqueo por **hitos en `progression.json`** (`genjutsu_N_<id>`, requiredLevel = valor
auditado /4), como taijutsu; la afinidad yin es puerta de cast adicional.

- **Validación:** `./gradlew build` multiloader **verde**; **538 tests** verdes (537 + 1: genjutsu con skill +
  afinidad combinados). **Pendiente de validación en runtime en ambos loaders**. **119 jutsus** totales.
  Siguiente: **DJT-109** (Medical: mystical_palm, wide_healing, regenerative_healing, creation_rebirth).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-109 — Volcado Medical (skill medical, familia heal)

- **Qué:** volcar las **4 técnicas médicas** que gatean por skill medical + hitos de auto-desbloqueo.
- **Archivos (nuevos):** 4 JSON `jutsu/medical/*.json` + 4 texturas/modelos; test.
- **Archivos (editados):** `unlocks/progression.json` (+4 hitos medical); `items/JutsuModelData` (+4 CMD);
  modelo base (118 overrides, sin duplicados — verificado); `en_us.json` (+4); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`, DJT-090/108. Misma vía que el jutsu `healing` piloto.

**Valores auditados (chakra / medical datapack→/4 / `aff_yin`):** regenerative_healing 40 / 10→**3** · wide_healing
80 / 50→**13** · mystical_palm 10 / 100→**25** · creation_rebirth 1000 / 500→**125** / yin 50. Skill medical
reescalado **/4** (como kenjutsu/taijutsu/genjutsu). `creation_rebirth` (la Fuerza de un Centenar de Tsunade)
combina **skill medical + afinidad yin** (segundo caso skill+afinidad tras genjutsu).

**Familia:** todos **heal** (como `healing`): regeneración en área; mystical_palm regen fuerte de corto alcance;
wide_healing en radio amplio; regenerative_healing regen lenta; creation_rebirth regen 20 + absorción + **weakness**
(el coste de la técnica prohibida). Desbloqueo por hitos en `progression.json` (`medical_N_<id>`, requiredLevel =
valor auditado /4).

- **Validación:** `./gradlew build` multiloader **verde**; **539 tests** verdes (538 + 1: medical con skill /4 +
  creation_rebirth con yin). **Pendiente de validación en runtime en ambos loaders**. **123 jutsus** totales.
  Siguiente: **DJT-110** (Fuinjutsu: four_symbols_seal, four_red_yang_formation; summoning→F9).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-110 — Volcado Fuinjutsu (skill fuinjutsu + afinidad yang)

- **Qué:** volcar las **3 técnicas de sellado** que gatean por skill fuinjutsu + afinidad yang. Se encontró un
  tercero (`reverse_four_symbols_sealing`, el Sello Mortal del Tercer Hokage) además de los dos previstos.
- **Archivos (nuevos):** 3 JSON `jutsu/fuinjutsu/*.json` + 3 texturas/modelos; test.
- **Archivos (editados):** `unlocks/progression.json` (**actualizadas** las 3 entradas fuinjutsu provisionales
  5/15/30 → auditadas **300/400/500**); `items/JutsuModelData` (+3 CMD); modelo base (121 overrides, sin
  duplicados — verificado); `en_us.json` (+3); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`, DJT-090/108/109.

**Valores auditados (chakra / fuinjutsu datapack→/4 / `aff_yang`):** four_symbols_seal 100 / 1200→**300** / 200 ·
reverse_four_symbols_sealing 1200 / 1600→**400** / 400 · four_red_yang_formation 2000 / 2000→**500** / 800→**500**
(cap). Skill fuinjutsu reescalado **/4**; combina **skill + afinidad yang** (tercer caso skill+afinidad). Las
entradas de desbloqueo de `progression.json` (que existían como provisionales de una fase previa) se **alinean**
al valor auditado (unlock == cast), como se hizo con taijutsu.

**Familias (fieles al cast):** four_symbols_seal → **area** (sello: daño + slowness + weakness);
reverse_four_symbols_sealing → **area** (el sello mortal, AoE de alto daño); four_red_yang_formation →
**structure** (la barrera de los Cuatro del Sonido, `red_stained_glass`).

**Nota:** `summoning` (invocación) queda **diferido a F9** (invoca una entidad; sin familia summon), como se
acordó.

- **Validación:** `./gradlew build` multiloader **verde**; **540 tests** verdes (539 + 1: fuinjutsu con skill +
  yang combinados). **Pendiente de validación en runtime en ambos loaders**. **126 jutsus** totales. Siguiente:
  **DJT-111** (Aburame: insect_sphere, insect_tornado — decidir el gate de clan).
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-111 — Volcado Aburame (jutsu de clan) — **cierra el volcado de contenido F4**

- **Qué:** volcar las **2 técnicas de insectos** del clan Aburame. **Último lote de contenido de combate F4.**
- **Hallazgo (regla 16):** insect_sphere/insect_tornado **no tienen gate** de afinidad/skill/KG — su cast solo
  comprueba chakra (20/30). Se entregan por **pertenencia al clan**: el `clans/aburame.json` del mod ya los
  referencia (`startingJutsu: ["insect_sphere"]` + `jutsuUnlockTicks: 78000` desbloquea insect_tornado tras 65
  min). Este ticket **completa esa referencia** (los JSON no existían). Se modelan como jutsus **sin puerta**
  (estilo universal); el clan controla el acceso.
- **Archivos (nuevos):** 2 JSON `jutsu/aburame/*.json` + 2 texturas/modelos; test.
- **Archivos (editados):** `items/JutsuModelData` (+2 CMD); modelo base (123 overrides, sin duplicados —
  verificado); `en_us.json` (+2); tests.
- **Motivo:** `[06 §Plantilla-Jutsu]`, `[S06]`, DJT-108.

**Valores auditados (chakra, sin afinidad/skill):** insect_sphere 20 · insect_tornado 30. **Familias:** ambos
**area** (enjambre: insect_sphere = nube defensiva con slowness+weakness sin daño; insect_tornado = tornado
ofensivo con daño+slowness). Divergencia: insect_tornado hace `function .../summon` (invoca insectos) → area
aproximada; el summon real de entidad es **F9**.

- **Validación:** `./gradlew build` multiloader **verde**; **541 tests** verdes (540 + 1: Aburame sin gate).
  **Pendiente de validación en runtime en ambos loaders**. **128 jutsus** totales.

### Cierre del volcado de contenido F4

Con DJT-111 queda volcado **todo el contenido de jutsus de combate portable con los sistemas actuales**: 5
naturalezas básicas + yin_yang + los **16 Kekkei Genkai** + taijutsu + genjutsu + medical + fuinjutsu + kenjutsu +
aburame + universales. **Diferido a fases posteriores** (subsistemas ausentes): **dōjutsu** (sharingan_izanagi,
sharingan/ketsuryugan_taming_genjutsu, cloak_of_invisibility, bansho_tenin_item_pull) → **F5** (ojos);
**modos/Ocho Puertas** (chakra_cloak, front_lotus, morning_peacock, daytime_tiger, evening_elephant, night_guy) +
todos los `_cloak`/`_mode` → **F6**; **creation_of_all_things_split** (Diez Colas) → **F7**; **summoning** y todos
los summons de entidad (earth_golem, ice_golem, clay_doll, mud_doll, insect_tornado, kagutsuchi_blade como arma) →
**F9**. Siguiente: cerrar F4 (repaso/limpieza del andamiaje debug) o lo que indique el usuario.
  *(Validación runtime CONFIRMADA por el usuario en NeoForge y Fabric, 2026-07-18.)*

## F4 · DJT-112 — Cierre formal de F4 (repaso + limpieza del andamiaje debug)

- **Qué:** repaso de la DoD de F4 y limpieza del andamiaje temporal cuya condición de retiro ya se cumple. **No
  hay volcado nuevo.**
- **Repaso DoD (todo ✅):** contenido de combate cerrado (128 jutsus); motores F4 (pipeline de cast, 7 familias
  de efecto, learner, cooldowns, XP de afinidad, `LastCastRegistry`); **541 tests** verdes; build multiloader
  verde; diferidos con destino claro (dōjutsu→F5, modos/Ocho Puertas→F6, Diez Colas→F7, summons→F9).
- **Limpieza (aprobada por el usuario):**
  - **Docs obsoletos corregidos** (sin cambio de comportamiento): `JutsuCastPipeline` — el javadoc del cooldown
    decía "llega con DJT-077" con un `@link` **roto** a un `applyCooldown` inexistente; ahora describe el
    `cooldownApplier` real. `HealEffect` — quitada la nota de "desviación temporal" (healing ya se gatea por
    `medical >= 5`, DJT-083/109).
  - **`ProjectileDebugCommand` eliminado** (archivo + registro en `DojutsuMod` + import): su condición de retiro
    (que las familias de efecto de **DJT-076** cubran el disparo real) **se cumple** — los proyectiles reales
    (fire_bullet, etc.) y la familia `projectile` lo sustituyen. Sin tests que dependieran de él. Quedan **10**
    comandos debug.
- **El resto del andamiaje debug se conserva:** los otros 10 comandos `/dojutsu*` documentan retiro para F5+
  (onboarding GUI DJT-059/060, menú DJT-040, Modo Sabio F6, items F8, AdminCommands DJT-026) — **no cumplido
  aún** — y son la vía de prueba en runtime hasta que esos sistemas existan.
- **Validación:** `./gradlew build` multiloader **verde**; **541 tests** verdes (sin cambio de conteo: solo
  borrado de andamiaje y correcciones de docs). **Pendiente de validación en runtime en ambos loaders**.

### 🏁 Fase 4 (Combate) — CERRADA

Sistema de jutsus completo y data-driven: **128 técnicas** con el pipeline de cast único (chakra→cd→KG→afinidad(es)
→skill), 7 familias de efecto, contrato extendido (afinidad múltiple + KG), learner, cooldowns por-instancia, XP de
afinidad y base de copia del Sharingan. Lo diferido no es de F4 (necesita ojos/modos/bijuu/invocación de fases
posteriores). Siguiente fase natural: **F5 (dōjutsu/ojos)** — o lo que indique el usuario.

---

## 2026-07-19 · Apertura de F5 — Validación runtime de la deuda de F4 (previa a implementar)

Al abrir la **Fase 5 (Poderes oculares)** se revisó toda la documentación y se detectaron inconsistencias
(reportadas al usuario): (1) el prompt de fase trata F5 como fase final, pero el diseño define **F5 = solo ojos**
y luego F6–F10; (2) **colisión de IDs**: el backlog de diseño planificó F5 como DJT-100…125, ya consumidos por el
volcado de contenido de F4 → los tickets de F5 se **renumeran a DJT-113+**; (3) encabezados de docs (current_state,
backlog, architecture, CLAUDE) decían "F4 en curso" mientras los cuerpos la daban por cerrada; (4) ~20 tickets de
F4 marcados "build+tests; pendiente validación runtime en ambos loaders". **Decisiones del usuario:** F5 = solo
ojos; **saldar la deuda de F4 antes de F5**.

**Validación ejecutada (saldo de la deuda de F4):**
- `./gradlew build` **verde**; `:common:test --rerun-tasks` = **541 tests, 0 fallos, 0 errores** (la doc decía 403;
  crecieron con el contenido de F4).
- **183 JSON de contenido** validados como bien formados (128 jutsus + 22 secuencias + 18 KG + 14 clanes + unlocks).
- **Servidor dedicado arrancado en ambos loaders** (`:neoforge:runServer`, `:fabric:runServer`), ambos "Done" sin
  fallo. Reload listeners bajo **codec estricto**, idénticos en NeoForge y Fabric:
  **Jutsus 128 · Kekkei Genkai 18/18 · Secuencias 22 · Clanes 14 · Desbloqueos 22 · NatureRoll 17 tramos**;
  familias de efecto `projectile, area, buff, teleport, structure, heal, primed_strike`. **0 ERROR del mod**
  (los `No data fixer registered for ninja_projectile/ability_anchor` son ruido vanilla de toda entidad custom).

**Conclusión:** la dimensión de riesgo del volcado masivo (¿parsea y carga bajo el codec estricto en ambos
loaders?) queda **validada en runtime**. Residual no bloqueante: spot-checks de casteo/visual in-game (requieren
cliente interactivo), documentados como checklist manual en `docs/known_issues.md`. Docs sincronizados
(current_state §3.4a, backlog §Fase 4, architecture, CLAUDE). **Listo para comenzar F5/DJT-113.**

---

## 2026-07-19 · F5/DJT-113 — `EyeState` + `EyeDefinition` (grafo de ojos data-driven) `#riesgo-alto`

Primer ticket de la **Fase 5 (Poderes oculares)**. Abre `EP-EYE-CORE`. Alcance: **modelo de datos + carga del
grafo** (los servicios de despertar/evolución/strain/menú son DJT-114…117). Es "estado + contenido sin
comportamiento", como `ProgressionState` (DJT-034) o `NatureProfile` (DJT-050) al abrir su épica.

**Verificación contra el datapack (regla 16), no solo `S05`:**
- Los **33 índices** `Eye:1..33` de `dojutsu/main` se despachan a ~10 `main` distintos; **9 son duplicados
  Eternal Mangekyo (EMS)** del Mangekyo base (mismo `main`) → colapsan a **flag `eternal` del estado** (R4). Los
  tomoe 1/2/3 del Sharingan (`Eye:2/3/4`) comparten `sharingan/main` → **un ojo con nivel interno** (`useLevels`),
  no tres ojos.
- **Umbrales de uso** (predicates): `sharingan_use_level` 1=78000, 2=144001, 3=216000 (acotado ..432000 para
  Uchiha/Otsutsuki), 3_alt=≥216000 (implante, abierto → **se queda en 3 tomoe**), 4=≥360000 (Mangekyō).
  `tenseigan_req2`=`byakugan_use≥864000`. Esta es la **ruta divergente** (R6): misma acción, distinto tramo.
- **Bonus de despertar** (de `<eye>/awaken.mcfunction`): Byakugan/Sharingan +20 max_chakra/+20 xp, Ketsuryugan
  +30/+30, Tenseigan +100/+100, Rinnegan +100/+150.

**Diseño (patrones existentes, sin rediseño):**
- `domain.eye` (puro): `EyeFamily` (enum de familias lógicas), `EyeRequirement` (+`Type` USE_LEVEL/CLAN/FLAG),
  `EyeEvolution` (arista `to`+requisitos). Requisitos y aristas son **datos**, no ramas hardcodeadas (RA-3).
- `dojutsu` (contenido): `EyeDefinition` (record + codec **estricto**) + `EyeRegistry` + `EyeReloadListener`
  (mismo par que `clans`/KG; aislamiento por archivo con try/catch como `JutsuReloadListener`; aviso de
  evoluciones colgantes sin descartar — contenido incremental).
- `data.state.EyeState` (record **inmutable** enchufable, patrón `NatureProfile`): `activeEye`, `eternal`,
  `useLevels` por familia, `awakened`, `awakenTimers`, `eyeStrain` (int; el `StrainMeter` es mutable → el
  servicio DJT-116 lo reconstruye transitorio), `selectedAbility`. Codec **tolerante** (familia desconocida se
  descarta). Enganchado en `PlayerNinjaData` como campo `eye` (sin `dataVersion` bump, sin marcar observable —
  sin consumidor de cliente aún, criterio de `setNatures`/`setClan`).
- `EnumCodecs.EYE_FAMILY` añadido (utilitario compartido de codecs de enum).
- **7 JSON representativos** (`data/dojutsu/eyes/`): byakugan, sharingan (2 evoluciones divergentes),
  mangekyo_itachi (eternalizable, ability piloto `amaterasu`), rinnegan, tenseigan, ketsuryugan, **naka**
  (`implemented=false`, R7 placeholder). El resto del roster se vuelca en tickets posteriores.

**Autorrevisión — bug encontrado y corregido antes de cerrar:** `new EnumMap<>(mapaVacío)` y
`EnumSet.copyOf(colecciónVacía)` lanzan `IllegalArgumentException` (gotcha de Java); rompía `EyeState.DEFAULT`
(142 fallos en cascada vía `PlayerNinjaData`). Corregido usando `new EnumMap<>(EyeFamily.class)+putAll` y
`EnumSet.noneOf(...)+addAll` (mismo patrón que `NatureProfile`). *Lección de proceso:* `gradle | tee | tail`
enmascara el exit code (reporta el de `tail`); siempre verificar el resultado en el log/XML, no el exit de la
tubería.

**Validación:** `./gradlew build` multiloader **verde**; **559 tests** (541 + **18 nuevos**: round-trip NBT,
clamp de strain, tolerancia a familias desconocidas, idempotencia de withers, aislamiento por archivo, y el grafo
Sharingan→Mangekyō→EMS con sus requisitos auditados). **Runtime validado en NeoForge y Fabric**: el
`EyeReloadListener` carga **"Ojos cargados: 7"** en ambos, sin ERROR ni avisos de referencias colgantes.
Docs sincronizados (current_state §3.5/§6, backlog §Fase 5, architecture, CLAUDE). **Siguiente: DJT-114**
(`AwakeningService`, despertar por clan; consume `clans.potentialDojutsu`).

---

## 2026-07-19 · F5/DJT-114 — `AwakeningService` (despertar del dojutsu por clan)

Segundo ticket de F5. Despierta el ojo del clan como el bloque de despertares de `dojutsu/main` {S05}.

**Verificación contra el datapack (regla 16):**
- Despertar por **timer por clan** (`d.<eye>_waketime`) hasta un umbral (predicates): `byak/shar/otsut_waketime`
  = **78000**, `kets_waketime` = **24000**. Bonus (de `<eye>/awaken.mcfunction`): +max_chakra/+ninja_xp
  Byakugan/Sharingan 20/20, Ketsuryugan 30/30 (auditados en DJT-113).
- **Otsutsuki**: `otsutsuki_awaken` tira la loot `50_50` → 1=byakugan, 2=sharingan; despierta **uno**.
- **Lee `potentialDojutsu` del clan, NO predicates `is_*`** (checklist DJT-101): Hyuga=[byakugan], Uchiha=
  [sharingan], Chinoike=[ketsuryugan], Otsutsuki=[byakugan,sharingan], Senju=[] (no despierta).

**Diseño (patrones existentes):**
- `AwakeningService implements PlayerTickSystem` en `TickPhase.DOJUTSU` (fase ya reservada para ojos).
- **Servicio puro + glue**: `evaluate(eyeState, clanId, clan, eyeLookup, random)` decide sin Minecraft
  (testeable con azar sembrado) y devuelve `AwakenResult(nuevoEstado, Optional<ojoDespierto>)`; devuelve la
  **misma instancia** de estado cuando no hay cambio (el glue evita escrituras inútiles). El glue `tick` aplica
  el estado y, al despertar, el bonus (`ChakraService.setMax` +delta, `XpApi.addNinjaXp`), publica
  `EyeAwakenedEvent` (ya existía en `domain.event`) y sincroniza.
- **`awakenTicks` (Optional<Integer>) añadido a `EyeDefinition`** (byakugan/sharingan 78000, ketsuryugan 24000;
  vacío = destino de evolución, no despertable por clan → filtrado en `evaluate`). Es el hogar correcto: el
  umbral es consistente por ojo. `EyeDefinition` tiene sito de sobra (evita tocar el límite de 16 campos de
  `ClanDefinition`).
- **Una vez por clan**: guard `unless _wake` = si ya despertó cualquier ojo potencial del clan, no dispara.
- Azar inyectado con `new Random()` como `ClanService.join` (RandomSource no garantiza `RandomGenerator`).
- Registrado en `DojutsuLifecycle` (pipeline), tras `ClanJutsuUnlockService`.

**Autorrevisión:** el despertar fija `activeEye` además de `awakened` (el DoD pide "ojo activo"; sin flujo de
equipar-ítem, activar el estado es la modelización correcta). El timer se escribe cada tick durante la
acumulación (como el `scoreboard add` del datapack) pero sin marcar observable → sin deltas de red; se detiene al
despertar. Consistencia SOLID/Clean: SRP (decisión pura vs. glue), sin duplicación (reusa `EyeAwakenedEvent`,
`ChakraService`, `XpApi`, `EyeRegistry`).

**Validación:** `./gradlew build` multiloader **verde**; **567 tests** (+8: umbral, roll 50/50, idempotencia una-
vez-por-clan, descarte de ojos sin `awakenTicks`/no implementados, clan sin dojutsu). **Cableado validado en
runtime**: NeoForge y Fabric arrancan limpios con el sistema en el pipeline (ciclo de vida OK, 7 ojos, 0 ERROR).
El **end-to-end in-game es time-gated** (~65 min con jugador conectado) → no automatizable headless; checklist
manual en `known_issues.md §1b`. **Siguiente: DJT-115** (`EvolutionService`, evolución por uso del grafo).

---

## 2026-07-19 · F5/DJT-115 — `EvolutionService` (evolución del ojo por uso, grafo)

Tercer ticket de F5. Evoluciona el ojo activo recorriendo el grafo data-driven de DJT-113 {S05}.

**Verificación contra el datapack (regla 16):**
- El uso sube **pasivamente +1/tick mientras se lleva el ojo** (`wearing_base_sharingan → sharingan_use += 1`;
  `wearing_eye_1 → byakugan_use += 1`; `wearing_mangekyo → sharingan_use+1 & mangekyo_use+1`). Los **terminales**
  (Rinnegan/Tenseigan) **no** acumulan uso → la acumulación es acotada.
- Umbrales de evolución (predicates, ya auditados en DJT-113): sharingan→mangekyo `sharingan_use_level_4`=360000;
  byakugan→tenseigan `tenseigan_req2`=`byakugan_use≥864000`; sharingan→rinnegan por Uchiha+ADN Hashirama.
- Bonus del destino (`<eye>/awaken`): Mangekyō **+20/+80** (mangekyo/awaken), Rinnegan +100/+150, Tenseigan
  +100/+100. Se corrigió `mangekyo_itachi.json` a 20/80.
- **EMS (eternal) es MANUAL** (`eternal/try_give`, +60/+150, exige Mangekyō activo, notificado) — NO está en el
  bloque de auto-evolución de `dojutsu/main`. Por tanto **fuera de DJT-115** (evolución por uso); va al menú/acción
  ocular (DJT-117+). Los **tomoe 1/2/3** son nivel derivado del uso, no transición de grafo.
- La variante de Mangekyō es **aleatoria** en el datapack (`mangekyo_rng`); DJT-115 usa el edge fijo a
  `mangekyo_itachi` (piloto) — el roll de variante se difiere con el resto del roster de ojos.

**Diseño (patrones existentes):**
- `EvolutionService implements PlayerTickSystem` en `TickPhase.DOJUTSU`, tras `AwakeningService`.
- **Servicio puro + glue**: `evaluate(eyeState, clanId, flags, eyeLookup)` decide sin Minecraft (devuelve la
  **misma instancia** si no hay cambio); el glue aplica bonus (`ChakraService`/`XpApi`), `EyeEvolvedEvent` (ya
  existía) y sync. Dos partes: acumulación pasiva (solo si `hasUseGatedEvolution`) + primera arista satisfecha.
- **Requisitos data-driven**: `USE_LEVEL` (rango inclusivo, como `entity_scores`), `CLAN` (predicate **compuesto**
  `otsutsuki_uchiha` = split por `_` → Otsutsuki o Uchiha; ids de clan son tokens simples), `FLAG`
  (`hashirama_dna` sobre `NatureProfile`). **Rutas divergentes = datos, no ramas** (RA-3): el implante nunca
  cumple el clan → no llega a Mangekyō. Precedencia = orden de la lista de aristas.

**Autorrevisión — deuda reportada (no corregida, fuera de alcance):** `sharingan/awaken` fija
`sharingan_use=78000` (tomoe 1 al despertar); `AwakeningService` (DJT-114) no lo hace → evolución a Mangekyō
tarda 78000 ticks de más. Reportado en `known_issues.md §1c` con fix propuesto (`awakenInitialUse`), pendiente de
autorización. Consistencia SOLID/Clean: SRP (decisión pura vs. glue), sin duplicación (reusa evento/servicios/
registro), retrocompatible.

**Validación:** `./gradlew build` multiloader **verde**; **575 tests** (+8: acumulación, evolución al umbral,
implante que no llega a Mangekyō, Rinnegan por ADN, precedencia por orden, terminal sin acumulación, sin ojo,
`clanMatches` compuesto). **Cableado validado en runtime**: NeoForge y Fabric arrancan limpios con el sistema en
el pipeline (0 ERROR, 7 ojos). El **end-to-end es time-gated** (uso a 360000 ≈ 5 h) → check manual en
`known_issues.md §1b`. **Siguiente: DJT-116** (`EyeStrainService`, fatiga ocular con `StrainMeter`).

---

## 2026-07-19 · F5 — Fix del hueco de DJT-114 + DJT-116 `EyeStrainService`

### Fix del hueco de DJT-114 (uso inicial del Sharingan al despertar) — autorizado
`sharingan/awaken` del datapack fija `d.sharingan_use=78000` (nace en tomoe 1). Se añadió el campo opcional
`awakenInitialUse` a `EyeDefinition` (`sharingan.json`=78000; Byakugan/Ketsuryugan no lo fijan) y
`AwakeningService.evaluate` hace `withUseLevel(family, awakenInitialUse)` al despertar. 2 tests nuevos. Cerrado en
`known_issues.md §1c`.

### DJT-116 — `EyeStrainService` (fatiga ocular)
Cuarto ticket de F5 (`eye_strain/main` del datapack, {S05}).

**Verificación contra el datapack (regla 16):**
- **Regen**: `d.eyes_timer` cuenta 200→0; al pulso, `eye_strain -= 1` (o `-= 3` con `has_hsdna`). Clamp a 0/100.
- **Efectos**: `if strain/95 → weakness 1 0 true` (todos); `if strain/98_101 unless wearing_eye_10 → blindness
  120 0 true`; `if wearing_dojutsu unless wearing_eye_10 if strain/100 → force_deactivate`. El **Rinne Sharingan**
  (`eye:10`) está exento de ceguera y apagado, **no** de weakness.
- **Reset al dormir**: `chakra/sleep/wake_up` hace `eye_strain=0`.

**Diseño:**
- `EyeStrainService implements PlayerTickSystem` en `TickPhase.STRAIN`. `regen(EyeState, hashiramaDna)` y
  `effectsFor(strain, strainlessEye)→StrainEffects` **puros** (13 tests); el glue aplica MobEffects
  (weakness 20t/blindness 2400t, hidden) y el apagado (`withoutActiveEye`).
- **`addStrain`** puerta única de subida (la llamarán las habilidades de DJT-118+; sin emisor aún, como
  `addAffinityXp` antes de F4). **`resetStrain`** enganchado en `SleepChakraHandler` vía un **registro de handlers
  de despertar** (patrón proveedor de `RegenService`): `chakra` NO importa `dojutsu`; `EyeStrainService`
  (dojutsu→chakra, descendente) se registra. Reemplaza el `// TODO F5` de `SleepChakraHandler.onWakeUp`.
- **Refactor**: `EyeState.awakenTimers`→`timers` (mapa genérico de temporizadores por propósito; el datapack
  tiene `eyes_timer` junto a `byak_waketime`). Métodos `awakenTimer`/`withAwakenTimer`→`timer`/`withTimer`. El
  timer de regen usa la clave `eye_strain_regen`. Actualizados `AwakeningService(+Test)`, `EyeStateTest`.
- **Avisos de chat** (25/50/75/90/99 con anti-spam `esw_*`) diferidos: son presentación y necesitan estado "ya
  avisado" persistido; no bloquean la mecánica.

**Validación:** `./gradlew build` multiloader **verde**; **590 tests** (+13 DJT-116: regen con/sin pulso y ADN,
clamp a 0, umbrales 95/98/100, exención del Rinne Sharingan, `addStrain`/`resetStrain`). **Cableado validado en
runtime** en NeoForge y Fabric (arranque limpio, 7 ojos, 0 ERROR). Los **efectos end-to-end** esperan un emisor de
strain (habilidades de DJT-118+) o inyección manual → check manual. **Siguiente: DJT-117** (menú de habilidades
oculares: `AbilitySelectScreen` + payload validado).

---

## 2026-07-19 · F5/DJT-117 — Menú de habilidades oculares (`AbilitySelectScreen` + payloads)

Quinto ticket de F5, **primer cliente/GUI de la fase** (`[S05]` menú por hotbar → GUI real, RM-2).

**Verificación contra el datapack (regla 16):** el datapack usa el **hotbar como selector** de habilidades
mientras el ojo esta activo (sneak sobre un slot ejecuta; slot_8 = Deactivate; page_1 = integracion Sabio). El
ADD manda GUI real (`[ADD/05 §GUI]`) → se reemplaza por una Screen con botones + payload validado.

**Diseño (patrones existentes: onboarding S2C-options + MenuAction C2S validado):**
- **Request/response autocontenido** (NO toca la sync principal `SyncNinjaDataPayload`): keybind **N** →
  `OpenEyeMenuPayload` (C2S, marcador) → el servidor construye la vista desde `EyeState`+`EyeRegistry`
  (`EyeMenuService.viewFor`) → `EyeMenuPayload` (S2C: ojo activo + habilidades + seleccion) → `ClientEyeMenu`
  (cache read-only) → `AbilitySelectScreen` se reconstruye. La **lista de habilidades viaja por red** porque el
  `EyeRegistry` es data-driven **server-side** (en dedicado el cliente no lo tiene) — mismo motivo y patron que
  `OnboardingOptionsPayload`.
- **Seleccion validada en servidor** (`[ADD/07]`): `SelectEyeAbilityPayload` (C2S) → `EyeMenuService.select`
  comprueba que la habilidad **pertenece al ojo activo real** (nadie selecciona una habilidad que su ojo no
  ofrece), guarda `EyeState.selectedAbility` y responde con la vista refrescada (la Screen la detecta por un
  contador de version y reconstruye la seleccion). **No usa hotbar** (checklist DJT-104).
- **Capas**: `EyeMenuService` (dojutsu) es puro y no conoce red ni MC-cliente (devuelve un `EyeMenuView`); el
  `EyeMenuHandler` (network/handler) es el glue. `ClientEyeMenu` sin imports de MC-cliente (inocuo en servidor).
  `AbilitySelectScreen` solo se referencia desde `KeyBindings` (client-only, initClient).
- **Anti-spam** solo en la seleccion (mutacion); el abrir es solo lectura. `forget` al desconectar. Claves de
  idioma anadidas (keybind, titulo, "sin ojo", 21 habilidades de los ojos piloto).

**Autorrevisión:** el cliente nunca decide gameplay (la vista y la validacion son del servidor); la Screen abre
aunque no haya ojo (muestra "No active dojutsu") — evita necesitar sincronizar el ojo activo solo para el keybind.
Consistencia SOLID/Clean: SRP (servicio puro vs. handler glue vs. Screen), sin duplicacion (reusa el puerto
`NetworkService`, el patron de cache read-only y el de payload validado).

**Validación:** `./gradlew build` multiloader **verde**; **596 tests** (+6: vista con/sin ojo, seleccion
valida/ajena/sin-ojo/repetida). **Servidor y payloads validados en runtime** en NeoForge y Fabric (los 3 payloads
del menu se registran, arranque limpio, 0 ERROR). El **end-to-end de la GUI** (pulsar N, ver el menu, seleccionar)
exige un **cliente interactivo** no automatizable headless → check manual. **Siguiente: DJT-118** (interfaz
`EyeAbility` + habilidad piloto **Amaterasu** vía `AbilityAnchor`; ejecuta la `selectedAbility` y consume strain).

---

## 2026-07-19 · F5/DJT-118 — `EyeAbility` + piloto Amaterasu (abre EP-EYE-ABILITIES)

Sexto ticket de F5, primera **habilidad ocular** ejecutable; establece la plantilla del catálogo `[S05]`.

**Verificación contra el datapack (regla 16):** Amaterasu (`sharingan/mangekyo/sasuke/amaterasu` + `summon` +
`cost`): **40 chakra** (`if score chakra matches 40..`), **+10 eye strain** al usar (`cost`: `unless
wearing_eternal add d.eye_strain 10` → el ojo **eterno EMS queda exento**), y coloca el fuego negro **anclado**
donde apunta (`anchored eyes` → summon del armor stand `d.amaterasu` que quema entidades a `distance 0..3`).

**Diseño (patrones existentes):**
- `dojutsu/ability/`: **`EyeAbility`** (interfaz: `chakraCost`/`strainCost`/`execute(EyeAbilityContext)`),
  **`EyeAbilityRegistry`** (id→clase, en código —las habilidades son clases con lógica propia, no datos+familia
  como los jutsus—; mismo patrón que `JutsuEffectRegistry`), **`EyeAbilityService`** (pipeline: `resolveCast`
  puro —ojo activo + `selectedAbility` registrada— + glue: consume chakra todo-o-nada, aplica fatiga
  (`EyeStrainService.addStrain`, **0 si el ojo es eterno**), ejecuta, sincroniza).
- **`AmaterasuAbility`**: 40/10; `caster.pick(20)` (raycast a donde apunta) → **`AbilityAnchor`** (F4/DJT-071,
  **no armor stand** — RA-3) con tick-callback que incendia (`setRemainingFireTicks`) y daña
  (`hurt(indirectMagic)`) a las entidades en radio 0..3; el **daño lo acotan las invuln-frames vanilla** (~cada
  10 t) sin temporizador propio; partículas de llama para verlo. Ajuste fino de daño/duración → balance (F10).
- **Disparo**: keybind **R** → `UseEyeAbilityPayload` (C2S marcador) → `EyeAbilityService.cast` lee la
  `selectedAbility` real (DJT-117) y valida (el cliente no decide, `[ADD/07]`). Anti-spam + `forget` al
  desconectar. Clave de idioma del keybind añadida.
- **Cierra el bucle de F5**: el menú (DJT-117) selecciona → R ejecuta → consume chakra y **sube el strain**
  (DJT-116, que hasta ahora no tenía emisor, como `addAffinityXp` antes de F4).

**Autorrevisión:** `AmaterasuAbility.execute` no valida recursos (lo hace el pipeline). `EyeAbilityService.register`
toca la red → el test prueba `EyeAbilityRegistry` directamente (sin MC). SOLID/Clean: SRP (contrato/registro/
pipeline/habilidad separados), sin duplicación (reusa `AbilityAnchor`, `ChakraService`, `EyeStrainService`,
`NetworkService`, `EyeState.selectedAbility`).

**Validación:** `./gradlew build` multiloader **verde**; **602 tests** (+6: `resolveCast` sin ojo/sin selección/
no registrada/ok, costes de Amaterasu, registro). **Servidor y payload validados en runtime** en NeoForge y Fabric
(arranque limpio, 0 ERROR). El **cast in-game** (con Mangekyō activo, seleccionar Amaterasu en el menú N, pulsar R
→ fuego negro anclado, −40 chakra, +10 strain) exige un **cliente interactivo** no automatizable headless → check
manual. **Siguiente: DJT-119+** (resto de habilidades clonando la plantilla; luego Susanoo y chakra vision).

---

## 2026-07-19 · F5 · Andamiaje: comando de depuración `/dojutsudojutsu` (QA del sistema de ojos)

Comando temporal para probar in-game todo F5 sin esperar las mecánicas time-gated (mismo patrón que
`/dojutsunatures`, `/dojutsuclans`…): `get`, `activate <eye>` (fija ojo activo + despierta su familia →
probar menú **N** y habilidades **R** al instante), `deactivate`, `use <family> <level>` (dispara la evolución),
`strain <0-100>` (probar weakness/blindness/apagado), `eternal <bool>` (EMS: exención de fatiga y ceguera/apagado).
Muta solo por la puerta `PlayerNinjaData.setEye`; ids por nombre. Registrado en `DojutsuMod` (11º comando debug).
`./gradlew build` verde (602 tests); servidor NeoForge arranca con el comando registrado, 0 ERROR. Se retirará
con el resto del andamiaje cuando el sistema de ojos sea plenamente obtenible in-game (despertar real + assets).

---

## 2026-07-19 · F5/DJT-119 (lote 1) — Más habilidades oculares (empuje/atracción)

Primer lote del `#plantilla` DJT-111+: clona la plantilla de Amaterasu (DJT-118) para 3 habilidades más,
cubriendo los efectos **novedosos de manipulación de velocidad** que el diseño destaca, en dos ojos.

**Verificación de costes (regla 16), de `<ability>/cast: d.chakra matches N..`:**
- **Vacuum Palm** (Byakugan): 40 chakra — empuje **dirigido** (en la dirección de apuntado) + daño.
- **Shinra Tensei** (Rinnegan): 600 chakra (`rinne_sharingan/shinra_tensei/cast`) — empuje **AoE** (radial, lejos
  del lanzador) + daño. El datapack empuja con explosiones de `tnt_minecart`; aquí impulso directo (equivalente,
  sin destruir terreno).
- **Bansho Ten'in** (Rinnegan): 360 chakra — **atracción** AoE (hacia el lanzador), distance 0..5 del datapack.
- **strain 0** en las tres: sus `cost.mcfunction` no añaden `eye_strain` (verificado en Bansho/Deva). Amaterasu
  (+10) sigue siendo la excepción.

**Diseño:** helper package-private **`EyeAbilityEffects`** (iteración de objetivos + `impulse` [`setDeltaMovement`
+ `hurtMarked` para que valga sobre **jugadores**, cuyo movimiento controla el cliente] + `damage`), sin duplicar
entre habilidades. Cada habilidad es una clase que implementa `EyeAbility` y se registra en
`EyeAbilityService.register` con su id (== el del `abilities` de la `EyeDefinition` y la `selectedAbility` del
menú). Ajuste de fuerza/daño/alcance → balance (F10).

**Validación:** `./gradlew build` multiloader **verde**; **603 tests** (+1: costes verificados de las 3). Servidor
NeoForge y Fabric arrancan limpios con las habilidades registradas (los 2 ERROR de Log4j de un arranque fueron
un **bloqueo de fichero de log por un proceso residual**, no del mod; el arranque limpio lo confirma). El **cast
in-game** (menú N → seleccionar → R) exige cliente interactivo → check manual (atajo: `/dojutsudojutsu activate
rinnegan` → N → Shinra Tensei → R). **Siguiente: más lotes de habilidades; luego Susanoo (DJT-12x) y chakra
vision (DJT-12x) cierran F5.**

---

## 2026-07-19 · F5/DJT-119 (lote 2) — Habilidades del Ketsuryugan (efectos de estado)

Segundo lote del `#plantilla`: 3 habilidades del Ketsuryugan, probando que la plantilla escala a **efectos de
estado** (potion effects) además de la manipulación de velocidad del lote 1. **Costes Y strain verificados**
(`<ability>/cost`):
- **Blood Eruption** (120 chakra / +8 strain): daño mágico (`MobEffects.HARM` amp 1) a la entidad **más cercana**
  (radio 10; `sort=nearest limit=1` del datapack).
- **Iron Blood Fist** (80 / +4): **auto-buff** de Fuerza II (`DAMAGE_BOOST`), la habilidad de tipo buff del lote.
- **Rising Blood Spear** (100 / +14): daño mágico **en área** (HARM amp 0) a donde apunta el lanzador.

**Diseño:** `MobEffects.HARM` (instant_damage) **ya invierte** su signo para los no-muertos en vanilla (los cura),
reproduciendo el `if type=#undead run instant_health` del datapack **sin ramas**. Helper `nearestLiving` añadido a
`EyeAbilityEffects`. **8 habilidades** implementadas en total. Ajuste de daño/duración → balance (F10).

**Validación:** `./gradlew build` multiloader **verde**; **604 tests** (+1: costes y strain de las 3). Servidor
NeoForge y Fabric arrancan limpios con las habilidades registradas.

**Incidente de entorno (no del código):** un arranque de Fabric crasheó con "Failed to initialize server" /
"another process has locked a portion of the file". Causa: **procesos JVM de servidores de run zombie** de
arranques solapados de esta sesión retenían `fabric/run/world/session.lock` y los logs. El filtro de kill buscaba
`neoforge\run`/`fabric\run` en el CommandLine, pero el JVM real del servidor se identifica por
`-Darchitectury.main.class` / `--add-opens=java.base/java.util`. Tras matar los 6 zombies + borrar el
`session.lock`, Fabric arrancó limpio (0 ERROR). NeoForge arrancaba bien todo el tiempo con el mismo binario =
confirmación de que era ambiental. **Regla:** un crash "Failed to initialize server" SIN clases del mod en el
stack es ambiental (lock/mundo), no del código.

---

## 2026-07-20 · F5/DJT-119 (lote 3) — Habilidades: genjutsu, teleport, melé AoE

Tercer lote del `#plantilla`: 3 habilidades en 3 ojos, cubriendo **tipos de efecto nuevos**. Costes/strain
verificados (`<ability>/cost` / `cast`):
- **Tsukuyomi** (Mangekyō, 100 chakra / **+30 eye strain** — el más caro, exento con ojo eterno): genjutsu de
  ilusión al más cercano — `slowness`(inmoviliza)+`blindness`+`mining_fatigue`+`HARM` (fiel a
  `.../tsukuyomi/*`).
- **Amenotejikara** (Rinnegan, 600 / 0): **teleport/intercambio** — si apunta a una entidad, swap de posición;
  si no, blink al punto de mira (`teleportTo`).
- **Eight Trigrams 64 Palms** (Byakugan, 60 / 0): golpe **melé AoE** — `HARM` amp 1 a las entidades en radio 5
  + auto-`slowness` (la postura enraizada del datapack).

**Diseño:** las 3 clonan la plantilla `EyeAbility`+`EyeAbilityService`. Confirma el **patrón de strain** (Mangekyō
y Ketsuryugan añaden fatiga; Byakugan y Rinnegan no). **10 habilidades** implementadas: la plantilla ya cubre
fuego anclado, empuje/atracción/dirigido, daño mágico single/AoE, auto-buff, genjutsu multi-debuff y teleport.

**Nota (deuda del pipeline):** `cast` consume chakra/strain **antes** de `execute`; una habilidad de objetivo
único sin objetivo gasta igual el coste. Un refund "Nothing nearby" (como `canApply`/`NO_TARGET` de los jutsus,
DJT-074) es una mejora futura del pipeline de habilidades.

**Validación:** `./gradlew build` multiloader **verde**; **605 tests** (+1: costes y strain de las 3). NeoForge y
Fabric arrancan limpios (0 ERROR) — esta vez sin el incidente de lock (procesos de run detenidos con el filtro
correcto `architectury.main.class`/`--add-opens`). **Siguiente: más lotes; luego Susanoo (DJT-12x) y chakra
vision (DJT-12x) cierran F5.**

---

## 2026-07-20 · F5/DJT-119 (lote 4) — Habilidades: explosión, melé fuerte, gravedad vertical

Cuarto lote del `#plantilla`: 3 habilidades más, costes/strain verificados (`<ability>/cost`|`cast`):
- **Exploding Human** (Ketsuryugan, 200 chakra / **+20 strain**): daño mágico devastador (`HARM` amp 2 = Harming
  III) al más cercano + partícula de explosión. El datapack marca hasta 3 y detona; aquí detonación inmediata.
- **Eight Trigrams 128 Palms** (Byakugan, 80 / 0): versión superior de las 64 Palms — `HARM` amp 2 (vs amp 1) a
  las entidades en radio 5 + postura enraizada.
- **Chibaku Tensei** (Rinnegan, 600 / 0): gravedad **vertical** — `LEVITATION` + `HARM` amp 1 en la zona (el
  datapack invoca un ancla a 20 bloques y arrastra hacia ella). Distinto de la atracción horizontal de Bansho.

**13 habilidades** implementadas en total. Confirma de nuevo el patrón de strain (Ketsuryugan sí; Byakugan/
Rinnegan no). Sin novedad de diseño (clones de la plantilla). **Validación:** `./gradlew build` multiloader
**verde**; **606 tests** (+1: costes/strain de las 3). NeoForge y Fabric arrancan limpios (0 ERROR), sin incidente
de lock (servidores detenidos con el filtro `architectury.main.class`/`--add-opens`). **Siguiente: seguir el
roster o pasar a Susanoo/chakra vision (DJT-12x) para cerrar F5.**

## 2026-07-21 · F5/DJT-119 (lote 5) — Habilidades: proyectil, defensa, 1ª del Tenseigan

Quinto lote del `#plantilla`: 3 habilidades más, costes/strain verificados (`<ability>/cost`|`cast`). Este lote
estrena **3 tipos de efecto nuevos** en la plantilla:
- **Asura Path** (Rinnegan, 450 chakra / 0 strain): 1ª habilidad de **proyectil** — lanza un `NinjaProjectile` real
  (el proyectil de F4/DJT-070) con `withImpactCallback`; al golpear un `LivingEntity` le aplica daño mágico
  indirecto y da `resistance` al lanzador (fiel a `asura/cast`, que da resistencia y dispara el misil-armorstand).
- **Preta Path** (Rinnegan, 150 / 0): 1ª habilidad **defensiva** del catálogo — buff de `absorption` (amp 2) +
  `damage_resistance` (amp 1) 200 ticks sobre el lanzador. Reinterpreta la barrera de absorción de chakra ajeno.
- **Truth-Seeking Orbs** (Tenseigan, 300 / 0): 1ª habilidad del **Tenseigan** — `HARM` amp 2 (Harming III) a las
  entidades en radio 5 del punto de mira. Coste 300 = lo que consume `truth_seeking_orb/summon` (el datapack lo
  **gatea** a 600 de disponibilidad; se usa el valor consumido).

**16 habilidades** implementadas en total (la plantilla ya cubre 9+ tipos de efecto: fuego-ancla, empuje/atracción/
dirigido, daño mágico single/AoE, auto-buff, genjutsu, teleport, gravedad, **proyectil**, **defensa**). Patrón de
strain confirmado (Rinnegan/Tenseigan sin fatiga). **Validación:** `./gradlew build` multiloader **verde**;
**607 tests** (+1: costes/strain de las 3). NeoForge y Fabric arrancan limpios (`Ojos cargados: 7`, 0 ERROR reales),
sin incidente de lock (servidores detenidos con el filtro `architectury.main.class`/`--add-opens`). **Siguiente:
seguir el roster o pasar a Susanoo/chakra vision (DJT-12x) para cerrar F5.**

## 2026-07-21 · F5/DJT-119 (lote 6) — Sharingan (stun + copia) y canalización; el pipeline gana cooldown

Sexto lote: **cierra el catálogo declarado** de los 7 ojos salvo `susanoo` y `tenseigan_chakra_mode` (los dos
`toggle`, que van con `ToggleableMode` en DJT-12x).

**Hallazgo que obligó a tocar el contrato:** verificando los costes salió que el `sharingan/cost.mcfunction` es el
goteo **pasivo** del ojo activo, **no** el coste de sus habilidades — `stun/cast` y `copy_jutsu.mcfunction` no
cobran chakra. El datapack las gatea por **cooldown** (`scoreboard players set @s d.sharstun_cd 200`). Así que
`EyeAbility` gana **`cooldownTicks()`** (default 0, el resto del catálogo se autolimita por chakra) y
`EyeAbilityService` una puerta de cooldown por **(jugador, habilidad)**, evaluada **antes** de cobrar chakra y
sembrada tras `execute`; `forget` la limpia al desconectar. Sin ella una habilidad de coste 0 sería spameable.

- **Genjutsu Stun** (Sharingan, 0 chakra / 0 strain / cd 200t): 1ª habilidad del **Sharingan** y primer **stun
  duro** — `slowness` amp **255** (inmovilización total) + `mining_fatigue` amp 3 durante 100 ticks al más cercano
  en radio 10; la `blindness` solo a **no jugadores**, fiel al `unless predicate dojutsu:player/is_player`.
- **Copy Jutsu** (Sharingan, 0 / 0): la más singular del catálogo — no produce efecto de combate, **aprende un
  jutsu**, y es el **único puente entre F5 y F4**. Consume `LastCastRegistry` (F4/DJT-079), que se construyó
  explícitamente como base de esta copia: casts vivos, en la dimensión del observador, radio 20. Exige **mano
  vacía** (fiel a "Hand not empty"). Al copiar hace `withKnown` + entrega el `JutsuItem` (= `give/jutsu/<id>`).
  **Corrige S06-R6**: el `d.sharingan_seen` del datapack no caducaba —el jutsu visto se recordaba para siempre—;
  aquí el registro expira.
- **Kinrin Tensei Baku** (Tenseigan, **400** / 0 — verificado: `cast` exige `matches 400..` y resta 400): 1ª
  **canalizada con auto-raíz** — `slowness`+`jump_boost` amp 255 al lanzar, limpiados al detonar; el orbe avanza
  lento (el datapack va a 0.2 por paso) y aplica HARM III en radio 5.

**19 habilidades** en total. **Validación:** `./gradlew build` multiloader **verde**; **610 tests** (+3: costes/
strain del lote, cooldown por defecto 0, y la puerta pura `isOnCooldown`). NeoForge y Fabric arrancan limpios
(`Ojos cargados: 7`, 0 ERROR reales), sin incidente de lock. **Siguiente: Susanoo y chakra vision (DJT-12x)
cierran F5.**

## 2026-07-21 · F5/DJT-120 — Susanoo: el primer modo activable del proyecto

El Susanoo `[S24]` estrena el framework **`ToggleableMode`** (patrón 2 del ADD), que existía desde F1 **sin un
solo consumidor**. Confirma que su único automatismo —"coste impagable → castigo + apagado"— es exactamente lo
que hace el datapack (`if no_chakra run deactivate`), y deja el montaje que clonarán sage (S08), sellos (S10),
puertas (S11), SOAH (S12) y formas de jinchūriki (S09).

**Lo que dijo el datapack y no era lo esperable:**
- **Sostenerlo es más barato cuanto mayor el nivel:** 6 chakra cada 20t en Ribcage frente a 1 cada 80t en
  Perfect; la fatiga baja igual (3→1). Lo que sube con el nivel es la protección (`resistance` y
  `fire_resistance` con amplificador `nivel-1`). Es la maestría del portador, no un error de lectura.
- **`slowness` solo en los niveles 3 y 4** (Armored y Humanoid): las etapas que lastran.
- **El EMS paga tarifa plana:** con `wearing_eternal` se salta *todo* el bloque de coste por nivel y aplica una
  sola línea — 0 chakra y +1 de fatiga cada 160t, sea cual sea el nivel.
- **El cobro es por pulsos** (`d.susanoo_time`), no por tick: se decrementa un temporizador y solo se cobra al
  vencer, con el intervalo del nivel.
- **Los niveles 4, 5 y 6 son inalcanzables** en el datapack: el uso solo se acumula `unless susanoo_lvl_3p`, así
  que sus `level/set_N`, costes y efectos son código muerto. Se trata como **defecto de S24** (regla 16) y aquí
  la maestría sube hasta 6 — que es lo que la propia tabla del datapack describe.

**Montaje:** `SusanooCostTable`+`SusanooTier` (dominio puro, tabla verificada) · `SusanooMode` (el ciclo:
`onActivate` veta si falta el chakra mínimo, `onTick` aplica el aura, `onCost` cobra por pulsos, y el framework
apaga si no se paga) · `SusanooContext` (costura estrecha: el modo nunca ve Minecraft, así que **el ciclo entero
se testea sin arrancar MC**) · `SusanooService` (glue: contexto sobre `ServerPlayer`, tick en
`TickPhase.DOJUTSU`, maestría por uso con XP y mensaje de subida) · `SusanooState` (**sub-estado propio** de
`PlayerNinjaData` —S24 no es S05—, persiste solo nivel+uso).

**Dos decisiones de encaje:** (1) **sin tecla nueva** — `susanoo` ya es una habilidad declarada del Mangekyō, así
que `SusanooAbility` lo enciende desde el menú ocular + R, con coste 0 (el chakra mínimo de 5 es **puerta**, la
veta `onActivate`; el coste real es por pulso) y el cooldown 14t del `activate`. (2) El **encendido no se
guarda**: arranca apagado en cada sesión, como `check_deactivate` lo apaga al perder el ojo; lo que sería injusto
perder al reconectar es el nivel, y eso sí persiste.

**Validación:** `./gradlew build` multiloader **verde**; **636 tests** (+26: ciclo completo del modo con contexto
falso —veto, aura, pulsos, caída por chakra agotado, EMS, alternancia—, tabla verificada nivel a nivel, y
normalización del sub-estado). NeoForge y Fabric arrancan limpios (`Ojos cargados: 7`, 0 ERROR reales).
**Siguiente: el avatar del Susanoo (DJT-121) y la chakra vision (DJT-125) cierran F5.**

## 2026-07-21 · F5/DJT-121 — Avatar del Susanoo y escalera de etapas (+ QA de niveles)

**Antes, el subcomando de QA** que faltaba para validar DJT-120 en el juego: `/dojutsudojutsu susanoo level <1-6>`
(recorre la tabla entera sin esperar los 32000 ticks de uso por nivel) y `susanoo use <n>` (para ver la subida de
nivel al instante); el `get` ahora muestra también nivel, uso y si está activo.

**El avatar es un `AbilityAnchor`, no un tipo de entidad nuevo.** El ancla de F4/DJT-071 ya se diseñó como "base
de las habilidades ancladas de F5", y su contrato contempla literalmente este caso: *"un sistema que necesite un
ancla mientras el modo esté activo la descarta él mismo al desactivar"*. **Corrige RA-3**: el datapack usaba un
`armor_stand` tageado `d.narr` con un `knowledge_book{CustomModelData:<personaje><etapa>}` en la cabeza, que
quedaba colgado si su limpieza no corría. Aquí la caducidad es por construcción y el servicio lo descarta en los
tres caminos: al apagar, al **caer por chakra agotado** (el apagado no pasa por `deactivate`) y al desconectar.

**Etapa ≠ nivel** — es la separación del propio datapack: `set_model` mira `susanoo_stg` y `effects` mira
`susanoo_lvl`. Aquí igual: la **etapa** decide el tamaño de la silueta (crece de 2,5 a 8 bloques), el **nivel**
decide coste y protección. La etapa es estado de ejecución; la maestría persiste.

**La escalera** (`advance.mcfunction`): cada pulsación hace crecer una etapa con tope en el nivel dominado.
**Divergencia consciente (regla 16):** al llegar al tope el datapack no hacía nada —se apagaba desde el menú o al
perder el ojo— y aquí la siguiente pulsación **lo apaga**, porque con una sola tecla una escalera sin salida
dejaría al jugador sin forma de bajarse. La decisión (`SusanooService.decide`) se extrajo **pura** y está testeada.

**Alcance honesto:** esto entrega la **presencia** del avatar (entidad, seguimiento, silueta creciente, despawn
garantizado), **no sus modelos 3D**. Los siete modelos por personaje (`CustomModelData` 1000..7000 + etapa) son
**trabajo de assets** aún sin portar, como en su día lo fueron los de los ítems de jutsu; hasta entonces la
silueta se dibuja con partículas, que es como se representan el resto de entidades del mod (ninguna tiene
renderer todavía).

**Validación:** `./gradlew build` multiloader **verde**; **641 tests** (+5: la escalera pura — manifestar,
crecer, apagar en el tope, y el estado imposible etapa>nivel que no debe dejarla sin salida). NeoForge y Fabric
arrancan limpios (`Ojos cargados: 7`, 0 ERROR reales; los `Unable to delete latest.log` son rotación de logs).
**Siguiente: la chakra vision (DJT-125) cierra F5.**

## 2026-07-21 · F5/DJT-125 — Chakra vision (glow nativo por relación) — CIERRA LA LÓGICA DE F5

Última pieza de F5. La chakra vision resalta las entidades cercanas (radio 30) coloreadas por su relación con el
observador. El reto era **RB-3**: hacerlo sin el `execute at @e[type=#tag] run particle` por-tick-y-por-categoría
del datapack.

**Solución: glow nativo + equipos de scoreboard.** Un `PlayerTickSystem` (fase `DOJUTSU`) reescanea **cada 10
ticks** (no cada tick) el entorno de cada jugador con vision y marca las entidades con el efecto vanilla
`GLOWING` + las mete en un **equipo** cuyo color pinta el contorno. El cliente dibuja el contorno por su cuenta —
así que **no hace falta `ChakraVisionRenderer`** (que el spec sugería): el contorno nativo de vanilla es
exactamente lo que RB-3 quería y sale gratis en ambos loaders, sin código de render del mod. Un barrido retira
del equipo lo que ya nadie renueva; el glow caduca solo (TTL 30t). Divergencia asumida: el glow es **global** (lo
ven todos), no `force @s` como las partículas del datapack — el precio de no usar selector por tick.

**Clasificación estática** (`ChakraVisionRelations`, dominio puro): traducción directa de los 4
`tags/entity_types/chakra_highlights/*` (special naranja / friendly verde / neutral amarillo / hostile rojo). Un
tipo no listado no se resalta, como el datapack.

**Disponibilidad data-driven** (nuevo en `EyeDefinition`: `chakraVision` + `chakraVisionUseLevel`):
byakugan/mangekyo/rinnegan/tenseigan la dan siempre; el **Sharingan solo maduro** — 3 tomoe, uso **≥216000**
(verificado: `sharingan_use_level_3` = 216000..); Ketsuryugan **no**. Así "Sharingan base sin vision" sale de un
número real, no inventado (regla 15).

**Toggle:** nueva tecla **C** → `ToggleVisionPayload` (C2S) → invierte `VisionState.chakraVisionOff`, que
**persiste** (fiel a `d.no_cv`). La vision está **encendida por defecto** con un ojo que la da; el servidor decide
si aplica (el cliente solo manda la intención). `VisionState` entra como sub-estado de `PlayerNinjaData`.

**Validación:** `./gradlew build` multiloader **verde**; **651 tests** (+10: clasificación por categoría, tipos no
etiquetados, la puerta pura `shouldHighlight`, y `grantsChakraVision` sobre los JSON reales —Sharingan maduro sí /
base no, Ketsuryugan no—). NeoForge y Fabric arrancan limpios (`Ojos cargados: 7`, 0 ERROR reales).

**F5 (Poderes oculares) queda COMPLETADA en lógica** (DJT-113…125). Lo único pendiente son los **modelos 3D del
Susanoo por personaje** (trabajo de assets). Próximo: cerrar F5 (handoff) y abrir **F6 (modos de potenciación:
sage + sellos + puertas + SOAH)**, que reutiliza el framework `ToggleableMode` que el Susanoo estrenó.

## 2026-07-21 · F5 (cierre de flecos) 1/N — `tenseigan_chakra_mode` (última habilidad declarada)

Antes de F6, el usuario pidió cerrar los flecos de F5. Triaje: **código** (tenseigan_chakra_mode, refund "sin
objetivo", avisos de fatiga en chat, EMS/eternal manual) vs **fuera de alcance** (modelos 3D del Susanoo = assets;
"colisión defensiva" = el datapack usa el efecto `resistance`, verificado en `effects.mcfunction`, **no** una
hitbox → ya implementado fielmente, añadirla sería inventar).

**Fleco 1: `tenseigan_chakra_mode`** — la única habilidad declarada (en `tenseigan.json`) que faltaba. Es un
**modo toggle**, así que es el **2º consumidor de `ToggleableMode`** tras el Susanoo. Verificado contra
`tenseigan/chakra_mode/main.mcfunction`: mientras se sostiene da **vuelo** + buffs (Fuerza II, Velocidad II, Salto
IV, Resistencia II), cuesta **10 chakra cada 200 ticks** (`tenseicm_cc`), y **cae si el chakra baja de 19**
(`unless chakra matches 19..`). Sin fatiga (Tenseigan). Piezas: `domain/tenseigan/{TenseiganChakraMode,
TenseiganChakraModeContext}` (dominio puro → ciclo testeable sin MC) + `dojutsu/tenseigan/…Service` (glue: tick en
`DOJUTSU`, gestión de vuelo con guarda de creativo/espectador) + `TenseiganChakraModeAbility` (toggle desde el
menú + R, sin tecla nueva). El encendido es de ejecución; el vuelo se retira al apagar, al caer por chakra y al
desconectar. **El catálogo declarado de habilidades oculares queda COMPLETO: 21** (DJT-119+ pasa de 🔄 a ✅).

Anotado para **F6/EP-TOGGLE-FRAMEWORK**: es el 2º servicio que replica el bucle "tick el modo → si cae, limpia";
ahí se extraerá un arnés compartido para sage/sellos/puertas/SOAH.

**Validación:** `./gradlew build` multiloader **verde**; **658 tests** (+7: ciclo del modo con contexto falso —veto,
aura+vuelo, pulso, caída por umbral, alternancia—). NeoForge y Fabric arrancan limpios (`Ojos cargados: 7`, 0 ERROR
reales). **Siguiente fleco: refund "sin objetivo" en el pipeline de habilidades oculares.**

## 2026-07-21 · F5 (cierre de flecos) 2/N — Refund "sin objetivo" (no_cast_nby)

**Fleco 2:** el pipeline ocular cobraba chakra/fatiga **antes** de `execute`, así que una habilidad de objetivo
único sin blanco malgastaba el coste. El datapack refunda con `no_cast_nby` → *"Nothing nearby"* (comprueba el
objetivo **antes** de correr `cost`).

**Verificación (regla 16):** busqué `no_cast_nby`/"Nothing nearby" en todo `functions/dojutsu`. De **nuestro**
catálogo lo llevan **solo tres**: `ketsuryugan/blood_eruption`, `ketsuryugan/exploding_human` y `sharingan/stun`
(= genjutsu_stun). **Tsukuyomi NO lo lleva** (aunque sea caro y de objetivo único) — así que, fiel al datapack,
**no** se le añade refund.

**Diseño (refleja el `canApply`/`NO_TARGET` del pipeline de jutsus, DJT-074):** `EyeAbility` gana
`default boolean canApply(ctx) { return true; }` — precondición de "hay algo que hacer". El pipeline la evalúa
**tras el cooldown y antes de cobrar**; si es `false`, muestra "Nothing nearby" (actionbar) y aborta **sin
consumir** chakra ni fatiga. Las tres habilidades la overridean con "hay una entidad en rango". Para que
`canApply` y `execute` no diverjan, extraje en cada una un `target(ctx)` privado que ambas usan (misma búsqueda,
mismo centro/radio 10). Los AoE, auto-buff, proyectil y punto-de-mira se quedan con el default `true` (siempre
aplican).

**Simplificación anotada:** el datapack pone un cooldown corto (10t) al fallar; aquí no se pone cooldown en el
fallo (el rate-limit de 200 ms ya evita el spam de reintento). No afecta al gameplay.

**Validación:** `./gradlew build` multiloader **verde**; **659 tests** (+1 de contrato: `canApply` default `true`;
el refund real de las tres es glue con MC y se valida en runtime). NeoForge y Fabric arrancan limpios
(`Ojos cargados: 7`, 0 ERROR reales). **Siguiente fleco: avisos de fatiga en chat (umbrales 25/50/75/90/99).**

## 2026-07-21 · F5 (cierre de flecos) 3/N — Avisos de fatiga en chat (esw_*)

**Fleco 3:** el `EyeStrainService` (DJT-116) dejó los avisos de fatiga como "presentación diferida" (lo dice su
propio javadoc). Este fleco los implementa, fiel a `eye_strain/main.mcfunction`.

**Mecánica verificada:** al entrar en una banda de fatiga se muestra `Eye Strain: N%` **una sola vez** (anti-spam
con los flags `esw_25/50/75/90/99`), con un **color por banda** y un `player.hurt` tenue (vol 0.1, pitch 0.65).
Bandas y colores (de los predicates `stage_1..4`/`99`): **25-49 verde, 50-74 amarillo, 75-89 oro, 90-98 rojo, 99
rojo oscuro**. El flag de una banda se limpia al **caer por debajo de su suelo** (así, subir otra vez re-avisa), y
todos se limpian **sin ojo activo** (`no_dojutsu`). A 100 no hay banda: el **force_deactivate** avisa aparte.

**Diseño:** decisión pura `strainWarningFloor(strain)` → suelo de la banda (0 = sin banda), testeable sin MC. El
glue `warnStrain(player, strain, eyeActive)` lleva el set "ya avisado" por jugador (**ejecución, no guardado**:
se olvida al desconectar vía `forgetWarnings`, divergencia menor —el datapack persiste los tags `esw_*`, aquí
reconectar puede re-avisar una vez—). Se llama tras `applyEffects`, con la fatiga ya regenerada del tick.
**Bonus:** el mensaje de force_deactivate ahora muestra la **2ª línea** del datapack `(Your Eye Strain is at N%)`,
que faltaba.

**Validación:** `./gradlew build` multiloader **verde**; **661 tests** (+2: los cortes de banda 24→99 y que 100 no
tiene banda). NeoForge y Fabric arrancan limpios (`Ojos cargados: 7`, 0 ERROR reales). **Último fleco: EMS/eternal
manual (volver eterno el Mangekyō, `ems_req` = uso ≥864000).**

## 2026-07-21 · F5 (cierre de flecos) 4/4 — EMS/eternal manual — CIERRA TODOS LOS FLECOS DE F5

**Fleco 4 (último):** el EMS (Eternal Mangekyo Sharingan) era una **acción manual** del datapack que no se podía
hacer aún. En el datapack se dispara con las **herramientas quirúrgicas** (`items/surgical_tools/implant_ems` →
`eternal/awaken` → `try_give`); aquí es una **acción del menú ocular**, server-side y validada.

**Requisitos verificados (regla 16):** ojo activo **eternalizable** (`eternalRequirements` no vacío = el Mangekyō),
no eterno ya, **clan** `otsutsuki_uchiha`, **uso ≥864000** (`ems_req`) y **Medical Ninjutsu ≥150** (`d.medical`, la
puerta de las herramientas). **Bonos** (`try_give`): +60 max_chakra, +150 ninja_xp, +78000 susanoo_use.

**El matiz de modelado que expuso el fleco:** `ems_req` es sobre `d.sharingan_use` (contador **continuo** del
linaje). En nuestro modelo colapsado, el Mangekyō es familia propia y —al ser terminal sin aristas— **no
acumulaba uso**, así que el 864000 era inalcanzable. Solución: puse `use_level: 864000` en las
`eternalRequirements` del Mangekyō y extendí `EvolutionService` para **acumular uso también en los ojos con un
uso-gate eterno** (`hasUseGatedEternal`). Divergencia consciente documentada: el uso es de la familia Mangekyō
(cuenta desde que se alcanza el Mangekyō), no el `sharingan_use` continuo — el número es fiel, el origen del
conteo difiere.

**Montaje:** `EternalAwakeningService` (decisión pura `evaluate` → `AwakenOutcome` con las 6 salidas, testeable
sin MC; glue `tryAwaken` que aplica bonos y avisa) · `AwakenEternalPayload` (C2S) · botón **"Awaken Eternal
Mangekyo"** en el menú ocular (`AbilitySelectScreen`), que se muestra con cualquier ojo activo y lo **valida el
servidor** (mensaje si no procede) · `SusanooState.plusUse(N)` (puro) para el bono de +78000 aplicando las subidas
de nivel. El flag `EyeState.eternal` (que ya eximía de fatiga en habilidades y Susanoo) por fin se **enciende
por acción del jugador**.

**Validación:** `./gradlew build` multiloader **verde** (incluye el cliente del botón nuevo); **673 tests** (+12:
las 6 salidas de `evaluate`, `plusUse` con subidas de nivel/tope, y que el Mangekyō eternalizable acumula uso).
NeoForge y Fabric arrancan limpios (`Ojos cargados: 7`, 0 ERROR reales).

**TODOS LOS FLECOS DE F5 CERRADOS** (tenseigan_chakra_mode, refund "sin objetivo", avisos de fatiga, EMS manual).
Único pendiente de F5: los **modelos 3D del Susanoo** (assets). **Listo para F6** (sage + sellos + puertas + SOAH),
que reutiliza `ToggleableMode` — ya con 2 consumidores (Susanoo, Tenseigan Chakra Mode) y el arnés a extraer en
`EP-TOGGLE-FRAMEWORK`.

## 2026-07-21 · Roster de ojos — lote 1: Mangekyō por personaje (variante aleatoria)

A petición del usuario, antes de F6 se abre el **roster de ojos diferido** (los per-character del datapack que
DJT-113 dejó para "tickets posteriores"). Es un **épico multi-lote**; este es el lote 1: el **framework de
variante aleatoria + los 8 Mangekyō por personaje** como nodos data-driven.

**El datapack elige el Mangekyō al azar** al despertarlo (`mangekyo_rng`, una loot table → obito/itachi/sasuke/
indra/madara/shisui/fugaku/shin). Se reproduce con un **pool de variantes** en la arista de evolución: `EyeEvolution`
gana `variants` (opcional), y `EvolutionService.evaluate` —ahora con `RandomGenerator` inyectado, como el 50/50 de
`AwakeningService`— elige una variante **al azar entre las que existen** en el registro. `sharingan.json` declara
las 8 variantes en su arista al Mangekyō.

**8 eye JSONs** (7 nuevos + itachi), familia mangekyo, chakra vision, `eternalRequirements` (EMS) clonados. Rosters
verificados (regla 16, de cada `<char>/main.mcfunction` + todos con Susanoo por `get_id`): itachi
(amaterasu/tsukuyomi/susanoo ✅), obito (kamui), sasuke (amaterasu/flame_control), madara (tengai_shinsei), indra
(hinokagutsuchi), shisui (kotoamatsukami), fugaku (tsukuyomi ✅), shin (chakra_blades/phase_shift) — todos +susanoo.

**Alcance honesto:** las habilidades **compartidas** (amaterasu/tsukuyomi/susanoo) funcionan ya, así que fugaku e
itachi son jugables completos y sasuke casi; las **técnicas únicas** (kamui, tengai_shinsei, hinokagutsuchi,
kotoamatsukami, flame_control, chakra_blades, phase_shift) quedan **declaradas data-only** (aparecen en el menú, se
implementan en lotes 2+, mismo patrón que DJT-117/119). El **EMS ya funciona para todas** (reutiliza
`EternalAwakeningService`, cualquier ojo eternalizable). La variante te toca al azar al evolucionar el Sharingan.

**Validación:** `./gradlew build` multiloader **verde**; **675 tests** (+2: el pool elige variantes distintas según
la semilla y solo entre las que cargan). NeoForge y Fabric arrancan limpios con **`Ojos cargados: 14`** (7→14).
**Siguiente: lote 2 del roster** — implementar la primera tanda de técnicas únicas (p. ej. Kamui de Obito).

## 2026-07-21 · Roster de ojos — lote 2: Kamui (Mangekyō de Obito)

Primera técnica única del roster. **Kamui** = jutsu espacio-tiempo de Obito: **marca un punto y luego te
teletransporta a él**. El datapack lo parte en dos slots ("Kamui Set Location" + "Kamui"); aquí es **una sola
habilidad que alterna**: el primer R marca tu posición (gratis), el siguiente te teletransporta a ella.

**Costes verificados** (`obito/kamui_tp`): el teletransporte cuesta **20 chakra**, **+2 eye_strain** (exento con
ojo eterno, `unless wearing_eternal`), **cooldown 300 ticks** (`mangekyo_time 300`); marcar es gratis. Sonido de
enderman al marcar y al volver, soporta cambio de dimensión.

**Auto-gestiona su coste** (como `CopyJutsuAbility`): declara 0/0 al pipeline porque las dos fases tienen costes
distintos, y cobra el teletransporte dentro de `execute` (chakra + fatiga + su propio cooldown). El punto marcado
y el cooldown son estado de ejecución (`KamuiAbility.forget` al desconectar).

**Completado con "Kamui (Others)"** (el usuario recordó que el Kamui de Obito tenía **dos** teletransportes —a uno
mismo y a otras entidades—; correcto, estaba anotado como pendiente y ahora se implementa). `KamuiOthersAbility`
(2º slot del datapack): manda a las **entidades vivas en radio 6** al punto marcado — el uso ofensivo (desterrar
enemigos a tu marca). Costes verificados (`kamui_others`): **20 chakra**, **+3 eye_strain** (una más que el
propio) y el **cooldown 300t compartido**. El estado común (punto + cooldown) se factorizó a **`KamuiWaypoints`**,
que usan ambas habilidades. Reubicación en la **misma dimensión** (como el `tp @e ... @s` del datapack); si la
marca está en otra dimensión, avisa y no reubica. Obito declara ahora `kamui`, `kamui_others`, `susanoo`.

**Validación:** `./gradlew build` multiloader **verde**; **676 tests** (contrato 0/0 de ambas Kamui; el
teletransporte es glue con MC → runtime). NeoForge y Fabric arrancan limpios (`Ojos cargados: 14`, 0 ERROR
reales). Con esto **Obito es un Mangekyō jugable completo** (Kamui + Kamui Others + Susanoo). **Siguiente: lote 3**
— otra técnica única (Tengai Shinsei de Madara, Hinokagutsuchi de Indra, o el control de llama de Sasuke).

## 2026-07-21 · Roster de ojos — lote 3: Tengai Shinsei (Mangekyō de Madara)

La técnica más destructiva del roster: un **meteorito** que cae del cielo sobre el punto de mira y **explota**.
A diferencia de Kamui (dos fases, auto-gestión), es una habilidad de **un disparo** → usa el **pipeline estándar**:
`chakraCost=200`, `strainCost=13`, `cooldownTicks=200` (todo verificado en `madara/cost`: -200 chakra, +13
eye_strain exento con eterno, `mangekyo_time 200`).

**Mecánica** (fiel a `tengai_shinsei`→`summon_meteor`→`hit`): raycast al punto de mira (`caster.pick`), se invoca un
`NinjaProjectile` **~30 bloques por encima** que cae con gravedad (estela de humo/fuego vía `withFlightTick`), y al
impactar provoca una **explosión con fuego y destrucción de bloques** (`level.explode`, interacción `MOB` que
respeta `mobGriefing`) — el equivalente moderno de los `tnt_minecart` + `fill ... air destroy` del datapack.
Truenos al lanzarlo.

**Validación:** `./gradlew build` multiloader **verde**; **677 tests** (+1: costes 200/+13/cd200 verificados; la
caída/explosión es glue con MC → runtime). NeoForge y Fabric arrancan limpios (`Ojos cargados: 14`, 0 ERROR
reales). **Madara ya es jugable** (Tengai Shinsei + Susanoo). **Siguiente: lote 4** — Hinokagutsuchi de Indra,
control de llama de Sasuke, Kotoamatsukami de Shisui, o blades/phase_shift de Shin.

## 2026-07-21 · Roster de ojos — lote 4: Hinokagutsuchi (Mangekyō de Indra)

Elegido por aportar un **tipo de efecto nuevo** (el de Sasuke sería una variación sobre Amaterasu, que ya existe).
Hinokagutsuchi es la **llama negra viviente**: una esfera de fuego que avanza despacio dejando incendio a su paso.

**Primer proyectil con aura persistente** del catálogo: los anteriores (`AsuraPath`, `KinrinTenseiBaku`,
`TengaiShinsei`) solo actuaban al impactar; este castiga **cada tick de vuelo** vía `withFlightTick`. Fiel al bucle
`run` del datapack: en radio **8** prende a las entidades (`Fire 400` → `setRemainingFireTicks`) y les aplica
`instant_damage` amp 1 (`MobEffects.HARM`, que cura no-muertos), y **prende el bloque de aire** que sobrevuela
(`setblock ~ ~ ~ fire`, comprobando `canSurvive`). Al impactar, detona con fuego (los `tnt_minecart` del datapack).

**Costes verificados** (`indra/hinokagutsuchi`): **20 chakra**, **+5 eye_strain** (exento con eterno), **cooldown
200t**. Fiel también el detalle de que el lanzador recibe `resistance` amp **255** un instante — queda a salvo de
su propia llama mientras la conduce. Partículas de humo denso + soul fire para la "llama negra".

**Validación:** `./gradlew build` multiloader **verde**; **678 tests** (+1: costes 20/+5/cd200 verificados; el
vuelo/quemado es glue con MC → runtime). NeoForge y Fabric arrancan limpios (`Ojos cargados: 14`, 0 ERROR reales).
**Indra ya es jugable** (Hinokagutsuchi + Susanoo). **Siguiente: lote 5** — control de llama de Sasuke,
Kotoamatsukami de Shisui, o blades/phase_shift de Shin.

## 2026-07-21 · Roster de ojos — lote 5: Kotoamatsukami (Mangekyō de Shisui)

El **genjutsu supremo**. Verificando el datapack salió que Shisui tiene **dos** técnicas (`afterglow` =
Kotoamatsukami y `beams_of_light`); esta entrega la primera.

**El genjutsu más largo del catálogo** (500 ticks = 25 s, frente a los 100 de Tsukuyomi) y el primero que
**manipula la orientación** de la víctima: fiel a `run_afterglow`, cada **50 ticks** le da media vuelta
(`tp @s ~ ~ ~ ~180 ~`) — el "control mental" del datapack, que hace perder el norte a quien lo sufre. Mientras
dura: `slowness` amp 2, `blindness` amp 1, `mining_fatigue` amp 1 y partículas de tinta.

**Costes verificados** (`shisui/afterglow`): **50 chakra**, **+15 eye_strain** (exento con eterno), **cooldown
500 ticks** — el más largo del roster, acorde a su poder. El datapack lo gatea con **`no_cast_nby`** (radio 10), así
que implementa `canApply` y **no cobra sin objetivo** (reutiliza el refund del fleco 2).

**Montaje:** el efecto persistente lo lleva un **`AbilityAnchor`** (F4/DJT-071, caducidad por construcción) que
**sigue a la víctima** cada tick, refresca los debuffs y la gira; si la víctima muere o cambia de mundo, el ancla
se descarta (nada colgado). Para girar a un **jugador** hace falta empujarle la rotación por red (`teleportTo` con
el yaw nuevo), porque el cliente manda su propia cámara.

**Validación:** `./gradlew build` multiloader **verde**; **679 tests** (+1: costes 50/+15/cd500 verificados; el
genjutsu por tick es glue con MC → runtime). NeoForge y Fabric arrancan limpios (`Ojos cargados: 14`, 0 ERROR
reales). **Shisui ya es jugable** (Kotoamatsukami + Susanoo) — **6 de 8 Mangekyō jugables**. **Siguiente: lote 6**
— `flame_control` de Sasuke, `blades`/`phase_shift` de Shin, o `beams_of_light` (2ª de Shisui).

## 2026-07-21 · Roster de ojos — lote 6: las dos técnicas de Shin

Shin es el único personaje con **dos técnicas propias** implementables de golpe; ambas verificadas:

- **Chakra Blades** (`blades/cast`): **20 chakra / +6 strain / cd 60t** — el cooldown **más corto del roster**,
  una habilidad de **hostigamiento rápido** frente a los ultimates. Reutiliza el esqueleto de proyectil con aura
  de `Hinokagutsuchi` (`withFlightTick`), pero **corta en vez de quemar**: `instant_damage` amp 0 en radio 5 cada
  tick de vuelo, sin fuego ni detonación. Destellos metálicos (el datapack usa `particle item netherite_ingot`).
- **Phase Shift** (`teleport/cast`): **100 chakra / +8 strain / cd 200t** — **teleporte "guiado"**, un tipo nuevo:
  a diferencia del blink instantáneo de Amenotejikara o del retorno a marca de Kamui, aquí vuela un **marcador**
  durante 10 ticks y el lanzador aparece **donde haya llegado** (si choca antes, el salto es más corto). Al
  reaparecer, `slow_falling` para no morir de caída, fiel a `teleport/main`.

**Detalle técnico:** `NinjaProjectile` **no tiene callback de expiración** (solo lo tiene `AbilityAnchor`; al
agotar vida se descarta sin avisar), así que Phase Shift dispara el salto desde el **último tick de vuelo** vía
`withFlightTick`, con un `AtomicBoolean` que garantiza **un solo salto** lo provoque el fin de vuelo o un choque
previo.

**Validación:** `./gradlew build` multiloader **verde**; **680 tests** (+1: los costes de ambas verificados).
NeoForge y Fabric arrancan limpios (`Ojos cargados: 14`, 0 ERROR reales). **Shin ya es jugable** — **7 de 8
Mangekyō jugables**; solo queda **Sasuke** (`flame_control`). **Siguiente: lote 7** — `flame_control` de Sasuke
(cerraría los 8) o `beams_of_light` (2ª de Shisui).

## 2026-07-21 · Roster de ojos — lote 7: Flame Control (Sasuke) — LOS 8 MANGEKYŌ JUGABLES

Cierra el roster de personajes. **Amaterasu: Flame Control** es lo que define a Sasuke frente a Itachi: no solo
**enciende** la llama negra, sino que puede **apagarla** a voluntad (`sasuke/extinguish`).

**La primera habilidad "de utilidad"** del catálogo: no daña ni desplaza — **limpia**. Un proyectil recorre la
zona apagando, en radio 3: (1) las **entidades ardiendo** (`d.amat_hit` → `setRemainingFireTicks(0)`), (2) las
**anclas de Amaterasu del propio lanzador** (`AbilityAnchor` filtrado por `ownerUuid` — la llama negra persistente
que Sasuke domina) y (3) los **bloques de fuego** del terreno (incluido `soul_fire`).

**Costes verificados** (`extinguish/cost`): **20 chakra / +10 eye_strain** (exento con eterno), **cooldown 100t**.

**Divergencia consciente anotada (regla 16):** en el datapack el coste **solo se cobra si el proyectil acierta**
a algo ardiendo (el `cost` corre desde el `run`, no desde el `cast`); aquí lo cobra el pipeline al lanzar, como
el resto del catálogo. Modelarlo exigiría que el pipeline soportara "cobrar más tarde", que hoy no existe —
queda como posible mejora (emparentada con el refund `canApply` del fleco 2).

**Validación:** `./gradlew build` multiloader **verde**; **681 tests** (+1: costes 20/+10/cd100 verificados).
NeoForge y Fabric arrancan limpios (`Ojos cargados: 14`, 0 ERROR reales).

**LOS 8 MANGEKYŌ POR PERSONAJE SON JUGABLES** (Itachi, Fugaku, Obito, Madara, Indra, Shisui, Shin, Sasuke).
**Pendiente del roster:** `beams_of_light` (2ª técnica de Shisui), el **Blaze KG** que el datapack concede a
Sasuke al despertar, los **assets 3D**, y el resto del roster de ojos (Isshiki, Jougan, Rinne Sharingan,
variantes Rinnegan).

## 2026-07-21 · Roster de ojos — lote 8: cierre de flecos (Beams of Light + Blaze KG)

Cierra los flecos de código del roster de Mangekyō, por decisión del usuario, antes de abrir F6. Los **assets 3D
quedan explícitamente fuera**: se recogen como **ticket futuro al final de las fases** (ver `backlog.md`).

**Beams of Light** (2ª técnica de Shisui, `beams_of_light`): **la habilidad más cara del catálogo** — **80 chakra
/ +20 eye_strain / cooldown 800 ticks (40 s)**, verificado. Rayo **dirigido** (sale hacia el objetivo cercano, no
a donde se mira) que primero lo **clava en el sitio** (`beam_hit`: slowness/jump_boost/mining_fatigue amp **128**)
y luego arrasa en radio 8 durante el vuelo. Lleva `no_cast_nby` → implementa `canApply` (no cobra sin objetivo).

**Blaze KG al despertar** (`natures/give/kg/blaze`): el datapack concede **Blaze Release** al despertar el
Mangekyō de Sasuke. Resuelto **data-driven** (RA-3), no con un `if` por personaje: `EyeDefinition` gana
`awakenKekkeiGenkai` (opcional) y `EvolutionService` lo concede al alcanzar el ojo, delegando en
`KekkeiGenkaiService.grant` (ya idempotente y con aviso por chat). Solo `mangekyo_sasuke.json` lo declara; el
mecanismo queda disponible para cualquier ojo futuro que otorgue un KG.

**Validación:** `./gradlew build` multiloader **verde**; **684 tests** (+3: costes de Beams, Blaze declarado solo
por Sasuke, y Shisui con sus dos técnicas). NeoForge y Fabric arrancan limpios (`Ojos cargados: 14`, 0 ERROR
reales).

**ROSTER DE MANGEKYŌ CERRADO EN CÓDIGO.** Pendiente aparte: **assets 3D** (ticket futuro) y el **resto del roster
de ojos** (Isshiki, Jougan, Rinne Sharingan, variantes Rinnegan), que no bloquean nada. **Siguiente: F6.**

## 2026-07-21 · F6/DJT-130 — Arnés de modos activables + `EmpowermentState` (ABRE F6)

Arranca **F6 (modos de potenciación: sage + sellos malditos + Ocho Puertas + SOAH)** por su ticket base, del que
dependen los otros cuatro.

**`ToggleableModeService` (`EP-TOGGLE-FRAMEWORK`)** — el arnés compartido. **Salda deuda real, no especulativa**:
`SusanooService` (F5/DJT-120) y `TenseiganChakraModeService` (fleco F5) ya repetían el mismo bucle palabra por
palabra ("coge el modo del jugador; si no está activo, no hagas nada; tickea; si dejó de estarlo, limpia y
avisa"). Los cuatro modos de F6 habrían sido del tercero al séptimo. Separa responsabilidades con el framework de
F1: `ToggleableMode` (DJT-012) define el **ciclo**; esto define el **hospedaje** — quién guarda el modo por
jugador, cuándo se tickea, qué pasa al caer, y dónde se emite el `ModeToggledEvent` y el sync.

Deliberadamente **no** sabe de chakra, fatiga ni efectos: eso sigue en el `ModeContext` de cada modo. Solo
contiene lo que era idéntico. Hook `OnFall` para la limpieza propia de cada modo cuando cae por coste impagable
(el avatar del Susanoo, el vuelo del Tenseigan Chakra Mode).

**`EmpowermentState`** — sub-estado de F6 en `PlayerNinjaData`, con campos **verificados contra los scoreboards
del datapack**: sello (`d.cseal_id`, `d.cs`, `d.cseal_deaths`), puertas (`d.eg_mastery`, `d.eg_strain`) y SOAH
(`d.soah_chakra`, `d.soah_gave`). Los 6 sellos confirmados en `functions/cursed_seal/`: heaven, earth, jirobo,
kidomaru, sukon_ukon, tayuya. **Solo persiste lo que sería injusto perder** (mismo criterio que `SusanooState`):
el sello y su nivel, la maestría/fatiga de puertas y la carga del SOAH — el **encendido** de cada modo es estado
de ejecución del arnés, así que reconectar no te deja con las Ocho Puertas abiertas.

**Nota:** migrar los dos servicios de F5 al arnés es refactor de comportamiento neutro; se hará cuando el primer
modo de F6 lo use en producción (así se valida el arnés antes de tocar lo que ya funciona).

**Validación:** `./gradlew build` multiloader **verde**; **692 tests** (+8: normalización de rangos y withers
aislados de los tres subsistemas). NeoForge y Fabric arrancan limpios (`Ojos cargados: 14`, 0 ERROR reales).
**Siguiente: DJT-135** (`SageState` + carga de energía natural por **umbral de velocidad**, no `sneak_time`).

## 2026-07-21 · F6/DJT-135 — Energía natural: carga por quietud (abre EP-SAGE)

Segundo ticket de F6 y primero del modo sabio. **Estarse quieto acumula energía natural y, al llenarla, te
vuelves sabio del linaje que corresponda al bioma.**

**La corrección de diseño (S08-R1), que es el punto del ticket:** el datapack detecta la quietud marcando al
jugador con un tag `d.moved` y contando `d.still_timer` mientras no lo tenga — un mecanismo frágil. Aquí la
quietud se mide **directamente por velocidad**: por debajo de 0.01 bloques/tick, en suelo, sin esprintar ni nadar.
Moverse **reinicia** el acumulado, igual que el original.

**Ritmo verificado** (`properties.mcfunction` + `chakra/main` + `gather_natural_energy`): primero hay que
**asentarse 1200 ticks** (60 s, `still_wait_1200`) — quedarse quieto un instante no basta; a partir de ahí se gana
**+1 de energía** cada `GatherTimeLevel_N` ticks, y el intervalo **se halva por nivel**: 800 (nivel 0, 40 s) → 25
(nivel 5). El **aceite de sapo** lo halva otra vez (400 → 12). Máximo **100** (`max_sagechakra`). Al llenarse:
`become_sage`, +30 ninja_xp y el linaje del bioma.

**Mapa bioma→linaje** (verificado en `become_sage.mcfunction`): pantano→**Sapo**, bosque oscuro→**Babosa**,
fortaleza→**Serpiente**. **Divergencia consciente:** la fortaleza es una *estructura*, no un bioma; se aproxima
por **profundidad** (Y<40) para no acoplarse al generador de estructuras. Anotada.

**Piezas:** `domain/sage/{SageType, NaturalEnergyTable}` (dominio puro, tabla verificada) +
`data/state/SageState` (sub-estado: sabio, linaje, nivel, carga, quietud, uso, aceite) +
`sage/NaturalEnergyChargingService` (`PlayerTickSystem` en `DOJUTSU`, con la decisión `charge()` **pura** y
testeable sin MC). **El encendido del modo no vive en el estado** (mismo criterio que Susanoo/Empowerment): lo
llevará el arnés en DJT-136, así que reconectar no te deja en modo sabio — pero **haberte vuelto sabio sí
persiste**.

**Nota de modelado:** la energía natural es **carga, no un `Resource` gastable con regen** — el datapack la trata
como contador simple (`sagechakra += 1`). Es la lectura fiel; si DJT-136 necesitara gastarla, se replantea.

**Validación:** `./gradlew build` multiloader **verde**; **704 tests** (+12: espera previa, pulsos por nivel,
aceite, interrupción al moverse, tope, y las dos tablas verificadas valor a valor). NeoForge y Fabric arrancan
limpios (`Ojos cargados: 14`, 0 ERROR reales). **Siguiente: DJT-136** (`SageMode` sobre el arnés, niveles 1-5,
técnicas por tipo; hook de Seis Caminos → F9).

## 2026-07-21 · F6/DJT-136 — Modo sabio + comando de QA del sage

Cierra EP-SAGE. **Primer consumidor real del arnés `ToggleableModeService`** (DJT-130) — el arnés lleva el
hospedaje (modo por jugador, tick, caída, evento y sync) y aquí solo queda lo propio del sage: contexto, subida
de nivel y el aviso del motivo cuando no se puede encender. Era justo el plan: validar el arnés en producción
antes de migrar los dos servicios de F5.

**Dos curvas opuestas, verificadas** (`toggle_check` + `sage/main`):
- **Encenderlo exige más energía cuanto MENOR es el nivel**: nivel 1 solo con la carga **al máximo (100)**, el 2
  con 50, el 3 con 25, el 4-5 con 1. Un sabio novato necesita reunir del todo para entrar en modo.
- **El nivel ALARGA el modo, no lo abarata**: cuesta siempre 1 de energía, pero el intervalo crece — 100 ticks
  (nivel 1) → 500 (nivel 5). Con la carga llena, el nivel 1 dura ~8 min y el 5 ~42.

**Exclusión con el sello maldito**: el datapack los hace incompatibles (`toggle_check`). Modelado como veto con
motivo (`BlockReason.CURSED_SEAL`). **Hoy nunca bloquea** porque el modo de sello llega en DJT-140 — es una línea
marcada en `SageService.cursedSealActive()`, no una omisión.

**Subida de nivel con requisitos compuestos** (`sm_lvlreq_N`): hacen falta los **tres** — chakra máximo
(7000→10000), Senjutsu (300→1200) y uso del modo (72000, o **144000** para el nivel 5). Solo progresa con el modo
activo, como el datapack. Aura verificada de `sage/effects`: Fuerza II, Velocidad II, Salto IV, Resistencia II.

**Cae** sin chakra normal (`force_deactivate_1`) o al agotar la energía natural (`force_deactivate`).

**Disparador:** el datapack usa ítems "activator" que se entregan al volverse sabio; aquí es una **tecla nueva
(G)** + `ToggleSagePayload`, siguiendo el patrón que el propio `KeyBindings` anticipaba ("ampliable sin rehacer
este registro"). El servidor valida; el cliente solo manda la intención.

**Comando de QA `/dojutsusage`** (pedido por el usuario, mismo papel que `/dojutsudojutsu`): `get`, `charge`,
`become <type>`, `level <1-5>`, `use <n>`, `oiled <bool>`. Sin él, validar el sage exigía ~22 h de juego reales.
El `get` muestra además los números del nivel actual (mínimo de activación, drenaje, ritmo de carga).

**Seis Caminos queda fuera** a propósito: no se obtiene meditando, converge en **F9**; la ficha lo excluye de F6.

**Validación:** `./gradlew build` multiloader **verde**; **717 tests** (+13: vetos de activación, las dos curvas
valor a valor, drenaje por pulsos, caída por chakra y por energía, y los requisitos compuestos de nivel).
NeoForge y Fabric arrancan limpios (`Ojos cargados: 14`, 0 ERROR reales).

**EP-SAGE cerrada.** **Siguiente: DJT-140** (`CursedSealService`: 6 behaviours, inyección probabilística, nivel
1→2) — que además cableará la exclusión con el modo sabio.

## 2026-07-28 · F6/DJT-140 — Sellos malditos: el primer modo que te mata

Cierra EP-CURSED-SEAL y **estrena `onPunish`**, el hook que existía en `ToggleableMode` desde F1 (DJT-012) sin
un solo cliente. Los tres modos anteriores (Susanoo, chakra mode del Tenseigan, sage) solo se **apagan** al
quedarse sin recurso; este **mata al portador**. Que el hook llevara cinco fases esperando y encajara sin tocarlo
es la mejor señal de que el framework estaba bien cortado.

**La inyección es una apuesta, y el fallo NO es la muerte.** El backlog decía "muerte por inyección fallida";
`inject.mcfunction` dice otra cosa y manda el datapack (regla 16). Tira `1..100`: `matches 0..60` = **éxito
(60%)**; `61..` = `fail`, que aplica daño instantáneo amp 1 + veneno 10 s amp 2 + hambre 10 s amp 2. Con la vida
llena **sobrevives**; a media vida puede rematarte. **Corregido en el checklist del backlog.**

**La muerte real llega después, por no poder pagarlo** (`punish`): sostener el sello sin chakra suficiente te
consume — *"You didn't have enough Chakra and your Cursed Seal consumed you!"*. Y en **nivel 2** cada muerte así
cuenta: a las **10** el sello **degrada** a nivel 1. Es el bucle completo del sello maldito, poder prestado con
factura.

**Madurar lo abarata**, al revés que casi todo en el datapack: nivel 1 cuesta **12** de chakra por pulso y nivel
2 solo **8**, siempre cada **40 ticks** (`d.cseal_timer >= 40`). El aura, en cambio, sube. Verificado en
`cursed_seal/cost`.

**Éxito de la inyección** (`success`): reparto aleatorio 1..6 del sello, `max_chakra += 300`, `ninja_xp += 50`,
`senjutsu += 50`, nivel 1, autoactivación y resaca (veneno/hambre 5 s amp 1). **Nivel 1→2** (`level_up`):
`ninja_xp += 100`.

**Seis sellos como datos, no seis clases.** La ficha pedía `SealBehaviour` ×6 (`#plantilla`); lo que difiere
entre ellos son cuatro amplificadores por nivel, así que son un **enum con tablas** (`CursedSealType`), no seis
implementaciones. Perfiles verificados: **Jirobó** es el más fuerte (Fuerza IV en nivel 2), **Kidomaru** no da
fuerza pero sí la mayor agilidad (Velocidad VII, Salto IX), **Sukon/Ukon** es el más flojo de base, **Cielo** y
**Tierra** son equilibrados, **Tayuya** intermedio. `-1` marca "este sello no da ese efecto" — sin ramas en el
glue. Las **habilidades propias del nivel 2** (vuelo del Cielo, aim-assist de Kidomaru, clon de Sukon/Ukon,
genjutsu sonoro de Tayuya) son efectos novedosos uno a uno: van en lotes posteriores, como se hizo con el roster
ocular.

**Exclusión con el modo sabio cableada.** La línea que DJT-136 dejó marcada (`SageService.cursedSealActive()`
devolviendo `false` con un TODO) ahora consulta de verdad a `CursedSealService.isActive`. Energía natural y
chakra maldito no se sostienen a la vez (`sage/toggle_check`).

**Disparador:** tecla nueva **B** + `ToggleCursedSealPayload` (mismo patrón que G para el sage; el servidor
valida, el cliente solo manda la intención). El **Injector** que inyecta el sello es un ítem de **F8** y delegará
en `CursedSealService.inject(...)`, que ya es API pública.

**Comando de QA `/dojutsuseal`**: `get`, `inject` (tirada real, para probar también el camino del fallo),
`give <type>`, `remove`, `level <1-2>`, `deaths <n>`. Sin él, ver la degradación exigía morir diez veces a mano.

**Validación:** `./gradlew build` multiloader **verde**; **731 tests** (+14: los bordes exactos de la tirada 60/61
con azar guionizado, el reparto de los seis, coste por nivel, cobro solo al vencer el intervalo, la muerte del
portador y que apagarlo a voluntad **no** cuesta la vida). NeoForge y Fabric arrancan limpios
(`Ojos cargados: 14`, 0 ERROR reales); sin JVMs zombie.

**Siguiente: DJT-145** (`EightGatesService`) — el de mayor riesgo de F6: ocho puertas con `StrainMeter`,
atributos reversibles (riesgo de modificador pegado), 8ª letal y reset de fatiga al dormir.

## 2026-07-28 · F6/DJT-145 — Ocho Puertas: dos riesgos de la ficha que el datapack disuelve

Cierra EP-EIGHT-GATES, el ticket marcado como **el de mayor riesgo de F6**. Los dos riesgos grandes que la ficha
anticipaba resultaron **no existir**, y por el mismo motivo: el datapack no hace lo que la ficha suponía.

**1. No hay atributos, luego no hay atributos pegados (S11-R4).** La ficha pedía `AttributeModifier` reversibles
y avisaba del clásico "modificador que se queda enganchado". `eight_gates/run` no toca ni un atributo: hace
`effect give @s strength 1 N true` **cada tick**, con duración 1. Portado igual (duración 2 para que no parpadee
entre ticks del pipeline): los efectos **caducan solos**, así que el riesgo se disuelve por construcción — el
mismo principio que el `AbilityAnchor` de F4. Cero código de reversión.

**2. La 8ª puerta no mata (S11-R2).** No hay ni un `kill` en las 23 funciones de `eight_gates/`, ni en el Night
Guy que exige tenerla abierta. Lo que hace la Puerta de la Muerte es **acumular fatiga al cuádruple** (+4 por
pulso frente al +1 de la primera). Lo verdaderamente letal es acercarse a 100: por encima de 95 llegan
debilidad/fatiga minera/lentitud, y **cerrar** con la fatiga alta cuesta daño instantáneo y hambre amp 20.
Implementado como está (regla 16) y **corregido en la ficha**.

**No es un interruptor, es una escalera.** La misma tecla abre la *siguiente* puerta; agachado, las cierra todas.
Por eso `activate` del arnés solo cubre el primer escalón y subir de la 1 a la 8 va por `openNext`, que reutiliza
las mismas comprobaciones. El framework sigue automatizando lo suyo: al llegar a 100 de fatiga, `onCost` devuelve
`false` y las puertas se cierran solas. **Quinto consumidor** del arnés y el que más deja *fuera* del modo: la
fatiga baja y castiga **también con las puertas cerradas**, así que recuperación, avisos y resaca viven en el
servicio.

**Dos curvas opuestas que premian progresar** (`get_cd`, indexadas por la puerta **máxima desbloqueada**, no por
la que abres): encadenar puertas baja de **180 a 20** ticks (10 dominándolas), y el **primer** mordisco de fatiga
sube de **20 a 65** (75 dominadas). Después, ritmo fijo de 40 ticks. Dominarlas además abarata la fatiga de las
dos últimas puertas (7ª: 3→2; 8ª: 4→3).

**Nada de esto se guarda.** El datapack recalcula `d.eg_max` y `d.eg_mastery` cada tick desde `d.taijutsu`; aquí
son funciones puras del nivel de taijutsu, así que **`gateMastery` se ha eliminado de `EmpowermentState`**: no
puede desincronizarse y no hay migración que mantener. Requisitos en escala del mod (÷4, convención de DJT-082):
75/125/175/225/275/325/375/425, maestría 500.

**El clan Lee recupera la MITAD de rápido** — `d.egstimer` 400 para Lee frente a 200 para el resto. Es lo
contrario de lo que dice la ficha ("recupera más rápido") y de lo que cabría esperar del clan especialista en
taijutsu. Portado tal cual (regla 16) con la anomalía anotada en `EightGatesTable.decayPulseTicks`: si se decide
que es un fallo de origen, es intercambiar dos constantes.

**S11-R1 saldado de verdad.** La ficha pedía "unificar la mecánica de fatiga" entre ojos y puertas. Al aparecer
el **segundo** consumidor real (no antes), las bandas de aviso 25/50/75/90/99 se extrajeron a
`domain/strain/StrainWarnings`; `EyeStrainService` ahora delega ahí.

**Deudas viejas cerradas de paso**, porque este ticket las destapó:
- `DeathHandler` tenía un TODO "al morir, eyeStrain = 0 y egStrain = 0 (aún no existen esos sub-estados)". Ya
  existen los dos → cerrado.
- `RespawnHandler` era un hook vacío desde **F1** ("desactivación de modos pendiente de fases posteriores"). Ahora
  apaga los tres modos de F6; las puertas con el cierre **seguro** (`safe_deactivate`), sin cobrar, porque la
  fatiga ya se limpió al morir.

**Disparador:** tecla **H** + `EightGatesPayload`, el primer payload de modo con **dato** (`close`) en vez de
marcador: el ítem del datapack distingue clic de clic-agachado y la tecla hace lo mismo.

**Comando de QA `/dojutsugates`**: `get`, `open`, `close`, `strain <0-100>`, `clearcd`. Sin él, ver el ciclo
completo exigía subir el taijutsu a 425 y esperar pulsos de 200-400 ticks.

**Validación:** `./gradlew build` multiloader **verde**; **752 tests** (+21: la escalera de ocho escalones, el
techo por taijutsu, los dos vetos, el retardo del primer mordisco, el cierre forzado a 100, el cierre seguro y
que su marca no contamina el siguiente cierre normal, y las dos curvas valor a valor). NeoForge y Fabric arrancan
limpios (`Ojos cargados: 14`, 0 ERROR reales); sin JVMs zombie.

**Diferido:** las **técnicas de taijutsu de puerta** (Front Lotus, Morning Peacock, Daytime Tiger, Evening
Elephant, Night Guy) ya estaban anotadas como diferidas a F6 en el backlog de F4; son jutsus del catálogo que
exigen `stage_N`, y el gate ya existe (`EightGatesService.stageOf`). Se hacen como lote de jutsus, no aquí.

**Siguiente: DJT-150** (`SoahSealService`: carga lenta + autocuración por tiers, pulsos 200/400) — el último de
F6.

## 2026-07-28 · F6/DJT-150 — SOAH: el único modo que devuelve recurso · **FASE 6 CERRADA**

Cierra EP-SOAH y con ella **toda la Fase 6**. Sexto y último consumidor del arnés `ToggleableModeService`, y el
que rompe el patrón de los otros cinco: **no cobra, paga**.

**No es "carga lenta" ni tiene "pulsos 200/400".** La ficha de `[S12]` pedía las dos cosas y el datapack no tiene
ninguna. La reserva se llena **de golpe y a mano**: agachado al activar, `recharge` transfiere **20 000** de tu
propio chakra al sello. Es el **único** origen de `d.soah_chakra` en todo el datapack (verificado con un grep
global fuera de `soah_seal/`). Y la devolución ocurre **cada tick**, no por pulsos. Tercera ficha corregida
seguida (tras el sello maldito y las puertas).

**Guardas hoy para no morirte mañana.** Con el sello activo, en cuanto tu chakra baja de **5000** el sello
empieza a devolverte de su reserva — y **no para hasta dejarte al máximo**, no hasta volver al umbral. Devuelve
por tramos y **uno solo por tick**: 100 mientras le quede mucho, luego 10, y al final gota a gota. Al vaciarse se
apaga solo y te explica cómo recargarlo.

**Por eso `onCost` aquí no descuenta nada**, solo comprueba que quede reserva. El framework se dejó abierto en F1
para "coste impagable → castigo + apagado"; un modo que regala recurso encaja igual, porque lo que se vuelve
impagable es *tener algo que dar*. Sexto modo, cero cambios al framework.

**Apagarlo cuesta quince veces más que encenderlo**: veto de **40** ticks al encender, **600** al apagar. No es un
interruptor que puedas ir dando en combate.

**Divergencia documentada (bug del datapack):** `recharge` veta con `chakra >= 10000` pero gasta 20000 — entre
esas dos cifras el chakra quedaría **en negativo**. Aquí el requisito es el importe que se paga de verdad
(20 000), porque el `Resource` del mod es todo-o-nada por diseño desde F1. Anotado en `SoahTable.RECHARGE_AMOUNT`.

**Tercera arista de exclusión de F6**: SOAH y sello maldito son incompatibles (`toggle`), como sage↔sello.

**Otorgamiento reactivo**: al cruzar Ninjutsu Médico **375** (datapack 1500 ÷4) llega el sello + 100 ninja_xp,
suscrito a `SkillLevelChangedEvent` e idempotente, mismo patrón que `UnlockService`. Añadida también la entrada
data-driven `medical_5_strength_of_a_hundred_seal` para que la entrega del **ítem** en F8 no necesite código.

**Disparador:** tecla **J** + `SoahSealPayload(sneaking)`. Agachado con la reserva vacía recarga; en cualquier
otro caso alterna — los dos gestos del ítem del datapack.

**Comando de QA `/dojutsusoah`**: `get`, `grant`, `store <n>`, `recharge`, `toggle`, `clearcd`. Sin él hacían
falta medicina 375, Yin 150 y chakra máximo 20 000 antes de poder ver nada.

**Validación:** `./gradlew build` multiloader **verde**; **763 tests** (+11: los cinco vetos en orden, entrada a
curar por umbral, que no para hasta el máximo, los tramos 100/10/1 en sus bordes, el apagado al vaciarse y la
caída sin chakra). NeoForge y Fabric arrancan limpios (`Ojos cargados: 14`, 0 ERROR reales); sin JVMs zombie.

---

### Balance de la Fase 6

Seis modos sobre **un solo framework** (`ToggleableMode`, F1/DJT-012) y **un solo arnés**
(`ToggleableModeService`, DJT-130), sin tocar ninguno de los dos al añadir modos. Cada uno estira el ciclo por un
sitio distinto y todos cupieron:

| Modo | Qué cuesta sostenerlo | Qué pasa si no puedes |
|------|----------------------|-----------------------|
| Susanoo (F5) | chakra por etapa | se apaga |
| Chakra mode del Tenseigan (F5) | chakra por pulso | se apaga (y caes) |
| Modo sabio (DJT-136) | energía natural | se apaga |
| Sello maldito (DJT-140) | chakra por pulso | **te mata** (`onPunish`) |
| Ocho Puertas (DJT-145) | fatiga corporal | cierre forzado + castigo |
| SOAH (DJT-150) | **nada: devuelve** | se apaga al vaciarse |

**Las tres fichas de F6 tenían errores de bulto** y el datapack los desmintió en los tres casos (regla 16): la
inyección fallida del sello **no mata**, la 8ª puerta **no es letal** y el SOAH **no tiene carga lenta**. Ninguno
se descubrió leyendo resúmenes; los tres salieron de abrir los `.mcfunction`.

**Deudas saldadas de paso en F6**: el hook vacío de `RespawnHandler` (de **F1**), el TODO de reset de fatiga en
`DeathHandler`, el `onPunish` sin clientes desde F1, y la unificación de bandas de fatiga ojos↔puertas (S11-R1).

**Diferido de F6** (contenido, no arquitectura): las habilidades de nivel 2 de cada sello maldito y las técnicas
de taijutsu de puerta (Front Lotus, Night Guy…), ambas como lotes de jutsus sobre plantillas ya existentes.

**Siguiente: F7** (Bestias con cola / Jinchūriki).

## 2026-07-28 · F7/DJT-160 — Bestias con Cola: entidad jefe propia + `BeastMove` compartido · **ARRANCA F7**

Abre la Fase 7 y `EP-BEAST-ENTITY`. **Primera criatura viva del mod**: hasta ahora las tres entidades propias
(proyectil, ancla, marcador) eran utilidades sin IA ni atributos.

**La ficha de `[S09]` acertó esta vez** — y conviene decirlo después de tres correcciones seguidas en F6. Todo lo
que anunciaba está en el datapack tal cual: el ravager reskineado, la barra por `store bossbar`, la duplicación
de técnicas. Verificado igual, función por función.

**Barra de jefe nativa (S09-R6 saldado).** El datapack mantiene diez `bossbar` a mano y **cada tick** lee el
`Health` por NBT de cada bestia viva para copiarlo a su barra, más otra pasada por jugador para meterlos y
sacarlos del rango. Aquí es un `ServerBossEvent`: el progreso sale de la vida y la visibilidad se resuelve una
vez por tick sobre `level.players()`, ya cargada. Cero NBT. Y se limpia tanto en `die` como en `remove`, así que
matar la bestia con `/kill` o descargar el chunk tampoco deja barras huérfanas — que era el fallo real del
enfoque manual.

**`BeastMove`: una implementación, dos lanzadores (S09-R2).** El riesgo no era hipotético: la Bola Bestia con
Cola ya vive **dos veces** en el datapack y **ya ha divergido**. La de la IA dura 100 ticks, hace daño
amplificador 3 y sabe que el Camino Preta puede absorberla; la del jugador dura **1200**, explota con tres
minecarts de TNT y no sabe nada de absorción. Portar eso literalmente sería heredar el bug.

La costura que lo resuelve es el **tipo del lanzador**: `BeastMoveContext` toma un `LivingEntity`, no un
`ServerPlayer`. La diferencia real —que el jugador paga chakra y la bestia no— se expresa en el pipeline, no en
dos copias del efecto. El datapack tenía que **fingirlo**: `ai/cast_2` le pone `d.chakra 10000` a la bestia justo
antes de invocar la función compartida, para que el chequeo de chakra pase. Nosotros no necesitamos esa mentira.

**Las diez comparten cuerpo, y por eso son un enum.** `spawn_tb_entity` es una sola función para las diez: 1024
de vida, 30 de armadura, 64 de alcance, resistencia al fuego permanente. Lo que cambia es la identidad y la
técnica insignia (`ai/cast_1`, una distinta por bestia, verificado sin repeticiones). Diez clases habrían sido
diez copias del mismo cuerpo.

**Anotado para balance:** `movement_speed base set 1` es ~4× un ravager vanilla y ~8× un jugador andando — una
bestia así es literalmente inescapable. Portado como está (regla 16) con la anomalía marcada en
`BeastStats.MOVEMENT_SPEED`: si resulta injugable, es esa constante.

**Matarla reparte y reparte por colas**: `death` no premia al que remata, da a **todos** los jugadores a 20
bloques `90 + 10·colas` de ninja_xp y un orbe de `1000 + 100·colas`. Portado igual. El **ítem de chakra** que
suelta (y que al usarse sella la bestia) llega con `SealingService` en DJT-165.

**El Diez Colas ya está marcado, no implementado**: ataca cada 40 ticks en vez de 60 y tiene un cuarto slot de
técnica que ninguna otra usa. Su contenido —Árbol Divino, Orbes Buscadores de la Verdad, Seis Caminos— converge
en **F9** (S09-R7).

**Visual provisional, deliberado.** El renderer hornea `ModelLayers.RAVAGER` —capa que **ya registra vanilla**—
así que no hace falta declarar capa propia en cada loader ni un solo asset. La bestia se ve, se pelea y se mata
desde hoy; los modelos reales son deuda de arte para F10, junto al Susanoo y los Mangekyō. La **escala crece con
las colas** (1.4 + 0.2 por cola), que es la única pista visual de cuál tienes delante hasta entonces.

**Comando de QA `/dojutsubeast`**: `summon <beast>`, `info <beast>` (incluye si su técnica insignia ya está
implementada) y `killall`. Los huevos de invocación del datapack son ítems → F8.

**Validación:** `./gradlew build` multiloader **verde**; **770 tests** (+7: el catálogo de diez, insignias sin
repetir, el Diez Colas como único especial, su cadencia, y las dos fórmulas de recompensa). NeoForge y Fabric
arrancan limpios; sin JVMs zombie.

**Limitación honesta:** el **renderer no está validado en runtime**. Un servidor dedicado nunca carga código de
cliente, así que las dos validaciones de arranque prueban registro, atributos y lógica, no el dibujado. La
primera vez que alguien invoque una bestia con un cliente gráfico es la prueba real de `TailedBeastRenderer`.

**Siguiente: DJT-161** (`TailedBeastAi`): los goals de combate y el selector de técnica de cuatro slots
(`get_move`), que ya tengo verificado — tira 0..5, y el 0 y el 5 no hacen nada.

## 2026-07-28 · F7/DJT-161 — IA de bestia: cuatro slots y la mitad de los turnos en blanco

Cierra `EP-BEAST-AI`. Los goals de combate, el selector de técnica y la **primera técnica compartida** real.

**El hallazgo: la bestia falla su turno a propósito, y muy a menudo.** `get_move` tira un número con una tabla de
botín que suelta entre **0 y 5** objetos (`loot_tables/ai_rng`) y **no todos los valores están mapeados**: el 0 y
el 5 no hacen nada, y para una bestia normal el 3 tampoco. Una bestia corriente ataca en **3 de cada 6** turnos;
el Diez Colas, en **4 de 6**. Sumado a su temporizador más corto (40 vs 60 ticks), el Diez Colas ataca del orden
de **2,5 veces más** que cualquier otra. Esas pausas son lo que hace la pelea jugable — replicarlas importa tanto
como replicar el daño, y era invisible salvo abriendo la tabla de botín.

**Cuatro slots, no diez comportamientos.** `cast_1..cast_4` son cuatro **papeles** y cada bestia rellena los
suyos: insignia, Bola Bestia con Cola (solo si te tiene a ≤5 bloques; si no, cae al slot 3), la insignia otra vez
y —solo el Diez Colas— los Orbes Buscadores de la Verdad. Todo eso vive en `BeastAiPlan`, **dominio puro**: el
goal no sabe qué técnica toca, solo quién está cerca y hacia dónde mirar.

**La Bola Bestia con Cola, primera prueba real de `BeastMove`.** Es exactamente donde el datapack se había
partido en dos, así que era la que había que escribir primero. Elegida la versión de la IA y documentado por qué:
la del jugador vive **1200 ticks** a 2,2 bloques/tick, o sea más de 2600 bloques de alcance — eso no es una
decisión de diseño, es un copy-paste de un efecto mucho más lento. Con los 100 ticks de la IA el alcance queda en
~220, coherente con una bola de chakra.

Números verificados: se mueve en once pasos de 0,2 bloques por tick, pero **no arranca hasta el cuarto tick** —
las tags `d.hit1/2/3` son una cuenta atrás de tres, o sea que la bola se forma quieta antes de salir. Al impactar
reparte `instant_damage` amplificador 3 (24 puntos, doce corazones) en 5 bloques y detona. El `HARM` se
**invierte solo** en los no-muertos, como en todo el proyecto: la rama `#dojutsu:undead` del datapack sale gratis.

**Goals.** El datapack deja al ravager su IA vanilla —persigue y golpea— y le añade **encima** el bloque de
técnicas. Aquí es lo mismo dicho como goals, y el de técnicas se declara con `EnumSet.noneOf(Flag.class)`: no
bloquea moverse ni mirar, así que la bestia dispara mientras persigue, igual que el original.

El `if entity @p[distance=0..32]` que envuelve todo el bloque de IA es ahora el `canUse()` del goal — la misma
idea dicha donde corresponde, y de paso una bestia en un chunk cargado y vacío no gasta ni un tick.

**Tenpenchii: decisión modelada, contenido diferido.** `BeastAiPlan` ya sabe que el Diez Colas cae a Brazos de
Chakra si su Tenpenchii está en cuenta atrás, y está testeado. Lo único que falta es que algo ponga ese
temporizador, y eso es contenido del Diez Colas → **F9** (S09-R7). Marcado con una línea en
`TailedBeastEntity.tenpenchiiReady()`, como se hizo con la exclusión sage↔sello en DJT-136.

**Validación:** `./gradlew build` multiloader **verde**; **780 tests** (+10: los seis valores de la tirada uno a
uno, el recuento de turnos útiles de una bestia normal frente al Diez Colas, los cuatro slots, la excepción del
Tenpenchii y que el slot 4 es exclusivo). NeoForge y Fabric arrancan limpios y registran la técnica
(`Tecnicas de bestia registradas: 1`); sin JVMs zombie.

**Sigue sin validar en runtime el renderer** (código de cliente, ver DJT-160). Y el **combate real** —que la
bestia persiga, dispare y acierte— tampoco: eso pide un cliente gráfico, no un servidor dedicado.

**Diferido:** las **nueve técnicas insignia restantes** (Sand Buckshot, Cat Flame, Great Water Mass Bullet,
Monkey Flame Arson, Unrivalled Strength, Soap Bubble Barrage, Scale Powder, Tentacle Barrage, Chakra Arms
Barrage) son un lote de contenido sobre la plantilla `BeastMove` ya probada, como se hizo con el roster ocular.
Mientras tanto la bestia pierde ese turno en vez de romperse. También la absorción por el Camino Preta
(`d.absorbed`), que necesita un gancho en el proyectil.

**Siguiente: DJT-165** (`SealingService` + `TailedBeastRegistry`): sellar una bestia en un jugador, el +8000 como
estado especial (RA-2) y el registro global de exclusividad (`AllowMultJinchuriki`).

## 2026-07-28 · F7/DJT-165 — Sellado: "+8000" era "1000 por cola", y el préstamo se guarda

Abre `EP-JINCHURIKI`. **Cuarta corrección de ficha del proyecto**, y de las gordas.

**No hay ningún +8000.** El ADD lo repetía en tres sitios (la ficha de F7, el javadoc de `BeastSealedEvent`, el
riesgo RA-2). `jinchuriki/sealing/*` dice otra cosa: **`max_chakra += 1000 × colas`**, de 1000 con Shukaku a
10 000 con el Diez Colas. El aviso sigue siendo correcto en lo que importa —eso revienta la escala normal— pero
la forma es distinta: **escala con la bestia**. Corregido en los tres sitios.

**Y la XP tiene dos escalones que rompen su propio patrón.** De la 1 a la 8 es `100 + 10×colas` (110…180). Pero
el **Nueve Colas da 230**, no 190, y el **Diez Colas da 1000**. Guardado como tabla y no como fórmula
precisamente porque la fórmula miente justo en los dos casos que más importan.

**La respuesta real a RA-2 no es "marcarlo", es guardarlo.** El riesgo de un número que rompe la escala no es su
tamaño, es no poder deshacerlo. `removal/*` resta la **constante literal** que sumó `sealing/*` — lo cual
funciona solo mientras nadie toque esas cifras entre versiones. Aquí `JinchurikiState.grantedMaxChakra` guarda
**cuánto se prestó de verdad**, así que extraer la bestia devuelve exactamente eso aunque la tabla cambie. La
reversión es exacta por construcción, no por coincidencia.

**El registro global existe porque la pregunta no es sobre el jugador que tienes delante.** Con
`AllowMultJinchuriki=false` solo puede haber un jinchuriki por bestia **en todo el servidor** (S09-R4), y el
portador **puede estar desconectado**: eso no se responde ni mirando al jugador ni recorriendo a los conectados.
De ahí `TailedBeastRegistry` como `SavedData` del overworld. Guarda el **UUID del portador** en vez del 0/1 del
datapack: cuesta lo mismo y responde a la pregunta útil —no solo *si* está tomada, sino **por quién**—.

**`TemporaryGrantService` encuentra por fin su consumidor.** Cada bestia presta naturalezas y a veces un Kekkei
Genkai, y el datapack los marca `d.tmp_*`/`d.tkg_*` para poder retirarlos sin llevarse por delante lo que ya era
tuyo. Ese servicio se escribió en **F3/DJT-053** con un javadoc que decía literalmente *"Consumidor real: F7
(bijuu)... hoy solo lo ejercita el comando de depuración"*. Cuatro fases después, se conectó sin tocar una línea.

Detalle bonito y verificado: **los elementos prestados son justo los componentes del KG que da la bestia** —
Shukaku presta viento + tierra y otorga Magnetismo; el Cuatro Colas, fuego + tierra y Lava; el Cinco, fuego +
agua y Ebullición. Solo cuatro de las diez prestan KG, y el 7, el 8 y el 9 no prestan **nada**.

**Validación:** `./gradlew build` multiloader **verde**; **787 tests** (+7: el chakra por cola, los dos escalones
rotos de la XP, los componentes de cada KG, las tres bestias sin elemento, que solo cuatro dan KG y que ninguna
presta el yin-yang derivado —que se calcula de yin+yang y duplicarlo sería un bug—). NeoForge y Fabric arrancan
limpios; sin JVMs zombie.

**Lo que falta por dependencia, no por olvido:** el disparador real es el **ítem de chakra** que suelta la bestia
al morir, y exige el jutsu **Sello de los Cuatro Símbolos** activo (`fss_timer`). Los ítems son **F8**; hoy el
disparador es `/dojutsubeast seal`. El caso especial del **Diez Colas** (`ten_tails/seal`, que salta la
comprobación de "ya llevas una") converge en **F9** con el resto de su nodo.

**Siguiente: DJT-166** (`FormService`), que cierra F7: formas cloak/full/baryon, la Bola Bestia con Cola desde el
lado del jugador —el otro extremo del `BeastMove` que ya existe— y el invariante de que **la forma desactiva los
ojos**.

## 2026-07-28 · F7/DJT-166 — Formas, vínculo y Baryon · **FASE 7 CERRADA**

Cierra `EP-JINCHURIKI` y con ella toda la Fase 7. **Séptimo** consumidor del arnés de F1, el primero fuera de
F5/F6, y el que **cierra el círculo de `BeastMove`**: DJT-160 creó el contrato, DJT-161 lo estrenó desde la IA, y
aquí entra el otro extremo — el jinchuriki lanza **la misma instancia** de la técnica que le lanzaría la bestia.
Lo único que cambia es el pipeline: el jugador paga chakra, la bestia no. Exactamente lo que decía el javadoc de
`BeastMove` antes de que existiera un jugador capaz de probarlo.

**El hallazgo que cambió la implementación: los ojos se SUPRIMEN, no se apagan.** `[ADD/04 §8]` pedía "la forma
desactiva los ojos", y lo natural habría sido llamar a `withoutActiveEye()`. El datapack hace otra cosa:
`dojutsu/main` ejecuta cada ojo `unless is_in_jinchuriki_form` — el ojo sigue **equipado**, simplemente no
responde. Y esa diferencia no es cosmética: **la forma del Diez Colas exige el Rinnegan activo** (`form/toggle` y
`form/main`), así que apagarlo de verdad haría que esa forma se apagase a sí misma en el mismo tick en que
empieza. Implementado como supresión, con la razón anotada en el código para que nadie lo "arregle" luego.

**El aura la fija el vínculo, no la bestia.** `effects.mcfunction` reparte fuerza/velocidad/salto/resistencia por
**nivel de jinchuriki**: llevar a Kurama con vínculo 1 da exactamente lo mismo que llevar a Shukaku con vínculo 1.
Lo que cambia entre bestias es el **color de las partículas** y las **técnicas**. Por eso es una tabla de cuatro
filas y no de diez — y por eso el color del chakra que ya teníamos de DJT-160 acaba siendo la única señal visual
de qué forma llevas.

**Las técnicas llegan tarde, a propósito.** `form/main` solo ejecuta el bloque de la bestia con `jinchuriki_lvl
>= 3`. Los dos primeros niveles de forma son **solo aura**: la potencia llega antes que el arsenal. Y el nivel 3
es justo donde el mensaje cambia de "sientes que tu vínculo se fortalece" a "**te has hecho amigo de Kurama**" —
la bestia pasa a tener nombre en el mismo momento en que te presta sus técnicas. Es el mejor detalle del sistema.

**El vínculo se gana esperando.** Es el único progreso del juego que se mide en **tiempo con la bestia dentro**,
no en actos: `bond_main` suma un tick por tick sin que hagas nada. 2 horas por nivel con las dóciles, 3 con
Shukaku y el Ocho, **5 con Kurama**; y el último escalón (el que abre el Baryon) casi el doble — **8 horas** con
el Nueve Colas. El Diez Colas **no tiene vínculo**: `main` lo excluye del bloque.

**El Baryon no es un modo caro, es terminal.** Dura 12 000 ticks (10 minutos), duplica el chakra máximo y lo
rellena entero… y al agotarse `out_of_time` **extrae la bestia**, con despedida incluida ("This is farewell...").
No es un coste que puedas pagar dos veces. Modelado con esa consecuencia dentro del propio tick para que el
servicio no pueda olvidarla.

**Tres intenciones en una tecla** (K): pulsar transforma, **agachado** lanza la técnica de la bestia,
**corriendo** alterna el Baryon. El datapack usa tres ítems "activator" distintos; el patrón de payload con dato
ya estaba probado en las Ocho Puertas.

**Validación:** `./gradlew build` multiloader **verde**; **799 tests** (+12: los tres vetos, el préstamo de
chakra devuelto exacto, el Rinnegan del Diez Colas —incluido perderlo a media forma—, que el aura la fija el
nivel, que el Baryon **reemplaza** el aura en vez de sumarse, el umbral de técnicas y los tiempos de vínculo por
bestia). NeoForge y Fabric arrancan limpios; sin JVMs zombie.

**Diferido de F7** (contenido, no arquitectura): el **refuerzo a baja vida** (`jin_boost`: a 3 corazones la
bestia te presta 500 de chakra y absorción, con diálogo propio por bestia y nivel) — mecánica completa que merece
su propio lote; las **nueve técnicas insignia** restantes; y todo el **nodo del Diez Colas** (Estatua Gedo,
Tenpenchii, Orbes Buscadores de la Verdad), que converge en **F9** como estaba planificado.

---

### Balance de la Fase 7

Cuatro tickets, y el hilo conductor fue **una sola decisión de diseño sostenida**: `BeastMove` con un
`LivingEntity` por lanzador en vez de un `ServerPlayer`. Esa línea es lo que impide que las técnicas vuelvan a
partirse en dos como ya les había pasado en el datapack — donde las dos Bolas Bestia con Cola llevaban tiempo
divergiendo sin que nadie lo notara (100 vs 1200 ticks de vida, distinto daño, y solo una sabía de la absorción
del Camino Preta).

**La ficha de `[S09]` acertó en casi todo**, al contrario que las tres de F6. La única corrección fue el
**"+8000"**, que resultó ser **1000 por cola**. A cambio, los dos riesgos que sí anticipaba (S09-R2 duplicación,
S09-R6 bossbars por NBT) eran reales y se resolvieron por diseño, no por parche.

**Piezas de fases anteriores que encajaron sin tocarlas:** `TemporaryGrantService` (F3, escrito con un javadoc
que decía "consumidor real: F7"), el arnés `ToggleableModeService` (F6), `NinjaProjectile` (F4) y el framework
`ToggleableMode` (F1). Ninguna necesitó cambios.

**Siguiente: F8** (ítems, invocaciones, throwing/FTG, IA shinobi, comercio) — que además desbloqueará los
disparadores reales de medio F6 y F7: el Injector del sello maldito, el ítem del SOAH, los huevos de invocación y
el ítem de chakra que sella la bestia.

## 2026-07-29 · F8/DJT-170 — Ítems: tres de los cuatro campos que pedía la ficha ya tenían dueño · **ARRANCA F8**

Abre la Fase 8 y `EP-ITEMS`.

**El hallazgo es de contabilidad, no de mecánica.** La ficha pedía un `ItemFlags/DnaState` con cuatro campos:
`oiled`, `maskId`, `pills` y `dna`. Al abrir el datapack, **tres ya estaban modelados** en fases anteriores, y
duplicarlos habría creado dos fuentes de verdad para lo mismo:

- **`oiled`** (aceite de sapo) vive en `SageState` desde **F6/DJT-135**: es un modificador de la velocidad de
  carga de energía natural, no un flag de inventario.
- **`dna`** no es estado propio en absoluto: implantar concede naturalezas y KG, que viven en `NatureProfile`
  desde **F3** — incluidas las células de Hashirama (`hashiramaDna`).
- **`pills`** son cargas **del ítem** (`PillCount`), no del jugador; la resaca es un efecto temporal.

Queda **un solo campo real**: la máscara puesta. `ItemFlags` tiene exactamente ese, y el javadoc explica por qué
los otros tres no están — para que nadie los "eche en falta" y los añada.

**Los 26 ADN cuadran exactos, y solo si separas las tres familias.** El datapack los multiplexa sobre un
`d.dna_tmp`, pero conceden cosas distintas: **7 naturalezas** + **18 Kekkei Genkai** + **las células de
Hashirama**, que no son un KG (no escriben ningún `d.kg_*` sino `d.has_hsdna`). Eso ya estaba visto en F3 —el
javadoc de `KekkeiGenkai` lo explica y por eso el enum tiene 18 y no 19— así que `DnaType` lo respeta en vez de
forzarlas dentro. 7 + 18 + 1 = 26.

**Implantar sale mal dos de cada tres veces** (`dna_rng` 1..3, gana el 1) y fallar **consume el ADN** además de
dejar náusea, debilidad y veneno. Un ADN raro se puede perder tres veces seguidas: es el coste de jugar a ser
Orochimaru.

**Salvo dos veces, y las dos cuentan la misma historia.** El azar no manda si **tu cuerpo ya aceptó ese linaje**:
Madera teniendo ya células de Hashirama, o células de Hashirama siendo del clan **Senju** —el de Hashirama—. Son
las dos únicas excepciones del datapack y ninguna es de balance.

**Y lo que ya tienes no se te cobra**: `idna_alr` anula las **dos** etiquetas (ni éxito ni fallo) y marca
`d.dont_take`, así que el ítem **no se consume**. Un no-intento, no un intento perdido — que es justo lo que
evita quemar un ADN raro por despiste. Modelado como un cuarto resultado (`ALREADY_OWNED`) para que el ítem no
pueda equivocarse al decidir si gastar el stack.

**La máscara es estado, no casco.** El datapack la mete en `armor.head` y por eso te veta llevar casco
(`masks/check_eye` aborta si el slot está ocupado). Aquí es estado — **la misma decisión que ya se tomó con los
ojos en F5**, y por el mismo motivo. Consecuencia asumida y buscada: puedes llevar máscara y casco.

Detalle que sí hubo que respetar: ocultar el nombre se hace con un **equipo**, y un jugador solo puede estar en
uno. El datapack ya vivía con eso (al ponértela hace `team join MaskHidden`, al quitártela llama a
`clans/join_team`), así que aquí `MaskService` llama a `ClanTeamService.sync` — que **ya existía y dejó anotado
desde F3 que el equipo `MaskHidden` era "de los ítems de F8"**. El sufijo del clan desaparece mientras llevas
máscara; es lo que tiene esconder quién eres.

**Encadenar pastillas no encadena resacas.** `eat` solo encola la resaca `unless ration_pill_queued`: comerte las
cinco seguidas te da las cinco recargas y **una sola** resaca. Es un detalle facilísimo de perder al portar, y es
lo que hace que atiborrarse sea una jugada válida en vez de un suicidio. Un `putIfAbsent` lo dice mejor que la
bandera + `schedule` del original.

**Cinco ítems reducidos a un contador.** `ration_pills/eat` **sustituye el ítem entero** en cada mordisco: cinco
`carrot_on_a_stick` distintos con su `CustomModelData` y su lore, solo para mostrar "Pills Left: 3". Aquí son
cargas en la durabilidad, que además pinta la barra vanilla sin escribir nada.

**Escalas:** identificar pide medicina **63** y implantar **75** (datapack 250 y 300, ÷4 — la convención de
DJT-082).

**Comando de QA `/dojutsuitem`**: `get`, `dna give [type]` (sin argumento, sin identificar), `dna implant <type>`
(intento real), `mask <type>`, `pills`.

**Validación:** `./gradlew build` multiloader **verde**; **815 tests** (+16: las tres familias sumando 26 exactos,
que las células de Hashirama no son ni naturaleza ni KG, los bordes de la tirada 1/2/3, las dos excepciones
garantizadas —y que no se contagian a otros KG—, que un garantizado prende con la peor tirada, que lo ya poseído
se comprueba **antes** del dado, la fracción de chakra por pastilla y la simetría de poner/quitar máscara).
NeoForge y Fabric arrancan limpios; sin JVMs zombie.

**Diferido de DJT-170** (contenido, no arquitectura): las **píldoras de colores** del Akimichi (rojo/amarillo/
verde con `pill_stage`, atadas al Modo Mariposa del clan), las **herramientas quirúrgicas** (el implante de ojos
ya existe desde F5, solo falta el ítem), y los **pergaminos** (experiencia, médico, sage, entrenamiento). Todos
son ítems finos sobre servicios que ya existen. Y los **modelos** de los nuevos ítems → F10, con el resto.

**Siguiente: DJT-175** (`ContractService`/`SummonService`) — invocaciones, con la vida en la propia entidad y no
en un selector global por tick (S15-R3).

## 2026-07-29 · F8/DJT-175 — Invocaciones: el ancla de F4 era la respuesta a S15-R3

Cierra `EP-SUMMONING`.

**S15-R3 se resolvió reutilizando una primitiva de tres fases atrás.** El riesgo era "tiempo de vida por selector
global", y el datapack lo confirma: `main/tick` corre **dos selectores por tick** sobre
`@e[type=#dojutsu:contractable,tag=d.summon]` —uno suma `d.summon_time` a cada invocación viva, otro mata a las
vencidas— y eso se ejecuta **siempre**, haya invocaciones o no.

La solución no fue escribir una entidad nueva: cada invocación nace con un **`AbilityAnchor` pegado**, que ya
tiene **caducidad por construcción** desde F4/DJT-071 (la vida es parámetro obligatorio y al expirar corre su
callback). La criatura desaparece porque su ancla venció, no porque alguien barra el mundo buscándola. Con cero
invocaciones el coste es literalmente cero. El ancla se escribió para las habilidades oculares de F5 y resulta que
era exactamente la primitiva que pedía este riesgo.

Matiz a favor del jugador: el ancla hace `discard()`, no `kill()`. El datapack usa `kill @s`, que **suelta botín y
cuenta como muerte**; una invocación que se desvanece no debería dar carne de vaca. Divergencia consciente.

**Invocar no cuesta chakra.** La ficha decía "invocar por tier (**coste**)". No hay ni una línea de chakra en
`jutsu/summoning/cast`: lo que se paga es **tiempo**. El veto arranca en 600 ticks (30 s) y baja a 200 (10 s) según
el fuinjutsu — el recurso de un maestro del sellado es su propia maestría.

**Firmar y usar son dos puertas distintas**, y es fácil no verlo porque los números se parecen. Firmar exige rango
**Chūnin** para cualquier tier y fuinjutsu solo en mid/high; usar exige fuinjutsu **también en el tier bajo**. Se
puede acabar con un contrato firmado que todavía no puedes usar — coherente: firmar es un pacto, invocar es
pagarlo.

**Inconsistencia del datapack anotada:** el tier bajo abre a fuinjutsu 300 (mod **75**) pero `cast` exige 500 (mod
**125**). Entre esas dos cifras pasas la puerta del tier y **después** recibes "Requires higher Fuinjutsu!". El
suelo efectivo es 125; portado así y documentado en `SummonTable`.

**Firmar mata a la criatura.** `attempt_form_contract` acaba en `kill @s`: el bicho con el que firmas **no
sobrevive**. Suena brutal y lo es, pero cambia cómo se siente el sistema — no coleccionas amigos, sellas un
linaje. Portado (con `discard`, sin botín).

**27 especies eran 108 líneas repetidas cuatro veces.** El datapack las multiplexa a mano en `contract_main`,
`summon_main`, `setup` y `do_summon` — añadir una especie obliga a tocar los cuatro. Ahora es **un JSON por
especie** y cero código: un pack puede añadir contratos sin recompilar (RA-3). Reparto verificado: 13 en el tier
bajo (granja), 12 en el medio (monturas y bestias), 2 en el alto (aldeano y mercader errante). Y `tame`/`saddle`/
`chest` son **datos de la especie**, no ramas: las monturas se invocan domadas y con silla, burro y mula además
con cofres.

**Validación:** `./gradlew build` multiloader **verde**; **823 tests** (+8: las dos puertas por separado, que el
tier bajo no pide fuinjutsu para firmar pero sí para usar, el rango extra del alto, los tres tramos del veto valor
a valor y la inconsistencia de suelos como test explícito). NeoForge y Fabric arrancan limpios y cargan los
**27 contratos**; sin JVMs zombie.

**Diferido:** el **círculo de invocación** como visual propio (hoy son partículas de humo, como el datapack antes
de tener modelos) → F10; y las invocaciones **de combate** con IA propia (los sapos de Jiraiya y compañía), que en
el datapack no existen — son mobs vanilla domados.

**Siguiente: DJT-180** (`ThrowingService` + `FtgMarkerService`) — kunai y shuriken sobre `NinjaProjectile`, y las
marcas del Vuelo del Dios del Trueno en el Attachment para que no dependan del chunk.

## 2026-07-29 · F8/DJT-180 — Arrojadizas y Vuelo del Dios del Trueno: la marca sale del mundo

Cierra `EP-THROWING`.

**El hallazgo que reordena el ticket: el datapack usa `forceload` para que la marca sobreviva.** En
`throwing/move`, cuando el kunai del Dios del Trueno se clava, ejecuta **`forceload add`** sobre su chunk; y
`teleport`/`reset` hacen `forceload remove`. Es decir: **cada marca mantiene un chunk cargado indefinidamente**, y
si algo mata el kunai por cualquier otra vía el forceload queda **huérfano para siempre**. Eso es exactamente el
borde que la ficha señalaba ("marca en chunk descargado") — y el parche del autor es peor que el problema.

Aquí la marca son **coordenadas en el estado del jugador** (`GlobalPos`: dimensión + posición, en el Attachment).
No depende de ningún chunk, **funciona entre dimensiones por construcción** y no hay nada que liberar. El kunai
clavado pasa a ser la parte *visible* de la marca, no la marca. S16 resuelto por modelado, no por parche.

**Y no hay múltiples marcas.** La ficha listaba "múltiples marcas (selección)" como caso borde. `reset` mata el
kunai anterior en cuanto lanzas otro, así que hay **exactamente una por jugador** — y teletransportarse la
**consume** (`kill @s` tras el `tp`). No es una red de puntos de viaje: es **una salida de emergencia** que
preparas y gastas. Es un `Optional`, no una lista, y no por simplificar.

**Dos daños que es fácil confundir.** El atributo del item (5 el kunai, 3 el shuriken, 4 el fuma) es para
**blandirlo**. Lanzadas, las cinco armas hacen **lo mismo**: `instant_damage` amp 0, seis puntos. Un fuma shuriken
no pega más por volar. Los tests lo fijan explícitamente porque es el tipo de detalle que un port "razonable"
cambiaría sin darse cuenta.

**El shuriken vuela más rápido que el kunai** (0,8 vs 0,5 bloques/tick) — contraintuitivo, pero es lo que dice
`move`. A cambio el kunai se lanza **el doble de seguido** (veto de 10 ticks frente a 20). Portado tal cual.

**Dominar el salto lo abarata cinco veces**: de 50 de chakra a **10** en el nivel 21 de la técnica. Y el **clan
Namikaze** —el de Minato— gana el **doble** de XP por salto. Cap nivel 30. Además apareces **3 bloques por
encima** de la marca, no en el punto exacto: si clavaste el kunai en una pared, sales arriba y no incrustado.

**El proyectil y la recuperación ya existían.** El datapack invoca un armor stand por tiro y lo teletransporta a
mano cada tick comprobando el bloque de delante en cuatro pasos; `NinjaProjectile` (F4/DJT-070) ya hace eso con
raycast y **dueño por UUID** — que es el riesgo **S16-R2** resuelto de antes, sin el `d.throw_ply`/`d.throw_as`
pareado por scoreboard. Y `throwing/drop` reconstruye a mano el NBT de cada arma para soltarla al suelo tras 120
ticks; aquí el proyectil **suelta su propio item** al clavarse y recogerlo es la mecánica vanilla, sin código.

**Validación:** `./gradlew build` multiloader **verde**; **834 tests** (+11: las dos velocidades, el veto doble
del kunai, la separación entre daño en mano y daño lanzado, que solo el FTG es marca y no se recupera, los tres
tramos de coste del salto, el doble de XP del Namikaze, el cap de nivel, y que marcar **reemplaza** —incluso entre
dimensiones— y saltar consume). NeoForge y Fabric arrancan limpios; sin JVMs zombie.

**Diferido:** el **shuriken rotando** en vuelo (`throwing/rotate`) es presentación → F10 con el resto de visuales;
y el **Rasenshuriken** aparece en `move` como un arrojadizo más, pero es un **jutsu** del catálogo de F4, así que
se enganchará ahí cuando se implemente.

**Siguiente: DJT-185** (`ShinobiEntity` + `ShinobiCombatAi`) — el de mayor riesgo de F8: la ficha avisa de que el
datapack **estaba incompleto** (WIP con `say` de depuración), así que la IA hay que **diseñarla**, no portarla.

## 2026-07-29 · F8/DJT-185 — IA shinobi: el único sistema del proyecto que hay que diseñar

Cierra `EP-SHINOBI-AI`, el ticket marcado como el de mayor riesgo de F8 (**RM-5**).

**La ficha acertó: el datapack está a medias, y de forma literal.** `shinobi/ai/get_move` tiene **seis ramas** y
solo dos hacen algo — lanzar un kunai y un `great_fireball`. Las otras cuatro son `say do nothing (0)` y
`say cast stronger jutsu`. Y `ai/get_jutsu`, que lista **30 jutsus**, **no se llama desde ningún sitio**: es
código muerto con un `say` pegado a cada cast. Portarlo literalmente sería portar un depurador a medias.

**Pero el datapack sí decide dos cosas, y las dos se respetan.** El **ritmo** está terminado y es **idéntico al de
las bestias** de F7 — decide cada **60 ticks**, solo con un jugador a **32 bloques**, y tira el **mismo dado 0..5**
donde **la mitad de los turnos no hace nada**. Eso no puede ser casualidad: el autor tenía un patrón de IA y lo
aplicó a los dos sistemas. Y la **intención** de cada tirada está declarada en los propios `say`: el 1 es kunai, el
2 un jutsu débil, el 3 uno más fuerte. Así que la mitad del "diseño" ya estaba escrito en los mensajes de
depuración.

**Lo genuinamente nuevo es la distancia.** El datapack no mira dónde está el objetivo, así que un shinobi pegado a
ti te lanzaría una bola de fuego a los pies. Aquí el dado sigue mandando **cuándo** actúa y con qué intención, y la
banda de distancia **filtra** lo que tiene sentido: a bocajarro pelea a mano, a media distancia tira kunai, de
lejos lanza jutsus (y un kunai desde lejos se convierte en jutsu, porque no llegaría). Está marcado como diseño
nuevo en el javadoc y fijado con tests para que no derive.

**S17-R3 estaba cerrado desde F4, en dos sitios y sin que hiciera falta tocar nada:**
- `CastContext` decía en su javadoc, cuatro fases antes de que existiera un solo NPC: *"No asume jugador
  (S17-R3): un NPC con IA implementa esta interfaz igual que un Player"*.
- `JutsuEffect.apply` ya recibía un **`LivingEntity`**, no un `ServerPlayer`.

El shinobi entra por el **núcleo genérico** `JutsuCastPipeline.cast(UUID, ...)` — el mismo que usa el jugador tras
su sobrecarga de conveniencia — así que pasa por **las mismas puertas**: naturaleza, afinidad, Kekkei Genkai y
coste. Un shinobi no puede saltarse un requisito que un jugador no puede saltarse. Tercer "ya estaba anticipado"
de la fase, y el más limpio.

**La tabla de amenaza sí estaba completa**, y es exacta: la vida crece **de 120 en 120** del Académico al Jōnin y
el **Kage rompe el patrón** con 700 en vez de 720. Guardada como tabla, no como fórmula, precisamente por eso. Los
seis: 120 / 240 / 360 / 480 / 600 / 700, `follow_range 64`, `chakra 10000`, `aff_fire 100` y **sin botín**.

**Y una entidad extra que desaparece.** El datapack invoca un `zombie` con nombre y le cuelga un **armor stand
flotante** para mostrar `Threat: Chūnin` — más un barrido por tick (`spawn/internal/main`) solo para
teletransportar esa etiqueta y matarla si su shinobi se fue. Aquí el nivel de amenaza es estado **sincronizado** y
el título es el nombre de la propia entidad: ni armor stand, ni barrido, ni etiquetas huérfanas.

**Edo Tensei: lo que hay y lo que no.** La reanimación existe como **resultado** (los cuatro `spawn/undead_*`) pero
**no hay técnica que la dispare**: se obtienen con un huevo de invocación. O sea que el Edo Tensei del datapack es,
literalmente, un ítem de creativo. `EdoTenseiService` es la **puerta** con los seis niveles; el disparador queda
para el ítem (F8) o el jutsu narrativo (F9), sin tener que reimplementar nada.

**Validación:** `./gradlew build` multiloader **verde**; **845 tests** (+11: la tabla de vida valor a valor
incluido el escalón roto del Kage, que la mitad de los turnos es IDLE, que a bocajarro las tres intenciones caen en
melee, que de lejos el kunai se vuelve jutsu, que un Académico sin jutsus siempre tira kunai —y de lejos no hace
nada—, la contigüidad de las bandas y que el ritmo coincide con el de las bestias). NeoForge y Fabric arrancan
limpios; sin JVMs zombie.

**Sin validar en runtime:** el renderer y el **combate real** (que persiga, tire kunai y castee). Piden cliente
gráfico, igual que las bestias.

**Diferido:** el **roster de jutsus por nivel** es diseño nuevo y conservador (solo fuego, la afinidad que el
datapack le da al aparecer); ampliarlo a otras naturalezas es contenido, no arquitectura. Y el **protector de
frente** por aldea (24 combinaciones de color × aldea en `give_forehead_protector`) es puro arte → **F10**.

**Siguiente: DJT-190** (`ShinobiVillagerService` + ofertas JSON + `TraderSpawnPolicy`), que **cierra F8**.

## 2026-07-29 · F8/DJT-190 — Comercio: 36 líneas de NBT ilegible pasan a dos JSON · **FASE 8 CERRADA**

Cierra `EP-TRADING` y con ella toda la Fase 8.

**RB-4 en su forma más pura.** El datapack construye las ofertas **con el NBT literal dentro de la función**:
`trades/setup_shinobi` tiene **14** líneas de `data modify ... Offers.Recipes append`, y cada una lleva el ítem
entero incrustado —`CustomModelData`, lore, atributos, durabilidad— en una sola línea de miles de caracteres.
`setup_trader` tiene **22** más. Cambiar un precio significa editar una línea ilegible; añadir una oferta, copiarla
y rezar. Ahora son dos JSON de cinco campos por oferta, y el ítem se referencia por su id de registro: el objeto ya
sabe cómo es.

**Conversión por evento, no por barrido.** `setup_custom_entities` es un bucle `schedule 1s` que **recorre todos
los aldeanos y mercaderes del mundo cada segundo** preguntando si ya los procesó (tag `d.tsetup`). Funciona, pero
el coste es permanente y crece con la aldea. Aquí es `EntityEvent.ADD`: se decide **una vez, al aparecer**. Ni
barrido, ni tag de "ya visto", ni coste con cero comerciantes — el checklist de la ficha lo pedía explícitamente.

**Y el catálogo informa de lo que aún no existe, en vez de callarlo.** Las ofertas del datapack incluyen mercancía
cuyo ítem todavía no está implementado (bombas de humo, pergaminos, ojos como ítem). Había tres opciones y dos eran
malas: recortar el catálogo (y perder la referencia de lo que falta) o fallar la carga (y quedarse sin
comerciantes por mercancía futura). La tercera: **declararlo completo y contar en el log lo que falta**. El arranque
dice literalmente `2 catálogos (24 ofertas, 15 pendientes de su ítem)` — así que hoy 9 ofertas funcionan y las
otras **aparecerán solas** el día que su ítem se registre, sin tocar código.

**Dos números que se portan del revés con facilidad, y van con test propio:**

- **El ritmo del mercader es "veces por día", no un intervalo.** `trader/try` programa el siguiente intento a
  `24000 / rate` ticks — la tabla de 24 líneas del datapack es esa división escrita a mano, valor a valor
  (24000, 12000, 8000… 3429 para rate 7). La config no dice cada cuánto aparece: dice **cuántas oportunidades hay
  al día**.
- **La "probabilidad" va al revés.** `traderspawnchance` tira en el rango **[chance, 10]** y gana el **10**. O sea
  que `TraderSpawnChance = 10` es **certeza** y `= 1` es una de cada diez: el número no es la probabilidad, es
  **cuánto se acerca al techo**. Portarlo del revés habría sido un error silencioso.

**Y solo uno de cada diez aldeanos es un shinobi** (`trades_rng` 0..19, gana 0..1 = **10%**). El mercader errante,
en cambio, se convierte **siempre**: el datapack no le tira dados, porque ya es raro de por sí. Encontrar un
shinobi significa algo — si todos vendieran kunai, no serían shinobi, serían una tienda.

**Validación:** `./gradlew build` multiloader **verde**; **855 tests** (+10: el 10% de conversión en sus bordes, la
división de "veces por día" valor a valor incluido el redondeo del 7, el cap en 24, la dirección de la
probabilidad —certeza con 10, 1/10 con 1—, el clamp fuera de rango y el saneo de una oferta con precio 0). NeoForge
y Fabric arrancan limpios y cargan los 2 catálogos reportando las 15 pendientes; sin JVMs zombie.

**Diferido:** el **ítem** de cada mercancía pendiente (bombas de humo, pergaminos, Kotarō, aceite de sapo, ramen,
píldoras de colores, herramientas quirúrgicas, ojos) — el catálogo ya los espera. Y la **invocación forzada** del
mercader por la política (hoy `TraderSpawnPolicy` decide *si* debe aparecer; quien lo invoque es trabajo de F9,
donde vive la generación del mundo).

---

### Balance de la Fase 8

Cinco tickets, y el hilo conductor fue distinto al de F7: aquí no hubo una decisión de diseño que sostuviera la
fase, sino **cinco veces la misma comprobación** — *¿esto ya existe?*

**Tres piezas de fases anteriores encajaron sin tocarlas, y las tres estaban anotadas por escrito:**
- `TemporaryGrantService` (F3) decía *"consumidor real: F7 (bijuu)"* → lo usó el sellado de DJT-165.
- `ClanTeamService` (F3) decía *"el equipo `MaskHidden` es de los ítems de F8"* → llegó en DJT-170.
- `CastContext` (F4) decía *"No asume jugador (S17-R3)"* y `JutsuEffect.apply` ya tomaba un `LivingEntity` → el
  shinobi de DJT-185 castea por el mismo pipeline, **cero cambios**.

Y una cuarta que no estaba anotada pero encajó igual: el **`AbilityAnchor`** de F4 resolvió S15-R3 (la caducidad de
las invocaciones) porque ya tenía caducidad por construcción.

**Los cuatro riesgos de la fase se cerraron por modelado, no por parche:**
- **S15-R3** (vida por selector global) → ancla por invocación.
- **S16** (marca en chunk descargado) → `GlobalPos` en el Attachment, y **desaparece el `forceload`** con el que
  el datapack mantenía un chunk cargado por marca.
- **S17-R3** (caster no-jugador) → ya estaba resuelto en F4.
- **RB-4** (catálogo hardcodeado) → dos JSON, con recuento honesto de lo que falta.

**Correcciones de ficha de F8:** de los 4 campos que pedía `ItemFlags`, **tres ya tenían dueño**; invocar **no
cuesta chakra**; **no hay múltiples marcas** FTG (hay una, y saltar la consume); y la IA shinobi estaba
**literalmente a medias** (`say do nothing`), aunque su ritmo sí estaba decidido.

**Siguiente: F9** (Mundo, narrativa, Seis Caminos, Diez Colas, Árbol Divino) — la cúspide, donde convergen los
hilos que F5, F6 y F7 dejaron abiertos a propósito.

---

## 2026-08-01 · F10/DJT-225 — Los diecisiete ítems que nadie creó nunca

Este ticket no añade contenido: **enciende contenido que ya estaba escrito**. Al empezar había dos catálogos
declarando mercancía que no existe y un recetario de drop-crafting con **9 de sus 16 combinaciones inertes**.

**Lo primero fue contar bien.** El encargo hablaba de «los 8 ítems de F8 pendientes: bomba de humo, ramen ×2,
pergaminos médico/de retirada/de sabio, sello explosivo suelto». Eso son **siete**. El octavo estaba escrito
desde DJT-206, en `CraftingTable.PENDING_NATIVE_RECIPES`, y es el **tanto**: `data/dojutsu/recipes/` tiene 13
recetas, el mod había portado 5, quedaban 8. Manda el datapack.

**El ramen repone 150, y es el hallazgo que más fácil se porta mal.** `chakra/eat_ramen` dice `+100`, así que
lo natural es escribir 100 y pasar. Pero el ramen es `cooked_beef{Ramen:1b}` y **`cooked_beef` está dentro del
tag `dojutsu:food`**, el que dispara `player/eat_food`. Al comer un ramen se cumplen **los dos** advancements
y corren **las dos** funciones: 50 + 100. El ramen no sustituye la reposición base, la suma. Un tercio del
efecto vivía en un archivo que no menciona el ramen por ningún lado.

**La bomba de humo no ciega a nadie.** Uno abre `items/smoke_bomb/smoke.mcfunction` esperando un `blindness` y
no hay ninguno: son 100 partículas `large_smoke` por tick durante 120 ticks y un `redstone_torch.burnout` a 10
bloques. La cortina es **literal** — tapa la vista de quien mire a través, y a quien no le tape no le hace
nada. Portarla con un `MobEffect` habría sido más cómodo de escribir, más fácil de balancear, y habría
cambiado el juego: un efecto de estado ignora las paredes y la geometría, y una nube de partículas no.

**El sello explosivo es una mina, no una granada.** `place` fija `d.extagtimer 200`, y hasta que ese contador
no llega a 0 no se marca `d.primed`. Son **diez segundos** de armado en los que no lo dispara nadie, y esa
espera es la mecánica: quien lo suelte a sus pies y se quede, lo detona él mismo. Después detona con
**cualquier cosa** que entre a 5 bloques —el selector sólo excluye cuadros, marcos, soportes de armadura,
ítems y los demás sellos: todo lo que no se mueve por su cuenta—. Y reparte **dos** daños distintos, que es
fácil leer como uno: la explosión del `tnt_minecart` (con `TNTFuse:0` y sin velocidad, potencia **4.0**
exacta, la misma que el kunai con sello) **y además** un `instant_damage` amplificador 1 en el mismo radio,
que es un golpe mágico que la armadura no para y que la distancia no atenúa.

**El Diez Colas no tiene huevo craftable.** Hay diez `give/tailed_beast/spawn_egg/*` pero
`main/internal/crafting/tb/` tiene **nueve** archivos. El décimo huevo del datapack es puro creativo. Se
registran nueve; registrar el décimo habría creado un ítem sin forma de obtenerse, y su equivalente exacto ya
existe: `/dojutsubeast summon ten_tails`.

### Dos decisiones que valía la pena razonar

**Se dispara al aterrizar, no al soltar.** Los dos predicates (`items/smoke_bomb`, `items/explos_tag`) exigen
`OnGround:1b`. Importa: un sello armado a la altura de los ojos quedaría flotando, y una cortina de humo que
saliera del jugador no taparía una retirada. El datapack lo resuelve recorriendo **todas** las entidades ítem
del mundo cada tick. Aquí el alta es reactiva (`PlayerEvent.DROP_ITEM`, que Architectury 13.0.8 implementa en
los dos loaders — NeoForge por `ItemTossEvent`, Fabric por mixin en `Player#drop`) y sólo entra en la lista de
vigilancia lo que de verdad es una bomba o un sello. El bucle no desaparece —"tocar el suelo" no es un evento
en Minecraft— pero su coste pasa a depender de cuántas bombas hay en el aire, que casi siempre es cero, en vez
de cuántos ítems hay en el mundo. Con un techo de 400 ticks para que un ítem que nunca aterriza no se quede
vigilado para siempre.

**El sello colocado es la primera entidad persistente del mod que no es una criatura.** El `AbilityAnchor` de
F4 encajaba en todo —tick propio, aislamiento de fallos, una sola vía de retirada— salvo en lo único que aquí
importa: `shouldBeSaved()` devuelve `false`. Una trampa se deja puesta y se vuelve a por ella luego, quizá
tras reiniciar el servidor; con un ancla, todas las minas del mundo desaparecerían al descargar el chunk y
nadie lo notaría hasta pisar donde ya no hay nada. El `armor_stand` del datapack persiste, y
`ExplosiveTagEntity` también. La cortina de humo, en cambio, **sí** es un `AbilityAnchor`, y sin reservas: es
transitoria por definición. Es el mismo criterio aplicado dos veces con resultados opuestos, que es como
debería quedar.

### La puerta que DJT-206 dejó escrita a medias

`CraftingGateService` decía por escrito, desde F9: *"De las cuatro, la única cuyo item existe hoy es el
contrato de invocación"*. Ahora existen las cuatro y la puerta está entera:

| Receta | Puerta (escala del mod = datapack ÷ 4) | Además |
|---|---|---|
| `summoning_contract` | fuinjutsu ≥ 75 | — |
| `medical_scroll` | medicina ≥ 75 | — |
| `removal_scroll` | fuinjutsu ≥ **250** | la puerta más alta del juego: la mitad del tope de habilidad |
| `sage_scroll` | sabio **y** senjutsu ≥ 75 **y** energía natural ≥ 50 | **gasta** esos 50, y sólo si sale bien |

La energía natural es lo único que **no** se reescala: `chakra/main` fija `d.max_sagechakra` a 100, igual que
`NaturalEnergyTable.MAX_CHARGE`, así que el 50 del datapack es 50 aquí. Los cuatro reembolsos
(`loot_tables/crafting/items_*`) devuelven la receta exacta, ingrediente a ingrediente.

Y los pergaminos **no se gastan si fallan**: el datapack hace el `clear` dentro de la rama con éxito. Un
pergamino de sabio usado por quien no es sabio avisa en rojo, suena el yunque y se queda en el inventario.

### De propina

El **pergamino médico hace dos cosas**, no una: llena el chakra **y** pone `d.eye_strain` a 0. Es la única vía,
aparte de dormir, para quitarse la fatiga ocular de golpe. Y se añadió la oferta del **Pergamino de Retirada**
al mercader errante (48 esmeraldas, 1 uso, 6 de XP — `setup_trader` línea 15): estaba en el datapack y faltaba
en el catálogo del mod.

**Divergencia anotada, no corregida:** el catálogo del mercader errante del mod y el del datapack **no son el
mismo** (el datapack vende también inyector, píldoras de despertar mental, Kotarō, pergamino de entrenamiento,
Kubikiribōchō, Samehada, Sword of Kusanagi y pergamino de experiencia, y sus ofertas de ojos cuestan 64+32
esmeraldas, no 64). Eso es deuda de DJT-190, no de este ticket; queda escrito aquí para que DJT-223 lo recoja.
De paso: `kubikiribocho` anuncia "Kenjutsu: 800" en el datapack y el mod lo registra con `kenjutsuReq` 0 —
inofensivo hoy (nada lo lee salvo la Samehada), pero es una cifra que se perdió.

**Validación:** `./gradlew build` multiloader **verde**; **930 tests** (+18: los 120 ticks y las 100 partículas
de la bomba, los 200 de armado y la doble fuente de daño del sello, las tres puertas nuevas con sus bordes y
sus reembolsos ingrediente a ingrediente, y que los ids del enum de pergamino son los mismos que los de la
receta y el ítem). NeoForge (21.1.235) y Fabric (0.16.10) arrancan **limpios y con idéntica carga**: 1303
recetas, `2 catálogos (25 ofertas, 12 pendientes de su item)` y `Drop-crafting cargado: 16 combinaciones (0
pendientes de su item)`. Cero líneas ERROR atribuibles al mod; los cinco `No data fixer registered` son el
ruido vanilla de toda entidad custom, ahora cinco porque hay una más. Sin JVMs zombie.

**Sin validar en partida:** todo lo visual y lo que depende de física — que la cortina de humo tape de verdad,
que el sello se vea donde cayó y estalle al acercarse, que los nueve huevos invoquen a su bestia y no a otra,
y que los modelos 3D del tanto y los tres pergaminos se vean bien. Nada de esto lo ve un test ni un servidor
headless (lección de DJT-205: dos versiones pasaron 895 tests en verde sin funcionar en partida). Entra en el
checklist de DJT-223.

### Cómo probarlo

Arranca el cliente (no vale el servidor headless: todo lo que queda por ver es visual o físico):

```bash
./gradlew :neoforge:runClient
```

Ya dentro, en un mundo creativo, los ítems nuevos por el atajo de QA:

```bash
/dojutsuitem egg nine_tails
```

```bash
/dojutsuitem smoke_bomb
```

```bash
/dojutsuitem explosive_tag
```

```bash
/dojutsuitem scroll medical
```

```bash
/dojutsuweapon tanto
```

```bash
/give @s dojutsu:ramen
```

Suelta la bomba de humo (Q) y comprueba que la cortina sale **donde cayó el ítem**, no en tu mano, y que dura
6 s sin aplicar ningún efecto. Suelta el sello, aléjate, espera 10 s y vuelve a acercarte: debe estallar sólo
entonces. Usa el huevo **sobre un bloque** y confirma que sale Kurama, no Shukaku.

Para el crafteo gateado del pergamino de sabio, primero quédate **por debajo** del requisito:

```bash
/dojutsusage become toad
```

```bash
/dojutsusage charge 100
```

```bash
/dojutsuprogression xp senjutsu 1
```

Craftea el pergamino (3 papel / 2 bloques de esmeralda / 1 manzana dorada / 3 sacos de tinta brillante): debe
rechazarlo, devolver esos mismos ingredientes y sonar el yunque. Ahora sube el senjutsu por encima de 75 y
repite: sale el pergamino y la energía natural baja 50.

```bash
/dojutsuprogression xp senjutsu 30000
```

Comprobación del ramen: vacíate el chakra, come uno y confirma que sube **150**, no 100.

```bash
/dojutsuchakra consume 500
```

```bash
/dojutsuchakra get
```

Y el drop-crafting, que es lo que este ticket desbloquea: tira al suelo, juntos, una estrella del Nether, un
bloque de diamante, un bloque de oro y lana naranja → sale el huevo del Nueve Colas.

---

## 2026-08-01 · F10/DJT-223 — La primera vez que se arranca el cliente

Nueve fases, ~500 clases, 930 tests, y todo se había validado con el **servidor dedicado**. Eso deja fuera, por
construcción, la mitad del mod: renderers, keybinds, HUD, pantallas y el atlas de texturas no existen en un
servidor. Este ticket arranca el cliente por primera vez.

### Lo que salió bien, y no era evidente

**Los dos loaders arrancan el cliente, entran en un mundo y no se cae nada.** Con
`--quickPlaySingleplayer` el cliente carga directo en un mundo de pruebas (`run/saves/dojutsu-qa`, creado
copiando el mundo del servidor dedicado), el jugador entra, el `OnboardingController` lo mete en
`SELECTING_CLAN`, llega el sync completo y el chakra empieza a regenerar. Se observó **+3 cada 120 ticks** y el
clamp exacto en 100/100: la tabla de `[S02]`, viva, en el cliente.

**Cero modelos y cero texturas sin resolver.** ~200 modelos de ítem cargados en los dos loaders sin un solo
`Unable to load model` ni `Using missing texture`. Es la primera confirmación real de que el porte de assets de
DJT-224 y los 19 PNG de DJT-225 están bien enlazados — hasta hoy eso era una suposición, porque un servidor
dedicado ni siquiera lee `assets/`.

**Los 6 renderers quedan registrados en ambos loaders.** La regla 5 dice que una `EntityType` sin renderer
revienta el cliente; nunca se había comprobado, y el `explosive_tag` de ayer era el sexto. No revienta.

**Y la GUI se ve.** La pantalla de creación del ninja se dibuja entera: título, subtítulo, «Random Clan» y los
**14 clanes**, cada uno con su icono y su color, con tooltips al pasar el ratón. El HUD (barra de chakra y
rango) se dibuja sobre el mundo y por debajo de la pantalla, que es donde toca.

### Lo que no se pudo automatizar, y por qué se deja escrito

Se intentó conducir la partida inyectando teclado y ratón en la ventana. **El movimiento del ratón llega**
—aparecen los tooltips de clan— pero **las pulsaciones no**: GLFW ignora la entrada sintética de `SendKeys`, y
`SetForegroundWindow` desde un proceso en segundo plano falla de forma intermitente en Windows, con lo que la
captura acaba fotografiando **otra ventana del escritorio**. Se abandonó la vía y se borró lo capturado.

La conclusión operativa importa más que el detalle técnico: **la verificación interactiva de este mod la tiene
que hacer una persona**. No es una limitación temporal que se pueda rodear con más ingenio; es la misma lección
de DJT-205 (dos versiones con 895 tests en verde que no funcionaban en partida) vista desde el otro lado. Por
eso el entregable de este ticket es un **checklist ejecutable**, no un informe de «funciona».

### La migración desde saves ya no es una suposición

La auditoría avisaba: se enchufaron **16 sub-estados** a lo largo de F1–F9 **sin subir nunca**
`CURRENT_DATA_VERSION`, y la cadena de migración está construida y sin estrenar. El argumento era «funciona
porque los codecs son opcionales». Cierto — pero nadie había cargado nunca un NBT de la época de F1 contra el
agregado de hoy.

Ahora sí: `LegacySaveMigrationTest`, 6 tests. Un save de F1 (sólo `onboarding` y `chakra`, **sin**
`dataVersion`) carga, conserva lo que traía, y **los 14 sub-estados que F1 no conocía caen a su `DEFAULT`**.
Migrar es idempotente, y un save de una versión *futura* no se degrada. Lo valioso no es que pase hoy: es que
el día que alguien añada un sub-estado con un campo **obligatorio**, ese test se pone rojo **antes** de que se
rompa la partida de nadie.

Sigue pendiente, y no bloquea: `CURRENT_DATA_VERSION` es 1 y la cadena tiene un solo paso identidad. Está bien
mientras todo sea aditivo; el primer cambio incompatible obliga a subir versión y escribir el paso de verdad.

### Paridad de adaptadores: auditada, y sin sorpresas

Se comparó archivo a archivo lo que hay en `fabric/` y en `neoforge/`. Los dos llaman a `init()` + `initClient()`
por el mismo camino, registran los **6** renderers, los **11** keybinds (con sus 12 claves de idioma, ninguna
huérfana) y los mismos eventos nativos: dormir por evento en ambos, comer por evento en NeoForge y por mixin en
Fabric, exactamente como documenta `[ADD/05]`. **No se encontró ninguna asimetría.** Los logs de carga de los
dos son idénticos línea a línea.

### Dos cosas que sí conviene mirar

1. **`Delta recibido antes del primer full; ignorado.`** Al entrar llega un delta S2C **antes** del full, en los
   dos loaders. Hoy es inofensivo —`ClientNinjaData` lo descarta a propósito y el full llega justo detrás— pero
   significa que algo emite un delta durante el join antes de que se haya mandado el estado completo. Si algún
   día el full tardara más, ese cambio se perdería sin ruido.
2. **El chakra regenera durante el onboarding**, con el ninja todavía sin crear. Es coherente con el datapack
   (el tick corre para todo jugador conectado), pero conviene que sea una decisión y no una omisión.

**Entregable:** `docs/checklist_paridad_cliente.md` — qué está verificado sin jugar y qué no puede estarlo, la
sesión de QA montada (mundo `dojutsu-qa` en los dos loaders + los 20 comandos con su sintaxis real), los cinco
bloques prioritarios de lo que **nunca se ha visto** (renderers de criaturas, menú ocular y Susanoo, Árbol
Divino por etapas, diálogo del Sabio, formas de jinchuriki) y una fila por sistema S01–S25 con casilla por
loader.

**Validación:** `./gradlew build` multiloader **verde**; **936 tests** (+6 de migración). Cliente y servidor
arrancados en NeoForge 21.1.235 y Fabric 0.16.10; sin JVMs zombie.

### Cómo seguir

```bash
./gradlew :neoforge:runClient --args="--quickPlaySingleplayer dojutsu-qa"
```

```bash
./gradlew :fabric:runClient --args="--quickPlaySingleplayer dojutsu-qa"
```

Ya dentro, y antes de nada:

```bash
/gamemode creative
```

Y a partir de ahí, `docs/checklist_paridad_cliente.md` §2 en orden: es lo que menos se ha visto y lo que más
superficie visual tiene.

---

## 2026-08-01 · F10/DJT-226 — Deuda de sistemas: el arnés, el Rinne Sharingan y las nueve andanadas

Tres cosas sin relación entre sí salvo la de siempre: alguien las dejó a medias y lo anotó por escrito.

### 1. Los dos modos que se quedaron fuera de su propio arnés

`ToggleableModeService` (F6/DJT-130) se extrajo **precisamente** del bucle que repetían `SusanooService` y
`TenseiganChakraModeService` — su javadoc lo dice con nombre y apellidos—, y los dos se quedaron sin adoptarlo.
Peor: `TenseiganChakraModeService` llevaba escrito *"cuando F6 traiga sage/sellos/puertas/SOAH conviene extraer
un arnés compartido; hasta entonces se mantiene el patrón"*. F6 lo trajo, cinco modos lo adoptaron, y estos dos
siguieron con su `Map<UUID, Mode>` a mano durante cuatro fases.

Ya no. **Siete de siete modos** usan el arnés.

**Antes de tocar nada, una pregunta de orden.** El arnés emite `ModeToggledEvent` en momentos ligeramente
distintos a los dos servicios (publica antes de que el Susanoo invoque su avatar, por ejemplo). ¿Rompe eso a
alguien? Serena (`find_referencing_symbols`) responde en un segundo lo que grep no: **nadie se suscribe a
`ModeToggledEvent`**. Sólo hay publicadores. Así que el refactor es neutro por construcción, y de paso queda
anotado que tenemos un evento de dominio sin un solo consumidor.

**El Susanoo no usa `toggle()`, y es correcto que no lo use.** Una pulsación sobre el Susanoo no es «enciende o
apaga»: son **tres** respuestas (manifestar / crecer una etapa / apagar). El arnés expone `activate` y
`deactivate` por separado justo para casos así, de modo que la escalera de etapas —lo único realmente propio de
este servicio— se queda intacta y lo que desaparece es el hospedaje.

**Un cambio de comportamiento, y es una corrección.** Cuando el Tenseigan Chakra Mode **caía** por chakra
agotado avisaba al jugador pero **no emitía** `ModeToggledEvent`; el Susanoo, en el mismo caso, sí. Ahora lo
emite el arnés, igual para los siete. Hoy es inerte —nadie escucha— pero deja de ser una diferencia arbitraria
que alguien habría heredado al escribir el octavo modo.

Neto: −60 líneas de hospedaje duplicado, misma API pública, mismos tests.

### 2. Las nueve técnicas insignia son la misma técnica

`BeastMoveRegistry` registraba **una** técnica. El plan de IA (`BeastAiPlan`) puede pedir la insignia de
cualquier bestia en tres de sus cuatro slots útiles, así que ocho de cada nueve bestias no hacían nada en la
mayoría de sus turnos.

Al abrir las nueve carpetas del datapack aparece el hallazgo del ticket: **son idénticas**. Mismos doce pasos de
0,1 bloques por tick, misma cuenta atrás de tres ticks antes de salir, mismo `instant_damage` amplificador 1 en
radio 5, misma vida. Lo único que cambia son **las partículas** — y un sonido de chapoteo en la del Tres Colas.

Así que hay **una** clase (`SignatureBarrageMove`) parametrizada por bestia, no nueve. Es el caso de manual de
RA-1 («una clase por familia, nunca por técnica»): portarlas literalmente habría multiplicado por nueve la
superficie de mantenimiento de un solo comportamiento.

**Y el temporizador no era un enfriamiento: era el alcance.** El `d.<N>t_<xx>timer` vive en la **bestia**, no en
el proyectil, y cuando llega a 0 el barrido de `tailed_beasts/main` le pone `d.hit` al disparo — o sea que lo
**detona**. Es la vida máxima del proyectil. Con la carga de tres ticks descontada, el alcance real es
**8,4 bloques**: son técnicas de corta distancia, coherentes con llamarse «perdigonada» y «andanada». Leerlo como
cooldown habría dado un proyectil de alcance infinito.

**El Nueve Colas vuelve a romper el patrón** —ya lo hizo en la XP de sellado (DJT-165)—: su timer vale **20** y
no 10, así que su andanada llega el doble de lejos que la de sus ocho hermanas.

Quedan fuera, y se anotan con sus números ya verificados para que el próximo ticket sea trivial: **Tenpenchii**
(Diez Colas: 3 rayos por objetivo en radio 10 + `instant_damage` amplificador 3 + trueno + 1200 t de
enfriamiento), **Truth Seeking Orb** y la **Bola Bestia con Cola del Diez Colas**.

### 3. El Rinne Sharingan tenía el roster del Rinnegan copiado

`rinne_sharingan.json` declaraba **exactamente** las seis habilidades del `rinnegan.json`. El ojo que corona el
juego —el que concede el Árbol Divino al florecer— no tenía nada propio.

En el datapack es un **menú de tres páginas**: la suya (Shinra Tensei + Amenominaka), la del Sharingan/Mangekyō
y la del Rinnegan, y se cambia de página con agacharse + slot del hotbar. Pero el mod tiene un **menú de
verdad** desde DJT-117, así que las páginas no se portan: **se disuelven**. El roster del Rinne Sharingan es la
**unión** de las tres, que es lo que el jugador podía alcanzar de todos modos, sin el rodeo de navegar.

**Amenominaka** es lo nuevo, y no es un teleport:

- Cuesta **8000 de chakra** —cuatro veces el Shinra Tensei, la técnica más cara del juego— y no se entiende
  hasta ver el selector: `as @a[distance=0..10] in <dimension> run tp @s ~ ~ ~`. No te llevas a ti: te llevas a
  **todos los jugadores en 10 bloques**, contigo, a las mismas coordenadas de otra dimensión. No es movilidad,
  es secuestrar una pelea entera.
- **La vuelta a casa se gana al irse**: la posición de regreso se graba sólo al **salir del Overworld**, y
  volver al Overworld la borra. Por eso «Posición original» aparece tachada hasta que te has ido de verdad.
- **Sin `forceload`** (mismo arreglo que la marca del Dios del Trueno en DJT-180): el datapack invoca un
  `marker` y **mantiene su chunk cargado** mientras tengas un regreso pendiente. Aquí el origen es un
  `GlobalPos` en `EyeState`: cuesta cero y sobrevive a los reinicios, cosa que el marker no hacía si alguien
  limpiaba entidades.

Los cuatro destinos son cuatro entradas del menú servidas por una sola clase parametrizada. Y `canApply` aborta
**sin cobrar** si el salto no tiene sentido (ir a donde ya estás, o pedir el regreso sin tenerlo), que es el
equivalente exacto de las entradas tachadas del datapack.

**De propina:** la técnica usa `dojutsu.rinne_sharingan.amenominaka`, uno de los **20 sonidos registrados que
no tocaba nadie** según la auditoría. Quedan 19.

**Validación:** `./gradlew build` multiloader **verde**; **947 tests** (+11: que las nueve comparten todos los
números menos la vida, que el Nueve Colas llega el doble de lejos, que el alcance real son 8,4 bloques, que el
Diez Colas no tiene andanada, y que el origen del Amenominaka sobrevive al round-trip NBT y a **los ocho**
withers de `EyeState` — si alguno lo perdiera, volver a casa se rompería en silencio). NeoForge y Fabric
arrancan limpios y registran ahora **10 técnicas de bestia**, no 1. Sin JVMs zombie.

**Sin validar en partida:** que las andanadas se vean y peguen, que el Amenominaka arrastre de verdad a quien
tengas cerca y que el menú del Rinne Sharingan liste las 13 entradas. Va al checklist de DJT-223 §2.1 y §2.2.

---

## 2026-08-01 · F10/DJT-222 — Rendimiento: lo que se corrigió y lo que se decidió no tocar

**El resultado principal de este ticket es un "no".** Se auditaron los **21 puntos de entrada por tick** del mod
—18 `PlayerTickSystem` más 3 en `SERVER_POST`— y **ninguno está sin acotar**: diecisiete de los dieciocho salen
sin hacer nada en el caso común, y el que siempre trabaja (`RegenService`) es el que tiene por cometido trabajar
siempre. La regla 11 del proyecto («reactivo, nunca polling») se ha pagado sola.

Así que el ticket se convirtió en dos cosas: tres correcciones de higiene con números, y **dejar por escrito qué
no se va a optimizar y por qué**, que en un proyecto de este tamaño vale más que las correcciones.

### La escala, antes que nada

Un tick son **50 ms**. Con 20 jugadores, un sistema que cueste **1 µs por jugador** consume el **0,04 %** del
presupuesto. Sin esa cifra delante, cualquier micro-medición parece urgente. Con ella, casi ninguna lo es — y
eso es lo que dicen los números de abajo.

### Las tres correcciones

**1. Un `new Random()` por jugador y por tick, en dos servicios.** `AwakeningService` y `EvolutionService`
construían un `java.util.Random` **nuevo cada tick para cada jugador** para un azar que se tira **una vez en la
vida de un ninja**: el 50/50 de Otsutsuki y la variante de Mangekyō. Y no es sólo la asignación — el constructor
sin argumentos llama a `System.nanoTime()` y hace un **CAS sobre un `AtomicLong` estático de la JVM**. Se pagaba
una barrera de memoria 40 veces por segundo por jugador para no usar el resultado. Ahora comparten un
`ThreadLocalRandom.current()`, que no asigna y ya es un `RandomGenerator`. **El parámetro sigue inyectado**: los
tests le siguen dando semilla fija, así que no se cambió testabilidad por velocidad.

**2. `EvolutionService` trabajaba para jugadores sin ojo.** Construía el predicado de flags (un lambda que
captura), un `Random`, y entraba a recorrer el grafo **para que `evaluate` devolviera exactamente lo que le
entró**. Ése es el caso de casi todos los jugadores casi todo el rato. Una guarda de una línea. Los cinco
servicios hermanos ya tenían la suya; éste era el único que faltaba.

**3. Un `String` por entidad y por barrido, en la chakra vision.** `ChakraVisionRelations` vive en `domain` y
por eso **no puede conocer `EntityType`**: su clave es texto. Traducirlo dentro del bucle construía un `String`
con `EntityType.getKey(...).toString()` **por cada entidad y cada barrido**, y ese bucle recorre un cubo de 30
bloques de radio cada 10 ticks por cada jugador con la visión encendida — en una aldea son cientos de entidades.
Ahora se memoiza **por tipo**: el `String` se construye una vez y lo demás es una consulta de mapa. El cache lo
acota el registro de tipos (fijo tras el arranque) y la tabla de dominio **sigue siendo pura**, que era el
motivo de que la clave fuese texto. Es la de más recorrido de las tres, porque su coste escala con las
**entidades del mundo**, no con los jugadores.

### Los números, y lo que de verdad significan

| Camino | Antes | Ahora | Factor |
|---|---:|---:|---:|
| Azar del glue | 35 ns/op | 5 ns/op | 7,0× |
| Tick de jugador sin ojo | 32 ns/op | 3 ns/op | 10,7× |

Siete y once veces más rápido suena a titular. La cifra honesta es la otra: pasan de **0,0014 %** de un tick con
20 jugadores a **0,0002 %**. Son correcciones correctas, no un rescate — y decirlo así es parte del entregable.

### El eje de escalado real

Lo que puede degradar un servidor no es el trabajo constante por jugador, que está acotado y medido. Son los
**barridos de entidades**, cuyo coste crece con lo que haya en el mundo: la chakra vision (radio 30, cada 10
ticks, sólo con la visión encendida), el drop-crafting (radio 16 por jugador, cada 5 ticks, con emparejamiento
O(n²) dentro del racimo) y los goals de la IA.

**No se han tocado, a propósito.** Los tres ya están limitados por intervalo y por puerta, y son la traducción
de un comportamiento que en el datapack corría **cada tick sobre todo el mundo**: el porte ya los mejoró una
vez. Tocarlos ahora sería optimizar sin una medición que lo justifique, y la medición que haría falta —MSPT con
muchas entidades y varios jugadores— **sólo se puede tomar en partida**. Queda como ítem de DJT-223.

### Lo que se decidió no optimizar

Está en `docs/perf.md §4` con su razón cada uno, pero el resumen: `RegenService` asigna un `EnumSet` y varios
`Optional` por jugador y tick (~2 000 objetos efímeros por segundo con 20 jugadores: para el generacional eso es
un incremento de puntero); los sub-estados inmutables se copian al escribir (regla 10b, se paga a propósito); el
pipeline recorre los 18 sistemas por jugador (360 llamadas con guarda barata por tick). Ninguna de las tres
merece la complejidad de arreglarse.

### El banco de pruebas

`TickHotPathBenchmark`, **`@Disabled`** a propósito: mide tiempo, y un test que mide tiempo falla en CI el día
que la máquina va cargada. Se activa con `-Pbench` (una condición nueva en `common/build.gradle`) e imprime
ns/op **y** el porcentaje de tick que eso supone — precisamente para que el próximo no optimice ruido.

**Validación:** `./gradlew build` multiloader **verde**; **949 tests** (947 + los 2 del banco, omitidos salvo con
`-Pbench`), 0 fallos. NeoForge y Fabric arrancan limpios con la misma carga. Sin JVMs zombie.

**Sin validar en partida:** el MSPT real. Es la misma frontera de DJT-223 y por el mismo motivo.

**Cómo repetir la medición:**

```bash
./gradlew :common:test --tests "*TickHotPathBenchmark*" -Pbench
```

---

## 2026-08-01 · F10/DJT-221 — Balance: los cinco números que nadie había mirado

RA-4 dice «no improvisar números» y remite a `balance/xp_sources.json`, donde quedaban **16 `TBD_datapack`**.
Este ticket los resuelve todos y, al hacerlo, encuentra que una familia entera de umbrales estaba **inventada**.

### El hallazgo

`unlocks/progression.json` decía por escrito que sus umbrales eran «provisionales». Al contrastarlos uno a uno
contra `predicates/unlocks/*.json`, la mayoría resultaron correctos —taijutsu, fuinjutsu, genjutsu y medical
cuadraban— **salvo los cinco de kenjutsu**, que eran `5 / 10 / 20 / 30 / 40`. Los reales son
**75 / 88 / 125 / 150 / 350**. No estaban mal por poco: la quinta técnica de espada se desbloqueaba a nivel 40
en vez de a 350, casi nueve veces antes de tiempo. Eran números redondos escritos a mano, y se notaba.

### La escala, por fin escrita

La convención «datapack ÷ 4» venía usándose desde DJT-082 sin justificación. Ahora la tiene, y es sólida: el
techo de habilidad del mod es **500** (`XpCurve`) y los cuatro requisitos más altos del datapack valen
exactamente **2000** — maestría de las Ocho Puertas, tercer sello de fuinjutsu, Blaze y Creation Rebirth SOAH.
2000 ÷ 4 = 500. **No son dos escalas, es la misma con distinto zoom**, y el tope coincide en las dos.

Lo que **no** se reescala, y confundirlo sería el error fácil: **chakra máximo, ninja_xp y contadores de uso**
(`d.<eye>_use`) valen lo mismo en los dos lados. Queda escrito en `xp_sources.json` y en el javadoc de
`UnlockDefinition`.

### Los 25 hitos, cuantificados

`main/internal/unlocks.mcfunction` da la ninja_xp de cada hito y **no es uniforme**: va de **1** (Sustitución) a
**100** (Izanagi, primera de las Ocho Puertas, Sello de la Fuerza de Cien). El mod **no daba ninguna**. Ahora
cada hito la declara y `XpApi` la paga al otorgarse — por la puerta única de la regla 10.

Y faltaban hitos enteros: las **nueve** puertas (incluida la maestría), el contrato de invocación, el kunai del
Dios del Trueno, la Sustitución, Creation Rebirth y su versión SOAH. El recetario pasa de **23 a 36**.

También se corrigieron dos desalineaciones de la lista médica —faltaba `healing` (medical 20 → 5) y todo lo
demás iba corrido una posición— y se retiró un `genjutsu_2_phantom_sound_chains` que **no existe** en el
datapack.

### Un bug del datapack que se porta tal cual

`flower_hill` se comprueba con `gj_req_2`, el predicate de `bringer_of_darkness`: **no existe ningún
`gj_req_3`**. Los dos genjutsus salen a la vez, a genjutsu 70. Es un copy-paste del original, y se porta como
está —con la nota puesta— porque cambiarlo sería rebalancear, no portar.

### El punto ciego del modelo reactivo

Cuatro hitos del datapack exigen **dos cosas a la vez**: Creation Rebirth (medical 500 **y** 10 000 de chakra
máximo), su versión SOAH (2000 y 30 000), el kunai del Dios del Trueno (fuinjutsu 1000 y 10 000) y el acceso a
Senjutsu (sólo chakra).

El mod otorga hitos **reaccionando a `SkillLevelChangedEvent`**, que sólo ve el **instante** del cruce de nivel.
Si el chakra máximo llega *después* de la habilidad —y llega después casi siempre, porque sube al sellar una
bestia—, ese instante ya pasó y el hito **no se otorgaría jamás**. El datapack no tenía el problema porque
revisaba los hitos cada tick.

Se recupera la garantía sin volver al polling: un **barrido de puesta al día al entrar**
(`UnlockService.onJoin`), O(hitos) una vez por sesión en vez de por tick. Va con test propio, que es el caso
exacto: subir la habilidad con poco chakra, sellar una bestia, entrar, y comprobar que el hito aparece.

De paso, la Sustitución —que depende del **ninja_xp global**, no de una habilidad— gana su disparador
suscribiendo `NinjaXpChangedEvent`. Es el primer jutsu que recibe un ninja (a 1000 de ninja_xp = Genin) y
estaba fuera del recetario.

### Lo que queda fuera, con su motivo

- **Izanagi**: exige `aff_yin >= 1000` **y** `aff_yang >= 1000` **y** una referencia a otro predicate. El
  esquema expresa una habilidad + chakra; esto necesita requisitos compuestos de verdad.
- **Acceso a Senjutsu**: es un hito **sólo** de chakra máximo (6000), sin habilidad que lo dispare. Y en el mod
  nada impide ya gastar puntos en Senjutsu, así que el hito sería únicamente el aviso.
- **Blaze por afinidad de fuego 2000**: en el mod el KG se concede por `EyeDefinition.awakenKekkeiGenkai`
  (Mangekyō de Sasuke); la vía por afinidad no está portada.

Los tres están anotados en `xp_sources.json` con su requisito exacto, así que quien los retome no tiene que
volver al datapack.

**Validación:** `./gradlew build` multiloader **verde**; **956 tests** (+7: el co-requisito de chakra en sus dos
bordes, el barrido que recupera el hito que el evento no pudo ver, la idempotencia, que la ninja_xp por hito no
es uniforme, que la Sustitución no la dispara ninguna habilidad, y que la escala cuadra en el tope). NeoForge y
Fabric arrancan limpios y cargan **36 hitos**, no 23. Sin JVMs zombie.

**Sin validar en partida:** que los umbrales se sientan bien jugando. Eso no lo dice ningún test — lo único que
este ticket garantiza es que **los números son los del datapack**, que es una pregunta distinta de si el
datapack estaba bien balanceado.

---

## 2026-08-01 · F10 — Primera tanda de la verificación en partida: siete puntos

La primera pasada del checklist de DJT-223 con una persona jugando. Siete observaciones, y el reparto dice
mucho: **cinco eran fallos reales**, uno era una **petición de diseño** y uno era **comportamiento correcto que
parecía fallo**. Ninguno lo podía haber encontrado un test.

### 1. Las bestias con cola no recibían daño — y no era la armadura

El síntoma que reportó el usuario fue «no parecen tener hitbox». Exacto.

`TailedBeastRenderer.scale` dibujaba la bestia a `1.4 + 0.2 × (colas − 1)`, pero la caja de colisión se quedaba
en el `sized(2.0F, 2.6F)` del `EntityType`, que es **fijo para las diez**. Un Nueve Colas se dibujaba a escala
**3,0** —casi seis bloques de ancho— con dos bloques de caja pegados a los pies. Le pegabas al cuerpo que veías
y no había nada que golpear.

**El error no era el número: era tenerlo en dos sitios y aplicar sólo uno.** Ahora la escala vive en
`BeastStats.renderScale` y la leen los dos — `getDefaultDimensions` del entity y `scale` del renderer—, así que
volver a separarlos exige borrar una función compartida. La caja real del Nueve Colas pasa de 2,0 a **5,85** de
ancho.

De paso: `getDimensions(Pose)` es **final** en `LivingEntity`; el gancho que se puede sobrescribir es
`getDefaultDimensions(Pose)`, que es `protected`. Un `javap -p` lo resuelve en un segundo y evita pelearse con
el compilador.

### 2. El Amaterasu no era negro

`ParticleTypes.FLAME` — naranja. La llama más famosa de la serie salía del color equivocado.

El datapack no usa **ninguna** partícula de fuego: usa `dust` con RGB casi cero, en dos capas
(`sasuke/hit_particles`): un núcleo denso a ras de suelo (`dust 0.05 0.05 0.05 0.9`) y un halo más fino y con un
punto de azul por encima (`dust 0.02 0.03 0.03 0.5`). El negro puro no se ve contra un bloque oscuro; ese
casi-negro sí, y es lo que le da aspecto de llama. Portado literal.

### 3 y 4. El botón del Mangekyō Eterno salía donde no debía y no decía nada

Dos observaciones distintas, un solo origen. El botón se dibujaba con **cualquier** ojo activo porque el cliente
no sabe si el ojo es eternalizable —el `EyeRegistry` vive en el servidor— y se dejaba que el servidor rechazara
al pulsar. En partida eso son dos problemas: un botón de «despertar» permanente sobre el **Rinnegan** y el
**Rinne Sharingan**, que no tienen forma eterna, y **ninguna pista** de qué hacía falta en los que sí.

Ahora el servidor manda el estado (`AwakenOutcome`) junto con la vista del menú:

- `NO_ETERNAL_EYE` / `ALREADY_ETERNAL` → **el botón no aparece**.
- `AWAKENED` → botón activo.
- `NEEDS_MEDICAL` / `WRONG_CLAN` / `NEEDS_DEVELOPMENT` → botón **desactivado, diciendo qué falta**
  («needs Medical Ninjutsu 150», «needs an Uchiha or Otsutsuki bloodline», «keep the eye active for longer»).

El servidor sigue validando al pulsar: esto es presentación, no una puerta. Y responde a la pregunta que el
usuario hacía —«no está claro cómo evolucionar a Eternal Mangekyō»— en el sitio donde se hace, no en la wiki.

### 5. Faltaban los comandos de jinchūriki

`/dojutsubeast` tenía `summon`, `info`, `killall`, `seal`, `extract` y `registry`, pero no forma ni Baryon: se
podía sellar una bestia por comando y luego había que ir a buscar la tecla **K** y adivinar que corriendo se
alterna el Baryon. Se añaden `/dojutsubeast form` y `/dojutsubeast baryon`. El Baryon avisa en su respuesta de
que es **terminal**.

### 6. Interruptor de caminar sobre el agua — divergencia consciente

**El datapack no tiene interruptor**: caminar sobre el agua es automático y la única salida es mantenerse
agachado. En partida eso obliga a sostener el sneak durante todo un río.

Se añade la tecla **U** con el mismo patrón que el `d.no_cv` de la chakra vision, que sí es fiel: preferencia
persistente en `VisionState`, el cliente sólo manda la intención y el servidor decide. Agacharse **sigue
funcionando igual** — el interruptor no lo sustituye, lo complementa. Queda anotado como divergencia en el
javadoc de `VisionState` y de la tecla.

### 7. El stun del Sharingan no cuesta nada — y así es correcto

`sharingan/stun/cast.mcfunction` **no toca `d.chakra` ni `d.eye_strain`**: lo único que fija es
`d.sharstun_cd`. El Genjutsu Stun del Sharingan base está gateado **sólo por enfriamiento** (200 t), y el mod ya
lo portaba así desde DJT-119 —está escrito en su javadoc—. No es un fallo: es el datapack.

Vale la pena decirlo porque es exactamente el tipo de cosa que se «arregla» por instinto y rompe la fidelidad.
Si se quiere cambiar, es una decisión de balance (DJT-221), no una corrección.

### Balance de la tanda

Cinco fallos reales de siete observaciones, y **ninguno** era detectable sin jugar: dos eran de render, dos de
UI y uno de andamiaje. Es la confirmación práctica de lo que decía DJT-223 — el build verde y los 961 tests no
ven nada de esto.

El más instructivo es el de la hitbox, porque el bug no estaba en ninguna de las dos líneas: estaba **en que
eran dos**.

**Validación:** `./gradlew build` multiloader **verde**; **961 tests** (+5: que la escala crece por cola, que la
caja crece con ella, y que el Nueve Colas es casi el triple de ancho que la caja fija que tenía). NeoForge y
Fabric arrancan limpios. Sin JVMs zombie.

**Pendiente de volver a mirar en partida** (va al checklist): que la bestia reciba golpes de verdad, que el
Amaterasu se vea negro, que el botón del EMS aparezca sólo en los Mangekyō y con su motivo, y que la tecla U
haga lo que promete.

---

## 2026-08-01 · F10 — Deuda de fondo: el commit, los 26 jutsus inalcanzables y la puerta de permisos

Tres cosas que no eran tickets pero pesaban más que varios de los que sí lo eran.

### 1. Nueve fases vivían sólo en el working tree

El último commit era **F0, del 12 de julio**: andamiaje y nada más. Todo F1–F10 —unas 500 clases, 128 jutsus,
15 ojos, la documentación entera— existía únicamente como archivos sin versionar. Un `git clean` mal escrito, un
disco lleno o una carpeta movida y se perdían nueve fases.

Commiteado en la rama **`f1-f10-port`**: 1328 archivos, 1302 altas, 19 modificaciones y 7 bajas. Las bajas son
el andamiaje de F0 que ya tenía sustituto y estaba documentado como retirado: el ping-pong de red (DJT-005), el
attachment de prueba (DJT-004) y `DebugMarkerEntity` (retirado en DJT-072). El `.gitignore` ya cubría
`build/`, `run/`, `.gradle/` y `.serena/`, así que no entró nada que no fuera fuente, recursos o documentación.

Va en rama y no directo a `main` a propósito: es un commit de 1328 archivos y conviene que quien lo integre lo
vea antes. Un `git merge --ff-only f1-f10-port` lo pone en `main` cuando se quiera.

### 2. Los 26 jutsus que nadie podía conseguir

**El agujero más grande que quedaba, y llevaba abierto desde F2.** 26 de las 128 técnicas existían como datos
—con su efecto, su coste y, desde DJT-221, su umbral— y **no había forma de obtenerlas en partida**. Las
secuencias del Skill Learner cubren las naturalezas y los Kekkei Genkai; siete categorías se quedaban fuera:
aburame (2), fuinjutsu (3), genjutsu (6), kenjutsu (5), medical (4), taijutsu (4) y universal (2).

La causa eran **tres `TODO F4` distintos** esperando exactamente lo mismo: `UnlockService` (hitos),
`ClanService` (jutsu inicial del clan) y `ClanJutsuUnlockService` (desbloqueo progresivo). Cada uno registraba
el id, avisaba por chat o por log, y ahí se quedaba.

Se escribe **una vez**, en `JutsuGrantService`: marca la técnica como conocida y pone el ítem en el inventario
(al suelo si está lleno). El datapack tenía **145 funciones `give/jutsu/*`**, una por técnica, con el NBT
copiado a mano en cada una.

**Qué entrega cada cosa, verificado contra `main/internal/unlocks.mcfunction`:**

- **23 técnicas por hito** — declaradas en el JSON (`grantsJutsus`), no derivadas del id del hito por cirugía de
  cadenas. Es una **lista** porque el datapack tiene un caso de dos: la octava puerta da el Elefante Nocturno y
  el Night Guy a la vez.
- **`insect_sphere`** al unirse al clan Aburame (`startingJutsu`, que ya estaba declarado en datos desde F3 y
  nadie leía).
- **`insect_tornado`** por el temporizador del clan (`unlockJutsu`, campo nuevo). El datapack entrega **una por
  vuelta** (`unless predicate has_<clan>_jutsu`), no todas de golpe, y así se porta.

**Los hitos que no dan técnica es correcto que no la den**: las Ocho Puertas dan una *capacidad*, el contrato y
el kunai del Dios del Trueno dan *items*. Hay un test que lo fija, para que nadie «arregle» eso más adelante.

**La entrega es tolerante.** Un id sin jutsu se salta con aviso en vez de romper. Hace falta de verdad: el clan
Kaguya declara `dance_of_the_camellia` y el Nara `shadow_paralysis`, y **ninguno de los dos está portado**. Es
el mismo patrón del catálogo de comercio y el drop-crafting — los datos declaran el surtido completo y el código
cuenta lo que falta.

**Queda uno solo fuera de alcance, y también en el original:** `phantom_sound_chains` no tiene ninguna función
`give/` en el datapack. Sólo sale de `jutsu/get_random`, o sea que en el datapack tampoco se puede pedir. Se
deja igual.

Y hay un test que comprueba que **toda técnica prometida por un hito existe como archivo**. Una errata ahí no
rompería el arranque —la entrega es tolerante— y el jugador simplemente no recibiría nada, en silencio, meses
después. Ese es justo el fallo que ningún test veía.

### 3. Los veinte comandos de depuración estaban abiertos a cualquiera

Sin una sola puerta de permisos: **0 de 20** usaban `requires`. En un servidor, cualquier jugador podía
invocarse un Nueve Colas, sellárselo, ponerse la maestría del Susanoo al máximo o fijarse la fatiga ocular.

Ahora todos pasan por `DebugCommands.root(...)`, que aplica el **mismo nivel de operador (2)** que
`/dojutsu reset_ninja`. Es el nivel de los comandos de trampa de vanilla (`/give`, `/summon`), que es
exactamente lo que hacen estos. Y un comando nuevo hereda la puerta por construcción — que es el punto de tener
una raíz común en vez de veinte `requires` copiados que alguien acabará olvidando.

En un mundo de un jugador el anfitrión suele ser operador, así que la sesión de QA no cambia. Lo que cambia es
lo que pasa cuando entra alguien más.

**Validación:** `./gradlew build` multiloader **verde**; **964 tests** (+3: que toda técnica prometida existe,
que son 23, y que los hitos sin entrega son exactamente los que dan otra cosa). NeoForge y Fabric arrancan
limpios. Sin JVMs zombie.

**Sin validar en partida:** que el ítem llegue de verdad al inventario al cruzar un umbral, y que el Aburame
reciba su segunda técnica a los 65 minutos. Va al checklist.

---

## 2026-08-01 · F10/DJT-220 — La API pública, y por qué llegó la última · **FASE 10 CERRADA**

El último ticket del proyecto. La ficha pedía «superficie pública estable (`DojutsuApi` + eventos de registro de
jutsu/ojo/clan/contrato) versionada», y validarla con «un mod de prueba que registra un jutsu sin tocar el core».

### Se dejó para el final a propósito, y valió la pena

Una superficie pública es una **promesa**. Prometer sobre sistemas que aún no se habían visto funcionar habría
sido firmar a ciegas — y la primera sesión de verificación en partida, dos tickets antes de éste, encontró
**cinco fallos reales** que ningún test veía, incluido que las Bestias con Cola no tenían caja de colisión donde
se las dibujaba. Si la API se hubiera congelado en su hueco «natural» del backlog, habría congelado eso.

Lo que se publica ahora ya se ha ejecutado, mirado y corregido.

### El contrato, en una frase

Lo que está en `com.zamu.dojutsu.api` es público; **todo lo demás es implementación aunque sea `public`**. El
mod es un solo jar y no hay forma de esconder los paquetes internos del compilador de un tercero, así que el
contrato no puede ser «lo que compila»: tiene que ser **lo que está declarado**. Eso va escrito en el
`package-info`, que es donde alguien lo va a leer.

`API_VERSION` sigue *semver* sobre **esta superficie**, no sobre la versión del mod: son cosas distintas y
mezclarlas obligaría a subir la mayor cada vez que cambie cualquier cosa del mod.

### Tres cosas, y sólo tres

**Leer** — `NinjaView`, una foto inmutable. No se entrega el `PlayerNinjaData` real, y no por purismo: sus
sub-estados son inmutables pero **el agregado tiene puertas de escritura**, y repartirlo dejaría a cualquiera
saltarse los servicios que existen para que el chakra no se toque por dos sitios. Hay un test que comprueba por
reflexión que ningún método de la vista devuelve el agregado — si alguien añade ese getter, salta.

Deliberadamente **no** expone temporizadores de ejecución (pulsos de modo, cooldowns internos, contadores de
despertar). Serían contrato, y cambiarían cada vez que se afinara un sistema.

**Escribir** — por las **mismas puertas** que usa el mod: el chakra sólo por `ChakraService`, la XP sólo por
`XpApi`, las técnicas sólo por `JutsuGrantService`. No es ceremonia: esas puertas hacen el clamp, emiten los
eventos de dominio y sincronizan al cliente. Una escritura por fuera dejaría el HUD mintiendo y los desbloqueos
sin disparar. Las reglas 10 y 10b valen para terceros igual que para el propio mod.

**Aportar contenido** — y aquí está la decisión de diseño del ticket.

### Datos y código no se registran igual, porque no se recargan igual

Las técnicas, los ojos, los clanes y los contratos son **datos**: se leen de JSON y se recargan con `/reload`.
Las familias de efecto, las habilidades oculares y las técnicas de bestia son **código**: se registran una vez
en el arranque.

Meterlos en el mismo mecanismo habría sido más «uniforme» y habría estado mal. Los cuatro de datos van por
`DojutsuRegistryEvents`, que **salta dentro de cada recarga** —después de leer los archivos del mod y antes de
publicar el registro—, así que el contenido de un tercero se recarga con el resto y no se queda pegado de un
arranque anterior. Los tres de código son un `DojutsuApi.register*` y ya.

Los cuatro reload listeners tenían exactamente la misma forma (`parsear → load()`), así que el enganche es una
línea en cada uno y el evento es genérico: un `Sink<T>` con validación de id delante.

**Sustituir un id existente está permitido a propósito**: es cómo se rebalancea contenido base. Pero el arranque
**dice en el log cuántas entradas aportó cada evento**, de modo que una sustitución no pasa desapercibida — el
mismo criterio que el catálogo de comercio, que cuenta lo que le falta en vez de callarlo.

### Un detalle de testabilidad que cambió el diseño

Los eventos de Architectury **no se pueden desuscribir**. Un test que se suscribiera a `DojutsuRegistryEvents.JUTSU`
dejaría su aportador puesto para todos los tests siguientes del mismo JVM: orden de ejecución significativo y
fallos intermitentes, justo lo que un test no debe tener.

La solución no fue una API de test sino hacer `create()` visible al paquete: cada test fabrica su propio evento
y prueba **la misma mecánica** sin tocar los cuatro reales. Nueve tests escritos **desde fuera**, importando sólo
`com.zamu.dojutsu.api` — si algún día uno de ellos necesitara un servicio interno, la API se habría quedado
corta y ese archivo sería el que lo dijera.

### Validación

`./gradlew build` multiloader **verde**; **973 tests** (+9, el criterio de la ficha entre ellos: un tercero
aporta un jutsu, varios aportan a la vez, uno sustituye contenido base, un id vacío o un valor nulo se rechazan
sin envenenar el registro, y la vista no filtra el agregado). NeoForge y Fabric arrancan limpios y los cuatro
registros cargan igual que antes: sin suscriptores, la API no cambia nada. Sin JVMs zombie.

Documentación de uso en `docs/api.md`, con ejemplos copiables y una sección explícita de **lo que la API no
hace** — que en un contrato importa tanto como lo que sí.

---

### Balance de la Fase 10, y del port

Siete tickets: DJT-225 (los ítems que nunca se crearon), DJT-223 (paridad en cliente), DJT-226 (deuda de
sistemas), DJT-222 (rendimiento), DJT-221 (balance), la deuda de fondo (commit, entrega de jutsus, permisos) y
éste.

**El hilo conductor de la fase fue mirar de verdad.** Cada ticket encontró algo que llevaba fases dándose por
bueno: 9 combinaciones de crafteo inertes, 5 umbrales inventados, dos modos fuera de su propio arnés, 26 jutsus
inalcanzables, veinte comandos sin permisos y nueve fases sin commitear. Ninguno era un bug difícil; todos eran
cosas que nadie había ido a comprobar.

Y la lección de F10 confirma la de DJT-205, ahora con datos: **el build verde no ve el juego**. 973 tests y dos
loaders arrancando limpios convivieron con bestias sin caja de colisión y un Amaterasu naranja. La primera hora
de alguien jugando encontró cinco fallos que nueve fases de tests no habían tocado.

---

## 2026-08-03 · DJT-227 — El sonido, y un recuento que estaba mal

Primer ticket del corte hacia la v1. El mod tenía **19 de sus 28 sonidos sin reproducirse nunca**, y castear una
bola de fuego era silencioso.

### Lo primero que apareció fue un error de medición

La ficha de `ModSounds`, escrita en DJT-224, decía que **ocho de los 28 eran «arte producido y nunca cableado»**.
Es falso. El datapack invoca buena parte de sus sonidos **con el namespace delante** —`playsound
minecraft:dojutsu.isshiki.reappear`— y el grep que se usó buscaba `playsound dojutsu.`. Contando las dos formas
salen **92 llamadas** en 252 ficheros y **los 28 aparecen en alguna**.

No es una anécdota de grep. Un recuento equivocado **se guarda como hecho y deja de mirarse**: durante dos
tickets hubo ocho sonidos catalogados como imposibles de cablear que tenían su sitio desde el principio — el del
Susanoo, sin ir más lejos, en `susanoo/activate` y `deactivate`, mientras el mod tocaba ahí un sonido de vanilla.

### `Level.playSound` no servía, y esa es la razón de `NinjaSfx`

El `playsound` del datapack tiene **dos mandos** para decidir quién oye algo: el volumen y el selector
`@a[distance=0..N]`. Vanilla sólo tiene uno —el radio es `max(16, 16 × volumen)` y no se puede tocar—, así que
copiar los valores literales habría mandado la curación a **160 bloques** donde el original la acotaba a **5**.
Factor treinta y dos.

Por eso se envía el `ClientboundSoundPacket` a mano a los jugadores dentro del radio. Y con el alcance ya
separado, **el volumen literal vuelve a ser el correcto**: DJT-224 había bajado la curación de 10 a 1.0 razonando
que un volumen mayor que 1 no suena más fuerte. Es cierto a medias — el cliente recorta la sonoridad a 1.0 pero
usa el volumen crudo para la **atenuación por distancia**, así que a 10 el sonido es plano en todo su radio y a
1.0 se desvanece a los pocos bloques. Eran sonidos distintos.

### La puerta `d.sfx` es del sonido, no de la técnica

Catorce llamadas van tras `unless predicate dojutsu:sfx_delay`. Es un contador **por jugador y compartido entre
todos los sonidos**, para que castear en ráfaga no solape treinta copias del mismo audio; encadenar dos
habilidades distintas dentro de la ventana deja muda a la segunda, y así era. Se porta guardando **el tick en que
vuelve a estar permitido** en vez de un contador que baje solo: misma semántica, cero trabajo por tick.

### La tentación era una regla por familia, y habría estado mal

«Cada ojo tiene su sonido y suena al usar cualquiera de sus técnicas» es falso. El `cost.mcfunction` compartido
del Mangekyō **no toca nada**; el `playsound` vive en el coste de **cada** técnica. Y se nota en quién se queda
callado: **Amaterasu** no suena (la carpeta de Itachi no tiene un solo `playsound`), **las tres del Byakugan**
tampoco, **las dos del Tenseigan** tampoco, y **Kamui** suena con un sonido **vanilla**.

Haberlo puesto en el pipeline como regla de familia habría dado voz a cuatro técnicas que el original dejó mudas
y habría pisado la de Obito. Es una **tabla por habilidad**, leída desde el único punto de casteo — y hay tests
que fallan si alguien la convierte en regla, que es exactamente la clase de cambio que parece una mejora.

### Los jutsus declaran su sonido en su JSON

Ni el volumen, ni el tono, ni el alcance se derivan de la familia: el Chidori y el Corta-Relámpagos comparten
sonido pero no tono (1 y **0.9**), la madera suena a **5 en 15 bloques** y el golpe cargado a **0.6 en 10**.
Cablearlo por id habría dejado una lista de nombres dentro del código; declarado como parámetro (`EffectSfx`,
compartido por cuatro familias), la técnica trae su sonido igual que trae su daño. **Sin `sound` el jutsu es mudo
a propósito**: de las nueve estructuras de madera sólo tres sonaban.

### Cinco que ya sonaban, y sonaban mal

Susanoo con `illusioner.cast_spell` teniendo el suyo; el Tenseigan Chakra Mode con el par desparejo (tono 1.0 al
encender, 2 al apagar); Kamui por `players` y tono 1 cuando el datapack usa **`master` y tono 0** —de ahí su
timbre hueco—; **Kamui sonando al marcar**, que era inventado (`kamui_set` no tiene ningún `playsound`); y la
recarga del sello SOAH con un tintineo de amatista en vez del sonido de curación.

### Ocho siguen mudos, y no es deuda de sonido

`jutsu.wind`, `flute_song`, `frog_call`, `white_rage_technique`, `ear_ringing`, `sharingan.blind` y los dos de
Isshiki no tienen dónde sonar porque **su técnica no está portada** (entrenamiento de naturaleza, cadenas
fantasma, sabio sapo y serpiente, Izanagi, Isshiki). El Jōgan igual: está en el enum de familias pero sus dos
técnicas no existen. Quedan registrados y listos.

### Validación

`build` multiloader verde, **985 tests** (+12). Ambos loaders arrancan limpios y cargan los **128 jutsus** con
los cinco parámetros nuevos sin romper el codec estricto. Sin JVMs colgadas. Inventario completo en
`docs/sonido.md`.

**Lo que no ve un test**: que el sonido se dispare se comprueba; que se oiga bien, no. Queda para partida si la
puerta de 20 ticks corta de más al encadenar técnicas del Mangekyō, si el alcance manual suena como el original,
y si el Susanoo con su sonido propio resulta molesto a 8 bloques.

---

## 2026-08-03 · DJT-228 — El cuerpo de las bestias, y un supuesto que no se sostenía

Segundo ticket del corte hacia la v1. La premisa era «las nueve Bestias con Cola se ven como un ravager, hay que
darles su malla». La premisa era falsa por los dos lados.

### El ravager es lo que hace el datapack

`tailed_beasts/spawn/spawn_tb_entity` invoca un **ravager de verdad** —1024 de vida, 30 de armadura— y **la línea
que lo haría invisible está comentada**. Encima le pone un `armor_stand` invisible sosteniendo un
`knowledge_book` con `CustomModelData`. El mod llevaba nueve fases con una ficha que llamaba a eso «malla
prestada, provisional».

### Y de los diez modelos que su resource pack declara, sólo existen dos

El pack mapea `14600..14609` a `tailed_beast/1_tail` … `10_tails`, pero **sólo trae `8_tails.json` y
`9_tails.json`**. Los otros ocho apuntan a ficheros que no existen: en el juego original, **siete bestias y el
Diez Colas se ven como un ravager con el cubo morado y negro de "modelo ausente" flotando encima**.

Así que el ticket no era «portar nueve mallas» sino **portar las dos que existen**. Las siete restantes serían
autoría de arte nuevo — otro trabajo y otra decisión, no un porte. Lo único que no se reproduce a propósito es
el cubo de modelo ausente: copiar eso sería portar un fallo.

### Un modelo de ítem no es una malla de entidad

Gyūki y Kurama son modelos de **ítem** de 965 y 1243 cubos. Para dibujarlos sobre una entidad hacen falta o bien
modelos *sueltos* registrados —que **Architectury 13.0.8 no cubre**, y habría costado un puerto de plataforma por
loader— o bien el pipeline de ítems. Se usa el segundo, que además es literalmente la maniobra del datapack: un
ítem-vehículo `beast_body` con `CustomModelData` = número de colas. La diferencia es que aquí el vehículo es
propio y se llama por lo que hace, en vez de secuestrar un `knowledge_book`.

### Dos cosas que sólo se ven arrancando el cliente

**La primera**: las texturas puestas en `textures/tailed_beast/` no se cosían al atlas y el modelo salía sin
texturar. El atlas de bloques de vanilla sólo escanea los directorios `block/` e `item/` —de todos los
namespaces—, así que van en `textures/item/tailed_beast/`. Un servidor dedicado no habría dicho ni una palabra.

**La segunda**, y es la interesante: las texturas vienen a **4096×4096** y **2048×2048** mientras sus modelos
declaran un espacio UV de **512**. Al entrar en el atlas compartido lo hacían saltar de 1024² a **8192×4096** —
de 4 MB a **128 MB** de VRAM, más mipmaps, en toda máquina que cargue el mod tenga bestias delante o no.

Las dos cifras se **midieron arrancando el cliente**, no se estimaron. Con las texturas a 1024 el atlas queda en
**2048×2048 (16 MB)**, y a esa resolución sigue habiendo el doble de píxeles que el espacio UV que el modelo
direcciona. La decisión —fidelidad total del arte contra 8× de VRAM— es del usuario y se le presentó con los dos
números medidos; eligió 1024. Los originales siguen en el resource pack de referencia.

### Validación

`build` multiloader verde, **988 tests** (+3). El servidor de NeoForge arranca limpio con el ítem nuevo. El
**cliente** arranca con **0 modelos y 0 texturas sin resolver** y el atlas en 2048×2048. Sin JVMs colgadas.
Detalle en `docs/bijuu_arte.md`.

**Lo que no ve un test**: que resuelvan lo dice el arranque; que la bestia se vea bien, no. Quedan para partida la
escala del cuerpo frente a su caja de colisión, si mira hacia donde camina, y si las dos quedan a la altura
correcta sobre el suelo.

---

## 2026-08-03 · DJT-229 — La clave del mercader, y un README

Dos piezas del corte hacia la v1, pequeñas y de distinta naturaleza.

### Una clave que no rompía nada, y por eso duró

`ShinobiVillagerService` renombraba al aldeano convertido con
`Component.translatable("entity.dojutsu.shinobi_villager")`, y esa clave **no estaba en `en_us.json`**. El
resultado en partida: un mercader llamado literalmente `entity.dojutsu.shinobi_villager`, en dorado, sobre la
cabeza.

El valor sale del datapack (`trades/setup_shinobi`), que le pone `{"text":"Shinobi","color":"gold"}` — así que
la traducción es **"Shinobi"** y el dorado ya lo aplicaba el mod.

Lo interesante es por qué sobrevivió: **una clave sin entrada no rompe nada**. El juego pinta el identificador
crudo y sigue. Ni el build, ni los 988 tests, ni el arranque de los dos loaders dicen una palabra. Es
exactamente la clase de fallo que sólo ve un jugador mirando.

### Así que se le pone un guardián

`LocalizationKeysTest` recorre las fuentes de los tres módulos, saca toda clave **literal completa** —
`translatable("x.y")`, descartando las que el código concatena, porque ésas no se pueden resolver sin ejecutar
el mod— y comprueba que exista en `en_us.json`. También detecta claves duplicadas, que Gson resuelve en silencio
quedándose con la última.

Con un detalle que importa: **un escáner que no encuentra ficheros aprueba en vacío**, que es peor que fallar.
Lleva un suelo de cordura (más de 80 claves) para que una ruta rota se note como fallo y no como éxito.

### README

No había. Es la portada del mod y lo primero que abre alguien que se lo descarga: requisitos, instalación,
**las 12 teclas** —que hasta ahora no estaban escritas en ningún sitio de cara al jugador—, qué contiene, la
configuración, cómo compilar, y qué falta.

Todos los números están contados del repo, no de memoria, y **dos salieron mal al contrastarlos**:

- Iba a decir «17 Kekkei Genkai» tomándolos de las categorías de jutsu. Son **18**, y no coinciden con las
  categorías: el Shikotsumyaku de los Kaguya y la línea del clan Jūgo son KG sin categoría propia, y `yin_yang`
  es categoría sin ser KG.
- Iba a presentar `/dojutsu reset_ninja` como comando de jugador. **Exige nivel de operador 2**, igual que los
  20 de depuración: el mod no tiene ni un comando de jugador, se juega con el menú y las teclas.

La sección de licencia dice lo que hay que decir: el código es MIT, **el arte no**, y `ATTRIBUTION.md` es una
lista de tareas para que sustituirlo sea posible.

### Validación

`build` multiloader verde, **991 tests** (+3). Fabric arranca limpio. Los enlaces del README se comprobaron uno
a uno. Sin JVMs colgadas.

## 2026-08-28 · DJT-238 — El ojo encendido vuelve a costar chakra

Cierra la deuda que el javadoc de `EyeDefinition` declaraba desde DJT-113: aquel ticket modeló el grafo y el
estado, DJT-116 portó la **fatiga**, y el **drenaje de chakra** se quedó sin portar. Hasta hoy llevar un
dōjutsu encendido salía gratis.

### La tabla del plan se había quedado corta

El plan (`PLAN_UI_ETAPAS_5-1-4-3.txt`, §A3-BIS) resumía los costes en dos columnas: despierto e implantado.
Al leer los `cost.mcfunction` en origen aparecieron **tres** niveles para el Sharingan, no dos, y el tercero
—el más caro— no estaba en el resumen:

| Sharingan | 1 tomoe | 2 tomoe | 3 tomoe | 3 tomoe + Mangekyō |
|---|---|---|---|---|
| Uchiha/Ōtsutsuki despierto | 6 | 7 | 8 | 4 |
| Uchiha/Ōtsutsuki sin despertar | 12 | 14 | 16 | 8 |
| Hatake (cualquier estado) | 12 | 14 | 16 | 8 |
| **Otros clanes** | **16** | **18** | **20** | **12** |

Un Sharingan robado por alguien de otro clan cuesta 20 cada 2 segundos, no 16. Es la penalización más dura del
sistema y era justo la que faltaba. **Confirmación de la regla 16:** el datapack es la fuente de verdad, no los
resúmenes, ni siquiera los que escribimos nosotros la semana pasada.

### Por qué el coste es una lista de reglas y no unos campos

Cada `cost.mcfunction` es una cadena de `execute if predicate ... run remove` evaluada de arriba abajo. El
modelo lo reproduce: `passiveCost.rules`, en orden, **la primera que encaja manda**. Así el JSON se puede leer
al lado del mcfunction original y comprobar que dicen lo mismo.

Un esquema de campos fijos (despierto/implantado) no llegaba: el Sharingan cruza tres niveles de clan con tres
tomoe y con si tienes el Mangekyō, o sea doce números.

### `eyematch` obligó a ampliar el estado

El datapack cobra **14** por el Mangekyō que tú despertaste y **18** por el de otro Uchiha. `EyeState` guardaba
`awakened` como `Set<EyeFamily>` — sabía que despertaste *un* Mangekyō, no *cuál*, así que esas dos situaciones
eran indistinguibles.

Se añade `awakenedEyes: Map<EyeFamily, String>` y el wither `withAwakenedEye(familia, ojoId)`, que usan los tres
sitios que despiertan (`AwakeningService` ×2 y `EvolutionService`). Campo tolerante: las partidas anteriores lo
traen vacío y se tratan **como si casara**, para no cobrarle de más a quien ya tenía el ojo.

### Tres desviaciones deliberadas

**1. Sólo se cobra con el ojo ENCENDIDO.** En el datapack el coste corre mientras *llevas* el ojo, porque allí
no existe interruptor. Con el interruptor de DJT-230, un ojo apagado no cuesta nada. Se acepta: cobrar por
poseerlo convertiría el interruptor en un adorno. Abarata los ojos robados frente al datapack — vigilar en
partida, pero con datos, no antes.

**2. El Rinnegan sin `eyematch` deja de ser gratis.** `rinnegan/cost_0.mcfunction` sólo cobra `if eyematch` y
no tiene rama `else`: un Uchiha o Uzumaki despierto con una variante que no casa lo lleva **a coste cero**. Es
casi seguro un olvido. Se cobra **18**, que es la tarifa que el propio datapack aplica a esos mismos clanes con
el Rinnegan sin despertar: no se inventa un número, se reutiliza uno existente para un caso comparable.

**3. Si no puedes pagar, el ojo se apaga.** El datapack dejaba el chakra en negativo, que aquí no es
representable: `ChakraService` no permite consumos que no caben. Apagarlo es la lectura más cercana —te quedas
sin fuerzas para sostenerlo— y encaja con lo que ya hace la fatiga al 100 %. **El ojo no se pierde**, que es el
error que DJT-230 corrigió y que no se va a reintroducir por la puerta de atrás.

### Lo que no lleva coste, y por qué

**Isshiki (16) y Jōugan (8)** no se portan: esos ojos **no existen todavía** en el mod, son roster diferido.
Sus números quedan en el plan para cuando lleguen. El **Rinne Sharingan** no aparece en `basic_costs` del
datapack — no cuesta chakra, y así se queda.

### Validación

`build` multiloader verde, **1097 tests** (+17). Los tests del coste cargan **el JSON real de cada ojo**, no
una tabla escrita a mano: si alguien toca un dato, saltan. Falta la pasada en partida.

## 2026-08-28 · DJT-239 — Un sitio donde colgar lo que aún no existe

De las 128 técnicas, **sólo 23 dibujaban algo**: las de proyectil, porque son una entidad real volando. Las
**54 de área** no emitían ni una partícula — un Katon que abrasa todo en 5 bloques funcionaba, hacía daño, y
visualmente no pasaba **nada**. Igual los 11 golpes cargados, los 7 buffs y las 6 curaciones.

No era un defecto del porte: el datapack tenía el mismo agujero. Pero sí es un bloqueo para el arte, porque un
modelo 3D necesita un sitio donde aparecer, y ese sitio no existía.

### Dos capas, y la primera funciona sin arte

`EffectVfx` es el hermano de `EffectSfx`, y por el mismo motivo: se declara en el JSON de la técnica, no en un
`switch` por id dentro del código.

- **Partículas**, que funcionan hoy. Si la técnica no declara ninguna, **se deduce de su afinidad**: un jutsu de
  fuego echa llamas, uno de agua salpica. **109 de las 128 declaran afinidad**, así que la inmensa mayoría pasa
  a verse sin escribir un solo dato nuevo. Es lo que convierte este ticket en algo con valor **hoy** y no sólo
  cuando llegue el arte.
- **Un modelo**, opcional: el id de un ítem mostrado con un `ItemDisplay` de vanilla.

### Por qué un ItemDisplay y no una entidad propia

La regla 5 obliga a dar renderer en cliente a toda `EntityType` que el mod registre. El `ItemDisplay` es de
vanilla: ya tiene renderer, ya sincroniza, soporta escala y rotación, y muestra **cualquier** modelo de ítem
—incluidos los `custom_model_data` por técnica que lleguen después—. **El mod no registra ninguna entidad
nueva**, así que los 128 modelos futuros no traen 128 renderers.

Se construye **por NBT**, el camino de `/summon`: `ItemDisplay` no expone setters públicos para su ítem ni para
su transformación en Mojmap, y la vía por NBT no depende de internos que cambian entre versiones.

### Dos decisiones pequeñas que se notan

**La dispersión sigue al radio real del efecto.** Un jutsu de área de 10 bloques no puede verse igual que uno
de 2. Sin este detalle, el sistema habría hecho que todo pareciera lo mismo.

**La decisión de qué partícula usar devuelve texto, no una partícula resuelta.** Es lo que la hace **pura** y
por tanto testeable: este repo no arranca Minecraft en tests, y mi primer intento —un mapa estático de
`ParticleTypes`— tumbó los ocho tests con `ExceptionInInitializerError`. Resolver el id contra el registro es
glue y vive aparte.

### Retirada de los modelos

Cola propia por vencimiento, drenada en `TickEvent.SERVER_POST`, con tope de 256 modelos vivos. **No usa
`ModScheduler`** a propósito: ese scheduler se inyecta en el dispatcher y no tiene acceso global; dárselo por
una vía estática sólo para esto habría roto ese diseño.

### Lo que este ticket NO hace

No trae arte. Ninguna técnica declara `vfxModel` todavía: el campo existe y está probado, esperando a que haya
modelos. Las 19 técnicas de estructura siguen sin visual propio y es correcto — colocan bloques vanilla reales,
que ya se ven.

### Validación

`build` multiloader verde, **1106 tests** (+9). Falta la pasada en partida.

## 2026-10-11 · DJT-241 — La Bala de fuego, como se ve en partida

Ticket nacido de un vídeo de prueba del usuario sobre DJT-240. Señaló dos cosas (la hitbox no encaja con el
modelo; la bola no tiene animación ni efectos) y al revisarlo salieron cinco más.

### Lo que se vio y su causa

- **La hitbox no encajaba, por dos motivos a la vez.** La caja medía 0.25, la de una bola de nieve, contra una
  bola de 0.8. Y la bola ni siquiera estaba encima de la caja: Minecraft centra el modelo en (8, 8, 8) y la bola
  va delante de la estela, así que a escala 1.6 volaba **un bloque por delante** de la entidad. Corregido el
  pivote en el generador (traslación de `ground`) y añadida una hitbox por proyectil (`hitboxSize`).
- **El rayo de vanilla no mira el tamaño del proyectil.** `ProjectileUtil` traza desde los pies y engorda a los
  objetivos 0.3 fijos. Con hitbox propia, el rayo sale ahora del centro de la caja y engorda con su medio lado:
  el barrido exacto de caja contra caja. Sin `hitboxSize`, la colisión de siempre; los otros 12 sitios que
  lanzan `NinjaProjectile` no cambian.
- **No ardía el suelo.** `fire_bullet/run.mcfunction` hace `setblock ~ ~0 ~ fire` en cada tick; el JSON del port
  no tenía `igniteGround`. Era una pérdida de fidelidad, no un efecto nuevo.
- **No había estela.** El datapack soltaba 120 partículas de polvo por tick sobre el armor stand; el port, cero.
  Ahora cada cliente la pinta desde el tick de la entidad con los mismos colores, repartida por el segmento
  recorrido. Viaja un byte (`ProjectileTrail`), no un paquete por tick (regla 13).
- **Al impactar no pasaba nada visible.** Estallido de llamas, lava y humo con el sonido de una carga ígnea. El
  original no lo tenía; el cliente no se entera del impacto (solo ve desaparecer la entidad), así que lo emite el
  servidor.
- **Contra el cielo se veía marrón.** El modelo usaba la luz del sitio. Ahora brillo máximo.
- **Era un objeto rígido.** Gira sobre el eje de vuelo y late un 6 %.

### La prueba que faltaba

Nada de lo anterior daba error: se veía mal y ya. `Jutsu3dFitTest` lo hace fallar en el build para **todo**
jutsu con `displayModel3d`: la hitbox debe medir lo que la bola (`bola_*`), la bola debe caer en la entidad y el
jutsu debe llevar estela.

### Lo que este ticket NO hace

- El proyectil del datapack **atravesaba** a las entidades (solo lo paraban los bloques y el agua); el del port
  se detiene en la primera. Con una caja mayor se detendrá antes. Se deja como estaba: cambiarlo es jugabilidad.
- Las variantes azul y negra del fuego (`d.blue`/`d.black`) siguen sin portar.
- El brazo no hace gesto al lanzar.

### Segunda prueba en partida (vídeo del usuario)

Dos fallos que no estaban en el primer vídeo y que trajo este mismo ticket:

- **El lanzador se quemaba con su propio fuego.** Las llamas que tapaban la pantalla eran el overlay de estar
  ardiendo. Los cinco jutsus de fuego con proyectil daban en su `cast.mcfunction`
  `effect give @s fire_resistance 2 255 true`, justo porque el proyectil sale de la cara del lanzador y prende el
  suelo desde el primer tick. El port lo había perdido y no se notaba hasta activar `igniteGround`. Nuevo
  parámetro `casterEffects`, puesto en los cinco JSON.
- **La pantalla entera amarilla al lanzar.** La cámara quedaba dentro del modelo: al centrar la bola en la
  entidad, la estela quedó 1.8 bloques por detrás y atravesaba la cara del lanzador. Ahora el modelo **crece** al
  salir (de 0 a tamaño real entre los ticks 2 y 6) y la cola nunca llega a la cámara. Lo comprueba un test con la
  longitud real de la estela.

### Validación

`build` multiloader verde, **1134 tests** (+18). Falta repetir la pasada en partida.

## 2026-10-11 · DJT-242 — La Bala de fuego suena, y el agua vuelve a pararla

El datapack no tenía **ningún** sonido para el fuego: su resource pack trae viento, rayo, tierra, madera, Chidori
y Rasengan, pero no fuego. Todo lo de aquí es nuevo y de vanilla, salvo lo del agua, que es fidelidad.

| Momento | Sonido |
|---|---|
| Lanzar | `entity.blaze.shoot`, algo más agudo |
| En vuelo | `block.fire.ambient` **pegado a la entidad**, cada 10 ticks |
| Impacto | `item.firecharge.use` (ya estaba, DJT-241) |
| Contra agua | `block.fire.extinguish` + vapor, y no estalla |
| Se agota en el aire | `block.fire.extinguish` bajito + humo |

### El sonido de vuelo va pegado a la bala

`Level.playLocalSound(Entity, ...)` crea en el cliente un sonido que **sigue a la entidad** y se corta cuando
desaparece. Así el objetivo oye la bala acercarse y de qué lado viene, y el crepitar muere con el impacto. No hace
falta una clase de sonido propia ni tocar código solo de cliente desde la entidad: es API común.

### El agua: 19 de 23

El `move` de los proyectiles del datapack marcaba impacto si el bloque de delante era `#dojutsu:waters` (agua,
hierba marina, pepinos de mar). El port dejaba que todos lo atravesaran. Un grep sobre los `.mcfunction` da **19**
proyectiles con esa línea; los otros cuatro del port (Honoikazuchi, Rasenshuriken, C1, el dragón de tierra) no la
tienen y siguen cruzando. Nuevo `stopInWater`, puesto exactamente en esos 19. El rayo propio usa
`ClipContext.Fluid.WATER`, que también ve el agua de los bloques anegados.

Con el agua, la regla es la del datapack para todos; el **sonido** de apagarse, en cambio, va con la estela
(`trail: fire`), así que hoy solo lo tiene la Bala de fuego.

### Validación

`build` multiloader verde, **1137 tests** (+3). Falta la pasada en partida.


## 2026-10-11 · DJT-250 — La Bala de llama de dragón, en 3D

Primer modelo del chat de Fuego (rama `arte-fuego`), sobre la tubería de la Bala de fuego sin tocar ningún sistema.

- **Modelo hecho en Blockbench** (por MCP), fuente en `tools/modelos/fire_dragon_flame_bullet.bbmodel`, 62 cubos
  en tres grupos. Esfera erizada: bola naranja casi octogonal (núcleo 6³ + brazos 8×4×4) con el centro amarillo,
  dieciséis lenguas de llama desiguales en tres tramos (base gruesa naranja → rojo oscuro → punta) —barridas hacia
  atrás, algunas hacia delante y diagonales que cierran la estrella de la lámina— y una cola de jirones separados,
  no maciza como la de la Bala de fuego. Un primer borrador generado con Python se descartó: vista en Blockbench,
  la bola era un cubo y las púas palillos sueltos.
- Blockbench 5 exporta mal por defecto para 1.21.1 (versión 1.21.11+, textura sin namespace); las tres trampas
  están en `tools/modelos/README.md`. `Jutsu3dFitTest` acepta ahora un `ground` sin `translation`/`scale`, que es
  como Blockbench escribe los valores neutros.
- **Tamaño**: la lámina pedía 1,5–2 bloques y el documento 0,9. Bola (hitbox) de **1 bloque** y púas hasta
  ~2,2 de punta a punta: más que la Bala de fuego (0,8) y menos que la Gran bola de fuego (2).
- La bola se construye ya centrada en (8, 8, 8) con la nariz en +Z, así que el pivote no necesita traslación.
- JSON: `displayModel3d`, `hitboxSize: 1.0`, `trail: fire` (comparte estela y sonidos con la Bala de fuego).
  Override `3338`.
- `preview.py` ahora aplica la `rotation` de cada cubo (antes la ignoraba y las púas salían rectas) y centra la
  cámara en la caja del modelo (antes, fija en z=12).

### Encontrado y no tocado

El JSON del port no se parece al `run.mcfunction` de este jutsu: el datapack **prendía el suelo** (5 `setblock
fire`), quemaba **40 s** a todo lo que estuviera a **5 bloques** y hacía `instant_damage` en esa área (curando a
los no muertos). El port: radio 3, 5 s, sin `igniteGround`, daño 6 solo al impactar.

**`igniteGround` sí se activa**: contando los `setblock … fire` de los cinco `run.mcfunction`, cuatro prenden la cruz de 5
bloques que hace `igniteGround`, y este era el único proyectil de fuego sin él. La Bala de fuego, al revés, solo
prendía 1 bloque en el datapack y el port le prende 5; se deja así. Radio, duración y daño en área siguen pendientes.

### Estela propia: `dragon_fire`

Segundo estilo de `ProjectileTrail`, **añadido al final** (id de red 2; un test fija los tres ids). Sale del
`run.mcfunction` del jutsu, que no soltaba el naranja claro de la Bala de fuego sino polvo **rojo puro**, gotas de
`lava` y destellos `crit`:

| Momento | Bala de fuego (`fire`) | Bala de llama de dragón (`dragon_fire`) |
|---|---|---|
| Lanzar | disparo de blaze agudo | blaze grave + disparo del dragón del End, **anillo de llamas** desde el pecho |
| Vuelo | polvo naranja, llamas, humo | más ancha, polvo rojo, lava (1/tick: el datapack soltaba 10), crit, humo espeso |
| Crepitar | agudo | grave |
| Impacto | llamas, lava, humo | el doble, más lava, y sonido de explosión pequeña sin romper bloques |
| Agua / se agota | "fsss" | igual (`ProjectileTrail.isFire()`) |

La llamarada de salida va en el pecho y no en la mano a propósito: `ProjectileTrailFx.launch` solo recibe la
posición de los ojos, no la dirección, y llamas delante de la cámara le tapaban la vista a quien lanzaba (DJT-241).
Pasarle la dirección es tocar `ProjectileEffect`, que es del chat principal.

Las animaciones del modelo en sí (arranque con estallido, giro y latido por jutsu, fotogramas alternos hechos en
Blockbench) necesitan el renderer y se han pedido al chat principal.

### Validación

`build` multiloader verde, **1137 tests**. Falta la pasada en partida.

## 2026-10-11 · DJT-243 — Cada jutsu se anima a su manera

Petición del chat de Fuego (DJT-250), hecha en el chat principal porque toca el renderer compartido. Hasta ahora
todos los modelos 3D se animaban igual (DJT-241). Ahora cada jutsu puede declarar en su JSON un bloque
`animation` con giro, latido, un **estallido** al salir y animación **por fotogramas**. Sin el bloque, todo queda
exactamente como estaba: la Bala de fuego no cambia.

### Decisiones

- **Viaja con la entidad.** El cliente no tiene los JSON de jutsu, así que la animación se sincroniza como datos
  de la entidad (cuatro floats y dos bytes), igual que la hitbox y la estela.
- **El estallido es más rápido que el crecimiento normal**: pico a los 2 ticks de empezar a formarse, vuelta a 1
  en 3 más. Si tardase lo mismo que crecer, el pico llegaría con la bala lejos y no se leería como "revienta al
  salir de la mano".
- **Los fotogramas van en un rango aparte**: `10000 + pergamino × 10 + f`. Un rango consecutivo detrás del
  `3000 + pergamino` se habría pisado con el modelo 3D del jutsu siguiente (356 y 357 son jutsus distintos). Diez
  por jutsu.
- **El fotograma cambia en ticks enteros**, no a mitad de frame: si no, parpadearía.
- `ProjectileTrailFx.launch` recibe también la dirección de la mirada, para poder poner la llamarada en la mano.
  El anillo del dragón sigue en el pecho: dónde ponerlo es decisión del chat de Fuego.

### La prueba que protege del fallo de DJT-241

El estallido agranda el modelo justo cuando está más cerca de la cámara. `Jutsu3dFitTest` comprueba ahora, para
**cada** jutsu con modelo 3D, con **su** velocidad, **su** estallido, **su** latido y la cola de **su** fotograma
más largo, que la punta de la cola nunca llega a la cámara de quien lanza.

### Demostración

La Bala de llama de dragón (DJT-250) lleva `spin 14`, `pulseAmplitude 0.1`, `pulseRate 1.2` y `overshoot 0.3`: gira
y late más que la Bala de fuego y revienta al salir. Los fotogramas están probados en tests, pero **ningún jutsu
los usa todavía**: hacen falta los modelos, que son trabajo de arte.

### Validación

`build` multiloader verde, **1156 tests** (+19). Hecho en un worktree aparte
(`Dojutsu Port-djt243`, rama `djt-243-animacion`, desde `arte-fuego`), para no tocar el árbol del chat de Fuego.
Falta la pasada en partida.

## 2026-10-15 · DJT-250 — Lo que enseñó el vídeo de la primera prueba

Vídeo de 64 s, solo NeoForge, revisado fotograma a fotograma en cada lanzamiento. Funcionaban el fuego en el suelo,
el estallido en el punto de impacto y el anillo de salida (visto en F5); el modelo se ve en vuelo en 0:24.6. Tres
cosas tapaban la vista:

| Momento | Qué se veía | Causa | Arreglo |
|---|---|---|---|
| Lanzar mirando abajo | Fila de llamas grandes y manchas rojas enormes en la parte baja | El anillo nacía en el pecho, a <1 bloque de la cámara, con polvo rojo de tamaño 1 | Anillo en los pies; fogonazo a 2,5 bloques por delante con `look` (DJT-243); sin polvo rojo |
| En vuelo | Cuadros negros grandes que tapaban el modelo | `LARGE_SMOKE` en la estela, uno por tick | `SMOKE` |
| Impacto | Humo gris de media pantalla | 16 `LARGE_SMOKE` | 5 grandes + 16 pequeños |
| 0:46, ~5 ticks | Pantalla entera naranja | **No es el modelo**: el efecto de "estás ardiendo" (dos llamas a los lados) al entrar en la hierba alta que ardía por los tiros anteriores. La resistencia al fuego quita el daño, no el efecto | Ninguno en código; se prueba con `doFireTick false` y sin hierba alta |

`arte-fuego` se adelantó hasta DJT-243 (fast-forward) antes de este arreglo, para usar la dirección de la mirada
que DJT-243 añadió a `ProjectileTrailFx.launch`.

### Segundo vídeo (playa, NeoForge): el modelo era demasiado grande al salir

El anillo en los pies y el humo fino funcionan, y **en vuelo el modelo se lee bien** (bola erizada con su estela,
0:37). Pero en los primeros ticks, apuntando al frente o hacia abajo, la esfera ocupaba media pantalla. No era la
posición sino el tamaño: 2,6 bloques de punta a punta × 1,3 del overshoot × 1,1 del latido ≈ 3,7 bloques, justo
cuando está a ~3,5 de la cámara. Púas al 70 % y cola de 1,75 a 1,1 bloques (en Blockbench; la bola, que es la
hitbox, no cambia), y en el JSON `overshoot` 0,3 → 0,1 y `pulseAmplitude` 0,1 → 0,06.

`Jutsu3dFitTest` pasaba con el modelo grande: comprueba que la cola no **llegue** a la cámara, no cuánto de la
pantalla ocupa el modelo cerca de ella. Anotado para el hub.


### Tercer vídeo (Fabric) y cierre

En Fabric, igual que en NeoForge: el modelo aparece a 2–3 bloques sin llenar la pantalla, se lee en vuelo, y el
impacto y el fuego en el suelo coinciden. **DJT-250 queda cerrado, validado en los dos loaders** (NeoForge en los
vídeos 1 y 2, Fabric en el 3).

Pendiente para el hub, no de este ticket: en el primer tiro del tercer vídeo, `igniteGround` prendió un escalón de
arena a 1–2 bloques de la cara del lanzador en el primer tick, y la textura del bloque de fuego tapó media pantalla
~0,7 s. El datapack hacía lo mismo (la cruz de 5 desde el primer tick); suavizarlo (no prender en los primeros ticks
o cerca del lanzador) es tocar `ProjectileEffect`. Sin comprobar: el apagado en el agua (los tiros fueron a la orilla).

## 2026-10-15 · DJT-251 — La Gran bola de fuego, en 3D

Hecha en Blockbench a partir de la lámina `imagenes referencias jutsus/Fuego/Gran bola fuego.png`, generada para
este ticket. Fuente: `tools/modelos/great_fireball.bbmodel`. CMD 3301, `hitboxSize` 1.94, `trail: fire` (en el
datapack sus partículas eran los colores de la Bala de fuego, más grandes). Sin bloque `animation`: el giro y
latido por defecto, sin "pop" (lo aprendido en DJT-250).

**Cómo se consigue que se vea igual desde cualquier lado.** La lámina pide el mismo degradado radial (brillo central,
naranjas, borde rojo) en las vistas frontal, lateral y superior. Un primer intento en rodajas a lo largo del vuelo
lo daba solo de frente; otro con tres cajas por eje salía cúbico. La versión final son 13 cajas, todas las
permutaciones de (7,75·1,25·1,25), (7,25·2,5·2,5), (6·4,5·2,5) y (4,75)³, y **cada cara se colorea según lo que
sobresale del centro**: ≥7 amarillo, ≥6 naranja claro, ≥4,75 naranja medio, el resto rojo. Como las caras más
salientes son siempre las que miran al observador, el centro brilla y el borde es rojo desde cualquier dirección.
Textura 16×16 con las seis bandas de la paleta de la lámina y motas de brasa.

### Validación

`build` multiloader verde (`Jutsu3dFitTest` 6, `JutsuModelDataTest` 12). Falta la pasada en partida.

## 2026-10-15 · DJT-245 — El fuego del suelo se prende desde el centro de la bala

Encontrado por el chat de Fuego en el vídeo de DJT-251 (Gran bola de fuego, Fabric): en cada lanzamiento en
primera persona la pantalla se llenaba de bloques de fuego. **Era un fallo de DJT-241**, no del datapack.

`igniteGround` prendía la cruz de bloques alrededor de `blockPosition()`, que es la **base** de la caja. Desde
DJT-241 la caja crece hacia abajo conservando el centro, a la altura de los ojos. Con la Gran bola de fuego (1.94)
la base queda en la fila de los pies de quien lanza, y en el tick 0 se prendía su propio bloque. Con la Bala de
llama de dragón (1.0) pasaba en cuanto el tiro bajaba un poco, que es el "escalón" de DJT-250. La Bala de fuego
(0.8) se libraba por poco.

Ahora se prende en el bloque del **centro** de la caja, como el `setblock ~ ~0 ~` del datapack, que corría en la
posición del marcador, a la altura de los ojos. `IgnitionOriginTest` lo fija con una caja de 1.94.

**Consecuencia que conviene saber:** volando recta a la altura de la cabeza, la bala prende menos suelo que en las
pruebas de DJT-241, porque el fuego necesita un bloque sólido o inflamable al lado. Es lo que hacía el datapack;
lo de antes era el mismo fallo, en pequeño.

`build` multiloader verde, **1158 tests**. Hecho en el worktree `Dojutsu Port-djt243`, rama
`djt-245-fuego-centro` desde `arte-fuego` (b359ea5).

### DJT-251: vídeos de Fabric y DJT-245

Primer vídeo (Fabric): el modelo se lee bien en vuelo (0:50) y el tiro al mar se apaga sin estallar (0:37), pero en
cada lanzamiento en primera persona la pantalla se llenaba de **bloques de fuego**: `igniteGround` prendía el bloque
de la base de la hitbox, y la caja de 1,94 crece hacia abajo desde los ojos hasta la fila de los pies del lanzador.
Mismo fallo que el "escalón" de DJT-250 en Fabric (caja de 1,0, en cuanto el tiro baja un poco). Arreglado en el hub
como **DJT-245** (prender desde el centro de la caja, como el armor stand del datapack), integrado por fast-forward.

Segundo vídeo (Fabric, con DJT-245): lanzando al frente ya no aparece fuego alrededor (0:37, 0:43). En 0:52 se llena
la pantalla de llamas, pero es un tiro a la arena a ~3 bloques: el impacto prende delante del lanzador, lo esperado.

### DJT-251: NeoForge y cierre

NeoForge (vídeo 12-55-06): lanzando al frente no hay fuego alrededor y la esfera se ve alejándose (0:21); los fuegos
cercanos son impactos en la arena a ~3 bloques. **DJT-251 cerrado, validado en los dos loaders.**

Pendiente para el hub: con la Bala de fuego, pegado a un arbusto de jungla, el fuego del tick 0 prendió en el aire
junto a las hojas (inflamables) a la altura de la cabeza y tapó media pantalla ~0,4 s (0:02.5). DJT-245 no lo cubre:
haría falta no prender en los primeros ticks o a menos de ~2 bloques del lanzador.

## 2026-10-15 · DJT-252 — El Golpe explosivo de dragón, en 3D

Hecho en Blockbench desde la lámina `Golpe explosivo de dragon.png`. Fuente: `tools/modelos/exploding_dragon_strike.bbmodel`,
30 cubos en tres grupos: **cabeza** (cráneo `bola_*` de 10×7×8, mejillas, ceja y dos ojos brillantes), **fauces**
(mandíbulas inclinadas ±22,5° alrededor de la bisagra, cavidad casi negra, garganta rojo oscuro y cuatro colmillos)
y **melena** (lenguas de llama barridas hacia atrás y hacia arriba). Nariz a +Z, bola centrada en z=8, escala 1,6:
hitbox 1,0 y ~2,8 bloques de punta de melena a hocico. CMD 3347.

- **Sin giro** (`animation.spin: 0`): una cabeza que rueda sobre el eje de vuelo deja de leerse como cabeza.
  Latido 4 %, sin "pop".
- **Estela `dragon_fire`**: su `run.mcfunction` suelta el mismo polvo rojo puro, crit y lava que el de la Bala de
  llama de dragón (más `sweep_attack`).
- Las UV de cada cara miden lo que la cara (como mucho 16): estirar la banda de 16 sobre caras de 2–3 px daba vetas.

**Encontrado y no tocado:** en el datapack este jutsu **rompe los bloques que atraviesa** (`setblock ~ ~ ~ air destroy`
cada tick salvo `#dojutsu:unbreakables`); el port no. Jugabilidad, pendiente de decisión.

`build` verde (`Jutsu3dFitTest` 6, `JutsuModelDataTest` 12). Falta la pasada en partida.

### DJT-252: segunda versión del modelo (a petición del usuario)

La primera no convencía: cráneo cúbico, hocico recto, melena de tablones, cara de sapo. Rehecha en Blockbench con
71 cubos: hocico en tres escalones que se afina hacia la punta, con lomo y ocho colmillos; cejas inclinadas ±22,5°
en z (ceño); y la melena como una docena de **lenguas de fuego de tres tramos** que se estrechan y oscurecen hacia
la punta (claro → medio → oscuro), en abanico hacia atrás y arriba, más gorgueras también de llama. Escala 1,5,
hitbox 1,03, `ground.translation.z` 0,75 (la bola va medio píxel por detrás del centro).


## 2026-10-15 · DJT-244 — Un límite a cuánta pantalla tapa un modelo al salir

La Bala de llama de dragón (DJT-250) llegó a tapar media pantalla de quien lanzaba: 2.6 bloques de punta a punta,
agrandados por el estallido y el latido, a 3.5 bloques de la cámara. La prueba de DJT-243 no lo vio porque mira que
la cola no *llegue* a la cámara, no cuánto tapa el modelo cuando está cerca. El chat de Fuego lo corrigió en su
modelo; esto lo blinda para los demás elementos.

`Jutsu3dFitTest.alSalirElModeloNoTapaMediaPantalla` recorre cada esquina de cada cubo de cada fotograma, colocada
como la coloca Minecraft (traslación de `ground`, escala, centro en 8,8,8), con la velocidad, el estallido y el latido
del jutsu, y exige que la tangente del ángulo con el eje de la mirada se quede por debajo de **0.35** (unos 19°).

**Comprobado que el umbral discrimina**, recalculando versiones antiguas: el dragón que tapaba media pantalla da
**0.52** y falla; el corregido da 0.27. Los actuales: Bala de fuego 0.11, Gran bola de fuego 0.19, Golpe explosivo de
dragón 0.21.

## 2026-10-15 · DJT-246 — Nada de fuego pegado a quien lanza

Caso que DJT-245 no cubría, del vídeo del chat de Fuego (NeoForge, Bala de fuego, jugador pegado a un arbusto de la
jungla): las hojas son inflamables, así que `Blocks.FIRE.canSurvive` da true en el aire junto a ellas, y en el tick 0
se prendía el bloque a la altura de la cabeza. La llama tapaba media pantalla 0.4 s.

Ahora no se prende suelo mientras el centro de la bala esté a menos de **2 bloques** de los ojos de quien lanza.
Por distancia y no por ticks, para que valga igual a cualquier velocidad. Es la única diferencia con el datapack: el
primer metro y medio de trayectoria no deja fuego. El aura que incendia entidades no cambia.

`build` multiloader verde, **1161 tests**. Worktree `Dojutsu Port-djt243`, rama `djt-244-246` desde `arte-fuego`
(91aaaa7).

### DJT-252: vídeo de NeoForge

Sin fuego alrededor al lanzar (DJT-246 funciona). Pero en 0:17.9, ~0,3 s, cuadrados lisos rojos, naranjas y
amarillos tapaban un tercio de la pantalla: **el polvo de la estela `dragon_fire`** (tamaño 1,2, dispersión 0,4)
naciendo a menos de un bloque de la cámara en los primeros ticks. Arreglado en la rama de `DRAGON_FIRE` de
`ProjectileTrailFx.emitTrail` (sin tocar las demás): no suelta nada a menos de 2,5 bloques de los ojos de un
jugador. El vídeo no tenía toma en F5, así que el modelo en vuelo aún no se ha visto en partida.


### DJT-252: Fabric y cierre

Fabric (vídeo 14-40-24): sin cuadrados al lanzar en primera persona, anillo en los pies en F5. El modelo se vio por
fin con `/tick freeze` (vídeo 14-43-55): fauces abiertas con colmillos y cavidad oscura de frente, melena de llamas
barrida hacia atrás de lado, orientada al vuelo, brillo correcto. **DJT-252 cerrado, validado en los dos loaders.**
Truco para los demás chats: `/tick freeze` justo después de lanzar deja la bala quieta para rodearla con la cámara.
Sigue pendiente de decisión del usuario: el datapack rompía los bloques que atravesaba y el port no.

## 2026-10-15 · DJT-253 — La Gran aniquilación de fuego, en 3D

Hecha en Blockbench desde la lámina `Gran aniquilacion de fuego..png`. Fuente: `tools/modelos/great_fire_annihilation.bbmodel`,
150 cubos en tres grupos: **núcleo** (`bola_*`, 10 de ancho), **masa** (96 bultos pequeños y medianos repartidos
en un elipsoide 22×16×19 con semilla fija, más 18 de relleno) y **jirones** (lenguas que suben y brasas sueltas).
CMD 3401, `trail: fire` (su `run.mcfunction` suelta el polvo naranja, humo y llamas de la Bala de fuego), giro lento
(4°/tick), latido 3 %, sin "pop". Escala 2,2: ~3,3 bloques de punta a punta, hitbox 1,375.

- **El centro brilla desde cualquier lado** con el truco de la Gran bola de fuego llevado a una masa irregular: cada
  **cara** se colorea por la distancia del cubo a la línea de visión que pasa por el centro en el eje de esa cara
  (amarillo cerca del eje, rojo y brasa lejos). Una primera versión coloreada por cubo salía como un montón de cajas
  oscuras con el brillo tapado.
- **DJT-244 obligó a recortar.** A escala 2,5 tapaba 0,36 de pantalla; bajar la escala apenas ayudaba porque lo que
  manda son las esquinas laterales de **detrás** de la bala, las más cercanas a la cámara al salir. Un script que
  mide cada cubo señaló dos: una brasa suelta (0,358, quitada) y un bulto lateral trasero (0,346, metido hacia dentro).

`build` verde (`Jutsu3dFitTest` 7, `JutsuModelDataTest` 12). Falta la pasada en partida.

### DJT-253: segunda versión, ola de fuego (a petición del usuario)

La primera se leía como otra bola. La referencia lo pedía de otra forma: *un frente de fuego que avanza*. Rehecha
como **ola**: doce columnas de 2 px a lo largo de x, cada una con base gruesa, cuerpo inclinado 22,5° hacia delante,
cresta a 45° y un labio que se curva sobre el frente; la altura cae del centro a los lados. Espuma brillante a ras
de suelo delante y lenguas que se desprenden de la cresta. Cara frontal coloreada por altura y distancia al centro
(amarillo abajo y en medio, rojo arriba y a los lados), trasera oscura. **Giro 0.** Escala 2: ~3 bloques de ancho.
Hitbox 1,0 (la base central, `bola_*`), `ground.translation.z` 2,75. DJT-244 obligó a quitar dos brasas y una
lengua y a recortar las columnas de los extremos.


## 2026-10-15 · DJT-247 — Proyectiles a ras de suelo, para las olas

Petición del chat de Fuego para DJT-253: el usuario quiere la Gran aniquilación de fuego como una **ola** que barre
el suelo, y con dos modelos distintos seguía leyéndose como una bola pequeña a la altura de los ojos. No era el
modelo, era el comportamiento: un `NinjaProjectile` sale de los ojos y vuela recto. En el datapack también era una
nube de partículas a la altura de los ojos, así que es una idea de arte nueva, no una pérdida de fidelidad.

Nuevo `followGround` en `effectParams`. Sin él, todo igual que antes.

- **Sale de los pies, delante de quien lanza**, y avanza en horizontal en la dirección en que mira.
- **Sigue el terreno** (`GroundFollow`, pura): cada tick deja los pies de la caja sobre el primer bloque sólido de
  la columna a la que llega, buscando desde un escalón por encima hasta 2 bloques por debajo. Sube escalones de un
  bloque, baja desniveles, cae 0.5 por tick sobre un barranco y **choca con muros de dos bloques o más**.
- **Se calcula igual en cliente y servidor.** El cliente mueve la entidad entre sincronizaciones con su propia
  lógica; si solo el servidor la pegara al suelo, en pantalla iría a saltos. Los dos conocen el terreno.
- Los impactos se deciden en el propio paso (muro, entidad en el tramo, agua si `stopInWater`): el rayo recto de
  siempre chocaría con cada escalón que la ola tiene que subir.
- **El fuego del suelo se prende en la fila de la base**, el aire justo encima del suelo, y no en el centro (que en
  una ola alta queda en el aire, donde el fuego no aguanta). Sigue valiendo la distancia mínima de DJT-246.

La parte B de la petición (que la ola crezca mientras avanza, `growTo`) **no se ha hecho**: el usuario eligió solo
esta. Se valorará tras verla en partida.

Activado en `great_fire_annihilation.json` para poder probarlo; el modelo de ola definitivo es del chat de Fuego.

`build` multiloader verde, **1169 tests** (+8, `GroundFollowTest` con un terreno hecho a mano: llano, escalón, muro,
desnivel, barranco, escalera). Worktree `Dojutsu Port-djt243`, rama `djt-247-ras-de-suelo` desde `arte-fuego`
(a07be52).

### DJT-247, corrección: el test de pantalla medía mal las olas

Al apoyar la ola en el suelo (translation Y=7), `alSalirElModeloNoTapaMediaPantalla` falló. El test suponía que el
modelo vuela por el eje de la mirada y medía cuánto se aparta cada esquina de ese eje. Una ola a ras de suelo va
más de un bloque por debajo de los ojos, así que el test contaba "estar abajo en la pantalla" como "ser grande".
Medir el ángulo respecto a la mirada horizontal, como se propuso, tampoco sirve: cualquier ola pegada a los pies
fallaría por pequeña que fuera.

Ahora se mide el **tamaño en pantalla del modelo alrededor de su propio pivote**, colocándolo donde nace de verdad:
`max(1, hitbox/2 + 0.6)` por delante y `hitbox/2 − 1.62` respecto a los ojos si es `followGround`, y en los ojos si
no. Para los proyectiles normales la cuenta es idéntica a la de antes (el dragón antiguo sigue dando 0.52). La ola
con Y=7 da **0.33**, dentro del límite pero cerca: si crece, habrá que vigilarlo. El test de la cola usa también la
distancia de salida real.

### DJT-253: la ola, a ras de suelo (DJT-247)

En partida la ola seguía leyéndose como un proyectil a la altura de los ojos. El hub hizo `followGround`
(**DJT-247**: sale de los pies y sigue el terreno) y adaptó el test de pantalla a esa geometría (DJT-247b); los dos
integrados por fast-forward. Mi parte: `ground.translation.y` 7, para que la base de la ola quede 0,5 bloques (la
mitad de la hitbox) bajo el pivote y toque el suelo. Tapa 0,33 de pantalla al salir, cerca del 0,35: si se agranda,
vigilarlo. El crecimiento a lo largo del vuelo (`growTo`) queda pendiente de verla en partida.


### DJT-253: la ola probada en los dos loaders (2026-12-23), sin cerrar

Pasada automática en NeoForge y Fabric con una clase temporal (no commiteada): 11 escenas por loader sobre un mundo de
prueba, con capturas del propio juego y la posición de la entidad en cada tick.

**Funciona, igual en los dos:** sale de los pies a 1,1 bloques; en horizontal mirando a 0°, 35° abajo y 60° arriba;
deja fuego detrás; sube tres escalones seguidos y baja dos de golpe; choca con un muro de 2; cae por un barranco a 0,5
por tick y sigue por el fondo; se apaga en la orilla; un cerdo de 10 de vida muere (daño 12). La Bala de fuego vuela
como siempre.

**Fallos:**
- **Los modelos se oscurecen.** `shade: false` no vale para un ítem dibujado como entidad: la luz difusa por normales
  se aplica igual, y `FULL_BRIGHT` solo cubre la luz del mundo. Medido: frente (255,169,44) → (186,122,31), un 73 %;
  lado (210,56,10) → (104,28,5), un **50 %**. Comparten renderer los cinco modelos de fuego. Es del hub.
- **El estallido contra un muro no se ve.** `followGround` pasa como punto de impacto `nextX/nextZ`, que ya está
  dentro del muro (pies en z 13,6, muro en 14–15, impacto en 14,6). Es del hub.
- **Tirones de un bloque:** 0 a 4 por lanzamiento (un tick parada y luego un paso de 2). También en la Bala de fuego,
  así que no es de `followGround`. Con dos clientes a la vez en el mismo PC; falta verlo a ojo.
- **Arte:** de lado parece un montón de ladrillos marrones, y en primera persona la tapa su propio rastro de fuego.

Sin comprobar: el sonido, y cómo se percibe el movimiento a ojo.

## 2026-12-26 · DJT-431 a 435 — Madera de combate, probada en los dos loaders

- **Escenas:** `tools/pruebas/djt431.py`, en NeoForge y Fabric: una persona, dos jugadores y cierre del mundo a medias. Sin fallos del juego.
- **Cúpula y lanza:** respetan muros, cofres y a quien esté en medio, no sueltan nada, no arden y se van a los 30 segundos, también si se
  cierra y se vuelve a abrir el mundo. La cúpula no sale en el aire. La lanza no se lanza sin mirar a nadie. Dentro asfixia (1 de vida cada
  medio segundo a un zombi), como en el datapack, y abriendo hueco se sale.
- **Tree Bind:** no quita vida; se suelta a los 10 segundos, si muere cualquiera de los dos, si quien lanza se desconecta y al reabrir el mundo.
  Con armadura puesta asoman los brazos de los zombis, que los llevan estirados; en un jugador no.
- **Great Forest:** 12 de daño una vez a cada uno que toca, nada a los lados ni detrás, y se corta en la pared.
- **Trampas de las pruebas:** con `camara:` el servidor no recibe hacia dónde mira el jugador (hay que ponerlo con `tp`), y el testigo juega con
  F1, que esconde también lo que sale de su mano.

## 2026-12-26 · DJT-435 — Madera: los cinco retoques del investigador

- **Origen de Tree Bind, corregido:** no es un dibujo a partir del nombre. Es 木遁・樹縛栄葬, *Mokuton: Jubaku Eisō*, de Yamato contra Fudō, en
  el episodio 67 de Shippuden (solo anime). Primero lo rodean ramas finas, luego troncos apretados que dejan fuera la cabeza, y al final
  crece un árbol encima. Se hacen las dos primeras fases. Ni árbol, que taparía al atado, ni daño, que el datapack no tiene.
- **Tree Bind:** empieza con tres raíces finas y desde el tercer fotograma son cinco, gruesas y pegadas al cuerpo. Las hojas tocan su raíz.
  158 cubos al final. En animales, igual de gruesas pero más abiertas hacia delante, para no clavarse en las patas, y hojas más cortas.
- **Great Forest:** las cinco ramas, la mitad más gruesas, con los mismos 115 cubos. En el dibujo, la víctima se sigue viendo en primera persona.
- **Great Spear Tree:** una raíz acaba sola, 0,4 por encima de las demás. No se puede subir la lanza, que ya llega al límite de
  Minecraft, así que se ha bajado su gemela. Púas un tercio más largas.
- **Wood Dome:** un pilar corto en cada esquina, con rendijas a los lados. 296 cubos.
- **Color:** la cúpula queda en `7b5736` y el brazo en `7a5742`, entre la corteza de antes (`5c442c`) y las medidas de la obra (`A06F43` y
  `9E6B58`). La lanza y la atadura no cambian.
- **Falta verlo en el juego**, también la atadura con armadura y en primera persona. Pruebas cortas: 279, 0 fallos.

## 2026-12-26 · DJT-434 — Great Forest: el brazo se vuelve ramas

- **Antes:** un muro de hojas de 5 × 4 a 3 bloques, sin daño.
- **Ahora:** cinco ramas salen del brazo hacia donde se mira, llegan a 4,6 bloques en 4 ticks, hieren una vez (12, seis corazones) a cada
  uno que tocan y vuelven al brazo. En total, un segundo, con quien lanza quieto. No deja hojas ni bloques.
- **Paredes:** el alcance se corta en la primera pared, el dibujo sale más corto y no hiere a través de ella.
- **Desvío aprobado por el usuario:** hiere solo a quien tocan las ramas. En el datapack, a todos a 5 bloques de ellas, también detrás.
- **Desvíos pequeños, sin preguntar:** el agua no lo frena (allí sí, pero hería igual a 5 bloques) y suena a madera, como los otros.
- **Preta no lo absorbe**, igual que en el datapack: no lleva la marca `d.j_absorbable`.
- **Código:** familia nueva `reach` (`ReachEffect`). El dibujo va pegado al brazo, que apunta a donde se mira, con la luz del sitio.
- **En primera persona** sale de la esquina de abajo, a la mitad de tamaño, como en el boceto.
- **Modelo:** `bosque_madera.bbmodel`, 115 piezas; 4 modelos para los 10 fotogramas.
- **Falta verlo en el juego.** Pruebas cortas: 279, 0 fallos.

## 2026-12-26 · DJT-433 — Tree Bind Flourishing Burial: las raíces que atan

- **Antes:** frenaba 5 s a todos los que hubiera a 4 bloques, sin inmovilizar a nadie.
- **Ahora:** solo a quien se mira, a 10 bloques: 10 s sin andar ni saltar y sin daño, como en el datapack. Las raíces suben en un segundo,
  dejan la cabeza libre y al acabar se secan y caen.
- **Se suelta antes** si muere, se desconecta o cambia de dimensión el atado o quien lanza. La inmovilidad se renueva cada 5 ticks y
  dura 15, así que si el mundo se cierra a medias nadie sigue clavado.
- **La leche no libera**, igual que en el datapack, que la renovaba en cada tick.
- **Desvíos aprobados por el usuario:** va a quien se mira; sin nadie en la mira no sale ni cobra; raíces visibles y sonido de madera
  (allí solo había partículas y era muda).
- **Código:** familia nueva `bind` (`BindEffect`), que servirá para la arena. Un modelo pegado a un cuerpo ya puede subir una sola vez,
  quedarse en un fotograma y usar la luz del sitio.
- **Modelos:** `atadura_madera.bbmodel` y `atadura_madera_animal.bbmodel`, que se queda por debajo de la cabeza. 6 fotogramas cada uno.
- **Quien está atado no las ve** en primera persona.
- **Falta verlo en el juego.** Pruebas cortas: 275, 0 fallos.

## 2026-12-26 · DJT-432 — Great Spear Tree: la lanza de raíces

- **Antes:** un solo bloque de tronco a 5 bloques, que no hacía nada a nadie.
- **Ahora:** seis raíces brotan bajo quien se mira, a 10 bloques como mucho, y en 8 ticks se trenzan en una lanza de 3 × 7 × 3. Quien
  queda dentro se asfixia y tiene que picar para salir.
- **Nadie se queda atrapado para siempre:** se pica como el roble, no hay casillas irrompibles y a los 30 s se deshace sola.
- **Desvíos aprobados por el usuario:** va a quien se mira y no al más cercano; sin nadie en la mira no sale ni gasta chakra; dura 30 s;
  suena a madera (allí es muda), y **el suelo no se toca** (allí cambiaba dos capas de tierra por madera).
- **Código:** la forma `roots` en `CellShape`, y `frameTicks` en el modelo que sube. Lo demás ya lo hacía Ice Spear.
- **Modelo:** `lanza_madera.bbmodel`, 102 piezas y 4 fotogramas de subida, partido en 35 casillas.
- **Falta verlo en el juego.** Pruebas cortas: 271, 0 fallos.

## 2026-12-26 · DJT-431 — Wood Dome: la cúpula de madera

- **Antes:** un muro plano de 5 × 4 de troncos de roble encima de quien lanza.
- **Ahora:** la cúpula cerrada de 9 × 6 × 9 (dentro, 7 × 5 × 7), con la misma forma de casillas que Ice Rock Dome. Sube en medio segundo.
- **Bloque propio:** `wood_dome`, de la clase `JutsuWoodBlock`. Hereda del hielo de jutsu la duración guardada por hora del mundo, así que
  también se va si el mundo se cierra o la zona se descarga a medias. Aguanta como el roble y se pica mejor con hacha.
- **No rompe nada:** solo ocupa huecos libres. Un cofre o una pared del jugador se quedan, y quien esté en una casilla no recibe bloque.
- **Del datapack:** pide pisar suelo, coste, espera, afinidad y sonido.
- **Desvíos aprobados por el usuario:** dura 30 s (allí no caduca), no da troncos ni arde, y tiene rendijas por las que entra luz.
- **Desvío heredado del hielo:** no vacía el interior. El datapack borraba lo que hubiera dentro.
- **Modelo:** `cupula_madera.bbmodel`, 44 pilares y 12 raíces en 280 piezas, partido en 117 casillas por `trozos.py`.
- **Blockbench:** `montar.quietly` trabaja en su pestaña y vuelve en el acto a la que hubiera delante.
- **Falta verlo en el juego:** el usuario lo está usando. Pruebas cortas: 270, 0 fallos.

## 2026-12-25 · DJT-430 — Creation Rebirth: un velo suave que no cruza la cara

Visto de cerca: la luz rosada eran bandas casi opacas en las esquinas, y con el cuerpo girado cruzaban la cara y tapaban las marcas. Ahora es un velo tenue,
como en el boceto aprobado, y no llega a la cabeza.

## 2026-12-25 · DJT-429 — Creation Rebirth: la cara a la vista

Visto en el juego: con las palmas juntas, el objeto de la mano tapaba la cara y las marcas, y la luz subia sobre la cabeza como dos cuernos. Con esa postura ya no
se dibuja lo que se sujeta (tambien en Chibaku Tensei, 6 ticks), y la luz acaba en la coronilla.

## 2026-12-25 · DJT-428 — La luz de las curas en los animales

Visto en el juego: la luz del cuerpo, hecha a la forma de un jugador, dejaba una columna sobre el lomo de una vaca. Los cuerpos mas largos que altos llevan ahora
la suya (`healing_beast`, `"ofBeast"`).

## 2026-12-25 · DJT-427 — El tronco de la Sustitucion

Un tronco propio, inclinado, que salta, cae en 12 ticks y se queda tumbado hasta los 2 segundos; se va en otra nube, como en el datapack.

**Desvio, aprobado por el usuario:** el del datapack es un cubo de roble flotando en un soporte de armadura. Este es solo un dibujo (`JutsuVisual`): no suelta
objetos, no estorba y no se guarda, asi que cerrar el mundo a medias no deja nada. Lanzada en el aire, cae al suelo que haya hasta 6 bloques mas abajo.

## 2026-12-25 · DJT-426 — El circulo de Wide Healing

Un circulo de escritura negra en el suelo, de unos 10 bloques de lado a lado, que se dibuja en medio segundo y se borra a los 2; llama azul baja en quien cura y la
luz de DJT-424 en cada curado, todas a la vez. Referencia: la curacion en red de Katsuyu. Las letras son inventadas. El circulo es plano: en una cuesta,
parte queda bajo tierra.

## 2026-12-25 · DJT-425 — Las marcas de Creation Rebirth

Manos en sello (la postura `CLASP` de DJT-507), marcas negras finas en la cara, borde rosado y vapor, 3 segundos. Las marcas salen del rombo de la frente, se
quedan y se recogen; van en una lamina delante de la cara y siguen a la cabeza (`"on": "face"`). Solo la cara: el cuerpo entero queda para la Fuerza de un
Centenar.

## 2026-12-25 · DJT-424 — La luz de las curas

Modelos propios en vez de letras de encantamiento: la luz turquesa de la mano (`mystical_palm`), la del cuerpo (`healing`) y el vapor
(`regenerative_healing`). Referencias: la Palma Mistica de Kabuto y el vapor de su Yin Healing.

- `"layers"` en la familia `heal` (`HealVisuals`): cada modelo, donde va y cuanto dura. Sin particulas.
- Quien los lleva encima no los ve en primera persona; la luz de la mano, si.
- La luz del cuerpo se estira a la medida de quien la lleve, como la llama de Amaterasu. No sigue los brazos, asi que es un halo pegado al cuerpo y no una
  silueta exacta.
- En Mystical Palm, cada pulso deja una mancha de luz donde se toca, de 14 ticks: nunca hay mas de dos.

## 2026-12-25 · DJT-423 — Creation Rebirth pide 10.000 de chakra maximo

Vuelta al datapack: `"minMaxChakra"`. Sin llegar, no se lanza ni gasta, y el aviso dice cuanto hace falta.

## 2026-12-25 · DJT-422 — Wide Healing no cura a los monstruos hostiles

**Desvio del datapack, aprobado por el usuario:** alli cura a todo ser vivo a 8 bloques. Aqui deja fuera a los monstruos (`Enemy`); a los jugadores los cura a
todos, tambien a los rivales. Si solo hay monstruos cerca, no se lanza ni gasta chakra.

## 2026-12-25 · DJT-421 — Mystical Palm cura de forma continua

**Desvio del datapack, aprobado por el usuario:** medio corazon cada medio segundo por 10 de chakra. Un lanzamiento la empieza y sigue sola mientras se mire al
paciente a 3 bloques (`HealChannel`); acaba medio segundo despues de apartar la vista, sin chakra, o con el paciente curado. No hace falta mantener la tecla,
y repetirla no cobra dos veces.

Los numeros del datapack (regeneracion II 2 s cada 5 ticks) no curan al repetirse: ese efecto da su punto de vida al quedarle 25 ticks, y cada
lanzamiento lo devuelve a 40.

## 2026-12-25 · DJT-420 — Healing y Mystical Palm curan a quien miras

**Desvio del datapack, aprobado por el usuario:** alli curan al ser vivo mas cercano a 3 bloques. Ahora, a quien se mira a esa distancia, sin muros por medio
(`"who": "aimed"`, el `AimedTarget` de DJT-412). Sin nadie en la mira no se lanzan ni gastan chakra.

## 2026-12-23 · DJT-254 — La Gran bola de fuego, más elaborada y fiel al anime

El usuario veía los modelos simples. Muestra del estilo nuevo, a partir de `docs/INVESTIGACION_VISUAL_NARUTO.md` (3.6):

- **Colores al derecho.** En el anime el borde del fuego brilla y lo oscuro son manchas por dentro; DJT-251 lo tenía al
  revés.
- **Esfera de verdad:** 25 cajas centradas, todas las que caben justas en una bola de vóxeles (antes 13). Las UV son
  una **proyección plana** del disco de cada lado, así que el dibujo casa de un escalón al siguiente. Mismo diámetro:
  la hitbox sigue en 1,94.
- **Seis lados distintos:** tres discos de lava, cada uno en dos lados y uno de ellos en espejo.
- **Llamas:** 20 planos de grosor 0 con textura recortada: corona de frente (la ve quien lanza), lenguas a lo largo del
  vuelo barridas hacia atrás (las ven los demás), dos arcos que orbitan con el giro y una cola en cruz.
- **Primera textura animada del mod:** 64×64, 16 fotogramas y `.mcmeta`, sin código. A escala 2 da 16 píxeles por
  bloque, lo normal en Minecraft.

Modelo en Blockbench (`tools/modelos/great_fireball.bbmodel`); la textura la pinta
`tools/modelos/great_fireball_textura.py`. `tools/modelos/blockbench.py` es el cliente del MCP, que se había perdido
con los temporales. Build verde, 1169 tests. **Falta la pasada en partida:** animación y recorte no están probados.


## 2026-12-23 · DJT-248 — El dojutsu se ve en la cara

Hasta ahora ningún ojo se dibujaba: encenderlo y apagarlo (DJT-230) solo cambiaba bonos. DJT-237 (el editor de
posición) constaba como bloqueado por falta de overlay **y de arte**; lo segundo no era cierto, el resource pack
original trae los iris de 64×64. Se portan los 26 que usa el mod.

- **Aspecto** (`EyeAppearance`, pura): textura `textures/eye/<id>.png`. El Sharingan base enseña 1, 2 o 3 tomoe según
  el uso (144001 / 216000, los umbrales de su coste) y la forma eterna añade `_eternal`.
- **Lo ven todos** (`EyeLookPayload`): es lo primero del estado ninja que no va solo a su dueño. Viaja al cambiar, al
  entrar y al salir. `PlayerNinjaData.setEye` levanta una marca **solo si cambia el aspecto**; el tick mira ese
  booleano. Se manda a todo el servidor y no a quien lo tiene a la vista: son unos bytes muy de vez en cuando y evita
  depender de los eventos de rastreo de cada loader.
- **Render** (`EyeOverlayLayer`): dos cuadrados sobre la cara, por debajo de la capa exterior de la skin, cascos y
  máscaras. `entityTranslucentEmissive` y no `eyes`: ese suma luz y el negro no se vería, así que el Sharingan
  perdería los tomoe.
- **Posición** (`EyePlacement`): un píxel sobre el iris de las skins estándar. Los modelos que colocaban el ojo en el
  original no vienen en el RP, así que es decisión propia, comparada con 1.5 y 2 píxeles sobre cinco skins.

**Fallo encontrado al arrancar el juego, que los tests no veían:** la marca de eterno sobrevive a cambiar de ojo, así
que un Rinnegan que viene de un Mangekyō Eterno pedía `rinnegan_eternal` y salía invisible. Si la forma eterna no
tiene textura se usa la normal.

**Pendiente:** skins con los ojos en otro sitio (DJT-237, ya desbloqueado) o pintados en la capa exterior, que tapa el
overlay.

Comprobado **arrancando los dos clientes** con capturas del propio juego: Sharingan, Mangekyō, Eterno, Rinnegan de
noche, casco y apagado. Falta con dos jugadores. `build` multiloader verde.

## 2026-12-23 · DJT-249 — Modelos y partículas pegados al jugador

Un buff o un golpe cargado soltaba su visual **donde se lanzó** y ahí se quedaba. Ahora acompaña al jugador: los buffs
rodean el cuerpo y los golpes van en la mano, también en primera persona. Pedido por el chat de Fuego para Fireproof y
base de la embestida del Chidori.

- **Clave por jugador** (`AttachmentBook`, pura): repetirla renueva y conserva cuándo empezó, para que la animación no dé
  un tirón. Fireproof dura 1 s sin enfriamiento, así que se relanza sin parar.
- **Un paquete por lanzamiento** (`AttachedVisualPayload`, a todos): la cuenta atrás la lleva cada cliente. El servidor
  lo recuerda solo para ponerlo al día a quien entra. Se quita al descargar el golpe, morir o desconectar.
- **Sin entidad**: una capa del renderer del jugador, como el ojo (DJT-248). Una entidad persiguiendo al jugador iría un
  tick por detrás.
- **Primera persona**: `RenderHandEvent` en NeoForge; en Fabric no hay evento y va por mixin en el mismo punto.
- Sin arte se ven las partículas de su afinidad. `breathing_underwater` y `shadowless_flight` no llevan aura: un minuto
  de burbujas estorba, y el segundo te hace invisible.
- `JutsuModelFrames` comparte los fotogramas entre proyectiles y visuales pegados.

### Pruebas en el juego sin teclado (`tools/pruebas/`)

Arranca los dos loaders en el monitor secundario, ejecuta escenas, saca fotos y se cierra. Con ella se ha comprobado
este ticket y **la ola de DJT-247/253**: sale de los pies, sube el escalón, lo baja y choca con el muro, igual en los dos
loaders. Falta ver si se mueve suave, que en fotos no se aprecia.

`build` multiloader verde.


## 2026-12-23 · DJT-301 — Los colores de verdad, sin tirones y con estallido

Tres hallazgos del chat de Fuego al probar la ola.

- **Los modelos salían oscuros** (73 % de frente, 50 % de lado). DJT-241 puso `FULL_BRIGHT`, que quita la oscuridad del
  mundo, pero un ítem dibujado como entidad se sombrea además según hacia dónde mira cada cara, y `"shade": false` solo
  vale para bloques. `UnshadedBuffers` hace que todas las caras digan mirar hacia arriba, la dirección que recibe toda la
  luz. Se cambia la normal y no el `RenderType` para respetar transparencias y texturas animadas. Medido en capturas: en
  las vistas de frente despejadas, el 98-99 % de los píxeles coincide con la textura. En el Nether quedan al 88 %, porque
  allí una de las dos luces viene de abajo.
- **El ojo** (DJT-248) tenía lo mismo; pasa al render del rayo del faro, que no sombrea.
- **Tirones**: medidos con un solo juego abierto, caían en los ticks 10, 20, 30… Es la posición que manda el servidor cada
  10 ticks: llega con un tick de desfase y vanilla la aplica tal cual. `NinjaProjectile.lerpTo` ignora la corrección si
  es solo ese desfase (`ProjectileMath.isClockSkew`) y corrige si de verdad se ha desviado. Antes, anomalías en 7 de 8
  disparos; después, ninguna. `tools/pruebas/tirones.py` lo mide.
- **El estallido de la ola** nacía dentro del muro. Ya nace delante y a su medida: el de una bala quedaba tapado por el
  fuego del suelo.

`build` multiloader verde.

### DJT-254: en partida, en los dos loaders (2026-12-23)

Una tanda con `tools/pruebas/djt254.json`, ya con el color corregido de DJT-301. La textura animada carga, las llamas
salen recortadas y visibles por las dos caras, y el 94 % de los píxeles del centro coincide con la paleta. En primera
persona no tapa la vista. A igual pose, NeoForge y Fabric muestran la lava en momentos distintos: la animación corre
(se para con `/tick freeze`). Falta que el usuario vea el movimiento y apruebe el estilo.

**Pendiente:** el humo de la estela `fire` nace en el centro de la bola, justo en la línea de quien lanza, y le tapa el
dibujo. Conviene abrirlo hacia los lados.

## 2026-12-23 · DJT-255 — La Gran aniquilación, con el estilo nuevo, y el humo a los lados

El usuario aprobó el estilo de DJT-254 y el orden de los siguientes modelos.

- **La ola se enrosca.** Cuerpo de 22 cajas en capas con perfil de ola: base ancha, pecho que retrocede, cresta que
  avanza y un labio que cae. Los lados quedan más atrás que el centro, así que el frente es una proa.
- **28 llamas recortadas:** cresta dentada, lenguas por la espalda, barridas hacia delante en los lados y espuma al pie.
- **Textura animada de 128×128** proyectada sobre el cuerpo: parches amarillos sobre naranja, también por detrás, que
  es lo que ve quien lanza. Lo oscuro se reduce al hueco bajo la cresta.
- Misma hitbox (1,0), escala y apoyo en el suelo que en DJT-253.
- **Humo:** en `fire` y `dragon_fire` nace a 0,9 bloques del eje de vuelo y se abre. Antes salía justo entre quien
  lanza y su bola, y tapaba el dibujo.
- `tools/modelos/llamas.py` (pintar fuego animado) y `montar.py` (montar, exportar y fotografiar en Blockbench), para los
  siguientes.

Tests en verde. **Falta en partida:** `tools/pruebas/djt255.json`.

## 2026-12-23 · DJT-302 — La Gran bola crece, y la ola deja ver

- **`growTo` / `growTicks`**: un proyectil puede crecer mientras avanza, **modelo y hitbox a la vez**, calculado igual en
  cliente y servidor a partir de la edad (`ProjectileGrowth`). Empieza en el tick 6, cuando ya está formado y lejos de la
  cara. Volando conserva el centro; a ras de suelo, los pies. La Gran bola va de 1.94 a 3.88 bloques en 20 ticks: en el
  anime mide de 2 a 4 veces a quien la lanza. Divergencia consciente con el datapack, pedida por el usuario.
  `Jutsu3dFitTest` tiene en cuenta el crecimiento.
- **La ola** prendía el suelo desde los 2 bloques, en línea recta desde los pies de quien la lanza, y las llamas le tapaban
  la mitad baja de la pantalla. Ahora desde los 5.

`build` multiloader verde. Escenas en `tools/pruebas/djt302.json`.

### DJT-255: en partida, en los dos loaders (2026-12-23)

Tanda del chat principal con `tools/pruebas/djt255.json`; fotos revisadas. La ola se lee como ola, apoya en el suelo y
se distingue del fuego que deja. El humo ya no tapa la Gran bola. Falta el visto bueno del usuario.
**Para el ticket de la Bala de fuego:** en primera persona el polvo naranja de su estela la tapa entre los ticks 4 y 12.

### DJT-255: la ola crece (2026-12-23)

`growTo` 2 y `growTicks` 20 en `great_fire_annihilation`, por decisión del usuario: nace como antes y llega al doble,
modelo y hitbox. Dañaba en un radio de 5 bloques y solo se veían 3 de ancho. Falta verla crecer en partida.

## 2026-12-23 · DJT-256 — Fireproof: la armadura de llamas

- **Modelo:** 34 piezas pegadas al cuerpo: aro al pie, contorno por fuera de los brazos, hombreras, cresta en la
  espalda y dos bandas cruzadas. Cara y pecho despejados. Textura animada de 64×64, a 16 píxeles por bloque.
- **DIVERGENCIA del datapack, decidida por el usuario:** 10 s de resistencia al fuego (era 1), 80 de chakra (eran 20) y
  10 s de enfriamiento (no tenía). El aura dura lo mismo que el efecto.
- Sin partículas (`vfxCount` 0) y sin giro: las hombreras y la cresta tienen que quedar en su sitio.
- `llamas.flame` admite ahora sprites que no son cuadrados.

Tests en verde. **Falta en partida:** `tools/pruebas/djt256.json`, junto con la ola que crece.

## 2026-12-23 · DJT-303 — Los teletransportes se ven, y pueden llevar modelo

- **`JutsuVisual`**: entidad propia para un modelo puesto en un sitio un momento. Sustituye al `ItemDisplay` de DJT-239, que
  sombreaba los colores y no animaba. Tiene lo mismo que los proyectiles: color exacto, `animation` y fotogramas; se forma
  al salir y se encoge al final. No se guarda con el mundo, y por eso desaparece la cola de retirada de `VfxService`.
- **Los teletransportes** hacen su efecto **al salir y al llegar**, como `rng_tp_particles`; el port solo soltaba un "puf" al
  salir. Humo y siseo para Fire Transport, tierra, nube, agua, y un rayo de verdad (sin dano) para el de rayo.
- **Declarar el modelo**: `"vfxModel3d": true`, `vfxModelScale`, `vfxModelOffsetY`, `vfxLifetimeTicks` y `animation`. Sale en los
  dos extremos. En primera persona, quien llega no ve el modelo que aparece encima de el; los demas si.
- `vfxBlock`: trozos de un bloque en vez de una particula.
- Diferencia con el datapack: 140 particulas por extremo en vez de 1200.

Probado en NeoForge y Fabric con un modelo prestado. Escenas en `tools/pruebas/djt303.json`.



### DJT-255 y DJT-256: en partida, en los dos loaders (2026-12-23)

Tanda del chat principal con `tools/pruebas/djt256.json`; fotos revisadas.

- **Fireproof:** bien orientada, cara y pecho libres, sigue puesta poco antes de los 10 s y después desaparece. No se ve
  en primera persona. Coste y enfriamiento, sin probar en partida.
- **Ola:** crece hacia arriba sin hundirse. De frente y al doble quedaban placas lisas y el hueco parecía una boca: se
  añaden 11 llamas (pecho, labio y lenguas que cuelgan) y parches más pequeños en la textura del frente. **Este retoque
  aún no se ha visto en partida.**
## 2026-12-23 · DJT-237 — Editor de la posicion del ojo

Pestana **Eye** del menu (M) → **Eye Position**. La cara de la skin ampliada, donde se arrastran los dos ojos en espejo; la
rueda cambia el tamano; tres deslizadores afinan de cuarto en cuarto de pixel; a la derecha, el jugador entero.

- **Se guarda en `config/dojutsu-eye.properties`**, no en la partida (decision D2 del plan): depende de la skin, que es la
  misma en todos los servidores. El cliente la manda al entrar (`EyePlacementPayload`) y el servidor la reparte dentro de
  `EyeLookPayload`, como mucho cada 10 ticks por jugador.
- **Limites en el constructor de `EyePlacement`**: el ojo nunca sale de la cara ni se monta en el otro, y un cliente
  modificado no puede mandar otra cosa.
- El envio al entrar espera al primer paquete propio del servidor: en Fabric, antes no se sabe que canales entiende.
- Se cambia el plan en un punto: la vista del jugador sigue al raton, como en el inventario, en vez de rotarse a mano.
- Arnes: ordenes de cliente `MENU`, `OJO`, `ARRASTRA`, `RUEDA`, `CERRAR` y `DATO` para probar pantallas.

Probado en los dos loaders con un jugador: lo que reparte el servidor coincide con lo elegido, tambien al entrar con una
posicion guardada. **Pendiente:** verlo desde un segundo jugador (criterio de cierre del plan).

### DJT-255 y DJT-256: en partida, en los dos loaders (2026-12-23)



## 2026-12-23 · DJT-257 — El Golpe explosivo tiene cara

- **Fireproof:** bien orientada, cara y pecho libres, sigue puesta poco antes de los 10 s y después desaparece. No se ve
  en primera persona. Coste y enfriamiento, sin probar en partida.
- **Ola:** crece hacia arriba sin hundirse. De frente y al doble quedaban placas lisas y el hueco parecía una boca: se
  añaden 11 llamas (pecho, labio y lenguas que cuelgan) y parches más pequeños en la textura del frente. **Este retoque
  aún no se ha visto en partida.**

## 2026-12-23 · DJT-300 — El Chidori se embiste y el Rasengan lanza

Idea del usuario: que el Chidori y el Rasengan no sean un puñetazo cargado sino una carga, como en el anime y como las
lanzas de Minecraft. **Divergencia consciente** con el datapack, donde había que golpear.

| `strike` | Quién | Qué hace |
|---|---|---|
| `punch` | los otros 7 | Como siempre: el siguiente golpe a mano |
| `charge` | Chidori, Raikiri | 3 s para correr; al chocar golpea solo |
| `lunge` | Rasengan, Big Ball | Impulso hacia delante al formarse; al que alcanza sale despedido |

- **El daño depende de la velocidad a la que se acercan** los dos (`ChargeMath`), como las lanzas: de la mitad, parado, a
  vez y media. Medido en el juego con el Chidori (base 10): andando 10, corriendo 12, con Mangekyō 15.
- **Preparado para las lanzas de vanilla** (`kinetic_weapon`, desde la 1.21.11): cuándo se choca lo decide un
  `ContactDetector` y qué pasa, un `StrikeImpact`. Al actualizar se escribe otro detector que escuche a vanilla.
- **La velocidad se mide con posiciones**, promediando 4 ticks: el servidor no conoce la de un jugador, y sus posiciones
  llegan a rachas.
- El puño sigue valiendo para todos, con el golpe mínimo en `charge` y `lunge`.

**Recuperado del datapack:** Velocidad III durante 3 s al armar el Chidori o el Raikiri con Mangekyō o Sharingan de tres
tomoe (sin ellos, Velocidad I, que es añadido); lentitud X de un segundo al golpeado; y la ventana del Raikiri, que son 60
ticks y el port tenía en 40.

**Corregido:** al Rasengan, y a todo golpe cargado que no fuera de rayo, le caía un rayo encima.

`build` multiloader verde. Escenas en `tools/pruebas/djt300.json`.

- **Cabeza rehecha** (68 piezas, eran 71). Los ojos ya existían, pero el morro inclinado los tapaba. El morro va ahora
  recto y más estrecho, los ojos en la esquina (se ven de frente y de lado), bajo un ceño inclinado.
- Colmillos arriba y abajo que se cruzan, cuernos hacia atrás y dos bigotes largos, como el Bakuryūgeki.
- La melena eran varillas; ahora son lenguas recortadas que fluyen hacia atrás.
- **Textura animada de 128×128:** piel con escamas que no se mueven y fuego que corre por debajo.
- Mismo cráneo, hitbox (1,03), escala y números del jutsu que antes.

Tests en verde. **Falta en partida:** `tools/pruebas/djt257.json`, que incluye la ola de frente ya retocada.

### DJT-255: segundo retoque del frente de la ola (2026-12-23)

Visto en los dos loaders el primero: ya no hay boca, pero quedaba una placa en el centro (dos llamas estaban dentro de
`bola_base`) y la fila del pie se veía separada. Llamas sacadas por delante y pie pegado. Tests en verde; falta verlo
en partida con `tools/pruebas/djt257.json`.

## 2026-12-23 · DJT-304 — El rayo del cielo es del Kirin, no del Chidori

Lo vio el usuario al probar la embestida. El port hacia caer un rayo con **todo** golpe cargado de rayo; ni el datapack
(`chidori/hit_effects`, `lightning_cutter/hit_effects`: chispas y lentitud) ni el anime lo hacen. Al reves, `kirin/summon`
invoca cinco por victima y el nuestro no invocaba ninguno.

- `"skyBolts": n` en `effectParams`, para golpes y areas. Lo llevan `lightning_bolt` (1) y `kirin` (5). Ya no se deduce de
  la afinidad.
- **Sin cambiar, distinto del datapack en el Kirin:** alli exigia tormenta, alcanzaba 20 bloques (aqui 8) y pedia 600 de
  afinidad (aqui 500, el tope).

## 2026-12-23 · DJT-305 — El golpe del Chidori atraviesa, y el Kirin pide tormenta

Aprobado por el usuario a partir de la investigacion visual (fichas 3.22 a 3.24).

- **`impactArcs`** (`count`, `length`, `color`, `accent`): destello en el punto de contacto, arcos quebrados en abanico por
  detras de la victima y chispas sobre ella 1 s. Chidori: 6 arcos cortos y blancos. Raikiri: 9 largos y azules, alguno
  lila. El destello no lo ve quien golpea: lo tendria a medio bloque de los ojos.
- **`requiresThunder`** en las areas: el Kirin solo sale con tormenta y si no lo dice, sin cobrar, como en el datapack.

### DJT-256 y DJT-257: en partida, en los dos loaders (2026-12-23)

- **Fireproof** en supervivencia (lo probó el chat principal): cobra 80; a los 5 s y a los 9,5 s se rechaza sin cobrar, y
  a los 10,5 s vuelve a funcionar.
- **Golpe explosivo:** fotos revisadas. Ojos, colmillos y morro se leen de frente, de lado y en diagonal; melena sin cuadros.
  **Pendiente:** en primera persona, desde el tick 8, el polvo de `DRAGON_FIRE` tapa la cabeza. Es la misma causa que en la
  Bala de fuego (`scatter` sobre el eje de vuelo): se arregla allí para las dos estelas.
- El segundo retoque de la ola (8f76044) no entró en esta tanda.

### DJT-255: segundo retoque de la ola, visto en los dos loaders (2026-12-23)

Sin placa en el centro y con el pie pegado al cuerpo. Modelo cerrado.

## 2026-12-23 · DJT-258 — La Bala de fuego, con cola de lenguas, y las estelas que tapaban

- **Modelo:** la cola era un cono escalonado que acababa en rojo ("una zanahoria"). Ahora son 12 lenguas de 7 a 16
  unidades y un contorno de llamas alrededor de la bola. 30 piezas; los `bola_*` no cambian, ni la hitbox (0,8).
- **Color:** naranja claro con manchas, sin rojos, como en el anime. Textura animada de 64×64.
- **Estelas `fire` y `dragon_fire`:** las partículas nacían en el eje de vuelo, justo entre quien lanza y su proyectil.
  Ahora nacen en un tubo alrededor, a la medida de su caja. Afecta a todos los proyectiles de fuego.
- El modelo ya se hace en Blockbench (`fire_bullet.bbmodel`). `fire_bullet.py`, el generador antiguo, queda obsoleto: si se
  ejecuta, pisa el modelo nuevo.

El usuario aprobó el Golpe explosivo (DJT-257). Tests en verde. **Falta en partida:** `tools/pruebas/djt258.json`.

### DJT-258: en partida, en los dos loaders (2026-12-23)

Fotos de `djt258.json` revisadas: la Bala de fuego y la Gran bola se ven bien, y sus partículas las rodean. La cabeza del
Golpe explosivo **seguía tapada**, por dos causas ya corregidas: el fogonazo de salida soltaba 10 llamas en la línea de
tiro (ahora, una corona que se abre) y el tubo de la estela medía como la caja, más estrecho que la melena (mínimo 0,9
bloques en `dragon_fire`). Falta verlo: `tools/pruebas/djt258b.json`.

## 2026-12-23 · DJT-306 — Las prisiones de tierra y agua vuelven a encerrar

El port las tenia como un area que ralentizaba. En el datapack encierran al ser vivo mas cercano (10 bloques).

- **Familia nueva `prison`** (`PrisonEffect`): `range`, `shell`, `fill`, `radius`, `height`, `durationTicks`. Earth Prison:
  granito 3x4x3, permanente. Water Prison: barrera 5x5x5 con 3x3x3 de agua, 500 ticks.
- **Distinto del original, aprobado por el usuario:** la de agua devuelve el terreno y cada jaula lleva su tiempo.
- `PrisonCages` (`SavedData` por dimension) guarda lo tapado: cerrar el mundo con una jaula en pie no deja paredes
  irrompibles para siempre.
- **Tambien distinto:** los bloques con contenido y los irrompibles no se tocan, y la victima se sube al suelo de la caja
  (alli quedaba con los pies dentro de la pared).
- `VfxService.playFor`: el modelo sale en la jaula y dura lo mismo. `vfxModelOffsetY` cuenta desde el suelo de la jaula;
  su centro esta a 2.5 en la de agua.
- Probado en los dos loaders (`djt306.json`, `djt306_reabrir.json`): el terreno queda identico a una copia previa, con
  cofre lleno y antorcha, tambien tras cerrar y reabrir. Sin probar: con otro jugador dentro y dos jaulas solapadas.

## 2026-12-23 · DJT-307 — El modelo de la mano miraba al hombro

Lo encontro el chat de Viento. En tercera persona el +Z de los modelos en la mano apuntaba hacia el hombro (giro de +90 en
vez de -90), al reves que en primera persona y que lo que dice el traspaso (§8). No se notaba con modelos simetricos.

### DJT-258 cerrado (2026-12-23)

`djt258b.json` visto en los dos loaders: el Golpe explosivo se ve entero en primera persona en los ticks 4, 8 y 12, con el
fogonazo y la estela alrededor. El usuario aprobó la Bala de fuego con las fotos, sin verla en movimiento.

## 2026-12-23 · DJT-308 — Los cinco Cuerpos Parpadeantes, como en el datapack

- Saltan de 5 a 60 bloques (antes 3-10) y esperan 30 s (antes 5). La espera es **una sola para los cinco**, como
  `d.rng_tp_cd`: `"cooldownGroup"` en `effectParams`, valido para cualquier tecnica.
- **El de rayo ya no invoca un rayo** (decision del usuario: el del cielo es del Kirin). Chispas y un chasquido hasta que
  llegue su modelo (DJT-294).
- Con saltos tan largos, el destino se comprueba mejor: nunca sobre agua, lava, fuego o el vacio, ni fuera del borde del
  mundo; y en el Nether se busca hueco a la altura de quien salta, no en el tejado de piedra base.


## 2026-12-23 · DJT-270 — Rock Gun, un pedrusco que crece al volar

Primer modelo de Tierra. Aspecto según la ficha 3.27 de la investigación visual (*Iwadeppō*); forma y color aprobados por
el usuario sobre el borrador, con la espalda algo más clara. En el anime salen varias rocas; se deja una, como en el datapack.

- **Modelo:** `rock_gun.bbmodel`, 8 piezas; contorno de ocho lados y una losa inclinada. La luz va pintada por facetas,
  porque en vuelo no hay sombreado. `rock_gun_modelo.py` lo monta en Blockbench y `rock_gun_textura.py` pinta el `.png`.
- **Crece** de 0,4 a 1,2 bloques (`growTo: 3`, `growTicks: 6`), y la hitbox con él.
- **Estela `earth`** (nueva, al final del enum): los 10 trozos de terracota por tick del datapack y algo de polvo. Al chocar,
  polvo y cascotes. Los sonidos de piedra al salir y al chocar son nuestros: el datapack no tenía.
- **Sin cambiar, distinto del datapack:** cae en arco, dura 100 ticks y solo daña al chocar. Lo hará el chat principal.

**Falta en partida:** `tools/pruebas/djt270.json`.

## 2026-12-23 · DJT-280 — Water Severing Wave, un chorro de agua a presión

- **Modelo:** es Suidanha, un chorro recto y fino que sale de la boca (ficha 3.39 de la investigación), no la ola ni la
  esfera de la guía de arte. 23 piezas, 4,5 bloques de largo, con la espuma (`bola_*`) delante; hitbox 0,375.
- **Transparencia:** solo parte del borde celeste (`VEIL_ALPHA` en `agua.py`). Es el primer modelo que la usa.
- **Estela `water`:** `dolphin` como en el datapack, gotas y salpicadura al chocar, al tocar agua y al agotarse.
- `agua.py`: piezas para pintar agua animada, como `llamas.py` para el fuego.
- Sin cambiar aquí: velocidad, daño alrededor y duración, que vuelven a lo del datapack en otro ticket.

De lado, de frente y en diagonal se lee bien, y levanta polvo al chocar. En primera persona los trozos de la estela salían
muy oscuros y tapaban la roca. Aprobado por el usuario: 3 trozos por tick en vez de 10, por detrás de la roca, apartados de
ella y nunca a menos de 2,5 bloques de unos ojos, y 6 de polvo claro. El estallido no cambia. Falta verlo.

## 2026-12-23 · DJT-308 — Los cinco Cuerpos Parpadeantes, como en el datapack

Build y tests en verde. **Falta:** verlo en partida (`tools/pruebas/djt280.json`) y que el usuario apruebe la forma.

## 2026-12-23 · DJT-260 — El Rasengan, en la mano

Primer modelo de Viento y primero con texturas **translúcidas**. Bola de 0,5 bloques posada en la palma (antes, solo nubes).
Aspecto revisado por el investigador: azul medio sin contorno, punto blanco con resplandor cian, vetas finas en varias
direcciones y una corona de rayitas separada de la bola.

- **Capas:** corteza de fuera muy transparente, cara interior casi opaca, resplandor y núcleo. Las piezas van en el modelo
  de dentro a fuera, para que salgan bien aunque quien dibuje no ordene por distancia (Blockbench no lo hace).
- **Solo caras exteriores:** con transparencia, las caras tapadas de cubos solapados se verían. Por eso son 240 piezas de
  una cara y no una decena de cubos.
- No cambia cómo se juega: la embestida, el daño y el coste son los mismos.

**Falta en partida:** `tools/pruebas/djt260.json`.


## 2026-12-23 · DJT-290 — El Chidori tiene modelo

Primer modelo de Rayo, sin lámina: sale de la ficha 3.22 y de lo que contestó el investigador. El usuario aprobó el borrador.

- **Masa blanca que tapa la mano** (4 cubos cruzados, centrados 3 unidades detrás de la palma) y 6 planos de rayos por su
  centro. Rayos de 0,5 a 0,8 bloques desde el centro, más largos hacia el brazo. Blanco con borde celeste; nada de lila.
- **Los rayos saltan:** cada fotograma de la textura (16, de 128×128, 2 ticks) es un dibujo distinto. Basta un modelo; no
  hacen falta fotogramas de modelo. `spin` 0.
- `tools/modelos/rayos.py`: líneas quebradas y estrellas, para el resto de Rayo. `chidori_textura.py` pinta la textura y
  lleva las piezas que `montar.py` monta en Blockbench.
- Sustituye a las chispas de la mano (`vfxCount` 0). La embestida, el daño y el golpe no cambian.
- **No incluido:** la cinta de luz que en la serie deja al correr; el modelo es el mismo parado y corriendo.

**Visto en los dos loaders** (fotos): las capas salen en orden, de día, de noche y en primera persona. Retoque posterior, aún sin
ver en partida: la corona era del color del cielo claro y no se distinguía; ahora es más azul y más opaca.
**Conocido:** con el brazo quieto, la pierna atraviesa un lado de la bola (la palma queda a 2 píxeles de ella).

### DJT-290: en partida, en los dos loaders (2026-12-23)

Tanda del chat principal con `djt290.json`; fotos revisadas. Tapa la mano, la sigue al correr, brilla de noche y se apaga
solo y al golpear (la vaca pasa de 100 a 88). En primera persona ocupa la esquina derecha y deja libre la mira.

- **Con un objeto en la mano, asoma** por el centro de la masa. No es del modelo: habría que ocultar el objeto mientras dura
  el golpe, en el sistema compartido. Hecho en DJT-309.
- Algún rayo atraviesa el torso y se le ve la punta por la espalda. Se deja: acortarlos hacia el cuerpo estropea la estrella.

## 2026-12-23 · DJT-309 — Los modelos de la mano, sin la pierna ni el objeto de por medio

- `"vfxHandOffset": [fuera, delante]` (bloques) separa el modelo de la palma en tercera persona, en la mano que sea. Lo pidio
  Viento: la pierna atravesaba el Rasengan, y con el Big Ball se notaria mucho mas.
- Mientras un jutsu con modelo va en la mano, no se dibuja el objeto que sujeta: asomaba por el centro del Chidori. En
  primera persona se ve el brazo vacio. El objeto sigue en la mano; solo deja de verse.
- NeoForge estrena configuracion de mixins (`dojutsu-neoforge.mixins.json`): no hay evento que esconda solo el objeto.

### DJT-270: en partida, en los dos loaders (2026-12-23)

De lado, de frente y en diagonal se lee bien, y levanta polvo al chocar. En primera persona los trozos de la estela salían
muy oscuros y tapaban la roca. Aprobado por el usuario: 3 trozos por tick en vez de 10, por detrás de la roca, apartados de
ella y nunca a menos de 2,5 bloques de unos ojos, y 6 de polvo claro. El estallido no cambia. Falta verlo.

Build y tests en verde. Visto en los dos loaders y forma aprobada por el usuario.

**Retoque tras la primera tanda:** quien lanza apenas veía el chorro (vuela en su línea de mirada) y la salpicadura salía
verdosa y rosada, porque `dust` varía cada canal de color por su cuenta. Ahora hay un soplo de espuma a cada lado al
lanzar, más gotas alrededor de la estela y espuma blanca de verdad. La forma no cambia. **Falta:** verlo en partida.

## 2026-12-23 · DJT-259 — La Bala de llama de dragón es un dragón

Era una bola de púas (la forma del icono). Ahora es una serpiente de fuego de más de 3 bloques, con el borrador aprobado
por el usuario y la ficha 3.4 del investigador (Karyū Endan).

- **66 piezas:** cabeza estrecha de 0,8 bloques con la boca abierta, ojos blancos y perilla; cuerpo grueso en S; picos
  sueltos en el lomo; cola deshecha en lenguas. Sin cuernos ni bigotes, para no confundirla con el Golpe explosivo.
- **Primer jutsu con fotogramas de modelo:** 8 posiciones de la onda, 2 ticks cada una (overrides 13381 a 13387).
  `JutsuModelDataTest` acepta ahora los fotogramas de un jutsu real; los números huérfanos siguen fallando.
- `spin` 14 → 0 (daría vueltas de campana), sin estallido al salir y latido más suave. Hitbox (1,0), daño y coste, iguales.
- La cola y la ondulación son propuesta nuestra: no se ven en la única imagen de referencia.
- `fire_dragon_flame_bullet_piezas.py` monta y exporta los 8 fotogramas.

Tests en verde. **Falta en partida:** `tools/pruebas/djt259.json`.


## 2026-12-23 · DJT-270 — Rock Gun, un pedrusco que crece al volar

Primer modelo de Tierra. Aspecto según la ficha 3.27 de la investigación visual (*Iwadeppō*); forma y color aprobados por
el usuario sobre el borrador, con la espalda algo más clara. En el anime salen varias rocas; se deja una, como en el datapack.

- **Modelo:** `rock_gun.bbmodel`, 8 piezas; contorno de ocho lados y una losa inclinada. La luz va pintada por facetas,
  porque en vuelo no hay sombreado. `rock_gun_modelo.py` lo monta en Blockbench y `rock_gun_textura.py` pinta el `.png`.
- **Crece** de 0,4 a 1,2 bloques (`growTo: 3`, `growTicks: 6`), y la hitbox con él.
- **Estela `earth`** (nueva, al final del enum): los 10 trozos de terracota por tick del datapack y algo de polvo. Al chocar,
  polvo y cascotes. Los sonidos de piedra al salir y al chocar son nuestros: el datapack no tenía.
- **Sin cambiar, distinto del datapack:** cae en arco, dura 100 ticks y solo daña al chocar. Lo hará el chat principal.

**Falta en partida:** `tools/pruebas/djt270.json`.

### DJT-270: en partida, en los dos loaders (2026-12-23)

De lado, de frente y en diagonal se lee bien, y levanta polvo al chocar. En primera persona los trozos de la estela salían
muy oscuros y tapaban la roca. Aprobado por el usuario: 3 trozos por tick en vez de 10, por detrás de la roca, apartados de
ella y nunca a menos de 2,5 bloques de unos ojos, y 6 de polvo claro. El estallido no cambia. Falta verlo.

## 2026-12-23 · DJT-308 — Los cinco Cuerpos Parpadeantes, como en el datapack

- Saltan de 5 a 60 bloques (antes 3-10) y esperan 30 s (antes 5). La espera es **una sola para los cinco**, como
  `d.rng_tp_cd`: `"cooldownGroup"` en `effectParams`, valido para cualquier tecnica.
- **El de rayo ya no invoca un rayo** (decision del usuario: el del cielo es del Kirin). Chispas y un chasquido hasta que
  llegue su modelo (DJT-294).
- Con saltos tan largos, el destino se comprueba mejor: nunca sobre agua, lava, fuego o el vacio, ni fuera del borde del
  mundo; y en el Nether se busca hueco a la altura de quien salta, no en el tejado de piedra base.

## 2026-12-23 · DJT-309 — Los modelos de la mano, sin la pierna ni el objeto de por medio

- `"vfxHandOffset": [fuera, delante]` (bloques) separa el modelo de la palma en tercera persona, en la mano que sea. Lo pidio
  Viento: la pierna atravesaba el Rasengan, y con el Big Ball se notaria mucho mas.
- Mientras un jutsu con modelo va en la mano, no se dibuja el objeto que sujeta: asomaba por el centro del Chidori. En
  primera persona se ve el brazo vacio. El objeto sigue en la mano; solo deja de verse.
- NeoForge estrena configuracion de mixins (`dojutsu-neoforge.mixins.json`): no hay evento que esconda solo el objeto.

### DJT-308, arreglo tras la prueba del usuario

- Quien se teletransportaba no veia el efecto. Las particulas iban sin `force` y el cliente tira las que nacen a mas de 32
  bloques de su camara, que al llegar de un salto largo aun esta en el origen. El datapack usaba `force`; ahora tambien.
- Al llegar, quien salta ve un corro de particulas a su alrededor en vez de unas pocas a los pies.


## 2026-12-23 · DJT-280 — Water Severing Wave, un chorro de agua a presión

- **Modelo:** es Suidanha, un chorro recto y fino que sale de la boca (ficha 3.39 de la investigación), no la ola ni la
  esfera de la guía de arte. 23 piezas, 4,5 bloques de largo, con la espuma (`bola_*`) delante; hitbox 0,375.
- **Transparencia:** solo parte del borde celeste (`VEIL_ALPHA` en `agua.py`). Es el primer modelo que la usa.
- **Estela `water`:** `dolphin` como en el datapack, gotas y salpicadura al chocar, al tocar agua y al agotarse.
- `agua.py`: piezas para pintar agua animada, como `llamas.py` para el fuego.
- Sin cambiar aquí: velocidad, daño alrededor y duración, que vuelven a lo del datapack en otro ticket.

Build y tests en verde. Visto en los dos loaders y forma aprobada por el usuario.

**Retoque tras la primera tanda:** quien lanza apenas veía el chorro (vuela en su línea de mirada) y la salpicadura salía
verdosa y rosada, porque `dust` varía cada canal de color por su cuenta. Ahora hay un soplo de espuma a cada lado al
lanzar, más gotas alrededor de la estela y espuma blanca de verdad. La forma no cambia. Visto en los dos loaders (e75a298); falta la prueba del usuario.


### DJT-259: en partida, en los dos loaders (2026-12-23), sin cerrar

Fotos revisadas. Los fotogramas de modelo funcionan: la curva del cuerpo cambia en los ticks 6, 8 y 10. Cabeza por delante,
sin cuadros ni modelos de otra técnica. **Límite:** en primera persona se ve justo por detrás y parece una llama con picos,
no un dragón. Falta que lo pruebe el usuario.

### DJT-309 y DJT-308, segunda vuelta

- `"vfxArmPitch": <grados>` deja quieto el brazo que lleva el modelo mientras dura, en tercera persona (0 colgando, 90 al
  frente, 180 en alto). Lo pide el Big Ball Rasengan: el usuario eligio el brazo en alto.
- `"arrivalDensity"`: cuantas particulas ve quien llega de un teletransporte. El de viento baja de 6 a 1 por punto.

## 2026-12-23 · DJT-260 — El Rasengan, en la mano

Primer modelo de Viento y primero con texturas **translúcidas**. Bola de 0,5 bloques posada en la palma (antes, solo nubes).
Aspecto revisado por el investigador: azul medio sin contorno, punto blanco con resplandor cian, vetas finas en varias
direcciones y una corona de rayitas separada de la bola.

- **Capas:** corteza de fuera muy transparente, cara interior casi opaca, resplandor y núcleo. Las piezas van en el modelo
  de dentro a fuera, para que salgan bien aunque quien dibuje no ordene por distancia (Blockbench no lo hace).
- **Solo caras exteriores:** con transparencia, las caras tapadas de cubos solapados se verían. Por eso son 240 piezas de
  una cara y no una decena de cubos.
- No cambia cómo se juega: la embestida, el daño y el coste son los mismos.

**Visto en los dos loaders** (fotos): las capas salen en orden, de día, de noche y en primera persona. Retoque posterior,
también visto: la corona era del color del cielo claro y no se distinguía; ahora es más azul y más opaca.
La pierna atravesaba un lado de la bola: se separa con `"vfxHandOffset": [0.16, 0.0]` (DJT-309), visto en los dos loaders.

### DJT-309 y DJT-308, segunda vuelta

- `"vfxArmPitch": <grados>` deja quieto el brazo que lleva el modelo mientras dura, en tercera persona (0 colgando, 90 al
  frente, 180 en alto). Lo pide el Big Ball Rasengan: el usuario eligio el brazo en alto.
- `"arrivalDensity"`: cuantas particulas ve quien llega de un teletransporte. El de viento baja de 6 a 1 por punto.




El usuario la probó en el juego y la aprueba, también tal como se ve al lanzarla: no se añade balanceo lateral.
### DJT-270: Rock Gun, más grande (2026-12-23)

En primera persona se alejaba al mismo ritmo que crecía y siempre parecía pequeña. Aprobado por el usuario: de 0,6 a 1,8
bloques (antes, de 0,4 a 1,2). Solo cambian la escala del modelo y la hitbox. El vuelo recto lo pone el chat principal.

## 2026-12-23 · DJT-310 — Rock Gun vuela recta

- A 1,2 bloques por tick y sin gravedad, como `rock_gun/move.mcfunction` (doce pasos de 0,1). Antes caia en arco y, al
  crecer hasta 1,8 bloques, tocaba el suelo enseguida.
- Pendiente, del datapack: duracion segun la afinidad y dano a todos a 5 bloques en cada tick.


## 2026-12-23 · DJT-291 — El Raikiri tiene modelo

Aprobado por el usuario sobre el borrador. Sale de la ficha 3.23 y de las respuestas del investigador.

- **Núcleo algo menor que el del Chidori y rayos de hasta 1,6 bloques**, con ramas: a los lados y hacia atrás, en arco hasta
  el suelo, como un paraguas. Hacia delante solo hay cortos, para no tapar la mira. Blanco con borde `#60A8F0`.
- **Puntas lilas:** una o dos a la vez, guiño al icono. En la serie son arcos enteros y lejos de la mano.
- En la serie el largo no separa siempre las dos técnicas: aquí es una elección para distinguirlas.
- **Modelo a mitad de tamaño** con `vfxModelScale` 2: los rayos no cabían en [-16, 32]. Textura de 256×256, 16 dibujos.
- `rayos.py` gana `arch` y `fan` (rayos que caen y se ramifican).
- **No incluido:** el anillo de luz a los pies al cargar; se decide cuando el usuario lo vea en el juego.

Tests en verde. **Falta en partida:** `tools/pruebas/djt291.json`.

## 2026-12-23 · DJT-261 — El Big Ball Rasengan, con el brazo en alto

Bola de 1,5 bloques, celeste clara con el azul solo en el canto, centro blanco de casi media bola y rayas rectas como
destellos. Corregido por el investigador sobre un borrador (ficha 3.15) y aprobado por el usuario.

- **Postura elegida por el usuario:** brazo en alto y la bola encima de la palma. Usa `"vfxArmPitch": 163` (DJT-309); sin
  él, la bola sale colgando del brazo y se mete en el suelo.
- **Canto azul sin contorno pintado:** una esfera celeste algo menor, solo con caras interiores, tapa el azul salvo en el
  borde. Se ve igual desde cualquier lado.
- **Rayas:** cada una es una pieza girada (a 22,5 grados); dibujadas en un plano salían en zigzag.
- No cambia cómo se juega. Con techo bajo, la bola lo atraviesa a la vista.

**Falta en partida:** `tools/pruebas/djt261.json`.

### DJT-291: en partida, en los dos loaders (2026-12-23)

Tanda del chat principal; fotos revisadas. El abanico cae al suelo por los lados y por detrás, los rayos que cruzan la pierna
no quedan raros (sin `vfxHandOffset`), la mira queda libre y se apaga solo y al golpear. En Fabric la escena de noche salió
de día: el cambio de hora va ahora en una escena previa. **Probado y aprobado por el usuario, sin anillo. Cerrado.**


### DJT-270: el chapoteo de Rock Gun (2026-12-23)

En las fotos de DJT-310 la roca sí cae al agua, pero las gotas azules no se distinguían. Más gotas y espuma blanca. Falta
verlo en partida (`roca_agua`).

### DJT-259 cerrado (2026-12-23)

El usuario la probó en el juego y la aprueba, también tal como se ve al lanzarla: no se añade balanceo lateral.


## 2026-12-23 · DJT-271 — Earth Instantaneous Body, una corona de terrones

Segundo modelo de Tierra. El anime no tiene versión de tierra de esta técnica: es la propuesta de la ficha 3.29, corregida
con el investigador (*Hiding Like a Mole* como guía) y aprobada por el usuario sobre el segundo borrador.

- **Modelo:** 4 losas inclinadas hacia fuera, 4 terrones, tierra removida y 8 trozos sueltos, todos desiguales. El centro
  queda libre para quien salta. El suelo está en la y = 8 del modelo: `vfxModelOffsetY` 0.
- **Cuatro fotogramas** de 4 ticks (brota, arriba, se abre, se hunde): 3309 y 13091 a 13093. Sin giro ni latido.
- Siguen las partículas y el sonido del datapack. **Sin polvo**, decisión del usuario: se verá en partida.

## 2026-12-23 · DJT-292 — Lightning Bolt tiene chispas

Aprobado por el usuario sobre el borrador. Sin equivalente claro en la serie (ficha 3.18): es el golpe más débil y debe
parecerlo.

- **Sin núcleo:** 9 planos de 0,8 bloques, cuatro alrededor de la mano, uno en la punta de los dedos y cuatro que salen de
  ella, con una chispa corta cada uno. En cada fotograma una de cada cinco no se pinta, y por eso parpadean.
- Blanco y celeste, como el Chidori; descartado el crema del icono. `vfxModelScale` 1,25. Sin latido.
- El rayo del cielo (`skyBolts`) y el daño no cambian.

Tests en verde. **Falta en partida:** `tools/pruebas/djt292.json`, que no prueba el golpe: hay que dar a mano.

lanzar, más gotas alrededor de la estela y espuma blanca de verdad. La forma no cambia. Visto en los dos loaders y **aprobado por el usuario en partida (2026-12-23)**. Cerrado.

## 2026-12-23 · DJT-281 — Rising Water Slicer, una hoja de picos de agua

- **Modelo:** Mizu Kamikiri (ficha 3.38 de la investigación): cresta de picos en abanico, altos y casi rectos detrás y
  tumbados delante. 18 piezas recortadas. El usuario eligió el color celeste; el anime es más blanco, pero se leía como hielo.
- **Velocidad 0,36**, la del datapack (antes 1,2). Nace de 1,3 bloques de alto y llega a unos 3 (`growTo` 2,3 en 20 ticks). La
  hitbox crece igual, de 0,6 a 1,38.
- **Distinto del datapack:** `followGround`. Allí exigía estar en el suelo, pero iba hacia donde se miraba. Si al usuario no le
  gusta, se quita.
- Usa la estela `water` de DJT-280. Daño alrededor y duración por afinidad van en otro ticket.

Build y tests en verde. **Falta:** verlo en partida (`tools/pruebas/djt281.json`).




Tests en verde. **Falta en partida:** `tools/pruebas/djt293.json`; el golpe y la lentitud, a mano.

### DJT-292 y DJT-293: en partida, en los dos loaders (2026-12-23)

Fotos revisadas. Lightning Bolt: siempre hay alguna chispa, también de espaldas. Drilling Hand: se lee como bola de púas,
separada de la pierna, y en primera persona deja libre la mira pero llena la esquina inferior derecha. **Sin comprobar:** los
dos golpes, la lentitud, el apagado y la noche de Drilling Hand.

### DJT-270: Rock Gun, más grande (2026-12-23)

En primera persona se alejaba al mismo ritmo que crecía y siempre parecía pequeña. Aprobado por el usuario: de 0,6 a 1,8
bloques (antes, de 0,4 a 1,2). Solo cambian la escala del modelo y la hitbox. El vuelo recto lo pone el chat principal.

## 2026-12-23 · DJT-310 — Rock Gun vuela recta

- A 1,2 bloques por tick y sin gravedad, como `rock_gun/move.mcfunction` (doce pasos de 0,1). Antes caia en arco y, al
  crecer hasta 1,8 bloques, tocaba el suelo enseguida.
- Pendiente, del datapack: duracion segun la afinidad y dano a todos a 5 bloques en cada tick.

### DJT-270: el chapoteo de Rock Gun (2026-12-23)

En las fotos de DJT-310 la roca sí cae al agua, pero las gotas azules no se distinguían. Más gotas y espuma blanca. Falta
verlo en partida (`roca_agua`).

## 2026-12-23 · DJT-271 — Earth Instantaneous Body, una corona de terrones

Segundo modelo de Tierra. El anime no tiene versión de tierra de esta técnica: es la propuesta de la ficha 3.29, corregida
con el investigador (*Hiding Like a Mole* como guía) y aprobada por el usuario sobre el segundo borrador.

- **Modelo:** 4 losas inclinadas hacia fuera, 4 terrones, tierra removida y 8 trozos sueltos, todos desiguales. El centro
  queda libre para quien salta. El suelo está en la y = 8 del modelo: `vfxModelOffsetY` 0.
- **Cuatro fotogramas** de 4 ticks (brota, arriba, se abre, se hunde): 3309 y 13091 a 13093. Sin giro ni latido.
- Siguen las partículas y el sonido del datapack. **Sin polvo**, decisión del usuario: se verá en partida.

### DJT-310, segunda vuelta: el disparo de Rock Gun (2026-12-23)

El usuario lo probo: "se siente raro al disparar". La roca tardaba 0,2 s en verse y no alcanzaba su tamano hasta los 12
ticks, a unos 14 bloques: crecia al ritmo al que se alejaba y parecia parada en el aire.

- **`growDelay`** (def. 6): a que edad empieza a crecer un proyectil. Rock Gun usa 2 con `growTicks` 2 y `overshoot` 0.1:
  tamano completo a unos 5 bloques, y desde ahi se la ve alejarse.
- **Salida:** corona de cascotes y polvo donde se forma, y un golpe grave debajo de la piedra rota.


### DJT-309 y DJT-308, segunda vuelta

- `"vfxArmPitch": <grados>` deja quieto el brazo que lleva el modelo mientras dura, en tercera persona (0 colgando, 90 al
  frente, 180 en alto). Lo pide el Big Ball Rasengan: el usuario eligio el brazo en alto.
- `"arrivalDensity"`: cuantas particulas ve quien llega de un teletransporte. El de viento baja de 6 a 1 por punto.

**Cerrado:** visto en los dos loaders y aprobado por el usuario en partida, sin cambios.

## 2026-12-23 · DJT-311 — Los modelos salen sobre la victima

Lo piden Earth Dragon Blast (DJT-272) y Water Prison (DJT-283), aprobados por el usuario. Sin arte: solo el sitio donde ira.

- **`"vfxOn": "targets"`** (familia area): un modelo a los pies de cada victima, mirando hacia donde mira quien lanza y a la
  medida de su cuerpo (`VfxService.fitScale`, entre 1 y 3). La victima no lo ve en primera persona.
- **`damageDelayTicks`** (familia area): el dano llega con la mordida del modelo, no al lanzar.
- **`vfxGrow: false`**: el modelo no se forma ni se encoge solo, para los que ya lo hacen con sus fotogramas.
- **`vfxIntroFrames`**: los primeros N fotogramas salen una vez al aparecer y, del reves, al acabar; entre medias se repiten
  los demas.
- **`closeTicks`** (familia prision): lo que tarda en cerrarse. Hasta entonces solo se ve el modelo y la victima no anda;
  despues salen los bloques. Si se teletransporta fuera antes, se libra. Water Prison usa 20.
- **Earth Dragon Blast** deja de ser un proyectil y vuelve a lo del datapack: a todos los que haya a 10 bloques, con 1 s de
  lentitud 255. Sin nadie cerca no se lanza ni cobra. Conserva el dano del port (11).
- **Diferencia:** no se porta su `jump_boost 128`. En las versiones viejas impedia saltar; en 1.21 haria lo contrario.

Comprobado en los dos loaders con modelos prestados (`tools/pruebas/djt311.json`): el golem pasa de 100 a 89 entre los ticks
5 y 13, y la jaula se levanta al segundo y se retira. Tickets del hub: DJT-310..319.

## 2026-12-23 · DJT-313 — Un proyectil que crece ya no atraviesa a su objetivo

Lo encontro el chat de Agua: la vaca de `choque_vaca` no recibia dano. Al crecer entre un tick y el siguiente, el centro del
proyectil quedaba ya dentro de la caja del objetivo, y `AABB.clip` solo cuenta los tramos que entran. `RaycastHelper` cuenta
ahora tambien a quien ya esta dentro. Afectaba a todos los que declaran `growTo`.

Build y tests en verde. Visto en los dos loaders: suelo, escalón, muro, agua y noche, bien. Dos cosas salieron de ahí:

## 2026-12-23 · DJT-272 — Earth Dragon Blast, unas fauces de barro

- **Espuma al lanzar:** quedaba flotando a la altura de los ojos, lejos de la hoja. Los jutsus de agua a ras de suelo ya no la
  sueltan. Falta volver a verlo en partida.
- **Sin arreglar aquí (código compartido):** la hoja atravesó a una vaca sin darle. Al crecer entre dos ticks, su centro puede
  quedar ya dentro de la caja engordada del objetivo, y `AABB.clip` solo cuenta el rayo que entra desde fuera. Pasa en un 4,5 %
  de las distancias entre 3 y 10 bloques (cálculo, no partida). El arreglo va en `RaycastHelper`.



- **Modelo:** la cabeza mira hacia arriba con la víctima en medio; el cráneo queda del lado de quien lanza. Unos 2,6 bloques
  de alto: el suelo está en la y = -10 y `display.ground` lo sube 18, así que `vfxModelOffsetY` es 0.
- **Diez fotogramas** de 2 ticks: 3308 y 13081 a 13089. Muerde en el quinto (tick 8, el de `damageDelayTicks`). El modelo sale
  y se hunde él solo: `vfxGrow` false.
- **Luz pintada** hacia -Z, para que la cara, que es lo que ve quien lanza, no quede en sombra.
- **Partículas:** polvo (`dust_plume`) en vez de las estrellitas `crit` de la afinidad.
- **Sonido:** el de los `evoker_fangs` del datapack, en cada víctima y al morder (DJT-315).
## 2026-12-23 · DJT-280 — Water Severing Wave, un chorro de agua a presión

- **Modelo:** es Suidanha, un chorro recto y fino que sale de la boca (ficha 3.39 de la investigación), no la ola ni la
  esfera de la guía de arte. 23 piezas, 4,5 bloques de largo, con la espuma (`bola_*`) delante; hitbox 0,375.
- **Transparencia:** solo parte del borde celeste (`VEIL_ALPHA` en `agua.py`). Es el primer modelo que la usa.
- **Estela `water`:** `dolphin` como en el datapack, gotas y salpicadura al chocar, al tocar agua y al agotarse.
- `agua.py`: piezas para pintar agua animada, como `llamas.py` para el fuego.
- Sin cambiar aquí: velocidad, daño alrededor y duración, que vuelven a lo del datapack en otro ticket.

Build y tests en verde. Visto en los dos loaders y forma aprobada por el usuario.

**Retoque tras la primera tanda:** quien lanza apenas veía el chorro (vuela en su línea de mirada) y la salpicadura salía
verdosa y rosada, porque `dust` varía cada canal de color por su cuenta. Ahora hay un soplo de espuma a cada lado al
lanzar, más gotas alrededor de la estela y espuma blanca de verdad. La forma no cambia. Visto en los dos loaders y **aprobado por el usuario en partida (2026-12-23)**. Cerrado.

## 2026-12-23 · DJT-281 — Rising Water Slicer, una hoja de picos de agua

- **Modelo:** Mizu Kamikiri (ficha 3.38 de la investigación): cresta de picos en abanico, altos y casi rectos detrás y
  tumbados delante. 18 piezas recortadas. El usuario eligió el color celeste; el anime es más blanco, pero se leía como hielo.
- **Velocidad 0,36**, la del datapack (antes 1,2). Nace de 1,3 bloques de alto y llega a unos 3 (`growTo` 2,3 en 20 ticks). La
  hitbox crece igual, de 0,6 a 1,38.
- **Distinto del datapack:** `followGround`. Allí exigía estar en el suelo, pero iba hacia donde se miraba. Si al usuario no le
  gusta, se quita.
- Usa la estela `water` de DJT-280. Daño alrededor y duración por afinidad van en otro ticket.

Build y tests en verde. Visto en los dos loaders: suelo, escalón, muro, agua y noche, bien. Dos cosas salieron de ahí:

- **Espuma al lanzar:** quedaba flotando a la altura de los ojos, lejos de la hoja. Los jutsus de agua a ras de suelo ya no la
  sueltan.
- **Vaca atravesada sin daño:** al crecer entre dos ticks, el centro de la hoja podía quedar ya dentro de la caja engordada del
  objetivo, y `AABB.clip` solo cuenta el rayo que entra desde fuera. Arreglado en `RaycastHelper` (DJT-313).

Repetido en los dos loaders: sin nubes al lanzar, y la vaca pasa de 10 a 2 de vida. **Aprobado por el usuario en partida.** Cerrado.




## 2026-12-23 · DJT-312 — Disco, estela de viento y modelo de impacto

Codigo compartido para el Rasenshuriken (DJT-262), aprobado por el usuario.

- **`animation.axis: "y"` y `animation.tilt`** (`ProjectileSpin`): el proyectil gira tumbado, con el borde de delante
  levantado esos grados. La inclinacion va por fuera del giro. `spin` negativo = horario visto desde arriba.
- **`trail: "wind"`**: copos blancos desde el borde del disco, con los sonidos de la carga de viento.
- **`impactModel3d`, `impactScale`, `impactLifetimeTicks`, `impactAnimation`** (`ImpactModel`): un modelo donde choca, apoyado en
  el suelo si lo hay a menos de 2,5 bloques. Usa el numero del segundo fotograma, asi que no admite `frames` mayor que 1. Al
  encogerse suelta un estallido blanco. **Solo se ve: no hace dano.**
- Los modelos puestos en el mundo se ven hasta 160 bloques; antes dejaban de dibujarse a unas decenas.
- base-modelos incluye desde ahora arte-tierra y arte-agua: comparten el enum de estelas y chocaban en cada union.

Visto en los dos loaders con modelos prestados (`tools/pruebas/djt312.json`); el cambio de polvo a copos, sin ver aun.

## 2026-12-23 · DJT-314 — Un teletransporte puede llegar distinto de como se va

`arrivalFrames: N`: la llegada usa N fotogramas propios, numerados detras de los de la salida y con su ritmo (Fire Transport,
DJT-320). Entre los dos, 10 como mucho. Sin declararlo no cambia nada. Falta verlo en partida con el modelo de fuego.

### DJT-292: en partida, y una chispa por lado (2026-12-23)

Vista en los dos loaders: salen en la mano, no tapan la mira y se apagan solas. De espaldas había momentos sin ninguna: la
chispa de ese lado estaba en blanco. Las cuatro que rodean la mano ya no faltan nunca; solo parpadean las de los dedos.
Mismo tamaño. Aprobado por el usuario; falta ver el arreglo en partida y probar el golpe a mano.

## 2026-12-23 · DJT-293 — Drilling Hand tiene modelo, y frena como en el datapack

Aprobado por el usuario sobre el borrador. Ficha 3.25: a pesar del nombre, no hay taladro.

- **Bola casi blanca de unos 0,9 bloques** alrededor del puño (4 cubos cruzados), púas finas de punta azul y rayos gruesos
  hacia arriba y a los lados. Unos 2 bloques en total. En la serie el puño se transparenta; aquí la bola es opaca.
- A mitad de tamaño con `vfxModelScale` 2, y separada de la pierna con `vfxHandOffset` [0,15, 0,1].
- **Recuperado del datapack** (`hit_effects`): lentitud X de 1 segundo al golpeado. El port la había perdido.

Tests en verde. **Falta en partida:** `tools/pruebas/djt293.json`; el golpe y la lentitud, a mano.

## 2026-12-23 · DJT-272 — Earth Dragon Blast, unas fauces de barro

Tercer modelo de Tierra, según la ficha 3.31. Muerde desde el suelo, como los colmillos del datapack, y no escupe barro como
en el anime. Borrador aprobado por el usuario: tamaño, cuernos y dientes claros.

- **Modelo:** la cabeza mira hacia arriba con la víctima en medio; el cráneo queda del lado de quien lanza. Unos 2,6 bloques
  de alto: el suelo está en la y = -10 y `display.ground` lo sube 18, así que `vfxModelOffsetY` es 0.
- **Diez fotogramas** de 2 ticks: 3308 y 13081 a 13089. Muerde en el quinto (tick 8, el de `damageDelayTicks`). El modelo sale
  y se hunde él solo: `vfxGrow` false.
- **Luz pintada** hacia -Z, para que la cara, que es lo que ve quien lanza, no quede en sombra.
- **Partículas:** polvo (`dust_plume`) en vez de las estrellitas `crit` de la afinidad.

## 2026-12-23 · DJT-262 — El Rasenshuriken, un disco de viento y su cúpula

Disco de 3 bloques que gira tumbado, con cuatro aspas en relieve (rehechas en DJT-346) y la bola del Rasengan, más clara,
en el centro. Al chocar abre una cúpula blanca de 6 bloques de radio. Borrador corregido por el investigador (ficha 3.17) y
aprobado por el usuario, que eligió el radio.

- **Aspas:** eran un dibujo del resource pack original; desde DJT-346 son propias. Entre ellas, un disco de aire casi transparente.
- **Movimiento** (DJT-312): `axis: "y"`, `tilt: 15`, `spin: -28`. No 45 ni 90 por tick: con cuatro aspas parecería quieto.
- **Cúpula:** modelo 14531 (el del segundo fotograma del disco), 516 piezas de una cara. Los trazos se calculan sobre los
  bloques del modelo y no sobre una esfera lisa, que los rompía en cada escalón; nunca se cruzan, o parecen grietas en hielo.
- **`display.ground` del disco a 1,001:** Blockbench omite la escala si es 1, y `Jutsu3dFitTest` necesita el bloque.
- El daño, la velocidad y el radio de explosión no cambian. En vuelo golpea la bola (0,45 bloques), no las aspas.

- **Estela:** nace en las puntas de las aspas con `"trailRadius": 1.4` (DJT-315).

Visto en los dos loaders y aprobado por el usuario en partida, con un cambio ya hecho: la cúpula se aclara **solo por
dentro** (opacidad del 89 % al 44 %), porque quien quedaba dentro lo veía todo blanco.
**Cerrado:** los dos retoques vistos en los dos loaders, el giro medido en fotos (horario, puntas atrasadas) y la cúpula por
dentro aprobada por el usuario en partida.

## 2026-12-23 · DJT-315 — Tres ajustes que pidieron los modelos

- **`trailRadius`** (proyectil, bloques): de donde nace la estela cuando el modelo es mas ancho que la caja con la que golpea
  (las aspas del Rasenshuriken). Sin el, medio `hitboxSize`, como antes.
- **`sound` en la familia de area:** con `vfxOn: "targets"` suena en cada victima a la vez que el dano; si no, una vez en quien
  lanza. Earth Dragon Blast era mudo: el datapack invocaba `evoker_fangs`, que suenan solos al morder.
- Un modelo puesto en el mundo se queda en su ultimo fotograma si vive un tick de mas; antes volvia al primero.


## 2026-12-23 · DJT-320 — Fire Transport, un remolino de fuego

Último modelo de Fuego. En Naruto no hay teletransporte de fuego: la propuesta (ficha 3.3 del investigador) junta el remolino
de la técnica de huida y la columna que se estrecha hasta un hilo. Borrador y dos finales aprobados por el usuario.

- **Modelo:** dos cintas de llamas en espiral, núcleo y llamas al pie; hasta 2,5 bloques de alto. Los pies están en la
  y = -12 del modelo: `vfxModelOffsetY` 1.25.
- **Diez fotogramas** de 3 ticks: 0 a 4 al irse (3315 y 13151 a 13154: brota, envuelve, se estrecha, hilo) y 5 a 9 al llegar
  (13155 a 13159: se abre y se rompe en llamas sueltas), con `arrivalFrames` (DJT-314).
- `vfxGrow` false: ya se abre y se cierra con sus fotogramas. Humo, sonido, coste, enfriamiento y alcance, iguales.
- `fire_transport_piezas.py` monta y exporta las diez posturas; el `.bbmodel` guarda la 0.

**Falta en partida:** `tools/pruebas/djt320.json`.

## 2026-12-23 · DJT-282 — Water Instantaneous Body, una columna de agua que se desploma

- **Modelo:** no hay imagen de esta técnica en el anime. La columna es propuesta del investigador (ficha 3.36) y la corona de
  gotas redondas sale de la guía de arte. Borrador aprobado por el usuario sin cambios.
- **Cinco fotogramas** de 4 ticks: columna, desplome, corona, corona baja y charco con ondas (3311 y 13111 a 13114). El suelo
  es la y = 8 del modelo: `vfxModelOffsetY` 0. Sin giro ni latido.
- `agua.py`: `drops` (coronas de gotas) y `puddle` (charcos vistos desde arriba), que también usará Water Prison.
- Siguen el sonido y las partículas de siempre.

Build y tests en verde. **Falta:** verlo en partida (`tools/pruebas/djt282.json`).

### DJT-292 y DJT-293: en partida, en los dos loaders (2026-12-23)

Fotos revisadas. Lightning Bolt: siempre hay alguna chispa, también de espaldas. Drilling Hand: se lee como bola de púas,
separada de la pierna, y en primera persona deja libre la mira pero llena la esquina inferior derecha. **Sin comprobar:** los
dos golpes, la lentitud, el apagado y la noche de Drilling Hand.

## 2026-12-23 · DJT-315 — Tres ajustes que pidieron los modelos

- **`trailRadius`** (proyectil, bloques): de donde nace la estela cuando el modelo es mas ancho que la caja con la que golpea
  (las aspas del Rasenshuriken). Sin el, medio `hitboxSize`, como antes.
- **`sound` en la familia de area:** con `vfxOn: "targets"` suena en cada victima a la vez que el dano; si no, una vez en quien
  lanza. Earth Dragon Blast era mudo: el datapack invocaba `evoker_fangs`, que suenan solos al morder.
- Un modelo puesto en el mundo se queda en su ultimo fotograma si vive un tick de mas; antes volvia al primero.

## 2026-12-23 · DJT-270, DJT-271 y DJT-272 — Aprobados por el usuario en partida

Rock Gun, Earth Instantaneous Body y Earth Dragon Blast. Cerrados.

## 2026-12-23 · DJT-274 — Earth Prison, losas que se cierran

La caja de granito del datapack aparecía de golpe. Ahora se cierra en 0,9 s, con la idea de la ficha 3.26. Propuesta y borrador
aprobados por el usuario. No cambia a quién encierra ni que la caja se queda hasta que alguien la rompa.

- **Modelo:** grietas, ocho losas inclinadas hacia fuera y dos que caen como una tapa. El último fotograma es la misma caja de
  3 x 4 x 3, agrandada 0,006 bloques para tapar los de verdad cuando salen.
- **`vfxModelScale` 1.5:** a escala 1 un modelo no pasa de 3 bloques. El suelo está en la y = -12.
- **Granito propio** en cuatro luces, las que Minecraft da a cada cara: el modelo va sin sombreado y los bloques no.
- **Diez fotogramas** de 2 ticks: 3306 y 13061 a 13069. `closeTicks` 18 y modelo de 20: los bloques salen detrás de él.
- **Sonido y polvo:** temblor (`jutsu.earth` grave) al lanzar; al cerrarse, el golpe pesado de la maza y 100 cascotes (DJT-316).

### DJT-292 y DJT-293: estado (2026-12-23)

- **DJT-293 cerrado:** el usuario probó Drilling Hand en partida y aprueba el modelo con su tamaño actual.
- **DJT-292 sigue abierto:** el rayo del cielo de Lightning Bolt al golpear se queda como en el datapack mientras el usuario
  lo piensa.

## 2026-12-23 · DJT-316 — La prision suena y levanta polvo al cerrarse

`"close": { "sound", "soundVolume", "soundPitch", "soundRange", "dust" }` en la familia prision, opcional: pasa en el instante en
que aparece la caja (`closeTicks`). `dust` es cuantos trozos del bloque de la pared saltan a ras de suelo, por fuera. Lo pidio
Earth Prison (DJT-274).

Si el modelo lleva `vfxIntroFrames`, dura `closeTicks` mas que la caja: se deshace cuando los bloques ya no estan (Water Prison,
DJT-283). La victima sigue encerrada los mismos `durationTicks`. Esto ultimo, sin ver en partida: falta el modelo.




## 2026-12-23 · DJT-282 — Water Instantaneous Body, una columna de agua que se desploma

- **Modelo:** no hay imagen de esta técnica en el anime. La columna es propuesta del investigador (ficha 3.36) y la corona de
  gotas redondas sale de la guía de arte. Borrador aprobado por el usuario sin cambios.
- **Cinco fotogramas** de 4 ticks: columna, desplome, corona, corona baja y charco con ondas (3311 y 13111 a 13114). El suelo
  es la y = 8 del modelo: `vfxModelOffsetY` 0. Sin giro ni latido.
- `agua.py`: `drops` (coronas de gotas) y `puddle` (charcos vistos desde arriba), que también usará Water Prison.
- Siguen el sonido y las partículas de siempre.

Build y tests en verde. Visto en los dos loaders y **aprobado por el usuario en partida**, con un cambio: el charco final se
encogía nada más salir y no se veía. Ahora dura 4 ticks más: un sexto fotograma (13115) que repite el modelo del charco.
También visto y aprobado. Cerrado.

## 2026-12-23 · DJT-283 — Water Prison, el agua sube y se cierra en una esfera

- **Modelo:** charco, lenguas torcidas que suben y se cierran, y esfera de 5 bloques con la espiral blanca (ficha 3.33 y propuesta
  del investigador). Borrador aprobado por el usuario. Al acabar, los mismos fotogramas del revés.
- **Seis fotogramas:** cinco de cierre (20 ticks, `vfxIntroFrames` 5) y la esfera (3310 y 13101 a 13105). La espiral gira con la
  textura animada, sin gastar fotogramas.
- **La esfera es de cubos de medio bloque** y solo lleva las caras de fuera: con las de dentro, el agua se vería doble. La textura
  se pinta según el punto de la esfera donde cae cada píxel, para que los dibujos sigan de una cara a otra. La textura
  translúcida deja ver a la víctima.
- `vfxModelOffsetY` 2,5: el centro del modelo es el de la esfera, y así cabe entera.
- `tools/modelos/fotogramas.py`: escribir y montar los fotogramas que comparten textura; lo usa también DJT-282.
- **Sonidos** (propuesta del investigador; el datapack no tenía ninguno): chapoteo suave al salir el charco y fuerte al cerrarse
  (`close`, DJT-316).
- Los bloques se quitan cuando la esfera empieza a abrirse (DJT-316): si acabaran a la vez, el cubo de agua quedaría a la vista.

Build y tests en verde. **Falta:** verlo en partida (`tools/pruebas/djt283.json`).

### DJT-320: en partida, en los dos loaders (2026-12-23), sin cerrar

Fotos revisadas. Salida: brota, envuelve, se estrecha y acaba en hilo (el hilo, visto en Fabric; en NeoForge la foto cayó un
poco antes). Llegada: se abre y se rompe en llamas sueltas, y en el tick 20 no queda nada. Los pies tocan el suelo y en primera
persona no tapa la vista. Sin mirar: de frente, desde arriba y con dos jugadores. Falta que lo pruebe el usuario.

### DJT-320 cerrado (2026-12-23)

El usuario lo probó en el juego y lo aprueba sin cambios. Con él quedan terminados los modelos de Fuego previstos.


### DJT-274: el color de la caja (2026-12-23)

En las primeras fotos se notaba el paso del modelo a los bloques. Dos causas:

- **El dibujo:** el granito propio era demasiado liso. Repintado con motas sueltas: mismo color medio y mismo contraste que el del
  juego, y 0,94 de brillo.
- **La escena:** las cajas salían donde se acababa de quitar otra y la luz aún no había vuelto (en DJT-316, la vaca sale negra).
  Los bloques se veían a 0,76. No se oscurece el modelo por eso: a pleno sol saldría más oscuro que ellos. `djt274.json` usa
  ahora un sitio limpio para cada caja, a mediodía.

Build y tests en verde. Visto en los dos loaders, y salió un fallo: a la altura de los ojos había dos huecos por los que se veían
el cielo y el cubo de agua. Faltaban las caras de los escalones que miran hacia abajo; ya están. **Falta:** volver a ver
`prision_primera` y que lo pruebe el usuario.

el cielo y el cubo de agua. Faltaban las caras de los escalones que miran hacia abajo; ya están. Visto otra vez
en los dos loaders y **aprobado por el usuario en partida**, con los dos chapoteos. Cerrado.

## 2026-12-23 · DJT-284 — Hidden Mist, bancos de niebla que lo cubren todo

- **Modelo:** 28 nubes de cubos, blancas y grises (ficha 3.37), que salen de quien lanza y cubren 20 bloques a la redonda. Las
  altas llegan a 3 bloques. Borrador aprobado por el usuario.
- **Diez fotogramas** (3483 y 14831 a 14839): cuatro de aparición, uno quieto y cinco de salida, que no son la entrada del revés:
  la niebla se aclara a trozos, sin volver hacia quien la lanzó.
- 42 bloques de lado: escala 4 en el modelo, el máximo de Minecraft, y `vfxModelScale` 3.5.
- `tools/modelos/cubos.py`: las caras visibles de un modelo de cubos, juntas en rectángulos. La niebla completa son 881 caras.
- El modelo es plano: en cuestas se mete en el suelo o queda en el aire.

- Conectada con la familia `field` (DJT-319): 20 bloques y 30 segundos, aparición y final incluidos. Ocho ticks por fotograma:
  aparece en 1,6 segundos y se aclara en 2. `vfxWorldLight`, para que de noche no brille.

Build y tests en verde. Vista en los dos loaders (`tools/pruebas/djt284.json`) y **aprobada por el usuario en partida**. Cerrado.

## 2026-12-23 · DJT-285 — Breathing Underwater, burbujas que salen de la boca

- **Modelo:** cuatro burbujas blancas de 0,08 a 0,19 bloques que salen de la boca, suben y revientan (propuesta del investigador;
  la técnica no existe en la obra). Borrador aprobado por el usuario. Sin casco alrededor de la cabeza: taparía la vista.
- **Nueve fotogramas** de 4 ticks (3312 y 13121 a 13128).
- Decidido por el usuario: solo las ven los demás, se repiten cada 3 segundos bajo el agua, y se puede lanzar fuera de ella.

- Conectada con `vfxRepeatUnderwater` (DJT-319) y con el sonido del datapack. Al nadar siguen a la altura de la cara (DJT-330).

Build y tests en verde. Visto en los dos loaders (`tools/pruebas/djt285.json`), también al nadar, y **aprobado por el usuario en
partida**. Cerrado.

## 2026-12-23 · DJT-317 — Un modelo que imita bloques puede usar la luz del sitio

`"vfxWorldLight": true`, opcional, en los modelos puestos en el mundo. Todos se dibujaban a plena luz, y de noche las losas de
Earth Prison (DJT-274) se veian mas claras que la caja de granito que dejan. Cuando los bloques lo tapan conserva la ultima luz
que tuvo al aire. Los que brillan (fuego, rayo, chakra) siguen a plena luz.

Visto en los dos loaders de dia, de noche y con antorchas (`tools/pruebas/djt317.json`): el color medio de las caras al pasar del
modelo a los bloques es el mismo de noche y cambia como mucho unas pocas unidades con antorchas.


## 2026-12-23 · DJT-294 — El Cuerpo instantáneo de rayo tiene modelo

### DJT-274: cerrado (2026-12-23)

Segundo borrador, aprobado por el usuario; sale de la ficha 3.19 y de lo que el investigador vio en Storm 4.

- **Al irse** (8 ticks): cuatro rayos cruzados, se juntan, haz, chispa a la altura del pecho. **Al llegar** (6 ticks,
  `arrivalFrames: 3`): rodean el cuerpo, se abren y se deshacen. Repetir la salida al revés no valía: el cuerpo la tapa.
- Siete modelos con una sola textura; `lightning_instantaneous_body_textura.py` la pinta y lleva las piezas de cada uno.
  Modelos y no textura animada, para que empiece siempre por el primer fotograma.
- `vfxGrow` false: la forma ya cambia sola y dura muy poco. Salto, espera, sonido y chispas, sin cambios.
- **No incluido:** la silueta negra con la que aparece en Storm 4; pide código compartido.

**Falta en partida:** `tools/pruebas/djt294.json`.

**Cerrado (2026-12-23):** el usuario lo probó en partida y lo aprueba. Escenas en `tools/pruebas/djt294.json`.

## 2026-12-23 · DJT-317 — Un modelo que imita bloques puede usar la luz del sitio



- **El modelo es UNA columna** de un bloque de ancho: con diez fotogramas por jutsu no caben tres muros. Cada fotograma es una
  altura; el sexto (5) mide 5 bloques y el décimo (9), 8. Ahí se queda y salen los bloques.
- **Sin girar:** luz pintada por cara, como Earth Prison. `vfxModelScale` 2.75 y `vfxWorldLight`.
- 3337 y 13371 a 13379. Falta el código que coloca las columnas.

## 2026-12-23 · DJT-273 — Earth Golem, un gólem de rocas (modelo)

Vuelve la criatura del datapack (el port ponía un cuadrado de piedra). Borrador aprobado por el usuario, corregido con el
investigador (ficha 3.30): boca grande y abierta, espirales en los hombros, manos de dedos gordos y ojos de piedra.

- **Es una entidad, no un modelo de item:** geometría en `tools/modelos/earth_golem_capa.java.txt`, con las piezas y los puntos de
  giro de `IronGolemModel` para usar sus animaciones. Textura de 256 x 256 en `textures/entity/earth_golem.png`.
- La textura va sin luz pintada: a las entidades las ilumina el juego.
- Falta el código: la entidad, su renderer y la salida del suelo.
## 2026-12-23 · DJT-318 — Un proyectil puede atrapar y arrastrar

Para Drilling Air Bullet (DJT-263), que el usuario quiere como en el datapack: lenta, sin dano y llevandose a quien alcanza.
- `"dragRadius"` / `"dragReach"`: atrapa al primero a menos de 3 bloques y, cuando ya lleva a alguien, a los demas a menos de 5.
  Los suelta al chocar o al agotarse, donde deja tambien su `impactModel3d`. No mete a nadie dentro de un bloque.
- `"launchGust"`: soplo de aire a 2,5 bloques de quien lanza. `"impactFlash"` e `"impactSmoke"`: destello y humo que sube, con
  `impactModel3d`.

Visto en los dos loaders con un modelo prestado y atrapando a 5 (`tools/pruebas/djt318.json`): arrastra, suelta contra el muro y en
el aire. El ajuste a 3 y 5 se comprueba con el modelo de verdad.

## 2026-12-23 · DJT-319 — Efectos que se quedan en un sitio, y modelos que se repiten bajo el agua

Para Hidden Mist (DJT-284) y Breathing Underwater (DJT-285).
- Familia nueva `"field"`: `radius`, `durationTicks`, `effects` (a quien no es jugador ni quien lanza, mientras siga dentro) y
  `veil` (a los jugadores, particulas `poof` en vez de la pocion; a quien lanza, menos). Es `hidden_mist/run`. El area de siempre
  es un golpe instantaneo y no servia.
- `"vfxOutroFrames": N`: los N ultimos fotogramas salen una vez al acabar, en vez de los de aparicion del reves.
- En la familia `buff`: `"vfxRepeatUnderwater": ticks` suelta el modelo al lanzar y cada tantos ticks bajo el agua, sin que
  quien lanza lo vea en primera persona; y `sound` y compania.

Visto en los dos loaders con modelos prestados (`tools/pruebas/djt319.json`): la vaca de dentro queda ciega y la de fuera no, se
le pasa al acabar, y las burbujas no salen fuera del agua. En Minecraft la ceguera apenas cambia lo que hace un mob.


## 2026-12-23 · DJT-263 — Drilling Air Bullet, una burbuja que arrastra

Burbuja de aire hueca con un remolino de arcos blancos y estelas rectas; al chocar, una bola de humo gris de 3 bloques. Aspecto
corregido por el investigador (ficha 3.12, que describía por error la bala de agua de Gamabunta) y aprobado por el usuario.

- **Cómo se juega, a elección del usuario:** como el datapack. Velocidad 0,36 (antes 1,8), sin daño (antes 9), 800 ticks de
  enfriamiento (antes 200), y arrastra a quien atrapa hasta chocar (`dragRadius` 3, `dragReach` 5, DJT-318).
- **Nace pequeña y crece:** de 0,5 a 1,2 bloques en 15 ticks (`growTo` 2,4). A esa velocidad, a tamaño completo tapaba la
  pantalla. La hitbox crece igual.
- **Solo caras exteriores:** con una capa interior translúcida se dibujaba una cuadrícula sobre la burbuja.
- **Arcos en hélice**, a unos 27 grados: perpendiculares al vuelo parecían aros de barril.
- **Humo:** modelo 13461, subido 1,1 bloques en `display.ground`, porque `ImpactModel` lo centra en el suelo. Tonos lisos por
  bulto y algo translúcido: con manchas, o más oscuro y opaco, parecía piedra.

- **Estela ligera:** `"trailDensity": 0.15` (DJT-330), un copo por tick. Tan lenta, la estela normal se amontonaba detrás y le
  tapaba la burbuja a quien la lanza.

Visto en los dos loaders (vuelo, arrastre a 2 y 4 bloques y choque), probado y aprobado por el usuario. **Cerrado.** Dura de 20
a 100 ticks según la afinidad de viento, como en el datapack (DJT-331 y DJT-334); también probado por el usuario.


## 2026-12-23 · DJT-319 — Efectos que se quedan en un sitio, y modelos que se repiten bajo el agua

### DJT-274: cerrado (2026-12-23)

Aprobado por el usuario en partida, con su velocidad y sus sonidos. Pidió que de noche las losas no se vieran más claras que la
caja: `vfxWorldLight` (DJT-317), visto en los dos loaders de día, de noche y con antorchas.

## 2026-12-23 · DJT-330 — Tres arreglos al ver los modelos en el juego

- `"trailDensity"` (0 a 1, def. 1): cuantos copos suelta la estela de viento. Drilling Air Bullet es tan lenta que se amontonaban
  delante de quien la lanza y le tapaban la burbuja.
- `impactModel3d` contra un muro se quedaba a la altura del choque: la busqueda del suelo empezaba dentro de la pared.
- Las burbujas de Breathing Underwater bajan con la cara al nadar o agacharse.

## 2026-12-23 · DJT-331 — Proyectiles que hieren al pasar y llegan segun la afinidad

Como en el datapack, a peticion del usuario, para Wind Torpedo, Rising Water Slicer, Water Severing Wave y Drilling Air Bullet.
- `"damageRadius"`: atraviesa a la gente y hace `damage` a todos los que tenga a esos bloques mientras pasa, una vez cada medio
  segundo y sin empujar. Sin el, golpea a uno y se para.
- `"lifetimeByAffinity": true`: dura 1/5, 2/5... de `lifetimeTicks` segun la afinidad (tramos de 400; entera desde 1600). Un shinobi
  de la IA no tiene afinidad y usa la duracion entera.
- `"impactGust": true`: un aro de aire al chocar.

## 2026-12-23 · DJT-332 — Muros que salen del suelo columna a columna

Para Earth Wall (DJT-275). En la familia `structure`, `"rise"`: un modelo por columna que sube y se para en su altura; al llegar
aparecen sus bloques. `tiers` da el ancho y las filas segun la afinidad (3, 5 y 7 de ancho en el datapack) y `delays` lo que espera
cada columna. Empieza en la fila de los pies: el del datapack dejaba un hueco por debajo.

`"needsGround": true`, en cualquier familia: hay que tener los pies en el suelo; si no, avisa y no cobra.

## 2026-12-23 · DJT-333 — El golem de tierra es una criatura

Para Earth Golem (DJT-273), que en el port era un cuadrado de piedra. Entidad `dojutsu:earth_golem`, heredera del golem de hierro
que invoca el datapack: salvaje, sin dueno ni caducidad, y no suelta nada. Sale del suelo en un segundo (quieto e intocable
mientras tanto) y al morir se desmorona en el sitio. Conserva los sonidos del golem de hierro, como en el datapack.

Familia nueva `"summon"`: `entity` y `forward`. Si delante no cabe, lo pone mas cerca.

## 2026-12-23 · DJT-275 — Earth Wall, una columna que sube del suelo (modelo)

## 2026-12-23 · DJT-273 y DJT-275 — Earth Golem y Earth Wall, conectados

Borrador aprobado por el usuario, corregido con el investigador (ficha 3.28): roto mientras sube, recto al acabar. Final de bloques
de tierra normales, tres tamaños según la afinidad como en el datapack y 30 s de espera (el mod no tenía ninguna).

- **El modelo es UNA columna** de un bloque de ancho: con diez fotogramas por jutsu no caben tres muros. Cada fotograma es una
  altura; el sexto (5) mide 5 bloques y el décimo (9), 8. Ahí se queda y salen los bloques.
- **Sin girar:** luz pintada por cara, como Earth Prison. `vfxModelScale` 2.75 y `vfxWorldLight`.
- 3337 y 13371 a 13379. Falta el código que coloca las columnas.

## 2026-12-23 · DJT-273 — Earth Golem, un gólem de rocas (modelo)

Vuelve la criatura del datapack (el port ponía un cuadrado de piedra). Borrador aprobado por el usuario, corregido con el
investigador (ficha 3.30): boca grande y abierta, espirales en los hombros, manos de dedos gordos y ojos de piedra.

- **Es una entidad, no un modelo de item:** geometría en `tools/modelos/earth_golem_capa.java.txt`, con las piezas y los puntos de
  giro de `IronGolemModel` para usar sus animaciones. Textura de 256 x 256 en `textures/entity/earth_golem.png`.
- La textura va sin luz pintada: a las entidades las ilumina el juego.
- Falta el código: la entidad, su renderer y la salida del suelo.

**Cerrado (2026-12-23):** el usuario lo probó en partida y lo aprueba. Escenas en `tools/pruebas/djt294.json`.

## 2026-12-23 · DJT-275 — Tamaños de Earth Wall con 100 y 200 de afinidad (se quedan)

El datapack pide 400 y 800, pero la afinidad normal tiene un tope de 500: el muro de 7 no saldría nunca. Se divide entre 4, igual
que en los proyectiles. El usuario había aprobado 400 y 800; se le explicó, lo probó y no puso pegas.

## 2026-12-23 · DJT-331 — Rising Water Slicer y Water Severing Wave hieren al pasar

Conectados con `damageRadius` y `lifetimeByAffinity`, aprobado por el usuario: 6 de daño a todos los que tengan a menos de 5
bloques, cada medio segundo, y más alcance cuanta más afinidad. Antes golpeaban a uno (8 y 12 de daño) y se paraban. Fuera
el `radius` de Water Severing Wave, que sin fuego no hacía nada.

Alcance con los tramos de DJT-334 (calculado, no medido):

| Afinidad de agua | Duración | Rising Water Slicer | Water Severing Wave |
|---|---|---|---|
| 100 a 199 (mínimo: 100 y 160) | 40 ticks | 14 bloques | 40 bloques |
| 200 a 299 | 60 ticks | 22 bloques | 60 bloques |
| 300 a 399 | 80 ticks | 29 bloques | 80 bloques |
| 400 o más | 100 ticks | 36 bloques | 100 bloques |

Build y tests en verde. **Aprobado por el usuario en partida.** Cerrado.
## 2026-12-23 · DJT-334 — Tramos de afinidad alcanzables y polvo al pie del muro

- `lifetimeByAffinity` sube un tramo cada 100 de afinidad y no cada 400. En el datapack la afinidad normal acaba en 500, como aqui;
  solo `cheats/set_test_ninja` la pone en 2000, asi que los tramos de 800 a 1600 no salian nunca. **Se aparta del datapack a
  proposito.**
- Las columnas de `"rise"` sueltan tierra y polvo mientras suben.

## 2026-12-23 · DJT-273 y DJT-275 — Earth Golem y Earth Wall, conectados

- **Earth Wall:** `rise` con los tres tamaños del datapack y `needsGround`.
- **Earth Golem:** pasa de `structure` a `summon`.
- Los dos con el temblor de Earth Prison; en el datapack no sonaban.
- Escenas `djt273.json` y `djt275.json`, y sus checklists. Falta verlos en el juego.

## 2026-12-23 · DJT-331 — Rising Water Slicer y Water Severing Wave hieren al pasar

Conectados con `damageRadius` y `lifetimeByAffinity`, aprobado por el usuario: 6 de daño a todos los que tengan a menos de 5
bloques, cada medio segundo, y de 20 a 100 ticks según la afinidad. Antes golpeaban a uno (8 y 12 de daño) y se paraban. Fuera
el `radius` de Water Severing Wave, que sin fuego no hacía nada.

Build y tests en verde. **Falta:** verlo en partida.


## 2026-12-23 · DJT-264 — Wind Torpedo, un tubo de aire que hiere al pasar

Tubo translúcido de 0,55 x 2,2 bloques con el morro blanco y la cola deshecha. 108 piezas, modelo 3317. No existe en el anime; la
guía es Shinkūgyoku (ficha 3.9, corregida por el investigador). Aspecto aprobado por el usuario.

- **Cómo se juega, a elección del usuario:** como el datapack. Velocidad 0,36 (antes 1,6), 200 ticks de enfriamiento (antes
  100), 6 de daño cada medio segundo a menos de 5 bloques (antes 7 al tocar), atraviesa a la gente y dura según la afinidad.
- **Sin aro ni giro:** el aro del primer borrador distraía y no viaja con la bala en el anime; girando, las rayas harían la
  hélice de Drilling Air Bullet.
- **La boca de atrás**, un filo fino, es lo que ve quien lo lanza: sin ella solo se veía un disco blanco.
- **Nace pequeño y crece** (`growTo` 2,4), como la burbuja, porque es igual de lento.

Drilling Air Bullet usa ya `lifetimeByAffinity`.

**Pendiente:** verlo en partida (`tools/pruebas/djt264.json`). La afinidad del mod tiene tope 500, así que con los tramos de 400 de
DJT-331 nunca se pasa de 40 de los 100 ticks; está avisado para corregirlo en `CasterAffinity`.

Visto en los dos loaders (`tools/pruebas/djt264.json`), probado y aprobado por el usuario, con los tramos de afinidad cada 100
(DJT-334). **Cerrado.**

## 2026-12-23 · DJT-334 — Tramos de afinidad alcanzables y polvo al pie del muro

## 2026-12-23 · DJT-275 — Tamaños de Earth Wall con 100 y 200 de afinidad (PENDIENTE de que el usuario lo confirme)

El datapack pide 400 y 800, pero la afinidad normal tiene un tope de 500: el muro de 7 no saldría nunca. Se divide entre 4, igual
que en los proyectiles. El usuario había aprobado 400 y 800; se lo explica el chat principal y puede pedir otra cosa.

## 2026-12-23 · DJT-335 — El golem de tierra no ataca a quien lo crea

A peticion del usuario: el del datapack no tiene dueno y se volvia contra quien lo invoca si le pegaba. Ahora recuerda a su creador
(se guarda con el mundo) y nunca lo elige como objetivo. Con los demas sigue igual. **Se aparta del datapack a proposito.**




## 2026-12-23 · DJT-273 y DJT-275 — Aprobados por el usuario en partida

Earth Golem y Earth Wall. Cerrados. Su única observación, que el gólem no se vuelva contra quien lo creó, está en DJT-335. Se
quedan los tramos 100/200 del muro y el temblor al lanzarlos. Por decidir: si el gólem suena a piedra en vez de a hierro.

## 2026-12-23 · DJT-295 — El Kirin es un dragón que baja del cielo

Tercer borrador, aprobado por el usuario; sale de la ficha 3.24 y de lo que contestó el investigador. Necesita DJT-339.

- **1,8 segundos:** el dragón asoma quieto (12 ticks), baja en picado con la boca abierta (8) y se vuelve una columna que se
  estrecha y se apaga (16). Uno solo, sobre la víctima más cercana, y un rayo sobre cada una.
- **Láminas de frente, una delante de otra**, y el modelo gira hacia quien mira. Se probó con cajas (parecía un robot) y de
  perfil (en diagonal se enredaba). El relleno es translúcido: es el primer modelo de Rayo que lo usa.
- Cinco modelos y nueve fotogramas: varios números de `jutsu.json` apuntan al mismo, para que el dragón dure más que el resto.
- **Valores del datapack:** radio 20 y daño 24 (antes 8 y 16), al tocar el suelo. La afinidad se queda en 500, el tope del mod
  (el datapack pide 600). Los rayos no queman, a diferencia del datapack, y es uno por víctima en vez de cinco. Las víctimas
  ya no brillan: el datapack no lo hacía.

### DJT-295: en partida, en los dos loaders (2026-12-23)

Tanda del chat principal con `djt295.json`; fotos revisadas. Mira siempre de frente, el relleno translúcido se ve bien y el daño
llega en su tick a las tres víctimas, también a la que se mueve.

- **Asoma a 8 bloques y no a 16** (aprobado por el usuario): de cerca y mirando al frente solo se veían las garras.
- El pico gris de la base de la columna era el rayo de Minecraft, no el dibujo. Lo arregla DJT-339.

**Cerrado (2026-12-23):** las dos mejoras, vistas en los dos loaders por el chat principal; el usuario lo probó y funciona bien.

## 2026-12-23 · DJT-336 — El golem de tierra suena a piedra

A peticion del usuario. Pasos, golpes, danos y muerte usan sonidos de piedra, mas graves; los del datapack eran los del golem de
hierro. Falta que el usuario los oiga.

## 2026-12-23 · DJT-270 — Rock Gun hiere al pasar, como en el datapack

A petición del usuario. Comprobado en `rock_gun/run` y `summon`: 6 de daño (`instant_damage`) a todos los que tenga a 5 bloques
mientras vuela, sin pararse en ellos. Antes hacía 7 a uno solo y se paraba. Su duración también sale de la afinidad
(`earth_check`), así que lleva `lifetimeByAffinity`: con poca afinidad de tierra llega a una quinta parte de antes.

## 2026-12-23 · DJT-265 — Wind Mode, viento en las piernas

Dos arcos abiertos que giran alrededor de las piernas, blancos con las puntas verdes. 17 planos, modelo 3400. No existe en el anime;
del modo de rayo del Raikage sale la idea de las cintas y de Mitsuki el trazo (ficha 3.13). Aspecto aprobado por el usuario.

- **Cómo se juega, a elección del usuario:** como el datapack. Velocidad 11 y salto 6 durante 7 s (antes 2 y 2 durante 30 s),
  140 ticks entre usos (antes 400) y 120 de chakra (antes 100). Si cuesta controlarlo, se bajará la velocidad.
- **Nada por encima de la cadera:** es de velocidad. El torso y el verde dominante se guardan para Wind Cloak (DJT-266), que no
  debe llevar cintas en las piernas.
- **Arcos de 225 y 157 grados, a distinto radio:** iguales y con las aberturas enfrentadas parecían un hula-hop.
- **Velo, núcleo fino y rendijas que corren a lo largo:** macizas, las cintas parecían una bufanda.
- **Primera persona:** el modelo no se dibuja; `firstPersonDensity` y `firstPersonMoving` (DJT-338) sueltan unas pocas partículas.

- **Sin modelo 3D:** cava en cualquier material y una textura nuestra no casaría con los bloques de alrededor. Grietas de
  Minecraft, trozos de cada bloque y polvo claro en la boca.
- **Aspecto** (investigador, ficha 3.32): del centro hacia fuera y todo hacia dentro. En el anime solo se ha visto en el suelo; en
  una pared es adaptación nuestra.
- **Tiempos en ticks:** grieta central desde el 0 y las de alrededor desde el 2; la primera capa cae en el 9 y el 11, y cada una de
  las siguientes 4 después. Con 3 de fondo acaba en el 19.
- **Se aparta del datapack a propósito:** empieza a ras de los pies (allí deja un escalón), respeta lo irrompible y cualquier bloque
  con contenido, y mide 2 de fondo desde 180 de afinidad y 3 desde 200 (allí 400 y 800, con un tope de 500).
- Pies en el suelo, como en el datapack. `CHECKLIST_PRUEBAS_DJT276.txt`. Falta verlo en el juego.

## 2026-12-23 · DJT-336 — El golem de tierra suena a piedra

**Pendiente:** verlo en partida (`tools/pruebas/djt265.json`). Si de lejos se pierde sobre hierba o nieve, subir la
opacidad del núcleo (`core`, 205) a 230-240 en `wind_mode_textura.py`, sin ensancharlo.

Visto en los dos loaders (`tools/pruebas/djt265.json`), probado y aprobado por el usuario con la velocidad del datapack. **Cerrado.**
Después, a petición del usuario, más visible en la nieve y de lejos sin ensanchar las cintas: núcleo al 92 % de opacidad y el borde
de abajo gris azulado, al 85 %. Solo textura; visto en partida y aprobado por el usuario.

## 2026-12-23 · DJT-337 — Tunnelling cava, como en el datapack

En el porte teletransportaba. Familia nueva `tunnel`: hueco de 3x3 hacia donde se mira, 2 bloques de fondo y 3 desde 200 de
afinidad (los 400 y 800 del datapack, entre cuatro). Sin modelo: grietas de Minecraft, trozos de cada bloque y polvo en la boca.
Se aparta del datapack, por decision del usuario, en tres cosas: empieza a ras de los pies, no rompe lo irrompible y respeta los
bloques que guardan cosas. Tambien respeta la zona protegida del punto de aparicion.

## 2026-12-23 · DJT-338 — Particulas de quien lleva un modelo en el cuerpo

`firstPersonDensity` (particulas por tick, admite decimales) y `firstPersonMoving` (solo al moverse), para los visuales pegados al
cuerpo. Quien lo lleva no ve su modelo en primera persona, asi que salen unas pocas delante de las piernas. Al declararlo, en
tercera persona no sale ninguna: ahi ya se ve el modelo. Lo pide Wind Mode (DJT-265).

## 2026-12-23 · DJT-339 — Lo que necesita el Kirin

Para las tecnicas de area: `"vfxOn": "nearest"` (un solo modelo, en la victima mas cercana), `vfxFaceViewer` (cada jugador lo ve de
frente), `vfxDescend` {`height`, `waitTicks`, `ticks`} (aparece arriba, espera y cae acelerando) y `boltStagger` (ticks entre una
victima y la siguiente, de cerca a lejos y nunca mas de 20 en total). Los `skyBolts` caen ahora a la vez que el dano, tambien con
`damageDelayTicks`.

## 2026-12-23 · DJT-276 — Tunnelling vuelve a cavar (borrador aprobado)

El port teletransportaba de 8 a 16 bloques; el datapack **cava** un hueco de 3 x 3. El usuario aprobó volver a cavar. El código, el
JSON y las escenas son de DJT-337.

- **Sin modelo 3D:** cava en cualquier material y una textura nuestra no casaría con los bloques de alrededor. Grietas de
  Minecraft, trozos de cada bloque y polvo claro en la boca.
- **Aspecto** (investigador, ficha 3.32): del centro hacia fuera y todo hacia dentro. En el anime solo se ha visto en el suelo; en
  una pared es adaptación nuestra.
- **Tiempos en ticks:** grieta central desde el 0 y las de alrededor desde el 2; la primera capa cae en el 9 y el 11, y cada una de
  las siguientes 4 después. Con 3 de fondo acaba en el 19.
- **Se aparta del datapack a propósito:** empieza a ras de los pies (allí deja un escalón), respeta lo irrompible y cualquier bloque
  con contenido, y mide 2 de fondo desde 180 de afinidad y 3 desde 200 (allí 400 y 800, con un tope de 500).
- Pies en el suelo, como en el datapack. `CHECKLIST_PRUEBAS_DJT276.txt`. Falta verlo en el juego.

**Arreglo (lo vio el usuario en su video):** al lanzar el Kirin, el dragon salia un tick en el suelo y de espaldas antes de aparecer
arriba. El modelo se ponia en el mundo y despues se le decia la altura y hacia donde mirar, que llegaban al cliente un tick tarde.
Ahora `JutsuVisual.create` lo prepara y `show` lo pone, para todos los modelos.

**Rayo oculto:** con `"vfxOn": "nearest"`, la victima que lleva el modelo no muestra ademas el rayo de Minecraft, que se veia como una
barra gris dentro de la columna. Se conservan su trueno y su destello.


## 2026-12-23 · DJT-270 y DJT-276 — Aprobados por el usuario en partida

Rock Gun hiriendo al pasar y Tunnelling cavando (DJT-337). Cerrados. Se quedan los 3 bloques de fondo. El gólem de tierra suena a
piedra (DJT-336). Tierra no tiene más modelos pendientes.

## 2026-12-23 · DJT-266 — Wind Cloak, un abrigo de viento

Un abrigo abierto: cuello en pico, espalda translúcida, dos solapas y dos faldones largos de puntas verdes. 10 planos, modelo 3438.
El datapack nunca hizo la técnica, solo su objeto. La guía es el manto del modo Kurama de Naruto (ficha 3.16). Aspecto aprobado por
el usuario.

- **Abrigo y no cintas con jirones,** como decía la ficha: con hombreras y bandas cruzadas quedaba Fireproof en verde.
- **La raja de atrás empieza a medio muslo:** desde la cintura parecía una cola de golondrina.
- **El aire corre hacia abajo,** del cuello a las puntas: hacia arriba se lee como fuego. Sin giro.
- **Cómo se juega, a elección del usuario:** protege. Resistencia 2 y velocidad 1 (antes 1 y 3) durante 30 s, porque Wind Mode ya
  es la de correr. Chakra 150, afinidad 250 y 600 ticks entre usos, como estaba.
- Nada en antebrazos ni espinillas: el modelo va con el torso y no sigue a cada brazo ni a cada pierna.

- **Alturas:** en un modelo pegado al cuerpo los pies están en Y -8, no en -4. La primera versión salió 4 píxeles alta en el juego, y
  las previsualizaciones de Wind Mode también lo colocaban mal: en partida sus arcos van 4 píxeles más arriba que en el borrador, y
  así los aprobó el usuario.

Visto en los dos loaders (`tools/pruebas/djt266.json`), probado y aprobado por el usuario, también agachado: el arnés no sabe
agacharse, ni con media losa sobre la cabeza. **Cerrado.**

## 2026-12-23 · DJT-297 — Lightning Net se queda sin modelo

Cerrado sin modelo, por decisión del usuario: Lightning Net no cambia, ni en cómo se ve ni en cómo se juega.

## 2026-12-23 · DJT-296 — Tiger Scissors es un cepo de rayo

Primer borrador, aprobado por el usuario; sale de la ficha 3.21. *Torabasami* significa "cepo", y no hay imagen oficial.

- **Un cepo de caza por víctima** (`vfxOn: targets`), a la medida de su cuerpo: abierto en el suelo (4 ticks), se levanta (2), cerrado
  y soltando descargas (10) y se deshace (4). El daño, 8 como antes, llega al cerrarse (`damageDelayTicks: 6`).
- Cuatro modelos y diez fotogramas. Cada mandíbula se describe de pie en `tiger_scissors_textura.py` y se inclina entera
  sobre su bisagra. Los dientes llevan su propio giro, para que se crucen por encima de los arcos y se vean.
- `vfxRandomYaw`: cada cepo, girado distinto. Es del código compartido y llega con `base-modelos`.
- **Distinto del datapack, por decisión del usuario:** allí era una trampa que se dejaba en el suelo y saltaba al acercarse alguien
  a 2 bloques, con 12 de daño. Aquí golpea al momento a todos los que haya a 4.

**Cerrado (2026-12-23):** visto en los dos loaders con `tools/pruebas/djt296.json`, y el usuario lo probó y lo aprueba. Queda para la
prueba con dos jugadores cómo lo ve la víctima en primera persona.

## 2026-12-23 · DJT-340 — Un giro distinto para cada victima

`"vfxRandomYaw": true`, con `"vfxOn": "targets"`: el modelo de cada victima sale girado a su manera, para que no se confundan cuando
estan juntas. Lo pide Tiger Scissors (DJT-296).

## 2026-12-23 · DJT-268 — Wind Instantaneous Body, un remolino que te lleva

Tres cintas en cono con puntas verdes finas. Al salir se estrechan y suben (5 fotogramas, 10 ticks); al llegar bajan, se abren contra
el suelo y se rompen en tres trozos (`arrivalFrames` 4, 8 ticks). Modelos 3316 y 13161 a 13168, una sola textura. No hay versión de
viento en el canon: es propuesta del investigador (ficha 3.10). Segundo borrador, aprobado por el usuario.

- **El primero parecía un barril:** ahora baja de 0,75 a 0,25 bloques de radio, con huecos entre las cintas. Sin hojas, que son de la aldea.
- **Cómo se juega, sin cambios.** `vfxParticle` pasa de nube a `small_gust` y `flashCount` baja a 14 (DJT-343):
  las 140 de siempre tapaban el modelo.
- `tools/modelos/viento.py`: piezas comunes de DJT-267, 268 y 269.

Visto en los dos loaders (`tools/pruebas/djt268.json`), probado y aprobado por el usuario. **Cerrado.**

## 2026-12-23 · DJT-341 — Un buff que sube de golpe

`"riseBlocks": N` en la familia `buff`: sube N bloques al lanzar, como el `tp ~ ~10 ~` de Propelling Winds (DJT-269). Se aparta del
datapack en una cosa, aprobada por el usuario: para bajo el primer techo en vez de meterse en los bloques (`Lift`).

## 2026-12-23 · DJT-342 — Una onda que crece y golpea al llegar

Para Vacuum Wave (DJT-267), en la familia `area`:

- **`"vfxWave": {"from", "ticks"}`:** el modelo crece en línea recta hasta su tamaño y a cada víctima le pasa todo (subir, sonido,
  efectos) cuando el radio llega a ella. Dibujo y golpe salen de la misma cuenta, `WaveGrowth`.
- **`"vfxTarget": {"frames", "frameTicks", "scale"}`:** otro modelo a los pies de cada víctima, con los fotogramas que siguen a los del
  primero.
- **`launchY` también para bajo los techos** (`Lift`, DJT-341): metida en los bloques, la víctima se asfixiaba en una técnica sin daño.

## 2026-12-23 · DJT-269 — Propelling Winds, un impulso hacia arriba

Un anillo denso a ras de suelo con el borde en jirones, dos aros finos a trozos y un chorro corto. Cinco fotogramas en 10 ticks: al
final el anillo se rompe y sale hacia fuera. Se queda en el punto de salida. Modelos 3307 y 13071 a 13074. La guía es Boruto Stream
(ficha 3.8). Segundo borrador, aprobado por el usuario.

- **Cómo se juega, a elección del usuario: casi como el datapack.** Sube 10 bloques de golpe (`riseBlocks`, DJT-341), caída lenta y 20
  ticks entre usos. Antes: salto 4 y caída lenta 6 s, 100 ticks. Con el sonido que faltaba.
- **Se aparta del datapack** en que para bajo los techos. Se puede encadenar en el aire, como allí.
- **Desvío del datapack, decidido por el usuario:** la caída lenta dura hasta tocar el suelo (`effectsUntilLanding`, DJT-344), no 3 s.
  Con 3 s, tres impulsos seguidos quitaban 11 de vida y cuatro mataban.

Probado y aprobado por el usuario. La caída hasta el suelo, medida en los dos loaders (`tools/pruebas/djt269.json`): de 1 a 5 impulsos
se aterriza con la vida entera y sin el efecto. **Cerrado.**

## 2026-12-23 · DJT-267 — Vacuum Wave, un corte de aire que da la vuelta

Una sola cuchilla desigual que gira una vuelta mientras crece hasta los 10 bloques: cabeza ancha y blanca, cola que se apaga y 140
grados vacíos. En cada víctima, cinco rayas desiguales que suben tras ella. Modelos 3345 y 13451 a 13455 (cuchilla), 13456 a 13458
(víctima). Sale de Danzō en Shippūden 199 (ficha 3.11). Segundo borrador, aprobado por el usuario.

- **Con la vuelta entera visible parecía un aro.** Vacía en parte se lee como barrido.
- **Vista por dentro era una barra plana:** debería ir inclinada, pero cada pieza solo gira en un eje. Lo imitan dos cantos
  escalonados, el de dentro más bajo y gris azulado, que también la hace visible en la nieve.
- **Cómo se juega, a elección del usuario:** sin daño, como el datapack, pero cada víctima sube cuando le llega el filo (`vfxWave` y
  `vfxTarget`, DJT-342). En el datapack subían todas a la vez. Con el sonido que faltaba.
- Un test comprueba que el filo acaba en el borde del área: si se cambia la escala o el radio, dejarían de coincidir.

Visto en los dos loaders (`tools/pruebas/djt267.json`), probado y aprobado por el usuario. **Cerrado.**

## 2026-12-23 · DJT-343 — Menos nubes en el teletransporte de viento

- **`"flashCount"`** (def. 140) en la familia `teleport`: las partículas que ven los demás. Las nubes de viento son grandes y tapaban
  el remolino de Wind Instantaneous Body (DJT-268).
- **El arnés de pruebas revive al jugador si muere:** la pantalla de muerte tapaba las escenas siguientes, y el mundo se guardaba así.

## 2026-12-23 · DJT-344 — Caída lenta hasta tocar el suelo

- **`"effectsUntilLanding": true`** en la familia `buff`: los efectos se renuevan en el aire y se quitan al tocar suelo, agua, montura o
  élitros. **Desvío del datapack por decisión del usuario:** Propelling Winds (DJT-269) daba 3 s, y con cuatro impulsos seguidos morías.
- No basta con `onGround()`: lo dice el cliente y recién subido aún vale `true`; se comprueba además que haya algo debajo.
- Caminar sobre el agua también cuenta como aterrizar: ni estás en el agua ni pisas suelo, y el efecto se quedaba puesto.

## 2026-12-23 · DJT-345 — Prueba con dos jugadores

- **`probar.py <escenas> --loader X --dos`** abre un segundo Minecraft ("Testigo") que entra en la partida del primero, solo por dentro del
  ordenador, y guarda las fotos de los dos. Escenas en `tools/pruebas/dos_jugadores.json`.
- **Resultado, en NeoForge y Fabric:** cada jugador ve lo del otro (abrigo de viento, Chidori, ojo, proyectiles, remolinos), también tras
  alejarse 400 bloques y volver. Rock Gun quita 6 de vida a otro jugador; Vacuum Wave lo sube 8 bloques sin daño;
  tres Propelling Winds encadenados acaban con la vida entera. Las dos prisiones lo atrapan.
- **Sin probar:** sonidos, servidor dedicado con dos jugadores, y entrar en la partida cuando el otro ya lleva un efecto puesto.

## 2026-12-24 · DJT-350 — Amenominaka te deja en la isla del End

Saltar al End usaba las coordenadas del lanzador: lejos del centro, se caía al vacío. Ahora la llegada es siempre (0, 68, 0), como el
datapack, para todos los arrastrados. Nether y Overworld no cambian.

**Para probar:** `/dojutsudojutsu cast <habilidad>` la elige y la lanza por el camino real, y `clearcd` olvida sus esperas.
Escenas en `tools/pruebas/djt350.json` y, con dos jugadores, `djt350_dos.json`; cubren DJT-350 a DJT-355.

## 2026-12-24 · DJT-351 — Las técnicas del Rinnegan vuelven a tener espera

- Cada una tiene la suya y, además, una pausa común que frena a las otras (`d.rin_timer`). Propia + común, en ticks: Shinra Tensei
  200 + 40 (en el Rinne Sharingan, solo 300 comunes), Bansho Ten'in 300 + 40, Amenotejikara 210 + 60, Chibaku Tensei 600 + 60,
  Preta 200 + 60, Asura 200 + 40.
- **Aviso nuevo:** lanzar antes de tiempo dice cuántos segundos faltan. El datapack tachaba el nombre; el mod no decía nada. Vale para
  las habilidades oculares que llevan espera en el servicio común; con menos de un segundo no sale.

## 2026-12-24 · DJT-352 — El Susanoo ya no hace invulnerable

Los niveles 5 y 6 quitaban el 100 % del daño. Ahora el tope es el 80 %, el del nivel 4. **Decisión del usuario:** el datapack no pasa del
nivel 3 (60 %); aquí se conservan los seis.

## 2026-12-24 · DJT-353 — Control de llama solo apaga la llama

Borraba cualquier ancla propia a 3 bloques: también el avatar del Susanoo y el Kotoamatsukami. Ahora el ancla de Amaterasu lleva una marca y
solo se retira esa.

## 2026-12-24 · DJT-354 — Tsukuyomi y Bansho Ten'in no cobran sin objetivo

Si no hay nadie al alcance, avisan y no gastan chakra ni fatiga, ni empieza la espera.

## 2026-12-24 · DJT-355 — Amaterasu prende al enemigo que miras

La mirada solo chocaba con bloques: atravesaba al enemigo y la llama salía detrás. Ahora prende a los pies de la primera criatura que mires,
hasta 20 bloques. Que se le pegue como en el datapack es de la tanda 3.

## 2026-12-23 · DJT-346 — Aspas propias para el Rasenshuriken

Las de DJT-262 eran un dibujo de ProfTechnic. **Norma del usuario: no se usa arte suyo**, ni como base ni calcando la silueta; sus
sonidos se quedan por ahora. Las nuevas salen de la descripción del investigador (ficha 3.17).

- **Forma calculada** en `rasenshuriken_textura.py` (`blade_field`): ganchos gruesos que nacen juntos en la bola y acaban en punta, con
  3, 2 y 1 píxeles de grosor hacia fuera. Raíces anchas y gancho que vuelve en la
  punta, con las medidas del investigador. Blancas, con tres pinceladas celestes que siguen la curva y borde escalonado.
- **Canto casi blanco:** en celeste se perdía contra el cielo visto de lado.
- **No cambian** la bola, el disco de aire, la cúpula, el tamaño (3 bloques), el giro, la estela, el daño ni la velocidad.
- **Revisados los demás modelos de viento (DJT-260 a 269):** ninguno lee imágenes de fuera; todas sus texturas las pintan sus scripts.

Visto en los dos loaders (`tools/pruebas/djt346.json`), probado y aprobado por el usuario en partida. **Cerrado.**

## 2026-12-24 · DJT-356 — El Susanoo lleva el color de su personaje

Los anillos y las llamas toman el color del Mangekyo (`SusanooPalette`): antes dependía del nivel y las llamas eran siempre azules. El de
Itachi es rojo, y naranja en las etapas 4 y 6. Con el Rinne Sharingan manda el Mangekyo que despertó el jugador, como en el datapack; si no
consta, el de Sasuke.

`EyeFx` manda las partículas jugador a jugador y se calla las que caerían pegadas a sus ojos; lo usan DJT-356 a DJT-360.
Escenas: `tools/pruebas/djt356.json` y, con dos jugadores, `djt356_dos.json`.

## 2026-12-24 · DJT-357 — Shinra Tensei levanta el suelo en vez de estallar

Un anillo de trozos del bloque pisado y rayas de aire, de dentro afuera en 0.3 segundos. Sustituye a ocho explosiones. El empuje, el daño
y el radio no cambian, y no rompe terreno.

## 2026-12-24 · DJT-358 — Se ve a quién atrae Bansho Ten'in y que Amenotejikara es un cambio

- Bansho Ten'in: líneas claras del objetivo a la mano y polvo bajo sus pies.
- Amenotejikara: parpadeo morado oscuro con el bulto de cada uno, en los dos sitios a la vez.

## 2026-12-24 · DJT-359 — Siete habilidades oculares dejan de ser una bola de nieve

`NinjaProjectile.withoutItem()` no dibuja nada y las pintan sus partículas, hasta que tengan modelo:

- Control de llama: onda negra. Hinokagutsuchi: bola de llama negra, sin el azul.
- Chakra Blades: esquirlas de metal girando. Phase Shift: discos de espiral gris al salir, viajar y llegar.
- Beams of Light: haz blanco y dorado. Camino Asura: punta de metal, llama y humo.
- Tengai Shinsei: masa de cascotes de unos 7 bloques, sin fuego. **Límite:** de lejos parece una nube; la roca necesita su modelo.

Velocidad, daño y alcance no cambian.

## 2026-12-24 · DJT-360 — Al copiar un jutsu, letras rojas salen del ninja copiado

Van de él a los ojos de quien copia, en algo más de medio segundo. Las ven todos menos el copiado: nadie le avisa. Partícula propia
(`copied_sign`) con las letras de Minecraft, registrada en los dos loaders.

## 2026-12-24 · DJT-361 — El meteorito de Tengai Shinsei es una roca (borrador)

Modelo propio de 7 bloques: roca casi redonda, cuencos oscuros con aristas claras y la cima rota. Baja sin girar y suelta polvo por los
lados. Sustituye a la nube de cascotes de DJT-359.

- Los modelos de los ojos se numeran desde el 901 (`JutsuModelData.eyeModelIds`), porque no tienen pergamino; `EyeModels` da su item.
- `NinjaProjectileRenderer` sigue dibujando un modelo grande aunque su centro salga de la pantalla.
- `tools/modelos/hornear.py` pinta la textura punto a punto y lo monta en Blockbench.
- `EyeModelFitTest` comprueba limites, fotogramas y centrado.

Caida, explosion y caja no cambian. Escenas de la tanda: `tools/pruebas/djt361.json` y `djt361_dos.json`. **Borrador:** falta el visto bueno del usuario.

De la tanda 1, el usuario ha visto las fotos y da paso a esta; **no la ha probado en partida**.

## 2026-12-24 · DJT-362 — El Camino Asura dispara un misil de verdad (borrador)

Modelo propio de 1.3 bloques: gordo, de punta redonda, sin aletas, mitad clara y mitad oscura. La llama en estrella tiene tres fotogramas.
El investigador proponia un bloque; en las fotos no se distinguia. Dano, velocidad y alcance no cambian. **Borrador:** falta el visto bueno del usuario.

## 2026-12-24 · DJT-363 — Chakra Blades son seis hojas de metal (borrador)

Modelo propio: hojas planas de 1.2 bloques, sin mango, con punta en los dos extremos y agujeros. Vuelan en bandada, de punta y sin girar.
No usa el `chakra_blade` del mod, que es de ProfTechnic. Dano, velocidad y radio no cambian. **Borrador:** falta el visto bueno del usuario.

## 2026-12-24 · DJT-364 — Beams of Light cae del cielo en columnas (borrador)

Un hilo de luz cae sobre la victima; luego, una columna ancha y hasta cinco finas alrededor, durante los 3 segundos que queda clavada.
Blancas, con borde dorado y de 15 bloques. Son solo dibujo (`JutsuVisual`): el golpe sigue viajando como antes, y de el queda un destello.
Ninguna fina cae a menos de 2.5 bloques de quien lanza. **Borrador:** falta el visto bueno del usuario.

## 2026-12-24 · DJT-365 — Phase Shift se ve mas de lejos (borrador)

Espirales de 3 bloques al salir y al llegar y de 1.2 la que viaja, con el polvo casi el doble de grueso. Los dos primeros ticks no se
dibuja, que tapaba la vista. Alcance y tiempos no cambian. **Limite:** de noche apenas se ve. **Borrador:** falta el visto bueno del usuario.

## 2026-12-24 · DJT-361 a DJT-365 — Retoque de los borradores con las notas del investigador

- Meteorito: toca el suelo con la base, no con el centro. Misil: ya no gira sobre si mismo.
- Columnas finas de Beams of Light: entre 3 y 6.5 bloques de la victima, para que se entienda la zona del golpe.
- Phase Shift: disco de 20 trazos finos, claro en el centro y oscuro en el borde. El de salida se cierra y el de llegada se abre, y cada
  jugador los ve de frente. Con eso tambien se distingue de noche.

Solo dibujo. **Siguen en borrador.**

## 2026-12-24 · DJT-366 — Amaterasu y Tsukuyomi recuperan su espera

Amaterasu, 100 ticks (`sasuke/cost`: `d.amat_cd 100`). Tsukuyomi, 600 (`tsukuyomi/cost`: `d.mangekyo_time 600`). Decision del usuario.
Tsukuyomi sin objetivo sigue sin cobrar ni empezar la espera. Amaterasu cobra y espera siempre, porque aqui la llama se queda en el sitio.

**Diferencia que queda:** en el datapack esos 600 ticks son del Mangekyo entero; aqui cada tecnica lleva la suya. Falta que lo decida el usuario.

## 2026-12-24 · DJT-367 — Amenominaka llega al Nether a un sitio seguro

**Se aparta del datapack por decision del usuario.** El original usa tus coordenadas tal cual y podias salir en la roca, sobre lava o encima
del techo de bedrock. Ahora se busca suelo firme cerca (`SafeLanding`) y ahi van el lanzador y todos los arrastrados, juntos como siempre.

- **Que vale:** suelo completo, dos bloques libres y nada que queme pegado. Prefiere un suelo de 3x3. Nunca por encima de la altura 120.
- **Limite:** 15 bloques a cada lado, 9 chunks. Sin chakra no se busca.
- **Sin parar el servidor:** buscar en terreno sin generar lo congelaba de 0.3 a 1 segundo (medido). Ahora se pide por detras, sale
  "Opening the way to the Nether..." y el salto se lanza solo al estar listo (`NetherArrival`). Se cobra entonces. La busqueda en si: 26 ms la peor vez.
- **Espera medida** en Nether nunca visitado, con dos juegos en el mismo ordenador: 24, 26 y 132 ticks; una vez paso de los 200 que hay
  de tope. Entonces sale "The Nether is still forming. Try again." y no se cobra. Cambiar de habilidad cancela el salto.
- **Si no hay sitio:** nadie salta, no se cobra ni empieza la espera, y sale "No safe ground near there. Move and try again.".
- Quien iba cayendo no recibe el dano de la caida al llegar.
- **Fallo anterior, arreglado:** saltando nada mas llegar a una zona nueva, los companeros se quedaban atras. El juego no los encontraba por
  zona con los chunks a medio cargar; ahora se miran en la lista de jugadores. Vale para los cuatro destinos.

El End sigue en su punto fijo y la vuelta al Overworld, en tus coordenadas: ahi nadie ha pedido busqueda.
Probado con uno y dos jugadores en NeoForge y Fabric (`tools/pruebas/djt366.json` y `djt366_dos.json`, que cubren DJT-366 a 368).

## 2026-12-24 · DJT-368 — El Susanoo se apaga sin su ojo

Como `susanoo/check_deactivate`: cada tick, antes de cobrar, se mira si el ojo encendido tiene el Susanoo. Si no, se apaga. Decision del usuario.

- **Se apaga** al quitarse el ojo, al apagarlo y al cambiar a uno sin Susanoo (Sharingan normal, Rinnegan, Byakugan...).
- **Sigue** al pasar de un Mangekyo a otro o al Rinne-Sharingan, igual que en el datapack; toma el color del nuevo.
- **Diferencia:** el datapack solo mira la etiqueta `Sharingan`, asi que un Sharingan normal puesto a mano lo mantenia. Es un hueco suyo:
  apagar el Mangekyo, que es como se vuelve al normal, si apaga el Susanoo.

Probado con uno y dos jugadores en NeoForge y Fabric.

## 2026-12-24 · DJT-363 — Retoque de las hojas de Shin

El usuario vio las fotos: de lado parecian barras y en primera persona casi no se veian. Ahora miden 1.5 bloques (antes 1.2), la punta de
delante ocupa casi media hoja, el filo es claro y ancho y varias van de canto, cerradas hacia el objetivo: desde cualquier lado se ve
alguna de cara. No tapan la vista al lanzarlas. Dano, velocidad, radio y golpe no cambian.

Visto bueno del usuario **por fotos** a DJT-361, 362, 364 y 365. **Los cinco siguen abiertos** hasta que los pruebe en partida.

## 2026-12-24 · Cierre de DJT-361 a DJT-368

El usuario los ha probado en partida, en NeoForge, sobre `ebfec23`: «ya los probé, sí a todo». Quedan cerrados los cinco modelos de la
tanda 2, las esperas, el salto al Nether y el apagado del Susanoo.

Dos decisiones suyas que se apartan del datapack:

- La espera de Tsukuyomi solo bloquea Tsukuyomi. En el datapack bloquea casi todo el Mangekyo.
- El Susanoo se apaga tambien al pasar a un Sharingan normal. En el datapack, puesto a mano, lo mantenia.

## 2026-12-24 · DJT-369 — Amaterasu se pega a la victima

«Sí a todo, con 1 de daño por segundo». Como `sharingan/mangekyo/sasuke`, menos el dano:

- **La mirada** (`BlackFlameGaze`): sale a un bloque de los ojos, espera 3 ticks y avanza 1.2 por tick hasta unos 8 bloques. Prende a
  **todos** los que tenga a 3, no solo al primero que miras. La paran los bloques y **el agua**. No se ve.
- **La llama** (`BlackFlame`, `BlackFlameService`): 300 ticks pegada, un golpe a los 10 y luego cada 20. **1 por golpe, 15 en total**;
  el datapack, 6 y 90. Ni el agua ni la leche la quitan. Sin fuego naranja.
- **Cobro:** 40 de chakra y 10 de fatiga solo si prende a alguien, una vez por lanzamiento. En el datapack, si prende a dos en ticks
  distintos, cobra dos veces. Al fallar, 10 ticks de espera; al acertar, 100. `EyeAbility.paysOnHit` sirve para cualquier otra.
- **Dano propio** `dojutsu:black_flame`: se salta la armadura, no empuja, la muerte se apunta a quien la lanzo, y no cuenta como golpe con
  la mano (no descarga un Chidori armado).
- **Al morir** se acaba. **Al desconectarse** queda en pausa y sigue al volver, como en el datapack. Si se cierra el mundo, se olvida.
- **Suena** el Mangekyo al acertar: lo hace `sasuke/cost`, y el mod la tenia por muda.
- No prende a jugadores a los que no puedas herir (PvP apagado o mismo equipo).

**Medido** con dos jugadores: de 20 a 5 de vida justos en 15 segundos, sin regeneracion. Con regeneracion natural se pierde menos.
Prueba: `tools/pruebas/djt369_dos.json`.

## 2026-12-24 · DJT-370 — La lengua negra (borrador)

Modelo propio, desde cero, con la ficha 3.42 y las respuestas del investigador: 16 lenguas recortadas alrededor del cuerpo, interior casi
negro y borde ceniza a trozos; cuatro fotogramas de 3 ticks. La cabeza queda libre para reconocer a quien arde.

- **C3 hecha:** un `JutsuVisual` puede ir pegado a cualquier criatura (`follow`). El cliente lo dibuja sobre ella y con su giro, no donde
  este la entidad, asi que no se queda atras al correr. Se estira a su caja (`FlameFit`); si no va de pie, tambien a lo largo.
- Brota en 10 ticks; mengua en los 2 ultimos segundos con ceniza gris; al morir la victima, en 10 ticks. Al desconectarse, se quita.
- **En primera persona** quien arde la ve algo mas baja: mirando al frente no le tapa nada; mirando abajo, si se ve arder.

## 2026-12-24 · DJT-371 — Control de llama apaga la de cualquiera

- Quita la llama negra a uno mismo al lanzarla y a cualquiera a 3 bloques de la onda, sea de quien sea.
- **Cobra solo si apaga algo**, una vez por lanzamiento. Sigue apagando el fuego normal, que tambien cuenta. Si no apaga nada, espera 10 ticks.
- **Fallo antiguo, arreglado:** la onda se paraba en la primera criatura; el original las atraviesa.
- Al apagarse, la llama mengua en su sitio en 18 ticks y suelta un poco de vapor blanco. El siseo suena solo si apaga algo.

## 2026-12-24 · DJT-372 — La bola de Hinokagutsuchi (borrador)

Solo dibujo: dano, radio, fuego y explosion no cambian.

- Modelo propio, desde cero, con la ficha 3.46: esfera cerrada de 3.5 bloques, trazos negros cortos con huecos gris azulado y pelillos
  que cuelgan hacia atras. Cuatro fotogramas de 2 ticks: los trazos corren hacia la cola. Con la misma lengua se confundiria con Amaterasu.
- **Rastro:** cada 3 ticks deja en el suelo la lengua de DJT-370, aplastada, que dura 2.5 segundos. No quema; el fuego de verdad es el de antes.
- El dano llega a 8 bloques y la bola mide 3.5: quema bastante mas alla de lo que se ve, como en el datapack.
- `hornear.py` recarga la textura en Blockbench antes de exportar: se quedaba con la de la pasada anterior.

### Medidas de DJT-369 a DJT-372, con dos jugadores

Un jugador con 20 de vida que arde los 15 segundos enteros (`djt369_armadura_dos.json`, NeoForge):

| Caso | Acaba con |
|---|---|
| Sin armadura, sin regeneracion | 5 |
| Diamante completo, sin regeneracion | 5 |
| Diamante con Proteccion IV completa, sin regeneracion | 14.6 |
| Sin armadura, **con regeneracion natural y la barriga y la saturacion llenas** | **19** |

La regeneracion de vanilla cura mas deprisa de lo que quema 1 por segundo mientras quede saturacion. **Pendiente del usuario:** dejarlo asi
o que quien arde no se cure solo. El datapack no la frena, pero alli quemaba 6 por segundo.

NeoForge y Fabric dan lo mismo en `djt369_dos.json`: 15 de dano, otro Sasuke la apaga, sigue en el agua y en el End, y ni al morir ni al
desconectarse deja restos.

## 2026-12-24 · DJT-373 — Quien arde con Amaterasu no se cura con la comida

Anadido nuestro, por decision del usuario; el datapack no lo tiene. Cierra la duda de las medidas de arriba.

- `FoodDataMixin`, uno igual en cada loader: para quien arde, y solo para el, es como si `naturalRegeneration` estuviera apagada. No se
  toca la gamerule. El juego tampoco cobra el hambre de una curacion que no da. No hay estado que limpiar: se pregunta si arde.
- Pociones, manzanas doradas y jutsus no pasan por ahi. En paz (dificultad Pacifico) el juego cura por otro camino, que no se ha tocado.

Medido con dos jugadores, con la comida y la saturacion a 20; NeoForge y Fabric dan lo mismo (`djt373_dos.json`):

| Caso | Resultado |
|---|---|
| Arde 15 segundos | de 20 a **5** (antes, 19); comida y saturacion siguen a 20; al apagarse vuelve a curarse |
| Pocion de curacion ardiendo | de 18 a 20 |
| Otro se la apaga | se cura otra vez |
| Muere ardiendo y renace | se cura con normalidad |
| Se desconecta, o va al End y vuelve | sigue ardiendo y sin curarse |
| Con el Susanoo | de 20 a 17: la resistencia del Susanoo tambien frena la llama |

## 2026-12-24 · DJT-374 — Fuego negro para Hinokagutsuchi (borrador)

Bloque propio, `dojutsu:black_fire`. La textura del fuego de Minecraft no se toca: el fuego normal sigue naranja.

- **Se porta igual porque es el mismo codigo:** `BlackFireBlock` hereda de `FireBlock`. Lo que el juego decide mirando a `Blocks.FIRE` lo
  corrige `FireBlockMixin` (uno igual en cada loader): que arde y cuanto, y que lo que nace de el tambien sea negro.
- Lo dejan el choque y el bloque por el que pasa la bola. La explosion es la misma: el fuego que nace en ella se cambia por negro, y el
  naranja o de almas que ya hubiera cerca se respeta.
- Esta en la etiqueta `minecraft:fire`: por eso lo apagan Control de llama y las botellas de agua. Sin objeto ni botin.
- **No da luz**, pero se dibuja a plena luz y de noche se ve por su borde gris. Por no dar luz, no derrite hielo ni nieve.
- Textura dibujada desde cero por `tools/modelos/black_fire_textura.py`: 32x32, ocho fotogramas, dos variantes, colores de la llama del Amaterasu.
- El rastro dibujado no sale donde ya hay fuego negro, y el choque lo quita de donde lo pone.

Medido (`djt374_dos.json`), negro contra naranja: 2 segundos encima, de 20 a 16 los dos; de 372 bloques quedan a los 30 segundos 59 y 59
en NeoForge, 69 y 65 en Fabric; una casa de madera arde a un ritmo parecido (es al azar) y todo lo que nace es negro. Lo apagan el agua,
un golpe, la lluvia y Control de llama.

**Sin cambiar:** a quien arde, Minecraft le dibuja llamas naranjas encima y en su pantalla. Es viable ponerlas en negro con dos mixins de
cliente, pero hay que avisar al cliente de que fuego lo prendio.

## 2026-12-24 · DJT-375 — Dos arreglos de la llama del Amaterasu

Salieron al probar lo pendiente de DJT-370.

- **Gateando, nadando o planeando,** los ojos quedaban dentro de la llama y tapaba la vista. Tumbado, uno ya no ve la suya; los demas, si.
- **En el dragon** flotaba sobre el lomo: su caja es casi el doble de alta que el cuerpo. Ahora va a la altura del cuerpo.

## 2026-12-24 · DJT-376 — Llamas negras sobre quien se quema con el fuego negro (borrador)

- **Regla (`BlackBurn`):** manda el ultimo fuego que toca; si toca los dos a la vez, el negro. Minecraft no dice quien prende, solo cuanto
  queda: si ese tiempo sube y no ha sido el fuego negro, ha sido otra cosa y vuelve a verse naranja.
- La bola de Hinokagutsuchi, que prende a 8 bloques, cuenta como fuego negro.
- **Lo ven todos:** `EntityFireMixin` lo guarda en el bit 2 de las marcas que Minecraft ya sincroniza, que esta sin usar. No hay paquete
  propio y quien llega despues lo recibe. Riesgo: otro mod que usara ese mismo bit.
- Se guarda con la entidad: al volver de una desconexion o de otra dimension, lo que quede de fuego sigue negro. Al apagarse o morir, nada.
- **Dibujo:** `BodyFlameMixin` y `ScreenFlameMixin` cambian solo la textura, por la del bloque. En la pantalla tapa menos que la normal:
  el 43 % del dibujo frente al 58 %.
- Dano y duracion no cambian: pisando 30 ticks, de 20 a 9 los dos.

**Se quedan naranjas:** quien arde por una flecha encendida en fuego negro o por el golpe de un zombi en llamas; y un no-muerto al sol.

Pruebas: `BlackBurnTest` y `tools/pruebas/djt376_dos.json`, iguales en NeoForge y Fabric.

## 2026-12-24 · DJT-377 — Kamui: marcar y volver por separado, y la marca se queda (borrador)

`kamui_mark` (gratis, en silencio) y `kamui` (20 de chakra, 2 de fatiga) son dos opciones, como en el datapack. La marca no se gasta y
se guarda en `EyeState.kamuiMark`: sobrevive a salir y a morir. Las partidas viejas cargan sin marca; una marca ilegible se pierde
sola, sin tocar el resto del ojo; si su mundo ya no existe se avisa y no se cobra, pero la marca se conserva.

Los dos Kamui pasan al pipeline comun (coste, espera y avisos); `EyeAbility.sharedCooldownGroup` separa su espera de la del Rinnegan.

## 2026-12-24 · DJT-378 — Kamui: la llegada, y a otra dimension (borrador)

- **Terreno sin cargar:** el datapack dejaba el chunk de la marca cargado para siempre. Aqui se pide sin parar el servidor y el lanzamiento
  se repite solo al llegar (`KamuiArrival`, mismo sistema que el salto al Nether; lo comun esta en `ArrivalTerrain`). Peor tick al pedirlo: 14 ms en NeoForge, 27 en Fabric.
- **Quien vuelve:** a la marca si se cabe, hay suelo y no quema; si no, al sitio firme mas cercano, hasta 15 bloques; si no hay, no viaja ni
  paga. El datapack no miraba nada. **Pendiente de que lo confirme el usuario.**
- **Kamui a otros:** al punto exacto aunque haya piedra o lava, y tambien a otra dimension, como el datapack. A los montados se los baja.
  Al dragon no se le saca del End: su combate crearia otro.

Probado con `djt378_dos.json` en NeoForge: victima que muere o se desconecta en ese instante, lanzador que muere o se desconecta con la marca
puesta, marca en un mundo que no existe.

## 2026-12-24 · DJT-379 — Kamui: un agujero negro y el cuerpo en cintas (borrador)

Dos modelos hechos desde cero con la ficha 3.44: `kamui_hole` (agujero de 0.4 bloques y seis hilos de rayitas sueltas) y `kamui_ribbons`
(ocho fotogramas de cintas que entran en el). Sustituyen a las particulas moradas de portal. Quien lanza se va por su ojo derecho; a cada
victima se la traga un agujero en el pecho. La llegada es lo mismo del reves. El viaje sigue siendo instantaneo.

Piezas nuevas de `JutsuVisual`: `wheel` (plano, siempre de cara a quien mira), `playBackwards`, `clearNearCamera` (dentro de la camara se
encoge) y `snap`: Minecraft lleva a los demas de un sitio a otro en tres ticks y se veia a quien viaja cruzar el aire; ahora aparece de golpe.

**Limite:** si varios llegan a la vez, caen en el mismo punto, como en el datapack, y sus dibujos se superponen.

## 2026-12-24 · DJT-380 — La marca de Kamui se ve, pero solo con ciertos ojos (borrador)

El mismo agujero en pequeno, con tres hilos cortos, a 1.5 bloques del suelo. Lo ven a 8 bloques quienes llevan encendido el Mangekyo de Obito
(normal o eterno) o el Rinne-Sharingan de quien desperto ese Mangekyo. En el datapack tambien el Jogan, que el mod no tiene.

Probado en NeoForge y Fabric (`djt377_reinicio`, `djt378`, `djt379` y `djt380`): las marcas siguen tras cerrar el juego.

`KamuiMarkSight` manda los sitios solo a quien puede verlos, y cada cliente pone una entidad que solo existe en el. A los demas no les llega
nada. **Desvio:** solo se ven las marcas de jugadores conectados; en el datapack seguian ahi sin su dueno.

## 2026-12-24 · DJT-376 — Arreglo: la pantalla salia naranja al entrar en el fuego negro

Lo grabo el usuario en NeoForge. Minecraft ensena las llamas en el cliente en cuanto se roza un fuego, pero el servidor tarda en prender al
jugador, y el color esperaba al servidor: 9 ticks en naranja en la prueba. Ahora, mientras el cliente toca un fuego, el color es el de ese
fuego (`BlackBurn.seen`); si no toca ninguno, el del servidor. Lo del cliente dura un tick: no se guarda ni se envia.

Probado andando, en NeoForge y Fabric (`djt376_entrar`): negro desde el primer tick en primera persona y en F5; si se sale antes de prenderse
no queda nada; del negro al normal y al reves cambia al pisarlo. Tocando los dos a la vez sigue ganando el negro. Los demas jugadores nunca
vieron el naranja: les llegan a la vez las llamas y el color. `djt376` repetida en Fabric, sin cambios.

## 2026-12-24 · Cierre de DJT-376 a DJT-380 (tanda 4)

El usuario los probo en partida, en NeoForge, sobre `e4fd8b1`: "ya los probe, si a todo". Vistos por el antes de la prueba: la marca de Kamui
solo se ve con su dueno conectado, y al dragon no se le saca del End.

## 2026-12-24 · DJT-381 — Ojos propios: Sharingan de 1, 2 y 3 tomoe (borrador)

El usuario aprobo la tanda 5: "si a todo, con el estilo B el estilo del rinnegan me gusta asi". Los ojos eran de ProfTechnic; ahora los dibuja
`tools/modelos/ojos.py` con formulas propias, a 32x32, sin leer ni calcar nada. Mismos nombres de fichero: no cambia el codigo.

## 2026-12-24 · DJT-382 — Ojos propios: los ocho Mangekyo (borrador)

Itachi, Sasuke, Obito, Madara, Shisui, Fugaku, Indra (con la espiral del manga) y Shin.

## 2026-12-24 · DJT-383 — Ojos propios: los ocho Mangekyo eternos (borrador)

Sasuke y Madara, los de la obra. Los otros seis no existen en ella: el dibujo normal con tres muescas negras en el borde. Las de Shisui no
van repartidas por igual: ocupan tres de los cuatro huecos entre sus puntas, para no pisarlas.

## 2026-12-24 · DJT-384 — Ojos propios: Rinnegan y Rinne-Sharingan (borrador)

El Rinnegan, con todos sus aros, como lo eligio el usuario. El Rinne-Sharingan sigue en los dos ojos.

Parpadeo al moverse: lo hay, sobre todo en el Rinnegan. De un fotograma al siguiente cambia mucho el 27 % del ojo a 4 bloques y el 38 % a 8
(NeoForge, 1080p); con el dibujo antiguo, el 23 y el 25 %. El brillo medio oscila menos que antes. Causa: el juego coge un solo punto del
dibujo por pixel. Sin tocar.

## 2026-12-24 · DJT-385 — Ojos propios: Byakugan, Tenseigan y Ketsuryugan; se retira el dibujo del Naka (borrador)

Con esto no queda ningun ojo de ProfTechnic. El Naka era un hueco sin tecnicas: se queda, pero sin dibujo. Encendido con el comando, normal o
eterno, la cara y el editor de posicion ensenan la skin tal cual, sin errores (NeoForge y Fabric).

Un test comprueba que son 24, de 32x32 y ninguno repetido. Pruebas: `djt381_caras` y `djt384_parpadeo`.

## 2026-12-24 · DJT-386 — Los ojos ya no parpadean de lejos

`EyeTexture` carga cada ojo con copias reducidas y suaves, y el juego elige segun el tamano en pantalla. A 1 y 2 bloques se ve el dibujo
entero; desde unos 4, los aros del Rinnegan pasan a ser un disco lila. El dibujo no cambia.

Medido girando, a 1080p: lo que cambia mucho de un fotograma al siguiente en el Rinnegan baja del 27 % al 0 % a 4 bloques y del 38 % al 3 %
a 8 (NeoForge); en Fabric, 0 y 2 %. Tambien medidos el Sharingan de 3 tomoe e Indra: entre 0 y 2 %. Prueba: `djt386`.

## 2026-12-24 · DJT-387 — Muescas mas grandes en los eternos inventados

El usuario dio por buenos los 24 dibujos ("si a todo, no es necesario probarlos") y pidio agrandarlas, porque casi no se distinguian del ojo
normal. Itachi, Obito, Shisui, Fugaku, Indra y Shin. Cierra DJT-381 a DJT-387 por decision suya, sin prueba suya en partida.

## 2026-12-24 · DJT-388 — Opcion para los efectos de pantalla

Boton "Effects" en la pestana Ninja del menu: completo, reducido (35 %) o apagado. Se guarda en `config/dojutsu-screen.properties`. Solo
cambia lo que se pinta en la pantalla de uno: la paralisis y el dano los lleva el servidor.

## 2026-12-24 · DJT-389 — Tsukuyomi paraliza del todo y exige mirar

Coge a quien se mira, hasta 12 bloques, con medio bloque de margen y sin pared en medio. Sin objetivo no cobra ni gasta la espera, como antes.

La paralisis es un estado nuevo, `dojutsu:tsukuyomi`, de 5 segundos: caduca solo, se va al morir y se quita al cambiar de dimension o
desconectarse. La victima no anda, salta, nada, vuela ni conduce; si gira la cabeza, pega y usa objetos. En el aire cae en vertical, en el
agua se hunde, y si monta un animal se paraliza tambien el animal. Como cualquier estado, la leche lo cura.

Distinto del datapack, aprobado por el usuario: no ciega a los jugadores y dura la mitad. El dano sigue en un golpe de 6.

## 2026-12-24 · DJT-390 — La pantalla de Tsukuyomi

La victima ve el mundo gris con el cielo y una luna rojos; nadie mas lo ve. Entra en medio segundo y sale en uno, una sola vez aunque la
vuelvan a golpear. Se pinta despues del mundo y antes de la interfaz, con un sombreador propio (`TsukuyomiView`).

Medido tick a tick en la prueba `djt390_dos`: una bajada y una subida de brillo, sin parpadeo. Con sombreadores de otros mods (Iris) no se
ha probado: cambian como se dibuja el mundo, y el cielo o la mano podrian salir mal.

## 2026-12-24 · DJT-391 — En Tsukuyomi no se puede hacer nada

Lo pidio el usuario tras aprobar las fotos. `TsukuyomiLock`, en el servidor: durante los 5 segundos la victima no pega, no usa objetos, no
rompe ni pone bloques y no lanza jutsus ni habilidades del ojo, tampoco los enciende ni los apaga. Las criaturas atrapadas no pegan. El
cliente tampoco mueve la mano (`HandsMixin`). Si puede girar la cabeza.

Lo que tenia a medias se pierde: el arco se destensa sin disparar, el Chidori armado se apaga y el creeper deja de hincharse. Lo que ya
estaba encendido (Susanoo, ojo, modos) sigue y sigue cobrando; lo ya lanzado sigue su camino. Se frena tambien la barca o la vagoneta en la
que vaya; un rail con energia la vuelve a mover.

Probado con dos jugadores en NeoForge y en Fabric (`djt391_dos`), con y sin Tsukuyomi: tras acabar, morir, cambiar de dimension o
desconectarse, todo vuelve a poderse, y tampoco queda la fatiga de minado.

## 2026-12-24 · DJT-392 — La leche no libera de Tsukuyomi

Quita los demas efectos como siempre. El totem de la inmortalidad si lo quita, como todos.

## 2026-12-24 · DJT-393 — Los botones del menu Ninja ya no se montan

Con ventana pequena o interfaz grande, los tres botones de abajo se pisaban y tapaban la lista. Ahora se reparten el ancho que haya
(`MenuLayout`), y las habilidades y las tecnicas del ojo que no caben se recorren con la rueda, con una barra al lado. Fotos de las tres
pestanas con siete tamanos, en los dos loaders.

## 2026-12-24 · DJT-394 — El Genjutsu exige mirar y se ve en la pantalla

Coge a quien se mira, a 10 bloques y sin pared en medio, y exige tres tomoe, como el datapack. Si falla no gasta la espera. La victima ve los
bordes azul verdoso los 5 segundos y, el primero, un Sharingan transparente en el centro. Es un estado nuevo, `dojutsu:genjutsu`, que no
anade nada a la paralisis de antes: puede pegar, usar objetos y lanzar. Se quita al morir, cambiar de dimension o desconectarse.

`VictimView` pinta lo que ve la victima de todo menos Tsukuyomi. Si coinciden dos, manda uno (viaje, Tsukuyomi, Genjutsu, luz) y el otro
asoma cuando ese se va; el mismo otra vez lo alarga sin repetir la entrada.

## 2026-12-24 · DJT-395 — Tres tomoe sobre la victima

Rojos, tumbados y girando sobre la cabeza de quien esta en Genjutsu o Tsukuyomi, jugador o criatura, por encima del nombre. En Tsukuyomi giran
a la mitad. Los lleva el servidor (`GenjutsuMark`) y se van con el estado. La victima no los ve en primera persona, y quien es invisible no
los lleva, para no delatarlo. Dibujo propio: `tools/modelos/genjutsu_dibujos.py`.

## 2026-12-24 · DJT-396 — Beams of Light: la luz cae sobre la victima

Segundo y medio de luz dorada desde arriba en la pantalla de la victima. El servidor se lo dice solo a ella (`VictimViewPayload`). Los estados que la clavan ya no
sueltan volutas, que le tapaban la cara.

## 2026-12-24 · DJT-397 — Amenominaka: el ojo de la frente al viajar

Llena un segundo la pantalla de todos los arrastrados, tambien la de quien lanza. Empieza ya puesto, porque el paisaje ha cambiado de golpe, y
no cuenta el tiempo de la pantalla de carga.

## 2026-12-24 · DJT-398 — Kotoamatsukami ya no ciega a los jugadores

Decidido por el usuario, distinto del datapack: la victima no debe notar que esta dentro. Tampoco ve la tinta. Sigue frenandola y dandole la
vuelta cada 2,5 segundos. A las criaturas las ciega como antes.

## 2026-12-24 · DJT-399 — Verse a uno mismo de victima

`/dojutsudojutsu victim <tsukuyomi|genjutsu|kotoamatsukami|beams_of_light|amenominaka>`: aplica la tecnica a quien lo escribe con el mismo
codigo que al acertar en una partida; solo se salta apuntar, el chakra y la espera. Amenominaka viaja al mismo sitio; lanzada de verdad ya
arrastra tambien a quien la lanza. El rayo de Beams no hace dano a su propio dueno.

Pruebas de DJT-394 a DJT-399: `djt394_dos`, con dos jugadores, en NeoForge y en Fabric. Medido tick a tick: una entrada y una salida, sin
parpadeo. Con sombreadores de otros mods (Iris) no se ha probado.

## 2026-12-24 · DJT-406 — Las esperas de los jutsus restantes, como en el datapack

- **Qué:** 60 de los 89 jutsus de `JUTSUS_RESTANTES.md` cambian su espera por la del datapack. Lo aprobó el usuario.
- **Test:** `DatapackCooldownTest` compara los 89 con `esperas_datapack.csv`, que dice de qué línea sale cada número.
- **Doce no se tocan**, con el motivo en la tabla: los cinco de kenjutsu (dos esperas, según se acierte), Sword of
  Nunoboko (es un arma), Four Symbols Seal (depende de si sella), Mystical Palm (5 ticks, con otra cura),
  Multiple Falling Suns (100 escritos, 180 reales) y las tres olas cuyo vuelo pisa la espera (200 escritos, 20 a 100
  reales). Si uno pasa a coincidir, el test pide quitar su nota.

## 2026-12-24 · DJT-401 — Ice Rock Dome es una cupula

Era un muro que ponia hielo en la cabeza de quien lanza. Ahora sube alrededor en 12 ticks: 9 x 6 x 9, 67 de hielo compacto y 50 de cristal,
con dibujo propio. No caduca y no pide pisar suelo, como en el datapack.

`"cells"` en una `structure`: `CellShape` dice que casillas (puro) y `CellStructure` las coloca por capas. Sirve para el pincho y para las
cupulas de madera y acero. Distinto del datapack, a peticion del usuario: no vacia el sitio. Solo ocupa aire, liquidos y plantas silvestres
(las flores se sueltan), y deja libre la casilla de quien este en la pared, que se queda abierta. Donde el terreno cae, baja hasta 3 bloques.

Escenas en `djt401`, vistas en los dos loaders.

## 2026-12-24 · DJT-402 — Ice Spear sale bajo el enemigo

Era un bloque de hielo delante. Ahora, como en el datapack, coge al ser vivo mas cercano a 10 bloques y lo deja dentro de un pincho de hielo
compacto (37 bloques, 7 de alto, dibujo propio), donde se asfixia; picando se sale. Sin nadie no se lanza ni cobra. No pide pisar suelo.
Sube en 4 ticks, y los pies y la cabeza quedan tapados en los dos primeros: hasta entonces se centra a la victima y se la frena.

Distinto del datapack: no borra el bloque de debajo ni rompe nada, y deja libres las casillas de los demas. `"targetRange"` en `cells` es lo
que lo pone bajo la victima; elegirla es ahora `NearestTarget`, comun con las prisiones, y ya no coge la
montura de quien lanza. Falta el modelo del abanico (DJT-407).

La cupula y el pincho paran en el techo que haya sobre su centro; antes seguian en el piso de encima.

Escenas en `djt402` y, con dos jugadores, `djt402_dos` (picar desde dentro), vistas en los dos loaders (la de dos jugadores, en NeoForge).

## 2026-12-24 · DJT-403 — Blizzard es una rafaga que avanza

Era un area alrededor sin dano. Ahora vuela a 0,36 durante 30 ticks y, en cuanto alguien queda a 5 bloques, hiere a todos los que haya a esa
distancia (12, una vez) y se deshace, como el `hit` del datapack. Los 19 seres de `ice_instakill` mueren en el acto. Hiela el agua justo
debajo de su paso, solo la suelta y quieta, y nunca encima de nadie. No la gasta la montura de quien lanza.

Parametros nuevos de `projectile`: `damageOnce`, `victimEffects`, `instakill` y `freezeWater`; estela `snow`. Los demas proyectiles, igual.

La victima lleva 1 s de lentitud VII y fatiga minera IV y no puede saltar (`dojutsu:grounded`, DJT-500). Quien lanza lleva lentitud VII hasta
1 s o hasta que la rafaga acaba, y si puede: alli su salto es 255, que en las versiones viejas era un salto normal. El modelo es DJT-408.

Escenas en `djt403`, vistas en los dos loaders.

## 2026-12-24 · DJT-404 — Frozen Waste corre por el suelo y deja hielo

Era un area alrededor sin dano. Ahora avanza 4,3 bloques por el suelo en 12 ticks, a 0,36, y deja una fila de hielo compacto de 1 x 1, que no
caduca. Hiere (12) a quien tenga a 5 bloques, dos veces como mucho. Se para en los muros y en el agua, como en el datapack.

Distinto del datapack, a peticion del usuario: no sigue la mirada ni deja la fila en el aire, y no hiere a quien lanza al chocar.

`"trailBlock"` en `projectile` es la fila (`BlockTrail`), que usaran The God's Crossing e Intense Flow. No sale en el aire, sobre el agua,
encima de un cofre ni donde haya alguien. `BlockFill` es lo que ya usaba la cupula para no romper nada. `"releaseCaster"` suelta a quien
lanza cuando acaba. Los picos son DJT-409.

Escenas en `djt404`, vistas en los dos loaders.

## 2026-12-24 · DJT-405 — El golem de hielo es una criatura

Era un cuadrado de nieve. Entidad `dojutsu:ice_golem`, heredera del golem de nieve que invoca el datapack: 4 de vida, tira nieve a los
monstruos, la deja al andar, se derrite con el calor y la lluvia, y no suelta nada. Sin calabaza. Pide suelo y sale de el en 10 ticks. Como
el de tierra, no ataca a quien lo creo. Se ve como el del juego hasta el modelo propio (DJT-410).

Los dos golems comparten `SummonedGolem`, `GolemRise` y `GolemCreator`; el de tierra se comporta igual.

Escenas en `djt405`, vistas en los dos loaders.

## 2026-12-24 · DJT-500 — Quien esta clavado no salta

El usuario se aplico Beams of Light, salto y murio de la caida. El datapack impide saltar con `jump_boost 128`, que en las versiones antiguas
llegaba al cliente como negativo. En 1.21.1 el nivel va de 0 a 255 y el salto suma 0,1 por nivel: 12,9 de impulso, medidos 378 bloques; quien
lanzaba Kinrin Tensei Baku (255) subia 900.

- `GroundedEffect` (`dojutsu:grounded`) es la pieza comun: `ground` quita el salto, `root` clava (lentitud y sin salto), `release` suelta. El mixin
  `LivingEntityStillMixin` deja `getJumpPower` a cero, tambien con un Salto de verdad encima y en criaturas. Se quita al acabar, morir, cambiar
  de dimension o desconectarse. En el agua se puede nadar hacia arriba, como en el datapack. El bloqueo de Tsukuyomi no servia: quita ademas manos y tecnicas.
- El datapack usa el truco 43 veces: 15 con 128, que si impedia saltar, y 28 con 255, que en sus versiones se quedaba en un salto normal: solo
  la lentitud clavaba. En Kinrin se clava del todo.
- `slowness` 128 y 255 dejan la velocidad a cero y `mining_fatigue` 128 no deja romper ni tierra: hacen lo previsto, no se tocan.
- El golpe que tira al agua (`levitation 1 128`) no elevaba, pero tampoco hundia: al tick siguiente ya estaba otra vez de pie. Ahora empuja
  hacia abajo y espera 10 ticks antes de volver a sostener.
- `JumpAmplifierTest` no deja usar Salto ni levitacion con 128 o mas en codigo ni en datos; falla con el codigo de antes.
- Pruebas: `djt500_dos`, dos jugadores, NeoForge y Fabric, con el salto pulsado: suelo, borde, agua honda, charco, con Salto IV, slime, muerte,
  dimension y desconexion.

## 2026-12-24 · DJT-407 — El abanico de Ice Spear

El modelo sube en 4 ticks: un pincho de 7 bloques y ocho en abanico, hacia donde quedan los bloques. En el tick 6 se rompe en trozos y salen
los 37 bloques a la vez; antes subian por capas entre el 1 y el 4, asi que la asfixia empieza unos ticks despues. La victima queda clavada desde el
primer tick con `GroundedEffect.root` y, si algo la empuja, vuelve al centro al salir los bloques. A mas de 3 bloques no: se ha teletransportado.

`"model"` en `cells` (`CellModel`) es la pieza, y vale para otras formas. Con techo bajo se para en el fotograma que cabe y se encoge lo que falte.
`JutsuVisual.playOnce` pasa los fotogramas una vez y se queda en el ultimo. La cupula no cambia.

Un cubo solo gira en un eje: las cuatro puas de las esquinas son lonchas escalonadas. `hornear.py` ya se puede usar sin Blockbench abierto.

Escenas en `djt407`, vistas en los dos loaders.

## 2026-12-24 · DJT-408 — La rafaga de Blizzard

Sustituye a la bola de nieve: trazos en espiral alrededor de un centro vacio, de 2,6 x 2,4 x 3,5 bloques, para que se vea a traves de ella. Seis
fotogramas en bucle; cada trazo tiene un gemelo medio recorrido por detras, asi que no salta al repetir. El modelo mide la cuarta parte y crece
hasta 4 al alejarse. La caja vuelve a sus 0,25 de siempre y no cambia los choques: atraviesa a la gente y contra bloques cuenta el centro.

Al alcanzar a alguien, chocar o agotarse se abre en jirones que caen. `ImpactModel` admite ahora fotogramas en el vuelo (los suyos van detras) e
`"impactOpensFrom"`, que lo abre en el aire en vez de apoyarlo en el suelo. En `damageOnce` se abre hasta 2,5 bloques hacia la victima, sin cruzar
muros: con ella a menos de cinco golpea al salir y le taparia la vista a quien lanza. La escarcha de los pies son particulas.

La estela `snow` respeta `trailDensity`. Frozen Waste sigue igual. Escenas en `djt408`, vistas en los dos loaders.

## 2026-12-25 · DJT-409 — Los picos de Frozen Waste

En cada casilla que recorre el proyectil brota un grupo de picos de 2 x 2 bloques, inclinado hacia donde se lanza. Al acabar salen los cinco
bloques de hielo y los picos se rompen en trozos. La bola de nieve ya no se ve. Dano, alcance y fila final, igual que antes.

`"trailModel"` (`TrailModel`) es la pieza, opcional y para cualquier rastro de bloques: fotogramas, variantes, trozos, y tamano junto a quien lanza,
que es la mitad para no taparle la vista. Con techo de 2 o sin suelo a los lados salen mas pequenos; en el aire, sobre agua o en un cofre, nada.

Dos fallos vistos en partida: al modelo le faltaba la escala, y salia a menos de la mitad; y los copos de la estela quedaban dentro de los bloques
nuevos y se veian negros, asi que ahora nacen por encima. Escenas en `djt409`, vistas en los dos loaders.

## 2026-12-25 · DJT-410 — El cuerpo del Ice Golem

Cuerpo propio de 49 placas, montado por partes en Blockbench, con puas en los hombros y la cabeza. Anda con brazos y piernas alternos, levanta el
brazo derecho al tirar y al morir se separa en placas que caen y menguan en 16 ticks. Vida, bolas de nieve, tamano y comportamiento no cambian.

Cada placa es una pieza suelta de la malla. `ice_golem_modelo.py exportar` lee la pestana de Blockbench y escribe la malla de `IceGolemModel`. El brazo
se avisa con un evento de entidad; las cuentas estan en `IceGolemMotion`. El empujon del golpe mortal se anula: se llevaba las placas por el aire.

Escenas en `djt410`, vistas en los dos loaders.

## 2026-12-25 · DJT-411 — Preta absorbe Blizzard

Desvio del datapack aprobado por el usuario: `blizzard` lleva `"absorbable": true`. Da 100 de chakra y la rafaga desaparece sin herir ni helar; quien la
lanzo queda libre al momento (`NinjaProjectile.withAbsorbedCallback`). Barrera y golpe alcanzan lo mismo, cinco bloques de centro a centro, y la barrera
se mira antes. `frozen_waste` sigue sin absorberse: son picos que salen del suelo.

Escenas en `djt411_dos`, con dos jugadores, vistas en los dos loaders.

## 2026-12-25 · DJT-412 — Los jutsus de hielo se apuntan

Desvio del datapack pedido por el usuario: "los que son disparados no dependen de la punteria del usuario simplemente le dan al mob mas cercano". Los
disparos ya salian hacia donde se mira, pero herian a todo lo que tuvieran a cinco bloques.

- **`"touch"` (`TouchShape`)**, en vez de `damageRadius`: `blizzard` y `frozen_waste` hieren solo a quien toca lo que se ve, mas 0,3 bloques. No cuenta
  quien esta detras o justo al lado de quien lanza, ni a traves de un muro. Blizzard, al abrirse, hiere a 2,4 bloques de donde golpea, que es lo que
  mide abierta; tambien si se abre contra una pared o al final del vuelo.
- **`"aimed": true` en `cells` (`AimedTarget`)**: `ice_spear` sale bajo aquel a quien se mira, a 10 bloques y sin muros por medio. Sin nadie a la vista no
  se lanza ni gasta chakra.
- No cambian coste, espera ni recorrido; el dano total, tampoco (DJT-413). **Se nota:** quien estaba hasta cinco bloques mas alla del recorrido ya no
  recibe nada.

Escenas en `djt412`, con un blanco mirado y otro mas cerca a un lado, en los dos loaders.

## 2026-12-25 · DJT-419 — La Sustitucion no delata donde acabas

Vuelta al datapack: el humo sale solo en el origen, y la invisibilidad no suelta particulas. Falta el tronco, que lleva modelo.

## 2026-12-25 · DJT-418 — Los jutsus medicos dan experiencia de Medicina

Vuelta al datapack: `"skillXp"` en el JSON, para la habilidad que pide el jutsu. Healing, Regenerative y Wide Healing suman 1; Creation Rebirth, 2; Mystical
Palm, nada. Antes la Medicina solo subia gastando puntos.

## 2026-12-25 · DJT-417 — Cada jutsu medico cura a quien debe

Vuelta al datapack. Todos curaban solo al mas cercano.

- `"who"` en la familia `heal`: `self` (`regenerative_healing`, `creation_rebirth`), `group` (`wide_healing`, a 8 bloques) y `nearest` (los demas).
- Los numeros, los del `heal.mcfunction`: Regenerative Healing, regeneracion III 4 s; Wide Healing, XXI 2 s; Creation Rebirth quita siete efectos malos y da
  regeneracion XI 1 s, sin la absorcion ni la debilidad que habia anadido el port.
- El radio se mide desde los pies, en esfera, y no cuenta a la montura (`NearestTarget`).
- Wide Healing cura tambien a los enemigos que haya, como el datapack.
- Sin tocar, a la espera del usuario: `mystical_palm` (numeros y espera) y el chakra maximo de 10.000 que pide Creation Rebirth.

## 2026-12-25 · DJT-416 — Frozen Waste deja sus picos, sin bloques encima

Aprobado por el usuario sobre boceto. Dura 10 segundos (antes, para siempre) y se derrite en el orden en que broto.

- `JutsuSpikesBlock` (`dojutsu:frozen_waste`): los picos miran hacia donde iba el jutsu, que es cualquier angulo, y un modelo de bloque no gira asi. El
  suyo esta vacio y los dibuja `JutsuSpikesRenderer` con el giro, el tamano y el modelo que guarda `JutsuSpikesBlockEntity`.
- Son los modelos de DJT-409, sin tocar. Donde no cabe el bloque (hay alguien) los picos se rompen, como antes.

## 2026-12-25 · DJT-415 — Ice Rock Dome es una cupula de placas

Aprobado por el usuario sobre boceto. Dura 30 segundos (antes, para siempre). Las casillas y el aguante de cada una son los de antes: armazon como el hielo
compacto (`dojutsu:ice_rock_dome`) y placas como el cristal (`dojutsu:ice_rock_dome_plate`).

- Modelo nuevo, pestana `ice_rock_dome`. Las placas van cortadas en losas de un bloque, para que al picar caiga solo ese trozo. La cara de dentro es casi
  cristal: se ve fuera.
- `trozos.py`: ninguna casilla maciza se queda sin dibujo; si no le toca pieza, coge una de la vecina.
- Coste con nueve cupulas a la vista (`djt415_coste`): unas 1.000 imagenes por segundo en los dos loaders, igual que con nueve de bloques o ninguna.

## 2026-12-25 · DJT-414 — Hielo de jutsu: Ice Spear se queda como abanico de cristal

Aprobado por el usuario sobre boceto: nada de cubos de hielo compacto. Dura 30 segundos (antes, para siempre; en el datapack, tambien).

- `JutsuIceBlock` (`dojutsu:ice_spear`): maciza como el hielo compacto, mismo aguante, sin objetos ni agua. `PART` dice que trozo del modelo dibuja cada
  casilla; los trozos los saca `tools/modelos/trozos.py` del modelo entero, en el orden de `CellShape`. Al picar una casilla cae solo lo suyo.
- `JutsuIceBlockEntity` guarda **la hora del mundo** en que se derrite (`"meltTicks"` en `"cells"`), no lo que falta: los avisos de bloque del juego se
  paran al descargarse la zona. Probado saliendo y volviendo a entrar, y con la zona descargada.
- Modelos: `"ambientocclusion": false`. Con la sombra de esquina, las piezas que cruzan de casilla salen casi negras.
- El modelo es la pestana `ice_spear_hielo`, con un macizo al pie casi transparente para que se vea a la victima. Las piezas inclinadas se parten girando
  cada una sobre si misma: con el eje en el pie se saldrian del limite de un bloque.
- El hielo compacto que ya hubiera en un mundo no se toca. Escenas en `djt414`, `djt414_sale` y `djt414_vuelve` (estas dos, seguidas).

## 2026-12-25 · DJT-413 — Los otros cinco tambien se apuntan, con el mismo dano

Desvio del datapack pedido por el usuario.

- `rock_gun`, `rising_water_slicer`, `water_severing_wave` y `wind_torpedo` usan `"touch"` (DJT-412): hieren solo a quien tocan. Las medidas son las del
  dibujo; en los largos cuenta tambien la cola.
- `kirin`: `"aimed"` y `"aimedSpread": 5` en `AreaEffect`. Cae sobre quien se mira, a 20 bloques y sin muros por medio, y hiere a quien este a 5 de el. Sin
  mirar a nadie no se lanza ni cobra. En el datapack caia un rayo sobre cada uno de los que hubiera a 20 bloques.
- **El total no cambia.** Al herir solo al tocar se perdian golpes, asi que `"oncePerVictim"` da uno solo a cada uno, con lo que antes sumaban todos. No
  puede pasarse, ni a quemarropa ni con un blanco grande. `"nearDamage"` guarda lo que ya daban de menos muy de cerca.

| Jutsu | Antes: golpes × daño = total | Ahora: golpes × daño = total |
|---|---|---|
| Wind Torpedo | 3 × 6 = 18 (a menos de 2,5 bloques, 2 × 6 = 12) | 1 × 18 = 18 (a menos de 2,5 bloques, 1 × 12) |
| Rising Water Slicer | 3 × 6 = 18 (a menos de 3,5 bloques, 2 × 6 = 12) | 1 × 18 = 18 (a menos de 3,5 bloques, 1 × 12) |
| Frozen Waste | 2 × 12 = 24 | 1 × 24 = 24 |
| Blizzard | 1 × 12 = 12 | igual |
| Water Severing Wave | 1 × 6 = 6 | igual |
| Rock Gun | 1 × 6 = 6 | igual |
| Kirin | 1 × 24 a todos los que hubiera a 20 bloques | 1 × 24 al mirado y a quien esté a 5 bloques de él |

Medido en el juego con `djt413_dano`, 37 casos, en los dos loaders. Escenas de punteria en `djt413`.

## 2026-12-24 · DJT-501 — La burbuja comun de Shinra Tensei y Preta

- Un solo modelo (`gravity_shell`, con su `.bbmodel`) para las tres. Es una esfera de cubos; `ShellBuffers` lleva las esquinas a la esfera de verdad,
  la tine y decide lo opaca que es segun lo de canto que se mire: centro casi invisible y borde marcado. `ShellLook` dice color, borde, borrado y parpadeos.
- `preta_neck`: el cuello de luz por el que Preta se traga un jutsu.
- `CasterPose`: palma al frente, o brazos en cruz y algo elevado. La trae el dibujo y solo existe en los clientes; elevar es del mixin `PlayerLiftMixin`.
- Hechos con `tools/modelos/gravity_shell_modelo.py`, sin Blockbench.

## 2026-12-24 · DJT-502 — Shinra Tensei del Rinnegan

- Dos versiones segun el ojo (`ShinraForce`). La normal: 750 de chakra, 10 bloques en esfera, 10 de dano hasta 4 bloques y 6 hasta el borde, sin romper nada, y un
  segundo sin dano para quien lanza. El golpe es inmediato; la burbuja gris crece 5 ticks hasta donde llega el golpe y se borra en otros 5.
- Lanza hacia fuera flechas, kunais y jutsus (`ShinraDeflection`), sin apuntar. **Pasan a ser de quien los desvia**: no le dan a el y si pueden danar a quien los
  lanzo. Para eso, `NinjaProjectile.shooter` sustituye al lanzador guardado en cada tecnica. El tridente, la perla y la marca del kunai de Minato siguen siendo de su
  dueno. No se desvian el meteorito ni los proyectiles invisibles, que son guias de su habilidad.
- Aprobado por el usuario y distinto del datapack: dano mucho menor de cerca (alli, hasta unos 35), no rompe terreno y desvia proyectiles.

## 2026-12-24 · DJT-503 — Shinra Tensei del Rinne-Sharingan

- La grande: 600 de chakra, 12 bloques, 30 de dano hasta 5 bloques bajando a 8 en el borde. Burbuja blanca que crece 12 ticks, un solo destello alrededor de quien
  lanza (nunca a pantalla completa), brazos en cruz, algo elevado solo en el dibujo, y polvo tres segundos.
- `Crater`: unos 18 bloques de ancho y 3 de hondo, con el borde en ocho puntas. Se abre con la onda y no suelta bloques. No hace nada sin `mobGriefing`. No toca lo
  irrompible ni la obsidiana, ni lo que guarda algo ni lo de al lado, ni nada pegado a agua o lava. Deja siempre un bloque firme debajo, asi que no abre cuevas ni
  agujerea islas. Donde no hay suelo cerca (precipicio, muro, casa) no toca la columna. No levanta tierra donde haya alguien ni copia bloques valiosos.
- Aprobado por el usuario y distinto del datapack: dano menor (alli, hasta unos 46) y crater propio en vez de 54 vagonetas de TNT.

## 2026-12-24 · DJT-504 — Preta absorbe jutsus

- Se quitan la Absorcion y la Resistencia inventadas. `PretaBarrier`: diez segundos, alcance de 5 bloques, 100 de chakra por jutsu sin pasar del maximo. El
  jutsu lo mira el propio proyectil antes de moverse y de golpear, asi que tambien vale a quemarropa, y desaparece: con dos Preta cerca paga solo al mas proximo.
  Se quita al morir, cambiar de dimension, desconectarse o quedarse sin el ojo.
- **La marca**: `"absorbable": true` o `false` en el JSON del jutsu. `AbsorbableMarkTest` falla si uno que vuela no lo dice. En codigo, `NinjaProjectile.withAbsorbable`; por
  defecto no, porque un kunai usa el mismo proyectil. Marcados: 19 jutsus y los ataques de Matatabi, Isobu, Son Goku y Saiken.
- Red de rayos, asesinato por vapor y pua de acero son de zona en el mod: a quien tiene Preta no le hacen nada y pagan una vez, al mas cercano.
- Se ve: burbuja quieta de 1,4 bloques que parpadea dos veces al acabar; el jutsu encoge y entra por un cuello de luz.
- Aprobado por el usuario y distinto del datapack: cobra los 150 (alli solo se pedian), descansa 10 segundos despues de acabar (alli se encadenaba), no absorbe los
  propios, y todo lo que se absorbe desaparece (alli, cinco seguian golpeando y pagaban en cada tick).

## 2026-12-24 · DJT-505 — Preta roba chakra a golpes

- Con Preta puesto, cada golpe de la mano o de un arma roba hasta 100 de chakra al jugador golpeado, o lo que le quede; una criatura da 100. Un robo por tick, y no
  con golpes que no hacen dano (recien golpeado, creativo, sin PvP, soporte de armadura).
- Se ve: cuatro hilos violeta con el centro blanco, de la victima al ninja, 15 ticks.
- Aprobado por el usuario y distinto del datapack: roba a quien se golpea (alli, al jugador mas cercano) y nunca da mas de lo que la victima tenia.

## 2026-12-24 · DJT-501 — los modelos hechos con script son borradores

- `gravity_shell`, `preta_neck` y `preta_neck_1` salieron de un script. El usuario quiere que los modelos se monten en Blockbench, por partes, para verlos mientras se hacen.
  Quedan como borradores hasta montarlos alli. El script ya no pisa los `.bbmodel`.

## 2026-12-24 · DJT-503 — el crater deja enteras las casas

- Encontrado en partida: al lanzar la grande dentro de una casa, el crater quitaba la fila alta de los muros. Ahora, por encima de los pies de quien lanza, solo cuenta
  como suelo el terreno natural (una cuesta); un muro o un tejado hacen que esa columna no se toque.

## 2026-12-24 · DJT-501 — burbuja y cuello montados en Blockbench

- `gravity_shell` (16 anillos con nombre), `preta_neck` y `preta_neck_1` (boca, medio y punta) se han montado en Blockbench, cada uno en su pestana, con la textura
  pintada alli, y se exportan desde alli. Sustituyen a los borradores. `gravity_shell_modelo.py` solo guarda las medidas.

## 2026-12-24 · DJT-501 — retoques tras verlo en partida

- El cuello de Preta era un tubo de tres escalones; ahora es un cono de doce tramos, blanco, como en el boceto. Corregido en sus pestanas de Blockbench. El de dentro lleva
  una tapa por tramo: sin ella, quien lanza veia huecos.
- La burbuja se borra a menos de 4 bloques de la camara: al pasar por encima de la victima le ponia un velo gris.
- Probado con dos jugadores en NeoForge y Fabric (`djt501_dos.py`): cifras, desvio, crater (cofres, agua, cueva, precipicio, isla, casa, gente dentro, `mobGriefing`),
  absorcion, robo, maximo de chakra, dos Preta a la vez, muerte, dimension, desconexion y quitarse el ojo.

## 2026-12-24 · DJT-503 — sin crater no hay borde

- Encontrado por el usuario en partida: sobre un suelo de un bloque de grosor no se cavaba nada, pero el borde de tierra salia igual. Ahora cada petalo se levanta solo si
  se ha quitado algo justo a su lado, yendo hacia el centro (`CraterShape.inward`). En un precipicio o junto a una casa salen solo los que tienen hoyo delante.
- Con esto el usuario da por buena la tanda 7: se cierran DJT-501 a DJT-505.

## 2026-12-24 · DJT-506 — modelos de Chibaku Tensei

- Tres modelos montados en Blockbench por partes, cada uno en su pestana, con `tools/modelos/chibaku_modelo.py`: `chibaku_core` (bolita negra y halo blanco; otro
  fotograma con rayos), `chibaku_ball` (26 losas desiguales y 11 piedras clavadas; cinco fotogramas de montaje y uno agrietado) y `chibaku_rocks` (tres rocas).
- Las juntas se calculan donde una losa toca a otra, asi que son finas y siguen a las losas. Desde dentro se mide cuanto cielo se ve: un 0,5 %, en rendijas.
- Hechos desde cero con la ficha 3.56. El plugin de Blockbench rechaza el codigo con dos barras seguidas, tambien dentro de una imagen en base64: van escapadas.

## 2026-12-24 · DJT-507 — como se ve Chibaku Tensei

- `ChibakuFx`: la bolita negra nace entre las palmas y sube, un unico destello, grietas en el suelo, rocas que suben, la bola que se cierra por losas con polvo, las grietas
  claras y el final por partes. Como mucho tres dibujos a la vez y unas 16 particulas por tick, con golpes sueltos al cerrarse y al reventar. No cambia ningun bloque.
- `RockSwarm`: todas las rocas en un solo dibujo; cada cliente calcula donde esta cada una con cuentas puras. `GroundCracks`: rayas quebradas que siguen la altura del suelo.
- `JutsuVisual` gana tres cosas: ensenar un fotograma hasta que se le diga otro, viajar desde otro sitio creciendo, y agrietar el suelo. Dos posturas: palmas juntas y brazo en alto.
- Visto en partida: quedaba un hueco de 25 por 7 grados, mas ventana que rendija. Una losa estirada en Blockbench lo deja en 3 grados; en total se ve un 0,24 % del cielo.
  Con varios dentro, se juntan mas al centro por lo mismo.

## 2026-12-24 · DJT-508 — encierro, escape y casos de Chibaku Tensei

- `ChibakuAim` apunta con la mirada (64 bloques, a los que esten a 5 de ese punto, 6 como mucho). Sin nadie, o con menos de 8 bloques libres encima, no se lanza ni cobra.
- `ChibakuPrison` lleva la bola: 2 s subiendo, en los que la victima aun puede usar sus tecnicas, y 5 encerrada. Se rompe con 12 golpes desde dentro o 60 de dano desde fuera, o
  si quien la lanzo muere, se va o cambia de dimension; entonces se abre sin dano y se baja despacio.
- `EntombedEffect` quita velocidad, salto y gravedad con atributos. Caduca solo: si algo falla nadie se queda en el aire. No deja usar objetos ni tecnicas, pero si golpear.
- `ChibakuReturns` guarda con el mundo de donde salio cada uno. Desconectarse dentro: se vuelve al suelo con los 12 de dano. Cerrar el mundo: al suelo y sin dano.
- La bola que se golpea es `RockBallEntity`, una caja invisible de 7 bloques; los jutsus de dano en zona tambien la rompen.
- Trampa de las pruebas: con la camara fuera del jugador, su cliente no manda su posicion; quien juega tiene que hacer de victima en primera persona.

## 2026-12-24 · DJT-509 — dano y caida de Chibaku Tensei

- 12 al reventar, tambien a los no-muertos (antes los curaba), y 6 como mucho por la caida: se limita lo acumulado en cada tick. Las criaturas enormes reciben los 12 sin encierro.
- El golpe no empuja: en la primera prueba movia a la victima cuatro bloques, que junto a un precipicio era tirarla. Si debajo no hay suelo firme se la devuelve a donde la
  cogieron, y si ese suelo ya no esta, al sitio firme mas cercano.
- Probado con dos jugadores en NeoForge y Fabric (`djt506_dos.py`, `djt506_reabrir.json`): cifras, no cobrar, techo, precipicio, varios, dos ninjas, escape, desconexion,
  muerte, dimension y cierre del mundo con gente dentro. El juego caido de golpe, solo en NeoForge: ese codigo es comun.

## 2026-12-24 · DJT-510 a DJT-517 — tanda corta de los ojos

El usuario probo Chibaku Tensei en partida («ya lo probe, empieza la tanda corta»), asi que DJT-506 a DJT-509 quedan cerrados.

- **DJT-510, Chakra Blades:** 0,36 por tick y 47 ticks, unos 17 bloques. A esa velocidad ya no podian pararse en la primera criatura: ahora las cruzan y solo
  las frenan los bloques y el agua, como en el datapack.
- **DJT-511, Camino Asura:** cinco misiles a 3 grados, de 1,6 cada uno. Llegan en el mismo tick, y Minecraft solo cuenta el primer golpe: a quien ya ha recibido uno
  de ese disparo se le quita la invulnerabilidad para que cuenten los demas.
- **DJT-512, receptor negro:** `BlackReceiverAbility`. Hiere una vez a cada uno a tres bloques y se clava. `JutsuVisual` ya respeta la inclinacion de la entidad.
- **DJT-513, Camino Animal:** lobo domado con la etiqueta `dojutsu.animal_path`.
- **DJT-514, Camino Humano:** el mismo `instant_damage` 5 del datapack (192), pero a uno y a tres bloques. `EyeAbilityEffects.harm` lo aplica a nombre de quien lanza.
- **DJT-515, Camino Naraka:** los efectos de `full_heals`. El Rey del Infierno son cuatro fotogramas (boca cerrada y abierta, dos llamas); sale del suelo y se hunde.
- **DJT-516, vision de chakra:** el servidor solo dice a cada jugador si la tiene; el contorno lo pone su cliente con dos mixins por loader. Se quita el efecto
  brillante y se borran de los mundos guardados los equipos `dojutsu.cv.*`.
- **DJT-517, vision nocturna:** el efecto de Minecraft, sin icono, renovado antes de los 200 ticks para que no parpadee. No toca la de una pocion.
- Modelos nuevos, hechos en Blockbench desde cero con la ficha 3.60: `black_receiver`, `human_soul` y `king_of_hell`. Una vez el montaje perdio grupos enteros sin
  avisar: ahora se cuentan las piezas antes de exportar.
- Probado con dos jugadores en NeoForge y Fabric (`djt510_dos.py`).

## 2026-12-24 · DJT-518 a DJT-520 — retoques de la tanda corta

- **DJT-518, receptor negro:** hoja plana de 3x1 con la punta en bisel, girada 45 grados para que no desaparezca vista de canto.
- **DJT-519, Rey del Infierno:** cuatro fotogramas mas (4 a 7) con la lengua que acaba en dos brazos. `NarakaPathAbility.frame` la saca despues de abrir la boca y
  la recoge antes de cerrarla.
- **DJT-520, vision nocturna:** tambien el Byakugan, el Ketsuryugan y el Tenseigan, encendidos y con menos de 98 de fatiga, como en su `main` del datapack.
- Visto en el juego en NeoForge y Fabric.

## 2026-12-24 · DJT-521 y DJT-522 — receptor negro y Camino Asura, tras probarlos el usuario

- **DJT-521, receptor negro:** desvio del datapack decidido por el usuario: hiere solo a quien toca. `EyeAbilityEffects.touchedAlong` mira el tramo entero que
  recorre la punta en cada tick, cortado en el primer bloque. Sale de la mano hacia el punto de la mira (`aimPoint` y `towards`).
- **DJT-522, Camino Asura:** 1,5 por tick y 59 ticks: los mismos 88 bloques. Cada estallido hiere a 2 bloques. Como los misiles van abiertos, los de los lados pasarian
  de largo: cuando uno da a alguien, los que pasan a 2 bloques de el estallan en su punto mas cercano. Por detras, la llama tapaba el misil: ahora es mas estrecha.
- Con la camara fuera, el arnes no manda la inclinacion de quien juega: en las escenas de lado va en el `tp`.
- `djt510_dos.py video_` saca una foto por tick, para montar videos a velocidad real.

## 2026-12-25 · DJT-523 — Chakra Blades corta a dos bloques

- El usuario cierra DJT-510 a DJT-522 tras ver los videos y las fotos.
- **DJT-523:** desvio del datapack decidido por el usuario: `CUT_RADIUS` pasa de 5 a 2, medido del centro de la bandada al punto mas cercano de la criatura. Ya no
  corta a traves de un bloque (`EyeAbilityEffects.isExposed`, que tambien usa Asura). Velocidad, alcance y golpes repetidos, igual.
- Visto en NeoForge y Fabric: a 1,5 bloques recibe 6; a 3,5 bloques, nada; a menos de 2 pero tras un muro, nada. Asura sigue dando 8 y nada tras el muro.

## 2026-12-25 · DJT-524 — costillas del Susanoo en 3D, con encender y apagar

- El usuario aprueba la propuesta entera (ficha M12), con los huesos mas tenues en primera persona.
- **Modelos**, en Blockbench desde cero con la ficha 3.52: `susanoo_ribs` (0, el hueso; 1, solo el borde) y `susanoo_flames` (cuatro fotogramas). En gris; los tine
  `SusanooRenderer` con `SusanooPalette.rgb` y `rim`.
- **Red:** `SusanooAvatar` pone un `JutsuVisual` pegado al dueno, con el color y la hora a la que empieza y acaba (`SusanooLook`). Ya no manda particulas, que eran de
  34 a 79 por tick. Si se pierde o se cambia de dimension, sale otro ya formado.
- **Dibujo:** `SusanooReveal` dice lo que se nota de cada punto al formarse, al consumirse y en primera persona. Llamas a menos de 32 bloques y en los ocho mas
  cercanos; nada a mas de 96.
- El dibujo normal de Minecraft no pinta lo que baja del 10 % de opacidad y cortaba el desvanecido de primera persona de golpe: ahi se usa el del faro, con cada cara
  partida en cuadritos.
- **Morir lo apaga**, como `main/respawn` del datapack: `RespawnHandler` se lo saltaba y seguia encendido, y cobrando, al reaparecer.
- Los seis niveles ensenan de momento las costillas. Escenas en `tools/pruebas/djt524.py`. Visto en NeoForge y Fabric con un solo jugador.

---

## Susanoo · DJT-525 — El esqueleto, y subir de etapa

- **Que:** a partir de la etapa 2 el Susanoo es un esqueleto de 4 bloques. Sale de abajo arriba en 20 ticks mientras las costillas se
  van por donde el va llegando. De la 3 a la 6, el mismo con una capa mas de llamas por etapa. Todo se apaga en 10 ticks.
- **Modelos** (Blockbench, `tools/modelos/susanoo_modelo.py torax|calavera|brazo`): `susanoo_spine` (920), `susanoo_skull` (921; el
  fotograma 2 son los ojos y los dientes) y `susanoo_arm` (922; 0 y 1 el izquierdo, 2 y 3 el derecho). Van sueltos porque no caben
  juntos en un modelo de item y porque los brazos se mecen; donde van lo dice `SusanooRenderer`.
- **`SusanooLook`** lleva ahora la etapa y el tick en que empezo a salir el esqueleto: subir mas no repite la animacion y quien entra
  despues lo ve formado. `SusanooReveal` trabaja con alturas (`front`) en vez de con partes, para que costillas y esqueleto compartan
  el mismo borde.
- **Primera persona:** mas visible arriba y a los lados; abajo queda igual. Para que no se noten cantos no se dibujan los topes de las
  piezas y las puntas se funden, porque donde se pisaban dos se veia un recuadro mas oscuro.
- **Desvio del datapack, decidido por el usuario:** el nivel 3 es el humanoide y el 4 la armadura. Cambian el nombre y el color de
  Itachi, no el coste ni la proteccion.
- **Pruebas:** `tools/pruebas/djt525.py`, en los dos loaders: etapas, tiempos, apagar a medias, visual perdido, nadar, planear, y dos
  jugadores a la vez, tambien uno que se va y vuelve. Suite: 1359 pruebas, 0 fallos.
- **Visto de paso:** con camara fija, una escena que siga a otra en la que se anda sigue andando; las quietas van antes.
- **Retoque de las manos** (pedido por el usuario al aprobarlo): palma mas ancha, dedos separados y con borde propio, de la mitad de ancho
  que el de los demas huesos (`line` en `susanoo_modelo.py`); el brazo va a 4 pixeles por unidad.

---

## Susanoo · DJT-526 — Movimientos

- **Que:** brazos cruzados al agacharse, pegados al nadar y planear, recogidos junto a las paredes (cada brazo por su lado), encoger hasta
  un 60 % bajo techos bajos, subir a la cintura del jinete al montar y llamas inclinadas al correr. Solo dibujo, solo cliente.
- **Dominio:** `SusanooStance` (la postura, de 0 a 1 en cada cosa, que se acerca un 25 % por tick a lo que toca; al volver a crecer, un
  12 %) y `SusanooArm` (angulos del brazo en cada postura).
- **Cliente:** `SusanooMotion` mira el sitio una vez por tick con rayos: cuatro a los lados y hasta tres hacia arriba, uno de ellos seis
  ticks por delante para encoger antes de llegar. Una pared delante no cuenta como techo.
- **Modelo:** `susanoo_arm` se parte por el codo: fotogramas 0 y 1, del hombro al codo; 2 y 3, antebrazo y mano izquierdos; 4 y 5, derechos.
- **Pruebas:** `tools/pruebas/djt526.py` en los dos loaders. El arnes ya hace andar al jugador con camara fija y lo para al acabar.

---

## Susanoo · DJT-527 — Rendimiento

- **Que costaba:** cada cara se tenia que recalcular y volver a mandar en cada cuadro. Diez esqueletos eran mas de cinco milisegundos, y el
  propio en primera persona, que ademas parte cada cara en trozos, casi medio.
- **`SusanooMeshes`** (cliente): ya formado, cada pieza se pinta una vez por color y por lado (ocho) y se guarda en la tarjeta grafica; en
  cada cuadro solo se dice donde va. Se dibujan todas juntas al acabar las criaturas (`AFTER_ENTITIES` en los dos loaders). Mientras se
  forma o se consume sigue el camino de antes, cara a cara, y con su coste.
- **Desde dentro:** `shaders/core/susanoo_inside` calcula en la tarjeta la misma transparencia que `SusanooReveal.own`, que sigue siendo
  quien da los numeros. Si no se pudiera cargar se vuelve al camino de antes, que ya no calcula puntos repetidos ni lo que cae fuera de la
  pantalla.
- **Medidas** (`tools/pruebas/djt527.py`; fotogramas por segundo, media de 4 rondas alternadas, 10 medidas por ronda de los diez y 6 del
  propio, sin limite de fotogramas, RTX 5090 y Ryzen 7 5700X; entre parentesis, ms por fotograma):

| Caso | NeoForge antes | NeoForge despues | Fabric antes | Fabric despues |
|---|---|---|---|---|
| Sin ellos | 1225.8 (0.816) | 1215.8 (0.823) | 1232.8 (0.811) | 1244.3 (0.804) |
| Diez, costillas | 423.9 (2.359) -65.4 % | 1124.8 (0.889) -7.5 % | 459.8 (2.175) -62.7 % | 1160.1 (0.862) -6.8 % |
| Diez, esqueleto | 162.2 (6.163) -86.8 % | 1124.5 (0.889) -7.5 % | 180.6 (5.537) -85.4 % | 1139.2 (0.878) -8.5 % |
| Diez, etapa 6 | 160.4 (6.233) -86.9 % | 1113.7 (0.898) -8.4 % | 178.0 (5.617) -85.6 % | 1151.8 (0.868) -7.4 % |
| Propio, apagado | 1560.5 (0.641) | 1561.1 (0.641) | 1577.8 (0.634) | 1646.8 (0.607) |
| Propio, costillas | 1242.8 (0.805) -20.4 % | 1551.0 (0.645) -0.6 % | 1267.7 (0.789) -19.7 % | 1616.2 (0.619) -1.9 % |
| Propio, esqueleto | 895.4 (1.117) -42.6 % | 1566.6 (0.638) +0.4 % | 934.3 (1.070) -40.8 % | 1617.7 (0.618) -1.8 % |

- **Ruido:** la primera ronda sale distinta de las otras, y dos pasadas iguales se separan uno o dos puntos. Una version intermedia dio -10.0 %
  en Fabric con diez esqueletos.
- **Limites, en los dos loaders:** llamas a 31 bloques si y a 33 no; el Susanoo a 95 si y a 97 no; de diez en fila, los dos mas lejanos sin llamas.
- **Aspecto:** desde dentro, comparado pixel a pixel con lo anterior en NeoForge: tres pixeles distintos con costillas y ninguno con esqueleto.
- **Sin probar:** con mods de sombreadores (Iris, Oculus), y en un equipo mas modesto.
- **Visto de paso:** en Fabric, con camara fija, el jugador se puede quedar hundido en el suelo al rehacerlo la prueba; ya pasaba en DJT-525.
- **Pruebas:** 1363, 0 fallos; repetidas en los dos loaders las escenas de DJT-525 y DJT-526 que toca el cambio.

## Susanoo · DJT-528 — Formarse y consumirse en la tarjeta grafica

- **Que costaba:** mientras se formaba, cada cara se recalculaba en cada cuadro. Diez esqueletos a la vez quitaban el 91 % de los fotogramas.
- **`shaders/core/susanoo`** (sustituye a `susanoo_inside`): calcula en la tarjeta por donde va el borde y su brillo, el vaiven de los brazos,
  el tamano de las llamas y lo que se ve desde dentro. `SusanooReveal` sigue dando los numeros. Las piezas guardadas llevan en la normal, que
  no se usa porque no hay luces, de que brazo o de que capa de llamas son.
- **Menos piezas al formarse:** cuerpo y brazos van en una, y todas las llamas en otra. Lo comun se manda una vez por Susanoo. Ya formado no
  cambia nada.
- **Quitado:** el calculo cara a cara de `SusanooBuffers`, y con el la salida de emergencia si no cargara el sombreador: entonces Minecraft
  ya no acaba de cargar los recursos.
- **Medidas** (`tools/pruebas/djt528.py`, volviendo a formarse sin parar; antes, 2 rondas; despues, 4; entre parentesis, ms por fotograma):

| Caso | NeoForge antes | NeoForge despues | Fabric antes | Fabric despues |
|---|---|---|---|---|
| Sin ellos | 1144.6 (0.874) | 1172.8 (0.853) | 1115.6 (0.896) | 1219.1 (0.820) |
| Diez, costillas | 363.6 (2.750) -68.2 % | 1070.8 (0.934) -8.7 % | 387.4 (2.581) -65.3 % | 1145.6 (0.873) -6.0 % |
| Diez, esqueleto | 103.6 (9.656) -91.0 % | 1066.6 (0.938) -9.1 % | 115.1 (8.686) -89.7 % | 1134.3 (0.882) -7.0 % |
| Diez, etapa 6 | 103.0 (9.709) -91.0 % | 1057.5 (0.946) -9.8 % | 116.3 (8.598) -89.6 % | 1111.5 (0.900) -8.8 % |
| Propio, costillas | -5.6 % | +4.1 % | +2.4 % | +0.2 % |
| Propio, esqueleto | -21.8 % | -1.6 % | -15.9 % | +0.0 % |

- **Ruido:** dos pasadas iguales se separan uno o dos puntos, asi que la etapa 6 en NeoForge queda pegada al limite del 10 %.
- **Aspecto:** a medias, por fuera y desde dentro, comparado con lo anterior en NeoForge. Por fuera, a ojo, porque las llamas no caen en el
  mismo fotograma. Desde dentro, menos de 100 puntos distintos de 921600 al formarse, y hasta 431 al consumirse.
- **Tambien visto:** subir antes de que acaben las costillas y apagar a medias, en los dos loaders; dos jugadores formandose a la vez, en los dos.
- **Sin probar:** con mods de sombreadores (Iris, Oculus), y en un equipo mas modesto.
- **Visto de paso:** en Fabric, con camara fija, no sale el propio jugador; pasa tambien sin Susanoo y en pasadas anteriores.
- **Pruebas:** 1362, 0 fallos. Una menos: dos comprobaban cuentas que ahora hace el sombreador, y hay una nueva.

## Susanoo · DJT-529 — El nivel 3 de Itachi, con el modelo del usuario

- **De quien es el modelo:** lo hizo el usuario (`susanoo_itachi.bbmodel`, 502 cubos, cuatro brazos). Aqui solo se adapta: no se quita ni se
  cambia ningun cubo. En `tools/modelos/` hay una copia identica.
- **Malla propia:** 391 cubos giran en varios ejes y los modelos de Minecraft no lo admiten. `susanoo_malla.py` saca la malla y las texturas,
  y `SusanooModel` las carga. El cuerpo se hace translucido al sacar la textura; los ojos quedan opacos.
- **`SusanooGuardian`:** quien tiene cuerpo propio, desde que nivel, su alto y a que distancia de una pared recoge los brazos. Itachi, del 3 al 6.
- **`SusanooLimb`:** posturas de sus brazos, como giros desde la postura en que estan modelados.
- **Una sola pieza:** al principio iba en seis y costaba hasta un 22 %. Ahora cuerpo y brazos van juntos y el sombreador mece los cuatro; si
  alguno se dobla, vuelven a ir por separado. Cambiar de textura ya no obliga a preparar otra vez el sombreador.
- **Color de Itachi:** rojo en los seis niveles. Antes el esqueleto se volvia naranja en el 3 y en el 6; ahora el naranja lo trae el modelo.
- **Medidas** (`tools/pruebas/djt529.py fps_`, diez a la vez, 4 rondas; entre parentesis, ms por fotograma):

| Caso | NeoForge en seis piezas | NeoForge | Fabric en seis piezas | Fabric |
|---|---|---|---|---|
| Sin ellos | 937.2 (1.067) | 945.8 (1.057) | 964.2 (1.037) | 964.0 (1.037) |
| Diez, formados | 812.5 (1.231) -13.3 % | 881.2 (1.135) -6.8 % | 819.7 (1.220) -15.0 % | 886.1 (1.129) -8.1 % |
| Diez, formandose | 745.3 (1.342) -20.5 % | 864.8 (1.156) -8.6 % | 749.6 (1.334) -22.3 % | 875.2 (1.143) -9.2 % |
| Propio, formado | +3.0 % | +1.9 % | +1.8 % | +4.0 % |
| Propio, formandose | -5.4 % | -5.3 % | -3.2 % | -1.1 % |

- **Ruido:** las rondas sin Susanoo se separan hasta un 14 % entre si, asi que Fabric formandose queda pegado al limite del 10 %.
- **Guia:** `docs/GUIA_MODELOS_SUSANOO.md`, para los proximos modelos del usuario.
- **Visto en los dos loaders:** de frente y por detras, salir del esqueleto, consumirse, primera persona, pasillo, techo de dos bloques,
  pared, agacharse, andar, nadar y dos jugadores, con uno que entra tarde. El esqueleto de Sasuke, igual que antes.
- **Se nota:** el cuerpo es macizo y desde fuera casi no se ve a quien va dentro.
- **Sin probar:** con mods de sombreadores (Iris, Oculus), y en un equipo mas modesto.
- **Pruebas:** 1364, 0 fallos.

## Susanoo · DJT-530 — El nivel 4 de Itachi, con el modelo del usuario

- **De quien es el modelo:** lo hizo el usuario (`susanoo_blindado_armas.bbmodel`, 1064 cubos, dos brazos, espada y escudo). No se quita ni
  se cambia ningun cubo. En `tools/modelos/` hay una copia identica.
- **Tamano:** 6 bloques medidos con el cuerpo, de los pies a la melena. La espada llega a 7,6 y no cuenta.
- **`SusanooGuardian.ITACHI_ARMOUR`:** del nivel 4 al 6. **`SusanooLook.former`:** el modelo que habia antes, que se consume por donde llega el
  nuevo. Se dibuja primero el que se va; al reves, el borde del nuevo lo tapaba y se veia un hueco en el pecho.
- **Armas:** pieza aparte, que se encoge hacia el puno donde no cabe (`SusanooStance.holding`). Solo dibujo.
- **Pasillos:** el cuerpo mide unos 6 bloques de ancho, asi que tambien encoge entre paredes, no solo bajo un techo.
- **Una sola textura:** con el doble de cubos costaba lo mismo que el nivel 3, asi que lo caro no eran los cubos. `susanoo_malla.py` junta las
  cuatro imagenes de Itachi en una, con los mismos pixeles, y dibujar un modelo ya no cambia de textura.
- **Medidas** (`tools/pruebas/djt530.py fps_`, diez a la vez, 4 rondas):

| Caso | NeoForge, 4 texturas | NeoForge, una | Fabric, 4 texturas | Fabric, una |
|---|---|---|---|---|
| Formados | -5.2 % y -7.2 % | -4.3 % | -7.5 % y -4.8 % | -7.4 % |
| Del esqueleto a la armadura | -9.8 % y -10.7 % | sin medir | -9.6 % y -7.9 % | sin medir |
| Del nivel 3 al 4 | sin medir | -7.2 % | sin medir | -8.5 % |

- **Ruido:** dos pasadas iguales se separan hasta tres puntos.
- **Visto en los dos loaders:** de frente, de lado y por detras, del nivel 3 al 4, consumirse, primera persona, pasillo, techos de 3, 5 y 7,
  pared a cada lado, agacharse, nadar y dos jugadores. Andar, solo en NeoForge.
- **Sin probar:** montar y planear con este modelo, mods de sombreadores (Iris, Oculus), y un equipo mas modesto.
- **Pruebas:** 1365, 0 fallos.

## Susanoo · DJT-531 — Itachi, del mismo rojo anaranjado en todas sus fases

- **Por que:** pasaba de rojo rosado (1 y 2) a naranja (3) y a rojo anaranjado (4). El usuario quiso que todas fueran como la 4, que no cambia.
- **Fases 1 y 2:** `SusanooPalette.ITACHI` pasa de `D8261C` a `E0541C`; el borde claro y las llamas salen de ahi.
- **Fase 3:** `susanoo_malla.py` gira solo el tono de su textura (`TONOS`). El brillo y la saturacion no cambian, y los ojos quedan amarillos.
  Sus llamas ya eran del tono de las de la 4. El `.bbmodel` no se toca.
- **Fases 5 y 6:** ensenan la armadura; no quedaba ningun naranja especial.
- **Ajuste:** con `DC461E` y un giro mayor, las tres primeras aun se veian mas rosadas que la 4.
- **Visto en los dos loaders** (`tools/pruebas/djt531.py`): las cuatro fases juntas con el color final, de dia y de noche. Formarse, consumirse,
  primera persona, niveles 5 y 6 y el esqueleto de Sasuke, sin cambios, se vieron antes de ese ultimo ajuste.
- **Rendimiento:** sin repetir; no cambia como se dibuja.
- **Pruebas:** 1366, 0 fallos.

## Susanoo · DJT-532 — Se ve a quien lo lleva, y las fases 1 y 2 de Itachi mas vivas

- **Fases 1 y 2:** el tono salia marron porque el relleno de los huesos tapa la mitad y se mezcla con el fondo. Ahora se pinta dos veces en la
  misma malla, solo en Itachi (`SusanooPalette.isVivid`), y el tono pasa a `FF5A1E`. No hay piezas nuevas que dibujar.
- **Fases 3 y 4:** `susanoo_malla.py` guarda en cada esquina cuanto se nota (`CLARO`). Por debajo de unos 2 bloques queda entre un 16 y un 38 %,
  y sube suave hasta estar entero hacia los 3. Los costados y los brazos bajan mas, porque de lado se suman varias capas.
- **Caras interiores:** mas de la mitad de las del manto quedan tapadas por otras. Al aclararlo se verian, asi que se calcula con rayos cuales
  no se ven desde fuera (`a_la_vista`) y esas se borran en la zona baja. No se quita ningun cubo. Tarda un par de minutos y se guarda en `build/`.
- **No cambian:** manos, armas, llamas, cara, melena ni la primera persona (`SusanooBuffers` no hace caso de esa nota desde dentro).
- **Medidas** (`tools/pruebas/djt530.py fps_`, diez a la vez): formados -3.0 % en NeoForge y -5.4 % en Fabric; del nivel 3 al 4, -6.5 % y -5.6 %.
  El ultimo retoque de los costados de la fase 3 es posterior; solo cambia numeros de la malla.
- **Visto** (`tools/pruebas/djt532.py`): de frente, de lado, por detras y de cerca, de dia y de noche, las cuatro fases juntas, formarse, agacharse
  y dos jugadores, en los dos loaders. En Fabric, con camara fija, no sale el propio jugador; al otro si se le ve dentro.
- **Se nota:** por detras, las llamas siguen tapando bastante al jugador.
- **Pruebas:** 1366, 0 fallos.

## Susanoo · DJT-533 — El nivel 3 de Sasuke, con el modelo del usuario

- **De quien es el modelo:** lo hizo el usuario (`susanoo_morado.bbmodel`, 896 cubos, cuatro brazos, casco y arma de llamas). No se quita ni se
  cambia ningun cubo. En `tools/modelos/` hay una copia identica.
- **`SusanooGuardian.SASUKE`:** del nivel 3 al 6. El ojo que no consta cae aqui, como ya hacia el color: asi el Rinne Sharingan sin dueno
  conocido sigue compartiendo el Susanoo de Sasuke.
- **Arma:** en la mano izquierda, y sube por encima de el; `isSwordAt` dice en que mano sobra bajo un techo.
- **Color:** `SASUKE` pasa de `7A3FD1` a `C894FF`, con el borde y las llamas de su modelo y el relleno doble de DJT-532. Los otros seis, igual.
- **Conversor:** la textura se elige por cara, porque 48 de los 55 cubos de `llamas` llevan la del cuerpo. Las texturas de todos van juntas en
  `guardians.png`. Las mallas de Itachi salen identicas, byte a byte.
- **Transparencia:** la de Itachi, menos los brazos de abajo y las manos: caen a los lados, y tan claros como los suyos parecian sueltos.
- **Medidas** (`tools/pruebas/djt533.py fps_`, diez a la vez, 4 rondas): formados -7.0 % en NeoForge y -6.3 % en Fabric; saliendo del
  esqueleto, -8.4 % y -8.1 %. La de NeoForge es anterior al ultimo retoque de transparencia, que solo cambia numeros de la malla.
- **Visto en los dos loaders:** de frente, de lado, por detras y de cerca, de dia y de noche, las tres fases juntas, formarse, consumirse,
  primera persona, pasillo, techos de 3, 5 y 6, pared a cada lado, nadar, nivel 6 y dos jugadores. Andar y agacharse, solo en NeoForge.
- **Sin probar:** montar y planear con este modelo, el Rinne Sharingan en el juego, y mods de sombreadores.
- **Pruebas:** 1367, 0 fallos.

## Susanoo · DJT-534 — El nivel 4 de Sasuke, con el modelo del usuario

- **De quien es el modelo:** lo hizo el usuario. Llego en dos archivos, `susanoo_morado_blindado_arco` y `_escudo`, comparados cubo a cubo: los
  mismos 1328, con las mismas texturas; solo cambia que modo viene oculto. Hay una sola malla, `sasuke_armour`, con los dos.
- **Arco y escudo:** `SusanooStance.bow()` y `shield()` salen del gesto de agacharse: hasta el 42 % se pliega el arco en el puno y despues se
  abre el escudo. Nunca coinciden. Es solo dibujo; el servidor no sabe nada de ello.
- **Postura, sin tocar cubos:** el antebrazo de la espada sube 20 grados, porque la punta se clavaba 0,6 bloques en el suelo, y al abrirse el
  escudo se desliza para quedar centrado en el puno.
- **Armas negras:** casi opacas y con su borde violeta, para que se distingan de noche.
- **`guardians.png`** crece a 3072 x 3840. Los otros tres modelos conservan posiciones y transparencias; solo cambian sus coordenadas de textura.
- **Del 3 al 4:** los cuatro brazos se consumen por donde sube la armadura, como en Itachi.
- **Medidas** (`tools/pruebas/djt534.py fps_`, diez a la vez, 4 rondas): formados -7.4 % en NeoForge y -5.3 % en Fabric; del 3 al 4, -9.4 % y
  -8.9 %. La de NeoForge es anterior a centrar el escudo, que solo actua al agacharse. No se midio con diez agachados, que van por piezas.
- **Visto en los dos loaders:** las cuatro fases juntas y los cuatro lados, de dia y de noche, el cambio de arco a escudo, del 3 al 4, pasillo,
  techos, paredes, nadar, nivel 6 y dos jugadores. Andar, solo en NeoForge.
- **Ojo con las fotos de Fabric:** con la camara fija del arnes no sale el jugador propio, y ya pasaba en tandas anteriores, tambien en
  DJT-533. Dentro del Susanoo se ha visto alli al otro jugador, a las criaturas y al propio al nadar.
- **Sin probar:** montar, planear, el Rinne Sharingan en el juego y mods de sombreadores.
- **Pruebas:** 1370, 0 fallos.

## Susanoo · DJT-535 — El nivel 3 de Madara, con el modelo del usuario

- **De quien es el modelo:** lo hizo el usuario (`susanoo_madara.bbmodel`, 1062 cubos, dos brazos). No se quita ningun cubo, y la copia de
  `tools/modelos/` es identica al original.
- **Magatamas:** pieza propia, `magatamas`, que flota entre las manos. Se desvanecen si un brazo se recoge, y al agacharse las manos se
  cierran solo un poco para no atravesarlas. Son dibujo: no atacan.
- **Color:** las fases 1 y 2 pasan de `2E5BFF` a `4A66F8`, con el borde y las llamas de su modelo.
- **Huesos:** mas cerca del azul del cuerpo, y el esternon aun mas. Lo pidio el usuario; se hace al convertir, no en el archivo.
- **`guardians.png`** crece a 3072 x 4864.
- **Medidas** (`tools/pruebas/djt535.py fps_`, diez a la vez, 4 rondas): formados -4.0 % en NeoForge y -5.6 % en Fabric; saliendo del
  esqueleto, -9.4 % y -9.9 %. Cumple casi sin margen.
- **Cinco medidas descartadas:** en dos se vio otro juego o compilacion a la vez, y las otras tres tenian rondas muy desiguales. El filtro
  `devlaunch|knot` no ve el juego de NeoForge, que se lanza como `TransformerRuntime`. Las que valen se vigilaron de principio a fin.
- **Visto en los dos loaders:** las tres fases juntas y los cuatro lados, de dia y de noche, formarse, consumirse, pasillo, techos, paredes,
  nadar, nivel 6 y dos jugadores. Andar y los videos, solo en NeoForge.
- **Sin probar:** montar, planear y mods de sombreadores.
- **Pruebas:** 1371, 0 fallos.

## Susanoo · DJT-536 — El nivel 4 de Madara, con el modelo del usuario

- **De quien es el modelo:** lo hizo el usuario (`susanoo_madara_manto_v2.bbmodel`, 1316 cubos). La copia de `tools/modelos/` es identica.
- **56 cubos menos, con su permiso:** traseros de `tunica`, tapados por el manto. Se saltan al convertir (`FUERA`). Comparadas las fotos con
  ellos y sin ellos, la espalda se ve practicamente igual.
- **Tamano:** 6 bloques hasta la capucha. El manto llega a 7,0, las llamas a 7,5 y las chispas a 7,9.
- **`flotante`:** lo que va suelto, antes solo las magatamas. Aqui, los arcos y las chispas, que tambien se van bajo un techo bajo.
- **Manos unidas:** los dos brazos se mecen a la vez y sin el vaiven de andar. Al agacharse bajan un poco, lejos del pico.
- **Del 3 al 4:** el modelo que se va deja de dibujarse cuando ya se ha consumido entero, en todos los personajes. En este, el borde sube
  hasta las chispas (`revealTop`), que antes salian de golpe.
- **`guardians.png`** crece a 3072 x 6592, unos 80 MB en la tarjeta grafica.
- **Medidas** (`tools/pruebas/djt536.py fps_`, diez a la vez, 4 rondas): en NeoForge, -1.1 % formados y -5.8 % del 3 al 4. En Fabric, dos
  pasadas: -7.3 % y -7.0 %, y -9.3 % y -6.4 %. Antes de no dibujar lo consumido, del 3 al 4 salia -17.3 % (rondas desiguales) y -10.0 %.
  Se descartan otras dos de Fabric, con la base inestable.
- **Visto en los dos loaders:** las cuatro fases juntas, los cuatro lados, de dia y de noche, los ojos desde el suelo, agacharse, pasillo,
  techos, pared a cada lado, nadar, nivel 6 y dos jugadores. Andar y los videos, solo en NeoForge.
- **Queda:** nadando, visto justo por detras, se ve un hueco rectangular junto al jugador. No es por los 56 cubos; causa sin confirmar.
- **Sin probar:** montar, planear, mods de sombreadores y techos de entre 6 y 7 bloques, donde las puntas del manto podrian asomar.
- **Pruebas:** 1419, 0 fallos, con el hielo de `prueba-todo-junto` unido.

## Susanoo · DJT-537 — El hueco al nadar

- **Que se veia:** nadando, con la camara justo detras, un hueco rectangular junto al jugador, sin nada del Susanoo dentro. Se vio en el
  nivel 4 de Madara; con el simulador salio tambien en Itachi 3 y 4, Sasuke 4 y Madara 3.
- **Causa:** el fondo de una pieza del cuerpo que mira al suelo (en Madara, `relleno_1`). Es tan tenue que casi no se nota, pero escribe
  profundidad y tapa lo que hay detras. De pie nadie la ve; nadando queda de cara a la camara.
- **Arreglo, en el conversor:** en `cuerpo` se quitan los fondos que cruzan el centro con menos de 0,5 de opacidad, y en todas las partes,
  las caras con menos de 0,02, que el sombreador ya no dibujaba. Los archivos del usuario no cambian.
- **Visto en los dos loaders:** los seis nadando, sin hueco, y los seis de frente, sin cambios a la vista.
- **Pruebas:** las escenas estan en `tools/pruebas/djt537.py`. No se midio aparte: hay menos caras que antes.

## Susanoo · DJT-538 — El nivel 3 de Shisui, con el modelo del usuario

- **De quien es el modelo:** lo hizo el usuario (`susanoo_shisui.bbmodel`, 1808 cubos). Su archivo no se toca. En `tools/modelos/` va
  `susanoo_shisui_ligero.bbmodel`, la copia de 1083 cubos que aprobo, con el disco de 8 cubos.
- **Tamano:** 5 bloques hasta la cabeza. La lanza llega a 6,1. Los niveles 4 a 6 ensenan el mismo.
- **Lanza (`taladro`):** es solo un dibujo. El antebrazo derecho sube 14 grados (`SUBIDO`) para que no se clave en el suelo al andar. Se
  desvanece en pasillos, junto a la pared de su lado y con techos bajos. `union` pasa al antebrazo, para que no quede hueco sin la lanza.
- **Brazos:** posturas propias en `SusanooLimb`, porque los lleva bajos: recogido, agachado y nadando. No asoman huecos en hombros ni
  brazos, asi que no se ha devuelto ningun cubo de los quitados.
- **Color:** costillas y esqueleto con el verde de su modelo (`2CB84E`), borde verde agua (`86FDDA`) y color vivo.
- **Se ve al jugador:** de frente y de lado, bien. `base_frente` le tine un poco las piernas. Por detras, el manto de llamas lo tapa mas.
- **`guardians.png`** no crece: la textura va en columna en un hueco libre (`COLUMNA`).
- **Medidas** (`tools/pruebas/djt538.py fps_`, diez a la vez, 4 rondas): en NeoForge, -7.3 % formados y -9.7 % del esqueleto al 3; en
  Fabric, -6.1 % y -9.1 %.
- **Visto en los dos loaders:** las tres fases juntas, los cuatro lados, de dia y de noche, los ojos desde el suelo, agachado, pasillo,
  techos, pared a cada lado, nadar, nivel 6 y dos jugadores. Andar y los videos, solo en NeoForge.
- **Sin probar:** montar, planear y mods de sombreadores.
- **Pruebas:** 1420, 0 fallos.

## Susanoo · DJT-539 — La espalda, mas clara para quien lo lleva

- **Por que:** con la camara detras, la espalda de Shisui 3 y de Madara 4 tapaba al jugador y lo que tenia delante. Lo aprobo el usuario.
- **Que hace:** junto a la mira queda un 25 % de lo que se notaba y sube poco a poco hasta un 80 % en los bordes, donde se reconoce la
  silueta. Los numeros estan en `SusanooReveal.BEHIND*`.
- **Donde:** solo en el cliente de quien lo lleva y en tercera persona por detras. Los demas jugadores, la vista de frente y la primera
  persona no cambian. No depende del angulo de la camara, asi que al girar no hay saltos.
- **Para encenderlo en otro modelo:** `SusanooGuardian.isClearFromBehind`. Los otros cinco siguen como estaban.
- **Como:** lo calcula `susanoo.fsh` por punto y solo si esta encendido, despues de descartar lo casi transparente, para no abrir huecos.
- **Medidas en NeoForge** (`djt538.py fps_`, diez a la vez, del esqueleto al 3): sin el cambio, -10.0 % y -12.8 % (esta, con un tiron);
  con el, -10.1 %, -7.3 % (base inestable) y -8.7 %. Son 1.10-1.11 ms por fotograma con y sin el. En Fabric, con el, -7.2 %.
  Una primera version, que mandaba un dato mas por esquina, dio -10.8 % y se cambio.
- **Ojo:** Shisui 3 en NeoForge esta en el limite del 10 % mientras aparece, con este cambio y sin el.
- **Visto en los dos loaders:** de dia, de noche, mirando arriba y abajo, de frente y con dos jugadores. Andar y girar, solo en NeoForge.
- **Sin probar:** mods de sombreadores.
- **Pruebas:** 1428, 0 fallos.
