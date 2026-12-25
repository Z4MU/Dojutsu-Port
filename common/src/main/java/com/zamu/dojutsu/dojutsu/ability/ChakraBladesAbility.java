package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.dojutsu.EyeFx;
import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.entity.NinjaProjectile;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Chakra Blades (Mangekyō de Shin): una <b>bandada de cuchillas</b> de chakra que vuela cortando todo lo que
 * encuentra a su paso. Roster de Mangekyō, lote 6. {@code [S05]},
 * {@code sharingan/mangekyo/shin/blades/cast} → {@code summon} → {@code run}.
 *
 * <p>Mismo esqueleto que {@link HinokagutsuchiAbility} (proyectil con aura persistente vía
 * {@code withFlightTick}), pero <b>corta en vez de quemar</b>: a quien queda a dos bloques y sin pared por medio le aplica
 * {@code instant_damage} amp 0 cada tick de vuelo ({@link MobEffects#HARM}, que cura no-muertos), sin fuego ni
 * detonación final. El datapack corta a cinco bloques ({@code distance 0..5}), tambien tras una pared: es un desvio
 * decidido por el usuario (DJT-523). Es una habilidad de <b>hostigamiento rápido</b> (cd 60t, el más corto del roster) frente a
 * los ultimates de Madara/Indra.
 *
 * <p>Coste <b>20 chakra / +6 eye_strain</b> (verificado: {@code blades/cast}; exento con ojo eterno) y
 * <b>cooldown 60 ticks</b> ({@code mangekyo_time 60}).
 */
public final class ChakraBladesAbility implements EyeAbility {

    private static final int CHAKRA_COST = 20;
    private static final int STRAIN_COST = 6;
    private static final int COOLDOWN_TICKS = 60; // mangekyo_time 60

    /** Los 50 ticks del original menos los tres que pasa quieta al salir: unos 17 bloques (DJT-510). */
    static final int PROJECTILE_LIFETIME = 47;
    /** Doce pasos de 0,03 por tick, en {@code blades/move}. */
    static final float PROJECTILE_SPEED = 0.36f;
    /** De la bandada al punto mas cercano de la criatura (DJT-523; en el datapack, 5). */
    static final double CUT_RADIUS = 2.0D;
    private static final int HARM_AMPLIFIER = 0;  // instant_damage amp 0

    private static final DustParticleOptions EDGE = EyeFx.dust(0xC4CAD4, 0.5F);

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

    @Override
    public void execute(EyeAbilityContext context) {
        ServerPlayer caster = context.caster();
        ServerLevel level = context.level();
        NinjaProjectile blades = NinjaProjectile.create(level, caster)
                .withDisplayItem(EyeModels.of("chakra_blades"))
                .withAnimation(new ProjectileAnimationSpec(0.0F, 0.0F, 0.0F, 0.0F, 1, 1))
                .withGravity(0.0)
                .withLifetime(PROJECTILE_LIFETIME)
                .withThroughEntities(true) // solo la paran los bloques y el agua, como en el original
                .withStopInWater(true)
                .withFlightTick(projectile -> cut(projectile.shooter(caster), projectile));
        blades.launch(caster.getLookAngle(), PROJECTILE_SPEED);
        level.addFreshEntity(blades);
    }

    /** Cada tick de vuelo: corta a las entidades cercanas (el bucle {@code run} del datapack). */
    private static void cut(ServerPlayer caster, NinjaProjectile blades) {
        if (!(blades.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 centre = blades.getBoundingBox().getCenter();
        for (LivingEntity target : EyeAbilityEffects.livingAround(level, caster, centre, CUT_RADIUS)) {
            if (!reaches(centre, target.getBoundingBox()) || !EyeAbilityEffects.isExposed(level, blades, centre, target)) {
                continue;
            }
            target.addEffect(new MobEffectInstance(MobEffects.HARM, 1, HARM_AMPLIFIER)); // vanilla cura no-muertos
        }
        drawGlints(level, blades);
    }

    /** Si la caja de la criatura queda al alcance del filo. */
    static boolean reaches(Vec3 centre, AABB box) {
        return EyeAbilityEffects.closest(box, centre).distanceTo(centre) <= CUT_RADIUS;
    }

    /** Destellos de filo que quedan atras; las seis hojas son un modelo (DJT-363). */
    private static void drawGlints(ServerLevel level, NinjaProjectile blades) {
        if (blades.tickCount < 3) {
            return;
        }
        for (int i = 0; i < 5; i++) {
            EyeFx.show(level, EDGE, EyeFx.near(level, EyeFx.ahead(level, blades), 1.0D, 0.5D));
        }
    }
}
