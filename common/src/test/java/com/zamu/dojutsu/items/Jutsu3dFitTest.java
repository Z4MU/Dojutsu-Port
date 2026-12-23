package com.zamu.dojutsu.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import com.zamu.dojutsu.client.render.ProjectileAnimation;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import com.zamu.dojutsu.entity.ProjectileGrowth;
import org.junit.jupiter.api.Test;

/**
 * Encaje entre el modelo 3D de un jutsu-proyectil y su entidad (F11/DJT-241).
 *
 * <p>En la primera prueba en partida de la Bala de fuego la bola visible iba ~1 bloque por delante de la entidad y
 * medía 0.8 bloques contra una hitbox de 0.25. Nada de eso da error: se ve mal y ya. Este test lo convierte en un
 * fallo de build para <b>todos</b> los jutsus con {@code displayModel3d}, no solo para el piloto.
 *
 * <p>Convenio (ver {@code tools/modelos/README.md}): los cubos de la bola se llaman {@code bola_*}.
 */
class Jutsu3dFitTest {

    private static final Gson GSON = new Gson();

    /** Tolerancia del diametro frente a {@code hitboxSize}, en bloques. */
    private static final double SIZE_TOLERANCE = 0.05D;

    /** Tolerancia del pivote, en pixeles de modelo ya escalados. */
    private static final double PIVOT_TOLERANCE = 0.5D;

    private record Projectile3d(String id, JsonObject params) {
    }

    @Test
    void hayAlMenosUnJutsuConModelo3d() {
        // si el escaneo dejara de encontrar ficheros, los demas tests pasarian sin comprobar nada
        assertFalse(projectiles3d().isEmpty());
    }

    @Test
    void laHitboxMideLoQueLaBolaDelModelo() {
        for (Projectile3d jutsu : projectiles3d()) {
            JsonObject model = worldModel(jutsu.id());
            double diameter = ballSpan(model, 0) * groundScale(model) / 16.0D;
            assertTrue(jutsu.params().has("hitboxSize"),
                    jutsu.id() + ": un modelo 3D necesita hitboxSize (la bola mide " + diameter + " bloques)");
            assertEquals(diameter, jutsu.params().get("hitboxSize").getAsDouble(), SIZE_TOLERANCE,
                    jutsu.id() + ": hitboxSize debe coincidir con el diametro de la bola del modelo");
        }
    }

    @Test
    void elCentroDeLaBolaCaeEnLaPosicionDeLaEntidad() {
        for (Projectile3d jutsu : projectiles3d()) {
            JsonObject model = worldModel(jutsu.id());
            JsonArray ball = ballElements(model);
            double minZ = Double.MAX_VALUE;
            double maxZ = -Double.MAX_VALUE;
            for (JsonElement el : ball) {
                minZ = Math.min(minZ, el.getAsJsonObject().getAsJsonArray("from").get(2).getAsDouble());
                maxZ = Math.max(maxZ, el.getAsJsonObject().getAsJsonArray("to").get(2).getAsDouble());
            }
            // Minecraft centra el modelo en 8; la traslacion de ground (que no se escala) debe compensar lo que
            // la bola se aleja de ese centro una vez escalada.
            double offset = ((minZ + maxZ) / 2.0D - 8.0D) * groundScale(model) + groundTranslationZ(model);
            assertEquals(0.0D, offset, PIVOT_TOLERANCE,
                    jutsu.id() + ": la bola no esta centrada en la entidad; ajusta display.ground.translation");
        }
    }

    @Test
    void unJutsuConModelo3dLlevaEstela() {
        for (Projectile3d jutsu : projectiles3d()) {
            assertTrue(jutsu.params().has("trail"), jutsu.id() + ": un modelo 3D sin estela parece congelado");
        }
    }

    @Test
    void losFotogramasDeclaradosTienenModeloYEncajanIgual() {
        // F11/DJT-243. Un fotograma sin override mostraria el modelo de la override inmediatamente inferior (las
        // overrides se resuelven con >=): un jutsu ajeno parpadeando en mitad del vuelo. Y cada fotograma debe
        // encajar con la misma hitbox y el mismo pivote, o la bola daria saltos al alternar.
        for (Projectile3d jutsu : projectiles3d()) {
            int frames = ProjectileAnimationSpec.parse(jutsu.params()).frames();
            int base = JutsuModelData.worldModelOf(jutsu.id());
            for (int frame = 1; frame < frames; frame++) {
                JsonObject model = modelFor(JutsuModelData.frameModelOf(base, frame),
                        jutsu.id() + " fotograma " + frame);
                double diameter = ballSpan(model, 0) * groundScale(model) / 16.0D;
                assertEquals(jutsu.params().get("hitboxSize").getAsDouble(), diameter, SIZE_TOLERANCE,
                        jutsu.id() + " fotograma " + frame + ": la bola no mide lo mismo que en el modelo base");
                assertEquals(0.0D, ballCenterOffset(model), PIVOT_TOLERANCE,
                        jutsu.id() + " fotograma " + frame + ": la bola no esta centrada en la entidad");
            }
        }
    }

