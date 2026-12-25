package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.util.RaycastHelper;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Utilidades compartidas por las habilidades oculares de manipulacion de velocidad (empuje/atraccion) y daño en
 * area, para no duplicar la iteracion de objetivos y el impulso. La <b>sincronizacion del impulso al cliente</b>
 * (necesaria para mover a jugadores desde el servidor) se hace con {@code hurtMarked}, que fuerza el envio de la
 * velocidad en el siguiente tick.
 */
final class EyeAbilityEffects {

    /** Bloques que se perdona al apuntar con la mirada. */
    private static final double AIM_MARGIN = 0.5D;

    private EyeAbilityEffects() {
    }

    /** Entidades vivas alrededor de {@code center} (radio {@code radius}), excluyendo al dueno y armor stands. */
    static List<LivingEntity> livingAround(ServerLevel level, ServerPlayer owner, Vec3 center, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius),
                e -> e != owner && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand));
    }

    /**
     * Aplica un impulso de velocidad a una entidad y lo <b>sincroniza</b> (para que valga tambien sobre
     * jugadores, cuyo movimiento controla el cliente): {@code setDeltaMovement} + {@code hurtMarked}.
     */
    static void impulse(LivingEntity target, Vec3 velocity) {
        target.setDeltaMovement(velocity);
        target.hurtMarked = true; // fuerza el envio de la velocidad al cliente el proximo tick
    }

    /** Entidad viva más cercana a {@code center} dentro del radio (excluye dueno/armor stands), o vacio. */
    static Optional<LivingEntity> nearestLiving(ServerLevel level, ServerPlayer owner, Vec3 center, double radius) {
        return livingAround(level, owner, center, radius).stream()
                .min(Comparator.comparingDouble(e -> e.position().distanceToSqr(center)));
    }

    /**
     * A quien esta mirando quien lanza (DJT-389): dentro del alcance, casi en el centro de su vista y sin pared por medio.
     * Si hay varios, el mas centrado.
     */
    static Optional<LivingEntity> lookedAt(ServerLevel level, ServerPlayer caster, double range) {
        Vec3 eyes = caster.getEyePosition();
        Vec3 look = caster.getLookAngle();
        return livingAround(level, caster, eyes, range).stream()
                .filter(e -> isAimedAt(eyes, look, e.getBoundingBox(), range) && caster.hasLineOfSight(e))
                .min(Comparator.comparingDouble(e -> -look.dot(e.getBoundingBox().getCenter().subtract(eyes).normalize())));
    }

    /** Si la mirada pasa por la caja, con medio bloque de margen, y la caja esta delante. */
    static boolean isAimedAt(Vec3 eyes, Vec3 look, AABB box, double range) {
        AABB target = box.inflate(AIM_MARGIN);
        return look.dot(box.getCenter().subtract(eyes)) > 0.0D
                && (target.contains(eyes) || target.clip(eyes, eyes.add(look.scale(range))).isPresent());
    }

    /** El punto donde cae la mira: el primer bloque o criatura, o el final del alcance (DJT-521). */
    static Vec3 aimPoint(ServerLevel level, ServerPlayer caster, double range) {
        Vec3 eyes = caster.getEyePosition();
        Vec3 end = clearUntil(level, caster, eyes, eyes.add(caster.getLookAngle().scale(range)));
        double nearest = Double.MAX_VALUE;
        Vec3 found = end;
        for (LivingEntity target : livingAround(level, caster, eyes, range)) {
            Vec3 at = RaycastHelper.touchPoint(target.getBoundingBox(), eyes, end);
            if (at != null && at.distanceToSqr(eyes) < nearest) {
                nearest = at.distanceToSqr(eyes);
                found = at;
            }
        }
        return found;
    }

    /** Hacia donde lanzar desde {@code start} para llegar a {@code aim}; si esta encima de el, hacia donde se mira. */
    static Vec3 towards(Vec3 start, Vec3 aim, Vec3 look) {
        Vec3 way = aim.subtract(start);
        return way.length() < 0.7D || way.normalize().dot(look) < 0.3D ? look : way.normalize();
    }

    /** De {@code from} hacia {@code to}, hasta donde deje el primer bloque. */
    static Vec3 clearUntil(ServerLevel level, Entity who, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who)).getLocation();
    }

    /** A quienes toca algo que va de {@code from} a {@code to} con ese medio grosor, sin pared por medio (DJT-521). */
    static List<LivingEntity> touchedAlong(ServerLevel level, ServerPlayer owner, Entity what, Vec3 from, Vec3 to, double margin) {
        Vec3 end = clearUntil(level, what, from, to);
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(margin),
                e -> {
                    if (e == owner || !e.isAlive() || e.isSpectator() || e instanceof ArmorStand) {
                        return false;
                    }
                    Vec3 at = RaycastHelper.touchPoint(e.getBoundingBox().inflate(margin), from, end);
                    return at != null && isClear(level, what, at, closest(e.getBoundingBox(), at));
                });
    }

    /** Si no hay ningun bloque entre los dos puntos. */
    static boolean isClear(ServerLevel level, Entity who, Vec3 from, Vec3 to) {
        return clearUntil(level, who, from, to).distanceToSqr(to) < 1.0E-6D;
    }

    /** Si desde ahi se llega a su punto mas cercano o a sus ojos sin cruzar un bloque. */
    static boolean isExposed(ServerLevel level, Entity who, Vec3 from, LivingEntity target) {
        return isClear(level, who, from, closest(target.getBoundingBox(), from)) || isClear(level, who, from, target.getEyePosition());
    }

    /** El punto de la caja mas cercano a {@code to}. */
    static Vec3 closest(AABB box, Vec3 to) {
        return new Vec3(Math.clamp(to.x, box.minX, box.maxX), Math.clamp(to.y, box.minY, box.maxY), Math.clamp(to.z, box.minZ, box.maxZ));
    }

    /** Particulas alrededor de una victima, que ven todos menos ella: le taparian la cara. */
    static void showToOthers(ServerLevel level, LivingEntity victim, ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        for (ServerPlayer viewer : level.players()) {
            if (viewer != victim) {
                level.sendParticles(viewer, particle, false, at.x, at.y, at.z, count, spread, spread, spread, speed);
            }
        }
    }

    /** Vector unitario horizontal (con una componente vertical fija) de {@code from} hacia {@code to}. */
    static Vec3 launchDirection(Vec3 from, Vec3 to, double horizontal, double vertical) {
        Vec3 flat = new Vec3(to.x - from.x, 0, to.z - from.z);
        Vec3 dir = flat.lengthSqr() < 1.0e-4 ? new Vec3(0, 0, 0) : flat.normalize();
        return new Vec3(dir.x * horizontal, vertical, dir.z * horizontal);
    }

    /** Si a ese se le puede hacer dano: ni en creativo, ni a un companero con el fuego amigo quitado. */
    static boolean canHurt(ServerPlayer caster, LivingEntity target) {
        return !(target instanceof Player player) || !player.getAbilities().invulnerable && caster.canHarmPlayer(player);
    }

    /**
     * El {@code instant_damage} del datapack (6, y el doble por cada nivel), a nombre de quien lanza. A los no-muertos los cura,
     * como alli.
     */
    static void harm(Entity direct, ServerPlayer owner, LivingEntity target, int amplifier) {
        MobEffects.HARM.value().applyInstantenousEffect(direct, owner, target, amplifier, 1.0D);
    }

    /** Daño mágico indirecto atribuido al dueno (mismo patron que las familias de efecto de jutsu). */
    static void damage(ServerLevel level, ServerPlayer owner, LivingEntity target, float amount) {
        target.hurt(level.damageSources().indirectMagic(owner, owner), amount);
    }
}
