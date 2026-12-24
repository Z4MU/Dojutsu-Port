package com.zamu.dojutsu.world;

import net.minecraft.world.entity.Entity;

/** Lo cumplen todas las entidades, por {@code EntityFireMixin}: si las llamas que lleva encima son negras (DJT-376). */
public interface BlackBurning {

    /** Lo sabe tambien el cliente. No dice si arde, solo el color. */
    boolean dojutsu$isBlackFire();

    /** Solo en el servidor. */
    void dojutsu$touchBlackFire();

    static boolean isBlack(Entity entity) {
        return ((BlackBurning) entity).dojutsu$isBlackFire();
    }

    /** La ha prendido el fuego negro, o le ha alargado el fuego que llevaba. */
    static void touch(Entity entity) {
        if (!entity.level().isClientSide && entity.getRemainingFireTicks() > 0) {
            ((BlackBurning) entity).dojutsu$touchBlackFire();
        }
    }
}
