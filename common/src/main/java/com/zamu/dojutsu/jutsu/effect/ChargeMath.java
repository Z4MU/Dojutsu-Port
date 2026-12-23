package com.zamu.dojutsu.jutsu.effect;

import net.minecraft.world.phys.Vec3;

/**
 * Cuanto pega un golpe segun la velocidad (F11/DJT-300). Misma idea que las lanzas de Minecraft: cuenta la velocidad a la
 * que <b>se acercan</b> los dos en la direccion en que se mira, asi que golpea mas al que viene de frente y menos al que
 * huye. Pura.
 */
final class ChargeMath {

    /** Por debajo no es una embestida. Andar son 0.216 bloques por tick. */
    static final double MIN_SPEED = 0.12D;

    /** Con esta velocidad se llega al maximo: esprintar con Velocidad III son unos 0.45. */
    static final double FULL_SPEED = 0.45D;

    static final double MIN_MULTIPLIER = 0.5D;
    static final double MAX_MULTIPLIER = 1.5D;

    private ChargeMath() {
    }

    /** Si avanza hacia donde mira, y no despacio, de lado ni hacia atras. */
    static boolean isCharging(Vec3 velocity, Vec3 ahead) {
        double forward = velocity.dot(ahead);
        double sideways = velocity.subtract(ahead.scale(forward)).horizontalDistance();
        return forward >= MIN_SPEED && forward >= sideways;
    }

    static double closingSpeed(Vec3 attacker, Vec3 target, Vec3 ahead) {
        return Math.max(0.0D, attacker.subtract(target).dot(ahead));
    }

    /** Por cuanto se multiplica el dano del jutsu: de la mitad, parado, a vez y media a toda velocidad. */
    static double multiplier(double closingSpeed) {
        double t = Math.clamp((closingSpeed - MIN_SPEED) / (FULL_SPEED - MIN_SPEED), 0.0D, 1.0D);
        return MIN_MULTIPLIER + (MAX_MULTIPLIER - MIN_MULTIPLIER) * t;
    }
}
