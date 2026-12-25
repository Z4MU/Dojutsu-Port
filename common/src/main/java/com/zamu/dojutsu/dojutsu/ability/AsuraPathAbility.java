package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.dojutsu.EyeFx;
import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.entity.NinjaProjectile;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Asura Path (Rinnegan): dispara <b>cinco misiles</b> en abanico, repartidos a los lados del brazo mecanizado. Es la habilidad de <b>proyectil</b>
 * del catálogo (frente al empuje/atracción/anclas/genjutsu): lanza un {@link NinjaProjectile} real que explota y
 * daña al impactar. Clona la plantilla de {@link AmaterasuAbility}. {@code [S05]},
 * {@code rinnegan/six_paths/asura}.
 *
 * <p>Coste <b>450 chakra</b> (verificado: {@code asura/cast}; sin fatiga, como el resto del Rinnegan). El datapack
 * da al lanzador {@code resistance} y lanza el misil como armor stand; aquí es el {@link NinjaProjectile} de F4
 * (DJT-070) con callback de impacto.
 *
 * <p>DJT-522, decidido por el usuario: cada misil hiere a quien este a dos bloques de donde estalla, sin romper bloques ni herir a
 * quien lanza, y entre los cinco no pasan de 8 por persona. Cuando uno da a alguien, los que pasan a dos bloques de esa persona
 * estallan a su lado.
 */
public final class AsuraPathAbility implements EyeAbility {

