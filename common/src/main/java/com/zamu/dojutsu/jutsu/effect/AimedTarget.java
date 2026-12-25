package com.zamu.dojutsu.jutsu.effect;

import com.zamu.dojutsu.util.RaycastHelper;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/** El ser vivo al que mira quien lanza, sin muros por medio (F11/DJT-412). Mismos excluidos que {@link NearestTarget}. */
final class AimedTarget {

    /** Lo que se perdona al apuntar, en bloques. */
    static final double MARGIN = 0.3D;

    private AimedTarget() {
    }

    static Optional<LivingEntity> of(ServerLevel level, LivingEntity caster, double range) {
        Vec3 eye = caster.getEyePosition();
        Vec3 far = eye.add(caster.getLookAngle().scale(range));
        Vec3 end = level.clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster)).getLocation();
        return level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0D),
                e -> !e.isPassengerOfSameVehicle(caster) && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand)
                        && RaycastHelper.touchPoint(e.getBoundingBox().inflate(MARGIN), eye, end) != null)
                .stream().min(Comparator.comparingDouble(
                        e -> RaycastHelper.touchPoint(e.getBoundingBox().inflate(MARGIN), eye, end).distanceToSqr(eye)));
    }
}
