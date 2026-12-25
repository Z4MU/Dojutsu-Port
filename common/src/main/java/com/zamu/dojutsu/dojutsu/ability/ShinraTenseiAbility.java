package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.data.NinjaData;
import com.zamu.dojutsu.dojutsu.EyeFx;
import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.entity.CasterPose;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import com.zamu.dojutsu.entity.ShellLook;
import com.zamu.dojutsu.entity.WaveGrowth;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Shinra Tensei / "Almighty Push": empuja y dana a todos los de alrededor, y echa hacia fuera lo que venga volando. {@code [S05]},
 * {@code rinnegan/six_paths/deva} y {@code rinne_sharingan/shinra_tensei}: dos versiones, segun el ojo ({@link ShinraForce}).
 *
 * <p>El golpe es inmediato. La fuerza casi no se ve: una burbuja gris que crece hasta donde llega el golpe y se va, y el polvo que
 * levanta (DJT-502, ficha 3.53). La grande, en {@link GreatShinraFx} y {@link Crater}. Quien lanza no ve la burbuja en primera
 * persona, solo el polvo.
 */
public final class ShinraTenseiAbility implements EyeAbility {

    private static final String RINNE_SHARINGAN = "rinne_sharingan";
    private static final int STRAIN_COST = 0; // el datapack no añade eye_strain en el Deva/Shinra Tensei

    /** {@code resistance 1 255} del datapack: un segundo sin dano para quien lanza. */
    private static final int GUARD_TICKS = 20;

    /** Lo que tarda la burbuja en llegar al borde, y en borrarse. El golpe es inmediato. */
    private static final int WAVE_TICKS = 5;
    private static final int FADE_TICKS = 5;
    private static final int POSE_TICKS = 14;
    private static final int SPOKES = 12;
    private static final ShellLook GREY = new ShellLook(0xDCE3E6, 0.30F, 0.05F, FADE_TICKS, 0);
    static final ProjectileAnimationSpec STILL = new ProjectileAnimationSpec(0.0F, 0.0F, 0.0F, 0.0F, 1, 1);

    private static final DustParticleOptions STREAK = EyeFx.dust(0xDCE3E6, 0.7F);
    private static final DustParticleOptions EARTH = EyeFx.dust(0xB79B6C, 2.0F);

    /** Todo lo que cambia segun el ojo sale de aqui. */
    static ShinraForce forceOf(String eyeId) {
        return RINNE_SHARINGAN.equals(eyeId) ? ShinraForce.GREAT : ShinraForce.NORMAL;
    }

    @Override
    public int chakraCost() {
        return ShinraForce.NORMAL.chakra();
    }

    @Override
    public int chakraCost(String eyeId) {
        return forceOf(eyeId).chakra();
    }

    @Override
    public int strainCost() {
        return STRAIN_COST;
    }

    /**
     * Las dos versiones del datapack esperan distinto (DJT-351): la del Rinnegan ({@code deva}), 200 propios y 40
     * comunes; la del Rinne Sharingan ({@code shinra_tensei/summon}), solo 300 comunes, que bloquean las demas.
     */
    @Override
    public int cooldownTicks(String eyeId) {
        return RINNE_SHARINGAN.equals(eyeId) ? 0 : 200;
    }

    @Override
    public int sharedCooldownTicks(String eyeId) {
        return RINNE_SHARINGAN.equals(eyeId) ? 300 : 40;
    }

    @Override
    public void execute(EyeAbilityContext context) {
        ChibakuPrison.slipOut(context.caster()); // aparta lo que tira de el (DJT-508)
        ServerPlayer caster = context.caster();
        ServerLevel level = context.level();
        ShinraForce force = forceOf(NinjaData.get(caster).eye().poweredEye().orElse(""));
        Vec3 centre = caster.getBoundingBox().getCenter();
        caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, GUARD_TICKS, 255, false, false));
        caster.swing(InteractionHand.MAIN_HAND, true);
        strike(level, caster, centre, force);
        ShinraDeflection.repel(level, caster, centre, force.radius());
        if (force == ShinraForce.GREAT) {
            GreatShinraFx.draw(level, caster, centre, force.radius());
            Crater.open(level, caster, force.radius() / GreatShinraFx.WAVE_TICKS);
        } else {
            drawPush(level, caster, centre, force);
        }
    }

    /** Golpea y empuja, de una vez, a todos los que alcanza. */
    private static void strike(ServerLevel level, ServerPlayer caster, Vec3 centre, ShinraForce force) {
        for (LivingEntity target : EyeAbilityEffects.livingAround(level, caster, centre, force.radius())) {
            float damage = force.damageAt(distance(centre, target.getBoundingBox()));
            if (damage > 0.0F) {
                EyeAbilityEffects.damage(level, caster, target, damage);
                EyeAbilityEffects.impulse(target, EyeAbilityEffects.launchDirection(centre, target.position(), force.push(), force.lift()));
            }
        }
    }

    /** Hasta el punto mas cercano de esa caja. */
    static double distance(Vec3 from, AABB box) {
        return Math.sqrt(box.distanceToSqr(from));
    }

    private static void drawPush(ServerLevel level, ServerPlayer caster, Vec3 centre, ShinraForce force) {
        float radius = (float) force.radius();
        JutsuVisual shell = JutsuVisual.create(level, EyeModels.of("gravity_shell"), radius, STILL, WAVE_TICKS + FADE_TICKS, false, 0, 0,
                centre, 0.0F, caster);
        shell.shell(GREY);
        shell.growAs(new WaveGrowth(0.1F, WAVE_TICKS));
        shell.pose(caster, CasterPose.PALM, POSE_TICKS);
        shell.show();
        Vec3 feet = caster.position();
        EyeFx.overTicks(level, caster, WAVE_TICKS, tick -> drawWave(level, feet, radius * tick / WAVE_TICKS));
        level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1.0F, 0.6F);
    }

    /** El anillo que levanta el suelo que pisa y unas pocas rayas de aire hacia fuera (DJT-357). */
    private static void drawWave(ServerLevel level, Vec3 origin, double radius) {
        int chips = (int) (10 + radius * 5);
        for (int i = 0; i < chips; i++) {
            Vec3 out = direction(Math.PI * 2.0D * i / chips);
            Vec3 at = origin.add(out.scale(radius));
            EyeFx.groundChip(level, at, out.add(0.0D, 0.6D, 0.0D));
            if (i % 3 == 0) {
                EyeFx.show(level, ParticleTypes.POOF, at.add(0.0D, 0.2D, 0.0D), out.scale(0.25D));
            } else if (i % 3 == 1) {
                EyeFx.show(level, EARTH, at.add(0.0D, 0.3D, 0.0D));
            }
        }
        for (int i = 0; i < SPOKES; i++) {
            Vec3 out = direction(Math.PI * 2.0D * i / SPOKES);
            double height = 0.6D + i % 3 * 0.5D;
            for (int step = 0; step < 4; step++) {
                EyeFx.show(level, STREAK, origin.add(out.scale(radius - step * 0.25D)).add(0.0D, height, 0.0D));
            }
        }
    }

    static Vec3 direction(double angle) {
        return new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
    }
}
