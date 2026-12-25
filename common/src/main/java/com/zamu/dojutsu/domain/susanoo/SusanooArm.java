package com.zamu.dojutsu.domain.susanoo;

/**
 * Como se dobla un brazo del esqueleto del Susanoo (DJT-526), en grados. Dominio puro. Los dos tramos cuelgan rectos y se giran por
 * separado: el antebrazo no hereda el giro del brazo.
 *
 * @param out     cuanto se abre el brazo hacia fuera
 * @param forward cuanto sube el brazo hacia delante
 * @param lift    cuanto sube el antebrazo hacia delante; a 90 queda horizontal
 * @param inward  hacia donde apunta el antebrazo: 0, al frente; 90, hacia el otro lado
 * @param roll    cuanto gira la muneca: a 0 la palma mira atras, y a 90, al cuerpo
 */
public record SusanooArm(float out, float forward, float lift, float inward, float roll) {

    private static final SusanooArm RESTING = new SusanooArm(22.5F, 0.0F, 45.0F, 0.0F, 0.0F);
    private static final SusanooArm CLOSED = new SusanooArm(-4.0F, 8.0F, 62.0F, 28.0F, 0.0F);
    private static final SusanooArm TUCKED = new SusanooArm(4.0F, 0.0F, 3.0F, 0.0F, 90.0F);
    /** Cruzados, el izquierdo va algo mas adelante, para que uno pase por delante del otro. */
    private static final SusanooArm CROSSED_LEFT = new SusanooArm(-26.0F, 50.0F, 105.0F, 80.0F, 90.0F);
    private static final SusanooArm CROSSED_RIGHT = new SusanooArm(-26.0F, 36.0F, 105.0F, 80.0F, 90.0F);

    public static SusanooArm of(SusanooStance stance, boolean isLeft) {
        return RESTING.mix(CLOSED, isLeft ? stance.left() : stance.right()).mix(TUCKED, stance.tucked())
                .mix(isLeft ? CROSSED_LEFT : CROSSED_RIGHT, stance.crossed());
    }

    private SusanooArm mix(SusanooArm to, float part) {
        return new SusanooArm(out + (to.out - out) * part, forward + (to.forward - forward) * part, lift + (to.lift - lift) * part,
                inward + (to.inward - inward) * part, roll + (to.roll - roll) * part);
    }
}
