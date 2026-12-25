package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.dojutsu.EyeFx;
import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.entity.CasterPose;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import java.util.Optional;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Camino Humano (Rinnegan, DJT-514): arranca el alma a quien se toca. {@code rinnegan/six_paths/human}.
 *
 * <p>192 de dano, como el datapack, pero <b>a uno solo y al alcance de la mano</b>: alli mata a todos los que esten a seis bloques.
 * Lo decidio el usuario. Sin nadie a quien tocar no se lanza ni cobra. A los no-muertos los cura, como alli.
 */
public final class HumanPathAbility implements EyeAbility {

    /** Lo que alcanza una mano, como un golpe normal. */
    static final double REACH = 3.0D;
    /** {@code instant_damage 2 5}: 6 doblado cinco veces, 192. */
    static final int HARM_LEVEL = 5;

    private static final int PULL_TICKS = 24;
    private static final float LAST_SIZE = 0.25F;
    private static final DustParticleOptions GLOW = EyeFx.dust(0xB58CFF, 0.9F);

    @Override
    public int chakraCost() {
        return 1500;
    }

    @Override
    public int strainCost() {
        return 0;
    }

    @Override
    public int cooldownTicks() {
        return 1200; // d.human_cd
    }

    @Override
    public int sharedCooldownTicks(String eyeId) {
        return 50; // d.rin_timer
    }

    @Override
    public boolean canApply(EyeAbilityContext context) {
        return target(context).isPresent();
    }

    private static Optional<LivingEntity> target(EyeAbilityContext context) {
        return EyeAbilityEffects.lookedAt(context.level(), context.caster(), REACH)
                .filter(target -> EyeAbilityEffects.canHurt(context.caster(), target));
    }

    @Override
    public void execute(EyeAbilityContext context) {
        LivingEntity target = target(context).orElse(null);
        if (target == null) {
            return;
        }
        ServerPlayer caster = context.caster();
        caster.swing(InteractionHand.MAIN_HAND, true);
        drawSoul(context.level(), caster, target);
        EyeAbilityEffects.harm(caster, caster, target, HARM_LEVEL);
    }

    /** El alma sale del cuerpo a jirones y se encoge hasta la mano. */
    private static void drawSoul(ServerLevel level, ServerPlayer caster, LivingEntity target) {
        Vec3 hand = EyeFx.hand(caster).add(caster.getLookAngle().scale(0.4D));
        Vec3 body = target.position().add(0.0D, target.getBbHeight() * 0.7D, 0.0D);
        Vec3 way = hand.subtract(body);
        Vec3 aim = way.lengthSqr() < 1.0E-4D ? caster.getLookAngle().reverse() : way.normalize();
        float yaw = (float) Math.toDegrees(Math.atan2(-aim.x, aim.z));
        JutsuVisual soul = JutsuVisual.create(level, EyeModels.of("human_soul"), LAST_SIZE,
                new ProjectileAnimationSpec(0.0F, 0.0F, 0.0F, 0.0F, 3, 2), PULL_TICKS, false, 0, 0, hand, yaw, null);
        soul.setXRot((float) -Math.toDegrees(Math.asin(Math.clamp(aim.y, -1.0D, 1.0D))));
        soul.travelFrom(way.reverse(), 1.0F / LAST_SIZE, 4, PULL_TICKS - 5);
        soul.pose(caster, CasterPose.PALM, PULL_TICKS);
        soul.show();
        EyeFx.overTicks(level, target, PULL_TICKS / 2, step -> {
            for (int i = 0; i < 3; i++) {
                EyeFx.show(level, GLOW, EyeFx.near(level, body, target.getBbWidth() * 0.7D, target.getBbHeight() * 0.35D), aim.scale(0.05D));
            }
        });
    }
}
