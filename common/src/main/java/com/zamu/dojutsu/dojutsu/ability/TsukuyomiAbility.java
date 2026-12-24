package com.zamu.dojutsu.dojutsu.ability;

import java.util.Optional;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Tsukuyomi (Mangekyo Sharingan): genjutsu de <b>ilusión</b> sobre un objetivo — lo inmoviliza y daña.
 * Clona la plantilla de {@link AmaterasuAbility}; es la habilidad de <b>debuff/genjutsu</b> del catálogo (frente
 * al empuje, la atracción y el daño puro). {@code [S05]}, {@code sharingan/mangekyo/.../tsukuyomi}.
 *
 * <p>Coste <b>100 chakra / +30 eye strain</b> (verificado: {@code tsukuyomi/cost}; el más caro en fatiga, y
 * <b>exento con el ojo eterno</b> —lo aplica el pipeline—). Efectos del datapack: {@code slowness} (inmoviliza),
 * {@code blindness}, {@code mining_fatigue}, y {@code instant_damage} (los no-muertos se curan, via
 * {@link MobEffects#HARM}).
 *
 * <p><b>Distinto del datapack, por decision del usuario (DJT-389):</b> hay que mirar a la victima, dura 5 segundos y no 10,
 * y a un jugador no lo ciega: ve el mundo de Tsukuyomi ({@code TsukuyomiView}). El dano se queda en un golpe de 6.
 */
public final class TsukuyomiAbility implements EyeAbility {

    private static final int CHAKRA_COST = 100;
    private static final int STRAIN_COST = 30;
    private static final int COOLDOWN_TICKS = 600; // tsukuyomi/cost: d.mangekyo_time 600 (DJT-366)
    private static final double RANGE = 12.0;
    private static final int DURATION_TICKS = 100; // 5 s

    @Override
    public int chakraCost() {
        return CHAKRA_COST;
    }

    @Override
    public int strainCost() {
        return STRAIN_COST;
    }

    /** Solo empieza si habia a quien atrapar: sin objetivo, {@link #canApply} corta antes. */
    @Override
    public int cooldownTicks() {
        return COOLDOWN_TICKS;
    }

    /** Sin nadie a quien atrapar no se cobra: en el datapack el coste sale al acertar (DJT-354). */
    @Override
    public boolean canApply(EyeAbilityContext context) {
        return target(context).isPresent();
    }

    private static Optional<LivingEntity> target(EyeAbilityContext context) {
        ServerPlayer caster = context.caster();
        return EyeAbilityEffects.lookedAt(context.level(), caster, RANGE);
    }

    @Override
    public void execute(EyeAbilityContext context) {
        ServerLevel level = context.level();
        target(context).ifPresent(target -> {
            TsukuyomiEffect.trap(target, context.caster(), DURATION_TICKS);
            if (!(target instanceof Player)) {
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, DURATION_TICKS, 0));
            }
            target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, DURATION_TICKS, 1, false, false, true)); // mining_fatigue
            target.addEffect(new MobEffectInstance(MobEffects.HARM, 1, 0)); // vanilla cura a los no-muertos
            Vec3 pos = target.position();
            for (ServerPlayer viewer : level.players()) {
                if (viewer != target) { // a la victima le taparian la cara
                    level.sendParticles(viewer, ParticleTypes.WITCH, false, pos.x, pos.y + 1, pos.z, 40, 0.5, 0.8, 0.5, 0.05);
                }
            }
        });
    }
}
