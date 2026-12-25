package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.entity.NinjaProjectile;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Shinra Tensei echa hacia fuera flechas, kunais y jutsus (DJT-502). Decidido por el usuario; el datapack no tiene esa regla.
 *
 * <p>Salen desde el centro, sin apuntar a nadie. <b>Pasan a ser de quien los desvio</b>: a el no le dan, y si alcanzan a quien los
 * lanzo, le hacen dano. Asi trata tambien Minecraft las bolas de fuego devueltas. El tridente y la perla siguen siendo de su
 * dueno, porque vuelven a el o lo teletransportan.
 */
final class ShinraDeflection {

    /** Lo menos que corre lo que sale despedido, en bloques por tick. */
    private static final double MIN_SPEED = 1.0D;

    private ShinraDeflection() {
    }

    static void repel(ServerLevel level, ServerPlayer caster, Vec3 centre, double radius) {
        List<Projectile> flying = level.getEntitiesOfClass(Projectile.class, new AABB(centre, centre).inflate(radius),
                p -> p.isAlive() && isRepelled(p, caster) && p.getBoundingBox().getCenter().distanceTo(centre) <= radius);
        for (Projectile projectile : flying) {
            boolean ground = projectile instanceof NinjaProjectile ninja && ninja.followsGround();
            Vec3 velocity = outward(centre, projectile.getBoundingBox().getCenter(), projectile.getDeltaMovement(), ground);
            projectile.setDeltaMovement(velocity);
            projectile.hasImpulse = true; // que los clientes lo sepan ya, no cuando toque
            if (!(projectile instanceof ThrownTrident) && !(projectile instanceof ThrownEnderpearl)) {
                projectile.setOwner(caster);
            }
        }
    }

    private static boolean isRepelled(Projectile projectile, ServerPlayer caster) {
        if (projectile.getOwner() == caster || projectile instanceof FishingHook) {
            return false;
        }
        if (projectile instanceof AbstractArrow && projectile.getDeltaMovement().lengthSqr() < 1.0E-4D) {
            return false; // ya clavada
        }
        return !(projectile instanceof NinjaProjectile ninja) || ninja.deflectable();
    }

    /** Hacia fuera desde el centro, con su misma velocidad o un minimo. Lo que va a ras de suelo sigue a ras de suelo. */
    static Vec3 outward(Vec3 centre, Vec3 at, Vec3 velocity, boolean ground) {
        Vec3 out = at.subtract(centre);
        if (ground) {
            out = new Vec3(out.x, 0.0D, out.z);
        }
        if (out.lengthSqr() < 1.0E-4D) { // justo en el centro: por donde vino
            out = velocity.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : velocity.reverse();
        }
        return out.normalize().scale(Math.max(MIN_SPEED, velocity.length()));
    }
}
