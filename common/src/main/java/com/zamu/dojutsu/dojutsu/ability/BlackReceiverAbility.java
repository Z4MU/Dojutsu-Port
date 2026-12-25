package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.core.NinjaSfx;
import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.NinjaProjectile;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Receptor negro (Rinnegan, DJT-512): una vara negra que cruza a quien encuentra y se clava en el primer bloque.
 * {@code rinnegan/black_receiver} y {@code throwing/move}.
 *
 * <p>Como en el datapack, hiere una sola vez a cada uno de los que pasan a tres bloques, aunque haya pared por medio, y clavada
 * dura seis segundos sin hacer nada.
 */
public final class BlackReceiverAbility implements EyeAbility {

    static final float SPEED = 0.8F;
    static final int LIFETIME = 120; // d.throwtimer, en vuelo y otra vez clavada
    private static final double RADIUS = 3.0D;
    private static final int CHAKRA_COST = 90;
    /** Lo que retrocede el centro de la vara desde donde choca: queda clavado un palmo de la punta. */
    private static final double STUCK_BACK = 0.45D;

    private static final ProjectileAnimationSpec STILL = new ProjectileAnimationSpec(0.0F, 0.0F, 0.0F, 0.0F, 1, 1);

    @Override
    public int chakraCost() {
        return CHAKRA_COST;
    }

    @Override
    public int strainCost() {
        return 0;
    }

    @Override
    public int cooldownTicks() {
        return 90; // d.bkr_cd
    }

    @Override
    public int sharedCooldownTicks(String eyeId) {
        return 20; // d.rin_timer
    }

    @Override
    public void execute(EyeAbilityContext context) {
        ServerPlayer caster = context.caster();
        ServerLevel level = context.level();
        caster.swing(InteractionHand.MAIN_HAND, true);
        NinjaSfx.toPlayer(caster, SoundEvents.TRIDENT_THROW.value(), SoundSource.MASTER, 0.5F, 0.2F); // solo lo oye quien lanza
        Set<UUID> struck = new HashSet<>();
        NinjaProjectile rod = NinjaProjectile.create(level, caster)
                .withDisplayItem(EyeModels.of("black_receiver"))
                .withAnimation(STILL)
                .withGravity(0.0D)
                .withLifetime(LIFETIME)
                .withThroughEntities(true)
                .withFlightTick(projectile -> strike(projectile, projectile.shooter(caster), struck))
                .withImpactCallback((projectile, hit) -> stick(projectile, hit.getLocation()));
        rod.launch(caster.getLookAngle(), SPEED);
        level.addFreshEntity(rod);
    }

    private static void strike(NinjaProjectile rod, ServerPlayer shooter, Set<UUID> struck) {
        if (!(rod.level() instanceof ServerLevel level)) {
            return;
        }
        for (LivingEntity target : EyeAbilityEffects.livingAround(level, shooter, rod.position(), RADIUS)) {
            if (target.distanceToSqr(rod.position()) <= RADIUS * RADIUS && struck.add(target.getUUID())) {
                EyeAbilityEffects.harm(rod, shooter, target, 0);
            }
        }
    }

    /** Se queda clavada tal como venia. */
    private static void stick(NinjaProjectile rod, Vec3 at) {
        if (!(rod.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 way = rod.getDeltaMovement().normalize();
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        JutsuVisual stuck = JutsuVisual.create(level, EyeModels.of("black_receiver"), 1.0F, STILL, LIFETIME, false, 0, 0,
                at.subtract(way.scale(STUCK_BACK)), yaw, null);
        stuck.setXRot((float) -Math.toDegrees(Math.asin(Math.clamp(way.y, -1.0D, 1.0D))));
        stuck.show();
        NinjaSfx.at(level, at.x, at.y, at.z, SoundEvents.TRIDENT_HIT_GROUND, SoundSource.MASTER, 0.6F, 1.0F, NinjaSfx.RANGE_10);
    }
}
