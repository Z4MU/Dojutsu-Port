package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.bijuu.entity.TailedBeastEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A quien coge Chibaku Tensei y donde se forma la bola (DJT-508). Se apunta con la mirada, hasta 64 bloques, y coge a los que esten a
 * 5 de ese punto, como el datapack.
 *
 * @param captives los que caben, del mas cercano al punto al mas lejano
 * @param giants   los que no caben: reciben el golpe, pero no se los encierra
 * @param centre   el centro de la bola, o {@code null} si no hay sitio encima
 */
record ChibakuAim(List<LivingEntity> captives, List<LivingEntity> giants, Vec3 centre) {

    static final double RANGE = 64.0D;
    static final double REACH = 5.0D;
    static final int MAX_CAPTIVES = 6;
    /** Alto de la bola sobre los pies de la victima, y lo minimo con lo que se lanza. */
    static final double HEIGHT = 20.0D;
    static final double MIN_HEIGHT = 8.0D;
    private static final double MAX_WIDTH = 2.2D;
    private static final double MAX_TALL = 3.4D;

    static ChibakuAim of(ServerLevel level, ServerPlayer caster) {
        Vec3 eyes = caster.getEyePosition();
        Vec3 look = caster.getLookAngle();
        double seen = level.clip(new ClipContext(eyes, eyes.add(look.scale(RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster))
                .getLocation().distanceTo(eyes);
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, new AABB(eyes, eyes.add(look.scale(seen))).inflate(REACH),
                target -> target != caster && canTake(caster, target) && fromLine(eyes, look, seen, middle(target)) <= REACH);
        if (near.isEmpty()) {
            return new ChibakuAim(List.of(), List.of(), null);
        }
        LivingEntity aimed = near.stream().min(Comparator.comparingDouble(target -> fromLine(eyes, look, seen, middle(target)))).orElseThrow();
        Vec3 point = onLine(eyes, look, seen, middle(aimed));
        List<LivingEntity> captives = new ArrayList<>();
        List<LivingEntity> giants = new ArrayList<>();
        near.stream().filter(target -> middle(target).distanceTo(point) <= REACH).sorted(Comparator.comparingDouble(target -> middle(target).distanceTo(point)))
                .forEach(target -> {
                    if (!fits(target.getBbWidth(), target.getBbHeight()) || target instanceof TailedBeastEntity) {
                        giants.add(target);
                    } else if (captives.size() < MAX_CAPTIVES) {
                        captives.add(target);
                    }
                });
        return new ChibakuAim(captives, giants, captives.isEmpty() ? null : room(level, captives.getFirst()));
    }

    /** Solo a ese jugador, para probarlo sin otro ({@link VictimTrial}). */
    static ChibakuAim at(ServerPlayer victim) {
        return new ChibakuAim(List.of(victim), List.of(), room(victim.serverLevel(), victim));
    }

    boolean hasTarget() {
        return !captives.isEmpty() || !giants.isEmpty();
    }

    /** Si hay a quien encerrar, hace falta sitio; a los enormes se los golpea donde esten. */
    boolean hasRoom() {
        return captives.isEmpty() || centre != null;
    }

    static boolean fits(double width, double height) {
        return width <= MAX_WIDTH && height <= MAX_TALL;
    }

    private static boolean canTake(ServerPlayer caster, LivingEntity target) {
        if (!target.isAlive() || target.isSpectator() || target instanceof net.minecraft.world.entity.decoration.ArmorStand || ChibakuPrison.holds(target)) {
            return false;
        }
        return !(target instanceof Player player) || !player.getAbilities().invulnerable && caster.canHarmPlayer(player);
    }

    private static Vec3 middle(LivingEntity target) {
        return target.getBoundingBox().getCenter();
    }

    /** El punto de la mirada mas cercano a ese sitio. */
    static Vec3 onLine(Vec3 eyes, Vec3 look, double length, Vec3 at) {
        return eyes.add(look.scale(Math.clamp(at.subtract(eyes).dot(look), 0.0D, length)));
    }

    /** Lo que se aparta de la mirada; infinito si esta a la espalda. */
    static double fromLine(Vec3 eyes, Vec3 look, double length, Vec3 at) {
        return at.subtract(eyes).dot(look) <= 0.0D ? Double.POSITIVE_INFINITY : onLine(eyes, look, length, at).distanceTo(at);
    }

    /** El sitio mas alto, hasta 20 bloques, con hueco para la bola y sin techo por medio; {@code null} si no llega a 8. */
    private static Vec3 room(ServerLevel level, LivingEntity first) {
        Vec3 feet = first.position();
        AABB body = first.getBoundingBox();
        double open = 0.0D;
        while (open < HEIGHT && level.noBlockCollision(first, body.move(0.0D, open + 1.0D, 0.0D))) {
            open++;
        }
        for (double up = open; up >= MIN_HEIGHT; up--) {
            Vec3 centre = feet.add(0.0D, up, 0.0D);
            if (level.noBlockCollision(null, AABB.ofSize(centre, ChibakuFx.RADIUS * 2.0D, ChibakuFx.RADIUS * 2.0D, ChibakuFx.RADIUS * 2.0D))) {
                return centre;
            }
        }
        return null;
    }
}
