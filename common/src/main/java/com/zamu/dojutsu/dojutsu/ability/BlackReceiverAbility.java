package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.core.NinjaSfx;
import com.zamu.dojutsu.dojutsu.EyeFx;
import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.NinjaProjectile;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Receptor negro (Rinnegan, DJT-512): una hoja negra que cruza a quien encuentra y se clava en el primer bloque.
 * {@code rinnegan/black_receiver} y {@code throwing/move}.
 *
 * <p>Sale de la mano hacia el punto de la mira. Hiere una sola vez a cada uno de los que <b>toca</b>. Es un desvio decidido por el
 * usuario (DJT-521): el datapack hiere a todos los que quedan a tres bloques, tambien detras de una pared. Clavada dura seis
 * segundos sin hacer nada, como alli.
 */
public final class BlackReceiverAbility implements EyeAbility {

    static final float SPEED = 0.8F;
    static final int LIFETIME = 120; // d.throwtimer, en vuelo y otra vez clavada
    /** Lo que se perdona al rozar: el margen de las flechas. */
    static final double MARGIN = 0.3D;
    private static final int CHAKRA_COST = 90;
    private static final double AIM_RANGE = 64.0D;
    /** Del centro de la hoja a la punta, y lo que entra la punta en el bloque. */
    private static final double TIP = 0.98D;
    private static final double BURIED = 0.25D;

    private static final ProjectileAnimationSpec STILL = new ProjectileAnimationSpec(0.0F, 0.0F, 0.0F, 0.0F, 1, 1);
    private static final DustParticleOptions DARK = EyeFx.dust(0x16161B, 0.4F);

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
        Vec3 eyes = caster.getEyePosition();
        Vec3 look = caster.getLookAngle();
        Vec3 hand = EyeAbilityEffects.clearUntil(level, caster, eyes, EyeFx.hand(caster)); // pegado a una pared, no sale al otro lado
        Set<UUID> struck = new HashSet<>();
        NinjaProjectile rod = NinjaProjectile.create(level, caster)
                .withDisplayItem(EyeModels.of("black_receiver"))
                .withAnimation(STILL)
                .withGravity(0.0D)
                .withLifetime(LIFETIME)
                .withThroughEntities(true)
                .withFlightTick(projectile -> fly(projectile, projectile.shooter(caster), struck));
        rod.setPos(hand.x, hand.y - rod.getBbHeight() / 2.0D, hand.z);
        rod.launch(EyeAbilityEffects.towards(hand, EyeAbilityEffects.aimPoint(level, caster, AIM_RANGE), look), SPEED);
        strike(level, rod, caster, eyes, hand, struck); // quien esta pegado a quien lanza
        level.addFreshEntity(rod);
    }

    /** Lo que recorre la punta en este tick: hiere a quien toca y, si llega a un bloque, se clava. */
    private static void fly(NinjaProjectile rod, ServerPlayer shooter, Set<UUID> struck) {
        if (!(rod.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 centre = rod.getBoundingBox().getCenter();
        Vec3 way = rod.getDeltaMovement().normalize();
        Vec3 tip = centre.add(rod.getDeltaMovement()).add(way.scale(TIP));
        strike(level, rod, shooter, centre, tip, struck);
        for (int i = 0; i < 4 && rod.tickCount > 1; i++) { // la estela, detras y fina
            EyeFx.show(level, DARK, centre.subtract(way.scale(TIP + 0.15D + SPEED * i / 4.0D)));
        }
        BlockHitResult wall = level.clip(new ClipContext(centre, tip, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, rod));
        if (wall.getType() != HitResult.Type.MISS) {
            stick(level, wall.getLocation(), way);
            rod.discard();
        }
    }

    private static void strike(ServerLevel level, NinjaProjectile rod, ServerPlayer shooter, Vec3 from, Vec3 to, Set<UUID> struck) {
        for (LivingEntity target : EyeAbilityEffects.touchedAlong(level, shooter, rod, from, to, MARGIN)) {
            if (struck.add(target.getUUID())) {
                EyeAbilityEffects.harm(rod, shooter, target, 0);
            }
        }
    }

    /** Se queda clavada tal como venia. */
    private static void stick(ServerLevel level, Vec3 at, Vec3 way) {
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        JutsuVisual stuck = JutsuVisual.create(level, EyeModels.of("black_receiver"), 1.0F, STILL, LIFETIME, false, 0, 0,
                at.subtract(way.scale(TIP - BURIED)), yaw, null);
        stuck.setXRot((float) -Math.toDegrees(Math.asin(Math.clamp(way.y, -1.0D, 1.0D))));
        stuck.show();
        NinjaSfx.at(level, at.x, at.y, at.z, SoundEvents.TRIDENT_HIT_GROUND, SoundSource.MASTER, 0.6F, 1.0F, NinjaSfx.RANGE_10);
    }
}
