package com.zamu.dojutsu.entity;

import java.util.HashMap;
import java.util.Map;

/**
 * La postura de quien lanza una tecnica del Rinnegan (DJT-501). La trae su dibujo ({@link JutsuVisual#pose}) y solo existe en
 * los clientes: no mueve a nadie de verdad.
 */
public enum CasterPose {
    /** Una palma al frente. */
    PALM,
    /** Brazos en cruz y algo elevado. */
    CROSS,
    /** Las palmas juntas ante el pecho (DJT-507). */
    CLASP,
    /** Un brazo en alto. */
    RAISE;

    /** Cuanto sube quien se eleva, en bloques. */
    private static final float LIFT = 1.2F;
    /** Lo que tarda en ponerse y en deshacerse. */
    private static final float EASE_TICKS = 4.0F;

    private record Held(CasterPose pose, long from, long until) {
    }

    private static final Map<Integer, Held> HELD = new HashMap<>();

    static CasterPose byId(int id) {
        return values()[Math.floorMod(id, values().length)];
    }

    static void start(int entityId, CasterPose pose, long now, int ticks) {
        HELD.values().removeIf(held -> held.until < now || held.from > now); // lo segundo, de otro mundo
        HELD.put(entityId, new Held(pose, now, now + ticks));
    }

    /** La que tiene ahora, o {@code null}. */
    public static CasterPose of(int entityId, long now) {
        Held held = HELD.get(entityId);
        return held == null || now < held.from || now >= held.until ? null : held.pose;
    }

    /** Cuanto se eleva solo en el dibujo. */
    public static float lift(int entityId, long now, float partialTick) {
        Held held = HELD.get(entityId);
        return held == null || held.pose != CROSS ? 0.0F : LIFT * ease(now - held.from + partialTick, held.until - now - partialTick);
    }

    /** De 0 a 1 al empezar y de vuelta a 0 al acabar. */
    static float ease(float since, float left) {
        float part = Math.clamp(Math.min(since, left) / EASE_TICKS, 0.0F, 1.0F);
        return part * part * (3.0F - 2.0F * part);
    }
}
