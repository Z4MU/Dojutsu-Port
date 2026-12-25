package com.zamu.dojutsu.client.render;

import com.zamu.dojutsu.domain.susanoo.SusanooGuardian;
import com.zamu.dojutsu.domain.susanoo.SusanooStance;
import com.zamu.dojutsu.entity.JutsuVisual;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Mira que hace y donde esta quien lleva cada Susanoo, y va cambiando su postura poco a poco (DJT-526). <b>Solo cliente.</b> */
final class SusanooMotion {

    /** Si lleva mas ticks sin dibujarse, se coloca de golpe: nadie lo estaba viendo. */
    private static final int LONGEST_GAP = 10;

    /** Con cuantos ticks de adelanto encoge para lo que tiene delante. */
    private static final double AHEAD_TICKS = 6.0D;
    private static final double AHEAD_BLOCKS = 2.0D;

    /** Hasta donde mira a los lados, pasado lo que alcanza el brazo, y a que alturas, por partes de la suya: la mano y el hombro. */
    private static final double SIDE_MORE = 0.1D;
    private static final double[] SIDE_HEIGHTS = {0.22D, 0.56D};

    private final Map<JutsuVisual, Track> tracks = new WeakHashMap<>();

    /** @param height lo que mide sin encoger */
    SusanooStance of(JutsuVisual visual, LivingEntity host, SusanooGuardian guardian, float height, float partialTick) {
        long tick = visual.level().getGameTime();
        Track track = tracks.get(visual);
        if (track == null || tick < track.tick || tick - track.tick > LONGEST_GAP) {
            SusanooStance goal = goal(host, guardian, height);
            track = new Track(tick, goal, goal);
            tracks.put(visual, track);
        } else if (tick > track.tick) {
            SusanooStance goal = goal(host, guardian, height);
            while (track.tick < tick) {
                track.before = track.now;
                track.now = track.now.toward(goal);
                track.tick++;
            }
        }
        return track.before.mix(track.now, partialTick);
    }

    private static SusanooStance goal(LivingEntity host, SusanooGuardian guardian, float height) {
        boolean lying = host.isFallFlying() || host.isVisuallySwimming();
        if (lying) {
            return new SusanooStance(0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        }
        float scale = host.getScale();
        float left = wall(host, guardian, 1) / scale;
        float right = wall(host, guardian, -1) / scale;
        float tallest = Math.max(height, guardian.tallest());
        float room = ceiling(host, tallest * scale) / scale;
        float shrunk = Math.max(SusanooStance.shrunkBy(room, height), guardian.squeezedBy(Math.min(left, right)));
        return new SusanooStance(host.isCrouching() ? 1.0F : 0.0F, 0.0F, guardian.closedBy(left, true), guardian.closedBy(right, false), shrunk,
                host.isPassenger() ? 1.0F : 0.0F, room < tallest ? 1.0F : 0.0F);
    }

    /** A que distancia del centro hay pared por ese lado: 1, la izquierda; -1, la derecha. */
    private static float wall(LivingEntity host, SusanooGuardian guardian, int side) {
        double yaw = Math.toRadians(host.yBodyRot);
        Vec3 toward = new Vec3(Math.cos(yaw), 0.0D, Math.sin(yaw)).scale(side * (guardian.reach(side > 0) + SIDE_MORE) * host.getScale());
        double nearest = Double.MAX_VALUE;
        for (double part : SIDE_HEIGHTS) {
            Vec3 from = host.position().add(0.0D, part * guardian.top() * host.getScale(), 0.0D);
            nearest = Math.min(nearest, free(host, from, from.add(toward)));
        }
        return (float) nearest;
    }

    /** La altura libre desde los pies: aqui y donde va a estar dentro de un momento, si no se lo impide una pared. */
    private static float ceiling(LivingEntity host, float height) {
        Vec3 head = host.position().add(0.0D, host.getBbHeight() - 0.1D, 0.0D);
        Vec3 step = new Vec3(host.getX() - host.xo, 0.0D, host.getZ() - host.zo).scale(AHEAD_TICKS);
        step = step.scale(Math.min(1.0D, AHEAD_BLOCKS / Math.max(1.0E-4D, step.length())));
        double above = height - host.getBbHeight() + 0.1D;
        double room = free(host, head, head.add(0.0D, above, 0.0D));
        if (step.lengthSqr() > 1.0E-4D && free(host, head, head.add(step)) == Double.MAX_VALUE) {
            room = Math.min(room, free(host, head.add(step), head.add(step).add(0.0D, above, 0.0D)));
        }
        return room == Double.MAX_VALUE ? height : (float) (room + host.getBbHeight() - 0.1D);
    }

    /** Hasta donde se llega sin chocar con un bloque, o {@code MAX_VALUE} si se llega al final. */
    private static double free(LivingEntity host, Vec3 from, Vec3 to) {
        HitResult hit = host.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, host));
        return hit.getType() == HitResult.Type.MISS ? Double.MAX_VALUE : hit.getLocation().distanceTo(from);
    }

    private static final class Track {

        private long tick;
        private SusanooStance before;
        private SusanooStance now;

        private Track(long tick, SusanooStance before, SusanooStance now) {
            this.tick = tick;
            this.before = before;
            this.now = now;
        }
    }
}
