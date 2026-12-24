package com.zamu.dojutsu.dojutsu.ability;

import net.minecraft.world.InteractionHand;

/**
 * Camino Preta (Rinnegan): diez segundos tragandose los jutsus que se acerquen y robando chakra a golpes (DJT-504 y DJT-505).
 * {@code [S05]}, {@code rinnegan/six_paths/preta}. Lo hace {@link PretaBarrier}; no para golpes, flechas ni explosiones.
 *
 * <p>Decidido por el usuario y distinto del datapack: cobra de verdad los 150 de chakra, que alli solo se pedian, y descansa diez
 * segundos <b>despues</b> de acabar, porque alli la espera corria mientras estaba puesta y se podia tener siempre.
 */
public final class PretaPathAbility implements EyeAbility {

    static final String ID = "preta_path";
    static final int DURATION_TICKS = 200;
    static final int REST_TICKS = 200;

    private static final int CHAKRA_COST = 150;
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
        return DURATION_TICKS + REST_TICKS; // si acaba antes, PretaBarrier vuelve a contar el descanso
    }

    @Override
    public int sharedCooldownTicks(String eyeId) {
        return 60; // d.rin_timer
    }

    @Override
    public void execute(EyeAbilityContext context) {
        context.caster().swing(InteractionHand.MAIN_HAND, true);
        PretaBarrier.raise(context.caster());
    }
}
