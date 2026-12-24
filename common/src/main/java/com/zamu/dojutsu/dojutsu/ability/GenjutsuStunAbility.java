package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.data.NinjaData;
import com.zamu.dojutsu.dojutsu.EyeAppearance;
import com.zamu.dojutsu.registry.ModEffects;
import java.util.Optional;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Genjutsu Stun (Sharingan): la mirada que <b>paraliza</b> — el objetivo queda clavado en el sitio unos segundos.
 * Es la <b>primera habilidad del Sharingan</b> del catálogo y el primer <b>stun duro</b> (frente al genjutsu de
 * daño de {@link TsukuyomiAbility}). Clona la plantilla de {@link AmaterasuAbility}. {@code [S05]},
 * {@code sharingan/stun}.
 *
 * <p><b>No cuesta chakra</b>: verificado — el {@code sharingan/cost.mcfunction} es el goteo <i>pasivo</i> del ojo
 * activo, no el coste de esta habilidad, y {@code stun/cast} no cobra nada. El datapack la gatea <b>solo por
 * cooldown</b> ({@code d.sharstun_cd 200}), de ahí {@link #cooldownTicks()}. Sin fatiga (el Sharingan base no
 * añade {@code eye_strain}).
 *
 * <p>Efectos sobre el objetivo, 100 ticks (5 s) como {@code stun/run}: {@code slowness} amp 255 (inmovilización
 * total) + {@code mining_fatigue} amp 3; la {@code blindness} solo a <b>no jugadores</b>, fiel al
 * {@code unless predicate dojutsu:player/is_player} de {@code stun/main}. Alcance 10 (el {@code distance=0..10}
 * del {@code cast}).
 *
 * <p>Exige los tres tomoe, como el datapack, y mirar a la victima, por decision del usuario (DJT-394). A diferencia de
 * {@link TsukuyomiAbility}, la victima conserva las manos: puede pegar, usar objetos y lanzar.
 */
public final class GenjutsuStunAbility implements EyeAbility {

    private static final int CHAKRA_COST = 0;   // el datapack no cobra chakra: gatea por cooldown
    private static final int STRAIN_COST = 0;   // el Sharingan base no añade eye_strain
    private static final int COOLDOWN_TICKS = 200; // d.sharstun_cd 200
    private static final double REACH = 10.0;      // distance=0..10 del cast
    private static final int STUN_TICKS = 100;     // d.sharstun_time 100
    private static final int ROOT_AMPLIFIER = 255; // slowness amp 255 = inmovilizado
    private static final int FATIGUE_AMPLIFIER = 3;
    private static final int BLINDNESS_AMPLIFIER = 1;
    private static final String NEEDS_TOMOE = "ability.dojutsu.genjutsu_stun.needs_tomoe";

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
        return COOLDOWN_TICKS;
    }

    /** Pide tres tomoe ({@code wearing_eye_4}) y a quien paralizar. Ni una cosa ni la otra cobran ni gastan la espera. */
    @Override
    public boolean canApply(EyeAbilityContext context) {
        return hasThreeTomoe(context) && target(context).isPresent();
    }

    @Override
    public String cannotApplyKey(EyeAbilityContext context) {
        return hasThreeTomoe(context) ? EyeAbility.super.cannotApplyKey(context) : NEEDS_TOMOE;
    }

    private static boolean hasThreeTomoe(EyeAbilityContext context) {
        return EyeAppearance.hasThreeTomoe(NinjaData.get(context.caster()).eye());
    }

    @Override
    public void execute(EyeAbilityContext context) {
        target(context).ifPresent(target -> stun(context.level(), target));
    }

    /** A quien mira. En el datapack bastaba con estar cerca; mirarlo lo decidio el usuario (DJT-394). */
    private static Optional<LivingEntity> target(EyeAbilityContext context) {
        return EyeAbilityEffects.lookedAt(context.level(), context.caster(), REACH);
    }

    /** Lo que sufre la victima. */
    static void stun(ServerLevel level, LivingEntity target) {
        // sin particulas: girarian delante de la cara de la victima
        target.addEffect(new MobEffectInstance(ModEffects.genjutsu(), STUN_TICKS, 0, false, false, true));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, STUN_TICKS, ROOT_AMPLIFIER, false, false, true));
        target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, STUN_TICKS, FATIGUE_AMPLIFIER, false, false, true));
        if (!(target instanceof Player)) {
            // stun/main ciega solo a los no jugadores (a un jugador la pantalla negra sería desproporcionada)
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, STUN_TICKS, BLINDNESS_AMPLIFIER));
        }
        GenjutsuMark.put(target);
        Vec3 pos = target.position().add(0.0D, 1.5D, 0.0D);
        EyeAbilityEffects.showToOthers(level, target, ParticleTypes.SQUID_INK, pos, 10, 0.5D, 0.0D);
    }

    /** Al cambiar de dimension o desconectarse se acaba entero (DJT-394). */
    public static void release(LivingEntity victim) {
        if (victim.removeEffect(ModEffects.genjutsu())) {
            victim.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            victim.removeEffect(MobEffects.DIG_SLOWDOWN);
        }
    }
}
