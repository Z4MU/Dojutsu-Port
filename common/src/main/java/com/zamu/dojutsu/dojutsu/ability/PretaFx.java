package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.dojutsu.EyeFx;
import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.entity.CasterPose;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.NinjaProjectile;
import com.zamu.dojutsu.entity.ProjectileTrail;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Lo que se ve cuando Preta se traga algo (DJT-504, ficha 3.57): el jutsu encoge y entra por un cuello de luz, sin estallar. */
final class PretaFx {

    private static final int SWALLOW_TICKS = 12;
    /** De donde sale el cuello si el jutsu no volaba. */
    private static final double AREA_DISTANCE = 3.0D;
    private static final int PALE = 0xBFD4E8;
    private static final int THREADS = 4;
    private static final int THREAD_TICKS = 15;
    private static final int THREAD_POINTS = 6;
    private static final DustParticleOptions VIOLET = EyeFx.dust(0xC9A8FF, 0.7F);
    private static final DustParticleOptions WHITE = EyeFx.dust(0xFFFFFF, 0.5F);

    private PretaFx() {
    }

    static void swallow(ServerPlayer player, NinjaProjectile projectile) {
        JutsuVisual visual = JutsuVisual.create(player.level(), projectile.getItem(), projectile.growth().at(projectile.tickCount), projectile.animation(),
                SWALLOW_TICKS, false, 0, 0, projectile.getBoundingBox().getCenter(), 0.0F, null);
        visual.swallowedBy(player, tint(projectile.trail()), !projectile.hidden());
        visual.pose(player, CasterPose.PALM, SWALLOW_TICKS);
        visual.show();
    }

    static void swallowFrom(ServerPlayer player, LivingEntity caster) {
        Vec3 centre = player.getBoundingBox().getCenter();
        Vec3 from = caster.getBoundingBox().getCenter().subtract(centre);
        Vec3 at = centre.add((from.lengthSqr() < 1.0E-4D ? player.getLookAngle() : from.normalize()).scale(AREA_DISTANCE));
        JutsuVisual visual = JutsuVisual.create(player.level(), EyeModels.of("preta_neck"), 1.0F, ShinraTenseiAbility.STILL, SWALLOW_TICKS, false, 0, 0,
                at, 0.0F, null);
        visual.swallowedBy(player, PALE, false);
        visual.pose(player, CasterPose.PALM, SWALLOW_TICKS);
        visual.show();
    }

    /** Cuatro hilos violeta, blancos por dentro, que van de la victima al ninja (DJT-505). */
    static void steal(ServerPlayer player, LivingEntity victim) {
        ServerLevel level = player.serverLevel();
        for (int i = 0; i < 8; i++) {
            EyeFx.show(level, VIOLET, EyeFx.near(level, victim.getBoundingBox().getCenter(), victim.getBbWidth() * 0.6D, victim.getBbHeight() * 0.4D));
        }
        EyeFx.overTicks(level, player, THREAD_TICKS, tick -> {
            Vec3 from = victim.getBoundingBox().getCenter();
            Vec3 path = player.getBoundingBox().getCenter().subtract(from);
            if (path.lengthSqr() < 1.0E-4D || victim.level() != player.level()) {
                return;
            }
            for (int thread = 0; thread < THREADS; thread++) {
                double angle = Math.PI * 2.0D * thread / THREADS + Math.PI / 4.0D;
                for (int i = 0; i < THREAD_POINTS; i++) {
                    double part = (tick * 1.4D - thread) / THREAD_TICKS - i * 0.05D; // la cabeza por delante y su cola detras
                    if (part >= 0.0D && part <= 1.0D) {
                        Vec3 at = EyeFx.around(from.add(path.scale(part)), path, angle + part * 1.5D, Math.sin(part * Math.PI) * 0.45D);
                        EyeFx.show(level, i % 3 == 0 ? WHITE : VIOLET, at);
                    }
                }
            }
        });
    }

    /** El color del jutsu, segun su estela. */
    private static int tint(ProjectileTrail trail) {
        return switch (trail) {
            case FIRE, DRAGON_FIRE -> 0xFF8A2A;
            case WATER -> 0x4FA8E8;
            case EARTH -> 0x9A7448;
            default -> PALE;
        };
    }
}
