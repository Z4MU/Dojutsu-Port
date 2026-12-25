package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.dojutsu.EyeFx;
import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.entity.NinjaProjectile;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Asura Path (Rinnegan): dispara <b>cinco misiles</b> en abanico desde el brazo mecanizado. Es la habilidad de <b>proyectil</b>
 * del catálogo (frente al empuje/atracción/anclas/genjutsu): lanza un {@link NinjaProjectile} real que explota y
 * daña al impactar. Clona la plantilla de {@link AmaterasuAbility}. {@code [S05]},
 * {@code rinnegan/six_paths/asura}.
 *
 * <p>Coste <b>450 chakra</b> (verificado: {@code asura/cast}; sin fatiga, como el resto del Rinnegan). El datapack
 * da al lanzador {@code resistance} y lanza el misil como armor stand; aquí es el {@link NinjaProjectile} de F4
 * (DJT-070) con callback de impacto. Ajuste de daño/velocidad → balance (F10).
 */
public final class AsuraPathAbility implements EyeAbility {

    private static final int CHAKRA_COST = 450;
    private static final int STRAIN_COST = 0; // el Rinnegan no añade eye_strain
    private static final int PROJECTILE_LIFETIME = 40;
    private static final float PROJECTILE_SPEED = 2.2f;
    /** Los misiles de cada disparo, en abanico (DJT-511). El datapack lanza uno; lo decidio el usuario. */
    static final int MISSILES = 5;
    /** Grados entre uno y el siguiente: a tres, los cinco dan a la misma persona hasta unos 5 bloques. */
    static final float FAN_DEGREES = 3.0f;
    /** Lo que hacen entre todos: lo mismo que hacia el unico misil de antes. */
    static final float TOTAL_DAMAGE = 8.0f;
    private static final int RESISTANCE_TICKS = 40;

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
        return 200; // espera propia del datapack (DJT-351)
    }

    @Override
    public int sharedCooldownTicks(String eyeId) {
        return 40; // d.rin_timer
    }

    @Override
    public void execute(EyeAbilityContext context) {
        ServerPlayer caster = context.caster();
        ServerLevel level = context.level();
        caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, RESISTANCE_TICKS, 0)); // como el datapack
        Set<UUID> struck = new HashSet<>(); // a quien ha dado ya este disparo
        for (int i = 0; i < MISSILES; i++) {
            NinjaProjectile missile = NinjaProjectile.create(level, caster)
                    .withDisplayItem(EyeModels.of("asura_path"))
                    .withAnimation(new ProjectileAnimationSpec(0.0F, 0.0F, 0.0F, 0.0F, 3, 1))
                    .withGravity(0.0)
                    .withLifetime(PROJECTILE_LIFETIME)
                    .withFlightTick(AsuraPathAbility::drawSmoke)
                    .withImpactCallback((projectile, hit) -> onImpact(projectile.shooter(caster), projectile, hit, struck));
            missile.launch(fan(caster.getLookAngle(), caster.getYRot(), i), PROJECTILE_SPEED);
            level.addFreshEntity(missile);
        }
        for (int i = 0; i < 10; i++) { // fogonazo en la mano
            EyeFx.show(level, ParticleTypes.FLAME, EyeFx.near(level, EyeFx.hand(caster), 0.15D, 0.15D),
                    caster.getLookAngle().scale(0.1D + level.random.nextDouble() * 0.2D));
        }
    }

    /** Hacia donde sale cada uno: abierto hacia los lados de quien mira, tambien si mira al suelo o al cielo. */
    static Vec3 fan(Vec3 look, float yaw, int missile) {
        double turn = Math.toRadians((missile - (MISSILES - 1) / 2.0D) * FAN_DEGREES);
        Vec3 side = new Vec3(-Math.cos(Math.toRadians(yaw)), 0.0D, -Math.sin(Math.toRadians(yaw)));
        return look.scale(Math.cos(turn)).add(side.scale(Math.sin(turn)));
    }

    private static void onImpact(ServerPlayer caster, NinjaProjectile projectile, HitResult hit, Set<UUID> struck) {
        if (!(projectile.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 pos = projectile.position();
        level.sendParticles(ParticleTypes.EXPLOSION, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
        if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof LivingEntity target
                && target != caster) {
            if (!struck.add(target.getUUID())) {
                target.invulnerableTime = 0; // llegan juntos: si no, solo contaria el primero
            }
            target.hurt(level.damageSources().indirectMagic(caster, caster), TOTAL_DAMAGE / MISSILES);
        }
    }

    /** Chispas y humo gris detras; el misil es un modelo (DJT-362). */
    private static void drawSmoke(NinjaProjectile missile) {
        if (!(missile.level() instanceof ServerLevel level) || missile.tickCount < 3) {
            return; // recien salido, el humo taparia la vista de quien dispara
        }
        Vec3 back = missile.getDeltaMovement().scale(-0.5D);
        for (int i = 0; i < 4; i++) {
            EyeFx.show(level, ParticleTypes.SMOKE, EyeFx.ahead(level, missile).add(back));
        }
        EyeFx.show(level, ParticleTypes.FLAME, EyeFx.near(level, missile.getBoundingBox().getCenter().add(back), 0.1D, 0.1D));
    }
}
