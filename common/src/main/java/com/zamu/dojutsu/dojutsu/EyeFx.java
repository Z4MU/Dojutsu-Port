package com.zamu.dojutsu.dojutsu;

import com.zamu.dojutsu.entity.AbilityAnchor;
import java.util.function.IntConsumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Particulas de las habilidades oculares, mandadas <b>a cada jugador por separado</b> (DJT-356): asi se calla la que
 * caeria pegada a sus ojos, que ocuparia media pantalla, sin quitarsela a los demas.
 */
public final class EyeFx {

    /** Hasta donde se ven, en bloques. {@code sendParticles} normal se queda en 32. */
    private static final double RANGE = 64.0D;

    /** Lo que se deja libre delante de los ojos de cada uno. */
    private static final double EYE_CLEARANCE = 0.8D;

    private EyeFx() {
    }

    /** Una particula quieta. */
    public static void show(ServerLevel level, ParticleOptions particle, Vec3 at) {
        show(level, particle, at, Vec3.ZERO);
    }

    /** Una particula con su velocidad, en bloques por tick. */
    public static void show(ServerLevel level, ParticleOptions particle, Vec3 at, Vec3 velocity) {
        show(level, particle, at, velocity, viewer -> true);
    }

    /** Lo mismo, solo para quien cumpla {@code audience}. */
    public static void show(ServerLevel level, ParticleOptions particle, Vec3 at, Vec3 velocity,
            Predicate<ServerPlayer> audience) {
        for (ServerPlayer viewer : level.players()) {
            double distance = viewer.getEyePosition().distanceTo(at);
            if (distance >= EYE_CLEARANCE && distance <= RANGE && audience.test(viewer)) {
                // con cuenta 0 los tres "margenes" son la velocidad; el lejano solo si hace falta, que se salta las opciones
                level.sendParticles(viewer, particle, distance > 31.0D, at.x, at.y, at.z, 0,
                        velocity.x, velocity.y, velocity.z, 1.0D);
            }
        }
    }

    /** Polvo de un color {@code 0xRRGGBB}. */
    public static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(new Vector3f((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F,
                (rgb & 0xFF) / 255.0F), size);
    }

    /** Un punto al azar en una caja centrada en {@code center}. */
    public static Vec3 near(ServerLevel level, Vec3 center, double horizontal, double vertical) {
        return center.add((level.random.nextDouble() * 2.0D - 1.0D) * horizontal,
                (level.random.nextDouble() * 2.0D - 1.0D) * vertical,
                (level.random.nextDouble() * 2.0D - 1.0D) * horizontal);
    }

    /** Repite un dibujo durante unos ticks; {@code step} va de 1 a {@code ticks}. */
    public static void overTicks(ServerLevel level, Entity owner, int ticks, IntConsumer step) {
        level.addFreshEntity(AbilityAnchor.create(level, owner, ticks + 1)
                .withTickCallback(anchor -> step.accept(anchor.tickCount)));
    }

    /** Levanta un trozo del suelo que haya bajo ese punto, hasta tres bloques mas abajo. En el aire no hace nada. */
    public static void groundChip(ServerLevel level, Vec3 at, Vec3 velocity) {
        BlockPos pos = BlockPos.containing(at.x, at.y + 0.5D, at.z);
        for (int down = 0; down < 4; down++) {
            BlockState state = level.getBlockState(pos.below(down));
            if (!state.getCollisionShape(level, pos.below(down)).isEmpty()) {
                show(level, new BlockParticleOption(ParticleTypes.BLOCK, state),
                        new Vec3(at.x, pos.getY() - down + 1.1D, at.z), velocity);
                return;
            }
        }
    }

    /** Un punto al azar del tramo que el proyectil va a recorrer en este tick: si no, su estela sale a saltos. */
    public static Vec3 ahead(ServerLevel level, Entity projectile) {
        return projectile.getBoundingBox().getCenter()
                .add(projectile.getDeltaMovement().scale(level.random.nextDouble()));
    }

    /** Un punto de un circulo de cara a {@code axis}. */
    public static Vec3 around(Vec3 center, Vec3 axis, double angle, double radius) {
        Vec3 forward = axis.normalize();
        Vec3 side = forward.cross(new Vec3(0.0D, 1.0D, 0.0D));
        side = side.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
        Vec3 up = side.cross(forward);
        return center.add(side.scale(Math.cos(angle) * radius)).add(up.scale(Math.sin(angle) * radius));
    }

    /** La mano principal de quien lanza, un poco por delante. */
    public static Vec3 hand(LivingEntity caster) {
        double yaw = Math.toRadians(caster.getYRot());
        double side = caster.getMainArm() == HumanoidArm.RIGHT ? 0.35D : -0.35D;
        return caster.getEyePosition().add(caster.getLookAngle().scale(0.6D))
                .add(-Math.cos(yaw) * side, -0.4D, -Math.sin(yaw) * side);
    }
}
