package com.zamu.dojutsu.dojutsu.ability;

/**
 * Chibaku Tensei (Rinnegan): una bolita negra sube al cielo, arranca a la victima del suelo y la encierra en una bola de roca. {@code
 * [S05]}, {@code rinnegan/chibaku_tensei}.
 *
 * <p>Como el datapack: 600 de chakra, 30 segundos de espera y 3 comunes; se apunta con la mirada y coge a los que esten a 5 de ese punto;
 * 5 segundos dentro, a 20 bloques de altura, y 12 de dano al reventar. Desvios decididos por el usuario (DJT-506 a DJT-509): sube en dos
 * segundos y medio en vez de aparecer dentro, se puede romper, la caida quita 6 como mucho, varios comparten una bola, y no se pone ni se
 * quita un solo bloque. Quien manda es {@link ChibakuPrison}.
 */
public final class ChibakuTenseiAbility implements EyeAbility {

    private static final int CHAKRA_COST = 600;
    private static final int STRAIN_COST = 0; // el Rinnegan no añade eye_strain

    @Override
    public int chakraCost() {
        return CHAKRA_COST;
    }

    @Override
    public int strainCost() {
        return STRAIN_COST;
    }

    @Override
    public int cooldownTicks() {
        return 600; // espera propia del datapack (DJT-351)
    }

    @Override
    public int sharedCooldownTicks(String eyeId) {
        return 60; // d.rin_timer
    }

    /** Sin nadie a quien coger, o sin sitio encima para la bola, no se lanza ni cobra. */
    @Override
    public boolean canApply(EyeAbilityContext context) {
        ChibakuAim aim = ChibakuAim.of(context.level(), context.caster());
        return aim.hasTarget() && aim.hasRoom();
    }

    @Override
    public String cannotApplyKey(EyeAbilityContext context) {
        return ChibakuAim.of(context.level(), context.caster()).hasTarget() ? "ability.dojutsu.chibaku_tensei.no_room" : "ability.dojutsu.no_target";
    }

    @Override
    public void execute(EyeAbilityContext context) {
        ChibakuPrison.begin(context.caster(), ChibakuAim.of(context.level(), context.caster()));
    }
}
