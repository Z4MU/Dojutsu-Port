package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Que pasa cuando un golpe cargado da a alguien (F11/DJT-300), lo haya detectado quien lo haya detectado: el puno de
 * siempre o un {@link ContactDetector}.
 *
 * @param damage        dano del jutsu
 * @param bySpeed       si el dano depende de la velocidad ({@link ChargeMath})
 * @param lightning     si cae un rayo sobre el objetivo. Solo las tecnicas de rayo: hasta DJT-300 caia en todas, tambien
 *                      en el Rasengan
 * @param launch        velocidad con la que sale despedido hacia delante, en bloques por tick (0 = no sale)
 * @param launchUp      velocidad hacia arriba
 * @param targetEffects pociones para el objetivo
 * @param burst         particulas del golpe
 */
record StrikeImpact(float damage, boolean bySpeed, boolean lightning, double launch, double launchUp,
        List<MobEffectSpec> targetEffects, ParticleOptions burst) {

    static StrikeImpact of(JutsuEntry jutsu, float damage, boolean bySpeed) {
        JsonObject json = jutsu.effectParams().getAsJsonObject();
        return new StrikeImpact(damage, bySpeed, isLightning(jutsu),
                GsonHelper.getAsDouble(json, "launch", 0.0D), GsonHelper.getAsDouble(json, "launchUp", 0.0D),
                MobEffectSpec.parseList(json, "targetEffects"), EffectVfx.parse(json).particleFor(jutsu.definition()));
    }

    static boolean isLightning(JutsuEntry jutsu) {
        return jutsu.definition().affinityRequirements().stream().anyMatch(r -> "lightning".equals(r.natureId()));
    }

    /** Dano que hace a esa velocidad. */
    float damageAt(double closingSpeed) {
        return bySpeed ? (float) (damage * ChargeMath.multiplier(closingSpeed)) : damage;
    }

    void apply(ServerPlayer attacker, LivingEntity target, double closingSpeed) {
        ServerLevel level = attacker.serverLevel();
        if (lightning) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(target.getX(), target.getY(), target.getZ());
                bolt.setVisualOnly(true); // el dano lo aplicamos nosotros (configurable por jutsu)
                bolt.setCause(attacker);
                level.addFreshEntity(bolt);
            }
        }
        Vec3 at = target.getBoundingBox().getCenter();
        level.sendParticles(burst, at.x, at.y, at.z, 30, 0.3D, 0.5D, 0.3D, 0.15D);
        float amount = damageAt(closingSpeed);
        if (amount > 0) {
            target.hurt(level.damageSources().indirectMagic(attacker, attacker), amount);
        }
        targetEffects.forEach(effect -> effect.applyTo(target));
        if (launch > 0 || launchUp > 0) {
            Vec3 look = attacker.getLookAngle();
            Vec3 ahead = new Vec3(look.x, 0.0D, look.z).normalize();
            target.setDeltaMovement(ahead.x * launch, launchUp, ahead.z * launch);
            target.hurtMarked = true; // si es un jugador, su cliente tiene que enterarse del empujon
        }
    }
}
