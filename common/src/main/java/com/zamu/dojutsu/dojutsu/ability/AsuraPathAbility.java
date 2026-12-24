package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.dojutsu.EyeFx;
import com.zamu.dojutsu.entity.NinjaProjectile;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Asura Path (Rinnegan): dispara un <b>misil</b> desde el brazo mecanizado. Es la habilidad de <b>proyectil</b>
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
    private static final float IMPACT_DAMAGE = 8.0f;
    private static final int RESISTANCE_TICKS = 40;

    private static final DustParticleOptions STEEL = EyeFx.dust(0x8C8A98, 0.8F);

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
        NinjaProjectile missile = NinjaProjectile.create(level, caster)
                .withoutItem()
                .withGravity(0.0)
                .withLifetime(PROJECTILE_LIFETIME)
                .withFlightTick(AsuraPathAbility::drawMissile)
                .withImpactCallback((projectile, hit) -> onImpact(caster, projectile, hit));
        missile.launch(caster.getLookAngle(), PROJECTILE_SPEED);
        level.addFreshEntity(missile);
        for (int i = 0; i < 10; i++) { // fogonazo en la mano
            EyeFx.show(level, ParticleTypes.FLAME, EyeFx.near(level, EyeFx.hand(caster), 0.15D, 0.15D),
                    caster.getLookAngle().scale(0.1D + level.random.nextDouble() * 0.2D));
        }
    }

    private static void onImpact(ServerPlayer caster, NinjaProjectile projectile, net.minecraft.world.phys.HitResult hit) {
        if (!(projectile.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 pos = projectile.position();
        level.sendParticles(ParticleTypes.EXPLOSION, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
        if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof LivingEntity target
                && target != caster) {
            target.hurt(level.damageSources().indirectMagic(caster, caster), IMPACT_DAMAGE);
        }
    }

    /** Punta de metal, llama en la cola y humo gris detras (DJT-359), hasta que tenga modelo. */
    private static void drawMissile(NinjaProjectile missile) {
        if (!(missile.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 tail = missile.getBoundingBox().getCenter();
        Vec3 flight = missile.getDeltaMovement();
        for (int i = 0; i < 8; i++) {
            EyeFx.show(level, STEEL, EyeFx.near(level, tail.add(flight.scale(0.6D + i * 0.05D)), 0.08D, 0.08D));
        }
        for (int i = 0; i < 4; i++) {
            EyeFx.show(level, ParticleTypes.FLAME, EyeFx.near(level, tail.add(flight.scale(0.45D)), 0.1D, 0.1D));
            EyeFx.show(level, ParticleTypes.SMOKE, EyeFx.ahead(level, missile));
        }
    }
}