    @Test
    void laColaNuncaLlegaALaCamaraDeQuienLanza() {
        // DJT-241 vio la pantalla entera amarilla al lanzar: la cola del modelo atravesaba la camara. DJT-243 anade
        // un estallido al salir, que la agranda justo en ese momento. Se comprueba cada jutsu con SU velocidad, SU
        // estallido, SU latido y la cola de SU modelo mas largo (todos los fotogramas): la bola esta a
        // "edad x velocidad" bloques de la camara y la punta de la cola debe quedarse por delante, con margen.
        for (Projectile3d jutsu : projectiles3d()) {
            ProjectileAnimationSpec anim = ProjectileAnimationSpec.parse(jutsu.params());
            double speed = jutsu.params().has("speed") ? jutsu.params().get("speed").getAsDouble() : 1.0D;
            int base = JutsuModelData.worldModelOf(jutsu.id());
            double tail = 0.0D;
            for (int frame = 0; frame < anim.frames(); frame++) {
                tail = Math.max(tail, tailBlocks(modelFor(JutsuModelData.frameModelOf(base, frame), jutsu.id())));
            }
            double ahead = Launch.of(jutsu.params()).ahead();
            for (float age = 0.0F; age < 30.0F; age += 0.05F) {
                double scale = ProjectileAnimation.spawnScale(age, anim.overshoot()) * growth(jutsu).at(age) * (1.0F + anim.pulseAmplitude());
                double tailEnd = ahead + age * speed - tail * scale;
                assertTrue(scale == 0.0D || tailEnd > 0.3D, jutsu.id() + ": a la edad " + age
                        + " la cola (" + tail + " bloques) llega a " + tailEnd + " bloques de la camara");
            }
        }
    }

    /**
     * Tamano aparente maximo del modelo para quien lanza: la tangente del angulo entre el eje de la mirada y el
     * punto del modelo mas apartado de el. 0.35 son unos 19 grados, la mitad de la mitad de la pantalla con el FOV
     * de 70 por defecto.
     */
    private static final double MAX_APPARENT_SIZE = 0.35D;

    @Test
    void alSalirElModeloNoTapaMediaPantalla() {
        // F11/DJT-244. La Bala de llama de dragon (DJT-250) llego a ocupar media pantalla de quien lanzaba: 2.6
        // bloques de punta a punta, por el estallido y el latido, a 3.5 bloques de la camara. La prueba de la cola
        // pasaba igual, porque solo mira que la cola no LLEGUE a la camara, no cuanto tapa el modelo cuando esta
        // cerca. Aqui se mira cada esquina de cada cubo de cada fotograma, con la velocidad, el estallido y el
        // latido del jutsu.
        //
        // Lo que se mide es el TAMANO en pantalla del modelo alrededor de su propio centro, no lo lejos que queda del
        // centro de la vista: una ola a ras de suelo (DJT-247) va mas de un bloque por debajo de los ojos y saldria
        // "grande" solo por estar abajo en la pantalla. Cada esquina se proyecta como la ve quien lanza (dividiendo
        // por la profundidad) y se compara con la proyeccion del pivote. Para un proyectil que vuela por el eje de
        // la mirada es exactamente la cuenta de siempre.
        for (Projectile3d jutsu : projectiles3d()) {
            ProjectileAnimationSpec anim = ProjectileAnimationSpec.parse(jutsu.params());
            double speed = jutsu.params().has("speed") ? jutsu.params().get("speed").getAsDouble() : 1.0D;
            Launch launch = Launch.of(jutsu.params());
            int base = JutsuModelData.worldModelOf(jutsu.id());
            for (int frame = 0; frame < anim.frames(); frame++) {
                List<double[]> corners = cornersInBlocks(modelFor(JutsuModelData.frameModelOf(base, frame),
                        jutsu.id()));
                for (float age = 0.0F; age < 30.0F; age += 0.05F) {
                    double scale = ProjectileAnimation.spawnScale(age, anim.overshoot()) * growth(jutsu).at(age)
                            * (1.0F + anim.pulseAmplitude());
                    if (scale == 0.0D) {
                        continue;
                    }
                    double distance = launch.ahead() + age * speed;
                    double pivotV = launch.belowEyes() / distance;
                    for (double[] c : corners) {
                        double depth = distance + c[2] * scale;
                        if (depth <= 0.3D) {
                            continue; // eso es la cola llegando a la camara: lo cubre la prueba de arriba
                        }
                        double u = c[0] * scale / depth;
                        double v = (launch.belowEyes() + c[1] * scale) / depth;
                        double apparent = Math.hypot(u, v - pivotV);
                        assertTrue(apparent < MAX_APPARENT_SIZE, String.format(java.util.Locale.ROOT,
                                "%s fotograma %d: a la edad %.2f (%.1f bloques) el modelo tapa %.2f (max %.2f); "
                                        + "reduce el modelo, el estallido o el latido",
                                jutsu.id(), frame, age, distance, apparent, MAX_APPARENT_SIZE));
                    }
                }
            }
        }
    }

