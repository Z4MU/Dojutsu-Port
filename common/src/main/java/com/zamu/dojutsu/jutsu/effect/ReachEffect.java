package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.zamu.dojutsu.core.ServerTickDispatcher;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Familia ALCANCE (DJT-434): el brazo de quien lanza se vuelve algo que sale hacia donde mira, hiere una vez a cada uno que toca y
 * vuelve a el. No deja nada en el mundo y no cruza paredes. Quien lanza se queda quieto mientras dura.
 *
 * <p>Parametros: {@code reach} (bloques desde los ojos, def. 4.6) · {@code nearRadius} y {@code farRadius} (lo gordo que es junto a la mano y en
 * la punta, def. 0.35 y 0.95) · {@code damage} · {@code out} (que parte de su largo tiene en cada fotograma mientras sale; hiere en
 * todos ellos) · {@code rootTicks} (def. 20) · {@code debris} (bloque de los trozos al herir) · {@code animation} · {@link EffectSfx}.
 */
public final class ReachEffect implements JutsuEffect {

    /** Del ojo al sitio del que sale. */
    private static final double SIDE = 0.3D;
    private static final double DOWN = 0.25D;
    /** De los ojos a la mano, con el brazo al frente. */
    static final double HAND = 0.65D;

    /** Con la pared delante, no menos de esto. */
    private static final float SHORTEST = 0.12F;

    /** Parametros de la familia (puro y testeable). */
    public record Params(double reach, double nearRadius, double farRadius, float damage, List<Double> out, int rootTicks, String debris,
            ProjectileAnimationSpec animation, EffectSfx sfx) {

        public static Params parse(JsonObject json) {
            List<Double> out = new ArrayList<>();
            GsonHelper.getAsJsonArray(json, "out", new JsonArray()).forEach(part -> out.add(part.getAsDouble()));
            return new Params(GsonHelper.getAsDouble(json, "reach", 4.6D), GsonHelper.getAsDouble(json, "nearRadius", 0.35D),
                    GsonHelper.getAsDouble(json, "farRadius", 0.95D), GsonHelper.getAsFloat(json, "damage", 0.0F),
                    out.isEmpty() ? List.of(1.0D) : List.copyOf(out), GsonHelper.getAsInt(json, "rootTicks", 20),
                    GsonHelper.getAsString(json, "debris", "minecraft:dirt"), ProjectileAnimationSpec.parse(json), EffectSfx.parse(json));
        }

        /** Que parte de su largo se dibuja si a esa distancia de los ojos hay una pared. */
        float shown(double free) {
            return (float) Math.clamp((free - HAND) / (reach - HAND), SHORTEST, 1.0D);
        }

        /** Si toca esa caja, saliendo de {@code from} hacia {@code way} con ese largo. */
        boolean touches(AABB box, Vec3 from, Vec3 way, double length) {
            for (double along = 0.0D; along <= length; along += 0.2D) {
                Vec3 at = from.add(way.scale(along));
                double thick = nearRadius + (farRadius - nearRadius) * along / reach;
                if (TouchShape.closest(box, at).distanceToSqr(at) <= thick * thick) {
                    return true;
                }
            }
            return false;
        }
    }

    @Override
    public void apply(ServerLevel level, LivingEntity caster, JutsuEntry jutsu) {
        Params params = Params.parse(jutsu.effectParams().getAsJsonObject());
        params.sfx().play(level, caster.getX(), caster.getY(), caster.getZ());
        GroundedEffect.root(caster, params.rootTicks());
        if (caster instanceof ServerPlayer player) {
            ProjectileAnimationSpec animation = params.animation();
            AttachedVisualService.start(player, jutsu.id(), new AttachedVisual(VfxAttach.HAND,
                    ProjectileEffect.worldModelStack(jutsu.id(), "minecraft:air"), "",
                    new VfxPlacement(1.0F).alongLook(params.shown(free(level, caster, params.reach()))), animation,
                    animation.frames() * animation.frameTicks()));
        }
        Set<UUID> spent = new HashSet<>();
        for (int stage = 0; stage < params.out().size(); stage++) {
            double length = params.reach() * params.out().get(stage);
            ServerTickDispatcher.get().scheduler().schedule(stage * params.animation().frameTicks() + 1L, () -> {
                if (caster.isAlive() && !caster.isRemoved() && caster.level() == level) {
                    strike(level, caster, params, length, spent);
                }
            });
        }
    }

    /** Cuanto hay libre delante de los ojos, sin pasar de {@code reach}. */
    private static double free(ServerLevel level, LivingEntity caster, double reach) {
        Vec3 eye = caster.getEyePosition();
        return level.clip(new ClipContext(eye, eye.add(caster.getLookAngle().scale(reach)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, caster)).getLocation().distanceTo(eye);
    }

    private static void strike(ServerLevel level, LivingEntity caster, Params params, double length, Set<UUID> spent) {
        Vec3 eye = caster.getEyePosition();
        Vec3 way = caster.getLookAngle();
        double yaw = Math.toRadians(caster.getYHeadRot());
        double side = caster.getMainArm() == HumanoidArm.RIGHT ? SIDE : -SIDE;
        Vec3 from = eye.add(-Math.cos(yaw) * side, -DOWN, -Math.sin(yaw) * side);
        double reached = Math.min(length, free(level, caster, params.reach()));
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(from, from.add(way.scale(reached))).inflate(params.farRadius()),
                e -> e != caster && e.isAlive() && e.isAffectedByPotions() && !e.isSpectator() && !e.isPassengerOfSameVehicle(caster)
                        && !spent.contains(e.getUUID()) && params.touches(e.getBoundingBox(), from, way, reached)
                        && sees(level, caster, eye, e))) {
            Vec3 motion = target.getDeltaMovement();
            if (target.hurt(level.damageSources().indirectMagic(caster, caster), params.damage())) {
                spent.add(target.getUUID()); // si aun es inmune por otro golpe, se vuelve a intentar
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,
                        StructureEffect.blockOf(params.debris(), Blocks.DIRT).defaultBlockState()), target.getX(), target.getY(0.6D), target.getZ(),
                        10, 0.25D, 0.3D, 0.25D, 0.05D);
            }
            target.setDeltaMovement(motion); // en el datapack no empujaba
        }
    }

    /** Sin pared por medio, hasta la altura de los ojos de quien lanza o hasta el centro del cuerpo. */
    private static boolean sees(ServerLevel level, LivingEntity caster, Vec3 eye, LivingEntity target) {
        AABB box = target.getBoundingBox();
        for (Vec3 to : List.of(TouchShape.closest(box, eye), box.getCenter())) {
            if (level.clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster)).getType() == HitResult.Type.MISS) {
                return true;
            }
        }
        return false;
    }
}
