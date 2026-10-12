package com.zamu.dojutsu.entity;

import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;

/**
 * Como se anima el modelo 3D de un proyectil en vuelo (F11/DJT-243). Se declara por jutsu en
 * {@code effectParams.animation}; cada campo que falte toma el valor de siempre (el de la Bala de fuego, DJT-241).
 *
 * <pre>
 * "animation": { "spin": 14, "pulseAmplitude": 0.1, "pulseRate": 1.2, "overshoot": 0.3, "frames": 3, "frameTicks": 2 }
 * </pre>
 *
 * <p>Viaja con la entidad (el cliente no tiene los JSON de jutsu) y la aplica {@code NinjaProjectileRenderer}.
 * Pura, para probarla sin arrancar Minecraft.
 *
 * @param spinDegreesPerTick giro sobre el eje de vuelo, en grados por tick
 * @param pulseAmplitude     cuanto crece y encoge el latido (0.06 = 6 % arriba y abajo)
 * @param pulseRate          ritmo del latido, en radianes por tick
 * @param overshoot          estallido al salir: la escala sube hasta {@code 1 + overshoot} y vuelve a 1
 * @param frames             fotogramas del modelo (1 = modelo fijo); ver {@code JutsuModelData.frameModelOf}
 * @param frameTicks         ticks que dura cada fotograma
 */
public record ProjectileAnimationSpec(float spinDegreesPerTick, float pulseAmplitude, float pulseRate,
        float overshoot, int frames, int frameTicks) {

    /** Fotogramas maximos: los numeros de modelo reservan diez por jutsu. */
    public static final int MAX_FRAMES = 10;

    /** Latido maximo: mas del 50 % ya no es latir, es inflarse. */
    public static final float MAX_PULSE_AMPLITUDE = 0.5F;

    /** Estallido maximo: el doble del tamano real. */
    public static final float MAX_OVERSHOOT = 1.0F;

    /** La animacion de siempre (DJT-241): media vuelta por segundo, latido del 6 %, sin estallido ni fotogramas. */
    public static final ProjectileAnimationSpec DEFAULT = new ProjectileAnimationSpec(9.0F, 0.06F, 0.9F, 0.0F, 1, 2);

    public ProjectileAnimationSpec {
        if (!Float.isFinite(spinDegreesPerTick)) {
            throw new IllegalArgumentException("spin no finito: " + spinDegreesPerTick);
        }
        if (!(pulseAmplitude >= 0.0F && pulseAmplitude <= MAX_PULSE_AMPLITUDE)) {
            throw new IllegalArgumentException("pulseAmplitude fuera de [0, " + MAX_PULSE_AMPLITUDE + "]: "
                    + pulseAmplitude);
        }
        if (!(pulseRate >= 0.0F) || !Float.isFinite(pulseRate)) {
            throw new IllegalArgumentException("pulseRate negativo o no finito: " + pulseRate);
        }
        if (!(overshoot >= 0.0F && overshoot <= MAX_OVERSHOOT)) {
            throw new IllegalArgumentException("overshoot fuera de [0, " + MAX_OVERSHOOT + "]: " + overshoot);
        }
        if (frames < 1 || frames > MAX_FRAMES) {
            throw new IllegalArgumentException("frames fuera de [1, " + MAX_FRAMES + "]: " + frames);
        }
        if (frameTicks < 1 || frameTicks > Byte.MAX_VALUE) {
            throw new IllegalArgumentException("frameTicks fuera de [1, 127]: " + frameTicks);
        }
    }

    /** Lee {@code effectParams.animation}; sin el bloque, {@link #DEFAULT}. */
    public static ProjectileAnimationSpec parse(JsonObject effectParams) {
        if (!effectParams.has("animation")) {
            return DEFAULT;
        }
        JsonObject json = GsonHelper.getAsJsonObject(effectParams, "animation");
        return new ProjectileAnimationSpec(
                GsonHelper.getAsFloat(json, "spin", DEFAULT.spinDegreesPerTick()),
                GsonHelper.getAsFloat(json, "pulseAmplitude", DEFAULT.pulseAmplitude()),
                GsonHelper.getAsFloat(json, "pulseRate", DEFAULT.pulseRate()),
                GsonHelper.getAsFloat(json, "overshoot", DEFAULT.overshoot()),
                GsonHelper.getAsInt(json, "frames", DEFAULT.frames()),
                GsonHelper.getAsInt(json, "frameTicks", DEFAULT.frameTicks()));
    }
}
