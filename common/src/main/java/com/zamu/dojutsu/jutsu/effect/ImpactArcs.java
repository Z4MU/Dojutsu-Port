package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.core.ServerTickDispatcher;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Lo que se ve cuando un golpe de rayo atraviesa a alguien (F11/DJT-305): destello en el punto de contacto, arcos quebrados
 * que salen en abanico por el otro lado y chispas sobre la victima un segundo, lo que le dura la lentitud. Es lo que hacen
 * el Chidori y el Raikiri en el anime; del cielo no cae nada ({@link SkyBolts}).
 *
 * @param count  cuantos arcos
 * @param length largo del mayor, en bloques
 * @param color  color de los arcos (RGB)
 * @param accent color de uno de cada cuatro
 */
record ImpactArcs(int count, double length, int color, int accent) {

    /** Trozos rectos de cada arco. */
    private static final int SEGMENTS = 4;

    /** Separacion entre particulas: con menos, el arco se lee como una fila de puntos. */
    private static final double STEP = 0.12D;

    private static final int SPARK_TICKS = 20;
    private static final int SPARK_EVERY = 4;

    /** Lee {@code "impactArcs": {count, length, color, accent}}; vacio si la tecnica no lo declara. */
    static Optional<ImpactArcs> parse(JsonObject effectParams) {
        if (!effectParams.has("impactArcs")) {
            return Optional.empty();
        }
        JsonObject json = GsonHelper.getAsJsonObject(effectParams, "impactArcs");
        int color = rgb(GsonHelper.getAsString(json, "color", "#FFFFFF"));
        return Optional.of(new ImpactArcs(Math.clamp(GsonHelper.getAsInt(json, "count", 7), 1, 16),
                Math.clamp(GsonHelper.getAsDouble(json, "length", 1.0D), 0.2D, 4.0D), color,
                json.has("accent") ? rgb(GsonHelper.getAsString(json, "accent")) : color));
    }

    private static int rgb(String hex) {
        return Integer.parseInt(hex.substring(1), 16);
    }

    /**
     * Los puntos de un arco: sale de {@code from} hacia {@code direction} quebrandose a cada trozo.
     */
    static List<Vec3> path(Vec3 from, Vec3 direction, double length, RandomSource random) {
        List<Vec3> points = new ArrayList<>();
        Vec3 start = from;
        double piece = length / SEGMENTS;
        for (int i = 1; i <= SEGMENTS; i++) {
            Vec3 bend = new Vec3(random.nextDouble() - 0.5D, random.nextDouble() - 0.5D, random.nextDouble() - 0.5D)
                    .scale(piece * 0.9D);
            Vec3 end = from.add(direction.scale(piece * i)).add(bend);
            int steps = Math.max(1, (int) Math.ceil(end.distanceTo(start) / STEP));
            for (int s = 0; s < steps; s++) {
                points.add(start.lerp(end, s / (double) steps));
            }
            start = end;
        }
        points.add(start);
        return points;
    }

    void play(ServerPlayer attacker, LivingEntity target) {
        ServerLevel level = attacker.serverLevel();
        Vec3 look = attacker.getLookAngle();
        Vec3 ahead = new Vec3(look.x, 0.0D, look.z).lengthSqr() < 1.0E-4D ? look
                : new Vec3(look.x, 0.0D, look.z).normalize();
        Vec3 center = target.getBoundingBox().getCenter();
        double half = target.getBbWidth() / 2.0D;

        Vec3 contact = center.subtract(ahead.scale(half));
        for (ServerPlayer viewer : level.players()) {
            if (viewer != attacker) { // a quien golpea lo cegaria: lo tiene a medio bloque de los ojos
                level.sendParticles(viewer, ParticleTypes.FLASH, true, contact.x, contact.y, contact.z, 1, 0, 0, 0, 0);
            }
        }

        RandomSource random = level.random;
        Vec3 side = new Vec3(-ahead.z, 0.0D, ahead.x);
        Vec3 exit = center.add(ahead.scale(half));
        ParticleOptions main = dust(color);
        ParticleOptions second = dust(accent);
        for (int i = 0; i < count; i++) {
            // Abanico: de lado a lado, y mas hacia el suelo que hacia arriba.
            double spread = count == 1 ? 0.0D : (i / (count - 1.0D) - 0.5D) * 2.0D;
            Vec3 direction = ahead.add(side.scale(spread * 0.9D)).add(0.0D, random.nextDouble() * 0.9D - 0.6D, 0.0D)
                    .normalize();
            ParticleOptions particle = i % 4 == 3 ? second : main;
            for (Vec3 at : path(exit, direction, length * (0.6D + 0.4D * random.nextDouble()), random)) {
                level.sendParticles(particle, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        for (int tick = SPARK_EVERY; tick <= SPARK_TICKS; tick += SPARK_EVERY) {
            ServerTickDispatcher.get().scheduler().schedule(tick, () -> spark(target));
        }
    }

    private static void spark(LivingEntity target) {
        if (target.isAlive() && target.level() instanceof ServerLevel level) {
            Vec3 at = target.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 5, target.getBbWidth() * 0.4D,
                    target.getBbHeight() * 0.3D, target.getBbWidth() * 0.4D, 0.05D);
        }
    }

    private static ParticleOptions dust(int rgb) {
        return new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F,
                (rgb & 255) / 255.0F), 0.6F);
    }
}