    private static final int CHAKRA_COST = 450;
    private static final int STRAIN_COST = 0; // el Rinnegan no añade eye_strain
    static final int PROJECTILE_LIFETIME = 59; // los mismos 88 bloques que a la velocidad de antes
    static final float PROJECTILE_SPEED = 1.5f; // asura/proj/move
    /** Los misiles de cada disparo, en abanico (DJT-511). El datapack lanza uno; lo decidio el usuario. */
    static final int MISSILES = 5;
    /** Bloques y grados entre uno y el siguiente: hasta unos 25 bloques, los cinco pasan a dos de la misma persona. */
    static final double APART = 0.7D;
    static final float FAN_DEGREES = 1.0f;
    /** Hasta donde hiere cada estallido. */
    static final double BLAST = 2.0D;
    private static final float HITBOX = 0.6f;
    private static final double AIM_RANGE = 64.0D;
    private static final DustParticleOptions TRAIL = EyeFx.dust(0xB9BAC2, 0.9F);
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
        Vec3 eyes = caster.getEyePosition();
        Vec3 hand = EyeFx.hand(caster);
        Vec3 way = EyeAbilityEffects.towards(hand, EyeAbilityEffects.aimPoint(level, caster, AIM_RANGE), caster.getLookAngle());
        Volley volley = new Volley(caster, new ArrayList<>(), new HashSet<>());
        for (int i = 0; i < MISSILES; i++) {
            Vec3 start = EyeAbilityEffects.clearUntil(level, caster, eyes, hand.add(side(caster.getYRot()).scale((i - MISSILES / 2) * APART)));
            NinjaProjectile missile = NinjaProjectile.create(level, caster)
                    .withDisplayItem(EyeModels.of("asura_path"))
                    .withAnimation(new ProjectileAnimationSpec(0.0F, 0.0F, 0.0F, 0.0F, 3, 1))
                    .withGravity(0.0)
                    .withLifetime(PROJECTILE_LIFETIME)
                    .withHitboxSize(HITBOX)
                    .withFlightTick(AsuraPathAbility::drawSmoke)
                    .withImpactCallback((projectile, hit) -> onImpact(volley, projectile, hit));
            missile.setPos(start.x, start.y - HITBOX / 2.0D, start.z);
            missile.launch(fan(way, caster.getYRot(), i), PROJECTILE_SPEED);
            volley.missiles().add(missile);
        }
        volley.missiles().forEach(level::addFreshEntity);
        for (int i = 0; i < 6; i++) { // fogonazo en la mano, corto: no debe tapar los misiles
            EyeFx.show(level, ParticleTypes.SMALL_FLAME, EyeFx.near(level, hand, 0.15D, 0.15D),
                    caster.getLookAngle().scale(0.1D + level.random.nextDouble() * 0.2D));
        }
    }

    /** Un disparo: sus misiles y a quien han dado ya. */
    private record Volley(ServerPlayer caster, List<NinjaProjectile> missiles, Set<UUID> struck) {
    }

    /** Hacia donde sale cada uno: abierto hacia los lados de quien mira, tambien si mira al suelo o al cielo. */
    static Vec3 fan(Vec3 look, float yaw, int missile) {
        double turn = Math.toRadians((missile - MISSILES / 2) * FAN_DEGREES);
        return look.scale(Math.cos(turn)).add(side(yaw).scale(Math.sin(turn))).normalize();
    }

    /** La derecha de quien mira. */
    private static Vec3 side(float yaw) {
        return new Vec3(-Math.cos(Math.toRadians(yaw)), 0.0D, -Math.sin(Math.toRadians(yaw)));
    }

    /** Estalla. Si ha dado a alguien, los companeros que pasan a su lado estallan tambien: si no, seguirian de largo. */
    private static void onImpact(Volley volley, NinjaProjectile missile, HitResult hit) {
        if (!(missile.level() instanceof ServerLevel level)) {
            return;
        }
        volley.missiles().remove(missile);
        explode(level, volley, missile, hit.getLocation());
        if (!(hit instanceof EntityHitResult entityHit) || !(entityHit.getEntity() instanceof LivingEntity target)) {
            return;
        }
        for (NinjaProjectile other : List.copyOf(volley.missiles())) {
            Vec3 from = other.getBoundingBox().getCenter().subtract(other.getDeltaMovement()); // unos han avanzado ya este tick y otros no
            Vec3 at = nearestOnPath(from, other.getDeltaMovement().scale(2.0D), target.getBoundingBox());
            if (!other.isRemoved() && EyeAbilityEffects.closest(target.getBoundingBox(), at).distanceTo(at) <= BLAST) {
                volley.missiles().remove(other);
                explode(level, volley, other, at);
                other.discard();
            }
        }
    }

    /** El punto del tramo mas cercano al centro de la caja. */
    static Vec3 nearestOnPath(Vec3 from, Vec3 path, AABB box) {
        double along = box.getCenter().subtract(from).dot(path) / path.lengthSqr();
        return from.add(path.scale(Math.clamp(along, 0.0D, 1.0D)));
    }

    private static void explode(ServerLevel level, Volley volley, NinjaProjectile missile, Vec3 at) {
        Vec3 centre = at.subtract(missile.getDeltaMovement().normalize().scale(0.2D)); // fuera del bloque
        for (int i = 0; i < 12; i++) {
            Vec3 out = EyeFx.near(level, Vec3.ZERO, 1.0D, 1.0D).scale(0.11D);
            EyeFx.show(level, i % 3 == 0 ? ParticleTypes.FLAME : i % 3 == 1 ? ParticleTypes.SMALL_FLAME : ParticleTypes.SMOKE, centre.add(out.scale(2.0D)), out);
        }
        ServerPlayer shooter = missile.shooter(volley.caster());
        for (LivingEntity target : EyeAbilityEffects.livingAround(level, shooter, centre, BLAST)) {
            Vec3 near = EyeAbilityEffects.closest(target.getBoundingBox(), centre);
            if (near.distanceTo(centre) > BLAST || !EyeAbilityEffects.canHurt(shooter, target)
                    || !EyeAbilityEffects.isClear(level, missile, centre, near)
                    && !EyeAbilityEffects.isClear(level, missile, centre, target.getEyePosition())) {
                continue;
            }
            if (!volley.struck().add(target.getUUID())) {
                target.invulnerableTime = 0; // llegan juntos: si no, solo contaria el primero
            }
            EyeAbilityEffects.damage(level, shooter, target, TOTAL_DAMAGE / MISSILES);
        }
    }

    /** Un hilo de humo gris que marca el camino de cada uno; el misil es un modelo (DJT-362). */
    private static void drawSmoke(NinjaProjectile missile) {
        if (!(missile.level() instanceof ServerLevel level) || missile.tickCount < 3) {
            return; // recien salido, el humo taparia la vista de quien dispara
        }
        Vec3 centre = missile.getBoundingBox().getCenter();
        Vec3 step = missile.getDeltaMovement();
        Vec3 tail = centre.subtract(step.normalize().scale(1.3D));
        for (int i = 0; i < 4; i++) {
            EyeFx.show(level, TRAIL, tail.subtract(step.scale(i / 4.0D)));
        }
    }
}
