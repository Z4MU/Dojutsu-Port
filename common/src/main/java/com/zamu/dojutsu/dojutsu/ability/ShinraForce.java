package com.zamu.dojutsu.dojutsu.ability;

/**
 * La fuerza de cada Shinra Tensei (DJT-502 y DJT-503): cuanto alcanza, cuanto duele y como empuja.
 *
 * <p>Decidido por el usuario y distinto del datapack, que lo hacia con vagonetas de TNT (hasta unos 35 y 46 de cerca): dano
 * medido, y empujon a todos los de dentro.
 *
 * @param chakra     lo que cuesta
 * @param radius     hasta donde llega, en bloques
 * @param nearDamage el dano cerca
 * @param nearReach  hasta donde es ese dano
 * @param farDamage  el dano en el borde
 * @param ramp       si baja poco a poco entre los dos, o de golpe
 * @param push       lo que empuja en horizontal, en bloques por tick
 * @param lift       lo que levanta
 */
record ShinraForce(int chakra, double radius, float nearDamage, double nearReach, float farDamage, boolean ramp, double push, double lift) {

    /** La del Rinnegan. */
    static final ShinraForce NORMAL = new ShinraForce(750, 10.0D, 10.0F, 4.0D, 6.0F, false, 1.6D, 0.5D);
    /** La del Rinne-Sharingan. */
    static final ShinraForce GREAT = new ShinraForce(600, 12.0D, 30.0F, 5.0D, 8.0F, true, 2.2D, 0.7D);

    /** El dano a esa distancia; 0 si no llega. */
    float damageAt(double distance) {
        if (distance > radius) {
            return 0.0F;
        }
        if (distance <= nearReach) {
            return nearDamage;
        }
        return ramp ? (float) (nearDamage + (farDamage - nearDamage) * (distance - nearReach) / (radius - nearReach)) : farDamage;
    }
}
