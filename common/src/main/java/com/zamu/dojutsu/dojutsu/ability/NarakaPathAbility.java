package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.data.NinjaData;
import com.zamu.dojutsu.data.PlayerNinjaData;
import com.zamu.dojutsu.dojutsu.EyeFx;
import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.dojutsu.EyeStrainService;
import com.zamu.dojutsu.empowerment.eightgates.EightGatesService;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Camino Naraka (Rinnegan, DJT-515): el Rey del Infierno sale del suelo y restaura a quien lanza.
 * {@code rinnegan/six_paths/naraka} y {@code main/internal/full_heals}.
 *
 * <p>Cura como el datapack: quita la fatiga del ojo y la de las Ocho Puertas, borra los efectos malos de su lista y da dos
 * segundos de regeneracion y saturacion a tope, 40 de vida. El Rey es solo un dibujo; con la boca abierta saca la lengua, que
 * acaba en dos brazos, y la recoge antes de cerrarla (DJT-519).
 */
public final class NarakaPathAbility implements EyeAbility {

    private static final int HEAL_TICKS = 40;
    private static final int HEAL_LEVEL = 20;

    private static final int LIFE = 72;
    private static final int RISE = 14;
    private static final int CLOSES = 54;
    private static final int SINK = 14;
    /** Del centro del modelo a sus pies, y su altura entera, en bloques. */
    private static final double FEET = 2.4D;
    private static final float TALL = 5.0F;
    private static final double AHEAD = 3.6D;
    private static final double CLOSEST = 2.2D;
    private static final int GROUND_BELOW = 4;

    private static final DustParticleOptions MAGENTA = EyeFx.dust(0xF465E0, 1.0F);
    private static final DustParticleOptions PALE = EyeFx.dust(0xE8FFE4, 0.8F);

    @Override
    public int chakraCost() {
        return 900;
    }

    @Override
    public int strainCost() {
        return 0;
    }

    @Override
    public int cooldownTicks() {
        return 1200; // d.naraka_cd
    }

    @Override
    public int sharedCooldownTicks(String eyeId) {
        return 60; // d.rin_timer
    }

    @Override
    public void execute(EyeAbilityContext context) {
        ServerPlayer caster = context.caster();
        caster.swing(InteractionHand.MAIN_HAND, true);
        restore(caster);
        drawKing(context.level(), caster);
    }

    private static void restore(ServerPlayer caster) {
        PlayerNinjaData data = NinjaData.get(caster);
        EyeStrainService.resetStrain(data);
        EightGatesService.resetStrain(data);
        List.of(MobEffects.POISON, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.WITHER, MobEffects.LEVITATION, MobEffects.DIG_SLOWDOWN,
                MobEffects.BLINDNESS, MobEffects.BAD_OMEN, MobEffects.HUNGER, MobEffects.CONFUSION, MobEffects.WEAKNESS,
                MobEffects.UNLUCK).forEach(caster::removeEffect); // lo que borra full_heals
        caster.addEffect(new MobEffectInstance(MobEffects.REGENERATION, HEAL_TICKS, HEAL_LEVEL, false, false));
        caster.addEffect(new MobEffectInstance(MobEffects.SATURATION, HEAL_TICKS, HEAL_LEVEL, false, false));
    }

    /** Sale delante, de cara a quien lanza, abre la boca mientras lo restaura y se hunde. */
    private static void drawKing(ServerLevel level, ServerPlayer caster) {
        float yaw = caster.getYRot();
        Vec3 ahead = Vec3.directionFromRotation(0.0F, yaw);
        Vec3 ground = ground(level, caster, caster.position().add(ahead.scale(room(level, caster, ahead))));
        JutsuVisual king = JutsuVisual.create(level, EyeModels.of("king_of_hell"), 1.0F,
                new ProjectileAnimationSpec(0.0F, 0.0F, 0.0F, 0.0F, 4, 3), LIFE, false, 0, 0, ground.add(0.0D, FEET, 0.0D), yaw + 180.0F, null);
        king.descendFrom(-TALL, 0, RISE);
        king.sinkAtEnd(TALL, SINK);
        king.showFrame(0);
        king.show();
        Vec3 mouth = ground.add(ahead.scale(-0.6D)).add(0.0D, 1.3D, 0.0D);
        EyeFx.overTicks(level, caster, LIFE, step -> {
            boolean open = step >= RISE && step < CLOSES;
            if (step % 3 == 0) {
                king.showFrame(frame(step));
            }
            if (step < RISE || step > LIFE - SINK) { // el suelo se levanta a su paso
                Vec3 chip = EyeFx.near(level, ground, 1.8D, 0.0D);
                EyeFx.groundChip(level, chip, new Vec3(0.0D, 0.2D, 0.0D));
            }
            if (open) {
                Vec3 from = EyeFx.near(level, mouth, 0.4D, 0.7D);
                Vec3 to = caster.position().add(0.0D, caster.getBbHeight() * 0.5D, 0.0D).subtract(from);
                EyeFx.show(level, step % 2 == 0 ? MAGENTA : PALE, from.add(to.scale(level.random.nextDouble())), to.scale(0.05D));
                EyeFx.show(level, PALE, EyeFx.near(level, caster.position().add(0.0D, 1.0D, 0.0D), 0.6D, 0.9D), new Vec3(0.0D, 0.04D, 0.0D));
            }
        });
    }

    /** Fotograma del Rey: 0 y 1, boca cerrada; 2 y 3, abierta; 4 y 5, la lengua a medias; 6 y 7, fuera del todo. */
    static int frame(int step) {
        int flicker = step / 3 % 2;
        if (step < RISE || step >= CLOSES) {
            return flicker;
        }
        int out = Math.min(step - RISE, CLOSES - 1 - step) / 3; // lo que falta para la boca cerrada, de tres en tres ticks
        return out == 0 ? 2 + flicker : out <= 2 ? 3 + out : 6 + flicker;
    }

    /** A que distancia cabe: si hay una pared cerca, delante de ella. */
    private static double room(ServerLevel level, ServerPlayer caster, Vec3 ahead) {
        Vec3 eyes = caster.getEyePosition();
        BlockHitResult wall = level.clip(new ClipContext(eyes, eyes.add(ahead.scale(AHEAD + 1.0D)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, caster));
        return wall.getType() == HitResult.Type.MISS ? AHEAD : Math.clamp(wall.getLocation().distanceTo(eyes) - 1.0D, CLOSEST, AHEAD);
    }

    /** El suelo de ese sitio, hasta cuatro bloques mas abajo; si no hay, la altura de quien lanza. */
    private static Vec3 ground(ServerLevel level, ServerPlayer caster, Vec3 at) {
        Vec3 from = at.add(0.0D, 1.2D, 0.0D);
        BlockHitResult floor = level.clip(new ClipContext(from, at.subtract(0.0D, GROUND_BELOW, 0.0D), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, caster));
        return floor.getType() == HitResult.Type.MISS ? at : new Vec3(at.x, floor.getLocation().y, at.z);
    }
}
