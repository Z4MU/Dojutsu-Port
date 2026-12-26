package com.zamu.dojutsu.domain.susanoo;

/**
 * Cuanto se aparta un brazo de la postura en la que esta modelado (DJT-529), en grados. Dominio puro. El antebrazo no hereda el giro del
 * brazo.
 *
 * @param out     cuanto se abre el brazo hacia fuera
 * @param forward cuanto sube el brazo hacia delante
 * @param lift    cuanto sube el antebrazo
 * @param inward  cuanto gira el antebrazo hacia el otro lado
 * @param wrist   cuanto deshace la muneca de ese giro, con lo que lleve en la mano
 */
public record SusanooLimb(float out, float forward, float lift, float inward, float wrist) {

    private static final SusanooLimb RESTING = new SusanooLimb(0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
    private static final SusanooLimb CLOSED = new SusanooLimb(-38.0F, 0.0F, 0.0F, 42.0F, 0.0F);
    private static final SusanooLimb TUCKED = new SusanooLimb(-36.0F, 0.0F, -80.0F, 0.0F, 0.0F);
    /** Al agacharse, los de arriba y los de abajo a distinta altura, y el izquierdo algo mas adelante: asi no se atraviesan. */
    private static final SusanooLimb CROSSED = new SusanooLimb(-22.0F, 12.0F, 0.0F, 62.0F, 0.0F);
    private static final SusanooLimb CROSSED_LEFT = new SusanooLimb(-22.0F, 34.0F, 0.0F, 62.0F, 0.0F);

    /** Con la armadura: junto a una pared, al nadar y al agacharse, con el escudo por delante. Es solo el gesto. */
    private static final SusanooLimb ARMOUR_CLOSED = new SusanooLimb(-24.0F, 10.0F, 0.0F, 45.0F, 0.0F);
    private static final SusanooLimb ARMOUR_TUCKED = new SusanooLimb(-14.0F, 0.0F, -80.0F, 0.0F, 0.0F);
    private static final SusanooLimb ARMOUR_CROSSED = new SusanooLimb(-8.0F, 0.0F, 0.0F, 14.0F, 0.0F);
    private static final SusanooLimb ARMOUR_CROSSED_LEFT = new SusanooLimb(-20.0F, 38.0F, 0.0F, 52.0F, 0.0F);

    /** El de Sasuke al agacharse: el escudo por delante, y la espada y la llama apartadas para que no lo atraviesen. */
    private static final SusanooLimb SHIELDED = new SusanooLimb(0.0F, 0.0F, 0.0F, -28.0F, 0.0F);
    private static final SusanooLimb SHIELDED_LEFT = new SusanooLimb(-28.0F, 45.0F, 0.0F, 50.0F, 10.0F);

    /** El de Madara al agacharse: las manos se cierran un poco, sin atravesar lo que llevan en medio. */
    private static final SusanooLimb CUPPED = new SusanooLimb(-8.0F, 10.0F, 0.0F, 8.0F, 0.0F);

    /** Su armadura no separa las manos: al agacharse bajan un poco, y al nadar, del todo. */
    private static final SusanooLimb JOINED_CROSSED = new SusanooLimb(0.0F, 0.0F, -12.0F, 0.0F, 0.0F);
    private static final SusanooLimb JOINED_TUCKED = new SusanooLimb(0.0F, 0.0F, -70.0F, 0.0F, 0.0F);

    /** El de Shisui: lleva los brazos bajos, y al recogerlos suben, para que ni la mano ni la lanza lleguen al suelo. */
    private static final SusanooLimb LANCER_CLOSED = new SusanooLimb(-20.0F, 24.0F, 0.0F, 45.0F, 0.0F);
    private static final SusanooLimb LANCER_CROSSED = new SusanooLimb(-8.0F, 0.0F, 4.0F, 0.0F, 0.0F);
    private static final SusanooLimb LANCER_CROSSED_LEFT = new SusanooLimb(-14.0F, 24.0F, 0.0F, 34.0F, 0.0F);

    public static SusanooLimb of(SusanooGuardian guardian, SusanooStance stance, boolean isLeft) {
        if (guardian.hasJoinedHands()) {
            return RESTING.mix(JOINED_TUCKED, stance.tucked()).mix(JOINED_CROSSED, stance.crossed());
        }
        if (guardian == SusanooGuardian.SHISUI) {
            return RESTING.mix(LANCER_CLOSED, isLeft ? stance.left() : stance.right()).mix(ARMOUR_TUCKED, stance.tucked())
                    .mix(isLeft ? LANCER_CROSSED_LEFT : LANCER_CROSSED, stance.crossed());
        }
        if (guardian.isArmour()) {
            SusanooLimb crossed = guardian.hasBow() ? isLeft ? SHIELDED_LEFT : SHIELDED : isLeft ? ARMOUR_CROSSED_LEFT : ARMOUR_CROSSED;
            return RESTING.mix(ARMOUR_CLOSED, isLeft ? stance.left() : stance.right()).mix(ARMOUR_TUCKED, stance.tucked())
                    .mix(crossed, stance.crossed());
        }
        SusanooLimb crossed = guardian == SusanooGuardian.MADARA ? CUPPED : isLeft ? CROSSED_LEFT : CROSSED;
        return RESTING.mix(CLOSED, isLeft ? stance.left() : stance.right()).mix(TUCKED, stance.tucked()).mix(crossed, stance.crossed());
    }

    private SusanooLimb mix(SusanooLimb to, float part) {
        return new SusanooLimb(out + (to.out - out) * part, forward + (to.forward - forward) * part, lift + (to.lift - lift) * part,
                inward + (to.inward - inward) * part, wrist + (to.wrist - wrist) * part);
    }
}