    /**
     * Donde nace el proyectil respecto a los ojos de quien lo lanza (DJT-247).
     *
     * @param ahead     cuanto por delante de los ojos esta el pivote al salir, en bloques
     * @param belowEyes altura del pivote respecto a los ojos (negativa: por debajo)
     */
    private record Launch(double ahead, double belowEyes) {

        /** Altura de los ojos de un jugador de pie. */
        private static final double EYE_HEIGHT = 1.62D;

        static Launch of(JsonObject params) {
            boolean ground = params.has("followGround") && params.get("followGround").getAsBoolean();
            if (!ground) {
                return new Launch(0.0D, 0.0D); // sale de los ojos y vuela por el eje de la mirada
            }
            // ProjectileEffect.launchAlongGround: pies sobre el suelo, max(1, hitbox/2 + 0.6) por delante; el pivote
            // del modelo es el centro de la caja, hitbox/2 por encima del suelo
            double half = params.get("hitboxSize").getAsDouble() / 2.0D;
            return new Launch(Math.max(1.0D, half + 0.6D), half - EYE_HEIGHT);
        }
    }

    /**
     * Las esquinas de todos los cubos, en bloques, relativas a la posicion de la entidad, con la nariz hacia +Z:
     * como las coloca Minecraft con {@code display.ground} (traslacion sin escalar, escala y centro en 8,8,8).
     */
    private static List<double[]> cornersInBlocks(JsonObject model) {
        JsonObject ground = model.getAsJsonObject("display").getAsJsonObject("ground");
        double scale = groundScale(model);
        double[] t = new double[3];
        if (ground.has("translation")) {
            for (int axis = 0; axis < 3; axis++) {
                t[axis] = ground.getAsJsonArray("translation").get(axis).getAsDouble() / 16.0D;
            }
        }
        List<double[]> corners = new ArrayList<>();
        for (JsonElement el : model.getAsJsonArray("elements")) {
            JsonArray from = el.getAsJsonObject().getAsJsonArray("from");
            JsonArray to = el.getAsJsonObject().getAsJsonArray("to");
            for (int i = 0; i < 8; i++) {
                double[] corner = new double[3];
                for (int axis = 0; axis < 3; axis++) {
                    double px = ((i >> axis) & 1) == 0 ? from.get(axis).getAsDouble() : to.get(axis).getAsDouble();
                    corner[axis] = t[axis] + scale * (px / 16.0D - 0.5D);
                }
                corners.add(corner);
            }
        }
        return corners;
    }

    // ------------------------------------------------------------------

    private static ProjectileGrowth growth(Projectile3d jutsu) {
        return jutsu.params().has("growTo") ? new ProjectileGrowth(jutsu.params().get("growTo").getAsFloat(),
                jutsu.params().has("growTicks") ? jutsu.params().get("growTicks").getAsInt() : 20,
                jutsu.params().has("growDelay") ? jutsu.params().get("growDelay").getAsInt() : ProjectileGrowth.START_TICKS)
                : ProjectileGrowth.NONE;
    }

    /** Lo que se alarga el modelo por detras del centro de la bola, en bloques. */
    private static double tailBlocks(JsonObject model) {
        double ballCenter = ballCenterZ(model);
        double minZ = Double.MAX_VALUE;
        for (JsonElement el : model.getAsJsonArray("elements")) {
            minZ = Math.min(minZ, el.getAsJsonObject().getAsJsonArray("from").get(2).getAsDouble());
        }
        return (ballCenter - minZ) * groundScale(model) / 16.0D;
    }

