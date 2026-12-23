package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Que pasa cuando un golpe cargado da a alguien (F11/DJT-300), lo haya detectado quien lo haya detectado: el puno de
 * siempre o un {@link ContactDetector}.
 *
 * @param damage        dano del jutsu
 * @param bySpeed       si el dano depende de la velocidad ({@link ChargeMath})
 * @param skyBolts      rayos que caen del cielo sobre el objetivo ({@link SkyBolts}); casi siempre ninguno
 * @param launch        velocidad con la que sale despedido hacia delante, en bloques por tick (0 = no sale)
 * @param launchUp      velocidad hacia arriba
 * @param targetEffects pociones para el objetivo
 * @param burst         particulas del golpe
 * @param arcs          el golpe que atraviesa del Chidori y el Raikiri, si lo declara
 */
record StrikeImpact(float damage, boolean bySpeed, int skyBolts, double launch, double launchUp,
        List<MobEffectSpec> targetEffects, ParticleOptions burst, Optional<ImpactArcs> arcs) {

    static StrikeImpact of(JutsuEntry jutsu, float damage, boolean bySpeed) {
        JsonObject json = jutsu.effectParams().getAsJsonObject();
        return new StrikeImpact(damage, bySpeed, SkyBolts.count(json),
                GsonHelper.getAsDouble(json, "launch", 0.0D), GsonHelper.getAsDouble(json, "launchUp", 0.0D),
                MobEffectSpec.parseList(json, "targetEffects"), EffectVfx.parse(json).particleFor(jutsu.definition()),
                ImpactArcs.parse(json));
    }

    /** Dano que hace a esa velocidad. */
    float damageAt(double closingSpeed) {
        return bySpeed ? (float) (damage * ChargeMath.multiplier(closingSpeed)) : damage;
    }

    void apply(ServerPlayer attacker, LivingEntity target, double closingSpeed) {
        ServerLevel level = attacker.serverLevel();
        SkyBolts.strike(level, target, skyBolts, attacker);
        Vec3 at = target.getBoundingBox().getCenter();
        level.sendParticles(burst, at.x, at.y, at.z, 30, 0.3D, 0.5D, 0.3D, 0.15D);
        arcs.ifPresent(a -> a.play(attacker, target));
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
