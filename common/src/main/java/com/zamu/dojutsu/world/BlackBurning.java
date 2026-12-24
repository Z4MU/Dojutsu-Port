package com.zamu.dojutsu.world;

import net.minecraft.world.entity.Entity;

/** Lo cumplen todas las entidades, por {@code EntityFireMixin}: si las llamas que lleva encima son negras (DJT-376). */
public interface BlackBurning {

    /** Lo sabe tambien el cliente, y antes que el servidor si lo esta tocando ahi. No dice si arde, solo el color. */
    boolean dojutsu$isBlackFire();

    /** En el servidor cuenta de verdad; en el cliente solo vale para ese tick y no se guarda. */
    void dojutsu$touchBlackFire();

    static boolean isBlack(Entity entity) {
        return ((BlackBurning) entity).dojutsu$isBlackFire();
    }

    /** La ha prendido el fuego negro, o le ha alargado el fuego que llevaba. */
    static void touch(Entity entity) {
        if (entity.getRemainingFireTicks() > 0) {
            ((BlackBurning) entity).dojutsu$touchBlackFire();
        }
    }
}
