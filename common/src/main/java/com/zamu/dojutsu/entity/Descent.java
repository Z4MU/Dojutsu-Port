package com.zamu.dojutsu.entity;

/** La caida de un modelo que baja del cielo (F11/DJT-339). Solo cuentas. */
final class Descent {

    private Descent() {
    }

    /** Quieto {@code wait} ticks y despues cada vez mas rapido, hasta 0. */
    static float heightLeft(float age, float height, int wait, int ticks) {
        if (height == 0.0F) { // en negativo sale del suelo (DJT-515)
            return 0.0F;
        }
        float fallen = Math.clamp((age - wait) / Math.max(1, ticks), 0.0F, 1.0F);
        return height * (1.0F - fallen * fallen);
    }
}
