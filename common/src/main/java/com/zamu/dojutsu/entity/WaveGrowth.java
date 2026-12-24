package com.zamu.dojutsu.entity;

import com.google.gson.JsonObject;
import java.util.Optional;
import net.minecraft.util.GsonHelper;

/**
 * Una onda que crece desde quien lanza hasta el borde del efecto (F11/DJT-342): {@code "vfxWave": {"from": 0.1, "ticks": 9}}.
 * El dibujo y los golpes salen de aqui, para que a cada victima le llegue cuando la toca.
 *
 * @param from  con que parte de su tamano sale, de 0 a 1
 * @param ticks cuanto tarda en llegar al borde
 */
public record WaveGrowth(float from, int ticks) {

    public WaveGrowth {
        if (!(from >= 0.0F && from < 1.0F)) {
            throw new IllegalArgumentException("vfxWave.from fuera de [0, 1): " + from);
        }
        if (ticks < 1) {
            throw new IllegalArgumentException("vfxWave.ticks menor que 1: " + ticks);
        }
    }

    public static Optional<WaveGrowth> parse(JsonObject json) {
        if (!json.has("vfxWave")) {
            return Optional.empty();
        }
        JsonObject wave = GsonHelper.getAsJsonObject(json, "vfxWave");
        return Optional.of(new WaveGrowth(GsonHelper.getAsFloat(wave, "from", 0.1F), GsonHelper.getAsInt(wave, "ticks", 9)));
    }

    /** Que parte de su tamano tiene a esa edad. */
    public float sizeAt(float age) {
        return Math.min(1.0F, from + (1.0F - from) * Math.max(0.0F, age) / ticks);
    }

    /** En que tick llega a esa parte del radio; las esquinas de la caja de busqueda, mas alla del borde, al final. */
    public int ticksToReach(double part) {
        return (int) Math.ceil(Math.clamp((part - from) / (1.0D - from), 0.0D, 1.0D) * ticks - 1.0E-4D);
    }
}
