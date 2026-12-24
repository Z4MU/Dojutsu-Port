package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.entity.CasterPose;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.NinjaProjectile;
import com.zamu.dojutsu.entity.ProjectileTrail;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Lo que se ve cuando Preta se traga algo (DJT-504, ficha 3.57): el jutsu encoge y entra por un cuello de luz, sin estallar. */
final class PretaFx {

    private static final int SWALLOW_TICKS = 12;
    /** De donde sale el cuello si el jutsu no volaba. */
    private static final double AREA_DISTANCE = 3.0D;
    private static final int PALE = 0xBFD4E8;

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