    private static double ballCenterZ(JsonObject model) {
        double minZ = Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        for (JsonElement el : ballElements(model)) {
            minZ = Math.min(minZ, el.getAsJsonObject().getAsJsonArray("from").get(2).getAsDouble());
            maxZ = Math.max(maxZ, el.getAsJsonObject().getAsJsonArray("to").get(2).getAsDouble());
        }
        return (minZ + maxZ) / 2.0D;
    }

    /** Cuanto se aleja el centro de la bola de la posicion de la entidad, en pixeles escalados. */
    private static double ballCenterOffset(JsonObject model) {
        return (ballCenterZ(model) - 8.0D) * groundScale(model) + groundTranslationZ(model);
    }

    /** El modelo al que apunta la override con ese {@code CustomModelData}. */
    private static JsonObject modelFor(int cmd, String what) {
        String modelId = null;
        for (JsonElement el : read("/assets/dojutsu/models/item/jutsu.json").getAsJsonArray("overrides")) {
            JsonObject override = el.getAsJsonObject();
            if (override.getAsJsonObject("predicate").get("custom_model_data").getAsInt() == cmd) {
                modelId = override.get("model").getAsString();
            }
        }
        assertNotNull(modelId, what + ": sin override " + cmd);
        return read("/assets/dojutsu/models/" + modelId.substring("dojutsu:".length()) + ".json");
    }

    private static List<Projectile3d> projectiles3d() {
        List<Projectile3d> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(Path.of(Jutsu3dFitTest.class.getResource("/data/dojutsu/jutsu").toURI()))) {
            for (Path file : files.filter(f -> f.toString().endsWith(".json")).toList()) {
                try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    JsonObject json = GSON.fromJson(in, JsonObject.class);
                    JsonObject params = json.has("effectParams") && json.get("effectParams").isJsonObject()
                            ? json.getAsJsonObject("effectParams") : new JsonObject();
                    if (params.has("displayModel3d") && params.get("displayModel3d").getAsBoolean()) {
                        found.add(new Projectile3d(json.get("id").getAsString(), params));
                    }
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("no se pudieron recorrer los jutsus", e);
        }
        return found;
    }

    /** El modelo al que apunta la override 3D del jutsu en {@code models/item/jutsu.json}. */
    private static JsonObject worldModel(String jutsuId) {
        int cmd = JutsuModelData.worldModelOf(jutsuId);
        String modelId = null;
        for (JsonElement el : read("/assets/dojutsu/models/item/jutsu.json").getAsJsonArray("overrides")) {
            JsonObject override = el.getAsJsonObject();
            if (override.getAsJsonObject("predicate").get("custom_model_data").getAsInt() == cmd) {
                modelId = override.get("model").getAsString();
            }
        }
        assertNotNull(modelId, jutsuId + ": sin override 3D " + cmd);
        return read("/assets/dojutsu/models/" + modelId.substring("dojutsu:".length()) + ".json");
    }

    private static JsonArray ballElements(JsonObject model) {
        JsonArray ball = new JsonArray();
        for (JsonElement el : model.getAsJsonArray("elements")) {
            JsonObject element = el.getAsJsonObject();
            if (element.has("name") && element.get("name").getAsString().startsWith("bola_")) {
                ball.add(element);
            }
        }
        assertFalse(ball.isEmpty(), "el modelo no tiene cubos bola_*");
        return ball;
    }

    /** Lo que ocupa la bola en un eje (0 = x), en pixeles de modelo. */
    private static double ballSpan(JsonObject model, int axis) {
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (JsonElement el : ballElements(model)) {
            min = Math.min(min, el.getAsJsonObject().getAsJsonArray("from").get(axis).getAsDouble());
            max = Math.max(max, el.getAsJsonObject().getAsJsonArray("to").get(axis).getAsDouble());
        }
        return max - min;
    }

    // Blockbench no escribe las transformaciones neutras (DJT-250): si falta, vale lo que Minecraft le da por defecto.
    private static double groundScale(JsonObject model) {
        JsonObject ground = model.getAsJsonObject("display").getAsJsonObject("ground");
        return ground.has("scale") ? ground.getAsJsonArray("scale").get(0).getAsDouble() : 1.0D;
    }

    private static double groundTranslationZ(JsonObject model) {
        JsonObject ground = model.getAsJsonObject("display").getAsJsonObject("ground");
        return ground.has("translation") ? ground.getAsJsonArray("translation").get(2).getAsDouble() : 0.0D;
    }

    private static JsonObject read(String path) {
        try (InputStream in = Jutsu3dFitTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "no existe " + path);
            return GSON.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class);
        } catch (Exception e) {
            throw new IllegalStateException("no se pudo leer " + path, e);
        }
    }
}
