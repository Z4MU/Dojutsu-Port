package com.zamu.dojutsu.entity;

/** Como sale del suelo el golem de tierra (F11/DJT-333). Aparte de la entidad para poder probarlo sin Minecraft. */
final class GolemRise {

    static final int TICKS = 20;

    /** Desde cuanto mas abajo sale: 45 pixeles, su altura. */
    static final float DEPTH = 45.0F / 16.0F;

    private GolemRise() {
    }

    /** Cuantos bloques le faltan: rapido al principio y frenando al llegar. */
    static float sunkBlocks(float ticks) {
        float left = 1.0F - Math.clamp(ticks / TICKS, 0.0F, 1.0F);
        return DEPTH * left * left;
    }
}
